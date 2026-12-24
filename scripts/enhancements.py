#!/usr/bin/env python3
"""What the enhancements look like (2026-12-23, docs/24): the small thing each one sets into gear, the Breath Horn's icon and Adrift's.

  python3 scripts/enhancements.py <unzipped 1.21.1 client>/assets/minecraft/textures

Writes textures/item/enhancement_details.png (four shades a row, dark to light), models/enhancement/<name>.json (drawn onto
whatever model the gear has by client/EnhanceLook, middle at 8 8 8), textures/item/breath_horn.png with its models, and
textures/mob_effect/adrift.png.
"""
import json
import sys
from pathlib import Path

from PIL import Image

VANILLA = Path(sys.argv[1])
ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul"

# one row of shades each, dark to light
SHADES = {
    "anchored": ["1d1230", "3a2560", "5f3f94", "a583d8"],
    "drift": ["14676b", "2fb5b5", "7df0e8", "e6fffb"],
    "upfall": ["7d62a8", "b79ae0", "e2d2f7", "fffaff"],
    "chained": ["2a3040", "4b566d", "7d8ba6", "b9c3d6"],
    "pinned": ["33363f", "5a5f6b", "8d94a1", "cfd5dd"],
    "rebound": ["4a2a52", "7f5288", "b080b8", "e0bce4"],
    "hushed": ["8f88a0", "bcb4c9", "e2dcea", "ffffff"],
}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def save(im, name):
    path = ASSETS / "textures" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


def model(name, data):
    path = ASSETS / "models" / f"{name}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def palette():
    im = Image.new("RGBA", (16, 16))
    for row, shades in enumerate(SHADES.values()):
        for i, c in enumerate(shades):
            for x in range(4):
                for y in range(2):
                    im.putpixel((i * 4 + x, row * 2 + y), rgb(c))
    save(im, "item/enhancement_details")


def box(kind, frm, size, shade=2, turn=None, about=None):
    """A box by its lowest corner, measured from the middle; its top a shade lighter and its underside darker."""
    row = list(SHADES).index(kind)

    def uv(k):
        k = max(0, min(3, k))
        return [k * 4 + 1, row * 2 + 0.5, k * 4 + 3, row * 2 + 1.5]

    lit = {"up": shade + 1, "south": shade, "north": shade, "east": shade - 1, "west": shade, "down": shade - 2}
    out = {"from": [round(8 + v, 3) for v in frm], "to": [round(8 + v + s, 3) for v, s in zip(frm, size)],
           "faces": {d: {"uv": uv(k), "texture": "#0"} for d, k in lit.items()}}
    if turn:
        axis, angle = turn
        out["rotation"] = {"origin": [8 + v for v in (about or (0, 0, 0))], "axis": axis, "angle": angle}
    return out


def details():
    d = {}
    # three scales, lapped like roof tiles
    d["anchored"] = [box("anchored", (-1.5, -1.5, -1.35), (3, 3, 2.7), 1, ("z", 45)),
                     box("anchored", (-1.1, -0.1, -1.55), (2.2, 2.2, 3.1), 2, ("z", 45)),
                     box("anchored", (-0.5, 0.9, -1.75), (1.0, 1.0, 3.5), 3, ("z", 45))]
    # a long crystal, waist and two points
    d["drift"] = [box("drift", (-0.8, -2.4, -0.8), (1.6, 4.8, 1.6), 2), box("drift", (-1.4, -1.3, -1.4), (2.8, 2.6, 2.8), 1, ("y", 45)),
                  box("drift", (-0.4, -3.0, -0.4), (0.8, 6.0, 0.8), 3)]
    # a tuft of shards that all grow up
    d["upfall"] = [box("upfall", (-0.7, -1.6, -1.3), (1.4, 4.4, 2.6), 2), box("upfall", (-1.9, -1.6, -1.0), (1.1, 3.0, 2.0), 1, ("z", 22.5), (-1.3, -1.6, 0)),
                   box("upfall", (0.8, -1.6, -1.0), (1.1, 3.4, 2.0), 2, ("z", -22.5), (1.3, -1.6, 0)), box("upfall", (-1.5, -2.0, -1.2), (3.0, 0.7, 2.4), 0)]
    # two turns of chain wound across, and a loose end
    links = []
    for y in (-1.1, 1.1):
        for x, wide in ((-1.9, True), (-0.6, False), (0.7, True)):
            h = 1.5 if wide else 0.8
            links.append(box("chained", (x, y - h / 2, -1.3 if wide else -1.5), (1.4, h, 2.6 if wide else 3.0), 2 if wide else 1, ("z", -45)))
    links += [box("chained", (1.0, -3.0, 0.9), (0.7, 1.3, 0.5), 2), box("chained", (1.15, -4.1, 0.75), (0.4, 1.2, 0.8), 1)]
    d["chained"] = links
    # a stud driven right through
    d["pinned"] = [box("pinned", (-1.5, -1.5, -1.0), (3, 3, 2), 0), box("pinned", (-1.1, -1.1, -1.4), (2.2, 2.2, 2.8), 2), box("pinned", (-0.5, -0.5, -1.7), (1, 1, 3.4), 3)]
    # a shulker's lid, shut on the gear
    d["rebound"] = [box("rebound", (-1.9, -1.9, -1.4), (3.8, 1.5, 2.8), 1), box("rebound", (-1.9, -0.1, -1.6), (3.8, 1.2, 3.2), 2), box("rebound", (-1.2, 1.1, -1.3), (2.4, 0.8, 2.6), 3)]
    # dust that has settled
    d["hushed"] = [box("hushed", (x, y, -0.75 - s / 4), (s, s, 1.5 + s / 2), k) for x, y, s, k in
                   ((-1.9, -1.2, 1.1, 2), (-0.5, -0.3, 1.5, 3), (1.1, 0.7, 0.9, 2), (-1.3, 1.1, 0.8, 1), (0.7, -1.9, 1.0, 2), (0.3, 1.8, 0.6, 3), (-2.4, 0.2, 0.6, 3), (2.0, -0.7, 0.6, 1))]
    for name, elements in d.items():
        model(f"enhancement/{name}", {"textures": {"0": "endoverhaul:item/enhancement_details", "particle": "endoverhaul:item/enhancement_details"}, "elements": elements})


