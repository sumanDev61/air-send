package com.samant.airsend.domain.model

import java.util.Date

/**
 * Transfer history entry stored in database
 */
data class TransferHistory(
    val id: Long = 0,
    val transferId: String,
    val fileName: String,
    val filePath: String, // Path where file is stored
    val fileSize: Long,
    val mimeType: String?,
    val deviceId: String,
    val deviceName: String,
    val direction: TransferDirection,
    val status: TransferStatus,
    val timestamp: Date,
    val protocol: ConnectionProtocol
)
