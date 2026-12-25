# Fake Frame — Development & Recovery Checkpoints

Durable checkpoint log for **Fake Frame** (`com.fakeframes.game`, Kotlin + Jetpack Compose + Material 3 Expressive).
No credentials, tokens, signing keystores, or private user data are recorded here.

- **Workspace root:** `FakeFrame/`
- **Version control state:** Not a Git repository (`NO_GIT_REPO` — seeded cleanly from the `existing-android-source/FakeFrames` ZIP baseline; changes tracked via non-destructive file verification and packaged ZIP snapshots).
- **Pre-existing user/preservation guarantees:** Preserves `applicationId = "com.fakeframes.game"`, `SharedPreferences` (`players`, `appearance`, `movie_filters`, `party_prompts`), and `files/wikidata-genres.json`. Earlier `FakeFramesAfterparty/` scratch directory left untouched.

---

## Checkpoint 1 — Baseline Inspection & Recovery Audit
- **Date:** 2026-12-10 / Audit refreshed 2026-12-11
- **Status:** COMPLETED (VERIFIED)
- **Completed work:**
  - Verified project stack in `app/build.gradle.kts`, `build.gradle.kts`, and `settings.gradle.kts`: Native Kotlin + Jetpack Compose + Material 3 Expressive (`1.5.0-alpha17`), `compileSdk = 36`, `targetSdk = 36`, `minSdk = 23`, JDK 17, Gradle Wrapper `8.11.1`, `versionCode = 2`, `versionName = "2.0.0"`.
  - Audited `Fake-Frame-Preview-With-Checkpoints.zip` (`Fake-Frame-Antigravity-Prompt.md` diff vs prior ZIP confirmed the only addition is `## Checkpoints and recovery`).
  - Renamed app branding to **Fake Frame** in `settings.gradle.kts`, `app/src/main/res/values/strings.xml`, `README.md`, and `.github/workflows/build.yml`.
- **Files changed/inspected:** `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`, `.github/workflows/build.yml`
- **Deliverables / artifacts:** Workspace baseline established cleanly without altering host/SDK/security settings.
- **Known problems / notes:** No `.git` repo in source ZIP baseline; `.github/workflows/build.yml` updated from `FakeFrames-debug` to `FakeFrame-debug`.
- **Next step:** Proceed to Checkpoint 2 (Design System, Offline Assets, & Feedback Service verification).

---

## Checkpoint 2 — Design System, Offline Fonts, Icons, Themes & Feedback Service
- **Date:** 2026-12-10 / Verified 2026-12-11
- **Status:** COMPLETED (VERIFIED)
- **Completed work:**
  - Bundled OFL static fonts offline in `app/src/main/res/font/`: `bricolage_grotesque_bold.ttf`, `bricolage_grotesque_extrabold.ttf`, `dm_sans_regular.ttf`, `dm_sans_medium.ttf`, `dm_sans_bold.ttf` (zero runtime font fetches).
  - Implemented Expressive tokens, shapes, alternating player circle/rounded-square avatars, spring/easing `MotionTokens`, `areAnimationsAllowed()` reduced-motion checks, and 5 switchable themes (`Midnight Party`, `Sunny Side`, `Neon Arcade`, `Retro Reel`, `AMOLED Black`) plus collapsible `Follow device` + HSV custom hue wheel in `DesignSystem.kt`.
  - Built reusable vector-only `Components.kt` (`0` emoji / non-BMP characters confirmed across all `.kt` files) and adaptive/round/square launcher mipmaps (`mipmap-anydpi-v26/`, `mipmap-*dpi/`).
  - Implemented `FeedbackServices.kt` (`AppFeedbackService` with `HapticEvent` enum, `VIBRATE` permission in `AndroidManifest.xml`, `>=50ms` haptic throttle, muted/reduced-motion no-ops, missing-vibrator safe fallback).
- **Files changed/inspected:** `DesignSystem.kt`, `FeedbackServices.kt`, `Components.kt`, `AndroidManifest.xml`, `res/font/*.ttf`, `res/mipmap-*`
- **Commands & checks:** Source scan for emojis returned `0` matches; `5` TTF fonts confirmed in `res/font/`.
- **Known problems / notes:** None.
- **Next step:** Proceed to Checkpoint 3 (Data Layer & Preserved Pass-and-Play Game Modes).

---

