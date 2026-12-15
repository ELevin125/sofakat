package app.sofakat.launcher.home

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** How the box is online. */
enum class Link { WIFI, ETHERNET, NONE }

/** What the status pill shows: the network, and whether sound is going to Bluetooth. */
data class Connections(val link: Link, val bluetoothAudio: Boolean)

object ConnectionRules {
    /** A cable wins over Wi-Fi, since Android uses it when both are there. */
    fun link(hasWifi: Boolean, hasEthernet: Boolean) = when {
        hasEthernet -> Link.ETHERNET
        hasWifi -> Link.WIFI
        else -> Link.NONE
    }

    private val bluetoothOutputs = setOf(
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER,
        AudioDeviceInfo.TYPE_BLE_BROADCAST,
        AudioDeviceInfo.TYPE_HEARING_AID,
    )

    /**
     * Headphones or a speaker. The remote is Bluetooth too but isn't a sound output, so it
     * doesn't count. Reading sound outputs needs no permission, unlike asking Bluetooth itself.
     */
    fun isBluetoothAudio(outputTypes: List<Int>) = outputTypes.any { it in bluetoothOutputs }
}

/** The box's connections, kept up to date while on screen. */
@Composable
fun rememberConnections(): Connections {
    val context = LocalContext.current
    var link by remember { mutableStateOf(Link.WIFI) }
    var bluetoothAudio by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val main = Handler(Looper.getMainLooper())
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        fun readLink(caps: NetworkCapabilities?) = ConnectionRules.link(
            hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
            hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true,
        )
        link = readLink(connectivity.getNetworkCapabilities(connectivity.activeNetwork))
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                main.post { link = readLink(caps) }
            }

            override fun onLost(network: Network) {
                main.post { link = readLink(connectivity.getNetworkCapabilities(connectivity.activeNetwork)) }
            }
        }
        connectivity.registerDefaultNetworkCallback(networkCallback)

        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        fun readAudio() {
            bluetoothAudio = ConnectionRules.isBluetoothAudio(audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type })
        }
        readAudio()
        val audioCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = readAudio()
            override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = readAudio()
        }
        audio.registerAudioDeviceCallback(audioCallback, main)

        onDispose {
            connectivity.unregisterNetworkCallback(networkCallback)
            audio.unregisterAudioDeviceCallback(audioCallback)
        }
    }
    return Connections(link, bluetoothAudio)
}
