package com.example.lmsnowplaying

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.lmsnowplaying.network.logitechmediaserver.LMS
import com.example.lmsnowplaying.settings.AppConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Publishes the selected Lyrion player's state to Android launchers and media controls. */
class LmsMediaSessionService : Service() {

    private data class Snapshot(
        val playerMac: String,
        val title: String,
        val artist: String,
        val album: String,
        val artworkUrl: String,
        val durationMs: Long,
        val positionMs: Long,
        val playing: Boolean,
    )

    private sealed interface PollResult {
        data class Track(val snapshot: Snapshot) : PollResult
        data object Clear : PollResult
        data object Keep : PollResult
    }

    companion object {
        private const val CHANNEL_ID = "lms_now_playing_playback"
        private const val NOTIFICATION_ID = 1701
        private const val ACTION_UPDATE = "com.example.lmsnowplaying.action.UPDATE_MEDIA"
        private const val ACTION_PLAY = "com.example.lmsnowplaying.action.MEDIA_PLAY"
        private const val ACTION_PAUSE = "com.example.lmsnowplaying.action.MEDIA_PAUSE"
        private const val ACTION_TOGGLE = "com.example.lmsnowplaying.action.MEDIA_TOGGLE"
        private const val ACTION_PREVIOUS = "com.example.lmsnowplaying.action.MEDIA_PREVIOUS"
        private const val ACTION_NEXT = "com.example.lmsnowplaying.action.MEDIA_NEXT"
        private const val ACTION_SEEK = "com.example.lmsnowplaying.action.MEDIA_SEEK"
        private const val ACTION_CLEAR = "com.example.lmsnowplaying.action.CLEAR_MEDIA"

        private const val EXTRA_MAC = "player_mac"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_ARTIST = "artist"
        private const val EXTRA_ALBUM = "album"
        private const val EXTRA_ARTWORK_URL = "artwork_url"
        private const val EXTRA_DURATION = "duration_ms"
        private const val EXTRA_POSITION = "position_ms"
        private const val EXTRA_PLAYING = "playing"
        private const val EXTRA_SEEK_POSITION = "seek_position_ms"

        private const val NO_PLAYER = "00:00:00:00:00:00"
        private const val POLL_INTERVAL_MS = 2_000L
        private const val PLAYER_REFRESH_INTERVAL_MS = 10_000L

        @Volatile
        private var runningService: LmsMediaSessionService? = null

        @Volatile
        private var activeSession = false

        @Volatile
        private var activityVisible = false

        fun publish(
            context: Context,
            playerMac: String,
            title: String,
            artist: String,
            album: String,
            artworkUrl: String,
            durationSeconds: Double,
            positionSeconds: Double,
            playing: Boolean,
        ) {
            if (!AppConfig.current.showOnLauncher) {
                clear(context)
                return
            }
            if (playerMac.isBlank() || playerMac == NO_PLAYER || title.isBlank()) {
                clear(context)
                return
            }
            val intent = Intent(context, LmsMediaSessionService::class.java)
                .setAction(ACTION_UPDATE)
                .putExtra(EXTRA_MAC, playerMac)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_ARTIST, artist)
                .putExtra(EXTRA_ALBUM, album)
                .putExtra(EXTRA_ARTWORK_URL, artworkUrl)
                .putExtra(EXTRA_DURATION, (durationSeconds * 1_000).toLong().coerceAtLeast(0L))
                .putExtra(EXTRA_POSITION, (positionSeconds * 1_000).toLong().coerceAtLeast(0L))
                .putExtra(EXTRA_PLAYING, playing)

            val service = runningService
            if (service != null) {
                service.mainHandler.post { service.receiveSnapshot(intent) }
            } else {
                try {
                    ContextCompat.startForegroundService(context.applicationContext, intent)
                } catch (_: IllegalStateException) {
                    // Android may reject a foreground-service start from the background; a later update can retry.
                } catch (_: SecurityException) {
                    // Keep a platform restriction from crashing the playback UI.
                }
            }
        }

        fun clear(context: Context) {
            val service = runningService
            if (service != null) {
                service.mainHandler.post { service.clearSession(stopService = true) }
            } else {
                context.applicationContext.stopService(Intent(context, LmsMediaSessionService::class.java))
            }
        }

