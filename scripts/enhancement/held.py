"""Weapons, tools and shields: one fine design for each kind of gear, laid into it, in the material of each enhancement.

Rowen, 2026-12-25, on pictures that were built up round the item: "significantly too thick", and "maybe one visual per type".
So a KIND says where its lines run and every enhancement follows them, in its own colours and grain (GRAIN), with one small thing
of its own at the edge (EDGE). A place is "x,y" on the item's 16 by 16 picture. Zones: 0 the blade or head, 1 the guard or
binding, 2 the grip.
  line   what is laid in, in order, flush with the item
  key    the one or two pixels it all comes together in: an eye, a gem, a nail
  claw, up, hang, near   outside the item, for EDGE: a point that sticks out, one that grows up, one that hangs down, one that floats
"""

from grid import *

GRAIN = {  # a line's colours from its key outward, and the key's own; upfall's go from dark at the foot to white at the top
    "anchored": ("5443", "e"), "drift": ("4332", "5"), "upfall": ("", "5"), "chained": ("5353", "4"), "pinned": ("4433", "6"), "rebound": ("5443", "y"), "hushed": ("4433", "q")}
EDGE = {"anchored": ("claw", "w"), "drift": ("near", "vu"), "upfall": ("up", "45"), "chained": ("hang", "45"), "pinned": ("claw", "6"), "rebound": (None, ""), "hushed": ("claw", "3")}

BINDING = dict(line="7,8 8,9 5,10 6,10 6,11", key="8,8", claw="7,7 9,9", up="7,7 7,6", hang="8,10 8,11")
GRIP = dict(line="5,11 4,12 2,14", key="3,13")  # one pixel wide: a turn round the whole handle looks thick in the hand
BOW = [dict(line="13,2 12,2 2,13 2,12", key="14,2 2,14", claw="15,1 1,15", up="12,0 14,0", hang="15,3 15,4", near="9,0 0,9"),
       dict(line="8,2 9,3 2,8 3,9", key="8,3 3,8", claw="7,2 2,7", up="7,2 7,1", hang="9,5 9,6")]
KINDS = {
    # an inlay down the fuller, a stone at its root; the guard's spine; two turns round the grip and the pommel
    "sword": [dict(line="13,2 12,3 11,4 10,5 9,6 8,7 6,8 7,9", key="7,8", claw="6,6 9,9", up="10,2 8,4", hang="10,8 10,9", near="7,3 12,8"),
              dict(line="3,7 4,8 6,10 7,11 8,12", key="5,9", claw="1,6 9,14", up="2,5 3,5", hang="9,14 9,15"),
              dict(line="4,11 2,13 0,14 1,15", key="1,14")],
    # both points capped, a stone where the head is seated
    "pickaxe": [dict(line="5,3 6,3 7,3 8,3 13,7 13,8 13,9 13,10", key="11,4", claw="4,4 13,12", up="6,1 9,1", hang="6,5 6,6", near="4,1 15,12"), BINDING, GRIP],
    # a line behind the edge, a stone in the cheek
    "axe": [dict(line="10,2 9,2 8,3 7,4 7,5 11,6", key="10,5", claw="8,1 5,5", up="8,1 10,0", hang="6,6 6,7", near="5,2 13,3"), BINDING, GRIP],
    # the leaf's rib and one pair of veins
    "shovel": [dict(line="13,3 12,4 10,6 10,4 12,6", key="11,5", claw="7,5 11,9", up="10,2 12,1", hang="13,7 13,8", near="8,2 15,7"), BINDING, dict(GRIP, line="5,11 4,12 3,14")],
    # along the blade's back
    "hoe": [dict(line="6,2 7,2 8,2 9,2 10,3 11,4", key="11,5", claw="5,2 14,5", up="7,0 9,0", hang="7,4 7,5", near="4,0 13,2"), BINDING, GRIP],
    # a belt round the head, studs on two corners
    "mace": [dict(line="7,3 8,4 9,5 11,7 12,8 9,2 13,6", key="10,6", claw="6,2 13,9", up="9,0 7,1", hang="12,10 12,11", near="5,1 15,10"),
             dict(line="6,8 7,9 4,10 5,10 5,11", key="7,8", claw="5,7 8,10", up="5,7 5,6", hang="7,10 7,11"),
             dict(line="3,12 2,13 0,14 1,15", key="1,14")],
    # three tipped tines, a stone where they meet
    "trident": [dict(line="10,1 9,2 13,2 12,3 14,5 13,6", key="9,7", claw="6,6 9,9", up="9,0 13,1", hang="12,9 12,10", near="6,1 15,8"),
                dict(line="5,9 6,10 3,11 4,11 4,12", key="6,9", claw="4,8 7,11", up="4,8 4,7", hang="6,11 6,12"),
                dict(line="3,12 2,13 0,14 1,15", key="1,14")],
    # tipped limbs, a turn round the middle of each, the grip
    "bow": [*BOW, dict(line="6,4 6,5 5,6 4,6", key="5,5", claw="4,4 4,4", up="4,4 4,3", hang="7,6 7,7")],
    "bow_drawn": [*BOW, dict(line="7,4 6,5 5,6 4,7", key="6,4 4,6", claw="5,3 3,5", up="5,3 5,2", hang="7,6 7,7")],
    "bow_full": [dict(BOW[0], line="13,3 12,3 3,13 3,12", key="14,3 3,14"), BOW[1], dict(line="7,4 6,5 5,6 4,7", key="6,4 4,6", claw="5,3 3,5", up="5,3 5,2", hang="7,6 7,7")],
    # tipped arms with a turn each, a line down the stock, the butt's plate
    "crossbow": [dict(line="13,1 12,2 7,2 1,13 2,12 2,7", key="12,1 1,12", claw="14,1 1,14", up="10,0 13,0", hang="14,2 14,3", near="15,0 0,15"),
                 dict(line="6,6 7,7 9,9 10,10 11,11", key="8,8", claw="9,5 5,9", up="9,5 9,4", hang="7,11 7,12"),
                 dict(line="12,12 14,13 13,14 14,14", key="13,13", claw="15,12 12,15", up="15,12 15,11", hang="12,15 12,15")],
    # both horns tipped, the fork's knot, two turns round the handle
    "slingshot": [dict(line="1,2 3,2 14,2 12,2 3,5 12,5", key="2,2 13,2", claw="0,3 15,3", up="2,0 13,0", near="0,0 15,0"),
                  dict(line="6,7 7,7 8,7 9,7", key="7,8 8,8", claw="4,8 11,8", up="3,7 12,7", hang="5,9 10,9"),
                  dict(line="7,11 8,11 9,11 7,13 9,13", key="8,13", claw="6,14 10,14")],
    # a boss, and brackets on the four corners; 16 wide, 32 tall, the plate from 2,5 to 13,26
    "shield": [dict(line="7,12 8,12 6,13 9,13 5,14 10,14 5,15 10,15 5,16 10,16 5,17 10,17 6,18 9,18 7,19 8,19", key="7,15 8,15 7,16 8,16", claw="4,12 11,12 4,19 11,19", up="6,11 9,11 6,10 9,10", hang="7,20 7,21 7,22 7,23", near="0,9 15,20"),
               dict(line="5,6 4,6 3,7 3,8 10,6 11,6 12,7 12,8", key="3,6 12,6", claw="1,7 14,7", up="4,4 11,4 4,3 11,3", hang="12,9 12,10"),
               dict(line="5,25 4,25 3,24 3,23 10,25 11,25 12,24 12,23", key="3,25 12,25", claw="1,24 14,24", up="3,22 12,22", hang="4,27 4,28")],
    # the thrown trident's own model: 32 tall, tines at the top
    "trident_held": [dict(line="7,1 5,1 9,1 5,2 9,2 6,5 8,5", key="7,0 7,5", claw="4,4 10,4", up="5,0 9,0", hang="9,5 9,6", near="3,2 11,0"),
                     dict(line="7,8 7,10 7,13 7,15", key="7,9 7,14", claw="6,9 8,14", up="6,9 6,8", hang="8,10 8,11"),
                     dict(line="7,23 7,25 7,28 7,30", key="7,24 7,29", claw="6,24 8,29", up="6,24 6,23", hang="8,25 8,26")],
}


