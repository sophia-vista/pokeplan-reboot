#!/usr/bin/env python3
import os
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'assets/maison')
BEHIND = (32, 24, 44, 255)
TIGHTER = 0.78
AIM = 0.55
PICTURES = (
    ('stage', 'hall', (1355, 1000, 2635, 2152), 1, (960, 864)),
    ('room', 'lobby', (1100, 1700, 2900, 3320), TIGHTER, (960, 864)),
    ('lobby', 'lobby', (200, 1250, 3800, 2850), TIGHTER, (2160, 960)),
)


def closer(box, zoom):
    x0, y0, x1, y1 = box
    cx, cy = (x0 + x1) / 2, y0 + (y1 - y0) * AIM
    return tuple(round(c + (v - c) * zoom) for v, c in ((x0, cx), (y0, cy), (x1, cx), (y1, cy)))


def main():
    if len(sys.argv) < 3:
        sys.exit('usage: compose_maison_xy.py <folder of the XY Maison models> <three package folder>')
    with tempfile.TemporaryDirectory() as work:
        script = os.path.join(ROOT, 'tools/sprites/render_maison_xy.js')
        subprocess.run(['node', script, sys.argv[1], sys.argv[2], work], check=True)
        for name, source, box, zoom, size in PICTURES:
            shot = Image.open(os.path.join(work, f'{source}.png')).convert('RGBA')
            flat = Image.new('RGBA', shot.size, BEHIND)
            flat.alpha_composite(shot)
            picture = flat.crop(closer(box, zoom)).resize(size, Image.Resampling.LANCZOS).convert('RGB')
            picture.quantize(256, dither=Image.Dither.FLOYDSTEINBERG).save(os.path.join(OUT, f'{name}.png'), optimize=True)


if __name__ == '__main__':
    main()
