#!/usr/bin/env python3
"""Cuts the move effects Explorers of Sky plays for the app's attacking moves into assets/move-fx.

    python3 -I tools/sprites/extract_sky_moves.py ROM.nds

Reads which effects each move plays from overlay 10 and copies the strips already cut into rip/sky/effects.
"""
import csv
import hashlib
import json
import re
import shutil
import struct
import sys
from pathlib import Path

import ndspy.rom

ROM_SHA1 = "5fa96ca8d8dd6405d6cd2bad73ed68bc73a9d152"
ROOT = Path(__file__).resolve().parents[2]
RIP = ROOT / "rip" / "sky"
OUT = ROOT / "assets" / "move-fx"
DEX = ROOT / "pokemon-core" / "src" / "commonMain" / "resources" / "dex"

MOVE_ANIMATION_INFO = 0xC5E4
EFFECT_ANIMATION_INFO = 0xFAAC
OWN_SPRITE_FILE = 3
USER_ACTIONS = {3: "shoot", 11: "charge"}


def plain(name):
    return re.sub(r"[^a-z0-9]", "", name.lower())


def attacking_moves():
    moves = {m[0]: m for m in json.loads((DEX / "moves.json").read_text(encoding="utf-8"))}
    learnsets = json.loads((DEX / "learnsets.json").read_text(encoding="utf-8"))
    used = {move for row in learnsets for move, _ in row[1]}
    return [moves[i] for i in sorted(used) if moves[i][4] != "STATUS"]


def table(path):
    with open(path, encoding="utf-8") as handle:
        return list(csv.DictReader(handle, delimiter="\t"))


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    data = Path(sys.argv[1]).read_bytes()
    if hashlib.sha1(data).hexdigest() != ROM_SHA1:
        sys.exit("Not the Explorers of Sky (USA) ROM (SHA-1 mismatch).")
    overlay = ndspy.rom.NintendoDSRom(data).loadArm9Overlays([10])[10].data

    sky = {}
    for row in table(RIP / "data" / "moves.tsv"):
        sky.setdefault(plain(row["name"]), int(row["index"]))
    strips = {(int(r["file"]), int(r["animation"])): r for r in table(RIP / "effects" / "effects.tsv")}

    shutil.rmtree(OUT, ignore_errors=True)
    OUT.mkdir(parents=True)
    used = {}
    rows = []
    for move in attacking_moves():
        index = sky.get(plain(move[2]))
        if index is None:
            continue
        effects = struct.unpack_from("<4H", overlay, MOVE_ANIMATION_INFO + 24 * index)
        action = USER_ACTIONS.get(overlay[MOVE_ANIMATION_INFO + 24 * index + 16], "attack")
        names = []
        for effect in effects:
            if not effect:
                continue
            kind, file, _, animation, _, _ = struct.unpack_from("<6i", overlay, EFFECT_ANIMATION_INFO + 28 * effect)
            if kind != OWN_SPRITE_FILE or (file, animation) not in strips:
                continue
            name = f"{file:03d}-{animation:02d}"
            used[name] = strips[(file, animation)]
            names.append(name)
        if names:
            rows.append(f"{move[0]}\t{action}\t{','.join(dict.fromkeys(names))}\n")

    lines = []
    for name, row in sorted(used.items()):
        shutil.copyfile(RIP / "effects" / f"fx-{name}.png", OUT / f"{name}.png")
        times = ",".join(str(max(1, round(int(t) * 1000 / 60))) for t in row["ticks"].split(","))
        lines.append(f"{name}\t{row['width']}\t{row['height']}\t{row['frames']}\t{times}\t{row['origin_x']}\t{row['origin_y']}\n")
    (OUT / "fx.tsv").write_text("".join(lines), encoding="utf-8")
    (OUT / "moves.tsv").write_text("".join(rows), encoding="utf-8")
    print(len(rows), "moves;", len(used), "effects")


if __name__ == "__main__":
    main()
