package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BackdropStyle
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleMidnight
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSoftGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class DustParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusPx: Float,
    val speedFactor: Float,
    val phaseOffset: Float,
    val isGold: Boolean,
    val alpha: Float
)

@Composable
fun ConsoleBackdrop(
    backdropStyle: BackdropStyle,
    customWallpaperUri: String?,
    focusedAccentArgb: Long?,
    particlesEnabled: Boolean,
    dynamicAccentGlow: Boolean,
    modifier: Modifier = Modifier
) {
    val targetGlow = remember(focusedAccentArgb, dynamicAccentGlow) {
        if (dynamicAccentGlow && focusedAccentArgb != null) {
            Color(focusedAccentArgb.toInt())
        } else {
            ConsoleElectricBlue
        }
    }
    val animatedGlow by animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(durationMillis = 500),
        label = "backdropGlow"
    )

    Box(modifier = modifier.fillMaxSize().background(ConsoleObsidian)) {
        val effectiveStyle = if (backdropStyle == BackdropStyle.CUSTOM_PHOTO && !customWallpaperUri.isNullOrBlank()) {
            BackdropStyle.CUSTOM_PHOTO
        } else {
            backdropStyle
        }

        Crossfade(
            targetState = effectiveStyle,
            animationSpec = tween(durationMillis = 450),
            label = "backdropImageCrossfade"
        ) { style ->
            when (style) {
                BackdropStyle.HORIZON_BLUE -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_console_backdrop),
                        contentDescription = stringResource(R.string.cd_backdrop),
                        contentScale = ContentScale.Crop,
                        alpha = 0.72f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                BackdropStyle.MEDIA_AURORA -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_media_backdrop),
                        contentDescription = stringResource(R.string.cd_backdrop),
                        contentScale = ContentScale.Crop,
                        alpha = 0.72f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                BackdropStyle.CUSTOM_PHOTO -> {
                    AsyncImage(
                        model = Uri.parse(customWallpaperUri),
                        contentDescription = stringResource(R.string.cd_backdrop),
                        contentScale = ContentScale.Crop,
                        alpha = 0.65f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                BackdropStyle.PURE_OBSIDIAN -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(ConsoleMidnight, ConsoleObsidian)
                                )
                            )
                    )
                }
            }
        }

        // Dynamic radial accent wash synced to the selected app card
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedGlow.copy(alpha = 0.30f),
                        animatedGlow.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.28f, size.height * 0.34f),
                    radius = size.maxDimension * 0.75f
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ConsoleObsidian.copy(alpha = 0.55f),
                        ConsoleObsidian.copy(alpha = 0.25f),
                        ConsoleObsidian.copy(alpha = 0.78f),
                        ConsoleObsidian.copy(alpha = 0.94f)
                    )
                )
            )
        }

        if (particlesEnabled) {
            val infiniteTransition = rememberInfiniteTransition(label = "ps5Particles")
            val progressState = infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI.toFloat()),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 18_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "particlePhase"
            )
            FloatingConsoleParticles(progressState = progressState)
        }
    }
}

@Composable
private fun FloatingConsoleParticles(progressState: State<Float>) {
    val particles = remember {
        val rng = Random(2026)
        List(28) { index ->
            DustParticle(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusPx = rng.nextFloat() * 4.2f + 1.8f,
                speedFactor = rng.nextFloat() * 0.6f + 0.4f,
                phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
                isGold = index % 3 != 0,
                alpha = rng.nextFloat() * 0.38f + 0.14f
            )
        }
    }

    // Reading progressState.value strictly inside Canvas avoids 60fps recomposition
    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        for (i in particles.indices) {
            val p = particles[i]
            val angle = progress * p.speedFactor + p.phaseOffset
            val driftX = cos(angle) * size.width * 0.03f
            val driftY = sin(angle * 0.8f) * size.height * 0.04f
            val cx = ((p.xFraction * size.width) + driftX).coerceIn(0f, size.width)
            val cy = ((p.yFraction * size.height) + driftY).coerceIn(0f, size.height)
            val color = if (p.isGold) ConsoleSoftGold else ConsoleIceCyan

            drawCircle(
                color = color.copy(alpha = p.alpha),
                radius = p.radiusPx,
                center = Offset(cx, cy)
            )
        }
    }
}
