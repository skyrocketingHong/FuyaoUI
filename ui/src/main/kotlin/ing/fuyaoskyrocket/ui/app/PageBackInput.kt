// SPDX-License-Identifier: GPL-3.0-only
package ing.fuyaoskyrocket.ui.app

import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput

internal class ScaleDrag(var touch: ScaleGesture, var committed: Boolean = false)

/** Install at default priority only while a fragment stack uses Scale. AndroidX
 * still routes to the active handler (including a dirty editor or selection).
 * Reserve the second half of the seekable animator for the post-release slide. */
@RequiresApi(36)
class PageBackInput(private val window: OnBackInvokedDispatcher) :
    NavigationEventInput(), OnBackAnimationCallback {
    internal var drag: ScaleDrag? = null
        private set

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        if (hasEnabledHandlers) window.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this)
        else window.unregisterOnBackInvokedCallback(this)
    }

    override fun onRemoved() {
        window.unregisterOnBackInvokedCallback(this)
        drag = null
    }

    private fun BackEvent.touch() = ScaleGesture(progress, swipeEdge == BackEvent.EDGE_LEFT, touchY)
    private fun BackEvent.seek() = NavigationEvent(swipeEdge = swipeEdge, touchX = touchX, touchY = touchY,
        progress = progress * ScaleSeekLimit, frameTimeMillis = frameTimeMillis)

    override fun onBackStarted(backEvent: BackEvent) {
        drag = ScaleDrag(backEvent.touch())
        dispatchOnBackStarted(backEvent.seek())
    }

    override fun onBackProgressed(backEvent: BackEvent) {
        drag?.touch = backEvent.touch()
        dispatchOnBackProgressed(backEvent.seek())
    }

    override fun onBackCancelled() {
        dispatchOnBackCancelled()
        drag = null
    }

    override fun onBackInvoked() {
        drag?.committed = true
        dispatchOnBackCompleted()
        drag = null
    }
}
