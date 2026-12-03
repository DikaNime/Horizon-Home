package com.example.ui.overlays

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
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
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppCategory
import com.example.model.BackdropStyle
import com.example.model.InstalledApp
import com.example.model.LauncherSettings
import com.example.model.OrientationMode
import com.example.ui.components.rememberConsoleFocusInteraction
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun ConsoleSettingsOverlay(
    settings: LauncherSettings,
    hiddenCount: Int,
    onSelectOrientationMode: (OrientationMode) -> Unit,
    onSelectBackdropStyle: (BackdropStyle) -> Unit,
    onCustomWallpaperPicked: (String?) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onToggleShowNames: (Boolean) -> Unit,
    onClearHiddenApps: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onCustomWallpaperPicked(uri.toString())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ConsoleObsidian.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.action_settings),
                style = MaterialTheme.typography.headlineMedium,
                color = ConsoleTextPrimary
            )

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .testTag("settings_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = ConsoleTextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Screen Orientation Selector (Landscape / Auto / Portrait)
        Text(
            text = stringResource(R.string.orientation_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = ConsoleTextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val orientations = listOf(
                Triple(OrientationMode.LANDSCAPE, R.string.orientation_landscape, Icons.Rounded.StayCurrentLandscape),
                Triple(OrientationMode.AUTO, R.string.orientation_auto, Icons.Rounded.ScreenRotation),
                Triple(OrientationMode.PORTRAIT, R.string.orientation_portrait, Icons.Rounded.StayCurrentPortrait)
            )
            orientations.forEach { (mode, labelRes, icon) ->
                val selected = settings.orientationMode == mode
                val (focusSource, isFocused) = rememberConsoleFocusInteraction()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                isFocused -> ConsoleElectricBlue.copy(alpha = 0.36f)
                                selected -> ConsoleElectricBlue.copy(alpha = 0.28f)
                                else -> ConsoleSurfaceElevated.copy(alpha = 0.78f)
                            }
                        )
                        .border(
                            width = if (isFocused) 2.dp else 1.dp,
                            color = when {
                                isFocused -> Color.White
                                selected -> ConsoleIceCyan
                                else -> Color.White.copy(alpha = 0.14f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(
                            interactionSource = focusSource,
                            indication = LocalIndication.current
                        ) { onSelectOrientationMode(mode) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("settings_orientation_${mode.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected || isFocused) ConsoleIceCyan else ConsoleTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = ConsoleTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ConsoleIceCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = "Tema Latar Konsol",
            style = MaterialTheme.typography.titleMedium,
            color = ConsoleTextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val themes = listOf(
                BackdropStyle.HORIZON_BLUE to "Horizon Blue (Gelombang Konsol)",
                BackdropStyle.MEDIA_AURORA to "Media Aurora (Cyan & Violet)",
                BackdropStyle.PURE_OBSIDIAN to "Obsidian Minimalis"
            )
            themes.forEach { (style, title) ->
                val selected = settings.backdropStyle == style
                val (focusSource, isFocused) = rememberConsoleFocusInteraction()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                isFocused -> ConsoleElectricBlue.copy(alpha = 0.36f)
                                selected -> ConsoleElectricBlue.copy(alpha = 0.28f)
                                else -> ConsoleSurfaceElevated.copy(alpha = 0.78f)
                            }
                        )
                        .border(
                            width = if (isFocused) 2.dp else 1.dp,
                            color = when {
                                isFocused -> Color.White
                                selected -> ConsoleIceCyan
                                else -> Color.White.copy(alpha = 0.14f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(
                            interactionSource = focusSource,
                            indication = LocalIndication.current
                        ) { onSelectBackdropStyle(style) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ConsoleTextPrimary
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ConsoleIceCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (settings.backdropStyle == BackdropStyle.CUSTOM_PHOTO) {
                            ConsoleElectricBlue.copy(alpha = 0.28f)
                        } else {
                            ConsoleSurfaceElevated.copy(alpha = 0.78f)
                        }
                    )
                    .border(
                        1.dp,
                        if (settings.backdropStyle == BackdropStyle.CUSTOM_PHOTO) ConsoleIceCyan
                        else Color.White.copy(alpha = 0.14f),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("settings_pick_wallpaper"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = ConsoleIceCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Pilih Wallpaper dari Galeri",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ConsoleTextPrimary
                )
            }
        }

        Text(
            text = "Efek Visual & Tata Letak",
            style = MaterialTheme.typography.titleMedium,
            color = ConsoleTextPrimary
        )

        SettingSwitchRow(
            title = "Cahaya Aksen Dinamis",
            subtitle = "Latar berubah mengikuti warna ikon aplikasi terpilih",
            checked = settings.dynamicAccentGlow,
            onCheckedChange = onToggleDynamicGlow
        )

        SettingSwitchRow(
            title = "Tampilkan Nama di Rak",
            subtitle = "Label teks di bawah setiap kartu aplikasi",
            checked = settings.showAppNamesOnShelf,
            onCheckedChange = onToggleShowNames
        )

        if (hiddenCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ConsoleSurfaceElevated.copy(alpha = 0.80f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onClearHiddenApps)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = ConsoleIceCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Tampilkan $hiddenCount Aplikasi Tersembunyi",
                    style = MaterialTheme.typography.labelLarge,
                    color = ConsoleTextPrimary
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(ConsoleElectricBlue.copy(alpha = 0.25f))
                .border(1.dp, ConsoleIceCyan.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
                .clickable(onClick = onSetDefaultLauncher)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Home,
                contentDescription = null,
                tint = ConsoleIceCyan,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.action_set_default_launcher),
                style = MaterialTheme.typography.labelLarge,
                color = ConsoleTextPrimary
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isFocused) ConsoleElectricBlue.copy(alpha = 0.24f)
                else ConsoleSurfaceElevated.copy(alpha = 0.78f)
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = focusSource,
                indication = LocalIndication.current
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ConsoleTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = ConsoleTextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ConsoleObsidian,
                checkedTrackColor = ConsoleIceCyan
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppOptionsSheet(
    app: InstalledApp,
    activeMenuTitle: String,
    onToggleInMenu: () -> Unit,
    onTogglePin: () -> Unit,
    onSetCategory: (AppCategory) -> Unit,
    onToggleHide: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ConsoleSurfaceElevated,
        contentColor = ConsoleTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = ConsoleTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            OptionSheetRow(
                icon = if (app.isInActiveMenu) Icons.Rounded.RemoveCircleOutline else Icons.Rounded.AddCircleOutline,
                label = if (app.isInActiveMenu) {
                    "Hapus dari $activeMenuTitle"
                } else {
                    "Tambahkan ke $activeMenuTitle"
                },
                onClick = {
                    onToggleInMenu()
                    onDismiss()
                }
            )
            OptionSheetRow(
                icon = Icons.Rounded.PushPin,
                label = stringResource(
                    if (app.isPinned) R.string.unpin_from_front else R.string.pin_to_front
                ),
                onClick = {
                    onTogglePin()
                    onDismiss()
                }
            )
            OptionSheetRow(
                icon = Icons.Rounded.SportsEsports,
                label = stringResource(R.string.move_to_games),
                onClick = {
                    onSetCategory(AppCategory.GAME)
                    onDismiss()
                }
            )
            OptionSheetRow(
                icon = Icons.Rounded.Theaters,
                label = stringResource(R.string.move_to_media),
                onClick = {
                    onSetCategory(AppCategory.MEDIA)
                    onDismiss()
                }
            )
            OptionSheetRow(
                icon = Icons.Rounded.Apps,
                label = "Tandai sebagai Utilitas",
                onClick = {
                    onSetCategory(AppCategory.UTILITY)
                    onDismiss()
                }
            )
            OptionSheetRow(
                icon = Icons.Rounded.VisibilityOff,
                label = stringResource(
                    if (app.isHidden) R.string.unhide_app else R.string.hide_app
                ),
                onClick = {
                    onToggleHide()
                    onDismiss()
                }
            )
            OptionSheetRow(
                icon = Icons.Rounded.Info,
                label = stringResource(R.string.app_info),
                onClick = {
                    onOpenAppInfo()
                    onDismiss()
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun OptionSheetRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ConsoleIceCyan,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = ConsoleTextPrimary
        )
    }
}
