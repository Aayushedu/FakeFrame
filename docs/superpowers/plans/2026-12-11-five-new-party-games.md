# Fake Frame — Five New Party Games Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Extend Fake Frame into an 8-game offline-capable pass-and-play Android party collection by adding **Movie Charades**, **Forehead Guess**, **Forbidden Words**, **Most Likely To**, and **Categories Countdown** on top of the verified codebase, bundled 671-film SQLite database, and Material 3 Expressive design system.

**Architecture:** Keep existing `FakeFrame` Home cards, navigation, preferences, and tests intact while adding a `"Party Pack"` entry card on Home leading to a 5-game hub (`"party_hub"`) and five dedicated destinations (`"charades"`, `"forehead"`, `"forbidden"`, `"likely"`, `"categories"`). Put pure game state machines, non-repeating deck pools, offline decks, and deterministic timer logic into `PartyPackEngine.kt`, repository title/actor/character queries into `Movies.kt`, flexible 2+ player support into `GameState.kt`, and lifecycle-safe Material 3 Expressive Compose screens into `PartyPackScreens.kt`.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3 Expressive (`1.5.0-alpha17`), AndroidX Lifecycle (`LocalLifecycleOwner` + `LifecycleEventObserver`), Android SQLite (`bundled-movies.db`), SharedPreferences, JUnit4 + Compose UI Test (`1.11.0-beta02`), Gradle `8.11.1`, Android SDK `36` / minSdk `23`.

**Spec:** [docs/superpowers/specs/2026-12-11-five-new-party-games-design.md](../specs/2026-12-11-five-new-party-games-design.md)

## Global Constraints

- Zero new Gradle dependencies, advertisements, accounts, cloud services, speech detection, or required motion gestures.
- Keep `com.fakeframes.game`, existing preferences (`players`, `appearance`, `movie_filters`, `party_prompts`), screenshots allowed (`no FLAG_SECURE`), existing `movies.db`, and Wikidata sync untouched.
- Timers must pause cleanly on `Lifecycle.Event.ON_PAUSE`, allow manual Pause/Resume/End Round/Play Again, and preserve state across rotation.
- Private prompts and ballots (`Movie Charades`, `Forbidden Words`, `Most Likely To`) require neutral handoff screens (`Reveal ...` / `Hide & pass`) and Back confirmation during active rounds.
- Reject/skip blank, `Q\d+` unresolved IDs, duplicate prompts, and unverified movie metadata; never fabricate missing facts.
- Respect existing `animations`, `sound_effects`, `haptics`, Android reduced-motion checks, accessible labels, and >=48dp touch targets.

## Review Focus

1. **Backgrounding mid-round freezes active timer:** Triggering `ON_PAUSE` while `PartyRoundTimer.isRunning == true` pauses the timer (`autoPausedByLifecycle = true`) instead of decrementing while backgrounded.
2. **Pass-the-phone secrets never leak:** Prior to `"Reveal"` tap (and after `"Hide"` / advancing voter), secret movie titles, target/forbidden words, and individual votes remain hidden.
3. **Sparse / empty filter & deck pools degrade gracefully:** Selecting e.g. `Classics + Malayalam` in Charades/Forehead Guess reports zero eligible prompts cleanly with action to change deck/filters rather than crashing or starting empty.
4. **2-player vs 3-player boundary enforcement:** `PlayersScreen` & Setup for the 2+ player modes allow removing down to 2 players, while starting `Movie Impostor` or `Word Impostor` requires `>= 3` players with a clear message.
5. **Categories elimination, timeout & prompt non-repetition:** Eliminating down to 1 survivor ends the round cleanly; timer expiry marks `turnTimedOut` clearly; Forehead Guess / Charades / Forbidden / Most Likely draw without immediate repeat until deck exhaustion.

---

### Task 1: Repository Movie/Actor/Character Queries & Flexible 2+ Player Roster

**Files:**
- Modify: `app/src/main/java/com/fakeframes/game/Movies.kt`
- Modify: `app/src/main/java/com/fakeframes/game/GameState.kt`
- Modify: `app/src/main/java/com/fakeframes/game/Screens.kt` (SquadEditorSection remove floor `2`, `SetupScreen` `hasValidPlayers(3)` notice for impostor modes)
- Test: `app/src/test/java/com/fakeframes/game/PartyPackEngineTest.kt` (create test file for Task 1 + Task 2)

