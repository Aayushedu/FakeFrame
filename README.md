<div align="center">

<img src="app/src/main/res/drawable-nodpi/ic_creator_avatar.png" width="112" alt="Aayush creator profile picture">

# FakeFrames Party

**One phone or multi-phone LAN. Your people. 3 signature modes + 49 Party Pack games.**

Bluff your way through movie clues, beat the clock, act out a scene or find out who knows the group best.

[![Download APK](https://img.shields.io/badge/Download-Android%20APK-635BFF?style=for-the-badge)](https://github.com/Aayushedu/FakeFrame/releases/latest)

Android 6.0+ · Pass & Play + LAN Multi-Phone · Offline games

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

- **Pass & Play + Squad Shuffle** — private role cards and ballots keep secrets hidden during handoffs, with 1-tap turn order shuffling on **Players** and plain-English **How to Play** sheets across all 49 games.
- **LAN Multi-Phone (Wi-Fi or Hotspot)** — switch Home to **LAN Multi-Phone** to host or join **Movie Impostor** and **Word Impostor** across phones with no internet or account required. Join via **QR code scan** (tap the QR card on host to enlarge), **Nearby Rooms**, or **Manual IP + 6-digit PIN**, with saved room **Rejoin** cards, host score reset, notification return, animated 3D card flips, a synchronized **clockwise speaking order + timer pop-up**, private secret voting, and tie/winner reveals.
- **Custom player profile** — configure your reusable display name, avatar shape, color, and **Sunflower** frame in **Settings → Your Profile** (also reusable in Pass & Play squads).
- **Face-to-face 2-player modes** — split-tabletop modes like **Hot Bomb Duel** and **Rapid Duel** rotate the top half 180° for across-the-table play on one phone.
- **Play offline** — locally available games, word packs, and bundled movies work without an internet connection. Open **Wikidata movie library** inside setup to sync extra titles when online.
- **Set the mood, 3D visuals & audio** — pick a preset theme, **Wallpaper Dynamic Colors** (Android 12+), or **Sunflower Gold** custom hue, toggle real-time **OpenGL 3D** cards, bombs, wheels & trophies vs **2D** mode (or let **Battery Saver** auto-switch to 2D), choose **60 / 90 / 120 Hz** refresh targets, and enjoy custom `.wav` clips with pitch micro-variation and motion-independent haptics.
- **Party Hub shortcuts** — spin up a random room pick with **Surprise Me**, **Sync Squad** player counts cleanly from the hub, and pin go-to games to **Favorites**.
- **What's New & in-app Feedback** — toggle **What's New** right from the Home header, or submit feature ideas and bug reports (with up to **3 screenshot attachments** via Android's permission-free Photo Picker or **Report a bug** inside any game's rules).
- **Choose your content** — start with **Chill** prompts or switch to **Spicy** and host-confirmed **18+** decks inside the Party Pack hub.
- **Bring your own prompts** — add Truth or Dare prompts inside **Spill or Thrill**, load any of the 4 built-in starter packs (48 prompts across Icebreakers, Friends & Laughs, Movie Night, and Bold & Chaotic), or import a plain text file.
- **Try a voice challenge** — **Reverse Voice Challenge** uses microphone permission (`RECORD_AUDIO`) to capture and reverse short clips strictly in RAM—no audio is saved to disk or uploaded.

## Your own Truth or Dare deck

Create a plain text file with one prompt per line, then import it in **Spill or Thrill**.

```text
Truth: What is your favourite party snack?
Dare: Give a dramatic ten-second acceptance speech.
```

You can also use [the 48-prompt sample deck](sample_truth_or_dare.txt) or tap **Quick starter packs** directly inside **Spill or Thrill**.

## Installing updates

FakeFrames Party can check for new releases directly in **Settings → Check for updates** (verified by SHA-256 against [`updates/latest.json`](updates/latest.json)), or you can download a newer APK from [Releases](https://github.com/Aayushedu/FakeFrame/releases). Android can update the installed app in place when the new version shares the same signing key. Uninstalling the app clears saved players, custom decks, and cached movies.

## For developers

FakeFrames Party is a native Android project written in Kotlin with Jetpack Compose and Material 3.

You need **JDK 17** and **Android SDK Platform 36** (`minSdk = 23`, `targetSdk = 36`), using the included **Gradle 8.11.1** wrapper. Open the project root in Android Studio or run from a terminal:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest :app:lintDebug
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`. For instrumentation tests, run `:app:connectedDebugAndroidTest` with an emulator or Android device connected.

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. Release signing (`RELEASE_*` properties/env), optional feedback dispatch (`FEEDBACK_ENDPOINT_URL`, `FEEDBACK_SUPPORT_EMAIL`), and GitHub update settings live in [`app/build.gradle.kts`](app/build.gradle.kts) and [`AppUpdater.kt`](app/src/main/java/com/fakeframes/game/AppUpdater.kt).

### LAN architecture & trust model

- **Transport & pairing (`com.fakeframes.game.lan`):** Each hosted session generates an ephemeral ECDSA P-256 self-signed TLS certificate (`LanCrypto`), binds a dynamic `SSLServerSocket` port, advertises public room metadata only via `_fakeframe._tcp.` NSD (`LanNsdDiscoveryManager`), and authenticates joining clients with certificate SHA-256 pinning and a channel-bound HMAC-SHA256 pairing proof over a 6-digit PIN (`LanProtocol`). Camera permission is requested on demand only when opening the offline `Camera2` + `zxing:core` QR scanner (`LanQrCode`), and no location permission is requested.
- **Strict per-client isolation:** `LanRoomEngine` projects private `LanPrivateRoleCard` messages per authenticated socket—impostors never receive the secret movie title, director list, or word before `RESULTS`.
- **Host-authoritative trust boundary:** By design, the host device holds the complete authoritative round state, assigns roles, and tallies votes locally so no cloud server is required. Players must trust the chosen host not to tamper with their own device; client logic prevents self-cheat on guest phones (e.g., duplicate actions, self-votes, and role spoofing), not cheating by a malicious host.

## Data and credits

Movie metadata uses [Wikidata](https://www.wikidata.org/wiki/Wikidata:Licensing) (`CC0`) and the bundled `movies.db` includes IMDb-derived data. Review [IMDb's usage terms](https://help.imdb.com/article/imdb/general-information/can-i-use-imdb-data-in-my-software/G5JTRESSHJBBHTGX) before redistributing that database or APK; public distribution requires appropriately licensed data or permission.

The app bundles **Bricolage Grotesque** (Copyright 2022 The Bricolage Grotesque Project Authors) and **DM Sans** (Copyright 2014 The DM Sans Project Authors), licensed under the [SIL Open Font License 1.1](https://scripts.sil.org/OFL). Applicable font license notices should accompany redistributed font files.

---

<div align="center">

**Pick a game, pass the phone and have fun.**

</div>