## Checkpoint 3 — Data Layer & Preserved Game Modes
- **Date:** 2026-12-10 / Verified 2026-12-11
- **Status:** COMPLETED (VERIFIED)
- **Completed work:**
  - **Movie Impostor (`Movies.kt`, `GameState.kt`, `Screens.kt`):** Preserved 3–20-player pass-and-play reveals, discussion timer, private voting (no self-vote), multi-impostor tie rules, and session scoreboard (`+1 pt` per winning player, `0 pt` on tie). Replaced SPARQL with key-free Wikidata Action API (`WIKIDATA_API_URL = "https://www.wikidata.org/w/api.php"`), retained `AtomicFileCacheStore` (`files/wikidata-genres.json`), 12 starter films offline, non-repeating picks, genre clue exclusion, title-spoiler filtering, optional character-name clues, `refreshCached()`, and `Classics` (`<1980`) / decade / `Any year` / language filters.
  - **Word Impostor (`GameState.kt`, `Screens.kt`):** Preserved offline word pack across `Random`, `Animals`, `Objects`, `Jobs`, `Food`, `Nature`, `Places` with toggleable category hint, private reveals, voting, and scoreboard.
  - **Spotlight Shuffle (`PartyMode.kt`):** Preserved participant-supplied-only custom prompt deck (`SharedPreferences("party_prompts")`), `.txt` import (`Truth:` / `Dare:`, 256 KB guard via `readPartyTextSafely()`, deduplication via `parsePartyImport()`), uniform animated wheel spin, Pink/Sky 3D `rotateY` flip card, optional 60s timer, and zero-penalty `Pass (0 pt)`.
  - **Navigation & Accessibility (`MainActivity.kt`, `Screens.kt`):** Predictive `BackHandler` + leave-round confirmation dialog, centered `480.dp` wide-screen column, `safeDrawingPadding()`, `FLAG_SECURE` intentionally omitted (screenshots allowed).
- **Files changed/inspected:** `Movies.kt`, `GameState.kt`, `PartyMode.kt`, `Screens.kt`, `MainActivity.kt`, `sample_truth_or_dare.txt`
- **Known problems / notes:** Movie metadata completeness depends on crowd-curated Wikidata items; missing years/cast/characters/themes are reported honestly and films with zero eligible clues under active filters are skipped. Early preview mockup differences (keeping Word Impostor + Movie library on Home, Movie Impostor pass-and-play instead of buzz-in quiz, custom-only Spotlight Shuffle instead of prewritten heat tiers) follow the mandatory Preservation section.
- **Next step:** Proceed to Checkpoint 4 (Unit Tests, Live Wikidata Verification, Phone & Tablet UI Verification).

---

## Checkpoint 4 — Test Suite, Live Wikidata Check, Phone & Tablet Verification
- **Date:** 2026-12-10
- **Status:** COMPLETED (PRIOR TO FINAL CHECKPOINT SYSTEM UPDATE — SEE CHECKPOINT 5 FOR FULL RE-VERIFICATION)
- **Completed work:**
  - Updated `landscapeOrientation_keepsScreensUsableThroughRotation` in `FakeFramesUiTest.kt` to detect natural device orientation (`Surface.ROTATION_0`) dynamically so both phones (portrait-natural) and tablets (landscape-natural) rotate cleanly across Portrait <-> Landscape.
  - Verified on `FakeFrames_Tablet` (`2560x1600 @ 320dpi`): `10/10` instrumentation tests passed (`0` failed, `0` skipped); visually verified centered `480.dp` tablet layout.
  - Verified on `FakeFrames_Phone` (`1080x2400 @ 420dpi`): `10/10` instrumentation tests passed (`0` failed, `0` skipped) after the `FakeFramesUiTest.kt` fix. Earlier live showcase on identical `src/main` verified real Wikidata download (`10` cached films persisting offline across `am force-stop`), real Android DocumentsUI `.txt` import (`8` prompts), and all 14 visual preview comparisons.
- **Commands & results (on 2026-12-10):**
  - `FakeFrames_Tablet` `:app:connectedDebugAndroidTest`: PASS (`10/10`)
  - `FakeFrames_Phone` `:app:connectedDebugAndroidTest`: PASS (`10/10`)
  - `.\gradlew.bat --no-daemon clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`: PASS (`16/16` unit tests, `0` lint errors / `31` warnings)
  - `apksigner.bat verify --verbose --print-certs`: PASS (`Verifies`, v1=true, v2=true, Android Debug signer)
- **Known problems / notes:** `FakeFrames_SmallPhone` passed `10/10` before the `FakeFramesUiTest.kt` tablet rotation test edit and still needs a post-edit run; `CHECKPOINTS.md` also needs to be packaged inside `FakeFrame-Android-Source.zip`.
- **Next step:** Execute Checkpoint 5 (`FakeFrames_SmallPhone` post-edit verification + clean Gradle test/lint/APK build) and Checkpoint 6 (final ZIP & deliverable verification).

---

## Checkpoint 5 — SmallPhone Re-Verification & Clean Final Build
- **Date:** 2026-12-11
- **Status:** COMPLETED (VERIFIED)
- **Completed work:**
  - Ran clean Gradle build + JVM unit tests + Lint + release APK compile (`.\gradlew.bat --no-daemon clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`): PASS (`97` executed, `1` up-to-date).
  - Executed `:app:connectedDebugAndroidTest` on `FakeFrames_SmallPhone` (`720x1280 @ 320dpi`, Android 16) and inspected `ff_small_home.png` (`360dp` small-screen layout clean, no overlapping controls, floating pill bottom bar above gesture bar).
  - Verified clean unit test, instrumentation test, and lint XML outputs directly on disk.
