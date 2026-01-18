package com.samant.airsend.domain.model

/**
 * Represents a discovered nearby device
 */
data class Device(
    val id: String, // Unique identifier (endpointId, MAC address, etc.)
    val name: String, // Display name
    val avatarUri: String? = null, // User avatar or device icon URI
    val signalStrength: Int = 0, // Signal strength 0-100
    val protocol: ConnectionProtocol = ConnectionProtocol.NEARBY, // Connection method
    val isTrusted: Boolean = false, // Whether device is in trusted list
    val isConnected: Boolean = false, // Current connection status
    val connectionStatus: DeviceConnectionStatus = DeviceConnectionStatus.IDLE
)

enum class ConnectionProtocol {
    NEARBY, // Google Nearby Connections
    WIFI_DIRECT, // WiFi Direct
    BLE // Bluetooth Low Energy
}

enum class DeviceConnectionStatus {
    IDLE,
    DISCOVERING,
    CONNECTING,
    CONNECTED,
    TRANSFERRING,
    ERROR
}
