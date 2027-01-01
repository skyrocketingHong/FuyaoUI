package ing.fuyaoskyrocket.ui.regression

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h890dp-mdpi")
class Os4Test {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun switchingStylesPreservesTheActivePageAndItsDraft() {
        var style by mutableStateOf(FuyaoStyle.MIUIX)
        var instance: Any? = null
        rule.setContent {
            FuyaoTheme(Appearance(style = style)) {
                val draft = remember { Any() }
                SideEffect { instance = draft }
                FuyaoText(AppUiTheme.style.label)
            }
        }
        val original = rule.runOnIdle { checkNotNull(instance) }
        for (next in listOf(FuyaoStyle.MIUIX_OS4, FuyaoStyle.MATERIAL_YOU, FuyaoStyle.MIUIX_OS4, FuyaoStyle.MIUIX)) {
            rule.runOnIdle { style = next }
            rule.onNodeWithText(next.label).assertIsDisplayed()
            rule.runOnIdle { check(instance === original) { "Lost draft switching to $next" } }
        }
    }

    @Test fun dialogAndSheetFinishOnceInTheHost() {
        var dialog by mutableStateOf(true)
        var sheet by mutableStateOf(false)
        var finished = 0
        rule.setContent {
            FuyaoTheme(Appearance(style = FuyaoStyle.MIUIX_OS4)) {
                FuyaoDialog(dialog, "Confirm", "Choose", "Save", { dialog = false },
                    "Cancel", { dialog = false }, { finished++ })
                FuyaoBottomSheet(sheet, { sheet = false }, title = "Panel", onDismissFinished = { finished++ }) {
                    FuyaoButton("Close", { sheet = false })
                }
            }
        }
        rule.onNodeWithText("Save").assertIsDisplayed().performClick()
        rule.runOnIdle {
            check(finished == 1)
            sheet = true
        }
        rule.onNodeWithText("Close").assertIsDisplayed().performClick()
        rule.runOnIdle { check(finished == 2) }
    }

    @Test @Config(sdk = [26])
    fun androidEightKeepsTheSelectedIdWithoutLoadingGlass() {
        rule.setContent {
            FuyaoTheme(Appearance(style = FuyaoStyle.MIUIX_OS4, mode = DisplayMode.DARK, pureBlack = true)) {
                FuyaoSettingsPage(AppUiTheme.style.label) {
                    FuyaoChoicePreference("Mode", listOf("Light", "Dark"), 1, {})
                }
            }
        }
        rule.onNodeWithText("Miuix OS4").assertIsDisplayed()
        rule.onNodeWithText("Dark").assertIsDisplayed()
    }

    @Test fun embeddedThemeDoesNotExpandToTheHeightOfAnUnboundedList() {
        rule.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FuyaoTheme(Appearance(style = FuyaoStyle.MIUIX_OS4)) {
                    FuyaoText("Local sample")
                }
                androidx.compose.foundation.text.BasicText("Next row")
            }
        }
        rule.onNodeWithText("Local sample").assertIsDisplayed()
        rule.onNodeWithText("Next row").assertIsDisplayed()
    }

    @Test fun dropdownCommitsOnce() {
        val changes = mutableListOf<Int>()
        rule.setContent {
            FuyaoTheme(Appearance(style = FuyaoStyle.MIUIX_OS4)) {
                FuyaoSettingsPage("Settings") {
                    FuyaoChoicePreference("Mode", listOf("Light", "Dark"), 0, { changes.add(it) })
                }
            }
        }
        rule.onNodeWithText("Mode").performClick()
        rule.onNodeWithText("Dark").assertIsDisplayed().performClick()
        rule.runOnIdle { check(changes == listOf(1)) }
    }

    @Test @Config(qualifiers = "en-rUS-w840dp-h890dp-mdpi")
    fun wideRailWaitsForTheHostToAcceptTheDestination() = verifyNavigation()

    @Test fun floatingBarWaitsForTheHostToAcceptTheDestination() = verifyNavigation()

    private fun verifyNavigation() {
        val icon = ImageVector.Builder("test", 24.dp, 24.dp, 24f, 24f).build()
        val pages = listOf(Destination("a", "First", icon), Destination("b", "A very long\nsecond destination", icon))
        var selected by mutableStateOf("a")
        val requests = mutableListOf<String>()
        rule.setContent {
            FuyaoTheme(Appearance(style = FuyaoStyle.MIUIX_OS4)) {
                FuyaoNavigationHost(pages, selected, { requests.add(it) }) { FuyaoText("Content") }
            }
        }
        val other = rule.onNodeWithContentDescription(pages.last().label)
        other.assertIsNotSelected().performClick()
        other.assertIsNotSelected()
        rule.runOnIdle {
            check(requests == listOf("b"))
            selected = "b"
        }
        other.assertIsSelected()
    }
}
