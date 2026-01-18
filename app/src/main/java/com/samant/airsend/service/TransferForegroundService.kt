package com.samant.airsend.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.samant.airsend.MainActivity
import com.samant.airsend.R
import com.samant.airsend.domain.model.Transfer
import com.samant.airsend.domain.model.TransferStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.LifecycleService

/**
 * Foreground service for handling file transfers
 * Displays persistent notification with transfer progress
 */
@AndroidEntryPoint
class TransferForegroundService : LifecycleService() {

    // Note: TransferRepository will be injected via Hilt when needed
    // For now, we'll use a simpler approach

    private val binder = LocalBinder()
    private val notificationManager: NotificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private val _currentTransfer = MutableStateFlow<Transfer?>(null)
    val currentTransfer: StateFlow<Transfer?> = _currentTransfer.asStateFlow()

    inner class LocalBinder : Binder() {
        fun getService(): TransferForegroundService = this@TransferForegroundService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_TRANSFER -> {
                // Get file URIs and metadata from intent
                val fileUris = intent.getStringArrayListExtra(EXTRA_FILE_URIS) ?: emptyList()
                val fileNames = intent.getStringArrayListExtra(EXTRA_FILE_NAMES) ?: emptyList()
                val fileSizes = intent.getLongArrayExtra(EXTRA_FILE_SIZES) ?: longArrayOf()
                val deviceId = intent.getStringExtra(EXTRA_DEVICE_ID) ?: return START_NOT_STICKY
                val deviceName = intent.getStringExtra(EXTRA_DEVICE_NAME) ?: "Unknown Device"

                if (fileUris.isNotEmpty()) {
                    val files = fileUris.mapIndexed { index, uri ->
                        com.samant.airsend.domain.model.FileItem(
                            uri = android.net.Uri.parse(uri),
                            name = fileNames.getOrElse(index) { "Unknown" },
                            size = fileSizes.getOrElse(index) { 0L }
                        )
                    }
                    startTransfer(files, deviceId, deviceName)
                }
            }
            ACTION_CANCEL_TRANSFER -> {
                cancelTransfer()
            }
        }

