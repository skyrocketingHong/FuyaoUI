# Application integration and page design

[Overview](../README.md) · [中文](AppDesign_ZH.md) · [Local artifacts and trials](Integration.md)

The host declares pages, data and event handlers. FuyaoUI assembles these into screens. Updating the shared library delivers the same common behavior to all apps using the entry point. Adding a dependency alone does not replace existing activities or screens.

## Where pages live

| Location | Default content and actions |
|---|---|
| Launch | The system starting window shows the application icon. A fresh launch opens the first business page. Restoration keeps the existing back stack. |
| One business page | Settings is the last toolbar action, or an item in the classic title menu. There is no primary dock. |
| Multiple business pages | Business destinations retain their declared order, followed by Settings. Vintage styles use tabs. Modern styles adapt between bottom navigation and a rail. |
| Settings | Host groups appear first, followed by General with Appearance, eligible glass controls and splash duration. About comes last. |
| Settings → Appearance | Display mode, vintage font, motion, top blur, palette, page transitions, navigation and design style. Only installed styles appear. Capability restrictions preserve saved choices. |
| Settings → Customize liquid glass | Available with the glass module, an eligible theme and multiple business destinations. The preview has its own selection, so taps and drags stay in the editor. |
| Settings → Splash screen duration | Defaults to 800 ms. Options are 0, 300, 500, 800, 1000, 1500, 2000 and 3000 ms. The minimum applies to the next new launch. Zero removes the hold. |
| Settings → About → Open source licenses | The library reads the app icon, name, version, build number and package. Supply optional description, author, actions and license assets. |
| Details | List and settings links open a child page. Primary navigation hides. Keep one title, Back and relevant actions. Technical information can collapse. |

## Navigation and themes

Primary pages share one horizontal pager. Taps on top tabs, the dock or rail and horizontal swipes select the same pages, including Settings. Each page retains search, filters and scroll position. Details push a new entry. Back restores the previous tab without replaying tab history. Close selection before leaving. For an unsaved draft, tap the destination and confirm. Nested filters on a primary page use taps so the content swipe still changes the primary page.

Android 2 through 9 styles cover the status and navigation regions, including side navigation in landscape and details without a dock. Android 2.0 and 2.2 use a light gray status strip, 2.3 through 4.4 use black, Android 5 uses the deep primary tone and Android 9 uses the deep primary or dark surface and extends the navigation surface to the bottom. Android 5 and 9 offer six accent families plus the default. Modern themes keep independent progressive blur and navigation settings.

