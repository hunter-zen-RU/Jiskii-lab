package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.data.BookmarkEntity
import com.example.data.CustomHtmlApp
import com.example.model.AppCategory
import com.example.model.AppSource
import com.example.model.BuiltInAppId
import com.example.model.ContextMenuAction
import com.example.model.ContextMenuRequest
import com.example.model.DeviceTelemetry
import com.example.model.JiskiiCredits
import com.example.model.LauncherAppEntry
import com.example.model.LauncherSettings
import com.example.model.ShadeNotification
import com.example.model.SnapMode
import com.example.model.WindowState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class JiskiiViewModel(val container: AppContainer) : ViewModel() {

    private val winSeq = AtomicInteger(1)
    private val zSeq = AtomicInteger(10)
    private val notifSeq = AtomicLong(1L)

    val settings: StateFlow<LauncherSettings> = container.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LauncherSettings())

    val customHtmlApps: StateFlow<List<CustomHtmlApp>> = container.repository.customHtmlApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = container.repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs = container.systemBridge.logs
    val audioState = container.audioEngine.state

    private val _installedApps = MutableStateFlow<List<LauncherAppEntry>>(emptyList())
    val installedApps: StateFlow<List<LauncherAppEntry>> = _installedApps.asStateFlow()

    val allApps: StateFlow<List<LauncherAppEntry>> = combine(customHtmlApps, installedApps) { htmlList, sysList ->
        val builtIn = BuiltInAppId.entries.map { b ->
            LauncherAppEntry(
                id = b.id,
                title = b.title,
                subtitle = b.subtitle,
                iconKey = b.iconKey,
                accentHex = b.accentHex,
                category = b.category,
                source = AppSource.BUILTIN,
                defaultWidthDp = b.defaultWidthDp,
                defaultHeightDp = b.defaultHeightDp,
                showOnDesktop = true,
            )
        }
        val customEntries = htmlList.map { h ->
            LauncherAppEntry(
                id = "html:${h.id}",
                title = h.name,
                subtitle = h.description.ifBlank { "HTML5 WebApp" },
                iconKey = h.iconKey,
                accentHex = h.accentHex,
                category = AppCategory.CUSTOM,
                source = AppSource.CUSTOM_HTML,
                defaultWidthDp = h.defaultWidthDp,
                defaultHeightDp = h.defaultHeightDp,
                customHtmlId = h.id,
                htmlContent = h.htmlContent,
                showOnDesktop = h.showOnDesktop,
            )
        }
        builtIn + customEntries + sysList
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _windows = MutableStateFlow<List<WindowState>>(emptyList())
    val windows: StateFlow<List<WindowState>> = _windows.asStateFlow()

    private val _selectedDesktopAppId = MutableStateFlow<String?>(null)
    val selectedDesktopAppId: StateFlow<String?> = _selectedDesktopAppId.asStateFlow()

    private val _editingHtmlAppId = MutableStateFlow<Long?>(null)
    val editingHtmlAppId: StateFlow<Long?> = _editingHtmlAppId.asStateFlow()

    private val _isShadeOpen = MutableStateFlow(false)
    val isShadeOpen: StateFlow<Boolean> = _isShadeOpen.asStateFlow()

    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    private val _isSplitPickerOpen = MutableStateFlow(false)
    val isSplitPickerOpen: StateFlow<Boolean> = _isSplitPickerOpen.asStateFlow()

    private val _isCommandPaletteOpen = MutableStateFlow(false)
    val isCommandPaletteOpen: StateFlow<Boolean> = _isCommandPaletteOpen.asStateFlow()

    private val _activeWorkspace = MutableStateFlow(0)
    val activeWorkspace: StateFlow<Int> = _activeWorkspace.asStateFlow()

    private val _drawerSearchQuery = MutableStateFlow("")
    val drawerSearchQuery: StateFlow<String> = _drawerSearchQuery.asStateFlow()

    private val _portraitActiveAppId = MutableStateFlow<String?>(null)
    val portraitActiveAppId: StateFlow<String?> = _portraitActiveAppId.asStateFlow()

    private val _portraitSplitAppId = MutableStateFlow<String?>(null)
    val portraitSplitAppId: StateFlow<String?> = _portraitSplitAppId.asStateFlow()

    private val _contextMenu = MutableStateFlow<ContextMenuRequest?>(null)
    val contextMenu: StateFlow<ContextMenuRequest?> = _contextMenu.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _desktopViewport = MutableStateFlow(Pair(960f, 540f))

    private val _telemetry = MutableStateFlow(container.systemBridge.readTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _notifications = MutableStateFlow(
        listOf(
            ShadeNotification(
                id = notifSeq.getAndIncrement(),
                appName = "jiskii OS",
                title = "System Ready — ${JiskiiCredits.VERSION}",
                body = "Built by ${JiskiiCredits.DEV_ORG} & ${JiskiiCredits.DEV_LEAD}. Pull down shade anytime for quick controls.",
                accentHex = 0xFF00D2FF,
                iconKey = "rocket",
            ),
            ShadeNotification(
                id = notifSeq.getAndIncrement(),
                appName = "HTML Studio",
                title = "Custom WebApps active",
                body = "Starter apps pinned to Desktop & Portrait Home. Open HTML Studio to build or import .html apps.",
                accentHex = 0xFF10B981,
                iconKey = "code",
            ),
        )
    )
    val notifications: StateFlow<List<ShadeNotification>> = _notifications.asStateFlow()

    init {
        viewModelScope.launch {
            container.repository.seedDefaultsIfEmpty()
            _installedApps.value = container.systemBridge.queryInstalledLaunchableApps()
            container.systemBridge.log("I", "PKG", "Indexed ${_installedApps.value.size} installed Android apps")
        }
        viewModelScope.launch {
            while (true) {
                val base = container.systemBridge.readTelemetry()
                _telemetry.value = base.copy(brightnessPercent = _telemetry.value.brightnessPercent)
                delay(4000L)
            }
        }
    }

    fun updateDesktopViewport(widthDp: Float, heightDp: Float) {
        if (widthDp > 100f && heightDp > 100f) {
            _desktopViewport.value = Pair(widthDp, heightDp)
        }
    }

    fun setShadeOpen(open: Boolean) {
        _isShadeOpen.value = open
        if (open) _contextMenu.value = null
    }

    fun setDrawerOpen(open: Boolean) {
        _isDrawerOpen.value = open
        if (!open) _drawerSearchQuery.value = ""
        if (open) {
            _contextMenu.value = null
            _isSplitPickerOpen.value = false
            _isCommandPaletteOpen.value = false
        }
    }

    fun setSplitPickerOpen(open: Boolean) {
        _isSplitPickerOpen.value = open
        if (open) {
            _isDrawerOpen.value = false
            _isShadeOpen.value = false
            _isCommandPaletteOpen.value = false
            _contextMenu.value = null
        }
    }

    fun setCommandPaletteOpen(open: Boolean) {
        _isCommandPaletteOpen.value = open
        if (open) {
            _isDrawerOpen.value = false
            _isShadeOpen.value = false
            _isSplitPickerOpen.value = false
            _contextMenu.value = null
        }
    }

    fun toggleCommandPalette() {
        setCommandPaletteOpen(!_isCommandPaletteOpen.value)
    }

    fun switchWorkspace(index: Int) {
        val safe = index.coerceIn(0, 2)
        _activeWorkspace.value = safe
        val names = listOf("DEV", "SEC", "WEB")
        showToast("Workspace ${safe + 1}: ${names[safe]}")
    }

    fun toggleScratchpadTerminal(isDesktopMode: Boolean) {
        val termId = BuiltInAppId.TERMINAL.id
        if (!isDesktopMode) {
            if (_portraitActiveAppId.value == termId) {
                _portraitActiveAppId.value = null
            } else {
                openApp(termId, false)
            }
            return
        }
        val existing = _windows.value.firstOrNull { it.appId == termId }
        if (existing != null && !existing.isMinimized && existing.workspaceIndex == _activeWorkspace.value) {
            minimizeWindow(existing.windowId)
        } else if (existing != null) {
            val nextZ = zSeq.incrementAndGet()
            _windows.value = _windows.value.map {
                if (it.windowId == existing.windowId) {
                    it.copy(isMinimized = false, workspaceIndex = _activeWorkspace.value, zIndex = nextZ)
                } else it
            }
        } else {
            openApp(termId, true, SnapMode.NONE)
        }
    }

    fun handleSplitPick(app: LauncherAppEntry, isDesktopMode: Boolean) {
        _isSplitPickerOpen.value = false
        if (app.source == AppSource.ANDROID_APP && app.packageName != null) {
            val ok = container.systemBridge.launchAndroidApp(app.packageName, adjacentSplit = true)
            if (ok) showToast("Opening ${app.title} in Android split")
            else showToast("Cannot open ${app.title}")
            return
        }
        if (!isDesktopMode) {
            if (_portraitActiveAppId.value == null) {
                openApp(app.id, false)
            } else {
                openApp(app.id, false, asPortraitSplit = true)
            }
            return
        }
        val ws = _activeWorkspace.value
        val visibleInWs = _windows.value.filter { !it.isMinimized && it.workspaceIndex == ws }.sortedByDescending { it.zIndex }
        if (visibleInWs.isEmpty()) {
            openApp(app.id, true, SnapMode.LEFT_HALF)
        } else {
            val primary = visibleInWs.first()
            if (primary.appId != app.id) {
                setSnapMode(primary.windowId, SnapMode.LEFT_HALF)
            }
            openApp(app.id, true, SnapMode.RIGHT_HALF)
        }
    }

    fun updateDrawerSearch(q: String) {
        _drawerSearchQuery.value = q
    }

    fun showContextMenu(req: ContextMenuRequest?) {
        _contextMenu.value = req
    }

    fun dismissContextMenu() {
        _contextMenu.value = null
    }

    fun selectDesktopIcon(appId: String?) {
        _selectedDesktopAppId.value = appId
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
        container.systemBridge.log("I", "SHELL", msg)
        viewModelScope.launch {
            delay(2600L)
            if (_toastMessage.value == msg) _toastMessage.value = null
        }
    }

    fun pushNotification(appName: String, title: String, body: String, accentHex: Long = 0xFF00D2FF, iconKey: String = "terminal") {
        val n = ShadeNotification(
            id = notifSeq.getAndIncrement(),
            appName = appName,
            title = title,
            body = body,
            accentHex = accentHex,
            iconKey = iconKey,
        )
        _notifications.value = (listOf(n) + _notifications.value).take(20)
        container.systemBridge.log("I", "NOTIF", "[$appName] $title")
    }

    fun dismissNotification(id: Long) {
        _notifications.value = _notifications.value.filterNot { it.id == id }
    }

    fun clearAllNotifications() {
        _notifications.value = emptyList()
    }

    fun setBrightnessPercent(pct: Int) {
        _telemetry.value = _telemetry.value.copy(brightnessPercent = pct.coerceIn(15, 100))
    }

    fun setVolumePercent(pct: Int) {
        container.systemBridge.setMediaVolumePercent(pct)
        _telemetry.value = _telemetry.value.copy(mediaVolumePercent = pct.coerceIn(0, 100))
    }

    fun refreshInstalledApps(showToastMessage: Boolean = true) {
        viewModelScope.launch {
            val updated = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                container.systemBridge.queryInstalledLaunchableApps()
            }
            _installedApps.value = updated
            if (showToastMessage) {
                showToast("Indexed ${updated.size} phone apps")
            }
        }
    }

    fun openAppInfo(packageName: String) {
        val ok = container.systemBridge.openAppInfoSettings(packageName)
        if (!ok) showToast("Cannot open app info")
    }

    fun findAppById(appId: String): LauncherAppEntry? = allApps.value.firstOrNull { it.id == appId }

    fun openApp(
        appId: String,
        isDesktopMode: Boolean,
        snapMode: SnapMode = SnapMode.NONE,
        asPortraitSplit: Boolean = false,
    ) {
        val app = findAppById(appId) ?: return
        _isDrawerOpen.value = false
        _isShadeOpen.value = false
        _contextMenu.value = null

        if (app.source == AppSource.ANDROID_APP && app.packageName != null) {
            val ok = container.systemBridge.launchAndroidApp(app.packageName)
            if (!ok) showToast("Cannot open ${app.title}")
            return
        }

        if (!isDesktopMode) {
            if (asPortraitSplit && _portraitActiveAppId.value != null && _portraitActiveAppId.value != appId) {
                _portraitSplitAppId.value = appId
            } else {
                _portraitActiveAppId.value = appId
                if (_portraitSplitAppId.value == appId) _portraitSplitAppId.value = null
            }
            // Keep window registry synced for `ps` debug command
            ensureWindowEntry(app, SnapMode.NONE)
            container.systemBridge.log("I", "WM", "Focused ${app.title} (mobile)")
            return
        }

        val existing = _windows.value.firstOrNull { it.appId == appId }
        if (existing != null) {
            val nextZ = zSeq.incrementAndGet()
            _windows.value = _windows.value.map { w ->
                if (w.windowId == existing.windowId) {
                    w.copy(
                        isMinimized = false,
                        workspaceIndex = _activeWorkspace.value,
                        zIndex = if (w.alwaysOnTop) nextZ + 500 else nextZ,
                        snapMode = if (snapMode != SnapMode.NONE) snapMode else w.snapMode,
                    )
                } else w
            }
            container.systemBridge.log("I", "WM", "Restored window ${app.title}")
            return
        }

        ensureWindowEntry(app, snapMode)
    }

    private fun ensureWindowEntry(app: LauncherAppEntry, snapMode: SnapMode) {
        if (_windows.value.any { it.appId == app.id }) return
        val (vw, vh) = _desktopViewport.value
        val w = app.defaultWidthDp.coerceIn(280f, (vw - 24f).coerceAtLeast(300f))
        val h = app.defaultHeightDp.coerceIn(220f, (vh - 24f).coerceAtLeast(240f))
        val cascade = (_windows.value.size % 6) * 26f
        val x = (90f + cascade).coerceAtMost((vw - w - 12f).coerceAtLeast(12f))
        val y = (24f + cascade).coerceAtMost((vh - h - 12f).coerceAtLeast(12f))
        val next = WindowState(
            windowId = "win_${winSeq.getAndIncrement()}",
            appId = app.id,
            title = app.title,
            iconKey = app.iconKey,
            accentHex = app.accentHex,
            xDp = x,
            yDp = y,
            widthDp = w,
            heightDp = h,
            zIndex = zSeq.incrementAndGet(),
            snapMode = snapMode,
            customHtmlId = app.customHtmlId,
            workspaceIndex = _activeWorkspace.value,
        )
        _windows.value = _windows.value + next
        container.systemBridge.log("I", "WM", "Spawned ${next.windowId} (${app.title})")
    }

    fun closePortraitApp() {
        if (_portraitSplitAppId.value != null) {
            _portraitSplitAppId.value = null
        } else {
            _portraitActiveAppId.value = null
        }
    }

    fun closePortraitPrimaryOnly() {
        if (_portraitSplitAppId.value != null) {
            _portraitActiveAppId.value = _portraitSplitAppId.value
            _portraitSplitAppId.value = null
        } else {
            _portraitActiveAppId.value = null
        }
    }

    fun closePortraitSplit() {
        _portraitSplitAppId.value = null
    }

    fun focusWindow(windowId: String) {
        val nextZ = zSeq.incrementAndGet()
        _windows.value = _windows.value.map { w ->
            if (w.windowId == windowId) w.copy(zIndex = if (w.alwaysOnTop) nextZ + 500 else nextZ, isMinimized = false)
            else w
        }
    }

    fun closeWindow(windowId: String) {
        val removed = _windows.value.firstOrNull { it.windowId == windowId }
        _windows.value = _windows.value.filterNot { it.windowId == windowId }
        if (removed != null) {
            if (_portraitActiveAppId.value == removed.appId) _portraitActiveAppId.value = null
            if (_portraitSplitAppId.value == removed.appId) _portraitSplitAppId.value = null
            container.systemBridge.log("I", "WM", "Closed ${removed.windowId} (${removed.title})")
        }
    }

    fun closeWindowByAppId(appId: String) {
        val target = _windows.value.firstOrNull { it.appId == appId } ?: return
        closeWindow(target.windowId)
    }

    fun closeAllWindows() {
        _windows.value = emptyList()
        _portraitActiveAppId.value = null
        _portraitSplitAppId.value = null
        showToast("Closed all windows")
    }

    fun minimizeWindow(windowId: String) {
        _windows.value = _windows.value.map { if (it.windowId == windowId) it.copy(isMinimized = true) else it }
    }

    fun minimizeAll() {
        _windows.value = _windows.value.map { it.copy(isMinimized = true) }
    }

    private val _dragSnapPreview = MutableStateFlow(SnapMode.NONE)
    val dragSnapPreview: StateFlow<SnapMode> = _dragSnapPreview.asStateFlow()

    fun setDragSnapPreview(mode: SnapMode) {
        _dragSnapPreview.value = mode
    }

    fun toggleMaximize(windowId: String) {
        val nextZ = zSeq.incrementAndGet()
        _windows.value = _windows.value.map { w ->
            if (w.windowId == windowId) {
                if (w.snapMode == SnapMode.MAXIMIZED) {
                    w.copy(
                        snapMode = SnapMode.NONE,
                        xDp = w.restoreXDp,
                        yDp = w.restoreYDp,
                        widthDp = w.restoreWidthDp,
                        heightDp = w.restoreHeightDp,
                        zIndex = nextZ,
                        isMinimized = false,
                    )
                } else {
                    val saveRestore = w.snapMode == SnapMode.NONE
                    w.copy(
                        snapMode = SnapMode.MAXIMIZED,
                        restoreXDp = if (saveRestore) w.xDp else w.restoreXDp,
                        restoreYDp = if (saveRestore) w.yDp else w.restoreYDp,
                        restoreWidthDp = if (saveRestore) w.widthDp else w.restoreWidthDp,
                        restoreHeightDp = if (saveRestore) w.heightDp else w.restoreHeightDp,
                        zIndex = nextZ,
                        isMinimized = false,
                    )
                }
            } else w
        }
    }

    fun setSnapMode(windowId: String, snapMode: SnapMode) {
        val nextZ = zSeq.incrementAndGet()
        _windows.value = _windows.value.map { w ->
            if (w.windowId == windowId) {
                if (snapMode == SnapMode.NONE) {
                    w.copy(
                        snapMode = SnapMode.NONE,
                        xDp = w.restoreXDp,
                        yDp = w.restoreYDp,
                        widthDp = w.restoreWidthDp,
                        heightDp = w.restoreHeightDp,
                        zIndex = nextZ,
                        isMinimized = false,
                    )
                } else {
                    val saveRestore = w.snapMode == SnapMode.NONE
                    w.copy(
                        snapMode = snapMode,
                        restoreXDp = if (saveRestore) w.xDp else w.restoreXDp,
                        restoreYDp = if (saveRestore) w.yDp else w.restoreYDp,
                        restoreWidthDp = if (saveRestore) w.widthDp else w.restoreWidthDp,
                        restoreHeightDp = if (saveRestore) w.heightDp else w.restoreHeightDp,
                        zIndex = nextZ,
                        isMinimized = false,
                    )
                }
            } else w
        }
    }

    fun toggleAlwaysOnTop(windowId: String) {
        val nextZ = zSeq.incrementAndGet()
        _windows.value = _windows.value.map { w ->
            if (w.windowId == windowId) {
                val pinned = !w.alwaysOnTop
                w.copy(alwaysOnTop = pinned, zIndex = if (pinned) nextZ + 500 else nextZ)
            } else w
        }
    }

    fun moveWindow(windowId: String, dxDp: Float, dyDp: Float) {
        val (vw, vh) = _desktopViewport.value
        _windows.value = _windows.value.map { w ->
            if (w.windowId == windowId && w.snapMode == SnapMode.NONE) {
                val nx = (w.xDp + dxDp).coerceIn(-w.widthDp + 96f, vw - 60f)
                val ny = (w.yDp + dyDp).coerceIn(0f, vh - 44f)
                w.copy(xDp = nx, yDp = ny)
            } else w
        }
    }

    fun resizeWindow(windowId: String, dwDp: Float, dhDp: Float) {
        val (vw, vh) = _desktopViewport.value
        _windows.value = _windows.value.map { w ->
            if (w.windowId == windowId && w.snapMode == SnapMode.NONE) {
                val nw = (w.widthDp + dwDp).coerceIn(260f, vw - 16f)
                val nh = (w.heightDp + dhDp).coerceIn(200f, vh - 16f)
                w.copy(widthDp = nw, heightDp = nh)
            } else w
        }
    }

    fun tileWindowsSideBySide() {
        val visible = _windows.value.filterNot { it.isMinimized }.sortedByDescending { it.zIndex }
        if (visible.isEmpty()) {
            showToast("Open 2+ apps to tile side by side")
            return
        }
        val updates = when (visible.size) {
            1 -> mapOf(visible[0].windowId to SnapMode.MAXIMIZED)
            2 -> mapOf(
                visible[0].windowId to SnapMode.LEFT_HALF,
                visible[1].windowId to SnapMode.RIGHT_HALF,
            )
            3 -> mapOf(
                visible[0].windowId to SnapMode.LEFT_HALF,
                visible[1].windowId to SnapMode.TOP_RIGHT,
                visible[2].windowId to SnapMode.BOTTOM_RIGHT,
            )
            else -> mapOf(
                visible[0].windowId to SnapMode.TOP_LEFT,
                visible[1].windowId to SnapMode.TOP_RIGHT,
                visible[2].windowId to SnapMode.BOTTOM_LEFT,
                visible[3].windowId to SnapMode.BOTTOM_RIGHT,
            )
        }
        _windows.value = _windows.value.map { w ->
            val mode = updates[w.windowId]
            if (mode != null) w.copy(snapMode = mode, isMinimized = false) else w
        }
        showToast("Tiled ${updates.size} window(s)")
    }

    fun cascadeWindows() {
        val (vw, vh) = _desktopViewport.value
        _windows.value = _windows.value.mapIndexed { idx, w ->
            val offset = (idx % 6) * 28f
            val nw = w.widthDp.coerceIn(320f, (vw - 120f).coerceAtLeast(320f))
            val nh = w.heightDp.coerceIn(240f, (vh - 64f).coerceAtLeast(240f))
            w.copy(
                snapMode = SnapMode.NONE,
                isMinimized = false,
                xDp = (84f + offset).coerceAtMost((vw - nw - 12f).coerceAtLeast(12f)),
                yDp = (20f + offset).coerceAtMost((vh - nh - 12f).coerceAtLeast(12f)),
                zIndex = zSeq.incrementAndGet(),
            )
        }
    }

    fun toggleDockPin(appId: String) {
        viewModelScope.launch {
            container.settingsStore.update { cur ->
                val list = cur.pinnedAppIds.toMutableList()
                if (list.contains(appId)) list.remove(appId) else list.add(appId)
                cur.copy(pinnedAppIds = list)
            }
        }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { container.settingsStore.update(transform) }
    }

    fun resetSettings() {
        viewModelScope.launch {
            container.settingsStore.resetDefaults()
            showToast("Settings restored to defaults")
        }
    }

    fun editHtmlApp(id: Long?, isDesktopMode: Boolean) {
        _editingHtmlAppId.value = id
        openApp(BuiltInAppId.HTML_BUILDER.id, isDesktopMode)
    }

    fun clearEditingHtmlAppId() {
        _editingHtmlAppId.value = null
    }

    fun saveCustomHtmlApp(app: CustomHtmlApp, pinToDock: Boolean, openAfterSave: Boolean, isDesktopMode: Boolean) {
        viewModelScope.launch {
            val savedId = container.repository.saveHtmlApp(app)
            val appEntryId = "html:$savedId"
            if (pinToDock && !settings.value.pinnedAppIds.contains(appEntryId)) {
                container.settingsStore.update { cur ->
                    cur.copy(pinnedAppIds = cur.pinnedAppIds + appEntryId)
                }
            }
            pushNotification(
                appName = "HTML Studio",
                title = "Compiled ${app.name}",
                body = "Icon deployed to Desktop & Portrait Home (jiskii_fs/WebApps).",
                accentHex = app.accentHex,
                iconKey = app.iconKey,
            )
            showToast("Pinned ${app.name} to Home")
            if (openAfterSave) {
                delay(120L)
                openApp(appEntryId, isDesktopMode)
            }
        }
    }

    fun deleteCustomHtmlApp(id: Long) {
        viewModelScope.launch {
            val appEntryId = "html:$id"
            closeWindowByAppId(appEntryId)
            container.repository.deleteHtmlApp(id)
            container.settingsStore.update { cur ->
                cur.copy(pinnedAppIds = cur.pinnedAppIds.filterNot { it == appEntryId })
            }
            showToast("Removed custom HTML app")
        }
    }

    fun addBookmark(title: String, url: String) {
        viewModelScope.launch { container.repository.addBookmark(title, url) }
    }

    fun removeBookmark(id: Long) {
        viewModelScope.launch { container.repository.removeBookmark(id) }
    }

    fun buildAppContextActions(
        app: LauncherAppEntry,
        isDesktopMode: Boolean,
        isPinned: Boolean,
    ): List<ContextMenuAction> {
        val list = mutableListOf<ContextMenuAction>()
        list += ContextMenuAction("open", "Open", "rocket") { openApp(app.id, isDesktopMode) }
        if (app.source != AppSource.ANDROID_APP) {
            if (isDesktopMode) {
                list += ContextMenuAction("snap_l", "Open Left Half", "split_left") { openApp(app.id, true, SnapMode.LEFT_HALF) }
                list += ContextMenuAction("snap_r", "Open Right Half", "split_right") { openApp(app.id, true, SnapMode.RIGHT_HALF) }
            } else {
                list += ContextMenuAction("split", "Open in Split View", "split_left") { openApp(app.id, false, asPortraitSplit = true) }
            }
        }
        list += ContextMenuAction(
            id = "pin",
            label = if (isPinned) "Unpin from Dock / Home" else "Pin to Dock / Home",
            iconKey = if (isPinned) "unpin" else "pin",
        ) { toggleDockPin(app.id) }

        if (app.source == AppSource.ANDROID_APP && app.packageName != null) {
            list += ContextMenuAction("app_info", "App Info", "info") {
                openAppInfo(app.packageName)
            }
        }

        if (app.source == AppSource.CUSTOM_HTML && app.customHtmlId != null) {
            list += ContextMenuAction("edit_html", "Edit in HTML Studio", "code") {
                editHtmlApp(app.customHtmlId, isDesktopMode)
            }
            list += ContextMenuAction("del_html", "Delete WebApp", "delete", isDestructive = true) {
                deleteCustomHtmlApp(app.customHtmlId)
            }
        }
        return list
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JiskiiViewModel(container) as T
        }
    }
}
