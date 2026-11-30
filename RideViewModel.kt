package com.ridesync.app.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ridesync.app.audio.AudioDuckingManager
import com.ridesync.app.model.MusicTrack
import com.ridesync.app.model.Rider
import com.ridesync.app.model.SyncPlaybackState
import com.ridesync.app.model.UserRole
import com.ridesync.app.music.SyncedMusicPlayer
import com.ridesync.app.rtc.WebRtcIntercomManager
import com.ridesync.app.service.RideForegroundService
import com.ridesync.app.sync.FirebaseRideRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class RideUiState(
    val riderId: String = UUID.randomUUID().toString().take(8),
    val riderName: String = "",
    val roomCode: String = "",
    val role: UserRole = UserRole.RIDER,
    val isInRoom: Boolean = false,
    val isMicActive: Boolean = true,
    val riders: List<Rider> = emptyList(),
    val playbackState: SyncPlaybackState = SyncPlaybackState(),
    val musicVolume: Float = 0.85f,
    val errorMessage: String? = null
)

class RideViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = FirebaseRideRepository()
    private val audioDucking = AudioDuckingManager(application)
    private val musicPlayer = SyncedMusicPlayer(application)
    private var intercom: WebRtcIntercomManager? = null

    private val _uiState = MutableStateFlow(RideUiState())
    val uiState: StateFlow<RideUiState> = _uiState.asStateFlow()

    private var roomObserversJob: Job? = null

    // Sample royalty-free tracks Admin can immediately test with
    val sampleTracks = listOf(
        MusicTrack(
            id = "track_1",
            title = "Highway Cruise Beat",
            artist = "RideSync Radio",
            streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
        ),
        MusicTrack(
            id = "track_2",
            title = "Night Ride Synth",
            artist = "RideSync Radio",
            streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3"
        ),
        MusicTrack(
            id = "track_3",
            title = "Mountain Pass Groove",
            artist = "RideSync Radio",
            streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3"
        )
    )

    init {
        audioDucking.setVolumeCallback { volume ->
            musicPlayer.setVolume(volume)
        }
    }

    fun startRideAsAdmin(riderName: String) {
        val cleanName = riderName.trim().ifEmpty { "Ride Admin" }
        val localId = _uiState.value.riderId
        val adminRider = Rider(id = localId, name = cleanName, isAdmin = true)

        repo.createRideRoom(
            admin = adminRider,
            onComplete = { code ->
                enterRoom(code, cleanName, UserRole.ADMIN)
            },
            onError = { err ->
                _uiState.update { it.copy(errorMessage = err) }
            }
        )
    }

    fun joinRideAsRider(riderName: String, roomCode: String) {
        val cleanName = riderName.trim().ifEmpty { "Rider" }
        val cleanCode = roomCode.trim()
        if (cleanCode.length != 6) {
            _uiState.update { it.copy(errorMessage = "6-digit ride code daalein") }
            return
        }
        val localId = _uiState.value.riderId
        val rider = Rider(id = localId, name = cleanName, isAdmin = false)

        repo.joinRideRoom(
            code = cleanCode,
            rider = rider,
            onSuccess = {
                enterRoom(cleanCode, cleanName, UserRole.RIDER)
            },
            onError = { err ->
                _uiState.update { it.copy(errorMessage = err) }
            }
        )
    }

    private fun enterRoom(code: String, name: String, role: UserRole) {
        _uiState.update {
            it.copy(
                riderName = name,
                roomCode = code,
                role = role,
                isInRoom = true,
                errorMessage = null
            )
        }

        audioDucking.enableRideAudioMode()
        startForegroundService(code)

        intercom = WebRtcIntercomManager(
            context = getApplication(),
            localRiderId = _uiState.value.riderId,
            onSignalOut = { msg -> repo.sendSignal(code, msg) }
        )

        roomObserversJob?.cancel()
        roomObserversJob = viewModelScope.launch {
            launch {
                repo.observeRiders(code).collect { riders ->
                    _uiState.update { it.copy(riders = riders) }
                    val localId = _uiState.value.riderId
                    val me = riders.find { it.id == localId }
                    val micAllowed = (me?.isMutedByAdmin != true) && _uiState.value.isMicActive
                    intercom?.setMicEnabled(micAllowed)

                    // Duck music whenever any rider is speaking
                    val anyoneSpeaking = riders.any { it.isSpeaking }
                    audioDucking.onIntercomSpeakingChanged(anyoneSpeaking)

                    // Connect WebRTC peers deterministically
                    riders.filter { it.id != localId }.forEach { peer ->
                        val shouldOffer = localId < peer.id
                        intercom?.connectToPeer(peer.id, shouldOffer)
                    }
                }
            }
            launch {
                repo.observePlaybackState(code).collect { playback ->
                    _uiState.update { it.copy(playbackState = playback) }
                    musicPlayer.applySyncState(playback)
                }
            }
            launch {
                repo.observeSignals(code, _uiState.value.riderId).collect { signal ->
                    intercom?.handleIncomingSignal(signal)
                }
            }
        }
    }

    fun toggleMic() {
        val state = _uiState.value
        val newMic = !state.isMicActive
        _uiState.update { it.copy(isMicActive = newMic) }
        intercom?.setMicEnabled(newMic)
        repo.updateRiderMute(state.roomCode, state.riderId, isMutedBySelf = !newMic)
        repo.updateSpeakingStatus(state.roomCode, state.riderId, isSpeaking = newMic)
    }

    fun adminToggleRiderMute(targetRider: Rider) {
        val state = _uiState.value
        if (state.role != UserRole.ADMIN) return
        repo.adminMuteRider(state.roomCode, targetRider.id, !targetRider.isMutedByAdmin)
    }

    fun adminPlayTrack(track: MusicTrack) {
        val state = _uiState.value
        if (state.role != UserRole.ADMIN) return
        val newPlayback = SyncPlaybackState(
            trackId = track.id,
            trackTitle = track.title,
            trackArtist = track.artist,
            streamUrl = track.streamUrl,
            isPlaying = true,
            positionMs = 0L,
            updatedAtMs = System.currentTimeMillis()
        )
        repo.updatePlaybackState(state.roomCode, newPlayback)
    }

    fun adminPlayCustomUrl(title: String, url: String) {
        if (url.isBlank()) return
        adminPlayTrack(
            MusicTrack(
                id = UUID.randomUUID().toString(),
                title = title.ifBlank { "Shared Ride Song" },
                artist = "Admin Stream",
                streamUrl = url.trim()
            )
        )
    }

    fun adminTogglePlayPause() {
        val state = _uiState.value
        if (state.role != UserRole.ADMIN) return
        val current = state.playbackState
        if (current.streamUrl.isBlank()) return
        val updated = current.copy(
            isPlaying = !current.isPlaying,
            positionMs = musicPlayer.currentPositionMs(),
            updatedAtMs = System.currentTimeMillis()
        )
        repo.updatePlaybackState(state.roomCode, updated)
    }

    fun setLocalMusicVolume(volume: Float) {
        _uiState.update { it.copy(musicVolume = volume) }
        audioDucking.setUserMusicVolume(volume)
    }

    fun leaveRide() {
        val state = _uiState.value
        roomObserversJob?.cancel()
        intercom?.release()
        intercom = null
        audioDucking.disableRideAudioMode()
        musicPlayer.applySyncState(SyncPlaybackState())
        stopForegroundService()
        if (state.roomCode.isNotEmpty()) {
            repo.leaveRoom(state.roomCode, state.riderId, state.role == UserRole.ADMIN)
        }
        _uiState.update {
            RideUiState(riderId = state.riderId, riderName = state.riderName)
        }
    }

    private fun startForegroundService(roomCode: String) {
        val intent = Intent(getApplication(), RideForegroundService::class.java).apply {
            putExtra(RideForegroundService.EXTRA_ROOM_CODE, roomCode)
        }
        ContextCompat.startForegroundService(getApplication(), intent)
    }

    private fun stopForegroundService() {
        val intent = Intent(getApplication(), RideForegroundService::class.java)
        getApplication<Application>().stopService(intent)
    }

    override fun onCleared() {
        super.onCleared()
        leaveRide()
        musicPlayer.release()
    }
}
