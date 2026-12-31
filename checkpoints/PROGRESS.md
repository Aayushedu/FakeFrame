# Fake Frame — Offline Malayalam Database Progress

- **Updated (UTC):** 2026-12-31T14:15:55Z
- **Paused:** `False`
- **Git:** branch=`main`, commit=`ae6c1cd`, dirty=`True`

## Checkpoints

### CP00 — Inspect source and create a backup `[DONE]` (completed)
- **Last update:** 2026-12-11T07:07:07Z
- **Completed:**
  - Verified existing Kotlin/Compose Fake Frame baseline (FakeFrame/)
  - Preserved FakeFrame-Android-Source.zip as pre-DB backup FakeFrame_backup_pre_db.zip
  - Copied original build_malayalam_movies_2000_2026.py unchanged to tools/
  - Initialized local git checkpoint commit without global config changes
- **Artifacts:**
  - `../FakeFrame_backup_pre_db.zip`
  - `tools/build_malayalam_movies_2000_2026.py`
  - `tools/checkpoint_manager.py`
- **Validation:**
  - Baseline APK FakeFrame-debug.apk (12,984,910 bytes) and 16/16 unit tests already verified
- **Next action:** Run CP01 to verify Python, SQLite, JDK, Gradle, Git, disk space, and IMDb/Wikidata endpoints

### CP01 — Verify Python and development tools `[DONE]` (completed)
- **Last update:** 2026-12-11T07:08:05Z
- **Completed:**
  - Verified Python 3.12.10, SQLite 3.49.1, JDK 17.0.21, Git 2.55.0, Gradle 8.11.1
  - Confirmed 153+ GB free disk space
  - Verified https://datasets.imdbws.com/ HTTP 200 + Accept-Ranges: bytes and Wikidata API HTTP 200
- **Validation:**
  - Toolchain and HTTP Range support verified cleanly
- **Next action:** Implement resumable downloader and execute CP02

### CP02 — Download IMDb datasets `[DONE]` (completed)
- **Last update:** 2026-12-11T07:15:43Z
- **Completed:**
  - Downloaded and gzip-verified all 6 IMDb TSV files
  - title.ratings.tsv.gz (8,802,999 bytes)
  - title.basics.tsv.gz (231,973,907 bytes)
  - title.crew.tsv.gz (84,565,554 bytes)
  - title.akas.tsv.gz (527,551,595 bytes)
  - name.basics.tsv.gz (314,263,489 bytes)
  - title.principals.tsv.gz (794,739,514 bytes)
- **Artifacts:**
  - `../FakeFrame_imdb_work\raw`
- **Validation:**
  - All 6 .tsv.gz files matched Content-Length and passed streaming gzip decompression; total raw size = 1,961,897,058 bytes (1961.90 MB)
- **Next action:** Run CP03 extraction of 2000-2026 >=500-vote IMDb movie candidates + Malayalam AKA hints

### CP03 — Extract Malayalam movie candidates `[DONE]` (completed)
- **Last update:** 2026-12-11T07:17:54Z
- **Completed:**
  - Scanned 13,058,755 IMDb title rows -> 47,628 movies (2000-2026, >= 500 votes)
  - Captured IMDb AKA signals: 240 with Malayalam script/AKA lang, 38,085 with region=IN (kept only as candidate signals, not proof)
- **Artifacts:**
  - `../FakeFrame_imdb_work\stage\imdb_candidates.json`
  - `../FakeFrame_imdb_work\stage\imdb_extract_summary.json`
- **Validation:**
  - Extracted 47,628 candidate pool with directors, top-5 cast, character names, ratings, votes, runtime
- **Next action:** Run CP04 Wikidata original-language verification and theme/character/actor enrichment

### CP04 — Verify languages and enrich metadata `[DONE]` (completed)
- **Last update:** 2026-12-11T07:48:19Z
- **Completed:**
  - Verified original spoken language via Wikidata P364: 671 confirmed Malayalam originals
  - Separated 29 uncertain candidates into uncertain_malayalam_report.json (never promoted from translated AKA titles)
  - Excluded 98 dubbed/non-Malayalam films that carried a Malayalam AKA/mlwiki link
- **Artifacts:**
  - `../FakeFrame_imdb_work\stage\classified_records.json`
  - `../FakeFrame_imdb_work\stage\uncertain_malayalam_report.json`
- **Validation:**
  - Confirmed=671, Uncertain=29, Dubbed/Non-ML-Excluded=98
- **Next action:** Run CP05 clean, validate, spoiler-filter clues, and deduplicate records

### CP05 — Clean, validate, and deduplicate records `[DONE]` (completed)
- **Last update:** 2026-12-11T07:48:37Z
- **Completed:**
  - Cleaned and deduplicated confirmed Malayalam movies -> 671 playable records
  - Removed 0 duplicates and skipped 0 records lacking safe eligible clues
- **Artifacts:**
  - `../FakeFrame_imdb_work\stage\clean_malayalam_records.json`
- **Validation:**
  - Playable count = 671 (with characters disabled: 671)
  - Zero genre/synopsis clues and zero title-spoiler clues verified
- **Next action:** Run CP06 to build, index, VACUUM, and integrity-check app/src/main/assets/movies.db

### CP06 — Generate and optimize SQLite database `[DONE]` (completed)
- **Last update:** 2026-12-11T07:48:40Z
- **Completed:**
  - Generated indexed, VACUUMed SQLite asset at app/src/main/assets/movies.db (671 rows)
  - Indexes created: idx_movies_filter, idx_movies_title_year, idx_movies_votes
- **Artifacts:**
  - `app/src/main/assets/movies.db`
- **Validation:**
  - PRAGMA integrity_check = ok; row count = 671; SQLite size = 634,880 bytes (620.0 KB); sha256=c5c2d61dbdec9cfd...
- **Next action:** Execute CP07 to integrate async indexed SqliteBundledMovieStore into MovieRepository and GameState

### CP07 — Integrate database into the Android app `[DONE]` (completed)
- **Last update:** 2026-12-11T07:52:42Z
- **Completed:**
  - Extended Movie dataclass in Movies.kt with optional IMDb/Wikidata/director/rating/votes/runtime fields while keeping legacy JSON compatibility
  - Implemented BundledMovieStore and async indexed SqliteBundledMovieStore unpacking assets/movies.db off main thread
  - Updated MovieRepository and GameState to unify cached + bundled SQLite + starter libraries asynchronously with uniform random selection, deduplication, and cache-clear preservation
  - Updated Home, Setup, and Library screens in Screens.kt plus unit/UI tests

### CP08 — Verify gameplay and clue-generation compatibility `[DONE]` (completed)
- **Last update:** 2026-12-11T08:59:58Z
- **Completed:**
  - Restricted Movie Impostor clues strictly to Genre + Main actor only and added Crew-only Director metadata (P57 + 12 starter films + 671 bundled Malayalam DB films)
  - Eliminated Compose layout-thrashing and per-frame allocations across animations and Spotlight Shuffle wheel spin
  - Verified 17/17 JVM unit tests cleanly against the updated clue and director rules
- **Validation:**
  - GameStateTest (11), MovieRepositoryTest (4), PartyModeTest (2): 17/17 passed, 0 failed, 0 skipped
- **Next action:** Finalize CP09 build verification and start CP10 device regression tests

### CP09 — Compile APK and resolve build errors `[DONE]` (completed)
- **Last update:** 2026-12-11T08:59:58Z
- **Completed:**
  - Built debug APK (13,201,271 bytes), androidTest APK, and unsigned release APK (9,721,794 bytes) cleanly
- **Validation:**
  - lintDebug: 0 errors / 31 warnings
  - lintVitalRelease & assembleRelease passed cleanly
- **Next action:** Run CP10 12-test instrumentation suite + upgrade-preserving-preferences + offline tests on Phone, SmallPhone, and Tablet

### CP10 — Perform regression and performance testing `[DONE]` (completed)
- **Last update:** 2026-12-11T08:59:58Z
- **Completed:**
  - Executed 12/12 instrumented regression tests on FakeFrames_SmallPhone (720x1280 @ 320dpi)
  - Executed 12/12 instrumented regression tests on FakeFrames_Tablet (2560x1600 @ 320dpi)
  - Executed 12/12 instrumented regression tests on FakeFrames_Phone (1080x2400 @ 420dpi)
  - Verified Crew DIRECTOR display, Impostor Genre+Main actor-only reveal, ThemeUiTest scroll restoration, and Phone/SmallPhone/Tablet home screenshots
