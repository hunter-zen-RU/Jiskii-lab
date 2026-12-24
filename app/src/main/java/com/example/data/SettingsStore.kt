package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPreset
import com.example.model.BuiltInAppId
import com.example.model.LauncherSettings
import com.example.model.LayoutMode
import com.example.model.ThemePreset
import com.example.model.WallpaperId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jiskiiDataStore by preferencesDataStore(name = "jiskii_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val layoutMode = stringPreferencesKey("layout_mode")
        val themePreset = stringPreferencesKey("theme_preset")
        val wallpaperId = stringPreferencesKey("wallpaper_id")
        val accentPreset = stringPreferencesKey("accent_preset")
        val dockScale = floatPreferencesKey("dock_scale")
        val windowOpacity = floatPreferencesKey("window_opacity")
        val fontScale = floatPreferencesKey("font_scale")
        val iconColumnsPortrait = intPreferencesKey("icon_columns_portrait")
        val showDesktopLabels = booleanPreferencesKey("show_desktop_labels")
        val mouseDoubleClick = booleanPreferencesKey("mouse_double_click")
        val showClockSeconds = booleanPreferencesKey("show_clock_seconds")
        val autoHideDock = booleanPreferencesKey("auto_hide_dock")
        val pinnedAppIds = stringPreferencesKey("pinned_app_ids")
        val shellHostname = stringPreferencesKey("shell_hostname")
        val shellUser = stringPreferencesKey("shell_user")
    }

    private val defaultPinned = listOf(
        BuiltInAppId.TERMINAL.id,
        BuiltInAppId.NETLAB.id,
        BuiltInAppId.HTML_BUILDER.id,
        BuiltInAppId.BROWSER.id,
        BuiltInAppId.FILES.id,
        BuiltInAppId.MUSIC.id,
        BuiltInAppId.CALCULATOR.id,
        BuiltInAppId.SETTINGS.id,
    )

    val settings: Flow<LauncherSettings> = context.jiskiiDataStore.data.map { prefs ->
        val pinnedRaw = prefs[Keys.pinnedAppIds]
        val pinned = if (pinnedRaw.isNullOrBlank()) {
            defaultPinned
        } else {
            pinnedRaw.split("|").filter { it.isNotBlank() }
        }
        LauncherSettings(
            layoutMode = prefs[Keys.layoutMode]?.let { name ->
                LayoutMode.entries.firstOrNull { it.name == name }
            } ?: LayoutMode.AUTO,
            themePreset = prefs[Keys.themePreset]?.let { id ->
                ThemePreset.entries.firstOrNull { it.id == id }
            } ?: ThemePreset.NETHUNTER,
            wallpaperId = prefs[Keys.wallpaperId]?.let { id ->
                WallpaperId.entries.firstOrNull { it.id == id }
            } ?: WallpaperId.GNOME_AURORA,
            accentPreset = prefs[Keys.accentPreset]?.let { id ->
                AccentPreset.entries.firstOrNull { it.id == id }
            } ?: AccentPreset.CYAN,
            dockScale = prefs[Keys.dockScale] ?: 1.0f,
            windowOpacity = prefs[Keys.windowOpacity] ?: 0.94f,
            fontScale = prefs[Keys.fontScale] ?: 1.0f,
            iconColumnsPortrait = prefs[Keys.iconColumnsPortrait] ?: 4,
            showDesktopLabels = prefs[Keys.showDesktopLabels] ?: true,
            mouseDoubleClickOpen = prefs[Keys.mouseDoubleClick] ?: false,
            showClockSeconds = prefs[Keys.showClockSeconds] ?: true,
            autoHideDock = prefs[Keys.autoHideDock] ?: true,
            pinnedAppIds = pinned,
            shellHostname = prefs[Keys.shellHostname] ?: "jiskii-node",
            shellUser = prefs[Keys.shellUser] ?: "hunru",
        )
    }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        context.jiskiiDataStore.edit { prefs ->
            val current = LauncherSettings(
                layoutMode = prefs[Keys.layoutMode]?.let { name ->
                    LayoutMode.entries.firstOrNull { it.name == name }
                } ?: LayoutMode.AUTO,
                themePreset = prefs[Keys.themePreset]?.let { id ->
                    ThemePreset.entries.firstOrNull { it.id == id }
                } ?: ThemePreset.NETHUNTER,
                wallpaperId = prefs[Keys.wallpaperId]?.let { id ->
                    WallpaperId.entries.firstOrNull { it.id == id }
                } ?: WallpaperId.GNOME_AURORA,
                accentPreset = prefs[Keys.accentPreset]?.let { id ->
                    AccentPreset.entries.firstOrNull { it.id == id }
                } ?: AccentPreset.CYAN,
                dockScale = prefs[Keys.dockScale] ?: 1.0f,
                windowOpacity = prefs[Keys.windowOpacity] ?: 0.94f,
                fontScale = prefs[Keys.fontScale] ?: 1.0f,
                iconColumnsPortrait = prefs[Keys.iconColumnsPortrait] ?: 4,
                showDesktopLabels = prefs[Keys.showDesktopLabels] ?: true,
                mouseDoubleClickOpen = prefs[Keys.mouseDoubleClick] ?: false,
                showClockSeconds = prefs[Keys.showClockSeconds] ?: true,
                autoHideDock = prefs[Keys.autoHideDock] ?: true,
                pinnedAppIds = prefs[Keys.pinnedAppIds]
                    ?.split("|")
                    ?.filter { it.isNotBlank() }
                    ?: defaultPinned,
                shellHostname = prefs[Keys.shellHostname] ?: "jiskii-node",
                shellUser = prefs[Keys.shellUser] ?: "hunru",
            )
            val next = transform(current)
            prefs[Keys.layoutMode] = next.layoutMode.name
            prefs[Keys.themePreset] = next.themePreset.id
            prefs[Keys.wallpaperId] = next.wallpaperId.id
            prefs[Keys.accentPreset] = next.accentPreset.id
            prefs[Keys.dockScale] = next.dockScale
            prefs[Keys.windowOpacity] = next.windowOpacity
            prefs[Keys.fontScale] = next.fontScale
            prefs[Keys.iconColumnsPortrait] = next.iconColumnsPortrait
            prefs[Keys.showDesktopLabels] = next.showDesktopLabels
            prefs[Keys.mouseDoubleClick] = next.mouseDoubleClickOpen
            prefs[Keys.showClockSeconds] = next.showClockSeconds
            prefs[Keys.autoHideDock] = next.autoHideDock
            prefs[Keys.pinnedAppIds] = next.pinnedAppIds.joinToString("|")
            prefs[Keys.shellHostname] = next.shellHostname
            prefs[Keys.shellUser] = next.shellUser
        }
    }

    suspend fun resetDefaults() {
        context.jiskiiDataStore.edit { it.clear() }
    }
}
