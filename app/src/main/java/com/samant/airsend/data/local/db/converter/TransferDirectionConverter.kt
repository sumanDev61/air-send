package com.samant.airsend.data.local.db.converter

import androidx.room.TypeConverter
import com.samant.airsend.domain.model.TransferDirection

class TransferDirectionConverter {
    @TypeConverter
    fun fromDirection(direction: TransferDirection): String {
        return direction.name
    }

    @TypeConverter
    fun toDirection(direction: String): TransferDirection {
        return TransferDirection.valueOf(direction)
    }
}
