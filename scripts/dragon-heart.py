#!/usr/bin/env python3
"""Paints the Dragon Heart and builds its block models: a blocky crystal breaking out of a dark, cracked egg shell
(Rowen, 2026-12-22: "it isn't vanilla at all", then "A ... or C or maybe a combo"). Only boxes and 16-pixel textures.

  python3 scripts/dragon-heart.py            the crystal in its shell
  python3 scripts/dragon-heart.py --plain    the crystal alone

Writes block/dragon_heart (the block and item) and its parts, which client/DragonHeartRenderer draws larger in a cradle.
"""
import json
import random
import sys
from pathlib import Path

from PIL import Image

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul"
SCALE = 0.62  # the shapes below are in pixels of the texture; the block shows them this much smaller

# (width, from height, to height): the crystal, bottom to point, drawn twice with an eighth of a turn between
CRYSTAL = [(5, 1, 4), (8, 4, 9), (10, 9, 15), (8, 15, 18), (6, 18, 21), (4, 21, 23), (2, 23, 25)]
# whole layers of the shell, then what is left of its broken wall: (x0, y0, z0, x1, y1, z1) from the middle
CUP = [(-4, 0, -4, 4, 1, 4), (-6, 1, -6, 6, 3, 6), (-7, 3, -7, 7, 7, 7)]
WALL = [(-7, 7, -7, -3, 13, -5), (-3, 7, -7, 2, 9, -5), (2, 7, -7, 7, 11, -5),
        (-7, 7, 5, -4, 9, 7), (-4, 7, 5, 1, 12, 7), (1, 7, 5, 7, 10, 7),
        (-7, 7, -5, -5, 10, 0), (-7, 7, 0, -5, 8, 5), (5, 7, -5, 7, 9, -1), (5, 7, -1, 7, 14, 3), (5, 7, 3, 7, 10, 5)]
