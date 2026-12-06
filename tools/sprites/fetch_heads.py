#!/usr/bin/env python3
"""Each form's head point, from SpriteCollab's per-animation offset images, in the pixels of our cropped idle sheet.

    python3 -I tools/sprites/fetch_heads.py [--commit <sha>]

The offsets image (`<Anim>-Offsets.png`) has the same size as the animation; in each frame one black pixel marks the head
(green the body, red and blue the hands). We read the black pixel of the first front-facing frame of the animation the idle
sheet was cut from, then move it by the sheet's crop box, so `assets/pmd/heads.tsv` says where on `assets/pmd/<id>.png` the
head is. A row is `id dx2 up dx2 up dx2 up`: for the front-facing idle sheet, `idle-side/<id>.png` and `idle-up/<id>.png` (the rows they are cut
from: 0, 2 and 4), twice the head's distance right of the sheet's centre, then its distance up from the sheet's bottom edge; `-` for a sheet the form lacks. The launcher puts a Pokémon's bubble above that point.
"""
import argparse
import concurrent.futures
import io
import json
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import fetch_pmd as base  # noqa: E402

RAW = 'https://raw.githubusercontent.com/PMDCollab/SpriteCollab/'
HEAD = (0, 0, 0, 255)


def resolve(anims, name):
    seen = set()
    a = anims.get(name)
    while a is not None and a.findtext('CopyOf') and name not in seen:
        seen.add(name)
        name = a.findtext('CopyOf')
        a = anims.get(name)
    return name, a


def head_in(folder, anims, wanted, row):
    for want in wanted:
        name, anim = resolve(anims, want)
        if anim is None or anim.find('Durations') is None:
            continue
        data = base.download(base.BASE + f'sprite/{folder}/{name}-Anim.png')
        offsets = base.download(base.BASE + f'sprite/{folder}/{name}-Offsets.png')
        if data is None or offsets is None:
            continue
        w, h = int(anim.findtext('FrameWidth')), int(anim.findtext('FrameHeight'))
        image = Image.open(io.BytesIO(data)).convert('RGBA')
        marks = Image.open(io.BytesIO(offsets)).convert('RGBA')
        if image.height < (row + 1) * h:
            continue
        count = min(len(anim.find('Durations')), image.width // w)
        frames = [image.crop((i * w, row * h, (i + 1) * w, (row + 1) * h)) for i in range(count)]
        boxes = [f.getbbox() for f in frames if f.getbbox()]
        if not boxes:
            continue
        box = (min(b[0] for b in boxes), min(b[1] for b in boxes), max(b[2] for b in boxes), max(b[3] for b in boxes))
        first = marks.crop((0, row * h, w, (row + 1) * h))
        spot = [(x, y) for y in range(h) for x in range(w) if first.getpixel((x, y)) == HEAD]
        if len(spot) == 1:
            x, y = spot[0][0] - box[0], spot[0][1] - box[1]
            # twice the distance right of the sheet's centre (so a half pixel stays whole), and the distance up from its bottom edge
            return 2 * x - (box[2] - box[0]), (box[3] - box[1]) - y
    return None


def head_of(target):
    fid, folder, _ = target
    anims = base.anim_data(folder)
    if anims is None:
        return fid, None
    front = head_in(folder, anims, ('Idle', 'Walk'), 0)
    if front is None:
        return fid, None
    return fid, (front, head_in(folder, anims, ('Idle',), 2), head_in(folder, anims, ('Idle',), 4))


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--commit', default='6ecdf17c6ce32a57a45e0aa13f3ce90f997c910f')
    args = p.parse_args()
    base.BASE = f'{RAW}{args.commit}/'
    tracker = json.loads(base.download(base.BASE + 'tracker.json'))
    have = {int(line.split('\t')[0]) for line in open(os.path.join(base.OUT, 'pmd.tsv'), encoding='utf-8')}
    todo = [t for t in base.targets(tracker) if t[0] in have]
    # a head only counts on a sheet we cut: a few forms have no side or up idle row
    cut = [{int(line.split('\t')[0]) for line in open(os.path.join(base.OUT, d, f'{n}.tsv'), encoding='utf-8')} for d, n in (('.', 'pmd'), ('idle-side', 'idle-side'), ('idle-up', 'idle-up'))]
    heads = {}
    with concurrent.futures.ThreadPoolExecutor(8) as pool:
        for n, (fid, head) in enumerate(pool.map(head_of, todo), 1):
            if head:
                heads[fid] = tuple(h if fid in cut[i] else None for i, h in enumerate(head))
            if n % 100 == 0:
                print(f'{n}/{len(todo)}', file=sys.stderr)
    with open(os.path.join(base.OUT, 'heads.tsv'), 'w', encoding='utf-8') as fh:
        for fid in sorted(heads):
            cells = [f'{p[0]}\t{p[1]}' if p else '-\t-' for p in heads[fid]]
            fh.write(f'{fid}\t' + '\t'.join(cells) + '\n')
    print(f'{len(heads)} of {len(todo)} forms have a head point', file=sys.stderr)


if __name__ == '__main__':
    main()
