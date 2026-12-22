#!/usr/bin/env python3
"""The pearl veins of Veined End Stone (gravity/UpfallVeins): a see-through layer the model draws lit over vanilla's End Stone.

One branching crack that tiles, lilac at its edges and pearl at its core: the Upfall crystals' own colours (docs/THEME.md).
Usage, from the repo's top: python3 scripts/veined-end-stone-texture.py
"""
from texture_kit import canvas, mix, put, save

LILAC, PEARL = '9c7bff', 'f4f0ff'
# each run is a list of points joined by straight steps; the ends meet across the tile's edges
RUNS = [[(0, 5), (3, 6), (5, 9), (8, 8), (11, 10), (13, 7), (16, 5)], [(5, 9), (4, 12), (6, 16)], [(6, 0), (8, 3), (8, 8)], [(11, 10), (12, 13), (14, 14)],
        [(3, 6), (2, 3)]]
core = []
for run in RUNS:
    for (ax, ay), (bx, by) in zip(run, run[1:]):
        n = max(abs(bx - ax), abs(by - ay))
        core += [(round(ax + (bx - ax) * i / n) % 16, round(ay + (by - ay) * i / n) % 16) for i in range(n + 1)]
im = canvas()
for i, (x, y) in enumerate(core):  # a lilac lip under and right of the crack
    if i % 3:
        put(im, x + (i % 2), y + 1 - (i % 2), LILAC, wrap=True)
for i, (x, y) in enumerate(core):
    put(im, x, y, PEARL if i % 4 < 2 else mix(LILAC, PEARL, 0.55))
save(im, 'block/veined_end_stone_veins')
