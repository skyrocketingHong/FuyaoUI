package ing.fuyaoskyrocket.ui.alwave

import ing.fuyaoskyrocket.alwave.core.SpectrumAnalyzer
import org.junit.Assert.*
import org.junit.Test

class ALWaveStyleTest {
    @Test fun keepsTheOriginalGeometryAndBounds() {
        val defaults = ALWaveStyle()
        assertEquals(.145f, defaults.capsules.widthExpansion, 0f)
        assertEquals(.5f, defaults.copy(thin = true).capsules.width, 0f)
        assertEquals(6, defaults.copy(automatic = true).count(0f))
        assertEquals(36, defaults.copy(automatic = true).count(2000f))
        assertEquals(30, defaults.count(0f))
        assertThrows(IllegalArgumentException::class.java) { defaults.copy(bands = 37) }
        assertThrows(IllegalArgumentException::class.java) { defaults.copy(gap = -1) }
    }

    @Test fun analyzerTuningKeepsTheInputIntact() {
        val pcm = ShortArray(320) { (it % 31 * 1000).toShort() }
        val original = pcm.copyOf()
        for (count in listOf(6, 36)) {
            val analyzer = SpectrumAnalyzer(count, 16000)
            val values = FloatArray(count)
            ALWaveStyle(gain = 225, attack = 75, gate = 50).tune(analyzer)
            assertEquals(2.25, analyzer.inputGain, 0.0)
            assertEquals(.75, analyzer.reactivity, 0.0)
            assertEquals(.5, analyzer.noiseGateScale, 0.0)
            repeat(12) {
                analyzer.pushSamples(pcm)
                analyzer.step(.02, values)
                assertTrue(values.all { it in 0f..1f })
            }
            assertTrue(values.any { it > 0f })
            analyzer.reset()
            analyzer.step(.02, values)
            assertTrue(values.all { it == 0f })
        }
        assertArrayEquals(original, pcm)
    }
}
