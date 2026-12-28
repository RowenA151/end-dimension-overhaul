#!/usr/bin/env python3
"""The two slingshots' icons and the models in the hand (the band stretching over three stages), and the Dazzled icon.

  python3 scripts/slingshot.py

Writes textures/item/{slingshot,pith_slingshot}{,_parts}.png, slingshot_ball.png, mob_effect/dazzled.png and models/item/.
In the hand it is a small model that faces the way you look, in a slot the flat icon (neoforge:separate_transforms).
The ball in the pouch is drawn grey and coloured in game by what is loaded (client/SlingClient, tint 1).
"""
import json
import math
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul"
ITEM, MODELS = ASSETS / "textures/item", ASSETS / "models/item"


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# frame dark to light, band, pouch light and dark, grip light and dark
KINDS = {
    "slingshot": (["281e0b", "493615", "684e1e", "896727"], ["e8e4dc", "b9b2a4"], ["a5673f", "6b3a20"], ["dcd6c8", "a39b88"]),
    "pith_slingshot": (["4a3358", "8a6a98", "c3a5cb", "eadcec"], ["f4e9ff", "c9a8e6"], ["d59bff", "8f58c4"], ["7de8d8", "3f9f98"]),
}

ICON = """
................
..22........22..
.2320......2320.
.231b......b310.
..23.b....b.23..
..231.bppb.231..
...231.qq.231...
....2322223 1...
.....233331.....
......2321......
.......ggo......
.......ogo......
.......ggo......
.......231......
.......231......
.......110......
""".strip("\n").replace(" ", "").split("\n")


def icon(name):
    frame, band, pouch, grip = ([rgb(c) for c in part] for part in KINDS[name])
    key = {str(i): c for i, c in enumerate(frame)} | {"b": band[0], "p": pouch[0], "q": pouch[1], "g": grip[0], "o": grip[1]}
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(ICON):
        for x, c in enumerate(row[:16]):
            if c != ".":
                im.putpixel((x, y), key[c])
    im.save(ITEM / f"{name}.png")


def parts(name):
    """The model's sheet: frame in the left half (grain running up), then band, pouch and grip, four rows each."""
    frame, band, pouch, grip = ([rgb(c) for c in part] for part in KINDS[name])
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if x < 8:
                n = (x * 5 + y // 3 * 3 + (x * y) % 3) % 7
                c = frame[(2, 2, 3, 2, 1, 2, 3)[n]]
            elif y < 4:
                c = band[(x + y) % 4 == 0]
            elif y < 10:
                c = pouch[y in (4, 9) or x in (8, 15)]
            else:
                c = grip[(x + 2 * y) % 4 == 0]
            im.putpixel((x, y), c)
    im.save(ITEM / f"{name}_parts.png")


def ball():
    """In the icon's pouch, and as a swatch the hand model's cube takes its shading from."""
    im = Image.new("RGBA", (16, 16))
    for (x, y), v in {(7, 3): 255, (8, 3): 225, (6, 4): 235, (7, 4): 255, (8, 4): 215, (9, 4): 170, (7, 5): 200, (8, 5): 160}.items():
        im.putpixel((x, y), (v, v, v, 255))
    im.save(ITEM / "slingshot_ball.png")
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = 255 - 9 * (x // 4) - 13 * (y // 4)
            im.putpixel((x, y), (v, v, v, 255))
    im.save(ITEM / "slingshot_ball_parts.png")


UV = {"frame": (0, 0), "band": (8, 0), "pouch": (8, 4), "grip": (8, 10)}


def box(a, b, mat, turn=None):
    d = [round(q - p, 3) for p, q in zip(a, b)]
    u, v = UV.get(mat, (0, 0))
    room = {"frame": (8, 16), "band": (8, 4), "pouch": (8, 6), "grip": (8, 6), "ball": (16, 16)}[mat]

    def face(w, h):
        f = {"uv": [u, v, u + min(room[0], max(w, 1)), v + min(room[1], max(h, 1))], "texture": "#ball" if mat == "ball" else "#parts"}
        if mat == "ball":
            f["tintindex"] = 1
        return f

    e = {"from": list(a), "to": list(b), "faces": {"north": face(d[0], d[1]), "south": face(d[0], d[1]), "east": face(d[2], d[1]),
                                                   "west": face(d[2], d[1]), "up": face(d[0], d[2]), "down": face(d[0], d[2])}}
    if turn:
        e["rotation"] = turn
    return e


def hand(angle, loaded):
    """The frame stands in x and y, you are at +z. angle: how far back the band is drawn, a multiple of 22.5 (what a model may turn)."""
    out = [box((7.2, 0, 7.2), (8.8, 8, 8.8), "frame"), box((6.9, 1.5, 6.9), (9.1, 5, 9.1), "grip"),
           box((5.6, 7.4, 7.25), (10.4, 9, 8.75), "frame"), box((4.6, 8.4, 7.3), (6.2, 11.4, 8.7), "frame"), box((9.8, 8.4, 7.3), (11.4, 11.4, 8.7), "frame"),
           box((4, 11, 7.35), (5.5, 15, 8.65), "frame"), box((10.5, 11, 7.35), (12, 15, 8.65), "frame"),
           box((3.85, 12.9, 7.2), (5.65, 14.3, 8.8), "band"), box((10.35, 12.9, 7.2), (12.15, 14.3, 8.8), "band")]
    a, z = math.radians(angle), 8.8
    long, back = 3.25 / math.cos(a), 3.25 * math.tan(a)
    for x0, way in ((4.75, 1), (11.25, -1)):
        if angle > 45:  # a model turns a box 45 degrees at most: lay it along z instead and turn it the rest of the way in
            out.append(box((x0 - 0.15, 13.2, z), (x0 + 0.15, 14, round(z + 3.25 / math.sin(math.radians(90 - angle)), 3)), "band", {"origin": [x0, 13.6, z], "axis": "y", "angle": way * (90 - angle)}))
            continue
        x1 = x0 + way * long
        out.append(box((round(min(x0, x1), 3), 13.2, z - 0.15), (round(max(x0, x1), 3), 14, z + 0.15), "band",
                       {"origin": [x0, 13.6, z], "axis": "y", "angle": -way * angle} if angle else None))
    z = round(z + back, 3)
    out.append(box((6.9, 13, z - 0.2), (9.1, 14.2, z + 0.45), "pouch"))
    if loaded:
        out.append(box((7, 12.4, z - 1.9), (9, 14.8, z + 0.2), "ball"))  # out above and below the pouch, or you never see what you loaded
    return out


# The pouch is drawn along +z. In every hand that is back towards whoever holds it: never turn a slot round.
DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 1.5, 1.5], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 1.5, 1.5], "scale": [0.8, 0.8, 0.8]},
    "firstperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.62, 0.62, 0.62]},
    "firstperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.62, 0.62, 0.62]},
}


