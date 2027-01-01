// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
// Adapted from InstallerMiuixComponentHost. FuyaoUI owns layout and safe-area padding.
package ing.fuyaoskyrocket.ui.component

import android.os.Build
import android.view.View
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import ing.fuyaoskyrocket.ui.miuix.MiuixAppTheme
import top.yukonga.miuix.kmp.basic.Scaffold

private val LocalOs4Host = staticCompositionLocalOf<View?> { null }

@Composable
internal fun hasOs4PopupHost() = LocalOs4Host.current === LocalView.current

@Composable
internal fun MiuixOs4AppTheme(dark: Boolean, nested: Boolean, content: @Composable () -> Unit) {
    // miuix-blur declares API 33. Do not load its renderer on an earlier runtime.
    if (Build.VERSION.SDK_INT < 33) {
        MiuixAppTheme(dark, content = content)
        return
    }
    MiuixAppTheme(dark, renderers = MiuixOs4Renderers) {
        if (nested) {
            // A swatch or Catalog pane may have unbounded height and must never
            // mount an app-sized Scaffold or add a popup to the enclosing theme.
            CompositionLocalProvider(LocalOs4Host provides null, content = content)
        } else BoxWithConstraints(propagateMinConstraints = true) {
            // A standalone theme can also be embedded in a host-owned scrolling list.
            // Miuix Scaffold measures itself at maxWidth x maxHeight.
            if (!constraints.hasBoundedWidth || !constraints.hasBoundedHeight) {
                content()
            } else {
                CompositionLocalProvider(LocalOs4Host provides LocalView.current) {
                    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) {
                        content()
                    }
                }
            }
        }
    }
}
