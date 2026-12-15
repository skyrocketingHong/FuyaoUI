// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
//
// Adapted from compose-miuix-ui example (IosLiquidGlassNavigationBar) — Apache 2.0.
// Portions of the migration follow KernelSU commit f261dc4a3dc3f137ebbf38cd1fcbd06d2858c494.
// From InstallerX-Revived dev f1750a1c, FloatingBottomBar.kt. Share one tilt reading
// between both strokes and use the upstream flat-device angle with reduced motion.
package ing.fuyaoskyrocket.ui.glass.installerx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import top.yukonga.miuix.kmp.material.EdgeLightSource
import top.yukonga.miuix.kmp.material.EdgePeak
import top.yukonga.miuix.kmp.material.EdgeStroke
import top.yukonga.miuix.kmp.material.sensor.rememberDeviceTilt

private val iosIndicatorSpecular: EdgeStroke = EdgeStroke(
    width = 1.dp,
    bevel = 2.0.dp,
    color = Color.White.copy(alpha = 0.12f),
    primary = EdgeLightSource(
        x = 0.5f,
        y = -0.3f,
        z = -0.05f,
        color = Color.White,
        intensity = 1f,
    ),
    secondary = EdgeLightSource(
        x = 0.5f,
        y = 0.8f,
        z = -0.5f,
        color = Color.White,
        intensity = 0.4f,
    ),
    // The gravity-rotated lights sweep horizontally, so follow each light's own XY direction.
    peak = EdgePeak.Axial,
)

// Mirrors the edge-stroke shader's LIGHT_REF — keep in sync.
private const val LIGHT_REF_X = 0.5f
private const val LIGHT_REF_Y = 0.7f
private const val GRAVITY_DIR_THRESHOLD_SQ = 0.01f // |g_xy| > 0.1, ≈ 6° tilt

// 3° quantization step for the gravity direction: finer changes are imperceptible.
private const val GRAVITY_ANGLE_STEP_RAD = (3.0 * PI / 180.0).toFloat()

/** Keeps sensor updates in the draw phase and filters out changes smaller than 3°. */
@Composable
internal fun rememberQuantizedGravityAngle(motion: Boolean): State<Float> {
    if (!motion) return remember { mutableFloatStateOf((-PI / 2).toFloat()) }
    val tiltState = rememberDeviceTilt()
    return remember(tiltState) {
        derivedStateOf {
            val tilt = tiltState.value
            val gx = tilt.gravityX
            val gy = tilt.gravityY
            val gMagSq = gx * gx + gy * gy
            if (gMagSq > GRAVITY_DIR_THRESHOLD_SQ) {
                (atan2(gy, gx) / GRAVITY_ANGLE_STEP_RAD).roundToInt() * GRAVITY_ANGLE_STEP_RAD
            } else {
                // Near-flat: the in-plane gravity direction is unstable, pin to (0, -1).
                (-PI / 2).toFloat()
            }
        }
    }
}

/** Recreates the old dual-peak highlight with opposing lights; read the result at draw time. */
@Composable
internal fun rememberGravityRotatedStroke(
    gravityAngle: State<Float>,
    extraDegrees: Float,
): State<EdgeStroke> {
    val base = iosIndicatorSpecular
    return remember(gravityAngle, base, extraDegrees) {
        derivedStateOf {
            val rad = gravityAngle.value + (extraDegrees * PI / 180.0).toFloat()
            val opposite = rad + PI.toFloat()
            base.copy(
                primary = base.primary.copy(
                    x = LIGHT_REF_X + cos(rad),
                    y = LIGHT_REF_Y + sin(rad),
                ),
                secondary = base.secondary.copy(
                    x = LIGHT_REF_X + cos(opposite),
                    y = LIGHT_REF_Y + sin(opposite),
                ),
            )
        }
    }
}
