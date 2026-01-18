package com.samant.airsend.presentation.share

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.samant.airsend.domain.model.Device
import com.samant.airsend.domain.model.FileItem
import com.samant.airsend.ui.theme.DarkSurface
import com.samant.airsend.ui.theme.LightSurface
import com.samant.airsend.util.HapticFeedback
import kotlinx.coroutines.flow.collect

@Composable
fun ShareScreen(
    files: List<FileItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShareViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val effect = viewModel.effect

    // Initialize files and start discovery
    LaunchedEffect(files) {
        viewModel.handleIntent(ShareIntent.SetFiles(files))
        viewModel.handleIntent(ShareIntent.StartDiscovery)
    }

    // Handle effects
    LaunchedEffect(effect) {
        effect.collect { effect ->
            when (effect) {
                is ShareEffect.DismissSheet -> onDismiss()
                is ShareEffect.ShowToast -> {
                    // TODO: Show toast
                }
                is ShareEffect.ShowError -> {
                    // TODO: Show error
                }
            }
        }
    }

    // Clean up on dismiss
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            viewModel.handleIntent(ShareIntent.StopDiscovery)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Blur background
        BlurBackground()

        // Bottom sheet
        ShareBottomSheet(
            state = state,
            onDismiss = onDismiss,
            onDeviceClick = { device ->
                HapticFeedback.selection(LocalContext.current)
                viewModel.handleIntent(ShareIntent.SelectDevice(device))
            },
            onTransferClick = {
                HapticFeedback.mediumImpact(LocalContext.current)
                viewModel.handleIntent(ShareIntent.StartTransfer)
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun BlurBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.2f),
                        Color.Black.copy(alpha = 0.4f)
                    )
                )
            )
            .blur(40.dp)
    )
}

@Composable
private fun ShareBottomSheet(
    state: ShareState,
    onDismiss: () -> Unit,
    onDeviceClick: (Device) -> Unit,
    onTransferClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val sheetHeight = with(LocalDensity.current) { 600.dp.toPx() }
    
    val animatedAlpha by animateFloatAsState(
        targetValue = if (dragOffset == 0f) 1f else (1f - (dragOffset / sheetHeight).coerceIn(0f, 1f)),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sheet_alpha"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(600.dp)
            .alpha(animatedAlpha)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        if (dragAmount.y > 0) {
                            dragOffset += dragAmount.y
                        }
                    },
                    onDragEnd = {
                        if (dragOffset > sheetHeight * 0.3f) {
                            onDismiss()
                        } else {
                            dragOffset = 0f
                        }
                    }
                )
            },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSystemInDarkTheme()) DarkSurface else LightSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header
            ShareHeader(
                onDismiss = onDismiss,
                onSettingsClick = { /* TODO */ }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // File Preview
            if (state.files.isNotEmpty()) {
                FilePreviewSection(files = state.files)
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Title
            Text(
                text = "Tap to Share",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Device Grid
            DeviceDiscoveryGrid(
                devices = state.discoveredDevices,
                selectedDevice = state.selectedDevice,
                onDeviceClick = onDeviceClick,
                isLoading = state.isDiscovering
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Transfer button
            if (state.selectedDevice != null) {
                androidx.compose.material3.Button(
                    onClick = onTransferClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isTransferring
                ) {
                    Text(
                        text = if (state.isTransferring) "Transferring..." else "Send to ${state.selectedDevice.name}"
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareHeader(
    onDismiss: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
        }

        Spacer(modifier = Modifier.weight(1f))

        IconButton(onClick = onSettingsClick) {
            Icon(Icons.Default.Settings, contentDescription = "Settings")
        }
    }
}

@Composable
private fun FilePreviewSection(files: List<FileItem>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // File icon/thumbnail placeholder
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = files.size.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "${files.size} file${if (files.size > 1) "s" else ""}",
                    style = MaterialTheme.typography.titleMedium
                )
                val totalSize = files.sumOf { it.size }
                Text(
                    text = formatFileSize(totalSize),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DeviceDiscoveryGrid(
    devices: List<Device>,
    selectedDevice: Device?,
    onDeviceClick: (Device) -> Unit,
    isLoading: Boolean
) {
    if (isLoading && devices.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Searching for devices...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    if (devices.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No devices found",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(devices) { device ->
            DeviceAvatar(
                device = device,
                isSelected = selectedDevice?.id == device.id,
                onClick = { onDeviceClick(device) }
            )
        }
    }
}

@Composable
private fun DeviceAvatar(
    device: Device,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // Device icon or avatar
            Text(
                text = device.name.take(1).uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = device.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0

    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.2f MB", mb)
        kb >= 1.0 -> String.format("%.2f KB", kb)
        else -> "$bytes B"
    }
}
