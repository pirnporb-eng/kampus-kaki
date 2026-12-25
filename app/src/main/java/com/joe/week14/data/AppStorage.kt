package com.joe.week14.data

import android.content.Context
import android.util.AtomicFile
import com.joe.week14.logic.freshData
import com.joe.week14.logic.mergeData
import com.joe.week14.sync.LastSyncFile
import java.io.File

/**
 * Saves and loads the app's data on the phone. No internet is needed. (Online sync is in "sync".)
 *
 * Every account has its own file, so two accounts on one phone never mix:
 *   week14.json            someone who uses the app without an account
 *   accounts/<id>.json     one file for each account that signed in on this phone
 *   accounts/open.txt      the id of the account whose file is open now (empty: no account)
 */
class AppStorage(context: Context) {

    private val lastSync = LastSyncFile(context)
    private val noAccountFile = File(context.filesDir, "week14.json")
    private val accountsFolder = File(context.filesDir, "accounts").apply { mkdirs() }
    private val openFile = File(accountsFolder, "open.txt")

    init {
        if (!openFile.exists()) moveOldData()
    }

    /** The account whose data is open. It stays open if Google signs the student out by itself. */
    val openAccountId: String?
        get() = if (openFile.exists()) read(openFile).ifEmpty { null } else null

    fun load(): AppData = loadFrom(fileOf(openAccountId)) ?: freshData

    fun save(data: AppData) = write(fileOf(openAccountId), appDataToJson(data))

    /** Opens the data of this account, and puts the data of the account before it away. */
    fun openAccount(id: String): AppData {
        if (openAccountId == id) return load()

        val accountData = loadFrom(fileOf(id))
        // The next sync compares with the last one. With no data here, that would look like the student
        // deleted everything, so forget it. Then the online copy comes back.
        if (accountData == null) lastSync.forget(id)

        // Things made without an account move into the account
        val withoutAccount = if (openAccountId == null) loadFrom(noAccountFile) else null
        val data = when {
            withoutAccount == null -> accountData ?: freshData
            accountData == null -> withoutAccount
            else -> mergeData(base = null, phone = withoutAccount, online = accountData)
        }

        // The new file must be ready before it is opened, in case the phone dies in between
        write(fileOf(id), appDataToJson(data))
        write(openFile, id)
        AtomicFile(noAccountFile).delete()
        return data
    }

    /** For signing out. The account's file stays here, with any changes that are not online yet. */
    fun closeAccount() {
        AtomicFile(noAccountFile).delete()
        write(openFile, "")
    }

    /** Before version 1.6 there was one file for everybody. It belongs to the account that synced last. */
    private fun moveOldData() {
        val id = lastSync.newestAccountId()
        if (id != null && noAccountFile.exists()) {
            write(fileOf(id), read(noAccountFile))
            write(openFile, id)
            AtomicFile(noAccountFile).delete()
        } else {
            write(openFile, "")
        }
    }

    private fun fileOf(id: String?): File = if (id == null) noAccountFile else File(accountsFolder, "$id.json")

    private fun loadFrom(file: File): AppData? = if (file.exists()) appDataFromJson(read(file)) else null

    private fun read(file: File): String = AtomicFile(file).readFully().decodeToString()
}

/** AtomicFile keeps the old file safe if the phone dies in the middle of a save. */
fun write(file: File, text: String) {
    val atomicFile = AtomicFile(file)
    val stream = atomicFile.startWrite()
    try {
        stream.write(text.encodeToByteArray())
        atomicFile.finishWrite(stream)
    } catch (error: Exception) {
        atomicFile.failWrite(stream)
        throw error
    }
}
