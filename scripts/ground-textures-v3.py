#!/usr/bin/env python3
"""Ground textures v3 (Rowen's 2026-12-17 playtest: the new ground looked out of place).

Every ground block now starts from End Stone's own pale yellow palette and texture grain, so a patch of it reads as
"End Stone, changed" and sits in the End instead of fighting it:
  crusted_end_stone(_top)  End Stone under a dull amber glaze, cracked into a few plates (no bright orange cobbles)
  breath_moss              clumpy moss in muted lilac, 3 frames that breathe (same mcmeta)
  (both loams, scorched_end_stone and void_slate_top moved to block-texture-pass.py)
Run from the repo root: python3 scripts/ground-textures-v3.py
"""
import os
import random
from PIL import Image

OUT = "src/main/resources/assets/endoverhaul/textures/block"
N = 16

# Vanilla End Stone's palette (light to dark).
END = [(246, 250, 189), (238, 246, 180), (222, 230, 164), (213, 218, 148), (205, 198, 139), (197, 190, 139)]


def vnoise(rng, cells):
    """Tileable value noise on a 16x16 grid with `cells` cells per side, smoothstep-interpolated, 0..1."""
    g = [[rng.random() for _ in range(cells)] for _ in range(cells)]
    s = N / cells
    out = [[0.0] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            gx, gy = x / s, y / s
            x0, y0 = int(gx) % cells, int(gy) % cells
            x1, y1 = (x0 + 1) % cells, (y0 + 1) % cells
            fx, fy = gx - int(gx), gy - int(gy)
            fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
            a = g[y0][x0] * (1 - fx) + g[y0][x1] * fx
            b = g[y1][x0] * (1 - fx) + g[y1][x1] * fx
            out[y][x] = a * (1 - fy) + b * fy
    return out


def fbm(rng, octaves=((4, 0.6), (8, 0.3), (16, 0.1))):
    layers = [(vnoise(rng, c), w) for c, w in octaves]
    return [[sum(l[y][x] * w for l, w in layers) for x in range(N)] for y in range(N)]


def ramp(pal, t):
    """Pick from a light-to-dark palette by t in 0..1 (0 light)."""
    i = min(len(pal) - 1, max(0, int(t * len(pal))))
    return pal[i]


def mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3))


def shade(c, f):
    return tuple(max(0, min(255, int(round(v * f)))) for v in c)


def end_stone_base(rng):
    """An End-Stone-like grain: palette ramp over fbm with a few dark pits."""
    n = fbm(rng)
    img = [[ramp(END, 1 - n[y][x]) for x in range(N)] for y in range(N)]
    for _ in range(9):
        x, y = rng.randrange(N), rng.randrange(N)
        img[y][x] = END[-1]
        img[(y + 1) % N][x] = END[-2]
    return img


def save(img, name):
    im = Image.new("RGB", (N, len(img)))
    for y, row in enumerate(img):
        for x, c in enumerate(row):
            im.putpixel((x, y), c)
    im.save(os.path.join(OUT, name + ".png"))


def crusted(seed, side):
    rng = random.Random(seed)
    img = end_stone_base(rng)
    # Voronoi plates of glaze; the gaps between them (cracks) show the End Stone under.
    pts = [(rng.uniform(0, N), rng.uniform(0, N)) for _ in range(5)]
    glaze = [(214, 190, 120), (202, 174, 104), (190, 160, 94), (176, 146, 86)]
    n = fbm(rng, ((4, 0.7), (16, 0.3)))
    for y in range(N):
        for x in range(N):
            d = sorted(min((x - px + dx) ** 2 + (y - py + dy) ** 2 for dx in (-N, 0, N) for dy in (-N, 0, N)) ** 0.5 for px, py in pts)
            edge = d[1] - d[0]
            if side and y > 4 + int(n[y][x] * 6):
                continue  # the glaze runs down the side only a little way, ragged
            if edge < 1.0:
                img[y][x] = (156, 136, 88)  # crack between plates
                continue
            t = 1 - n[y][x]
            c = ramp(glaze, t * 0.9 + (0.25 if edge < 1.8 else 0))
            img[y][x] = mix(img[y][x], c, 0.78)
    return img


MOSS = [(178, 146, 196), (158, 126, 180), (138, 108, 162), (118, 90, 142), (98, 74, 122)]


def moss_frames(seed):
    rng = random.Random(seed)
    clumps = fbm(rng, ((4, 0.55), (8, 0.3), (16, 0.15)))
    frames = []
    for f in range(3):
        breath = (f - 1) * 0.06  # frame 0 darker, 2 lighter: a slow breath
        fr = []
        for y in range(N):
            row = []
            for x in range(N):
                t = 1 - clumps[y][x] - breath
                c = ramp(MOSS, t)
                # clump tops: a highlight on the upper-left of each bump
                if clumps[y][x] - clumps[(y - 1) % N][x] > 0.05 and clumps[y][x] > 0.55:
                    c = mix(c, (204, 176, 222), 0.4 + breath)
                row.append(c)
            fr.append(row)
        frames.append(fr)
    rng2 = random.Random(seed + 1)
    for _ in range(5):  # tiny glints of breath that brighten across the frames
        x, y = rng2.randrange(N), rng2.randrange(N)
        for f in range(3):
            frames[f][y][x] = mix(frames[f][y][x], (246, 228, 250), 0.25 + 0.3 * f)
    return frames[0] + frames[1] + frames[2]


def main():
    save(crusted(11, False), "crusted_end_stone_top")
    save(crusted(11, True), "crusted_end_stone")
    save(moss_frames(41), "breath_moss")


if __name__ == "__main__":
    main()
