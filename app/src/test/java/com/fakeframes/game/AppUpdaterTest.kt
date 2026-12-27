package com.fakeframes.game

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.IOException
import java.security.MessageDigest

class AppUpdaterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class MemorySkipStore(initialSkipped: Int = 0) : UpdateSkipStore {
        var skipped = initialSkipped
        var dismissals = 0
        var neverMention = false
        override fun getSkippedVersionCode(): Int = skipped
        override fun setSkippedVersionCode(versionCode: Int) {
            skipped = versionCode
        }
        override fun getDismissCount(): Int = dismissals
        override fun setDismissCount(count: Int) {
            dismissals = count
        }
        override fun isNeverMentionUpdates(): Boolean = neverMention
        override fun setNeverMentionUpdates(never: Boolean) {
            neverMention = never
        }
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun manifestUrlConstantAndAllowlistEnforceHttpsGithubHosts() {
        assertTrue(UPDATE_MANIFEST_URL.startsWith("https://raw.githubusercontent.com/"))
        assertFalse(isManifestUrlConfigured("https://raw.githubusercontent.com/<user>/<repo>/main/updates/latest.json"))
        assertTrue(isManifestUrlConfigured("https://raw.githubusercontent.com/octocat/fake-frame/main/updates/latest.json"))

        assertTrue(isAllowedUpdateUrl("https://github.com/octocat/fake-frame/releases/download/v2.2.0/app.apk"))
        assertTrue(isAllowedUpdateUrl("https://objects.githubusercontent.com/github-production-release-asset/app.apk"))
        assertTrue(isAllowedUpdateUrl("https://release-assets.githubusercontent.com/asset/app.apk"))
        assertTrue(isAllowedUpdateUrl("https://raw.githubusercontent.com/octocat/fake-frame/main/updates/latest.json"))

        assertFalse(isAllowedUpdateUrl("http://github.com/octocat/fake-frame/releases/download/v2.2.0/app.apk"))
        assertFalse(isAllowedUpdateUrl("https://evil.com/app.apk"))
        assertFalse(isAllowedUpdateUrl("https://github.com.evil.com/app.apk"))
        assertFalse(isAllowedUpdateUrl("https://notgithub.com/app.apk"))
        assertFalse(isAllowedUpdateUrl("file:///sdcard/app.apk"))
    }

