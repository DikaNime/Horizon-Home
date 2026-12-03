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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BackdropStyle
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleMidnight
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSoftGold
import com.example.ui.theme.ConsoleVioletGlow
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
    val depth: Int, // 0 = far, 1 = mid, 2 = near bokeh
    val isGold: Boolean,
    val baseAlpha: Float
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
    val animatedGlowState = animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(durationMillis = 550),
        label = "backdropGlow"
    )

    // Single shared infinite driver (0 .. 2*PI) read strictly inside draw/graphicsLayer phases
    val infiniteTransition = rememberInfiniteTransition(label = "consoleMotionDriver")
    val wavePhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val driftPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "driftPhase"
    )

    Box(modifier = modifier.fillMaxSize().background(ConsoleObsidian)) {
        val effectiveStyle = if (backdropStyle == BackdropStyle.CUSTOM_PHOTO && !customWallpaperUri.isNullOrBlank()) {
            BackdropStyle.CUSTOM_PHOTO
        } else {
            backdropStyle
        }

        // Layer 1: Subtle GPU-accelerated breathing parallax on base wallpaper
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = driftPhaseState.value
                    val breath = 1.08f + sin(p) * 0.025f
                    scaleX = breath
                    scaleY = breath
                    translationX = cos(p) * size.width * 0.018f
                    translationY = sin(p * 0.7f) * size.height * 0.015f
                }
        ) {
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
                            alpha = 0.62f,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    BackdropStyle.MEDIA_AURORA -> {
                        Image(
                            painter = painterResource(id = R.drawable.img_media_backdrop),
                            contentDescription = stringResource(R.string.cd_backdrop),
                            contentScale = ContentScale.Crop,
                            alpha = 0.62f,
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
        }

        // Layer 2: Flowing PS5-style luminous silk waves & orbiting glow orbs (zero-recomposition draw phase)
        ConsoleFlowingWavesLayer(
            style = effectiveStyle,
            glowColorState = animatedGlowState,
            wavePhaseState = wavePhaseState,
            driftPhaseState = driftPhaseState
        )

        // Layer 3: Multi-depth rising bokeh & golden console stardust particles
        if (particlesEnabled) {
            FloatingConsoleParticles(
                wavePhaseState = wavePhaseState,
                driftPhaseState = driftPhaseState
            )
        }
    }
}

@Composable
private fun ConsoleFlowingWavesLayer(
    style: BackdropStyle,
    glowColorState: State<Color>,
    wavePhaseState: State<Float>,
    driftPhaseState: State<Float>
) {
    // Pre-allocate Path objects once to prevent GC churn at 60/120fps
    val wavePaths = remember { List(3) { Path() } }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val wavePhase = wavePhaseState.value
        val driftPhase = driftPhaseState.value
        val glow = glowColorState.value

        val secondaryAccent = when (style) {
            BackdropStyle.MEDIA_AURORA -> ConsoleVioletGlow
            BackdropStyle.PURE_OBSIDIAN -> ConsoleElectricBlue
            else -> ConsoleIceCyan
        }

        // Drifting radial glow orbs (PS5 ambient light wash)
        val orb1X = w * (0.28f + 0.14f * cos(driftPhase))
        val orb1Y = h * (0.32f + 0.10f * sin(driftPhase * 0.8f))
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    glow.copy(alpha = 0.34f),
                    glow.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(orb1X, orb1Y),
                radius = size.maxDimension * 0.72f
            )
        )

        val orb2X = w * (0.76f + 0.12f * sin(driftPhase + 1.4f))
        val orb2Y = h * (0.62f + 0.12f * cos(driftPhase * 0.9f))
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryAccent.copy(alpha = 0.22f),
                    ConsoleSoftGold.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(orb2X, orb2Y),
                radius = size.maxDimension * 0.60f
            )
        )

        // Draw 3 sweeping PS5-style translucent ribbon waves (skipped only on Pure Obsidian if desired, kept subtle there)
        val baseIntensity = if (style == BackdropStyle.PURE_OBSIDIAN) 0.45f else 1f
        val waveConfigs = arrayOf(
            // (verticalCenterFrac, amplitudeFrac, freqMultiplier, phaseShift, speedMultiplier, color, fillAlpha, crestAlpha)
            WaveConfig(0.56f, 0.085f, 1.35f, 0.0f, 1.0f, glow, 0.22f * baseIntensity, 0.34f * baseIntensity),
            WaveConfig(0.64f, 0.068f, 1.75f, 1.9f, -1.0f, secondaryAccent, 0.17f * baseIntensity, 0.28f * baseIntensity),
            WaveConfig(0.49f, 0.052f, 1.15f, 3.6f, 1.0f, ConsoleSoftGold, 0.08f * baseIntensity, 0.20f * baseIntensity)
        )

        val steps = 28
        val stepX = w / steps

        for (i in waveConfigs.indices) {
            val cfg = waveConfigs[i]
            val path = wavePaths[i]
            path.reset()

            val phase = wavePhase * cfg.speedMultiplier + cfg.phaseShift
            val baseY = h * cfg.verticalCenterFrac
            val amp = h * cfg.amplitudeFrac

            val startY = baseY +
                sin(phase) * amp +
                cos(phase * 0.5f) * (amp * 0.35f)
            path.moveTo(0f, startY)

            for (s in 1..steps) {
                val x = s * stepX
                val nx = (s.toFloat() / steps) * (2f * PI.toFloat()) * cfg.freqMultiplier
                val y = baseY +
                    sin(nx + phase) * amp +
                    cos(nx * 0.6f - phase * 0.7f) * (amp * 0.40f)
                path.lineTo(x, y)
            }

            // Luminous wave crest line
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        cfg.color.copy(alpha = cfg.crestAlpha),
                        Color.White.copy(alpha = cfg.crestAlpha * 0.65f),
                        cfg.color.copy(alpha = cfg.crestAlpha),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Close path down to bottom to fill soft translucent silk ribbon body
            path.lineTo(w, h)
            path.lineTo(0f, h)
            path.close()

            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        cfg.color.copy(alpha = cfg.fillAlpha),
                        cfg.color.copy(alpha = cfg.fillAlpha * 0.28f),
                        Color.Transparent
                    ),
                    startY = baseY - amp,
                    endY = h
                )
            )
        }

        // Deep atmospheric vignette to preserve crisp card & text legibility
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    ConsoleObsidian.copy(alpha = 0.50f),
                    ConsoleObsidian.copy(alpha = 0.16f),
                    ConsoleObsidian.copy(alpha = 0.68f),
                    ConsoleObsidian.copy(alpha = 0.92f)
                )
            )
        )
    }
}

