package com.example.lmsnowplaying.composable

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lmsnowplaying.GetAlbumArt
import com.example.lmsnowplaying.R
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.lmsnowplaying.network.jellyfin.JellyfinApi
import com.example.lmsnowplaying.network.logitechmediaserver.BrowseItem
import com.example.lmsnowplaying.network.logitechmediaserver.LMS
import com.example.lmsnowplaying.settings.AppConfig
import com.example.lmsnowplaying.settings.InfoTarget
import com.example.lmsnowplaying.settings.NavState
import com.example.lmsnowplaying.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

// Info view like the Material skin's: artist, release and track of the playing track, one section at
// a time behind tabs. Left/Right pick a tab, Up/Down scroll the section; Back (handled by the caller)
// closes it. The texts come from the Music and Artist Information plugin on the server, and each
// section fills in as its answer arrives.
@OptIn(ExperimentalFoundationApi::class)
@Composable
// target: opened from a Browse row (artist tab and/or release tab of that artist or album); onClose closes it with Left
fun InfoOverview(artist: String, album: String, title: String, coverUrl: String, source: String, elapsed: Double = 0.0, target: InfoTarget? = null, onClose: () -> Unit = {}) {
    val trackId = if (target != null) "" else LMS.currentTrackId
    val hasArtist = artist.isNotBlank()

    var artistInfo by remember(artist) { mutableStateOf<LMS.ArtistInfo?>(null) }
    var review by remember(artist, album) { mutableStateOf<String?>(null) }
    var lyrics by remember(artist, title) { mutableStateOf<String?>(null) }
    // The same lyrics with a time per line, when the song has them
    var synced by remember(artist, title) { mutableStateOf<List<LMS.LyricLine>?>(null) }
    var tracks by remember(trackId) { mutableStateOf<List<LMS.AlbumTrack>?>(null) }

    // The album text and the track list are asked by album id when the track is a library track
    // (as Material does). null = not known yet, empty = no album (streams).
    var albumId by remember(trackId) { mutableStateOf<String?>(null) }
    LaunchedEffect(trackId) {
        albumId = if (target != null) target.albumId else if ((trackId.toIntOrNull() ?: -1) >= 0) withContext(Dispatchers.IO) { LMS.getAlbumIdOfTrack(trackId) } else ""
    }
    LaunchedEffect(artist) {
        artistInfo = if (hasArtist) withContext(Dispatchers.IO) { LMS.getArtistInfo(artist) } else LMS.ArtistInfo("", "")
    }
    var albums by remember(artist) { mutableStateOf<List<BrowseItem>?>(null) }
    LaunchedEffect(artist) {
        albums = if (hasArtist) withContext(Dispatchers.IO) { LMS.getArtistAlbums(artist) } else emptyList()
    }
    LaunchedEffect(artist, album, albumId) {
        val id = albumId ?: return@LaunchedEffect
        review = if ((hasArtist || id.isNotBlank()) && album.isNotBlank()) withContext(Dispatchers.IO) { LMS.getAlbumReview(artist, album, id) } else ""
    }
    LaunchedEffect(artist, title) {
        lyrics = if (hasArtist && title.isNotBlank()) withContext(Dispatchers.IO) { LMS.getLyrics(artist, title) } else ""
        synced = if (hasArtist && title.isNotBlank() && !lyrics.isNullOrBlank()) withContext(Dispatchers.IO) { LMS.getSyncedLyrics(artist, title) } else null
    }
    LaunchedEffect(albumId) {
        val id = albumId ?: return@LaunchedEffect
        // Streams have no library track to look an album up for
        tracks = if (id.isBlank()) emptyList() else withContext(Dispatchers.IO) { LMS.getAlbumTracks(id) }
    }

    // Details of the track (year, genre, replay gain) for library tracks
    val isLibrary = (trackId.toIntOrNull() ?: -1) >= 0
    var tech by remember(trackId) { mutableStateOf<Map<String, String>?>(null) }
    LaunchedEffect(trackId) {
        tech = if (isLibrary) withContext(Dispatchers.IO) { LMS.getTrackTech(trackId) } else emptyMap()
    }
    val techLine by LMS.techLineFlow.collectAsState()

    // Tabs: 0 artist, 1 release, 2 track (details), 3 lyrics. It opens on the track details.
    val minTab = if (target != null && target.artist.isBlank()) 1 else 0
    val maxTab = if (target == null) 3 else if (target.album.isBlank()) 0 else 1
    var active by remember { mutableStateOf(if (target == null) 2 else if (target.album.isNotBlank()) 1 else 0) }
    val scrolls = List(4) { rememberScrollState() }
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    // Album picked in the artist tab (-1 = none) and the action menu under it (-1 = closed, else 0..2)
    var albumSel by remember(artist) { mutableStateOf(-1) }
    var menuIdx by remember(artist) { mutableStateOf(-1) }
    BackHandler(enabled = menuIdx >= 0) { menuIdx = -1 }
    // Lyrics options menu (gear on the lyrics tab, OK opens it); the values live here so the lyrics follow at once
    var lyricsMenu by remember { mutableStateOf(false) }
    // Gear selected on the lyrics tab (Right or Up gets there, Left or Down leaves it)
    var gearSel by remember { mutableStateOf(false) }
    LaunchedEffect(active) { gearSel = false }
    // The gear lets go after the menu closes, or after 5 s of no key
    LaunchedEffect(lyricsMenu) { if (!lyricsMenu) gearSel = false }
    LaunchedEffect(gearSel, lyricsMenu) { if (gearSel && !lyricsMenu) { kotlinx.coroutines.delay(5000); gearSel = false } }
    var lyricsHighlight by remember { mutableStateOf(AppConfig.current.lyricsHighlight) }
    var lyricsFollow by remember { mutableStateOf(AppConfig.current.lyricsAutoScroll) }
    val keepOpen = active == 3 && synced != null && lyricsHighlight && lyricsFollow
    LaunchedEffect(keepOpen) { NavState.infoKeepOpen = keepOpen }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { NavState.infoKeepOpen = false } }
    BackHandler(enabled = lyricsMenu) { lyricsMenu = false }
    val toggleLyricsOption: (Int) -> Unit = { which ->
        if (which == 0) lyricsHighlight = !lyricsHighlight else lyricsFollow = !lyricsFollow
        val updated = AppConfig.current.copy(lyricsHighlight = lyricsHighlight, lyricsAutoScroll = lyricsFollow)
        AppConfig.update(updated)
        scope.launch(Dispatchers.IO) { SettingsRepository.save(appContext, updated) }
    }
    // OK on an album opens it in Browse on key up (key down would let the key up land on the first track there)
    val openOnUp = remember { BooleanArray(1) }
    val enterHeld = remember { BooleanArray(1) }
    // Back that closed the menu: its key up must not reach the activity (it would close the info view too)
    val backHeld = remember { BooleanArray(1) }
    // Where the album list (tab 0) and the track list (tab 1) start and end in their scrolled content:
    // [albums top, albums end, tracks top, tracks end]. Down picks an item as soon as the list is on screen.
    val anchors = remember { IntArray(4) }
    val stepPx = with(LocalDensity.current) { 90.dp.toPx() }
    // Also when the menu closes: its icons had the focus
    LaunchedEffect(menuIdx >= 0, lyricsMenu) { if (menuIdx < 0 && !lyricsMenu) try { focus.requestFocus() } catch (_: Exception) { } }
    // Opened from a Browse row: the panel below gave up its focus a moment ago, take it once more
    val hasFocusNow = remember { BooleanArray(1) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(target) {
        if (target != null) {
            var tries = 0
            while (tries++ < 20 && !hasFocusNow[0]) {
                kotlinx.coroutines.delay(100)
                // The row in the panel still holds the focus and does not give it up on a plain request
                try { focusManager.clearFocus(force = true) } catch (_: Exception) { }
                try { focus.requestFocus() } catch (_: Exception) { }
            }
        }
    }
    // Back from the Browse panel that an album opened: the focus returns here
    LaunchedEffect(NavState.showBrowse) { if (!NavState.showBrowse) try { focus.requestFocus() } catch (_: Exception) { } }

    val none = stringResource(R.string.info_overview_none)
    val loading = stringResource(R.string.common_loading)
    val tabLabels = listOf(
        stringResource(R.string.info_tab_artist),
        stringResource(R.string.info_tab_release),
        stringResource(R.string.info_tab_track),
        stringResource(R.string.info_tab_lyrics),
    )

    // The three buttons on the "tracks" line of the release: 0 play, 1 plays next, 2 add to the queue
    var headBtn by remember { mutableStateOf(0) }
    val runAlbum: (String, Int) -> Unit = { cmd, msg ->
        val id = albumId.orEmpty()
        scope.launch {
            val ok = withContext(Dispatchers.IO) { LMS.playlistControl(cmd, albumId = id) }
            Toast.makeText(appContext, appContext.getString(if (ok) msg else R.string.common_no_player), Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(menuBackground(Color(0xFF121212)))
            .focusRequester(focus)
            .onFocusChanged { hasFocusNow[0] = it.hasFocus }
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.key == Key.Back && backHeld[0]) {
                    if (e.type == KeyEventType.KeyUp) backHeld[0] = false
                    return@onPreviewKeyEvent true
                }
                // The OK press that opened the menu must not also press the first icon (repeat / key up)
                val isEnter = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                if (enterHeld[0] && isEnter) {
                    if (e.type == KeyEventType.KeyUp) enterHeld[0] = false
                    return@onPreviewKeyEvent true
                }
                // While the menu is open it handles the keys itself
                if (menuIdx >= 0 || lyricsMenu) return@onPreviewKeyEvent false
                if (active == 3 && synced != null) {
                    val ok = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                    if ((e.key == Key.DirectionRight || e.key == Key.DirectionUp) && !gearSel) {
                        if (e.type == KeyEventType.KeyDown) gearSel = true
                        return@onPreviewKeyEvent true
                    }
                    if (gearSel && (e.key == Key.DirectionDown || e.key == Key.DirectionLeft || ok)) {
                        if (e.type == KeyEventType.KeyDown) {
                            if (ok) { lyricsMenu = true; enterHeld[0] = true } else gearSel = false
                        }
                        return@onPreviewKeyEvent true
                    }
                }
                val albumItems = albums.orEmpty()
                val trackItems = tracks.orEmpty()
                val size = when (active) { 0 -> albumItems.size; 1 -> trackItems.size; else -> 0 }
                val onList = size > 0
                val enter = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                val dpad = e.key == Key.DirectionLeft || e.key == Key.DirectionRight ||
                    e.key == Key.DirectionUp || e.key == Key.DirectionDown
                if (!dpad && !(enter && onList && (albumSel >= 0 || (albumSel == -2 && active == 1)))) return@onPreviewKeyEvent false
                if (e.type == KeyEventType.KeyUp && enter && openOnUp[0]) {
                    openOnUp[0] = false
                    val picked = albumItems.getOrNull(albumSel)
                    if (picked != null) {
                        if (target != null) { NavState.browseOpenAlbum = picked; onClose() }
                        else {
                            NavState.openAlbum = picked
                            NavState.showQueue = false
                            NavState.showBrowse = true
                        }
                    }
                    return@onPreviewKeyEvent true
                }
                if (e.type == KeyEventType.KeyDown) {
                    fun listOnScreen(): Boolean {
                        val sc = scrolls[active]
                        val top = anchors[2 * active]
                        val viewport = anchors[2 * active + 1] - sc.maxValue
                        return top > 0 && (sc.value >= sc.maxValue || sc.value + viewport * 0.6f >= top)
                    }
                    when (e.key) {
                        Key.DirectionLeft ->
                            if (albumSel == -2 && headBtn > 0) headBtn--
                            else { if (target != null && active <= minTab) onClose() else active = (active - 1).coerceAtLeast(minTab); albumSel = -1 }
                        Key.DirectionRight ->
                            if (albumSel == -2 && headBtn < 2) headBtn++
                            else if (albumSel == -2) { }
                            else { active = (active + 1).coerceAtMost(maxTab); albumSel = -1 }
                        Key.DirectionUp ->
                            // -2 = the "tracks" line of the release, which opens the menu of the whole album
                            if (albumSel == -2) albumSel = -1
                            else if (onList && albumSel >= 0) {
                                albumSel = if (active == 1 && albumSel == 0 && albumId.orEmpty().isNotBlank()) { headBtn = 0; -2 } else albumSel - 1
                            } else scope.launch { scrolls[active].animateScrollBy(-stepPx) }
                        Key.DirectionDown ->
                            if (albumSel == -2) albumSel = 0
                            else if (onList && albumSel >= 0) albumSel = (albumSel + 1).coerceAtMost(size - 1)
                            else if (onList && listOnScreen()) {
                                // Start on the album / track that is playing
                                albumSel = if (active == 0) albumItems.indexOfFirst { it.name == album }.coerceAtLeast(0)
                                    else trackItems.indexOfFirst { it.id == trackId }.coerceAtLeast(0)
                            }
                            else scope.launch { scrolls[active].animateScrollBy(stepPx) }
                        else -> if (enter) {
                            // An album opens in Browse (tracks, play, next, add); a track gets its menu here
                            if (albumSel == -2) {
                                if (e.nativeKeyEvent.repeatCount == 0) when (headBtn) {
                                    0 -> runAlbum("load", R.string.folder_album_playing)
                                    1 -> runAlbum("insert", R.string.folder_album_next)
                                    else -> runAlbum("add", R.string.folder_album_added)
                                }
                            } else if (active == 0) openOnUp[0] = true else { menuIdx = 0; enterHeld[0] = true }
                        }
                    }
                }
                true
            }
    ) {
        Column(Modifier.fillMaxSize()) {
        InfoTabs(tabLabels.subList(minTab, maxTab + 1), active - minTab)
        when (active) {
            0 -> InfoSection(artist, scrolls[0]) {
                val info = artistInfo
                if (info != null && info.portraitId.isNotBlank()) {
                    Box(Modifier.size(220.dp).clip(RoundedCornerShape(8.dp)).align(Alignment.CenterHorizontally)) {
                        GetAlbumArt("${AppConfig.current.lmsUrl}/contributor/${info.portraitId}/image")
                    }
                    Spacer(Modifier.height(12.dp))
                } else if (info != null && hasArtist) {
                    // Lyrion has no photo for this artist: use Jellyfin's, when it has one.
                    JellyfinArtistPhoto(artist)
                }
                InfoText(info?.bio, loading, none, centered = true)
                val albumList = albums
                if (!albumList.isNullOrEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = stringResource(if (albumList.size == 1) R.string.info_albums_one else R.string.info_albums_many, albumList.size),
                        color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.onGloballyPositioned { anchors[0] = it.positionInParent().y.toInt() },
                    )
                    Spacer(Modifier.height(8.dp))
                    albumList.forEachIndexed { i, a ->
                        InfoAlbumRow(a, i == albumSel, -1)
                    }
                    Spacer(Modifier.height(1.dp).onGloballyPositioned { anchors[1] = it.positionInParent().y.toInt() })
                }
            }
            1 -> InfoSection(album, scrolls[1]) {
                if (coverUrl.isNotBlank()) {
                    Box(Modifier.size(220.dp).clip(RoundedCornerShape(8.dp)).align(Alignment.CenterHorizontally)) { GetAlbumArt(coverUrl) }
                    Spacer(Modifier.height(12.dp))
                }
                InfoText(review, loading, none, centered = true)
                val list = tracks
                if (!list.isNullOrEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    val total = list.sumOf { it.seconds }
                    // The line above the tracks is selectable (Up from the first track): the menu of the whole album
                    val headSel = albumSel == -2 && menuIdx < 0
                    val headBring = remember { BringIntoViewRequester() }
                    LaunchedEffect(albumSel) { if (albumSel == -2) headBring.bringIntoView() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                            .onGloballyPositioned { anchors[2] = it.positionInParent().y.toInt() }
                            .bringIntoViewRequester(headBring)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (headSel) Color.White.copy(alpha = 0.25f) else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(if (list.size == 1) R.string.info_tracks_one else R.string.info_tracks_many, list.size, infoTime(total)),
                            color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        if (albumId.orEmpty().isNotBlank()) listOf(ActionPlayIcon, ActionNextIcon, ActionAddIcon).forEachIndexed { i, icon ->
                            Icon(
                                icon, contentDescription = null, tint = Color.White.copy(alpha = if (headSel && headBtn == i) 1f else 0.7f),
                                modifier = Modifier.padding(start = 6.dp).clip(CircleShape)
                                    .background(if (headSel && headBtn == i) Color.White.copy(alpha = 0.3f) else Color.Transparent)
                                    .padding(6.dp).size(20.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    list.forEachIndexed { i, t ->
                        InfoTrackRow(t, t.id == trackId, i == albumSel, -1)
                    }
                    Spacer(Modifier.height(1.dp).onGloballyPositioned { anchors[3] = it.positionInParent().y.toInt() })
                }
            }
            2 -> InfoSection(title, scrolls[2]) {
                TrackDetails(artist, album, source, isLibrary, tech, techLine)
            }
            else -> InfoSection(title, scrolls[3]) {
                val timed = synced
                if (timed != null) SyncedLyrics(timed, (elapsed * 1000).toLong(), scrolls[3], lyricsHighlight, lyricsFollow)
                else InfoText(lyrics, loading, stringResource(R.string.info_lyrics_none), centered = true)
            }
        }
        }
        if (active == 3 && synced != null) {
            Icon(
                SettingsMenuIcon, contentDescription = null, tint = Color.White.copy(alpha = if (gearSel) 1f else 0.7f),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 22.dp)
                    .clip(CircleShape).background(if (gearSel) focusFill(0.35f) else Color.Transparent)
                    .padding(6.dp).size(18.dp),
            )
        }
        if (lyricsMenu) {
            LyricsOptions(
                highlight = lyricsHighlight,
                follow = lyricsFollow,
                onToggle = toggleLyricsOption,
                onClose = { lyricsMenu = false },
                onBack = { backHeld[0] = true; lyricsMenu = false },
            )
        }
        // Menu of the picked album or track, like the track menu in Browse
        if (menuIdx >= 0) {
            val pickedTrack = if (active != 0) tracks.orEmpty().getOrNull(albumSel) else null
            val run: (String, String?, String?, Int) -> Unit = { cmd, albumTarget, trackTarget, msg ->
                menuIdx = -1
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        if (albumTarget != null) LMS.playlistControl(cmd, albumId = albumTarget)
                        else LMS.playlistControl(cmd, trackId = trackTarget.orEmpty())
                    }
                    Toast.makeText(appContext, appContext.getString(if (ok) msg else R.string.common_no_player), Toast.LENGTH_SHORT).show()
                }
            }
            val playNow = stringResource(R.string.action_play_now)
            val playNext = stringResource(R.string.action_play_next)
            val addEnd = stringResource(R.string.action_add_end)
            if (pickedTrack != null) {
                val wholeAlbum = albumId.orEmpty()
                InfoItemMenu(
                    coverId = pickedTrack.id,
                    title = pickedTrack.title,
                    subtitle = pickedTrack.artist,
                    actions = buildList<Triple<ImageVector, String, () -> Unit>> {
                        add(Triple(ActionPlayIcon, playNow, { run("load", null, pickedTrack.id, R.string.track_playing) }))
                        add(Triple(ActionNextIcon, playNext, { run("insert", null, pickedTrack.id, R.string.track_next) }))
                        add(Triple(ActionAddIcon, addEnd, { run("add", null, pickedTrack.id, R.string.track_added) }))
                        if (wholeAlbum.isNotBlank()) add(Triple(ActionPlayAlbumIcon, stringResource(R.string.info_play_album), { run("load", wholeAlbum, null, R.string.folder_album_playing) }))
                    },
                    onClose = { menuIdx = -1 },
                    onBack = { backHeld[0] = true; menuIdx = -1 },
                )
            }
        }
    }
}

