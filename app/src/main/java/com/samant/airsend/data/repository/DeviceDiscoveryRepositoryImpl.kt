package com.samant.airsend.data.repository

import com.samant.airsend.data.remote.bluetooth.BleManager
import com.samant.airsend.data.remote.wifi.WifiDirectManager
import com.samant.airsend.domain.model.ConnectionProtocol
import com.samant.airsend.domain.model.Device
import com.samant.airsend.domain.repository.DeviceDiscoveryRepository
import com.samant.airsend.nearby.NearbyConnectionsManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceDiscoveryRepositoryImpl @Inject constructor(
    private val nearbyConnectionsManager: NearbyConnectionsManager,
    private val wifiDirectManager: WifiDirectManager,
    private val bleManager: BleManager
) : DeviceDiscoveryRepository {

    override suspend fun startDiscovery() {
        // Start discovery with priority: Nearby > WiFi Direct > BLE
        try {
            nearbyConnectionsManager.startDiscovery()
        } catch (e: Exception) {
            // Fallback to WiFi Direct
            if (wifiDirectManager.isSupported()) {
                wifiDirectManager.registerReceiver()
                wifiDirectManager.startDiscovery().collect { }
            } else if (bleManager.isSupported()) {
                bleManager.startScan()
            }
        }
    }

    override suspend fun stopDiscovery() {
        try {
            nearbyConnectionsManager.stopDiscoveryAndAdvertising()
        } catch (e: Exception) {
            // Ignore
        }
        wifiDirectManager.stopDiscovery()
        bleManager.stopScan()
    }

    override fun getDiscoveredDevices(): Flow<List<Device>> {
        // Combine devices from all protocols and deduplicate by ID
        val nearbyFlow = nearbyConnectionsManager.discoveredEndpoints.map { endpoints ->
            endpoints.map { endpoint ->
                Device(
                    id = endpoint.endpointId,
                    name = endpoint.endpointName,
                    protocol = ConnectionProtocol.NEARBY,
                    signalStrength = 75 // Nearby doesn't provide RSSI
                )
            }
        }

        val wifiFlow = wifiDirectManager.discoveredDevices
        val bleFlow = bleManager.discoveredDevices

        return combine(nearbyFlow, wifiFlow, bleFlow) { nearby, wifi, ble ->
            // Merge and deduplicate by device ID (prefer Nearby > WiFi > BLE)
            val deviceMap = mutableMapOf<String, Device>()
            
            // Add in priority order
            nearby.forEach { device -> deviceMap[device.id] = device }
            wifi.forEach { device ->
                if (!deviceMap.containsKey(device.id)) {
                    deviceMap[device.id] = device
                }
            }
            ble.forEach { device ->
                if (!deviceMap.containsKey(device.id)) {
                    deviceMap[device.id] = device
                }
            }
            
            deviceMap.values.toList()
        }
    }

    override fun isProtocolAvailable(protocol: ConnectionProtocol): Boolean {
        return when (protocol) {
            ConnectionProtocol.NEARBY -> true // Always available if Play Services installed
            ConnectionProtocol.WIFI_DIRECT -> wifiDirectManager.isSupported()
            ConnectionProtocol.BLE -> bleManager.isSupported()
        }
    }

    override fun getBestProtocol(): ConnectionProtocol? {
        // Priority: Nearby > WiFi Direct > BLE
        return when {
            true -> ConnectionProtocol.NEARBY // Nearby is always preferred if available
            wifiDirectManager.isSupported() -> ConnectionProtocol.WIFI_DIRECT
            bleManager.isSupported() -> ConnectionProtocol.BLE
            else -> null
        }
    }

    override suspend fun requestConnection(device: Device): Result<Unit> {
        return when (device.protocol) {
            ConnectionProtocol.NEARBY -> {
                try {
                    nearbyConnectionsManager.requestConnection(device.id)
                    Result.success(Unit)
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            ConnectionProtocol.WIFI_DIRECT -> {
                // WiFi Direct connection logic would go here
                Result.failure(UnsupportedOperationException("WiFi Direct connection not yet implemented"))
            }
            ConnectionProtocol.BLE -> {
                // BLE connection logic would go here
                Result.failure(UnsupportedOperationException("BLE connection not yet implemented"))
            }
        }
    }

    override suspend fun acceptConnection(deviceId: String): Result<Unit> {
        // For now, only handle Nearby connections
        return try {
            nearbyConnectionsManager.acceptConnection(deviceId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
