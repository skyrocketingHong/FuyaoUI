package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import ing.fuyaoskyrocket.ui.AppComponentDefaults
import ing.fuyaoskyrocket.ui.AppUiTheme

/**
 * Theme-aware card container. The Miuix style renders the miuix squircle card and
 * Material You keeps the Material 3 card. Both delegate padding to the caller so the
 * styles lay out identically.
 */
@Composable
fun FuyaoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AppUiTheme.palette.secondarySurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    skin.renderCard(modifier, containerColor, content)
}

/**
 * Theme-aware surface. The Miuix style renders the miuix surface, and Material You
 * keeps the Material 3 surface. A null [shape] leaves each backend at its own
 * native default (the miuix squircle / MaterialTheme.shapes.medium).
 */
@Composable
fun FuyaoSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    color: Color = AppUiTheme.palette.surface,
    contentColor: Color = AppUiTheme.palette.surfaceContent,
    content: @Composable () -> Unit,
) {
    skin.renderSurface(modifier, shape, color, contentColor, content)
}

/**
 * Theme-aware rounded panel for grouping page content. Material You renders a
 * [androidx.compose.material3.Surface] with a rounded-rect shape, and the Miuix
 * style renders the native squircle card with the same radius. Each backend's
 * card provides its own content colour; children that need a specific colour
 * pass it explicitly (for example through [FuyaoText]).
 */
@Composable
fun AppPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AppComponentDefaults.sectionCornerRadius,
    color: Color = AppUiTheme.palette.secondarySurface,
    contentColor: Color = AppUiTheme.palette.surfaceContent,
    content: @Composable () -> Unit,
) {
    skin.renderAppPanel(modifier, cornerRadius, color, contentColor, content)
}

/** Finite section roles for grouped page containers (round-5 020-A). */
enum class AppSectionRole {
    /** A group of related settings/options; the workhorse settings container. */
    Group,

    /** Brand, read-only intro, or feature description — informational, never selection-coloured. */
    Info,

    /** Destructive/error-adjacent notices; reserved for real error semantics. */
    Warning,
}

/**
 * The role-scoped section container (round-5 020-A): each backend maps the role
 * to its OWN native container — Material uses its scheme containers with the
 * theme shape; miuix uses the native Card default colours and corner radius for
 * the neutral roles and its error containers for [AppSectionRole.Warning].
 * Pages stop passing palette.selected for informational containers here.
 */
@Composable
fun AppSectionSurface(
    role: AppSectionRole,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    skin.renderAppSectionSurface(role, modifier, content)
}