@Composable
private fun LyricsOptions(highlight: Boolean, follow: Boolean, onToggle: (Int) -> Unit, onClose: () -> Unit, onBack: () -> Unit) {
    val focus = remember { FocusRequester() }
    var sel by remember { mutableStateOf(0) }
    var presses by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { try { focus.requestFocus() } catch (_: Exception) { } }
    // The menu closes by itself after 8 s without a key
    LaunchedEffect(presses) { kotlinx.coroutines.delay(8000); onClose() }
    val rows = listOf(
        stringResource(R.string.settings_lyrics_highlight) to highlight,
        stringResource(R.string.settings_lyrics_scroll) to follow,
    )
    Box(
        contentAlignment = Alignment.TopEnd,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                presses++
                when (e.key) {
                    Key.Back -> { onBack(); true }
                    Key.DirectionLeft -> { onClose(); true }
                    Key.DirectionUp -> { sel = (sel - 1).coerceAtLeast(0); true }
                    Key.DirectionDown -> { sel = (sel + 1).coerceAtMost(rows.size - 1); true }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { onToggle(sel); true }
                    else -> false
                }
            }
    ) {
        Column(
            modifier = Modifier
                .padding(top = 40.dp, end = 24.dp)
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(menuBackground(Color(0xF2181818)))
                .padding(8.dp)
        ) {
            rows.forEachIndexed { i, (label, on) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (i == sel) focusFill(0.25f) else Color.Transparent)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(if (on) "\u2611" else "\u2610", color = Color.White, fontSize = 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(label, color = Color.White, fontSize = 16.sp)
                }
            }
        }
    }
}

