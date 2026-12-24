English | [简体中文](./CHANGELOG_ZH.md)

# Changelog

Format based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

## 27 (2026-12-24)

> Fuyao UI Catalog now uses the production signing certificate. If you installed a local build signed with a development certificate, record your preferences before removing it and installing this Release APK. The separate Beta package remains debuggable.

Initial release of Fuyao UI (`27.0.0` library artifacts and `27` Catalog APK) for Android 8.0 (API 26) and later.

### Added

- **11 flat design themes**: Added Android 2.0 Eclair, 2.2 Froyo, 2.3 Gingerbread, 3.0 Honeycomb, 4.0 Ice Cream Sandwich (Holo), 4.4 KitKat (Holo), 5.0 Material Design, 9 Material Design 2, 12 Material You, 16 Material 3 Expressive, and Miuix selectable on one page with stable theme IDs, persistent preferences, authentic era fonts, and 2,682 verified vintage assets.
- **Modular library architecture**: Added local Maven artifacts under `ing.fuyaoskyrocket.ui` (`core`, `ui`, `liquidglass`, `alwave`, and `diagnostics` at `27.0.0`) together with the `ing.fuyaoskyrocket.ui.apk` Gradle packaging plugin.
- **Unified app shell and shared settings**: Added `FuyaoActivity`, `FuyaoGlassActivity`, `FuyaoApp`, `AppSpec`, and incremental embedding primitives (`SettingsPages`, `FuyaoSettings`, `FuyaoScreen`, `FuyaoScaffold`, `FuyaoGlassNavigation`) covering paged/non-paged navigation, single-consumed top insets, and collapsible titles.
- **Personalization, language, and motion controls**: Added light/dark/system modes, pure black surfaces, 20 accent colors, 10 color palettes, 3 contrast levels, 2021/2025/2026 color specs, custom seed support, host-scoped in-app language selection (`locales_config.xml` and `LocaleManager`), 7 predictive-back transitions plus a disabled option, splash-screen duration settings, and native Miuix symbols and motion.
- **Shared About, licenses, and business controls**: Added a unified About page with product features, usage notes, build metadata (marketing version, commit hash, and formatted build timestamp), searchable credits and Open Source Licenses, plus reusable form fields (`FuyaoFormField`), value tables (`FuyaoValueTable`), and sheets (`FuyaoValueSheet`, `FuyaoSheetViewport`).
- **Progressive top-edge blur**: Added scroll-reactive progressive blur reaching the status-bar edge on Android 13+ (with a layered fallback on Android 12) that persists mid-list and clears at the top without dividers, hard shadows, or solid masks.
- **Optional liquid-glass navigation**: Added the `liquidglass` module (API 33+, explicit SDR sampling only) with independent toolbar glass lenses, a surface-only glass back button for fixed workspaces, a liquid-glass bottom dock with haptic feedback, and a live 19-parameter glass editor.
- **ALWave audio spectrum**: Added the standalone `alwave` module providing the Kotlin `CapsuleSpectrumView`, `FuyaoALWave` panel, and `FuyaoALWaveSettings` tuning controls without declaring microphone permissions in the library.
- **Interactive Catalog app**: Added the companion Catalog app (`ing.fuyaoskyrocket.ui.catalog`, `27`) indexing 103 UI behaviors across all 11 themes (1,133 mappings) with search, filters, editable examples, local theme comparison, and an ALWave spectrum demo with offline voice/sweep sources and optional microphone capture.
- **Shared APK packaging, diagnostics, and CI**: Added signed Release and Beta build types with four ABI splits (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) plus universal APKs, per-invocation build counters, debug-only ribbon and secure scrollable crash reports (`diagnostics`), and GitHub Actions verification and tag-triggered release publishing (`vY.M.P`).
- **Registry and maintenance tooling**: Added single-source component registry generation and verification (`registry/components.json`), vintage asset manifest auditing (`tools/assets.py`), ALWave source verification (`tools/alwave.py`), isolated four-app consumer checks (`tools/consumers.py`), and read-only/validated upstream dependency management (`checkUpstream`, `updateUpstream`, `rollbackUpstream`).

### Compatibility and limitations

- Requires Android 8.0 (API 26) or later at runtime; library builds target Android SDK `37.2` (`37.0` for `core`), Build Tools `37.0.0`, Kotlin `2.4.21`, AGP `9.5.3`, Compose BOM `2026.12.00`, Miuix `0.9.5-rc06`, and JDK 17+.
- RenderEffect progressive top-edge blur and liquid-glass navigation require Android 13 (API 33) or later; Android 12 uses a layered blur fallback, and plain navigation works without visual effects on all supported API levels. Glass sampling is restricted to explicitly registered SDR layers and never samples HDR originals, video, or export canvases.
- Library artifacts publish to the local staging Maven repository (`build/repository`); no public Maven repository is configured.
- Local builds default to signed Release APKs. Pushes to `main`, `beta`, `beta/**` or `vY.M.P-beta…` tags build only signed, debuggable Beta APKs as Actions artifacts. Only stable `vY.M.P` tags enter the release workflow.
- Multiple open-source licenses apply across modules (`AGPL-3.0-only`, `GPL-3.0-only`, `Apache-2.0`, `MIT`, and AOSP notices). Review `NOTICE` and `LICENSES/` before redistributing artifacts.
