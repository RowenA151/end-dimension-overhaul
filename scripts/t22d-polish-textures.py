#!/usr/bin/env python3
"""T22d polish: block textures that read badly in End light (see history/decision-log.md, "### T22d: polish").

- Breath Moss: read as a loud violet carpet over a wide area. Lower saturation, darker mid-tones and more pixel to
  pixel variation (some greyer, some bluer, some warmer), same three breathing frames.
- Void Slate and its set: nearly black in End light. Lifted a little (it stays the darkest stone, blue-black), and its
  bright flecks are now faint violet instead of bright blue-white.
- Chorus Hive: was a plain grey box. Now woven chorus husk (over-under strands in the Chorus Planks / litter palette)
  with a rounded entrance hole on each side, Crawlers' eyes in it (c1..c3), and a full hive's chorus cells glowing
  through the weave; its top is a honeycomb of chorus cells.

The grade works from the textures as T22b left them (git commit c45f512), so running it again gives the same files.
Usage: python3 scripts/t22d-polish-textures.py
"""
import colorsys, io, math, os, random, subprocess
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
BLOCK_REL = 'src/main/resources/assets/endoverhaul/textures/block'
BLOCK = os.path.join(ROOT, BLOCK_REL)
BASE = 'c45f512'


def original(name):
    data = subprocess.check_output(['git', '-C', ROOT, 'show', BASE + ':' + BLOCK_REL + '/' + name + '.png'])
    return Image.open(io.BytesIO(data)).convert('RGBA')


