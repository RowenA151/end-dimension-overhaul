#!/usr/bin/env python3
"""The Wyrm: a lesser, wingless draconic that swims through the breath of the domains like an eel.

Fourteen short links and a tail like a broad leaf, two of neck, and a narrow head that is all jaw, whisker and frill. Night
indigo, so that against the End's sky it is a dark line with light running along it: a ribbon of thin skin down either flank
that ripples as it goes, pale mint scales over its back that stand up when it is angry. Its legs are a newt's, too small to
carry it: it folds them away to swim and only means them when it lands.

Bones: serpent_body.py's (body_1..14, tail_tip, spine_*, fin_*, neck_1..2, crest_1..2), head, jaw, tongue, eye_*, lip,
frill_* and frill_tip_*, whisker_* (three lengths each), beard, tail_fan_*, foreleg_* / foreleg_low_* / foreleg_foot_*, the
same for hindleg.

Usage (repo root): python3 scripts/models/wyrm.py && python3 scripts/models/wyrm_anims.py
"""
import math

from detail_kit import eye, flat
from dragon_body import belly, forward_horny, horny, lit, plate, scales, write
from dragon_rig import horn, ray
from mobgen import Model
from serpent_body import Look, feeler, link, neck_link, ribbon, smooth, standing

M = "wyrm"
N, SEG, Y, Z0 = 14, 5.0, 8.0, -9.0
PROFILE = [(0.0, 6.2, 6.0), (0.16, 7.4, 6.8), (0.36, 7.0, 6.4), (0.6, 5.4, 5.0), (0.82, 3.8, 3.8), (1.0, 2.4, 2.8)]
CYAN, PALE = (63, 230, 210), (200, 255, 246)

HIDE = scales((74, 62, 124), (92, 78, 148), (150, 134, 190), 1, cell=(4, 3), depth=22, sheen=(150, 176, 220))
FINE = scales((86, 74, 142), (108, 94, 168), (168, 152, 206), 2, cell=(3, 3), depth=18, sheen=(160, 190, 226))
SMALL = scales((66, 56, 112), (82, 70, 134), (134, 120, 174), 3, cell=(3, 3), depth=14)
MINT = plate((122, 184, 200), (222, 252, 248), 4)
MINT_D = plate((92, 138, 178), (178, 232, 238), 5)
BLADE, TIP = plate((138, 198, 212), (226, 252, 250), 6), horny((150, 206, 206), (236, 255, 250), 7, rings=5)
BELLY = belly((206, 196, 232), 8)
HORN = horny((120, 108, 132), (240, 230, 206), 9, rings=7)
CLAW = forward_horny((94, 84, 112), (236, 228, 208), 10)
MOUTH = flat((112, 60, 128), var=7, edge=0.1, seed=11)
TONGUE = flat((190, 120, 206), var=6, edge=0.1, seed=12)
for mat, col, a in ((HIDE, (96, 84, 190), 0.16), (FINE, (104, 92, 200), 0.18), (SMALL, (90, 78, 180), 0.13), (BELLY, (150, 130, 220), 0.16),
                    (MINT, (110, 206, 220), 0.27), (MINT_D, (92, 160, 210), 0.25), (BLADE, (120, 214, 224), 0.3), (TIP, (170, 236, 236), 0.34)):
    mat.glow_fn = lambda f, x, y, w, h, g=lit(col, a): g  # or the End's light leaves it a black line
EYE = eye(CYAN, PALE, slit=(14, 14, 34))
EYE.glow_fn = lambda f, x, y, w, h: None if f in ("east", "west") and w >= 3 and x == w // 2 else lit(CYAN, 0.9)


def fin(i, sx):
    return ribbon((58, 74, 146), (126, 236, 224), 20 + i, sx, glow=0.62)


LOOK = Look(HIDE, FINE, BELLY, (MINT, MINT_D), (BLADE, TIP), fin, SMALL)


def leg(m, kind, parent, at, sx, k=1.0):
    side = "left" if sx > 0 else "right"
    x, y, z = at
    u = m.bone("%s_%s" % (kind, side), parent, at)
    u.cube([x - 1.5 * k, y - 3.4, z - 1.7 * k], [3.0 * k, 4.8, 3.4 * k], FINE)
    u.cube([x - 1.1 * k + 0.5 * sx, y - 1.4, z - 1.2], [2.4 * k, 2.4, 3.6], MINT_D, rotation=[16, 8 * sx, 0], pivot=[x, y, z])
    lo = m.bone("%s_low_%s" % (kind, side), u, (x, y - 3.0, z))
    lo.cube([x - 1.1 * k, y - 6.0, z - 1.1 * k], [2.2 * k, 3.6, 2.3 * k], SMALL)
    ray(lo, (x, y - 3.2, z + 0.7), 2.6, 1.0, HORN, -18, 0, 1)
    f = m.bone("%s_foot_%s" % (kind, side), lo, (x, 1.2, z))
    f.cube([x - 1.4 * k, 0, z - 1.8], [2.8 * k, 1.4, 3.2], SMALL)
    for t in (-1, 0, 1):
        r = dict(rotation=[0, -22 * t, 0], pivot=[x + t * k, 0.6, z - 1.2])
        f.cube([x + t * k - 0.45, 0, z - 3.6], [0.9, 1.0, 2.6], SMALL, **r)
        f.cube([x + t * k - 0.3, 0, z - 4.9], [0.6, 0.7, 1.6], CLAW, **r)
    f.cube([x - 0.35, 0, z + 1.0], [0.7, 0.8, 1.7], CLAW)


