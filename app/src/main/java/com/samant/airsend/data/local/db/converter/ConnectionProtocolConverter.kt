package com.samant.airsend.data.local.db.converter

import androidx.room.TypeConverter
import com.samant.airsend.domain.model.ConnectionProtocol

class ConnectionProtocolConverter {
    @TypeConverter
    fun fromProtocol(protocol: ConnectionProtocol): String {
        return protocol.name
    }

    @TypeConverter
    fun toProtocol(protocol: String): ConnectionProtocol {
        return ConnectionProtocol.valueOf(protocol)
    }
}
