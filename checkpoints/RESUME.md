# Fake Frame — Resume Instructions

- **Status:** All checkpoints (`CP00`–`CP54`) are `completed` and verified.
- **Last verified (UTC):** 2026-12-27T16:53:10Z
- **Git:** branch=`main`, commit=`2071884`, dirty=`True`

1. Inspect `checkpoints/state.json`, `checkpoints/PROGRESS.md`, `app/src/main/assets/movies.db`, and release/debug APKs.
2. No pending work remains unless additional manual checks or changes are requested.

## Standing Release & Headroom Policy

- **Before starting any new improvement or version:** Ensure the previous finished release-ready version has a frozen local Git branch/tag (`release/vX.Y.Z` & `vX.Y.Z`) and an untouched upload folder under `../FakeFrame_vX.Y.Z_upload/` containing its signed `FakeFrame-release.apk`, `latest.json`, `RELEASE_NOTES_*.md`, and clean source archive.
- **Frozen upload ready now:** `v2.2.1` (`versionCode = 5`) on branch `release/v2.2.1` + `../FakeFrame_v2.2.1_upload/` (built above live GitHub `v2.2.0` / `versionCode = 4`).
- **Next sequence:** Publish `v2.2.1` (5) -> build/publish minor updates `v2.3.0` (6), `v2.3.1` (7), `v2.3.2` (8)+ sequentially -> reserve `v3.0.0` for completed all-games LAN multiplayer.
- Never push to GitHub unprompted; wait for explicit user approval.
