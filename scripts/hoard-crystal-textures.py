#!/usr/bin/env python3
"""Hoard Crystal textures (2026-12-18): End Stone with XP-green crystals in it, and three Steeped End Stone stages.

Five hand-drawn shards in an experience-orb green over vanilla End Stone. Steeped End Stone shows two, three, then
four of the shards, paler, as the XP poured in grows. Each also gets a *_glow overlay (the shards' bright pixels only)
that its block model draws at full light (2026-12-18 client pass: unlit, the shards read as dull moss in the End's
light): the Hoard Crystal's shards glow like XP orbs, the Steeped stages' glints brighten stage by stage.
Needs vanilla's block textures: unzip assets/minecraft/textures/block/end_stone.png from
build/moddev/artifacts/neoforge-*-client-extra-aka-minecraft-resources.jar, then
python3 scripts/hoard-crystal-textures.py <dir with the vanilla PNGs> [src/main/resources/assets/endoverhaul/textures/block]
"""
import os
import sys

from PIL import Image

VAN = sys.argv[1]
OUT = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/block')

def load(n):
    return Image.open(os.path.join(VAN, n + '.png')).convert('RGBA')


end = load('end_stone')
W, H = end.size
# Hand-drawn shards, one digit per cluster's shade: 1 rim (dark), 2 body, 3 light, 4 glint. Letters a-e name the
# cluster each pixel belongs to (stage k of the Steeped stone shows the first k clusters), '.' is End Stone.
SHADE = [
    "................",
    "..34............",
    "..3321......4...",
    "...221.....332..",
    "....21....3321..",
    "..........221...",
    "...........1....",
    "......4.........",
    ".....332........",
    ".....3221.....3.",
    "......221....321",
    ".......1....321.",
    "............21..",
    "..43............",
    "..321...........",
    "...1............",
]
WHO = [
    "................",
    "..aa............",
    "..aaaa......c...",
    "...aaa.....ccc..",
    "....aa....cccc..",
    "..........ccc...",
    "...........c....",
    "......b.........",
    ".....bbb........",
    ".....bbbb.....d.",
    "......bbb....ddd",
    ".......b....ddd.",
    "............dd..",
    "..ee............",
    "..eee...........",
    "...e............",
]
RAMP = {1: (40, 78, 30), 2: (92, 162, 40), 3: (170, 228, 70), 4: (236, 255, 168)}
gem = {}
for y in range(H):
    for x in range(W):
        if SHADE[y][x] != '.':
            gem[(x, y)] = (int(SHADE[y][x]), WHO[y][x])
names = sorted({w for _, w in gem.values()})


def colour(shade, dim=0.0):
    c = RAMP[shade]
    base = (226, 226, 160)
    return tuple(int(c[i] * (1 - dim) + base[i] * dim) for i in range(3)) + (255,)


def paint(cells, dim):
    im = end.copy()
    for p in cells:
        im.putpixel(p, colour(gem[p][0], dim))
    return im


paint(gem, 0.0).save(os.path.join(OUT, 'hoard_crystal.png'))
for stage in (1, 2, 3):
    cells = [p for p, (_, w) in gem.items() if names.index(w) < stage + 1]
    paint(cells, 0.55 - 0.12 * stage).save(os.path.join(OUT, 'steeped_end_stone_%d.png' % stage))


# The glow overlays: the lit pixels of each shard (no dark rim), drawn full bright by the block models.
GLOW = {2: (118, 214, 44), 3: (196, 250, 86), 4: (246, 255, 196)}


def glow(cells, dim):
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    for p in cells:
        shade = gem[p][0]
        if shade < 2:
            continue
        c = GLOW[shade]
        im.putpixel(p, tuple(int(c[i] * (1 - dim)) for i in range(3)) + (255,))
    return im


glow(gem, 0.0).save(os.path.join(OUT, 'hoard_crystal_glow.png'))
for stage in (1, 2, 3):
    # only the glints (shade 3 and 4) of the shards this stage shows, dimmer at first
    cells = [p for p, (sh, w) in gem.items() if names.index(w) < stage + 1 and sh >= 3]
    glow(cells, 0.45 - 0.15 * stage).save(os.path.join(OUT, 'steeped_end_stone_%d_glow.png' % stage))


# Stage 4: a stone that keeps a player's XP (the Onlookers', docs/19). Brimming: every shard in its lightest shades,
# with a haze of glints run out into the stone round them.
def kept():
    lit = {p: min(4, sh + 1) for p, (sh, _) in gem.items()}
    haze = {(x + dx, y + dy) for (x, y) in gem for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
            if (x + dx, y + dy) not in gem and 0 <= x + dx < W and 0 <= y + dy < H and (x * 7 + y * 5 + dx) % 3 == 0}
    im, over = end.copy(), Image.new('RGBA', (W, H), (0, 0, 0, 0))
    for p, sh in lit.items():
        im.putpixel(p, RAMP[sh] + (255,))
        over.putpixel(p, GLOW[sh] + (255,))
    for p in haze:
        im.putpixel(p, RAMP[2] + (255,))
        over.putpixel(p, (88, 160, 40, 255))
    return im, over


for im, suffix in zip(kept(), ('', '_glow')):
    im.save(os.path.join(OUT, 'steeped_end_stone_4%s.png' % suffix))
