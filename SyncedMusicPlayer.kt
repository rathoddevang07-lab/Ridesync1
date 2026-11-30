package com.ridesync.app.music

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.ridesync.app.model.SyncPlaybackState
import kotlin.math.abs

/**
 * Wraps ExoPlayer and keeps every rider's phone synchronized to the Admin's
 * playback state (track URL, play/pause, and timestamp drift correction).
 */
class SyncedMusicPlayer(context: Context) {

    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(context).build()
    private var currentStreamUrl: String = ""

    companion object {
        private const val DRIFT_TOLERANCE_MS = 450L
    }

    fun applySyncState(state: SyncPlaybackState) {
        if (state.streamUrl.isBlank()) {
            exoPlayer.pause()
            return
        }

        if (state.streamUrl != currentStreamUrl) {
            currentStreamUrl = state.streamUrl
            exoPlayer.setMediaItem(MediaItem.fromUri(state.streamUrl))
            exoPlayer.prepare()
        }

        val targetPosition = state.estimatedCurrentPositionMs()
        val drift = abs(exoPlayer.currentPosition - targetPosition)
        if (drift > DRIFT_TOLERANCE_MS) {
            exoPlayer.seekTo(targetPosition)
        }

        if (state.isPlaying && !exoPlayer.isPlaying) {
            exoPlayer.play()
        } else if (!state.isPlaying && exoPlayer.isPlaying) {
            exoPlayer.pause()
        }
    }

    fun setVolume(volume: Float) {
        exoPlayer.volume = volume.coerceIn(0f, 1f)
    }

    fun currentPositionMs(): Long = exoPlayer.currentPosition

    fun addPlaybackListener(listener: Player.Listener) {
        exoPlayer.addListener(listener)
    }

    fun release() {
        exoPlayer.release()
    }
}
