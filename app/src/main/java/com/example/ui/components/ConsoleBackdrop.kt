package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.BackdropStyle
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleMidnight
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleVioletGlow

@Composable
fun ConsoleBackdrop(
    backdropStyle: BackdropStyle,
    customWallpaperUri: String?,
    focusedAccentArgb: Long?,
    dynamicAccentGlow: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val targetGlow = remember(focusedAccentArgb, dynamicAccentGlow) {
        if (dynamicAccentGlow && focusedAccentArgb != null) {
            Color(focusedAccentArgb.toInt())
        } else {
            ConsoleElectricBlue
        }
    }
    val animatedGlow by animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(durationMillis = 280),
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
            animationSpec = tween(durationMillis = 240),
            label = "backdropImageCrossfade"
        ) { style ->
            when (style) {
                BackdropStyle.HORIZON_BLUE -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_console_backdrop),
                        contentDescription = stringResource(R.string.cd_backdrop),
                        contentScale = ContentScale.Crop,
                        alpha = 0.64f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                BackdropStyle.MEDIA_AURORA -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_media_backdrop),
                        contentDescription = stringResource(R.string.cd_backdrop),
                        contentScale = ContentScale.Crop,
                        alpha = 0.64f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                BackdropStyle.CUSTOM_PHOTO -> {
                    val request = remember(customWallpaperUri) {
                        ImageRequest.Builder(context)
                            .data(Uri.parse(customWallpaperUri))
                            .size(1280)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = stringResource(R.string.cd_backdrop),
                        contentScale = ContentScale.Crop,
                        alpha = 0.66f,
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

        // Cached static radial accent wash & vignette (zero per-draw allocations)
        val secondaryTint = when (effectiveStyle) {
            BackdropStyle.MEDIA_AURORA -> ConsoleVioletGlow
            BackdropStyle.PURE_OBSIDIAN -> ConsoleElectricBlue
            else -> ConsoleIceCyan
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            animatedGlow.copy(alpha = 0.28f),
                            secondaryTint.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.26f, size.height * 0.28f),
                        radius = size.maxDimension * 0.68f
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(
                            ConsoleObsidian.copy(alpha = 0.45f),
                            ConsoleObsidian.copy(alpha = 0.14f),
                            ConsoleObsidian.copy(alpha = 0.66f),
                            ConsoleObsidian.copy(alpha = 0.92f)
                        )
                    )
                    onDrawBehind {
                        drawRect(brush = glowBrush)
                        drawRect(brush = vignetteBrush)
                    }
                }
        )
    }
}
