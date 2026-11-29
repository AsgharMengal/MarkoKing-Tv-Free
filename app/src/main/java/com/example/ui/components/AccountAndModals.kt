package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BroadcastOnPersonal
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ChatMessageEntity
import com.example.data.model.IpInspectionResult
import com.example.data.model.PopupMessageEntity
import com.example.data.model.UserProfileEntity
import com.example.data.model.formatDuration
import com.example.data.remote.InMemoryCookieJar
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.JazzMagenta
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.ZongLime

@Composable
fun NetworkPickerDialog(
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), MaterialTheme.shapes.large)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.img_marko_brand),
                    contentDescription = "MarkoKING TV Brand",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Select Your Network",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Choose Jazz TV or Zong TV mode. You can switch anytime from the top bar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { onSelect("jazz_tv") },
                    colors = ButtonDefaults.buttonColors(containerColor = JazzMagenta, contentColor = Color.White),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("select_jazz_network_btn")
                ) {
                    Icon(Icons.Default.BroadcastOnPersonal, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Jazz TV User", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSelect("zong_tv") },
                    colors = ButtonDefaults.buttonColors(containerColor = ZongLime, contentColor = Color.Black),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("select_zong_network_btn")
                ) {
                    Icon(Icons.Default.BroadcastOnPersonal, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Zong TV User", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CreateAccountDialog(
    ipInspection: IpInspectionResult?,
    isCheckingIp: Boolean,
    onRetryIpCheck: () -> Unit,
    onSubmit: (name: String, whatsapp: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }

    Dialog(onDismissRequest = {}) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ElectricCyan.copy(alpha = 0.55f), MaterialTheme.shapes.large)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.img_marko_brand),
                    contentDescription = "MarkoKING TV Logo",
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Create TV Account",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Your mobile IP & device profile are checked and registered with the Admin Panel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))

                // Live IP Diagnostic Badge
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isCheckingIp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ElectricCyan
                                )
                            } else {
                                Icon(
                                    Icons.Default.Public,
                                    contentDescription = "IP Status",
                                    tint = EmeraldOnline,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isCheckingIp) "Checking Mobile IP..."
                                    else "Verified IP: ${ipInspection?.publicIp ?: "Detecting..."}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = ipInspection?.let { "Local: ${it.localIp} • ${it.deviceInfo}" }
                                        ?: "Inspecting device network interface",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onRetryIpCheck,
                            modifier = Modifier.testTag("recheck_ip_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Re-check IP", tint = ElectricCyan)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_name_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("WhatsApp Number (Optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_whatsapp_input")
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { onSubmit(name, whatsapp) },
                    enabled = name.trim().length >= 3,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("account_create_submit_btn")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Verify IP & Continue", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BlockedUserOverlay(
    user: UserProfileEntity,
    onAppealToAdmin: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A060B), Color(0xFF060B18))
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, CrimsonAlert, MaterialTheme.shapes.large)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(CrimsonAlert.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Block, contentDescription = "Blocked", tint = CrimsonAlert, modifier = Modifier.size(40.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Account Blocked by Admin",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrimsonAlert,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = user.blockReason.ifBlank { "Your account or IP address has been restricted from streaming." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("User: ${user.name} (ID: ${user.userId})", style = MaterialTheme.typography.labelLarge)
                        Text("IP Address: ${user.ipAddress}", style = MaterialTheme.typography.labelSmall, color = NeonAmber)
                        Text("Watch Time: ${formatDuration(user.totalWatchSeconds)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onAppealToAdmin,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("blocked_appeal_btn")
                ) {
                    Text("Contact Admin to Unblock")
                }
            }
        }
    }
}

@Composable
fun AdminWarningDialog(
    warningMessage: String,
    onAcknowledge: () -> Unit,
    onReplyAdmin: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        icon = {
            Icon(Icons.Default.Warning, contentDescription = "Warning", tint = NeonAmber, modifier = Modifier.size(36.dp))
        },
        title = { Text("Admin Warning Notice", color = NeonAmber, fontWeight = FontWeight.Bold) },
        text = { Text(warningMessage, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            Button(
                onClick = onAcknowledge,
                colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color.Black),
                modifier = Modifier.testTag("warning_ack_btn")
            ) {
                Text("I Understand")
            }
        },
        dismissButton = {
            TextButton(onClick = onReplyAdmin, modifier = Modifier.testTag("warning_reply_btn")) {
                Text("Message Admin")
            }
        }
    )
}

