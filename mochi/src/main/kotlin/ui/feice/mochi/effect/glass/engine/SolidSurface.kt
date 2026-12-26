// SPDX-License-Identifier: Apache-2.0
// FuyaoUI only renders solid Mochi surfaces. Keep the touch state consumed by
// shared button and tab layouts without the optional glass renderer or curves.
package ui.feice.mochi.effect.glass.engine

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.node.TraversableNode
import kotlinx.coroutines.CoroutineScope

internal const val LiquidGlassNodeTraverseKey = "ui.feice.mochi.LiquidGlassNode"
internal interface LiquidGlassToneSource : TraversableNode {
    val renderedDarkAmount: Float
    fun onDrawSuppressionEnded()
}

internal class GlassGlowState(scope: CoroutineScope) {
    var center by mutableStateOf(Offset.Zero)
        private set
    var progress by mutableFloatStateOf(0f)
        private set

    fun press(at: Offset) {
        center = at
        progress = 1f
    }
    fun drag(at: Offset) { center = at }
    fun release() { progress = 0f }
}

@Composable
internal fun rememberGlassGlowState(): GlassGlowState {
    val scope = rememberCoroutineScope()
    return remember(scope) { GlassGlowState(scope) }
}

@Composable
internal fun rememberGlassGlow(interactionSource: InteractionSource?): GlassGlowState? =
    if (interactionSource == null) null else rememberGlassGlowState()
