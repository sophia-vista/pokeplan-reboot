#!/usr/bin/env python3
import io
import math
import os
import sys

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
PMD = os.path.join(ROOT, 'assets/pmd')
STILLS = os.path.join(ROOT, 'assets/sprites')
FOLDERS = ['', 'sleep', 'eat', 'hop', 'walk-down', 'walk-side', 'walk-up', 'idle-side', 'idle-up', 'rotate', 'wake', 'deep-breath', 'pose', 'hurt', 'hurt-side']
CHANGED = 48.0
SHARE_POWER = 0.5
DARKEST_KEPT = 40
SHEET = (20.0, 12.0, 1.0, 1.0)
PORTRAIT = (40.0, 12.0, 0.8, 0.3)
BACKGROUND_FORMS = 0.01
BACKGROUND_NEAR = 10.0
FACE = 40
CORNER = 3


def distance(a, b):
    rm = (a[0] + b[0]) / 2
    dr, dg, db = a[0] - b[0], a[1] - b[1], a[2] - b[2]
    return ((2 + rm / 256) * dr * dr + 4 * dg * dg + (2 + (255 - rm) / 256) * db * db) ** 0.5


def linear(v):
    v /= 255
    return ((v + 0.055) / 1.055) ** 2.4 if v > 0.04045 else v / 12.92


def companded(v):
    v = min(1.0, max(0.0, v))
    return 255 * (1.055 * v ** (1 / 2.4) - 0.055 if v > 0.0031308 else 12.92 * v)


def to_lab(c):
    r, g, b = (linear(v) for v in c)
    x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047
    y = 0.2126 * r + 0.7152 * g + 0.0722 * b
    z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883
    fx, fy, fz = (v ** (1 / 3) if v > 0.008856 else 7.787 * v + 16 / 116 for v in (x, y, z))
    return 116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)


def from_lab(lab):
    fy = (lab[0] + 16) / 116
    x, y, z = (f ** 3 if f > 0.2069 else (f - 16 / 116) / 7.787 for f in (fy + lab[1] / 500, fy, fy - lab[2] / 200))
    x, z = x * 0.95047, z * 1.08883
    return tuple(round(companded(v)) for v in (
        3.2406 * x - 1.5372 * y - 0.4986 * z,
        -0.9689 * x + 1.8758 * y + 0.0415 * z,
        0.0557 * x - 0.2040 * y + 1.0570 * z,
    ))


def pixels(image):
    return image.get_flattened_data() if hasattr(image, 'get_flattened_data') else image.getdata()


def anchors(fid):
    regular, shiny = os.path.join(STILLS, f'{fid}.png'), os.path.join(STILLS, f'{fid}-shiny.png')
    if not (os.path.exists(regular) and os.path.exists(shiny)):
        return None
    a, b = Image.open(regular).convert('RGBA'), Image.open(shiny).convert('RGBA')
    if a.size != b.size:
        return None
    pairs = {}
    for pa, pb in zip(pixels(a), pixels(b)):
        if pa[3] > 0 and pb[3] > 0:
            pairs.setdefault(pa[:3], {}).setdefault(pb[:3], 0)
            pairs[pa[:3]][pb[:3]] += 1
    total = sum(sum(targets.values()) for targets in pairs.values())
    out, changed = [], False
    for ca, targets in pairs.items():
        cb = max(targets, key=targets.get)
        changed = changed or distance(ca, cb) > CHANGED
        la, lb = to_lab(ca), to_lab(cb)
        out.append((la, tuple(q - p for p, q in zip(la, lb)), SHARE_POWER * math.log(sum(targets.values()) / total)))
    return out if changed else None


def recolour_map(colours, table, weights):
    light_reach, colour_reach, colour_strength, light_strength = weights
    found = {}
    for c in colours:
        if max(c) < DARKEST_KEPT:
            found[c] = c
            continue
        lab = to_lab(c)
        scores = [
            share - ((lab[0] - a[0]) / light_reach) ** 2 - ((lab[1] - a[1]) ** 2 + (lab[2] - a[2]) ** 2) / colour_reach ** 2
            for a, _, share in table
        ]
        top = max(scores)
        pull = [math.exp(s - top) for s in scores]
        move = [sum(p * d[i] for p, (_, d, _) in zip(pull, table)) / sum(pull) for i in range(3)]
        found[c] = from_lab((lab[0] + light_strength * move[0], lab[1] + colour_strength * move[1], lab[2] + colour_strength * move[2]))
    return found


