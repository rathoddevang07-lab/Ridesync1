package com.ridesync.app.sync

import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.ridesync.app.model.RideRoom
import com.ridesync.app.model.Rider
import com.ridesync.app.model.SignalingMessage
import com.ridesync.app.model.SyncPlaybackState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.random.Random

/**
 * Syncs Ride Room membership, Admin music playback state, and WebRTC
 * signaling messages via Firebase Realtime Database.
 */
class FirebaseRideRepository {

    private val db = FirebaseDatabase.getInstance().reference.child("rides")

    fun generateRoomCode(): String {
        return Random.nextInt(100000, 999999).toString()
    }

    fun createRideRoom(admin: Rider, onComplete: (String) -> Unit, onError: (String) -> Unit) {
        val code = generateRoomCode()
        val room = RideRoom(
            code = code,
            adminId = admin.id,
            adminName = admin.name
        )
        val roomRef = db.child(code)
        roomRef.setValue(room)
            .addOnSuccessListener {
                roomRef.child("riders").child(admin.id).setValue(admin)
                roomRef.child("riders").child(admin.id).onDisconnect().removeValue()
                onComplete(code)
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to create ride room")
            }
    }

    fun joinRideRoom(code: String, rider: Rider, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val roomRef = db.child(code)
        roomRef.get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                onError("Ride room $code not found")
                return@addOnSuccessListener
            }
            roomRef.child("riders").child(rider.id).setValue(rider)
            roomRef.child("riders").child(rider.id).onDisconnect().removeValue()
            onSuccess()
        }.addOnFailureListener { e ->
            onError(e.message ?: "Unable to join ride")
        }
    }

    fun observeRiders(code: String): Flow<List<Rider>> = callbackFlow {
        val ref = db.child(code).child("riders")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val riders = snapshot.children.mapNotNull { it.getValue(Rider::class.java) }
                trySend(riders)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observePlaybackState(code: String): Flow<SyncPlaybackState> = callbackFlow {
        val ref = db.child(code).child("playback")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                snapshot.getValue(SyncPlaybackState::class.java)?.let { trySend(it) }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun updatePlaybackState(code: String, state: SyncPlaybackState) {
        db.child(code).child("playback").setValue(state)
    }

    fun updateRiderMute(code: String, riderId: String, isMutedBySelf: Boolean) {
        db.child(code).child("riders").child(riderId).child("mutedBySelf").setValue(isMutedBySelf)
    }

    fun adminMuteRider(code: String, riderId: String, muted: Boolean) {
        db.child(code).child("riders").child(riderId).child("mutedByAdmin").setValue(muted)
    }

    fun updateSpeakingStatus(code: String, riderId: String, isSpeaking: Boolean) {
        db.child(code).child("riders").child(riderId).child("speaking").setValue(isSpeaking)
    }

    fun sendSignal(code: String, message: SignalingMessage) {
        db.child(code).child("signals").child(message.toId).push().setValue(message)
    }

    fun observeSignals(code: String, localRiderId: String): Flow<SignalingMessage> = callbackFlow {
        val ref = db.child(code).child("signals").child(localRiderId)
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                snapshot.getValue(SignalingMessage::class.java)?.let {
                    trySend(it)
                    snapshot.ref.removeValue()
                }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addChildEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun leaveRoom(code: String, riderId: String, isAdmin: Boolean) {
        if (isAdmin) {
            db.child(code).removeValue()
        } else {
            db.child(code).child("riders").child(riderId).removeValue()
        }
    }
}
