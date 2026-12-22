#!/usr/bin/env python3
"""The small lights on the End Brewer and the Ingestor: textures/entity/glow/end_brewer.png and ingestor.png, drawn full
bright and added to the model (client/GlowLayer). Black where nothing shines. A few texels each, never a lit-up creature:

  the Brewer: the light in its eyes, its stopper, and a glint at the top left of each side of its bowl;
  the Ingestor: its two bud tips, the top of the window light on each side of its glass, and the heart of the breath bud
  on its front, which the renderer dims to what the sac holds. Its eyes and gullet shine by its _glowmask already.

Run after end_brewer_touchup.py or ingestor.py (they move texels), then scripts/book-glow.py.
Usage: python3 scripts/models/brewer_glow.py
"""
import json
import os

from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul")
SIDES = ("north", "south", "east", "west")
GLINT, STOPPER, EYE, BUD = (66, 92, 96), (44, 20, 58), (226, 206, 255), (70, 44, 96)
HEART = {(244, 230, 255): (225, 205, 255), (196, 150, 236): (120, 72, 170)}  # skin colour in ingestor.py's BLOOM: its light
WINDOW = (238, 230, 255, 165)  # ingestor.py's window light


def rect(cube, face):
    """(x0, y0, w, h) of a cube's face on the sheet, or None if it isn't drawn."""
    uv = cube["uv"]
    if isinstance(uv, list):
        (u, v), (w, h, d) = uv, (int(s) for s in cube["size"])
        return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
                "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}[face]
    if face not in uv:
        return None
    (u, v), (w, h) = uv[face]["uv"], uv[face]["uv_size"]
    return min(u, u + w), min(v, v + h), abs(w), abs(h)


class Glow:
    def __init__(self, name):
        with open(f"{ASSETS}/geo/{name}.geo.json") as f:
            self.bones = {b["name"]: b.get("cubes", []) for b in json.load(f)["minecraft:geometry"][0]["bones"]}
        self.name, self.skin = name, Image.open(f"{ASSETS}/textures/entity/{name}.png").convert("RGBA")
        self.img = Image.new("RGBA", self.skin.size, (0, 0, 0, 255))

    def texels(self, cube, faces):
        for face in faces:
            r = rect(cube, face)
            if r:
                for j in range(r[3]):
                    for i in range(r[2]):
                        yield face, i, j, r[0] + i, r[1] + j

    def light(self, x, y, rgb):
        self.img.putpixel((x, y), (*rgb, 255))

    def save(self):
        n = sum(self.img.convert("L").histogram()[1:])
        self.img.save(f"{ASSETS}/textures/entity/glow/{self.name}.png")
        print(f"{self.name}: {n} lit texels")


def brewer():
    g = Glow("end_brewer")
    for eye in ("eye_left", "eye_right"):
        for *_, x, y in g.texels(g.bones[eye][1], ("north",)):
            g.light(x, y, EYE)
    for c in g.bones["head"]:
        if c["origin"][1] > 20:  # the knob of its stopper
            for *_, x, y in g.texels(c, (*SIDES, "up")):
                g.light(x, y, STOPPER)
    bowl, step = g.bones["body"][0], g.bones["body"][2]
    assert bowl["size"] == [10, 6, 10] and step["size"] == [8, 1.7, 8], "the bowl has moved"
    for _, i, j, x, y in g.texels(bowl, SIDES):
        if (i, j) in ((1, 1), (2, 1), (1, 2)):
            g.light(x, y, GLINT if (i, j) == (1, 1) else tuple(v // 2 for v in GLINT))
    for _, i, j, x, y in g.texels(step, SIDES):
        if (i, j) == (1, 0):
            g.light(x, y, tuple(v * 2 // 3 for v in GLINT))
    g.save()


def ingestor():
    g = Glow("ingestor")
    for bud in ("bud_right", "bud_left"):
        for *_, x, y in g.texels(g.bones[bud][1], (*SIDES, "up")):
            g.light(x, y, BUD)
    for *_, x, y in g.texels(g.bones["breath_bud"][0], ("north",)):
        rgb = g.skin.getpixel((x, y))[:3]
        if rgb in HEART:
            g.light(x, y, HEART[rgb])
    for c in g.bones["body"]:
        top = c["origin"][1] + c["size"][1]
        for _, i, j, x, y in g.texels(c, SIDES):
            at = top - (j + 0.5)
            if g.skin.getpixel((x, y)) == WINDOW and (32.5 < at < 35.5 or 40 < at < 42):
                g.light(x, y, tuple(round(v * 1.1) for v in GLINT))
    g.save()


if __name__ == "__main__":
    brewer()
    ingestor()
