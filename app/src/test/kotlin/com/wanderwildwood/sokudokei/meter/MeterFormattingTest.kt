package com.wanderwildwood.sokudokei.meter

import com.wanderwildwood.sokudokei.core.degreesMinutesSeconds
import com.wanderwildwood.sokudokei.device.Fix
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests the pure formatting functions in MeterViewModel companion object.
 *
 * Position uses meter_position_dms format: "%1$s %2$s° %3$s′ %4$s″"
 * where %1$s is the compass letter, %2$s degrees, %3$s minutes, %4$s seconds.
 *
 * Accuracy uses meter_position_accuracy format: "%1$s, to about %2$d %3$s"
 * where %1$s is the provider, %2$d the accuracy number, %3$s the unit label.
 *
 * No Android framework needed: the format strings are passed in as plain strings.
 */
class MeterFormattingTest {

    private val dmsFormat = "%1\$s %2\$s° %3\$s′ %4\$s″"
    private val accuracyFormat = "%1\$s, to about %2\$d %3\$s"

    @Test
    fun `latitude north shows N with degrees minutes seconds`() {
        val dms = degreesMinutesSeconds(40.7128)
        val result = MeterViewModel.formatCoordinate(
            dms,
            "N",
            "S",
            dmsFormat,
        )
        assertEquals("N 40° 42′ 46.1″", result)
    }

    @Test
    fun `latitude south shows S with degrees minutes seconds`() {
        val dms = degreesMinutesSeconds(-33.8688)
        val result = MeterViewModel.formatCoordinate(
            dms,
            "N",
            "S",
            dmsFormat,
        )
        assertEquals("S 33° 52′ 7.7″", result)
    }

    @Test
    fun `longitude east shows E with degrees minutes seconds`() {
        val dms = degreesMinutesSeconds(151.2093)
        val result = MeterViewModel.formatCoordinate(
            dms,
            "E",
            "W",
            dmsFormat,
        )
        assertEquals("E 151° 12′ 33.5″", result)
    }

    @Test
    fun `longitude west shows W with degrees minutes seconds`() {
        val dms = degreesMinutesSeconds(-74.0060)
        val result = MeterViewModel.formatCoordinate(
            dms,
            "E",
            "W",
            dmsFormat,
        )
        assertEquals("W 74° 0′ 21.6″", result)
    }

    @Test
    fun `accuracy shows provider and distance`() {
        val fix = Fix(
            speedMetresPerSecond = 5f,
            hasSpeed = true,
            altitudeMetres = 100.0,
            hasAltitude = true,
            latitude = 40.0,
            longitude = -74.0,
            accuracyMetres = 3.7f,
            provider = "gps",
            timeMillis = 0L,
        )
        // 3.7m converted to ft = ~12, rounded = 12
        val accuracyValue = com.wanderwildwood.sokudokei.core.Altitude.FEET.from(3.7).toInt()
        val result = MeterViewModel.formatAccuracy(fix, accuracyValue, "ft", accuracyFormat)
        assertEquals("gps, to about 12 ft", result)
    }

    @Test
    fun `accuracy shows metres when unit is metres`() {
        val fix = Fix(
            speedMetresPerSecond = 5f,
            hasSpeed = true,
            altitudeMetres = 100.0,
            hasAltitude = true,
            latitude = 40.0,
            longitude = -74.0,
            accuracyMetres = 5f,
            provider = "network",
            timeMillis = 0L,
        )
        // 5m in metres = 5
        val accuracyValue = com.wanderwildwood.sokudokei.core.Altitude.METRES.from(5.0).toInt()
        val result = MeterViewModel.formatAccuracy(fix, accuracyValue, "m", accuracyFormat)
        assertEquals("network, to about 5 m", result)
    }

    @Test
    fun `accuracy falls back to provider when accuracy is NaN`() {
        val fix = Fix(
            speedMetresPerSecond = 0f,
            hasSpeed = false,
            altitudeMetres = 0.0,
            hasAltitude = false,
            latitude = 0.0,
            longitude = 0.0,
            accuracyMetres = Float.NaN,
            provider = "fused",
            timeMillis = 0L,
        )
        val result = MeterViewModel.formatAccuracy(fix, 0, "ft", accuracyFormat)
        assertEquals("fused", result)
    }

    @Test
    fun `dms at exact boundaries rounds correctly`() {
        // 15.0000 seconds should be 15.0, not 14.9
        val dms = degreesMinutesSeconds(10.0 + 0.0/60.0 + 15.0/3600.0)
        assertEquals("15.0", dms.secondsText)
        val result = MeterViewModel.formatCoordinate(
            dms,
            "N",
            "S",
            dmsFormat,
        )
        assertEquals("N 10° 0′ 15.0″", result)
    }
}
