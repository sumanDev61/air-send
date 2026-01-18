package com.samant.airsend.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.samant.airsend.R
import com.samant.airsend.ui.theme.AirSendTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * ViewModel contract the UI relies on. The concrete ContactViewModel will be provided in next step.
 */
interface ContactViewModel {
    val nearbyDevices: StateFlow<List<DeviceItem>>
    val incomingRequest: StateFlow<ConnectionRequest?>
    val receivedVCard: StateFlow<String?>
    val myVCard: StateFlow<String?>

    fun startNearby(userName: String)
    fun requestConnection(endpointId: String)
    fun acceptConnection(endpointId: String)
    fun declineConnection(endpointId: String)
}

data class DeviceItem(
    val name: String,
    val endpointId: String
)

data class ConnectionRequest(
    val endpointId: String,
    val endpointName: String
)

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: ContactViewModel = hiltViewModel(),
    @SuppressLint("ContextCastToActivity") windowSizeClass: WindowSizeClass? = runCatching {
        val activity = LocalContext.current as Activity
        calculateWindowSizeClass(activity)
    }.getOrNull()
) {
    val context = LocalContext.current

    val devices by viewModel.nearbyDevices.collectAsState()
    val incoming by viewModel.incomingRequest.collectAsState()
    val receivedVCard by viewModel.receivedVCard.collectAsState()
    val myVCard by viewModel.myVCard.collectAsState()

    val shareLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // No-op; chooser result is not critical
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(text = "AirSend", modifier = Modifier.semantics { heading() }) })
        },
        modifier = modifier.fillMaxSize().navigationBarsPadding()
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()

        // Simple adaptive layout: if width is expanded, place list and details side by side.
        val isExpanded = windowSizeClass?.widthSizeClass?.toString()?.contains("Expanded", ignoreCase = true) == true

        if (isExpanded) {
            Row(modifier = contentModifier.padding(16.dp)) {
                DevicesList(
                    devices = devices,
                    onDeviceClick = { item -> viewModel.requestConnection(item.endpointId) },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(16.dp))
                ReceivedContactCard(
                    vCard = receivedVCard,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(modifier = contentModifier.padding(16.dp)) {
                ShareActions(
                    onStartNearby = {
                        val userName = android.os.Build.MODEL ?: "Android"
                        viewModel.startNearby(userName)
                        Toast.makeText(context, "Starting Nearby…", Toast.LENGTH_SHORT).show()
                    },
                    onShareFallback = {
                        // Build a vCard, write to cache, share via FileProvider for OEM Quick Share compatibility
                        val vcf = myVCard ?: com.samant.airsend.util.VCardShare.buildSampleVCard("AirSend User")
                        val file = com.samant.airsend.util.VCardShare.createVCardFile(context, vcf)
                        val shareIntent = com.samant.airsend.util.VCardShare.buildShareIntent(context, file)
                        val chooser = Intent.createChooser(shareIntent, "Share contact via…")
                        shareLauncher.launch(chooser)
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Nearby devices",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(8.dp))
                DevicesList(
                    devices = devices,
                    onDeviceClick = { item -> viewModel.requestConnection(item.endpointId) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
                ReceivedContactCard(vCard = receivedVCard)
            }
        }

        if (incoming != null) {
            val req = incoming!!
            ConnectionDialog(
                request = req,
                onAccept = { viewModel.acceptConnection(req.endpointId) },
                onDecline = { viewModel.declineConnection(req.endpointId) }
            )
        }
    }
}

@Composable
private fun ShareActions(
    onStartNearby: () -> Unit,
    onShareFallback: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Button(
            onClick = onStartNearby,
            modifier = Modifier.semantics {
                contentDescription = "Share my contact via Nearby"
                role = Role.Button
            }
        ) {
            Text(text = "Share My Contact")
        }
        Button(
            onClick = onShareFallback,
            modifier = Modifier.semantics {
                contentDescription = "Share my contact via system share sheet"
                role = Role.Button
            }
        ) {
            Text(text = "Share via Quick Share")
        }
    }
}

@Composable
private fun DevicesList(
    devices: List<DeviceItem>,
    onDeviceClick: (DeviceItem) -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(),
        modifier = modifier
    ) {
        if (devices.isEmpty()) {
            Text(
                text = "No nearby devices yet",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(devices) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = { onDeviceClick(item) })
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(text = item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(text = item.endpointId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Divider()
                }
            }
        }
    }
}

@Composable
private fun ConnectionDialog(
    request: ConnectionRequest,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(text = "Connection request") },
        text = { Text(text = "${request.endpointName} wants to connect.") },
        confirmButton = {
            TextButton(onClick = onAccept) { Text("Accept") }
        },
        dismissButton = {
            TextButton(onClick = onDecline) { Text("Decline") }
        }
    )
}

