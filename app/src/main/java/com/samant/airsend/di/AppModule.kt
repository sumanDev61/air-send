package com.samant.airsend.di

import android.content.Context
import android.content.SharedPreferences
import android.preference.PreferenceManager
import androidx.room.Room
import com.samant.airsend.data.local.db.AirSendDatabase
import com.samant.airsend.data.local.preferences.PreferencesManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideSharedPreferences(@ApplicationContext context: Context): SharedPreferences {
        return PreferenceManager.getDefaultSharedPreferences(context)
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AirSendDatabase {
        return Room.databaseBuilder(
            context,
            AirSendDatabase::class.java,
            "airsend_database"
        ).build()
    }

    @Provides
    @Singleton
    fun provideTransferHistoryDao(database: AirSendDatabase): com.samant.airsend.data.local.db.TransferHistoryDao {
        return database.transferHistoryDao()
    }

    @Provides
    @Singleton
    fun providePreferencesManager(@ApplicationContext context: Context): PreferencesManager {
        return PreferencesManager(context)
    }

    @Provides
    @Singleton
    fun provideDeviceDiscoveryRepository(
        nearbyConnectionsManager: com.samant.airsend.nearby.NearbyConnectionsManager,
        wifiDirectManager: com.samant.airsend.data.remote.wifi.WifiDirectManager,
        bleManager: com.samant.airsend.data.remote.bluetooth.BleManager
    ): com.samant.airsend.domain.repository.DeviceDiscoveryRepository {
        return com.samant.airsend.data.repository.DeviceDiscoveryRepositoryImpl(
            nearbyConnectionsManager,
            wifiDirectManager,
            bleManager
        )
    }
}