**Interfaces:**
- Produces on `BundledMovieStore` / `SqliteBundledMovieStore`:
  - `fun queryFilteredTitles(language: String, releaseDecade: Int, inMemoryMovies: List<Movie>): List<String>`
  - `fun queryDistinctActors(language: String, releaseDecade: Int, inMemoryMovies: List<Movie>): List<String>`
  - `fun queryDistinctCharacters(language: String, releaseDecade: Int, inMemoryMovies: List<Movie>): List<String>`
- Produces on `MovieRepository`:
  - `suspend fun loadDeckPrompts(deckType: ForeheadDeckType, language: String, releaseDecade: Int, inMemoryMovies: List<Movie>): List<String>`
- Produces on `GameState`:
  - `fun hasValidPlayers(minPlayers: Int = 2): Boolean`
  - `fun awardPoints(playerIds: Collection<Int>, points: Int = 1)`
  - `var arcadeRoundActive by mutableStateOf(false)` included in `isActiveRound()`

- [ ] **Step 1: Write failing tests in `PartyPackEngineTest.kt`**
  - Verify `MovieRepository.loadDeckPrompts` returns non-blank unique movie titles (including starter + cached), verified actor names (excluding `Q\d+` & blanks), and verified character names (filtering `"Character: "` prefix cleanly).
  - Verify `GameState` allows `removePlayerAt` down to 2 players, passes `hasValidPlayers(2)`, and blocks Impostor `start()` when `playerSlots.size < 3` with clear message.
- [ ] **Step 2: Run unit tests to verify RED**
  - Run: `.\gradlew.bat --no-daemon :app:testDebugUnitTest --tests "com.fakeframes.game.PartyPackEngineTest"`
  - Expected: FAIL (`Unresolved reference: ForeheadDeckType` / `loadDeckPrompts` / compilation failure).
- [ ] **Step 3: Implement `ForeheadDeckType`, `BundledMovieStore` / `SqliteBundledMovieStore` queries, `MovieRepository.loadDeckPrompts`, and `GameState` 2+ player + `awardPoints` support**
- [ ] **Step 4: Update `SquadEditorSection` & `PlayersScreen` & `SetupScreen` (`Screens.kt`) for 2–20 roster floor while enforcing 3+ players on Impostor `start`**
- [ ] **Step 5: Run unit tests to verify GREEN**
  - Run: `.\gradlew.bat --no-daemon :app:testDebugUnitTest`
  - Expected: All unit tests pass cleanly (`GameStateTest`, `MovieRepositoryTest`, `PartyModeTest`, `PartyPackEngineTest`).

---

### Task 2: Shared Lifecycle Timer, Offline Decks & 5-Mode Engine (`PartyPackEngine.kt`)

**Files:**
- Create: `app/src/main/java/com/fakeframes/game/PartyPackEngine.kt`
- Test: `app/src/test/java/com/fakeframes/game/PartyPackEngineTest.kt`

**Interfaces:**
- Produces in `PartyPackEngine.kt`:
  - `enum class ForeheadDeckType { MOVIES, ACTORS, CHARACTERS }`
  - `data class ForbiddenCard(val id: String, val target: String, val forbidden: List<String>, val category: String)`
  - `data class PartyCategory(val id: String, val title: String, val group: String)`
  - `class PartyRoundTimer(defaultSeconds: Int = 60)`: `start`, `pause`, `resume`, `stop`, `tick(): Boolean`, `remainingSeconds`, `totalSeconds`, `isRunning`, `isPaused`, `isExpired`, `autoPausedByLifecycle`
  - `class NonRepeatingDeck<T>(items: List<T>, private val keySelector: (T) -> String)`: `drawNext(rng)`, `remainingCount()`, `totalCount()`, `reset(items)`
  - Offline curated lists: `forbiddenWordsStarterDeck` (>= 32 cards, including verified cinema cards with hand-authored forbidden words), `mostLikelyToStarterDeck` (>= 32 lighthearted prompts), `categoriesCountdownDeck` (>= 10 general & movie categories), plus `parseMostLikelyCustomPrompts(rawJsonOrText, partyPromptsRaw)`
  - Pure game state classes held in ViewModel/rememberSaveable-friendly state on `GameState`: `CharadesRoundState`, `ForeheadRoundState`, `ForbiddenRoundState`, `MostLikelyRoundState`, `CategoriesRoundState` covering scoring, skips, violations, voter pass-and-vote + tie calculation, elimination + last-survivor detection, and optional point awards.

