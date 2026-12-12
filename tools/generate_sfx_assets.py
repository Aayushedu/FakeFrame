#!/usr/bin/env python3
"""Generate clean, lightweight PCM WAV sound effects for Fake Frame (res/raw)."""
from __future__ import annotations

import math
import os
import struct
import wave
from pathlib import Path

SAMPLE_RATE = 22050


def write_wav(path: Path, samples: list[float]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        frames = bytearray()
        for s in samples:
            clamped = max(-0.98, min(0.98, s))
            frames.extend(struct.pack("<h", int(clamped * 32767)))
        wf.writeframes(bytes(frames))


def gen_wheel_tick() -> list[float]:
    # ~32ms mechanical prize-wheel peg clack (woody impulse + high click transient)
    n = int(SAMPLE_RATE * 0.032)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.exp(-t * 155.0)
        tone = (
            0.55 * math.sin(2 * math.pi * 1350.0 * t)
            + 0.30 * math.sin(2 * math.pi * 2420.0 * t)
            + 0.25 * math.sin(2 * math.pi * 520.0 * t)
        )
        click = (1.0 - min(1.0, t / 0.004)) * 0.35 * math.sin(2 * math.pi * 3800.0 * t)
        out.append(0.75 * env * (tone + click))
    return out


def gen_soft_tap() -> list[float]:
    # ~26ms gentle rounded tactile click
    n = int(SAMPLE_RATE * 0.026)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.exp(-t * 170.0)
        freq = 720.0 * math.exp(-t * 45.0)
        out.append(0.48 * env * math.sin(2 * math.pi * freq * t))
    return out


def gen_card_flip() -> list[float]:
    # ~140ms breezy card turn + light snap
    n = int(SAMPLE_RATE * 0.14)
    out = []
    rng_state = 1234567
    for i in range(n):
        t = i / SAMPLE_RATE
        rng_state = (1103515245 * rng_state + 12345) & 0x7FFFFFFF
        noise = (rng_state / 0x3FFFFFFF) - 1.0
        swoosh_env = math.sin(math.pi * min(1.0, t / 0.11)) ** 1.6
        snap_t = max(0.0, t - 0.095)
        snap_env = math.exp(-snap_t * 160.0) if t >= 0.095 else 0.0
        whoosh = 0.22 * swoosh_env * (noise * 0.55 + math.sin(2 * math.pi * (420.0 + 700.0 * t) * t) * 0.45)
        snap = 0.42 * snap_env * math.sin(2 * math.pi * 1120.0 * snap_t)
        out.append(whoosh + snap)
    return out


def gen_wheel_land() -> list[float]:
    # ~280ms upbeat two-note marimba chord (C6 -> E6 + warm G5 undertone)
    n = int(SAMPLE_RATE * 0.28)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        n1 = math.exp(-t * 14.0) * (
            0.5 * math.sin(2 * math.pi * 1046.5 * t)
            + 0.2 * math.sin(2 * math.pi * 523.25 * t)
        )
        t2 = max(0.0, t - 0.065)
        n2 = (
            math.exp(-t2 * 13.0)
            * (0.6 * math.sin(2 * math.pi * 1318.5 * t2) + 0.25 * math.sin(2 * math.pi * 1567.98 * t2))
            if t >= 0.065
            else 0.0
        )
        out.append(0.55 * (n1 + n2))
    return out


def gen_win_fanfare() -> list[float]:
    # ~420ms warm rising 3-note party chime (C5 -> E5 -> G5 -> C6)
    notes = [(0.0, 523.25), (0.08, 659.25), (0.16, 783.99), (0.24, 1046.50)]
    n = int(SAMPLE_RATE * 0.44)
    out = [0.0] * n
    for start_s, freq in notes:
        start_i = int(start_s * SAMPLE_RATE)
        for i in range(start_i, n):
            dt = (i - start_i) / SAMPLE_RATE
            env = min(1.0, dt / 0.008) * math.exp(-dt * 9.5)
            out[i] += 0.32 * env * (math.sin(2 * math.pi * freq * dt) + 0.25 * math.sin(2 * math.pi * (freq * 2.0) * dt))
    return out


def main() -> None:
    raw_dir = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res" / "raw"
    specs = {
        "sfx_wheel_tick.wav": gen_wheel_tick(),
        "sfx_soft_tap.wav": gen_soft_tap(),
        "sfx_card_flip.wav": gen_card_flip(),
        "sfx_wheel_land.wav": gen_wheel_land(),
        "sfx_win_fanfare.wav": gen_win_fanfare(),
    }
    total_bytes = 0
    for name, samples in specs.items():
        p = raw_dir / name
        write_wav(p, samples)
        sz = os.path.getsize(p)
        total_bytes += sz
        print(f"Generated {p.name}: {sz} bytes ({len(samples)/SAMPLE_RATE*1000:.0f} ms)")
    print(f"Total res/raw SFX footprint: {total_bytes} bytes")


if __name__ == "__main__":
    main()
