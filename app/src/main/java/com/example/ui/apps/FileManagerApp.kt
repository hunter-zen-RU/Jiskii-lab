package com.example.ui.apps

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FsEntry
import com.example.data.CustomHtmlApp
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.LocalJiskiiColors
import com.example.ui.theme.MonoFontFamily
import java.io.File

@Composable
fun FileManagerApp(
    viewModel: JiskiiViewModel,
    isDesktopMode: Boolean,
) {
    val context = LocalContext.current
    val shell = LocalJiskiiColors.current
    val fs = viewModel.container.workspaceFs

    var currentDir by remember { mutableStateOf(fs.rootDir) }
    var refreshKey by remember { mutableStateOf(0) }
    var editingFile by remember { mutableStateOf<File?>(null) }
    var editorContent by remember { mutableStateOf("") }
    var showNewDialog by remember { mutableStateOf<String?>(null) } // "dir" or "file"
    var newEntryName by remember { mutableStateOf("") }

    val entries = remember(currentDir, refreshKey) { fs.listEntries(currentDir) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                var displayName = "imported_${System.currentTimeMillis()}.txt"
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) displayName = c.getString(idx) ?: displayName
                }
                val bytes = context.contentResolver.openInputStream(uri)?.readBytes() ?: return@runCatching
                File(currentDir, displayName).writeBytes(bytes)
                refreshKey++
                viewModel.showToast("Imported $displayName")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    val parent = currentDir.parentFile
                    if (editingFile != null) {
                        editingFile = null
                    } else if (parent != null && parent.canonicalPath.startsWith(fs.rootDir.canonicalPath)) {
                        currentDir = parent
                    }
                },
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Go up")
            }
            Text(
                text = if (editingFile != null) editingFile!!.name else fs.toVirtualPath(currentDir),
                style = MaterialTheme.typography.labelMedium,
                color = shell.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (editingFile != null) {
                if (editingFile!!.name.endsWith(".html", ignoreCase = true)) {
                    IconButton(
                        onClick = {
                            val f = editingFile!!
                            viewModel.saveCustomHtmlApp(
                                app = CustomHtmlApp(
                                    name = f.nameWithoutExtension.take(18),
                                    description = "Imported from jiskii_fs",
                                    htmlContent = editorContent,
                                    iconKey = "code",
                                    accentHex = 0xFF00D2FF,
                                ),
                                pinToDock = true,
                                openAfterSave = true,
                                isDesktopMode = isDesktopMode,
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.Code, "Compile HTML to App", tint = shell.accent)
                    }
                }
                IconButton(
                    onClick = {
                        editingFile?.writeText(editorContent)
                        refreshKey++
                        viewModel.showToast("Saved ${editingFile?.name}")
                    },
                ) {
                    Icon(Icons.Rounded.Save, "Save file", tint = shell.terminalGreen)
                }
            } else {
                IconButton(onClick = { showNewDialog = "dir"; newEntryName = "" }) {
                    Icon(Icons.Rounded.CreateNewFolder, "New folder")
                }
                IconButton(onClick = { showNewDialog = "file"; newEntryName = "" }) {
                    Icon(Icons.Rounded.NoteAdd, "New file")
                }
                IconButton(onClick = { importLauncher.launch(arrayOf("text/*", "text/html", "application/json", "*/*")) }) {
                    Icon(Icons.Rounded.UploadFile, "Import file")
                }
            }
        }

        if (editingFile != null) {
            OutlinedTextField(
                value = editorContent,
                onValueChange = { editorContent = it },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                modifier = Modifier.fillMaxSize().padding(10.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(entries, key = { it.file.absolutePath }) { item: FsEntry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .border(1.dp, shell.glassBorder.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable {
                                if (item.isDirectory) {
                                    currentDir = item.file
                                } else {
                                    editingFile = item.file
                                    editorContent = runCatching { item.file.readText().take(24000) }.getOrDefault("[Binary file]")
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (item.isDirectory) Icons.Rounded.Folder else if (item.name.endsWith(".html")) Icons.Rounded.Code else Icons.Rounded.Description,
                            contentDescription = null,
                            tint = when {
                                item.isDirectory -> Color(0xFFF59E0B)
                                item.name.endsWith(".html") -> shell.accent
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (item.isDirectory) "Directory" else "${item.sizeBytes} bytes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (fs.deleteEntry(item.file)) {
                                    refreshKey++
                                    viewModel.showToast("Deleted ${item.name}")
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete ${item.name}", tint = Color(0xFFF43F5E), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog != null) {
        val isDir = showNewDialog == "dir"
        AlertDialog(
            onDismissRequest = { showNewDialog = null },
            title = { Text(if (isDir) "New Folder" else "New File") },
            text = {
                OutlinedTextField(
                    value = newEntryName,
                    onValueChange = { newEntryName = it },
                    placeholder = { Text(if (isDir) "folder_name" else "script.html") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newEntryName.isNotBlank()) {
                            if (isDir) fs.createDirectory(currentDir, newEntryName)
                            else fs.writeTextFile(currentDir, newEntryName, "")
                            refreshKey++
                        }
                        showNewDialog = null
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = null }) { Text("Cancel") }
            },
        )
    }
}