def h(x, y, k):
    """A stable 0..1 hash of a texel."""
    n = (x * 374761393 + y * 668265263 + k * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def clamp(v, lo=0.0, hi=1.0):
    return max(lo, min(hi, v))


# ---- Breath Moss -------------------------------------------------------------------------------------------------
def breath_moss():
    im = original('breath_moss')
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            hh, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            fx, fy = x, y % 16  # the same variation on every frame, so the breathing does not shimmer
            j = h(fx, fy, 1)
            # Hue: most stay violet, some drift to a dusky blue, a few to a warm mauve.
            hh = (hh + (j - 0.5) * 0.06 + (0.035 if h(fx, fy, 2) > 0.8 else 0) - (0.03 if h(fx, fy, 3) > 0.85 else 0)) % 1.0
            s = s * (0.5 + 0.2 * h(fx, fy, 4))
            # Darker mid-tones, the highlights kept (the breathing glints), a little texel noise.
            v = v ** 1.25 * (0.88 + 0.2 * h(fx, fy, 5))
            if v > 0.75:
                v = 0.75 + (v - 0.75) * 0.7
            r2, g2, b2 = colorsys.hsv_to_rgb(hh, clamp(s), clamp(v))
            px[x, y] = (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)
    im.save(os.path.join(BLOCK, 'breath_moss.png'))


# ---- Void Slate ----------------------------------------------------------------------------------------------------
SLATE = ['void_slate', 'void_slate_top', 'cobbled_void_slate', 'polished_void_slate', 'void_slate_bricks', 'void_slate_tiles']


def void_slate(name):
    im = original(name)
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            hh, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if v > 0.5 and s > 0.15:
                # A fleck: faint violet, not a bright star.
                hh, s, v = 0.74 + (h(x, y, 7) - 0.5) * 0.04, 0.42, 0.5 + 0.12 * (v - 0.5) / 0.5
            else:
                # The stone: lifted a little, blue-black.
                v = clamp(v * 1.22 + 0.035)
                hh = hh + (0.665 - hh) * 0.3 if s > 0.05 else 0.665
                s = clamp(s * 0.95 + 0.04)
            r2, g2, b2 = colorsys.hsv_to_rgb(hh % 1.0, s, v)
            px[x, y] = (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)
    im.save(os.path.join(BLOCK, name + '.png'))


# ---- Chorus Hive ---------------------------------------------------------------------------------------------------
# The Chorus Planks / litter palette: pale lilac strands, mid mauve, deep plum shadows, near-black hole.
STRAND = [(226, 180, 236), (208, 158, 222), (188, 138, 206)]  # saturated: End light greys them a lot
UNDER = [(152, 102, 172), (132, 86, 156)]
GAP = (78, 54, 96)
HOLE = (34, 22, 44)
HOLE_RIM = (98, 70, 116)
EYE = (240, 214, 120)
CELL = (186, 92, 214)
CELL_GLOW = (236, 158, 250)


def weave(seed):
    """Over-under weave: horizontal strands two texels high, vertical ribs every four, crossing over and under."""
    rnd = random.Random(seed)
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            row, col = y // 2, x // 4
            over = (row + col) % 2 == 0  # the horizontal strand is on top here
            edge = y % 2 == 1  # the lower texel of a strand is in its shadow
            rib = x % 4 in (1, 2)
            if over or not rib:
                c = STRAND[(row + rnd.randrange(2)) % 3]
                if edge:
                    c = UNDER[0]
                if not over and x % 4 in (0, 3):
                    c = GAP if edge else UNDER[1]
            else:
                # A vertical rib crossing over the strand: lit on its left, shaded on its right.
                c = STRAND[0] if x % 4 == 1 else STRAND[2]
            n = (h(x, y, seed) - 0.5) * 14
            px[x, y] = (round(clamp(c[0] + n, 0, 255)), round(clamp(c[1] + n, 0, 255)), round(clamp(c[2] + n, 0, 255)), 255)
    return im


# The entrance: a rounded hole, 6 wide and 4 high, low in the middle of the side, with a worn rim.
HOLE_TEX = {(x, y) for x in range(5, 11) for y in range(8, 12)} - {(5, 8), (10, 8), (5, 11), (10, 11)}
RIM_TEX = {(x, y) for x in range(4, 12) for y in range(7, 13)} - HOLE_TEX - {(4, 7), (11, 7), (4, 12), (11, 12)}
# A full hive: chorus cells glowing through gaps in the weave.
FULL_CELLS = [(2, 2), (13, 3), (1, 13), (14, 12), (6, 4), (11, 14), (3, 6)]


def hive_side(crawlers, full):
    im = weave(5)
    px = im.load()
    # Bound at top and bottom by a darker husk band, so the hive reads as a woven box, not a wall of weave.
    for x in range(16):
        px[x, 0] = UNDER[1] + (255,)
        px[x, 15] = GAP + (255,)
        px[x, 14] = UNDER[0] + (255,)
    if full:
        for cx, cy in FULL_CELLS:
            px[cx, cy] = CELL_GLOW + (255,)
            for dx, dy in ((1, 0), (0, 1)):
                if 0 <= cx + dx < 16 and 0 <= cy + dy < 16:
                    px[cx + dx, cy + dy] = CELL + (255,)
    for p in RIM_TEX:
        px[p] = HOLE_RIM + (255,)
    for p in HOLE_TEX:
        px[p] = HOLE + (255,)
    if full:
        # Chorus fruit packed in the back of the hole, a soft glow.
        for p in ((7, 11), (8, 11), (6, 10), (9, 10)):
            px[p] = CELL + (255,)
    # Eye pairs in the dark, one per Crawler at home.
    eyes = [[(6, 9), (7, 9)], [(9, 10), (10, 10)], [(7, 11), (8, 11)]]
    for k in range(crawlers):
        for p in eyes[k]:
            px[p] = EYE + (255,)
    return im


def hive_top():
    """A honeycomb of chorus cells (hex-like cells on an offset grid, tiling): lilac walls, plum cells, some filled with
    chorus."""
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    centres = [(cx, cy) for cy in (0, 8) for cx in (0, 8)] + [(cx + 4, cy + 4) for cy in (0, 8) for cx in (0, 8)]
    for y in range(16):
        for x in range(16):
            ds = []
            for i, (cx, cy) in enumerate(centres):
                dx = min(abs(x + 0.5 - cx - 0.5), 16 - abs(x + 0.5 - cx - 0.5))
                dy = min(abs(y + 0.5 - cy - 0.5), 16 - abs(y + 0.5 - cy - 0.5))
                ds.append((math.hypot(dx * 0.85, dy), i))
            ds.sort()
            (d1, i1), (d2, _) = ds[0], ds[1]
            if d2 - d1 < 0.6:
                c = STRAND[0] if h(x, y, 12) > 0.5 else STRAND[1]
            else:
                filled = i1 in (1, 4, 6)
                deep = d1 < 2.3
                if filled:
                    c = (206, 140, 220) if d1 < 1.1 else (160, 92, 182) if deep else (128, 80, 150)
                else:
                    c = (84, 50, 104) if deep else (118, 76, 140)  # an empty cell, plum (black read as holes)
            n = (h(x, y, 11) - 0.5) * 10
            px[x, y] = (round(clamp(c[0] + n, 0, 255)), round(clamp(c[1] + n, 0, 255)), round(clamp(c[2] + n, 0, 255)), 255)
    return im


def main():
    breath_moss()
    for n in SLATE:
        void_slate(n)
    hive_side(0, False).save(os.path.join(BLOCK, 'chorus_hive_side.png'))
    for c in (1, 2, 3):
        hive_side(c, False).save(os.path.join(BLOCK, 'chorus_hive_side_c%d.png' % c))
    hive_side(0, True).save(os.path.join(BLOCK, 'chorus_hive_side_full.png'))
    for c in (1, 2, 3):
        hive_side(c, True).save(os.path.join(BLOCK, 'chorus_hive_side_full_c%d.png' % c))
    hive_top().save(os.path.join(BLOCK, 'chorus_hive_top.png'))


if __name__ == '__main__':
    main()
