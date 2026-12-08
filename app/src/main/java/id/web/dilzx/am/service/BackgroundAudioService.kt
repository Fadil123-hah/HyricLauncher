package id.web.dilzx.am.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import id.web.dilzx.am.MainActivity
import id.web.dilzx.am.R

/**
 * Foreground MediaPlayback service with full MediaSessionCompat metadata &
 * transport controls so Android 11–15 renders the native Media Control Panel
 * in Quick Settings, notification shade, and lock screen.
 */
class BackgroundAudioService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaSession: MediaSessionCompat? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var albumArtBitmap: Bitmap? = null

    private var currentTitle: String = ""
    private var currentArtist: String = ""
    private var isPlaying: Boolean = true
    private var isForegroundStarted: Boolean = false

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                isPlaying = false
                MediaControlBus.dispatch(MediaControlBus.Command.PAUSE)
                updateSessionAndNotification()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                // Keep service alive; user or WebView controls resume
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        currentTitle = getString(R.string.notif_title)
        currentArtist = getString(R.string.notif_subtitle)
        albumArtBitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_launcher_foreground)

        createNotificationChannel()
        initMediaSession()
        requestAudioFocus()
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                isPlaying = true
                MediaControlBus.dispatch(MediaControlBus.Command.PLAY)
            }
            ACTION_PAUSE -> {
                isPlaying = false
                MediaControlBus.dispatch(MediaControlBus.Command.PAUSE)
            }
            ACTION_TOGGLE -> {
                isPlaying = !isPlaying
                MediaControlBus.dispatch(
                    if (isPlaying) MediaControlBus.Command.PLAY else MediaControlBus.Command.PAUSE
                )
            }
            ACTION_NEXT -> {
                MediaControlBus.dispatch(MediaControlBus.Command.NEXT)
            }
            ACTION_PREV -> {
                MediaControlBus.dispatch(MediaControlBus.Command.PREVIOUS)
            }
            ACTION_UPDATE_STATE -> {
                intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() }?.let {
                    currentTitle = it
                }
                intent.getStringExtra(EXTRA_ARTIST)?.takeIf { it.isNotBlank() }?.let {
                    currentArtist = it
                }
                if (intent.hasExtra(EXTRA_IS_PLAYING)) {
                    isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, isPlaying)
                }
            }
            ACTION_STOP -> {
                MediaControlBus.dispatch(MediaControlBus.Command.STOP)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        updateSessionAndNotification()
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun initMediaSession() {
        mediaSession = MediaSessionCompat(this, "DilzxAMAudioSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    isPlaying = true
                    MediaControlBus.dispatch(MediaControlBus.Command.PLAY)
                    updateSessionAndNotification()
                }

                override fun onPause() {
                    isPlaying = false
                    MediaControlBus.dispatch(MediaControlBus.Command.PAUSE)
                    updateSessionAndNotification()
                }

                override fun onSkipToNext() {
                    MediaControlBus.dispatch(MediaControlBus.Command.NEXT)
                }

                override fun onSkipToPrevious() {
                    MediaControlBus.dispatch(MediaControlBus.Command.PREVIOUS)
                }

                override fun onStop() {
                    MediaControlBus.dispatch(MediaControlBus.Command.STOP)
                    stopSelf()
                }
            })
            isActive = true
        }
        updateMediaMetadata()
        updatePlaybackState()
    }

    private fun updateMediaMetadata() {
        val builder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, currentTitle)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, currentArtist)
            .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, currentTitle)
            .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, currentArtist)

        albumArtBitmap?.let {
            builder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, it)
            builder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, it)
        }

        mediaSession?.setMetadata(builder.build())
    }

    private fun updatePlaybackState() {
        val state = if (isPlaying) {
            PlaybackStateCompat.STATE_PLAYING
        } else {
            PlaybackStateCompat.STATE_PAUSED
        }

        val actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
            PlaybackStateCompat.ACTION_STOP

        mediaSession?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setState(state, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, if (isPlaying) 1.0f else 0f)
                .setActions(actions)
                .build()
        )
    }

    private fun updateSessionAndNotification() {
        updateMediaMetadata()
        updatePlaybackState()

        val notification = buildNotification()
        if (!isForegroundStarted) {
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
            isForegroundStarted = true
        } else {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun requestAudioFocus() {
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val am = audioManager ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
            focusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DilzxAM::AudioWakeLock").apply {
            setReferenceCounted(false)
            acquire(6 * 60 * 60 * 1000L)
        }
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, BackgroundAudioService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseIcon = if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
        val playPauseTitle = getString(if (isPlaying) R.string.notif_pause else R.string.notif_play)
        val playPauseAction = if (isPlaying) ACTION_PAUSE else ACTION_PLAY

        val mediaStyle = MediaStyle()
            .setMediaSession(mediaSession?.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_music_note)
            .setLargeIcon(albumArtBitmap)
            .setContentTitle(currentTitle)
            .setContentText(currentArtist)
            .setContentIntent(openPending)
            .setOngoing(isPlaying)
            .setSilent(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(
                R.drawable.ic_media_prev,
                getString(R.string.notif_prev),
                servicePendingIntent(ACTION_PREV, 10)
            )
            .addAction(
                playPauseIcon,
                playPauseTitle,
                servicePendingIntent(playPauseAction, 11)
            )
            .addAction(
                R.drawable.ic_media_next,
                getString(R.string.notif_next),
                servicePendingIntent(ACTION_NEXT, 12)
            )
            .addAction(
                R.drawable.ic_media_close,
                getString(R.string.notif_stop),
                servicePendingIntent(ACTION_STOP, 13)
            )
            .setStyle(mediaStyle)
            .build()
    }

    override fun onDestroy() {
        isRunning = false
        isForegroundStarted = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager?.abandonAudioFocus(audioFocusListener)
        }
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        albumArtBitmap?.recycle()
        albumArtBitmap = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "dilzx_am_audio_channel"
        private const val NOTIFICATION_ID = 4102

        const val ACTION_PLAY = "id.web.dilzx.am.ACTION_PLAY"
        const val ACTION_PAUSE = "id.web.dilzx.am.ACTION_PAUSE"
        const val ACTION_TOGGLE = "id.web.dilzx.am.ACTION_TOGGLE"
        const val ACTION_NEXT = "id.web.dilzx.am.ACTION_NEXT"
        const val ACTION_PREV = "id.web.dilzx.am.ACTION_PREV"
        const val ACTION_STOP = "id.web.dilzx.am.ACTION_STOP_AUDIO_SERVICE"
        const val ACTION_UPDATE_STATE = "id.web.dilzx.am.ACTION_UPDATE_STATE"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_ARTIST = "extra_artist"
        const val EXTRA_IS_PLAYING = "extra_is_playing"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, BackgroundAudioService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun updateState(context: Context, title: String?, artist: String?, isPlaying: Boolean) {
            val intent = Intent(context, BackgroundAudioService::class.java).apply {
                action = ACTION_UPDATE_STATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_ARTIST, artist)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, BackgroundAudioService::class.java))
        }
    }
}
