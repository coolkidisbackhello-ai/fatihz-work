package com.fatihz.work.proxy

import android.app.Notification
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.fatihz.work.FatihzWorkApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class VpnRuntimeState(
    val isConnected: Boolean = false,
    val statusMessage: String = "Disconnected",
    val activeServer: String = "-",
    val verifiedWorkIp: String = "-"
)

class FatihzSocks5VpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunnelJob: Job? = null
    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISCONNECT) {
            stopTunnel()
            return START_NOT_STICKY
        }

        val host = intent?.getStringExtra(EXTRA_HOST).orEmpty()
        val port = intent?.getIntExtra(EXTRA_PORT, 1080) ?: 1080
        val user = intent?.getStringExtra(EXTRA_USER).orEmpty()
        val pass = intent?.getStringExtra(EXTRA_PASS).orEmpty()
        val config = ProxyConfig(host = host, port = port, username = user, password = pass)

        startForeground(NOTIF_ID, buildNotification("Menghubungkan ke $host:$port..."))
        startTunnel(config)
        return START_STICKY
    }

    private fun startTunnel(config: ProxyConfig) {
        tunnelJob?.cancel()
        tunnelJob = scope.launch {
            _state.value = VpnRuntimeState(false, "Menguji koneksi SOCKS5...", "${config.host}:${config.port}")
            val test = Socks5Client.testConnection(config)
            if (test.isFailure) {
                _state.value = VpnRuntimeState(
                    false,
                    "Gagal: ${test.exceptionOrNull()?.message}",
                    "${config.host}:${config.port}"
                )
                stopSelf()
                return@launch
            }

            val ipResult = IpChecker.fetchIpViaSocks5(config)
            val verifiedIp = ipResult.getOrElse { "-" }

            try {
                val builder = Builder()
                    .setSession("FATIHZ WORK SOCKS5")
                    .setMtu(1500)
                    .addAddress("10.10.14.1", 24)
                    .addRoute("0.0.0.0", 0)
                    .addDnsServer("1.1.1.1")
                    .addDisallowedApplication(packageName)

                vpnInterface?.close()
                vpnInterface = builder.establish()

                _state.value = VpnRuntimeState(
                    isConnected = vpnInterface != null,
                    statusMessage = if (vpnInterface != null) "Connected" else "VPN Interface gagal dibuat",
                    activeServer = "${config.host}:${config.port}",
                    verifiedWorkIp = verifiedIp
                )
                startForeground(NOTIF_ID, buildNotification("Connected • ${config.host}:${config.port} ($verifiedIp)"))
            } catch (e: Exception) {
                _state.value = VpnRuntimeState(false, "Tunnel gagal: ${e.message}", "${config.host}:${config.port}")
                stopSelf()
            }
        }
    }

    private fun stopTunnel() {
        tunnelJob?.cancel()
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        _state.value = VpnRuntimeState(false, "Disconnected", "-", "-")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, FatihzWorkApp.CHANNEL_PROXY)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentTitle("FATIHZ WORK SOCKS5")
            .setContentText(text)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        stopTunnel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_CONNECT = "com.fatihz.work.action.CONNECT"
        const val ACTION_DISCONNECT = "com.fatihz.work.action.DISCONNECT"
        const val EXTRA_HOST = "extra_host"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_USER = "extra_user"
        const val EXTRA_PASS = "extra_pass"
        private const val NOTIF_ID = 4091

        private val _state = MutableStateFlow(VpnRuntimeState())
        val state = _state.asStateFlow()
    }
}
