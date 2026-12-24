package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.model.WallpaperId
import com.example.ui.theme.LocalJiskiiColors

@Composable
fun WallpaperBackdrop(
    wallpaperId: WallpaperId,
    brightnessPercent: Int,
    modifier: Modifier = Modifier,
) {
    val shell = LocalJiskiiColors.current
    val drawableRes = when (wallpaperId) {
        WallpaperId.GNOME_AURORA -> R.drawable.img_wall_gnome
        WallpaperId.NETHUNTER_TOPO -> R.drawable.img_wall_nethunter
        WallpaperId.EMERALD_WAVES -> R.drawable.img_wall_emerald
        WallpaperId.GRADIENT_DEEP -> null
    }
    val dimAlpha = ((100 - brightnessPercent.coerceIn(15, 100)) * 0.0068f).coerceIn(0f, 0.58f)

    Box(modifier = modifier.fillMaxSize()) {
        if (drawableRes != null) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
            AsyncImage(
                model = drawableRes,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (shell.isDark) {
                                listOf(
                                    Color(0xFF040811).copy(alpha = 0.42f),
                                    Color(0xFF040811).copy(alpha = 0.18f),
                                    Color(0xFF040811).copy(alpha = 0.58f),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.55f),
                                    Color.White.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.65f),
                                )
                            }
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF060B17),
                                shell.accent.copy(alpha = 0.28f),
                                Color(0xFF0D1426),
                                Color(0xFF051316),
                            )
                        )
                    )
            )
        }
        if (dimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }
    }
}
