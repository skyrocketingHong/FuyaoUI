package ing.fuyaoskyrocket.ui.diagnostics

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Typeface
import android.os.Bundle
import android.os.PersistableBundle
import android.widget.ScrollView
import android.widget.TextView

/** The dialog runs outside the failed process, with no app navigation or network access. */
class ReportActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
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
        val inset = (20 * resources.displayMetrics.density).toInt()
        val builder = AlertDialog.Builder(this)
        val text = TextView(builder.context).apply {
            setPadding(inset, inset / 2, inset, inset / 2)
            typeface = Typeface.MONOSPACE
            textSize = 12f
            setTextIsSelectable(true)
            this.text = trace
        }
        val scroll = ScrollView(this).apply { addView(text) }
        val dialog = builder
            .setTitle(R.string.fuyao_debug_failure)
            .setView(scroll)
            .setPositiveButton(android.R.string.ok, null)
            .setNeutralButton(android.R.string.copy, null)
            .setOnDismissListener { finishAndRemoveTask() }
            .show()
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            val clip = ClipData.newPlainText("Debug", trace)
            clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
            getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
        }
        report = trace
        if (state == null) file.delete()
    }

    private var report: String? = null
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("trace", report)
        super.onSaveInstanceState(outState)
    }
}
