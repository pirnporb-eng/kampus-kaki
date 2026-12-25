package com.joe.week14.sync

import android.content.Context
import android.util.AtomicFile
import com.joe.week14.data.AppData
import com.joe.week14.data.appDataFromJson
import com.joe.week14.data.appDataToJson
import com.joe.week14.data.write
import java.io.File

/** Remembers how the data looked at the last sync of each account. See logic/Merge.kt for why. */
interface LastSync {
    fun load(userId: String): AppData?
    fun save(userId: String, data: AppData)
}

class LastSyncFile(context: Context) : LastSync {

    private val folder = File(context.filesDir, "sync").apply { mkdirs() }

    private fun file(userId: String) = File(folder, "$userId.json")

    override fun load(userId: String): AppData? {
        if (!file(userId).exists()) return null
        return try {
            appDataFromJson(AtomicFile(file(userId)).readFully().decodeToString())
        } catch (error: Exception) {
            null // cannot be read, so sync like the first time, which keeps the things from both sides
        }
    }

    override fun save(userId: String, data: AppData) = write(file(userId), appDataToJson(data))

    fun forget(userId: String) = AtomicFile(file(userId)).delete()

    /** The account that synced last on this phone, or null when none did. */
    fun newestAccountId(): String? =
        folder.listFiles().orEmpty().filter { it.extension == "json" }.maxByOrNull { it.lastModified() }?.nameWithoutExtension
}
