#!/usr/bin/env python3
"""The Ragwing (wild_dragon in the code): a dragon that hatched out past the Eyries and was never bound to a cluster.

Where the Eyrie Sovereign is vast, armoured and black, a Ragwing has lived rough: a lean sand-grey hide the colour of the
outer islands, blotched like lichen on End Stone and barred with dark across the back; ribs that show, a high humped
shoulder under a mane of long quills, a wolf's long narrow skull with teal eyes, ram's horns (the right one broken off
short), a beard of barbs, a torn cheek frill, long bony legs with hooked talons, wings worn through at the edges, and a tail
that splits into two barbed blades. It has no heart to show and no breastplates (it drops no Heart).

Same joints as the Sovereign (eyrie_sovereign.py), so its clips can start from the same moves; bones of its own: mane_1..5,
quills_n1..2, fin_left, fin_right, beard. Drawn at wildDragons.renderScale (0.6) in the game.

Usage (repo root): python3 scripts/models/ragwing.py && python3 scripts/models/ragwing_anims.py && python3 scripts/dragon-age-textures.py
"""
from detail_kit import eye, flat
from dragon_body import along, belly, blade, finger, forward_horny, horny, lit, mottled, plate, scales, toe, web, write
from dragon_rig import horn, mirror, ray
from eyrie_sovereign import FORE, HIND, NECK
from mobgen import Material, Model

M = "wild_dragon"
TEAL = (110, 236, 214)

HIDE = mottled(scales((196, 182, 146), (214, 200, 158), (244, 232, 190), 1, depth=30, sheen=(236, 226, 190)), (112, 90, 128), bands=11)  # pale: the End's light takes a third of it
FINE = mottled(scales((190, 176, 142), (208, 194, 156), (240, 228, 188), 2, cell=(4, 3), depth=24), (116, 94, 130))
SMALL = scales((150, 134, 118), (168, 152, 128), (208, 194, 160), 3, cell=(3, 3), depth=16)
DARK = flat((38, 29, 46), var=4, edge=0.0, seed=4)
SCUTE = plate((126, 106, 122), (206, 188, 168), 5)  # worn horny scutes over the joints
SCUTE_D = plate((94, 74, 104), (156, 134, 148), 6)
BELLY = belly((248, 238, 204), 8)
QUILL = horny((46, 35, 60), (150, 132, 148), 9, rings=6)
QUILL_TIP = horny((84, 68, 96), (222, 210, 204), 10, rings=6)
RAM = horny((96, 82, 88), (206, 190, 168), 11, rings=12)
BROKEN = Material((214, 200, 172), var=14, edge=0.3, seed=12)
CLAW = forward_horny((58, 46, 66), (176, 160, 160), 13)
FANG = Material((226, 218, 190), var=6, edge=0.0, seed=14)
MOUTH = flat((104, 48, 84), var=8, edge=0.1, seed=15)
TONGUE = flat((146, 82, 150), var=8, edge=0.2, seed=16)
WATTLE = scales((178, 142, 170), (194, 158, 180), (222, 190, 200), 17, cell=(4, 5), depth=16)
EYE = eye(TEAL, (214, 255, 246))
EYE.glow_fn = lambda f, x, y, w, h: None if f in ("east", "west") and w >= 3 and x == w // 2 else lit(TEAL, 0.8)


def skin(i, scallop, span=(0.0, 1.0), k=0):
    """Its membranes: violet, thin, torn at the edge and worn through."""
    a, b = ((112, 66, 156), (190, 132, 226)) if k == 0 else ((122, 72, 166), (204, 144, 236))
    return web(a, b, 40 + i * 3 + 11 * k, scallop=scallop, span=span, veins=5 + i % 2, tatter=9 if scallop else 0, edge_glow=0.0, holes=2 if span[1] == 1 else 0)


