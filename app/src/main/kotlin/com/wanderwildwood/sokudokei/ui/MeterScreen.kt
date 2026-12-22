package com.wanderwildwood.sokudokei.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.top_app_bar.TopAppBarMMD
import com.wanderwildwood.sokudokei.R

import com.wanderwildwood.sokudokei.meter.MeterState
import com.wanderwildwood.sokudokei.meter.Trouble

/**
 * Everything the phone can tell you about how you are moving, on one screen.
 *
 * Speed is the large number because it is the one read at a glance while doing something
 * else; the rest are rows because they are read deliberately or not at all. A press on
 * the speed opens the same number filling the screen, which is the only way to read it
 * propped on a dashboard or a handlebar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeterScreen(
    state: MeterState,
    onSettings: () -> Unit,
    onFullScreen: () -> Unit,
    onAllow: () -> Unit,
    denied: Boolean = false,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.meter_title)) },
                actions = { BarButton(Icons.Settings, stringResource(R.string.meter_cd_settings), onSettings) },
            )
        },
    ) { contentPadding ->
        // A paged list, not a scrolling Column: it turns a page on whole rows to a swipe and
        // stops. A settings screen that coasts was the one screen in the app that did not
        // behave like the phone it is on. The side padding goes on the rows, not the list,
        // so the scrollbar sits at the screen's edge when the rows need a second page.
        PagedColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 12.dp),
            showCutRow = true,
        ) {
            item {
                Speed(state, onFullScreen)
                if (state.trouble != Trouble.NONE) {
                    Trouble(state.trouble, denied, onAllow)
                }
                if (state.trouble == Trouble.NONE && (state.displayedLatitude == null || state.speedStale)) {
                    TextMMD(text = stringResource(R.string.meter_searching), style = MaterialTheme.typography.labelSmall)
                }
                TextMMD(
                    text = stringResource(R.string.meter_safety_line),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 4.dp),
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
private fun Speed(state: MeterState, onFullScreen: () -> Unit) {
    val reading = state.displayedSpeed ?: "–"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = state.hasFix, onClick = onFullScreen)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextMMD(text = reading, fontSize = 84.sp, fontWeight = FontWeight.Medium)
        TextMMD(text = stringResource(state.speedUnit.labelRes), style = MaterialTheme.typography.bodyMedium)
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

@Composable
private fun Trouble(trouble: Trouble, denied: Boolean, onAllow: () -> Unit) {
    val context = LocalContext.current
    val message = when (trouble) {
        Trouble.NO_PERMISSION ->
            stringResource(if (denied) R.string.meter_trouble_no_permission_blocked else R.string.meter_trouble_no_permission)
        Trouble.LOCATION_OFF -> stringResource(R.string.meter_trouble_location_off)
        Trouble.NO_PROVIDER -> stringResource(R.string.meter_trouble_no_provider)
        Trouble.PROVIDER_OFF -> stringResource(R.string.meter_trouble_provider_off)
        Trouble.NONE -> return
    }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        TextMMD(text = message, style = MaterialTheme.typography.labelSmall)
        if (trouble == Trouble.NO_PERMISSION) {
            Spacer(Modifier.height(10.dp))
            OutlinedButtonMMD(
                onClick = onAllow,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { TextMMD(text = stringResource(R.string.meter_allow_location), style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(8.dp))
            OutlinedButtonMMD(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { TextMMD(text = stringResource(R.string.meter_open_settings), style = MaterialTheme.typography.bodySmall) }
        }
        if (trouble == Trouble.LOCATION_OFF || trouble == Trouble.PROVIDER_OFF) {
            Spacer(Modifier.height(10.dp))
            OutlinedButtonMMD(
                onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { TextMMD(text = stringResource(R.string.meter_open_location_settings), style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
internal fun BarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier.size(48.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}
