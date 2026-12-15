package com.youssef.kora.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.youssef.kora.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * The one-tap update: download the release APK, prove it is this app signed with this app's own
 * certificate, then hand it to the system installer. Nothing installs without the phone's own
 * confirmation, and a tampered or truncated download never reaches the installer at all.
 */
class ApkInstaller(private val context: Context) {

    sealed interface Result {
        /** The system installer is open; he taps install once. */
        data class InstallerOpened(val file: File) : Result

        /** Android will not install from this app until he allows it in Settings. */
        data class NeedsPermission(val file: File) : Result

        data class Failed(val reason: Reason) : Result
    }

    enum class Reason { Download, NotOurPackage, WrongCertificate, NotNewer, NoInstaller }

    /** A download is a big transfer: it gets a hard five-minute ceiling of its own. */
    private val downloadClient = Http.client.newBuilder()
        .callTimeout(5, TimeUnit.MINUTES)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun permissionIntent(): Intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    suspend fun downloadAndInstall(apkUrl: String, version: String, onProgress: (Int) -> Unit): Result {
        val file = try {
            download(apkUrl, version, onProgress)
        } catch (failure: Throwable) {
            Log.d("KoraUpdate", "download failed")
            return Result.Failed(Reason.Download)
        }
        val problem = verify(file)
        if (problem != null) {
            Log.d("KoraUpdate", "refused: $problem")
            file.delete()
            return Result.Failed(problem)
        }
        if (!canInstall()) return Result.NeedsPermission(file)
        return if (open(file)) Result.InstallerOpened(file) else Result.Failed(Reason.NoInstaller)
    }

    /** Opens the system installer for an already verified file. */
    fun open(file: File): Boolean = try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (failure: Throwable) {
        Log.d("KoraUpdate", "installer refused")
        false
    }

    private suspend fun download(url: String, version: String, onProgress: (Int) -> Unit): File =
        withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, "updates").apply { mkdirs() }
            directory.listFiles()?.forEach { it.delete() }
            val target = File(directory, "kora-$version.apk")
            val request = Request.Builder().url(url).header("User-Agent", Http.USER_AGENT).build()
            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("http ${response.code}")
                val body = response.body ?: throw IOException("empty body")
                val total = body.contentLength()
                body.byteStream().use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var read = 0L
                        var lastPercent = -1
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            read += count
                            if (total > 0) {
                                val percent = (read * 100 / total).toInt()
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    onProgress(percent)
                                }
                            }
                        }
                    }
                }
            }
            if (target.length() == 0L) throw IOException("empty file")
            target
        }

    /** Null when the file is safe to install; otherwise why it is not. */
    private fun verify(file: File): Reason? {
        val archive = context.packageManager.getPackageArchiveInfo(file.absolutePath, flags())
            ?: return Reason.NotOurPackage
        if (archive.packageName != context.packageName) return Reason.NotOurPackage

        val installed = runCatching {
            context.packageManager.getPackageInfo(context.packageName, flags())
        }.getOrNull() ?: return Reason.WrongCertificate

        val installedCerts = signers(installed).map(::sha256).toSet()
        val archiveCerts = signers(archive).map(::sha256).toSet()
        if (archiveCerts.isEmpty() || !installedCerts.containsAll(archiveCerts)) {
            return Reason.WrongCertificate
        }
        if (versionCode(archive) <= versionCode(installed)) return Reason.NotNewer
        return null
    }

    @Suppress("DEPRECATION")
    private fun flags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES
        else PackageManager.GET_SIGNATURES

    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): List<Signature> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return info.signingInfo?.apkContentsSigners?.toList().orEmpty()
        }
        return info.signatures?.toList().orEmpty()
    }

    @Suppress("DEPRECATION")
    private fun versionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong()

    private fun sha256(signature: Signature): String =
        MessageDigest.getInstance("SHA-256")
            .digest(signature.toByteArray())
            .joinToString("") { byte -> "%02x".format(byte) }
}
