package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
        animationSpec = tween(durationMillis = 220),
        label = "backdropGlow"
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
                            colors = listOf(ConsoleMidnight, ConsoleObsidian)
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
                alpha = if (effectiveStyle == BackdropStyle.CUSTOM_PHOTO) 0.78f else 0.72f,
                modifier = Modifier.fillMaxSize()
            )
        }

        val secondaryTint = when (effectiveStyle) {
            BackdropStyle.MEDIA_AURORA -> ConsoleVioletGlow
            BackdropStyle.PURE_OBSIDIAN -> ConsoleElectricBlue
            else -> ConsoleIceCyan
        }

        // Smooth linear atmospheric wash & vignette (zero radial circles/bokeh)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val accentWash = Brush.linearGradient(
                        colors = listOf(
                            animatedGlow.copy(alpha = if (effectiveStyle == BackdropStyle.CUSTOM_PHOTO) 0.14f else 0.24f),
                            secondaryTint.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(
                            ConsoleObsidian.copy(alpha = 0.44f),
                            ConsoleObsidian.copy(alpha = 0.10f),
                            ConsoleObsidian.copy(alpha = 0.52f),
                            ConsoleObsidian.copy(alpha = 0.88f)
                        )
                    )
                    onDrawBehind {
                        drawRect(brush = accentWash)
                        drawRect(brush = vignetteBrush)
                    }
                }
        )
    }
}
