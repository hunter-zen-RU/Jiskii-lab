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
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
import com.example.model.ContextMenuAction
import com.example.model.ContextMenuRequest
import com.example.model.JiskiiCredits
import com.example.model.LauncherAppEntry
import com.example.model.LayoutMode
import com.example.ui.apps.AppContentHost
import com.example.ui.components.AppIconBadge
import com.example.ui.components.FloatingWindowFrame
import com.example.ui.components.SnapPreviewOverlay
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.LocalJiskiiColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopShell(viewModel: JiskiiViewModel) {
    val shell = LocalJiskiiColors.current
    val density = LocalDensity.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val windows by viewModel.windows.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val selectedIconId by viewModel.selectedDesktopAppId.collectAsStateWithLifecycle()
    val dragSnapPreview by viewModel.dragSnapPreview.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val activeWorkspace by viewModel.activeWorkspace.collectAsStateWithLifecycle()

    var dockExpanded by remember { mutableStateOf(false) }
    val dockHoverSource = remember { MutableInteractionSource() }
    val isDockHovered by dockHoverSource.collectIsHoveredAsState()

    var nowText by remember { mutableStateOf("") }
    LaunchedEffect(settings.showClockSeconds) {
        val pattern = if (settings.showClockSeconds) "EEE MMM d  HH:mm:ss" else "EEE MMM d  HH:mm"
        val fmt = SimpleDateFormat(pattern, Locale.US)
        while (true) {
            nowText = fmt.format(Date())
            delay(1000L)
        }
    }

    val desktopApps = remember(allApps, settings.pinnedAppIds) {
        allApps.filter {
            (it.showOnDesktop && it.source != AppSource.ANDROID_APP) ||
                (it.source == AppSource.ANDROID_APP && settings.pinnedAppIds.contains(it.id))
        }
    }
    val focusedWindowId = remember(windows) {
        windows.filterNot { it.isMinimized }.maxByOrNull { it.zIndex }?.windowId
    }
    val dockItems = remember(settings.pinnedAppIds, windows, allApps) {
        val orderedIds = (settings.pinnedAppIds + windows.map { it.appId }).distinct()
        orderedIds.mapNotNull { id -> allApps.firstOrNull { it.id == id } }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // GNOME-inspired Top Panel (pull down or click center for custom shade)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(38.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, drag ->
                        if (drag > 16f) viewModel.setShadeOpen(true)
                    }
                },
            color = shell.panelGlass,
            border = androidx.compose.foundation.BorderStroke(0.5.dp, shell.glassBorder.copy(alpha = 0.4f)),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Activities button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { viewModel.setDrawerOpen(true) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("gnome_activities_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(shell.accent)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Activities", style = MaterialTheme.typography.titleSmall)
                }

                Spacer(Modifier.width(8.dp))

                // Quick multi-window tiling buttons + semantic workspaces
                TopPillAction(icon = Icons.Rounded.GridView, label = "Tile") {
                    viewModel.tileWindowsSideBySide()
                }
                Spacer(Modifier.width(4.dp))
                TopPillAction(icon = Icons.Rounded.Layers, label = "Cascade") {
                    viewModel.cascadeWindows()
                }
                Spacer(Modifier.width(8.dp))
                val wsLabels = listOf("1 DEV", "2 SEC", "3 WEB")
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    wsLabels.forEachIndexed { idx, label ->
                        val active = activeWorkspace == idx
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color(0xFF061018) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) shell.accent else Color.Transparent)
                                .clickable { viewModel.switchWorkspace(idx) }
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                .testTag("workspace_pill_$idx"),
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                TopPillAction(icon = Icons.Rounded.Splitscreen, label = "Cmd") {
                    viewModel.toggleCommandPalette()
                }

                Spacer(Modifier.weight(1f))

                // Center Clock -> opens custom OS shade
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { viewModel.setShadeOpen(true) }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("gnome_clock_shade_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = nowText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (notifications.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(shell.accent)
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                // Right system tray
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { viewModel.setShadeOpen(true) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.Smartphone,
                        contentDescription = "Switch to Portrait NetHunter layout",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable {
                                viewModel.updateSettings { it.copy(layoutMode = LayoutMode.PORTRAIT) }
                            },
                    )
                    Icon(
                        if (telemetry.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = telemetry.networkType,
                        tint = if (telemetry.isConnected) shell.accent else Color(0xFFF43F5E),
                        modifier = Modifier.size(15.dp),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = "Battery",
                            tint = shell.terminalGreen,
                            modifier = Modifier.size(15.dp),
                        )
                        Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Main Freeform Desktop Multi-Window Canvas
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.type == PointerEventType.Press && ev.buttons.isSecondaryPressed) {
                                val pos = ev.changes.firstOrNull()?.position
                                viewModel.showContextMenu(
                                    ContextMenuRequest(
                                        title = "${JiskiiCredits.PROJECT_NAME} Desktop",
                                        offsetX = (pos?.x ?: 180f) / density.density,
                                        offsetY = (pos?.y ?: 120f) / density.density,
                                        actions = listOf(
                                            ContextMenuAction("term", "Open Terminal", "terminal") {
                                                viewModel.openApp(BuiltInAppId.TERMINAL.id, true)
                                            },
                                            ContextMenuAction("html", "New HTML5 App", "code") {
                                                viewModel.editHtmlApp(null, true)
                                            },
                                            ContextMenuAction("tile", "Tile Windows Side-by-Side", "dashboard") {
                                                viewModel.tileWindowsSideBySide()
                                            },
                                            ContextMenuAction("cascade", "Cascade Windows", "storage") {
                                                viewModel.cascadeWindows()
                                            },
                                            ContextMenuAction("shade", "Open Quick Shade", "tune") {
                                                viewModel.setShadeOpen(true)
                                            },
                                            ContextMenuAction("settings", "Desktop Settings", "palette") {
                                                viewModel.openApp(BuiltInAppId.SETTINGS.id, true)
                                            },
                                        ),
                                    )
                                )
                            } else if (ev.type == PointerEventType.Press) {
                                viewModel.selectDesktopIcon(null)
                            }
                        }
                    }
                },
        ) {
            val vw = maxWidth.value
            val vh = maxHeight.value
            LaunchedEffect(vw, vh) {
                viewModel.updateDesktopViewport(vw, vh)
            }

            // Desktop Icon Grid (including user-created HTML apps!)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .width(196.dp)
                    .fillMaxHeight()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(desktopApps, key = { it.id }) { app ->
                    DesktopShortcutIcon(
                        app = app,
                        selected = selectedIconId == app.id,
                        showLabel = settings.showDesktopLabels,
                        doubleClickOpen = settings.mouseDoubleClickOpen,
                        onSelect = { viewModel.selectDesktopIcon(app.id) },
                        onOpen = { viewModel.openApp(app.id, isDesktopMode = true) },
                        onContextMenu = { x, y ->
                            viewModel.showContextMenu(
                                ContextMenuRequest(
                                    title = app.title,
                                    offsetX = x,
                                    offsetY = y,
                                    actions = viewModel.buildAppContextActions(
                                        app = app,
                                        isDesktopMode = true,
                                        isPinned = settings.pinnedAppIds.contains(app.id),
                                    ),
                                )
                            )
                        },
                    )
                }
            }

            // Subtle Desktop OS Watermark (right bottom corner)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "${JiskiiCredits.PROJECT_NAME} ${JiskiiCredits.VERSION}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.55f),
                )
                Text(
                    text = "${JiskiiCredits.DEV_ORG}  •  ${JiskiiCredits.DEV_LEAD}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.38f),
                )
            }

            // Edge-snap translucent preview ghost
            SnapPreviewOverlay(
                targetMode = dragSnapPreview,
                viewportWidthDp = vw,
                viewportHeightDp = vh,
            )

            // Floating Multi-Windows Layer (filtered by active semantic workspace)
            windows.filter { !it.isMinimized && it.workspaceIndex == activeWorkspace }.forEach { win ->
                FloatingWindowFrame(
                    window = win,
                    isFocused = win.windowId == focusedWindowId,
                    viewportWidthDp = vw,
                    viewportHeightDp = vh,
                    windowOpacity = settings.windowOpacity,
                    onFocus = { viewModel.focusWindow(win.windowId) },
                    onMove = { dx, dy -> viewModel.moveWindow(win.windowId, dx, dy) },
                    onResize = { dw, dh -> viewModel.resizeWindow(win.windowId, dw, dh) },
                    onClose = { viewModel.closeWindow(win.windowId) },
                    onMinimize = { viewModel.minimizeWindow(win.windowId) },
                    onToggleMaximize = { viewModel.toggleMaximize(win.windowId) },
                    onSnap = { mode -> viewModel.setSnapMode(win.windowId, mode) },
                    onToggleAlwaysOnTop = { viewModel.toggleAlwaysOnTop(win.windowId) },
                    onDragSnapPreview = { mode -> viewModel.setDragSnapPreview(mode) },
                    onOpenContextMenu = { req -> viewModel.showContextMenu(req) },
                ) {
                    AppContentHost(
                        appId = win.appId,
                        viewModel = viewModel,
                        isDesktopMode = true,
                    )
                }
            }

            // GNOME-inspired Collapsible Dock overlaid at bottom with Activation Bar (hover or click!)
            val showDock = !settings.autoHideDock || dockExpanded || isDockHovered
            LaunchedEffect(isDockHovered, settings.autoHideDock) {
                if (settings.autoHideDock && isDockHovered) {
                    dockExpanded = true
                } else if (settings.autoHideDock && !isDockHovered && dockExpanded) {
                    delay(1400L)
                    if (!isDockHovered) dockExpanded = false
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .hoverable(dockHoverSource)
                    .padding(bottom = 6.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showDock,
                    enter = slideInVertically(spring()) { it } + fadeIn(),
                    exit = slideOutVertically(spring()) { it } + fadeOut(),
                ) {
                    val dockIconSize = (40f * settings.dockScale).coerceIn(32f, 52f).dp
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (settings.autoHideDock) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 4.dp)
                                    .clip(CircleShape)
                                    .background(shell.dockGlass)
                                    .clickable { dockExpanded = false }
                                    .padding(horizontal = 16.dp, vertical = 2.dp)
                                    .testTag("desktop_dock_collapse"),
                                contentAlignment = Alignment.Center,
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
                            modifier = Modifier
                                .shadow(16.dp, RoundedCornerShape(22.dp)),
                            shape = RoundedCornerShape(22.dp),
                            color = shell.dockGlass,
                            border = androidx.compose.foundation.BorderStroke(1.dp, shell.glassBorder.copy(alpha = 0.72f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                dockItems.forEach { app ->
                                    val matchingWin = windows.firstOrNull { it.appId == app.id }
                                    val isRunning = matchingWin != null
                                    val isFocused = matchingWin?.windowId == focusedWindowId && matchingWin?.isMinimized == false
                                    val hover = remember { MutableInteractionSource() }
                                    val isHovered by hover.collectIsHoveredAsState()

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .hoverable(hover)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                when {
                                                    isFocused -> shell.accent.copy(alpha = 0.16f)
                                                    isHovered -> Color.White.copy(alpha = 0.10f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .combinedClickable(
                                                onClick = {
                                                    if (matchingWin != null && isFocused) {
                                                        viewModel.minimizeWindow(matchingWin.windowId)
                                                    } else {
                                                        viewModel.openApp(app.id, isDesktopMode = true)
                                                    }
                                                },
                                                onLongClick = {
                                                    viewModel.showContextMenu(
                                                        ContextMenuRequest(
                                                            title = app.title,
                                                            offsetX = 240f,
                                                            offsetY = 300f,
                                                            actions = viewModel.buildAppContextActions(
                                                                app = app,
                                                                isDesktopMode = true,
                                                                isPinned = settings.pinnedAppIds.contains(app.id),
                                                            ),
                                                        )
                                                    )
                                                },
                                            )
                                            .padding(horizontal = 4.dp, vertical = 3.dp)
                                            .testTag("dock_item_${app.id}"),
                                    ) {
                                        AppIconBadge(
                                            iconKey = app.iconKey,
                                            accentHex = app.accentHex,
                                            size = if (isHovered) dockIconSize + 4.dp else dockIconSize,
                                            isCustomHtml = app.source == AppSource.CUSTOM_HTML,
                                            packageName = app.packageName,
                                            contentDescription = app.title,
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(
                                                    width = if (isFocused) 14.dp else if (isRunning) 6.dp else 4.dp,
                                                    height = 3.dp,
                                                )
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isFocused -> shell.accent
                                                        isRunning -> Color(app.accentHex)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(shell.glassBorder.copy(alpha = 0.55f))
                                )

                                // Split Screen Dock Action -> opens mini Split App Picker (jiskii + Phone apps!)
                                Box(
                                    modifier = Modifier
                                        .size(dockIconSize)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(shell.accent.copy(alpha = 0.18f))
                                        .border(1.dp, shell.accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                        .clickable {
                                            viewModel.setSplitPickerOpen(true)
                                            if (settings.autoHideDock) dockExpanded = false
                                        }
                                        .testTag("desktop_dock_split_button"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Splitscreen,
                                        contentDescription = stringResource(R.string.cd_split_view),
                                        tint = shell.accent,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }

                                // App Drawer Dock Button
                                Box(
                                    modifier = Modifier
                                        .size(dockIconSize)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                                        .clickable { viewModel.setDrawerOpen(true) }
                                        .testTag("dock_drawer_button"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Apps,
                                        contentDescription = stringResource(R.string.cd_app_drawer),
                                        tint = shell.accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Collapsed Activation Bar (shows on mouse hover or click/tap!)
                androidx.compose.animation.AnimatedVisibility(
                    visible = !showDock,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Box(
                        modifier = Modifier
                            .width(220.dp)
                            .height(28.dp)
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        if (ev.type == PointerEventType.Enter || ev.type == PointerEventType.Move) {
                                            dockExpanded = true
                                        }
                                    }
                                }
                            }
                            .clickable { dockExpanded = true }
                            .testTag("desktop_dock_activation_bar"),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .width(136.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(shell.accent.copy(alpha = 0.82f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopPillAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, label, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesktopShortcutIcon(
    app: LauncherAppEntry,
    selected: Boolean,
    showLabel: Boolean,
    doubleClickOpen: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onContextMenu: (Float, Float) -> Unit,
) {
    val density = LocalDensity.current
    val shell = LocalJiskiiColors.current
    val hover = remember { MutableInteractionSource() }
    val isHovered by hover.collectIsHoveredAsState()

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    selected -> shell.accent.copy(alpha = 0.24f)
                    isHovered -> Color.White.copy(alpha = 0.12f)
                    else -> Color.Transparent
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) shell.accent.copy(alpha = 0.65f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp),
            )
            .hoverable(hover)
            .pointerInput(app.id) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        if (ev.type == PointerEventType.Press && ev.buttons.isSecondaryPressed) {
                            val pos = ev.changes.firstOrNull()?.position
                            onContextMenu((pos?.x ?: 120f) / density.density + 40f, (pos?.y ?: 120f) / density.density + 60f)
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = {
                    if (doubleClickOpen) onSelect() else onOpen()
                },
                onDoubleClick = onOpen,
                onLongClick = { onContextMenu(140f, 120f) },
            )
            .padding(vertical = 7.dp, horizontal = 4.dp)
            .testTag("desktop_icon_${app.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIconBadge(
            iconKey = app.iconKey,
            accentHex = app.accentHex,
            size = 44.dp,
            isCustomHtml = app.source == AppSource.CUSTOM_HTML,
            packageName = app.packageName,
            contentDescription = app.title,
        )
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = app.title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