def corner_colours(image):
    edge = [*range(CORNER), *range(FACE - CORNER, FACE)]
    found = set()
    for left in range(0, image.width, FACE):
        for top in range(0, image.height, FACE):
            for x in edge:
                for y in edge:
                    if left + x < image.width and top + y < image.height:
                        p = image.getpixel((left + x, top + y))
                        if p[3] > 0 and max(p[:3]) >= DARKEST_KEPT:
                            found.add(p[:3])
    return found


def backgrounds(forms):
    seen, count = {}, 0
    for fid in forms:
        path = os.path.join(PMD, 'portraits', f'{fid}.png')
        if not os.path.exists(path):
            continue
        count += 1
        for c in corner_colours(Image.open(path).convert('RGBA')):
            seen[c] = seen.get(c, 0) + 1
    return [c for c, n in seen.items() if n >= BACKGROUND_FORMS * count]


def recolour(path, table, weights, painted=()):
    image = Image.open(path).convert('RGBA')
    colours = {p[:3] for p in pixels(image) if p[3] > 0}
    kept = {c for c in colours if any(distance(c, k) <= BACKGROUND_NEAR for k in painted)}
    mapping = recolour_map(colours - kept, table, weights)
    out = Image.new('RGBA', image.size)
    out.putdata([(*mapping.get(p[:3], p[:3]), p[3]) if p[3] > 0 else p for p in pixels(image)])
    if out.getcolors(maxcolors=256) is not None:
        out = out.quantize(colors=256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
    buf = io.BytesIO()
    out.save(buf, 'PNG', optimize=True)
    return buf.getvalue()


def read_table(path):
    with open(path, encoding='utf-8') as fh:
        return [line.rstrip('\n').split('\t') for line in fh if line.strip()]


def main():
    dry = '--dry-run' in sys.argv[1:]
    derived = {}
    tables = {}
    for sub in FOLDERS:
        name = 'pmd' if sub == '' else sub
        path = os.path.join(PMD, sub, f'{name}.tsv')
        if os.path.exists(path):
            tables[sub] = (path, read_table(path))
    portraits_path = os.path.join(PMD, 'portraits', 'portraits.tsv')
    portraits = read_table(portraits_path)
    todo = {}
    plain = {int(r[0]) for r in tables[''][1] if r[5] == '0'}
    for sub, (_, rows) in tables.items():
        for r in rows:
            if r[5] == '0' and int(r[0]) in plain:
                todo.setdefault(int(r[0]), []).append(sub)
    for r in portraits:
        if r[2] == '0':
            todo.setdefault(int(r[0]), []).append('portraits')
    listed = os.path.join(PMD, 'derived-shiny.tsv')
    earlier = {int(fid): subs.split(',') for fid, subs in read_table(listed)} if os.path.exists(listed) else {}
    for fid, subs in earlier.items():
        todo[fid] = list(dict.fromkeys(todo.get(fid, []) + ['' if sub == 'idle' else sub for sub in subs]))
    painted = backgrounds([int(r[0]) for r in portraits])
    skipped = []
    for fid in sorted(todo):
        table = anchors(fid)
        if table is None:
            skipped.append(fid)
            continue
        for sub in todo[fid]:
            src = os.path.join(PMD, sub, f'{fid}.png')
            if not os.path.exists(src):
                continue
            if not dry:
                with open(os.path.join(PMD, sub, f'{fid}-shiny.png'), 'wb') as fh:
                    fh.write(recolour(src, table, PORTRAIT, painted) if sub == 'portraits' else recolour(src, table, SHEET))
            derived.setdefault(fid, []).append(sub or 'idle')
            if sub == 'portraits':
                for r in portraits:
                    if int(r[0]) == fid:
                        r[2] = '1'
            else:
                for r in tables[sub][1]:
                    if int(r[0]) == fid:
                        r[5] = '1'
    print(f'{len(derived)} forms got a derived shiny, {len(skipped)} have no usable still pair: {skipped}', file=sys.stderr)
    if dry:
        return
    for sub, (path, rows) in tables.items():
        with open(path, 'w', encoding='utf-8') as fh:
            for r in rows:
                fh.write('\t'.join(r) + '\n')
    with open(portraits_path, 'w', encoding='utf-8') as fh:
        for r in portraits:
            fh.write('\t'.join(r) + '\n')
    for fid, subs in earlier.items():
        derived[fid] = list(dict.fromkeys(derived.get(fid, []) + subs))
    with open(listed, 'w', encoding='utf-8') as fh:
        for fid in sorted(derived):
            fh.write(f'{fid}\t{",".join(derived[fid])}\n')


if __name__ == '__main__':
    main()
