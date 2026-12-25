#!/usr/bin/env python3
"""The True Wyrm (docs/25): the sky's summoned boss. Eighty blocks of the oldest thing up there, so big and so long adrift that ground has
grown on it. No dragon: no horns, wings or legs, a blunt head that is mostly jaw, blades of old scale swept back from it like the tail
of a comet, and three stars of pale gold burning in its back.

Its links hang on nothing here: boss/WyrmTrail lays each where the body is, joint to joint, and client/TrueWyrmRenderer works its
scales and fins. The measures are boss/WyrmRules' (LINK, NECK, THICK, STARS, ISLETS, back()): change both.
Two rows of blades leave the middle of its back clear, 0.12 blocks over the trunk: people stand there.

Bones: head_at (placed by the game), head (moved by the clips), jaw, tongue, eye_*, brow_*, crest_head, frill_*, whisker_* and barbel_* (three
lengths each); body_0..29, spine_* (back blades), fin_left_*, fin_right_*, star_0..2.

Usage (repo root): python3 scripts/models/true_wyrm.py && python3 scripts/models/true_wyrm_anims.py && python3 scripts/etf-pack.py
"""
import math

from detail_kit import eye, flat
from dragon_body import belly, forward_horny, horny, lit, plate, scales, write
from dragon_rig import ray
from mobgen import Material, Model, mix
from serpent_body import feeler, ribbon

M = "true_wyrm"
LINKS, LINK, NECK = 30, 2.6 * 16, 2.2 * 16
STARS, ISLETS = (6, 13, 20), (9, 17)
THICK = ((0, 2.6, 2.4), (0.1, 3.4, 3.2), (0.3, 4.4, 3.8), (0.55, 4.0, 3.4), (0.8, 2.6, 2.4), (1, 1.0, 1.2))
Y, OVER = 32.0, 9.0
CYAN, GOLD = (63, 230, 210), (255, 236, 176)

HIDE = scales((116, 128, 186), (142, 154, 210), (196, 206, 244), 1, cell=(4, 3), depth=24, sheen=(170, 214, 240))
FINE = scales((150, 162, 216), (178, 190, 236), (222, 230, 252), 2, cell=(3, 3), depth=20, sheen=(196, 234, 248))
PLATE = plate((198, 210, 242), (246, 250, 255), 4)
PLATE_D = plate((156, 164, 222), (216, 222, 252), 5)
BLADE, TIP = plate((176, 188, 236), (234, 242, 255), 6), horny((170, 184, 236), (250, 253, 255), 7, rings=4)
BELLY = belly((226, 232, 250), 8)
TOOTH = forward_horny((186, 178, 168), (250, 246, 232), 10)
MOUTH = flat((62, 44, 104), var=6, edge=0.1, seed=11)
TONGUE = flat((120, 92, 176), var=6, edge=0.1, seed=12)
HAIR = horny((168, 184, 236), (246, 252, 255), 13, rings=3)
SOCKET = plate((58, 60, 112), (110, 118, 180), 14)
for mat, col, a in ((HIDE, (112, 130, 220), 0.2), (FINE, (136, 154, 232), 0.22), (BELLY, (150, 166, 236), 0.2), (PLATE, (160, 184, 240), 0.24), (PLATE_D, (138, 146, 230), 0.2),
                    (BLADE, (150, 164, 244), 0.28), (TIP, (190, 206, 250), 0.34), (HAIR, (150, 190, 240), 0.3)):
    mat.glow_fn = lambda f, x, y, w, h, g=lit(col, a): g  # or the End's light turns it to grey-brown
EYE = eye(GOLD, (255, 252, 232), slit=(26, 22, 50))
EYE.glow_fn = lambda f, x, y, w, h: None if f in ("east", "west") and w >= 3 and x == w // 2 else lit(GOLD, 1.0)


def throat():
    """The back of its mouth: the breath it holds."""
    def fn(face, x, y, w, h, rng):
        k = 1 - math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 1.6
        return mix((20, 70, 90), (190, 255, 246), max(0, k))
    return Material(CYAN, fn=fn, glow_fn=lambda f, x, y, w, h: lit(CYAN, 0.9 * max(0.15, 1 - math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 1.6)), seed=15)


def star():
    def fn(face, x, y, w, h, rng):
        k = 1 - max(abs((x + 0.5) / w - 0.5), abs((y + 0.5) / h - 0.5)) * 1.5
        return mix((255, 226, 140), (255, 254, 240), max(0, min(1, k + rng.uniform(-0.1, 0.1))))
    return Material(GOLD, fn=fn, glow_fn=lambda f, x, y, w, h: lit((255, 240, 196), 1.0), seed=16)


