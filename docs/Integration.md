<p align="center">English | <a href="Integration_ZH.md">简体中文</a></p>

# Integration, Local Publishing, and Acceptance

Related: [Overview](../README.md) · [App Design & Page Rules](AppDesign.md) · [Component Index](Components.md)

Follow the [shared Android integration contract](../skills/fuyao-app-ui/SKILL.md#android-contract) whenever adding or updating a consuming app, and verify each applicable behavior inside the real host screen.

## Local Maven Publishing & Consumer Trials

The five UI modules publish under group `ing.fuyaoskyrocket.ui` (`core`, `ui`, `mochi`, `liquidglass`, `alwave`) with matching versions into local `build/repository`. Always consume via Gradle coordinates so transitive dependencies, the Compose BOM, and Android resources resolve together—dropping in a standalone AAR will miss required modules.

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

The runner verifies compile and runtime miuix versions, resolved library versions, the host motion policy, predictive back declarations, Keyboard’s `alwave` dependency, Release builds, launcher themes, minimum SDK, packaged language configuration and APKs. Generated directories under `build/consumers/` omit the app’s private signing configuration and build counter. Installing these APKs can cause a downgrade or signature mismatch. Delete only the generated trial directory after validation.

### Settings transitions

Register string or typed routes with `fuyaoPage` and install `SettingsPages` in the same `FuyaoNavHost`. A synchronous push from `FuyaoNavigationPreference`, `FuyaoListRow` or `AppRow.Link` links the selected row to the new entry. For a row with multiple actions, wrap the row in `NavigationTitleSource`, invoke the supplied open callback and attach `Modifier.linkTitle()` to its label. Use `UnlinkedTitle` for a secondary pane heading. External links, dialogs, same-page selections and rejected requests leave no entry.

The back preference applies only to pops. The `transition` callback selects a shared-element entrance on pushes. Previewing a page preserves drafts and scroll position without reauthorizing, saving or importing. Use `rememberTabSelection`, `DisclosureContent`, `MotionPanel` and `animateListRow` for common controls. Builds run `lintFuyaoMotion` on app sources and animation resources. Hosts retain conditional back guards and system splash icons.

Attach transitions to the primary text only. Keep the visible source mounted until navigation confirms the next entry. A missing heading or unsuccessful match falls back to a normal fade. Beta logs matching, bounds and progress under `FuyaoTitle` without recording labels or route parameters.

After staging the library, run `./gradlew -p tools/title-tests testDebugUnitTest`. Add `-PfuyaoRepository=<repository URI>` for an isolated staging directory. This separate JVM host checks the label, the heading at 25%, 50% and 75%, the settled heading, gesture cancellation and preview closure. Check glyph visibility, clipping and GPU effects on hardware.

### Mochi integration and rollback

Publishing `:ui` also stages its matching `:mochi` runtime dependency. Hosts continue to use `ui` or `liquidglass` without an extra upstream AAR. To test unpublished sources, append `-PfuyaoStagingRepository=<file URI of an isolated directory>` to the command above and use the same URI for the host’s `-PfuyaoRepository`. Check resolved compile and runtime versions. Align older dependency pins in the trial checkout. Remove the isolated directory after verification.

Handle `FuyaoStyle.MOCHI`, `ThemeFamily.MOCHI`, and `AppControlFamily.Mochi` in exhaustive branches before upgrading. Hosts with their own enums should build `ThemeCatalog` from the intersection of supported names. On failure or rollback, use the default temporarily and preserve `style` and `last_variant.MOCHI`.

The [compatibility module](../mochi/build.gradle.kts) compiles the verified 0.7.0 sources and takes only resources and consumer rules from the upstream AAR. It adapts MaterialKolor 6 imports, Compose nativePaint and row line limits. It excludes the separately licensed glass implementation listed in the [upstream notices](../LICENSES/Mochi-THIRD-PARTY-NOTICES.md) and uses scoped Mochi backdrops and blur with Kyant refraction. Review the notices, source layout and colour tests before updating.

### Four-App Integration Boundaries

| Host | Integrated via FuyaoUI | Kept in host |
| --- | --- | --- |
| **Locale** | Apps, System Languages, Configs, and Settings share one pager plus native tabs, dock, or rail across all 13 styles (search, lists, language rows, pickers, About, transitions). | Single controller, stable theme IDs, appearance transactions, language drafts, privileged operations, tiles, and attribution. |
| **Photos** | Map, Cards, Metadata, Colors, and Settings share the pager; settings, lens pages, import cards, export quality, and About use library controls. | Map unavailable placeholder, HDR/video/editing/export ownership, explicit SDR-only sampling, and shared elements for full-screen photos and lens names. |
| **Color** | `FuyaoGlassActivity` generates Settings and About; fixed 48 dp title, 9 color-space tabs, scrollable results, and photo info sheet use library components. | Color sampling, loupe, image viewport, wide gamut, and fold geometry; only results scroll; no primary dock. |
| **Keyboard** | Launcher and IME settings share splash timing; first install, setup, preferences, sliders, dialogs, preview tabs, and About use library UI. | Typed Compose business routes, Rime deployment, clipboard privacy, keycap skins, voice input, and IME service; IME system bar stays independent. |

Key host notes:

- `FuyaoGlassNavigation` supplies top glass buttons and an optional dock (pass the exact same destination list to navigation and settings; all hosts expose a separate toolbar toggle, even without a dock).
- Locale uses `SettingsPages` with its own preference commits/error handling; Photos installs settings routes into its graph; Keyboard embeds `FuyaoSettings` during setup and mounts `SettingsPages` in its typed graph after initialization; Color and Catalog use the full app entry point. Catalog offers 13 styles. Each host offers only styles supported by both the app and its resolved library.
- The new `FuyaoStyle.MIUIX_OS4` shares `ThemeFamily.MIUIX` with `MIUIX`. Update exhaustive `when` expressions and persist enum names.
- `ui` restricts the OS4 renderer to API 33+ and scopes the [library manifest](../ui/src/main/AndroidManifest.xml) merge exception to `miuix-blur`. On upgrades, recheck the Glass and Blur minimum SDKs, platform calls, merged host manifests and the Android 8 fallback test.
- Keep miuix compile/runtime versions aligned (Locale pairs matching UI/symbol/blur artifacts with KSP-only Kotlin metadata; Photos uses the shared MaterialKolor palette).
- Photos and Locale build a debuggable Beta package via `:app:assembleDebug`. Check the package ID, ABI, signer, and version code before manual installation. Never uninstall or force a downgrade over user data.

## Shared Controls & Upgrade Checks

- **Business controls**: Keep state and callbacks in the host. Use `FuyaoFormField` (keyboard options & validation), `FuyaoValueTable` (compact tables), `FuyaoValueSheet` (standalone panels), and `FuyaoSheetViewport` (inside native save sheets). Apply title height and bottom clearance to list `contentPadding` once.
- **About & motion**: Bind one `About` model (`version`, `projectUrl`, `features`, `usage`, `buildInfo`, `credits`, `sections`, `licenses`, `loadLibraries`); check search, grouping, multi-license display, and scroll restoration. Pass host-specific gestures/effects through `SettingsPages.motionOptions`.
- The APK plugin supplies the product version, application commit and build timestamp. About reads the remaining fields from the installed package and formats time in the app language and local time zone. For a source archive, pass the verified full hash via `-PbuildCommitHash`. Without a known revision the hash row stays hidden. `-PbuildTimestamp` accepts epoch milliseconds.
- **ALWave**: Built from a pinned Kotlin snapshot with no sibling checkout required for normal builds. Confirm only explicit consumers bundle the analyzer and declare recording permissions.
- **API compatibility**: Recompile consumers against matching versions of all four modules. Obtain `SettingsScope` via `FuyaoSettings` or `SettingsPages.rows(entry)` (internal constructor changed). Update exhaustive `when` branches for `SettingsItem.Language` and `BackAnimation.Disabled` (both appended at the end so existing ordinals stay stable).

## Vintage resources

Hosts reference `ing.fuyaoskyrocket.ui.R` for the shared files in `ui/src/main/res`. Run `python3 tools/assets.py` to verify all 2,682 files. The [manifest](assets/manifest.json) records origins, digests, licensing, namespace changes and XML conversions. The importer in `tools/import_android_theme.py` reproduces the source layouts under `build/theme-import` without changing runtime files. The historical import revision in `tools/assets.py` stays independent of the application revisions.

<a id="packaging"></a>
## Packaging and releases

Publishing `core` also stages the APK plugin and the `diagnostics` library. Distribute the entire `build/repository` directory. The `ing.fuyaoskyrocket.ui.apk` plugin builds four ABI splits and a universal APK. Select files from `output-metadata.json`. All outputs in one invocation share one reservation. Preserve each main checkout’s `.build-counter`. On a fresh machine use `-PfuyaoBuildFloor=<minimum sequence>` to continue above previous builds.

| Type | Package suffix | Signing and purpose |
|---|---|---|
| release | None | Release key, production |
| debug | .beta | Independent development key, Beta label |

Use signed Beta APKs (the Gradle debug variant) for local development. Select Release explicitly for production builds. Pushes to `main`, `beta`, `beta/**` or `vY.M.P-beta…` tags build only signed, debuggable Beta APKs as Actions artifacts. Only stable `vY.M.P` tags enter the release workflow. Run `./gradlew :catalog:assembleDebug`, then `python3 tools/android_ci.py check FuyaoUI . beta` with `ANDROID_HOME` set. Local development certificate fallback is for testing only.

### Integration and release checkpoints

Follow [Catalog](../catalog/build.gradle.kts) and set `fuyaoApk.productVersion` to the full SemVer. The Gradle root [build-baseline.properties](../build-baseline.properties) holds the previous production version, build number, lifetime counter and version code. Use `fuyaoApk.baselineFile` to supply those fields from a shared configuration. A local migration checkpoint does not prove publication.

The plugin locks one reservation per invocation. For previous serial r and batch k, n=r+k−1. Beta joins the existing train, marker 9 and n. A standalone `assembleRelease` or `bundleRelease` after a product bump promotes the latest reserved batch. A paired invocation creates a Beta and Release together. The target minor determines production letters, starting with A for 0, B for 1, Z for 25 and AA for 26. A train cannot regress within a year. A patch uses n (at least r+1), including when correcting a historical letter. Minor and annual releases use the batch count. An annual release advances the generation and resets the letters to A. Local Release rehearsals without a product change use n+1.

APK `versionName` stores the Build Number. FuyaoUI About shows the product version from the plugin followed by the installed build in parentheses. Android uses `versionCode` for update ordering. Its last five digits encode the numeric suffix including the Beta marker. Divide the last production code by 100000, round down and advance one block for Beta and local rehearsals, two for promoted releases. Ensure increasing codes per application ID. Plan a migration before n exceeds 9999 or a code exceeds 2100000000.

After verifying publication, update `LAST_VERSION`, `LAST_BUILD`, `LAST_COUNTER` and `LAST_CODE` from the same release. The reserved counter is the prior checkpoint plus n−r+1. Keep `.build-counter` across retries.

Before tagging, run `python3 tools/android_ci.py baseline FuyaoUI . --tag vY.M.P` from FuyaoUI with the actual target tag. For other hosts, substitute their GitHub repository name and checkout root. Using the authenticated GitHub CLI, this verifies the latest production release against its tagged source, all APK names and published checksums. A stale checkpoint or a version regression stops publication. After publication, replace `--tag vY.M.P` with `--write`, review the four updated fields and commit them. The command preserves historical identifiers, the Apple counter and local reservations.

### GitHub Actions

Manual runs default to Beta and also support Release or both. Only the signing step receives the selected channel credentials. A stable tag publishes signed Release and Beta APKs and SHA256SUMS after version validation. Keyboard also checks draft attachments, commit, native libraries and digests.

Configure two identities per application repository. Keep keys out of Git and credentials out of logs.

| GitHub setting | Release | Beta |
|---|---|---|
| Secret, Base64 keystore | RELEASE_KEYSTORE_BASE64 | DEBUG_KEYSTORE_BASE64 |
| Secret, store password | RELEASE_STORE_PASSWORD | DEBUG_STORE_PASSWORD |
| Secret, alias | RELEASE_KEY_ALIAS | DEBUG_KEY_ALIAS |
| Secret, private key password | RELEASE_KEY_PASSWORD | DEBUG_KEY_PASSWORD |
| Variable, certificate SHA-256 | RELEASE_CERT_SHA256 | DEBUG_CERT_SHA256 |

CI signs after compilation and checks the manifest, certificate, ABI set, debug components and 16 KB alignment. Missing credentials, unexpected fingerprints and identical keys stop delivery. Set the `ANDROID_BUILD_BASE` repository variable to the highest allocated sequence before starting or replacing a workflow. The run number advances the checkpoint and adds to the configured base as an additional floor. Verify update compatibility with existing installations.

<a id="app-language"></a>
## App Language

`FuyaoApp`, `FuyaoSettings`, and `SettingsPages.rows(entry).Content()` place **App language** first under Personalization. In custom layouts, add `Item(SettingsItem.Language)` or `FuyaoAppLanguagePreference()` once. The row hides automatically if the host declares fewer than two languages—translations from dependency libraries never add extra options.

Use `FuyaoAppLanguagePreference(showRegionFlags = true)` to show regional flags. A language without a region uses the likely region from ICU for its marker only. The stored tag stays unchanged. Supply `FuyaoLocaleBadge` through `optionLeading` in `FuyaoChoicePreference` to mark the current value and each option in a language list. The selection takes effect after the sheet closes.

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

- **Read-only checks**: `checkUpstream` writes only generated outputs—`build/upstream/report.json` (separating host declarations from lockfile resolutions) and `catalog/build/generated/updates/affected.txt` (used to filter affected components in Catalog). It combines [host dependency records](../registry/host-dependencies.json) with registered library, test, and compiler coordinates (`hosts` and `transitive` groups add extra detail; host-only rows are informational). Failed or offline runs preserve the reason and last known result and cannot authorize an update.
- **Applying updates**: Run `./gradlew updateUpstream -Pversions=GROUP=VERSION` (comma-separated for multiple groups) using values from a fresh online check. By default this prints a dry-run diff. Add `-PapplyUpdate=true` to validate in a temporary copy and update only the version catalog, regenerated index, checksum metadata, and lockfiles (add `-PcrossMajor=true` for major bumps). Compose follows its BOM; miuix checks all registered artifacts. Always inspect dependency/API diffs and verify upstream provenance for any updated Gradle checksums.
- **Rollback**: Failed validation leaves source files untouched. While `build/upstream` rollback state exists, `./gradlew rollbackUpstream` reverts the last applied update (refusing to overwrite newer manual edits). None of these tasks commit, push, or upload artifacts.

## Acceptance Checklist

Build verification, device QA, and release publication are tracked separately (target specs live in [AppDesign.md](AppDesign.md) and [docs/组件映射.csv](组件映射.csv)). Before shipping:

- **API & system coverage**: Check launch icons, day/night handoff, and single-intent handling on API 26, 30, 31, and 33+; verify real text shaping, switch dragging, focus restore, RTL, large fonts, folding screens, rotation, and reduced motion.
- **Top edge & scrolling**: Scroll high-contrast rows behind the status bar and confirm the topmost pixel retains the blurred backdrop; check title spacing, toolbar buttons, area outside the dock, first/last row reachability, rapid dock reversal, HDR isolation, and export pixel equivalence.
- **Catalog style matrix**: Open a scrolled component and compare across Classic bottom panel, Holo contextual bar, KitKat dark action bar, Lollipop toolbar, Material 2 rows, Material You groups, Expressive segmented lists, and native miuix preferences. Check vintage fonts (Latin, digits, CJK fallback, restart persistence) and predictive back (partial drag → cancel → complete drag preserves drafts and scroll position).
- **Navigation, Preview & Glass**: Swipe across Components, Scenes, and Settings (quick reversal, cancel, independent scroll positions); verify local style/reminder edits in Scenes never mutate app style or splash duration; check glass defaults, edits, comparison, reset, cancel, and restart restore; verify heading/dock alignment in Colors and Grid previews.
- **Haptics & feedback**: Fling the long Components list to both edges (and leave/return) checking system haptic settings and short-page silence; verify MD3 icons, switch glyphs, dynamic color, restricted palettes, all 7 back transitions + disabled mode, collapsing title, empty search feedback, and glass tab ticks (ticks on accepted taps and cell crossings only; silent on reselect, restore, and animation settle; accessibility selection updates on settle).
- **Rollback safety**: Keep original host commits intact. If QA fails, discard the trial directory and stay on the previous dependencies—never wipe unknown preference values or user drafts.

## Single deletion and reordering

Call `rememberDeleteEffects(rows.map { it.id })` outside the list. Attach `Modifier.deleteViewport(effects)` to the scroll viewport and `Modifier.deleteRow(effects, row.id)` before row backgrounds and clipping. After confirmation call `effects.capture(row.id)` with optional `category` and `brand` colors, then perform the mutation immediately. Fixed colors default to the host’s `@color/fuyao_delete_brand`. Use `effects.cancel(row.id)` on failure or undo. Removing the stable ID starts the effect and restoring it cancels it. Supply authoritative membership even while loading or filtering. Keep swipe and batch operations separate.

For a closing preview, keep `deleteViewport` on the container shared by the image and empty state. After confirming the current session and image, call `effects.capturePreview(id, boundsInWindow) { snapshot }` with an independent SDR copy of the visible preview. Never read HDR originals, video, private surfaces or export canvases. Close the session immediately. Removal of the ID starts one effect. Call `cancel(id)` on workspace changes or reimport. This path leaves adjacent rows alone and makes no file deletion announcement.

In native grids disable Compose recording with `privateContent = true`, verify the binding before calling `captureView(id, child, privateContent)`, and forward pixel scroll deltas. Always use true for private data. Each viewport supports three concurrent full effects. Burn, Plume and heat require hardware acceleration on Android 13 or newer. Disabling system animation removes the row immediately.

Group keyed reorder rows in `FuyaoReorderGroup`. Check reversal, cancellation, one-step moves, accessibility actions and undo on the Catalog rows page.

For multi-row dragging, pass the page scroll state and its content padding to `FuyaoReorderGroup`. Attach its viewport modifier to the scrolling page. Use `FuyaoReorderRow` with a stable key, summary and leading grip. The grip handles drag and accessibility actions independently of taps and long presses on the row. Apply the relative move once on release. Cancellation leaves the order unchanged.
