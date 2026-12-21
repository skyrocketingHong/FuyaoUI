package ing.fuyaoskyrocket.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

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
        val states = options.map { option ->
            option to pm.getComponentEnabledSetting(componentName(context, option.aliasName))
        }
        return resolveActive(states)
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

    /**
     * Switch the active launcher icon to [targetId].
     * Returns true when component states changed, false if already active or unknown.
     */
    fun apply(context: Context, options: List<AppIconOption>, targetId: String): Boolean {
        if (options.isEmpty()) return false
        val target = options.firstOrNull { it.id == targetId } ?: return false
        val pm = context.packageManager
        val current = active(context, options)
        val alreadySoleActive = current?.id == target.id && options.all { option ->
            val state = pm.getComponentEnabledSetting(componentName(context, option.aliasName))
            if (option.id == target.id) {
                state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (option.isDefault && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            } else {
                state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                    (!option.isDefault && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            }
        }
        if (alreadySoleActive) return false

        // Enable the target alias first so the package never exposes zero launcher entries.
        val targetComponent = componentName(context, target.aliasName)
        if (pm.getComponentEnabledSetting(targetComponent) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
        for (option in options) {
            if (option.id == target.id) continue
            val component = componentName(context, option.aliasName)
            if (pm.getComponentEnabledSetting(component) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
        return true
    }

    /** Resolve the currently enabled launcher component icon, falling back to the application icon. */
    fun activeLauncherIcon(context: Context): Drawable {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(context.packageName)
        val resolved = runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrNull()
        val match = resolved?.firstOrNull()
        if (match != null) {
            runCatching { match.loadIcon(pm) }.getOrNull()?.let { return it }
        }
        return pm.getApplicationIcon(context.applicationInfo)
    }
}
