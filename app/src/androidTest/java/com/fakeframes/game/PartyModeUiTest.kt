package com.fakeframes.game

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PartyModeUiTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @get:Rule(order = 0)
    val cleanStateRule = object : TestWatcher() {
        override fun starting(description: Description) = clearAllFakeFrameState(ctx)
        override fun finished(description: Description) = clearAllFakeFrameState(ctx)
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun customTruthAndDareDeckSpinDrawAndPassWorkOffline() {
        rule.onNodeWithText("Truth or Dare").performScrollTo().performClick()
        rule.onNodeWithText("Start Spill or Thrill").performClick()
        rule.onNodeWithText("Truths: 0 (0 unused) · Dares: 0 (0 unused)").assertExists()

        rule.onNodeWithText("Write a prompt").performScrollTo().performTextInput("What is your favourite snack?")
        rule.onNodeWithText("Add to deck").performScrollTo().performClick()
        rule.onNodeWithText("Truths: 1 (1 unused) · Dares: 0 (0 unused)").assertExists()

        rule.onNodeWithText("Spin for a player").performScrollTo().performClick()
        rule.waitUntil(timeoutMillis = 8_000) {
            rule.onAllNodes(androidx.compose.ui.test.hasText("Truth (1)")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Truth (1)").performScrollTo().performClick()
        rule.onNodeWithText("What is your favourite snack?").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Pass (0 pt)").performScrollTo().performClick()

        // Verify URI file stream reader used by Android Document picker
        val f = File(ctx.cacheDir, "sample_uri_check.txt")
        f.writeText("Dare: Hum a film theme song.\n")
        val content = ctx.contentResolver.openInputStream(Uri.fromFile(f))!!.use { readPartyTextSafely(it) }
        val res = parsePartyImport(content, emptyList())
        assertEquals(1, res.addedCount)
        f.delete()
    }

    @Test
    fun starterPackButtonLoadsAll48BalancedPrompts() {
        rule.onNodeWithText("Truth or Dare").performScrollTo().performClick()
        rule.onNodeWithText("Start Spill or Thrill").performClick()
        rule.onNodeWithText("Truths: 0 (0 unused) · Dares: 0 (0 unused)").assertExists()

        rule.onNodeWithText("All 4 packs (+48)").performScrollTo().performClick()
        rule.onNodeWithText("Truths: 24 (24 unused) · Dares: 24 (24 unused)").assertExists()
        rule.onNodeWithText("All packs (Added)").assertExists()
    }
}
