package ing.fuyaoskyrocket.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.app.NavigationTitleSource
import ing.fuyaoskyrocket.ui.app.LocalPageInteractive
import ing.fuyaoskyrocket.ui.app.InlineAbout
import ing.fuyaoskyrocket.ui.app.LocalTabAnimation
import ing.fuyaoskyrocket.ui.app.TabAnimation
import ing.fuyaoskyrocket.ui.app.pageFrame
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun FuyaoIconToggle(checked: Boolean, onChange: (Boolean) -> Unit, label: String, enabled: Boolean = true) {
    FuyaoIconButton({ onChange(!checked) }, Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .semantics { selected = checked }, enabled) {
        AppSymbolIcon(if (checked) AppSymbol.PinActive else AppSymbol.Pin, label)
    }
}

@Composable
fun FuyaoFloatingAction(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val clearance = maxOf(LocalDockHeight.current, WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding())
    Box(modifier.padding(bottom = clearance).padding(16.dp)) {
        skin.RenderFloatingAction(label, onClick)
    }
}

@Composable
fun FuyaoBadge(count: Int) {
    if (count <= 0) return
    skin.RenderBadge(count)
}

@Composable
fun FuyaoSearchClear(query: String, onChange: (String) -> Unit) {
    if (query.isNotEmpty()) FuyaoToolbarAction(AppSymbol.Close, stringResource(R.string.fuyao_clear_search), { onChange("") })
}

@Composable
fun FuyaoRowAffordance(visible: Boolean) {
    if (visible) AppSymbolIcon(AppSymbol.Forward, null)
}

@Composable
fun FuyaoListRow(
    title: String,
    value: String?,
    onClick: () -> Unit,
    enabled: Boolean = true,
    groupIndex: Int = 0,
    groupSize: Int = 1,
) = FuyaoListRow(title, value, onClick, enabled, groupIndex, groupSize, null)

@Composable
fun FuyaoListRow(
    title: String, value: String?, onClick: () -> Unit, enabled: Boolean = true,
    groupIndex: Int = 0, groupSize: Int = 1, materialIcon: ImageVector?,
) {
    NavigationTitleSource(onClick) { open ->
        skin.RenderListRow(title, value, open, enabled, groupIndex, groupSize, materialIcon)
    }
}

internal data class ReorderSlot(val top: Float, val height: Float) {
    val middle get() = top + height / 2
    val bottom get() = top + height
}

/** Compare the leading edge with each neighbour's centre, including the gaps between rows. */
internal fun reorderDestination(slots: List<ReorderSlot>, from: Int, distance: Float): Int {
    val source = slots[from]
    var target = from
    if (distance > 0f) {
        while (target < slots.lastIndex && source.bottom + distance >= slots[target + 1].middle) target++
    } else if (distance < 0f) {
        while (target > 0 && source.top + distance <= slots[target - 1].middle) target--
    }
    return target
}

internal fun reorderTravel(slots: List<ReorderSlot>, from: Int, to: Int): Float =
    if (to > from) slots[to].bottom - slots[from].bottom else slots[to].top - slots[from].top

/** The speed ramps up inside the visible edge band, independently of the display refresh rate. */
internal fun reorderScroll(pointer: Float, top: Float, bottom: Float, band: Float, maxDelta: Float): Float {
    val edge = minOf(band, (bottom - top) / 2)
    if (edge <= 0f) return 0f
    return when {
        pointer < top + edge -> -maxDelta * ((top + edge - pointer) / edge).coerceAtMost(1f)
        pointer > bottom - edge -> maxDelta * ((pointer - bottom + edge) / edge).coerceAtMost(1f)
        else -> 0f
    }
}

private class ReorderGoal(val shift: Float, val start: Float? = null, val velocity: Float? = null)

private class ReorderItem {
    var coordinates: LayoutCoordinates? = null
    val offset = Animatable(0f)
    var drag by mutableStateOf<Float?>(null)
    var goal by mutableStateOf(ReorderGoal(0f))
}

private class ReorderGroup(val scroll: ScrollState? = null) {
    val rows = mutableListOf<ReorderItem>()
    var active: ReorderItem? = null
    var viewport: LayoutCoordinates? = null
    var padding: PaddingValues = PaddingValues()
}