def torso(m, body):
    body.cube([-6.6, 45.5, -17], [13.2, 15.5, 16], HIDE)
    body.cube([-5.8, 47.5, -3], [11.6, 13.2, 13], HIDE)  # tucked up behind the ribs
    for i, z in enumerate((-15.5, -10.5, -5.5, -0.5, 4)):
        w = 10 - 0.7 * i
        body.cube([-w / 2, 43.8 + 0.75 * i, z], [w, 2.2, 6.0], BELLY, rotation=[-7, 0, 0], pivot=[0, 45, z + 6])
    for sx in (-1, 1):
        X = mirror(sx)
        for k in range(4):  # ribs under the skin
            z = -15.5 + 4.6 * k
            body.cube([X(6.2, 1.3), 47.5 + 0.7 * k, z], [1.3, 11.5 - 1.1 * k, 1.9], SCUTE_D if k % 2 else FINE, rotation=[-12, 0, 9 * sx], pivot=[6.4 * sx, 58, z])
        for k, (y, z) in enumerate(((58.6, -14), (58.2, -7), (57.6, 0))):  # along the backbone
            body.cube([X(2.4, 4.6), y, z], [4.6, 2.0, 7.4], SCUTE if k == 1 else SCUTE_D, rotation=[6, 0, -20 * sx], pivot=[2.4 * sx, y + 1, z + 7])
    blade(m, "spine_5", body, (0, 60.6, -13), 11, 54, (QUILL, QUILL_TIP), 1.9, 2.6)
    blade(m, "spine_6", body, (0.6, 60.2, -4), 7.5, 40, (QUILL, QUILL_TIP), 1.8, 2.6)  # one snapped short, long ago
    s = m.bone("shed_scale", body, (-7, 54, -2))
    s.cube([-8.4, 51, -5], [1.2, 6, 6], SCUTE, rotation=[0, -8, -8], pivot=[-7, 54, -5])


def breast(m, body):
    chest = m.bone("chest", body, (0, 52, -20))
    chest.cube([-8, 42.5, -35], [16, 19, 19], HIDE)
    chest.cube([-6, 39.5, -34], [12, 5, 16], HIDE, rotation=[-8, 0, 0], pivot=[0, 42, -17])
    chest.cube([-3, 36.6, -33.5], [6, 5, 14], BELLY, rotation=[-13, 0, 0], pivot=[0, 40, -18])  # a keel like a bird's
    for i, z in enumerate((-33.5, -28.8, -24.1, -19.4)):
        w = 7.6 + 0.6 * i
        chest.cube([-w / 2, 36.6 + 1.3 * i, z], [w, 2.0, 6.0], BELLY, rotation=[-15, 0, 0], pivot=[0, 38 + i, z + 6])
    # the hump
    chest.cube([-6.6, 59.5, -33], [13.2, 6, 17], HIDE)
    chest.cube([-4.8, 64, -31], [9.6, 3.4, 12], FINE)
    for side, sx in (("left", 1), ("right", -1)):
        X = mirror(sx)
        chest.cube([X(6.2, 5.6), 47, -33], [5.6, 15, 14], HIDE, rotation=[0, 0, -9 * sx], pivot=[8 * sx, 56, -26])
        chest.cube([X(9.6, 4.4), 54, -31], [4.4, 9, 10.5], FINE, rotation=[0, 0, -15 * sx], pivot=[11 * sx, 58, -26])
        r = m.bone("rib_" + side, chest, (7.6 * sx, 60, -24))
        for k, z in enumerate((-31.5, -27, -22.5, -18)):
            r.cube([X(8.0, 1.3), 43.2 + 0.9 * k, z], [1.3, 14.8 - 1.2 * k, 2.1], SCUTE_D if k % 2 else FINE, rotation=[-14, 6 * sx, 9 * sx], pivot=[8 * sx, 58, z])
        a = m.bone("pauldron_" + side, chest, (11 * sx, 62, -26))
        a.cube([X(8.4, 7), 61.2, -31.5], [7, 2.4, 6.6], SCUTE, rotation=[-6, 0, -20 * sx], pivot=[9 * sx, 62, -31])
        a.cube([X(8.4, 7.6), 60.8, -26.5], [7.6, 2.4, 7], SCUTE_D, rotation=[-3, 0, -20 * sx], pivot=[9 * sx, 62, -26])
        for z, l in ((-30, 9), (-25.5, 13), (-21, 10)):
            horn(a, (12.6 * sx, 61.6, z), [(l * 0.6, 2.0, 38, 40), (l * 0.55, 1.2, 52, 30)], QUILL_TIP, sx)
    # the mane: five rows, each fanned from side to side; they stand as it bristles
    for i, (y, z, l) in enumerate(((65.2, -33, 17), (67, -29.6, 23), (67.4, -26, 26), (66.8, -22.4, 22), (65, -18.6, 16))):
        b = m.bone("mane_%d" % (i + 1), chest, (0, y - 1, z))
        for k, (x, yaw, d) in enumerate(((0, 0, 1.0), (2.6, 13, 0.9), (4.9, 26, 0.72), (6.6, 40, 0.52))):
            for sx in ((1,) if k == 0 else (-1, 1)):
                ll = l * d * (1 + 0.09 * ((i * 3 + k * 5 + sx) % 3 - 1))  # no two alike
                q = ray(b, (x * sx, y - 0.5 * k, z + 0.5 * k), ll * 0.62, 1.7 - 0.15 * k, QUILL, 42 - 5 * k, yaw, sx)
                ray(b, tuple(u + (v - u) * 0.9 for u, v in zip((x * sx, y - 0.5 * k, z + 0.5 * k), q)), ll * 0.5, 1.05, QUILL_TIP, 30 - 5 * k, yaw + 5, sx)
    blade(m, "spine_4", chest, (0, 64.6, -20), 9, 44, (QUILL, QUILL_TIP), 1.7)
    blade(m, "spine_3", chest, (0, 64.4, -34.5), 10, 50, (QUILL, QUILL_TIP), 1.7)
    return chest


