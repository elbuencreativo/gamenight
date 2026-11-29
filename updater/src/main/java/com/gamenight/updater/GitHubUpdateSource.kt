package com.gamenight.updater

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.gamenight.shared.update.UPDATE_MANIFEST_URL
import com.gamenight.shared.update.UpdateApp
import com.gamenight.shared.update.UpdateInfo
import com.gamenight.shared.update.UpdateStatus
import com.gamenight.shared.update.checksumMatches
import com.gamenight.shared.update.decideUpdate
import com.gamenight.shared.update.parseUpdateManifest
import com.gamenight.shared.update.sha256Hex
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Portado de Vesper: consulta update.json en GitHub Releases, descarga el APK verificando su checksum e instala. */
class GitHubUpdateSource(
    private val context: Context,
    private val app: UpdateApp,
    private val manifestUrl: String = UPDATE_MANIFEST_URL,
) : UpdateSource {

    override suspend fun check(currentCode: Int): UpdateStatus = withContext(Dispatchers.IO) {
        runCatching { decideUpdate(currentCode, parseUpdateManifest(fetchText(manifestUrl), app)) }.getOrDefault(UpdateStatus.Failed)
    }

    override suspend fun download(info: UpdateInfo): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val bytes = open(info.apkUrl).use { it.readBytes() }
            if (bytes.size > MAX_APK_BYTES || !checksumMatches(info.sha256, sha256Hex(bytes))) return@runCatching null
            File(dir, "update.apk").also { it.writeBytes(bytes) }
        }.getOrNull()
    }

    override fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    override fun openInstallPermission() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: ActivityNotFoundException) {
        }
    }

    override fun install(apk: File): Boolean = try {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        if (Build.VERSION.SDK_INT >= 33) params.setPackageSource(PackageInstaller.PACKAGE_SOURCE_STORE)
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("gamenight.apk", 0, apk.length()).use { out -> input.copyTo(out); session.fsync(out) }
            }
            val result = Intent(context, InstallResultReceiver::class.java).setPackage(context.packageName)
            val pending = PendingIntent.getBroadcast(context, id, result, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            session.commit(pending.intentSender)
        }
        true
    } catch (_: java.io.IOException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun fetchText(url: String): String = open(url).use { it.readBytes().toString(Charsets.UTF_8) }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).run {
        connectTimeout = TIMEOUT_MS; readTimeout = TIMEOUT_MS
        instanceFollowRedirects = true
        if (responseCode != HttpURLConnection.HTTP_OK) throw java.io.IOException("HTTP $responseCode")
        inputStream
    }

    private companion object {
        const val TIMEOUT_MS = 15_000
        const val MAX_APK_BYTES = 150 * 1024 * 1024
    }
}

/** versionCode instalado. */
fun installedVersionCode(context: Context): Int =
    context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt()

fun installedVersionName(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
