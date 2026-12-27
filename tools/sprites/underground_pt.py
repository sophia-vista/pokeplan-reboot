import struct
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "assets" / "underground"
COMMIT = "bb72491f3c181e8467a0361de350b61e82875b36"


def screen(tiles, layout):
    sheet = Image.open(tiles)
    data = layout.read_bytes()
    start = data.find(b"NRCS")
    width, height = struct.unpack_from("<HH", data, start + 8)
    size = struct.unpack_from("<I", data, start + 16)[0]
    colors = sheet.getpalette()
    out = Image.new("RGBA", (width, height))
    across = sheet.width // 8
    for cell, (entry,) in enumerate(struct.iter_unpack("<H", data[start + 20 : start + 20 + size])):
        tile = entry & 1023
        x, y = tile % across * 8, tile // across * 8
        if y + 8 > sheet.height:
            continue
        piece = sheet.crop((x, y, x + 8, y + 8))
        if entry & 1024:
            piece = piece.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        if entry & 2048:
            piece = piece.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        for py in range(8):
            for px in range(8):
                index = piece.getpixel((px, py)) % 16
                if index:
                    at = ((entry >> 12) * 16 + index) * 3
                    out.putpixel((cell % (width // 8) * 8 + px, cell // (width // 8) * 8 + py), tuple(colors[at : at + 3]) + (255,))
    return out


def main(clone):
    mining = Path(clone) / "res" / "graphics" / "mining"
    frame = screen(mining / "interface" / "interface_tiles.png", mining / "interface" / "interface.NSCR")
    frame.crop((216, 56, 252, 104)).save(OUT / "button_hammer.png", optimize=True)
    frame.crop((216, 128, 252, 176)).save(OUT / "button_pick.png", optimize=True)
    frame.crop((212, 0, 256, 44)).save(OUT / "cracks.png", optimize=True)
    frame.crop((64, 64, 128, 128)).save(OUT / "stone_floor.png", optimize=True)
    effects = Image.open(mining / "animations" / "animations.png")
    spark = effects.crop((0, 296, 16, 344)).convert("RGBA")
    key = spark.getpixel((0, 0))
    spark.putdata([(0, 0, 0, 0) if pixel == key else pixel for pixel in spark.getdata()])
    spark.save(OUT / "sparkle.png", optimize=True)


if __name__ == "__main__":
    main(sys.argv[1])
