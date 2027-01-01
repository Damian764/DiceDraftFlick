#!/usr/bin/env python3
"""Draws the 32x32 pixel sprites and writes them into PixelSprites.kt.

Run from the repository root:  python3 tools/sprites.py [preview.png]
"""
import sys
from PIL import Image, ImageDraw

N = 32
OUTLINE = (24, 16, 32)
# name: base colour. Light and shadow shades are derived.
COLORS = {
    "skin": (122, 178, 62), "leather": (133, 84, 48), "steel": (150, 166, 188),
    "blade": (214, 224, 236), "gold": (242, 193, 78), "red": (206, 58, 62),
    "blue": (58, 104, 168), "flesh": (236, 190, 150), "rock": (138, 132, 120),
    "moss": (96, 142, 58), "crystal": (176, 226, 240), "robe": (104, 52, 150),
    "hat": (72, 34, 112), "pale": (204, 186, 218), "glow": (70, 240, 180),
    "iron": (108, 118, 134), "dark": (64, 68, 82), "cloak": (60, 96, 82),
    "slime": (82, 186, 130), "bone": (232, 224, 200), "stone": (128, 122, 148),
    "wing": (86, 80, 112), "fire": (255, 156, 60), "black": (30, 24, 36),
    "white": (250, 250, 250), "eye": (255, 220, 60),
}
FLAT = {"black", "white", "eye", "glow", "fire"}


