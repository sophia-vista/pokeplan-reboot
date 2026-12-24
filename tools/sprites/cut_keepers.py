import io
import pathlib
import urllib.request

from PIL import Image

ASSETS = pathlib.Path(__file__).resolve().parents[2] / 'assets'
URL = 'https://raw.githubusercontent.com/PMDCollab/SpriteCollab/master/sprite/0352/0001/Idle-Anim.png'
FRAME = (32, 48)
COUNT = 4

sheet = Image.open(io.BytesIO(urllib.request.urlopen(URL).read())).convert('RGBA')
frames = [sheet.crop((i * FRAME[0], 0, (i + 1) * FRAME[0], FRAME[1])) for i in range(COUNT)]
boxes = [f.getbbox() for f in frames]
half = max(max(FRAME[0] // 2 - b[0], b[2] - FRAME[0] // 2) for b in boxes)
top, bottom = min(b[1] for b in boxes), max(b[3] for b in boxes)
strip = Image.new('RGBA', (half * 2 * COUNT, bottom - top))
for i, f in enumerate(frames):
    strip.paste(f.crop((FRAME[0] // 2 - half, top, FRAME[0] // 2 + half, bottom)), (i * half * 2, 0))
strip.save(ASSETS / 'npc' / 'kecleon-purple.png', optimize=True)
print(strip.size)