def neck(m, chest):
    parent = chest
    for i in range(4):
        a, b = NECK[i], NECK[i + 1]
        n = m.bone("neck_%d" % (i + 1), parent, a)
        w, h = (10.4, 9.0, 7.8, 7.2)[i], (12.4, 10.4, 9.0, 8.4)[i]
        along(n, a, b, (w - 2.4, h), HIDE, 4.5)
        along(n, (0, a[1] + 0.3, a[2]), (0, b[1] + 0.3, b[2]), (w, h - 4), HIDE, 3.6)
        t = h / 2 - 0.4
        for k in range(3):
            p, q = (tuple(c + (d - c) * f for c, d in zip(a, b)) for f in (k / 3, (k + 1) / 3))
            along(n, (0, p[1] - t - 0.5, p[2]), (0, q[1] - t + 0.1, q[2]), (w - 3.6, 1.9), BELLY, 1.4)
        mid = tuple((c + d) / 2 for c, d in zip(a, b))
        for sx in (-1, 1):  # sinews, and a worn scute at each joint
            ray(n, ((w / 2 - 0.3) * sx, mid[1] - 1.4, mid[2] - 5), 9.4, 1.0, FINE, -31, 4, sx, h=2.4)
            ray(n, (w * 0.4 * sx, mid[1] + h * 0.34, mid[2] - 3.4), 6.2, 1.4, SCUTE if i % 2 else SCUTE_D, -28, 14, sx, h=2.8)
        blade(m, "spine_n%d" % (i + 1), n, (0, mid[1] + h / 2, mid[2]), (12, 9, 10, 6.5)[i], 40, (QUILL, QUILL_TIP), 1.8 - 0.1 * i, 2.4 - 0.2 * i)
        if i < 2:  # the mane runs on up its neck
            qn = m.bone("quills_n%d" % (i + 1), n, (0, mid[1] + h * 0.3, mid[2]))
            for sx in (-1, 1):
                for k, (dz, l) in enumerate(((-3.4, 9.5), (0.4, 11.5), (4, 9))):
                    ray(qn, (w * 0.36 * sx, mid[1] + h * 0.36 + 0.75 * dz * -1, mid[2] + dz), l * (1 - 0.18 * i), 1.2, QUILL_TIP if k == 1 else QUILL, 22 + 7 * k, 26 + 5 * k, sx)
        if i == 2:  # loose skin under its jaw
            s = m.bone("throat", n, (0, 68, -57))
            along(s, (0, 65.4, -52), (0, 71.2, -64), (3.4, 5.2), WATTLE, 3)
            along(s, (0, 62.8, -54), (0, 67.2, -61.5), (1.8, 4.2), WATTLE, 1)
        parent = n
    return parent


