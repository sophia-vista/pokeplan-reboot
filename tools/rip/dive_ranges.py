#!/usr/bin/env python3
"""Writes how far each attacking move reaches in Guild Expedition, from the Explorers of Sky tables in rip/sky.

    python3 -I tools/rip/dive_ranges.py
"""
import csv
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SKY = ROOT / "rip" / "sky" / "data" / "moves.tsv"
DEX = ROOT / "pokemon-core" / "src" / "commonMain" / "resources" / "dex" / "moves.json"
OUT = ROOT / "world-core" / "src" / "commonMain" / "kotlin" / "app" / "pokeplan" / "world" / "DiveRangeTable.kt"
RANGES = {
    2: "AROUND", 3: "CORNER", 9: "FRONT", 11: "FRONT", 12: "AROUND", 13: "NEAR", 14: "LINE", 15: "ROOM", 17: "ROOM", 18: "ROOM",
    20: "FRONT", 25: "FRONT", 28: "CORNER", 30: "FRONT", 31: "CORNER",
}
RENAMED = {"visegrip": "vicegrip", "highjumpkick": "hijumpkick", "feintattack": "faintattack", "smellingsalts": "smellingsalt"}
LATER = {
    "sludge-wave": "AROUND", "bulldoze": "AROUND", "snarl": "AROUND", "disarming-voice": "AROUND", "petal-blizzard": "ROOM", "incinerate": "FRONT",
}
ORDER = ["FRONT", "CORNER", "NEAR", "LINE", "AROUND", "ROOM"]


def plain(name):
    return re.sub(r"[^a-z0-9]", "", name.lower())


def table():
    sky = {}
    with open(SKY, encoding="utf-8") as handle:
        for row in csv.DictReader(handle, delimiter="\t"):
            sky.setdefault(plain(row["name"]), RANGES.get(int(row["range_check_text"])))
    found = {name: [] for name in ORDER}
    for move in json.loads(DEX.read_text(encoding="utf-8")):
        if move[4] == "STATUS":
            continue
        name = plain(move[2])
        reach = LATER.get(move[1]) or sky.get(RENAMED.get(name, name))
        if reach:
            found[reach].append(move[0])
    return found


def main():
    lines = "\n".join(f"{name} {' '.join(map(str, ids))}" for name, ids in table().items())
    OUT.write_text(f'package app.pokeplan.world\n\ninternal const val DIVE_RANGE_TABLE = """\n{lines}\n"""\n', encoding="utf-8")


if __name__ == "__main__":
    main()
