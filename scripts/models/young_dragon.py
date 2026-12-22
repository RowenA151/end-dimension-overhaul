#!/usr/bin/env python3
"""The Eyas (young_dragon in the code): a Ragwing's young, still in its down. Falconers call a hawk taken from the nest an eyas.

It was the grown dragon's model with a bigger head. Now it is a nestling: a round belly on short thick legs, a big
blunt head with great eyes, two horn buds, an egg tooth still on its nose, round ears where its frills will be, a ruff
and tufts of pale down along its back, stub wings too small for it, and a short tail with a tuft.

Bones: the dragons' own; frill_* are its ears, fin_* the halves of its tail tuft, and it stands 14 px lower than the
grown ones (YoungDragon's flight drop follows its scale, so that shows as nothing). Clips: young_dragon_anims.py.

Usage (repo root): python3 scripts/models/young_dragon.py && python3 scripts/models/young_dragon_anims.py
"""
from detail_kit import flat
from dragon_rig import hide, horn, horny, mirror, ray, scutes, skin
from mobgen import Material, Model
from wild_dragon import seg_box

M = "young_dragon"
LOW = 14  # how much shorter its legs are than a grown dragon's

HIDE = hide((214, 204, 182), (240, 234, 214), 1, fleck=10)
BELLY = scutes((244, 238, 220), 2)
DOWN = hide((236, 230, 240), (226, 218, 232), 3, fleck=12)
DOWN_D = hide((204, 192, 216), (204, 192, 216), 4, fleck=14)
BUD = horny((150, 134, 160), (214, 204, 222), 5)
CLAW = horny((126, 112, 138), (196, 186, 204), 6)
WING = skin((196, 178, 208), (222, 208, 232), 7, scallop=2.5, vein=5)


def big_eye(face, x, y, w, h, rng):
    """A nestling's eye, set on the corner of the skull so it looks ahead and to the side: a round dark pupil on both
    faces, a light in its upper corner."""
    if face in ("up", "down"):
        return (70, 176, 164, 255)
    if y in range(1, h - 1) and x in range(1, w - 1) or (h > 4 and y in range(2, h - 2) and x == w - 1 - (w > 4)):
        return (240, 255, 250, 255) if y == 1 and x == 1 else (18, 26, 34, 255)
    return (214, 255, 246, 255) if y == 0 else (110, 236, 214, 255)


EYE = Material((110, 236, 214), var=0, edge=0, fn=big_eye, seed=8)
EGG = flat((250, 246, 230), var=3, edge=0.0, seed=9)
MOUTH = flat((126, 84, 122), seed=10)
TONGUE = flat((178, 126, 176), var=6, edge=0.15, seed=11)


def tuft(bone, x, y, z, s=1.0, mat=DOWN, yaw=0):
    """Three soft wedges of down leaning back."""
    for dx, a, k in ((-1.5, 34, 0.8), (0, 44, 1.0), (1.5, 30, 0.75)):
        ray(bone, (x + dx * s, y, z), 6.0 * s * k, 2.4 * s, mat, a, yaw + dx * 9)