def skull(m, parent):
    head = m.bone("head", parent, (0, 79, -71))
    head.cube([-4.6, 75.6, -84], [9.2, 9.8, 13.5], HIDE)
    head.cube([-3.6, 77, -72.5], [7.2, 7, 5], HIDE)
    head.cube([-3.7, 76.2, -95.5], [7.4, 7.0, 13], FINE, rotation=[-3, 0, 0], pivot=[0, 80, -84])
    head.cube([-3.0, 76.0, -106.5], [6.0, 5.6, 12.5], FINE)
    head.cube([-2.4, 76.0, -114.5], [4.8, 4.7, 9], FINE)
    head.cube([-1.7, 78.6, -116.6], [3.4, 2.4, 3.6], SCUTE_D, rotation=[20, 0, 0], pivot=[0, 80, -113.5])
    head.cube([-3.1, 75.5, -113.5], [6.2, 1.1, 29], MOUTH)
    for z, w, y, l in ((-114.6, 3.0, 80.2, 7), (-108.6, 3.8, 81.0, 8), (-102, 4.4, 81.6, 8.5), (-95, 5.2, 82.8, 9), (-87.5, 6.4, 84.8, 10)):
        head.cube([-w / 2, y, z], [w, 1.2, l], SCUTE if int(z) % 2 else SCUTE_D, rotation=[8, 0, 0], pivot=[0, y, z + l])
    for z, y, l in ((-109, 81.4, 3.4), (-103, 82.2, 5), (-96.4, 83.2, 4)):
        ray(head, (0, y, z), l, 1.1, QUILL_TIP, 38, 0, 1, h=1.8)
    face = m.bone("face", head, (0, 79, -71))
    for side, sx in (("left", 1), ("right", -1)):
        X = mirror(sx)
        head.cube([X(3.2, 2.6), 73.4, -83.5], [2.6, 8.6, 9.5], HIDE, rotation=[0, 6 * sx, 5 * sx], pivot=[4 * sx, 78, -84])
        head.cube([X(3.4, 1.7), 77.0, -95.5], [1.7, 2.8, 12], SCUTE_D, rotation=[0, 9 * sx, 0], pivot=[4 * sx, 78, -95])
        head.cube([X(0.9, 1.8), 78.6, -115.6], [1.8, 2.2, 3.4], FINE, rotation=[-15, -10 * sx, 0], pivot=[1.8 * sx, 79, -113])
        head.cube([X(1.4, 1.0), 79.2, -116.0], [1.0, 1.0, 1.2], DARK)
        head.cube([X(3.7, 1.0), 78.6, -90.4], [1.0, 4.4, 6.6], DARK)
        e = m.bone("eye_" + side, head, (4.3 * sx, 80.9, -87))
        e.cube([X(3.8, 1.6), 79.3, -89.8], [1.6, 3.3, 4.8], EYE, rotation=[0, 7 * sx, 0], pivot=[4.4 * sx, 81, -85])
        b = m.bone("brow_" + side, head, (4.2 * sx, 83.6, -83.5))
        b.cube([X(2.9, 3.0), 82.9, -91.2], [3.0, 1.8, 9.0], SCUTE, rotation=[13, 0, -9 * sx], pivot=[4.4 * sx, 83.4, -83.5])
        for z, l, p in ((-86.5, 6, 30), (-89.6, 4.2, 26)):
            ray(b, (5.0 * sx, 83.8, z), l, 1.3, QUILL_TIP, p, 32, sx)
        l = m.bone("lip_" + side, head, (3.6 * sx, 77, -86))
        l.cube([X(3.0, 1.2), 75.2, -97.5], [1.2, 2.2, 12.5], SCUTE_D, rotation=[0, 4 * sx, 0], pivot=[3.6 * sx, 76, -86])
        l.cube([X(2.5, 1.1), 75.4, -107.5], [1.1, 1.9, 11], SCUTE_D, rotation=[0, 3 * sx, 0], pivot=[3.2 * sx, 76, -97])
        l.cube([X(1.8, 1.1), 75.5, -114.6], [1.1, 1.7, 8], SCUTE_D, rotation=[0, 3 * sx, 0], pivot=[2.6 * sx, 76, -107])
        for z, x, h, w in ((-113.8, 1.5, 2.4, 0.8), (-111.2, 1.8, 5.2, 1.2), (-108.2, 2.1, 2.0, 0.8), (-105.4, 2.3, 3.4, 1.0), (-102.2, 2.5, 1.8, 0.8),
                           (-99.4, 2.7, 3.0, 1.0), (-96.4, 2.9, 1.8, 0.8), (-93.6, 3.0, 2.4, 0.9)):
            if sx > 0 or z not in (-105.4, -99.4):  # it has lost a few
                head.cube([X(x, w), 75.8 - h, z], [w, h, w * 1.1], FANG, rotation=[-10, 0, 0], pivot=[x * sx, 75.8, z])
        f = m.bone("frill_" + side, head, (5.0 * sx, 79, -75))
        torn = sx < 0
        for k, (dy, pitch, l_) in enumerate(((4.6, 34, 13), (2.4, 16, 17), (-0.2, -2, 18), (-2.8, -20, 14), (-4.8, -38, 9))):
            if torn and k == 1:
                l_ = 9
            ray(f, (4.9 * sx, 79 + dy, -76), l_, 1.2, QUILL, pitch, 26, sx)
            if k < 4 and not (torn and k in (0, 1)):
                ray(f, (4.6 * sx, 79 + dy - 1.4, -75), l_ * 0.78, 0.5, skin(k, 3, (0, 1), 1), pitch - 9, 26, sx, h=5.0)
        for y, z, p, l_ in ((74.4, -79.5, -22, 8), (75.2, -85, -14, 6), (73.2, -83, -34, 5)):
            ray(face, (5.4 * sx, y, z), l_, 1.3, QUILL_TIP, p, 30, sx)
    crown = m.bone("crown", head, (0, 84, -76))
    # ram's horns: up, out over the frill, down behind the jaw and forward again; the right one ends in a break
    curl = [(7, 5.0, 30, 46), (7, 4.7, 0, 42), (7, 4.4, -34, 34), (7, 4.0, -68, 20), (6.5, 3.6, -102, 4), (6, 3.1, -136, -12), (5.5, 2.6, -168, -22), (5, 2.0, -200, -28), (4.5, 1.4, -228, -30)]
    horn(crown, (3.0 * 1, 84.6, -80), curl, RAM, 1)
    end = horn(crown, (-3.0, 84.6, -80), curl[:4], RAM, -1)
    ray(crown, end, 1.4, 3.4, BROKEN, -78, 16, -1)
    ray(crown, (end[0] - 0.6, end[1], end[2] + 0.6), 3.0, 1.3, BROKEN, -70, 22, -1)
    for sx in (-1, 1):
        X = mirror(sx)
        crown.cube([X(1.4, 4.6), 83, -82], [4.6, 3.6, 6], SCUTE, rotation=[12, 0, -14 * sx], pivot=[3.6 * sx, 84.4, -78])
        for x, z, l, p, yaw in ((1.4, -76, 12, 44, 8), (3.4, -74, 14, 30, 18), (4.6, -72.5, 11, 12, 28)):  # the mane begins between them
            ray(crown, (x * sx, 85.4 - x * 0.5, z), l, 1.3, QUILL_TIP if x > 3 else QUILL, p, yaw, sx)
    ray(crown, (0, 85.6, -79), 9, 1.6, QUILL, 52, 0, 1)
    jaw = m.bone("jaw", head, (0, 74, -85))
    jaw.cube([-3.9, 71, -91], [7.8, 4.0, 10], HIDE)
    jaw.cube([-3.1, 71.5, -102], [6.2, 3.1, 12], FINE)
    jaw.cube([-2.4, 72, -112.5], [4.8, 2.5, 11.5], FINE)
    jaw.cube([-2.6, 74.1, -111], [5.2, 0.6, 27], MOUTH)
    for z, w in ((-106.5, 3.6), (-99.5, 4.6), (-92.5, 5.6)):
        jaw.cube([-w / 2, 70.5, z], [w, 1.5, 7.6], BELLY, rotation=[-5, 0, 0], pivot=[0, 72, z + 7])
    for sx in (-1, 1):
        X = mirror(sx)
        jaw.cube([X(2.3, 1.1), 72.8, -103], [1.1, 2.0, 16], SCUTE_D, rotation=[0, 4 * sx, 0], pivot=[3.4 * sx, 73, -87])
        for z, x, h, w in ((-112.2, 1.0, 3.6, 1.0), (-109.6, 1.4, 2.0, 0.8), (-106.8, 1.6, 3.0, 0.9), (-103.8, 1.8, 1.8, 0.8), (-100.8, 2.0, 2.6, 0.9), (-97.6, 2.2, 1.6, 0.8)):
            jaw.cube([X(x, w), 74.3, z], [w, h, w * 1.1], FANG, rotation=[8, 0, 0], pivot=[x * sx, 74.3, z])
    beard = m.bone("chin", jaw, (0, 71, -106))
    for z, l, x in ((-111, 6, 0), (-107.5, 9, 0.9), (-107, 8, -0.9), (-103, 10, 0), (-99, 7, 1.2), (-98.6, 8, -1.2), (-94.5, 6, 0)):
        ray(beard, (x, 71.4, z), l, 1.0, QUILL_TIP if x else QUILL, -50, 0, 1)
    t = m.bone("tongue", jaw, (0, 74.8, -88))
    t.cube([-1.4, 74.7, -100], [2.8, 0.9, 13], TONGUE)
    t2 = m.bone("tongue_tip", t, (0, 74.9, -100))
    t2.cube([-1.0, 74.7, -107], [2.0, 0.7, 7.6], TONGUE)
    for sx in (-1, 1):
        t2.cube([0.05 if sx > 0 else -0.95, 74.75, -110.4], [0.9, 0.5, 4], TONGUE, rotation=[0, -14 * sx, 0], pivot=[0.5 * sx, 75, -107])


