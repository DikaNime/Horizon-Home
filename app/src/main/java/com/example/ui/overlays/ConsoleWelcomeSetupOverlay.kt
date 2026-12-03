package com.example.ui.overlays

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledApp
import com.example.ui.components.AppIconImage
import com.example.ui.components.rememberConsoleFocusInteraction
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ConsoleWelcomeSetupOverlay(
    sampleApps: List<InstalledApp>,
    isCompactHeight: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onStartPressed: () -> Unit
) {
    val startFocusRequester = remember { FocusRequester() }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(22f) }
    val buttonAlpha = remember { Animatable(0f) }

    val showcaseApps = remember(sampleApps) { sampleApps.take(6) }

    LaunchedEffect(Unit) {
        launch {
            titleAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            titleOffsetY.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
        }
        delay(220L)
        buttonAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        runCatching { startFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.ButtonA || event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter)
                ) {
                    onStartPressed()
                    true
                } else {
                    false
                }
            }
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = titleOffsetY.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Minimalist PS5-inspired emblem badge
            Box(
                modifier = Modifier
                    .size(if (isCompactHeight) 52.dp else 64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                ConsoleElectricBlue.copy(alpha = 0.55f),
                                ConsoleSurfaceElevated.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = ConsoleIceCyan,
                    modifier = Modifier.size(if (isCompactHeight) 28.dp else 34.dp)
                )
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 14.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = if (isCompactHeight) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = ConsoleTextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.setup_welcome_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = ConsoleTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp)
            )

            if (showcaseApps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(if (isCompactHeight) 16.dp else 24.dp))

                // Staggered PS5 icon reveal cascade
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    showcaseApps.forEachIndexed { index, app ->
                        val itemAlpha = remember(app.packageName) { Animatable(0f) }
                        val itemScale = remember(app.packageName) { Animatable(0.62f) }
                        val itemSlideX = remember(app.packageName) { Animatable(24f) }

                        LaunchedEffect(app.packageName) {
                            delay(90L + index * 65L)
                            launch { itemAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
                            launch { itemScale.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
                            launch { itemSlideX.animateTo(0f, tween(260, easing = FastOutSlowInEasing)) }
                        }

                        val isLead = index == 0
                        val cardSize = if (isLead) {
                            if (isCompactHeight) 58.dp else 68.dp
                        } else {
                            if (isCompactHeight) 42.dp else 48.dp
                        }
                        val accent = remember(app.accentColorArgb) { Color(app.accentColorArgb.toInt()) }

                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    alpha = itemAlpha.value
                                    val s = itemScale.value
                                    scaleX = s
                                    scaleY = s
                                    translationX = itemSlideX.value
                                }
                                .size(cardSize)
                                .clip(RoundedCornerShape(if (isLead) 16.dp else 12.dp))
                                .then(
                                    if (isLead) {
                                        Modifier
                                            .border(2.dp, Color.White, RoundedCornerShape(16.dp))
                                            .padding(3.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .background(
                                    Brush.linearGradient(
                                        colors = if (isLead) {
                                            listOf(accent.copy(alpha = 0.50f), ConsoleSurfaceElevated)
                                        } else {
                                            listOf(Color.White.copy(alpha = 0.10f), ConsoleObsidian.copy(alpha = 0.80f))
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIconImage(
                                packageName = app.packageName,
                                contentDescription = app.label,
                                getCachedIcon = getCachedIcon,
                                loadIcon = loadIcon,
                                iconSize = cardSize * (if (isLead) 0.70f else 0.62f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 18.dp else 28.dp))

            // Prominent PS5 frosted-white "Mulai" pill button
            val (btnFocusSource, btnFocused) = rememberConsoleFocusInteraction()
            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = buttonAlpha.value }
                    .minimumInteractiveComponentSize()
                    .widthIn(min = 180.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (btnFocused) Color.White
                        else Color.White.copy(alpha = 0.92f)
                    )
                    .then(
                        if (btnFocused) Modifier.border(2.dp, ConsoleIceCyan, RoundedCornerShape(50))
                        else Modifier
                    )
                    .focusRequester(startFocusRequester)
                    .clickable(
                        interactionSource = btnFocusSource,
                        indication = LocalIndication.current,
                        onClick = onStartPressed
                    )
                    .padding(horizontal = 28.dp)
                    .testTag("setup_start_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.setup_start_button),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ConsoleObsidian
                )
            }
        }
    }
}