- **Validation:**
  - 36/36 connectedDebugAndroidTest executions passed across SmallPhone (12/12), Tablet (12/12), Phone (12/12)
- **Next action:** Run Phone upgrade-preservation + offline check and 12 UI regression tests on FakeFrames_Phone, FakeFrames_SmallPhone, and FakeFrames_Tablet

### CP11 — Generate final APK and completion report `[DONE]` (completed)
- **Last update:** 2026-12-11T08:59:58Z
- **Completed:**
  - Final clean build passed (:app:testDebugUnitTest 17/17, :app:lintDebug 0 errors, :app:assembleDebug, :app:assembleRelease)
  - All 3 AVD suites re-verified cleanly after final Kotlin/UI/test edits (36/36 passed)
  - Packaged ../FakeFrame-debug.apk and portable ../FakeFrame-Android-Source.zip
- **Artifacts:**
  - `../FakeFrame-debug.apk`
  - `app/build/outputs/apk/debug/app-debug.apk`
  - `app/build/outputs/apk/release/app-release-unsigned.apk`
  - `../FakeFrame-Android-Source.zip`
  - `app/src/main/assets/movies.db`
  - `checkpoints/PROGRESS.md`
  - `checkpoints/state.json`
  - `CHECKPOINTS.md`
- **Validation:**
  - 17/17 unit tests, 36/36 connected UI tests across 3 AVDs, 0 lint errors, apksigner v1+v2 verified
- **Next action:** Delivered and verified; ready for further requests.

### CP12 — Plan design spec and implementation tasks for five new party games `[DONE]` (completed)
- **Last update:** 2026-12-11T09:10:19Z
- **Completed:**
  - Verified ANTIGRAVITY_PROMPT.md/CHECKPOINT_RESUME.md absent; extended tools/checkpoint_manager.py with CP12-CP17 while preserving CP00-CP11
  - Verified 671 SQLite films have 671 Actor sets (1,335 unique actors) and 653 Character sets (2,404 unique characters)
  - Created Git tag pre-five-party-games at 79c1001 and recoverable archive ../FakeFrame_backup_pre_5games.zip
  - Authored design spec and implementation plan under docs/superpowers/
- **Artifacts:**
  - `docs/superpowers/specs/2026-12-11-five-new-party-games-design.md`
  - `docs/superpowers/plans/2026-12-11-five-new-party-games.md`
  - `../FakeFrame_backup_pre_5games.zip`
- **Validation:**
  - Spec and plan self-reviewed against all 5 new game requirements, privacy, lifecycle pause, accessibility, and database integration rules
- **Next action:** Execute Task 1 (CP13): Add repository deck queries and flexible 2+ player support cleanly via TDD

### CP13 — Build shared Party Pack engine, lifecycle timer, 2+ player support, and offline decks `[DONE]` (completed)
- **Last update:** 2026-12-11T09:17:44Z
- **Completed:**
  - Added ForeheadDeckType & repository movie/actor/character queries in Movies.kt without duplicating bundled movies.db
  - Added flexible 2-20 player floor while enforcing 3+ players for Impostor modes in GameState.kt & Screens.kt
  - Implemented PartyPackEngine.kt (PartyRoundTimer with lifecycle pause, NonRepeatingDeck, starter decks, and 5 pure game state machines)
  - Verified all JVM unit tests via TDD Red-Green
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/PartyPackEngine.kt`
  - `app/src/test/java/com/fakeframes/game/PartyPackEngineTest.kt`
- **Validation:**
  - 26/26 unit tests passed ([('GameStateTest', 11, 0), ('MovieRepositoryTest', 4, 0), ('PartyModeTest', 2, 0), ('PartyPackEngineTest', 9, 0)])
- **Next action:** Execute Task 3 & 4 (CP14-CP15): Build Party Pack Hub, Charades, Forehead Guess, and Forbidden Words UI + UI tests

### CP14 — Implement Movie Charades and Forehead Guess screens and repository deck queries `[DONE]` (completed)
- **Last update:** 2026-12-12T11:40:43Z
- **Completed:**
  - Added Party Pack entry card to HomeScreen (preserving original 3 cards) and vector icons in Components.kt
  - Implemented PartyPackHubScreen, LifecycleTimerTicker + RoundTimerBar (ON_PAUSE auto-pause), MovieCharadesScreen, and ForeheadGuessScreen in PartyPackScreens.kt
  - Wired party_hub/charades/forehead navigation, BackHandler leave-round guard, and help dialogs in MainActivity.kt
  - Verified 0 Lint errors, 26/26 unit tests, and 3/3 PartyPackUiTest UI tests on FakeFrames_Phone
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/PartyPackScreens.kt`
  - `app/src/androidTest/java/com/fakeframes/game/PartyPackUiTest.kt`
- **Validation:**
  - 0 lint errors
  - 3/3 PartyPackUiTest tests passed on FakeFrames_Phone(AVD) - 16
- **Next action:** Execute Task 4 (CP15): Add ForbiddenWordsScreen and UI test

### CP15 — Implement Forbidden Words offline deck, rules, and gameplay screen `[DONE]` (completed)
- **Last update:** 2026-12-12T11:44:57Z
- **Completed:**
  - Implemented ForbiddenWordsScreen with upfront rules, private handoff, Correct (+1), Skip (0), Forbidden word used (0), team/player switching, and custom deck format documentation
  - Verified 0 lint errors and 4/4 PartyPackUiTest UI tests passing on FakeFrames_Phone
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/PartyPackScreens.kt`
  - `app/src/androidTest/java/com/fakeframes/game/PartyPackUiTest.kt`
- **Validation:**
  - testDebugUnitTest (26/26), lintDebug (0 errors), PartyPackUiTest (4/4) PASS on FakeFrames_Phone(AVD) - 16
- **Next action:** Execute Task 5 (CP16): Implement MostLikelyToScreen and CategoriesCountdownScreen + UI tests

### CP16 — Implement Most Likely To and Categories Countdown screens and scoring `[DONE]` (completed)
- **Last update:** 2026-12-12T11:49:45Z
- **Completed:**
  - Implemented MostLikelyToScreen (family-friendly starter deck, custom prompt composer & .txt import, compatible Truth prompts option, prompt skip, private ballot, neutral ties, optional scoring)
  - Implemented CategoriesCountdownScreen (14 general & movie categories, shared turn timer, Valid answer / Next player, Out, timeout alerts, winner celebration, early end)
  - Added 7th PartyPackUiTest verifying 2-player roster floor, 3-player Impostor guard, Android ON_PAUSE timer pause/resume, and screen rotation; updated README.md
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/PartyPackScreens.kt`
  - `app/src/androidTest/java/com/fakeframes/game/PartyPackUiTest.kt`
  - `README.md`
- **Validation:**
  - MostLikelyTo & CategoriesCountdown passed on FakeFrames_Phone(AVD) - 16 prior to 7th test addition
- **Next action:** Execute Task 6 (CP17): Clean build + lint + offline Airplane Mode + full 19-test regression suite across Phone, SmallPhone, and Tablet

### CP17 — Verify unit tests, lint, 3-AVD instrumented tests, and final APK/source delivery `[DONE]` (completed)
- **Last update:** 2026-12-12T12:07:56Z
- **Completed:**
  - Verified 26/26 JVM unit tests, 0 Lint errors, clean debug & unsigned release APK builds
  - Verified 57/57 connectedDebugAndroidTest executions across FakeFrames_Phone (19/19 with Wi-Fi+Data OFF), FakeFrames_SmallPhone (19/19), and FakeFrames_Tablet (19/19)
  - Inspected Home and Party Pack screenshots across Phone, SmallPhone, and Tablet layouts cleanly
  - Updated CHECKPOINTS.md, README.md, and packaged ../FakeFrame-debug.apk + ../FakeFrame-Android-Source.zip cleanly
- **Artifacts:**
  - `../FakeFrame-debug.apk`
  - `app/build/outputs/apk/debug/app-debug.apk`
  - `app/build/outputs/apk/release/app-release-unsigned.apk`
  - `../FakeFrame-Android-Source.zip`
  - `CHECKPOINTS.md`
