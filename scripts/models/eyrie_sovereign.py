#!/usr/bin/env python3
"""The Eyrie Sovereign (cluster_dragon in the code): the dragon that holds an Eyrie. Built whole here since 2026-12-22
(Rowen: "the dragons models still need significant improvements ... the bigger the mob the more detail you need there").

Old, heavy, armoured. A deep keeled chest behind three bone shingles that open on its heart, a waist, great haunches;
scale over scale down its flanks; a row of back blades from skull to tail that lie flat at rest and stand up in anger;
a crown of bone tines; cheek frills; lips that draw back off its teeth; toes and claws that grip; wings with a thumb and
three fingers that open like a hand; a knot of obsidian and purpur spikes at the end of its tail.

Bones keep the names and pivots the game uses (dragon/DragonCollision, the clips of the other dragons). New ones:
spine_* (blades), rib_*, throat, brow_*, lip_*, frill_*, crown, toe_*, thumb_*, web_* and finger_* of the wings.

Usage (repo root): python3 scripts/models/eyrie_sovereign.py && python3 scripts/models/eyrie_sovereign_anims.py
    && python3 scripts/dragon-age-textures.py && python3 scripts/etf-pack.py
"""
import os

from PIL import Image

from detail_kit import eye, flat
from dragon_body import CYAN, GOLD, PALE, along, belly, blade, finger, forward_horny, horny, lit, plate, scales, toe, web
from dragon_rig import horn, mirror, ray
from mobgen import ASSETS, Material, Model

M = "cluster_dragon"

# near black with cyan light in the seams and pink-purple armour: how it has looked since the first model (Rowen: "i like the dragon")
HIDE = scales((38, 31, 54), (30, 25, 44), (52, 46, 60), 1, depth=17, sheen=(74, 150, 156), glow=0.15)
FINE = scales((36, 30, 52), (29, 25, 43), (48, 43, 58), 2, cell=(4, 3), depth=14, sheen=(66, 132, 142), glow=0.15)
SMALL = scales((36, 30, 52), (30, 26, 44), (46, 41, 56), 3, cell=(3, 3), depth=12, glow=0.09)
DARK = flat((18, 14, 28), var=4, edge=0.0, seed=4)
SHELL = plate((112, 78, 124), (206, 170, 206), 5, glow=0.16)  # purpur armour
SHELL_D = plate((44, 35, 62), (92, 72, 114), 6, glow=0.3)  # the lower, older rows
BONE = plate((176, 166, 122), (236, 230, 196), 7)
BELLY = belly((132, 116, 116), 8)
HORN = horny((150, 138, 96), (240, 234, 204), 9, glow=0.22)
PURPUR = horny((116, 76, 134), (226, 188, 232), 10, glow=0.0)
PURPUR_TIP = horny((168, 126, 180), (240, 214, 244), 11, glow=0.2)
CLAW = forward_horny((92, 82, 80), (240, 234, 210), 12, glow=0.16)
FANG = Material((242, 238, 218), var=4, edge=0.0, seed=13, glow=lit(GOLD, 0.2))
MOUTH = flat((92, 46, 106), var=8, edge=0.1, seed=14)
TONGUE = flat((142, 78, 160), var=8, edge=0.2, seed=15)
EYE = eye((198, 140, 250), (240, 220, 255))
EYE.glow_fn = lambda f, x, y, w, h: None if f in ("east", "west") and w >= 3 and x == w // 2 else lit((198, 140, 250), 0.75)
HEART = Material((190, 255, 246), var=12, edge=0.0, seed=16, glow=lit(CYAN, 0.9))
SAC = scales((40, 62, 80), (48, 84, 98), (62, 112, 120), 17, cell=(4, 5), depth=14, glow=0.45)


def membrane(shade=0):
    a, b = ((30, 24, 46), (104, 80, 138)) if shade == 0 else ((34, 27, 52), (114, 88, 148))

    def make(i, scallop, span=(0.0, 1.0)):
        return web(a, b, 20 + i + 7 * shade, scallop=scallop, span=span, veins=5 + i % 2, edge_glow=0.5, tatter=4.5 if scallop and (i + shade) % 3 == 2 else 0)
    return make


def torso(m, body):
    body.cube([-8.5, 43.5, -17], [17, 18, 16], HIDE)
    body.cube([-9.2, 43, -4], [18.4, 19, 14], HIDE)
    body.cube([-6.5, 60.4, -18], [13, 2.6, 28], SHELL_D)
    for i, z in enumerate((-15, -9.5, -4, 1.5)):  # belly plates, each over the next
        w = 13 - 0.5 * i
        body.cube([-w / 2, 41.6 + 0.35 * i, z], [w, 2.6, 6.8], BELLY, rotation=[-6, 0, 0], pivot=[0, 43, z + 6])
    for sx in (-1, 1):
        X = mirror(sx)
        for row, (y, l) in enumerate(((56, 6.4), (50.5, 5.8))):  # flank scales, shingled back
            for k in range(4):
                z = -17 + 6.4 * k + 2.8 * row
                body.cube([X(8.2, 1.7), y - 2.4, z], [1.7, 5.4, l], SHELL if (k + row) % 3 == 0 else SHELL_D, rotation=[0, 9 * sx, 7 * sx], pivot=[8.4 * sx, y, z])
    blade(m, "spine_5", body, (0, 62.4, -13), 13, 46, (PURPUR, PURPUR_TIP), 2.7, 4.6)
    blade(m, "spine_6", body, (0, 62.2, -3), 12, 44, (PURPUR, PURPUR_TIP), 2.6, 4.6)
    s = m.bone("shed_scale", body, (-9.4, 54, -2))
    s.cube([-11.6, 50, -5], [1.4, 7.5, 7], SHELL, rotation=[0, -9, -6], pivot=[-9.4, 54, -5])


