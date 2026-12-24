package com.example.model

import androidx.compose.runtime.Immutable

object JiskiiCredits {
    const val PROJECT_NAME = "jiskii"
    const val VERSION = "1.0.0-strap"
    const val PACKAGE_CODE = "com.hunrutech.jiskii"
    const val DEV_ORG = "HUNRUTECH"
    const val DEV_ORG_GITHUB = "https://github.com/HUNRUTECH"
    const val DEV_LEAD = "Hunter zen RU"
    const val DEV_LEAD_GITHUB = "https://github.com/hunter-zen-ru"
}

enum class BuiltInAppId(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconKey: String,
    val accentHex: Long,
    val category: AppCategory,
    val defaultWidthDp: Float,
    val defaultHeightDp: Float,
) {
    TERMINAL(
        id = "builtin:terminal",
        title = "Terminal",
        subtitle = "jiskii-sh debug shell",
        iconKey = "terminal",
        accentHex = 0xFF10B981,
        category = AppCategory.DEVELOPER,
        defaultWidthDp = 580f,
        defaultHeightDp = 380f,
    ),
    HTML_BUILDER(
        id = "builtin:html_builder",
        title = "HTML Studio",
        subtitle = "HTML-to-App compiler",
        iconKey = "code",
        accentHex = 0xFF00D2FF,
        category = AppCategory.DEVELOPER,
        defaultWidthDp = 640f,
        defaultHeightDp = 420f,
    ),
    BROWSER(
        id = "builtin:browser",
        title = "Browser",
        subtitle = "WebKit + DevTools",
        iconKey = "globe",
        accentHex = 0xFF3B82F6,
        category = AppCategory.INTERNET,
        defaultWidthDp = 620f,
        defaultHeightDp = 410f,
    ),
    FILES(
        id = "builtin:files",
        title = "Files",
        subtitle = "jiskii_fs explorer",
        iconKey = "folder",
        accentHex = 0xFFF59E0B,
        category = AppCategory.SYSTEM,
        defaultWidthDp = 560f,
        defaultHeightDp = 380f,
    ),
    MUSIC(
        id = "builtin:music",
        title = "Synth Deck",
        subtitle = "Audio & synth player",
        iconKey = "music",
        accentHex = 0xFFA855F7,
        category = AppCategory.MEDIA,
        defaultWidthDp = 460f,
        defaultHeightDp = 360f,
    ),
    CALCULATOR(
        id = "builtin:calculator",
        title = "Calc Dev",
        subtitle = "Sci & programmer calc",
        iconKey = "calculate",
        accentHex = 0xFF06B6D4,
        category = AppCategory.UTILITIES,
        defaultWidthDp = 370f,
        defaultHeightDp = 430f,
    ),
    SETTINGS(
        id = "builtin:settings",
        title = "Settings",
        subtitle = "Shell & OS customizer",
        iconKey = "tune",
        accentHex = 0xFF64748B,
        category = AppCategory.SYSTEM,
        defaultWidthDp = 580f,
        defaultHeightDp = 400f,
    ),
    NETLAB(
        id = "builtin:netlab",
        title = "NetLab",
        subtitle = "Security & dev toolkit",
        iconKey = "shield",
        accentHex = 0xFF10B981,
        category = AppCategory.DEVELOPER,
        defaultWidthDp = 620f,
        defaultHeightDp = 420f,
    ),
}

enum class AppCategory(val label: String) {
    DEVELOPER("Developer"),
    INTERNET("Network"),
    MEDIA("Media"),
    UTILITIES("Utilities"),
    CUSTOM("Web Apps"),
    SYSTEM("System"),
    ANDROID("Installed"),
}

enum class AppSource {
    BUILTIN,
    CUSTOM_HTML,
    ANDROID_APP,
}

@Immutable
data class LauncherAppEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconKey: String,
    val accentHex: Long,
    val category: AppCategory,
    val source: AppSource,
    val defaultWidthDp: Float = 460f,
    val defaultHeightDp: Float = 360f,
    val packageName: String? = null,
    val customHtmlId: Long? = null,
    val htmlContent: String? = null,
    val showOnDesktop: Boolean = true,
)

enum class SnapMode {
    NONE,
    LEFT_HALF,
    RIGHT_HALF,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    MAXIMIZED,
}

