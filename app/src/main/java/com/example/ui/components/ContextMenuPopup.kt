package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.model.ContextMenuRequest
import com.example.ui.theme.LocalJiskiiColors
import kotlin.math.roundToInt

@Composable
fun ContextMenuOverlay(
    request: ContextMenuRequest?,
    onDismiss: () -> Unit,
) {
    if (request == null) return
    val shell = LocalJiskiiColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9999f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
    ) {
        Surface(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = request.offsetX.coerceIn(12f, 640f).roundToInt().dp.roundToPx(),
                        y = request.offsetY.coerceIn(16f, 420f).roundToInt().dp.roundToPx(),
                    )
                }
                .width(216.dp)
                .shadow(16.dp, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = shell.windowSurface.copy(alpha = 0.96f),
            border = androidx.compose.foundation.BorderStroke(1.dp, shell.glassBorder),
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Text(
                    text = request.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = shell.accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
                HorizontalDivider(color = shell.glassBorder.copy(alpha = 0.4f))
                request.actions.forEach { action ->
                    val hover = remember { MutableInteractionSource() }
                    val isHovered by hover.collectIsHoveredAsState()
                    val tint = if (action.isDestructive) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurface
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hoverable(hover)
                            .background(if (isHovered) shell.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable {
                                onDismiss()
                                action.onClick()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = resolveIconVector(action.iconKey),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tint,
                        )
                    }
                }
            }
        }
    }
}
