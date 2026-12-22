#!/usr/bin/env python3
"""The Hollow's back and joints, added to its hand-made Blockbench model (geo/hollow.geo.json) and its texture:

  - a spine down the outside of its back plates, each vertebra with its own spur, its cord still faintly lit between them;
  - two shoulder blades lying loose and crooked over the plates, and what is left of its lower ribs;
  - two rags of its old mantle, hanging from its shoulders in bones of their own (shroud_left in two links,
    shroud_right), pleats and a torn hem on the tabard behind, vertebrae up its neck and a seam up the back of its skull;
  - a jaw line, a brow and a hollow under each cheek, small enough to leave its mask as it was.

Safe to run again: everything it adds is painted from texture row 102 down (free in the original), and it takes out what
it added before it starts. Nothing else on the sheet moves. `dress` and Sheet are shared with peeled_touchup.py.
Run hollow_anims.py after it (the clips move the shroud), and scripts/etf-pack.py when its colours change.

Usage: python3 scripts/models/hollow_touchup.py
"""
import json
import math
import os

from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul")
FACES = ("north", "east", "south", "west", "up", "down")
# tones: top, upper edge, side, lower edge, underside
PLATE = ((122, 112, 130), (100, 90, 110), (80, 71, 90), (60, 53, 70), (42, 37, 52))
BONE = ((204, 194, 172), (184, 173, 152), (156, 145, 128), (118, 108, 98), (82, 74, 72))
FLESH = ((70, 78, 82), (60, 67, 71), (50, 56, 60), (40, 45, 49), (30, 34, 38))
CORD = ((168, 214, 206),) * 2 + ((146, 194, 187),) * 2 + ((120, 168, 162),)
CLOTH = ((146, 134, 152), (126, 115, 134), (104, 94, 114), (78, 69, 88), (52, 46, 62))
BLADE = ((176, 164, 164), (154, 142, 146), (128, 117, 126), (96, 87, 98), (62, 55, 68))


class Sheet:
    """New cubes with their own patch of texture, packed from `row` down."""

    def __init__(self, img, row, bg=(0, 0, 0, 0)):
        self.img, self.px, self.y, self.n, self.todo = img, img.load(), row, 0, []
        for y in range(row, img.height):
            for x in range(img.width):
                self.px[x, y] = bg

    def cube(self, centre, size, tones, rot=None, pivot=None, skip=(), torn=0, alpha=255):
        """tones run from the top edge to the bottom one; torn: ragged texels cut out of the bottom of the side faces
        (0 none), with pleats down the cloth; skip: faces that lie against the body; rot turns it about `pivot` (its middle)."""
        w, h, d = (max(1, math.ceil(s - 1e-6)) for s in size)
        self.n += 1
        uv = {}
        for face, fw, fh in (("north", w, h), ("east", d, h), ("south", w, h), ("west", d, h), ("up", w, d), ("down", w, d)):
            if face in skip or torn and face == "down":
                continue
            patch = {}
            for j in range(fh):
                for i in range(fw):
                    k = 0 if face == "up" else 4 if face == "down" else 2 if fh == 1 else min(3.0, 1 + 2.2 * j / (fh - 1))
                    if face not in ("up", "down") and fw > 2:
                        k += .5 if i in (0, fw - 1) else 0
                    if torn and face in ("north", "south"):
                        k += (0, .7, -.45, .35, .8, -.3)[(i + self.n) % 6]
                    k = max(0.0, min(4.0, k))
                    a, b = tones[int(k)], tones[min(4, int(k) + 1)]
                    c = tuple(round(p + (q - p) * (k - int(k))) for p, q in zip(a, b))
                    gone = torn and face in ("north", "south") and j >= fh - (0, torn, 1, torn - 1, 0, torn)[(i * 5 + self.n) % 6]
                    patch[i, j] = (0, 0, 0, 0) if gone else (*c, alpha)
            uv[face] = {"uv": [0, 0], "uv_size": [fw, fh]}
            self.todo.append((uv[face], patch))
        out = {"origin": [round(c - s / 2, 3) for c, s in zip(centre, size)], "size": list(size), "uv": uv}
        if rot:
            out["pivot"], out["rotation"] = list(pivot or centre), list(rot)
        return out

    def pack(self):
        """Gives every face its place, tallest first, and paints it."""
        x, h = 0, 0
        for face, patch in sorted(self.todo, key=lambda f: -f[0]["uv_size"][1]):
            fw, fh = face["uv_size"]
            if x + fw > self.img.width:
                x, self.y, h = 0, self.y + h, 0
            assert self.y + fh <= self.img.height, "out of texture"
            face["uv"], h = [x, self.y], max(h, fh)
            for (i, j), c in patch.items():
                self.px[x + i, self.y + j] = c
            x += fw
        self.y += h


