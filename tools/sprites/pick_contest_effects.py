#!/usr/bin/env python3
import csv
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RIP = ROOT / 'rip' / 'sky' / 'effects'
OUT = ROOT / 'assets' / 'contest-fx'
PICKS = {
    'normal': (198, 1), 'fire': (30, 1), 'water': (21, 0), 'electric': (42, 0), 'grass': (186, 0), 'ice': (141, 0),
    'fighting': (147, 0), 'poison': (203, 9), 'ground': (182, 0), 'flying': (27, 0), 'psychic': (171, 1), 'bug': (84, 0),
    'rock': (140, 0), 'ghost': (99, 1), 'dragon': (254, 0), 'dark': (179, 0), 'steel': (143, 0), 'fairy': (199, 0),
}


def main():
    with open(RIP / 'effects.tsv', encoding='utf-8') as fh:
        rows = {(int(r['file']), int(r['animation'])): r for r in csv.DictReader(fh, delimiter='\t')}
    OUT.mkdir(parents=True, exist_ok=True)
    lines = []
    for name, (file, animation) in PICKS.items():
        row = rows[file, animation]
        shutil.copyfile(RIP / f'fx-{file:03d}-{animation:02d}.png', OUT / f'{name}.png')
        times = ','.join(str(max(1, round(int(t) * 1000 / 60))) for t in row['ticks'].split(','))
        lines.append(f"{name}\t{row['width']}\t{row['height']}\t{row['frames']}\t{times}\n")
    (OUT / 'fx.tsv').write_text(''.join(lines), encoding='utf-8')


if __name__ == '__main__':
    main()
