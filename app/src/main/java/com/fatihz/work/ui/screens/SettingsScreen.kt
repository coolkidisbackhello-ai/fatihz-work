package com.fatihz.work.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fatihz.work.ui.FatihzViewModel
import com.fatihz.work.ui.theme.*

@Composable
fun SettingsScreen(vm: FatihzViewModel) {
    val context = LocalContext.current
    val google by vm.googleStatus.collectAsState()
    var rpId by remember { mutableStateOf("example.com") }
    var username by remember { mutableStateOf("user@fatihz.work") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings & Services", style = MaterialTheme.typography.titleLarge, color = NeonBlue)

        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Google Play Services", color = NeonBlue, style = MaterialTheme.typography.titleSmall)
                Text(google.statusText, color = TextPrimary)
                Text("Akun Google terdeteksi: ${google.googleAccounts.size}", color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { context.startActivity(vm.googleServices.openAddGoogleAccountIntent()) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = BgBlack)
                    ) { Text("Add Google Account") }
                    OutlinedButton(
                        onClick = { context.startActivity(vm.googleServices.openAccountSyncSettingsIntent()) }
                    ) { Text("Sync") }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(1.dp, NeonPurple)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Passkey System (Credential Manager)", color = NeonPurple, style = MaterialTheme.typography.titleSmall)
                Text(vm.passkeyManager.isBiometricOrCredentialReady(), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = rpId, onValueChange = { rpId = it }, label = { Text("Domain / RP ID") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.registerPasskey(rpId, username) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) { Text("Register Passkey") }
                    OutlinedButton(
                        onClick = { vm.signInPasskey(rpId) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Login Passkey") }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Work Profile Controls", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.workProfileManager.setAlwaysOnVpnEnabled(true) }) {
                        Text("Always-On VPN ON")
                    }
                    OutlinedButton(onClick = { vm.workProfileManager.setAlwaysOnVpnEnabled(false) }) {
                        Text("OFF")
                    }
                }
                OutlinedButton(onClick = { context.startActivity(vm.workProfileManager.openWorkProfileSettings()) }) {
                    Text("Pengaturan Akun & Work Profile")
                }
            }
        }
    }
}
