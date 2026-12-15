package ing.fuyaoskyrocket.ui.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.BackAnimation
import ing.fuyaoskyrocket.ui.FuyaoStyle
import ing.fuyaoskyrocket.ui.component.MiniControls

/** Seek a single representative frame of the same pop transitions as NavHost.
 * The real back gesture stays with AndroidX and the miniature never runs a loop. */
@Composable
internal fun BackPreview(style: FuyaoStyle, animation: BackAnimation) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val drift = with(LocalDensity.current) { 96.dp.roundToPx() }
    val spec = remember(style, animation, rtl, drift) { pageTransitions(style, animation, true, rtl, drift) }
    val state = remember(spec) { SeekableTransitionState(false) }
    val transition = rememberTransition(state, label = "Back preview")
    transition.AnimatedContent(transitionSpec = {
        (spec.restore togetherWith spec.dismiss).apply { targetContentZIndex = -1f }
    }) { previous -> MiniControls(alternate = previous) }
    LaunchedEffect(state) { state.seekTo(.38f, true) }
}
