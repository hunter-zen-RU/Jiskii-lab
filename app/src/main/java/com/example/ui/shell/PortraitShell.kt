package com.example.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppSource
import com.example.model.BuiltInAppId
import com.example.model.ContextMenuRequest
import com.example.model.JiskiiCredits
import com.example.model.LayoutMode
import com.example.ui.apps.AppContentHost
import com.example.ui.components.AppIconBadge
import com.example.ui.components.resolveIconVector
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.LocalJiskiiColors
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PortraitShell(viewModel: JiskiiViewModel) {
    val shell = LocalJiskiiColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val primaryAppId by viewModel.portraitActiveAppId.collectAsStateWithLifecycle()
    val splitAppId by viewModel.portraitSplitAppId.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    var clockText by remember { mutableStateOf("") }
    var splitWeight by remember { mutableFloatStateOf(0.5f) }
    var dockExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        while (true) {
            clockText = fmt.format(Date())
            delay(5000L)
        }
    }

    val homeApps = remember(allApps) {
        allApps.filter { it.showOnDesktop && it.source != AppSource.ANDROID_APP }
    }
    val phoneApps = remember(allApps) {
        allApps.filter { it.source == AppSource.ANDROID_APP }.sortedBy { it.title.lowercase() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Kali NetHunter-inspired Tactical Top Bar (pull down or tap for custom shade)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(42.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, drag ->
                        if (drag > 16f) viewModel.setShadeOpen(true)
                    }
                }
                .clickable { viewModel.setShadeOpen(true) }
                .testTag("portrait_shade_bar"),
            color = shell.panelGlass,
            border = androidx.compose.foundation.BorderStroke(0.5.dp, shell.glassBorder.copy(alpha = 0.45f)),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(shell.accent)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${JiskiiCredits.PROJECT_NAME} // $clockText",
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (notifications.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "[${notifications.size}]",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = shell.accent,
                    )
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Rounded.Terminal,
                    contentDescription = "Open Command Palette",
                    tint = shell.accent,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { viewModel.toggleCommandPalette() }
                        .testTag("portrait_cmd_palette_button"),
                )
                Spacer(Modifier.width(10.dp))
                Icon(
                    Icons.Rounded.Computer,
                    contentDescription = "Switch to GNOME Desktop mode",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { viewModel.updateSettings { it.copy(layoutMode = LayoutMode.DESKTOP) } },
                )
                Spacer(Modifier.width(10.dp))
                Icon(
                    if (telemetry.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = telemetry.networkType,
                    tint = if (telemetry.isConnected) shell.accent else Color(0xFFF43F5E),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    contentDescription = "Battery",
                    tint = shell.terminalGreen,
                    modifier = Modifier.size(16.dp),
                )
                Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Content area: Home Matrix OR Full / Split-Screen Active App(s)
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (primaryAppId == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    // Tactical NetHunter Telemetry Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = shell.windowSurface.copy(alpha = 0.84f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, shell.accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${settings.shellUser}@${settings.shellHostname}",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 13.sp,
                                        color = shell.terminalGreen,
                                    )
                                    Text(
                                        text = "${JiskiiCredits.PROJECT_NAME} ${JiskiiCredits.VERSION}  •  ${telemetry.networkType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "IP ${telemetry.localIp}",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    color = shell.accent,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            val ramRatio = (telemetry.ramUsedMb.toFloat() / telemetry.ramTotalMb.coerceAtLeast(1L)).coerceIn(0f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("RAM ${telemetry.ramUsedMb}/${telemetry.ramTotalMb} MB", style = MaterialTheme.typography.labelSmall)
                                Text("CPU ${telemetry.cpuCores}c  •  Free ${telemetry.storageFreeMb} MB", style = MaterialTheme.typography.labelSmall, color = shell.accent)
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { ramRatio },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                color = shell.accent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                QuickChip(Icons.Rounded.Terminal, "Shell", shell.terminalGreen) {
                                    viewModel.openApp(BuiltInAppId.TERMINAL.id, false)
                                }
                                QuickChip(Icons.Rounded.Shield, "NetLab", Color(0xFF10B981)) {
                                    viewModel.openApp(BuiltInAppId.NETLAB.id, false)
                                }
                                QuickChip(Icons.Rounded.Code, "HTML Studio", shell.accent) {
                                    viewModel.openApp(BuiltInAppId.HTML_BUILDER.id, false)
                                }
                                QuickChip(Icons.Rounded.Splitscreen, "Split View", Color(0xFFA855F7)) {
                                    viewModel.setSplitPickerOpen(true)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("MODULES & CUSTOM WEBAPPS", style = MaterialTheme.typography.labelMedium, color = shell.accent)
                        Text("${homeApps.size} pinned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(Modifier.height(8.dp))

                    // Home Icon Matrix + All Installed Phone Apps (like a real launcher!)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(settings.iconColumnsPortrait.coerceIn(3, 5)),
                        contentPadding = PaddingValues(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(homeApps, key = { it.id }) { app ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(shell.windowSurface.copy(alpha = 0.42f))
                                    .border(1.dp, shell.glassBorder.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = { viewModel.openApp(app.id, isDesktopMode = false) },
                                        onLongClick = {
                                            viewModel.showContextMenu(
                                                ContextMenuRequest(
                                                    title = app.title,
                                                    offsetX = 110f,
                                                    offsetY = 220f,
                                                    actions = viewModel.buildAppContextActions(
                                                        app = app,
                                                        isDesktopMode = false,
                                                        isPinned = settings.pinnedAppIds.contains(app.id),
                                                    ),
                                                )
                                            )
                                        },
                                    )
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                                    .testTag("portrait_app_${app.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AppIconBadge(
                                    iconKey = app.iconKey,
                                    accentHex = app.accentHex,
                                    size = 48.dp,
                                    isCustomHtml = app.source == AppSource.CUSTOM_HTML,
                                    packageName = app.packageName,
                                    contentDescription = app.title,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = app.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        if (phoneApps.isNotEmpty()) {
                            item(
                                span = {
                                    androidx.compose.foundation.lazy.grid.GridItemSpan(
                                        maxLineSpan
                                    )
                                },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "PHONE APPS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = shell.accent,
                                    )
                                    Text(
                                        text = "${phoneApps.size} installed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            items(phoneApps, key = { it.id }) { app ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(shell.windowSurface.copy(alpha = 0.28f))
                                        .border(1.dp, shell.glassBorder.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                                        .combinedClickable(
                                            onClick = { viewModel.openApp(app.id, isDesktopMode = false) },
                                            onLongClick = {
                                                viewModel.showContextMenu(
                                                    ContextMenuRequest(
                                                        title = app.title,
                                                        offsetX = 110f,
                                                        offsetY = 220f,
                                                        actions = viewModel.buildAppContextActions(
                                                            app = app,
                                                            isDesktopMode = false,
                                                            isPinned = settings.pinnedAppIds.contains(app.id),
                                                        ),
                                                    )
                                                )
                                            },
                                        )
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                        .testTag("portrait_phone_app_${app.id}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    AppIconBadge(
                                        iconKey = app.iconKey,
                                        accentHex = app.accentHex,
                                        size = 48.dp,
                                        packageName = app.packageName,
                                        contentDescription = app.title,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = app.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Active App + Optional Top/Bottom Multi-Window Split Screen!
                Column(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val primary = allApps.firstOrNull { it.id == primaryAppId }
                    PortraitAppPane(
                        title = primary?.title ?: "App",
                        iconKey = primary?.iconKey ?: "terminal",
                        accentHex = primary?.accentHex ?: 0xFF00D2FF,
                        modifier = Modifier.fillMaxWidth().weight(if (splitAppId != null) splitWeight else 1f),
                        onSplit = {
                            if (splitAppId == null) {
                                val fallback = if (primaryAppId == BuiltInAppId.TERMINAL.id) BuiltInAppId.BROWSER.id else BuiltInAppId.TERMINAL.id
                                viewModel.openApp(fallback, false, asPortraitSplit = true)
                            } else {
                                viewModel.closePortraitSplit()
                            }
                        },
                        onClose = { viewModel.closePortraitPrimaryOnly() },
                    ) {
                        AppContentHost(appId = primaryAppId!!, viewModel = viewModel, isDesktopMode = false)
                    }

                    if (splitAppId != null) {
                        // Draggable split divider
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures { change, drag ->
                                        change.consume()
                                        splitWeight = (splitWeight + drag / 1400f).coerceIn(0.28f, 0.72f)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(shell.accent.copy(alpha = 0.75f))
                            )
                        }
                        val secondary = allApps.firstOrNull { it.id == splitAppId }
                        PortraitAppPane(
                            title = secondary?.title ?: "Split App",
                            iconKey = secondary?.iconKey ?: "globe",
                            accentHex = secondary?.accentHex ?: 0xFF3B82F6,
                            modifier = Modifier.fillMaxWidth().weight(1f - splitWeight),
                            onSplit = { viewModel.setDrawerOpen(true) },
                            onClose = { viewModel.closePortraitSplit() },
                        ) {
                            AppContentHost(appId = splitAppId!!, viewModel = viewModel, isDesktopMode = false)
                        }
                    }
                }
            }
        }

        // Tactical Collapsible Dock -> Activation Bar (tap or swipe up to expand)
        val showDock = !settings.autoHideDock || dockExpanded
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showDock,
                enter = slideInVertically(spring()) { it } + fadeIn(),
                exit = slideOutVertically(spring()) { it } + fadeOut(),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (settings.autoHideDock) {
                        Box(
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .clip(CircleShape)
                                .background(shell.dockGlass)
                                .clickable { dockExpanded = false }
                                .padding(horizontal = 18.dp, vertical = 2.dp)
                                .testTag("portrait_dock_collapse"),
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Collapse dock",
                                tint = shell.accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = shell.dockGlass,
                        border = androidx.compose.foundation.BorderStroke(1.dp, shell.glassBorder.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val quickIds = listOf(
                                BuiltInAppId.TERMINAL.id,
                                BuiltInAppId.NETLAB.id,
                                BuiltInAppId.HTML_BUILDER.id,
                                BuiltInAppId.BROWSER.id,
                            )
                            quickIds.forEach { id ->
                                val app = allApps.firstOrNull { it.id == id } ?: return@forEach
                                val isActive = primaryAppId == id || splitAppId == id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isActive) Color(app.accentHex).copy(alpha = 0.22f) else Color.Transparent)
                                        .clickable {
                                            viewModel.openApp(id, isDesktopMode = false)
                                            if (settings.autoHideDock) dockExpanded = false
                                        }
                                        .padding(4.dp)
                                        .testTag("portrait_dock_$id"),
                                ) {
                                    AppIconBadge(iconKey = app.iconKey, accentHex = app.accentHex, size = 38.dp, contentDescription = app.title)
                                }
                            }
                            // Split button on dock -> opens mini Split App Picker (jiskii + Phone apps!)
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(shell.accent.copy(alpha = 0.18f))
                                    .border(1.dp, shell.accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        viewModel.setSplitPickerOpen(true)
                                        if (settings.autoHideDock) dockExpanded = false
                                    }
                                    .testTag("portrait_dock_split_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Splitscreen, stringResource(R.string.cd_split_view), tint = shell.accent, modifier = Modifier.size(20.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                                    .clickable {
                                        viewModel.setDrawerOpen(true)
                                        if (settings.autoHideDock) dockExpanded = false
                                    }
                                    .testTag("portrait_drawer_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Apps, stringResource(R.string.cd_app_drawer), tint = shell.accent)
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = !showDock,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .width(200.dp)
                        .height(32.dp)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { _, drag ->
                                if (drag < -10f) dockExpanded = true
                            }
                        }
                        .clickable { dockExpanded = true }
                        .testTag("portrait_dock_activation_bar"),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .width(124.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(shell.accent.copy(alpha = 0.85f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitAppPane(
    title: String,
    iconKey: String,
    accentHex: Long,
    modifier: Modifier,
    onSplit: () -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    val shell = LocalJiskiiColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = shell.windowSurface.copy(alpha = 0.96f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(accentHex).copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(shell.windowHeader)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(resolveIconVector(iconKey), null, tint = Color(accentHex), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onSplit) {
                    Icon(Icons.Rounded.Splitscreen, stringResource(R.string.cd_split_view), tint = shell.accent, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.cd_close_window), tint = Color(0xFFF43F5E), modifier = Modifier.size(18.dp))
                }
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                content()
            }
        }
    }
}

@Composable
private fun QuickChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
