package ing.fuyaoskyrocket.ui.component

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.os.Build
import android.view.View
import androidx.core.view.drawToBitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.delete.*
import kotlinx.coroutines.*
import kotlin.math.*

// One pixel of tolerance for rounded image placement at the window edge.
internal fun Rect.fitsPreview(viewport: IntSize): Boolean =
    viewport.width > 0 && viewport.height > 0 && width >= 1f && height >= 1f &&
        left >= -1f && top >= -1f && right <= viewport.width + 1f && bottom <= viewport.height + 1f

internal class ExitRow {
    var origin = Offset.Zero
    var size = IntSize.Zero
    var control: Offset? = null
    var capture: (suspend () -> Bitmap)? = null
    var focused = false
    val focus = FocusRequester()
}

private class Departure(val id: Any, val index: Int, val origin: Offset, val image: ExitImage,
    val positions: Map<Any, Float>, val hadFocus: Boolean, val native: Boolean,
    val preview: Rect? = null) {
    val time = Animatable(0f)
    val stride = positions.values.filter { it > origin.y }.minOrNull()?.minus(origin.y) ?: image.height.toFloat()
    var playing by mutableStateOf(false)
    var job: Job? = null
}

/** One owner per scroll viewport. Capture only an explicit single delete, before the host mutation.
 * Membership, not a composition disposal, confirms deletion and cancels the picture on undo. */
