package com.fakeframes.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateAndStarterUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appUpdateDialog_rendersOptionalStatesDeterminateProgressPermissionAndError() {
        val manifest = UpdateManifest(
            versionCode = 9,
            versionName = "2.5.0",
            apkUrl = "https://github.com/octocat/fake-frame/releases/download/v2.5.0/app.apk",
            notes = "Faster wheel animation & unified Settings.",
            mandatory = false,
            sha256 = null
        )
        var state by mutableStateOf(UpdateUiState(phase = UpdateDialogPhase.AVAILABLE, manifest = manifest))
        var updateClicked = false
        var cancelClicked = false

        composeRule.setContent {
            FakeFrameTheme(themeMode = "midnight", customHue = 184f, animationsOn = false) {
                AppUpdateDialog(
                    updateState = state,
                    animationsOn = false,
                    onUpdateNow = { updateClicked = true },
                    onLater = { state = state.copy(phase = UpdateDialogPhase.HIDDEN) },
                    onCancelDownload = { cancelClicked = true },
                    onOpenInstallPermission = {},
                    onRetryInstall = {},
                    onRetryDownload = {},
                    onDismissError = {}
                )
            }
        }

        composeRule.onNodeWithText("New version available").assertIsDisplayed()
        composeRule.onNodeWithText("v2.5.0").assertIsDisplayed()
        composeRule.onAllNodesWithText("Faster wheel animation & unified Settings.").assertCountEquals(0)
        composeRule.onNodeWithText("What's New").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("What's New in v2.5.0").assertIsDisplayed()
        composeRule.onNodeWithText("Faster wheel animation & unified Settings.").assertIsDisplayed()
        composeRule.onNodeWithText("Close").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Update now").assertIsDisplayed().performClick()
        assertTrue(updateClicked)
        composeRule.onNodeWithText("Later").assertIsDisplayed()

        // Progress bar state
        state = state.copy(
            phase = UpdateDialogPhase.DOWNLOADING,
            indeterminateProgress = false,
            progressFraction = 0.42f,
            progressPercent = 42
        )
        composeRule.onNodeWithText("42%").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertTrue(cancelClicked)

        // Unknown-apps permission state
        state = state.copy(phase = UpdateDialogPhase.NEEDS_PERMISSION)
        composeRule.onNodeWithText("Allow FakeFrames Party to install updates").assertIsDisplayed()
        composeRule.onNodeWithText("Allow install permission").assertIsDisplayed()

        // Download error / SHA mismatch state
        state = state.copy(phase = UpdateDialogPhase.ERROR, errorMessage = "Download failed, try again")
        composeRule.onNodeWithText("Download failed, try again").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun appUpdateDialog_mandatoryUpdateHidesLaterButton() {
        val mandatoryManifest = UpdateManifest(
            versionCode = 10,
            versionName = "3.0.0",
            apkUrl = "https://github.com/octocat/fake-frame/releases/download/v3.0.0/app.apk",
            notes = "Required security release.",
            mandatory = true,
            sha256 = null
        )
        composeRule.setContent {
            FakeFrameTheme(themeMode = "amoled", customHue = 184f, animationsOn = false) {
                AppUpdateDialog(
                    updateState = UpdateUiState(phase = UpdateDialogPhase.AVAILABLE, manifest = mandatoryManifest),
                    animationsOn = false,
                    onUpdateNow = {},
                    onLater = {},
                    onCancelDownload = {},
                    onOpenInstallPermission = {},
                    onRetryInstall = {},
                    onRetryDownload = {},
                    onDismissError = {}
                )
            }
        }

        composeRule.onNodeWithText("New version available").assertIsDisplayed()
        composeRule.onNodeWithText("Required update").assertIsDisplayed()
        composeRule.onNodeWithText("Update now").assertIsDisplayed()
        composeRule.onAllNodesWithText("Later").assertCountEquals(0)
    }

    @Test
    fun settingsConsolidatedAndNonImpostorStarterNeverMatchesImpostorInUi() {
        val state = GameState()
        var manualCheckTriggered = false

        composeRule.setContent {
            FakeFrameTheme(themeMode = "midnight", customHue = 184f, animationsOn = false) {
                Game(
                    s = state,
                    animationsOn = false,
                    updateState = UpdateUiState(settingsStatusText = "Ready for your GitHub release URL"),
                    onCheckForUpdates = { manualCheckTriggered = true }
                )
            }
        }

        // Home has clean 2-tab bar (Home | Players) & single Settings gear icon
        composeRule.onAllNodesWithText("Themes").assertCountEquals(0)
        composeRule.onAllNodesWithText("Movie library", substring = true).assertCountEquals(0)
        composeRule.onNodeWithContentDescription("Settings").performClick()

        // Check manual update button triggers callback
        composeRule.onNodeWithText("Check for updates").performScrollTo().performClick()
        assertTrue(manualCheckTriggered)
        composeRule.onNodeWithContentDescription("Back to Home").performScrollTo().performClick()

        // Verify Party Pack Hub also has no repeated theme/settings button
        composeRule.onNodeWithText("Party Pack").performScrollTo().performClick()
        composeRule.onAllNodesWithContentDescription("Settings").assertCountEquals(0)
        composeRule.onAllNodesWithText("Choose theme").assertCountEquals(0)
        composeRule.onNodeWithContentDescription("Back to Home").performClick()

        // Start a Movie Impostor round -> reveal -> check displayed starter is not in impostors
        composeRule.onNodeWithText("Movie Impostor").performScrollTo().performClick()
        composeRule.onNodeWithText("Roll the reel").performClick()
        repeat(4) {
            composeRule.onNodeWithText("Reveal my card").performClick()
            composeRule.onNodeWithText("Hide & pass").performClick()
        }

        val starterIndex = state.startingPlayerIndex
        assertTrue(starterIndex in state.playerSlots.indices)
        assertFalse("Displayed starter must not be impostor", starterIndex in state.impostors)
        val starterName = state.playerSlots[starterIndex].name
        composeRule.onNodeWithText("$starterName starts first").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Start the discussion, then go clockwise.").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Non-impostor", substring = true, ignoreCase = true).assertCountEquals(0)
    }

    @Test
    fun whatsNewToggleAndFeedbackAndCreatorCardWorkCleanly() {
        val state = GameState()
        composeRule.setContent {
            FakeFrameTheme(themeMode = "midnight", customHue = 184f, animationsOn = false) {
                Game(
                    s = state,
                    animationsOn = false,
                    whatsNewUnread = true
                )
            }
        }

        // Switch Home from Games to What's New
        composeRule.onNodeWithText("What's New").performClick()
        composeRule.onNodeWithText("What's New in v3.0").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("LAN Multiplayer Fixes").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Made by Aayush").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Made by Aayush. Double-tap to open GitHub.")
            .performScrollTo()
            .assertIsDisplayed()

        // Toggle back to Games
        composeRule.onNodeWithText("Games").performScrollTo().performClick()
        composeRule.onNodeWithText("Movie Impostor").performScrollTo().assertIsDisplayed()

        // Open Settings -> check badge keeps "Made by Aayush" below logo, no email exposed, and What's New switch removed
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onAllNodesWithText("Auto-show What's New", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("aayushcwfh", substring = true).assertCountEquals(0)
        composeRule.onNodeWithText("Made by Aayush").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Made by Aayush. Double-tap to open GitHub.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Request feature").performScrollTo().performClick()
        composeRule.onNodeWithText("Feedback & Bugs").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("aayushcwfh", substring = true).assertCountEquals(0)
        composeRule.onNodeWithText("Send report").assertIsDisplayed()
        composeRule.onNodeWithText("Email").assertIsDisplayed()
        composeRule.onNodeWithText("GitHub").assertIsDisplayed()
        composeRule.onNodeWithText("Copy").assertIsDisplayed()
    }
}