    @Test
    fun parseUpdateManifest_parsesValidJsonAndRejectsUnsafeUrls() {
        val raw = """
            {
              "versionCode": 7,
              "versionName": "2.2.0",
              "apkUrl": "https://github.com/octocat/fake-frame/releases/download/v2.2.0/fake-frame-2.2.0.apk",
              "notes": "Smoother wheel & cleaner Settings.",
              "mandatory": false,
              "sha256": "ABCDEF0123456789abcdef0123456789abcdef0123456789abcdef0123456789"
            }
        """.trimIndent()
        val parsed = parseUpdateManifest(raw)
        assertEquals(7, parsed.versionCode)
        assertEquals("2.2.0", parsed.versionName)
        assertEquals("Smoother wheel & cleaner Settings.", parsed.notes)
        assertFalse(parsed.mandatory)
        assertEquals("abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789", parsed.sha256)

        val badHostRaw = raw.replace("https://github.com/", "https://attacker.example/")
        var threw = false
        try {
            parseUpdateManifest(badHostRaw)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Manifest pointing to untrusted host must be rejected", threw)
    }

    @Test
    fun versionComparisonAndSkippedVersionLogicWorkForLaunchAndManualChecks() = runBlocking {
        val manifestJson = """
            {
              "versionCode": 5,
              "versionName": "2.2.0",
              "apkUrl": "https://github.com/octocat/fake-frame/releases/download/v2.2.0/app.apk",
              "notes": "Bug fixes.",
              "mandatory": false,
              "sha256": ""
            }
        """.trimIndent()
        val transport = UpdateTransport { _, _, _, _ ->
            UpdateStreamResponse(manifestJson.toByteArray().size.toLong(), ByteArrayInputStream(manifestJson.toByteArray()))
        }
        val skipStore = MemorySkipStore()
        val repo = AppUpdateRepository(
            cacheDir = tempFolder.root,
            currentVersionCode = 3,
            manifestUrl = "https://raw.githubusercontent.com/octocat/fake-frame/main/updates/latest.json",
            skipStore = skipStore,
            transport = transport
        )

        // Newer version triggers dialog on launch
        val launchFirst = repo.checkForUpdate(isManual = false)
        assertTrue(launchFirst is UpdateCheckResult.UpdateAvailable)

        // Tap Later -> skipped on next launch, still available manually from Settings
        repo.markVersionSkipped(5)
        assertEquals(5, skipStore.skipped)
        val launchSkipped = repo.checkForUpdate(isManual = false)
        assertTrue(launchSkipped is UpdateCheckResult.SuppressedSkipped)
        val manualSkipped = repo.checkForUpdate(isManual = true)
        assertTrue(manualSkipped is UpdateCheckResult.UpdateAvailable)

        // Up-to-date version reports latest cleanly
        val repoUpToDate = AppUpdateRepository(
            cacheDir = tempFolder.root,
            currentVersionCode = 5,
            manifestUrl = "https://raw.githubusercontent.com/octocat/fake-frame/main/updates/latest.json",
            skipStore = skipStore,
            transport = transport
        )
        assertTrue(repoUpToDate.checkForUpdate(isManual = true) is UpdateCheckResult.UpToDate)

        // Mandatory update ignores skippedVersionCode
        val mandatoryJson = manifestJson.replace("\"mandatory\": false", "\"mandatory\": true")
        val mandatoryRepo = AppUpdateRepository(
            cacheDir = tempFolder.root,
            currentVersionCode = 3,
            manifestUrl = "https://raw.githubusercontent.com/octocat/fake-frame/main/updates/latest.json",
            skipStore = MemorySkipStore(initialSkipped = 5),
            transport = UpdateTransport { _, _, _, _ ->
                UpdateStreamResponse(mandatoryJson.toByteArray().size.toLong(), ByteArrayInputStream(mandatoryJson.toByteArray()))
            }
        )
        val mandatoryRes = mandatoryRepo.checkForUpdate(isManual = false)
        assertTrue(mandatoryRes is UpdateCheckResult.UpdateAvailable && mandatoryRes.manifest.mandatory)
    }

    @Test
    fun downloadApk_cleansOlderApksStreamsProgressAndVerifiesSha256() = runBlocking {
        val updatesDir = tempFolder.newFolder("updates")
        val stale = tempFolder.root.resolve("updates/old-update.apk").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        assertTrue(stale.exists())

        val payload = "FAKE_APK_PAYLOAD_1234567890".repeat(1200).toByteArray()
        val digest = sha256Hex(payload)
        val repo = AppUpdateRepository(
            cacheDir = tempFolder.root,
            currentVersionCode = 3,
            manifestUrl = "https://raw.githubusercontent.com/octocat/fake-frame/main/updates/latest.json",
            skipStore = MemorySkipStore(),
            transport = UpdateTransport { _, _, _, _ ->
                UpdateStreamResponse(payload.size.toLong(), ByteArrayInputStream(payload))
            }
        )

        val progressEvents = mutableListOf<Pair<Long, Long>>()
        val manifest = UpdateManifest(
            versionCode = 6,
            versionName = "2.3.0",
            apkUrl = "https://github.com/octocat/fake-frame/releases/download/v2.3.0/app.apk",
            notes = "Fast!",
            mandatory = false,
            sha256 = digest
        )

        val ok = repo.downloadAndVerifyApk(manifest) { downloaded, total ->
            progressEvents += downloaded to total
        }
        assertTrue(ok is ApkDownloadResult.Success)
        assertFalse("Old APKs in updates/ must be deleted before download", stale.exists())
        assertTrue(progressEvents.isNotEmpty())
        assertEquals(payload.size.toLong(), progressEvents.last().first)

        // Verify SHA-256 mismatch refuses install and deletes corrupt file
        val badManifest = manifest.copy(sha256 = "0".repeat(64))
        val bad = repo.downloadAndVerifyApk(badManifest) { _, _ -> }
        assertTrue(bad is ApkDownloadResult.Error)
        assertEquals("Download failed, try again", (bad as ApkDownloadResult.Error).message)
        assertEquals(0, updatesDir.listFiles()?.count { it.name.endsWith(".apk") } ?: 0)
    }

    @Test
    fun offlineLaunchCheck_failsSilentlyWhileManualReportsFriendlyError() = runBlocking {
        val repo = AppUpdateRepository(
            cacheDir = tempFolder.root,
            currentVersionCode = 3,
            manifestUrl = "https://raw.githubusercontent.com/octocat/fake-frame/main/updates/latest.json",
            skipStore = MemorySkipStore(),
            transport = UpdateTransport { _, _, _, _ -> throw IOException("No route to host") }
        )
        assertNull(repo.checkForUpdateOrNullOnLaunch())
        val manual = repo.checkForUpdate(isManual = true)
        assertTrue(manual is UpdateCheckResult.Error)
        assertTrue((manual as UpdateCheckResult.Error).message.isNotBlank())
    }

    @Test
    fun neverMentionUpdatesSuppressesLaunchChecksWhileAllowingManualAndReset() = runBlocking {
        val manifestJson = """
            {
              "versionCode": 9,
              "versionName": "2.4.0",
              "apkUrl": "https://github.com/octocat/fake-frame/releases/download/v2.4.0/app.apk",
              "notes": "Update.",
              "mandatory": false,
              "sha256": ""
            }
        """.trimIndent()
        val store = MemorySkipStore()
        val repo = AppUpdateRepository(
            cacheDir = tempFolder.root,
            currentVersionCode = 3,
            manifestUrl = "https://raw.githubusercontent.com/octocat/fake-frame/main/updates/latest.json",
            skipStore = store,
            transport = FakeUpdateTransportForTests(manifestJson)
        )
        assertNotNull(repo.checkForUpdateOrNullOnLaunch())
        repo.setNeverMentionUpdates(true)
        assertNull(repo.checkForUpdateOrNullOnLaunch())
        assertTrue(repo.checkForUpdate(isManual = true) is UpdateCheckResult.UpdateAvailable)
        repo.setNeverMentionUpdates(false)
        assertNotNull(repo.checkForUpdateOrNullOnLaunch())
    }

    @Test
    fun thirdDismissalTriggersNeverMentionChoice() {
        assertEquals(1 to false, computeNextUpdateDismissOutcome(0, neverMentionAlready = false))
        assertEquals(2 to false, computeNextUpdateDismissOutcome(1, neverMentionAlready = false))
        assertEquals(3 to true, computeNextUpdateDismissOutcome(2, neverMentionAlready = false))
        assertEquals(4 to true, computeNextUpdateDismissOutcome(3, neverMentionAlready = false))
        assertEquals(3 to false, computeNextUpdateDismissOutcome(2, neverMentionAlready = true))
    }
}
