package me.kavishdevar.librepods.data.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.kavishdevar.librepods.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

/**
 * Lovi Pods' independent public-release channel. No account data or Bluetooth
 * telemetry is transmitted. APKs must match the installed signing certificate.
 */
object LoviUpdateManager {
    data class Release(val name: String, val code: Long, val asset: String, val sha: String, val bytes: Long, val tag: String)
    data class State(val message: String = "Check for a newer Lovi Pods release.", val release: Release? = null,
                     val busy: Boolean = false, val progress: Int? = null, val ready: Boolean = false)
    private val mutable = MutableStateFlow(State())
    val state = mutable.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private const val repo = "grouchomarxc137-star/android-apps"
    private const val maxApk = 150L * 1024 * 1024
    private val tagPattern = Regex("lovi-pods-v([0-9]+\\.[0-9]+\\.[0-9]+)")
    private val shaPattern = Regex("[0-9a-f]{64}")

    fun maybeCheck(context: Context) {
        val p = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (p.getBoolean("lovi_auto_update_check", true) &&
            System.currentTimeMillis() - p.getLong("lovi_last_update_check", 0) > 86400000L) {
            check(context, true)
        }
    }

    @Synchronized fun check(context: Context, notify: Boolean = false) {
        if (mutable.value.busy) return
        val app = context.applicationContext
        mutable.value = State("Checking for updates…", busy = true)
        scope.launch {
            try {
                var best: Release? = null
                for (page in 1..5) {
                    val releases = JSONArray(readText("https://api.github.com/repos/$repo/releases?per_page=100&page=$page", 4L * 1024 * 1024))
                    for (i in 0 until releases.length()) {
                        val item = releases.getJSONObject(i)
                        val tag = item.getString("tag_name")
                        val name = tagPattern.matchEntire(tag)?.groupValues?.get(1) ?: continue
                        if (item.optBoolean("draft") || item.optBoolean("prerelease")) continue
                        val apk = "Lovi-Pods-$name.apk"
                        val assets = item.getJSONArray("assets")
                        val names = (0 until assets.length()).map { assets.getJSONObject(it).getString("name") }
                        if (apk !in names || "lovi-pods-update.json" !in names) continue
                        val metadata = JSONObject(readText(assetUrl(tag, "lovi-pods-update.json"), 65536))
                        val code = metadata.getLong("versionCode")
                        val sha = metadata.getString("sha256").lowercase()
                        val size = metadata.getLong("size")
                        if (metadata.getString("versionName") != name || !shaPattern.matches(sha) || size !in 1..maxApk) continue
                        if (best == null || code > best.code) best = Release(name, code, apk, sha, size, tag)
                    }
                    if (releases.length() < 100) break
                }
                app.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
                    .putLong("lovi_last_update_check", System.currentTimeMillis()).apply()
                val available = best
                mutable.value = when {
                    available == null -> State("No Lovi Pods releases have been published on this channel yet.")
                    available.code <= BuildConfig.VERSION_CODE -> State("Lovi Pods is up to date.")
                    else -> State("Version ${available.name} is available.", release = available)
                }
                if (notify && available != null && available.code > BuildConfig.VERSION_CODE) {
                    withContext(Dispatchers.Main) { Toast.makeText(app, "Lovi Pods ${available.name} is available in Settings.", Toast.LENGTH_LONG).show() }
                }
            } catch (e: Exception) {
                mutable.value = State("Could not check for updates. Check your connection and try again.")
            }
        }
    }

    @Synchronized fun downloadAndInstall(context: Context) {
        val current = mutable.value
        val release = current.release ?: return
        if (current.busy) return
        val app = context.applicationContext
        if (!app.packageManager.canRequestPackageInstalls()) {
            mutable.value = current.copy(message = "Allow Lovi Pods to install updates, then tap Download & install again.")
            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
        mutable.value = current.copy(message = "Preparing update…", busy = true, progress = 0)
        scope.launch {
            val directory = File(app.cacheDir, "lovi-updates")
            directory.mkdirs()
            val file = File(directory, release.asset)
            val part = File(directory, "download.part")
            try {
                if (!file.isFile || file.length() != release.bytes || digest(file) != release.sha) {
                    directory.listFiles()?.forEach { it.delete() }
                    val conn = connect(assetUrl(release.tag, release.asset))
                    try {
                        var count = 0L
                        conn.inputStream.use { input -> part.outputStream().use { out ->
                            val buffer = ByteArray(65536)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                count += n
                                require(count <= release.bytes && count <= maxApk)
                                out.write(buffer, 0, n)
                                val percent = (100 * count / release.bytes).toInt()
                                if (percent != mutable.value.progress) mutable.value = State("Downloading update…", release, true, percent)
                            }
                        } }
                        require(count == release.bytes && digest(part) == release.sha) { "Download integrity check failed." }
                        require(part.renameTo(file))
                    } finally { conn.disconnect() }
                }
                val pm = app.packageManager
                val installed = pm.getPackageInfo(app.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val incoming = pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
                    ?: error("Invalid APK.")
                val signers = installed.signingInfo?.apkContentsSigners?.toSet() ?: error("Missing installed signer.")
                require(incoming.packageName == app.packageName &&
                    incoming.longVersionCode == release.code && incoming.longVersionCode > installed.longVersionCode &&
                    incoming.versionName == release.name &&
                    incoming.signingInfo?.apkContentsSigners?.toSet() == signers) { "Update signature or version does not match." }
                mutable.value = State("Update verified. Confirm installation in Android.", release, ready = true)
                withContext(Dispatchers.Main) {
                    val uri = FileProvider.getUriForFile(app, "${app.packageName}.provider", file)
                    context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            } catch (e: Exception) {
                part.delete()
                file.delete()
                mutable.value = State("Update was not installed. Download or verification failed; please try again.", release)
            }
        }
    }

    private fun assetUrl(tag: String, asset: String): String = "https://github.com/$repo/releases/download/$tag/$asset"
    private fun connect(address: String): HttpsURLConnection {
        var url = URL(address)
        repeat(6) {
            val host = url.host.lowercase()
            require(url.protocol == "https" && url.userInfo == null &&
                (host == "api.github.com" || host == "github.com" || host.endsWith(".githubusercontent.com")))
            val conn = url.openConnection() as HttpsURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 15000
            conn.readTimeout = 25000
            conn.setRequestProperty("User-Agent", "LoviPods/${BuildConfig.VERSION_NAME}")
            val status = conn.responseCode
            if (status in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                require(!location.isNullOrBlank())
                url = URL(url, location)
            } else if (status == 200) return conn
            else { conn.disconnect(); error("HTTP $status") }
        }
        error("Too many redirects")
    }
    private fun readText(address: String, max: Long): String {
        val conn = connect(address)
        try {
            return conn.inputStream.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val bytes = ByteArray(8192)
                var total = 0L
                while (true) {
                    val n = stream.read(bytes)
                    if (n < 0) break
                    total += n
                    require(total <= max)
                    out.write(bytes, 0, n)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } finally { conn.disconnect() }
    }
    private fun digest(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val bytes = ByteArray(65536)
            while (true) {
                val n = input.read(bytes)
                if (n < 0) break
                digest.update(bytes, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
