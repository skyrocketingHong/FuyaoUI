// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2023-2026 iamr0s, InstallerX Revived contributors
// Adapted from InstallerX-Revived f1750a1c AboutPage, StatusCard, FluidStatusCard
// and MiuixAboutPage. Host metadata and callbacks replace installer services.
package ing.fuyaoskyrocket.ui.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixAbout(app: Identity, title: String, back: () -> Unit) {
    val list = rememberLazyListState()
    var height by remember { mutableIntStateOf(0) }
    val progress = remember(list) {
        {
            when {
                list.firstVisibleItemIndex > 0 -> 1f
                height == 0 -> 0f
                else -> (list.firstVisibleItemScrollOffset.toFloat() / height).coerceIn(0f, 1f)
            }
        }
    }
    SettingsScaffold(title, back, safe = app.about.sections.all { it.safeToRecord }) { padding ->
        MiuixAboutBackground(progress)
        Centered {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val room = (maxHeight - padding.calculateTopPadding() - padding.calculateBottomPadding())
                    .coerceAtLeast(0.dp)
                val short = room < 440.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
                val pin = !short && LocalAppMotionEnabled.current && height <= with(LocalDensity.current) { room.roundToPx() }
                FuyaoLazyPage(state = list, padding = padding, safe = app.about.sections.all { it.safeToRecord }) {
                    item {
                        MiuixIdentity(app, Modifier.onSizeChanged { height = it.height }
                            .graphicsLayer { if (pin) translationY = list.firstVisibleItemScrollOffset.toFloat() }
                            .padding(top = if (short) 12.dp else 92.dp, bottom = if (short) 24.dp else 126.dp),
                            if (pin) progress else ({ 0f }))
                    }
                    item {
                        Column(Modifier.heightIn(min = room)) { AboutRows(app) }
                    }
                }
            }
        }
    }
}

private fun Modifier.fadeIdentity(start: Float, progress: () -> Float) = graphicsLayer {
    val fraction = ((progress() - start) / .15f).coerceIn(0f, 1f)
    alpha = 1f - fraction
    scaleX = 1f - fraction * .05f
    scaleY = scaleX
}

@Composable
internal fun MiuixIdentity(app: Identity, modifier: Modifier, progress: () -> Float) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(88.dp).fadeIdentity(.35f, progress), contentAlignment = Alignment.Center) {
            app.Logo(80.dp)
        }
        val colors = MiuixTheme.colorScheme
        top.yukonga.miuix.kmp.basic.Text(
            app.name, Modifier.padding(top = 12.dp, bottom = 5.dp).fadeIdentity(.20f, progress),
            color = colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 35.sp, textAlign = TextAlign.Center,
        )
        Column(Modifier.fadeIdentity(.05f, progress), horizontalAlignment = Alignment.CenterHorizontally) {
            SelectionContainer {
                top.yukonga.miuix.kmp.basic.Text(app.version, color = colors.onSurfaceVariantSummary,
                    fontFamily = FontFamily.Monospace, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            app.about.description?.let {
                top.yukonga.miuix.kmp.basic.Text(it, Modifier.padding(top = 4.dp), fontSize = 14.sp,
                    color = colors.onSurface, textAlign = TextAlign.Center)
            }
        }
    }
}
