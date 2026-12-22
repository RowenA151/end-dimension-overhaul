#!/usr/bin/env python3
"""The Veilwing (model name sky_dragon): the grown dragon of the sky biomes, after the detail of the Eyrie Sovereign.

A thing made for staying up. Everything on it is drawn out and thin: wings twice the length of its body and hardly deeper
than its neck is long, their last third a springy tip; a second small pair at the hips that it steers with; a slight
body slung under a deep breast keel; long smooth plumes of scale laid along its neck, shoulders and thighs; a beaked head
under one tall sail of a crest; two feelers at the mouth; and for a tail a whip that parts into two streamers, each a
ribbon in four lengths that follow one another. Storm blue above, moon pale below, night at the wing roots, with stars in
the skin of its wings that show when nothing else of it does. No horns, no spines, nothing that would catch the wind.

Same leg joints and trunk as the Sovereign (eyrie_sovereign.py), so its clips can start from the same moves. Bones of its
own: crest_1..3, barbel_*, primary_* (the wing's last third), vane_* and vane_tip_*, ruff_1..3, streamer_*_1..4; it has no
heart, spines, frills, pauldrons or mace. Drawn at skyLife.dragonScale in the game.

Usage (repo root): python3 scripts/models/veilwing.py && python3 scripts/models/veilwing_anims.py
"""
import math

from detail_kit import eye, flat
from dragon_body import PALE, along, belly, finger, forward_horny, horny, lit, plate, scales, toe, web, write
from dragon_rig import horn, mirror, ray
from eyrie_sovereign import FORE, HIND
from mobgen import Material, Model

M = "sky_dragon"
TEAL = (110, 236, 214)

HIDE = scales((134, 170, 236), (160, 198, 244), (228, 242, 252), 1, depth=26, sheen=(212, 234, 252))
FINE = scales((126, 162, 232), (154, 192, 242), (224, 238, 250), 2, cell=(4, 3), depth=20)
SMALL = scales((100, 130, 198), (122, 154, 214), (174, 200, 232), 3, cell=(3, 3), depth=15)
PLUME = plate((92, 124, 196), (190, 218, 246), 5)  # long smooth scales, pale at the tip
PLUME_D = plate((62, 86, 150), (136, 172, 222), 6)
NIGHT = flat((38, 50, 92), var=5, edge=0.0, seed=4)
BELLY = belly((214, 236, 255), 8)  # cool: the End's light turns white to mud
BEAK = horny((86, 102, 140), (222, 234, 242), 9, rings=8)
BEAK_F = forward_horny((86, 102, 140), (222, 234, 242), 10)
CLAW = forward_horny((58, 70, 104), (190, 206, 224), 13)
MOUTH = flat((74, 48, 104), var=8, edge=0.1, seed=15)
TONGUE = flat((132, 96, 176), var=8, edge=0.2, seed=16)
for mat, col, a in ((HIDE, (104, 146, 232), 0.20), (FINE, (104, 146, 232), 0.22), (SMALL, (84, 120, 210), 0.16), (BELLY, (150, 194, 255), 0.20), (PLUME, (120, 176, 250), 0.26)):
    mat.glow_fn = lambda f, x, y, w, h, g=lit(col, a): g  # a storm cloud's own faint light: it flies high up against a dark sky
EYE = eye(TEAL, (220, 255, 248), slit=(14, 24, 34))
EYE.glow_fn = lambda f, x, y, w, h: None if f in ("east", "west") and w >= 3 and x == w // 2 else lit(TEAL, 0.85)


def starry(mat, seed, thick=30, edge=0.0):
    """A membrane with stars in it: one texel in `thick` shines, a few of them brightly."""
    under = mat.glow_fn

    def g(face, x, y, w, h):
        if face not in ("up", "down"):
            return None
        if under and under(face, x, y, w, h) is None:
            return None  # cut away
        r = (x * 7349 + y * 9151 + seed * 6007 + (x * y) % 61 * 389) % 9973
        if r % thick == 0:
            return lit(PALE, (0.35, 0.5, 0.95)[r % 3])
        return under(face, x, y, w, h) if edge else None
    return Material(mat.base, fn=mat.fn, seed=seed, glow_fn=g)


def skin(i, scallop, span=(0.0, 1.0), k=0, thick=34):
    """Its wings: night at the bone, thinning to lit teal along the trailing edge."""
    a, b = ((50, 66, 128), (104, 206, 222)) if k == 0 else ((58, 76, 140), (118, 216, 228))
    return starry(web(a, b, 60 + i * 3 + 11 * k, scallop=scallop, span=span, veins=6 + i % 2, edge_glow=0.62), 7 + i * 5 + k, thick, 1.0)


