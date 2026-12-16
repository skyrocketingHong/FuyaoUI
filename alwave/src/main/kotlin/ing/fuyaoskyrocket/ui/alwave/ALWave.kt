package ing.fuyaoskyrocket.ui.alwave

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.alwave.compose.CapsuleSpectrum
import ing.fuyaoskyrocket.alwave.core.SpectrumAnalyzer
import ing.fuyaoskyrocket.alwave.geometry.CapsuleStyle
import ing.fuyaoskyrocket.alwave.physics.CapsuleSpring
import ing.fuyaoskyrocket.alwave.view.CapsuleSpectrumView
import ing.fuyaoskyrocket.alwave.view.VoiceGlow
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import ing.fuyaoskyrocket.ui.app.License

val alWaveLicenses = listOf(
    License("AppleLikeWavesKotlin", "MIT", "fuyaoui/alwave/alwave-LICENSE"),
    License("Voice Glow", "MIT", "fuyaoui/alwave/voice-glow-LICENSE"),
    License("AppleLikeWavesKotlin", "NOTICE", "fuyaoui/alwave/THIRD_PARTY_NOTICES.md"),
)

/** Display parameters are independent of the host's recorder, player and input samples. */
data class ALWaveStyle(
    val bands: Int = 30,
    val automatic: Boolean = false,
    val width: Int = 5,
    val thin: Boolean = false,
    val gap: Int = 4,
    val height: Int = 88,
    val reach: Int = 90,
    val expansionPermille: Int = 145,
    val gain: Int = 100,
    val attack: Int = 100,
    val gate: Int = 100,
    val glow: Boolean = true,
    val spring: Boolean = true,
    val responseMs: Int = 325,
    val damping: Int = 83,
    val pauseMs: Int = 600,
    val pauseDamping: Int = 100,
) : java.io.Serializable {
    init {
        require(bands in 6..36 && width in 1..12 && gap in 0..12 && height in 8..160)
        require(reach in 10..100 && expansionPermille in 0..1000)
        require(gain in 0..400 && attack in 0..300 && gate in 0..300)
        require(responseMs in 50..1500 && pauseMs in 50..1500)
        require(damping in 20..200 && pauseDamping in 20..200)
    }

    val capsules get() = CapsuleStyle(if (thin) .5f else width.toFloat(), gap.toFloat(),
        reach / 100f, expansionPermille / 1000f)

    fun count(widthDp: Float) = if (automatic) SpectrumAnalyzer.recommendedBandCount(widthDp) else bands

    /** Apply on the analyzer thread. Existing overlap and envelope history survive tuning. */
    fun tune(analyzer: SpectrumAnalyzer) {
        analyzer.inputGain = gain / 100.0
        analyzer.reactivity = attack / 100.0
        analyzer.noiseGateScale = gate / 100.0
    }

    /** Shared View and Compose rendering. The IME supplies the actual keyboard skin. */
    fun applyTo(view: CapsuleSpectrumView, count: Int, dark: Boolean, tint: Int, motion: Boolean) {
        view.bandCount = count
        view.style = capsules
        view.spring = CapsuleSpring(responseMs / 1000.0, damping / 100.0)
        view.pauseSpring = CapsuleSpring(pauseMs / 1000.0, pauseDamping / 100.0)
        view.animationEnabled = motion && spring
        if (view.color != tint) view.color = tint
        if (!glow) view.voiceGlow = null
        else if (view.voiceGlow?.dark != dark) view.voiceGlow = VoiceGlow(dark)
    }
}

/** Bind once. Feed targets on the main thread and detach in [unbind], not on recomposition. */
@Composable
fun FuyaoALWave(
    style: ALWaveStyle, modifier: Modifier = Modifier, paused: Boolean = false,
    description: String = "ALWave", bind: (CapsuleSpectrumView) -> Unit, unbind: (CapsuleSpectrumView) -> Unit,
) {
    val palette = AppUiTheme.palette
    val motion = LocalAppMotionEnabled.current
    val dark = palette.background.luminance() < .45f
    BoxWithConstraints(modifier.fillMaxWidth().height(style.height.dp).semantics { contentDescription = description }) {
        val count = style.count(maxWidth.value)
        CapsuleSpectrum(Modifier.fillMaxSize(), count, paused, bind, unbind) {
            style.applyTo(this, count, dark, palette.accent.toArgb(), motion)
        }
    }
}
