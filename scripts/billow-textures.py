#!/usr/bin/env python3
"""textures/particle/billow_0..5.png: a billow of breath or dust (client/Billow), whole at first, then breaking up.
Near white, because the game tints it. Seeded, so it redraws the same pixels. Run from the repo root."""
import random
from PIL import Image

OUT = 'src/main/resources/assets/endoverhaul/textures/particle/billow_%d.png'
r = random.Random(11)
LOBES = [(7.5, 8, 4.6), (4.6, 6.5, 3.2), (10.8, 6, 3.4), (5.2, 10.8, 3.3), (10.6, 10.6, 3.2), (7.8, 4.2, 2.8)]
grain = {(x, y): r.random() for x in range(16) for y in range(16)}


def depth(x, y, grow):
    """How far inside the billow a pixel is, blocks of its size; under 0 is outside."""
    return max(rad + grow - ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 for cx, cy, rad in LOBES)


for k in range(6):
    im = Image.new('RGBA', (16, 16))
    gone = max(0, k - 1) / 5  # the share of it that has broken away
    for (x, y), g in grain.items():
        d = depth(x, y, k * 0.18)
        # it goes from the outside in, in 2-pixel tatters
        if d < 0 or grain[(x // 2 * 2, y // 2 * 2)] < gone * (1.5 - min(d, 4) / 5):
            continue
        light = 255 if d > 2.4 and y < 9 else 236 if d > 1.2 else 205
        im.putpixel((x, y), (light, light, light, 255 if d > 0.8 else 190))
    im.save(OUT % k)
