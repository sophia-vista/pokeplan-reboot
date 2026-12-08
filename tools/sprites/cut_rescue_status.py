#!/usr/bin/env python3
"""The Red Rescue Team status graphics the launcher shows, cut into horizontal strips with the game's own palettes.

    python3 -I tools/sprites/cut_rescue_status.py <rom.gba> <pret/pmd-red checkout>

The dungeon (pret/pmd-red `src/dungeon_pokemon_sprites.c`) keeps each status graphic as frames stacked in `graphics/status/<name>.png` (16 colours, index 0
clear) and draws it with one of the 13 sprite palettes of the monster archive's `palet` file (`sStatusSpritesInfo`: `palIndex`). The file is found in the ROM
by its name in the archive's table. Writes `assets/status/rr-<name>.png` (frames side by side, true colours, clear background).

Poisoned is `STATUS_GFX_POISONED` with palette 11 (white) and Badly poisoned the same frames with palette 7 (purple); the launcher shows the purple one.
"""
import hashlib
import re
import struct
import sys
from pathlib import Path

from PIL import Image

ROM_SHA1 = "9f4cfc5b5f4859d17169a485462e977c7aac2b89"
OUT = Path(__file__).resolve().parents[2] / "assets" / "status"
# strip name -> (graphic, palette bank, frame size)
STRIPS = {"poison": ("poisoned", 7, 16)}


def palettes(data):
    for m in re.finditer(rb"palet\x00", data):
        k = data.find(struct.pack("<I", 0x08000000 + m.start()))
        if k < 0:
            continue
        ptr = struct.unpack_from("<I", data, k + 4)[0]
        if not 0x08000000 <= ptr < 0x0A000000:
            continue
        raw = data[ptr & 0x1FFFFFF:][:4 * 16 * 13]
        if len(raw) == 4 * 16 * 13 and raw[3] == 0x80:
            return [[tuple(raw[4 * (p * 16 + i):4 * (p * 16 + i) + 3]) for i in range(16)] for p in range(13)]
    sys.exit("palet file not found")


def main():
    data = Path(sys.argv[1]).read_bytes()
    if hashlib.sha1(data).hexdigest() != ROM_SHA1:
        sys.exit("Not the Red Rescue Team (USA) ROM (SHA-1 mismatch).")
    pals = palettes(data)
    for name, (graphic, bank, size) in STRIPS.items():
        src = Image.open(Path(sys.argv[2]) / "graphics" / "status" / f"{graphic}.png")
        idx = src.load()
        frames = src.height // size
        strip = Image.new("RGBA", (size * frames, size), (0, 0, 0, 0))
        px = strip.load()
        for f in range(frames):
            for y in range(size):
                for x in range(size):
                    v = idx[x, f * size + y]
                    if v:
                        px[f * size + x, y] = pals[bank][v] + (255,)
        strip.save(OUT / f"rr-{name}.png", optimize=True)
        print(name, frames, "frames")


if __name__ == "__main__":
    main()
