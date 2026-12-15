package ing.fuyaoskyrocket.ui.holo

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import ing.fuyaoskyrocket.ui.component.pageVerticalScroll
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import ing.fuyaoskyrocket.ui.legacy.AnchoredMenuTiming
import ing.fuyaoskyrocket.ui.legacy.LegacyDialogSurface
import ing.fuyaoskyrocket.ui.legacy.LegacyFrameFace
import ing.fuyaoskyrocket.ui.legacy.anchoredMenuRowPointerGate
import ing.fuyaoskyrocket.ui.motion.DetailEasing
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class HoloMenuItem(
    val text: String,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

private class BelowAnchorPositionProvider : PopupPositionProvider {
    var pivot by mutableStateOf(TransformOrigin(0f, 0f))
        private set

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val placement = holoMenuPlacement(anchorBounds, windowSize, popupContentSize, layoutDirection)
        pivot = placement.pivot
        return placement.offset
    }
}

@Composable
internal fun HoloMenu(expanded: Boolean, onDismiss: () -> Unit, items: List<HoloMenuItem>) {
    val progress = remember { Animatable(0f) }
    val spatial = LocalAppMotionEnabled.current
    val config = LocalConfiguration.current
    val keyboard = LocalInputModeManager.current.inputMode == InputMode.Keyboard
    val panelMillis = when {
        !spatial || keyboard -> 150
        config.screenWidthDp >= 600 -> 235
        else -> 350
    }
    val timing = remember(panelMillis, items.size, spatial) { AnchoredMenuTiming(panelMillis, items.size, spatial) }
    LaunchedEffect(expanded, timing) {
        val target = if (expanded) 1f else 0f
        if (spatial) {
            progress.animateTo(target, tween((timing.totalMillis * abs(target - progress.value)).roundToInt(), easing = LinearEasing))
        } else {
            progress.snapTo(target)
        }
    }
    if (!expanded && (!spatial || progress.value == 0f)) return

    val position = remember { BelowAnchorPositionProvider() }
    var handled by remember(expanded) { mutableStateOf(false) }
    val dismiss = {
        if (expanded && !handled) {
            handled = true
            onDismiss()
        }
    }
    BackHandler(enabled = expanded, onBack = dismiss)
    // Release input to the anchor/window immediately. A new dialog opened by a menu
    // action owns focus even if this window is still painting its closing frames.
    val properties = if (expanded) PopupProperties(focusable = true) else PopupProperties(
        flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        dismissOnBackPress = false, dismissOnClickOutside = false, excludeFromSystemGesture = false,
    )
    Popup(popupPositionProvider = position, onDismissRequest = dismiss, properties = properties) {
        val staticSemantics = if (expanded) Modifier else Modifier.clearAndSetSemantics { }
        LegacyDialogSurface(
            frame = rememberHoloDrawable(HoloAsset.MenuPanel),
            color = holoDialogSurfaceColor(),
            face = LegacyFrameFace.ArtworkEdges,
            modifier = staticSemantics
                .width(IntrinsicSize.Max)
                .widthIn(min = 196.dp, max = 320.dp)
                .heightIn(max = (config.screenHeightDp.dp - 48.dp).coerceAtLeast(48.dp))
                .graphicsLayer {
                    val scale = if (spatial) DetailEasing.transform(timing.panel(progress.value)) else 1f
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = position.pivot
                },
        ) {
            HoloMenuRows(items, expanded, keyboard, timing, { progress.value }) { item ->
                if (expanded && !handled) {
                    handled = true
                    item.onClick()
                }
            }
        }
    }
}

@Composable
private fun HoloMenuRows(
    items: List<HoloMenuItem>,
    expanded: Boolean,
    keyboard: Boolean,
    timing: AnchoredMenuTiming,
    progress: () -> Float,
    activate: (HoloMenuItem) -> Unit,
) {
    val rowBounds = remember(items.size) { mutableStateMapOf<Int, IntRange>() }
    val scroll = rememberScrollState()
    var pointerViewportY by remember(expanded) { mutableStateOf<Float?>(null) }
    val highlighted = pointerViewportY?.let { viewportY ->
        val y = viewportY + scroll.value
        items.indices.firstOrNull { index -> items[index].enabled && rowBounds[index]?.contains(y.toInt()) == true }
    }
    val first = items.indexOfFirst { it.enabled }
    val firstFocus = remember { FocusRequester() }
    // The underlying window retains its focused trigger. Android restores that
    // window on dismissal, without a late request targeting a recycled list row.
    LaunchedEffect(expanded, first, keyboard) {
        if (expanded && first >= 0 && keyboard) firstFocus.requestFocus()
    }
    Box(Modifier.pageVerticalScroll(scroll).padding(vertical = 8.dp)
        .onPreviewKeyEvent { pointerViewportY = null; false }
        .pointerInput(expanded) {
            if (!expanded) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    pointerViewportY = if (event.type == PointerEventType.Exit) null else {
                        val pointer = event.changes.firstOrNull { it.pressed || it.type == PointerType.Mouse }
                        pointer?.let { it.position.y - scroll.value }
                    }
                }
            }
        },
    ) {
        val bounds = highlighted?.let(rowBounds::get)
        if (bounds != null) {
            val top = if (timing.spatial) animateFloatAsState(bounds.first.toFloat(), tween(110), label = "Holo menu highlight").value
                else bounds.first.toFloat()
            val height = with(LocalDensity.current) { (bounds.last - bounds.first + 1).toDp() }
            Box(Modifier.fillMaxWidth().height(height).graphicsLayer {
                translationY = top
                alpha = timing.row(progress(), checkNotNull(highlighted))
            }.holoBackground(rememberHoloDrawable(HoloAsset.ItemBackground), HoloControlState(pressed = true)))
        }
        Column {
            items.forEachIndexed { index, item ->
                val interaction = remember { MutableInteractionSource() }
                val control = holoControlState(interaction, enabled = item.enabled)
                val state = if (highlighted != null) control.copy(pressed = false, focused = false) else control
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .onPlaced { coordinates ->
                            val top = coordinates.positionInParent().y.roundToInt()
                            rowBounds[index] = top until top + coordinates.size.height
                        }
                        .graphicsLayer { alpha = timing.row(progress(), index) }
                        .holoBackground(rememberHoloDrawable(HoloAsset.ItemBackground), state)
                        .then(if (index == first) Modifier.focusRequester(firstFocus) else Modifier)
                        .anchoredMenuRowPointerGate(timing, index, progress)
                        .selectable(
                            selected = item.selected, interactionSource = interaction, indication = null,
                            enabled = item.enabled, role = Role.Button, onClick = { activate(item) },
                        )
                        .padding(start = 12.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val colors = LocalHoloTextColors.current
                    HoloText(
                        text = item.text,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = LocalHoloFontFamily.current, fontSize = LocalHoloMetrics.current.menuTextSize,
                        ),
                        color = if (item.enabled) colors.primary else colors.primaryDisabled,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        if (item.selected) Box(Modifier.size(32.dp).holoDrawable(
                            rememberHoloDrawable(HoloAsset.RadioButton), HoloControlState(enabled = item.enabled, checked = true),
                            boundsMode = HoloDrawableBounds.Intrinsic,
                        ))
                    }
                }
            }
        }
    }
}
