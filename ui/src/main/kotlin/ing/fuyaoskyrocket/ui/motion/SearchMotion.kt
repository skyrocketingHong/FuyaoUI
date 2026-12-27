// Adapted from FuyaoLocale 7723e41.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInputModeManager
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.AppControlFamily
import ing.fuyaoskyrocket.ui.CornerGeometry
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

val LocalHomeSearchTransition = compositionLocalOf<HomeSearchTransition?> { null }

enum class HomeSearchPart { Button, Field, Heading, Close }

internal class SearchEndpoint(val layer: GraphicsLayer) {
    var bounds: Rect? = null
    var attached = false
    var recorded = false
}

class HomeSearchTransition internal constructor(
    internal val button: SearchEndpoint,
    internal val field: SearchEndpoint,
    internal val heading: SearchEndpoint,
    internal val close: SearchEndpoint,
) {
    internal val buttonFocus = FocusRequester()
    private val shellPath = Path()
    internal var request by mutableStateOf<Boolean?>(null)
        private set
    internal var progress by mutableFloatStateOf(0f)
    internal var origin = Offset.Zero

    fun start(open: Boolean) {
        if (request == open) return
        val from = if (open) button else field
        if (request == null) progress = if (open) 0f else 1f
        if (!from.attached || !from.recorded || from.bounds == null) {
            finish()
            return
        }
        // A closing search may return to a scrolled list. Require a new real
        // destination frame before using coordinates from the previous opening.
        if (request == null) {
            (if (open) field else button).recorded = false
            (if (open) close else heading).recorded = false
        }
        request = open
    }

    fun finish() {
        request = null
    }

    internal fun draw(scope: DrawScope, surface: Color, spatial: Boolean, buttonRadius: Float, fieldRadius: Float) = with(scope) {
        val opening = request ?: return@with
        val from = if (opening) button else field
        val to = if (opening) field else button
        val t = progress.coerceIn(0f, 1f)
        val headingAlpha = if (spatial) (1f - t / .30f).coerceIn(0f, 1f) else 1f - t
        val closeAlpha = if (spatial) ((t - .50f) / .50f).coerceIn(0f, 1f) else t
        if (heading.recorded) heading.bounds?.let { drawEndpoint(heading, it.translate(-origin), headingAlpha) }
        if (close.recorded) close.bounds?.let {
            val direction = if (layoutDirection == LayoutDirection.Rtl) 1 else -1
            val slide = if (spatial) direction * 8.dp.toPx() * (1f - closeAlpha) else 0f
            drawEndpoint(close, it.translate(-origin + Offset(slide, 0f)), closeAlpha)
        }
        if (!to.recorded || to.bounds == null) {
            from.bounds?.let { drawEndpoint(from, it.translate(-origin), 1f) }
            return@with
        }
        val a = button.bounds?.translate(-origin) ?: return@with
        val b = field.bounds?.translate(-origin) ?: return@with
        if (!spatial) {
            drawEndpoint(button, a, 1f - t)
            drawEndpoint(field, b, t)
            return@with
        }
        if (t == 0f || t == 1f) {
            if (t == 0f) drawEndpoint(button, a, 1f) else drawEndpoint(field, b, 1f)
            return@with
        }
        val bounds = lerp(a, b, t)
        val shellAlpha = minOf(t / .25f, (1f - t) / .2f, 1f)
        val startRadius = buttonRadius.coerceAtMost(a.size.minDimension / 2f)
        val endRadius = fieldRadius.coerceAtMost(b.size.minDimension / 2f)
        val radius = androidx.compose.ui.util.lerp(startRadius, endRadius, t).coerceAtMost(bounds.size.minDimension / 2f)
        shellPath.reset()
        shellPath.addRoundRect(RoundRect(bounds, CornerRadius(radius)))
        drawPath(shellPath, surface, alpha = shellAlpha)
        val buttonSize = Size(a.width * bounds.height / a.height, bounds.height)
        val iconBounds = Rect(bounds.center - Offset(buttonSize.width / 2, buttonSize.height / 2), buttonSize)
        clipPath(shellPath) {
            drawEndpoint(button, iconBounds, (1f - t / .30f).coerceIn(0f, 1f))
            drawEndpoint(field, bounds, ((t - .50f) / .50f).coerceIn(0f, 1f))
        }
    }

    private fun DrawScope.drawEndpoint(endpoint: SearchEndpoint, bounds: Rect, opacity: Float) {
        val layer = endpoint.layer
        if (opacity <= 0f || layer.size.width <= 0 || layer.size.height <= 0) return
        layer.alpha = opacity
        withTransform({
            translate(bounds.left, bounds.top)
            scale(bounds.width / layer.size.width, bounds.height / layer.size.height, Offset.Zero)
        }) { drawLayer(layer) }
    }
}

