#!/usr/bin/env python3
"""The deep tear sea's ripple (client/WaterSheen): a tileable net of soft, broken pale-cyan caustic lines on black
(the game adds it over the sea, so black adds nothing)."""
import math
import random
from PIL import Image

N = 128
OUT = "src/main/resources/assets/endoverhaul/textures/environment/deep_ripple.png"
rnd = random.Random(56)
waves = [(rnd.choice([-3, -2, -1, 1, 2, 3]), rnd.choice([-3, -2, -1, 1, 2, 3]), rnd.random() * math.tau) for _ in range(12)]


def noise(x, y, part):
    """Smooth and tileable, about -1..1."""
    return sum(math.sin(math.tau * (i * x + j * y) / N + p) for i, j, p in waves[part * 4:part * 4 + 4]) / 2.2


def wrapped(d):
    d = abs(d) % N
    return min(d, N - d)


points = []
while len(points) < 52:  # spaced apart: two close points would fill a whole patch between them
    a, b = rnd.random() * N, rnd.random() * N
    if all(math.hypot(wrapped(a - c), wrapped(b - d)) > 11 for c, d in points):
        points.append((a, b))

img = Image.new("RGB", (N, N))
for y in range(N):
    for x in range(N):
        # bend the cells so their borders curl like light through water
        px, py = x + 5 * noise(x, y, 0), y + 5 * noise(x, y, 1)
        near = sorted(math.hypot(wrapped(px - a), wrapped(py - b)) for a, b in points)
        line = max(0.0, 1 - (near[1] - near[0]) / 5.0) ** 1.1
        strength = min(1.0, max(0.0, 0.72 + 0.5 * noise(x, y, 2)))  # the net fades out in places
        glow = round(line * strength * 7) / 7
        img.putpixel((x, y), tuple(round(c * glow) for c in (0x7F, 0xF0, 0xE6)))
img.save(OUT)
