<?php
header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');

$admin_password = "na0314";
$usersFile = 'users.json';
$chatsFile = 'chats.json';
$popupsFile = 'popups.json';
$settingsFile = 'settings.json';
$channelsFile = 'channels.json';

if (!file_exists($usersFile)) file_put_contents($usersFile, json_encode(array('users' => array(), 'total' => 0)));
if (!file_exists($chatsFile)) file_put_contents($chatsFile, json_encode(array()));
if (!file_exists($popupsFile)) file_put_contents($popupsFile, json_encode(array()));
if (!file_exists($settingsFile)) file_put_contents($settingsFile, json_encode(array('version' => '5.0', 'blocked_ips' => array())));
if (!file_exists($channelsFile)) file_put_contents($channelsFile, json_encode(array()));

function mk_read_json($file, $fallback) {
    if (!file_exists($file)) return $fallback;
    $raw = @file_get_contents($file);
    if (!$raw) return $fallback;
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : $fallback;
}

function mk_write_json($file, $data) {
    @file_put_contents($file, json_encode($data, JSON_PRETTY_PRINT));
}

function mk_client_ip() {
    $keys = array('HTTP_CF_CONNECTING_IP', 'HTTP_X_FORWARDED_FOR', 'HTTP_CLIENT_IP', 'REMOTE_ADDR');
    foreach ($keys as $k) {
        if (!empty($_SERVER[$k])) {
            $parts = explode(',', $_SERVER[$k]);
            foreach ($parts as $p) {
                $ip = trim($p);
                if (filter_var($ip, FILTER_VALIDATE_IP)) {
                    return $ip;
                }
            }
        }
    }
    return '0.0.0.0';
}

function mk_device_label($ua) {
    if (!$ua) $ua = isset($_SERVER['HTTP_USER_AGENT']) ? $_SERVER['HTTP_USER_AGENT'] : 'Unknown';
    if (stripos($ua, 'MarkoKINGTV') !== false) return 'Android App';
    if (stripos($ua, 'Android') !== false) return 'Android Mobile';
    if (stripos($ua, 'iPhone') !== false || stripos($ua, 'iPad') !== false) return 'iOS Mobile';
    if (stripos($ua, 'Windows') !== false) return 'Windows PC';
    if (stripos($ua, 'Macintosh') !== false) return 'Mac PC';
    if (stripos($ua, 'Linux') !== false) return 'Linux PC';
    return 'Web Browser';
}

function mk_check_ip_ban($ip, $settings) {
    $list = isset($settings['blocked_ips']) && is_array($settings['blocked_ips']) ? $settings['blocked_ips'] : array();
    foreach ($list as $entry) {
        if (isset($entry['ip']) && $entry['ip'] === $ip) {
            return isset($entry['reason']) && $entry['reason'] !== '' ? $entry['reason'] : 'Your IP address is blocked by Admin.';
        }
    }
    return '';
}

$action = isset($_REQUEST['action']) ? $_REQUEST['action'] : '';
$clientIp = mk_client_ip();
$detectedDevice = mk_device_label(isset($_REQUEST['device']) ? $_REQUEST['device'] : '');

if ($action === 'get_ip') {
    $settings = mk_read_json($settingsFile, array('version' => '5.0', 'blocked_ips' => array()));
    $banReason = mk_check_ip_ban($clientIp, $settings);
    echo json_encode(array(
        'ip' => $clientIp,
        'device' => $detectedDevice,
        'blocked' => ($banReason !== ''),
        'block_reason' => $banReason
    ));
    exit;
}

if ($action === 'get_channels') {
    echo file_get_contents($channelsFile);
    exit;
}

if ($action === 'check_version') {
    $settings = mk_read_json($settingsFile, array('version' => '5.0'));
    echo json_encode(array('version' => isset($settings['version']) ? $settings['version'] : '5.0'));
    exit;
}

