#!/usr/bin/env python3
"""The Chorus Ladder's texture: pale stripped pith rungs lashed over two dark chorus rails (cutout, 16x16).

Usage: python3 scripts/chorus-ladder-texture.py"""
import os
import random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..',
                   'src/main/resources/assets/endoverhaul/textures/block/chorus_ladder.png')
# tones off chorus_planks and stripped_chorus_pith
RAIL_LIGHT, RAIL, RAIL_DARK = (143, 123, 147), (112, 92, 116), (82, 60, 86)
RUNG_LIGHT, RUNG, RUNG_DARK = (227, 210, 231), (199, 178, 204), (143, 118, 149)
LASH = (91, 52, 91)


def main():
    rnd = random.Random(1222)
    im = Image.new('RGBA', (16, 16))
    p = im.load()
    for y in range(16):
        for x, tone in ((2, RAIL_LIGHT), (3, RAIL_DARK), (12, RAIL_LIGHT), (13, RAIL_DARK)):
            p[x, y] = (*(RAIL if rnd.random() < 0.3 else tone), 255)
    for top in (1, 5, 9, 13):
        for x in range(1, 15):
            worn = rnd.random() < 0.2
            p[x, top] = (*(RUNG if worn else RUNG_LIGHT), 255)
            p[x, top + 1] = (*(RUNG_DARK if x in (1, 14) or worn else RUNG), 255)
        # the lashing where a rung crosses a rail
        for x in (3, 12):
            p[x, top] = p[x, top + 1] = (*LASH, 255)
    im.save(OUT)


if __name__ == '__main__':
    main()
