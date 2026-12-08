package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.UltronCyan
import com.example.ui.theme.UltronFrost
import com.example.ui.theme.UltronSteel
import com.example.ui.theme.UltronViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private val SplashObsidian = Color(0xFF010104)
private val SplashDeepViolet = Color(0xFF100422)

@Composable
fun Ultron3dSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entranceScale = remember { Animatable(0.66f) }
    val entranceAlpha = remember { Animatable(0f) }
    val introRotY = remember { Animatable(-34f) }
    val introRotX = remember { Animatable(16f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }
    val coreLoadProgress = remember { Animatable(0.08f) }

    var isDismissing by remember { mutableStateOf(false) }
    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0f) }

    val smoothDragYaw by animateFloatAsState(
        targetValue = dragYaw,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.65f),
        label = "splash_drag_yaw"
    )
    val smoothDragPitch by animateFloatAsState(
        targetValue = dragPitch,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.65f),
        label = "splash_drag_pitch"
    )

    val infinite = rememberInfiniteTransition(label = "ultron_splash_3d")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val autoPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auto_3d_phase"
    )
    val glareSweep by infinite.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "glare_sweep"
    )

    LaunchedEffect(isDismissing) {
        if (isDismissing) {
            launch { exitAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing)) }
            launch { exitScale.animateTo(1.10f, tween(340, easing = FastOutSlowInEasing)) }
            delay(350)
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        launch { entranceAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        launch {
            entranceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 170f)
            )
        }
        launch {
            introRotY.animateTo(11f, tween(650, easing = FastOutSlowInEasing))
            introRotY.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 180f))
        }
        launch {
            introRotX.animateTo(-4f, tween(650, easing = FastOutSlowInEasing))
            introRotX.animateTo(0f, spring(dampingRatio = 0.70f, stiffness = 180f))
        }
        launch {
            coreLoadProgress.animateTo(1f, tween(2200, easing = FastOutSlowInEasing))
        }
        delay(2450)
        isDismissing = true
    }

    val liveRotY = introRotY.value + (sin(autoPhase.toDouble()).toFloat() * 8.5f) + smoothDragYaw
    val liveRotX = introRotX.value + (sin((autoPhase * 0.8f + 0.9f).toDouble()).toFloat() * 5.0f) + smoothDragPitch

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = entranceAlpha.value * exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(
                Brush.radialGradient(
                    colors = listOf(SplashDeepViolet, SplashObsidian, Color.Black)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                isDismissing = true
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        dragYaw = 0f
                        dragPitch = 0f
                    },
                    onDragCancel = {
                        dragYaw = 0f
                        dragPitch = 0f
                    }
                ) { change, dragAmount ->
                    change.consume()
                    dragYaw = (dragYaw + dragAmount.x * 0.25f).coerceIn(-26f, 26f)
                    dragPitch = (dragPitch - dragAmount.y * 0.25f).coerceIn(-20f, 20f)
                }
            }
            .testTag("ultron_3d_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Smooth purple lightning portal backdrop beneath & behind the 3D hologram
        AnimatedGifLayer(
            resId = R.raw.ultron_portal_lightning,
            targetAlpha = 0.86f,
            modifier = Modifier.fillMaxSize()
        )

        // Depth-perspective orbital HUD canvas behind the 3D card
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.44f)
            val baseRadius = size.minDimension * 0.42f

            // Ambient purple-cyan halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        UltronViolet.copy(alpha = 0.34f),
                        UltronCyan.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.45f
                ),
                radius = baseRadius * 1.45f,
                center = center
            )

            //Perspective 3D ellipse floor rings
            for (ringIdx in 1..3) {
                val rW = baseRadius * (0.75f + ringIdx * 0.24f)
                val rH = rW * 0.28f
                val floorCenter = Offset(center.x, center.y + baseRadius * 0.92f)
                drawOval(
                    color = (if (ringIdx % 2 == 0) UltronCyan else UltronViolet).copy(alpha = 0.25f),
                    topLeft = Offset(floorCenter.x - rW, floorCenter.y - rH),
                    size = Size(rW * 2f, rH * 2f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            // Rotating segmented HUD arc rings
            rotate(degrees = orbitAngle, pivot = center) {
                val arcSize = Size(baseRadius * 2f, baseRadius * 2f)
                val topLeft = Offset(center.x - baseRadius, center.y - baseRadius)
                for (seg in 0 until 4) {
                    drawArc(
                        color = UltronViolet.copy(alpha = 0.55f),
                        startAngle = seg * 90f + 12f,
                        sweepAngle = 56f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            rotate(degrees = -orbitAngle * 1.35f, pivot = center) {
                val rInner = baseRadius * 0.86f
                val arcSize = Size(rInner * 2f, rInner * 2f)
                val topLeft = Offset(center.x - rInner, center.y - rInner)
                drawArc(
                    color = UltronCyan.copy(alpha = 0.50f),
                    startAngle = 15f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = UltronCyan.copy(alpha = 0.50f),
                    startAngle = 195f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .statusBarsPadding()
                .padding(24.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val cardWidth = (maxWidth * 0.78f).coerceAtMost(290.dp)

                // Back 3D extruded neon slab for tangible Z-depth illusion
                Box(
                    modifier = Modifier
                        .width(cardWidth)
                        .aspectRatio(1199f / 1312f)
                        .graphicsLayer {
                            cameraDistance = 12f * density
                            scaleX = entranceScale.value * 0.99f
                            scaleY = entranceScale.value * 0.99f
                            rotationY = liveRotY
                            rotationX = liveRotX
                            translationX = (-liveRotY * 1.15f).dp.toPx()
                            translationY = (liveRotX * 1.15f + 10f).dp.toPx()
                        }
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    UltronViolet.copy(alpha = 0.55f),
                                    UltronCyan.copy(alpha = 0.35f),
                                    UltronViolet.copy(alpha = 0.55f)
                                )
                            )
                        )
                )

                // Primary 3D Holographic Logo Card
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = SplashObsidian,
                    border = BorderStroke(
                        width = 1.8.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(UltronViolet, UltronCyan, UltronViolet)
                        )
                    ),
                    shadowElevation = 24.dp,
                    modifier = Modifier
                        .width(cardWidth)
                        .aspectRatio(1199f / 1312f)
                        .graphicsLayer {
                            cameraDistance = 12f * density
                            scaleX = entranceScale.value
                            scaleY = entranceScale.value
                            rotationY = liveRotY
                            rotationX = liveRotX
                        }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.ultron_king_logo),
                            contentDescription = "Ultron AI 3D Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Holographic diagonal glass glare sweep
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val beamX = size.width * glareSweep
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.22f),
                                        UltronViolet.copy(alpha = 0.18f),
                                        Color.Transparent
                                    ),
                                    start = Offset(beamX - size.width * 0.35f, 0f),
                                    end = Offset(beamX + size.width * 0.25f, size.height)
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Floating 3D Parallax Title Plate
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    cameraDistance = 12f * density
                    rotationY = liveRotY * 0.55f
                    rotationX = liveRotX * 0.45f
                    scaleX = entranceScale.value
                    scaleY = entranceScale.value
                }
            ) {
                Text(
                    text = "ULTRON AI",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp,
                    color = UltronFrost
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(UltronViolet)
                    )
                    Text(
                        text = "3D HOLOGRAPHIC CORE INITIALIZING",
                        style = MaterialTheme.typography.labelMedium,
                        color = UltronViolet,
                        letterSpacing = 1.6.sp
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { coreLoadProgress.value },
                    color = UltronViolet,
                    trackColor = UltronViolet.copy(alpha = 0.20f),
                    modifier = Modifier
                        .width(200.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Tap anywhere to enter",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronSteel
                )
            }
        }
    }
}