def head(m, neck, at):
    x, y, z = at
    h = m.bone("head", neck, at)
    h.cube([-3.4, y - 2.0, z - 5.6], [6.8, 5.0, 6.6], FINE)                                      # skull
    h.cube([-3.8, y - 1.6, z - 4.4], [7.6, 2.9, 4.4], HIDE)                                      # cheeks
    h.cube([-2.7, y - 1.7, z - 9.6], [5.4, 3.5, 5.0], FINE, rotation=[4, 0, 0], pivot=[0, y, z - 5])    # snout, two steps
    h.cube([-2.1, y - 1.6, z - 12.4], [4.2, 2.7, 3.4], FINE, rotation=[7, 0, 0], pivot=[0, y, z - 5])
    h.cube([-1.5, y + 0.9, z - 12.0], [3.0, 1.0, 8.2], MINT, rotation=[7, 0, 0], pivot=[0, y, z - 5])   # a long plate down its nose
    h.cube([-2.4, y + 2.5, z - 5.4], [4.8, 1.0, 6.8], MINT_D, rotation=[5, 0, 0], pivot=[0, y + 3, z - 5])
    h.cube([-2.2, y - 2.1, z - 11.6], [4.4, 0.6, 9.6], MOUTH)
    for sx in (-1, 1):
        h.cube([sx * 1.1 - 0.5, y + 0.2, z - 13.0], [1.0, 1.0, 1.4], SMALL, rotation=[10, 8 * sx, 0], pivot=[sx * 1.1, y, z - 12])  # nostrils
        h.cube([sx * 3.1 - 0.7, y + 1.7, z - 6.8], [1.4, 1.1, 4.8], MINT, rotation=[8, 12 * sx, -12 * sx], pivot=[sx * 3, y + 2, z - 4])  # brow
        horn(h, (sx * 2.2, y + 2.7, z - 2.4), [(4.4, 1.7, 26, 14), (4.0, 1.3, 38, 8), (3.4, 0.9, 24, -4), (2.4, 0.6, 8, -10)], HORN, sx)
        horn(h, (sx * 3.4, y + 0.9, z - 1.0), [(3.0, 1.2, 6, 34), (2.6, 0.8, 18, 22)], HORN, sx)
        for k, dz in enumerate((-11.6, -10.0, -8.2, -6.4)):
            l = (1.7, 1.2, 1.0, 0.8)[k]
            h.cube([sx * (1.7 + 0.24 * k) - 0.25, y - 1.8 - l, z + dz], [0.5, l + 0.4, 0.6], CLAW)
        side = "left" if sx > 0 else "right"
        e = m.bone("eye_" + side, h, (sx * 3.3, y + 1.0, z - 4.7))
        e.cube([sx * 3.15 - 0.5, y + 0.15, z - 6.0], [1.0, 1.7, 2.6], EYE)
        f = m.bone("frill_" + side, h, (sx * 3.4, y + 0.6, z - 0.8))
        for k, (l, p, yw) in enumerate(((6.4, 30, 38), (7.0, 6, 46), (5.6, -20, 42))):  # rays, with skin between them
            q = ray(f, (sx * 3.4, y + 0.6 - 0.5 * k, z - 0.8), l, 0.7, HORN, p, yw, sx, h=0.6)
            f.cube([sx * 3.4 - 0.1, y - 1.1 - 0.4 * k, z - 0.6], [0.2, 2.9, l * 0.86], standing((74, 60, 140), (150, 240, 228), 40 + k, glow=0.55),
                   rotation=[p - 9, yw * sx, 0], pivot=[sx * 3.4, y + 0.6 - 0.5 * k, z - 0.8])
        t = m.bone("frill_tip_" + side, f, (sx * 6.2, y + 1.0, z + 2.4))
        ray(t, (sx * 6.2, y + 1.2, z + 2.6), 4.0, 0.5, HORN, 10, 40, sx, h=0.5)
        t.cube([sx * 6.2 - 0.1, y - 0.4, z + 2.2], [0.2, 2.6, 4.2], standing((90, 90, 170), (170, 246, 234), 44, glow=0.6), rotation=[4, 40 * sx, 0], pivot=[sx * 6.2, y + 1, z + 2.4])
        feeler(m, "whisker_" + side, h, (sx * 2.1, y - 0.5, z - 11.0), 62, sx, [(5.0, 0.7), (5.0, 0.55), (5.4, 0.4)], (MINT_D, MINT, TIP))
    c = m.bone("crest_head", h, (0, y + 3.2, z - 1.6))
    for k, (l, p) in enumerate(((4.6, 46), (4.0, 24))):
        q = ray(c, (0, y + 3.1, z - 3.4 + 2.4 * k), l, 1.1, BLADE, p, 0, 1, h=1.9)
        ray(c, (0, q[1] - 0.5, q[2] - 0.6), 2.6, 0.7, TIP, p - 16, 0, 1, h=1.1)
    m.bone("lip", h, (0, y - 0.6, z - 11.6)).cube([-1.7, y - 1.75, z - 12.7], [3.4, 1.1, 1.2], SMALL)
    j = m.bone("jaw", h, (0, y - 1.7, z - 0.8))
    j.cube([-2.9, y - 3.7, z - 5.4], [5.8, 1.9, 5.4], HIDE)
    j.cube([-2.1, y - 3.6, z - 11.2], [4.2, 1.5, 6.2], HIDE)
    j.cube([-1.8, y - 2.2, z - 10.8], [3.6, 0.4, 9.0], MOUTH)
    j.cube([-1.6, y - 4.2, z - 10.0], [3.2, 0.9, 9.4], BELLY)
    for sx in (-1, 1):
        for k, dz in enumerate((-11.0, -9.2, -7.4)):
            l = (1.5, 1.0, 0.8)[k]
            j.cube([sx * (1.5 + 0.2 * k) - 0.2, y - 2.4, z + dz], [0.45, l, 0.5], CLAW)
        ray(j, (sx * 2.7, y - 3.0, z - 1.6), 3.2, 0.8, HORN, -12, 26, sx)
    t = m.bone("tongue", j, (0, y - 1.9, z - 3.0))
    t.cube([-0.6, y - 2.0, z - 9.0], [1.2, 0.4, 6.4], TONGUE)
    for sx in (-1, 1):
        t.cube([sx * 0.4 - 0.25, y - 2.0, z - 10.8], [0.5, 0.35, 2.2], TONGUE, rotation=[0, -12 * sx, 0], pivot=[sx * 0.3, y - 2, z - 9])
    b = m.bone("beard", j, (0, y - 4.0, z - 9.0))
    ray(b, (0, y - 4.0, z - 9.4), 4.4, 0.8, MINT_D, -34, 0, 1, h=1.0)
    ray(b, (0, y - 6.2, z - 6.2), 3.0, 0.5, TIP, -22, 0, 1, h=0.7)
    m.bone("throat", neck, (0, y - 2.4, z + 1.6)).cube([-2.1, y - 4.1, z - 0.6], [4.2, 2.2, 4.8], BELLY)


