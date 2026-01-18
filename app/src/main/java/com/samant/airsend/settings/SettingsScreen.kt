package com.samant.airsend.settings

import android.annotation.SuppressLint
import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.samant.airsend.ui.theme.AirSendTheme

@SuppressLint("StateFlowValueCalledInComposition")
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    @SuppressLint("ContextCastToActivity") windowSizeClass: WindowSizeClass? = runCatching {
        val activity = LocalContext.current as Activity
        calculateWindowSizeClass(activity)
    }.getOrNull()
) {
    val contact = viewModel.contact

    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }) }) { inner ->
        val contentModifier = modifier.fillMaxSize().padding(inner).padding(16.dp)

        val isExpanded = windowSizeClass?.widthSizeClass?.toString()?.contains("Expanded", true) == true

        var name by remember(contact.value.name) { mutableStateOf(contact.value.name) }
        var email by remember(contact.value.email) { mutableStateOf(contact.value.email) }
        var phone by remember(contact.value.phone) { mutableStateOf(contact.value.phone) }

        if (isExpanded) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = contentModifier) {
                Column(modifier = Modifier.weight(1f)) { Form(name, email, phone, onName = { name = it }, onEmail = { email = it }, onPhone = { phone = it }) }
                Column(modifier = Modifier.weight(1f)) { PreviewCard(name, email, phone) }
            }
        } else {
            Column(modifier = contentModifier) {
                Form(name, email, phone, onName = { name = it }, onEmail = { email = it }, onPhone = { phone = it })
                Spacer(modifier = Modifier.height(16.dp))
                PreviewCard(name, email, phone)
            }
        }

        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Button(onClick = { viewModel.update(name, email, phone) }) { Text("Save") }
        }
    }
}

@Composable
private fun Form(name: String, email: String, phone: String, onName: (String) -> Unit, onEmail: (String) -> Unit, onPhone: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(value = name, onValueChange = onName, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = onEmail, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun PreviewCard(name: String, email: String, phone: String) {
    Text("Preview vCard:")
    Text("BEGIN:VCARD\nVERSION:3.0\nFN:$name\nEMAIL:$email\nTEL:$phone\nEND:VCARD")
}

@Preview
@Composable
private fun SettingsPreview() {
    AirSendTheme { SettingsScreen() }
}


