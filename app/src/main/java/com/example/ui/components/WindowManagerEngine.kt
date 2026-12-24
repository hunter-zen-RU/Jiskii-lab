package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.model.SnapMode
import com.example.model.WindowState
import com.example.ui.theme.LocalJiskiiColors

@Immutable
data class WindowBounds(
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
)

object WindowManagerEngine {
    const val MIN_WIDTH_DP = 260f
    const val MIN_HEIGHT_DP = 190f
    const val SNAP_EDGE_THRESHOLD_DP = 24f
    const val SNAP_CORNER_ZONE_DP = 88f
    const val GAP_DP = 6f

    /**
     * Computes target window bounds for a given [SnapMode] inside the desktop viewport.
     */
    fun computeBounds(
        window: WindowState,
        viewportW: Float,
        viewportH: Float,
        snapMode: SnapMode = window.snapMode,
    ): WindowBounds {
        val vw = viewportW.coerceAtLeast(320f)
        val vh = viewportH.coerceAtLeast(240f)
        val g = GAP_DP
        return when (snapMode) {
            SnapMode.NONE -> WindowBounds(
                xDp = window.xDp.coerceIn(-window.widthDp + 96f, vw - 60f),
                yDp = window.yDp.coerceIn(0f, vh - 44f),
                widthDp = window.widthDp.coerceIn(MIN_WIDTH_DP, (vw - g * 2).coerceAtLeast(MIN_WIDTH_DP)),
                heightDp = window.heightDp.coerceIn(MIN_HEIGHT_DP, (vh - g * 2).coerceAtLeast(MIN_HEIGHT_DP)),
            )
            SnapMode.MAXIMIZED -> WindowBounds(0f, 0f, vw, vh)
            SnapMode.LEFT_HALF -> WindowBounds(g, g, (vw - g * 3) / 2f, vh - g * 2)
            SnapMode.RIGHT_HALF -> WindowBounds(g * 2 + (vw - g * 3) / 2f, g, (vw - g * 3) / 2f, vh - g * 2)
            SnapMode.TOP_LEFT -> WindowBounds(g, g, (vw - g * 3) / 2f, (vh - g * 3) / 2f)
            SnapMode.TOP_RIGHT -> WindowBounds(g * 2 + (vw - g * 3) / 2f, g, (vw - g * 3) / 2f, (vh - g * 3) / 2f)
            SnapMode.BOTTOM_LEFT -> WindowBounds(g, g * 2 + (vh - g * 3) / 2f, (vw - g * 3) / 2f, (vh - g * 3) / 2f)
            SnapMode.BOTTOM_RIGHT -> WindowBounds(g * 2 + (vw - g * 3) / 2f, g * 2 + (vh - g * 3) / 2f, (vw - g * 3) / 2f, (vh - g * 3) / 2f)
        }
    }

    /**
     * Detects which edge/corner snap target a dragged pointer is hovering over.
     */
    fun detectSnapTarget(
        pointerXDp: Float,
        pointerYDp: Float,
        viewportW: Float,
        viewportH: Float,
    ): SnapMode {
        val nearLeft = pointerXDp <= SNAP_EDGE_THRESHOLD_DP
        val nearRight = pointerXDp >= viewportW - SNAP_EDGE_THRESHOLD_DP
        val nearTop = pointerYDp <= SNAP_EDGE_THRESHOLD_DP
        val inTopCorner = pointerYDp <= SNAP_CORNER_ZONE_DP
        val inBottomCorner = pointerYDp >= viewportH - SNAP_CORNER_ZONE_DP

        return when {
            nearLeft && inTopCorner -> SnapMode.TOP_LEFT
            nearLeft && inBottomCorner -> SnapMode.BOTTOM_LEFT
            nearRight && inTopCorner -> SnapMode.TOP_RIGHT
            nearRight && inBottomCorner -> SnapMode.BOTTOM_RIGHT
            nearLeft -> SnapMode.LEFT_HALF
            nearRight -> SnapMode.RIGHT_HALF
            nearTop -> SnapMode.MAXIMIZED
            else -> SnapMode.NONE
        }
    }
}

/**
 * Translucent glowing preview ghost displayed when dragging a floating window near a screen edge.
 */
