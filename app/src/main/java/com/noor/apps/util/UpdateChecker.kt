package com.noor.apps.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * In-app update system (INVENTORY.md §11). Manifest format:
 * {versionCode, versionName, apkUrl, sizeBytes, sha256, changelogBn, changelogEn}.
 * An update exists only when versionCode > installed. Install is refused unless
 * the SHA-256 matches AND the archive package == com.noor.apps AND the archive
 * versionCode == manifest versionCode.
 * INTERNET is used ONLY here; everything else in the app works offline.
 */
object UpdateChecker {
    const val GITHUB_MANIFEST = "https://raw.githubusercontent.com/dxbd6/amalOS/main/noor-update.json"
    const val VERCEL_MANIFEST = "https://amalos-updates.vercel.app/noor-update.json"
    const val WEBSITE_MANIFEST = "https://www.bdomar.com/amalos/noor-update.json"
    const val PACKAGE_NAME = "com.noor.apps"

    data class Manifest(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
        val sizeBytes: Long,
        val sha256: String,
        val changelogBn: String,
        val changelogEn: String
    )

    fun manifestUrlFor(source: String, websiteUrl: String): String = when (source) {
        "vercel" -> VERCEL_MANIFEST
        "website" -> websiteUrl.ifBlank { WEBSITE_MANIFEST }
        else -> GITHUB_MANIFEST
    }

    fun installedVersionCode(context: Context): Int {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            @Suppress("DEPRECATION")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                info.versionCode
            }
        } catch (e: Exception) {
            0
        }
    }

    fun installedVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    /** Returns the manifest when a newer version exists, null when up to date
     * or when the check fails (never throws). */
    suspend fun checkForUpdate(context: Context, manifestUrl: String): Manifest? =
        withContext(Dispatchers.IO) {
            try {
                val url = URL(manifestUrl)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 20_000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                }
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val manifest = Manifest(
                    versionCode = json.optInt("versionCode", 0),
                    versionName = json.optString("versionName", ""),
                    apkUrl = json.optString("apkUrl", ""),
                    sizeBytes = json.optLong("sizeBytes", 0L),
                    sha256 = json.optString("sha256", ""),
                    changelogBn = json.optString("changelogBn", ""),
                    changelogEn = json.optString("changelogEn", "")
                )
                if (manifest.versionCode <= installedVersionCode(context)) return@withContext null
                if (manifest.apkUrl.isBlank() || manifest.sha256.isBlank()) return@withContext null
                manifest
            } catch (e: Exception) {
                null
            }
        }

    /** Downloads the APK to cacheDir/noor-update.apk with progress 0..100. */
    suspend fun downloadApk(apkUrl: String, destFile: File, onProgress: (Int) -> Unit): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val url = URL(apkUrl)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 30_000
                    requestMethod = "GET"
                }
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext false
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { out ->
                        val buf = ByteArray(8192)
                        var read: Int
                        var done = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                            done += read
                            if (total > 0) onProgress(((done * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
                true
            } catch (e: Exception) {
                false
            }
        }

    /** SHA-256 + package + versionCode verification. Refuses anything that
     * does not match the manifest exactly. */
    fun verifyDownloadedApk(context: Context, file: File, manifest: Manifest): Boolean {
        if (!file.exists() || file.length() != manifest.sizeBytes && manifest.sizeBytes > 0) {
            // Size mismatch is a hard refusal when the manifest states a size.
            if (manifest.sizeBytes > 0 && file.length() != manifest.sizeBytes) return false
        }
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            var read: Int
            while (input.read(buf).also { read = it } != -1) digest.update(buf, 0, read)
        }
        val sha = digest.digest().joinToString("") { "%02x".format(it) }
        if (!sha.equals(manifest.sha256, ignoreCase = true)) return false
        val archive = context.packageManager.getPackageArchiveInfo(
            file.absolutePath, PackageManager.GET_META_DATA
        ) ?: return false
        if (archive.packageName != PACKAGE_NAME) return false
        @Suppress("DEPRECATION")
        val code = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            archive.longVersionCode.toInt()
        } else {
            archive.versionCode
        }
        return code == manifest.versionCode
    }

    fun installApk(context: Context, file: File) {
        val uri: Uri = FileProvider.getUriForFile(context, "$PACKAGE_NAME.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    fun openUnknownSourcesSettings(context: Context) {
        try {
            val intent = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:$PACKAGE_NAME")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            context.startActivity(
                Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
