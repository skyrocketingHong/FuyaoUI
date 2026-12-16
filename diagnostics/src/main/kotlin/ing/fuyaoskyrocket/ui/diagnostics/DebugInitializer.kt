package ing.fuyaoskyrocket.ui.diagnostics

import android.app.Activity
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.AtomicFile
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/** Registered only through the two debug configurations. No provider data is exposed. */
class DebugInitializer : ContentProvider() {
    override fun onCreate(): Boolean {
        val app = context?.applicationContext as? Application ?: return false
        if (app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return false
        val observer = DebugWindows(app)
        app.registerActivityLifecycleCallbacks(observer)
        Thread.setDefaultUncaughtExceptionHandler(observer)
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}

internal fun Context.pendingReport() = AtomicFile(File(noBackupFilesDir, "fuyao-debug-trace.txt"))

private class DebugWindows(private val app: Application) :
    Application.ActivityLifecycleCallbacks, Thread.UncaughtExceptionHandler {
    private val previous = Thread.getDefaultUncaughtExceptionHandler()
    private val reporting = AtomicBoolean()
    private val badges = mutableMapOf<Activity, DebugBadge>()
    @Volatile private var visible = 0
    private var checked = false

    override fun onActivityCreated(activity: Activity, state: Bundle?) {
        val view = activity.window.decorView
        val badge = DebugBadge(view)
        badges[activity] = badge
        view.overlay.add(badge)
        view.addOnLayoutChangeListener(badge)
    }

    override fun onActivityDestroyed(activity: Activity) {
        val badge = badges.remove(activity) ?: return
        val view = activity.window.decorView
        view.removeOnLayoutChangeListener(badge)
        view.overlay.remove(badge)
    }

    override fun onActivityStarted(activity: Activity) { visible++ }
    override fun onActivityStopped(activity: Activity) { visible-- }
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}

    override fun onActivityResumed(activity: Activity) {
        if (checked) return
        checked = true
        // Android may have denied a background launch at the time of failure.
        if (app.pendingReport().baseFile.isFile) showReport()
    }

    private fun showReport() {
        runCatching {
            app.startActivity(Intent(app, ReportActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
    }

    override fun uncaughtException(thread: Thread, error: Throwable) {
        try {
            if (reporting.compareAndSet(false, true)) {
                runCatching {
                    val report = app.pendingReport()
                    val data = diagnosticText(app, error).toByteArray()
                    val output = report.startWrite()
                    try {
                        output.write(data)
                        report.finishWrite(output)
                    } catch (failure: Throwable) {
                        report.failWrite(output)
                        throw failure
                    }
                    if (visible > 0) showReport()
                }
            }
        } finally {
            previous?.uncaughtException(thread, error)
        }
    }
}

// Never persist exception messages, URI values, thread names, input or recognition text.
internal fun diagnosticText(context: Context, error: Throwable) = buildString {
    appendLine(context.packageName)
    appendLine("${context.packageManager.getPackageInfo(context.packageName, 0).versionName} · API ${Build.VERSION.SDK_INT}")
    var cause: Throwable? = error
    repeat(6) {
        val item = cause ?: return@buildString
        appendLine()
        appendLine(item.javaClass.name.take(220))
        for (frame in item.stackTrace.take(40)) {
            if (length > 15_500) return@buildString
            appendLine("  ${frame.className.take(180)}.${frame.methodName.take(100)}:${frame.lineNumber}")
        }
        cause = item.cause
    }
}
