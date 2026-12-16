#!/usr/bin/env python3
"""T6 ground-block textures (2026-12-16).

Copies the mock-up textures Rowen saw (Chorus Loam, Void Slate, Scorched End Stone, Breath Moss frames) and draws the
rest in the same palettes: Cobbled Void Slate, Void Slate Tiles, and the two transition blocks Rowen kept, Pebbled Loam
(candidate 4) and Crusted End Stone (candidate 5), with the candidates' own generator (eyrie-keep/source/trans5.py).

Usage: python3 scripts/t6-ground-textures.py <ecosystem-qa-2026-12-16 dir> [out-assets-dir]
"""
import math
import os
import random
import shutil
import sys

from PIL import Image

QA = sys.argv[1] if len(sys.argv) > 1 else '/mnt/project-files/ecosystem-qa-2026-12-16'
OUT = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul')
V3 = os.path.join(QA, 'mockups-v3/source/tex')
V2 = os.path.join(QA, 'mockups-v2/source/tex')
BLOCK = os.path.join(OUT, 'textures/block')
os.makedirs(BLOCK, exist_ok=True)

COPY = ['chorus_loam', 'chorus_loam_top', 'void_slate', 'void_slate_top', 'polished_void_slate', 'void_slate_bricks',
        'scorched_end_stone', 'scorched_end_stone_bricks']
for n in COPY:
    shutil.copyfile(os.path.join(V3, n + '.png'), os.path.join(BLOCK, n + '.png'))


def hx(s):
    s = s.lstrip('#')
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# ---- Breath Moss: the three breathing frames as one strip, played 0 1 2 1 (see breath_moss.png.mcmeta)
frames = [Image.open(os.path.join(V2, 'breath_moss_f%d.png' % i)).convert('RGBA') for i in range(3)]
strip = Image.new('RGBA', (16, 48))
for i, f in enumerate(frames):
    strip.paste(f, (0, 16 * i))
strip.save(os.path.join(BLOCK, 'breath_moss.png'))

# ---- Void Slate: cobbled and tiles, in the mock-up's ramp and violet flecks
RAMP = ['#11111b', '#171724', '#1e1e2e', '#26263a', '#2f2f47']
MORTAR, HI, FLECK = '#0a0a12', '#353552', '#8d6cf0'


def img():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 255))


def cobbled():
    im = img()
    rng = random.Random(51)
    pts = [(rng.uniform(0, 16), rng.uniform(0, 16)) for _ in range(11)]

    def dd(x, y, p):
        dx = min(abs(x - p[0]), 16 - abs(x - p[0]))
        dy = min(abs(y - p[1]), 16 - abs(y - p[1]))
        return math.hypot(dx, dy)
    shade = {i: rng.randrange(1, 4) for i in range(len(pts))}
    for y in range(16):
        for x in range(16):
            ds = sorted((dd(x + .5, y + .5, p), i) for i, p in enumerate(pts))
            edge = ds[1][0] - ds[0][0]
            if edge < .9:
                c = MORTAR
            else:
                k = shade[ds[0][1]] + (1 if (y + .5 - pts[ds[0][1]][1]) < -1.2 and rng.random() < .6 else 0)
                c = RAMP[max(0, min(4, k + (rng.random() < .15)))]
            im.putpixel((x, y), hx(c))
    for x, y in [(4, 3), (12, 11)]:
        im.putpixel((x, y), hx(FLECK))
    im.save(os.path.join(BLOCK, 'cobbled_void_slate.png'))


def tiles():
    im = img()
    rng = random.Random(52)
    for y in range(16):
        for x in range(16):
            if x % 8 == 7 or y % 8 == 7:
                c = MORTAR
            elif x % 8 == 0 or y % 8 == 0:
                c = HI
            else:
                c = RAMP[1 + int(rng.random() * 3)]
            im.putpixel((x, y), hx(c))
    for x, y in [(3, 4), (12, 2), (10, 12)]:
        im.putpixel((x, y), hx(FLECK))
    im.save(os.path.join(BLOCK, 'void_slate_tiles.png'))


cobbled()
tiles()