- **Validation:**
  - 26/26 unit tests PASS
  - 57/57 instrumented UI tests PASS across 3 AVDs (0 failures, 0 skipped)
  - 0 lint errors, apksigner verified
- **Next action:** Delivered and verified all 8 party game modes.

### CP18 — Backup, release keystore, and design/plan checkpoints for Settings, Starter, Updater & Performance `[DONE]` (completed)
- **Last update:** 2026-12-12T12:35:52Z
- **Completed:**
  - Created Git tag pre-settings-update-opt at d8ffb2c and backup ZIP FakeFrame_backup_pre_v2_1.zip
  - Generated local release keystore outside repo/ZIP with gitignored local.properties
  - Extended tools/checkpoint_manager.py with CP18-CP24 and authored spec + plan docs
- **Artifacts:**
  - `../FakeFrame_backup_pre_v2_1.zip`
  - `docs/superpowers/specs/2026-12-12-settings-starter-updater-perf-design.md`
  - `docs/superpowers/plans/2026-12-12-settings-starter-updater-perf.md`
- **Validation:**
  - git tag pre-settings-update-opt verified; local.properties ignored by git

### CP19 — Configure release signing, R8 shrinking, Baseline Profile, FileProvider & manifest `[DONE]` (completed)
- **Last update:** 2026-12-12T12:38:21Z
- **Completed:**
  - Configured conditional release signing reading local.properties/env without committing secrets
  - Enabled R8 isMinifyEnabled=true, isShrinkResources=true, isDebuggable=false, versionCode=3 (2.1.0), and buildConfig=true
  - Added app/proguard-rules.pro, app/src/main/baseline-prof.txt, and androidx.profileinstaller:profileinstaller:1.4.0
  - Added REQUEST_INSTALL_PACKAGES, FileProvider, and res/xml/file_paths.xml
- **Remaining:**
  - Verify R8 release build + Baseline Profile + FileProvider + apksigner
- **Artifacts:**
  - `app/build.gradle.kts`
  - `app/proguard-rules.pro`
  - `app/src/main/baseline-prof.txt`
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/res/xml/file_paths.xml`
  - `app/build/outputs/apk/release/app-release.apk`
- **Validation:**
  - assembleDebug + assembleRelease + lintVitalRelease passed
  - apksigner verified v1+v2 signed app-release.apk
- **Next action:** Confirm Gradle build task-2219 finishes cleanly and move to CP20 TDD

### CP20 — Implement guaranteed non-impostor starter logic and in-app updater repository via TDD `[DONE]` (completed)
- **Last update:** 2026-12-12T12:41:21Z
- **Completed:**
  - Added selectStartingPlayerIndex and GameState.startingPlayerIndex ensuring non-impostor starts Movie and Word rounds
  - Implemented AppUpdater.kt (UPDATE_MANIFEST_URL, HTTPS GitHub host allowlist across redirects, SHA-256 verification, 5s timeout, SharedPreferences skip persistence, FileProvider install)
  - Added updates/latest.json template and Release Checklist in README.md
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/GameState.kt`
  - `app/src/main/java/com/fakeframes/game/AppUpdater.kt`
  - `app/src/test/java/com/fakeframes/game/AppUpdaterTest.kt`
  - `updates/latest.json`
  - `README.md`
- **Validation:**
  - testDebugUnitTest passed (GameStateTest 12, MovieRepositoryTest 4, PartyModeTest 2, PartyPackEngineTest 9, AppUpdaterTest 5 = 32/32)
- **Next action:** Write failing unit tests in GameStateTest and AppUpdaterTest, then implement

### CP21 — Build modern single-entry Settings hub, Starter UI card, and Expressive update dialog `[DONE]` (completed)
- **Last update:** 2026-12-12T12:48:03Z
- **Completed:**
  - Added SettingsGearIcon & UpdateArrowIcon vectors in Components.kt
  - Consolidated Navigation: single Settings gear on HomeScreen, removed duplicate Themes bottom tab & PartyPackHub icon, moved Movie library shortcut into Settings + contextual Setup
  - Redesigned SettingsScreen with grouped Appearance, Gameplay & Feedback, App Updates, and Movie Data & About cards
  - Added FIRST TO SPEAK non-impostor starter card on DiscussionScreen and Expressive AppUpdateDialog in UpdateDialog.kt
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/Components.kt`
  - `app/src/main/java/com/fakeframes/game/UpdateDialog.kt`
  - `app/src/main/java/com/fakeframes/game/Screens.kt`
  - `app/src/main/java/com/fakeframes/game/PartyPackScreens.kt`
  - `app/src/main/java/com/fakeframes/game/MainActivity.kt`
- **Next action:** Add SettingsGearIcon, 2-tab nav, grouped SettingsScreen, Starter card on DiscussionScreen, and AppUpdateDialog

### CP22 — Optimize Compose theme switching, Spin wheel, lazy keys, startup IO, and StrictMode `[DONE]` (completed)
- **Last update:** 2026-12-12T12:48:04Z
- **Completed:**
  - Removed 19 animatePaletteColor loops in DesignSystem.kt for instant palette switch
  - Moved HueWheel arcs & PartyMode spin wheel geometry/colors/trig into drawWithCache and added snapshotFlow >=40ms wheel slice haptic ticks
  - Added lifecycle-paused infinite animations, @Immutable models, list item keys, off-main-thread IO prefs reads/writes, and debug StrictMode logging
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/DesignSystem.kt`
  - `app/src/main/java/com/fakeframes/game/PartyMode.kt`
  - `app/src/main/java/com/fakeframes/game/FeedbackServices.kt`
  - `app/src/main/java/com/fakeframes/game/Movies.kt`
  - `app/src/main/java/com/fakeframes/game/PartyPackEngine.kt`
- **Validation:**
  - compileDebugKotlin, compileReleaseKotlin, testDebugUnitTest (32/32), assembleDebug, R8 assembleRelease, lintVitalRelease all passed

### CP23 — Verify unit tests, release/debug builds, StrictMode, and 3-AVD UI regression suite `[DONE]` (completed)
- **Last update:** 2026-12-12T13:17:15Z
- **Completed:**
  - Updated ThemeUiTest, BundledDatabaseTest, FakeFramesUiTest, WordModeUiTest and added UpdateAndStarterUiTest
  - Passed 32/32 JVM unit tests, 0 lintDebug errors, lintVitalRelease, and 22/22 connectedDebugAndroidTest on FakeFrames_Test
  - Verified 0 com.fakeframes.game StrictMode violations and signed release APK offline across Phone, SmallPhone, and Tablet layouts
- **Validation:**
  - 32/32 JVM unit tests PASS
  - 22/22 connectedDebugAndroidTest PASS
  - 0 lintDebug errors
  - 0 com.fakeframes.game StrictMode violations
  - Release APK cold launch + offline Airplane mode + SmallPhone/Tablet screenshots verified
- **Next action:** Update and run UI tests across form factors + inspect StrictMode & release APK

### CP24 — Package signed release/debug APKs, clean source ZIP, and final verification report `[DONE]` (completed)
- **Last update:** 2026-12-12T13:17:15Z
- **Completed:**
  - Verified apksigner v1+v2 certs on FakeFrame-debug.apk and FakeFrame-release.apk
  - Updated CHECKPOINTS.md, README.md, and packaged portable FakeFrame-Android-Source.zip without signing secrets or machine paths
- **Artifacts:**
  - `../FakeFrame-debug.apk`
  - `../FakeFrame-release.apk`
  - `../FakeFrame-Android-Source.zip`
  - `updates/latest.json`
  - `CHECKPOINTS.md`
- **Validation:**
  - apksigner verified on both debug and release APKs
  - ZIP integrity testzip() passed with zero leaks
- **Next action:** All checkpoints CP00-CP24 completed cleanly.

### CP25 — Hide starter rule text, add SoundPool wheel/card SFX, 3D card-flip, and wheel flapper physics `[DONE]` (completed)
- **Last update:** 2026-12-12T13:45:38Z
- **Completed:**
  - Removed player-facing "Non-impostor" wording from DiscussionScreen and Help dialogs
  - Generated 5 offline PCM WAV SFX assets in app/src/main/res/raw/ and integrated IO-thread SoundPool playback in FeedbackServices.kt
  - Added 3D rotateY card-flip reveal with depth scale, mid-flip gating, card-tap trigger, devil bounce, pulsing live timer dot, Vote ballot reveal, and bouncy pressScale
  - Upgraded Spotlight Shuffle prize wheel with outer bezel, metallic pegs, center hub, springy 12-o-clock flapper needle, quartic deceleration, and pitch-tapering peg ticks
