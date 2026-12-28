#!/usr/bin/env python3
"""The launcher's trap sounds and the Contest and Berry Blender sounds: Red Rescue Team's own, copied from the renders in assets/pmd-sfx into assets/sfx under the names the app plays.

    python3 -I tools/sprites/rescue_trap_sfx.py

assets/pmd-sfx/NNN.ogg is song-table index NNN rendered from the owner's ROM by tools/sprites/extract_rescue_audio.py. Every id here was traced in
pret/pmd-red (docs/pokelife/FEATURES/LAUNCHER.md 4.5 has the order the game plays the trap sounds in, docs/pokelife/MODULES/CONTESTS.md where the
Contest sounds play). Each clip is peak-normalised like convert_pmd_sfx.py does and
its line in assets/sfx/provenance.tsv is written or replaced; the other lines are kept.
"""
import subprocess
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "assets" / "pmd-sfx"
OUT = ROOT / "assets" / "sfx"
PEAK = 0.7
MAX_GAIN = 4.0
SOUNDS = {
    "trap-spring": (348, "TryTriggerTrap"),
    "blown-away": (419, "BlowAwayTarget"),
    "trap-gust": (896, "trap animation 389, gUnknown_80B9CC4[135].unk10"),
    "trap-spin": (897, "trap animation 390, gUnknown_80B9CC4[128].unk10"),
    "trap-slumber": (898, "trap animation 391, sleep effect 36"),
    "trap-poison": (899, "trap animation 392, gUnknown_80B9CC4[56].unk10"),
    "trap-slow": (852, "trap animation 320, gUnknown_80B9CC4[6].unk10"),
    "fell-asleep": (636, "sleep animation 37"),
    "sleep-status": (407, "sub_8041AF4"),
    "poison-status": (846, "status animation 314"),
    "speed-down": (901, "status animation 394, PlaySpeedDownEffect"),
    "warp-rise": (884, "status animation 359, sub_80421AC"),
    "applause": (630, "Encore, move animation 31"),
    "all-eyes": (757, "Follow Me, move animation 206"),
    "power-up": (355, "Focus Energy and Growth, the move's sound"),
    "pick-up": (330, "TryLeaderItemPickUp_Async"),
}


def main():
    for name, (song, where) in SOUNDS.items():
        src = SOURCE / f"{song:03d}.ogg"
        raw = subprocess.run(["ffmpeg", "-v", "quiet", "-i", str(src), "-f", "f32le", "-ac", "1", "-ar", "22050", "-"],
                             capture_output=True, check=True).stdout
        peak = float(np.abs(np.frombuffer(raw, dtype=np.float32)).max())
        gain = min(MAX_GAIN, PEAK / peak) if peak > 0 else 1.0
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(src), "-ac", "1", "-ar", "22050", "-af", f"volume={gain:.3f}",
                        "-c:a", "libvorbis", "-q:a", "3", str(OUT / f"{name}.ogg")], check=True)
        print(f"{name}: song {song}, gain {gain:.2f}")
    tsv = OUT / "provenance.tsv"
    lines = tsv.read_text(encoding="utf-8").splitlines()
    kept = [l for l in lines if l.split("\t")[0] not in SOUNDS]
    kept += [f"{name}\t{song}\tgame code ({where}, pret/pmd-red)" for name, (song, where) in SOUNDS.items()]
    tsv.write_text("\n".join(kept) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
