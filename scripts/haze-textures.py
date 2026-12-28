#!/usr/bin/env python3
"""textures/particle/haze_0..3.png: a puff of haze or mist (client/Haze), 32 pixels wide and soft all the way out, so it has no
edge to see close by. Near white, because the game tints it. Seeded, so it redraws the same pixels. Run from the repo root."""
import math
import random
from PIL import Image

OUT = 'src/main/resources/assets/endoverhaul/textures/particle/haze_%d.png'
N = 32
r = random.Random(28)


def noise(cells):
    grid = [[r.random() for _ in range(cells + 1)] for _ in range(cells + 1)]

    def at(x, y):
        x, y = x / N * cells, y / N * cells
        i, j = int(x), int(y)
        u, v = (t * t * (3 - 2 * t) for t in (x - i, y - j))
        top = grid[j][i] * (1 - u) + grid[j][i + 1] * u
        low = grid[j + 1][i] * (1 - u) + grid[j + 1][i + 1] * u
        return top * (1 - v) + low * v
    return at


for k in range(4):
    broad, fine = noise(3), noise(7)
    im = Image.new('RGBA', (N, N))
    for y in range(N):
        for x in range(N):
            d = math.hypot(x + 0.5 - N / 2, y + 0.5 - N / 2) / (N / 2)
            round_ = max(0.0, 1 - d * d) ** 2  # nothing left at the rim
            a = round_ * (0.35 + 0.75 * broad(x + 0.5, y + 0.5) + 0.25 * (fine(x + 0.5, y + 0.5) - 0.5))
            im.putpixel((x, y), (255, 255, 255, round(255 * min(1, max(0, a)))))
    im.save(OUT % k)
