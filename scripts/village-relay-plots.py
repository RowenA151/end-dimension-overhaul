#!/usr/bin/env python3
"""Writes the Ender Relay village plots (data/endoverhaul/structure/village/ender_relay*.nbt): two layouts, each in
the five village palettes. relay/VillageRelays injects each village's own pair into its houses pool.

Layout "pavilion" (the plain names, ender_relay_<village>.nbt): a 7x7 open pavilion under a hipped roof, the Relay on
an obsidian heart in an end stone brick dais with purpur corners, lanterns hung from the beams, railings at the sides,
end rods on the eaves. Layout "kiosk" (ender_relay_kiosk_<village>.nbt): a 5x7 lean-to against a back wall, the
Relay in its alcove, benches either side, a lamp post by the street and flowers.

The street is to the west (x = 0); the jigsaw sits in the floor's middle there, facing it, as in vanilla's houses. The
floor is the y = 0 layer; everything stands on it. No dependencies: a small NBT writer below.
Run from the repository root: python3 scripts/village-relay-plots.py
"""
import gzip
import io
import os
import struct

DATA_VERSION = 3955  # 1.21.1
OUT = "src/main/resources/data/endoverhaul/structure/village"

PALETTES = {
    "plains": dict(post="oak_log", beam="stripped_oak_log", roof="oak", roof_full="oak_planks", floor="stone_bricks",
                   border="cobblestone", rail="oak_fence", path="dirt_path", wall="cobblestone_wall", back="stone_bricks",
                   bench="oak", flower="potted_poppy", flower2="potted_azure_bluet"),
    "desert": dict(post="cut_sandstone", beam="smooth_sandstone", roof="smooth_sandstone", roof_full="smooth_sandstone",
                   floor="cut_sandstone", border="sandstone", rail="sandstone_wall", path="smooth_sandstone",
                   wall="sandstone_wall", back="cut_sandstone", bench="sandstone", flower="potted_dead_bush", flower2="potted_cactus"),
    "savanna": dict(post="acacia_log", beam="stripped_acacia_log", roof="acacia", roof_full="acacia_planks",
                    floor="smooth_stone", border="cobblestone", rail="acacia_fence", path="dirt_path", wall="cobblestone_wall",
                    back="orange_terracotta", bench="acacia", flower="potted_acacia_sapling", flower2="potted_red_tulip"),
    "snowy": dict(post="spruce_log", beam="stripped_spruce_log", roof="spruce", roof_full="spruce_planks",
                  floor="polished_diorite", border="diorite", rail="spruce_fence", path="dirt_path", wall="diorite_wall",
                  back="white_terracotta", bench="spruce", flower="potted_spruce_sapling", flower2="potted_blue_orchid"),
    "taiga": dict(post="spruce_log", beam="stripped_spruce_log", roof="spruce", roof_full="spruce_planks",
                  floor="cobblestone", border="mossy_cobblestone", rail="spruce_fence", path="dirt_path", wall="mossy_cobblestone_wall",
                  back="mossy_stone_bricks", bench="spruce", flower="potted_fern", flower2="potted_lily_of_the_valley"),
}

# ---- a minimal NBT writer ----
TAG_END, TAG_BYTE, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 0, 1, 3, 8, 9, 10


class Int(int):
    pass


def _name(out, s):
    b = s.encode("utf-8")
    out.write(struct.pack(">H", len(b)))
    out.write(b)


def _tag_type(v):
    if isinstance(v, dict):
        return TAG_COMPOUND
    if isinstance(v, list):
        return TAG_LIST
    if isinstance(v, str):
        return TAG_STRING
    if isinstance(v, int):
        return TAG_INT
    raise TypeError(v)


def _payload(out, v):
    t = _tag_type(v)
    if t == TAG_COMPOUND:
        for k, x in v.items():
            out.write(bytes([_tag_type(x)]))
            _name(out, k)
            _payload(out, x)
        out.write(bytes([TAG_END]))
    elif t == TAG_LIST:
        et = _tag_type(v[0]) if v else TAG_END
        out.write(bytes([et]))
        out.write(struct.pack(">i", len(v)))
        for x in v:
            _payload(out, x)
    elif t == TAG_STRING:
        _name(out, v)
    else:
        out.write(struct.pack(">i", v))


def write_nbt(path, root):
    buf = io.BytesIO()
    buf.write(bytes([TAG_COMPOUND]))
    _name(buf, "")
    _payload(buf, root)
    with gzip.open(path, "wb") as f:
        f.write(buf.getvalue())


# ---- a build in template coordinates ----
DIRS = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
CCW = {"north": "west", "west": "south", "south": "east", "east": "north"}
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}


def mc(n):
    return n if ":" in n else "minecraft:" + n


