#!/usr/bin/env python3
"""The Shellless Shulker's model, softened: the same head-and-foot of a shulker, less of a box.

  - rounder: a middle step between the dome and its cap, folds of soft skin over its cheeks, back and flanks;
  - the underside, which was one flat brown square, is a snail's foot: a pale sole of three steps, ribbed, with a dark
    fold round it;
  - three toes a foot instead of one;
  - its eyes are bones of their own now (eye_left, eye_right, where they were), and over each a soft brow (brow_left, brow_right), so it can close them, widen them and look worried.

Everything added is painted on two patches of the sheet that were free (PATCHES), but for the soles, repainted where they were. Safe to
run again: it takes out what it added first.

Usage: python3 scripts/models/shellless_shulker_touchup.py
"""
import json
import math
import os

from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul")
GEO, TEX = ASSETS + "/geo/shellless_shulker.geo.json", ASSETS + "/textures/entity/shellless_shulker.png"
PATCHES = ((0, 58, 64, 6), (43, 0, 21, 15))    # (u, v, w, h) of the sheet that are this script's own
# tones: top, upper edge, side, lower edge, underside
SKIN = ((232, 220, 172), (220, 206, 156), (205, 189, 138), (176, 156, 104), (134, 112, 64))
FOLD = ((222, 208, 160), (206, 190, 140), (188, 169, 116), (160, 139, 88), (124, 102, 58))
SOLE = ((214, 200, 156), (206, 190, 146), (196, 179, 134), (178, 158, 112), (226, 214, 176))
EYES = {"eye_right": (-1.7, 5.95, -3.3), "eye_left": (1.7, 5.95, -3.3)}


def ours(c):
    f = c["uv"]["north"]
    return any(u <= f["uv"][0] < u + w and v <= f["uv"][1] < v + h for u, v, w, h in PATCHES)


class Sheet:
    """Hands out texels in the patches; faces of the same size and tones share theirs."""

    def __init__(self, img):
        self.img, self.seen, self.high = img, {}, 0
        self.patches = list(PATCHES)
        for u, v, w, h in PATCHES:
            img.paste((232, 217, 160, 255), (u, v, u + w, v + h))
        self.x, self.y = PATCHES[0][:2]

    def face(self, w, h, tones, kind):
        w, h = min(w, 6), min(h, 5)
        key = (w, h, tones, kind)
        if key not in self.seen:
            while True:
                pu, pv, pw, ph = self.patches[0]
                if self.x + w > pu + pw:
                    self.x, self.y, self.high = pu, self.y + self.high, 0
                if self.y + h <= pv + ph:
                    break
                self.patches.pop(0)
                self.x, self.y, self.high = *self.patches[0][:2], 0
            for j in range(h):
                for i in range(w):
                    k = {"up": 0, "down": 4}.get(kind, 1 if j == 0 and h > 1 else 3 if j == h - 1 and h > 1 else 2)
                    c = tones[k]
                    if kind == "sole":
                        c = tones[4] if j % 2 == 0 else tones[2]
                        if i in (0, w - 1):
                            c = tones[3]
                    if kind == "back":
                        c = tuple(round(v * .9) for v in c)
                    self.img.putpixel((self.x + i, self.y + j), (*c, 255))
            self.seen[key] = (self.x, self.y)
            self.x += w
            self.high = max(self.high, h)
        return self.seen[key], (w, h)

    def cube(self, centre, size, tones, turn=None, sole=False):
        w, h, d = (max(1, math.ceil(s - 1e-6)) for s in size)
        uv = {}
        for f, fw, fh in (("north", w, h), ("east", d, h), ("south", w, h), ("west", d, h), ("up", w, d), ("down", w, d)):
            (x, y), (fw, fh) = self.face(fw, fh, tones, "sole" if sole and f == "down" else "back" if f == "south" else f if f in ("up", "down") else "side")
            uv[f] = {"uv": [x + fw, y + fh], "uv_size": [-fw, -fh]} if f in ("up", "down") else {"uv": [x, y], "uv_size": [fw, fh]}
        c = {"origin": [round(a - b / 2, 3) for a, b in zip(centre, size)], "size": [round(v, 3) for v in size]}
        if turn:
            c["pivot"], c["rotation"] = [round(v, 3) for v in centre], turn
        c["uv"] = uv
        return c