def ribbon(i, trail=0.0):
    return starry(web((92, 140, 206), (166, 236, 236), 90 + i, scallop=trail, veins=4, edge_glow=0.62), 31 + i, 22, 1.0)


def sail(seed, cut):
    """Skin standing on edge under a spar: night by the bone, teal below, starred, its free edge curved `cut` texels deep."""
    def depth(x, w):
        return cut * math.sin(math.pi * (x + 0.5) / w)

    def fn(face, x, y, w, h, rng):
        if face not in ("east", "west"):
            return (62, 92, 160, 255) if face == "up" else (0, 0, 0, 0)
        if h - 1 - y < depth(x, w):
            return (0, 0, 0, 0)
        t = y / max(1, h - 1)
        n = rng.uniform(-4, 4) - (18 if (x + int(2 * t)) % 5 == 0 else 0)
        return (*(a + (b - a) * t ** 1.2 + n for a, b in zip((72, 104, 182), (150, 230, 236))), 255)

    def g(face, x, y, w, h):
        if face not in ("east", "west") or h - 1 - y < depth(x, w):
            return None
        if h - 1 - y < depth(x, w) + 1.2:
            return lit((63, 230, 210), 0.45)
        return lit(PALE, 0.7) if (x * 31 + y * 17 + seed * 7) % 23 == 0 else lit((63, 230, 210), 0.06)
    return Material((72, 104, 182), fn=fn, seed=seed, glow_fn=g)


def plume(bone, at, l, w, pitch, yaw, sx, mat, h=0.9):
    """A long flat scale lying back from `at`, with a narrower tip."""
    end = ray(bone, at, l * 0.72, w, mat, pitch, yaw, sx, h=h)
    ray(bone, tuple(p + (q - p) * 0.92 for p, q in zip(at, end)), l * 0.42, w * 0.55, mat, pitch - 3, yaw * 0.7, sx, h=h * 0.7)


def torso(m, body):
    body.cube([-6.2, 46, -17], [12.4, 13.6, 16], HIDE)
    body.cube([-5.2, 47.4, -3], [10.4, 11.8, 13], HIDE)
    for i, z in enumerate((-15.5, -10.5, -5.5, -0.5, 4)):
        w = 9.6 - 0.8 * i
        body.cube([-w / 2, 44.4 + 0.65 * i, z], [w, 2.0, 6.0], BELLY, rotation=[-6, 0, 0], pivot=[0, 45, z + 6])
    for i, z in enumerate((-15, -8, -1, 5)):  # overlapping plumes down the back and sides
        body.cube([-2.4 + 0.2 * i, 58.9 - 0.3 * i, z], [4.8 - 0.4 * i, 1.3, 9.5], PLUME if i % 2 else PLUME_D, rotation=[4, 0, 0], pivot=[0, 59, z + 9])
        for sx in (-1, 1):
            plume(body, (4.6 * sx, 57.8 - 0.4 * i, z - 1), 11, 4.4, -4, 7, sx, PLUME_D if i % 2 else PLUME)
            plume(body, (6.0 * sx, 53.6 - 0.2 * i, z - 1), 10, 1.0, -6, 6, sx, PLUME if i % 2 else PLUME_D, h=4.0)
    s = m.bone("shed_scale", body, (-7, 54, -2))
    s.cube([-7.6, 51, -5], [1.1, 5, 7], PLUME, rotation=[0, -8, -8], pivot=[-7, 54, -5])


