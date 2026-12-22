#!/usr/bin/env python3
"""Draws textures/misc/void_stars.png: the End portal's star field as one picture, for client/StarField under shader packs.
16 pixels to a block, tiling. The game's own portal picture won't do: its stars are so fine that a pack's anti-aliasing wipes them out."""
import random
from pathlib import Path

from PIL import Image

SIZE = 64
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul/textures/misc/void_stars.png"
# colour and how many pixels in a hundred: haze first, then small stars, then bright ones
STARS = [((6, 26, 32), 16), ((12, 20, 46), 10), ((18, 62, 66), 5), ((52, 44, 104), 3), ((60, 150, 140), 1.6), ((132, 110, 214), 0.9), ((190, 240, 228), 0.5)]

rnd = random.Random(20261222)
img = Image.new("RGB", (SIZE, SIZE), (3, 8, 14))
for colour, share in STARS:
    for _ in range(round(SIZE * SIZE * share / 100)):
        img.putpixel((rnd.randrange(SIZE), rnd.randrange(SIZE)), colour)
OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT)
