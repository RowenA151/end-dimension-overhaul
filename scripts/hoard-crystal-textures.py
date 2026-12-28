#!/usr/bin/env python3
"""Hoard Crystal textures (2026-12-18): End Stone with XP-green crystals in it, and three Steeped End Stone stages.

Five hand-drawn shards in an experience-orb green over vanilla End Stone. Steeped End Stone shows two, three, then
four of the shards, paler, as the XP poured in grows. Each also gets a *_glow overlay (the shards' bright pixels only)
that its block model draws at full light (2026-12-18 client pass: unlit, the shards read as dull moss in the End's
light): the Steeped stages' glints brighten stage by stage, and the Hoard Crystal has sixteen glows, one for each charge
(Rowen 2026-12-28: "The more it gets the more it glows"): shard after shard lights up, all of them brighten, then the
light runs out into the stone round them. One picture of the block, sixteen of its glow; the models and the blockstate
that go with them (and the item's overrides, by the charges it carries) are written here too.
Needs vanilla's block textures: unzip assets/minecraft/textures/block/end_stone.png from
build/moddev/artifacts/neoforge-*-client-extra-aka-minecraft-resources.jar, then
python3 scripts/hoard-crystal-textures.py <dir with the vanilla PNGs> [src/main/resources/assets/endoverhaul/textures/block]
"""
import json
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


# The Hoard Crystal's own picture has its shards dull, as they are with no light in them: lit ones stand out by day too.
DULL = {1: (30, 56, 26), 2: (52, 88, 36), 3: (78, 116, 48), 4: (112, 146, 76)}
dull = end.copy()
for p, (sh, _) in gem.items():
    dull.putpixel(p, DULL[sh] + (255,))
dull.save(os.path.join(OUT, 'hoard_crystal.png'))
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


# The Hoard Crystal's glow, one for each charge.
CHARGES = 16
DARK, WARM = (96, 160, 44), (164, 238, 84)  # the light in the stone round the shards: at its edge, and close to them


def spread():
    """Every pixel in the order it lights up: the shards one after another, their glints first, then the stone round them, near before far."""
    shards = sorted((p for p in gem if gem[p][0] >= 2), key=lambda p: (names.index(gem[p][1]), -gem[p][0], p))
    rims = sorted((p for p in gem if gem[p][0] < 2), key=lambda p: names.index(gem[p][1]))

    def far(p):  # the block's faces join up, so the light runs round the edge
        return min(min(abs(p[0] - x), W - abs(p[0] - x)) + min(abs(p[1] - y), H - abs(p[1] - y)) for x, y in gem)

    stone = sorted(((x, y) for x in range(W) for y in range(H) if (x, y) not in gem), key=lambda p: (far(p) + ((p[0] * 7 + p[1] * 13) % 5) / 5, p))
    return shards, rims + stone


def charge_glow(k):
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    shards, round_them = spread()
    t = (k - 1) / (CHARGES - 1)
    lit = shards[:round(len(shards) * min(1, 0.22 + 0.78 * (k - 1) / 6))]
    for p in lit:
        c, bright = GLOW[gem[p][0]], 0.72 + 0.28 * t
        white = 0.45 * max(0, t - 0.4) / 0.6  # a full one is all but white in the middle of its shards
        im.putpixel(p, tuple(int((v + (255 - v) * white * (gem[p][0] - 1) / 3) * bright) for v in c) + (255,))
    n = round(118 * max(0, k - 3) / (CHARGES - 3))
    for i, p in enumerate(round_them[:n]):
        near = (1 - i / n) * (0.35 + 0.65 * t)
        im.putpixel(p, tuple(int((a + (b - a) * near) * (0.62 + 0.38 * t)) for a, b in zip(DARK, WARM)) + (255,))
    return im


def write_json(path, data):
    path = os.path.join(OUT, '..', '..', path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(json.dumps(data, indent=2) + '\n')


os.makedirs(os.path.join(OUT, 'hoard_crystal'), exist_ok=True)
MODEL = 'endoverhaul:block/hoard_crystal'
for k in range(1, CHARGES + 1):
    charge_glow(k).save(os.path.join(OUT, 'hoard_crystal', 'glow_%d.png' % k))
    write_json('models/block/hoard_crystal/%d.json' % k, {'parent': MODEL, 'textures': {'glow': '%s/glow_%d' % (MODEL, k)}})
write_json('blockstates/hoard_crystal.json', {'variants': {'charges=%d' % k: {'model': '%s/%d' % (MODEL, k)} for k in range(1, CHARGES + 1)}})
write_json('models/item/hoard_crystal.json', {'parent': MODEL + '/4', 'overrides': [
    {'predicate': {'endoverhaul:charges': k / CHARGES}, 'model': '%s/%d' % (MODEL, k)} for k in range(1, CHARGES + 1)]})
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