- **Artifacts:**
  - `tools/generate_sfx_assets.py`
  - `app/src/main/res/raw/sfx_wheel_tick.wav`
  - `app/src/main/res/raw/sfx_soft_tap.wav`
  - `app/src/main/res/raw/sfx_card_flip.wav`
  - `app/src/main/res/raw/sfx_wheel_land.wav`
  - `app/src/main/res/raw/sfx_win_fanfare.wav`
- **Validation:**
  - testDebugUnitTest: 32/32 passed
  - lintDebug: 0 errors; lintVitalRelease: PASS
  - FakeFrames_Test (emulator-5554) connectedDebugAndroidTest: 22/22 passed; StrictMode FakeFrame violations: 0
  - Signed release APK interactive walkthrough (card-tap 3D flip, neutral starter screen, wheel spin): PASS

### CP26 — UI bug fix, design consistency, WCAG contrast, responsive layout, and GPU micro-animations `[DONE]` (completed)
- **Last update:** 2026-12-13T05:38:40Z
- **Completed:**
  - Added Spacing/SizeTokens/FakeFrameShapes and WCAG >=4.5:1 ensureReadableText tokens across all themes
  - Removed outer scroll wrapper in MainActivity, added PinnedScreenScaffold, CountdownRing single-Canvas rewrite, 4-col EqualScoreboardGrid, mode-aware SquadEditorSection with Undo snackbar, and renamed Spotlight Shuffle -> Spill or Thrill
  - Added lightweight GPU micro-animations respecting animationsOn & reduced motion
  - Verified 35/35 unit tests, 26/26 instrumentation tests, 0 lint errors, and visually inspected real emulator screenshots
- **Validation:**
  - testDebugUnitTest: 35/35 passed
  - connectedDebugAndroidTest: 26/26 passed
  - lintDebug: 0 errors
  - assembleRelease + minifyReleaseWithR8: PASS

