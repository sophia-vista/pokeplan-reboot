#!/usr/bin/env python3
"""Red Rescue Team's trap animations, put together frame by frame the way the game draws them, as strips for the launcher.

    python3 -I tools/sprites/cut_rescue_effects.py <rom.gba> <pret/pmd-red checkout>

The trap table (`sTrapEffectTable`, `src/trap.c`) names an entry of `gUnknown_80B9CC4` (`src/effect_data.c`) for each trap; the entry gives the effect file
(`efobNNN`) and which of its animations plays. pret/pmd-red keeps each effect file as C (`src/data/effects/efobNNN.c`: the poses, each a list of hardware
sprites, and the animations, each a list of {frames, pose}) and its 8x8 tiles as `data/effects/efobNNN.png`. Colours come from the ROM: the effect file's own palette is loaded into sprite palette 14
(`sub_800561C`, colours 480 on), and a sprite either names its palette (attribute 1 bit 10 set, as `AddAxSprite` reads it) or takes the effect's
(`gUnknown_80B9CC4[entry].unk8`); palettes 0 to 12 are the dungeon's shared sprite palettes, the monster archive's `palet` file (as in
`cut_rescue_status.py`). The `.pal` files in pret/pmd-red are only the effect file's own palette, so they are not used. This script reads those, places every sprite as `AddAxSprite` (`src/sprite.c`) does (x = attribute 1's 9 bits - 256, y = attribute 0's 10 bits - 512, shape and size from the
GBA's table, flips from attribute 1, tile number from attribute 2, 1D tile mapping, the first sprite of a pose on top) and writes one strip per trap to
`assets/tiles/trap-<name>.png`, every frame the same size, with the effect's origin at `origin` in each frame. It writes `assets/tiles/trap-fx.tsv` (`TrapFxAssetsTest` holds `TrapFx` to it) and prints the TrapFx line (size, origin and
each frame's length in game frames) for `TownFloor.kt`.
"""
import hashlib
import re
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from cut_rescue_status import palettes  # noqa: E402

OUT = Path(__file__).resolve().parents[2] / "assets" / "tiles"
# strip name -> (trap table entry, effect file, animation, the entry's palette `unk8`)
TRAPS = {
    "spin": (390, 128, 0, 14),
    "gust": (389, 135, 1, 14),
    "slow": (320, 6, 0, 4),
    "poison": (392, 56, 2, 14),
}
ROM_SHA1 = "9f4cfc5b5f4859d17169a485462e977c7aac2b89"
# (shape, size) -> (width, height), the GBA's sprite sizes
SIZES = {
    (0, 0): (8, 8), (0, 1): (16, 16), (0, 2): (32, 32), (0, 3): (64, 64),
    (1, 0): (16, 8), (1, 1): (32, 8), (1, 2): (32, 16), (1, 3): (64, 32),
    (2, 0): (8, 16), (2, 1): (8, 32), (2, 2): (16, 32), (2, 3): (32, 64),
}


def parse(source):
    arrays = {}
    for m in re.finditer(r"const (ax_pose|ax_anim) (gUnknown_\w+)\[\] = \{(.*?)\n\};", source, re.S):
        kind, name, body = m.groups()
        rows = [[int(v) for v in re.findall(r"-?\d+", row)] for row in re.findall(r"\{([^{}]*(?:\{[^{}]*\}[^{}]*)*)\}", body)]
        arrays[name] = (kind, rows)
    tables = {}
    for m in re.finditer(r"const ax_(?:pose|anim) \*const (?:\*const )?(gUnknown_\w+)\[\] = \{(.*?)\};", source, re.S):
        tables[m.group(1)] = re.findall(r"gUnknown_\w+|NULL", m.group(2))
    header = re.search(r"const EfoFileData gUnknown_\w+ = \{\s*(gUnknown_\w+),\s*(gUnknown_\w+),", source)
    return arrays, tables, header.group(1), header.group(2)


def own_palette(rom, source):
    address = int(re.search(r"RGB_Struct gUnknown_(\w+)\[\] = INCBIN_U8", source).group(1), 16) & 0x1FFFFFF
    return [tuple(rom[address + 4 * i:address + 4 * i + 3]) for i in range(16)]


