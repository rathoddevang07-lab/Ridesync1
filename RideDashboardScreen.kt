package com.ridesync.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ridesync.app.model.MusicTrack
import com.ridesync.app.model.Rider
import com.ridesync.app.model.UserRole
import com.ridesync.app.ui.RideUiState

@Composable
fun RideDashboardScreen(
    state: RideUiState,
    sampleTracks: List<MusicTrack>,
    onToggleMic: () -> Unit,
    onAdminMuteRider: (Rider) -> Unit,
    onAdminPlayTrack: (MusicTrack) -> Unit,
    onAdminPlayCustomUrl: (String, String) -> Unit,
    onAdminTogglePlayPause: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onLeaveRide: () -> Unit
) {
    var customSongTitle by remember { mutableStateOf("") }
    var customSongUrl by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header: Room Code & Leave
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Ride Code: ${state.roomCode}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (state.role == UserRole.ADMIN) "Role: Admin (Leader)" else "Role: Rider",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = onLeaveRide) {
                    Icon(
                        imageVector = Icons.Default.ExitToApp,
                        contentDescription = "Leave Ride",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Synced Music Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Synced Group Music",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = state.playbackState.trackTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (state.role == UserRole.ADMIN) {
                            IconButton(onClick = onAdminTogglePlayPause) {
                                Icon(
                                    imageVector = if (state.playbackState.isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                    contentDescription = "Play/Pause",
                                    modifier = Modifier.size(40.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Music Volume", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = state.musicVolume,
                        onValueChange = onVolumeChange
                    )

                    if (state.role == UserRole.ADMIN) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Quick Tracks (Tap to Play for All):", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            sampleTracks.forEach { track ->
                                AssistChip(
                                    onClick = { onAdminPlayTrack(track) },
                                    label = { Text(track.title.take(12)) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customSongTitle,
                            onValueChange = { customSongTitle = it },
                            label = { Text("Song Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customSongUrl,
                                onValueChange = { customSongUrl = it },
                                label = { Text("Direct MP3 Stream URL") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { onAdminPlayCustomUrl(customSongTitle, customSongUrl) }) {
                                Text("Share")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Connected Riders (${state.riders.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Riders List
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.riders, key = { it.id }) { rider ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (rider.isMutedBySelf || rider.isMutedByAdmin) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = null,
                                tint = if (rider.isSpeaking) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (rider.isAdmin) "${rider.name} (Admin)" else rider.name,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (rider.isMutedByAdmin) {
                                    Text(
                                        text = "Muted by Admin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        if (state.role == UserRole.ADMIN && !rider.isAdmin) {
                            TextButton(onClick = { onAdminMuteRider(rider) }) {
                                Text(if (rider.isMutedByAdmin) "Unmute" else "Mute")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Large Glove-Friendly Mic Toggle Button
            Button(
                onClick = onToggleMic,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isMicActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface
                )
            ) {
                Icon(
                    imageVector = if (state.isMicActive) Icons.Default.Mic else Icons.Default.MicOff,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (state.isMicActive) "INTERCOM MIC ON (TAP TO MUTE)" else "MIC MUTED (TAP TO TALK)",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
