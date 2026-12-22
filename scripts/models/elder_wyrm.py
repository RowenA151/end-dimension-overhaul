#!/usr/bin/env python3
"""The Elder Wyrm (docs/19): a Wyrm that has gone on growing for longer than its domain has stood, and the only one that lets
itself be ridden.

Moon-pale where the young ones are night-dark: pearl and lilac scales, twenty links and a tail like a trailing fan, three of neck
carried high. It wears its age: antlers that branch, a mane in long locks down its neck and shoulders, a beard, moustaches
twice the length of its face, a sail of thin skin along its spine and broad ribbon fins down its sides. Across its shoulders the
scales have grown together into one plate of dark nacre with a rim of old gold, and that is where you sit.

Bones: serpent_body.py's (body_1..20, tail_tip, spine_*, fin_*, neck_1..3, crest_1..3), saddle, head, jaw, tongue, eye_*, lip, brow_*,
frill_* and frill_tip_*, whisker_* and barbel_* (three lengths each), beard (three), mane_<side>_<k> (three lengths each), tail_fan_*, foreleg_* /
foreleg_low_* / foreleg_foot_*, the same for hindleg.

The rider's seat: the top of the saddle, y 14.3 z -8, is ElderWyrm.SADDLE_Y and SADDLE_Z.

Usage (repo root): python3 scripts/models/elder_wyrm.py && python3 scripts/models/elder_wyrm_anims.py && python3 scripts/etf-pack.py
"""
import math

from detail_kit import eye, flat
from dragon_body import belly, forward_horny, horny, lit, plate, scales, write
from dragon_rig import horn, ray
from mobgen import Material, Model, mix
from serpent_body import Look, feeler, link, neck_link, ribbon, smooth, standing

M = "elder_wyrm"
N, SEG, Y, Z0 = 20, 5.0, 8.5, -12.0
PROFILE = [(0.0, 9.6, 7.8), (0.12, 10.6, 8.6), (0.3, 10.2, 8.4), (0.5, 8.6, 7.2), (0.72, 6.2, 5.6), (0.9, 4.2, 4.2), (1.0, 3.2, 3.4)]
CYAN, PALE, GOLD = (63, 230, 210), (200, 255, 246), (232, 223, 174)

HIDE = scales((172, 178, 220), (206, 212, 244), (242, 248, 255), 1, cell=(4, 3), depth=22, sheen=(196, 236, 246))
FINE = scales((192, 198, 232), (222, 228, 250), (250, 254, 255), 2, cell=(3, 3), depth=18, sheen=(206, 244, 248))
SMALL = scales((156, 158, 206), (188, 190, 228), (226, 230, 250), 3, cell=(3, 3), depth=14)
PEARL = plate((190, 206, 236), (252, 254, 255), 4)
PEARL_D = plate((166, 164, 220), (226, 226, 252), 5)
BLADE, TIP = plate((182, 184, 238), (238, 242, 255), 6), horny((196, 180, 240), (252, 248, 255), 7, rings=5)
BELLY = belly((234, 238, 252), 8)
HORN = horny((168, 170, 172), (244, 248, 240), 9, rings=6)
CLAW = forward_horny((120, 108, 140), (240, 232, 214), 10)
MOUTH = flat((128, 72, 140), var=7, edge=0.1, seed=11)
TONGUE = flat((200, 130, 214), var=6, edge=0.1, seed=12)
HAIR = horny((176, 190, 236), (246, 252, 255), 13, rings=3)
for mat, col, a in ((HIDE, (140, 156, 230), 0.26), (FINE, (156, 170, 236), 0.28), (SMALL, (126, 134, 210), 0.22), (BELLY, (160, 172, 236), 0.24), (HORN, (190, 206, 200), 0.24),
                    (PEARL, (170, 196, 240), 0.28), (PEARL_D, (150, 150, 230), 0.24), (BLADE, (160, 160, 244), 0.32), (TIP, (210, 200, 250), 0.34), (HAIR, (150, 200, 240), 0.32)):
    mat.glow_fn = lambda f, x, y, w, h, g=lit(col, a): g  # or the End's light turns it to grey-brown