def sprites(pose_rows):
    out = []
    for row in pose_rows:
        _sprite, unk0, _unk1, f1, f2, f3 = row
        if unk0 == 255:
            break
        named = (f3 >> 12) if f2 & 0x400 else None
        y = (f1 & 0x3FF) - 0x200
        x = (f2 & 0x1FF) - 0x100
        w, h = SIZES[((f1 >> 14) & 3, (f2 >> 14) & 3)]
        out.append((x, y, w, h, bool(f2 & 0x1000), bool(f2 & 0x2000), f3 & 0x3FF, named))
    return out


def draw(tiles, banks, default, parts, canvas, ox, oy):
    for x, y, w, h, hflip, vflip, tile, named in reversed(parts):
        colours = banks[default if named is None else named]
        piece = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for t in range((w // 8) * (h // 8)):
            n = tile + t
            if (n + 1) * 8 > tiles.height:
                continue
            block = tiles.crop((0, n * 8, 8, n * 8 + 8))
            rgba = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
            for py in range(8):
                for px in range(8):
                    i = block.getpixel((px, py)) & 15
                    if i:
                        rgba.putpixel((px, py), colours[i] + (255,))
            piece.paste(rgba, ((t % (w // 8)) * 8, (t // (w // 8)) * 8))
        if hflip:
            piece = piece.transpose(Image.FLIP_LEFT_RIGHT)
        if vflip:
            piece = piece.transpose(Image.FLIP_TOP_BOTTOM)
        canvas.alpha_composite(piece, (ox + x, oy + y))


def main(rom_path, repo):
    rom = Path(rom_path).read_bytes()
    if hashlib.sha1(rom).hexdigest() != ROM_SHA1:
        sys.exit("not the Red Rescue Team (USA) ROM pret/pmd-red builds")
    shared = palettes(rom)
    repo = Path(repo)
    rows = []
    for name, (entry, effect, anim, bank) in TRAPS.items():
        stem = f"efob{effect:03d}"
        source = (repo / "src" / "data" / "effects" / f"{stem}.c").read_text()
        arrays, tables, poses_table, anims_table = parse(source)
        tiles = Image.open(repo / "data" / "effects" / f"{stem}.png")
        banks = dict(enumerate(shared)) | {14: own_palette(rom, source)}
        pose_names = tables[poses_table]
        steps = arrays[tables[tables[anims_table][anim]][0]][1]
        frames = []
        for frames_long, _flags, pose, *_ in steps:
            if frames_long == 0:
                break
            frames.append((frames_long, sprites(arrays[pose_names[pose]][1]) if pose >= 0 and pose_names[pose] != "NULL" else []))
        boxes = [(x, y, x + w, y + h) for _, parts in frames for x, y, w, h, *_ in parts]
        left = min(b[0] for b in boxes); top = min(b[1] for b in boxes)
        right = max(b[2] for b in boxes); bottom = max(b[3] for b in boxes)
        width, height = right - left, bottom - top
        strip = Image.new("RGBA", (width * len(frames), height), (0, 0, 0, 0))
        for i, (_, parts) in enumerate(frames):
            canvas = Image.new("RGBA", (width, height), (0, 0, 0, 0))
            draw(tiles, banks, bank, parts, canvas, -left, -top)
            strip.paste(canvas, (i * width, 0))
        strip.save(OUT / f"trap-{name}.png", optimize=True)
        sound = int(re.search(rf"\[{entry}\] = \{{[^}}]*\.unk10 = (-?\d+)", (repo / "src" / "effect_data.c").read_text()).group(1))
        rows.append(f"{name}\t{effect}\t{anim}\t{len(frames)}\t{width}\t{height}\t{-left}\t{-top}\t{','.join(str(f) for f, _ in frames)}\t{sound}")
        ticks = ", ".join(str(f) for f, _ in frames)
        print(f'{name.upper()}("trap-{name}", {width}, {height}, {-left}, {-top}, listOf({ticks})),  // entry {entry}, {stem} animation {anim}')

    (OUT / "trap-fx.tsv").write_text("trap\tfile\tanimation\tframes\twidth\theight\torigin_x\torigin_y\tticks\tsound\n" + "\n".join(rows) + "\n", encoding="utf-8")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
