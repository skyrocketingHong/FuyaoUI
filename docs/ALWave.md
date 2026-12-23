<p align="center">English | <a href="ALWave_ZH.md">简体中文</a></p>

# ALWave Capsule Spectrum

Related: [Integration Guide](Integration.md) · [Catalog Demo](../catalog/src/main/kotlin/WaveDemo.kt)

Try the live demo in Catalog under **Components → Audio → ALWave spectrum and controls** or **Preview → Spectrum and controls**. The spectrum stays pinned at the top while controls and implementation notes scroll underneath. Both the bundled voice clip and the 60 Hz–7 kHz sweep run silently with no permissions. Recording permission is requested only if you select **Microphone** and tap **Start** (offline sources keep working if denied). Capture stops as soon as you leave the page or background the app, and nothing is saved or uploaded.

## Integration

Add the local artifact:

```kotlin
implementation("ing.fuyaoskyrocket.ui:alwave:27.0.0")
```

- Depends on `ui` only—no `liquidglass` module and no microphone permission declared in the library.
- Already bundles the `AppleLikeWavesKotlin` classes; remove any duplicate source module or AAR from your app.
- Host the panel inside a bounded, non-scrolling container under `FuyaoTheme`.

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ing.fuyaoskyrocket.alwave.view.CapsuleSpectrumView
import ing.fuyaoskyrocket.ui.alwave.ALWaveStyle
import ing.fuyaoskyrocket.ui.alwave.FuyaoALWave
import ing.fuyaoskyrocket.ui.alwave.FuyaoALWaveSettings
import ing.fuyaoskyrocket.ui.component.FuyaoPage

@Composable
fun SpectrumPanel(
    paused: Boolean,
    attach: (CapsuleSpectrumView) -> Unit,
    detach: (CapsuleSpectrumView) -> Unit,
    onTuning: (ALWaveStyle) -> Unit,
) {
    var style by rememberSaveable { mutableStateOf(ALWaveStyle()) }
    Column {
        FuyaoALWave(style, paused = paused, bind = attach, unbind = detach)
        FuyaoPage {
            FuyaoALWaveSettings(style) { next ->
                style = next
                onTuning(next)
            }
        }
    }
}
```

### Threading and Configuration Rules

- **Lifecycle**: Register your main-thread frame receiver in `attach` and unregister only that instance in `detach`. The host owns recording, playback, permissions, and lifecycle.
- **Audio levels**: Pass `6` to `36` normalized levels matching the view's `bandCount`. Levels can come directly from a player or from `SpectrumAnalyzer` (16–48 kHz mono PCM).
- **Analyzer thread**: Call `style.tune(analyzer)`, `pushSamples`, and `step` on one dedicated analysis thread. Recreate the analyzer whenever band count or sample rate changes, and discard stale frames. Call `view.update(levels)` on the main thread before reusing the array.
- **Tuning (`ALWaveStyle`)**: Controls auto/fixed band count, bar width, hairline mode, spacing, height, peak fraction, width expansion, gain, onset response, noise gate, Voice Glow (disable to follow the theme accent), and both springs. Pausing smoothly collapses bars into dots. Settings preview live without overwriting host preferences.
- **Licenses**: Pass `About(licenses = alWaveLicenses)` to surface both notices in the shared Open Source Licenses page.

## Provenance and Sync Checks

- Upstream authority for analysis, physics, and rendering: [AppleLikeWavesKotlin](https://github.com/skyrocketingHong/AppleLikeWavesKotlin/tree/b86fbe352684f90484d842d272a73d78c0f9739c).
- Unmodified snapshot: [alwave/upstream](../alwave/upstream) with its [MIT license](../alwave/upstream/LICENSE) and [third-party notices](../alwave/upstream/THIRD_PARTY_NOTICES.md). Catalog sample attribution: [NOTICE.txt](../catalog/src/main/assets/alwave/NOTICE.txt).
- **Hash check**: Run `python3 tools/alwave.py`.
- **Updating the snapshot**: First verify the six reference vectors upstream stay below `1e-5` maximum error, then run `python3 tools/alwave.py --sync ..` from the FuyaoUI root with the pinned checkouts in the parent directory. Review diffs, run `./gradlew :alwave:testDebugUnitTest :alwave:assembleRelease :catalog:assembleRelease` plus the Keyboard consumer trial, and publish locally with `:alwave:publishReleasePublicationToStagingRepository`.
