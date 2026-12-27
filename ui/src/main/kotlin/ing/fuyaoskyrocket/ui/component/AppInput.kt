package ing.fuyaoskyrocket.ui.component

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import ing.fuyaoskyrocket.ui.AppUiTheme

/** Keep measuring the native action while the query is empty, without placing it. */
internal fun Modifier.searchClearSlot(hasQuery: Boolean): Modifier =
    if (hasQuery) this else layout { measurable, constraints ->
        val action = measurable.measure(constraints)
        layout(action.width, action.height) {}
    }.clearAndSetSemantics { hideFromAccessibility() }

/**
 * Theme-aware compact search field. The Miuix style renders the native miuix
 * search bar, Material You keeps the Material 3 always-collapsed search bar,
 * and Holo renders the SearchView-style underline field from the imported
 * search textfield 9-patches. All stay permanently collapsed: filtering is
 * live, so the expanded suggestion surface is never used.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuyaoSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) = FuyaoSearchField(query, onQueryChange, placeholder, false, modifier)

/** Set resultsEmpty only for the currently displayed query, after filtering completes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuyaoSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    resultsEmpty: Boolean,
    modifier: Modifier = Modifier,
) {
    skin.renderSearchField(query, onQueryChange, placeholder, resultsEmpty, modifier)
}


/**
 * Theme-aware pull-to-refresh container: the miuix implementation for the
 * Miuix style, the Material 3 box for Material You. Holo shows NO pull-to-
 * refresh affordance (round-9 C16) — refresh lives in the Action Bar there,
 * so the container passes the content straight through.
 */
@Composable
fun FuyaoRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    skin.renderRefresh(isRefreshing, onRefresh, modifier, content)
}

@Composable
internal fun supportsPullToRefresh(): Boolean = !AppUiTheme.policy.continuousLists
