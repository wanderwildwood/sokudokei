package com.wanderwildwood.sokudokei.device

import android.content.Context
import android.location.Location
import android.location.altitude.AltitudeConverter
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * The height above sea level, which Android can work out from Android 14 (API 34) on, with a
 * table of its own on the phone: nothing is asked of the network.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
internal object SeaLevel {
    /** One, kept: it remembers the part of the table it read last. */
    private val converter by lazy { AltitudeConverter() }

    /**
     * Metres above sea level for [location], or null where it cannot be told. May read from
     * storage, so never on the main thread.
     */
    fun metres(context: Context, location: Location): Double? {
        if (location.hasMslAltitude()) return location.mslAltitudeMeters
        if (!location.hasAltitude()) return null
        return runCatching {
            converter.addMslAltitudeToLocation(context, location)
            if (location.hasMslAltitude()) location.mslAltitudeMeters else null
        }.getOrNull()
    }
}
