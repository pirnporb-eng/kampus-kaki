package com.joe.week14.data

import android.content.Context
import android.util.AtomicFile
import com.joe.week14.logic.startBuses
import java.io.File

/** Saves and loads the app's data in one small file on the phone. No internet is needed. */
class AppStorage(context: Context) {

    // AtomicFile keeps the old file safe if the phone dies in the middle of a save
    private val file = AtomicFile(File(context.filesDir, "week14.json"))

    fun load(): AppData {
        if (!file.baseFile.exists()) return AppData(buses = startBuses())
        return appDataFromJson(file.readFully().decodeToString())
    }

    fun save(data: AppData) {
        val stream = file.startWrite()
        try {
            stream.write(appDataToJson(data).encodeToByteArray())
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }
}