- **Commands & test results:**
  - `.\gradlew.bat --no-daemon clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` -> PASS (`testDebugUnitTest`: `16/16` passed [`GameStateTest` 11, `MovieRepositoryTest` 3, `PartyModeTest` 2]; `lintDebug`: `0` errors / `31` warnings; `:app:lintVitalRelease` + `:app:assembleRelease`: PASS).
  - `FakeFrames_SmallPhone` `:app:connectedDebugAndroidTest` -> PASS (`10/10` passed, `0` failed, `0` skipped, `41.945s`, `2026-12-11T06:47:42Z`).
  - Note: Android/Kotlin sources and tests under `app/src/` were untouched after `FakeFrames_Phone` (`10/10`) and `FakeFrames_Tablet` (`10/10`) passed, and only `.github/workflows/build.yml` (`name: FakeFrame-debug`) and `CHECKPOINTS.md` exist outside `app/src/`.
- **Files changed/inspected:** `CHECKPOINTS.md`, `.github/workflows/build.yml`, `app/build/test-results/testDebugUnitTest/*.xml`, `app/build/outputs/androidTest-results/connected/debug/*.xml`, `app/build/reports/lint-results-debug.xml`
- **Known problems / notes:** Zero emulators left running (`adb devices -l` returned empty). Release APK (`app-release-unsigned.apk`) remains unsigned until the user supplies their own release keystore.
- **Next step:** Verify APK signatures and package `FakeFrame-Android-Source.zip` (Checkpoint 6).

---

## Checkpoint 6 — APK Verification & Source Packaging
- **Date:** 2026-12-11
- **Status:** COMPLETED (APKs VERIFIED; SOURCE READY FOR ARCHIVING)
- **Completed work:**
  - Copied clean `app-debug.apk` to `../FakeFrame-debug.apk` (`12,984,910` bytes, `SHA-256: 22d46406bb5a722a3402228150301e4e58ba9b83cef7a8cba96454ad13d3ed13`).
  - Verified unsigned release build `app/build/outputs/apk/release/app-release-unsigned.apk` (`9,545,456` bytes, `SHA-256: b158d952b2775755666ee9309650b11cc0cd1dac29a415c457638038d7fcdf92`).
  - Verified debug APK signature with `build-tools/35.0.0/apksigner.bat verify --verbose --print-certs`: `Verifies` (v1 = `true`, v2 = `true`, signer `C=US, O=Android, CN=Android Debug`, cert SHA-256 `e6426f61e26df6493afcdf3882d3191ce7eaf9dc4dd8f8ad3b2247c219fed8f9`).
- **Deliverables:**
  - Debug-signed APK: `../FakeFrame-debug.apk` and `app/build/outputs/apk/debug/app-debug.apk`
  - Unsigned release APK: `app/build/outputs/apk/release/app-release-unsigned.apk`
  - Source ZIP target: `../FakeFrame-Android-Source.zip` (excludes `.gradle/`, `.kotlin/`, `build/`, `.idea/`, `local.properties`, APKs, keystores; includes `CHECKPOINTS.md` and `sample_truth_or_dare.txt`)
  - Sample Truth or Dare file: `sample_truth_or_dare.txt`
- **Next step:** Final delivery (archive integrity and secret/path scan run by `package_ff.py`).

---

## Checkpoint 7 — Offline Malayalam SQLite Database (`CP00`–`CP11`)
- **Date:** 2026-12-11
- **Status:** COMPLETED (VERIFIED — SEE `checkpoints/PROGRESS.md` & `checkpoints/state.json`)
- **Completed work:**
  - Initialized local Git checkpoint history (`main`) and pre-DB backup (`../FakeFrame_backup_pre_db.zip`), plus durable atomic `checkpoints/` tracking (`PROGRESS.md`, `state.json`, `RESUME.md`, `CHANGELOG.md`, `ERRORS.md`).
  - Resumably downloaded and gzip-verified 6 raw IMDb datasets (`1,961,897,058` bytes) outside `FakeFrame/` and Git, extracted `47,628` non-adult `2000–2026` movies (`>= 500` IMDb votes), and cross-verified original spoken language via Wikidata `P364=Q36236`: `671` confirmed playable Malayalam originals (`91` in 2000s, `296` in 2010s, `284` in 2020s), `29` uncertain-language candidates separated cleanly, and `98` non-Malayalam films carrying Malayalam AKAs excluded.
  - Built indexed, `VACUUM`ed `app/src/main/assets/movies.db` (`634,880` bytes, `PRAGMA integrity_check = ok`).
  - Integrated async off-main-thread `SqliteBundledMovieStore` into `MovieRepository`, `GameState`, and UI screens, preserving starter movies, Wikidata sync/cache clearing, and all clue/filter/Word/Spotlight gameplay.
  - Resolved light-theme pill contrast on `LibraryScreen` badges and ran live offline upgrade preservation test + `12/12` instrumented UI tests across `FakeFrames_Phone`, `FakeFrames_SmallPhone`, and `FakeFrames_Tablet`.

---

