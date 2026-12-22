#!/usr/bin/env python3
"""Centre the capitals of the Pokemon DP fonts in a line exactly one font size tall (no line gap).

The fonts' own metrics put the letters low and added a 12% gap; lifting them with a baseline shift in the
theme stretched every wrapped line to about 1.4 times its size. No glyph is touched. Safe to run again.
"""
import os

from fontTools.ttLib import TTFont

FONTS = os.path.join(os.path.dirname(__file__), '..', '..', 'assets', 'fonts')

for name in ('pokemon_dp.ttf', 'pokemon_dp_bold.ttf'):
    path = os.path.join(FONTS, name)
    font = TTFont(path)
    em = font['head'].unitsPerEm
    cap = font['glyf'][font.getBestCmap()[ord('H')]].yMax
    descent = (em - cap) // 2
    hhea, os2 = font['hhea'], font['OS/2']
    hhea.ascent, hhea.descent, hhea.lineGap = em - descent, -descent, 0
    os2.sTypoAscender, os2.sTypoDescender, os2.sTypoLineGap = em - descent, -descent, 0
    font.save(path)
    print(name, em - descent, descent)
