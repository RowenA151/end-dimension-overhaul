#!/usr/bin/env python3
"""Trial Core and Trial Vault: textures, block models and the drawn parts (Rowen, 2026-12-22: the middle ground between the
first, grand redesign and the plain vanilla-like blocks after it).

Both are one-block cages in the manner of vanilla's Trial Spawner and Vault, but built of real posts, bars and slabs
instead of one see-through cube. What follows the player looking at it (lights, shutters, doors, crystal) is a few small
models in greys, tinted and moved by client/TrialCoreRenderer and client/TrialVaultRenderer (anim/TrialPose).

Usage: python3 scripts/trial-visuals.py [assets-dir]   (default src/main/resources/assets/endoverhaul)
Writes textures/block/trial_{core,vault}_*.png, trial_{light,shell,shard}.png, models/block/trial_*.json and the two blockstates.
Do not hand-edit the generated files.
"""
import json
import os
import sys

from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/endoverhaul")
# 0-4 Void Slate, dark to light; a-e violet iron, dark to light; k the dark of a hole; L an unlit light; . see-through.
PALETTE = {"0": 0x14141F, "1": 0x20202F, "2": 0x2D2D44, "3": 0x3A3A58, "4": 0x4B4B70,
           "a": 0x241D33, "b": 0x382E4C, "c": 0x4D4066, "d": 0x665887, "e": 0x8676AB, "k": 0x0A0A12, "L": 0x3A3848}


def half(rows):
    """Each row is its left half; the right one mirrors it."""
    return [r + r[::-1] for r in rows]


CORE_SIDE = half([
    "eedddddd",
    "edbccccc",
    "cbaaaaaa",
    "db..c...",
    "db..c...",
    "dc..c...",
    "ec..d...",
    "ec..d...",
    "dc..c...",
    "cb..b...",
    "cb..b...",
    "cb..b...",
    "cbaaaaaa",
    "3c222222",
    "dc122222",
    "cb011111"])
CORE_TOP = half([
    "eedddddd",
    "edbccccc",
    "dbaaaaaa",
    "dcaddddd",
    "dcadbbbb",
    "dcadbccc",
    "dcadbcaa",
    "dcadbcaL"])
CORE_TOP += CORE_TOP[::-1]
BOTTOM = half(["11111111", "12222222", "12111111", "12100000", "12101111", "12101222", "12101211", "12101211"])
BOTTOM += BOTTOM[::-1]
# The shutters that close over the windows from the inside, a diamond of light in the middle.
SHUTTER = half([
    "cccccccc",
    "cccccccc",
    "cccccccc",
    "cddddddd",
    "cdcccccc",
    "cdcbbbba",
    "cdcbbbaL",
    "cdcbbaLL",
    "cbabbaLL",
    "cdcbbbaL",
    "cdcbbbba",
    "cdcccccc",
    "cbbbbbbb",
    "cccccccc",
    "cccccccc",
    "cccccccc"])
VAULT_SIDE = half([
    "34444444",
    "23333333",
    "12222222",
    "edaaaacb",
    "dca...cb",
    "dca...cb",
    "dca...cb",
    "ecbbbbdc",
    "dca...cb",
    "dca...cb",
    "dca...cb",
    "cba...cb",
    "cbaaaaaa",
    "2332LLLL",
    "1221LLLL",
    "00111111"])
VAULT_FRONT = half([
    "34444444",
    "23333333",
    "12222222",
    "eddaaaaa",
    "dcaaaaaa",
    "dcaaaaaa",
    "dcaaaaaa",
    "ecaaaaaa",
    "ecaaaaaa",
    "dcaaaaaa",
    "dcaaaaaa",
    "dcaaaaaa",
    "ccaaaaaa",
    "2332LLLL",
    "1221LLLL",
    "00111111"])
VAULT_TOP = half([
    "34444444",
    "43333333",
    "43222222",
    "432aaaaa",
    "432abbbc",
    "432abbbc",
    "432abbbd",
    "432accdL"])
VAULT_TOP += VAULT_TOP[::-1]
# A barred gate: what the vault may hold is seen through it.
VAULT_DOOR = half([
    "bbbbbbbb",
    "bbbbbbbb",
    "bbbbbbbb",
    "bbbdcccc",
    "bbbc....",
    "bbbc....",
    "bbbc....",
    "bbbc....",
    "bbbc....",
    "bbbedddd",
    "bbbcbbbL",
    "bbbcbbbL",
    "bbbaaaaa",
    "bbbbbbbb",
    "bbbbbbbb",
    "bbbbbbbb"])


def texture(name, rows):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), name
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c != ".":
                h = PALETTE[c]
                img.putpixel((x, y), (h >> 16, h >> 8 & 255, h & 255, 255))
    path = os.path.join(OUT, "textures/block", name + ".png")
    img.save(path)


