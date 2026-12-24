package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AccentPreset
import com.example.model.ThemePreset

@Immutable
data class JiskiiShellColors(
    val panelGlass: Color,
    val dockGlass: Color,
    val windowSurface: Color,
    val windowHeader: Color,
    val windowHeaderInactive: Color,
    val glassBorder: Color,
    val accent: Color,
    val terminalBg: Color,
    val terminalGreen: Color,
    val isDark: Boolean,
)

val LocalJiskiiColors = staticCompositionLocalOf {
    JiskiiShellColors(
        panelGlass = Color(0xCC090F1A),
        dockGlass = Color(0xC20E1626),
        windowSurface = NhSurface,
        windowHeader = NhSurfaceHigh,
        windowHeaderInactive = NhSurface,
        glassBorder = NhOutline,
        accent = CyanPrimary,
        terminalBg = Color(0xFF050910),
        terminalGreen = EmeraldAccent,
        isDark = true,
    )
}

private val JiskiiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun JiskiiTheme(
    preset: ThemePreset = ThemePreset.NETHUNTER,
    accentPreset: AccentPreset = AccentPreset.CYAN,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val accent = Color(accentPreset.colorHex)
    val colorScheme = when (preset) {
        ThemePreset.GNOME_ADWAITA -> darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF061018),
            secondary = EmeraldAccent,
            tertiary = AmberGold,
            background = GnomeBackground,
            onBackground = GnomeOnSurface,
            surface = GnomeSurface,
            onSurface = GnomeOnSurface,
            surfaceVariant = GnomeSurfaceHigh,
            onSurfaceVariant = GnomeOnSurfaceMuted,
            outline = GnomeOutline,
            error = SignalCoral,
        )
        ThemePreset.NETHUNTER -> darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF050D17),
            secondary = EmeraldAccent,
            tertiary = VioletPulse,
            background = NhBackground,
            onBackground = NhOnSurface,
            surface = NhSurface,
            onSurface = NhOnSurface,
            surfaceVariant = NhSurfaceHigh,
            onSurfaceVariant = NhOnSurfaceMuted,
            outline = NhOutline,
            error = SignalCoral,
        )
        ThemePreset.NORD -> darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF141B24),
            secondary = Color(0xFFA3BE8C),
            tertiary = Color(0xFFEBCB8B),
            background = NordBackground,
            onBackground = NordOnSurface,
            surface = NordSurface,
            onSurface = NordOnSurface,
            surfaceVariant = NordSurfaceHigh,
            onSurfaceVariant = NordOnSurfaceMuted,
            outline = NordOutline,
            error = Color(0xFFBF616A),
        )
        ThemePreset.MATRIX -> darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF02110B),
            secondary = EmeraldAccent,
            tertiary = CyanPrimary,
            background = MatrixBackground,
            onBackground = MatrixOnSurface,
            surface = MatrixSurface,
            onSurface = MatrixOnSurface,
            surfaceVariant = MatrixSurfaceHigh,
            onSurfaceVariant = MatrixOnSurfaceMuted,
            outline = MatrixOutline,
            error = SignalCoral,
        )
        ThemePreset.SOLAR_LIGHT -> lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = Color(0xFF059669),
            tertiary = Color(0xFFD97706),
            background = LightBackground,
            onBackground = LightOnSurface,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceHigh,
            onSurfaceVariant = LightOnSurfaceMuted,
            outline = LightOutline,
            error = Color(0xFFE11D48),
        )
    }

    val shellColors = JiskiiShellColors(
        panelGlass = if (preset.isDark) colorScheme.background.copy(alpha = 0.80f) else colorScheme.surface.copy(alpha = 0.88f),
        dockGlass = if (preset.isDark) colorScheme.surface.copy(alpha = 0.78f) else colorScheme.surface.copy(alpha = 0.90f),
        windowSurface = colorScheme.surface,
        windowHeader = colorScheme.surfaceVariant,
        windowHeaderInactive = colorScheme.surface,
        glassBorder = colorScheme.outline.copy(alpha = if (preset.isDark) 0.72f else 0.85f),
        accent = accent,
        terminalBg = if (preset == ThemePreset.MATRIX) Color(0xFF020704) else Color(0xFF060B12),
        terminalGreen = if (preset == ThemePreset.MATRIX) Color(0xFF34D399) else EmeraldAccent,
        isDark = preset.isDark,
    )

    CompositionLocalProvider(LocalJiskiiColors provides shellColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildJiskiiTypography(fontScale),
            shapes = JiskiiShapes,
            content = content,
        )
    }
}
