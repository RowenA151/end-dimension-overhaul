#!/usr/bin/env python3
"""The Overfull End Brewer (Rowen's pick, 2026-12-22): today's Brewer (tiered bulb, stone pegs, vine and knots, lidded head)
stretched to its limit, cheeks puffed, one hand on the cork and one on its belly. Writes geo/overfull.geo.json, its skin and
its glow (eyes, glints and the cracks in its glass, which flare as it swells).

Every box is on the 1/16 grid with one texel a pixel; paint is a function of the texel's place on the body, so vine, light
and cracks run on across boxes. Glass and liquid texels inside a neighbouring box are left out, so a bulb made of several
boxes reads as one hollow bulb. The liquid is painted pale and tinted in the game (client/EndBrewerRenderer: bones named
liquid...). Boxes are laid out facing -z with +x to its own left as geo files have it once mirrored (see `write`).

Usage: python3 scripts/models/overfull.py, then overfull_anims.py
"""
import json
import math
import os

from PIL import Image

import flicker

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul")
RAMPS = {
    "chorus": "24152e 392245 53335f 70497d 9169a0 b48fbf d6b8da",
    "stone": "5f5a36 837c4c a8a16a c6bf86 dcd7a0 eeebbd fbf9da",
    "cork": "453522 63502f 856f45 a68e5c c2ac77 d9c897 ece0b8",
}
RAMPS = {k: [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in v.split()] for k, v in RAMPS.items()}
# a box's sides, in the order they are painted: +x -x +y -y +z -z, and what geo calls them once x is mirrored
NORMALS = [(1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)]
GEO_SIDES = ["west", "east", "up", "down", "south", "north"]
XP, XM, UP, DOWN, BACK, FRONT = range(6)


def hashed(*vals):
    n = 0
    for v in vals:
        n = (n * 374761393 + int(math.floor(v)) * 668265263 + 1013904223) & 0xFFFFFFFF
        n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535


def noise(p, s):
    """Blocky value noise at a place on the body, -0.5 to 0.5."""
    return hashed(p[0] / s + 99, p[1] / s + 37, p[2] / s + 71) - 0.5


def ramp(material, v):
    r = RAMPS[material]
    return r[max(0, min(6, int(round(v))))] + (255,)


bones, boxes = [], []


def bone(name, pivot, turn=(0, 0, 0), parent="root"):
    bones.append(dict(name=name, parent=parent, pivot=pivot, turn=turn))
    return name


def box(b, middle, size, material, paint=None, hollow=None):
    """A box standing on `middle` (x, floor, z). `hollow`: boxes of the same group leave out the texels inside each other."""
    (x, y, z), (w, h, d) = middle, size
    boxes.append(dict(bone=b, lo=(x - w / 2, y, z - d / 2), hi=(x + w / 2, y + h, z + d / 2), material=material, paint=paint, hollow=hollow))


def plain(e, p, n, i, j, w, h):
    """The usual shading: light above, dark below, a lit top edge."""
    k = (p[1] - e["lo"][1]) / max(1, e["hi"][1] - e["lo"][1])
    if e["material"] == "liquid":
        if n == UP:
            v = 250 if noise(p, 1) > 0.3 else 228
        else:
            v = 150 + 70 * k + noise(p, 2) * 14 + noise(p, 1) * 8
            if j == 0 and k > 0.5:
                v = 246
            if hashed(p[0] * 3, p[1] * 3, p[2] * 3) > 0.965:
                v = 250
        v = int(min(255, v))
        return v, v, v, 236
    v = 3.1 + {UP: 1.1, DOWN: -1.6}.get(n, 0) + (k - 0.5) * 1.5 + noise(p, 2) * 1.1 + noise(p, 1) * 0.7
    if n not in (UP, DOWN):
        v += 0.9 if j == 0 else 0
        v -= 0.9 if j == h - 1 and h > 1 else 0
        v -= 0.4 if i == w - 1 and w > 2 else 0
    elif n == UP and (i in (0, w - 1) or j in (0, h - 1)) and min(w, h) > 2:
        v += 0.5
    return ramp(e["material"], v)


# ---------------------------------------------------------------- paints: (place, side, i, j, w, h) -> colour, or None for the plain one
def stone(p, n, i, j, w, h):
    if n == UP:  # calmer tops, so the feet don't glare
        return ramp("stone", 4 + noise(p, 1) * 1.2 + (0.6 if i in (0, w - 1) or j in (0, h - 1) else 0))


