// Ported from skyrocketingHong/FuyaoPhotos at eaf3172, ui/components/ThemeReveal.kt.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.derivedStateOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

/** The existing appearance transaction owns capture and reveal timing. */
@Stable
class ThemeRevealState internal constructor(private val layer: GraphicsLayer, initiallyVisible: Boolean) {
    private val visibility = Animatable(if (initiallyVisible) 1f else 0f)
    val acceptsInput by derivedStateOf { visibility.value >= .5f }

    private val fading by derivedStateOf { visibility.value < 1f }

    fun contentModifier(modifier: Modifier = Modifier) =
        if (fading) modifier.graphicsLayer { alpha = visibility.value } else modifier

    suspend fun fade(visible: Boolean, immediate: Boolean) {
        val target = if (visible) 1f else 0f
        if (immediate) visibility.snapTo(target)
        else visibility.animateTo(target, tween(if (visible) 150 else 90, easing = FastOutSlowInEasing))
    }

    @Composable
    fun background(target: Color, immediate: Boolean) = animateColorAsState(
        target, tween(if (immediate) 0 else 240, easing = FastOutSlowInEasing), label = "Appearance background",
    ).value

    internal var size by mutableStateOf(IntSize.Zero)
    internal var snapshot by mutableStateOf<ImageBitmap?>(null)
        private set
    internal var captureFrame by mutableStateOf<CompletableDeferred<Boolean>?>(null)
        private set
    internal val progress = Animatable(1f)
    private var generation = -1L

    suspend fun capture(generation: Long): Boolean {
        discard()
        this.generation = generation
        if (size.width == 0 || size.height == 0 ||
            size.width.toLong() * size.height > 3_000_000L) return false
        // A theme change is the only operation that needs a recording. Do not
        // put a recording layer around shared elements on ordinary navigation.
        val frame = CompletableDeferred<Boolean>()
        captureFrame = frame
        try {
            if (withTimeoutOrNull(250L) { frame.await() } != true || captureFrame !== frame) return false
            val image = layer.toImageBitmap()
            if (this.generation != generation || image.width != size.width || image.height != size.height) return false
            snapshot = image
            progress.snapTo(0f)
            return true
        } catch (cancelled: CancellationException) {
            discard(generation)
            throw cancelled
        } catch (_: RuntimeException) {
            discard(generation)
            return false
        } finally {
            if (captureFrame === frame) captureFrame = null
        }
    }

    suspend fun reveal(generation: Long) {
        try {
            if (this.generation == generation && snapshot != null) {
                withFrameNanos { }
                progress.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
            }
        } finally {
            discard(generation)
        }
    }

    fun discard(generation: Long? = null) {
        if (generation != null && generation != this.generation) return
        this.generation = -1L
        snapshot = null
        captureFrame?.complete(false)
        captureFrame = null
    }
}

/** Only use for explicitly recordable UI. Never capture media, secure content or external windows. */
@Composable
fun ThemeRevealHost(
    enabled: Boolean,
    initiallyVisible: Boolean = true,
    content: @Composable (ThemeRevealState) -> Unit,
) {
    val layer = rememberGraphicsLayer()
    val state = remember(layer) { ThemeRevealState(layer, initiallyVisible) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val visible = lifecycle.isAtLeast(Lifecycle.State.STARTED)
    LaunchedEffect(enabled, state.size, visible) {
        if (!enabled || !visible || state.snapshot?.let {
                it.width != state.size.width || it.height != state.size.height
            } == true) state.discard()
    }
    DisposableEffect(state) { onDispose { state.discard() } }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().onSizeChanged { state.size = it }.drawWithContent {
            val request = state.captureFrame
            if (request == null || !enabled || !visible) {
                drawContent()
            } else {
                if (!request.isCompleted) layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
                request.complete(true)
            }
        }) { content(state) }
        if (state.snapshot != null) Canvas(
            Modifier.fillMaxSize().clearAndSetSemantics { },
        ) {
            state.snapshot?.let { image ->
                val origin = Offset(size.width * .85f, size.height)
                val radius = hypot(size.width, size.height) * state.progress.value
                val hole = Path().apply {
                    addOval(Rect(origin.x - radius, origin.y - radius, origin.x + radius, origin.y + radius))
                }
                clipPath(hole, ClipOp.Difference) { drawImage(image) }
            }
        }
    }
}
