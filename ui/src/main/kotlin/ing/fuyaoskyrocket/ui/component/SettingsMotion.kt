// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
// Adapted from the color group in InstallerX-Revived f1750a1c ThemeSettingsPage.kt.
package ing.fuyaoskyrocket.ui.component

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import ing.fuyaoskyrocket.ui.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
internal fun SettingsReveal(visible: Boolean, content: @Composable () -> Unit) {
    val motion = LocalAppMotionEnabled.current
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.activeWhile(visible),
        enter = if (!motion) EnterTransition.None else fadeIn(tween(300, easing = FastOutSlowInEasing)) +
            expandVertically(tween(400, easing = FastOutSlowInEasing), expandFrom = Alignment.Top),
        exit = if (!motion) ExitTransition.None else fadeOut(tween(250, easing = FastOutSlowInEasing)) +
            shrinkVertically(tween(350, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top),
    ) { content() }
}

// Height, opacity and chevron timing from LibChecker PreferenceItemView.
// Keep the actual controls in one subtree while reversing an expansion.
private const val ExpandMillis = 280
private const val CollapseMillis = 220

@Composable
internal fun DisclosureArrow(expanded: Boolean) {
    val motion = LocalAppMotionEnabled.current && AppUiTheme.capabilities.motion
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val rotation by animateFloatAsState(
        if (expanded) 90f * direction else 0f,
        if (motion) tween(if (expanded) ExpandMillis else CollapseMillis, easing = AppMotion.ExpressiveEasing) else snap(),
        label = "Disclosure",
    )
    Box(Modifier.graphicsLayer { rotationZ = rotation }) {
        skin.ForwardIcon()
    }
}

@Composable
internal fun DisclosureContent(expanded: Boolean, linked: Boolean = false, content: @Composable () -> Unit) {
    val motion = LocalAppMotionEnabled.current && AppUiTheme.capabilities.motion
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) { if (!expanded && focused) focus.clearFocus() }
    val gap = skin.sectionGap()
    val duration = if (linked) rowMotionMillis() else 0
    val easing = if (linked) androidx.compose.animation.core.EaseInOut else AppMotion.ExpressiveEasing
    AnimatedVisibility(
        visible = expanded,
        modifier = Modifier.activeWhile(expanded),
        enter = if (!motion) EnterTransition.None else
            expandVertically(tween(if (linked) duration else ExpandMillis, easing = easing), expandFrom = Alignment.Top) +
                fadeIn(tween(if (linked) duration else ExpandMillis, easing = easing)),
        exit = if (!motion) ExitTransition.None else
            shrinkVertically(tween(if (linked) duration else CollapseMillis, easing = easing), shrinkTowards = Alignment.Top) +
                fadeOut(tween(if (linked) duration else CollapseMillis, easing = easing)),
    ) {
        Column(Modifier.onFocusChanged { focused = it.hasFocus }.focusGroup(),
            verticalArrangement = Arrangement.spacedBy(gap)) { content() }
    }
}


internal val LocalAnimatedRows = compositionLocalOf { false }