// Menu for one picked track: cover, name and the play actions as icons (Left on the first icon closes it).
@Composable
private fun InfoItemMenu(
    coverId: String,
    title: String,
    subtitle: String,
    actions: List<Triple<ImageVector, String, () -> Unit>>,
    onClose: () -> Unit,
    onBack: () -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { try { firstFocus.requestFocus() } catch (_: Exception) { } }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) false
                else when (e.key) {
                    Key.Back -> { onBack(); true }
                    else -> false
                }
            }
            .onKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionLeft) { onClose(); true } else false
            }
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(menuBackground(Color(0xF2181818)))
                .padding(16.dp)
        ) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.1f))) {
                coverUrl(coverId)?.let { GetAlbumArt(it) }
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconActionRow(actions, firstFocus, modifier = Modifier.padding(top = 4.dp), wrapLeft = false)
            }
        }
    }
}

// Tab bar: the active tab is underlined in the accent colour
@Composable
private fun InfoTabs(labels: List<String>, active: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.2f)),
        horizontalArrangement = Arrangement.Center
    ) {
        labels.forEachIndexed { i, label ->
            // Intrinsic width: the underline is as wide as the label and does not take over the row
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(IntrinsicSize.Max).padding(horizontal = 20.dp)
            ) {
                Text(
                    text = label,
                    color = if (i == active) NavState.accentColor else Color.White.copy(alpha = 0.75f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
                )
                Box(Modifier.height(3.dp).fillMaxWidth().background(if (i == active) NavState.accentColor else Color.Transparent))
            }
        }
    }
}

