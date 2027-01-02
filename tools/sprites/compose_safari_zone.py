#!/usr/bin/env python3
import io
import os
import random
import struct
import sys
import urllib.request

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'assets/safari')
COMMIT = 'ce6406d8c2eaf46d543c8a2606de0c3cb1951982'
BASE = f'https://raw.githubusercontent.com/pret/pokefirered/{COMMIT}/'
CHECKOUT = sys.argv[1] if len(sys.argv) > 1 else None
CELL = 16
WIDTH, HEIGHT = 23, 36
CENTER_WIDTH, CENTER_HEIGHT = 51, 36
PRIMARY = 640
TOPS = (3, 11, 19, 27)
LEFTS = (1, 13)
HOME_W, HOME_H = 9, 6
LAWN = (8, 9, 16, 17, 1, 1)
TALL, SHRUB, FLOWER = 13, 5, 4
SAND, FENCE, MAP_SIGN = 220, 230, 2
BOULDERS = (167, 175, 183)
SEED = 3
EMERALD = 'https://raw.githubusercontent.com/pret/pokeemerald/9103e529c2fbdd7add4a1ff3350c6c1f92112c42/'
THINGS = (
    'pretty_flowers', 'red_plant', 'big_plant', 'tropical_plant', 'sand_ornament', 'colorful_plant', 'blue_tent', 'red_tent', 'gorgeous_plant', 'glass_ornament',
    'tire', 'slide', 'wailmer_doll', 'snorlax_doll',
)
EMOTES = {'alert': 2, 'smile': 11, 'wonder': 14}
ANIMATIONS = {'water': ('water_current_landwatersedge', 8, 416, 48), 'flower': ('flower', 5, 508, 4)}
WATER = ((290, 291, 292), (298, 299, 300), (306, 307, 308))


def get(path):
    if CHECKOUT:
        with open(os.path.join(CHECKOUT, path), 'rb') as f:
            return f.read()
    with urllib.request.urlopen(BASE + path, timeout=60) as r:
        return r.read()


def sheet(path):
    return Image.open(io.BytesIO(get(path)))