## Checkpoint 8 — Genre + Main Actor Clues, Crew Director Info & Smooth Animations
- **Date:** 2026-12-11
- **Status:** COMPLETED (VERIFIED)
- **Completed work:**
  - Restricted Movie Impostor clues strictly to **genre + main actor only** (`safeGenreForClue`, `safeMainActorForClue`, `impostorCluesFor` in `Movies.kt` & `GameState.kt`, plus SQLite pre-filtering for non-empty genres + `Actor: %` and replacement of obsolete clue-count / character toggles in `SetupScreen`).
  - Added movie `DIRECTOR` tags (`directors` / Wikidata `P57` / populated across all 12 starter films & 671 bundled Malayalam DB films) strictly to the non-impostor Crew reveal card alongside title, release year, cast, and genres (`Screens.kt`), keeping directors hidden from Impostors.
  - Eliminated Compose animation stutter (`DesignSystem.kt`, `MainActivity.kt`, `Components.kt`, `PartyMode.kt`, `Screens.kt`): replaced layout-thrashing `AnimatedVisibility` inside scroll columns with `Animatable` + GPU `graphicsLayer`, removed RGB overshoot on `animateColorAsState`, guarded active `rememberInfiniteTransition` tickers, eliminated per-frame `Path` / `Paint` / `Color.copy` allocations on wheel spin, confetti, and winner hero, and moved scroll state inside `AnimatedContent`.
  - Updated `GameStateTest.kt`, `MovieRepositoryTest.kt`, `BundledDatabaseTest.kt`, `FakeFramesUiTest.kt`, `ThemeUiTest.kt`, and `README.md`.
- **Commands & test results:**
  - Clean build + JVM unit tests + Lint (`.\gradlew.bat --no-daemon clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`): PASS (`17/17` unit tests [`GameStateTest` 11, `MovieRepositoryTest` 4, `PartyModeTest` 2], `0` lint errors / `31` warnings).
  - `FakeFrames_SmallPhone` `:app:connectedDebugAndroidTest`: PASS (`12/12` passed, `0` failed, `0` skipped).
  - `FakeFrames_Tablet` `:app:connectedDebugAndroidTest`: PASS (`12/12` passed, `0` failed, `0` skipped).
  - `FakeFrames_Phone` `:app:connectedDebugAndroidTest`: PASS (`12/12` passed, `0` failed, `0` skipped).
  - Debug APK `app-debug.apk`: `13,201,271` bytes; unsigned release APK `app-release-unsigned.apk`: `9,721,794` bytes.

---

## Checkpoint 9 — Five New Party Games (`CP12`–`CP17`)
- **Date:** 2026-12-12
- **Status:** COMPLETED (VERIFIED — SEE `checkpoints/PROGRESS.md` & `checkpoints/state.json`)
- **Completed work:**
  - Created pre-change Git tag `pre-five-party-games` (at `79c1001`), backup archive `../FakeFrame_backup_pre_5games.zip`, design spec (`docs/superpowers/specs/2026-12-11-five-new-party-games-design.md`), and TDD implementation plan (`docs/superpowers/plans/2026-12-11-five-new-party-games.md`).
  - Added repository deck queries (`queryFilteredTitles`, `queryDistinctActors`, `queryDistinctCharacters`, `loadDeckPrompts`) reading `assets/movies.db` + Wikidata cache + starter movies off the main thread without duplicating `movies.db`, and lowered flexible roster floor to `2–20` players while retaining `3+` enforcement for Impostor modes.
  - Implemented `PartyPackEngine.kt` (`PartyRoundTimer` with `Lifecycle.Event.ON_PAUSE` freeze, `NonRepeatingDeck`, starter decks, custom `.txt`/in-app prompt parser, and 5 game state machines) and `PartyPackScreens.kt` (`PartyPackHubScreen`, `MovieCharadesScreen`, `ForeheadGuessScreen`, `ForbiddenWordsScreen`, `MostLikelyToScreen`, `CategoriesCountdownScreen`), accessible via the `"Party Pack"` Home card and wired in `MainActivity.kt` with active-round leave confirmation & help dialogs.
- **Commands & test results:**
  - Clean build + JVM unit tests + Lint (`.\gradlew.bat --no-daemon clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`): PASS (`26/26` unit tests [`GameStateTest` 11, `MovieRepositoryTest` 4, `PartyModeTest` 2, `PartyPackEngineTest` 9], `0` lint errors / `32` warnings, `lintVitalRelease` + `assembleRelease` PASS).
  - `FakeFrames_Phone` (`1080x2400 @ 420dpi`, Wi-Fi + Data disabled): PASS (`19/19` passed, `0` failed, `0` skipped), including lifecycle `ON_PAUSE` timer freeze, 2-player roster boundary, rotation, and offline `PartyPackUiTest`.
  - `FakeFrames_SmallPhone` (`720x1280 @ 320dpi`): PASS (`19/19` passed, `0` failed, `0` skipped).
  - `FakeFrames_Tablet` (`2560x1600 @ 320dpi`): PASS (`19/19` passed, `0` failed, `0` skipped).
  - Debug APK `app-debug.apk`: `13,397,871` bytes; unsigned release APK `app-release-unsigned.apk`: `9,852,866` bytes; zero emulators left running (`adb devices -l` empty).

---

