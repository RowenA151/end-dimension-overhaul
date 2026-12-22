#!/usr/bin/env python3
"""Small touches on the End Brewer's hand-made Blockbench model (geo/end_brewer.geo.json) and its texture:

  - its purpur rim gets corner fittings, one of them broken off short, and a chip knocked out of the front bar;
  - each peg leg gets joints: a socket where it meets the bowl, a cap over the knee, a ring at the ankle;
  - its neck, a solid block before, becomes a collar round a real opening: a shaft two pixels deep (four once the clips
    stretch it) under a lip that the bulb covers when it sits on it;
  - one bubble is painted solid, so that it can be the brew standing in that shaft;
  - its eyes move into bones of their own (eye_left, eye_right), where they are, so that it can blink.

Safe to run again: everything it adds is painted from texture row 72 down (free in the original), and it takes out what
it added before it starts. Nothing else on the sheet moves.

Usage: python3 scripts/models/end_brewer_touchup.py
"""
import json
import math
import os

from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul")
GEO, TEX = ASSETS + "/geo/end_brewer.geo.json", ASSETS + "/textures/entity/end_brewer.png"
ROW = 72  # the first texture row that is this script's own
EYES = {"eye_right": (-1.1, 17.75, -2.75), "eye_left": (1.1, 17.75, -2.75)}
# tones: top, upper edge, side, lower edge, underside
STONE = ((244, 238, 186), (232, 222, 160), (212, 200, 134), (170, 150, 84), (120, 98, 44))
STONE_DARK = ((212, 200, 134), (190, 174, 110), (170, 150, 84), (142, 120, 62), (104, 84, 40))
PURPUR = ((206, 150, 208), (182, 124, 184), (150, 96, 152), (112, 68, 116), (74, 44, 80))

WELL = ((74, 44, 80), (74, 44, 80), (52, 30, 58), (40, 22, 46), (24, 12, 30))  # down inside the collar
SHAFT = ((150, 96, 152), (112, 68, 116), (93, 56, 98), (74, 44, 80), (74, 44, 80))
BREW = ((214, 212, 218), (236, 236, 240), (200, 198, 206), (170, 166, 176), (150, 146, 156))
FLOOR = ((24, 12, 30), (52, 30, 58), (40, 22, 46), (24, 12, 30), (24, 12, 30))
HOLE = 1.25  # half the opening's width


def added(c):
    uv = c["uv"]
    return (uv[1] if isinstance(uv, list) else min(f["uv"][1] for f in uv.values())) >= ROW


class Sheet:
    def __init__(self, img):
        self.img, self.px, self.x, self.y = img, img.load(), 0, ROW
        for y in range(ROW, img.height):
            for x in range(img.width):
                self.px[x, y] = (0, 0, 0, 0)

    def cube(self, centre, size, tones, broken=False, dark=None, skip=(), texels=None):
        """dark: a side painted in the shaft's tones; skip: faces left out (they are inside other cubes);
        texels: its size on the sheet, if not its own."""
        w, h, d = texels or (max(2, math.ceil(s)) for s in size)
        uv = {}
        for face, fw, fh in (("north", w, h), ("east", d, h), ("south", w, h), ("west", d, h), ("up", w, d), ("down", w, d)):
            if face in skip:
                continue
            shades = WELL if face == dark else tones
            if self.x + fw > self.img.width:
                self.x, self.y = 0, self.y + 4
            for j in range(fh):
                for i in range(fw):
                    k = 0 if face == "up" else 4 if face == "down" else 1 if j == 0 else 3 if j == fh - 1 else 2
                    if broken and face == "up" and (i + j) % 2:
                        k = 3  # the raw break
                    if texels and face == "up":  # a skin of brew: light round the edge, a glint across it
                        k = 1 if i in (0, fw - 1) or j in (0, fh - 1) or (i, j) == (1, 1) else 0
                    self.px[self.x + i, self.y + j] = (*shades[k], 255)
            uv[face] = {"uv": [self.x, self.y], "uv_size": [fw, fh]}
            self.x += fw
        return {"origin": [round(c - s / 2, 3) for c, s in zip(centre, size)], "size": list(size), "uv": uv}


    def ring(self, half, y0, y1, tones, skip=()):
        """Four bars round the opening, `half` px out from its middle, from y0 up to y1."""
        w, y, h = half - HOLE, (y0 + y1) / 2, round(y1 - y0, 3)
        out = [self.cube((0, y, s * (HOLE + w / 2)), (2 * half, h, w), tones, dark="south" if s < 0 else "north", skip=skip) for s in (-1, 1)]
        return out + [self.cube((s * (HOLE + w / 2), y, 0), (w, h, 2 * HOLE), tones, dark="east" if s < 0 else "west", skip=("north", "south", *skip)) for s in (-1, 1)]


