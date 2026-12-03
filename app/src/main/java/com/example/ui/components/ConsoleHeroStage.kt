package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppCategory
import com.example.model.InstalledApp
import com.example.model.SystemTelemetry
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSoftGold
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun ConsoleHeroStage(
    activeMenuTitle: String,
    focusedApp: InstalledApp?,
    totalAppsCount: Int,
    telemetry: SystemTelemetry,
    isCompactHeight: Boolean,
    heroFocusRequester: FocusRequester,
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenOptions: (InstalledApp) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        val isWide = maxWidth >= 560.dp

        if (focusedApp == null) {
            EmptyHeroCard(
                activeMenuTitle = activeMenuTitle,
                isCompactHeight = isCompactHeight,
                telemetry = telemetry,
                heroFocusRequester = heroFocusRequester,
                onOpenAddToHome = onOpenAddToHome,
                onOpenLibrary = onOpenLibrary,
                onSetDefaultLauncher = onSetDefaultLauncher
            )
        } else {
            AnimatedContent(
                targetState = focusedApp,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 100)) togetherWith fadeOut(tween(durationMillis = 70))
                },
                label = "heroContentTransition"
            ) { app ->
                if (isWide) {
                    // Authentic PS5 landscape layout: Title + Play pill bottom-left, Showcase card bottom-right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        HeroPrimaryPanel(
                            app = app,
                            isCompactHeight = isCompactHeight,
                            showInlineIcon = false,
                            heroFocusRequester = heroFocusRequester,
                            telemetry = telemetry,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunchApp = { onLaunchApp(app) },
                            onOpenOptions = { onOpenOptions(app) },
                            onSetDefaultLauncher = onSetDefaultLauncher,
                            modifier = Modifier.weight(1.15f)
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        HeroShowcaseTile(
                            app = app,
                            activeMenuTitle = activeMenuTitle,
                            totalAppsCount = totalAppsCount,
                            isCompactHeight = isCompactHeight,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunchApp = { onLaunchApp(app) }
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroPrimaryPanel(
                            app = app,
                            isCompactHeight = isCompactHeight,
                            showInlineIcon = true,
                            heroFocusRequester = heroFocusRequester,
                            telemetry = telemetry,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunchApp = { onLaunchApp(app) },
                            onOpenOptions = { onOpenOptions(app) },
                            onSetDefaultLauncher = onSetDefaultLauncher
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPrimaryPanel(
    app: InstalledApp,
    isCompactHeight: Boolean,
    showInlineIcon: Boolean,
    heroFocusRequester: FocusRequester,
    telemetry: SystemTelemetry,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: () -> Unit,
    onOpenOptions: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = remember(app.accentColorArgb) { Color(app.accentColorArgb.toInt()) }
    val badgeSize = if (isCompactHeight) 54.dp else 64.dp
    val categoryName = when (app.category) {
        AppCategory.GAME -> stringResource(R.string.category_game)
        AppCategory.MEDIA -> stringResource(R.string.category_media)
        AppCategory.UTILITY -> stringResource(R.string.category_utility)
    }
    val subtitleText = if (app.isPinned) "$categoryName • Disematkan di beranda" else "$categoryName • Siap dijalankan"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showInlineIcon) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.48f),
                                    ConsoleSurfaceElevated.copy(alpha = 0.92f)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AppIconImage(
                        packageName = app.packageName,
                        contentDescription = app.label,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        iconSize = badgeSize * 0.74f
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBadge(category = app.category)
                    if (app.isPinned) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ConsoleElectricBlue.copy(alpha = 0.28f))
                                .border(
                                    1.dp,
                                    ConsoleIceCyan.copy(alpha = 0.45f),
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = ConsoleIceCyan,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = stringResource(R.string.pinned_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = ConsoleIceCyan
                            )
                        }
                    }
                }

                Text(
                    text = app.label,
                    style = if (isCompactHeight) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                    color = ConsoleTextPrimary,
                    maxLines = if (isCompactHeight) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ConsoleTextSecondary.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // PS5 Play pill + Circle Options button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val (playFocusSource, playFocused) = rememberConsoleFocusInteraction()
            Button(
                onClick = onLaunchApp,
                interactionSource = playFocusSource,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (playFocused) Color.White else Color.White.copy(alpha = 0.24f),
                    contentColor = if (playFocused) ConsoleObsidian else ConsoleTextPrimary
                ),
                contentPadding = PaddingValues(
                    horizontal = if (isCompactHeight) 22.dp else 28.dp,
                    vertical = 8.dp
                ),
                modifier = Modifier
                    .height(if (isCompactHeight) 38.dp else 42.dp)
                    .focusRequester(heroFocusRequester)
                    .then(
                        if (playFocused) Modifier.border(2.dp, ConsoleIceCyan, RoundedCornerShape(50))
                        else Modifier.border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                    )
                    .testTag("hero_launch_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (app.category == AppCategory.GAME) {
                        stringResource(R.string.action_launch_game)
                    } else {
                        stringResource(R.string.action_launch_app)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            val (optFocusSource, optFocused) = rememberConsoleFocusInteraction()
            IconButton(
                onClick = onOpenOptions,
                interactionSource = optFocusSource,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(if (isCompactHeight) 38.dp else 42.dp)
                    .clip(CircleShape)
                    .background(
                        if (optFocused) Color.White.copy(alpha = 0.30f)
                        else Color.White.copy(alpha = 0.16f)
                    )
                    .border(
                        width = if (optFocused) 2.dp else 1.dp,
                        color = if (optFocused) Color.White else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .testTag("hero_options_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_app_options),
                    tint = ConsoleTextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (!telemetry.isDefaultLauncher && !isCompactHeight) {
            DefaultLauncherBanner(onClick = onSetDefaultLauncher)
        }
    }
}

/** Right-side PS5 Showcase Card (mirrors the right-hand cover card + dark info strip on PS5). */
@Composable
private fun HeroShowcaseTile(
    app: InstalledApp,
    activeMenuTitle: String,
    totalAppsCount: Int,
    isCompactHeight: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: () -> Unit
) {
    val accent = remember(app.accentColorArgb) { Color(app.accentColorArgb.toInt()) }
    val cardWidth = if (isCompactHeight) 186.dp else 216.dp
    val artworkHeight = if (isCompactHeight) 82.dp else 102.dp
    val iconSize = if (isCompactHeight) 54.dp else 64.dp

    Column(
        modifier = Modifier
            .widthIn(max = cardWidth)
            .clip(RoundedCornerShape(14.dp))
            .background(ConsoleObsidian.copy(alpha = 0.84f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
            .clickable(onClick = onLaunchApp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(artworkHeight)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.56f),
                            ConsoleSurfaceElevated.copy(alpha = 0.94f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            AppIconImage(
                packageName = app.packageName,
                contentDescription = app.label,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                iconSize = iconSize
            )
            Text(
                text = activeMenuTitle,
                style = MaterialTheme.typography.labelSmall,
                color = ConsoleTextPrimary,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ConsoleObsidian.copy(alpha = 0.68f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ConsoleObsidian.copy(alpha = 0.92f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelSmall,
                    color = ConsoleTextSecondary
                )
                Text(
                    text = when (app.category) {
                        AppCategory.GAME -> "Game"
                        AppCategory.MEDIA -> "Media"
                        AppCategory.UTILITY -> "Utilitas"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ConsoleTextPrimary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Terpasang",
                    style = MaterialTheme.typography.labelSmall,
                    color = ConsoleTextSecondary
                )
                Text(
                    text = "$totalAppsCount Apl",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ConsoleTextPrimary
                )
            }
        }
    }
}

@Composable
private fun CategoryBadge(category: AppCategory) {
    val (labelRes, icon, tint) = when (category) {
        AppCategory.GAME -> Triple(R.string.category_game, Icons.Rounded.SportsEsports, ConsoleSoftGold)
        AppCategory.MEDIA -> Triple(R.string.category_media, Icons.Rounded.Theaters, ConsoleIceCyan)
        AppCategory.UTILITY -> Triple(R.string.category_utility, Icons.Rounded.Widgets, ConsoleTextSecondary)
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint
        )
    }
}

@Composable
private fun DefaultLauncherBanner(
    onClick: () -> Unit
) {
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isFocused) ConsoleElectricBlue.copy(alpha = 0.36f)
                else ConsoleElectricBlue.copy(alpha = 0.22f)
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else ConsoleIceCyan.copy(alpha = 0.40f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = focusSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("default_launcher_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = null,
            tint = ConsoleIceCyan,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(R.string.action_set_default_launcher),
            style = MaterialTheme.typography.labelMedium,
            color = ConsoleTextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun EmptyHeroCard(
    activeMenuTitle: String,
    isCompactHeight: Boolean,
    telemetry: SystemTelemetry,
    heroFocusRequester: FocusRequester,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    onSetDefaultLauncher: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ConsoleObsidian.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .padding(if (isCompactHeight) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
    ) {
        Text(
            text = "Halaman $activeMenuTitle Kosong",
            style = if (isCompactHeight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            color = ConsoleTextPrimary
        )
        Text(
            text = stringResource(R.string.empty_home_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = ConsoleTextSecondary,
            maxLines = if (isCompactHeight) 1 else 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onOpenAddToHome,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = ConsoleObsidian
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(38.dp)
                    .focusRequester(heroFocusRequester)
                    .testTag("empty_home_add_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.add_app_to_home),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedButton(
                onClick = onOpenLibrary,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(38.dp)
                    .testTag("empty_home_library_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = ConsoleTextPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.action_library),
                    style = MaterialTheme.typography.labelMedium,
                    color = ConsoleTextPrimary
                )
            }
        }
        if (!telemetry.isDefaultLauncher && !isCompactHeight) {
            DefaultLauncherBanner(onClick = onSetDefaultLauncher)
        }
        Text(
            text = stringResource(R.string.hold_for_settings_hint),
            style = MaterialTheme.typography.labelSmall,
            color = ConsoleTextSecondary.copy(alpha = 0.72f)
        )
    }
}
