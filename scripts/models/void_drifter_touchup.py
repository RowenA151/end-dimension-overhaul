#!/usr/bin/env python3
"""The Void Drifter's look, touched up over its hand-made model (safe to run again): it had no eyes and its insides were
one flat black.

- Eyes: a pale bead in a dark socket on each front corner of the head, under the hood, so they show from the front and
  the side, and a smaller one behind it. Fish, not pet: no pupils, never quite looking at you.
- The dark flesh inside the clear shell gets dim ribs, a lit upper edge and a spine line, still nearly black.
- A small wing on each side, under the fins, for VoidDrifterRenderer to unfold in a glide (hidden the rest of the time).
New cubes go last in the head bone (the other texture scripts go by cube order) and on free texture space (y 152 on);
the saddle texture shares the layout and stays clear there.

Run from the repo root: python3 scripts/models/void_drifter_touchup.py, then look-textures.py's drifter(), scripts/glow-textures.py and
scripts/etf-pack.py, which follow this texture.
"""
import json
import os

from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul")
GEO = os.path.join(ASSETS, "geo", "void_drifter.geo.json")
TEX = os.path.join(ASSETS, "textures", "entity", "void_drifter.png")
WINGS = 160  # the wings' texture rows start here
ROW = 152  # everything from this texture row down is this script's
SOCKET, LIT, SHADE = (30, 20, 52, 255), (72, 56, 104, 255), (14, 9, 26, 255)
RIM, RIM_LOW = (150, 232, 226, 255), (92, 178, 176, 255)
PALE, PALE_LOW = (236, 228, 255, 255), (176, 152, 222, 255)


def rects(u, v, w, h, d):
    """Box layout: {face: (u, v, w, h)}."""
    return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
            "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}


def new_cubes():
    """[(origin, size, kind)]; x is mirrored for the other side."""
    out = []
    for s in (1, -1):
        for (x0, y, z), size, kind in (((4.0, 3.2, -16.5), (1.7, 1.9, 1.9), "socket"), ((4.95, 3.6, -16.85), (1.0, 1.0, 1.0), "eye"),
                                       ((4.8, 3.5, -13.7), (0.4, 1.3, 1.3), "socket"), ((4.95, 3.8, -13.4), (0.6, 0.7, 0.7), "eye")):
            out.append(([round(x0 if s > 0 else -x0 - size[0], 3), y, z], list(size), kind))
    return out


def wing_bones():
    """[(name, parent, pivot, [(origin, size, kind)])]: an inner blade and a narrower tip, each a membrane (first) with a leading edge."""
    out = []
    for side, s in (("left", 1), ("right", -1)):
        for name, parent, x, y, blade, edge in (
                ("fin_wing_%s", "body_2", 5.5, 3.2, ((5.5, 2.95, -3.0), (7.0, 0.5, 7.5)), ((5.5, 2.8, -3.9), (7.0, 0.8, 1.0))),
                ("fin_wing_%s_tip", "fin_wing_%s", 12.5, 3.2, ((12.5, 3.0, -2.0), (5.0, 0.4, 6.0)), ((12.5, 2.85, -2.8), (5.0, 0.75, 0.9)))):
            cubes = [([round(o[0] if s > 0 else -o[0] - z[0], 3), o[1], o[2]], list(z), kind) for (o, z), kind in ((blade, "blade"), (edge, "edge"))]
            out.append((name % side, parent % side if "%" in parent else parent, [x * s, y, -3.0 if parent == "body_2" else -2.0], cubes))
    return out


def main():
    with open(GEO) as f:
        text = f.read()
    data = json.loads(text)
    bones = {b["name"]: b for b in data["minecraft:geometry"][0]["bones"]}
    head = bones["head"]
    head["cubes"] = [c for c in head["cubes"] if min(f["uv"][1] for f in c["uv"].values()) < ROW]
    im = Image.open(TEX).convert("RGBA")
    px = im.load()

    # the flesh: cube 1 of the head and of every body segment
    for name in ("head", "body_1", "body_2", "body_3", "body_4"):
        for face, d in bones[name]["cubes"][1]["uv"].items():
            (u, v), (w, h) = d["uv"], d["uv_size"]
            u, v, w, h = min(u, u + w), min(v, v + h), abs(w), abs(h)
            for y in range(h):
                for x in range(w):
                    if face == "down":
                        c = (3, 2, 9) if (y % 3) else (12, 8, 24)
                    elif face == "up":
                        spine = abs(x - (w - 1) / 2)
                        c = (46, 34, 76) if spine < 0.8 else (24, 17, 42) if y % 3 == 1 and spine < w / 2 - 1 else (10, 7, 22)
                    else:
                        rib = x % 3 == 1
                        c = ((40, 30, 66) if rib else (24, 17, 42)) if y == 0 else (22, 15, 40) if rib and y < h - 1 else (8, 5, 17) if y < h - 1 else (3, 2, 9)
                    px[u + x, v + y] = (*c, 255)

    # the eyes
    u, v = 0, ROW + 1
    for origin, size, kind in new_cubes():
        w, h, d = (max(1, round(s)) for s in size)
        uv = {}
        for face, (fu, fv, fw, fh) in rects(u, v, w, h, d).items():
            uv[face] = {"uv": [fu, fv], "uv_size": [fw, fh]}
            for y in range(fh):
                for x in range(fw):
                    if kind == "eye":
                        c = PALE_LOW if face == "down" else PALE
                    else:
                        c = LIT if face == "up" else SHADE if face == "down" or y == fh - 1 and fh > 1 else SOCKET
                    px[fu + x, fv + y] = c
        head["cubes"].append({"origin": origin, "size": size, "uv": uv})
        u += 2 * (w + d) + 1
    # the wings
    geo_bones = data["minecraft:geometry"][0]["bones"]
    geo_bones[:] = [b for b in geo_bones if not b["name"].startswith("fin_wing")]
    v = WINGS
    for name, parent, pivot, cubes in wing_bones():
        bone = {"name": name, "parent": parent, "pivot": pivot, "cubes": []}
        u = 0
        for origin, size, kind in cubes:
            w, h, d = (max(1, round(s)) for s in size)
            uv = {}
            for face, (fu, fv, fw, fh) in rects(u, v, w, h, d).items():
                uv[face] = {"uv": [fu, fv], "uv_size": [fw, fh]}
                for y in range(fh):
                    for x in range(fw):
                        px[fu + x, fv + y] = RIM_LOW if kind == "blade" or face == "down" else RIM
            bone["cubes"].append({"origin": origin, "size": size, "uv": uv})
            u += 2 * (w + d) + 1
        geo_bones.append(bone)
        v += 10
    im.save(TEX)
    with open(GEO, "w") as f:
        json.dump(data, f, indent="\t" if "\n\t" in text else 2 if "\n  " in text else None)
        f.write("\n" if text.endswith("\n") else "")
    print("void_drifter: %d cubes" % sum(len(b.get("cubes", [])) for b in bones.values()))


if __name__ == "__main__":
    main()
