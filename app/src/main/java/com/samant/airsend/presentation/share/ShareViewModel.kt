package com.samant.airsend.presentation.share

import androidx.lifecycle.viewModelScope
import com.samant.airsend.domain.model.Device
import com.samant.airsend.domain.model.FileItem
import com.samant.airsend.domain.repository.DeviceDiscoveryRepository
import com.samant.airsend.presentation.base.BaseViewModel
import com.samant.airsend.presentation.base.MviEffect
import com.samant.airsend.presentation.base.MviIntent
import com.samant.airsend.presentation.base.MviState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShareState(
    val files: List<FileItem> = emptyList(),
    val discoveredDevices: List<Device> = emptyList(),
    val isDiscovering: Boolean = false,
    val selectedDevice: Device? = null,
    val isTransferring: Boolean = false,
    val transferProgress: Float = 0f,
    val errorMessage: String? = null
) : MviState

sealed interface ShareIntent : MviIntent {
    data class SetFiles(val files: List<FileItem>) : ShareIntent
    object StartDiscovery : ShareIntent
    object StopDiscovery : ShareIntent
    data class SelectDevice(val device: Device) : ShareIntent
    object StartTransfer : ShareIntent
    object CancelTransfer : ShareIntent
    object DismissError : ShareIntent
}

sealed interface ShareEffect : MviEffect {
    object DismissSheet : ShareEffect
    data class ShowToast(val message: String) : ShareEffect
    data class ShowError(val message: String) : ShareEffect
}

@HiltViewModel
class ShareViewModel @Inject constructor(
    private val deviceDiscoveryRepository: DeviceDiscoveryRepository
) : BaseViewModel<ShareState, ShareIntent, ShareEffect>() {

    override fun createInitialState(): ShareState = ShareState()

    init {
        observeDiscoveredDevices()
    }

    override fun handleIntent(intent: ShareIntent) {
        when (intent) {
            is ShareIntent.SetFiles -> setFiles(intent.files)
            is ShareIntent.StartDiscovery -> startDiscovery()
            is ShareIntent.StopDiscovery -> stopDiscovery()
            is ShareIntent.SelectDevice -> selectDevice(intent.device)
            is ShareIntent.StartTransfer -> startTransfer()
            is ShareIntent.CancelTransfer -> cancelTransfer()
            is ShareIntent.DismissError -> dismissError()
        }
    }

    private fun setFiles(files: List<FileItem>) {
        setState { copy(files = files) }
    }

    private fun startDiscovery() {
        viewModelScope.launch {
            setState { copy(isDiscovering = true, errorMessage = null) }
            try {
                deviceDiscoveryRepository.startDiscovery()
            } catch (e: Exception) {
                setState { copy(isDiscovering = false, errorMessage = e.message) }
                setEffect(ShareEffect.ShowError("Failed to start discovery: ${e.message}"))
            }
        }
    }

    private fun stopDiscovery() {
        viewModelScope.launch {
            deviceDiscoveryRepository.stopDiscovery()
            setState { copy(isDiscovering = false) }
        }
    }

    private fun selectDevice(device: Device) {
        setState { copy(selectedDevice = device) }
    }

    private fun startTransfer() {
        val selectedDevice = currentState.selectedDevice
        val files = currentState.files

        if (selectedDevice == null) {
            setEffect(ShareEffect.ShowError("Please select a device"))
            return
        }

        if (files.isEmpty()) {
            setEffect(ShareEffect.ShowError("No files selected"))
            return
        }

        viewModelScope.launch {
            setState { copy(isTransferring = true, transferProgress = 0f) }
            
            try {
                // TODO: Implement actual file transfer
                // For now, simulate transfer
                kotlinx.coroutines.delay(2000)
                setState { 
                    copy(
                        isTransferring = false, 
                        transferProgress = 1f
                    ) 
                }
                setEffect(ShareEffect.ShowToast("Transfer completed"))
                setEffect(ShareEffect.DismissSheet)
            } catch (e: Exception) {
                setState { 
                    copy(
                        isTransferring = false, 
                        errorMessage = e.message
                    ) 
                }
                setEffect(ShareEffect.ShowError("Transfer failed: ${e.message}"))
            }
        }
    }

    private fun cancelTransfer() {
        setState { copy(isTransferring = false, transferProgress = 0f) }
    }

    private fun dismissError() {
        setState { copy(errorMessage = null) }
    }

    private fun observeDiscoveredDevices() {
        deviceDiscoveryRepository.getDiscoveredDevices()
            .onEach { devices ->
                setState { copy(discoveredDevices = devices) }
            }
            .launchIn(viewModelScope)
    }
}
