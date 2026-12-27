package ing.fuyaoskyrocket.ui.mochi

import android.view.WindowManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.PopupPositionProvider
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.legacy.*
import ing.fuyaoskyrocket.ui.motion.DetailEasing
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import ing.fuyaoskyrocket.ui.component.*
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.*
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection

@Composable
internal fun MochiWindow(
    visible: Boolean, dismiss: () -> Unit, title: String?, message: String?, finish: () -> Unit,
    confirm: String? = null, accept: (() -> Unit)? = null, cancel: String? = null,
    content: @Composable () -> Unit = {},
) {
    val showing by rememberUpdatedState(visible)
    val finished by rememberUpdatedState(finish)
    // Mochi calls onDismissRequest immediately after a button callback. A
    // confirmation must never run both the commit and cancellation paths.
    var accepted = false
    val actions = buildList {
        if (cancel != null) add(MochiDialogAction(cancel, MochiDialogActionRole.Cancel))
        if (confirm != null) add(MochiDialogAction(confirm, MochiDialogActionRole.Primary) {
            accepted = true
            accept?.invoke()
        })
    }.toImmutableList()
    MochiOverlayMaterial {
        OverlayContent {
            MochiDialog(visible, { if (!accepted && showing) dismiss() }, title.orEmpty(), actions,
                message = message, dismissOnOutsideTap = true) {
                DisposableEffect(Unit) { onDispose { if (!showing) finished() } }
                content()
            }
        }
    }
}

@Composable
internal fun MochiPanel(
    visible: Boolean, dismiss: () -> Unit, modifier: Modifier, title: String?, finish: () -> Unit,
    scrollable: Boolean, content: @Composable () -> Unit,
) {
    val state = rememberMochiSheetState(initial = if (scrollable) MochiSheetDetent.Large else MochiSheetDetent.Medium)
    val showing by rememberUpdatedState(visible)
    val finished by rememberUpdatedState(finish)
    LaunchedEffect(visible) {
        if (visible) state.show() else if (state.isVisible) state.hide()
    }
    MochiOverlayMaterial {
        OverlayContent {
            MochiSheet(state, MochiSheetPresentation.Adaptive, modifier, onDismiss = {
                // onDismiss runs after the exit, for gestures and programmatic closes.
                if (showing) dismiss()
                finished()
            }, hideNavigationBar = false) {
                if (!title.isNullOrBlank()) FuyaoSectionHeading(title)
                if (scrollable) content()
                else Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()) {
                    content()
                }
            }
        }
    }
}

// The public API receives an external anchor. MochiDropdown owns its own
// trigger, so use the native list inside a focusable platform popup here.
@Composable
internal fun MochiMenu(expanded: Boolean, items: List<AppDropdownItem>, dismiss: () -> Unit) {
    val motion = LocalAppMotionEnabled.current
    val duration = when {
        !motion || LocalInputModeManager.current.inputMode == InputMode.Keyboard -> 150
        LocalConfiguration.current.screenWidthDp >= 600 -> 235
        else -> 350
    }
    val timing = remember(duration, items.size, motion) { AnchoredMenuTiming(duration, items.size, motion) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(expanded, timing) {
        val end = if (expanded) 1f else 0f
        progress.animateTo(end, tween((timing.totalMillis * abs(end - progress.value)).roundToInt(), easing = LinearEasing))
    }
    if (!expanded && progress.value == 0f) return
    var origin by remember { mutableStateOf(TransformOrigin.Center) }
    val anchor = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val w = popupContentSize.width
                val h = popupContentSize.height
                val x = (if (layoutDirection == LayoutDirection.Ltr) anchorBounds.right - w else anchorBounds.left)
                    .coerceIn(0, maxOf(0, windowSize.width - w))
                val above = anchorBounds.bottom + h > windowSize.height && anchorBounds.top > windowSize.height - anchorBounds.bottom
                val y = (if (above) anchorBounds.top - h else anchorBounds.bottom).coerceIn(0, maxOf(0, windowSize.height - h))
                origin = TransformOrigin(((anchorBounds.center.x - x) / maxOf(1f, w.toFloat())).coerceIn(0f, 1f),
                    if (above) 1f else 0f)
                return IntOffset(x, y)
            }
        }
    }
    val properties = if (expanded) PopupProperties(focusable = true) else PopupProperties(
        flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        dismissOnBackPress = false, dismissOnClickOutside = false, excludeFromSystemGesture = false)
    OverlayContent {
        Popup(anchor, { if (expanded) dismiss() }, properties) {
            val background = AppUiTheme.palette.background.copy(alpha = 1f)
            MochiListSection(Modifier.activeWhile(expanded).widthIn(min = 160.dp, max = 320.dp)
                .heightIn(max = LocalConfiguration.current.screenHeightDp.dp * .75f)
                .graphicsLayer {
                    transformOrigin = origin
                    if (motion) {
                        scaleX = DetailEasing.transform(timing.panel(progress.value))
                        scaleY = scaleX
                    } else alpha = progress.value
                }.background(background, ui.feice.mochi.theme.MochiTheme.shapes.large)
                .verticalScroll(rememberScrollState()), animateHeight = false) {
                items.forEachIndexed { index, item ->
                    MochiListRow(item.text, Modifier.graphicsLayer { alpha = timing.row(progress.value, index) }
                        .anchoredMenuRowPointerGate(timing, index) { progress.value },
                        enabled = expanded && item.enabled, checked = item.selected,
                        onClick = { if (expanded && item.enabled) item.onClick() })
                }
            }
        }
    }
}
