package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledApp
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun ConsoleCardRail(
    apps: List<InstalledApp>,
    focusedApp: InstalledApp?,
    showAppNames: Boolean,
    isCompactHeight: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    onFocusApp: (InstalledApp) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val focusedIndex = apps.indexOfFirst { it.packageName == focusedApp?.packageName }

    LaunchedEffect(focusedIndex) {
        if (focusedIndex >= 0) {
            listState.animateScrollToItem(
                index = (focusedIndex - 1).coerceAtLeast(0)
            )
        }
    }

    val tileSize = if (isCompactHeight) 58.dp else 72.dp
    val tileWidth = if (isCompactHeight) 66.dp else 80.dp

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = 16.dp,
            vertical = if (isCompactHeight) 4.dp else 8.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(
            items = apps,
            key = { _, item -> item.packageName }
        ) { _, app ->
            val isFocused = app.packageName == focusedApp?.packageName
            ConsoleAppTile(
                app = app,
                isFocused = isFocused,
                showName = showAppNames,
                tileSize = tileSize,
                tileWidth = tileWidth,
                loadIcon = loadIcon,
                onClick = {
                    if (isFocused) onLaunchApp(app) else onFocusApp(app)
                },
                onLongClick = { onLongPressApp(app) }
            )
        }

        item(key = "add_app_tile") {
            ConsoleActionEndTile(
                icon = Icons.Rounded.Add,
                label = stringResource(R.string.add_app_to_home),
                contentDescription = stringResource(R.string.add_app_to_home),
                showName = showAppNames,
                tileSize = tileSize,
                tileWidth = tileWidth,
                highlighted = apps.isEmpty(),
                onClick = onOpenAddToHome,
                modifier = Modifier.testTag("shelf_add_app_tile")
            )
        }

        item(key = "library_end_tile") {
            ConsoleActionEndTile(
                icon = Icons.Rounded.GridView,
                label = stringResource(R.string.action_library),
                contentDescription = stringResource(R.string.cd_library),
                showName = showAppNames,
                tileSize = tileSize,
                tileWidth = tileWidth,
                highlighted = false,
                onClick = onOpenLibrary,
                modifier = Modifier.testTag("shelf_library_tile")
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleAppTile(
    app: InstalledApp,
    isFocused: Boolean,
    showName: Boolean,
    tileSize: Dp,
    tileWidth: Dp,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cardScale"
    )
    val accentColor = Color(app.accentColorArgb.toInt())
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.14f),
        label = "cardBorder"
    )
    val cornerRadius = 17.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(tileWidth)
            .scale(scale)
            .testTag("shelf_card_${app.packageName}")
    ) {
        Box(
            modifier = Modifier
                .size(tileSize)
                .minimumInteractiveComponentSize()
                .then(
                    if (isFocused) {
                        Modifier.shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(cornerRadius),
                            ambientColor = accentColor,
                            spotColor = accentColor
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    Brush.linearGradient(
                        colors = if (isFocused) {
                            listOf(
                                accentColor.copy(alpha = 0.42f),
                                ConsoleSurfaceElevated.copy(alpha = 0.92f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.10f),
                                ConsoleSurfaceElevated.copy(alpha = 0.72f)
                            )
                        }
                    )
                )
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    brush = if (isFocused) {
                        Brush.linearGradient(
                            colors = listOf(Color.White, ConsoleIceCyan, Color.White)
                        )
                    } else {
                        Brush.linearGradient(colors = listOf(borderColor, borderColor))
                    },
                    shape = RoundedCornerShape(cornerRadius)
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            contentAlignment = Alignment.Center
        ) {
            AppIconImage(
                packageName = app.packageName,
                contentDescription = app.label,
                loadIcon = loadIcon,
                iconSize = tileSize * 0.56f
            )

            if (app.isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(ConsoleElectricBlue.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.pinned_badge),
                        tint = Color.White,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
        }

        if (showName || isFocused) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isFocused) ConsoleTextPrimary else ConsoleTextSecondary.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleActionEndTile(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    showName: Boolean,
    tileSize: Dp,
    tileWidth: Dp,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cornerRadius = 17.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.width(tileWidth)
    ) {
        Box(
            modifier = Modifier
                .size(tileSize)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    if (highlighted) ConsoleElectricBlue.copy(alpha = 0.25f)
                    else Color.White.copy(alpha = 0.08f)
                )
                .border(
                    width = if (highlighted) 1.5.dp else 1.dp,
                    color = if (highlighted) ConsoleIceCyan else Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(cornerRadius)
                )
                .combinedClickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) ConsoleIceCyan else ConsoleTextPrimary,
                modifier = Modifier.size(tileSize * 0.36f)
            )
        }

        if (showName || highlighted) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) ConsoleTextPrimary else ConsoleTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppIconImage(
    packageName: String,
    contentDescription: String,
    loadIcon: suspend (String) -> ImageBitmap?,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = packageName) {
        value = loadIcon(packageName)
    }

    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap!!,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
                .size(iconSize)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = modifier
                .size(iconSize)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = ConsoleTextSecondary,
                modifier = Modifier.size(iconSize * 0.55f)
            )
        }
    }
}
