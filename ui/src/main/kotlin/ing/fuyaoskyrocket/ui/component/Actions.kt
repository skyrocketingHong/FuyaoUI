package ing.fuyaoskyrocket.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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

private class ReorderItem {
    var top = 0f
    var height = 0f
    val offset = Animatable(0f)
    var drag by mutableStateOf<Float?>(null)
}

private class ReorderGroup {
    val rows = mutableListOf<ReorderItem>()
    var displaced by mutableStateOf<ReorderItem?>(null)
    var shift by mutableFloatStateOf(0f)
    fun neighbor(row: ReorderItem, direction: Int) = rows.filter { (it.top - row.top) * direction > 0 }
        .minByOrNull { kotlin.math.abs(it.top - row.top) }
}

private val LocalReorder = compositionLocalOf<ReorderGroup?> { null }

/** Place keyed rows together in one column, sharing measured positions only within this group. */
@Composable
fun FuyaoReorderGroup(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalReorder provides remember { ReorderGroup() }, content = content)
}

/** Only the handle owns drag. The caller decides if and where to move the stable row. */
@Composable
fun FuyaoReorderRow(title: String, handle: String, up: String, down: String,
                    canMoveUp: Boolean, canMoveDown: Boolean, move: (Int) -> Unit) {
    val latest by rememberUpdatedState(move)
    val row = remember { ReorderItem() }
    val group = LocalReorder.current ?: remember { ReorderGroup() }
    val scope = rememberCoroutineScope()
    val motion = LocalAppMotionEnabled.current
    val duration = rowMotionMillis()
    DisposableEffect(group, row) {
        group.rows.add(row)
        onDispose {
            group.rows.remove(row)
            if (group.displaced === row || row.drag != null) group.displaced = null
        }
    }
    val actions = buildList {
        if (canMoveUp) add(CustomAccessibilityAction(up) { latest(-1); true })
        if (canMoveDown) add(CustomAccessibilityAction(down) { latest(1); true })
    }
    LaunchedEffect(group.displaced === row, motion) {
        val target = if (group.displaced === row) group.shift else 0f
        if (motion) row.offset.animateTo(target, tween(duration, easing = EaseInOut))
        else row.offset.snapTo(0f)
    }
    val frame = Modifier.onPlaced {
        row.top = it.positionInParent().y
        row.height = it.size.height.toFloat()
    }.zIndex(if (row.drag != null || row.offset.isRunning) 1f else 0f).graphicsLayer {
        translationY = if (motion) row.drag ?: row.offset.value else 0f
    }
    FuyaoPreference(title, modifier = frame, trailing = {
        Box(Modifier.size(48.dp).focusable().semantics {
            contentDescription = handle
            customActions = actions
        }.pointerInput(canMoveUp, canMoveDown, motion) {
            val tracker = VelocityTracker()
            var step = 0
            fun settle(commit: Boolean) {
                val distance = row.drag ?: return
                val delta = if (commit) step else 0
                val other = group.displaced
                val travel = if (delta == 0) 0f else if (other == null) delta * row.height
                    else if (delta > 0) other.top + other.height - row.top - row.height else other.top - row.top
                val speed = if (commit) tracker.calculateVelocity().y else 0f
                group.displaced = null
                row.drag = null
                if (delta != 0) {
                    if (other != null) scope.launch { other.offset.snapTo(other.offset.value - group.shift) }
                    latest(delta)
                }
                if (motion) scope.launch {
                    row.offset.snapTo(distance - travel)
                    row.offset.animateTo(0f, spring(dampingRatio = 1f, stiffness = 300f), initialVelocity = speed)
                }
            }
            try {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        tracker.resetTracking()
                        step = 0
                        row.drag = row.offset.value
                        scope.launch { row.offset.stop() }
                    },
                    onDragEnd = { settle(true) },
                    onDragCancel = { settle(false) },
                    onDrag = { change, delta ->
                        change.consume()
                        val distance = (row.drag ?: 0f) + delta.y
                        tracker.addPosition(change.uptimeMillis, androidx.compose.ui.geometry.Offset(0f, distance))
                        val direction = if (distance < 0) -1 else 1
                        val allowed = if (direction < 0) canMoveUp else canMoveDown
                        val other = group.neighbor(row, direction)
                        val stride = other?.let { kotlin.math.abs(it.top - row.top) } ?: row.height
                        row.drag = if (allowed) distance.coerceIn(-stride, stride) else 0f
                        step = if (allowed && kotlin.math.abs(distance) > stride / 2) direction else 0
                        group.shift = if (direction > 0) -stride else stride + row.height - (other?.height ?: row.height)
                        group.displaced = other.takeIf { step != 0 }
                    },
                )
            } finally { settle(false) }
        }, contentAlignment = Alignment.Center) { AppSymbolIcon(AppSymbol.Sort, null) }
    })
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
