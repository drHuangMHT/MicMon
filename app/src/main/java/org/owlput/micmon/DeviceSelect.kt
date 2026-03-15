package org.owlput.micmon

import android.media.AudioDeviceInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class DeviceSelect {
    @Composable
    fun DeviceSelector(
        title: String,
        devices: List<AudioDeviceInfo>,
        selectedDevice: AudioDeviceInfo?,
        onDeviceSelected: (AudioDeviceInfo) -> Unit
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )

                devices.forEach { device ->
                    val deviceName = when (device.type) {
                        AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in Microphone"
                        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker"
                        AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset"
                        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth"
                        AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Device"
                        else -> "Device ${device.id}"
                    }

                    RadioButton(
                        selected = device == selectedDevice,
                        onClick = { onDeviceSelected(device) }
                    )
                    Text(
                        text = deviceName,
                        modifier = Modifier.clickable { onDeviceSelected(device) }
                    )
                }
            }
        }
    }
}