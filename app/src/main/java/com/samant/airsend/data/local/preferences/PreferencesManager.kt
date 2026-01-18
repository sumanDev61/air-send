package com.samant.airsend.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.samant.airsend.domain.model.ConnectionProtocol
import com.samant.airsend.domain.model.Settings
import com.samant.airsend.domain.model.VisibilityMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "airsend_preferences")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    companion object {
        private val KEY_DEVICE_NAME = stringPreferencesKey("device_name")
        private val KEY_DEVICE_AVATAR_URI = stringPreferencesKey("device_avatar_uri")
        private val KEY_VISIBILITY_MODE = stringPreferencesKey("visibility_mode")
        private val KEY_AUTO_ACCEPT_FROM_CONTACTS = booleanPreferencesKey("auto_accept_from_contacts")
        private val KEY_PREFERRED_PROTOCOL = stringPreferencesKey("preferred_protocol")
        private val KEY_SAVE_LOCATION = stringPreferencesKey("save_location")
        private val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val settings: Flow<Settings> = dataStore.data.map { preferences ->
        Settings(
            deviceName = preferences[KEY_DEVICE_NAME] ?: android.os.Build.MODEL ?: "Android Device",
            deviceAvatarUri = preferences[KEY_DEVICE_AVATAR_URI],
            visibilityMode = try {
                VisibilityMode.valueOf(preferences[KEY_VISIBILITY_MODE] ?: VisibilityMode.EVERYONE.name)
            } catch (e: Exception) {
                VisibilityMode.EVERYONE
            },
            autoAcceptFromContacts = preferences[KEY_AUTO_ACCEPT_FROM_CONTACTS] ?: false,
            preferredProtocol = preferences[KEY_PREFERRED_PROTOCOL]?.let {
                try {
                    ConnectionProtocol.valueOf(it)
                } catch (e: Exception) {
                    null
                }
            },
            saveLocation = preferences[KEY_SAVE_LOCATION] ?: "",
            notificationsEnabled = preferences[KEY_NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun updateDeviceName(name: String) {
        dataStore.edit { preferences ->
            preferences[KEY_DEVICE_NAME] = name
        }
    }

    suspend fun updateDeviceAvatarUri(uri: String?) {
        dataStore.edit { preferences ->
            if (uri != null) {
                preferences[KEY_DEVICE_AVATAR_URI] = uri
            } else {
                preferences.remove(KEY_DEVICE_AVATAR_URI)
            }
        }
    }

    suspend fun updateVisibilityMode(mode: VisibilityMode) {
        dataStore.edit { preferences ->
            preferences[KEY_VISIBILITY_MODE] = mode.name
        }
    }

    suspend fun updateAutoAcceptFromContacts(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_AUTO_ACCEPT_FROM_CONTACTS] = enabled
        }
    }

    suspend fun updatePreferredProtocol(protocol: ConnectionProtocol?) {
        dataStore.edit { preferences ->
            if (protocol != null) {
                preferences[KEY_PREFERRED_PROTOCOL] = protocol.name
            } else {
                preferences.remove(KEY_PREFERRED_PROTOCOL)
            }
        }
    }

    suspend fun updateSaveLocation(location: String) {
        dataStore.edit { preferences ->
            preferences[KEY_SAVE_LOCATION] = location
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_NOTIFICATIONS_ENABLED] = enabled
        }
    }
}
