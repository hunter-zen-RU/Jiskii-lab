package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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

@Composable
fun SplitAppPickerOverlay(
    visible: Boolean,
    apps: List<LauncherAppEntry>,
    isDesktopMode: Boolean,
    onSelect: (LauncherAppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val shell = LocalJiskiiColors.current
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0 = All, 1 = jiskii, 2 = Phone

    val filtered = remember(apps, query, filterTab) {
        apps.filter { app ->
            val matchSource = when (filterTab) {
                1 -> app.source != AppSource.ANDROID_APP
                2 -> app.source == AppSource.ANDROID_APP
                else -> true
            }
            val matchQuery = query.isBlank() ||
                app.title.contains(query, ignoreCase = true) ||
                app.subtitle.contains(query, ignoreCase = true)
            matchSource && matchQuery
        }.sortedWith(
            compareBy<LauncherAppEntry> {
                if (it.source == AppSource.ANDROID_APP) 1 else 0
            }.thenBy { it.title.lowercase() }
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.zIndex(9200f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 72.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(spring()) { it / 2 } + fadeIn(),
                exit = slideOutVertically(spring()) { it / 2 } + fadeOut(),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .height(380.dp)
                        .clickable(enabled = false) {}
                        .testTag("split_picker_sheet"),
                    shape = RoundedCornerShape(22.dp),
                    color = shell.windowSurface.copy(alpha = 0.97f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, shell.accent.copy(alpha = 0.65f)),
                    shadowElevation = 20.dp,
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Splitscreen, null, tint = shell.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Choose App to Split", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (isDesktopMode) "Pairs side-by-side in floating desktop" else "Pairs in top/bottom split view",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, "Close split picker", modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search jiskii or phone apps...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("split_picker_search"),
                        )

                        Spacer(Modifier.height(6.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = filterTab == 0, onClick = { filterTab = 0 }, label = { Text("All (${apps.size})") })
                            FilterChip(selected = filterTab == 1, onClick = { filterTab = 1 }, label = { Text("jiskii") })
                            FilterChip(selected = filterTab == 2, onClick = { filterTab = 2 }, label = { Text("Phone") })
                        }

                        HorizontalDivider(color = shell.glassBorder.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 4.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(filtered, key = { it.id }) { app ->
                                val isExternal = app.source == AppSource.ANDROID_APP
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelect(app) }
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                        .testTag("split_pick_${app.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppIconBadge(
                                        iconKey = app.iconKey,
                                        accentHex = app.accentHex,
                                        size = 36.dp,
                                        isCustomHtml = app.source == AppSource.CUSTOM_HTML,
                                        packageName = app.packageName,
                                        contentDescription = app.title,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = if (isExternal) "Phone App (launch adjacent)" else app.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExternal) Icons.Rounded.OpenInNew else Icons.Rounded.Splitscreen,
                                        contentDescription = null,
                                        tint = if (isExternal) MaterialTheme.colorScheme.onSurfaceVariant else shell.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
