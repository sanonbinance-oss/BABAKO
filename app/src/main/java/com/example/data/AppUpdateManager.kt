package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class AvailableUpdate(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkFileName: String,
    val sizeBytes: Long
)

sealed interface UpdateInstallResult {
    data object InstallerLaunched : UpdateInstallResult
    data object NeedsInstallPermission : UpdateInstallResult
    data class Error(val message: String) : UpdateInstallResult
}

object AppUpdateManager {
    private const val RELEASES_LIST_URL =
        "https://api.github.com/repos/sanonbinance-oss/BABAKO/releases?per_page=30"
    private const val RELEASE_TAG_PREFIX = "user-v"
    private const val UPDATE_FILE_NAME = "babako-main-update.apk"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun isTrustedGithubHttpsUrl(rawUrl: String): Boolean {
        return try {
            val uri = Uri.parse(rawUrl)
            val host = uri.host?.lowercase() ?: return false
            uri.scheme == "https" && (
                host == "github.com" ||
                    host == "api.github.com" ||
                    host.endsWith(".githubusercontent.com")
                )
        } catch (_: Exception) {
            false
        }
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("user-v").removePrefix("USER-V")
            .removePrefix("admin-v").removePrefix("ADMIN-V")
            .removePrefix("v").removePrefix("V")
        return cleaned.split(".")
            .map { part -> part.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
            .ifEmpty { listOf(0) }
    }

    private fun getInstalledVersion(context: Context): Pair<Int, String> {
        return try {
            @Suppress("DEPRECATION")
            val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode
            }
            val name = pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
            code to name
        } catch (_: Exception) {
            BuildConfig.VERSION_CODE to BuildConfig.VERSION_NAME
        }
    }

    private fun clearCachedApks(context: Context) {
        try {
            val updatesDir = File(context.cacheDir, "updates")
            if (updatesDir.exists()) {
                updatesDir.listFiles()?.forEach { existing ->
                    if (existing.isFile && existing.name.endsWith(".apk", ignoreCase = true)) {
                        existing.delete()
                    }
                }
            }
        } catch (_: Exception) { }
    }

