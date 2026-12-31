package com.wanderwildwood.sokudokei

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mudita.mmd.ThemeMMD
import com.wanderwildwood.sokudokei.core.LocationRefusal
import com.wanderwildwood.sokudokei.device.hasLocationPermission
import com.wanderwildwood.sokudokei.meter.MeterViewModel
import com.wanderwildwood.sokudokei.ui.BigSpeedScreen
import com.wanderwildwood.sokudokei.ui.DetailsScreen
import com.wanderwildwood.sokudokei.ui.DrivingWarning
import com.wanderwildwood.sokudokei.ui.MeterScreen
import com.wanderwildwood.sokudokei.ui.SettingsScreen
import com.wanderwildwood.sokudokei.ui.houseTypography
import com.wanderwildwood.sokudokei.ui.monochrome
import com.wanderwildwood.sokudokei.ui.DarkSelection

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The screen stays on while this app is in front.
        //
        // A speedometer is read *while doing something else*, in glances, with both hands
        // busy — which is the one situation where the ordinary screen timeout is not a
        // sensible default but a fault. Waking a phone propped on a dashboard to find out
        // how fast you are going is worse than not having the app.
        //
        // This is the window flag, not a WAKE_LOCK: it needs no permission, and Android
        // drops it by itself the moment the window loses focus, so it cannot be left on
        // by accident or outlive the app.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            // A steady caret in every text field (the go-to-page box): a blinking one repaints the panel.
            CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                ThemeMMD(colorScheme = monochrome, typography = houseTypography) { DarkSelection {
                    Speedometer()
                } }
            }
        }
    }
}

/** Which of the four screens is up. */
private enum class Screen { METER, BIG, DETAILS, SETTINGS }

@Composable
private fun Speedometer(viewModel: MeterViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.METER) }

    // Once the request has been refused, the system may stop asking; the screen then points at
    // the app's own settings instead of a button that does nothing.
    var denied by rememberSaveable { mutableStateOf(false) }
    // Whether the system would have explained itself before this request, and whether an
    // earlier request in this run came back without a yes.
    var rationaleBefore by rememberSaveable { mutableStateOf(false) }
    var refusedBefore by rememberSaveable { mutableStateOf(false) }
    val activity = LocalContext.current as? Activity
    fun rationale() =
        activity?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) == true
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
        // Approximate location alone cannot give a speed, so only fine counts as a yes.
        val granted = answers[Manifest.permission.ACCESS_FINE_LOCATION] == true
        // A dialog dismissed without an answer records no refusal, so "no rationale" after it
        // is the same answer as a blocked permission; see LocationRefusal for when blocked is
        // believed. A no after the rationale is stored, so after a fresh launch the first tap
        // already shows the blocked wording.
        val refusedStored = viewModel.locationRefused
        denied = LocationRefusal.blocked(granted, rationale(), rationaleBefore, refusedBefore, refusedStored)
        viewModel.locationRefused = LocationRefusal.stored(granted, rationaleBefore, refusedStored)
        refusedBefore = !granted
        viewModel.permissionAnswered(granted)
    }

    // The driving warning, once: it stands until it is answered, and the answer is kept.
    var warned by rememberSaveable { mutableStateOf(viewModel.drivingWarningAnswered) }

    // Back goes up one screen, to the meter, and only from the meter leaves the app.
    BackHandler(enabled = screen != Screen.METER) { screen = Screen.METER }

    // The GPS and the barometer run only while this app is in front. Both are switched on
    // at resume rather than once at startup, because the location permission, the phone's
    // location switch and the provider list can all change while the app is in the
    // background, and each of them would otherwise leave a dead screen behind.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    // Allowed in the app's settings meanwhile: whatever was refused before is over.
                    if (activity != null && hasLocationPermission(activity)) {
                        denied = false
                        refusedBefore = false
                        viewModel.locationRefused = false
                    }
                    viewModel.refresh()
                }
                Lifecycle.Event.ON_PAUSE -> viewModel.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val allow = {
        rationaleBefore = rationale()
        ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    when (screen) {
        Screen.METER -> MeterScreen(
            state = state,
            onSettings = { screen = Screen.SETTINGS },
            onFullScreen = { screen = Screen.BIG },
            onDetails = { screen = Screen.DETAILS },
            onAllow = allow,
            denied = denied,
        )

        Screen.DETAILS -> DetailsScreen(
            state = state,
            onClose = { screen = Screen.METER },
            onAllow = allow,
            denied = denied,
        )

        Screen.BIG -> BigSpeedScreen(
            state = state,
            onClose = { screen = Screen.METER },
        )

        Screen.SETTINGS -> SettingsScreen(
            state = state,
            onClose = { screen = Screen.METER },
            onSpeedUnit = viewModel::nextSpeedUnit,
            onAltitudeUnit = viewModel::nextAltitudeUnit,
            onPressureUnit = viewModel::nextPressureUnit,
            onProvider = viewModel::chooseProvider,
        )
    }

    if (!warned) {
        DrivingWarning {
            viewModel.drivingWarningAnswered = true
            warned = true
        }
    }
}
