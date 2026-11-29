<?php
session_start();
require_once __DIR__ . '/config.php';
ensure_storage_files();

$error = '';
$success_msg = '';

if (isset($_POST['login'])) {
    if (verify_admin_pass($_POST['password'] ?? '')) {
        $_SESSION['admin_logged_in'] = true;
    } else {
        $error = "Galat Admin Password!";
    }
}

if (isset($_GET['logout'])) {
    session_destroy();
    header("Location: admin.php");
    exit;
}

// AJAX UPLOAD SYSTEM FOR POPUP WITH MEDIA (whitelisted extensions only)
if (isset($_POST['send_popup_ajax']) && isset($_SESSION['admin_logged_in'])) {
    $target = trim($_POST['target'] ?? 'all');
    $msg = trim(strip_tags($_POST['msg'] ?? ''));
    $link_url = trim($_POST['link_url'] ?? '');
    $media_url = '';
    $media_type = 'none';

    if (isset($_FILES['media_file']) && $_FILES['media_file']['error'] === 0) {
        $ext = strtolower(pathinfo($_FILES['media_file']['name'], PATHINFO_EXTENSION));
        $allowedImg = ['jpg', 'jpeg', 'png', 'gif', 'webp'];
        $allowedVid = ['mp4', 'webm', 'ogg'];
        if (in_array($ext, array_merge($allowedImg, $allowedVid), true)) {
            $dir = __DIR__ . '/uploads/';
            if (!is_dir($dir)) mkdir($dir, 0755, true);
            $safeName = time() . '_' . bin2hex(random_bytes(4)) . '.' . $ext;
            if (move_uploaded_file($_FILES['media_file']['tmp_name'], $dir . $safeName)) {
                $media_url = 'uploads/' . $safeName;
                $media_type = in_array($ext, $allowedVid, true) ? 'video' : 'image';
            }
        }
    }

    $popups = read_json_safe(POPUPS_FILE, []);
    $popups[] = [
        'id' => time(),
        'target' => $target,
        'msg' => $msg,
        'media_url' => $media_url,
        'media_type' => $media_type,
        'link' => $link_url,
        'read_by' => []
    ];
    write_json_safe(POPUPS_FILE, $popups);
    header('Content-Type: application/json');
    echo json_encode(['status' => 'success']);
    exit;
}

