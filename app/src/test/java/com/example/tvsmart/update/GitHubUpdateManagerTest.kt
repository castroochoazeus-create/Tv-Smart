package com.example.tvsmart.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateManagerTest {

    @Test
    fun isNewerVersion_handlesSemanticAndMultiDigitVersions() {
        assertTrue(GitHubUpdateManager.isNewerVersion("v2.2.0", "2.1.0"))
        assertTrue(GitHubUpdateManager.isNewerVersion("2.1.10", "2.1.2"))
        assertTrue(GitHubUpdateManager.isNewerVersion("2.1.0.1", "2.1.0"))
        assertTrue(GitHubUpdateManager.isNewerVersion("2.2.0", "2.2.0-beta1"))

        assertFalse(GitHubUpdateManager.isNewerVersion("v2.1.0", "2.1.0"))
        assertFalse(GitHubUpdateManager.isNewerVersion("2.0.9", "2.1.0"))
        assertFalse(GitHubUpdateManager.isNewerVersion("2.1.0-rc1", "2.1.0"))
    }

    @Test
    fun parseReleaseJson_selectsSignedApkWhenNewerVersionAvailable() {
        val json = """
            {
              "tag_name": "v2.2.0",
              "name": "Smart IPTV 2.2.0",
              "body": "- Mejoras de estabilidad\n- Soporte de actualización OTA",
              "html_url": "https://github.com/example/Tv-Smart/releases/tag/v2.2.0",
              "draft": false,
              "assets": [
                {
                  "name": "mapping.txt",
                  "size": 1024,
                  "browser_download_url": "https://example.com/mapping.txt"
                },
                {
                  "name": "Tv-Smart-v2.2.0-unsigned.apk",
                  "size": 20480000,
                  "browser_download_url": "https://example.com/unsigned.apk"
                },
                {
                  "name": "Tv-Smart-v2.2.0.apk",
                  "size": 21500000,
                  "browser_download_url": "https://example.com/Tv-Smart-v2.2.0.apk"
                }
              ]
            }
        """.trimIndent()

        val result = GitHubUpdateManager.parseReleaseJson(json, "2.1.0")
        assertTrue(result is GitHubUpdateManager.UpdateCheckResult.UpdateAvailable)
        val available = result as GitHubUpdateManager.UpdateCheckResult.UpdateAvailable
        assertEquals("2.2.0", available.release.versionName)
        assertEquals("Tv-Smart-v2.2.0.apk", available.release.apkName)
        assertEquals("https://example.com/Tv-Smart-v2.2.0.apk", available.release.apkUrl)
    }

    @Test
    fun parseReleaseJson_returnsUpToDateWhenVersionMatches() {
        val json = """
            {
              "tag_name": "v2.1.0",
              "draft": false,
              "assets": [
                {
                  "name": "Tv-Smart-v2.1.0.apk",
                  "size": 20000000,
                  "browser_download_url": "https://example.com/Tv-Smart-v2.1.0.apk"
                }
              ]
            }
        """.trimIndent()

        val result = GitHubUpdateManager.parseReleaseJson(json, "2.1.0")
        assertTrue(result is GitHubUpdateManager.UpdateCheckResult.UpToDate)
    }

    @Test
    fun parseReleaseJson_returnsErrorWhenNoApkAssetPresent() {
        val json = """
            {
              "tag_name": "v2.3.0",
              "draft": false,
              "assets": [
                {
                  "name": "source.zip",
                  "size": 1000,
                  "browser_download_url": "https://example.com/source.zip"
                }
              ]
            }
        """.trimIndent()

        val result = GitHubUpdateManager.parseReleaseJson(json, "2.1.0")
        assertTrue(result is GitHubUpdateManager.UpdateCheckResult.Error)
    }
}
