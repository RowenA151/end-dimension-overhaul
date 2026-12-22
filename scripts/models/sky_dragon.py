#!/usr/bin/env python3
"""The Veilwing (sky_dragon in the code): the grown dragon of the sky biomes. It shares the dragons' rig and nothing else.

A thing made for staying up: a slight keel-chested body between very long, narrow wings, a second small pair of wings at
the hips, a long thin neck, a beaked head carrying one tall swept crest, two trailing barbels, and a swallow tail of two
long streamers. No horns, no frills, no spines. Storm-blue above, moon-pale below, its wings darkening to night at the
root and lit teal toward the trailing edge, so from under it, it nearly vanishes until it banks.

Bones: the dragons' own (scripts/models/dragon_rig.py); frill_* are its barbels, fin_* and streamer_* its streamers, and vane_left,
vane_right (children of hips) its hind wings. Clips: sky_dragon_anims.py, run after this.

Usage (repo root): python3 scripts/models/sky_dragon.py && python3 scripts/models/sky_dragon_anims.py
"""
from detail_kit import eye, flat
from dragon_rig import hide, horn, horny, mirror, ray, scutes, skin
from mobgen import Model
from wild_dragon import seg_box

M = "sky_dragon"

HIDE = hide((92, 116, 158), (206, 222, 234), 1, band=9, band_dark=22)
DARK = flat((48, 62, 94), var=6, seed=2)
PALE = scutes((214, 228, 238), 3)
BEAK = horny((70, 84, 112), (176, 190, 206), 4)
CLAW = horny((58, 68, 88), (168, 182, 196), 5)
WING = skin((34, 48, 86), (70, 164, 180), 6)
WING_T = skin((38, 58, 96), (88, 190, 200), 7, scallop=2.2)
CREST = skin((44, 66, 108), (96, 200, 208), 8, vein=4)
STREAM = skin((56, 92, 134), (120, 214, 218), 9, vein=5)
EYE = eye((110, 236, 214), (220, 255, 248), slit=(14, 24, 34), seed=10)
MOUTH = flat((44, 30, 62), seed=11)
TONGUE = flat((112, 82, 150), var=6, edge=0.15, seed=12)


