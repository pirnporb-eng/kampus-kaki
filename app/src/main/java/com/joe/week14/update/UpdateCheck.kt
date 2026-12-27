package com.joe.week14.update

import android.content.Context
import com.joe.week14.logic.NewVersion
import com.joe.week14.logic.newVersionIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.Instant

/** Asks GitHub for the newest release of the app. It sends nothing about the student. */
class UpdateCheck(
    context: Context,
    private val address: String = "https://api.github.com/repos/pirnporb-eng/kampus-kaki/releases/latest",
) {
    private val preferences = context.getSharedPreferences("updates", Context.MODE_PRIVATE)

    val installedVersion: String = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    /** The version that the student does not want to see on the home screen now. */
    var hiddenVersion: String?
        get() = preferences.getString("hidden", null)
        set(name) = preferences.edit().putString("hidden", name).apply()

    /** Once a day is enough. */
    fun isDue(): Boolean {
        val lastCheck = Instant.ofEpochMilli(preferences.getLong("lastCheck", 0))
        val timePassed = Duration.between(lastCheck, Instant.now())
        return timePassed.toHours() >= 24 || timePassed.isNegative // negative when the phone's clock was changed
    }

    /** Null when this is the newest version. Throws an IOException when GitHub cannot be reached. */
    suspend fun findNewVersion(): NewVersion? = withContext(Dispatchers.IO) {
        val answer = askGitHub()
        preferences.edit().putLong("lastCheck", Instant.now().toEpochMilli()).putString("lastAnswer", answer).apply()
        newVersionIn(answer, installedVersion)
    }

    /** What the last check found, so the card is still there when the app opens again. */
    fun lastFound(): NewVersion? = preferences.getString("lastAnswer", null)?.let { newVersionIn(it, installedVersion) }

    private fun askGitHub(): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = MAX_WAIT_MS
        connection.readTimeout = MAX_WAIT_MS
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("GitHub said ${connection.responseCode}")
            return connection.inputStream.use { it.readBytes().decodeToString() }
        } finally {
            connection.disconnect()
        }
    }
}

const val MAX_WAIT_MS = 15_000