        fun setAppVisible(visible: Boolean) {
            activityVisible = visible
            runningService?.let { service ->
                service.mainHandler.post { service.appVisible = visible }
            }
        }

    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val pollMutex = Mutex()
    private lateinit var mediaSession: MediaSession
    private var pollJob: Job? = null
    private var imageLoader: ImageLoader? = null
    private var sessionSnapshot: Snapshot? = null
    private var artworkBitmap: Bitmap? = null
    private var loadedArtworkUrl = ""
    private var artworkRequestId = 0
    private var lastPlayerRefreshAt = 0L
    private var foregroundStarted = false
    @Volatile private var appVisible = activityVisible
    @Volatile private var lastUiUpdateAt = 0L

    override fun onCreate() {
        super.onCreate()
        runningService = this
        appVisible = activityVisible
        createNotificationChannel()
        mediaSession = MediaSession(this, "LMSNowPlaying").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = runPlayerCommand(ACTION_PLAY)
                override fun onPause() = runPlayerCommand(ACTION_PAUSE)
                override fun onSkipToPrevious() = runPlayerCommand(ACTION_PREVIOUS)
                override fun onSkipToNext() = runPlayerCommand(ACTION_NEXT)
                override fun onSeekTo(pos: Long) {
                    runPlayerCommand(ACTION_SEEK, pos)
                }
                override fun onStop() = runPlayerCommand(ACTION_PAUSE)
            }, mainHandler)
            setSessionActivity(createContentIntent())
            // Android routes media keys to its selected session; this callback only handles keys routed here.
            setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
        }
        pollJob = serviceScope.launch {
            while (isActive) {
                // The existing screen already polls LMS while its Compose
                // loop is alive. Take over only after those updates stop, so
                // the foreground service does not double the server traffic.
                if (!appVisible && foregroundStarted && System.currentTimeMillis() - lastUiUpdateAt > POLL_INTERVAL_MS * 2) {
                    pollPlayer()
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_UPDATE -> receiveSnapshot(intent)
            ACTION_CLEAR -> clearSession(stopService = true)
            ACTION_PLAY, ACTION_PAUSE, ACTION_TOGGLE, ACTION_PREVIOUS, ACTION_NEXT -> runPlayerCommand(intent.action!!)
            ACTION_SEEK -> runPlayerCommand(ACTION_SEEK, intent.getLongExtra(EXTRA_SEEK_POSITION, 0L))
            else -> {
                // A sticky-service restart has no original Intent. Keep the
                // foreground-service contract while restoring LMS state.
                appVisible = false
                startForeground(NOTIFICATION_ID, buildRestoringNotification())
                foregroundStarted = true
                serviceScope.launch { pollPlayer(forcePlayerRefresh = true) }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        activeSession = false
        if (runningService === this) runningService = null
        pollJob?.cancel()
        serviceScope.cancel()
        imageLoader?.shutdown()
        if (::mediaSession.isInitialized) {
            mediaSession.isActive = false
            mediaSession.release()
        }
        super.onDestroy()
    }

    private fun receiveSnapshot(intent: Intent) {
        val snapshot = Snapshot(
            playerMac = intent.getStringExtra(EXTRA_MAC).orEmpty(),
            title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
            artist = intent.getStringExtra(EXTRA_ARTIST).orEmpty(),
            album = intent.getStringExtra(EXTRA_ALBUM).orEmpty(),
            artworkUrl = intent.getStringExtra(EXTRA_ARTWORK_URL).orEmpty(),
            durationMs = intent.getLongExtra(EXTRA_DURATION, 0L).coerceAtLeast(0L),
            positionMs = intent.getLongExtra(EXTRA_POSITION, 0L).coerceAtLeast(0L),
            playing = intent.getBooleanExtra(EXTRA_PLAYING, false),
        )
        lastUiUpdateAt = System.currentTimeMillis()
        if (snapshot.playerMac == NO_PLAYER || snapshot.title.isBlank()) {
            clearSession(stopService = true)
            return
        }
        applySnapshot(snapshot)
    }

    private fun applySnapshot(snapshot: Snapshot) {
        if (!AppConfig.current.showOnLauncher) {
            clearSession(stopService = true)
            return
        }
        if (snapshot.playerMac != LMS.playerMac && LMS.playerMac != NO_PLAYER) return
        sessionSnapshot = snapshot
        activeSession = true
        mediaSession.isActive = true
        val artworkChanged = snapshot.artworkUrl != loadedArtworkUrl
        val requestId = if (artworkChanged) {
            loadedArtworkUrl = snapshot.artworkUrl
            artworkBitmap = null
            ++artworkRequestId
        } else artworkRequestId
        renderSession(snapshot)

        if (!artworkChanged) return
        if (snapshot.artworkUrl.isBlank()) return

        serviceScope.launch {
            val bitmap = withContext(Dispatchers.IO) { loadArtwork(snapshot.artworkUrl) }
            if (requestId == artworkRequestId && sessionSnapshot?.artworkUrl == snapshot.artworkUrl) {
                artworkBitmap = bitmap
                sessionSnapshot?.let(::renderSession)
            }
        }
    }

    private fun renderSession(snapshot: Snapshot) {
        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, snapshot.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, snapshot.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, snapshot.album)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, snapshot.durationMs)
        artworkBitmap?.let {
            metadata.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it)
            metadata.putBitmap(MediaMetadata.METADATA_KEY_ART, it)
        }
        mediaSession.setMetadata(metadata.build())

        val actions = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SEEK_TO
        val state = if (snapshot.playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        mediaSession.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(state, snapshot.positionMs, 1f, SystemClock.elapsedRealtime())
                .build()
        )

        val notification = buildMediaNotification(snapshot)
        if (!foregroundStarted) {
            startForeground(NOTIFICATION_ID, notification)
            foregroundStarted = true
        } else {
            notificationManager().notify(NOTIFICATION_ID, notification)
        }
    }

    private fun clearSession(stopService: Boolean) {
        sessionSnapshot = null
        artworkBitmap = null
        loadedArtworkUrl = ""
        artworkRequestId++
        activeSession = false
        if (::mediaSession.isInitialized) {
            mediaSession.setPlaybackState(
                PlaybackState.Builder().setState(PlaybackState.STATE_STOPPED, 0L, 0f).build()
            )
            mediaSession.setMetadata(null)
            mediaSession.isActive = false
        }
        if (foregroundStarted) {
            stopForeground(true)
            foregroundStarted = false
        }
        notificationManager().cancel(NOTIFICATION_ID)
        if (stopService) stopSelf()
    }

    private fun runPlayerCommand(action: String, seekPositionMs: Long = 0L) {
        serviceScope.launch {
            val expectedMac = sessionSnapshot?.playerMac ?: return@launch
            try {
                withContext(Dispatchers.IO) {
                    if (LMS.playerMac != expectedMac) return@withContext
                    when (action) {
                        ACTION_PLAY -> LMS.playPause(true)
                        ACTION_PAUSE, ACTION_TOGGLE -> LMS.playPause(false)
                        ACTION_PREVIOUS -> LMS.prev()
                        ACTION_NEXT -> LMS.next()
                        ACTION_SEEK -> LMS.seekTo((seekPositionMs / 1_000L).toInt())
                    }
                }
                if (activeSession && !appVisible) pollPlayer(forcePlayerRefresh = false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // A temporary LMS failure should not tear down the media session.
            }
        }
    }

    private suspend fun pollPlayer(forcePlayerRefresh: Boolean = false) {
        pollMutex.withLock {
            val result = withContext(Dispatchers.IO) {
                if (AppConfig.current.lmsUrl.isBlank()) AppConfig.load(applicationContext)
                if (!AppConfig.current.showOnLauncher) return@withContext PollResult.Clear
                val now = System.currentTimeMillis()
                if (forcePlayerRefresh || now - lastPlayerRefreshAt >= PLAYER_REFRESH_INTERVAL_MS) {
                    LMS.getPlayers()
                    lastPlayerRefreshAt = now
                }

                val mac = LMS.playerMac
                if (mac == NO_PLAYER) return@withContext PollResult.Clear
                LMS.status()
                if (mac != LMS.playerMac) return@withContext PollResult.Keep
                if (LMS.isStopped) return@withContext PollResult.Clear

                val details = LMS.update(mac)
                if (mac != LMS.playerMac) return@withContext PollResult.Keep
                if (LMS.queueEmpty) return@withContext PollResult.Clear
                val title = details.getOrElse(0) { "" }
                if (title.isBlank()) return@withContext PollResult.Keep

                val coverId = details.getOrElse(2) { "" }
                val artworkPath = details.getOrElse(6) { "" }
                val coverNumber = coverId.toLongOrNull()
                val hasCover = coverId.isNotBlank() && (coverNumber == null || coverNumber > 0)
                val artworkUrl = when {
                    hasCover -> "${AppConfig.current.lmsUrl}/music/$coverId/cover.jpg"
                    artworkPath.startsWith("http") -> artworkPath
                    artworkPath.isNotBlank() -> "${AppConfig.current.lmsUrl}$artworkPath"
                    else -> ""
                }

                PollResult.Track(
                    Snapshot(
                        playerMac = mac,
                        title = title,
                        artist = details.getOrElse(1) { "" },
                        album = details.getOrElse(4) { "" },
                        artworkUrl = artworkUrl,
                        durationMs = (LMS.trackDuration * 1_000).toLong().coerceAtLeast(0L),
                        positionMs = (LMS.elapsedTime * 1_000).toLong().coerceAtLeast(0L),
                        playing = LMS.isPlaying,
                    )
                )
            }

            when (result) {
                is PollResult.Track -> applySnapshot(result.snapshot)
                PollResult.Clear -> clearSession(stopService = true)
                PollResult.Keep -> Unit
            }
        }
    }

    private suspend fun loadArtwork(url: String): Bitmap? {
        return try {
            val loader = imageLoader ?: ImageLoader.Builder(applicationContext)
                .okHttpClient {
                    OkHttpClient.Builder()
                        .addInterceptor { chain ->
                            val request = chain.request()
                            val server = AppConfig.current.lmsUrl.toHttpUrlOrNull()
                            val sameLmsServer = server != null &&
                                request.url.scheme == server.scheme &&
                                request.url.host.equals(server.host, ignoreCase = true) &&
                                request.url.port == server.port
                            val authenticated = if (sameLmsServer) {
                                request.newBuilder()
                                    .header(
                                        "Authorization",
                                        Credentials.basic(AppConfig.current.lmsUsername, AppConfig.current.lmsPassword),
                                    )
                                    .build()
                            } else request
                            chain.proceed(authenticated)
                        }
                        .build()
                }
                .build()
                .also { imageLoader = it }
            val result = loader.execute(
                ImageRequest.Builder(applicationContext)
                    .data(url)
                    .size(512, 512)
                    .allowHardware(false)
                    .build()
            )
            if (result is SuccessResult) {
                (result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun runCommandIntent(action: String, seekPositionMs: Long = 0L): PendingIntent {
        val intent = Intent(this, LmsMediaSessionService::class.java).setAction(action)
        if (action == ACTION_SEEK) intent.putExtra(EXTRA_SEEK_POSITION, seekPositionMs)
        val requestCode = action.hashCode()
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createContentIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildMediaNotification(snapshot: Snapshot): Notification {
        val playPauseAction = if (snapshot.playing) ACTION_PAUSE else ACTION_PLAY
        val playPauseIcon = if (snapshot.playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseLabel = getString(if (snapshot.playing) R.string.notification_pause else R.string.notification_play)
        val builder = Notification.Builder(this)
            .setSmallIcon(R.drawable.ic_stat_music_note)
            .setContentTitle(snapshot.title)
            .setContentText(snapshot.artist.ifBlank { snapshot.album })
            .setLargeIcon(artworkBitmap)
            .setContentIntent(createContentIntent())
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_media_previous,
                getString(R.string.notification_previous),
                runCommandIntent(ACTION_PREVIOUS),
            )
            .addAction(playPauseIcon, playPauseLabel, runCommandIntent(playPauseAction))
            .addAction(
                android.R.drawable.ic_media_next,
                getString(R.string.notification_next),
                runCommandIntent(ACTION_NEXT),
            )
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            builder.setSubText(snapshot.album.takeIf { it.isNotBlank() && it != snapshot.artist })
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) builder.setChannelId(CHANNEL_ID)
        return builder.build()
    }

    private fun buildRestoringNotification(): Notification {
        val builder = Notification.Builder(this)
            .setSmallIcon(R.drawable.ic_stat_music_note)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_restoring_playback))
            .setContentIntent(createContentIntent())
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) builder.setChannelId(CHANNEL_ID)
        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_playback),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_playback_description)
            setSound(null, null)
            enableVibration(false)
        }
        notificationManager().createNotificationChannel(channel)
    }

    private fun notificationManager(): NotificationManager =
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
}
