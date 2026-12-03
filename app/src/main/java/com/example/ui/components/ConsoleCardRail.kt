package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

private val Ps5EaseOut = CubicBezierEasing(0.20f, 0.90f, 0.25f, 1.0f)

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
    onFocusActionTile: (ShelfActionTile) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    snapFlingBehavior: FlingBehavior = rememberSnapFlingBehavior(
        lazyListState = listState,
        snapPosition = SnapPosition.Start
    ),
    externalScrollInteractionSource: InteractionSource? = null
) {
    var sawUserDrag by remember { mutableStateOf(false) }
    var touchLockedTargetIndex by remember { mutableIntStateOf(-1) }

    val latestApps by rememberUpdatedState(apps)
    val latestOnFocusApp by rememberUpdatedState(onFocusApp)
    val latestOnFocusActionTile by rememberUpdatedState(onFocusActionTile)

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
    val latestTargetScrollIndex by rememberUpdatedState(targetScrollIndex)

    fun lockSelectionAtIndex(index: Int) {
        val currentApps = latestApps
        val clamped = index.coerceIn(0, currentApps.size + 1)
        when {
            clamped in currentApps.indices -> latestOnFocusApp(currentApps[clamped])
            clamped == currentApps.size -> latestOnFocusActionTile(ShelfActionTile.ADD_APP)
            else -> latestOnFocusActionTile(ShelfActionTile.LIBRARY)
        }
    }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                sawUserDrag = true
            }
        }
    }

    LaunchedEffect(externalScrollInteractionSource) {
        externalScrollInteractionSource?.interactions?.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                sawUserDrag = true
            }
        }
    }

    // Single-owner post-drag settle listener: snaps & locks cleanly with zero drift or bounce
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling && sawUserDrag) {
                    sawUserDrag = false
                    val visible = listState.layoutInfo.visibleItemsInfo
                    val anchorItem = visible.minByOrNull { abs(it.offset) }
                    if (anchorItem != null) {
                        val totalCount = latestApps.size + 2
                        val snappedIdx = anchorItem.index.coerceIn(0, (totalCount - 1).coerceAtLeast(0))
                        if (snappedIdx != latestTargetScrollIndex) {
                            touchLockedTargetIndex = snappedIdx
                        }
                        lockSelectionAtIndex(snappedIdx)
                        smoothGlideToIndex(
                            listState = listState,
                            targetIndex = snappedIdx,
                            durationNanos = 205_000_000L
                        )
                    }
                }
            }
    }

    // Frame-locked PS5 horizontal glide for taps, D-Pad, and Stick — zero overshoot when tiles resize
    LaunchedEffect(targetScrollIndex) {
        if (targetScrollIndex < 0) return@LaunchedEffect
        if (touchLockedTargetIndex == targetScrollIndex) {
            touchLockedTargetIndex = -1
            return@LaunchedEffect
        }
        touchLockedTargetIndex = -1
        if (!sawUserDrag) {
            smoothGlideToIndex(
                listState = listState,
                targetIndex = targetScrollIndex,
                durationNanos = 240_000_000L
            )
        }
    }

    val focusedTileSize = if (isCompactHeight) 74.dp else 88.dp
    val unfocusedTileSize = if (isCompactHeight) 48.dp else 56.dp
    // Offset slightly further right + respect display cutout so notches never obscure the locked tile
    val startLockPadding = 32.dp

    val selectedLabel = when (focusedActionTile) {
        ShelfActionTile.ADD_APP -> stringResource(R.string.add_app_to_home)
        ShelfActionTile.LIBRARY -> stringResource(R.string.action_library)
        null -> focusedApp?.label
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .focusProperties { canFocus = false }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val endLockPadding = (maxWidth - focusedTileSize - startLockPadding).coerceAtLeast(24.dp)
            LazyRow(
                state = listState,
                flingBehavior = snapFlingBehavior,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusProperties { canFocus = false },
                contentPadding = PaddingValues(
                    start = startLockPadding,
                    end = endLockPadding,
                    top = if (isCompactHeight) 4.dp else 6.dp,
                    bottom = if (isCompactHeight) 4.dp else 6.dp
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
                        onClick = {
                            if (isAddFocused || apps.isEmpty()) onOpenAddToHome()
                            else onFocusActionTile(ShelfActionTile.ADD_APP)
                        },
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
                        onClick = {
                            if (isLibFocused) onOpenLibrary()
                            else onFocusActionTile(ShelfActionTile.LIBRARY)
                        },
                        modifier = Modifier.testTag("shelf_library_tile")
                    )
                }
            }
        }

        if (showAppNames && !selectedLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            AnimatedContent(
                targetState = selectedLabel,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180, easing = Ps5EaseOut)) { 14 }) togetherWith
                        fadeOut(tween(100))
                },
                label = "shelfSelectedLabel"
            ) { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = ConsoleTextPrimary.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = startLockPadding)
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
    // Finishes slightly before the 240ms glide so the final lock settles with zero layout shift
    val animatedSize by animateDpAsState(
        targetValue = if (isFocused) focusedTileSize else unfocusedTileSize,
        animationSpec = tween(durationMillis = 185, easing = Ps5EaseOut),
        label = "ps5TileSize"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.55f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 190, easing = Ps5EaseOut),
        label = "ps5RingAlpha"
    )

    // Authentic PS5 specular sheen sweep ("animasi kilau") triggered cleanly whenever a tile locks in focus
    val sheenProgress = remember { Animatable(-0.6f) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            sheenProgress.snapTo(-0.55f)
            sheenProgress.animateTo(
                targetValue = 1.65f,
                animationSpec = tween(durationMillis = 620, easing = Ps5EaseOut)
            )
        } else {
            sheenProgress.snapTo(-0.6f)
        }
    }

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
            .drawWithContent {
                drawContent()
                val p = sheenProgress.value
                if (isFocused && p in -0.5f..1.6f) {
                    val beamWidth = size.width * 0.55f
                    val startX = p * size.width - beamWidth
                    val sheenBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.42f),
                            ConsoleIceCyan.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + beamWidth, size.height)
                    )
                    drawRect(brush = sheenBrush)
                }
            }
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
        animationSpec = tween(durationMillis = 185, easing = Ps5EaseOut),
        label = "ps5ActionTileSize"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.55f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 190, easing = Ps5EaseOut),
        label = "ps5ActionRingAlpha"
    )

    val sheenProgress = remember { Animatable(-0.6f) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            sheenProgress.snapTo(-0.55f)
            sheenProgress.animateTo(
                targetValue = 1.65f,
                animationSpec = tween(durationMillis = 620, easing = Ps5EaseOut)
            )
        } else {
            sheenProgress.snapTo(-0.6f)
        }
    }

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
            .drawWithContent {
                drawContent()
                val p = sheenProgress.value
                if (isFocused && p in -0.5f..1.6f) {
                    val beamWidth = size.width * 0.55f
                    val startX = p * size.width - beamWidth
                    val sheenBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.34f),
                            ConsoleIceCyan.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + beamWidth, size.height)
                    )
                    drawRect(brush = sheenBrush)
                }
            }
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