    private fun isRemoteNewer(remoteTag: String, currentVersionName: String, currentVersionCode: Int): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val localParts = parseVersionParts(currentVersionName)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        // Only treat as newer if remote strictly exceeds local versionCode (never trigger loop on equal version)
        val remoteBuild = remoteParts.lastOrNull() ?: 0
        return remoteParts.size >= 3 && remoteBuild > currentVersionCode
    }

    suspend fun checkForUpdate(context: Context): AvailableUpdate? = withContext(Dispatchers.IO) {
        val (installedCode, installedName) = getInstalledVersion(context)
        try {
            val request = Request.Builder()
                .url(RELEASES_LIST_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "BABAKO-Android/$installedName")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val releases = JSONArray(body)
                var targetRelease: JSONObject? = null
                for (i in 0 until releases.length()) {
                    val rel = releases.optJSONObject(i) ?: continue
                    if (rel.optBoolean("draft", false) || rel.optBoolean("prerelease", false)) continue
                    val tag = rel.optString("tag_name", "").trim()
                    if (tag.startsWith(RELEASE_TAG_PREFIX)) {
                        targetRelease = rel
                        break
                    }
                }
                val json = targetRelease ?: run {
                    clearCachedApks(context)
                    return@withContext null
                }
                val tagName = json.optString("tag_name", "").trim()
                if (tagName.isEmpty()) return@withContext null

                if (!isRemoteNewer(tagName, installedName, installedCode)) {
                    clearCachedApks(context)
                    return@withContext null
                }

                val assets = json.optJSONArray("assets") ?: return@withContext null
                var apkUrl = ""
                var apkName = ""
                var apkSize = 0L
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "").trim()
                    val url = asset.optString("browser_download_url", "")
                    val isMainAppApk = name.startsWith("BABAKO-v") &&
                        name.endsWith(".apk") &&
                        !name.contains("admin", ignoreCase = true)
                    if (isMainAppApk && isTrustedGithubHttpsUrl(url)) {
                        apkUrl = url
                        apkName = name
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
                if (apkUrl.isEmpty()) return@withContext null

                val notes = json.optString("body", "").trim()
                    .ifEmpty { "Améliorations de performance et nouvelles fonctionnalités BABAKO." }

                AvailableUpdate(
                    tagName = tagName,
                    versionName = tagName.removePrefix(RELEASE_TAG_PREFIX).removePrefix("v").removePrefix("V"),
                    releaseNotes = notes,
                    apkUrl = apkUrl,
                    apkFileName = apkName,
                    sizeBytes = apkSize
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        update: AvailableUpdate,
        onProgress: (Float) -> Unit
    ): UpdateInstallResult = withContext(Dispatchers.IO) {
        if (!isTrustedGithubHttpsUrl(update.apkUrl)) {
            return@withContext UpdateInstallResult.Error("Source de mise à jour non autorisée.")
        }
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(updatesDir, UPDATE_FILE_NAME)
        // Purge any obsolete cached APK before downloading the verified main app update
        updatesDir.listFiles()?.forEach { existing ->
            if (existing.isFile && existing.name.endsWith(".apk", ignoreCase = true)) {
                existing.delete()
            }
        }

        try {
            val request = Request.Builder()
                .url(update.apkUrl)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "BABAKO-Android/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateInstallResult.Error("Téléchargement impossible pour le moment.")
                }
                val body = response.body
                    ?: return@withContext UpdateInstallResult.Error("Fichier de mise à jour vide.")
                val totalLength = body.contentLength().takeIf { it > 0 } ?: update.sizeBytes
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalLength > 0) {
                                val pct = (downloaded.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
                                onProgress(pct)
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (!apkFile.exists() || apkFile.length() == 0L) {
                return@withContext UpdateInstallResult.Error("Le fichier téléchargé est incomplet.")
            }

            withContext(Dispatchers.Main) {
                launchApkInstaller(context, apkFile)
            }
        } catch (_: Exception) {
            UpdateInstallResult.Error("Erreur réseau lors du téléchargement de la mise à jour.")
        }
    }

    fun launchPendingApkIfAvailable(context: Context): UpdateInstallResult {
        val apkFile = File(File(context.cacheDir, "updates"), UPDATE_FILE_NAME)
        if (!apkFile.exists() || apkFile.length() == 0L) {
            return UpdateInstallResult.Error("Aucun fichier de mise à jour trouvé.")
        }
        return launchApkInstaller(context, apkFile)
    }

    private fun extractSigningDigests(pkgInfo: PackageInfo): Set<String> {
        val digest = MessageDigest.getInstance("SHA-256")
        val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pkgInfo.signingInfo ?: return emptySet()
            if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.signatures
        } ?: return emptySet()

        return rawSignatures.map { sig ->
            digest.digest(sig.toByteArray()).joinToString("") { "%02X".format(it) }
        }.toSet()
    }

    private fun validateDownloadedApk(context: Context, apkFile: File): String? {
        return try {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            @Suppress("DEPRECATION")
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return "Le fichier de mise à jour est corrompu ou incomplet."

            if (archiveInfo.packageName != context.packageName) {
                return "Mise à jour incompatible (identifiant d'application différent)."
            }

            val (installedCode, _) = getInstalledVersion(context)
            val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.versionCode
            }
            if (archiveCode < installedCode) {
                return "Cette mise à jour est plus ancienne que la version installée."
            }

            @Suppress("DEPRECATION")
            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val installedCerts = extractSigningDigests(installedInfo)
            val archiveCerts = extractSigningDigests(archiveInfo)
            if (installedCerts.isNotEmpty() && archiveCerts.isNotEmpty() && installedCerts.intersect(archiveCerts).isEmpty()) {
                return "Signature différente de la version installée. Désinstallez cette ancienne version puis installez la nouvelle une seule fois : les prochaines mises à jour seront automatiques."
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun launchApkInstaller(context: Context, apkFile: File): UpdateInstallResult {
        validateDownloadedApk(context, apkFile)?.let { reason ->
            return UpdateInstallResult.Error(reason)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            try {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settingsIntent)
            } catch (_: Exception) {
                // Ignore si les paramètres système ne peuvent pas s'ouvrir directement
            }
            return UpdateInstallResult.NeedsInstallPermission
        }

        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            UpdateInstallResult.InstallerLaunched
        } catch (_: Exception) {
            UpdateInstallResult.Error("Impossible d'ouvrir l'installeur Android.")
        }
    }
}