STAR = star()


def ground(seed, top):
    """End Stone, or what lies on it: violet Breath Moss, as in the Grove."""
    def fn(face, x, y, w, h, rng):
        n = ((x * 7 + y * 13 + seed * 5) ^ (x * y + seed)) % 9
        if top and (face == "up" or face not in ("down",) and y < 1 + n % 3):
            return mix((112, 74, 150), (168, 128, 206), n / 8)
        c = mix((198, 200, 142), (236, 238, 190), n / 8)
        return mix(c, (150, 150, 104), 0.5) if n in (2, 7) and rng.random() < 0.6 else c
    return Material((221, 223, 165), fn=fn, seed=seed, glow_fn=lambda f, x, y, w, h: lit((150, 150, 120), 0.1))


STONE, MOSS = ground(20, False), ground(21, True)
STEM = horny((96, 70, 108), (150, 116, 160), 22, rings=6)
CAP = flat((158, 84, 176), var=9, edge=0.22, seed=23)
LAMP = Material((240, 214, 255), glow=lit((226, 190, 255), 0.8), seed=24)


def thick(u, of):
    for a, b in zip(THICK, THICK[1:]):
        if u <= b[0]:
            t = (u - a[0]) / (b[0] - a[0])
            t = t * t * (3 - 2 * t)
            return a[of] + (b[of] - a[of]) * t
    return THICK[-1][of]


FINS = {(k, sx): ribbon((84, 96, 178), (196, 236, 252), 30 + k, sx, glow=0.6, cut=2.4, rays=4) for k in range(3) for sx in (-1, 1)}


def fin(i, sx):
    return FINS[i % 3, sx]


def share(m):
    """Links wear the same few patches of skin, a little stretched: a skin for each of thirty would fill two thousand rows."""
    first = {}
    for b in m.bones:
        if not b.name.startswith(("body_", "spine_", "fin_")):
            continue
        for c in b.cubes:
            for o in first.setdefault(id(c.mat), []):
                if all(0.68 < x / y < 1.45 for x, y in zip(c.size, o.size)):
                    c.like = o
                    break
            else:
                first[id(c.mat)].append(c)


def link(m, i):
    u = (i + 0.5) / LINKS
    w, h = thick(u, 1) * 16, thick(u, 2) * 16
    z, top = i * LINK, Y + h / 2
    b = m.bone("body_%d" % i, None, (0, Y, z))
    L = LINK
    b.cube([-w * 0.42, Y - h / 2, z - OVER], [w * 0.84, h, L + OVER], HIDE)
    b.cube([-w / 2, Y - h * 0.32, z - OVER * 0.8], [w, h * 0.62, L + OVER * 0.8], FINE)
    b.cube([-w * 0.34, Y - h / 2 - 2.2, z - 2], [w * 0.68, 5, L + 5], BELLY, rotation=[-3.5, 0, 0], pivot=[0, Y - h / 2, z])
    # the way along its back: plates that lap over one another
    b.cube([-w * 0.27, top - 2.4, z - 3], [w * 0.54, 4, L + 7], PLATE if i % 2 else PLATE_D, rotation=[1.6, 0, 0], pivot=[0, top, z])
    for sx in (-1, 1):
        b.cube([sx * w * 0.5 - 2, Y + h * 0.02, z + 1], [4, h * 0.3, L + 9], PLATE if i % 2 else PLATE_D, rotation=[0, 5 * sx, -14 * sx], pivot=[sx * w * 0.5, Y + h * 0.2, z])
        b.cube([sx * w * 0.47 - 1.6, Y - h * 0.36, z + 5], [3.4, h * 0.3, L + 6], PLATE_D if i % 2 else PLATE, rotation=[0, 5 * sx, 12 * sx], pivot=[sx * w * 0.47, Y - h * 0.2, z])
    s = m.bone("spine_%d" % i, b, (0, top - 3, z + 4))
    k = (0.62 + 0.5 * math.sin(math.pi * min(1, u * 1.15 + 0.1))) * (0.88 + 0.24 * ((i * 7) % 5) / 4)
    for sx in (-1, 1):
        for n, (dx, dz, l, p, yw, wd) in enumerate(((0.36, 4, 40, 23, 7, 9), (0.42, 24, 30, 17, 13, 7), (0.49, 12, 34, 5, 20, 7.5))):
            if i in ISLETS and n == 1:
                continue
            at = (sx * w * dx, top - (1.5 if n < 2 else h * 0.18), z + dz)
            wd *= min(1, w / 48)
            e = ray(s, at, l * k * 0.62, wd, BLADE, p, yw, sx, h=wd * 0.5)
            ray(s, tuple(a + (c - a) * 0.86 for a, c in zip(at, e)), l * k * 0.6, wd * 0.62, TIP, p - 9, yw + 3, sx, h=wd * 0.34)
    if 1 <= i < LINKS - 1:
        f = (18 + 34 * math.sin(math.pi * min(1, u * 0.9 + 0.08))) * (0.9 + 0.2 * (i % 2))
        for side, sx in (("left", 1), ("right", -1)):
            x0 = w * 0.47
            fb = m.bone("fin_%s_%d" % (side, i), b, (sx * x0, Y - h * 0.2, z + 6))
            fb.cube([x0 - 1 if sx > 0 else -x0 - f + 1, Y - h * 0.2 - 0.5, z], [f, 1, L + 7], fin(i, sx), rotation=[0, -9 * sx, 0], pivot=[sx * x0, Y, z])
            ray(fb, (sx * x0, Y - h * 0.2, z + 5), f * 1.12, 4 * min(1, w / 48) + 0.6, TIP, 0, 66, sx, h=2.6)
    if i in (3, 11, 16, 23):  # an old skin it never quite got out of
        for n, (dx, l) in enumerate(((-0.24, 46), (0.05, 62), (0.3, 38))):
            b.cube([dx * w, Y - h / 2 - 1.2, z + 8], [14, 0.8, l], RAG[n], rotation=[-17 - 7 * n, 6 * (n - 1), 0], pivot=[dx * w, Y - h / 2, z + 8])
    return b, w, h, top, z


