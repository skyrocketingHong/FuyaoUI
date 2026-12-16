package ing.fuyaoskyrocket.ui.alwave

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ing.fuyaoskyrocket.ui.component.*
import kotlin.math.roundToInt

/** Pass the same state to the preview. No global settings are changed here. */
@Composable
fun FuyaoALWaveSettings(style: ALWaveStyle, onChange: (ALWaveStyle) -> Unit) {
    @Composable
    fun adjust(label: Int, value: Int, range: IntRange, unit: String = "", step: Int = 1, set: (Int) -> ALWaveStyle) {
        val display = when {
            unit == "‰" -> "${value / 10f} %"
            unit.isEmpty() -> value.toString()
            else -> "$value $unit"
        }
        FuyaoSliderPreference(stringResource(label), value.toFloat(), display, onChange = {
            val next = (range.first + ((it - range.first) / step).roundToInt() * step).coerceIn(range)
            if (next != value) onChange(set(next))
        }, valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = if (range.last - range.first <= 36) range.last - range.first - 1 else 0)
    }
    FuyaoSettingsGroup(stringResource(R.string.wave_shape)) {
        FuyaoSwitchPreference("Voice Glow", style.glow, { onChange(style.copy(glow = it)) },
            summary = stringResource(R.string.wave_glow_hint))
        FuyaoSwitchPreference(stringResource(R.string.wave_auto), style.automatic,
            { onChange(style.copy(automatic = it)) })
        if (!style.automatic) adjust(R.string.wave_count, style.bands, 6..36) { style.copy(bands = it) }
        FuyaoSwitchPreference(stringResource(R.string.wave_thin), style.thin, { onChange(style.copy(thin = it)) })
        if (!style.thin) adjust(R.string.wave_width, style.width, 1..12, "dp") { style.copy(width = it) }
        adjust(R.string.wave_gap, style.gap, 0..12, "dp") { style.copy(gap = it) }
        adjust(R.string.wave_height, style.height, 8..160, "dp") { style.copy(height = it) }
        adjust(R.string.wave_reach, style.reach, 10..100, "%") { style.copy(reach = it) }
        adjust(R.string.wave_expansion, style.expansionPermille, 0..1000, "‰", 5) { style.copy(expansionPermille = it) }
    }
    FuyaoSettingsGroup(stringResource(R.string.wave_signal)) {
        adjust(R.string.wave_gain, style.gain, 0..400, "%") { style.copy(gain = it) }
        adjust(R.string.wave_attack, style.attack, 0..300, "%") { style.copy(attack = it) }
        adjust(R.string.wave_gate, style.gate, 0..300, "%") { style.copy(gate = it) }
    }
    FuyaoSettingsGroup(stringResource(R.string.wave_motion)) {
        FuyaoSwitchPreference(stringResource(R.string.wave_spring), style.spring, { onChange(style.copy(spring = it)) })
        if (style.spring) {
            adjust(R.string.wave_response, style.responseMs, 50..1500, "ms", 5) { style.copy(responseMs = it) }
            adjust(R.string.wave_damping, style.damping, 20..200, "%") { style.copy(damping = it) }
            adjust(R.string.wave_pause, style.pauseMs, 50..1500, "ms", 5) { style.copy(pauseMs = it) }
            adjust(R.string.wave_pause_damping, style.pauseDamping, 20..200, "%") { style.copy(pauseDamping = it) }
        }
    }
}
