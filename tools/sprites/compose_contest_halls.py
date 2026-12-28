#!/usr/bin/env python3
import io
import struct
import sys
import urllib.request
from pathlib import Path

from PIL import Image

REV = '9103e529c2fbdd7add4a1ff3350c6c1f92112c42'
RAW = f'https://raw.githubusercontent.com/pret/pokeemerald/{REV}/'
HERE = Path(__file__).resolve().parent
OUT = HERE.parents[1] / 'assets' / 'scenes'
CACHE = HERE / 'cache-pret'
FX = HERE.parents[1] / 'assets' / 'contest-fx'
PANELS = {'row': (148, 0, 240, 40), 'row-mine': (148, 120, 240, 160), 'message': (0, 112, 148, 160)}
FLAVOURS = {'spicy': 'red', 'dry': 'blue', 'sweet': 'pink', 'bitter': 'green', 'sour': 'yellow'}
HALLS = ('Cool', 'Beauty', 'Cute', 'Smart', 'Tough')
WIDTH, HEIGHT = 15, 11
PRIMARY_COUNT = 512
PRIMARY_PALETTES = 6


def get(rel):
    path = CACHE / rel.replace('/', '__')
    if not path.exists():
        CACHE.mkdir(parents=True, exist_ok=True)
        path.write_bytes(urllib.request.urlopen(RAW + rel, timeout=60).read())
    return path.read_bytes()


def words(data):
    return struct.unpack(f'<{len(data) // 2}H', data)


class Tileset:
    def __init__(self, folder):
        self.tiles = Image.open(io.BytesIO(get(folder + 'tiles.png')))
        self.palettes = [[tuple(map(int, line.split())) for line in get(f'{folder}palettes/{i:02d}.pal').decode().split('\n')[3:19]] for i in range(13)]
        self.metatiles = words(get(folder + 'metatiles.bin'))

    def tile(self, number):
        across = self.tiles.width // 8
        x, y = number % across * 8, number // across * 8
        return self.tiles.crop((x, y, x + 8, y + 8))


