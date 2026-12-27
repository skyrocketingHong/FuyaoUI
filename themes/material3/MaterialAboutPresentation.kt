// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2023-2026 iamr0s, InstallerX Revived contributors
// Adapted from InstallerX-Revived f1750a1c AboutPage, StatusCard, FluidStatusCard
// and MiuixAboutPage. Host metadata and callbacks replace installer services.
package ing.fuyaoskyrocket.ui.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.*

@Composable
internal fun MaterialAbout(app: Identity, title: String, back: () -> Unit) {
    SettingsScaffold(title, back, safe = app.about.sections.all { it.safeToRecord }) { padding ->
        Centered {
            FuyaoLazyPage(padding = padding, safe = app.about.sections.all { it.safeToRecord }) {
                item { FluidStatusCard(app) }
                item { AboutRows(app) }
            }
        }
    }
}

@Composable
internal fun FluidStatusCard(app: Identity) {
    val fluid = LocalAppearance.current.blur
    val base = MaterialTheme.colorScheme.primaryContainer
    ElevatedCard(
        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 12.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (fluid) base.copy(alpha = .15f) else base,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        elevation = if (fluid) CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
            else CardDefaults.elevatedCardElevation(),
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (fluid) AnimatedFluidBackground(base, Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                app.Logo(56.dp)
                Text(app.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                SelectionContainer {
                    Text(app.version, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center)
                }
                app.about.description?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
