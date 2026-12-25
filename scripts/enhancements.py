#!/usr/bin/env python3
"""What the enhancements look like (2026-12-23, docs/24): a picture of each one for every kind of gear, the Breath Horn's icon and Adrift's.

  python3 scripts/enhancements.py <unzipped 1.21.1 client>/assets/minecraft/textures

The pictures themselves are text in scripts/enhancement/ (grid.py: colours; held.py: weapons, tools and shields; armor.py: armor as it lies
in the bag; worn.py: painted on a body; parts.py: what stands off it). This writes textures/enhancement/ and enhancement/gear.json,
which client/EnhanceArt reads, and textures/item/breath_horn.png with its models and textures/mob_effect/adrift.png.
"""
import json
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent / "enhancement"))
from armor import G  # noqa: E402  (every picture; armor.py builds on held.py)
from grid import PAL, WORN  # noqa: E402
from parts import PARTS, W  # noqa: E402
from worn import wings, worn  # noqa: E402

VANILLA = Path(sys.argv[1])
ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul"

HORNS = {(X, y) for y in range(1, 6) for x in range(1, 5) for X in (x + 2, 13 - x)}
BODY = {  # where a thing with a model of its own is, on its picture
    "shield": {(x, y) for x in range(2, 14) for y in range(5, 27)},
    "trident_held": {(7, y) for y in range(31)} | {(x, y) for x in (5, 9) for y in range(1, 5)} | {(x, y) for x in (6, 8) for y in (4, 5)},
    "slingshot_held": HORNS | {(x, y) for x in range(5, 11) for y in range(6, 9)} | {(x, y) for x in range(7, 10) for y in range(9, 16)}}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


for old in (ASSETS / "textures/enhancement").glob("*_lit.png"):
    old.unlink()  # which ones there are changes with the colours that shine


def save(im, name):
    path = ASSETS / "textures" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


def model(name, data):
    path = ASSETS / "models" / f"{name}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


# Written into a pixel's alpha as 255 less: how far it stands off, in eighths of a pixel; 16 if it shines; 32 if it is outside the gear, where it is thin.
DEPTH = {"1": 1, "2": 2, "3": 3, "4": 4, "5": 5, "p": 3, "q": 4, "t": 2, "u": 3, "v": 3, "6": 6}  # of the parts of worn armor
RAISED = "ew6qy"  # on an item everything lies an eighth of a pixel proud, and these two
SHINES = {"anchored": "e", "drift": "345v", "upfall": "45", "pinned": "56"}
WORN_SHINES = {"drift": "5", "upfall": "5"}
ARMOR = ("helmet", "chestplate", "leggings", "boots")
LOOSE = ("drift", "hushed", "upfall")  # specks of these that touch nothing hang in the air and move
GEAR = {  # the outline each kind was drawn for: gear of another shape gets thin bands across it instead (client/EnhanceArt)
    "sword": "iron_sword", "pickaxe": "iron_pickaxe", "axe": "iron_axe", "shovel": "iron_shovel", "hoe": "iron_hoe", "bow": "bow", "bow_drawn": "bow_pulling_1",
    "bow_full": "bow_pulling_2", "crossbow": "crossbow_standby", "crossbow_loaded": "crossbow_arrow", "mace": "mace", "trident": "trident", "slingshot": None, "slingshot_held": "",
    "helmet": "iron_helmet", "chestplate": "iron_chestplate", "leggings": "iron_leggings", "boots": "iron_boots", "elytra": "elytra", "shield": "", "trident_held": ""}


def pixel(e, c, coded=True, worn=False, deep=None, outside=False):
    r = rgb((WORN if worn else PAL)[e][c])
    return r[:3] + (255 - (DEPTH[c] if deep is None else deep) - 32 * outside - (16 if c in (WORN_SHINES if worn else SHINES).get(e, "") else 0),) if coded else r