def model(name, stage, angle, loaded):
    flat = {"parent": "minecraft:item/generated", "textures": {"layer0": f"endoverhaul:item/{name}"}}
    if loaded:
        flat["textures"]["layer1"] = "endoverhaul:item/slingshot_ball"
    base = {"textures": {"parts": f"endoverhaul:item/{name}_parts", "particle": f"endoverhaul:item/{name}_parts", "ball": "endoverhaul:item/slingshot_ball_parts"},
            "elements": hand(angle, loaded), "display": DISPLAY}
    m = {"loader": "neoforge:separate_transforms", "gui_light": "front", "base": base,
         "perspectives": {p: flat for p in ("gui", "ground", "fixed", "head")}}
    if not stage:
        ref = f"endoverhaul:item/sling/{name}"
        m["overrides"] = [{"predicate": {"endoverhaul:ball": 1}, "model": f"{ref}_loaded"}] + [
            {"predicate": {"endoverhaul:pull": at}, "model": f"{ref}_pull{i}"} for i, at in enumerate((0.01, 0.4, 0.85))]
    (MODELS / ("sling" if stage else "") / f"{name}{stage}.json").write_text(json.dumps(m, indent=1) + "\n")


def dazzled():
    """An eye with the light still in it."""
    art = """
..................
........w.........
........w.........
....w...w...w.....
.....w.....w......
..................
......cccccc......
....ccwwwwwwcc....
...cwwwttttwwwc...
..cwwwtwwwwtwwwc..
..cwwwtwwwwtwwwc..
...cwwwttttwwwc...
....ccwwwwwwcc....
......cccccc......
..................
.....w.....w......
..................
..................""".strip("\n").split("\n")
    key = {"w": rgb("f2fffc"), "c": rgb("2a8f88"), "t": rgb("3fe6d2")}
    im = Image.new("RGBA", (18, 18))
    for y, row in enumerate(art):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x, y), key[c])
    im.save(ASSETS / "textures/mob_effect/dazzled.png")


if __name__ == "__main__":
    ball()
    dazzled()
    for kind in KINDS:
        icon(kind)
        parts(kind)
        for stage, angle, loaded in (("", 0, False), ("_loaded", 0, True), ("_pull0", 22.5, True), ("_pull1", 45, True), ("_pull2", 67.5, True)):
            model(kind, stage, angle, loaded)
