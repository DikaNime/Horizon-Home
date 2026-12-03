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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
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
    firstTabFocusRequester: FocusRequester,
    onSelectMenu: (String) -> Unit,
    onLongPressCustomMenu: (ConsoleMenu) -> Unit,
    onAddManualMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                horizontal = 18.dp,
                vertical = if (isCompactHeight) 4.dp else 8.dp
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Clean PS5-style typography tabs (Home + custom menus + subtle + Menu)
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            menus.forEachIndexed { index, menu ->
                ConsoleMenuTabItem(
                    label = menu.title,
                    selected = menu.id == activeMenu.id,
                    onClick = { onSelectMenu(menu.id) },
                    onLongClick = if (!menu.isDefaultHome) {
                        { onLongPressCustomMenu(menu) }
                    } else null,
                    modifier = Modifier
                        .then(
                            if (index == 0) Modifier.focusRequester(firstTabFocusRequester) else Modifier
                        )
                        .testTag("menu_tab_${menu.id}")
                )
            }

            val (addFocusSource, addFocused) = rememberConsoleFocusInteraction()
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (addFocused) Color.White.copy(alpha = 0.22f)
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .border(
                        width = if (addFocused) 1.5.dp else 1.dp,
                        color = if (addFocused) ConsoleIceCyan else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable(
                        interactionSource = addFocusSource,
                        indication = LocalIndication.current,
                        onClick = onAddManualMenu
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .testTag("add_manual_menu_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.add_manual_menu),
                    tint = ConsoleIceCyan,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = stringResource(R.string.add_manual_menu_short),
                    style = MaterialTheme.typography.labelSmall,
                    color = ConsoleTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Right: PS5-style Settings Gear Icon + Wi-Fi + Battery + Clock (Control Center removed)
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
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    val textColor by animateColorAsState(
        targetValue = if (selected || isFocused) ConsoleTextPrimary else ConsoleTextSecondary.copy(alpha = 0.62f),
        animationSpec = tween(durationMillis = 120),
        label = "tabColor"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (isFocused) Modifier.border(1.5.dp, ConsoleIceCyan, RoundedCornerShape(8.dp))
                else Modifier
            )
            .combinedClickable(
                interactionSource = focusSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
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
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 16.dp else 0.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(if (selected) ConsoleTextPrimary else Color.Transparent)
        )
    }
}
