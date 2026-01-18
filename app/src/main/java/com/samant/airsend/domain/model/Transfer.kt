package com.samant.airsend.domain.model

import java.util.Date

/**
 * Represents a file transfer operation
 */
data class Transfer(
    val id: String, // Unique transfer ID
    val files: List<FileItem>,
    val deviceId: String, // Target device ID
    val deviceName: String, // Target device name
    val direction: TransferDirection,
    val status: TransferStatus,
    val progress: Float = 0f, // 0.0 to 1.0
    val transferredBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speed: String = "", // Human-readable speed (e.g., "5.2 MB/s")
    val startTime: Date = Date(),
    val endTime: Date? = null,
    val errorMessage: String? = null,
    val protocol: ConnectionProtocol = ConnectionProtocol.NEARBY
)

enum class TransferDirection {
    SEND,
    RECEIVE
}

enum class TransferStatus {
    IDLE,
    DISCOVERING,
    CONNECTING,
    TRANSFERRING,
    COMPLETED,
    FAILED,
    CANCELLED,
    PAUSED
}
