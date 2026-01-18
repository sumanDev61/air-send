package com.samant.airsend.nearby

import android.content.Context
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * NearbyConnectionsManager
 * - Wraps Google's Nearby Connections API for exchanging contact vCards.
 * - Exposes coroutine-based suspend functions for async operations.
 * - Emits received vCards via [receivedVCards] flow.
 * - Provides lifecycle-aware cleanup through [bindToLifecycle].
 *
 * Tested target OEMs: OnePlus (OxygenOS) and Motorola (My UX).
 */
@Singleton
class NearbyConnectionsManager @Inject constructor(
    @ApplicationContext private val appContext: Context
) : DefaultLifecycleObserver {

    private val tag = "NearbyConnectionsMgr"

    private val serviceId: String = "com.example.contacttap" // Unique Service ID for discovery/advertising
    private val strategy: Strategy = Strategy.P2P_POINT_TO_POINT

    private val connectionsClient: ConnectionsClient by lazy {
        Nearby.getConnectionsClient(appContext)
    }

    data class DiscoveredEndpoint(val endpointId: String, val endpointName: String)

    private val pendingConnections: MutableMap<String, ConnectionInfo> = mutableMapOf()
    private val discoveredMap: MutableMap<String, DiscoveredEndpoint> = mutableMapOf()

    private val _discoveredEndpoints = kotlinx.coroutines.flow.MutableStateFlow<List<DiscoveredEndpoint>>(emptyList())
    val discoveredEndpoints: kotlinx.coroutines.flow.StateFlow<List<DiscoveredEndpoint>> = _discoveredEndpoints

    private val _receivedVCards: MutableSharedFlow<String> = MutableSharedFlow(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val receivedVCards: SharedFlow<String> = _receivedVCards

    private val payloadListener = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            receiveContact(payload)
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            // No-op for small byte payloads; consider progress for files/streams
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            // Store and wait for explicit accept via acceptConnection(endpointId)
            pendingConnections[endpointId] = connectionInfo
            Log.d(tag, "Connection initiated from $endpointId, name=${connectionInfo.endpointName}")
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            Log.d(tag, "Connection result for $endpointId: status=${result.status.statusCode}")
            if (!result.status.isSuccess) {
                // Remove pending entry if failed
                pendingConnections.remove(endpointId)
            }
        }

        override fun onDisconnected(endpointId: String) {
            Log.d(tag, "Disconnected: $endpointId")
            pendingConnections.remove(endpointId)
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            Log.d(tag, "Endpoint found: id=$endpointId name=${info.endpointName} service=${info.serviceId}")
            discoveredMap[endpointId] = DiscoveredEndpoint(endpointId, info.endpointName)
            _discoveredEndpoints.value = discoveredMap.values.toList()
        }

        override fun onEndpointLost(endpointId: String) {
            Log.d(tag, "Endpoint lost: $endpointId")
            discoveredMap.remove(endpointId)
            _discoveredEndpoints.value = discoveredMap.values.toList()
        }
    }

    /** Start advertising this device for connections. */
    suspend fun startAdvertising(userName: String) {
        val options = AdvertisingOptions.Builder().setStrategy(strategy).build()
        return suspendCancellableCoroutine { cont ->
            connectionsClient.startAdvertising(
                userName,
                serviceId,
                connectionLifecycleCallback,
                options
            ).addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { ex ->
                    cont.resumeWithException(wrapNearbyException(ex))
                }

            cont.invokeOnCancellation {
                runCatching { connectionsClient.stopAdvertising() }
            }
        }
    }

    /** Start discovering nearby devices advertising with the same Service ID. */
    suspend fun startDiscovery() {
        val options = DiscoveryOptions.Builder().setStrategy(strategy).build()
        return suspendCancellableCoroutine { cont ->
            connectionsClient.startDiscovery(
                serviceId,
                endpointDiscoveryCallback,
                options
            ).addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { ex ->
                    cont.resumeWithException(wrapNearbyException(ex))
                }

            cont.invokeOnCancellation {
                runCatching { connectionsClient.stopDiscovery() }
            }
        }
    }

    /** Request a connection to a discovered endpoint. */
    suspend fun requestConnection(endpointId: String, localEndpointName: String = android.os.Build.MODEL) {
        return suspendCancellableCoroutine { cont ->
            connectionsClient.requestConnection(
                localEndpointName,
                endpointId,
                connectionLifecycleCallback
            ).addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { ex ->
                    cont.resumeWithException(wrapNearbyException(ex))
                }
        }
    }

    /** Accept an incoming connection previously reported via onConnectionInitiated. */
    suspend fun acceptConnection(endpointId: String) {
        // Ensure we have pending info (optional, for logging)
        val info = pendingConnections[endpointId]
        Log.d(tag, "Accepting connection from $endpointId name=${info?.endpointName}")

        return suspendCancellableCoroutine { cont ->
            connectionsClient.acceptConnection(endpointId, payloadListener)
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { ex ->
                    cont.resumeWithException(wrapNearbyException(ex))
                }
        }
    }

    /** Send a contact vCard string as a Bytes payload to the connected endpoint. */
    suspend fun sendContact(vCard: String, endpointId: String) {
        val payload = Payload.fromBytes(vCard.toByteArray(Charsets.UTF_8))
        return suspendCancellableCoroutine { cont ->
            connectionsClient.sendPayload(endpointId, payload)
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { ex ->
                    cont.resumeWithException(wrapNearbyException(ex))
                }
        }
    }

    /** Parse and emit a received vCard Payload (Bytes). Safe to call from a PayloadCallback. */
    fun receiveContact(payload: Payload) {
        if (payload.type == Payload.Type.BYTES) {
            val bytes = payload.asBytes()
            if (bytes != null) {
                val vCard = bytes.toString(Charsets.UTF_8)
                _receivedVCards.tryEmit(vCard)
                return
            }
        }
        Log.w(tag, "Received non-bytes or null payload; ignoring")
    }

    /** Stop advertising and discovery; does not disconnect existing endpoints. */
    fun stopDiscoveryAndAdvertising() {
        runCatching { connectionsClient.stopAdvertising() }
        runCatching { connectionsClient.stopDiscovery() }
    }

    /** Disconnect all endpoints and clear pending state. */
    fun disconnectAll() {
        runCatching { connectionsClient.stopAllEndpoints() }
        pendingConnections.clear()
    }

    /** Bind automatic cleanup to a LifecycleOwner (e.g., Activity/Fragment). */
    fun bindToLifecycle(lifecycleOwner: LifecycleOwner) {
        lifecycleOwner.lifecycle.addObserver(this)
    }

    override fun onStop(owner: LifecycleOwner) {
        // Stop discovery/advertising when UI not visible to save power and comply with OS policies
        stopDiscoveryAndAdvertising()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        // Ensure all connections are closed on destruction
        disconnectAll()
        owner.lifecycle.removeObserver(this)
    }

    private fun wrapNearbyException(ex: Exception): Exception {
        return when (ex) {
            is CancellationException -> ex
            is ApiException -> {
                // Provide more context in logs, but return as ApiException
                Log.e(tag, "Nearby ApiException: status=${ex.statusCode}", ex)
                ex
            }
            else -> {
                Log.e(tag, "Nearby exception", ex)
                ex
            }
        }
    }
}


