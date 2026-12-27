#!/usr/bin/env python3
import glob
import os
from collections import Counter

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SRC = os.path.join(ROOT, 'assets/tiles/sheets')
OUT = os.path.join(ROOT, 'assets/tiles')
TEAL = (0, 128, 128, 255)
LINE = (128, 255, 255)
MAGENTA = (255, 0, 255)
TILE = 24


def pixels(t):
    return [t.getpixel((x, y)) for y in range(t.height) for x in range(t.width)]


WALLS, GROUND, ALT1, ALT2 = 3, 12, 15, 18
DIVE = ['beach-cave', 'drenched-bluff', 'apple-woods', 'crystal-cave']
NEIGHBOURS = [(0, 0), (1, 0), (2, 0), (0, 1), (2, 1), (0, 2), (1, 2), (2, 2)]
ACROSS = 8


def origin(im):
    w, h = im.size
    px = im.convert('RGB').load()
    xs = [x for x in range(w) if sum(px[x, y] == LINE for y in range(160, min(h, 700))) > 300]
    ys = [y for y in range(h) if sum(px[x, y] == LINE for x in range(8, 600)) > 300]
    return xs[0] + 1, ys[0] + 1


def tile(im, o, c, r):
    x, y = o[0] + 25 * c, o[1] + 25 * r
    return im.crop((x, y, x + TILE, y + TILE))


def empty(t):
    return all(p == TEAL for p in pixels(t))


def clean(t):
    colors = Counter(p for p in pixels(t) if p[:3] != MAGENTA)
    fill = colors.most_common(1)[0][0]
    t = t.copy()
    t.putdata([fill if p[:3] == MAGENTA else p for p in pixels(t)])
    return t


def find_water(im, o):
    for c in range(21, 34, 3):
        block = [tile(im, o, c + i, r) for r in range(3) for i in range(3)]
        if im.width < o[0] + 25 * (c + 3) or any(empty(t) for t in block):
            continue
        if all(sum(p[:3] == MAGENTA for p in pixels(t)) < TILE * TILE * 0.4 for t in block):
            return c
    return None


def cut(path):
    im = Image.open(path).convert('RGBA')
    o = origin(im)
    walls = [tile(im, o, WALLS + c, r) for r in range(3) for c in range(3)]
    wc = find_water(im, o)
    if wc is None:
        return None
    water = [tile(im, o, wc + c, r) for r in range(3) for c in range(3)]
    ground = tile(im, o, GROUND + 1, 1)
    if any(empty(t) for t in walls + water + [ground]):
        return None
    if any(p[:3] == MAGENTA for t in walls for p in pixels(t)):
        return None
    alts = [tile(im, o, ALT1 + c, 1) for c in range(3)], [tile(im, o, ALT2 + c, 1) for c in range(3)]
    alt = [next((t for t in group if not empty(t)), ground) for group in alts]
    atlas = Image.new('RGBA', (6 * TILE, 4 * TILE), (0, 0, 0, 0))
    for i, t in enumerate(walls):
        atlas.paste(t, ((i % 3) * TILE, (i // 3) * TILE))
    for i, t in enumerate(water):
        atlas.paste(clean(t), ((3 + i % 3) * TILE, (i // 3) * TILE))
    for i, t in enumerate([ground] + alt):
        atlas.paste(t, (i * TILE, 3 * TILE))
    return atlas


def reduce(mask):
    up, left, right, down = (mask >> bit & 1 for bit in (1, 3, 4, 6))
    for corner, a, b in ((0, up, left), (2, up, right), (5, down, left), (7, down, right)):
        if not (a and b):
            mask &= ~(1 << corner)
    return mask


def cut_walls(path):
    im = Image.open(path).convert('RGBA')
    o = origin(im)
    found = {}
    for r in range(24):
        for c in range(3):
            legend = tile(im, o, c, r)
            wall = tile(im, o, WALLS + c, r)
            seen = [legend.getpixel((4 + 8 * x, 4 + 8 * y))[:3] for x, y in NEIGHBOURS]
            if sum(legend.getpixel((12, 12))[:3]) < 600 or empty(wall):
                continue
            found.setdefault(reduce(sum(1 << i for i, p in enumerate(seen) if sum(p) < 30)), wall)
    order = sorted({reduce(mask) for mask in range(256)})
    atlas = Image.new('RGBA', (ACROSS * TILE, -(-len(order) // ACROSS) * TILE), (0, 0, 0, 0))
    for i, mask in enumerate(order):
        atlas.paste(found[mask], ((i % ACROSS) * TILE, (i // ACROSS) * TILE))
    return atlas


def main():
    for name in DIVE:
        cut_walls(os.path.join(SRC, name + '.png')).save(os.path.join(OUT, 'walls-' + name + '.png'), optimize=True)
    done = []
    for path in sorted(glob.glob(os.path.join(SRC, '*.png'))):
        name = os.path.splitext(os.path.basename(path))[0]
        atlas = cut(path)
        if atlas is None:
            print('skipped', name)
            continue
        atlas.save(os.path.join(OUT, name + '.png'), optimize=True)
        done.append(name)
    print(len(done), 'atlases:', ' '.join(done))


if __name__ == '__main__':
    main()
