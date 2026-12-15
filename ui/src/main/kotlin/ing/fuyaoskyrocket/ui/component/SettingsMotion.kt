// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
// Adapted from the color group in InstallerX-Revived f1750a1c ThemeSettingsPage.kt.
package ing.fuyaoskyrocket.ui.component

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled

@Composable
internal fun SettingsReveal(visible: Boolean, content: @Composable () -> Unit) {
    if (!LocalAppMotionEnabled.current) {
        if (visible) content()
        return
    }
    AnimatedVisibility(
        visible = visible,
        modifier = if (visible) Modifier else Modifier.clearAndSetSemantics {},
        enter = fadeIn(tween(300, easing = FastOutSlowInEasing)) +
            expandVertically(tween(400, easing = FastOutSlowInEasing), expandFrom = Alignment.Top),
        exit = fadeOut(tween(250, easing = FastOutSlowInEasing)) +
            shrinkVertically(tween(350, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top),
    ) { content() }
}
