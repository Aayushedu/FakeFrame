package com.fakeframes.game

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import kotlin.concurrent.thread

class ReleaseFeaturesTest {

    @Test
    fun whatsNewAutoOpenTriggersOnlyOnUpdateOrOsUpgrade() {
        assertFalse(shouldAutoOpenWhatsNew(previousSeenVersionCode = 0, currentVersionCode = 5, autoShowEnabled = true, appWasUpgradedByOs = false))
        assertTrue(shouldAutoOpenWhatsNew(previousSeenVersionCode = 4, currentVersionCode = 5, autoShowEnabled = true, appWasUpgradedByOs = false))
        assertTrue(shouldAutoOpenWhatsNew(previousSeenVersionCode = 0, currentVersionCode = 5, autoShowEnabled = true, appWasUpgradedByOs = true))
        assertFalse(shouldAutoOpenWhatsNew(previousSeenVersionCode = 5, currentVersionCode = 5, autoShowEnabled = true, appWasUpgradedByOs = true))
        assertFalse(shouldAutoOpenWhatsNew(previousSeenVersionCode = 4, currentVersionCode = 5, autoShowEnabled = false, appWasUpgradedByOs = true))
    }

    @Test
    fun releasesRegistryHasSectionedChangelogEntries() {
        assertTrue(FAKE_FRAME_RELEASES.isNotEmpty())
        val latest = FAKE_FRAME_RELEASES.first()
        assertEquals("2.2.1", latest.versionName)
        assertEquals(5, latest.versionCode)
        assertTrue(latest.sections.size >= 3)
        assertTrue(latest.sections.all { it.title.isNotBlank() && it.items.isNotEmpty() })
    }

    @Test
    fun feedbackBuildersValidationAndMailtoFormatCorrectly() {
        assertFalse(validateFeedbackDraft("", "   "))
        assertTrue(validateFeedbackDraft("Crash on flip", ""))
        assertTrue(validateFeedbackDraft("", "Timer lags when battery saver is toggled"))

        val diag = buildFeedbackDiagnostics(
            versionName = "2.2.1",
            versionCode = 5,
            androidRelease = "15",
            sdkInt = 35,
            deviceName = "Google Pixel",
            themeMode = "dynamic",
            offlineCatalogSize = 720,
            lastScreen = "party_hub"
        )
        assertTrue(diag.contains("FakeFrames Party v2.2.1 (build 5)"))
        assertTrue(diag.contains("party_hub"))

        val json = JSONObject(
            buildFeedbackJsonPayload(
                kind = FeedbackKind.FEATURE,
                title = "New timer sound",
                details = "Add woodblock tick",
                includeDiagnostics = true,
                diagnosticsBlock = diag,
                versionName = "2.2.1",
                versionCode = 5
            )
        )
        assertEquals("feature", json.getString("type"))
        assertEquals("enhancement", json.getString("label"))
        assertEquals("[Feature] New timer sound", json.getString("title"))
        assertTrue(json.getString("body").contains("Add woodblock tick"))
        assertTrue(json.getString("body").contains("Google Pixel"))

        val mailto = buildFeedbackMailtoUri(
            supportEmail = "support@example.com",
            kind = FeedbackKind.BUG,
            title = "Wheel tick timing",
            details = "Noticeable on 60Hz",
            includeDiagnostics = false,
            diagnosticsBlock = diag
        )
        assertTrue(mailto.startsWith("mailto:support@example.com?subject="))
        assertTrue(mailto.contains("Wheel%20tick%20timing"))
        assertFalse(mailto.contains("Google%20Pixel"))
    }

    @Test
    fun submitFeedbackToEndpointPostsJsonAndRejectsInsecureHttpNonLocalhost() {
        val insecure = submitFeedbackToEndpoint("http://example.com/feedback", "{}")
        assertFalse(insecure.success)
        assertTrue(insecure.message.contains("HTTPS"))

        val server = ServerSocket(0)
        var capturedRequest = ""
        val worker = thread(start = true) {
            server.accept().use { client ->
                val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                val lines = mutableListOf<String>()
                var contentLength = 0
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    lines += line
                    if (line.lowercase().startsWith("content-length:")) {
                        contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                    }
                }
                val buf = CharArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val r = reader.read(buf, read, contentLength - read)
                    if (r < 0) break
                    read += r
                }
                capturedRequest = lines.joinToString("\n") + "\n\n" + String(buf, 0, read)
                val body = """{"ok":true,"url":"https://github.com/Aayushedu/FakeFrame/issues/1"}"""
                val resp = "HTTP/1.1 201 Created\r\nContent-Type: application/json\r\nContent-Length: ${body.length}\r\n\r\n$body"
                client.getOutputStream().write(resp.toByteArray(Charsets.UTF_8))
                client.getOutputStream().flush()
            }
            server.close()
        }

        val res = submitFeedbackToEndpoint(
            endpointUrl = "http://127.0.0.1:${server.localPort}/feedback",
            jsonPayload = """{"title":"[Bug] Test","body":"Details"}"""
        )
        worker.join(3_000)

        assertTrue(res.success)
        assertEquals("https://github.com/Aayushedu/FakeFrame/issues/1", res.issueUrl)
        assertTrue(capturedRequest.contains("POST /feedback"))
        assertTrue(capturedRequest.contains("[Bug] Test"))
    }
}