def main():
    with open(GEO) as f:
        text = f.read()
    data = json.loads(text)
    bones = data["minecraft:geometry"][0]["bones"]
    by = {b["name"]: b for b in bones}
    for b in bones:
        if "cubes" in b:
            b["cubes"] = [c for c in b["cubes"] if not added(c)]
    img = Image.open(TEX).convert("RGBA")
    sheet = Sheet(img)

    # rim fittings: corner caps over the ends of the bars, the front left one snapped off
    for x, z in ((-5.1, -5.1), (5.1, -5.1), (-5.1, 5.1), (5.1, 5.1)):
        snapped = x > 0 and z < 0
        by["body"]["cubes"].append(sheet.cube((x, 8.75 if snapped else 9.0, z), (1.2, 0.8, 1.2) if snapped else (1.2, 1.5, 1.2), PURPUR, snapped))
    # the chip: one texel of the front bar cut clean through, its edges raw and pale
    for i, rgba in ((3, (0, 0, 0, 0)), (2, (206, 150, 208, 255)), (4, (112, 68, 116, 255))):
        for x, y in ((52 + i, 61), (73 - i, 61), (86 - i, 61), (97 - i, 61)):
            img.putpixel((x, y), rgba)

    # the neck: its glass cut down to a sleeve, and in it a dark shaft under a purpur collar and a lip
    neck = by["neck"]
    glass = [c for c in neck["cubes"] if not added(c)][0]
    glass["size"] = [3.2, 0.95, 3.2]
    glass["uv"].pop("up", None)
    neck["cubes"] = [glass, *sheet.ring(2.0, 15.0, 15.7, PURPUR), *sheet.ring(1.7, 15.7, 16.2, PURPUR, skip=("down",)),
                     *sheet.ring(1.5, 14.5, 15.0, SHAFT, skip=("up", "down")), sheet.cube((0, 14.35, 0), (3.0, 0.3, 3.0), FLOOR)]

    by["bubble_4"]["cubes"] = [sheet.cube((-2.4, 9.2, -2.0), (1, 1, 1), BREW, texels=(4, 2, 4))]

    # joints on the pegs
    for name, x, z in (("leg_front_right", -3.15, -2.475), ("leg_front_left", 3.15, -2.475), ("leg_back", 0.0, 3.6)):
        cubes = by[name]["cubes"]
        cubes.append(sheet.cube((x, 4.05, z), (2.0, 0.8, 2.0), STONE_DARK))
        cubes.append(sheet.cube((x, 3.05, z - 0.95), (0.9, 1.1, 0.5), STONE))
        cubes.append(sheet.cube((x, 1.75, z), (1.7, 0.5, 1.7), STONE_DARK))

    # the eyes: the pupil and highlight cubes of each side, out of the head and into a bone about their middle
    head = by["head"]
    for name, pivot in EYES.items():
        if name in by:
            continue
        mine = [c for c in head["cubes"] if c["origin"][2] <= -2.75 and c["size"][0] <= 1 and (c["origin"][0] + c["size"][0] / 2) * pivot[0] > 0]
        assert len(mine) == 2, (name, mine)
        head["cubes"] = [c for c in head["cubes"] if c not in mine]
        bones.insert(bones.index(head) + 1, {"name": name, "parent": "head", "pivot": list(pivot), "cubes": mine})

    with open(GEO, "w") as f:
        json.dump(data, f, indent=2 if "\n  \"" in text else "\t")
    img.save(TEX)
    print("end_brewer: %d cubes, %d bones, texture %dx%d used to row %d" % (sum(len(b.get("cubes", [])) for b in bones), len(bones), *img.size, sheet.y + 4))


if __name__ == "__main__":
    main()
