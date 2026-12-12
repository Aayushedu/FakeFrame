package com.fakeframes.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Screenshots remain explicitly allowed in Fake Frame (no FLAG_SECURE).
        setContent {
            val prefs = remember { getSharedPreferences("appearance", MODE_PRIVATE) }
            var themeMode by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
            var animationsPref by remember { mutableStateOf(prefs.getBoolean("animations", true)) }
            var soundEffectsPref by remember { mutableStateOf(prefs.getBoolean("sound_effects", true)) }
            var hapticsPref by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
            var customHue by remember { mutableFloatStateOf(prefs.getFloat("hue", 184f)) }

            val ctx = LocalContext.current
            val effectiveAnimationsOn = areAnimationsAllowed(ctx, animationsPref)

            FakeFrameTheme(
                themeMode = themeMode,
                customHue = customHue,
                animationsOn = effectiveAnimationsOn
            ) {
                val factory = remember(ctx) {
                    GameState.factory(MovieRepository(ctx.applicationContext), ctx.applicationContext)
                }
                val state: GameState = viewModel(factory = factory)
                Game(
                    s = state,
                    themeMode = themeMode,
                    onThemeChange = {
                        themeMode = it
                        prefs.edit().putString("theme", it).apply()
                    },
                    animationsOn = effectiveAnimationsOn,
                    animationsPreference = animationsPref,
                    onAnimationsChange = {
                        animationsPref = it
                        prefs.edit().putBoolean("animations", it).apply()
                    },
                    soundEffectsPreference = soundEffectsPref,
                    onSoundEffectsChange = {
                        soundEffectsPref = it
                        prefs.edit().putBoolean("sound_effects", it).apply()
                    },
                    hapticsPreference = hapticsPref,
                    onHapticsChange = {
                        hapticsPref = it
                        prefs.edit().putBoolean("haptics", it).apply()
                    },
                    hue = customHue,
                    onHueChange = {
                        customHue = it
                        prefs.edit().putFloat("hue", it).apply()
                    }
                )
            }
        }
    }
}

