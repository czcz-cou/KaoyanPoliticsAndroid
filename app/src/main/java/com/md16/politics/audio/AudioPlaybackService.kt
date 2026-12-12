package com.md16.politics.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.md16.politics.MainActivity
import com.md16.politics.PoliticsApplication
import com.md16.politics.R

class AudioPlaybackService : Service() {

    private var mediaSession: MediaSessionCompat? = null
    private var appArtwork: Bitmap? = null
    private var isForegroundStarted = false

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createChannel()

        appArtwork = runCatching {
            val drawable = ContextCompat.getDrawable(this, R.mipmap.ic_launcher) ?: return@runCatching null
            val sizePx = 192
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            bmp
        }.getOrNull()

        val manager = (application as PoliticsApplication).audioManager
        mediaSession = MediaSessionCompat(this, "KaoyanPoliticsAudio").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    manager.resume()
                }
                override fun onPause() {
                    manager.pause()
                }
                override fun onSkipToNext() {
                    manager.playNextTrack()
                }
                override fun onSkipToPrevious() {
                    manager.playPreviousTrack()
                }
                override fun onSeekTo(pos: Long) {
                    manager.seekToMs(pos)
                }
                override fun onStop() {
                    manager.stop()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = (application as PoliticsApplication).audioManager
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> manager.togglePlayPause()
            ACTION_NEXT -> manager.playNextTrack()
            ACTION_PREV -> manager.playPreviousTrack()
            ACTION_STOP -> {
                manager.stop()
                shutdownService()
                return START_NOT_STICKY
            }
        }

        val state = manager.uiState.value
        if (!state.hasActiveSession) {
            shutdownService()
            return START_NOT_STICKY
        }

        updateSessionMetadata(manager, state)
        val notification = buildNotification(state)

        // Android 12+ safety: only promote to foreground when actively playing/synthesizing or not yet promoted;
        // once foregrounded, lightweight metadata updates & paused updates use NotificationManager.notify().
        val shouldPromoteForeground = !isForegroundStarted || state.isPlaying || state.isSynthesizingOnline
        if (shouldPromoteForeground && intent?.action != ACTION_UPDATE_META) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                isForegroundStarted = true
            } catch (e: Exception) {
                runCatching { Log.w(TAG, "Foreground promotion skipped, updating notification directly", e) }
                postNotificationDirect(notification)
            }
        } else {
            postNotificationDirect(notification)
        }
        return START_STICKY
    }

    private fun postNotificationDirect(notification: Notification) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }

    private fun shutdownService() {
        isForegroundStarted = false
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRunning = false
        isForegroundStarted = false
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun updateSessionMetadata(manager: AudioPlaybackManager, state: AudioUiState) {
        val session = mediaSession ?: return
        val title = state.activeMiniTitle
        val artist = state.effectiveVoiceDisplayName
        val album = state.currentTrackItem?.book?.statsShortTitle ?: "考研政治背诵"
        val durationMs = manager.currentDurationMs()
        val positionMs = manager.currentPositionMs()

        val metaBuilder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, album)

        if (durationMs > 0L) {
            metaBuilder.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs)
        }
        appArtwork?.let { bmp ->
            metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, bmp)
            metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, bmp)
        }
        session.setMetadata(metaBuilder.build())

        val pbState = when {
            state.isSynthesizingOnline -> PlaybackStateCompat.STATE_BUFFERING
            state.isPlaying -> PlaybackStateCompat.STATE_PLAYING
            else -> PlaybackStateCompat.STATE_PAUSED
        }
        val playbackSpeed = if (state.isPlaying) manager.currentPlaybackRate() else 0f
        var actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
            PlaybackStateCompat.ACTION_STOP
        if (!state.isUsingOnlinePipelineForCurrentTrack && durationMs > 0L) {
            actions = actions or PlaybackStateCompat.ACTION_SEEK_TO
        }

        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(pbState, positionMs, playbackSpeed)
                .build()
        )
    }

    private fun buildNotification(state: AudioUiState): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = servicePendingIntent(ACTION_PREV, 1)
        val toggleIntent = servicePendingIntent(ACTION_PLAY_PAUSE, 2)
        val nextIntent = servicePendingIntent(ACTION_NEXT, 3)
        val stopIntent = servicePendingIntent(ACTION_STOP, 4)

        val playPauseIcon = if (state.isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseTitle = if (state.isPlaying) "暂停" else "播放"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_audio)
            .setContentTitle(state.activeMiniTitle)
            .setContentText(state.activeMiniSubtitle.ifBlank { state.effectiveVoiceDisplayName })
            .setSubText(state.currentTrackItem?.book?.statsShortTitle ?: "考研政治背诵")
            .setContentIntent(openIntent)
            .setDeleteIntent(stopIntent)
            .setOngoing(state.isPlaying || state.isSynthesizingOnline)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "上一篇", prevIntent)
            .addAction(playPauseIcon, playPauseTitle, toggleIntent)
            .addAction(android.R.drawable.ic_media_next, "下一篇", nextIntent)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
        appArtwork?.let { builder.setLargeIcon(it) }
        return builder.build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, AudioPlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "磨耳朵离线听背",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "锁屏与后台播控通知"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "AudioPlaybackService"
        const val CHANNEL_ID = "kaoyan_politics_audio_channel"
        const val NOTIFICATION_ID = 1601
        const val ACTION_SYNC = "com.md16.politics.action.SYNC"
        const val ACTION_UPDATE_META = "com.md16.politics.action.UPDATE_META"
        const val ACTION_PLAY_PAUSE = "com.md16.politics.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.md16.politics.action.NEXT"
        const val ACTION_PREV = "com.md16.politics.action.PREV"
        const val ACTION_STOP = "com.md16.politics.action.STOP"

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
