package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
    focusedActionTile: ShelfActionTile?,
    shelfFocusRequester: FocusRequester,
    showAppNames: Boolean,
    isCompactHeight: Boolean,
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap?,
    onFocusApp: (InstalledApp) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    onShelfDirectionLeft: () -> Unit,
    onShelfDirectionRight: () -> Unit,
    onShelfConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val focusedAppIndex = if (focusedActionTile == null) {
        apps.indexOfFirst { it.packageName == focusedApp?.packageName }
    } else {
        -1
    }
    val targetScrollIndex = when (focusedActionTile) {
        ShelfActionTile.ADD_APP -> apps.size
        ShelfActionTile.LIBRARY -> apps.size + 1
        null -> focusedAppIndex
    }

    LaunchedEffect(targetScrollIndex) {
        if (targetScrollIndex >= 0) {
            listState.animateScrollToItem(
                index = (targetScrollIndex - 1).coerceAtLeast(0)
            )
        }
    }

    val tileSize = if (isCompactHeight) 60.dp else 74.dp
    val tileWidth = if (isCompactHeight) 70.dp else 86.dp

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(shelfFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionLeft -> {
                        onShelfDirectionLeft()
                        true
                    }
                    Key.DirectionRight -> {
                        onShelfDirectionRight()
                        true
                    }
                    Key.ButtonA, Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                        onShelfConfirm()
                        true
                    }
                    else -> false
                }
            },
        contentPadding = PaddingValues(
            horizontal = 18.dp,
            vertical = if (isCompactHeight) 8.dp else 12.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 14.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(
            items = apps,
            key = { _, item -> item.packageName },
            contentType = { _, _ -> "shelf_app" }
        ) { _, app ->
            val isFocused = focusedActionTile == null && app.packageName == focusedApp?.packageName
            ConsoleAppTile(
                app = app,
                isFocused = isFocused,
                showName = showAppNames,
                tileSize = tileSize,
                tileWidth = tileWidth,
                getCachedIcon = getCachedIcon,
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
                isFocused = focusedActionTile == ShelfActionTile.ADD_APP,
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
                isFocused = focusedActionTile == ShelfActionTile.LIBRARY,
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
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.18f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cardScale"
    )
    val iconSize by animateDpAsState(
        targetValue = if (isFocused) tileSize * 0.72f else tileSize * 0.56f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "iconSize"
    )
    val accentColor = remember(app.accentColorArgb) { Color(app.accentColorArgb.toInt()) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.14f),
        label = "cardBorder"
    )
    val cardBackgroundBrush = remember(isFocused, accentColor) {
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
    }
    val focusedBorderBrush = remember {
        Brush.linearGradient(colors = listOf(Color.White, ConsoleIceCyan, Color.White))
    }
    val unfocusedBorderBrush = remember(borderColor) {
        Brush.linearGradient(colors = listOf(borderColor, borderColor))
    }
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
                            elevation = 10.dp,
                            shape = RoundedCornerShape(cornerRadius),
                            ambientColor = accentColor,
                            spotColor = accentColor
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(cornerRadius))
                .background(cardBackgroundBrush)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    brush = if (isFocused) focusedBorderBrush else unfocusedBorderBrush,
                    shape = RoundedCornerShape(cornerRadius)
                )
                .focusProperties { canFocus = false }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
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
    isFocused: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "endTileScale"
    )
    val cornerRadius = 17.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(tileWidth)
            .scale(scale)
    ) {
        Box(
            modifier = Modifier
                .size(tileSize)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    when {
                        isFocused -> ConsoleElectricBlue.copy(alpha = 0.36f)
                        highlighted -> ConsoleElectricBlue.copy(alpha = 0.25f)
                        else -> Color.White.copy(alpha = 0.08f)
                    }
                )
                .border(
                    width = when {
                        isFocused -> 2.dp
                        highlighted -> 1.5.dp
                        else -> 1.dp
                    },
                    brush = if (isFocused) {
                        Brush.linearGradient(colors = listOf(Color.White, ConsoleIceCyan, Color.White))
                    } else {
                        val c = if (highlighted) ConsoleIceCyan else Color.White.copy(alpha = 0.16f)
                        Brush.linearGradient(colors = listOf(c, c))
                    },
                    shape = RoundedCornerShape(cornerRadius)
                )
                .focusProperties { canFocus = false }
                .combinedClickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isFocused || highlighted) ConsoleIceCyan else ConsoleTextPrimary,
                modifier = Modifier.size(tileSize * 0.38f)
            )
        }

        if (showName || highlighted || isFocused) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isFocused || highlighted) ConsoleTextPrimary else ConsoleTextSecondary,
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
    modifier: Modifier = Modifier,
    getCachedIcon: (String) -> ImageBitmap? = { null }
) {
    val cachedInitial = remember(packageName) { getCachedIcon(packageName) }
    val iconBitmap by produceState<ImageBitmap?>(initialValue = cachedInitial, key1 = packageName) {
        if (value == null) {
            value = loadIcon(packageName)
        }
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
