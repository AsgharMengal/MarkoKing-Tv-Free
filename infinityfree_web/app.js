const categories = {
    'all': "All Channels",
    'favorites': "Favorites",
    'sports': "Sports",
    'news': "News",
    'drama': "Drama",
    'entertainment': "Entertainment",
    'movies': "Movies",
    'islamic': "Islamic",
    'music': "Music",
    'others': "Others"
};

let activeCategory = 'all';
let currentChannelId = null;
let player = null;
let hlsEngine = null;
let currentPlayingItem = null;
let selectedLevelIndex = -1; // -1 = Player-native Adaptive Auto Quality
let availableQualityLevels = [];
let activeAdaptiveHeight = 0;
let usingBackupStream = false;
let hlsRecoveryAttempts = 0;

let allChannels = [];
let channelLists = {};
let verifiedIp = localStorage.getItem('markoking_verified_ip') || 'Checking...';
let detectedDevice = localStorage.getItem('markoking_device') || 'Web/Mobile';
let totalWatchSeconds = parseInt(localStorage.getItem('markoking_watch_seconds') || '0', 10);
let pendingWatchDelta = 0;
let isUserBlocked = false;
let sleepSecondsLeft = 0;
let sleepInterval = null;
let favoriteIds = [];
try { favoriteIds = JSON.parse(localStorage.getItem('markoking_favorites') || '[]'); } catch (e) {}

let userNetwork = null;
try { userNetwork = localStorage.getItem('markoking_network'); } catch (e) {}

let currentUserId = localStorage.getItem('markoking_userid');
if (!currentUserId) {
    currentUserId = Math.floor(100000 + Math.random() * 900000).toString();
    localStorage.setItem('markoking_userid', currentUserId);
}

function escapeHtml(str) {
    return String(str || '').replace(/[&<>"']/g, function (m) {
        return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[m];
    });
}

function formatDuration(sec) {
    const s = Math.max(0, sec | 0);
    const h = Math.floor(s / 3600);
    const m = Math.floor((s % 3600) / 60);
    const r = s % 60;
    if (h > 0) return `${h}h ${String(m).padStart(2, '0')}m ${String(r).padStart(2, '0')}s`;
    if (m > 0) return `${String(m).padStart(2, '0')}m ${String(r).padStart(2, '0')}s`;
    return `${String(r).padStart(2, '0')}s`;
}

// ==========================================
// IP INSPECTION, TELEMETRY & HEARTBEAT
// ==========================================
async function verifyClientIp() {
    try {
        const res = await fetch('api.php?action=get_ip');
        const data = await res.json();
        if (data && data.ip) {
            verifiedIp = data.ip;
            detectedDevice = data.device || detectedDevice;
            localStorage.setItem('markoking_verified_ip', verifiedIp);
            localStorage.setItem('markoking_device', detectedDevice);
        }
        const badge = document.getElementById('accountIpBadge');
        if (badge) {
            badge.textContent = data.blocked
                ? `IP Blocked: ${verifiedIp}`
                : `Verified IP: ${verifiedIp} (${detectedDevice})`;
            if (data.blocked) badge.style.borderColor = '#FF2A55';
        }
        updateTelemetryUI();
        if (data && data.blocked) {
            enforceBlockOverlay(data.block_reason || 'Your IP address is restricted by Admin.');
        }
        return data;
    } catch (e) {
        const badge = document.getElementById('accountIpBadge');
        if (badge) badge.textContent = 'Offline / Local Mode';
        return null;
    }
}

function enforceBlockOverlay(reason) {
    isUserBlocked = true;
    const overlay = document.getElementById('blockedOverlay');
    const txt = document.getElementById('blockedReasonText');
    const ipLbl = document.getElementById('blockedIpLabel');
    if (txt) txt.textContent = reason || 'Your account has been blocked by Admin.';
    if (ipLbl) ipLbl.textContent = `IP: ${verifiedIp} | ID: #${currentUserId}`;
    if (overlay) overlay.style.display = 'flex';
    if (player && player.playing) player.pause();
}

function clearBlockOverlay() {
    isUserBlocked = false;
    const overlay = document.getElementById('blockedOverlay');
    if (overlay) overlay.style.display = 'none';
}

function showWarningBanner(msg) {
    const banner = document.getElementById('warningBanner');
    const txt = document.getElementById('warningBannerText');
    if (banner && txt && msg) {
        txt.textContent = msg;
        banner.style.display = 'flex';
    }
}

window.acknowledgeWarning = function () {
    const banner = document.getElementById('warningBanner');
    if (banner) banner.style.display = 'none';
    const fd = new FormData();
    fd.append('action', 'ack_warning');
    fd.append('userid', currentUserId);
    fetch('api.php', { method: 'POST', body: fd }).catch(() => {});
};

function updateTelemetryUI() {
    const el = document.getElementById('aboutTelemetry');
    if (el) {
        el.textContent = `IP: ${verifiedIp} | Device: ${detectedDevice} | Watch Time: ${formatDuration(totalWatchSeconds)}`;
    }
}

// 1-second local watch timer
setInterval(() => {
    if (!isUserBlocked && player && !player.paused && currentPlayingItem) {
        totalWatchSeconds += 1;
        pendingWatchDelta += 1;
        if (totalWatchSeconds % 5 === 0) {
            localStorage.setItem('markoking_watch_seconds', String(totalWatchSeconds));
            updateTelemetryUI();
        }
    }
}, 1000);

// 60-second server watch-time & channel telemetry heartbeat (gentle on InfinityFree free plan)
async function sendHeartbeat() {
    if (!localStorage.getItem('markoking_username') || document.hidden) return;
    const delta = pendingWatchDelta;
    pendingWatchDelta = 0;

    const fd = new FormData();
    fd.append('action', 'heartbeat');
    fd.append('userid', currentUserId);
    fd.append('channel_id', currentPlayingItem ? currentPlayingItem.id : '');
    fd.append('channel_name', currentPlayingItem ? currentPlayingItem.name : 'Idle');
    fd.append('watch_seconds', String(delta));
    fd.append('network', userNetwork || 'jazz_tv');
    fd.append('device', detectedDevice);

    try {
        const res = await fetch('api.php', { method: 'POST', body: fd });
        const data = await res.json();
        if (data.blocked) {
            enforceBlockOverlay(data.block_reason || 'Blocked by Admin.');
        } else {
            clearBlockOverlay();
        }
        if (data.warning_msg && !data.warning_acked) {
            showWarningBanner(data.warning_msg);
        }
    } catch (e) {
        pendingWatchDelta += delta;
    }
}
setInterval(sendHeartbeat, 60000);
window.addEventListener('pagehide', () => {
    if (pendingWatchDelta > 0 && navigator.sendBeacon && localStorage.getItem('markoking_username')) {
        const fd = new FormData();
        fd.append('action', 'heartbeat');
        fd.append('userid', currentUserId);
        fd.append('channel_id', currentPlayingItem ? currentPlayingItem.id : '');
        fd.append('channel_name', currentPlayingItem ? currentPlayingItem.name : 'Idle');
        fd.append('watch_seconds', String(pendingWatchDelta));
        fd.append('network', userNetwork || 'jazz_tv');
        fd.append('device', detectedDevice);
        pendingWatchDelta = 0;
        navigator.sendBeacon('api.php', fd);
    }
});

