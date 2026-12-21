package ing.fuyaoskyrocket.ui.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*
import ing.fuyaoskyrocket.ui.material.MaterialRadioRow

@Composable
internal fun AppIconSettings(
    options: List<AppIconOption>,
    onIconChanged: () -> Unit,
    back: () -> Unit,
) {
    val context = LocalContext.current
    var activeId by remember(context, options) {
        mutableStateOf(AppIconSwitcher.active(context, options)?.id ?: options.firstOrNull()?.id.orEmpty())
    }
    val selected = options.firstOrNull { it.id == activeId } ?: options.firstOrNull()
    SettingsPage(stringResource(R.string.fuyao_app_icon), back) {
        if (selected != null) {
            FuyaoSettingsGroup(stringResource(R.string.fuyao_app_icon_preview)) {
                AdaptiveIconPreviewRow(selected.previewRes)
            }
        }
        FuyaoSettingsGroup(stringResource(R.string.fuyao_app_icon_styles), Modifier.selectableGroup()) {
            options.forEach { option ->
                val isSelected = option.id == activeId
                val choose = {
                    if (option.id != activeId) {
                        AppIconSwitcher.apply(context, options, option.id)
                        activeId = option.id
                        onIconChanged()
                    }
                }
                val leading: @Composable () -> Unit = {
                    AdaptiveIconBadge(option.previewRes, size = 44.dp, shape = RoundedCornerShape(12.dp))
                }
                if (AppUiTheme.policy.controls == AppControlFamily.Material3) {
                    MaterialRadioRow(option.label, isSelected, choose, summary = option.summary, leading = leading)
                } else {
                    FuyaoChoiceRow(
                        title = option.label,
                        subtitle = option.summary,
                        selected = isSelected,
                        onSelect = choose,
                        leading = leading,
                        titleMaxLines = Int.MAX_VALUE,
                        subtitleMaxLines = Int.MAX_VALUE,
                    )
                }
            }
        }
        FuyaoText(
            text = stringResource(R.string.fuyao_app_icon_hint),
            modifier = Modifier.padding(horizontal = AppUiTheme.spacing.paneOuterInset + 8.dp, vertical = 6.dp),
            color = AppUiTheme.palette.muted,
            style = AppUiTheme.textStyles.metadata,
        )
    }
}

@Composable
private fun AdaptiveIconPreviewRow(iconRes: Int) {
    val palette = AppUiTheme.palette
    val hasMonochrome = rememberMonochromeAvailability(iconRes)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PreviewTile(stringResource(R.string.fuyao_app_icon_shape_rounded)) {
            AdaptiveIconBadge(iconRes, size = 60.dp, shape = RoundedCornerShape(16.dp))
        }
        PreviewTile(stringResource(R.string.fuyao_app_icon_shape_circle)) {
            AdaptiveIconBadge(iconRes, size = 60.dp, shape = CircleShape)
        }
        if (hasMonochrome) {
            PreviewTile(stringResource(R.string.fuyao_app_icon_shape_themed)) {
                MonochromeIconBadge(
                    iconRes = iconRes,
                    size = 60.dp,
                    containerColor = palette.selected,
                    tintColor = palette.accent,
                )
            }
        }
    }
}

@Composable
private fun PreviewTile(label: String, icon: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        icon()
        FuyaoText(
            text = label,
            color = AppUiTheme.palette.muted,
            style = AppUiTheme.textStyles.metadata,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AdaptiveIconBadge(iconRes: Int, size: Dp, shape: Shape) {
    val context = LocalContext.current
    val uiMode = LocalConfiguration.current.uiMode
    val bitmap = remember(context, iconRes, uiMode) {
        renderAdaptiveViewport(context, iconRes, 192)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .border(0.5.dp, AppUiTheme.palette.divider, shape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, null, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun MonochromeIconBadge(
    iconRes: Int,
    size: Dp,
    containerColor: Color,
    tintColor: Color,
) {
    val context = LocalContext.current
    val uiMode = LocalConfiguration.current.uiMode
    val tintArgb = tintColor.toArgb()
    val bitmap = remember(context, iconRes, uiMode, tintArgb) {
        renderMonochromeViewport(context, iconRes, 192, tintArgb)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(0.5.dp, AppUiTheme.palette.divider, CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, null, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun rememberMonochromeAvailability(iconRes: Int): Boolean {
    val context = LocalContext.current
    val uiMode = LocalConfiguration.current.uiMode
    return remember(context, iconRes, uiMode) {
        Build.VERSION.SDK_INT >= 33 &&
            (ContextCompat.getDrawable(context, iconRes) as? AdaptiveIconDrawable)?.monochrome != null
    }
}

/**
 * Renders the canonical central 72dp viewport of a 108dp Android adaptive icon so the
 * host can preview arbitrary launcher masks without double-clipping.
 */
private fun renderAdaptiveViewport(context: Context, resId: Int, px: Int): ImageBitmap? {
    val drawable = ContextCompat.getDrawable(context, resId)?.mutate() ?: return null
    val bitmap = createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (drawable is AdaptiveIconDrawable) {
        val inset = px / 4
        drawable.background?.let { bg ->
            bg.setBounds(-inset, -inset, px + inset, px + inset)
            bg.draw(canvas)
        }
        drawable.foreground?.let { fg ->
            fg.setBounds(-inset, -inset, px + inset, px + inset)
            fg.draw(canvas)
        }
    } else {
        drawable.setBounds(0, 0, px, px)
        drawable.draw(canvas)
    }
    return bitmap.asImageBitmap()
}

private fun renderMonochromeViewport(
    context: Context,
    resId: Int,
    px: Int,
    tintArgb: Int,
): ImageBitmap? {
    if (Build.VERSION.SDK_INT < 33) return null
    val adaptive = ContextCompat.getDrawable(context, resId)?.mutate() as? AdaptiveIconDrawable ?: return null
    val mono: Drawable = adaptive.monochrome?.mutate() ?: return null
    val bitmap = createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val inset = px / 4
    mono.colorFilter = PorterDuffColorFilter(tintArgb, PorterDuff.Mode.SRC_IN)
    mono.setBounds(-inset, -inset, px + inset, px + inset)
    mono.draw(canvas)
    return bitmap.asImageBitmap()
}
