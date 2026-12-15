<p align="center">English · <a href="README_ZH.md">简体中文</a></p>
<h1 align="center">FuyaoUI</h1>

FuyaoUI is a Kotlin and Jetpack Compose library for Android 8 and later. The interactive Catalog covers eleven flat styles, from Eclair through Material 3 Expressive and miuix. The [component index](docs/Components.md) links 85 UI behaviors to their source. The [matrix](docs/组件映射.csv) describes design targets and acceptance checks, including shared behaviors and fallbacks.

## Build and try the Catalog

Use the Gradle wrapper, JDK 17 or newer supported by Gradle, Python 3.12 or newer, Android platforms 37.0 and 37.2 and Build Tools 37.0.0. Set `ANDROID_HOME` or configure `sdk.dir` in an ignored `local.properties`. The library and Catalog start at 27.0.0. Version declarations live in [gradle.properties](gradle.properties) and the [version catalog](gradle/libs.versions.toml).

```sh
./gradlew :core:test :core:assembleRelease :ui:assembleRelease :liquidglass:assembleRelease :catalog:assembleRelease
./gradlew :core:lintRelease :ui:lintRelease :liquidglass:lintRelease :catalog:lintRelease
python3 tools/test_upstream.py
```

A successful build produces three AARs in the modules’ `build/outputs/aar` directories and the Catalog APK at `catalog/build/outputs/apk/release/catalog-release.apk`. Missing credentials use the Android debug certificate for the local Release. To use a private key, copy [signing.properties.example](signing.properties.example) to the ignored `signing.properties` and supply all four values. Unsigned variants have a separate application ID. Keep the same certificate when updating a local installation.

The Catalog supports component search, editable examples, appearance selection, long lists, fixed previews, two-pane comparisons and both paged and non-paged navigation. Navigation Compose previews the previous page during a predictive back gesture. Selection and search take priority. The comparison pane keeps its selection local. Catalog starts with original vintage fonts and progressive edge blur where supported. Saved values take precedence. The vintage font preview shows the device family or the bundled era font, with system fallback for missing glyphs. The startup entry describes the real launch theme. It never replays a splash inside Compose.

## Integrate

- [core](core) owns style IDs, preference compatibility, effect policy and the splash helper. Use `Theme.SplashScreen` on the entry activity with the app icon, day/night background and post theme. Call `FuyaoSplashScreen()` before `super.onCreate`. See the [manifest](catalog/src/main/AndroidManifest.xml) and [activity](catalog/src/main/kotlin/MainActivity.kt).
- [ui](ui) builds the [themes](themes), [drawing code](rendering) and [base navigation](navigation/src) together. The app owns routes, persistent settings, drafts and permission requests. Supply only installed styles through `ThemeCatalog`. The application can host the existing `app_theme` preferences or pass an immutable `Appearance` to `FuyaoTheme`.
- [liquidglass](navigation/liquidglass) optionally supplies `rememberGlassBar()`. It invokes the Photos `LiquidBottomTabs` and `LiquidBottomTab` components using Kyant Backdrop and Shapes. The complete tab composables ship as pinned source in this module. Wrap only eligible SDR UI in `FuyaoNavigationBackdrop`. Never capture an HDR viewer, camera, movie, export canvas, separate window or the dock. The host measures the dock once. Use the supplied padding or `LocalDockHeight`, counting the bottom inset once. Top-edge blur starts at API 31 and glass at API 33 with hardware support. Keep fixed previews and controls outside the scroll effect.

```kotlin
FuyaoTheme(appearance) {
    FuyaoScaffold(topBar = { FuyaoTopAppBar(title) }) { padding ->
        FuyaoLazyPage(padding = padding) {
            item("motion") {
                FuyaoSwitchPreference(motionLabel, appearance.motion, onMotionChange)
            }
        }
    }
}
```

The public packages are `ing.fuyaoskyrocket.ui` and `ing.fuyaoskyrocket.ui.component`. See [integration and acceptance](docs/Integration.md) for host builds, rollback, licensing and remaining checks. No public Maven repository is configured.

## Maintain

[registry/components.json](registry/components.json) owns the matrix. Run `./gradlew generateComponents` after changes. The build checks the generated CSV, documentation, source references, theme coverage and Catalog assets. Run `python3 tools/assets.py` to verify all 2,682 resources. For a new import from the pinned host, use `python3 tools/assets.py --from-repo ../FuyaoLocale --module ui`. The optional `--res` selects an explicit resource root. Review the [manifest](docs/assets/manifest.json), input transformations and licenses before committing.

`./gradlew checkUpstream` queries the registered coordinates on demand. The [maintenance guide](docs/Integration.md#updates) covers selection, isolated validation and rollback. Normal builds use fixed dependencies, locks and SHA-256 verification.

## Attribution

See [NOTICE](NOTICE), [original terms](LICENSES) and [design sources](FuyaoUI设计与实施方案.md). The ported FuyaoLocale code retains AGPL-3.0-only terms. AOSP assets, fonts, SDK resources and the glass shader retain their source notices. Distribution terms must be reviewed before releasing artifacts.

AI tools assisted implementation and verification. [Vibe PR](https://github.com/fenxer/llm-things/blob/main/stickers/vibe-pr.svg)
