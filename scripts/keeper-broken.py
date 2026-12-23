#!/usr/bin/env python3
"""The plates the Threshold Keeper's crew break out through (entity/KeeperCrew): textures/entity/threshold_keeper_broken_1.png
(its free arm) and _2.png (both arms), clear but for the hole, its lit edge and the cracks round it. The renderer lays
them over its skin. Usage: python3 scripts/keeper-broken.py"""
import json
import random
from pathlib import Path

from PIL import Image

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul"
GEO = json.loads((A / "geo/threshold_keeper.geo.json").read_text())["minecraft:geometry"][0]
SKIN = Image.open(A / "textures/entity/threshold_keeper.png").convert("RGBA")
SX = SKIN.width / GEO["description"]["texture_width"]
DARK = [(16, 9, 24, 255), (24, 13, 36, 255), (11, 6, 17, 255)]


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)


def face(out, uv, hole, rnd):
    """One side of a cube: cracks all over it, and in the middle, if `hole`, the plate gone."""
    (u, v), (w, h) = uv["uv"], uv["uv_size"]
    x0, x1 = sorted((round(u * SX), round((u + w) * SX)))
    y0, y1 = sorted((round(v * SX), round((v + h) * SX)))
    w, h = x1 - x0, y1 - y0
    cx, cy, rx, ry = (w - 1) / 2, (h - 1) / 2, w * 0.33, h * 0.36
    gone = set()
    if hole:
        for y in range(h):
            for x in range(w):
                if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 < 1 + rnd.uniform(-0.3, 0.25):
                    gone.add((x, y))
    marks = {}
    for x, y in gone:
        marks[x, y] = rnd.choice(DARK)
        for dx, dy, k in ((0, 1, 1.3), (1, 0, 1.18), (-1, 0, 0.62), (0, -1, 0.5)):  # broken stone: lit below, in shadow above
            n = (x + dx, y + dy)
            if n not in gone and 0 <= n[0] < w and 0 <= n[1] < h:
                marks[n] = shade(SKIN.getpixel((x0 + n[0], y0 + n[1])), k)
    for _ in range(5 if hole else 2):
        x, y = (cx, cy) if hole else (rnd.uniform(0, w), rnd.uniform(0, h))
        dx, dy = rnd.choice((-1, 1)) * rnd.uniform(0.3, 1), rnd.choice((-1, 1)) * rnd.uniform(0.3, 1)
        for _ in range(max(w, h)):
            p = (int(round(x)), int(round(y)))
            if 0 <= p[0] < w and 0 <= p[1] < h and p not in gone:
                marks[p] = shade(SKIN.getpixel((x0 + p[0], y0 + p[1])), 0.38)
            x += dx + rnd.uniform(-0.5, 0.5)
            y += dy + rnd.uniform(-0.5, 0.5)
    for (x, y), c in marks.items():
        if SKIN.getpixel((x0 + x, y0 + y))[3] > 0:
            out.putpixel((x0 + x, y0 + y), c)


def arm(out, side, outer, seed):
    rnd = random.Random(seed)
    bones = {b["name"]: b for b in GEO["bones"]}
    for bone, broken in (("forearm_" + side, True), ("upper_arm_" + side, False)):
        cubes = [c for c in bones[bone]["cubes"] if min(c["size"]) > 0.9 or c["size"][0] > 6]
        for i, c in enumerate(cubes):
            for name in ("north", "south", outer):
                face(out, c["uv"][name], broken and i < 2 and name in ("north", outer), rnd)


one = Image.new("RGBA", SKIN.size)
arm(one, "left", "west", 7)
one.save(A / "textures/entity/threshold_keeper_broken_1.png")
arm(one, "right", "east", 11)
one.save(A / "textures/entity/threshold_keeper_broken_2.png")
