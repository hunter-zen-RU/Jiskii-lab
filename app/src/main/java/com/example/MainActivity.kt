package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.OverlayDockService
import com.example.model.BuiltInAppId
import com.example.model.ContextMenuRequest
import com.example.model.LayoutMode
import com.example.ui.components.AndroidAppIconCache
import com.example.ui.components.AppDrawerOverlay
import com.example.ui.components.CommandPaletteOverlay
import com.example.ui.components.ContextMenuOverlay
import com.example.ui.components.CustomShadeOverlay
import com.example.ui.components.PaletteEntry
import com.example.ui.components.SplitAppPickerOverlay
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.shell.DesktopShell
import com.example.ui.shell.PortraitShell
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.JiskiiTheme
import com.example.ui.theme.LocalJiskiiColors

class MainActivity : ComponentActivity() {
    private val jiskiiViewModel: JiskiiViewModel by viewModels {
        JiskiiViewModel.Factory((application as JiskiiApp).container)
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            if (!pkg.isNullOrBlank()) {
                AndroidAppIconCache.evict(pkg)
            }
            jiskiiViewModel.refreshInstalledApps(showToastMessage = false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
        handleOverlayIntent(intent)
        setContent {
            JiskiiRoot(jiskiiViewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOverlayIntent(intent)
    }

    private fun handleOverlayIntent(intent: Intent?) {
        val cmd = intent?.getStringExtra(OverlayDockService.EXTRA_OVERLAY_CMD) ?: return
        val isLandscape = resources.configuration.screenWidthDp >= resources.configuration.screenHeightDp
        when (cmd) {
            OverlayDockService.EXTRA_OPEN_TERMINAL -> jiskiiViewModel.openApp(BuiltInAppId.TERMINAL.id, isLandscape)
            OverlayDockService.EXTRA_OPEN_NETLAB -> jiskiiViewModel.openApp(BuiltInAppId.NETLAB.id, isLandscape)
            OverlayDockService.EXTRA_OPEN_SPLIT_PICKER -> jiskiiViewModel.setSplitPickerOpen(true)
            OverlayDockService.EXTRA_OPEN_HOME -> {
                jiskiiViewModel.setShadeOpen(false)
                jiskiiViewModel.setDrawerOpen(false)
            }
        }
        intent.removeExtra(OverlayDockService.EXTRA_OVERLAY_CMD)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val ctrl = event?.isCtrlPressed == true
        val isLandscape = resources.configuration.screenWidthDp >= resources.configuration.screenHeightDp
        if (ctrl) {
            when (keyCode) {
                KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_P -> {
                    jiskiiViewModel.toggleCommandPalette()
                    return true
                }
                KeyEvent.KEYCODE_GRAVE -> {
                    jiskiiViewModel.toggleScratchpadTerminal(isLandscape)
                    return true
                }
                KeyEvent.KEYCODE_1 -> {
                    jiskiiViewModel.switchWorkspace(0)
                    return true
                }
                KeyEvent.KEYCODE_2 -> {
                    jiskiiViewModel.switchWorkspace(1)
                    return true
                }
                KeyEvent.KEYCODE_3 -> {
                    jiskiiViewModel.switchWorkspace(2)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onResume() {
        super.onResume()
        jiskiiViewModel.refreshInstalledApps(showToastMessage = false)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageReceiver) }
        super.onDestroy()
    }
}

@Composable
private fun JiskiiRoot(viewModel: JiskiiViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val windows by viewModel.windows.collectAsStateWithLifecycle()
    val isShadeOpen by viewModel.isShadeOpen.collectAsStateWithLifecycle()
    val isDrawerOpen by viewModel.isDrawerOpen.collectAsStateWithLifecycle()
    val isSplitPickerOpen by viewModel.isSplitPickerOpen.collectAsStateWithLifecycle()
    val isCommandPaletteOpen by viewModel.isCommandPaletteOpen.collectAsStateWithLifecycle()
    val drawerSearch by viewModel.drawerSearchQuery.collectAsStateWithLifecycle()
    val contextMenu by viewModel.contextMenu.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val portraitActive by viewModel.portraitActiveAppId.collectAsStateWithLifecycle()

    JiskiiTheme(
        preset = settings.themePreset,
        accentPreset = settings.accentPreset,
        fontScale = settings.fontScale,
    ) {
        val shell = LocalJiskiiColors.current

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth >= maxHeight
            val isDesktopMode = when (settings.layoutMode) {
                LayoutMode.AUTO -> isLandscape || maxWidth >= 700.dp
                LayoutMode.DESKTOP -> true
                LayoutMode.PORTRAIT -> false
            }

            BackHandler(
                enabled = contextMenu != null ||
                    isCommandPaletteOpen ||
                    isSplitPickerOpen ||
                    isShadeOpen ||
                    isDrawerOpen ||
                    (!isDesktopMode && portraitActive != null),
            ) {
                when {
                    contextMenu != null -> viewModel.dismissContextMenu()
                    isCommandPaletteOpen -> viewModel.setCommandPaletteOpen(false)
                    isSplitPickerOpen -> viewModel.setSplitPickerOpen(false)
                    isShadeOpen -> viewModel.setShadeOpen(false)
                    isDrawerOpen -> viewModel.setDrawerOpen(false)
                    !isDesktopMode && portraitActive != null -> viewModel.closePortraitApp()
                }
            }

            val paletteCommands = remember(isDesktopMode, settings.layoutMode) {
                listOf(
                    PaletteEntry("cmd_ws_dev", "Workspace 1: DEV", "Switch to Development workspace", "terminal", 0xFF00D2FF, "WS") {
                        viewModel.switchWorkspace(0)
                    },
                    PaletteEntry("cmd_ws_sec", "Workspace 2: SEC", "Switch to Security & NetLab workspace", "shield", 0xFF10B981, "WS") {
                        viewModel.switchWorkspace(1)
                    },
                    PaletteEntry("cmd_ws_web", "Workspace 3: WEB", "Switch to Browser & Media workspace", "globe", 0xFF3B82F6, "WS") {
                        viewModel.switchWorkspace(2)
                    },
                    PaletteEntry("cmd_tile", "Tile Windows Side-by-Side", "Auto-tile visible floating windows", "dashboard", 0xFF00D2FF, "CMD") {
                        viewModel.tileWindowsSideBySide()
                    },
                    PaletteEntry("cmd_split", "Open Split App Picker", "Pair jiskii or phone app side-by-side", "split_left", 0xFFA855F7, "CMD") {
                        viewModel.setSplitPickerOpen(true)
                    },
                    PaletteEntry("cmd_shade", "Toggle Quick Settings Shade", "Open custom jiskii shade", "tune", 0xFFF59E0B, "CMD") {
                        viewModel.setShadeOpen(true)
                    },
                    PaletteEntry("cmd_html", "New HTML5 App", "Launch HTML Studio builder", "code", 0xFF00D2FF, "CMD") {
                        viewModel.editHtmlApp(null, isDesktopMode)
                    },
                    PaletteEntry("cmd_mode", "Toggle GNOME / NetHunter Mode", "Current: ${settings.layoutMode.label}", "palette", 0xFF3B82F6, "CMD") {
                        val next = if (isDesktopMode) LayoutMode.PORTRAIT else LayoutMode.DESKTOP
                        viewModel.updateSettings { it.copy(layoutMode = next) }
                    },
                    PaletteEntry("cmd_close_all", "Close All Windows", "Clear all open workspaces", "delete", 0xFFF43F5E, "CMD") {
                        viewModel.closeAllWindows()
                    },
                )
            }

            WallpaperBackdrop(
                wallpaperId = settings.wallpaperId,
                brightnessPercent = telemetry.brightnessPercent,
            )

            if (isDesktopMode) {
                DesktopShell(viewModel = viewModel)
            } else {
                PortraitShell(viewModel = viewModel)
            }

            AppDrawerOverlay(
                visible = isDrawerOpen,
                apps = allApps,
                openWindows = windows,
                searchQuery = drawerSearch,
                isDesktopMode = isDesktopMode,
                onSearchChange = { viewModel.updateDrawerSearch(it) },
                onRefreshApps = { viewModel.refreshInstalledApps() },
                onAppClick = { app -> viewModel.openApp(app.id, isDesktopMode = isDesktopMode) },
                onAppLongClick = { app ->
                    viewModel.setDrawerOpen(false)
                    viewModel.showContextMenu(
                        ContextMenuRequest(
                            title = app.title,
                            offsetX = 160f,
                            offsetY = 180f,
                            actions = viewModel.buildAppContextActions(
                                app = app,
                                isDesktopMode = isDesktopMode,
                                isPinned = settings.pinnedAppIds.contains(app.id),
                            ),
                        )
                    )
                },
                onWindowSelect = { win ->
                    viewModel.focusWindow(win.windowId)
                    viewModel.setDrawerOpen(false)
                },
                onWindowClose = { win -> viewModel.closeWindow(win.windowId) },
                onDismiss = { viewModel.setDrawerOpen(false) },
            )

            SplitAppPickerOverlay(
                visible = isSplitPickerOpen,
                apps = allApps,
                isDesktopMode = isDesktopMode,
                onSelect = { app -> viewModel.handleSplitPick(app, isDesktopMode) },
                onDismiss = { viewModel.setSplitPickerOpen(false) },
            )

            CommandPaletteOverlay(
                visible = isCommandPaletteOpen,
                apps = allApps,
                systemCommands = paletteCommands,
                onSelectApp = { app -> viewModel.openApp(app.id, isDesktopMode) },
                onDismiss = { viewModel.setCommandPaletteOpen(false) },
            )

            CustomShadeOverlay(
                visible = isShadeOpen,
                telemetry = telemetry,
                notifications = notifications,
                audioState = audioState,
                layoutMode = settings.layoutMode,
                isDesktopMode = isDesktopMode,
                onDismiss = { viewModel.setShadeOpen(false) },
                onBrightnessChange = { viewModel.setBrightnessPercent(it) },
                onVolumeChange = { viewModel.setVolumePercent(it) },
                onToggleAudio = { viewModel.container.audioEngine.togglePlayPause() },
                onNextTrack = { viewModel.container.audioEngine.nextTrack() },
                onSwitchLayoutMode = {
                    val next = when (settings.layoutMode) {
                        LayoutMode.AUTO -> LayoutMode.DESKTOP
                        LayoutMode.DESKTOP -> LayoutMode.PORTRAIT
                        LayoutMode.PORTRAIT -> LayoutMode.AUTO
                    }
                    viewModel.updateSettings { it.copy(layoutMode = next) }
                    viewModel.showToast("Layout: ${next.label}")
                },
                onTileWindows = { viewModel.setSplitPickerOpen(true) },
                onLaunchApp = { appId -> viewModel.openApp(appId, isDesktopMode = isDesktopMode) },
                onDismissNotification = { viewModel.dismissNotification(it) },
                onClearNotifications = { viewModel.clearAllNotifications() },
            )

            ContextMenuOverlay(
                request = contextMenu,
                onDismiss = { viewModel.dismissContextMenu() },
            )

            AnimatedVisibility(
                visible = toastMsg != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp)
                    .zIndex(10000f),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = shell.windowSurface.copy(alpha = 0.94f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, shell.accent.copy(alpha = 0.7f)),
                    shadowElevation = 10.dp,
                ) {
                    Text(
                        text = toastMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
