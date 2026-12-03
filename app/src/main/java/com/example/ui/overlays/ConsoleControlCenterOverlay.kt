package com.example.ui.overlays

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OrientationMode
import com.example.model.SystemTelemetry
import com.example.ui.components.rememberConsoleFocusInteraction
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSuccess
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun ConsoleControlCenterOverlay(
    telemetry: SystemTelemetry,
    totalAppsCount: Int,
    orientationMode: OrientationMode,
    onToggleLandscapeMode: () -> Unit,
    onOpenSystemSetting: (String) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val orientationLabel = when (orientationMode) {
        OrientationMode.LANDSCAPE -> "Mode Layar: Landscape (Ketuk untuk Otomatis)"
        OrientationMode.AUTO -> "Mode Layar: Otomatis (Ketuk untuk Landscape)"
        OrientationMode.PORTRAIT -> "Mode Layar: Portrait (Ketuk untuk Landscape)"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ConsoleObsidian.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.action_control_center),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ConsoleTextPrimary
                )
                Text(
                    text = "${telemetry.currentDateText} • ${telemetry.currentTimeText}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ConsoleTextSecondary
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .testTag("control_center_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = ConsoleTextPrimary
                )
            }
        }

        // Telemetry Cards (Battery + Network)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ControlInfoCard(
                icon = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                iconTint = if (telemetry.isCharging) ConsoleSuccess else ConsoleIceCyan,
                title = "Daya & Baterai",
                subtitle = if (telemetry.isCharging) "${telemetry.batteryPercent}% • Mengisi" else "${telemetry.batteryPercent}% • Normal",
                modifier = Modifier.weight(1f)
            )
            ControlInfoCard(
                icon = if (telemetry.isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                iconTint = if (telemetry.isOnline) ConsoleIceCyan else ConsoleTextSecondary,
                title = "Jaringan",
                subtitle = when {
                    !telemetry.isOnline -> "Offline"
                    telemetry.isWifi -> "Wi-Fi Aktif"
                    else -> "Data Seluler"
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Quick System Settings Tiles
        Text(
            text = "Pintasan Sistem",
            style = MaterialTheme.typography.titleMedium,
            color = ConsoleTextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickTileButton(
                icon = Icons.Rounded.Wifi,
                label = "Wi-Fi",
                onClick = { onOpenSystemSetting(Settings.ACTION_WIFI_SETTINGS) },
                modifier = Modifier.weight(1f)
            )
            QuickTileButton(
                icon = Icons.Rounded.Bluetooth,
                label = "Bluetooth",
                onClick = { onOpenSystemSetting(Settings.ACTION_BLUETOOTH_SETTINGS) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickTileButton(
                icon = Icons.Rounded.Brightness6,
                label = "Tampilan",
                onClick = { onOpenSystemSetting(Settings.ACTION_DISPLAY_SETTINGS) },
                modifier = Modifier.weight(1f)
            )
            QuickTileButton(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                label = "Suara",
                onClick = { onOpenSystemSetting(Settings.ACTION_SOUND_SETTINGS) },
                modifier = Modifier.weight(1f)
            )
        }

        QuickTileButton(
            icon = Icons.Rounded.StayCurrentLandscape,
            label = orientationLabel,
            highlighted = orientationMode == OrientationMode.LANDSCAPE,
            onClick = onToggleLandscapeMode,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("control_center_orientation_toggle")
        )

        QuickTileButton(
            icon = Icons.Rounded.Home,
            label = if (telemetry.isDefaultLauncher) {
                "Horizon Home sudah menjadi Launcher Utama ($totalAppsCount aplikasi)"
            } else {
                stringResource(R.string.action_set_default_launcher)
            },
            highlighted = !telemetry.isDefaultLauncher,
            onClick = onSetDefaultLauncher,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("control_center_default_launcher")
        )

        QuickTileButton(
            icon = Icons.Rounded.Settings,
            label = "Buka Pengaturan Android",
            onClick = { onOpenSystemSetting(Settings.ACTION_SETTINGS) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
private fun ControlInfoCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ConsoleSurfaceElevated.copy(alpha = 0.82f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = ConsoleTextSecondary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = ConsoleTextPrimary
        )
    }
}

@Composable
private fun QuickTileButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isFocused -> ConsoleElectricBlue.copy(alpha = 0.38f)
                    highlighted -> ConsoleElectricBlue.copy(alpha = 0.30f)
                    else -> ConsoleSurfaceElevated.copy(alpha = 0.78f)
                }
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = when {
                    isFocused -> Color.White
                    highlighted -> ConsoleIceCyan.copy(alpha = 0.6f)
                    else -> Color.White.copy(alpha = 0.14f)
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = focusSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) ConsoleIceCyan else ConsoleTextPrimary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = ConsoleTextPrimary
        )
    }
}
