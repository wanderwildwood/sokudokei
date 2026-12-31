package com.wanderwildwood.sokudokei.ui

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.sokudokei.R
import com.wanderwildwood.sokudokei.meter.MeterState
import com.wanderwildwood.sokudokei.meter.Trouble

/** The second page: altitude, position and air pressure, with what to know about reading them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    state: MeterState,
    onClose: () -> Unit,
    onAllow: () -> Unit,
    denied: Boolean = false,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.details_title)) },
                navigationIcon = { BarButton(Icons.Close, stringResource(R.string.settings_cd_close), onClose) },
            )
        },
    ) { contentPadding ->
        // A paged list, not a scrolling Column: it turns a page on whole rows to a swipe and
        // stops. The side padding goes on the rows, not the list, so the scrollbar sits at the
        // screen's edge when the rows need a second page.
        PagedColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 12.dp),
            showCutRow = true,
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                if (state.trouble != Trouble.NONE) {
                    Trouble(state.trouble, denied, onAllow)
                }
                if (searching(state)) Searching()
                TextMMD(
                    text = stringResource(R.string.meter_safety_line),
                    style = MaterialTheme.typography.labelSmall,
                )
                Spacer(Modifier.height(8.dp))
                DottedRule(start = 0.dp, end = 0.dp)
            }
            // One reading to a row, each with its rule under it but the last, so a page fills
            // with as many as fit and the next page opens on a reading, never on a rule.
            val rows = buildList<@Composable () -> Unit> {
                add { Altitude(state) }
                if (state.hasFix) add { Position(state) }
                if (state.hasBarometer) {
                    add { AirPressure(state) }
                    add { SeaLevel(state) }
                    add { PressureAltitude(state) }
                }
            }
            rows.forEachIndexed { i, row ->
                item {
                    row()
                    if (i < rows.lastIndex) DottedRule(start = 0.dp, end = 0.dp)
                }
            }
        }
    }
}

@Composable
private fun Altitude(state: MeterState) {
    Reading(
        label = stringResource(R.string.meter_altitude),
        value = state.displayedAltitude ?: "–",
        unit = stringResource(state.altitudeUnit.labelRes),
        note = altitudeNote(state, Build.VERSION.SDK_INT)?.let { stringResource(it) },
    )
}

/**
 * What the altitude is measured from. The GPS gives height above the WGS84 ellipsoid, and
 * Android can turn that into height above sea level only from API 34 on (KompaktOS, not
 * MuditaOS), and not always then. Saying which it is costs one line and stops the number
 * being read as a height above the sea where it is not, by tens of metres.
 *
 * Where either may come, nothing is said until there is a number to say it about.
 */
@StringRes
internal fun altitudeNote(state: MeterState, sdk: Int): Int? = when {
    sdk < Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> R.string.meter_altitude_note
    state.displayedAltitude == null -> null
    state.altitudeAboveSeaLevel -> R.string.meter_altitude_note_sea_level
    else -> R.string.meter_altitude_note
}

@Composable
private fun Position(state: MeterState) {
    if (!state.hasFix) return

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        TextMMD(text = stringResource(R.string.meter_position), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        TextMMD(
            text = state.displayedLatitude ?: "",
            style = MaterialTheme.typography.bodySmall,
        )
        TextMMD(
            text = state.displayedLongitude ?: "",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(4.dp))
        TextMMD(
            text = state.displayedAccuracy ?: "",
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun AirPressure(state: MeterState) {
    Reading(
        label = stringResource(R.string.meter_air_pressure),
        value = state.displayedPressure ?: "–",
        unit = stringResource(state.pressureUnit.labelRes),
    )
}

@Composable
private fun SeaLevel(state: MeterState) {
    Reading(
        label = stringResource(R.string.meter_sea_level),
        value = state.displayedSeaLevel ?: "–",
        unit = stringResource(state.pressureUnit.labelRes),
        note = if (state.displayedSeaLevel == null) stringResource(R.string.meter_sea_level_note) else null,
    )
}

@Composable
private fun PressureAltitude(state: MeterState) {
    Reading(
        label = stringResource(R.string.meter_pressure_altitude),
        value = state.displayedPressureAltitude ?: "–",
        unit = stringResource(state.altitudeUnit.labelRes),
        // Worth saying plainly: this is a standard-atmosphere height, so on a low
        // pressure day it disagrees with the GPS by a hundred metres and neither of
        // them is broken.
        note = stringResource(R.string.meter_pressure_altitude_note),
    )
}

/** A label, a number with its unit, and a note only where a label cannot carry it. */
@Composable
private fun Reading(label: String, value: String, unit: String, note: String? = null) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            TextMMD(text = label, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.Bottom) {
                TextMMD(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
                Spacer(Modifier.size(6.dp))
                TextMMD(text = unit, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (note != null) {
            Spacer(Modifier.height(2.dp))
            TextMMD(text = note, style = MaterialTheme.typography.labelSmall)
        }
    }
}
