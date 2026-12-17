package ing.fuyaoskyrocket.ui.diagnostics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.PersistableBundle
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.*

/** A separate process owns the report. No host navigation, services or log collection. */
class ReportActivity : ComponentActivity() {
    private var report: String? = null

    override fun attachBaseContext(newBase: Context) =
        super.attachBaseContext(newBase.fuyaoLanguageContext())

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(FLAG_SECURE)
        enableEdgeToEdge()
        val file = pendingReport()
        val trace = state?.getString("trace") ?: runCatching {
            file.openRead().bufferedReader().use { reader ->
                val buffer = CharArray(16_384)
                val size = reader.read(buffer)
                if (size > 0) buffer.concatToString(endIndex = size) else null
            }
        }.getOrNull()
        if (trace.isNullOrBlank()) {
            finish()
            return
        }
        report = trace
        // Malformed preferences must not prevent the error from being shown.
        val appearance = runCatching {
            ThemeCatalog().read(getSharedPreferences("app_theme", MODE_PRIVATE))
        }.getOrDefault(Appearance())
        setContent {
            FuyaoTheme(appearance) {
                FuyaoSystemBars(window)
                var visible by remember { mutableStateOf(true) }
                FuyaoDialog(
                    show = visible,
                    title = stringResource(R.string.fuyao_debug_failure),
                    onDismissRequest = { visible = false },
                    onDismissFinished = { finishAndRemoveTask() },
                ) {
                    val dialog = LocalView.current.parent as? DialogWindowProvider
                    DisposableEffect(dialog) {
                        dialog?.window?.addFlags(FLAG_SECURE)
                        onDispose {}
                    }
                    LaunchedEffect(Unit) { if (state == null) file.delete() }
                    TraceContent(trace, onCopy = { copyReport(trace) }, onClose = { visible = false })
                }
            }
        }
    }

    private fun copyReport(trace: String) {
        val clip = ClipData.newPlainText("Debug", trace)
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
        getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("trace", report)
        super.onSaveInstanceState(outState)
    }
}

@Composable
private fun TraceContent(trace: String, onCopy: () -> Unit, onClose: () -> Unit) {
    val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    Column(Modifier.fillMaxWidth().heightIn(max = height * .64f),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val colors = AppUiTheme.palette
        Box(Modifier.weight(1f, fill = false).fillMaxWidth()
            .background(colors.quietContainer, RoundedCornerShape(12.dp))
            .verticalScroll(rememberScrollState()).padding(14.dp)) {
            SelectionContainer {
                FuyaoText(trace, color = colors.quietContent,
                    style = AppUiTheme.textStyles.metadata.copy(fontFamily = FontFamily.Monospace))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FuyaoTonalButton(stringResource(android.R.string.copy), onCopy, Modifier.weight(1f))
            FuyaoButton(stringResource(android.R.string.ok), onClose, Modifier.weight(1f))
        }
    }
}
