package com.fatihz.work.core

import android.accounts.AccountManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

data class GoogleStatus(
    val playServicesAvailable: Boolean,
    val statusText: String,
    val googleAccounts: List<String>
)

class GoogleServicesManager(private val context: Context) {

    fun getStatus(): GoogleStatus {
        val gmsCode = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        val available = gmsCode == ConnectionResult.SUCCESS
        val statusText = when (gmsCode) {
            ConnectionResult.SUCCESS -> "Google Play Services Aktif"
            ConnectionResult.SERVICE_MISSING -> "Tidak Tersedia"
            ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED -> "Perlu Update"
            ConnectionResult.SERVICE_DISABLED -> "Dinonaktifkan"
            else -> "Kode Status: $gmsCode"
        }

        val am = AccountManager.get(context)
        val accounts = try {
            am.getAccountsByType("com.google").map { it.name }
        } catch (_: SecurityException) {
            emptyList()
        }

        return GoogleStatus(available, statusText, accounts)
    }

    fun enableGoogleAppsInWorkProfile() {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = FatihzDeviceAdminReceiver.getComponentName(context)
        if (!dpm.isProfileOwnerApp(context.packageName)) return

        val pkgs = listOf(
            "com.google.android.gms",
            "com.android.vending",
            "com.google.android.gsf",
            "com.google.android.gsf.login"
        )
        pkgs.forEach { pkg ->
            try {
                dpm.enableSystemApp(admin, pkg)
            } catch (_: Exception) {
                // Abaikan jika paket tidak ada di ROM perangkat
            }
        }
    }

    fun openAddGoogleAccountIntent(): Intent {
        return Intent(Settings.ACTION_ADD_ACCOUNT).apply {
            putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openAccountSyncSettingsIntent(): Intent {
        return Intent(Settings.ACTION_SYNC_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
