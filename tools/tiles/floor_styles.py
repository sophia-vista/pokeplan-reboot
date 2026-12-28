#!/usr/bin/env python3
import argparse
import csv
import json
import re
import struct
from collections import defaultdict
from pathlib import Path

import numpy
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TILES = ROOT / "assets" / "tiles"
OUT = ROOT / "world-core" / "src" / "commonMain" / "kotlin" / "app" / "pokeplan" / "world" / "floor" / "FloorTable.kt"
ROW = 28
MOST = 20
SHAPES = {0: "L", 1: "S", 3: "R", 4: "X", 6: "I", 7: "C", 8: "L", 9: "B", 10: "O", 11: "M", 12: "L", 13: "L", 14: "L", 15: "L"}
UNNAMED = re.compile(r"^(Boss|D)\d+$|Dummy|^Autopilot$|^Dojo|^Rescue$|^Test Dungeon$")
GENERAL = re.compile(r"^(Destiny Tower|Zero Isle.*|Purity Forest|Joyous Tower|Wish Cave|Western Cave|Silver Trench)$")
WHOLE = {
    "tiny-woods": "Tiny Woods", "thunderwave-cave": "Thunderwave Cave", "mt-steel": "Mt. Steel", "sky-tower": "Sky Tower",
    "mt-freeze": "Mt. Freeze", "wish-cave": "Wish Cave", "waterfall-cave": "Waterfall Cave", "temporal-tower": "Temporal Tower",
    "world-abyss": "World Abyss", "deep-dusk-forest-autumn": "Deep Dusk Forest",
}
SAME = {
    "lush-prairie": "ex-090", "apple-woods": "ex-005", "dusk-forest": "ex-033", "deep-dusk-forest": "ex-035", "drenched-bluff": "ex-002",
    "craggy-coast": "ex-006", "beach-cave": "ex-001", "brine-cave": "ex-039", "crystal-cave": "ex-022", "crystal-cave-deep": "ex-023",
    "crystal-crossing": "ex-024", "dark-hill": "ex-028", "dark-hill-deep": "ex-029", "deep-sealed-ruin": "ex-031", "concealed-ruins": "ex-050",
    "amp-plains": "ex-014",
}


def style(row):
    shape = SHAPES.get(row[0] & 15)
    rooms = struct.unpack("b", row[1:2])[0]
    if shape is None or row[18] or rooms <= 0:
        return None
    water = row[13] & 1
    return f"{shape}{rooms}.{row[5]}.{row[19]}" + ("d" if row[11] else "") + (f"p{row[12]}" if row[12] else "") + (f"w{row[21]}" if water else "")


def title(name):
    name = re.sub(r"(?<=[a-z])(?=[A-Z])", " ", name.removesuffix("Alt"))
    return re.sub(r"^Mt ", "Mt. ", name)


def rescue(root):
    data = root / "data" / "dungeon"

    def numbers(line):
        return bytes(int(n, 16) for n in re.findall(r"0x([0-9a-fA-F]{2})", line))

    rows = b""
    for line in (data / "main_data.inc").read_text().splitlines():
        if "#include" in line:
            rows += b"".join(numbers(l) for l in (data / line.split('"')[1]).read_text().splitlines() if ".byte" in l)
        elif ".byte" in line:
            rows += numbers(line)
    order = [l.split('"')[1].split("/")[0] for l in (data / "floor_id.inc").read_text().splitlines() if "#include" in l]
    for name in order:
        ids = [t["MainData"] for t in json.loads((data / name / "floor_id.json").read_text())["tables"]]
        yield title(name), [rows[ROW * i:ROW * i + ROW] for i in ids]


