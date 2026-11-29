const categories = {
    'all': "All Channels", 'news': "News", 'sports': "Sports", 'drama': "Drama", 
    'movies': "Movies", 'islamic': "Islamic", 'music': "Music", 'others': "Others"
};

let activeCategory = 'all'; 
let currentChannelId = null;
let player = null; 
let hlsEngine = null; 
let bufferingTimer = null; 
let currentPlayingItem = null; 
let currentQuality = 'auto'; 
let ignoreSlowNetPopup = false; 

let allChannels = [];
let channelLists = {};

let userNetwork = null;
try { userNetwork = localStorage.getItem('markoking_network'); } catch(e) {}

let currentUserId = localStorage.getItem('markoking_userid');
if (!currentUserId) {
    currentUserId = Math.floor(100000 + Math.random() * 900000).toString();
    localStorage.setItem('markoking_userid', currentUserId);
}

function saveLocalNotification(p, msgType, msgTitle) {
    let notifs = JSON.parse(localStorage.getItem('markoking_notifs') || '[]');
    let newNotif = {
        id: p.id || new Date().getTime(), title: msgTitle, msg: p.msg || p, type: msgType, date: new Date().toLocaleString(),
        media_url: p.media_url || '', media_type: p.media_type || 'none', link: p.link || '', isRead: false
    };

    let exists = notifs.some(n => (n.id === newNotif.id && n.id !== undefined) || (n.msg === newNotif.msg && n.title === newNotif.title));
    if(!exists) {
        notifs.unshift(newNotif);
        if(notifs.length > 30) notifs.pop(); 
        localStorage.setItem('markoking_notifs', JSON.stringify(notifs));
        updateBellBadge(); 
    }
}

function updateBellBadge() {
    let notifs = JSON.parse(localStorage.getItem('markoking_notifs') || '[]');
    let unreadCount = notifs.filter(n => !n.isRead).length;
    let badge = document.getElementById('userNotifBadge');
    if(badge) {
        if(unreadCount > 0) { badge.style.display = 'inline-block'; badge.innerText = unreadCount; } 
        else { badge.style.display = 'none'; }
    }
}

function openNotifications(e) {
    if(e) e.preventDefault();
    let notifs = JSON.parse(localStorage.getItem('markoking_notifs') || '[]');
    notifs.forEach(n => n.isRead = true);
    localStorage.setItem('markoking_notifs', JSON.stringify(notifs));
    updateBellBadge(); 
    
    let container = document.getElementById('notifListContainer');
    container.innerHTML = '';
    if(notifs.length === 0) {
        container.innerHTML = '<div style="text-align: center; color: #888; padding: 20px;">No notifications yet.</div>';
    } else {
        notifs.forEach(n => {
            let icon = (n.type === 'update') ? 'bx-refresh' : ((n.type === 'global') ? 'bx-broadcast' : 'bx-message-dots');
            let color = (n.type === 'update') ? '#00FFFF' : ((n.type === 'global') ? '#ffaa00' : 'var(--primary-color)');
            let safeObj = encodeURIComponent(JSON.stringify(n));
            container.innerHTML += `<div onclick="reopenNotification('${safeObj}')" style="background: rgba(0,0,0,0.3); border-left: 3px solid ${color}; padding: 10px; margin-bottom: 10px; border-radius: 5px; cursor: pointer; transition:0.2s;">
                <div style="color: ${color}; font-weight: bold; margin-bottom: 5px;"><i class='bx ${icon}'></i> ${n.title} <span style="float:right; font-size:10px; color:#666;">${n.date}</span></div>
                <div style="font-size: 13px; color: #ccc;">${n.msg}</div>
                <div style="font-size: 11px; color: #00FFFF; text-align:right; margin-top:5px;">Click to view <i class='bx bx-right-arrow-alt'></i></div>
            </div>`;
        });
    }
    
    let overlay = document.getElementById('notifPanelOverlay');
    overlay.style.display = 'flex'; setTimeout(() => overlay.classList.add('show'), 10);
    let dropdowns = document.getElementsByClassName("dropdown-content");
    for (let i = 0; i < dropdowns.length; i++) { dropdowns[i].classList.remove('show'); }
}

window.reopenNotification = function(encodedObj) {
    closeNotifications();
    let n = JSON.parse(decodeURIComponent(encodedObj));
    if(n.type === 'update') { showUpdatePopup(); } 
    else { let p = { id: n.id, msg: n.msg, media_url: n.media_url, media_type: n.media_type, link: n.link }; showAdminPopup(p); }
};

function closeNotifications() {
    let overlay = document.getElementById('notifPanelOverlay');
    overlay.classList.remove('show'); setTimeout(() => overlay.style.display = 'none', 300);
}

let pendingVersion = null;

function checkAppVersion() {
    fetch('api.php?action=check_version')
    .then(r => r.json()).then(data => {
        let localV = localStorage.getItem('markoking_app_version') || "1.0";
        if(data.version && data.version !== localV) {
            saveLocalNotification({msg: "Naya version " + data.version + " aa gaya hai. Update zarur karein!"}, "update", "App Update");
            showUpdatePopup(data.version);
        }
    }).catch(e => console.log(e));
}

function showUpdatePopup(newV = null) {
    pendingVersion = newV || new Date().getTime(); 
    let pop = document.getElementById('updatePopup'); let overlay = document.getElementById('custom-error-overlay');
    if(pop && overlay) { overlay.style.display = 'block'; pop.style.display = 'block'; setTimeout(() => pop.classList.add('active'), 10); }
}

function closeUpdatePopup() {
    let pop = document.getElementById('updatePopup'); let overlay = document.getElementById('custom-error-overlay');
    if(pop) pop.classList.remove('active');
    setTimeout(() => {
        if(pop) pop.style.display = 'none';
        if(overlay && !document.getElementById('custom-error-popup').classList.contains('active') && !document.getElementById('slow-net-popup').classList.contains('active')) { overlay.style.display = 'none'; }
    }, 300);
}

function promptUpdate(e) {
    if(e) e.preventDefault();
    let dropdowns = document.getElementsByClassName("dropdown-content");
    for (let i = 0; i < dropdowns.length; i++) { dropdowns[i].classList.remove('show'); }
    showUpdatePopup();
}

