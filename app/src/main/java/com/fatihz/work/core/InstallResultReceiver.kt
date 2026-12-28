package com.fatihz.work.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class InstallEvent(val success: Boolean, val message: String)

class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirmIntent)
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Toast.makeText(context, "Aplikasi berhasil dipasang!", Toast.LENGTH_SHORT).show()
                _events.tryEmit(InstallEvent(true, "Berhasil dipasang"))
            }
            else -> {
                val readable = when (status) {
                    PackageInstaller.STATUS_FAILURE_ABORTED -> "Instalasi dibatalkan"
                    PackageInstaller.STATUS_FAILURE_CONFLICT -> "Konflik paket / sudah terpasang dengan signature berbeda"
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "APK tidak kompatibel dengan perangkat"
                    PackageInstaller.STATUS_FAILURE_INVALID -> "File APK tidak valid atau Split APK tidak lengkap"
                    PackageInstaller.STATUS_FAILURE_STORAGE -> "Penyimpanan tidak cukup"
                    else -> "Gagal memasang: $message"
                }
                Toast.makeText(context, readable, Toast.LENGTH_LONG).show()
                _events.tryEmit(InstallEvent(false, readable))
            }
        }
    }

    companion object {
        private val _events = MutableSharedFlow<InstallEvent>(extraBufferCapacity = 8)
        val events = _events.asSharedFlow()
    }
}