def breast(m, body):
    chest = m.bone("chest", body, (0, 52, -20))
    chest.cube([-7.6, 44, -35], [15.2, 17, 19], HIDE)
    chest.cube([-6, 40.4, -34.5], [12, 5, 17], HIDE, rotation=[-7, 0, 0], pivot=[0, 43, -17])
    chest.cube([-2.2, 34.6, -34], [4.4, 7.5, 15], BELLY, rotation=[-13, 0, 0], pivot=[0, 41, -18])  # the keel its flight muscles hang from
    chest.cube([-1.2, 33.0, -35.5], [2.4, 5, 8], BELLY, rotation=[-24, 0, 0], pivot=[0, 38, -28])
    for i, z in enumerate((-33.5, -28.8, -24.1, -19.4)):
        w = 9.4 + 0.5 * i
        chest.cube([-w / 2, 39.6 + 0.9 * i, z], [w, 2.0, 6.0], BELLY, rotation=[-11, 0, 0], pivot=[0, 41 + i, z + 6])
    for i, z in enumerate((-33, -26.5, -21)):
        chest.cube([-2.8, 60.4 + 0.2 * i, z], [5.6, 1.4, 9], PLUME if i % 2 else PLUME_D, rotation=[4, 0, 0], pivot=[0, 61, z + 8])
    for side, sx in (("left", 1), ("right", -1)):
        X = mirror(sx)
        chest.cube([X(5.6, 6.0), 47, -33], [6.0, 14, 14], HIDE, rotation=[0, 0, -8 * sx], pivot=[8 * sx, 56, -26])
        chest.cube([X(8.0, 4.4), 55, -31.5], [4.4, 8, 11], FINE, rotation=[0, 0, -14 * sx], pivot=[10 * sx, 58, -26])  # the flight shoulder
        r = m.bone("rib_" + side, chest, (7.4 * sx, 59, -24))
        for k, z in enumerate((-32, -26.5, -21)):
            plume(r, (8.6 * sx, 55.5 - 1.2 * k, z), 13, 1.0, -9, 5, sx, PLUME if k % 2 else PLUME_D, h=5.4)
            plume(r, (8.0 * sx, 49.6 - 0.4 * k, z + 1.5), 11, 1.0, -5, 4, sx, PLUME_D if k % 2 else PLUME, h=4.6)
        for k, (y, z, l, yaw) in enumerate(((62.4, -31, 15, 24), (61.8, -28, 17, 15), (61, -25, 17, 6))):  # shoulder plumes, over the wing's root
            plume(chest, ((6.4 - 1.2 * k) * sx, y, z), l, 4.6, 5, yaw, sx, PLUME if k % 2 else PLUME_D)
    return chest


NECK = [(0, 57, -33), (0, 64.6, -44.5), (0, 71.4, -56), (0, 77, -68), (0, 81, -80)]


def neck(m, chest):
    parent = chest
    for i in range(4):
        a, b = NECK[i], NECK[i + 1]
        n = m.bone("neck_%d" % (i + 1), parent, a)
        w, h = (9.4, 7.6, 6.4, 5.8)[i], (11.0, 8.8, 7.2, 6.6)[i]
        along(n, a, b, (w - 2.0, h), HIDE, 4.5)
        along(n, (0, a[1] + 0.2, a[2]), (0, b[1] + 0.2, b[2]), (w, h - 3.4), HIDE, 3.6)
        t = h / 2 - 0.3
        for k in range(3):
            p, q = (tuple(c + (d - c) * f for c, d in zip(a, b)) for f in (k / 3, (k + 1) / 3))
            along(n, (0, p[1] - t - 0.4, p[2]), (0, q[1] - t + 0.1, q[2]), (w - 3.0, 1.6), BELLY, 1.4)
            for sx in (-1, 1):  # plumes along its sides, each over the root of the one behind
                plume(n, ((w / 2 - 0.3) * sx, q[1] + 0.8, q[2] + 0.5), 9.6 - 0.8 * i, 0.9, -32, 5, sx, PLUME if (k + i) % 2 else PLUME_D, h=(4.4 - 0.5 * i))
        mid = tuple((c + d) / 2 for c, d in zip(a, b))
        if i < 3:  # a low ruff that lifts
            r = m.bone("ruff_%d" % (i + 1), n, (0, mid[1] + h * 0.6, mid[2] - 2))
            for x, yaw, l in ((0, 0, 14), (2.2, 9, 12), (3.4, 18, 9.5)):
                for sx in ((1,) if x == 0 else (-1, 1)):
                    plume(r, (x * sx, mid[1] + h * 0.62 + 1.4 - 0.4 * x, mid[2] - 4), l - 1.4 * i, 3.4 - 0.4 * i, -21 + 1.5 * x, yaw, sx, PLUME if x == 2.2 else PLUME_D)
        if i == 2:
            s = m.bone("throat", n, (0, 72, -62))
            along(s, (0, 68.6, -57), (0, 74.6, -70), (3.2, 4.6), BELLY, 3)
        parent = n
    return parent


