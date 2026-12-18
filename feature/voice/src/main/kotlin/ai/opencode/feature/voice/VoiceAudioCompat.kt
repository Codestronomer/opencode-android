package ai.opencode.feature.voice

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/**
 * The per-app communication route (`AudioManager.communicationDevice` and friends) arrived in
 * Android 12 (API 31). On Android 11 and older the classic speakerphone switch stands in for
 * the built-in earpiece/speaker choice and wired headsets are left to the system's call routing.
 */
private val wiredCallOutputs = setOf(
    AudioDeviceInfo.TYPE_WIRED_HEADSET,
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    AudioDeviceInfo.TYPE_USB_HEADSET,
    AudioDeviceInfo.TYPE_USB_DEVICE,
)

@Suppress("DEPRECATION")
internal fun AudioManager.communicationDeviceCompat(): AudioDeviceInfo? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return communicationDevice
    val outputs = runCatching { getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrDefault(emptyArray())
    if (isBluetoothScoOn) {
        outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET }
            ?.let { return it }
    }
    outputs.firstOrNull { it.type in wiredCallOutputs }?.let { return it }
    val type = if (isSpeakerphoneOn) AudioDeviceInfo.TYPE_BUILTIN_SPEAKER else AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
    return outputs.firstOrNull { it.type == type }
}

@Suppress("DEPRECATION")
internal fun AudioManager.availableCommunicationDevicesCompat(): List<AudioDeviceInfo> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return availableCommunicationDevices
    // The kinds Android 12+ reports as selectable communication devices (not media-only outputs).
    val callTypes = setOf(
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
    )
    return runCatching { getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter { it.type in callTypes } }.getOrDefault(emptyList())
}

@Suppress("DEPRECATION")
internal fun AudioManager.setCommunicationDeviceCompat(device: AudioDeviceInfo): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return setCommunicationDevice(device)
    return when (device.type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> {
            isSpeakerphoneOn = true
            true
        }
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> {
            isSpeakerphoneOn = false
            true
        }
        else -> {
            // A wired headset is routed by the system in communication mode; make sure the
            // speakerphone toggle isn't forcing the built-in speaker instead.
            isSpeakerphoneOn = false
            device.type in wiredCallOutputs
        }
    }
}

@Suppress("DEPRECATION")
internal fun AudioManager.clearCommunicationDeviceCompat() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        clearCommunicationDevice()
        return
    }
    isSpeakerphoneOn = false
}
