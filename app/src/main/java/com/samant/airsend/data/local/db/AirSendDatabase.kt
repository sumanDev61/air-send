package com.samant.airsend.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.samant.airsend.data.local.db.converter.ConnectionProtocolConverter
import com.samant.airsend.data.local.db.converter.TransferDirectionConverter
import com.samant.airsend.data.local.db.converter.TransferStatusConverter

@Database(
    entities = [TransferHistoryEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(
    ConnectionProtocolConverter::class,
    TransferDirectionConverter::class,
    TransferStatusConverter::class
)
abstract class AirSendDatabase : RoomDatabase() {
    abstract fun transferHistoryDao(): TransferHistoryDao
}