class Build:
    def __init__(self, sx, sy, sz):
        self.size = (sx, sy, sz)
        self.blocks = {}
        self.nbt = {}

    def set(self, x, y, z, name, **props):
        self.blocks[(x, y, z)] = (mc(name), {k: str(v).lower() for k, v in props.items()})

    def get(self, x, y, z):
        return self.blocks.get((x, y, z))

    def stairs(self, x, y, z, name, facing, half="bottom"):
        self.set(x, y, z, name, facing=facing, half=half, shape="straight", waterlogged="false")

    def slab(self, x, y, z, name, typ="bottom"):
        self.set(x, y, z, name, type=typ, waterlogged="false")

    def finish(self):
        """Stair corner shapes (between stairs of one kind, as vanilla works them out), and fence/wall connections."""
        for (x, y, z), (n, p) in list(self.blocks.items()):
            if n.endswith("_stairs"):
                f = p["facing"]
                dx, dz = DIRS[f]
                front = self.get(x + dx, y, z + dz)
                back = self.get(x - dx, y, z - dz)
                shape = "straight"
                if front and front[0] == n and front[1]["half"] == p["half"] and _axis(front[1]["facing"]) != _axis(f):
                    shape = "outer_left" if front[1]["facing"] == CCW[f] else "outer_right"
                elif back and back[0] == n and back[1]["half"] == p["half"] and _axis(back[1]["facing"]) != _axis(f):
                    shape = "inner_left" if back[1]["facing"] == CCW[f] else "inner_right"
                p["shape"] = shape
        for (x, y, z), (n, p) in list(self.blocks.items()):
            fence, wall = n.endswith("_fence"), n.endswith("_wall")
            if not (fence or wall):
                continue
            for d, (dx, dz) in DIRS.items():
                o = self.get(x + dx, y, z + dz)
                link = o is not None and (o[0].endswith("_fence") or o[0].endswith("_wall") or _full(o[0]))
                p[d] = ("low" if link else "none") if wall else ("true" if link else "false")
            p["waterlogged"] = "false"
            if wall:
                above = self.get(x, y + 1, z)
                straight = (p["north"] != "none" and p["south"] != "none" and p["east"] == "none" and p["west"] == "none") or \
                           (p["east"] != "none" and p["west"] != "none" and p["north"] == "none" and p["south"] == "none")
                p["up"] = "false" if straight and above is None else "true"

    def save(self, path):
        self.finish()
        sx, sy, sz = self.size
        palette, index, blocks = [], {}, []
        for x in range(sx):
            for y in range(sy):
                for z in range(sz):
                    b = self.blocks.get((x, y, z), ("minecraft:air", {}))
                    key = (b[0], tuple(sorted(b[1].items())))
                    if key not in index:
                        index[key] = len(palette)
                        e = {"Name": b[0]}
                        if b[1]:
                            e["Properties"] = dict(sorted(b[1].items()))
                        palette.append(e)
                    entry = {"pos": [x, y, z], "state": index[key]}
                    if (x, y, z) in self.nbt:
                        entry["nbt"] = self.nbt[(x, y, z)]
                    blocks.append(entry)
        write_nbt(path, {"size": [sx, sy, sz], "entities": [], "blocks": blocks, "palette": palette, "DataVersion": DATA_VERSION})


def _axis(f):
    return "x" if f in ("east", "west") else "z"


def _full(n):
    return not any(n.endswith(s) for s in ("_stairs", "_slab", "_fence", "_wall", "lantern", "end_rod", "air")) and "potted" not in n


def jigsaw(b, x, z, final_state):
    b.set(x, 0, z, "jigsaw", orientation="west_up")
    b.nbt[(x, 0, z)] = {"id": "minecraft:jigsaw", "name": "minecraft:building_entrance", "target": "minecraft:building_entrance",
                        "pool": "minecraft:empty", "final_state": mc(final_state), "joint": "aligned",
                        "placement_priority": Int(0), "selection_priority": Int(0)}


def relay(b, x, z):
    """The Relay on an obsidian heart, facing the street, in an end stone brick dais with purpur corners."""
    b.set(x, 0, z, "obsidian")
    b.set(x, 1, z, "endoverhaul:ender_relay", facing="west")
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if dx == 0 and dz == 0:
                continue
            if dx != 0 and dz != 0:
                b.slab(x + dx, 1, z + dz, "purpur_slab")
            elif dx == -1:
                b.set(x + dx, 0, z + dz, "end_stone_bricks")  # the front step stays open, level
            else:
                b.slab(x + dx, 1, z + dz, "end_stone_brick_slab")
            b.set(x + dx, 0, z + dz, "end_stone_bricks")