def rag(seed):
    def torn(face, x, y, w, h):
        a = y / h if face == "up" else 1 - y / h
        return (x * 5 + seed * 3 + int(a * h) * 7) % 11 < 11 * (a - 0.35) * 0.95

    def fn(face, x, y, w, h, rng):
        if face not in ("up", "down") or torn(face, x, y, w, h):
            return (0, 0, 0, 0)
        return (*mix((168, 174, 214), (236, 238, 250), rng.random() * 0.7), 255)
    return Material((200, 206, 236), fn=fn, seed=seed, glow_fn=lambda f, x, y, w, h: None if f not in ("up", "down") or torn(f, x, y, w, h) else lit((150, 160, 220), 0.2))


RAG = [rag(80 + n) for n in range(3)]


def add_star(m, n, b, w, top, z):
    zc = z + LINK / 2
    for a in range(6):  # scales grown up round it like a crown
        r = math.radians(a * 60 + 30)
        x, zz = math.sin(r) * 13, math.cos(r) * 13
        b.cube([x - 4, top - 4, zc + zz - 2.5], [8, 13, 5], SOCKET, rotation=[-math.cos(r) * -24, 0, -math.sin(r) * 24], pivot=[x, top - 2, zc + zz])
    s = m.bone("star_%d" % n, b, (0, top + 13, zc))
    s.cube([-7, top + 4, zc - 7], [14, 18, 14], STAR, rotation=[0, 0, 0])
    s.cube([-9.5, top + 8.5, zc - 5], [19, 9, 10], STAR, rotation=[0, 45, 0], pivot=[0, top + 13, zc])
    s.cube([-4.5, top + 1, zc - 4.5], [9, 25, 9], STAR, rotation=[0, 45, 0], pivot=[0, top + 13, zc])


def islet(b, n, w, top, z):
    """A piece of ground that came to rest on it and stayed: stone to stand on, moss, and a small chorus tree to one side."""
    up = 0.45 * 16
    zc = z + LINK / 2
    sx = 1 if n else -1
    b.cube([-w * 0.44, top - 5, zc - 34], [w * 0.88, 5 + up, 66], STONE)
    b.cube([-w * 0.5, top - 3, zc - 24], [w, 2.6 + up, 44], STONE)
    b.cube([-w * 0.41, top - 2, zc - 30], [w * 0.8, 3.4 + up, 40], MOSS)
    b.cube([w * 0.1 if sx > 0 else -w * 0.36, top - 2, zc + 6], [w * 0.26, 3.0 + up, 24], MOSS)
    for x, zz, s in ((0.5, -14, 15), (-0.52, 8, 13), (0.47, 14, 11)):
        b.cube([x * w - s / 2, top - 12, zc + zz - s / 2], [s, 15, s], STONE, rotation=[0, 20, 8 * x], pivot=[x * w, top, zc + zz])
    x, g = sx * w * 0.36, top + up
    b.cube([x - 2.5, g - 1, zc - 2.5], [5, 34, 5], STEM, rotation=[0, 0, -5 * sx], pivot=[x, g, zc])
    b.cube([x + 3 * sx - 17, g + 30, zc - 17], [34, 5, 34], CAP, rotation=[4, 20, -4 * sx], pivot=[x, g + 30, zc])
    b.cube([x + 3 * sx - 11, g + 34, zc - 11], [22, 4, 22], CAP, rotation=[4, 20, -4 * sx], pivot=[x, g + 30, zc])
    for dx, dz in ((-10, 8), (9, -9), (6, 11)):
        b.cube([x + 3 * sx + dx - 1.5, g + 24, zc + dz - 1.5], [3, 6, 3], LAMP)
    b.cube([-sx * w * 0.3 - 2, g - 1, zc + 8], [4, 11, 4], STEM)
    b.cube([-sx * w * 0.3 - 7, g + 9, zc + 3], [14, 3, 14], CAP)