if (isset($_SESSION['admin_logged_in'])) {
    if (isset($_POST['update_version'])) {
        $new_version = trim(strip_tags($_POST['new_version'] ?? '5.0'));
        $settings = read_json_safe(SETTINGS_FILE, ['version' => '5.0']);
        $settings['version'] = $new_version;
        write_json_safe(SETTINGS_FILE, $settings);
        $success_msg = "App Version Updated to $new_version!";
    }

    if (isset($_POST['toggle_block_user'])) {
        $uid = trim($_POST['uid'] ?? '');
        $actionType = $_POST['block_action'] ?? 'block';
        $reason = trim(strip_tags($_POST['block_reason'] ?? 'Blocked by Admin'));
        $usersData = read_json_safe(USERS_FILE, ['users' => [], 'total' => 0]);
        foreach ($usersData['users'] as &$u) {
            if (($u['id'] ?? '') === $uid) {
                $u['blocked'] = ($actionType === 'block');
                $u['block_reason'] = ($actionType === 'block') ? $reason : '';
                break;
            }
        }
        unset($u);
        write_json_safe(USERS_FILE, $usersData);
        $success_msg = ($actionType === 'block') ? "User #$uid Blocked!" : "User #$uid Unblocked!";
    }

    if (isset($_POST['toggle_block_ip'])) {
        $ip = trim($_POST['ip_addr'] ?? '');
        $ipAction = $_POST['ip_action'] ?? 'ban';
        $reason = trim(strip_tags($_POST['ip_reason'] ?? 'IP banned by Admin'));
        $blockedIps = read_json_safe(BLOCKED_IPS_FILE, []);
        $blockedIps = array_values(array_filter($blockedIps, function ($e) use ($ip) { return ($e['ip'] ?? '') !== $ip; }));
        if ($ipAction === 'ban' && filter_var($ip, FILTER_VALIDATE_IP)) {
            $blockedIps[] = ['ip' => $ip, 'reason' => $reason, 'date' => date('Y-m-d H:i:s')];
        }
        write_json_safe(BLOCKED_IPS_FILE, $blockedIps);
        $success_msg = ($ipAction === 'ban') ? "IP $ip Banned!" : "IP $ip Unbanned!";
    }

    if (isset($_POST['send_warning'])) {
        $uid = trim($_POST['warn_uid'] ?? '');
        $warnMsg = trim(strip_tags($_POST['warn_msg'] ?? ''));
        $usersData = read_json_safe(USERS_FILE, ['users' => [], 'total' => 0]);
        foreach ($usersData['users'] as &$u) {
            if (($u['id'] ?? '') === $uid) {
                $u['warning_msg'] = $warnMsg;
                $u['warning_acked'] = false;
                break;
            }
        }
        unset($u);
        write_json_safe(USERS_FILE, $usersData);
        $success_msg = "Warning sent to User #$uid!";
    }

    if (isset($_POST['clear_warning'])) {
        $uid = trim($_POST['warn_uid'] ?? '');
        $usersData = read_json_safe(USERS_FILE, ['users' => [], 'total' => 0]);
        foreach ($usersData['users'] as &$u) {
            if (($u['id'] ?? '') === $uid) {
                $u['warning_msg'] = '';
                $u['warning_acked'] = true;
                break;
            }
        }
        unset($u);
        write_json_safe(USERS_FILE, $usersData);
        $success_msg = "Warning cleared for User #$uid!";
    }

    if (isset($_POST['save_channel'])) {
        $channels = read_json_safe(CHANNELS_FILE, []);
        $ch_id = !empty($_POST['ch_id']) ? trim($_POST['ch_id']) : ('ch_' . uniqid());
        $new_channel = [
            'id' => $ch_id,
            'name' => trim(strip_tags($_POST['ch_name'] ?? '')),
            'network' => trim(strip_tags($_POST['ch_network'] ?? 'jazz_tv')),
            'main_category' => trim(strip_tags($_POST['ch_category'] ?? 'others')),
            'logo' => trim($_POST['ch_logo'] ?? ''),
            'base_link' => trim($_POST['ch_base'] ?? ''),
            'fast_link' => trim($_POST['ch_fast'] ?? '')
        ];
        $updated = false;
        foreach ($channels as &$c) {
            if (($c['id'] ?? '') === $ch_id) { $c = $new_channel; $updated = true; break; }
        }
        unset($c);
        if (!$updated) $channels[] = $new_channel;
        write_json_safe(CHANNELS_FILE, $channels);
        $success_msg = "Channel saved!";
    }

    if (isset($_POST['delete_channel'])) {
        $ch_id = $_POST['delete_id'] ?? '';
        $channels = read_json_safe(CHANNELS_FILE, []);
        $channels = array_values(array_filter($channels, function ($c) use ($ch_id) { return ($c['id'] ?? '') !== $ch_id; }));
        write_json_safe(CHANNELS_FILE, $channels);
        $success_msg = "Channel deleted!";
    }

    if (isset($_POST['direct_reply'])) {
        $target_id = trim($_POST['target_id'] ?? '');
        $msg = trim(strip_tags($_POST['reply_msg'] ?? ''));
        $chats = read_json_safe(CHATS_FILE, []);
        $chats[] = ['id' => time(), 'userid' => $target_id, 'user' => 'Admin', 'wa' => '', 'msg' => $msg, 'from_admin' => true, 'read_by_admin' => true, 'date' => date('Y-m-d H:i:s')];
        foreach ($chats as &$c) { if (($c['userid'] ?? '') === $target_id) $c['read_by_admin'] = true; }
        unset($c);
        write_json_safe(CHATS_FILE, $chats);

        $popups = read_json_safe(POPUPS_FILE, []);
        $popups[] = ['id' => time(), 'target' => $target_id, 'msg' => 'Admin: ' . $msg, 'media_url' => '', 'media_type' => 'none', 'link' => '', 'read_by' => []];
        write_json_safe(POPUPS_FILE, $popups);
        $success_msg = "Reply sent to User #$target_id!";
    }
}

