package com.samant.airsend.contacts

import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.nearby.connection.Payload
import com.samant.airsend.nearby.NearbyConnectionsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ContactViewModel @Inject constructor(
    private val nearbyManager: NearbyConnectionsManager,
    private val sharedPrefs: SharedPreferences
) : ViewModel() {

    private val tag = "ContactViewModel"

    // Models
    data class DiscoveredEndpoint(val name: String, val endpointId: String)
    enum class ConnectionStatus { Disconnected, Connecting, Connected, Error }
    data class Contact(val name: String?, val email: String?, val phone: String?)

    // Exposed state
    val nearbyDevices: StateFlow<List<DiscoveredEndpoint>> =
        nearbyManager.discoveredEndpoints
            .map { list -> list.map { DiscoveredEndpoint(it.endpointName, it.endpointId) } }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _connectionState = MutableStateFlow(ConnectionStatus.Disconnected)
    val connectionState: StateFlow<ConnectionStatus> = _connectionState.asStateFlow()

    private val _receivedContact = MutableStateFlow<Contact?>(null)
    val receivedContact: StateFlow<Contact?> = _receivedContact.asStateFlow()

    // Simple snackbar message bus for UI
    val snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        // Listen for vCards emitted by manager
        viewModelScope.launch {
            nearbyManager.receivedVCards
                .catch { e -> Log.e(tag, "Error receiving vCard", e) }
                .collect { vcf ->
                    _receivedContact.value = parseVCard(vcf)
                }
        }
    }

    fun startSharingContact(vCard: String) {
        viewModelScope.launch {
            try {
                // Persist user's vCard for fallback
                sharedPrefs.edit().putString(KEY_VCARD, vCard).apply()

                val userName = android.os.Build.MODEL ?: "Android"
                _connectionState.value = ConnectionStatus.Disconnected

                // Start advertising and discovery in parallel
                launch { nearbyManager.startAdvertising(userName) }
                launch { nearbyManager.startDiscovery() }

                snackbarMessages.tryEmit("Nearby started")
            } catch (ex: Exception) {
                Log.e(tag, "Failed to start sharing", ex)
                _connectionState.value = ConnectionStatus.Error
                snackbarMessages.tryEmit(humanizeError(ex))
            }
        }
    }

    fun connectToDevice(endpointId: String) {
        viewModelScope.launch {
            _connectionState.value = ConnectionStatus.Connecting
            try {
                nearbyManager.requestConnection(endpointId)
                _connectionState.value = ConnectionStatus.Connected // will be corrected if fail callback fires
            } catch (ex: Exception) {
                Log.e(tag, "Request connection failed", ex)
                _connectionState.value = ConnectionStatus.Error
                snackbarMessages.tryEmit(humanizeError(ex))
            }
        }
    }

    fun acceptConnection(endpointId: String) {
        viewModelScope.launch {
            try {
                nearbyManager.acceptConnection(endpointId)
                _connectionState.value = ConnectionStatus.Connected
            } catch (ex: Exception) {
                Log.e(tag, "Accept connection failed", ex)
                _connectionState.value = ConnectionStatus.Error
                snackbarMessages.tryEmit(humanizeError(ex))
            }
        }
    }

    fun sendContact(vCard: String, endpointId: String) {
        viewModelScope.launch {
            try {
                nearbyManager.sendContact(vCard, endpointId)
                snackbarMessages.tryEmit("Contact sent")
            } catch (ex: Exception) {
                Log.e(tag, "Send contact failed", ex)
                snackbarMessages.tryEmit(humanizeError(ex))
            }
        }
    }

    fun parseReceivedContact(payload: Payload) {
        viewModelScope.launch {
            try {
                if (payload.type == Payload.Type.BYTES) {
                    val bytes = payload.asBytes()
                    if (bytes != null) {
                        val vcf = bytes.toString(Charsets.UTF_8)
                        _receivedContact.value = parseVCard(vcf)
                        return@launch
                    }
                }
                snackbarMessages.tryEmit("Unsupported payload")
            } catch (ex: Exception) {
                Log.e(tag, "Parse payload failed", ex)
                snackbarMessages.tryEmit("Failed to parse contact")
            }
        }
    }

    private fun parseVCard(vcf: String): Contact {
        fun line(prefix: String): String? = vcf.lineSequence().firstOrNull { it.startsWith(prefix, true) }?.substringAfter(":")?.trim()
        val name = line("FN:") ?: line("N:")
        val email = line("EMAIL:") ?: vcf.lineSequence().firstOrNull { it.startsWith("EMAIL;", true) }?.substringAfter(":")?.trim()
        val phone = line("TEL:") ?: vcf.lineSequence().firstOrNull { it.startsWith("TEL;", true) }?.substringAfter(":")?.trim()
        return Contact(name, email, phone)
    }

    private fun humanizeError(ex: Exception): String {
        return when (ex) {
            is ApiException -> "Nearby error: ${ex.statusCode}"
            else -> ex.message ?: "Operation failed"
        }
    }

    companion object {
        private const val KEY_VCARD = "user_vcard"
    }
}