def skull(m, parent):
    head = m.bone("head", parent, (0, 81, -80))
    head.cube([-4.2, 77.4, -93], [8.4, 8.8, 13.5], HIDE)
    head.cube([-3.2, 78.4, -81.5], [6.4, 6.4, 5], HIDE)
    head.cube([-3.4, 78.0, -101], [6.8, 6.4, 9.5], FINE, rotation=[-4, 0, 0], pivot=[0, 82, -92])
    head.cube([-2.5, 78.2, -108], [5.0, 5.0, 8.5], FINE)
    # the beak: long, ridged, hooked
    head.cube([-1.9, 78.4, -118.5], [3.8, 4.0, 12.5], BEAK_F, rotation=[-2, 0, 0], pivot=[0, 80, -106])
    head.cube([-1.3, 78.6, -126.5], [2.6, 2.9, 9], BEAK_F, rotation=[1, 0, 0], pivot=[0, 80, -118])
    head.cube([-0.9, 76.0, -129], [1.8, 5.0, 3.0], BEAK_F, rotation=[24, 0, 0], pivot=[0, 81, -127])
    head.cube([-0.7, 82.2, -116], [1.4, 1.2, 12], BEAK, rotation=[7, 0, 0], pivot=[0, 82, -105])
    head.cube([-2.9, 77.5, -108], [5.8, 1.0, 26], MOUTH)
    head.cube([-1.3, 78.0, -122], [2.6, 0.8, 14], MOUTH)
    for z, w, y, l in ((-104, 4.0, 83.0, 8), (-97, 5.0, 84.6, 9), (-89, 5.8, 85.8, 10)):
        head.cube([-w / 2, y, z], [w, 1.1, l], PLUME if int(z) % 2 else PLUME_D, rotation=[7, 0, 0], pivot=[0, y, z + l])
    face = m.bone("face", head, (0, 81, -80))
    # the crest: three spars, each on the last, and the sail between them
    c1 = m.bone("crest_1", head, (0, 86, -98))
    p1 = ray(c1, (0, 85.4, -101), 19, 2.4, BEAK, 27, 0, 1)
    c1.cube([-0.35, 74.6, -100], [0.7, 10, 18], sail(1, 0), rotation=[27, 0, 0], pivot=[0, 85.4, -101])
    c2 = m.bone("crest_2", c1, p1)
    p2 = ray(c2, p1, 18, 1.9, BEAK, 34, 0, 1)
    c2.cube([-0.3, p1[1] - 13.6, p1[2] - 0.5], [0.6, 13, 18], sail(2, 4), rotation=[34, 0, 0], pivot=[0, p1[1], p1[2]])
    c3 = m.bone("crest_3", c2, p2)
    p3 = ray(c3, p2, 16, 1.3, BEAK, 24, 0, 1)
    c3.cube([-0.25, p2[1] - 9.4, p2[2] - 0.5], [0.5, 9, 16], sail(3, 5), rotation=[24, 0, 0], pivot=[0, p2[1], p2[2]])
    ray(c3, p3, 9, 0.8, BEAK, 12, 0, 1)
    for side, sx in (("left", 1), ("right", -1)):
        X = mirror(sx)
        head.cube([X(2.8, 2.4), 75.8, -92], [2.4, 7.6, 9], HIDE, rotation=[0, 5 * sx, 5 * sx], pivot=[3.6 * sx, 80, -92])
        head.cube([X(1.2, 0.9), 80.4, -120], [0.9, 0.9, 4], NIGHT, rotation=[0, 3 * sx, 0], pivot=[1.6 * sx, 81, -118])
        head.cube([X(3.3, 1.0), 80.4, -98.4], [1.0, 4.4, 7.0], NIGHT)
        e = m.bone("eye_" + side, head, (3.9 * sx, 82.7, -95))
        e.cube([X(3.4, 1.6), 80.9, -98], [1.6, 3.6, 5.6], EYE, rotation=[0, 7 * sx, 0], pivot=[4.2 * sx, 82, -93])
        b = m.bone("brow_" + side, head, (3.8 * sx, 85.4, -91.5))
        b.cube([X(2.5, 2.9), 84.8, -99.5], [2.9, 1.5, 9.4], PLUME_D, rotation=[11, 0, -9 * sx], pivot=[4 * sx, 85.2, -91.5])
        plume(b, (4.4 * sx, 85.4, -94), 11, 2.0, 8, 12, sx, PLUME)
        l = m.bone("lip_" + side, head, (3.2 * sx, 79, -94))
        l.cube([X(2.6, 1.1), 77.2, -107.5], [1.1, 1.9, 14.5], PLUME_D, rotation=[0, 4 * sx, 0], pivot=[3.2 * sx, 78, -94])
        for z in (-105, -102, -99, -96):  # a comb of fine teeth behind the beak
            head.cube([X(1.9 + (z + 105) * 0.09, 0.6), 75.9, z], [0.6, 2.2, 0.8], BEAK_F, rotation=[-8, 0, 0], pivot=[2 * sx, 78, z])
        for k, (y, z, p, l_) in enumerate(((82.2, -83, 6, 14), (79.6, -83, -8, 13), (77.2, -85, -20, 10))):  # cheek plumes
            plume(face, (4.4 * sx, y, z), l_, 0.9, p, 12, sx, PLUME if k % 2 else PLUME_D, h=3.4)
        f = m.bone("frill_" + side, head, (2.8 * sx, 78.4, -106))  # a feeler from the corner of the beak
        mid = horn(f, (2.8 * sx, 78.4, -106), [(10, 1.3, -16, 26), (9, 1.05, -12, 18)], PLUME, sx)
        g = m.bone("barbel_" + side, f, mid)
        end = horn(g, mid, [(9, 0.9, -8, 10), (9, 0.75, -4, 6)], PLUME, sx)
        ray(g, end, 7, 3.0, ribbon(4, 2), 0, 4, sx, h=0.5)  # a little flag at its end
    jaw = m.bone("jaw", head, (0, 77, -93))
    jaw.cube([-3.3, 74.4, -100], [6.6, 3.2, 10], HIDE)
    jaw.cube([-2.4, 75.0, -109], [4.8, 2.5, 10], FINE)
    jaw.cube([-1.5, 75.6, -120], [3.0, 1.9, 12], BEAK_F)
    jaw.cube([-1.0, 76.0, -125], [2.0, 1.4, 6], BEAK_F)
    jaw.cube([-1.9, 77.2, -110], [3.8, 0.5, 17], MOUTH)
    for z, w in ((-107, 3.2), (-100.5, 4.2)):
        jaw.cube([-w / 2, 74.0, z], [w, 1.3, 7.6], BELLY, rotation=[-5, 0, 0], pivot=[0, 75, z + 7])
    chin = m.bone("chin", jaw, (0, 75, -104))
    for z, l, x in ((-108, 7, 0), (-104.5, 9, 1.0), (-104, 9, -1.0), (-100, 8, 0)):
        plume(chin, (x, 74.8, z), l, 1.4, -24, 0, 1, PLUME)
    t = m.bone("tongue", jaw, (0, 77.8, -96))
    t.cube([-1.1, 77.6, -108], [2.2, 0.7, 12], TONGUE)
    t2 = m.bone("tongue_tip", t, (0, 77.9, -108))
    t2.cube([-0.8, 77.6, -117], [1.6, 0.6, 9], TONGUE)