EYE = eye(GOLD, (255, 250, 226), slit=(30, 22, 44))
EYE.glow_fn = lambda f, x, y, w, h: None if f in ("east", "west") and w >= 3 and x == w // 2 else lit(GOLD, 0.95)


def nacre(face, x, y, w, h, rng):
    """The saddle: dark mother-of-pearl, worn bright in the middle, with a rim of old gold."""
    if min(w, h) > 4 and (x in (0, w - 1) or y in (0, h - 1)) or y == h - 1 and face != "up":
        c = mix((206, 200, 160), (246, 242, 206), rng.random() * 0.6)
    else:
        sheen = 0.5 + 0.5 * math.sin(x * 0.7 + y * 0.45)
        c = mix(mix((74, 58, 116), (104, 96, 168), sheen), (150, 196, 214), 0.35 * max(0, math.sin(x * 0.4 - y * 0.8 + 1)))
        if face == "up":
            c = mix(c, (206, 196, 236), 0.45 * max(0, 1 - math.hypot((x - w / 2) / w, (y - h / 2) / h) * 2.6))
    n = rng.uniform(-4, 4)
    return (*(v + n for v in c), 255)


SADDLE = Material((90, 74, 136), fn=nacre, seed=14)
SADDLE.glow_fn = lambda f, x, y, w, h: lit(GOLD, 0.3) if min(w, h) > 4 and (x in (0, w - 1) or y in (0, h - 1)) else lit((90, 80, 170), 0.12)


def fin(i, sx):
    return ribbon((124, 112, 200), (214, 246, 255), 20 + i, sx, glow=0.6, cut=2.0)


def sail(i):
    return standing((136, 120, 210), (222, 240, 255), 60 + i, glow=0.55)


LOOK = Look(HIDE, FINE, BELLY, (PEARL, PEARL_D), (BLADE, TIP), fin, SMALL, sail)


def leg(m, kind, parent, at, sx, k=1.0):
    side = "left" if sx > 0 else "right"
    x, y, z = at
    u = m.bone("%s_%s" % (kind, side), parent, at)
    u.cube([x - 1.9 * k, y - 3.6, z - 2.2 * k], [3.8 * k, 5.4, 4.4 * k], FINE)
    u.cube([x - 1.4 * k + 0.7 * sx, y - 1.6, z - 1.6], [2.9 * k, 3.0, 4.8], PEARL_D, rotation=[16, 8 * sx, 0], pivot=[x, y, z])
    u.cube([x - 1.2 * k + 0.8 * sx, y - 3.4, z - 1.0], [2.5 * k, 2.4, 4.0], PEARL, rotation=[14, 8 * sx, 0], pivot=[x, y - 2, z])
    ray(u, (x + 0.8 * sx, y + 0.4, z + 1.8), 5.4, 1.1, HAIR, 10, 12, sx, h=1.0)                  # a lock behind the shoulder
    ray(u, (x + 0.9 * sx, y - 1.0, z + 1.8), 4.2, 0.9, HAIR, -6, 14, sx, h=0.8)
    lo = m.bone("%s_low_%s" % (kind, side), u, (x, y - 3.2, z))
    lo.cube([x - 1.4 * k, 0.9, z - 1.4 * k], [2.8 * k, 4.0, 2.9 * k], SMALL)
    lo.cube([x - 1.0 * k, 1.6, z - 1.9 * k], [2.0 * k, 3.0, 1.0], PEARL_D)
    ray(lo, (x, y - 3.4, z + 0.9), 3.6, 1.2, HORN, -18, 0, 1)
    f = m.bone("%s_foot_%s" % (kind, side), lo, (x, 1.5, z))
    f.cube([x - 1.9 * k, 0, z - 2.4], [3.8 * k, 1.9, 4.2], SMALL)
    for t in (-1, 0, 1):
        r = dict(rotation=[0, -22 * t, 0], pivot=[x + 1.3 * t * k, 0.6, z - 1.6])
        f.cube([x + 1.3 * t * k - 0.6, 0, z - 4.8], [1.2, 1.3, 3.4], SMALL, **r)
        f.cube([x + 1.3 * t * k - 0.4, 0, z - 6.6], [0.8, 0.9, 2.2], CLAW, **r)
    f.cube([x - 0.45, 0, z + 1.4], [0.9, 1.0, 2.4], CLAW)


