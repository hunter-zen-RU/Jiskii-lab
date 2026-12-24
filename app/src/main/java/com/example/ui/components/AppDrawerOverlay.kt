package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppCategory
import com.example.model.AppSource
import com.example.model.LauncherAppEntry
import com.example.model.WindowState
import com.example.ui.theme.LocalJiskiiColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    visible: Boolean,
    apps: List<LauncherAppEntry>,
    openWindows: List<WindowState>,
    searchQuery: String,
    isDesktopMode: Boolean,
    onSearchChange: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onAppClick: (LauncherAppEntry) -> Unit,
    onAppLongClick: (LauncherAppEntry) -> Unit,
    onWindowSelect: (WindowState) -> Unit,
    onWindowClose: (WindowState) -> Unit,
    onDismiss: () -> Unit,
) {
    val shell = LocalJiskiiColors.current
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val filtered = remember(apps, searchQuery, selectedCategory) {
        apps.filter { app ->
            val matchCat = selectedCategory == null || app.category == selectedCategory
            val matchQuery = searchQuery.isBlank() ||
                app.title.contains(searchQuery, ignoreCase = true) ||
                app.subtitle.contains(searchQuery, ignoreCase = true)
            matchCat && matchQuery
        }.sortedWith(
            compareBy<LauncherAppEntry> {
                when {
                    selectedCategory != null -> 0
                    it.source == AppSource.BUILTIN -> 0
                    it.source == AppSource.CUSTOM_HTML -> 1
                    else -> 2
                }
            }.thenBy { it.title.lowercase() }
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.96f),
        exit = fadeOut() + scaleOut(targetScale = 0.96f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp),
                shape = RoundedCornerShape(24.dp),
                color = shell.windowSurface.copy(alpha = 0.94f),
                border = androidx.compose.foundation.BorderStroke(1.dp, shell.glassBorder),
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDesktopMode) "Activities & Applications" else "App Drawer",
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = "${apps.count { it.source == AppSource.ANDROID_APP }} phone apps  •  ${apps.count { it.source == AppSource.CUSTOM_HTML }} WebApps  •  ${apps.count { it.source == AppSource.BUILTIN }} system tools",
                                style = MaterialTheme.typography.labelSmall,
                                color = shell.accent,
                            )
                        }
                        IconButton(onClick = onRefreshApps) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh installed apps")
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("drawer_close_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close app drawer")
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search installed phone apps, tools, or WebApps...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("drawer_search_input"),
                    )

                    if (openWindows.isNotEmpty() && isDesktopMode) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Running Workspaces (${openWindows.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = shell.accent,
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(openWindows, key = { it.windowId }) { w ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                                        .border(1.dp, Color(w.accentHex).copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .combinedClickable(onClick = { onWindowSelect(w) })
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppIconBadge(iconKey = w.iconKey, accentHex = w.accentHex, size = 26.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(w.title, style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = { onWindowClose(w) }) {
                                        Icon(Icons.Rounded.Close, "Close ${w.title}", modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All (${apps.size})") },
                            )
                        }
                        item {
                            val phoneCount = apps.count { it.category == AppCategory.ANDROID }
                            if (phoneCount > 0) {
                                FilterChip(
                                    selected = selectedCategory == AppCategory.ANDROID,
                                    onClick = {
                                        selectedCategory = if (selectedCategory == AppCategory.ANDROID) null else AppCategory.ANDROID
                                    },
                                    label = { Text("Phone Apps ($phoneCount)") },
                                )
                            }
                        }
                        items(AppCategory.entries.filter { it != AppCategory.ANDROID }) { cat ->
                            val count = apps.count { it.category == cat }
                            if (count > 0) {
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                    label = { Text("${cat.label} ($count)") },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isDesktopMode) 104.dp else 80.dp),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(filtered, key = { it.id }) { app ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        onClick = { onAppClick(app) },
                                        onLongClick = { onAppLongClick(app) },
                                    )
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("drawer_app_${app.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AppIconBadge(
                                    iconKey = app.iconKey,
                                    accentHex = app.accentHex,
                                    size = 52.dp,
                                    isCustomHtml = app.source == AppSource.CUSTOM_HTML,
                                    packageName = app.packageName,
                                    contentDescription = app.title,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = app.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
