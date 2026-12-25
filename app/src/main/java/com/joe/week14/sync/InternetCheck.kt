package com.joe.week14.sync

import android.content.Context
import android.net.ConnectivityManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Looks if the internet works, before the student has to wait for a sign-in that cannot succeed. */
class InternetCheck(private val context: Context) {

    // Google's own page for this check. It is empty and always answers with code 204.
    private val address = "https://connectivitycheck.gstatic.com/generate_204"

    /** Returns null when the internet works, otherwise a message for the student. */
    suspend fun findProblem(): String? {
        val connections = context.getSystemService(ConnectivityManager::class.java)
        if (connections.activeNetwork == null) return "No internet. Turn on Wi-Fi or mobile data, then try again."

        // Wi-Fi can be connected and still have no internet, so really ask for something.
        // It runs on its own, because a slow connection cannot be stopped halfway. We only stop waiting for it.
        val answer = CoroutineScope(Dispatchers.IO).async { canReach(address) }
        val isWorking = withTimeoutOrNull(MAX_WAIT_MS) { answer.await() } ?: false
        return if (isWorking) null else "You are connected, but the internet is not working. Check it, then try again."
    }

    private fun canReach(address: String): Boolean = try {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = MAX_WAIT_MS.toInt()
        connection.readTimeout = MAX_WAIT_MS.toInt()
        connection.useCaches = false
        connection.instanceFollowRedirects = false // a Wi-Fi login page sends you somewhere else
        try {
            connection.responseCode == HttpURLConnection.HTTP_NO_CONTENT
        } finally {
            connection.disconnect()
        }
    } catch (error: IOException) {
        false
    }

    private companion object {
        const val MAX_WAIT_MS = 6_000L
    }
}