class DeleteEffects internal constructor(private val scope: CoroutineScope, private val view: View) : NestedScrollConnection {
    internal val rows = mutableMapOf<Any, ExitRow>()
    private var origin = Offset.Zero
    private var viewport = IntSize.Zero
    private var scroll by mutableFloatStateOf(0f)
    internal var enabled = true
    internal var rtl = false
    internal var dark = false
    internal var accent = 0
    internal var options = DeleteMotion()
    private var keys = emptyList<Any>()
    private val exits = mutableStateListOf<Departure>()

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (exits.isNotEmpty()) scroll += consumed.y
        return Offset.Zero
    }

    fun capture(id: Any, category: Color = Color.Unspecified, brand: Color = Color.Unspecified) =
        start(id, category, brand, null, false)

    internal fun place(position: Offset, size: IntSize) {
        if (position != origin || size != viewport) {
            exits.filter { it.preview != null }.forEach { cancel(it.id) }
            origin = position
            viewport = size
        }
    }

    /**
     * Close one visible preview without deleting its underlying media. Provide an independent
     * SDR copy of only the displayed pixels, with no private controls, HDR layer or video.
     * Keep the viewport mounted and remove [id] from its keys when the session closes.
     */
    fun capturePreview(id: Any, boundsInWindow: Rect, snapshot: () -> Bitmap?) {
        if (!enabled || options.exit == Exit.Off || !ValueAnimator.areAnimatorsEnabled() ||
            !view.isAttachedToWindow || id !in keys) return
        val bounds = boundsInWindow.translate(-origin)
        if (!bounds.fitsPreview(viewport)) return
        try {
            val bitmap = snapshot() ?: return
            if (bitmap.isRecycled || bitmap.config != Bitmap.Config.ARGB_8888 ||
                bitmap.width.toLong() * bitmap.height > 4_000_000L ||
                bitmap.colorSpace?.isWideGamut == true || (Build.VERSION.SDK_INT >= 34 && bitmap.hasGainmap())) return
            cancel(id)
            if (exits.size >= 6) cancel(exits.first().id)
            val effect = options.resolve(view.isHardwareAccelerated, false, exits.size)
            val image = ExitImage(bitmap.width, bitmap.height,
                Offset(bitmap.width * (if (rtl) .1f else .9f), bitmap.height * .5f),
                options.copy(exit = effect), dark, accent, accent, view.context.getColor(R.color.fuyao_delete_brand))
            val item = Departure(id, -1, bounds.topLeft, image, emptyMap(), false, true, bounds)
            // Keep the first frame available immediately. Build meshes outside the click handler.
            image.preparePreview(bitmap)
            enqueue(item)
            scope.launch {
                if (item in exits) attach(item, bitmap)
            }
        } catch (_: RuntimeException) { cancel(id) }
        catch (_: OutOfMemoryError) { cancel(id) }
    }

    private fun attach(item: Departure, bitmap: Bitmap) {
        try { item.image.attach(bitmap) }
        catch (_: RuntimeException) { item.image.fallback() }
        catch (_: OutOfMemoryError) { item.image.fallback() }
    }

    private fun enqueue(item: Departure) {
        exits.add(item)
        item.job = scope.launch { delay(5000); exits.remove(item) }
    }

    /** Verify the bound identity immediately before capture. Native grids own placement. */
    fun captureView(id: Any, child: View, privateContent: Boolean) {
        if (!child.isAttachedToWindow || !child.isLaidOut) return
        start(id, Color.Unspecified, Color.Unspecified, child, privateContent)
    }

    fun scrollByPixels(dy: Int) { if (exits.isNotEmpty()) scroll -= dy }

    private fun start(id: Any, category: Color, brand: Color, child: View?, privateContent: Boolean) {
        val row = rows[id] ?: return
        val index = keys.indexOf(id)
        if (index < 0 || row.size.width <= 0 || row.size.height <= 0 || options.exit == Exit.Off ||
            !ValueAnimator.areAnimatorsEnabled()) return
        cancel(id)
        if (exits.size >= 6) cancel(exits.first().id)
        if (child != null) {
            val pos = IntArray(2)
            child.getLocationInWindow(pos)
            row.origin = Offset(pos[0].toFloat(), pos[1].toFloat())
        }
        if (exits.isEmpty()) scroll = 0f
        val mode = if (privateContent || child == null && row.capture == null) Exit.Fade else options.resolve(view.isHardwareAccelerated, !enabled, exits.size)
        val start = row.origin - origin - Offset(0f, scroll)
        val image = ExitImage(row.size.width, row.size.height, row.control ?: Offset(
            row.size.width * (if (rtl) .1f else .9f), row.size.height * .5f),
            options.copy(exit = mode), dark, accent, category.takeOrElse { Color(accent) }.toArgb(),
            brand.takeOrElse { Color(view.context.getColor(R.color.fuyao_delete_brand)) }.toArgb())
        val item = Departure(id, index, start, image, rows.mapValues { it.value.origin.y - origin.y - scroll }, row.focused, child != null)
        enqueue(item)
        // Start the platform readback before the row can be recycled. Never await it in the action.
        val snapshot: (suspend () -> Bitmap)? = when {
            privateContent -> null
            child != null -> suspend { child.drawToBitmap() }
            else -> row.capture
        }
        if (snapshot == null || image.width.toLong() * image.height > 4_000_000L) image.fallback()
        else {
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    val bitmap = snapshot()
                    if (item in exits) {
                        // Avoid constructing meshes and shaders inside the input callback.
                        yield()
                        if (item in exits) attach(item, bitmap)
                    }
                } catch (failure: CancellationException) { throw failure }
                catch (_: RuntimeException) { image.fallback() }
                catch (_: OutOfMemoryError) { image.fallback() }
            }
        }
    }

    /** Avoid running a host placement animation while a removal is pending or playing. */
    val removing: Boolean get() = exits.isNotEmpty()

    fun cancel(id: Any) {
        exits.firstOrNull { it.id == id }?.let { it.job?.cancel(); exits.remove(it) }
    }

    @Suppress("DEPRECATION")
    internal fun sync(ids: List<Any>) {
        keys = ids
        if (exits.isEmpty()) return
        exits.toList().forEach { item ->
            if (options.exit == Exit.Off || !ValueAnimator.areAnimatorsEnabled() ||
                (item.preview != null && !enabled) || (item.playing && item.id in ids)) {
                cancel(item.id)
            } else if (!item.playing && item.id !in ids) {
                item.playing = true
                item.job?.cancel()
                item.job = scope.launch {
                    try {
                        if (item.preview == null) {
                            view.announceForAccessibility(view.context.getString(R.string.fuyao_delete_announcement))
                        }
                        if (item.hadFocus && ids.isNotEmpty()) {
                            val next = ids[item.index.coerceAtMost(ids.lastIndex)]
                            launch {
                                withFrameNanos { }
                                rows[next]?.let { runCatching { it.focus.requestFocus() } }
                            }
                        }
                        val millis = item.image.exit.millis
                        item.time.animateTo(millis / 1000f, tween(millis, easing = LinearEasing))
                    } finally { exits.remove(item) }
                }
            }
        }
    }

    internal fun draw(canvas: android.graphics.Canvas, width: Float, height: Float) {
        for (item in exits) if (item.playing) {
            val x = item.origin.x
            val y = item.origin.y + if (item.preview == null) scroll else 0f
            val scaleX = item.preview?.let { it.width / item.image.width } ?: 1f
            val scaleY = item.preview?.let { it.height / item.image.height } ?: 1f
            val save = canvas.save()
            try {
                canvas.translate(x, y)
                if (item.preview != null) canvas.scale(scaleX, scaleY)
                item.image.draw(canvas, item.time.value, (width / 2 - x) / scaleX,
                    (height / 2 - y) / scaleY, (height - y) / scaleY)
            } finally { canvas.restoreToCount(save) }
        }
    }

    internal fun apply(id: Any, layer: GraphicsLayerScope, heat: HeatWarp) {
        var offset = 0f
        var angle = 0f
        var scale = 1f
        var warp = 0f
        var clock = 0f
        for (item in exits) if (item.playing) {
            val image = item.image
            val t = item.time.value
            val before = item.positions[id]
            if (before != null) {
                val distance = before - item.origin.y
                val d = sign(distance) * max(1f, abs(distance) / image.height)
                if (!item.native && distance > 0f && image.exit != Exit.Fade) {
                    offset += item.stride * (1 - gapProgress(t, image.exit.close))
                }
                val force = image.reaction(t, d)
                offset += force.y
                angle += force.turn
                scale *= force.scale
                warp += force.warp
                clock = t
            } else if (!item.native && image.exit != Exit.Fade) {
                val p = gapProgress(t, image.exit.close)
                offset += 60f * image.k * (1 - p)
                layer.alpha = (p / .4f).coerceIn(0f, 1f)
            }
        }
        layer.translationY = offset
        layer.rotationZ = angle
        layer.scaleX = scale
        layer.scaleY = scale
        layer.renderEffect = heat.effect(clock, warp)
    }

    internal fun light(canvas: android.graphics.Canvas, id: Any, width: Float, height: Float) {
        for (item in exits) if (item.playing && item.image.exit.fire) {
            val y = item.positions[id] ?: continue
            item.image.light(canvas, item.time.value, (y - item.origin.y) / item.image.height, width, height)
        }
    }
}

