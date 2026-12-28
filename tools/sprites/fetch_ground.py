#!/usr/bin/env python3
"""Where each sprite touches the ground and how big its shadow is, from SpriteCollab's own shadow images, in our cropped sheets.

    python3 -I tools/sprites/fetch_ground.py [--checkout <SpriteCollab folder at fetch_pmd.py's COMMIT>] [--commit <sha>]...

`<Anim>-Shadow.png` has the same size as the animation; in each frame one white pixel marks the ground under the body, and
`ShadowSize` in `AnimData.xml` is 0, 1 or 2 (8 x 4, 14 x 6 and 22 x 8 pixels). A row of `assets/pmd/ground.tsv` is
`id size feet` and one cell for each sheet, in the order of `SHEETS`. `feet` is how far the first idle frame reaches below the
ground (negative when it floats). A cell is `x,up`, the ground's distance from the sheet's left edge and
up from its bottom edge (negative when the body floats). A cell holds one point for each frame, split by `;`, when the
ground moves, as in a lunge, and is empty for a sheet the form lacks. A sheet is only measured at a commit where its frames
and its crop match the table, so a point always belongs to the picture in the app. After `refresh_pmd.py --commit <sha>`, give
the same `--commit` here: it is tried first. The run ends with an error, and writes nothing, when a sheet has no point.
"""
import argparse
import concurrent.futures
import io
import json
import os
import sys
import xml.etree.ElementTree as ET

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import fetch_pmd as base  # noqa: E402
import fetch_pmd_looks as looks  # noqa: E402
import fetch_pmd_new as new  # noqa: E402
from fetch_heads import resolve  # noqa: E402

RAW = 'https://raw.githubusercontent.com/PMDCollab/SpriteCollab/'
COMMITS = (base.COMMIT, new.COMMIT, looks.COMMIT)
WHITE = (255, 255, 255, 255)
SHEETS = {'': ('Idle', 'Walk'), 'sleep': ('Sleep',), 'eat': ('Eat',), 'hop': ('Hop',),
          'walk-down': ('Walk',), 'walk-side': ('Walk',), 'walk-up': ('Walk',), 'walk-diag-down': ('Walk',), 'walk-diag-up': ('Walk',),
          'idle-side': ('Idle',), 'idle-up': ('Idle',), 'hurt': ('Hurt',), 'hurt-side': ('Hurt',),
          'rotate': ('Rotate',), 'wake': ('Wake',), 'pose': ('Pose',), 'deep-breath': ('DeepBreath',),
          'attack': ('Attack',), 'attack-side': ('Attack',), 'attack-up': ('Attack',)}


class Source:
    def __init__(self, commit, checkout):
        self.commit, self.checkout = commit, checkout
        self.kept = {}

    def read(self, path):
        if self.checkout is None:
            return base.download(f'{RAW}{self.commit}/{path}')
        full = os.path.join(self.checkout, path)
        if not os.path.isfile(full):
            return None
        with open(full, 'rb') as fh:
            return fh.read()

    def image(self, path):
        if path not in self.kept:
            data = self.read(path)
            self.kept[path] = data and Image.open(io.BytesIO(data)).convert('RGBA')
        return self.kept[path]


def folders(tracker):
    out = {fid: folder for fid, folder, _ in base.targets(tracker)}
    for fid, (species, form, _) in new.FORMS.items():
        out[fid] = f'{species}/{form}' if form else species
    for fid, path in looks.FORMS.items():
        out.setdefault(fid, '/'.join((f'{looks.SPECIES_OF[fid]:04d}', *path)))
    paths = looks.cosmetic_paths(tracker)
    with open(os.path.join(base.OUT, 'variants.tsv'), encoding='utf-8') as fh:
        for key, fid in (line.split('\t') for line in fh if '\t' in line):
            if int(fid) >= looks.FIRST_VARIANT_ID and key in paths:
                out[int(fid)] = '/'.join((f'{paths[key][0]:04d}', *paths[key][1]))
    return out


