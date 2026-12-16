// SPDX-License-Identifier: MIT
// Adapted from Voice Glow (c) 2026 Jakub Antalik. See THIRD_PARTY_NOTICES.md.
package ing.fuyaoskyrocket.alwave.view

import kotlin.math.*

/**
 * Optional Voice Glow color field. Use a separate instance for each view and
 * select [dark] for dark backgrounds. The existing spectrum supplies level and
 * low/mid/high activity. This class owns no clock, frame callback or PCM input.
 */
class VoiceGlow(val dark: Boolean) {
    private val palette = if (dark)
        intArrayOf(0xff4678, 0x3cbeff, 0xaf46ff, 0x3cdc82, 0xff9628, 0x5a64ff, 0x28c8be)
    else
        intArrayOf(0xffc915, 0x7ec4ff, 0xb428e6, 0xeb64a0, 0xffb07a, 0x9aa0ff, 0x7fd9ee)
    private val rgb = DoubleArray(21)
    private val centers = DoubleArray(7)
    private val strengths = DoubleArray(7)
    private val energy = DoubleArray(3)
    private val envelope = DoubleArray(3)
    private var level = 0.0
    private var clock = 0.0
    private var phase = 0.0
    private var spread = .85
    private var rise = .5

    internal fun reset() {
        clock = 0.0
        phase = 0.0
        level = 0.0
        envelope.fill(0.0)
    }

    private fun shape(raw: Double, gate: Double): Double {
        if (raw <= gate) return 0.0
        return ((1 - exp(-3 * (raw - gate) / (1 - gate))) / (1 - exp(-3.0))).coerceAtMost(1.0)
    }

    private fun follow(previous: Double, target: Double, dt: Double, release: Double): Double {
        val tau = if (target > previous) .325 else release
        return previous + (target - previous) * (1 - exp(-dt / tau))
    }

    internal inline fun frame(count: Int, dt: Double, animate: Boolean, amplitude: (Int) -> Double) {
        energy.fill(0.0)
        var sum = 0.0
        for (i in 0 until count) {
            val v = amplitude(i).coerceIn(0.0, 1.0)
            val band = i * 3 / count
            energy[band] = max(energy[band], v)
            sum += v * v
        }
        // Inputs already passed the analyzer's compression and gain stage.
        val target = shape(sqrt(sum / count), .015)
        level = if (animate) follow(level, target, dt, .86) else target
        for (i in energy.indices) {
            val value = shape(energy[i], .009)
            envelope[i] = if (animate) follow(envelope[i], value, dt, .86 * 1.15) else value
        }
        if (animate && target > 0) {
            clock += dt
            phase = (phase + 48 * level * dt) % SPAN
        }
        spread = .85 + (if (dark) 1.05 else .8) * level
        rise = .5 + (if (dark) 1.2 else 1.8) * level
        val drift = if (animate) -(if (dark) 24.0 else 40.0) * cos(2 * PI * clock / (if (dark) 12.0 else 8.5)) else 0.0
        val angle = (drift + if (dark) 0.0 else 5.0) * PI / 180
        val c = cos(angle)
        val s = sin(angle)
        for (i in palette.indices) {
            val pos = (offsets[i] * .85 + phase + SPAN * 1.5) % SPAN - SPAN / 2
            centers[i] = pos * spread
            val edge = pos / (SPAN / 2 + 4)
            strengths[i] = (.6 + .7 * envelope[channels[i]]) * max(0.0, 1 - edge * edge)
            transform(i, c, s)
        }
    }

    // CSS hue-rotate, brightness and saturation from the React pixel renderer.
    private fun transform(index: Int, c: Double, s: Double) {
        val color = palette[index]
        val r = (color shr 16) / 255.0
        val g = (color shr 8 and 255) / 255.0
        val b = (color and 255) / 255.0
        val brightness = if (dark) 1.15 else .95
        val saturation = if (dark) 1.2 else 1.6
        val l = .213 * r + .715 * g + .072 * b
        val x = ((l + c * (r - l) + s * (b - l)) * brightness).coerceIn(0.0, 1.0)
        val y = ((l + c * (g - l) + s * (.143 * r + .14 * g - .283 * b)) * brightness).coerceIn(0.0, 1.0)
        val z = ((l + c * (b - l) + s * (l - r)) * brightness).coerceIn(0.0, 1.0)
        val gray = .213 * x + .715 * y + .072 * z
        rgb[index * 3] = (gray + saturation * (x - gray)).coerceIn(0.0, 1.0)
        rgb[index * 3 + 1] = (gray + saturation * (y - gray)).coerceIn(0.0, 1.0)
        rgb[index * 3 + 2] = (gray + saturation * (z - gray)).coerceIn(0.0, 1.0)
    }

    internal fun sample(index: Int, count: Int, height: Float, fallback: Int): Int {
        // Project the field onto the actual cluster, sampling inside each capsule.
        val x = (index.toDouble() / (count - 1) - .5) * SPAN * .85
        val y = height * 16.0
        var total = 0.0
        var r = 0.0
        var g = 0.0
        var b = 0.0
        for (i in centers.indices) {
            val strength = strengths[i]
            if (strength <= .01) continue
            val dx = (x - centers[i]) / (widths[i] * spread)
            val dy = y / max(1.0, heights[i] * rise * strength)
            val weight = exp(-(dx * dx + dy * dy) / (.62 * .62)) * min(1.0, strength)
            total += weight
            r += weight * rgb[i * 3]
            g += weight * rgb[i * 3 + 1]
            b += weight * rgb[i * 3 + 2]
        }
        if (total < 1e-6) return fallback
        val gray = (.2126 * r + .7152 * g + .0722 * b) / total
        fun channel(value: Double): Int {
            val v = (gray + 1.35 * (value / total - gray)).coerceIn(0.0, 1.0)
            // Keep the narrow bars visible against bright or dark keyboards.
            return (255 * if (dark) .12 + .88 * v else .78 * v).roundToInt()
        }
        return (255 shl 24) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
    }

    internal companion object {
        const val SPAN = 252 * .85
        val offsets = intArrayOf(0, -36, 36, -72, 72, -108, 108)
        val channels = intArrayOf(0, 1, 1, 2, 2, 1, 1)
        // Bloom radii at standard scale, rounded as in VoiceGlowLayers.swift.
        val widths = intArrayOf(74, 54, 54, 48, 48, 42, 42).map { round(it * .65 * 1.15) }
        val heights = intArrayOf(46, 40, 40, 32, 32, 26, 26).map { round(it * 1.25 * 1.5) }
    }
}