private val LocalReorder = compositionLocalOf<ReorderGroup?> { null }

/** Place keyed rows together in one column, sharing measured positions only within this group. */
@Composable
fun FuyaoReorderGroup(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalReorder provides remember { ReorderGroup() }, content = content)
}

/** Apply the returned modifier to the scrolling viewport. The padding only defines its usable edges. */
@Composable
fun FuyaoReorderGroup(
    scrollState: ScrollState, contentPadding: PaddingValues, content: @Composable (Modifier) -> Unit
) {
    val group = remember(scrollState) { ReorderGroup(scrollState) }
    SideEffect { group.padding = contentPadding }
    CompositionLocalProvider(LocalReorder provides group) {
        content(Modifier.onGloballyPositioned { group.viewport = it })
    }
}

/** The caller commits one relative move when the handle is released, never while crossing rows. */
@Composable
fun FuyaoReorderRow(title: String, handle: String, up: String, down: String,
                    canMoveUp: Boolean, canMoveDown: Boolean, move: (Int) -> Unit) =
    FuyaoReorderRow(title, handle, up, down, canMoveUp, canMoveDown, Modifier, move = move)

/** A leading grip owns immediate dragging. The default trailing sort icon retains long-press activation. */
@Composable
fun FuyaoReorderRow(
    title: String, handle: String, up: String, down: String, canMoveUp: Boolean, canMoveDown: Boolean,
    modifier: Modifier, summary: String? = null, leadingHandle: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null, move: (Int) -> Unit,
) {
    val latest by rememberUpdatedState(move)
    val row = remember { ReorderItem() }
    val group = LocalReorder.current ?: remember { ReorderGroup() }
    val scope = rememberCoroutineScope()
    val motion = LocalAppMotionEnabled.current
    val duration = rowMotionMillis()
    val immediate = leadingHandle != null
    DisposableEffect(group, row) {
        group.rows.add(row)
        onDispose { group.rows.remove(row) }
    }
    val actions = buildList {
        if (canMoveUp) add(CustomAccessibilityAction(up) { latest(-1); true })
        if (canMoveDown) add(CustomAccessibilityAction(down) { latest(1); true })
    }
    val goal = row.goal
    LaunchedEffect(goal, motion) {
        if (!motion) {
            row.offset.snapTo(goal.shift)
        } else {
            goal.start?.let { row.offset.snapTo(it) }
            if (goal.velocity != null) {
                row.offset.animateTo(0f, spring(
                    dampingRatio = AppMotion.ReturnDampingRatio,
                    stiffness = AppMotion.ReturnStiffness,
                    visibilityThreshold = AppMotion.PixelThreshold,
                ), initialVelocity = goal.velocity)
            } else row.offset.animateTo(goal.shift, tween(duration, easing = EaseInOut))
        }
    }
    val raised by remember { derivedStateOf { row.drag != null || row.offset.isRunning } }
    val frame = Modifier.onPlaced { row.coordinates = it }.zIndex(if (raised) 1f else 0f).graphicsLayer {
        translationY = row.drag ?: if (motion) row.offset.value else row.goal.shift
    }
    val grip: @Composable () -> Unit = {
        Box(Modifier.size(48.dp).focusable().semantics(mergeDescendants = true) {
            contentDescription = handle
            customActions = actions
            if (actions.isEmpty()) disabled()
        }.pointerInput(group, canMoveUp, canMoveDown, immediate, motion) {
            if (!canMoveUp && !canMoveDown) return@pointerInput
            val tracker = VelocityTracker()
            var gesture: ReorderDrag? = null
            var autoScroll: Job? = null
            fun begin(handleY: Float) {
                if (group.active != null) return
                val drag = ReorderDrag.start(group, row, canMoveUp, canMoveDown) ?: return
                group.active = row
                gesture = drag
                tracker.resetTracking()
                drag.pointer += handleY - size.height / 2f
                val origin = drag.pointer
                val scroll = group.scroll ?: return
                val band = AppMotion.ReorderEdgeZone.toPx()
                val speed = AppMotion.ReorderMaxSpeed.toPx()
                val slop = viewConfiguration.touchSlop
                autoScroll = scope.launch {
                    var moving = false
                    var last = withFrameNanos { it }
                    while (gesture === drag) {
                        val now = withFrameNanos { it }
                        val seconds = ((now - last) / 1e9f).coerceIn(0f, .05f)
                        last = now
                        if (!moving && kotlin.math.abs(drag.pointer - origin) < slop) continue
                        moving = true
                        val viewport = group.viewport?.takeIf { it.isAttached } ?: continue
                        val bounds = viewport.boundsInWindow()
                        val top = bounds.top + group.padding.calculateTopPadding().toPx()
                        val bottom = bounds.bottom - group.padding.calculateBottomPadding().toPx()
                        val step = reorderScroll(drag.pointer, top, bottom, band, speed * seconds)
                        val available = drag.clampStep(step)
                        if (available != 0f) drag.move(scroll.dispatchRawDelta(available))
                    }
                }
            }
            fun update(dy: Float, time: Long) {
                val drag = gesture ?: return
                drag.pointer += dy
                tracker.addPosition(time, androidx.compose.ui.geometry.Offset(0f, drag.pointer))
                drag.move(dy)
            }
            fun settle(commit: Boolean) {
                val drag = gesture ?: return
                gesture = null
                autoScroll?.cancel()
                group.active = null
                val velocity = if (commit && motion) tracker.calculateVelocity().y else 0f
                val delta = drag.finish(commit, velocity)
                if (delta != 0) latest(delta)
            }
            try {
                if (immediate) {
                    awaitEachGesture {
                        val downEvent = awaitFirstDown(requireUnconsumed = false)
                        downEvent.consume()
                        begin(downEvent.position.y)
                        val completed = verticalDrag(downEvent.id) { change ->
                            update(change.position.y - change.previousPosition.y, change.uptimeMillis)
                            change.consume()
                        }
                        settle(completed)
                    }
                } else detectDragGesturesAfterLongPress(
                    onDragStart = { begin(it.y) },
                    onDragEnd = { settle(true) },
                    onDragCancel = { settle(false) },
                    onDrag = { change, delta -> change.consume(); update(delta.y, change.uptimeMillis) },
                )
            } finally { settle(false) }
        }, contentAlignment = Alignment.Center) {
            if (leadingHandle != null) leadingHandle() else AppSymbolIcon(AppSymbol.Sort, null)
        }
    }
    val end: (@Composable () -> Unit)? = when {
        immediate -> trailing
        trailing == null -> grip
        else -> ({ Row(verticalAlignment = Alignment.CenterVertically) { grip(); trailing() } })
    }
    FuyaoPreference(title, modifier = frame.then(modifier), summary = summary,
        leading = if (immediate) grip else null, trailing = end)
}

