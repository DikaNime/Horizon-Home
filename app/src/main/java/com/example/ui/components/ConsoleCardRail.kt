package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

private val Ps5EaseOut = CubicBezierEasing(0.16f, 0.88f, 0.24f, 1.0f)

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
    var activeDragCount by remember { mutableIntStateOf(0) }
    var pendingUserSnap by remember { mutableStateOf(false) }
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
            when (interaction) {
                is DragInteraction.Start -> {
                    activeDragCount++
                    pendingUserSnap = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    activeDragCount = (activeDragCount - 1).coerceAtLeast(0)
                }
            }
        }
    }

    LaunchedEffect(externalScrollInteractionSource) {
        externalScrollInteractionSource?.interactions?.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    activeDragCount++
                    pendingUserSnap = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    activeDragCount = (activeDragCount - 1).coerceAtLeast(0)
                }
            }
        }
    }

    // Reliable post-drag & idle lock watcher: guarantees nearest tile always locks cleanly at the left anchor
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress || activeDragCount > 0 }
            .distinctUntilChanged()
            .collect { busy ->
                if (!busy) {
                    if (pendingUserSnap) {
                        pendingUserSnap = false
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
                                durationNanos = 285_000_000L
                            )
                        }
                    } else if (latestTargetScrollIndex >= 0) {
                        // Self-heal guard: if tile resize shifted offsets, settle back to pixel 0
                        val item = listState.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.index == latestTargetScrollIndex }
                        if (item == null || abs(item.offset) > 3) {
                            smoothGlideToIndex(
                                listState = listState,
                                targetIndex = latestTargetScrollIndex,
                                durationNanos = 270_000_000L
                            )
                        }
                    }
                }
            }
    }

    // Slower, silky frame-locked PS5 horizontal glide for taps, D-Pad, and Stick
    LaunchedEffect(targetScrollIndex) {
        if (targetScrollIndex < 0) return@LaunchedEffect
        pendingUserSnap = false
        if (touchLockedTargetIndex == targetScrollIndex) {
            touchLockedTargetIndex = -1
            return@LaunchedEffect
        }
        touchLockedTargetIndex = -1
        smoothGlideToIndex(
            listState = listState,
            targetIndex = targetScrollIndex,
            durationNanos = 320_000_000L
        )
    }

    val focusedTileSize = if (isCompactHeight) 74.dp else 88.dp
    val unfocusedTileSize = if (isCompactHeight) 48.dp else 56.dp

    val selectedLabel = when (focusedActionTile) {
        ShelfActionTile.ADD_APP -> stringResource(R.string.add_app_to_home)
        ShelfActionTile.LIBRARY -> stringResource(R.string.action_library)
        null -> focusedApp?.label
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .focusProperties { canFocus = false }
    ) {
        val isPortraitLayout = maxWidth < 560.dp
        // Shifted noticeably further right in Portrait for cleaner balance & notch clearance
        val startLockPadding = if (isPortraitLayout) 52.dp else 34.dp
        val endLockPadding = (maxWidth - focusedTileSize - startLockPadding).coerceAtLeast(24.dp)

        Column(modifier = Modifier.fillMaxWidth()) {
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

            if (showAppNames && !selectedLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                AnimatedContent(
                    targetState = selectedLabel,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInHorizontally(tween(240, easing = Ps5EaseOut)) { 14 }) togetherWith
                            fadeOut(tween(130))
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
    // Slightly slower, silky resize finishing before the 320ms rail glide
    val animatedSize by animateDpAsState(
        targetValue = if (isFocused) focusedTileSize else unfocusedTileSize,
        animationSpec = tween(durationMillis = 250, easing = Ps5EaseOut),
        label = "ps5TileSize"
    )
    val baseRingAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.58f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 260, easing = Ps5EaseOut),
        label = "ps5RingAlpha"
    )

    // Entry sheen sweep when locking focus
    val sheenProgress = remember { Animatable(-0.6f) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            sheenProgress.snapTo(-0.55f)
            sheenProgress.animateTo(
                targetValue = 1.65f,
                animationSpec = tween(durationMillis = 760, easing = Ps5EaseOut)
            )
        } else {
            sheenProgress.snapTo(-0.6f)
        }
    }

    // PS5 idle breathing halo & periodic subtle diagonal light sweep on focused tile
    val idleHaloPulse: Float
    val idleSheenPos: Float
    if (isFocused) {
        val idleTransition = rememberInfiniteTransition(label = "ps5TileIdle")
        val halo by idleTransition.animateFloat(
            initialValue = 0.68f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tileIdleHalo"
        )
        val sweep by idleTransition.animateFloat(
            initialValue = -0.8f,
            targetValue = 2.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "tileIdleSweep"
        )
        idleHaloPulse = halo
        idleSheenPos = sweep
    } else {
        idleHaloPulse = 1f
        idleSheenPos = -1f
    }

    val effectiveRingAlpha = (baseRingAlpha * idleHaloPulse).coerceIn(0f, 1f)

    // Pure translucent monochrome frosted black & white glass
    val cardBackgroundBrush = remember(isFocused) {
        Brush.linearGradient(
            colors = if (isFocused) {
                listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color(0xB8111216)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.07f),
                    Color(0x96090A0D)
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
                if (effectiveRingAlpha > 0.01f) {
                    Modifier
                        .border(2.dp, Color.White.copy(alpha = effectiveRingAlpha), RoundedCornerShape(outerRadius))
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
                    val beamWidth = size.width * 0.58f
                    val startX = p * size.width - beamWidth
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.36f),
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + beamWidth, size.height)
                        )
                    )
                }
                if (isFocused && idleSheenPos in -0.45f..1.55f) {
                    val beamWidth = size.width * 0.45f
                    val startX = idleSheenPos * size.width - beamWidth
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.15f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + beamWidth, size.height)
                        )
                    )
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
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape),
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
        animationSpec = tween(durationMillis = 250, easing = Ps5EaseOut),
        label = "ps5ActionTileSize"
    )
    val baseRingAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.58f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 260, easing = Ps5EaseOut),
        label = "ps5ActionRingAlpha"
    )

    val sheenProgress = remember { Animatable(-0.6f) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            sheenProgress.snapTo(-0.55f)
            sheenProgress.animateTo(
                targetValue = 1.65f,
                animationSpec = tween(durationMillis = 760, easing = Ps5EaseOut)
            )
        } else {
            sheenProgress.snapTo(-0.6f)
        }
    }

    val idleHaloPulse: Float
    val idleSheenPos: Float
    if (isFocused) {
        val idleTransition = rememberInfiniteTransition(label = "ps5ActionIdle")
        val halo by idleTransition.animateFloat(
            initialValue = 0.68f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "actionIdleHalo"
        )
        val sweep by idleTransition.animateFloat(
            initialValue = -0.8f,
            targetValue = 2.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "actionIdleSweep"
        )
        idleHaloPulse = halo
        idleSheenPos = sweep
    } else {
        idleHaloPulse = 1f
        idleSheenPos = -1f
    }

    val effectiveRingAlpha = (baseRingAlpha * idleHaloPulse).coerceIn(0f, 1f)
    val outerRadius = if (isFocused) 18.dp else 13.dp
    val innerRadius = if (isFocused) 15.dp else 13.dp

    Box(
        modifier = modifier
            .size(animatedSize)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(outerRadius))
            .then(
                if (effectiveRingAlpha > 0.01f) {
                    Modifier
                        .border(2.dp, Color.White.copy(alpha = effectiveRingAlpha), RoundedCornerShape(outerRadius))
                        .padding(3.dp)
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(innerRadius))
            .background(
                when {
                    isFocused -> Color.White.copy(alpha = 0.16f)
                    highlighted -> Color.White.copy(alpha = 0.13f)
                    else -> Color(0x96090A0D)
                }
            )
            .then(
                if (!isFocused) {
                    Modifier.border(
                        width = if (highlighted) 1.5.dp else 1.dp,
                        color = if (highlighted) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.15f),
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
                    val beamWidth = size.width * 0.58f
                    val startX = p * size.width - beamWidth
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.34f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + beamWidth, size.height)
                        )
                    )
                }
                if (isFocused && idleSheenPos in -0.45f..1.55f) {
                    val beamWidth = size.width * 0.45f
                    val startX = idleSheenPos * size.width - beamWidth
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.15f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + beamWidth, size.height)
                        )
                    )
                }
            }
            .focusProperties { canFocus = false }
            .combinedClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused || highlighted) Color.White else ConsoleTextPrimary.copy(alpha = 0.88f),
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
