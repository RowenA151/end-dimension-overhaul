#!/usr/bin/env python3
"""Trial Core and Trial Vault redesign (2026-12-22): textures, block models and the moving parts' models.

The block models are the dark, still bodies alone: a stepped Void Slate pedestal with a cradle (the core) and a slate
strongbox with a real cavity (the vault). Everything that moves or glows is its own small model, drawn by
client/TrialCoreRenderer and client/TrialVaultRenderer (claws, crystal, lamps, doors), so its colour and pose can follow
what the block means to the player looking at it (anim/TrialPose). Glow parts are painted in greys and tinted there.

Usage: python3 scripts/trial-visuals.py [assets-dir]   (default src/main/resources/assets/endoverhaul)
Writes textures/block/trial_{core,vault,parts,glow}.png, models/block/trial_*.json and the two blockstates.
Do not hand-edit the generated files.
"""
import json
import math
import os
import sys

from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/endoverhaul")
SIZE = 128  # every sheet is SIZE x SIZE, one texel to a model pixel


def hexc(h, a=255):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)


def noise(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


# Dark to light. SLATE is Void Slate's own navy; METAL the violet iron of the Chain Post; DARK the inside of things.
RAMPS = {
    "slate": [hexc(0x171824), hexc(0x232538), hexc(0x2f3249), hexc(0x3c405c), hexc(0x4e5374), hexc(0x6a7096)],
    "metal": [hexc(0x241d33), hexc(0x382e4c), hexc(0x4d4066), hexc(0x665887), hexc(0x8676ab), hexc(0xb3a5d1)],
    "dark": [hexc(0x08080e), hexc(0x0c0c15), hexc(0x11111c), hexc(0x171725), hexc(0x1d1d2e), hexc(0x242438)],
}


def lum(v):
    v = max(0, min(255, int(v)))
    return (v, v, v, 255)


def paint(mat, w, h, face, seed):
    """One face, w x h texels, lit from above: bevelled edges, a soft fall-off down the sides, clustered noise."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            edge_t, edge_b, edge_l, edge_r = y == 0, y == h - 1, x == 0, x == w - 1
            if mat in RAMPS:
                ramp = RAMPS[mat]
                n = 0.6 * noise(x // 2, y // 2, seed) + 0.4 * noise(x, y, seed + 7)
                v = {"up": 2.6, "down": 0.6}.get(face, 2.1 - 0.9 * y / max(1, h)) + (n - 0.5) * 0.9
                if mat != "dark" and min(w, h) > 1:
                    if face == "up":
                        v += 1.1 if edge_t or edge_l or edge_b or edge_r else 0
                    elif face != "down":
                        v += 1.6 if edge_t else (0.7 if edge_l or edge_r else 0)
                        v -= 0.9 if edge_b and h > 2 else 0
                if mat == "slate" and face not in ("up", "down") and h >= 8 and y in (h // 2,) and noise(x, 0, seed + 3) > 0.2:
                    v -= 1.2  # a course line across tall slate
                c = ramp[max(0, min(len(ramp) - 1, int(round(v))))]
            elif mat == "crystal":  # facets: a bright corner fading across the face, a hard inner highlight
                d = (x + y) / max(1, w + h - 2)
                v = 250 - 95 * d + (noise(x, y, seed) - 0.5) * 30
                if (x, y) in ((1, 1), (2, 1), (1, 2)):
                    v = 255
                c = lum(v)
            elif mat == "shell":  # an End Crystal's glass: a frame with a broken inner glint
                if edge_t or edge_l or edge_b or edge_r:
                    c = lum(235 - 60 * noise(x, y, seed))
                elif x == y and x < w // 2:
                    c = lum(200)
                else:
                    continue
            elif mat == "glow":  # an additive overlay: full in the middle, a little less at the edges
                e = min(x, y, w - 1 - x, h - 1 - y)
                c = lum((190 if e == 0 and min(w, h) > 2 else 245) - 40 * noise(x, y, seed))
            elif mat == "seam":  # light in cut channels: broken strokes
                c = lum(240 if noise(x, y, seed) > 0.18 else 120)
            elif mat == "coin":
                c = lum((255 if edge_t or edge_l else 215) - 45 * noise(x, y, seed))
            else:
                raise ValueError(mat)
            img.putpixel((x, y), c)
    return img


class Sheet:
    def __init__(self, name):
        self.name, self.img = name, Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
        self.x = self.y = self.row = 0
        self.seed = sum(map(ord, name))

    def add(self, tile):
        w, h = tile.size
        if self.x + w > SIZE:
            self.x, self.y, self.row = 0, self.y + self.row + 1, 0
        if self.y + h > SIZE:
            raise SystemExit(self.name + " sheet is full")
        at = (self.x, self.y)
        self.img.paste(tile, at)
        self.x += w + 1
        self.row = max(self.row, h)
        return at


DIMS = {"up": (0, 2), "down": (0, 2), "north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1)}


def box(sheet, a, b, mat, skip=(), tint=False, rot=None, only=None, touch=()):
    """An element from a to b with every (visible) face painted for it. touch: faces flush with the block's edge (culled there)."""
    faces = {}
    for f, (i, j) in DIMS.items():
        if f in skip or (only and f not in only):
            continue
        du, dv = b[i] - a[i], b[j] - a[j]
        w, h = max(1, math.ceil(du - 1e-6)), max(1, math.ceil(dv - 1e-6))
        sheet.seed += 13
        x, y = sheet.add(paint(mat, w, h, f, sheet.seed))
        k = 16.0 / SIZE
        faces[f] = {"uv": [round(x * k, 4), round(y * k, 4), round((x + min(w, du)) * k, 4), round((y + min(h, dv)) * k, 4)], "texture": "#t"}
        if tint:
            faces[f]["tintindex"] = 0
        if f in touch:
            faces[f]["cullface"] = f
    e = {"from": list(a), "to": list(b), "faces": faces}
    if rot:
        e["rotation"] = rot
    return e


def grow(a, b, d=0.06):
    return [v - d for v in a], [v + d for v in b]


def write(path, obj):
    path = os.path.join(OUT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=1)
        f.write("\n")


def model(name, sheet, elements, particle=None):
    write("models/block/%s.json" % name, {"parent": "minecraft:block/block", "textures": {
        "t": "endoverhaul:block/" + sheet.name, "particle": particle or "endoverhaul:block/polished_void_slate"}, "elements": elements})


SIDES = ("north", "south", "east", "west")


def core():
    s, g, p = Sheet("trial_core"), Sheet("trial_glow"), Sheet("trial_parts")
    e = [box(s, (0, 0, 0), (16, 3, 16), "slate", touch=("down",) + SIDES),
         box(s, (2, 3, 2), (14, 6, 14), "slate", skip=("down",)),
         box(s, (6, 6, 6), (10, 9, 10), "dark", skip=("up", "down"))]
    for x in (0, 1):
        for z in (0, 1):
            e.append(box(s, (x * 12, 3, z * 12), (x * 12 + 4, 5, z * 12 + 4), "metal", skip=("down",)))  # corner bosses
            e.append(box(s, (4 + x * 6, 6, 4 + z * 6), (6 + x * 6, 9, 6 + z * 6), "metal", skip=("up", "down")))  # neck posts
    e.append(box(s, (2, 9, 2), (14, 11, 14), "slate"))
    e.append(box(s, (4, 11, 4), (12, 11.1, 12), "dark", only=("up",)))
    # The cradle's rim.
    e += [box(s, (2, 11, 2), (14, 12.5, 4), "metal", skip=("down",)), box(s, (2, 11, 12), (14, 12.5, 14), "metal", skip=("down",)),
          box(s, (2, 11, 4), (4, 12.5, 12), "metal", skip=("down", "north", "south")), box(s, (12, 11, 4), (14, 12.5, 12), "metal", skip=("down", "north", "south"))]
    model("trial_core", s, e)

    # Light in the pedestal: the neck's heart, the cradle's bed, and a channel cut in each side of the foot and the cradle.
    glow = []
    a, b = grow((6, 6, 6), (10, 9, 10))
    a[1], b[1] = 6, 9
    glow.append(box(g, a, b, "glow", skip=("up", "down"), tint=True))
    glow.append(box(g, (4, 11.15, 4), (12, 11.2, 12), "glow", only=("up",), tint=True))
    glow += [box(g, (3, 1, -0.06), (13, 2, 0), "seam", only=("north",), tint=True), box(g, (3, 1, 16), (13, 2, 16.06), "seam", only=("south",), tint=True),
             box(g, (-0.06, 1, 3), (0, 2, 13), "seam", only=("west",), tint=True), box(g, (16, 1, 3), (16.06, 2, 13), "seam", only=("east",), tint=True)]
    model("trial_core_glow", g, glow)

    # One claw of the cradle, standing at the north rim; the renderer turns it to a corner and leans it about its foot.
    model("trial_core_claw", p, [
        box(p, (6, 0, 6.5), (10, 3, 9.5), "metal"), box(p, (6.5, 3, 7), (9.5, 7, 9.5), "slate"),
        box(p, (6.5, 6.5, 7.5), (9.5, 9.5, 10), "metal"), box(p, (7.25, 9.5, 8.75), (8.75, 11.5, 10.75), "metal")])
    model("trial_core_claw_glow", g, [
        box(g, (7.5, 1, 6.42), (8.5, 6.5, 6.5), "seam", only=("north",), tint=True),
        box(g, (7.5, 3.5, 9.5), (8.5, 6.5, 9.58), "seam", only=("south",), tint=True),
        box(g, (7.19, 9.94, 8.69), (8.81, 11.56, 10.81), "glow", tint=True)])
    # A lamp (one wave), a mote (one share of the clock), each centred on 8, 8, 8.
    model("trial_lamp_socket", p, [box(p, (6.75, 7, 7.5), (9.25, 9, 8.5), "dark")])
    model("trial_lamp", g, [box(g, (7, 7.25, 7.3), (9, 8.75, 8.3), "glow", tint=True)])
    model("trial_mote", g, [box(g, (7.4, 7.4, 7.4), (8.6, 8.6, 8.6), "glow", tint=True)])
    model("trial_crystal", g, [box(g, (6, 6, 6), (10, 10, 10), "crystal", tint=True)])
    model("trial_crystal_shell", g, [box(g, (5, 5, 5), (11, 11, 11), "shell", tint=True)])
    return s, g, p


def vault(g, p):
    s = Sheet("trial_vault")
    e = [box(s, (0, 0, 0), (16, 2, 16), "slate", touch=("down",) + SIDES),
         box(s, (1, 2, 13), (15, 13, 15), "slate", skip=("up", "down", "north")),
         box(s, (1, 2, 2), (3, 13, 13), "slate", skip=("up", "down", "south", "east")),
         box(s, (13, 2, 2), (15, 13, 13), "slate", skip=("up", "down", "south", "west")),
         box(s, (3, 11, 2), (13, 13, 13), "slate", only=("north",)),
         # the cavity's inside
         box(s, (3, 2, 12.9), (13, 11, 13), "dark", only=("north",)), box(s, (2.9, 2, 2), (3, 11, 13), "dark", only=("east",)),
         box(s, (13, 2, 2), (13.1, 11, 13), "dark", only=("west",)), box(s, (3, 11, 2), (13, 11.1, 13), "dark", only=("down",)),
         box(s, (3, 2, 2), (13, 2.1, 13), "dark", only=("up",)),
         box(s, (4, 2, 6), (12, 4, 12), "metal", skip=("down",))]  # the shelf the loot lies on
    for x in (0, 13):
        for z in (0, 13):
            e.append(box(s, (x, 2, z), (x + 3, 13, z + 3), "metal", skip=("up", "down")))
    e += [box(s, (0, 13, 0), (16, 15, 16), "slate"), box(s, (2, 15, 2), (14, 16, 14), "metal", skip=("down",)),
          box(s, (5, 16, 5), (11, 17, 11), "slate", skip=("down",))]
    for x in (5, 10):
        for z in (5, 10):
            e.append(box(s, (x, 17, z), (x + 1, 19, z + 1), "metal", skip=("down",)))  # the lamp's four prongs
    # A raised plate on each side and the back, for the runes to sit on.
    e += [box(s, (0.4, 4, 5), (1, 11, 11), "metal", skip=("east",)), box(s, (15, 4, 5), (15.6, 11, 11), "metal", skip=("west",)),
          box(s, (5, 4, 15), (11, 11, 15.6), "metal", skip=("north",))]
    model("trial_vault", s, e)

    # Light in the box: a channel round the cap, and up the front posts.
    glow = [box(g, (3, 13.5, -0.06), (13, 14.5, 0), "seam", only=("north",), tint=True), box(g, (3, 13.5, 16), (13, 14.5, 16.06), "seam", only=("south",), tint=True),
            box(g, (-0.06, 13.5, 3), (0, 14.5, 13), "seam", only=("west",), tint=True), box(g, (16, 13.5, 3), (16.06, 14.5, 13), "seam", only=("east",), tint=True),
            box(g, (1, 4, -0.06), (2, 11, 0), "seam", only=("north",), tint=True), box(g, (14, 4, -0.06), (15, 11, 0), "seam", only=("north",), tint=True)]
    # The runes: a stroke with two arms, on each plate.
    for a, b in (((7.5, 5), (8.5, 10)), ((6, 8), (7.5, 9)), ((8.5, 6), (10, 7))):
        glow += [box(g, (0.34, a[1], a[0]), (0.4, b[1], b[0]), "seam", only=("west",), tint=True),
                 box(g, (15.6, a[1], a[0]), (15.66, b[1], b[0]), "seam", only=("east",), tint=True),
                 box(g, (a[0], a[1], 15.6), (b[0], b[1], 15.66), "seam", only=("south",), tint=True)]
    model("trial_vault_glow", g, glow)
    model("trial_vault_inside", g, [box(g, (3, 2, 12.8), (13, 11, 12.85), "glow", only=("north",), tint=True), box(g, (3.05, 2, 2), (3.1, 11, 13), "glow", only=("east",), tint=True),
                                    box(g, (12.9, 2, 2), (12.95, 11, 13), "glow", only=("west",), tint=True), box(g, (3, 10.9, 2), (13, 10.95, 13), "glow", only=("down",), tint=True),
                                    box(g, (4, 4.05, 6), (12, 4.1, 12), "glow", only=("up",), tint=True)])
    # The left leaf (its hinge on x = 0, z = 0 of the model) and the right one, each with half the lock.
    def leaf(m):
        def f(a, b):
            return ((5 - b[0], a[1], a[2]), (5 - a[0], b[1], b[2])) if m else (a, b)
        body = [box(p, *f((0, 2, 0), (5, 11, 1.5)), "slate"),
                box(p, *f((0, 3, -0.6), (4, 4, 0)), "metal"), box(p, *f((0, 9, -0.6), (4, 10, 0)), "metal"),  # hinge straps
                box(p, *f((3, 5, -1), (5, 8, 0)), "metal")]
        lock = [box(g, *f((4, 5.5, -1.06), (5, 7.5, -1)), "glow", only=("north",), tint=True)]
        return body, lock
    for m, n in ((False, "left"), (True, "right")):
        body, lock = leaf(m)
        model("trial_vault_door_" + n, p, body)
        model("trial_vault_lock_" + n, g, lock)
    # The spoils: a low heap of star-gold bars on the shelf.
    model("trial_vault_loot", g, [box(g, (4.5, 4, 8), (8, 5.2, 10), "coin", tint=True), box(g, (8.6, 4, 7.4), (11.6, 5.2, 9.4), "coin", tint=True),
                                  box(g, (6.6, 5.2, 8.2), (9.8, 6.4, 10.2), "coin", tint=True), box(g, (5, 4, 10.4), (11, 5.2, 11.9), "coin", tint=True)])
    return s


sc, sg, sp = core()
sv = vault(sg, sp)
if sg.y + sg.row >= SIZE - 2:
    raise SystemExit("no room for the plain white corner")
sg.img.paste((255, 255, 255, 255), (SIZE - 2, SIZE - 2, SIZE, SIZE))  # the light shafts' texel (client/TrialModels.Light)
for sh in (sc, sg, sp, sv):
    sh.img.save(os.path.join(OUT, "textures/block", sh.name + ".png"))
write("blockstates/trial_core.json", {"variants": {"": {"model": "endoverhaul:block/trial_core"}}})
write("blockstates/trial_vault.json", {"variants": {
    "facing=" + f: dict({"model": "endoverhaul:block/trial_vault"}, **({"y": y} if y else {})) for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
