package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.lollipop.*
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.holo.*
import ing.fuyaoskyrocket.ui.legacy.*

/** Layout remains shared; each provider explicitly owns row selectors and dividers. */
@Composable
internal fun Modifier.appContinuousRow(state: LegacyControlState, interaction: androidx.compose.foundation.interaction.InteractionSource, activated: Boolean = false): Modifier =
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Lollipop -> {
            val base = if (activated && state.activated) this.then(Modifier.background(AppUiTheme.palette.selected)) else this
            base.indication(interaction, LollipopRipple(LocalLollipopColors.current.ripple)).lollipopListDivider()
        }
        AppControlFamily.Holo -> {
            val base = if (activated) holoBackground(rememberHoloDrawable(HoloAsset.ActivatedBackground), state) else this
            base.holoBackground(rememberHoloDrawable(HoloAsset.ItemBackground), state).holoListDivider()
        }
        AppControlFamily.Eclair -> legacyBackground(rememberClassicDrawable(R.drawable.eclair_list_selector_background), state).eclairListDivider()
        AppControlFamily.Material2, AppControlFamily.Material3, AppControlFamily.Miuix, AppControlFamily.Mochi -> error("Continuous row requested by a modern provider")
    }

@Composable
internal fun Modifier.appListDivider(): Modifier = when (AppUiTheme.policy.controls) {
    AppControlFamily.Lollipop -> lollipopListDivider()
    AppControlFamily.Holo -> holoListDivider()
    AppControlFamily.Eclair -> eclairListDivider()
    AppControlFamily.Material2, AppControlFamily.Material3, AppControlFamily.Miuix, AppControlFamily.Mochi -> this
}

@Composable
fun FuyaoSectionHeading(title: String, modifier: Modifier = Modifier) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Lollipop -> LollipopCategory(title, modifier)
        AppControlFamily.Holo -> HoloPreferenceCategory(title, modifier)
        AppControlFamily.Eclair -> EclairCategory(title, modifier)
        AppControlFamily.Mochi -> ui.feice.mochi.list.MochiListSectionHeader(
            title, modifier.semantics { heading() })
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.SmallTitle(
            title, modifier.semantics { heading() },
            insideMargin = androidx.compose.foundation.layout.PaddingValues(
                horizontal = AppUiTheme.spacing.contentInset, vertical = 8.dp),
        )
        AppControlFamily.Material3 -> androidx.compose.material3.Text(title,
            modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp).semantics { heading() },
            style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
            color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
        AppControlFamily.Material2 -> FuyaoText(title,
            modifier.padding(horizontal = AppUiTheme.spacing.contentInset, vertical = AppSpacing.sm).semantics { heading() },
            style = AppUiTheme.textStyles.label, color = AppUiTheme.palette.muted)
    }
}

/** Actions live inside the complete category background on vintage themes. */
@Composable
fun FuyaoSectionHeading(title: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Eclair -> EclairCategory(title, modifier, trailing)
        AppControlFamily.Holo -> HoloPreferenceCategory(title, modifier, trailing)
        else -> Row(modifier.fillMaxWidth().padding(end = AppUiTheme.spacing.contentInset),
            verticalAlignment = Alignment.CenterVertically) {
            FuyaoSectionHeading(title, Modifier.weight(1f))
            trailing()
        }
    }
}

@Composable
fun FuyaoDropdownButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Lollipop -> LollipopDropdownButton(text, onClick, modifier)
        AppControlFamily.Holo -> HoloDropdownButton(text, onClick, modifier)
        AppControlFamily.Eclair -> EclairDropdownButton(text, onClick, modifier)
        AppControlFamily.Material2, AppControlFamily.Material3, AppControlFamily.Miuix, AppControlFamily.Mochi -> FuyaoButton(text, onClick, modifier)
    }
}

@Composable
internal fun appListContentInset(): androidx.compose.ui.unit.Dp = when (AppUiTheme.policy.controls) {
    AppControlFamily.Holo -> LocalHoloListPadding.current
    AppControlFamily.Lollipop, AppControlFamily.Eclair -> AppUiTheme.metrics.listPreferredItemPaddingHorizontal
    AppControlFamily.Material2, AppControlFamily.Material3, AppControlFamily.Miuix, AppControlFamily.Mochi -> AppLayout.contentFrameMargin
}

@Composable
internal fun appRowPrimary(state: LegacyControlState): androidx.compose.ui.graphics.Color =
    if (AppUiTheme.policy.controls == AppControlFamily.Eclair) eclairColor(
        if (LocalEclairColors.current.dark) R.color.eclair_primary_text_dark else R.color.eclair_primary_text_light, state,
    ) else AppUiTheme.palette.foreground

@Composable
internal fun appRowSecondary(state: LegacyControlState): androidx.compose.ui.graphics.Color =
    if (AppUiTheme.policy.controls == AppControlFamily.Eclair) eclairColor(
        if (LocalEclairColors.current.dark) R.color.eclair_secondary_text_dark else R.color.eclair_secondary_text_light, state,
    ) else AppUiTheme.palette.muted