def antler(h, at, sx):
    """A stag's: one long beam sweeping back and up, a brow tine in front, two more off the back of it."""
    horn(h, at, [(5.0, 2.0, 34, 20), (5.2, 1.7, 50, 12), (5.0, 1.3, 34, 2), (4.4, 0.9, 16, -8), (3.0, 0.6, 2, -14)], HORN, sx)
    x, y, z = at
    ray(h, (x + 0.3 * sx, y + 1.0, z + 1.0), 4.6, 1.1, HORN, 78, 30, sx)
    ray(h, (x + 2.3 * sx, y + 4.6, z + 5.8), 5.4, 1.0, HORN, 72, 34, sx)
    ray(h, (x + 3.2 * sx, y + 8.0, z + 9.0), 4.4, 0.8, HORN, 66, 22, sx)
    ray(h, (x + 1.9 * sx, y + 3.4, z + 4.6), 3.2, 0.8, HORN, 6, 56, sx)


def head(m, neck, at):
    x, y, z = at
    h = m.bone("head", neck, at)
    h.cube([-4.2, y - 2.6, z - 7.0], [8.4, 6.0, 8.6], FINE)                                       # skull
    h.cube([-4.7, y - 2.2, z - 5.6], [9.4, 3.8, 5.8], HIDE)                                       # cheeks
    h.cube([-3.3, y - 2.2, z - 12.2], [6.6, 4.4, 6.4], FINE, rotation=[4, 0, 0], pivot=[0, y, z - 6])     # a long muzzle, in three steps
    h.cube([-2.7, y - 2.1, z - 16.0], [5.4, 3.6, 4.6], FINE, rotation=[6, 0, 0], pivot=[0, y, z - 6])
    h.cube([-3.0, y - 2.0, z - 17.4], [6.0, 2.7, 2.6], HIDE, rotation=[7, 0, 0], pivot=[0, y, z - 6])     # broad at the nose
    h.cube([-1.8, y + 1.5, z - 15.0], [3.6, 1.2, 10.0], PEARL, rotation=[7, 0, 0], pivot=[0, y, z - 6])
    h.cube([-1.1, y + 2.4, z - 12.4], [2.2, 0.9, 7.6], PEARL_D, rotation=[9, 0, 0], pivot=[0, y, z - 6])
    h.cube([-3.0, y + 2.9, z - 6.8], [6.0, 1.3, 8.6], PEARL_D, rotation=[5, 0, 0], pivot=[0, y + 3, z - 6])
    h.cube([-2.8, y - 2.7, z - 16.0], [5.6, 0.7, 13.6], MOUTH)
    for sx in (-1, 1):
        h.cube([sx * 1.7 - 0.8, y - 0.2, z - 18.0], [1.6, 1.7, 1.8], SMALL, rotation=[8, 10 * sx, 0], pivot=[sx * 1.7, y, z - 16])  # nostrils
        h.cube([sx * 2.5 - 0.5, y - 0.6, z - 14.8], [1.0, 1.6, 7.6], PEARL_D, rotation=[4, 5 * sx, 0], pivot=[sx * 2.6, y, z - 7])    # the line of its lip
        antler(h, (sx * 2.5, y + 3.2, z - 3.0), sx)
        horn(h, (sx * 4.2, y + 1.0, z - 1.0), [(3.6, 1.4, 4, 36), (3.2, 1.0, 16, 24), (2.2, 0.6, 26, 12)], HORN, sx)
        for k, dz in enumerate((-16.4, -14.4, -12.2, -10.0, -8.0)):
            l = (2.3, 1.5, 1.3, 1.1, 0.9)[k]
            h.cube([sx * (2.3 + 0.22 * k) - 0.3, y - 2.3 - l, z + dz], [0.6, l + 0.5, 0.8], CLAW)
        side = "left" if sx > 0 else "right"
        e = m.bone("eye_" + side, h, (sx * 4.0, y + 1.1, z - 6.4))
        e.cube([sx * 3.85 - 0.6, y + 0.1, z - 8.0], [1.2, 2.0, 3.2], EYE)
        b = m.bone("brow_" + side, h, (sx * 3.8, y + 2.3, z - 7.4))                                # bushy brows, that it can lift
        b.cube([sx * 3.8 - 0.9, y + 2.0, z - 8.8], [1.8, 1.4, 5.6], PEARL, rotation=[8, 12 * sx, -12 * sx], pivot=[sx * 3.8, y + 2.3, z - 6])
        ray(b, (sx * 4.3, y + 2.8, z - 6.6), 6.2, 0.9, HAIR, 24, 30, sx, h=0.9)
        ray(b, (sx * 4.5, y + 2.4, z - 5.8), 5.0, 0.8, HAIR, 8, 40, sx, h=0.8)
        f = m.bone("frill_" + side, h, (sx * 4.3, y + 0.4, z - 0.4))
        for k, (l, p, yw) in enumerate(((8.4, 36, 36), (9.6, 14, 46), (9.0, -8, 48), (7.0, -30, 40))):  # rays, with skin between them
            root = (sx * 4.3, y + 1.6 - 1.0 * k, z - 0.4)
            ray(f, root, l, 0.8, HORN, p, yw, sx, h=0.7)
            f.cube([sx * 4.3 - 0.1, root[1] - 2.4, z - 0.2], [0.2, 3.4, l * 0.88], standing((136, 116, 210), (226, 236, 255), 40 + k, glow=0.5), rotation=[p - 10, yw * sx, 0], pivot=list(root))
        t = m.bone("frill_tip_" + side, f, (sx * 8.6, y + 1.6, z + 4.4))
        for k, p in enumerate((22, 0, -20)):
            t.cube([sx * 8.6 - 0.1, y - 0.2 - 1.2 * k, z + 4.2], [0.2, 2.8, 5.6 - 0.6 * k], standing((160, 150, 226), (232, 248, 255), 44 + k, glow=0.6), rotation=[p, 40 * sx, 0], pivot=[sx * 8.6, y + 1.2 - 1.2 * k, z + 4.6])
        feeler(m, "whisker_" + side, h, (sx * 2.8, y - 0.4, z - 16.2), 66, sx, [(8.0, 0.9), (8.6, 0.7), (9.4, 0.5)], (PEARL_D, HAIR, TIP), pitch=-5)
        feeler(m, "barbel_" + side, h, (sx * 3.2, y - 1.2, z - 11.0), 48, sx, [(5.0, 0.7), (5.4, 0.5), (5.0, 0.4)], (PEARL_D, HAIR, TIP), pitch=-14)
    c = m.bone("crest_head", h, (0, y + 3.8, z - 2.0))                                            # its forelock, blown back between the antlers
    for dx, l, p, yw in ((0, 9.0, 30, 0), (1.2, 7.6, 22, 12), (-1.2, 7.6, 22, 12), (0, 6.4, 50, 0)):
        sx = 1 if dx >= 0 else -1
        q = ray(c, (dx, y + 3.6, z - 3.4), l * 0.6, 1.5, HAIR, p, yw, sx, h=1.3)
        ray(c, q, l * 0.6, 0.9, TIP, p - 22, yw, sx, h=0.8)
    m.bone("lip", h, (0, y - 0.8, z - 16.6)).cube([-2.3, y - 2.4, z - 18.0], [4.6, 1.5, 1.6], SMALL)
    j = m.bone("jaw", h, (0, y - 2.3, z - 0.8))
    j.cube([-3.6, y - 5.0, z - 7.2], [7.2, 2.6, 7.4], HIDE)
    j.cube([-2.7, y - 4.8, z - 15.6], [5.4, 2.0, 8.8], HIDE)
    j.cube([-2.3, y - 2.95, z - 15.0], [4.6, 0.5, 12.6], MOUTH)
    j.cube([-2.0, y - 5.6, z - 14.0], [4.0, 1.1, 13.0], BELLY)
    for sx in (-1, 1):
        for k, dz in enumerate((-15.2, -13.0, -10.8, -8.8)):
            l = (1.9, 1.3, 1.1, 0.9)[k]
            j.cube([sx * (2.0 + 0.18 * k) - 0.25, y - 3.1, z + dz], [0.55, l, 0.65], CLAW)
        ray(j, (sx * 3.4, y - 4.0, z - 2.4), 5.4, 1.0, HAIR, -14, 26, sx)
        ray(j, (sx * 3.2, y - 4.6, z - 4.6), 4.6, 0.9, HAIR, -26, 24, sx)
    t = m.bone("tongue", j, (0, y - 2.6, z - 4.4))
    t.cube([-0.8, y - 2.7, z - 12.6], [1.6, 0.5, 8.6], TONGUE)
    for sx in (-1, 1):
        t.cube([sx * 0.5 - 0.3, y - 2.7, z - 15.0], [0.6, 0.45, 2.8], TONGUE, rotation=[0, -12 * sx, 0], pivot=[sx * 0.4, y - 2.6, z - 12.6])
    p, par = (0, y - 5.0, z - 12.6), j                                                              # the beard, in three lengths
    for k, (l, w) in enumerate(((3.8, 2.6), (3.8, 2.0), (3.6, 1.2))):
        b = m.bone("beard" if k == 0 else "beard_%d" % (k + 1), par, p)
        a = 62 - 10 * k
        e = ray(b, p, l, w, PEARL_D if k == 0 else HAIR, -a, 0, 1, h=1.0)
        if k < 2:
            for sx in (-1, 1):
                ray(b, (sx * w * 0.4, p[1], p[2]), l * 1.1, 0.7, HAIR, -a - 6, 14, sx, h=0.7)
        else:
            ray(b, e, 2.2, 0.6, TIP, -a + 12, 0, 1, h=0.6)
        p, par = e, b
    m.bone("throat", neck, (0, y - 3.4, z + 2.6)).cube([-2.7, y - 5.6, z - 0.6], [5.4, 2.8, 6.4], BELLY)


