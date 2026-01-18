package com.samant.airsend.data.remote.wifi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.net.wifi.p2p.WifiP2pManager.Channel
import android.util.Log
import com.samant.airsend.domain.model.ConnectionProtocol
import com.samant.airsend.domain.model.Device
import com.samant.airsend.domain.model.DeviceConnectionStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WifiDirectManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val tag = "WifiDirectManager"
    private val wifiP2pManager: WifiP2pManager? =
        context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: Channel? = null

    private val _discoveredDevices = MutableStateFlow<List<Device>>(emptyList())
    val discoveredDevices: StateFlow<List<Device>> = _discoveredDevices.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val wifiP2pBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                    val isEnabled = state == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                    Log.d(tag, "WiFi P2P state changed: enabled=$isEnabled")
                }

                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    channel?.let { ch ->
                        wifiP2pManager?.requestPeers(ch) { peers ->
                            val deviceList = peers?.deviceList?.map { p2pDevice ->
                                Device(
                                    id = p2pDevice.deviceAddress,
                                    name = p2pDevice.deviceName.ifEmpty { "Unknown Device" },
                                    protocol = ConnectionProtocol.WIFI_DIRECT,
                                    signalStrength = 75, // WifiP2pDevice doesn't expose RSSI directly
                                    connectionStatus = mapP2pStatus(p2pDevice.status)
                                )
                            } ?: emptyList()
                            _discoveredDevices.value = deviceList
                            Log.d(tag, "Peers changed: ${deviceList.size} devices")
                        }
                    }
                }

                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    Log.d(tag, "Connection changed")
                }

                WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION -> {
                    Log.d(tag, "This device changed")
                }
            }
        }
    }

    init {
        channel = wifiP2pManager?.initialize(context, android.os.Looper.getMainLooper(), null)
    }

    fun startDiscovery(): Flow<Result<Unit>> = callbackFlow {
        val wifiChannel = this@WifiDirectManager.channel
        if (wifiP2pManager == null || wifiChannel == null) {
            trySend(Result.failure(Exception("WiFi Direct not supported")))
            close()
            return@callbackFlow
        }

        _isDiscovering.value = true

        val actionListener = object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                trySend(Result.success(Unit))
                Log.d(tag, "Discovery started successfully")
            }

            override fun onFailure(reason: Int) {
                trySend(Result.failure(Exception("Failed to start discovery: $reason")))
                _isDiscovering.value = false
                close()
            }
        }

        wifiP2pManager.discoverPeers(wifiChannel, actionListener)

        awaitClose {
            stopDiscovery()
        }
    }

    fun stopDiscovery() {
        if (channel == null) return
        
        wifiP2pManager?.stopPeerDiscovery(channel!!, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                Log.d(tag, "Discovery stopped successfully")
                _isDiscovering.value = false
            }

            override fun onFailure(reason: Int) {
                Log.w(tag, "Failed to stop discovery: $reason")
                _isDiscovering.value = false
            }
        })
    }

    fun registerReceiver() {
        val intentFilter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
        }
        context.registerReceiver(wifiP2pBroadcastReceiver, intentFilter)
    }

    fun unregisterReceiver() {
        try {
            context.unregisterReceiver(wifiP2pBroadcastReceiver)
        } catch (e: Exception) {
            Log.w(tag, "Error unregistering receiver", e)
        }
    }

    private fun getSignalStrength(rssi: Int): Int {
        // Convert RSSI (-100 to -50) to 0-100 scale
        return when {
            rssi >= -50 -> 100
            rssi >= -60 -> 80
            rssi >= -70 -> 60
            rssi >= -80 -> 40
            rssi >= -90 -> 20
            else -> 10
        }
    }

    private fun mapP2pStatus(status: Int): DeviceConnectionStatus {
        return when (status) {
            WifiP2pDevice.AVAILABLE -> DeviceConnectionStatus.IDLE
            WifiP2pDevice.INVITED -> DeviceConnectionStatus.CONNECTING
            WifiP2pDevice.CONNECTED -> DeviceConnectionStatus.CONNECTED
            WifiP2pDevice.FAILED -> DeviceConnectionStatus.ERROR
            WifiP2pDevice.UNAVAILABLE -> DeviceConnectionStatus.IDLE
            else -> DeviceConnectionStatus.IDLE
        }
    }

    fun isSupported(): Boolean = wifiP2pManager != null
}
