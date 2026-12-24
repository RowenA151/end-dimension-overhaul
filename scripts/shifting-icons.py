#!/usr/bin/env python3
"""The icons of Shifting and Shifting (Anchored): a chorus fruit and the fading place it left, 18 x 18.

Usage: python3 scripts/shifting-icons.py
"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul/textures/mob_effect"

FRUIT = [  # o outline, d dark, m mid, l light, h highlight, s stalk
    "...ooo...",
    "..oslo...",
    ".oosloo..",
    "odmmlmmo.",
    "odmlhlmmo",
    "oddmlmmmo",
    "oddmmmmdo",
    ".oddmmdo.",
    "..ooooo..",
]
SOLID = {"o": (32, 18, 44, 255), "d": (84, 52, 98, 255), "m": (134, 94, 146, 255), "l": (178, 138, 186, 255),
         "h": (232, 208, 236, 255), "s": (203, 170, 206, 255)}
GHOST = {k: (120, 226, 214, a) for k, a in {"o": 150, "d": 40, "m": 55, "l": 80, "h": 110, "s": 80}.items()}
TRAIL = (120, 226, 214, 255)


def stamp(im, x, y, colors):
    for j, row in enumerate(FRUIT):
        for i, c in enumerate(row):
            if c != ".":
                im.putpixel((x + i, y + j), colors[c])


def icon(name, ghost, solid, trail):
    im = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    stamp(im, *ghost, GHOST)
    for p in trail:
        im.putpixel(p, TRAIL)
    stamp(im, *solid, SOLID)
    im.save(OUT / f"{name}.png")


icon("shifting", (0, 9), (9, 0), [(3, 6), (6, 3), (5, 5), (11, 13), (13, 11)])          # anywhere
icon("shifting_anchored", (0, 4), (9, 4), [(6, 2), (8, 2), (10, 2), (6, 15), (8, 15), (10, 15)])  # straight ahead
