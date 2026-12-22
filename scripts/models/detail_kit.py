"""Adds painted detail bones to a creature whose geo was made by hand (no build script of its own): the Eyrie Dragon,
the Wyrm and its shadow. The details are built and painted with mobgen, then laid into rows added under the creature's
texture, so nothing already painted moves. Safe to rerun: the bones and rows it added are taken off first.

  d = Details("wyrm", base_h=256)     base_h: the texture's height before any detail rows
  d.drop("head", [(x, y, z), ...])    takes out hand-made cubes, by origin, that a detail bone replaces
  b = d.bone("eye_left", "head", pivot); b.cube(...)
  d.write()
"""
import json
import os

from PIL import Image

from mobgen import ASSETS, Material, Model


def eye(iris, white, slit=(18, 12, 30), seed=71):
    """An eye seen from the side: a bright iris, lighter toward its top front, with an upright slit pupil. `white` is the
    colour of the lit upper row. The slit is left out of the glow by its darkness (scripts/glow-textures.py)."""
    def fn(face, x, y, w, h, rng):
        if face in ("east", "west") and w >= 3 and x == w // 2:
            return (*slit, 255)
        c = white if y == 0 else iris
        k = 1.0 if y < h - 1 else 0.8
        return (c[0] * k, c[1] * k, c[2] * k, 255)
    return Material(iris, var=0, edge=0, fn=fn, seed=seed)


def flat(col, var=5, edge=0.2, seed=72):
    return Material(col, var=var, edge=edge, seed=seed)


class Details:
    def __init__(self, name, base_h):
        self.name, self.base_h = name, base_h
        self.geo_path = os.path.join(ASSETS, "geo", name + ".geo.json")
        self.tex_path = os.path.join(ASSETS, "textures", "entity", name + ".png")
        with open(self.geo_path) as f:
            text = f.read()
        self.indent = "\t" if "\n\t" in text else None
        self.data = json.loads(text)
        self.geo = self.data["minecraft:geometry"][0]
        self.model = Model(name + "_details")

    def drop(self, bone, origins):
        b = next(b for b in self.geo["bones"] if b["name"] == bone)
        keep = [c for c in b["cubes"] if not any(all(abs(p - q) < 1e-3 for p, q in zip(c["origin"], o)) for o in origins)]
        b["cubes"] = keep

    def bone(self, name, parent, pivot, rotation=None):
        return self.model.bone(name, parent, pivot, rotation)

    def write(self):
        m = self.model
        tw, _ = m._pack()
        base_w = self.geo["description"]["texture_width"]
        if tw > base_w:
            raise SystemExit("%s: details need %d px of width, the texture has %d" % (self.name, tw, base_w))
        boxes = [(c, 2 * (s[0] + s[2]), s[1] + s[2]) for b in m.bones for c in b.cubes for s in [m._sizes(c)]]
        placed, _ = m._shelf(boxes, base_w, 1 << 20)
        for c, x, y, _w, _h in placed:
            c.uv = (x, y)
        used = max(y + h for _, _, y, _, h in placed)
        rows = -(-used // 16) * 16
        img, _ = m._paint(base_w, rows)
        old = Image.open(self.tex_path).convert("RGBA").crop((0, 0, base_w, self.base_h))
        out = Image.new("RGBA", (base_w, self.base_h + rows))
        out.paste(old, (0, 0))
        out.paste(img, (0, self.base_h))
        for b in m.bones:
            for c in b.cubes:
                c.uv = (c.uv[0], c.uv[1] + self.base_h)
        added = m.geo(base_w, self.base_h + rows)["minecraft:geometry"][0]["bones"]
        names = {b["name"] for b in added}
        self.geo["bones"] = [b for b in self.geo["bones"] if b["name"] not in names] + added
        self.geo["description"]["texture_height"] = self.base_h + rows
        with open(self.geo_path, "w") as f:
            json.dump(self.data, f, indent=self.indent)
        out.save(self.tex_path)
        print("%s: %d detail bones, %d cubes, texture %dx%d" % (self.name, len(added), sum(len(b.cubes) for b in m.bones), *out.size))
