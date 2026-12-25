package com.example.lmsnowplaying

import com.example.lmsnowplaying.composable.focusFill
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.wrapContentHeight
import com.example.lmsnowplaying.composable.lyricSubtitleIndex
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MusicNote
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import com.example.lmsnowplaying.composable.RepeatOffIcon
import com.example.lmsnowplaying.composable.ShuffleOffIcon
import com.example.lmsnowplaying.composable.ShuffleReleasesIcon
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import com.example.lmsnowplaying.composable.FocusIconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.paint
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.util.DebugLogger
import com.commit451.coiltransformations.BlurTransformation
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import com.example.lmsnowplaying.composable.BrowseScreen
import com.example.lmsnowplaying.composable.PlayPauseButton
import com.example.lmsnowplaying.composable.PlayerSelector
import com.example.lmsnowplaying.composable.QueueButton
import com.example.lmsnowplaying.composable.Starfield
import com.example.lmsnowplaying.helpers.HandleButton
import com.example.lmsnowplaying.network.logitechmediaserver.BasicAuthInterceptor
import com.example.lmsnowplaying.network.jellyfin.JellyfinApi
import com.example.lmsnowplaying.network.logitechmediaserver.LMS
import com.example.lmsnowplaying.settings.AppConfig
import com.example.lmsnowplaying.settings.SettingsRepository
import com.example.lmsnowplaying.settings.NavState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient


@Composable
@Preview(heightDp = 540, widthDp = 960)
fun SecondaryScreen(){
    val currentView = LocalView.current
    DisposableEffect(NavState.playing){
        currentView.keepScreenOn = NavState.playing
        onDispose {
            currentView.keepScreenOn = false
        }
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier
        .background(Color.Blue)
        .onKeyEvent {
            HandleButton(it)
            false
        }
        .fillMaxSize()) {
        PlayerScreen()
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(){

    var songName by remember { mutableStateOf("Song Name") }
    var artistName by remember { mutableStateOf("Artist") }
    var albumName by remember { mutableStateOf("") }
    var trackNum by remember { mutableStateOf(0) }
    // artwork_url the cover was made from: a stream sends its station logo first and the real cover a bit later
    var shownArtworkUrl by remember { mutableStateOf("") }
    var albumYear by remember { mutableStateOf("") }
    var jellyfinArtUrl by remember { mutableStateOf("")}
    var lmsArtUrl by remember { mutableStateOf("")}
    var artistDefaultArtUrl by remember { mutableStateOf("")}
    var albumArtUrl by remember { mutableStateOf("")}
    var streamService by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf(LMS.isPlaying) }
    LaunchedEffect(playing) { NavState.playing = playing }
    var elapsedTime by remember { mutableStateOf(LMS.elapsedTime) }
    // Player stopped: the bar stays at 0:00 and cannot be moved (the server would start at the beginning anyway)
    var stopped by remember { mutableStateOf(LMS.isStopped) }
    var trackDuration by remember { mutableStateOf(LMS.trackDuration) }

    // Seeking with the progress bar: left/right move a pending target, which
    // is sent to the server shortly after the last key press. Holding the key
    // seeks faster.
    var seekTarget by remember { mutableStateOf<Double?>(null) }
    var seekKick by remember { mutableStateOf(0) }
    var lastSeekAt by remember { mutableStateOf(0L) }
    var lastSeekKeyAt by remember { mutableStateOf(0L) }
    val seekSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val seekFocused by seekSource.collectIsFocusedAsState()
    LaunchedEffect(seekKick) {
        if (seekTarget != null) {
            delay(500)
            val t = seekTarget
            if (t != null) {
                elapsedTime = t
                lastSeekAt = System.currentTimeMillis()
                seekTarget = null
                CoroutineScope(Dispatchers.IO).launch { LMS.seekTo(t.toInt()) }
            }
        }
    }
    // Own clock while playing: counts a second at a time between the 2 s polls
    // (each poll sets it right again), so the progress bar moves smoothly.
    LaunchedEffect(playing) {
        while (playing) {
            delay(1000)
            if (seekTarget == null && System.currentTimeMillis() - lastSeekAt > 1500) {
                val next = elapsedTime + 1.0
                elapsedTime = if (trackDuration > 0) minOf(next, trackDuration) else next
            }
        }
    }
    var currentSong = ""

    var nextTitle by remember { mutableStateOf("") }
    var nextArtist by remember { mutableStateOf("") }
    var nextCoverUrl by remember { mutableStateOf("") }

    // Repeat (0 off, 1 song, 2 queue), shuffle (0 off, 1 songs, 2 albums)
    // and whether Don't Stop The Music is on for the current player.
    var repeatMode by remember { mutableStateOf(0) }
    var shuffleMode by remember { mutableStateOf(0) }
    var dstmOn by remember { mutableStateOf(false) }

    // MAC of the player whose info is currently on screen
    var shownMac by remember { mutableStateOf("") }

    // Vertical center (in pixels) of the player buttons row, so the Queue
    // button can sit at the same height. -1 until it has been measured.
    var controlsCenterYpx by remember { mutableStateOf(-1f) }
    // Horizontal centres of the Play button and of the played time: a stream's time is placed exactly above Play
    var playCenterXpx by remember { mutableStateOf(-1f) }
    var timeCenterXpx by remember { mutableStateOf(-1f) }

    // False while a stream or a batch plays: the replace-next button is hidden
    var canReplace by remember { mutableStateOf(true) }

    // Auto Mix plugin that is on while a stream plays (shows the start-mix button)
    var streamMixPlugin by remember { mutableStateOf<com.example.lmsnowplaying.network.logitechmediaserver.MixPlugin?>(null) }
    val mediaContext = LocalContext.current.applicationContext

    fun publishMediaState() {
        if (!AppConfig.current.showOnLauncher) return
        val mac = LMS.playerMac
        if (mac == "00:00:00:00:00:00" || mac != shownMac || songName.isBlank() || songName == "Song Name" || stopped || LMS.queueEmpty) {
            LmsMediaSessionService.clear(mediaContext)
            return
        }
        LmsMediaSessionService.publish(
            context = mediaContext,
            playerMac = mac,
            title = songName,
            artist = artistName,
            album = albumName,
            artworkUrl = albumArtUrl,
            durationSeconds = trackDuration,
            positionSeconds = elapsedTime,
            playing = playing,
        )
    }

    LaunchedEffect(Unit){
        while (true){
            if (LMS.playerMac != "00:00:00:00:00:00"){
                CoroutineScope(Dispatchers.IO).launch {
                    streamMixPlugin = LMS.getStreamMixPlugin()
                    canReplace = LMS.canReplaceNext()
                }

                CoroutineScope(Dispatchers.IO).launch {
                    LMS.getPlayModes()?.let {
                        repeatMode = it.repeat
                        shuffleMode = it.shuffle
                        dstmOn = it.dstmProvider.isNotBlank()
                    }
                }

                CoroutineScope(Dispatchers.IO).launch{
                    LMS.status()
                    playing = LMS.isPlaying
                    stopped = LMS.isStopped
                    if (stopped) seekTarget = null
                    // Don't let a poll that is still in flight undo a fresh seek
                    if (System.currentTimeMillis() - lastSeekAt > 1500) elapsedTime = LMS.elapsedTime
                    trackDuration = LMS.trackDuration
                    publishMediaState()
                    val deviceMode = DeviceVolume.active()
                    NavState.deviceVolumeMode = deviceMode
                    NavState.volumeAdjustable = LMS.volumeControl || deviceMode
                    // A change on the player itself (or elsewhere): the server value differs from the
                    // previous poll of the same player. Not for the first poll, not in device mode.
                    val serverVolume = LMS.volume
                    val serverMuted = LMS.volumeMuted
                    val changedOnPlayer = !deviceMode && LMS.volumeControl &&
                        NavState.lastServerMac == LMS.playerMac && NavState.lastServerVolume >= 0 &&
                        (serverVolume != NavState.lastServerVolume || serverMuted != NavState.lastServerMuted)
                    NavState.lastServerMac = LMS.playerMac
                    NavState.lastServerVolume = serverVolume
                    NavState.lastServerMuted = serverMuted
                    // Right after a local change the server may still report the old value
                    if (System.currentTimeMillis() - NavState.volumeLocalAt > 2500) {
                        if (deviceMode) {
                            NavState.volume = DeviceVolume.percent()
                            NavState.volumeMuted = DeviceVolume.isMuted()
                        } else {
                            NavState.volume = serverVolume
                            NavState.volumeMuted = serverMuted
                            if (changedOnPlayer) NavState.volumeShownAt = System.currentTimeMillis()
                        }
                    }
                }

                CoroutineScope(Dispatchers.IO).launch {
                    val macAtStart = LMS.playerMac
                    val result = LMS.update(macAtStart)
                    // The user switched player while this request was in
                    // flight: this answer belongs to the old player, drop it.
                    if (macAtStart != LMS.playerMac) return@launch
                    val _songName = result[0]
                    val _artistName = result[1]
                    val _coverId = result[2]
                    val _portraitId = result[3]
                    // Another player was picked: forget what the previous one
                    // showed. Without this, a player that currently has no
                    // track (stopped/off) never overwrote the old screen, so
                    // it looked as if the switch hadn't happened.
                    if (LMS.playerMac != shownMac) {
                        shownMac = LMS.playerMac
                        currentSong = ""
                        songName = ""
                        artistName = ""
                        albumName = ""
                        albumYear = ""
                        albumArtUrl = ""
                        streamService = ""
                        lmsArtUrl = ""
                        artistDefaultArtUrl = ""
                        jellyfinArtUrl = ""
                    }
                    val _albumName = result.getOrElse(4) { "" }
                    val _albumYear = result.getOrElse(5) { "" }
                    val _artworkUrl = result.getOrElse(6) { "" }
                    // Only skip re-fetching artwork for a song we've already
                    // seen if we actually managed to resolve art for it last
                    // time - otherwise a transient failure (e.g. the getSongInfo
                    // call hiccuping during a library rescan) would leave the
                    // cover/backdrop permanently blank until the next track,
                    // since it would never be retried.
                    // The queue was emptied: nothing is playing, so the screen is cleared too
                    if (_songName == "" && LMS.queueEmpty) {
                        currentSong = ""
                        songName = ""
                        artistName = ""
                        albumName = ""
                        albumYear = ""
                        albumArtUrl = ""
                        streamService = ""
                        lmsArtUrl = ""
                        artistDefaultArtUrl = ""
                        jellyfinArtUrl = ""
                        if (AppConfig.current.showOnLauncher) LmsMediaSessionService.clear(mediaContext)
                        return@launch
                    }
                    if (_songName == "" || (_songName == currentSong && albumArtUrl.isNotEmpty() && _artworkUrl == shownArtworkUrl)) return@launch
                    currentSong = _songName
                    shownArtworkUrl = _artworkUrl
                    trackNum = LMS.currentTrackNum
                    songName = _songName
                    albumName = _albumName
                    albumYear = _albumYear
                    artistName = _artistName
                    streamService = LMS.streamServiceName(result.getOrElse(7) { "" })
                    // Show all artists of the track; the backdrop lookup below keeps using the first one.
                    CoroutineScope(Dispatchers.IO).launch {
                        val all = LMS.getTrackArtists(macAtStart)
                        if (all.isNotBlank() && all.contains(_artistName) && songName == _songName && LMS.playerMac == macAtStart) {
                            artistName = all
                        }
                    }
                    println("Refreshing")
                    // Real Lyrion coverids are hex hashes (e.g. "795fbdde").
                    // For internet radio / streaming-plugin tracks, Lyrion
                    // sometimes sends a synthetic numeric coverid that's just
                    // the same (negative) value as the track id, with no
                    // actual cover behind it - the real art for those comes
                    // via artwork_url instead. Treat a negative numeric coverid
                    // as "no real coverid" so we use artwork_url for it. A positive
                    // number is a real track id and works in /music/<id>/cover.jpg.
                    val coverNum = _coverId.toLongOrNull()
                    val hasRealCoverId = _coverId != "" && (coverNum == null || coverNum > 0)
                    if (!hasRealCoverId && _artworkUrl == ""){
                        // No cover for this track at all - clear every art
                        // field, not just the album art, otherwise the
                        // backdrop keeps showing whatever the previous
                        // track's artist image was.
                        albumArtUrl = ""
                        lmsArtUrl = ""
                        artistDefaultArtUrl = ""
                        jellyfinArtUrl = ""
                    }else if (hasRealCoverId) {
                        albumArtUrl = "${AppConfig.current.lmsUrl}/music/$_coverId/cover.jpg"
                        artistDefaultArtUrl = "${AppConfig.current.lmsUrl}/music/$_coverId/cover.jpg"

                        if (skipArtistBackdrop(_artistName)) {
                            // User prefers the album cover, or this looks like
                            // a multi-artist credit ("A / B", "A & B") - those
                            // rarely have a real photo, so Lyrion/Jellyfin tend
                            // to silently fall back to the album cover anyway,
                            // which just gets repetitive across tracks.
                            lmsArtUrl = ""
                            jellyfinArtUrl = ""
                        } else {
                            // Resolve both candidates. Lyrion's portraitId isn't a
                            // reliable "has a real photo" signal (it can point at
                            // Lyrion's own generic/no-photo artwork), so we always
                            // also try Jellyfin; GetArtistArt tries Jellyfin first,
                            // then Lyrion, then falls back to the blurred cover.
                            lmsArtUrl = if (_portraitId != "") "${AppConfig.current.lmsUrl}/contributor/$_portraitId/image" else ""

                            var tempName = _artistName
                            tempName = tempName.replace(" ", "%20").replace("&", "%26")
                            jellyfinArtUrl = if(!_artistName.contains("[!\"#$%'()*+,-./:;\\\\<=>?@\\[\\]^_`{|}~]".toRegex())){
                                "${AppConfig.current.jellyfinUrl}/Artists/$tempName/Images/Backdrop/${JellyfinApi.GetBackdropIndex(_artistName)}"
                            }else{
                                JellyfinApi.GetArtistUrl(_artistName) ?: ""
                            }
                        }

                        println("DEBUG_ART artist=$_artistName lms=$lmsArtUrl jellyfin=$jellyfinArtUrl")
                    }else{
                        // Remote track (internet radio, Spotify/Tidal-style
                        // plugin, etc.) with no local coverid, but the server
                        // gave us a direct artwork_url for it - use that for
                        // both the small cover and the backdrop fallback.
                        // Lyrion sends this as a path relative to its own
                        // server (e.g. "/imageproxy/https%3A%2F%2F...") rather
                        // than a full URL, so it needs the LMS base URL
                        // prepended before it's usable.
                        val resolvedArtworkUrl = if (_artworkUrl.startsWith("http")) {
                            _artworkUrl
                        } else {
                            "${AppConfig.current.lmsUrl}$_artworkUrl"
                        }
                        albumArtUrl = resolvedArtworkUrl
                        artistDefaultArtUrl = resolvedArtworkUrl
                        lmsArtUrl = ""

                        var tempName = _artistName
                        tempName = tempName.replace(" ", "%20").replace("&", "%26")
                        jellyfinArtUrl = if (!skipArtistBackdrop(_artistName) && _artistName != "" && !_artistName.contains("[!\"#$%'()*+,-./:;\\\\<=>?@\\[\\]^_`{|}~]".toRegex())){
                            "${AppConfig.current.jellyfinUrl}/Artists/$tempName/Images/Backdrop/${JellyfinApi.GetBackdropIndex(_artistName)}"
                        }else{
                            ""
                        }

                        println("DEBUG_ART (remote) artist=$_artistName artwork=$_artworkUrl jellyfin=$jellyfinArtUrl")
                    }
                    publishMediaState()
                }

                CoroutineScope(Dispatchers.IO).launch {
                    val macAtStart = LMS.playerMac
                    val upcoming = LMS.getUpcoming(macAtStart, 2)
                    if (macAtStart != LMS.playerMac) return@launch
                    val next = upcoming.getOrNull(1)
                    if (next != null) {
                        nextTitle = next.title
                        nextArtist = next.artist
                        // Streams have a made-up negative cover id with no picture behind it: they have an artwork address instead
                        val realCover = next.coverId.isNotEmpty() && (next.coverId.toLongOrNull() ?: 0L) >= 0L
                        nextCoverUrl = when {
                            realCover -> "${AppConfig.current.lmsUrl}/music/${next.coverId}/cover.jpg"
                            next.artworkUrl.startsWith("http") -> next.artworkUrl
                            next.artworkUrl.isNotBlank() -> "${AppConfig.current.lmsUrl}/" + next.artworkUrl.trimStart('/')
                            else -> ""
                        }
                    } else {
                        nextTitle = ""
                        nextArtist = ""
                        nextCoverUrl = ""
                    }
                }
            } else {
                // No player: nothing plays, so the clock and the progress bar stand still
                playing = false
                elapsedTime = 0.0
                trackDuration = 0.0
                if (AppConfig.current.showOnLauncher) LmsMediaSessionService.clear(mediaContext)
            }
            delay(2000)
        }
    }

    // Progress bar color follows the album cover's main color
    var accentColor by remember { mutableStateOf(Color.White) }
    LaunchedEffect(albumArtUrl) {
        if (albumArtUrl.isBlank()) accentColor = Color.White
    }
    // The keyboard must not push the whole screen up: the window stays put, the Browse panel moves (NavState.typing)
    val hostContext = LocalContext.current
    DisposableEffect(Unit) {
        var ctx = hostContext
        while (ctx is android.content.ContextWrapper && ctx !is android.app.Activity) ctx = ctx.baseContext
        val window = (ctx as? android.app.Activity)?.window
        val oldMode = window?.attributes?.softInputMode
        window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        onDispose { if (window != null && oldMode != null) window.setSoftInputMode(oldMode) }
    }
    val animatedAccent by androidx.compose.animation.animateColorAsState(accentColor, label = "accent")
    LaunchedEffect(animatedAccent) { NavState.accentColor = animatedAccent }

    // After a while without any remote input, D-pad focus returns to the
    // play/pause button (unless the options menu is open).
    val playFocusRequester = remember { FocusRequester() }
    // The track title as the way to the info view (instead of the info button)
    val titleFocus = remember { FocusRequester() }
    // The button that replaces the next track; Up from Play goes there, Up from there to the title
    val replaceFocus = remember { FocusRequester() }
    var titleFocused by remember { mutableStateOf(false) }
    var lastKeyTime by remember { mutableStateOf(System.currentTimeMillis()) }
    // Later (after 30s) the focus ring itself is hidden too, until the next key press.
    var refocused by remember { mutableStateOf(false) }
    var playHasFocus by remember { mutableStateOf(false) }
    var playFocusLostAt by remember { mutableStateOf(0L) }
    // At start the layout can still swap (new artwork, player data) and take the
    // focus away from the play button: keep asking for a few seconds, until the
    // user presses a key.
    LaunchedEffect(Unit) {
        if (!NavState.focusPlayButtonOnStart) return@LaunchedEffect
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < 4000 && lastKeyTime <= start) {
            if (!playHasFocus && !NavState.menuOpen && !NavState.tipOpen && !NavState.showBrowse && !NavState.showQueue) {
                try { playFocusRequester.requestFocus() } catch (_: Exception) { }
            }
            delay(150)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            if (NavState.menuOpen || NavState.tipOpen) continue
            val idle = System.currentTimeMillis() - maxOf(lastKeyTime, NavState.lastTyped)
            // The browse (☰) panel closes by itself after the same idle time,
            // and focus goes back to the play button.
            if (NavState.showBrowse || NavState.showQueue || NavState.showInfo) {
                // The info view is for reading, so it stays open longer
                if (NavState.showInfo && NavState.infoKeepOpen) continue
                if (idle > (if (NavState.showInfo || NavState.browseInfo != null) 120_000 else 15_000)) {
                    NavState.browseInfo = null
                    NavState.showBrowse = false
                    NavState.showQueue = false
                    NavState.showInfo = false
                    try { playFocusRequester.requestFocus() } catch (_: Exception) { }
                    refocused = true
                }
                continue
            }
            // Focus lost without any key press (e.g. after the server restarts): give it back quickly
            if (playFocusLostAt > 0L && !playHasFocus && System.currentTimeMillis() - playFocusLostAt > 800 &&
                maxOf(lastKeyTime, NavState.lastTyped) < playFocusLostAt) {
                try { playFocusRequester.requestFocus() } catch (_: Exception) { }
                playFocusLostAt = 0L
            }
            // Keep asking until the play button really has focus: the layout
            // can swap (new artwork) and throw the old button away with its
            // focus, which used to leave it on e.g. the queue button.
            if (idle > 15_000 && !playHasFocus) {
                try { playFocusRequester.requestFocus() } catch (_: Exception) { }
                refocused = true
            }
            if (idle > 30_000) {
                NavState.focusRingHidden = true
            }
        }
    }

    // While the volume slider shows after a change on the player itself, follow the player's
    // volume twice a second (one small request), so the slider keeps up with a turning knob.
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            val now = System.currentTimeMillis()
            if (now - NavState.volumeShownAt < 4000 && now - NavState.volumeLocalAt > 2500 &&
                !NavState.deviceVolumeMode && NavState.volumeAdjustable && LMS.playerMac != "00:00:00:00:00:00") {
                val mac = LMS.playerMac
                val signed = withContext(Dispatchers.IO) { LMS.fetchVolume() } ?: continue
                if (mac != LMS.playerMac) continue
                val v = Math.abs(signed)
                val m = signed < 0
                if (v != NavState.lastServerVolume || m != NavState.lastServerMuted) {
                    NavState.volume = v
                    NavState.volumeMuted = m
                    NavState.lastServerVolume = v
                    NavState.lastServerMuted = m
                    NavState.volumeShownAt = System.currentTimeMillis()
                }
            }
        }
    }

    // A D-pad key while nothing has focus (e.g. after a mouse click) comes here from
    // MainActivity: back into the open panel, or to Play/Pause, instead of where Android picks
    DisposableEffect(Unit) {
        NavState.refocus = {
            if (NavState.menuOpen || NavState.tipOpen || NavState.showInfo || NavState.showSettings || NavState.browseInfo != null) false
            else if (NavState.showBrowse || NavState.showQueue) NavState.panelRefocus?.invoke() == true
            else try { playFocusRequester.requestFocus(); true } catch (_: Exception) { false }
        }
        onDispose { NavState.refocus = null; NavState.anyFocus = true }
    }

    // Timed lyrics of the playing track, for the lyrics line under the buttons (only when that setting is on)
    var lyricLines by remember { mutableStateOf<List<LMS.LyricLine>?>(null) }
    LaunchedEffect(artistName, songName, AppConfig.current.showLyricsLine) {
        lyricLines = null
        if (AppConfig.current.showLyricsLine && artistName.isNotBlank() && songName.isNotBlank()) {
            lyricLines = withContext(Dispatchers.IO) {
                if (LMS.getLyrics(artistName, songName).isBlank()) null else LMS.getSyncedLyrics(artistName, songName)
            }
        }
    }
    val lyricText = if (AppConfig.current.showLyricsLine) lyricLines?.let { l ->
        lyricSubtitleIndex(l, (elapsedTime * 1000).toLong()).takeIf { it >= 0 }?.let { l[it].text }
    } else null

    Box(contentAlignment = Alignment.Center, modifier = Modifier
        .onFocusChanged { NavState.anyFocus = it.hasFocus }
        .onPreviewKeyEvent {
            lastKeyTime = System.currentTimeMillis()
            refocused = false
            NavState.focusRingHidden = false
            false
        }
        .background(Color.Black)
        .fillMaxSize()) {


        GetArtistArt(jellyfinArtUrl, lmsArtUrl, artistDefaultArtUrl){


            Row(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 80.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier
                    .size((240 + 20 * AppConfig.current.npCoverStep).dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)){
                    GetAlbumArt(albumArtUrl, onColor = { accentColor = it })
                    // Streaming service of the track (Qobuz, Tidal, Spotify, Deezer, YouTube Music)
                    if (streamService.isNotEmpty()) {
                        // Logo when the app has one (res/drawable-nodpi/badge_<service>.png),
                        // otherwise the service name as text.
                        val badgeContext = LocalContext.current
                        val badgeRes = remember(streamService) {
                            badgeContext.resources.getIdentifier(
                                "badge_" + streamService.lowercase().replace(" ", "_"),
                                "drawable", badgeContext.packageName
                            )
                        }
                        if (badgeRes != 0) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(badgeRes),
                                contentDescription = streamService,
                                alpha = 0.6f,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        } else {
                            // The service logo from the server's Material plugin (top right, like Material);
                            // the name as text when the server has none for this service.
                            var logo by remember(streamService) { mutableStateOf(0) } // 0 loading, 1 shown, 2 none
                            val logoLoader = com.example.lmsnowplaying.composable.rememberLmsImageLoader()
                            val slug = streamService.lowercase().replace(" ", "-")
                            coil.compose.AsyncImage(
                                model = "${com.example.lmsnowplaying.settings.AppConfig.current.lmsUrl}/material/svg/$slug?c=fff",
                                imageLoader = logoLoader,
                                contentDescription = streamService,
                                onSuccess = { logo = 1 },
                                onError = { logo = 2 },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(28.dp)
                            )
                            if (logo == 2) {
                                Text(
                                    text = streamService,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.7f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.size(24.dp))
                // The text block is centred against the cover, whatever the cover size
                Column(verticalArrangement = Arrangement.Center, modifier = Modifier.weight(1f).height((240 + 20 * AppConfig.current.npCoverStep).dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(if (AppConfig.current.showTrackNumber && trackNum > 0) "%02d \u2022 %s".format(trackNum, songName) else songName, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (AppConfig.current.titleInfo) Modifier
                                        .focusRequester(titleFocus)
                                        .onFocusChanged { titleFocused = it.isFocused }
                                        .onPreviewKeyEvent { e ->
                                            // Down: to the replace button when there is one, else back to Play/Pause
                                            if (e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown && e.key == androidx.compose.ui.input.key.Key.DirectionDown) {
                                                try { if (canReplace && nextTitle.isNotBlank()) replaceFocus.requestFocus() else playFocusRequester.requestFocus() } catch (_: Exception) { }
                                                true
                                            } else false
                                        }
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (titleFocused) focusFill(0.25f) else Color.Transparent)
                                        .clickable {
                                            NavState.showBrowse = false
                                            NavState.showQueue = false
                                            NavState.showInfo = !NavState.showInfo
                                        }
                                    else Modifier
                                )
                                .basicMarquee(iterations = Int.MAX_VALUE)
                        )
                    }
                    Spacer(modifier = Modifier.size(10.dp))

                    val byLabel = stringResource(R.string.now_playing_by_label)
                    val fromLabel = stringResource(R.string.now_playing_from_label)
                    val mutedWhite = Color.White.copy(alpha = 0.65f)

                    Text(
                        buildAnnotatedString {
                            if (AppConfig.current.showByFrom) withStyle(SpanStyle(color = mutedWhite)) { append("$byLabel ") }
                            withStyle(SpanStyle(color = Color.White)) { append(artistName) }
                        },
                        fontSize = (14 + 2 * AppConfig.current.npTextStep).sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE)
                    )

                    if (albumName.isNotBlank()) {
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            buildAnnotatedString {
                                if (AppConfig.current.showByFrom) withStyle(SpanStyle(color = mutedWhite)) { append("$fromLabel ") }
                                withStyle(SpanStyle(color = Color.White)) {
                                    // Some streams send the album as "| Name": shown as a bullet, like Material
                                    val shownAlbum = if (albumName.startsWith("|")) "\u2022 " + albumName.trimStart('|', ' ') else albumName
                                    append(if (albumYear.isNotBlank() && albumYear != "0") "$shownAlbum ($albumYear)" else shownAlbum)
                                }
                            },
                            fontSize = (14 + 2 * AppConfig.current.npTextStep).sp,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(iterations = Int.MAX_VALUE)
                        )
                    }
                    if (AppConfig.current.showTrackInfoLine) {
                        com.example.lmsnowplaying.composable.TrackInfoLine(songName)
                    }
                    if (nextTitle.isNotBlank()) {
                        Spacer(modifier = Modifier.size(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)) {
                                GetAlbumArt(nextCoverUrl)
                            }
                            Spacer(modifier = Modifier.size(12.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    stringResource(R.string.now_playing_next_label),
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.sp,
                                )
                                Text(
                                    if (nextArtist.isNotBlank()) "$nextTitle – $nextArtist" else nextTitle,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                )
                            }
                            if (canReplace) {
                                Spacer(modifier = Modifier.size(8.dp))
                                QueueButton(
                                    focusRequester = replaceFocus,
                                    onUp = if (AppConfig.current.titleInfo) ({ try { titleFocus.requestFocus() } catch (_: Exception) { } }) else null
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.size(24.dp))

            val progress = if (trackDuration > 0.0) {
                ((seekTarget ?: elapsedTime) / trackDuration).toFloat().coerceIn(0f, 1f)
            } else 0f

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 80.dp)
            ) {
                Text(
                    formatDuration(seekTarget ?: elapsedTime), color = Color.White, fontSize = 14.sp,
                    modifier = Modifier
                        .onGloballyPositioned { timeCenterXpx = it.positionInRoot().x + it.size.width / 2f }
                        .offset {
                            val dx = if (trackDuration <= 0.0 && playCenterXpx >= 0f && timeCenterXpx >= 0f) playCenterXpx - timeCenterXpx else 0f
                            androidx.compose.ui.unit.IntOffset(dx.toInt(), 0)
                        }
                )
                // A stream has no length: only the played time shows, in the middle
                if (trackDuration > 0.0) Spacer(modifier = Modifier.size(12.dp))
                // Progress bar with a position dot. The track is a neutral
                // translucent white (not a tint of the accent), so the bar
                // stays readable on any blurred background; the dot has a
                // soft dark rim so it shows up on light bars too.
                androidx.compose.foundation.Canvas(
                    modifier = (if (trackDuration > 0.0) Modifier.weight(1f).height(16.dp) else Modifier.size(0.dp))
                        .onKeyEvent { event ->
                            if (event.type != androidx.compose.ui.input.key.KeyEventType.KeyDown || trackDuration <= 0.0 || stopped) return@onKeyEvent false
                            val dir = when (event.key) {
                                androidx.compose.ui.input.key.Key.DirectionLeft -> -1
                                androidx.compose.ui.input.key.Key.DirectionRight -> 1
                                else -> return@onKeyEvent false
                            }
                            val rc = event.nativeKeyEvent.repeatCount
                            val now = System.currentTimeMillis()
                            // Held key: act at most ~7 times a second, and
                            // grow the step the longer the key is held.
                            if (rc > 0 && now - lastSeekKeyAt < 150) return@onKeyEvent true
                            lastSeekKeyAt = now
                            val mult = (1 + rc / 40).coerceAtMost(6)
                            val base = seekTarget ?: elapsedTime
                            seekTarget = (base + dir * AppConfig.current.seekStep * mult)
                                .coerceIn(0.0, (trackDuration - 1).coerceAtLeast(0.0))
                            seekKick++
                            true
                        }
                        .focusable(enabled = trackDuration > 0.0 && !stopped, interactionSource = seekSource)
                ) {
                    // A stream has no length: no bar to run
                    if (trackDuration <= 0.0) return@Canvas
                    val barHeight = (if (seekFocused) 8.dp else 4.dp).toPx()
                    val dotRadius = (if (seekFocused) 7.5.dp else 3.5.dp).toPx()
                    val centerY = size.height / 2f
                    val radius = androidx.compose.ui.geometry.CornerRadius(barHeight / 2f)
                    // Cover colour theme: what is still to come is a lighter shade of the played colour, the dot has the played colour
                    val tinted = AppConfig.current.coverColor && animatedAccent != Color.White
                    drawRoundRect(
                        color = if (tinted) {
                            // A light played colour gets a dim rest of the same colour, a dark one a lighter rest, so the two stay apart
                            if (animatedAccent.luminance() > 0.4f) animatedAccent.copy(alpha = 0.3f)
                            else androidx.compose.ui.graphics.lerp(animatedAccent, Color.White, 0.5f).copy(alpha = 0.85f)
                        } else Color.White.copy(alpha = 0.3f),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, centerY - barHeight / 2f),
                        size = androidx.compose.ui.geometry.Size(size.width, barHeight),
                        cornerRadius = radius,
                    )
                    val playedWidth = size.width * progress
                    if (playedWidth > 0f) {
                        drawRoundRect(
                            color = animatedAccent,
                            topLeft = androidx.compose.ui.geometry.Offset(0f, centerY - barHeight / 2f),
                            size = androidx.compose.ui.geometry.Size(playedWidth, barHeight),
                            cornerRadius = radius,
                        )
                    }
                    val dotX = playedWidth.coerceIn(dotRadius, (size.width - dotRadius).coerceAtLeast(dotRadius))
                    val dotCenter = androidx.compose.ui.geometry.Offset(dotX, centerY)
                    drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = dotRadius + 1.dp.toPx(), center = dotCenter)
                    drawCircle(color = if (tinted) animatedAccent else Color.White, radius = dotRadius, center = dotCenter)
                }
                // Streams have no length: no total, as in Material
                if (trackDuration > 0.0) {
                    Spacer(modifier = Modifier.size(12.dp))
                    Text(formatDuration(trackDuration), color = Color.White, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.size(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.onGloballyPositioned { c ->
                    controlsCenterYpx = c.positionInRoot().y + c.size.height / 2f
                }
            ) {
                val toastContext = LocalContext.current.applicationContext

                // Start-mix button: only while a stream plays or the queue is empty and an Auto Mix
                // plugin is on (it doesn't start a mix by itself). The slot is
                // always reserved (and mirrored on the right) so the row
                // doesn't shift when the button shows up.
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                    val mixPlugin = streamMixPlugin
                    if (mixPlugin != null) {
                        FocusIconButton(
                            onClick = {
                                CoroutineScope(Dispatchers.IO).launch {
                                    LMS.mixAction(mixPlugin, com.example.lmsnowplaying.network.logitechmediaserver.MixAction.START_MIX)
                                    streamMixPlugin = null
                                }
                                Toast.makeText(toastContext, toastContext.getString(R.string.mix_started_toast, mixPlugin.label), Toast.LENGTH_SHORT).show()
                            },
                            size = 48.dp,
                        ) {
                            Icon(
                                modifier = Modifier.size(26.dp),
                                tint = Color.White,
                                imageVector = when (mixPlugin) {
                                    com.example.lmsnowplaying.network.logitechmediaserver.MixPlugin.SUGARCUBE -> com.example.lmsnowplaying.composable.SugarCubeIcon
                                    com.example.lmsnowplaying.network.logitechmediaserver.MixPlugin.RANDOMFLOW -> com.example.lmsnowplaying.composable.RandomFlowIcon
                                    else -> com.example.lmsnowplaying.composable.MipsterIcon
                                },
                                contentDescription = "Start ${mixPlugin.label} mix",
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.size(32.dp))

                // Repeat: off -> queue -> single song -> Don't Stop The Music -> off.
                // The last step only exists once a Don't Stop The Music
                // provider has been seen for this player (it needs one to switch on).
                FocusIconButton(
                    onClick = {
                        // An active repeat mode wins over Don't Stop The Music
                        // (which doesn't kick in while repeating anyway)
                        val current = when {
                            repeatMode == 2 -> 1
                            repeatMode == 1 -> 2
                            dstmOn -> 3
                            else -> 0
                        }
                        val next = (current + 1) % 4
                        when (next) {
                            0 -> { repeatMode = 0; dstmOn = false }
                            1 -> { repeatMode = 2; dstmOn = false }
                            2 -> { repeatMode = 1; dstmOn = false }
                            else -> { repeatMode = 0; dstmOn = true }
                        }
                        Toast.makeText(
                            toastContext,
                            when (next) {
                                1 -> toastContext.getString(R.string.repeat_queue)
                                2 -> toastContext.getString(R.string.repeat_one)
                                3 -> toastContext.getString(R.string.repeat_dstm)
                                else -> toastContext.getString(R.string.repeat_off)
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                        CoroutineScope(Dispatchers.IO).launch {
                            when (next) {
                                0 -> { LMS.setRepeat(0); if (current == 3) LMS.setDstmProvider("0") }
                                1 -> { LMS.setRepeat(2); if (current == 3) LMS.setDstmProvider("0") }
                                2 -> { LMS.setRepeat(1); if (current == 3) LMS.setDstmProvider("0") }
                                else -> {
                                    LMS.setRepeat(0)
                                    val provider = LMS.ensureDstmProvider()
                                    if (provider.isBlank()) {
                                        // Nothing to switch on: fall back to "no repeat"
                                        repeatMode = 0
                                        dstmOn = false
                                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                                            Toast.makeText(toastContext, toastContext.getString(R.string.no_dstm_source), Toast.LENGTH_SHORT).show()
                                        }
                                    } else LMS.setDstmProvider(provider)
                                }
                            }
                        }
                    },
                    size = 48.dp,
                ) {
                    Icon(
                        modifier = Modifier.size(26.dp),
                        tint = if (!dstmOn && repeatMode == 0) Color.White.copy(alpha = 0.4f) else Color.White,
                        // like Material: slashed loop = off, loop = queue,
                        // loop with 1 = single song, infinity = Don't Stop The Music
                        imageVector = when {
                            repeatMode == 1 -> Icons.Filled.RepeatOne
                            repeatMode == 2 -> Icons.Filled.Repeat
                            dstmOn -> Icons.Filled.AllInclusive
                            else -> RepeatOffIcon
                        },
                        contentDescription = "Repeat",
                    )
                }
                Spacer(modifier = Modifier.size(32.dp))

                FocusIconButton(
                    onClick = {
                        CoroutineScope(Dispatchers.IO).launch {
                            LMS.prev()
                        }
                    },
                    size = 48.dp,
                ) {
                    Icon(modifier = Modifier.size(32.dp), tint = Color.White, imageVector = Icons.Filled.SkipPrevious, contentDescription = "Previous")
                }
                Spacer(modifier = Modifier.size(32.dp))
                // If a default player was already auto-selected on start,
                // there's nothing to set up via the options menu - so put
                // initial D-pad focus straight on the play button instead.
                LaunchedEffect(Unit) {
                    if (NavState.focusPlayButtonOnStart && !NavState.startFocusDone) {
                        NavState.startFocusDone = true
                        playFocusRequester.requestFocus()
                    }
                }

                // Short press: play or pause (wakes the player first when it is off)
                val togglePlay: () -> Unit = {
                        if (LMS.playerMac != "00:00:00:00:00:00") {
                            val newPlaying = !playing
                            playing = newPlaying
                            if (newPlaying) stopped = false
                            CoroutineScope(Dispatchers.IO).launch {
                                // Explicitly wake the player before resuming
                                // playback - some players (e.g. Squeezelite)
                                // ignore "play" while still flagged powered
                                // off, unlike hardware players that tend to
                                // wake implicitly on a play command.
                                if (newPlaying) {
                                    LMS.power(true)
                                    // Some players resume by themselves when powered on
                                    // (their own setting); a "play" on top of that restarts
                                    // the track from the beginning. So check first.
                                    delay(800)
                                    LMS.status()
                                    if (!LMS.isPlaying) LMS.playPause(true)
                                } else {
                                    LMS.playPause(false)
                                }
                            }
                        }
                }
                // Long press on OK: stop. The track starts from the beginning with the next play.
                var playOkLong by remember { mutableStateOf(false) }
                val stopPlayback: () -> Unit = {
                    if (LMS.playerMac != "00:00:00:00:00:00") {
                        playing = false
                        stopped = true
                        seekTarget = null
                        elapsedTime = 0.0
                        lastSeekAt = System.currentTimeMillis()
                        CoroutineScope(Dispatchers.IO).launch { LMS.stop() }
                    }
                }
                FocusIconButton(
                    size = 52.dp,
                    modifier = Modifier
                        .onGloballyPositioned { playCenterXpx = it.positionInRoot().x + it.size.width / 2f }
                        .focusRequester(playFocusRequester)
                        .onPreviewKeyEvent { e ->
                            val k = e.key
                            // Up: to the track title, when that opens the info view (with a replace button it comes first)
                            if (AppConfig.current.titleInfo && !(canReplace && nextTitle.isNotBlank()) && k == androidx.compose.ui.input.key.Key.DirectionUp) {
                                if (e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) {
                                    try { titleFocus.requestFocus() } catch (_: Exception) { }
                                }
                                return@onPreviewKeyEvent true
                            }
                            val isOk = k == androidx.compose.ui.input.key.Key.DirectionCenter ||
                                k == androidx.compose.ui.input.key.Key.Enter || k == androidx.compose.ui.input.key.Key.NumPadEnter
                            if (!isOk) return@onPreviewKeyEvent false
                            when (e.type) {
                                androidx.compose.ui.input.key.KeyEventType.KeyDown -> {
                                    val repeat = e.nativeKeyEvent.repeatCount
                                    if (repeat == 0) playOkLong = false
                                    if (repeat >= 1 && !playOkLong) { playOkLong = true; stopPlayback() }
                                    true
                                }
                                androidx.compose.ui.input.key.KeyEventType.KeyUp -> {
                                    if (playOkLong) playOkLong = false else togglePlay()
                                    true
                                }
                                else -> false
                            }
                        }
                        .onFocusChanged {
                            playHasFocus = it.isFocused
                            // Only a loss without recent key input counts (the remote did not cause it)
                            playFocusLostAt = if (it.isFocused || System.currentTimeMillis() - maxOf(lastKeyTime, NavState.lastTyped) < 1500) 0L else System.currentTimeMillis()
                        },
                    onClick = togglePlay
                ) {
                    PlayPauseButton(playing)
                }
                Spacer(modifier = Modifier.size(32.dp))
                FocusIconButton(
                    onClick = {
                        CoroutineScope(Dispatchers.IO).launch {
                            LMS.next()
                        }
                    },
                    size = 48.dp,
                ) {
                    Icon(modifier = Modifier.size(32.dp), tint = Color.White, imageVector = Icons.Filled.SkipNext, contentDescription = "Next")
                }
                Spacer(modifier = Modifier.size(32.dp))

                // Shuffle: off -> songs -> albums (releases), like the Material skin
                FocusIconButton(
                    onClick = {
                        val next = (shuffleMode + 1) % 3
                        shuffleMode = next
                        Toast.makeText(
                            toastContext,
                            when (next) {
                                1 -> toastContext.getString(R.string.shuffle_songs)
                                2 -> toastContext.getString(R.string.shuffle_releases)
                                else -> toastContext.getString(R.string.shuffle_off)
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                        CoroutineScope(Dispatchers.IO).launch { LMS.setShuffle(next) }
                    },
                    size = 48.dp,
                ) {
                    Icon(
                        modifier = Modifier.size(26.dp),
                        tint = when (shuffleMode) {
                            0 -> Color.White.copy(alpha = 0.4f)
                            1 -> Color.White
                            else -> animatedAccent
                        },
                        // like Material: off = parallel arrows, songs = crossed
                        // arrows, releases = crossed arrows with a record
                        imageVector = when (shuffleMode) {
                            0 -> ShuffleOffIcon
                            1 -> Icons.Filled.Shuffle
                            else -> ShuffleReleasesIcon
                        },
                        contentDescription = "Shuffle",
                    )
                }
                // Mirror of the start-mix slot on the left (keeps the row centered)
                Spacer(modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.size(48.dp))
            }

            // Volume slider in the bottom space (same total height either way);
            // only for players that accept volume changes.
            // SB Player has no fixed-volume mode, so its slider can be hidden in Settings.
            val sliderHidden = AppConfig.current.localPlayerApp == SettingsRepository.LOCAL_PLAYER_SBPLAYER &&
                !AppConfig.current.showVolumeSlider
            if (NavState.volumeAdjustable && !sliderHidden) {
                Spacer(modifier = Modifier.size(12.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    LyricsLine(lyricText, AppConfig.current.lyricsLineStep, AppConfig.current.lyricsLineAccent, AppConfig.current.lyricsLineLight)
                    com.example.lmsnowplaying.composable.VolumeSlider()
                }
                Spacer(modifier = Modifier.size(12.dp))
            } else {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(64.dp)) { LyricsLine(lyricText, AppConfig.current.lyricsLineStep, AppConfig.current.lyricsLineAccent, AppConfig.current.lyricsLineLight) }
            }

        }

        // Bottom-left, in line with the player buttons (mirror of the queue button):
        // opens the library browser (like Material's menu button).
        // When the panel is closed by the user (not by the idle timeout,
        // which sends focus to the play button), focus returns to this button.
        val queueDensity = LocalDensity.current
        val queueTopDp = if (controlsCenterYpx >= 0f)
            with(queueDensity) { controlsCenterYpx.toDp() } - 20.dp
        else 400.dp
        val browseButtonFocus = remember { FocusRequester() }
        var browseWasOpen by remember { mutableStateOf(false) }
        LaunchedEffect(NavState.showBrowse) {
            if (browseWasOpen && !NavState.showBrowse &&
                System.currentTimeMillis() - lastKeyTime < 15_000) {
                try { browseButtonFocus.requestFocus() } catch (_: Exception) { }
            }
            browseWasOpen = NavState.showBrowse
        }
        FocusIconButton(
            onClick = {
                NavState.showQueue = false
                NavState.showInfo = false
                NavState.showBrowse = true
            },
            size = 40.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = queueTopDp)
                .padding(start = 80.dp)
                .focusRequester(browseButtonFocus)
        ) {
            Icon(
                modifier = Modifier.size(24.dp),
                tint = Color.LightGray,
                imageVector = Icons.Filled.Menu,
                contentDescription = "Browse library",
            )
        }

        // Bottom-right: opens the play queue (like Material's queue button)
        // In line with the player buttons (same height) and with the ⋮ menu
        // above (same distance from the right edge).
        FocusIconButton(
            onClick = {
                NavState.showBrowse = false
                NavState.showInfo = false
                NavState.showQueue = !NavState.showQueue
            },
            size = 40.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = queueTopDp)
                .padding(end = 75.dp)
        ) {
            Icon(
                modifier = Modifier.size(24.dp),
                tint = Color.LightGray,
                imageVector = Icons.Filled.QueueMusic,
                contentDescription = "Queue",
            )
        }

        // The queue panel, floating above the button
        if (NavState.showQueue) {
            val screenHeightDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
            Box(modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 60.dp, bottom = (screenHeightDp - queueTopDp + 6.dp).coerceAtLeast(0.dp))) {
                com.example.lmsnowplaying.composable.QueuePanel()
            }
        }

        // Info view (artist, album, lyrics) over the whole screen, below the toolbar; Back closes it
        if (NavState.showInfo) {
            BackHandler(enabled = true) { NavState.showInfo = false }
            Box(modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxSize()
                .padding(top = 64.dp)) {
                com.example.lmsnowplaying.composable.InfoOverview(artistName, albumName, songName, albumArtUrl, streamService, elapsedTime)
            }
        }

        // Drawn after the info view: a panel opened from the info screen (an album) shows above it
        // The browse panel itself, floating above its button
        if (NavState.showBrowse) {
            val browseScreenHeightDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
            // Typing: the panel sits at the top, above the on-screen keyboard
            val typing = NavState.typing
            Box(modifier = Modifier
                .align(if (typing) Alignment.TopStart else Alignment.BottomStart)
                // While the info screen of a row is open, nothing in the panel may take the focus
                .focusProperties { canFocus = NavState.browseInfo == null }
                .padding(
                    start = 80.dp,
                    top = if (typing) 64.dp else 0.dp,
                    bottom = if (typing) 0.dp else (browseScreenHeightDp - queueTopDp + 6.dp).coerceAtLeast(0.dp),
                )) {
                BrowseScreen()
            }
        }

        // Info screen of an artist or album row that was long pressed in Browse; Browse stays underneath, so Back returns to the same list
        LaunchedEffect(NavState.showBrowse) { if (!NavState.showBrowse) NavState.browseInfo = null }
        NavState.browseInfo?.let { t ->
            BackHandler(enabled = true) { NavState.browseInfo = null }
            Box(modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxSize()
                .padding(top = 64.dp)) {
                com.example.lmsnowplaying.composable.InfoOverview(t.artist, t.album, "", t.coverUrl, "", target = t, onClose = { NavState.browseInfo = null })
            }
        }

    }

}


// Whether the artist-photo backdrop lookup should be skipped for this
// track: either the user prefers the album cover, or the artist string
// has a "/" (a multi-artist credit like "Pete Namlook / Tetsu Inoue", and a
// "/" breaks the address). A "&" is looked up: it is also in band names
// such as "Mumford & Sons".
private fun skipArtistBackdrop(artistName: String): Boolean {
    val style = AppConfig.current.backgroundStyle
    if (style == SettingsRepository.BACKGROUND_STYLE_ALBUM ||
        style == SettingsRepository.BACKGROUND_STYLE_ALBUM_DRIFT ||
        style == SettingsRepository.BACKGROUND_STYLE_ALBUM_LAVA ||
        style == SettingsRepository.BACKGROUND_STYLE_STARFIELD) {
        return true
    }
    return artistName.contains("/")
}

fun formatDuration(seconds: Double): String {
    val totalSeconds = seconds.toInt().coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%d:%02d".format(minutes, secs)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun GetAlbumArt(url: String, onColor: ((Color) -> Unit)? = null){

    var _url by remember { mutableStateOf(url) }
    _url = url

    // No coverid to work with at all (e.g. a stale pre-rescan queue entry,
    // or a remote stream) - show a placeholder instead of an empty box so
    // it's clear nothing is broken, there's just no art for this track.
    if (_url.isBlank()) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.MusicNote,
                contentDescription = "Album Art",
                tint = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(64.dp)
            )
        }
        return
    }

    val imageLoaderLMS = ImageLoader.Builder(LocalContext.current)
        .okHttpClient {
            OkHttpClient.Builder()
                .addInterceptor(BasicAuthInterceptor(AppConfig.current.lmsUsername, AppConfig.current.lmsPassword))
                .build()
        }
        .logger(DebugLogger())
        .build()

    val imageRequestLMS = ImageRequest.Builder(LocalContext.current)
        .data(_url)
        .crossfade(500)
        .allowHardware(onColor == null)
        .build()

    AsyncImage(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(),
        contentScale = ContentScale.Crop,
        imageLoader = imageLoaderLMS,
        model = imageRequestLMS,
        contentDescription = "Album Art",
        onSuccess = { state ->
            if (onColor != null) {
                val bitmap = (state.result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    androidx.palette.graphics.Palette.from(bitmap).maximumColorCount(16).generate { p ->
                        val argb = p?.vibrantSwatch?.rgb
                            ?: p?.lightVibrantSwatch?.rgb
                            ?: p?.mutedSwatch?.rgb
                            ?: p?.lightMutedSwatch?.rgb
                            ?: p?.dominantSwatch?.rgb
                        if (argb != null) {
                            // Same cover-color algorithm as Random Flow/SugarCube's own
                            // Live page (tstIsGrey/tstRgb2Hsv/tstHsv2Rgb there, itself
                            // matching Material Skin's own numbers): a grey/colorless
                            // swatch falls back to Material's own default blue instead
                            // of an arbitrary tint, and otherwise only the swatch's hue
                            // survives - saturation is capped (never boosted) and value
                            // is pinned to a fixed number, so every cover reads as the
                            // same "family" of tone rather than whatever brightness the
                            // source swatch happened to have. HSV (not HSL) on purpose,
                            // to match those same two numbers (0.8 / 0.8235) exactly.
                            val r = android.graphics.Color.red(argb)
                            val g = android.graphics.Color.green(argb)
                            val b = android.graphics.Color.blue(argb)
                            val isGrey = Math.abs(r - g) < 8 && Math.abs(r - b) < 8 && Math.abs(g - b) < 8
                            val finalColor = if (isGrey) {
                                // Grey/black covers: a light neutral bar reads better
                                // on the blurred background than Material's blue.
                                android.graphics.Color.rgb(235, 235, 235)
                            } else {
                                val hsv = FloatArray(3)
                                android.graphics.Color.colorToHSV(argb, hsv)
                                hsv[1] = hsv[1].coerceAtMost(0.8f)
                                hsv[2] = 0.8235f
                                android.graphics.Color.HSVToColor(hsv)
                            }
                            onColor(Color(finalColor))
                        } else onColor(Color.White)
                    }
                }
            }
        },
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun GetArtistArt(
    jellyfinUrl: String,
    lmsUrl: String,
    defaultUrl: String,
    content: @Composable () -> Unit
) {

    var _jellyfinUrl by remember { mutableStateOf(jellyfinUrl) }
    var _lmsUrl by remember { mutableStateOf(lmsUrl) }
    var _defaultUrl by remember { mutableStateOf(defaultUrl) }
    var _pn by remember { mutableStateOf(LMS.playerName) }
    _pn = LMS.playerName
    _jellyfinUrl = jellyfinUrl
    _lmsUrl = lmsUrl
    _defaultUrl = defaultUrl

    // Decorative "screensaver" style backdrop, chosen instead of any real
    // artist/album artwork - skip all the image-loading logic below entirely.
    if (AppConfig.current.backgroundStyle == SettingsRepository.BACKGROUND_STYLE_STARFIELD) {
        Box(modifier = Modifier.fillMaxSize()) {
            Starfield(modifier = Modifier.fillMaxSize())
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayerSelector(_pn)
                Spacer(modifier = Modifier.fillMaxWidth().weight(1f))
                content()
            }
        }
        return
    }

    val contrast = 0.40f
    val brightness = -10f
    val grayscale = AppConfig.current.backgroundStyle == SettingsRepository.BACKGROUND_STYLE_ARTIST_GRAYSCALE
    val colorMatrix = if (grayscale) {
        // Luminance-weighted grayscale, with the same contrast/brightness
        // dimming folded in so it matches the colored version's look.
        val lr = 0.2126f * contrast
        val lg = 0.7152f * contrast
        val lb = 0.0722f * contrast
        floatArrayOf(
            lr, lg, lb, 0f, brightness,
            lr, lg, lb, 0f, brightness,
            lr, lg, lb, 0f, brightness,
            0f, 0f, 0f, 1f, 0f
        )
    } else floatArrayOf(
        contrast, 0f, 0f, 0f, brightness,
        0f, contrast, 0f, 0f, brightness,
        0f, 0f, contrast, 0f, brightness,
        0f, 0f, 0f, 1f, 0f
    )

    val imageLoaderLMS = ImageLoader.Builder(LocalContext.current)
        .okHttpClient {
            OkHttpClient.Builder()
                .addInterceptor(BasicAuthInterceptor(AppConfig.current.lmsUsername, AppConfig.current.lmsPassword))
                .build()
        }
        .logger(DebugLogger())
        .build()

    val imageLoaderJellyfin = ImageLoader.Builder(LocalContext.current)
        .okHttpClient {
            OkHttpClient.Builder()
                .addInterceptor{chain ->
                    val original = chain.request()
                    val requestBuilder = original.newBuilder()
                        .header("Authorization", "MediaBrowser Client=\"LMS Jellyfin\", Device=\"my-script\", DeviceId=\"0.0.0\", Version=\"0.0.0\", Token=\"${JellyfinApi.APITOKEN}\"")
                    val request = requestBuilder.build()
                    chain.proceed(request)
                }
                .build()
        }
        .logger(DebugLogger())
        .build()

    val hasJellyfinToken = !JellyfinApi.APITOKEN.isNullOrEmpty()

    // Three-tier fallback: try Jellyfin first (Lyrion's own portraitId isn't a
    // reliable "has a real photo" signal - it can point at Lyrion's own
    // generic/no-photo artwork), then Lyrion's portrait, then finally the
    // blurred album cover. Each tier is skipped automatically if its URL
    // isn't available, and advances on a real load failure (via listener).
    val jellyfinAttempt = _jellyfinUrl.takeIf { it.isNotEmpty() && hasJellyfinToken }
    val lmsAttempt = _lmsUrl.takeIf { it.isNotEmpty() }

    // Nothing at all to show for the backdrop (e.g. a stale pre-rescan
    // queue entry, or a remote stream with no art) - render a plain dark
    // background with a faint icon instead of trying to paint an empty URL.
    if (jellyfinAttempt == null && lmsAttempt == null && _defaultUrl.isBlank()) {
        Box(modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A))) {
            Icon(
                imageVector = Icons.Outlined.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(200.dp)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayerSelector(_pn)
                Spacer(modifier = Modifier.fillMaxWidth().weight(1f))
                content()
            }
        }
        return
    }

    var tier by remember { mutableStateOf(0) }
    LaunchedEffect(_jellyfinUrl, _lmsUrl) { tier = 0 }

    val effectiveTier = when {
        tier <= 0 && jellyfinAttempt != null -> 0
        tier <= 1 && lmsAttempt != null -> 1
        else -> 2
    }

    val effectiveUrl = when (effectiveTier) {
        0 -> jellyfinAttempt!!
        1 -> lmsAttempt!!
        else -> _defaultUrl
    }
    val effectiveLoader = if (effectiveTier == 0) imageLoaderJellyfin else imageLoaderLMS
    val useBlur = effectiveTier == 2

    val painter = rememberAsyncImagePainter(
        imageLoader = effectiveLoader,
        model = ImageRequest.Builder(LocalContext.current)
            .data(effectiveUrl)
            .crossfade(500)
            .apply {
                if (useBlur) {
                    transformations(BlurTransformation(LocalContext.current, 25f, 3f))
                }
            }
            .listener(onError = { _, _ ->
                if (effectiveTier < 2) tier = effectiveTier + 1
            })
            .build(),
        contentScale = ContentScale.FillBounds,
    )


    // Blurred album-cover background: zoom in extra so it looks like a soft color wash
    val backgroundScale = if (useBlur) {
        object : ContentScale {
            override fun computeScaleFactor(srcSize: androidx.compose.ui.geometry.Size, dstSize: androidx.compose.ui.geometry.Size): androidx.compose.ui.layout.ScaleFactor {
                val base = ContentScale.Crop.computeScaleFactor(srcSize, dstSize)
                return androidx.compose.ui.layout.ScaleFactor(base.scaleX * 1.6f, base.scaleY * 1.6f)
            }
        }
    } else ContentScale.Crop

    // Slow drift: the blurred cover zooms and pans a little in a loop. Only the drawing moves (the phase is
    // read while drawing), so the rest of the screen is not recomposed.
    val motion = AppConfig.current.backgroundMotion.coerceIn(0, 2)
    val lava = useBlur && AppConfig.current.backgroundStyle == SettingsRepository.BACKGROUND_STYLE_ALBUM_LAVA
    val drift = lava || (useBlur && AppConfig.current.backgroundStyle == SettingsRepository.BACKGROUND_STYLE_ALBUM_DRIFT)
    val driftPhase = if (drift) {
        rememberInfiniteTransition(label = "bgDrift").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(DRIFT_PERIOD_MS[motion], easing = LinearEasing)),
            label = "bgDriftPhase"
        )
    } else null
    val backdropFilter = ColorFilter.colorMatrix(ColorMatrix(colorMatrix))

    Column(modifier = Modifier
        .clipToBounds()
        .then(
            if (driftPhase != null) Modifier.drawBehind {
                drawDriftingCover(painter, backdropFilter, driftPhase.value, motion)
                // Lava lamp: a second, half transparent copy turned upside down drifts the opposite way.
                if (lava) rotate(180f) { drawDriftingCover(painter, backdropFilter, driftPhase.value, motion, -1f, 0.5f, 1.5f) }
            }
            else Modifier.paint(painter, contentScale = backgroundScale, colorFilter = backdropFilter)
        ),horizontalAlignment = Alignment.CenterHorizontally){

        PlayerSelector(_pn)

        Spacer(modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        )
        content()
    }

}

