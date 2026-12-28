package com.fatihz.work

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class FatihzWorkApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_PROXY,
                    "FATIHZ WORK Proxy Tunnel",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Menampilkan status koneksi SOCKS5 untuk Work Profile"
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_INSTALL,
                    "FATIHZ WORK App Installer",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
    }

    companion object {
        const val CHANNEL_PROXY = "fatihz_proxy_channel"
        const val CHANNEL_INSTALL = "fatihz_install_channel"
    }
}
