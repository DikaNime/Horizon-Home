package com.example.ui.components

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
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledApp
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

/**
 * Compact monochrome translucent PS5-style system recent apps strip for the Home screen.
 * Surfaces real Android recent usage (when Usage Access is granted) alongside launcher recents.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsoleRecentAppsStrip(
    recentApps: List<InstalledApp>,
    hasUsageAccess: Boolean,
    isCompactHeight: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onRequestUsageAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (recentApps.isEmpty() && hasUsageAccess) return

    val chipHeight = if (isCompactHeight) 36.dp else 42.dp
    val iconSize = if (isCompactHeight) 22.dp else 26.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .padding(horizontal = 24.dp)
            .focusProperties { canFocus = false }
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 5.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = ConsoleTextSecondary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(R.string.recent_apps_title),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = ConsoleTextSecondary
            )
        }

        recentApps.forEach { app ->
            val (focusSource, isFocused) = rememberConsoleFocusInteraction()
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(chipHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isFocused) Color.White.copy(alpha = 0.22f)
                        else Color(0x880B0C0F)
                    )
                    .border(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = if (isFocused) Color.White else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .combinedClickable(
                        interactionSource = focusSource,
                        indication = LocalIndication.current,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) }
                    )
                    .testTag("recent_app_${app.packageName}"),
                contentAlignment = Alignment.Center
            ) {
                AppIconImage(
                    packageName = app.packageName,
                    contentDescription = app.label,
                    getCachedIcon = getCachedIcon,
                    loadIcon = loadIcon,
                    iconSize = iconSize
                )
            }
        }

        if (!hasUsageAccess) {
            val (permSource, permFocused) = rememberConsoleFocusInteraction()
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (permFocused) Color.White.copy(alpha = 0.24f)
                        else Color.White.copy(alpha = 0.09f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (permFocused) Color.White else Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable(
                        interactionSource = permSource,
                        indication = LocalIndication.current,
                        onClick = onRequestUsageAccess
                    )
                    .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 6.dp else 8.dp)
                    .testTag("recent_apps_enable_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = ConsoleTextPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = stringResource(
                        if (recentApps.isEmpty()) R.string.recent_apps_enable
                        else R.string.recent_apps_grant_short
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = ConsoleTextPrimary
                )
            }
        }
    }
}
