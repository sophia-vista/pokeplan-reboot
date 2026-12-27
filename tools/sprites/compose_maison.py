#!/usr/bin/env python3
import array
import json
import os
import re
import sys

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'assets/maison')
if len(sys.argv) < 2:
    sys.exit('usage: compose_maison.py <checkout of pret/pokeemerald>')
CHECKOUT = os.path.realpath(sys.argv[1])
PEOPLE = ('youngster', 'beauty', 'black_belt', 'gentleman', 'lass', 'man_1', 'hiker', 'expert_m', 'woman_1')
BACK_FRAME = 1
ROOMS = {
    'room_singles': ('BattleTowerBattleRoom', 0, 0),
    'room_doubles': ('BattlePalaceBattleRoom', 0, 0),
    'room_triples': ('BattleArenaBattleRoom', 0, 8),
    'room_rotation': ('BattleFactoryBattleRoom', 0, 0),
}
ROOM = (160, 144)
LOBBY_BOX = (20, 0, 380, 160)
BANNER_BOX = (60, 0, 260, 104)


def inside(*parts):
    full = os.path.realpath(os.path.join(CHECKOUT, *parts))
    if not full.startswith(CHECKOUT + os.sep):
        sys.exit(f'{parts} leaves the checkout')
    return full


def snake(name):
    return re.sub(r'(?<=[a-z0-9])(?=[A-Z])', '_', name).lower()


def read(path):
    with open(path, 'rb') as f:
        return f.read()


def tileset(kind, name):
    folder = ('data/tilesets', kind, snake(name))
    sheet = Image.open(inside(*folder, 'tiles.png'))
    wide = sheet.width // 8
    tiles = [sheet.crop(((i % wide) * 8, (i // wide) * 8, (i % wide) * 8 + 8, (i // wide) * 8 + 8)) for i in range(wide * (sheet.height // 8))]
    palettes = []
    for p in range(16):
        lines = read(inside(*folder, 'palettes', f'{p:02d}.pal')).decode().split('\n')[3:19]
        palettes.append([tuple(map(int, line.split())) for line in lines])
    metatiles = array.array('H', read(inside(*folder, 'metatiles.bin')))
    return tiles, palettes, metatiles


def render(layout):
    layouts = json.loads(read(inside('data/layouts/layouts.json')))['layouts']
    found = next(x for x in layouts if x.get('name') == f'BattleFrontier_{layout}_Layout')
    primary = tileset('primary', found['primary_tileset'][9:])
    secondary = tileset('secondary', found['secondary_tileset'][9:])
    blocks = array.array('H', read(inside(found['blockdata_filepath'])))
    width, height = found['width'], found['height']
    image = Image.new('RGBA', (width * 16, height * 16), (0, 0, 0, 255))
    cache = {}

    def tile(value):
        if value not in cache:
            number, palette = value & 0x3FF, value >> 12
            if number < 512:
                source = primary[0][number]
            else:
                source = secondary[0][number - 512] if number - 512 < len(secondary[0]) else primary[0][0]
            colours = primary[1][palette] if palette < 6 else secondary[1][palette]
            out = Image.new('RGBA', (8, 8))
            out.putdata([(0, 0, 0, 0) if (c & 15) == 0 else colours[c & 15] + (255,) for c in source.getdata()])
            if value & 0x400:
                out = out.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
            if value & 0x800:
                out = out.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
            cache[value] = out
        return cache[value]

    for i, block in enumerate(blocks[:width * height]):
        meta = block & 0x3FF
        source, number = (primary, meta) if meta < 512 else (secondary, meta - 512)
        x, y = (i % width) * 16, (i // width) * 16
        for k, value in enumerate(source[2][number * 8:number * 8 + 8]):
            image.alpha_composite(tile(value), (x + (k % 2) * 8, y + ((k // 2) % 2) * 8))
    return image


def person(name):
    sheet = Image.open(inside('graphics/object_events/pics/people', f'{name}.png'))
    frame = sheet.crop((BACK_FRAME * 16, 0, BACK_FRAME * 16 + 16, 32))
    out = frame.convert('RGBA')
    out.putdata([(0, 0, 0, 0) if index == 0 else colour for index, colour in zip(frame.getdata(), out.getdata())])
    return out


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, (layout, dx, dy) in ROOMS.items():
        image = render(layout)
        cx, cy = image.width // 2 + dx, image.height // 2 + dy
        image.crop((cx - ROOM[0] // 2, cy - ROOM[1] // 2, cx + ROOM[0] // 2, cy + ROOM[1] // 2)).save(os.path.join(OUT, f'{name}.png'), optimize=True)
    render('BattleTowerLobby').crop(LOBBY_BOX).save(os.path.join(OUT, 'lobby.png'), optimize=True)
    render('BattleDomeBattleRoom').crop(BANNER_BOX).save(os.path.join(OUT, 'banner.png'), optimize=True)
    for name in PEOPLE:
        person(name).save(os.path.join(OUT, f'person_{name}.png'), optimize=True)


if __name__ == '__main__':
    main()
