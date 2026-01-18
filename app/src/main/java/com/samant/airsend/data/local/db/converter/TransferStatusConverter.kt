package com.samant.airsend.data.local.db.converter

import androidx.room.TypeConverter
import com.samant.airsend.domain.model.TransferStatus

class TransferStatusConverter {
    @TypeConverter
    fun fromStatus(status: TransferStatus): String {
        return status.name
    }

    @TypeConverter
    fun toStatus(status: String): TransferStatus {
        return TransferStatus.valueOf(status)
    }
}
