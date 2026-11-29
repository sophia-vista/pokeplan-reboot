#!/usr/bin/env python3
"""Berry plots (MODULES/BASE.md 9.6): copy the Emerald Berry tree pictures the app draws into assets/hoenn/plots/
with palette colour 0 (the games' see-through colour, a green) made transparent. No pixel is drawn or changed.
Needs assets/hoenn/berry-trees/ from fetch_pret.py, and Pillow."""
import os

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SRC = os.path.join(ROOT, 'assets/hoenn/berry-trees')
OUT = os.path.join(ROOT, 'assets/hoenn/plots')
# the five flavours: spicy Cheri, sour Aspear, sweet Pecha, dry Chesto, bitter Rawst, and the two young stages
NAMES = ['cheri', 'aspear', 'pecha', 'chesto', 'rawst', 'sprout', 'dirt_pile']


def main():
    os.makedirs(OUT, exist_ok=True)
    for name in NAMES:
        image = Image.open(os.path.join(SRC, name + '.png'))
        image.info['transparency'] = 0
        image.save(os.path.join(OUT, name + '.png'), transparency=0)
        print('wrote', name)


if __name__ == '__main__':
    main()
