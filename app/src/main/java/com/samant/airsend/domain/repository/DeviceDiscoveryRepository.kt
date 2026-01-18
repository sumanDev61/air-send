package com.samant.airsend.domain.repository

import com.samant.airsend.domain.model.Device
import com.samant.airsend.domain.model.ConnectionProtocol
import kotlinx.coroutines.flow.Flow

interface DeviceDiscoveryRepository {
    /**
     * Start discovering devices using the best available protocol
     */
    suspend fun startDiscovery()

    /**
     * Stop discovering devices
     */
    suspend fun stopDiscovery()

    /**
     * Get flow of discovered devices (automatically merges from all protocols)
     */
    fun getDiscoveredDevices(): Flow<List<Device>>

    /**
     * Check if a specific protocol is available
     */
    fun isProtocolAvailable(protocol: ConnectionProtocol): Boolean

    /**
     * Get the best available protocol for current conditions
     */
    fun getBestProtocol(): ConnectionProtocol?

    /**
     * Request connection to a device
     */
    suspend fun requestConnection(device: Device): Result<Unit>

    /**
     * Accept incoming connection
     */
    suspend fun acceptConnection(deviceId: String): Result<Unit>
}