def breast(m, body):
    chest = m.bone("chest", body, (0, 52, -20))
    chest.cube([-10.5, 42.5, -36], [21, 22, 21], HIDE)
    chest.cube([-7.5, 62, -35], [15, 4.6, 20], HIDE)
    chest.cube([-8, 38.4, -34.5], [16, 6, 19], HIDE, rotation=[-7, 0, 0], pivot=[0, 42, -16])
    chest.cube([-5, 35.6, -33], [10, 5, 16], BELLY, rotation=[-11, 0, 0], pivot=[0, 40, -16])  # the keel
    for i, z in enumerate((-33.5, -28.5, -23.5, -18.5)):
        w = 11 + 0.6 * i
        chest.cube([-w / 2, 35.4 + 1.0 * i, z], [w, 2.2, 6.4], BELLY, rotation=[-14, 0, 0], pivot=[0, 37 + i, z + 6])
    # the heart, behind its shingles
    h = m.bone("heart", chest, (0, 50, -36))
    h.cube([-4.5, 44.5, -37.2], [9, 11, 2.5], HEART)
    h.cube([-6.5, 47, -36.8], [13, 6, 1.6], HEART)
    for side, sx in (("left", 1), ("right", -1)):
        X = mirror(sx)
        p = m.bone("heart_plate_" + side, chest, (9.5 * sx, 49, -38.5))
        for k, (y, w, hh) in enumerate(((59.4, 7.6, 4.6), (55.0, 9.2, 5.0), (50.2, 9.8, 5.2), (45.4, 9.4, 5.0), (41.0, 7.4, 4.6))):
            p.cube([X(9.2 - w, w), y - hh / 2, -39.6 + 0.3 * k + 0.7 * (k % 2)], [w, hh + 1.4, 1.5], BONE if k % 2 == 0 else SHELL, rotation=[9, 5 * sx, 15 * -sx], pivot=[9.2 * sx, y + 1, -38.5])
        p.cube([X(8.4, 2.4), 39, -38.4], [2.4, 20.5, 3.8], SHELL_D, rotation=[0, 14 * sx, 0], pivot=[9.4 * sx, 49, -38])
        # shoulder and breast muscle
        chest.cube([X(8.5, 6.5), 47, -34], [6.5, 17, 16], HIDE, rotation=[0, 0, -7 * sx], pivot=[10 * sx, 56, -26])
        chest.cube([X(12, 5), 54.5, -32], [5, 9.5, 12], FINE, rotation=[0, 0, -13 * sx], pivot=[13 * sx, 58, -26])
        r = m.bone("rib_" + side, chest, (9 * sx, 60, -24))  # ribs that ride out as it breathes in
        for k, z in enumerate((-25.5, -20.8, -16.2)):
            r.cube([X(10.0, 1.8), 42.5 + 0.8 * k, z], [1.8, 15.5 - 1.6 * k, 3.6], SHELL_D, rotation=[-13, 7 * sx, 8 * sx], pivot=[10 * sx, 58, z])
        for k, z in enumerate((-33.0, -28.2)):
            r.cube([X(12.6, 1.6), 41.5, z], [1.6, 8.6, 5.0], SHELL if k else SHELL_D, rotation=[-8, 8 * sx, 13 * sx], pivot=[12.6 * sx, 50, z])
        a = m.bone("pauldron_" + side, chest, (13 * sx, 62, -26))
        a.cube([X(9.5, 9), 62.4, -34], [9, 3, 8], SHELL, rotation=[-5, 0, -16 * sx], pivot=[10 * sx, 63, -34])
        a.cube([X(9.5, 10), 62.0, -28], [10, 3, 8.4], SHELL, rotation=[-3, 0, -16 * sx], pivot=[10 * sx, 63, -28])
        a.cube([X(9.5, 8.6), 61.4, -21.6], [8.6, 3, 7.6], SHELL, rotation=[0, 0, -16 * sx], pivot=[10 * sx, 63, -22])
        for z, l, w in ((-32, 13, 3.8), (-26, 17, 4.4), (-19.5, 12, 3.6)):
            horn(a, (15.5 * sx, 63, z), [(l * 0.5, w, 44, 44), (l * 0.42, w * 0.72, 56, 38), (l * 0.32, w * 0.44, 72, 28)], PURPUR_TIP, sx)
    blade(m, "spine_4", chest, (0, 66.4, -23), 15, 48, (PURPUR, PURPUR_TIP), 3.0, 5)
    blade(m, "spine_3", chest, (0, 66.2, -32), 13, 50, (PURPUR, PURPUR_TIP), 2.8, 4.8)
    return chest


