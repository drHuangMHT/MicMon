package org.owlput.micmon

import android.Manifest
import android.app.Application
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresPermission
import androidx.compose.material3.MaterialTheme
import androidx.core.content.ContextCompat.getSystemService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MicMonitorApp()
            }
        }
    }
}

// UI State data class
data class MicMonitorUiState(
    val isMonitoring: Boolean = false,
    val audioLevel: Int = 0,
    val error: String? = null,
    val hasPermission: Boolean = false,
    val inputDevices: List<AudioDeviceInfo> = emptyList(),
    val outputDevices: List<AudioDeviceInfo> = emptyList()
)

@OptIn(ExperimentalAtomicApi::class)
class MicMonitorViewModel(application: Application) : AndroidViewModel(application) {


    private val context = getApplication<Application>()
    private val _uiState = MutableStateFlow(MicMonitorUiState())
    val uiState = _uiState.asStateFlow()

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null

    private val isMonitoring = AtomicBoolean(false)
    private var monitoringJob: Job? = null

    // Audio configuration
    private val sampleRate = 44100
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    private val audioManager by lazy {
        getSystemService(context, AudioManager::class.java)
    }


    // Available input devices
    private var availableInputDevices: List<AudioDeviceInfo> = emptyList()
    private var selectedInputDevice: AudioDeviceInfo? = null

    // Available output devices
    private var availableOutputDevices: List<AudioDeviceInfo> = emptyList()
    private var selectedOutputDevice: AudioDeviceInfo? = null

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startMonitoring() {
        val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)

        audioRecord =
            AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.MIC).setAudioFormat(
                AudioFormat.Builder().setEncoding(audioFormat).setSampleRate(sampleRate)
                    .setChannelMask(channelConfig).build()
            ).setBufferSizeInBytes(bufferSize).build()

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(audioFormat)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED || audioTrack?.state != AudioTrack.STATE_INITIALIZED) {
            _uiState.update { it.copy(error = "Failed to initialize audio") }
            return
        }

        isMonitoring.store(true)
        _uiState.update { it.copy(isMonitoring = true) }

        monitoringJob = viewModelScope.launch(Dispatchers.IO) {
            val buffer = ShortArray(bufferSize / 2)

            try {
                audioRecord?.startRecording()
                audioTrack?.play()

                while (isMonitoring.load()) {
                    val bytesRead = audioRecord?.read(buffer, 0, buffer.size) ?: 0

                    if (bytesRead > 0) {
                        audioTrack?.write(buffer, 0, bytesRead)

                        // Update audio level for visualization
                        val maxAmplitude = abs((buffer.take(bytesRead).maxOrNull() ?: 0).toInt())
                        withContext(Dispatchers.Main) {
                            _uiState.update { it.copy(audioLevel = maxAmplitude) }
                        }
                    }
                    yield()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(error = e.message) }
                    stopMonitoring()
                }
            }
        }
    }

    fun stopMonitoring() {
        isMonitoring.store(false)
        monitoringJob?.cancel()

        try {
            audioRecord?.stop()
            audioTrack?.stop()
            audioRecord?.release()
            audioTrack?.release()
        } catch (_: Exception) {
            // Ignore
        } finally {
            audioRecord = null
            audioTrack = null
        }

        _uiState.update {
            it.copy(
                isMonitoring = false, audioLevel = 0
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopMonitoring()
    }

    fun refreshAudioDevices() {
        audioManager?.let { mgr ->
            availableInputDevices = mgr.getDevices(AudioManager.GET_DEVICES_INPUTS)
                .filter { it.isSource }
            availableOutputDevices = mgr.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .filter { it.isSink }
            _uiState.update {
                it.copy(
                    inputDevices = availableInputDevices,
                    outputDevices = availableOutputDevices
                )
            }
        }
    }
}