# ---- the two transition blocks Rowen kept: candidates 4 (Pebbled Loam) and 5 (Crusted End Stone), as trans5.py drew them
ES = [(180, 180, 122), (201, 202, 140), (212, 214, 149), (221, 223, 162), (230, 232, 176), (238, 240, 190)]
LO = [(42, 22, 37), (60, 34, 52), (74, 43, 65), (88, 52, 77), (106, 66, 96), (118, 73, 106), (138, 95, 126), (169, 135, 180)]


def noise(seed, scale=4):
    R = random.Random(seed)
    n = 16 // scale
    g = [[R.random() for _ in range(n)] for _ in range(n)]

    def f(x, y):
        gx, gy = x / scale, y / scale
        x0, y0 = int(gx) % n, int(gy) % n
        x1, y1 = (x0 + 1) % n, (y0 + 1) % n
        tx, ty = gx - int(gx), gy - int(gy)
        tx = tx * tx * (3 - 2 * tx)
        ty = ty * ty * (3 - 2 * ty)
        a = g[y0][x0] * (1 - tx) + g[y0][x1] * tx
        b = g[y1][x0] * (1 - tx) + g[y1][x1] * tx
        return a * (1 - ty) + b * ty
    return f


def ramp(r, v):
    return r[max(0, min(len(r) - 1, int(v * len(r))))]


def W(x):
    return x % 16


def save(name, px):
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), px[y][x] + (255,))
    im.save(os.path.join(BLOCK, name + '.png'))


def pebbled(seed):
    R = random.Random(seed)
    f = noise(seed + 4)
    px = [[ramp(LO, .15 + .5 * f(x, y) + R.uniform(-.12, .12)) for x in range(16)] for y in range(16)]
    taken = []
    for i in range(40):
        cx, cy = R.uniform(0, 16), R.uniform(0, 16)
        r = R.choice([1.3, 1.6, 2.0, 2.3])
        if any(min(abs(cx - a), 16 - abs(cx - a)) ** 2 + min(abs(cy - b), 16 - abs(cy - b)) ** 2 < (r + c + .8) ** 2 for a, b, c in taken):
            continue
        taken.append((cx, cy, r))
        if len(taken) >= 9:
            break
    for cx, cy, r in taken:
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                px0, py0 = int(cx) + dx, int(cy) + dy
                ex, ey = px0 + .5 - cx, py0 + .5 - cy
                if ex * ex + ey * ey <= r * r:
                    s = .62 - (ex + ey) / (2.2 * r)
                    px[W(py0)][W(px0)] = ramp(ES, s + R.uniform(-.06, .06))
                elif ex * ex + (ey - 1) ** 2 <= r * r and ey > 0:
                    px[W(py0)][W(px0)] = LO[0]
    return px


def crusted(seed):
    R = random.Random(seed)
    pts = [(R.uniform(0, 16), R.uniform(0, 16)) for _ in range(9)]
    px = [[None] * 16 for _ in range(16)]

    def dd(x, y, p):
        dx = min(abs(x - p[0]), 16 - abs(x - p[0]))
        dy = min(abs(y - p[1]), 16 - abs(y - p[1]))
        return math.hypot(dx, dy)
    for y in range(16):
        for x in range(16):
            ds = sorted(dd(x + .5, y + .5, p) for p in pts)
            edge = ds[1] - ds[0]
            if edge < .7:
                px[y][x] = ramp(LO, .1 + R.random() * .35)
            elif edge < 1.6:
                px[y][x] = ramp(ES, .05 + R.random() * .2)
            else:
                p = min(pts, key=lambda q: dd(x + .5, y + .5, q))
                sx = ((x + .5 - p[0] + 8) % 16 - 8) + ((y + .5 - p[1] + 8) % 16 - 8)
                px[y][x] = ramp(ES, .55 - sx * .05 + R.uniform(-.1, .1))
    return px


save('pebbled_loam', pebbled(7))
save('pebbled_loam_top', pebbled(13))
save('crusted_end_stone', crusted(3))
save('crusted_end_stone_top', crusted(9))
print('ok')