- [ ] **Step 1: Add failing unit tests to `PartyPackEngineTest.kt`**
  - Timer: `tick()` decrements smoothly, `pause(fromLifecycle = true)` freezes `remainingSeconds`, `resume()` restores ticking, `tick()` at `1 -> 0` sets `isExpired = true`.
  - Decks: zero blank/duplicate items in starter decks; `NonRepeatingDeck` draws all unique items before reshuffling.
  - Charades/Forehead/Forbidden: `Correct` increments score by `+1`; `Skip` and `ForbiddenUsed` increment counters cleanly without negative points by default; round summary captures answered/skipped/violation items.
  - Most Likely To: private voter progression prevents premature result reveal, self/peer selection works, ties report `isTie = true` with tied winners cleanly, `optionalScoring = false` leaves `GameState.scores` unchanged while `true` awards `+1` cleanly.
  - Categories Countdown: `markValidAnswer()` advances to next alive player cleanly, `markOut()` eliminates current player and finishes round automatically when 1 player remains.
- [ ] **Step 2: Run unit tests to verify RED**
  - Run: `.\gradlew.bat --no-daemon :app:testDebugUnitTest --tests "com.fakeframes.game.PartyPackEngineTest"`
  - Expected: FAIL (unresolved symbols).
- [ ] **Step 3: Implement `PartyPackEngine.kt` and expose controller instances cleanly on `GameState`**
- [ ] **Step 4: Run full unit test suite to verify GREEN**
  - Run: `.\gradlew.bat --no-daemon :app:testDebugUnitTest`
  - Expected: All JVM unit tests PASS cleanly (`0` failures).
- [ ] **Step 5: Checkpoint `CP13` & commit**

---

### Task 3: Party Pack Hub, Lifecycle Timer Strip, Vector Icons, Movie Charades & Forehead Guess UI