def wings(m, chest):
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        arm = m.bone("wing_arm_" + side, chest, (14 * sx, 62, -26))
        arm.cube([X(9, 17), 58.4, -30], [17, 7.2, 8], HIDE)
        arm.cube([X(24, 15), 59.6, -28.8], [15, 5.0, 6], FINE)
        arm.cube([X(37, 15), 60.2, -28.2], [15, 3.9, 4.8], FINE)
        for k, x0 in enumerate((14, 26, 38)):
            arm.cube([X(x0, 9), 63.6 - 0.7 * k, -30 + 0.6 * k], [9, 1.3, 4.6 - 0.5 * k], SCUTE_D if k % 2 else SCUTE, rotation=[0, 0, -5 * sx], pivot=[(x0 + 8) * sx, 64, -28])
        for x0, l in ((19, 7), (28, 9), (37, 6)):  # quills along the arm too
            ray(arm, (x0 * sx, 64, -26), l, 1.2, QUILL_TIP, 34, 22, sx)
        wa = m.bone("web_arm_" + side, arm, (32 * sx, 61.6, -23))
        wt = m.bone("web_arm_tip_" + side, wa, (32 * sx, 61.6, -1))
        for i, (xx, ww, back) in enumerate(((10, 14, 31), (24, 14, 27), (38, 14, 25))):
            wa.cube([X(xx, ww), 61.3, -23.5], [ww, 0.5, 22.8], skin(i, 0, (0, 0.45), i % 2))
            wt.cube([X(xx, ww), 61.3, -0.8], [ww, 0.5, back], skin(i, 9, (0.45, 1), i % 2))
        for xx in (24, 38):
            wa.cube([X(xx - 0.5, 1.0), 61.0, -23.5], [1.0, 1.1, 22.8], SMALL)
            wt.cube([X(xx - 0.4, 0.8), 61.1, -0.8], [0.8, 0.9, 27], SMALL)
        fore = m.bone("wing_fore_" + side, arm, (52 * sx, 62, -26))
        fore.cube([X(48.8, 6.4), 58.8, -29.4], [6.4, 6.4, 7], SCUTE_D)
        horn(fore, (52 * sx, 62, -24), [(7, 2.2, 20, 30), (6, 1.3, 34, 20)], QUILL_TIP, sx)
        fore.cube([X(54, 22), 60.0, -28.2], [22, 4.0, 5.0], FINE)
        fore.cube([X(75, 24), 60.5, -27.6], [24, 3.2, 4.0], FINE)
        for k, x0 in enumerate((60, 74, 87)):
            fore.cube([X(x0, 9), 63.5 - 0.3 * k, -28.6 + 0.4 * k], [9, 1.1, 3.6 - 0.3 * k], SCUTE if k % 2 else SCUTE_D, rotation=[0, 0, -4 * sx], pivot=[(x0 + 9) * sx, 64, -28])
        wf = m.bone("web_fore_" + side, fore, (75 * sx, 61.6, -23))
        wft = m.bone("web_fore_tip_" + side, wf, (75 * sx, 61.6, -1))
        for i, (xx, ww, back) in enumerate(((52, 16, 24), (68, 16, 20), (84, 17, 22))):
            wf.cube([X(xx, ww), 61.25, -23.5], [ww, 0.5, 22.8], skin(i + 3, 0, (0, 0.45), (i + 1) % 2))
            wft.cube([X(xx, ww), 61.25, -0.8], [ww, 0.5, back], skin(i + 3, 9, (0.45, 1), (i + 1) % 2))
        for xx in (52, 68, 84):
            wf.cube([X(xx - 0.5, 1.0), 61.0, -23.5], [1.0, 1.1, 22.8], SMALL)
            wft.cube([X(xx - 0.4, 0.8), 61.05, -0.8], [0.8, 0.9, 19], SMALL)
        fore.cube([X(96.6, 6.6), 59.4, -28], [6.6, 5.4, 6.4], SCUTE)
        th = m.bone("thumb_" + side, fore, (99 * sx, 62, -28))
        th.cube([X(97.8, 2.4), 60.9, -34.5], [2.4, 2.4, 7.4], FINE, rotation=[-14, -14 * sx, 0], pivot=[99 * sx, 62, -28])
        th.cube([X(98.4, 1.9), 61.2, -42], [1.9, 2.1, 8.6], CLAW, rotation=[-4, -24 * sx, 0], pivot=[99 * sx, 63, -33])
        th.cube([X(100.8, 1.2), 60.0, -47.4], [1.2, 1.3, 6.4], CLAW, rotation=[28, -30 * sx, 0], pivot=[101 * sx, 61.6, -41])
        wrist = (100 * sx, 62, -25)
        for i, (name, yaw, k) in enumerate((("wing_tip_", 5, 1.02), ("finger_2_", 32, 1.04), ("finger_3_", 59, 0.92), ("finger_4_", 86, 0.84))):
            segs = tuple((l * k, t * (1 - 0.07 * i)) for l, t in ((19, 3.0), (17, 2.4), (15, 1.8), (10, 1.1)))
            deep = (8, 15, 21, 14) if i < 3 else (5, 6, 6, 4)
            webs = tuple((x0 * k, w * k, d, sc) for (x0, w, sc), d in zip(((1, 13, 0), (14, 14, 3), (28, 14, 7), (42, 10, 11)), deep))
            finger(m, name + side, fore, wrist, yaw, sx, segs, webs, (FINE, SCUTE, lambda j, sc, i=i: skin(j + 5 * i, sc, (0, 1), i % 2)), lift=-0.3 * i)