if ($action === 'register_user' || ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['username']) && empty($action))) {
    $username = trim(strip_tags(isset($_POST['username']) ? $_POST['username'] : ''));
    $userid = trim(strip_tags(isset($_POST['userid']) ? $_POST['userid'] : ''));
    $wa = trim(strip_tags(isset($_POST['wa']) ? $_POST['wa'] : ''));
    $localIp = trim(strip_tags(isset($_POST['local_ip']) ? $_POST['local_ip'] : ''));
    $reportedIp = trim(strip_tags(isset($_POST['ip']) ? $_POST['ip'] : ''));
    $finalIp = ($clientIp !== '0.0.0.0') ? $clientIp : ($reportedIp !== '' ? $reportedIp : '0.0.0.0');
    $device = trim(strip_tags(isset($_POST['device']) && $_POST['device'] !== '' ? $_POST['device'] : $detectedDevice));
    $network = trim(strip_tags(isset($_POST['network']) ? $_POST['network'] : 'jazz_tv'));

    $data = mk_read_json($usersFile, array('users' => array(), 'total' => 0));
    if (!isset($data['users']) || !is_array($data['users'])) $data['users'] = array();
    $settings = mk_read_json($settingsFile, array('version' => '5.0', 'blocked_ips' => array()));
    $banReason = mk_check_ip_ban($finalIp, $settings);
    $ipBanned = ($banReason !== '');

    $matchedUser = null;
    if ($username !== '') {
        if ($userid === '') {
            $userid = (string) mt_rand(100000, 999999);
        }
        $found = false;
        foreach ($data['users'] as &$u) {
            if ((isset($u['id']) && $u['id'] == $userid) || ($finalIp !== '0.0.0.0' && isset($u['ip']) && $u['ip'] === $finalIp && isset($u['name']) && $u['name'] === $username)) {
                $u['name'] = $username;
                if ($wa !== '') $u['wa'] = $wa;
                $u['ip'] = $finalIp;
                if ($localIp !== '') $u['local_ip'] = $localIp;
                $u['device'] = $device;
                $u['network'] = $network;
                $u['last_seen'] = date('Y-m-d H:i:s');
                $u['last_seen_ts'] = time();
                if ($ipBanned) {
                    $u['blocked'] = true;
                    $u['block_reason'] = $banReason;
                }
                $matchedUser = $u;
                $found = true;
                break;
            }
        }
        unset($u);

        if (!$found) {
            $matchedUser = array(
                'id' => $userid,
                'name' => $username,
                'wa' => $wa,
                'ip' => $finalIp,
                'local_ip' => $localIp,
                'device' => $device,
                'network' => $network,
                'date' => date('Y-m-d H:i:s'),
                'last_seen' => date('Y-m-d H:i:s'),
                'last_seen_ts' => time(),
                'current_channel_id' => '',
                'current_channel' => 'Idle',
                'watch_seconds' => 0,
                'channel_history' => array(),
                'blocked' => $ipBanned,
                'block_reason' => $banReason,
                'warning_msg' => '',
                'warning_acked' => true
            );
            $data['users'][] = $matchedUser;
        }
        $data['total'] = count($data['users']);
        mk_write_json($usersFile, $data);
    }

    echo json_encode(array(
        'userid' => isset($matchedUser['id']) ? $matchedUser['id'] : $userid,
        'ip' => $finalIp,
        'device' => $device,
        'total_users' => isset($data['total']) ? $data['total'] : count($data['users']),
        'blocked' => (bool)(isset($matchedUser['blocked']) ? $matchedUser['blocked'] : $ipBanned),
        'block_reason' => isset($matchedUser['block_reason']) ? $matchedUser['block_reason'] : $banReason,
        'warning_msg' => isset($matchedUser['warning_msg']) ? $matchedUser['warning_msg'] : '',
        'warning_acked' => (bool)(isset($matchedUser['warning_acked']) ? $matchedUser['warning_acked'] : true)
    ));
    exit;
}

