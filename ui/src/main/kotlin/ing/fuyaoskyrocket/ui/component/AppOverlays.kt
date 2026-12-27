package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.AppControlFamily
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.glassNavigationBarClearance
import ing.fuyaoskyrocket.ui.isGlassNavigationBarVisible

/** Dialog with app-owned fields or actions. All controls stay in the dialog window,
 * and the finish callback only fires after dismissal. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FuyaoDialog(
    show: Boolean, onDismissRequest: () -> Unit, title: String? = null, summary: String? = null,
    onDismissFinished: () -> Unit = {}, content: @Composable () -> Unit,
) {
    val current by rememberUpdatedState(show)
    val finish by rememberUpdatedState(onDismissFinished)
    val dismiss = { if (current) onDismissRequest() }
    skin.renderDialog(show, dismiss, title, summary, { if (!current) finish() }, content)
}

@Composable
internal fun AfterDismiss(visible: Boolean, onDismissFinished: () -> Unit) {
    val finish by rememberUpdatedState(onDismissFinished)
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) shown = true
        else if (shown) {
            shown = false
            finish()
        }
    }
}

/**
 * Theme-aware alert dialog. The Miuix style shows the native miuix window dialog
 * with its own button row; the other styles keep the Material 3 alert dialog.
 *
 * The wrapper stays in composition while hidden so the exit survives: [onDismiss]
 * only asks the parent to flip [visible] back to false, and [onDismissFinished]
 * runs once after the dialog has actually finished closing (never for a dialog
 * that was never shown).
 */
@Composable
fun FuyaoDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String? = null,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit = {},
) {
    val latestVisible by rememberUpdatedState(visible)
    val latestOnDismissFinished by rememberUpdatedState(onDismissFinished)
    // Once a dismiss is in flight the latest visible is false; reject every
    // confirm/cancel entry from then on. Business actions are triggered by the
    // buttons only, never by the finished callback.
    val guardedConfirm: () -> Unit = { if (latestVisible) onConfirm() }
    val guardedDismiss: () -> Unit = { if (latestVisible) onDismiss() }
    val finished = { if (!latestVisible) latestOnDismissFinished() }
    skin.renderDialog(visible, title, message, confirmText, guardedConfirm, dismissText, guardedDismiss, finished)
}

/** Each mounted presenter handles one message at a time. Leaving finishes the
 * current request and leaves pending sends for the next presenter. */
class AppSnackbarHostState(@Suppress("UNUSED_PARAMETER") controls: AppControlFamily = DefaultControlFamily) {
    private class Request(val text: String) {
        val done = kotlinx.coroutines.CompletableDeferred<Unit>()
    }
    private val messages = kotlinx.coroutines.channels.Channel<Request>(onUndeliveredElement = { it.done.complete(Unit) })

    suspend fun showSnackbar(message: String) {
        val request = Request(message)
        try {
            messages.send(request)
            request.done.await()
        } finally {
            request.done.cancel()
        }
    }

    internal suspend fun present(show: suspend (String) -> Unit) {
        for (request in messages) {
            try {
                if (request.done.isActive) show(request.text)
            } finally {
                request.done.complete(Unit)
            }
        }
    }
}

@Composable
fun rememberAppSnackbarHostState(): AppSnackbarHostState = remember { AppSnackbarHostState() }

@Composable
fun FuyaoSnackbar(
    state: AppSnackbarHostState,
    modifier: Modifier = Modifier,
    hostSlotBottom: Dp = 0.dp,
) {
    // The floating Liquid Glass tab bar would cover a bottom-anchored snackbar.
    val clearanceModifier = if (isGlassNavigationBarVisible()) {
        modifier.padding(bottom = maxOf(0.dp, glassNavigationBarClearance() - hostSlotBottom))
    } else {
        modifier
    }
    skin.renderSnackbar(state, clearanceModifier)
}

/** One entry of an [FuyaoDropdownMenu]. */
data class AppDropdownItem(
    val text: String,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * Theme-aware dropdown menu anchored to the caller's layout position. The Miuix style
 * shows the native miuix list popup with its dropdown rows; the other styles keep
 * the Material 3 dropdown menu.
 */
@Composable
fun FuyaoDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    items: List<AppDropdownItem>,
) {
    skin.renderDropdownMenu(expanded, onDismiss, items)
}
