#!/usr/bin/env python3
"""The Breath Fen's textures (docs/20, 2026-12-19): Ashen Moss, Fen Ash, Fen Silt (wet) and Fen Silt (dry, cracked).

Vanilla-plus: Ashen Moss is the mod's Breath Moss (first animation frame) drained to a cold grey with a few End Stone
flecks where it crumbles; Fen Ash a pale grey powder; Fen Silt vanilla mud's grain in a dark violet; the dry silt vanilla
packed mud's grain in ashy grey with a net of dark cracks. Deterministic: same files every run.
Needs vanilla's block textures: unzip assets/minecraft/textures/block/{end_stone,mud,packed_mud}.png from
build/moddev/artifacts/neoforge-*-client-extra-aka-minecraft-resources.jar, then
python3 scripts/fen-textures.py <dir with the vanilla PNGs> [src/main/resources/assets/endoverhaul/textures/block]
"""
import os
import random
import sys

from PIL import Image

VAN = sys.argv[1]
OUT = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/block')
OWN = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/block')


def clamp(v):
    return max(0, min(255, int(round(v))))


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def ramp(t, stops):
    """Colour at t (0..1) along a list of (t, (r, g, b)) stops."""
    t = max(0.0, min(1.0, t))
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        if t <= b:
            u = (t - a) / max(1e-6, b - a)
            return tuple(clamp(ca[i] + (cb[i] - ca[i]) * u) for i in range(3))
    return stops[-1][1]


def load(path):
    return Image.open(path).convert('RGBA')


def norm(img):
    px = img.load()
    ls = [lum(px[x, y]) for y in range(16) for x in range(16)]
    lo, hi = min(ls), max(ls)
    return lambda x, y: (lum(px[x, y]) - lo) / max(1e-6, hi - lo)


def ashen_moss():
    moss = load(os.path.join(OWN, 'breath_moss.png')).crop((0, 0, 16, 16))
    end = load(os.path.join(VAN, 'end_stone.png'))
    l = norm(moss)
    ep = end.load()
    r = random.Random(71)
    stops = [(0.0, (96, 96, 92)), (0.45, (118, 118, 112)), (0.8, (136, 135, 128)), (1.0, (150, 148, 140))]
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            c = ramp(l(x, y), stops)
            if r.random() < 0.07:  # a fleck of the End Stone it crumbles to
                e = ep[x, y]
                c = tuple(clamp(c[i] * 0.55 + e[i] * 0.45) for i in range(3))
            px[x, y] = c + (255,)
    return img


def fen_ash():
    r = random.Random(73)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = r.random()
            c = ramp(n, [(0.0, (118, 116, 114)), (0.5, (152, 150, 146)), (0.9, (178, 176, 172)), (1.0, (200, 198, 194))])
            if r.random() < 0.05:
                c = (84, 82, 82)
            px[x, y] = c + (255,)
    return img


def fen_silt():
    mud = load(os.path.join(VAN, 'mud.png'))
    l = norm(mud)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = ramp(l(x, y), [(0.0, (34, 24, 44)), (0.5, (56, 40, 70)), (0.85, (78, 58, 96)), (1.0, (96, 78, 118))]) + (255,)
    return img


# Cracks of the dry silt: a hand-drawn net, '#' a crack, '+' its lighter lip.
CRACKS = [
    "....#......+#...",
    "....#.......#...",
    "...+#.......#+..",
    "....##.....##...",
    ".....######.....",
    "#....#....#....#",
    "##...#....#...##",
    ".#..##....##..#.",
    ".####......####.",
    "....#........#..",
    "....#........#..",
    "...##.......+#..",
    "..##.....#####..",
    "###.....##...###",
    "........#.......",
    "....#...#....+#.",
]


def fen_silt_dry():
    mud = load(os.path.join(VAN, 'packed_mud.png'))
    l = norm(mud)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            ch = CRACKS[y][x]
            if ch == '#':
                c = (52, 50, 50)
            else:
                c = ramp(l(x, y), [(0.0, (116, 112, 108)), (0.5, (140, 136, 130)), (1.0, (164, 160, 152))])
                if ch == '+':
                    c = tuple(clamp(v + 14) for v in c)
                elif (y + 1 < 16 and CRACKS[y + 1][x] == '#') or (x + 1 < 16 and CRACKS[y][x + 1] == '#'):
                    c = tuple(clamp(v + 10) for v in c)  # the curled-up lip beside a crack
            px[x, y] = c + (255,)
    return img


for name, img in [('ashen_moss', ashen_moss()), ('fen_ash', fen_ash()), ('fen_silt', fen_silt()), ('fen_silt_dry', fen_silt_dry())]:
    img.save(os.path.join(OUT, name + '.png'))
    print('wrote', name)
