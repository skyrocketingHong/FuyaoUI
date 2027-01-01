// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
// Adapted from InstallerMiuixDialogs.kt and MiuixAdaptiveComponents.kt.
// FuyaoUI owns the selection transaction and the scrolling sheet viewport.
package ing.fuyaoskyrocket.ui.component

import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.isDark
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** A separate window or an isolated sample has no page popup host. Externally
 * anchored menus keep their window implementation and disabled item semantics. */
@RequiresApi(33)
internal object MiuixOs4Overlays : OverlayRenderer by MiuixRenderers, PreferenceRenderer by MiuixRenderers {
    @Composable
    override fun RenderDialog(
        show: Boolean,
        onDismissRequest: () -> Unit,
        title: String?,
        summary: String?,
        onDismissFinished: () -> Unit,
        content: @Composable () -> Unit,
    ) {
        if (!hasOs4PopupHost()) {
            MiuixRenderers.RenderDialog(show, onDismissRequest, title, summary, onDismissFinished, content)
            return
        }
        Os4Overlay { backdrop ->
            GlassDialog(
                show = show,
                onDismissRequest = onDismissRequest,
                onDismissFinished = onDismissFinished,
                backdrop = backdrop,
                renderInRootScaffold = false,
                title = title,
                summary = summary,
            ) {
                OverlayContent(content)
            }
        }
    }

    @Composable
    override fun RenderDialog(
        visible: Boolean,
        title: String,
        message: String,
        confirmText: String,
        onConfirm: () -> Unit,
        dismissText: String?,
        onDismiss: () -> Unit,
        onDismissFinished: () -> Unit,
    ) {
        if (!hasOs4PopupHost()) {
            MiuixRenderers.RenderDialog(
                visible, title, message, confirmText, onConfirm, dismissText, onDismiss, onDismissFinished,
            )
            return
        }
        RenderDialog(visible, onDismiss, title, message, onDismissFinished) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (dismissText != null) {
                    GlassDialogButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text(dismissText, style = MiuixTheme.textStyles.button)
                    }
                }
                GlassDialogButton(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(confirmText, style = MiuixTheme.textStyles.button)
                }
            }
        }
    }

    @Composable
    override fun RenderSheet(
        visible: Boolean,
        onDismiss: () -> Unit,
        modifier: Modifier,
        title: String?,
        onDismissFinished: () -> Unit,
        scrollable: Boolean,
        content: @Composable () -> Unit,
    ) {
        if (!hasOs4PopupHost()) {
            MiuixRenderers.RenderSheet(visible, onDismiss, modifier, title, onDismissFinished, scrollable, content)
            return
        }
        // Miuix limits the sheet to the space below the status bar. A scrolling
        // viewport owns its remaining insets, title and progressive blur.
        val latestVisible by rememberUpdatedState(visible)
        Os4Overlay { backdrop ->
            GlassBottomSheet(
                show = visible,
                onDismissRequest = onDismiss,
                onDismissFinished = { if (!latestVisible) onDismissFinished() },
                backdrop = backdrop,
                renderInRootScaffold = false,
                modifier = modifier,
                title = title,
                defaultWindowInsetsPadding = !scrollable,
                insideMargin = if (scrollable) DpSize.Zero else GlassBottomSheetDefaults.InsideMargin,
            ) {
                OverlayContent {
                    if (scrollable) {
                        content()
                    } else {
                        val safe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                        Column(Modifier.windowInsetsPadding(safe)) { content() }
                    }
                }
            }
        }
    }

    @Composable
    override fun RenderInlineChoice(
        title: String,
        labels: List<String>,
        selected: Int,
        modifier: Modifier,
        materialIcon: ImageVector?,
        choose: (Int, FocusRequester) -> Unit,
    ) {
        if (!hasOs4PopupHost()) {
            MiuixRenderers.RenderInlineChoice(title, labels, selected, modifier, materialIcon, choose)
            return
        }
        val trigger = remember { FocusRequester() }
        Os4Overlay { backdrop ->
            GlassDropdownPreference(
                title = title,
                items = labels,
                selectedIndex = selected,
                onSelectedIndexChange = { index -> if (index != selected) choose(index, trigger) },
                modifier = modifier.focusRequester(trigger),
                startAction = preferenceLeading(materialIcon),
                backdrop = backdrop,
                renderInRootScaffold = false,
                visuals = GlassPopupDefaults.visuals(style = GlassDefaults.style(LocalAppearance.current.mode.isDark())),
            )
        }
    }
}
