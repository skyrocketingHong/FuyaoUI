package ing.fuyaoskyrocket.ui.app

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.launch

/** Same system-respecting tick as the glass lens. There is no delayed confirmation. */
internal fun View.tabTick() {
    if (isAttachedToWindow && hasWindowFocus()) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}

/** Observe only a real body drag and its fling. Taps and glass previews have their own owner. */
internal class TabCrossings {
    private var last: Int? = null
    private var touching = false

    fun start(page: Int) {
        touching = true
        last = page
    }

    fun release(scrolling: Boolean) {
        touching = false
        if (!scrolling) last = null
    }

    fun cancel() = release(false)

    fun moved(page: Int, scrolling: Boolean): Boolean {
        val previous = last ?: return false
        last = if (touching || scrolling) page else null
        return page != previous
    }
}

@Composable
internal fun FollowTabDrag(state: PagerState) {
    val view = LocalView.current
    LaunchedEffect(state, view) {
        val crossings = TabCrossings()
        launch {
            state.interactionSource.interactions.collect { event ->
                when (event) {
                    is DragInteraction.Start -> crossings.start(state.currentPage)
                    is DragInteraction.Stop -> crossings.release(state.isScrollInProgress)
                    is DragInteraction.Cancel -> crossings.cancel()
                }
            }
        }
        snapshotFlow { state.currentPage to state.isScrollInProgress }.collect { (page, moving) ->
            if (crossings.moved(page, moving)) view.tabTick()
        }
    }
}
