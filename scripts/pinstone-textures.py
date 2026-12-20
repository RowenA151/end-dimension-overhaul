#!/usr/bin/env python3
"""Pinstone textures (docs/19, built 2026-12-18): dense matte stone in a dark steel violet with a fine straight grain.

Everything else in the End glints or drifts; this neither. The side is a run of straight vertical grain lines in steel
violets, crisp and unbroken, with a column of pale "pin" glints set dead straight down two of them; the top is the same grain
crossways. Lighter than Void Slate (blue-black) and far darker than End Stone (pale
yellow), so a vein reads at a glance in either. The *_off textures are the same stone with a redstone signal on it (its
field off): greyed and the pins dark. Drawn from a fixed seed, so a rerun gives the same files.
python3 scripts/pinstone-textures.py [src/main/resources/assets/endoverhaul/textures/block]
"""
import os
import random
import sys

from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/block')
N = 16

# Steel violets, dark to light, then the pins.
DARK = (52, 45, 72)
BODY = (78, 68, 104)
MID = (96, 85, 126)
LIGHT = (122, 110, 154)
PIN = (206, 192, 240)
PIN_DIM = (150, 138, 184)

# Each column of the side is one grain line: which shade it runs in.
COLUMNS = [BODY, DARK, MID, BODY, LIGHT, BODY, DARK, BODY, MID, BODY, DARK, MID, BODY, LIGHT, BODY, DARK]
PIN_COLUMNS = (4, 13)


def jitter(c, r, amount):
    k = r.uniform(-amount, amount)
    return tuple(max(0, min(255, int(v * (1 + k)))) for v in c)


def grey(c, share):
    m = sum(c) / 3
    return tuple(int(v * (1 - share) + m * share) for v in c)


def side(off):
    r = random.Random(20261218)
    im = Image.new('RGBA', (N, N))
    for x in range(N):
        for y in range(N):
            c = jitter(COLUMNS[x], r, 0.05)  # matte: only a whisper of noise along each line
            if x in PIN_COLUMNS and (y + (0 if x == PIN_COLUMNS[0] else 2)) % 4 == 1:
                c = PIN_DIM if off else PIN
            if off:
                c = grey(c, 0.55)
            im.putpixel((x, y), c + (255,))
    return im


def top(off):
    # The same grain, crossways: the top of a vein reads as the same still stone, not as a tile.
    return side(off).transpose(Image.Transpose.ROTATE_90)


side(False).save(os.path.join(OUT, 'pinstone.png'))
top(False).save(os.path.join(OUT, 'pinstone_top.png'))
side(True).save(os.path.join(OUT, 'pinstone_off.png'))
top(True).save(os.path.join(OUT, 'pinstone_off_top.png'))
