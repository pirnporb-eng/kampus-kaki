package com.joe.week14.update

import android.content.Context
import com.joe.week14.logic.NewVersion
import com.joe.week14.logic.isNewer
import com.joe.week14.logic.newVersionIn
import com.joe.week14.logic.versionInAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Asks GitHub for the newest release of the app. It sends nothing about the student. */
class UpdateCheck(
    context: Context,
    private val latestPage: String = "https://github.com/pirnporb-eng/kampus-kaki/releases/latest",
    private val detailsAddress: String = "https://api.github.com/repos/pirnporb-eng/kampus-kaki/releases/latest",
) {
    private val preferences = context.getSharedPreferences("updates", Context.MODE_PRIVATE)

    val installedVersion: String = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    /** The version that the student does not want to see on the home screen now. */
    var hiddenVersion: String?
        get() = preferences.getString("hidden", null)
        set(name) = preferences.edit().putString("hidden", name).apply()

    /**
     * Null when this is the newest version. Throws an IOException when GitHub cannot be reached.
     *
     * The app asks this every time it opens, so it first only asks for the number of the newest version. GitHub
     * answers the question for the details only 60 times an hour for everyone on the same Wi-Fi, so that one
     * is only asked when there really is something new.
     */
    suspend fun findNewVersion(): NewVersion? = withContext(Dispatchers.IO) {
        val newest = askNewestNumber()
        val found = lastFound()
        when {
            !isNewer(newest, installedVersion) -> null
            found?.name == newest -> found
            else -> findDetails()
        }
    }

    /** The newest version with its file, and remembers it. Null when it is not newer than this app. */
    suspend fun findDetails(): NewVersion? = withContext(Dispatchers.IO) {
        val details = askDetails()
        preferences.edit().putString("lastAnswer", details).apply()
        newVersionIn(details, installedVersion)
    }

    /** What the last check found, so the card is still there when the app opens again. */
    fun lastFound(): NewVersion? = preferences.getString("lastAnswer", null)?.let { newVersionIn(it, installedVersion) }

    private fun askNewestNumber(): String {
        val connection = connectTo(latestPage)
        connection.requestMethod = "HEAD" // only the address that the page sends you to, not the page
        connection.instanceFollowRedirects = false
        try {
            return versionInAddress(connection.getHeaderField("Location").orEmpty())
                ?: throw IOException("GitHub said ${connection.responseCode}")
        } finally {
            connection.disconnect()
        }
    }

    private fun askDetails(): String {
        val connection = connectTo(detailsAddress)
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("GitHub said ${connection.responseCode}")
            return connection.inputStream.use { it.readBytes().decodeToString() }
        } finally {
            connection.disconnect()
        }
    }

    private fun connectTo(address: String): HttpURLConnection {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = MAX_WAIT_MS
        connection.readTimeout = MAX_WAIT_MS
        return connection
    }
}

const val MAX_WAIT_MS = 15_000
