#!/usr/bin/env python3
"""Writes the game's own walkable-ground data for ground maps (REP-146, launcher town maps).

Each Mystery Dungeon ground map (BMA file) carries a collision layer: one value per 8 px tile, 0 free, 1 blocked.
fetch_rescue_maps.py unpacks that field and drops it; this script keeps it. Output: assets/rescue-maps/collision/<ID>.txt,
one line per tile row, '.' free and '#' blocked, plus the tile size on the first line ("# 120 90").

Source: pret/pmd-red at the pin in fetch_rescue_maps.py (no ROM). The BMA files are read with SkyTemple's parser,
which reads the games' shared BMA layout: pip install skytemple-files "pillow<11".

    python3 tools/sprites/extract_map_collision.py POKEMON_SQUARE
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


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("ids", nargs="*", default=DEFAULT, help="MAP_FILE_ID names (default: %s)" % " ".join(DEFAULT))
    args = parser.parse_args()
    from skytemple_files.graphics.bma.handler import BmaHandler

    table = rescue.parse_table(rescue.fetch("src/map_files_table.c").decode("utf-8"))
    OUT.mkdir(parents=True, exist_ok=True)
    for ident in args.ids:
        if ident not in table or not table[ident][2]:
            sys.exit(f"{ident}: no BMA file in map_files_table.c")
        bma = BmaHandler.deserialize(rescue.fetch(f"data/map_bg/{table[ident][2]}.bma"))
        w, h = bma.map_width_camera, bma.map_height_camera
        values = list(bma.collision)
        if len(values) != w * h:
            sys.exit(f"{ident}: {len(values)} collision values for a {w} x {h} map")
        lines = ["".join("#" if values[y * w + x] else "." for x in range(w)) for y in range(h)]
        (OUT / f"{ident}.txt").write_text(f"# {w} {h}\n" + "\n".join(lines) + "\n", encoding="utf-8")
        print(ident, w, h, f"{sum(map(bool, values)) * 100 // len(values)}% blocked")


if __name__ == "__main__":
    main()