def build():
    m = Model(M, density=1.0, bounds=(26, 9, 4))
    root = m.bone("root", None, (0, 0, 0))
    body = m.bone("body", root, (0, 52, -4))
    body.cube([-5.5, 46, -20], [11, 13, 29], HIDE)
    body.cube([-4.5, 45.3, -20], [9, 1, 29], PALE)
    body.cube([-1, 58.6, -19], [2, 1.6, 27], DARK)  # one low keel line where the others wear spines

    chest = m.bone("chest", body, (0, 52, -20))
    chest.cube([-7.5, 43, -35], [15, 18, 17], HIDE)
    chest.cube([-6, 41.6, -35.5], [12, 2, 17], PALE)
    chest.cube([-2.5, 38.6, -36], [5, 4, 15], PALE, rotation=[-10, 0, 0], pivot=[0, 42, -36])  # the breast keel
    chest.cube([-1, 60.6, -34], [2, 2, 15], DARK)
    for sx in (-1, 1):
        X = mirror(sx)
        chest.cube([X(6.5, 5), 53, -32], [5, 9, 12], HIDE)  # the flight shoulders
    m.bone("heart_plate_left", chest, (9.5, 49, -38.5))  # empty: the clips it shares name them
    m.bone("heart_plate_right", chest, (-9.5, 49, -38.5))

    piv = [(0, 57, -33), (0, 65, -45), (0, 72, -57), (0, 77.5, -70), (0, 81, -83)]
    widths = [8.4, 7.0, 6.0, 5.2]
    parent = chest
    for i in range(4):
        n = m.bone("neck_%d" % (i + 1), parent, piv[i])
        w = widths[i]
        seg_box(n, piv[i], piv[i + 1], (w, w + 0.6, 3.5), HIDE)
        seg_box(n, (0, piv[i][1] - w / 2, piv[i][2]), (0, piv[i + 1][1] - w / 2, piv[i + 1][2]), (w - 2, 1, 2), PALE)
        seg_box(n, (0, piv[i][1] + w / 2 + 0.6, piv[i][2]), (0, piv[i + 1][1] + w / 2 + 0.6, piv[i + 1][2]), (1.6, 1.4, 1), DARK)
        parent = n

    head = m.bone("head", parent, (0, 81, -83))
    head.cube([-4, 76.5, -96], [8, 9.5, 13.5], HIDE)
    head.cube([-2.7, 77.4, -110], [5.4, 6, 14.5], HIDE)
    head.cube([-1.8, 77.8, -121], [3.6, 4, 12], BEAK)  # a long beak
    head.cube([-1.2, 76, -122.6], [2.4, 4.4, 2.4], BEAK, rotation=[16, 0, 0], pivot=[0, 80, -121])  # hooked at the end
    head.cube([-3.4, 83.2, -108], [6.8, 1.6, 12], DARK, rotation=[-7, 0, 0], pivot=[0, 84, -96])  # brow line
    # the crest: a spar sweeping up and back from the brow with a sail under it
    spar = horn(head, (0, 84.6, -104), [(17, 2.6, 26, 0), (17, 2.2, 34, 0), (13, 1.6, 26, 0)], BEAK)
    head.cube([-0.5, 77.5, -100], [1, 11, 17], CREST, rotation=[29, 0, 0], pivot=[0, 85, -103])
    head.cube([-0.45, 82, -88], [0.9, 10, 16], CREST, rotation=[31, 0, 0], pivot=[0, 92, -90])
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        e = m.bone("eye_" + side, head, (4.2 * sx, 82, -92))
        e.cube([X(3.9, 0.7), 80.6, -94.6], [0.7, 2.7, 5], EYE)
        head.cube([X(1.5, 0.6), 79.6, -119], [0.6, 0.8, 3], MOUTH)  # nostril slit
        fr = m.bone("frill_" + side, head, (3.4 * sx, 78, -97))  # a barbel from the corner of the mouth
        horn(fr, (3.4 * sx, 78, -97), [(13, 1.2, -14, 16), (13, 0.9, -8, 8), (12, 0.6, -2, 4)], STREAM, sx)
    jaw = m.bone("jaw", head, (0, 77, -96))
    jaw.cube([-2.3, 74.6, -110], [4.6, 2.8, 15], HIDE)
    jaw.cube([-1.4, 75.6, -119.5], [2.8, 1.8, 10], BEAK)
    jaw.cube([-1.8, 77.2, -110], [3.6, 0.4, 13], MOUTH)
    t = m.bone("tongue", jaw, (0, 77.4, -98))
    t.cube([-1, 77.4, -107], [2, 0.6, 9], TONGUE)
    tt = m.bone("tongue_tip", t, (0, 77.6, -107))
    tt.cube([-0.7, 77.4, -113], [1.4, 0.5, 6], TONGUE)

    # ---- wings: near twice as long as they are on the others, and half as deep
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        arm = m.bone("wing_arm_" + side, chest, (11 * sx, 60, -26))
        arm.cube([X(11, 47), 58, -28.5], [47, 4, 5], HIDE)
        arm.cube([X(11, 24), 59.6, -24], [24, 0.8, 25], WING)
        arm.cube([X(35, 23), 59.6, -24], [23, 0.8, 21], WING_T)
        arm.cube([X(34.5, 1), 60.3, -23.5], [1, 0.4, 23], DARK)
        fore = m.bone("wing_fore_" + side, arm, (58 * sx, 60, -26))
        fore.cube([X(58, 62), 58.4, -28], [62, 3.2, 4.2], HIDE)
        fore.cube([X(55.5, 5), 57.4, -29], [5, 5.4, 6], DARK)
        fore.cube([X(56.8, 1.6), 60.6, -34], [1.6, 1.6, 6], CLAW, rotation=[20, 0, 0], pivot=[57.6 * sx, 61, -29])
        for x0, w, d in ((58, 21, 20), (79, 21, 18), (100, 20, 16)):
            fore.cube([X(x0, w), 59.6, -23.8], [w, 0.8, d], WING_T)
            fore.cube([X(x0 + w - 1, 1), 60.3, -23.3], [1, 0.4, d - 1], DARK)
        tip = m.bone("wing_tip_" + side, fore, (120 * sx, 60, -25))
        tip.cube([X(120, 50), 58.8, -27.2], [50, 2.4, 3.4], HIDE)
        tip.cube([X(170, 24), 59.1, -26.8], [24, 1.6, 2.4], BEAK)
        for x0, w, d in ((120, 19, 14), (139, 18, 11), (157, 17, 8), (174, 14, 4.5)):
            tip.cube([X(x0, w), 59.6, -23.8], [w, 0.8, d], WING_T)
            tip.cube([X(x0 + w - 1, 1), 60.2, -23.3], [1, 0.4, d - 1], DARK)

    # ---- legs: slight, meant for gripping a crag, not for walking
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        fu = m.bone("foreleg_upper_" + side, chest, (10 * sx, 46, -26))
        fu.cube([X(7.6, 4.8), 26, -28.6], [4.8, 21, 5.4], HIDE)
        fl = m.bone("foreleg_lower_" + side, fu, (10 * sx, 26, -24))
        fl.cube([X(8.4, 3.2), 5, -25.6], [3.2, 22, 3.4], DARK)
        ff = m.bone("forefoot_" + side, fl, (10 * sx, 6, -24))
        ff.cube([X(7.6, 4.8), 1, -29], [4.8, 3.4, 7], DARK)
        for dx in (7.2, 9.3, 11.4):
            ff.cube([X(dx, 1.3), 0, -36], [1.3, 2, 7.5], CLAW, rotation=[8, 0, 0], pivot=[(dx + 0.6) * sx, 2, -29])

    hips = m.bone("hips", body, (0, 52, 12))
    hips.cube([-5, 46, 8], [10, 12, 18], HIDE)
    hips.cube([-4, 45.3, 9], [8, 1, 16], PALE)
    for side, sx in (("right", -1), ("left", 1)):
        X = mirror(sx)
        v = m.bone("vane_" + side, hips, (5 * sx, 56, 12))  # the hind wing
        v.cube([X(5, 34), 55, 10.6], [34, 2, 2.8], HIDE, rotation=[0, -22 * sx, 0], pivot=[5 * sx, 56, 12])
        for x0, w, d in ((5, 14, 17), (19, 11, 12), (30, 9, 6)):
            v.cube([X(x0, w), 55.6, 13], [w, 0.7, d], WING_T, rotation=[0, -22 * sx, 0], pivot=[5 * sx, 56, 12])
        hu = m.bone("hindleg_upper_" + side, hips, (9 * sx, 48, 18))
        hu.cube([X(6.4, 5.6), 29, 14], [5.6, 20, 8], HIDE)
        hl = m.bone("hindleg_lower_" + side, hu, (9 * sx, 28, 24))
        hl.cube([X(7.4, 3.4), 6, 21.6], [3.4, 23, 4], DARK)
        hf = m.bone("hindfoot_" + side, hl, (9 * sx, 7, 20))
        hf.cube([X(6.6, 5), 1, 13], [5, 4, 11], DARK)
        for dx in (6.2, 8.4, 10.6):
            hf.cube([X(dx, 1.4), 0, 6.5], [1.4, 2.2, 7.5], CLAW, rotation=[8, 0, 0], pivot=[(dx + 0.7) * sx, 2, 13])

    # ---- tail: a whip, ending in two long streamers
    parent = hips
    for i in range(8):
        py, pz = 54 - i, 26 + 11 * i
        t = m.bone("tail_%d" % (i + 1), parent, (0, py, pz))
        w = 8.4 - 0.85 * i
        t.cube([-w / 2, py - w / 2, pz - 0.5], [w, w, 12], HIDE)
        t.cube([-0.8, py + w / 2 - 0.3, pz], [1.6, 1.2, 11], DARK)
        parent = t
    fin = m.bone("tail_fin", parent, (0, 46.5, 114))
    fin.cube([-1.4, 45.2, 113], [2.8, 2.6, 7], DARK)
    for side, sx in (("right", -1), ("left", 1)):
        b = m.bone("fin_" + side, fin, (1 * sx, 46.4, 117))
        tipb = None
        at = (1.6 * sx, 46.4, 116)
        for k, (length, w, yaw) in enumerate(((18, 8, 20), (20, 6.4, 13), (20, 4.6, 7), (16, 2.6, 3))):
            if k == 2:
                tipb = m.bone("streamer_" + side, b, at)  # the streamer's outer half trails the inner
            end = ray(tipb or b, at, length, w, STREAM, -1, yaw, sx, h=0.7)
            at = tuple(p + (q - p) * 0.95 for p, q in zip(at, end))
    m.bone("shed_scale", body, (-17, 54, -2))
    return m


if __name__ == "__main__":
    build().write()