fun Modifier.homeSearchEndpoint(part: HomeSearchPart): Modifier = composed {
    val motion = LocalHomeSearchTransition.current ?: return@composed this
    val endpoint = when (part) {
        HomeSearchPart.Button -> motion.button
        HomeSearchPart.Field -> motion.field
        HomeSearchPart.Heading -> motion.heading
        HomeSearchPart.Close -> motion.close
    }
    DisposableEffect(endpoint) { onDispose { endpoint.attached = false } }
    this.then(if (part == HomeSearchPart.Button) Modifier.focusRequester(motion.buttonFocus) else Modifier)
        .onGloballyPositioned { coordinates ->
            val visible = coordinates.boundsInRoot()
            endpoint.attached = !visible.isEmpty &&
                abs(visible.width - coordinates.size.width) < 1f &&
                abs(visible.height - coordinates.size.height) < 1f
            if (endpoint.attached) {
                endpoint.bounds = Rect(coordinates.positionInRoot(), Size(
                    coordinates.size.width.toFloat(), coordinates.size.height.toFloat(),
                ))
            }
        }
        .drawWithContent {
            endpoint.layer.record { this@drawWithContent.drawContent() }
            endpoint.recorded = endpoint.attached
            if (motion.request == null || !endpoint.attached) {
                endpoint.layer.alpha = 1f
                drawLayer(endpoint.layer)
            }
        }
}

@Composable
fun HomeSearchTransitionHost(active: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val button = rememberGraphicsLayer()
    val field = rememberGraphicsLayer()
    val heading = rememberGraphicsLayer()
    val close = rememberGraphicsLayer()
    val motion = remember(button, field, heading, close) {
        HomeSearchTransition(SearchEndpoint(button), SearchEndpoint(field), SearchEndpoint(heading), SearchEndpoint(close))
    }
    val configuration = LocalConfiguration.current
    val width = configuration.screenWidthDp
    val height = configuration.screenHeightDp
    val keyboard = LocalInputModeManager.current.inputMode == InputMode.Keyboard
    val spatial = LocalAppMotionEnabled.current
    val surface = AppUiTheme.palette.surface
    val shapes = AppUiTheme.shapes
    val controls = AppUiTheme.policy.controls
    val density = androidx.compose.ui.platform.LocalDensity.current
    val mochi = controls == AppControlFamily.Mochi
    val buttonRadius = if (controls == AppControlFamily.Miuix) {
        with(density) { top.yukonga.miuix.kmp.basic.IconButtonDefaults.CornerRadius.toPx() }
    } else if (mochi || controls == AppControlFamily.Material2 || controls == AppControlFamily.Material3) {
        if (shapes.button.geometry == CornerGeometry.Capsule) Float.POSITIVE_INFINITY
        else with(density) { shapes.button.radius.toPx() }
    } else 0f
    // The miuix InputField and the Material 3 toolbar use CircleShape. M2 uses its input token.
    val fieldRadius = if (mochi) Float.POSITIVE_INFINITY else when (controls) {
        AppControlFamily.Miuix, AppControlFamily.Material3 -> Float.POSITIVE_INFINITY
        AppControlFamily.Material2 -> if (shapes.input.geometry == CornerGeometry.Capsule) Float.POSITIVE_INFINITY
            else with(density) { shapes.input.radius.toPx() }
        else -> 0f
    }
    val request = motion.request
    DisposableEffect(width, height, active, spatial) {
        onDispose { motion.finish() }
    }
    LaunchedEffect(request) {
        val open = request ?: return@LaunchedEffect
        val destination = if (open) motion.field else motion.button
        // The fixed top bar is published by the pager in a SideEffect; it
        // can be measured one frame after the body changes.
        repeat(3) { if (!destination.attached || !destination.recorded) withFrameNanos { } }
        if (destination.attached && destination.recorded) {
            if (!open) motion.buttonFocus.requestFocus()
            if (!spatial) {
                motion.finish()
                return@LaunchedEffect
            }
            val duration = when {
                keyboard -> 120
                width >= 600 -> 200
                else -> 300
            }
            val end = if (open) 1f else 0f
            animate(motion.progress, end, animationSpec = tween(
                (duration * abs(end - motion.progress)).roundToInt().coerceAtLeast(1),
                easing = CubicBezierEasing(.42f, 0f, .58f, 1f),
            )) { value, _ -> motion.progress = value }
        }
        motion.finish()
    }
    Box(modifier.fillMaxSize().onGloballyPositioned { motion.origin = it.positionInRoot() }
        .drawWithContent {
            drawContent()
            if (active) motion.draw(this, surface, spatial, buttonRadius, fieldRadius)
        }) {
        CompositionLocalProvider(LocalHomeSearchTransition provides if (active) motion else null, content = content)
    }
}
