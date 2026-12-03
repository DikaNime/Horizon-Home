package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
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

    // Smooth PS5 shelf glide: keeps the selected item comfortably framed without jerky jumps
    LaunchedEffect(targetScrollIndex) {
        if (targetScrollIndex < 0) return@LaunchedEffect
        val layoutInfo = listState.layoutInfo
        val visible = layoutInfo.visibleItemsInfo
        val match = visible.firstOrNull { it.index == targetScrollIndex }
        val nearStartEdge = match != null && match.offset < layoutInfo.viewportStartOffset + 12
        val nearEndEdge = match != null && (match.offset + match.size) > (layoutInfo.viewportEndOffset - 24)
        if (match == null || nearStartEdge || nearEndEdge) {
            listState.animateScrollToItem(index = (targetScrollIndex - 1).coerceAtLeast(0))
        }
    }

    // Authentic PS5 proportions: focused tile expands fluidly while neighboring tiles remain compact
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
                    focusedTileSize = focusedTileSize,
                    unfocusedTileSize = unfocusedTileSize,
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
                    focusedTileSize = focusedTileSize,
                    unfocusedTileSize = unfocusedTileSize,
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
                    focusedTileSize = focusedTileSize,
                    unfocusedTileSize = unfocusedTileSize,
                    isFocused = isLibFocused,
                    isShelfActive = isShelfActive,
                    highlighted = false,
                    onClick = onOpenLibrary,
                    modifier = Modifier.testTag("shelf_library_tile")
                )
            }
        }

        // Smooth PS5-style selected title slide/fade directly below the shelf row
        if (showAppNames && !selectedLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            AnimatedContent(
                targetState = selectedLabel,
                transitionSpec = {
                    (fadeIn(tween(150)) + slideInHorizontally(tween(150)) { 14 }) togetherWith
                        fadeOut(tween(90))
                },
                label = "shelfSelectedLabel"
            ) { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = ConsoleTextPrimary.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleAppTile(
    app: InstalledApp,
    isFocused: Boolean,
    isShelfActive: Boolean,
    focusedTileSize: Dp,
    unfocusedTileSize: Dp,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    // Fluid PS5 growth/shrink animation (silky FastOutSlowInEasing, zero overlap)
    val animatedSize by animateDpAsState(
        targetValue = if (isFocused) focusedTileSize else unfocusedTileSize,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "ps5TileSize"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.50f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 140),
        label = "ps5RingAlpha"
    )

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
    val ringGap = if (isFocused) 3.dp else 0.dp

    // PS5 double-frame focus ring with smooth fade-in
    Box(
        modifier = Modifier
            .size(animatedSize)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(outerRadius))
            .then(
                if (ringAlpha > 0.01f) {
                    Modifier
                        .border(2.dp, Color.White.copy(alpha = ringAlpha), RoundedCornerShape(outerRadius))
                        .padding(ringGap)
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
            iconSize = animatedSize * (if (isFocused) 0.70f else 0.62f)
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
    focusedTileSize: Dp,
    unfocusedTileSize: Dp,
    isFocused: Boolean,
    isShelfActive: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedSize by animateDpAsState(
        targetValue = if (isFocused) focusedTileSize else unfocusedTileSize,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "ps5ActionTileSize"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.50f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 140),
        label = "ps5ActionRingAlpha"
    )

    val outerRadius = if (isFocused) 18.dp else 13.dp
    val innerRadius = if (isFocused) 15.dp else 13.dp

    Box(
        modifier = modifier
            .size(animatedSize)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(outerRadius))
            .then(
                if (ringAlpha > 0.01f) {
                    Modifier
                        .border(2.dp, Color.White.copy(alpha = ringAlpha), RoundedCornerShape(outerRadius))
                        .padding(3.dp)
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
            modifier = Modifier.size(animatedSize * 0.44f)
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