def build():
    m = Model(M, bounds=(8, 4, 0.5))
    root = m.bone("root", None, (0, Y, Z0))
    b, links = root, []
    for i in range(1, N + 1):
        w, h = smooth(PROFILE, (i - 0.5) / N)
        f = 0 if i in (1,) else 3.6 * math.sin(math.pi * min(1, (i - 0.6) / N + 0.12)) + 1.0
        b = link(m, i, b, (0, Y, Z0 + (i - 1) * SEG), (w, h), SEG, LOOK, fin=round(f, 2), scale=0.8 + 0.35 * math.sin(math.pi * i / N), flank=i < 12)
        links.append(b)
    z = Z0 + N * SEG
    t = m.bone("tail_tip", b, (0, Y, z))
    t.cube([-0.9, Y - 1.0, z - 1.4], [1.8, 2.0, 5.4], FINE)
    ray(t, (0, Y, z + 3.4), 5.6, 1.0, MINT, 0, 0, 1, h=1.2)
    for side, sx in (("left", 1), ("right", -1)):
        f = m.bone("tail_fan_" + side, t, (0.6 * sx, Y, z + 0.6))
        for k, (l, wd, yw) in enumerate(((9.0, 3.6, 12), (7.4, 3.2, 30), (5.4, 2.6, 52))):
            f.cube([0.2 if sx > 0 else -0.2 - wd, Y - 0.1 - 0.15 * k, z + 0.4], [wd, 0.2, l], ribbon((66, 84, 156), (150, 242, 230), 60 + k, sx, glow=0.7), rotation=[0, yw * sx, 0], pivot=[0.2 * sx, Y, z + 0.6])
            ray(f, (0.4 * sx, Y, z + 0.6), l * 0.92, 0.5, MINT_D, 0, yw, sx, h=0.45)
    for kind, i, k in (("foreleg", 3, 1.0), ("hindleg", 9, 0.9)):
        w, _ = smooth(PROFILE, (i - 0.5) / N)
        for sx in (-1, 1):
            leg(m, kind, links[i - 1], (sx * (w / 2 - 0.5), Y - 1.2, Z0 + (i - 0.5) * SEG), sx, k)
    n1 = neck_link(m, 1, root, (0, Y, Z0), (0, Y + 1.2, Z0 - 5.4), (6.0, 5.8), LOOK, mane=0.8)
    n2 = neck_link(m, 2, n1, (0, Y + 1.2, Z0 - 5.4), (0, Y + 2.8, Z0 - 10.6), (5.4, 5.2), LOOK, mane=1.0)
    head(m, n2, (0, Y + 2.8, Z0 - 10.6))
    write(m)


if __name__ == "__main__":
    build()
