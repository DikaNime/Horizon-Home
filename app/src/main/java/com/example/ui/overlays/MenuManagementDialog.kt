package com.example.ui.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConsoleMenu
import com.example.ui.theme.ConsoleError
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun AddManualMenuDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ConsoleSurfaceElevated,
        titleContentColor = ConsoleTextPrimary,
        textContentColor = ConsoleTextSecondary,
        title = {
            Text(
                text = stringResource(R.string.add_manual_menu),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Buat tab menu baru di bagian atas (misalnya: Game, Media, Kerja).",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 20) title = it },
                    placeholder = { Text("Nama menu…", color = ConsoleTextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ConsoleIceCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                        focusedTextColor = ConsoleTextPrimary,
                        unfocusedTextColor = ConsoleTextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_menu_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title.trim())
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ConsoleTextPrimary,
                    contentColor = ConsoleObsidian
                ),
                modifier = Modifier.testTag("confirm_add_menu_button")
            ) {
                Text("Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = ConsoleTextSecondary)
            }
        }
    )
}

@Composable
fun EditManualMenuDialog(
    menu: ConsoleMenu,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(menu.id) { mutableStateOf(menu.title) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ConsoleSurfaceElevated,
        titleContentColor = ConsoleTextPrimary,
        textContentColor = ConsoleTextSecondary,
        title = {
            Text(
                text = "Kelola Menu",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 20) title = it },
                    label = { Text("Nama Menu", color = ConsoleTextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ConsoleIceCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                        focusedTextColor = ConsoleTextPrimary,
                        unfocusedTextColor = ConsoleTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    }
                ) {
                    Text("Hapus", color = ConsoleError)
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onRename(title.trim())
                            onDismiss()
                        }
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ConsoleTextPrimary,
                        contentColor = ConsoleObsidian
                    )
                ) {
                    Text("Simpan")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = ConsoleTextSecondary)
            }
        }
    )
}
