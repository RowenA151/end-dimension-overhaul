#!/usr/bin/env python3
"""The Hanging Waters' falls (client/WaterSheen): tileable streaks of light on black, longer than wide, that the game slides
down the falling water and adds over it (black adds nothing)."""
import random
from PIL import Image

W, H = 64, 128  # 4 blocks across, 8 down
OUT = "src/main/resources/assets/endoverhaul/textures/environment/fall_streaks.png"
rnd = random.Random(88)
light = [[0.0] * W for _ in range(H)]
for _ in range(150):
    x, y, length, bright, wide = rnd.randrange(W), rnd.randrange(H), rnd.randint(10, 46), rnd.uniform(0.25, 1.0), rnd.random() < 0.3
    for k in range(length):  # the head is at the bottom and bright, the tail thins out above it
        b = bright * (1 - k / length) ** 1.3
        for dx in (0, 1) if wide else (0,):
            cell = light[(y - k) % H]
            cell[(x + dx) % W] = max(cell[(x + dx) % W], b)
img = Image.new("RGB", (W, H))
for y in range(H):
    for x in range(W):
        b = round(light[y][x] * 7) / 7
        img.putpixel((x, y), tuple(round(c * b) for c in (0xA8, 0xFF, 0xF4)))
img.save(OUT)
