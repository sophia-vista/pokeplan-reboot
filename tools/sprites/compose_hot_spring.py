"""CARE's hot spring: Lavaridge Town's spring composed from Emerald's own metatiles (pret/pokeemerald).

No pixel is drawn here: every cell is a whole metatile of the town's map, rearranged. Writes assets/scenes/spring.png.
"""
import io, json, pathlib, struct, urllib.request
from PIL import Image

RAW = 'https://raw.githubusercontent.com/pret/pokeemerald/9103e529c2fbdd7add4a1ff3350c6c1f92112c42/'
OUT = pathlib.Path(__file__).resolve().parents[2] / 'assets' / 'scenes' / 'spring.png'


def get(path):
    return urllib.request.urlopen(RAW + path).read()


layout = next(l for l in json.loads(get('data/layouts/layouts.json'))['layouts'] if l.get('name') == 'LavaridgeTown_Layout')
W = layout['width']
def tileset(kind, name):
    d = f'data/tilesets/{kind}/{name}/'
    tiles = Image.open(io.BytesIO(get(d + 'tiles.png')))
    meta = get(d + 'metatiles.bin')
    pals = []
    for i in range(16):
        lines = get(d + 'palettes/%02d.pal' % i).decode().split()[3:]
        pals.append([tuple(map(int, lines[j:j+3])) for j in range(0, 48, 3)])
    return tiles, [struct.unpack_from('<8H', meta, o) for o in range(0, len(meta), 16)], pals
prim = tileset('primary', 'general'); sec = tileset('secondary', 'lavaridge')
pals = prim[2][:6] + sec[2][6:]
def tile(n):
    img = prim[0] if n < 512 else sec[0]; n %= 512
    per = img.width // 8
    x, y = (n % per) * 8, (n // per) * 8
    if y >= img.height: return [0] * 64
    return list(img.crop((x, y, x + 8, y + 8)).getdata())
cells = struct.unpack(f'<{W * layout["height"]}H', get(layout['blockdata_filepath']))


def cell(col, row):
    return cells[row * W + col] & 0x3FF


# Columns of the scene, left to right, as (column of the town's map) per row band. 20 x 13 metatiles.
POOL = [2] + [3, 4] * 2 + [7]
SCENE = [[cell(16, r)] * 20 for r in (0, 1)]                                   # cliff
for r in (2, 3, 4, 6):                                                        # the pool between the trees
    trees, sand = [cell(18, r + 1), cell(19, r + 1)], [cell(4, 7)] * 5
    SCENE.append(sand + trees + [cell(c, r) for c in POOL] + trees + sand)
for r in range(7):                                                            # sand, with the two sand baths
    row = [cell(4, 7)] * 20
    if r in (1, 2):
        row[4] = row[15] = cell(3, 7 + r)
    SCENE.append(row)

out = Image.new('RGB', (20 * 16, len(SCENE) * 16))
px = out.load()
for gy, line in enumerate(SCENE):
    for gx, m in enumerate(line):
        meta = prim[1][m] if m < 512 else sec[1][m - 512]
        for layer in (0, 1):
            for q in range(4):
                e = meta[layer * 4 + q]
                pal = pals[e >> 12]
                for i, v in enumerate(tile(e & 0x3FF)):
                    if v % 16 == 0 and layer == 1:
                        continue
                    x, y = i % 8, i // 8
                    if e & 0x400:
                        x = 7 - x
                    if e & 0x800:
                        y = 7 - y
                    px[gx * 16 + (q % 2) * 8 + x, gy * 16 + (q // 2) * 8 + y] = pal[v % 16]
out.save(OUT, optimize=True)
print(OUT, out.size)
