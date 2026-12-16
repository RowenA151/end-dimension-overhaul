#!/usr/bin/env python3
"""Rounds the Wyrm's body joints: adds a short "knuckle" bone at each joint of its body chain (body_1 -> neck,
body_1 -> body_2 -> ... -> body_7 -> tail_tip), a stub of the joint's cross-section centred on the joint's pivot.

Usage: python3 scripts/models/wyrm_knuckles.py   (rewrites geo/wyrm.geo.json in place; safe to rerun)

At rest a knuckle sits wholly inside the two segments it joins, so a clip that leaves it alone looks as before (bones a
clip doesn't animate stay at rest: a knuckle then turns with its own segment and half fills the outside of a bend). A
clip that bends the chain hard, the curl, turns each knuckle back by half its segment's bend, so it bisects the joint
and fills the wedge that opens on the outside of the bend: the ring reads as one smooth body rather than boxes.
Knuckles are named "<segment>_knuckle" (see KNUCKLES in wyrm.py).
"""
import json
import os

GEO = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul",
                   "geo", "wyrm.geo.json")
# (segment the knuckle belongs to, the segment before it, knuckle length in px)
JOINTS = [("neck", "body_1", 3.0), ("body_2", "body_1", 4.0), ("body_3", "body_2", 4.0), ("body_4", "body_3", 4.0),
          ("body_5", "body_4", 3.6), ("body_6", "body_5", 3.2), ("body_7", "body_6", 2.6), ("tail_tip", "body_7", 2.0)]
INSET = 0.04  # px in from the joint's cross-section on every side


def overlap(a, b):
    """The x/y box both cubes cover (they are centred on x = 0): (x0, x1, y0, y1), or None."""
    x0, x1 = max(a["origin"][0], b["origin"][0]), min(a["origin"][0] + a["size"][0], b["origin"][0] + b["size"][0])
    y0, y1 = max(a["origin"][1], b["origin"][1]), min(a["origin"][1] + a["size"][1], b["origin"][1] + b["size"][1])
    return (x0, x1, y0, y1) if x1 > x0 and y1 > y0 else None


def r(v):
    return round(v, 4) + 0.0


def main():
    with open(GEO) as f:
        text = f.read()
    data = json.loads(text)
    geo = data["minecraft:geometry"][0]
    bones = [b for b in geo["bones"] if not b["name"].endswith("_knuckle")]
    by = {b["name"]: b for b in bones}
    out = []
    for b in bones:
        out.append(b)
        for seg, prev, length in JOINTS:
            if b["name"] != seg:
                continue
            pz = b["pivot"][2]
            # The segment's two body cubes (wide-and-low, narrow-and-tall) against the previous segment's; the neck's
            # first cube is its throat-to-crest box.
            cubes = []
            for k in range(2):
                if k >= len(b["cubes"]) or k >= len(by[prev]["cubes"]):
                    continue
                mine, theirs = b["cubes"][k], by[prev]["cubes"][k]
                if mine.get("rotation") or theirs.get("rotation"):
                    continue
                box = overlap(mine, theirs)
                if box is None:
                    continue
                # Inset a hair, so no face of the knuckle lies in the plane of a segment's face (z-fighting at rest).
                x0, x1, y0, y1 = box[0] + INSET, box[1] - INSET, box[2] + INSET, box[3] - INSET
                cubes.append({"origin": [r(x0), r(y0), r(pz - length / 2)], "size": [r(x1 - x0), r(y1 - y0), r(length)],
                              "uv": mine["uv"]})
            if cubes:
                out.append({"name": seg + "_knuckle", "parent": seg, "pivot": list(b["pivot"]), "cubes": cubes})
    geo["bones"] = out
    with open(GEO, "w") as f:
        # Keep the file's layout: indented, the same as the hand-made original.
        json.dump(data, f, indent="\t")
    print("wyrm geo:", sum(1 for b in out if b["name"].endswith("_knuckle")), "knuckles")


if __name__ == "__main__":
    main()
