package ing.fuyaoskyrocket.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ing.fuyaoskyrocket.ui.R

@Composable
internal fun MaterialSearchClearAction(query: String, onQueryChange: (String) -> Unit) {
    val hasQuery = query.isNotEmpty()
    androidx.compose.material3.IconButton(
        onClick = { onQueryChange("") },
        modifier = Modifier.searchClearSlot(hasQuery),
        enabled = hasQuery,
    ) {
        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.fuyao_clear_search))
    }
}