def dress(model, row, build, bg=(0, 0, 0, 0), own=()):
    """Takes out what an earlier run added (every cube painted from `row` down, and the bones `own`), then has
    build(add, bone, sheet) add its cubes: add(bone, ...Sheet.cube arguments), bone(name, parent, pivot, rotation)."""
    geo, tex = "%s/geo/%s.geo.json" % (ASSETS, model), "%s/textures/entity/%s.png" % (ASSETS, model)
    with open(geo) as f:
        data = json.load(f)
    bones = data["minecraft:geometry"][0]["bones"]

    def added(c):
        uv = c["uv"]
        return (uv[1] if isinstance(uv, list) else min(f["uv"][1] for f in uv.values())) >= row
    bones[:] = [b for b in bones if b["name"] not in own]
    for b in bones:
        if "cubes" in b:
            b["cubes"] = [c for c in b["cubes"] if not added(c)]
            if not b["cubes"]:
                del b["cubes"]
    before = sum(len(b.get("cubes", [])) for b in bones)
    by = {b["name"]: b for b in bones}
    sheet = Sheet(Image.open(tex).convert("RGBA"), row, bg)

    def bone(name, parent, pivot, rotation=None):
        assert name in own
        by[name] = {"name": name, "parent": parent, "pivot": list(pivot)}
        if rotation:
            by[name]["rotation"] = list(rotation)
        bones.append(by[name])

    def add(name, *a, **k):
        by[name].setdefault("cubes", []).append(sheet.cube(*a, **k))

    build(add, bone, sheet)
    sheet.pack()
    with open(geo, "w") as f:
        json.dump(data, f, indent="\t")
        f.write("\n")
    sheet.img.save(tex)
    print("%s: %d cubes (%d before), %d bones, texture used to row %d" % (model, before + sheet.n, before, len(bones), sheet.y))


IN = ("north",)  # the face against its back


