package ing.fuyaoskyrocket.ui.component

import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp

// Match the native MochiListRow symbol slot, including Android's non-linear font scaling.
@Composable
internal fun mochiSymbolWidth() = with(LocalDensity.current) { MochiListDefaults.SymbolWidth.value.sp.toDp() }

@Composable
internal fun mochiTitleInset(icon: ImageVector?) = if (icon == null) MochiListDefaults.RowPadding else
    MochiListDefaults.RowPadding + mochiSymbolWidth() + MochiListDefaults.SymbolGap