def twist(p, n, i, j, w, h):
    """A vine wound from strands."""
    along = p[0] if n in (BACK, FRONT) else p[2] if n in (XP, XM) else p[0] + p[2]
    strand = int(math.floor(along) + math.floor(p[1])) % 4
    return ramp("chorus", [1.6, 3.2, 4.6, 3.4][strand] + noise(p, 1) * 0.8 + (0.7 if n == UP else -1 if n == DOWN else 0))


def knot(p, n, i, j, w, h):
    return ramp("chorus", 4.3 + noise(p, 1) * 1.4 + (1 if n == UP else -1.6 if n == DOWN else 0) - (1 if j == h - 1 and n > DOWN else 0))


def cheek(p, n, i, j, w, h):
    return ramp("chorus", 4.4 + noise(p, 1) + (1.2 if n == UP or j == 0 else 0) - (1.6 if n == DOWN or j == h - 1 else 0)
                + (1.2 if n == FRONT and i == 1 and j == 1 else 0))


# (side, across, up) on the bulb
CRACKS = {(5, -7, 15), (5, -6, 15), (5, -6, 16), (5, -5, 17), (5, -6, 14), (5, -5, 13), (5, -5, 14), (5, -4, 13), (5, 5, 9), (5, 4, 10), (5, 4, 11),
          (5, 6, 8), (5, 5, 10), (0, 3, 15), (0, 4, 16), (0, 4, 15), (0, 5, 17), (0, 3, 14), (4, 2, 15), (4, 3, 16), (4, 1, 14), (4, 2, 14)}
CRACK, SHINE = (248, 253, 255, 235), (255, 255, 255, 225)


def glass(p, n, i, j, w, h):
    x, y, z = (math.floor(v) for v in p)
    if (n, x if n in (BACK, FRONT) else z, y) in CRACKS:
        return CRACK
    if n == FRONT and h == 5 and (x in (5, 6) and 15 <= y <= 17 or x == 4 and y == 17 or x == -7 and y in (14, 15)):
        return SHINE
    if n == FRONT and h == 4 and x == 5 and y in (9, 10):
        return 255, 255, 255, 180
    if n == XM and h == 5 and z in (3, 4) and y in (16, 17):
        return 255, 255, 255, 170
    if n == UP:
        return (232, 245, 252, 150) if min(i, j, w - 1 - i, h - 1 - j) == 0 else (190, 215, 232, 46)
    if n == DOWN:
        return 120, 146, 172, 60
    return (236, 248, 253, 150) if j == 0 else (170, 202, 222, 34)


BUBBLES = [(-6, 9, 2), (4, 15, 2), (-2, 16, 1), (6, 10, 1), (-5, 14, 1), (1, 8, 1), (7, 17, 1), (-8, 16, 1)]


def brew(p, n, i, j, w, h):
    """Deep at the bottom, bright at the top, with bubbles in it."""
    if n == UP:
        v = 250 if min(i, j, w - 1 - i, h - 1 - j) < 1 or noise(p, 1) > 0.36 else 226
    else:
        v = 112 + (p[1] - 6) * 7.5 + noise(p, 2) * 14
        a, y = math.floor(p[0] if n in (BACK, FRONT) else p[2]), math.floor(p[1])
        for bx, by, r in BUBBLES:
            if r == 2 and 0 <= a - bx < 3 and 0 <= y - by < 3:
                v = 250 if (a - bx, y - by) in ((0, 2), (1, 2)) else v if (a - bx, y - by) == (1, 1) else v + 52
            if r == 1 and (a, y) == (bx, by):
                v = 250
        if y == 18:
            v = 252
    v = int(max(0, min(255, v)))
    return v, v, v, 240


INK = {"E": (224, 121, 250, 255), "k": (20, 11, 27, 255), "v": (150, 60, 190, 255), "w": (255, 240, 255, 255)}


def drawn(rows):
    """A picture on the front, from its top left; "." leaves what is under it."""
    def paint(p, n, i, j, w, h):
        if n == FRONT and rows[j][i] != ".":
            return INK[rows[j][i]]
    return paint


FACE = drawn(["............",
              ".kkk....kkk.",
              "...kk..kk...",
              ".kkkk..kkkk.",
              ".kkkk..kkkk.",
              ".kvvv..vvvk.",
              "............",
              ".....kk....."])

