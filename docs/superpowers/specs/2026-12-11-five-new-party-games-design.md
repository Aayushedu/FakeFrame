# Fake Frame — Five New Party Games Design Spec

**Date:** 2026-12-11  
**Baseline:** `FakeFrame` (`com.fakeframes.game`, Kotlin + Jetpack Compose + Material 3 Expressive, Git tag `pre-five-party-games` at `79c1001`, recoverable source backup `../FakeFrame_backup_pre_5games.zip`).

## Intent & Goals

Extend Fake Frame from three core pass-and-play modes (`Movie Impostor`, `Word Impostor`, `Spotlight Shuffle`) into an eight-game in-person party suite on a single shared phone by adding:

1. **Movie Charades** (acting from existing movie library with language/decade filters and timed scoring)
2. **Forehead Guess** (outward-facing arm's-length clue prompts from verified `Movies`, `Actors`, and `Characters` decks)
3. **Forbidden Words** (timed describing round with curated offline target + forbidden word cards)
4. **Most Likely To** (family-friendly offline prompts with private pass-and-vote tally, ties, and optional scoring)
5. **Categories Countdown** (shared per-turn countdown, host judgment, turn rotation, elimination to survivor / early end)

## Non-Goals & Constraints

- Zero new Gradle/network dependencies, ads, accounts, speech/audio recognition, or sensor-required motion controls.
- Keep `com.fakeframes.game`, existing preferences (`players`, `appearance`, `movie_filters`, `party_prompts`), existing 3 Home hero cards, offline `671`-film `assets/movies.db`, Wikidata sync, and all existing tests intact.
- Do not invent missing movie facts or scrape fake forbidden-word clues from incomplete movie metadata.
- Screenshots remain explicitly allowed (`FLAG_SECURE` not added).
- Respect existing `animations`, `sound_effects`, `haptics`, and Android reduced-motion settings.
- All active countdown timers pause cleanly when backgrounded (`Lifecycle.Event.ON_PAUSE`) and preserve progress across rotation.

## Approaches Considered

1. **Party Pack Hub Card on Home -> Dedicated 5-Game Hub Screen (Chosen):** Preserves the exact Home hierarchy, 3 signature hero cards, compact `360dp` layout ergonomics, and `3`-tab `FloatingPillBottomNav`, while spotlighting `"Party Pack · 5 More Games"` directly on Home.
2. **All 8 cards stacked on Home (Rejected):** Pushes `Movie library` and `TONIGHT'S SQUAD` excessively low on small screens.
3. **Adding a 4th bottom-nav tab (Rejected):** Crowds compact phones and mutates an already-verified navigation bar.

## Decisions & Component Design

- **Shared `PartyPackEngine.kt`:**
  - Lifecycle-safe `PartyRoundTimer` (deterministic tick/pause/resume/reset, `ON_PAUSE` auto-pause).
  - Flexible 2+ player support (`GameState.hasValidPlayers(minPlayers = 2)` / `removePlayerAt` floor `2`, keeping `>= 3` validation specifically on Impostor game start) plus optional team mode (`Team A` / `Team B`) in Charades and Forbidden Words.
  - Repository queries on `BundledMovieStore` / `SqliteBundledMovieStore` / `MovieRepository` (`queryFilteredTitles`, `queryDistinctActors`, `queryDistinctCharacters`) reading `movies.db`, `cached`, and `demoMovies` off the main thread without duplicating the database.
  - Curated offline Kotlin decks:
    - `forbiddenWordsStarterDeck` (>= 32 verified cards including curated cinema cards whose forbidden words are hand-authored, plus clear documentation explaining that single-line `party_prompts` `Truth:` / `Dare:` format does not encode target + forbidden words).
    - `mostLikelyToStarterDeck` (>= 32 family-friendly prompts) plus custom prompt addition / `.txt` import compatible with custom prompts (`Likely:` / question lines and optional reuse of saved non-dare custom prompts).
    - `categoriesCountdownDeck` (general & movie-related starter categories, e.g., Malayalam Films, Actors & Directors, Animals, Foods & Snacks, Things Found at a Wedding, Countries & Cities, Everyday Objects, Jobs & Professions).
- **UI & Feedback (`PartyPackScreens.kt` + `Screens.kt` + `MainActivity.kt`):**
  - Neutral pass-the-phone privacy cards before secret prompts/votes (`Movie Charades`, `Forbidden Words`, `Most Likely To`).
  - Readable timer (`CountdownRing` + paused/expired banner), accessible `>= 48dp` controls, subtle answer/skip/violation feedback flashes honoring `animationsOn`, and leave-round confirmation dialog on active rounds.
