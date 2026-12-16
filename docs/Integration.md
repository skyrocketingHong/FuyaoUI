<p align="center">English | <a href="Integration_ZH.md">简体中文</a></p>

# Integration, Local Publishing, and Acceptance

Related: [Overview](../README.md) · [App Design & Page Rules](AppDesign.md) · [Component Index](Components.md)

Follow the [shared Android integration contract](../skills/fuyao-app-ui/SKILL.md#android-contract) whenever adding or updating a consuming app, and verify each applicable behavior inside the real host screen.

## Local Maven Publishing & Consumer Trials

All four modules publish under group `ing.fuyaoskyrocket.ui` (`core`, `ui`, `liquidglass`, `alwave`) with matching versions into local `build/repository`. Always consume via Gradle coordinates so transitive dependencies, the Compose BOM, and Android resources resolve together—dropping in a standalone AAR will miss required modules.

- **SDK requirements**: `compileSdk 37.2` for UI modules (`37.0` for `core` alone); `minSdk 26` across all libraries.

Each application owns its integration. Place FuyaoUI, FuyaoLocale, FuyaoPhotos, FuyaoColorPicker and Keyboard under the same parent. Run this command in FuyaoUI before the first app build and after updating the library.

```sh
./gradlew :core:publishReleasePublicationToStagingRepository :ui:publishReleasePublicationToStagingRepository :liquidglass:publishReleasePublicationToStagingRepository :alwave:publishReleasePublicationToStagingRepository
```

**Build APKs for device installation in the app’s primary checkout.** Apps default to the sibling `FuyaoUI/build/repository`. To supply another Maven location, pass `-PfuyaoRepository=<repository URI>`. Locale and Photos each maintain a persistent build counter. Verify the application ID, signing certificate and ABI before installing an update. The version code must equal or exceed the installed one. Also check Keyboard’s source commit in its build metadata.

The following commands run isolated checks. Supply `--sources <dir>` to change the parent directory or `--repository <dir>` to test another local Maven repository.

```sh
python3 tools/consumers.py FuyaoLocale
python3 tools/consumers.py FuyaoPhotos
python3 tools/consumers.py FuyaoColorPicker
python3 tools/consumers.py Keyboard
```

The [trial runner](../tools/consumers.py) reads pinned commits that already contain the integration. After validating changes in an app, update its entry in `PINS`. Keyboard uses a detached local checkout so the build metadata records its Git `HEAD`. The [ALWave source and audio revisions](../tools/alwave.py) are pinned separately.

The runner verifies compile and runtime miuix versions, the three common artifacts, Keyboard’s `alwave` dependency, Release builds, launcher themes, minimum SDK, packaged language configuration and APKs. Generated directories under `build/consumers/` omit the app’s private signing configuration and build counter. Installing these APKs can cause a downgrade or signature mismatch. Delete only the generated trial directory after validation.

### Four-App Integration Boundaries

| Host | Integrated via FuyaoUI | Kept in host |
| --- | --- | --- |
| **Locale** | Apps, System Languages, Configs, and Settings share one pager plus native tabs, dock, or rail across all 11 styles (search, lists, language rows, pickers, About, transitions). | Single controller, stable theme IDs, appearance transactions, language drafts, privileged operations, tiles, and attribution. |
| **Photos** | Map, Cards, Metadata, Colors, and Settings share the pager; settings, lens pages, import cards, export quality, and About use library controls. | Map unavailable placeholder, HDR/video/editing/export ownership, explicit SDR-only sampling, and shared elements for full-screen photos and lens names. |
| **Color** | `FuyaoGlassActivity` generates Settings and About; fixed 48 dp title, 9 color-space tabs, scrollable results, and photo info sheet use library components. | Color sampling, loupe, image viewport, wide gamut, and fold geometry; only results scroll; no primary dock. |
| **Keyboard** | Launcher and IME settings share splash timing; first install, setup, preferences, sliders, dialogs, preview tabs, and About use library UI. | Fragment business routes, Rime deployment, clipboard privacy, keycap skins, voice input, and IME service; IME system bar stays independent. |

Key host notes:

- `FuyaoGlassNavigation` supplies top glass buttons and an optional dock (pass the exact same destination list to navigation and settings; single-workspace apps expose only the toolbar toggle).
- Locale uses `SettingsPages` with its own preference commits/error handling; Photos installs settings routes into its graph; Keyboard embeds `FuyaoSettings` both before and after initialization; Color and Catalog use the full app entry point. All four apps and Catalog offer all 11 themes.
- Keep miuix compile/runtime versions aligned (Locale pairs matching UI/symbol/blur artifacts with KSP-only Kotlin metadata; Photos aligns MaterialKolor to `6.1.0`).
- To benchmark Photos or Locale with Release shrinking under the Debug package ID, run `-PfuyaoOptimizedPreview=true :app:assembleDebug`. Check package ID, ABI, signer, and versionCode before manual installs—never uninstall or downgrade over user data.

## Shared Controls & Upgrade Checks

- **Business controls**: Keep state and callbacks in the host. Use `FuyaoFormField` (keyboard options & validation), `FuyaoValueTable` (compact tables), `FuyaoValueSheet` (standalone panels), and `FuyaoSheetViewport` (inside native save sheets). Apply title height and bottom clearance to list `contentPadding` once.
- **About & motion**: Bind one `About` model (`version`, `projectUrl`, `sections`, `licenses`, `loadLibraries`); check search, grouping, multi-license display, and scroll restoration. Pass host-specific gestures/effects through `SettingsPages.motionOptions`.
- **ALWave**: Built from a pinned Kotlin snapshot with no sibling checkout required for normal builds. Confirm only explicit consumers bundle the analyzer and declare recording permissions.
- **API compatibility**: Recompile consumers against matching versions of all four modules. Obtain `SettingsScope` via `FuyaoSettings` or `SettingsPages.rows(entry)` (internal constructor changed). Update exhaustive `when` branches for `SettingsItem.Language` and `BackAnimation.Disabled` (both appended at the end so existing ordinals stay stable).

## Vintage resources

Hosts reference `ing.fuyaoskyrocket.ui.R` for the shared files in `ui/src/main/res`. Run `python3 tools/assets.py` to verify all 2,682 files. The [manifest](assets/manifest.json) records origins, digests, licensing, namespace changes and XML conversions. The importer in `tools/import_android_theme.py` reproduces the source layouts under `build/theme-import` without changing runtime files. The historical import revision in `tools/assets.py` stays independent of the application revisions.

<a id="app-language"></a>
## App Language

`FuyaoApp`, `FuyaoSettings`, and `SettingsPages.rows(entry).Content()` place **App language** first under Personalization. In custom layouts, add `Item(SettingsItem.Language)` or `FuyaoAppLanguagePreference()` once. The row hides automatically if the host declares fewer than two languages—translations from dependency libraries never add extra options.

1. Declare shipped locales in `res/xml/locales_config.xml`:

```xml
<locale-config xmlns:android="http://schemas.android.com/apk/res/android">
    <locale android:name="zh-CN" />
    <locale android:name="en" />
</locale-config>
```

2. Wire the config into `<application>` (Android 13+ uses `LocaleManager.applicationLocales`; Android 8–12L reads the same XML via metadata; selecting **Follow system** clears the override):

```xml
<application xmlns:android="http://schemas.android.com/apk/res/android"
    android:localeConfig="@xml/locales_config">
    <meta-data android:name="ing.fuyaoskyrocket.ui.LOCALES"
        android:resource="@xml/locales_config" />
</application>
```

3. `FuyaoActivity` and `FuyaoGlassActivity` handle legacy UI context automatically. Other hosts must wrap each activity's base context:

```kotlin
import android.content.Context
import androidx.activity.ComponentActivity
import ing.fuyaoskyrocket.ui.component.fuyaoLanguageContext

class HostActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.fuyaoLanguageContext())
    }
}
```

- Locale uses `Content { FuyaoAppLanguagePreference(onSelected = commit) }` to keep its commit transaction (`null` tag = Follow system; fires after dismissal). Previews pass `languages`, `selected`, and a local callback.
- Keep system-wide language management, other apps' preferences, and Keyboard input schemas independent.
- Test first open, cancel, reselect, switch, restart, and Follow system; verify switching between MD3 and miuix preserves route, active tab, and scroll position (keep controllers outside theme-replaced containers). For App Bundles, either disable language splits or install the requested language split before switching.

<a id="updates"></a>
## Dependency Updates

```sh
./gradlew checkUpstream
./gradlew checkUpstream -Pgroups=miuix,compose
./gradlew --offline checkUpstream -Pgroups=miuix
python3 tools/test_upstream.py
```

- **Read-only checks**: `checkUpstream` writes only generated outputs—`build/upstream/report.json` (separating host declarations from lockfile resolutions) and `catalog/build/generated/updates/affected.txt` (used to filter affected components in Catalog). It combines [docs/上游版本快照.md](上游版本快照.md) with registered library, test, and compiler coordinates (`hosts` and `transitive` groups add extra detail; host-only rows are informational). Failed or offline runs preserve the reason and last known result and cannot authorize an update.
- **Applying updates**: Run `./gradlew updateUpstream -Pversions=GROUP=VERSION` (comma-separated for multiple groups) using values from a fresh online check. By default this prints a dry-run diff. Add `-PapplyUpdate=true` to validate in a temporary copy and update only the version catalog, regenerated index, checksum metadata, and lockfiles (add `-PcrossMajor=true` for major bumps). Compose follows its BOM; miuix checks all registered artifacts. Always inspect dependency/API diffs and verify upstream provenance for any updated Gradle checksums.
- **Rollback**: Failed validation leaves source files untouched. While `build/upstream` rollback state exists, `./gradlew rollbackUpstream` reverts the last applied update (refusing to overwrite newer manual edits). None of these tasks commit, push, or upload artifacts.

## Acceptance Checklist

Build verification, device QA, and release publication are tracked separately (target specs live in [FuyaoUI设计与实施方案.md](../FuyaoUI设计与实施方案.md) and [docs/组件映射.csv](组件映射.csv)). Before shipping:

- **API & system coverage**: Check launch icons, day/night handoff, and single-intent handling on API 26, 30, 31, and 33+; verify real text shaping, switch dragging, focus restore, RTL, large fonts, folding screens, rotation, and reduced motion.
- **Top edge & scrolling**: Scroll high-contrast rows behind the status bar and confirm the topmost pixel retains the blurred backdrop; check title spacing, toolbar buttons, area outside the dock, first/last row reachability, rapid dock reversal, HDR isolation, and export pixel equivalence.
- **Catalog style matrix**: Open a scrolled component and compare across Classic bottom panel, Holo contextual bar, KitKat dark action bar, Lollipop toolbar, Material 2 rows, Material You groups, Expressive segmented lists, and native miuix preferences. Check vintage fonts (Latin, digits, CJK fallback, restart persistence) and predictive back (partial drag → cancel → complete drag preserves drafts and scroll position).
- **Navigation, Preview & Glass**: Swipe across Components, Preview, and Settings (quick reversal, cancel, independent scroll positions); verify local style/reminder edits in Preview never mutate app style or splash duration; check glass defaults, edits, comparison, reset, cancel, and restart restore; verify heading/dock alignment in Colors and Grid previews.
- **Haptics & feedback**: Fling the long Components list to both edges (and leave/return) checking system haptic settings and short-page silence; verify MD3 icons, switch glyphs, dynamic color, restricted palettes, all 7 back transitions + disabled mode, collapsing title, empty search feedback, and glass tab ticks (ticks on accepted taps and cell crossings only; silent on reselect, restore, and animation settle; accessibility selection updates on settle).
- **Rollback safety**: Keep original host commits intact. If QA fails, discard the trial directory and stay on the previous dependencies—never wipe unknown preference values or user drafts.
