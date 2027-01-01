<p align="center">English | <a href="AppDesign_ZH.md">简体中文</a></p>

# Application Integration and Page Design

Related: [Overview](../README.md), [Integration & Acceptance](Integration.md)

Host apps declare their pages, data, and callbacks; FuyaoUI assembles the actual screens. Updating the shared library rolls out common UI improvements to every app using the entry point—adding the dependency alone never hijacks existing activities or screens.

## Skin binding and state

Apps describe pages and events. Each theme scope binds its control family to the [renderer contracts](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/component/SkinRenderers.kt) through [SkinProvider.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/SkinProvider.kt). Styles can share renderers while retaining their resources, fonts and measurements. Components and ordinary pages consume roles and capabilities. Add each style’s capabilities and description in [SkinCatalog.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/SkinCatalog.kt). Both pickers resolve localized descriptions by stable ID, independently of the groups.

Directories use one lazy item per stable entry ID. The skin shapes the first and last rows. Check scroll anchors, search, selection, drafts and pending confirmations after switching. Each Catalog pane owns its sample state. Password drafts stay in memory and outside backdrop capture. Expanded implementation notes cover the APIs, sources, dependencies and checks for all members.

Mochi uses its native progressive blur and local backdrops with Kyant lenses. With a safe source and lenses enabled, in-window menus, dialogs and sheets can reuse the page layer. Independent windows, merging shapes and unapproved viewports use solid surfaces. Avoid window luminance sampling and duplicate edge blur. Photos still supplies the dock. Soft light is opt-in and preserves Balanced and the existing 19 parameters.

## Page Placement & Built-in Screens

