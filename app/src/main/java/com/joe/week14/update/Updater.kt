package com.joe.week14.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.joe.week14.logic.NewVersion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

/** What the update is doing now. */
enum class UpdateStep { WAITING, DOWNLOADING, INSTALLING }

/** Finds a new version and installs it when the student taps Update. The screens show what is in here. */
class Updater(
    private val context: Context,
    private val scope: CoroutineScope,
    private val check: UpdateCheck = UpdateCheck(context),
    private val installer: UpdateInstaller = UpdateInstaller(context),
) {
    /** "Kaki Test" is another app with its own name, so a release cannot update it. */
    private val canUpdate = !context.packageName.endsWith(".test")

    val installedVersion: String = check.installedVersion

    var newVersion by mutableStateOf(if (canUpdate) check.lastFound() else null)
        private set
    var step by mutableStateOf(UpdateStep.WAITING)
        private set
    var progress by mutableStateOf(0f)
        private set

    /** A problem, or the answer to "Check for updates". */
    var message by mutableStateOf<String?>(null)
        private set
    var isChecking by mutableStateOf(false)
        private set
    private var hiddenVersion by mutableStateOf(check.hiddenVersion)

    /** After "Later", the update only shows in Settings, until there is an even newer one. */
    val isOnHomeScreen: Boolean get() = newVersion != null && newVersion?.name != hiddenVersion

    /** The first time, Android asks the student to allow installs from this app. */
    fun needsPermission(): Boolean = !installer.isAllowed()

    private var isWaitingForPermission = false
    private val isAppOpen = MutableStateFlow(false)
    private var job: Job? = null

    init {
        installer.removeDownload() // left over from the last update
    }

    fun onAppOpened() {
        isAppOpen.value = true
        if (isWaitingForPermission) {
            isWaitingForPermission = false
            if (installer.isAllowed()) update() else message = "To update, Kampus Kaki must be allowed to install apps."
        } else if (canUpdate && step == UpdateStep.WAITING) {
            look(isAsked = false)
        }
    }

    fun onAppLeft() {
        isAppOpen.value = false
    }

    /** The button in Settings. */
    fun checkNow() {
        if (canUpdate) look(isAsked = true) else message = "The test app is updated by hand."
    }

    private fun look(isAsked: Boolean) {
        if (isChecking) return
        isChecking = true
        if (isAsked) message = null
        scope.launch {
            try {
                newVersion = check.findNewVersion()
                if (isAsked && newVersion == null) message = "You have the newest version."
            } catch (error: IOException) {
                // Nobody asked for the check when the app opens, so it stays quiet and tries again next time
                if (isAsked) message = "Could not check. Look at your internet, then try again."
            }
            isChecking = false
        }
    }

    fun hide() {
        check.hiddenVersion = newVersion?.name
        hiddenVersion = newVersion?.name
    }

    fun update() {
        val version = newVersion ?: return
        if (step != UpdateStep.WAITING) return // tapped twice
        message = null
        if (!installer.isAllowed()) {
            isWaitingForPermission = true
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return // goes on in onAppOpened, when the student comes back
        }
        progress = 0f
        step = UpdateStep.DOWNLOADING
        job = scope.launch {
            message = try {
                downloadAndInstall(version)
            } catch (error: IOException) {
                "The download did not work. Look at your internet, then try again."
            }
            installer.removeDownload()
            step = UpdateStep.WAITING
        }
    }

    /** Gives a message when it did not work, or null when the student said no. */
    private suspend fun downloadAndInstall(found: NewVersion): String? {
        // The file on GitHub can be replaced after the card was shown, so ask for its size and fingerprint again
        val version = check.findDetails() ?: return "This update is not on GitHub any more."
        if (version != found) newVersion = version
        installer.download(version) { progress = it }
        if (!installer.isRealUpdate()) return "This file is not a real Kampus Kaki update, so it was not installed."
        step = UpdateStep.INSTALLING
        isAppOpen.first { it } // Android can only show its question while the app is open
        return when (installer.install()) {
            InstallResult.CANCELLED -> null
            InstallResult.FAILED -> "Android could not install the update. Try again."
        }
    }

    fun cancel() {
        job?.cancel()
        installer.removeDownload()
        step = UpdateStep.WAITING
    }
}
