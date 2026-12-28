package com.fatihz.work.core

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.fatihz.work.MainActivity

class FatihzDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val component = getComponentName(context)

        dpm.setProfileName(component, "FATIHZ WORK")
        dpm.setProfileEnabled(component)

        // Pastikan Google Play Services / Play Store tetap tersedia jika ada di perangkat
        GoogleServicesManager(context).enableGoogleAppsInWorkProfile()

        Toast.makeText(context, "Work Profile FATIHZ WORK siap digunakan!", Toast.LENGTH_LONG).show()

        val launch = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(launch)
    }

    companion object {
        fun getComponentName(context: Context): ComponentName =
            ComponentName(context, FatihzDeviceAdminReceiver::class.java)
    }
}
