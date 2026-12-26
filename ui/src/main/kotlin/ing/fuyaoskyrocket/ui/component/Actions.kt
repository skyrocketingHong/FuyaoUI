package ing.fuyaoskyrocket.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.app.InlineAbout
import ing.fuyaoskyrocket.ui.app.LocalTabAnimation
import ing.fuyaoskyrocket.ui.app.TabAnimation
import ing.fuyaoskyrocket.ui.app.pageFrame
import ing.fuyaoskyrocket.ui.material.MaterialDirectoryRow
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
        when (AppUiTheme.policy.controls) {
            AppControlFamily.Material3 -> ExtendedFloatingActionButton(onClick) { Text(label) }
            AppControlFamily.Material2 -> androidx.compose.material.ExtendedFloatingActionButton(
                text = { androidx.compose.material.Text(label) }, onClick = onClick)
            else -> FuyaoButton(label, onClick)
        }
    }
}

@Composable
fun FuyaoBadge(count: Int) {
    if (count > 0 && AppUiTheme.policy.controls == AppControlFamily.Mochi) {
        ui.feice.mochi.basic.MochiBadge(count.toString())
        return
    }
    if (count > 0) {
        val palette = AppUiTheme.palette
        FuyaoText(count.toString(), Modifier.clip(CircleShape).background(palette.accent)
            .padding(horizontal = 8.dp, vertical = 2.dp), color = palette.onAccent, style = AppUiTheme.textStyles.label)
    }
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
    when {
        AppUiTheme.policy.controls == AppControlFamily.Material3 ->
            MaterialDirectoryRow(title, value, enabled, groupIndex, groupSize, materialIcon, null, onClick)
        AppUiTheme.policy.controls == AppControlFamily.Mochi ->
            ui.feice.mochi.list.MochiListRow(title, subtitle = value, enabled = enabled, chevron = true,
                leading = preferenceLeading(materialIcon, enabled), onClick = onClick)
        AppUiTheme.policy.controls == AppControlFamily.Miuix ->
            top.yukonga.miuix.kmp.preference.ArrowPreference(title = title, summary = value, enabled = enabled,
                startAction = preferenceLeading(materialIcon, enabled), onClick = onClick)
        else -> FuyaoPreference(title, if (enabled) Modifier else Modifier.semantics { disabled() },
            value, onClick = if (enabled) onClick else null)
    }
}

/** Only the handle owns drag. The caller decides if and where to move the stable row. */
@Composable
fun FuyaoReorderRow(title: String, handle: String, up: String, down: String,
                    canMoveUp: Boolean, canMoveDown: Boolean, move: (Int) -> Unit) {
    val latest by rememberUpdatedState(move)
    val actions = buildList {
        if (canMoveUp) add(CustomAccessibilityAction(up) { latest(-1); true })
        if (canMoveDown) add(CustomAccessibilityAction(down) { latest(1); true })
    }
    FuyaoPreference(title, trailing = {
        Box(Modifier.size(48.dp).focusable().semantics {
            contentDescription = handle
            customActions = actions
        }.pointerInput(canMoveUp, canMoveDown) {
            var distance = 0f
            detectDragGesturesAfterLongPress(
                onDragStart = { distance = 0f },
                onDragEnd = {
                    if (distance < -size.height / 2 && canMoveUp) latest(-1)
                    if (distance > size.height / 2 && canMoveDown) latest(1)
                },
                onDragCancel = { distance = 0f },
                onDrag = { change, delta -> change.consume(); distance += delta.y },
            )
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
    val fade = AppUiTheme.style.effects && LocalAppMotionEnabled.current && LocalTabAnimation.current == TabAnimation.Fade
    HorizontalPager(state) { index ->
        Box(Modifier.pageFrame(state, index, fade, record = false), propagateMinConstraints = true) { content(index) }
    }
}

@Composable
fun FuyaoBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)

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
    if (AppUiTheme.policy.controls == AppControlFamily.Mochi) {
        ui.feice.mochi.basic.MochiTooltip(label, content = content)
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Material3) {
        TooltipBox(TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text(label) } }, state = rememberTooltipState(), content = content)
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            content()
            FuyaoText(label, style = AppUiTheme.textStyles.label)
        }
    }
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
    if (AppUiTheme.policy.controls == AppControlFamily.Mochi) {
        ui.feice.mochi.basic.MochiEmptyState(message, Modifier.padding(16.dp),
            action = { FuyaoButton(action, onClick) })
        return
    }
    Column(Modifier.padding(16.dp)) {
        FuyaoText(message)
        FuyaoButton(action, onClick)
    }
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