### CP27 — Clean-room Party Pack expansion, AGSL shaders, haptics, and choosers `[DONE]` (completed)
- **Last update:** 2026-12-24T16:34:35Z
- **Completed:**
  - Added 8 clean-room offline games in ExtraGamesEngine/ExtraGamesScreens (Stopwatch Impostor, Hot Bomb + 2P Split Duel, Prompt Impostor, Fact or Fiction, Wrong Answers Only, Prove It!, \ Draft with pinned CTA, Wink Murder)
  - Added API 33+ AGSL RuntimeShaders + API 23-32 Canvas fallbacks, elasticSwipeGesture, BombFuseVisual, trimmed CheckmarkIcon, and centered ExpressiveChip text in Components.kt
  - Added Finger Hold multi-touch & Bottle Spin choosers in PartyMode.kt and optional 3-Round Charades + Forehead Tilt gestures in PartyPackScreens.kt
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/ExtraGamesEngine.kt`
  - `app/src/main/java/com/fakeframes/game/ExtraGamesScreens.kt`
  - `app/src/test/java/com/fakeframes/game/ExtraGamesEngineTest.kt`
  - `app/src/androidTest/java/com/fakeframes/game/ExtraGamesUiTest.kt`
- **Validation:**
  - 42/42 JVM unit tests passed (0 fail, 0 skip)
  - 29/29 Android instrumented UI tests passed on FakeFrames_Test API 36 (0 fail, 0 skip)
  - lintDebug and lintVitalRelease passed with 0 errors
  - Visual inspection of signed R8 release APK screenshots passed
- **Next action:** Delivered signed debug/release APKs and clean source ZIP.

### CP28 — Stage 1: Popularity movie pool upgrade, curated classics, persisted game preferences, and backup checkpoints `[DONE]` (completed)
- **Last update:** 2026-12-24T17:10:03Z
- **Completed:**
  - Created recoverable Git tag pre-party-expansion at a6593b2 and added CP28-CP33 stage checkpoints
  - Expanded curated demoMovies to 51 globally iconic films across en/hi/ko/ja/ml without colliding with bundled ml counts
  - Added popularity-weighted and All-language balanced picking (Popular Hits default, Balanced, Full Library) persisted in filterPrefs + party_game_prefs persistence + sitelinks_desc Wikidata sync
- **Validation:**
  - :app:testDebugUnitTest passed (44/44 tests including popularityTier_focusesOnHighVoteHitsAndBalancesAllLanguages and syncWikidata_requestsSitelinksDescSortAndParsesPopularityVotes)
- **Next action:** Stage 2 (CP29): Build Dont Say the Same and upgrade Hot Bomb & Wrong Answers Only.

### CP29 — Stage 2: Quick & Funny (Don't Say the Same, Hot Bomb 3-lives/monotonic, Wrong Answers Only 3-lives/4s) `[DONE]` (completed)
- **Last update:** 2026-12-24T17:14:52Z
- **Completed:**
  - Built DontSaySameSession and DontSaySameScreen (3-2-1 pulse countdown, multi-player match deduct, Undo, Casual mode, simultaneous tie handling, General/Movies/Malayalam decks)
  - Upgraded HotBombSession and HotBombScreen (monotonic SystemClock delta, 3-lives elimination + Single/Duel toggle, 10-30s configurable fuse ranges & category filters, Sound/Vibration toggles, Undo pass, Restore life host fix, single detonation guard)
  - Upgraded WrongAnswersSession and WrongAnswersScreen (4s default clock, 3-lives elimination + Casual score mode, Skip & Undo, difficulty decks, success pulse & fail shake)
- **Validation:**
  - :app:testDebugUnitTest and :app:compileDebugAndroidTestKotlin passed cleanly
- **Next action:** Stage 3 (CP30): Upgrade Movie Charades (difficulty + saved prefs) and Forbidden Words (movie deck, difficulty, staggered chips & flash).

### CP30 — Stage 3: Movie & Performance (Movie Charades difficulty/prefs, Forbidden Words movie deck/difficulty/animations) `[DONE]` (completed)
- **Last update:** 2026-12-24T17:16:57Z
- **Completed:**
  - Upgraded Movie Charades with Popular Hits vs Full Library difficulty filter and saved setup preferences
  - Upgraded Forbidden Words to 48 curated cards (Movies Deck + Everyday Mix, Easy/Medium/Hard difficulty), dynamic deck filtering, staggered forbidden chip reveal, and card/violation animations
- **Validation:**
  - :app:testDebugUnitTest and :app:compileDebugAndroidTestKotlin passed cleanly
- **Next action:** Stage 4 (CP31): Build Two Truths and a Lie, and upgrade Question Impostor & Stopwatch Impostor (decoy target, monotonic clock + wake lock + ON_PAUSE invalidate, +1/+2 scoring, horizontal timeline).

### CP31 — Stage 4: Bluff & Deduction (Two Truths & a Lie, Question Impostor, Stopwatch Impostor timeline/decoy/monotonic) `[DONE]` (completed)
- **Last update:** 2026-12-24T17:21:39Z
- **Completed:**
  - Built TwoTruthsSession and TwoTruthsScreen (private 3 statements + hidden lie marker, non-storyteller voting, <50% threshold bonus, Casual mode, immediate personal wipe)
  - Upgraded PromptImpostorScreen as Question Impostor (hid both crew and impostor questions during discussion until vote reveal, added category/rounds/discussion timer/speak-aloud/+1/+2 scoring)
  - Upgraded StopwatchImpostor (decoy target default + blind option, monotonic SystemClock timing, active wake lock, ON_PAUSE background invalidation & retry, horizontal Canvas timeline, +1/+2 scoring)
- **Validation:**
  - :app:testDebugUnitTest and :app:compileDebugAndroidTestKotlin passed cleanly
- **Next action:** Stage 5 (CP32): Build Secret Scale (0-100 spectrum, distance scoring, accessible slider + steppers) and upgrade Prove It! live bidding loop.

### CP32 — Stage 5: Creativity & Challenges (Secret Scale 0-100 spectrum & Prove It! live bidding loop) `[DONE]` (completed)
- **Last update:** 2026-12-24T17:25:33Z
- **Completed:**
  - Built SecretScaleSession and SecretScaleScreen (26 curated General/Movie scales, 0-100 interactive Canvas spectrum with spring settling + accessible 48dp -5/-1/+1/+5 steppers, strict target hiding during guessing, +/-5..35 distance bands, animated reveal zones)
  - Upgraded ProveItSession and ProveItScreen (live Raise Bid turn escalation, Challenger +1 point on failure, -1 Fix count correction, topic category filters, configurable target match score)
- **Validation:**
  - :app:testDebugUnitTest and :app:compileDebugAndroidTestKotlin passed cleanly
- **Next action:** Stage 6 (CP33): Categorize Party Pack hub (16 games), add Game Night playlist, run full unit + lint + connectedAndroidTest + emulator screenshots, and package deliverables.

### CP33 — Stage 6: Categorized Party Pack hub (16 games), Game Night playlist, full tests, APKs & ZIP `[DONE]` (completed)
- **Last update:** 2026-12-24T17:54:33Z
- **Completed:**
  - Categorized 16-game Party Pack hub with inline previews
  - Added Game Night Playlist mode with session leaderboard and queue controls
  - Verified 50 unit tests, 29 UI tests, lint clean, signed release/debug APKs, and 10 screenshots
- **Next action:** Delivered CP28-CP33 complete expansion and packaged artifacts.

### CP34 — Phase 1: Audit 2P/full-screen layouts, test redundancy, and setup modular games package + checkpoints `[DONE]` (completed)
- **Last update:** 2026-12-25T08:09:30Z
- **Completed:**
  - Created pre-49-games-expansion git tag
  - Audited PinnedScreenScaffold scroll weight bug cramping 2P Hot Bomb Duel and card layouts
  - Audited 50 unit tests and 29 UI tests to prune trivial checks and focus on fairness/contrast/end-to-end UX
- **Next action:** Implement HouseRules, GameCatalog (all 49 games), GameHubScreen, and HowToPlaySheet

### CP35 — Phase 2: Build HouseRules, 49-game GameCatalog, All Games Hub, HowToPlay sheet, and split legacy games cleanly `[DONE]` (completed)
- **Last update:** 2026-12-25T08:26:07Z
- **Completed:**
  - Created HouseRules (ContentLevel, GroupPenalty, FreeSkipTracker, PartyHubState)
  - Created GameCatalog (all 49 games #1-#49) deriving partyGameCatalog
  - Created HowToPlaySheet & GameHubScreen (All games + Search + 48dp Players stepper + 18+ gate)

### CP36 — Phase 3: Build AnimationKit, SplitTabletopArena (50/50 2P screens), and full-height layout upgrades `[DONE]` (completed)
- **Last update:** 2026-12-25T08:26:07Z
- **Completed:**
  - Created AnimationKit (StaggerIn, DealCard, ResultPop, RevealWipe, ShuffleHighlight, BarGrowVoteRow, SpectrumDialCanvas, NightMoonHeader, LiveWaveformBars)
  - Added PinnedScreenScaffold fillMaxViewport + SplitTabletopArena 50/50 2P rotated halves
  - Upgraded Hot Bomb Duel, Secret Scale, Charades, Forehead, Forbidden, Budget Draft screen usage

### CP37 — Phase 4a: Implement CardDeck, Voting, QuickFire, and BluffPick shared engines (Batches 1-3) `[DONE]` (completed)
- **Last update:** 2026-12-25T08:26:07Z
- **Completed:**
  - Implemented Batch 1 CardDeck & Voting engines (12 games + 40-prompt Chill/Spicy banks)
  - Implemented Batch 2 QuickFire & Intruder engines (#9, #23 50/50 Duel, #33, #42, #44, #45)
  - Implemented Batch 3 BluffAndPick engines (#8, #10, #16, #30, #31, #36, #37 with verified facts)

### CP38 — Phase 4b: Implement Dial/Grid, HiddenRole, TeamTimer, and ReverseVoice/Random/3Way (Batches 4-6) `[DONE]` (completed)
- **Last update:** 2026-12-25T08:26:07Z
- **Completed:**
  - Implemented Batch 4 Dial/Grid (#15 Intensity Lineup, #39 Self-View Grid)
  - Implemented Batch 5 HiddenRole & Team/Codeword (#21, #22 uniform Night privacy, #11 draw pad, #25, #40 5x5)
  - Implemented Batch 6 Special (#46 Reverse Voice RAM PCM + RECORD_AUDIO, #47 Picker, #48 3-Way Choice)

### CP39 — Phase 5: Prune trivial tests, add fairness/UI/screen-usage tests, inspect screenshots, build APKs & ZIP `[DONE]` (completed)
- **Last update:** 2026-12-25T11:57:55Z
- **Completed:**
  - Pruned trivial/duplicate unit and UI tests (deleted PartyPackUiTest.kt; trimmed redundant checks from DesignSystemContrastTest.kt, GameStateTest.kt, PartyPackEngineTest.kt)
  - Added high-signal FortyNineGamesEngineTest.kt (7 tests including 100k-pick fairness) and ExtraGamesUiTest.kt (4 focused E2E/split-screen/hub tests)
  - Polished All games header headlineMedium sizing and 2-line GameCatalogRow titles after live screenshot inspection
  - Verified 53/53 JVM unit tests, 23/23 instrumented UI tests, lintDebug, lintVitalRelease, assembleDebug, assembleRelease, and 11 Release APK screenshots
- **Artifacts:**
  - `FakeFrame-debug.apk`
  - `FakeFrame-release.apk`
  - `FakeFrame-Android-Source.zip`
- **Validation:**
  - :app:testDebugUnitTest -> 53/53 passed, 0 failed, 0 skipped
  - :app:connectedDebugAndroidTest -> 23/23 passed, 0 failed, 0 skipped on FakeFrames_Test (Android 16)
  - :app:lintDebug and :app:lintVitalRelease -> 0 errors
  - 11 signed R8 Release APK screenshots inspected across phone and 1280x800 tablet layouts; 0 logcat crashes or StrictMode violations
- **Next action:** Deliver APKs, clean source ZIP, and final verification report

### CP40 — Stage 1 Profile Foundation: Persistent local Player Profile store, editor, and Pass & Play shortcut `[DONE]` (completed)
- **Last update:** 2026-12-26T02:12:31Z
- **Completed:**
  - Persistent local Player Profile store, editor, and Pass & Play shortcut
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/ProfileStore.kt`
  - `app/src/main/java/com/fakeframes/game/ProfileScreens.kt`
  - `app/src/test/java/com/fakeframes/game/ProfileStoreTest.kt`
- **Validation:**
  - ProfileStoreTest (4 tests) passed
- **Next action:** Stage 1 complete; Stage 2 can expand LAN to remaining Party Pack games.

### CP41 — Stage 1 LAN Protocol & Crypto: Versioned TLS P-256 identity, cert pinning, HMAC pairing, and privacy isolation `[DONE]` (completed)
- **Last update:** 2026-12-26T02:12:31Z
- **Completed:**
  - Versioned TLS P-256 identity, cert pinning, HMAC pairing, and privacy isolation
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/lan/LanProtocol.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanCrypto.kt`
- **Validation:**
  - LanProtocolAndCryptoTest (4 tests) passed
- **Next action:** Stage 1 complete; Stage 2 can expand LAN to remaining Party Pack games.

### CP42 — Stage 1 LAN Engine, Discovery & QR: Host-authoritative state machine, NSD discovery, Camera2+ZXing QR, and service `[DONE]` (completed)
- **Last update:** 2026-12-26T02:12:32Z
- **Completed:**
  - Host-authoritative state machine, NSD discovery, Camera2+ZXing QR, and service
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/lan/LanRoomEngine.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanTransport.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanDiscovery.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanQrCode.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanHostService.kt`
- **Validation:**
  - LanRoomAndPrivacyTest (3 tests) passed
- **Next action:** Stage 1 complete; Stage 2 can expand LAN to remaining Party Pack games.

