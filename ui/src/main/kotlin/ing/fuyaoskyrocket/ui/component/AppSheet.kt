package ing.fuyaoskyrocket.ui.component

import androidx.compose.runtime.SideEffect
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.compose.ui.platform.LocalView
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.findViewTreeNavigationEventDispatcherOwner
import ing.fuyaoskyrocket.ui.lollipop.*
import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.AppControlFamily
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import ing.fuyaoskyrocket.ui.legacy.LegacyFrameFace
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppSpacing
import ing.fuyaoskyrocket.ui.AppPickerPresentation
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.animateLayoutSize
import ing.fuyaoskyrocket.ui.holo.HoloDialog
import ing.fuyaoskyrocket.ui.holo.HoloDialogTitle
import ing.fuyaoskyrocket.ui.holo.rememberHoloDrawable
import ing.fuyaoskyrocket.ui.holo.HoloAsset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults

internal val ChoiceSheetOuterInset = 8.dp

@Composable
internal fun choiceSheetTextInset() =
    if (AppUiTheme.policy.controls == AppControlFamily.Material3)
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
    val modern = AppUiTheme.style.effects
    val sheet = modern || AppUiTheme.policy.controls == AppControlFamily.Material2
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
    val latestVisible by rememberUpdatedState(visible)
    val latestOnDismissFinished by rememberUpdatedState(onDismissFinished)
    if (AppUiTheme.policy.controls == AppControlFamily.Mochi) {
        ing.fuyaoskyrocket.ui.mochi.MochiPanel(visible, onDismiss, modifier, title, onDismissFinished, scrollable, content)
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Material2) {
        ing.fuyaoskyrocket.ui.material2.RoundedModalSheet(
            visible, onDismiss, modifier, title, onDismissFinished, scrollable, content,
        )
        return
    }
    if (AppUiTheme.motion.picker == ing.fuyaoskyrocket.ui.AppPickerPresentation.Material2014Dialog) {
        OverlayContent {
            LollipopDialog(visible, onDismiss, { if (!latestVisible) latestOnDismissFinished() }) {
                LollipopChoiceContent(title) { content() }
            }
        }
        return
    }
    if (AppUiTheme.motion.picker == ing.fuyaoskyrocket.ui.AppPickerPresentation.ClassicDialog) {
        OverlayContent {
            EclairDialog(visible, onDismiss, { if (!latestVisible) latestOnDismissFinished() }) {
                EclairChoiceContent(title) { content() }
            }
        }
        return
    }
    if (AppUiTheme.motion.picker == ing.fuyaoskyrocket.ui.AppPickerPresentation.HoneycombDialog) {
        OverlayContent {
            HoloDialog(visible, onDismiss, { if (!latestVisible) latestOnDismissFinished() }) {
                ing.fuyaoskyrocket.ui.honeycomb.HoneycombChoiceContent(title) { content() }
            }
        }
        return
    }
    if (AppUiTheme.motion.picker == ing.fuyaoskyrocket.ui.AppPickerPresentation.HoloDialog) {
        // The era presentation of every catalog picker (round-9 043 §三): a
        // floating list dialog — no drag handle, no rounded bottom sheet. The
        // public contract (visible/onDismiss/onDismissFinished) is unchanged;
        // content lists scroll inside the capped window.
        OverlayContent {
            HoloDialog(
                visible = visible,
                onDismiss = onDismiss,
                onDismissFinished = {
                    if (!latestVisible) latestOnDismissFinished()
                },
            ) {
                HoloChoiceDialogContent(title = title) {
                    content()
                }
            }
        }
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Miuix) {
        // The miuix window owns its mounting: it keeps the window alive until the
        // exit animation ends, cancels that exit when show turns true again, and
        // skips onDismissFinished for a cancelled close.
        top.yukonga.miuix.kmp.window.WindowBottomSheet(
            show = visible,
            modifier = if (scrollable) modifier.windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top)) else modifier,
            defaultWindowInsetsPadding = !scrollable,
            title = title,
            onDismissRequest = onDismiss,
            onDismissFinished = {
                if (!latestVisible) latestOnDismissFinished()
            },
            // Round-7 029: no host-level horizontal inset — the native default
            // 24dp stacked with the content's own 16/4 frame margins into a
            // 40dp double inset. The content frames itself; only the (zero)
            // vertical default is kept verbatim.
            insideMargin = DpSize(0.dp, BottomSheetDefaults.insideMargin.height),
            content = {
                // The sheet lives in its own window; see the Material branch below.
                OverlayContent {
                    content()
                }
            },
        )
    } else {
        // mounted=false: the Material sheet window is not composed at all.
        // visible=false with mounted=true: the native sheet plays its exit.
        var mounted by remember { mutableStateOf(false) }
        // A fresh mount is auto-shown by ModalBottomSheet itself once its anchors
        // exist; track it so the coordinator does not stack a competing show job.
        var justMounted by remember { mutableStateOf(false) }
        val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
        )
        // Drives the sheet towards the requested visibility. This job may be
        // cancelled when a native dismiss path (scrim tap, swipe, back) or a user
        // drag takes over the sheet state's drag mutex; releasing the window is
        // owned by the observer below, which survives that cancellation.
        LaunchedEffect(visible, mounted) {
            when {
                !mounted -> {
                    if (visible) {
                        justMounted = true
                        mounted = true
                    }
                }
                visible -> {
                    if (justMounted) {
                        justMounted = false
                    } else {
                        // A reopen after a dismiss: the native auto-show effect has
                        // already run for this mount and will not fire again.
                        sheetState.show()
                    }
                }
                else -> {
                    justMounted = false
                    sheetState.hide()
                }
            }
        }
        // Releases the window exactly once after the sheet settles hidden while
        // unwanted, regardless of which coroutine animated it there.
        LaunchedEffect(mounted) {
            if (!mounted) return@LaunchedEffect
            snapshotFlow {
                SheetSettlePhase(
                    hidden = sheetState.currentValue == SheetValue.Hidden,
                    animating = sheetState.isAnimationRunning,
                    wanted = latestVisible,
                )
            }.collect { phase ->
                if (!phase.wanted && !phase.animating) {
                    if (phase.hidden) {
                        if (!latestVisible) {
                            mounted = false
                            latestOnDismissFinished()
                        }
                    } else {
                        // Settled expanded although the parent asked to close (a
                        // gesture took over mid-exit): honour the parent's intent.
                        launch { sheetState.hide() }
                    }
                }
            }
        }
        if (mounted) {
            // A scoped page dispatcher survives across the dialog composition. Bind the
            // whole Material sheet (including its predictive handler) to its own window.
            var dialogOwner by remember { mutableStateOf<NavigationEventDispatcherOwner?>(null) }
            val dispatcher = dialogOwner?.let { arrayOf(LocalNavigationEventDispatcherOwner provides it) }
                ?: emptyArray()
            CompositionLocalProvider(*dispatcher) {
                androidx.compose.material3.ModalBottomSheet(
                    onDismissRequest = onDismiss,
                    modifier = modifier,
                    sheetState = sheetState,
                    contentWindowInsets = {
                        if (scrollable) WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        else androidx.compose.material3.BottomSheetDefaults.modalWindowInsets
                    },
                ) {
                    val owner = LocalView.current.findViewTreeNavigationEventDispatcherOwner()
                    if (owner != null && owner !== LocalNavigationEventDispatcherOwner.current) {
                        SideEffect { dialogOwner = owner }
                    }
                    OverlayContent {
                        if (title != null) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // Match the horizontal inset of the sheet's row content.
                                    .padding(
                                        start = choiceSheetTextInset(),
                                        end = choiceSheetTextInset(),
                                        bottom = AppSpacing.lg,
                                    ),
                            )
                        }
                        content()
                    }
                }
            }
        }
    }
}