## Checkpoint 10 — Settings Consolidation, Non-Impostor Starter, In-App Updater & Performance (`CP18`–`CP24`)
- **Date:** 2026-12-12
- **Status:** COMPLETED (VERIFIED — SEE `checkpoints/PROGRESS.md` & `checkpoints/state.json`)
- **Completed work:**
  - Created Git tag `pre-settings-update-opt` (at `d8ffb2c`), backup archive `../FakeFrame_backup_pre_v2_1.zip`, design spec (`docs/superpowers/specs/2026-12-12-settings-starter-updater-perf-design.md`), and implementation plan (`docs/superpowers/plans/2026-12-12-settings-starter-updater-perf.md`).
  - Configured release keystore signing (`signingConfigs.release` reading `RELEASE_*` from gitignored `local.properties` or env), R8 minification + resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`, `isDebuggable = false`), `proguard-rules.pro`, `baseline-prof.txt` + `androidx.profileinstaller:1.4.0`, `REQUEST_INSTALL_PACKAGES`, and `FileProvider` (`res/xml/file_paths.xml`); bumped `versionCode = 3`, `versionName = "2.1.0"`.
  - Added guaranteed non-impostor starter selection (`selectStartingPlayerIndex`, `GameState.startingPlayerIndex`) for Movie Impostor and Word Impostor (excluded from Spotlight Shuffle and Party Pack), rendered via a `FIRST TO SPEAK` avatar card on `DiscussionScreen`.
  - Consolidated Settings: replaced duplicate theme/library entry points (`Themes` bottom pill, `PartyPackHubScreen` theme button, `HomeScreen` library link) with a single top-right Settings gear icon (`HomeScreen`), clean 2-tab `FloatingPillBottomNav` (`Home | Players`), and categorized `SettingsScreen` (`Appearance`, `Gameplay & Feedback`, `App Updates`, `Movie Data & About`).
  - Implemented `AppUpdater.kt` (`UPDATE_MANIFEST_URL` GitHub template, `updates/latest.json` template, launch post-first-frame check with `5s` timeout on `Dispatchers.IO`, manual Settings check, skipped `versionCode` persistence, mandatory blocking support, HTTPS + GitHub host allowlist across redirects, SHA-256 verification, `ACTION_MANAGE_UNKNOWN_APP_SOURCES` permission resume) and Expressive `AppUpdateDialog` (`UpdateDialog.kt`).
  - Applied whole-app performance optimizations: removed 19 simultaneous `animatePaletteColor` calls in `DesignSystem.kt`, cached `HueWheel` arcs and `PartyMode` Spotlight Shuffle wheel geometry/colors via `drawWithCache` + `tween(3200, FastOutSlowInEasing)` + `snapshotFlow` `>= 40ms` segment ticks, added lifecycle-paused infinite animations, `@Immutable` models, item keys, and off-main-thread `Dispatchers.IO` preferences/URI IO + `SqliteBundledMovieStore.close()`.
- **Commands & test results:**
  - Clean build + JVM unit tests + Lint (`.\gradlew.bat --no-daemon clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest`): PASS (`32/32` unit tests [`AppUpdaterTest` 5, `GameStateTest` 12, `MovieRepositoryTest` 4, `PartyModeTest` 2, `PartyPackEngineTest` 9], `0` lint errors, `lintVitalRelease` PASS).
  - `FakeFrames_Test` (`emulator-5554`, Android 16) `:app:connectedDebugAndroidTest`: PASS (`22/22` passed, `0` failed, `0` skipped); StrictMode logcat check reported `0` `com.fakeframes.game` violations.
  - Signed R8 release APK (`app-release.apk`, `2,292,232` bytes): cold launch + offline Airplane Mode E2E + `FIRST TO SPEAK` starter + Settings theme/update check + temporary Phone/SmallPhone/Tablet layout verification passed on `emulator-5554`; `apksigner verify` confirmed `v1=true, v2=true` on both debug and release APKs.

---

## Checkpoint 11 — Silent Starter Rule, SoundPool SFX Assets, 3D Card-Flip & Prize Wheel Polish (`CP25`)
- **Date:** 2026-12-12
- **Status:** COMPLETED (VERIFIED — SEE `checkpoints/PROGRESS.md` & `checkpoints/state.json`)
- **Completed work:**
  - Hid `"Non-impostor"` rule copy from `DiscussionScreen` (`Screens.kt`) and `"movie"`/`"word"` Help dialogs (`MainActivity.kt`), replacing `"Non-impostor starter · Take turns clockwise."` with `"Start the discussion, then go clockwise."` while preserving silent non-impostor starter selection (`selectStartingPlayerIndex`).
  - Added bespoke offline 22,050 Hz PCM `.wav` SFX assets in `app/src/main/res/raw/` generated via `tools/generate_sfx_assets.py` (`sfx_wheel_tick.wav`, `sfx_soft_tap.wav`, `sfx_card_flip.wav`, `sfx_wheel_land.wav`, `sfx_win_fanfare.wav`) and rewrote `FeedbackServices.kt` to load and play them via `SoundPool` on `Dispatchers.IO`.
  - Added smooth 3D `rotateY` card-flip reveal (`RevealScreen` in `Screens.kt`) supporting card tap or button tap, depth scale lift, mid-flip secret composition gate, activity recreation state retention (`180f`), and playful devil-mascot entrance bounce, plus `VoteScreen` flip SFX/ballot reveal, pulsing timer dot, and bouncy `pressScale` (`Components.kt`) on interactive cards and chips.
  - Upgraded Spotlight Shuffle wheel (`PartyMode.kt`) with an outer dark bezel rim, metallic lemon pegs at slice boundaries, multi-ring center spinner hub, tapered 12-o'clock spring flapper pivoting on peg crossings (`pointerFlick` + pitch-tapering `tickSegment(speedRate)`), and quartic deceleration (`3400ms`) + landing chime (`WHEEL_LAND`).
- **Commands & test results:**
  - Clean build + JVM unit tests + Lint (`.\gradlew.bat --offline --no-daemon clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest`): PASS (`32/32` unit tests, `0` Lint errors, `lintVitalRelease` + `minifyReleaseWithR8` PASS).
  - `FakeFrames_Test` (`emulator-5554`, Android 16) `:app:connectedDebugAndroidTest`: PASS (`22/22` passed, `0` failed, `0` skipped); StrictMode check: `0` `com.fakeframes.game` violations.
  - Signed R8 release walkthrough (`app-release.apk`) verified card-tap flip reveal, neutral starter discussion screen (no `"Non-impostor"` string), and Spotlight Shuffle wheel spin cleanly on `emulator-5554` (`0` StrictMode violations).

---

## Checkpoint 12 — UI Bug Fix, Consistency, Contrast & GPU Micro-Animation Pass (`CP26`)
- **Date:** 2026-12-13
- **Status:** COMPLETED (VERIFIED — SEE `checkpoints/PROGRESS.md` & `checkpoints/state.json`)
- **Completed work:**
  - Created Git checkpoint `pre-ui-polish` at `cd58b42` prior to UI refactor.
  - Added design tokens (`Spacing`: `4/8/12/16/20/24/32.dp`, `SizeTokens`: `minTouchTarget=48.dp`, `iconControl=48.dp`, `timerRingSize=56.dp`, `timerRingStroke=5.dp`, `rosterRowMinHeight=72.dp`, `maxTabletWidth=680.dp`, `FakeFrameShapes`) and theme-aware `ensureReadableText` (`>= 4.5:1` WCAG AA) tokens (`accentText`, `successText`, `dangerText`, `infoText`) in `DesignSystem.kt`.
  - Consolidated shared UI components (`PinnedScreenScaffold` with `WindowInsets.navigationBars.union(WindowInsets.ime)`, `SectionLabel`, `ExpressiveTextAction`, `TrashRemoveIcon`, `EqualScoreboardGrid`, rewritten single-Canvas `CountdownRing` without stray dot/arc clipping, clipped `ExpressiveHeroCard`, `FloatingPillBottomNav`) in `Components.kt`, and removed outer root scrolling from `MainActivity.kt` while keeping `2` bottom tabs (`Home | Players`), `680.dp` tablet cap, and auto-dismissing navigation snackbar.
  - Rebuilt `DiscussionScreen` (single-Canvas `CountdownRing`, equal 4-col scoreboard grid, readable `Voting rule`, clipped hero blob, pinned CTA, 1-line badges), rebuilt `SquadEditorSection` (`>= 72.dp` row, tappable `48.dp` avatar + color chip, filled TextField, `48.dp` trash Remove button, mode-aware `3+` Impostor vs `2+` general/party lock + Undo snackbar), renamed **Spotlight Shuffle** -> **Spill or Thrill** (`Screens.kt`, `PartyMode.kt`, `MainActivity.kt`), wired shared `CountdownRing` into Spill or Thrill, and unified Party Pack & Update screens under tokens (`PartyPackScreens.kt`, `UpdateDialog.kt`).
  - Added lightweight `graphicsLayer` micro-animations respecting `animationsOn` & reduced motion (`CountdownRing` `<= 10s` pulse & zero shake, `ScoreTile` score bump, `DiscussionScreen` starter highlight shuffle, `VoteScreen` press lift/checkmark + sealed handoff badge, `ResultScreen` winner scale & crown bounce, `PartyMode` wheel pull-back anticipation & settle overshoot, `UpdateDialog` smoothed fill + completion check).
- **Commands & test results:**
  - `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest :app:assembleDebug :app:assembleRelease --offline --no-daemon`: PASS (`35/35` JVM unit tests including `DesignSystemContrastTest` 3/3; `26/26` instrumented Compose/Android tests including `ResponsiveUiMatrixTest` and `ModeAwareRosterAndUndoUiTest`; `lintDebug`: `0` errors; StrictMode logcat: `0` violations).
  - Visually inspected 19+ `adb screencap` screenshots of the signed release APK (`app-release.apk`) across `320x640` (`2.0x` fontScale), `360x800` (with IME open), `412x915` (gesture & 3-button nav bars, `0.85x` & `480dpi/1.3x`), `800x1280` tablet portrait, `1280x800` tablet landscape, and all 6 themes + custom hue wheel.
  - Note: `@Preview` annotations were omitted because `androidx.compose.ui:ui-tooling-preview` is not in `app/build.gradle.kts` / offline Gradle cache and no new dependencies were added; runtime viewport/fontScale coverage is provided by `ResponsiveUiMatrixTest` and live emulator screenshots.

---

## Checkpoint 13 — Clean-Room Party Pack Expansion, AGSL Shaders & Motion Upgrades (`CP27`)
- **Date:** 2026-12-24
- **Status:** COMPLETED (VERIFIED — SEE `checkpoints/PROGRESS.md` & `checkpoints/state.json`)
- **Completed work:**
  - Created Git checkpoint `pre-gamebox-inspiration` at `6364c2a` prior to clean-room game and motion expansion while preserving Fake Frame's M3 Expressive UI, Home 4-card layout, and `2`-tab (`Home | Players`) navigation bar.
  - Upgraded tactile and motion infrastructure (`FeedbackServices.kt`, `Components.kt`, `Screens.kt`): added `HapticEvent` cues (`BOMB_TICK`, `BOMB_EXPLODE`, `SWIPE_STEP`, `TILT_CORRECT`, `TILT_SKIP`) with `VibrationEffect` waveform patterns; added API 33+ AGSL `RuntimeShader` + API 23-32 Canvas fallback (`expressiveOrbGlow`, `inkSparkleOverlay`), `elasticSwipeGesture`, `BombFuseVisual`, stroke-trimmed `CheckmarkIcon(..., progress)`, multi-shape `ConfettiOverlay`, and shared vector icons; centered multi-line `ExpressiveChip` text.
  - Expanded Spill or Thrill (`PartyMode.kt`) with `"Finger Hold"` multi-touch spot chooser (plus `"Pick winner now"` accessibility fallback) and `"Bottle Spin"` rotating pointer alongside the existing `"Wheel"` default.
  - Extended `MovieCharadesScreen` and `ForeheadGuessScreen` (`PartyPackEngine.kt`, `PartyPackScreens.kt`) with optional `3-Round Escalation` (Describe / Mime / One Word) and optional accelerometer tilt gestures (hysteresis + cooldown alongside manual buttons).
  - Implemented 8 clean-room offline pass-and-play games in `ExtraGamesEngine.kt`, `ExtraGamesScreens.kt`, `GameState.kt`, and `MainActivity.kt`, registered inside `PartyPackHubScreen` (`5 -> 13` Party Pack entries): `Stopwatch Impostor`, `Hot Bomb` (including `2P Split Duel`), `Prompt Impostor`, `Fact or Fiction`, `Wrong Answers Only`, `Prove It!`, `$20 Draft` (with pinned bottom CTA), and `Wink Murder`.
- **Commands & test results:**
  - `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:lintVitalRelease :app:connectedDebugAndroidTest :app:assembleDebug :app:assembleRelease --offline --no-daemon`: PASS (`42/42` JVM unit tests including `ExtraGamesEngineTest` 7/7; `29/29` instrumented UI tests on `FakeFrames_Test` Android 16 including `ExtraGamesUiTest` 3/3; `lintDebug` & `lintVitalRelease` 0 errors; signed `app-debug.apk` & `app-release.apk`).
  - Visually inspected signed R8 release APK screenshots on `FakeFrames_Test` across Home (`13 GAMES`), Spill or Thrill (`Finger Hold`, `Bottle Spin`), `Hot Bomb` (`2P Split Duel`), `Stopwatch Impostor`, `$20 Draft`, `Movie Charades` (`Round 1/3`), and the Party Pack Hub.

## Checkpoint 14 — Complete Party Games Expansion & Movie Popularity Upgrade (`CP28`–`CP33`)
- **Date:** 2026-12-24
- **Status:** COMPLETED (VERIFIED — SEE `checkpoints/PROGRESS.md` & `checkpoints/state.json`)
- **Completed work:**
  - Created Git checkpoint tag `pre-party-expansion` prior to expanding Party Pack into 16 categorized games plus `Game Night Playlist`, while keeping Fake Frame's M3 Expressive UI, Home 4-card layout, and `2`-tab (`Home | Players`) navigation bar intact.
  - Upgraded **Movie Impostor** popularity ranking (`Movies.kt`, `GameState.kt`, `Screens.kt`): expanded curated starter library (`demoMovies`) from 12 to 51 globally well-known films (`en`, `hi`, `ko`, `ja`, `ml`), added persisted `popularityTier` (`Popular Hits` / `Balanced` / `Full Library`) balancing high-vote hits vs bundled SQLite catalog, updated Wikidata sync sorting (`sitelinks_desc` + `sitelinks * 500` score), and persisted party setup prefs in `party_game_prefs`.
  - Built **Don't Say the Same**, **Two Truths and a Lie**, **Secret Scale**, and **Game Night Playlist**, and upgraded **Hot Bomb**, **Wrong Answers Only**, **Movie Charades**, **Forbidden Words** (48 curated cards + difficulty/deck filters), **Question Impostor**, **Stopwatch Impostor** (decoy target, `FLAG_KEEP_SCREEN_ON`, background invalidation, horizontal timeline), and **Prove It!** (`ExtraGamesEngine.kt`, `ExtraGamesScreens.kt`, `PartyPackEngine.kt`, `PartyPackScreens.kt`, `Components.kt`).
  - Reorganized `PartyPackHubScreen` into 4 requested categories (`Quick & Funny`, `Bluff & Deduction`, `Movie & Performance`, `Creativity & Challenges`) plus `Classic Party Favorites`, inline card previews, and top `Game Night Playlist` launcher.
- **Commands & test results:**
  - `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:lintVitalRelease :app:connectedDebugAndroidTest :app:assembleDebug :app:assembleRelease --offline --no-daemon`: PASS (`50/50` JVM unit tests; `29/29` instrumented Android UI tests on `FakeFrames_Test` Android 16; `lintDebug` & `lintVitalRelease` 0 errors; signed `app-debug.apk` & `app-release.apk`).
  - Visually inspected 10 signed R8 release APK screenshots across Home (`16 GAMES`), Movie Impostor (`MOVIE POPULARITY`), Categorized 16-game Hub, `Game Night Playlist`, `Don't Say the Same`, `Two Truths and a Lie`, `Secret Scale`, `Question Impostor`, `Forbidden Words`, and `Stopwatch Impostor` timeline.


