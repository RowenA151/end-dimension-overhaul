#!/usr/bin/env python3
"""Audit 2026-12-17: the Duskcap Stew item texture.

Usage: python3 scripts/audit-duskcap-stew-texture.py

Writes item/duskcap_stew.png: a wooden bowl (the same bowl as Grazer Stew) brimming with a dusky violet broth, two
sliced Duskcap caps with their glowing teal gills, and a pale-lilac piece of chorus fruit. Shaded pixel art, 16x16.
"""
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'endoverhaul', 'textures', 'item')

OUTLINE = (38, 24, 8)
BOWL_HI, BOWL_MID, BOWL_LO, BOWL_DARK = (184, 140, 72), (150, 108, 42), (112, 78, 26), (78, 52, 16)
BROTH = [(46, 26, 70), (74, 44, 108), (98, 62, 140), (126, 88, 170)]   # dark to light dusky violet
CAP = [(56, 32, 84), (92, 54, 135), (104, 62, 150), (140, 100, 186)]  # the Duskcap's own violets
GILL = (92, 224, 208)
CHORUS = [(122, 78, 122), (164, 124, 164), (196, 160, 196)]

# '.' clear, 'o' outline, bowl rows 9-15 as Grazer Stew's, broth and toppings above the rim.
ROWS = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "....oo....oo....",
    "...oCCo..oCCo...",
    "..ooCcCo.occGo..",
    ".obbbgobbkKkbbo.",
    ".oRRbbBbbbbbRRo.",
    ".orRRRRRRRRRRro.",
    "..orrrrrrrrrro..",
    "..oDmmmmmmmmDo..",
    "...oDDmmmmmDDo..",
    "....ooDDDDDoo...",
    "......ooooo.....",
]

PAL = {
    'o': OUTLINE,
    'C': CAP[3], 'c': CAP[1], 'G': GILL, 'g': GILL,
    'b': BROTH[1], 'B': BROTH[2],
    'k': CHORUS[0], 'K': CHORUS[2],
    'R': BOWL_HI, 'r': BOWL_MID, 'm': BOWL_LO, 'D': BOWL_DARK,
}


def main():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(ROWS):
        assert len(row) == 16, (y, row)
        for x, ch in enumerate(row):
            if ch != '.':
                px[x, y] = (*PAL[ch], 255)
    # Broth shading: a lighter glint on the left of the surface, darker at the far rim.
    for x in range(2, 5):
        if px[x, 8][3] and px[x, 8][:3] == BROTH[1]:
            px[x, 8] = (*BROTH[3], 255)
    if px[13, 8][:3] == BROTH[1]:
        px[13, 8] = (*BROTH[0], 255)
    img.save(os.path.join(OUT, 'duskcap_stew.png'))
    print('duskcap_stew')


if __name__ == '__main__':
    main()
