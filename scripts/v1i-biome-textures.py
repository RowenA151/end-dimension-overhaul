#!/usr/bin/env python3
"""V1-I: the Duskcap's textures (the Duskcap Forest's giant mushroom caps), dim and lit.

Vanilla mushroom-block style: a flat, faintly mottled cap; pale spots on a layer of their own; the underside is gills.
The lit state (a living dragon near) brightens the gills and the spots, which glow and dim slowly. Deterministic: same files every run.
Usage: python3 scripts/v1i-biome-textures.py
"""
import json, os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/block')


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def cap(lit):
    """The cap's flesh, no spots: most of a cap is this, so the spots never fall in a grid."""
    r = random.Random(41)
    # dim: a dusky, muted violet; lit: richer
    base = (88, 66, 112) if not lit else (104, 62, 150)
    dark = (68, 50, 88) if not lit else (80, 46, 120)
    halo = (100, 80, 124) if not lit else (196, 158, 238)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = r.random()
            c = mix(base, dark, 0.55 * n * n)
            if r.random() < 0.06:
                c = mix(c, halo, 0.25)
            px[x, y] = c + (255,)
    return img


# Spots laid over the flesh (x, y, size): a wide one, and a scatter of small ones. Block variants pick and turn them.
SPOTS = {'large': [(5, 6, 5)], 'small': [(3, 3, 2), (11, 9, 2), (6, 13, 1), (13, 2, 1)]}


def spots(kind, lit, t=0.0):
    """A see-through layer of pale spots, {t} of the way (0 to 1) up its slow glow."""
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    rim, mid = ((108, 88, 128), (140, 124, 156)) if not lit else ((160, 116, 214), (226, 206, 250))
    if lit:
        rim, mid = mix(rim, (190, 150, 240), t), mix(mid, (255, 250, 255), t)
    for sx, sy, s in SPOTS[kind]:
        for dy in range(s):
            for dx in range(s):
                edge = dx in (0, s - 1) or dy in (0, s - 1)
                if s > 2 and dx in (0, s - 1) and dy in (0, s - 1):
                    continue  # round it off
                px[sx + dx, sy + dy] = (rim if edge and s > 2 else mid) + (255,)
    return img


def pulse(frames):
    out = Image.new('RGBA', (16, 16 * len(frames)))
    for i, f in enumerate(frames):
        out.paste(f, (0, 16 * i))
    return out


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
    for kind in SPOTS:
        spots(kind, False).save(os.path.join(OUT, 'duskcap_spots_%s.png' % kind))
        name = os.path.join(OUT, 'duskcap_spots_%s_lit.png' % kind)
        pulse([spots(kind, True, t) for t in (0.0, 1.0)]).save(name)
        with open(name + '.mcmeta', 'w') as f:
            # the two sizes breathe out of step
            json.dump({'animation': {'interpolate': True, 'frametime': 50 if kind == 'large' else 34}}, f)
            f.write('\n')
    gills(False).save(os.path.join(OUT, 'duskcap_gills.png'))
    gills(True).save(os.path.join(OUT, 'duskcap_gills_lit.png'))
    print('wrote duskcap textures to', os.path.normpath(OUT))