def legs(m, chest, hips):
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)

        def at(p, dy=0.0, dz=0.0):
            return (p[0] * sx, p[1] + dy, p[2] + dz)

        def part(bone, p, q, u, v, size, mat, dz=0.0, extra=1.5):
            a, b = (tuple(i + (j - i) * f for i, j in zip(at(p), at(q))) for f in (u, v))
            along(bone, (a[0], a[1], a[2] + dz), (b[0], b[1], b[2] + dz), size, mat, extra)

        def on(p, q, u):
            return tuple(i + (j - i) * u for i, j in zip(at(p), at(q)))

        s, e, w = FORE
        fu = m.bone("foreleg_upper_" + side, chest, at(s))
        part(fu, s, e, -0.25, 0.45, (8, 12), HIDE)
        part(fu, s, e, 0.2, 0.75, (6.8, 8.8), HIDE)
        part(fu, s, e, 0.6, 1.06, (5.6, 6.4), FINE)
        for k, u in enumerate((-0.12, 0.24)):
            c = on(s, e, u)
            ray(fu, (c[0] + (3.8 - 0.5 * k) * sx, c[1] + 2, c[2]), 7.6, 1.3, SCUTE_D if k else SCUTE, -62, 6, sx, h=8.5 - 1.6 * k)
        for l, p, yaw in ((10, 20, 4), (8, 36, 12), (7, 4, -6)):  # quills at the elbow
            ray(fu, at(e, 1, 2), l, 1.3, QUILL_TIP, p, yaw, sx)
        fl = m.bone("foreleg_lower_" + side, fu, at(e))
        part(fl, e, w, -0.1, 0.4, (5.8, 6.8), HIDE)
        part(fl, e, w, 0.3, 1.05, (4.4, 4.6), FINE)
        part(fl, e, w, 0.05, 0.95, (1.4, 1.6), SMALL, dz=3.2)  # the tendon down the back
        for k, u in enumerate((0.1, 0.45)):
            part(fl, e, w, u, u + 0.28, (5.0 - 0.6 * k, 1.5), SCUTE if k == 0 else SCUTE_D, dz=-3.2 + 0.6 * k)
        ff = m.bone("forefoot_" + side, fl, at(w))
        ff.cube([X(10.6, 6.8), 1.6, -28.2], [6.8, 4.8, 8.4], HIDE)
        ff.cube([X(11.2, 5.6), 5.6, -27.4], [5.6, 1.3, 5], SCUTE_D, rotation=[9, 0, 0], pivot=[14 * sx, 6, -23])
        for k, (dx, yaw) in enumerate(((11.2, -20), (14.0, 1), (16.8, 22))):
            toe(m, "toe_fore_%s_%d" % (side, k + 1), ff, (dx * sx, 2.4, -27.4), yaw, sx, SMALL, CLAW, 2.5, 8.6)
        horn(ff, (11.6 * sx, 4.2, -21), [(4, 1.7, -6, -24), (3.4, 1.0, -34, -24)], QUILL, sx)

        h, n, k_, a_ = HIND
        hu = m.bone("hindleg_upper_" + side, hips, at(h))
        part(hu, h, n, -0.28, 0.5, (9.6, 16.5), HIDE, dz=1.5)
        part(hu, h, n, 0.25, 0.8, (8.2, 11), HIDE)
        part(hu, h, n, 0.7, 1.1, (6.2, 7.4), FINE)
        for k, u in enumerate((-0.12, 0.26)):
            c = on(h, n, u)
            ray(hu, (c[0] + (4.6 - 0.5 * k) * sx, c[1] + 3, c[2] - 1), 8.6, 1.3, SCUTE_D if k else SCUTE, -64, 6, sx, h=11 - 2.2 * k)
        part(hu, h, n, 0.84, 1.12, (4.8, 2.8), SCUTE, dz=-3.4)
        hl = m.bone("hindleg_lower_" + side, hu, at(n))
        part(hl, n, k_, -0.08, 0.5, (6.4, 7.8), HIDE)
        part(hl, n, k_, 0.4, 1.05, (4.8, 4.8), FINE)
        for l, p, yaw in ((9, 34, 4), (7, 50, 10), (6.5, 16, -4)):
            ray(hl, at(k_, 0.6, 1), l, 1.3, QUILL_TIP, p, yaw, sx)
        ho = m.bone("hindleg_hock_" + side, hl, at(k_))
        part(ho, k_, a_, -0.1, 1.1, (4.3, 4.2), FINE)
        part(ho, k_, a_, 0.1, 0.8, (4.6, 1.5), SCUTE_D, dz=-2.6)
        hf = m.bone("hindfoot_" + side, ho, at(a_))
        hf.cube([X(9.2, 7.6), 1.6, 12.6], [7.6, 4.8, 9], HIDE)
        hf.cube([X(9.8, 6.4), 5.6, 13], [6.4, 1.3, 5.6], SCUTE_D, rotation=[9, 0, 0], pivot=[13 * sx, 6, 19])
        for k, (dx, yaw) in enumerate(((10.0, -18), (13.0, 1), (16.0, 20))):
            toe(m, "toe_hind_%s_%d" % (side, k + 1), hf, (dx * sx, 2.5, 13.4), yaw, sx, SMALL, CLAW, 2.7, 9.0)
        horn(hf, (13 * sx, 4.0, 20.6), [(4, 1.9, -8, 0), (3.6, 1.1, -36, 0)], QUILL, sx)


