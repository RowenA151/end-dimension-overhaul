#!/usr/bin/env python3
"""Draws the Crumbled Purpur family's textures from vanilla purpur: clear cracks and chipped-out pieces.

Four variants of the block (the blockstate picks one at random), two of the pillar's side and one pillar end. Needs
vanilla's purpur textures: unzip assets/minecraft/textures/block/purpur*.png from
build/moddev/artifacts/neoforge-*-client-extra-aka-minecraft-resources.jar, then
python3 scripts/crumbled-purpur.py <dir with the vanilla PNGs>/ src/main/resources/assets/endoverhaul/textures/block/
"""
import random, sys
from PIL import Image
VAN = sys.argv[1]; OUT = sys.argv[2]

def lum(c): return 0.3*c[0]+0.59*c[1]+0.11*c[2]
def mul(c, k): return tuple(max(0, min(255, int(v*k))) for v in c[:3]) + (255,)
def desat(c, k):
    g = lum(c)
    return tuple(max(0, min(255, int(g + (v - g) * k))) for v in c[:3]) + (255,)

CRACK = (76, 48, 80, 255)      # the dark of the purpur's own mortar lines, a step deeper
DEEP = (50, 30, 54, 255)

def crumble(src, seed, cracks, chips, wrap_x=True):
    r = random.Random(seed)
    im = src.copy().convert('RGBA')
    px = im.load()
    w, h = im.size
    # Worn: a little greyer and darker than fresh purpur, so a wall of it reads as old at a distance.
    for y in range(h):
        for x in range(w):
            px[x, y] = mul(desat(px[x, y], 0.82), 0.93)
    dark = set()
    # Cracks: long branching lines, one pixel wide, running mostly one way with a few jogs.
    for _ in range(cracks):
        if r.random() < 0.5:
            x, y, dx, dy = r.randrange(w), 0, 0, 1
        else:
            x, y, dx, dy = 0, r.randrange(h), 1, 0
        length = r.randint(9, 16)
        for i in range(length):
            if 0 <= x < w and 0 <= y < h: dark.add((x, y))
            jog = r.random()
            if dx == 0:
                if jog < 0.38: x += r.choice((-1, 1))
                else: y += 1
            else:
                if jog < 0.38: y += r.choice((-1, 1))
                else: x += 1
            if i == length // 2 and r.random() < 0.7:
                # a branch
                bx, by = x, y
                for _ in range(r.randint(3, 5)):
                    if dx == 0: bx += r.choice((-1, 1)); by += r.choice((0, 1))
                    else: by += r.choice((-1, 1)); bx += r.choice((0, 1))
                    if 0 <= bx < w and 0 <= by < h: dark.add((bx, by))
    # Chips: small pieces fallen out, a deep hole with a lit lower lip.
    holes = set()
    for _ in range(chips):
        cx, cy = r.randrange(1, w - 2), r.randrange(1, h - 2)
        for (ox, oy) in r.choice(([(0,0),(1,0),(0,1),(1,1),(2,1)], [(0,0),(1,0),(1,1),(0,1)], [(0,0),(1,0),(2,0),(1,1)], [(0,0),(0,1),(1,1),(1,2),(0,2)])):
            if cx+ox < w and cy+oy < h: holes.add((cx + ox, cy + oy))
    for (x, y) in dark: px[x, y] = CRACK
    for (x, y) in holes: px[x, y] = DEEP if (x, y - 1) in holes else CRACK
    # Light catches the edge below and right of every break.
    for (x, y) in dark | holes:
        for (ox, oy) in ((0, 1), (1, 0)):
            q = (x + ox, y + oy)
            if q[0] < w and q[1] < h and q not in dark and q not in holes and r.random() < 0.6:
                px[q[0], q[1]] = mul(px[q[0], q[1]], 1.16)
    return im

block = Image.open(VAN + 'purpur_block.png'); pillar = Image.open(VAN + 'purpur_pillar.png'); top = Image.open(VAN + 'purpur_pillar_top.png')
for i in range(4):
    crumble(block, 'block%d' % i, 2 + i % 2, 2 + (i // 2)).save(OUT + 'crumbled_purpur%s.png' % ('' if i == 0 else '_%d' % i))
for i in range(2):
    crumble(pillar, 'pillar%d' % i, 2, 2).save(OUT + 'crumbled_purpur_pillar%s.png' % ('' if i == 0 else '_%d' % i))
crumble(top, 'top', 2, 2).save(OUT + 'crumbled_purpur_pillar_top.png')
