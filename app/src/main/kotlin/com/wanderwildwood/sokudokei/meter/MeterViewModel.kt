package com.wanderwildwood.sokudokei.meter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wanderwildwood.sokudokei.R
import com.wanderwildwood.sokudokei.core.Altitude
import com.wanderwildwood.sokudokei.core.Dms
import com.wanderwildwood.sokudokei.core.Pressure
import com.wanderwildwood.sokudokei.core.PressureAltitude
import com.wanderwildwood.sokudokei.core.Speed
import com.wanderwildwood.sokudokei.core.degreesMinutesSeconds
import com.wanderwildwood.sokudokei.core.whole
import com.wanderwildwood.sokudokei.device.Fix
import com.wanderwildwood.sokudokei.device.fixes
import com.wanderwildwood.sokudokei.device.hasBarometer
import com.wanderwildwood.sokudokei.device.hasLocationPermission
import com.wanderwildwood.sokudokei.device.locationEnabled
import com.wanderwildwood.sokudokei.device.pressures
import com.wanderwildwood.sokudokei.device.providerEnabled
import com.wanderwildwood.sokudokei.device.providers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why there is no reading, when there is no reading. */
enum class Trouble { NONE, NO_PERMISSION, LOCATION_OFF, NO_PROVIDER, PROVIDER_OFF }

data class MeterState(
    /** No new fix for a while: the speed shown is no longer the speed now. */
    val speedStale: Boolean = false,
    /** The speed shown on screen, or null for the dash. Whole number. */
    val displayedSpeed: String? = null,
    /** The altitude shown on screen, or null for the dash. Whole number. */
    val displayedAltitude: String? = null,
    /** Whether that altitude is above sea level; otherwise it is above the WGS84 ellipsoid. */
    val altitudeAboveSeaLevel: Boolean = false,
    /** The latitude shown on screen (DMS words), or null. */
    val displayedLatitude: String? = null,
    /** The longitude shown on screen (DMS words), or null. */
    val displayedLongitude: String? = null,
    /** The accuracy shown on screen, or null. */
    val displayedAccuracy: String? = null,
    /** The pressure value shown on screen, or null for the dash. Rounded to the unit's decimals. */
    val displayedPressure: String? = null,
    /** The sea level pressure shown on screen, or null for the dash/note. */
    val displayedSeaLevel: String? = null,
    /** The pressure altitude shown on screen, or null for the dash. Whole number. */
    val displayedPressureAltitude: String? = null,
    val speedUnit: Speed = Speed.MPH,
    val altitudeUnit: Altitude = Altitude.FEET,
    val pressureUnit: Pressure = Pressure.INHG,
    val provider: String = "",
    val providers: List<String> = emptyList(),
    val hasBarometer: Boolean = false,
    val trouble: Trouble = Trouble.NONE,
) {
    /** True when there is a live fix (position, altitude, accuracy are available). */
    val hasFix: Boolean
        get() = displayedLatitude != null
}

class MeterViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = Preferences(application)

    private val _state = MutableStateFlow(
        MeterState(
            speedUnit = preferences.speed,
            altitudeUnit = preferences.altitude,
            pressureUnit = preferences.pressure,
            provider = preferences.provider,
            hasBarometer = hasBarometer(application),
        )
    )
    val state: StateFlow<MeterState> = _state.asStateFlow()

    private var locationJob: Job? = null
    private var pressureJob: Job? = null
    private var lastHPa: Float? = null
    private var currentFix: Fix? = null

    /**
     * Called every time the screen comes back, because all four of these can change while
     * the app is in the background: the permission in Settings, the location switch in the
     * shade, the provider list when a mock provider is installed.
     */
    fun refresh() {
        val context = getApplication<Application>()
        val available = providers(context)

        // A provider that has gone away is not a provider. Dropping it here is what makes
        // the screen offer the picker again rather than waiting on a name that is dead.
        var chosen = preferences.provider
        if (chosen.isNotEmpty() && chosen !in available) {
            chosen = ""
            preferences.provider = ""
        }

        // The GPS is what a speedometer wants, so take it unasked the first time rather
        // than opening with a picker over a list most people will not recognise.
        if (chosen.isEmpty() && "gps" in available) {
            chosen = "gps"
            preferences.provider = chosen
        }

        _state.update {
            it.copy(
                provider = chosen,
                providers = available,
                speedUnit = preferences.speed,
                altitudeUnit = preferences.altitude,
                pressureUnit = preferences.pressure,
                trouble = trouble(chosen),
            )
        }

        startLocation(chosen)
        startPressure()
    }

    /** Stops both sensors. Neither has any business running behind another screen. */
    fun pause() {
        locationJob?.cancel()
        locationJob = null
        // Coming back, the speed shown is a new one, not whatever it was when the app was left.
        _state.update { it.copy(speedStale = false, displayedSpeed = null, displayedAltitude = null, displayedLatitude = null, displayedLongitude = null, displayedAccuracy = null, displayedPressure = null, displayedSeaLevel = null, displayedPressureAltitude = null) }
        pressureJob?.cancel()
        pressureJob = null
    }

    /** Kept across launches; see [Preferences.locationRefused]. */
    var locationRefused: Boolean
        get() = preferences.locationRefused
        set(value) {
            if (preferences.locationRefused != value) preferences.locationRefused = value
        }

    /** Kept across launches; see [Preferences.drivingWarningAnswered]. */
    var drivingWarningAnswered: Boolean
        get() = preferences.drivingWarningAnswered
        set(value) {
            preferences.drivingWarningAnswered = value
        }

    fun permissionAnswered(granted: Boolean) {
        if (granted) refresh() else _state.update { it.copy(trouble = Trouble.NO_PERMISSION) }
    }

    fun nextSpeedUnit() {
        preferences.speed = preferences.speed.next()
        val newUnit = preferences.speed
        val s = _state.value
        val app = getApplication<Application>()
        val all = computeDisplayedValues(currentFix, lastHPa, s.pressureUnit, s.altitudeUnit, newUnit, s.speedStale, app)
        _state.update { it.copy(speedUnit = newUnit, displayedSpeed = all.displayedSpeed) }
    }

    fun nextPressureUnit() {
        preferences.pressure = preferences.pressure.next()
        val newUnit = preferences.pressure
        val s = _state.value
        val app = getApplication<Application>()
        val all = computeDisplayedValues(currentFix, lastHPa, newUnit, s.altitudeUnit, s.speedUnit, s.speedStale, app)
        _state.update { it.copy(pressureUnit = newUnit, displayedPressure = all.displayedPressure, displayedSeaLevel = all.displayedSeaLevel) }
    }

    fun nextAltitudeUnit() {
        preferences.altitude = preferences.altitude.next()
        val newAltUnit = preferences.altitude
        val s = _state.value
        val app = getApplication<Application>()
        val all = computeDisplayedValues(currentFix, lastHPa, s.pressureUnit, newAltUnit, s.speedUnit, s.speedStale, app)
        _state.update { it.copy(altitudeUnit = newAltUnit, displayedAltitude = all.displayedAltitude, altitudeAboveSeaLevel = all.altitudeAboveSeaLevel, displayedPressureAltitude = all.displayedPressureAltitude, displayedAccuracy = all.displayedAccuracy) }
    }

    fun chooseProvider(provider: String) {
        preferences.provider = provider
        currentFix = null
        _state.update { it.copy(provider = provider, speedStale = false, displayedSpeed = null, displayedAltitude = null, displayedLatitude = null, displayedLongitude = null, displayedAccuracy = null, trouble = trouble(provider)) }
        startLocation(provider)
    }

    private fun trouble(provider: String): Trouble {
        val context = getApplication<Application>()
        return when {
            !hasLocationPermission(context) -> Trouble.NO_PERMISSION
            !locationEnabled(context) -> Trouble.LOCATION_OFF
            provider.isEmpty() -> Trouble.NO_PROVIDER
            !providerEnabled(context, provider) -> Trouble.PROVIDER_OFF
            else -> Trouble.NONE
        }
    }

    private fun startLocation(provider: String) {
        locationJob?.cancel()
        val context = getApplication<Application>()
        if (provider.isEmpty() || !hasLocationPermission(context)) return

        locationJob = viewModelScope.launch {
            // Switched off or on while the app is in front, or refused at the start: say so.
            val changed = {
                val now = trouble(provider)
                _state.update { it.copy(trouble = now) }
            }
            fixes(context, provider, changed).collectLatest { fix ->
                currentFix = fix
                val s = _state.value
                val app = getApplication<Application>()
                // A new fix is fresh: compute speed with speedStale=false so the dash
                // clears on the first new fix, not the second.
                val all = computeDisplayedValues(fix, lastHPa, s.pressureUnit, s.altitudeUnit, s.speedUnit, false, app)
                _state.update { current ->
                    val troubleNow = trouble(provider)
                    val base = current.copy(speedStale = false, trouble = troubleNow)
                    if (base.displayedSpeed == all.displayedSpeed &&
                        base.displayedAltitude == all.displayedAltitude &&
                        base.altitudeAboveSeaLevel == all.altitudeAboveSeaLevel &&
                        base.displayedLatitude == all.displayedLatitude &&
                        base.displayedLongitude == all.displayedLongitude &&
                        base.displayedAccuracy == all.displayedAccuracy &&
                        base.displayedPressure == all.displayedPressure &&
                        base.displayedSeaLevel == all.displayedSeaLevel &&
                        base.displayedPressureAltitude == all.displayedPressureAltitude) {
                        base
                    } else {
                        base.copy(
                            displayedSpeed = all.displayedSpeed,
                            displayedAltitude = all.displayedAltitude,
                            altitudeAboveSeaLevel = all.altitudeAboveSeaLevel,
                            displayedLatitude = all.displayedLatitude,
                            displayedLongitude = all.displayedLongitude,
                            displayedAccuracy = all.displayedAccuracy,
                            displayedPressure = all.displayedPressure,
                            displayedSeaLevel = all.displayedSeaLevel,
                            displayedPressureAltitude = all.displayedPressureAltitude,
                        )
                    }
                }
                // No fix for a while: the speed shown is no longer the speed now, so it
                // goes back to the dash and the searching line until the next one. The
                // position and the heights stay, since a provider other than the GPS may
                // send a fix only every so often and they are still the latest there is.
                delay(STALE_MS)
                _state.update { it.copy(speedStale = true, displayedSpeed = null) }
            }
        }
    }

    companion object {
        /** Five missed one-second fixes and the speed shown is too old to stand. */
        const val STALE_MS = 5_000L

        /**
         * Format a coordinate (latitude or longitude) into a DMS string.
         * Pure function: takes the compass letters as strings so it can be unit-tested.
         */
        fun formatCoordinate(
            dms: Dms,
            positiveSide: String,
            negativeSide: String,
            formatString: String,
        ): String {
            val side = if (dms.negative) negativeSide else positiveSide
            return formatString.format(
                side,
                dms.degrees.toString(),
                dms.minutes.toString(),
                "${dms.seconds}.${dms.tenths}",
            )
        }

        /**
         * Format the accuracy line: "gps, to about 12 ft" or provider name when no accuracy.
         * Pure function: takes the already-rounded accuracy number and unit label text so it can be unit-tested.
         */
        fun formatAccuracy(
            fix: Fix,
            accuracyValue: Int,
            unitLabel: String,
            formatString: String,
        ): String {
            if (!fix.accuracyMetres.isNaN()) {
                return formatString.format(
                    fix.provider,
                    accuracyValue,
                    unitLabel,
                )
            }
            return fix.provider
        }
    }

    /** Compute all displayed values from raw inputs. Called by GPS, barometer, and unit switches. */
    private fun computeDisplayedValues(
        fix: Fix?,
        hPa: Float?,
        pressureUnit: Pressure,
        altitudeUnit: Altitude,
        speedUnit: Speed,
        speedStale: Boolean,
        app: Application,
    ): DisplayedValues {
        val rawHPa = hPa?.toDouble()

        // Displayed speed: whole number of the chosen speed unit, or null if no speed/stale
        val displayedSpeed = if (fix != null && fix.hasSpeed && !speedStale) {
            whole(speedUnit.from(fix.speedMetresPerSecond)).toString()
        } else null

        // Displayed altitude: whole number in the chosen altitude unit
        val displayedAltitude = if (fix != null && fix.hasAltitude) {
            whole(altitudeUnit.from(fix.altitudeMetres)).toString()
        } else null

        // Displayed position: DMS words for lat/lon
        val displayedLatitude = if (fix != null) {
            val dms = degreesMinutesSeconds(fix.latitude)
            formatCoordinate(
                dms,
                app.getString(R.string.meter_position_north),
                app.getString(R.string.meter_position_south),
                app.getString(R.string.meter_position_dms),
            )
        } else null

        val displayedLongitude = if (fix != null) {
            val dms = degreesMinutesSeconds(fix.longitude)
            formatCoordinate(
                dms,
                app.getString(R.string.meter_position_east),
                app.getString(R.string.meter_position_west),
                app.getString(R.string.meter_position_dms),
            )
        } else null

        // Displayed accuracy: "gps, to about 12 ft" or provider name when no accuracy
        val displayedAccuracy = if (fix != null && !fix.accuracyMetres.isNaN()) {
            formatAccuracy(fix, whole(altitudeUnit.from(fix.accuracyMetres.toDouble())), app.getString(altitudeUnit.labelRes), app.getString(R.string.meter_position_accuracy))
        } else fix?.provider

        // Displayed pressure: rounded to the unit's decimals
        val displayedPressure = if (rawHPa != null) {
            String.format("%.${pressureUnit.decimals}f", pressureUnit.from(rawHPa))
        } else null

        // Sea level pressure: needs GPS altitude
        val rawSeaLevel = if (fix != null && fix.hasAltitude && rawHPa != null) {
            PressureAltitude.atSeaLevel(rawHPa, fix.altitudeMetres)
        } else Double.NaN
        val displayedSeaLevel = if (rawSeaLevel.isNaN()) null
        else String.format("%.${pressureUnit.decimals}f", pressureUnit.from(rawSeaLevel))

        // Pressure altitude: whole number in the chosen altitude unit
        val rawPressureAlt = if (rawHPa != null) PressureAltitude.metresFrom(rawHPa) else Double.NaN
        val displayedPressureAltitude = if (rawPressureAlt.isNaN()) null
        else whole(altitudeUnit.from(rawPressureAlt)).toString()

        return DisplayedValues(
            displayedSpeed,
            displayedAltitude,
            fix?.aboveSeaLevel == true,
            displayedLatitude,
            displayedLongitude,
            displayedAccuracy,
            displayedPressure,
            displayedSeaLevel,
            displayedPressureAltitude,
        )
    }

    /** All the values the screen reads from state. */
    private data class DisplayedValues(
        val displayedSpeed: String?,
        val displayedAltitude: String?,
        val altitudeAboveSeaLevel: Boolean,
        val displayedLatitude: String?,
        val displayedLongitude: String?,
        val displayedAccuracy: String?,
        val displayedPressure: String?,
        val displayedSeaLevel: String?,
        val displayedPressureAltitude: String?,
    )

    private fun startPressure() {
        pressureJob?.cancel()
        val context = getApplication<Application>()
        if (!hasBarometer(context)) return

        pressureJob = viewModelScope.launch {
            pressures(context).collect { hPa ->
                lastHPa = hPa
                val s = _state.value
                val app = getApplication<Application>()
                val all = computeDisplayedValues(currentFix, hPa, s.pressureUnit, s.altitudeUnit, s.speedUnit, s.speedStale, app)
                _state.update { current ->
                    if (current.displayedPressure == all.displayedPressure &&
                        current.displayedSeaLevel == all.displayedSeaLevel &&
                        current.displayedPressureAltitude == all.displayedPressureAltitude) {
                        current
                    } else {
                        current.copy(
                            displayedPressure = all.displayedPressure,
                            displayedSeaLevel = all.displayedSeaLevel,
                            displayedPressureAltitude = all.displayedPressureAltitude,
                        )
                    }
                }
            }
        }
    }

}
