#!/usr/bin/env python3
"""Fetches the real PokeAPI sprite of every cosmetic form (Unown's letters, Vivillon's patterns, Alcremie's creams...).

The names come from the generated Dex (`Species.cosmeticForms`, column 9 of species.json), so run
`python3 -I tools/species/generate.py` first if the Dex changed. A variant PokeAPI has no sprite for (Scatterbug and
Spewpa patterns, Mothim's cloaks) is left out; the app then shows the species' own sprite.

Writes `assets/cosmetic/<speciesId>-<name>.png` and `<speciesId>-<name>-shiny.png`, and the receipt
`assets/cosmetic/manifest.tsv` (`<speciesId>-<name>`, then `front,shiny` or `front`).
"""
import concurrent.futures
import json
import os
import sys
import time
import urllib.error
import urllib.request

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pins import SPRITES_COMMIT  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SPECIES = os.path.join(ROOT, 'pokemon-core/src/commonMain/resources/dex/species.json')
OUT = os.path.join(ROOT, 'assets/cosmetic')
BASE = f'https://raw.githubusercontent.com/PokeAPI/sprites/{SPRITES_COMMIT}/sprites/pokemon/'


def download(url, path):
    for attempt in range(6):
        try:
            with urllib.request.urlopen(url, timeout=30) as r:
                data = r.read()
            with open(path, 'wb') as fh:
                fh.write(data)
            return True
        except urllib.error.HTTPError as e:
            if e.code == 404:
                return False
            if e.code not in (429, 500, 502, 503):
                raise
        except (urllib.error.URLError, TimeoutError, ConnectionError):
            pass
        time.sleep(2 ** attempt)
    raise RuntimeError('giving up on ' + url)


def fetch_one(key):
    found = []
    for name, remote, local in (('front', f'{key}.png', f'{key}.png'), ('shiny', f'shiny/{key}.png', f'{key}-shiny.png')):
        path = os.path.join(OUT, local)
        if (os.path.exists(path) and os.path.getsize(path) > 0) or download(BASE + remote, path):
            found.append(name)
    return key, found


def main():
    with open(SPECIES, encoding='utf-8') as fh:
        keys = [f'{row[0]}-{name}' for row in json.load(fh) for name in row[9]]
    os.makedirs(OUT, exist_ok=True)
    with concurrent.futures.ThreadPoolExecutor(12) as pool:
        results = sorted(pool.map(fetch_one, keys), key=lambda r: (int(r[0].split('-', 1)[0]), r[0]))
    rows = [(key, ','.join(found)) for key, found in results if 'front' in found]
    with open(os.path.join(OUT, 'manifest.tsv'), 'w', encoding='utf-8', newline='\n') as fh:
        for key, found in rows:
            fh.write(f'{key}\t{found}\n')
    print(f'{len(rows)} of {len(keys)} cosmetic forms have a sprite; {len(keys) - len(rows)} fall back to the species sprite.')


if __name__ == '__main__':
    main()
