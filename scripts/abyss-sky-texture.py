#!/usr/bin/env python3
"""The End sky's grain (polish, Dec 21): textures/environment/abyss_sky.png, a tileable grey texture that client/AbyssSky
multiplies by the sky's colour. Soft, slow cloud (value noise, three octaves) with a fine speckle, mostly light so the
sky keeps its colour: the grain only stirs it, the way vanilla's end_sky.png does. Grey so the colour is all config.

Run from the repo root: python3 scripts/abyss-sky-texture.py [out]
"""
import random, sys
from PIL import Image

N = 128
OUT = sys.argv[1] if len(sys.argv) > 1 else 'src/main/resources/assets/endoverhaul/textures/environment/abyss_sky.png'


def octave(cells, rnd):
    g = [[rnd.random() for _ in range(cells)] for _ in range(cells)]
    out = [[0.0] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            fx, fy = x * cells / N, y * cells / N
            x0, y0 = int(fx), int(fy)
            tx, ty = fx - x0, fy - y0
            tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
            a, b = g[y0 % cells][x0 % cells], g[y0 % cells][(x0 + 1) % cells]
            c, d = g[(y0 + 1) % cells][x0 % cells], g[(y0 + 1) % cells][(x0 + 1) % cells]
            out[y][x] = (a + (b - a) * tx) * (1 - ty) + (c + (d - c) * tx) * ty
    return out


def main():
    rnd = random.Random(0x3FE6D2)
    layers = [(octave(4, rnd), 0.5), (octave(8, rnd), 0.3), (octave(16, rnd), 0.2)]
    im = Image.new('RGB', (N, N))
    px = im.load()
    for y in range(N):
        for x in range(N):
            v = sum(l[y][x] * w for l, w in layers)
            v = 0.62 + 0.38 * v + (rnd.random() - 0.5) * 0.12
            v = max(0.0, min(1.0, v))
            px[x, y] = (round(v * 255),) * 3
    im.save(OUT)


if __name__ == '__main__':
    main()