if ($action === 'heartbeat') {
    $userid = trim(strip_tags(isset($_REQUEST['userid']) ? $_REQUEST['userid'] : ''));
    $channelId = trim(strip_tags(isset($_POST['channel_id']) ? $_POST['channel_id'] : ''));
    $channelName = trim(strip_tags(isset($_POST['channel_name']) ? $_POST['channel_name'] : ''));
    $watchDelta = isset($_POST['watch_seconds']) ? (int)$_POST['watch_seconds'] : 0;
    if ($watchDelta < 0) $watchDelta = 0;
    if ($watchDelta > 300) $watchDelta = 300;
    $network = trim(strip_tags(isset($_POST['network']) ? $_POST['network'] : 'jazz_tv'));
    $device = trim(strip_tags(isset($_POST['device']) && $_POST['device'] !== '' ? $_POST['device'] : $detectedDevice));
    $reportedIp = trim(strip_tags(isset($_POST['ip']) ? $_POST['ip'] : ''));
    $finalIp = ($clientIp !== '0.0.0.0') ? $clientIp : ($reportedIp !== '' ? $reportedIp : '0.0.0.0');

    $data = mk_read_json($usersFile, array('users' => array(), 'total' => 0));
    if (!isset($data['users']) || !is_array($data['users'])) $data['users'] = array();
    $settings = mk_read_json($settingsFile, array('version' => '5.0', 'blocked_ips' => array()));
    $banReason = mk_check_ip_ban($finalIp, $settings);
    $ipBanned = ($banReason !== '');

    $userState = array(
        'blocked' => $ipBanned,
        'block_reason' => $banReason,
        'warning_msg' => '',
        'warning_acked' => true,
        'version' => isset($settings['version']) ? $settings['version'] : '5.0'
    );

    if ($userid !== '') {
        $changed = false;
        foreach ($data['users'] as &$u) {
            if (isset($u['id']) && $u['id'] == $userid) {
                $u['ip'] = $finalIp;
                $u['device'] = $device;
                $u['network'] = $network;
                $u['last_seen'] = date('Y-m-d H:i:s');
                $u['last_seen_ts'] = time();
                if ($channelName !== '') {
                    $u['current_channel_id'] = $channelId;
                    $u['current_channel'] = $channelName;
                }
                if ($watchDelta > 0 && empty($u['blocked']) && !$ipBanned) {
                    $u['watch_seconds'] = (isset($u['watch_seconds']) ? (int)$u['watch_seconds'] : 0) + $watchDelta;
                    if (!isset($u['channel_history']) || !is_array($u['channel_history'])) {
                        $u['channel_history'] = array();
                    }
                    if ($channelName !== '' && $channelName !== 'Idle') {
                        $prev = isset($u['channel_history'][$channelName]) ? (int)$u['channel_history'][$channelName] : 0;
                        $u['channel_history'][$channelName] = $prev + $watchDelta;
                    }
                }
                if ($ipBanned) {
                    $u['blocked'] = true;
                    $u['block_reason'] = $banReason;
                }
                $userState['blocked'] = (bool)(!empty($u['blocked']));
                $userState['block_reason'] = isset($u['block_reason']) ? $u['block_reason'] : '';
                $userState['warning_msg'] = isset($u['warning_msg']) ? $u['warning_msg'] : '';
                $userState['warning_acked'] = (bool)(isset($u['warning_acked']) ? $u['warning_acked'] : true);
                $changed = true;
                break;
            }
        }
        unset($u);
        if ($changed) {
            mk_write_json($usersFile, $data);
        }
    }

    echo json_encode($userState);
    exit;
}

if ($action === 'ack_warning') {
    $userid = trim(strip_tags(isset($_REQUEST['userid']) ? $_REQUEST['userid'] : ''));
    $data = mk_read_json($usersFile, array('users' => array(), 'total' => 0));
    foreach ($data['users'] as &$u) {
        if (isset($u['id']) && $u['id'] == $userid) {
            $u['warning_acked'] = true;
            break;
        }
    }
    unset($u);
    mk_write_json($usersFile, $data);
    echo json_encode(array('success' => true));
    exit;
}

if ($action === 'send_chat') {
    $user = trim(strip_tags(isset($_POST['username']) ? $_POST['username'] : 'Guest'));
    $userid = trim(strip_tags(isset($_POST['userid']) ? $_POST['userid'] : '000000'));
    $wa = trim(strip_tags(isset($_POST['wa']) ? $_POST['wa'] : ''));
    $msg = trim(strip_tags(isset($_POST['msg']) ? $_POST['msg'] : ''));
    if ($msg !== '') {
        $chats = mk_read_json($chatsFile, array());
        $chats[] = array(
            'id' => time(),
            'userid' => $userid,
            'user' => $user,
            'wa' => $wa,
            'ip' => $clientIp,
            'msg' => $msg,
            'from_admin' => false,
            'read_by_admin' => false,
            'date' => date('Y-m-d H:i:s')
        );
        mk_write_json($chatsFile, $chats);
    }
    echo json_encode(array('success' => true));
    exit;
}

if ($action === 'get_chat') {
    $userid = isset($_GET['userid']) ? $_GET['userid'] : '';
    $chats = mk_read_json($chatsFile, array());
    $userChats = array();
    foreach ($chats as $c) {
        if ((isset($c['userid']) && $c['userid'] == $userid) || (isset($c['target']) && $c['target'] === 'all')) {
            $userChats[] = $c;
        }
    }
    echo json_encode(array('chats' => $userChats));
    exit;
}

if ($action === 'check_popups') {
    $userid = isset($_GET['userid']) ? $_GET['userid'] : '';
    $popups = mk_read_json($popupsFile, array());
    $userPopups = array();
    foreach ($popups as $p) {
        $readBy = isset($p['read_by']) && is_array($p['read_by']) ? $p['read_by'] : array();
        $target = isset($p['target']) ? $p['target'] : '';
        if (($target === 'all' || $target == $userid) && !in_array($userid, $readBy)) {
            $userPopups[] = $p;
        }
    }
    echo json_encode(array('popups' => $userPopups));
    exit;
}

