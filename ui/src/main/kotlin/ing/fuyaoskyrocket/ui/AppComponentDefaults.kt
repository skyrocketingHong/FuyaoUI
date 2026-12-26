package ing.fuyaoskyrocket.ui

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.squircle.isSquircleEnabled

/**
 * Shared component metrics and text roles used by the theme-aware wrappers.
 *
 * The text roles resolve through the neutral [AppUiTheme] roles at composition
 * time; they must not be cached in top-level values because the style can
 * switch while the process is alive.
 */
object AppComponentDefaults {
    /** Reuse the row silhouette for its fill, interaction feedback and lifted shadow. */
    val rowShape: Shape
        @Composable get() {
            val token = AppUiTheme.shapes.row
            if (AppUiTheme.style == FuyaoStyle.MOCHI) return ui.feice.mochi.shape.MochiRoundedRectangle(token.radius)
            if (token.geometry != CornerGeometry.Squircle || !isSquircleEnabled()) return token.roundedShape()
            val radiusPx = with(LocalDensity.current) { token.radius.toPx() }
            return remember(radiusPx) {
                GenericShape { size, _ -> addSquircleRect(size.width, size.height, radiusPx) }
            }
        }

    val sectionCornerRadius @Composable get() = AppUiTheme.shapes.section.radius

    @Composable
    fun titleStyle(): TextStyle = AppUiTheme.textStyles.itemTitle

    @Composable
    fun sectionTitleStyle(): TextStyle = AppUiTheme.textStyles.pageTitle

    @Composable
    fun bodyStyle(): TextStyle = AppUiTheme.textStyles.body

    @Composable
    fun metadataStyle(): TextStyle = AppUiTheme.textStyles.metadata

    @Composable
    fun labelStyle(): TextStyle = AppUiTheme.textStyles.label
}
