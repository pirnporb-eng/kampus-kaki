package com.joe.week14

import com.joe.week14.logic.RELEASE_FILES
import com.joe.week14.logic.isNewer
import com.joe.week14.logic.newVersionIn
import com.joe.week14.logic.sizeText
import com.joe.week14.logic.versionInAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewVersionTest {
    private fun release(
        tag: String = "v1.7.0",
        notes: String = "### Changed\\r\\n- Faster start\\r\\n- Smaller app",
        file: String = "KampusKaki-1.7.0.apk",
        address: String = "${RELEASE_FILES}v1.7.0/KampusKaki-1.7.0.apk",
    ) = """{"tag_name":"$tag","body":"$notes","assets":[{"name":"notes.txt"},
        {"name":"$file","size":10247815,"digest":"sha256:ab12","browser_download_url":"$address"}]}"""

    @Test
    fun comparesNumberByNumber() {
        assertTrue(isNewer("1.6.10", "1.6.9"))
        assertTrue(isNewer("1.7", "1.6.9"))
        assertTrue(isNewer("2.0", "1.9.9"))
        assertFalse(isNewer("1.6.7", "1.6.7"))
        assertFalse(isNewer("1.7", "1.7.0"))
        assertFalse(isNewer("1.6.6", "1.6.7"))
        assertFalse(isNewer("beta", "1.6.7"))
    }

    @Test
    fun readsTheNumberFromTheAddress() {
        assertEquals("1.6.9", versionInAddress("https://github.com/pirnporb-eng/kampus-kaki/releases/tag/v1.6.9"))
        assertNull(versionInAddress("https://github.com/pirnporb-eng/kampus-kaki/releases")) // no release yet
        assertNull(versionInAddress("https://wifi.example.com/login"))
        assertNull(versionInAddress(""))
    }

    @Test
    fun readsTheNewestRelease() {
        val version = newVersionIn(release(), installed = "1.6.7")!!
        assertEquals("1.7.0", version.name)
        assertEquals(listOf("Faster start", "Smaller app"), version.whatsNew)
        assertEquals("ab12", version.sha256)
        assertEquals("10 MB", sizeText(version.size))
    }

    @Test
    fun ignoresTheVersionThatIsInstalled() = assertNull(newVersionIn(release(), installed = "1.7.0"))

    @Test
    fun ignoresAReleaseWithoutTheAppFile() = assertNull(newVersionIn(release(file = "other.apk"), installed = "1.6.7"))

    @Test
    fun ignoresAFileFromAnotherPlace() {
        assertNull(newVersionIn(release(address = "https://example.com/KampusKaki-1.7.0.apk"), installed = "1.6.7"))
    }

    @Test
    fun ignoresAnAnswerThatIsNotARelease() {
        assertNull(newVersionIn("<html>Sign in to this Wi-Fi</html>", installed = "1.6.7"))
        assertNull(newVersionIn("""{"message":"Not Found"}""", installed = "1.6.7"))
    }

    @Test
    fun aLongListIsCut() {
        val notes = (1..6).joinToString("\\n") { "- Change $it" }
        val changes = newVersionIn(release(notes = notes), installed = "1.6.7")!!.whatsNew
        assertEquals(listOf("Change 1", "Change 2", "Change 3", "Change 4", "and 2 more"), changes)
    }

    @Test
    fun withoutPointsTheFirstLineIsShown() {
        val changes = newVersionIn(release(notes = "### Fixed\\n\\n" + "word ".repeat(60) + "\\nMore text"), installed = "1.6.7")!!.whatsNew
        assertEquals(1, changes.size)
        assertTrue(changes.first().length <= 103 && changes.first().endsWith("..."))
        assertTrue(newVersionIn(release(notes = ""), installed = "1.6.7")!!.whatsNew.isEmpty())
    }
}