NECK = [(0, 58, -34), (0, 64.5, -44), (0, 70.5, -53), (0, 75.5, -62), (0, 79, -71)]


def neck(m, chest):
    parent = chest
    for i in range(4):
        a, b = NECK[i], NECK[i + 1]
        n = m.bone("neck_%d" % (i + 1), parent, a)
        w, h = (14.5, 12.4, 10.8, 9.8)[i], (14.5, 12.6, 11.2, 10.4)[i]
        along(n, a, b, (w - 3, h), HIDE, 5)
        along(n, (0, a[1] + 0.4, a[2]), (0, b[1] + 0.4, b[2]), (w, h - 4.4), HIDE, 4)
        t = (h / 2 - 0.4)
        for k in range(2):  # throat plates
            u, v = k / 2, (k + 1) / 2
            p = tuple(p + (q - p) * u for p, q in zip(a, b))
            q = tuple(p_ + (q_ - p_) * v for p_, q_ in zip(a, b))
            along(n, (0, p[1] - t - 0.5 * (1 - k), p[2]), (0, q[1] - t, q[2]), (w - 4.5, 2.4), BELLY, 2.2)
        for sx in (-1, 1):  # a shingle each side of every joint, and a smaller one above it
            mx, my, mz = (w / 2 + 0.2) * sx, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2
            ray(n, (mx, my - 0.6, mz - 4.6), 8.6, 1.5, SHELL_D, -34, 9, sx, h=h * 0.42)
            ray(n, (mx * 0.82, my + h * 0.36, mz - 3.6), 7.0, 1.7, SHELL, -30, 13, sx, h=3.4)
        c = ((a[1] + b[1]) / 2 + h / 2 + 0.2, (a[2] + b[2]) / 2)
        blade(m, "spine_n%d" % (i + 1), n, (0, c[0], c[1]), (12, 11, 10, 9)[i], 34, (PURPUR, PURPUR_TIP), 2.5 - 0.2 * i, 3.6 - 0.4 * i)
        if i == 2:  # the breath sac: hangs a little under the throat and fills before it breathes
            s = m.bone("throat", n, (0, 68, -57))
            along(s, (0, 65.4, -52), (0, 71, -63), (7.4, 4.6), SAC, 3)
            along(s, (0, 64.2, -54.5), (0, 68, -61), (4.8, 3.2), SAC, 1)
        parent = n
    return parent


