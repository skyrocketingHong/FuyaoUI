package ing.fuyaoskyrocket.ui.regression

import android.content.Context
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.component.*
import ing.fuyaoskyrocket.ui.motion.ThemeRevealHost
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h890dp-mdpi")
class SettingsTitleTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val clock get() = rule.mainClock
    private val store get() = rule.activity.getSharedPreferences("title-test", Context.MODE_PRIVATE)
    private val title = "Details"
    private lateinit var controller: NavHostController

    @Composable
    private fun Graph(lazy: Boolean, heading: Boolean, selectable: Boolean) {
        val nav = rememberNavController()
        SideEffect { controller = nav }
        FuyaoNavHost(nav, "start") {
            fuyaoPage("start") {
                val row: @Composable () -> Unit = {
                    Spacer(Modifier.height(360.dp))
                    FuyaoSettingsGroup("Motion") {
                        if (selectable) {
                            var picked by remember { mutableStateOf(false) }
                            FuyaoNavigationPreference(if (picked) "Chosen" else "Choose", { picked = true })
                        }
                        FuyaoNavigationPreference(title, { nav.navigate("detail") { launchSingleTop = true } })
                    }
                }
                if (lazy) {
                    FuyaoScaffold(topBar = { FuyaoTopAppBar("Preferences") }) { insets ->
                        FuyaoLazyPage(padding = insets) { item { row() } }
                    }
                } else FuyaoSettingsPage("Preferences") { row() }
            }
            fuyaoPage("detail") {
                if (heading) FuyaoSettingsPage(title, back = { nav.popBackStack() }) { FuyaoText("Body") }
                else FuyaoText("Body")
            }
        }
    }

    private fun launch(content: @Composable () -> Unit) {
        clock.autoAdvance = false
        rule.setContent(content)
        repeat(4) { clock.advanceTimeByFrame() }
        rule.waitForIdle()
    }

    private fun host(
        style: FuyaoStyle = FuyaoStyle.MATERIAL_YOU,
        wrapped: Boolean = true,
        lazy: Boolean = false,
        motion: Boolean = true,
        heading: Boolean = true,
        selectable: Boolean = false,
        back: BackAnimation = BackAnimation.Miuix,
    ) {
        launch {
            FuyaoTheme(Appearance(style = style, motion = motion, backAnimation = back, blur = true, toolbarGlass = false)) {
                if (wrapped) FuyaoThemeReveal { Graph(lazy, heading, selectable) } else Graph(lazy, heading, selectable)
            }
        }
    }

    private fun sample(label: String, phase: String, heading: Boolean): Offset {
        rule.waitForIdle()
        val nodes = rule.onAllNodesWithText(label, useUnmergedTree = true).fetchSemanticsNodes()
        val node = nodes.single { (SemanticsProperties.Heading in it.config) == heading }
        check(!node.boundsInRoot.isEmpty) { "Title had empty bounds at $phase" }
        return node.positionInRoot
    }

    private fun open(label: String) {
        rule.onNodeWithText(label).performClick()
        // First frame schedules recomposition, second frame initializes play time.
        repeat(2) { clock.advanceTimeByFrame() }
    }

    /** A slide of the entire page cannot satisfy vertical travel from the pressed label. */
    private fun verifyTitle(label: String, duration: Long = 500L) {
        val from = sample(label, "row", false)
        open(label)
        val start = sample(label, "0%", true)
        val samples = (1..3).map {
            clock.advanceTimeBy(duration / 4, ignoreFrameDuration = true)
            sample(label, "${it * 25}%", true)
        }
        clock.advanceTimeBy(400L)
        val end = sample(label, "settled", true)
        check(from.y > end.y + 30) { "Insufficient separation: $from to $end" }
        check(abs(from.x - start.x) < 8f && abs(from.y - start.y) < 8f) {
            "The moving title must start at the label: $from vs $start"
        }
        val ys = (listOf(from) + samples + end).map { it.y }
        check(ys.zipWithNext().all { (a, b) -> a > b }) { "No continuous rise: $ys" }
    }

    @Test fun bare() { host(wrapped = false); verifyTitle(title) }
    @Test fun wrapped() { host(); verifyTitle(title) }
    @Test fun lazy() { host(lazy = true); verifyTitle(title) }
    @Test fun miuix() { host(style = FuyaoStyle.MIUIX); verifyTitle(title) }
    @Test fun miuixOs4() { host(style = FuyaoStyle.MIUIX_OS4); verifyTitle(title) }
    @Test fun mochi() { host(style = FuyaoStyle.MOCHI); verifyTitle(title) }
    @Test fun expressive() { host(style = FuyaoStyle.MATERIAL3_EXPRESSIVE); verifyTitle(title) }

    @Test @Config(qualifiers = "en-rUS-w840dp-h890dp-mdpi")
    fun wideWindow() {
        host()
        verifyTitle(title, duration = 340L)
    }

    @Test fun localeHostInRtl() {
        launch {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                FuyaoTheme(Appearance(blur = true, backAnimation = BackAnimation.Scale)) {
                    ThemeRevealHost(enabled = true) { Graph(lazy = true, heading = true, selectable = false) }
                }
            }
        }
        verifyTitle(title)
    }

    @Test fun parameterizedRouteRetainsTheClickedOrigin() {
        launch {
            FuyaoTheme(Appearance(backAnimation = BackAnimation.Disabled)) {
                val nav = rememberNavController()
                FuyaoNavHost(nav, "list") {
                    fuyaoPage("list") {
                        FuyaoSettingsPage("Preferences") {
                            Spacer(Modifier.height(320.dp))
                            FuyaoSettingsGroup("Categories") {
                                listOf("Cards", "Metadata", "Export").forEach { name ->
                                    FuyaoNavigationPreference(name, { nav.navigate("category/$name") })
                                }
                            }
                        }
                    }
                    fuyaoPage("category/{name}") { entry ->
                        FuyaoSettingsPage(entry.arguments!!.getString("name")!!, { nav.popBackStack() }) {
                            FuyaoText("Body")
                        }
                    }
                }
            }
        }
        verifyTitle("Export")
    }

    @Test fun scaleBackStillMovesForward() {
        host(back = BackAnimation.Scale)
        verifyTitle(title)
    }

    @Test fun disabledBackStillMovesForward() {
        host(back = BackAnimation.Disabled)
        verifyTitle(title)
    }

    @Test fun samePageChoiceDoesNotConsumeNextTitle() {
        host(selectable = true)
        val current = rule.runOnIdle { controller.currentBackStackEntry }
        open("Choose")
        rule.onNodeWithText("Chosen").assertIsDisplayed()
        check(current != null && rule.runOnIdle { controller.currentBackStackEntry === current })
        verifyTitle(title)
    }

    @Test fun customSettingsRoot() {
        val prefs = store
        launch {
            FuyaoSettings(prefs) {
                FuyaoSettingsPage("Preferences") {
                    Spacer(Modifier.height(320.dp))
                    Group("Personalization", SettingsItem.Appearance)
                }
            }
        }
        verifyTitle("Appearance")
    }

    private fun app(multiple: Boolean) {
        val prefs = store
        val spec = AppSpec(pages = buildList {
            add(AppPage("picker", "Picker", PageBody.Workspace(compactTitle = true) { FuyaoText("Work") }))
            if (multiple) add(AppPage("list", "List", PageBody.Directory(listOf(AppEntry("row", "Item")))))
        })
        launch { FuyaoApp(prefs) { spec } }
        if (multiple) rule.onNodeWithText("Settings").performClick()
        else rule.onNodeWithContentDescription("Settings").performClick()
        clock.advanceTimeBy(800L)
        rule.waitForIdle()
        verifyTitle("Design style")
    }
    @Test fun compactApp() = app(false)
    @Test fun tabbedApp() = app(true)

    @Test fun twoLevels() {
        val prefs = store
        launch {
            FuyaoSettings(prefs) {
                FuyaoSettingsPage("Preferences") {
                    Spacer(Modifier.height(280.dp))
                    Group("Information", SettingsItem.About)
                }
            }
        }
        verifyTitle("About")
        verifyTitle("Licenses and credits")
    }

    @Test fun disabled() {
        host(motion = false)
        open(title)
        clock.advanceTimeByFrame()
        rule.waitForIdle()
        // Reduced motion uses the native compact toolbar, whose heading may be a parent.
        val first = rule.onAllNodesWithText(title, useUnmergedTree = true).fetchSemanticsNodes()
            .minBy { it.positionInRoot.y }.positionInRoot
        clock.advanceTimeBy(600)
        check(first == rule.onNodeWithText(title, useUnmergedTree = true).fetchSemanticsNode().positionInRoot)
        rule.onNodeWithText("Preferences").assertDoesNotExist()
    }

    @Test fun missingHeading() {
        host(heading = false)
        open(title)
        clock.advanceTimeBy(700)
        rule.onNodeWithText("Body").assertIsDisplayed()
        rule.onNodeWithText(title).assertDoesNotExist()
    }

    @Test fun predictiveBackCancel() {
        host()
        verifyTitle(title)
        val current = rule.runOnIdle { controller.currentBackStackEntry }
        val dispatcher = rule.activity.onBackPressedDispatcher
        rule.runOnUiThread {
            dispatcher.dispatchOnBackStarted(BackEventCompat(0f, 420f, 0f, BackEventCompat.EDGE_LEFT))
            dispatcher.dispatchOnBackProgressed(BackEventCompat(120f, 420f, .55f, BackEventCompat.EDGE_LEFT))
        }
        clock.advanceTimeBy(64)
        rule.waitForIdle()
        rule.onNodeWithText("Preferences", useUnmergedTree = true).assertExists()
        rule.runOnUiThread { dispatcher.dispatchOnBackCancelled() }
        clock.advanceTimeBy(750)
        rule.waitForIdle()
        check(current != null && rule.runOnIdle { controller.currentBackStackEntry === current })
        rule.onNodeWithText("Body").assertIsDisplayed()
        rule.onNodeWithText("Preferences").assertDoesNotExist()
    }
}