### CP43 — Stage 1 LAN Controller & UI: Home Pass&Play/LAN toggle, Host/Join/Lobby/QR popup, card flip, clockwise order & tie UI `[DONE]` (completed)
- **Last update:** 2026-12-26T02:12:32Z
- **Completed:**
  - Home Pass&Play/LAN toggle, Host/Join/Lobby/QR popup, card flip, clockwise order & tie UI
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/lan/LanSessionController.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanScreens.kt`
  - `app/src/main/java/com/fakeframes/game/Screens.kt`
  - `app/src/main/java/com/fakeframes/game/MainActivity.kt`
  - `app/src/main/java/com/fakeframes/game/Components.kt`
- **Validation:**
  - compileDebugKotlin & compileDebugAndroidTestKotlin passed
- **Next action:** Stage 1 complete; Stage 2 can expand LAN to remaining Party Pack games.

### CP44 — Stage 1 LAN Automated Verification: Unit tests for framing/crypto/privacy/ties + real localhost multi-client TLS round `[DONE]` (completed)
- **Last update:** 2026-12-26T02:12:33Z
- **Completed:**
  - Unit tests for framing/crypto/privacy/ties + real localhost multi-client TLS round
- **Artifacts:**
  - `app/src/test/java/com/fakeframes/game/lan/LanTlsIntegrationTest.kt`
  - `app/src/test/java/com/fakeframes/game/lan/LanRoomAndPrivacyTest.kt`
- **Validation:**
  - testDebugUnitTest passed (65 tests, 0 failed, 0 skipped)
- **Next action:** Stage 1 complete; Stage 2 can expand LAN to remaining Party Pack games.

### CP45 — Stage 1 Documentation & APK Delivery: README trust-model docs, debug APK build, lint check, and final report `[DONE]` (completed)
- **Last update:** 2026-12-26T02:12:34Z
- **Completed:**
  - README trust-model docs, debug APK build, lint check, and Stage 1 completion
- **Artifacts:**
  - `README.md`
  - `app/build/outputs/apk/debug/app-debug.apk`
- **Validation:**
  - assembleDebug & lintDebug passed ({'Warning': 48})
- **Next action:** Stage 1 complete; Stage 2 can expand LAN to remaining Party Pack games.

### CP46 — Performance Optimization, Battery Saver & 60/90/120 Hz Refresh Rate Control `[DONE]` (completed)
- **Last update:** 2026-12-26T03:06:43Z
- **Completed:**
  - Removed blocking StrictMode.ThreadPolicy.detectAll().penaltyLog() in Debug builds
  - Moved animated floats to draw-phase-only graphicsLayer/Canvas reads across orb glow, CountdownRing, ConfettiOverlay, BombFuseVisual, WinnerBlobHero, Card Flip, Tie Seesaw, SpeakingOrder icon, Reveal badge, and LiveWaveformBars
  - Precomputed palette readability & player colors once per FakeFramePalette instance
  - Capped LazyColumn StaggerIn entrance in 49-game GameHubScreen & removed viewport scaleIn
  - Added Battery Saver toggle (turns off animations, sound, haptics at once & caps 60 FPS) + Frame Rate selector (Auto / 60 / 90 / 120 FPS) with Display.Mode & preferredRefreshRate APIs
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/DesignSystem.kt`
  - `app/src/main/java/com/fakeframes/game/Components.kt`
  - `app/src/main/java/com/fakeframes/game/MainActivity.kt`
  - `app/src/main/java/com/fakeframes/game/Screens.kt`
  - `app/src/main/java/com/fakeframes/game/PartyMode.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanScreens.kt`
  - `app/src/main/java/com/fakeframes/game/games/AnimationKit.kt`
  - `app/src/main/java/com/fakeframes/game/games/GameHubScreen.kt`
  - `app/src/test/java/com/fakeframes/game/AppearanceSettingsTest.kt`
  - `app/src/test/java/com/fakeframes/game/lan/LanTlsIntegrationTest.kt`
- **Validation:**
  - testDebugUnitTest passed (68 tests, 0 failed, 0 skipped)
  - lintDebug passed (0 errors, 50 warnings)
  - compileDebugAndroidTestKotlin passed
  - Debug APK size preserved at 18,401,323 bytes (~18.4 MB decimal / 17.55 MiB)
- **Next action:** Install and test on physical low-end and 90/120 Hz Android phones.

