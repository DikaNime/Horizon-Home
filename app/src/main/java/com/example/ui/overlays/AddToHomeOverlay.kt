package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledApp
import com.example.ui.components.AppIconImage
import com.example.ui.components.rememberConsoleFocusInteraction
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSuccess
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun AddToHomeOverlay(
    activeMenuTitle: String,
    allApps: List<InstalledApp>,
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap?,
    onToggleAppInMenu: (InstalledApp) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var filterText by remember { mutableStateOf("") }
    val candidates = remember(allApps, filterText) {
        val q = filterText.trim()
        allApps
            .filterNot { it.isHidden }
            .filter {
                q.isEmpty() || it.label.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<InstalledApp> { it.isInActiveMenu }
                    .thenBy { it.label.lowercase() }
            )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ConsoleObsidian.copy(alpha = 0.95f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.add_app_to_home),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ConsoleTextPrimary
                )
                Text(
                    text = "Pilih aplikasi untuk menu $activeMenuTitle",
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
                    .testTag("add_to_home_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = ConsoleTextPrimary
                )
            }
        }

        OutlinedTextField(
            value = filterText,
            onValueChange = { filterText = it },
            placeholder = {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    color = ConsoleTextSecondary
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = ConsoleIceCyan
                )
            },
            trailingIcon = {
                if (filterText.isNotEmpty()) {
                    IconButton(onClick = { filterText = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = ConsoleTextSecondary
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ConsoleIceCyan,
                unfocusedBorderColor = Color.White.copy(alpha = 0.20f),
                focusedTextColor = ConsoleTextPrimary,
                unfocusedTextColor = ConsoleTextPrimary,
                focusedContainerColor = ConsoleSurfaceElevated.copy(alpha = 0.85f),
                unfocusedContainerColor = ConsoleSurfaceElevated.copy(alpha = 0.72f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .testTag("add_to_home_search_input")
        )

        if (candidates.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.empty_search),
                    style = MaterialTheme.typography.titleMedium,
                    color = ConsoleTextSecondary
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 200.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = candidates,
                    key = { it.packageName },
                    contentType = { "pick_app" }
                ) { app ->
                    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isFocused -> ConsoleElectricBlue.copy(alpha = 0.36f)
                                    app.isInActiveMenu -> ConsoleElectricBlue.copy(alpha = 0.26f)
                                    else -> ConsoleSurfaceElevated.copy(alpha = 0.78f)
                                }
                            )
                            .border(
                                width = if (isFocused) 2.dp else 1.dp,
                                color = when {
                                    isFocused -> Color.White
                                    app.isInActiveMenu -> ConsoleIceCyan
                                    else -> Color.White.copy(alpha = 0.12f)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(
                                interactionSource = focusSource,
                                indication = LocalIndication.current
                            ) { onToggleAppInMenu(app) }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("pick_home_app_${app.packageName}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconImage(
                            packageName = app.packageName,
                            contentDescription = app.label,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            iconSize = 36.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ConsoleTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (app.isInActiveMenu) "Ada di $activeMenuTitle" else "Ketuk untuk tambah",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (app.isInActiveMenu) ConsoleIceCyan else ConsoleTextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (app.isInActiveMenu) ConsoleSuccess.copy(alpha = 0.24f)
                                    else Color.White.copy(alpha = 0.12f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (app.isInActiveMenu) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = if (app.isInActiveMenu) ConsoleSuccess else ConsoleTextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
