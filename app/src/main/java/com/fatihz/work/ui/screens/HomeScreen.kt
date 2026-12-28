package com.fatihz.work.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fatihz.work.core.ProfileState
import com.fatihz.work.ui.FatihzViewModel
import com.fatihz.work.ui.theme.*

@Composable
fun HomeScreen(
    vm: FatihzViewModel,
    onCreateWorkProfile: () -> Unit,
    onNavigate: (String) -> Unit,
    onImportApk: () -> Unit
) {
    val profileState by vm.profileState.collectAsState()
    val personalApps by vm.personalApps.collectAsState()
    val workApps by vm.workApps.collectAsState()
    val vpn by vm.vpnState.collectAsState()
    val google by vm.googleStatus.collectAsState()
    val banner by vm.statusBanner.collectAsState()

    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(NeonBlue, NeonPurple)))
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("FATIHZ WORK", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = NeonBlue)
                Spacer(Modifier.height(4.dp))
                val label = when (profileState) {
                    ProfileState.NOT_CREATED -> "Work Profile belum dibuat"
                    ProfileState.RUNNING_IN_PERSONAL_WITH_WORK -> "Personal Mode • Work Profile Aktif"
                    ProfileState.RUNNING_IN_WORK_AS_OWNER -> "Work Profile Owner Mode"
                }
                Text(label, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
            }
        }

        banner?.let { msg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2236)),
                border = BorderStroke(1.dp, NeonPurple)
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(msg, color = TextPrimary, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.clearBanner() }) { Text("OK", color = NeonBlue) }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Personal Apps", personalApps.size.toString(), Modifier.weight(1f))
            StatCard("Work Apps", workApps.size.toString(), Modifier.weight(1f))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("SOCKS5 Status", if (vpn.isConnected) "Connected" else "Disconnected", Modifier.weight(1f))
            StatCard("Google Services", if (google.playServicesAvailable) "Aktif" else "Tidak Ada", Modifier.weight(1f))
        }

        if (profileState == ProfileState.NOT_CREATED) {
            Button(
                onClick = onCreateWorkProfile,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = BgBlack)
            ) {
                Icon(Icons.Default.AddCircleOutline, null)
                Spacer(Modifier.width(8.dp))
                Text("Create Work Profile", fontWeight = FontWeight.Bold)
            }
        } else {
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                border = BorderStroke(1.dp, DangerRed)
            ) {
                Icon(Icons.Default.DeleteForever, null, tint = DangerRed)
                Spacer(Modifier.width(8.dp))
                Text("Delete Work Profile", color = DangerRed)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { onNavigate("clone") },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, NeonBlue)
            ) {
                Text("Clone Apps", color = NeonBlue)
            }
            OutlinedButton(
                onClick = onImportApk,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, NeonPurple)
            ) {
                Text("Import APK", color = NeonPurple)
            }
        }

        Button(
            onClick = { onNavigate("proxy") },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
        ) {
            Icon(Icons.Default.VpnKey, null)
            Spacer(Modifier.width(8.dp))
            Text("Proxy Settings (SOCKS5)")
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CardDark,
            title = { Text("Hapus Work Profile?", color = DangerRed) },
            text = {
                Text(
                    "Semua aplikasi Work, data Work, dan akun Google di dalam Work Profile akan dihapus. Data Personal tetap aman.",
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    onClick = {
                        showDeleteConfirm = false
                        val res = vm.workProfileManager.deleteWorkProfile()
                        if (res.isFailure) {
                            vm.clearBanner()
                        }
                    }
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = TextMuted, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            Text(value, color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
