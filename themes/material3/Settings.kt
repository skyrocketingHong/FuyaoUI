// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2023-2026 iamr0s, InstallerX Revived contributors
// Adapted from InstallerX-Revived f1750a1c BaseWidget, SegmentedColumn,
// ListItemMotion, SwitchWidget and RadioButtonWidget. See NOTICE.
package ing.fuyaoskyrocket.ui.material

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppControlFamily
import ing.fuyaoskyrocket.ui.FuyaoStyle
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import ing.fuyaoskyrocket.ui.toolbarLens
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.FuyaoSectionHeading
import ing.fuyaoskyrocket.ui.app.linkTitle

private val GroupShape = RoundedCornerShape(16.dp)
private val ConnectionShape = RoundedCornerShape(5.dp)
internal val LocalMaterialGroup = staticCompositionLocalOf { false }

// Keep ListItem's interpolated corners within the valid range on rapid press/release.
private class ListItemMotion(delegate: MotionScheme) : MotionScheme by delegate {
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = tween(180)
}

@Composable
internal fun MaterialSettingsGroup(
    title: String, modifier: Modifier, content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 8.dp)) {
        if (title.isNotBlank()) FuyaoSectionHeading(title)
        // A single outside clip also covers arbitrary ColumnScope content. The
        // first and last visible rows keep their outer corners as children change.
        val scheme = MaterialTheme.motionScheme
        val bounded = remember(scheme) { ListItemMotion(scheme) }
        MaterialTheme(motionScheme = if (LocalAppMotionEnabled.current) bounded else scheme) {
            CompositionLocalProvider(LocalMaterialGroup provides true) {
                Column(Modifier.fillMaxWidth().clip(GroupShape),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    content = content)
            }
        }
    }
}

@Composable
internal fun materialLeading(icon: ImageVector?): (@Composable () -> Unit)? =
    if (icon == null || AppUiTheme.policy.controls != AppControlFamily.Material3) null
    else ({ Icon(icon, null, Modifier.size(24.dp)) })

/** Use the same connected surface for compound rows such as a slider or font sample. */
@Composable
internal fun Modifier.settingSurface(): Modifier =
    if (AppUiTheme.policy.controls == AppControlFamily.Material3 && LocalMaterialGroup.current)
        clip(ConnectionShape).background(MaterialTheme.colorScheme.surfaceBright)
    else this

@Composable
internal fun MaterialBackButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val glass = toolbarLens()
    val face = glass ?: Modifier.background(colors.surfaceContainerHighest.copy(alpha = .6f), CircleShape)
    IconButton(
        onClick = onClick, modifier = Modifier.padding(start = 10.dp, end = 10.dp).size(48.dp),
        shapes = IconButtonDefaults.shapes(shape = CircleShape),
    ) {
        Box(Modifier.size(44.dp).then(face), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.fuyao_back),
                modifier = Modifier.size(24.dp), tint = colors.onSurface)
        }
    }
}

@Composable
internal fun MaterialForwardIcon() {
    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
}

// Some generated container pairs need full opacity for small supporting text.
internal fun supportingInk(foreground: Color, background: Color): Color {
    val muted = foreground.copy(alpha = .7f)
    val actual = muted.compositeOver(background).luminance() + .05f
    val base = background.luminance() + .05f
    return if (maxOf(actual, base) >= 4.5f * minOf(actual, base)) muted else foreground
}

