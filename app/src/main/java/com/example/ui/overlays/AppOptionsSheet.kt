package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppCategory
import com.example.model.InstalledApp
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary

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

            OverlaySheetActionRow(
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
            OverlaySheetActionRow(
                icon = Icons.Rounded.PushPin,
                label = stringResource(
                    if (app.isPinned) R.string.unpin_from_front else R.string.pin_to_front
                ),
                onClick = {
                    onTogglePin()
                    onDismiss()
                }
            )
            OverlaySheetActionRow(
                icon = Icons.Rounded.SportsEsports,
                label = stringResource(R.string.move_to_games),
                onClick = {
                    onSetCategory(AppCategory.GAME)
                    onDismiss()
                }
            )
            OverlaySheetActionRow(
                icon = Icons.Rounded.Theaters,
                label = stringResource(R.string.move_to_media),
                onClick = {
                    onSetCategory(AppCategory.MEDIA)
                    onDismiss()
                }
            )
            OverlaySheetActionRow(
                icon = Icons.Rounded.Apps,
                label = "Tandai sebagai Utilitas",
                onClick = {
                    onSetCategory(AppCategory.UTILITY)
                    onDismiss()
                }
            )
            OverlaySheetActionRow(
                icon = Icons.Rounded.VisibilityOff,
                label = stringResource(
                    if (app.isHidden) R.string.unhide_app else R.string.hide_app
                ),
                onClick = {
                    onToggleHide()
                    onDismiss()
                }
            )
            OverlaySheetActionRow(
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
internal fun OverlaySheetActionRow(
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
