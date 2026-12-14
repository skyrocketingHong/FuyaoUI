package ing.fuyaoskyrocket.ui.legacy

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

internal class AnchoredMenuTiming(private val panelMillis: Int, count: Int, val spatial: Boolean) {
    private val fadeMillis = (panelMillis / 5).coerceAtLeast(1)
    val totalMillis = if (spatial) {
        maxOf(panelMillis, panelMillis / 2 + (count - 1).coerceAtLeast(0) * 25 + fadeMillis)
    } else panelMillis

    fun panel(progress: Float): Float = (progress * totalMillis / panelMillis).coerceIn(0f, 1f)

    fun row(progress: Float, index: Int): Float = if (spatial) {
        ((progress * totalMillis - panelMillis / 2 - index * 25) / fadeMillis).coerceIn(0f, 1f)
    } else 1f

    fun isRowRevealed(progress: Float, index: Int): Boolean = row(progress, index) == 1f
}

/** Ignore presses that start during the row fade without disabling keyboard focus or actions. */
internal fun Modifier.anchoredMenuRowPointerGate(
    timing: AnchoredMenuTiming,
    index: Int,
    progress: () -> Float,
): Modifier = if (timing.spatial) pointerInput(timing, index) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (!timing.isRowRevealed(progress(), index)) {
            down.consume()
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
} else this
