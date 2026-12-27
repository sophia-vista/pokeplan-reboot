#!/usr/bin/env python3
import colorsys
import io
import math
import os
import sys

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
PMD = os.path.join(ROOT, 'assets/pmd')
STILLS = os.path.join(ROOT, 'assets/sprites')
FOLDERS = ['', 'sleep', 'eat', 'hop', 'walk-down', 'walk-side', 'walk-up', 'idle-side', 'idle-up', 'rotate', 'wake', 'deep-breath', 'pose', 'hurt', 'hurt-side', 'attack', 'attack-side', 'attack-up']
CHANGED = 48.0
DARKEST_KEPT = 40
MOVED = 8.0
AREA_PULL = 0.6
AREA_ROUNDS = 30
DECISIVE = 4
HUE_REACH = 40.0
SHEET = (12.0, 12.0, 1.0, 1.0, 0.6, 0.1, math.inf)
PORTRAIT = (20.0, 12.0, 1.0, 1.0, 0.8, 0.1, 20.0)
BACKGROUND_FORMS = 0.01
BACKGROUND_NEAR = 10.0
FACE = 40
CORNER = 3
DITHER_RUN = 5
DITHER_FACES = 0.3
DITHER_FORMS = 2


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


def anchors(folder, fid):
    regular, shiny = os.path.join(folder, f'{fid}.png'), os.path.join(folder, f'{fid}-shiny.png')
    if not (os.path.exists(regular) and os.path.exists(shiny)):
        return None
    a, b = Image.open(regular).convert('RGBA'), Image.open(shiny).convert('RGBA')
    if a.size != b.size:
        return None
    pairs = {}
    for pa, pb in zip(pixels(a), pixels(b)):
        if pa[3] > 0 and pb[3] > 0:
            targets = pairs.setdefault(pa[:3], {})
            targets[pb[:3]] = targets.get(pb[:3], 0) + 1
    total = sum(sum(targets.values()) for targets in pairs.values())
    out, changed = [], False
    for ca, targets in pairs.items():
        cb = max(targets, key=targets.get)
        changed = changed or distance(ca, cb) > CHANGED
        out.append((to_lab(ca), to_lab(cb), sum(targets.values()) / total))
    return out if changed else None


def foreign(lab, before, least):
    vivid = math.hypot(lab[1], lab[2])
    if vivid < least:
        return False
    if math.hypot(before[1], before[2]) < least / 2:
        return True
    turn = math.degrees(math.atan2(lab[2], lab[1]) - math.atan2(before[2], before[1]))
    return abs((turn + 180) % 360 - 180) > HUE_REACH


def area_pull(near, shares, table):
    pull = [1.0] * len(table)
    for _ in range(AREA_ROUNDS):
        rows = [share / sum(k * v for k, v in zip(row, pull)) for share, row in zip(shares, near)]
        pull = [(anchor[2] / sum(row[j] * u for row, u in zip(near, rows))) ** AREA_PULL for j, anchor in enumerate(table)]
    return pull


def recolour_map(counts, table, weights):
    light_reach, colour_reach, light_strength, colour_strength, light_kept, colour_kept, vivid = weights
    if not counts:
        return {}
    total = sum(counts.values())
    labs = [to_lab(c) for c in counts]
    near = []
    for lab in labs:
        gaps = [((lab[0] - a[0]) / light_reach) ** 2 + ((lab[1] - a[1]) ** 2 + (lab[2] - a[2]) ** 2) / colour_reach ** 2 for a, _, _ in table]
        near.append([math.exp(min(gaps) - gap) + 1e-9 for gap in gaps])
    pull = area_pull(near, [n / total for n in counts.values()], table)
    found = {}
    for c, lab, row in zip(counts, labs, near):
        if max(c) < DARKEST_KEPT:
            continue
        blend = [k * v for k, v in zip(row, pull)]
        most = max(blend)
        blend = [(w / most) ** DECISIVE for w in blend]
        whole = sum(blend)
        before = [sum(w * a[i] for w, (a, _, _) in zip(blend, table)) / whole for i in range(3)]
        if foreign(lab, before, vivid):
            continue
        after = [sum(w * b[i] for w, (_, b, _) in zip(blend, table)) / whole for i in range(3)]
        moved = sum(abs(q - p) for p, q in zip(before, after)) > MOVED
        out = []
        for i in range(3):
            strength, kept = (light_strength, light_kept) if i == 0 else (colour_strength, colour_kept)
            closer = (kept - 1) * (lab[i] - before[i]) if moved else 0.0
            out.append(lab[i] + strength * (after[i] - before[i] + closer))
        found[c] = from_lab(out)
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