class Sprite:
    def __init__(self):
        self.px = [[None] * N for _ in range(N)]

    def _paint(self, color, draw):
        mask = Image.new("1", (N, N), 0)
        draw(ImageDraw.Draw(mask))
        for y in range(N):
            for x in range(N):
                if mask.getpixel((x, y)):
                    self.px[y][x] = color

    def rect(self, c, x0, y0, x1, y1):
        self._paint(c, lambda d: d.rectangle([x0, y0, x1, y1], fill=1))

    def oval(self, c, x0, y0, x1, y1):
        self._paint(c, lambda d: d.ellipse([x0, y0, x1, y1], fill=1))

    def poly(self, c, *pts):
        self._paint(c, lambda d: d.polygon(list(zip(pts[::2], pts[1::2])), fill=1, outline=1))

    def dot(self, c, *pts):
        for x, y in zip(pts[::2], pts[1::2]):
            self.px[y][x] = c

    def render(self):
        """Adds light from the top left, shadow bottom right and a dark outline."""
        def at(x, y):
            return self.px[y][x] if 0 <= x < N and 0 <= y < N else None
        out = [[None] * N for _ in range(N)]
        for y in range(N):
            for x in range(N):
                c = self.px[y][x]
                if c is None:
                    if any(at(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                        out[y][x] = OUTLINE
                    continue
                base = COLORS[c]
                if c not in FLAT:
                    if at(x, y - 1) != c or at(x - 1, y) != c:
                        base = tuple(min(255, int(v * 1.22 + 14)) for v in base)
                    elif at(x, y + 1) != c or at(x + 1, y) != c:
                        base = tuple(int(v * 0.68) for v in base)
                out[y][x] = base
        return out


def hero():
    s = Sprite()
    s.rect("red", 15, 1, 17, 6)
    s.rect("steel", 11, 26, 14, 30); s.rect("steel", 18, 26, 21, 30)
    s.rect("blue", 10, 18, 22, 25); s.rect("gold", 10, 24, 22, 24)
    s.oval("steel", 8, 4, 23, 19)
    s.rect("flesh", 11, 11, 21, 16); s.rect("black", 13, 12, 14, 13); s.rect("black", 18, 12, 19, 13)
    s.rect("steel", 15, 8, 16, 11)
    s.poly("blade", 23, 18, 28, 4, 30, 3, 30, 6, 26, 20)
    s.rect("gold", 21, 19, 28, 20); s.rect("leather", 23, 21, 24, 23); s.rect("flesh", 22, 20, 24, 22)
    s.oval("leather", 2, 16, 13, 28); s.oval("steel", 6, 20, 9, 24)
    return s


def goblin():
    s = Sprite()
    s.poly("skin", 10, 9, 1, 6, 3, 10, 10, 15); s.poly("skin", 22, 9, 30, 6, 28, 10, 22, 15)
    s.rect("skin", 11, 25, 13, 30); s.rect("skin", 19, 25, 21, 30)
    s.poly("leather", 11, 17, 21, 17, 23, 27, 9, 27); s.rect("gold", 11, 22, 21, 23)
    s.rect("skin", 7, 18, 10, 23); s.rect("skin", 22, 18, 24, 22)
    s.oval("skin", 8, 3, 23, 18)
    s.rect("eye", 11, 9, 13, 11); s.rect("eye", 18, 9, 20, 11); s.dot("black", 13, 10, 18, 10)
    s.rect("black", 12, 14, 19, 15); s.dot("white", 13, 14, 18, 14)
    s.rect("skin", 15, 11, 16, 13)
    s.poly("blade", 24, 19, 29, 9, 31, 8, 30, 13, 26, 21); s.rect("leather", 23, 20, 26, 23)
    return s


def golem():
    s = Sprite()
    s.rect("rock", 9, 24, 14, 30); s.rect("rock", 18, 24, 23, 30)
    s.poly("rock", 7, 12, 25, 12, 27, 20, 22, 26, 10, 26, 5, 20)
    s.rect("rock", 1, 14, 6, 25); s.oval("rock", 0, 21, 8, 29)
    s.rect("rock", 26, 14, 30, 25); s.oval("rock", 23, 21, 31, 29)
    s.rect("rock", 11, 6, 21, 15)
    s.poly("crystal", 14, 6, 16, 0, 18, 6)
    s.poly("crystal", 5, 13, 3, 5, 10, 12); s.poly("crystal", 22, 12, 28, 5, 27, 13)
    s.rect("moss", 6, 12, 11, 14); s.rect("moss", 21, 12, 26, 13); s.dot("moss", 7, 15, 9, 15, 23, 14, 13, 24, 14, 24, 14, 25)
    s.rect("black", 7, 15, 7, 24); s.rect("black", 25, 15, 25, 24)
    s.rect("black", 9, 16, 23, 16); s.rect("black", 12, 23, 20, 23)
    s.rect("white", 13, 9, 14, 10); s.rect("white", 18, 9, 19, 10)
    s.rect("black", 13, 13, 19, 13); s.dot("black", 15, 17, 16, 18, 16, 19, 17, 20, 12, 21)
    return s


def weaver():
    s = Sprite()
    s.poly("robe", 12, 14, 20, 14, 27, 30, 5, 30)
    s.rect("gold", 11, 21, 21, 22); s.rect("hat", 15, 23, 16, 29)
    s.oval("pale", 10, 8, 21, 19)
    s.poly("hat", 9, 10, 17, 0, 22, 4, 19, 4, 22, 10); s.rect("hat", 5, 10, 26, 11)
    s.rect("glow", 12, 13, 13, 14); s.rect("glow", 18, 13, 19, 14); s.rect("black", 14, 17, 17, 17)
    s.rect("robe", 5, 18, 10, 21); s.rect("pale", 3, 19, 5, 21)
    s.rect("leather", 27, 12, 28, 30); s.oval("glow", 24, 5, 30, 11); s.dot("white", 26, 7)
    s.rect("robe", 22, 18, 27, 21); s.rect("pale", 26, 19, 28, 21)
    return s


def warden():
    s = Sprite()
    s.poly("red", 8, 12, 24, 12, 28, 29, 4, 29)
    s.rect("dark", 10, 24, 14, 30); s.rect("dark", 18, 24, 22, 30)
    s.rect("iron", 9, 13, 23, 24); s.rect("dark", 9, 22, 23, 23); s.rect("gold", 15, 16, 16, 19)
    s.oval("dark", 3, 11, 12, 19); s.oval("dark", 20, 11, 29, 19)
    s.rect("iron", 4, 18, 8, 25); s.rect("iron", 24, 18, 26, 25)
    s.rect("iron", 11, 3, 21, 13)
    s.poly("bone", 11, 6, 6, 4, 5, 0, 8, 3, 12, 3); s.poly("bone", 21, 6, 26, 4, 27, 0, 24, 3, 20, 3)
    s.rect("black", 12, 7, 20, 9); s.rect("fire", 13, 8, 14, 8); s.rect("fire", 18, 8, 19, 8)
    s.rect("dark", 15, 9, 16, 12)
    s.rect("leather", 27, 3, 28, 30); s.poly("blade", 28, 3, 31, 2, 31, 14, 28, 12)
    return s


def cutpurse():
    s = Sprite()
    s.rect("black", 11, 26, 14, 30); s.rect("black", 18, 26, 21, 30)
    s.poly("cloak", 11, 13, 21, 13, 26, 27, 6, 27)
    s.rect("leather", 10, 21, 22, 22); s.rect("gold", 15, 21, 16, 22)
    s.oval("cloak", 8, 2, 23, 18); s.poly("cloak", 15, 2, 20, 0, 19, 4)
    s.rect("flesh", 11, 8, 20, 15); s.rect("black", 11, 10, 20, 12)
    s.dot("white", 13, 11, 18, 11); s.rect("cloak", 11, 14, 20, 16)
    s.oval("leather", 22, 19, 30, 28); s.rect("gold", 25, 18, 27, 19); s.dot("gold", 26, 23)
    s.poly("blade", 6, 20, 1, 12, 2, 11, 8, 17); s.rect("flesh", 6, 19, 9, 22)
    return s


def ooze():
    s = Sprite()
    s.oval("slime", 3, 11, 28, 34); s.oval("slime", 7, 7, 17, 17); s.oval("slime", 17, 10, 26, 20)
    s.rect("slime", 2, 27, 30, 30)
    s.oval("bone", 18, 19, 25, 26); s.dot("black", 20, 22, 23, 22, 21, 25, 22, 25)
    s.rect("black", 9, 17, 11, 20); s.rect("black", 15, 16, 17, 19); s.dot("white", 9, 17, 15, 16)
    s.rect("black", 10, 24, 15, 25); s.dot("white", 9, 11, 10, 10, 11, 10, 5, 22)
    s.dot("slime", 3, 7, 29, 14)
    return s


def gargoyle():
    s = Sprite()
    s.poly("wing", 11, 14, 1, 3, 2, 12, 0, 18, 5, 17, 4, 23, 11, 20)
    s.poly("wing", 21, 14, 30, 3, 29, 12, 31, 18, 26, 17, 27, 23, 20, 20)
    s.rect("stone", 10, 24, 13, 29); s.rect("stone", 19, 24, 22, 29)
    s.rect("stone", 8, 29, 13, 30); s.rect("stone", 19, 29, 24, 30)
    s.oval("stone", 9, 13, 22, 26)
    s.rect("stone", 6, 17, 9, 23); s.rect("stone", 22, 17, 25, 23)
    s.oval("stone", 9, 5, 22, 16)
    s.poly("bone", 10, 8, 8, 1, 14, 6); s.poly("bone", 21, 8, 23, 1, 17, 6)
    s.rect("fire", 12, 9, 13, 10); s.rect("fire", 18, 9, 19, 10)
    s.rect("black", 13, 13, 18, 14); s.dot("white", 14, 13, 17, 13)
    s.rect("dark", 10, 18, 10, 23); s.rect("dark", 21, 18, 21, 23); s.rect("dark", 12, 18, 19, 18)
    s.rect("dark", 15, 19, 16, 23); s.dot("white", 9, 30, 12, 30, 20, 30, 23, 30)
    return s


def rogue():
    s = Sprite()
    s.rect("black", 11, 26, 14, 30); s.rect("black", 18, 26, 21, 30)
    s.poly("robe", 9, 17, 23, 17, 25, 27, 7, 27)
    s.rect("leather", 10, 18, 21, 25); s.rect("gold", 10, 22, 21, 22)
    s.oval("robe", 8, 3, 23, 19); s.poly("robe", 9, 8, 3, 6, 8, 13)
    s.rect("flesh", 11, 10, 21, 16); s.rect("black", 13, 11, 14, 12); s.rect("black", 18, 11, 19, 12)
    s.rect("red", 11, 14, 21, 17)
    s.poly("blade", 24, 19, 29, 10, 31, 9, 30, 13, 26, 21); s.rect("leather", 22, 20, 25, 22)
    s.poly("blade", 7, 19, 2, 10, 0, 9, 1, 13, 5, 21); s.rect("leather", 6, 20, 9, 22)
    return s


def berserker():
    s = Sprite()
    s.rect("leather", 10, 26, 14, 30); s.rect("leather", 18, 26, 22, 30)
    s.rect("flesh", 9, 15, 22, 23); s.rect("leather", 9, 22, 22, 26); s.rect("gold", 15, 22, 16, 23)
    s.rect("flesh", 5, 16, 8, 23); s.rect("flesh", 23, 16, 26, 22)
    s.oval("flesh", 9, 4, 22, 17)
    s.poly("red", 9, 11, 8, 3, 13, 5, 16, 1, 19, 5, 23, 3, 22, 11, 19, 7, 12, 7)
    s.rect("black", 12, 10, 14, 11); s.rect("black", 18, 10, 20, 11)
    s.poly("red", 11, 13, 21, 13, 19, 20, 16, 18, 13, 20)
    s.rect("leather", 26, 5, 27, 27); s.poly("blade", 27, 5, 31, 3, 31, 14, 27, 12)
    s.poly("blade", 25, 6, 22, 5, 22, 12, 25, 11)
    return s


def skeleton():
    s = Sprite()
    s.rect("bone", 12, 25, 13, 30); s.rect("bone", 19, 25, 20, 30)
    s.rect("dark", 11, 18, 21, 25); s.rect("bone", 15, 17, 17, 25)
    s.rect("bone", 12, 19, 20, 19); s.rect("bone", 12, 21, 20, 21); s.rect("bone", 13, 23, 19, 23)
    s.oval("bone", 9, 3, 23, 17)
    s.rect("black", 12, 8, 14, 11); s.rect("black", 18, 8, 20, 11); s.dot("fire", 13, 10, 19, 10)
    s.rect("black", 13, 14, 19, 14); s.dot("bone", 14, 14, 16, 14, 18, 14)
    s.poly("leather", 25, 4, 28, 6, 30, 12, 30, 20, 28, 26, 25, 28, 27, 22, 28, 16, 27, 10)
    s.rect("blade", 25, 4, 25, 28); s.rect("bone", 21, 17, 25, 18)
    return s


def wraith():
    s = Sprite()
    s.poly("crystal", 16, 1, 24, 7, 25, 17, 29, 27, 24, 24, 22, 30, 18, 25, 15, 30, 12, 24, 7, 29, 7, 17, 8, 7)
    s.oval("dark", 10, 6, 22, 17)
    s.rect("glow", 12, 10, 14, 11); s.rect("glow", 18, 10, 20, 11)
    s.poly("crystal", 7, 17, 1, 14, 0, 20, 7, 22); s.poly("crystal", 25, 17, 31, 14, 31, 20, 25, 22)
    s.dot("white", 4, 6, 28, 5, 3, 26, 29, 29)
    return s


def revenant():
    s = Sprite()
    s.rect("iron", 10, 25, 14, 30); s.rect("iron", 19, 25, 23, 30)
    s.rect("dark", 10, 15, 23, 25); s.rect("moss", 14, 18, 16, 24)
    s.oval("iron", 10, 3, 22, 16); s.rect("black", 12, 9, 20, 12); s.dot("glow", 13, 10, 18, 10)
    s.rect("bone", 14, 13, 18, 15); s.dot("black", 15, 14, 17, 14)
    s.poly("steel", 1, 13, 12, 13, 12, 24, 7, 29, 1, 24); s.rect("iron", 5, 16, 7, 24); s.rect("iron", 3, 18, 10, 19)
    s.poly("blade", 24, 18, 27, 2, 29, 4, 28, 19); s.rect("leather", 23, 19, 30, 20); s.rect("leather", 25, 21, 26, 24)
    return s


def imp():
    s = Sprite()
    s.poly("wing", 9, 15, 1, 8, 3, 17, 1, 20, 6, 19, 10, 22); s.poly("wing", 23, 15, 31, 8, 29, 17, 31, 20, 26, 19, 22, 22)
    s.rect("red", 12, 24, 14, 29); s.rect("red", 18, 24, 20, 29)
    s.oval("red", 11, 17, 21, 26)
    s.oval("red", 9, 6, 23, 19)
    s.poly("bone", 10, 9, 7, 2, 13, 7); s.poly("bone", 22, 9, 25, 2, 19, 7)
    s.rect("eye", 12, 11, 14, 12); s.rect("eye", 18, 11, 20, 12); s.dot("black", 13, 12, 19, 12)
    s.rect("black", 12, 15, 20, 16); s.dot("white", 13, 15, 15, 15, 17, 15, 19, 15)
    s.poly("fire", 25, 27, 28, 22, 29, 25, 31, 23, 30, 29, 26, 30)
    return s


def hound():
    s = Sprite()
    s.rect("dark", 8, 23, 11, 30); s.rect("dark", 15, 24, 17, 30); s.rect("dark", 22, 23, 25, 30)
    s.oval("dark", 9, 14, 29, 26)
    s.poly("fire", 16, 15, 18, 9, 20, 14, 23, 8, 24, 14, 28, 11, 27, 18)
    s.poly("red", 28, 18, 31, 12, 31, 20)
    s.oval("dark", 1, 11, 15, 23); s.rect("dark", 0, 17, 8, 22)
    s.poly("dark", 8, 13, 9, 5, 13, 12); s.poly("dark", 2, 13, 2, 7, 7, 12)
    s.rect("fire", 5, 15, 7, 16); s.rect("fire", 11, 15, 12, 16)
    s.rect("black", 1, 20, 8, 21); s.dot("white", 2, 20, 4, 20, 6, 20)
    return s


def priest():
    s = Sprite()
    s.poly("dark", 9, 17, 23, 17, 27, 30, 5, 30)
    s.rect("red", 14, 18, 18, 30); s.rect("gold", 14, 22, 18, 22)
    s.oval("dark", 8, 4, 24, 19); s.oval("black", 11, 8, 21, 17)
    s.rect("fire", 13, 11, 14, 12); s.rect("fire", 18, 11, 19, 12)
    s.poly("red", 10, 7, 16, 0, 22, 7, 16, 5)
    s.rect("leather", 27, 9, 28, 30); s.poly("fire", 25, 9, 24, 4, 27, 6, 28, 1, 31, 6, 30, 9)
    s.rect("flesh", 24, 18, 27, 20); s.rect("flesh", 5, 19, 8, 21)
    return s


def drake():
    s = Sprite()
    s.poly("red", 11, 15, 1, 3, 2, 14, 0, 17, 5, 17, 6, 21, 11, 22); s.poly("red", 21, 15, 31, 3, 30, 14, 31, 17, 27, 17, 26, 21, 21, 22)
    s.rect("red", 9, 25, 13, 30); s.rect("red", 19, 25, 23, 30)
    s.oval("red", 8, 15, 24, 29); s.oval("gold", 12, 18, 20, 29)
    s.rect("red", 12, 10, 20, 18)
    s.oval("red", 8, 3, 24, 15)
    s.poly("bone", 10, 6, 5, 0, 14, 4); s.poly("bone", 22, 6, 27, 0, 18, 4)
    s.rect("eye", 11, 7, 13, 8); s.rect("eye", 19, 7, 21, 8); s.dot("black", 13, 8, 19, 8)
    s.rect("black", 11, 12, 21, 14); s.dot("white", 12, 12, 14, 12, 18, 12, 20, 12); s.rect("fire", 14, 13, 18, 14)
    return s


def mimic():
    s = Sprite()
    s.rect("leather", 4, 19, 27, 29); s.rect("gold", 4, 21, 27, 22)
    s.rect("gold", 7, 19, 8, 29); s.rect("gold", 23, 19, 24, 29)
    s.rect("black", 5, 13, 26, 18)
    s.poly("leather", 4, 12, 6, 4, 10, 2, 21, 2, 25, 4, 27, 12)
    s.rect("gold", 4, 11, 27, 12); s.rect("gold", 7, 4, 8, 12); s.rect("gold", 23, 4, 24, 12)
    for x in (6, 10, 14, 18, 22):
        s.poly("bone", x, 13, x + 3, 13, x + 1, 15)
        s.poly("bone", x, 18, x + 3, 18, x + 2, 16)
    s.rect("eye", 11, 6, 13, 8); s.rect("eye", 18, 6, 20, 8); s.dot("black", 12, 7, 19, 7)
    s.poly("red", 13, 17, 19, 17, 22, 22, 25, 25, 22, 27, 17, 23)
    return s


def soul_eater():
    s = Sprite()
    s.poly("hat", 9, 10, 23, 10, 28, 30, 23, 26, 19, 31, 15, 26, 11, 31, 8, 26, 4, 30)
    s.oval("hat", 8, 2, 23, 19)
    s.oval("black", 10, 6, 21, 18)
    s.rect("glow", 12, 9, 13, 11); s.rect("glow", 18, 9, 19, 11)
    for x in (12, 14, 16, 18):
        s.dot("white", x, 14, x + 1, 16)
    s.rect("pale", 3, 15, 8, 17); s.rect("pale", 23, 15, 28, 17)
    s.dot("pale", 2, 18, 4, 18, 27, 18, 29, 18)
    s.oval("glow", 13, 20, 18, 25); s.dot("white", 15, 21)
    return s


def lava_maw():
    s = Sprite()
    s.poly("dark", 2, 30, 4, 16, 9, 8, 15, 5, 22, 8, 27, 15, 30, 30)
    s.poly("dark", 8, 10, 6, 2, 13, 7); s.poly("dark", 19, 7, 26, 2, 24, 11)
    s.oval("black", 8, 16, 23, 28)
    s.oval("fire", 11, 21, 20, 27); s.oval("gold", 13, 23, 18, 26)
    for x in (9, 13, 17, 21):
        s.poly("bone", x, 17, x + 2, 17, x + 1, 20)
    s.rect("fire", 10, 11, 12, 13); s.rect("fire", 19, 11, 21, 13)
    s.dot("red", 5, 24, 6, 23, 6, 22, 7, 21, 26, 22, 26, 23, 27, 24, 15, 7, 15, 8, 16, 9, 16, 10)
    return s


def bat():
    s = Sprite()
    s.poly("wing", 12, 14, 1, 6, 2, 22, 5, 18, 8, 22, 10, 18, 13, 22)
    s.poly("wing", 20, 14, 31, 6, 30, 22, 27, 18, 24, 22, 22, 18, 19, 22)
    s.oval("hat", 10, 8, 22, 24)
    s.poly("hat", 11, 11, 10, 2, 16, 9); s.poly("hat", 21, 11, 22, 2, 16, 9)
    s.rect("eye", 12, 13, 14, 14); s.rect("eye", 18, 13, 20, 14)
    s.rect("black", 13, 18, 19, 19); s.dot("white", 14, 19, 14, 20, 18, 19, 18, 20)
    s.dot("red", 16, 22, 16, 25, 16, 27)
    return s


def ice_knight():
    s = Sprite()
    s.rect("blue", 10, 24, 14, 30); s.rect("blue", 18, 24, 22, 30)
    s.rect("crystal", 9, 13, 23, 24); s.rect("blue", 9, 21, 23, 22)
    s.oval("crystal", 4, 11, 12, 18); s.oval("crystal", 20, 11, 28, 18)
    s.rect("steel", 11, 3, 21, 13); s.rect("black", 12, 7, 20, 9); s.rect("glow", 13, 8, 14, 8); s.rect("glow", 18, 8, 19, 8)
    s.poly("crystal", 12, 3, 14, 0, 16, 3); s.poly("crystal", 17, 3, 19, 0, 20, 3)
    s.poly("blade", 26, 22, 27, 3, 29, 1, 30, 4, 29, 22); s.rect("gold", 24, 21, 31, 22); s.rect("leather", 27, 23, 28, 26)
    s.oval("steel", 2, 17, 11, 28); s.rect("crystal", 6, 19, 7, 26); s.rect("crystal", 4, 22, 9, 23)
    return s


def salamander():
    s = Sprite()
    s.poly("red", 20, 22, 28, 20, 30, 13, 27, 9, 31, 12, 31, 22, 24, 28)
    s.oval("red", 6, 16, 25, 28)
    s.oval("red", 3, 7, 19, 20)
    s.rect("red", 7, 26, 10, 30); s.rect("red", 19, 26, 22, 30)
    s.poly("fire", 9, 8, 11, 2, 13, 7); s.poly("fire", 14, 8, 18, 3, 18, 10); s.poly("fire", 18, 17, 23, 12, 23, 18)
    s.rect("eye", 6, 11, 8, 13); s.rect("eye", 14, 11, 16, 13); s.dot("black", 7, 12, 15, 12)
    s.rect("black", 7, 17, 15, 17)
    s.oval("fire", 10, 21, 19, 26); s.dot("gold", 12, 23, 15, 24, 17, 22, 22, 19, 12, 20)
    return s


SPRITES = {"SKELETON": skeleton, "WRAITH": wraith, "REVENANT": revenant, "IMP": imp,
           "HOUND": hound, "PRIEST": priest, "DRAKE": drake, "ROGUE": rogue, "BERSERKER": berserker, "HERO": hero, "GOBLIN": goblin, "THORNBACK": golem, "JINX": weaver,
           "WARDEN": warden, "CUTPURSE": cutpurse, "OOZE": ooze, "GARGOYLE": gargoyle,
           "MIMIC": mimic, "SOUL_EATER": soul_eater, "LAVA_MAW": lava_maw,
           "BAT": bat, "ICE_KNIGHT": ice_knight, "SALAMANDER": salamander}
KOTLIN = "app/src/main/java/com/dicedraft/flick/ui/PixelSprites.kt"


def main():
    rendered = {name: fn().render() for name, fn in SPRITES.items()}
    colors = sorted({c for g in rendered.values() for row in g for c in row if c})
    chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!#%&*+-=?@^~:;<>"
    assert len(colors) <= len(chars), len(colors)
    key = dict(zip(colors, chars))
    lines = ["// Generated by tools/sprites.py. Edit the script, not this file.",
             "package com.dicedraft.flick.ui", "",
             "internal val SPRITE_PALETTE: Map<Char, Int> = mapOf("]
    lines += [f"    '{ch}' to 0xFF{r:02X}{g:02X}{b:02X}.toInt()," for (r, g, b), ch in key.items()]
    lines += [")", ""]
    for name, grid in rendered.items():
        lines.append(f"internal val SPRITE_{name} = listOf(")
        lines += ['    "' + "".join(key[c] if c else "." for c in row) + '",' for row in grid]
        lines += [")", ""]
    open(KOTLIN, "w").write("\n".join(lines))
    if len(sys.argv) > 1:
        sheet = Image.new("RGB", (4 * N, (len(rendered) + 3) // 4 * N), (52, 56, 66))
        for i, grid in enumerate(rendered.values()):
            for y in range(N):
                for x in range(N):
                    if grid[y][x]:
                        sheet.putpixel((i % 4 * N + x, i // 4 * N + y), grid[y][x])
        sheet.resize((sheet.width * 8, sheet.height * 8), Image.NEAREST).save(sys.argv[1])


if __name__ == "__main__":
    main()
