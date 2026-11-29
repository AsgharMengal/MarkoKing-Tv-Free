<?php
session_start();
$admin_password = "na0314"; 

if (isset($_POST['login'])) {
    if ($_POST['password'] === $admin_password) {
        $_SESSION['admin_logged_in'] = true;
    } else {
        $error = "Galat Password!";
    }
}

if (isset($_GET['logout'])) {
    session_destroy();
    header("Location: admin.php");
    exit;
}

$usersFile = 'users.json';
$chatsFile = 'chats.json';
$popupsFile = 'popups.json';
$settingsFile = 'settings.json';
$channelsFile = 'channels.json';

if (!file_exists($usersFile)) file_put_contents($usersFile, json_encode(['users' => [], 'total' => 0]));
if (!file_exists($chatsFile)) file_put_contents($chatsFile, json_encode([]));
if (!file_exists($popupsFile)) file_put_contents($popupsFile, json_encode([]));
if (!file_exists($settingsFile)) file_put_contents($settingsFile, json_encode(['version' => '1.0']));
if (!file_exists($channelsFile)) file_put_contents($channelsFile, json_encode([]));

// AJAX UPLOAD SYSTEM FOR POPUP WITH MEDIA
if (isset($_POST['send_popup_ajax'])) {
    $target = trim($_POST['target']); 
    $msg = trim($_POST['msg']);
    $link_url = trim($_POST['link_url'] ?? '');
    
    $media_url = '';
    $media_type = 'none';
    
    if(isset($_FILES['media_file']) && $_FILES['media_file']['error'] == 0){
        $dir = 'uploads/';
        if(!is_dir($dir)) mkdir($dir, 0777, true);
        $filename = time() . '_' . basename($_FILES['media_file']['name']);
        $filename = preg_replace("/[^a-zA-Z0-9.-_]/", "", $filename); 
        $target_file = $dir . $filename;
        
        if(move_uploaded_file($_FILES['media_file']['tmp_name'], $target_file)){
            $media_url = $target_file;
            $ext = strtolower(pathinfo($target_file, PATHINFO_EXTENSION));
            if(in_array($ext, ['mp4', 'webm', 'ogg', 'mov'])) { $media_type = 'video'; } else { $media_type = 'image'; }
        }
    }
    
    $popups = json_decode(file_get_contents($popupsFile), true);
    $popups[] = ['id' => time(), 'target' => $target, 'msg' => $msg, 'media_url' => $media_url, 'media_type' => $media_type, 'link' => $link_url, 'read_by' => []];
    file_put_contents($popupsFile, json_encode($popups, JSON_PRETTY_PRINT));
    
    echo json_encode(['status' => 'success']);
    exit;
}

