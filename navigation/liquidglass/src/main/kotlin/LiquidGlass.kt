package ing.fuyaoskyrocket.ui.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.*
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.FuyaoIcon
import ing.fuyaoskyrocket.ui.component.FuyaoText
import kotlin.math.roundToInt

@Composable
fun rememberGlassBar(): GlassBar? {
    if (Build.VERSION.SDK_INT < 33 || !LocalView.current.isHardwareAccelerated) return null
    return remember {
        try {
            // Compile and create an effect before advertising the capability to the host.
            lensEffect(200f, 64f, false)
            val renderer: GlassBar = { state, background -> FuyaoLiquidGlassBar(state, background) }
            renderer
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: UnsupportedOperationException) {
            null
        }
    }
}

@RequiresApi(33)
private fun lensEffect(width: Float, height: Float, blur: Boolean): RenderEffect {
    val radius = height * .5f
    val lens = RuntimeShader(ROUNDED_RECT_REFRACTION_SHADER).apply {
        setFloatUniform("size", width, height)
        setFloatUniform("offset", 0f, 0f)
        setFloatUniform("cornerRadii", radius, radius, radius, radius)
        setFloatUniform("refractionHeight", radius * .65f)
        setFloatUniform("refractionAmount", -radius * .42f)
        setFloatUniform("depthEffect", .18f)
    }
    val glass = android.graphics.RenderEffect.createRuntimeShaderEffect(lens, "content")
    if (!blur) return glass.asComposeRenderEffect()
    val frost = android.graphics.RenderEffect.createBlurEffect(
        radius * .4f, radius * .4f, android.graphics.Shader.TileMode.CLAMP)
    return android.graphics.RenderEffect.createChainEffect(glass, frost).asComposeRenderEffect()
}

@Composable
private fun Modifier.dockGesture(state: NavigationItems, preview: (Float?) -> Unit): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val latest by rememberUpdatedState(state)
    val update by rememberUpdatedState(preview)
    val items = state.items
    return pointerInput(items, state.active, rtl) {
        if (!state.active) return@pointerInput
        var pending: Int? = null
        try {
            detectHorizontalDragGestures(
                onDragStart = { pending = null },
                onHorizontalDrag = { change, _ ->
                    change.consume()
                    val index = dockPosition(change.position.x, size.width.toFloat(), items.size, rtl)
                    pending = index.roundToInt()
                    update(index)
                },
                onDragEnd = {
                    val index = pending
                    pending = null
                    update(null)
                    if (index != null && latest.active && latest.items == items) {
                        val item = items[index]
                        if (item.enabled && item.id != latest.selected) latest.request(item.id)
                    }
                },
                onDragCancel = { pending = null; update(null) },
            )
        } finally {
            update(null)
        }
    }
}

@RequiresApi(33)
@Composable
fun FuyaoLiquidGlassBar(state: NavigationItems, background: DockBackground) {
    val palette = AppUiTheme.palette
    val motion = LocalAppMotionEnabled.current
    val blur = LocalAppearance.current.blur
    val density = LocalDensity.current
    val selected = state.items.indexOfFirst { it.id == state.selected }
    if (selected < 0) return
    var preview by remember(state.items, state.active) { mutableStateOf<Float?>(null) }
    val target = preview ?: selected.toFloat()
    val follow by animateFloatAsState(target,
        if (preview != null || state.page != null || !motion) snap() else spring(.88f, 480f), label = "tab")
    BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)
        .height(64.dp).clip(CircleShape)) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val effect = remember(width, height, blur) {
            if (width > 0 && height > 0) lensEffect(width.toFloat(), height.toFloat(), blur) else null
        }
        Box(Modifier.matchParentSize().then(background.modifier(effect))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .62f),
                Color.Transparent, palette.foreground.copy(alpha = .12f))), CircleShape))
        val tab = maxWidth / state.items.size
        val step = with(density) { tab.toPx() }
        Box(Modifier.offset {
            val page = state.page?.invoke()?.takeIf { it.isFinite() }?.coerceIn(0f, state.items.lastIndex.toFloat())
            val position = preview ?: page ?: follow
            IntOffset((position * step).roundToInt(), 0)
        }.width(tab)
            .fillMaxHeight().padding(4.dp).graphicsLayer {
                scaleX = if (preview != null && motion) 1.04f else 1f
            }.background(palette.accent.copy(alpha = .18f), CircleShape))
        Row(Modifier.fillMaxSize().selectableGroup().dockGesture(state) { preview = it }) {
            state.items.forEach { item ->
                key(item.id) {
                    val current = item.id == state.selected
                    val ink = when {
                        !item.enabled -> palette.muted
                        current -> palette.accent
                        else -> palette.foreground
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                            .selectable(current, state.active && item.enabled, Role.Tab) { state.request(item.id) }
                            .then(state.itemModifier(item)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        FuyaoIcon(item.icon, null, Modifier.size(24.dp), tint = ink)
                        FuyaoText(item.label, color = ink, style = AppUiTheme.textStyles.label, maxLines = 1)
                    }
                }
            }
        }
    }
}
