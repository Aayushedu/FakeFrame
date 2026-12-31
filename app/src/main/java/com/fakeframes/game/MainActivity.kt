package com.fakeframes.game

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.StrictMode
import androidx.core.content.edit
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fakeframes.game.lan.HostLanSetupScreen
import com.fakeframes.game.lan.JoinLanScreen
import com.fakeframes.game.lan.LanGameScreen
import com.fakeframes.game.lan.LanLobbyScreen
import com.fakeframes.game.lan.LanReconnectingBanner
import com.fakeframes.game.lan.LanRoleMode
import com.fakeframes.game.lan.LanSessionFatalDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class AppearanceState(
    val themeMode: String = "system",
    val animationsPref: Boolean = true,
    val visual3dPref: Boolean = false,
    val soundEffectsPref: Boolean = true,
    val hapticsPref: Boolean = true,
    val batterySaverPref: Boolean = false,
    val preferredFps: Int = 0, // 0 = Auto, 60, 90, 120
    val customHue: Float = 184f,
    val whatsNewAutoShowPref: Boolean = true,
    val whatsNewUnread: Boolean = false,
    val shouldAutoOpenWhatsNew: Boolean = false
)

@Immutable
data class EffectiveFeedbackPrefs(
    val animationsOn: Boolean,
    val visual3dOn: Boolean,
    val soundEffectsOn: Boolean,
    val hapticsOn: Boolean,
    val targetFps: Int
)

fun resolveEffectivePrefs(
    appearance: AppearanceState,
    systemAnimationsAllowed: Boolean
): EffectiveFeedbackPrefs = if (appearance.batterySaverPref) {
    EffectiveFeedbackPrefs(
        animationsOn = false,
        visual3dOn = false,
        soundEffectsOn = false,
        hapticsOn = false,
        targetFps = 60
    )
} else {
    val animOn = appearance.animationsPref && systemAnimationsAllowed
    EffectiveFeedbackPrefs(
        animationsOn = animOn,
        visual3dOn = appearance.visual3dPref && animOn,
        soundEffectsOn = appearance.soundEffectsPref,
        hapticsOn = appearance.hapticsPref,
        targetFps = appearance.preferredFps
    )
}