// ==========================================
// SLEEP TIMER & FAVORITES & THEATER MODE
// ==========================================
window.openSleepModal = function (e) {
    if (e) e.preventDefault();
    const ov = document.getElementById('sleepOverlay');
    if (ov) { ov.style.display = 'flex'; setTimeout(() => ov.classList.add('show'), 10); }
};

window.closeSleepModal = function () {
    const ov = document.getElementById('sleepOverlay');
    if (ov) { ov.classList.remove('show'); setTimeout(() => ov.style.display = 'none', 300); }
};

window.setSleepTimer = function (minutes) {
    if (sleepInterval) clearInterval(sleepInterval);
    sleepSecondsLeft = minutes * 60;
    const badge = document.getElementById('sleepBadge');
    closeSleepModal();
    if (minutes <= 0) {
        if (badge) badge.style.display = 'none';
        showToast("Sleep Timer Off", "bx-timer");
        return;
    }
    if (badge) badge.style.display = 'inline-block';
    showToast(`Sleep Timer set for ${minutes} min`, "bx-timer");
    sleepInterval = setInterval(() => {
        sleepSecondsLeft -= 1;
        if (badge) {
            const m = Math.floor(sleepSecondsLeft / 60);
            const s = sleepSecondsLeft % 60;
            badge.textContent = `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
        }
        if (sleepSecondsLeft <= 0) {
            clearInterval(sleepInterval);
            if (badge) badge.style.display = 'none';
            if (player) player.pause();
            showToast("Sleep Timer finished — playback paused", "bx-moon");
        }
    }, 1000);
};

window.toggleTheaterMode = function () {
    document.body.classList.toggle('theater-mode');
    showToast(document.body.classList.contains('theater-mode') ? "Theater Mode On" : "Theater Mode Off", "bx-desktop");
};

function toggleFavorite(channelId, e) {
    if (e) e.stopPropagation();
    const idx = favoriteIds.indexOf(channelId);
    if (idx === -1) {
        favoriteIds.push(channelId);
        showToast("Added to Favorites", "bxs-star");
    } else {
        favoriteIds.splice(idx, 1);
        showToast("Removed from Favorites", "bx-star");
    }
    localStorage.setItem('markoking_favorites', JSON.stringify(favoriteIds));
    processChannelsData();
    renderCategoryButtons();
    renderChannels(activeCategory);
}

// ==========================================
// NOTIFICATIONS & POPUPS
// ==========================================
function saveLocalNotification(p, msgType, msgTitle) {
    let notifs = JSON.parse(localStorage.getItem('markoking_notifs') || '[]');
    let newNotif = {
        id: p.id || new Date().getTime(), title: msgTitle, msg: p.msg || p, type: msgType, date: new Date().toLocaleString(),
        media_url: p.media_url || '', media_type: p.media_type || 'none', link: p.link || '', isRead: false
    };
    let exists = notifs.some(n => (n.id === newNotif.id && n.id !== undefined) || (n.msg === newNotif.msg && n.title === newNotif.title));
    if (!exists) {
        notifs.unshift(newNotif);
        if (notifs.length > 30) notifs.pop();
        localStorage.setItem('markoking_notifs', JSON.stringify(notifs));
        updateBellBadge();
    }
}

function updateBellBadge() {
    let notifs = JSON.parse(localStorage.getItem('markoking_notifs') || '[]');
    let unreadCount = notifs.filter(n => !n.isRead).length;
    let badge = document.getElementById('userNotifBadge');
    if (badge) {
        if (unreadCount > 0) { badge.style.display = 'inline-block'; badge.innerText = unreadCount; }
        else { badge.style.display = 'none'; }
    }
}

function openNotifications(e) {
    if (e) e.preventDefault();
    let notifs = JSON.parse(localStorage.getItem('markoking_notifs') || '[]');
    notifs.forEach(n => n.isRead = true);
    localStorage.setItem('markoking_notifs', JSON.stringify(notifs));
    updateBellBadge();

    let container = document.getElementById('notifListContainer');
    container.innerHTML = '';
    if (notifs.length === 0) {
        container.innerHTML = '<div style="text-align: center; color: #888; padding: 20px;">No notifications yet.</div>';
    } else {
        notifs.forEach(n => {
            let icon = (n.type === 'update') ? 'bx-refresh' : ((n.type === 'global') ? 'bx-broadcast' : 'bx-message-dots');
            let color = (n.type === 'update') ? '#00FFFF' : ((n.type === 'global') ? '#ffaa00' : 'var(--primary-color)');
            let itemDiv = document.createElement('div');
            itemDiv.style.cssText = `background: rgba(0,0,0,0.3); border-left: 3px solid ${color}; padding: 10px; margin-bottom: 10px; border-radius: 5px; cursor: pointer;`;
            itemDiv.innerHTML = `<div style="color:${color}; font-weight:bold; margin-bottom:5px;"><i class='bx ${icon}'></i> ${escapeHtml(n.title)} <span style="float:right; font-size:10px; color:#666;">${escapeHtml(n.date)}</span></div><div style="font-size:13px; color:#ccc;">${escapeHtml(n.msg)}</div>`;
            itemDiv.onclick = () => {
                closeNotifications();
                if (n.type === 'update') showUpdatePopup();
                else showAdminPopup({ id: n.id, msg: n.msg, media_url: n.media_url, media_type: n.media_type, link: n.link });
            };
            container.appendChild(itemDiv);
        });
    }
    let overlay = document.getElementById('notifPanelOverlay');
    overlay.style.display = 'flex'; setTimeout(() => overlay.classList.add('show'), 10);
}

function closeNotifications() {
    let overlay = document.getElementById('notifPanelOverlay');
    overlay.classList.remove('show'); setTimeout(() => overlay.style.display = 'none', 300);
}

let pendingVersion = null;
function checkAppVersion() {
    fetch('api.php?action=check_version')
        .then(r => r.json()).then(data => {
            let localV = localStorage.getItem('markoking_app_version') || "5.0";
            if (data.version && data.version !== localV) {
                saveLocalNotification({ msg: "Naya version " + data.version + " aa gaya hai. Update zarur karein!" }, "update", "App Update");
                showUpdatePopup(data.version);
            }
        }).catch(() => {});
}

function showUpdatePopup(newV = null) {
    pendingVersion = newV || new Date().getTime();
    let pop = document.getElementById('updatePopup'); let overlay = document.getElementById('custom-error-overlay');
    if (pop && overlay) { overlay.style.display = 'block'; pop.style.display = 'block'; setTimeout(() => pop.classList.add('active'), 10); }
}

function closeUpdatePopup() {
    let pop = document.getElementById('updatePopup'); let overlay = document.getElementById('custom-error-overlay');
    if (pop) pop.classList.remove('active');
    setTimeout(() => {
        if (pop) pop.style.display = 'none';
        if (overlay && !document.getElementById('custom-error-popup').classList.contains('active')) { overlay.style.display = 'none'; }
    }, 300);
}

function promptUpdate(e) {
    if (e) e.preventDefault();
    toggleDropdown();
    showUpdatePopup();
}

function executeUpdate() {
    showToast("Update ho raha hai...", "bx-loader-circle bx-spin");
    if (pendingVersion) localStorage.setItem('markoking_app_version', pendingVersion);
    if ('serviceWorker' in navigator) {
        navigator.serviceWorker.getRegistrations().then(regs => regs.forEach(r => r.unregister()));
    }
    if ('caches' in window) { caches.keys().then(names => names.forEach(name => caches.delete(name))); }
    setTimeout(() => {
        let v = pendingVersion || new Date().getTime();
        window.location.href = window.location.origin + window.location.pathname + "?v=" + v;
    }, 1200);
}
setInterval(checkAppVersion, 300000);

if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => { navigator.serviceWorker.register('./sw.js').catch(() => {}); });
}

let deferredPrompt;
window.addEventListener('beforeinstallprompt', (e) => { e.preventDefault(); deferredPrompt = e; });

function installPWA() {
    if (deferredPrompt) {
        deferredPrompt.prompt();
        deferredPrompt.userChoice.then(() => { deferredPrompt = null; });
    } else {
        showToast("Browser menu se 'Install App' ya 'Add to Home screen' select karein.", "bx-mobile-vibration");
    }
}

function showToast(message, icon = "bx-info-circle") {
    const container = document.getElementById('toast-container'); if (!container) return;
    const toast = document.createElement('div'); toast.className = 'toast-msg';
    toast.innerHTML = `<i class='bx ${escapeHtml(icon)}'></i> <span>${escapeHtml(message)}</span>`;
    container.appendChild(toast); setTimeout(() => { toast.style.opacity = '0'; setTimeout(() => toast.remove(), 300); }, 3200);
}

function initTheme() {
    const savedTheme = localStorage.getItem('markoking_theme');
    if (savedTheme === 'light') document.body.classList.add('light-theme'); else document.body.classList.remove('light-theme');
}

function toggleTheme(e) {
    if (e) e.preventDefault();
    document.body.classList.toggle('light-theme');
    const isLight = document.body.classList.contains('light-theme');
    try { localStorage.setItem('markoking_theme', isLight ? 'light' : 'dark'); } catch (ex) {}
    toggleDropdown();
}

function showErrorPopup(title, message, iconClass) {
    const overlay = document.getElementById('custom-error-overlay'); const popup = document.getElementById('custom-error-popup');
    if (!overlay || !popup) return;
    document.getElementById('error-title').textContent = title;
    document.getElementById('error-message').textContent = message;
    document.getElementById('error-icon').className = `bx ${iconClass}`;
    overlay.style.display = 'block'; popup.style.display = 'block'; setTimeout(() => popup.classList.add('active'), 10);
    document.getElementById('error-retry-btn').onclick = () => {
        if (navigator.onLine) {
            hideErrorPopup();
            if (currentPlayingItem) loadChannel(currentPlayingItem);
            else forcePlay();
        } else {
            showToast("Internet is still disconnected!", "bx-x-circle");
        }
    };
}

function hideErrorPopup() {
    const popup = document.getElementById('custom-error-popup'); const overlay = document.getElementById('custom-error-overlay');
    if (popup) popup.classList.remove('active'); setTimeout(() => { if (overlay) overlay.style.display = 'none'; if (popup) popup.style.display = 'none'; }, 300);
}

function toggleDropdown() { document.getElementById("headerDropdown").classList.toggle("show"); }
window.onclick = function (event) {
    if (!event.target.closest('.dropdown')) {
        let dropdowns = document.getElementsByClassName("dropdown-content");
        for (let i = 0; i < dropdowns.length; i++) dropdowns[i].classList.remove('show');
    }
};

function checkWelcomePopup() {
    if (!sessionStorage.getItem('markoking_welcome_shown')) {
        setTimeout(() => { const overlay = document.getElementById('welcomeOverlay'); if (overlay) { overlay.style.display = 'flex'; void overlay.offsetWidth; overlay.classList.add('show'); } }, 300);
    }
}
function closeWelcomePopup() {
    const overlay = document.getElementById('welcomeOverlay'); if (overlay) { overlay.classList.remove('show'); setTimeout(() => { overlay.style.display = 'none'; }, 400); }
    sessionStorage.setItem('markoking_welcome_shown', 'true');
}

function showAboutPopup(e) {
    if (e) e.preventDefault();
    updateTelemetryUI();
    const overlay = document.getElementById('aboutOverlay'); if (overlay) { overlay.style.display = 'flex'; void overlay.offsetWidth; overlay.classList.add('show'); }
}
function closeAboutPopup() {
    const overlay = document.getElementById('aboutOverlay'); if (overlay) { overlay.classList.remove('show'); setTimeout(() => { overlay.style.display = 'none'; }, 400); }
}

function shareApp(e) {
    if (e) e.preventDefault();
    if (navigator.share) { navigator.share({ title: 'MarkoKING Live TV', text: 'Enjoy Free Live Sports, News & TV Channels on MarkoKING TV!', url: window.location.href }); }
    else { navigator.clipboard.writeText(window.location.href).then(() => showToast("App Link Copied!", "bx-check-circle")); }
}

function openDownloadLink(e) {
    if (e) e.preventDefault();
    window.open("https://www.mediafire.com/file/31y8cmao35qfj8q/MarkoKING_Tv.apk/file", '_blank');
}

function checkAdminPopups() {
    let userId = localStorage.getItem('markoking_userid');
    if (!userId) return;
    fetch('api.php?action=check_popups&userid=' + encodeURIComponent(userId))
        .then(r => r.json()).then(data => {
            if (data.popups && data.popups.length > 0) {
                data.popups.forEach(p => {
                    let msgType = (p.target === 'all') ? 'global' : 'admin';
                    let msgTitle = (p.target === 'all') ? 'Global Notification' : 'Admin Reply';
                    saveLocalNotification(p, msgType, msgTitle);
                    showAdminPopup(p);
                });
            }
        }).catch(() => {});
}
setInterval(checkAdminPopups, 90000);

function showAdminPopup(p) {
    if (p.media_type && p.media_type !== 'none' && p.media_url) {
        if (p.media_type === 'image') {
            let img = new Image(); img.src = p.media_url; img.style.width = '100%'; img.style.borderRadius = '10px';
            img.onload = () => displayPopupContent(p, img); img.onerror = () => displayPopupContent(p, null);
        } else if (p.media_type === 'video') {
            let vid = document.createElement('video');
            vid.src = p.media_url; vid.style.width = '100%'; vid.style.maxHeight = '200px'; vid.style.objectFit = 'contain'; vid.style.borderRadius = '10px'; vid.controls = true; vid.playsInline = true;
            vid.oncanplay = () => { displayPopupContent(p, vid); vid.play().catch(() => { vid.muted = true; vid.play(); }); };
            vid.onerror = () => displayPopupContent(p, null);
            vid.load();
        }
    } else {
        displayPopupContent(p, null);
    }
}

function displayPopupContent(p, mediaEl) {
    let pop = document.getElementById('adminMsgPopup');
    document.getElementById('adminMsgText').innerText = p.msg || "";
    document.getElementById('quickReplyInput').value = '';
    document.getElementById('currentPopupId').value = p.id || '';
    let mediaBox = document.getElementById('adminPopupMedia');
    if (mediaBox) { mediaBox.innerHTML = ''; if (mediaEl) { mediaBox.style.display = 'block'; mediaBox.appendChild(mediaEl); } else mediaBox.style.display = 'none'; }
    let linkBox = document.getElementById('adminPopupLink');
    if (linkBox) {
        linkBox.innerHTML = '';
        if (p.link && p.link.trim() !== '') {
            let href = p.link.startsWith('http') ? p.link : 'https://' + p.link;
            let a = document.createElement('a');
            a.href = href; a.target = '_blank'; a.className = 'wel-btn btn-dl';
            a.style.cssText = 'width:100%; margin-bottom:15px; background:var(--primary-color); color:#000; text-decoration:none;';
            a.innerHTML = "<i class='bx bx-link-external'></i> Open Link";
            linkBox.appendChild(a);
        }
    }
    pop.style.display = 'block'; setTimeout(() => pop.classList.add('active'), 10);
    let userId = localStorage.getItem('markoking_userid');
    if (p.id) fetch('api.php?action=mark_read&userid=' + encodeURIComponent(userId) + '&id=' + encodeURIComponent(p.id)).catch(() => {});
}

function closeAdminPopup() {
    let pop = document.getElementById('adminMsgPopup'); pop.classList.remove('active');
    let mediaBox = document.getElementById('adminPopupMedia'); if (mediaBox) mediaBox.innerHTML = '';
    setTimeout(() => pop.style.display = 'none', 300);
}

function sendQuickReply() {
    let replyText = document.getElementById('quickReplyInput').value;
    if (!replyText) { showToast("Pehle reply likhein!", "bx-x-circle"); return; }
    sendChat("Reply from Pop-up: " + replyText, () => closeAdminPopup());
}

function showChatPopup(e, prefill = "") {
    if (e) e.preventDefault();
    const overlay = document.getElementById('chatOverlay');
    if (overlay) { overlay.style.display = 'flex'; void overlay.offsetWidth; overlay.classList.add('show'); if (prefill) document.getElementById('chatMsgInput').value = prefill; fetchChatHistory(); }
}

function closeChatPopup() {
    const overlay = document.getElementById('chatOverlay'); if (overlay) { overlay.classList.remove('show'); setTimeout(() => { overlay.style.display = 'none'; }, 400); }
}

function sendChat(customMsg = null, callback = null) {
    let user = localStorage.getItem('markoking_username') || "Guest";
    let userId = localStorage.getItem('markoking_userid') || "000000";
    let wa = document.getElementById('chatWaInput') ? document.getElementById('chatWaInput').value : "";
    let msg = customMsg !== null ? customMsg : document.getElementById('chatMsgInput').value;
    if (!msg) return showToast("Message likhein!", "bx-x-circle");

    let fd = new FormData(); fd.append('action', 'send_chat'); fd.append('username', user); fd.append('userid', userId); fd.append('wa', wa); fd.append('msg', msg);
    fetch('api.php', { method: 'POST', body: fd }).then(r => r.json()).then(() => {
        showToast("Message Sent!", "bx-check-circle");
        if (document.getElementById('chatMsgInput')) document.getElementById('chatMsgInput').value = '';
        if (!customMsg) fetchChatHistory();
        if (callback) callback();
    }).catch(() => {});
}

function fetchChatHistory() {
    let userId = localStorage.getItem('markoking_userid') || "000000";
    fetch('api.php?action=get_chat&userid=' + encodeURIComponent(userId))
        .then(r => r.json()).then(data => {
            let box = document.getElementById('chatHistory');
            if (!box) return;
            box.innerHTML = '';
            if (data.chats && data.chats.length > 0) {
                data.chats.forEach(c => {
                    let isAd = c.from_admin;
                    let div = document.createElement('div');
                    div.style.cssText = `color:${isAd ? 'var(--primary-color)' : '#fff'}; margin-bottom:8px; text-align:${isAd ? 'left' : 'right'}; background:rgba(0,0,0,0.3); padding:6px 10px; border-radius:8px;`;
                    div.innerHTML = `<b>${isAd ? 'Admin:' : 'You:'}</b> ${escapeHtml(c.msg)}`;
                    box.appendChild(div);
                });
                box.scrollTop = box.scrollHeight;
            } else { box.innerHTML = '<div style="text-align: center; color: #888;">No messages yet.</div>'; }
        }).catch(() => {});
}

function searchChannels() {
    let input = document.getElementById('channelSearch').value.toLowerCase();
    let grid = document.getElementById('channelGrid'); if (!grid) return; grid.innerHTML = ''; let found = false;
    let channelsToRender = channelLists[activeCategory] || channelLists['all'] || [];

    channelsToRender.forEach(ch => {
        if (ch.name.toLowerCase().includes(input)) {
            found = true;
            grid.appendChild(buildChannelCard(ch));
        }
    });
    if (!found) {
        grid.innerHTML = `<div style="grid-column: span 4; text-align: center; padding: 30px; color: #fff;">
            <p style="font-size: 16px; margin-bottom: 10px;">Channel nahi mila?</p>
            <button class="wel-btn btn-dl" onclick="showChatPopup(event, 'Please add channel')" style="margin: 0 auto;"><i class='bx bx-message-square-add'></i> Message Admin to Add</button>
        </div>`;
    }
}

window.addEventListener('offline', () => showErrorPopup("No Internet", "Aapka Data ya Wi-Fi band ho gaya hai.", "bx-wifi-off"));
window.addEventListener('online', () => {
    hideErrorPopup();
    showToast("Internet Back Online", "bx-wifi");
    if (currentPlayingItem) loadChannel(currentPlayingItem);
});

function forceHidePreloader() {
    const preloader = document.getElementById('preloader');
    if (preloader) {
        preloader.style.opacity = '0';
        setTimeout(() => {
            preloader.style.visibility = 'hidden';
            checkUserAccount();
        }, 200);
    }
}

function checkUserAccount() {
    const savedName = localStorage.getItem('markoking_username');
    if (!savedName) {
        verifyClientIp();
        setTimeout(() => {
            const accOverlay = document.getElementById('accountOverlay');
            if (accOverlay) { accOverlay.style.display = 'flex'; void accOverlay.offsetWidth; accOverlay.classList.add('show'); }
        }, 200);
    } else {
        updateAboutInfo(savedName);
        checkWelcomePopup();
        verifyClientIp().then(() => sendHeartbeat());
    }
    fetchUserCount();
}

async function saveUserAccount() {
    const input = document.getElementById('userNameInput');
    const waInput = document.getElementById('userWaInput');
    const name = input.value.trim();
    const wa = waInput ? waInput.value.trim() : '';
    if (name.length < 3) { showToast("Naam kam az kam 3 huroof ka ho!", "bx-x-circle"); return; }

    const btn = document.getElementById('createAccBtn');
    if (btn) btn.disabled = true;

    const ipData = await verifyClientIp();
    if (ipData && ipData.blocked) {
        if (btn) btn.disabled = false;
        enforceBlockOverlay(ipData.block_reason || 'Your IP is blocked.');
        return;
    }

    currentUserId = Math.floor(100000 + Math.random() * 900000).toString();
    localStorage.setItem('markoking_userid', currentUserId);
    localStorage.setItem('markoking_username', name);

    let fd = new FormData();
    fd.append('action', 'register_user');
    fd.append('username', name);
    fd.append('userid', currentUserId);
    fd.append('wa', wa);
    fd.append('ip', verifiedIp);
    fd.append('device', detectedDevice);
    fd.append('network', userNetwork || 'jazz_tv');

    try {
        const res = await fetch('api.php', { method: 'POST', body: fd });
        const data = await res.json();
        if (data && data.total_users) updateUserCountUI(data.total_users);
        if (data && data.blocked) {
            enforceBlockOverlay(data.block_reason || 'Account blocked by Admin.');
        }
    } catch (e) {}

    if (btn) btn.disabled = false;
    const accOverlay = document.getElementById('accountOverlay');
    if (accOverlay) { accOverlay.classList.remove('show'); setTimeout(() => { accOverlay.style.display = 'none'; checkWelcomePopup(); }, 350); }
    showToast(`Welcome, ${name}! (IP Verified: ${verifiedIp})`, "bx-check-circle");
    updateAboutInfo(name);
    updateTelemetryUI();
    if (!currentPlayingItem && channelLists[activeCategory] && channelLists[activeCategory].length > 0 && !isUserBlocked) {
        loadChannel(channelLists[activeCategory][0]);
    }
}

function fetchUserCount() { fetch('api.php').then(r => r.json()).then(data => { if (data && data.total_users) updateUserCountUI(data.total_users); }).catch(() => {}); }
function updateUserCountUI(count) { document.querySelectorAll('.user-count-display').forEach(el => el.innerHTML = `<i class='bx bx-group'></i> Total Family Members: ${escapeHtml(count)}`); }
function updateAboutInfo(name) {
    const aboutNameEl = document.getElementById('aboutUsername');
    if (aboutNameEl) aboutNameEl.innerHTML = `<i class='bx bx-user'></i> Username: <b>${escapeHtml(name)}</b> <span style="font-size:12px;color:#aaa;">(ID: ${escapeHtml(currentUserId)})</span>`;
    const welNameEl = document.getElementById('welcomeUserDisplay');
    if (welNameEl) welNameEl.textContent = `Hi, ${name} (ID: ${currentUserId})`;
}

function checkNetworkSelection() {
    const loaderText = document.getElementById('loaderText'); const loaderBar = document.getElementById('loaderBar');
    if (loaderText && loaderBar) { loaderBar.style.width = '100%'; loaderText.innerText = 'INITIALIZING SYSTEM: 100%'; }
    setTimeout(() => {
        if (!userNetwork) {
            forceHidePreloader();
            const overlay = document.getElementById('networkModalOverlay'); if (overlay) overlay.style.display = 'flex';
        } else { updateNetworkUI(); initMarkoKingApp(); }
    }, 100);
}

function selectNetwork(network) {
    userNetwork = network; try { localStorage.setItem('markoking_network', network); } catch (e) {}
    const overlay = document.getElementById('networkModalOverlay'); if (overlay) overlay.style.display = 'none';
    updateNetworkUI(); activeCategory = 'all'; currentChannelId = null; initMarkoKingApp();
    showToast(`Switched to ${network === 'jazz_tv' ? 'Jazz' : 'Zong'} TV!`, 'bx-check-circle');
}

function updateNetworkUI() {
    const btnText = document.getElementById('currentNetworkText'); if (!btnText) return;
    if (userNetwork === 'jazz_tv') { btnText.innerHTML = "Jazz User"; document.documentElement.style.setProperty('--primary-color', '#ff0055'); }
    else { btnText.innerHTML = "Zong User"; document.documentElement.style.setProperty('--primary-color', '#8dc63f'); }
}

const networkBtn = document.getElementById('networkSwitcherBtn'); if (networkBtn) networkBtn.onclick = () => selectNetwork(userNetwork === 'jazz_tv' ? 'zong_tv' : 'jazz_tv');

// ==========================================
// TOUCH GESTURES + PC KEYBOARD SHORTCUTS
// ==========================================
let touchStartX = 0, touchStartY = 0, touchMode = null, startValue = 0, currentBrightness = 100, gestureTimeout;
let currentCropState = 0;

function initGestures() {
    const videoContainer = document.getElementById('videoPlayerContainer'); const indicator = document.getElementById('gestureIndicator');
    const icon = document.getElementById('gestureIcon'); const text = document.getElementById('gestureText');
    if (!videoContainer || !indicator) return;

    videoContainer.addEventListener('touchstart', function (e) {
        if (!player || !player.fullscreen.active) return;
        if (e.target.closest('.plyr__controls') || e.target.closest('.mx-top-bar') || e.target.closest('.smart-controls-overlay') || e.target.closest('.fs-channel-list-overlay')) return;
        const touch = e.touches[0]; touchStartX = touch.clientX; touchStartY = touch.clientY;
        const rect = videoContainer.getBoundingClientRect();
        if (touchStartX < (rect.left + rect.width / 2)) { touchMode = 'brightness'; startValue = currentBrightness; }
        else { touchMode = 'volume'; startValue = player.volume; }
    }, { passive: false });

    videoContainer.addEventListener('touchmove', function (e) {
        if (!touchMode || !player || !player.fullscreen.active) return;
        e.preventDefault(); const deltaY = touchStartY - e.touches[0].clientY;
        if (touchMode === 'volume') {
            let newVol = Math.max(0, Math.min(1, startValue + (deltaY * 0.5 / 100))); player.volume = newVol;
            indicator.style.display = 'flex'; icon.className = `bx ${newVol === 0 ? 'bx-volume-mute' : 'bx-volume-full'}`; text.textContent = Math.round(newVol * 100) + '%';
        } else if (touchMode === 'brightness') {
            let newBright = Math.max(10, Math.min(100, startValue + (deltaY * 0.5))); currentBrightness = newBright;
            const overlay = document.getElementById('brightnessOverlay'); if (overlay) overlay.style.opacity = 1 - (newBright / 100);
            indicator.style.display = 'flex'; icon.className = 'bx bx-sun'; text.textContent = Math.round(newBright) + '%';
        }
    }, { passive: false });

    videoContainer.addEventListener('touchend', function () { touchMode = null; clearTimeout(gestureTimeout); gestureTimeout = setTimeout(() => { indicator.style.display = 'none'; }, 800); });
}

document.addEventListener('keydown', function (e) {
    if (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA') return;
    if (!player) return;
    if (e.code === 'Space') { e.preventDefault(); player.togglePlay(); }
    else if (e.key === 'f' || e.key === 'F') { e.preventDefault(); player.fullscreen.toggle(); }
    else if (e.key === 'm' || e.key === 'M') { e.preventDefault(); player.muted = !player.muted; }
    else if (e.key === 'ArrowDown' || e.key === 'ArrowRight') {
        const list = channelLists[activeCategory] || [];
        const idx = list.findIndex(c => c.id === currentChannelId);
        if (list.length > 0) loadChannel(list[(idx + 1) % list.length]);
    } else if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') {
        const list = channelLists[activeCategory] || [];
        const idx = list.findIndex(c => c.id === currentChannelId);
        if (list.length > 0) loadChannel(list[(idx - 1 + list.length) % list.length]);
    }
});

function showFsChannelName(name) {
    const nameOverlay = document.getElementById('fsChannelNameOverlay');
    if (nameOverlay && player && player.fullscreen.active) { nameOverlay.textContent = name; nameOverlay.classList.add('show'); setTimeout(() => nameOverlay.classList.remove('show'), 3500); }
}

function toggleFsChannelList() {
    const listOverlay = document.getElementById('fsChannelListOverlay');
    if (listOverlay) { listOverlay.classList.toggle('active'); if (listOverlay.classList.contains('active')) renderFsChannelList(); }
}

function renderFsChannelList() {
    const container = document.getElementById('fsChannelListItems'); if (!container) return; container.innerHTML = '';
    let channelsToRender = channelLists[activeCategory] || channelLists['all'] || [];
    channelsToRender.forEach(ch => {
        const item = document.createElement('div'); item.className = `fs-channel-item ${ch.id === currentChannelId ? 'active' : ''}`;
        item.textContent = ch.name; item.onclick = () => { loadChannel(ch); if (window.innerWidth < 768) toggleFsChannelList(); }; container.appendChild(item);
    });
}

function setupSmartControls() {
    const overlay = document.getElementById('smartControlsOverlay'); if (overlay) overlay.style.display = 'flex';
    const qBtn = document.getElementById('qualityToggleBtn');
    if (qBtn) qBtn.onclick = function () { const qContainer = document.getElementById('qualityControls'); if (qContainer) { this.classList.toggle('active'); qContainer.style.display = qContainer.style.display === 'none' ? 'flex' : 'none'; } };
    const cropBtn = document.getElementById('cropBtn'); const cropModes = ['contain', 'fill', 'cover']; const cropLabels = ['Fit Screen', 'Stretch', 'Crop Zoom']; const cropIcons = ['bx-collapse', 'bx-move-horizontal', 'bx-crop'];
    if (cropBtn) cropBtn.onclick = function () {
        currentCropState = (currentCropState + 1) % 3; const videoEl = document.getElementById('mainPlayer');
        if (videoEl) { videoEl.style.setProperty('object-fit', cropModes[currentCropState], 'important'); this.innerHTML = `<i class='bx ${cropIcons[currentCropState]}'></i>`; showToast(cropLabels[currentCropState], cropIcons[currentCropState]); }
    };
    const pipBtn = document.getElementById('pipBtn'); if (pipBtn) pipBtn.onclick = () => { if (player) player.pip = !player.pip; };
}

function exitFullscreen() { if (player && player.fullscreen.active) player.fullscreen.exit(); }

// ==========================================
// DATA SYNC & ADAPTIVE PLAYER
// ==========================================
function isOnboardingBlocking() {
    const netOv = document.getElementById('networkModalOverlay');
    const accOv = document.getElementById('accountOverlay');
    const netOpen = netOv && getComputedStyle(netOv).display !== 'none';
    const accOpen = accOv && getComputedStyle(accOv).display !== 'none';
    return netOpen || accOpen || !localStorage.getItem('markoking_username');
}

function resolvePrimaryUrl(ch) {
    if (!ch) return '';
    const f = (ch.fast_link || '').trim();
    const m = (ch.main_link || '').trim();
    const b = (ch.base_link || '').trim();
    return f || m || b;
}

function resolveBackupUrl(ch) {
    if (!ch) return '';
    const primary = resolvePrimaryUrl(ch);
    const candidates = [(ch.main_link || '').trim(), (ch.base_link || '').trim(), (ch.fast_link || '').trim()];
    return candidates.find(u => u && u !== primary) || '';
}

function getNetworkProfile() {
    const conn = navigator.connection || navigator.mozConnection || navigator.webkitConnection;
    const eff = (conn && conn.effectiveType) ? conn.effectiveType : '';
    const downlink = (conn && typeof conn.downlink === 'number' && conn.downlink > 0) ? conn.downlink : null;
    const saveData = Boolean(conn && conn.saveData);

    if (saveData || eff === 'slow-2g' || eff === '2g' || (downlink !== null && downlink < 1.2)) {
        return { label: 'Low-Data Net', estimateBps: 450000, maxHeight: 360 };
    }
    if (eff === '3g' || (downlink !== null && downlink < 3.5)) {
        return { label: 'Balanced Net', estimateBps: 1300000, maxHeight: 480 };
    }
    return { label: 'Fast Net', estimateBps: 3500000, maxHeight: 2160 };
}

window.skipSyncTriggered = false;
window.skipSync = function () {
    window.skipSyncTriggered = true;
    const ov = document.getElementById('syncDataOverlay');
    if (ov) ov.style.display = 'none';
    processChannelsData(); renderCategoryButtons(); renderChannels(activeCategory); updateBellBadge();
    showToast("Playing with cached channels", "bx-check-circle");
};

async function startDataSync(showBlockingOverlay = false) {
    window.skipSyncTriggered = false;
    const syncOv = document.getElementById('syncDataOverlay');
    const syncBar = document.getElementById('syncProgressBar');
    let syncInterval = null;
    if (showBlockingOverlay && syncOv) {
        syncOv.style.display = 'flex';
        let progress = 20;
        if (syncBar) syncBar.style.width = progress + '%';
        syncInterval = setInterval(() => {
            progress = Math.min(90, progress + 15);
            if (syncBar) syncBar.style.width = progress + '%';
        }, 200);
    }

    try {
        const controller = new AbortController();
        const timeoutId = setTimeout(() => controller.abort(), 5000);
        const response = await fetch('api.php?action=get_channels', { signal: controller.signal });
        clearTimeout(timeoutId);
        const freshData = await response.json();
        if (syncInterval) clearInterval(syncInterval);
        if (syncBar) syncBar.style.width = '100%';
        if (syncOv) syncOv.style.display = 'none';

        if (!window.skipSyncTriggered && Array.isArray(freshData) && freshData.length > 0) {
            allChannels = freshData;
            localStorage.setItem('markoking_offline_channels', JSON.stringify(freshData));
            processChannelsData();
            renderCategoryButtons();
            renderChannels(activeCategory);
            updateBellBadge();
        }
    } catch (e) {
        if (syncInterval) clearInterval(syncInterval);
        if (syncOv) syncOv.style.display = 'none';
    }
}

function processChannelsData() {
    channelLists = {};
    const filteredChannels = allChannels.filter(c => c.network === userNetwork);
    channelLists['all'] = [];
    channelLists['favorites'] = [];
    filteredChannels.forEach(channel => {
        channel.primary_url = resolvePrimaryUrl(channel);
        channel.backup_url = resolveBackupUrl(channel);
        const cat = (channel.main_category || 'others').toLowerCase();
        channelLists[cat] = channelLists[cat] || [];
        channelLists[cat].push(channel);
        channelLists['all'].push(channel);
        if (favoriteIds.includes(channel.id)) channelLists['favorites'].push(channel);
    });
}

function forcePlay() {
    if (isUserBlocked || !player) return;
    const p = player.play();
    if (p !== undefined) {
        p.catch((err) => {
            if (err && err.name === 'NotAllowedError' && !player.muted) {
                player.muted = true;
                const retry = player.play();
                if (retry !== undefined) {
                    retry.then(() => showToast("Audio muted for autoplay — tap volume to unmute", "bx-volume-mute"))
                         .catch(() => showToast("Video chalane ke liye Play button dabayein", "bx-play-circle"));
                }
            } else {
                showToast("Video chalane ke liye Play button dabayein", "bx-play-circle");
            }
        });
    }
}

function initPlayer() {
    if (player || typeof Plyr === 'undefined') return;
    player = new Plyr('#mainPlayer', { controls: ['play-large', 'play', 'progress', 'current-time', 'mute', 'volume', 'fullscreen'], autoplay: true, ratio: '16:9' });
    player.on('ready', function () {
        const playerEl = document.querySelector('.plyr'); const fullscreenUI = document.getElementById('fullscreenUI');
        if (playerEl && fullscreenUI) { while (fullscreenUI.children.length > 0) playerEl.appendChild(fullscreenUI.children[0]); }
        setupSmartControls();
    });
    player.on('enterfullscreen', function () {
        if (screen.orientation && screen.orientation.lock) screen.orientation.lock("landscape").catch(() => {});
        const cropBtn = document.getElementById('cropBtn'); if (cropBtn) cropBtn.style.display = 'flex';
        if (currentPlayingItem) showFsChannelName(currentPlayingItem.name);
    });
    player.on('exitfullscreen', function () {
        if (screen.orientation && screen.orientation.unlock) screen.orientation.unlock();
        const cropBtn = document.getElementById('cropBtn'); if (cropBtn) cropBtn.style.display = 'none';
        const listOverlay = document.getElementById('fsChannelListOverlay'); if (listOverlay) listOverlay.classList.remove('active');
    });

    const overlay = document.getElementById('premiumLoaderOverlay');
    const videoEl = document.getElementById('mainPlayer');
    player.on('waiting', () => { if (overlay) overlay.classList.add('show'); });
    player.on('playing', () => {
        if (overlay) overlay.classList.remove('show');
        hideErrorPopup();
    });
    player.on('ended', () => setTimeout(() => forcePlay(), 900));
    if (videoEl) {
        videoEl.addEventListener('error', () => {
            if (!hlsEngine && currentPlayingItem) {
                tryBackupOrShowError("Stream load nahi ho saka. Dubara try karein.");
            }
        });
    }
    initGestures();
}

function tryBackupOrShowError(message) {
    const overlay = document.getElementById('premiumLoaderOverlay');
    if (currentPlayingItem && !usingBackupStream) {
        const backup = resolveBackupUrl(currentPlayingItem);
        if (backup) {
            usingBackupStream = true;
            showToast("Switching to backup stream...", "bx-refresh");
            loadStreamUrl(backup);
            return;
        }
    }
    if (overlay) overlay.classList.remove('show');
    showErrorPopup("Stream Error", message, "bx-error-circle");
}

function renderPlayerQualityMenu() {
    const container = document.getElementById('qualityControls');
    if (!container) return;
    const netProfile = getNetworkProfile();
    const autoBadge = activeAdaptiveHeight > 0 ? `${activeAdaptiveHeight}p` : netProfile.label;

    let html = `<div class="quality-header">Adaptive Quality (${escapeHtml(netProfile.label)})</div>`;
    html += `<button class="quality-btn ${selectedLevelIndex === -1 ? 'active' : ''}" data-level="-1">
        <span><i class='bx bx-slider-alt'></i> Auto</span>
        <small style="opacity:0.85;">${escapeHtml(autoBadge)}</small>
    </button>`;

    availableQualityLevels.forEach(lvl => {
        const isActive = selectedLevelIndex === lvl.index;
        html += `<button class="quality-btn ${isActive ? 'active' : ''}" data-level="${lvl.index}">
            <span>${escapeHtml(lvl.label)}</span>
            <small style="opacity:0.7;">${lvl.kbps ? lvl.kbps + ' kbps' : ''}</small>
        </button>`;
    });

    container.innerHTML = html;
    container.querySelectorAll('.quality-btn').forEach(btn => {
        btn.onclick = () => {
            const idx = parseInt(btn.dataset.level, 10);
            applyHlsQualityLevel(isNaN(idx) ? -1 : idx);
        };
    });
}

function applyHlsQualityLevel(levelIndex) {
    selectedLevelIndex = levelIndex;
    const qControls = document.getElementById('qualityControls');
    const qBtn = document.getElementById('qualityToggleBtn');
    if (qControls) qControls.style.display = 'none';
    if (qBtn) qBtn.classList.remove('active');

    if (hlsEngine) {
        hlsEngine.currentLevel = levelIndex;
        if (levelIndex === -1) {
            const prof = getNetworkProfile();
            hlsEngine.autoLevelCapping = -1;
            if (prof.maxHeight < 2160 && hlsEngine.levels && hlsEngine.levels.length > 1) {
                const capIdx = hlsEngine.levels.findIndex(l => l.height > prof.maxHeight);
                if (capIdx > 0) hlsEngine.autoLevelCapping = capIdx - 1;
            }
            showToast(`Auto Quality (${prof.label})`, "bx-slider-alt");
        } else {
            const picked = availableQualityLevels.find(l => l.index === levelIndex);
            showToast(`Quality: ${picked ? picked.label : 'Custom'}`, "bx-check-circle");
        }
    }
    renderPlayerQualityMenu();
}

function loadStreamUrl(streamUrl) {
    if (!streamUrl || !player || isUserBlocked) return;
    const videoEl = document.getElementById('mainPlayer');
    if (!videoEl) return;

    const loader = document.getElementById('premiumLoaderOverlay');
    if (loader) loader.classList.add('show');

    selectedLevelIndex = -1;
    availableQualityLevels = [];
    activeAdaptiveHeight = 0;
    hlsRecoveryAttempts = 0;

    if (hlsEngine) {
        hlsEngine.destroy();
        hlsEngine = null;
    }

    const isHlsStream = /\.m3u8(\?|$)/i.test(streamUrl) || streamUrl.toLowerCase().includes('m3u8');
    if (isHlsStream && typeof Hls !== 'undefined' && Hls.isSupported()) {
        const netProfile = getNetworkProfile();
        hlsEngine = new Hls({
            enableWorker: true,
            lowLatencyMode: true,
            startLevel: -1,
            abrEwmaDefaultEstimate: netProfile.estimateBps,
            abrBandWidthFactor: 0.85,
            abrBandWidthUpFactor: 0.7,
            capLevelToPlayerSize: true,
            maxBufferLength: 18,
            maxMaxBufferLength: 36,
            manifestLoadingTimeOut: 12000,
            fragLoadingTimeOut: 15000
        });

        hlsEngine.loadSource(streamUrl);
        hlsEngine.attachMedia(videoEl);

        hlsEngine.on(Hls.Events.MANIFEST_PARSED, (_, data) => {
            const seenHeights = new Set();
            const parsed = [];
            (data.levels || hlsEngine.levels || []).forEach((lvl, idx) => {
                const h = lvl.height || 0;
                if (h > 0 && !seenHeights.has(h)) {
                    seenHeights.add(h);
                    parsed.push({
                        index: idx,
                        height: h,
                        label: `${h}p`,
                        kbps: lvl.bitrate ? Math.round(lvl.bitrate / 1000) : 0
                    });
                }
            });
            parsed.sort((a, b) => b.height - a.height);
            availableQualityLevels = parsed;
            if (hlsEngine.currentLevel >= 0 && hlsEngine.levels[hlsEngine.currentLevel]) {
                activeAdaptiveHeight = hlsEngine.levels[hlsEngine.currentLevel].height || 0;
            }
            renderPlayerQualityMenu();
            forcePlay();
        });

        hlsEngine.on(Hls.Events.LEVEL_SWITCHED, (_, data) => {
            const lvl = hlsEngine && hlsEngine.levels ? hlsEngine.levels[data.level] : null;
            if (lvl && lvl.height) {
                activeAdaptiveHeight = lvl.height;
                renderPlayerQualityMenu();
            }
        });

        hlsEngine.on(Hls.Events.ERROR, (_, data) => {
            if (!data.fatal) return;
            if (data.type === Hls.ErrorTypes.NETWORK_ERROR && hlsRecoveryAttempts < 2) {
                hlsRecoveryAttempts += 1;
                setTimeout(() => { if (hlsEngine) hlsEngine.startLoad(); }, 1500);
            } else if (data.type === Hls.ErrorTypes.MEDIA_ERROR && hlsRecoveryAttempts < 2) {
                hlsRecoveryAttempts += 1;
                hlsEngine.recoverMediaError();
            } else {
                tryBackupOrShowError("Channel stream offline hai ya network slow hai.");
            }
        });
    } else {
        videoEl.removeAttribute('src');
        videoEl.src = streamUrl;
        videoEl.load();
        renderPlayerQualityMenu();
        forcePlay();
    }
}

function loadChannel(channel) {
    if (!player || !channel || isUserBlocked) return;
    currentPlayingItem = channel;
    currentChannelId = channel.id;
    usingBackupStream = false;

    document.querySelectorAll('.channel-item').forEach(el => el.classList.toggle('active', el.dataset.id === channel.id));
    const catTitle = document.getElementById('categoryTitleText');
    if (catTitle) catTitle.textContent = channel.name;
    if (player.fullscreen.active) {
        showFsChannelName(channel.name);
        renderFsChannelList();
    }

    const streamUrl = resolvePrimaryUrl(channel);
    if (streamUrl) {
        loadStreamUrl(streamUrl);
    } else {
        showErrorPopup("No Stream Link", "Is channel ka stream URL maujood nahi hai.", "bx-error-circle");
    }
    sendHeartbeat();
}

function buildChannelCard(ch) {
    const item = document.createElement('div');
    item.className = `channel-item ${ch.id === currentChannelId ? 'active' : ''}`;
    item.dataset.id = ch.id;

    const favBtn = document.createElement('button');
    const isFav = favoriteIds.includes(ch.id);
    favBtn.className = `fav-star-btn ${isFav ? 'fav-active' : ''}`;
    favBtn.innerHTML = `<i class='bx ${isFav ? 'bxs-star' : 'bx-star'}'></i>`;
    favBtn.onclick = (e) => toggleFavorite(ch.id, e);

    const img = document.createElement('img');
    img.className = 'channel-logo';
    img.src = ch.logo;
    img.alt = ch.name;

    const nameDiv = document.createElement('div');
    nameDiv.className = 'channel-name';
    nameDiv.textContent = ch.name;

    item.appendChild(favBtn);
    item.appendChild(img);
    item.appendChild(nameDiv);
    item.onclick = () => loadChannel(ch);
    return item;
}

function renderChannels(category) {
    activeCategory = category;
    const grid = document.getElementById('channelGrid'); if (!grid) return; grid.innerHTML = '';
    document.querySelectorAll('.category-button').forEach(btn => btn.classList.toggle('active', btn.dataset.category === category));
    const channelsToRender = channelLists[category] || [];
    channelsToRender.forEach(ch => grid.appendChild(buildChannelCard(ch)));
    if (channelsToRender.length > 0 && !currentChannelId && !isOnboardingBlocking()) {
        loadChannel(channelsToRender[0]);
    }
}

function renderCategoryButtons() {
    const nav = document.getElementById('categoryNav'); if (!nav) return; nav.innerHTML = '';
    Object.keys(categories).forEach(key => {
        if (channelLists[key] && channelLists[key].length > 0) {
            const btn = document.createElement('button');
            btn.className = `category-button ${key === activeCategory ? 'active' : ''}`;
            btn.textContent = categories[key];
            btn.dataset.category = key;
            btn.onclick = () => renderChannels(key);
            nav.appendChild(btn);
        }
    });
}

async function initMarkoKingApp() {
    forceHidePreloader();
    try { initTheme(); } catch (e) {}
    try { if (!player) initPlayer(); } catch (e) {}

    let cachedData = localStorage.getItem('markoking_offline_channels');
    if (cachedData) { try { allChannels = JSON.parse(cachedData); } catch (e) { allChannels = getHardcodedChannels(); } }
    else { allChannels = getHardcodedChannels(); }

    processChannelsData();
    renderCategoryButtons();
    renderChannels(activeCategory);
    updateBellBadge();

    if (navigator.onLine) startDataSync(false);

    checkAppVersion();
    checkAdminPopups();
}

function startApp() { checkNetworkSelection(); }
if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', startApp); else startApp();

function getHardcodedChannels() {
    return [
        { id: "ch_ptv_sports", name: "PTV Sports", network: "jazz_tv", main_category: "sports", logo: "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/1750321954030.webp?id=31", base_link: "", fast_link: "https://cdn22lhr.tamashaweb.com:8087/jazzauth/PTVSports-abr/playlist.m3u8" },
        { id: "ch_ary_news", name: "ARY News", network: "jazz_tv", main_category: "news", logo: "https://canvas.tamashaweb.com/jazzlive/uploads/channels/1684242189-logo.webp?id=58", base_link: "", fast_link: "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/ARYnews-abr/playlist.m3u8" },
        { id: "z_madni", name: "Madni Channel", network: "zong_tv", main_category: "islamic", logo: "https://images.mjunoon.tv:8181/logo/Madni-TV-mjunoon.webp", base_link: "", fast_link: "https://cdn5.mjunoon.tv:8087/web/Madni-121/live/121H/chunks.m3u8" },
        { id: "z_samaa", name: "Samaa TV", network: "zong_tv", main_category: "news", logo: "https://images.mjunoon.tv:8181/logo/samaa-tv-mjunoon.webp", base_link: "", fast_link: "https://cdn5.mjunoon.tv:8087/web/SAMAA-173/live/173H/chunks.m3u8" }
    ];
}