---

## Checkpoint 15 — 49-Game Expansion, 50/50 Split-Tabletop & Test Pruning (`CP34`–`CP39`)
- **Date:** 2026-12-25
- **Status:** COMPLETED (VERIFIED — SEE `checkpoints/PROGRESS.md` & `checkpoints/state.json`)
- **Completed work:**
  - Created Git checkpoint tag `pre-49-games-expansion` before modular expansion.
  - Built 16 modular files under `app/src/main/java/com/fakeframes/game/games/` covering the searchable/filterable 49-game `GameHubScreen` (`2–20` players, `Chill / Spicy / 18+` gate with host confirmation, `All` + 7 categories, `HowToPlayBottomSheet` with persisted `"Skip the rules next time"`), House Rules (`FreeSkipTracker` 2 free skips then `-1 pt`, non-drinking group penalties), `AnimationKit` (stagger cards, result pop, reveal wipe, shuffle highlight, bar-grow votes, spectrum dial, night moon, mic waveform), and `SplitTabletopArena` (`50/50` 180°-rotated opposing pads for 2-player Rapid Duel, Hot Bomb Split Duel, and Couple Connection).
  - Implemented all 49 games (`#1–#49`) across 9 shared engine families (`CardDeck`, `Voting`, `QuickFire`, `Intruder`, `BluffAndPick`, `DialAndGrid`, `HiddenRole`, `TeamTimer`, `Special`), including `#46 Reverse Voice` (`RECORD_AUDIO` runtime-gated PCM sample reversal strictly in RAM) and `#40 Codeword Teams` (`5x5` key-protected board), while keeping preserved modes, themes, Home 4-card entry, and 2-tab bottom navigation intact.
  - Upgraded `PinnedScreenScaffold(fillMaxViewport = true)` and active play screens to utilize the full viewport without clipped controls or dead vertical space.
  - Pruned redundant/trivial unit and duplicate UI tests (`PartyPackUiTest.kt` deleted; redundant token/duplicate palette/trivial formatting tests removed from `DesignSystemContrastTest.kt`, `GameStateTest.kt`, `PartyPackEngineTest.kt`) and replaced with high-signal fairness (`100,000` picks), contrast (`GameCategory.badgeColors`), engine invariant (`FortyNineGamesEngineTest.kt`), and Compose bounds/split-screen tests (`ExtraGamesUiTest.kt`).