class AppearanceViewModel(
    private val appContext: Context
) : ViewModel() {

    private val prefs: SharedPreferences by lazy {
        appContext.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    }

    private val _state = MutableStateFlow(AppearanceState())
    val state: StateFlow<AppearanceState> = _state.asStateFlow()

    @Volatile
    private var dirtyByUser = false

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val savedFps = prefs.getInt("preferred_fps", 0).let {
                    if (it in setOf(0, 60, 90, 120)) it else 0
                }
                val seenVer = prefs.getInt("whats_new_seen_version", 0)
                val autoShow = prefs.getBoolean("whats_new_auto_show", true)
                val pkgInfo = runCatching {
                    @Suppress("DEPRECATION")
                    if (Build.VERSION.SDK_INT >= 33) {
                        appContext.packageManager.getPackageInfo(
                            appContext.packageName,
                            PackageManager.PackageInfoFlags.of(0L)
                        )
                    } else {
                        appContext.packageManager.getPackageInfo(appContext.packageName, 0)
                    }
                }.getOrNull()
                val upgradedByOs = pkgInfo != null &&
                    (pkgInfo.lastUpdateTime - pkgInfo.firstInstallTime) > 60_000L
                val autoOpen = shouldAutoOpenWhatsNew(
                    previousSeenVersionCode = seenVer,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    autoShowEnabled = autoShow,
                    appWasUpgradedByOs = upgradedByOs
                )
                AppearanceState(
                    themeMode = prefs.getString("theme", "system") ?: "system",
                    animationsPref = prefs.getBoolean("animations", true),
                    visual3dPref = prefs.getBoolean("visual_3d_mode", false),
                    soundEffectsPref = prefs.getBoolean("sound_effects", true),
                    hapticsPref = prefs.getBoolean("haptics", true),
                    batterySaverPref = prefs.getBoolean("battery_saver", false),
                    preferredFps = savedFps,
                    customHue = prefs.getFloat("hue", 184f),
                    whatsNewAutoShowPref = autoShow,
                    whatsNewUnread = seenVer < BuildConfig.VERSION_CODE,
                    shouldAutoOpenWhatsNew = autoOpen
                )
            }
            if (!dirtyByUser) {
                _state.value = loaded
            }
        }
    }

    fun setTheme(mode: String) {
        dirtyByUser = true
        _state.value = _state.value.copy(themeMode = mode)
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putString("theme", mode) }
        }
    }

    fun setAnimations(enabled: Boolean) {
        dirtyByUser = true
        _state.value = _state.value.copy(animationsPref = enabled)
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putBoolean("animations", enabled) }
        }
    }

    fun setVisual3d(enabled: Boolean) {
        dirtyByUser = true
        _state.value = _state.value.copy(visual3dPref = enabled)
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putBoolean("visual_3d_mode", enabled) }
        }
    }

    fun setSoundEffects(enabled: Boolean) {
        dirtyByUser = true
        _state.value = _state.value.copy(soundEffectsPref = enabled)
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putBoolean("sound_effects", enabled) }
        }
    }

    fun setHaptics(enabled: Boolean) {
        dirtyByUser = true
        _state.value = _state.value.copy(hapticsPref = enabled)
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putBoolean("haptics", enabled) }
        }
    }

    fun setBatterySaver(enabled: Boolean) {
        dirtyByUser = true
        _state.value = _state.value.copy(batterySaverPref = enabled)
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putBoolean("battery_saver", enabled) }
        }
    }

    fun setPreferredFps(fps: Int) {
        val valid = if (fps in setOf(0, 60, 90, 120)) fps else 0
        dirtyByUser = true
        _state.value = _state.value.copy(preferredFps = valid)
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putInt("preferred_fps", valid) }
        }
    }

    fun setHue(hue: Float) {
        dirtyByUser = true
        _state.value = _state.value.copy(customHue = hue)
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putFloat("hue", hue) }
        }
    }

    fun markWhatsNewSeen() {
        dirtyByUser = true
        _state.value = _state.value.copy(
            whatsNewUnread = false,
            shouldAutoOpenWhatsNew = false
        )
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putInt("whats_new_seen_version", BuildConfig.VERSION_CODE) }
        }
    }

    fun setWhatsNewAutoShow(enabled: Boolean) {
        dirtyByUser = true
        _state.value = _state.value.copy(whatsNewAutoShowPref = enabled)
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { putBoolean("whats_new_auto_show", enabled) }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AppearanceViewModel(context.applicationContext) as T
            }
    }
}