def pavilion(p):
    b = Build(7, 8, 7)
    for x in range(7):
        for z in range(7):
            edge = x in (0, 6) or z in (0, 6)
            b.set(x, 0, z, p["border"] if edge else p["floor"])
    for z in range(1, 6):
        b.set(0, 0, z, p["path"])  # where the street meets the plot
    jigsaw(b, 0, 3, p["path"])
    relay(b, 3, 3)
    # Posts at the four corners, beams round the top, railings either side and a low wall at the back with flowers.
    log = lambda n, a: {"axis": a} if "log" in n else {}
    for x, z in ((1, 1), (1, 5), (5, 1), (5, 5)):
        for y in (1, 2, 3):
            b.set(x, y, z, p["post"], **log(p["post"], "y"))
    for x in (2, 3, 4):
        for z in (1, 5):
            b.set(x, 4, z, p["beam"], **log(p["beam"], "x"))
            b.set(x, 1, z, p["rail"])
    for z in range(1, 6):
        for x in (1, 5):
            b.set(x, 4, z, p["beam"], **log(p["beam"], "z"))
    for z in (2, 4):
        b.set(5, 1, z, p["wall"])
        b.set(5, 2, z, p["flower2"])
    b.set(5, 1, 3, p["back"])
    b.set(5, 2, 3, p["flower"])
    # Lanterns hung from the beams, over the way in and behind the Relay.
    b.set(1, 3, 3, "lantern", hanging="true", waterlogged="false")
    b.set(5, 3, 3, "lantern", hanging="true", waterlogged="false")
    # The hipped roof: three rings of stairs stepping in, a cross of slabs on top, an end rod at each eave corner.
    for ring, y in ((0, 4), (1, 5), (2, 6)):
        lo, hi = ring, 6 - ring
        for x in range(lo, hi + 1):
            for z in range(lo, hi + 1):
                if x not in (lo, hi) and z not in (lo, hi):
                    continue
                f = "east" if x == lo else "west" if x == hi else "south" if z == lo else "north"
                b.stairs(x, y, z, p["roof"] + "_stairs", f)
    b.set(3, 6, 3, p["roof_full"])
    for x, z in ((3, 3), (2, 3), (4, 3), (3, 2), (3, 4)):
        b.slab(x, 7, z, p["roof"] + "_slab")
    for x, z in ((0, 0), (0, 6), (6, 0), (6, 6)):
        b.set(x, 5, z, "end_rod", facing="up")
    return b


def kiosk(p):
    b = Build(7, 6, 5)
    roof_y = {1: 3, 2: 3, 3: 4, 4: 4, 5: 5, 6: 5}
    for x in range(7):
        for z in range(5):
            edge = z in (0, 4) or x == 6
            b.set(x, 0, z, p["border"] if edge else p["floor"])
    for z in range(1, 4):
        b.set(0, 0, z, p["path"])
    jigsaw(b, 0, 2, p["path"])
    # The back wall with an alcove for the Relay on its obsidian heart, a purpur arch over it.
    for z in range(5):
        for y in range(1, 5):
            b.set(6, y, z, p["back"])
    b.set(6, 0, 2, "obsidian")
    b.set(6, 1, 2, "endoverhaul:ender_relay", facing="west")
    b.set(6, 2, 2, "air")
    b.set(6, 3, 2, "purpur_block")
    b.set(6, 4, 2, "purpur_pillar", axis="y")
    for z in (1, 3):
        b.stairs(5, 1, z, "end_stone_brick_stairs", "east")
        b.set(5, 2, z, "end_rod", facing="up")
    b.slab(5, 1, 2, "end_stone_brick_slab")
    for x in (4, 5):
        b.set(x, 0, 2, "end_stone_bricks")
    # Side walls stepping down toward the street under the roof, benches against them.
    for x in range(2, 6):
        for z in (0, 4):
            for y in range(1, roof_y[x]):
                b.set(x, y, z, p["post"] if x == 2 else p["back"], **({"axis": "y"} if x == 2 and "log" in p["post"] else {}))
        if x in (3, 4):
            b.set(x, 2, 0, "air")  # a window each side
            b.set(x, 2, 4, "air")
    for x in (3, 4):
        b.stairs(x, 1, 1, p["bench"] + "_stairs", "north")
        b.stairs(x, 1, 3, p["bench"] + "_stairs", "south")
    # The lean-to roof: rising from the street to the back wall in three steps.
    for x in range(1, 7):
        for z in range(5):
            if x in (1, 3, 5):
                b.stairs(x, roof_y[x], z, p["roof"] + "_stairs", "east")
            else:
                b.set(x, roof_y[x], z, p["roof_full"])
    b.set(3, 3, 2, "lantern", hanging="true", waterlogged="false")
    # A lamp post by the street, and flowers.
    b.set(0, 1, 0, p["rail"])
    b.set(0, 2, 0, p["rail"])
    b.set(0, 3, 0, "lantern", hanging="false", waterlogged="false")
    b.set(1, 1, 4, p["flower"])
    b.set(1, 1, 0, p["flower2"])
    return b


def main():
    os.makedirs(OUT, exist_ok=True)
    for village, p in PALETTES.items():
        pavilion(p).save(os.path.join(OUT, "ender_relay.nbt" if village == "plains" else "ender_relay_" + village + ".nbt"))
        kiosk(p).save(os.path.join(OUT, "ender_relay_kiosk_" + village + ".nbt"))
    print("wrote", len(PALETTES) * 2, "plots to", OUT)


if __name__ == "__main__":
    main()