def rump(m, body):
    hips = m.bone("hips", body, (0, 52, 12))
    hips.cube([-7.4, 45, 8], [14.8, 15.6, 16], HIDE)
    hips.cube([-6, 47, 22], [12, 12.4, 9], HIDE)
    for i, z in enumerate((9, 15)):
        hips.cube([-4, 44 + 0.8 * i, z], [8, 2.0, 7], BELLY, rotation=[-6, 0, 0], pivot=[0, 46, z + 7])
    for sx in (-1, 1):
        X = mirror(sx)
        hips.cube([X(3.0, 4.6), 58, 9], [4.6, 3, 9], SCUTE, rotation=[5, 6 * sx, -24 * sx], pivot=[3 * sx, 60, 12])  # the hip bones stand out
        hips.cube([X(6.2, 1.5), 52.5, 15], [1.5, 5.6, 8], SCUTE_D, rotation=[0, 9 * sx, -10 * sx], pivot=[7 * sx, 56, 15])
    blade(m, "spine_7", hips, (0, 60.4, 11), 9.5, 48, (QUILL, QUILL_TIP), 1.9, 2.8)
    blade(m, "spine_8", hips, (0, 59.4, 21), 8, 42, (QUILL, QUILL_TIP), 1.8, 2.4)
    return hips