        return START_STICKY
    }

    private fun startTransfer(
        files: List<com.samant.airsend.domain.model.FileItem>,
        deviceId: String,
        deviceName: String
    ) {
        startForeground(NOTIFICATION_ID, createNotification(
            "Preparing transfer...",
            "Preparing to send ${files.size} file(s) to $deviceName",
            0f
        ))

        // Start transfer in background
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            // TODO: Actually start the transfer using TransferRepository
            // For now, simulate transfer progress
            simulateTransfer(files, deviceId, deviceName)
        }
    }

    private fun cancelTransfer() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private suspend fun simulateTransfer(
        files: List<com.samant.airsend.domain.model.FileItem>,
        deviceId: String,
        deviceName: String
    ) {
        val transferId = java.util.UUID.randomUUID().toString()
        val totalBytes = files.sumOf { it.size }
        var transferredBytes = 0L

        val initialTransfer = TransferModel(
            id = transferId,
            files = files,
            deviceId = deviceId,
            deviceName = deviceName,
            direction = com.samant.airsend.domain.model.TransferDirection.SEND,
            status = TransferStatus.CONNECTING,
            progress = 0f
        )
        _currentTransfer.value = initialTransfer
        updateNotification(initialTransfer)

        kotlinx.coroutines.delay(1000)

        // Simulate transfer
        for (file in files) {
            val transfer = TransferModel(
                id = transferId,
                files = files,
                deviceId = deviceId,
                deviceName = deviceName,
                direction = com.samant.airsend.domain.model.TransferDirection.SEND,
                status = TransferStatus.TRANSFERRING,
                progress = transferredBytes.toFloat() / totalBytes.toFloat(),
                transferredBytes = transferredBytes,
                totalBytes = totalBytes
            )
            _currentTransfer.value = transfer
            updateNotification(transfer)

            transferredBytes += file.size
            kotlinx.coroutines.delay(500) // Simulate file transfer time
        }

        val completedTransfer = TransferModel(
            id = transferId,
            files = files,
            deviceId = deviceId,
            deviceName = deviceName,
            direction = com.samant.airsend.domain.model.TransferDirection.SEND,
            status = TransferStatus.COMPLETED,
            progress = 1f,
            transferredBytes = totalBytes,
            totalBytes = totalBytes,
            endTime = java.util.Date()
        )
        _currentTransfer.value = completedTransfer
        updateNotification(completedTransfer)

        // Stop service after a delay
        kotlinx.coroutines.delay(2000)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification(transfer: Transfer) {
        val notification = createNotification(
            getNotificationTitle(transfer),
            getNotificationText(transfer),
            transfer.progress,
            transfer.status
        )
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotification(
        title: String,
        text: String,
        progress: Float,
        status: TransferStatus = TransferStatus.TRANSFERRING
    ): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val cancelIntent = Intent(this, TransferForegroundService::class.java).apply {
            action = ACTION_CANCEL_TRANSFER
        }
        val cancelPendingIntent = PendingIntent.getService(
            this, 0, cancelIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(status == TransferStatus.TRANSFERRING || status == TransferStatus.CONNECTING)
            .setProgress(100, (progress * 100).toInt(), progress == 0f)
            .addAction(
                R.drawable.ic_launcher_foreground,
                "Cancel",
                cancelPendingIntent
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
    }

    private fun getNotificationTitle(transfer: Transfer): String {
        return when (transfer.status) {
            TransferStatus.CONNECTING -> "Connecting..."
            TransferStatus.TRANSFERRING -> "Sending to ${transfer.deviceName}"
            TransferStatus.COMPLETED -> "Transfer completed"
            TransferStatus.FAILED -> "Transfer failed"
            TransferStatus.CANCELLED -> "Transfer cancelled"
            else -> "AirSend Transfer"
        }
    }

    private fun getNotificationText(transfer: Transfer): String {
        return when (transfer.status) {
            TransferStatus.CONNECTING -> "Connecting to ${transfer.deviceName}..."
            TransferStatus.TRANSFERRING -> {
                val percent = (transfer.progress * 100).toInt()
                "${transfer.files.size} file(s) • $percent% • ${transfer.speed}"
            }
            TransferStatus.COMPLETED -> "Successfully sent ${transfer.files.size} file(s)"
            TransferStatus.FAILED -> transfer.errorMessage ?: "Transfer failed"
            TransferStatus.CANCELLED -> "Transfer was cancelled"
            else -> "${transfer.files.size} file(s) to ${transfer.deviceName}"
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESCRIPTION
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "airsend_transfer_channel"
        private const val CHANNEL_NAME = "File Transfers"
        private const val CHANNEL_DESCRIPTION = "Notifications for file transfer progress"
        private const val NOTIFICATION_ID = 1

        const val ACTION_START_TRANSFER = "com.samant.airsend.START_TRANSFER"
        const val ACTION_CANCEL_TRANSFER = "com.samant.airsend.CANCEL_TRANSFER"

        const val EXTRA_FILE_URIS = "extra_file_uris"
        const val EXTRA_FILE_NAMES = "extra_file_names"
        const val EXTRA_FILE_SIZES = "extra_file_sizes"
        const val EXTRA_DEVICE_ID = "extra_device_id"
        const val EXTRA_DEVICE_NAME = "extra_device_name"

        fun createStartIntent(
            context: Context,
            files: List<com.samant.airsend.domain.model.FileItem>,
            deviceId: String,
            deviceName: String
        ): Intent {
            return Intent(context, TransferForegroundService::class.java).apply {
                action = ACTION_START_TRANSFER
                putStringArrayListExtra(EXTRA_FILE_URIS, ArrayList(files.map { it.uri.toString() }))
                putStringArrayListExtra(EXTRA_FILE_NAMES, ArrayList(files.map { it.name }))
                putLongArrayExtra(EXTRA_FILE_SIZES, files.map { it.size }.toLongArray())
                putExtra(EXTRA_DEVICE_ID, deviceId)
                putExtra(EXTRA_DEVICE_NAME, deviceName)
            }
        }
    }
}

// Import for launch
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
