package ing.fuyaoskyrocket.ui.mochi

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import ing.fuyaoskyrocket.ui.component.*
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.*
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection

@Composable
internal fun MochiWindow(
    visible: Boolean, dismiss: () -> Unit, title: String?, message: String?, finish: () -> Unit,
    confirm: String? = null, accept: (() -> Unit)? = null, cancel: String? = null,
    content: @Composable () -> Unit = {},
) {
    val showing by rememberUpdatedState(visible)
    val finished by rememberUpdatedState(finish)
    // Mochi calls onDismissRequest immediately after a button callback. A
    // confirmation must never run both the commit and cancellation paths.
    var accepted = false
    val actions = buildList {
        if (cancel != null) add(MochiDialogAction(cancel, MochiDialogActionRole.Cancel))
        if (confirm != null) add(MochiDialogAction(confirm, MochiDialogActionRole.Primary) {
            accepted = true
            accept?.invoke()
        })
    }.toImmutableList()
    MochiOverlayMaterial {
        OverlayContent {
            MochiDialog(visible, { if (!accepted && showing) dismiss() }, title.orEmpty(), actions,
                message = message, dismissOnOutsideTap = true) {
                DisposableEffect(Unit) { onDispose { if (!showing) finished() } }
                content()
            }
        }
    }
}

@Composable
internal fun MochiPanel(
    visible: Boolean, dismiss: () -> Unit, modifier: Modifier, title: String?, finish: () -> Unit,
    scrollable: Boolean, content: @Composable () -> Unit,
) {
    val state = rememberMochiSheetState(initial = if (scrollable) MochiSheetDetent.Large else MochiSheetDetent.Medium)
    val showing by rememberUpdatedState(visible)
    val finished by rememberUpdatedState(finish)
    LaunchedEffect(visible) {
        if (visible) state.show() else if (state.isVisible) state.hide()
    }
    MochiOverlayMaterial {
        OverlayContent {
            MochiSheet(state, MochiSheetPresentation.Adaptive, modifier, onDismiss = {
                // onDismiss runs after the exit, for gestures and programmatic closes.
                if (showing) dismiss()
                finished()
            }, hideNavigationBar = false) {
                if (!title.isNullOrBlank()) FuyaoSectionHeading(title)
                if (scrollable) content()
                else Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()) {
                    content()
                }
            }
        }
    }
}

// The public API receives an external anchor. MochiDropdown owns its own
// trigger, so use the native list inside a focusable platform popup here.
@Composable
internal fun MochiMenu(items: List<AppDropdownItem>, dismiss: () -> Unit) {
    OverlayContent {
        Popup(onDismissRequest = dismiss, properties = PopupProperties(focusable = true)) {
            MochiListSection(Modifier.widthIn(min = 160.dp, max = 320.dp).verticalScroll(rememberScrollState())) {
                items.forEach { item ->
                    MochiListRow(item.text, enabled = item.enabled, checked = item.selected, onClick = item.onClick)
                }
            }
        }
    }
}
