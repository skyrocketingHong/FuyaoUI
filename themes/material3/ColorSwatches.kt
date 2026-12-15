// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
// Adapted from InstallerX-Revived f1750a1c ColorSwatch.kt and ThemeSettingsPage.kt.
package ing.fuyaoskyrocket.ui.material

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun MaterialSwatches(value: Appearance, enabled: Boolean, choose: (Accent) -> Unit) {
    val names = stringArrayResource(R.array.fuyao_accent_names)
    val accents = Accent.entries.filter { it != Accent.Wallpaper && (it != Accent.Default || Build.VERSION.SDK_INT < 31) }
    val selected = value.accent.takeIf { it in accents } ?: Accent.Default
    val dark = value.mode.isDark()
    val feedback = LocalHapticFeedback.current
    val minWidth = 88.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(Modifier.fillMaxWidth().settingSurface().selectableGroup().padding(12.dp)) {
        val columns = (maxWidth / minWidth).toInt().coerceIn(1, accents.size)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            accents.chunked(columns).forEach { items ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    items.forEach { accent ->
                        key(accent) {
                            val seed = accent.seed()
                            val scheme = previewScheme(seed, value, dark)
                            val active = value.customSeed == null && selected == accent
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                                .selectable(active, enabled, Role.RadioButton) {
                                    if (!active) {
                                        feedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                        choose(accent)
                                    }
                                }.padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Swatch(scheme, seed ?: MaterialTheme.colorScheme.primary, active)
                                Spacer(Modifier.height(12.dp))
                                Text(names[accent.ordinal], textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    if (items.size < columns) Spacer(Modifier.weight((columns - items.size).toFloat()))
                }
            }
        }
    }
}

@Composable
private fun previewScheme(seed: Color?, value: Appearance, dark: Boolean): ColorScheme? {
    val palette = value.palette
    val spec = palette.effectiveSpec(value.colorSpec)
    if (seed == null && palette == Palette.Tonal && spec == ColorSpecVersion.V2021 && value.contrast == ColorContrast.Standard) {
        return remember(dark) { if (dark) darkColorScheme() else lightColorScheme() }
    }
    val argb = (seed ?: DefaultMaterialSeed).toArgb()
    // Keep the last swatch while a new palette is computed. Changing selection
    // doesn't rebuild all of the previews, and cancelled work can't publish a stale result.
    val contrast = value.contrast
    val scheme by produceState<ColorScheme?>(null, argb, dark, palette, spec, contrast) {
        this.value = withContext(Dispatchers.Default) { seededColors(argb, dark, palette, spec, contrast) }
    }
    return scheme
}

@Composable
private fun Swatch(scheme: ColorScheme?, seed: Color, selected: Boolean) {
    val primary = scheme?.primary ?: seed
    Box(Modifier.size(64.dp).background(primary.copy(alpha = .3f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(48.dp).clip(CircleShape)) {
            if (scheme == null) {
                drawCircle(seed.copy(alpha = .5f))
            } else {
                drawArc(scheme.primaryContainer.copy(alpha = .9f), 180f, 180f, true)
                drawArc(scheme.tertiaryContainer.copy(alpha = .9f), 90f, 90f, true)
                drawArc(scheme.secondaryContainer.copy(alpha = .6f), 0f, 90f, true)
            }
        }
        Box(Modifier.size(26.dp).background(primary, CircleShape), contentAlignment = Alignment.Center) {
            if (selected) Icon(Icons.Default.Check, null, Modifier.size(16.dp),
                tint = scheme?.onPrimary ?: if (primary.luminance() > .18f) Color.Black else Color.White)
        }
    }
}