def skull(m, parent):
    head = m.bone("head", parent, (0, 79, -71))
    head.cube([-6, 75.5, -84.5], [12, 11, 14], HIDE)
    head.cube([-4.8, 77, -73], [9.6, 8.6, 6], HIDE)
    head.cube([-5, 75.8, -95.5], [10, 8.6, 13], FINE, rotation=[-3, 0, 0], pivot=[0, 80, -84])
    head.cube([-4.2, 75.8, -104.5], [8.4, 7.0, 10.5], FINE)
    head.cube([-3.5, 75.8, -111.5], [7, 6.0, 8], FINE)
    head.cube([-2.2, 79.6, -114], [4.4, 2.4, 3.4], SHELL, rotation=[16, 0, 0], pivot=[0, 81, -111])  # its beak-like nose plate
    head.cube([-2.7, 76.4, -113.2], [5.4, 4.2, 2.4], SHELL_D)
    head.cube([-4.4, 75.2, -110.5], [8.8, 1.2, 26], MOUTH)  # the roof of its mouth
    # the bridge: long plates laid back over each other
    for z, w, y, l in ((-112.4, 4.6, 81.2, 7), (-107, 5.4, 82.4, 8), (-100.5, 6.2, 83.2, 8.5), (-93.5, 7.0, 84.6, 9), (-86, 8.6, 86, 10)):
        head.cube([-w / 2, y, z], [w, 1.5, l], SHELL, rotation=[7, 0, 0], pivot=[0, y, z + l])
    for z, y, l in ((-108.5, 82.6, 4.5), (-102, 84, 6), (-95, 85.4, 7.5)):
        ray(head, (0, y, z), l, 1.5, PURPUR_TIP, 40, 0, 1, h=2.6)
    face = m.bone("face", head, (0, 79, -71))
    for side, sx in (("left", 1), ("right", -1)):
        X = mirror(sx)
        head.cube([X(4.2, 3.4), 72.6, -84], [3.4, 9.4, 10.5], HIDE, rotation=[0, 5 * sx, 4 * sx], pivot=[5 * sx, 78, -84])  # the jaw muscle
        head.cube([X(4.6, 2.2), 76.4, -95], [2.2, 3.4, 11.5], SHELL_D, rotation=[0, 8 * sx, 0], pivot=[5 * sx, 78, -95])  # cheekbone
        head.cube([X(1.3, 2.4), 79.6, -113.0], [2.4, 2.8, 4], FINE, rotation=[-14, -9 * sx, 0], pivot=[2.4 * sx, 80, -110])  # the nostril's swell
        head.cube([X(1.9, 1.3), 80.2, -113.6], [1.3, 1.2, 1.4], DARK)
        head.cube([X(5.0, 1.0), 78.8, -90.6], [1.0, 4.8, 7], DARK)  # the eye's socket
        e = m.bone("eye_" + side, head, (5.6 * sx, 81.2, -87))
        e.cube([X(5.0, 1.8), 79.4, -90.2], [1.8, 3.8, 5.6], EYE, rotation=[0, 6 * sx, 0], pivot=[5.6 * sx, 81, -85])
        b = m.bone("brow_" + side, head, (5.4 * sx, 84, -83.5))  # frowns and lifts
        b.cube([X(4.0, 3.4), 83.5, -91.6], [3.4, 2.2, 9.6], SHELL, rotation=[12, 0, -8 * sx], pivot=[5.6 * sx, 84, -83.5])
        ray(b, (6.2 * sx, 84.6, -86.5), 7.5, 2.0, HORN, 26, 30, sx)
        ray(b, (6.4 * sx, 83.8, -90), 4.5, 1.6, PURPUR_TIP, 24, 36, sx)
        # lips: a strip that hides the teeth's roots and draws up in a snarl
        l = m.bone("lip_" + side, head, (4.6 * sx, 77, -86))
        l.cube([X(4.0, 1.5), 75.0, -97], [1.5, 2.6, 12], SHELL_D, rotation=[0, 4 * sx, 0], pivot=[4.6 * sx, 76, -86])
        l.cube([X(3.4, 1.3), 75.2, -106], [1.3, 2.3, 10], SHELL_D, rotation=[0, 3 * sx, 0], pivot=[4.2 * sx, 76, -97])
        l.cube([X(2.6, 1.3), 75.4, -112], [1.3, 2.0, 7], SHELL_D, rotation=[0, 3 * sx, 0], pivot=[3.6 * sx, 76, -106])
        # teeth: fangs in front, then ragged down the jaw
        for z, x, h, w in ((-111.2, 2.6, 3.0, 1.0), (-108.6, 2.9, 5.6, 1.5), (-105.6, 3.2, 2.6, 1.0), (-103, 3.4, 3.6, 1.2), (-100.2, 3.6, 2.4, 1.0),
                           (-97.6, 3.8, 3.2, 1.2), (-94.8, 4.0, 2.2, 1.0), (-92.2, 4.1, 2.0, 1.0)):
            head.cube([X(x, w), 75.6 - h, z], [w, h, w * 1.1], FANG, rotation=[-9, 0, 0], pivot=[x * sx, 75.6, z])
        # cheek frill: spines with skin between, folded back along the neck at rest
        f = m.bone("frill_" + side, head, (6.4 * sx, 78, -75))
        for k, (dy, pitch, l_) in enumerate(((4.0, 24, 15), (1.0, 6, 17), (-2.0, -12, 14), (-4.4, -30, 10))):
            ray(f, (6.2 * sx, 78 + dy, -76), l_, 1.5, HORN, pitch, 24, sx)
            if k < 3:
                ray(f, (5.9 * sx, 78 + dy - 1.8, -75), l_ * 0.72, 0.6, web((40, 31, 58), (128, 98, 150), 60 + k, veins=3, edge_glow=0), pitch - 9, 24, sx, h=5.2 + k * 0.3)
        for y, z, pitch, l_ in ((73.8, -80, -20, 7), (74.8, -85.5, -14, 5.5)):
            ray(face, (7.0 * sx, y, z), l_, 1.7, HORN, pitch, 30, sx)
    crown = m.bone("crown", head, (0, 84, -76))
    for sx in (-1, 1):
        horn(crown, (4.0 * sx, 85, -78), [(11, 4.6, 52, 20), (11, 3.9, 44, 22), (10, 3.1, 38, 18), (9, 2.3, 42, 10), (8, 1.5, 54, 4)], HORN, sx)
        horn(crown, (6.8 * sx, 94, -70.5), [(7, 2.3, 74, 44), (6, 1.5, 84, 30)], HORN, sx)
        horn(crown, (6.4 * sx, 83.4, -77), [(10, 3.6, 30, 38), (9, 2.8, 24, 32), (8, 2.1, 24, 22), (7, 1.4, 34, 12)], HORN, sx)
        horn(crown, (6.8 * sx, 80.6, -75), [(8, 2.8, 8, 44), (7, 2.1, 6, 32), (6, 1.4, 14, 20)], HORN, sx)
        crown.cube([2.2 if sx > 0 else -7.4, 83, -80], [5.2, 4, 6], SHELL, rotation=[14, 0, -14 * sx], pivot=[4.6 * sx, 85, -77])  # their root
        horn(crown, (1.8 * sx, 87, -75), [(7, 2.2, 40, 12), (6, 1.5, 58, 8)], PURPUR_TIP, sx)
    jaw = m.bone("jaw", head, (0, 74, -85))
    jaw.cube([-5.2, 70.4, -91], [10.4, 4.4, 10], HIDE)
    jaw.cube([-4.2, 70.8, -101], [8.4, 3.6, 11], FINE)
    jaw.cube([-3.3, 71.4, -109.5], [6.6, 3.0, 9.5], FINE)
    jaw.cube([-2.4, 71.0, -111], [4.8, 2.8, 3], SMALL)
    jaw.cube([-3.6, 74.0, -108], [7.2, 0.7, 24], MOUTH)
    for z, w in ((-104, 5.2), (-97.5, 6.4), (-91, 7.6)):
        jaw.cube([-w / 2, 69.6, z], [w, 1.8, 7.2], BELLY, rotation=[-5, 0, 0], pivot=[0, 71, z + 7])
    for sx in (-1, 1):
        X = mirror(sx)
        jaw.cube([X(3.2, 1.4), 72.6, -101], [1.4, 2.4, 14], SHELL_D, rotation=[0, 4 * sx, 0], pivot=[4.4 * sx, 73, -87])
        for z, x, h, w in ((-109.4, 1.8, 3.6, 1.2), (-106.6, 2.2, 2.2, 0.9), (-104, 2.5, 3.0, 1.1), (-101.2, 2.7, 2.0, 0.9), (-98.4, 2.9, 2.6, 1.0), (-95.4, 3.1, 1.8, 0.9)):
            jaw.cube([X(x, w), 74.2, z], [w, h, w * 1.1], FANG, rotation=[7, 0, 0], pivot=[x * sx, 74.2, z])
        ray(jaw, (4.6 * sx, 72, -88), 8, 1.8, HORN, -16, 24, sx)
    chin = m.bone("chin", jaw, (0, 70, -106))
    for z, l, x in ((-107.5, 7, 0), (-102, 6, 1.7), (-102, 6, -1.7), (-96, 5, 0)):
        ray(chin, (x, 70.6, z), l, 1.5, HORN, -52, 0, 1)
    t = m.bone("tongue", jaw, (0, 74.8, -88))
    t.cube([-1.9, 74.7, -99], [3.8, 1.0, 12], TONGUE)
    t2 = m.bone("tongue_tip", t, (0, 74.9, -99))
    t2.cube([-1.4, 74.7, -105], [2.8, 0.8, 6.6], TONGUE)
    for sx in (-1, 1):
        t2.cube([0.1 if sx > 0 else -1.2, 74.75, -107.6], [1.1, 0.6, 3], TONGUE, rotation=[0, -12 * sx, 0], pivot=[0.6 * sx, 75, -105])


