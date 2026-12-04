package com.md16.politics.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.md16.politics.MainActivity
import com.md16.politics.PoliticsApplication
import com.md16.politics.R

class AudioPlaybackService : Service() {

    private var mediaSession: MediaSessionCompat? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()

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
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val state = manager.uiState.value
        if (!state.hasActiveSession) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        updateSessionMetadata(state)
        val notification = buildNotification(state)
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
        } catch (_: Exception) {
            // Keep playback alive gracefully even if foreground promotion is restricted
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun updateSessionMetadata(state: AudioUiState) {
        val session = mediaSession ?: return
        val sq = state.currentSubQuestion
        val title = sq?.let { "${it.shortCode} ${it.mindMapTitle}" } ?: "魔笛16题"
        val artist = state.activeVoice?.displayName ?: "考研政治背诵"

        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, "考研政治背诵")
                .build()
        )

        val pbState = if (state.isPlaying) {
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

        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(pbState, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1.0f)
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

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(state.activeMiniTitle)
            .setContentText(state.activeMiniSubtitle.ifBlank { state.activeVoice?.displayName ?: "离线女声磨耳朵" })
            .setSubText("考研政治背诵")
            .setContentIntent(openIntent)
            .setDeleteIntent(stopIntent)
            .setOngoing(state.isPlaying)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "上一问", prevIntent)
            .addAction(playPauseIcon, playPauseTitle, toggleIntent)
            .addAction(android.R.drawable.ic_media_next, "下一问", nextIntent)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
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
        const val CHANNEL_ID = "kaoyan_politics_audio_channel"
        const val NOTIFICATION_ID = 1601
        const val ACTION_SYNC = "com.md16.politics.action.SYNC"
        const val ACTION_PLAY_PAUSE = "com.md16.politics.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.md16.politics.action.NEXT"
        const val ACTION_PREV = "com.md16.politics.action.PREV"
        const val ACTION_STOP = "com.md16.politics.action.STOP"
    }
}
