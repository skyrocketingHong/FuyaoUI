package ing.fuyaoskyrocket.ui.app

import androidx.annotation.RestrictTo
import androidx.compose.animation.core.animate
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.staticCompositionLocalOf
import ing.fuyaoskyrocket.ui.AppMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Only provided to the primary glass bar, never to embedded bars or editor previews. */
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
val LocalDockDrag = staticCompositionLocalOf<((Float?) -> Unit)?> { null }

/**
 * Keep preview and settlement in one PagerState.scroll transaction. The settled page,
 * its accessibility state and the saved ID must not change as the finger crosses a tab.
 */
internal class DockDrag(
    private val pager: PagerState,
    private val scope: CoroutineScope,
    private val motion: Boolean,
) {
    private class Drag(start: Float, var target: Int) {
        val position = MutableStateFlow<Float?>(start)
        lateinit var job: Job
    }
    private var current: Drag? = null

    fun preview(position: Float?) {
        if (position == null) {
            finish(pager.settledPage)
            return
        }
        val drag = current
        if (drag != null) {
            drag.position.value = position
            return
        }
        val start = Drag(position, pager.settledPage)
        current = start
        start.job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                pager.scroll {
                    fun move(x: Float) {
                        val page = x.roundToInt()
                        with(pager) {
                            updateTargetPage(page)
                            updateCurrentPage(page, x - page)
                        }
                    }
                    start.position.takeWhile { it != null }.collect { it?.let(::move) }
                    val from = pager.currentPage + pager.currentPageOffsetFraction
                    val to = start.target.toFloat()
                    if (motion && from != to) {
                        animate(from, to, animationSpec = AppMotion.TabScroll) { x, _ -> move(x) }
                    }
                    move(to)
                }
            } finally {
                if (current === start) current = null
            }
        }
    }

    /** Only an accepted navigation request replaces the rollback destination. */
    fun finish(index: Int): Job? {
        val drag = current ?: return null
        current = null
        drag.target = index
        drag.position.value = null
        return drag.job
    }
}
