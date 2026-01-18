package com.samant.airsend.contacts

import android.content.SharedPreferences
import com.google.android.gms.nearby.connection.Payload
import com.samant.airsend.nearby.NearbyConnectionsManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

@OptIn(ExperimentalCoroutinesApi::class)
class ContactViewModelTest {

    private lateinit var vm: ContactViewModel
    private lateinit var manager: NearbyConnectionsManager
    private lateinit var prefs: SharedPreferences

    @Before
    fun setup() {
        manager = mock()
        prefs = mock()

        // Stub flows
        Mockito.`when`(manager.discoveredEndpoints).thenReturn(MutableStateFlow(emptyList()))
        Mockito.`when`(manager.receivedVCards).thenReturn(MutableSharedFlow())

        vm = ContactViewModel(manager, prefs)
    }

    @Test
    fun sendContact_callsManager() = runTest {
        vm.sendContact("BEGIN:VCARD\nFN:John\nEND:VCARD", endpointId = "ep-1")
        verify(manager).sendContact(any(), any())
    }

    @Test
    fun parseReceivedContact_updatesState() = runTest {
        val payload = Payload.fromBytes("BEGIN:VCARD\nFN:John Doe\nEMAIL:j@example.com\nTEL:+1\nEND:VCARD".toByteArray())
        vm.parseReceivedContact(payload)
        assertEquals("John Doe", vm.receivedContact.value?.name)
    }
}