if (isset($_SESSION['admin_logged_in'])) {
    
    if (isset($_POST['update_version'])) {
        $new_version = trim($_POST['new_version']);
        $settings = json_decode(file_get_contents($settingsFile), true);
        $settings['version'] = $new_version;
        file_put_contents($settingsFile, json_encode($settings, JSON_PRETTY_PRINT));
        $success_msg = "App Version Updated! Sab users ko naya data push kar diya gaya hai.";
    }

    if (isset($_POST['save_channel'])) {
        $channels = json_decode(file_get_contents($channelsFile), true);
        $ch_id = !empty($_POST['ch_id']) ? $_POST['ch_id'] : "ch_" . uniqid();
        
        $new_channel = [
            "id" => $ch_id, "name" => $_POST['ch_name'], "network" => $_POST['ch_network'],
            "main_category" => $_POST['ch_category'], "logo" => $_POST['ch_logo'],
            "base_link" => $_POST['ch_base'], "fast_link" => $_POST['ch_fast']
        ];

        $updated = false;
        foreach($channels as &$c) { if($c['id'] === $ch_id) { $c = $new_channel; $updated = true; break; } }
        if(!$updated) { $channels[] = $new_channel; }
        file_put_contents($channelsFile, json_encode($channels, JSON_PRETTY_PRINT));
        header("Location: admin.php?ch_success=1"); 
        exit;
    }

    if (isset($_POST['delete_channel'])) {
        $ch_id = $_POST['delete_id'];
        $channels = json_decode(file_get_contents($channelsFile), true);
        $channels = array_values(array_filter($channels, function($c) use ($ch_id) { return $c['id'] !== $ch_id; }));
        file_put_contents($channelsFile, json_encode($channels, JSON_PRETTY_PRINT));
        $success_msg = "Channel deleted!";
    }
    
    if (isset($_POST['direct_reply'])) {
        $target_id = trim($_POST['target_id']);
        $msg = trim($_POST['reply_msg']);
        
        $chats = json_decode(file_get_contents($chatsFile), true);
        $chats[] = ['id' => time(), 'userid' => $target_id, 'user' => 'Admin', 'wa' => '', 'msg' => $msg, 'from_admin' => true, 'date' => date('Y-m-d H:i:s')];
        foreach($chats as &$c) { if ($c['userid'] == $target_id) { $c['read_by_admin'] = true; } }
        file_put_contents($chatsFile, json_encode($chats, JSON_PRETTY_PRINT));
        
        $popups = json_decode(file_get_contents($popupsFile), true);
        $popups[] = ['id' => time(), 'target' => $target_id, 'msg' => "Admin: " . $msg, 'media_url'=>'', 'media_type'=>'none', 'link'=>'', 'read_by' => []];
        file_put_contents($popupsFile, json_encode($popups, JSON_PRETTY_PRINT));
        
        $success_msg = "Reply sent to User ID: $target_id!";
    }

    if (isset($_POST['mark_read_chat'])) {
        $target_id = trim($_POST['target_id']);
        $chats = json_decode(file_get_contents($chatsFile), true);
        foreach($chats as &$c) { if ($c['userid'] == $target_id) { $c['read_by_admin'] = true; } }
        file_put_contents($chatsFile, json_encode($chats, JSON_PRETTY_PRINT));
    }
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Admin Panel - MarkoKING TV</title>
    <link href='https://unpkg.com/boxicons@2.1.4/css/boxicons.min.css' rel='stylesheet'>
    <style>
        body { background: #111; color: #fff; font-family: 'Segoe UI', Tahoma, sans-serif; padding: 20px; text-align: center; margin: 0; }
        h1 { color: #00FFFF; margin: 0;}
        .stats { background: #222; padding: 15px; border-radius: 10px; border: 1px solid #00FFFF; display: inline-block; margin-bottom: 20px; font-size: 18px; font-weight: bold; }
        table { width: 100%; max-width: 900px; margin: 20px auto; border-collapse: collapse; background: #1a1a1a; border-radius: 10px; overflow: hidden; }
        th, td { padding: 12px; border: 1px solid #333; text-align: left; }
        th { background: #00FFFF; color: #000; font-weight: bold; text-align: center; }
        td { text-align: center; color: #ddd; }
        .form-box { background: #222; padding: 20px; border-radius: 10px; border: 1px solid #00FFFF; max-width: 500px; margin: 20px auto; text-align: left; }
        input, select, textarea { width: 100%; padding: 10px; margin: 10px 0; border-radius: 5px; border: 1px solid #00FFFF; background: #111; color: #fff; box-sizing: border-box; }
        button { background: #00FFFF; color: #000; padding: 10px 20px; border: none; font-weight: bold; border-radius: 5px; cursor: pointer; width: 100%; transition: 0.3s;}
        button:hover { background: #00cccc; }
        button:disabled { background: #555; cursor: not-allowed; color: #aaa; }
        .logout-btn { background: #E50914; color: white; border-color: #E50914; margin-top: 20px; width: auto; padding: 8px 15px;}
        .msg-alert { background: #28a745; padding: 10px; border-radius: 5px; margin-bottom: 10px; width: 50%; margin: 10px auto;}
        
        .admin-notif-modal { display: none; position: fixed; top: 0; left: 0; width: 100%; height: 100%; background: rgba(0,0,0,0.85); z-index: 1000; overflow-y: auto; padding: 20px; backdrop-filter: blur(5px); }
        .admin-notif-content { max-width: 800px; margin: 20px auto; background: #1a1a1a; border: 2px solid #00FFFF; border-radius: 10px; padding: 20px; position: relative; }
        .close-notif { position: absolute; right: 15px; top: 15px; font-size: 28px; cursor: pointer; color: #fff; background: transparent; border: none; width: auto; padding: 0; }
        
        .chat-group { background: #111; border: 1px solid #444; border-radius: 10px; padding: 15px; margin-bottom: 20px; text-align: left; }
        .chat-group.unread { border: 2px solid #00FF00; box-shadow: 0 0 10px rgba(0, 255, 0, 0.3); }
        .chat-header { border-bottom: 1px solid #333; padding-bottom: 10px; margin-bottom: 10px; display: flex; justify-content: space-between; align-items: center; }
        .chat-wa { color: #25D366; font-size: 16px; font-weight: bold; background: rgba(37, 211, 102, 0.1); padding: 5px 10px; border-radius: 5px; }
        .chat-msgs { max-height: 200px; overflow-y: auto; background: #0a0a0a; padding: 10px; border-radius: 5px; margin-bottom: 10px; }
        .chat-msg-row { margin-bottom: 5px; font-size: 14px; }
        .reply-box { display: flex; gap: 10px; }
        .reply-box input { margin: 0; }
        .reply-box button { width: 120px; background: #ffaa00; }
        .mark-read-btn { background: #00FF00; color: #000; width: auto; padding: 5px 10px; font-size: 12px; margin-left: 10px; }
        
        .top-bar { display: flex; justify-content: space-between; align-items: center; max-width: 900px; margin: 0 auto 20px auto; padding: 10px 20px; background: #222; border-radius: 10px; border: 1px solid #333; }
    </style>
</head>
<body>
    <script>
        if ( window.history.replaceState ) { window.history.replaceState( null, null, window.location.href ); }
    </script>

    <?php if (!isset($_SESSION['admin_logged_in'])): ?>
        <div class="form-box" style="text-align: center;">
            <h2>Login Required</h2>
            <?php if(isset($error)) echo "<p style='color: red;'>$error</p>"; ?>
            <form method="POST">
                <input type="password" name="password" placeholder="Enter Admin Password" required>
                <button type="submit" name="login">Login</button>
            </form>
        </div>
    <?php else: ?>
    
        <?php
        $chatsData = json_decode(file_get_contents($chatsFile), true);
        $unread_count = 0;
        foreach($chatsData as $c) {
            if(!$c['from_admin'] && empty($c['read_by_admin'])) { $unread_count++; }
        }
        ?>

        <div class="top-bar">
            <h1>👑 MarkoKING TV - Admin Panel</h1>
            <div>
                <button onclick="document.getElementById('adminNotifModal').style.display='block'" style="width: auto; background: transparent; border: none; color: #00FFFF; font-size: 30px; position: relative; cursor: pointer; padding: 5px;">
                    <i class='bx bxs-bell-ring'></i>
                    <?php if($unread_count > 0): ?>
                        <span style="position: absolute; top: 0px; right: 0px; background: #ff0055; color: white; border-radius: 50%; font-size: 12px; padding: 2px 6px; font-weight: bold;"><?= $unread_count ?></span>
                    <?php endif; ?>
                </button>
                <a href="?logout=true"><button class="logout-btn" style="margin-top: 0; margin-left: 15px;">Logout</button></a>
            </div>
        </div>

        <?php if(isset($success_msg)) echo "<div class='msg-alert'>$success_msg</div>"; ?>
        <?php if(isset($_GET['ch_success'])) echo "<div class='msg-alert'>Channel saved successfully!</div>"; ?>

        <?php
            $settings = json_decode(file_get_contents($settingsFile), true);
            $current_version = $settings['version'] ?? '1.0';
        ?>
        <div class="form-box">
            <h3><i class='bx bx-cloud-upload'></i> Push App Update</h3>
            <form method="POST">
                <label>Current Live Version: <b style="color: #ffaa00; font-size: 16px;"><?php echo $current_version; ?></b></label>
                <input type="text" name="new_version" placeholder="E.g. 1.2" required value="<?php echo $current_version; ?>">
                <button type="submit" name="update_version" style="background: #ffaa00; color: #000;" onclick="showSending(this)">Push Naya Update</button>
            </form>
        </div>

        <hr style="border-color: #333; max-width: 800px; margin: 40px auto;">

        <div class="form-box">
            <h3><i class='bx bx-broadcast'></i> Global Media Pop-up (To All)</h3>
            <form id="globalPopupForm" enctype="multipart/form-data">
                <input type="hidden" name="target" value="all">
                <label>Pop-up Message:</label>
                <textarea name="msg" placeholder="Pop-up text yahan likhein..." required></textarea>
                
                <label>Upload Media (Image / Video):</label>
                <input type="file" name="media_file" accept="image/*,video/*" style="margin-bottom: 10px; background: #333; padding: 5px;">
                
                <label>Website Link Button (Optional):</label>
                <input type="text" name="link_url" placeholder="e.g. https://google.com">
                
                <button type="submit" id="globalPopupBtn" style="margin-top: 10px;">Send To All Users</button>
                
                <div id="uploadProgressContainer" style="display:none; width: 100%; background: #333; height: 10px; border-radius: 5px; margin-top: 15px;">
                    <div id="uploadProgressBar" style="width: 0%; height: 100%; background: #00FFFF; transition: 0.2s;"></div>
                </div>
                <div id="uploadPercentText" style="color:#00FFFF; font-size:14px; margin-top:5px; display:none; font-weight:bold;">0% Complete</div>
            </form>
        </div>

        <script>
        document.getElementById('globalPopupForm').addEventListener('submit', function(e) {
            e.preventDefault();
            let formData = new FormData(this);
            formData.append('send_popup_ajax', '1');
            
            let btn = document.getElementById('globalPopupBtn');
            let progressContainer = document.getElementById('uploadProgressContainer');
            let progressBar = document.getElementById('uploadProgressBar');
            let percentText = document.getElementById('uploadPercentText');
            
            btn.innerText = "Uploading... 0%"; btn.disabled = true;
            progressContainer.style.display = 'block'; percentText.style.display = 'block';

            let xhr = new XMLHttpRequest();
            xhr.open('POST', 'admin.php', true);
            xhr.upload.onprogress = function(e) {
                if (e.lengthComputable) {
                    let percentComplete = Math.round((e.loaded / e.total) * 100);
                    progressBar.style.width = percentComplete + '%';
                    percentText.innerText = percentComplete + '% Complete';
                    btn.innerText = "Uploading... " + percentComplete + "%";
                }
            };
            xhr.onload = function() {
                if (xhr.status === 200) {
                    btn.innerText = "Sent & Processing... ✔";
                    setTimeout(() => { location.reload(); }, 1500); 
                }
            };
            xhr.send(formData);
        });
        
        function showSending(btn) {
            btn.innerHTML = "Sending... <i class='bx bx-loader bx-spin'></i>";
            btn.style.opacity = "0.7";
        }
        </script>

        <hr style="border-color: #333; max-width: 800px; margin: 40px auto;">

        <h2 style="color: #00FFFF;">📺 Channel Manager</h2>
        <div class="form-box" style="max-width: 800px;">
            <h3>Add / Edit Channel</h3>
            <form method="POST" id="channelForm" onsubmit="showSending(this.querySelector('button[type=submit]'))">
                <input type="hidden" name="ch_id" id="ch_id">
                <div style="display:flex; gap:10px;">
                    <input type="text" name="ch_name" id="ch_name" placeholder="Channel Name (e.g. Hum TV)" required>
                    <select name="ch_network" id="ch_network" required>
                        <option value="jazz_tv">Jazz TV</option><option value="zong_tv">Zong TV</option>
                    </select>
                    <select name="ch_category" id="ch_category" required>
                        <option value="news">News</option><option value="sports">Sports</option>
                        <option value="drama">Drama</option><option value="movies">Movies</option>
                        <option value="islamic">Islamic</option><option value="music">Music</option>
                        <option value="others">Others</option>
                    </select>
                </div>
                <input type="text" name="ch_logo" id="ch_logo" placeholder="Logo URL" required>
                <input type="text" name="ch_base" id="ch_base" placeholder="Main Link / Base Link (Optional)">
                <input type="text" name="ch_fast" id="ch_fast" placeholder="Fast Link (Chunks.m3u8) (Optional)">
                <button type="submit" name="save_channel" style="background: #28a745; color: #fff;">Save Channel</button>
                <button type="button" onclick="document.getElementById('channelForm').reset(); document.getElementById('ch_id').value='';" style="background: #555; color: #fff; margin-top:5px;">Clear Form</button>
            </form>
        </div>

        <div style="max-width: 900px; margin: 0 auto; text-align: right;">
            <input type="text" id="searchChannelInput" onkeyup="filterAdminChannels()" placeholder="🔍 Search Channel By Name..." style="width: 250px; background: #222;">
        </div>

        <?php
        $channelsList = json_decode(file_get_contents($channelsFile), true);
        if(count($channelsList) > 0) {
            echo "<table id='channelTable'><tr><th>Name</th><th>Network</th><th>Category</th><th>Action</th></tr>";
            foreach($channelsList as $ch) {
                $jsData = htmlspecialchars(json_encode($ch), ENT_QUOTES, 'UTF-8');
                echo "<tr>
                        <td><b>{$ch['name']}</b></td><td>{$ch['network']}</td><td>{$ch['main_category']}</td>
                        <td>
                            <button onclick='editChannel($jsData)' style='width:auto; padding:5px 10px; background:#ffaa00; color:#000;'>Edit</button>
                            <form method='POST' style='display:inline-block;'>
                                <input type='hidden' name='delete_id' value='{$ch['id']}'>
                                <button type='submit' name='delete_channel' style='width:auto; padding:5px 10px; background:#E50914; color:#fff;' onclick='return confirm(\"Are you sure?\");'>Delete</button>
                            </form>
                        </td>
                      </tr>";
            }
            echo "</table>";
        }
        ?>

        <h2 style="margin-top: 40px; color:#00FFFF;">👥 All Users Details (ID & Name)</h2>
        <div style="max-width: 900px; margin: 0 auto; text-align: right;">
            <input type="text" id="searchUserInput" onkeyup="filterAllUsers()" placeholder="🔍 Search Name or ID..." style="width: 250px; background: #222;">
        </div>
        
        <?php
        $userData = json_decode(file_get_contents($usersFile), true);
        $allUsers = $userData['users'] ?? [];
        echo "<div class='stats'>Total Family Members: " . count($allUsers) . "</div>";
        if(count($allUsers) > 0) {
            echo "<table id='usersTable'><tr><th>#</th><th>User ID</th><th>Username</th><th>Join Date</th><th>Action</th></tr>";
            $i = 1;
            foreach(array_reverse($allUsers) as $user) {
                $uid = !empty($user['id']) ? $user['id'] : 'Old_User';
                $uname = !empty($user['name']) ? $user['name'] : 'Unknown';
                $udate = !empty($user['date']) ? $user['date'] : 'N/A';
                
                echo "<tr>
                        <td>{$i}</td>
                        <td style='color:#00FFFF; font-weight:bold; font-size:16px;'>{$uid}</td>
                        <td style='color:#ffaa00; font-weight:bold; font-size:16px;'>{$uname}</td>
                        <td>{$udate}</td>
                        <td><button onclick=\"openDirectMessage('{$uid}', '{$uname}')\" style='width:auto; padding:5px 10px; background:var(--primary-color); color:#000;'>Message</button></td>
                      </tr>";
                $i++;
            }
            echo "</table>";
        } else { echo "<p>No users yet.</p>"; }
        ?>

        <script>
        function editChannel(data) {
            document.getElementById('ch_id').value = data.id; document.getElementById('ch_name').value = data.name;
            document.getElementById('ch_network').value = data.network; document.getElementById('ch_category').value = data.main_category;
            document.getElementById('ch_logo').value = data.logo; document.getElementById('ch_base').value = data.base_link;
            document.getElementById('ch_fast').value = data.fast_link;
            window.scrollTo(0, document.getElementById('channelForm').offsetTop - 50);
        }

        function filterAdminChannels() {
            let input = document.getElementById('searchChannelInput').value.toLowerCase(); let table = document.getElementById('channelTable'); let tr = table.getElementsByTagName('tr');
            for (let i = 1; i < tr.length; i++) {
                let td = tr[i].getElementsByTagName('td')[0];
                if (td) { tr[i].style.display = (td.textContent || td.innerText).toLowerCase().indexOf(input) > -1 ? "" : "none"; }
            }
        }
        
        function filterAllUsers() {
            let input = document.getElementById('searchUserInput').value.toLowerCase(); let table = document.getElementById('usersTable'); let tr = table.getElementsByTagName('tr');
            for (let i = 1; i < tr.length; i++) {
                let idCol = tr[i].getElementsByTagName('td')[1]; let nameCol = tr[i].getElementsByTagName('td')[2];
                if (idCol || nameCol) {
                    let textValue = (idCol.textContent || idCol.innerText) + " " + (nameCol.textContent || nameCol.innerText);
                    tr[i].style.display = textValue.toLowerCase().indexOf(input) > -1 ? "" : "none";
                }
            }
        }
        
        function filterChats() {
            let input = document.getElementById('searchChatInput').value.toLowerCase(); let groups = document.getElementsByClassName('chat-group');
            for (let i = 0; i < groups.length; i++) {
                let header = groups[i].getElementsByClassName('chat-header')[0];
                if (header) { groups[i].style.display = (header.textContent || header.innerText).toLowerCase().indexOf(input) > -1 ? "" : "none"; }
            }
        }
        
        function openDirectMessage(uid, uname) {
            document.getElementById('directMsgUserId').value = uid; document.getElementById('directMsgUserName').innerText = uname;
            document.getElementById('directMsgModal').style.display = 'block';
        }
        </script>

        <div id="adminNotifModal" class="admin-notif-modal">
            <div class="admin-notif-content">
                <button class="close-notif" onclick="document.getElementById('adminNotifModal').style.display='none'"><i class='bx bx-x'></i></button>
                <h2 style="color: #00FFFF; text-align: left; margin-top: 0;"><i class='bx bx-bell'></i> Users Messages & Reply Center</h2>
                
                <input type="text" id="searchChatInput" onkeyup="filterChats()" placeholder="🔍 Search User Name ya ID se talash karein..." style="margin-bottom: 20px; background: #000; font-size:16px;">

                <?php
                $groupedChats = [];
                foreach($chatsData as $c) {
                    $uid = $c['userid'] ?? 'Unknown';
                    if(!isset($groupedChats[$uid])) { $groupedChats[$uid] = ['username' => $c['user'], 'wa' => '', 'messages' => [], 'has_unread' => false]; }
                    if(!empty($c['wa'])) { $groupedChats[$uid]['wa'] = $c['wa']; }
                    if(!$c['from_admin']) { $groupedChats[$uid]['username'] = $c['user']; }
                    if(!$c['from_admin'] && empty($c['read_by_admin'])) { $groupedChats[$uid]['has_unread'] = true; }
                    $groupedChats[$uid]['messages'][] = $c;
                }

                if(count($groupedChats) > 0) {
                    foreach(array_reverse($groupedChats, true) as $uid => $data) {
                        if($uid === 'Unknown' || empty($data['messages'])) continue;
                        $waDisplay = !empty($data['wa']) ? "<i class='bx bxl-whatsapp'></i> " . $data['wa'] : "No Number";
                        $unreadClass = $data['has_unread'] ? 'unread' : '';
                        
                        echo "<div class='chat-group $unreadClass'>";
                        echo "<div class='chat-header'>";
                        echo "<div><b style='color:#ffaa00; font-size:20px;'>{$data['username']}</b> <br><span style='color:#00FFFF; font-size:16px; font-weight:bold;'>ID: $uid</span></div>";
                        
                        echo "<div>";
                        if($data['has_unread']) {
                            echo "<form method='POST' style='display:inline;'><input type='hidden' name='target_id' value='$uid'><button type='submit' name='mark_read_chat' class='mark-read-btn'>Mark Read ✔</button></form>";
                        }
                        echo "</div></div>"; 
                        echo "<div class='chat-wa' style='margin-bottom:10px;'>$waDisplay</div>";
                        
                        echo "<div class='chat-msgs'>";
                        foreach($data['messages'] as $msg) {
                            $time = date('d M, h:i A', strtotime($msg['date']));
                            if($msg['from_admin']) { echo "<div class='chat-msg-row' style='color: #00FFFF; text-align: right;'><i>($time)</i> <b>Admin:</b> {$msg['msg']}</div>";
                            } else { echo "<div class='chat-msg-row' style='color: #fff;'><b>User:</b> {$msg['msg']} <i style='color:#666;'>($time)</i></div>"; }
                        }
                        echo "</div>";
                        
                        echo "<form method='POST' class='reply-box' onsubmit='showSending(this.querySelector(\"button\"))'>";
                        echo "<input type='hidden' name='target_id' value='$uid'>";
                        echo "<input type='text' name='reply_msg' placeholder='Type direct reply here...' required>";
                        echo "<button type='submit' name='direct_reply'>Send Reply <i class='bx bx-send'></i></button>";
                        echo "</form></div>";
                    }
                } else { echo "<p style='text-align: left; color: #888;'>No messages yet.</p>"; }
                ?>
            </div>
        </div>

        <div id="directMsgModal" class="admin-notif-modal" style="z-index: 2000;">
            <div class="form-box" style="position: relative;">
                <button class="close-notif" onclick="document.getElementById('directMsgModal').style.display='none'" style="right: 5px; top: 5px; font-size:24px;"><i class='bx bx-x'></i></button>
                <h3>Send Direct Message</h3>
                <p>To: <b id="directMsgUserName" style="color:#ffaa00;"></b></p>
                <form method="POST" onsubmit="showSending(this.querySelector('button[type=submit]'))">
                    <input type="hidden" name="target_id" id="directMsgUserId">
                    <textarea name="reply_msg" placeholder="Write your message here..." required></textarea>
                    <button type="submit" name="direct_reply" style="background:#00FFFF; color:#000; margin-top:10px;">Send Message</button>
                </form>
            </div>
        </div>

    <?php endif; ?>
</body>
</html>