def points(source, folder, anims, wanted, row, size):
    for want in wanted:
        name, anim = resolve(anims, want)
        if anim is None or anim.find('Durations') is None:
            continue
        image = source.image(f'sprite/{folder}/{name}-Anim.png')
        shadow = source.image(f'sprite/{folder}/{name}-Shadow.png')
        w, h = int(anim.findtext('FrameWidth')), int(anim.findtext('FrameHeight'))
        if image is None or shadow is None or image.height < (row + 1) * h:
            continue
        count = min(len(anim.find('Durations')), image.width // w)
        boxes = [b for b in (image.crop((i * w, row * h, (i + 1) * w, (row + 1) * h)).getbbox() for i in range(count)) if b]
        if not boxes:
            continue
        left, top = min(b[0] for b in boxes), min(b[1] for b in boxes)
        right, bottom = max(b[2] for b in boxes), max(b[3] for b in boxes)
        if (count, right - left, bottom - top) != size:
            continue
        spots = []
        for i in range(count):
            px = shadow.crop((i * w, row * h, (i + 1) * w, (row + 1) * h)).load()
            white = [(x, y) for y in range(h) for x in range(w) if px[x, y] == WHITE]
            if len(white) != 1 and not spots:
                break
            spots.append((white[0][0] - left, bottom - white[0][1]) if len(white) == 1 else spots[-1])
        if spots:
            first = image.crop((0, row * h, w, (row + 1) * h)).getbbox()
            return spots, (first[3] if first else bottom) - bottom + spots[0][1]
    return None


def ground_of(fid, folder, tables, sources):
    shadow, feet, cells = None, 0, {}
    for source in sources:
        missing = [sub for sub in SHEETS if fid in tables[sub] and sub not in cells]
        if not missing:
            break
        xml = source.read(f'sprite/{folder}/AnimData.xml')
        if xml is None:
            continue
        root = ET.fromstring(xml)
        anims = {a.findtext('Name'): a for a in root.find('Anims')}
        source = Source(source.commit, source.checkout)
        for sub in missing:
            found = points(source, folder, anims, SHEETS[sub], base.ROWS.get(sub, 0), tables[sub][fid][:3])
            if found:
                cells[sub] = found[0]
                if sub == '':
                    shadow, feet = root.findtext('ShadowSize'), found[1]
    return shadow, feet, cells


def cell(spots):
    if not spots:
        return ''
    return ';'.join(f'{x},{up}' for x, up in (spots if len(set(spots)) > 1 else spots[:1]))


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--checkout')
    p.add_argument('--commit', action='append', default=[])
    args = p.parse_args()
    sources = [Source(c, args.checkout if c == base.COMMIT else None) for c in (*args.commit, *COMMITS)]
    tables = {sub: new.read_table(sub) for sub in SHEETS}
    where = folders(json.loads(sources[0].read('tracker.json')))
    rows, lacking = {}, []
    with concurrent.futures.ThreadPoolExecutor(8) as pool:
        jobs = {fid: pool.submit(ground_of, fid, where[fid], tables, sources) for fid in tables[''] if fid in where}
        for n, (fid, job) in enumerate(jobs.items(), 1):
            shadow, feet, cells = job.result()
            if shadow in ('0', '1', '2'):
                rows[fid] = '\t'.join((str(fid), shadow, str(feet), *(cell(cells.get(sub)) for sub in SHEETS)))
                lacking += [f'{fid} {sub}' for sub in SHEETS if fid in tables[sub] and sub not in cells]
            if n % 200 == 0:
                print(f'{n}/{len(jobs)}', file=sys.stderr)
    absent = sorted(set(tables['']) - set(rows))
    if absent or lacking:
        sys.exit(f'nothing written. No ground for forms {absent}; no point for sheets {lacking}. Give the commit they came from with --commit.')
    with open(os.path.join(base.OUT, 'ground.tsv'), 'w', encoding='utf-8', newline='\n') as fh:
        for fid in sorted(rows):
            fh.write(rows[fid] + '\n')
    print(f'{len(rows)} forms have their ground', file=sys.stderr)


if __name__ == '__main__':
    main()
