package ing.fuyaoskyrocket.ui.legacy

import android.graphics.Outline as AndroidOutline
import android.graphics.Rect
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/** Android View backgrounds apply these insets automatically; Compose draw modifiers do not. */
@Composable
internal fun rememberLegacyContentPadding(drawable: Drawable): PaddingValues {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val padding = remember(drawable, direction) {
        drawable.setLayoutDirection(if (direction == LayoutDirection.Rtl) android.view.View.LAYOUT_DIRECTION_RTL else android.view.View.LAYOUT_DIRECTION_LTR)
        Rect().also { drawable.getPadding(it) }
    }
    return with(density) { PaddingValues.Absolute(padding.left.toDp(), padding.top.toDp(), padding.right.toDp(), padding.bottom.toDp()) }
}

internal enum class LegacyFrameFace { ContentRect, RoundOutline, ArtworkEdges }

/** Preserve the versioned frame/shadow, then bound and paint its content area independently. */
@Composable
internal fun LegacyDialogSurface(
    frame: Drawable,
    color: Color,
    modifier: Modifier = Modifier,
    face: LegacyFrameFace = LegacyFrameFace.ContentRect,
    content: @Composable ColumnScope.() -> Unit,
) {
    val padding = rememberLegacyContentPadding(frame)
    val contour = when (face) {
        LegacyFrameFace.ContentRect -> Modifier
        LegacyFrameFace.RoundOutline -> Modifier.clip(remember(frame, padding) { FrameContentShape(frame, padding) })
        LegacyFrameFace.ArtworkEdges -> {
            val density = LocalDensity.current
            val direction = LocalLayoutDirection.current
            val guard = remember(frame, density.density, direction) {
                readNinePatchFaceInsets(frame, (density.density * 160f).roundToInt())
            }
            if (guard == FaceInsets.None) Modifier else Modifier.drawWithContent {
                val right = size.width - guard.right
                val bottom = size.height - guard.bottom
                if (right > guard.left && bottom > guard.top) {
                    clipRect(guard.left.toFloat(), guard.top.toFloat(), right, bottom) { this@drawWithContent.drawContent() }
                } else {
                    // A constrained window can be smaller than its unscaled frame caps.
                    drawContent()
                }
            }
        }
    }
    Box(modifier.legacyBackground(frame).padding(padding)) {
        Column(Modifier.fillMaxWidth().clipToBounds().then(contour).background(color.copy(alpha = 1f)), content = content)
    }
}

/** The 9-patch outline is in outer-frame pixels; the solid fill is drawn after content padding. */
private class FrameContentShape(private val frame: Drawable, private val padding: PaddingValues) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val left = padding.calculateLeftPadding(layoutDirection).roundToPx()
        val right = padding.calculateRightPadding(layoutDirection).roundToPx()
        val top = padding.calculateTopPadding().roundToPx()
        val bottom = padding.calculateBottomPadding().roundToPx()
        val previousBounds = frame.copyBounds()
        val outline = AndroidOutline()
        try {
            frame.setBounds(0, 0, left + size.width.roundToInt() + right, top + size.height.roundToInt() + bottom)
            frame.getOutline(outline)
        } finally {
            frame.bounds = previousBounds
        }
        val bounds = Rect()
        if (outline.getRect(bounds)) {
            val outer = ComposeRect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat())
            legacyContentRoundRect(outer, outline.radius, Offset(left.toFloat(), top.toFloat()))?.let {
                return@with Outline.Rounded(it)
            }
        }
        Outline.Rectangle(ComposeRect(Offset.Zero, size))
    }
}

internal fun legacyContentRoundRect(outer: ComposeRect, radius: Float, contentOrigin: Offset): RoundRect? {
    if (outer.isEmpty || radius <= 0f) return null
    return RoundRect(outer.translate(-contentOrigin), CornerRadius(radius))
}
