#!/usr/bin/env python3
"""Hoard Crystal textures (2026-12-18): End Stone with XP-green crystals in it, and three Steeped End Stone stages.

Five hand-drawn shards in an experience-orb green over vanilla End Stone. Steeped End Stone shows two, three, then
four of the shards, paler, as the XP poured in grows.
Needs vanilla's block textures: unzip assets/minecraft/textures/block/end_stone.png from
build/moddev/artifacts/neoforge-*-client-extra-aka-minecraft-resources.jar, then
python3 scripts/hoard-crystal-textures.py <dir with the vanilla PNGs> [src/main/resources/assets/endoverhaul/textures/block]
"""
import os
import sys

from PIL import Image

VAN = sys.argv[1]
OUT = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/block')

def load(n):
    return Image.open(os.path.join(VAN, n + '.png')).convert('RGBA')


end = load('end_stone')
W, H = end.size
# Hand-drawn shards, one digit per cluster's shade: 1 rim (dark), 2 body, 3 light, 4 glint. Letters a-e name the
# cluster each pixel belongs to (stage k of the Steeped stone shows the first k clusters), '.' is End Stone.
SHADE = [
    "................",
    "..34............",
    "..3321......4...",
    "...221.....332..",
    "....21....3321..",
    "..........221...",
    "...........1....",
    "......4.........",
    ".....332........",
    ".....3221.....3.",
    "......221....321",
    ".......1....321.",
    "............21..",
    "..43............",
    "..321...........",
    "...1............",
]
WHO = [
    "................",
    "..aa............",
    "..aaaa......c...",
    "...aaa.....ccc..",
    "....aa....cccc..",
    "..........ccc...",
    "...........c....",
    "......b.........",
    ".....bbb........",
    ".....bbbb.....d.",
    "......bbb....ddd",
    ".......b....ddd.",
    "............dd..",
    "..ee............",
    "..eee...........",
    "...e............",
]
RAMP = {1: (40, 78, 30), 2: (92, 162, 40), 3: (170, 228, 70), 4: (236, 255, 168)}
gem = {}
for y in range(H):
    for x in range(W):
        if SHADE[y][x] != '.':
            gem[(x, y)] = (int(SHADE[y][x]), WHO[y][x])
names = sorted({w for _, w in gem.values()})


def colour(shade, dim=0.0):
    c = RAMP[shade]
    base = (226, 226, 160)
    return tuple(int(c[i] * (1 - dim) + base[i] * dim) for i in range(3)) + (255,)


def paint(cells, dim):
    im = end.copy()
    for p in cells:
        im.putpixel(p, colour(gem[p][0], dim))
    return im


paint(gem, 0.0).save(os.path.join(OUT, 'hoard_crystal.png'))
for stage in (1, 2, 3):
    cells = [p for p, (_, w) in gem.items() if names.index(w) < stage + 1]
    paint(cells, 0.55 - 0.12 * stage).save(os.path.join(OUT, 'steeped_end_stone_%d.png' % stage))
