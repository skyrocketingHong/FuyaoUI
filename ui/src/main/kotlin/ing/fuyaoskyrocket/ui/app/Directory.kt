package ing.fuyaoskyrocket.ui.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.FilterList
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.material.MaterialDirectoryRow
import ing.fuyaoskyrocket.ui.component.*
import kotlinx.coroutines.launch

internal class DirectoryState {
    var query by mutableStateOf("")
    var filter by mutableStateOf("")
    var selecting by mutableStateOf(false)
    var selected by mutableStateOf(setOf<String>())

    fun close() {
        selecting = false
        selected = emptySet()
    }

    companion object {
        val Saver = listSaver<DirectoryState, Any>(
            save = { listOf(it.query, it.filter, it.selecting) + it.selected },
            restore = { saved -> DirectoryState().apply {
                query = saved[0] as String
                filter = saved[1] as String
                selecting = saved[2] as Boolean
                selected = saved.drop(3).map { it as String }.toSet()
            } },
        )
    }
}

@Composable
internal fun SelectionBar(state: DirectoryState, body: PageBody.Directory) {
    val available = body.filtered(state.query, state.filter).filter { it.enabled }.map { it.id }.toSet()
    val selected = state.selected.intersect(available)
    val all = selected.isNotEmpty() && selected.size == available.size
    val select = stringResource(if (all) R.string.fuyao_clear_selection else R.string.fuyao_select_all)
    FuyaoSelectionBar(stringResource(R.string.fuyao_selected, selected.size), state::close) {
        val toggle = { state.selected = if (all) emptySet() else available }
        if (AppUiTheme.policy.controls == AppControlFamily.Eclair) FuyaoButton(select, toggle)
        else FuyaoToolbarAction(if (all) AppSymbol.Close else AppSymbol.SelectAll, select, toggle)
        if (selected.isNotEmpty()) body.batchAction?.let { ActionEntry(it(selected), toolbar = true) }
    }
}

@Composable
internal fun Directory(
    body: PageBody.Directory, state: DirectoryState, scroll: LazyListState, padding: PaddingValues,
    open: (String) -> Unit,
) {
    val entries = remember(body, state.query, state.filter) { body.filtered(state.query, state.filter) }
    val groups = remember(entries) { entries.groupBy { it.group } }
    val cards = AppUiTheme.style.effects && AppUiTheme.style != FuyaoStyle.MATERIAL3_EXPRESSIVE
    val scope = rememberCoroutineScope()
    val reset = { state.query = ""; state.filter = ""; scope.launch { scroll.scrollToItem(0) }; Unit }
    LaunchedEffect(entries) {
        state.selected = state.selected.intersect(entries.filter { it.enabled }.map { it.id }.toSet())
    }
    Centered {
        FuyaoLazyPage(state = scroll, padding = padding) {
            if (!state.selecting && (body.searchHint != null || body.filters.isNotEmpty())) {
                item("controls") { DirectoryControls(body, state, entries.isEmpty()) }
            }
            if (entries.isEmpty()) item("empty") {
                Box(animateListRow()) {
                    FuyaoEmptyState(stringResource(R.string.fuyao_no_matches), stringResource(R.string.fuyao_reset), reset)
                }
            }
            groups.forEach { (title, items) ->
                if (cards) {
                    // Bound the amount of work per lazy item even for an ungrouped directory.
                    items.chunked(16).forEachIndexed { block, rows ->
                        item("group:$title:$block") {
                            FuyaoSettingsGroup(if (block == 0) title else "", animateListRow()) {
                                rows.forEachIndexed { i, item ->
                                    key(item.id) { DirectoryRow(item, i, rows.size, state, open) }
                                }
                            }
                        }
                    }
                } else {
                    if (title.isNotBlank()) item("heading:$title") {
                        val inset = AppUiTheme.spacing.paneOuterInset
                        FuyaoSectionHeading(title, animateListRow(Modifier.padding(horizontal = inset)))
                    }
                    itemsIndexed(items, key = { _, item -> "row:" + item.id }) { i, item ->
                        Box(animateListRow()) { DirectoryRow(item, i, items.size, state, open) }
                    }
                }
            }
            item("end") { Spacer(Modifier.height(AppUiTheme.spacing.bodyVerticalPadding)) }
        }
    }
}

@Composable
private fun DirectoryRow(item: AppEntry, index: Int, count: Int, state: DirectoryState, open: (String) -> Unit) {
    val checked = item.id in state.selected
    val change: (Boolean) -> Unit = { add ->
        if (state.selecting && item.enabled) {
            state.selected = if (add) state.selected + item.id else state.selected - item.id
        }
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Material3) {
        MaterialDirectoryRow(item.title, item.summary, item.enabled, index, count, item.materialIcon,
            checked.takeIf { state.selecting }) {
            if (state.selecting) change(!checked) else open(item.id)
        }
    } else if (!state.selecting) {
        FuyaoListRow(item.title, item.summary, { open(item.id) }, item.enabled, index, count, item.materialIcon)
    } else {
        FuyaoPreference(item.title, Modifier.toggleable(checked, enabled = item.enabled, role = Role.Checkbox,
            onValueChange = change), summary = item.summary, leading = preferenceLeading(item.materialIcon, item.enabled), trailing = {
            Box(Modifier.clearAndSetSemantics {}) { FuyaoCheckbox(checked, null, enabled = item.enabled) }
        })
    }
}

@Composable
private fun DirectoryControls(body: PageBody.Directory, state: DirectoryState, empty: Boolean) {
    val spacing = AppUiTheme.spacing
    val vintage = AppUiTheme.policy.continuousLists
    val gutter = spacing.paneOuterInset.takeIf { it.value > 0 } ?: spacing.contentInset
    Column(Modifier.fillMaxWidth()) {
        body.searchHint?.let { hint ->
            Row(Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                FuyaoSearchField(state.query, { state.query = it }, hint, resultsEmpty = empty,
                    modifier = Modifier.weight(1f))
                if (vintage) FuyaoSearchClear(state.query) { state.query = it }
            }
        }
        if (body.filters.isEmpty()) return@Column
        val filters = listOf(AppPreferenceOption("", stringResource(R.string.fuyao_all))) +
            body.filters.map { AppPreferenceOption(it.id, it.label) }
        val selected = filters.firstOrNull { it.value == state.filter } ?: filters.first()
        when {
            AppUiTheme.components.filters == FilterPresentation.Dropdown -> {
                var expanded by remember { mutableStateOf(false) }
                Box(Modifier.padding(horizontal = gutter)) {
                    FuyaoDropdownButton(selected.title, { expanded = true })
                    FuyaoDropdownMenu(expanded, { expanded = false }, filters.map { option ->
                        AppDropdownItem(option.title, selected == option) { expanded = false; state.filter = option.value }
                    })
                }
            }
            AppUiTheme.policy.controls == AppControlFamily.Miuix ||
                AppUiTheme.policy.controls == AppControlFamily.Mochi -> FuyaoSettingsGroup("") {
                FuyaoChoicePreference(stringResource(R.string.fuyao_filter), selected.value, filters,
                    { id, _ -> state.filter = id }, materialIcon = Icons.TwoTone.FilterList)
            }
            else -> Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = gutter),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEach { option ->
                    FuyaoFilterChip(selected == option, { state.filter = option.value }, option.title)
                }
            }
        }
    }
}
