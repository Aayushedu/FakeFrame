# Fake Frame v2.1 — Settings Consolidation, Non-Impostor Starter, In-App Updates & Performance Spec

## Summary
Upgrade **Fake Frame** (`com.fakeframes.game`, `versionCode = 3`, `versionName = "2.1.0"`) while preserving all 8 offline-capable game modes (`Movie Impostor`, `Word Impostor`, `Spotlight Shuffle`, and the 5-game `Party Pack`), the 671-film offline SQLite database (`movies.db`), Wikidata sync, custom prompt decks, and Material 3 Expressive visual identity.

## 1. Non-Impostor Starting Player Display
- Applies to `Movie Impostor` (`"movie"`) and `Word Impostor` (`"word"`), excluding `Spotlight Shuffle` and `Party Pack` team/group games.
- `GameState` selects `startingPlayerIndex` uniformly from `(0 until playerSlots.size).filter { it !in impostors }`, guaranteeing an impostor never goes first.
- Displayed on `DiscussionScreen` in a dedicated Expressive starter card featuring the player's consistent avatar badge, name, `"FIRST TO SPEAK"` pill, and clockwise speaking cue.

## 2. Clean Modern Single-Entry Settings Hub
- Eliminate duplicate theme/settings entry points across `HomeScreen`, `FloatingPillBottomNav`, and `PartyPackHubScreen`.
- `HomeScreen` displays **one** top-right recognizable Settings gear icon (`contentDescription = "Settings"`).
- `FloatingPillBottomNav` stays a crisp 2-pill bar (`Home` | `Players`).
- `SettingsScreen` organizes all app-wide & miscellaneous controls cleanly into grouped Expressive cards:
  1. **Appearance**: 5 built-in palettes, `Follow device`, `Custom light`, `Custom dark`, HSV color wheel + accessible hue slider.
  2. **Gameplay & Feedback**: `Animations`, `Sound effects`, `Haptic buzz`.
  3. **App Updates**: current version (`v2.1.0`), live check status, **`Check for updates`** row, and skipped-version status.
  4. **Movie Data & About**: offline DB/cache summary, shortcut to `Movie library`, Wikidata (`CC0 1.0`) + IMDb non-commercial attribution, and local-only privacy notice.
- Contextual round filters stay on setup screens; `Movie library` is removed from `HomeScreen` to reduce clutter.

## 3. In-App Self-Update System (`AppUpdater.kt`)
- Single manifest constant `UPDATE_MANIFEST_URL = "https://raw.githubusercontent.com/<user>/<repo>/main/updates/latest.json"`, plus sample `updates/latest.json` template in repo.
- Background launch check runs **once** after the first rendered frame on `Dispatchers.IO` with a `5s` connect/read timeout; fails silently when offline, unconfigured (`<user>/<repo>`), or errored.
- Manual `"Check for updates"` in Settings runs the same check and reports `"You're on the latest version"` or friendly error details.
- Persists non-mandatory skipped `versionCode` in `SharedPreferences("app_updates")` via async IO; `mandatory == true` hides `"Later"` and prevents dismissing.
- Enforces HTTPS + host allowlist (`github.com`, `objects.githubusercontent.com`, `release-assets.githubusercontent.com`, `raw.githubusercontent.com`) across every HTTP redirect hop.
- Streams APK into `context.cacheDir/updates/`, deletes stale APKs first, verifies optional `sha256`, checks `canRequestPackageInstalls()` (opening `ACTION_MANAGE_UNKNOWN_APP_SOURCES` with auto-resume on `ON_RESUME`), and launches installer via `FileProvider`.
- Centered Material 3 Expressive dialog (`maxWidth = 480.dp`, asymmetric card shape, lemon version chip, coral `"Update now"`, quiet `"Later"`, mint determinate progress bar + `%` + `"Cancel"`).

## 4. Whole-App Performance Optimization
- **Build**: `release` enables `isMinifyEnabled = true`, `isShrinkResources = true`, `isDebuggable = false`, `proguard-rules.pro`, conditional `signingConfigs.release` (`local.properties` / env), `androidx.profileinstaller:profileinstaller:1.4.0`, and `app/src/main/baseline-prof.txt`.
- **Theme**: Remove the 19 simultaneous `animateColorAsState` (`animatePaletteColor`) calls in `DesignSystem.kt` so theme changes swap tokens cleanly without whole-tree per-frame recompositions; cache `HueWheel` 120 arcs in `drawWithCache`.
- **Spin Wheel**: `PartyMode.kt` wheel caches geometry/paints/colors in `drawWithCache`, animates via single `Animatable` with `tween(3200, FastOutSlowInEasing)` + `graphicsLayer { rotationZ = ... }`, and emits segment-crossing haptic ticks via `snapshotFlow` rate-limited to `>= 40ms`.
- **Transitions, Infinite Animations & Startup IO**: Pause infinite transitions when lifecycle is paused; keep screen transitions `180ms` outside bottom navigation bar; add `@Immutable` annotations & `key(...)` in repeated rows; load JSON `SharedPreferences` (`PartyMode`, `MostLikelyTo`, `GameState`) off the main thread on `Dispatchers.IO`; verify debug `StrictMode`.
