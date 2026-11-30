package com.ridesync.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ridesync.app.ui.RideViewModel
import com.ridesync.app.ui.screens.HomeScreen
import com.ridesync.app.ui.screens.RideDashboardScreen
import com.ridesync.app.ui.theme.RideSyncTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RideSyncTheme {
                val viewModel: RideViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsState()

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { }

                LaunchedEffect(Unit) {
                    val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        perms.add(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    permissionLauncher.launch(perms.toTypedArray())
                }

                if (!uiState.isInRoom) {
                    HomeScreen(
                        errorMessage = uiState.errorMessage,
                        onCreateRide = { name -> viewModel.startRideAsAdmin(name) },
                        onJoinRide = { name, code -> viewModel.joinRideAsRider(name, code) }
                    )
                } else {
                    RideDashboardScreen(
                        state = uiState,
                        sampleTracks = viewModel.sampleTracks,
                        onToggleMic = { viewModel.toggleMic() },
                        onAdminMuteRider = { rider -> viewModel.adminToggleRiderMute(rider) },
                        onAdminPlayTrack = { track -> viewModel.adminPlayTrack(track) },
                        onAdminPlayCustomUrl = { title, url -> viewModel.adminPlayCustomUrl(title, url) },
                        onAdminTogglePlayPause = { viewModel.adminTogglePlayPause() },
                        onVolumeChange = { vol -> viewModel.setLocalMusicVolume(vol) },
                        onLeaveRide = { viewModel.leaveRide() }
                    )
                }
            }
        }
    }
}
