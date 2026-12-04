package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.BackdropStyle
import com.example.ui.theme.ConsoleDeepNavy
import com.example.ui.theme.ConsoleMidnight
import com.example.ui.theme.ConsoleObsidian
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ConsoleBackdrop(
    backdropStyle: BackdropStyle,
    customWallpaperUri: String?,
    focusedAccentArgb: Long?,
    dynamicAccentGlow: Boolean,
    particlesEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val targetGlow = remember(focusedAccentArgb, dynamicAccentGlow) {
        if (dynamicAccentGlow && focusedAccentArgb != null) {
            Color(focusedAccentArgb.toInt())
        } else {
            Color.White
        }
    }
    val animatedGlow by animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(durationMillis = 400),
        label = "backdropGlow"
    )

    // Smooth PS5 idle wave-line phase animation (replaces broad wash glow)
    val idleTransition = rememberInfiniteTransition(label = "backdropIdleLines")
    val wavePhase by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "backdropWavePhase"
    )

    val particlePhase: Float
    if (particlesEnabled) {
        val particleTransition = rememberInfiniteTransition(label = "backdropPs5Particles")
        val phase by particleTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "backdropParticlePhase"
        )
        particlePhase = phase
    } else {
        particlePhase = 0f
    }

    val particles = remember {
        listOf(
            Ps5MicroParticle(0.08f, 0.14f, 1.1f, 1.0f, 0.012f, 0.24f, 0.2f),
            Ps5MicroParticle(0.19f, 0.62f, 1.5f, 1.0f, 0.016f, 0.30f, 1.1f),
            Ps5MicroParticle(0.28f, 0.33f, 0.95f, 2.0f, 0.010f, 0.22f, 2.4f),
            Ps5MicroParticle(0.36f, 0.81f, 1.35f, 1.0f, 0.014f, 0.26f, 0.7f),
            Ps5MicroParticle(0.45f, 0.22f, 1.6f, 1.0f, 0.018f, 0.32f, 3.1f),
            Ps5MicroParticle(0.53f, 0.48f, 1.05f, 2.0f, 0.011f, 0.24f, 1.8f),
            Ps5MicroParticle(0.61f, 0.74f, 1.25f, 1.0f, 0.015f, 0.28f, 4.0f),
            Ps5MicroParticle(0.68f, 0.18f, 0.9f, 2.0f, 0.013f, 0.20f, 2.9f),
            Ps5MicroParticle(0.75f, 0.56f, 1.55f, 1.0f, 0.017f, 0.30f, 0.5f),
            Ps5MicroParticle(0.83f, 0.39f, 1.15f, 1.0f, 0.012f, 0.25f, 3.7f),
            Ps5MicroParticle(0.91f, 0.69f, 1.4f, 2.0f, 0.015f, 0.27f, 1.4f),
            Ps5MicroParticle(0.14f, 0.88f, 1.2f, 1.0f, 0.013f, 0.23f, 4.8f),
            Ps5MicroParticle(0.49f, 0.91f, 1.0f, 2.0f, 0.011f, 0.22f, 5.2f),
            Ps5MicroParticle(0.86f, 0.12f, 1.3f, 1.0f, 0.014f, 0.26f, 2.1f)
        )
    }

    Box(modifier = modifier.fillMaxSize().background(ConsoleObsidian)) {
        val effectiveStyle = if (backdropStyle == BackdropStyle.CUSTOM_PHOTO && !customWallpaperUri.isNullOrBlank()) {
            BackdropStyle.CUSTOM_PHOTO
        } else {
            backdropStyle
        }

        if (effectiveStyle == BackdropStyle.PURE_OBSIDIAN) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(ConsoleDeepNavy, ConsoleMidnight, ConsoleObsidian)
                        )
                    )
            )
        } else {
            val request = remember(effectiveStyle, customWallpaperUri) {
                val data: Any = when (effectiveStyle) {
                    BackdropStyle.HORIZON_BLUE -> R.drawable.img_console_backdrop_clean_1796315226896
                    BackdropStyle.MEDIA_AURORA -> R.drawable.img_media_backdrop_clean_1796315228856
                    BackdropStyle.CUSTOM_PHOTO -> Uri.parse(customWallpaperUri)
                    BackdropStyle.PURE_OBSIDIAN -> R.drawable.img_console_backdrop_clean_1796315226896
                }
                ImageRequest.Builder(context)
                    .data(data)
                    .size(1280)
                    .bitmapConfig(Bitmap.Config.RGB_565)
                    .error(R.drawable.img_console_backdrop_clean_1796315226896)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = stringResource(R.string.cd_backdrop),
                contentScale = ContentScale.Crop,
                colorFilter = if (effectiveStyle != BackdropStyle.CUSTOM_PHOTO) monochromeFilter else null,
                alpha = if (effectiveStyle == BackdropStyle.CUSTOM_PHOTO) 0.78f else 0.56f,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Translucent monochrome glass wash, silky PS5 horizon light lines & protective vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val washColor = if (dynamicAccentGlow) animatedGlow else Color.White
                    val washAlpha = when {
                        effectiveStyle == BackdropStyle.CUSTOM_PHOTO -> 0.07f
                        dynamicAccentGlow -> 0.13f
                        else -> 0.08f
                    }
                    val accentWash = Brush.linearGradient(
                        colors = listOf(
                            washColor.copy(alpha = washAlpha),
                            Color.White.copy(alpha = 0.02f),
                            Color.Transparent
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(
                            ConsoleObsidian.copy(alpha = 0.42f),
                            ConsoleObsidian.copy(alpha = 0.14f),
                            ConsoleObsidian.copy(alpha = 0.54f),
                            ConsoleObsidian.copy(alpha = 0.88f)
                        )
                    )
                    val lineStrokePrimary = 1.4.dp.toPx()
                    val lineStrokeSecondary = 1.0.dp.toPx()
                    val primaryPath = Path()
                    val secondaryPath = Path()

                    onDrawBehind {
                        drawRect(brush = accentWash)

                        // Silky PS5-style flowing horizon light lines
                        primaryPath.reset()
                        secondaryPath.reset()
                        val w = size.width
                        val h = size.height
                        val steps = 28
                        val baseY1 = h * 0.46f
                        val baseY2 = h * 0.52f

                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = w * t
                            val y1 = baseY1 - h * 0.08f * t +
                                sin((t * 3.2f + wavePhase).toDouble()).toFloat() * (h * 0.032f)
                            val y2 = baseY2 - h * 0.06f * t +
                                sin((t * 2.6f - wavePhase * 0.85f + 1.4f).toDouble()).toFloat() * (h * 0.024f)
                            if (i == 0) {
                                primaryPath.moveTo(x, y1)
                                secondaryPath.moveTo(x, y2)
                            } else {
                                primaryPath.lineTo(x, y1)
                                secondaryPath.lineTo(x, y2)
                            }
                        }

                        val lineHighlight1 = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        )
                        val lineHighlight2 = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                        drawPath(
                            path = primaryPath,
                            brush = lineHighlight1,
                            style = Stroke(width = lineStrokePrimary, cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = secondaryPath,
                            brush = lineHighlight2,
                            style = Stroke(width = lineStrokeSecondary, cap = StrokeCap.Round)
                        )

                        if (particlesEnabled) {
                            val particleTint = if (dynamicAccentGlow) {
                                Color(
                                    red = animatedGlow.red * 0.45f + 0.55f,
                                    green = animatedGlow.green * 0.45f + 0.55f,
                                    blue = animatedGlow.blue * 0.45f + 0.55f,
                                    alpha = 1f
                                )
                            } else {
                                Color.White
                            }
                            for (p in particles) {
                                val rawY = p.baseY - particlePhase * p.speedFactor
                                val normY = ((rawY % 1f) + 1f) % 1f
                                val edgeFade = sin(PI * normY).toFloat().coerceIn(0f, 1f)
                                val twinkle = 0.65f + 0.35f * sin((particlePhase * 2.0 * PI * 2.0 + p.twinkleOffset).toDouble()).toFloat()
                                val alpha = (p.baseAlpha * edgeFade * twinkle).coerceIn(0f, 0.45f)
                                if (alpha > 0.01f) {
                                    val x = w * (p.baseX + sin((particlePhase * 2.0 * PI + p.twinkleOffset).toDouble()).toFloat() * p.swayX)
                                    val y = h * normY
                                    val radiusPx = p.radiusDp.dp.toPx()
                                    drawCircle(
                                        color = particleTint.copy(alpha = alpha * 0.32f),
                                        radius = radiusPx * 2.2f,
                                        center = Offset(x, y)
                                    )
                                    drawCircle(
                                        color = particleTint.copy(alpha = alpha),
                                        radius = radiusPx,
                                        center = Offset(x, y)
                                    )
                                }
                            }
                        }

                        drawRect(brush = vignetteBrush)
                    }
                }
        )
    }
}

private data class Ps5MicroParticle(
    val baseX: Float,
    val baseY: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val swayX: Float,
    val baseAlpha: Float,
    val twinkleOffset: Float
)
