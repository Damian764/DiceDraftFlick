#!/usr/bin/env python3
"""Adds the Polish letters to Jersey 10, built on its own 75-unit pixel grid.

    python3 tools/polish_font.py app/src/main/res/font/jersey10.ttf

Safe to run again: letters the font already has are left alone.
"""
import sys

from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont

PX = 75

font = TTFont(sys.argv[1])
glyf, hmtx = font["glyf"], font["hmtx"]
cmap = font.getBestCmap()


def square(pen, x, y, w=1, h=1):
    """A block of pixels, wound clockwise as TrueType outlines are."""
    x0, y0, x1, y1 = x * PX, y * PX, (x + w) * PX, (y + h) * PX
    pen.moveTo((x0, y0))
    pen.lineTo((x0, y1))
    pen.lineTo((x1, y1))
    pen.lineTo((x1, y0))
    pen.closePath()


def add(char, base, marks, shift=0, extra=0):
    """[marks] are (x, y, width, height) in pixels, relative to the unshifted base."""
    if ord(char) in cmap:
        return
    source = cmap[ord(base)]
    pen = TTGlyphPen(None)
    coords, ends, flags = glyf[source].getCoordinates(glyf)
    start = 0
    for end in ends:
        points = [(x + shift * PX, y) for x, y in coords[start:end + 1]]
        assert all(flags[start:end + 1][i] & 1 for i in range(len(points))), "expected straight edges"
        pen.moveTo(points[0])
        for point in points[1:]:
            pen.lineTo(point)
        pen.closePath()
        start = end + 1
    for x, y, w, h in marks:
        square(pen, x + shift, y, w, h)
    name = "uni%04X" % ord(char)
    order = font.getGlyphOrder()
    font.setGlyphOrder(order + [name])
    glyf.glyphOrder = font.getGlyphOrder()
    glyph = pen.glyph()
    glyf[name] = glyph
    glyph.recalcBounds(glyf)
    hmtx[name] = (hmtx[source][0] + extra * PX, glyph.xMin)
    for table in font["cmap"].tables:
        if table.isUnicode():
            table.cmap[ord(char)] = name
    cmap[ord(char)] = name


def width(base):
    glyph = glyf[cmap[ord(base)]]
    glyph.recalcBounds(glyf)
    return glyph.xMax // PX


def acute(char, base, top):
    mid = width(base) // 2
    add(char, base, [(mid, top + 1, 2, 1), (mid + 1, top + 2, 2, 1)])


def dot(char, base, top):
    add(char, base, [((width(base) - 2) // 2, top + 1, 2, 2)])


def ogonek(char, base):
    right = width(base)
    add(char, base, [(right - 2, -1, 2, 1), (right - 2, -2, 1, 1), (right - 1, -3, 2, 1)])


LOWER, UPPER = 8, 10  # height of small and capital letters, in pixels
for small, capital, base in (("ć", "Ć", "c"), ("ń", "Ń", "n"), ("ś", "Ś", "s"), ("ź", "Ź", "z")):
    acute(small, base, LOWER)
    acute(capital, base.upper(), UPPER)
dot("ż", "z", LOWER)
dot("Ż", "Z", UPPER)
for small, base in (("ą", "a"), ("ę", "e")):
    ogonek(small, base)
    ogonek(small.upper(), base.upper())
# The slash through L needs a pixel of room on each side of the stem.
add("ł", "l", [(-1, 3, 1, 1), (2, 5, 1, 1)], shift=1, extra=2)
add("Ł", "L", [(-1, 3, 1, 1), (2, 5, 1, 1)], shift=1, extra=1)

font["maxp"].numGlyphs = len(font.getGlyphOrder())
font.save(sys.argv[1])
