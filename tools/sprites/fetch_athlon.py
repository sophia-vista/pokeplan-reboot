#!/usr/bin/env python3
import struct
import urllib.request
from pathlib import Path

from PIL import Image

REV = "8b64f1e27998b3fd16611f1b8a2c31e0fc5796fa"
RAW = f"https://raw.githubusercontent.com/pret/pokeheartgold/{REV}/files/a/"
HERE = Path(__file__).resolve().parent
OUT = HERE.parents[1] / "assets" / "athlon"
CACHE = HERE / "cache-pret"

COURTS = {
    "hurdle": ("1/7/8", 2),
    "relay": ("1/7/8", 7),
    "lamp": ("1/6/8", 13),
    "smash": ("2/3/2", 2),
    "snow": ("2/1/7", 2),
}


def get(rel):
    path = CACHE / ("athlon__" + rel.replace("/", "_"))
    if not path.exists():
        CACHE.mkdir(parents=True, exist_ok=True)
        path.write_bytes(urllib.request.urlopen(urllib.request.Request(RAW + rel), timeout=60).read())
    return path.read_bytes()


def unlz(d):
    if len(d) < 4 or d[0] not in (0x10, 0x11): return d
    size = int.from_bytes(d[1:4], 'little')
    if not 16 <= size <= 2_000_000: return d
    out = bytearray(); i = 4; kind = d[0]
    try:
        while len(out) < size:
            flags = d[i]; i += 1
            for b in range(8):
                if len(out) >= size: break
                if flags & (0x80 >> b):
                    if kind == 0x10:
                        n = (d[i] >> 4) + 3; disp = ((d[i] & 15) << 8 | d[i+1]) + 1; i += 2
                    else:
                        t = d[i] >> 4
                        if t == 0:
                            n = ((d[i] & 15) << 4 | d[i+1] >> 4) + 0x11; disp = ((d[i+1] & 15) << 8 | d[i+2]) + 1; i += 3
                        elif t == 1:
                            n = ((d[i] & 15) << 12 | d[i+1] << 4 | d[i+2] >> 4) + 0x111; disp = ((d[i+2] & 15) << 8 | d[i+3]) + 1; i += 4
                        else:
                            n = t + 1; disp = ((d[i] & 15) << 8 | d[i+1]) + 1; i += 2
                    for _ in range(n): out.append(out[-disp])
                else:
                    out.append(d[i]); i += 1
        return bytes(out[:size])
    except IndexError:
        return d


def narc(data):
    table = 16
    count = struct.unpack_from("<H", data, table + 8)[0]
    spans = [struct.unpack_from("<II", data, table + 12 + 8 * i) for i in range(count)]
    names = table + struct.unpack_from("<I", data, table + 4)[0]
    base = names + struct.unpack_from("<I", data, names + 4)[0] + 8
    return [unlz(data[base + a:base + b]) for a, b in spans]


def palette(data):
    size = struct.unpack_from("<I", data, 0x20)[0]
    start = 0x18 + struct.unpack_from("<I", data, 0x24)[0]
    raw = data[start:start + size]
    return [((c & 31) << 3, (c >> 5 & 31) << 3, (c >> 10 & 31) << 3) for (c,) in struct.iter_unpack("<H", raw[:len(raw) // 2 * 2])]


def tiles(data):
    depth = struct.unpack_from("<I", data, 0x1C)[0]
    size = struct.unpack_from("<I", data, 0x28)[0]
    start = 0x18 + struct.unpack_from("<I", data, 0x2C)[0]
    raw = data[start:start + size]
    if depth == 3:
        raw = bytes(n for b in raw for n in (b & 15, b >> 4))
    return depth == 3, [raw[i:i + 64] for i in range(0, len(raw) // 64 * 64, 64)]


def screen(layout, graphic, colours):
    width, height = struct.unpack_from("<HH", layout, 0x18)
    size = struct.unpack_from("<I", layout, 0x20)[0]
    entries = [e for (e,) in struct.iter_unpack("<H", layout[0x24:0x24 + size // 2 * 2])]
    small, cells = tiles(graphic)
    image = Image.new("RGB", (width, height), colours[0])
    pixels = image.load()
    for i, entry in enumerate(entries):
        if width > 256:
            block, at = divmod(i, 1024)
            tx = block % (width // 256) * 32 + at % 32
            ty = block // (width // 256) * 32 + at // 32
        else:
            tx, ty = i % (width // 8), i // (width // 8)
        cell = entry & 1023
        if cell >= len(cells) or ty * 8 >= height:
            continue
        base = (entry >> 12) * 16 if small else 0
        for y in range(8):
            for x in range(8):
                value = cells[cell][(7 - y if entry & 0x800 else y) * 8 + (7 - x if entry & 0x400 else x)]
                if value and base + value < len(colours):
                    pixels[tx * 8 + x, ty * 8 + y] = colours[base + value]
    return image


def court(archive, index):
    members = narc(get(archive))
    graphic = next(m for m in members if m[:4] == b"RGCN")
    colours = next(m for m in members if m[:4] == b"RLCN")
    for member in members[:index]:
        if member[:4] == b"RGCN":
            graphic = member
        elif member[:4] == b"RLCN" and member[0x10:0x14] == b"TTLP":
            colours = member
    image = screen(members[index], graphic, palette(colours))
    return image.crop((0, 0, image.width, 192))


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (archive, index) in COURTS.items():
        court(archive, index).save(OUT / f"{name}.png", optimize=True)


if __name__ == "__main__":
    main()
