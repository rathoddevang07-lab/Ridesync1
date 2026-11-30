package com.ridesync.app.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/**
 * Configures Bluetooth helmet headset routing and automatically lowers
 * music volume ("ducking") whenever any rider is speaking on the intercom.
 */
class AudioDuckingManager(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var normalMusicVolume: Float = 0.85f
    private val duckedMusicVolume: Float = 0.18f
    private var onMusicVolumeChanged: ((Float) -> Unit)? = null

    fun setVolumeCallback(callback: (Float) -> Unit) {
        onMusicVolumeChanged = callback
        callback(normalMusicVolume)
    }

    fun enableRideAudioMode() {
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        routeToBluetoothIfAvailable()
    }

    fun disableRideAudioMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioManager.clearCommunicationDevice()
        } else {
            @Suppress("DEPRECATION")
            audioManager.stopBluetoothSco()
            @Suppress("DEPRECATION")
            audioManager.isBluetoothScoOn = false
        }
        audioManager.mode = AudioManager.MODE_NORMAL
    }

    fun onIntercomSpeakingChanged(anyoneSpeaking: Boolean) {
        val targetVolume = if (anyoneSpeaking) duckedMusicVolume else normalMusicVolume
        onMusicVolumeChanged?.invoke(targetVolume)
    }

    fun setUserMusicVolume(volume: Float) {
        normalMusicVolume = volume.coerceIn(0f, 1f)
        onMusicVolumeChanged?.invoke(normalMusicVolume)
    }

    private fun routeToBluetoothIfAvailable() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val btDevice = audioManager.availableCommunicationDevices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
            if (btDevice != null) {
                audioManager.setCommunicationDevice(btDevice)
            }
        } else {
            @Suppress("DEPRECATION")
            audioManager.startBluetoothSco()
            @Suppress("DEPRECATION")
            audioManager.isBluetoothScoOn = true
        }
    }
}