@Immutable
data class WindowState(
    val windowId: String,
    val appId: String,
    val title: String,
    val iconKey: String,
    val accentHex: Long,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val zIndex: Int,
    val isMinimized: Boolean = false,
    val snapMode: SnapMode = SnapMode.NONE,
    val alwaysOnTop: Boolean = false,
    val customHtmlId: Long? = null,
    val restoreXDp: Float = xDp,
    val restoreYDp: Float = yDp,
    val restoreWidthDp: Float = widthDp,
    val restoreHeightDp: Float = heightDp,
    val workspaceIndex: Int = 0,
)

@Immutable
data class ShadeNotification(
    val id: Long,
    val appName: String,
    val title: String,
    val body: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val accentHex: Long = 0xFF00D2FF,
    val iconKey: String = "terminal",
)

@Immutable
data class ContextMenuAction(
    val id: String,
    val label: String,
    val iconKey: String,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit,
)

@Immutable
data class ContextMenuRequest(
    val title: String,
    val offsetX: Float,
    val offsetY: Float,
    val actions: List<ContextMenuAction>,
)

enum class LayoutMode(val label: String) {
    AUTO("Auto (Rotate)"),
    DESKTOP("GNOME Desktop"),
    PORTRAIT("NetHunter Mobile"),
}

enum class ThemePreset(val id: String, val label: String, val isDark: Boolean) {
    GNOME_ADWAITA("gnome", "GNOME Dark", true),
    NETHUNTER("nethunter", "NetHunter Obsidian", true),
    NORD("nord", "Nord Frost", true),
    MATRIX("matrix", "Matrix Phosphor", true),
    SOLAR_LIGHT("light", "Adwaita Light", false),
}

enum class WallpaperId(val id: String, val label: String) {
    GNOME_AURORA("gnome_aurora", "Alpine Aurora"),
    NETHUNTER_TOPO("nethunter_topo", "Obsidian Topo"),
    EMERALD_WAVES("emerald_waves", "Slate Emerald"),
    GRADIENT_DEEP("gradient_deep", "Deep Mesh"),
}

enum class AccentPreset(val id: String, val label: String, val colorHex: Long) {
    CYAN("cyan", "Electric Cyan", 0xFF00D2FF),
    EMERALD("emerald", "Terminal Emerald", 0xFF10B981),
    KALI_BLUE("kali", "Kali Blue", 0xFF3B82F6),
    AMBER("amber", "Amber Gold", 0xFFF59E0B),
    VIOLET("violet", "Violet Pulse", 0xFFA855F7),
    CORAL("coral", "Signal Coral", 0xFFF43F5E),
}

@Immutable
data class LauncherSettings(
    val layoutMode: LayoutMode = LayoutMode.AUTO,
    val themePreset: ThemePreset = ThemePreset.NETHUNTER,
    val wallpaperId: WallpaperId = WallpaperId.GNOME_AURORA,
    val accentPreset: AccentPreset = AccentPreset.CYAN,
    val dockScale: Float = 1.0f,
    val windowOpacity: Float = 0.94f,
    val fontScale: Float = 1.0f,
    val iconColumnsPortrait: Int = 4,
    val showDesktopLabels: Boolean = true,
    val mouseDoubleClickOpen: Boolean = false,
    val showClockSeconds: Boolean = true,
    val autoHideDock: Boolean = true,
    val pinnedAppIds: List<String> = listOf(
        BuiltInAppId.TERMINAL.id,
        BuiltInAppId.NETLAB.id,
        BuiltInAppId.HTML_BUILDER.id,
        BuiltInAppId.BROWSER.id,
        BuiltInAppId.FILES.id,
        BuiltInAppId.MUSIC.id,
        BuiltInAppId.CALCULATOR.id,
        BuiltInAppId.SETTINGS.id,
    ),
    val shellHostname: String = "jiskii-node",
    val shellUser: String = "hunru",
)

@Immutable
data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val ramUsedMb: Long = 0,
    val ramTotalMb: Long = 1,
    val storageFreeMb: Long = 0,
    val storageTotalMb: Long = 1,
    val networkType: String = "Offline",
    val isConnected: Boolean = false,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val localIp: String = "127.0.0.1",
    val brightnessPercent: Int = 78,
    val mediaVolumePercent: Int = 65,
    val uptimeLabel: String = "0m",
    val wifiEnabledHint: Boolean = true,
)

@Immutable
data class LogEntry(
    val id: Long,
    val timestamp: String,
    val level: String,
    val tag: String,
    val message: String,
)