@Composable
internal fun MaterialPreference(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    titleMaxLines: Int = Int.MAX_VALUE,
    summaryMaxLines: Int = Int.MAX_VALUE,
    titleColor: Color = Color.Unspecified,
    summaryColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    selected: Boolean? = null,
    interaction: MutableInteractionSource? = null,
    clickHaptic: HapticFeedbackType? = HapticFeedbackType.VirtualKey,
    supporting: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val grouped = LocalMaterialGroup.current
    val background = if (grouped) scheme.surfaceBright else Color.Transparent
    val shape = if (grouped) ConnectionShape else GroupShape
    val colors = ListItemDefaults.colors(
        containerColor = background,
        disabledContainerColor = background,
        contentColor = scheme.onSurface,
        leadingContentColor = scheme.onSurfaceVariant,
        trailingContentColor = scheme.onSurfaceVariant,
        supportingContentColor = supportingInk(scheme.onSurface, if (grouped) scheme.surfaceBright else scheme.surfaceContainer),
        selectedContainerColor = scheme.primaryContainer,
        selectedContentColor = scheme.onPrimaryContainer,
        selectedSupportingContentColor = supportingInk(scheme.onPrimaryContainer, scheme.primaryContainer),
        selectedLeadingContentColor = scheme.onPrimaryContainer,
        selectedTrailingContentColor = scheme.onPrimaryContainer,
    )
    val shapes = ListItemDefaults.shapes(
        shape = shape, selectedShape = shape, focusedShape = shape, hoveredShape = shape,
        pressedShape = if (LocalAppMotionEnabled.current) GroupShape else shape,
    )
    val minimum = if (summary == null && supporting == null) 56.dp else 72.dp
    val row = modifier.fillMaxWidth().heightIn(min = (minimum * LocalDensity.current.fontScale).coerceAtLeast(48.dp))
    val label: @Composable () -> Unit = {
        Text(title, Modifier.linkTitle(), style = MaterialTheme.typography.titleMedium, color = titleColor,
            maxLines = titleMaxLines, overflow = TextOverflow.Ellipsis)
    }
    val description: (@Composable () -> Unit)? = supporting ?: summary?.let { text -> {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = summaryColor,
            maxLines = summaryMaxLines, overflow = TextOverflow.Ellipsis)
    } }
    if (onClick == null) {
        ListItem(modifier = row, enabled = enabled, colors = colors, shapes = shapes,
            verticalAlignment = Alignment.CenterVertically, leadingContent = leading,
            supportingContent = description, trailingContent = trailing, content = label)
    } else {
        val feedback = LocalHapticFeedback.current
        val click = {
            if (enabled) {
                clickHaptic?.let { feedback.performHapticFeedback(it) }
                onClick()
            }
        }
        if (selected != null) {
            ListItem(selected = selected, onClick = click, modifier = row, enabled = enabled,
                colors = colors, shapes = shapes, verticalAlignment = Alignment.CenterVertically,
                leadingContent = leading, supportingContent = description, trailingContent = trailing,
                interactionSource = interaction, content = label)
        } else {
            ListItem(onClick = click, modifier = row, enabled = enabled,
                colors = colors, shapes = shapes, verticalAlignment = Alignment.CenterVertically,
                leadingContent = leading, supportingContent = description, trailingContent = trailing,
                interactionSource = interaction, content = label)
        }
    }
}

@Composable
internal fun MaterialSwitchRow(
    title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier,
    summary: String?, enabled: Boolean, icon: ImageVector?, supporting: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val submit = switchChange(checked, enabled, onChange)
    MaterialPreference(title, modifier.semantics(mergeDescendants = true) {
        role = Role.Switch
        toggleableState = ToggleableState(checked)
    }, summary, onClick = { submit(!checked) }, enabled = enabled,
        leading = materialLeading(icon), interaction = interaction, clickHaptic = null, supporting = supporting,
        trailing = {
            DraggableMaterialSwitch(checked, submit, Modifier.clearAndSetSemantics {}, enabled, interaction)
        })
}

@Composable
internal fun MaterialRadioRow(
    title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    summary: String? = null, leading: (@Composable () -> Unit)? = null,
    titleMaxLines: Int = Int.MAX_VALUE, summaryMaxLines: Int = Int.MAX_VALUE,
) {
    val interaction = remember { MutableInteractionSource() }
    MaterialPreference(title, modifier, summary, titleMaxLines, summaryMaxLines, onClick = onClick, selected = selected,
        leading = leading, interaction = interaction, trailing = {
            RadioButton(selected, onClick = null, modifier = Modifier.clearAndSetSemantics {},
                colors = RadioButtonDefaults.colors(selectedColor = LocalContentColor.current),
                interactionSource = interaction)
        })
}

/** Leave the leading edge, label and trailing slot in place when multi-select starts. */
@Composable
internal fun MaterialDirectoryRow(
    title: String, summary: String?, enabled: Boolean, index: Int, count: Int,
    icon: ImageVector?, checked: Boolean?, onClick: () -> Unit,
) {
    val row = if (checked == null) Modifier else Modifier.semantics(mergeDescendants = true) {
        role = Role.Checkbox
        toggleableState = ToggleableState(checked)
    }
    val trailing: @Composable () -> Unit = {
        Crossfade(checked != null, animationSpec = if (LocalAppMotionEnabled.current) tween(150) else snap(),
            modifier = Modifier.size(24.dp).clearAndSetSemantics {}, label = "DirectorySelection") { selecting ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (selecting) Checkbox(checked == true, onCheckedChange = null, enabled = enabled)
                else if (enabled) MaterialForwardIcon()
            }
        }
    }
    val haptic = when (checked) {
        true -> HapticFeedbackType.ToggleOff
        false -> HapticFeedbackType.ToggleOn
        null -> HapticFeedbackType.VirtualKey
    }
    if (AppUiTheme.style == FuyaoStyle.MATERIAL3_EXPRESSIVE) {
        val feedback = LocalHapticFeedback.current
        SegmentedListItem(
            onClick = { feedback.performHapticFeedback(haptic); onClick() }, enabled = enabled,
            shapes = ListItemDefaults.segmentedShapes(index, count),
            modifier = row.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.paneOuterInset)
                .padding(bottom = ListItemDefaults.SegmentedGap),
            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright),
            leadingContent = materialLeading(icon), trailingContent = trailing,
            supportingContent = summary?.let { { Text(it) } },
        ) { Text(title, Modifier.linkTitle()) }
    } else {
        MaterialPreference(title, row, summary, enabled = enabled, onClick = onClick,
            leading = materialLeading(icon), trailing = trailing, clickHaptic = haptic)
    }
}
