#!/usr/bin/env python3
import re
import subprocess
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "composeApp/src/commonMain/kotlin/app/pokeplan/ui/Loudness.kt"
CRY_TARGET = -15.0
EFFECT_TARGET = -16.0
BUNDLED = re.compile(r"assets/sky-sfx\"\)\) \{ include\(([^)]*)\)")


def level(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-ar", "44100", "-f", "f32le", "-"], capture_output=True, check=True).stdout
    samples = np.frombuffer(raw, np.float32)
    window = 2205
    frames = [np.sqrt(np.mean(samples[i:i + window] ** 2)) for i in range(0, max(1, len(samples) - window + 1), window)]
    loud = sorted(frames, reverse=True)[:max(1, len(frames) // 3)]
    return 20 * np.log10(np.sqrt(np.mean(np.square(loud))) + 1e-9)


def cut(path, target):
    return int(min(25, max(0, round(level(path) - target))))


def main():
    cries = {int(p.stem): cut(p, CRY_TARGET) for p in (ROOT / "assets/cries").glob("*.ogg") if p.stem.isdigit()}
    table = "".join(chr(ord("a") + cries.get(i, 0)) for i in range(max(cries) + 1))
    jingles = re.findall(r'"([^"]+)"', BUNDLED.search((ROOT / "composeApp/build.gradle.kts").read_text(encoding="utf-8")).group(1))
    clips = sorted((ROOT / "assets/sfx").glob("*.ogg")) + [ROOT / "assets/sky-sfx" / name for name in jingles]
    effects = {p.stem: cut(p, EFFECT_TARGET) for p in sorted(clips, key=lambda p: p.name)}
    rows = "".join(f'        "{name}" to {db},\n' for name, db in effects.items() if db)
    chunks = " +\n".join(f'        "{table[i:i + 120]}"' for i in range(0, len(table), 120))
    OUT.write_text(f"""package app.pokeplan.ui

import kotlin.math.pow

object Loudness {{
    private val cries: String =
{chunks}

    private val effects = mapOf(
{rows}    )

    private fun gain(decibels: Int): Float = 10f.pow(-decibels / 20f)

    fun cry(speciesId: Int): Float = gain(cries.getOrNull(speciesId)?.let {{ it - 'a' }} ?: 0)

    fun effect(sound: Sfx): Float = gain(effects[sound.file] ?: 0)
}}
""", encoding="utf-8")


if __name__ == "__main__":
    main()
