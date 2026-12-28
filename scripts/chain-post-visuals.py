#!/usr/bin/env python3
"""Chain Post (jaws, Rowen's pick 2026-12-28): textures and the block/item models.

The post is the dragon's anchor: a squat Void Slate plinth, a dark anchor stone with violet veins that breathe (an
animated full-bright overlay) and an iron lid. Four iron jaws stand on the lid, shut over a heart crystal; they are not
in the block model: ChainPostRenderer draws them so they can move (see anim/ChainPostMotion). The item model is the
block with the jaws shut.

Usage: python3 scripts/chain-post-visuals.py [assets-dir]   (default src/main/resources/assets/endoverhaul)
Writes textures/block/chain_post_*.png (+ the vein overlay's .mcmeta), models/block/chain_post.json and
models/item/chain_post.json. Do not hand-edit the generated files.
"""
import json
import math
import os
import sys

from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/endoverhaul")
TEX = os.path.join(OUT, "textures/block")
MOD = os.path.join(OUT, "models/block")
ITEM = os.path.join(OUT, "models/item")
LIGHT = {"block_light": 15, "sky_light": 15}


def hexc(h, a=255):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)


def noise(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def pick(ramp, v):
    return ramp[max(0, min(len(ramp) - 1, int(v * len(ramp))))]


STONE = [hexc(0x1e1a29), hexc(0x262133), hexc(0x2e283d), hexc(0x373048), hexc(0x423a55)]
IRON = [hexc(0x2e2640), hexc(0x403656), hexc(0x52466d), hexc(0x665887), hexc(0x8676ab)]
VEIN = hexc(0x0e0a14)
GLOW = [hexc(0x7d3fc4), hexc(0xb86bff), hexc(0xe7b0ff), hexc(0xfbe6ff)]

# The vein channels on the anchor stone's sides: (x, y) pixels, as a crack climbing the face. Same on every face; the
# stone's UV is offset per face in the model, so the four sides don't line up.
VEINS = [(4, 15), (4, 14), (5, 13), (5, 12), (5, 11), (4, 10), (4, 9), (3, 8), (11, 15), (11, 14), (11, 13), (10, 12),
         (10, 11), (11, 10), (12, 9), (12, 8), (5, 9), (6, 8), (10, 13), (9, 14)]
HOT = {(4, 12), (5, 12), (11, 13), (10, 12), (4, 9)}  # brightest knots


def stone():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = 0.15 + 0.55 * noise(x // 2, y // 2, 3) + 0.3 * noise(x, y, 4)
            if y in (7, 8) and noise(x, 0, 9) > 0.35:  # a faint seam
                v *= 0.6
            img.putpixel((x, y), pick(STONE, v))
    for x, y in VEINS:
        img.putpixel((x, y), VEIN)
        for dx, dy in ((1, 0), (-1, 0)):
            q = (x + dx, y + dy)
            if 0 <= q[0] < 16 and q not in VEINS and noise(q[0], q[1], 11) > 0.5:
                img.putpixel(q, STONE[0])
    return img


def veins():
    """The breathing overlay: four frames, dim to bright, interpolated."""
    strip = Image.new("RGBA", (16, 64))
    for f, lvl in enumerate((0, 1, 2, 1)):
        for x, y in VEINS:
            g = min(3, lvl + (1 if (x, y) in HOT else 0))
            strip.putpixel((x, y + 16 * f), GLOW[g])
    return strip


def iron():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = 0.3 + 0.35 * noise(x, y // 3, 21) + 0.15 * (1 - y / 15)
            img.putpixel((x, y), pick(IRON, v))
    for x in range(16):  # rolled edges
        img.putpixel((x, 0), IRON[3])
        img.putpixel((x, 15), IRON[0])
    for x in (2, 7, 13):  # rivets
        for y in (4, 11):
            img.putpixel((x, y), IRON[4])
            img.putpixel((x + 1, y + 1), IRON[0])
    return img


def top():
    img = iron()
    for y in range(16):
        for x in range(16):
            if 4 <= x <= 11 and 4 <= y <= 11:
                edge = x in (4, 11) or y in (4, 11)
                img.putpixel((x, y), IRON[1] if edge else (hexc(0x3a1f5c) if 6 <= x <= 9 and 6 <= y <= 9 else VEIN))
    return img


def chain():
    """Chain strips (u 0..3 face-on links, u 3..6 the crossed plane, offset half a link) over v 0..24, the heart crystal
    face at u 8..16 v 0..8 and its glass shell at u 8..16 v 8..16, both again in grey at v 16..32. 16x32 on the block atlas."""
    img = Image.new("RGBA", (16, 32), (0, 0, 0, 0))
    dark, mid, hi = hexc(0x4a3e66), hexc(0x7d6da6), hexc(0xbcaee0)

    def ring(u0, v0, last):
        # a link seen face-on: a 3x6 loop with a 1x4 hole
        for v in range(v0, min(v0 + 6, 24 if not last else 25)):
            for u in range(u0, u0 + 3):
                inner = u == u0 + 1 and v0 < v < v0 + 5
                if inner:
                    continue
                c = mid
                if u == u0 or v == v0:
                    c = hi
                if u == u0 + 2 or v == v0 + 5:
                    c = dark
                img.putpixel((u, v), c)

    def bar(u0, v0, v1):
        # the crossed link seen edge-on: a 1px rod down the middle
        for v in range(v0, min(v1, 24)):
            img.putpixel((u0 + 1, v), mid if v % 2 == 0 else dark)

    for k in range(3):
        ring(0, 8 * k, k == 2)
        bar(0, 8 * k + 5, 8 * k + 9)
        bar(3, 8 * k, 8 * k + 4)
        if 8 * k + 4 < 24:
            ring(3, 8 * k + 4, False)
    for v in range(24):
        for u in range(6):
            p = img.getpixel((u, v))
            if p[3] and v >= 18:  # the end link darker: it frays into the air
                img.putpixel((u, v), tuple(int(c * 0.8) for c in p[:3]) + (255,))
    # heart crystal face
    for v in range(8):
        for u in range(8):
            d = max(abs(u - 3.5), abs(v - 3.5))
            c = hexc(0xfbe6ff) if d < 1.2 else hexc(0xe2a2ff) if d < 2.2 else hexc(0xb25cf0) if d < 3.2 else hexc(0x7a32c0)
            if (u, v) in ((2, 1), (1, 2)):
                c = hexc(0xffffff)
            img.putpixel((8 + u, v), c)
    # glass shell
    for v in range(8):
        for u in range(8):
            edge = u in (0, 7) or v in (0, 7)
            img.putpixel((8 + u, 8 + v), hexc(0xe9c8ff, 210) if edge else hexc(0xc98cff, 46))
    # both again without their colour (v 16..32), for the renderer to tint: violet at rest, gold after a flier
    for v in range(8):
        for u in range(8):
            r, g, b, _ = img.getpixel((8 + u, v))
            l = min(255, int((r * 0.3 + g * 0.5 + b * 0.2) * 1.25 + 40))
            img.putpixel((8 + u, 16 + v), (l, l, l, 255))
            img.putpixel((8 + u, 24 + v), (255, 255, 255, img.getpixel((8 + u, 8 + v))[3]))
    return img


def face(uv, tex, cull=None, **kw):
    f = {"uv": uv, "texture": tex}
    if cull:
        f["cullface"] = cull
    f.update(kw)
    return f


def box(frm, to, faces, **extra):
    e = {"from": frm, "to": to, "faces": faces}
    e.update(extra)
    return e


def anchor_elements():
    els = []
    # plinth: Void Slate, the mod's own stone
    els.append(box([1, 0, 1], [15, 3, 15], {
        **{d: face([1, 13, 15, 16], "#plinth") for d in ("north", "east", "south", "west")},
        "up": face([1, 1, 15, 15], "#plinth"), "down": face([1, 1, 15, 15], "#plinth", "down")}))
    # the anchor stone
    els.append(box([2, 3, 2], [14, 8, 14], {
        "north": face([2, 8, 14, 13], "#stone"), "east": face([1, 9, 13, 14], "#stone"),
        "south": face([3, 8, 15, 13], "#stone"), "west": face([2, 10, 14, 15], "#stone"),
        "up": face([2, 2, 14, 14], "#stone")}))
    # its veins, full-bright, breathing (animated texture), just proud of the stone
    els.append(box([1.98, 3, 1.98], [14.02, 8, 14.02], {
        "north": face([2, 8, 14, 13], "#vein"), "east": face([1, 9, 13, 14], "#vein"),
        "south": face([3, 8, 15, 13], "#vein"), "west": face([2, 10, 14, 15], "#vein")}, shade=False, neoforge_data=dict(LIGHT)))
    # the lid the jaws stand on, with the socket they close over
    els.append(box([1.5, 7.5, 1.5], [14.5, 9, 14.5], {
        **{d: face([1.5, 4, 14.5, 5.5], "#iron") for d in ("north", "east", "south", "west")},
        "up": face([1.5, 1.5, 14.5, 14.5], "#top"), "down": face([1.5, 1.5, 14.5, 14.5], "#iron")}))
    return els


def still_jaws():
    """The item's jaws, shut: sizes and places are ChainPostRenderer's; a model turns at most 45 degrees, which is about it."""
    els = []

    def part(side, w, y0, y1, r0, r1, u, v, tex, turn=None, **kw):
        # one box of a jaw: w wide, from y0 to y1, r0 to r1 out from the middle, on the side it stands
        lo, hi = 8 - w / 2, 8 + w / 2
        a, b = (8 + r0, 8 + r1) if side in "se" else (8 - r1, 8 - r0)
        z = side in "ns"
        faces = {d: face([u, v, u + (w if (d in ("north", "south")) == z else r1 - r0), v + y1 - y0], tex) for d in ("north", "east", "south", "west")}
        faces["up"] = faces["down"] = face([u, v, u + (w if z else r1 - r0), v + (r1 - r0 if z else w)], tex)
        e = box([lo, y0, a] if z else [a, y0, lo], [hi, y1, b] if z else [b, y1, hi], faces, **kw)
        if turn:
            o = 8 + 4.8 if side in "se" else 8 - 4.8
            e["rotation"] = {"origin": [8, 16.2, o] if z else [o, 16.2, 8], "axis": "x" if z else "z", "angle": turn if side in "ne" else -turn}
        els.append(e)

    for side in "nesw":
        part(side, 7.6, 9.2, 16.2, 3.8, 5.8, 0, 4, "#iron")
        part(side, 9, 8.4, 10, 3.5, 6.1, 0, 0, "#iron")
        part(side, 1.2, 11.1, 15.1, 5.67, 5.97, 10, 1, "#chain", shade=False, neoforge_data=dict(LIGHT))
        part(side, 6.4, 16.2, 22.2, 3.8, 5.8, 0, 0, "#iron", turn=45)
        part(side, 3, 22.2, 24.6, 3.8, 5.8, 2, 0, "#iron", turn=45)
    # the crystal, seen through the gaps
    els.append(box([5.5, 11, 5.5], [10.5, 16, 10.5], {d: face([8, 0, 16, 4], "#chain") for d in ("north", "east", "south", "west", "up", "down")},
                   rotation={"origin": [8, 13.5, 8], "axis": "y", "angle": 45}, shade=False, neoforge_data=dict(LIGHT)))
    return els


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def main():
    os.makedirs(TEX, exist_ok=True)
    stone().save(os.path.join(TEX, "chain_post_stone.png"))
    veins().save(os.path.join(TEX, "chain_post_vein.png"))
    with open(os.path.join(TEX, "chain_post_vein.png.mcmeta"), "w") as f:
        # A slow breath, not a flicker: ~3.5 s round, never in step with the heart's beat.
        json.dump({"animation": {"interpolate": True, "frames": [
            {"index": 0, "time": 22}, {"index": 1, "time": 14}, {"index": 2, "time": 12}, {"index": 3, "time": 22}]}}, f, indent=2)
        f.write("\n")
    iron().save(os.path.join(TEX, "chain_post_iron.png"))
    top().save(os.path.join(TEX, "chain_post_top.png"))
    chain().save(os.path.join(TEX, "chain_post_chain.png"))
    textures = {"plinth": "endoverhaul:block/polished_void_slate", "stone": "endoverhaul:block/chain_post_stone",
                "vein": "endoverhaul:block/chain_post_vein", "iron": "endoverhaul:block/chain_post_iron",
                "top": "endoverhaul:block/chain_post_top", "particle": "endoverhaul:block/chain_post_stone"}
    credit = "End Overhaul (scripts/chain-post-visuals.py)"
    write_json(os.path.join(MOD, "chain_post.json"), {"credit": credit, "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                                                       "textures": textures, "elements": anchor_elements()})
    write_json(os.path.join(ITEM, "chain_post.json"), {
        "credit": credit, "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
        "textures": {**textures, "chain": "endoverhaul:block/chain_post_chain"},
        "elements": anchor_elements() + still_jaws(),
        "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -2, 0], "scale": [0.55, 0.55, 0.55]},
                    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.25, 0.25, 0.25]},
                    "fixed": {"rotation": [0, 0, 0], "translation": [0, -2, 0], "scale": [0.45, 0.45, 0.45]}}})
    print("written under", OUT)


if __name__ == "__main__":
    main()