def skylike(c):
    hue, saturation, value = colorsys.rgb_to_hsv(*(v / 255 for v in c))
    return value > 0.68 and 45 <= hue * 360 <= 205 and 0.1 <= saturation <= (0.36 if hue * 360 < 75 else 0.7)


def dithered(image):
    faces, seen = 0, {}
    for top in range(0, image.height, FACE):
        for left in range(0, image.width, FACE):
            face = [p[:3] if p[3] > 0 else None for p in pixels(image.crop((left, top, left + FACE, top + FACE)))]
            if not any(face):
                continue
            faces += 1
            found = set()
            for y in range(FACE):
                run = 1
                for x in range(2, FACE):
                    here, last, before = face[y * FACE + x], face[y * FACE + x - 1], face[y * FACE + x - 2]
                    run = run + 1 if here and last and here == before and here != last else 1
                    if run >= DITHER_RUN - 1 and skylike(here) and skylike(last):
                        found |= {here, last}
            for c in found:
                seen[c] = seen.get(c, 0) + 1
    return {c for c, n in seen.items() if n >= DITHER_FACES * faces}


def backgrounds(forms):
    seen, skies, count = {}, {}, 0
    for fid in forms:
        path = os.path.join(PMD, 'portraits', f'{fid}.png')
        if not os.path.exists(path):
            continue
        count += 1
        image = Image.open(path).convert('RGBA')
        for c in corner_colours(image):
            seen[c] = seen.get(c, 0) + 1
        for c in dithered(image):
            skies[c] = skies.get(c, 0) + 1
    common = [c for c, n in seen.items() if n >= BACKGROUND_FORMS * count]
    return common + [c for c, n in skies.items() if n >= DITHER_FORMS and c not in common]


def chosen_patches(image, own, partners, wanted, least, most):
    width, height = image.size
    data = [p[:3] if p[3] > 0 else None for p in pixels(image)]
    seen, found = set(), []
    for start, c in enumerate(data):
        if c not in own or start in seen:
            continue
        patch, queue, touches = [], [start], False
        seen.add(start)
        while queue:
            at = queue.pop()
            patch.append(at)
            x, y = at % width, at // width
            for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                if not (0 <= nx < width and 0 <= ny < height):
                    continue
                near = ny * width + nx
                touches = touches or data[near] in partners
                if data[near] in own and near not in seen:
                    seen.add(near)
                    queue.append(near)
        if touches == wanted and least <= len(patch) <= most:
            found += patch
    return found


def read_patches():
    out = {}
    colours = lambda text: {tuple(bytes.fromhex(c)) for c in text.split(',')}
    for fid, art, own, partner, size, result in read_table(os.path.join(PMD, 'shiny-patches.tsv')):
        least, most = size.split('-')
        out.setdefault((int(fid), art), []).append((
            colours(own),
            set() if partner == '-' else colours(partner.lstrip('+')),
            partner.startswith('+'),
            int(least),
            int(most) if most else math.inf,
            None if result == 'keep' else tuple(bytes.fromhex(result)),
        ))
    return out


def recolour(path, table, weights, painted=(), patches=()):
    image = Image.open(path).convert('RGBA')
    counts = {}
    for p in pixels(image):
        if p[3] > 0:
            counts[p[:3]] = counts.get(p[:3], 0) + 1
    if painted:
        sky = [*painted, *dithered(image)]
        counts = {c: n for c, n in counts.items() if all(distance(c, k) > BACKGROUND_NEAR for k in sky)}
    mapping = recolour_map(counts, table, weights)
    out = Image.new('RGBA', image.size)
    drawn = [(*mapping.get(p[:3], p[:3]), p[3]) if p[3] > 0 else p for p in pixels(image)]
    plain = list(pixels(image))
    for own, partners, wanted, least, most, result in patches:
        for at in chosen_patches(image, own, partners, wanted, least, most):
            drawn[at] = plain[at] if result is None else (*result, plain[at][3])
    out.putdata(drawn)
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
    patches = read_patches()
    skipped = []
    for fid in sorted(todo):
        table = anchors(STILLS, fid)
        if table is None:
            skipped.append(fid)
            continue
        for sub in todo[fid]:
            src = os.path.join(PMD, sub, f'{fid}.png')
            if not os.path.exists(src):
                continue
            if not dry:
                with open(os.path.join(PMD, sub, f'{fid}-shiny.png'), 'wb') as fh:
                    fh.write(recolour(src, table, PORTRAIT, painted, patches.get((fid, 'portrait'), [])) if sub == 'portraits' else recolour(src, table, SHEET, (), patches.get((fid, 'sprite'), [])))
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