// One section: a heading band, then the scrollable content in a column that is not wider than
// comfortable to read.
@Composable
private fun ColumnScope.JellyfinArtistPhoto(artist: String) {
    if (AppConfig.current.jellyfinUrl.isBlank() || JellyfinApi.APITOKEN.isNullOrEmpty()) return
    var urls by remember(artist) { mutableStateOf<List<String>?>(null) }
    var idx by remember(artist) { mutableStateOf(0) }
    LaunchedEffect(artist) { urls = withContext(Dispatchers.IO) { JellyfinApi.GetArtistImageUrls(artist) } }
    val list = urls ?: return
    if (idx >= list.size) return
    val context = LocalContext.current
    val loader = remember {
        ImageLoader.Builder(context)
            .okHttpClient {
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        chain.proceed(chain.request().newBuilder()
                            .header("Authorization", "MediaBrowser Client=\"LMS Jellyfin\", Device=\"my-script\", DeviceId=\"0.0.0\", Version=\"0.0.0\", Token=\"${JellyfinApi.APITOKEN}\"")
                            .build())
                    }
                    .build()
            }
            .build()
    }
    Box(Modifier.size(220.dp).clip(RoundedCornerShape(8.dp)).align(Alignment.CenterHorizontally)) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(list[idx]).crossfade(500).build(),
            imageLoader = loader,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            onError = { idx++ },
        )
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun InfoSection(
    heading: String,
    scroll: ScrollState,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = heading,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.25f))
                .padding(horizontal = 8.dp, vertical = 10.dp)
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
                content = content
            )
        }
    }
}