def wings(m, chest):
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        arm = m.bone("wing_arm_" + side, chest, (11 * sx, 60, -26))
        arm.cube([X(8, 18), 57.0, -29.6], [18, 6.0, 7.4], HIDE)
        arm.cube([X(24, 22), 57.9, -28.6], [22, 4.4, 5.8], FINE)
        arm.cube([X(44, 22), 58.4, -28.0], [22, 3.5, 4.6], FINE)
        for k in range(6):  # plumes over the arm, pointing out along it
            x0 = 12 + 8.6 * k
            arm.cube([X(x0, 11), 62.2 - 0.36 * k, -29.4 + 0.25 * k], [11, 0.9, 5.6 - 0.35 * k], PLUME if k % 2 else PLUME_D, rotation=[0, 0, 4 * sx], pivot=[x0 * sx, 62, -27])
            plume(arm, ((x0 + 3) * sx, 61.2 - 0.3 * k, -24.6), 11 - 0.7 * k, 8.2, 1, 12, sx, PLUME_D if k % 2 else PLUME)
        wa = m.bone("web_arm_" + side, arm, (34 * sx, 59.6, -23.5))
        wt = m.bone("web_arm_tip_" + side, wa, (34 * sx, 59.6, -9))
        for i, (xx, ww, back) in enumerate(((8, 15, 17), (23, 14, 14), (37, 14, 12), (51, 14, 11))):
            wa.cube([X(xx, ww), 59.4, -24], [ww, 0.5, 15.2], skin(i, 0, (0, 0.5), i % 2))
            wt.cube([X(xx, ww), 59.4, -8.8], [ww, 0.5, back], skin(i, 3, (0.5, 1), i % 2))
        for xx in (23, 37, 51):
            wa.cube([X(xx - 0.4, 0.8), 59.1, -24], [0.8, 1.0, 15.2], SMALL)
            wt.cube([X(xx - 0.35, 0.7), 59.2, -8.8], [0.7, 0.8, 11], SMALL)
        fore = m.bone("wing_fore_" + side, arm, (65 * sx, 60, -26))
        fore.cube([X(62.2, 5.6), 57.2, -28.8], [5.6, 5.4, 6], PLUME_D)
        plume(fore, (64.5 * sx, 60.4, -25), 11, 2.6, 6, 12, sx, PLUME)
        fore.cube([X(66, 28), 58.2, -28.0], [28, 3.5, 4.6], FINE)
        fore.cube([X(93, 28), 58.7, -27.6], [28, 2.8, 3.8], FINE)
        for k in range(5):
            x0 = 68 + 10 * k
            fore.cube([X(x0, 12), 61.5 - 0.2 * k, -28.2 + 0.15 * k], [12, 0.8, 4.4 - 0.25 * k], PLUME_D if k % 2 else PLUME, rotation=[0, 0, 3 * sx], pivot=[x0 * sx, 61, -26])
            plume(fore, ((x0 + 3) * sx, 60.6, -24.8), 8.4 - 0.4 * k, 9.4, 1, 12, sx, PLUME if k % 2 else PLUME_D)
        wf = m.bone("web_fore_" + side, fore, (92 * sx, 59.6, -23.5))
        wft = m.bone("web_fore_tip_" + side, wf, (92 * sx, 59.6, -11))
        for i, (xx, ww, back) in enumerate(((65, 14, 12), (79, 14, 11), (93, 14, 10), (107, 14, 11))):
            wf.cube([X(xx, ww), 59.35, -24], [ww, 0.5, 13.2], skin(i + 4, 0, (0, 0.5), i % 2))
            wft.cube([X(xx, ww), 59.35, -10.8], [ww, 0.5, back], skin(i + 4, 3, (0.5, 1), i % 2))
        for xx in (65, 79, 93, 107):
            wf.cube([X(xx - 0.4, 0.8), 59.1, -24], [0.8, 0.9, 13.2], SMALL)
            wft.cube([X(xx - 0.35, 0.7), 59.15, -10.8], [0.7, 0.8, 9], SMALL)
        fore.cube([X(117.6, 5.4), 57.6, -27.8], [5.4, 4.6, 5.4], PLUME_D)
        th = m.bone("thumb_" + side, fore, (119 * sx, 60, -27.4))
        th.cube([X(118, 2.0), 59, -33], [2.0, 2.0, 6.4], FINE, rotation=[-12, -14 * sx, 0], pivot=[119 * sx, 60, -27.4])
        th.cube([X(118.6, 1.5), 59.2, -39], [1.5, 1.7, 7], CLAW, rotation=[4, -26 * sx, 0], pivot=[119 * sx, 61, -32])
        wrist = (120 * sx, 60, -25.4)
        mats = (FINE, PLUME_D, lambda j, sc: skin(j + 9, sc, (0, 1), j % 2, 26))
        tip = finger(m, "wing_tip_" + side, fore, wrist, 3, sx, ((22, 2.7), (20, 2.2)), ((1, 14, 7, 0), (15, 14, 8, 0), (29, 13, 8, 2)), mats)
        r = math.radians(3)
        at = ((120 + 41.5 * math.cos(r)) * sx, 60, -25.4 + 41.5 * math.sin(r))
        finger(m, "primary_" + side, tip, at, 5, sx, ((16, 1.8), (13, 1.3), (11, 0.9)), ((0, 13, 8, 3), (13, 13, 6, 4), (26, 12, 4, 3)), mats)
        for name, yaw, segs, webs in (("finger_2_", 13, ((20, 2.3), (17, 1.8), (13, 1.2)), ((1, 13, 9, 0), (14, 13, 9, 2), (27, 13, 9, 4), (40, 9, 6, 4))),
                                      ("finger_3_", 29, ((15, 2.0), (12, 1.6), (9, 1.0)), ((1, 11, 10, 0), (12, 12, 10, 4), (24, 11, 8, 5))),
                                      ("finger_4_", 58, ((11, 1.8), (9, 1.3), (6, 0.9)), ((1, 9, 7, 0), (10, 9, 6, 3), (19, 6, 4, 3)))):
            finger(m, name + side, fore, wrist, yaw, sx, segs, webs, mats, lift=-0.25)


