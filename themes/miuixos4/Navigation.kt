// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
// Adapted from MiuixGlassNavigationBar.kt and MiuixSettingsPage.kt.
// FuyaoUI retains the pager, route decisions, safe sources and optional Photos dock.
package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.DockBackground
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.NavigationItems
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.isDark
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults as Bar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults as Rail
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Read only the host's registered SDR layers. Never capture the pager or the bar. */
private class DockSource(private val background: DockBackground) : Backdrop {
    override val isCoordinatesDependent = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float,
    ) {
        if (coordinates == null || !coordinates.isAttached) return
        background.drawBarSource(this, coordinates.positionInRoot(), downscaleFactor)
    }
}

private val lineBreaks = Regex("[\\r\\n\\u0085\\u2028\\u2029]")

@Composable
private fun NavigationItems.labels(width: Int): List<GlassNavigationItem> {
    val measure = rememberTextMeasurer()
    val size = with(LocalDensity.current) {
        if (fontScale >= 1.6f) Bar.LargeLabelSize.toSp() else Bar.LabelSize.toSp()
    }
    val style = MiuixTheme.textStyles.footnote2.copy(fontSize = size)
    return remember(items, width, style, measure) {
        items.map { item ->
            val label = item.label.replace(lineBreaks, " ")
            fun layout(text: String, overflow: TextOverflow) = measure.measure(
                text, style, overflow, softWrap = false, maxLines = 1,
                constraints = Constraints(maxWidth = width),
            )
            val result = layout(label, TextOverflow.Ellipsis)
            val caption = if (result.isLineEllipsized(0)) {
                var prefix = label.take(result.getLineEnd(0, visibleEnd = true)).trimEnd()
                while (prefix.isNotEmpty() && layout("$prefix…", TextOverflow.Clip).hasVisualOverflow) {
                    prefix = prefix.substring(0, prefix.offsetByCodePoints(prefix.length, -1)).trimEnd()
                }
                "$prefix…"
            } else label
            GlassNavigationItem(item.icon, caption, contentDescription = item.label)
        }
    }
}

@Composable
private fun Modifier.returnToTop(state: NavigationItems): Modifier {
    val action = state.reselect ?: return this
    val label = stringResource(R.string.fuyao_top)
    return semantics {
        customActions = listOf(CustomAccessibilityAction(label) {
            action(state.selected)
            true
        })
    }
}

@Composable
internal fun Os4NavigationBar(state: NavigationItems, background: DockBackground?) {
    // GlassNavigationItem has no enabled slot. Keep the native disabled semantics.
    if (state.items.isEmpty()) return
    if (state.items.any { !it.enabled }) {
        MiuixRenderers.RenderNavigationBar(state, background)
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        val count = state.items.size
        // InstallerX uses the rc08 maxWidth rule. In rc06 the width is set on the modifier.
        val limit = minOf(344.dp, Bar.ContentPaddingHorizontal * 2 + 82.dp * count)
        val width = minOf(limit, maxWidth - 48.dp)
        val density = LocalDensity.current
        val slot = with(density) { (width.roundToPx() - 2 * Bar.ContentPaddingHorizontal.roundToPx()) / count }
        if (slot < with(density) { 48.dp.roundToPx() }) {
            MiuixRenderers.RenderNavigationBar(state, background)
            return@BoxWithConstraints
        }
        val labelWidth = slot - with(density) { 2 * Bar.IndicatorOverhang.roundToPx() } - 1
        val bottom = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues().calculateBottomPadding()
        val appearance = LocalAppearance.current
        val source = if (background != null && LocalView.current.isHardwareAccelerated) {
            remember(background) { DockSource(background) }
        } else null
        // The native indicator and accessibility selection share one index. Only
        // committed routes can select a tab. Requests may be refused by the host.
        GlassNavigationBar(
            items = state.labels(labelWidth),
            selectedIndex = state.items.indexOfFirst { it.id == state.selected },
            onSelect = { state.request(state.items[it].id) },
            backdrop = source,
            defaultWindowInsetsPadding = false,
            style = GlassDefaults.style(appearance.mode.isDark()),
            material = Bar.material().copy(blurRadius = appearance.navigationBlur.coerceIn(0, 36).dp),
            modifier = Modifier.width(width).padding(bottom = maxOf(24.dp, bottom + 8.dp)).returnToTop(state),
        )
    }
}

@Composable
internal fun Os4NavigationRail(state: NavigationItems) {
    if (state.items.isEmpty()) return
    if (state.items.any { !it.enabled }) {
        MiuixRenderers.RenderNavigationRail(state)
        return
    }
    // The shared host measures a separate rail column. Keep the panel expanded
    // and solid because there is no approved page layer underneath this column.
    GlassNavigationRail(
        items = remember(state.items) { state.items.map { GlassNavigationItem(it.icon, it.label, it.label) } },
        selectedIndex = state.items.indexOfFirst { it.id == state.selected },
        onSelect = { state.request(state.items[it].id) },
        backdrop = null,
        showToggle = false,
        defaultWindowInsetsPadding = false,
        style = GlassDefaults.style(LocalAppearance.current.mode.isDark()),
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(
            WindowInsetsSides.Start + WindowInsetsSides.Vertical,
        )).width(Rail.ExpandedWidth + Rail.Margin * 2).returnToTop(state),
    )
}