# ---------------------------------------------------------------- the body
for side, pivot, yaw in (("leg_l", (-4.5, 5, -4), 24), ("leg_r", (4.5, 5, -4), -24), ("leg_b", (0, 5, 5.5), 180)):
    x, y, z = pivot
    bone(side, pivot)
    foot = bone(side + "_foot", pivot, (0, yaw, 0), side)  # turned outward in a bone of its own, so the leg swings square
    box(foot, (x, 4, z), (4, 2, 4), "cork")
    box(foot, (x, 2, z), (2, 2, 2), "stone", stone)
    box(foot, (x, 0, z - 0.5), (4, 2, 5), "stone", stone)
    for s in (1, -1):
        box(foot, (x + s * 1.5, 0, z - 4), (2, 1, 2), "stone", stone)

bone("body", (0, 5, 0))
box("body", (0, 5, 0), (12, 1, 12), "stone", stone)
for s in (1, -1):
    box("body", (0, 12, s * 8.5), (16, 2, 2), "chorus", twist)
    box("body", (s * 8.5, 12, 0), (2, 2, 16), "chorus", twist)
    for z in (1, -1):
        box("body", (s * 8.2, 11.5, z * 8.2), (3, 3, 3), "chorus", knot)
box("body", (0, 11, -10), (4, 4, 2), "chorus", knot)
for s in (1, -1):
    tie = bone("tie_l" if s < 0 else "tie_r", (s, 11, -10.5), (0, 0, s * 24), "body")
    box(tie, (s, 7, -10.3 - s * 0.05), (2, 5, 1), "chorus", twist)
box("body", (0, 21, 0), (12, 1, 12), "stone", stone)
box("body", (0, 22, 0), (9, 1, 9), "chorus", twist)


def tier(b, y, w, h, material, paint):
    """A tier of the bulb, its corners stepped in, twice where it is widest."""
    for a, c in ((0, 3), (1, 1), (3, 0)) if w > 16 else ((0, 2), (2, 0)):
        box(b, (0, y, 0), (w - 2 * a, h, w - 2 * c), material, paint, material)


bone("liquid", (0, 7, 0), parent="body")
for y, w, h in ((7, 12, 1), (8, 16, 4), (12, 14, 2), (14, 18, 5)):
    tier("liquid", y, w, h, "liquid", brew)
bone("liquid_neck", (0, 22, 0), parent="body")  # what has run over
for x, z, w, h, d in ((-3, -6.5, 2, 3, 1), (4, -6.5, 1, 2, 1), (6.5, 2, 1, 3, 2)):
    box("liquid_neck", (x, 22 - h, z), (w, h, d), "liquid")

bone("head", (0, 23, 0), (3, 0, -4), "body")
box("head", (0, 23, 0), (12, 8, 10), "chorus", FACE)
for s in (1, -1):
    box("head", (s * 4.5, 23, -4), (4, 3, 4), "chorus", cheek)
    eye = bone("eye_left" if s < 0 else "eye_right", (s * 3, 26.5, -5), parent="head")
    box(eye, (s * 3, 25, -4.55), (2, 3, 1), "chorus", drawn(["wE", "EE", "vv"] if s > 0 else ["Ew", "EE", "vv"]))
box("head", (0, 31, 0), (10, 1, 8), "chorus")
box("head", (0, 32, 0), (7, 1, 7), "stone", stone)
bone("liquid_head", (0, 33, 0), parent="head")
box("liquid_head", (0, 33, 0), (5, 1, 5), "liquid")
for x, z, w, h, d in ((2, -4, 2, 2, 1), (-3.5, -4, 1, 1, 1), (-4, 1, 1, 2, 2)):
    box("liquid_head", (x, 33 - h, z), (w, h, d), "liquid")
bone("cork", (0, 34, 0), (-4, 12, 9), "head")
box("cork", (0, 33.5, 0), (5, 4, 5), "cork")

arm = bone("arm_up", (9, 18, 0), (0, 0, -24), "body")
box(arm, (9, 18, 0), (3, 10, 3), "chorus", knot)
box(arm, (9, 16.5, 0), (4, 3, 4), "chorus")
fore = bone("fore_up", (9, 28, 0), (0, 0, 80), arm)
box(fore, (9, 27, 0), (2, 13, 2), "chorus", knot)
hand = bone("hand_up", (9, 39, 0), (0, 0, -56), fore)
box(hand, (7, 39, 0), (6, 2, 5), "stone", stone)
arm = bone("arm_down", (-9.5, 18, -1), (48, 0, -14), "body")
box(arm, (-9.5, 9, -1), (3, 9, 3), "chorus", knot)
box(arm, (-9.5, 16.5, -1), (4, 3, 4), "chorus")
elbow = bone("elbow", (-9.5, 9.5, -1), (-48, 0, 0), arm)
fore = bone("fore_down", (-9.5, 9.5, -1), (22, -62, 0), elbow)
box(fore, (-9.5, 8.5, -3), (2, 2, 7), "chorus", knot)
box(fore, (-9.5, 8, -7.5), (4, 3, 3), "stone", stone)

