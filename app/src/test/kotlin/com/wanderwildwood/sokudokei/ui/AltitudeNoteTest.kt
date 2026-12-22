package com.wanderwildwood.sokudokei.ui

import com.wanderwildwood.sokudokei.R
import com.wanderwildwood.sokudokei.meter.MeterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AltitudeNoteTest {
    private val ellipsoid = MeterState(displayedAltitude = "492")
    private val seaLevel = MeterState(displayedAltitude = "600", altitudeAboveSeaLevel = true)

    @Test
    fun `before Android 14 it is always the ellipsoid, number or not`() {
        assertEquals(R.string.meter_altitude_note, altitudeNote(MeterState(), 31))
        assertEquals(R.string.meter_altitude_note, altitudeNote(ellipsoid, 33))
    }

    @Test
    fun `from Android 14 the note goes with the number shown`() {
        assertEquals(R.string.meter_altitude_note_sea_level, altitudeNote(seaLevel, 34))
        assertEquals(R.string.meter_altitude_note, altitudeNote(ellipsoid, 36))
        assertNull(altitudeNote(MeterState(), 36))
    }
}
