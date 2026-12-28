#!/usr/bin/env python3
"""Re-fetch the forms whose sprites SpriteCollab changed between two commits (default: the pin and master), every animation.

    python3 tools/sprites/refresh_pmd.py --commit <sha> [--since <sha>] [--dry-run]

New forms are fetch_pmd_new.py's job; this one only refreshes forms that are already in the tables.
"""
import argparse
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import fetch_pmd as base  # noqa: E402
from fetch_pmd_new import read_table  # noqa: E402

RAW = 'https://raw.githubusercontent.com/PMDCollab/SpriteCollab/'


def changed(old, new, path=''):
    out = []
    for key, v in new.items():
        ov = (old or {}).get(key, {})
        keys = ('sprite_complete', 'sprite_credit', 'sprite_modified')
        if v.get('sprite_complete', 0) > 0 and any(v.get(k) != ov.get(k) for k in keys):
            out.append(path + key)
        out += changed(ov.get('subgroups'), v.get('subgroups', {}), path + key + '/')
    return out


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--commit', required=True)
    p.add_argument('--since', default=base.COMMIT)
    p.add_argument('--dry-run', action='store_true')
    args = p.parse_args()
    old = json.loads(base.download(f'{RAW}{args.since}/tracker.json'))
    base.BASE = f'{RAW}{args.commit}/'
    new = json.loads(base.download(base.BASE + 'tracker.json'))
    paths = changed(old, new)
    todo = [t for t in base.targets(new) if any(q == t[1] or q.startswith(t[1] + '/') for q in paths)]
    print(f'{len(paths)} changed nodes -> {len(todo)} forms: {[t[0] for t in todo]}', file=sys.stderr)
    if args.dry_run:
        return
    names = {}
    for line in base.download(base.BASE + 'credit_names.txt').decode('utf-8').splitlines()[1:]:
        parts = line.split('\t')
        if len(parts) >= 2:
            names[parts[1]] = parts[0]
    base.ANIMS = {**base.ANIMS, 'sleep': ('Sleep',), 'eat': ('Eat',), 'hop': ('Hop',), 'walk-diag-down': ('Walk',), 'walk-diag-up': ('Walk',),
                  **{sub: ('Walk',) for sub in base.WALK}, **base.EXTRA}
    for sub in base.ANIMS:
        os.makedirs(os.path.join(base.OUT, sub), exist_ok=True)
    tables = {sub: read_table(sub) for sub in base.ANIMS}
    credits = {}
    cpath = os.path.join(base.OUT, 'credits.tsv')
    for line in open(cpath, encoding='utf-8').read().splitlines():
        k, _, v = line.partition('\t')
        credits[int(k)] = v
    for fid, folder, node in todo:
        anims, artists = base.fetch_anims(folder, node, fid, names)
        if not anims:
            print(f'{fid} {folder}: nothing fetched, kept', file=sys.stderr)
            continue
        for sub, info in anims.items():
            tables[sub][fid] = info
        if artists:
            credits[fid] = artists
        print(f'{fid} {folder}: {len(anims)} animations', file=sys.stderr)
    for sub, rows in tables.items():
        base.write_table(sub, rows)
    with open(cpath, 'w', encoding='utf-8') as fh:
        for fid in sorted(credits):
            fh.write(f'{fid}\t{credits[fid]}\n')
    print(f'now run tools/sprites/fetch_ground.py --commit {args.commit}, then tools/assets/manifest.py', file=sys.stderr)


if __name__ == '__main__':
    main()