bone("glass", (0, 6, 0), parent="body")  # last: what is behind it is drawn first
for y, w, h in ((6, 14, 2), (8, 18, 4), (12, 16, 2), (14, 20, 5), (19, 16, 2)):
    tier("glass", y, w, h, "glass", glass)

# ---------------------------------------------------------------- baked
GLOW = {INK["w"]: (226, 206, 255), INK["E"]: (150, 74, 176), INK["v"]: (70, 24, 92), SHINE: (66, 92, 96), CRACK: (70, 104, 108)}


def bake(width=256):
    skin = Image.new("RGBA", (width, 512))
    glow = Image.new("RGB", (width, 512))
    px, gx = skin.load(), glow.load()
    cx = cy = row = 0
    for e in boxes:
        lo, hi = e["lo"], e["hi"]
        w, h, d = (round(hi[k] - lo[k]) for k in range(3))
        mates = [q for q in boxes if e["hollow"] and q["hollow"] == e["hollow"] and q is not e]
        e["uv"] = {}
        for n, (fw, fh) in enumerate([(d, h), (d, h), (w, d), (w, d), (w, h), (w, h)]):
            if cx + fw > width:
                cx, cy, row = 0, cy + row, 0
            seen = False
            for j in range(fh):
                for i in range(fw):
                    a, b = i + 0.5, j + 0.5
                    p = [(hi[0], hi[1] - b, hi[2] - a), (lo[0], hi[1] - b, lo[2] + a), (lo[0] + a, hi[1], lo[2] + b),
                         (lo[0] + a, lo[1], hi[2] - b), (lo[0] + a, hi[1] - b, hi[2]), (hi[0] - a, hi[1] - b, lo[2])][n]
                    out = [p[k] + NORMALS[n][k] * 0.02 for k in range(3)]
                    if any(all(q["lo"][k] - 1e-6 < out[k] < q["hi"][k] + 1e-6 for k in range(3)) for q in mates):
                        continue
                    c = (e["paint"](p, n, i, j, fw, fh) if e["paint"] else None) or plain(e, p, n, i, j, fw, fh)
                    px[cx + i, cy + j] = c
                    gx[cx + i, cy + j] = GLOW.get(c, (0, 0, 0)) if e["bone"][:3] in ("gla", "eye") else (0, 0, 0)
                    seen = True
            if seen:
                e["uv"][GEO_SIDES[n]] = {"uv": [cx, cy], "uv_size": [fw, fh]}
            cx, row = cx + fw, max(row, fh)
    height = 64
    while height < cy + row:
        height *= 2
    return skin.crop((0, 0, width, height)), glow.crop((0, 0, width, height))


def tidy(v):
    return round(v, 4) + 0.0


def write():
    skin, glow = bake()
    out = [{"name": "root", "pivot": [0, 0, 0]}]
    for b in bones:
        (x, y, z), (rx, ry, rz) = b["pivot"], b["turn"]
        g = {"name": b["name"], "parent": b["parent"], "pivot": [tidy(-x), y, z]}
        if any(b["turn"]):
            g["rotation"] = [tidy(-rx), tidy(-ry), rz]
        cubes = [{"origin": [tidy(-e["hi"][0]), tidy(e["lo"][1]), tidy(e["lo"][2])], "size": [tidy(e["hi"][k] - e["lo"][k]) for k in range(3)], "uv": e["uv"]}
                 for e in boxes if e["bone"] == b["name"]]
        if cubes:
            g["cubes"] = cubes
        out.append(g)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.overfull", "texture_width": skin.width, "texture_height": skin.height,
                        "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1.25, 0]},
        "bones": out}]}
    flicker.settle(geo)
    with open(f"{ASSETS}/geo/overfull.geo.json", "w") as f:
        json.dump(geo, f, separators=(",", ":"))
        f.write("\n")
    skin.save(f"{ASSETS}/textures/entity/overfull.png")
    glow.save(f"{ASSETS}/textures/entity/glow/overfull.png")
    print(len(boxes), "boxes,", len(out), "bones,", skin.size)


if __name__ == "__main__":
    write()
