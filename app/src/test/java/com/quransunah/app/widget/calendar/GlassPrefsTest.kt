package com.quransunah.app.widget.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassPrefsTest {
    @Test fun legacyDefaultMapsToTheNewDefault() {
        assertEquals(GlassPrefs.DEFAULT_DENSITY, GlassPrefs.densityFromLegacyAlpha(.38f), 1e-4f)
    }

    @Test fun legacyRangeEndsMapToAReadableRange() {
        assertEquals(.45f, GlassPrefs.densityFromLegacyAlpha(.15f), 1e-4f)
        assertEquals(1f, GlassPrefs.densityFromLegacyAlpha(.70f), 1e-4f)
        assertEquals(.45f, GlassPrefs.densityFromLegacyAlpha(0f), 1e-4f)
        assertEquals(1f, GlassPrefs.densityFromLegacyAlpha(5f), 1e-4f)
    }

    @Test fun mappingIsMonotonic() {
        var previous = -1f
        var a = .15f
        while (a <= .70f) {
            val d = GlassPrefs.densityFromLegacyAlpha(a)
            assertTrue(d >= previous)
            previous = d
            a += .01f
        }
    }
}
