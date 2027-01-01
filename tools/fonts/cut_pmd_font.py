#!/usr/bin/env python3
import os

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SHEET = os.path.join(ROOT, 'assets/fonts/pmd-dialogue.png')
OUT = os.path.join(ROOT, 'assets/fonts/pmd-dialogue.tsv')
COLUMNS = 13
ROWS = [
    ('abcdefghijklm', 0),
    ('nopqrstuvwxyz', 1),
    ('ABCDEFGHIJKLM', 2),
    ('NOPQRSTUVWXYZ', 3),
    ('1234567890:+-', 4),
    (',.¡!¿?‘’“”♂♀_', 5),
    ('àáâãäåæçèéêëì', 6),
    ('íîïðñòóôõöøœš', 7),
    ('þùúûüýÿž', 8),
    ('ÀÁÂÃÄÅÆÇÈÉÊËÌ', 9),
    ('ÍÎÏÐÑÒÓÔÕÖØŒŠ', 10),
    ('ÞÙÚÛÜÝŸŽß…', 11),
]
BASE = {0: 'a', 1: 'n', 2: 'A', 3: 'N', 4: '1', 5: '?', 6: 'à', 7: 'ñ', 8: 'ù', 9: 'À', 10: 'Ñ', 11: 'Ù'}
SHEET_HEIGHT = 200
MARKS_BASELINE = 212
MARKS = [
    ('(', 0, '.#|#.|#.|#.|#.|#.|#.|.#'),
    (')', 0, '#.|.#|.#|.#|.#|.#|.#|#.'),
    ('/', 0, '..#|..#|.#.|.#.|.#.|.#.|#..|#..'),
    ('%', 0, '##..#|##..#|...#.|..#..|..#..|.#...|#..##|#..##'),
    ('&', 0, '.##..|#..#.|#..#.|.##..|#.#.#|#..#.|#..#.|.##.#'),
    ('₱', 0, '.###..|.#..#.|######|.#..#.|######|.###..|.#....|.#....'),
    ('=', 2, '####|....|####'),
    ('*', 4, '#.#|.#.|#.#'),
    ('#', 1, '.#.#.|#####|.#.#.|.#.#.|#####|.#.#.'),
    ('–', 3, '####'),
    ('—', 3, '######'),
]


def bands(im):
    w, h = im.size
    rows = [any(im.getpixel((x, y))[3] for x in range(w)) for y in range(h)]
    out, s = [], None
    for y, v in enumerate(rows + [False]):
        if v and s is None:
            s = y
        if not v and s is not None:
            out.append((s, y - 1))
            s = None
    return out


def draw_marks(sheet):
    im = Image.new('RGBA', (sheet.width, MARKS_BASELINE + 4), (0, 0, 0, 0))
    im.paste(sheet.crop((0, 0, sheet.width, SHEET_HEIGHT)), (0, 0))
    lines = []
    x = 5
    for ch, up, art in MARKS:
        rows = art.split('|')
        w, h = len(rows[0]) + 1, len(rows) + 1
        dy = -h - up
        y = MARKS_BASELINE + dy
        ink = {(x + c, y + r) for r, row in enumerate(rows) for c, v in enumerate(row) if v == '#'}
        for px, py in ink:
            for shadow in ((px + 1, py), (px, py + 1), (px + 1, py + 1)):
                if shadow not in ink:
                    im.putpixel(shadow, (0, 0, 0, 255))
        for point in ink:
            im.putpixel(point, (248, 248, 248, 255))
        lines.append(f'{ch}\t{x}\t{y}\t{w}\t{h}\t{dy}')
        x += 15
    return im, lines


def tall_e_acute(im, lines):
    at = {line[0]: i for i, line in enumerate(lines)}
    (ex, ey, ew, eh), (ax, ay) = [int(v) for v in lines[at['E']].split('\t')[1:5]], [int(v) for v in lines[at['\u00c9']].split('\t')[1:3]]
    accent, letter = im.crop((ax + 1, ay, ax + 1 + ew, ay + 3)), im.crop((ex, ey, ex + ew, ey + eh))
    x, y = im.width - ew - 1, MARKS_BASELINE - eh - 3
    im.paste(accent, (x, y))
    im.paste(letter, (x, y + 3))
    lines[at['\u00c9']] = f'\u00c9\t{x}\t{y}\t{ew}\t{eh + 3}\t{-eh - 3}'


def main():
    im = Image.open(SHEET).convert('RGBA')
    w = im.width
    band = bands(im)
    cell = w / COLUMNS
    lines = []
    for chars, r in ROWS:
        y0, y1 = band[r]
        boxes = {}
        for i, ch in enumerate(chars):
            xs = range(int(i * cell), int((i + 1) * cell))
            pts = [(x, y) for x in xs for y in range(y0, y1 + 1) if x < w and im.getpixel((x, y))[3]]
            if not pts:
                continue
            boxes[ch] = (min(p[0] for p in pts), min(p[1] for p in pts), max(p[0] for p in pts), max(p[1] for p in pts))
        base = boxes[BASE[r]][3] + 1
        for ch, (x0, ty, x1, by) in boxes.items():
            lines.append(f'{ch}\t{x0}\t{ty}\t{x1 - x0 + 1}\t{by - ty + 1}\t{ty - base}')
    im, marks = draw_marks(im)
    lines += marks
    tall_e_acute(im, lines)
    im.save(SHEET)
    with open(OUT, 'w', encoding='utf-8', newline='\n') as fh:
        fh.write('\n'.join(lines) + '\n')
    print(len(lines), 'glyphs')


if __name__ == '__main__':
    main()
