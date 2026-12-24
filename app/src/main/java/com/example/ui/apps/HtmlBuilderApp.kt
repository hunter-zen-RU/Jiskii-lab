package com.example.ui.apps

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CustomHtmlApp
import com.example.model.AvailableIconKeys
import com.example.model.HtmlTemplates
import com.example.ui.components.AppIconBadge
import com.example.ui.components.resolveIconVector
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.LocalJiskiiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun HtmlBuilderApp(
    viewModel: JiskiiViewModel,
    isDesktopMode: Boolean,
) {
    val context = LocalContext.current
    val shell = LocalJiskiiColors.current
    val editingId by viewModel.editingHtmlAppId.collectAsStateWithLifecycle()

    var currentId by remember { mutableLongStateOf(0L) }
    var appName by remember { mutableStateOf("My WebApp") }
    var appDesc by remember { mutableStateOf("Custom HTML5 tool") }
    var iconKey by remember { mutableStateOf("rocket") }
    var accentHex by remember { mutableLongStateOf(0xFF00D2FF) }
    var showOnHome by remember { mutableStateOf(true) }
    var pinToDock by remember { mutableStateOf(true) }
    var htmlCode by remember { mutableStateOf(HtmlTemplates.starterTemplates.first().html) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Code, 1 = Preview, 2 = Style

    LaunchedEffect(editingId) {
        val targetId = editingId
        if (targetId != null) {
            val loaded = viewModel.container.repository.getHtmlApp(targetId)
            if (loaded != null) {
                currentId = loaded.id
                appName = loaded.name
                appDesc = loaded.description
                iconKey = loaded.iconKey
                accentHex = loaded.accentHex
                showOnHome = loaded.showOnDesktop
                htmlCode = loaded.htmlContent
            }
            viewModel.clearEditingHtmlAppId()
        }
    }

    val htmlPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                if (txt.isNotBlank()) {
                    htmlCode = txt
                    viewModel.showToast("Loaded HTML file")
                }
            }
        }
    }

    val accentPalette = listOf(0xFF00D2FF, 0xFF10B981, 0xFF3B82F6, 0xFFA855F7, 0xFFF59E0B, 0xFFF43F5E)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
    ) {
        // Top studio header with live badge preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconBadge(iconKey = iconKey, accentHex = accentHex, size = 40.dp, isCustomHtml = true)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("HTML-to-App Studio", style = MaterialTheme.typography.titleMedium)
                Text("Deploy to Desktop & Portrait Home", style = MaterialTheme.typography.labelSmall, color = shell.accent)
            }
            OutlinedButton(onClick = { htmlPicker.launch(arrayOf("text/html", "text/plain")) }) {
                Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import")
            }
        }

        Spacer(Modifier.height(8.dp))

        // Studio tabs
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = activeTab == 0, onClick = { activeTab = 0 }, label = { Text("Code") })
            FilterChip(selected = activeTab == 1, onClick = { activeTab = 1 }, label = { Text("Live Preview") })
            FilterChip(selected = activeTab == 2, onClick = { activeTab = 2 }, label = { Text("Icon & Meta") })
        }

        Spacer(Modifier.height(6.dp))

        when (activeTab) {
            0 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HtmlTemplates.starterTemplates.forEach { tpl ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(tpl.accentHex).copy(alpha = 0.18f))
                                .border(1.dp, Color(tpl.accentHex).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .clickable {
                                    appName = tpl.name
                                    appDesc = tpl.description
                                    iconKey = tpl.iconKey
                                    accentHex = tpl.accentHex
                                    htmlCode = tpl.html
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(tpl.name, style = MaterialTheme.typography.labelSmall, color = Color(tpl.accentHex))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = htmlCode,
                    onValueChange = { htmlCode = it },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    label = { Text("index.html (HTML / CSS / JS)") },
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("html_code_input"),
                )
            }
            1 -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, shell.glassBorder, RoundedCornerShape(14.dp)),
                ) {
                    HtmlRunnerApp(htmlContent = htmlCode, onToast = { viewModel.showToast(it) })
                }
            }
            2 -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = appName,
                        onValueChange = { appName = it },
                        label = { Text("Launcher App Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("html_app_name_input"),
                    )
                    OutlinedTextField(
                        value = appDesc,
                        onValueChange = { appDesc = it },
                        label = { Text("Subtitle / Description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Badge Accent", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        accentPalette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (accentHex == hex) 3.dp else 1.dp,
                                        color = if (accentHex == hex) Color.White else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .clickable { accentHex = hex },
                            )
                        }
                    }
                    Text("Launcher Icon", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AvailableIconKeys.forEach { (key, label) ->
                            val sel = iconKey == key
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) Color(accentHex).copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, if (sel) Color(accentHex) else Color.Transparent, RoundedCornerShape(12.dp))
                                    .clickable { iconKey = key }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(resolveIconVector(key), label, tint = if (sel) Color(accentHex) else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Display icon on Home Screen (Desktop & Portrait)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = showOnHome, onCheckedChange = { showOnHome = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Pin to bottom Dock", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = pinToDock, onCheckedChange = { pinToDock = it })
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { activeTab = 1 },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Preview")
            }
            Button(
                onClick = {
                    val safeName = appName.trim().ifBlank { "WebApp" }
                    viewModel.saveCustomHtmlApp(
                        app = CustomHtmlApp(
                            id = currentId,
                            name = safeName,
                            description = appDesc.trim().ifBlank { "HTML5 App" },
                            htmlContent = htmlCode,
                            iconKey = iconKey,
                            accentHex = accentHex,
                            showOnDesktop = showOnHome,
                        ),
                        pinToDock = pinToDock,
                        openAfterSave = true,
                        isDesktopMode = isDesktopMode,
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = shell.accent, contentColor = Color(0xFF061018)),
                modifier = Modifier.weight(1.4f).testTag("html_compile_button"),
            ) {
                Icon(Icons.Rounded.RocketLaunch, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (currentId == 0L) "Build & Pin App" else "Update App")
            }
        }
    }
}
