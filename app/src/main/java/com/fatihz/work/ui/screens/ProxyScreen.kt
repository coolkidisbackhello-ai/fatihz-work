package com.fatihz.work.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.fatihz.work.proxy.ProxyConfig
import com.fatihz.work.ui.FatihzViewModel
import com.fatihz.work.ui.theme.*

@Composable
fun ProxyScreen(
    vm: FatihzViewModel,
    onRequestVpnConnect: (ProxyConfig) -> Unit
) {
    val saved by vm.savedProxies.collectAsState()
    val vpn by vm.vpnState.collectAsState()
    val personalIp by vm.personalIp.collectAsState()

    var name by remember { mutableStateOf("SOCKS5 #1") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("1080") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("SOCKS5 Proxy Tunnel", style = MaterialTheme.typography.titleLarge, color = NeonBlue)

        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(1.dp, NeonPurple)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("PERSONAL PROFILE (Normal Network)", color = NeonBlue, style = MaterialTheme.typography.labelLarge)
                Text("Public IP: $personalIp", color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text("WORK PROFILE (SOCKS5 Isolated)", color = NeonPurple, style = MaterialTheme.typography.labelLarge)
                Text("Status: ${vpn.statusMessage}", color = if (vpn.isConnected) SuccessGreen else TextPrimary)
                Text("Server: ${vpn.activeServer}", color = TextMuted)
                Text("Public IP: ${vpn.verifiedWorkIp}", color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { vm.checkPersonalIp() }) {
                    Text("Check Personal Public IP")
                }
            }
        }

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Konfigurasi") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host / IP Address") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = port, onValueChange = { port = it.filter(Char::isDigit) }, label = { Text("Port") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username (opsional)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password (opsional)") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        val currentConfig = ProxyConfig(
            name = name.ifBlank { host },
            host = host.trim(),
            port = port.toIntOrNull() ?: 1080,
            username = username.trim(),
            password = password
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onRequestVpnConnect(currentConfig) },
                enabled = host.isNotBlank(),
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = BgBlack)
            ) { Text("Connect") }
            OutlinedButton(
                onClick = { vm.disconnectVpn() },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, DangerRed)
            ) { Text("Disconnect", color = DangerRed) }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.testProxy(currentConfig) }, modifier = Modifier.weight(1f), enabled = host.isNotBlank()) {
                Text("Test Connection")
            }
            OutlinedButton(onClick = { vm.saveProxy(currentConfig) }, modifier = Modifier.weight(1f), enabled = host.isNotBlank()) {
                Text("Save Proxy")
            }
        }

        Text("Saved Proxies", color = TextMuted, style = MaterialTheme.typography.titleSmall)
        saved.forEach { cfg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(cfg.name, color = TextPrimary)
                        Text("${cfg.host}:${cfg.port}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = {
                        name = cfg.name
                        host = cfg.host
                        port = cfg.port.toString()
                        username = cfg.username
                        password = cfg.password
                    }) { Text("Pakai", color = NeonBlue) }
                    TextButton(onClick = { vm.deleteProxy(cfg.id) }) { Text("Hapus", color = DangerRed) }
                }
            }
        }
    }
}
