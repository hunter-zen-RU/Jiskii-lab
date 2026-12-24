package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.model.AppSource
import com.example.model.LauncherAppEntry
import com.example.ui.theme.LocalJiskiiColors
import com.example.ui.theme.MonoFontFamily

@Immutable
data class PaletteEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconKey: String,
    val accentHex: Long,
    val badge: String,
    val packageName: String? = null,
    val isCustomHtml: Boolean = false,
    val onExecute: () -> Unit,
)

@Composable
fun CommandPaletteOverlay(
    visible: Boolean,
    apps: List<LauncherAppEntry>,
    systemCommands: List<PaletteEntry>,
    onSelectApp: (LauncherAppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val shell = LocalJiskiiColors.current
    var query by remember { mutableStateOf("") }

    val entries = remember(query, apps, systemCommands) {
        val raw = query.trim()
        val onlyCmds = raw.startsWith(">")
        val onlyWs = raw.startsWith("ws:", ignoreCase = true)
        val term = when {
            onlyCmds -> raw.removePrefix(">").trim()
            onlyWs -> raw.substringAfter(":").trim()
            else -> raw
        }

        val cmdMatches = if (onlyWs) {
            systemCommands.filter { it.badge == "WS" && (term.isEmpty() || it.title.contains(term, true)) }
        } else {
            systemCommands.filter { term.isEmpty() || it.title.contains(term, true) || it.subtitle.contains(term, true) }
        }

        val appMatches = if (onlyCmds || onlyWs) emptyList() else {
            apps.filter {
                term.isEmpty() ||
                    it.title.contains(term, true) ||
                    it.subtitle.contains(term, true) ||
                    fuzzyMatch(it.title, term)
            }.map { a ->
                PaletteEntry(
                    id = a.id,
                    title = a.title,
                    subtitle = a.subtitle,
                    iconKey = a.iconKey,
                    accentHex = a.accentHex,
                    badge = when (a.source) {
                        AppSource.BUILTIN -> "SYS"
                        AppSource.CUSTOM_HTML -> "HTML"
                        AppSource.ANDROID_APP -> "APP"
                    },
                    packageName = a.packageName,
                    isCustomHtml = a.source == AppSource.CUSTOM_HTML,
                    onExecute = { onSelectApp(a) },
                )
            }
        }
        (cmdMatches + appMatches).take(30)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.96f),
        exit = fadeOut() + scaleOut(targetScale = 0.96f),
        modifier = Modifier.zIndex(9500f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 48.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(410.dp)
                    .clickable(enabled = false) {}
                    .testTag("command_palette_surface"),
                shape = RoundedCornerShape(22.dp),
                color = shell.windowSurface.copy(alpha = 0.97f),
                border = androidx.compose.foundation.BorderStroke(1.dp, shell.accent.copy(alpha = 0.7f)),
                shadowElevation = 24.dp,
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Jump to app, >command, or ws:workspace...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = shell.accent) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("command_palette_input"),
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, "Close command palette")
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "TIPS:  > tile   > shade   > overlay   ws:dev   ws:sec   ws:web   (Ctrl+Space)",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(color = shell.glassBorder.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 8.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(entries, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        query = ""
                                        onDismiss()
                                        item.onExecute()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppIconBadge(
                                    iconKey = item.iconKey,
                                    accentHex = item.accentHex,
                                    size = 34.dp,
                                    isCustomHtml = item.isCustomHtml,
                                    packageName = item.packageName,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = item.badge,
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = shell.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(shell.accent.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun fuzzyMatch(text: String, query: String): Boolean {
    if (query.isEmpty()) return true
    var qi = 0
    val lowerText = text.lowercase()
    val lowerQuery = query.lowercase()
    for (ch in lowerText) {
        if (ch == lowerQuery[qi]) {
            qi++
            if (qi == lowerQuery.length) return true
        }
    }
    return false
}
