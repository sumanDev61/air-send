package com.samant.airsend.data.remote.bluetooth

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.util.Log
import com.samant.airsend.domain.model.ConnectionProtocol
import com.samant.airsend.domain.model.Device
import com.samant.airsend.domain.model.DeviceConnectionStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BleManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val tag = "BleManager"
    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val bluetoothLeScanner: BluetoothLeScanner? = bluetoothAdapter?.bluetoothLeScanner

    private val _discoveredDevices = MutableStateFlow<List<Device>>(emptyList())
    val discoveredDevices: StateFlow<List<Device>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val discoveredDevicesMap = mutableMapOf<String, Device>()

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val rssi = result.rssi

            val airSendDevice = Device(
                id = device.address,
                name = device.name ?: "Unknown Device",
                protocol = ConnectionProtocol.BLE,
                signalStrength = getSignalStrength(rssi),
                connectionStatus = DeviceConnectionStatus.IDLE
            )

            discoveredDevicesMap[device.address] = airSendDevice
            _discoveredDevices.value = discoveredDevicesMap.values.toList()

            Log.d(tag, "Device found: ${device.name} (${device.address}), RSSI: $rssi")
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>?) {
            results?.forEach { result ->
                onScanResult(0, result) // callbackType is not critical for batch results
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(tag, "BLE scan failed with error: $errorCode")
            _isScanning.value = false
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            Log.d(tag, "GATT connection state changed: status=$status, newState=$newState")
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            Log.d(tag, "GATT services discovered: status=$status")
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?,
            status: Int
        ) {
            Log.d(tag, "Characteristic read: status=$status")
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?,
            status: Int
        ) {
            Log.d(tag, "Characteristic write: status=$status")
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt?,
            descriptor: BluetoothGattDescriptor?,
            status: Int
        ) {
            Log.d(tag, "Descriptor write: status=$status")
        }
    }

    fun startScan(): Boolean {
        if (bluetoothLeScanner == null || !isSupported()) {
            Log.e(tag, "BLE scanning not supported")
            return false
        }

        if (_isScanning.value) {
            Log.w(tag, "Scan already in progress")
            return false
        }

        discoveredDevicesMap.clear()
        _discoveredDevices.value = emptyList()

        val scanFilters = listOf<ScanFilter>() // Empty for now - can filter by service UUID
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            bluetoothLeScanner.startScan(scanFilters, scanSettings, scanCallback)
            _isScanning.value = true
            Log.d(tag, "BLE scan started")
            return true
        } catch (e: SecurityException) {
            Log.e(tag, "BLE scan permission denied", e)
            return false
        } catch (e: Exception) {
            Log.e(tag, "Failed to start BLE scan", e)
            return false
        }
    }

    fun stopScan() {
        if (!_isScanning.value) return

        try {
            bluetoothLeScanner?.stopScan(scanCallback)
            _isScanning.value = false
            Log.d(tag, "BLE scan stopped")
        } catch (e: Exception) {
            Log.e(tag, "Error stopping BLE scan", e)
        }
    }

    fun isSupported(): Boolean {
        return bluetoothAdapter != null && bluetoothAdapter.isEnabled && bluetoothLeScanner != null
    }

    private fun getSignalStrength(rssi: Int): Int {
        // Convert RSSI (-100 to -30) to 0-100 scale
        return when {
            rssi >= -50 -> 100
            rssi >= -60 -> 80
            rssi >= -70 -> 60
            rssi >= -80 -> 40
            rssi >= -90 -> 20
            else -> 10
        }
    }
}
