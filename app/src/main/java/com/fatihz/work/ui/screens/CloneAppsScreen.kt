package com.fatihz.work.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fatihz.work.ui.FatihzViewModel
import com.fatihz.work.ui.theme.*

@Composable
fun CloneAppsScreen(vm: FatihzViewModel, onImportApk: () -> Unit) {
    val apps by vm.personalApps.collectAsState()
    val progress by vm.installProgress.collectAsState()
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(setOf<String>()) }

    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.name.contains(query, true) || it.packageName.contains(query, true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBlack)
            .padding(16.dp)
    ) {
        Text("Clone from Personal", style = MaterialTheme.typography.titleLarge, color = NeonBlue)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari aplikasi (mis. WhatsApp)...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        progress?.let {
            LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth(), color = NeonBlue)
            Spacer(Modifier.height(8.dp))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.cloneSelectedApps(selected.toList()) },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = BgBlack)
            ) {
                Text("Clone to Work (${selected.size})")
            }
            OutlinedButton(
                onClick = onImportApk,
                border = BorderStroke(1.dp, NeonPurple)
            ) {
                Text("Import APK", color = NeonPurple)
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.packageName }) { item ->
                val checked = item.packageName in selected
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, if (checked) NeonBlue else CardBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selected = if (it) selected + item.packageName else selected - item.packageName
                            }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(item.name, color = TextPrimary)
                            Text(item.packageName, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
