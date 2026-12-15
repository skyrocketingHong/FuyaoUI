package ing.fuyaoskyrocket.ui.material

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/** Keep one text layout and one semantic heading. The native scroll behavior
 * drives placement, scale, flings and snapping in both directions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsTopBar(
    title: String, back: () -> Unit, actions: (@Composable RowScope.() -> Unit)?,
    behavior: TopAppBarScrollBehavior,
) {
    val state = behavior.state
    var actionsWidth by remember { mutableIntStateOf(0) }
    val large = MaterialTheme.typography.headlineLarge.copy(
        fontWeight = FontWeight.Medium, textMotion = TextMotion.Animated,
    )
    val compact = MaterialTheme.typography.titleLarge.fontSize
    val face by LocalFontFamilyResolver.current.resolve(large.fontFamily, FontWeight.Medium)
    val pixels = with(LocalDensity.current) { large.fontSize.toPx() }
    val direction = LocalLayoutDirection.current
    // Align the first visible stroke, accounting for the typeface's side bearing.
    val bearing = remember(title, face, pixels, direction) {
        if (title.isBlank() || direction == LayoutDirection.Rtl) 0 else {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = pixels
                typeface = face as? Typeface
            }
            val bounds = Rect()
            paint.getTextBounds(title, 0, Character.charCount(title.codePointAt(0)), bounds)
            bounds.left.coerceIn(0, (pixels * .1f).roundToInt())
        }
    }
    Layout(
        modifier = Modifier.fillMaxWidth().draggable(
            state = rememberDraggableState { delta -> state.heightOffset += delta },
            orientation = Orientation.Vertical,
            onDragStopped = { speed ->
                behavior.nestedScrollConnection.onPostFling(Velocity.Zero, Velocity(0f, speed))
            },
        ),
        content = {
            TopAppBar(
                title = {}, windowInsets = WindowInsets(0),
                navigationIcon = { MaterialBackButton(back) },
                actions = { Row(Modifier.onSizeChanged { actionsWidth = it.width }) { actions?.invoke(this) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
            Text(title, Modifier.semantics { heading() }, style = large, maxLines = 2,
                color = MaterialTheme.colorScheme.onSurface, overflow = TextOverflow.Ellipsis)
        },
    ) { children, constraints ->
        val width = constraints.maxWidth
        val toolbar = children[0].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val endScale = (compact.toPx() / large.fontSize.toPx()).coerceAtMost(1f)
        val expandedStart = 32.dp.roundToPx() - bearing
        val compactStart = 76.dp.roundToPx()
        val compactSpace = width - compactStart - actionsWidth - 16.dp.roundToPx()
        // Reserve room for actions before laying out the title so line breaks
        // cannot change halfway through the gesture.
        val allowed = minOf(width - expandedStart * 2, (compactSpace / endScale).toInt()).coerceAtLeast(0)
        val text = children[1].measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = allowed))
        val barHeight = maxOf(toolbar.height, (text.height * endScale).roundToInt() + 8.dp.roundToPx())
        // The first native settings group already contributes 16 dp before its
        // heading. Balance that against the space below the 44 dp back button.
        val travel = text.height + 24.dp.roundToPx()
        state.heightOffsetLimit = -travel.toFloat()
        val fraction = state.collapsedFraction.coerceIn(0f, 1f)
        val height = barHeight + (travel * (1f - fraction)).roundToInt()
        val start = lerp(expandedStart, compactStart, 1f - (1f - fraction) * (1f - fraction))
        val top = lerp(barHeight + 17.dp.roundToPx(), (barHeight - text.height) / 2, fraction)
        val scale = lerp(1f, endScale, fraction)
        val pivot = if (layoutDirection == LayoutDirection.Rtl) 1f else 0f
        layout(width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            toolbar.placeRelative(0, (barHeight - toolbar.height) / 2)
            text.placeRelativeWithLayer(start, top) {
                transformOrigin = TransformOrigin(pivot, .5f)
                scaleX = scale
                scaleY = scale
            }
        }
    }
}
