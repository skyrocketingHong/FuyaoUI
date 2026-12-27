package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import ing.fuyaoskyrocket.ui.R
import top.yukonga.miuix.kmp.basic.SearchBarDefaults as MiuixSearchBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.*
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixSearchClearAction(query: String, onQueryChange: (String) -> Unit) {
    val hasQuery = query.isNotEmpty()
    Box(
        Modifier.searchClearSlot(hasQuery).padding(
            start = MiuixSearchBarDefaults.TrailingIconStartPadding,
            end = MiuixSearchBarDefaults.TrailingIconEndPadding,
        ),
    ) {
        top.yukonga.miuix.kmp.basic.Icon(
            imageVector = MiuixIcons.Symbol.SearchBoxClear.toImageVector(),
            contentDescription = stringResource(R.string.fuyao_clear_search),
            tint = MiuixTheme.colorScheme.onSurfaceContainerHighest,
            modifier = Modifier.clip(CircleShape).clickable(enabled = hasQuery, role = Role.Button) { onQueryChange("") },
        )
    }
}
