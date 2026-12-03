package com.example.ui.overlays

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppCategory
import com.example.model.InstalledApp
import com.example.ui.components.AppIconImage
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ModernZoomEase = CubicBezierEasing(0.18f, 0.92f, 0.28f, 1.0f)

@Composable
fun ConsoleLaunchOverlay(
    app: InstalledApp,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val accentColor = remember(app.accentColorArgb) { Color(app.accentColorArgb.toInt()) }
    val overlayAlpha = remember(app.packageName) { Animatable(0f) }
    val cardScale = remember(app.packageName) { Animatable(0.56f) }
    val sheenProgress = remember(app.packageName) { Animatable(-0.5f) }

    LaunchedEffect(app.packageName) {
        launch {
            overlayAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 140, easing = ModernZoomEase)
            )
        }
        launch {
            cardScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 250, easing = ModernZoomEase)
            )
            // Subtle modern zoom forward right as the target activity opens
            delay(50L)
            cardScale.animateTo(
                targetValue = 1.14f,
                animationSpec = tween(durationMillis = 220, easing = ModernZoomEase)
            )
        }
        launch {
            sheenProgress.animateTo(
                targetValue = 1.7f,
                animationSpec = tween(durationMillis = 360, easing = ModernZoomEase)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(ConsoleObsidian.copy(alpha = 0.96f))
            .drawWithCache {
                val diagonalGlow = Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.34f),
                        accentColor.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                onDrawBehind {
                    drawRect(brush = diagonalGlow)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    val s = cardScale.value
                    scaleX = s
                    scaleY = s
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.dp, Color.White, RoundedCornerShape(24.dp))
                    .padding(4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.48f),
                                ConsoleSurfaceElevated.copy(alpha = 0.95f)
                            )
                        )
                    )
                    .drawWithContent {
                        drawContent()
                        val p = sheenProgress.value
                        if (p in -0.5f..1.65f) {
                            val beamWidth = size.width * 0.55f
                            val startX = p * size.width - beamWidth
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.45f),
                                        ConsoleIceCyan.copy(alpha = 0.22f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX, 0f),
                                    end = Offset(startX + beamWidth, size.height)
                                )
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AppIconImage(
                    packageName = app.packageName,
                    contentDescription = app.label,
                    getCachedIcon = getCachedIcon,
                    loadIcon = loadIcon,
                    iconSize = 74.dp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = app.label,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = ConsoleTextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (app.category == AppCategory.GAME) {
                    stringResource(R.string.launching_game_label)
                } else {
                    stringResource(R.string.launching_app_label)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ConsoleTextSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            LinearProgressIndicator(
                color = ConsoleIceCyan,
                trackColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .width(140.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}
