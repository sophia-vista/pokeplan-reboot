#!/usr/bin/env python3
"""Each form's head point, from SpriteCollab's per-animation offset images, in the pixels of our cropped idle sheet.

    python3 -I tools/sprites/fetch_heads.py [--commit <sha>]

The offsets image (`<Anim>-Offsets.png`) has the same size as the animation; in each frame one black pixel marks the head
(green the body, red and blue the hands). We read the black pixel of the first front-facing frame of the animation the idle
sheet was cut from, then move it by the sheet's crop box, so `assets/pmd/heads.tsv` says where on `assets/pmd/<id>.png` the
head is: `id<TAB>x<TAB>y`. The launcher puts a Pokémon's bubble above that point.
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


def head_of(target):
    fid, folder, _ = target
    anims = base.anim_data(folder)
    if anims is None:
        return fid, None
    for want in ('Idle', 'Walk'):
        name, anim = resolve(anims, want)
        if anim is None or anim.find('Durations') is None:
            continue
        data = base.download(base.BASE + f'sprite/{folder}/{name}-Anim.png')
        offsets = base.download(base.BASE + f'sprite/{folder}/{name}-Offsets.png')
        if data is None or offsets is None:
            continue
        w, h = int(anim.findtext('FrameWidth')), int(anim.findtext('FrameHeight'))
        count = min(len(anim.find('Durations')), 99)
        image = Image.open(io.BytesIO(data)).convert('RGBA')
        marks = Image.open(io.BytesIO(offsets)).convert('RGBA')
        frames = [image.crop((i * w, 0, (i + 1) * w, h)) for i in range(min(count, image.width // w))]
        boxes = [f.getbbox() for f in frames if f.getbbox()]
        if not boxes:
            continue
        box = (min(b[0] for b in boxes), min(b[1] for b in boxes), max(b[2] for b in boxes), max(b[3] for b in boxes))
        first = marks.crop((0, 0, w, h))
        spot = [(x, y) for y in range(h) for x in range(w) if first.getpixel((x, y)) == HEAD]
        if len(spot) == 1:
            return fid, (spot[0][0] - box[0], spot[0][1] - box[1])
    return fid, None


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--commit', default='6ecdf17c6ce32a57a45e0aa13f3ce90f997c910f')
    args = p.parse_args()
    base.BASE = f'{RAW}{args.commit}/'
    tracker = json.loads(base.download(base.BASE + 'tracker.json'))
    have = {int(line.split('\t')[0]) for line in open(os.path.join(base.OUT, 'pmd.tsv'), encoding='utf-8')}
    todo = [t for t in base.targets(tracker) if t[0] in have]
    heads = {}
    with concurrent.futures.ThreadPoolExecutor(8) as pool:
        for n, (fid, head) in enumerate(pool.map(head_of, todo), 1):
            if head:
                heads[fid] = head
            if n % 100 == 0:
                print(f'{n}/{len(todo)}', file=sys.stderr)
    with open(os.path.join(base.OUT, 'heads.tsv'), 'w', encoding='utf-8') as fh:
        for fid in sorted(heads):
            fh.write(f'{fid}\t{heads[fid][0]}\t{heads[fid][1]}\n')
    print(f'{len(heads)} of {len(todo)} forms have a head point', file=sys.stderr)


if __name__ == '__main__':
    main()
