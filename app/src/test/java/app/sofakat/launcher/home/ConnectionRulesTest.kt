package app.sofakat.launcher.home

import android.media.AudioDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionRulesTest {
    @Test fun cableWinsOverWifi() = assertEquals(Link.ETHERNET, ConnectionRules.link(hasWifi = true, hasEthernet = true))
    @Test fun wifiAlone() = assertEquals(Link.WIFI, ConnectionRules.link(hasWifi = true, hasEthernet = false))
    @Test fun offline() = assertEquals(Link.NONE, ConnectionRules.link(hasWifi = false, hasEthernet = false))

    @Test fun headphonesCount() = assertTrue(
        ConnectionRules.isBluetoothAudio(listOf(AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)),
    )

    @Test fun hdmiAloneDoesNot() = assertFalse(ConnectionRules.isBluetoothAudio(listOf(AudioDeviceInfo.TYPE_HDMI)))
}
