package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppearanceConfig
import com.example.domain.CentrepieceStyle
import com.example.domain.GaugeStyle
import com.example.domain.HudMode
import com.example.ui.theme.UltronAmber
import com.example.ui.theme.UltronCrimson
import com.example.ui.theme.UltronEmerald
import com.example.ui.theme.UltronFrost
import com.example.ui.theme.UltronSteel
import com.example.ui.theme.UltronSurface
import com.example.ui.theme.UltronViolet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun UltronHudHeader(
    hudMode: HudMode,
    godModeEnabled: Boolean,
    appearance: AppearanceConfig,
    isSpeaking: Boolean,
    isThinking: Boolean,
    isListening: Boolean,
    vocalAmplitude: Float,
    onCycleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customMain = Color(appearance.primaryAccentHex)
    val customSecond = Color(appearance.secondaryAccentHex)
    val targetAccent = when {
        godModeEnabled && hudMode == HudMode.CODE -> UltronCrimson
        hudMode == HudMode.SENTRY -> UltronCrimson
        hudMode == HudMode.MATRIX -> UltronAmber
        hudMode == HudMode.PURGE -> UltronEmerald
        hudMode == HudMode.SONIC -> UltronViolet
        hudMode == HudMode.COGNITION -> customMain
        else -> customSecond
    }
    val accent by animateColorAsState(targetValue = targetAccent, label = "hud_accent")

    val transition = rememberInfiniteTransition(label = "hud_60fps")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 3600 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_angle"
    )
    val innerAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 2400 else 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_pulse"
    )

    // Natural human-like breathing cycle (~3.6s inhale/exhale)
    val breathPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 2600 else 3600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "human_breath"
    )

    // Organic micro head/shoulder sway (~5.8s)
    val swayPhase by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "human_sway"
    )

    // Periodic natural blink cycle (every 4.1s, smooth ~240ms blink near the end of each cycle)
    val blinkClockMs by transition.animateFloat(
        initialValue = 0f,
        targetValue = 4100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "human_blink_clock"
    )

    val speechEnergy by animateFloatAsState(
        targetValue = if (isSpeaking) vocalAmplitude.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = 380f),
        label = "speech_energy"
    )
    val listenFocus by animateFloatAsState(
        targetValue = if (isListening) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "listen_focus"
    )

    val cornerRadius = if (appearance.useHudCards) appearance.cornerRadiusDp.dp else 20.dp
    val glowFactor = appearance.glowIntensity.coerceIn(0.15f, 1f)

    val ampBoost = when {
        isSpeaking -> vocalAmplitude
        isListening -> 0.45f + pulse * 0.40f
        isThinking -> 0.30f + pulse * 0.35f
        else -> 0.12f + pulse * 0.12f
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        UltronSurface.copy(alpha = 0.97f),
                        accent.copy(alpha = 0.11f * glowFactor),
                        UltronSurface.copy(alpha = 0.96f)
                    )
                )
            )
            .border(1.dp, accent.copy(alpha = 0.35f + 0.25f * glowFactor), RoundedCornerShape(cornerRadius))
            .clickable(onClick = onCycleMode)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("ultron_hud_header"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (appearance.centrepieceStyle == CentrepieceStyle.ORB) {
            OrbCentrepiece(
                accent = accent,
                outerAngle = outerAngle,
                innerAngle = innerAngle,
                pulse = pulse,
                ampBoost = ampBoost,
                glowFactor = glowFactor,
                gaugeStyle = appearance.gaugeStyle,
                modifier = Modifier.size(96.dp)
            )
        } else {
            LivingCharacterAvatar(
                accent = accent,
                outerAngle = outerAngle,
                innerAngle = innerAngle,
                pulse = pulse,
                breathPhase = breathPhase,
                swayPhase = swayPhase,
                blinkClockMs = blinkClockMs,
                speechEnergy = speechEnergy,
                listenFocus = listenFocus,
                isThinking = isThinking,
                isSpeaking = isSpeaking,
                ampBoost = ampBoost,
                glowFactor = glowFactor,
                gaugeStyle = appearance.gaugeStyle,
                cornerRadius = (cornerRadius - 4.dp).coerceAtLeast(8.dp),
                modifier = Modifier
                    .width(114.dp)
                    .height(126.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ULTRON // ${hudMode.code}",
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                if (godModeEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(UltronCrimson.copy(alpha = 0.22f))
                            .border(1.dp, UltronCrimson, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "GOD MODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = UltronFrost
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = when {
                    isListening -> "Listening attentively, Boss..."
                    isThinking -> "Analyzing neural trajectory..."
                    isSpeaking -> "Speaking to you, Boss..."
                    else -> hudMode.subtitle
                },
                style = MaterialTheme.typography.bodyMedium,
                color = UltronFrost
            )
            Spacer(modifier = Modifier.height(7.dp))

            // Compact reactive human voice/presence equalizer strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VoiceEqualizerStrip(
                    accent = accent,
                    ampBoost = ampBoost,
                    pulse = pulse,
                    isActive = isSpeaking || isListening || isThinking
                )
                Text(
                    text = if (isSpeaking || isListening || isThinking) "LIVE" else "Tap to cycle HUD",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSpeaking || isListening) accent else UltronSteel
                )
            }
        }
    }
}

