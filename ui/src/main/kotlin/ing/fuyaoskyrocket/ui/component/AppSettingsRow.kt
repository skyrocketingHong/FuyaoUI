package ing.fuyaoskyrocket.ui.component

import ui.feice.mochi.list.MochiRowLimits
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListRow
import androidx.compose.ui.graphics.takeOrElse
import ing.fuyaoskyrocket.ui.lollipop.*
import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.AppControlFamily
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ing.fuyaoskyrocket.ui.AppComponentDefaults
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.holo.HoloSettingsRow
import ing.fuyaoskyrocket.ui.material.MaterialPreference
import ing.fuyaoskyrocket.ui.material.materialLeading
import ing.fuyaoskyrocket.ui.miuix.MiuixPreferenceIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Theme-aware settings row. The Miuix style renders the native miuix
 * [top.yukonga.miuix.kmp.basic.BasicComponent] content-slot overload with
 * theme-aware text for title and summary; the other styles keep the Material 3
 * list item. Both styles honour the same line limits and explicit colours.
 */
@OptIn(androidx.compose.material.ExperimentalMaterialApi::class)
@Composable
fun FuyaoPreference(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    titleMaxLines: Int = Int.MAX_VALUE,
    summaryMaxLines: Int = Int.MAX_VALUE,
    titleColor: Color = Color.Unspecified,
    summaryColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    if (AppUiTheme.policy.controls == AppControlFamily.Mochi) {
        val colors = MochiListDefaults.colors()
        MochiRowLimits(titleMaxLines, summaryMaxLines) {
            MochiListRow(title, modifier, onClick = onClick, subtitle = summary, leading = leading, trailing = trailing,
                colors = MochiListDefaults.colors(content = titleColor.takeOrElse { colors.content },
                    secondary = summaryColor.takeOrElse { colors.secondary }))
        }
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Material2) {
        androidx.compose.material.ListItem(
            modifier = (if (onClick != null) modifier.clickable(onClick = onClick) else modifier)
                .padding(horizontal = (AppUiTheme.spacing.contentInset - 16.dp).coerceAtLeast(0.dp)),
            icon = leading, trailing = trailing, singleLineSecondaryText = summaryMaxLines == 1,
            text = { androidx.compose.material.Text(title, style = AppUiTheme.textStyles.itemTitle,
                color = if (titleColor == Color.Unspecified) AppUiTheme.palette.foreground else titleColor,
                maxLines = titleMaxLines, overflow = TextOverflow.Ellipsis) },
            secondaryText = summary?.let { text -> { androidx.compose.material.Text(text,
                style = AppUiTheme.textStyles.body,
                color = if (summaryColor == Color.Unspecified) AppUiTheme.palette.muted else summaryColor,
                maxLines = summaryMaxLines, overflow = TextOverflow.Ellipsis) } },
        )
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Lollipop) {
        LollipopSettingsRow(title, modifier, summary, titleMaxLines, summaryMaxLines, titleColor, summaryColor, onClick, leading, trailing)
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Eclair) {
        EclairSettingsRow(title, modifier, summary, titleMaxLines, summaryMaxLines, titleColor, summaryColor, onClick, leading, trailing)
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Holo) {
        HoloSettingsRow(
            title = title,
            modifier = modifier,
            summary = summary,
            titleMaxLines = titleMaxLines,
            summaryMaxLines = summaryMaxLines,
            titleColor = titleColor,
            summaryColor = summaryColor,
            onClick = onClick,
            leading = leading,
            trailing = trailing,
        )
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Miuix) {
        // The text overload of BasicComponent cannot limit line counts, so the
        // content-slot overload hosts miuix Text with the shared text roles.
        val resolvedTitleColor = if (titleColor == Color.Unspecified) {
            MiuixTheme.colorScheme.onSurface
        } else {
            titleColor
        }
        val resolvedSummaryColor = if (summaryColor == Color.Unspecified) {
            MiuixTheme.colorScheme.onSurfaceVariantSummary
        } else {
            summaryColor
        }
        top.yukonga.miuix.kmp.basic.BasicComponent(
            modifier = modifier,
            insideMargin = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 16.dp, vertical = androidx.compose.ui.unit.Dp(16f)),
            startAction = leading,
            endActions = if (trailing != null) {
                { trailing() }
            } else {
                null
            },
            onClick = onClick,
        ) {
            top.yukonga.miuix.kmp.basic.Text(
                text = title,
                style = AppComponentDefaults.titleStyle(),
                color = resolvedTitleColor,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (summary != null) {
                top.yukonga.miuix.kmp.basic.Text(
                    text = summary,
                    style = AppComponentDefaults.bodyStyle(),
                    color = resolvedSummaryColor,
                    maxLines = summaryMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        MaterialPreference(title, modifier, summary, titleMaxLines, summaryMaxLines, titleColor, summaryColor,
            onClick, leading, trailing)
    }
}

// Match the native MochiListRow symbol slot, including Android's non-linear font scaling.
@Composable
internal fun mochiSymbolWidth() = with(LocalDensity.current) { MochiListDefaults.SymbolWidth.value.sp.toDp() }

@Composable
internal fun mochiTitleInset(icon: ImageVector?) = if (icon == null) MochiListDefaults.RowPadding else
    MochiListDefaults.RowPadding + mochiSymbolWidth() + MochiListDefaults.SymbolGap

@Composable
internal fun preferenceLeading(icon: ImageVector?, enabled: Boolean = true): (@Composable () -> Unit)? =
    when {
        icon == null -> null
        AppUiTheme.policy.controls == AppControlFamily.Mochi ->
            ({ FuyaoIcon(icon, null, tint = AppUiTheme.palette.accent) })
        AppUiTheme.policy.controls == AppControlFamily.Miuix ->
            ({ MiuixPreferenceIcon(icon, enabled) })
        else -> materialLeading(icon)
    }
