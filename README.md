<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="112" alt="Fake Frame app icon">

# Fake Frame

**One phone. Your people. 3 signature modes + 49 Party Pack games.**

Bluff your way through movie clues, beat the clock, act out a scene or find out who knows the group best.

[![Download APK](https://img.shields.io/badge/Download-Android%20APK-635BFF?style=for-the-badge)](https://github.com/Aayushedu/FakeFrame/releases/latest)

Android 6.0+ · Local multiplayer · Offline games

</div>

---

## Ready for game night?

1. **Download** the APK from the [latest release](https://github.com/Aayushedu/FakeFrame/releases/latest).
2. **Install** it on your Android phone. If prompted, allow installs from the app you used to open the APK.
3. **Add players** and pick a mode on Home or open **Party Pack**.
4. **Read How to Play**, start the round and pass the phone when prompted.

Most games need just one shared phone. Grab a few friends and let the guessing begin.

## Pick your kind of fun

| If your group likes… | Try… |
| --- | --- |
| 🎬 Movies and acting | Movie Impostor, Three-Round Charades, Forehead Guessing, Forbidden Clues |
| 🕵️ Bluffing | Word Impostor, Word Intruder, Similar Question Intruder, City Undercover |
| ⚡ Quick reactions | Wrong Answers Only, Category Fuse (Hot Bomb), Rapid Duel, Letter Sprint |
| 💬 Getting to know each other | Two Truths and a Lie, Most Likely, Never Have I Ever, Choose One |
| 🎨 Creative challenges | Spectrum Clue, Secret Scale (1-10 Lineup), Budget Draft, Comedy Vote |
| 🎉 Taking it easy | Spill or Thrill, Deep Questions, Random Picker, Anonymous Vote |

Explore the full 49-game collection in the **Party Pack** hub alongside the 3 signature modes on Home. Use player-count, search, and content filters to fit the room, or build a **Game Night** playlist with shared session scores.

## Made for your group

- **Pass and play** — private role cards and ballots keep secrets hidden during handoffs.
- **Face-to-face 2-player modes** — split-tabletop modes like **Hot Bomb Duel** and **Rapid Duel** rotate the top half 180° for across-the-table play on one phone.
- **Play offline** — locally available games, word packs, and bundled movies work without an internet connection. Wikidata movie syncing and GitHub update checks require internet access.
- **Set the mood** — pick a theme and tune animations, sound effects and haptics in **Settings**.
- **Choose your content** — start with **Chill** prompts or switch to **Spicy** and host-confirmed **18+** decks inside the Party Pack hub.
- **Bring your own prompts** — add Truth or Dare prompts inside **Spill or Thrill** or import a plain text file.
- **Try a voice challenge** — **Reverse Voice Challenge** uses microphone permission (`RECORD_AUDIO`) to capture and reverse short clips strictly in RAM—no audio is saved to disk or uploaded.

## Your own Truth or Dare deck

Create a plain text file with one prompt per line, then import it in **Spill or Thrill**.

```text
Truth: What is your favourite party snack?
Dare: Give a dramatic ten-second acceptance speech.
```

You can also use [the sample deck](sample_truth_or_dare.txt).

## Installing updates

Fake Frame can check for new releases directly in **Settings → Check for updates** (verified by SHA-256 against [`updates/latest.json`](updates/latest.json)), or you can download a newer APK from [Releases](https://github.com/Aayushedu/FakeFrame/releases). Android can update the installed app in place when the new version shares the same signing key. Uninstalling the app clears saved players, custom decks, and cached movies.

## For developers

Fake Frame is a native Android project written in Kotlin with Jetpack Compose and Material 3.

You need **JDK 17** and **Android SDK Platform 36** (`minSdk = 23`, `targetSdk = 36`), using the included **Gradle 8.11.1** wrapper. Open the project root in Android Studio or run from a terminal:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest :app:lintDebug
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`. For instrumentation tests, run `:app:connectedDebugAndroidTest` with an emulator or Android device connected.

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. Release signing (`RELEASE_*` properties/env) and GitHub update settings live in [`app/build.gradle.kts`](app/build.gradle.kts) and [`AppUpdater.kt`](app/src/main/java/com/fakeframes/game/AppUpdater.kt).

## Data and credits

Movie metadata uses [Wikidata](https://www.wikidata.org/wiki/Wikidata:Licensing) (`CC0`) and the bundled `movies.db` includes IMDb-derived data. Review [IMDb's usage terms](https://help.imdb.com/article/imdb/general-information/can-i-use-imdb-data-in-my-software/G5JTRESSHJBBHTGX) before redistributing that database or APK; public distribution requires appropriately licensed data or permission.

The app bundles **Bricolage Grotesque** (Copyright 2022 The Bricolage Grotesque Project Authors) and **DM Sans** (Copyright 2014 The DM Sans Project Authors), licensed under the [SIL Open Font License 1.1](https://scripts.sil.org/OFL). Applicable font license notices should accompany redistributed font files.

---

<div align="center">

**Pick a game, pass the phone and have fun.**

</div>
