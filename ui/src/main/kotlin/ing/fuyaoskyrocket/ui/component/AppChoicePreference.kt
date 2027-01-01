package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import ing.fuyaoskyrocket.ui.AppSpacing
import ing.fuyaoskyrocket.ui.AppUiTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class AppPreferenceOption<T : Any>(
    val value: T,
    val title: String,
    val summary: String? = null,
    val section: String? = null,
)

/** Indexed settings from existing apps keep their labels and the final selection callback. */
@Composable
fun FuyaoChoicePreference(
    title: String, items: List<String>, selectedIndex: Int, onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier, summary: String? = null, enabled: Boolean = true,
) {
    if (!enabled || items.isEmpty()) {
        FuyaoPreference(title, modifier, listOfNotNull(items.getOrNull(selectedIndex), summary).joinToString("\n"))
        return
    }
    val options = items.mapIndexed { index, label -> AppPreferenceOption(index, label, summary) }
    FuyaoChoicePreference(title, selectedIndex.coerceIn(items.indices), options, { index, _ ->
        if (index in items.indices) onSelectedIndexChange(index)
    }, modifier)
}

/** A setting with a current value and a theme-native single-choice window. */
@Composable
fun <T : Any> FuyaoChoicePreference(
    title: String,
    selected: T,
    options: List<AppPreferenceOption<T>>,
    onSelected: (T, FocusRequester) -> Unit,
    modifier: Modifier = Modifier,
) = FuyaoChoicePreference(title, selected, options, onSelected, null, modifier)

@Composable
fun <T : Any> FuyaoChoicePreference(
    title: String, selected: T, options: List<AppPreferenceOption<T>>,
    onSelected: (T, FocusRequester) -> Unit, materialIcon: ImageVector?,
    modifier: Modifier = Modifier,
) = ChoicePreference(title, selected, options, onSelected, modifier, materialIcon)

/** Options that carry a marker need the same leading slot on the selected row and in the sheet. */
@Composable
fun <T : Any> FuyaoChoicePreference(
    title: String, selected: T, options: List<AppPreferenceOption<T>>,
    onSelected: (T, FocusRequester) -> Unit, optionLeading: @Composable (T) -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true,
) = ChoicePreference(title, selected, options, onSelected, modifier,
    optionLeading = optionLeading, enabled = enabled)

