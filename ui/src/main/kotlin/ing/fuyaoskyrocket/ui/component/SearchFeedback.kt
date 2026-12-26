// SPDX-License-Identifier: Apache-2.0
// Adapted from LibChecker 7fac009f ListSearchDelegate.onSearchResultsApplied.
package ing.fuyaoskyrocket.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled

/** Restoring the field or regaining focus must not replay feedback for an existing result. */
@Composable
internal fun Modifier.searchResultFeedback(
    query: String,
    empty: Boolean,
    interaction: InteractionSource,
): Modifier {
    val focused by interaction.collectIsFocusedAsState()
    val rotation = SearchFeedback(query, empty, focused)
    // Pivot about the handle tip of the 24-unit search glyph, leaving the field still.
    return graphicsLayer {
        transformOrigin = TransformOrigin(19.75f / 24f, 19.75f / 24f)
        rotationZ = rotation.value
    }
}

@Composable
internal fun SearchFeedback(query: String, empty: Boolean, focused: Boolean): Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    val motion = LocalAppMotionEnabled.current
    var handled by remember { mutableStateOf(query.takeIf { empty }) }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(query, empty, focused, motion, owner) {
        val unmatched = query.takeIf { empty && it.isNotBlank() }
        val notify = unmatched != null && unmatched != handled && focused &&
            owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        handled = unmatched
        if (!notify) {
            rotation.snapTo(0f)
            return@LaunchedEffect
        }
        ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.REJECT)
        if (motion) rotation.animateTo(0f, keyframes {
            durationMillis = 420
            -10f at 60
            10f at 120
            -6f at 180
            6f at 240
            -3f at 300
            3f at 360
        })
    }
    return rotation
}