def wings(m, chest):
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        web0, web1 = membrane(0), membrane(1)
        arm = m.bone("wing_arm_" + side, chest, (14 * sx, 62, -26))
        arm.cube([X(11, 16), 57.4, -31], [16, 9.4, 10], HIDE)
        arm.cube([X(24, 15), 58.4, -29.6], [15, 7.2, 8], HIDE)
        arm.cube([X(37, 14), 59.2, -28.8], [14, 5.6, 6.4], FINE)
        for k, x0 in enumerate((15, 23, 31, 39)):  # plates down the front of the arm
            arm.cube([X(x0, 9), 63.6 - 0.7 * k, -31.4 + 0.5 * k], [9, 1.7, 6 - 0.5 * k], SHELL if k % 2 else SHELL_D, rotation=[0, 0, -5 * sx], pivot=[(x0 + 8) * sx, 64, -28])
        for name, x0, w, d in (("web_arm_", 12, 40, 17),):
            wa = m.bone(name + side, arm, (32 * sx, 61.6, -23))
            wt = m.bone("web_arm_tip_" + side, wa, (32 * sx, 61.6, 1))
            for i, (xx, ww, back) in enumerate(((10, 14, 33), (24, 14, 30), (38, 14, 28))):
                wa.cube([X(xx, ww), 61.3, -23.5], [ww, 0.6, 24.8], web0(0, 0, (0, 0.5)) if i != 1 else web1(1, 0, (0, 0.5)))
                wt.cube([X(xx, ww), 61.3, 1.2], [ww, 0.6, back], web0(i, 6, (0.5, 1)))
            for xx in (24, 38):  # the stiff cords in the skin
                wa.cube([X(xx - 0.7, 1.4), 60.9, -23.5], [1.4, 1.4, 24.8], SMALL)
                wt.cube([X(xx - 0.5, 1.0), 61.1, 1.2], [1.0, 1.0, 29], SMALL)
        fore = m.bone("wing_fore_" + side, arm, (52 * sx, 62, -26))
        fore.cube([X(48.4, 7.4), 58, -30.2], [7.4, 7.8, 8.4], SHELL_D)  # the elbow
        horn(fore, (52 * sx, 62, -24), [(8, 3.2, 14, 30), (6, 2.0, 26, 22)], PURPUR_TIP, sx)
        fore.cube([X(54, 20), 59.2, -29], [20, 5.8, 6.6], HIDE)
        fore.cube([X(73, 25), 59.8, -28.2], [25, 4.6, 5.2], FINE)
        for k, x0 in enumerate((57, 67, 77, 87)):
            fore.cube([X(x0, 10.5), 64 - 0.35 * k, -29.8 + 0.4 * k], [10.5, 1.4, 5 - 0.3 * k], SHELL_D if k % 2 else SHELL, rotation=[0, 0, -4 * sx], pivot=[(x0 + 10) * sx, 64.4, -28])
        wf = m.bone("web_fore_" + side, fore, (75 * sx, 61.6, -23))
        wft = m.bone("web_fore_tip_" + side, wf, (75 * sx, 61.6, 1))
        for i, (xx, ww, back) in enumerate(((52, 16, 26), (68, 16, 24), (84, 17, 25))):
            wf.cube([X(xx, ww), 61.25, -23.5], [ww, 0.6, 24.8], web1(1, 0, (0, 0.5)) if i != 1 else web0(0, 0, (0, 0.5)))
            wft.cube([X(xx, ww), 61.25, 1.2], [ww, 0.6, back], web1(i, 6, (0.5, 1)))
        for xx in (52, 68, 84):
            wf.cube([X(xx - 0.7, 1.4), 60.9, -23.5], [1.4, 1.4, 24.8], SMALL)
            wft.cube([X(xx - 0.5, 1.0), 61.05, 1.2], [1.0, 1.0, 23], SMALL)
        fore.cube([X(95.5, 8.5), 58.6, -28.8], [8.5, 6.8, 8], SHELL)  # the wrist
        th = m.bone("thumb_" + side, fore, (99 * sx, 62, -28))
        th.cube([X(97.4, 3.2), 60.6, -34], [3.2, 3.2, 7], FINE, rotation=[-14, -14 * sx, 0], pivot=[99 * sx, 62, -28])
        th.cube([X(98.2, 2.4), 61.0, -40.5], [2.4, 2.6, 7.4], CLAW, rotation=[-4, -24 * sx, 0], pivot=[99 * sx, 63, -33])
        th.cube([X(100.6, 1.5), 60.2, -45], [1.5, 1.7, 5.4], CLAW, rotation=[24, -30 * sx, 0], pivot=[101 * sx, 61.6, -40])
        wrist = (100 * sx, 62, -25)
        mats = (FINE, SHELL, web0)
        # the leading finger keeps the old tip's name; the others fan back from the same wrist
        for i, (name, yaw, k) in enumerate((("wing_tip_", 5, 1.0), ("finger_2_", 32, 1.0), ("finger_3_", 59, 0.94), ("finger_4_", 86, 0.88))):
            segs = tuple((l * k, t * (1 - 0.07 * i)) for l, t in ((19, 3.9), (17, 3.1), (14, 2.3), (8, 1.5)))
            deep = (9, 17, 25, 19) if i < 3 else (5, 7, 7, 4)
            webs = tuple((x0 * k, w * k, d, sc) for (x0, w, sc), d in zip(((1, 13, 0), (14, 14, 0), (28, 14, 4), (42, 11, 9)), deep))
            finger(m, name + side, fore, wrist, yaw, sx, segs, webs, (FINE, SHELL, web1 if i % 2 else web0), lift=-0.35 * i)