// Loop length, horizontal pan, vertical pan and zoom swing for the movement levels calm / normal / strong.
// The pan stays below the overhang the 1.6x zoom leaves around the cover, so no edges show.
private val DRIFT_PERIOD_MS = intArrayOf(90_000, 60_000, 45_000)
private val DRIFT_PAN_X = floatArrayOf(0.05f, 0.10f, 0.20f)
private val DRIFT_PAN_Y = floatArrayOf(0.04f, 0.08f, 0.16f)
private val DRIFT_ZOOM = floatArrayOf(0.06f, 0.08f, 0.10f)

// The blurred cover as the static blurred background draws it (cropped, 1.6x zoomed), but slowly zooming and
// panning. phase 0..1 is one full loop, so the end joins the start without a jump.
private fun DrawScope.drawDriftingCover(
    painter: Painter, colorFilter: ColorFilter, phase: Float, motion: Int,
    direction: Float = 1f, alpha: Float = 1f, offset: Float = 0f
) {
    val angle = direction * phase * 2f * Math.PI.toFloat() + offset
    val intrinsic = painter.intrinsicSize
    val src = if (intrinsic.isSpecified && intrinsic.width > 0f && intrinsic.height > 0f) intrinsic else size
    val base = ContentScale.Crop.computeScaleFactor(src, size)
    val zoom = 1.6f * (1.06f + DRIFT_ZOOM[motion] * kotlin.math.sin(angle))
    val w = src.width * base.scaleX * zoom
    val h = src.height * base.scaleY * zoom
    val left = (size.width - w) / 2f + kotlin.math.sin(angle) * DRIFT_PAN_X[motion] * size.width
    val top = (size.height - h) / 2f + kotlin.math.cos(angle) * DRIFT_PAN_Y[motion] * size.height
    translate(left, top) {
        with(painter) { draw(Size(w, h), alpha = alpha, colorFilter = colorFilter) }
    }
}

// The line of the timed lyrics that is sung, like a subtitle; gone while the volume slider is on screen
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun LyricsLine(text: String?, step: Int, accent: Boolean, light: Int) {
    Crossfade(targetState = if (NavState.volumeSliderVisible) null else text, label = "lyricsLine") { t ->
        if (!t.isNullOrBlank()) Text(
            text = t,
            color = if (accent) androidx.compose.ui.graphics.lerp(NavState.accentColor, Color.White, light * 0.15f) else Color.White.copy(alpha = 0.85f),
            fontSize = (16 + 3 * step).sp,
            lineHeight = (20 + 4 * step).sp,
            maxLines = 2,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().wrapContentHeight(unbounded = true).padding(horizontal = 80.dp),
        )
    }
}
