import copy
import os

from fontTools.ttLib import TTFont
from fontTools.ttLib.tables._g_l_y_f import Glyph, GlyphCoordinates

U = 157
FONTS = os.path.join(os.path.dirname(__file__), '..', '..', 'assets', 'fonts')
RUBLE = 0x20BD


def add_ruble(name, bar_row, advance):
    path = os.path.join(FONTS, name)
    t = TTFont(path, recalcTimestamp=False)
    if RUBLE in t.getBestCmap():
        return
    p = t['glyf'][t.getBestCmap()[ord('P')]]
    g = Glyph()
    coords = [(x + U, y) for x, y in p.coordinates]
    ends, flags = list(p.endPtsOfContours), list(p.flags)
    left, right, low = 0, 5 * U, bar_row * U
    coords += [(left, low), (left, low + U), (right, low + U), (right, low)]
    flags += [1] * 4
    ends.append(len(coords) - 1)
    g.numberOfContours, g.coordinates, g.flags, g.endPtsOfContours = len(ends), GlyphCoordinates(coords), flags, ends
    g.program = copy.deepcopy(p.program)
    order = t.getGlyphOrder() + ['ruble']
    t.setGlyphOrder(order)
    t['glyf'].glyphs['ruble'] = g
    t['glyf'].glyphOrder = order
    g.recalcBounds(t['glyf'])
    t['hmtx']['ruble'] = (advance, g.xMin)
    for table in t['cmap'].tables:
        if table.isUnicode():
            table.cmap[RUBLE] = 'ruble'
    t.save(path)


add_ruble('pokemon_dp.ttf', bar_row=2, advance=1099)
add_ruble('pokemon_dp_bold.ttf', bar_row=1, advance=1256)
