package com.samant.airsend.data.repository

import com.samant.airsend.data.local.db.TransferHistoryDao
import com.samant.airsend.data.local.db.TransferHistoryEntity
import com.samant.airsend.domain.model.ConnectionProtocol
import com.samant.airsend.domain.model.FileItem
import com.samant.airsend.domain.model.Transfer
import com.samant.airsend.domain.model.TransferDirection
import com.samant.airsend.domain.model.TransferHistory
import com.samant.airsend.domain.model.TransferStatus
import com.samant.airsend.domain.repository.DeviceDiscoveryRepository
import com.samant.airsend.nearby.NearbyConnectionsManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.util.Date
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransferRepository @Inject constructor(
    private val nearbyConnectionsManager: NearbyConnectionsManager,
    private val deviceDiscoveryRepository: DeviceDiscoveryRepository,
    private val transferHistoryDao: TransferHistoryDao
) {
    /**
     * Send files to a device
     */
    fun sendFiles(
        files: List<FileItem>,
        deviceId: String,
        deviceName: String
    ): Flow<Transfer> = flow {
        val transferId = UUID.randomUUID().toString()
        var totalBytesTransferred = 0L
        val totalBytes = files.sumOf { it.size }

        emit(
            Transfer(
                id = transferId,
                files = files,
                deviceId = deviceId,
                deviceName = deviceName,
                direction = TransferDirection.SEND,
                status = TransferStatus.CONNECTING,
                progress = 0f,
                protocol = deviceDiscoveryRepository.getBestProtocol() ?: ConnectionProtocol.NEARBY
            )
        )

        try {
            // Connect to device
            deviceDiscoveryRepository.requestConnection(
                com.samant.airsend.domain.model.Device(
                    id = deviceId,
                    name = deviceName
                )
            ).getOrThrow()

            emit(
                Transfer(
                    id = transferId,
                    files = files,
                    deviceId = deviceId,
                    deviceName = deviceName,
                    direction = TransferDirection.SEND,
                    status = TransferStatus.TRANSFERRING,
                    progress = 0f,
                    protocol = deviceDiscoveryRepository.getBestProtocol() ?: ConnectionProtocol.NEARBY
                )
            )

            // Transfer files (simplified - in real implementation, chunk files)
            for ((index, file) in files.withIndex()) {
                // Read file content
                // TODO: Implement actual file reading and chunking
                val fileContent = ByteArray(0) // Placeholder

                // Send via Nearby Connections
                // For now, send as string representation
                nearbyConnectionsManager.sendContact(
                    "FILE:${file.name}:${file.size}",
                    deviceId
                )

                totalBytesTransferred += file.size
                val progress = (totalBytesTransferred.toFloat() / totalBytes.toFloat())

                emit(
                    Transfer(
                        id = transferId,
                        files = files,
                        deviceId = deviceId,
                        deviceName = deviceName,
                        direction = TransferDirection.SEND,
                        status = TransferStatus.TRANSFERRING,
                        progress = progress,
                        transferredBytes = totalBytesTransferred,
                        totalBytes = totalBytes,
                        speed = calculateSpeed(totalBytesTransferred, Date()),
                        protocol = deviceDiscoveryRepository.getBestProtocol() ?: ConnectionProtocol.NEARBY
                    )
                )
            }

            // Save to history
            saveTransferHistory(transferId, files, deviceId, deviceName, TransferDirection.SEND)

            emit(
                Transfer(
                    id = transferId,
                    files = files,
                    deviceId = deviceId,
                    deviceName = deviceName,
                    direction = TransferDirection.SEND,
                    status = TransferStatus.COMPLETED,
                    progress = 1f,
                    transferredBytes = totalBytes,
                    totalBytes = totalBytes,
                    endTime = Date(),
                    protocol = deviceDiscoveryRepository.getBestProtocol() ?: ConnectionProtocol.NEARBY
                )
            )
        } catch (e: Exception) {
            emit(
                Transfer(
                    id = transferId,
                    files = files,
                    deviceId = deviceId,
                    deviceName = deviceName,
                    direction = TransferDirection.SEND,
                    status = TransferStatus.FAILED,
                    progress = totalBytesTransferred.toFloat() / totalBytes.toFloat(),
                    errorMessage = e.message,
                    protocol = deviceDiscoveryRepository.getBestProtocol() ?: ConnectionProtocol.NEARBY
                )
            )
        }
    }

    /**
     * Get transfer history
     */
    fun getTransferHistory(): Flow<List<TransferHistory>> {
        return transferHistoryDao.getAllHistory().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    /**
     * Delete transfer history entry
     */
    suspend fun deleteTransferHistory(id: Long) {
        transferHistoryDao.deleteHistory(id)
    }

    /**
     * Clear all transfer history
     */
    suspend fun clearTransferHistory() {
        transferHistoryDao.clearAllHistory()
    }

    private suspend fun saveTransferHistory(
        transferId: String,
        files: List<FileItem>,
        deviceId: String,
        deviceName: String,
        direction: TransferDirection
    ) {
        val timestamp = Date()
        val protocol = deviceDiscoveryRepository.getBestProtocol() ?: ConnectionProtocol.NEARBY

        files.forEach { file ->
            val entity = TransferHistoryEntity(
                transferId = transferId,
                fileName = file.name,
                filePath = file.uri.toString(), // Store URI as path for now
                fileSize = file.size,
                mimeType = file.mimeType,
                deviceId = deviceId,
                deviceName = deviceName,
                direction = direction,
                status = TransferStatus.COMPLETED,
                timestamp = timestamp.time,
                protocol = protocol
            )
            transferHistoryDao.insertHistory(entity)
        }
    }

    private fun calculateSpeed(bytesTransferred: Long, startTime: Date): String {
        val elapsedSeconds = (Date().time - startTime.time) / 1000.0
        if (elapsedSeconds <= 0) return "0 B/s"

        val bytesPerSecond = bytesTransferred / elapsedSeconds
        val kbPerSecond = bytesPerSecond / 1024.0
        val mbPerSecond = kbPerSecond / 1024.0

        return when {
            mbPerSecond >= 1.0 -> String.format("%.2f MB/s", mbPerSecond)
            kbPerSecond >= 1.0 -> String.format("%.2f KB/s", kbPerSecond)
            else -> String.format("%.0f B/s", bytesPerSecond.toDouble())
        }
    }
}