def render(hall, primary, secondary):
    palettes = primary.palettes[:PRIMARY_PALETTES] + secondary.palettes[PRIMARY_PALETTES:]
    image = Image.new('RGB', (WIDTH * 16, HEIGHT * 16), palettes[0][0])
    blocks = words(get(f'data/layouts/ContestHall{hall}/map.bin'))
    for at, block in enumerate(blocks[:WIDTH * HEIGHT]):
        metatile = block & 0x3FF
        source, index = (primary, metatile) if metatile < PRIMARY_COUNT else (secondary, metatile - PRIMARY_COUNT)
        for i, entry in enumerate(source.metatiles[index * 8:index * 8 + 8]):
            number = entry & 0x3FF
            sheet, local = (primary, number) if number < PRIMARY_COUNT else (secondary, number - PRIMARY_COUNT)
            if (local // (sheet.tiles.width // 8) + 1) * 8 > sheet.tiles.height:
                continue
            tile = sheet.tile(local)
            if entry & 0x400:
                tile = tile.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
            if entry & 0x800:
                tile = tile.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
            palette = palettes[entry >> 12]
            left = at % WIDTH * 16 + i % 2 * 8
            top = at // WIDTH * 16 + i % 4 // 2 * 8
            for y in range(8):
                for x in range(8):
                    colour = tile.getpixel((x, y)) % 16
                    if colour:
                        image.putpixel((left + x, top + y), palette[colour])
    return image


def appeal_screen():
    sheet = Image.open(io.BytesIO(get('graphics/contest/interface.png')))
    colours = sheet.getpalette()
    entries = words(get('graphics/contest/interface.bin'))
    across = sheet.width // 8
    image = Image.new('RGBA', (256, len(entries) // 32 * 8), (0, 0, 0, 0))
    for at, entry in enumerate(entries):
        number = entry & 0x3FF
        if (number // across + 1) * 8 > sheet.height:
            continue
        tile = sheet.crop((number % across * 8, number // across * 8, number % across * 8 + 8, number // across * 8 + 8))
        if entry & 0x400:
            tile = tile.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        if entry & 0x800:
            tile = tile.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        for y in range(8):
            for x in range(8):
                colour = tile.getpixel((x, y)) % 16
                if colour:
                    index = (entry >> 12) * 16 + colour
                    image.putpixel((at % 32 * 8 + x, at // 32 * 8 + y), tuple(colours[index * 3:index * 3 + 3]) + (255,))
    for name, box in PANELS.items():
        image.crop(box).save(FX / f'{name}.png', optimize=True)


def laid(sheet, entries, across_map):
    colours = sheet.getpalette()
    across = sheet.width // 8
    image = Image.new('RGBA', (across_map * 8, len(entries) // across_map * 8), (0, 0, 0, 0))
    for at, entry in enumerate(entries):
        number = entry & 0x3FF
        if (number // across + 1) * 8 > sheet.height:
            continue
        tile = sheet.crop((number % across * 8, number // across * 8, number % across * 8 + 8, number // across * 8 + 8))
        if entry & 0x400:
            tile = tile.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        if entry & 0x800:
            tile = tile.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        for y in range(8):
            for x in range(8):
                colour = tile.getpixel((x, y)) % 16
                index = ((entry >> 12) * 16 + colour) % (len(colours) // 3)
                if colour:
                    image.putpixel((at % across_map * 8 + x, at // across_map * 8 + y), tuple(colours[index * 3:index * 3 + 3]) + (255,))
    return image


def picture(rel):
    return Image.open(io.BytesIO(get(rel)))


def blender():
    folder = 'graphics/berry_blender/'
    laid(picture(folder + 'outer.png'), words(get(folder + 'outer_map.bin')), 32).crop((0, 0, 240, 160)).save(FX / 'blender.png', optimize=True)
    centre = picture(folder + 'center.png')
    wheel = laid_bytes(centre, get(folder + 'center_map.bin'))
    wheel.crop(wheel.getbbox()).save(FX / 'blender-wheel.png', optimize=True)
    arrow = picture(folder + 'arrow.png').convert('RGBA')
    clear = arrow.getpixel((0, 0))
    frame = arrow.crop((0, 32, 32, 64))
    frame.putdata([(0, 0, 0, 0) if p == clear else p for p in frame.getdata()])
    frame.save(FX / 'blender-arrow.png', optimize=True)
    block = picture('graphics/pokeblock/pokeblock.png')
    for flavour, colour in FLAVOURS.items():
        rows = get(f'graphics/pokeblock/{colour}.pal').decode().split('\n')[3:19]
        shades = [tuple(map(int, row.split())) for row in rows]
        out = Image.new('RGBA', block.size, (0, 0, 0, 0))
        out.putdata([shades[p] + (255,) if p else (0, 0, 0, 0) for p in block.getdata()])
        out.crop(out.getbbox()).save(FX / f'pokeblock-{flavour}.png', optimize=True)


def kinds():
    for hall in HALLS:
        sheet = picture(f'graphics/types/contest_{hall.lower()}.png')
        colours = sheet.getpalette()
        out = Image.new('RGBA', sheet.size, (0, 0, 0, 0))
        out.putdata([tuple(colours[p * 3:p * 3 + 3]) + (255,) if p else (0, 0, 0, 0) for p in sheet.getdata()])
        out.save(FX / f'kind-{hall.lower()}.png', optimize=True)


def laid_bytes(sheet, numbers):
    colours = sheet.getpalette()
    across = sheet.width // 8
    side = int(len(numbers) ** 0.5)
    image = Image.new('RGBA', (side * 8, side * 8), (0, 0, 0, 0))
    for at, number in enumerate(numbers):
        if (number // across + 1) * 8 > sheet.height:
            continue
        for y in range(8):
            for x in range(8):
                colour = sheet.getpixel((number % across * 8 + x, number // across * 8 + y))
                if colour:
                    image.putpixel((at % side * 8 + x, at // side * 8 + y), tuple(colours[colour * 3:colour * 3 + 3]) + (255,))
    return image


def main():
    appeal_screen()
    blender()
    kinds()
    primary = Tileset('data/tilesets/primary/general/')
    secondary = Tileset('data/tilesets/secondary/contest/')
    for hall in HALLS:
        render(hall, primary, secondary).save(OUT / f'contest-{hall.lower()}.png', optimize=True)


if __name__ == '__main__':
    sys.exit(main())