def horn():
    """Vanilla's horn in dragon bone, two bands of slate on it and the breath shining out of the mouth."""
    bone = [rgb(c) for c in ("7a745f", "b0a98d", "d8d3ba", "f6f3e4")]
    im = Image.open(VANILLA / "item/goat_horn.png").convert("RGBA")
    p = im.load()
    lum = {(x, y): (0.3 * p[x, y][0] + 0.59 * p[x, y][1] + 0.11 * p[x, y][2]) / 255 for x in range(16) for y in range(16) if p[x, y][3] > 30}
    order = sorted(set(lum.values()))
    for (x, y), v in lum.items():
        p[x, y] = bone[min(3, order.index(v) * 4 // len(order))]
    right = max(x for x, _ in lum)
    for (x, y) in lum:
        above, left = (x, y - 1) not in lum, (x - 1, y) not in lum
        if x in (8, 9) or x >= right - 1:  # a band of slate, and the mouthpiece
            p[x, y] = rgb("6a4f9a" if above or left else "32214f")
        elif y == 4 and 3 <= x <= 5:  # breath in the wide end
            p[x, y] = rgb("d59bff")
    for x, y, c in ((2, 4, "8f58c4"), (6, 4, "8f58c4"), (4, 4, "f3dcff"), (4, 2, "b06fe0"), (6, 1, "8f58c4")):  # and curling out of it
        p[x, y] = rgb(c)
    save(im, "item/breath_horn")
    generated = {"parent": "minecraft:item/goat_horn", "textures": {"layer0": "endoverhaul:item/breath_horn"},
                 "overrides": [{"predicate": {"minecraft:tooting": 1}, "model": "endoverhaul:item/breath_horn_blown"}]}
    model("item/breath_horn", generated)
    model("item/breath_horn_blown", {"parent": "minecraft:item/tooting_goat_horn", "textures": {"layer0": "endoverhaul:item/breath_horn"},
          "display": {  # the goat horn's own place is so near the eye that this longer one would fill the view
              "firstperson_righthand": {"rotation": [0, -55, -5], "translation": [-1, -4.5, -5.5], "scale": [0.6, 0.6, 0.6]},
              "firstperson_lefthand": {"rotation": [0, 115, 5], "translation": [0, -4.5, -5.5], "scale": [0.6, 0.6, 0.6]}}})


def adrift():
    """A boot off the ground, motes falling the wrong way under it."""
    art = ["..................", "..................", "......DDDD........", "......DLLD........", "......DLMD........", "......DLMD........", "......DLMDDDD.....",
           "......DLMMMMLD....", "......DMMMMMMD....", "......DDDDDDDD....", "..................", ".....c....c...c...", "........C.........", ".....C......C.....", "...c......c.......",
           ".......c.....c....", "..................", ".................."]
    key = {"D": "2c2743", "L": "b9a8e8", "M": "7a68b4", "C": "7df0e8", "c": "2fb5b5"}
    im = Image.new("RGBA", (18, 18))
    for y, row in enumerate(art):
        for x, c in enumerate(row):
            if c in key:
                im.putpixel((x, y), rgb(key[c]))
    save(im, "mob_effect/adrift")


palette()
details()
horn()
adrift()
