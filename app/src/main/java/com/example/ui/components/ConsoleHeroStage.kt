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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
            .padding(horizontal = 16.dp)
    ) {
        val isWide = maxWidth >= 560.dp

        if (focusedApp == null) {
            EmptyHeroCard(
                activeMenuTitle = activeMenuTitle,
                isCompactHeight = isCompactHeight,
                telemetry = telemetry,
                onOpenAddToHome = onOpenAddToHome,
                onOpenLibrary = onOpenLibrary,
                onSetDefaultLauncher = onSetDefaultLauncher
            )
        } else {
            AnimatedContent(
                targetState = focusedApp,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 110)) togetherWith fadeOut(tween(durationMillis = 80))
                },
                label = "heroContentTransition"
            ) { app ->
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        HeroPrimaryPanel(
                            app = app,
                            isCompactHeight = isCompactHeight,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunchApp = { onLaunchApp(app) },
                            onOpenOptions = { onOpenOptions(app) },
                            modifier = Modifier.weight(1.35f)
                        )
                        HeroTelemetryCard(
                            totalAppsCount = totalAppsCount,
                            telemetry = telemetry,
                            isCompactHeight = isCompactHeight,
                            onSetDefaultLauncher = onSetDefaultLauncher,
                            onOpenAddToHome = onOpenAddToHome,
                            modifier = Modifier.weight(0.85f)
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
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunchApp = { onLaunchApp(app) },
                            onOpenOptions = { onOpenOptions(app) }
                        )
                        if (!telemetry.isDefaultLauncher) {
                            DefaultLauncherBanner(onClick = onSetDefaultLauncher)
                        }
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
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(app.accentColorArgb.toInt())
    val badgeSize = if (isCompactHeight) 52.dp else 64.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.45f),
                                ConsoleSurfaceElevated.copy(alpha = 0.90f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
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

            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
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
                    style = if (isCompactHeight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                    color = ConsoleTextPrimary,
                    maxLines = if (isCompactHeight) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onLaunchApp,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ConsoleTextPrimary,
                    contentColor = ConsoleObsidian
                ),
                contentPadding = PaddingValues(
                    horizontal = if (isCompactHeight) 16.dp else 20.dp,
                    vertical = 8.dp
                ),
                modifier = Modifier
                    .height(if (isCompactHeight) 38.dp else 42.dp)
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

            IconButton(
                onClick = onOpenOptions,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(if (isCompactHeight) 38.dp else 42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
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
private fun HeroTelemetryCard(
    totalAppsCount: Int,
    telemetry: SystemTelemetry,
    isCompactHeight: Boolean,
    onSetDefaultLauncher: () -> Unit,
    onOpenAddToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .padding(if (isCompactHeight) 10.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = telemetry.currentDateText.ifBlank { "Horizon Console" },
            style = MaterialTheme.typography.titleMedium,
            color = ConsoleTextPrimary
        )
        Text(
            text = "$totalAppsCount aplikasi terpasang • Baterai ${telemetry.batteryPercent}%",
            style = MaterialTheme.typography.bodyMedium,
            color = ConsoleTextSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .clickable(onClick = onOpenAddToHome)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = ConsoleIceCyan,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.add_app_to_home),
                style = MaterialTheme.typography.labelMedium,
                color = ConsoleTextPrimary
            )
        }
        if (!telemetry.isDefaultLauncher && !isCompactHeight) {
            DefaultLauncherBanner(onClick = onSetDefaultLauncher)
        }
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
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    onSetDefaultLauncher: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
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
                    containerColor = ConsoleTextPrimary,
                    contentColor = ConsoleObsidian
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(38.dp)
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
