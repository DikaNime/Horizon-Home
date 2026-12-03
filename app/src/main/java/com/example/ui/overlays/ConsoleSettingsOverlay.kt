package com.example.ui.overlays

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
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
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import kotlin.math.roundToInt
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

private const val DONATION_EMAIL = "dikanimestudio@gmail.com"

@Composable
fun ConsoleSettingsOverlay(
    settings: LauncherSettings,
    hiddenCount: Int,
    onSelectOrientationMode: (OrientationMode) -> Unit,
    onSelectBackdropStyle: (BackdropStyle) -> Unit,
    onCustomWallpaperPicked: (String?) -> Unit,
    onTogglePs5Sound: (Boolean) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onPreviewSound: () -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onToggleShowNames: (Boolean) -> Unit,
    onClearHiddenApps: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var showDonationDialog by remember { mutableStateOf(false) }
    var copiedDonationEmail by remember { mutableStateOf(false) }

    BackHandler(onBack = {
        if (showDonationDialog) {
            showDonationDialog = false
        } else {
            onClose()
        }
    })

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCustomWallpaperPicked(uri.toString())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ConsoleObsidian.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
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

        // Audio & PS5 Console Sound Setting
        Text(
            text = stringResource(R.string.sound_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = ConsoleTextPrimary
        )

        SettingSwitchRow(
            title = stringResource(R.string.ps5_sound_title),
            subtitle = stringResource(R.string.ps5_sound_subtitle),
            checked = settings.ps5SoundEnabled,
            onCheckedChange = onTogglePs5Sound,
            modifier = Modifier.testTag("settings_ps5_sound_switch")
        )

        AnimatedVisibility(visible = settings.ps5SoundEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ConsoleSurfaceElevated.copy(alpha = 0.78f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = ConsoleIceCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.ps5_sound_volume_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = ConsoleTextPrimary
                        )
                    }
                    Text(
                        text = "${(settings.soundVolume * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ConsoleIceCyan
                    )
                }

                Slider(
                    value = settings.soundVolume,
                    onValueChange = onSoundVolumeChange,
                    onValueChangeFinished = onPreviewSound,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = ConsoleIceCyan,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_sound_volume_slider")
                )
            }
        }

        // Forced Portrait / Forced Landscape / Auto Orientation Selector
        Text(
            text = stringResource(R.string.orientation_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = ConsoleTextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val orientations = listOf(
                Triple(OrientationMode.LANDSCAPE, R.string.orientation_landscape, Icons.Rounded.StayCurrentLandscape),
                Triple(OrientationMode.PORTRAIT, R.string.orientation_portrait, Icons.Rounded.StayCurrentPortrait),
                Triple(OrientationMode.AUTO, R.string.orientation_auto, Icons.Rounded.ScreenRotation)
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

            SettingSwitchRow(
                title = stringResource(R.string.fullscreen_title),
                subtitle = stringResource(R.string.fullscreen_subtitle),
                checked = settings.fullscreenMode,
                onCheckedChange = onToggleFullscreen,
                modifier = Modifier.testTag("settings_fullscreen_switch")
            )
        }

        Text(
            text = "Tema Latar & Gambar Pribadi",
            style = MaterialTheme.typography.titleMedium,
            color = ConsoleTextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val themes = listOf(
                BackdropStyle.HORIZON_BLUE to "Horizon Blue (Gelombang Bersih)",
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

            val hasCustomPhoto = !settings.customWallpaperUri.isNullOrBlank() &&
                settings.backdropStyle == BackdropStyle.CUSTOM_PHOTO
            val (pickFocusSource, pickFocused) = rememberConsoleFocusInteraction()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            pickFocused -> ConsoleElectricBlue.copy(alpha = 0.36f)
                            hasCustomPhoto -> ConsoleElectricBlue.copy(alpha = 0.28f)
                            else -> ConsoleSurfaceElevated.copy(alpha = 0.78f)
                        }
                    )
                    .border(
                        width = if (pickFocused) 2.dp else 1.dp,
                        color = when {
                            pickFocused -> Color.White
                            hasCustomPhoto -> ConsoleIceCyan
                            else -> Color.White.copy(alpha = 0.14f)
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(
                        interactionSource = pickFocusSource,
                        indication = LocalIndication.current
                    ) {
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
                    text = stringResource(
                        if (hasCustomPhoto) R.string.custom_wallpaper_change else R.string.custom_wallpaper_pick
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ConsoleTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (hasCustomPhoto) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ConsoleIceCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (!settings.customWallpaperUri.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ConsoleSurfaceElevated.copy(alpha = 0.65f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .clickable { onCustomWallpaperPicked(null) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("settings_clear_wallpaper"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = ConsoleTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.custom_wallpaper_reset),
                        style = MaterialTheme.typography.labelLarge,
                        color = ConsoleTextSecondary
                    )
                }
            }
        }

        Text(
            text = "Tampilan Rak & Aksen",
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

        Text(
            text = stringResource(R.string.donation_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = ConsoleTextPrimary
        )

        val (donationFocusSource, donationFocused) = rememberConsoleFocusInteraction()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (donationFocused) ConsoleElectricBlue.copy(alpha = 0.34f)
                    else ConsoleSurfaceElevated.copy(alpha = 0.84f)
                )
                .border(
                    width = if (donationFocused) 2.dp else 1.dp,
                    color = if (donationFocused) Color.White else ConsoleIceCyan.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable(
                    interactionSource = donationFocusSource,
                    indication = LocalIndication.current
                ) {
                    copiedDonationEmail = false
                    showDonationDialog = true
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("settings_donation_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF6B8B),
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.donation_button_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = ConsoleTextPrimary
                )
                Text(
                    text = stringResource(R.string.donation_button_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ConsoleTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showDonationDialog) {
        AlertDialog(
            onDismissRequest = { showDonationDialog = false },
            containerColor = ConsoleSurfaceElevated,
            titleContentColor = ConsoleTextPrimary,
            textContentColor = ConsoleTextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.donation_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.donation_dialog_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ConsoleTextSecondary
                    )

                    Text(
                        text = DONATION_EMAIL,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ConsoleIceCyan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ConsoleObsidian.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )

                    if (copiedDonationEmail) {
                        Text(
                            text = stringResource(R.string.donation_copied_toast),
                            style = MaterialTheme.typography.labelMedium,
                            color = ConsoleIceCyan
                        )
                    }

                    OptionSheetRow(
                        icon = Icons.Rounded.ContentCopy,
                        label = stringResource(R.string.donation_copy_email),
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Donation Email", DONATION_EMAIL))
                            copiedDonationEmail = true
                        }
                    )

                    OptionSheetRow(
                        icon = Icons.Rounded.Email,
                        label = stringResource(R.string.donation_send_email),
                        onClick = {
                            val emailIntent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.parse("mailto:$DONATION_EMAIL?subject=${Uri.encode("Donasi Horizon Home")}")
                            )
                            runCatching { context.startActivity(emailIntent) }
                        }
                    )

                    OptionSheetRow(
                        icon = Icons.Rounded.Share,
                        label = stringResource(R.string.donation_share_app),
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Coba Horizon Home — Launcher Android modern bergaya PS5 dengan dukungan kontroler!"
                                )
                            }
                            runCatching { context.startActivity(Intent.createChooser(shareIntent, null)) }
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDonationDialog = false }) {
                    Text(
                        text = stringResource(R.string.cd_close),
                        color = ConsoleIceCyan
                    )
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    Row(
        modifier = modifier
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
