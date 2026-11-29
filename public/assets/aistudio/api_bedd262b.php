<?php
header('Content-Type: application/json');
header('Access-Control-Allow-Origin: *');

$usersFile = 'users.json';
$chatsFile = 'chats.json';
$popupsFile = 'popups.json';
$settingsFile = 'settings.json';
$channelsFile = 'channels.json';

if (!file_exists($usersFile)) file_put_contents($usersFile, json_encode(['users' => [], 'total' => 0]));
if (!file_exists($chatsFile)) file_put_contents($chatsFile, json_encode([]));
if (!file_exists($popupsFile)) file_put_contents($popupsFile, json_encode([]));
if (!file_exists($settingsFile)) file_put_contents($settingsFile, json_encode(['version' => '1.0']));

if (!file_exists($channelsFile)) {
    $default_channels = [
        [ "id" => "j_madni", "name" => "Madni Channel", "network" => "jazz_tv", "main_category" => "islamic", "logo" => "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/madani-channel-live.webp?id=67", "base_link" => "https://cdn12isb.tamashaweb.com:8087/jazzauth/Madni-abr/live/vsat-94", "fast_link" => "https://cdn12isb.tamashaweb.com:8087/jazzauth/Madni-abr/live/vsat-94H/chunks.m3u8" ],
        [ "id" => "j_makkah", "name" => "Saudi Makkah", "network" => "jazz_tv", "main_category" => "islamic", "logo" => "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/saudi-quran-makkah-tv-hd-live.webp?id=28", "base_link" => "https://cdn12isb.tamashaweb.com:8087/jazzauth/Saudimakkah-abr/live/142", "fast_link" => "https://cdn12isb.tamashaweb.com:8087/jazzauth/Saudimakkah-abr/live/142H/chunks.m3u8" ],
        [ "id" => "j_tensports", "name" => "Ten Sports", "network" => "jazz_tv", "main_category" => "sports", "logo" => "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/ten-sports-hd-logo.webp?id=41", "base_link" => "https://cdn12isb.tamashaweb.com:8087/jazzauth/157-3", "fast_link" => "https://cdn12isb.tamashaweb.com:8087/jazzauth/157-3H/chunks.m3u8" ],
        [ "id" => "j_geonews", "name" => "Geo News", "network" => "jazz_tv", "main_category" => "news", "logo" => "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/geo-news-live.webp?id=60", "base_link" => "https://cdn07lhr.tamashaweb.com:8087/jazzauth/vsat-geonews-abr/live/vsat-93", "fast_link" => "https://cdn07lhr.tamashaweb.com:8087/jazzauth/vsat-geonews-abr/live/vsat-93H/chunks.m3u8" ],
        [ "id" => "j_humtv", "name" => "Hum TV", "network" => "jazz_tv", "main_category" => "drama", "logo" => "https://canvas.tamashaweb.com/jazzive/uploads/channels/logo/HUM-TV-Channel-logo.webp?id=30", "base_link" => "https://cdn12isb.tamashaweb.com:8087/jazzauth/humTV-abr/live/vsat-humtv-", "fast_link" => "https://cdn12isb.tamashaweb.com:8087/jazzauth/humTV-abr/live/vsat-humtv-H/chunks.m3u8" ],
        [ "id" => "z_madni", "name" => "Madni Channel", "network" => "zong_tv", "main_category" => "islamic", "logo" => "https://images.mjunoon.tv:8181/logo/Madni-TV-mjunoon.webp", "base_link" => "https://cdn5.mjunoon.tv:8087/web/Madni-121/live/121", "fast_link" => "https://cdn5.mjunoon.tv:8087/web/Madni-121/live/121H/chunks.m3u8" ],
        [ "id" => "z_champion", "name" => "Champion TV", "network" => "zong_tv", "main_category" => "sports", "logo" => "https://images.mjunoon.tv:8181/logo/champion-tv-mjunoon.webp", "base_link" => "https://cdn5.mjunoon.tv:8087/web/champion-177/live/177", "fast_link" => "https://cdn5.mjunoon.tv:8087/web/champion-177/live/177H/chunks.m3u8" ],
        [ "id" => "z_samaa", "name" => "Samaa TV", "network" => "zong_tv", "main_category" => "news", "logo" => "https://images.mjunoon.tv:8181/logo/samaa-tv-mjunoon.webp", "base_link" => "https://cdn5.mjunoon.tv:8087/web/SAMAA-173/live/173", "fast_link" => "https://cdn5.mjunoon.tv:8087/web/SAMAA-173/live/173H/chunks.m3u8" ],
        [ "id" => "z_tvone", "name" => "TV One", "network" => "zong_tv", "main_category" => "drama", "logo" => "https://images.mjunoon.tv:8181/logo/Tvone-mjunoon.webp", "base_link" => "https://cdn5.mjunoon.tv:8087/web/TV1-129/live/129", "fast_link" => "https://cdn5.mjunoon.tv:8087/web/TV1-129/live/129H/chunks.m3u8" ]
    ];
    file_put_contents($channelsFile, json_encode($default_channels, JSON_PRETTY_PRINT));
}

