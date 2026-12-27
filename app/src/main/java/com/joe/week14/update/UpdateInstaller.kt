package com.joe.week14.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import com.joe.week14.logic.NewVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.resume

/** What happened after the update was given to Android. When it works, Android closes the app, so there is no answer then. */
enum class InstallResult { CANCELLED, FAILED }

/** Downloads the file of a new version, checks it, and gives it to Android. */
class UpdateInstaller(private val context: Context) {

    private val packages = context.packageManager
    private val file = File(context.cacheDir, "update.apk")

    /** The student has to allow this once in the phone's settings. */
    fun isAllowed(): Boolean = packages.canRequestPackageInstalls()

    fun removeDownload() {
        file.delete()
    }

    /** [onProgress] gets a number from 0 to 1. Throws an IOException when the file did not arrive whole. */
    suspend fun download(version: NewVersion, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val fingerprint = MessageDigest.getInstance("SHA-256")
        val connection = URL(version.address).openConnection() as HttpURLConnection
        connection.connectTimeout = MAX_WAIT_MS
        connection.readTimeout = MAX_WAIT_MS
        try {
            var received = 0L
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val part = ByteArray(64 * 1024)
                    while (true) {
                        ensureActive() // stops here after a tap on Cancel
                        val count = input.read(part)
                        if (count < 0) break
                        received += count
                        if (received > version.size) throw IOException("The file is too big")
                        fingerprint.update(part, 0, count)
                        output.write(part, 0, count)
                        onProgress(received.toFloat() / version.size)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        val sha256 = fingerprint.digest().joinToString("") { "%02x".format(it) }
        if (sha256 != version.sha256) throw IOException("The file is damaged")
    }

    /**
     * True when the downloaded file really is a newer Kampus Kaki, signed with the same key as this app.
     * Android checks the key again by itself, and never replaces an app by one with another key.
     */
    suspend fun isRealUpdate(): Boolean = withContext(Dispatchers.IO) {
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val update = packages.getPackageArchiveInfo(file.path, flags) ?: return@withContext false
        val installed = packages.getPackageInfo(context.packageName, flags)
        update.packageName == installed.packageName &&
            update.longVersionCode > installed.longVersionCode &&
            keysOf(update).isNotEmpty() && keysOf(update) == keysOf(installed)
    }

    private fun keysOf(app: PackageInfo): Set<String> =
        app.signingInfo?.apkContentsSigners.orEmpty().map { it.toCharsString() }.toSet()

    /** Android may first ask the student "Do you want to update this app?". */
    suspend fun install(): InstallResult {
        val installer = packages.packageInstaller
        val settings = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        settings.setAppPackageName(context.packageName)
        settings.setSize(file.length())
        // An app may update itself without a question, if Android agrees
        settings.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)

        val sessionId = try {
            withContext(Dispatchers.IO) { copyInto(installer, installer.createSession(settings)) }
        } catch (error: IOException) {
            return InstallResult.FAILED // for example when the phone is full
        }
        return waitForAndroid(installer, sessionId)
    }

    /** Gives the file to Android. Nothing is installed yet. */
    private fun copyInto(installer: PackageInstaller, sessionId: Int): Int {
        installer.openSession(sessionId).use { session ->
            session.openWrite("update", 0, file.length()).use { output ->
                file.inputStream().use { it.copyTo(output) }
                session.fsync(output)
            }
        }
        return sessionId
    }

    private suspend fun waitForAndroid(installer: PackageInstaller, sessionId: Int): InstallResult =
        suspendCancellableCoroutine { waiting ->
            val action = "${context.packageName}.UPDATE_RESULT"
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (!waiting.isActive) return // the student tapped Cancel
                    when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
                        PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                            val question = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                            context.startActivity(question?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            return // the real answer comes after the student chose
                        }
                        PackageInstaller.STATUS_SUCCESS -> return // Android closes this app and puts the new one in its place
                        PackageInstaller.STATUS_FAILURE_ABORTED -> waiting.resume(InstallResult.CANCELLED)
                        else -> waiting.resume(InstallResult.FAILED)
                    }
                    context.unregisterReceiver(this)
                }
            }
            context.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_NOT_EXPORTED)
            waiting.invokeOnCancellation {
                runCatching { context.unregisterReceiver(receiver) }
                runCatching { installer.abandonSession(sessionId) }
            }
            // Android writes its answer into this intent, so it must be changeable. Only this app can receive it.
            val answer = PendingIntent.getBroadcast(
                context, sessionId, Intent(action).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            installer.openSession(sessionId).use { it.commit(answer.intentSender) }
        }
}
