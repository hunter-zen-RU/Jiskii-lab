package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AudioPlaybackState
import com.example.model.BuiltInAppId
import com.example.model.DeviceTelemetry
import com.example.model.JiskiiCredits
import com.example.model.LayoutMode
import com.example.model.ShadeNotification
import com.example.ui.theme.LocalJiskiiColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CustomShadeOverlay(
    visible: Boolean,
    telemetry: DeviceTelemetry,
    notifications: List<ShadeNotification>,
    audioState: AudioPlaybackState,
    layoutMode: LayoutMode,
    isDesktopMode: Boolean,
    onDismiss: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleAudio: () -> Unit,
    onNextTrack: () -> Unit,
    onSwitchLayoutMode: () -> Unit,
    onTileWindows: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onDismissNotification: (Long) -> Unit,
    onClearNotifications: () -> Unit,
) {
    val shell = LocalJiskiiColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(onClick = onDismiss)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount < -18f) onDismiss()
                    }
                }
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = if (isDesktopMode) Alignment.TopCenter else Alignment.TopCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                color = shell.windowSurface.copy(alpha = 0.96f),
                tonalElevation = 10.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, shell.glassBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = SimpleDateFormat("EEEE, MMM d  •  HH:mm", Locale.US).format(Date()),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${JiskiiCredits.PROJECT_NAME} ${JiskiiCredits.VERSION}  •  IP ${telemetry.localIp}",
                                style = MaterialTheme.typography.labelSmall,
                                color = shell.accent,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = "Battery",
                                tint = if (telemetry.batteryPercent < 20) Color(0xFFF43F5E) else shell.terminalGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "${telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("shade_close_button"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close shade")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Quick Toggles Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ShadeTileButton(
                            modifier = Modifier.weight(1f),
                            icon = if (telemetry.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            label = telemetry.networkType,
                            sub = if (telemetry.isConnected) "Online" else "No Link",
                            active = telemetry.isConnected,
                            accent = shell.accent,
                            onClick = { onLaunchApp(BuiltInAppId.BROWSER.id) },
                        )
                        ShadeTileButton(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Computer,
                            label = if (isDesktopMode) "Desktop" else "NetHunter",
                            sub = layoutMode.label.substringBefore(" "),
                            active = true,
                            accent = Color(0xFF3B82F6),
                            onClick = onSwitchLayoutMode,
                        )
                        ShadeTileButton(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.GridView,
                            label = "Tile Win",
                            sub = "Split View",
                            active = false,
                            accent = Color(0xFF10B981),
                            onClick = {
                                onTileWindows()
                                onDismiss()
                            },
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ShadeTileButton(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Terminal,
                            label = "Shell",
                            sub = "Debug",
                            active = false,
                            accent = Color(0xFF10B981),
                            onClick = { onLaunchApp(BuiltInAppId.TERMINAL.id) },
                        )
                        ShadeTileButton(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Code,
                            label = "HTML Lab",
                            sub = "Build App",
                            active = false,
                            accent = shell.accent,
                            onClick = { onLaunchApp(BuiltInAppId.HTML_BUILDER.id) },
                        )
                        ShadeTileButton(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Tune,
                            label = "Settings",
                            sub = "Customize",
                            active = false,
                            accent = Color(0xFFF59E0B),
                            onClick = { onLaunchApp(BuiltInAppId.SETTINGS.id) },
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Brightness & Volume Sliders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Brightness6, null, tint = shell.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Slider(
                            value = telemetry.brightnessPercent.toFloat(),
                            onValueChange = { onBrightnessChange(it.toInt()) },
                            valueRange = 15f..100f,
                            colors = SliderDefaults.colors(thumbColor = shell.accent, activeTrackColor = shell.accent),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${telemetry.brightnessPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(38.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = shell.terminalGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Slider(
                            value = telemetry.mediaVolumePercent.toFloat(),
                            onValueChange = { onVolumeChange(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(thumbColor = shell.terminalGreen, activeTrackColor = shell.terminalGreen),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${telemetry.mediaVolumePercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(38.dp),
                        )
                    }

                    // Mini telemetry & audio deck
                    val track = audioState.queue.getOrNull(audioState.currentIndex)
                    if (track != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIconBadge(iconKey = "music", accentHex = track.accentHex, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${track.artist}  •  RAM ${telemetry.ramUsedMb}/${telemetry.ramTotalMb} MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = onToggleAudio) {
                                Icon(
                                    if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play or pause",
                                )
                            }
                            IconButton(onClick = onNextTrack) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // RAM quick telemetry strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Memory, null, tint = shell.accent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "CPU ${telemetry.cpuCores}c • Free ${telemetry.storageFreeMb} MB • Up ${telemetry.uptimeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (notifications.isNotEmpty()) {
                            TextButton(onClick = onClearNotifications) {
                                Text("Clear", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // Internal OS Notifications
                    if (notifications.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.NotificationsOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("No notifications", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(notifications, key = { it.id }) { notif ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f))
                                        .border(1.dp, shell.glassBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppIconBadge(iconKey = notif.iconKey, accentHex = notif.accentHex, size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${notif.appName}  •  ${notif.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = notif.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { onDismissNotification(notif.id) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss notification", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(44.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShadeTileButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    sub: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val bg = if (active) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val border = if (active) accent.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
