package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.lollipop.*
import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.AppControlFamily
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import ing.fuyaoskyrocket.ui.toolbarLens
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppUiTheme

/**
 * Toolbar icon button: a 48×48dp touch slot with a 24dp icon and an optional
 * 44dp lens, shared by the modern styles so title-row actions keep one
 * geometry. Unlike [FuyaoIconButton] it takes the icon directly — the
 * description is required so every toolbar action stays labelled for
 * accessibility.
 *
 * The Holo backend ignores the vector: named framework glyphs must use the
 * [symbol overload][FuyaoToolbarAction] so the era bitmaps render; a raw
 * vector reaches Holo only as explicitly-declared business imagery.
 */
@Composable
fun FuyaoToolbarAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Lollipop -> LollipopActionButton(onClick, modifier, enabled) { FuyaoIcon(icon, contentDescription, Modifier.size(AppUiTheme.icons.actionSize)) }

        AppControlFamily.Eclair -> EclairToolbarButton(contentDescription, onClick, modifier, enabled)

        AppControlFamily.Holo ->
            // Business imagery only: framework glyphs come through the symbol
            // overload so the era bitmaps render instead of a modern vector.
            ing.fuyaoskyrocket.ui.holo.HoloActionButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            ) {
                FuyaoIcon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(AppUiTheme.icons.actionSize),
                )
            }

        AppControlFamily.Mochi, AppControlFamily.Miuix, AppControlFamily.Material2, AppControlFamily.Material3 ->
            ToolbarButton(onClick, modifier, enabled) {
                FuyaoIcon(icon, contentDescription, Modifier.size(AppUiTheme.icons.actionSize))
            }
    }
}

/**
 * The named-symbol toolbar action: 48dp slot, 24dp glyph on the modern
 * backends; the imported era bitmap inside the Widget.Holo.ActionButton
 * chrome (action-bar-height visual, ≥48dp hit area) under Holo.
 */
@Composable
fun FuyaoToolbarAction(
    symbol: AppSymbol,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Lollipop -> LollipopActionButton(onClick, modifier, enabled) { LollipopSymbolIcon(symbol, contentDescription) }

        AppControlFamily.Eclair -> EclairToolbarButton(contentDescription, onClick, modifier, enabled, symbol)

        AppControlFamily.Holo -> ing.fuyaoskyrocket.ui.holo.HoloActionButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            ing.fuyaoskyrocket.ui.holo.HoloSymbolIcon(
                symbol = symbol,
                contentDescription = contentDescription,
            )
        }

        AppControlFamily.Mochi, AppControlFamily.Miuix, AppControlFamily.Material2, AppControlFamily.Material3 ->
            ToolbarButton(onClick, modifier, enabled) {
                AppSymbolIcon(symbol, contentDescription, Modifier.size(AppUiTheme.icons.actionSize))
            }
    }
}

@Composable
private fun ToolbarButton(
    onClick: () -> Unit, modifier: Modifier, enabled: Boolean, icon: @Composable () -> Unit,
) {
    val lens = toolbarLens()
    FuyaoIconButton(onClick, modifier.size(48.dp), enabled) {
        if (lens == null) icon()
        else Box(Modifier.size(44.dp).then(lens), contentAlignment = Alignment.Center) { icon() }
    }
}
