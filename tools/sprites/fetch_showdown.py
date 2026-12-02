#!/usr/bin/env python3
"""Fetch Pokemon Showdown's Generation 5 front sprites (species 1-649) for WORLD's Who's That Pokemon quiz.

Static PNGs from play.pokemonshowdown.com/sprites/gen5/<id>.png, saved as assets/showdown/<dex number>.png.
Skips files that exist; a species Showdown has no picture for is listed in the receipt (manifest.tsv) as missing.
Stdlib only: python3 -I tools/sprites/fetch_showdown.py
"""
import os
import re
import sys
import urllib.error
import urllib.request

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'assets/showdown')
MANIFEST = os.path.join(ROOT, 'assets/sprites/manifest.tsv')
BASE = 'https://play.pokemonshowdown.com/sprites/gen5/'
LAST = 649


def main():
    os.makedirs(OUT, exist_ok=True)
    rows = []
    for line in open(MANIFEST, encoding='utf-8'):
        parts = line.rstrip('\n').split('\t')
        if len(parts) >= 2 and parts[0].isdigit() and int(parts[0]) <= LAST:
            rows.append((int(parts[0]), parts[1]))
    got = missing = 0
    receipt = []
    for num, name in rows:
        names = [re.sub(r'[^a-z0-9]', '', name.lower()), re.sub(r'[^a-z0-9]', '', name.lower().split('-')[0])]
        path = os.path.join(OUT, f'{num}.png')
        slug, code = names[0], 0
        if not (os.path.exists(path) and os.path.getsize(path) > 0):
            for slug in dict.fromkeys(names):
                try:
                    req = urllib.request.Request(f'{BASE}{slug}.png', headers={'User-Agent': 'asset-fetch/1.0'})
                    with urllib.request.urlopen(req, timeout=30) as r:
                        data = r.read()
                    with open(path, 'wb') as fh:
                        fh.write(data)
                    code = 0
                    break
                except urllib.error.HTTPError as e:
                    code = e.code
            if code:
                receipt.append(f'{num}\t{slug}\tmissing {code}')
                missing += 1
                continue
        receipt.append(f'{num}\t{slug}\tok')
        got += 1
    with open(os.path.join(OUT, 'manifest.tsv'), 'w', encoding='utf-8') as fh:
        fh.write('\n'.join(receipt) + '\n')
    size = sum(os.path.getsize(os.path.join(OUT, f)) for f in os.listdir(OUT) if f.endswith('.png'))
    print(f'{got} sprites, {missing} missing, {size / 1e3:.0f} KB')


if __name__ == '__main__':
    sys.exit(main())
