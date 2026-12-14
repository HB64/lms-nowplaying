package com.example.lmsnowplaying

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.example.lmsnowplaying.composable.ExitConfirmDialog
import com.example.lmsnowplaying.composable.PluginTipDialog
import com.example.lmsnowplaying.composable.UpdateDialog
import com.example.lmsnowplaying.helpers.UpdateChecker
import com.example.lmsnowplaying.network.jellyfin.JellyfinApi
import com.example.lmsnowplaying.network.logitechmediaserver.LMS
import com.example.lmsnowplaying.settings.AppConfig
import com.example.lmsnowplaying.settings.NavState
import com.example.lmsnowplaying.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.system.exitProcess


class MainActivity : ComponentActivity() {

    // A D-pad key while nothing on the screen has focus (a mouse click clears it): Compose never
    // sees that key and Android would pick a button itself, so the screen puts the focus back first.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && !NavState.anyFocus && event.keyCode in dpadKeys) {
            if (NavState.refocus?.invoke() == true) return true
        }
        return super.dispatchKeyEvent(event)
    }

    private val dpadKeys = setOf(
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
    )

    // Volume keys control the selected player (step from settings, mute on
    // the mute key). Without a selected player they keep their normal job.
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // Not before a server address is set: touching LMS then crashes.
        if (AppConfig.current.lmsUrl.isNotBlank() && LMS.playerMac != "00:00:00:00:00:00" && NavState.volumeAdjustable) {
            val step = AppConfig.current.volumeStep
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    DeviceVolume.adjust(step)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    DeviceVolume.adjust(-step)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_MUTE -> {
                    if (event.repeatCount == 0) DeviceVolume.mute()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun exitApp() {
        // Blocking on purpose: this is a deliberate app-exit
        // action, and we need the standby command to actually
        // reach the player (e.g. a Boom) before the process
        // dies - a fire-and-forget coroutine could get killed
        // mid-request by the exitProcess() call right after.
        if (AppConfig.current.standbyOnExit && AppConfig.current.lmsUrl.isNotBlank()) {
            runBlocking(Dispatchers.IO) {
                // Only power off: the server pauses or stops by itself, as set for that player
                LMS.power(false)
            }
        }
        // The player app on this device stops together with LMSNP
        if (AppConfig.current.localPlayerStopOnExit) LocalPlayer.stop(this, AppConfig.current.localPlayerApp)
        // Remove the task before ending the process: killing it while the
        // activity is still in the task makes Android restart the app.
        finishAndRemoveTask()
        // A foreground media session must outlive the Activity when the user
        // has chosen not to put the Lyrion player into standby.
        if (!AppConfig.current.standbyOnExit && LmsMediaSessionService.hasActiveSession()) return
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ exitProcess(0) }, 500)
    }

    @SuppressLint("CoroutineCreationDuringComposition")
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        DeviceVolume.init(applicationContext)


        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Music playing: ask first (the question itself handles Back as Cancel)
                    if (AppConfig.current.lmsUrl.isNotBlank() && LMS.playerMac != "00:00:00:00:00:00" && LMS.isPlaying) {
                        NavState.confirmExit = true
                    } else exitApp()
                }
            }
        )

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {

            val context = LocalContext.current
            val scope = rememberCoroutineScope()

            // "loading" while checking stored settings, then "setup" or "ready"
            var screenState by remember { mutableStateOf("loading") }

            // New release found at the start (checked once a day at most)
            var updateRelease by remember { mutableStateOf<UpdateChecker.Release?>(null) }
            LaunchedEffect(screenState) {
                if (screenState == "ready") UpdateChecker.checkOnStart(context)?.let { updateRelease = it }
            }

            LaunchedEffect(Unit) {
                val resolved = AppConfig.load(context)
                if (resolved.localPlayerAutoStart) LocalPlayer.start(context, resolved.localPlayerApp)
                screenState = if (resolved.lmsUrl.isNotBlank()) "ready" else "setup"
            }

            when (screenState) {
                "setup" -> {
                    SettingsScreen(onSaved = {
                        scope.launch {
                            AppConfig.load(context)
                            screenState = "ready"
                        }
                    })
                }
                "ready" -> {
                    if (NavState.showSettings) {
                        // Reached via the options (⋮) menu on the Now Playing
                        // screen, so a Back/Exit press here should return to
                        // Now Playing rather than closing the app - without
                        // this, it falls through to the top-level back
                        // handler above, which exits the whole app.
                        BackHandler(enabled = true) {
                            NavState.showSettings = false
                        }
                        SettingsScreen(
                            initial = AppConfig.current,
                            onSaved = {
                                scope.launch {
                                    AppConfig.load(context)
                                    NavState.showSettings = false
                                }
                            },
                            onCancel = { NavState.showSettings = false }
                        )
                    } else {
                        CoroutineScope(Dispatchers.IO).launch {
                            LMS.getPlayers()
                            // Auto-select the remembered default player on a
                            // fresh start (e.g. launched via a Harmony
                            // activity), so no manual pick is needed.
                            if (LMS.playerMac == "00:00:00:00:00:00") {
                                val defaultMac = AppConfig.current.defaultPlayerMac
                                val defaultName = AppConfig.current.defaultPlayerName
                                // Only when it is connected: an offline default player
                                // (e.g. a player app that is stopped) stays unselected
                                // until it connects (LMS.getPlayers then picks it).
                                if (defaultMac.isNotBlank() && LMS.players.any { it.second == defaultMac }) {
                                    LMS.setPlayer(defaultName, defaultMac)
                                } else if (defaultMac.isBlank() && AppConfig.lastPlayerMac.isNotBlank() &&
                                    LMS.players.any { it.second == AppConfig.lastPlayerMac }) {
                                    // No default player: the one used last
                                    LMS.setPlayer(AppConfig.lastPlayerName, AppConfig.lastPlayerMac)
                                }
                            }
                        }

                        JellyfinApi.SetAPIToken(context)

                        // If a default player was already remembered, the
                        // player screen will auto-connect without any input
                        // needed - so start focus on the play button rather
                        // than the options (⋮) menu.
                        NavState.focusPlayButtonOnStart = AppConfig.current.defaultPlayerMac.isNotBlank() || AppConfig.lastPlayerMac.isNotBlank()
                        NavState.startFocusDone = false

                        var showPluginTip by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            if (!SettingsRepository.hasShownPluginTip(context)) {
                                showPluginTip = true
                            }
                        }

                        // Volume slider tip: once, the first time a player with
                        // adjustable volume is shown (after the plugin tip).
                        var showVolumeTip by remember { mutableStateOf(false) }
                        LaunchedEffect(NavState.volumeAdjustable, showPluginTip) {
                            if (NavState.volumeAdjustable && !showPluginTip && !showVolumeTip &&
                                !SettingsRepository.hasShownVolumeTip(context)) {
                                showVolumeTip = true
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            SecondaryScreen()
                            if (NavState.confirmExit) {
                                ExitConfirmDialog(
                                    onCancel = { NavState.confirmExit = false },
                                    onExit = { NavState.confirmExit = false; exitApp() },
                                )
                            }
                            if (showVolumeTip) {
                                PluginTipDialog(
                                    onDismiss = {
                                        showVolumeTip = false
                                        scope.launch { SettingsRepository.markVolumeTipShown(context) }
                                    },
                                    titleRes = R.string.volume_tip_title,
                                    bodyRes = R.string.volume_tip_body,
                                )
                            }
                            if (showPluginTip) {
                                PluginTipDialog(onDismiss = {
                                    showPluginTip = false
                                    scope.launch { SettingsRepository.markPluginTipShown(context) }
                                })
                            }
                            updateRelease?.let { r ->
                                if (!showPluginTip && !showVolumeTip) {
                                    UpdateDialog(r, UpdateChecker.currentVersion(context), onDismiss = { updateRelease = null })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Covers leaving the app *without* an explicit Back press - e.g. a
    // Harmony activity's standby button turning off the screen/device
    // directly, which never goes through onBackPressedDispatcher at all.
    // Blocking on purpose, same reasoning as the Back-press handler: a
    // fire-and-forget coroutine risks getting cut off if the system
    // proceeds to sleep/suspend the process right after onStop() returns,
    // which is likely why it was unreliable.
    // Old Compose versions can crash with "The ACTION_HOVER_EXIT event was
    // not cleared" when a mouse/pointer hover reaches them. This is a TV
    // app driven by a D-pad, so hover events are simply swallowed.
    override fun dispatchGenericMotionEvent(ev: android.view.MotionEvent): Boolean {
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_HOVER_ENTER,
            android.view.MotionEvent.ACTION_HOVER_MOVE,
            android.view.MotionEvent.ACTION_HOVER_EXIT -> return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    // The first start is handled when the settings are loaded (onCreate).
    // Every later return to LMSNP starts the player app again (auto-start on):
    // it may have been stopped by us, or have quit itself on the standby
    // command. Starting one that is already running does no harm.
    private var firstStart = true

    override fun onStart() {
        super.onStart()
        NavState.leavingForInstall = false
        LmsMediaSessionService.setAppVisible(true)
        if (firstStart) {
            firstStart = false
            return
        }
        val cfg = AppConfig.current
        if (cfg.localPlayerAutoStart) LocalPlayer.start(this, cfg.localPlayerApp)
    }

    // Set when the user leaves the app (Home, recents). That and the device going to sleep (TV off) count
    // as an exit below; the screensaver starting does not.
    private var leftByUser = false

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        leftByUser = true
    }

    override fun onStop() {
        super.onStop()
        LmsMediaSessionService.setAppVisible(false)
        val byUser = leftByUser
        leftByUser = false
        val asleep = !(getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager).isInteractive
        // Going to the installer is no exit: leave the players alone
        if (NavState.leavingForInstall || !(byUser || asleep)) return
        val app = AppConfig.current.localPlayerApp
        if (app != SettingsRepository.LOCAL_PLAYER_NONE && AppConfig.current.localPlayerStopOnExit) {
            LocalPlayer.stop(this, app)
        }
        if (AppConfig.current.standbyOnExit && AppConfig.current.lmsUrl.isNotBlank()) {
            runBlocking(Dispatchers.IO) {
                // Only power off: the server pauses or stops by itself, as set for that player
                LMS.power(false)
            }
        }
    }

}