// The details block of the track tab: artist, album, year, genre, source, the technical line
// (source, and below it the transcoded stream) and the track and album replay gain.
@Composable
private fun TrackDetails(
    artist: String,
    album: String,
    source: String,
    isLibrary: Boolean,
    tech: Map<String, String>?,
    techLine: String,
) {
    val lArtist = stringResource(R.string.info_row_artist)
    val lAlbum = stringResource(R.string.info_row_album)
    val lYear = stringResource(R.string.info_row_year)
    val lGenre = stringResource(R.string.info_row_genre)
    val lSource = stringResource(R.string.info_row_source)
    val lTech = stringResource(R.string.info_row_tech)
    val lTrackGain = stringResource(R.string.info_gain_track)
    val lAlbumGain = stringResource(R.string.info_gain_album)
    val local = stringResource(R.string.info_source_local)

    fun v(key: String) = tech?.get(key)?.trim().orEmpty()
    fun db(s: String) = if (s.contains("dB", ignoreCase = true)) s else "$s dB"
    val rows = mutableListOf<Pair<String, String>>()
    if (artist.isNotBlank()) rows.add(lArtist to artist)
    if (album.isNotBlank()) rows.add(lAlbum to album)
    v("year").takeIf { it.isNotEmpty() && it != "0" }?.let { rows.add(lYear to it) }
    v("genre").takeIf { it.isNotEmpty() }?.let { rows.add(lGenre to it) }
    (if (source.isNotBlank()) source else if (isLibrary) local else "").takeIf { it.isNotEmpty() }?.let { rows.add(lSource to it) }
    techLine.takeIf { it.isNotBlank() }?.let {
        val arrow = it.indexOf('\u2192')
        rows.add(lTech to if (arrow < 0) it else it.substring(0, arrow).trim() + "\n\u21B3 " + it.substring(arrow + 1).trim())
    }
    v("replay_gain").takeIf { it.isNotEmpty() }?.let { rows.add(lTrackGain to db(it)) }
    v("album_replay_gain").takeIf { it.isNotEmpty() }?.let { rows.add(lAlbumGain to db(it)) }

    // The block (heading, labels and values) as one unit in the middle of the page
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.width(IntrinsicSize.Max)) {
            Text(
                text = stringResource(R.string.info_details),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            rows.forEach { (label, value) ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(label, color = Color.White.copy(alpha = 0.65f), fontSize = 14.sp, modifier = Modifier.width(140.dp))
                    Text(value, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// null = still loading, empty = the plugin has nothing
@Composable
private fun InfoText(text: String?, loading: String, none: String, centered: Boolean = false) {
    Text(
        text = when {
            text == null -> loading
            text.isBlank() -> none
            else -> text
        },
        color = Color.White.copy(alpha = if (text.isNullOrBlank()) 0.55f else 0.9f),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = Modifier.fillMaxWidth()
    )
}

// Lyrics with a time per line: the line that is sung is marked and the list follows it, like Material.
// A line without text is a pause: the mark stays on the line that was sung last.
@Composable
private fun ColumnScope.SyncedLyrics(lines: List<LMS.LyricLine>, elapsedMs: Long, scroll: ScrollState, highlight: Boolean, follow: Boolean) {
    val cur = lyricLineIndex(lines, elapsedMs)
    val tops = remember(lines) { IntArray(lines.size) }
    val lead = with(LocalDensity.current) { 140.dp.toPx() }.toInt()
    LaunchedEffect(cur, follow) {
        if (follow && cur >= 0) scroll.animateScrollTo((tops[cur] - lead).coerceAtLeast(0))
    }
    lines.forEachIndexed { i, l ->
        if (l.text.isBlank()) {
            Spacer(Modifier.height(18.dp).onGloballyPositioned { tops[i] = it.positionInParent().y.toInt() })
        } else {
            val on = highlight && i == cur
            Text(
                text = l.text,
                color = Color.White.copy(alpha = if (!highlight || on) 0.95f else 0.7f),
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { tops[i] = it.positionInParent().y.toInt() }
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (on) focusFill(0.25f) else Color.Transparent)
                    .padding(vertical = 3.dp)
            )
        }
    }
}

// The line of timed lyrics that is sung at this time (-1 = none). A line without text is a pause:
// the mark stays on the line that was sung last, and goes at the end of the song.
internal fun lyricLineIndex(lines: List<LMS.LyricLine>, elapsedMs: Long): Int {
    var cur = -1
    for (i in lines.indices) {
        if (lines[i].timeMs > elapsedMs) break
        if (lines[i].text.isNotBlank()) cur = i
    }
    // After the last sung line the mark moves on (the song's closing timestamp), as in Material
    var passed = -1
    for (i in lines.indices) if (lines[i].timeMs <= elapsedMs) passed = i
    if (cur >= 0 && passed > cur && lines.drop(cur + 1).none { it.text.isNotBlank() }) cur = -1
    // Without a closing timestamp the mark leaves the last line 10 seconds after it started
    if (cur >= 0 && elapsedMs - lines[cur].timeMs > 10_000 && lines.drop(cur + 1).none { it.text.isNotBlank() }) cur = -1
    return cur
}

// For the subtitle on Now playing: also gone once the sung line is over and a pause (empty line) has started
internal fun lyricSubtitleIndex(lines: List<LMS.LyricLine>, elapsedMs: Long): Int {
    val cur = lyricLineIndex(lines, elapsedMs)
    if (cur < 0) return -1
    val paused = (cur + 1 until lines.size).any { lines[it].timeMs <= elapsedMs && lines[it].text.isBlank() }
    return if (paused) -1 else cur
}

// One album of the artist; when picked, the actions to play it show right under it.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InfoAlbumRow(album: BrowseItem, selected: Boolean, menuIdx: Int) {
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(selected, menuIdx) { if (selected) bring.bringIntoView() }
    val year = album.year.takeIf { it.isNotBlank() && it != "0" }
    Column(Modifier.fillMaxWidth().bringIntoViewRequester(bring)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(if (selected && menuIdx < 0) focusFill(0.25f) else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.1f))) {
                coverUrl(album.artworkId)?.let { GetAlbumArt(it) }
                // Streaming service logo in the corner of the cover
                if (album.service.isNotEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) { ServiceBadge(album.service, rememberLmsImageLoader(), size = 11.dp) }
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (year != null) "${album.name} ($year)" else album.name,
                color = Color.White, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

// One track of the release: title, artist and technical line, length; the play actions show under it when picked.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InfoTrackRow(t: LMS.AlbumTrack, current: Boolean, selected: Boolean, menuIdx: Int, autoScroll: Boolean = true) {
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(selected, menuIdx) { if (selected && autoScroll) bring.bringIntoView() }
    val bg = when {
        selected && menuIdx < 0 -> Color.White.copy(alpha = 0.25f)
        current -> Color.White.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    Column(Modifier.fillMaxWidth().bringIntoViewRequester(bring)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(bg)
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = t.title,
                    color = if (current) NavState.accentColor else Color.White,
                    fontWeight = if (current || selected) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val sub = listOf(t.artist, t.tech).filter { it.isNotBlank() }.joinToString(" \u2022 ")
                if (sub.isNotEmpty()) {
                    Text(sub, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(infoTime(t.seconds), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
        }
    }
}

// 4:40 or 1:16:55
private fun infoTime(seconds: Double): String {
    val s = Math.round(seconds).toInt()
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}
