package com.ridesync.app.rtc

import android.content.Context
import com.ridesync.app.model.SignalingMessage
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages mesh WebRTC audio connections so all riders in the same room can
 * talk to each other in real time with low latency.
 */
class WebRtcIntercomManager(
    context: Context,
    private val localRiderId: String,
    private val onSignalOut: (SignalingMessage) -> Unit
) {
    private val peerConnections = ConcurrentHashMap<String, PeerConnection>()
    private val peerConnectionFactory: PeerConnectionFactory
    private val localAudioSource: AudioSource
    private val localAudioTrack: AudioTrack

    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
    )

    init {
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(context)
                .createInitializationOptions()
        )
        peerConnectionFactory = PeerConnectionFactory.builder().createPeerConnectionFactory()
        val audioConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        }
        localAudioSource = peerConnectionFactory.createAudioSource(audioConstraints)
        localAudioTrack = peerConnectionFactory.createAudioTrack("ARDAMSa0", localAudioSource)
        localAudioTrack.setEnabled(true)
    }

    fun setMicEnabled(enabled: Boolean) {
        localAudioTrack.setEnabled(enabled)
    }

    fun connectToPeer(remoteRiderId: String, shouldCreateOffer: Boolean) {
        if (remoteRiderId == localRiderId || peerConnections.containsKey(remoteRiderId)) return
        val pc = createPeerConnection(remoteRiderId) ?: return
        peerConnections[remoteRiderId] = pc

        if (shouldCreateOffer) {
            pc.createOffer(object : SimpleSdpObserver() {
                override fun onCreateSuccess(sdp: SessionDescription) {
                    pc.setLocalDescription(SimpleSdpObserver(), sdp)
                    onSignalOut(
                        SignalingMessage(
                            fromId = localRiderId,
                            toId = remoteRiderId,
                            type = "offer",
                            sdpOrCandidate = sdp.description
                        )
                    )
                }
            }, MediaConstraints())
        }
    }

    fun handleIncomingSignal(msg: SignalingMessage) {
        if (msg.toId != localRiderId) return
        val pc = peerConnections[msg.fromId] ?: createPeerConnection(msg.fromId)?.also {
            peerConnections[msg.fromId] = it
        } ?: return

        when (msg.type) {
            "offer" -> {
                val sdp = SessionDescription(SessionDescription.Type.OFFER, msg.sdpOrCandidate)
                pc.setRemoteDescription(SimpleSdpObserver(), sdp)
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(answerSdp: SessionDescription) {
                        pc.setLocalDescription(SimpleSdpObserver(), answerSdp)
                        onSignalOut(
                            SignalingMessage(
                                fromId = localRiderId,
                                toId = msg.fromId,
                                type = "answer",
                                sdpOrCandidate = answerSdp.description
                            )
                        )
                    }
                }, MediaConstraints())
            }
            "answer" -> {
                val sdp = SessionDescription(SessionDescription.Type.ANSWER, msg.sdpOrCandidate)
                pc.setRemoteDescription(SimpleSdpObserver(), sdp)
            }
            "ice" -> {
                val candidate = IceCandidate(
                    msg.sdpMid ?: "0",
                    msg.sdpMLineIndex ?: 0,
                    msg.sdpOrCandidate
                )
                pc.addIceCandidate(candidate)
            }
        }
    }

    fun disconnectPeer(remoteRiderId: String) {
        peerConnections.remove(remoteRiderId)?.close()
    }

    fun release() {
        peerConnections.values.forEach { it.close() }
        peerConnections.clear()
        localAudioTrack.dispose()
        localAudioSource.dispose()
        peerConnectionFactory.dispose()
    }

    private fun createPeerConnection(remoteRiderId: String): PeerConnection? {
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers)
        val pc = peerConnectionFactory.createPeerConnection(
            rtcConfig,
            object : PeerConnection.Observer {
                override fun onIceCandidate(candidate: IceCandidate) {
                    onSignalOut(
                        SignalingMessage(
                            fromId = localRiderId,
                            toId = remoteRiderId,
                            type = "ice",
                            sdpOrCandidate = candidate.sdp,
                            sdpMid = candidate.sdpMid,
                            sdpMLineIndex = candidate.sdpMLineIndex
                        )
                    )
                }

                override fun onSignalingChange(newState: PeerConnection.SignalingState?) {}
                override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {}
                override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {}
                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                override fun onAddStream(stream: MediaStream?) {}
                override fun onRemoveStream(stream: MediaStream?) {}
                override fun onDataChannel(dc: DataChannel?) {}
                override fun onRenegotiationNeeded() {}
                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {}
            }
        )
        pc?.addTrack(localAudioTrack, listOf("ride_stream"))
        return pc
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }
}