private suspend fun smoothGlideToIndex(
    listState: LazyListState,
    targetIndex: Int,
    durationNanos: Long
) {
    val initialItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
    if (initialItem == null) {
        listState.animateScrollToItem(index = targetIndex, scrollOffset = 0)
        return
    }

    val startOffset = initialItem.offset.toFloat()
    listState.scroll {
        var startFrameNanos = -1L
        while (true) {
            val finished = withFrameNanos { frameNanos ->
                if (startFrameNanos < 0L) {
                    startFrameNanos = frameNanos
                }
                val fraction = ((frameNanos - startFrameNanos).toFloat() / durationNanos).coerceIn(0f, 1f)
                val eased = Ps5EaseOut.transform(fraction)
                val desiredOffset = startOffset * (1f - eased)
                val currentItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
                if (currentItem != null) {
                    val delta = currentItem.offset.toFloat() - desiredOffset
                    val shouldScroll = when {
                        abs(startOffset) <= 4f -> abs(delta) > 0.25f
                        startOffset > 0f -> delta > 0.25f
                        else -> delta < -0.25f
                    }
                    if (shouldScroll) {
                        scrollBy(delta)
                    }
                }
                fraction >= 1f
            }
            if (finished) break
        }

        val finalItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
        if (finalItem != null && abs(finalItem.offset) > 1) {
            scrollBy(finalItem.offset.toFloat())
        }
    }
}
