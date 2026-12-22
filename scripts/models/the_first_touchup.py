#!/usr/bin/env python3
"""The First's back, which was plain: a spine down it, from the nape to the hips, in bones of their own that ride on the
body's (spine_head, spine_neck, spine_chest, spine_torso, spine_robe; nothing animates them).

  - broad plum vertebrae down the back plates, each with a lit upper edge, largest between the shoulders;
  - the light between them: a cyan slit in each gap, as on the front of the chest;
  - two low shoulder blades and, under them, a pair of short ribs;
  - small neck bones, and two bone ridges down the back of the head from the crest;
  - folds and a hem on the back tabard.

Every role's texture gets the same pieces painted in that role's own plum, bone and light (read off its own back plate,
mask and chest gem). They lie under the Mourner's shroud and inside the Gatherer's basket, and leave the Wayfinder's
scarf and the Mender's strap clear.

Only free space above row 104 is used (first_roles.py owns the rows below). Safe to run again: the spine_* bones are
taken out first and painted on the same free texels.

Usage: python3 scripts/models/the_first_touchup.py   (before or after first_roles.py)
"""
import json
import math
import os

from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul")
GEO, TEX = ASSETS + "/geo/the_first.geo.json", ASSETS + "/textures/entity/the_first%s.png"
SKINS = ["", "_wellkeeper", "_mender", "_gatherer", "_wayfinder", "_mourner", "_elder"]
ROWS = 104
# where each material is read from: a patch (u, v, w, h) that only shows that material
FROM = {"plum": (9, 51, 6, 5), "bone": (49, 31, 5, 6), "light": (116, 73, 2, 3), "dark": (7, 32, 4, 6)}


def box(centre, size, mat, rot=None):
    return centre, size, mat, rot


def spine():
    out = {"spine_chest": ("chest", [0, 38, 3.1], []), "spine_torso": ("torso", [0, 32, 1.7], []),
           "spine_robe": ("tabard_back", [0, 27, 2.7], []), "spine_neck": ("neck", [0, 44, 1.2], []), "spine_head": ("head", [0, 52, 2.2], [])}
    chest = out["spine_chest"][2]
    # vertebrae: (height, width, how tall, how far they stand out of the plate, the plate's own face)
    for y, w, h, d, face in ((41.0, 1.7, 1.1, .42, 3.1), (39.3, 2.1, 1.3, .55, 3.1), (37.4, 1.9, 1.2, .5, 3.1), (35.0, 1.6, 1.1, .38, 3.2), (33.4, 1.4, 1.0, .34, 3.2), (31.9, 1.1, .8, .28, 3.2)):
        chest.append(box((0, y, face + d / 2 - .1), (w, h, d + .2), "plum"))
        chest.append(box((0, y + .05, face + d - .02), (w * .36, h * .62, .16), "bone"))
    chest.append(box((0, 36.6, 3.14), (.5, 9.6, .2), "light"))
    for s in (1, -1):
        # shoulder blades: a tall low plate, leaning, and a shorter one on its outer edge
        chest.append(box((2.45 * s, 39.2, 3.13), (1.9, 3.7, .24), "plum", [0, 0, 9 * s]))
        chest.append(box((2.95 * s, 38.0, 3.19), (.7, 3.2, .26), "plum", [0, 0, 16 * s]))
        chest.append(box((1.95 * s, 34.6, 3.22), (1.7, .6, .22), "plum", [0, 0, -14 * s]))
        chest.append(box((1.7 * s, 33.1, 3.22), (1.4, .55, .22), "plum", [0, 0, -14 * s]))
    torso = out["spine_torso"][2]
    torso.append(box((0, 30.6, 1.72), (.45, 3.4, .2), "light"))
    for y, w in ((31.4, 1.5), (30.1, 1.3)):
        torso.append(box((0, y, 1.92), (w, .85, .55), "plum"))
    for y, w in ((45.9, 1.0), (44.7, 1.2), (43.5, 1.4)):
        out["spine_neck"][2].append(box((0, y, 1.4), (w, .7, .55), "plum"))
    # the back tabard hangs in folds, with a hem
    for x, y, w, h in ((-1.75, 21.9, .8, 9.6), (.15, 21.4, .6, 8.6), (1.95, 21.9, .7, 9.6)):
        out["spine_robe"][2].append(box((x, y, 2.74), (w, h, .22), "plum"))
    out["spine_robe"][2].append(box((0, 16.35, 2.72), (6.2, .6, .3), "plum"))
    head = out["spine_head"][2]
    head.append(box((0, 53.3, 2.32), (1.1, 3.6, .36), "bone"))
    head.append(box((0, 49.2, 2.28), (.7, 2.4, .3), "bone"))
    for s in (1, -1):
        head.append(box((1.7 * s, 53.6, 2.27), (.6, 2.8, .26), "bone", [0, 0, -7 * s]))
    return out