def ring(img, u, v, w, h, rows):
    """Concentric bands on a flat face, from its rim inward."""
    for j in range(h):
        for i in range(w):
            k = min(i, j, w - 1 - i, h - 1 - j)
            img.putpixel((u + i, v + j), (*rows[min(k, len(rows) - 1)], 255))


def main():
    with open(GEO) as f:
        doc = json.load(f)
    geom = doc["minecraft:geometry"][0]
    bones = [b for b in geom["bones"] if not b["name"].startswith("brow_")]
    by = {b["name"]: b for b in bones}
    for b in bones:
        b["cubes"] = [c for c in b.get("cubes", []) if not ours(c)]
    img = Image.open(TEX).convert("RGBA")
    sheet = Sheet(img)
    body, dome = by["body"]["cubes"], by["dome"]["cubes"]

    dome.append(sheet.cube((0, 7.17, 0), (6.0, .36, 5.7), SKIN))
    for s in (1, -1):
        dome.append(sheet.cube((3.42 * s, 5.0, -.1), (.36, .85, 5.0), FOLD))       # the cheek, under its crease
        dome.append(sheet.cube((3.42 * s, 6.35, -.5), (.24, .7, 3.8), SKIN))
        body.append(sheet.cube((3.52 * s, 3.5, -.2), (.3, .7, 4.6), SKIN))
    dome.append(sheet.cube((0, 5.0, 3.22), (5.4, .85, .36), FOLD))
    dome.append(sheet.cube((0, 6.2, 3.2), (4.2, .7, .26), SKIN))
    # the sole
    body.append(sheet.cube((0, .75, 0), (3.6, .26, 3.4), SOLE, sole=True))
    body.append(sheet.cube((0, .66, 0), (2.2, .26, 2.2), SOLE, sole=True))
    ring(img, 45, 23, 6, 5, [SKIN[4], FOLD[3], FOLD[2]])           # under the plate
    ring(img, 30, 16, 6, 6, [(112, 90, 48), SKIN[4], FOLD[3]])     # under the body
    ring(img, 35, 0, 7, 7, [(150, 128, 80), (112, 90, 48), SKIN[4], FOLD[3]])
    for name in ("foot_front_right", "foot_front_left", "foot_back_right", "foot_back_left"):
        x, _, z = by[name]["pivot"]
        x = 2.1 * (1 if x > 0 else -1)
        for s in (1, -1):
            by[name]["cubes"].append(sheet.cube((x + .72 * s, .24, z - .83), (.42, .46, .75), FOLD, [0, -16 * s, 0]))

    for name, pivot in EYES.items():
        if name not in by:
            mine = [c for c in dome if c["origin"][2] <= -3.34 and c["size"][0] <= 1.2 and c["origin"][1] >= 5.2 and (c["origin"][0] + c["size"][0] / 2) * pivot[0] > 0]
            assert len(mine) == 2, (name, len(mine))
            for c in mine:
                dome.remove(c)
            by[name] = {"name": name, "parent": "dome", "pivot": list(pivot), "cubes": mine}
            bones.insert(bones.index(by["dome"]) + 1, by[name])
        s = 1 if pivot[0] > 0 else -1
        brow = {"name": "brow_" + name[4:], "parent": "dome", "pivot": [1.7 * s, 6.78, -3.3],
                "cubes": [sheet.cube((1.72 * s, 6.78, -3.3), (1.7, .32, .42), SKIN, [0, 0, 9 * s])]}
        bones.insert(bones.index(by[name]) + 1, brow)
    geom["bones"] = bones
    with open(GEO, "w") as f:
        json.dump(doc, f, indent="\t")
        f.write("\n")
    img.save(TEX)
    print("shellless_shulker: %d cubes, %d patches still free, at %d, %d" % (sum(len(b["cubes"]) for b in bones), len(sheet.patches) - 1, sheet.x, sheet.y))


if __name__ == "__main__":
    main()
