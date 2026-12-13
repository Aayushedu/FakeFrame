package com.fakeframes.game

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResponsiveUiMatrixTest {

    @get:Rule
    val rule = createComposeRule()

    private data class ViewportSpec(val name: String, val w: Dp, val h: Dp, val fontScale: Float)

    private data class MatrixFrame(
        val spec: ViewportSpec,
        val themeId: String,
        val content: @Composable () -> Unit
    )

    private fun mountHost(): (MatrixFrame) -> Unit {
        var frame by mutableStateOf<MatrixFrame?>(null)
        rule.setContent {
            val cur = frame ?: return@setContent
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, cur.spec.fontScale),
                LocalShowSnackbar provides { _, _, _ -> }
            ) {
                FakeFrameTheme(
                    themeMode = cur.themeId,
                    customHue = 285f,
                    animationsOn = false
                ) {
                    val p = LocalFakeFramePalette.current
                    Box(
                        modifier = Modifier
                            .requiredSize(cur.spec.w, cur.spec.h)
                            .background(p.bg)
                            .testTag("viewport"),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = SizeTokens.maxTabletWidth)
                                .fillMaxSize()
                                .testTag("shell")
                        ) {
                            cur.content()
                        }
                    }
                }
            }
        }
        return { next ->
            frame = next
            rule.waitForIdle()
        }
    }

    private fun assertWithinViewportWidth(node: SemanticsNodeInteraction) {
        val shellBounds = rule.onNodeWithTag("shell").getBoundsInRoot()
        val nodeBounds = node.getBoundsInRoot()
        assertTrue(
            "Expected node left (${nodeBounds.left}) >= shell left (${shellBounds.left})",
            nodeBounds.left >= shellBounds.left - 1.dp
        )
        assertTrue(
            "Expected node right (${nodeBounds.right}) <= shell right (${shellBounds.right})",
            nodeBounds.right <= shellBounds.right + 1.dp
        )
    }

    private fun assertPinnedInsideViewport(node: SemanticsNodeInteraction, checkRootBounds: Boolean = true) {
        if (checkRootBounds) {
            val shellBounds = rule.onNodeWithTag("shell").getBoundsInRoot()
            val nodeBounds = node.getBoundsInRoot()
            assertTrue(
                "Pinned node top (${nodeBounds.top}) >= 0.dp",
                nodeBounds.top >= shellBounds.top - 1.dp
            )
            assertTrue(
                "Pinned node bottom (${nodeBounds.bottom}) <= shell bottom (${shellBounds.bottom})",
                nodeBounds.bottom <= shellBounds.bottom + 1.dp
            )
            assertWithinViewportWidth(node)
        }
        node.assertHeightIsAtLeast(SizeTokens.minTouchTarget)
    }

    private fun extremePlayersState(): GameState {
        return GameState().apply {
            setPlayersForTest(
                listOf(
                    "I",
                    "Maximilian-James",
                    "Alexandria-Rose",
                    "Chidi-Okafor-16c",
                    "Priya",
                    "Soren",
                    "Meera-Krishnan",
                    "B",
                    "Zara-Al-Mansoor",
                    "Daniel"
                )
            )
            impostorCount = 2
            gameMode = "movie"
            start()
        }
    }

    @Test
    fun discussionAndPinnedCtaLayoutHoldAcrossAllViewportsAndFontScales() {
        val show = mountHost()
        val specs = listOf(
            ViewportSpec("smallPhone_maxFont", 320.dp, 640.dp, 2.0f),
            ViewportSpec("smallPhone_minFont", 320.dp, 640.dp, 0.85f),
            ViewportSpec("normalPhone", 360.dp, 800.dp, 1.0f),
            ViewportSpec("largePhone_largeFont", 412.dp, 915.dp, 1.3f),
            ViewportSpec("tabletPortrait", 800.dp, 1280.dp, 1.0f),
            ViewportSpec("tabletLandscape", 1280.dp, 800.dp, 1.3f)
        )

        val state = extremePlayersState()
        for (spec in specs) {
            show(
                MatrixFrame(spec, "sunny") {
                    DiscussionScreen(s = state, animationsOn = false, onRequestLeave = {})
                }
            )
            val expectedShellMax = if (spec.w > SizeTokens.maxTabletWidth) SizeTokens.maxTabletWidth else spec.w
            rule.onNodeWithTag("shell").assertWidthIsEqualTo(expectedShellMax)

            val checkPhysicalBounds = spec.w <= 420.dp
            assertPinnedInsideViewport(rule.onNodeWithText("Start secret voting"), checkRootBounds = checkPhysicalBounds)
            val closeBtn = rule.onNodeWithContentDescription("Leave round")
            closeBtn.assertHeightIsAtLeast(SizeTokens.minTouchTarget)
            closeBtn.assertWidthIsAtLeast(SizeTokens.minTouchTarget)

            val ring = rule.onNodeWithTag("countdown_ring")
            ring.assertWidthIsEqualTo(SizeTokens.timerRingSize)
            ring.assertHeightIsEqualTo(SizeTokens.timerRingSize)

            if (checkPhysicalBounds) {
                assertWithinViewportWidth(closeBtn)
                assertWithinViewportWidth(ring)
                rule.onNodeWithText("Maximilian-James").performScrollTo().assertIsDisplayed()
                assertWithinViewportWidth(rule.onNodeWithText("Maximilian-James"))
                rule.onNodeWithText("Voting rule:", substring = true).performScrollTo().assertIsDisplayed()
            }
        }
    }

    @Test
    fun allSixThemesAndPlayersRosterExtremeNamesStayInsideViewport() {
        val show = mountHost()
        val themes = listOf("midnight", "sunny", "neon", "retro", "amoled", "custom_light", "custom_dark")
        val state = extremePlayersState()
        val spec = ViewportSpec("smallPhone_1.3", 320.dp, 640.dp, 1.3f)

        for (theme in themes) {
            show(
                MatrixFrame(spec, theme) {
                    PlayersScreen(s = state, animationsOn = false)
                }
            )
            rule.onNodeWithText("Squad roster").assertIsDisplayed()
            assertWithinViewportWidth(rule.onNodeWithText("Squad roster"))
            val removeSecond = rule.onNodeWithContentDescription("Remove Maximilian-James")
            removeSecond.performScrollTo().assertIsDisplayed()
            removeSecond.assertHeightIsAtLeast(SizeTokens.minTouchTarget)
            removeSecond.assertWidthIsAtLeast(SizeTokens.minTouchTarget)
            assertWithinViewportWidth(removeSecond)
        }
    }

    @Test
    fun setupRevealVoteResultAndSpillOrThrillPinPrimaryActionsCleanly() {
        val show = mountHost()
        val state = extremePlayersState()

        show(
            MatrixFrame(ViewportSpec("smallPhone_2.0", 320.dp, 640.dp, 2.0f), "retro") {
                SetupScreen(s = state, animationsOn = false, onShowHelp = {})
            }
        )
        assertPinnedInsideViewport(rule.onNodeWithText("Roll the reel"))

        state.reveal = false
        show(
            MatrixFrame(ViewportSpec("phone_1.3", 360.dp, 800.dp, 1.3f), "amoled") {
                RevealScreen(s = state, animationsOn = false, onRequestLeave = {})
            }
        )
        assertPinnedInsideViewport(rule.onNodeWithText("Reveal my card"))

        state.beginVoting()
        state.reveal = false
        show(
            MatrixFrame(ViewportSpec("phone_1.3", 360.dp, 800.dp, 1.3f), "neon") {
                VoteScreen(s = state, animationsOn = false, onRequestLeave = {})
            }
        )
        assertPinnedInsideViewport(rule.onNodeWithText("Show voting choices"))

        val threeState = GameState().apply {
            setPlayersForTest(listOf("I", "Maximilian-James", "Alexandria-Rose"))
            impostorCount = 1
            start()
            beginVoting()
            vote(1)
            vote(0)
            vote(1)
        }
        show(
            MatrixFrame(ViewportSpec("smallPhone_1.3", 320.dp, 640.dp, 1.3f), "midnight") {
                ResultScreen(s = threeState, animationsOn = false)
            }
        )
        assertPinnedInsideViewport(rule.onNodeWithText("Play again"))

        threeState.gameMode = "party"
        show(
            MatrixFrame(ViewportSpec("tabletLandscape", 1280.dp, 800.dp, 1.0f), "sunny") {
                PartyMode(s = threeState, animationsOn = false)
            }
        )
        rule.onNodeWithTag("shell").assertWidthIsEqualTo(SizeTokens.maxTabletWidth)
        rule.onNodeWithText("Spill or Thrill").assertExists()
        rule.onNodeWithText("Spin for a player").assertHeightIsAtLeast(SizeTokens.minTouchTarget)
    }
}

@RunWith(AndroidJUnit4::class)
class ModeAwareRosterAndUndoUiTest {

    @get:Rule(order = 0)
    val cleanStateRule = object : TestWatcher() {
        override fun starting(description: Description) {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            listOf("players", "filters", "theme", "movies", "party_prompts", "party_pack_custom", "ff_update_prefs")
                .forEach { ctx.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit() }
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun removeIsModeAwareAndPlayersTabSupportsUndoSnackbar() {
        rule.onNodeWithText("Players").performClick()
        rule.onNodeWithContentDescription("Remove Player 4").performScrollTo().performClick()
        rule.onNodeWithText("Removed Player 4").assertIsDisplayed()
        rule.onNodeWithText("Undo").performClick()
        rule.onNodeWithText("Player 4").performScrollTo().assertExists()

        rule.onNodeWithContentDescription("Remove Player 4").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Remove Player 3").performScrollTo().assertIsEnabled()

        rule.onNodeWithText("Home").performClick()
        rule.onNodeWithText("Movie Impostor").performScrollTo().performClick()
        rule.onNodeWithText("Minimum 3 players required for Movie Impostor.", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        rule.onNodeWithContentDescription("Remove Player 3").performScrollTo().assertIsNotEnabled()
    }
}