def light():
    """The lights' greys: a 2x2 corner lamp (0, 0), a bar (0, 4), one crystal face (8, 0), plain white (0, 8)."""
    img = Image.new("RGBA", (16, 16), (255, 255, 255, 255))
    grey = {"w": 255, "l": 225, "m": 185, "d": 145}
    for ox, oy, rows in ((0, 0, ["wl", "lm"]), (0, 4, ["wwllllmm", "llmmmmdd"]), (8, 0, ["wwlm", "wllm", "llmd", "mmdd"])):
        for y, r in enumerate(rows):
            for x, c in enumerate(r):
                img.putpixel((ox + x, oy + y), (grey[c],) * 3 + (255,))
    img.save(os.path.join(OUT, "textures/block/trial_light.png"))


def shell():
    """The crystal's glass: an End Crystal's frame with one glint, see-through between."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if min(x, y, 15 - x, 15 - y) < 2 or (x // 3, y // 3) in ((1, 2), (2, 1)):
                img.putpixel((x, y), (225, 225, 225, 255) if x + y < 20 else (170, 170, 170, 255))
    img.save(os.path.join(OUT, "textures/block/trial_shell.png"))


def shard():
    """A wave crystal's greys: an upright shard, a bright edge down one side and paler toward its point (0, 9), the point (0, 8)."""
    img = Image.new("RGBA", (16, 16), (255, 255, 255, 255))
    for y in range(7):
        for x, c in enumerate((255, 215, 165)):
            img.putpixel((x, 9 + y), (c - 9 * y,) * 3 + (255,))
    img.putpixel((2, 11), (225,) * 3 + (255,))
    img.putpixel((0, 13), (150,) * 3 + (255,))
    img.save(os.path.join(OUT, "textures/block/trial_shard.png"))


def write(path, obj):
    path = os.path.join(OUT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=1)
        f.write("\n")


def cage(name, elements):
    tex = {k: "endoverhaul:block/" + name + "_" + k for k in ("side", "top")}
    tex["front"] = "endoverhaul:block/" + ("trial_vault_front" if name == "trial_vault" else "trial_core_side")
    tex["bottom"], tex["particle"] = "endoverhaul:block/trial_core_bottom", tex["side"]
    write("models/block/%s.json" % name, {"parent": "minecraft:block/block", "textures": tex, "elements": elements})


def solid(a, b, up="#side", down="#bottom", north="#front", skip=()):
    """A piece of the cage, painted by where it stands in the block; faces on the block's edge are culled there."""
    t = {"north": north, "south": "#side", "east": "#side", "west": "#side", "up": up, "down": down}
    top = a[1] >= 16  # stands on the block: no neighbour hides its sides, and they are painted like the block's top row
    edge = {"north": a[2] == 0, "south": b[2] == 16, "west": a[0] == 0, "east": b[0] == 16, "down": a[1] == 0, "up": b[1] == 16}
    u = {"north": (16 - b[0], 16 - a[0]), "south": (a[0], b[0]), "west": (a[2], b[2]), "east": (16 - b[2], 16 - a[2])}
    faces = {}
    for f, x in t.items():
        if f in skip:
            continue
        faces[f] = {"texture": x}
        if top and f in u:
            faces[f]["uv"] = [u[f][0], 0, u[f][1], b[1] - a[1]]
        elif edge[f]:
            faces[f]["cullface"] = f
    return {"from": list(a), "to": list(b), "faces": faces}


def turned(a, b):
    """The box and its three quarter turns about the block's middle."""
    out = []
    for _ in range(4):
        out.append((a, b))
        a, b = (16 - b[2], a[1], a[0]), (16 - a[2], b[1], b[0])
    return out


def part(name, elements, texture="trial_light"):
    write("models/block/%s.json" % name, {"parent": "minecraft:block/block", "textures": {
        "t": "endoverhaul:block/" + texture, "particle": "endoverhaul:block/" + texture}, "elements": elements})


def box(a, b, uv, faces=("north", "south", "east", "west", "up", "down"), tint=True):
    """An element; uv is one [u0, v0, u1, v1] for all its faces, or None to take them off its place in the block."""
    out = {}
    for f in faces:
        out[f] = {"texture": "#t"}
        if uv:
            out[f]["uv"] = list(uv)
        if tint:
            out[f]["tintindex"] = 0
    return {"from": list(a), "to": list(b), "faces": out}


SIDES = ("north", "south", "east", "west")
D = 0.1  # how far a light stands off the face it lies on
LAMP, BAR, FACET, WHITE = (0, 0, 2, 2), (0, 4, 8, 6), (8, 0, 12, 4), (2, 10, 6, 14)

for n, rows in (("trial_core_side", CORE_SIDE), ("trial_core_top", CORE_TOP), ("trial_core_bottom", BOTTOM), ("trial_core_shutter", SHUTTER),
                ("trial_vault_side", VAULT_SIDE), ("trial_vault_front", VAULT_FRONT), ("trial_vault_top", VAULT_TOP), ("trial_vault_door", VAULT_DOOR)):
    texture(n, rows)
light()
shell()
shard()