/** Freeze layout geometry only for the duration of a drag. Scrolling contributes the actual consumed pixels. */
private class ReorderDrag(
    private val group: ReorderGroup,
    private val rows: List<ReorderItem>,
    private val slots: List<ReorderSlot>,
    private val from: Int, private val first: Int, private val last: Int
) {
    private val active = rows[from]
    // A standalone row has no neighbour geometry. Preserve its one-step callback in either direction.
    private val standalone = rows.size == 1
    private fun travel(to: Int) =
        if (standalone) (to - from) * slots[from].height else reorderTravel(slots, from, to)
    private val min = travel(first)
    private val max = travel(last)
    private var target = from
    var pointer = slots[from].middle
    private var distance = active.offset.value.coerceIn(min, max)

    init { active.drag = distance }

    fun clampStep(delta: Float) = (distance + delta).coerceIn(min, max) - distance

    fun move(delta: Float) {
        distance += clampStep(delta)
        active.drag = distance
        val next = when {
            !standalone -> reorderDestination(slots, from, distance)
            distance > slots[from].height / 2 -> from + 1
            distance < -slots[from].height / 2 -> from - 1
            else -> from
        }.coerceIn(first, last)
        if (next == target) return
        target = next
        rows.forEachIndexed { i, item ->
            val shift = when {
                i > from && i <= target -> slots[from].top - slots[from + 1].top
                i < from && i >= target -> slots[from].bottom - slots[from - 1].bottom
                else -> 0f
            }
            if (item.goal.shift != shift) item.goal = ReorderGoal(shift)
        }
    }

    fun finish(commit: Boolean, velocity: Float): Int {
        val valid = commit && group.rows.size == rows.size && group.rows.toSet() == rows.toSet()
        val to = if (valid) target else from
        for (item in rows) {
            val shift = item.goal.shift
            if (shift != 0f) item.goal = ReorderGoal(0f, item.offset.value - if (valid) shift else 0f)
        }
        active.goal = ReorderGoal(0f, distance - travel(to), velocity)
        active.drag = null
        return to - from
    }

    companion object {
        fun start(group: ReorderGroup, active: ReorderItem, up: Boolean, down: Boolean): ReorderDrag? {
            val measured = group.rows.map { item ->
                val coords = item.coordinates?.takeIf { it.isAttached && it.size.height > 0 } ?: return null
                item to ReorderSlot(coords.positionInWindow().y, coords.size.height.toFloat())
            }.sortedBy { it.second.top }
            val rows = measured.map { it.first }
            val from = rows.indexOf(active)
            if (from < 0) return null
            val multi = group.scroll != null && rows.size > 1
            val first = if (multi) 0 else if (rows.size == 1) -1 else maxOf(0, from - 1)
            val last = if (multi) rows.lastIndex else if (rows.size == 1) 1 else minOf(rows.lastIndex, from + 1)
            return ReorderDrag(group, rows, measured.map { it.second }, from,
                if (up) first else from, if (down) last else from)
        }
    }
}