@Composable
private fun LivingCharacterAvatar(
    accent: Color,
    outerAngle: Float,
    innerAngle: Float,
    pulse: Float,
    breathPhase: Float,
    swayPhase: Float,
    blinkClockMs: Float,
    speechEnergy: Float,
    listenFocus: Float,
    isThinking: Boolean,
    isSpeaking: Boolean,
    ampBoost: Float,
    glowFactor: Float,
    gaugeStyle: GaugeStyle,
    cornerRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    // Blink envelope: stays 0f almost all the time, smoothly hits 1f around 3700..3940ms
    val blinkAmount = when {
        blinkClockMs in 3700f..3810f -> (blinkClockMs - 3700f) / 110f
        blinkClockMs in 3810f..3940f -> 1f - ((blinkClockMs - 3810f) / 130f)
        else -> 0f
    }.coerceIn(0f, 1f)

    // Expressive human nod & forward lean when speaking or listening
    val talkNod = if (isSpeaking) sin((pulse * PI * 2.0)).toFloat() * speechEnergy * 1.6f else 0f
    val thinkTilt = if (isThinking) -1.6f else 0f
    val dynamicScale = 1.0f + (breathPhase * 0.018f) + (speechEnergy * 0.028f) + (listenFocus * 0.036f)
    val dynamicTilt = (swayPhase * 1.25f) + talkNod + thinkTilt

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        UltronViolet.copy(alpha = 0.24f * glowFactor),
                        accent.copy(alpha = 0.14f * glowFactor),
                        Color(0xFF070910)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.30f + ampBoost * 0.35f),
                shape = RoundedCornerShape(cornerRadius)
            )
            .testTag("ultron_human_character"),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Smooth animated purple portal & reactive lightning stage behind the character
        AnimatedGifLayer(
            resId = if (isSpeaking || isThinking || listenFocus > 0.1f) {
                R.raw.ultron_portal_lightning
            } else {
                R.raw.ultron_portal_ambient
            },
            targetAlpha = 0.78f,
            modifier = Modifier.fillMaxSize()
        )

        // Backlit holographic halo & gauges BEHIND the character silhouette
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val headCenter = Offset(size.width * 0.53f, size.height * 0.38f)
            val rOuter = minDim * 0.44f
            val rMid = minDim * 0.34f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        UltronViolet.copy(alpha = (0.34f + ampBoost * 0.28f) * glowFactor),
                        accent.copy(alpha = (0.20f + speechEnergy * 0.25f) * glowFactor),
                        Color.Transparent
                    ),
                    center = headCenter,
                    radius = minDim * 0.56f
                ),
                radius = minDim * 0.56f,
                center = headCenter
            )

            rotate(degrees = outerAngle, pivot = headCenter) {
                val arcRect = Size(rOuter * 2f, rOuter * 2f)
                val topLeft = Offset(headCenter.x - rOuter, headCenter.y - rOuter)
                for (seg in 0 until 4) {
                    drawArc(
                        color = accent.copy(alpha = 0.36f + ampBoost * 0.24f),
                        startAngle = seg * 90f + 12f,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            if (gaugeStyle == GaugeStyle.RINGS) {
                rotate(degrees = innerAngle, pivot = headCenter) {
                    val arcRect = Size(rMid * 2f, rMid * 2f)
                    val topLeft = Offset(headCenter.x - rMid, headCenter.y - rMid)
                    drawArc(
                        color = UltronViolet.copy(alpha = 0.35f),
                        startAngle = 20f,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent.copy(alpha = 0.35f),
                        startAngle = 200f,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            } else {
                val bars = 20
                for (i in 0 until bars) {
                    val theta = (i.toFloat() / bars) * (2.0 * PI) + (outerAngle * PI / 180.0) * 0.3
                    val harmonic = abs(sin(theta * 3.0 + pulse * PI)).toFloat()
                    val barLen = (minDim * 0.025f) + (minDim * 0.07f) * ampBoost * harmonic
                    val startR = rOuter + minDim * 0.01f
                    drawLine(
                        color = accent.copy(alpha = 0.42f + 0.35f * ampBoost),
                        start = Offset(
                            headCenter.x + (startR * cos(theta)).toFloat(),
                            headCenter.y + (startR * sin(theta)).toFloat()
                        ),
                        end = Offset(
                            headCenter.x + ((startR + barLen) * cos(theta)).toFloat(),
                            headCenter.y + ((startR + barLen) * sin(theta)).toFloat()
                        ),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Aspect-locked character + synchronized organic eye blink & micro-expressions
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 2.dp)
                .aspectRatio(1199f / 1312f, matchHeightConstraintsFirst = true)
                .graphicsLayer {
                    cameraDistance = 12f * density
                    scaleX = dynamicScale
                    scaleY = dynamicScale + (breathPhase * 0.008f)
                    rotationY = swayPhase * 7.5f
                    rotationX = ((breathPhase - 0.5f) * 4.5f) + (speechEnergy * 4.0f)
                    rotationZ = dynamicTilt
                    translationX = swayPhase * 1.4.dp.toPx()
                    translationY = (-breathPhase * 2.2.dp.toPx()) + (speechEnergy * 1.2.dp.toPx())
                    transformOrigin = TransformOrigin(0.5f, 0.92f)
                }
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ultron_character),
                contentDescription = "Ultron Character Avatar",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            // Synchronized human eye blink + living ocular & amulet energy overlays
            Canvas(modifier = Modifier.fillMaxSize()) {
                val leftEye = Offset(size.width * 0.495f, size.height * 0.362f)
                val rightEye = Offset(size.width * 0.585f, size.height * 0.365f)
                val eyeRadiusX = size.width * 0.042f
                val eyeRadiusY = size.height * 0.022f

                // Subtle living crimson eye shimmer when eyes are open
                val openFactor = 1f - blinkAmount
                if (openFactor > 0.1f) {
                    val eyeGlowAlpha = (0.14f + ampBoost * 0.24f) * openFactor * glowFactor
                    listOf(leftEye, rightEye).forEach { eyePos ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF4D5A).copy(alpha = eyeGlowAlpha),
                                    Color.Transparent
                                ),
                                center = eyePos,
                                radius = eyeRadiusX * 1.6f
                            ),
                            radius = eyeRadiusX * 1.6f,
                            center = eyePos
                        )
                    }
                }

                // Organic eyelid blink sweep
                if (blinkAmount > 0.04f) {
                    val lidColor = Color(0xFF140D1F).copy(alpha = 0.94f * blinkAmount)
                    val lidHeight = eyeRadiusY * 2.4f * blinkAmount
                    listOf(leftEye, rightEye).forEach { eyePos ->
                        drawOval(
                            color = lidColor,
                            topLeft = Offset(eyePos.x - eyeRadiusX, eyePos.y - lidHeight * 0.52f),
                            size = Size(eyeRadiusX * 2f, lidHeight)
                        )
                    }
                }

                // Chest crystal resonance synced with speech / thinking
                val amuletCenter = Offset(size.width * 0.606f, size.height * 0.654f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            UltronViolet.copy(alpha = (0.22f + speechEnergy * 0.38f + pulse * 0.12f) * glowFactor),
                            Color.Transparent
                        ),
                        center = amuletCenter,
                        radius = size.width * 0.11f
                    ),
                    radius = size.width * 0.11f,
                    center = amuletCenter
                )

                // Outstretched hand subtle aura when listening or speaking
                if (listenFocus > 0.05f || speechEnergy > 0.15f) {
                    val handCenter = Offset(size.width * 0.25f, size.height * 0.78f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = (listenFocus * 0.28f + speechEnergy * 0.20f) * glowFactor),
                                Color.Transparent
                            ),
                            center = handCenter,
                            radius = size.width * 0.18f
                        ),
                        radius = size.width * 0.18f,
                        center = handCenter
                    )
                }
            }
        }

        // Soft bottom waist vignette fade so character sits naturally inside card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            UltronSurface.copy(alpha = 0.92f)
                        )
                    )
                )
        )
    }
}

