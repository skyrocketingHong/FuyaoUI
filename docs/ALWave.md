# ALWave capsule spectrum

[简体中文](ALWave_ZH.md) · [Integration guide](Integration.md) · [Catalog demo](../catalog/src/main/kotlin/WaveDemo.kt)

Open Components → Audio → ALWave spectrum or Preview → Spectrum and controls in Catalog. The preview stays pinned as you scroll the controls and implementation notes. The recorded sample and the 60 Hz to 7 kHz sweep run silently. Only selecting Microphone and pressing Start requests recording access. The offline sources remain available if access is denied. Capture stops on leaving the page or backgrounding the app. The demo neither stores nor uploads recordings.

## Integration

Add `implementation("ing.fuyaoskyrocket.ui:alwave:27.0.0")` from the local repository. This module depends on `ui` and requires no glass module or microphone permission. It already includes the AppleLikeWavesKotlin classes. Remove duplicate source modules or AARs. Place this panel in a bounded, non-scrolling container under the Fuyao theme.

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

Register a main-thread receiver in `attach` and remove that instance in `detach`. Supply 6 to 36 normalized levels matching the View’s `bandCount`. A player can supply levels directly, or use `SpectrumAnalyzer` for 16 to 48 kHz mono PCM. Call `style.tune(analyzer)`, `pushSamples` and `step` on one analysis thread. Recreate the analyzer after band count or sample rate changes and discard stale frames. Call `view.update(levels)` on the main thread before reusing the array. The host owns the recorder, player, permissions and lifecycle.

`ALWaveStyle` controls automatic or fixed bands, width, hairline mode, spacing, height, peak fraction, width expansion, gain, onset response, noise gate, Voice Glow and both springs. Disable Voice Glow for the theme accent. Pause collapses the bars to dots. The controls preview changes without writing host preferences. Pass `About(licenses = alWaveLicenses)` to include both notices in the shared directory.

## Provenance and checks

[AppleLikeWavesKotlin](https://github.com/skyrocketingHong/AppleLikeWavesKotlin/tree/b86fbe352684f90484d842d272a73d78c0f9739c) owns analysis, physics and rendering. The [unmodified source snapshot](../alwave/upstream) retains the [MIT license](../alwave/upstream/LICENSE) and [third-party notices](../alwave/upstream/THIRD_PARTY_NOTICES.md). Catalog includes the [sample attribution](../catalog/src/main/assets/alwave/NOTICE.txt).

Verify hashes with `python3 tools/alwave.py`. Before updating the snapshot, run the six original reference vectors upstream and verify maximum errors below `1e-5`. With the pinned checkouts in the parent directory, run `python3 tools/alwave.py --sync ..` from FuyaoUI. Review changes and run `./gradlew :alwave:testDebugUnitTest :alwave:assembleRelease :catalog:assembleRelease` plus the Keyboard consumer build. Use `:alwave:publishReleasePublicationToStagingRepository` for local publication.
