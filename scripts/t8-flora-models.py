#!/usr/bin/env python3
"""T8: the flora and set-piece models from the 2026-12-16 mock-ups, as the mod's default block models.

Usage: python3 scripts/t8-flora-models.py <mockups-v2/source dir>
Reads the mock-ups' Java block models (models/) and textures (tex/) and writes, under src/main/resources/assets/endoverhaul:
  - Domain Coral, coral fans (floor and a wall version built from the floor fan), Breathbloom (shut/open), Grove Sprout,
    plus bleached coral/fans (greyed texture, no glow);
  - the Chain Post (one model; its links glow through NeoForge light data and a 3-frame animated texture walks the lit
    links up each chain, so it flickers with no block-state change or client tick);
  - the Rift Gate (core frame + glowing rim, a black window the block entity renderer fills with the End-portal stars;
    crack stages 1-3 drawn on the frame; chained halves lose the glow and get a chain cross over each window).
The old flat models go to the optional built-in pack resourcepacks/flat_flora.
"""
import json
import os
import random
import sys

from PIL import Image, ImageEnhance

SRC = sys.argv[1] if len(sys.argv) > 1 else "/mnt/project-files/ecosystem-qa-2026-12-16/mockups-v2/source"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "endoverhaul")
MODELS = os.path.join(ASSETS, "models", "block")
TEX = os.path.join(ASSETS, "textures", "block")
FLAT = os.path.join(ROOT, "resourcepacks", "flat_flora", "assets", "endoverhaul", "models", "block")
LIGHT = {"block_light": 15, "sky_light": 15}


def load_model(name):
    with open(os.path.join(SRC, "models", name + ".json")) as f:
        return json.load(f)


def tex(name):
    return Image.open(os.path.join(SRC, "tex", name + ".png")).convert("RGBA")


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def save(img, name):
    img.save(os.path.join(TEX, name + ".png"))


def model(elements, textures, texture_size=None, ao=None):
    m = {"credit": "End Overhaul (from the 2026-12-16 mock-ups; scripts/t8-flora-models.py)"}
    if ao is not None:
        m["ambientocclusion"] = ao
    m["render_type"] = "minecraft:cutout"
    if texture_size:
        m["texture_size"] = texture_size
    m["textures"] = textures
    m["elements"] = elements
    return m


def no_glow(elements):
    out = json.loads(json.dumps(elements))
    for e in out:
        if e.pop("neoforge_data", None) is not None:
            e["shade"] = True
    return out


def bleach(img):
    """Dead coral: greyed and a little lighter, the cyan tips gone pale."""
    grey = ImageEnhance.Color(img).enhance(0.12)
    return ImageEnhance.Brightness(grey).enhance(1.15)


def flat_pack(name, parent, key, texture):
    write_json(os.path.join(FLAT, name + ".json"),
               {"parent": parent, "render_type": "minecraft:cutout", "textures": {key: texture}})