| Location | Default content and behavior |
| --- | --- |
| **Launch** | System splash shows the app icon; a fresh launch opens the first business page; process restoration keeps the existing back stack. |
| **Single business page** | Settings sits as the final toolbar action (or title-menu item in vintage styles); no primary dock is shown. |
| **Multiple business pages** | Business destinations appear in declared order, with Settings last. Vintage styles use top tabs; modern styles switch between bottom navigation and a rail. |
| **Settings** | Host sections first, followed by **Personalization**, **Interaction and startup**, and **About**. Unavailable options preserve their saved values. |
| **Settings → App language** | First row in Personalization; lists **Follow system** plus [host-declared languages](Integration.md#app-language). Affects only this app. |
| **Settings → Appearance** | Display mode (tappable thumbnails; Auto previews light and dark together), pure black, vintage fonts, and progressive top blur. |
| **Settings → Design style** | All installed styles on one flat page grouped by Classic Android, Holo, Material Design, Material 3, Xiaomi and Mochi; IDs, sources, and preferences stay flat. |
| **Settings → Accent color** | Live swatches, wallpaper/manual source, palettes, and color-specification notes where supported. |
| **Settings → Navigation and motion** | Dock style and back transitions for multi-destination modern apps (**Page motion** for single-destination apps; global animation toggle and deletion effects for vintage styles). |
| **Settings → Customize liquid glass** | Shown when `liquidglass` is included on an eligible theme with multiple destinations. Uses its own preview selection so taps and drags stay inside the editor. |
| **Settings → Splash screen duration** | Defaults to `800 ms` (`0`, `300`, `500`, `800`, `1000`, `1500`, `2000`, `3000 ms`). Applies to a new window on cold or warm launch; `0` disables the hold. |
| **Settings → About → Licenses and credits** | The shared page presents app identity, features, usage and build information. The shared template lists the installed build number, minimum and target SDKs, full Git hash and local build time. Use `buildInfo` only for additional host facts. Project sources, `credits`, native libraries and notices share a searchable directory. |
| **Details** | Opened from lists or settings rows; hides primary navigation and keeps one title, Back, and relevant actions. Component examples and expanded implementation notes sit in distinct sections. |

## Navigation, Themes, and Material 3 Settings

### Pager, Themes, and About

- **Miuix OS4** appears next to Miuix in the Xiaomi group. On Android 13+, Standard and Transparent use a floating dock. Wide windows reserve a separate rail. Disabled destinations or insufficient dock space use regular Miuix navigation. Liquid Glass keeps the Photos dock. The shared toolbar retains one measured title and samples only approved content. In-window dialogs, sheets and dropdowns can reuse that source or fall back to solid fills. Nested previews and separate windows use native window controls.
- **Mochi** uses `MochiHostTheme`, continuous corners, grouped native lists and switches. The default teal seed supports wallpaper and preset alternatives, six palettes, contrast and pure black in dark mode. Unsupported palettes render as Tonal without changing the saved preference. Verify fixed and collapsing titles, plain navigation, two panes, isolated previews and single haptic events.
- **Theme defaults**: Expose all 13 styles via `ThemeCatalog()` (pass `default` only to pick the initial style). Keep one control and commit path per preference, keep app styles separate from IME skins, allow disabling back motion independently, test opposite system/app dark modes, provide labels for vintage actions without icons, and omit empty menus.
- **Sheets and insets**: Use `FuyaoScrollableSheet` for scrolling sheets and bind `FuyaoScrollEdge` to the actual scrolling viewport. Let backgrounds reach screen edges while putting gesture, dock, and IME padding inside scrolling content. Keep keyboards, photos, and audio spectra fixed above scrolling controls, and exclude media, exports, and private editors from backdrop sampling.
- **Horizontal pager**: Primary pages (including Settings) share one horizontal pager driven by taps (540 ms slide or 220 ms fade) and direct horizontal swipes/glass drags. Glass lens and body track the same page coordinate until release; canceling restores the original page. Accepted taps tick immediately; content swipes and glass drags tick once per cell crossing (including a quick flick); reselection, restore, and animation end stay silent, and accessibility selection updates on settle. Each page retains search, filters, and scroll position; Back from a detail screen returns to its tab without replaying tab history. Exit selection before leaving, confirm unsaved drafts by tapping a destination, and keep nested filters tap-only so horizontal swipes still switch primary pages.
- **Vintage system bars (Android 2–9)**: Status and navigation areas keep opaque surfaces (including side bars in landscape and detail views without a dock): light gray status bar on 2.0/2.2, black on 2.3–4.4, deep primary on 5.0, and deep primary/dark surface on 9 with matching bottom bar. Android 5 and 9 provide 18 fixed accents plus default; modern styles keep independent blur and navigation settings.
- **About screen**: [About.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/About.kt) adapts [InstallerX-Revived dev](https://github.com/wxxsfxyzm/InstallerX-Revived/tree/f1750a1cc1381dfa7b94af03fd746a097564227b). MD3 and Expressive use a collapsing title, fluid identity card, and segmented rows; Miuix uses a dynamic background, scroll-fading header, and native preference groups (reduced motion keeps text visible; unsupported shaders fall back to theme surfaces). Classic/Holo/Lollipop use era title bars and continuous lists; Material 2 uses a centered header and native list. Pass only real host data and actions.

### Material 3 Settings Geometry & Icons

- Every primary and detail screen owns a single semantic title with consistent weight: `48 dp` collapsed / `64 dp` expanded on single-line MD3 roots (actions on the same row), moving into the `56 dp` Back row on detail screens. Long titles expand cleanly; short windows, large font scales, or reduced motion switch to a compact bar.
- Groups use `16 dp` outer margins/corners and `5 dp` inner connection corners; headings align with leading icons (`4 dp` + `4 dp` above, `10 dp` below). Pages use `surfaceContainer`, rows use `surfaceBright`. Tapping a row, tapping a switch, or releasing a drag commits once; canceling or restoring never commits.
- Built-in pages include icons ([CatalogIcons.kt](../catalog/src/main/kotlin/CatalogIcons.kt)). Pass an optional `ImageVector` via `materialIcon` on `AppEntry`, `AppRow` variants, or low-level rows (`FuyaoSwitchPreference`, `FuyaoChoicePreference`, `FuyaoNavigationPreference`, `FuyaoListRow`). Decorative icons omit accessibility labels, other themes keep native controls, and omitted icons reserve no blank slot.

- Miuix resolves corresponding symbols from `miuix-icons-symbol` in native leading slots. Custom host vectors and live previews take precedence. A slow downward drag expands the title before rebound. The blur follows the actual displacement even on short pages.
- Keep U+00B7 out of UI text in all locales. Use parentheses for qualifiers, separate rows for independent fields and short sentences for status. The shared packaging plugin runs `lintFuyaoCopy` before builds.

## Minimal New-App Integration

New apps extend `FuyaoActivity` (or `FuyaoGlassActivity` for glass). Existing activities can call `FuyaoApp` in Compose with an app-specific preference store and `AppSpec`, embed `FuyaoScreen` inside `FuyaoTheme` to keep an existing nav graph, or use `FuyaoStyleHost` + `FuyaoStylePreference` for style selection alone. Always keep one navigation and inset owner per page.

First publish the local Maven repo (see [Integration.md](Integration.md)) and pass `-PfuyaoRepository=<uri>`. The single-module starter below needs only `ing.fuyaoskyrocket.ui:ui:27.2.1` (replace example strings with localized resources in production; fresh samples match Catalog's 3 GB Gradle heap for Release shrinking):

`gradle.properties`

```properties
org.gradle.jvmargs=-Xmx3072m -Dfile.encoding=UTF-8
android.useAndroidX=true
```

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
dependencies { implementation("ing.fuyaoskyrocket.ui:ui:27.2.1") }
```

`src/main/res/values/styles.xml`

```xml
<resources>
    <style name="Theme.Example.Starting" parent="Theme.FuyaoUI.Starting">
        <item name="windowSplashScreenAnimatedIcon">@drawable/ic_launcher_foreground</item>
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

Use a transparent foreground for the starting theme. Android 13+ requests an icon on warm starts. Standalone hosts call `FuyaoSplashScreen(store, savedInstanceState)` before `super.onCreate`. `FuyaoActivity` installs the system splash once before `super.onCreate` with a monotonic timer and skips the hold on rotation/restoration. Activities calling Compose directly keep their own splash, edge-to-edge, bar contrast, and `adjustResize` setup, and should persist business settings in host storage.

## Embedding Settings in an Existing Navigation Graph

Register shared pages inside your existing `NavController` and bind rows to their `NavBackStackEntry` so precomposed screens cannot receive stale taps (example uses `liquidglass`; omit `destinations` for single-workspace apps):

```kotlin
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.component.FuyaoSettingsPage
import ing.fuyaoskyrocket.ui.glass.FuyaoGlassNavigation

@Composable
fun Preferences(store: SharedPreferences, catalog: ThemeCatalog, destinations: List<Destination>) {
    FuyaoAppearanceHost(store, catalog, Appearance(blur = true)) { value, change ->
        FuyaoGlassNavigation { bar ->
            val nav = rememberNavController()
            val pages = SettingsPages(nav, store, catalog, value, change, destinations, bar)
            FuyaoNavHost(nav, "preferences") {
                pages.install(this)
                fuyaoPage("preferences") { entry ->
                    FuyaoSettingsPage("Settings") { pages.rows(entry).Content() }
                }
            }
        }
    }
}
```

- For a standalone screen call `FuyaoSettings(store, onBack = close)`. Inside a custom settings root, compose `Content()`, `Personalization()`, `Interaction()`, `Group(title, …)`, or `Item(SettingsItem.About)` outside the scroll container. Share one store, catalog, and default set across screens so glass settings, exit direction, and `LocalTabAnimation` stay synchronized.
- `FuyaoNavigationHost(destinations, state = pager, …)` manages taps, swipes, glass drags, and rails; pass `intercept` to guard unsaved drafts and approve safe sampling targets explicitly via `safeToRecord` (whole-page recording is off by default). Secondary tabs use `FuyaoTabs` and `FuyaoPager`.

### Single Title & Scroll Edge

- `FuyaoScaffold` measures system bars and `FuyaoTopAppBar`; pass its padding into `FuyaoPage` or `FuyaoLazyPage` once (custom lists apply `Modifier.FuyaoScrollEdge(padding.calculateTopPadding(), state)` on the same viewport).
- Top blur extends behind the status bar to the top pixel, fades out over `32 dp` below the bar, stays active mid-list, and clears at scroll top. Titles, actions, and fixed previews always remain sharp.
- Glass toolbar buttons come from `FuyaoGlassActivity`, `FuyaoGlassNavigation`, or `LocalGlassButtonFactory` (`rememberGlassButtonEffect()`). `FuyaoToolbarAction` gives a `44 dp` lens a `48 dp` touch target. Toolbar glass defaults to on for supported themes. Only the toolbar switch in motion settings changes `Appearance.toolbarGlass`. Changing dock style, blur or motion leaves it unchanged. Use a fixed compact title for pinned keyboard previews. A private viewport supplies no backdrop, so the lens uses the theme surface. Never sample original HDR photos, cameras, video, exports, private editors, or independent viewports.

## Page Models & Interaction Rules

- **Page bodies**: [Model.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/Model.kt) provides `Directory`, `Form`, tabs, loading, empty, error, and `Workspace` views. Keep page/row/entry IDs stable and unique; detail factories must stay pure (no network/mutation side effects).
- **Side-by-side comparison**: `PageBody.Form(compareStyles = true, details = …)` isolates the preview style per pane—only the example receives the local theme while controls, titles, and expanded details stay in the host theme.
- **Sheets, sliders & forms**: Choice sheets scroll to the bottom edge with gesture inset in trailing padding; slider text aligns on baseline with at least a `48 dp` touch track; scrolling text clips out of the title area when blur is disabled. `AppRow` delegates validation/persistence to the host, preserves invalid drafts during editing, and pairs destructive/dirty actions with confirmations and `discard`.
- **Haptics & search**: `FuyaoPage`, `FuyaoLazyPage`, scrollable choice sheets, and stateful `FuyaoScrollEdge` overloads call `scrollEndHaptic()` on fling to either edge (silent when holding an edge, on short pages, or on restore; Miuix uses single-layer rebound). MD3 and Miuix search fire empty-result feedback once per new empty query while focused in the foreground (pass `resultsEmpty` to `FuyaoSearchField` when managing results externally; keep off while loading).
- **Back & workspaces**: Unwind IME, overlays, and selection before popping a page; predictive back previews the previous route and preserves drafts on cancel. `PageBody.Workspace` and `AppRow.Custom` disable sampling by default—only verified SDR controls may pass `safeUi = true`.
- **Theme layout specifics**: Vintage styles use authentic assets and continuous lists; Miuix uses `surface` backgrounds, `surfaceContainer` groups, `12 dp` outer gutters, and `16 dp` title/row insets. Two-pane layouts deduct physical screen edges once.

## Appearance, Back Motion, and Liquid Glass Tuning

- **Color & contrast**: Display mode is independent of style; pure black applies only in dark mode. MD3 supports 6-digit RGB hex seeds, standard/medium/high contrast, 18 manual colors, and Android 12+ wallpaper colors (disabling dynamic color restores the last manual seed, defaulting to indigo; choosing a preset clears custom hex). Miuix reveals palettes after picking wallpaper or a preset.

| Palette | Supported specifications |
| --- | --- |
| Tonal, Vibrant, Expressive, Neutral | 2021, 2025 |
| Monochrome, Rainbow, Fruit Salad, Fidelity, Content | 2021 |
| CMF | 2026 |

The default specification stays `2021` to preserve existing colors; single-spec palettes display the reason and preserve your preferred spec for compatible palettes (review any exhaustive `when` over `Palette` in host code).

- **Back transitions**: On MD3, Expressive, Miuix, and Mochi, users can pick **Miuix**, **Android**, **Scale**, **Classic**, **Parallax**, **Crossfade**, **Lift**, or disable back motion. Android 14+ drives the real back stack; **Scale** rounds around touch height, dims the previous page by 50%, restores on cancel, and exits over `200 ms` on release. Pair photos, lens names and app icons with `Modifier.mediaAnchor` and select `mediaEnter()` for matching forward routes only. All pops follow the shared policy. Scale keeps the title within the clipped page.
- **Bar modes**: One chooser selects Standard, Transparent (independent clipped blur and opacity), or Liquid Glass. Insufficient space, missing safe layers, or unsupported hardware automatically fall back to the standard bar; turning off top blur leaves dock blur intact.
- **Liquid glass editor**: [GlassEditor.kt](../ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app/GlassEditor.kt) ships five presets—**Balanced** (default: InstallerX-Revived dev optics + Locale geometry), **Clear**, **Frosted**, **Wide crystal**, and **Soft light**. Balanced defaults: `65 dp` capsule height, `4 dp` inset, `16 dp` side margins (`0` fits tabs evenly at `>= 76 dp` each), `0 dp` extra vertical margin, `40%` surface opacity, `4 dp` blur, `24 dp` base refraction height/amount, `10 dp`/`14 dp` pressed indicator refraction with `0.5` dispersion, and lens growth from `57 dp` to `79 dp` magnifying icons/text by `20%`. Users can tune all **19 parameters** ([GlassStyle.kt](../core/src/main/kotlin/ing/fuyaoskyrocket/ui/GlassStyle.kt)), crossfade the fixed preview between colors and grid without shifting the list, compare against defaults, copy parameters, reset, or apply (leaving unsaved edits prompts confirmation).

See [Catalog](../catalog/src/main/kotlin/MainActivity.kt), [Integration.md](Integration.md), and [NOTICE](../NOTICE) for full examples, trials, and licensing details.
