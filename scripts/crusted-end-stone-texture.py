#!/usr/bin/env python3
"""Crusted End Stone textures, redrawn so the crust reads at a distance (2026-12-16 visual pass).

The first crust (scripts/t6-ground-textures.py, candidate 5) was pale End Stone cells with hair-thin plum cracks; once
mipmapped it averaged out to a greyed End Stone and vanished between End Stone and Pebbled Loam at 20+ blocks.
This one is a baked, glazed crust: a few large amber-tan plates, each bevelled (glazed lit edge up-left, shadowed lip
down-right), split by wide plum seams. Its mean colour sits clearly below End Stone in value and warmer and more
saturated in hue, and above Pebbled Loam (mauve) and Scorched End Stone (charcoal).

Usage: python3 scripts/crusted-end-stone-texture.py [out-block-texture-dir]
"""
import math
import os
import random
import sys

from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), '..',
                                                          'src/main/resources/assets/endoverhaul/textures/block')


def hx(s):
    s = s.lstrip('#')
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


# Plate ramp, dark lip to glazed edge; the top end is End Stone's own pale, so the crust stays in the family.
PLATE = [hx(c) for c in ['#a67942', '#bb8a4f', '#cb9c5a', '#d7ab66', '#e1bb74', '#e9cb89', '#f1dda6']]
SEAM = [hx(c) for c in ['#2b1628', '#3c2036', '#4e2c45']]
GLINT = hx('#f1e3b4')


def ramp(r, v):
    return r[max(0, min(len(r) - 1, int(v * len(r))))]


def torus(a, b):
    d = (a - b) % 16
    return d - 16 if d > 8 else d


def crust(seed, plates, squash):
    """plates seeds on a 16x16 torus; squash < 1 flattens plates into layered slabs (for the side)."""
    R = random.Random(seed)
    # Jittered grid so plates come out similar in size (no slivers, no one huge plate).
    n = int(math.ceil(math.sqrt(plates)))
    pts = []
    for i in range(plates):
        gx, gy = i % n, i // n
        pts.append(((gx + .5 + R.uniform(-.28, .28)) * 16 / n, (gy + .5 + R.uniform(-.28, .28)) * 16 / math.ceil(plates / n)))
    tone = [R.uniform(-.08, .08) for _ in pts]

    def dist(x, y, p):
        return math.hypot(torus(x, p[0]), torus(y, p[1]) / squash)

    px = [[None] * 16 for _ in range(16)]
    owner = [[None] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            cx, cy = x + .5, y + .5
            ds = sorted((dist(cx, cy, p), i) for i, p in enumerate(pts))
            edge = ds[1][0] - ds[0][0]
            i = ds[0][1]
            owner[y][x] = i
            if edge < 1.0:
                # Wide seam: dark core, a lighter plum rim.
                px[y][x] = SEAM[0 if edge < .4 else 1 if edge < .75 else 2]
                continue
            ox, oy = torus(cx, pts[i][0]), torus(cy, pts[i][1]) / squash
            r = math.hypot(ox, oy) or 1
            # Which side of the plate this pixel is on: up-left lit, down-right in shadow.
            facing = -(ox + oy) / (r * math.sqrt(2))
            v = .5 + tone[i] + R.uniform(-.06, .06)
            if edge < 2.3:
                v += .26 * facing
            else:
                v += .1 * facing
            px[y][x] = ramp(PLATE, v)
    # A tapering shrinkage crack running in from the seam on each plate, so the plates read as crust, not cobbles.
    for i, p in enumerate(pts):
        ang = R.uniform(0, 2 * math.pi)
        dx, dy = math.cos(ang), math.sin(ang) * squash
        path, hit = [], False
        for k in range(48):
            # Half-pixel steps so a diagonal ray can't hop over a seam into the next plate.
            gx, gy = int(p[0] + dx * k * .5) % 16, int(p[1] + dy * k * .5) % 16
            if px[gy][gx] in SEAM or owner[gy][gx] != i:
                hit = True
                break
            if not path or path[-1] != (gx, gy):
                path.append((gx, gy))
        if hit and len(path) >= 4:
            for (gx, gy), c in zip(reversed(path), [SEAM[1], SEAM[2], PLATE[0]]):
                px[gy][gx] = c
    # A glint of glaze on each plate's lit shoulder.
    for i, p in enumerate(pts):
        gx, gy = int(p[0] - 1.6) % 16, int(p[1] - 1.6 * squash) % 16
        if px[gy][gx] in PLATE[3:]:
            px[gy][gx] = GLINT
    return px


def save(name, px):
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), px[y][x] + (255,))
    im.save(os.path.join(OUT, name + '.png'))


if __name__ == '__main__':
    save('crusted_end_stone_top', crust(int(os.environ.get('TOP_SEED', 5)), 4, 1.0))
    save('crusted_end_stone', crust(int(os.environ.get('SIDE_SEED', 14)), 6, .7))
    print('ok')
