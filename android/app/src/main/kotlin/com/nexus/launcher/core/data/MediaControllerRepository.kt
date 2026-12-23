package com.nexus.launcher.core.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationManagerCompat

@Immutable
data class MediaPlaybackState(
    val hasPermission: Boolean = false,
    val hasActiveSession: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val packageName: String = "",
    val isPlaying: Boolean = false,
    val albumArt: Bitmap? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val canPause: Boolean = false,
    val canPlay: Boolean = false,
    val canSkipNext: Boolean = false,
    val canSkipPrevious: Boolean = false,
    val canSeek: Boolean = false
)

class MediaControllerRepository(private val context: Context) {
    private val listenerComponent = ComponentName(context, NexusMediaListenerService::class.java)
    private var activeController: MediaController? = null

    // Bounded in-memory cache for album art bitmaps (avoids repeated allocation).
    private val artCache = object : LruCache<String, Bitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun hasNotificationListenerAccess(): Boolean {
        val enabled = NotificationManagerCompat.getEnabledListenerPackages(context)
        return context.packageName in enabled
    }

    fun readPlaybackState(): MediaPlaybackState {
        if (!hasNotificationListenerAccess()) {
            activeController = null
            return MediaPlaybackState(hasPermission = false)
        }
        val msm = context.getSystemService(MediaSessionManager::class.java)
            ?: return MediaPlaybackState(hasPermission = true)

        return runCatching {
            val controllers = msm.getActiveSessions(listenerComponent)
            val chosen = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()

            activeController = chosen
            if (chosen == null) {
                MediaPlaybackState(hasPermission = true, hasActiveSession = false)
            } else {
                val meta = chosen.metadata
                val playback = chosen.playbackState
                val actions = playback?.actions ?: 0L

                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
                val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
                val duration = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
                val position = (playback?.position ?: 0L).coerceAtLeast(0L)
                val speed = playback?.playbackSpeed ?: 1f

                val cacheKey = "${chosen.packageName}|$title|$album"
                val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                val art = if (rawArt != null) {
                    if (artCache.get(cacheKey) !== rawArt) {
                        artCache.put(cacheKey, rawArt)
                    }
                    rawArt
                } else {
                    artCache.get(cacheKey)
                }

                val playing = playback?.state == PlaybackState.STATE_PLAYING
                MediaPlaybackState(
                    hasPermission = true,
                    hasActiveSession = title.isNotBlank() || artist.isNotBlank(),
                    title = title.ifBlank { "Active media" },
                    artist = artist.ifBlank { chosen.packageName },
                    album = album,
                    packageName = chosen.packageName,
                    isPlaying = playing,
                    albumArt = art,
                    positionMs = if (duration > 0L) position.coerceAtMost(duration) else position,
                    durationMs = duration,
                    playbackSpeed = speed,
                    canPause = (actions and PlaybackState.ACTION_PAUSE) != 0L || playing,
                    canPlay = (actions and PlaybackState.ACTION_PLAY) != 0L || !playing,
                    canSkipNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L,
                    canSkipPrevious = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L,
                    canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L && duration > 0L
                )
            }
        }.getOrElse {
            activeController = null
            MediaPlaybackState(hasPermission = true, hasActiveSession = false)
        }
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state
        runCatching {
            if (state == PlaybackState.STATE_PLAYING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }
    }

    fun skipToNext() {
        runCatching { activeController?.transportControls?.skipToNext() }
    }

    fun skipToPrevious() {
        runCatching { activeController?.transportControls?.skipToPrevious() }
    }

    fun seekTo(positionMs: Long) {
        runCatching { activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    fun clearArtCache() {
        artCache.evictAll()
    }

    fun createNotificationAccessIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
}
