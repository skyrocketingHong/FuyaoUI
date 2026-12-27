package ing.fuyaoskyrocket.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle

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
        @Composable get() = LocalAppUiTheme.current.renderers.rowShape(AppUiTheme.shapes.row)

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
