#!/usr/bin/env python3
"""What falls off one of the Stilled (stilled/CastOff): its collar, shackles, hod and the block it carries, each its own
root bone set down on the floor round the origin, cut from its model and wearing its texture. Run after stilled.py, from
the repo root: python3 scripts/models/stilled_irons.py
"""
import copy
import json

GEO = "src/main/resources/assets/endoverhaul/geo/"
# bone: (its bones, what the origin is in the model: x, y, z)
PARTS = {
    "collar": (("collar", "chain_1", "chain_2"), (0, 27.7, -2.05)),
    "shackle_left": (("shackle_left",), (8.6, 9.6, 0)),
    "shackle_right": (("shackle_right",), (-8.6, 9.6, 0)),
    "hod": (("hod", "hod_stack"), (0, 18.5, 4.1)),
    "load": (("load",), (0, 16, -9.4)),
}

model = json.load(open(GEO + "stilled.geo.json"))
geo = model["minecraft:geometry"][0]
bones = {b["name"]: b for b in geo["bones"]}
out = []
for part, (names, at) in PARTS.items():
    for n in names:
        b = copy.deepcopy(bones[n])
        b.pop("rotation", None)
        if n == part:
            b.pop("parent", None)
        b["pivot"] = [round(p - a, 3) for p, a in zip(b["pivot"], at)]
        # the end that hung from a shackle broke off; the leash lies out along the floor
        b["cubes"] = [c for c in b.get("cubes", []) if not (part.startswith("shackle") and c["origin"][1] < at[1])]
        for c in b["cubes"]:
            c["origin"] = [round(p - a, 3) for p, a in zip(c["origin"], at)]
            if "pivot" in c:
                c["pivot"] = [round(p - a, 3) for p, a in zip(c["pivot"], at)]
        if n == "chain_1":
            b["pivot"][1] = 0.6
            for k in b["cubes"]:
                k["origin"][1] += 0.6 + 0.1
            b["rotation"] = [88, 0, 0]
        if n == "chain_2":
            b["pivot"][1] += 0.7
            for k in b["cubes"]:
                k["origin"][1] += 0.7
            b["rotation"] = [0, 0, 14]
        out.append(b)
geo["description"].update(identifier="geometry.stilled_irons", visible_bounds_width=2, visible_bounds_height=2, visible_bounds_offset=[0, 0.5, 0])
geo["bones"] = out
json.dump(model, open(GEO + "stilled_irons.geo.json", "w"), separators=(",", ":"))
