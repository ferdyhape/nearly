package com.ferdyhape.nearly.data.update

import com.ferdyhape.nearly.data.network.AppReleaseDto
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppUpdaterTest {
    private fun release(code: Int) = AppReleaseDto("1.2.0", code, "https://example.com/a.apk", "00")

    @Test
    fun onlyAHigherVersionCodeIsNewer() {
        assertTrue(isNewer(release(4), installedCode = 3))
        assertFalse(isNewer(release(3), installedCode = 3))
        assertFalse(isNewer(release(2), installedCode = 3))
    }

    @Test
    fun checksumMustMatchTheDownload() {
        val file = File.createTempFile("apk", ".bin")
        try {
            file.writeText("hello")
            // sha256("hello")
            val hello = "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824"
            assertTrue(sha256Matches(file, hello))
            assertTrue(sha256Matches(file, hello.uppercase()))
            assertFalse(sha256Matches(file, "0".repeat(64)))
        } finally {
            file.delete()
        }
    }
}
