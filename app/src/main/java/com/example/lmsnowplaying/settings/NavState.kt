package com.example.lmsnowplaying.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Tiny app-wide navigation flag so the player dropdown (deep in the
 * composable tree) can ask MainActivity to show the Settings screen again,
 * without needing a NavHost for a single extra screen.
 */
class InfoTarget(val artist: String, val album: String = "", val albumId: String = "", val coverUrl: String = "")

object NavState {
    var showSettings by mutableStateOf(false)

    // Set once by MainActivity right before showing the player screen: true
    // when a default player was already auto-selected, so initial D-pad
    // focus should land on the play button instead of the options (⋮) menu
    // - there's no need to open the menu when a player is already picked.
    var focusPlayButtonOnStart by mutableStateOf(false)

    // Set once the initial focus (play button or ⋮ button) has been given, so
    // a later recomposition of the screen can't steal focus from an open menu.
    var startFocusDone = false

    // True while the ⋮ options menu is open, so the idle "return focus to
    // the play button" timer never pulls focus out from under it.
    var menuOpen by mutableStateOf(false)
    // A tip dialog is open: the screen underneath must not pull the focus away from it.
    var tipOpen by mutableStateOf(false)
    // Set when the MusicIP row of the Mix list was opened: coming back puts the focus on it again
    var mixReturnToMusicIp = false
    // The app is left for the Android installer (or its permission screen): that is no exit
    var leavingForInstall = false

    // When the ⋮ menu was last closed (ms). The ⋮ button can be recreated
    // right after (the screen switches layout when the artwork changes) and
    // then uses this to take its focus back.
    var menuClosedAt = 0L

    // Set when Settings was opened from the ⋮ menu, so the menu opens again
    // when Settings is left.
    var reopenMenu = false

    // True while the library browse screen (opened from the top-left button
    // on Now Playing) is showing.
    var showBrowse by mutableStateOf(false)

    // An album that Browse opens on (its tracks) once, set from the info screen
    var openAlbum: com.example.lmsnowplaying.network.logitechmediaserver.BrowseItem? = null

    // Info screen opened from a Browse row with a long press on OK (an artist, or an album with its artist)
    var browseInfo by mutableStateOf<InfoTarget?>(null)
    // An album picked in that info screen: Browse opens its tracks
    var browseOpenAlbum by mutableStateOf<com.example.lmsnowplaying.network.logitechmediaserver.BrowseItem?>(null)

    // True while a text field of the Browse panel has the focus: the panel moves up, out of the keyboard's way.
    var typing by mutableStateOf(false)

    // When something was last typed on the on-screen keyboard (ms); it does not
    // arrive as a remote key press, but it must keep the panels open.
    var lastTyped = 0L

    // The part of the browse panel that was open last, so it opens there again
    // (kept while the app runs).
    var lastBrowse = ""

    // The library search term, searched again when Browse reopens at Search (kept while the app runs).
    var searchTerm = ""

    // True while the "Exit LMSNP?" question is showing (Back on Now Playing while music plays).
    var confirmExit by mutableStateOf(false)

    // The levels opened inside Radio or Apps and the plugin's command, so Browse reopens there (kept while the app runs).
    var radioPath: List<com.example.lmsnowplaying.network.logitechmediaserver.BrowseItem> = emptyList()
    var radioCmd = ""
    // The search inside a radio/app plugin that was open (item it belongs to, term), so Browse reopens there (kept while the app runs).
    var radioSearchItem: com.example.lmsnowplaying.network.logitechmediaserver.BrowseItem? = null
    var radioSearchTerm = ""

    // The row last focused in each browse list (key = list name), so a list
    // opens on that row again after the panel was closed.
    val listFocus = HashMap<String, Int>()

    // Sort of the Releases list (Lyrion sort name) and whether it is reversed (kept while the app runs).
    var releasesSort = "artistalbum"
    var releasesDesc = false

    // Whether the ⋮ menu button / the info button beside it has focus. The info button can only be
    // reached from the ⋮ button (Left), so D-pad Up from the player buttons still passes the
    // seek bar and the replace button on its way to the ⋮ menu.
    var menuFocused by mutableStateOf(false)
    var infoFocused by mutableStateOf(false)

    // True while the info view (artist, album and lyrics, opened from the toolbar) is showing.
    var showInfo by mutableStateOf(false)
    // The selected player is playing: the screen stays on only then, so the Android screensaver can start on pause
    var playing by mutableStateOf(false)
    // Info view shows timed lyrics: it stays open (no idle close)
    var infoKeepOpen by mutableStateOf(false)

    // True while the Queue panel (button at the bottom right) is showing.
    var showQueue by mutableStateOf(false)
    // Set by the open Browse / Queue panel: puts the focus back inside it (true when it did)
    var panelRefocus: (() -> Boolean)? = null
    // Whether anything on the Now Playing screen has focus, and how to give it back (true when it did)
    var anyFocus = true
    var refocus: (() -> Boolean)? = null

    // The color of the progress bar (taken from the album cover), so other
    // panels can use the same color.
    var accentColor by mutableStateOf(Color.White)

    // Name of the mix plugin that is on right now, shown next to the "Mix"
    // title of the browse panel (empty when none is on).
    var activeMixLabel by mutableStateOf("")
    var activeMixIcon by mutableStateOf<ImageVector?>(null)

    // True after a long stretch without remote input: the focus ring is
    // hidden (focus itself stays put) until the next key press.
    var focusRingHidden by mutableStateOf(false)

    // Volume of the current player (0-100), whether it is muted, and whether
    // the player accepts volume changes at all (use_volume_control).
    var volume by mutableStateOf(0)
    var volumeMuted by mutableStateOf(false)
    var volumeAdjustable by mutableStateOf(false)
    // True when slider and volume keys control this device's own volume (see DeviceVolume).
    var deviceVolumeMode by mutableStateOf(false)

    // When the volume was last changed here (ms): the slider shows for a few
    // seconds after, and the polled value is ignored briefly so it doesn't jump back.
    var volumeShownAt by mutableStateOf(0L)
    // The volume slider is on screen (focused or just changed); the lyrics line makes room for it
    var volumeSliderVisible by mutableStateOf(false)
    // When the volume was last changed by this app itself (not by the player): only then is the polled value ignored
    var volumeLocalAt = 0L

    // The volume the server reported at the previous poll (and for which player), to notice a
    // change made on the player itself (knob, remote, Material): the slider then shows for a moment.
    var lastServerVolume = -1
    var lastServerMuted = false
    var lastServerMac = ""

    fun bumpVolume(delta: Int) {
        volume = (volume + delta).coerceIn(0, 100)
        volumeShownAt = System.currentTimeMillis()
        volumeLocalAt = volumeShownAt
    }

    fun toggleMuteLocal() {
        volumeMuted = !volumeMuted
        volumeShownAt = System.currentTimeMillis()
        volumeLocalAt = volumeShownAt
    }
}
