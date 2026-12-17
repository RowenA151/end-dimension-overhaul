#!/usr/bin/env python3
"""Ground textures v3 (Rowen's 2026-12-17 playtest: the new ground looked out of place).

Every ground block now starts from End Stone's own pale yellow palette and texture grain, so a patch of it reads as
"End Stone, changed" and sits in the End instead of fighting it:
  crusted_end_stone(_top)  End Stone under a dull amber glaze, cracked into a few plates (no bright orange cobbles)
  pebbled_loam(_top)       End Stone gravel in dusky mauve soil (pebbles as End Stone chips, not yellow dots)
  chorus_loam(_top)        soft mauve-grey soil with a few chorus specks (less saturated, no grid)
  breath_moss              clumpy moss in muted lilac, 3 frames that breathe (same mcmeta)
  void_slate_top           deepslate-like top, irregular cracks (no repeated spiral)
  scorched_end_stone       End Stone darkened to soot with a few faint embers (no orange swirl grid)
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


def loam_ground(rng, pal):
    n = fbm(rng, ((4, 0.5), (8, 0.35), (16, 0.15)))
    return [[ramp(pal, 1 - n[y][x]) for x in range(N)] for y in range(N)]


LOAM = [(140, 118, 128), (126, 104, 116), (112, 92, 104), (99, 81, 93), (86, 70, 82)]


def chorus_loam(seed, side):
    rng = random.Random(seed)
    img = loam_ground(rng, LOAM)
    for _ in range(5):  # chorus fragments: a pale lilac speck with a shadow under
        x, y = rng.randrange(N), rng.randrange(N)
        img[y][x] = (176, 150, 178)
        img[(y + 1) % N][x] = shade(img[(y + 1) % N][x], 0.82)
    for _ in range(6):  # a few dark crumbs
        x, y = rng.randrange(N), rng.randrange(N)
        img[y][x] = (74, 59, 70)
    return img


def pebbled(seed, side):
    rng = random.Random(seed)
    img = loam_ground(rng, LOAM)
    placed = []
    tries = 0
    while len(placed) < (9 if not side else 7) and tries < 400:
        tries += 1
        w, h = rng.choice([(2, 2), (3, 2), (2, 3), (3, 3), (2, 1)])
        x, y = rng.randrange(N), rng.randrange(N)
        if any(abs(((x - px + 8) % N) - 8) < 4 and abs(((y - py + 8) % N) - 8) < 4 for px, py in placed):
            continue
        placed.append((x, y))
        for dy in range(h):
            for dx in range(w):
                if dx == w - 1 and dy == h - 1 and w * h >= 6:
                    continue  # nick one corner so chips aren't squares
                c = END[1 + min(3, dy + rng.randrange(2))]
                img[(y + dy) % N][(x + dx) % N] = c
        for dx in range(w):  # shadow under each chip
            yy = (y + h) % N
            img[yy][(x + dx) % N] = shade(img[yy][(x + dx) % N], 0.75)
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


SLATE = [(66, 62, 84), (58, 54, 76), (50, 47, 67), (43, 40, 58), (36, 33, 50)]


def slate_top(seed):
    rng = random.Random(seed)
    n = fbm(rng, ((4, 0.5), (8, 0.3), (16, 0.2)))
    img = [[ramp(SLATE, 1 - n[y][x]) for x in range(N)] for y in range(N)]
    # Short faint scratches and pale flecks, like deepslate's top.
    for _ in range(7):
        x, y = rng.randrange(N), rng.randrange(N)
        for k in range(rng.randrange(2, 4)):
            img[y % N][(x + k) % N] = shade(img[y % N][(x + k) % N], 0.72)
    for _ in range(6):
        x, y = rng.randrange(N), rng.randrange(N)
        img[y][x] = (82, 78, 104)
    return img


def scorched(seed):
    rng = random.Random(seed)
    img = end_stone_base(rng)
    soot = fbm(rng, ((4, 0.6), (8, 0.4)))
    char = [(120, 112, 90), (98, 90, 74), (80, 73, 62), (64, 58, 52), (50, 45, 42)]
    for y in range(N):
        for x in range(N):
            t = soot[y][x]
            img[y][x] = mix(img[y][x], ramp(char, 1 - t), min(1, 0.55 + t * 0.5))
    for _ in range(3):  # faint embers in the darkest pits
        x, y = rng.randrange(N), rng.randrange(N)
        img[y][x] = (196, 104, 52)
        img[y][(x + 1) % N] = (150, 84, 50)
    return img


def main():
    save(crusted(11, False), "crusted_end_stone_top")
    save(crusted(11, True), "crusted_end_stone")
    save(pebbled(21, False), "pebbled_loam_top")
    save(pebbled(22, True), "pebbled_loam")
    save(chorus_loam(31, False), "chorus_loam_top")
    save(chorus_loam(32, True), "chorus_loam")
    save(moss_frames(41), "breath_moss")
    save(slate_top(51), "void_slate_top")
    save(scorched(61), "scorched_end_stone")


if __name__ == "__main__":
    main()
