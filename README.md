# Fake Frame — Android

Native Kotlin + Jetpack Compose + Material 3 Expressive offline pass-and-play party game collection for Android 6.0+ (`minSdk = 23`, `compileSdk = 36`, `targetSdk = 36`), preserving existing player/movie/deck data schemas across updates.

## Stack, Assets & Permissions

- **UI Stack:** Native Android (Kotlin + Jetpack Compose + Material 3 Expressive) with shared design tokens (`Spacing`, `SizeTokens`, `FakeFrameShapes`, `MotionTokens`), GPU-accelerated micro-animations, and full-viewport / 50-50 split-tabletop 2-player layouts.
- **Bundled Offline Assets:** `Bricolage Grotesque` (Bold/ExtraBold) and `DM Sans` (Regular/Medium/Bold) in `app/src/main/res/font/`, synthesized WAV sound effects in `app/src/main/res/raw/`, and offline SQLite movie catalog in `app/src/main/assets/movies.db`.
- **Permissions:**
  - `INTERNET`: Key-free **Wikidata Action API** movie sync/refresh and GitHub release manifest update checks only.
  - `VIBRATE`: Haptic feedback cues (respecting the in-app toggle).
  - `REQUEST_INSTALL_PACKAGES`: Installing user-confirmed APK updates via `FileProvider`.
  - `RECORD_AUDIO`: Requested at runtime **only inside #46 Reverse Voice Challenge**; captures short 4-second PCM clips strictly in memory (`ShortArray`), reverses them in RAM, and zeroes buffers on exit—zero audio files are saved to disk or uploaded.
- **Data Preservation:** Keeps `com.fakeframes.game`, existing `SharedPreferences` (`players`, `appearance`, `movie_filters`, `party_prompts`, `party_game_prefs`, `game_hub_prefs`, `app_updates`), and `files/wikidata-genres.json` compatible across updates, with `allowBackup="false"` and explicit `data_extraction_rules.xml`.

## Build & Sign Commands

Requires **JDK 17**, **Android SDK 36** (`platforms;android-36`, `build-tools;35.0.0`), and the bundled **Gradle 8.11.1** wrapper:

```bash
# Build debug APK (debug-signed)
./gradlew assembleDebug

# Run JVM unit tests and Android Lint
./gradlew testDebugUnitTest lintDebug

# Run instrumentation UI tests on a connected device/emulator
./gradlew connectedDebugAndroidTest

# Build and sign a release APK (after configuring signingConfig or signing with apksigner)
./gradlew assembleRelease
apksigner sign --ks path/to/release.jks --out app-release-signed.apk app/build/outputs/apk/release/app-release-unsigned.apk
```

- Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
- Signed release APK output: `app/build/outputs/apk/release/app-release.apk` (when `RELEASE_*` keys are configured in gitignored `local.properties` or env)

## In-App Updates & Release Checklist

Update checks use `UPDATE_MANIFEST_URL` in [`AppUpdater.kt`](app/src/main/java/com/fakeframes/game/AppUpdater.kt) pointing to `updates/latest.json` on GitHub (`raw.githubusercontent.com`). Never change `applicationId` (`com.fakeframes.game`) or switch signing keystores, or friends cannot install updates in place.

1. Bump `versionCode` (integer) and `versionName` in `app/build.gradle.kts`.
2. Build signed release APK: `./gradlew assembleRelease` (keep keystore and passwords outside Git in `local.properties` / environment variables).
3. Compute hash: `sha256sum app/build/outputs/apk/release/app-release.apk`.
4. Create a GitHub Release (tag `v<versionName>`) and attach `app-release.apk`.
5. Update `updates/latest.json` (`versionCode`, `versionName`, `apkUrl`, `notes`, `mandatory`, `sha256`) for `Aayushedu/FakeFrame` (already wired in `UPDATE_MANIFEST_URL`).
6. Open an older installed build (with the same signing key) to confirm the update dialog appears and installs cleanly over the top.

## Gameplay & Features

### Core Modes on Home