@Composable
private fun ReceivedContactCard(vCard: String?, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Received contact", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            if (vCard.isNullOrBlank()) {
                Text(text = "No contact received yet")
            } else {
                val parsed = parseVCard(vCard)
                Text(text = parsed.fullName ?: "(No name)")
                if (!parsed.phone.isNullOrBlank()) Text(text = parsed.phone!!, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!parsed.email.isNullOrBlank()) Text(text = parsed.email!!, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private data class ParsedContact(
    val fullName: String?,
    val email: String?,
    val phone: String?
)

private fun parseVCard(vcf: String): ParsedContact {
    // Very lightweight parser for common lines in vCard 3.0/4.0
    fun findLine(prefix: String): String? = vcf.lineSequence().firstOrNull { it.startsWith(prefix, ignoreCase = true) }?.substringAfter(":")?.trim()
    val fullName = findLine("FN:") ?: findLine("N:")
    val email = findLine("EMAIL:") ?: vcf.lineSequence().firstOrNull { it.startsWith("EMAIL;", true) }?.substringAfter(":")?.trim()
    val phone = findLine("TEL:") ?: vcf.lineSequence().firstOrNull { it.startsWith("TEL;", true) }?.substringAfter(":")?.trim()
    return ParsedContact(fullName, email, phone)
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreviewLight() {
    val vm = object : ContactViewModel {
        override val nearbyDevices: StateFlow<List<DeviceItem>> = MutableStateFlow(
            listOf(
                DeviceItem(name = "OnePlus 12", endpointId = "abc-123"),
                DeviceItem(name = "Motorola Edge", endpointId = "xyz-789")
            )
        )
        override val incomingRequest: StateFlow<ConnectionRequest?> = MutableStateFlow(
            ConnectionRequest(endpointId = "abc-123", endpointName = "OnePlus 12")
        )
        override val receivedVCard: StateFlow<String?> = MutableStateFlow(
            "BEGIN:VCARD\nVERSION:3.0\nFN:Jane Doe\nEMAIL:jane@example.com\nTEL:+123456789\nEND:VCARD"
        )
        override val myVCard: StateFlow<String?> = MutableStateFlow(
            "BEGIN:VCARD\nVERSION:3.0\nFN:Me\nEMAIL:me@example.com\nTEL:+1111111\nEND:VCARD"
        )
        override fun startNearby(userName: String) {}
        override fun requestConnection(endpointId: String) {}
        override fun acceptConnection(endpointId: String) {}
        override fun declineConnection(endpointId: String) {}
    }
    AirSendTheme {
        MainScreen(viewModel = vm)
    }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreviewDark() {
    val vm = object : ContactViewModel {
        override val nearbyDevices: StateFlow<List<DeviceItem>> = MutableStateFlow(emptyList())
        override val incomingRequest: StateFlow<ConnectionRequest?> = MutableStateFlow(null)
        override val receivedVCard: StateFlow<String?> = MutableStateFlow(null)
        override val myVCard: StateFlow<String?> = MutableStateFlow(null)
        override fun startNearby(userName: String) {}
        override fun requestConnection(endpointId: String) {}
        override fun acceptConnection(endpointId: String) {}
        override fun declineConnection(endpointId: String) {}
    }
    AirSendTheme(darkTheme = true, dynamicColor = true) {
        MainScreen(viewModel = vm)
    }
}