def locks(m, parent, k, at, l, sx, fall):
    """A lock of its mane, down over one side in three lengths that follow one another."""
    p, par, side = at, parent, "left" if sx > 0 else "right"
    for j, f in enumerate((1.0, 0.95, 0.8)):
        b = m.bone("mane_%s_%d%s" % (side, k, "" if j == 0 else "_%d" % (j + 1)), par, p)
        e = ray(b, p, l * f, (1.9, 1.5, 1.0)[j], HAIR if j < 2 else TIP, -fall + 12 * j, 30 - 8 * j, sx, h=(1.0, 0.8, 0.6)[j])
        if j < 2:
            ray(b, (p[0], p[1] - 0.6, p[2] + 0.4), l * f * 0.9, 1.0, PEARL_D, -fall - 10 + 12 * j, 22, sx, h=0.7)
        p, par = e, b


def saddle(m, b1):
    top = Y + 4.0
    z = Z0 + 4.0
    s = m.bone("saddle", b1, (0, top, z))
    s.cube([-4.4, top - 0.4, z - 4.4], [8.8, 1.6, 8.8], SADDLE)
    s.cube([-3.0, top + 0.9, z - 3.4], [6.0, 0.9, 6.6], SADDLE)                                    # the seat, worn smooth
    s.cube([-3.2, top + 0.8, z - 5.0], [6.4, 2.6, 1.2], SADDLE, rotation=[14, 0, 0], pivot=[0, top, z - 4.4])  # what you hold on to
    s.cube([-3.0, top + 0.8, z + 3.4], [6.0, 2.0, 1.1], SADDLE, rotation=[-20, 0, 0], pivot=[0, top, z + 3.8])
    for sx in (-1, 1):
        for k, (dy, w, l) in enumerate(((0.4, 3.4, 7.6), (2.9, 3.0, 6.0))):                       # plates down over its shoulders
            s.cube([sx * (4.5 + 0.55 * k) - 0.45, top - dy - w, z - l / 2], [0.9, w, l], SADDLE, rotation=[0, 0, 20 * sx * (1 - 0.5 * k)], pivot=[sx * 4.5, top - dy, z])
        horn(s, (sx * 2.6, top + 2.6, z - 4.8), [(2.6, 1.0, 62, 30), (2.0, 0.6, 40, 16)], HORN, sx)


