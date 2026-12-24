package ing.fuyaoskyrocket.ui

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log

/** One launcher icon entry backed by a manifest <activity-alias>. */
data class AppIconOption(
    val id: String,
    /** Fully-qualified manifest <activity-alias> android:name. */
    val aliasName: String,
    val label: String,
    val previewRes: Int,
    val summary: String? = null,
    val isDefault: Boolean = false,
) {
    init {
        require(id.isNotBlank()) { "AppIconOption id must not be blank" }
        require(aliasName.isNotBlank() && !aliasName.startsWith(".")) {
            "AppIconOption aliasName must be fully qualified so flavor applicationIds resolve safely"
        }
    }
}

/**
 * Standard Android launcher icon switcher backed by <activity-alias> components.
 * Enables the selected alias before disabling the others so the launcher always sees
 * at least one active entry and never disables the target Activity itself.
 */
object AppIconSwitcher {

    fun componentName(context: Context, aliasName: String): ComponentName =
        ComponentName(context.packageName, aliasName)

    fun active(context: Context, options: List<AppIconOption>): AppIconOption? {
        if (options.isEmpty()) return null
        val pm = context.packageManager
        return resolveActive(options.map { it to pm.getComponentEnabledSetting(componentName(context, it.aliasName)) })
    }

    internal fun resolveActive(states: List<Pair<AppIconOption, Int>>): AppIconOption? {
        if (states.isEmpty()) return null
        states.firstOrNull { (_, state) -> state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED }
            ?.let { return it.first }
        states.firstOrNull { (option, state) ->
            option.isDefault && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        }?.let { return it.first }
        states.firstOrNull { (_, state) -> state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT }
            ?.let { return it.first }
        return states.firstOrNull { it.first.isDefault }?.first ?: states.first().first
    }

    private const val SPLASH_THEME = "ing.fuyaoskyrocket.ui.SPLASH_THEME"

    /** The launcher alias is the single binding for its adaptive icon and startup theme. */
    fun splashTheme(context: Context, option: AppIconOption): Int {
        val flags = PackageManager.GET_META_DATA or PackageManager.MATCH_DISABLED_COMPONENTS
        val info = context.packageManager.getActivityInfo(componentName(context, option.aliasName), flags)
        return info.metaData?.getInt(SPLASH_THEME) ?: 0
    }

    private fun launcher(context: Context, flags: Int = 0) = context.packageManager.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName),
        flags,
    ).firstOrNull()

    internal fun prepareLaunch(activity: Activity) {
        // Also reconcile aliases selected before the app supported per-icon splash screens.
        try {
            val info = launcher(activity, PackageManager.GET_META_DATA)?.activityInfo ?: return
            val theme = info.metaData?.getInt(SPLASH_THEME) ?: return
            if (theme == 0 || theme == info.themeResource) return
            activity.setTheme(theme)
            if (Build.VERSION.SDK_INT >= 31) activity.splashScreen.setSplashScreenTheme(theme)
        } catch (failure: RuntimeException) {
            Log.w("AppIconSwitcher", "Could not restore the launcher theme", failure)
        }
    }

    internal fun changesFor(states: Map<AppIconOption, Int>, targetId: String) =
        states.keys.filter { option ->
            val enabled = when (states.getValue(option)) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> option.isDefault
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                else -> false
            }
            enabled != (option.id == targetId)
        }.sortedByDescending { it.id == targetId }

    /** Persist the starting-window theme before the launcher can relaunch the activity. */
    fun apply(context: Context, options: List<AppIconOption>, targetId: String): Boolean {
        val target = options.firstOrNull { it.id == targetId } ?: return false
        val pm = context.packageManager
        val states = options.associateWith { pm.getComponentEnabledSetting(componentName(context, it.aliasName)) }
        val previous = resolveActive(states.toList())
        val changes = changesFor(states, targetId)
        val theme = splashTheme(context, target)
        if (Build.VERSION.SDK_INT >= 31 && theme != 0) {
            require(context is Activity) { "Changing the startup theme requires an Activity" }
            context.splashScreen.setSplashScreenTheme(theme)
        }
        if (changes.isEmpty()) return false

        val updated = mutableListOf<AppIconOption>()
        try {
            val enabled = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            val disabled = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            if (Build.VERSION.SDK_INT >= 33) {
                pm.setComponentEnabledSettings(changes.map { option ->
                    PackageManager.ComponentEnabledSetting(componentName(context, option.aliasName),
                        if (option.id == targetId) enabled else disabled, PackageManager.DONT_KILL_APP)
                })
                updated.addAll(changes)
            } else {
                // On older systems the new entry must be enabled before deactivating the old one.
                for (option in changes) {
                    pm.setComponentEnabledSetting(componentName(context, option.aliasName),
                        if (option.id == targetId) enabled else disabled, PackageManager.DONT_KILL_APP)
                    updated.add(option)
                }
            }
            check(active(context, options)?.id == targetId)
        } catch (failure: RuntimeException) {
            for (option in updated.asReversed()) {
                runCatching {
                    pm.setComponentEnabledSetting(componentName(context, option.aliasName),
                        states.getValue(option), PackageManager.DONT_KILL_APP)
                }.onFailure(failure::addSuppressed)
            }
            if (Build.VERSION.SDK_INT >= 31 && context is Activity && theme != 0) {
                runCatching {
                    context.splashScreen.setSplashScreenTheme(previous?.let { splashTheme(context, it) } ?: 0)
                }.onFailure(failure::addSuppressed)
            }
            throw failure
        }
        return true
    }

    /** Resolve the currently enabled launcher component icon, falling back to the application icon. */
    fun activeLauncherIcon(context: Context): Drawable {
        val pm = context.packageManager
        val match = runCatching { launcher(context) }.getOrNull()
        if (match != null) {
            runCatching { match.loadIcon(pm) }.getOrNull()?.let { return it }
        }
        return pm.getApplicationIcon(context.applicationInfo)
    }
}