### CP47 — 3-Dismissal Update Opt-Out, LAN Polish, Lazy LibraryScreen & Release ~18 MB Config `[DONE]` (completed)
- **Last update:** 2026-12-26T04:08:08Z
- **Completed:**
  - Added online auto-check on launch/resume with 3-dismissal Confirm Never Mention opt-out flow & Settings restore action
  - Added Host Reset LAN Scores + confirmation dialog, LanHostService notification PendingIntent tap-to-return, last-10s TICK cue, and short-lived client reconnect tickets (Home Rejoin card)
  - Converted LibraryScreen preview titles to LazyColumn, cleaned SharedPreferences UseKtx & service lint warnings, added lintDebug to .github/workflows/build.yml
  - Disabled R8/resource shrinking on release buildType (isMinifyEnabled=false) to retain ~18 MB APK size without debuggable ART overhead once keystore is supplied
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/AppUpdater.kt`
  - `app/src/main/java/com/fakeframes/game/UpdateDialog.kt`
  - `app/src/main/java/com/fakeframes/game/MainActivity.kt`
  - `app/src/main/java/com/fakeframes/game/Screens.kt`
  - `app/src/main/java/com/fakeframes/game/ProfileStore.kt`
  - `app/src/main/java/com/fakeframes/game/GameState.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanHostService.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanRoomEngine.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanTransport.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanSessionController.kt`
  - `app/src/main/java/com/fakeframes/game/lan/LanScreens.kt`
  - `app/build.gradle.kts`
  - `.github/workflows/build.yml`
  - `app/src/test/java/com/fakeframes/game/AppUpdaterTest.kt`
  - `app/src/test/java/com/fakeframes/game/lan/LanRoomAndPrivacyTest.kt`
- **Validation:**
  - testDebugUnitTest passed (71 tests, 0 failed, 0 skipped)
  - lintDebug passed ({'Warning': 39}) & lintVitalRelease passed
  - assembleDebug & assembleRelease passed
  - compileDebugAndroidTestKotlin passed
- **Next action:** User will decide when to push local commits to GitHub or add release keystore.

### CP48 — Truth or Dare Starter Packs (48 Original Multi-Vibe Prompts) & Sample Deck `[DONE]` (completed)
- **Last update:** 2026-12-26T05:51:13Z
- **Completed:**
  - Expanded sample_truth_or_dare.txt to 48 original balanced prompts (24 Truths, 24 Dares) across Icebreakers, Friends & Laughs, Movie Night, and Bold & Chaotic.
  - Added 1-tap Quick starter packs (PARTY_STARTER_PACKS + mergePartyStarterPacks) and empty-deck quick loader inside Spill or Thrill (PartyMode.kt) without breaking empty-start participant deck behavior.
  - Added unit tests (PartyModeTest.kt) and Compose UI test (PartyModeUiTest.kt) plus README.md doc note.
- **Artifacts:**
  - `sample_truth_or_dare.txt`
  - `app/src/main/java/com/fakeframes/game/PartyMode.kt`
  - `app/src/test/java/com/fakeframes/game/PartyModeTest.kt`
  - `app/src/androidTest/java/com/fakeframes/game/PartyModeUiTest.kt`
  - `../FakeFrame-debug.apk`
  - `../FakeFrame-release.apk`
- **Validation:**
  - gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease :app:compileDebugAndroidTestKotlin --no-daemon (BUILD SUCCESSFUL; 73 unit tests passed across 13 suites, 0 failures; 0 lint errors, 38 warnings)
  - apksigner verify passed on FakeFrame-debug.apk (18401323 bytes) and FakeFrame-release.apk (11225770 bytes)

### CP49 — Wallpaper Dynamic Theme, Home What's New Toggle, Feedback & Creator Sunflower Corner `[DONE]` (completed)
- **Last update:** 2026-12-26T06:31:07Z
- **Completed:**
  - Replaced Made by section with standalone CreatorLogoBadge (cartoon avatar + blooming Sunflower icon) in the same spots across Settings, What's New, and Feedback.
  - Single-tap triggers playful spring bounce + 180-degree sunflower spin; double-tap opens https://github.com/Aayushedu in browser with snackbar fallback.
  - Updated ReleaseFeatures.kt release notes copy and UpdateAndStarterUiTest.kt assertions.
  - Rebuilt verified v2.2.0 Debug (15,604,536 bytes) and Release (11,364,795 bytes) APKs and synced updates/latest.json SHA-256.
- **Artifacts:**
  - `app/src/main/java/com/fakeframes/game/ReleaseFeatures.kt`
  - `app/src/main/java/com/fakeframes/game/Screens.kt`
  - `app/src/androidTest/java/com/fakeframes/game/UpdateAndStarterUiTest.kt`
  - `updates/latest.json`
  - `../FakeFrame-debug.apk`
  - `../FakeFrame-release.apk`
- **Validation:**
  - gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease :app:compileDebugAndroidTestKotlin --no-daemon (BUILD SUCCESSFUL; 76 unit tests passed across 14 suites, 0 failures; 0 lint errors, 38 warnings)
  - apksigner verify passed on FakeFrame-debug.apk (15604536 bytes) and FakeFrame-release.apk (11364795 bytes)

### CP50 — FakeFrames Party Rename, Home Header What's New Pill & Feedback Genuine Send Flow `[DONE]` (completed)
- **Last update:** 2026-12-26T06:59:42Z
- **Completed:**
  - Renamed visible branding to FakeFrames Party across strings.xml, HomeScreen, Settings, AppUpdater, UpdateDialog, LanHostService, ReleaseFeatures, README, and UI tests.
  - Redesigned HomeScreen: removed sunflower icon beside title, positioned What's New toggle pill cleanly between FakeFrames Party and Settings gear, and removed Tonight's Squad strip.
  - Upgraded FeedbackScreen with validation, primary Send report flow (HTTPS endpoint POST via FEEDBACK_ENDPOINT_URL or Email/Share dispatch) + Email/GitHub/Copy buttons, plus cloudflare-worker/feedback-worker.js relay.
  - Added real localhost ServerSocket POST roundtrip unit test and built verified v2.2.0 APKs (15,596,429 debug / 11,364,810 release) with updates/latest.json SHA-256 synced.
- **Artifacts:**
  - `app/src/main/res/values/strings.xml`
  - `app/build.gradle.kts`
  - `app/src/main/java/com/fakeframes/game/Screens.kt`
  - `app/src/main/java/com/fakeframes/game/ReleaseFeatures.kt`
  - `cloudflare-worker/feedback-worker.js`
  - `cloudflare-worker/README.md`
  - `app/src/test/java/com/fakeframes/game/ReleaseFeaturesTest.kt`
  - `app/src/androidTest/java/com/fakeframes/game/FakeFramesUiTest.kt`
  - `app/src/androidTest/java/com/fakeframes/game/UpdateAndStarterUiTest.kt`
  - `updates/latest.json`
  - `../FakeFrame-debug.apk`
  - `../FakeFrame-release.apk`
- **Validation:**
  - gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease :app:compileDebugAndroidTestKotlin --no-daemon (BUILD SUCCESSFUL; 77 unit tests passed across 14 suites, 0 failures; 0 lint errors, 38 warnings)
  - apksigner verify passed on FakeFrame-debug.apk (15596429 bytes) and FakeFrame-release.apk (11364810 bytes)

### CP51 — v2.3.0 UI Cleanup, Hidden Email + Screenshots Feedback, Plain-English 49 Rules & Creator Caption `[DONE]` (completed)
- **Last update:** 2026-12-26T16:40:33Z
- **Completed:**
  - Bumped app version to versionCode=5, versionName="2.3.0" (reserving v3.0.0 for full all-games LAN multiplayer)
  - Kept "Made by Aayush" centered directly beneath the cartoon + sunflower CreatorLogoBadge (double-tap -> GitHub)
  - Cleaned Home (removed "Pick your chaos for tonight", kept header What's New pill + Settings gear, added "X in squad" pill) & Players (added Shuffle order button)
  - Cleaned Settings (removed "Auto-show What's New", "Open What's New on Home", "Movie Data & About" card, and kept Credits absent), clarified Setup Wikidata movie library button, and mapped HTTP 404 update checks to friendly offline/unreleased message
  - Hid aayushcwfh@gmail.com everywhere in app UI while pre-filling FEEDBACK_SUPPORT_EMAIL inside Email/Gmail dispatch intents, added PickMultipleVisualMedia (up to 3 screenshots, 10 MB cap) and Last screen diagnostics
  - Created plain-English HowToPlayContent.kt for all 49 games reconciled against actual engines, wired GameCatalog.withFullRules(), updated HowToPlayBottomSheet with wrapping FlowRow scoring pills, pinned CTA footer & Report a bug button
  - Updated ReleaseFeaturesTest.kt, FortyNineGamesEngineTest.kt, UpdateAndStarterUiTest.kt, BundledDatabaseTest.kt, and updates/latest.json (v2.3.0)
- **Artifacts:**
  - `FakeFrame-release.apk`
  - `FakeFrame-debug.apk`
  - `app/src/main/java/com/fakeframes/game/games/HowToPlayContent.kt`
  - `updates/latest.json`
- **Validation:**
  - 78/78 unit tests passing (0 failures, 0 skipped)
  - 0 lint errors (38 pre-existing warnings), lintVitalRelease passed
  - 6/6 Android emulator tests passed on FakeFrames_Test AVD (UpdateAndStarterUiTest + BundledDatabaseTest)
  - Debug APK (15,629,204 B) and Release APK (11,381,202 B) verified with apksigner
- **Next action:** User testing on physical device and future v3.0.0 completed all-games LAN multiplayer milestone

### CP52 — Re-package unified release as v2.2.0 (versionCode 4) with combined post-v2.1.0 What's New & verified APKs `[DONE]` (completed)
- **Last update:** 2026-12-27T06:37:22Z
- **Completed:**
  - Re-versioned consolidated build from v2.3.0 (build 5) to v2.2.0 (versionCode = 4) sequentially after GitHub v2.1.0 (versionCode = 3)
  - Expanded What's New in v2.2.0 in ReleaseFeatures.kt to cover all post-v2.1.0 additions (Stage 1 LAN Multi-Phone, Profiles, 60/90/120 Hz & Battery Saver, Wallpaper Dynamic Theme, FakeFrames Party UI cleanup, new launcher icon, 48 Truth & Dare starter prompts, Shuffle order, screenshot Bug Reports & hidden support email, startup 3-dismissal auto-updater, and plain-English 49-game guides)
  - Updated README.md (keeping creator cartoon portrait ic_creator_avatar.png in the top hero section) and .github/ISSUE_TEMPLATE/ files for FakeFrames Party v2.2.0
  - Updated app/build.gradle.kts, ReleaseFeaturesTest.kt, UpdateAndStarterUiTest.kt, and updates/latest.json (Release SHA-256 2b3c11bbbefb90f3842d07b17731bc753439ed6f9209a2179a79ccbe382bb8e6)
  - Synced identical verified v2.2.0 Debug & Release APKs to both FakeFrame/ and scratch/
- **Artifacts:**
  - `FakeFrame-release.apk`
  - `FakeFrame-debug.apk`
  - `../FakeFrame-release.apk`
  - `../FakeFrame-debug.apk`
  - `updates/latest.json`
  - `README.md`
- **Validation:**
  - Clean build (:app:clean :app:testDebugUnitTest :app:lintDebug :app:compileDebugAndroidTestKotlin :app:assembleDebug :app:assembleRelease) BUILD SUCCESSFUL
  - 78/78 unit tests passing (0 failures, 0 skipped)
  - 0 lint errors (38 warnings), lintVitalRelease passed
  - 6/6 instrumented tests passed on FakeFrames_Test AVD (UpdateAndStarterUiTest + BundledDatabaseTest)
  - apksigner verify passed on FakeFrame-debug.apk (15,629,204 B) and FakeFrame-release.apk (11,381,193 B)
- **Next action:** Push main to GitHub and publish v2.2.0 release with FakeFrame-release.apk attached

### CP53 — v2.3.0 Goal-First How-to-Play Sheets, Full 49-Game Accuracy Audit & Minor Update Baseline (v2.3.1+) `[DONE]` (completed)
- **Last update:** 2026-12-27T07:16:53Z
- **Completed:**
  - Added dedicated goal field on HowToPlaySpec (GameCatalog.kt) and separated GOAL banner above numbered steps 1-4 inside HowToPlayBottomSheet (HowToPlaySheet.kt)
  - Placed Skip the rules next time and Report a bug cleanly side by side below Start game with full 48dp touch height and hairline footer divider
  - Audited and updated all 49 games in HowToPlayContent.kt: removed 'Goal:' from numbered rules, and aligned Forbidden Clues (+1/Skip 0/Forbidden 0), $20 Budget Draft (removed non-existent 100-coin auction), Three-Round Charades stage 3 (3 Words Only), Wink Murder (2s cue), Random Picker (Name Draw & Finger Hold), and Bluff/Biggest default round counts (4 / 6)
  - Bumped app to v2.3.0 (versionCode = 5) cleanly above GitHub's live v2.2.0 (versionCode = 4), establishing baseline for v2.3.1, v2.3.2, ... minor update cadence
  - Updated FortyNineGamesEngineTest.kt, ExtraGamesUiTest.kt, ReleaseFeaturesTest.kt, UpdateAndStarterUiTest.kt, and updates/latest.json
- **Artifacts:**
  - `FakeFrame-release.apk`
  - `FakeFrame-debug.apk`
  - `../FakeFrame-release.apk`
  - `../FakeFrame-debug.apk`
  - `updates/latest.json`
- **Validation:**
  - 78/78 unit tests passing (0 failures, 0 skipped)
  - 0 lint errors (38 warnings), lintVitalRelease passed
  - 10/10 Android UI instrumentation tests passed on FakeFrames_Test AVD (ExtraGamesUiTest + UpdateAndStarterUiTest + BundledDatabaseTest)
  - apksigner verified Debug APK (16,315,173 B) and Release APK (11,397,584 B)
- **Next action:** Push/publish v2.3.0 when ready, then release ongoing fixes sequentially as v2.3.1 (build 6), v2.3.2 (build 7), etc. for a consistent What's New & auto-update section

### CP54 — Re-version Goal-First 49-Game Rules release cleanly as v2.2.1 (versionCode 5) before v2.3.x minor series `[DONE]` (completed)
- **Last update:** 2026-12-27T16:53:10Z
- **Completed:**
  - Set Goal-first 49-game rules & engine-reconciliation release cleanly to v2.2.1 (versionCode = 5) directly above GitHub's live v2.2.0 (versionCode = 4)
  - Updated app/build.gradle.kts, ReleaseFeatures.kt (What's New in v2.2.1), ReleaseFeaturesTest.kt, UpdateAndStarterUiTest.kt, and updates/latest.json
  - Froze standalone upload copy in ../FakeFrame_v2.2.1_upload/ (signed APKs, latest.json, RELEASE_NOTES_v2.2.1.md, and source archive) + local Git branch release/v2.2.1 & tag v2.2.1
  - Added permanent Standing Release & Headroom Policy to RESUME.md via checkpoint_manager.py
- **Artifacts:**
  - `../FakeFrame_v2.2.1_upload/FakeFrame-release.apk`
  - `../FakeFrame_v2.2.1_upload/FakeFrame-debug.apk`
  - `../FakeFrame_v2.2.1_upload/latest.json`
  - `../FakeFrame_v2.2.1_upload/RELEASE_NOTES_v2.2.1.md`
  - `../FakeFrame_v2.2.1_upload/FakeFrame-v2.2.1-source.zip`
  - `updates/latest.json`
- **Validation:**
  - 78/78 unit tests passing (0 failures, 0 skipped)
  - 0 lint errors (38 warnings), lintVitalRelease passed
  - 10/10 Android UI instrumentation tests passed on FakeFrames_Test AVD (ExtraGamesUiTest + UpdateAndStarterUiTest + BundledDatabaseTest)
  - apksigner verified both Debug & Release v2.2.1 APKs
- **Next action:** Publish frozen release/v2.2.1 & v2.2.1 to GitHub when ready (even if v2.3.0+ work starts on main), then continue sequentially v2.3.0 (6) -> v2.3.1 (7) -> v2.3.2 (8)+

### CP55 — v2.3.0 Polish, Custom WAV Audio, GameHub Shortcuts, Native 3D/2D Animations & Visual Toggle `[DONE]` (completed)
- **Last update:** 2026-12-31T14:15:55Z
- **Completed:**
  - Fixed reducedMotion haptics suppression, Pass & Play ON_PAUSE reveal hiding (excluding config changes), KeepScreenOnEffect across Bomb/Charades/Forehead/Forbidden/Stopwatch, BarGrowVoteRow GPU graphicsLayer scaling, 48dp touch targets, CancellationException rethrows, TwoTruths draft & round-reset polish, Princess Leia typo fix, and eliminated Kotlin/Compose lint warnings (38 -> 16 warnings, 0 errors)
  - Replaced ToneGenerator beeps with custom mono 22050Hz PCM .wav clips (sfx_bomb_blast.wav, sfx_buzzer.wav, sfx_urgent_tick.wav) plus SoundPool microPitchRate variation
  - Added GameHub Surprise Me button, Sync Squad pill, and Pinned Favorites filter + strip in HouseRules & GameHubScreen
  - Built native OpenGL ES 2.0 3D renderer (FakeFrame3DStage.kt) with theme-matched lighting, drag spring-back release, Battery Saver auto-2D fallback, 3D/2D VisualModeTogglePill in Settings & stages, upgraded 2D Rapid Duel Orb Toss trail, and integrated stages across Pass & Play, Party Wheel, Extra Games & LAN screens
  - Updated versionCode=6 / versionName='2.3.0', ReleaseFeatures What's New, README, updates/latest.json, unit/instrumentation tests, and staged ../FakeFrame_v2.3.0_upload/
- **Artifacts:**
  - `../FakeFrame_v2.3.0_upload/FakeFrame-release.apk`
  - `../FakeFrame_v2.3.0_upload/FakeFrame-debug.apk`
  - `../FakeFrame_v2.3.0_upload/latest.json`
  - `../FakeFrame_v2.3.0_upload/RELEASE_NOTES_v2.3.0.md`
  - `../FakeFrame_v2.3.0_upload/FakeFrame-v2.3.0-source.zip`
  - `updates/latest.json`
- **Validation:**
  - 80/80 unit tests passed (0 failures, 0 skipped, 0 errors)
  - compileDebugAndroidTestKotlin compiled cleanly
  - lintDebug: 0 errors, 16 warnings; lintVitalRelease passed
  - apksigner verify passed on Release APK (11,496,355 B) and Debug APK (15,852,234 B)
- **Next action:** User to smoke-test on physical Android phone and push release/v2.2.1 then v2.3.0 to GitHub when ready

## Metrics

- **raw_imdb_bytes:** `1961897058`
- **raw_imdb_mb:** `1961.9`
- **imdb_2000_2026_ge500_count:** `47628`
- **imdb_aka_ml_hint_count:** `240`
- **imdb_in_region_count:** `38085`
- **confirmed_malayalam_candidates:** `671`
- **uncertain_language_count:** `29`
- **excluded_non_ml_aka_count:** `98`
- **playable_malayalam_count:** `671`
- **playable_no_char_count:** `671`
- **duplicate_skipped_count:** `0`
- **zero_clue_skipped_count:** `0`
- **sqlite_bytes:** `634880`
- **sqlite_kb:** `620.0`
- **sqlite_sha256:** `c5c2d61dbdec9cfd398746b9393bb55eec79b5d00458088bf9a06888ee102ff0`
- **previous_debug_apk_bytes:** `12984910`
- **updated_debug_apk_bytes:** `13201271`
- **updated_release_apk_bytes:** `9721794`
- **five_games_debug_apk_bytes:** `13397871`
- **five_games_release_apk_bytes:** `9852866`
- **unit_tests_passed:** `80`
- **ui_tests_passed:** `23`
- **party_pack_games:** `13`
- **lint_errors:** `0`
- **party_games_count:** `49`
- **stage1_lan_unit_tests:** `65`
- **stage1_debug_apk_bytes:** `18401323`
- **unit_tests_total:** `80`
- **debug_apk_bytes:** `15852234`
- **version_name:** `2.3.0`
- **version_code:** `6`
- **lint_warnings:** `16`
- **release_apk_bytes:** `11496355`