# The joints of a leg: shoulder, elbow, wrist; hip, knee, hock, ankle. (eyrie_sovereign_anims.py bends them to keep feet planted.)
FORE = ((14, 46, -25), (14, 27, -16), (14, 7, -23))
HIND = ((13, 49, 18), (14, 31, 9), (13.4, 16, 25), (13, 6, 19))


def legs(m, chest, hips):
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)

        def at(p, dy=0.0, dz=0.0):
            return (p[0] * sx, p[1] + dy, p[2] + dz)

        def part(bone, p, q, u, v, size, mat, dz=0.0, extra=1.5):
            """A box round the leg between two fractions of the way from joint p to joint q."""
            a, b = (tuple(i + (j - i) * f for i, j in zip(at(p), at(q))) for f in (u, v))
            along(bone, (a[0], a[1], a[2] + dz), (b[0], b[1], b[2] + dz), size, mat, extra)

        s, e, w = FORE
        fu = m.bone("foreleg_upper_" + side, chest, at(s))
        part(fu, s, e, -0.22, 0.5, (11, 14), HIDE)
        part(fu, s, e, 0.2, 0.8, (9.4, 11.5), HIDE)
        part(fu, s, e, 0.6, 1.08, (8, 9), FINE)
        for k, u in enumerate((-0.1, 0.22, 0.52)):  # plates down the outside
            c = tuple(i + (j - i) * u for i, j in zip(at(s), at(e)))
            ray(fu, (c[0] + (5.2 - 0.6 * k) * sx, c[1] + 2, c[2]), 8.4, 1.6, SHELL if k == 1 else SHELL_D, -62, 5, sx, h=11 - 1.6 * k)
        horn(fu, at(e, 1, 3), [(6, 3, 24, 8), (5, 1.9, 36, 6)], PURPUR_TIP, sx)
        fl = m.bone("foreleg_lower_" + side, fu, at(e))
        part(fl, e, w, -0.08, 0.5, (8.4, 9.6), HIDE)
        part(fl, e, w, 0.35, 1.05, (6.6, 7), FINE)
        for k, u in enumerate((0.12, 0.42, 0.7)):  # bracers down the front
            part(fl, e, w, u, u + 0.24, (7.2 - 0.6 * k, 2), SHELL if k == 0 else SHELL_D, dz=-4.6 + 0.6 * k)
        for u, l in ((0.3, 6), (0.58, 5)):
            c = tuple(i + (j - i) * u for i, j in zip(at(e), at(w)))
            ray(fl, (c[0], c[1], c[2] + 3), l, 1.9, PURPUR_TIP, 30, 6, sx)
        ff = m.bone("forefoot_" + side, fl, at(w))
        ff.cube([X(9.4, 9.2), 1.4, -28.6], [9.2, 5.6, 9.6], HIDE)
        ff.cube([X(10, 8), 5.8, -28], [8, 1.6, 6], SHELL_D, rotation=[8, 0, 0], pivot=[14 * sx, 6, -23])
        for k, (dx, yaw) in enumerate(((10.4, -16), (14.0, 1), (17.6, 18))):
            toe(m, "toe_fore_%s_%d" % (side, k + 1), ff, (dx * sx, 2.4, -28), yaw, sx, SMALL, CLAW, 3.3, 6.8)
        ray(ff, (9.6 * sx, 3.4, -20.5), 5, 1.8, HORN, -10, -20, sx)

        h, n, k_, a_ = HIND
        hu = m.bone("hindleg_upper_" + side, hips, at(h))
        part(hu, h, n, -0.25, 0.55, (12.5, 19), HIDE, dz=1.5)
        part(hu, h, n, 0.3, 0.85, (11, 14), HIDE)
        part(hu, h, n, 0.7, 1.12, (8.6, 10), FINE)
        for k, u in enumerate((-0.15, 0.2, 0.52)):
            c = tuple(i + (j - i) * u for i, j in zip(at(h), at(n)))
            ray(hu, (c[0] + (6.0 - 0.6 * k) * sx, c[1] + 4, c[2] - 1), 9.6, 1.7, SHELL if k == 0 else SHELL_D, -64, 6, sx, h=15 - 2.6 * k)
        part(hu, h, n, 0.82, 1.14, (6.6, 4), SHELL, dz=-4.4)  # the kneecap
        hl = m.bone("hindleg_lower_" + side, hu, at(n))
        part(hl, n, k_, -0.08, 0.55, (9, 10.5), HIDE)
        part(hl, n, k_, 0.4, 1.06, (6.8, 7), FINE)
        horn(hl, at(k_, 0.6, 1.5), [(5.5, 2.9, 28, 4), (5, 1.8, 44, 4)], PURPUR_TIP, sx)
        ho = m.bone("hindleg_hock_" + side, hl, at(k_))
        part(ho, k_, a_, -0.1, 1.1, (6.2, 6), FINE)
        part(ho, k_, a_, 0.1, 0.8, (6.6, 2), SHELL_D, dz=-3.6)
        hf = m.bone("hindfoot_" + side, ho, at(a_))
        hf.cube([X(8, 10), 1.4, 12.4], [10, 5.6, 10], HIDE)
        hf.cube([X(8.6, 8.8), 6.0, 12.8], [8.8, 1.7, 6.4], SHELL_D, rotation=[9, 0, 0], pivot=[13 * sx, 6.6, 19])
        for k, (dx, yaw) in enumerate(((9.2, -15), (13.0, 1), (16.8, 17))):
            toe(m, "toe_hind_%s_%d" % (side, k + 1), hf, (dx * sx, 2.6, 13), yaw, sx, SMALL, CLAW, 3.6, 7.2)
        ray(hf, (13 * sx, 3.4, 21.6), 6, 2.4, HORN, -14, 0, sx)