@Composable
fun FuyaoPager(state: PagerState, onSettled: (Int) -> Unit, content: @Composable (Int) -> Unit) {
    ing.fuyaoskyrocket.ui.app.FollowTabDrag(state)
    val callback by rememberUpdatedState(onSettled)
    LaunchedEffect(state) {
        var last = state.settledPage
        snapshotFlow { state.settledPage }.distinctUntilChanged().collect {
            if (it != last) {
                last = it
                callback(it)
            }
        }
    }
    val fade = AppUiTheme.capabilities.motion && LocalAppMotionEnabled.current && LocalTabAnimation.current == TabAnimation.Fade
    HorizontalPager(state) { index ->
        Box(Modifier.pageFrame(state, index, fade, record = false), propagateMinConstraints = true) { content(index) }
    }
}

@Composable
fun FuyaoBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled && LocalPageInteractive.current, onBack)

@Composable
fun FuyaoConfirmDialog(visible: Boolean, title: String, message: String, accept: String, cancel: String,
                       onAccept: () -> Unit, onDismiss: () -> Unit) {
    var committed by remember(visible) { mutableStateOf(false) }
    FuyaoDialog(visible, title, message, accept, {
        if (!committed) {
            committed = true
            onAccept()
        }
    }, cancel, onDismiss)
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun FuyaoTooltip(label: String, content: @Composable () -> Unit) {
    skin.RenderTooltip(label, content)
}

@Composable
fun FuyaoLoading(message: String) {
    Row(Modifier.padding(16.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically) {
        FuyaoCircularProgress(Modifier.size(24.dp))
        FuyaoText(message, Modifier.padding(start = 12.dp))
    }
}

@Composable
fun FuyaoEmptyState(message: String, action: String, onClick: () -> Unit) {
    skin.RenderEmptyState(message, action, onClick)
}

@Composable
fun FuyaoErrorState(reason: String, retry: String, onRetry: () -> Unit) {
    Column(Modifier.padding(16.dp)) {
        FuyaoText(reason, Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
        FuyaoOutlinedButton(retry, onRetry)
    }
}

@Composable
fun FuyaoHaptics(): () -> Unit {
    val feedback = LocalHapticFeedback.current
    return { feedback.performHapticFeedback(HapticFeedbackType.LongPress) }
}

@Composable
fun FuyaoAboutPage(name: String, version: String, license: String, onLicense: () -> Unit) {
    InlineAbout(name, version, license, onLicense)
}

@Composable
fun FuyaoLicensePage(name: String, source: String, text: String) {
    FuyaoSettingsGroup(name) {
        FuyaoInfoRow(source, text)
    }
}
