package com.ganz.neraca

import com.ganz.neraca.domain.model.AppVersionHistory
import com.ganz.neraca.domain.model.VersionReleaseNote
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun parseAppVersionHistoryJson_isCorrect() {
        val sampleJson = """
            {
              "app_name": "NERACA",
              "latest_version": "1.2.0",
              "versions": [
                {
                  "version_name": "1.0.0",
                  "version_code": 1,
                  "release_date": "1 Januari 2026",
                  "title": "Rilis Perdana",
                  "description": "Deskripsi rilis",
                  "changes": ["Perubahan 1", "Perubahan 2"]
                },
                {
                  "version_name": "1.2.0",
                  "version_code": 5,
                  "release_date": "8 Maret 2026",
                  "title": "Pembaruan Performa",
                  "description": "Deskripsi pembaruan",
                  "changes": ["Peningkatan R8"]
                }
              ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<AppVersionHistory>(sampleJson)
        assertEquals("NERACA", parsed.appName)
        assertEquals("1.2.0", parsed.latestVersion)
        assertEquals(2, parsed.versions.size)

        val sorted = parsed.versions.sortedByDescending { it.versionCode }
        assertEquals(5L, sorted.first().versionCode)
        assertEquals("1.2.0", sorted.first().versionName)
        assertEquals(1L, sorted.last().versionCode)
    }

    @Test
    fun matchInstalledVersionCode_identifiesCurrentVersion() {
        val installedCode = 5L
        val versions = listOf(
            VersionReleaseNote(versionName = "1.2.0", versionCode = 5L, title = "Latest"),
            VersionReleaseNote(versionName = "1.1.0", versionCode = 4L, title = "Older")
        )

        val currentVersionNote = versions.firstOrNull { it.versionCode == installedCode }
        assertTrue(currentVersionNote != null)
        assertEquals("1.2.0", currentVersionNote?.versionName)
    }
}