@Composable
private fun OrbCentrepiece(
    accent: Color,
    outerAngle: Float,
    innerAngle: Float,
    pulse: Float,
    ampBoost: Float,
    glowFactor: Float,
    gaugeStyle: GaugeStyle,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val rOuter = minDim * 0.45f
            val rMid = minDim * 0.34f
            val rCore = minDim * 0.21f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = (0.28f + ampBoost * 0.30f) * glowFactor),
                        Color.Transparent
                    ),
                    center = center,
                    radius = minDim * 0.50f
                ),
                radius = minDim * 0.50f,
                center = center
            )

            rotate(degrees = outerAngle, pivot = center) {
                val arcRect = Size(rOuter * 2f, rOuter * 2f)
                val topLeft = Offset(center.x - rOuter, center.y - rOuter)
                for (seg in 0 until 4) {
                    drawArc(
                        color = accent.copy(alpha = 0.85f),
                        startAngle = seg * 90f + 10f,
                        sweepAngle = 56f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            if (gaugeStyle == GaugeStyle.RINGS) {
                rotate(degrees = innerAngle, pivot = center) {
                    val arcRect = Size(rMid * 2f, rMid * 2f)
                    val topLeft = Offset(center.x - rMid, center.y - rMid)
                    drawArc(
                        color = accent.copy(alpha = 0.50f),
                        startAngle = 0f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent.copy(alpha = 0.50f),
                        startAngle = 180f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            } else {
                val bars = 24
                for (i in 0 until bars) {
                    val theta = (i.toFloat() / bars) * (2.0 * PI) + (outerAngle * PI / 180.0) * 0.35
                    val harmonic = abs(sin(theta * 3.0 + pulse * PI)).toFloat()
                    val barLen = (minDim * 0.03f) + (minDim * 0.085f) * ampBoost * harmonic
                    val startR = rOuter + minDim * 0.015f
                    drawLine(
                        color = accent.copy(alpha = 0.6f + 0.4f * ampBoost),
                        start = Offset(
                            center.x + (startR * cos(theta)).toFloat(),
                            center.y + (startR * sin(theta)).toFloat()
                        ),
                        end = Offset(
                            center.x + ((startR + barLen) * cos(theta)).toFloat(),
                            center.y + ((startR + barLen) * sin(theta)).toFloat()
                        ),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            val orbRadius = rCore * (0.85f + ampBoost * 0.35f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(UltronFrost, accent, accent.copy(alpha = 0.25f)),
                    center = center,
                    radius = orbRadius
                ),
                radius = orbRadius,
                center = center
            )
        }
    }
}

@Composable
private fun VoiceEqualizerStrip(
    accent: Color,
    ampBoost: Float,
    pulse: Float,
    isActive: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        modifier = Modifier.height(14.dp)
    ) {
        val weights = listOf(0.45f, 0.80f, 1.0f, 0.70f, 0.90f, 0.55f)
        weights.forEachIndexed { idx, w ->
            val wave = if (isActive) {
                (0.28f + 0.72f * ampBoost * abs(sin(pulse * PI * 2.0 + idx * 0.85)).toFloat()).coerceIn(0.22f, 1f)
            } else {
                0.24f + 0.14f * abs(sin(pulse * PI + idx * 0.7)).toFloat()
            }
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((14.dp * (wave * w)).coerceAtLeast(3.dp))
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isActive) accent else UltronSteel.copy(alpha = 0.55f))
            )
        }
    }
}