# ---------------------------------------------------------------- flora
def flora():
    simple = {
        "domain_coral": "domain_coral_3d",
        "domain_coral_fan": "domain_coral_fan_3d",
        "breathbloom": "breathbloom_closed_3d",
        "breathbloom_open": "breathbloom_open_3d",
        "grove_sprout": "grove_sprout_3d",
    }
    for block, mock in simple.items():
        m = load_model(mock)
        write_json(os.path.join(MODELS, block + ".json"),
                   model(m["elements"], {"0": "endoverhaul:block/" + mock, "particle": "endoverhaul:block/" + block}, m["texture_size"], ao=False))
        save(tex(mock), mock)
    # Bleached coral and fan: the same shapes, greyed, no glow.
    for block, mock in {"bleached_domain_coral": "domain_coral_3d", "bleached_domain_coral_fan": "domain_coral_fan_3d"}.items():
        m = load_model(mock)
        name = "bleached_" + mock
        save(bleach(tex(mock)), name)
        write_json(os.path.join(MODELS, block + ".json"),
                   model(no_glow(m["elements"]), {"0": "endoverhaul:block/" + name, "particle": "endoverhaul:block/" + block}, m["texture_size"], ao=False))
    # Wall fans: the floor fan's two blades, swung to stick out of the wall (north-facing variant hangs off the block to
    # its south, as vanilla's wall fans do), with a short stub into the wall.
    fan = load_model("domain_coral_fan_3d")["elements"]
    stub, blade_a, blade_b = fan
    for block, texname, glow in (("domain_coral_wall_fan", "domain_coral_fan_3d", True),
                                 ("bleached_domain_coral_wall_fan", "bleached_domain_coral_fan_3d", False)):
        els = [
            {"from": [7, 7, 14], "to": [9, 9, 16], "faces": {
                "north": {"uv": stub["faces"]["up"]["uv"], "texture": "#0"},
                "east": {"uv": stub["faces"]["east"]["uv"], "texture": "#0"},
                "west": {"uv": stub["faces"]["west"]["uv"], "texture": "#0"},
                "up": {"uv": stub["faces"]["north"]["uv"], "texture": "#0"},
                "down": {"uv": stub["faces"]["south"]["uv"], "texture": "#0"}}, "shade": True},
        ]
        for blade, angle in ((blade_a, 22.5), (blade_b, -22.5)):
            # The floor blade stands in the x-y plane from y=1; laid flat it lies in x-z from the wall at z=15.
            h = blade["to"][1] - blade["from"][1]
            els.append({"from": [blade["from"][0], 8, 15 - h], "to": [blade["to"][0], 8, 15],
                        "faces": {"up": {"uv": blade["faces"]["south"]["uv"], "texture": "#0"},
                                  "down": {"uv": blade["faces"]["north"]["uv"], "texture": "#0"}},
                        "rotation": {"origin": [8, 8, 15], "axis": "x", "angle": angle}, "shade": True})
        write_json(os.path.join(MODELS, block + ".json"),
                   model(els, {"0": "endoverhaul:block/" + texname, "particle": "endoverhaul:block/" + texname}, [64, 64], ao=False))
    # The particle textures named above: the old flat sprites (kept for items and the flat pack).
    # Old flat models, for the optional built-in pack.
    for b in ("domain_coral", "bleached_domain_coral", "breathbloom", "breathbloom_open", "grove_sprout"):
        flat_pack(b, "minecraft:block/cross", "cross", "endoverhaul:block/" + b)
    for b, t in (("domain_coral_fan", "domain_coral_fan"), ("bleached_domain_coral_fan", "bleached_domain_coral_fan")):
        flat_pack(b, "minecraft:block/coral_fan", "fan", "endoverhaul:block/" + t)
    for b, t in (("domain_coral_wall_fan", "domain_coral_fan"), ("bleached_domain_coral_wall_fan", "bleached_domain_coral_fan")):
        flat_pack(b, "minecraft:block/coral_wall_fan", "fan", "endoverhaul:block/" + t)


# ---------------------------------------------------------------- chain post
def chain_post():
    f0 = load_model("chain_post_3d_f0")
    els = json.loads(json.dumps(f0["elements"]))
    # Elements: base, glow overlay, cap, heart crystal, then the links.
    links = els[4:]
    # links: 4 chains x 6 links, in model order (link 0 at the base). Every link glows: the animated texture does the dimming.
    assert len(links) == 24, len(links)
    for e in links:
        e["neoforge_data"] = dict(LIGHT)
        e["shade"] = False
    img0, img1 = tex("chain_post_3d_f0"), tex("chain_post_3d_f1")

    def regions(e):
        out = []
        for face in e["faces"].values():
            u0, v0, u1, v1 = face["uv"]
            out.append((int(round(min(u0, u1) * 4)), int(round(min(v0, v1) * 4)), int(round(max(u0, u1) * 4)), int(round(max(v0, v1) * 4))))
        return out

    # Lit/dark pixels of each link: f0 lights links 0 and 3, f1 lights 1 and 4; links 2 and 5 are lit nowhere, so they
    # borrow the lit look of the same-shaped link two below (0 -> 2, 3 -> 5).
    def lit_of(i):
        k = i % 6
        if k in (0, 3):
            return img0, i
        if k in (1, 4):
            return img1, i
        return img0, i - 2

    def dark_of(i):
        k = i % 6
        return (img1 if k in (0, 3) else img0), i

    frames = []
    for phase in range(3):
        fr = img0.copy()
        for i, e in enumerate(links):
            lit = (i % 6) % 3 == phase
            src, j = lit_of(i) if lit else dark_of(i)
            for (a, (x0, y0, x1, y1)) in zip(regions(links[j]), regions(e)):
                patch = src.crop(a)
                if not lit:
                    # Full-bright (emissive) all the time, so the dark frame is drawn darker to read as unlit.
                    patch = ImageEnhance.Brightness(patch).enhance(0.55)
                fr.paste(patch.resize((x1 - x0, y1 - y0)), (x0, y0))
        frames.append(fr)
    strip = Image.new("RGBA", (64, 64 * 3))
    for i, fr in enumerate(frames):
        strip.paste(fr, (0, 64 * i))
    save(strip, "chain_post_3d")
    with open(os.path.join(TEX, "chain_post_3d.png.mcmeta"), "w") as f:
        # Lit links climb the chains, with an irregular beat so a stand of posts doesn't pulse in step.
        json.dump({"animation": {"interpolate": True, "frames": [
            {"index": 0, "time": 14}, {"index": 1, "time": 10}, {"index": 2, "time": 16},
            {"index": 0, "time": 8}, {"index": 1, "time": 18}, {"index": 2, "time": 9}]}}, f, indent=2)
        f.write("\n")
    for n in ("chain_post_side", "chain_post_side_glow", "chain_post_top"):
        save(tex(n), n)
    textures = {"0": "endoverhaul:block/chain_post_3d", "side": "endoverhaul:block/chain_post_side", "top": "endoverhaul:block/chain_post_top",
                "glow": "endoverhaul:block/chain_post_side_glow", "particle": "endoverhaul:block/chain_post_side"}
    write_json(os.path.join(MODELS, "chain_post.json"), model(els, textures, [64, 64]))