def legs(m, chest, hips):
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)

        def at(p, dy=0.0, dz=0.0):
            return (p[0] * sx, p[1] + dy, p[2] + dz)

        def on(p, q, u):
            return tuple(i + (j - i) * u for i, j in zip(at(p), at(q)))

        def part(bone, p, q, u, v, size, mat, dz=0.0, extra=1.5):
            a, b = on(p, q, u), on(p, q, v)
            along(bone, (a[0], a[1], a[2] + dz), (b[0], b[1], b[2] + dz), size, mat, extra)

        s, e, w = FORE
        fu = m.bone("foreleg_upper_" + side, chest, at(s))
        part(fu, s, e, -0.25, 0.45, (7, 10), HIDE)
        part(fu, s, e, 0.3, 1.05, (4.8, 6), FINE)
        for k, u in enumerate((-0.15, 0.1, 0.38)):
            c = on(s, e, u)
            plume(fu, (c[0] + (3.2 - 0.5 * k) * sx, c[1] + 2, c[2] - 1), 10 - k, 1.0, -52, 5, sx, PLUME if k % 2 else PLUME_D, h=6.4 - k)
        plume(fu, at(e, 1, 2), 10, 2.0, 10, 4, sx, PLUME)
        fl = m.bone("foreleg_lower_" + side, fu, at(e))
        part(fl, e, w, -0.08, 0.5, (4.4, 5.0), FINE)
        part(fl, e, w, 0.4, 1.05, (3.4, 3.4), SMALL)
        part(fl, e, w, 0.05, 0.95, (1.0, 1.2), SMALL, dz=2.6)
        part(fl, e, w, 0.1, 0.5, (3.4, 1.1), PLUME_D, dz=-2.6)
        ff = m.bone("forefoot_" + side, fl, at(w))
        ff.cube([X(11.2, 5.6), 1.6, -28], [5.6, 4.2, 7.6], SMALL)
        ff.cube([X(11.8, 4.4), 5.2, -27.4], [4.4, 1.1, 5], PLUME_D, rotation=[9, 0, 0], pivot=[14 * sx, 6, -23])
        for k, (dx, yaw) in enumerate(((11.6, -22), (14.0, 1), (16.4, 24))):
            toe(m, "toe_fore_%s_%d" % (side, k + 1), ff, (dx * sx, 2.4, -27.2), yaw, sx, SMALL, CLAW, 2.1, 9.4)
        horn(ff, (12 * sx, 3.8, -21), [(4, 1.4, -6, -20), (3.4, 0.9, -34, -20)], CLAW, sx)

        h, n, k_, a_ = HIND
        hu = m.bone("hindleg_upper_" + side, hips, at(h))
        part(hu, h, n, -0.28, 0.5, (8.4, 14), HIDE, dz=1)
        part(hu, h, n, 0.3, 1.05, (5.8, 7.6), FINE)
        for k, u in enumerate((-0.18, 0.08, 0.36)):
            c = on(h, n, u)
            plume(hu, (c[0] + (4.0 - 0.6 * k) * sx, c[1] + 3, c[2] - 2), 13 - 1.4 * k, 1.0, -46, 5, sx, PLUME_D if k % 2 else PLUME, h=8 - 1.4 * k)
        hl = m.bone("hindleg_lower_" + side, hu, at(n))
        part(hl, n, k_, -0.08, 0.55, (5.0, 6.0), FINE)
        part(hl, n, k_, 0.45, 1.05, (3.6, 3.8), SMALL)
        plume(hl, at(k_, 1, 0), 12, 2.4, 24, 3, sx, PLUME)
        plume(hl, on(n, k_, 0.6), 9, 1.8, 12, 6, sx, PLUME_D)
        ho = m.bone("hindleg_hock_" + side, hl, at(k_))
        part(ho, k_, a_, -0.1, 1.1, (3.4, 3.4), SMALL)
        part(ho, k_, a_, 0.1, 0.8, (3.6, 1.1), PLUME_D, dz=-2.1)
        hf = m.bone("hindfoot_" + side, ho, at(a_))
        hf.cube([X(10.0, 6.0), 1.6, 13], [6.0, 4.2, 8], SMALL)
        hf.cube([X(10.6, 4.8), 5.2, 13.4], [4.8, 1.1, 5], PLUME_D, rotation=[9, 0, 0], pivot=[13 * sx, 6, 19])
        for k, (dx, yaw) in enumerate(((10.4, -20), (13.0, 1), (15.6, 22))):
            toe(m, "toe_hind_%s_%d" % (side, k + 1), hf, (dx * sx, 2.5, 13.8), yaw, sx, SMALL, CLAW, 2.2, 9.6)
        horn(hf, (13 * sx, 3.8, 20.4), [(4, 1.6, -8, 0), (3.6, 1.0, -36, 0)], CLAW, sx)


