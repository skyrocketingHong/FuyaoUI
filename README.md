<p align="center">English · <a href="README_ZH.md">简体中文</a></p>
<h1 align="center">FuyaoUI</h1>

FuyaoUI is a Kotlin and Jetpack Compose library for Android 8 and later. The interactive Catalog covers eleven flat styles, from Eclair through Material 3 Expressive and miuix. The [component index](docs/Components.md) links 90 UI behaviors to their source. The [matrix](docs/组件映射.csv) describes design targets and acceptance checks, including shared behaviors and fallbacks.

## Build and try the Catalog

Use the Gradle wrapper, JDK 17 or newer supported by Gradle, Python 3.12 or newer, Android platforms 37.0 and 37.2 and Build Tools 37.0.0. Set `ANDROID_HOME` or configure `sdk.dir` in an ignored `local.properties`. The library and Catalog start at 27.0.0. Version declarations live in [gradle.properties](gradle.properties) and the [version catalog](gradle/libs.versions.toml).

```sh
./gradlew :core:test :ui:test :liquidglass:test :core:assembleRelease :ui:assembleRelease :liquidglass:assembleRelease :catalog:assembleRelease
./gradlew :core:lintRelease :ui:lintRelease :liquidglass:lintRelease :catalog:lintRelease
python3 tools/test_upstream.py
```

A successful build produces three AARs in the modules’ `build/outputs/aar` directories and the Catalog APK at `catalog/build/outputs/apk/release/catalog-release.apk`. Missing credentials use the Android debug certificate for the local Release. To use a private key, copy [signing.properties.example](signing.properties.example) to the ignored `signing.properties` and supply all four values. Unsigned variants have a separate application ID. Keep the same certificate when updating a local installation.

The Catalog supports component search, editable examples, appearance selection, long lists, fixed previews, two-pane comparisons and both paged and non-paged navigation. Components, Preview and Settings are peer pages. Tap their tabs or swipe horizontally. Navigation Compose previews the previous page during predictive back from details. Selection and search take priority. The comparison pane keeps its selection local. Catalog starts with original vintage fonts and progressive edge blur where supported. Saved values take precedence. The vintage font preview shows the device family or the bundled era font, with system fallback for missing glyphs. Settings controls the system splash duration. Glass tuning supports live previews, comparison with the InstallerX-Revived defaults and copying parameters.

Material 3 settings use segmented lists, leading icons and switches with check and close glyphs. Appearance includes ten palettes, compatible color specifications and four page transitions. Flinging to either end of a list uses system haptic preferences. See [page design](docs/AppDesign.md) for coverage and integration.

## Integrate

Use `ing.fuyaoskyrocket.ui:ui:27.0.0` and extend `FuyaoActivity`. For the optional glass dock choose `ing.fuyaoskyrocket.ui:liquidglass:27.0.0` and `FuyaoGlassActivity`. Each option requires a single library coordinate. Return an `AppSpec` describing the data and events. The library supplies navigation, settings, appearance, about, licenses, insets, headings, groups, back and transient states. The app owns its data, permissions and actions. Reserve custom content for application-specific work.

The [application guide](docs/AppDesign.md) contains a compilable single-workspace example and launcher configuration. [Catalog](catalog/src/main/kotlin/MainActivity.kt) demonstrates multiple destinations. An existing graph can use `FuyaoScreen` under `FuyaoTheme`, or just adopt `FuyaoStyleHost` and `FuyaoStylePreference`.

- [core](core) owns stable style IDs, preferences, navigation capabilities, splash timing and glass parameters.
- [ui](ui) compiles [application entry points](ui/src/main/kotlin/ing/fuyaoskyrocket/ui/app), [themes](themes), [drawing](rendering) and [plain navigation](navigation/src). The top edge uses LibChecker progressive blur on Android 13+ and a layered fallback on Android 12.
- [liquidglass](navigation/liquidglass) invokes the Photos `LiquidBottomTabs` and `LiquidBottomTab` components with Kyant Backdrop and Shapes. Glass requires API 33 and hardware support. Register only eligible SDR content. Never sample an HDR viewport, camera, video, export canvas, independent window or the bar itself.

See [integration and acceptance](docs/Integration.md) for local Maven artifacts, consumer builds and rollback. No public Maven repository is configured.

## Maintain

[registry/components.json](registry/components.json) owns the matrix. Run `./gradlew generateComponents` after changes. The build checks the generated CSV, documentation, source references, theme coverage and Catalog assets. Run `python3 tools/assets.py` to verify all 2,682 resources. For a new import from the pinned host, use `python3 tools/assets.py --from-repo ../FuyaoLocale --module ui`. The optional `--res` selects an explicit resource root. Review the [manifest](docs/assets/manifest.json), input transformations and licenses before committing.

`./gradlew checkUpstream` queries the registered coordinates on demand. The [maintenance guide](docs/Integration.md#updates) covers selection, isolated validation and rollback. Normal builds use fixed dependencies, locks and SHA-256 verification.

## Attribution

See [NOTICE](NOTICE), [original terms](LICENSES) and [design sources](FuyaoUI设计与实施方案.md). The ported FuyaoLocale code retains AGPL-3.0-only terms. AOSP assets, fonts, SDK resources and the glass shader retain their source notices. LibChecker progressive blur and interaction feedback retain Apache-2.0. InstallerX Revived settings, colors, motion, About screens and glass lighting retain GPL-3.0-only or Apache-2.0 according to each source file. Review distribution terms before releasing artifacts.

AI tools assisted implementation and verification. [Vibe PR](https://github.com/fenxer/llm-things/blob/main/stickers/vibe-pr.svg)