- **Commands & test results:**
  - `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:lintVitalRelease :app:connectedDebugAndroidTest :app:assembleDebug :app:assembleRelease --offline --no-daemon`: PASS (`53/53` JVM unit tests; `23/23` instrumented Compose/Android tests on `FakeFrames_Test` Android 16; `lintDebug` & `lintVitalRelease` 0 errors; signed Debug & R8 Release APKs built cleanly).
  - Visually inspected 11 signed Release APK screenshots (`01`..`10` + `04b`) across Home, Hub (`All games` header + 2-line titles), How-To-Play bottom sheet, 50/50 rotated 2P split tabletops (`Rapid Duel`, `Hot Bomb Duel`), `Codeword Teams` `5x5` board & Spymaster key, `Spectrum Clue` dial/reveal, `Party Card Mix` dark theme, and `1280x800` tablet viewport; logcat showed `0` crashes and `0` StrictMode violations.

### Post-Review Polish (`CP39` follow-up)
- Cached `partyGameCatalog` via `by lazy` in `ExtraGamesEngine.kt` instead of remapping on every call.
- Added `maxPlayers` to `GameNightItem` and enforced `playerCount in minPlayers..maxPlayers` in `recommendNextPartyGames`, `GameNightSession.startPlaylist`, and `GameNightScreen` selection chips, while replacing the stale `"charades"` default ID with `"wrong_answers"`.
- Fixed priority behavioral/performance lint issues (`DefaultLocale` in `QuickFireGames.kt`, `UseOfNonLambdaOffsetOverload` via `graphicsLayer` in `TabletopLayouts.kt`, `AutoboxingStateCreation` in `ExtraGamesScreens.kt`, and added `res/xml/data_extraction_rules.xml` alongside `allowBackup="false"`), eliminating all Hints and reducing warnings from `43` (`45` total) to `39` routine style/icon/dependency warnings.
- Updated `README.md` to document the 49-game Party Pack Hub, 51 starter movies, 50/50 Split Tabletop modes, Game Night, and runtime `RECORD_AUDIO` behavior in `#46 Reverse Voice Challenge`.
- Re-verified `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:lintVitalRelease :app:connectedDebugAndroidTest :app:assembleDebug :app:assembleRelease --offline --no-daemon`: `53/53` JVM unit tests (`ExtraGamesEngineTest` `13` tests including `20`-player `maxPlayers` + catalog identity checks), `23/23` instrumented UI tests, `0` lint errors.
