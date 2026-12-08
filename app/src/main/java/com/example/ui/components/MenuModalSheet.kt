package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.UltronBorder
import com.example.ui.theme.UltronFrost
import com.example.ui.theme.UltronSteel
import com.example.ui.theme.UltronSurface
import com.example.ui.theme.UltronSurfaceElevated

import com.example.ui.theme.UltronAmber

enum class MenuDestination {
    CHAT,
    MEMORY,
    SKILLS,
    IDEAS,
    ARTIFACTS,
    ACTIVITIES,
    TASKS,
    PC_TV,
    PHONE_CONTROLS,
    APPEARANCE,
    SETTINGS,
    DOCS,
    EDIT_TOP_BAR,
    OFFLINE_MODELS,
    ADMIN_PANEL,
    SIGN_OUT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UltronMenuSheet(
    accentColor: Color,
    isAdmin: Boolean,
    userEmail: String,
    activeAccessCode: String,
    spokenRepliesEnabled: Boolean,
    onToggleSpokenReplies: (Boolean) -> Unit,
    onNavigate: (MenuDestination) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = UltronSurface,
        contentColor = UltronFrost,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Menu",
                    style = MaterialTheme.typography.headlineSmall,
                    color = UltronFrost,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("menu_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close menu", tint = UltronSteel)
                }
            }

            HorizontalDivider(color = UltronBorder.copy(alpha = 0.6f))

            if (userEmail.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (activeAccessCode.isNotBlank()) {
                        Text(
                            text = if (isAdmin) "Role: ADMIN OWNER" else "Unique ID: $activeAccessCode",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAdmin) UltronAmber else UltronSteel
                        )
                    }
                }
                HorizontalDivider(color = UltronBorder.copy(alpha = 0.6f))
            }

            if (isAdmin) {
                MenuRowItem(
                    Icons.Default.AdminPanelSettings,
                    "Admin Panel",
                    "Generate Unique IDs & Control AI"
                ) {
                    onNavigate(MenuDestination.ADMIN_PANEL)
                }
                HorizontalDivider(color = UltronBorder.copy(alpha = 0.4f))
            }

            MenuRowItem(Icons.AutoMirrored.Filled.Chat, "Chat", null) {
                onNavigate(MenuDestination.CHAT)
            }
            MenuRowItem(Icons.Default.Hub, "Memory", null) {
                onNavigate(MenuDestination.MEMORY)
            }
            MenuRowItem(Icons.Default.AutoAwesome, "Skills", "Prometheus tools & macros") {
                onNavigate(MenuDestination.SKILLS)
            }
            MenuRowItem(Icons.AutoMirrored.Filled.HelpOutline, "Ideas", "Things you can ask") {
                onNavigate(MenuDestination.IDEAS)
            }
            MenuRowItem(Icons.Default.Description, "Artifacts", "Pages, documents, code") {
                onNavigate(MenuDestination.ARTIFACTS)
            }
            MenuRowItem(Icons.Default.PanTool, "Activities", "Read, sensors & gestures") {
                onNavigate(MenuDestination.ACTIVITIES)
            }
            MenuRowItem(Icons.Default.MonitorHeart, "Tasks", "Timers & Chronos watchdog") {
                onNavigate(MenuDestination.TASKS)
            }
            MenuRowItem(Icons.Default.Tv, "PC & TV", "Home Assistant & local Llamafile") {
                onNavigate(MenuDestination.PC_TV)
            }
            MenuRowItem(Icons.Default.PowerSettingsNew, "Phone controls", "Torch, clipboard & telemetry") {
                onNavigate(MenuDestination.PHONE_CONTROLS)
            }
            MenuRowItem(Icons.Default.Palette, "Appearance", "HUD theme, colors & glow") {
                onNavigate(MenuDestination.APPEARANCE)
            }
            MenuRowItem(Icons.Default.Settings, "Settings", "Voice, GGUF offline AI & system") {
                onNavigate(MenuDestination.SETTINGS)
            }
            MenuRowItem(Icons.AutoMirrored.Filled.HelpOutline, "Docs", "How to use ULTRON") {
                onNavigate(MenuDestination.DOCS)
            }
            MenuRowItem(Icons.Default.Edit, "Edit top bar", null) {
                onNavigate(MenuDestination.EDIT_TOP_BAR)
            }
            MenuRowItem(Icons.AutoMirrored.Filled.Logout, "Sign Out", "Switch / Log out account") {
                onNavigate(MenuDestination.SIGN_OUT)
            }

            HorizontalDivider(
                color = UltronBorder.copy(alpha = 0.6f),
                modifier = Modifier.padding(vertical = 6.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UltronSurfaceElevated.copy(alpha = 0.45f))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = UltronSteel,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(
                        text = "Spoken replies",
                        style = MaterialTheme.typography.titleMedium,
                        color = UltronFrost
                    )
                }
                Switch(
                    checked = spokenRepliesEnabled,
                    onCheckedChange = onToggleSpokenReplies,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = UltronFrost,
                        checkedTrackColor = accentColor
                    ),
                    modifier = Modifier.testTag("menu_spoken_replies_switch")
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MenuRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp)
            .testTag("menu_item_${title.lowercase().replace(" ", "_")}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = UltronSteel,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = UltronFrost
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = UltronSteel
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = UltronSteel.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}