def texels(size):
    return [max(1, math.ceil(v - 1e-6)) for v in size]


class Free:
    """The texels no other cube reads, handed out a face at a time."""

    def __init__(self, bones):
        self.used = [[False] * 128 for _ in range(ROWS)]
        for b in bones:
            for c in b.get("cubes", []):
                for f in c["uv"].values():
                    (u, v), (w, h) = f["uv"], f["uv_size"]
                    self.take(int(min(u, u + w)), int(min(v, v + h)), int(abs(w)), int(abs(h)))

    def take(self, u, v, w, h):
        for y in range(v, min(ROWS, v + h)):
            for x in range(u, min(128, u + w)):
                self.used[y][x] = True

    def find(self, w, h):
        for y in range(ROWS - h, -1, -1):
            for x in range(128 - w, -1, -1):
                if not any(self.used[j][i] for j in range(y, y + h) for i in range(x, x + w)):
                    self.take(x, y, w, h)
                    return x, y
        raise SystemExit("no free space for %dx%d" % (w, h))


def tone(img, mat):
    u, v, w, h = FROM[mat]
    px = sorted((img.getpixel((x, y))[:3] for y in range(v, v + h) for x in range(u, u + w)), key=sum)
    return px[len(px) // 2]


def main():
    with open(GEO) as f:
        doc = json.load(f)
    geom = doc["minecraft:geometry"][0]
    bones = [b for b in geom["bones"] if not b["name"].startswith("spine_")]
    free = Free(bones)
    skins = {s: Image.open(TEX % s).convert("RGBA") for s in SKINS}
    tones = {s: {m: tone(img, m) for m in FROM} for s, img in skins.items()}
    n = 0
    for name, (parent, pivot, boxes) in spine().items():
        cubes = []
        for centre, size, mat, turn in boxes:
            w, h, d = texels(size)
            uv = {}
            for face, fw, fh in (("south", w, h), ("east", d, h), ("west", d, h), ("up", w, d), ("down", w, d)):  # the north side is inside the body
                x, y = free.find(fw, fh)
                for s, img in skins.items():
                    base = tones[s][mat]
                    for j in range(fh):
                        for i in range(fw):
                            k = {"up": 1.5, "down": .6, "east": .85, "west": .85, "south": 1.15}[face]
                            if face == "south" and fh > 1:
                                k *= 1.3 if j == 0 else .78 if j == fh - 1 else 1.0
                            if mat == "light":
                                k = 1.0
                            if mat == "bone":
                                k *= .74
                            if mat == "plum":
                                k *= 1.25
                            img.putpixel((x + i, y + j), tuple(max(0, min(255, round(c * k + (4 if mat == "plum" else 0)))) for c in base) + (255,))
                uv[face] = {"uv": [x + fw, y + fh], "uv_size": [-fw, -fh]} if face in ("up", "down") else {"uv": [x, y], "uv_size": [fw, fh]}
            c = {"origin": [round(a - b / 2, 3) for a, b in zip(centre, size)], "size": [round(v, 3) for v in size]}
            if turn:
                c["pivot"], c["rotation"] = [round(v, 3) for v in centre], turn
            c["uv"] = uv
            cubes.append(c)
        n += len(cubes)
        bones.append({"name": name, "parent": parent, "pivot": pivot, "cubes": cubes})
    geom["bones"] = [b for b in bones if not b["name"].startswith("role_")] + [b for b in bones if b["name"].startswith("role_")]
    with open(GEO, "w") as f:
        json.dump(doc, f, indent="\t")
        f.write("\n")
    for s, img in skins.items():
        img.save(TEX % s)
    print("the_first: %d spine cubes, %d in all" % (n, sum(len(b.get("cubes", [])) for b in bones)))


if __name__ == "__main__":
    main()