def rump(m, body):
    hips = m.bone("hips", body, (0, 52, 12))
    hips.cube([-6.4, 46, 8], [12.8, 13.4, 16], HIDE)
    hips.cube([-5.2, 47.6, 22], [10.4, 11, 9], HIDE)
    for i, z in enumerate((9, 15, 21)):
        hips.cube([-3.6, 45 + 0.8 * i, z], [7.2, 1.8, 7], BELLY, rotation=[-6, 0, 0], pivot=[0, 46, z + 7])
        hips.cube([-2.2, 58.6 - 0.4 * i, z], [4.4, 1.2, 9], PLUME if i % 2 else PLUME_D, rotation=[4, 0, 0], pivot=[0, 59, z + 8])
        for sx in (-1, 1):
            plume(hips, (4.2 * sx, 57.6 - 0.5 * i, z), 11, 4.0, -4, 5, sx, PLUME_D if i % 2 else PLUME)
    for side, sx in (("right", -1), ("left", 1)):  # the hind wings: an arm, a hand, three rays
        X = mirror(sx)
        r = [0, -20 * sx, 0]
        piv = [5.4 * sx, 56, 12]
        v = m.bone("vane_" + side, hips, tuple(piv))
        v.cube([X(4, 14), 54.4, 10], [14, 3.4, 4.2], HIDE, rotation=r, pivot=piv)
        v.cube([X(17, 12), 54.9, 10.4], [12, 2.5, 3.2], FINE, rotation=r, pivot=piv)
        for i, (x0, w, d) in enumerate(((5, 12, 19), (17, 12, 16))):
            v.cube([X(x0, w), 55.6, 13], [w, 0.5, d], skin(i + 14, 3, (0, 1), i % 2), rotation=r, pivot=piv)
        for k in range(3):
            v.cube([X(6 + 7.6 * k, 9), 57.4 - 0.4 * k, 10.2], [9, 0.8, 3.8], PLUME if k % 2 else PLUME_D, rotation=r, pivot=piv)
        a = math.radians(20)
        hand = ((5.4 + 23.4 * math.cos(a)) * sx, 56, 12 + 23.4 * math.sin(a))
        vt = m.bone("vane_tip_" + side, v, hand)
        x, y, z = hand
        for yaw, segs, webs in ((24, ((12, 1.9), (11, 1.4), (8, 0.9)), ((0, 11, 9, 0), (11, 11, 7, 3), (22, 8, 4, 3))), (46, ((10, 1.5), (8, 1.0)), ((0, 9, 8, 2), (9, 8, 6, 4))), (74, ((9, 1.3), (6, 0.8)), ((0, 8, 6, 2), (8, 6, 4, 3)))):
            d = 0.0
            for l, t in segs:
                vt.cube([X(abs(x) + d, l + 0.4), y - t / 2, z - t / 2], [l + 0.4, t, t], FINE, rotation=[0, -yaw * sx, 0], pivot=[x, y, z])
                d += l
            for i, (x0, w, dd, sc) in enumerate(webs):
                vt.cube([X(abs(x) + x0, w), y - 0.25, z + 0.3], [w, 0.5, dd], skin(i + 16, sc, (0, 1), i % 2), rotation=[0, -yaw * sx, 0], pivot=[x, y, z])
    return hips


