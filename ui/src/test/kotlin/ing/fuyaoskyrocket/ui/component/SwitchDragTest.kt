// Migrated from FuyaoLocale 7723e41.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class SwitchDragTest {
    @Test fun switchMovementTracksPixelsWithoutDependingOnDensityOrDirection() {
        for (density in listOf(1f, 2f, 3.5f)) {
            assertEquals(.6f, switchDragFraction(0f, 12f * density, 20f * density, false), .001f)
            assertEquals(.4f, switchDragFraction(1f, 12f * density, 20f * density, true), .001f)
        }
        assertEquals(1f, switchDragFraction(.5f, 100f, 20f, false), .001f)
        assertEquals(0f, switchDragFraction(.5f, -100f, 20f, false), .001f)
        assertEquals(.5f, switchDragFraction(.5f, 100f, 0f, false), .001f)
    }
}