- **Movie Impostor (3–20 players):** Private 3D card-flip reveals (`1..N` impostors), secret discussion, private ballot with self-vote block, multi-impostor ties, and session scoreboard (`+1 pt` per winning player, `0 pt` on ties). Combines **671 offline verified Malayalam films (2000–2026)** in `movies.db` (indexed SQLite queried on `Dispatchers.IO`), **51 curated offline starter movies**, `Popular Hits` / `Balanced` / `Full Library` popularity tiers, and key-free **Wikidata Action API** downloads/refresh (`CC0 1.0`). Impostors receive strictly the film's genre and main actor only; Crew sees title, release year, cast, director, and genres.
- **Word Impostor (3–20 players):** Completely offline categories (`Random`, `Animals`, `Objects`, `Jobs`, `Food`, `Nature`, `Places`) with toggleable category hints and non-repeating round picks.
- **Truth or Dare — Spill or Thrill (2–20 players):** Powered solely by participant-supplied prompts entered in-app or imported from `.txt` (`Truth: ...` / `Dare: ...`, max 256 KB; see [`sample_truth_or_dare.txt`](sample_truth_or_dare.txt)). Supports **Wheel**, **Bottle Spin**, and **Finger Hold** player pickers, optional 60s card timer, and pass/decline at zero penalty.

### Party Pack — 49-Game Hub (`All games`)

Accessible from **Party Pack** on Home (`2–20` players), featuring live search, player-count filtering (`2..20`), content-level gates (`Chill`, `Spicy`, host-confirmed `18+`), 7 category filters, House Rules (`2` free skips per player then `-1 pt`, plus non-drinking fallback penalties), and per-game `How to Play` bottom sheets (`Skip the rules next time`):

- **50/50 Facing 2-Player Split Tabletop Modes:** Top player's half rotates 180° for face-to-face play across one phone in **Rapid Duel** (`#23`, trimming `0.3s` per toss), **Category Fuse / Hot Bomb Split Duel** (`#4`), and **Couple Connection** (`#27` facing toggle).
- **Hidden Roles & Social Deduction:** `Village Mystery` (`#21`), `City Undercover` (`#22`, uniform pass-to-everyone night phase & Secret Missions), `Word Intruder` (`#33`), `Silent Assassin` (`#34`), `Similar Question Intruder` (`#43`), `Number Question Intruder` (`#44`), `Internal Stopwatch` (`#14`, `FLAG_KEEP_SCREEN_ON`, background invalidation), `Wrong Answers Only` (`#3`), `Match-Free Answers` (`#41`), and `Two Truths and a Lie` (`#1`, Classic & Prompt Liar).
- **Teams, Boards & Drawing:** `Codeword Teams` (`#40`, 5x5 grid with Spymaster confirmation lock), `Three-Round Charades` (`#25`), `Team Performance` (`#11`, sketch pad/act/hum), `Forbidden Clues` (`#24`), `Forehead Guessing` (`#26`), `Name It Challenge (Prove It!)` (`#38`), plus standalone classic `Movie Charades` and `Categories Countdown` routes.
- **Dials, Cards, Voting & Voice Tools:** `Spectrum Clue` (`#2`, 0–100 gauge dial), `Secret Scale (1-10 Lineup)` (`#15`), `Self-View Grid` (`#39`), `Answer or Penalty` (`#5`), `Truth or Challenge` (`#6`), `Either/Or` (`#12`), `Deep Questions` (`#17`), `Never Have I Ever` (`#18`), `Open Table` (`#28`), `Know My Favorites` (`#29`), `Party Card Mix` (`#35`), `Choose One` (`#20`), `Comedy Vote` (`#32`), `Anonymous Vote` (`#49`, aggregate totals only), `Random Picker` (`#47`, Name Draw & Finger Hold), `Three-Way Choice` (`#48`), `Reverse Voice Challenge` (`#46`, in-RAM PCM reversal with `RECORD_AUDIO`), and **Game Night Playlist** (queue games matching your group's full `[minPlayers..maxPlayers]` range with session scoreboard and smart recommendations).

- **Appearance & Audio:** Five switchable themes (`Midnight Party`, `Sunny Side`, `Neon Arcade`, `Retro Reel`, `AMOLED Black`), `Follow device` + custom hue wheel, and toggles for `Animations`, `Sound effects`, and `Haptic buzz`.

## Current Scope & Limitations

- Movie records depend on crowd-curated Wikidata and IMDb metadata; missing years, cast, directors, or genres are reported honestly, and movies lacking a safe genre or main-actor clue are filtered out.
- Local pass-and-play only (no online multiplayer or accounts); active round state, Game Night queues, and reversed voice clips are session-scoped and never uploaded.