def build():
    m = Model(M, bounds=(12, 5, 1.0))
    root = m.bone("root", None, (0, Y, Z0))
    b, links = root, []
    for i in range(1, N + 1):
        u = (i - 0.5) / N
        w, h = smooth(PROFILE, u)
        f = 0 if i < 3 else 5.4 * math.sin(math.pi * min(1, u * 0.86 + 0.12)) + 1.2
        b = link(m, i, b, (0, Y, Z0 + (i - 1) * SEG), (w, h), SEG, LOOK, fin=round(f, 2), scale=0.9 + 0.4 * math.sin(math.pi * u), flank=i < 17,
                 sail=0 if i < 3 else round(1.4 + 3.0 * math.sin(math.pi * min(1, u + 0.12)), 2), back=i > 2)
        links.append(b)
    z = Z0 + N * SEG
    t = m.bone("tail_tip", b, (0, Y, z))
    t.cube([-1.2, Y - 1.3, z - 1.6], [2.4, 2.6, 7.4], FINE)
    ray(t, (0, Y, z + 4.6), 9.0, 1.3, PEARL, 0, 0, 1, h=1.6)
    t.cube([-0.1, Y + 0.6, z - 0.4], [0.2, 4.4, 11.0], sail(30))
    for side, sx in (("left", 1), ("right", -1)):
        f = m.bone("tail_fan_" + side, t, (0.8 * sx, Y, z + 0.8))
        for k, (l, wd, yw) in enumerate(((17.0, 5.0, 8), (15.0, 4.6, 22), (12.0, 4.0, 38), (8.4, 3.4, 58))):
            f.cube([0.2 if sx > 0 else -0.2 - wd, Y - 0.1 - 0.15 * k, z + 0.6], [wd, 0.2, l], ribbon((130, 118, 206), (220, 248, 255), 60 + k, sx, glow=0.65, cut=2.2), rotation=[0, yw * sx, 0], pivot=[0.3 * sx, Y, z + 0.8])
            ray(f, (0.5 * sx, Y, z + 0.8), l * 0.94, 0.7, PEARL_D, 0, yw, sx, h=0.6)
    for kind, i, k in (("foreleg", 4, 1.0), ("hindleg", 12, 0.9)):
        w, _ = smooth(PROFILE, (i - 0.5) / N)
        for sx in (-1, 1):
            leg(m, kind, links[i - 1], (sx * (w / 2 - 0.6), Y - 1.0, Z0 + (i - 0.5) * SEG), sx, k)
    saddle(m, links[0])
    ends = [(0, Y, Z0), (0, Y + 2.0, Z0 - 6.6), (0, Y + 5.0, Z0 - 12.8), (0, Y + 7.6, Z0 - 18.4)]
    n = root
    for i in range(3):
        n = neck_link(m, i + 1, n, ends[i], ends[i + 1], ((9.2, 7.8), (8.2, 7.2), (7.4, 6.6))[i], LOOK, mane=1.15 + 0.15 * i)
        for sx in (-1, 1):
            at = ends[i]
            locks(m, n, i + 1, (sx * (4.0 - 0.4 * i), at[1] + 2.4, at[2] - 2.4), 5.6 - 0.4 * i, sx, 26 + 6 * i)
    head(m, n, ends[3])
    write(m)


if __name__ == "__main__":
    build()
