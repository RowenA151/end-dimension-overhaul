#!/usr/bin/env python3
"""The Eyas (young_dragon in the code): a Ragwing's young, still in its down. Falconers call a hawk taken from the nest an eyas.

Nothing about it fits yet: a round bare belly under a coat of loose down in pale tufts, fawn's spots across the back, a
head too heavy for its neck, great dark eyes, the soft pale gape of a nestling at the corners of its mouth, an egg tooth
still on its nose, two horn buds, big ears that answer everything, thick legs on feet it has to grow into, wings with
every finger in place and none long enough, and a short tail that ends in a brush.

Joints as the grown dragons' (eyrie_sovereign.py), so its clips can start from the same moves, but close together: it
stands 31 px at the shoulder, not 46. Bones of its own, all of them down that lifts when it takes fright: ruff_1..3 round
the neck, crest_1..2 on its head, spine_1..6 along the back; frill_* are its ears (frill_tip_* their ends), fin_* the halves of
its tail brush. Drawn at youngDragons.renderScale (0.25) in the game.

The Veilwing's young (Rowen 2026-12-25) is the same body in down the blue of its parent: `eyas.py veil` paints
textures/entity/veilwing_eyas.png and its glow, and leaves the model alone.

Usage (repo root): python3 scripts/models/eyas.py && python3 scripts/models/eyas_anims.py && python3 scripts/models/eyas.py veil
"""
import math
import os
import sys

from detail_kit import flat
from dragon_body import along, belly, finger, forward_horny, horny, lit, scales, web, write
from dragon_rig import horn, mirror, ray
from mobgen import ASSETS, Material, Model, mix, where

VEIL = sys.argv[1:] == ["veil"]
M = "veilwing_eyas" if VEIL else "young_dragon"


def of(ragwing, veilwing):
    """A colour for each of the two breeds."""
    return veilwing if VEIL else ragwing


NECK = [(0, 39, -20), (0, 43.5, -25), (0, 48, -29.5), (0, 52, -33), (0, 55.5, -36)]
FORE = ((9.5, 30, -16), (10.5, 18, -10), (10.5, 5, -15))
HIND = ((9.5, 32, 11), (11, 20, 5), (10.8, 11.5, 14), (10.8, 5, 10.5))


