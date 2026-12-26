package ing.fuyaoskyrocket.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import ing.fuyaoskyrocket.ui.lollipop.*
import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.AppControlFamily
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.holo.HoloSearchTextField
import top.yukonga.miuix.kmp.basic.SearchBarDefaults as MiuixSearchBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.*
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
    val input = remember { MutableInteractionSource() }
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Material2 -> ing.fuyaoskyrocket.ui.material2.RoundedSearchField(query, onQueryChange, placeholder, modifier)
        AppControlFamily.Mochi -> {
            val focus = LocalFocusManager.current
            var active by remember { mutableStateOf(false) }
            SearchFeedback(query, resultsEmpty, active)
            ui.feice.mochi.basic.MochiSearchBar(query, onQueryChange,
                modifier.onFocusChanged { active = it.hasFocus }, placeholder = placeholder,
                onSearch = { focus.clearFocus() })
        }
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.SearchBar(
            insideMargin = androidx.compose.ui.unit.DpSize.Zero,
            inputField = {
                top.yukonga.miuix.kmp.basic.InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = {},
                    expanded = false,
                    onExpandedChange = {},
                    label = placeholder,
                    interactionSource = input,
                    leadingIcon = {
                        top.yukonga.miuix.kmp.basic.Icon(
                            imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                            contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
                            modifier = Modifier.padding(start = MiuixSearchBarDefaults.LeadingIconStartPadding,
                                end = MiuixSearchBarDefaults.LeadingIconEndPadding)
                                .size(20.dp).searchResultFeedback(query, resultsEmpty, input),
                        )
                    },
                    trailingIcon = { MiuixSearchClearAction(query, onQueryChange) },
                )
            },
            expanded = false,
            onExpandedChange = {},
            modifier = modifier,
        ) {}

        AppControlFamily.Lollipop -> LollipopSearchField(query, onQueryChange, placeholder, modifier)

        AppControlFamily.Eclair -> EclairSearchField(query, onQueryChange, placeholder, modifier)

        AppControlFamily.Holo -> HoloSearchTextField(
            value = query,
            onValueChange = onQueryChange,
            hint = placeholder,
            modifier = modifier,
        )

        AppControlFamily.Material3 -> SearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = { onQueryChange(it) },
                    expanded = false,
                    onExpandedChange = {},
                    enabled = true,
                    placeholder = { Text(placeholder) },
                    interactionSource = input,
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null,
                            modifier = Modifier.searchResultFeedback(query, resultsEmpty, input))
                    },
                    trailingIcon = {
                        MaterialSearchClearAction(query, onQueryChange)
                    },
                )
            },
            expanded = false,
            onExpandedChange = {},
            // Scaffold and TopAppBar own the system inset; applying it again here
            // recreates the empty strip that used to appear above the search field.
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = modifier,
        ) {}
    }
}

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
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Material2 -> ing.fuyaoskyrocket.ui.material2.RoundedPullToRefresh(isRefreshing, onRefresh, modifier, content)
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
            content = content,
        )

        AppControlFamily.Lollipop, AppControlFamily.Eclair, AppControlFamily.Holo -> androidx.compose.foundation.layout.Column(modifier) {
            FuyaoTextButton(stringResource(R.string.fuyao_refresh), onRefresh, enabled = !isRefreshing)
            if (isRefreshing) FuyaoLinearProgress()
            content()
        }

        AppControlFamily.Mochi -> {
            // The caller owns the actual list and refresh lifetime. Use the shared
            // nested-scroll gesture instead of installing a second overscroll layer.
            val pull = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing, onRefresh, modifier, state = pull,
                indicator = {
                    if (isRefreshing || pull.distanceFraction > 0f) {
                        ui.feice.mochi.basic.MochiActivityIndicator(
                            Modifier.align(androidx.compose.ui.Alignment.TopCenter).padding(12.dp),
                            reveal = if (isRefreshing) null else ({ pull.distanceFraction.coerceIn(0f, 1f) }))
                    }
                }) { content() }
        }
        AppControlFamily.Material3 -> androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
        ) {
            content()
        }
    }
}

@Composable
internal fun supportsPullToRefresh(): Boolean = when (AppUiTheme.policy.controls) {
    AppControlFamily.Material2, AppControlFamily.Material3, AppControlFamily.Miuix, AppControlFamily.Mochi -> true
    AppControlFamily.Eclair, AppControlFamily.Holo, AppControlFamily.Lollipop -> false
}
