package com.samant.airsend.settings

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val sharedPrefs: SharedPreferences
) : ViewModel() {

    data class ContactInfo(val name: String, val email: String, val phone: String) {
        fun toVCard(): String = """
            BEGIN:VCARD
            VERSION:3.0
            FN:$name
            EMAIL:$email
            TEL:$phone
            END:VCARD
        """.trimIndent()
    }

    private val _contact = MutableStateFlow(load())
    val contact: StateFlow<ContactInfo> = _contact.asStateFlow()

    fun update(name: String, email: String, phone: String) {
        val info = ContactInfo(name, email, phone)
        _contact.value = info
        viewModelScope.launch {
            sharedPrefs.edit()
                .putString(KEY_NAME, name)
                .putString(KEY_EMAIL, email)
                .putString(KEY_PHONE, phone)
                .putString(KEY_VCARD, info.toVCard())
                .apply()
        }
    }

    private fun load(): ContactInfo {
        val name = sharedPrefs.getString(KEY_NAME, "") ?: ""
        val email = sharedPrefs.getString(KEY_EMAIL, "") ?: ""
        val phone = sharedPrefs.getString(KEY_PHONE, "") ?: ""
        return ContactInfo(name, email, phone)
    }

    companion object {
        const val KEY_NAME = "settings_name"
        const val KEY_EMAIL = "settings_email"
        const val KEY_PHONE = "settings_phone"
        const val KEY_VCARD = "user_vcard"
    }
}


