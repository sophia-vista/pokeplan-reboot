#!/usr/bin/env python3
"""Writes the game's own walkable-ground data for ground maps (REP-146, launcher town maps).

Each Mystery Dungeon ground map (BMA file) carries a collision layer: one value per 8 px tile, 0 free, 1 blocked.
fetch_rescue_maps.py unpacks that field and drops it; this script keeps it. Output: assets/rescue-maps/collision/<ID>.txt,
one line per tile row, '.' free and '#' blocked, plus the tile size on the first line ("# 120 90").

Source: pret/pmd-red at the pin in fetch_rescue_maps.py (no ROM). The BMA files are read with SkyTemple's parser,
which reads the games' shared BMA layout: pip install skytemple-files "pillow<11".

    python3 tools/sprites/extract_map_collision.py POKEMON_SQUARE

Explorers of Sky towns (owner's ROM, SHA-1 as in extract_sky_maps.py; also needs: pip install ndspy) go to
assets/sky-maps/collision/<NAME>.txt:

    python3 tools/sprites/extract_map_collision.py --sky "Pokemon Mystery Dungeon - Explorers of Sky (USA).nds"

T00P02 (Treasure Town, east) is left out on purpose: the game gives it no collision (7 of 5292 tiles blocked), so nothing
could be derived from it. T00P03 has no collision layer at all.
"""
import argparse
import importlib.util
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("fetch_rescue_maps", HERE / "fetch_rescue_maps.py")
rescue = importlib.util.module_from_spec(spec)
spec.loader.exec_module(rescue)

OUT = rescue.OUT / "collision"
DEFAULT = ["POKEMON_SQUARE"]
SKY_OUT = rescue.OUT.parent / "sky-maps" / "collision"
SKY_DEFAULT = ["T00P01", "T01P01A", "T01P02A"]
SKY_ROM_SHA1 = "5fa96ca8d8dd6405d6cd2bad73ed68bc73a9d152"


def write(out, ident, bma):
    w, h = bma.map_width_camera, bma.map_height_camera
    values = list(bma.collision or [])
    if len(values) != w * h:
        sys.exit(f"{ident}: {len(values)} collision values for a {w} x {h} map")
    lines = ["".join("#" if values[y * w + x] else "." for x in range(w)) for y in range(h)]
    out.mkdir(parents=True, exist_ok=True)
    (out / f"{ident}.txt").write_text(f"# {w} {h}\n" + "\n".join(lines) + "\n", encoding="utf-8")
    print(ident, w, h, f"{sum(map(bool, values)) * 100 // len(values)}% blocked")


def sky(rom_path, ids):
    import hashlib

    import ndspy.rom
    from skytemple_files.common.types.file_types import FileType

    data = Path(rom_path).read_bytes()
    if hashlib.sha1(data).hexdigest() != SKY_ROM_SHA1:
        sys.exit("Not the Explorers of Sky (USA) ROM (SHA-1 mismatch).")
    rom = ndspy.rom.NintendoDSRom(data)
    for ident in ids:
        write(SKY_OUT, ident, FileType.BMA.deserialize(rom.getFileByName("MAP_BG/" + ident.lower() + ".bma")))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("ids", nargs="*", help="MAP_FILE_ID names (Rescue Team, default %s) or, with --sky, map names (default %s)" % (" ".join(DEFAULT), " ".join(SKY_DEFAULT)))
    parser.add_argument("--sky", metavar="ROM", help="read the Explorers of Sky towns from this ROM instead")
    args = parser.parse_args()
    if args.sky:
        return sky(args.sky, args.ids or SKY_DEFAULT)
    from skytemple_files.graphics.bma.handler import BmaHandler

    table = rescue.parse_table(rescue.fetch("src/map_files_table.c").decode("utf-8"))
    for ident in args.ids or DEFAULT:
        if ident not in table or not table[ident][2]:
            sys.exit(f"{ident}: no BMA file in map_files_table.c")
        write(OUT, ident, BmaHandler.deserialize(rescue.fetch(f"data/map_bg/{table[ident][2]}.bma")))


if __name__ == "__main__":
    main()
