package ing.fuyaoskyrocket.ui

import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppIconSwitcherTest {

    private val defaultIcon = AppIconOption("default", "com.example.LauncherDefault", "Default", 1, isDefault = true)
    private val emeraldIcon = AppIconOption("emerald", "com.example.LauncherEmerald", "Emerald", 2)
    private val darkIcon = AppIconOption("obsidian", "com.example.LauncherObsidian", "Obsidian", 3)

    @Test
    fun prefersExplicitlyEnabledAlias() {
        val active = AppIconSwitcher.resolveActive(
            listOf(
                defaultIcon to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                emeraldIcon to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                darkIcon to PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            )
        )
        assertEquals("emerald", active?.id)
    }

    @Test
    fun selectsManifestDefaultWhenAllStatesAreDefault() {
        val active = AppIconSwitcher.resolveActive(
            listOf(
                emeraldIcon to PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                defaultIcon to PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                darkIcon to PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            )
        )
        assertEquals("default", active?.id)
    }

    @Test
    fun fallsBackToDefaultWhenAllDisabled() {
        val active = AppIconSwitcher.resolveActive(
            listOf(
                emeraldIcon to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                defaultIcon to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            )
        )
        assertEquals("default", active?.id)
    }

    @Test
    fun emptyListReturnsNull() {
        assertNull(AppIconSwitcher.resolveActive(emptyList()))
    }

    @Test
    fun changesOnlyAffectedAliasesAndEnablesTheNewOneFirst() {
        val initial = listOf(defaultIcon, darkIcon, emeraldIcon).associateWith {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        }
        assertEquals(emptyList<AppIconOption>(), AppIconSwitcher.changesFor(initial, defaultIcon.id))
        assertEquals(listOf(emeraldIcon, defaultIcon), AppIconSwitcher.changesFor(initial, emeraldIcon.id))
        val switched = initial + mapOf(
            defaultIcon to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            emeraldIcon to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        )
        assertEquals(listOf(defaultIcon, emeraldIcon), AppIconSwitcher.changesFor(switched, defaultIcon.id))
        assertEquals(listOf(darkIcon, emeraldIcon), AppIconSwitcher.changesFor(switched, darkIcon.id))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRelativeAliasNames() {
        AppIconOption("bad", ".LauncherDefault", "Bad", 1)
    }
}