function executeUpdate() {
    showToast("Update ho raha hai...", "bx-loader-circle bx-spin");
    if(pendingVersion) localStorage.setItem('markoking_app_version', pendingVersion);
    if ('serviceWorker' in navigator) {
        navigator.serviceWorker.getRegistrations().then(function(registrations) { for(let registration of registrations) { registration.unregister(); } });
    }
    if ('caches' in window) { caches.keys().then((names) => { names.forEach(name => { caches.delete(name); }); }); }
    setTimeout(() => {
        let v = pendingVersion || new Date().getTime();
        window.location.href = window.location.origin + window.location.pathname + "?v=" + v;
    }, 1500);
}

setInterval(checkAppVersion, 60000);

if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => { navigator.serviceWorker.register('./sw.js').catch(err => console.log('SW Reg Failed:', err)); });
}

let deferredPrompt;
window.addEventListener('beforeinstallprompt', (e) => { 
    e.preventDefault(); 
    deferredPrompt = e; 
});

function installPWA() {
    if (deferredPrompt) { 
        deferredPrompt.prompt(); 
        deferredPrompt.userChoice.then((choiceResult) => { deferredPrompt = null; }); 
    } else { 
        showToast("Mobile & PC par install karne ke liye Chrome menu (3 dots) se 'Add to Home screen' dabayein.", "bx-mobile-vibration"); 
    }
}

function showToast(message, icon = "bx-info-circle") {
    const container = document.getElementById('toast-container'); if (!container) return;
    const toast = document.createElement('div'); toast.className = 'toast-msg'; toast.innerHTML = `<i class='bx ${icon}'></i> ${message}`;
    container.appendChild(toast); setTimeout(() => { toast.style.opacity = '0'; setTimeout(() => toast.remove(), 300); }, 3500);
}

function initTheme() {
    const savedTheme = localStorage.getItem('markoking_theme');
    if (savedTheme === 'light') document.body.classList.add('light-theme'); else document.body.classList.remove('light-theme');
}

function toggleTheme(e) {
    if(e) e.preventDefault(); document.body.classList.toggle('light-theme'); const isLight = document.body.classList.contains('light-theme');
    try { localStorage.setItem('markoking_theme', isLight ? 'light' : 'dark'); } catch(e){} toggleDropdown();
}

function showErrorPopup(title, message, iconClass) {
    const overlay = document.getElementById('custom-error-overlay'); const popup = document.getElementById('custom-error-popup');
    if(!overlay || !popup) return;
    document.getElementById('error-title').textContent = title; document.getElementById('error-message').textContent = message; document.getElementById('error-icon').className = `bx ${iconClass}`;
    overlay.style.display = 'block'; popup.style.display = 'block'; setTimeout(() => { popup.classList.add('active'); }, 10);
    document.getElementById('error-retry-btn').onclick = () => {
        if (navigator.onLine) { hideErrorPopup(); forcePlay(); } else { showToast("Internet is still disconnected!", "bx-x-circle"); }
    };
}

function hideErrorPopup() {
    const popup = document.getElementById('custom-error-popup'); const overlay = document.getElementById('custom-error-overlay');
    if(popup) popup.classList.remove('active'); setTimeout(() => { if(overlay) overlay.style.display = 'none'; if(popup) popup.style.display = 'none'; }, 300);
}

function toggleDropdown() { document.getElementById("headerDropdown").classList.toggle("show"); }
window.onclick = function(event) {
    if (!event.target.matches('.header-menu-btn') && !event.target.matches('.bx-dots-vertical-rounded')) {
        let dropdowns = document.getElementsByClassName("dropdown-content");
        for (let i = 0; i < dropdowns.length; i++) { if (dropdowns[i].classList.contains('show')) dropdowns[i].classList.remove('show'); }
    }
}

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
    if(e) e.preventDefault(); const overlay = document.getElementById('aboutOverlay'); if (overlay) { overlay.style.display = 'flex'; void overlay.offsetWidth; overlay.classList.add('show'); }
}
function closeAboutPopup() {
    const overlay = document.getElementById('aboutOverlay'); if (overlay) { overlay.classList.remove('show'); setTimeout(() => { overlay.style.display = 'none'; }, 400); }
}

function shareApp(e) {
    if(e) e.preventDefault();
    if (navigator.share) { navigator.share({ title: 'MarkoKING Live TV', text: 'Enjoy Free Live Sports, News & TV Channels on MarkoKING TV! Check it out now:', url: window.location.href });
    } else { navigator.clipboard.writeText(window.location.href).then(() => { showToast("App Link Copied!", "bx-check-circle"); }); }
}

function openDownloadLink(e) {
    if(e) e.preventDefault();
    const urlPath = "www.mediafire.com/file/31y8cmao35qfj8q/MarkoKING_Tv.apk/file";
    const intentUrl = "intent://" + urlPath + "#Intent;scheme=https;package=com.android.chrome;end"; const normalUrl = "https://" + urlPath;
    if (/Android/i.test(navigator.userAgent)) { window.location.href = intentUrl; setTimeout(() => { window.open(normalUrl, '_blank'); }, 1500); } 
    else { window.open(normalUrl, '_blank'); }
}

function checkAdminPopups() {
    let userId = localStorage.getItem('markoking_userid');
    if(!userId) return;
    fetch('api.php?action=check_popups&userid=' + encodeURIComponent(userId))
    .then(r => r.json()).then(data => {
        if(data.popups && data.popups.length > 0) {
            data.popups.forEach(p => {
                 let msgType = (p.target === 'all') ? 'global' : 'admin';
                 let msgTitle = (p.target === 'all') ? 'Global Notification' : 'Admin Reply';
                 saveLocalNotification(p, msgType, msgTitle);
                 showAdminPopup(p); 
            });
        }
    });
}
setInterval(checkAdminPopups, 10000);