The [About screen](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/About.kt) adapts [InstallerX-Revived dev](https://github.com/wxxsfxyzm/InstallerX-Revived/tree/f1750a1cc1381dfa7b94af03fd746a097564227b). MD3 and Expressive use a collapsing title, a fluid identity card and segmented rows. Miuix combines a dynamic background, a scroll-driven identity fade and native preference groups. Reduced motion keeps the information visible. Unsupported shaders fall back to the theme surface. Classic, Holo and early Material use their own title bars, icon rows and continuous lists. Material 2 uses a centered identity and native list. Supply only real host data and actions.

### Material 3 settings

Settings, Appearance, the glass editor, licenses and About share a collapsing title. Short windows, large type with limited room and reduced motion use a compact bar. Groups use 16 dp margins, 16 dp outside corners and 5 dp connections. Group headings align with the leading icons. Pages use `surfaceContainer` and rows use `surfaceBright`. Switches show a check or a cross. Row taps, switch taps and drag releases share one commit path. Disabled actions, cancellation and restoration never submit a change.

Built-in pages supply icons. [Catalog entries](../catalog/src/main/kotlin/CatalogIcons.kt) resolve icons by stable ID. Pass an optional `ImageVector` as `materialIcon` to `AppEntry` or to toggle, choice, check, radio, field, slider, info and link rows in `AppRow`. Decorative icons have no separate accessibility label. Other themes keep their native controls. Omitted icons reserve no space. The same parameter is available on `FuyaoSwitchPreference`, `FuyaoChoicePreference`, `FuyaoNavigationPreference` and `FuyaoListRow`.

## Integration

**New apps** extend `FuyaoActivity` or `FuyaoGlassActivity` for glass. Existing activities can call `FuyaoApp` inside Compose with an app-specific preference store and an `AppSpec`. To preserve an existing graph, place `FuyaoScreen` inside `FuyaoTheme` and supply open and back handlers. For style selection alone use `FuyaoStyleHost` and `FuyaoStylePreference` to keep host colors and preference ownership. Use one navigation and inset owner per page.

First stage a Maven repository as described in [local consumption](Integration.md). Set the Gradle property `fuyaoRepository` to its URI. The following single-module example uses the plain library without extra glass, navigation or Material dependencies. Merge the corresponding plugin and repository declarations into an existing project. The strings illustrate the API. Localize production labels.

`settings.gradle.kts`

```kotlin
pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositories {
        exclusiveContent {
            forRepository { maven { url = uri(providers.gradleProperty("fuyaoRepository").get()) } }
            filter { includeGroup("ing.fuyaoskyrocket.ui") }
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "FuyaoExample"
```

`build.gradle.kts`

```kotlin
plugins {
    id("com.android.application") version "9.5.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
}
android {
    namespace = "example.fuyao"
    compileSdk = 37
    compileSdkMinor = 2
    defaultConfig { minSdk = 26; targetSdk = 37 }
    buildFeatures.compose = true
    buildTypes { release {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
    } }
}
dependencies { implementation("ing.fuyaoskyrocket.ui:ui:27.0.0") }
```

`src/main/res/values/styles.xml`

```xml
<resources>
    <style name="Theme.Example.Starting" parent="Theme.FuyaoUI.Starting">
        <item name="windowSplashScreenAnimatedIcon">@drawable/app_icon</item>
    </style>
</resources>
```

`src/main/AndroidManifest.xml`

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application android:theme="@style/Theme.FuyaoUI" android:label="Library"
        android:icon="@drawable/app_icon" android:enableOnBackInvokedCallback="true">
        <activity android:name=".MainActivity" android:exported="true"
            android:theme="@style/Theme.Example.Starting" android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

`src/main/kotlin/MainActivity.kt`

```kotlin
package example.fuyao

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ing.fuyaoskyrocket.ui.app.*

class MainActivity : FuyaoActivity() {
    @Composable
    override fun app(): AppSpec {
        var enabled by rememberSaveable { mutableStateOf(true) }
        return AppSpec(
            pages = listOf(
                AppPage("home", "Library", PageBody.Directory(
                    entries = listOf(AppEntry("notes", "Notes")),
                    searchHint = "Search",
                )),
            ),
            settings = listOf(AppSection("Preferences", listOf(
                AppRow.Toggle("tips", "Show tips", enabled) { enabled = it },
            ))),
            about = About(description = "A small library app"),
            detail = { id ->
                if (id == "notes") AppPage(id, "Notes", PageBody.Form(listOf(
                    AppSection("Status", listOf(
                        AppRow.Info("tips", "Tips", if (enabled) "On" else "Off"),
                    )),
                ))) else null
            },
        )
    }
}
```

Supply your own launch icon for `@drawable/app_icon`. The base activity installs the system splash once before `super.onCreate` and uses a monotonic deadline. Configuration recreation and restoration skip the hold. Existing activities calling Compose directly retain their own splash setup, edge-to-edge behavior, bar contrast and `adjustResize`. The example keeps the tips preference only across UI restoration. Persist business preferences in the host.

## Pages and interaction

- The [page model](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/Model.kt) provides directories, grouped forms, tabs, loading, empty, error and workspace views. Page, row and directory entry IDs must be stable and unique within their scope. The library manages query, filters, selection and reselect-to-top. Detail factories describe content without starting requests or submitting changes.
- Use `AppRow` for switches, checkboxes, radios, choices, fields, sliders, information, links and buttons. The host supplies values and validates and persists changes. Immediate preferences need no extra save. Keep intermediate input and validation feedback while editing. Provide confirmation for destructive actions and a `discard` action for dirty pages.
- `FuyaoPage`, `FuyaoLazyPage` and scrollable choice sheets call `scrollEndHaptic()` on the scroll owner. A fling to either end follows system haptic settings. Holding an edge, a short page or position restoration needs no extra vibration. Miuix uses a single rebound effect. Existing scroll hosts that only use the blur modifier manage their own haptics.
- Material 3 and miuix search give feedback once per new empty query result while focused and in the foreground. Hosts managing their own results can pass `resultsEmpty` to `FuyaoSearchField` for the current query. Leave it off during loading.
- Unwind the IME, overlays and selection before leaving the page. Predictive back previews the previous entry. Cancellation preserves drafts. Restoration and submission have separate owners. Reduced motion preserves navigation and saving.
- `PageBody.Workspace` provides an independent viewport for sampling or media tools. Apply its measured padding once. Use `AppRow.Custom` for missing local controls. Both are excluded from sampling by default. Only explicitly safe SDR controls may set `safeUi = true`. Never register HDR, video, camera or export surfaces.
- The same task can use vintage, Material or miuix layouts. Vintage pages use original assets and continuous lists. Miuix uses surface for the page and surfaceContainer for groups, 12 dp outer gutters and matching 16 dp title and row insets. Search, preference rows and overlays own their internal margins. Two panes share physical edges once. Keep vertical and IME padding inside scrolling content.

## Appearance and glass controls

Display mode is independent of style. Material 3 can follow wallpaper colors on Android 12+. Turning off dynamic color restores the last manual selection, using indigo on first use. Swatches preview the active palette and display mode. Miuix exposes palettes after selecting wallpaper or a preset. Pure black applies only in dark mode.

| Palette | Supported specifications |
|---|---|
| Tonal, Vibrant, Expressive, Neutral | 2021, 2025 |
| Monochrome, Rainbow, Fruit Salad, Fidelity, Content | 2021 |
| CMF | 2026 |

The initial specification remains 2021 to preserve existing colors. Single-spec palettes explain the restriction and retain the preferred spec for compatible palettes. Review any exhaustive `when` expressions over `Palette` in consuming code.

Under Settings → Appearance → Page transitions, Material 3, Expressive and miuix offer miuix (default), Android, Scale and Classic. `NavHost` drives predictive back on Android 14+ and uses the same transition for ordinary back. Movement, scaling and fades are adapted to Navigation Compose. Horizontal movement follows layout direction. The system retains gesture ownership. Disabling animations switches pages immediately.

A single chooser controls standard, transparent and liquid glass navigation. The transparent bar has independent blur and opacity. Insufficient space, missing safe layers or unsupported hardware restore ordinary navigation. Disabling top blur preserves the separately configured dock blur in the full app.

The [glass editor](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/GlassEditor.kt) includes InstallerX-Revived (default), Clear and Frosted presets. The 64 dp capsule uses a 4 dp inset, 12 dp bottom gap above navigation insets and equal tabs fitted to the widest label, at least 76 dp each. Surface opacity is 40%, blur is 4 dp and the lens uses 24 dp for both height and amount. The pressed indicator uses 10 dp and 14 dp respectively with 0.5 dispersion. Adjust height, indicator inset, side and bottom margins, surface opacity, blur, refraction width and amount, vibrancy, indicator opacity, pressed refraction width and amount, highlight, shadow, inner shadow, stretch and dispersion. Saved parameters take precedence. Compare with the defaults without losing edits. Copy parameters or reset the draft. Apply saves and enables glass. Leaving a modified draft requires confirmation. See the [parameter definitions](../core/src/main/kotlin/ing/fuyaoskyrocket/ui/GlassStyle.kt) and editor for units, bounds and defaults.

[Catalog](../catalog/src/main/kotlin/MainActivity.kt) and the [four host trials](Integration.md) exercise complete and gradual integration. Verify themes, font scaling, RTL, launch timing, back cancellation, transparent and glass navigation, the display mode chooser and media isolation on devices before release. See [NOTICE](../NOTICE) for source and license details.
