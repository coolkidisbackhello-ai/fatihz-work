package com.fatihz.work

import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import com.fatihz.work.proxy.ProxyConfig
import com.fatihz.work.ui.FatihzNavHost
import com.fatihz.work.ui.FatihzViewModel
import com.fatihz.work.ui.theme.FatihzWorkTheme

class MainActivity : ComponentActivity() {

    private val vm: FatihzViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FatihzWorkTheme {
                var pendingProxy by remember { mutableStateOf<ProxyConfig?>(null) }

                val provisionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) {
                    vm.refreshAll()
                }

                val apkPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenMultipleDocuments()
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        vm.installApkUris(uris)
                    }
                }

                val vpnPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        pendingProxy?.let { vm.connectVpn(it) }
                    }
                    pendingProxy = null
                }

                FatihzNavHost(
                    vm = vm,
                    onCreateWorkProfile = {
                        if (vm.workProfileManager.canProvisionWorkProfile()) {
                            provisionLauncher.launch(vm.workProfileManager.createProvisioningIntent())
                        }
                    },
                    onImportApk = {
                        apkPicker.launch(
                            arrayOf(
                                "application/vnd.android.package-archive",
                                "application/octet-stream",
                                "application/zip"
                            )
                        )
                    },
                    onRequestVpnConnect = { config ->
                        val prepare = VpnService.prepare(this)
                        if (prepare != null) {
                            pendingProxy = config
                            vpnPermissionLauncher.launch(prepare)
                        } else {
                            vm.connectVpn(config)
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshAll()
    }
}
