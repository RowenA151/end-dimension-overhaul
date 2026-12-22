#!/usr/bin/env python3
"""Draws the guide book's screen background (textures/gui/guide.png) and its item icon (textures/item/end_guide.png).

Run from the repo root: python3 scripts/guide-textures.py. Seeded, so it redraws the same pixels."""
import random
from PIL import Image

random.seed(20261219)
ROOT = "src/main/resources/assets/endoverhaul/textures/"

# --- the open book: 292x190 at (0, 0) of a 512x256 sheet (client.GuideScreen.W/H) ---
W, H = 292, 190
img = Image.new("RGBA", (512, 256), (0, 0, 0, 0))
px = img.load()


def jitter(c, n):
    d = random.randint(-n, n)
    return tuple(max(0, min(255, v + d)) for v in c[:3]) + (255,)


# Cover: deep violet leather, a lighter rim, rounded corners.
for y in range(H):
    for x in range(W):
        corner = min(x, W - 1 - x) + min(y, H - 1 - y)
        if (x < 2 or x > W - 3) and (y < 2 or y > H - 3) or corner < 2:
            continue
        rim = x < 3 or x > W - 4 or y < 3 or y > H - 4
        base = (74, 44, 110) if rim else (43, 24, 66)
        if x in (3, W - 4) or y in (3, H - 4):
            base = (30, 15, 47)
        px[x, y] = jitter(base, 5)

# Page stacks: a few pale lines showing the thickness under each page.
L0, L1, R0, R1, T, B = 14, 145, 147, 277, 11, 177
for i, shade in enumerate([(176, 166, 146), (196, 187, 166), (214, 206, 184)]):
    for x in range(L0 - 3 + i, R1 + 3 - i):
        px[x, B + 3 - i] = jitter(shade, 3)
    for y in range(T + 2, B + 3 - i):
        px[L0 - 3 + i, y] = jitter(shade, 3)
        px[R1 + 2 - i, y] = jitter(shade, 3)

# Pages: pale End Stone parchment, shaded toward the spine.
for y in range(T, B + 1):
    for x in range(L0, R1 + 1):
        if L1 < x < R0:
            continue
        d = (L1 - x) if x <= L1 else (x - R0)
        shade = max(0, 14 - d) * 2  # darker near the spine
        edge = 6 if y in (T, B) or x in (L0, R1) else 0
        c = (238 - shade - edge, 232 - shade - edge, 208 - shade - edge)
        px[x, y] = jitter(c, 3)
# The spine: a dark gutter with a violet thread.
for y in range(T - 1, B + 2):
    px[L1 + 1, y] = jitter((120, 104, 128), 4)
    px[R0 - 1, y] = jitter((120, 104, 128), 4)
    px[146, y] = jitter((88, 52, 124), 6) if y % 6 else (140, 98, 190, 255)
# Small End-star marks in the cover's corners.
for cx, cy in [(7, 7), (W - 8, 7), (7, H - 8), (W - 8, H - 8)]:
    for dx, dy in [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)]:
        px[cx + dx, cy + dy] = (190, 160, 230, 255) if (dx, dy) == (0, 0) else (122, 88, 168, 255)

# --- the picture plate at (296, 0), 116x56 (GuideScreen.PLATE_*): an abyss-navy ground, lit in the middle, in a thin frame ---
PW, PH = 116, 56
for y in range(PH):
    for x in range(PW):
        d = min(x, y, PW - 1 - x, PH - 1 - y)
        if d == 0:
            c = (122, 88, 168) if (x in (0, PW - 1)) != (y in (0, PH - 1)) else (238, 232, 208)
        elif d == 1:
            c = (58, 34, 88)
        elif d == 2:
            c = (10, 24, 36)
        else:
            r = min(1.0, (((x - PW / 2) / 58) ** 2 + ((y - PH / 2) / 30) ** 2) ** 0.5)
            k = (1 - r) ** 1.3
            c = tuple(int(a + (b - a) * k) for a, b in zip((16, 42, 58), (92, 178, 178)))
        px[296 + x, y] = jitter(c, 2)

# --- the page arrows at (296, 60), 24x13 each: right plain, right hovered, and the same mirrored below ---
ARROW = [
    "............##..........",
    "............#o#.........",
    "............#oo#........",
    "..###########ooo#.......",
    "..#oooooooooooooo#......",
    "..#ollllllllllllllo#....",
    "..#ooooooooooooooooo#...",
    "..#oddddddddddddddo#....",
    "..#oooooooooooooo#......",
    "..###########ooo#.......",
    "............#oo#........",
    "............#o#.........",
    "............##..........",
]
for hover in (0, 1):
    pal = {"#": (43, 24, 66), "o": (122, 74, 176), "l": (164, 124, 214), "d": (96, 54, 146)} if not hover else \
        {"#": (14, 42, 58), "o": (63, 230, 210), "l": (200, 255, 246), "d": (38, 168, 160)}
    for y, row in enumerate(ARROW):
        for x, ch in enumerate(row[:24]):
            if ch in pal:
                px[296 + 24 * hover + x, 60 + y] = pal[ch] + (255,)
                px[296 + 24 * hover + 23 - x, 73 + y] = pal[ch] + (255,)
img.save(ROOT + "gui/guide.png")

# --- the item: a violet book with pale pages and an End-star on the cover ---
ART = [
    "................",
    "...######.......",
    "..#vvvvvv##.....",
    "..#vvvvvvvv##...",
    "..#vvvvsvvvvv#..",
    "..#vvvsSsvvvv#..",
    "..#vvvvsvvvvv#..",
    "..#vvvvvvvvvv#..",
    "..#vvvvvvvvvv#..",
    "..#vvvvvvvvvv#..",
    "..#vvvvvvvvvv#..",
    "..#lvvvvvvvvv#..",
    "..#plvvvvvvvv#..",
    "..#pplllllllll#.",
    "...#ppppppppppp#",
    "....###########.",
]
PAL = {"#": (31, 16, 48), "v": (78, 44, 118), "s": (164, 124, 214), "S": (236, 222, 255),
       "l": (112, 72, 160), "p": (232, 226, 198)}
icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for y, row in enumerate(ART):
    for x, ch in enumerate(row):
        if ch in PAL:
            c = PAL[ch]
            if ch == "v" and (x + y) % 5 == 0:
                c = (70, 38, 108)
            icon.putpixel((x, y), c + (255,))
icon.save(ROOT + "item/end_guide.png")
print("wrote gui/guide.png and item/end_guide.png")