# ---------------------------------------------------------------- paint
def downy(back, side, under, seed, spot=None, glow=0.0):
    """A coat of down: pointed tufts lying over one another, lighter at the tip, dark where the next begins under them."""
    cw, ch = 5, 5

    def fn(face, x, y, w, h, rng):
        _, up, b = where(face, x, y, w, h)
        base = under if face == "down" else back if face == "up" else mix(side, back, max(0, up * 2 - 1)) if up > 0.5 else mix(under, side, min(1, up * 2 + 0.25))
        row = y // ch
        cx = (x + (row % 2) * (cw // 2)) % cw
        cell = (row * 7919 + ((x + (row % 2) * (cw // 2)) // cw) * 104729 + seed * 31) % 13
        low = ch - 1 - abs(cx - cw // 2)  # where this tuft's point ends in this column
        n = (cell / 13 - 0.5) * 12 + rng.uniform(-4, 4) + (-20 if y % ch > low else 10 if y % ch == low else 0) + (4 if (x + row) % 2 else -4)
        c = base
        if spot and face in ("up", "east", "west") and up > 0.55 and cell in (1, 6, 9):
            c = mix(c, spot, 0.62)
        return (*(v + n for v in c), 255)
    return Material(back, fn=fn, seed=seed, glow_fn=(lambda f, x, y, w, h: lit(back, glow)) if glow else None)


def tufty(root, tip, seed, glow=0.0):
    """One loose tuft, growing back from its root: streaks along it, a ragged end."""
    def ends(x, n):
        return 0.30 * abs(math.sin(x * 2.4 + seed * 1.7 + n)) + 0.10 * ((x * 5 + seed) % 3)

    def gone(face, x, y, w, h):
        _, _, back = where(face, x, y, w, h)
        across, wide = (x, w) if face in ("up", "down") else (y, h)
        round_ = 0.25 * (abs(across + 0.5 - wide / 2) / (wide / 2)) ** 2 if wide > 2 else 0
        return face == "south" or back > 1 - (ends(across, wide) + round_ if wide > 1 else 0.0)

    def fn(face, x, y, w, h, rng):
        if gone(face, x, y, w, h):
            return (0, 0, 0, 0)
        _, _, back = where(face, x, y, w, h)
        across = x if face in ("up", "down") else y
        n = rng.uniform(-4, 4) + (7 if across % 2 else -8) - (12 if face == "down" else 0)
        return (*(v + n for v in mix(root, tip, back ** 0.8)), 255)
    return Material(root, fn=fn, seed=seed, glow_fn=(lambda f, x, y, w, h: None if gone(f, x, y, w, h) else lit(tip, glow)) if glow else None)


COAT = downy(of((222, 222, 238), (152, 184, 238)), of((234, 233, 240), (180, 208, 246)), of((246, 240, 242), (226, 240, 252)), 1, of((150, 130, 180), (74, 98, 164)), 0.24)
COAT_S = downy(of((230, 229, 240), (166, 196, 242)), of((237, 235, 241), (192, 216, 248)), of((248, 243, 244), (230, 243, 253)), 2, glow=0.24)
TUFT = tufty(of((206, 198, 214), (134, 168, 230)), of((252, 250, 252), (214, 234, 253)), 3, 0.26)
TUFT_V = tufty(of((170, 152, 194), (92, 122, 194)), of((226, 214, 238), (166, 200, 242)), 4, 0.22)
TUFT_W = tufty(of((228, 222, 226), (186, 212, 246)), of((255, 253, 248), (240, 249, 255)), 5, 0.26)
SKIN = belly(of((244, 218, 220), (214, 230, 250)), 6)  # bare still
SHIN = scales(of((178, 166, 190), (108, 132, 190)), of((190, 178, 198), (128, 154, 208)), of((222, 210, 216), (180, 204, 236)), 7, cell=(3, 3), depth=16)
BUD = horny(of((150, 134, 160), (86, 102, 140)), of((222, 212, 230), (222, 234, 242)), 8, rings=4)
CLAW = forward_horny(of((96, 82, 112), (58, 70, 104)), of((196, 184, 204), (190, 206, 224)), 9)
EGG = flat((255, 250, 232), var=3, edge=0.0, seed=10)
GAPE = Material((240, 226, 176), var=5, edge=0.12, seed=11)
MOUTH = flat((150, 92, 142), seed=12)
TONGUE = flat((196, 140, 192), var=6, edge=0.15, seed=13)
DARK = flat((66, 50, 84), var=4, edge=0.0, seed=14)
WINGBONE = downy(of((222, 214, 226), (140, 172, 232)), of((230, 224, 230), (164, 194, 240)), of((240, 230, 234), (212, 232, 250)), 16, glow=0.22)


def ear(part):
    """An ear in two pieces, 0 the cup and 1 the end that flops: a leaf's outline, bare and pink inside, downy at the rim."""
    def half(t):
        return (0.55 + 0.45 * t) if part == 0 else (1 - t) ** 0.7

    def edge(face, x, y, w, h):
        _, up, back = where(face, x, y, w, h)
        return half(back) - abs(up - 0.5) * 2

    def fn(face, x, y, w, h, rng):
        if face not in ("east", "west"):
            return (0, 0, 0, 0)
        d = edge(face, x, y, w, h)
        if d < 0:
            return (0, 0, 0, 0)
        n = rng.uniform(-5, 5)
        if d < 0.24:
            return (*(v + n + (7 if (x + y) % 2 else -7) for v in of((240, 234, 240), (212, 230, 252))), 255)
        return (*(v + n - (14 if (x + 2 * y) % 5 == 0 else 0) for v in mix(of((178, 134, 190), (92, 124, 196)), of((224, 184, 224), (160, 206, 236)), d)), 255)
    return Material((206, 168, 212), fn=fn, seed=15 + part)


def skin(i, scallop=0.0, span=(0.0, 1.0)):
    return web(of((196, 160, 214), (76, 108, 178)), of((236, 212, 246), (136, 216, 232)), 20 + i, scallop=scallop, span=span, veins=4, edge_glow=0.08)


def big_eye(face, x, y, w, h, rng):
    """A nestling's eye, on the corner of its skull so it looks ahead and to the side at once: nearly all pupil, a rim of
    teal, a light caught in its upper corner and a small one below."""
    if face in ("up", "down"):
        return (70, 176, 164, 255)
    if x in (0, w - 1) and y in (0, h - 1):
        return (70, 176, 164, 255)
    if 0 < y < h - 1 and 0 < x < w - 1:
        return (244, 255, 252, 255) if (x, y) in ((1, 1), (2, 1), (1, 2)) else (120, 200, 200, 255) if (x, y) == (w - 2, h - 2) else (16, 22, 32, 255)
    return (214, 255, 246, 255) if y == 0 else (110, 236, 214, 255)


EYE = Material((110, 236, 214), var=0, edge=0, fn=big_eye, seed=17,
               glow_fn=lambda f, x, y, w, h: None if f in ("up", "down") else lit((110, 236, 214), 0.7) if x in (0, w - 1) or y in (0, h - 1) else lit((244, 255, 252), 0.6) if (x, y) in ((1, 1), (2, 1), (1, 2)) else None)


# ---------------------------------------------------------------- parts
def fluff(bone, at, l, w, pitch=20, yaw=0, sx=1, mat=TUFT):
    """A flat tuft of down lying back over what is behind it."""
    return ray(bone, at, l, w, mat, pitch, yaw, sx, h=0.4)


def lock(bone, at, l, h, yaw=18, pitch=0, sx=1, mat=TUFT):
    """The same on its flank: upright, standing a little off the side."""
    return ray(bone, at, l, 0.4, mat, pitch, yaw, sx, h=h)


def fan(m, name, parent, at, l, w, mats=(TUFT, TUFT_V), spread=(-1, 0, 1), pitch=36, turn=24):
    """A clump along the middle of its back, as one bone that can stand up: three wide tufts and two shorter behind."""
    b = m.bone(name, parent, at)
    x, y, z = at
    for i, k in enumerate(spread):
        fluff(b, (x + 0.42 * w * k, y - 0.5 - 0.5 * abs(k), z + 0.6 * abs(k)), l * (1 - 0.14 * abs(k)), w, pitch - 7 * abs(k), turn * abs(k), 1 if k >= 0 else -1, mats[i % 2])
    for sx in (-1, 1):
        fluff(b, (x + 0.24 * w * sx, y - 0.4, z + 1.8), l * 0.72, w * 0.7, pitch + 14, turn * 0.5, sx, mats[1])
    return b


def torso(m, body):
    body.cube([-8, 26, -12], [16, 17.5, 20], COAT)
    body.cube([-9.6, 28.5, -11], [19.2, 11.5, 18], COAT)  # as wide as it is high
    body.cube([-6.6, 23.6, -11], [13.2, 4, 18.5], SKIN)
    body.cube([-5, 22.4, -8.5], [10, 3, 13], SKIN)  # a full belly
    body.cube([-5.6, 42.4, -10.5], [11.2, 1.8, 17], COAT_S)
    for sx in (-1, 1):
        for k, (y, z, l) in enumerate(((39, -9, 9), (39.5, -3, 9), (39, 3, 8), (34.5, -7, 9), (34.8, -1, 9), (34.2, 4.6, 8), (29.8, -9.5, 8), (30, -4, 9), (29.8, 1.6, 8))):
            lock(body, (9.4 * sx, y, z), l, 5.6, 17 + 3 * (k % 3), -9 - 3 * (k % 2), sx, (TUFT, TUFT_W, TUFT_V)[(k * 2 + (sx > 0)) % 3] if k < 6 else TUFT_W)
        for z in (-8, -2.5, 3):
            fluff(body, (6.8 * sx, 43, z), 8, 5, 14, 22, sx, TUFT_W if z != -2.5 else TUFT)
    fan(m, "spine_3", body, (0, 44.2, -8), 8.5, 5)
    fan(m, "spine_4", body, (0, 44, -1), 8, 5, (TUFT_V, TUFT))
    m.bone("shed_scale", body, (-10, 36, 0))


def breast(m, body):
    chest = m.bone("chest", body, (0, 34, -12))
    chest.cube([-8.6, 27.5, -24], [17.2, 15.5, 13], COAT)
    chest.cube([-7, 25.4, -26.4], [14, 13, 9], COAT_S, rotation=[-10, 0, 0], pivot=[0, 32, -20])  # the breast pushed out
    chest.cube([-4.6, 24, -24], [9.2, 5, 12.5], SKIN, rotation=[-8, 0, 0], pivot=[0, 26, -14])
    chest.cube([-6, 42.2, -22.6], [12, 2, 11.5], COAT_S)
    for k, (x, y, z) in enumerate(((-5, 36.5, -27.4), (0, 37.5, -28), (5, 36.5, -27.4), (-3, 33.2, -28.2), (3, 33.2, -28.2), (0, 30, -27.6))):  # its bib
        chest.cube([x - 2.8, y - 6.4, z - 0.4], [5.6, 6.4, 0.4], BIB, rotation=[-13 - 3 * (k % 2), 0, -1.6 * x], pivot=[x, y, z])
    for side, sx in (("left", 1), ("right", -1)):
        r = m.bone("rib_" + side, chest, (8 * sx, 40, -18))
        for k, (y, z) in enumerate(((36.5, -22.5), (31.6, -23), (36.8, -16.5), (31.8, -16.6))):
            lock(r, (8.5 * sx, y, z), 8.6, 5.6, 20 + 3 * k, -10, sx, TUFT_W if k % 3 == 0 else TUFT)
        a = m.bone("pauldron_" + side, chest, (8 * sx, 42, -19))
        for k, (x, z, yaw) in enumerate(((7, -22, 30), (9.4, -20, 44), (5.6, -16.5, 20), (9.6, -14.5, 36))):
            fluff(a, (x * sx, 42.4 - 0.12 * x, z), 8.4, 5.2, 13, yaw, sx, TUFT if k % 2 else TUFT_V)
    fan(m, "spine_2", chest, (0, 44, -15.5), 9, 5.4, (TUFT_V, TUFT))
    fan(m, "spine_1", chest, (0, 43.6, -21.5), 9, 5.6)
    return chest


def bib():
    """Down hanging on its breast, ragged at the bottom."""
    def cut(x, w):
        return 0.12 + 0.24 * abs(math.sin(x * 2.1 + 1))

    def fn(face, x, y, w, h, rng):
        if face not in ("north", "south") or 1 - (y + 0.5) / h < cut(x, w):
            return (0, 0, 0, 0)
        n = rng.uniform(-4, 4) + (6 if x % 2 else -7)
        return (*(v + n for v in mix(of((226, 216, 224), (178, 206, 246)), of((255, 252, 248), (240, 249, 255)), (y + 0.5) / h)), 255)
    return Material((240, 234, 236), fn=fn, seed=18, glow_fn=lambda f, x, y, w, h: lit((250, 250, 255), 0.24) if f == "north" and 1 - (y + 0.5) / h >= cut(x, w) else None)


BIB = bib()


def neck(m, chest):
    parent = chest
    for i in range(4):
        a, b = NECK[i], NECK[i + 1]
        n = m.bone("neck_%d" % (i + 1), parent, a)
        w = 11.4 - 1.0 * i
        along(n, a, b, (w - 2, w), COAT_S, 4.2)
        along(n, a, b, (w, w - 2.6), COAT_S, 3.2)
        t = w / 2 + 0.2
        along(n, (0, a[1] - t * 0.72, a[2] - t * 0.62), (0, b[1] - t * 0.72, b[2] - t * 0.62), (w - 4, 1.6), SKIN, 1.6)
        mid = tuple((c + d) / 2 for c, d in zip(a, b))
        if i < 3:  # the ruff: it stands off all round
            r = m.bone("ruff_%d" % (i + 1), n, mid)
            l = 8.6 - 0.9 * i
            for k, (x, dy, yaw, pitch) in enumerate(((0, 0.52, 0, 30), (0.34, 0.46, 24, 24), (-0.34, 0.46, 24, 24))):
                fluff(r, (x * w, mid[1] + dy * w - 0.6, mid[2] + 1.4), l, 5.2, pitch, yaw, 1 if x >= 0 else -1, TUFT_V if (i + k) % 3 == 0 else TUFT)
            for sx in (-1, 1):
                lock(r, (w * 0.47 * sx, mid[1] + 1.2, mid[2] - 0.6), l, 5, 26, 4, sx, TUFT_W)
                lock(r, (w * 0.44 * sx, mid[1] - 2.8, mid[2] - 1.6), l * 0.85, 4.4, 24, -18, sx, TUFT)
        else:
            s = m.bone("throat", n, (0, 49, -36))
            along(s, (0, 47.6, -35.6), (0, 51.6, -39.4), (4.6, 3.4), SKIN, 2)
        parent = n
    return parent


def skull(m, parent):
    head = m.bone("head", parent, NECK[4])
    head.cube([-6.4, 50.8, -50.4], [12.8, 12, 14.4], COAT_S)
    head.cube([-7.4, 52, -48.6], [14.8, 9.4, 11.6], COAT_S)
    head.cube([-5.2, 62.2, -48.8], [10.4, 2.2, 11.4], COAT)  # a high round skull
    head.cube([-3.6, 64, -46.6], [7.2, 1.2, 7.4], COAT)
    head.cube([-5.6, 52.4, -37.2], [11.2, 8.6, 2.6], COAT_S)
    head.cube([-4.0, 52, -56.4], [8, 5.8, 7], COAT_S)  # a short blunt snout
    head.cube([-3.3, 52, -59.2], [6.6, 4.8, 4], SHIN)
    head.cube([-2.7, 56.6, -57.6], [5.4, 1.8, 8.4], COAT_S, rotation=[9, 0, 0], pivot=[0, 57, -50])
    head.cube([-2.5, 55.9, -59.6], [5, 1.4, 3.6], SHIN, rotation=[6, 0, 0], pivot=[0, 56, -56])
    head.cube([-0.8, 56.8, -60.4], [1.6, 1.8, 2.0], EGG, rotation=[24, 0, 0], pivot=[0, 57, -59])  # the egg tooth
    head.cube([-3.4, 51.4, -58.4], [6.8, 0.8, 10], MOUTH)
    for side, sx in (("left", 1), ("right", -1)):
        X = mirror(sx)
        head.cube([X(3.0, 3.2), 51.2, -55.2], [3.2, 4.4, 8], COAT_S, rotation=[0, 16 * sx, 0], pivot=[4 * sx, 53, -48])  # cheeks
        head.cube([X(1.3, 1.1), 55.0, -59.5], [1.1, 1.0, 0.7], DARK)
        e = m.bone("eye_" + side, head, (5.4 * sx, 57, -48))
        e.cube([X(3.5, 4.4), 53.8, -51.4], [4.4, 6.6, 6.6], EYE)
        b = m.bone("brow_" + side, head, (5.4 * sx, 60.4, -44.6))
        b.cube([X(3.0, 5.2), 60.0, -52.2], [5.2, 1.5, 8.2], COAT, rotation=[5, 0, -7 * sx], pivot=[5.4 * sx, 60.6, -45])
        fluff(b, (6.6 * sx, 61.4, -49), 5.6, 3.4, 22, 26, sx, TUFT_W)
        l = m.bone("lip_" + side, head, (3.6 * sx, 52.4, -50))
        l.cube([X(2.7, 1.3), 51.0, -58.2], [1.3, 1.7, 5.4], SHIN, rotation=[0, 5 * sx, 0], pivot=[3.6 * sx, 52, -53])
        l.cube([X(3.4, 1.7), 50.3, -53.6], [1.7, 2.7, 4.4], GAPE, rotation=[0, 14 * sx, 0], pivot=[4 * sx, 52, -50])  # the gape
        f = m.bone("frill_" + side, head, (6.2 * sx, 59.4, -40.6))  # an ear: a cup, its rim, down at its root
        end = ray(f, (6.2 * sx, 59.4, -41), 8, 0.6, ear(0), 24, 48, sx, h=8.4)
        ray(f, (6.4 * sx, 59.4, -41), 6.4, 1.5, COAT_S, 24, 48, sx, h=3.2)  # the thick of it, at the root
        t = m.bone("frill_tip_" + side, f, end)
        ray(t, end, 7.6, 0.6, ear(1), 10, 38, sx, h=7.0)
        lock(f, (6.8 * sx, 59.4, -41.6), 6.4, 4.4, 30, 12, sx, TUFT_W)
        lock(head, (7.0 * sx, 54.6, -43.8), 7.4, 4.8, 22, -8, sx, TUFT)
        lock(head, (6.6 * sx, 51.8, -46), 6.4, 3.8, 18, -20, sx, TUFT_W)
        horn(head, (3.6 * sx, 63.4, -42.4), [(3.4, 2.8, 52, 16), (2.8, 1.9, 40, 14), (1.8, 1.1, 24, 10)], BUD, sx)
        fluff(head, (3.8 * sx, 63.4, -45), 4.6, 3.6, 30, 30, sx, TUFT)
    c1 = m.bone("crest_1", head, (0, 64.4, -48))
    for x, l, p, yaw, mat in ((0, 8.4, 50, 0, TUFT_V), (1.9, 7.4, 42, 16, TUFT), (-1.9, 7.0, 44, 16, TUFT)):
        fluff(c1, (x, 64.6, -47.4), l, 3.8, p, yaw, 1 if x >= 0 else -1, mat)
    c2 = m.bone("crest_2", head, (0, 65, -43))
    for x, l, p, yaw, mat in ((0, 7.6, 36, 0, TUFT), (2.0, 7.0, 28, 20, TUFT_V), (-2.0, 7.4, 28, 20, TUFT_V)):
        fluff(c2, (x, 64.8, -42.6), l, 4.2, p, yaw, 1 if x >= 0 else -1, mat)
    jaw = m.bone("jaw", head, (0, 51.4, -47.6))
    jaw.cube([-3.6, 48.6, -54.4], [7.2, 3.0, 8.4], COAT_S)
    jaw.cube([-2.9, 49, -58.4], [5.8, 2.4, 5], SHIN)
    jaw.cube([-2.6, 48.2, -56.4], [5.2, 1.0, 9.4], SKIN)
    jaw.cube([-3.0, 51.1, -57.8], [6.0, 0.5, 9.4], MOUTH)
    for sx in (-1, 1):
        X = mirror(sx)
        jaw.cube([X(3.0, 1.5), 49.8, -53.2], [1.5, 1.7, 4.6], GAPE, rotation=[0, 12 * sx, 0], pivot=[4 * sx, 51, -49])
        ray(jaw, (2.2 * sx, 49, -50.4), 4.6, 2.8, TUFT_W, -24, 12, sx, h=0.4)
    t = m.bone("tongue", jaw, (0, 51.7, -50))
    t.cube([-1.9, 51.4, -54.6], [3.8, 0.8, 5.2], TONGUE)
    t2 = m.bone("tongue_tip", t, (0, 51.7, -54.6))
    t2.cube([-1.4, 51.4, -57.6], [2.8, 0.7, 3.4], TONGUE)


def wings(m, chest):
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        arm = m.bone("wing_arm_" + side, chest, (9.5 * sx, 40.5, -17))
        arm.cube([X(8, 11), 38, -19.6], [11, 4.8, 5.4], WINGBONE)
        arm.cube([X(18, 11.4), 38.7, -19], [11.4, 3.6, 4.4], WINGBONE)
        for k, x in enumerate((12, 17, 22, 27)):
            fluff(arm, (x * sx, 42.4 - 0.25 * k, -18.6), 7.4, 4.6, 12, 10, sx, TUFT if k % 2 else TUFT_W)
        wa = m.bone("web_arm_" + side, arm, (19 * sx, 40.2, -15.4))
        wt = m.bone("web_arm_tip_" + side, wa, (19 * sx, 40.2, -5))
        for i, (xx, ww, back) in enumerate(((8.6, 10.2, 13), (18.8, 10.4, 11.5))):
            wa.cube([X(xx, ww), 40, -15.6], [ww, 0.5, 10.8], skin(i, 0, (0, 0.5)))
            wt.cube([X(xx, ww), 40, -4.8], [ww, 0.5, back], skin(i, 3, (0.5, 1)))
        wa.cube([X(18.4, 0.8), 39.8, -15.6], [0.8, 0.9, 10.8], SHIN)
        wt.cube([X(18.4, 0.7), 39.85, -4.8], [0.7, 0.8, 10], SHIN)
        fore = m.bone("wing_fore_" + side, arm, (29 * sx, 40.5, -17))
        fore.cube([X(27.2, 4.4), 38.4, -19.4], [4.4, 4.4, 4.8], WINGBONE)
        fore.cube([X(30, 11), 38.9, -18.8], [11, 3.2, 4], WINGBONE)
        fore.cube([X(40, 10.4), 39.2, -18.4], [10.4, 2.6, 3.4], WINGBONE)
        for k, x in enumerate((32, 37.5, 43)):
            fluff(fore, (x * sx, 42 - 0.2 * k, -18), 6.4, 4.4, 12, 12, sx, TUFT_W if k % 2 else TUFT_V)
        wf = m.bone("web_fore_" + side, fore, (40 * sx, 40.2, -15.4))
        wft = m.bone("web_fore_tip_" + side, wf, (40 * sx, 40.2, -5))
        for i, (xx, ww, back) in enumerate(((29.2, 10.6, 10), (39.8, 10.6, 9))):
            wf.cube([X(xx, ww), 39.95, -15.6], [ww, 0.5, 10.8], skin(i + 2, 0, (0, 0.5)))
            wft.cube([X(xx, ww), 39.95, -4.8], [ww, 0.5, back], skin(i + 2, 3, (0.5, 1)))
        for xx in (29, 39.4):
            wf.cube([X(xx, 0.8), 39.75, -15.6], [0.8, 0.9, 10.8], SHIN)
            wft.cube([X(xx, 0.7), 39.8, -4.8], [0.7, 0.8, 8.6], SHIN)
        fore.cube([X(48.6, 3.8), 38.6, -19], [3.8, 3.8, 4], WINGBONE)
        th = m.bone("thumb_" + side, fore, (50 * sx, 40.4, -18.6))
        th.cube([X(49.2, 1.7), 39.7, -22.4], [1.7, 1.7, 4.4], SHIN, rotation=[-12, -12 * sx, 0], pivot=[50 * sx, 40.4, -18.6])
        th.cube([X(49.9, 1.1), 39.9, -25], [1.1, 1.2, 3.2], CLAW, rotation=[10, -20 * sx, 0], pivot=[50.4 * sx, 40.5, -22])
        wrist = (50.5 * sx, 40.4, -17)
        for i, (name, yaw, k) in enumerate((("wing_tip_", 5, 1.0), ("finger_2_", 32, 1.02), ("finger_3_", 59, 0.94), ("finger_4_", 86, 0.86))):
            segs = tuple((l * k, t * (1 - 0.06 * i)) for l, t in ((9.5, 2.1), (8, 1.7), (6, 1.2)))
            deep = (5, 9, 7) if i < 3 else (3, 4, 3)
            webs = tuple((x0 * k, w * k, d, sc) for (x0, w, sc), d in zip(((0.5, 7.5, 0), (8, 8, 2), (16, 7, 4)), deep))
            finger(m, name + side, fore, wrist, yaw, sx, segs, webs, (WINGBONE, SHIN, lambda j, sc, i=i: skin(j + 4 * i, sc)), lift=-0.2 * i)


def paw(m, name, foot, at, yaw, sx, size, length):
    """A blunt toe and its short claw."""
    b = m.bone(name, foot, at)
    x, y, z = at
    r, piv = [0, -yaw * sx, 0], [x, y, z]
    b.cube([x - size / 2, y - size * 0.55, z - length], [size, size * 1.0, length + 1.2], SHIN, rotation=r, pivot=piv)
    b.cube([x - size * 0.57, y - size * 0.62, z - length - 0.2], [size * 1.14, size * 1.14, 2.2], SHIN, rotation=r, pivot=piv)
    a = math.radians(yaw)
    tip = (x + math.sin(a) * sx * length, y, z - math.cos(a) * length)
    c = m.bone(name + "_claw", b, tip)
    c.cube([tip[0] - size * 0.26, y - 0.8, tip[2] - 2.6], [size * 0.52, size * 0.55, 3], CLAW, rotation=[16, -yaw * sx, 0], pivot=list(tip))


def legs(m, chest, hips):
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)

        def at(p, dy=0.0, dz=0.0):
            return (p[0] * sx, p[1] + dy, p[2] + dz)

        def on(p, q, u):
            return tuple(i + (j - i) * u for i, j in zip(at(p), at(q)))

        def part(bone, p, q, u, v, size, mat, extra=1.5, dz=0.0):
            a, b = on(p, q, u), on(p, q, v)
            along(bone, (a[0], a[1], a[2] + dz), (b[0], b[1], b[2] + dz), size, mat, extra)

        s, e, w = FORE
        fu = m.bone("foreleg_upper_" + side, chest, at(s))
        part(fu, s, e, -0.3, 0.55, (7.6, 9.4), COAT_S)
        part(fu, s, e, 0.3, 1.05, (6.6, 7), COAT_S)
        for k, (u, dz) in enumerate(((0.05, -2), (0.45, -3), (0.5, 1.5))):
            c = on(s, e, u)
            lock(fu, (c[0] + 3.5 * sx, c[1], c[2] + dz), 7, 5.4, 18, -40, sx, TUFT_W if k == 1 else TUFT)
        fl = m.bone("foreleg_lower_" + side, fu, at(e))
        part(fl, e, w, -0.12, 0.55, (6, 6.4), COAT_S)
        part(fl, e, w, 0.45, 1.02, (4.8, 5), SHIN)
        for dx, yaw in ((-2.2, -10), (0, 0), (2.2, 10)):  # down down to its wrists, like trousers
            c = on(e, w, 0.42)
            ray(fl, (c[0] + dx * sx, c[1], c[2] + 2.4), 5.4, 3.0, TUFT, -44, yaw, sx, h=0.4)
        ff = m.bone("forefoot_" + side, fl, at(w))
        ff.cube([X(7, 7), 0.6, -20.4], [7, 4.8, 7.6], SHIN)
        ff.cube([X(7.6, 5.8), 4.6, -19], [5.8, 1.6, 5.4], COAT_S, rotation=[9, 0, 0], pivot=[10.5 * sx, 5, -14])
        for k, (dx, yaw) in enumerate(((7.9, -18), (10.5, 0), (13.1, 18))):
            paw(m, "toe_fore_%s_%d" % (side, k + 1), ff, (dx * sx, 1.9, -20), yaw, sx, 2.7, 3.6)

        h, n, k_, a_ = HIND
        hu = m.bone("hindleg_upper_" + side, hips, at(h))
        part(hu, h, n, -0.35, 0.55, (8.8, 13), COAT, dz=0.8)
        part(hu, h, n, 0.25, 1.08, (7.4, 8.4), COAT_S)
        for k, (u, dz) in enumerate(((-0.1, -4), (-0.05, 1), (0.45, -2), (0.4, 3), (0.85, 0))):
            c = on(h, n, u)
            lock(hu, (c[0] + (4.2 if k < 4 else 3.4) * sx, c[1], c[2] + dz), 7.4, 5.6, 18, -34, sx, (TUFT, TUFT_V, TUFT_W, TUFT, TUFT_W)[k])
        hl = m.bone("hindleg_lower_" + side, hu, at(n))
        part(hl, n, k_, -0.1, 0.65, (6.4, 6.6), COAT_S)
        part(hl, n, k_, 0.5, 1.08, (5, 5), SHIN)
        for dx, yaw in ((-2, -10), (2, 10)):
            c = on(n, k_, 0.45)
            ray(hl, (c[0] + dx * sx, c[1] + 2, c[2]), 5.6, 3.4, TUFT, 6, yaw, sx, h=0.4)
        ho = m.bone("hindleg_hock_" + side, hl, at(k_))
        part(ho, k_, a_, -0.15, 1.1, (4.8, 4.8), SHIN)
        hf = m.bone("hindfoot_" + side, ho, at(a_))
        hf.cube([X(6.9, 7.8), 0.6, 4.6], [7.8, 4.8, 8], SHIN)
        hf.cube([X(7.5, 6.6), 4.6, 5.8], [6.6, 1.5, 5], COAT_S, rotation=[9, 0, 0], pivot=[10.8 * sx, 5, 10.8])
        for k, (dx, yaw) in enumerate(((8, -17), (10.8, 0), (13.6, 17))):
            paw(m, "toe_hind_%s_%d" % (side, k + 1), hf, (dx * sx, 1.9, 5), yaw, sx, 2.9, 3.8)


def rump(m, body):
    hips = m.bone("hips", body, (0, 34, 8))
    hips.cube([-8.4, 26.4, 5.5], [16.8, 16.8, 12.5], COAT)
    hips.cube([-6.6, 28.6, 16.6], [13.2, 12.6, 5.4], COAT)
    hips.cube([-5.6, 24.4, 6], [11.2, 3, 10], SKIN)
    for sx in (-1, 1):
        for k, (y, z) in enumerate(((38.6, 9), (38.2, 14.6), (33.5, 16))):
            lock(hips, ((8.2 if k < 1 else 7.4) * sx, y, z), 8, 5.6, 17, -8, sx, TUFT_V if k == 1 else TUFT)
        fluff(hips, (5.6 * sx, 42.6, 11), 8, 5, 10, 24, sx, TUFT_W)
    fan(m, "spine_5", hips, (0, 43.4, 7), 8, 5)
    fan(m, "spine_6", hips, (0, 42.6, 14), 7.6, 4.6, (TUFT_V, TUFT))
    return hips


def tail(m, hips):
    parent = hips
    for i in range(8):
        py, pz = 35.5 - 0.75 * i, 20.5 + 4.8 * i
        t = m.bone("tail_%d" % (i + 1), parent, (0, py, pz))
        w = 11.2 - 0.98 * i
        t.cube([-w / 2, py - w * 0.42, pz - 0.8], [w, w * 0.84, 6.4], COAT if i < 4 else COAT_S)
        t.cube([-w * 0.38, py - w * 0.52, pz - 0.6], [w * 0.76, w * 1.02, 6.0], COAT if i < 4 else COAT_S)
        if i % 2 == 0:
            fluff(t, (0, py + w * 0.46, pz + 0.6), 6.6 - 0.3 * i, 4.6 - 0.2 * i, 26, 0, 1, TUFT_V if i % 4 == 0 else TUFT)
        for sx in (-1, 1):
            lock(t, (w * 0.46 * sx, py + 0.4 - 0.8 * (i % 2), pz), 6.6 - 0.25 * i, 4.8 - 0.25 * i, 18, -2, sx, TUFT if i % 2 else TUFT_W)
        parent = t
    end = (0, 29.5, 58.9)
    fin = m.bone("tail_fin", parent, end)
    fin.cube([-1.9, 27.6, 58], [3.8, 3.8, 4.4], COAT_S)
    fluff(fin, (0, 30.6, 60.6), 11, 4.6, 16, 0, 1, TUFT)
    fluff(fin, (0, 28.4, 60.6), 10, 4.6, -16, 0, 1, TUFT_W)
    for side, sx in (("right", -1), ("left", 1)):
        b = m.bone("fin_" + side, fin, (1.2 * sx, 29.5, 60))
        for k, (dy, p, yaw, l) in enumerate(((0.8, 10, 16, 12), (0, -4, 32, 11), (-1, -20, 18, 10), (1.4, 28, 24, 9.5))):
            (lock if k == 1 else fluff)(b, (1.4 * sx, 29.5 + dy, 60.4), l, 5, *((yaw, p) if k == 1 else (p, yaw)), sx, (TUFT_V, TUFT, TUFT_W, TUFT)[k])


def build():
    m = Model(M, density=1.0, bounds=(10, 6, 2))
    root = m.bone("root", None, (0, 0, 0))
    body = m.bone("body", root, (0, 34, -2))
    torso(m, body)
    chest = breast(m, body)
    skull(m, neck(m, chest))
    wings(m, chest)
    hips = rump(m, body)
    legs(m, chest, hips)
    tail(m, hips)
    return m


if __name__ == "__main__":
    write(build())
    if VEIL:  # only its skin is its own
        for f in ("geo/%s.geo.json", "animations/%s.animation.json"):
            if os.path.exists(os.path.join(ASSETS, f % M)):
                os.remove(os.path.join(ASSETS, f % M))
