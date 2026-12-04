package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.BackdropStyle
import com.example.ui.theme.ConsoleDeepNavy
import com.example.ui.theme.ConsoleMidnight
import com.example.ui.theme.ConsoleObsidian

@Composable
fun ConsoleBackdrop(
    backdropStyle: BackdropStyle,
    customWallpaperUri: String?,
    focusedAccentArgb: Long?,
    dynamicAccentGlow: Boolean,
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
        animationSpec = tween(durationMillis = 360),
        label = "backdropGlow"
    )

    // Subtle PS5 idle ambient light drift across the backdrop (zero radial bokeh circles)
    val idleTransition = rememberInfiniteTransition(label = "backdropIdleLight")
    val lightDrift by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "backdropLightDrift"
    )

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

        // Translucent monochrome glass wash, slow PS5 diagonal idle shimmer & protective vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val washColor = if (dynamicAccentGlow) animatedGlow else Color.White
                    val washAlpha = when {
                        effectiveStyle == BackdropStyle.CUSTOM_PHOTO -> 0.08f
                        dynamicAccentGlow -> 0.14f
                        else -> 0.09f
                    }
                    val accentWash = Brush.linearGradient(
                        colors = listOf(
                            washColor.copy(alpha = washAlpha),
                            Color.White.copy(alpha = 0.03f),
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
                    onDrawBehind {
                        drawRect(brush = accentWash)
                        val beamStartX = size.width * (-0.35f + lightDrift * 1.15f)
                        val idleBeam = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.045f + lightDrift * 0.025f),
                                Color.Transparent
                            ),
                            start = Offset(beamStartX, 0f),
                            end = Offset(beamStartX + size.width * 0.55f, size.height)
                        )
                        drawRect(brush = idleBeam)
                        drawRect(brush = vignetteBrush)
                    }
                }
        )
    }
}
