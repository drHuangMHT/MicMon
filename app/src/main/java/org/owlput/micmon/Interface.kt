package org.owlput.micmon

import android.Manifest
import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

// Main Composable

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MicMonitorApp(
    viewModel: MicMonitorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LocalContext.current

    // Permission handling using Accompanist
    val microphonePermissionState = rememberPermissionState(
        Manifest.permission.RECORD_AUDIO
    )

    LaunchedEffect(Unit) {
        if (!microphonePermissionState.status.isGranted) {
            microphonePermissionState.launchPermissionRequest()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when {
                !microphonePermissionState.status.isGranted -> {
                    PermissionRequiredContent(
                        onRequestPermission = { microphonePermissionState.launchPermissionRequest() }
                    )
                }

                else -> {
                    @SuppressLint("MissingPermission") // Already checked above
                    MonitoringContent(
                        uiState = uiState,
                        onStartClick = { viewModel.startMonitoring() },
                        onStopClick = { viewModel.stopMonitoring() }
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionRequiredContent(
    onRequestPermission: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Microphone Permission Required",
            fontSize = 20.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "This app needs microphone access to monitor audio",
            textAlign = TextAlign.Center,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRequestPermission) {
            Text("Grant Permission")
        }
    }
}

@Composable
fun MonitoringContent(
    uiState: MicMonitorUiState,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Audio level visualization
        Card(
            modifier = Modifier
                .size(200.dp)
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (uiState.isMonitoring)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (uiState.isMonitoring) {
                    Text(
                        text = "🔊",
                        fontSize = 48.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Simple audio level bar
                    val levelPercent = (uiState.audioLevel / 10000f).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { levelPercent },
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(8.dp),
                        color = ProgressIndicatorDefaults.linearColor,
                        trackColor = ProgressIndicatorDefaults.linearTrackColor,
                        strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                    )

                    Text(
                        text = "Level: ${uiState.audioLevel}",
                        fontSize = 12.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                } else {
                    Text(
                        text = "🎤",
                        fontSize = 48.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Status text
        Text(
            text = when {
                uiState.error != null -> "Error: ${uiState.error}"
                uiState.isMonitoring -> "Monitoring active"
                else -> "Ready to monitor"
            },
            color = when {
                uiState.error != null -> MaterialTheme.colorScheme.error
                uiState.isMonitoring -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Control button
        Button(
            onClick = if (uiState.isMonitoring) onStopClick else onStartClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (uiState.isMonitoring)
                    MaterialTheme.colorScheme.error
                else
                    MaterialTheme.colorScheme.primary
            )
        ) {
            Text(
                text = if (uiState.isMonitoring) "Stop Monitoring" else "Start Monitoring",
                fontSize = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Warning
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.padding(8.dp)
        ) {
            Text(
                text = "⚠️ Use headphones to avoid feedback",
                modifier = Modifier.padding(12.dp),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}