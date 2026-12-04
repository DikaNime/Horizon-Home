package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BackdropStyle
import com.example.ui.theme.ConsoleDeepNavy
import com.example.ui.theme.ConsoleMidnight
import com.example.ui.theme.ConsoleObsidian
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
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
    val animatedGlowState = animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(durationMillis = 420),
        label = "backdropGlow"
    )

    // Unified 0..1 linear phase for both wave lines and particles (integer cycle counts -> zero loop snap)
    val effectPhaseState = if (particlesEnabled) {
        val effectTransition = rememberInfiniteTransition(label = "backdropPs5Effects")
        effectTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 36000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "backdropEffectPhase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val particles = remember {
        listOf(
            Ps5MicroParticle(0.08f, 0.14f, 1.15f, 1.0f, 0.012f, 0.34f, 0.2f),
            Ps5MicroParticle(0.19f, 0.62f, 1.50f, 1.0f, 0.016f, 0.42f, 1.1f),
            Ps5MicroParticle(0.28f, 0.33f, 0.95f, 2.0f, 0.010f, 0.32f, 2.4f),
            Ps5MicroParticle(0.36f, 0.81f, 1.35f, 1.0f, 0.014f, 0.38f, 0.7f),
            Ps5MicroParticle(0.45f, 0.22f, 1.60f, 1.0f, 0.018f, 0.46f, 3.1f),
            Ps5MicroParticle(0.53f, 0.48f, 1.10f, 2.0f, 0.011f, 0.36f, 1.8f),
            Ps5MicroParticle(0.61f, 0.74f, 1.30f, 1.0f, 0.015f, 0.40f, 4.0f),
            Ps5MicroParticle(0.68f, 0.18f, 0.95f, 2.0f, 0.013f, 0.30f, 2.9f),
            Ps5MicroParticle(0.75f, 0.56f, 1.55f, 1.0f, 0.017f, 0.44f, 0.5f),
            Ps5MicroParticle(0.83f, 0.39f, 1.20f, 1.0f, 0.012f, 0.36f, 3.7f),
            Ps5MicroParticle(0.91f, 0.69f, 1.40f, 2.0f, 0.015f, 0.40f, 1.4f),
            Ps5MicroParticle(0.14f, 0.88f, 1.25f, 1.0f, 0.013f, 0.34f, 4.8f),
            Ps5MicroParticle(0.49f, 0.91f, 1.05f, 2.0f, 0.011f, 0.32f, 5.2f),
            Ps5MicroParticle(0.86f, 0.12f, 1.35f, 1.0f, 0.014f, 0.38f, 2.1f)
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
        } else if (effectiveStyle == BackdropStyle.CUSTOM_PHOTO) {
            val customBitmap by produceState<ImageBitmap?>(
                initialValue = null,
                key1 = customWallpaperUri
            ) {
                value = withContext(Dispatchers.IO) {
                    loadLocalWallpaperBitmap(context, customWallpaperUri)
                }
            }
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap!!,
                    contentDescription = stringResource(R.string.cd_backdrop),
                    contentScale = ContentScale.Crop,
                    alpha = 0.78f,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_console_backdrop_clean_1796315226896),
                    contentDescription = stringResource(R.string.cd_backdrop),
                    contentScale = ContentScale.Crop,
                    colorFilter = monochromeFilter,
                    alpha = 0.56f,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            val resId = when (effectiveStyle) {
                BackdropStyle.MEDIA_AURORA -> R.drawable.img_media_backdrop_clean_1796315228856
                else -> R.drawable.img_console_backdrop_clean_1796315226896
            }
            Image(
                painter = painterResource(id = resId),
                contentDescription = stringResource(R.string.cd_backdrop),
                contentScale = ContentScale.Crop,
                colorFilter = monochromeFilter,
                alpha = 0.56f,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Translucent monochrome glass wash, silky luminous PS5 wave lines, micro-particles & protective vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(
                            ConsoleObsidian.copy(alpha = 0.42f),
                            ConsoleObsidian.copy(alpha = 0.14f),
                            ConsoleObsidian.copy(alpha = 0.54f),
                            ConsoleObsidian.copy(alpha = 0.88f)
                        )
                    )
                    val lineStrokePrimary = 1.6.dp.toPx()
                    val lineStrokeSecondary = 1.1.dp.toPx()
                    val lineGlowPrimary = 5.4.dp.toPx()
                    val lineGlowSecondary = 3.8.dp.toPx()
                    val primaryPath = Path()
                    val secondaryPath = Path()

                    onDrawBehind {
                        val animatedGlow = animatedGlowState.value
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
                        drawRect(brush = accentWash)

                        if (particlesEnabled) {
                            val phase = effectPhaseState.value
                            val w = size.width
                            val h = size.height
                            val lightTint = if (dynamicAccentGlow) {
                                Color(
                                    red = animatedGlow.red * 0.42f + 0.58f,
                                    green = animatedGlow.green * 0.42f + 0.58f,
                                    blue = animatedGlow.blue * 0.42f + 0.58f,
                                    alpha = 1f
                                )
                            } else {
                                Color.White
                            }

                            // Exact integer multiples of 2*PI guarantee C-infinity seamless loop with zero jump
                            val wavePhase1 = phase * 2.0 * PI * 2.0
                            val wavePhase2 = -phase * 2.0 * PI * 1.0

                            buildSmoothWavePath(
                                path = primaryPath,
                                width = w,
                                baseY = h * 0.46f,
                                slopeY = h * 0.08f,
                                frequency = 3.2f,
                                phaseRad = wavePhase1,
                                amplitude = h * 0.032f,
                                phaseOffset = 0.0
                            )
                            buildSmoothWavePath(
                                path = secondaryPath,
                                width = w,
                                baseY = h * 0.52f,
                                slopeY = h * 0.06f,
                                frequency = 2.6f,
                                phaseRad = wavePhase2,
                                amplitude = h * 0.024f,
                                phaseOffset = 1.4
                            )

                            val glowBrush1 = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    lightTint.copy(alpha = 0.14f),
                                    lightTint.copy(alpha = 0.24f),
                                    lightTint.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                            val coreBrush1 = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    lightTint.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.58f),
                                    lightTint.copy(alpha = 0.24f),
                                    Color.Transparent
                                )
                            )
                            val glowBrush2 = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    lightTint.copy(alpha = 0.09f),
                                    lightTint.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                            val coreBrush2 = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    lightTint.copy(alpha = 0.18f),
                                    Color.White.copy(alpha = 0.36f),
                                    Color.Transparent
                                )
                            )

                            drawPath(
                                path = primaryPath,
                                brush = glowBrush1,
                                style = Stroke(width = lineGlowPrimary, cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = primaryPath,
                                brush = coreBrush1,
                                style = Stroke(width = lineStrokePrimary, cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = secondaryPath,
                                brush = glowBrush2,
                                style = Stroke(width = lineGlowSecondary, cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = secondaryPath,
                                brush = coreBrush2,
                                style = Stroke(width = lineStrokeSecondary, cap = StrokeCap.Round)
                            )

                            // Lightweight luminous PS5 micro-particles with soft halo + bright pinpoint center
                            for (p in particles) {
                                val rawY = p.baseY - phase * p.speedFactor
                                val normY = ((rawY % 1f) + 1f) % 1f
                                val edgeFade = sin(PI * normY).toFloat().coerceIn(0f, 1f)
                                val twinkle = 0.68f + 0.32f * sin(phase * 2.0 * PI * 2.0 + p.twinkleOffset).toFloat()
                                val alpha = (p.baseAlpha * edgeFade * twinkle).coerceIn(0f, 0.52f)
                                if (alpha > 0.01f) {
                                    val x = w * (p.baseX + sin(phase * 2.0 * PI + p.twinkleOffset).toFloat() * p.swayX)
                                    val y = h * normY
                                    val radiusPx = p.radiusDp.dp.toPx()
                                    drawCircle(
                                        color = lightTint.copy(alpha = alpha * 0.34f),
                                        radius = radiusPx * 3.2f,
                                        center = Offset(x, y)
                                    )
                                    drawCircle(
                                        color = lightTint.copy(alpha = alpha * 0.72f),
                                        radius = radiusPx * 1.65f,
                                        center = Offset(x, y)
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = (alpha * 1.55f).coerceAtMost(0.85f)),
                                        radius = radiusPx * 0.92f,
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

private fun buildSmoothWavePath(
    path: Path,
    width: Float,
    baseY: Float,
    slopeY: Float,
    frequency: Float,
    phaseRad: Double,
    amplitude: Float,
    phaseOffset: Double
) {
    path.reset()
    val steps = 60
    var prevX = 0f
    var prevY = 0f
    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val x = width * t
        val y = baseY - slopeY * t +
            sin(t * frequency + phaseRad + phaseOffset).toFloat() * amplitude +
            sin(t * frequency * 0.55f - phaseRad + phaseOffset * 0.7).toFloat() * (amplitude * 0.28f)
        if (i == 0) {
            path.moveTo(x, y)
        } else {
            val midX = (prevX + x) * 0.5f
            val midY = (prevY + y) * 0.5f
            path.quadraticTo(prevX, prevY, midX, midY)
            if (i == steps) {
                path.lineTo(x, y)
            }
        }
        prevX = x
        prevY = y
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

private fun loadLocalWallpaperBitmap(
    context: android.content.Context,
    rawLocation: String?
): ImageBitmap? {
    if (rawLocation.isNullOrBlank()) return null
    return runCatching {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val path = if (rawLocation.startsWith("file://")) Uri.parse(rawLocation).path else rawLocation
        val bitmap = if (!path.isNullOrBlank() && File(path).exists()) {
            BitmapFactory.decodeFile(path, opts)
        } else {
            context.contentResolver.openInputStream(Uri.parse(rawLocation))?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }
        bitmap?.asImageBitmap()
    }.getOrNull()
}
