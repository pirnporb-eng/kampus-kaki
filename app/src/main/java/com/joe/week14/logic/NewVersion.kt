package com.joe.week14.logic

import org.json.JSONException
import org.json.JSONObject

// Reads GitHub's answer about the newest release, and decides if it is newer than the app on this phone.

/** Only files from the app's own releases may be downloaded. */
const val RELEASE_FILES = "https://github.com/pirnporb-eng/kampus-kaki/releases/download/"

private const val SUMMARY_LENGTH = 140 // more does not fit nicely on the card

/** A release that is newer than the installed app. [sha256] is the fingerprint of the file, to see if it arrived whole. */
data class NewVersion(val name: String, val summary: String, val address: String, val size: Long, val sha256: String)

/** Null when the installed app is already the newest, or when the release has no app file that can be used. */
fun newVersionIn(releaseJson: String, installed: String): NewVersion? = try {
    val release = JSONObject(releaseJson)
    val name = release.getString("tag_name").removePrefix("v")
    val files = release.getJSONArray("assets")
    val file = (0 until files.length()).map { files.getJSONObject(it) }.find { it.getString("name") == "KampusKaki-$name.apk" }
    if (file == null || !isNewer(name, installed)) {
        null
    } else {
        NewVersion(
            name = name,
            summary = summaryOf(release.optString("body")),
            address = file.getString("browser_download_url"),
            size = file.getLong("size"),
            sha256 = file.getString("digest").removePrefix("sha256:"),
        ).takeIf { it.address.startsWith(RELEASE_FILES) }
    }
} catch (error: JSONException) {
    null // not the answer we expected
}

/** GitHub's "latest" page sends you on to ".../releases/tag/v1.6.9". This takes the 1.6.9 out of that address. */
fun versionInAddress(address: String): String? =
    address.substringAfter("/releases/tag/v", "").takeIf { numbersOf(it) != null }

/** Compares number by number, because 1.6.10 is newer than 1.6.9. */
fun isNewer(version: String, installed: String): Boolean {
    val new = numbersOf(version) ?: return false
    val old = numbersOf(installed) ?: return false
    for (i in 0 until maxOf(new.size, old.size)) {
        val difference = new.getOrElse(i) { 0 } - old.getOrElse(i) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

/** "1.6.7" becomes 1, 6, 7. Null when it is not a version number. */
private fun numbersOf(version: String): List<Int>? {
    val numbers = version.split(".").map { it.toIntOrNull() }
    return if (null in numbers) null else numbers.filterNotNull()
}

/** The first line of the release notes that is not a heading. */
private fun summaryOf(notes: String): String {
    val line = notes.lines().map { it.trim() }.firstOrNull { it.isNotEmpty() && !it.startsWith("#") }.orEmpty().removePrefix("- ")
    return if (line.length <= SUMMARY_LENGTH) line else line.take(SUMMARY_LENGTH).trimEnd() + "..."
}

/** 10247815 becomes "10 MB". */
fun sizeText(bytes: Long): String = "${(bytes / 1_000_000).coerceAtLeast(1)} MB"
