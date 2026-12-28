package com.fatihz.work.core

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipInputStream

data class ApkMetadata(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val splitCount: Int,
    val uris: List<Uri>
)

class ApkInstaller(private val context: Context) {

    suspend fun inspectApkUris(uris: List<Uri>): Result<ApkMetadata> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Tidak ada file dipilih"))
        val tempFile = File(context.cacheDir, "inspect_${System.currentTimeMillis()}.apk")
        try {
            val firstUri = uris.first()
            val name = firstUri.lastPathSegment?.lowercase().orEmpty()
            val isBundle = name.endsWith(".apks") || name.endsWith(".xapk") || name.endsWith(".zip")

            if (isBundle) {
                var foundBase = false
                context.contentResolver.openInputStream(firstUri)?.use { input ->
                    ZipInputStream(input).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory && entry.name.endsWith(".apk")) {
                                if (entry.name.contains("base", ignoreCase = true) || !foundBase) {
                                    tempFile.outputStream().use { out -> zip.copyTo(out) }
                                    foundBase = true
                                }
                            }
                            entry = zip.nextEntry
                        }
                    }
                }
            } else {
                context.contentResolver.openInputStream(firstUri)?.use { input ->
                    tempFile.outputStream().use { out -> input.copyTo(out) }
                } ?: return@withContext Result.failure(IllegalStateException("Tidak dapat membuka file APK"))
            }

            val pm = context.packageManager
            val info = pm.getPackageArchiveInfo(tempFile.absolutePath, 0)
                ?: return@withContext Result.failure(IllegalArgumentException("File bukan APK valid"))
            info.applicationInfo?.sourceDir = tempFile.absolutePath
            info.applicationInfo?.publicSourceDir = tempFile.absolutePath
            val label = info.applicationInfo?.loadLabel(pm)?.toString() ?: info.packageName

            Result.success(
                ApkMetadata(
                    appName = label,
                    packageName = info.packageName,
                    versionName = info.versionName ?: "1.0",
                    splitCount = uris.size,
                    uris = uris
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempFile.delete()
        }
    }

    suspend fun installFromUris(uris: List<Uri>, onProgress: (Float) -> Unit): Result<Unit> =
        withContext(Dispatchers.IO) {
            val pi = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            val sessionId = pi.createSession(params)
            val session = pi.openSession(sessionId)

            try {
                val total = uris.size.coerceAtLeast(1)
                uris.forEachIndexed { index, uri ->
                    val nameHint = uri.lastPathSegment?.lowercase().orEmpty()
                    if (nameHint.endsWith(".apks") || nameHint.endsWith(".xapk") || nameHint.endsWith(".zip")) {
                        extractZipAndWriteSplits(uri, session)
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            session.openWrite("split_$index.apk", 0, -1).use { output ->
                                input.copyTo(output)
                                session.fsync(output)
                            }
                        } ?: throw IllegalStateException("Gagal membaca URI: $uri")
                    }
                    onProgress((index + 1).toFloat() / total)
                }

                commitSession(session, sessionId)
                Result.success(Unit)
            } catch (e: Exception) {
                session.abandon()
                Result.failure(e)
            }
        }

    suspend fun cloneInstalledPackage(packageName: String, onProgress: (Float) -> Unit): Result<Unit> =
        withContext(Dispatchers.IO) {
            val appInfo = try {
                context.packageManager.getApplicationInfo(packageName, 0)
            } catch (e: Exception) {
                return@withContext Result.failure(e)
            }

            val apkFiles = buildList {
                add(File(appInfo.sourceDir))
                appInfo.splitSourceDirs?.forEach { add(File(it)) }
            }

            val pi = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            val sessionId = pi.createSession(params)
            val session = pi.openSession(sessionId)

            try {
                apkFiles.forEachIndexed { idx, file ->
                    FileInputStream(file).use { input ->
                        session.openWrite(file.name, 0, file.length()).use { output ->
                            input.copyTo(output)
                            session.fsync(output)
                        }
                    }
                    onProgress((idx + 1).toFloat() / apkFiles.size.coerceAtLeast(1))
                }
                commitSession(session, sessionId)
                Result.success(Unit)
            } catch (e: Exception) {
                session.abandon()
                Result.failure(e)
            }
        }

    private fun extractZipAndWriteSplits(uri: Uri, session: PackageInstaller.Session) {
        var idx = 0
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".apk")) {
                        session.openWrite("bundle_${idx++}.apk", 0, -1).use { output ->
                            zip.copyTo(output)
                            session.fsync(output)
                        }
                    }
                    entry = zip.nextEntry
                }
            }
        }
        if (idx == 0) {
            throw IllegalArgumentException("Tidak ditemukan file .apk di dalam bundle")
        }
    }

    private fun commitSession(session: PackageInstaller.Session, sessionId: Int) {
        val intent = Intent(context, InstallResultReceiver::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pi = PendingIntent.getBroadcast(context, sessionId, intent, flags)
        session.commit(pi.intentSender)
        session.close()
    }
}
