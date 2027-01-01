package com.bukas.app

import com.bukas.app.update.AppUpdateValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateValidatorTest {
    @Test
    fun semverComparisonHandlesMajorMinorPatch() {
        assertEquals(Triple(2, 0, 0), AppUpdateValidator.parseSemVer("v2.0.0"))
        assertEquals(Triple(2, 1, 3), AppUpdateValidator.parseSemVer("2.1.3-beta.1"))
        assertTrue(AppUpdateValidator.isNewerVersion("v2.1.0", "2.0.0"))
        assertTrue(AppUpdateValidator.isNewerVersion("v2.0.1", "2.0.0"))
        assertTrue(AppUpdateValidator.isNewerVersion("v10.0.0", "2.9.9"))
        assertFalse(AppUpdateValidator.isNewerVersion("v2.0.0", "2.0.0"))
        assertFalse(AppUpdateValidator.isNewerVersion("v1.1.0", "2.0.0"))
        assertNull(AppUpdateValidator.parseSemVer("not-a-version"))
    }

    @Test
    fun trustedGitHubUrlRejectsSpoofedAndHttpUrls() {
        assertTrue(AppUpdateValidator.isTrustedGitHubUrl("https://api.github.com/repos/krsendev/BuKas/releases/latest"))
        assertTrue(AppUpdateValidator.isTrustedGitHubUrl("https://github.com/krsendev/BuKas/releases/download/v2.0.0/BuKas.apk"))
        assertTrue(AppUpdateValidator.isTrustedGitHubUrl("https://objects.githubusercontent.com/github-production-release-asset/abc"))
        assertTrue(AppUpdateValidator.isTrustedGitHubUrl("https://release-assets.githubusercontent.com/file.apk"))

        assertFalse(AppUpdateValidator.isTrustedGitHubUrl("http://github.com/krsendev/BuKas/releases/latest"))
        assertFalse(AppUpdateValidator.isTrustedGitHubUrl("https://evilgithub.com/BuKas.apk"))
        assertFalse(AppUpdateValidator.isTrustedGitHubUrl("https://github.com.evil.org/BuKas.apk"))
        assertFalse(AppUpdateValidator.isTrustedGitHubUrl("https://github.com@evil.com/x.apk"))
        assertFalse(AppUpdateValidator.isTrustedGitHubUrl("https://example.com/BuKas.apk"))
    }

    @Test
    fun sha256ParserExtractsLowercaseDigest() {
        val digest = "DCF000A0173FCC149DAADF5A6FCC730B99E0C83AF3BD175F9BCFF19752330AE9"
        assertEquals(digest.lowercase(), AppUpdateValidator.parseSha256Text("$digest  BuKas-v2.0.0.apk\n"))
        assertEquals(digest.lowercase(), AppUpdateValidator.parseSha256Text(digest))
        assertNull(AppUpdateValidator.parseSha256Text("too-short-hex"))
    }
}
