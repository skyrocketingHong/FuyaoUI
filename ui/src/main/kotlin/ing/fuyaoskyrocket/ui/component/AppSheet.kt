package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.capabilities
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.ListItemDefaults
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppPickerPresentation
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.animateLayoutSize

internal val ChoiceSheetOuterInset = 8.dp

@Composable
internal fun choiceSheetTextInset() =
    if (skin.segmented)
        ChoiceSheetOuterInset + ListItemDefaults.ContentPadding.calculateStartPadding(LocalLayoutDirection.current)
    else AppUiTheme.spacing.contentInset

/**
 * Theme-aware modal bottom sheet. The Miuix style shows the native miuix window
 * bottom sheet; the other styles keep the Material 3 modal sheet.
 *
 * The wrapper stays in composition while hidden so the exit animation survives:
 * [onDismiss] only asks the parent to flip [visible] back to false, and
 * [onDismissFinished] runs once after the window has actually finished closing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuyaoBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onDismissFinished: () -> Unit = {},
    content: @Composable () -> Unit,
) = SheetWindow(visible, onDismiss, modifier, title, onDismissFinished, scrollable = false, content)

/**
 * A measured, independently scrolling sheet. Apply [content] padding to the list's
 * content and bind FuyaoScrollEdge to the same state. Static dialogs retain their
 * platform presentation and never sample the underlying activity.
 */
@Composable
fun FuyaoScrollableSheet(
    visible: Boolean, onDismiss: () -> Unit, title: String?, modifier: Modifier = Modifier,
    onDismissFinished: () -> Unit = {}, titleInset: Dp = AppUiTheme.spacing.contentInset,
    content: @Composable (PaddingValues) -> Unit,
) {
    val modern = AppUiTheme.capabilities.collapsingTitle
    val sheet = AppUiTheme.policy.picker == ing.fuyaoskyrocket.ui.AppPickerPresentation.NativeBottomSheet
    SheetWindow(visible, onDismiss, modifier, if (modern) null else title, onDismissFinished, scrollable = true) {
        if (sheet) FuyaoSheetViewport(if (modern) title else null, titleInset, content)
        else content(PaddingValues())
    }
}

/** Also used by host-owned native sheets with save, cancellation and exit guards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuyaoSheetViewport(
    title: String?, titleInset: Dp = AppUiTheme.spacing.contentInset,
    content: @Composable (PaddingValues) -> Unit,
) {
    OverlayContent {
        ScaffoldLayout(Modifier, topBar = {
            if (!title.isNullOrBlank()) {
                val scroll = LocalTitleScroll.current
                if (scroll != null) {
                    CollapsingTopBar(title, null, null, scroll, Modifier, Modifier, Modifier, titleInset)
                } else {
                    FuyaoText(title, Modifier.fillMaxWidth().padding(horizontal = titleInset, vertical = 12.dp)
                        .semantics { heading() }, style = AppUiTheme.textStyles.pageTitle)
                }
            }
        }, insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            bottomBar = null, content = content, sheet = true)
    }
}

/** A scrolling body owns its trailing safe area. Keep fixed buttons inside the native insets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SheetWindow(
    visible: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier, title: String? = null,
    onDismissFinished: () -> Unit, scrollable: Boolean, content: @Composable () -> Unit,
) {
    skin.renderSheet(visible, onDismiss, modifier, title, onDismissFinished, scrollable, content)
}

internal data class SheetSettlePhase(
    val hidden: Boolean,
    val animating: Boolean,
    val wanted: Boolean,
)

/** Keeps the native sheet viewport fixed and lets centered dialogs wrap shorter lists. */
@Composable
internal fun AppPickerWindowContent(isLoading: Boolean, content: @Composable (Modifier) -> Unit) {
    val nativeSheet = AppUiTheme.policy.picker == AppPickerPresentation.NativeBottomSheet
    val viewport = if (nativeSheet) Modifier.fillMaxHeight(0.9f)
        else Modifier.animateLayoutSize(Alignment.TopCenter)
    Box(Modifier.fillMaxWidth().then(viewport), contentAlignment = Alignment.TopCenter) {
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FuyaoCircularProgress()
            }
        } else {
            content(if (nativeSheet) Modifier.fillMaxHeight() else Modifier)
        }
    }
}