SLABS = [solid((0, 0, 0), (16, 3, 16), up="#bottom"), solid((0, 13, 0), (16, 16, 16), up="#top")]
ENDS = ("up", "down")  # of what stands between the slabs
core = SLABS + [solid(a, b, skip=ENDS) for a, b in turned((0, 3, 0), (2, 13, 2))]
for a, b in turned((4, 3, 1), (5, 13, 2)) + turned((11, 3, 1), (12, 13, 2)):
    core.append(solid(a, b, skip=ENDS))
HORNS = turned((0, 16, 0), (3, 17, 3))  # the lamps' sockets on the four top corners
core += [solid(a, b, up="#top", skip=("down",)) for a, b in HORNS]
cage("trial_core", core)

vault = SLABS + [solid(a, b, skip=ENDS) for a, b in turned((0, 3, 0), (3, 13, 3))]
for x in (1, 14):
    vault += [solid((x, 3, 6), (x + 1, 13, 10), skip=ENDS), solid((x, 8, 3), (x + 1, 9, 13), up="#bottom", skip=("north", "south"))]
vault += [solid((6, 3, 14), (10, 13, 15), north="#side", skip=ENDS), solid((3, 8, 14), (13, 9, 15), up="#bottom", north="#side", skip=("east", "west")),
          solid((2, 16, 2), (14, 17, 14), up="#top", skip=("down",))]  # a raised lid
cage("trial_vault", vault)


def halo(boxes, d):
    """Light round lamps: their boxes, grown, drawn faintly over what is behind."""
    return [box([v - d for v in a], [v + d for v in b], WHITE) for a, b in boxes]


lamps = turned((0.5, 17, 0.5), (2.5, 19, 2.5))
part("trial_core_lights", [box(a, b, LAMP, SIDES + ("up",)) for a, b in lamps] + [box((7, 16, 7), (9, 16 + D, 9), LAMP, ("up",))])
part("trial_core_halo", halo(lamps, 0.4))
# A wave's crystal, upright on the top plate, and the stub it leaves when its wave is beaten; the renderer sets one a wave.
STONE = (8, 0, 12, 4)
SHARD, POINT = (0, 9, 3, 16), (0, 8, 2, 9)
part("trial_core_crystal", [box((6.75, 16, 6.75), (9.25, 22.5, 9.25), SHARD), box((7.4, 22.5, 7.4), (8.6, 24, 8.6), POINT), box((9.25, 16, 7.2), (10.5, 18.5, 8.5), SHARD)], "trial_shard")
part("trial_core_stub", [box((6.5, 16, 6.5), (9.5, 16.7, 9.5), STONE), box((6.75, 16.7, 7), (7.75, 18, 8.2), STONE), box((8.2, 16.7, 7.8), (9.2, 17.4, 9.2), STONE)])
# One pixel row of the light that stands in the cage, just inside its bars.
part("trial_core_charge", [box((2.3, 3, 2.3), (13.7, 4, 13.7), WHITE, SIDES)])
part("trial_core_shutter", [box((2.2, 3, 2.2), (13.8, 13, 13.8), None, SIDES, tint=False)], "trial_core_shutter")
diamond = []
for x0, x1, y0, y1 in ((7, 9, 6, 10), (6, 7, 7, 9), (9, 10, 7, 9)):
    for a, b in turned((x0, y0, 2.2 - D), (x1, y1, 2.2)):
        f = "north" if b[2] == 2.2 else "west" if b[0] == 2.2 else "south" if abs(a[2] - 13.8) < 1e-6 else "east"
        diamond.append(box([round(v, 4) for v in a], [round(v, 4) for v in b], WHITE, (f,)))
part("trial_core_seal", diamond)
part("trial_crystal", [box((6, 6, 6), (10, 10, 10), FACET)])
part("trial_crystal_shell", [box((5, 5, 5), (11, 11, 11), (0, 0, 16, 16))], "trial_shell")

bars = turned((4, 1, -D), (12, 3, 0))
part("trial_vault_lights", [box((4, 1, -D), (12, 3, 0), BAR, ("north",)), box((4, 1, 16), (12, 3, 16 + D), BAR, ("south",)),
                            box((-D, 1, 4), (0, 3, 12), BAR, ("west",)), box((16, 1, 4), (16 + D, 3, 12), BAR, ("east",)),
                            box((7, 17, 7), (9, 17 + D, 9), LAMP, ("up",))])
part("trial_vault_halo", halo(bars, 0.3))
# The door's two leaves, each with half the lock.
for n, x0, x1, l0, l1 in (("right", 3, 8, 7, 8), ("left", 8, 13, 8, 9)):
    part("trial_vault_door_" + n, [box((x0, 3, 1), (x1, 13, 2), None, tint=False)], "trial_vault_door")
    part("trial_vault_lock_" + n, [box((l0, 4, 1 - D), (l1, 6, 1), WHITE, ("north",))])
write("blockstates/trial_core.json", {"variants": {"": {"model": "endoverhaul:block/trial_core"}}})
write("blockstates/trial_vault.json", {"variants": {
    "facing=" + f: dict({"model": "endoverhaul:block/trial_vault"}, **({"y": y} if y else {})) for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
