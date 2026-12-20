"""Lift Pad textures (T15): crying obsidian with an End Rod glow in the middle of the top.

Usage: python3 scripts/t15-lift-textures.py <vanilla crying_obsidian.png> <out dir>
"""
import sys
from PIL import Image

src = Image.open(sys.argv[1]).convert("RGBA")
out = sys.argv[2]
W = 16


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)


def top(on):
    im = src.copy()
    px = im.load()
    c = 7.5
    for y in range(W):
        for x in range(W):
            d = max(abs(x - c), abs(y - c))  # square rings, like a rod seen end-on set in a frame
            base = px[x, y]
            if d <= 1.0:  # the rod's end: white-lilac core
                px[x, y] = (255, 250, 255, 255) if on else (196, 182, 214, 255)
            elif d <= 2.0:
                px[x, y] = (232, 214, 255, 255) if on else (150, 128, 176, 255)
            elif d <= 3.0:  # the setting: dark purpur rim
                px[x, y] = (120, 74, 170, 255) if on else (70, 44, 100, 255)
            elif on and d <= 5.0:  # glow bleeding into the obsidian
                t = (5.0 - d) / 2.0 * 0.45
                px[x, y] = lerp(base, (200, 150, 255), t)
            if d >= 7.0:  # a thin bright border so pads read as one block from above
                px[x, y] = lerp(px[x, y], (150, 90, 210), 0.35 if on else 0.15)
    return im


def side(on):
    im = src.copy()
    px = im.load()
    for x in range(W):
        px[x, 0] = (150, 90, 210, 255) if on else (80, 50, 115, 255)
        px[x, 1] = lerp(px[x, 1], (170, 120, 230), 0.4 if on else 0.15)
    return im


top(False).save(f"{out}/lift_pad_top.png")
top(True).save(f"{out}/lift_pad_top_on.png")
side(False).save(f"{out}/lift_pad_side.png")
side(True).save(f"{out}/lift_pad_side_on.png")