def tail(m, hips):
    parent = hips
    for i in range(8):
        py, pz = 54 - i, 30 + 10 * i
        t = m.bone("tail_%d" % (i + 1), parent, (0, py, pz))
        w = 9.2 - 0.92 * i
        t.cube([-w / 2, py - w * 0.46, pz - 1.0], [w, w * 0.9, 12], HIDE if i < 4 else FINE)
        t.cube([-w * 0.32, py - w * 0.55, pz - 0.4], [w * 0.64, 1.3, 11.4], BELLY, rotation=[3, 0, 0], pivot=[0, py - w * 0.5, pz])
        t.cube([-w * 0.28, py + w * 0.38, pz - 0.6], [w * 0.56, 1.0, 11], PLUME if i % 2 else PLUME_D, rotation=[4, 0, 0], pivot=[0, py + w * 0.4, pz + 8])
        for sx in (-1, 1):
            plume(t, (w * 0.44 * sx, py + 0.6, pz), 11 - 0.6 * i, 0.8, -3, 7, sx, PLUME_D if i % 2 else PLUME, h=w * 0.42)
        parent = t
    fin = m.bone("tail_fin", parent, (0, 46, 109))
    fin.cube([-1.5, 44.6, 107.6], [3.0, 2.8, 8], FINE)
    fin.cube([-2.2, 44.2, 112], [4.4, 3.6, 4], PLUME_D)
    for side, sx in (("right", -1), ("left", 1)):
        b = m.bone("fin_" + side, fin, (1.2 * sx, 46, 113))
        at, parent = (1.8 * sx, 46, 113), b
        for k, (l, w, yaw) in enumerate(((19, 6.0, 17), (19, 7.4, 11), (18, 6.0, 6), (17, 3.8, 2))):
            s = m.bone("streamer_%s_%d" % (side, k + 1), parent, at)
            end = ray(s, at, l, w, ribbon(5 + k, 3 if k == 3 else 0), -1, yaw, sx, h=0.5)
            ray(s, at, l * 0.98, 1.2 - 0.2 * k, BEAK, -1, yaw, sx, h=0.9 - 0.12 * k)  # its spine
            at = tuple(p + (q - p) * 0.96 for p, q in zip(at, end))
            parent = s


def build():
    m = Model(M, density=1.0, bounds=(28, 11, 4))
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


if __name__ == "__main__":
    write(build())