@Composable
fun SnapPreviewOverlay(
    targetMode: SnapMode,
    viewportWidthDp: Float,
    viewportHeightDp: Float,
) {
    val shell = LocalJiskiiColors.current
    val visible = targetMode != SnapMode.NONE
    val dummy = WindowState("preview", "", "", "dashboard", 0xFF00D2FF, 0f, 0f, 100f, 100f, 0)
    val bounds = WindowManagerEngine.computeBounds(dummy, viewportWidthDp, viewportHeightDp, targetMode)

    val animX by animateDpAsState(bounds.xDp.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "snapX")
    val animY by animateDpAsState(bounds.yDp.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "snapY")
    val animW by animateDpAsState(bounds.widthDp.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "snapW")
    val animH by animateDpAsState(bounds.heightDp.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "snapH")

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.zIndex(900f),
    ) {
        val label = when (targetMode) {
            SnapMode.LEFT_HALF -> "Snap Left Half"
            SnapMode.RIGHT_HALF -> "Snap Right Half"
            SnapMode.TOP_LEFT -> "Snap Top-Left"
            SnapMode.TOP_RIGHT -> "Snap Top-Right"
            SnapMode.BOTTOM_LEFT -> "Snap Bottom-Left"
            SnapMode.BOTTOM_RIGHT -> "Snap Bottom-Right"
            SnapMode.MAXIMIZED -> "Maximize"
            SnapMode.NONE -> ""
        }
        Box(
            modifier = Modifier
                .offset(x = animX, y = animY)
                .size(width = animW, height = animH)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            shell.accent.copy(alpha = 0.22f),
                            shell.accent.copy(alpha = 0.08f),
                        )
                    )
                )
                .border(2.dp, shell.accent.copy(alpha = 0.85f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = shell.windowSurface.copy(alpha = 0.86f),
                border = androidx.compose.foundation.BorderStroke(1.dp, shell.accent.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = shell.accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/**
 * Compact GNOME/Windows-inspired snap layout grid picker rendered inside a floating window popup.
 */
@Composable
fun SnapLayoutPicker(
    currentSnap: SnapMode,
    accent: Color,
    onSelect: (SnapMode) -> Unit,
) {
    val shell = LocalJiskiiColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = shell.windowSurface.copy(alpha = 0.98f),
        border = androidx.compose.foundation.BorderStroke(1.dp, shell.glassBorder),
        shadowElevation = 14.dp,
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Snap Layouts",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // 50/50 split preview
                Row(
                    modifier = Modifier
                        .size(width = 62.dp, height = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    SnapSlot(Modifier.weight(1f).fillMaxHeight(), currentSnap == SnapMode.LEFT_HALF, accent) {
                        onSelect(SnapMode.LEFT_HALF)
                    }
                    SnapSlot(Modifier.weight(1f).fillMaxHeight(), currentSnap == SnapMode.RIGHT_HALF, accent) {
                        onSelect(SnapMode.RIGHT_HALF)
                    }
                }
                // 2x2 quad preview
                Column(
                    modifier = Modifier
                        .size(width = 62.dp, height = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        SnapSlot(Modifier.weight(1f).fillMaxHeight(), currentSnap == SnapMode.TOP_LEFT, accent) {
                            onSelect(SnapMode.TOP_LEFT)
                        }
                        SnapSlot(Modifier.weight(1f).fillMaxHeight(), currentSnap == SnapMode.TOP_RIGHT, accent) {
                            onSelect(SnapMode.TOP_RIGHT)
                        }
                    }
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        SnapSlot(Modifier.weight(1f).fillMaxHeight(), currentSnap == SnapMode.BOTTOM_LEFT, accent) {
                            onSelect(SnapMode.BOTTOM_LEFT)
                        }
                        SnapSlot(Modifier.weight(1f).fillMaxHeight(), currentSnap == SnapMode.BOTTOM_RIGHT, accent) {
                            onSelect(SnapMode.BOTTOM_RIGHT)
                        }
                    }
                }
                // Full maximize preview
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(3.dp),
                ) {
                    SnapSlot(Modifier.fillMaxSize(), currentSnap == SnapMode.MAXIMIZED, accent) {
                        onSelect(SnapMode.MAXIMIZED)
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapSlot(
    modifier: Modifier,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick),
    )
}
