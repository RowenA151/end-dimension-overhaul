#!/usr/bin/env python3
"""The Tear Cube that has drunk water: its texture with the violet turned to abyss cyan, the black core kept.

Run after tear_cube.py: python3 scripts/models/tear_cube_water.py
"""
import colorsys
from pathlib import Path

from PIL import Image

DIR = Path(__file__).resolve().parents[2] / "src/main/resources/assets/endoverhaul/textures/entity"
HUE = colorsys.rgb_to_hsv(0x3F / 255, 0xE6 / 255, 0xD2 / 255)[0]


def cyan(px):
    r, g, b, a = px
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    if v < 0.12:  # the core stays black
        return px
    if v < 0.27:  # and the light on its edges stays faint
        r, g, b = colorsys.hsv_to_rgb(HUE, s, v)
        return round(r * 255), round(g * 255), round(b * 255), a
    # Lifted well over the violet's value: the End's cyan is bright and pale-edged, never a dark teal.
    r, g, b = colorsys.hsv_to_rgb(HUE, s * (0.95 if v < 0.55 else 0.6), min(1, v * 1.55 + 0.12))
    return round(r * 255), round(g * 255), round(b * 255), a


for part in ("", "_glowmask"):
    img = Image.open(DIR / f"tear_cube{part}.png").convert("RGBA")
    img.putdata([cyan(p) if p[3] else p for p in img.getdata()])
    img.save(DIR / f"tear_cube_water{part}.png")
