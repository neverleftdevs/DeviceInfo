package com.example

import com.example.util.FormatUtils
import com.example.util.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `version comparator compares semantic versions accurately`() {
        assertTrue(VersionComparator.compare("v1.2.0", "1.0.0") > 0)
        assertTrue(VersionComparator.compare("1.0.1", "1.0.0") > 0)
        assertEquals(0, VersionComparator.compare("v1.0.0", "1.0.0"))
        assertTrue(VersionComparator.compare("0.9.9", "1.0.0") < 0)
    }

    @Test
    fun `format utils formats frequencies and temperatures cleanly`() {
        assertEquals("2.40 GHz", FormatUtils.formatFrequencyKHz(2_400_000L))
        assertEquals("800 MHz", FormatUtils.formatFrequencyKHz(800_000L))
        assertEquals("Unavailable", FormatUtils.formatFrequencyKHz(null))
        assertEquals("32.5 °C (90.5 °F)", FormatUtils.formatTemperature(32.5f))
    }
}