@Composable
internal fun <T : Any> ChoicePreference(
    title: String, selected: T, options: List<AppPreferenceOption<T>>,
    onSelected: (T, FocusRequester) -> Unit, modifier: Modifier = Modifier,
    materialIcon: ImageVector? = null, optionLeading: (@Composable (T) -> Unit)? = null,
    enabled: Boolean = true, preview: (@Composable (T) -> Unit)? = null,
) {
    require(options.isNotEmpty() && options.map { it.value }.distinct().size == options.size)
    require(options.any { it.value == selected })
    if (optionLeading == null && preview == null && options.size <= skin.inlineChoiceLimit &&
        options.all { it.summary == null && it.section == null }) {
        skin.RenderInlineChoice(title, options.map { it.title }, options.indexOfFirst { it.value == selected },
            modifier, materialIcon) { index, trigger ->
            options.getOrNull(index)?.takeIf { it.value != selected }?.let { onSelected(it.value, trigger) }
        }
        return
    }
    val keyboardFocus = remember { ChoiceSheetKeyboardFocus() }
    val inputMode = LocalInputModeManager.current
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<AppPreferenceOption<T>?>(null) }
    val continuousRows = AppUiTheme.policy.continuousLists
    val current = options.first { it.value == selected }
    FuyaoPreference(
        title = title,
        summary = listOfNotNull(current.title, current.summary).joinToString("\n"),
        summaryMaxLines = Int.MAX_VALUE,
        modifier = if (enabled) modifier.focusRequester(keyboardFocus.trigger) else modifier.semantics { disabled() },
        onClick = if (!enabled) null else ({
            pending = null
            keyboardFocus.open(inputMode.inputMode)
            visible = true
        }),
        leading = when {
            optionLeading != null -> ({ optionLeading(selected) })
            preview != null -> ({ LiveThumbnail { preview(selected) } })
            else -> preferenceLeading(materialIcon)
        },
        trailing = if (continuousRows || skin.segmented) null else {
            {
                FuyaoIcon(
                    imageVector = AppSymbolVector(AppSymbol.Forward),
                    contentDescription = null,
                    tint = AppUiTheme.palette.muted,
                )
            }
        },
    )
    LaunchedEffect(enabled) {
        if (!enabled) {
            pending = null
            visible = false
        }
    }
    FuyaoScrollableSheet(
        titleInset = choiceSheetTextInset(),
        visible = visible,
        title = title,
        onDismiss = { visible = false },
        onDismissFinished = {
            // ASVS 2.3.1: close the outgoing window before committing the choice.
            val choice = pending?.takeIf { enabled && it.value != selected && options.any { row -> row.value == it.value } }
            pending = null
            keyboardFocus.close(scope, restore = true)
            choice?.let { onSelected(it.value, keyboardFocus.trigger) }
        },
    ) { padding ->
        // Start near the current choice, counting section headings as lazy items.
        // The end of even a short sheet must settle above the gesture handle.
        val selectedIndex = options.indexOfFirst { it.value == selected }
        val headings = (0..selectedIndex).count { i ->
            options[i].section != null && (i == 0 || options[i - 1].section != options[i].section)
        }
        val state = rememberLazyListState()
        LaunchedEffect(state, visible) {
            if (visible && !keyboardFocus.openedWithKeyboard) {
                val layout = snapshotFlow { state.layoutInfo.takeIf { it.visibleItemsInfo.isNotEmpty() } }
                    .filterNotNull().first()
                val item = layout.visibleItemsInfo.firstOrNull { it.key == selected }
                if (item == null || item.offset + item.size > layout.viewportEndOffset - layout.afterContentPadding) {
                    state.scrollToItem((selectedIndex + headings - 2).coerceAtLeast(0))
                }
            }
        }
        val top = padding.calculateTopPadding()
        val bottom = padding.calculateBottomPadding()
        val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
        val firstChoice = initialChoiceFocusKey(state, visible && keyboardFocus.openedWithKeyboard)
        LazyColumn(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .FuyaoScrollEdge(top, state)
                .heightIn(max = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() * .7f }),
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(direction), end = padding.calculateEndPadding(direction),
                top = top + AppSpacing.sm, bottom = bottom + AppSpacing.sm,
            ),
            overscrollEffect = pageOverscrollEffect(),
        ) {
            options.forEachIndexed { index, option ->
                if (option.section != null && (index == 0 || options[index - 1].section != option.section)) {
                    item(key = "section-${option.section}", contentType = "section") {
                        if (continuousRows) {
                            FuyaoSectionHeading(option.section)
                        } else {
                            FuyaoText(
                                text = option.section,
                                style = AppUiTheme.textStyles.label,
                                color = AppUiTheme.palette.muted,
                                modifier = Modifier
                                    .padding(horizontal = choiceSheetTextInset(), vertical = AppSpacing.sm)
                                    .semantics { heading() },
                            )
                        }
                    }
                }
                item(key = option.value, contentType = ChoiceSheetOptionContentType) {
                    val choose = {
                        if (visible) {
                            pending = option
                            visible = false
                        }
                    }
                    val focus = Modifier.focusChoiceOnOpen(firstChoice == option.value)
                    val leading: (@Composable () -> Unit)? = when {
                        optionLeading != null -> ({ optionLeading(option.value) })
                        preview != null -> ({ LiveThumbnail { preview(option.value) } })
                        else -> null
                    }
                    val row = if (skin.segmented) focus.padding(horizontal = ChoiceSheetOuterInset) else focus
                    skin.RadioRow(option.title, option.summary, option.value == selected, choose, row, leading)
                }
            }
        }
    }
}

internal const val ChoiceSheetOptionContentType = "choice"

internal class ChoiceSheetKeyboardFocus {
    val trigger = FocusRequester()
    var openedWithKeyboard by mutableStateOf(false)
        private set
    private var opening = 0

    fun open(inputMode: InputMode) {
        opening++
        openedWithKeyboard = inputMode == InputMode.Keyboard
    }

    fun close(scope: CoroutineScope, restore: Boolean) {
        val restoreTrigger = restore && openedWithKeyboard
        openedWithKeyboard = false
        if (restoreTrigger) {
            val closedOpening = opening
            scope.launch {
                // A native window may still be disposing in the finish callback.
                withFrameNanos { }
                if (opening == closedOpening) runCatching { trigger.requestFocus() }
            }
        }
    }
}

@Composable
internal fun initialChoiceFocusKey(state: LazyListState, enabled: Boolean): Any? {
    var key by remember(state, enabled) { mutableStateOf<Any?>(null) }
    LaunchedEffect(state, enabled) {
        if (enabled) {
            key = snapshotFlow {
                state.layoutInfo.visibleItemsInfo.firstOrNull {
                    it.contentType == ChoiceSheetOptionContentType
                }?.key
            }.filterNotNull().first()
        }
    }
    return key
}

@Composable
internal fun Modifier.focusChoiceOnOpen(enabled: Boolean): Modifier {
    if (!enabled) return this
    val requester = remember { FocusRequester() }
    LaunchedEffect(requester) {
        withFrameNanos { }
        runCatching { requester.requestFocus() }
    }
    return focusRequester(requester)
}
