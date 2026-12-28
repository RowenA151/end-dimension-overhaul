#!/usr/bin/env python3
"""What falls off a Custodian (custodian/FallenPlate): each of its plates its own root bone, cut from its model, wearing
its texture and laid flat on the floor round the origin, its good side up. Run after custodian.py, from the repo root:
python3 scripts/models/custodian_plates.py
"""
import copy
import json

GEO = "src/main/resources/assets/endoverhaul/geo/"
# How each lies: tipped forward (its front face down turned up), tipped back, or rolled over on its side (the pauldrons and the crown).
FRONT = ("plate_shin_left", "plate_shin_right", "plate_tabard", "plate_hip_left", "plate_hip_right", "plate_chest_left", "plate_chest_right")
BACK = ("plate_back",)

model = json.load(open(GEO + "custodian.geo.json"))
geo = model["minecraft:geometry"][0]
out = []
for bone in geo["bones"]:
    name = bone["name"]
    if not name.startswith("plate_"):
        continue
    b = copy.deepcopy(bone)
    b.pop("parent", None)
    lo = [min(c["origin"][i] for c in b["cubes"]) for i in range(3)]
    hi = [max(c["origin"][i] + c["size"][i] for c in b["cubes"]) for i in range(3)]
    mid = [(a + z) / 2 for a, z in zip(lo, hi)]
    # the point of it that comes to lie on the origin: the middle of its inner face, or of its underside
    at = [mid[0], mid[1], hi[2]] if name in FRONT else [mid[0], mid[1], lo[2]] if name in BACK else [hi[0], mid[1], mid[2]]
    b["pivot"] = [0, 0, 0]
    b["rotation"] = [90, 0, 0] if name in FRONT else [-90, 0, 0] if name in BACK else [0, 0, 90]
    for c in b["cubes"]:
        c["origin"] = [round(p - a, 3) for p, a in zip(c["origin"], at)]
        if "pivot" in c:
            c["pivot"] = [round(p - a, 3) for p, a in zip(c["pivot"], at)]
    out.append(b)
geo["description"].update(identifier="geometry.custodian_plates", visible_bounds_width=2, visible_bounds_height=2, visible_bounds_offset=[0, 0.5, 0])
geo["bones"] = out
json.dump(model, open(GEO + "custodian_plates.geo.json", "w"), separators=(",", ":"))
