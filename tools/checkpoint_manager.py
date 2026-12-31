#!/usr/bin/env python3
"""Atomic checkpoint state manager for Fake Frame Malayalam DB upgrade (CP00-CP11)."""
from __future__ import annotations

import json
import os
import subprocess
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

CP_ORDER = [
    ("CP00", "Inspect source and create a backup"),
    ("CP01", "Verify Python and development tools"),
    ("CP02", "Download IMDb datasets"),
    ("CP03", "Extract Malayalam movie candidates"),
    ("CP04", "Verify languages and enrich metadata"),
    ("CP05", "Clean, validate, and deduplicate records"),
    ("CP06", "Generate and optimize SQLite database"),
    ("CP07", "Integrate database into the Android app"),
    ("CP08", "Verify gameplay and clue-generation compatibility"),
    ("CP09", "Compile APK and resolve build errors"),
    ("CP10", "Perform regression and performance testing"),
    ("CP11", "Generate final APK and completion report"),
    ("CP12", "Plan design spec and implementation tasks for five new party games"),
    ("CP13", "Build shared Party Pack engine, lifecycle timer, 2+ player support, and offline decks"),
    ("CP14", "Implement Movie Charades and Forehead Guess screens and repository deck queries"),
    ("CP15", "Implement Forbidden Words offline deck, rules, and gameplay screen"),
    ("CP16", "Implement Most Likely To and Categories Countdown screens and scoring"),
    ("CP17", "Verify unit tests, lint, 3-AVD instrumented tests, and final APK/source delivery"),
    ("CP18", "Backup, release keystore, and design/plan checkpoints for Settings, Starter, Updater & Performance"),
    ("CP19", "Configure release signing, R8 shrinking, Baseline Profile, FileProvider & manifest"),
    ("CP20", "Implement guaranteed non-impostor starter logic and in-app updater repository via TDD"),
    ("CP21", "Build modern single-entry Settings hub, Starter UI card, and Expressive update dialog"),
    ("CP22", "Optimize Compose theme switching, Spin wheel, lazy keys, startup IO, and StrictMode"),
    ("CP23", "Verify unit tests, release/debug builds, StrictMode, and 3-AVD UI regression suite"),
    ("CP24", "Package signed release/debug APKs, clean source ZIP, and final verification report"),
    ("CP25", "Hide starter rule text, add SoundPool wheel/card SFX, 3D card-flip, and wheel flapper physics"),
    ("CP26", "UI bug fix, design consistency, WCAG contrast, responsive layout, and GPU micro-animations"),
    ("CP27", "Clean-room Party Pack expansion, AGSL shaders, haptics, and choosers"),
    ("CP28", "Stage 1: Popularity movie pool upgrade, curated classics, persisted game preferences, and backup checkpoints"),
    ("CP29", "Stage 2: Quick & Funny (Don't Say the Same, Hot Bomb 3-lives/monotonic, Wrong Answers Only 3-lives/4s)"),
    ("CP30", "Stage 3: Movie & Performance (Movie Charades difficulty/prefs, Forbidden Words movie deck/difficulty/animations)"),
    ("CP31", "Stage 4: Bluff & Deduction (Two Truths & a Lie, Question Impostor, Stopwatch Impostor timeline/decoy/monotonic)"),
    ("CP32", "Stage 5: Creativity & Challenges (Secret Scale 0-100 spectrum & Prove It! live bidding loop)"),
    ("CP33", "Stage 6: Categorized Party Pack hub (16 games), Game Night playlist, full tests, APKs & ZIP"),
    ("CP34", "Phase 1: Audit 2P/full-screen layouts, test redundancy, and setup modular games package + checkpoints"),
    ("CP35", "Phase 2: Build HouseRules, 49-game GameCatalog, All Games Hub, HowToPlay sheet, and split legacy games cleanly"),
    ("CP36", "Phase 3: Build AnimationKit, SplitTabletopArena (50/50 2P screens), and full-height layout upgrades"),
    ("CP37", "Phase 4a: Implement CardDeck, Voting, QuickFire, and BluffPick shared engines (Batches 1-3)"),
    ("CP38", "Phase 4b: Implement Dial/Grid, HiddenRole, TeamTimer, and ReverseVoice/Random/3Way (Batches 4-6)"),
    ("CP39", "Phase 5: Prune trivial tests, add fairness/UI/screen-usage tests, inspect screenshots, build APKs & ZIP"),
    ("CP40", "Stage 1 Profile Foundation: Persistent local Player Profile store, editor, and Pass & Play shortcut"),
    ("CP41", "Stage 1 LAN Protocol & Crypto: Versioned TLS P-256 identity, cert pinning, HMAC pairing, and privacy isolation"),
    ("CP42", "Stage 1 LAN Engine, Discovery & QR: Host-authoritative state machine, NSD discovery, Camera2+ZXing QR, and service"),
    ("CP43", "Stage 1 LAN Controller & UI: Home Pass&Play/LAN toggle, Host/Join/Lobby/QR popup, card flip, clockwise order & tie UI"),
    ("CP44", "Stage 1 LAN Automated Verification: Unit tests for framing/crypto/privacy/ties + real localhost multi-client TLS round"),
    ("CP45", "Stage 1 Documentation & APK Delivery: README trust-model docs, debug APK build, lint check, and final report"),
    ("CP46", "Performance Optimization, Battery Saver & 60/90/120 Hz Refresh Rate Control"),
    ("CP47", "3-Dismissal Update Opt-Out, LAN Polish, Lazy LibraryScreen & Release ~18 MB Config"),
    ("CP48", "Truth or Dare Starter Packs (48 Original Multi-Vibe Prompts) & Sample Deck"),
    ("CP49", "Wallpaper Dynamic Theme, Home What's New Toggle, Feedback & Creator Sunflower Corner"),
    ("CP50", "FakeFrames Party Rename, Home Header What's New Pill & Feedback Genuine Send Flow"),
    ("CP51", "v2.3.0 UI Cleanup, Hidden Email + Screenshots Feedback, Plain-English 49 Rules & Creator Caption"),
    ("CP52", "Re-package unified release as v2.2.0 (versionCode 4) with combined post-v2.1.0 What's New & verified APKs"),
    ("CP53", "v2.3.0 Goal-First How-to-Play Sheets, Full 49-Game Accuracy Audit & Minor Update Baseline (v2.3.1+)"),
    ("CP54", "Re-version Goal-First 49-Game Rules release cleanly as v2.2.1 (versionCode 5) before v2.3.x minor series"),
    ("CP55", "v2.3.0 Polish, Custom WAV Audio, GameHub Shortcuts, Native 3D/2D Animations & Visual Toggle"),
]


