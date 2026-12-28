package com.fatihz.work.core

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings

enum class ProfileState {
    NOT_CREATED,
    RUNNING_IN_PERSONAL_WITH_WORK,
    RUNNING_IN_WORK_AS_OWNER
}

class WorkProfileManager(private val context: Context) {

    private val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val admin = FatihzDeviceAdminReceiver.getComponentName(context)

    fun isProfileOwner(): Boolean = dpm.isProfileOwnerApp(context.packageName)

    fun getManagedWorkUser(): UserHandle? {
        val profiles = userManager.userProfiles
        val myHandle = Process.myUserHandle()
        return profiles.firstOrNull { it != myHandle }
    }

    fun getProfileState(): ProfileState {
        return when {
            isProfileOwner() -> ProfileState.RUNNING_IN_WORK_AS_OWNER
            getManagedWorkUser() != null -> ProfileState.RUNNING_IN_PERSONAL_WITH_WORK
            else -> ProfileState.NOT_CREATED
        }
    }

    fun isWorkProfilePaused(): Boolean {
        val workUser = getManagedWorkUser() ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            userManager.isQuietModeEnabled(workUser)
        } else {
            false
        }
    }

    /**
     * Memicu provisioning resmi Android Managed Work Profile.
     * Bekerja berulang kali setelah Work Profile sebelumnya dihapus.
     */
    fun createProvisioningIntent(): Intent {
        return Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME, admin)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putExtra(DevicePolicyManager.EXTRA_PROVISIONING_SKIP_ENCRYPTION, false)
            }
        }
    }

    fun canProvisionWorkProfile(): Boolean {
        val intent = createProvisioningIntent()
        return intent.resolveActivity(context.packageManager) != null && !isProfileOwner()
    }

    /**
     * Menghapus Work Profile beserta seluruh aplikasi & data Work (termasuk akun Google Work).
     * Harus dipanggil dari instansi FATIHZ WORK di dalam Work Profile (sebagai Profile Owner).
     */
    fun deleteWorkProfile(): Result<Unit> {
        return if (isProfileOwner()) {
            try {
                dpm.wipeData(0)
                Result.success(Unit)
            } catch (e: SecurityException) {
                Result.failure(e)
            }
        } else {
            Result.failure(
                IllegalStateException(
                    "Buka aplikasi FATIHZ WORK di tab Work lalu tekan Delete Work Profile."
                )
            )
        }
    }

    fun openWorkProfileSettings(): Intent {
        return Intent(Settings.ACTION_SYNC_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun getWorkAppsCount(): Int {
        val workUser = getManagedWorkUser() ?: if (isProfileOwner()) Process.myUserHandle() else null
        return if (workUser != null) {
            launcherApps.getActivityList(null, workUser).map { it.componentName.packageName }.distinct().size
        } else {
            0
        }
    }

    fun launchWorkApp(packageName: String): Boolean {
        val targetUser = if (isProfileOwner()) Process.myUserHandle() else getManagedWorkUser() ?: return false
        val activities = launcherApps.getActivityList(packageName, targetUser)
        val first = activities.firstOrNull() ?: return false
        launcherApps.startMainActivity(first.componentName, targetUser, null, null)
        return true
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun uninstallPackage(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = android.net.Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun getAlwaysOnVpnPackage(): String? {
        return if (isProfileOwner() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            dpm.getAlwaysOnVpnPackage(admin)
        } else null
    }

    fun setAlwaysOnVpnEnabled(enabled: Boolean): Result<Unit> {
        if (!isProfileOwner()) {
            return Result.failure(IllegalStateException("Hanya aktif di dalam instansi Work Profile."))
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                dpm.setAlwaysOnVpnPackage(
                    admin,
                    if (enabled) context.packageName else null,
                    enabled
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