# ---------------------------------------------------------------- rift gate
WINDOW = (5, 11)  # window interior pixels [5, 11) on every face; rim at 4 and 11


def in_rim_or_window(x, y):
    return 4 <= x <= 11 and 4 <= y <= 11


def cracks(img, stage, seed):
    """Dark hairline cracks on the frame (never the window): more and longer each stage."""
    out = img.copy()
    if stage == 0:
        return out
    r = random.Random(seed)
    px = out.load()
    for _ in range(stage * 3):
        side = r.randrange(4)
        t = r.randrange(16)
        x, y = [(t, 0), (15, t), (t, 15), (0, t)][side]
        dx, dy = [(0, 1), (-1, 0), (0, -1), (1, 0)][side]
        for _ in range(3 + stage * 2):
            if 0 <= x < 16 and 0 <= y < 16 and not in_rim_or_window(x, y):
                px[x, y] = (24, 10, 34, 255)
            if r.random() < 0.45:
                x += dy if r.random() < 0.5 else -dy
                y += dx if r.random() < 0.5 else -dx
            else:
                x += dx
                y += dy
    return out


def blank_window(img):
    out = img.copy()
    px = out.load()
    for y in range(WINDOW[0], WINDOW[1]):
        for x in range(WINDOW[0], WINDOW[1]):
            px[x, y] = (6, 4, 12, 255)
    return out


def rim_only(glow):
    out = glow.copy()
    px = out.load()
    for y in range(WINDOW[0], WINDOW[1]):
        for x in range(WINDOW[0], WINDOW[1]):
            px[x, y] = (0, 0, 0, 0)
    return out


def chain_cross():
    """Two diagonal chains over the window: a chained (locked) half."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    dark, mid, light = (42, 47, 61, 255), (59, 65, 82, 255), (98, 106, 128, 255)
    for i in range(2, 14):
        c = light if (i // 2) % 2 else mid
        for x in (i, 15 - i):
            px[x, i] = c
            px[x + (1 if x == i else -1), i] = dark if (i // 2) % 2 == 0 else c
    return img


def rift_gate():
    side0, top0 = blank_window(tex("rift_gate_core_side")), blank_window(tex("rift_gate_core_top"))
    save(rim_only(tex("rift_gate_core_side_glow")), "rift_gate_core_side_glow")
    save(rim_only(tex("rift_gate_core_top_glow")), "rift_gate_core_top_glow")
    save(chain_cross(), "rift_gate_chains")
    for stage in range(4):
        save(cracks(side0, stage, 101 + stage), "rift_gate_core_side_%d" % stage)
        save(cracks(top0, stage, 202 + stage), "rift_gate_core_top_%d" % stage)
    core = load_model("rift_gate_core")["elements"]
    for stage in range(4):
        for chained in (False, True):
            els = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                d: {"uv": [0, 0, 16, 16], "texture": "#t" if d in ("up", "down") else "#s", "cullface": d}
                for d in ("north", "south", "east", "west", "up", "down")}}]
            textures = {"s": "endoverhaul:block/rift_gate_core_side_%d" % stage, "t": "endoverhaul:block/rift_gate_core_top_%d" % stage,
                        "particle": "endoverhaul:block/rift_gate_core_side_%d" % stage}
            if chained:
                els.append({"from": [-0.25, -0.25, -0.25], "to": [16.25, 16.25, 16.25], "shade": True, "faces": {
                    d: {"uv": [0, 0, 16, 16], "texture": "#c", "cullface": d} for d in ("north", "south", "east", "west", "up", "down")}})
                textures["c"] = "endoverhaul:block/rift_gate_chains"
            else:
                glow = json.loads(json.dumps(core[1]))
                for d, face in glow["faces"].items():
                    face["cullface"] = d
                els.append(glow)
                textures["sg"] = "endoverhaul:block/rift_gate_core_side_glow"
                textures["tg"] = "endoverhaul:block/rift_gate_core_top_glow"
            name = "rift_gate_%d%s" % (stage, "_chained" if chained else "")
            # block/block's display transforms: its item (parented here) is a block's size in hand and on the ground.
            write_json(os.path.join(MODELS, name + ".json"), {"parent": "minecraft:block/block", **model(els, textures)})


if __name__ == "__main__":
    flora()
    chain_post()
    rift_gate()
    print("written under", ASSETS)
