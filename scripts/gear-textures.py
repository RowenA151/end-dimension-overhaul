#!/usr/bin/env python3
"""The ranged gear's textures (2026-12-22): Chained Arrow (item and in flight), Chain Crossbow (six states), Shell Shield.

Vanilla's crossbow, arrow and shield keep their shapes; limbs, string and arrowhead become dark iron and chain, and the
shield's face is laid from a shulker's own shell. Needs vanilla's textures: unzip assets/minecraft/textures from
build/moddev/artifacts/neoforge-*-client-extra-aka-minecraft-resources.jar, then
python3 scripts/gear-textures.py <dir>/assets/minecraft/textures
"""
import os
import sys

from PIL import Image

VAN = sys.argv[1]
OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/endoverhaul/textures")
IRON = ["2a3040", "3e4a60", "55637c", "8493ab"]  # vanilla's chain, a touch bluer


def hx(s, a=255):
    return tuple(int(s[i : i + 2], 16) for i in (0, 2, 4)) + (a,)


def load(name):
    return Image.open(os.path.join(VAN, name + ".png")).convert("RGBA")


def save(im, name):
    path = os.path.join(OUT, name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)


def lum(c):
    return (0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]) / 255


def iron(c, lo=0.1, hi=0.8):
    k = min(3, max(0, int((lum(c) - lo) / (hi - lo) * 4)))
    return hx(IRON[k])


def grey(c):
    return max(c[:3]) - min(c[:3]) < 14


def chained_arrow():
    im = load("item/arrow")
    p, head = im.load(), load("item/tipped_arrow_head").load()
    for y in range(16):
        for x in range(16):
            if head[x, y][3] and p[x, y][3] and x > 8:
                p[x, y] = iron(head[x, y], 0.35, 1.0)
    # links wound twice round the shaft, the end hanging
    for x, y, k in ((9, 5, 2), (10, 6, 1), (8, 6, 3), (9, 7, 0), (7, 7, 2), (8, 8, 1), (6, 8, 3), (7, 9, 0), (5, 9, 2), (6, 10, 1),
                    (7, 11, 1), (8, 12, 2), (7, 12, 0), (9, 13, 1), (8, 13, 0), (9, 14, 3), (10, 14, 0)):
        p[x, y] = hx(IRON[k])
    return im


def flying_arrow():
    """The arrow's sheet: row 0-4 its side view (head at x 11-15), 5-9 its back. Iron head, links round the shaft."""
    im = load("entity/projectiles/arrow")
    p = im.load()
    for y in range(5):
        for x in range(16):
            if p[x, y][3] and x >= 11:
                p[x, y] = iron(p[x, y], 0.2, 0.9)
    for x, y, k in ((5, 1, 3), (5, 2, 2), (5, 3, 1), (6, 2, 0), (7, 1, 2), (7, 2, 3), (7, 3, 1), (8, 2, 0), (9, 1, 3), (9, 2, 2), (9, 3, 1)):
        p[x, y] = hx(IRON[k])
    return im


def crossbow(state):
    im = load("item/crossbow_" + state)
    p, bare = im.load(), load("item/crossbow_pulling_2").load()
    loaded = state in ("arrow", "firework")
    stock = {(x, y) for y in range(16) for x in range(16) if abs(x - y) <= 1 and x + y > 7}  # the stock runs down the diagonal
    for y in range(16):
        for x in range(16):
            c = p[x, y]
            if not c[3] or loaded and c != bare[x, y]:  # what is loaded keeps its own colours
                continue
            if grey(c):  # the string is a chain now: link, gap, link
                p[x, y] = hx(IRON[3] if (x + y if state == "standby" else x) % 2 else IRON[1])
            elif (x, y) not in stock and lum(c) < 0.62 and c[0] >= c[2] and (x < 6 or y < 6 or x + y < 12):
                p[x, y] = iron(c, 0.05, 0.5)  # iron limbs
    # the coil of spare chain, wound on the stock
    for x, y, k in ((9, 9, 3), (10, 9, 1), (9, 10, 2), (10, 10, 0), (11, 11, 3), (12, 11, 1), (11, 12, 2)):
        if p[x, y][3]:
            p[x, y] = hx(IRON[k])
    return im


def shell_shield():
    """Vanilla's bannerless shield, its 12 x 22 face laid from a shulker: the lid's front over the base's."""
    im, shell = load("entity/shield_base_nopattern"), load("entity/shulker/shulker").load()
    p, rim = im.load(), hx("5e3b5f")
    k = im.width // 64
    for y in range(22 * k):
        for x in range(12 * k):
            X, Y = x // k, y // k
            c = shell[18 + X, 16 + Y] if Y < 12 else shell[18 + X, 44 + min(7, Y - 12)] if Y < 20 else shell[18 + X, 50 + Y - 20]
            p[k + x, k + y] = rim if X in (0, 11) or Y in (0, 21) or not c[3] else c[:3] + (255,)
    for y in range(k, 23 * k):  # the plate's edges
        for x in list(range(k)) + list(range(13 * k, 14 * k)):
            p[x, y] = hx("6a456b")
    for x in range(k, 25 * k):
        for y in range(k):
            if p[x, y][3]:
                p[x, y] = hx("7d557e")
    return im


def gear_chain():
    """The Chain Post's six links in worn iron, a little lighter than vanilla's chain so it reads in the End's dark."""
    im = Image.open(os.path.join(OUT, "block/chain_post_chain.png")).convert("RGBA")
    p = im.load()
    for y in range(im.height):
        for x in range(im.width):
            if p[x, y][3]:
                v = lum(p[x, y])
                p[x, y] = hx("a9b0bd" if v > 150 else "8b92a1" if v > 125 else "666d7d" if v > 95 else "3b4252")
    return im


save(gear_chain(), "block/gear_chain")
save(chained_arrow(), "item/chained_arrow")
save(flying_arrow(), "entity/projectiles/chained_arrow")
for s in ("standby", "pulling_0", "pulling_1", "pulling_2", "arrow", "firework"):
    save(crossbow(s), "item/chain_crossbow_" + s)
save(shell_shield(), "entity/shield/shell_shield")