def build():
    m = Model(M, density=1.0, bounds=(10, 6, 2))
    y = lambda v: v - LOW
    root = m.bone("root", None, (0, 0, 0))
    body = m.bone("body", root, (0, y(52), -4))
    body.cube([-9.5, y(42), -20], [19, 19, 30], HIDE)
    body.cube([-8, y(40), -18], [16, 3, 26], BELLY)  # a full belly
    for z in (-15, -7, 1):
        tuft(body, 0, y(60.5), z, 1.1)
    chest = m.bone("chest", body, (0, y(52), -20))
    chest.cube([-9, y(43), -33], [18, 18, 14], HIDE)
    chest.cube([-7.5, y(41.6), -33.4], [15, 14, 1.6], BELLY)
    # the ruff: down standing round the base of the neck
    for x, dy, yaw in ((-7, 55, -28), (-4, 60, -14), (0, 61.5, 0), (4, 60, 14), (7, 55, 28)):
        tuft(chest, x, y(dy), -31, 1.35, DOWN, yaw)
    for x, dy, yaw in ((-6, 57, -20), (0, 60, 0), (6, 57, 20)):
        tuft(chest, x, y(dy), -25, 1.2, DOWN_D, yaw)
    m.bone("heart_plate_left", chest, (9.5, y(49), -38.5))
    m.bone("heart_plate_right", chest, (-9.5, y(49), -38.5))

    piv = [(0, y(57), -31), (0, y(62), -37), (0, y(67), -42.5), (0, y(72), -47), (0, y(76.5), -50.5)]
    parent = chest
    for i in range(4):
        n = m.bone("neck_%d" % (i + 1), parent, piv[i])
        w = 11 - 0.7 * i
        seg_box(n, piv[i], piv[i + 1], (w, w, 4), HIDE)
        tuft(n, 0, piv[i][1] + 5.5, piv[i][2] + 1.5, 0.95 - 0.1 * i, DOWN_D if i % 2 else DOWN)
        parent = n

    head = m.bone("head", parent, (0, y(76.5), -50.5))
    hy = y(76.5)
    head.cube([-7.5, hy - 5, -65], [15, 14.5, 15.5], HIDE)
    head.cube([-6, hy + 8.8, -63.5], [12, 2, 12.5], HIDE)  # a domed skull
    head.cube([-3.6, hy - 4, -74], [7.2, 6, 10], HIDE)  # a short blunt snout
    head.cube([-2.6, hy + 1.6, -72.5], [5.2, 1.6, 8.5], HIDE)
    head.cube([-0.8, hy + 1.2, -74.8], [1.6, 2.2, 1.8], EGG)  # the egg tooth
    tuft(head, 0, hy + 10, -61.5, 1.1)
    tuft(head, 0, hy + 10, -56, 1.0, DOWN_D)
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        e = m.bone("eye_" + side, head, (6 * sx, hy + 3.2, -62.5))
        e.cube([X(3.9, 4.2), hy + 0.2, -65.6], [4.2, 6, 6], EYE)
        head.cube([X(1.4, 1), hy - 0.4, -74.4], [1, 1, 0.6], MOUTH)
        horn(head, (4.4 * sx, hy + 9.6, -56), [(3.4, 2.8, 48, 14), (2.6, 1.8, 60, 14)], BUD, sx)  # horn buds
        fr = m.bone("frill_" + side, head, (7.2 * sx, hy + 3, -53))
        fr.cube([X(6.8, 0.9), hy - 1.5, -53], [0.9, 8, 7], WING, rotation=[0, 44 * sx, 0], pivot=[7.2 * sx, hy + 3, -53])
        fr.cube([X(6.8, 1.0), hy + 2, -53], [1.0, 1.0, 7.4], BUD, rotation=[0, 44 * sx, 0], pivot=[7.2 * sx, hy + 3, -53])
    jaw = m.bone("jaw", head, (0, hy - 4, -64))
    jaw.cube([-3.2, hy - 6.8, -72.8], [6.4, 3, 12], HIDE)
    jaw.cube([-2.7, hy - 7.4, -71.6], [5.4, 1, 11], BELLY)
    jaw.cube([-2.7, hy - 4.1, -72.2], [5.4, 0.4, 9], MOUTH)
    t = m.bone("tongue", jaw, (0, hy - 3.8, -65))
    t.cube([-1.8, hy - 3.8, -71], [3.6, 0.7, 7], TONGUE)
    tt = m.bone("tongue_tip", t, (0, hy - 3.6, -71))
    tt.cube([-1.4, hy - 3.8, -74], [2.8, 0.6, 3.4], TONGUE)

    # ---- stub wings, too small for it yet
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        arm = m.bone("wing_arm_" + side, chest, (10 * sx, y(59), -26))
        arm.cube([X(10, 24), y(57), -28.5], [24, 4, 5], HIDE)
        arm.cube([X(10, 24), y(58.6), -24], [24, 0.8, 20], WING)
        ray(arm, (18 * sx, y(60.5), -27), 7, 3, DOWN, 18, 10, sx)
        ray(arm, (27 * sx, y(60.5), -27), 6, 2.6, DOWN_D, 18, 10, sx)
        fore = m.bone("wing_fore_" + side, arm, (34 * sx, y(59), -26))
        fore.cube([X(34, 26), y(57.3), -28], [26, 3.4, 4.4], HIDE)
        fore.cube([X(34, 13), y(58.6), -24], [13, 0.8, 19], WING)
        fore.cube([X(47, 13), y(58.6), -24], [13, 0.8, 15], WING)
        fore.cube([X(33.2, 1.6), y(60), -32], [1.6, 1.6, 4], CLAW, rotation=[20, 0, 0], pivot=[34 * sx, y(60), -28])
        tip = m.bone("wing_tip_" + side, fore, (60 * sx, y(59), -25))
        tip.cube([X(60, 17), y(57.8), -27], [17, 2.4, 3.4], HIDE)
        tip.cube([X(60, 14), y(58.6), -24], [14, 0.8, 9], WING)

    # ---- short thick legs, big feet
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        fu = m.bone("foreleg_upper_" + side, chest, (10.5 * sx, y(47), -24))
        fu.cube([X(6.5, 8), y(31), -28], [8, 17, 8.5], HIDE)
        fl = m.bone("foreleg_lower_" + side, fu, (10.5 * sx, 18, -22))
        fl.cube([X(7.2, 6.6), 3, -25], [6.6, 16, 6.6], HIDE)
        ff = m.bone("forefoot_" + side, fl, (10.5 * sx, 5, -22))
        ff.cube([X(6, 9), 0, -31], [9, 5, 12], HIDE)
        for dx in (6.2, 9.4, 12.6):
            ff.cube([X(dx, 2), 0, -33.4], [2, 2.2, 3.4], CLAW)
    hips = m.bone("hips", body, (0, y(52), 12))
    hips.cube([-10, y(42), 7], [20, 18, 18], HIDE)
    hips.cube([-8, y(40.6), 9], [16, 2, 14], BELLY)
    tuft(hips, 0, y(59.5), 9, 1.1, DOWN_D)
    tuft(hips, 0, y(59.5), 17, 1.0)
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        hu = m.bone("hindleg_upper_" + side, hips, (11.5 * sx, y(48), 16))
        hu.cube([X(6.8, 10), y(32), 9.5], [10, 18, 13], HIDE)
        hl = m.bone("hindleg_lower_" + side, hu, (11.5 * sx, 18, 20))
        hl.cube([X(8, 7), 3, 16.5], [7, 16, 7], HIDE)
        hf = m.bone("hindfoot_" + side, hl, (11.5 * sx, 5, 18))
        hf.cube([X(6.6, 10), 0, 9], [10, 5, 14], HIDE)
        for dx in (6.9, 10.6, 14.3):
            hf.cube([X(dx, 2.1), 0, 6.4], [2.1, 2.2, 3.4], CLAW)

    parent = hips
    for i in range(8):
        py, pz = y(53 - 0.8 * i), 24 + 6 * i
        t = m.bone("tail_%d" % (i + 1), parent, (0, py, pz))
        w = 13 - 1.2 * i
        t.cube([-w / 2, py - w / 2, pz - 0.5], [w, w, 7.2], HIDE)
        if i in (1, 3, 5):
            tuft(t, 0, py + w / 2 - 0.6, pz + 1, 0.85 - 0.06 * i, DOWN if i != 3 else DOWN_D)
        parent = t
    end = (0, y(46.6), 72)
    fin = m.bone("tail_fin", parent, end)
    fin.cube([-2.4, end[1] - 2.4, 71], [4.8, 4.8, 5], DOWN)
    for side, sx in (("right", -1), ("left", 1)):
        b = m.bone("fin_" + side, fin, (1 * sx, end[1], 73))
        for dy, a, yaw, l, mat in ((0, 0, 20, 10, DOWN), (1.6, 24, 12, 9, DOWN_D), (-1.6, -22, 14, 8.5, DOWN)):
            ray(b, (1 * sx, end[1] + dy, 73), l, 3, mat, a, yaw, sx)
    m.bone("shed_scale", body, (-17, y(54), -2))
    return m


if __name__ == "__main__":
    build().write()
