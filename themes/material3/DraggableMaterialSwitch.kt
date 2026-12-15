/* Material 3 geometry and color roles derived from AndroidX Switch.kt, Apache-2.0.
 * Native icon and touch configuration follows InstallerX-Revived SwitchWidget.kt.
 * See NOTICE for source revisions and licenses.
 */
package ing.fuyaoskyrocket.ui.material

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.component.SwitchDragState
import ing.fuyaoskyrocket.ui.component.rememberSwitchDragState
import ing.fuyaoskyrocket.ui.component.switchDrag

@Composable
internal fun switchChange(checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit): (Boolean) -> Unit {
    val haptic = LocalHapticFeedback.current
    return { value ->
        if (enabled && checked != value) {
            haptic.performHapticFeedback(if (value) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onChange(value)
        }
    }
}

/** Native taps and row presses share one switch. Only a horizontal drag needs a custom preview. */
@Composable
internal fun DraggableMaterialSwitch(
    checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier, enabled: Boolean,
    rowInteraction: MutableInteractionSource? = null,
) {
    val state = rememberSwitchDragState(checked, MaterialTheme.motionScheme.fastSpatialSpec())
    val colors = SwitchDefaults.colors(
        checkedIconColor = MaterialTheme.colorScheme.primary,
        uncheckedIconColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val travel = with(LocalDensity.current) { 20.dp.toPx() }
    val submit = if (rowInteraction != null || onCheckedChange == null) onCheckedChange
        else switchChange(checked, enabled, onCheckedChange)
    Box(modifier.switchDrag(state, checked, enabled, travel, rtl, submit), contentAlignment = Alignment.Center) {
        if (state.showingDrag) {
            DragPreview(state, colors, travel, rtl, standalone = rowInteraction == null && submit != null)
        } else {
            Switch(
                checked = checked,
                onCheckedChange = if (rowInteraction == null) submit else null,
                interactionSource = rowInteraction,
                enabled = enabled,
                colors = colors,
                thumbContent = {
                    Icon(if (checked) Icons.Filled.Check else Icons.Filled.Close,
                        contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize))
                },
            )
        }
    }
}

/** Compose Material 3 1.5.0 has no swipe input. Match its track and icon geometry under the finger. */
@Composable
private fun DragPreview(state: SwitchDragState, colors: SwitchColors, travel: Float, rtl: Boolean, standalone: Boolean) {
    val check = rememberVectorPainter(Icons.Filled.Check)
    val close = rememberVectorPainter(Icons.Filled.Close)
    val touchTarget = if (standalone) Modifier.minimumInteractiveComponentSize() else Modifier
    Canvas(touchTarget.size(52.dp, 32.dp)) {
        val fraction = state.fraction.coerceIn(0f, 1f)
        val track = lerp(colors.uncheckedTrackColor, colors.checkedTrackColor, fraction)
        val thumb = lerp(colors.uncheckedThumbColor, colors.checkedThumbColor, fraction)
        val border = lerp(colors.uncheckedBorderColor, colors.checkedBorderColor, fraction)
        drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2))
        val stroke = 2.dp.toPx()
        drawRoundRect(border, Offset(stroke / 2, stroke / 2), Size(size.width - stroke, size.height - stroke),
            CornerRadius((size.height - stroke) / 2), style = Stroke(stroke))
        val center = Offset(16.dp.toPx() + travel * (if (rtl) 1f - fraction else fraction), size.height / 2)
        drawCircle(thumb, radius = if (state.dragging) 14.dp.toPx() else 12.dp.toPx(), center = center)
        val icon = SwitchDefaults.IconSize.toPx()
        val foreground = lerp(colors.uncheckedIconColor, colors.checkedIconColor, fraction)
        translate(center.x - icon / 2, center.y - icon / 2) {
            with(if (fraction >= .5f) check else close) {
                draw(Size(icon, icon), colorFilter = ColorFilter.tint(foreground))
            }
        }
    }
}