def tail(m, b, z):
    for sx in (-1, 1):
        for k, (l, wd, yw) in enumerate(((120, 26, 7), (100, 24, 20), (74, 20, 36))):
            b.cube([0.5 if sx > 0 else -0.5 - wd, Y - 0.5 - 0.6 * k, z + 22], [wd, 1, l], ribbon((84, 96, 178), (206, 240, 252), 60 + k, sx, glow=0.7, cut=3, rays=4), rotation=[0, yw * sx, 0], pivot=[0, Y, z + 24])
            ray(b, (0, Y, z + 22), l * 0.9, 4, TIP, 0, yw, sx, h=2.4)
    ray(b, (0, Y + 2, z + 20), 84, 6, BLADE, 6, 0, 1, h=5)


def head(m):
    at = m.bone("head_at", None, (0, Y, -8))
    h = m.bone("head", at, (0, Y, -8))
    z = -8.0
    h.cube([-21, Y - 14, z - 44], [42, 34, 50], FINE)                                              # skull
    h.cube([-24, Y - 11, z - 34], [48, 22, 32], HIDE)                                              # cheeks
    h.cube([-17, Y - 9, z - 74], [34, 22, 34], FINE, rotation=[4, 0, 0], pivot=[0, Y, z - 42])      # muzzle, in two steps
    h.cube([-14.5, Y - 8, z - 96], [29, 17, 26], FINE, rotation=[7, 0, 0], pivot=[0, Y, z - 42])
    h.cube([-16.5, Y - 7, z - 102], [33, 13, 12], HIDE, rotation=[8, 0, 0], pivot=[0, Y, z - 42])   # blunt at the nose
    h.cube([-10, Y + 12, z - 86], [20, 5, 50], PLATE, rotation=[7, 0, 0], pivot=[0, Y, z - 42])
    h.cube([-14, Y + 17, z - 46], [28, 6, 48], PLATE_D, rotation=[4, 0, 0], pivot=[0, Y + 18, z - 40])
    h.cube([-7, Y + 21, z - 58], [14, 4, 52], PLATE, rotation=[6, 0, 0], pivot=[0, Y + 18, z - 40])
    h.cube([-14, Y - 12, z - 92], [28, 3, 78], MOUTH, rotation=[3, 0, 0], pivot=[0, Y, z - 42])
    h.cube([-18, Y - 15.5, z - 43], [36, 3, 43], MOUTH)
    h.cube([-12, Y - 22, z - 15], [24, 15, 2], throat())
    h.cube([-14, Y - 15, z - 14], [28, 28, 26], HIDE)                                              # the joint of its neck, seen as it turns its head
    for sx in (-1, 1):
        h.cube([sx * 9 - 3.5, Y + 3, z - 105], [7, 7, 8], HIDE, rotation=[9, 10 * sx, 0], pivot=[sx * 9, Y, z - 90])
        h.cube([sx * 15.5 - 2, Y - 8, z - 92], [4, 8, 52], PLATE_D, rotation=[5, 3 * sx, 0], pivot=[sx * 16, Y, z - 42])   # its lip
        for k in range(8):
            l = (15, 11, 9, 12, 8, 9, 7, 6)[k]
            h.cube([sx * (13.2 + 0.35 * k) - 1.6, Y - 9.5 - l + 0.55 * k, z - 98 + 8.4 * k], [3.2, l + 3, 4], TOOTH)
        side = "left" if sx > 0 else "right"
        e = m.bone("eye_" + side, h, (sx * 23, Y + 7, z - 30))
        e.cube([sx * 22.6 - 3, Y + 1, z - 38], [6, 11, 15], EYE)
        h.cube([sx * 23 - 2.6, Y - 1, z - 41], [5, 15, 21], SOCKET)
        for k, (dz, s) in enumerate(((-13, 5), (-5, 3.6))):  # and two that have gone blind
            h.cube([sx * 24 - 1.4, Y + 5 - k, z + dz], [2.8, s, s], SOCKET)
        b = m.bone("brow_" + side, h, (sx * 22, Y + 14, z - 34))
        b.cube([sx * 22 - 4.5, Y + 11.5, z - 44], [9, 7, 32], PLATE, rotation=[7, 9 * sx, -10 * sx], pivot=[sx * 22, Y + 14, z - 28])
        ray(b, (sx * 24, Y + 16, z - 22), 36, 6, BLADE, 20, 24, sx, h=4)
        f = m.bone("frill_" + side, h, (sx * 21, Y, z - 4))                                        # blades back from its cheeks
        for k, (y, l, p, yw) in enumerate(((13, 74, 26, 20), (6, 84, 11, 28), (-2, 78, -5, 31), (-9, 60, -20, 27))):
            q = ray(f, (sx * 20, Y + y, z - 6), l * 0.55, 10 - k, BLADE, p, yw, sx, h=5)
            ray(f, tuple(a + (c - a) * 0.88 for a, c in zip((sx * 20, Y + y, z - 6), q)), l * 0.56, 6.4 - 0.6 * k, TIP, p - 7, yw + 4, sx, h=3.4)
        feeler(m, "whisker_" + side, h, (sx * 14, Y - 1, z - 96), 58, sx, [(42, 4.4), (46, 3.2), (52, 2.2)], (PLATE_D, HAIR, TIP), pitch=-3)
        feeler(m, "barbel_" + side, h, (sx * 17, Y - 9, z - 58), 40, sx, [(24, 3.4), (26, 2.6), (24, 1.8)], (PLATE_D, HAIR, TIP), pitch=-13)
    c = m.bone("crest_head", h, (0, Y + 20, z - 14))                                               # the comet's tail
    for dx, dz, l, p, yw, wd in ((0, -20, 100, 27, 0, 11), (8, -14, 92, 21, 9, 10), (-8, -14, 92, 21, 9, 10), (15, -6, 80, 15, 15, 9), (-15, -6, 80, 15, 15, 9), (0, 0, 74, 14, 0, 10),
                                 (5, -30, 60, 44, 6, 8), (-5, -30, 60, 44, 6, 8)):
        sx = 1 if dx >= 0 else -1
        root = (dx, Y + 20 - abs(dx) * 0.25, z + dz)
        q = ray(c, root, l * 0.52, wd, BLADE, p, yw, sx, h=wd * 0.5)
        ray(c, tuple(a + (e - a) * 0.88 for a, e in zip(root, q)), l * 0.56, wd * 0.62, TIP, p - 9, yw + 2, sx, h=wd * 0.34)
    j = m.bone("jaw", h, (0, Y - 11, z - 12))
    j.cube([-19, Y - 27, z - 42], [38, 14, 42], HIDE)
    j.cube([-15.5, Y - 25, z - 92], [31, 11, 54], HIDE)
    j.cube([-13, Y - 28, z - 88], [26, 6, 84], BELLY)
    j.cube([-13, Y - 14.6, z - 88], [26, 2, 76], MOUTH)
    for sx in (-1, 1):
        for k in range(7):
            l = (13, 10, 8, 11, 8, 7, 6)[k]
            j.cube([sx * (12.4 + 0.3 * k) - 1.5, Y - 16, z - 89 + 9 * k], [3, l, 3.6], TOOTH)
        for y, l, p in ((-17, 52, -10), (-23, 44, -20)):
            ray(j, (sx * 17, Y + y, z - 20), l, 6, BLADE, p, 20, sx, h=4)
    t = m.bone("tongue", j, (0, Y - 13, z - 24))
    t.cube([-5, Y - 13, z - 76], [10, 3, 54], TONGUE)


def build():
    m = Model(M, density=0.5, bounds=(40, 12, 2.0))
    head(m)
    for i in range(LINKS):
        b, w, h, top, z = link(m, i)
        if i in STARS:
            add_star(m, STARS.index(i), b, w, top, z)
        if i in ISLETS:
            islet(b, ISLETS.index(i), w, top, z)
        if i == LINKS - 1:
            tail(m, b, z)
    share(m)
    write(m)


if __name__ == "__main__":
    build()
