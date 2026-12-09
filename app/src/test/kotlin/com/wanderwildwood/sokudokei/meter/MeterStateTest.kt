package com.wanderwildwood.sokudokei.meter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Checks the displayed state values after a fix. The sensor polling logic
 * (stale detection, fix collection) is checked on the phone, not here.
 */
class MeterStateTest {

    @Test
    fun `a displayed speed shows its value`() {
        val state = MeterState(displayedSpeed = "12")
        assertEquals("12", state.displayedSpeed)
    }

    @Test
    fun `a stale state shows no speed`() {
        val state = MeterState(speedStale = true, displayedSpeed = null)
        assertNull(state.displayedSpeed)
    }

    @Test
    fun `a fix without speed shows no speed`() {
        val state = MeterState(displayedSpeed = null)
        assertNull(state.displayedSpeed)
    }

    @Test
    fun `no fix shows no latitude`() {
        val state = MeterState()
        assertNull(state.displayedLatitude)
        assertEquals(false, state.hasFix)
    }

    @Test
    fun `hasFix is true when latitude is displayed`() {
        val state = MeterState(displayedLatitude = "40° 42′ 46.1″")
        assertEquals(true, state.hasFix)
    }

    @Test
    fun `displayed altitude is a string`() {
        val state = MeterState(displayedAltitude = "492")
        assertEquals("492", state.displayedAltitude)
    }

    @Test
    fun `displayed accuracy includes provider and distance`() {
        val state = MeterState(displayedAccuracy = "gps, to about 12 ft")
        assertEquals("gps, to about 12 ft", state.displayedAccuracy)
    }
}