@Composable
fun Game(
    s: GameState = viewModel(),
    themeMode: String = "system",
    onThemeChange: (String) -> Unit = {},
    animationsOn: Boolean = true,
    animationsPreference: Boolean = true,
    onAnimationsChange: (Boolean) -> Unit = {},
    soundEffectsPreference: Boolean = true,
    onSoundEffectsChange: (Boolean) -> Unit = {},
    hapticsPreference: Boolean = true,
    onHapticsChange: (Boolean) -> Unit = {},
    hue: Float = 184f,
    onHueChange: (Float) -> Unit = {}
) {
    val p = LocalFakeFramePalette.current
    val feedback = rememberFeedbackService(
        hapticsEnabled = hapticsPreference,
        soundEnabled = soundEffectsPreference,
        reducedMotion = !animationsOn
    )

    var pendingNavigation by remember { mutableStateOf<String?>(null) }
    var helpMode by remember { mutableStateOf<String?>(null) }

    val navigate: (String) -> Unit = { target ->
        if (s.isActiveRound() || s.screen == "party") {
            pendingNavigation = target
        } else {
            s.navigateTo(target)
        }
    }

    BackHandler(enabled = s.screen != "home") {
        val backTarget = when (s.screen) {
            "setup", "library", "players", "settings", "party_hub" -> "home"
            "charades", "forehead", "forbidden", "likely", "categories" -> "party_hub"
            "party" -> "setup"
            "result" -> "setup"
            else -> "setup"
        }
        navigate(backTarget)
    }

    CompositionLocalProvider(LocalFeedback provides feedback) {
        Surface(
            color = p.bg,
            contentColor = p.text,
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val horizontalPad = if (maxWidth < 380.dp) 16.dp else 20.dp
                val showBottomNav = s.screen in listOf("home", "players", "settings")

                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        AnimatedContent(
                            targetState = s.screen,
                            transitionSpec = {
                                val transform = if (!animationsOn) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val isBack = targetState == "home" ||
                                        (initialState in listOf("reveal", "discussion", "vote", "result") && targetState == "setup")
                                    val shift = if (isBack) -16 else 16
                                    (fadeIn(tween(200, easing = MotionTokens.easeStandard)) +
                                        slideInVertically(tween(200, easing = MotionTokens.easeStandard)) { shift }) togetherWith
                                        fadeOut(tween(110, easing = MotionTokens.easeStandard))
                                }
                                transform using SizeTransform(clip = false)
                            },
                            label = "screenStage"
                        ) { targetScreen ->
                            val screenScroll = rememberScrollState()
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(screenScroll)
                                    .padding(horizontal = horizontalPad, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                when (targetScreen) {
                                    "home" -> HomeScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onShowHelp = { helpMode = it }
                                    )
                                    "players" -> PlayersScreen(s = s, animationsOn = animationsOn)
                                    "setup" -> SetupScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onShowHelp = { helpMode = it }
                                    )
                                    "library" -> LibraryScreen(s = s, animationsOn = animationsOn)
                                    "party" -> PartyMode(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onShowHelp = { helpMode = "party" }
                                    )
                                    "party_hub" -> PartyPackHubScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onShowHelp = { helpMode = it }
                                    )
                                    "charades" -> MovieCharadesScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "charades" }
                                    )
                                    "forehead" -> ForeheadGuessScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "forehead" }
                                    )
                                    "forbidden" -> ForbiddenWordsScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "forbidden" }
                                    )
                                    "likely" -> MostLikelyToScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "likely" }
                                    )
                                    "categories" -> CategoriesCountdownScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "categories" }
                                    )
                                    "settings" -> ThemesAndSettingsScreen(
                                        s = s,
                                        themeMode = themeMode,
                                        customHue = hue,
                                        animationsPreference = animationsPreference,
                                        soundEffectsPreference = soundEffectsPreference,
                                        hapticsPreference = hapticsPreference,
                                        animationsOn = animationsOn,
                                        onThemeChange = onThemeChange,
                                        onCustomHueChange = onHueChange,
                                        onAnimationsChange = onAnimationsChange,
                                        onSoundEffectsChange = onSoundEffectsChange,
                                        onHapticsChange = onHapticsChange,
                                        onBack = { s.navigateTo("home") }
                                    )
                                    "reveal" -> RevealScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("setup") }
                                    )
                                    "discussion" -> DiscussionScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("setup") }
                                    )
                                    "vote" -> VoteScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("setup") }
                                    )
                                    "result" -> ResultScreen(s = s, animationsOn = animationsOn)
                                }

                                if (s.message.isNotBlank()) {
                                    Text(
                                        text = s.message,
                                        color = p.lemon,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }

                    if (showBottomNav) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = 10.dp)
                        ) {
                            FloatingPillBottomNav(
                                activeTab = s.topTab,
                                animationsOn = animationsOn,
                                onSelect = { tab ->
                                    when (tab) {
                                        "home" -> s.navigateTo("home")
                                        "players" -> s.navigateTo("players")
                                        "themes" -> s.navigateTo("settings")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingNavigation != null) {
        AlertDialog(
            onDismissRequest = { pendingNavigation = null },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("Leave this round?") },
            text = { Text("Your current round will be discarded. Saved players and scores stay intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingNavigation?.let { s.navigateTo(it) }
                        pendingNavigation = null
                    }
                ) {
                    Text("Leave round", color = p.pink)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingNavigation = null }) {
                    Text("Keep playing", color = p.text)
                }
            }
        )
    }

    if (helpMode != null) {
        val mode = helpMode!!
        val (title, body) = when (mode) {
            "movie" -> "How to play · Movie Impostor" to
                "Choose 3–20 players and movie filters. Everyone passes the phone and checks their private card: crew players see the movie title, release year, cast, director, and genres; impostors see only the movie's genre and main actor. Discuss without naming the film, then vote privately. Winning team players earn +1 point each; ties earn 0 points."
            "word" -> "How to play · Word Impostor" to
                "Completely offline bluffing! Most players see the secret word while impostors get either the broad word category or no hint at all. Take turns giving clues without saying the word, then vote privately."
            "charades" -> "How to play · Movie Charades" to
                "One player secretly reveals a movie title without showing the screen, then acts it out silently while teammates guess. Tap Correct (+1 pt) or Skip to advance. Timers pause cleanly if you step away."
            "forehead" -> "How to play · Forehead Guess" to
                "Hold the phone on your forehead facing away from yourself so only the group sees the prompt. They shout clues while you guess! Another player taps Correct (+1) or Skip. Default deck is Movies, plus verified Actors and Characters."
            "forbidden" -> "How to play · Forbidden Words" to
                "After a private card reveal, describe the target word without saying any forbidden word underneath it! Correct = +1 pt, Skip = 0 pts, Forbidden word used = 0 pts."
            "likely" -> "How to play · Most Likely To" to
                "Preview a lighthearted prompt (skip or replace freely), then pass the phone privately so everyone votes for one player. Results show winners and ties neutrally, with optional +1 scoring."
            "categories" -> "How to play · Categories Countdown" to
                "Pick a category and start the shared per-turn countdown. Each player names something fitting the category before time expires. The host taps Valid answer / Next player or Out when someone repeats, blanks, or times out."
            else -> "How to play · Spotlight Shuffle" to
                "Add your own Truth and Dare prompts in-app or import a .txt file ('Truth: ...' / 'Dare: ...' lines). Spin the wheel to pick a player uniformly, draw from Truth or Dare without repeats, and skip or pass freely at no penalty."
        }
        AlertDialog(
            onDismissRequest = { helpMode = null },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                TextButton(onClick = { helpMode = null }) {
                    Text("Got it", color = p.lemon)
                }
            }
        )
    }
}
