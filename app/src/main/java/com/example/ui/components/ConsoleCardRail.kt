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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val Ps5EaseOut = CubicBezierEasing(0.16f, 0.88f, 0.22f, 1.0f)

@Composable
fun ConsoleCardRail(
    activeMenuId: String,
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
    val scope = rememberCoroutineScope()
    var activeDragCount by remember { mutableIntStateOf(0) }
    var pendingUserSnap by remember { mutableStateOf(false) }
    var isProgrammaticGlide by remember { mutableStateOf(false) }
    var glideJob by remember { mutableStateOf<Job?>(null) }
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

    fun startSmoothGlide(targetIdx: Int, durationNanos: Long) {
        glideJob?.cancel()
        glideJob = scope.launch {
            isProgrammaticGlide = true
            try {
                smoothGlideToIndex(
                    listState = listState,
                    targetIndex = targetIdx,
                    durationNanos = durationNanos
                )
            } finally {
                isProgrammaticGlide = false
            }
        }
    }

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
                    glideJob?.cancel()
                    isProgrammaticGlide = false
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
                    glideJob?.cancel()
                    isProgrammaticGlide = false
                    activeDragCount++
                    pendingUserSnap = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    activeDragCount = (activeDragCount - 1).coerceAtLeast(0)
                }
            }
        }
    }

    // Reliable post-drag & idle lock watcher: locks whichever app sits in the target lock zone without self-cancelling
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress || activeDragCount > 0 }
            .distinctUntilChanged()
            .collect { busy ->
                if (!busy && !isProgrammaticGlide) {
                    if (pendingUserSnap) {
                        pendingUserSnap = false
                        val visible = listState.layoutInfo.visibleItemsInfo
                        val anchorItem = visible.firstOrNull { item ->
                            item.offset + item.size * 0.52f >= 0f
                        } ?: visible.lastOrNull()

                        if (anchorItem != null) {
                            val totalCount = latestApps.size + 2
                            val snappedIdx = anchorItem.index.coerceIn(0, (totalCount - 1).coerceAtLeast(0))
                            if (snappedIdx != latestTargetScrollIndex) {
                                touchLockedTargetIndex = snappedIdx
                            }
                            lockSelectionAtIndex(snappedIdx)
                            startSmoothGlide(snappedIdx, durationNanos = 310_000_000L)
                        }
                    } else if (latestTargetScrollIndex >= 0) {
                        val item = listState.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.index == latestTargetScrollIndex }
                        if (item == null || abs(item.offset) > 2) {
                            startSmoothGlide(latestTargetScrollIndex, durationNanos = 290_000_000L)
                        }
                    }
                }
            }
    }

    // Single race-free coordinator for menu switching and target locking
    var lastMenuId by remember { mutableStateOf(activeMenuId) }
    LaunchedEffect(activeMenuId, targetScrollIndex, apps.size) {
        val menuChanged = lastMenuId != activeMenuId
        lastMenuId = activeMenuId
        if (menuChanged) {
            glideJob?.cancel()
            pendingUserSnap = false
            touchLockedTargetIndex = -1
            isProgrammaticGlide = true
            try {
                val safeTarget = targetScrollIndex.coerceAtLeast(0)
                listState.scrollToItem(index = safeTarget, scrollOffset = 0)
                withFrameNanos { }
                val alignedItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == safeTarget }
                if (alignedItem != null && abs(alignedItem.offset) > 1) {
                    listState.scrollToItem(index = safeTarget, scrollOffset = 0)
                }
            } finally {
                isProgrammaticGlide = false
            }
            return@LaunchedEffect
        }

        if (targetScrollIndex < 0) return@LaunchedEffect
        pendingUserSnap = false
        if (touchLockedTargetIndex == targetScrollIndex) {
            touchLockedTargetIndex = -1
            return@LaunchedEffect
        }
        touchLockedTargetIndex = -1
        startSmoothGlide(targetScrollIndex, durationNanos = 350_000_000L)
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
        val startLockPadding = if (isPortraitLayout) 52.dp else 58.dp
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
                        fadeIn(tween(280, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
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
    // Smooth resize, ring fade in/out, and card content fade in/out on lock
    val animatedSize by animateDpAsState(
        targetValue = if (isFocused) focusedTileSize else unfocusedTileSize,
        animationSpec = tween(durationMillis = 280, easing = Ps5EaseOut),
        label = "ps5TileSize"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.58f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "ps5RingAlpha"
    )
    val highlightMix by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "ps5HighlightMix"
    )
    val contentFade by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0.78f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "ps5ContentFade"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0.93f,
        animationSpec = tween(durationMillis = 300, easing = Ps5EaseOut),
        label = "ps5IconScale"
    )

    // Selection light sweep from top-left to bottom-right with smooth sinusoidal fade in/out
    val selectionSheen = remember { Animatable(0f) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            selectionSheen.snapTo(0f)
            selectionSheen.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 860, easing = CubicBezierEasing(0.22f, 0.85f, 0.30f, 1.0f))
            )
        } else {
            selectionSheen.snapTo(0f)
        }
    }

    // Continuous C1-smooth slow perimeter cycle (6800ms, seamless wrap around all 4 sides)
    val idlePhase: Float
    if (ringAlpha > 0.02f) {
        val idleTransition = rememberInfiniteTransition(label = "ps5BorderIdle")
        val phase by idleTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "borderIdlePhase"
        )
        idlePhase = phase
    } else {
        idlePhase = 0f
    }

    val borderBreath = 0.78f + 0.22f * (0.5f - 0.5f * cos(2.0 * PI * idlePhase).toFloat())

    val outerRadius = if (isFocused) 18.dp else 13.dp
    val innerRadius = if (isFocused) 15.dp else 13.dp
    val ringGap = if (isFocused) 3.dp else 0.dp

    val topGlassAlpha = 0.07f + highlightMix * 0.11f
    val bottomGlassColor = Color(0xA60B0C10)

    val borderPath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Box(
        modifier = Modifier
            .size(animatedSize)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(outerRadius))
            .drawWithContent {
                drawContent()
                if (ringAlpha > 0.01f) {
                    drawPs5PerimeterBorder(
                        cornerRadiusPx = outerRadius.toPx(),
                        ringAlpha = ringAlpha,
                        borderBreath = borderBreath,
                        idlePhase = idlePhase,
                        borderPath = borderPath,
                        segmentPath = segmentPath,
                        pathMeasure = pathMeasure
                    )
                }
            }
            .padding(ringGap)
            .clip(RoundedCornerShape(innerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topGlassAlpha),
                        bottomGlassColor
                    )
                )
            )
            .then(
                if (ringAlpha < 0.9f) {
                    Modifier.border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.14f * (1f - highlightMix)),
                        shape = RoundedCornerShape(innerRadius)
                    )
                } else {
                    Modifier
                }
            )
            .drawWithContent {
                drawContent()
                val t = selectionSheen.value
                val envelope = sin(PI * t).toFloat().coerceIn(0f, 1f)
                if (isFocused && t in 0.005f..0.995f && envelope > 0.01f) {
                    val c = -0.30f + t * 1.60f
                    val bandX = size.width * 0.42f
                    val bandY = size.height * 0.42f
                    val sheenBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f * envelope),
                            Color.White.copy(alpha = 0.42f * envelope),
                            Color.White.copy(alpha = 0.14f * envelope),
                            Color.Transparent
                        ),
                        start = Offset(c * size.width - bandX, c * size.height - bandY),
                        end = Offset(c * size.width + bandX, c * size.height + bandY)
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
        Box(
            modifier = Modifier.graphicsLayer {
                alpha = contentFade
                scaleX = iconScale
                scaleY = iconScale
            },
            contentAlignment = Alignment.Center
        ) {
            AppIconImage(
                packageName = app.packageName,
                contentDescription = app.label,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                iconSize = animatedSize * (if (isFocused) 0.70f else 0.62f)
            )
        }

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
        animationSpec = tween(durationMillis = 280, easing = Ps5EaseOut),
        label = "ps5ActionTileSize"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.58f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "ps5ActionRingAlpha"
    )
    val contentFade by animateFloatAsState(
        targetValue = if (isFocused || highlighted) 1f else 0.78f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "ps5ActionContentFade"
    )

    val selectionSheen = remember { Animatable(0f) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            selectionSheen.snapTo(0f)
            selectionSheen.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 860, easing = CubicBezierEasing(0.22f, 0.85f, 0.30f, 1.0f))
            )
        } else {
            selectionSheen.snapTo(0f)
        }
    }

    val idlePhase: Float
    if (ringAlpha > 0.02f) {
        val idleTransition = rememberInfiniteTransition(label = "ps5ActionBorderIdle")
        val phase by idleTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "actionBorderIdlePhase"
        )
        idlePhase = phase
    } else {
        idlePhase = 0f
    }

    val borderBreath = 0.78f + 0.22f * (0.5f - 0.5f * cos(2.0 * PI * idlePhase).toFloat())
    val outerRadius = if (isFocused) 18.dp else 13.dp
    val innerRadius = if (isFocused) 15.dp else 13.dp
    val ringGap = if (isFocused) 3.dp else 0.dp

    val borderPath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Box(
        modifier = modifier
            .size(animatedSize)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(outerRadius))
            .drawWithContent {
                drawContent()
                if (ringAlpha > 0.01f) {
                    drawPs5PerimeterBorder(
                        cornerRadiusPx = outerRadius.toPx(),
                        ringAlpha = ringAlpha,
                        borderBreath = borderBreath,
                        idlePhase = idlePhase,
                        borderPath = borderPath,
                        segmentPath = segmentPath,
                        pathMeasure = pathMeasure
                    )
                }
            }
            .padding(ringGap)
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
                val t = selectionSheen.value
                val envelope = sin(PI * t).toFloat().coerceIn(0f, 1f)
                if (isFocused && t in 0.005f..0.995f && envelope > 0.01f) {
                    val c = -0.30f + t * 1.60f
                    val bandX = size.width * 0.42f
                    val bandY = size.height * 0.42f
                    val sheenBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f * envelope),
                            Color.White.copy(alpha = 0.38f * envelope),
                            Color.White.copy(alpha = 0.14f * envelope),
                            Color.Transparent
                        ),
                        start = Offset(c * size.width - bandX, c * size.height - bandY),
                        end = Offset(c * size.width + bandX, c * size.height + bandY)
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
            tint = (if (isFocused || highlighted) Color.White else ConsoleTextPrimary).copy(alpha = contentFade),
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
                    if (abs(delta) > 0.35f) {
                        scrollBy(delta)
                    }
                }
                fraction >= 1f
            }
            if (finished) break
        }

        // Wait one frame after glide ends so any simultaneous tile resize settles to pixel 0 lock
        withFrameNanos { }
        val finalItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
        if (finalItem != null && abs(finalItem.offset) > 1) {
            scrollBy(finalItem.offset.toFloat())
        }
    }
}

