package com.example.ui.apps

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.OverlayDockService
import com.example.model.AccentPreset
import com.example.model.JiskiiCredits
import com.example.model.LayoutMode
import com.example.model.ThemePreset
import com.example.model.WallpaperId
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.LocalJiskiiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun SettingsApp(viewModel: JiskiiViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val shell = LocalJiskiiColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Layout mode selector
        SectionHeader(Icons.Rounded.Code, "Shell Layout Mode", shell.accent)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LayoutMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.layoutMode == mode,
                    onClick = { viewModel.updateSettings { it.copy(layoutMode = mode) } },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("settings_layout_${mode.name}"),
                )
            }
        }

        // Theme presets
        SectionHeader(Icons.Rounded.Palette, "Theme Preset", shell.accent)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemePreset.entries.forEach { preset ->
                FilterChip(
                    selected = settings.themePreset == preset,
                    onClick = { viewModel.updateSettings { it.copy(themePreset = preset) } },
                    label = { Text(preset.label) },
                )
            }
        }

        // Accent color swatches
        Text("Accent Color", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AccentPreset.entries.forEach { accent ->
                val sel = settings.accentPreset == accent
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(accent.colorHex))
                        .border(if (sel) 3.dp else 1.dp, if (sel) Color.White else Color.Transparent, CircleShape)
                        .clickable { viewModel.updateSettings { it.copy(accentPreset = accent) } }
                        .testTag("settings_accent_${accent.id}"),
                )
            }
        }

        // Wallpaper selector
        Text("Wallpaper", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WallpaperId.entries.forEach { wp ->
                FilterChip(
                    selected = settings.wallpaperId == wp,
                    onClick = { viewModel.updateSettings { it.copy(wallpaperId = wp) } },
                    label = { Text(wp.label) },
                )
            }
        }

        HorizontalDivider(color = shell.glassBorder.copy(alpha = 0.4f))

        // Sliders
        SettingSlider("Dock Scale", settings.dockScale, 0.8f..1.25f, "${(settings.dockScale * 100).toInt()}%", shell.accent) { v ->
            viewModel.updateSettings { it.copy(dockScale = v) }
        }
        SettingSlider("Window Opacity", settings.windowOpacity, 0.78f..1.0f, "${(settings.windowOpacity * 100).toInt()}%", shell.accent) { v ->
            viewModel.updateSettings { it.copy(windowOpacity = v) }
        }
        SettingSlider("Typography Scale", settings.fontScale, 0.9f..1.18f, "${(settings.fontScale * 100).toInt()}%", shell.accent) { v ->
            viewModel.updateSettings { it.copy(fontScale = v) }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Show Desktop Icon Labels", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = settings.showDesktopLabels, onCheckedChange = { c -> viewModel.updateSettings { it.copy(showDesktopLabels = c) } })
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Mouse Double-Click to Open Desktop Icons", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = settings.mouseDoubleClickOpen, onCheckedChange = { c -> viewModel.updateSettings { it.copy(mouseDoubleClickOpen = c) } })
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Collapse Dock to Activation Bar", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = settings.autoHideDock, onCheckedChange = { c -> viewModel.updateSettings { it.copy(autoHideDock = c) } })
        }

        // System Overlay Dock over other apps
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        var overlayGranted by remember { mutableStateOf(OverlayDockService.canDrawOverlays(context)) }
        var overlayRunning by remember { mutableStateOf(OverlayDockService.isRunning) }
        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    overlayGranted = OverlayDockService.canDrawOverlays(context)
                    overlayRunning = OverlayDockService.isRunning
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            overlayRunning = OverlayDockService.start(context)
            viewModel.showToast(if (overlayRunning) "Floating activation bar enabled over apps" else "Grant overlay permission first")
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(shell.accent.copy(alpha = 0.12f))
                .border(1.dp, shell.accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Display Dock Over Other Apps", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (overlayGranted) "System overlay ready (hover/tap bottom bar)" else "Requires 'Display over other apps' permission",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = {
                    overlayGranted = OverlayDockService.canDrawOverlays(context)
                    if (!overlayGranted) {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        viewModel.showToast("Allow jiskii to display over other apps")
                    } else if (overlayRunning) {
                        OverlayDockService.stop(context)
                        overlayRunning = false
                        viewModel.showToast("Overlay activation bar stopped")
                    } else {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            overlayRunning = OverlayDockService.start(context)
                            viewModel.showToast(if (overlayRunning) "Floating activation bar active" else "Could not start overlay")
                        }
                    }
                },
                modifier = Modifier.testTag("settings_overlay_dock_button"),
            ) {
                Text(
                    when {
                        !overlayGranted -> "Allow"
                        overlayRunning -> "Stop"
                        else -> "Enable"
                    }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Show Seconds in Top Panel Clock", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = settings.showClockSeconds, onCheckedChange = { c -> viewModel.updateSettings { it.copy(showClockSeconds = c) } })
        }

        HorizontalDivider(color = shell.glassBorder.copy(alpha = 0.4f))

        SectionHeader(Icons.Rounded.Terminal, "Shell Identity", shell.accent)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = settings.shellUser,
                onValueChange = { u -> viewModel.updateSettings { it.copy(shellUser = u.take(16)) } },
                label = { Text("User") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = settings.shellHostname,
                onValueChange = { h -> viewModel.updateSettings { it.copy(shellHostname = h.take(20)) } },
                label = { Text("Hostname") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        OutlinedButton(
            onClick = { viewModel.resetSettings() },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Reset Shell Defaults")
        }

        HorizontalDivider(color = shell.glassBorder.copy(alpha = 0.4f))

        // About & Credits card
        SectionHeader(Icons.Rounded.Info, "About ${JiskiiCredits.PROJECT_NAME}", shell.accent)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(shell.terminalBg)
                .border(1.dp, shell.glassBorder.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Project: ${JiskiiCredits.PROJECT_NAME}", fontFamily = MonoFontFamily, color = shell.accent)
            Text("Version: ${JiskiiCredits.VERSION}", fontFamily = MonoFontFamily, color = Color(0xFFE2E8F0))
            Text("Code: ${JiskiiCredits.PACKAGE_CODE}", fontFamily = MonoFontFamily, color = Color(0xFF94A3B8))
            Spacer(Modifier.height(4.dp))
            Text("Developers:", fontFamily = MonoFontFamily, color = shell.terminalGreen)
            Text("• ${JiskiiCredits.DEV_ORG} (${JiskiiCredits.DEV_ORG_GITHUB})", fontFamily = MonoFontFamily, color = Color(0xFFE2E8F0))
            Text("• ${JiskiiCredits.DEV_LEAD} (${JiskiiCredits.DEV_LEAD_GITHUB})", fontFamily = MonoFontFamily, color = Color(0xFFE2E8F0))
        }
    }
}

@Composable
private fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    badge: String,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(badge, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
        )
    }
}
