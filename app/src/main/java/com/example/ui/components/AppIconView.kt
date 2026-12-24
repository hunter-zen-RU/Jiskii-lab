package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FeaturedPlayList
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import java.util.concurrent.ConcurrentHashMap

object AndroidAppIconCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun getOrLoad(context: android.content.Context, packageName: String): ImageBitmap? {
        cache[packageName]?.let { return it }
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bmp = drawable.toBitmap(width = 128, height = 128).asImageBitmap()
            cache[packageName] = bmp
            bmp
        }.getOrNull()
    }

    fun evict(packageName: String) {
        cache.remove(packageName)
    }

    fun clear() {
        cache.clear()
    }
}

fun resolveIconVector(iconKey: String): ImageVector {
    return when (iconKey) {
        "terminal" -> Icons.Rounded.Terminal
        "code" -> Icons.Rounded.Code
        "globe" -> Icons.Rounded.Language
        "folder" -> Icons.Rounded.Folder
        "music" -> Icons.Rounded.GraphicEq
        "calculate" -> Icons.Rounded.Calculate
        "tune" -> Icons.Rounded.Tune
        "rocket" -> Icons.Rounded.RocketLaunch
        "bolt" -> Icons.Rounded.Bolt
        "dashboard" -> Icons.Rounded.Dashboard
        "memory" -> Icons.Rounded.Memory
        "storage" -> Icons.Rounded.Storage
        "shield" -> Icons.Rounded.Shield
        "bug" -> Icons.Rounded.BugReport
        "analytics" -> Icons.Rounded.Analytics
        "palette" -> Icons.Rounded.Palette
        "gamepad" -> Icons.Rounded.SportsEsports
        "note" -> Icons.AutoMirrored.Rounded.Notes
        "clock" -> Icons.Rounded.Schedule
        "star" -> Icons.Rounded.Star
        "build" -> Icons.Rounded.Build
        "android" -> Icons.Rounded.Android
        "info" -> Icons.Rounded.Info
        "split_left", "split_right" -> Icons.Rounded.ViewSidebar
        "pin", "unpin" -> Icons.Rounded.PushPin
        "delete" -> Icons.Rounded.DeleteOutline
        else -> Icons.AutoMirrored.Rounded.FeaturedPlayList
    }
}

@Composable
fun AppIconBadge(
    iconKey: String,
    accentHex: Long,
    size: Dp = 44.dp,
    isCustomHtml: Boolean = false,
    packageName: String? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val realAppBitmap = remember(packageName) {
        if (!packageName.isNullOrBlank()) AndroidAppIconCache.getOrLoad(context, packageName) else null
    }

    val shape = RoundedCornerShape(size * 0.28f)
    if (realAppBitmap != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = realAppBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }

    val accent = Color(accentHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.96f),
                        accent.copy(alpha = 0.62f),
                        Color(0xFF0A1120).copy(alpha = 0.92f),
                    )
                )
            )
            .border(
                width = if (isCustomHtml) 1.5.dp else 1.dp,
                color = if (isCustomHtml) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = resolveIconVector(iconKey),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(size * 0.54f),
        )
        if (isCustomHtml) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(size * 0.24f)
                    .clip(RoundedCornerShape(bottomStart = 6.dp))
                    .background(Color(0xFF0B1120).copy(alpha = 0.86f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(size * 0.16f),
                )
            }
        }
    }
}
