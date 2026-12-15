package ing.fuyaoskyrocket.ui.lollipop

import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import ing.fuyaoskyrocket.ui.component.pageVerticalScroll
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import ing.fuyaoskyrocket.ui.component.AppDropdownItem
import ing.fuyaoskyrocket.ui.legacy.AnchoredMenuTiming
import ing.fuyaoskyrocket.ui.legacy.anchoredMenuRowPointerGate
import ing.fuyaoskyrocket.ui.motion.DetailEasing
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun LollipopMenu(expanded: Boolean, onDismiss: () -> Unit, items: List<AppDropdownItem>) {
    val progress = remember { Animatable(0f) }
    var mounted by remember { mutableStateOf(false) }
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
        if (!spatial) {
            progress.snapTo(target)
            mounted = expanded
            return@LaunchedEffect
        }
        if (expanded) mounted = true
        else if (!mounted) return@LaunchedEffect
        progress.animateTo(
            target,
            tween((timing.totalMillis * abs(target - progress.value)).roundToInt(), easing = LinearEasing),
        )
        if (!expanded) mounted = false
    }
    if (!expanded && (!spatial || !mounted)) return

    var handled by remember(expanded) { mutableStateOf(false) }
    val dismiss = {
        if (expanded && !handled) {
            handled = true
            onDismiss()
        }
    }
    val colors = LocalLollipopColors.current
    val elevation = AppUiTheme.elevation.menu
    val background = AppUiTheme.palette.background
    val opensFromRight = LocalLayoutDirection.current == LayoutDirection.Ltr
    val properties = if (expanded) PopupProperties(focusable = true) else PopupProperties(
        flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        excludeFromSystemGesture = false,
    )
    CompositionLocalProvider(LocalLollipopContentColor provides Color.Unspecified) {
        Popup(alignment = Alignment.TopEnd, onDismissRequest = dismiss, properties = properties) {
            val firstEnabled = items.indexOfFirst { it.enabled }
            val firstFocus = remember { FocusRequester() }
            LaunchedEffect(expanded, firstEnabled, keyboard) {
                if (expanded && keyboard && firstEnabled >= 0) firstFocus.requestFocus()
            }
            val shape = RoundedCornerShape(2.dp)
            Column(
                modifier = (if (expanded) Modifier else Modifier.clearAndSetSemantics { })
                    .widthIn(min = 196.dp, max = minOf(360.dp, (config.screenWidthDp - 32).coerceAtLeast(1).dp))
                    .heightIn(max = config.screenHeightDp.dp * .7f)
                    .graphicsLayer {
                        val scale = if (spatial) DetailEasing.transform(timing.panel(progress.value)) else 1f
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(if (opensFromRight) 1f else 0f, 0f)
                    }
                    .shadow(elevation, shape)
                    .clip(shape)
                    .background(background, shape)
                    .padding(vertical = 8.dp)
                    .pageVerticalScroll(rememberScrollState()),
            ) {
                items.forEachIndexed { index, item ->
                    key(item.text) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .graphicsLayer { alpha = timing.row(progress.value, index) }
                                .then(if (index == firstEnabled) Modifier.focusRequester(firstFocus) else Modifier)
                                .anchoredMenuRowPointerGate(timing, index) { progress.value }
                                .clickable(enabled = expanded && item.enabled) {
                                    if (!handled) {
                                        dismiss()
                                        item.onClick()
                                    }
                                }
                                .semantics { selected = item.selected }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = item.text,
                                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                                style = lollipopTextStyle(16).copy(
                                    color = colors.foreground.copy(alpha = if (item.enabled) 1f else .38f),
                                ),
                            )
                            if (item.selected) LollipopRadioButton(true, null)
                        }
                    }
                }
            }
        }
    }
}