def explorers(root):
    data = (root / "files" / "BALANCE" / "mappa_s.bin").read_bytes()
    lists, layouts = struct.unpack_from("<2I", data, struct.unpack_from("<I", data, 4)[0])
    source = (root / "asm" / "main_rodata_0209CECC.s").read_text().split("\nDUNGEON_DATA_LIST:")[1]
    entries = bytes(int(n, 16) for n in re.findall(r"0x([0-9A-Fa-f]{2})", source)[:180 * 4])
    with open(ROOT / "rip" / "sky" / "data" / "dungeons.tsv", encoding="utf-8") as f:
        names = [r["name"] for r in csv.DictReader(f, delimiter="\t")]
    for i, name in enumerate(names[:180]):
        count, group, start, _ = entries[4 * i:4 * i + 4]
        if group >= 100:
            continue
        at = struct.unpack_from("<I", data, lists + 4 * group)[0]
        ids = [struct.unpack_from("<H", data, at + 18 * (start + f + 1))[0] for f in range(count)]
        yield name, [data[layouts + 32 * n:layouts + 32 * n + ROW] for n in ids]


def spread(floors):
    if len(floors) <= MOST:
        return floors
    return [floors[round(i * (len(floors) - 1) / (MOST - 1))] for i in range(MOST)]


def packed(floors):
    out = []
    for f in spread(floors):
        if out and out[-1][0] == f:
            out[-1][1] += 1
        else:
            out.append([f, 1])
    return " ".join(f if n == 1 else f"{f}*{n}" for f, n in out)


def look(sheet):
    image = numpy.asarray(Image.open(TILES / f"{sheet}.png").convert("RGB"), dtype=float)
    ground, wall = image[72:96, 0:24], image[0:72, 0:72]
    return numpy.concatenate([part.mean((0, 1)) for part in (ground, wall)] + [part.std((0, 1)) for part in (ground, wall)])


def table(dungeons, prefix, width):
    by_sheet, whole = defaultdict(list), {}
    for name, rows in dungeons:
        if UNNAMED.search(name):
            continue
        floors = [(r[2], style(r)) for r in rows]
        whole.setdefault(name, [s for _, s in floors if s])
        for sheet in {t for t, _ in floors}:
            mine = [s for t, s in floors if t == sheet and s]
            if mine:
                by_sheet[sheet].append((bool(GENERAL.match(name)), -len(mine) / len(floors), -len(mine), name, mine))
    sheets = sorted(p.stem for p in TILES.glob(f"{prefix}-*.png") if re.fullmatch(rf"{prefix}-\d+", p.stem))
    lines, found = {}, {}
    for sheet in sheets:
        choices = by_sheet.get(int(sheet[len(prefix) + 1:]))
        if choices:
            _, _, _, name, mine = min(choices)
            found[sheet] = (name, mine)
            lines[sheet] = (name, False, mine)
    looks = {s: look(s) for s in sheets}
    for sheet in sheets:
        if sheet not in found:
            near = min(found, key=lambda s: (float(numpy.abs(looks[s] - looks[sheet]).sum()), s))
            lines[sheet] = (found[near][0], True, found[near][1])
    return lines, whole


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--red", type=Path, required=True)
    p.add_argument("--sky", type=Path, required=True)
    args = p.parse_args()
    red, red_whole = table(list(rescue(args.red)), "rr", 2)
    sky, sky_whole = table(list(explorers(args.sky)), "ex", 3)
    lines = {**sky, **red}
    for sheet, name in WHOLE.items():
        lines[sheet] = (name, False, red_whole.get(name) or sky_whole[name])
    text = [f"{s}={t}" for s, t in SAME.items()] + [f"{s}|{'~' if near else ''}{name}|{packed(floors)}" for s, (name, near, floors) in sorted(lines.items())]
    body = "\n".join(text)
    OUT.write_text(f'package app.pokeplan.world.floor\n\ninternal const val FLOOR_TABLE = """\n{body}\n"""\n', encoding="utf-8")
    print(f"{len(lines)} places, {sum(1 for _, near, _ in lines.values() if near)} from the closest one, {len(body)} characters")


if __name__ == "__main__":
    main()