# pieces of it that hang in the air
SHARDS = [(-9, 14, -6, -7, 18, -2), (4, 13, -9, 8, 15, -7), (8, 17, 0, 10, 20, 3), (-5, 15, 7, -2, 18, 9), (-8, 20, 3, -6, 22, 5), (2, 21, -8, 4, 23, -6)]


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def crystal_texture():
    """Long facets of cyan, dark at one edge and pale at the other, with a few glints."""
    r = random.Random(41)
    ramp = [rgb(c) for c in ("1b8f94", "27b5b0", "3fe6d2", "74f0e0", "b4fbf0", "f4fffd")]
    im = Image.new("RGB", (16, 16), ramp[2])
    for _ in range(15):
        x, y, n = r.randrange(16), r.randrange(16), r.randint(3, 7)
        for k in range(n):  # a facet: its shaded edge, its face, its lit edge
            for w, v in ((0, 0 if k > 1 else 1), (1, 1), (2, 3), (3, 4 if k < n - 2 else 3)):
                im.putpixel(((x + w - k // 3) % 16, (y + k) % 16), ramp[v])
    for x, y in ((4, 3), (12, 7), (7, 12)):
        im.putpixel((x, y), ramp[5])
        im.putpixel((x, y + 1), ramp[4])
        im.putpixel((x + 1, y), ramp[4])
    return im


def shell_texture():
    """Near-black violet scale in flakes, split by a few long cracks the crystal's light shows through."""
    r = random.Random(7)
    dark = [rgb(c) for c in ("1a1326", "231a33", "2e2244", "3b2a5c")]
    im = Image.new("RGB", (16, 16), dark[1])
    for _ in range(26):
        x, y, v = r.randrange(16), r.randrange(16), r.choice((0, 0, 2))
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1))[:r.randint(2, 4)]:
            im.putpixel(((x + dx) % 16, (y + dy) % 16), dark[v])
    for _ in range(9):
        im.putpixel((r.randrange(16), r.randrange(16)), dark[3])
    for path in ([(5, 1), (5, 2), (5, 3), (6, 4), (6, 5), (6, 6), (7, 7), (7, 8), (6, 9), (6, 10), (6, 11), (5, 12), (5, 13)],
                 [(8, 8), (9, 9), (10, 9), (11, 10), (11, 11), (12, 12)], [(12, 2), (12, 3), (11, 4), (11, 5), (12, 6), (13, 7)], [(2, 9), (3, 8), (4, 8), (5, 9)]):
        for i, (x, y) in enumerate(path):
            im.putpixel((x, y), rgb("8ff5e6" if i % 5 == 1 else "3fe6d2" if i < len(path) - 2 else "1b8488"))
    return im


def strand_texture():
    """A thin vein of the same light, for the strands that hold the Heart in its cradle: a pixel thick, a little crooked."""
    im = Image.new("RGBA", (16, 16))
    for x, y in enumerate((7, 7, 8, 8, 8, 7, 7, 7, 6, 6, 7, 7, 8, 8, 7, 7)):
        im.putpixel((x, y), rgb("8ff5e6" if x % 6 == 1 else "3fe6d2" if x % 6 < 4 else "27b5b0") + (255,))
    return im


def box(b, tex, seed, turned=False):
    x0, y0, z0, x1, y1, z1 = b
    faces = {}
    for i, (side, w, h) in enumerate((("north", x1 - x0, y1 - y0), ("south", x1 - x0, y1 - y0), ("east", z1 - z0, y1 - y0), ("west", z1 - z0, y1 - y0), ("up", x1 - x0, z1 - z0), ("down", x1 - x0, z1 - z0))):
        if tex == "#shell" and y1 <= 16:  # laid on by place, so a crack runs on from one piece to the next
            u = 8 + (z0 if side in ("east", "west") else x0)
            v = 8 + z0 if side in ("up", "down") else 16 - y1
        else:
            u, v = (seed * 5 + i * 3) % (17 - w), (seed * 3 + i * 2) % (17 - h)
        u, v = max(0, min(16 - w, u)), max(0, min(16 - h, v))
        faces[side] = {"uv": [u, v, u + w, v + h], "texture": tex}
    e = {"from": [round(8 + x0 * SCALE, 3), round(y0 * SCALE, 3), round(8 + z0 * SCALE, 3)], "to": [round(8 + x1 * SCALE, 3), round(y1 * SCALE, 3), round(8 + z1 * SCALE, 3)]}
    if turned:
        e["rotation"] = {"origin": [8, 0, 8], "axis": "y", "angle": 45}
    e["faces"] = faces
    return e


def crystal():
    out = []
    for i, (w, a, b) in enumerate(CRYSTAL):
        out.append(box((-w / 2, a, -w / 2, w / 2, b, w / 2), "#crystal", i))
        n = w * 0.9  # a little slimmer and lower, so no two faces lie in one plane
        out.append(box((-n / 2, a + 0.1, -n / 2, n / 2, b - 0.1, n / 2), "#crystal", i + 3, True))
    return out


def model(name, elements):
    m = {"parent": "minecraft:block/block", "ambientocclusion": False,
         "textures": {"crystal": "endoverhaul:block/dragon_heart", "shell": "endoverhaul:block/dragon_heart_shell", "particle": "endoverhaul:block/dragon_heart"}, "elements": elements}
    (A / f"models/block/{name}.json").write_text(json.dumps(m, separators=(",", ":")) + "\n")


def main():
    plain = "--plain" in sys.argv
    crystal_texture().save(A / "textures/block/dragon_heart.png")
    shell_texture().save(A / "textures/block/dragon_heart_shell.png")
    strand_texture().save(A / "textures/entity/dragon_heart_strand.png")
    shell = [] if plain else [box(b, "#shell", i) for i, b in enumerate(CUP + WALL)]
    shards = [] if plain else [box(b, "#shell", i + 2) for i, b in enumerate(SHARDS)]
    model("dragon_heart", crystal() + shell)
    model("dragon_heart_crystal", crystal())
    model("dragon_heart_shell", shell)
    model("dragon_heart_shards", shards)


if __name__ == "__main__":
    main()