def rump(m, body):
    hips = m.bone("hips", body, (0, 52, 12))
    hips.cube([-10, 43, 8], [20, 19, 17], HIDE)
    hips.cube([-8, 45.4, 23], [16, 15, 8.5], HIDE)
    hips.cube([-7, 60.6, 9], [14, 2.6, 17], SHELL_D)
    for i, z in enumerate((9, 15.5)):
        hips.cube([-5.6, 42 + 0.6 * i, z], [11.2, 2.4, 7.6], BELLY, rotation=[-6, 0, 0], pivot=[0, 44, z + 7])
    for sx in (-1, 1):
        X = mirror(sx)
        for k, z in enumerate((10, 16, 22)):
            hips.cube([X(8.6 - 0.8 * max(0, k - 1), 2), 53.5, z], [2, 6.6, 7], SHELL if k == 1 else SHELL_D, rotation=[0, 8 * sx, -10 * sx], pivot=[9 * sx, 57, z])
    blade(m, "spine_7", hips, (0, 62.4, 11), 11, 42, (PURPUR, PURPUR_TIP), 2.5, 4.4)
    blade(m, "spine_8", hips, (0, 61.6, 21), 10, 40, (PURPUR, PURPUR_TIP), 2.4, 4.0)
    return hips


def tail(m, hips):
    parent = hips
    for i in range(8):
        py, pz = 54 - i, 30 + 10 * i
        t = m.bone("tail_%d" % (i + 1), parent, (0, py, pz))
        w = 14.6 - 1.25 * i
        t.cube([-w / 2, py - w * 0.46, pz - 1.2], [w, w * 0.86, 12.2], HIDE if i < 4 else FINE)
        t.cube([-w * 0.36, py + w * 0.32, pz - 0.6], [w * 0.72, w * 0.2, 11], SHELL_D)
        t.cube([-w * 0.34, py - w * 0.56, pz - 0.4], [w * 0.68, 1.8, 11.6], BELLY, rotation=[3, 0, 0], pivot=[0, py - w * 0.5, pz])
        for sx in (-1, 1):
            ray(t, (w / 2 * sx, py + 0.4, pz + 0.6), 8.8, 1.4, SHELL if i % 2 == 0 else SHELL_D, -4, 9, sx, h=w * 0.42)
            if i % 2:
                ray(t, (w * 0.46 * sx, py - 0.5, pz + 5), 5.8 - 0.3 * i, 1.9 - 0.08 * i, PURPUR_TIP, 6, 42, sx)
        blade(m, "spine_t%d" % (i + 1), t, (0, py + w * 0.5, pz + 4.2), 9.4 - 0.55 * i, 38, (PURPUR, PURPUR_TIP), 2.2 - 0.12 * i, max(0, 3.4 - 0.45 * i))
        parent = t
    fin = m.bone("tail_fin", parent, (0, 46, 109))
    fin.cube([-2.6, 43.6, 107.5], [5.2, 5.2, 9], FINE)
    mace = m.bone("mace", fin, (0, 46, 113))
    mace.cube([-5.4, 41, 113], [10.8, 10.4, 13], HIDE)
    mace.cube([-6.6, 42.6, 115], [13.2, 7.2, 8.6], SHELL)
    mace.cube([-4, 39.8, 115], [8, 12.8, 8.6], SHELL)
    mace.cube([-3.6, 42.8, 125], [7.2, 6.8, 4], SHELL_D)
    for sx in (-1, 1):
        for z, l in ((115, 9), (120.5, 11)):
            horn(mace, (5.6 * sx, 46.2, z), [(l * 0.5, 3.4, 4, 66), (l * 0.42, 2.4, 8, 56), (l * 0.34, 1.4, 14, 40)], PURPUR_TIP, sx)
        for dy, a in ((4.6, 36), (-4.6, -36)):
            horn(mace, (3.8 * sx, 46.2 + dy, 121), [(7.5, 3.0, a, 34), (6, 2.0, a * 0.8, 26), (4.5, 1.2, a * 0.5, 18)], PURPUR_TIP, sx)
    for z, l in ((113.5, 10), (119, 13)):
        horn(mace, (0, 50.6, z), [(l * 0.5, 3.2, 62, 0), (l * 0.42, 2.2, 52, 0), (l * 0.3, 1.3, 36, 0)], PURPUR_TIP)
    horn(mace, (0, 46, 127), [(8, 3.4, 4, 0), (7, 2.3, 10, 0), (5, 1.3, 18, 0)], PURPUR_TIP)


def build():
    m = Model(M, density=1.0, bounds=(22, 11, 4))
    root = m.bone("root", None, (0, 0, 0))
    body = m.bone("body", root, (0, 52, -4))
    torso(m, body)
    chest = breast(m, body)
    skull(m, neck(m, chest))
    wings(m, chest)
    hips = rump(m, body)
    legs(m, chest, hips)
    tail(m, hips)
    return m


def write(m, glow_name):
    """Writes the model, its skin, and its glow (textures/entity/glow, black where nothing glows; client/GlowLayer adds it)."""
    m.write()
    mask = os.path.join(ASSETS, "textures", "entity", m.name + "_glowmask.png")
    g = Image.open(mask).convert("RGBA")
    out = Image.new("RGBA", g.size, (0, 0, 0, 255))
    out.paste(g, (0, 0), g)
    for age in ("", "_young", "_old"):
        out.save(os.path.join(ASSETS, "textures", "entity", "glow", glow_name + age + ".png"))
    os.remove(mask)


if __name__ == "__main__":
    m = build()
    write(m, M)
    print("%d bones, %d cubes" % (len(m.bones), sum(len(b.cubes) for b in m.bones)))
