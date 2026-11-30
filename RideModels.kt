package com.ridesync.app.model

enum class UserRole {
    ADMIN,
    RIDER
}

data class Rider(
    val id: String = "",
    val name: String = "",
    val isAdmin: Boolean = false,
    val isMutedBySelf: Boolean = false,
    val isMutedByAdmin: Boolean = false,
    val isSpeaking: Boolean = false,
    val joinedAt: Long = System.currentTimeMillis()
)

data class MusicTrack(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val streamUrl: String = ""
)

data class SyncPlaybackState(
    val trackId: String = "",
    val trackTitle: String = "No song selected",
    val trackArtist: String = "",
    val streamUrl: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    /**
     * Calculates the expected playback position right now, accounting for
     * elapsed time since the Admin last updated playback state.
     */
    fun estimatedCurrentPositionMs(nowMs: Long = System.currentTimeMillis()): Long {
        return if (isPlaying) {
            positionMs + (nowMs - updatedAtMs).coerceAtLeast(0L)
        } else {
            positionMs
        }
    }
}

data class SignalingMessage(
    val fromId: String = "",
    val toId: String = "",
    val type: String = "", // "offer", "answer", "ice"
    val sdpOrCandidate: String = "",
    val sdpMid: String? = null,
    val sdpMLineIndex: Int? = null
)

data class RideRoom(
    val code: String = "",
    val adminId: String = "",
    val adminName: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val playback: SyncPlaybackState = SyncPlaybackState()
)