function showAdminPopup(p) {
     if(p.media_type && p.media_type !== 'none' && p.media_url) {
         if(p.media_type === 'image') {
             let img = new Image(); img.src = p.media_url; img.style.width = '100%'; img.style.borderRadius = '10px';
             img.onload = () => { displayPopupContent(p, img); }; img.onerror = () => { displayPopupContent(p, null); }; 
         } else if(p.media_type === 'video') {
             let vid = document.createElement('video');
             vid.src = p.media_url; vid.style.width = '100%'; vid.style.maxHeight = '200px'; vid.style.objectFit = 'contain'; vid.style.borderRadius = '10px'; vid.controls = true;
             
             vid.muted = false; 
             vid.playsInline = true;
             
             vid.onplay = () => { 
                 if(player && !player.muted) { window.playerWasMutedByAd = true; player.muted = true; }
             };

             vid.oncanplay = () => { 
                 displayPopupContent(p, vid); 
                 let playPromise = vid.play();
                 if (playPromise !== undefined) {
                     playPromise.catch(e => {
                         console.log("Browser Blocked Autoplay", e);
                         vid.muted = true; vid.play(); 
                         showToast("Tap video to unmute", "bx-volume-mute");
                     });
                 }
             };
             vid.onerror = () => { displayPopupContent(p, null); };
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
     if(mediaBox) {
         mediaBox.innerHTML = '';
         if(mediaEl) { mediaBox.style.display = 'block'; mediaBox.appendChild(mediaEl); } else { mediaBox.style.display = 'none'; }
     }
     
     let linkBox = document.getElementById('adminPopupLink');
     if(linkBox) {
         linkBox.innerHTML = '';
         if(p.link && p.link.trim() !== '') {
             let href = p.link.startsWith('http') ? p.link : 'https://' + p.link;
             linkBox.innerHTML = `<a href="${href}" target="_blank" class="wel-btn btn-dl" style="width:100%; margin-bottom:15px; background:var(--primary-color); color:#000; text-decoration:none;"><i class='bx bx-link-external'></i> Open Link</a>`;
         }
     }
     
     pop.style.display = 'block'; setTimeout(()=>pop.classList.add('active'), 10);
     let userId = localStorage.getItem('markoking_userid');
     if(p.id) { fetch('api.php?action=mark_read&userid=' + encodeURIComponent(userId) + '&id=' + p.id); }
}

function closeAdminPopup() {
    let pop = document.getElementById('adminMsgPopup'); pop.classList.remove('active'); 
    let mediaBox = document.getElementById('adminPopupMedia'); if(mediaBox) mediaBox.innerHTML = ''; 
    
    if(player && window.playerWasMutedByAd) {
        player.muted = false;
        window.playerWasMutedByAd = false;
    }
    
    setTimeout(()=>pop.style.display='none',300);
}

function sendQuickReply() {
    let replyText = document.getElementById('quickReplyInput').value;
    if(!replyText) { showToast("Pehle reply likhein!", "bx-x-circle"); return; }
    
    let btn = document.getElementById('appReplyBtn');
    let oldBtn = btn.innerHTML;
    btn.innerHTML = "Sending... <i class='bx bx-loader bx-spin'></i>";
    
    sendChat("Reply from Pop-up: " + replyText, () => {
        closeAdminPopup();
        btn.innerHTML = oldBtn;
    });
}

function showChatPopup(e, prefill = "") {
    if(e) e.preventDefault(); const overlay = document.getElementById('chatOverlay');
    if (overlay) { overlay.style.display = 'flex'; void overlay.offsetWidth; overlay.classList.add('show'); if(prefill) document.getElementById('chatMsgInput').value = prefill; fetchChatHistory(); }
}

function closeChatPopup() {
    const overlay = document.getElementById('chatOverlay'); if (overlay) { overlay.classList.remove('show'); setTimeout(() => { overlay.style.display = 'none'; }, 400); }
}

function sendChat(customMsg = null, callback = null) {
    let user = localStorage.getItem('markoking_username') || "Guest";
    let userId = localStorage.getItem('markoking_userid') || "000000";
    let wa = document.getElementById('chatWaInput') ? document.getElementById('chatWaInput').value : "";
    let msg = customMsg !== null ? customMsg : document.getElementById('chatMsgInput').value;
    
    if(!msg) return showToast("Message likhein!", "bx-x-circle");
    
    let btn = document.getElementById('appChatSendBtn');
    let oldText = "";
    if(btn && customMsg === null) { oldText = btn.innerHTML; btn.innerHTML = "Sending... <i class='bx bx-loader bx-spin'></i>"; btn.disabled = true; }

    let fd = new FormData(); fd.append('action', 'send_chat'); fd.append('username', user); fd.append('userid', userId); fd.append('wa', wa); fd.append('msg', msg);
    fetch('api.php', { method: 'POST', body: fd }).then(r => r.json()).then(data => {
        showToast("Message Sent!", "bx-check-circle");
        if(document.getElementById('chatMsgInput')) document.getElementById('chatMsgInput').value = '';
        if(!customMsg) fetchChatHistory();
        if(btn && customMsg === null) { btn.innerHTML = "Sent! <i class='bx bx-check'></i>"; setTimeout(() => { btn.innerHTML = oldText; btn.disabled = false; }, 2000); }
        if(callback) callback();
    }).catch(e => { console.log(e); if(btn && customMsg === null){ btn.innerHTML = oldText; btn.disabled = false; } });
}

function fetchChatHistory() {
     let userId = localStorage.getItem('markoking_userid') || "000000";
     fetch('api.php?action=get_chat&userid=' + encodeURIComponent(userId))
     .then(r => r.json()).then(data => {
         let box = document.getElementById('chatHistory');
         if(!box) return;
         box.innerHTML = '';
         if(data.chats && data.chats.length > 0) {
             data.chats.forEach(c => {
                 let isAd = c.from_admin; let clr = isAd ? "var(--primary-color)" : "#fff";
                 let txt = isAd ? "<b>Admin:</b> " : "<b>You:</b> "; let align = isAd ? "left" : "right";
                 box.innerHTML += `<div style="color:${clr}; margin-bottom:8px; text-align:${align}; background: rgba(0,0,0,0.3); padding: 5px 10px; border-radius: 8px;">${txt} ${c.msg}</div>`;
             });
             box.scrollTop = box.scrollHeight;
         } else { box.innerHTML = '<div style="text-align: center; color: #888;">No messages yet.</div>'; }
     });
}

function searchChannels() {
    let input = document.getElementById('channelSearch').value.toLowerCase();
    let grid = document.getElementById('channelGrid'); if(!grid) return; grid.innerHTML = ''; let found = false;
    let channelsToRender = channelLists[activeCategory] || []; if(activeCategory === 'all') channelsToRender = channelLists['all'] || [];

    channelsToRender.forEach(ch => {
        if (ch.name.toLowerCase().includes(input)) {
            found = true; const item = document.createElement('div'); item.className = 'channel-item'; item.dataset.id = ch.id;
            item.innerHTML = `<img class="channel-logo" src="${ch.logo}"><div class="channel-name">${ch.name}</div>`;
            item.onclick = () => loadChannel(ch); grid.appendChild(item);
        }
    });
    if (!found) {
        grid.innerHTML = `<div class="no-channel-msg" style="grid-column: span 4; text-align: center; padding: 30px; color: #fff;">
            <p style="font-size: 16px; margin-bottom: 10px;">Channel nahi mila?</p>
            <button class="wel-btn btn-dl" onclick="showChatPopup(event, 'Please add channel: ' + document.getElementById('channelSearch').value)" style="margin: 0 auto; background: var(--primary-color);"><i class='bx bx-message-square-add'></i> Message Admin to Add</button>
        </div>`;
    }
}

function showSlowNetworkPopup() {
    if (ignoreSlowNetPopup) return; 
    let bigWifi = document.getElementById('bigWifiBlink'); if(bigWifi) bigWifi.style.display = 'block';
    const popup = document.getElementById('slow-net-popup'); const overlay = document.getElementById('custom-error-overlay');
    if(popup && overlay) { overlay.style.display = 'block'; popup.style.display = 'block'; setTimeout(() => { popup.classList.add('active'); }, 10); }
}

function hideSlowNetworkPopup() {
    let bigWifi = document.getElementById('bigWifiBlink'); if(bigWifi) bigWifi.style.display = 'none';
    const popup = document.getElementById('slow-net-popup'); const overlay = document.getElementById('custom-error-overlay');
    if(popup) popup.classList.remove('active');
    setTimeout(() => { 
        if (!document.getElementById('custom-error-popup').classList.contains('active') && !document.getElementById('updatePopup').classList.contains('active')) { overlay.style.display = 'none'; }
        if(popup) popup.style.display = 'none'; 
    }, 300);
}

function checkIgnoreStatus() { const cb = document.getElementById('dontShowAgainCb'); if (cb && cb.checked) { ignoreSlowNetPopup = true; } }
function acceptFastMode() { checkIgnoreStatus(); hideSlowNetworkPopup(); showToast("Fast Mode Activated! ⚡", "bx-bolt-circle"); setQuality('fast'); }
function declineFastMode() {
    checkIgnoreStatus(); hideSlowNetworkPopup();
    const qContainer = document.getElementById('qualityControls'); const qBtn = document.getElementById('qualityToggleBtn');
    if (qContainer && qBtn) { qBtn.classList.add('active'); qContainer.style.display = 'flex'; showToast("Manually Quality Select Karein", "bx-cog"); }
}

window.addEventListener('offline', () => showErrorPopup("No Internet", "Aapka Data ya Wi-Fi band ho gaya hai.", "bx-wifi-off"));
window.addEventListener('online', () => { hideErrorPopup(); showToast("Internet Back Online", "bx-wifi"); if(currentChannelId) forcePlay(); });

function forceHidePreloader() {
    const preloader = document.getElementById('preloader');
    if(preloader) {
        preloader.style.opacity = '0';
        setTimeout(() => { 
            preloader.style.visibility = 'hidden'; preloader.classList.add('hidden'); 
            if (!localStorage.getItem('markoking_username')) { checkUserAccount(); } 
            else { checkUserAccount(); checkWelcomePopup(); }
        }, 200); 
    }
}

function checkUserAccount() {
    const savedName = localStorage.getItem('markoking_username');
    if (!savedName) { setTimeout(() => { const accOverlay = document.getElementById('accountOverlay'); if (accOverlay) { accOverlay.style.display = 'flex'; void accOverlay.offsetWidth; accOverlay.classList.add('show'); } }, 200); 
    } else { updateAboutInfo(savedName); } fetchUserCount();
}

function saveUserAccount() {
    const input = document.getElementById('userNameInput'); const name = input.value.trim();
    if(name.length < 3) { showToast("Naam kam az kam 3 huroof ka ho!", "bx-x-circle"); return; }
    currentUserId = Math.floor(100000 + Math.random() * 900000).toString(); localStorage.setItem('markoking_userid', currentUserId); localStorage.setItem('markoking_username', name);
    const accOverlay = document.getElementById('accountOverlay'); if(accOverlay) { accOverlay.classList.remove('show'); setTimeout(() => { accOverlay.style.display = 'none'; checkWelcomePopup(); }, 400); }
    showToast(`Welcome, ${name}!`, "bx-check-circle"); updateAboutInfo(name);
    let fd = new FormData(); fd.append('username', name); fd.append('userid', currentUserId);
    fetch('api.php', { method: 'POST', body: fd }).then(r => r.json()).then(data => { if(data && data.total_users) updateUserCountUI(data.total_users); }).catch(e => console.log(e));
}

function fetchUserCount() { fetch('api.php').then(r => r.json()).then(data => { if(data && data.total_users) { updateUserCountUI(data.total_users); } }); }
function updateUserCountUI(count) { const els = document.querySelectorAll('.user-count-display'); els.forEach(el => el.innerHTML = `<i class='bx bx-group'></i> Total Family Members: ${count}`); }
function updateAboutInfo(name) {
    const aboutNameEl = document.getElementById('aboutUsername'); if(aboutNameEl) aboutNameEl.innerHTML = `<i class='bx bx-user'></i> Username: <b>${name}</b> <br><span style="font-size:12px;color:#aaa;">(ID: ${currentUserId})</span>`;
    const welNameEl = document.getElementById('welcomeUserDisplay'); if(welNameEl) welNameEl.innerHTML = `<i class='bx bx-user'></i> Hi, ${name} (ID: ${currentUserId})`;
}

function checkNetworkSelection() {
    const loaderText = document.getElementById('loaderText'); const loaderBar = document.getElementById('loaderBar');
    if (loaderText && loaderBar) { loaderBar.style.width = '100%'; loaderText.innerText = 'INITIALIZING SYSTEM: 100%'; }
    setTimeout(() => {
        if (!userNetwork) {
            forceHidePreloader(); const overlay = document.getElementById('networkModalOverlay'); if (overlay) overlay.style.display = 'flex';
            const wrapper = document.getElementById('desktop-layout-wrapper'); if (wrapper) wrapper.style.filter = 'blur(5px)';
        } else { updateNetworkUI(); initMarkoKingApp(); }
    }, 100); 
}

function selectNetwork(network) {
    const preloader = document.getElementById('preloader'); if (preloader) { preloader.style.visibility = 'visible'; preloader.style.opacity = '1'; preloader.classList.remove('hidden'); }
    setTimeout(() => {
        userNetwork = network; try { localStorage.setItem('markoking_network', network); } catch(e){}
        const overlay = document.getElementById('networkModalOverlay'); if (overlay) overlay.style.display = 'none';
        const wrapper = document.getElementById('desktop-layout-wrapper'); if (wrapper) wrapper.style.filter = 'none';
        updateNetworkUI(); activeCategory = 'all'; currentChannelId = null; initMarkoKingApp(); showToast(`Switched to ${network === 'jazz_tv' ? 'Jazz' : 'Zong'} TV!`, 'bx-check-circle');
    }, 100); 
}

function updateNetworkUI() {
    const btnText = document.getElementById('currentNetworkText'); if (!btnText) return;
    if(userNetwork === 'jazz_tv') { btnText.innerHTML = "Jazz User"; document.documentElement.style.setProperty('--primary-color', '#ff0055'); 
    } else { btnText.innerHTML = "Zong User"; document.documentElement.style.setProperty('--primary-color', '#8dc63f'); }
}

const networkBtn = document.getElementById('networkSwitcherBtn'); if (networkBtn) { networkBtn.onclick = () => { selectNetwork(userNetwork === 'jazz_tv' ? 'zong_tv' : 'jazz_tv'); }; }

let touchStartX = 0, touchStartY = 0, touchMode = null, startValue = 0, currentBrightness = 100, gestureTimeout;
let currentCropState = 0; 

function initGestures() {
    const videoContainer = document.getElementById('videoPlayerContainer'); const indicator = document.getElementById('gestureIndicator');
    const icon = document.getElementById('gestureIcon'); const text = document.getElementById('gestureText');
    if(!videoContainer || !indicator) return;

    videoContainer.addEventListener('touchstart', function(e) {
        if (!player || !player.fullscreen.active) return; 
        if(e.target.closest('.plyr__controls') || e.target.closest('.mx-top-bar') || e.target.closest('.smart-controls-overlay') || e.target.closest('.fs-channel-list-overlay')) return;
        const touch = e.touches[0]; touchStartX = touch.clientX; touchStartY = touch.clientY;
        const rect = videoContainer.getBoundingClientRect();
        if (touchStartX < (rect.left + rect.width / 2)) { touchMode = 'brightness'; startValue = currentBrightness; } 
        else { touchMode = 'volume'; startValue = player.volume; }
    }, {passive: false});

    videoContainer.addEventListener('touchmove', function(e) {
        if (!touchMode || !player || !player.fullscreen.active) return;
        e.preventDefault(); const deltaY = touchStartY - e.touches[0].clientY; 
        if (touchMode === 'volume') {
            let newVol = Math.max(0, Math.min(1, startValue + (deltaY * 0.5 / 100))); player.volume = newVol;
            showIndicator(newVol === 0 ? 'bx-volume-mute' : 'bx-volume-full', Math.round(newVol * 100) + '%');
        } else if (touchMode === 'brightness') {
            let newBright = Math.max(10, Math.min(100, startValue + (deltaY * 0.5))); currentBrightness = newBright;
            let overlayOpacity = 1 - (newBright / 100); const overlay = document.getElementById('brightnessOverlay');
            if(overlay) { overlay.style.opacity = overlayOpacity; }
            showIndicator('bx-sun', Math.round(newBright) + '%');
        }
    }, {passive: false});

    videoContainer.addEventListener('touchend', function() { touchMode = null; clearTimeout(gestureTimeout); gestureTimeout = setTimeout(() => { indicator.style.display = 'none'; }, 800); });
    function showIndicator(iconClass, valueText) { indicator.style.display = 'flex'; icon.className = `bx ${iconClass}`; text.textContent = valueText; }
}

function showFsChannelName(name) {
    const nameOverlay = document.getElementById('fsChannelNameOverlay');
    if (nameOverlay && player && player.fullscreen.active) { nameOverlay.textContent = name; nameOverlay.classList.add('show'); setTimeout(() => { nameOverlay.classList.remove('show'); }, 4000); }
}

function toggleFsChannelList() {
    const listOverlay = document.getElementById('fsChannelListOverlay');
    if(listOverlay) { listOverlay.classList.toggle('active'); if(listOverlay.classList.contains('active')) renderFsChannelList(); }
}

function renderFsChannelList() {
    const container = document.getElementById('fsChannelListItems'); if(!container) return; container.innerHTML = '';
    let channelsToRender = channelLists[activeCategory] || channelLists['all'] || [];
    channelsToRender.forEach(ch => {
        const item = document.createElement('div'); item.className = `fs-channel-item ${ch.id === currentChannelId ? 'active' : ''}`;
        item.textContent = ch.name; item.onclick = () => { loadChannel(ch); if(window.innerWidth < 768) toggleFsChannelList(); }; container.appendChild(item);
    });
}

function setupSmartControls() {
    const overlay = document.getElementById('smartControlsOverlay'); if(overlay) overlay.style.display = 'flex'; 
    const qBtn = document.getElementById('qualityToggleBtn');
    if(qBtn) { qBtn.onclick = function() { const qContainer = document.getElementById('qualityControls'); if (qContainer) { this.classList.toggle('active'); qContainer.style.display = qContainer.style.display === 'none' ? 'flex' : 'none'; } }; }
    const cropBtn = document.getElementById('cropBtn'); const cropModes = ['contain', 'fill', 'cover']; const cropLabels = ['Fit Screen', 'Stretch', 'Crop Zoom']; const cropIcons = ['bx-collapse', 'bx-move-horizontal', 'bx-crop'];
    if(cropBtn) {
        cropBtn.onclick = function() {
            currentCropState = (currentCropState + 1) % 3; const videoEl = document.getElementById('mainPlayer');
            if(videoEl) { videoEl.style.setProperty('object-fit', cropModes[currentCropState], 'important'); this.innerHTML = `<i class='bx ${cropIcons[currentCropState]}'></i>`; showToast(cropLabels[currentCropState], cropIcons[currentCropState]); }
        };
    }
    const pipBtn = document.getElementById('pipBtn'); if(pipBtn) { pipBtn.onclick = () => { if (player) player.pip = !player.pip; }; }
}

function exitFullscreen() { if(player && player.fullscreen.active) player.fullscreen.exit(); }

// ==========================================
// OFFLINE SYNC FIX WITH HANG PREVENTION
// ==========================================
function showConnecting0MB() {
    let loadingPopup = document.createElement('div');
    loadingPopup.id = 'connecting0mb';
    loadingPopup.innerHTML = `<div style="position:fixed; top:50%; left:50%; transform:translate(-50%,-50%); background:rgba(0,0,0,0.95); padding:25px; border-radius:15px; border:2px solid #00FFFF; z-index:9999999; color:#00FFFF; font-weight:bold; text-align:center; box-shadow:0 0 20px rgba(0,255,255,0.4);">
        <i class='bx bx-loader-circle bx-spin' style="font-size:35px; margin-bottom:10px;"></i><br>Connecting 0MB Mode...
    </div>`;
    document.body.appendChild(loadingPopup);

    setTimeout(() => {
        processChannelsData(); 
        renderCategoryButtons(); 
        renderChannels(activeCategory); 
        updateBellBadge();
        let oldPopup = document.getElementById('connecting0mb');
        if(oldPopup) document.body.removeChild(oldPopup);
        showToast("Playing in 0MB Offline Mode", "bx-check-circle");
    }, 1500); 
}

window.skipSyncTriggered = false;
window.skipSync = function() {
    window.skipSyncTriggered = true;
    document.getElementById('syncDataOverlay').style.display = 'none';
    showConnecting0MB(); 
}

async function startDataSync() {
    window.skipSyncTriggered = false;
    document.getElementById('syncDataOverlay').style.display = 'flex';
    let progress = 10; document.getElementById('syncProgressBar').style.width = progress + '%';
    
    let syncInterval = setInterval(() => { 
        progress += 15; 
        if(progress > 90) progress = 90; 
        document.getElementById('syncProgressBar').style.width = progress + '%'; 
    }, 200);

    try {
        const controller = new AbortController();
        const timeoutId = setTimeout(() => controller.abort(), 5000);

        let response = await fetch('api.php?action=get_channels', { signal: controller.signal });
        clearTimeout(timeoutId);
        
        let freshData = await response.json();
        clearInterval(syncInterval); 
        document.getElementById('syncProgressBar').style.width = '100%';
        
        if(!window.skipSyncTriggered && freshData && freshData.length > 0) {
            allChannels = freshData;
            localStorage.setItem('markoking_offline_channels', JSON.stringify(freshData));
            freshData.forEach(ch => { if(ch.logo) { let img = new Image(); img.src = ch.logo; } });
            
            setTimeout(() => { 
                document.getElementById('syncDataOverlay').style.display = 'none'; 
                processChannelsData(); 
                renderCategoryButtons(); 
                renderChannels(activeCategory); 
            }, 500);
        }
    } catch(e) { 
        clearInterval(syncInterval); 
        if(document.getElementById('syncDataOverlay')) document.getElementById('syncDataOverlay').style.display = 'none'; 
        
        if(!window.skipSyncTriggered) {
            showConnecting0MB();
        }
    }
}

function processChannelsData() {
    channelLists = {}; 
    const filteredChannels = allChannels.filter(c => c.network === userNetwork);
    channelLists['all'] = [];
    filteredChannels.forEach(channel => {
        channel.generated_links = {};
        let bLink = (channel.base_link || "").trim();
        let mLink = (channel.main_link || "").trim();
        let fLink = (channel.fast_link || "").trim();

        let hasBase = (bLink !== "" || mLink !== "");

        if (hasBase) {
            if (bLink !== "" && !bLink.endsWith('.m3u8')) { 
                channel.generated_links['High (HD)'] = bLink + "H/chunks.m3u8"; 
                channel.generated_links['Normal'] = bLink + "M/chunks.m3u8"; 
                channel.generated_links['Low'] = bLink + "L/chunks.m3u8";
            } else { 
                let linkToUse = mLink !== "" ? mLink : bLink; 
                channel.generated_links['High (HD)'] = linkToUse; 
                channel.generated_links['Normal'] = linkToUse; 
                channel.generated_links['Low'] = linkToUse; 
            }
        }

        if (fLink !== "") { 
            channel.generated_links['fast'] = fLink; 
        } else if (hasBase) { 
            channel.generated_links['fast'] = mLink !== "" ? mLink : bLink; 
        }
        
        channelLists[channel.main_category] = channelLists[channel.main_category] || []; 
        channelLists[channel.main_category].push(channel); 
        channelLists['all'].push(channel);
    });
}

function forcePlay() {
    if (player) { const playPromise = player.play(); if (playPromise !== undefined) { playPromise.catch((error) => { showToast("Video chalane ke liye Play button dabayein", "bx-play-circle"); }); } }
}

function initPlayer() {
    if (player) return; 
    if (typeof Plyr === 'undefined') { console.warn("Plyr not loaded!"); return; }

    player = new Plyr('#mainPlayer', { controls: ['play-large', 'play', 'progress', 'current-time', 'mute', 'volume', 'fullscreen'], autoplay: true, ratio: '16:9' });
    
    player.on('ready', function() {
        const playerEl = document.querySelector('.plyr'); const fullscreenUI = document.getElementById('fullscreenUI');
        if (playerEl && fullscreenUI) { const uiElements = Array.from(fullscreenUI.children); while (uiElements.length > 0) { playerEl.appendChild(uiElements[0]); uiElements.shift(); } }
        setupSmartControls();
    });

    player.on('enterfullscreen', function() {
        if(screen.orientation && screen.orientation.lock) screen.orientation.lock("landscape").catch(e => console.log(e));
        const cropBtn = document.getElementById('cropBtn'); if(cropBtn) cropBtn.style.display = 'flex';
        if(currentPlayingItem) showFsChannelName(currentPlayingItem.name);
        const videoEl = document.getElementById('mainPlayer');
        if(videoEl) { videoEl.style.setProperty('object-fit', 'fill', 'important'); if(cropBtn) cropBtn.innerHTML = `<i class='bx bx-move-horizontal'></i>`; currentCropState = 1; }
    });

    player.on('exitfullscreen', function() {
        if(screen.orientation && screen.orientation.unlock) screen.orientation.unlock();
        const cropBtn = document.getElementById('cropBtn'); if(cropBtn) cropBtn.style.display = 'none';
        const listOverlay = document.getElementById('fsChannelListOverlay'); if(listOverlay) listOverlay.classList.remove('active');
        const videoEl = document.getElementById('mainPlayer'); if(videoEl) { videoEl.style.setProperty('object-fit', 'contain', 'important'); currentCropState = 0; }
    });

    const overlay = document.getElementById('premiumLoaderOverlay');
    player.on('waiting', () => { 
        if(overlay) overlay.classList.add('show'); 
        bufferingTimer = setTimeout(() => {
            if (navigator.onLine && currentQuality !== 'fast' && currentPlayingItem && currentPlayingItem.generated_links['fast']) { if (!ignoreSlowNetPopup) { showSlowNetworkPopup(); } }
        }, 10000); 
    });
    
    player.on('playing', () => { if(overlay) overlay.classList.remove('show'); clearTimeout(bufferingTimer); hideErrorPopup(); hideSlowNetworkPopup(); });
    player.on('ended', () => { setTimeout(() => forcePlay(), 1000); });
    initGestures(); 
}

function getAutoQualityLink(links) {
    if (!links) return null;
    let fallback = links['Normal'] || links['fast'] || links['Main Link'] || Object.values(links)[0];
    if (navigator.connection) {
        let speed = navigator.connection.downlink; 
        if (speed >= 1.5) return links['High (HD)'] || fallback;
        else if (speed >= 0.5) return links['Normal'] || fallback;
        else return links['Low'] || links['fast'] || fallback;
    }
    return fallback;
}

function setQuality(quality, isNewLoad = false) {
    currentQuality = quality;
    document.querySelectorAll('.quality-btn').forEach(btn => btn.classList.toggle('active', btn.dataset.quality === quality));
    const qControls = document.getElementById('qualityControls'); if (qControls) qControls.style.display = 'none';
    const qBtn = document.getElementById('qualityToggleBtn'); if (qBtn) qBtn.classList.remove('active');
    
    if (!currentPlayingItem || !currentPlayingItem.generated_links) return;
    let streamUrl = quality === 'auto' ? getAutoQualityLink(currentPlayingItem.generated_links) : currentPlayingItem.generated_links[quality];

    if (streamUrl && player) {
        const videoEl = document.getElementById('mainPlayer'); if (!videoEl) return;
        const currentTime = isNewLoad ? 0 : player.currentTime;

        if (typeof Hls !== 'undefined' && Hls.isSupported()) {
            if (hlsEngine) { hlsEngine.destroy(); }
            
            hlsEngine = new Hls({ 
                enableWorker: true, lowLatencyMode: true, liveSyncDurationCount: 2, liveMaxLatencyDurationCount: 4, 
                maxBufferLength: 10, maxMaxBufferLength: 20, startLevel: -1, fragLoadingTimeOut: 10000, manifestLoadingTimeOut: 10000, liveRetry: true 
            }); 
            
            hlsEngine.on(Hls.Events.FRAG_LOAD_PROGRESS, function(event, data) {
                if(data && data.stats && data.stats.total > 0) {
                    let percent = Math.round((data.stats.loaded / data.stats.total) * 100);
                    let pctEl = document.getElementById('loadingPercentText');
                    if(pctEl) pctEl.innerText = `Loading... ${percent}%`;
                }
            });
            
            hlsEngine.loadSource(streamUrl); hlsEngine.attachMedia(videoEl);
            hlsEngine.on(Hls.Events.MANIFEST_PARSED, function() { if (!isNewLoad && currentTime > 0) player.currentTime = currentTime; forcePlay(); });
            hlsEngine.on(Hls.Events.ERROR, function(event, data) {
                if (data.fatal) {
                    if (data.type === Hls.ErrorTypes.NETWORK_ERROR) {
                        if (!navigator.onLine) { showErrorPopup("No Internet", "Aapka Data ya Wi-Fi band hai.", "bx-wifi-off"); } 
                        else { setTimeout(() => { hlsEngine.startLoad(); forcePlay(); }, 2000); }
                    } else if (data.type === Hls.ErrorTypes.MEDIA_ERROR) { hlsEngine.recoverMediaError(); forcePlay(); } 
                    else { hlsEngine.destroy(); }
                }
            });
        } else if (videoEl.canPlayType('application/vnd.apple.mpegurl')) {
            videoEl.src = streamUrl; videoEl.addEventListener('loadedmetadata', function() { if (!isNewLoad && currentTime > 0) player.currentTime = currentTime; forcePlay(); });
        }
    }
}

function renderQualityButtons(links) {
    const container = document.getElementById('qualityControls'); if (!container) return;
    container.innerHTML = '';
    
    let hasStandardLinks = links['High (HD)'] || links['Normal'] || links['Low'] || links['Main Link'];
    if(hasStandardLinks) {
        container.innerHTML += `<button class="quality-btn" data-quality="auto"><i class='bx bx-cog'></i> Auto</button>`;
    }
    
    if(links['fast']) { 
        container.innerHTML += `<button class="quality-btn fast-btn" data-quality="fast"><i class='bx bx-bolt-circle'></i> Fast Mode</button>`; 
    }
    
    for (const q of Object.keys(links)) { 
        if (q !== 'auto' && q !== 'fast' && q !== 'Main Link') { 
            container.innerHTML += `<button class="quality-btn" data-quality="${q}">${q}</button>`; 
        } 
    }
    container.querySelectorAll('.quality-btn').forEach(btn => { btn.onclick = () => setQuality(btn.dataset.quality); });
}

function loadChannel(channel) {
    if (!player) return;
    currentPlayingItem = channel; currentChannelId = channel.id;
    
    document.querySelectorAll('.channel-item').forEach(el => el.classList.remove('active'));
    const activeEl = document.querySelector(`[data-id="${channel.id}"]`); 
    if (activeEl) {
        activeEl.classList.add('active');
        if(activeEl.parentElement) {
            activeEl.parentElement.prepend(activeEl);
            let newOrder = Array.from(activeEl.parentElement.children).map(el => el.dataset.id);
            localStorage.setItem('markoking_channel_order', JSON.stringify(newOrder));
        }
    }
    
    const catTitle = document.getElementById('categoryTitleText'); if (catTitle) catTitle.textContent = channel.name;
    if(player.fullscreen.active) { showFsChannelName(channel.name); renderFsChannelList(); }
    
    let searchInput = document.getElementById('channelSearch');
    if(searchInput && searchInput.value !== '') { searchInput.value = ''; renderChannels(activeCategory); }
    
    if (channel.generated_links) { 
        renderQualityButtons(channel.generated_links); 
        let hasStandard = channel.generated_links['High (HD)'] || channel.generated_links['Normal'] || channel.generated_links['Low'] || channel.generated_links['Main Link'];
        setQuality(hasStandard ? 'auto' : 'fast', true); 
    } 
}

function renderChannels(category) {
    activeCategory = category; const grid = document.getElementById('channelGrid'); if (!grid) return; grid.innerHTML = '';
    document.querySelectorAll('.category-button').forEach(btn => btn.classList.toggle('active', btn.dataset.category === category));

    let channelsToRender = channelLists[category] || [];
    
    let savedOrder = JSON.parse(localStorage.getItem('markoking_channel_order') || '[]');
    channelsToRender.sort((a, b) => {
        let idxA = savedOrder.indexOf(a.id); let idxB = savedOrder.indexOf(b.id);
        if (idxA === -1) idxA = 9999; if (idxB === -1) idxB = 9999;
        return idxA - idxB;
    });

    channelsToRender.forEach(ch => {
        const item = document.createElement('div'); item.className = 'channel-item'; item.dataset.id = ch.id;
        item.innerHTML = `<img class="channel-logo" src="${ch.logo}"><div class="channel-name">${ch.name}</div>`;
        item.onclick = () => loadChannel(ch); grid.appendChild(item);
    });
    
    if (channelsToRender.length > 0 && !currentChannelId) { loadChannel(channelsToRender[0]); }
    const fsList = document.getElementById('fsChannelListOverlay'); if(fsList && fsList.classList.contains('active')) renderFsChannelList();

    if(window.Sortable) {
        if(window.channelSortable) window.channelSortable.destroy();
        window.channelSortable = Sortable.create(grid, {
            animation: 150,
            delay: 200,
            delayOnTouchOnly: true,
            touchStartThreshold: 5,
            onEnd: function() {
                let newOrder = Array.from(grid.children).map(el => el.dataset.id);
                localStorage.setItem('markoking_channel_order', JSON.stringify(newOrder));
            }
        });
    }
}

function renderCategoryButtons() {
    const nav = document.getElementById('categoryNav'); if (!nav) return; nav.innerHTML = ''; 
    Object.keys(categories).forEach(key => {
        if(channelLists[key] && channelLists[key].length > 0) {
            const btn = document.createElement('button'); btn.className = `category-button ${key === activeCategory ? 'active' : ''}`;
            btn.innerHTML = categories[key]; btn.dataset.category = key;
            btn.onclick = () => renderChannels(key); nav.appendChild(btn);
        }
    });
}

// MAIN INITIALIZATION FLOW
async function initMarkoKingApp() {
    forceHidePreloader();
    try { initTheme(); } catch(e) { console.error("Theme Error:", e); }
    try { if (!player) initPlayer(); } catch(e) { console.error("Player Init Error:", e); }
    
    let cachedData = localStorage.getItem('markoking_offline_channels');
    if(cachedData) { 
        try { allChannels = JSON.parse(cachedData); } catch(e) { allChannels = getHardcodedChannels(); }
    } else { 
        allChannels = getHardcodedChannels(); 
    }
    
    if(navigator.onLine) { 
        startDataSync(); 
    } else {
        showConnecting0MB(); // Call hang popup if offline completely
    }
    
    checkAppVersion();
    checkAdminPopups();
}

function startApp() { checkNetworkSelection(); }

if (document.readyState === 'loading') { document.addEventListener('DOMContentLoaded', startApp); } 
else { startApp(); }

function getHardcodedChannels() {
    return [
        { id: "j_madni", name: "Madni Channel", network: "jazz_tv", main_category: "islamic", logo: "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/madani-channel-live.webp?id=67", base_link: "https://cdn12isb.tamashaweb.com:8087/jazzauth/Madni-abr/live/vsat-94", fast_link: "https://cdn12isb.tamashaweb.com:8087/jazzauth/Madni-abr/live/vsat-94H/chunks.m3u8" },
        { id: "j_makkah", name: "Saudi Makkah", network: "jazz_tv", main_category: "islamic", logo: "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/saudi-quran-makkah-tv-hd-live.webp?id=28", base_link: "https://cdn12isb.tamashaweb.com:8087/jazzauth/Saudimakkah-abr/live/142", fast_link: "https://cdn12isb.tamashaweb.com:8087/jazzauth/Saudimakkah-abr/live/142H/chunks.m3u8" },
        { id: "z_madni", name: "Madni Channel", network: "zong_tv", main_category: "islamic", logo: "https://images.mjunoon.tv:8181/logo/Madni-TV-mjunoon.webp", base_link: "https://cdn5.mjunoon.tv:8087/web/Madni-121/live/121", fast_link: "https://cdn5.mjunoon.tv:8087/web/Madni-121/live/121H/chunks.m3u8" },
        { id: "z_samaa", name: "Samaa TV", network: "zong_tv", main_category: "news", logo: "https://images.mjunoon.tv:8181/logo/samaa-tv-mjunoon.webp", base_link: "https://cdn5.mjunoon.tv:8087/web/SAMAA-173/live/173", fast_link: "https://cdn5.mjunoon.tv:8087/web/SAMAA-173/live/173H/chunks.m3u8" }
    ];
}