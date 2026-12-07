package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UltronSettings
import com.example.domain.InstalledAppEntry
import com.example.domain.PhoneActionLog
import com.example.domain.PhoneActionType
import com.example.ui.theme.UltronAmber
import com.example.ui.theme.UltronBorder
import com.example.ui.theme.UltronCrimson
import com.example.ui.theme.UltronEmerald
import com.example.ui.theme.UltronFrost
import com.example.ui.theme.UltronSteel
import com.example.ui.theme.UltronSurface
import com.example.ui.theme.UltronSurfaceElevated
import com.example.ui.theme.UltronVoid

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneControlScreen(
    settings: UltronSettings,
    isAccessibilityConnected: Boolean,
    installedApps: List<InstalledAppEntry>,
    actionLogs: List<PhoneActionLog>,
    onToggleFullControl: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRefreshApps: () -> Unit,
    onQuickAction: (PhoneActionType, String, Int) -> Unit,
    onClearLogs: () -> Unit,
    onBack: () -> Unit
) {
    val accent = Color(settings.appearance.primaryAccentHex)
    var showA11yDisclosure by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = UltronFrost)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FULL PHONE CONTROL",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (settings.fullPhoneControlEnabled) UltronEmerald else accent
                )
                Text(
                    text = "AI autonomous device navigation, apps & hardware control",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronSteel
                )
            }
        }

        // Master Mode Switch Card
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(
                width = 1.5.dp,
                color = if (settings.fullPhoneControlEnabled) UltronEmerald else UltronBorder
            ),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = if (settings.fullPhoneControlEnabled) UltronEmerald else UltronSteel,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Full Phone Control Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = UltronFrost,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (settings.fullPhoneControlEnabled) {
                                    "ACTIVE — Ultron executes your voice & text device commands"
                                } else {
                                    "OFF — Ultron operates in chat-only advisory mode"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settings.fullPhoneControlEnabled) UltronEmerald else UltronSteel
                            )
                        }
                    }
                    Switch(
                        checked = settings.fullPhoneControlEnabled,
                        onCheckedChange = onToggleFullControl,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = UltronFrost,
                            checkedTrackColor = UltronEmerald
                        ),
                        modifier = Modifier.testTag("full_phone_control_switch")
                    )
                }
            }
        }

        // Accessibility Service Bridge Card
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, if (isAccessibilityConnected) UltronEmerald.copy(alpha = 0.6f) else UltronAmber.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isAccessibilityConnected) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = if (isAccessibilityConnected) UltronEmerald else UltronAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isAccessibilityConnected) {
                            "ANDROID ACCESSIBILITY BRIDGE: ARMED"
                        } else {
                            "TOUCH & SCREEN BRIDGE: SETUP NEEDED"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isAccessibilityConnected) UltronEmerald else UltronAmber
                    )
                }
                Text(
                    text = if (isAccessibilityConnected) {
                        "Cross-app touch, scroll, typing, Back, Home, Recents, and live screen awareness are active."
                    } else {
                        "Apps, Settings, Volume, Torch & Alarms work immediately. Enable Ultron Accessibility Service so the AI can tap, scroll, type, and navigate across any app screen."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = UltronSteel
                )
                Button(
                    onClick = { showA11yDisclosure = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAccessibilityConnected) UltronSurfaceElevated else UltronAmber
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("enable_accessibility_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessibilityNew,
                        contentDescription = null,
                        tint = if (isAccessibilityConnected) accent else UltronVoid,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isAccessibilityConnected) "Manage Accessibility Service" else "Enable Ultron Accessibility",
                        color = if (isAccessibilityConnected) accent else UltronVoid,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Quick Touch & Hardware Control Pad
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, UltronBorder),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("QUICK DEVICE COMMANDS", style = MaterialTheme.typography.labelLarge, color = accent)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionChip(Icons.AutoMirrored.Filled.ArrowBack, "Back") {
                        onQuickAction(PhoneActionType.GLOBAL_BACK, "", -1)
                    }
                    QuickActionChip(Icons.Default.Home, "Home") {
                        onQuickAction(PhoneActionType.GLOBAL_HOME, "", -1)
                    }
                    QuickActionChip(Icons.Default.ViewCarousel, "Recents") {
                        onQuickAction(PhoneActionType.GLOBAL_RECENTS, "", -1)
                    }
                    QuickActionChip(Icons.Default.Notifications, "Notifs") {
                        onQuickAction(PhoneActionType.GLOBAL_NOTIFICATIONS, "", -1)
                    }
                    QuickActionChip(Icons.Default.Tune, "Quick Set") {
                        onQuickAction(PhoneActionType.GLOBAL_QUICK_SETTINGS, "", -1)
                    }
                    QuickActionChip(Icons.Default.ArrowDownward, "Scroll Down") {
                        onQuickAction(PhoneActionType.SCROLL_DOWN, "", -1)
                    }
                    QuickActionChip(Icons.Default.ArrowUpward, "Scroll Up") {
                        onQuickAction(PhoneActionType.SCROLL_UP, "", -1)
                    }
                    QuickActionChip(Icons.Default.Screenshot, "Screenshot") {
                        onQuickAction(PhoneActionType.TAKE_SCREENSHOT, "", -1)
                    }
                    QuickActionChip(Icons.Default.FlashlightOn, "Torch") {
                        onQuickAction(PhoneActionType.TORCH_TOGGLE, "", -1)
                    }
                    QuickActionChip(Icons.AutoMirrored.Filled.VolumeUp, "Vol +") {
                        onQuickAction(PhoneActionType.VOLUME_UP, "", -1)
                    }
                    QuickActionChip(Icons.AutoMirrored.Filled.VolumeDown, "Vol -") {
                        onQuickAction(PhoneActionType.VOLUME_DOWN, "", -1)
                    }
                    QuickActionChip(Icons.AutoMirrored.Filled.VolumeOff, "Mute") {
                        onQuickAction(PhoneActionType.VOLUME_MUTE, "", -1)
                    }
                    QuickActionChip(Icons.Default.PlayArrow, "Play/Pause") {
                        onQuickAction(PhoneActionType.MEDIA_PLAY_PAUSE, "", -1)
                    }
                    QuickActionChip(Icons.Default.SkipNext, "Next Track") {
                        onQuickAction(PhoneActionType.MEDIA_NEXT, "", -1)
                    }
                    QuickActionChip(Icons.Default.Wifi, "Wi-Fi Panel") {
                        onQuickAction(PhoneActionType.OPEN_SETTINGS, "wifi", -1)
                    }
                    QuickActionChip(Icons.Default.Bluetooth, "Bluetooth") {
                        onQuickAction(PhoneActionType.OPEN_SETTINGS, "bluetooth", -1)
                    }
                }
            }
        }

        // Installed Apps Bridge
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, UltronBorder),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Apps, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "INDEXED PHONE APPS (${installedApps.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                    }
                    TextButton(onClick = onRefreshApps) {
                        Text("Refresh", color = accent)
                    }
                }
                if (installedApps.isEmpty()) {
                    Text(
                        text = "Tap Refresh to scan launchable apps on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UltronSteel
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        installedApps.take(20).forEach { app ->
                            AssistChip(
                                onClick = { onQuickAction(PhoneActionType.LAUNCH_APP, app.appName, -1) },
                                label = { Text(app.appName, color = UltronFrost) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = UltronSurfaceElevated)
                            )
                        }
                    }
                }
            }
        }

        // Hinglish & English Voice Command Examples
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, UltronBorder),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("COMMANDS YOU CAN SPEAK OR TYPE", style = MaterialTheme.typography.labelLarge, color = accent)
                Text("• \"WhatsApp kholo\" / \"YouTube pe lofi songs search karo\"", style = MaterialTheme.typography.bodyMedium, color = UltronFrost)
                Text("• \"Flashlight on karo aur volume 80 percent karo\"", style = MaterialTheme.typography.bodyMedium, color = UltronFrost)
                Text("• \"WiFi settings kholo\" / \"Morning 7 baje alarm lagao\"", style = MaterialTheme.typography.bodyMedium, color = UltronFrost)
                Text("• \"Niche scroll karo\" / \"Back jao\" / \"Home screen pe aao\"", style = MaterialTheme.typography.bodyMedium, color = UltronFrost)
            }
        }

        // Execution Audit Log
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, UltronBorder),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("EXECUTION LOG (${actionLogs.size})", style = MaterialTheme.typography.labelLarge, color = accent)
                    if (actionLogs.isNotEmpty()) {
                        IconButton(onClick = onClearLogs, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear logs", tint = UltronSteel, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (actionLogs.isEmpty()) {
                    Text(
                        text = "No device actions executed yet, Boss.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UltronSteel
                    )
                } else {
                    actionLogs.take(15).forEach { log ->
                        Text(
                            text = "${if (log.success) "[OK]" else "[!]"} ${log.actionName}: ${log.detail}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (log.success) UltronFrost else UltronCrimson
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showA11yDisclosure) {
        AlertDialog(
            onDismissRequest = { showA11yDisclosure = false },
            containerColor = UltronSurfaceElevated,
            icon = { Icon(Icons.Default.Security, contentDescription = null, tint = accent) },
            title = { Text("Ultron Accessibility Permission", color = UltronFrost) },
            text = {
                Text(
                    text = "To operate other apps on your command, Ultron AI needs Android Accessibility access. " +
                        "When you turn Full Phone Control ON, Ultron uses this only to read visible button labels, tap, type, scroll, and run Back/Home/Recents navigation.\n\n" +
                        "Tap Continue, open Installed Apps -> Ultron AI Phone Control, and toggle it ON.",
                    color = UltronSteel
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showA11yDisclosure = false
                        onOpenAccessibilitySettings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Text("Continue to Settings", color = UltronVoid, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showA11yDisclosure = false },
                    border = BorderStroke(1.dp, UltronBorder)
                ) {
                    Text("Cancel", color = UltronFrost)
                }
            }
        )
    }
}

@Composable
private fun QuickActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        leadingIcon = { Icon(icon, contentDescription = null, tint = UltronFrost, modifier = Modifier.size(16.dp)) },
        label = { Text(label, color = UltronFrost) },
        colors = AssistChipDefaults.assistChipColors(containerColor = UltronSurfaceElevated)
    )
}
