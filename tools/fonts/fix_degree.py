import os

from fontTools.ttLib import TTFont
from fontTools.ttLib.tables._g_l_y_f import GlyphCoordinates

U = 157
FONT = os.path.join(os.path.dirname(__file__), '..', '..', 'assets', 'fonts', 'pokemon_dp_bold.ttf')

t = TTFont(FONT)
g = t['glyf']['degree']
g.expand(t['glyf'])
coords, ends, flags = [], [], []
start = 0
for end in g.endPtsOfContours:
    points = list(g.coordinates)[start:end + 1]
    if max(x for x, _ in points) <= 5 * U:
        coords += points
        flags += list(g.flags)[start:end + 1]
        ends.append(len(coords) - 1)
    start = end + 1
g.coordinates, g.flags, g.endPtsOfContours, g.numberOfContours = GlyphCoordinates(coords), flags, ends, len(ends)
g.recalcBounds(t['glyf'])
t['hmtx']['degree'] = (6 * U, g.xMin)
t.save(FONT)
