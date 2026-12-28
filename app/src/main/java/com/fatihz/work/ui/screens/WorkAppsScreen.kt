package com.fatihz.work.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fatihz.work.ui.FatihzViewModel
import com.fatihz.work.ui.theme.*

@Composable
fun WorkAppsScreen(vm: FatihzViewModel) {
    val workApps by vm.workApps.collectAsState()
    var query by remember { mutableStateOf("") }

    val filtered = remember(workApps, query) {
        if (query.isBlank()) workApps else workApps.filter {
            it.name.contains(query, true) || it.packageName.contains(query, true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBlack)
            .padding(16.dp)
    ) {
        Text("Work Apps (${workApps.size})", style = MaterialTheme.typography.titleLarge, color = NeonPurple)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari aplikasi Work...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Text("Belum ada aplikasi di Work Profile atau Work Profile belum dibuat.", color = TextMuted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.packageName }) { app ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(app.name, color = TextPrimary)
                            Text(app.packageName, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { vm.workProfileManager.launchWorkApp(app.packageName) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = BgBlack)
                                ) { Text("Open") }
                                OutlinedButton(
                                    onClick = { vm.workProfileManager.openAppInfo(app.packageName) }
                                ) { Text("App Info") }
                                OutlinedButton(
                                    onClick = { vm.workProfileManager.uninstallPackage(app.packageName) },
                                    border = BorderStroke(1.dp, DangerRed)
                                ) { Text("Uninstall", color = DangerRed) }
                            }
                        }
                    }
                }
            }
        }
    }
}
