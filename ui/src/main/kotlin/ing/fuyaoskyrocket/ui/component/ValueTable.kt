package ing.fuyaoskyrocket.ui.component

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.R

/** A formatted fact. The host owns units, conversions, rounding and source color spaces. */
data class ValueItem(val label: String, val value: String?, val fullWidth: Boolean = false)

/** Short tables share the surrounding page's viewport, never a nested scrolling column. */
@Composable
fun FuyaoValueTable(
    items: List<ValueItem>, modifier: Modifier = Modifier, header: (@Composable () -> Unit)? = null,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val pair = maxWidth >= 320.dp * scale
        val compact = maxWidth < 248.dp * scale
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            header?.invoke()
            var i = 0
            while (i < items.size) {
                val first = items[i++]
                if (pair && !first.fullWidth && items.getOrNull(i)?.fullWidth == false) {
                    val second = items[i++]
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ValueCell(first, true, Modifier.weight(1f).fillMaxHeight())
                        ValueCell(second, true, Modifier.weight(1f).fillMaxHeight())
                    }
                } else ValueCell(first, compact || first.fullWidth, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ValueCell(item: ValueItem, stacked: Boolean, modifier: Modifier) {
    val palette = AppUiTheme.palette
    val typography = AppUiTheme.textStyles
    val shape = AppUiTheme.shapes.row.roundedShape()
    val context = LocalContext.current
    val copyLabel = stringResource(R.string.fuyao_copy_value, item.label)
    val copy: () -> Unit = {
        item.value?.let { value ->
            context.getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText(item.label, value))
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, R.string.fuyao_value_copied, Toast.LENGTH_SHORT).show()
        }
    }
    val latest by rememberUpdatedState(copy)
    val gesture = if (item.value.isNullOrEmpty()) Modifier else Modifier
        .semantics(mergeDescendants = true) { onLongClick(copyLabel) { latest(); true } }
        .pointerInput(item.label) { detectTapGestures(onLongPress = { latest() }) }
    val frame = modifier.heightIn(min = 48.dp).clip(shape).background(palette.quietContainer)
        .then(gesture).padding(horizontal = 12.dp, vertical = 10.dp)
    val value = item.value ?: "—"
    val face = typography.metadata.copy(fontFamily = FontFamily.Monospace)
    if (stacked) {
        Column(frame, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FuyaoText(item.label, style = typography.label, color = palette.muted)
            FuyaoText(value, style = face, color = palette.quietContent)
        }
    } else {
        Row(frame, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FuyaoText(item.label, Modifier.weight(.4f), style = typography.label, color = palette.muted)
            FuyaoText(value, Modifier.weight(.6f), style = face, color = palette.quietContent)
        }
    }
}

/** Only formatted text participates in the sheet's blur. No source bitmap is accepted. */
@Composable
fun FuyaoValueSheet(
    visible: Boolean, onDismiss: () -> Unit, title: String, items: List<ValueItem>,
) {
    val inset = AppUiTheme.spacing.contentInset
    FuyaoScrollableSheet(visible, onDismiss, title, titleInset = inset + 12.dp) { padding ->
        val scroll = rememberScrollState()
        Column(Modifier.fillMaxWidth().FuyaoScrollEdge(padding.calculateTopPadding(), scroll)
            .verticalScroll(scroll, overscrollEffect = pageOverscrollEffect()).padding(padding)
            .padding(horizontal = inset, vertical = 8.dp)) {
            FuyaoValueTable(items)
        }
    }
}

@Composable
fun FuyaoColorSample(color: Color?, title: String, subtitle: String, modifier: Modifier = Modifier) {
    val shape = AppUiTheme.shapes.row.roundedShape()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(56.dp).clip(shape).background(color ?: AppUiTheme.palette.quietContainer)
            .border(1.dp, AppUiTheme.palette.divider, shape))
        Column(Modifier.weight(1f)) {
            if (title.isNotBlank()) FuyaoText(title, style = AppUiTheme.textStyles.itemTitle)
            if (subtitle.isNotBlank()) FuyaoText(subtitle, style = AppUiTheme.textStyles.metadata,
                color = AppUiTheme.palette.muted)
        }
    }
}