**Files:**
- Modify: `app/src/main/java/com/fakeframes/game/Components.kt` (add vector icons for Party Pack, Charades, Forehead, Forbidden, Likely, Categories, Pause/Play)
- Modify: `app/src/main/java/com/fakeframes/game/Screens.kt` (add `"Party Pack · 5 New Games"` card on `HomeScreen`)
- Modify: `app/src/main/java/com/fakeframes/game/MainActivity.kt` (wire `"party_hub"`, `"charades"`, `"forehead"`, `"forbidden"`, `"likely"`, `"categories"` routes, `helpMode` copy for all 5 games, `BackHandler` targets, and `arcadeRoundActive` confirmation)
- Create: `app/src/main/java/com/fakeframes/game/PartyPackScreens.kt` (`PartyPackHubScreen`, shared `LifecycleAwareTimerEffect`, `HandoffPrivacyCard`, `FeedbackFlashCard`, `MovieCharadesScreen`, `ForeheadGuessScreen`)
- Create: `app/src/androidTest/java/com/fakeframes/game/PartyPackUiTest.kt` (tests Hub navigation, Charades handoff->reveal->correct/skip->summary + pause/resume, Forehead Movies/Actors/Characters selection + arm's-length prompt + empty-filter handling)

- [ ] **Step 1: Add failing UI instrumentation test assertions in `PartyPackUiTest.kt` for Hub, Charades, and Forehead Guess**
- [ ] **Step 2: Implement vector icons in `Components.kt`, Hub card in `Screens.kt`, navigation & help dialogs in `MainActivity.kt`, and Hub + Timer + Charades + Forehead screens in `PartyPackScreens.kt`**
- [ ] **Step 3: Compile & run JVM + connected instrumented tests on an emulator**
  - Run: `.\gradlew.bat --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`
  - Run instrumented `PartyPackUiTest` on booted emulator.
- [ ] **Step 4: Update checkpoint `CP14` & commit**

---

### Task 4: Forbidden Words UI & Tests

**Files:**
- Modify: `app/src/main/java/com/fakeframes/game/PartyPackScreens.kt` (add `ForbiddenWordsScreen`: How-to-play & rules card before start, optional teams/players + duration selector, neutral pass-phone handoff, target + forbidden pills with subtle green/amber/coral feedback flash, **Correct (+1)** / **Skip (0)** / **Forbidden word used (0)** controls, Pause/Resume/End Round, round breakdown + Play Again, custom-format documentation note)
- Modify: `app/src/androidTest/java/com/fakeframes/game/PartyPackUiTest.kt` (add `forbiddenWords_handoffScoringViolationAndSummaryWork` test verifying handoff privacy, rule display, Correct (+1), Skip, Forbidden word used, and summary)

- [ ] **Step 1: Add UI test case for Forbidden Words in `PartyPackUiTest.kt`**
- [ ] **Step 2: Implement `ForbiddenWordsScreen` in `PartyPackScreens.kt`**
- [ ] **Step 3: Verify unit + lint + UI test PASS on emulator**
- [ ] **Step 4: Update checkpoint `CP15` & commit**

---

### Task 5: Most Likely To & Categories Countdown UI & Tests

**Files:**
- Modify: `app/src/main/java/com/fakeframes/game/PartyPackScreens.kt` (add `MostLikelyToScreen`: curated family-friendly deck + optional custom prompt composer/import + compatible `party_prompts` toggle + optional scoreboard toggle + host skip/replace before voting + sequential private pass-and-vote + neutral tie & winner tally; add `CategoriesCountdownScreen`: general & movie categories + per-turn shared countdown + active player banner & alive count + **Valid answer / Next player** + **Out** + auto-timeout handling + winner celebration + early end + new category/round)
- Modify: `app/src/androidTest/java/com/fakeframes/game/PartyPackUiTest.kt` (add tests for Most Likely To prompt skip, private voting, tie/result, custom prompt, plus Categories Countdown turn rotation, elimination to survivor winner, and active-round back confirmation / rotation / accessibility)

- [ ] **Step 1: Add UI test cases for Most Likely To & Categories Countdown in `PartyPackUiTest.kt`**
- [ ] **Step 2: Implement `MostLikelyToScreen` and `CategoriesCountdownScreen` in `PartyPackScreens.kt`**
- [ ] **Step 3: Run unit tests, lint, and full `PartyPackUiTest` suite on emulator**
- [ ] **Step 4: Update checkpoint `CP16` & commit**

---

### Task 6: Cross-Device QA, Airplane-Mode Verification, Checkpoints & Final Delivery

**Files:**
- Modify: `README.md` (document all 8 modes, custom-deck format details for Forbidden Words / Most Likely To, and build/test verification)
- Modify: `CHECKPOINTS.md` (record `Checkpoint 9` milestone details for all 5 new games)
- Modify: `checkpoints/*` via `tools/checkpoint_manager.py` (`CP17`)

- [ ] **Step 1: Update `README.md`, `CHECKPOINTS.md`, and verify offline Airplane Mode run on emulator (Wi-Fi + Data disabled) exercising Charades, Forehead Guess (Movies/Actors/Characters), Forbidden Words, Most Likely To, Categories Countdown, and existing Movie/Word/Spotlight modes**
- [ ] **Step 2: Run full clean Gradle verification (`clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`) — confirm 0 errors, all unit tests green**
- [ ] **Step 3: Run full `connectedDebugAndroidTest` suite (all original 12 tests + new `PartyPackUiTest` cases) across `FakeFrames_Phone`, `FakeFrames_SmallPhone`, and `FakeFrames_Tablet`, plus capture and visually inspect screenshots (`home`, `party_hub`, small phone, tablet, landscape)**
- [ ] **Step 4: Update `CP17` in `checkpoints/`, commit cleanly, package `../FakeFrame-debug.apk` and `../FakeFrame-Android-Source.zip`, verify `apksigner`, `testzip() == None`, zero secret/path leaks, and `adb devices -l` empty**