private data class SheetSettlePhase(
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


/**
 * The catalog dialog's shared frame: title (era dialog title style), the 2dp
 * theme divider, and the content constrained to a share of the screen so long
 * catalogs scroll inside the window with the title staying put.
 */
@Composable
private fun HoloChoiceDialogContent(
    title: String?,
    content: @Composable () -> Unit,
) {
    val frame = rememberHoloDrawable(HoloAsset.DialogFrame)
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val maxDialogWidth = minOf(configuration.screenWidthDp.dp - 16.dp, 560.dp)
    ing.fuyaoskyrocket.ui.legacy.LegacyDialogSurface(
        frame = frame,
        color = ing.fuyaoskyrocket.ui.holo.holoDialogSurfaceColor(),
        face = LegacyFrameFace.RoundOutline,
        modifier = Modifier
            .width(maxDialogWidth)
            .heightIn(max = configuration.screenHeightDp.dp * .85f),
    ) {
        if (title != null) HoloDialogTitle(title)
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .heightIn(max = (configuration.screenHeightDp.dp * 0.75f))
                .padding(bottom = 8.dp),
        ) {
            CompositionLocalProvider(
                ing.fuyaoskyrocket.ui.holo.LocalHoloListPadding provides 16.dp,
            ) {
                content()
            }
        }
    }
}
