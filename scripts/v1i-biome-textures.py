#!/usr/bin/env python3
"""V1-I: the Duskcap's textures (the Duskcap Forest's giant mushroom caps), dim and lit.

Vanilla mushroom-block style: a flat, faintly mottled cap with a few pale spots; the underside is gills. The lit
state (a living dragon near) brightens the spots and the gills. Deterministic: same files every run.
Usage: python3 scripts/v1i-biome-textures.py
"""
import os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/block')


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def cap(lit):
    r = random.Random(41)
    # dim: a dusky, muted violet whose spots barely show; lit: richer, the spots glowing
    base = (88, 66, 112) if not lit else (104, 62, 150)
    dark = (68, 50, 88) if not lit else (80, 46, 120)
    spot = (136, 120, 152) if not lit else (250, 236, 255)
    halo = (100, 80, 124) if not lit else (196, 158, 238)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = r.random()
            c = mix(base, dark, 0.55 * n * n)
            if r.random() < 0.06:
                c = mix(c, halo, 0.35)
            px[x, y] = c + (255,)
    # a few pale spots, two of them 2x2, like vanilla's red cap
    spots = [(3, 3, 2), (11, 6, 1), (7, 11, 1), (14, 13, 1)]
    for sx, sy, s in spots:
        for dy in range(-1, s + 1):
            for dx in range(-1, s + 1):
                x, y = (sx + dx) % 16, (sy + dy) % 16
                inside = 0 <= dx < s and 0 <= dy < s
                if inside:
                    px[x, y] = mix(spot, (255, 255, 255), 0.1 if (dx + dy) % 2 == 0 else 0.0) + (255,)
                elif not (dx in (-1, s) and dy in (-1, s)):
                    px[x, y] = mix(px[x, y][:3], halo, 0.6) + (255,)
    return img


def gills(lit):
    r = random.Random(43)
    flesh = (104, 88, 120) if not lit else (196, 166, 228)
    gill = (58, 44, 72) if not lit else (122, 86, 168)
    glow = (120, 104, 136) if not lit else (240, 220, 255)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            # gills seen from below: thin dark lines, now and then forking a column over
            on = (x + (1 if (y // 5 + x // 6) % 4 == 3 else 0)) % 3 == 0
            c = gill if on else flesh
            c = mix(c, (0, 0, 0), 0.12 * r.random())
            if not on and r.random() < 0.08:
                c = mix(c, glow, 0.7)
            px[x, y] = c + (255,)
    return img


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    cap(False).save(os.path.join(OUT, 'duskcap.png'))
    cap(True).save(os.path.join(OUT, 'duskcap_lit.png'))
    gills(False).save(os.path.join(OUT, 'duskcap_gills.png'))
    gills(True).save(os.path.join(OUT, 'duskcap_gills_lit.png'))
    print('wrote duskcap textures to', os.path.normpath(OUT))
