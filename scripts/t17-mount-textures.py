"""Mount textures (T17): the Chorus Saddle and Tether Lead items, and the saddle overlays drawn over the Void Drifter
and the Vaulter (painted onto the faces of their saddle bones, read from the geo models, so they follow the UVs).

Usage: python3 scripts/t17-mount-textures.py   (from the repository root)
"""
import json
import math
from PIL import Image

ASSETS = "src/main/resources/assets/endoverhaul"

# Chorus-husk leather: purple hide with pale husk trim and end-rod white fittings.
HIDE = (107, 76, 125, 255)
HIDE_DARK = (72, 50, 88, 255)
HIDE_LIGHT = (140, 104, 160, 255)
HUSK = (222, 206, 232, 255)
HUSK_DARK = (176, 152, 194, 255)
ROD = (244, 240, 255, 255)
CLEAR = (0, 0, 0, 0)


def saddle_item():
    im = Image.new("RGBA", (16, 16), CLEAR)
    px = im.load()
    # The seat: a rounded slab, pale husk cantle at the back and pommel at the front.
    rows = {3: (5, 10), 4: (3, 12), 5: (2, 13), 6: (2, 13), 7: (2, 13), 8: (3, 12), 9: (4, 11)}
    for y, (a, b) in rows.items():
        for x in range(a, b + 1):
            edge = x in (a, b) or y in (3, 9)
            px[x, y] = HIDE_DARK if edge else (HIDE_LIGHT if y == 4 else HIDE)
    for x in range(5, 11):
        px[x, 3] = HUSK
    for x in (2, 13):
        for y in (5, 6, 7):
            px[x, y] = HUSK_DARK
    # Stitching along the seat.
    for x in range(4, 12, 2):
        px[x, 6] = HUSK_DARK
    # Straps down to end-rod stirrups.
    for y in range(10, 13):
        px[4, y] = HIDE_DARK
        px[11, y] = HIDE_DARK
    for x in (3, 4, 5):
        px[x, 13] = ROD
    for x in (10, 11, 12):
        px[x, 13] = ROD
    px[3, 12] = px[5, 12] = px[10, 12] = px[12, 12] = ROD
    im.save(f"{ASSETS}/textures/item/chorus_saddle.png")


def tether_item():
    im = Image.new("RGBA", (16, 16), CLEAR)
    px = im.load()
    rope = (150, 112, 176, 255)
    rope_dark = (92, 64, 112, 255)
    rope_light = (196, 166, 218, 255)
    # A coil: a ring of rope, thicker on its lower side, as vanilla's lead.
    cx, cy = 7.0, 7.0
    for y in range(16):
        for x in range(16):
            dx, dy = (x - cx) / 5.2, (y - cy) / 4.2
            r = math.hypot(dx, dy)
            if 0.72 <= r <= 1.08:
                px[x, y] = rope_light if dy < -0.2 and r < 0.9 else rope
            elif 1.08 < r <= 1.24 or 0.6 <= r < 0.72:
                px[x, y] = rope_dark
    # The tail down to a set ender pearl (teal) at the end.
    for i in range(4):
        px[11 + i // 2, 11 + i] = rope
        px[12 + i // 2, 11 + i] = rope_dark
    pearl = [(13, 13, (40, 120, 110, 255)), (14, 13, (60, 160, 140, 255)), (13, 14, (28, 90, 84, 255)), (14, 14, (40, 120, 110, 255))]
    for x, y, c in pearl:
        px[x, y] = c
    px[14, 13] = (150, 230, 210, 255)
    # A pale wyrm-scale band where the coil is bound.
    for y in (5, 6, 7, 8):
        px[2, y] = HUSK
        px[3, y] = HUSK_DARK
    im.save(f"{ASSETS}/textures/item/tether_lead.png")


def faces(model, picks):
    """The UV rectangles of the picked (bone, cube index, face) of a geo model, and every face rect (for overlaps)."""
    geo = json.load(open(f"{ASSETS}/geo/{model}.geo.json"))["minecraft:geometry"][0]
    w, h = geo["description"]["texture_width"], geo["description"]["texture_height"]
    picked, everything = [], []
    for bone in geo["bones"]:
        for ci, cube in enumerate(bone.get("cubes", [])):
            uv = cube["uv"]
            for face, f in uv.items():
                u, v = f["uv"]
                su, sv = f["uv_size"]
                rect = (min(u, u + su), min(v, v + sv), max(u, u + su), max(v, v + sv))
                key = (bone["name"], ci, face)
                everything.append((key, rect))
                if key in picks:
                    picked.append((key, rect, picks[key]))
    return (w, h), picked, everything


def paint(model, picks):
    (w, h), picked, everything = faces(model, picks)
    assert len(picked) == len(picks), f"{model}: missing faces {set(picks) - {p[0] for p in picked}}"
    keys = {p[0] for p in picked}
    for key, rect, _ in picked:
        for other, orect in everything:
            if other in keys:
                continue
            ix = min(rect[2], orect[2]) - max(rect[0], orect[0])
            iy = min(rect[3], orect[3]) - max(rect[1], orect[1])
            assert ix <= 0 or iy <= 0, f"{model}: {key} shares texture with {other}"
    im = Image.new("RGBA", (w, h), CLEAR)
    px = im.load()
    for key, (u0, v0, u1, v1), kind in picked:
        x0, y0, x1, y1 = int(math.floor(u0)), int(math.floor(v0)), int(math.ceil(u1)), int(math.ceil(v1))
        fw, fh = x1 - x0, y1 - y0
        for y in range(y0, y1):
            for x in range(x0, x1):
                i, j = x - x0, y - y0
                if kind == "seat":
                    edge = i == 0 or j == 0 or i == fw - 1 or j == fh - 1
                    stitch = (i == 1 or i == fw - 2 or j == 1 or j == fh - 2) and (i + j) % 2 == 0 and not edge
                    c = HUSK if edge else (HUSK_DARK if stitch else HIDE)
                elif kind == "flap":
                    # The seat's sides: hide with a pale husk trim along the top.
                    c = HUSK if j == 0 else (HIDE_DARK if j == fh - 1 else HIDE)
                elif kind == "girth":
                    # A strap under the belly, down the middle of the side, ending in an end-rod buckle.
                    mid = fw / 2.0
                    if abs(i + 0.5 - mid) > 1.0:
                        continue
                    c = ROD if j in (fh // 2, fh // 2 + 1) else HIDE_DARK
                else:
                    raise ValueError(kind)
                px[x, y] = c
    im.save(f"{ASSETS}/textures/entity/{model}_saddle.png")


saddle_item()
tether_item()
# The Vaulter's rider sits on the plate of its middle segment (seg_mid cube 1); the girth runs down its sides.
paint("vaulter", {
    ("seg_mid", 1, "up"): "seat",
    ("seg_mid", 1, "east"): "flap",
    ("seg_mid", 1, "west"): "flap",
    ("seg_mid", 1, "north"): "flap",
    ("seg_mid", 1, "south"): "flap",
    ("seg_mid", 0, "east"): "girth",
    ("seg_mid", 0, "west"): "girth",
})
# A large Drifter's rider sits over its second body segment.
paint("void_drifter", {
    ("body_2", 0, "up"): "seat",
    ("body_2", 0, "east"): "girth",
    ("body_2", 0, "west"): "girth",
})