def spots(s):
    return [tuple(map(int, p.split(","))) for p in s.split()]


def design(kind, zone, e):
    d, tall = KINDS[kind][zone], kind in ("shield", "trident_held")
    g = blank(16, 32 if tall else 16)
    line, keys, (grain, key) = spots(d["line"]), spots(d["key"]), GRAIN[e]
    far = {p: min(max(abs(p[0] - x), abs(p[1] - y)) for x, y in keys) for p in line}
    heights = sorted({y for _, y in line}, reverse=True)
    for x, y in line:
        g[y][x] = grain[min(3, far[x, y] - 1)] if grain else "2345"[heights.index(y) * 4 // len(heights)]
    for x, y in keys:
        g[y][x] = key
    where, colours = EDGE[e]
    for i, (x, y) in enumerate(spots(d.get(where, ""))):
        g[y][x] = colours[i % len(colours)]
    return ["".join(r) for r in g]


for kind, zones in KINDS.items():
    for z in range(len(zones)):
        for e in E:
            put(kind, z, e, design(kind, z, e))


def over(t, spots_):
    """A loaded crossbow's bolt lies on the line down its stock: the line runs along both sides of it instead."""
    for e in E:
        grain, key = GRAIN[e]
        g = blank()
        for i, (x, y) in enumerate(spots(spots_)):
            g[y][x] = key if i > 3 else (grain or "4433")[i % 2 * 2]
        put(t, 1, e, ["".join(r) for r in g])


for z in (0, 2):
    for e in E:
        put("crossbow_loaded", z, e, G["crossbow"][z][e])
over("crossbow_loaded", "8,6 10,8 6,8 8,10 9,7 7,9")


def narrow(g):
    """The slingshot in the hand is a solid model with a narrower fork: the picture's arms move in to it."""
    o = blank()
    for y in range(16):
        dx = 2 if y < 6 else 1 if y == 6 else 0
        for x in range(16):
            X = x + dx if x < 8 else x - dx
            if g[y][x] != "." and (X < 8) == (x < 8):
                o[y][X] = g[y][x]
    return ["".join(r) for r in o]


for z in (0, 1, 2):
    for e in E:
        put("slingshot_held", z, e, narrow(G["slingshot"][z][e]))
