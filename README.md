# Fake Frame — Android

Native Kotlin + Jetpack Compose + Material 3 Expressive pass-and-play party game app for Android 6.0+ (`minSdk = 23`, `compileSdk = 36`, `targetSdk = 36`), upgraded to the **Fake Frame** Expressive design language while preserving all existing modes, data schemas, and offline gameplay.

## Stack & Bundled Assets

- **UI Stack:** Native Android (Kotlin + Jetpack Compose + Material 3 Expressive)
- **Bundled Offline Fonts:** `Bricolage Grotesque` (Bold/ExtraBold) and `DM Sans` (Regular/Medium/Bold) in `app/src/main/res/font/` (no runtime internet font fetches)
- **Data Preservation:** Uses `com.fakeframes.game` and preserves existing `SharedPreferences` (`players`, `appearance`, `movie_filters`, `party_prompts`) and `files/wikidata-genres.json` so existing user data upgrades safely.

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
5. Update `updates/latest.json` (`versionCode`, `versionName`, `apkUrl`, `notes`, `mandatory`, `sha256`) and set your real `owner/repo` in `UPDATE_MANIFEST_URL`.
6. Open an older installed build (with the same signing key) to confirm the update dialog appears and installs cleanly over the top.

## Gameplay & Features

- **Movie Impostor (3–20 players):** Private pass-and-play reveals (`1..N` impostors), secret discussion, private ballot with self-vote block, multi-impostor ties, and session scoreboard (`+1 pt` per winning player, `0 pt` on ties). Combines **671 offline verified Malayalam films (2000–2026)** bundled in `app/src/main/assets/movies.db` (indexed, `VACUUM`ed SQLite queried asynchronously on `Dispatchers.IO`), 12 curated starter movies offline, and key-free **Wikidata Action API** downloads/refresh (`CC0 1.0`). Impostors receive strictly the film's **genre and main actor only**, while Crew participants see the movie title, release year, cast, **director**, and genres.
- **Malayalam Database Pipeline:** Raw IMDb non-commercial datasets (`datasets.imdbws.com`) are kept strictly outside `FakeFrame/` and Git (`tools/malayalam_db_builder.py` + `tools/build_malayalam_movies_2000_2026.py`), verified via Wikidata `P364=Q36236` original language (translated Malayalam AKAs without original-language proof are separated/excluded), and persisted via `checkpoints/` (`CP00`–`CP11`). Use IMDb data strictly within personal, non-commercial terms.
- **Word Impostor:** Completely offline categories (`Random`, `Animals`, `Objects`, `Jobs`, `Food`, `Nature`, `Places`) with toggleable category hint and non-repeating round picks.
- **Truth or Dare (Spotlight Shuffle):** Powered solely by participant-supplied prompts entered in-app or imported from `.txt` (`Truth: ...` / `Dare: ...`, max 256 KB; see [`sample_truth_or_dare.txt`](sample_truth_or_dare.txt)). Includes animated wheel spin, optional 60s card timer, flip animations, and pass/decline at zero penalty.
- **Party Pack (5 Additional Offline Group Games):** Accessible from Home (`2–20` players; teams supported in Charades & Forbidden Words), with lifecycle-safe countdown timers that auto-pause on background (`ON_PAUSE`), neutral pass-the-phone privacy cards, and back confirmation:
  1. **Movie Charades:** Silent acting from the existing `movies.db` + Wikidata + starter library with language/era filters, `+1` hits, skips, and team/player switching.
  2. **Forehead Guess:** Arm's-length prompt display drawing from verified `Movies` (default), `Actors`, and `Characters` decks extracted directly from the existing repository without duplicating the database.
  3. **Forbidden Words:** Curated offline deck (`36` general & curated cinema cards) with explicit `Correct (+1)`, `Skip (0)`, and `Forbidden word used (0)` buttons. Note: single-line `Truth:`/`Dare:` custom `.txt` decks do not encode target + forbidden lists (custom support would require a structured format like `Target | word1, word2, word3`).
  4. **Most Likely To:** Family-friendly starter deck (`34` prompts) with pre-vote prompt skipping, optional custom prompt composer/import & compatible non-dare `party_prompts` inclusion, private ballot, friendly ties, and optional `+1` scoring.
  5. **Categories Countdown:** `14` general and movie categories with shared per-turn timer, `Valid answer / Next player`, `Out`, timeout alerts, and elimination down to the last survivor (or early end).
- **Look and feel:** Five switchable themes (`Midnight Party`, `Sunny Side`, `Neon Arcade`, `Retro Reel`, `AMOLED Black`) plus preserved `Follow device` and custom hue wheel options, paired with `Animations`, `Sound effects`, and `Haptic buzz` toggles.

## Current Scope & Limitations

- Movie records depend on crowd-curated Wikidata and IMDb statements; missing years, cast, directors, or genres are reported honestly, and movies lacking either a safe genre or main actor clue are skipped.
- Does not ship the hypothetical 90+ rewritten movie list mentioned in early mockups; all starter movies and downloaded Wikidata metadata contain only verified facts.
- Local pass-and-play only (no online multiplayer); active round state and scores are session-scoped.