@Composable
fun AdminBroadcastPopupDialog(
    popup: PopupMessageEntity,
    onDismiss: () -> Unit,
    onQuickReply: (String) -> Unit
) {
    val context = LocalContext.current
    var replyText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, ElectricCyan, MaterialTheme.shapes.large)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = ElectricCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(popup.title, style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                if (popup.mediaUrl.isNotBlank() && popup.mediaType == "image") {
                    Spacer(Modifier.height(10.dp))
                    AsyncImage(
                        model = popup.mediaUrl,
                        contentDescription = "Broadcast Media",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(popup.message, style = MaterialTheme.typography.bodyLarge)
                if (popup.actionLink.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val url = if (popup.actionLink.startsWith("http")) popup.actionLink else "https://${popup.actionLink}"
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Link")
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Quick reply to admin...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("popup_quick_reply_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (replyText.isNotBlank()) {
                                onQuickReply(replyText)
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElectricCyan)
                            .testTag("popup_quick_reply_send")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Reply", tint = Color.Black)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportChatSheet(
    user: UserProfileEntity?,
    chats: List<ChatMessageEntity>,
    onSend: (whatsapp: String, msg: String) -> Unit,
    onDismiss: () -> Unit
) {
    var whatsapp by remember(user?.whatsapp) { mutableStateOf(user?.whatsapp.orEmpty()) }
    var msg by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text("Support & Channel Request", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Direct chat with MarkoKING Admin • User ID: ${user?.userId ?: "Guest"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 260.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (chats.isEmpty()) {
                    item {
                        Text(
                            "No messages yet. Ask Admin to add a channel or help with playback.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    items(chats) { c ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (c.fromAdmin) Alignment.Start else Alignment.End
                        ) {
                            Surface(
                                color = if (c.fromAdmin) ElectricCyan.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = if (c.fromAdmin) "Admin" else "You",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (c.fromAdmin) ElectricCyan else MaterialTheme.colorScheme.primary
                                    )
                                    Text(c.message, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = whatsapp,
                onValueChange = { whatsapp = it },
                label = { Text("WhatsApp Number (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = msg,
                    onValueChange = { msg = it },
                    placeholder = { Text("Write message or channel request...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (msg.isNotBlank()) {
                            onSend(whatsapp, msg)
                            msg = ""
                        }
                    },
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    popups: List<PopupMessageEntity>,
    onSelectPopup: (PopupMessageEntity) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text("Notifications & Alerts", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(10.dp))
            if (popups.isEmpty()) {
                Text(
                    "No notifications yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(popups, key = { it.id }) { p ->
                        Card(
                            onClick = { onSelectPopup(p) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(p.title, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                    if (!p.isRead) {
                                        Text("NEW", style = MaterialTheme.typography.labelSmall, color = NeonAmber)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(p.message, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun SleepTimerDialog(
    currentRemainingSec: Long,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep Timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentRemainingSec > 0) {
                    Text("Remaining: ${formatDuration(currentRemainingSec)}", color = ElectricCyan)
                }
                listOf(0 to "Off", 15 to "15 Minutes", 30 to "30 Minutes", 60 to "60 Minutes").forEach { (mins, label) ->
                    OutlinedButton(
                        onClick = {
                            onSelectMinutes(mins)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun WelcomeAndAboutDialog(
    user: UserProfileEntity?,
    totalMembers: Int,
    appVersion: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ElectricCyan.copy(alpha = 0.45f), MaterialTheme.shapes.large)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.img_marko_brand),
                    contentDescription = "MarkoKING TV",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(10.dp))
                Text("MarkoKING TV v$appVersion", style = MaterialTheme.typography.headlineSmall, color = ElectricCyan)
                Text(
                    "Total Family Members: $totalMembers",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary
                )
                if (user != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Account: ${user.name} (ID: ${user.userId})", style = MaterialTheme.typography.labelLarge)
                            Text("Verified IP: ${user.ipAddress}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            Text("Total Watch Time: ${formatDuration(user.totalWatchSeconds)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))
                Text(
                    "• Swipe Left/Right on fullscreen player for Brightness & Volume\n" +
                        "• Player-native Adaptive Auto Quality adjusts smoothly to your network speed\n" +
                        "• Real-time watch tracking & InfinityFree cloud sync",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("welcome_close_btn")
                ) {
                    Text("Start Watching")
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InfinityFreeChallengeBridgeDialog(
    url: String,
    cookieJar: InMemoryCookieJar,
    onResolved: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = ElectricCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("InfinityFree Security Bridge", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Text(
                    "Resolving InfinityFree browser verification cookie automatically...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                                    val rawCookies = CookieManager.getInstance().getCookie(loadedUrl ?: url).orEmpty()
                                    if (rawCookies.contains("__test=")) {
                                        val host = Uri.parse(loadedUrl ?: url).host.orEmpty()
                                        rawCookies.split(";").forEach { part ->
                                            val kv = part.trim().split("=", limit = 2)
                                            if (kv.size == 2 && host.isNotBlank()) {
                                                cookieJar.setRawCookie(host, kv[0], kv[1])
                                            }
                                        }
                                        onResolved()
                                    }
                                }
                            }
                            loadUrl(url)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }
        }
    }
}
