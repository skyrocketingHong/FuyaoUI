# Integration and acceptance

[Overview](../README.md) · [中文](Integration_ZH.md) · [Component sources](Components.md)

Use the [shared Android integration and acceptance rules](../skills/fuyao-app-ui/SKILL.md#android-contract) when adding or changing a consuming app. Verify each applicable behavior in the host page.

[Application integration and page placement](AppDesign.md)

## Local consumption

The group is `ing.fuyaoskyrocket.ui`. The three artifacts are `core`, `ui` and `liquidglass`, with matching versions. The bundled Gradle publications target only `build/repository`. Use the coordinates through Gradle so that transitive dependencies, the Compose BOM and resources resolve together. A single copied AAR is insufficient. Applications using UI need compile SDK 37.2. Core alone uses 37.0. All libraries declare min SDK 26.

For the integration exercise, place the four original repositories and AppleLikeWavesKotlin under a shared parent with FuyaoUI. The [runner](../tools/consumers.py) pins the source revisions and accepts an alternate parent via `--sources`. It reads Git snapshots, omits private configuration, applies [the patches](../integrations) in fresh directories and compares miuix compile and runtime versions, checks all three artifacts and verifies the Release build, entry themes, minimum SDK and outputs. Keyboard needs a local detached checkout because its metadata plugin reads Git HEAD. Its metadata identifies the base revision. The patch is an additional input.

```sh
./gradlew :core:publishReleasePublicationToStagingRepository :ui:publishReleasePublicationToStagingRepository :liquidglass:publishReleasePublicationToStagingRepository
python3 tools/consumers.py FuyaoLocale
python3 tools/consumers.py FuyaoPhotos
python3 tools/consumers.py FuyaoColorPicker
python3 tools/consumers.py Keyboard
```

The runner prints the working directory under `build/consumers`. Keep the dependency report and APK metadata together for inspection. A failed patch, unresolved coordinate, changed minimum SDK or wrong startup activity fails the run. Remove only the corresponding generated directory to discard a trial. The source repositories, installed apps, build counters and user data are untouched. Isolated builds may reuse initial build numbers and local debug certificates. Never distribute these APKs as production updates.

| Host | Integrated surfaces | Preserved responsibilities |
|---|---|---|
| Locale | Apps, system languages, configurations and settings share a pager and native tabs, dock or rail. All eleven styles use shared controls for search, lists, language rows, choices, About and navigation. | One controller, stable style IDs, appearance transactions, language drafts, privileged operations, tiles and attribution. |
| Photos | Map, Cards, Metadata, Colors and Settings share the pager. Settings, lens screens, import cards, export quality and About use library controls. | Map retains its unavailable state. The host owns HDR, video, editing and export. Only explicit SDR layers are sampled. Full-screen photos and lens names retain shared elements. |
| Color | `FuyaoGlassActivity` generates settings and About. A fixed 48 dp title, nine color-space tabs, scrollable results and the photo info sheet share the library. | Retain sampling, magnification, image bounds, wide gamut and fold geometry. Only results scroll. No primary dock. |
| Keyboard | Launcher and IME settings share splash timing. First install, setup, preferences, range controls, dialogs, preview tabs and About use the library. | Fragment business routes, schema installation, clipboard privacy, keycap skins, voice and input service remain in the app. The IME system bar stays independent. |

`FuyaoGlassNavigation` supplies toolbar lenses and an optional dock. Pass the same real destinations to navigation and settings. Single-workspace apps expose only the toolbar switch. Locale uses `SettingsPages` with its own preference commits and error handling. Photos installs these destinations in its existing graph. Keyboard embeds `FuyaoSettings` before and after initialization. Color and Catalog use the application entry point. Color, Photos and Keyboard expose Material You, Material 3 Expressive and miuix.

Keep the miuix compile and runtime APIs aligned. Locale uses compatible UI, symbol and blur artifacts. Its Kotlin metadata reader belongs only to KSP. Photos uses MaterialKolor 6.1.0. These build changes live in the integration patches. To profile Photos or Locale with release optimizations and the debug identity, run `-PfuyaoOptimizedPreview=true :app:assembleDebug`. Regular Release retains the original application ID. Check package, ABI, signer and version code before installation. Keep the installed app and data intact on mismatch.

<a id="updates"></a>
## Dependency updates

```sh
./gradlew checkUpstream
./gradlew checkUpstream -Pgroups=miuix,compose
./gradlew --offline checkUpstream -Pgroups=miuix
python3 tools/test_upstream.py
```

Checks write only generated files. `build/upstream/report.json` separates host declarations from local lock resolutions. `catalog/build/generated/updates/affected.txt` feeds the updates filter on the next Catalog build. The full check combines the [host snapshot](上游版本快照.md) with registered library, test and compiler coordinates. Select `hosts` or `transitive` for an additional report. Host-only entries are informational. A failed or offline check records the reason and last known result and cannot authorize an update. Rerun the relevant online check before selecting versions.

Use `./gradlew updateUpstream -Pversions=GROUP=VERSION` with values from the most recent successful check. Separate multiple selections with commas. The default task prints a diff. Explicitly adding `-PapplyUpdate=true` validates a temporary tree and installs only the version catalog, regenerated index, checksum metadata and locks. Major changes also require `-PcrossMajor=true`. The Compose group follows the BOM. miuix checks all its registered artifacts. Inspect the dependency and public API differences before merging. New hashes generated by Gradle record observed bytes and still require provenance review.

A failed validation leaves sources unchanged. `./gradlew rollbackUpstream` restores the last applied change while the rollback data in `build/upstream` still exists. The task refuses to overwrite later edits to affected files. No task commits, pushes or uploads artifacts.

## Acceptance

Scroll high-contrast rows behind the status bar. The top pixel must retain the blurred backdrop. Check title spacing, toolbar actions, the area outside the dock, interrupted swipes, scale cancellation and the release phase.

The [design](../FuyaoUI设计与实施方案.md) and [mapping](组件映射.csv) describe target behavior. Build evidence, interactive acceptance and publication are separate. Verify launch icons, day/night handoff and single intent processing on supported APIs, including API 26, 30, 31 and 33+. Check real text shaping, switch dragging, focus restoration, RTL, large fonts, folding features, rotation and motion reduction. Scroll each viewport in both directions and inspect the first and last rows. Exercise rapid dock reversal, rejected navigation, HDR isolation and export pixel equivalence. Compare startup, package size, memory and frame times on identical devices and ABIs before selecting a production package.

In Catalog, open an example after scrolling and compare the same example across styles. Check the classic bottom selection panel, Holo contextual actions, KitKat dark action bar, Lollipop toolbar, Material 2 rows, Material You groups, Expressive segmented lists and native miuix preferences. Compare sheet and page insets separately. Switch the vintage font setting, inspect Latin text, digits and fallback glyphs, then restart. On supported systems drag back partway, cancel, then complete a second gesture. The current draft and the previous list position must survive.

In Catalog, swipe across Components, Preview and Settings. Test quick reversal, cancellation and independent scroll positions. Inspect status and gesture regions and long titles in Appearance and About across themes. Check glass defaults, edits, comparison, reset, cancellation and restart restoration.

Switch styles and edit the sample reminder in Preview. Confirm that the app style and splash duration stay unchanged. Inspect the component duration chooser, expanded details and final style option. Open Appearance, Accent color, Customize liquid glass and About in succession after returning to Settings. Compare the heading, dock and pattern alignment in Colors and Grid.

Fling the long Components list from the middle to both edges. Leave an edge and return to it. Check system haptic settings, short pages and repeated edge contact. Inspect Material icons and switch glyphs in Settings. Switch dynamic color, restricted palettes and all seven back styles. Verify the collapsing title, interrupted disclosure, empty search feedback and state after cancellation. Glass drags tick on tab crossings and confirm only after navigation settles.

Keep the original application revisions available. If acceptance fails, discard the trial and keep the previous dependencies and navigation. Never erase unknown preference values or user drafts during rollback.
