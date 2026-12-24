#!/usr/bin/env python3
"""Paints the Brood Heart and builds its block models: a pale egg lying on its side, cracked open round the middle, with
a crystal grown out of it (Rowen, 2026-12-23: "nest or heart or some crystal something"). Only boxes and 16-pixel textures.

  python3 scripts/brood-heart.py

Writes block/brood_heart_<still|dim|glow|bright>: the same egg with its crystal dead, faint, lit and mid-beat.
"""
import json
import random
from pathlib import Path

from PIL import Image

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul"
MID = 5.6  # the egg's axis over the ground
# the shell, slab by slab along the egg: (from x, to x, radius), blunt end first; between the halves it is broken wide open
SHELL = [(0.4, 1.8, 3.6), (1.8, 5, 5.6), (11.2, 13.4, 5.2), (13.4, 15, 3.8), (15, 15.9, 2)]
# what is left of the shell across the gap: its belly, and broken teeth up the sides: (x0, y0, z0, x1, y1, z1)
TEETH = [(5, 0, 4, 11.2, 1.2, 12), (5, 1.2, 2.6, 7.4, 4.4, 4), (8.8, 1.2, 2.8, 11.2, 5.8, 4), (5, 1.2, 12, 6.6, 6.2, 13.4), (6.6, 1.2, 12, 9.4, 3, 13.2), (9.4, 1.2, 12, 11.2, 4.4, 13.2),
         (5, 4.4, 2.6, 6, 7, 3.8), (5, 9.6, 5.4, 6, 11.2, 8.6), (10.2, 9.2, 7.4, 11.2, 10.8, 10.2)]
# the crystal: the mass in the gap, then the points grown out of it: (x, y, z, half width, height, lean in degrees, axis)
CORE = (5.2, 1.2, 4, 11, 7.6, 12)
POINTS = [(8.1, 6.6, 8, 1.7, 9.2, 0, None), (6.7, 6, 6, 1.25, 6.6, 22.5, "z"), (9.8, 6, 9.8, 1.25, 6.2, -22.5, "z"), (8.4, 6, 5.2, 1.1, 5.4, -22.5, "x"), (7.6, 6, 10.8, 1.1, 5.6, 22.5, "x"), (10, 6, 6.6, 0.8, 4.2, -45, "z"), (6.2, 6, 9.4, 0.8, 4, 45, "z")]
RAMPS = {"still": ("20303a", "2b4048", "37525a", "48666c", "5c7d81"), "dim": ("173f49", "1f5a62", "27767c", "35979a", "5cc0bd"),
         "glow": ("1b8f94", "27b5b0", "3fe6d2", "74f0e0", "c4fbf2"), "bright": ("3fe6d2", "74f0e0", "a4f8ec", "d4fdf6", "ffffff")}