def specks(rows, solid):
    """The pixels of small islands that touch neither the drawing nor the gear."""
    todo = {(x, y) for y, r in enumerate(rows) for x, c in enumerate(r) if c != "."}
    out = set()
    while todo:
        island, edge = set(), [todo.pop()]
        while edge:
            x, y = edge.pop()
            island.add((x, y))
            for n in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if n in todo:
                    todo.remove(n)
                    edge.append(n)
        if len(island) <= 2 and not any((x + i, y + j) in solid for x, y in island for i, j in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))):
            out |= island
    return out


def sheet():
    """gear.png: a row for each kind of gear, a column for each enhancement and zone; the loose specks to the right, then the outline; under them the parts of worn armor."""
    height = sum(len(z[0]["drift"]) for z in G.values()) + 32
    im = Image.new("RGBA", (704, height))
    index, y0 = {"kinds": {}, "parts": {}, "worn": {}, "shades": {e: [p.get(k, p["4"]) for k in "12345"] for e, p in PAL.items()}}, 0
    for kind, zones in G.items():
        h, solid = len(zones[0]["drift"]), set()
        if GEAR[kind] != "":
            base = Image.open(VANILLA / f"item/{GEAR[kind]}.png" if GEAR[kind] else ASSETS / f"textures/item/{kind}.png").convert("RGBA")
            solid = {(x, y) for x in range(16) for y in range(16) if base.getpixel((x, y))[3] > 25}
            for x, y in solid:
                im.putpixel((672 + x, y0 + y), (255, 255, 255, 255))
        body = solid or BODY[kind]
        index["kinds"][kind] = [y0, h]
        for zone, by in zones.items():
            for col, e in enumerate(PAL):
                if e not in by:
                    continue
                loose = specks(by[e], body) if e in LOOSE and kind not in ARMOR else set()
                for y, row in enumerate(by[e]):
                    for x, c in enumerate(row):
                        if c != ".":
                            im.putpixel(((col * 3 + zone) * 16 + x + (336 if (x, y) in loose else 0), y0 + y), pixel(e, c, worn=kind in ARMOR, deep=(x, y) in body and 1 + (c in RAISED), outside=(x, y) not in body))
        y0 += h
    x0, low = 0, 0
    for e, parts in PARTS.items():
        index["parts"][e] = {}
        for name, art in parts.items():
            rows = art.split("/")
            w = max(map(len, rows))
            if x0 + w > 704:
                x0, y0, low = 0, y0 + low, 0
            for y, row in enumerate(rows):
                for x, c in enumerate(row):
                    if c != ".":
                        im.putpixel((x0 + x, y0 + y), pixel(e, c, worn=True))
            index["parts"][e][name] = [x0, y0, w, len(rows)]
            x0, low = x0 + w, max(low, len(rows))
        index["worn"][e] = {slot: [{"part": p, "bone": b, "at": at, "turn": turn, "both": bool(both), "motion": m} for p, b, at, turn, both, m in W[e].get(slot, [])] for slot in ("head", "chest", "legs", "feet")}
    im = im.crop((0, 0, 704, y0 + low))
    index["size"] = list(im.size)
    save(im, "enhancement/gear")
    path = ASSETS / "enhancement/gear.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(index, separators=(",", ":")) + "\n")


def bodies():
    """What is painted on worn armor and wings, in the layout of vanilla's sheets; what shines goes on a sheet of its own."""
    wing = Image.open(VANILLA / "entity/elytra.png").convert("RGBA")
    for e in PAL:
        (outer, inner), (outer_trim, inner_trim) = worn(e, False), worn(e, True)
        for name, rows in (("outer", outer), ("inner", inner), ("outer_trim", outer_trim), ("inner_trim", inner_trim), ("wings", wings(e, G["elytra"][0][e]))):
            shines = (SHINES if name == "wings" else WORN_SHINES).get(e, "")
            for lit in (False, True):
                im = Image.new("RGBA", (64, 32))
                for y, row in enumerate(rows):
                    for x, c in enumerate(row):
                        if c != "." and (c in shines) == lit and (name != "wings" or wing.getpixel((x, y))[3] > 25):
                            im.putpixel((x, y), pixel(e, c, False, name != "wings"))
                if not lit or im.getbbox():
                    save(im, f"enhancement/{e}_{name}{'_lit' if lit else ''}")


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


sheet()
bodies()
horn()
adrift()
