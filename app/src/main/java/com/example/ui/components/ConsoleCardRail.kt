package com.example.ui.components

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
import androidx.compose.ui.focus.focusProperties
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
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun ConsoleCardRail(
    apps: List<InstalledApp>,
    focusedApp: InstalledApp?,
    focusedActionTile: ShelfActionTile?,
    isShelfActive: Boolean,
    showAppNames: Boolean,
    isCompactHeight: Boolean,
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap?,
    onFocusApp: (InstalledApp) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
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

    // Only scroll when the newly selected item is near/beyond the viewport edge (prevents micro-stutter)
    LaunchedEffect(targetScrollIndex) {
        if (targetScrollIndex < 0) return@LaunchedEffect
        val layoutInfo = listState.layoutInfo
        val visible = layoutInfo.visibleItemsInfo
        val match = visible.firstOrNull { it.index == targetScrollIndex }
        val needsScroll = match == null ||
            match.offset < layoutInfo.viewportStartOffset ||
            (match.offset + match.size) > layoutInfo.viewportEndOffset
        if (needsScroll) {
            listState.animateScrollToItem(index = (targetScrollIndex - 1).coerceAtLeast(0))
        }
    }

    // Authentic PS5 proportions: focused tile is clearly larger & top-aligned beside compact small tiles
    val focusedTileSize = if (isCompactHeight) 74.dp else 88.dp
    val unfocusedTileSize = if (isCompactHeight) 48.dp else 56.dp

    val selectedLabel = when (focusedActionTile) {
        ShelfActionTile.ADD_APP -> stringResource(R.string.add_app_to_home)
        ShelfActionTile.LIBRARY -> stringResource(R.string.action_library)
        null -> focusedApp?.label
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .focusProperties { canFocus = false }
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false },
            contentPadding = PaddingValues(
                horizontal = 18.dp,
                vertical = if (isCompactHeight) 4.dp else 6.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp),
            verticalAlignment = Alignment.Top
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
                    isShelfActive = isShelfActive,
                    tileSize = if (isFocused) focusedTileSize else unfocusedTileSize,
                    getCachedIcon = getCachedIcon,
                    loadIcon = loadIcon,
                    onClick = {
                        if (isFocused) onLaunchApp(app) else onFocusApp(app)
                    },
                    onLongClick = { onLongPressApp(app) }
                )
            }

            item(key = "add_app_tile", contentType = "action_tile") {
                val isAddFocused = focusedActionTile == ShelfActionTile.ADD_APP
                ConsoleActionEndTile(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.add_app_to_home),
                    tileSize = if (isAddFocused) focusedTileSize else unfocusedTileSize,
                    isFocused = isAddFocused,
                    isShelfActive = isShelfActive,
                    highlighted = apps.isEmpty(),
                    onClick = onOpenAddToHome,
                    modifier = Modifier.testTag("shelf_add_app_tile")
                )
            }

            item(key = "library_end_tile", contentType = "action_tile") {
                val isLibFocused = focusedActionTile == ShelfActionTile.LIBRARY
                ConsoleActionEndTile(
                    icon = Icons.Rounded.GridView,
                    contentDescription = stringResource(R.string.cd_library),
                    tileSize = if (isLibFocused) focusedTileSize else unfocusedTileSize,
                    isFocused = isLibFocused,
                    isShelfActive = isShelfActive,
                    highlighted = false,
                    onClick = onOpenLibrary,
                    modifier = Modifier.testTag("shelf_library_tile")
                )
            }
        }

        // Single clean PS5 selected app title underneath the shelf row (no clutter under small tiles)
        if (showAppNames && !selectedLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = selectedLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = ConsoleTextPrimary.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleAppTile(
    app: InstalledApp,
    isFocused: Boolean,
    isShelfActive: Boolean,
    tileSize: Dp,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val accentColor = remember(app.accentColorArgb) { Color(app.accentColorArgb.toInt()) }
    val cardBackgroundBrush = remember(isFocused, accentColor) {
        Brush.linearGradient(
            colors = if (isFocused) {
                listOf(
                    accentColor.copy(alpha = 0.48f),
                    ConsoleSurfaceElevated.copy(alpha = 0.94f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.08f),
                    ConsoleObsidian.copy(alpha = 0.72f)
                )
            }
        )
    }

    val outerRadius = if (isFocused) 18.dp else 13.dp
    val innerRadius = if (isFocused) 15.dp else 13.dp
    val showWhiteRing = isFocused && isShelfActive

    // PS5 double-frame focus ring: crisp white outer border + thin dark gap + inner card
    Box(
        modifier = Modifier
            .size(tileSize)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(outerRadius))
            .then(
                if (showWhiteRing) {
                    Modifier
                        .border(2.dp, Color.White, RoundedCornerShape(outerRadius))
                        .padding(3.dp)
                } else if (isFocused) {
                    Modifier
                        .border(1.5.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(outerRadius))
                        .padding(2.dp)
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(innerRadius))
            .background(cardBackgroundBrush)
            .then(
                if (!isFocused) {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(innerRadius))
                } else {
                    Modifier
                }
            )
            .focusProperties { canFocus = false }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("shelf_card_${app.packageName}"),
        contentAlignment = Alignment.Center
    ) {
        AppIconImage(
            packageName = app.packageName,
            contentDescription = app.label,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            iconSize = if (isFocused) tileSize * 0.72f else tileSize * 0.62f
        )

        if (app.isPinned) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(if (isFocused) 16.dp else 13.dp)
                    .clip(CircleShape)
                    .background(ConsoleElectricBlue.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = stringResource(R.string.pinned_badge),
                    tint = Color.White,
                    modifier = Modifier.size(if (isFocused) 9.dp else 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleActionEndTile(
    icon: ImageVector,
    contentDescription: String,
    tileSize: Dp,
    isFocused: Boolean,
    isShelfActive: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val outerRadius = if (isFocused) 18.dp else 13.dp
    val innerRadius = if (isFocused) 15.dp else 13.dp
    val showWhiteRing = isFocused && isShelfActive

    Box(
        modifier = modifier
            .size(tileSize)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(outerRadius))
            .then(
                if (showWhiteRing) {
                    Modifier
                        .border(2.dp, Color.White, RoundedCornerShape(outerRadius))
                        .padding(3.dp)
                } else if (isFocused) {
                    Modifier
                        .border(1.5.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(outerRadius))
                        .padding(2.dp)
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(innerRadius))
            .background(
                when {
                    isFocused -> ConsoleElectricBlue.copy(alpha = 0.36f)
                    highlighted -> ConsoleElectricBlue.copy(alpha = 0.24f)
                    else -> ConsoleObsidian.copy(alpha = 0.68f)
                }
            )
            .then(
                if (!isFocused) {
                    Modifier.border(
                        width = if (highlighted) 1.5.dp else 1.dp,
                        color = if (highlighted) ConsoleIceCyan else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(innerRadius)
                    )
                } else {
                    Modifier
                }
            )
            .focusProperties { canFocus = false }
            .combinedClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused || highlighted) ConsoleIceCyan else ConsoleTextPrimary.copy(alpha = 0.88f),
            modifier = Modifier.size(tileSize * 0.44f)
        )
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
                .background(Color.White.copy(alpha = 0.10f)),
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