def tail(m, hips):
    parent = hips
    for i in range(8):
        py, pz = 54 - i, 30 + 10 * i
        t = m.bone("tail_%d" % (i + 1), parent, (0, py, pz))
        w = 11.0 - 1.08 * i
        t.cube([-w / 2, py - w * 0.46, pz - 1.0], [w, w * 0.9, 12], HIDE if i < 4 else FINE)
        t.cube([-w * 0.32, py - w * 0.56, pz - 0.4], [w * 0.64, 1.5, 11.4], BELLY, rotation=[3, 0, 0], pivot=[0, py - w * 0.5, pz])
        t.cube([-w * 0.3, py + w * 0.36, pz - 0.4], [w * 0.6, w * 0.18, 8.5], SCUTE if i % 2 else SCUTE_D, rotation=[5, 0, 0], pivot=[0, py + w * 0.4, pz])
        if i > 3:
            for sx in (-1, 1):
                ray(t, (w * 0.42 * sx, py - 0.3, pz + 4), 6.5 - 0.4 * i, 1.2, QUILL_TIP, 8, 38, sx)
        blade(m, "spine_t%d" % (i + 1), t, (0, py + w * 0.46, pz + 4), (9, 6.5, 8, 5, 7, 4.5, 5.5, 4)[i], 42, (QUILL, QUILL_TIP), 1.7 - 0.1 * i)
        parent = t
    fin = m.bone("tail_fin", parent, (0, 46, 109))
    fin.cube([-1.6, 44.4, 107.6], [3.2, 3.2, 7], FINE)
    fin.cube([-2.4, 43.8, 111], [4.8, 4.4, 4], SCUTE_D)
    for side, sx in (("right", -1), ("left", 1)):  # two barbed blades that open and shut
        b = m.bone("fin_" + side, fin, (1.4 * sx, 46, 113))
        end = horn(b, (1.4 * sx, 46, 113), [(9, 2.2, 4, 26), (9, 1.8, 2, 20), (8, 1.4, -2, 12), (7, 0.9, -8, 4)], QUILL, sx)
        for z, l in ((117, 7), (123.5, 8), (130, 6)):
            x = (1.4 + (z - 113) * 0.42) * sx
            ray(b, (x, 46.3, z), l, 1.1, QUILL_TIP, 0, 56, sx)
        ray(b, (1.2 * sx, 45.8, 113.5), 15, 6.4, skin(7, 5, (0, 1), 1), 2, 9, sx, h=0.5)
    ray(fin, (0, 46, 114), 9, 1.6, QUILL_TIP, 6, 0, 1)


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


if __name__ == "__main__":
    write(build())
