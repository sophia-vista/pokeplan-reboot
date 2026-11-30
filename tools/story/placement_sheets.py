#!/usr/bin/env python3
"""Draws, for every STAGE or CINEMATIC scene of the story files on a ground map, the map with the story grid
(10 x 6 cells, as StoryPlayer's StageGrid lays it out) and every character's cells: S = where a `show` puts it,
numbers = the order of its `walk` cells, E = an `enter` start, X = an `exit` end. Use it to check that characters
stand on floor and not in the dark edge of a small map or on a wall. Art is read from assets/, never changed.

usage: placement_sheets.py OUTDIR [scene-id-prefix ...]
"""
import glob, os, re, sys
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
STORY = os.path.join(ROOT, "world-core/src/commonMain/kotlin/app/pokeplan/world/story")
COLORS = [(255, 70, 70), (70, 160, 255), (80, 220, 90), (255, 200, 40), (220, 90, 255), (60, 230, 230), (255, 140, 40), (240, 240, 240)]


def places():
    return dict(re.findall(r'const val (\w+) = "([^"]+)"', open(os.path.join(STORY, "StoryPlaces.kt")).read()))


def map_file(name):
    low = {os.path.basename(f).lower().replace("_", "-"): f for f in glob.glob(os.path.join(ROOT, "assets/*maps/*.png"))}
    if name.startswith("map:"):
        n = name[4:]
        return low.get(n + ".png") or low.get(n.replace("sky-", "", 1) + ".png")
    if name.startswith("fa-"):
        return low.get("friend-area-" + name[3:] + ".png")
    return None


def scenes():
    pl = places()
    for f in sorted(glob.glob(os.path.join(STORY, "*.kt"))):
        src = open(f).read()
        starts = [(m.start(), m.group(1), m.group(2), m.group(3)) for m in re.finditer(r'(stage|cinematic)\("([^"]+)", "[^"]*", (StoryPlaces\.\w+|"[^"]+")', src)]
        allstarts = [m.start() for m in re.finditer(r'\n        (stage|dungeon|dialogue|cinematic)\(', src)] + [len(src)]
        for pos, kind, sid, bg in starts:
            end = min(s for s in allstarts if s > pos)
            bgname = pl.get(bg.split(".")[-1]) if bg.startswith("Story") else bg.strip('"')
            yield sid, kind, bgname, src[pos:end]


def events(block):
    f = r"(-?\d+\.?\d*)f?"
    pat = re.compile(r'(show\(("?[\w]+"?|BUDDY),\s*%s,\s*%s)|(enter\(("?\w+"?),\s*%s(?:,\s*%s)?(?:,\s*(?:fromLeft = )?(true|false))?\))|(walk\(("?\w+"?),([^\n]*?)\)\s*(?:\n|;|\}))|(exit\(("?\w+"?)(?:,\s*%s)?(?:,\s*(?:toRight = )?(true|false))?\))|(camera\(%s,\s*%s)' % (f, f, f, f, f, f, f))
    for m in pat.finditer(block):
        g = m.groups()
        if g[0]: yield ("S", g[1].strip('"'), [(float(g[2]), float(g[3]))])
        elif g[4]:
            y = float(g[7]) if g[7] else 3.0
            left = g[8] != "false"
            yield ("E", g[5].strip('"'), [(-1.0 if left else 11.0, y), (float(g[6]), y)])
        elif g[9]:
            cells = [(float(a), float(b)) for a, b in re.findall(r"(-?\d+\.?\d*)f?\s+to\s+(-?\d+\.?\d*)f?", g[11])]
            yield ("W", g[10].strip('"'), cells)
        elif g[12]:
            yield ("X", g[13].strip('"'), [(11.0 if g[15] != "false" else -1.0, float(g[14]) if g[14] else 3.0)])
        elif g[16]:
            yield ("C", "camera", [(float(g[17]), float(g[18]))])


def draw(sid, kind, bg, block, out):
    f = map_file(bg)
    if not f: print("no map for", sid, bg); return
    im = Image.open(f).convert("RGB"); w, h = im.size
    cell = min(40, min(w / 10, h / 6)); x0 = (w - cell * 10) / 2; y0 = (h - cell * 6) / 2
    S = 3 if w < 700 else 2
    big = im.resize((w * S, h * S), Image.NEAREST); d = ImageDraw.Draw(big)
    for i in range(11):
        x = (x0 + i * cell) * S; d.line([(x, y0 * S), (x, (y0 + 6 * cell) * S)], fill=(255, 0, 255), width=1); d.text((x + 3, y0 * S + 2), str(i), fill=(255, 255, 0))
    for j in range(7):
        y = (y0 + j * cell) * S; d.line([(x0 * S, y), ((x0 + 10 * cell) * S, y)], fill=(255, 0, 255), width=1); d.text((x0 * S + 3, y + 2), str(j), fill=(0, 255, 255))
    who = {}
    last = {}
    def at(p): return ((x0 + p[0] * cell) * S, (y0 + p[1] * cell) * S)
    for tag, name, cells in events(block):
        col = COLORS[who.setdefault(name, len(who)) % len(COLORS)]
        pts = [at(c) for c in cells]
        if name in last and tag in ("W", "X"): pts = [last[name]] + pts
        for a, b in zip(pts, pts[1:]): d.line([a, b], fill=col, width=2)
        for i, p in enumerate(pts):
            label = {"S": "S", "E": "E", "X": "X", "C": "cam"}.get(tag, str(i + 1) if tag == "W" else "")
            d.ellipse([p[0] - 5, p[1] - 5, p[0] + 5, p[1] + 5], outline=col, width=2)
            d.text((p[0] + 7, p[1] - 6), f"{name[:8]} {label}", fill=col)
        last[name] = pts[-1]
    big.save(os.path.join(out, sid + ".png")); print(sid, bg, f"{w}x{h}")


if __name__ == "__main__":
    out = sys.argv[1]; prefixes = sys.argv[2:]
    os.makedirs(out, exist_ok=True)
    for sid, kind, bg, block in scenes():
        if not prefixes or any(sid.startswith(p) for p in prefixes): draw(sid, kind, bg, block, out)
