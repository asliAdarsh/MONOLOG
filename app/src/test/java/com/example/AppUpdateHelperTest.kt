package com.example

import com.example.data.remote.isUpdateNewer
import com.example.data.remote.parseUpdateManifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateHelperTest {

    @Test
    fun `version comparison treats higher version code as newer`() {
        assertTrue(isUpdateNewer(remoteVersionCode = 2, currentVersionCode = 1))
        assertTrue(isUpdateNewer(remoteVersionCode = 100, currentVersionCode = 99))
        assertFalse(isUpdateNewer(remoteVersionCode = 1, currentVersionCode = 1))
        assertFalse(isUpdateNewer(remoteVersionCode = 1, currentVersionCode = 2))
    }

    @Test
    fun `manifest parser reads valid update contract`() {
        val manifest = parseUpdateManifest(
            """
            {
              "versionCode": 7,
              "versionName": "1.6.0",
              "apkUrl": "https://example.com/monolog-1.6.0.apk",
              "notes": "Faster search and fixes."
            }
            """.trimIndent(),
        ).getOrThrow()

        assertEquals(7, manifest.versionCode)
        assertEquals("1.6.0", manifest.versionName)
        assertEquals("https://example.com/monolog-1.6.0.apk", manifest.apkUrl)
        assertEquals("Faster search and fixes.", manifest.notes)
    }

    @Test
    fun `manifest parser defaults optional notes to empty`() {
        val manifest = parseUpdateManifest(
            """{"versionCode":3,"versionName":"1.2","apkUrl":"https://example.com/a.apk"}""",
        ).getOrThrow()

        assertEquals("", manifest.notes)
    }

    @Test
    fun `manifest parser rejects malformed or unsafe manifests`() {
        assertTrue(parseUpdateManifest("not json").isFailure)
        assertTrue(parseUpdateManifest("{}").isFailure)
        assertTrue(
            parseUpdateManifest(
                """{"versionCode":0,"versionName":"1.0","apkUrl":"https://example.com/a.apk"}""",
            ).isFailure,
        )
        assertTrue(
            parseUpdateManifest(
                """{"versionCode":2,"versionName":"","apkUrl":"https://example.com/a.apk"}""",
            ).isFailure,
        )
        assertTrue(
            parseUpdateManifest(
                """{"versionCode":2,"versionName":"1.1","apkUrl":"http://example.com/a.apk"}""",
            ).isFailure,
        )
    }
}