@Composable
fun rememberDeleteEffects(keys: List<Any>): DeleteEffects {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val state = remember(scope, view) { DeleteEffects(scope, view) }
    val options = LocalDeleteMotion.current
    val motion = LocalAppMotionEnabled.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dark = LocalAppearance.current.mode.isDark()
    val accent = AppUiTheme.palette.accent.toArgb()
    SideEffect {
        state.options = options
        state.enabled = motion
        state.rtl = rtl
        state.dark = dark
        state.accent = accent
        state.sync(keys)
    }
    return state
}

fun Modifier.deleteViewport(state: DeleteEffects): Modifier = nestedScroll(state)
    .onGloballyPositioned { state.place(it.positionInWindow(), it.size) }
    .drawWithContent {
        drawContent()
        clipRect { state.draw(drawContext.canvas.nativeCanvas, size.width, size.height) }
    }

/** Put outside the background and shape. Private rows never allocate a recording layer. */
fun Modifier.deleteRow(state: DeleteEffects, id: Any, privateContent: Boolean = false): Modifier = composed {
    val row = remember(state, id) { ExitRow() }
    val heat = remember(row) { HeatWarp() }
    val picture = if (!privateContent && LocalDeleteMotion.current.exit != Exit.Off) rememberGraphicsLayer() else null
    DisposableEffect(state, row, picture) {
        state.rows[id] = row
        row.capture = if (picture == null) null else suspend { picture.toImageBitmap().asAndroidBitmap() }
        onDispose { state.rows.remove(id, row); row.capture = null }
    }
    this.onGloballyPositioned { row.origin = it.positionInWindow(); row.size = it.size }
        .focusRequester(row.focus).onFocusChanged { row.focused = it.hasFocus }
        .pointerInput(row) {
            awaitEachGesture { row.control = awaitFirstDown(false, PointerEventPass.Initial).position }
        }
        .graphicsLayer { state.apply(id, this, heat) }
        .drawWithContent {
            if (picture == null) drawContent()
            else {
                picture.record { this@drawWithContent.drawContent() }
                drawLayer(picture)
            }
            if (!privateContent) state.light(drawContext.canvas.nativeCanvas, id, size.width, size.height)
        }
}
