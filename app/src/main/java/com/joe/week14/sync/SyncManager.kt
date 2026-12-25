package com.joe.week14.sync

import com.joe.week14.data.AppData
import com.joe.week14.data.appDataFromJson
import com.joe.week14.data.appDataToJson
import com.joe.week14.logic.mergeData

enum class SyncStatus(val isProblem: Boolean = false) {
    SIGNED_OUT, SYNCING, SYNCED, NO_INTERNET(isProblem = true), APP_TOO_OLD(isProblem = true), FAILED(isProblem = true)
}

/**
 * Keeps the phone and the online copy the same. The phone always has everything, so the app
 * works without internet and catches up later.
 */
class SyncManager(
    private val lastSync: LastSync,
    private val readPhone: () -> AppData,
    private val savePhone: (AppData) -> Unit,
    private val onLoaded: () -> Unit, // the online data is on the phone now
    private val onStatus: (SyncStatus) -> Unit,
) {
    private var userId: String? = null
    private var online: OnlineCopy? = null
    private var isBusy = false
    private var mustRunAgain = false

    fun start(userId: String, online: OnlineCopy) {
        stop()
        this.userId = userId
        this.online = online
        restart()
    }

    fun stop() {
        online?.stopWatching()
        online = null
        userId = null
        isBusy = false
        mustRunAgain = false
        onStatus(SyncStatus.SIGNED_OUT)
    }

    /** Closes the connection while the app is not on the screen, to save battery. [restart] opens it again. */
    fun pause() {
        online?.stopWatching()
    }

    /** Also called when the app is opened again, because watching stops after an error or [pause]. */
    fun restart() {
        val online = online ?: return
        // A sync that is still running shows its own error, so only show this one when nothing runs
        online.watch(onChange = ::syncNow, onError = { if (this.online === online && !isBusy) onStatus(statusFor(it)) })
        syncNow()
    }

    fun syncNow() {
        val userId = userId ?: return
        val online = online ?: return
        if (isBusy) {
            mustRunAgain = true
            return
        }
        isBusy = true
        mustRunAgain = false
        onStatus(SyncStatus.SYNCING)

        val phoneBefore = readPhone()
        val base = lastSync.load(userId)
        online.update(
            merge = { onlineText ->
                val onlineData = if (onlineText == null) null else appDataFromJson(onlineText)
                val merged = if (onlineData == null) phoneBefore else mergeData(base, phoneBefore, onlineData)
                // Keep the same text when nothing changed, so that nothing is saved again
                if (merged == onlineData && onlineText != null) onlineText else appDataToJson(merged)
            },
            onDone = { text ->
                // Do nothing if the student signed out while we were waiting
                if (this.online === online) finish(userId, phoneBefore, appDataFromJson(text))
            },
            onError = { error ->
                if (this.online === online) {
                    isBusy = false
                    mustRunAgain = false
                    onStatus(statusFor(error))
                }
            },
        )
    }

    private fun finish(userId: String, phoneBefore: AppData, merged: AppData) {
        // The student may have changed something while we were waiting, so merge that in too
        val phoneNow = readPhone()
        val newPhone = if (phoneNow == phoneBefore) merged else mergeData(phoneBefore, phoneNow, merged)

        // Save the phone first. If the phone dies in between, the next sync still loses nothing.
        if (newPhone != phoneNow) savePhone(newPhone)
        lastSync.save(userId, merged)
        onLoaded()

        isBusy = false
        if (mustRunAgain || readPhone() != merged) syncNow() else onStatus(SyncStatus.SYNCED)
    }

    private fun statusFor(error: Exception): SyncStatus = when (error) {
        is NoInternetException -> SyncStatus.NO_INTERNET
        is AppTooOldException -> SyncStatus.APP_TOO_OLD
        else -> SyncStatus.FAILED
    }
}