class AppUpdateViewModel(appContext: Context) : ViewModel() {
    val controller = AppUpdateController(appContext.applicationContext, viewModelScope)

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AppUpdateViewModel(context.applicationContext) as T
            }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.DEBUG) {
            // Keep VmPolicy leak logging active without StrictMode ThreadPolicy frame-stalling UI hooks
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectActivityLeaks()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build()
            )
        }
        enableEdgeToEdge()
        // Screenshots remain explicitly allowed in Fake Frame (no FLAG_SECURE).
        setContent {
            val ctx = LocalContext.current
            val appCtx = remember(ctx) { ctx.applicationContext }
            val appearanceVm: AppearanceViewModel = viewModel(
                factory = remember(appCtx) { AppearanceViewModel.factory(appCtx) }
            )
            val appearance by appearanceVm.state.collectAsStateWithLifecycle()

            val updateVm: AppUpdateViewModel = viewModel(
                factory = remember(appCtx) { AppUpdateViewModel.factory(appCtx) }
            )
            val updateUiState by updateVm.controller.uiState.collectAsStateWithLifecycle()

            val gameFactory = remember(appCtx) {
                GameState.factory(MovieRepository(appCtx), appCtx)
            }
            val state: GameState = viewModel(factory = gameFactory)

            val sysAnimsAllowed = remember(ctx, appearance.animationsPref) {
                areAnimationsAllowed(ctx, appearance.animationsPref)
            }
            val effective = remember(appearance, sysAnimsAllowed) {
                resolveEffectivePrefs(appearance, sysAnimsAllowed)
            }
            val latestTargetFps by rememberUpdatedState(effective.targetFps)

            LaunchedEffect(effective.targetFps) {
                applyWindowFrameRate(this@MainActivity, effective.targetFps)
            }

            LaunchedEffect(appearance.shouldAutoOpenWhatsNew) {
                if (appearance.shouldAutoOpenWhatsNew) {
                    state.homeShowsWhatsNew = true
                    appearanceVm.markWhatsNewSeen()
                }
            }

            // Launch check after first rendered frame on Dispatchers.IO
            LaunchedEffect(updateVm) {
                withFrameNanos { }
                updateVm.controller.checkOnLaunchOnce()
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, updateVm) {
                val obs = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            updateVm.controller.retryInstallAfterResume()
                            updateVm.controller.checkOnLaunchIfNeeded()
                            state.lanSession.onAppResume()
                            applyWindowFrameRate(this@MainActivity, latestTargetFps)
                            if (Build.VERSION.SDK_INT >= 33) {
                                this@MainActivity.setRecentsScreenshotEnabled(true)
                            }
                        }
                        Lifecycle.Event.ON_PAUSE -> {
                            state.saveActiveSessionSnapshot()
                            val hasSensitive = state.lanSession.hasSensitiveOverlayVisible() ||
                                state.hasSensitivePassAndPlayOverlayVisible()
                            if (Build.VERSION.SDK_INT >= 33) {
                                this@MainActivity.setRecentsScreenshotEnabled(!hasSensitive)
                            }
                            if (!this@MainActivity.isChangingConfigurations) {
                                state.lanSession.hideSensitiveOverlaysOnBackground()
                                state.hideSensitivePassAndPlayOverlaysOnBackground()
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            FakeFrameTheme(
                themeMode = appearance.themeMode,
                customHue = appearance.customHue,
                animationsOn = effective.animationsOn
            ) {
                Game(
                    s = state,
                    themeMode = appearance.themeMode,
                    onThemeChange = appearanceVm::setTheme,
                    animationsOn = effective.animationsOn,
                    animationsPreference = appearance.animationsPref,
                    onAnimationsChange = appearanceVm::setAnimations,
                    visual3dPreference = appearance.visual3dPref,
                    onVisual3dChange = appearanceVm::setVisual3d,
                    visual3dOn = effective.visual3dOn,
                    effectiveFps = effective.targetFps,
                    soundEffectsPreference = appearance.soundEffectsPref,
                    onSoundEffectsChange = appearanceVm::setSoundEffects,
                    hapticsPreference = appearance.hapticsPref,
                    onHapticsChange = appearanceVm::setHaptics,
                    effectiveSoundEffects = effective.soundEffectsOn,
                    effectiveHaptics = effective.hapticsOn,
                    batterySaverPreference = appearance.batterySaverPref,
                    onBatterySaverChange = appearanceVm::setBatterySaver,
                    preferredFps = appearance.preferredFps,
                    onPreferredFpsChange = appearanceVm::setPreferredFps,
                    hue = appearance.customHue,
                    onHueChange = appearanceVm::setHue,
                    whatsNewUnread = appearance.whatsNewUnread,
                    onMarkWhatsNewSeen = appearanceVm::markWhatsNewSeen,
                    updateState = updateUiState,
                    onCheckForUpdates = updateVm.controller::checkManually,
                    onUpdateNow = updateVm.controller::startDownload,
                    onUpdateLater = updateVm.controller::dismissLater,
                    onCancelUpdateDownload = updateVm.controller::cancelDownload,
                    onOpenInstallPermission = { updateVm.controller.onPermissionSettingsRequested(ctx) },
                    onRetryUpdateInstall = updateVm.controller::installDownloadedApkAgain,
                    onDismissUpdateError = updateVm.controller::dismissErrorOrReset,
                    onNeverMentionUpdate = updateVm.controller::neverMentionUpdatesAgain,
                    onKeepUpdateReminders = updateVm.controller::keepUpdateRemindersOnDismiss,
                    onResumeUpdateReminders = updateVm.controller::resumeUpdateReminders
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
    visual3dPreference: Boolean = false,
    onVisual3dChange: (Boolean) -> Unit = {},
    visual3dOn: Boolean = false,
    effectiveFps: Int = 0,
    soundEffectsPreference: Boolean = true,
    onSoundEffectsChange: (Boolean) -> Unit = {},
    hapticsPreference: Boolean = true,
    onHapticsChange: (Boolean) -> Unit = {},
    effectiveSoundEffects: Boolean = soundEffectsPreference,
    effectiveHaptics: Boolean = hapticsPreference,
    batterySaverPreference: Boolean = false,
    onBatterySaverChange: (Boolean) -> Unit = {},
    preferredFps: Int = 0,
    onPreferredFpsChange: (Int) -> Unit = {},
    hue: Float = 184f,
    onHueChange: (Float) -> Unit = {},
    whatsNewUnread: Boolean = false,
    onMarkWhatsNewSeen: () -> Unit = {},
    updateState: UpdateUiState = UpdateUiState(),
    onCheckForUpdates: () -> Unit = {},
    onUpdateNow: () -> Unit = {},
    onUpdateLater: () -> Unit = {},
    onCancelUpdateDownload: () -> Unit = {},
    onOpenInstallPermission: () -> Unit = {},
    onRetryUpdateInstall: () -> Unit = {},
    onDismissUpdateError: () -> Unit = {},
    onNeverMentionUpdate: () -> Unit = {},
    onKeepUpdateReminders: () -> Unit = {},
    onResumeUpdateReminders: () -> Unit = {}
) {
    val p = LocalFakeFramePalette.current
    val feedback = rememberFeedbackService(
        hapticsEnabled = effectiveHaptics,
        soundEnabled = effectiveSoundEffects,
        reducedMotion = !animationsOn
    )

    // Keep the screen awake during any active single-device or LAN round
    KeepScreenOnEffect(s.isActiveRound())

    var pendingBeta3dConfirm by remember { mutableStateOf(false) }

    if (pendingBeta3dConfirm) {
        AlertDialog(
            onDismissRequest = { pendingBeta3dConfirm = false },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("Enable 3D Animation (BETA)?") },
            text = {
                Text("3D animation mode is still in beta and may not work properly on all devices. You can switch back to 2D anytime.")
            },
            confirmButton = {
                ExpressiveTextAction(
                    label = "Enable",
                    color = p.mint,
                    onClick = {
                        pendingBeta3dConfirm = false
                        onVisual3dChange(true)
                    }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Cancel",
                    color = p.textMuted,
                    onClick = {
                        pendingBeta3dConfirm = false
                    }
                )
            }
        )
    }

    var pendingNavigation by remember { mutableStateOf<String?>(null) }
    var helpMode by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    LaunchedEffect(s.screen, s.topTab) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }
    val showSnackbar: (String, String?, (() -> Unit)?) -> Unit = { msg, actionLabel, onAction ->
        uiScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }

    val navigate: (String) -> Unit = { target ->
        if (s.isActiveRound() || s.screen == "party") {
            pendingNavigation = target
        } else {
            s.navigateTo(target)
        }
    }

    BackHandler(enabled = s.screen != "home" || s.homeShowsWhatsNew) {
        if (s.screen == "home" && s.homeShowsWhatsNew) {
            s.homeShowsWhatsNew = false
            return@BackHandler
        }
        val backTarget = when {
            s.screen in setOf("setup", "players", "settings", "party_hub", "lan_host_setup", "lan_join") -> "home"
            s.screen == "feedback" -> "settings"
            s.screen in setOf("lan_lobby", "lan_game") -> "home"
            s.screen == "profile" -> s.profileReturnScreen
            s.screen == "library" -> s.libraryReturnScreen
            s.screen.startsWith("game_") -> "party_hub"
            s.screen in setOf(
                "charades", "forehead", "forbidden", "likely", "categories",
                "stopwatch", "hot_bomb", "prompt_impostor", "fact_fiction",
                "wrong_answers", "prove_it", "budget_draft", "wink_murder",
                "dont_say_same", "two_truths", "secret_scale", "game_night"
            ) -> "party_hub"
            s.screen == "party" -> "setup"
            s.screen == "result" -> "setup"
            else -> "setup"
        }
        navigate(backTarget)
    }

    CompositionLocalProvider(
        LocalFeedback provides feedback,
        LocalShowSnackbar provides showSnackbar,
        LocalVisual3dEnabled provides visual3dOn,
        LocalBatterySaverActive provides batterySaverPreference,
        LocalTargetFps provides effectiveFps,
        LocalOnToggleVisual3d provides {
            if (!batterySaverPreference) {
                if (!visual3dPreference) {
                    pendingBeta3dConfirm = true
                } else {
                    onVisual3dChange(false)
                }
            }
        }
    ) {
        Surface(
            color = p.bg,
            contentColor = p.text,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                val showBottomNav = s.screen == "home" || s.screen == "players"

                Box(
                    modifier = Modifier
                        .widthIn(max = SizeTokens.maxTabletWidth)
                        .fillMaxSize()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (s.message.isNotBlank()) {
                            Surface(
                                shape = FakeFrameShapes.medium,
                                color = p.surfaceHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.gutter, vertical = Spacing.xs)
                            ) {
                                Text(
                                    text = s.message,
                                    color = p.accentText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            AnimatedContent(
                                targetState = s.screen,
                                transitionSpec = {
                                    if (!animationsOn) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        val isBack = targetState == "home" ||
                                            (initialState in listOf("reveal", "discussion", "vote", "result") && targetState == "setup")
                                        val shift = if (isBack) -10 else 10
                                        (fadeIn(tween(MotionTokens.DURATION_BASE, easing = MotionTokens.easeStandard)) +
                                            slideInVertically(tween(MotionTokens.DURATION_BASE, easing = MotionTokens.easeStandard)) { shift }) togetherWith
                                            fadeOut(tween(MotionTokens.DURATION_FAST, easing = MotionTokens.easeStandard))
                                    }
                                },
                                label = "screenStage"
                            ) { targetScreen ->
                                when (targetScreen) {
                                    "home" -> HomeScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        whatsNewUnread = whatsNewUnread,
                                        onMarkWhatsNewSeen = onMarkWhatsNewSeen,
                                        onShowHelp = { helpMode = it }
                                    )
                                    "players" -> PlayersScreen(s = s, animationsOn = animationsOn)
                                    "lan_host_setup" -> HostLanSetupScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestEditProfile = {
                                            s.openProfileEditor(returnTo = "lan_host_setup")
                                        }
                                    )
                                    "lan_join" -> JoinLanScreen(
                                        s = s,
                                        animationsOn = animationsOn
                                    )
                                    "lan_lobby" -> LanLobbyScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("home") }
                                    )
                                    "lan_game" -> LanGameScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("home") }
                                    )
                                    "profile" -> ProfileEditorScreen(
                                        initialProfile = s.localProfile,
                                        isOnboarding = s.profileIsOnboarding,
                                        animationsOn = animationsOn,
                                        onSave = { name, avIdx, colIdx, frame ->
                                            s.saveLocalProfile(name, avIdx, colIdx, frame)
                                        },
                                        onSkip = if (s.profileIsOnboarding) {
                                            { s.skipProfileOnboarding() }
                                        } else null,
                                        onReset = if (!s.profileIsOnboarding) {
                                            {
                                                s.resetLocalProfile()
                                                showSnackbar("Local profile reset", null, null)
                                            }
                                        } else null,
                                        onBack = {
                                            s.profileOnboardingNext = null
                                            s.navigateTo(s.profileReturnScreen)
                                        }
                                    )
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
                                    "party_hub" -> com.fakeframes.game.games.GameHubScreen(
                                        s = s,
                                        hubState = s.hubState,
                                        animationsOn = animationsOn,
                                        onLaunchRoute = { route -> s.navigateTo(route) }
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
                                    "stopwatch" -> StopwatchImpostorScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "stopwatch" }
                                    )
                                    "hot_bomb" -> HotBombScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "hot_bomb" }
                                    )
                                    "prompt_impostor" -> PromptImpostorScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "prompt_impostor" }
                                    )
                                    "two_truths" -> TwoTruthsScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "two_truths" }
                                    )
                                    "fact_fiction" -> FactFictionScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "fact_fiction" }
                                    )
                                    "wrong_answers" -> WrongAnswersScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "wrong_answers" }
                                    )
                                    "dont_say_same" -> DontSaySameScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "dont_say_same" }
                                    )
                                    "prove_it" -> ProveItScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "prove_it" }
                                    )
                                    "secret_scale" -> SecretScaleScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "secret_scale" }
                                    )
                                    "game_night" -> GameNightScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "game_night" }
                                    )
                                    "budget_draft" -> BudgetDraftScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "budget_draft" }
                                    )
                                    "wink_murder" -> WinkMurderScreen(
                                        s = s,
                                        animationsOn = animationsOn,
                                        onRequestLeave = { navigate("party_hub") },
                                        onShowHelp = { helpMode = "wink_murder" }
                                    )
                                    "settings" -> ThemesAndSettingsScreen(
                                        s = s,
                                        themeMode = themeMode,
                                        customHue = hue,
                                        animationsPreference = animationsPreference,
                                        soundEffectsPreference = soundEffectsPreference,
                                        hapticsPreference = hapticsPreference,
                                        animationsOn = animationsOn,
                                        updateState = updateState,
                                        onCheckForUpdates = onCheckForUpdates,
                                        onThemeChange = onThemeChange,
                                        onCustomHueChange = onHueChange,
                                        onAnimationsChange = onAnimationsChange,
                                        onSoundEffectsChange = onSoundEffectsChange,
                                        onHapticsChange = onHapticsChange,
                                        batterySaverPreference = batterySaverPreference,
                                        onBatterySaverChange = onBatterySaverChange,
                                        visual3dPreference = visual3dPreference,
                                        onVisual3dChange = { enabled ->
                                            if (enabled) {
                                                pendingBeta3dConfirm = true
                                            } else {
                                                onVisual3dChange(false)
                                            }
                                        },
                                        preferredFps = preferredFps,
                                        onPreferredFpsChange = onPreferredFpsChange,
                                        onOpenFeedback = { kind -> s.openFeedback(kind) },
                                        onResumeUpdateReminders = onResumeUpdateReminders,
                                        onBack = { s.navigateTo("home") }
                                    )
                                    "feedback" -> FeedbackScreen(
                                        themeMode = themeMode,
                                        offlineCatalogSize = s.totalKnownLibraryCount(),
                                        lastTrackedScreen = s.lastTrackedScreen,
                                        initialKind = s.feedbackInitialKind,
                                        initialTitle = s.feedbackPrefillTitle,
                                        animationsOn = animationsOn,
                                        onBack = { s.navigateTo("settings") }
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
                                    else -> when {
                                        targetScreen.startsWith("game_card/") -> {
                                            val gid = targetScreen.removePrefix("game_card/")
                                            com.fakeframes.game.games.CardDeckGameScreen(
                                                gameId = gid,
                                                s = s,
                                                session = s.cardDeckSession,
                                                animationsOn = animationsOn,
                                                onRequestLeave = { navigate("party_hub") },
                                                onShowHelp = { helpMode = gid }
                                            )
                                        }
                                        targetScreen.startsWith("game_vote/") -> {
                                            val gid = targetScreen.removePrefix("game_vote/")
                                            com.fakeframes.game.games.VotingGameScreen(
                                                gameId = gid,
                                                s = s,
                                                session = s.votingGamesSession,
                                                animationsOn = animationsOn,
                                                onRequestLeave = { navigate("party_hub") },
                                                onShowHelp = { helpMode = gid }
                                            )
                                        }
                                        targetScreen.startsWith("game_quick/") -> {
                                            val gid = targetScreen.removePrefix("game_quick/")
                                            com.fakeframes.game.games.QuickFireGameScreen(
                                                gameId = gid,
                                                s = s,
                                                session = s.quickFireSession,
                                                animationsOn = animationsOn,
                                                onRequestLeave = { navigate("party_hub") },
                                                onShowHelp = { helpMode = gid }
                                            )
                                        }
                                        targetScreen.startsWith("game_intruder/") -> {
                                            val gid = targetScreen.removePrefix("game_intruder/")
                                            com.fakeframes.game.games.IntruderGameScreen(
                                                gameId = gid,
                                                s = s,
                                                session = s.intruderGamesSession,
                                                animationsOn = animationsOn,
                                                onRequestLeave = { navigate("party_hub") },
                                                onShowHelp = { helpMode = gid }
                                            )
                                        }
                                        targetScreen.startsWith("game_bluff/") -> {
                                            val gid = targetScreen.removePrefix("game_bluff/")
                                            com.fakeframes.game.games.BluffAndPickGameScreen(
                                                gameId = gid,
                                                s = s,
                                                session = s.bluffPickSession,
                                                animationsOn = animationsOn,
                                                onRequestLeave = { navigate("party_hub") },
                                                onShowHelp = { helpMode = gid }
                                            )
                                        }
                                        targetScreen.startsWith("game_dial/") -> {
                                            val gid = targetScreen.removePrefix("game_dial/")
                                            com.fakeframes.game.games.DialAndGridGameScreen(
                                                gameId = gid,
                                                s = s,
                                                session = s.dialGridSession,
                                                animationsOn = animationsOn,
                                                onRequestLeave = { navigate("party_hub") },
                                                onShowHelp = { helpMode = gid }
                                            )
                                        }
                                        targetScreen.startsWith("game_role/") -> {
                                            val gid = targetScreen.removePrefix("game_role/")
                                            com.fakeframes.game.games.HiddenRoleGameScreen(
                                                gameId = gid,
                                                s = s,
                                                session = s.hiddenRoleSession,
                                                animationsOn = animationsOn,
                                                onRequestLeave = { navigate("party_hub") },
                                                onShowHelp = { helpMode = gid }
                                            )
                                        }
                                        targetScreen.startsWith("game_team/") -> {
                                            val gid = targetScreen.removePrefix("game_team/")
                                            com.fakeframes.game.games.TeamAndCodewordGameScreen(
                                                gameId = gid,
                                                s = s,
                                                session = s.teamCodewordSession,
                                                animationsOn = animationsOn,
                                                onRequestLeave = { navigate("party_hub") },
                                                onShowHelp = { helpMode = gid }
                                            )
                                        }
                                        targetScreen.startsWith("game_special/") -> {
                                            val gid = targetScreen.removePrefix("game_special/")
                                            com.fakeframes.game.games.SpecialGameScreen(
                                                gameId = gid,
                                                s = s,
                                                session = s.specialGamesSession,
                                                animationsOn = animationsOn,
                                                onRequestLeave = { navigate("party_hub") },
                                                onShowHelp = { helpMode = gid }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showBottomNav) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                                    .padding(horizontal = Spacing.gutter, vertical = Spacing.md)
                            ) {
                                FloatingPillBottomNav(
                                    activeTab = s.topTab,
                                    animationsOn = animationsOn,
                                    onSelect = { tab ->
                                        when (tab) {
                                            "home" -> s.navigateTo("home")
                                            "players" -> s.navigateTo("players")
                                        }
                                    }
                                )
                            }
                        }
                    }

                    LanReconnectingBanner(
                        attempt = s.lanSession.reconnectingAttempt,
                        onRetryNow = { s.lanSession.retryReconnectNow() },
                        animationsOn = animationsOn,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = Spacing.xl)
                    )

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .padding(
                                start = Spacing.gutter,
                                end = Spacing.gutter,
                                bottom = if (showBottomNav) 88.dp else Spacing.gutter
                            )
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = FakeFrameShapes.pill,
                            containerColor = p.surfaceHighest,
                            contentColor = p.text,
                            actionColor = p.accentText
                        )
                    }
                }
            }
        }
    }

    if (updateState.phase != UpdateDialogPhase.HIDDEN && updateState.manifest != null) {
        AppUpdateDialog(
            updateState = updateState,
            animationsOn = animationsOn,
            onUpdateNow = onUpdateNow,
            onLater = onUpdateLater,
            onCancelDownload = onCancelUpdateDownload,
            onOpenInstallPermission = onOpenInstallPermission,
            onRetryInstall = onRetryUpdateInstall,
            onRetryDownload = onUpdateNow,
            onDismissError = onDismissUpdateError,
            onNeverMention = onNeverMentionUpdate,
            onKeepReminding = onKeepUpdateReminders
        )
    }

    s.lanSession.fatalError?.let { err ->
        LanSessionFatalDialog(
            error = err,
            onConfirmExit = {
                s.lanSession.clearFatalError()
                s.navigateTo("home")
            }
        )
    }

    if (pendingNavigation != null) {
        val isLanLeave = s.screen in setOf("lan_lobby", "lan_game")
        val isLanHost = isLanLeave && s.lanSession.roleMode == LanRoleMode.HOST
        AlertDialog(
            onDismissRequest = { pendingNavigation = null },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = {
                Text(
                    when {
                        isLanHost -> "Close LAN room?"
                        isLanLeave -> "Leave LAN room?"
                        else -> "Leave this round?"
                    }
                )
            },
            text = {
                Text(
                    when {
                        isLanHost -> "Closing the room will disconnect all joined players and end this LAN session."
                        isLanLeave -> "Leave this multiplayer session and return Home."
                        else -> "Your current round will be discarded. Saved players and scores stay intact."
                    }
                )
            },
            confirmButton = {
                ExpressiveTextAction(
                    label = when {
                        isLanHost -> "Close room"
                        isLanLeave -> "Leave room"
                        else -> "Leave round"
                    },
                    color = p.dangerText,
                    onClick = {
                        pendingNavigation?.let { s.navigateTo(it) }
                        pendingNavigation = null
                    }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Keep playing",
                    color = p.text,
                    onClick = { pendingNavigation = null }
                )
            }
        )
    }

    if (helpMode != null) {
        val mode = helpMode!!
        val catalogDef = com.fakeframes.game.games.findGameDefinition(mode)
        if (catalogDef != null) {
            com.fakeframes.game.games.HowToPlayBottomSheet(
                game = catalogDef,
                animationsOn = animationsOn,
                onDismiss = { helpMode = null },
                onStartGame = { helpMode = null },
                onSkipRulesNextTime = {
                    s.hubState.setSkipRules(catalogDef.id, true)
                    helpMode = null
                },
                onReportBug = { game ->
                    helpMode = null
                    s.openFeedback(FeedbackKind.BUG, "${game.title}: ")
                }
            )
        } else {
        val (title, body) = when (mode) {
            "movie" -> "How to play · Movie Impostor" to
                "Choose 3–20 players and movie filters. Everyone passes the phone and checks their private card: crew players see the movie title, release year, cast, director, and genres; impostors see only the movie's genre and main actor. One player kicks off the discussion clockwise, then everyone votes privately. Winning team players earn +1 point each; ties earn 0 points."
            "word" -> "How to play · Word Impostor" to
                "Completely offline bluffing! Most players see the secret word while impostors get either the broad word category or no hint at all. One player starts giving clues clockwise without saying the word, then vote privately."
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
            "stopwatch" -> "How to play · Stopwatch Impostor" to
                "3–20 players: crew see the crew target time; impostors see a plausible decoy target (or blind '??.??'). Everyone runs a monotonic blind stopwatch (pausing background invalidates the run), discusses the results timeline, and votes (+1 crew / +2 undetected impostor)."
            "hot_bomb" -> "How to play · Hot Bomb & Duel" to
                "Name something matching the category and pass the phone before the secret monotonic fuse blows! Supports 3-lives elimination, customizable range (default 10–30s), host Undo pass/restore life, or 2P Split Duel."
            "prompt_impostor" -> "How to play · Question Impostor" to
                "Each player secretly answers a question or number estimate. Impostors receive a related twist prompt! Answers show without revealing the questions until everyone votes (+1 crew / +2 impostor)."
            "two_truths" -> "How to play · Two Truths and a Lie" to
                "One storyteller secretly enters two truths and one lie, then hides their lie choice before showing the room. Non-storytellers vote secretly on the lie (+1 correct guess; storyteller +1 if under half spot it)."
            "fact_fiction" -> "How to play · Fact or Fiction" to
                "Crew members read an astonishing real trivia fact; the impostor only sees the topic name and must bluff a believable fact aloud before the secret vote."
            "wrong_answers" -> "How to play · Wrong Answers Only" to
                "Shout an intentionally WRONG answer before the 4s timer expires! Defaults to 3 lives with Skip, Undo, difficulty decks, or Casual mode."
            "dont_say_same" -> "How to play · Don't Say the Same" to
                "2–20 players: think silently during the 5s timer, shout ONE answer on 3-2-1, and anyone who matches answers loses a life! Includes Undo and Casual scoring."
            "prove_it" -> "How to play · Prove It!" to
                "Draw a topic, escalate live bids ('Raise Bid'), then challenge with Prove It! Beat the 30s clock (+1 pt) or lose a point to the challenger!"
            "secret_scale" -> "How to play · Secret Scale" to
                "One clue giver peaks at a 0–100 target between two extremes and gives one fitting clue. Friends slide the marker or use +/- steppers to score up to 4 pts!"
            "game_night" -> "How to play · Game Night Playlist" to
                "Queue multiple party games in custom order, reuse your active squad and session leaderboard, skip or jump to recommended next picks offline!"
            "budget_draft" -> "How to play · \$20 Draft" to
                "Two players or teams build the ultimate 5-part lineup under a strict \$20 budget (\$5 / \$3 / \$1 tiers), compare squads side-by-side, and let the room crown a winner."
            "wink_murder" -> "How to play · Wink Murder" to
                "Deal secret roles (Murderer, optional Detective, Civilians) via pass-and-play cards, then put the phone down. Murderers wink secretly across the room!"
            else -> "How to play · Spill or Thrill" to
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
                ExpressiveTextAction(
                    label = "Got it",
                    color = p.accentText,
                    onClick = { helpMode = null }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Report a bug",
                    color = p.dangerText,
                    onClick = {
                        helpMode = null
                        val cleanModeTitle = title.removePrefix("How to play · ").trim()
                        s.openFeedback(FeedbackKind.BUG, "$cleanModeTitle: ")
                    }
                )
            }
        )
        }
    }
}
