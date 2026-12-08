package com.example.ui.components

import android.graphics.Canvas
import android.graphics.Movie
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.widget.ImageView
import androidx.annotation.RawRes
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import android.graphics.ImageDecoder

/**
 * Hardware-accelerated animated GIF renderer that decodes off the main thread
 * and smoothly fades in without UI frame drops.
 */
@Composable
fun AnimatedGifLayer(
    @RawRes resId: Int,
    modifier: Modifier = Modifier,
    targetAlpha: Float = 1f,
    scaleType: ImageView.ScaleType = ImageView.ScaleType.CENTER_CROP,
    contentDescription: String? = null
) {
    val context = LocalContext.current

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        var decodedDrawable by remember { mutableStateOf<Drawable?>(null) }

        LaunchedEffect(resId) {
            val previous = decodedDrawable
            val drawable = withContext(Dispatchers.IO) {
                runCatching {
                    val source = ImageDecoder.createSource(context.resources, resId)
                    ImageDecoder.decodeDrawable(source)
                }.getOrNull()
            }
            if (drawable != null) {
                if (drawable is AnimatedImageDrawable) {
                    drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    drawable.start()
                }
                decodedDrawable = drawable
                if (previous !== drawable && previous is AnimatedImageDrawable) {
                    previous.stop()
                }
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                val current = decodedDrawable
                if (current is AnimatedImageDrawable) {
                    current.stop()
                }
            }
        }

        val smoothAlpha by animateFloatAsState(
            targetValue = if (decodedDrawable != null) targetAlpha.coerceIn(0f, 1f) else 0f,
            animationSpec = tween(durationMillis = 480, easing = EaseOutCubic),
            label = "gif_fade_in"
        )

        Box(modifier = modifier.graphicsLayer { alpha = smoothAlpha }) {
            val activeDrawable = decodedDrawable
            if (activeDrawable != null) {
                AndroidView(
                    factory = { ctx ->
                        ImageView(ctx).apply {
                            this.scaleType = scaleType
                            this.contentDescription = contentDescription
                            adjustViewBounds = false
                            setImageDrawable(activeDrawable)
                        }
                    },
                    update = { view ->
                        view.scaleType = scaleType
                        if (view.drawable !== activeDrawable) {
                            view.setImageDrawable(activeDrawable)
                        }
                        if (activeDrawable is AnimatedImageDrawable && !activeDrawable.isRunning) {
                            activeDrawable.start()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    } else {
        @Suppress("DEPRECATION")
        var movie by remember(resId) { mutableStateOf<Movie?>(null) }
        var frameTick by remember { mutableLongStateOf(0L) }

        LaunchedEffect(resId) {
            movie = withContext(Dispatchers.IO) {
                runCatching {
                    context.resources.openRawResource(resId).use { stream ->
                        Movie.decodeStream(stream)
                    }
                }.getOrNull()
            }
        }

        LaunchedEffect(movie) {
            if (movie != null) {
                while (isActive) {
                    frameTick = SystemClock.uptimeMillis()
                    delay(33L)
                }
            }
        }

        val smoothAlpha by animateFloatAsState(
            targetValue = if (movie != null) targetAlpha.coerceIn(0f, 1f) else 0f,
            animationSpec = tween(durationMillis = 480, easing = EaseOutCubic),
            label = "legacy_gif_fade"
        )

        ComposeCanvas(
            modifier = modifier.graphicsLayer { alpha = smoothAlpha }
        ) {
            val m = movie ?: return@ComposeCanvas
            val duration = m.duration().takeIf { it > 0 } ?: 1000
            val relTime = ((frameTick % duration)).toInt()
            m.setTime(relTime)
            val mw = m.width().coerceAtLeast(1).toFloat()
            val mh = m.height().coerceAtLeast(1).toFloat()
            val scale = maxOf(size.width / mw, size.height / mh)
            val dx = (size.width - mw * scale) / 2f
            val dy = (size.height - mh * scale) / 2f
            drawIntoCanvas { canvas ->
                val native: Canvas = canvas.nativeCanvas
                native.save()
                native.translate(dx, dy)
                native.scale(scale, scale)
                m.draw(native, 0f, 0f)
                native.restore()
            }
        }
    }
}
