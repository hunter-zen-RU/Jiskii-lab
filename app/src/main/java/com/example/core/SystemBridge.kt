package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import com.example.model.AppCategory
import com.example.model.AppSource
import com.example.model.DeviceTelemetry
import com.example.model.LauncherAppEntry
import com.example.model.LogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Inet4Address
import java.net.NetworkInterface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class SystemBridge(private val context: Context) {
    private val bootTimeMs = System.currentTimeMillis()
    private val logSeq = AtomicLong(1L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    init {
        log("I", "KERNEL", "jiskii OS 1.0.0-strap initialized (com.hunrutech.jiskii)")
        log("I", "SHELL", "Maintainers: HUNRUTECH & Hunter zen RU")
        log("D", "WM", "Adaptive window manager online (GNOME + NetHunter)")
    }

    fun log(level: String, tag: String, message: String) {
        val entry = LogEntry(
            id = logSeq.getAndIncrement(),
            timestamp = timeFormat.format(Date()),
            level = level,
            tag = tag,
            message = message,
        )
        _logs.value = (_logs.value + entry).takeLast(250)
    }

    fun clearLogs() {
        _logs.value = emptyList()
        log("I", "LOGCAT", "Runtime log buffer cleared")
    }

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 100
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalRamMb = (mi.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val availRamMb = mi.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalDiskMb = (stat.totalBytes / (1024L * 1024L)).coerceAtLeast(1L)
        val freeDiskMb = stat.availableBytes / (1024L * 1024L)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNet = cm.activeNetwork
        val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val netType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Connected"
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volPct = (curVol * 100 / maxVol).coerceIn(0, 100)

        val sessionMins = ((System.currentTimeMillis() - bootTimeMs) / 60000L).coerceAtLeast(0L)
        val uptimeLabel = if (sessionMins < 60) "${sessionMins}m" else "${sessionMins / 60}h ${sessionMins % 60}m"

        return DeviceTelemetry(
            batteryPercent = pct.coerceIn(0, 100),
            isCharging = charging,
            ramUsedMb = usedRamMb,
            ramTotalMb = totalRamMb,
            storageFreeMb = freeDiskMb,
            storageTotalMb = totalDiskMb,
            networkType = netType,
            isConnected = connected,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            localIp = resolveLocalIp(),
            mediaVolumePercent = volPct,
            uptimeLabel = uptimeLabel,
            wifiEnabledHint = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
        )
    }

    fun setMediaVolumePercent(percent: Int) {
        runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = (maxVol * percent.coerceIn(0, 100) / 100f).toInt().coerceIn(0, maxVol)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun resolveLocalIp(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return@runCatching addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
            "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }

    fun getNetworkInterfaceSummary(): String {
        return buildString {
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    val addrs = nif.inetAddresses.toList().mapNotNull { it.hostAddress }
                    if (addrs.isNotEmpty()) {
                        appendLine("${nif.name}: ${if (nif.isUp) "UP" else "DOWN"} mtu=${nif.mtu}")
                        addrs.forEach { appendLine("    inet $it") }
                    }
                }
            }.onFailure {
                appendLine("error reading interfaces: ${it.message}")
            }
        }.ifBlank { "No active interfaces reported." }
    }

    fun queryInstalledLaunchableApps(): List<LauncherAppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        val selfPkg = context.packageName
        val palette = listOf(0xFF3B82F6L, 0xFF06B6D4L, 0xFF10B981L, 0xFF8B5CF6L, 0xFFF59E0BL, 0xFFF43F5EL)
        return resolved
            .filter { it.activityInfo.packageName != selfPkg }
            .distinctBy { it.activityInfo.packageName }
            .mapIndexed { idx, info ->
                val label = info.loadLabel(pm).toString()
                val pkg = info.activityInfo.packageName
                LauncherAppEntry(
                    id = "android:$pkg",
                    title = label,
                    subtitle = pkg,
                    iconKey = "android",
                    accentHex = palette[idx % palette.size],
                    category = AppCategory.ANDROID,
                    source = AppSource.ANDROID_APP,
                    packageName = pkg,
                    showOnDesktop = false,
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    fun launchAndroidApp(packageName: String, adjacentSplit: Boolean = false): Boolean {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (adjacentSplit && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            }
            context.startActivity(intent)
            log("I", "EXEC", "Launched external package $packageName (split=$adjacentSplit)")
            true
        }.getOrElse {
            log("E", "EXEC", "Failed to launch $packageName: ${it.message}")
            false
        }
    }

    fun openAppInfoSettings(packageName: String): Boolean {
        return runCatching {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            log("I", "PKG", "Opened App Info for $packageName")
            true
        }.getOrElse {
            log("E", "PKG", "Failed to open App Info for $packageName: ${it.message}")
            false
        }
    }

    fun systemBootDurationFormatted(): String {
        val secs = SystemClock.elapsedRealtime() / 1000L
        val h = secs / 3600L
        val m = (secs % 3600L) / 60L
        return "${h}h ${m}m"
    }
}