private data class WaveConfig(
    val verticalCenterFrac: Float,
    val amplitudeFrac: Float,
    val freqMultiplier: Float,
    val phaseShift: Float,
    val speedMultiplier: Float,
    val color: Color,
    val fillAlpha: Float,
    val crestAlpha: Float
)

@Composable
private fun FloatingConsoleParticles(
    wavePhaseState: State<Float>,
    driftPhaseState: State<Float>
) {
    val particles = remember {
        val rng = Random(2026)
        List(38) { index ->
            val depth = when {
                index % 7 == 0 -> 2 // near soft bokeh orb
                index % 3 == 0 -> 1 // mid motes
                else -> 0           // far crisp stardust
            }
            DustParticle(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusPx = when (depth) {
                    2 -> rng.nextFloat() * 7f + 5f
                    1 -> rng.nextFloat() * 3.2f + 2.2f
                    else -> rng.nextFloat() * 1.8f + 1.0f
                },
                speedFactor = when (depth) {
                    2 -> rng.nextFloat() * 0.4f + 0.5f
                    1 -> rng.nextFloat() * 0.4f + 0.35f
                    else -> rng.nextFloat() * 0.25f + 0.2f
                },
                phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
                depth = depth,
                isGold = index % 4 != 0,
                baseAlpha = when (depth) {
                    2 -> rng.nextFloat() * 0.20f + 0.10f
                    1 -> rng.nextFloat() * 0.35f + 0.18f
                    else -> rng.nextFloat() * 0.30f + 0.12f
                }
            )
        }
    }

    // Reading animation State inside Canvas avoids Compose recomposition every frame
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val waveP = wavePhaseState.value
        val driftP = driftPhaseState.value

        for (i in particles.indices) {
            val p = particles[i]
            val sway = sin(waveP * p.speedFactor + p.phaseOffset) * w * 0.035f
            // Gentle continuous upward console ember drift wrapping smoothly
            val upwardProgress = ((driftP / (2f * PI.toFloat())) * p.speedFactor + p.yFraction) % 1f
            val cy = (1f - upwardProgress) * h
            val cx = ((p.xFraction * w) + sway).coerceIn(0f, w)

            val twinkle = 0.72f + 0.28f * cos(waveP * 1.5f + p.phaseOffset)
            val alpha = (p.baseAlpha * twinkle).coerceIn(0f, 1f)
            val color = if (p.isGold) ConsoleSoftGold else ConsoleIceCyan

            if (p.depth == 2) {
                // Soft outer bokeh halo for near particles
                drawCircle(
                    color = color.copy(alpha = alpha * 0.35f),
                    radius = p.radiusPx * 2.1f,
                    center = Offset(cx, cy)
                )
            }
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = p.radiusPx,
                center = Offset(cx, cy)
            )
        }
    }
}
