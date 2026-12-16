package ing.fuyaoskyrocket.ui.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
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
    if (animation == BackAnimation.Disabled) {
        MiniControls()
        return
    }
    if (animation == BackAnimation.Scale) {
        Box(Modifier.fillMaxSize()) {
            MiniControls(alternate = true)
            MiniControls(Modifier.scaleSurface(RoundedCornerShape(44.dp)) { width, height ->
                scalePose(width, height, .38f, ScaleGesture(.38f, rtl, height * .55f), false, ExitDirection.Follow)
            })
        }
        return
    }
    val drift = with(LocalDensity.current) { 96.dp.roundToPx() }
    val spec = remember(style, animation, rtl, drift) { pageTransitions(style, animation, true, rtl, drift) }
    val state = remember(spec) { SeekableTransitionState(false) }
    val transition = rememberTransition(state, label = "Back preview")
    transition.AnimatedContent(transitionSpec = {
        (spec.restore togetherWith spec.dismiss).apply { targetContentZIndex = -1f }
    }) { previous -> MiniControls(alternate = previous) }
    LaunchedEffect(state) { state.seekTo(.38f, true) }
}
