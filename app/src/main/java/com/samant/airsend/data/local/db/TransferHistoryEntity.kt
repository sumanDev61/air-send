package com.samant.airsend.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.samant.airsend.domain.model.ConnectionProtocol
import com.samant.airsend.domain.model.TransferDirection
import com.samant.airsend.domain.model.TransferStatus
import java.util.Date

@Entity(tableName = "transfer_history")
data class TransferHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val transferId: String,
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val mimeType: String?,
    val deviceId: String,
    val deviceName: String,
    val direction: TransferDirection,
    val status: TransferStatus,
    val timestamp: Long, // Stored as timestamp in milliseconds
    val protocol: ConnectionProtocol
) {
    fun toDomain(): com.samant.airsend.domain.model.TransferHistory {
        return com.samant.airsend.domain.model.TransferHistory(
            id = id,
            transferId = transferId,
            fileName = fileName,
            filePath = filePath,
            fileSize = fileSize,
            mimeType = mimeType,
            deviceId = deviceId,
            deviceName = deviceName,
            direction = direction,
            status = status,
            timestamp = Date(timestamp),
            protocol = protocol
        )
    }

    companion object {
        fun fromDomain(domain: com.samant.airsend.domain.model.TransferHistory): TransferHistoryEntity {
            return TransferHistoryEntity(
                id = domain.id,
                transferId = domain.transferId,
                fileName = domain.fileName,
                filePath = domain.filePath,
                fileSize = domain.fileSize,
                mimeType = domain.mimeType,
                deviceId = domain.deviceId,
                deviceName = domain.deviceName,
                direction = domain.direction,
                status = domain.status,
                timestamp = domain.timestamp.time,
                protocol = domain.protocol
            )
        }
    }
}