$usersData = read_json_safe(USERS_FILE, ['users' => [], 'total' => 0]);
$allUsers = $usersData['users'] ?? [];
$blockedIps = read_json_safe(BLOCKED_IPS_FILE, []);
$bannedIpSet = array_column($blockedIps, 'ip');
$channelsList = read_json_safe(CHANNELS_FILE, []);
$chatsData = read_json_safe(CHATS_FILE, []);
$watchLogs = read_json_safe(WATCH_LOGS_FILE, []);
$settings = read_json_safe(SETTINGS_FILE, ['version' => '5.0']);

$now = time();
$onlineCount = 0;
$blockedCount = 0;
$totalWatchSec = 0;
foreach ($allUsers as $u) {
    if (!empty($u['blocked'])) $blockedCount++;
    elseif (($now - (int)($u['last_seen_ts'] ?? 0)) <= 90) $onlineCount++;
    $totalWatchSec += (int)($u['watch_seconds'] ?? 0);
}
$unread_count = 0;
foreach ($chatsData as $c) {
    if (empty($c['from_admin']) && empty($c['read_by_admin'])) $unread_count++;
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>MarkoKING TV - Admin Control Center</title>
    <link href='https://unpkg.com/boxicons@2.1.4/css/boxicons.min.css' rel='stylesheet'>
    <style>
        * { box-sizing: border-box; }
        body { background: #060B18; color: #F8FAFC; font-family: 'Segoe UI', Tahoma, sans-serif; margin: 0; padding: 16px; }
        .wrap { max-width: 1200px; margin: 0 auto; }
        .top-bar { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 12px; background: #0F172A; border: 1px solid #24324E; border-radius: 14px; padding: 14px 18px; margin-bottom: 18px; }
        .top-bar h1 { margin: 0; font-size: 20px; color: #00F0FF; }
        .kpi-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; margin-bottom: 20px; }
        .kpi-card { background: #0F172A; border: 1px solid #24324E; border-radius: 12px; padding: 14px; }
        .kpi-val { font-size: 24px; font-weight: 800; color: #00F0FF; }
        .kpi-lbl { font-size: 12px; color: #94A3B8; margin-top: 4px; }
        .card { background: #0F172A; border: 1px solid #24324E; border-radius: 14px; padding: 18px; margin-bottom: 18px; }
        .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 16px; }
        input, select, textarea { width: 100%; padding: 10px 12px; margin: 6px 0 12px 0; border-radius: 8px; border: 1px solid #24324E; background: #060B18; color: #fff; }
        button { background: #00F0FF; color: #000; padding: 9px 14px; border: none; font-weight: 700; border-radius: 8px; cursor: pointer; }
        .btn-red { background: #FF2A55; color: #fff; }
        .btn-green { background: #10B981; color: #000; }
        .btn-amber { background: #FFAA00; color: #000; }
        .table-wrap { overflow-x: auto; }
        table { width: 100%; border-collapse: collapse; font-size: 13px; }
        th, td { padding: 10px 8px; border-bottom: 1px solid #1E293B; text-align: left; vertical-align: middle; }
        th { background: #17233B; color: #00F0FF; white-space: nowrap; }
        .badge { padding: 3px 8px; border-radius: 20px; font-size: 11px; font-weight: 700; display: inline-block; }
        .badge-online { background: rgba(16,185,129,0.2); color: #10B981; }
        .badge-blocked { background: rgba(255,42,85,0.2); color: #FF2A55; }
        .badge-idle { background: rgba(148,163,184,0.2); color: #94A3B8; }
        .alert { background: rgba(16,185,129,0.18); border: 1px solid #10B981; color: #10B981; padding: 10px 14px; border-radius: 10px; margin-bottom: 14px; }
        .modal { display: none; position: fixed; inset: 0; background: rgba(0,0,0,0.85); z-index: 1000; overflow-y: auto; padding: 20px; }
        .modal-box { max-width: 680px; margin: 30px auto; background: #0F172A; border: 1px solid #00F0FF; border-radius: 14px; padding: 20px; }
    </style>
</head>
<body>
<div class="wrap">
<?php if (!isset($_SESSION['admin_logged_in'])): ?>
    <div class="card" style="max-width:400px; margin:60px auto; text-align:center;">
        <h2 style="color:#00F0FF;">MarkoKING TV Admin</h2>
        <?php if ($error): ?><p style="color:#FF2A55;"><?php echo htmlspecialchars($error, ENT_QUOTES, 'UTF-8'); ?></p><?php endif; ?>
        <form method="POST">
            <input type="password" name="password" placeholder="Enter Admin Password" required>
            <button type="submit" name="login" style="width:100%;">Unlock Control Center</button>
        </form>
    </div>
<?php else: ?>
    <div class="top-bar">
        <div>
            <h1><i class='bx bx-crown'></i> MarkoKING TV — Admin Control Center</h1>
            <small style="color:#94A3B8;">Connected Site: <a href="<?php echo htmlspecialchars(SITE_URL, ENT_QUOTES, 'UTF-8'); ?>" target="_blank" style="color:#00F0FF; text-decoration:none;"><?php echo htmlspecialchars(SITE_URL, ENT_QUOTES, 'UTF-8'); ?></a></small>
        </div>
        <div style="display:flex; gap:10px; align-items:center;">
            <button class="btn-amber" onclick="document.getElementById('chatsModal').style.display='block'">
                <i class='bx bxs-bell-ring'></i> Messages (<?php echo $unread_count; ?>)
            </button>
            <a href="index.html" target="_blank"><button type="button">Open TV App</button></a>
            <a href="?logout=true"><button type="button" class="btn-red">Logout</button></a>
        </div>
    </div>

    <?php if ($success_msg): ?>
        <div class="alert"><?php echo htmlspecialchars($success_msg, ENT_QUOTES, 'UTF-8'); ?></div>
    <?php endif; ?>

    <div class="kpi-grid">
        <div class="kpi-card"><div class="kpi-val"><?php echo count($allUsers); ?></div><div class="kpi-lbl">Total Registered Users</div></div>
        <div class="kpi-card"><div class="kpi-val" style="color:#10B981;"><?php echo $onlineCount; ?></div><div class="kpi-lbl">Online Streaming Now</div></div>
        <div class="kpi-card"><div class="kpi-val" style="color:#FF2A55;"><?php echo $blockedCount; ?></div><div class="kpi-lbl">Blocked Users</div></div>
        <div class="kpi-card"><div class="kpi-val" style="color:#FFAA00;"><?php echo format_watch_duration($totalWatchSec); ?></div><div class="kpi-lbl">Total Watch Time</div></div>
        <div class="kpi-card"><div class="kpi-val"><?php echo count($channelsList); ?></div><div class="kpi-lbl">Live Channels</div></div>
    </div>

    <!-- USERS CONTROL TABLE -->
    <div class="card">
        <div style="display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:10px; margin-bottom:10px;">
            <h2 style="margin:0; color:#00F0FF;"><i class='bx bx-group'></i> Users, IP Addresses & Watch Time Control</h2>
            <input type="text" id="searchUserInput" onkeyup="filterUsers()" placeholder="Search Name, ID, IP or Channel..." style="max-width:280px; margin:0;">
        </div>
        <div class="table-wrap">
            <table id="usersTable">
                <thead>
                    <tr>
                        <th>User</th>
                        <th>IP & Device</th>
                        <th>Current Channel</th>
                        <th>Watch Time</th>
                        <th>Status</th>
                        <th>Controls</th>
                    </tr>
                </thead>
                <tbody>
                <?php foreach (array_reverse($allUsers) as $u):
                    $uid = $u['id'] ?? 'N/A';
                    $uname = $u['name'] ?? 'Guest';
                    $uip = $u['ip'] ?? '0.0.0.0';
                    $udev = $u['device'] ?? 'Web/Mobile';
                    $uch = $u['current_channel'] ?? 'Idle';
                    $uwatch = format_watch_duration((int)($u['watch_seconds'] ?? 0));
                    $isBlocked = !empty($u['blocked']);
                    $isOnline = !$isBlocked && (($now - (int)($u['last_seen_ts'] ?? 0)) <= 90);
                    $isIpBanned = in_array($uip, $bannedIpSet, true);
                ?>
                    <tr>
                        <td>
                            <b style="color:#FFAA00;"><?php echo htmlspecialchars($uname, ENT_QUOTES, 'UTF-8'); ?></b><br>
                            <span style="color:#00F0FF; font-family:monospace;">#<?php echo htmlspecialchars($uid, ENT_QUOTES, 'UTF-8'); ?></span><br>
                            <small style="color:#94A3B8;">Joined: <?php echo htmlspecialchars($u['date'] ?? '', ENT_QUOTES, 'UTF-8'); ?></small>
                        </td>
                        <td>
                            <span style="font-family:monospace; color:#00F0FF;"><?php echo htmlspecialchars($uip, ENT_QUOTES, 'UTF-8'); ?></span><br>
                            <small style="color:#94A3B8;"><?php echo htmlspecialchars($udev, ENT_QUOTES, 'UTF-8'); ?> • <?php echo htmlspecialchars($u['network'] ?? 'jazz_tv', ENT_QUOTES, 'UTF-8'); ?></small>
                        </td>
                        <td>
                            <b><?php echo htmlspecialchars($uch, ENT_QUOTES, 'UTF-8'); ?></b>
                            <?php if (!empty($u['channel_history']) && is_array($u['channel_history'])):
                                arsort($u['channel_history']);
                                $topHist = array_slice($u['channel_history'], 0, 3, true);
                            ?>
                                <br><small style="color:#94A3B8;">
                                <?php foreach ($topHist as $hCh => $hSec): ?>
                                    <?php echo htmlspecialchars($hCh, ENT_QUOTES, 'UTF-8'); ?> (<?php echo format_watch_duration((int)$hSec); ?>) &bull;
                                <?php endforeach; ?>
                                </small>
                            <?php endif; ?>
                        </td>
                        <td style="font-family:monospace; color:#FFAA00;"><b><?php echo $uwatch; ?></b></td>
                        <td>
                            <?php if ($isBlocked): ?>
                                <span class="badge badge-blocked">BLOCKED</span>
                            <?php elseif ($isOnline): ?>
                                <span class="badge badge-online">LIVE NOW</span>
                            <?php else: ?>
                                <span class="badge badge-idle">OFFLINE</span>
                            <?php endif; ?>
                            <?php if (!empty($u['warning_msg'])): ?>
                                <br><small style="color:#FFAA00;">Warn: <?php echo htmlspecialchars($u['warning_msg'], ENT_QUOTES, 'UTF-8'); ?></small>
                                <form method="POST" style="display:inline;">
                                    <input type="hidden" name="warn_uid" value="<?php echo htmlspecialchars($uid, ENT_QUOTES, 'UTF-8'); ?>">
                                    <button type="submit" name="clear_warning" style="padding:2px 6px; font-size:10px; background:#334155; color:#fff;">Clear</button>
                                </form>
                            <?php endif; ?>
                        </td>
                        <td style="white-space:nowrap;">
                            <form method="POST" style="display:inline;">
                                <input type="hidden" name="uid" value="<?php echo htmlspecialchars($uid, ENT_QUOTES, 'UTF-8'); ?>">
                                <input type="hidden" name="block_action" value="<?php echo $isBlocked ? 'unblock' : 'block'; ?>">
                                <input type="hidden" name="block_reason" value="Restricted by Admin">
                                <button type="submit" name="toggle_block_user" class="<?php echo $isBlocked ? 'btn-green' : 'btn-red'; ?>">
                                    <?php echo $isBlocked ? 'Unblock' : 'Block'; ?>
                                </button>
                            </form>
                            <button type="button" class="btn-amber" onclick="openWarnModal('<?php echo htmlspecialchars($uid, ENT_QUOTES, 'UTF-8'); ?>', '<?php echo htmlspecialchars($uname, ENT_QUOTES, 'UTF-8'); ?>')">Warn</button>
                            <button type="button" onclick="openMsgModal('<?php echo htmlspecialchars($uid, ENT_QUOTES, 'UTF-8'); ?>', '<?php echo htmlspecialchars($uname, ENT_QUOTES, 'UTF-8'); ?>')">Msg</button>
                            <?php if ($uip !== '0.0.0.0'): ?>
                            <form method="POST" style="display:inline;">
                                <input type="hidden" name="ip_addr" value="<?php echo htmlspecialchars($uip, ENT_QUOTES, 'UTF-8'); ?>">
                                <input type="hidden" name="ip_action" value="<?php echo $isIpBanned ? 'unban' : 'ban'; ?>">
                                <button type="submit" name="toggle_block_ip" class="<?php echo $isIpBanned ? 'btn-green' : 'btn-red'; ?>">
                                    <?php echo $isIpBanned ? 'Unban IP' : 'Ban IP'; ?>
                                </button>
                            </form>
                            <?php endif; ?>
                        </td>
                    </tr>
                <?php endforeach; ?>
                </tbody>
            </table>
        </div>
    </div>

    <!-- RECENT WATCH LOGS -->
    <div class="card">
        <h3 style="color:#00F0FF; margin-top:0;"><i class='bx bx-history'></i> Recent Channel Watch Telemetry</h3>
        <div class="table-wrap" style="max-height:240px; overflow-y:auto;">
            <table>
                <thead>
                    <tr><th>User ID</th><th>IP</th><th>Channel</th><th>Watched</th><th>Time</th></tr>
                </thead>
                <tbody>
                <?php foreach (array_slice(array_reverse($watchLogs), 0, 30) as $wl): ?>
                    <tr>
                        <td style="font-family:monospace; color:#00F0FF;">#<?php echo htmlspecialchars($wl['userid'] ?? '', ENT_QUOTES, 'UTF-8'); ?></td>
                        <td style="font-family:monospace;"><?php echo htmlspecialchars($wl['ip'] ?? '', ENT_QUOTES, 'UTF-8'); ?></td>
                        <td><b><?php echo htmlspecialchars($wl['channel_name'] ?? '', ENT_QUOTES, 'UTF-8'); ?></b></td>
                        <td style="color:#FFAA00;"><?php echo format_watch_duration((int)($wl['watch_seconds'] ?? 0)); ?></td>
                        <td style="color:#94A3B8;"><?php echo htmlspecialchars($wl['date'] ?? '', ENT_QUOTES, 'UTF-8'); ?></td>
                    </tr>
                <?php endforeach; ?>
                </tbody>
            </table>
        </div>
    </div>

    <div class="grid-2">
        <div class="card">
            <h3 style="color:#00F0FF;"><i class='bx bx-broadcast'></i> Global Media Popup (All Users)</h3>
            <form id="globalPopupForm" enctype="multipart/form-data">
                <input type="hidden" name="target" value="all">
                <textarea name="msg" placeholder="Popup message..." required></textarea>
                <input type="file" name="media_file" accept="image/*,video/*">
                <input type="text" name="link_url" placeholder="Optional website URL">
                <button type="submit" id="globalPopupBtn" style="width:100%;">Send Broadcast</button>
            </form>
        </div>

        <div class="card">
            <h3 style="color:#FFAA00;"><i class='bx bx-cloud-upload'></i> Push App Update & Version</h3>
            <form method="POST">
                <label>Current Version: <b><?php echo htmlspecialchars($settings['version'] ?? '5.0', ENT_QUOTES, 'UTF-8'); ?></b></label>
                <input type="text" name="new_version" value="<?php echo htmlspecialchars($settings['version'] ?? '5.0', ENT_QUOTES, 'UTF-8'); ?>" required>
                <button type="submit" name="update_version" class="btn-amber" style="width:100%;">Push New Version</button>
            </form>
        </div>
    </div>

    <!-- CHANNEL MANAGER -->
    <div class="card">
        <h3 style="color:#00F0FF;"><i class='bx bx-tv'></i> Channel Manager (<?php echo count($channelsList); ?>)</h3>
        <form method="POST" id="channelForm">
            <input type="hidden" name="ch_id" id="ch_id">
            <div class="grid-2">
                <input type="text" name="ch_name" id="ch_name" placeholder="Channel Name" required>
                <select name="ch_network" id="ch_network">
                    <option value="jazz_tv">Jazz TV</option>
                    <option value="zong_tv">Zong TV</option>
                </select>
                <select name="ch_category" id="ch_category">
                    <option value="sports">Sports</option>
                    <option value="news">News</option>
                    <option value="drama">Drama</option>
                    <option value="entertainment">Entertainment</option>
                    <option value="islamic">Islamic</option>
                    <option value="movies">Movies</option>
                    <option value="music">Music</option>
                    <option value="others">Others</option>
                </select>
                <input type="text" name="ch_logo" id="ch_logo" placeholder="Logo URL" required>
                <input type="text" name="ch_fast" id="ch_fast" placeholder="Primary Stream URL (.m3u8 / .mp4)">
                <input type="text" name="ch_base" id="ch_base" placeholder="Backup Stream URL (Optional)">
            </div>
            <button type="submit" name="save_channel" class="btn-green">Save Channel</button>
            <button type="button" onclick="resetChannelForm()" style="background:#334155; color:#fff;">Reset Form</button>
        </form>
        <div style="margin-top:16px; display:flex; justify-content:space-between; align-items:center; gap:10px;">
            <b style="color:#94A3B8;">Existing Channels</b>
            <input type="text" id="searchChannelInput" onkeyup="filterChannelsTable()" placeholder="Filter channels..." style="max-width:240px; margin:0;">
        </div>
        <div class="table-wrap" style="max-height:360px; overflow-y:auto; margin-top:10px;">
            <table id="channelsTable">
                <thead>
                    <tr><th>Channel</th><th>Network</th><th>Category</th><th>Actions</th></tr>
                </thead>
                <tbody>
                <?php foreach ($channelsList as $ch):
                    $chJson = htmlspecialchars(json_encode($ch, JSON_UNESCAPED_SLASHES), ENT_QUOTES, 'UTF-8');
                ?>
                    <tr>
                        <td>
                            <div style="display:flex; align-items:center; gap:8px;">
                                <img src="<?php echo htmlspecialchars($ch['logo'] ?? '', ENT_QUOTES, 'UTF-8'); ?>" style="width:32px; height:32px; border-radius:6px; object-fit:cover; background:#000;">
                                <b><?php echo htmlspecialchars($ch['name'] ?? '', ENT_QUOTES, 'UTF-8'); ?></b>
                            </div>
                        </td>
                        <td><?php echo htmlspecialchars($ch['network'] ?? '', ENT_QUOTES, 'UTF-8'); ?></td>
                        <td><?php echo htmlspecialchars($ch['main_category'] ?? '', ENT_QUOTES, 'UTF-8'); ?></td>
                        <td style="white-space:nowrap;">
                            <button type="button" onclick='editChannel(<?php echo $chJson; ?>)'>Edit</button>
                            <form method="POST" style="display:inline;" onsubmit="return confirm('Delete this channel?');">
                                <input type="hidden" name="delete_id" value="<?php echo htmlspecialchars($ch['id'] ?? '', ENT_QUOTES, 'UTF-8'); ?>">
                                <button type="submit" name="delete_channel" class="btn-red">Delete</button>
                            </form>
                        </td>
                    </tr>
                <?php endforeach; ?>
                </tbody>
            </table>
        </div>
    </div>

    <!-- MODALS -->
    <div id="warnModal" class="modal">
        <div class="modal-box">
            <h3 style="color:#FFAA00;">Send Warning to <span id="warnUserLabel"></span></h3>
            <form method="POST">
                <input type="hidden" name="warn_uid" id="warnUidInput">
                <textarea name="warn_msg" placeholder="Type warning message..." required></textarea>
                <button type="submit" name="send_warning" class="btn-amber">Send Warning</button>
                <button type="button" onclick="document.getElementById('warnModal').style.display='none'">Cancel</button>
            </form>
        </div>
    </div>

    <div id="msgModal" class="modal">
        <div class="modal-box">
            <h3 style="color:#00F0FF;">Direct Message to <span id="msgUserLabel"></span></h3>
            <form method="POST">
                <input type="hidden" name="target_id" id="msgUidInput">
                <textarea name="reply_msg" placeholder="Type message..." required></textarea>
                <button type="submit" name="direct_reply">Send Message</button>
                <button type="button" onclick="document.getElementById('msgModal').style.display='none'">Cancel</button>
            </form>
        </div>
    </div>

    <div id="chatsModal" class="modal">
        <div class="modal-box">
            <div style="display:flex; justify-content:space-between; align-items:center;">
                <h3 style="color:#00F0FF;">Support Messages</h3>
                <button type="button" class="btn-red" onclick="document.getElementById('chatsModal').style.display='none'">Close</button>
            </div>
            <?php
            $grouped = [];
            foreach ($chatsData as $c) {
                $uid = $c['userid'] ?? 'Unknown';
                $grouped[$uid][] = $c;
            }
            foreach (array_reverse($grouped, true) as $uid => $msgs):
                $uname = $msgs[0]['user'] ?? 'User';
            ?>
                <div style="border:1px solid #24324E; border-radius:10px; padding:12px; margin-bottom:12px;">
                    <b style="color:#FFAA00;"><?php echo htmlspecialchars($uname, ENT_QUOTES, 'UTF-8'); ?> (#<?php echo htmlspecialchars($uid, ENT_QUOTES, 'UTF-8'); ?>)</b>
                    <div style="max-height:130px; overflow-y:auto; margin:8px 0; font-size:13px;">
                        <?php foreach ($msgs as $m): ?>
                            <div style="color:<?php echo !empty($m['from_admin']) ? '#00F0FF' : '#fff'; ?>;">
                                <b><?php echo !empty($m['from_admin']) ? 'Admin:' : 'User:'; ?></b>
                                <?php echo htmlspecialchars($m['msg'] ?? '', ENT_QUOTES, 'UTF-8'); ?>
                            </div>
                        <?php endforeach; ?>
                    </div>
                    <form method="POST" style="display:flex; gap:8px;">
                        <input type="hidden" name="target_id" value="<?php echo htmlspecialchars($uid, ENT_QUOTES, 'UTF-8'); ?>">
                        <input type="text" name="reply_msg" placeholder="Reply..." required style="margin:0;">
                        <button type="submit" name="direct_reply">Send</button>
                    </form>
                </div>
            <?php endforeach; ?>
        </div>
    </div>

    <script>
    function filterUsers() {
        const q = document.getElementById('searchUserInput').value.toLowerCase();
        const rows = document.querySelectorAll('#usersTable tbody tr');
        rows.forEach(r => { r.style.display = r.innerText.toLowerCase().includes(q) ? '' : 'none'; });
    }
    function openWarnModal(uid, name) {
        document.getElementById('warnUidInput').value = uid;
        document.getElementById('warnUserLabel').textContent = name + ' (#' + uid + ')';
        document.getElementById('warnModal').style.display = 'block';
    }
    function openMsgModal(uid, name) {
        document.getElementById('msgUidInput').value = uid;
        document.getElementById('msgUserLabel').textContent = name + ' (#' + uid + ')';
        document.getElementById('msgModal').style.display = 'block';
    }
    function filterChannelsTable() {
        const q = document.getElementById('searchChannelInput').value.toLowerCase();
        document.querySelectorAll('#channelsTable tbody tr').forEach(r => {
            r.style.display = r.innerText.toLowerCase().includes(q) ? '' : 'none';
        });
    }
    function editChannel(ch) {
        document.getElementById('ch_id').value = ch.id || '';
        document.getElementById('ch_name').value = ch.name || '';
        document.getElementById('ch_network').value = ch.network || 'jazz_tv';
        document.getElementById('ch_category').value = ch.main_category || 'others';
        document.getElementById('ch_logo').value = ch.logo || '';
        document.getElementById('ch_fast').value = ch.fast_link || '';
        document.getElementById('ch_base').value = ch.base_link || '';
        document.getElementById('channelForm').scrollIntoView({ behavior: 'smooth' });
    }
    function resetChannelForm() {
        document.getElementById('channelForm').reset();
        document.getElementById('ch_id').value = '';
    }
    document.getElementById('globalPopupForm').addEventListener('submit', function(e) {
        e.preventDefault();
        const fd = new FormData(this);
        fd.append('send_popup_ajax', '1');
        fetch('admin.php', { method: 'POST', body: fd }).then(() => location.reload());
    });
    </script>
<?php endif; ?>
</div>
</body>
</html>
