# Fake Frame — Resume Instructions

- **Resume point:** `CP11` — Generate final APK and completion report (status: `in progress`)
- **Updated (UTC):** 2026-12-11T08:22:46Z
- **Git:** branch=`main`, commit=`ee53744`, dirty=`True`

## Steps on RESUME

1. Read `checkpoints/state.json`, `checkpoints/PROGRESS.md`, and `checkpoints/ERRORS.md`.
2. Verify prior completed artifacts on disk without re-running valid steps.
3. Execute exact next action for `CP11`: Run final clean Gradle build/unit tests/lint, verify apksigner, and generate FakeFrame-Android-Source.zip
