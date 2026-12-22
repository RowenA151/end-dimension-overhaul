#!/usr/bin/env python3
"""Trial Core and Trial Vault, toned down to vanilla (Rowen, 2026-12-22): textures, block models and the drawn parts.

Both are plain full blocks built like vanilla's Trial Spawner and Vault: one 16x16 cage with see-through windows and its
inner faces. What follows the player looking at it (lights, shutters, door, crystal) is a few small models in greys,
tinted and moved by client/TrialCoreRenderer and client/TrialVaultRenderer (anim/TrialPose).

Usage: python3 scripts/trial-visuals.py [assets-dir]   (default src/main/resources/assets/endoverhaul)
Writes textures/block/trial_{core,vault}_*.png, trial_light.png, models/block/trial_*.json and the two blockstates.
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
    "LLcddddd",
    "LLbccccc",
    "cbaaaaaa",
    "db...c..",
    "db...c..",
    "dba..c..",
    "dcba.b..",
    "edcbab..",
    "dcbaab..",
    "cba..b..",
    "cb...b..",
    "cb...b..",
    "cbaaaaaa",
    "3c222222",
    "LL1kkkkk",
    "LL011111"])
CORE_TOP = half([
    "LLcddddd",
    "LLbccccc",
    "cbaaaaaa",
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
    "dbaaaaaa",
    "db....cb",
    "db....cb",
    "db....cb",
    "dcbbbbdc",
    "db....cb",
    "db....cb",
    "db....cb",
    "cb....cb",
    "cbaaaaaa",
    "2332LLLL",
    "1221LLLL",
    "00111111"])
VAULT_FRONT = half([
    "34444444",
    "23333333",
    "12222222",
    "eddddddd",
    "dca.....",
    "dca.....",
    "dca.....",
    "eca.....",
    "eca.....",
    "dca.....",
    "dca.....",
    "dca.....",
    "cccccccc",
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
VAULT_DOOR = half([
    "bbbbbbbb",
    "bbbbbbbb",
    "bbbbbbbb",
    "bbbbbbbb",
    "bbbccccc",
    "bbbcbbbb",
    "bbbcbded",
    "bbbcbdLL",
    "bbbcbdLL",
    "bbbcbdLk",
    "bbbcbbdd",
    "bbbaaaaa",
    "bbbbbbbb",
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


def write(path, obj):
    path = os.path.join(OUT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=1)
        f.write("\n")


def cage(name, side, front, top):
    t = {"side": side, "front": front, "top": top, "bottom": "trial_core_bottom"}
    tex = {k: "endoverhaul:block/" + v for k, v in t.items()}
    tex["particle"] = tex["side"]
    sides = {"north": "#front", "east": "#side", "south": "#side", "west": "#side", "up": "#top", "down": "#bottom"}
    write("models/block/%s.json" % name, {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tex, "elements": [
        {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"uv": [0, 0, 16, 16], "texture": s, "cullface": f} for f, s in sides.items()}},
        # the inside: the same faces turned in, over a floor level with the base
        {"from": [15.998, 3.002, 0.002], "to": [0.002, 15.998, 15.998],
         "faces": {f: {"uv": [16, 0, 0, 16 if f == "up" else 13] if f != "down" else [0, 0, 16, 16], "texture": s} for f, s in sides.items()}}]})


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
D = 0.05  # how far a light stands off the face it lies on
LAMP, BAR, FACET, WHITE = (0, 0, 2, 2), (0, 4, 8, 6), (8, 0, 12, 4), (2, 10, 6, 14)

for n, rows in (("trial_core_side", CORE_SIDE), ("trial_core_top", CORE_TOP), ("trial_core_bottom", BOTTOM), ("trial_core_shutter", SHUTTER),
                ("trial_vault_side", VAULT_SIDE), ("trial_vault_front", VAULT_FRONT), ("trial_vault_top", VAULT_TOP), ("trial_vault_door", VAULT_DOOR)):
    texture(n, rows)
light()

cage("trial_core", "trial_core_side", "trial_core_side", "trial_core_top")
cage("trial_vault", "trial_vault_side", "trial_vault_front", "trial_vault_top")

corners = [(x, y, z) for x in (0, 14) for y in (0, 14) for z in (0, 14)]
part("trial_core_lights", [box([v - D if v == 0 else v for v in c], [v + 2 + (D if v == 14 else 0) for v in c], LAMP,
                               ("west" if c[0] == 0 else "east", "north" if c[2] == 0 else "south") + (("up",) if c[1] == 14 else ())) for c in corners]
     + [box((7, 16, 7), (9, 16 + D, 9), LAMP, ("up",))])
# One wave's lamp on the north side, centred on x = 8 in the base's channel.
part("trial_core_lamp", [box((7, 1, -D), (9, 2, 0), WHITE, ("north",))])
part("trial_core_shutter", [box((1, 3, 1), (15, 13, 15), None, SIDES, tint=False)], "trial_core_shutter")
diamond = []
for x0, x1, y0, y1 in ((7, 9, 6, 10), (6, 7, 7, 9), (9, 10, 7, 9)):
    diamond += [box((x0, y0, 1 - D), (x1, y1, 1), WHITE, ("north",)), box((x0, y0, 15), (x1, y1, 15 + D), WHITE, ("south",)),
                box((1 - D, y0, x0), (1, y1, x1), WHITE, ("west",)), box((15, y0, x0), (15 + D, y1, x1), WHITE, ("east",))]
part("trial_core_seal", diamond)
part("trial_crystal", [box((6, 6, 6), (10, 10, 10), FACET)])

part("trial_vault_lights", [box((4, 1, -D), (12, 3, 0), BAR, ("north",)), box((4, 1, 16), (12, 3, 16 + D), BAR, ("south",)),
                            box((-D, 1, 4), (0, 3, 12), BAR, ("west",)), box((16, 1, 4), (16 + D, 3, 12), BAR, ("east",)),
                            box((7, 16, 7), (9, 16 + D, 9), LAMP, ("up",))])
part("trial_vault_door", [box((2.5, 3.5, 0.5), (13.5, 12.5, 1.5), None, ("north", "south", "up"), tint=False)], "trial_vault_door")
part("trial_vault_lock", [box((6, 7, 0.5 - D), (10, 9, 0.5), WHITE, ("north",)), box((6, 6, 0.5 - D), (7, 7, 0.5), WHITE, ("north",)),
                          box((9, 6, 0.5 - D), (10, 7, 0.5), WHITE, ("north",))])
write("blockstates/trial_core.json", {"variants": {"": {"model": "endoverhaul:block/trial_core"}}})
write("blockstates/trial_vault.json", {"variants": {
    "facing=" + f: dict({"model": "endoverhaul:block/trial_vault"}, **({"y": y} if y else {})) for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