LIGHT = {"still": 0, "dim": 4, "glow": 10, "bright": 15}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def crystal(ramp):
    r = random.Random(23)
    c = [rgb(x) for x in ramp]
    im = Image.new("RGB", (16, 16), c[2])
    for _ in range(13):
        x, y, n = r.randrange(16), r.randrange(16), r.randint(3, 6)
        for k in range(n):
            for w, v in ((0, 0 if k > 1 else 1), (1, 1), (2, 3), (3, 4 if k == 1 else 3)):
                im.putpixel(((x + w - k // 3) % 16, (y + k) % 16), c[v])
    return im


def shell():
    """Old ivory with a violet cast, freckled, with fine dark cracks."""
    r = random.Random(5)
    tone = [rgb(x) for x in ("8d83a0", "a79db6", "beb5c9", "d3ccd9", "e6e1e6")]
    im = Image.new("RGB", (16, 16), tone[2])
    for _ in range(34):
        x, y, v = r.randrange(16), r.randrange(16), r.choice((1, 1, 3, 3, 3, 4))
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1))[:r.randint(1, 4)]:
            im.putpixel(((x + dx) % 16, (y + dy) % 16), tone[v])
    for _ in range(9):
        x, y = r.randrange(16), r.randrange(16)
        im.putpixel((x, y), rgb("5a4d78"))
        im.putpixel(((x + 1) % 16, y), rgb("75698e"))
    for path in ([(4, 0), (4, 1), (5, 2), (5, 3), (4, 4), (4, 5), (3, 6)], [(5, 3), (6, 4), (7, 4)], [(11, 9), (11, 10), (12, 11), (12, 12), (11, 13), (11, 14), (12, 15)], [(12, 11), (13, 10), (14, 10)]):
        for p in path:
            im.putpixel(p, rgb("4a3f63"))
    return im


def box(b, tex, light=0, rot=None):
    x0, y0, z0, x1, y1, z1 = b
    faces = {}
    for side, w, h, u, v in (("north", x1 - x0, y1 - y0, 16 - x1, 16 - y1), ("south", x1 - x0, y1 - y0, x0, 16 - y1), ("east", z1 - z0, y1 - y0, 16 - z1, 16 - y1),
                             ("west", z1 - z0, y1 - y0, z0, 16 - y1), ("up", x1 - x0, z1 - z0, x0, z0), ("down", x1 - x0, z1 - z0, x0, 16 - z1)):
        u, v = max(0, min(16 - w, u)), max(0, min(16 - h, v))
        faces[side] = {"uv": [round(q, 2) for q in (u, v, u + w, v + h)], "texture": tex}
        if light:
            faces[side]["neoforge_data"] = {"block_light": light, "sky_light": light, "ambient_occlusion": False}
    e = {"from": [round(q, 2) for q in (x0, y0, z0)], "to": [round(q, 2) for q in (x1, y1, z1)]}
    if light:
        e["shade"] = False
    if rot:
        e["rotation"] = rot
    e["faces"] = faces
    return e


def elements(light):
    out = []
    for x0, x1, r in SHELL:  # each slab an eight-sided ring: a tall box, a wide one, and one between that rounds the corners
        for a, b, d in ((r * 0.45, r, 0), (r, r * 0.45, 0), (r * 0.8, r * 0.8, 0.02)):
            out.append(box((x0 + d, max(0, MID - b), 8 - a, x1 - d, MID + b, 8 + a), "#shell"))
    out += [box(t, "#shell") for t in TEETH]
    x0, y0, z0, x1, y1, z1 = CORE
    out.append(box((x0, y0 + 1.6, z0, x1, y1 - 1.6, z1), "#crystal", light))
    out.append(box((x0, y0, z0 + 1.6, x1, y1, z1 - 1.6), "#crystal", light))
    for x, y, z, w, h, lean, axis in POINTS:
        rot = {"origin": [x, y, z], "axis": axis, "angle": lean} if axis else None
        out.append(box((x - w, y - 2, z - w, x + w, y + h * 0.7, z + w), "#crystal", light, rot))
        out.append(box((x - w * 0.55, y + h * 0.7, z - w * 0.55, x + w * 0.55, y + h, z + w * 0.55), "#crystal", light, rot))
    return out


def dump(path, data):
    (A / path).parent.mkdir(parents=True, exist_ok=True)
    (A / path).write_text(json.dumps(data, separators=(",", ":")) + "\n")


def main():
    shell().save(A / "textures/block/brood_heart_shell.png")
    for name, ramp in RAMPS.items():
        crystal(ramp).save(A / f"textures/block/brood_heart_{name}.png")
        dump(f"models/block/brood_heart_{name}.json", {"parent": "minecraft:block/block", "ambientocclusion": False,
             "textures": {"crystal": f"endoverhaul:block/brood_heart_{name}", "shell": "endoverhaul:block/brood_heart_shell", "particle": "endoverhaul:block/brood_heart_shell"},
             "elements": elements(LIGHT[name])})
    looks = {("none", "false"): "still", ("none", "true"): "still", ("waiting", "false"): "still", ("waiting", "true"): "dim", ("living", "false"): "glow", ("living", "true"): "bright"}
    # turned one of four ways by its place, the same for every look, so a beat never turns it
    dump("blockstates/brood_heart.json", {"variants": {f"beat={b},owner={o}": [{"model": f"endoverhaul:block/brood_heart_{m}", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]
                                                       for (o, b), m in looks.items()}})
    dump("models/item/brood_heart.json", {"parent": "endoverhaul:block/brood_heart_glow"})


if __name__ == "__main__":
    main()
