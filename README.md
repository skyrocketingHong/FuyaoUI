<p align="center">English | <a href="README_ZH.md">简体中文</a></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/icon_dark_512.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/icon_light_512.png">
    <img src="docs/icon_light_512.png" width="128" height="128" alt="Fuyao UI app icon">
  </picture>
</p>

<h1 align="center">Fuyao UI</h1>

<p align="center">Shared Kotlin and Jetpack Compose UI library for Android 8+, spanning 13 flat themes from Eclair to Material 3 Expressive, Miuix, Miuix OS4, and Mochi.</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&amp;logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/version-27.2.1-blue" alt="Version 27.2.1">
  <a href="NOTICE"><img src="https://img.shields.io/badge/licenses-see%20NOTICE-lightgrey" alt="Licenses in NOTICE"></a>
</p>

Fuyao UI provides a unified component layer, app shell, settings stack, progressive top-edge blur, optional liquid-glass navigation, and audio spectrum UI for Fuyao Android apps. The companion **Catalog** app lets you search, inspect, and compare all 13 styles and 107 indexed UI behaviors side by side.

## Features

- **13 flat design styles**: Android 2.0 Eclair, 2.2 Froyo, 2.3 Gingerbread, 3.0 Honeycomb, 4.0 Ice Cream Sandwich, 4.4 KitKat, 5.0 Material Design, 9 Material Design 2, 12 Material You, 16 Material 3 Expressive, Miuix, Miuix OS4, and Mochi—all selectable on one page with stable theme IDs and authentic era assets/fonts.
- **[Miuix OS4](themes/miuixos4)** adapts floating navigation and glass overlays from [InstallerX Revived](https://github.com/wxxsfxyzm/InstallerX-Revived/tree/261655663bee06422e8b4281a10e2496b2f87a5e) on Android 13+. Earlier versions use native Miuix controls.
- **Unified app shell & shared pages**: Ready-to-use paged/non-paged navigation, settings (personalization, app language picker, accent colors, 7 back transitions, splash-screen duration), About, searchable Open Source Licenses, value tables, and form fields.
- **Progressive top-edge blur & liquid glass**: LibChecker-based progressive blur under the status bar on Android 13+ (with layered fallback on Android 12), plus optional `liquidglass` toolbar buttons, dock, and live 19-parameter glass editor (API 33+, explicit SDR sampling only).
- **ALWave audio spectrum**: Standalone `alwave` module providing the Kotlin capsule spectrum view and tuning controls without requiring microphone permission in the library itself.
- **Interactive Catalog**: Browse 22 control groups and 11 scenes. Find all 107 [original IDs](docs/Components.md) in their respective directories. Each comparison pane owns its own style and sample state while Settings keeps the app style.

## Prerequisites & Quick Start

- **Tooling**: Gradle Wrapper (bundled), JDK 17+ (Gradle-supported), Python 3.12+, Android SDK Platforms `37.0` and `37.2`, Build Tools `37.0.0`.
- Point `ANDROID_HOME` (or `sdk.dir` in gitignored `local.properties`) to your Android SDK. Library and Catalog versions are declared in [gradle.properties](gradle.properties) and [gradle/libs.versions.toml](gradle/libs.versions.toml).

Build, test, and lint all modules plus the Catalog APK:

```sh
./gradlew :core:test :mochi:test :ui:test :liquidglass:test :alwave:test :core:assembleRelease :ui:assembleRelease :liquidglass:assembleRelease :alwave:assembleRelease :catalog:assembleDebug
./gradlew :core:lintRelease :ui:lintRelease :liquidglass:lintRelease :alwave:lintRelease :catalog:lintRelease
python3 -m unittest discover -s tools -p 'test_*.py'
```

Outputs:

- Library AARs under each module's `build/outputs/aar/` directory
- Catalog APK at `catalog/build/outputs/apk/debug/`

Local Release builds fall back to the Android debug certificate when no private keystore is configured. To sign with a private key, copy [signing.properties.example](signing.properties.example) to gitignored `signing.properties` and fill in all four values. Keep the same certificate when updating an existing local install.

Select an ABI using `output-metadata.json`. See [packaging](docs/Integration.md#packaging) for signing, build types, Fuyao UI Catalog and its independent Beta channel, and GitHub Releases.

## Quick Integration

Artifacts are published locally to `build/repository` under group `ing.fuyaoskyrocket.ui` (version `27.2.1`; no public Maven repository is configured):

- **Standard apps**: Depend on `ing.fuyaoskyrocket.ui:ui:27.2.1` and extend `FuyaoActivity`.
- **Glass toolbar or dock**: Depend on `ing.fuyaoskyrocket.ui:liquidglass:27.2.1` and extend `FuyaoGlassActivity` (replaces the base coordinate—no duplicate declaration needed).
- **Audio spectrum**: Add `ing.fuyaoskyrocket.ui:alwave:27.2.1` (depends on `ui`; see [docs/ALWave.md](docs/ALWave.md)).

Return an `AppSpec` describing your pages, settings, and callbacks. The library handles navigation, insets, headings, preferences, About, licenses, and predictive back, while your app owns business data, permissions, and actions. Existing navigation graphs can embed `SettingsPages`, `FuyaoSettings`, `FuyaoScreen`, `FuyaoScaffold`, or `FuyaoGlassNavigation` incrementally.

See [docs/AppDesign.md](docs/AppDesign.md) for complete setup snippets and page rules, and [docs/Integration.md](docs/Integration.md) for local Maven publishing, the four-app consumer trials, app-language setup, and acceptance checklists.

## Repository Structure

| Path | Description |
| --- | --- |
| `core/` | Stable theme IDs, preference contracts, navigation capabilities, splash timing, and glass parameters |
| `ui/` | App entry points (`FuyaoActivity`, `FuyaoApp`), shared components, progressive top blur, and plain navigation |
| `navigation/liquidglass/` | Optional liquid-glass toolbar lenses and dock built on Kyant Backdrop & Shapes (API 33+, explicit SDR sampling) |
| `alwave/` | Kotlin capsule audio spectrum view, analyzer snapshot, and tuning UI |
| `mochi/` | [Mochi Compose 0.7.0](https://github.com/feice11/mochi-compose/tree/v0.7.0) Android compatibility build using the shared MaterialKolor version, excluding the separately licensed glass engine |
| `themes/` | 13 flat theme implementations (`eclair` through `expressive`, `miuix`, `miuixos4`, and `mochi`) |
| `rendering/` | Shared drawables, nine-patch handling, vintage windows, typography, and measurement helpers |
| `catalog/` | Components, Scenes and Settings with local style previews and side-by-side comparison |
| `registry/` | `components.json` defines APIs and acceptance criteria. [showcases.json](registry/showcases.json) assigns each ID to one example |
| `apk/`, `diagnostics/` | Shared APK build plugin, debug-only ribbon and error reports |
| `tools/` | Registry, asset verification, ALWave sync, consumer trial runner, and upstream update scripts |
| `skills/fuyao-app-ui/` | Cross-app Android and Apple UI design/integration skill and references |
| `docs/` | Guides, generated component index, design mapping CSV, and asset provenance |

## Maintenance

- **Component registry**: Edit [registry/components.json](registry/components.json) or the display groups, then run `./gradlew generateComponents` to regenerate the CSV and component indexes (verified by `:verifyComponents`).
- **Vintage assets**: Run `python3 tools/assets.py` to verify all 2,682 tracked assets against [docs/assets/manifest.json](docs/assets/manifest.json) (use `--from-repo ../FuyaoLocale --module ui` with optional `--res` to re-import from the pinned host).
- **Upstream checks**: Run `./gradlew checkUpstream` to query registered Maven coordinates on demand. Selection, isolated validation, and rollback are covered in [docs/Integration.md#updates](docs/Integration.md#updates). Regular builds stay pinned with lockfiles and SHA-256 verification.

## Related Documentation

- [Application Integration & Page Design](docs/AppDesign.md) — page placement, starter snippets, Material 3 settings, and glass tuning
- [Integration, Local Publishing & Acceptance](docs/Integration.md) — local Maven repo, consumer builds, [app language setup](docs/Integration.md#app-language), [dependency updates](docs/Integration.md#updates), and QA checklists
- [ALWave Capsule Spectrum](docs/ALWave.md) — audio spectrum integration, threading rules, and upstream sync
- [Component Index](docs/Components.md) & [Component Mapping CSV](docs/组件映射.csv) — all 107 UI behaviors mapped to source files and theme targets
- [Changelog](CHANGELOG.md) — release history and net changes

## Attribution & Licenses

See [NOTICE](NOTICE), [LICENSES/](LICENSES), and [resource manifest](docs/assets/manifest.json). Ported FuyaoLocale code retains `AGPL-3.0-only`; AOSP assets, fonts, SDK resources, and glass shaders retain their respective source notices; LibChecker progressive blur and feedback retain `Apache-2.0`; InstallerX-Revived settings, colors, motion, About screens, and glass lighting retain `GPL-3.0-only` or `Apache-2.0` per source file. Review all applicable distribution terms before publishing artifacts.

## AI-Assisted Development

Generative AI was used to assist with coding and verification during the development of this project.

[![Vibe PR](https://raw.githubusercontent.com/fenxer/llm-things/main/stickers/vibe-pr.svg)](https://github.com/fenxer/llm-things/blob/main/stickers/vibe-pr.svg)