def utc_now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def atomic_write_text(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_name(f".{path.name}.tmp.{os.getpid()}")
    with open(tmp, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
        f.flush()
        os.fsync(f.fileno())
    os.replace(tmp, path)


def git_info(repo_root: Path) -> dict[str, Any]:
    if not (repo_root / ".git").exists():
        return {"branch": None, "commit": None, "dirty": None}
    try:
        branch = subprocess.check_output(
            ["git", "-C", str(repo_root), "rev-parse", "--abbrev-ref", "HEAD"],
            text=True,
            stderr=subprocess.DEVNULL,
        ).strip()
        commit = subprocess.check_output(
            ["git", "-C", str(repo_root), "rev-parse", "--short", "HEAD"],
            text=True,
            stderr=subprocess.DEVNULL,
        ).strip()
        status = subprocess.check_output(
            ["git", "-C", str(repo_root), "status", "--porcelain"],
            text=True,
            stderr=subprocess.DEVNULL,
        ).strip()
        return {"branch": branch, "commit": commit, "dirty": bool(status)}
    except Exception:
        return {"branch": None, "commit": None, "dirty": None}


def default_state(project_root: Path) -> dict[str, Any]:
    return {
        "project": "Fake Frame — Offline Malayalam Movie Database Upgrade",
        "updated_at": utc_now(),
        "paused": False,
        "git": git_info(project_root),
        "checkpoints": {
            cp_id: {
                "id": cp_id,
                "title": title,
                "status": "pending",
                "updated_at": None,
                "completed_work": [],
                "remaining_work": [],
                "artifacts": [],
                "validation": [],
                "errors": [],
                "next_action": "",
            }
            for cp_id, title in CP_ORDER
        },
        "metrics": {},
        "changelog": [],
        "errors": [],
    }


def load_state(project_root: Path) -> dict[str, Any]:
    state_path = project_root / "checkpoints" / "state.json"
    if state_path.exists():
        state = json.loads(state_path.read_text(encoding="utf-8"))
        cps = state.setdefault("checkpoints", {})
        for cp_id, title in CP_ORDER:
            if cp_id not in cps:
                cps[cp_id] = {
                    "id": cp_id,
                    "title": title,
                    "status": "pending",
                    "updated_at": None,
                    "completed_work": [],
                    "remaining_work": [],
                    "artifacts": [],
                    "validation": [],
                    "errors": [],
                    "next_action": "",
                }
        return state
    return default_state(project_root)


def save_all(project_root: Path, state: dict[str, Any]) -> None:
    cp_dir = project_root / "checkpoints"
    cp_dir.mkdir(parents=True, exist_ok=True)
    state["updated_at"] = utc_now()
    state["git"] = git_info(project_root)

    atomic_write_text(cp_dir / "state.json", json.dumps(state, indent=2, ensure_ascii=False) + "\n")

    # Render PROGRESS.md
    lines = [
        "# Fake Frame — Offline Malayalam Database Progress",
        "",
        f"- **Updated (UTC):** {state['updated_at']}",
        f"- **Paused:** `{state.get('paused', False)}`",
        f"- **Git:** branch=`{state['git'].get('branch')}`, commit=`{state['git'].get('commit')}`, dirty=`{state['git'].get('dirty')}`",
        "",
        "## Checkpoints",
        "",
    ]
    earliest_incomplete = None
    for cp_id, title in CP_ORDER:
        cp = state["checkpoints"][cp_id]
        st = cp["status"]
        if st != "completed" and earliest_incomplete is None:
            earliest_incomplete = (cp_id, cp)
        badge = {"completed": "[DONE]", "in progress": "[IN PROGRESS]", "failed": "[FAILED]"}.get(st, "[PENDING]")
        lines.append(f"### {cp_id} — {title} `{badge}` ({st})")
        if cp.get("updated_at"):
            lines.append(f"- **Last update:** {cp['updated_at']}")
        if cp.get("completed_work"):
            lines.append("- **Completed:**")
            for item in cp["completed_work"]:
                lines.append(f"  - {item}")
        if cp.get("remaining_work"):
            lines.append("- **Remaining:**")
            for item in cp["remaining_work"]:
                lines.append(f"  - {item}")
        if cp.get("artifacts"):
            lines.append("- **Artifacts:**")
            for a in cp["artifacts"]:
                lines.append(f"  - `{a}`")
        if cp.get("validation"):
            lines.append("- **Validation:**")
            for v in cp["validation"]:
                lines.append(f"  - {v}")
        if cp.get("errors"):
            lines.append("- **Errors:**")
            for e in cp["errors"]:
                lines.append(f"  - {e}")
        if cp.get("next_action"):
            lines.append(f"- **Next action:** {cp['next_action']}")
        lines.append("")

    if state.get("metrics"):
        lines.append("## Metrics")
        lines.append("")
        for k, v in state["metrics"].items():
            lines.append(f"- **{k}:** `{v}`")
        lines.append("")

    atomic_write_text(cp_dir / "PROGRESS.md", "\n".join(lines))

    # Render RESUME.md
    if earliest_incomplete is None:
        resume_lines = [
            "# Fake Frame — Resume Instructions",
            "",
            f"- **Status:** All checkpoints (`{CP_ORDER[0][0]}`–`{CP_ORDER[-1][0]}`) are `completed` and verified.",
            f"- **Last verified (UTC):** {state['updated_at']}",
            f"- **Git:** branch=`{state['git'].get('branch')}`, commit=`{state['git'].get('commit')}`, dirty=`{state['git'].get('dirty')}`",
            "",
            "1. Inspect `checkpoints/state.json`, `checkpoints/PROGRESS.md`, `app/src/main/assets/movies.db`, and release/debug APKs.",
            "2. No pending work remains unless additional manual checks or changes are requested.",
            "",
        ]
    else:
        cp_id, cp = earliest_incomplete
        resume_lines = [
            "# Fake Frame — Resume Instructions",
            "",
            f"- **Resume point:** `{cp_id}` — {cp['title']} (status: `{cp['status']}`)",
            f"- **Updated (UTC):** {state['updated_at']}",
            f"- **Git:** branch=`{state['git'].get('branch')}`, commit=`{state['git'].get('commit')}`, dirty=`{state['git'].get('dirty')}`",
            "",
            "## Steps on RESUME",
            "",
            "1. Read `checkpoints/state.json`, `checkpoints/PROGRESS.md`, and `checkpoints/ERRORS.md`.",
            "2. Verify prior completed artifacts on disk without re-running valid steps.",
            f"3. Execute exact next action for `{cp_id}`: {cp.get('next_action') or 'Continue stage cleanly.'}",
            "",
        ]
    resume_lines.extend([
        "## Standing Release & Headroom Policy",
        "",
        "- **Before starting any new improvement or version:** Ensure the previous finished release-ready version has a frozen local Git branch/tag (`release/vX.Y.Z` & `vX.Y.Z`) and an untouched upload folder under `../FakeFrame_vX.Y.Z_upload/` containing its signed `FakeFrame-release.apk`, `latest.json`, `RELEASE_NOTES_*.md`, and clean source archive.",
        "- **Frozen uploads ready now:** `v2.2.1` (`versionCode = 5`) on branch `release/v2.2.1` + `../FakeFrame_v2.2.1_upload/` (built above live GitHub `v2.2.0` / `versionCode = 4`), and `v2.3.0` (`versionCode = 6`) on branch `release/v2.3.0` + `../FakeFrame_v2.3.0_upload/`.",
        "- **Next sequence:** Publish `v2.2.1` (5) -> publish `v2.3.0` (6) -> build/publish minor updates `v2.3.1` (7), `v2.3.2` (8)+ sequentially -> reserve `v3.0.0` for completed all-games LAN multiplayer.",
        "- Never push to GitHub unprompted; wait for explicit user approval.",
        "",
    ])
    atomic_write_text(cp_dir / "RESUME.md", "\n".join(resume_lines))

    # Render CHANGELOG.md
    cl_lines = ["# Fake Frame — Database Upgrade Changelog & Decisions", ""]
    for entry in state.get("changelog", []):
        cl_lines.append(f"- **{entry['time']}** [{entry['cp']}]: {entry['summary']}")
        for f in entry.get("files", []):
            cl_lines.append(f"  - `{f}`")
    cl_lines.append("")
    atomic_write_text(cp_dir / "CHANGELOG.md", "\n".join(cl_lines))

    # Render ERRORS.md
    err_lines = ["# Fake Frame — Unresolved Errors & Attempted Fixes", ""]
    active_errors = [e for e in state.get("errors", []) if not e.get("resolved")]
    resolved_errors = [e for e in state.get("errors", []) if e.get("resolved")]
    err_lines.append("## Unresolved Errors")
    err_lines.append("")
    if not active_errors:
        err_lines.append("- None.")
    else:
        for e in active_errors:
            err_lines.append(f"- **{e['time']}** [{e['cp']}]: {e['message']}")
            if e.get("fix"):
                err_lines.append(f"  - Attempted fix: {e['fix']}")
    err_lines.extend(["", "## Resolved History", ""])
    if not resolved_errors:
        err_lines.append("- None.")
    else:
        for e in resolved_errors:
            err_lines.append(f"- **{e['time']}** [{e['cp']}] (resolved): {e['message']} -> {e.get('fix', '')}")
    err_lines.append("")
    atomic_write_text(cp_dir / "ERRORS.md", "\n".join(err_lines))


def update_cp(
    project_root: Path,
    cp_id: str,
    *,
    status: str | None = None,
    completed_work: list[str] | None = None,
    remaining_work: list[str] | None = None,
    artifacts: list[str] | None = None,
    validation: list[str] | None = None,
    errors: list[str] | None = None,
    next_action: str | None = None,
    metrics_update: dict[str, Any] | None = None,
    changelog_summary: str | None = None,
    changelog_files: list[str] | None = None,
    paused: bool | None = None,
) -> dict[str, Any]:
    state = load_state(project_root)
    cp = state["checkpoints"][cp_id]
    cp["updated_at"] = utc_now()
    if status is not None:
        cp["status"] = status
    if completed_work is not None:
        cp["completed_work"] = completed_work
    if remaining_work is not None:
        cp["remaining_work"] = remaining_work
    if artifacts is not None:
        cp["artifacts"] = artifacts
    if validation is not None:
        cp["validation"] = validation
    if errors is not None:
        cp["errors"] = errors
    if next_action is not None:
        cp["next_action"] = next_action
    if paused is not None:
        state["paused"] = paused
    if metrics_update:
        state.setdefault("metrics", {}).update(metrics_update)
    if changelog_summary:
        state.setdefault("changelog", []).append(
            {
                "time": utc_now(),
                "cp": cp_id,
                "summary": changelog_summary,
                "files": changelog_files or [],
            }
        )
    save_all(project_root, state)
    return state


def record_error(project_root: Path, cp_id: str, message: str, fix: str = "", resolved: bool = False) -> None:
    state = load_state(project_root)
    state.setdefault("errors", []).append(
        {
            "time": utc_now(),
            "cp": cp_id,
            "message": message,
            "fix": fix,
            "resolved": resolved,
        }
    )
    save_all(project_root, state)
