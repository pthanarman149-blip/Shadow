package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppearanceConfig
import com.example.domain.CentrepieceStyle
import com.example.domain.GaugeStyle
import com.example.domain.HudStylePreset
import com.example.ui.theme.UltronBorder
import com.example.ui.theme.UltronFrost
import com.example.ui.theme.UltronSteel
import com.example.ui.theme.UltronSurface
import com.example.ui.theme.UltronSurfaceElevated
import com.example.ui.theme.UltronVoid

private val COLOR_SWATCHES: List<Pair<Long, Long>> = listOf(
    0xFF00E5FFL to 0xFF7CEEFFL, // Cyan
    0xFF3B82F6L to 0xFF93C5FDL, // Electric Blue
    0xFFFFB020L to 0xFFFCD34DL, // Amber
    0xFFFACC15L to 0xFFFEF08AL, // Gold
    0xFFFF2A3BL to 0xFFFF7A85L, // Crimson
    0xFF00E676L to 0xFF69F0AEL, // Emerald
    0xFFB388FFL to 0xFFD8B4FEL, // Violet
    0xFFE879F9L to 0xFFF5D0FEL, // Magenta
    0xFFF472B6L to 0xFFFBCFE8L, // Rose
    0xFFFB923CL to 0xFFFDBA74L, // Orange
    0xFFE2E8F0L to 0xFFF8FAFFL  // Frost
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(
    config: AppearanceConfig,
    onUpdateConfig: (AppearanceConfig) -> Unit,
    onResetDefaults: () -> Unit,
    onDone: () -> Unit
) {
    val primaryColor = Color(config.primaryAccentHex)
    val secondaryColor = Color(config.secondaryAccentHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDone) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = UltronFrost)
                }
                Text(
                    text = "Customize",
                    style = MaterialTheme.typography.headlineSmall,
                    color = UltronFrost,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = "Changes apply live. You can also tell ULTRON — \"make the screen amber\", or \"switch to Cyber HUD\".",
            style = MaterialTheme.typography.bodyMedium,
            color = UltronSteel
        )

        // Theme Preset
        Text("Theme", style = MaterialTheme.typography.titleMedium, color = UltronFrost)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SegmentedTogglePill(
                label = "Modern",
                selected = config.themePreset == HudStylePreset.MODERN,
                accent = primaryColor,
                onClick = {
                    onUpdateConfig(
                        config.copy(
                            themePreset = HudStylePreset.MODERN,
                            useHudFont = false,
                            useHudCards = false,
                            cornerRadiusDp = 18
                        )
                    )
                },
                modifier = Modifier.testTag("theme_modern")
            )
            SegmentedTogglePill(
                label = "Cyber HUD",
                selected = config.themePreset == HudStylePreset.TACTICAL_HUD,
                accent = primaryColor,
                onClick = {
                    onUpdateConfig(
                        config.copy(
                            themePreset = HudStylePreset.TACTICAL_HUD,
                            useHudFont = true,
                            useHudCards = true,
                            cornerRadiusDp = 6
                        )
                    )
                },
                modifier = Modifier.testTag("theme_cyber_hud")
            )
        }

        // Colours Swatches
        Text("Colours", style = MaterialTheme.typography.titleMedium, color = UltronFrost)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            COLOR_SWATCHES.forEachIndexed { idx, (mainHex, secondHex) ->
                val swatchColor = Color(mainHex)
                val isSelected = config.primaryAccentHex == mainHex
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) UltronFrost else UltronBorder,
                            shape = CircleShape
                        )
                        .clickable {
                            onUpdateConfig(
                                config.copy(
                                    primaryAccentHex = mainHex,
                                    secondaryAccentHex = secondHex
                                )
                            )
                        }
                        .testTag("color_swatch_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected color",
                            tint = UltronVoid,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(primaryColor))
                Text("Main", style = MaterialTheme.typography.bodyMedium, color = UltronSteel)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(secondaryColor))
                Text("Second", style = MaterialTheme.typography.bodyMedium, color = UltronSteel)
            }
        }

        // Look Controls
        Text("Look", style = MaterialTheme.typography.titleMedium, color = UltronFrost)

        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(config.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LookOptionRow(
                    title = "Font",
                    leftLabel = "Clean",
                    rightLabel = "HUD",
                    isRightSelected = config.useHudFont,
                    accent = primaryColor,
                    onSelectLeft = { onUpdateConfig(config.copy(useHudFont = false)) },
                    onSelectRight = { onUpdateConfig(config.copy(useHudFont = true)) }
                )
                LookOptionRow(
                    title = "Cards",
                    leftLabel = "Clean",
                    rightLabel = "HUD",
                    isRightSelected = config.useHudCards,
                    accent = primaryColor,
                    onSelectLeft = { onUpdateConfig(config.copy(useHudCards = false)) },
                    onSelectRight = { onUpdateConfig(config.copy(useHudCards = true)) }
                )
                LookOptionRow(
                    title = "Centrepiece",
                    leftLabel = "Orb",
                    rightLabel = "Avatar",
                    isRightSelected = config.centrepieceStyle == CentrepieceStyle.REACTOR,
                    accent = primaryColor,
                    onSelectLeft = { onUpdateConfig(config.copy(centrepieceStyle = CentrepieceStyle.ORB)) },
                    onSelectRight = { onUpdateConfig(config.copy(centrepieceStyle = CentrepieceStyle.REACTOR)) }
                )
                LookOptionRow(
                    title = "Gauges",
                    leftLabel = "Bars",
                    rightLabel = "Rings",
                    isRightSelected = config.gaugeStyle == GaugeStyle.RINGS,
                    accent = primaryColor,
                    onSelectLeft = { onUpdateConfig(config.copy(gaugeStyle = GaugeStyle.BARS)) },
                    onSelectRight = { onUpdateConfig(config.copy(gaugeStyle = GaugeStyle.RINGS)) }
                )

                // Corners Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Corners", style = MaterialTheme.typography.bodyMedium, color = UltronSteel)
                    Text("${config.cornerRadiusDp}dp", style = MaterialTheme.typography.labelLarge, color = UltronFrost)
                }
                Slider(
                    value = config.cornerRadiusDp.toFloat(),
                    onValueChange = { onUpdateConfig(config.copy(cornerRadiusDp = it.toInt())) },
                    valueRange = 2f..24f,
                    colors = SliderDefaults.colors(thumbColor = primaryColor, activeTrackColor = primaryColor)
                )

                // Glow Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Glow", style = MaterialTheme.typography.bodyMedium, color = UltronSteel)
                    Text("${(config.glowIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = UltronFrost)
                }
                Slider(
                    value = config.glowIntensity,
                    onValueChange = { onUpdateConfig(config.copy(glowIntensity = it)) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = primaryColor, activeTrackColor = primaryColor)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onResetDefaults,
                border = BorderStroke(1.dp, UltronBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("appearance_reset_button")
            ) {
                Text("Reset to defaults", color = UltronFrost)
            }
            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(0.75f)
                    .height(48.dp)
                    .testTag("appearance_done_button")
            ) {
                Text("Done", color = UltronVoid, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SegmentedTogglePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else UltronSurfaceElevated)
            .border(
                width = 1.dp,
                color = if (selected) accent else UltronBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) UltronFrost else UltronSteel,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun LookOptionRow(
    title: String,
    leftLabel: String,
    rightLabel: String,
    isRightSelected: Boolean,
    accent: Color,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = UltronSteel)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(UltronSurfaceElevated)
                .border(1.dp, UltronBorder, RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (!isRightSelected) accent.copy(alpha = 0.22f) else Color.Transparent)
                    .border(
                        width = if (!isRightSelected) 1.dp else 0.dp,
                        color = if (!isRightSelected) accent else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onSelectLeft)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = leftLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (!isRightSelected) UltronFrost else UltronSteel
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isRightSelected) accent.copy(alpha = 0.22f) else Color.Transparent)
                    .border(
                        width = if (isRightSelected) 1.dp else 0.dp,
                        color = if (isRightSelected) accent else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onSelectRight)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = rightLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isRightSelected) UltronFrost else UltronSteel
                )
            }
        }
    }
}