def build(add, bone, sheet):
    # The spine: big at the shoulders, smaller and further apart to the waist, none quite in line with the next.
    for i, (y, x, w) in enumerate(((42.4, 0, 1.7), (40.6, .12, 1.9), (38.8, -.1, 1.9), (37.0, .08, 1.8), (35.2, -.14, 1.7), (33.4, .05, 1.6))):
        b = "chest"
        add(b, (x, y, 3.45), (w, 1.1, .7), BONE, skip=IN)
        add(b, (x, y - .15, 4.0), (.7, .9, 1.0), BONE, rot=(-24, 0, 0), pivot=(x, y, 3.6), skip=IN)
    add("chest", (0, 37.9, 3.25), (.6, 9.4, .5), CORD, skip=IN)
    for y, x in ((30.9, .1), (29.4, -.1)):
        add("torso", (x, y, 1.95), (1.6, 1.0, .7), BONE, skip=IN)
        add("torso", (x, y - .1, 2.5), (.6, .8, .7), BONE, rot=(-20, 0, 0), skip=IN)
    # Shoulder blades, loose under the skin: a plate, its lower point, its ridge. The left one has slipped.
    for s, dy, tilt in ((1, 0, 0), (-1, .7, 5)):
        piv, rot = (s * 2.9, 40.2 + dy, 3.4), (4, s * 13, s * (-13 - tilt))
        add("chest", (s * 2.9, 40.2 + dy, 3.5), (3.0, 3.4, .6), BLADE, rot=rot, pivot=piv, skip=IN)
        add("chest", (s * 2.6, 37.9 + dy, 3.5), (1.7, 1.6, .55), BLADE, rot=rot, pivot=piv, skip=IN)
        add("chest", (s * 3.1, 41.1 + dy, 3.95), (3.5, .8, .5), BONE, rot=(4, s * 13, s * (-4 - tilt)), pivot=piv, skip=IN)
    # Its lower ribs, broken off short round the sides.
    for y, l, z in ((36.0, 2.4, 3.4), (34.5, 2.1, 3.4)):
        for s in (1, -1):
            n = l * (.7 if s < 0 and y < 35 else 1)
            add("chest", (s * (1.05 + n / 2), y, z), (n, .75, .45), BLADE, rot=(0, 0, s * -11), pivot=(s * 1.05, y, z), skip=IN)
    # Neck and skull from behind: three vertebrae, a seam up the skull between two plates.
    for y in (44.6, 46.1, 47.6):
        add("neck", (0, y, 1.4), (1.3, .8, .7), BONE, skip=IN)
    add("head", (0, 53.6, 2.0), (.6, 7.4, .3), CORD, skip=IN)
    for s in (1, -1):
        add("head", (s * 1.4, 54.8, 2.1), (1.9, 5.6, .5), FLESH, rot=(0, s * 7, 0), skip=IN)
        add("head", (s * 1.25, 50.6, 2.0), (1.5, 2.2, .45), FLESH, rot=(0, s * 7, s * 6), skip=IN)
    add("head", (0, 49.6, 2.15), (2.2, .8, .7), BONE, skip=IN)
    # its face: a brow over the mask's slots, a cheek plate and a notch of jaw each side
    for s in (1, -1):
        add("head", (s * 2.35, 52.4, -3.3), (.5, 3.2, .9), BONE, rot=(0, 0, s * 4))
        add("head", (s * 1.75, 48.7, -2.9), (.7, 1.0, 1.5), BONE, rot=(0, s * -10, 0))
    # The rags of its mantle: a long one from the left shoulder, a short one from the right.
    bone("shroud_left", "chest", (5.0, 42.6, 2.9), (4, 0, -5))
    add("shroud_left", (5.0, 42.9, 2.4), (3.2, .7, 1.7), CLOTH)
    add("shroud_left", (5.0, 39.6, 3.1), (2.8, 6.4, .4), CLOTH, torn=0)
    bone("shroud_left_tip", "shroud_left", (5.0, 36.5, 3.1), (-3, 0, 2))
    add("shroud_left_tip", (5.1, 33.6, 3.15), (2.3, 6.0, .35), CLOTH, torn=3)
    bone("shroud_right", "chest", (-5.2, 42.6, 2.9), (6, 0, 6))
    add("shroud_right", (-5.2, 42.9, 2.4), (2.6, .6, 1.7), CLOTH)
    add("shroud_right", (-5.2, 40.4, 3.1), (2.0, 4.8, .4), CLOTH, torn=2)
    # Tabard: folds down the cloth and a hem in tatters.
    for x, w, y, h in ((-2.1, .9, 21.2, 9.6), (.5, .7, 21.8, 8.4), (2.4, .6, 20.6, 10.4)):
        add("tabard_back", (x, y, 3.15), (w, h, .35), CLOTH, skip=IN)
    add("tabard_back", (-1.9, 12.3, 2.95), (1.4, 2.6, .4), CLOTH, torn=1)
    add("tabard_back", (1.2, 11.9, 2.9), (1.0, 3.4, .4), CLOTH, torn=1)
    add("tabard_back", (0, 26.9, 2.75), (3.4, 1.4, .9), PLATE, skip=IN)


if __name__ == "__main__":
    dress("hollow", 102, build, own=("shroud_left", "shroud_left_tip", "shroud_right"))
