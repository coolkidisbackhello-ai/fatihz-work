package com.fatihz.work.ui

import android.app.Application
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fatihz.work.core.*
import com.fatihz.work.proxy.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class InstalledAppItem(
    val name: String,
    val packageName: String,
    val icon: Drawable?,
    val isSystem: Boolean
)

class FatihzViewModel(app: Application) : AndroidViewModel(app) {

    val workProfileManager = WorkProfileManager(app)
    val apkInstaller = ApkInstaller(app)
    val googleServices = GoogleServicesManager(app)
    val passkeyManager = PasskeyManager(app)
    val proxyRepository = ProxyRepository(app)

    private val _profileState = MutableStateFlow(workProfileManager.getProfileState())
    val profileState = _profileState.asStateFlow()

    private val _personalApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val personalApps = _personalApps.asStateFlow()

    private val _workApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val workApps = _workApps.asStateFlow()

    private val _googleStatus = MutableStateFlow(googleServices.getStatus())
    val googleStatus = _googleStatus.asStateFlow()

    private val _personalIp = MutableStateFlow("-")
    val personalIp = _personalIp.asStateFlow()

    private val _installProgress = MutableStateFlow<Float?>(null)
    val installProgress = _installProgress.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner = _statusBanner.asStateFlow()

    val savedProxies = proxyRepository.proxies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProxyId = proxyRepository.activeProxyId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val vpnState = FatihzSocks5VpnService.state

    init {
        refreshAll()
        viewModelScope.launch {
            InstallResultReceiver.events.collect { event ->
                _statusBanner.value = event.message
                _installProgress.value = null
                refreshApps()
            }
        }
    }

    fun refreshAll() {
        _profileState.value = workProfileManager.getProfileState()
        _googleStatus.value = googleServices.getStatus()
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val launcherApps = ctx.getSystemService(LauncherApps::class.java)
            val pm = ctx.packageManager

            val currentUser = Process.myUserHandle()
            val myApps = launcherApps.getActivityList(null, currentUser)
                .distinctBy { it.componentName.packageName }
                .map {
                    val pkg = it.componentName.packageName
                    val isSys = runCatching {
                        (pm.getApplicationInfo(pkg, 0).flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                    }.getOrDefault(false)
                    InstalledAppItem(it.label.toString(), pkg, it.getIcon(0), isSys)
                }
                .sortedBy { it.name.lowercase() }

            if (workProfileManager.isProfileOwner()) {
                _workApps.value = myApps
                _personalApps.value = emptyList()
            } else {
                _personalApps.value = myApps
                val workUser = workProfileManager.getManagedWorkUser()
                _workApps.value = if (workUser != null) {
                    launcherApps.getActivityList(null, workUser)
                        .distinctBy { it.componentName.packageName }
                        .map { InstalledAppItem(it.label.toString(), it.componentName.packageName, it.getIcon(0), false) }
                        .sortedBy { it.name.lowercase() }
                } else emptyList()
            }
        }
    }

    fun cloneSelectedApps(packages: List<String>) {
        viewModelScope.launch {
            _installProgress.value = 0f
            packages.forEachIndexed { idx, pkg ->
                val result = apkInstaller.cloneInstalledPackage(pkg) { p ->
                    _installProgress.value = (idx + p) / packages.size.coerceAtLeast(1)
                }
                if (result.isFailure) {
                    _statusBanner.value = "Gagal clone $pkg: ${result.exceptionOrNull()?.message}"
                }
            }
            _installProgress.value = null
            refreshApps()
        }
    }

    fun installApkUris(uris: List<Uri>) {
        viewModelScope.launch {
            _installProgress.value = 0f
            val res = apkInstaller.installFromUris(uris) { _installProgress.value = it }
            if (res.isFailure) {
                _statusBanner.value = "Gagal import APK: ${res.exceptionOrNull()?.message}"
                _installProgress.value = null
            }
        }
    }

    fun saveProxy(config: ProxyConfig) = viewModelScope.launch {
        proxyRepository.saveProxy(config)
        _statusBanner.value = "Proxy ${config.name} disimpan"
    }

    fun deleteProxy(id: String) = viewModelScope.launch {
        proxyRepository.deleteProxy(id)
    }

    fun testProxy(config: ProxyConfig) = viewModelScope.launch {
        _statusBanner.value = "Menguji ${config.host}:${config.port}..."
        val res = Socks5Client.testConnection(config)
        _statusBanner.value = if (res.isSuccess) {
            "SOCKS5 OK! Latensi ${res.getOrNull()} ms"
        } else {
            "Gagal terhubung: ${res.exceptionOrNull()?.message}"
        }
    }

    fun checkPersonalIp() = viewModelScope.launch {
        _personalIp.value = "Checking..."
        val res = IpChecker.fetchDirectPublicIp()
        _personalIp.value = res.getOrElse { "Gagal: ${it.message}" }
    }

    fun connectVpn(config: ProxyConfig) {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, FatihzSocks5VpnService::class.java).apply {
            action = FatihzSocks5VpnService.ACTION_CONNECT
            putExtra(FatihzSocks5VpnService.EXTRA_HOST, config.host)
            putExtra(FatihzSocks5VpnService.EXTRA_PORT, config.port)
            putExtra(FatihzSocks5VpnService.EXTRA_USER, config.username)
            putExtra(FatihzSocks5VpnService.EXTRA_PASS, config.password)
        }
        ctx.startForegroundService(intent)
    }

    fun disconnectVpn() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, FatihzSocks5VpnService::class.java).apply {
            action = FatihzSocks5VpnService.ACTION_DISCONNECT
        }
        ctx.startService(intent)
    }

    fun registerPasskey(rpId: String, username: String) = viewModelScope.launch {
        val res = passkeyManager.registerPasskey(rpId, username)
        _statusBanner.value = res.getOrElse { "Passkey gagal: ${it.message}" }
    }

    fun signInPasskey(rpId: String) = viewModelScope.launch {
        val res = passkeyManager.signInWithPasskey(rpId)
        _statusBanner.value = res.getOrElse { "Login Passkey gagal: ${it.message}" }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }
}
