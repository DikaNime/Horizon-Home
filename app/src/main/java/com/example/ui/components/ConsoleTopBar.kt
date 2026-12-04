package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConsoleMenu
import com.example.model.SystemTelemetry
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleSuccess
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun ConsoleTopBar(
    menus: List<ConsoleMenu>,
    activeMenu: ConsoleMenu,
    telemetry: SystemTelemetry,
    isCompactHeight: Boolean,
    settingsFocusRequester: FocusRequester,
    onSelectMenu: (String) -> Unit,
    onLongPressCustomMenu: (ConsoleMenu) -> Unit,
    onAddManualMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .statusBarsPadding()
            .padding(
                horizontal = 24.dp,
                vertical = if (isCompactHeight) 4.dp else 8.dp
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Clean borderless PS5 tabs with smooth left/right edge fade when scrolled or clipped
        val tabsScrollState = rememberScrollState()
        Row(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val w = size.width
                    if (w > 8f && tabsScrollState.maxValue > 0) {
                        val leftFadeFactor = (tabsScrollState.value / 28f).coerceIn(0f, 1f)
                        val rightFadeFactor = ((tabsScrollState.maxValue - tabsScrollState.value) / 28f).coerceIn(0f, 1f)
                        if (leftFadeFactor > 0.01f || rightFadeFactor > 0.01f) {
                            val leftStop = (24.dp.toPx() / w).coerceIn(0.01f, 0.25f)
                            val rightStop = (1f - (28.dp.toPx() / w)).coerceIn(0.75f, 0.99f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.0f to Color.Black.copy(alpha = 1f - leftFadeFactor),
                                    leftStop to Color.Black,
                                    rightStop to Color.Black,
                                    1.0f to Color.Black.copy(alpha = 1f - rightFadeFactor)
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
                }
                .horizontalScroll(tabsScrollState)
                .focusProperties { canFocus = false },
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            menus.forEach { menu ->
                ConsoleMenuTabItem(
                    label = menu.title,
                    selected = menu.id == activeMenu.id,
                    onClick = { onSelectMenu(menu.id) },
                    onLongClick = if (!menu.isDefaultHome) {
                        { onLongPressCustomMenu(menu) }
                    } else null,
                    modifier = Modifier.testTag("menu_tab_${menu.id}")
                )
            }

            // Compact "+" only button (no "Menu" text)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .focusProperties { canFocus = false }
                    .clickable(onClick = onAddManualMenu)
                    .testTag("add_manual_menu_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.add_manual_menu),
                    tint = ConsoleIceCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Right: Gear Settings icon + Network + Battery + Clock
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (gearFocusSource, gearFocused) = rememberConsoleFocusInteraction()
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (gearFocused) Color.White
                        else Color.White.copy(alpha = 0.10f)
                    )
                    .then(
                        if (gearFocused) Modifier.border(1.5.dp, ConsoleIceCyan, CircleShape)
                        else Modifier
                    )
                    .focusRequester(settingsFocusRequester)
                    .clickable(
                        interactionSource = gearFocusSource,
                        indication = LocalIndication.current,
                        onClick = onOpenSettings
                    )
                    .testTag("top_settings_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = if (gearFocused) Color.Black else ConsoleTextPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }

            Icon(
                imageVector = when {
                    !telemetry.isOnline -> Icons.Rounded.WifiOff
                    telemetry.isWifi -> Icons.Rounded.Wifi
                    else -> Icons.Rounded.SignalCellularAlt
                },
                contentDescription = if (telemetry.isOnline) {
                    stringResource(R.string.cd_wifi_connected)
                } else {
                    stringResource(R.string.cd_wifi_offline)
                },
                tint = if (telemetry.isOnline) ConsoleTextPrimary else ConsoleTextSecondary,
                modifier = Modifier.size(14.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = if (telemetry.isCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryStd
                    },
                    contentDescription = stringResource(R.string.cd_battery),
                    tint = if (telemetry.isCharging) ConsoleSuccess else ConsoleTextPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${telemetry.batteryPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = ConsoleTextSecondary
                )
            }

            Text(
                text = telemetry.currentTimeText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = ConsoleTextPrimary
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleMenuTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val textColor by animateColorAsState(
        targetValue = if (selected) ConsoleTextPrimary else ConsoleTextSecondary.copy(alpha = 0.56f),
        animationSpec = tween(durationMillis = 160),
        label = "tabColor"
    )

    // Clean PS5 tab text without underline or border box; switched via L1/R1 on controller
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .focusProperties { canFocus = false }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