def cells(image):
    pixels, across = image.tobytes(), image.width
    return [
        [[pixels[(ty * 8 + y) * across + tx * 8 + x] & 15 for x in range(8)] for y in range(8)]
        for ty in range(image.height // 8) for tx in range(across // 8)
    ]


def tileset(folder):
    base = f'data/tilesets/{folder}/'
    tiles = cells(sheet(base + 'tiles.png'))
    palettes = []
    for i in range(16):
        lines = get(f'{base}palettes/{i:02d}.pal').decode().splitlines()[3:19]
        palettes.append([tuple(map(int, line.split())) for line in lines])
    raw = get(base + 'metatiles.bin')
    return tiles, palettes, [struct.unpack('<8H', raw[i:i + 16]) for i in range(0, len(raw), 16)]


class Metatiles:
    def __init__(self):
        self.near, first, self.near_blocks = tileset('primary/general')
        self.far, second, self.far_blocks = tileset('secondary/fuchsia_city')
        self.palettes = first[:7] + second[7:13]
        self.drawn = {}
        self.moving = {
            name: [cells(sheet(f'data/tilesets/primary/general/anim/{folder}/{i}.png')) for i in range(count)]
            for name, (folder, count, _, _) in ANIMATIONS.items()
        }

    def uses(self, number, name):
        _, _, first, size = ANIMATIONS[name]
        block = self.near_blocks[number] if number < PRIMARY else self.far_blocks[number - PRIMARY]
        return any(first <= entry & 1023 < first + size for entry in block)

    def draw(self, number, animation=None, frame=0):
        key = number, animation, frame
        if key in self.drawn:
            return self.drawn[key]
        block = self.near_blocks[number] if number < PRIMARY else self.far_blocks[number - PRIMARY]
        image = Image.new('RGB', (CELL, CELL), self.palettes[0][0])
        px = image.load()
        for k, entry in enumerate(block):
            t = entry & 1023
            tile = self.near[t] if t < PRIMARY else self.far[t - PRIMARY]
            if animation:
                _, _, first, size = ANIMATIONS[animation]
                if first <= t < first + size:
                    tile = self.moving[animation][frame][t - first]
            palette = self.palettes[entry >> 12]
            for y in range(8):
                for x in range(8):
                    colour = tile[7 - y if entry & 2048 else y][7 - x if entry & 1024 else x]
                    if colour:
                        px[(k % 2) * 8 + x, (k % 4 // 2) * 8 + y] = palette[colour]
        self.drawn[key] = image
        return image


class Grid:
    def __init__(self, width, height, rng):
        self.width, self.height = width, height
        self.cells = [[rng.choice(LAWN) for _ in range(width)] for _ in range(height)]

    def put(self, x, y, number):
        if 0 <= x < self.width and 0 <= y < self.height:
            self.cells[y][x] = number

    def rows(self, x, y, rows):
        for j, row in enumerate(rows):
            for i, number in enumerate(row):
                self.put(x + i, y + j, number)

    def each(self, spots, number):
        for x, y in spots:
            self.put(x, y, number)

    def save(self, metatiles, name, still=False):
        numbers = {number for row in self.cells for number in row}
        animation = None if still else next((a for a in ANIMATIONS if any(metatiles.uses(n, a) for n in numbers)), None)
        frames = ANIMATIONS[animation][1] if animation else 1
        out = Image.new('RGB', (self.width * CELL * frames, self.height * CELL))
        for frame in range(frames):
            for y, row in enumerate(self.cells):
                for x, number in enumerate(row):
                    out.paste(metatiles.draw(number, animation, frame), ((frame * self.width + x) * CELL, y * CELL))
        write(out, name)

    def cover(self, blades, name):
        out = Image.new('RGBA', (self.width * CELL, self.height * CELL))
        for y, row in enumerate(self.cells):
            for x, number in enumerate(row):
                if number == TALL:
                    out.paste(blades, (x * CELL, y * CELL))
        if out.getbbox():
            write(out, name)


def write(image, name):
    os.makedirs(OUT, exist_ok=True)
    image.save(os.path.join(OUT, name + '.png'), optimize=True)


def cutout(image, box):
    cut = image.crop(box)
    colours = cut.convert('RGBA')
    colours.putalpha(Image.frombytes('L', cut.size, bytes(0 if value == 0 else 255 for value in cut.tobytes())))
    return colours


def edge(i, size):
    return 0 if i == 0 else 2 if i == size - 1 else 1


def sand(grid, x, y, w, h):
    parts = ((211, 212, 213), (219, 220, 221), (227, 228, 229))
    grid.rows(x, y, [[parts[edge(j, h)][edge(i, w)] for i in range(w)] for j in range(h)])


def center():
    raw = struct.unpack('<%dH' % (CENTER_WIDTH * CENTER_HEIGHT), get('data/layouts/SafariZone_Center/map.bin'))

    def cut(x, y, w, h):
        return [[raw[(y + j) * CENTER_WIDTH + x + i] & 1023 for i in range(w)] for j in range(h)]
    return cut


def park(metatiles, cut, rng):
    grid = Grid(WIDTH, HEIGHT, rng)
    for x in range(0, WIDTH, 6):
        grid.rows(x, 0, cut(0, 0, 6, 3))
    for y in range(3, HEIGHT, 6):
        grid.rows(0, y, cut(0, 0, 1, 6))
        grid.rows(WIDTH - 1, y, cut(2, 0, 1, 6))
    for y in range(3, HEIGHT):
        grid.rows(10, y, [[219, SAND, 221]])
    grid.rows(10, 3, [[211, 212, 213]])
    for top in TOPS:
        path = top + HOME_H
        grid.rows(1, path, [[211] + [212] * 19 + [213], [227] + [228] * 19 + [229]])
        grid.rows(10, path, [[258, SAND, 259], [260, SAND, 261]])
    grid.each([(x, HEIGHT - 1) for x in range(1, WIDTH - 1) if not 10 <= x <= 12], FENCE)
    grid.put(8, HEIGHT - 1, FLOWER)
    grid.put(14, HEIGHT - 1, FLOWER)
    grid.put(9, HEIGHT - 1, MAP_SIGN)
    grid.put(13, HEIGHT - 1, SHRUB)
    grid.save(metatiles, 'park', still=True)


def fence(grid):
    for i in range(HOME_W):
        grid.put(i, 0, FENCE)
        if not 3 <= i <= 5:
            grid.put(i, HOME_H - 1, FENCE)
    for j in range(HOME_H):
        grid.put(0, j, FENCE)
        grid.put(HOME_W - 1, j, FENCE)


def spots(rng, share):
    return [(i, j) for j in range(1, HOME_H - 1) for i in range(1, HOME_W - 1) if rng.random() < share]


def tall_grass(grid, rng, level):
    grid.each(spots(rng, (.62, .74, .84)[level]), TALL)
    if level:
        grid.each(((1, 1), (7, 4)), FLOWER)
    if level > 1:
        grid.each(((7, 1), (1, 4), (4, 1)), FLOWER)


def woods(grid, rng, level):
    grid.each(((1, 1), (2, 1), (3, 1), (6, 1), (7, 1), (1, 4), (7, 4)), SHRUB)
    grid.each(((4, 1), (5, 4), (2, 4), (6, 3)), TALL)
    if level:
        grid.each(((1, 2), (7, 2), (7, 3)), SHRUB)
        grid.each(((3, 3), (5, 2)), TALL)
    if level > 1:
        grid.each(((5, 1), (1, 3), (2, 4)), SHRUB)
        grid.each(((3, 2), (6, 4), (4, 4)), FLOWER)


def meadow(grid, rng, level):
    grid.each(spots(rng, (.4, .5, .6)[level]), FLOWER)
    if level > 1:
        grid.each(((1, 1), (7, 1)), SHRUB)


def pond(grid, rng, level):
    top, middle, bottom = ([left] + [centre] * 5 + [right] for left, centre, right in WATER)
    grid.rows(1, 1, [top, middle, middle, bottom])
    if level:
        grid.each(((3, 5), (5, 5)), FLOWER)
    if level > 1:
        grid.each(((0, 5), (8, 5), (0, 0), (8, 0)), SHRUB)


def rocks(grid, rng, level):
    grid.rows(1, 1, [[SAND] * 7] * 4)
    for spot in ((1, 1), (2, 1), (7, 1), (1, 4), (7, 4), (6, 4)):
        grid.put(*spot, rng.choice(BOULDERS))
    if level:
        grid.each(((3, 1), (6, 1), (2, 4)), BOULDERS[0])
    if level > 1:
        grid.each(((3, 5), (5, 5), (4, 5)), FLOWER)
        grid.each(((1, 2), (7, 3)), BOULDERS[1])


GROUNDS = {'tall_grass': tall_grass, 'woods': woods, 'meadow': meadow, 'pond': pond, 'rocks': rocks}


def homes(metatiles):
    blades = cutout(sheet('graphics/field_effects/pics/tall_grass.png'), (0, 0, CELL, CELL))
    for name, dress in GROUNDS.items():
        for level in range(3):
            rng = random.Random(SEED)
            grid = Grid(HOME_W, HOME_H, rng)
            fence(grid)
            dress(grid, rng, level)
            grid.save(metatiles, f'{name}_{level}')
            grid.cover(blades, f'{name}_{level}_front')


def places(metatiles, cut):
    empty = Grid(HOME_W, HOME_H, random.Random(SEED))
    sand(empty, 0, 0, HOME_W, HOME_H)
    empty.save(metatiles, 'empty')

    stall = Grid(HOME_W, HOME_H, random.Random(SEED))
    sand(stall, 0, 0, HOME_W, HOME_H)
    stall.rows(2, 0, cut(28, 22, 5, 4))
    stall.save(metatiles, 'stall')

    photo = Grid(HOME_W, HOME_H, random.Random(SEED))
    photo.each([(i, 0) for i in range(HOME_W)], SHRUB)
    photo.each([(i, j) for j in range(1, 5) for i in (0, 8)], FLOWER)
    photo.each([(i, 1) for i in range(1, 8)], FLOWER)
    deck = [354] + [355] * 3 + [356], [362] + [363] * 3 + [364]
    photo.rows(2, 2, [deck[0], deck[1], deck[1]])
    photo.each(((0, 5), (8, 5)), SHRUB)
    photo.put(7, 5, MAP_SIGN)
    photo.save(metatiles, 'photo')

    lookout = Grid(HOME_W, HOME_H, random.Random(SEED))
    lookout.rows(1, 0, [[104] + [105] * 5 + [106], [112] + [113] * 5 + [114], [112] + [113] * 5 + [114], [120, 121, 121, 137, 121, 121, 122]])
    lookout.each(((0, 4), (8, 4), (1, 5), (7, 5)), FLOWER)
    lookout.each(((0, 5), (8, 5)), SHRUB)
    lookout.save(metatiles, 'lookout')


def things():
    for name in THINGS:
        with urllib.request.urlopen(f'{EMERALD}graphics/decorations/{name}.png', timeout=60) as r:
            image = Image.open(io.BytesIO(r.read()))
        write(cutout(image, (0, 0, image.width, image.height)), f'thing_{name}')


def emotes():
    image = sheet('graphics/misc/emoticons.png')
    across = image.width // CELL
    for name, frame in EMOTES.items():
        x, y = frame % across * CELL, frame // across * CELL
        write(cutout(image, (x, y, x + CELL, y + CELL)), f'emote_{name}')


def star():
    write(cutout(sheet('graphics/summary_screen/shiny_star.png'), (0, 8, 8, 16)), 'star')


def main():
    metatiles, cut = Metatiles(), center()
    park(metatiles, cut, random.Random(SEED))
    homes(metatiles)
    places(metatiles, cut)
    things()
    emotes()
    star()


main()