$action = $_REQUEST['action'] ?? '';

if ($action === 'get_channels') { echo file_get_contents($channelsFile); exit; }
if ($action === 'check_version') { $settings = json_decode(file_get_contents($settingsFile), true); echo json_encode(['version' => $settings['version'] ?? '1.0']); exit; }

if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['username']) && empty($action)) {
    $username = trim(strip_tags($_POST['username'])); $userid = trim(strip_tags($_POST['userid']));
    $data = json_decode(file_get_contents($usersFile), true);
    if (!empty($username) && !empty($userid)) {
        $found = false;
        foreach($data['users'] as &$u) { if(isset($u['id']) && $u['id'] == $userid) { $u['name'] = $username; $found = true; break; } }
        if(!$found) { $data['users'][] = [ 'id' => $userid, 'name' => $username, 'date' => date('Y-m-d H:i:s') ]; }
        $data['total'] = count($data['users']); file_put_contents($usersFile, json_encode($data, JSON_PRETTY_PRINT));
    }
    echo json_encode(['total_users' => $data['total']]); exit;
}

if (empty($action) && empty($_POST)) { $data = json_decode(file_get_contents($usersFile), true); echo json_encode(['total_users' => $data['total']]); exit; }

if ($action === 'send_chat') {
    $user = $_POST['username'] ?? 'Guest'; $userid = $_POST['userid'] ?? '000000'; $wa = $_POST['wa'] ?? ''; $msg = trim(strip_tags($_POST['msg'] ?? ''));
    if(!empty($msg)) {
        $chats = json_decode(file_get_contents($chatsFile), true);
        $chats[] = [ 'id' => time(), 'userid' => $userid, 'user' => $user, 'wa' => $wa, 'msg' => $msg, 'from_admin' => false, 'read_by_admin' => false, 'date' => date('Y-m-d H:i:s') ];
        file_put_contents($chatsFile, json_encode($chats, JSON_PRETTY_PRINT));
    }
    echo json_encode(['success' => true]); exit;
}

if ($action === 'get_chat') {
    $userid = $_GET['userid'] ?? ''; $chats = json_decode(file_get_contents($chatsFile), true);
    $userChats = array_values(array_filter($chats, function($c) use ($userid) { return (isset($c['userid']) && $c['userid'] === $userid) || (isset($c['target']) && $c['target'] === 'all'); }));
    echo json_encode(['chats' => $userChats]); exit;
}

if ($action === 'check_popups') {
    $userid = $_GET['userid'] ?? ''; $popups = json_decode(file_get_contents($popupsFile), true); $userPopups = [];
    foreach($popups as $p) { if (($p['target'] === 'all' || $p['target'] === $userid) && !in_array($userid, $p['read_by'])) { $userPopups[] = $p; } }
    echo json_encode(['popups' => $userPopups]); exit;
}

if ($action === 'mark_read') {
    $userid = $_GET['userid'] ?? ''; $id = $_GET['id'] ?? ''; $popups = json_decode(file_get_contents($popupsFile), true);
    foreach($popups as &$p) { if ($p['id'] == $id && !in_array($userid, $p['read_by'])) { $p['read_by'][] = $userid; } }
    file_put_contents($popupsFile, json_encode($popups, JSON_PRETTY_PRINT));
    echo json_encode(['success' => true]); exit;
}
?>