if ($action === 'mark_read') {
    $userid = isset($_GET['userid']) ? $_GET['userid'] : '';
    $id = isset($_GET['id']) ? $_GET['id'] : '';
    $popups = mk_read_json($popupsFile, array());
    foreach ($popups as &$p) {
        if (isset($p['id']) && $p['id'] == $id) {
            if (!isset($p['read_by']) || !is_array($p['read_by'])) $p['read_by'] = array();
            if (!in_array($userid, $p['read_by'])) $p['read_by'][] = $userid;
        }
    }
    unset($p);
    mk_write_json($popupsFile, $popups);
    echo json_encode(array('success' => true));
    exit;
}

// Admin API actions (for Android Admin Panel sync)
if (strpos($action, 'admin_') === 0) {
    $pass = isset($_POST['admin_pass']) ? $_POST['admin_pass'] : (isset($_GET['admin_pass']) ? $_GET['admin_pass'] : '');
    if (trim($pass) !== $admin_password) {
        echo json_encode(array('status' => 'unauthorized'));
        exit;
    }

    if ($action === 'admin_dashboard') {
        $usersData = mk_read_json($usersFile, array('users' => array(), 'total' => 0));
        $now = time();
        $usersOut = array();
        foreach ($usersData['users'] as $u) {
            $lastTs = isset($u['last_seen_ts']) ? (int)$u['last_seen_ts'] : 0;
            $u['is_online'] = ($now - $lastTs) <= 150 && empty($u['blocked']);
            $usersOut[] = $u;
        }
        $settings = mk_read_json($settingsFile, array('version' => '5.0', 'blocked_ips' => array()));
        echo json_encode(array(
            'status' => 'ok',
            'version' => isset($settings['version']) ? $settings['version'] : '5.0',
            'users' => $usersOut,
            'blocked_ips' => isset($settings['blocked_ips']) ? $settings['blocked_ips'] : array(),
            'chats' => mk_read_json($chatsFile, array()),
            'channels' => mk_read_json($channelsFile, array())
        ));
        exit;
    }

    if ($action === 'admin_block_user') {
        $userid = trim(isset($_POST['userid']) ? $_POST['userid'] : '');
        $blocked = (isset($_POST['blocked']) ? $_POST['blocked'] : '1') === '1';
        $reason = trim(strip_tags(isset($_POST['reason']) ? $_POST['reason'] : 'Blocked by Admin'));
        $data = mk_read_json($usersFile, array('users' => array(), 'total' => 0));
        foreach ($data['users'] as &$u) {
            if (isset($u['id']) && $u['id'] == $userid) {
                $u['blocked'] = $blocked;
                $u['block_reason'] = $blocked ? $reason : '';
                break;
            }
        }
        unset($u);
        mk_write_json($usersFile, $data);
        echo json_encode(array('status' => 'ok'));
        exit;
    }

    if ($action === 'admin_block_ip') {
        $ip = trim(isset($_POST['ip']) ? $_POST['ip'] : '');
        $blocked = (isset($_POST['blocked']) ? $_POST['blocked'] : '1') === '1';
        $reason = trim(strip_tags(isset($_POST['reason']) ? $_POST['reason'] : 'IP banned by Admin'));
        $settings = mk_read_json($settingsFile, array('version' => '5.0', 'blocked_ips' => array()));
        $list = isset($settings['blocked_ips']) && is_array($settings['blocked_ips']) ? $settings['blocked_ips'] : array();
        $newList = array();
        foreach ($list as $e) {
            if (!isset($e['ip']) || $e['ip'] !== $ip) $newList[] = $e;
        }
        if ($blocked && filter_var($ip, FILTER_VALIDATE_IP)) {
            $newList[] = array('ip' => $ip, 'reason' => $reason, 'date' => date('Y-m-d H:i:s'));
        }
        $settings['blocked_ips'] = $newList;
        mk_write_json($settingsFile, $settings);
        echo json_encode(array('status' => 'ok'));
        exit;
    }

    if ($action === 'admin_warn_user') {
        $userid = trim(isset($_POST['userid']) ? $_POST['userid'] : '');
        $warning = trim(strip_tags(isset($_POST['warning']) ? $_POST['warning'] : ''));
        $data = mk_read_json($usersFile, array('users' => array(), 'total' => 0));
        foreach ($data['users'] as &$u) {
            if (isset($u['id']) && $u['id'] == $userid) {
                $u['warning_msg'] = $warning;
                $u['warning_acked'] = false;
                break;
            }
        }
        unset($u);
        mk_write_json($usersFile, $data);
        echo json_encode(array('status' => 'ok'));
        exit;
    }

    if ($action === 'admin_reply_chat') {
        $userid = trim(isset($_POST['userid']) ? $_POST['userid'] : '');
        $msg = trim(strip_tags(isset($_POST['msg']) ? $_POST['msg'] : ''));
        $chats = mk_read_json($chatsFile, array());
        $chats[] = array(
            'id' => time(),
            'userid' => $userid,
            'user' => 'Admin',
            'wa' => '',
            'msg' => $msg,
            'from_admin' => true,
            'read_by_admin' => true,
            'date' => date('Y-m-d H:i:s')
        );
        foreach ($chats as &$c) {
            if (isset($c['userid']) && $c['userid'] == $userid) $c['read_by_admin'] = true;
        }
        unset($c);
        mk_write_json($chatsFile, $chats);

        $popups = mk_read_json($popupsFile, array());
        $popups[] = array('id' => time(), 'target' => $userid, 'msg' => "Admin: " . $msg, 'media_url' => '', 'media_type' => 'none', 'link' => '', 'read_by' => array());
        mk_write_json($popupsFile, $popups);
        echo json_encode(array('status' => 'ok'));
        exit;
    }

    if ($action === 'admin_send_popup') {
        $popups = mk_read_json($popupsFile, array());
        $popups[] = array(
            'id' => time(),
            'target' => trim(isset($_POST['target']) ? $_POST['target'] : 'all'),
            'msg' => trim(strip_tags(isset($_POST['msg']) ? $_POST['msg'] : '')),
            'media_url' => trim(isset($_POST['media_url']) ? $_POST['media_url'] : ''),
            'media_type' => !empty($_POST['media_url']) ? 'image' : 'none',
            'link' => trim(isset($_POST['link']) ? $_POST['link'] : ''),
            'read_by' => array()
        );
        mk_write_json($popupsFile, $popups);
        echo json_encode(array('status' => 'ok'));
        exit;
    }

    if ($action === 'admin_save_channel') {
        $channels = mk_read_json($channelsFile, array());
        $chId = !empty($_POST['ch_id']) ? trim($_POST['ch_id']) : ('ch_' . uniqid());
        $newCh = array(
            'id' => $chId,
            'name' => trim(strip_tags(isset($_POST['ch_name']) ? $_POST['ch_name'] : '')),
            'network' => trim(strip_tags(isset($_POST['ch_network']) ? $_POST['ch_network'] : 'jazz_tv')),
            'main_category' => trim(strip_tags(isset($_POST['ch_category']) ? $_POST['ch_category'] : 'others')),
            'logo' => trim(isset($_POST['ch_logo']) ? $_POST['ch_logo'] : ''),
            'base_link' => trim(isset($_POST['ch_base']) ? $_POST['ch_base'] : ''),
            'fast_link' => trim(isset($_POST['ch_fast']) ? $_POST['ch_fast'] : '')
        );
        $updated = false;
        foreach ($channels as &$c) {
            if (isset($c['id']) && $c['id'] === $chId) {
                $c = $newCh;
                $updated = true;
                break;
            }
        }
        unset($c);
        if (!$updated) $channels[] = $newCh;
        mk_write_json($channelsFile, $channels);
        echo json_encode(array('status' => 'ok'));
        exit;
    }

    if ($action === 'admin_delete_channel') {
        $chId = trim(isset($_POST['ch_id']) ? $_POST['ch_id'] : '');
        $channels = mk_read_json($channelsFile, array());
        $filtered = array();
        foreach ($channels as $c) {
            if (!isset($c['id']) || $c['id'] !== $chId) $filtered[] = $c;
        }
        mk_write_json($channelsFile, $filtered);
        echo json_encode(array('status' => 'ok'));
        exit;
    }

    if ($action === 'admin_update_version') {
        $version = trim(strip_tags(isset($_POST['version']) ? $_POST['version'] : '5.0'));
        $settings = mk_read_json($settingsFile, array('version' => '5.0', 'blocked_ips' => array()));
        $settings['version'] = $version;
        mk_write_json($settingsFile, $settings);
        echo json_encode(array('status' => 'ok'));
        exit;
    }
}

$data = mk_read_json($usersFile, array('users' => array(), 'total' => 0));
echo json_encode(array('total_users' => isset($data['total']) ? $data['total'] : count($data['users'])));
?>