private fun DrawScope.drawPs5PerimeterBorder(
    cornerRadiusPx: Float,
    ringAlpha: Float,
    borderBreath: Float,
    idlePhase: Float,
    borderPath: Path,
    segmentPath: Path,
    pathMeasure: PathMeasure
) {
    val baseStrokePx = 2.dp.toPx()
    val halfStroke = baseStrokePx / 2f
    val topLeft = Offset(halfStroke, halfStroke)
    val rectSize = Size(size.width - baseStrokePx, size.height - baseStrokePx)
    val corner = CornerRadius(cornerRadiusPx, cornerRadiusPx)

    // Subtle frosted perimeter base so the traveling white edge beam stands out clearly
    drawRoundRect(
        color = Color.White.copy(alpha = 0.34f * borderBreath * ringAlpha),
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = baseStrokePx)
    )

    borderPath.reset()
    borderPath.addRoundRect(
        RoundRect(
            left = halfStroke,
            top = halfStroke,
            right = size.width - halfStroke,
            bottom = size.height - halfStroke,
            cornerRadius = corner
        )
    )
    pathMeasure.setPath(borderPath, true)
    val totalLen = pathMeasure.length
    if (totalLen <= 1f) return

    // Slow continuous light segment traveling smoothly around all 4 edges with bell-curve fade-in/out
    val arcLen = totalLen * 0.44f
    val slices = 18
    val sliceLen = arcLen / slices
    val headDistance = idlePhase * totalLen
    val coreStrokePx = 2.6.dp.toPx()
    val haloStrokePx = 4.6.dp.toPx()

    for (k in 0 until slices) {
        val sliceFraction = (k + 0.5f) / slices
        val fadeEnvelope = sin(PI * sliceFraction).toFloat().coerceIn(0f, 1f).pow(1.35f)
        if (fadeEnvelope <= 0.01f) continue

        val segStartRaw = headDistance + k * sliceLen
        val segStart = ((segStartRaw % totalLen) + totalLen) % totalLen
        val segEnd = segStart + sliceLen * 1.18f // Slight overlap eliminates subpixel gaps

        segmentPath.reset()
        if (segEnd <= totalLen) {
            pathMeasure.getSegment(segStart, segEnd, segmentPath, true)
        } else {
            pathMeasure.getSegment(segStart, totalLen, segmentPath, true)
            pathMeasure.getSegment(0f, segEnd - totalLen, segmentPath, true)
        }

        val alpha = (fadeEnvelope * borderBreath * ringAlpha).coerceIn(0f, 1f)
        drawPath(
            path = segmentPath,
            color = Color.White.copy(alpha = 0.30f * alpha),
            style = Stroke(width = haloStrokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = segmentPath,
            color = Color.White.copy(alpha = 0.98f * alpha),
            style = Stroke(width = coreStrokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

