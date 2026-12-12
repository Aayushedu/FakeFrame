# Fake Frame v2.1 Implementation Plan

**Goal:** Deliver signed release & debug APKs plus portable source ZIP implementing Settings consolidation, guaranteed non-impostor starter display, in-app self-updater, and full Compose/runtime performance optimization.

**Checkpoints:**
1. `CP18`: Git tag `pre-settings-update-opt`, backup archive, release keystore + gitignored `local.properties`, updated `tools/checkpoint_manager.py`, spec & plan.
2. `CP19`: `app/build.gradle.kts` (`versionCode = 3`, `2.1.0`, `buildConfig = true`, conditional `signingConfigs.release`, R8 `release`, `profileinstaller`), `proguard-rules.pro`, `baseline-prof.txt`, `AndroidManifest.xml` (`REQUEST_INSTALL_PACKAGES`, `FileProvider`), `res/xml/file_paths.xml`.
3. `CP20`: TDD unit tests -> `GameState.selectStartingPlayerIndex` + `AppUpdater.kt` + `updates/latest.json` + `README.md` release checklist.
4. `CP21`: `SettingsGearIcon`, 2-tab `FloatingPillBottomNav`, clean grouped `SettingsScreen`, `First to speak` starter card on `DiscussionScreen`, Expressive `AppUpdateDialog`.
5. `CP22`: Performance fixes (`DesignSystem.kt` instant palette swap, `PartyMode.kt` `drawWithCache` + `snapshotFlow` ticks, `HueWheel` cache, lifecycle-paused infinite animations, async `Dispatchers.IO` prefs loading, `@Immutable` + `key(...)`, debug `StrictMode`).
6. `CP23`: Updated UI tests (`ThemeUiTest`, `FakeFramesUiTest`, `WordModeUiTest`, `BundledDatabaseTest`, `UpdateAndStarterUiTest`), release & debug APK builds, StrictMode inspection, and 3-form-factor AVD runs.
7. `CP24`: Signed release & debug APK verification (`apksigner`), leak-free portable source ZIP (`FakeFrame-Android-Source.zip`), checkpoint updates, and final report.
