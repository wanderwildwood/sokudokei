package com.wanderwildwood.sokudokei.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.sokudokei.R

import com.wanderwildwood.sokudokei.meter.MeterState
import com.wanderwildwood.sokudokei.meter.Trouble

/**
 * The speed, very large, and very little else: the altitude on a quiet line at the foot, and
 * under it the way to everything else the phone can tell you ([DetailsScreen]).
 *
 * A press on the speed opens the same number filling the screen, which is the only way to
 * read it propped on a dashboard or a handlebar.
 *
 * Whatever says why there is no speed (permission, location off, waiting for the GPS) stays
 * here, under the number. With trouble to report, or too little height, the page is a paged
 * list instead, so nothing is cut off.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeterScreen(
    state: MeterState,
    onSettings: () -> Unit,
    onFullScreen: () -> Unit,
    onDetails: () -> Unit,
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            val wide = maxWidth > maxHeight
            val short = !wide && maxHeight < 300.dp
            if (state.trouble != Trouble.NONE || short) {
                PagedColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 12.dp),
                ) {
                    item { PlainSpeed(state, onFullScreen) }
                    if (state.trouble != Trouble.NONE) {
                        item { Trouble(state.trouble, denied, onAllow) }
                    } else if (searching(state)) {
                        item { Searching() }
                    }
                    item { Foot(state, onDetails) }
                }
            } else if (wide) {
                Row(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                    Column(modifier = Modifier.weight(1.3f).fillMaxHeight()) {
                        LargeSpeed(state, onFullScreen, Modifier.weight(1f).fillMaxWidth())
                        if (searching(state)) Searching()
                    }
                    Spacer(Modifier.size(20.dp))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Foot(state, onDetails)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                    LargeSpeed(state, onFullScreen, Modifier.weight(1f).fillMaxWidth())
                    if (searching(state)) Searching()
                    Foot(state, onDetails)
                }
            }
        }
    }
}

/** Waiting for the GPS: no fix yet, or the last speed has gone stale. */
internal fun searching(state: MeterState): Boolean =
    state.trouble == Trouble.NONE && (state.displayedLatitude == null || state.speedStale)

@Composable
internal fun Searching() {
    TextMMD(
        text = stringResource(R.string.meter_searching),
        style = MaterialTheme.typography.labelSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
}

/** The speed as large as the space allows, with its unit under it. */
@Composable
private fun LargeSpeed(state: MeterState, onFullScreen: () -> Unit, modifier: Modifier) {
    val reading = state.displayedSpeed ?: "–"
    val unit = stringResource(state.speedUnit.labelRes)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val numberStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
    val unitStyle = MaterialTheme.typography.headlineLarge

    BoxWithConstraints(
        modifier = modifier.clickable(enabled = state.hasFix, onClick = onFullScreen),
        contentAlignment = Alignment.Center,
    ) {
        // Measured in the phone's own face, at least two figures wide so the size holds from
        // 0 to 99; a third figure takes what room it needs.
        val probe = with(density) { 100.dp.toSp() }
        val figures = measurer.measure("0".repeat(maxOf(2, reading.length)), numberStyle.copy(fontSize = probe))
        val unitHeight = with(density) { measurer.measure(unit, unitStyle).size.height.toDp() }
        val size = speedSize(
            width = maxWidth.value,
            height = (maxHeight - unitHeight).value,
            widthAt100 = with(density) { figures.size.width.toDp() }.value,
        ).dp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TextMMD(
                text = reading,
                style = numberStyle,
                fontSize = with(density) { size.toSp() },
                lineHeight = with(density) { (size * SPEED_LINE).toSp() },
                maxLines = 1,
            )
            TextMMD(text = unit, style = unitStyle)
        }
    }
}

/** The speed at its plain size, on the page that has something to say under it. */
@Composable
private fun PlainSpeed(state: MeterState, onFullScreen: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = state.hasFix, onClick = onFullScreen)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextMMD(text = state.displayedSpeed ?: "–", fontSize = 84.sp, fontWeight = FontWeight.Medium)
        TextMMD(text = stringResource(state.speedUnit.labelRes), style = MaterialTheme.typography.bodyMedium)
    }
}

/** The altitude, and the way to the rest of the readings. */
@Composable
private fun Foot(state: MeterState, onDetails: () -> Unit) {
    val link = stringResource(
        if (state.hasBarometer) R.string.meter_details else R.string.meter_details_no_barometer,
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        DottedRule(start = 0.dp, end = 0.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextMMD(text = stringResource(R.string.meter_altitude), style = MaterialTheme.typography.bodyMedium)
            TextMMD(
                text = stringResource(
                    R.string.meter_value_unit,
                    state.displayedAltitude ?: "–",
                    stringResource(state.altitudeUnit.labelRes),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        DottedRule(start = 0.dp, end = 0.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onDetails)
                .semantics { contentDescription = link }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            TextMMD(
                text = "$link\u00A0›",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
internal fun Trouble(trouble: Trouble, denied: Boolean, onAllow: () -> Unit) {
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
