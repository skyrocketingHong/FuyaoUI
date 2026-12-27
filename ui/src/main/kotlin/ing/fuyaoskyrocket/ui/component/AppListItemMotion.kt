package ing.fuyaoskyrocket.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInputModeManager
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import ing.fuyaoskyrocket.ui.AppMotion

@Composable
internal fun AppSelectionSlot(visible: Boolean, content: @Composable () -> Unit) {
    if (LocalAppMotionEnabled.current) {
        AnimatedVisibility(
            visible = visible,
            enter = expandHorizontally(
                animationSpec = tween(AppMotion.BarVisibilityMillis, easing = AppMotion.StateEasing),
            ) + fadeIn(tween(AppMotion.StateColorMillis)),
            exit = shrinkHorizontally(
                animationSpec = tween(AppMotion.BarVisibilityMillis, easing = AppMotion.StateEasing),
                shrinkTowards = Alignment.End,
            ) + fadeOut(tween(AppMotion.StateColorMillis)),
        ) { content() }
    } else if (visible) {
        content()
    }
}

@Composable
internal fun LazyItemScope.animateListRow(
    modifier: Modifier = Modifier,
    fadeIn: Boolean = true,
    move: Boolean = true,
    fadeOut: Boolean = true,
): Modifier {
    if (!LocalAppMotionEnabled.current) return modifier
    val duration = rowMotionMillis()
    return modifier.animateItem(
        fadeInSpec = if (fadeIn) tween(duration / 2, delayMillis = duration / 2) else null,
        placementSpec = if (move) tween(duration, easing = EaseInOut) else null,
        fadeOutSpec = if (fadeOut) tween(duration * 3 / 10) else null,
    )
}


@Composable
internal fun rowMotionMillis() = when {
        LocalInputModeManager.current.inputMode == InputMode.Keyboard -> 110
        LocalConfiguration.current.screenWidthDp >= 600 -> 150
        else -> 220
    }
