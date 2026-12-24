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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.ContextMenuAction
import com.example.model.ContextMenuRequest
import com.example.model.SnapMode
import com.example.model.WindowState
import com.example.ui.theme.LocalJiskiiColors
import kotlin.math.roundToInt

@Composable
fun FloatingWindowFrame(
    window: WindowState,
    isFocused: Boolean,
    viewportWidthDp: Float,
    viewportHeightDp: Float,
    windowOpacity: Float,
    onFocus: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onClose: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onSnap: (SnapMode) -> Unit,
    onToggleAlwaysOnTop: () -> Unit,
    onDragSnapPreview: (SnapMode) -> Unit = {},
    onOpenContextMenu: (ContextMenuRequest) -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val shell = LocalJiskiiColors.current
    val hoverInteraction = remember { MutableInteractionSource() }
    val isHovered by hoverInteraction.collectIsHoveredAsState()

    var isResizing by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var showSnapPicker by remember { mutableStateOf(false) }
    var dragPreviewTarget by remember { mutableStateOf(SnapMode.NONE) }

    val targetBounds = WindowManagerEngine.computeBounds(window, viewportWidthDp, viewportHeightDp)

    val animX by animateDpAsState(
        targetValue = targetBounds.xDp.dp,
        animationSpec = spring(stiffness = if (isDragging || isResizing) Spring.StiffnessHigh * 4f else Spring.StiffnessMediumLow),
        label = "winX",
    )
    val animY by animateDpAsState(
        targetValue = targetBounds.yDp.dp,
        animationSpec = spring(stiffness = if (isDragging || isResizing) Spring.StiffnessHigh * 4f else Spring.StiffnessMediumLow),
        label = "winY",
    )
    val animW by animateDpAsState(
        targetValue = targetBounds.widthDp.dp,
        animationSpec = spring(stiffness = if (isResizing) Spring.StiffnessHigh * 4f else Spring.StiffnessMediumLow),
        label = "winW",
    )
    val animH by animateDpAsState(
        targetValue = targetBounds.heightDp.dp,
        animationSpec = spring(stiffness = if (isResizing) Spring.StiffnessHigh * 4f else Spring.StiffnessMediumLow),
        label = "winH",
    )

    val useDirectCoords = isDragging || isResizing
    val renderXDp = if (useDirectCoords) targetBounds.xDp.dp else animX
    val renderYDp = if (useDirectCoords) targetBounds.yDp.dp else animY
    val renderWDp = if (useDirectCoords) targetBounds.widthDp.dp else animW
    val renderHDp = if (useDirectCoords) targetBounds.heightDp.dp else animH

    val cornerRadius = if (window.snapMode == SnapMode.MAXIMIZED) 0.dp else 14.dp
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = when {
        isDragging || isResizing -> Color(window.accentHex).copy(alpha = 0.95f)
        isFocused -> Color(window.accentHex).copy(alpha = 0.72f)
        isHovered -> shell.glassBorder.copy(alpha = 0.95f)
        else -> shell.glassBorder.copy(alpha = 0.42f)
    }

    val xPx = with(density) { renderXDp.roundToPx() }
    val yPx = with(density) { renderYDp.roundToPx() }

    Surface(
        modifier = Modifier
            .zIndex(window.zIndex.toFloat())
            .offset { IntOffset(xPx, yPx) }
            .size(width = renderWDp, height = renderHDp)
            .shadow(
                elevation = when {
                    isDragging -> 26.dp
                    isFocused -> 20.dp
                    else -> 8.dp
                },
                shape = shape,
                ambientColor = Color.Black,
                spotColor = if (isFocused) Color(window.accentHex).copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.8f),
            )
            .clip(shape)
            .border(width = if (isFocused) 1.35.dp else 1.dp, color = borderColor, shape = shape)
            .hoverable(hoverInteraction)
            .pointerInput(window.windowId) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press) {
                            onFocus()
                        }
                    }
                }
            },
        color = shell.windowSurface.copy(alpha = windowOpacity.coerceIn(0.75f, 1f)),
        shape = shape,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // GNOME-inspired Title Bar: drag to move + edge-snap, double-tap to maximize, right-click menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            if (isFocused) shell.windowHeader else shell.windowHeaderInactive.copy(alpha = 0.90f)
                        )
                        .pointerInput(window.windowId) {
                            detectTapGestures(
                                onDoubleTap = { onToggleMaximize() },
                                onTap = { onFocus() },
                            )
                        }
                        .pointerInput(window.windowId, viewportWidthDp, viewportHeightDp, window.snapMode) {
                            var pointerAbsXDp = targetBounds.xDp + 100f
                            var pointerAbsYDp = targetBounds.yDp + 22f
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    onFocus()
                                    isDragging = true
                                    pointerAbsXDp = targetBounds.xDp + startOffset.x / density.density
                                    pointerAbsYDp = targetBounds.yDp + startOffset.y / density.density
                                },
                                onDragEnd = {
                                    isDragging = false
                                    if (dragPreviewTarget != SnapMode.NONE) {
                                        onSnap(dragPreviewTarget)
                                    }
                                    dragPreviewTarget = SnapMode.NONE
                                    onDragSnapPreview(SnapMode.NONE)
                                },
                                onDragCancel = {
                                    isDragging = false
                                    dragPreviewTarget = SnapMode.NONE
                                    onDragSnapPreview(SnapMode.NONE)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dx = dragAmount.x / density.density
                                    val dy = dragAmount.y / density.density
                                    pointerAbsXDp += dx
                                    pointerAbsYDp += dy
                                    if (window.snapMode != SnapMode.NONE) {
                                        onSnap(SnapMode.NONE)
                                    }
                                    onMove(dx, dy)
                                    val detected = WindowManagerEngine.detectSnapTarget(
                                        pointerXDp = pointerAbsXDp,
                                        pointerYDp = pointerAbsYDp,
                                        viewportW = viewportWidthDp,
                                        viewportH = viewportHeightDp,
                                    )
                                    if (detected != dragPreviewTarget) {
                                        dragPreviewTarget = detected
                                        onDragSnapPreview(detected)
                                    }
                                }
                            )
                        }
                        .pointerInput(window.windowId) {
                            awaitPointerEventScope {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    if (ev.type == PointerEventType.Press && ev.buttons.isSecondaryPressed) {
                                        val pos = ev.changes.firstOrNull()?.position
                                        onOpenContextMenu(
                                            ContextMenuRequest(
                                                title = window.title,
                                                offsetX = (pos?.x ?: 120f) / density.density + targetBounds.xDp,
                                                offsetY = (pos?.y ?: 40f) / density.density + targetBounds.yDp,
                                                actions = listOf(
                                                    ContextMenuAction("snap_l", "Snap Left Half", "split_left") { onSnap(SnapMode.LEFT_HALF) },
                                                    ContextMenuAction("snap_r", "Snap Right Half", "split_right") { onSnap(SnapMode.RIGHT_HALF) },
                                                    ContextMenuAction("max", if (window.snapMode == SnapMode.MAXIMIZED) "Restore" else "Maximize", "dashboard") { onToggleMaximize() },
                                                    ContextMenuAction("min", "Minimize to Dock", "storage") { onMinimize() },
                                                    ContextMenuAction("top", if (window.alwaysOnTop) "Unpin Top" else "Always on Top", "pin") { onToggleAlwaysOnTop() },
                                                    ContextMenuAction("close", "Close Window", "delete", isDestructive = true) { onClose() },
                                                ),
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = resolveIconVector(window.iconKey),
                        contentDescription = null,
                        tint = Color(window.accentHex),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = window.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isFocused) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (window.alwaysOnTop) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned on top",
                            tint = Color(window.accentHex),
                            modifier = Modifier.size(14.dp).padding(end = 2.dp),
                        )
                    }
                    // Snap Layout grid picker trigger
                    Box {
                        WindowChromeButton(
                            contentDesc = stringResource(R.string.cd_snap_left),
                            tag = "win_snap_menu_${window.appId}",
                            tint = if (window.snapMode != SnapMode.NONE && window.snapMode != SnapMode.MAXIMIZED) shell.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showSnapPicker = !showSnapPicker },
                        ) {
                            Icon(Icons.Rounded.GridView, null, modifier = Modifier.size(14.dp))
                        }
                        if (showSnapPicker) {
                            Popup(
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(0, with(density) { 40.dp.roundToPx() }),
                                onDismissRequest = { showSnapPicker = false },
                                properties = PopupProperties(focusable = true),
                            ) {
                                SnapLayoutPicker(
                                    currentSnap = window.snapMode,
                                    accent = Color(window.accentHex),
                                    onSelect = { mode ->
                                        showSnapPicker = false
                                        onSnap(if (window.snapMode == mode) SnapMode.NONE else mode)
                                    },
                                )
                            }
                        }
                    }
                    WindowChromeButton(
                        contentDesc = stringResource(R.string.cd_minimize_window),
                        tag = "win_min_${window.appId}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onMinimize,
                    ) {
                        Icon(Icons.Rounded.HorizontalRule, null, modifier = Modifier.size(15.dp))
                    }
                    WindowChromeButton(
                        contentDesc = stringResource(R.string.cd_maximize_window),
                        tag = "win_max_${window.appId}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onToggleMaximize,
                    ) {
                        Icon(
                            if (window.snapMode == SnapMode.MAXIMIZED) Icons.Rounded.CloseFullscreen else Icons.Rounded.CropSquare,
                            null,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    WindowChromeButton(
                        contentDesc = stringResource(R.string.cd_close_window),
                        tag = "win_close_${window.appId}",
                        tint = Color(0xFFF43F5E),
                        onClick = onClose,
                        isClose = true,
                    ) {
                        Icon(Icons.Rounded.Close, null, modifier = Modifier.size(15.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(shell.glassBorder.copy(alpha = 0.55f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content()
                }
            }

            // Live dimension HUD badge while resizing
            AnimatedVisibility(
                visible = isResizing,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 28.dp, bottom = 10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(window.accentHex).copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = "${targetBounds.widthDp.roundToInt()} × ${targetBounds.heightDp.roundToInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(window.accentHex),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Right & bottom edge resize handles + bottom-right corner grip (floating mode)
            if (window.snapMode == SnapMode.NONE) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(vertical = 44.dp)
                        .width(10.dp)
                        .pointerInput(window.windowId) {
                            detectDragGestures(
                                onDragStart = { onFocus(); isResizing = true },
                                onDragEnd = { isResizing = false },
                                onDragCancel = { isResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onResize(dragAmount.x / density.density, 0f)
                                }
                            )
                        }
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .height(10.dp)
                        .pointerInput(window.windowId) {
                            detectDragGestures(
                                onDragStart = { onFocus(); isResizing = true },
                                onDragEnd = { isResizing = false },
                                onDragCancel = { isResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onResize(0f, dragAmount.y / density.density)
                                }
                            )
                        }
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .semantics { contentDescription = "Resize window" }
                        .pointerInput(window.windowId) {
                            detectDragGestures(
                                onDragStart = { onFocus(); isResizing = true },
                                onDragEnd = { isResizing = false },
                                onDragCancel = { isResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onResize(dragAmount.x / density.density, dragAmount.y / density.density)
                                }
                            )
                        },
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = stringResource(R.string.cd_resize_window),
                        tint = Color(window.accentHex).copy(alpha = if (isFocused || isHovered || isResizing) 0.95f else 0.45f),
                        modifier = Modifier.size(13.dp).padding(2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowChromeButton(
    contentDesc: String,
    tag: String,
    tint: Color,
    isClose: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .clip(CircleShape)
            .background(
                when {
                    hovered && isClose -> Color(0xFFF43F5E).copy(alpha = 0.25f)
                    hovered -> tint.copy(alpha = 0.16f)
                    else -> Color.Transparent
                }
            )
            .hoverable(hover)
            .clickable(onClick = onClick)
            .testTag(tag)
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides tint) {
            icon()
        }
    }
}
