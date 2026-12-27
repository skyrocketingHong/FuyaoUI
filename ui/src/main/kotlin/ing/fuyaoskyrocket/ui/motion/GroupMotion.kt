// Adapted from FuyaoLocale 7723e41.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.motion

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.app.*

private class GroupFocusRequest(val groupId: String)

private class GroupTransitionLayer(
    val layout: SharedTransitionScope,
    val visibility: AnimatedVisibilityScope,
    val spatialDuration: Int?,
    val focusRequest: GroupFocusRequest?,
)

private val LocalGroupTransitionLayer = staticCompositionLocalOf<GroupTransitionLayer?> { null }

@Composable
fun Modifier.groupTitle(groupId: String): Modifier {
    val layer = LocalGroupTransitionLayer.current ?: return this
    val duration = layer.spatialDuration ?: return this
    return with(layer.layout) {
        this@groupTitle.sharedBounds(
            rememberSharedContentState(groupId), layer.visibility,
            boundsTransform = { _, _ -> tween(duration, easing = DetailEasing) },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit),
        )
    }
}

@Composable
fun Modifier.groupFocus(groupId: String): Modifier {
    val request = LocalGroupTransitionLayer.current?.focusRequest ?: return this
    if (request.groupId != groupId) return this
    val focus = remember { FocusRequester() }
    LaunchedEffect(request, focus) { focus.requestFocus() }
    return focusRequester(focus)
}

/**
 * A list group is a child destination; search cancellation is not. The
 * [content] receives the group's identity for that layer. The chosen layer
 * handles input immediately, while an active predictive gesture owns input
 * until it is committed or cancelled.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupMotion(
    groupId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backEnabled: Boolean = true,
    content: @Composable (groupId: String?, interactive: Boolean) -> Unit,
) {
    val transitionState = remember { SeekableTransitionState(groupId) }
    val groups = rememberTransition(transitionState, label = "Nested group")
    var seeking by remember { mutableStateOf(false) }
    var previousGroup by remember { mutableStateOf(groupId) }
    var focusRequest by remember { mutableStateOf<GroupFocusRequest?>(null) }
    val appearance = LocalAppearance.current
    val motion = LocalAppMotionEnabled.current
    val seekMotion = motion && appearance.backAnimation != BackAnimation.Disabled
    val scale = seekMotion && appearance.style.capabilities.motion && appearance.backAnimation == BackAnimation.Scale
    val keyboard = LocalInputModeManager.current.inputMode == InputMode.Keyboard
    val duration = sharedMotionMillis()
    val paired = motion && appearance.style.capabilities.motion
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val drift = with(LocalDensity.current) { 96.dp.roundToPx() }
    val direction = LocalExitDirection.current
    val effects = remember(appearance.style, appearance.backAnimation, motion, rtl, drift) {
        pageTransitions(appearance.style, appearance.backAnimation, motion, rtl, drift)
    }
    var gesture by remember { mutableStateOf<ScaleGesture?>(null) }

    // Runs for a toolbar/selection return as well as forward navigation. On a
    // cancelled gesture the unchanged model animates back from the seek fraction.
    LaunchedEffect(groupId, seeking, motion) {
        if (!seeking) {
            if (previousGroup != groupId) {
                focusRequest = if (keyboard) (groupId ?: previousGroup)?.let(::GroupFocusRequest) else null
                previousGroup = groupId
            }
            if (motion) transitionState.animateTo(groupId) else transitionState.snapTo(groupId)
            gesture = null
            if (focusRequest != null) {
                // A snap does not wait for the new layer to attach its requester.
                if (!motion) withFrameNanos { }
                withFrameNanos { }
                focusRequest = null
            }
        }
    }
    val imeVisible = WindowInsets.isImeVisible
    val latestGroupId by rememberUpdatedState(groupId)
    val latestOnBack by rememberUpdatedState(onBack)
    PredictiveBackHandler(enabled = LocalPageInteractive.current && backEnabled && groupId != null && !imeVisible) { events ->
        // Commit only if the gesture still targets the group it started from;
        // an external state change mid-gesture must not receive a stale return.
        val startGroupId = latestGroupId
        try {
            seeking = true
            events.collect { event ->
                if (seekMotion && latestGroupId == startGroupId) {
                    val progress = event.progress.coerceIn(0f, 1f)
                    if (scale) gesture = ScaleGesture(progress, event.swipeEdge == BackEventCompat.EDGE_LEFT, event.touchY)
                    transitionState.seekTo(if (scale) progress * ScaleSeekLimit else progress, targetState = null)
                }
            }
            if (latestGroupId == startGroupId) latestOnBack()
        } finally {
            // Cancellation never mutates the picker selection or parent scroll.
            seeking = false
        }
    }
    SharedTransitionLayout(modifier.clipToBounds()) {
        val layout = this
        groups.AnimatedContent(
            transitionSpec = {
                if (targetState == null) {
                    (effects.restore togetherWith effects.dismiss).apply { targetContentZIndex = -1f }.using(null)
                } else if (paired) {
                    (fadeIn(tween(duration / 2, delayMillis = duration / 2)) togetherWith
                        fadeOut(tween(duration), targetAlpha = 1f)).using(null)
                } else {
                    (effects.enter togetherWith effects.exit).using(null)
                }
            },
        ) { visibleGroup ->
            val interactive = !seeking && visibleGroup == groupId
            val layer = GroupTransitionLayer(
                layout = layout,
                visibility = this,
                spatialDuration = duration.takeIf {
                    paired && (groups.currentState == null || groups.targetState != null)
                },
                focusRequest = focusRequest.takeIf { interactive },
            )
            val surface = if (scale && visibleGroup != null && groups.targetState == null) {
                val touch = gesture != null
                val phase by this.transition.animateFloat(transitionSpec = {
                    tween(if (touch) ScaleCommitMillis * 2 else ScaleCommitMillis, easing = LinearEasing)
                }, label = "Group back") { if (it == EnterExitState.PostExit) 1f else 0f }
                Modifier.scaleSurface(RoundedCornerShape(32.dp)) { width, height ->
                    val committed = groupId == null
                    val progress = gesture?.let { scaleProgress(phase, it.progress, committed) } ?: phase
                    scalePose(width, height, progress, gesture, committed, direction)
                }
            } else Modifier
            CompositionLocalProvider(LocalGroupTransitionLayer provides layer) {
                Box(surface.activeWhile(interactive).onPreviewKeyEvent { !interactive }) {
                    content(visibleGroup, interactive)
                }
            }
        }
    }
}
