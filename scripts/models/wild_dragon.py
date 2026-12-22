#!/usr/bin/env python3
"""The Ragwing (wild_dragon in the code; 2026-12-18, its horns and mane 2026-12-22): the dragons that hatched out past
the Eyries and were never bound to a cluster.

Where the Eyrie Sovereign is vast, armoured and black, with purpur plates down its spine and a glowing heart behind
breastplates, a Ragwing is wiry and weathered: a lean sand-grey hide the colour of the outer islands, mottled like
lichen on old End Stone, a pale belly, a ridge of uneven obsidian-dark spines from brow to tail, a mane of long quills
over a humped shoulder, ram's horns curling round a membrane frill each side of the skull that it flares and flattens,
ragged violet wings torn along the trailing edge, long legs with dark talons, and a split tail ending in two barbed
blades. It has no heart and no breastplates (it drops no Heart), and its eyes are teal, not violet.

The rig keeps every bone of the Eyrie Dragon's at the same pivot (root, body, chest, neck_1..4, head, jaw, the heart
plates (empty here), wings, legs, hips, tail_1..8, tail_fin, shed_scale), so the dragon's code, its renderer's flight
drop and its clip conventions all hold, and adds four of its own: frill_left, frill_right (children of the head) and
fin_left, fin_right (children of tail_fin). Its clips are in wild_dragon_anims.py: run that after this script.

Run from the repo root: python3 scripts/models/wild_dragon.py && python3 scripts/models/wild_dragon_anims.py
Units are model pixels; front toward -z; geo +x is the creature's left. The model is drawn at
wildDragons.renderScale (0.6) in game.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from detail_kit import eye
from dragon_rig import horn, horny
from mobgen import Material, Model

M = "wild_dragon"

# ---------------------------------------------------------------- palette
HIDE_C = (138, 128, 110)
HIDE_DARK = (98, 90, 82)
BELLY_C = (204, 194, 164)
BONE_C = (70, 56, 84)
MEMB_C = (118, 84, 138)
EYE_C = (110, 236, 214, 255)


def hide_px(face, x, y, w, h, rng):
    """Ash-violet hide, mottled like lichen: soft darker blotches, pale flecks, a worn darker rim on every face."""
    base = HIDE_C if face != "down" else BELLY_C
    k = 1.06 if face == "up" else 0.92 if face in ("east", "west") else 1.0
    n = rng.uniform(-6, 6)
    # lichen mottling from a cheap hash of the texel, so neighbours share it
    m = math.sin(x * 1.7 + y * 2.3 + w) * math.cos(x * 0.9 - y * 1.3 + h)
    if m > 0.55:
        n -= 14
    elif m < -0.7:
        n += 9
    r = rng.random()
    if r < 0.04:
        n += 22  # pale flecks
    if face == "up" and (y % 7) in (0, 1):
        n -= 30  # dark saddle bands across the back
    elif face in ("east", "west") and y < 3 and (x % 7) in (0, 1):
        n -= 24  # the bands run a little way down the flanks
    if x == 0 or y == 0 or x == w - 1 or y == h - 1:
        n -= 9
    return (base[0] * k + n, base[1] * k + n, base[2] * k + n * 1.1, 255)


def belly_px(face, x, y, w, h, rng):
    """Dusty mauve underside in cross bands, like a snake's belly scutes."""
    n = rng.uniform(-5, 5) - (12 if y % 3 == 2 else 0)
    return (BELLY_C[0] + n, BELLY_C[1] + n, BELLY_C[2] + n, 255)


def bone_px(face, x, y, w, h, rng):
    """Horn, spine and talon: obsidian-dark and glossy, paling to violet toward the tip (the face's first rows), faint
    growth rings."""
    t = 1 - y / max(1, h - 1)
    n = rng.uniform(-5, 5) - (8 if y % 4 == 3 else 0)
    return (BONE_C[0] + n + 60 * t * t, BONE_C[1] + n + 34 * t * t, BONE_C[2] + n + 80 * t * t, 255)


def membrane(tatter):
    """A wing panel: thin violet skin with darker veins and, when tatter, a ragged trailing edge (texels cut to
    nothing along the panel's back edge in notches, and a few holes)."""
    def fn(face, x, y, w, h, rng):
        if face in ("up", "down"):
            # the panel's depth runs along y: on the up face y = 0 is the back (trailing) edge, on the down face
            # y = h - 1 is
            back = y if face == "up" else h - 1 - y
            # a ragged edge: a slow wander in depth, scallops between the fingers, and now and then a deep rip
            wander = 0.5 + 0.5 * math.sin(x * 0.45 + w * 1.3)
            scallop = abs(math.sin(x * math.pi / 8.0 + w))
            rip = ((x * 37 + w * 11) % 23) < 2
            depth = tatter * (0.4 + 1.1 * wander + 0.9 * scallop) + (h * 0.45 if rip else 0)
            if tatter and back < depth:
                return (0, 0, 0, 0)
            if tatter and back < 6 and ((x * 7 + y * 13 + w) % 41) == 0:
                return (0, 0, 0, 0)  # a hole
            vein = (x % 6 == 0) or (abs((x - y * 0.5) % 9) < 0.6)
            n = rng.uniform(-5, 5) - (16 if vein else 0) + (6 if face == "up" else -8)
            return (MEMB_C[0] + n, MEMB_C[1] + n, MEMB_C[2] + n, 255)
        if tatter and face == "south":
            return (0, 0, 0, 0)  # the torn back edge has no straight rim
        return (MEMB_C[0] - 20, MEMB_C[1] - 18, MEMB_C[2] - 20, 255)
    return fn


HIDE = Material(HIDE_C, fn=hide_px, seed=1)
DARK = Material(HIDE_DARK, var=6, edge=0.2, seed=2)
BELLY = Material(BELLY_C, fn=belly_px, seed=3)
BONE = Material(BONE_C, fn=bone_px, seed=4)
RAM = horny((92, 78, 88), (196, 180, 160), 11)
MEMB = Material(MEMB_C, fn=membrane(0), seed=5)
MEMB_T = Material(MEMB_C, fn=membrane(3.0), seed=6)
MEMB_TT = Material(MEMB_C, fn=membrane(4.5), seed=7)
EYE = eye(EYE_C[:3], (206, 255, 244), slit=(20, 30, 34), seed=9)
MOUTH = Material((70, 30, 52), var=6, seed=8)
TONGUE = Material((124, 70, 142), var=6, edge=0.15, seed=10)


def seg_box(bone, a, b, size, mat, **kw):
    """A box from point a to point b (in the y-z plane, as along the neck), its length along the segment."""
    cy, cz = (a[1] + b[1]) / 2, (a[2] + b[2]) / 2
    dy, dz = b[1] - a[1], b[2] - a[2]
    ang = math.degrees(math.atan2(dy, -dz))  # + when b is above a: the box tips nose-up
    L = math.hypot(dy, dz)
    w, h, extra = size
    o = [-w / 2, cy - h / 2, cz - (L + extra) / 2]
    return bone.cube(o, [w, h, L + extra], mat, rotation=[-ang, 0, 0], pivot=[0, cy, cz], **kw)


def spine(bone, x, y, z, h, lean=-28, w=1.6, mat=BONE):
    """A bone spine standing up from (x, y, z), leaning back by lean degrees."""
    return bone.cube([x - w / 2, y, z - w / 2], [w, h, w * 1.3], mat, rotation=[lean, 0, 0], pivot=[x, y, z])


def build():
    m = Model(M, density=1.0, bounds=(14, 8, 3))
    root = m.bone("root", None, (0, 0, 0))

    # ---- body and chest: lean, a little hunched
    body = m.bone("body", root, (0, 52, -4))
    body.cube([-7, 44, -20], [14, 16, 29], HIDE)
    body.cube([-6, 43.3, -19], [12, 1, 27], BELLY)
    body.cube([-7.6, 48, -16], [1, 7, 20], DARK)  # flank ribs
    body.cube([6.6, 48, -16], [1, 7, 20], DARK)
    for z, h in ((-16, 6), (-11, 5), (-6.5, 6.5), (-2, 5), (2.5, 4.5)):
        spine(body, 0, 59.5, z, h)

    chest = m.bone("chest", body, (0, 52, -20))
    chest.cube([-8.5, 41, -34.5], [17, 21, 15.5], HIDE)
    chest.cube([-7.5, 40.3, -34], [15, 1, 14.5], BELLY)
    chest.cube([-6, 42, -36], [12, 13, 1.6], BELLY)  # throat
    chest.cube([-12, 49, -31], [4, 9, 10], HIDE)  # shoulders
    chest.cube([8, 49, -31], [4, 9, 10], HIDE)
    # the hump: a mane of long quills over the shoulders, fanned to both sides
    chest.cube([-6, 60, -33], [12, 5, 13], HIDE)
    for z, h in ((-32, 11), (-27, 15), (-22, 13)):
        spine(chest, 0, 64, z, h, lean=-32, w=1.8)
        for sx in (-1, 1):
            for k, (x, dh, out) in enumerate(((3, 0.86, 17), (5.4, 0.66, 34))):
                chest.cube([x * sx - 0.8, 62.6 - k, z + 0.6 * k], [1.6, h * dh, 2], BONE, rotation=[-34, 0, -out * sx], pivot=[x * sx, 62.6 - k, z])
    m.bone("heart_plate_left", chest, (9.5, 49, -38.5))  # it has no heart: the bones stay for the dragon's clips
    m.bone("heart_plate_right", chest, (-9.5, 49, -38.5))

    # ---- neck: four tapering segments along the Eyrie Dragon's pivots, a spine on each
    piv = [(0, 58, -34), (0, 64.5, -44), (0, 70.5, -53), (0, 75.5, -62), (0, 79, -71)]
    widths = [(9.5, 9.5), (8.5, 8.5), (7.6, 7.8), (7.0, 7.2)]
    parent = chest
    for i in range(4):
        n = m.bone("neck_%d" % (i + 1), parent, piv[i])
        w, h = widths[i]
        seg_box(n, piv[i], piv[i + 1], (w, h, 3.5), HIDE)
        seg_box(n, (0, piv[i][1] - h / 2 + 0.3, piv[i][2]), (0, piv[i + 1][1] - h / 2 + 0.3, piv[i + 1][2]), (w - 2, 1, 2), BELLY)
        my, mz = (piv[i][1] + piv[i + 1][1]) / 2, (piv[i][2] + piv[i + 1][2]) / 2
        spine(n, 0, my + h / 2 - 0.6, mz, 5.5 - 0.6 * i, lean=-40)
        parent = n

    # ---- head: narrow skull, long snout, horns, brow ridges, teal eyes
    head = m.bone("head", parent, (0, 79, -71))
    head.cube([-4.5, 73, -85], [9, 12, 14], HIDE)
    head.cube([-3, 74, -105], [6, 7, 21], HIDE)  # snout
    head.cube([-2, 80.6, -104], [4, 1, 18], DARK)  # snout ridge
    head.cube([-2.5, 74.2, -107.6], [5, 4.6, 3], HIDE)  # a narrower nose in front of the snout
    head.cube([-2.0, 78.4, -108.2], [4, 1.6, 4.4], DARK, rotation=[14, 0, 0], pivot=[0, 79, -104.5])  # its horny beak plate
    head.cube([-3.6, 74.6, -94], [7.2, 5.4, 9.5], HIDE)  # the cheeks step the snout out to the skull
    for z, h in ((-101.5, 1.8), (-96.5, 2.6), (-91.5, 3.4)):
        spine(head, 0, 81, z, h, lean=-34, w=1.4)  # the ridge starts on the snout
    for sx in (-1, 1):
        x0 = -5.6 if sx < 0 else 3.4
        head.cube([x0, 83, -87], [2.2, 2.4, 9], DARK)  # brow ridge
        e = m.bone("eye_right" if sx < 0 else "eye_left", head, (4.7 * sx, 80.6, -82.9))
        e.cube([-5.1 if sx < 0 else 4.4, 79.4, -85.2], [0.7, 2.8, 4.6], EYE)
        head.cube([-2.7 if sx < 0 else 1.7, 77.0, -107.9], [1, 1, 0.6], MOUTH)  # nostrils
        head.cube([-2.6 if sx < 0 else 1.6, 71.4, -107.2], [1, 3.2, 1.2], BONE)  # front fangs
        head.cube([-5.4 if sx < 0 else 4.0, 74, -79], [1.4, 1.4, 6.5], BONE, rotation=[-10, 24 * sx, 0], pivot=[4.7 * sx, 74.7, -78.5])  # cheek spine
        # teeth along the upper jaw's edge
        for k in range(5):
            head.cube([-3.3 if sx < 0 else 2.5, 72.6, -103 + 4 * k], [0.8, 1.6, 1], BONE)
        # ram's horns: out over the frill, down behind the jaw and forward again
        horn(head, (3.2 * sx, 84.4, -80), [(8, 4.4, 24, 48), (8, 4.0, -14, 40), (8, 3.5, -62, 26), (7.5, 3.0, -112, 4), (6.5, 2.4, -158, -14),
                                           (5.5, 1.7, -204, -26)], RAM, sx)
    head.cube([-1, 85, -84], [2, 2.5, 2], BONE, rotation=[-20, 0, 0], pivot=[0, 85, -83])  # brow spine

    jaw = m.bone("jaw", head, (0, 74, -85))
    jaw.cube([-2.7, 69.4, -104], [5.4, 4.2, 20], HIDE)
    jaw.cube([-2.2, 68.8, -102], [4.4, 1, 16], BELLY)
    jaw.cube([-2.2, 73.4, -103], [4.4, 0.4, 17], MOUTH)
    tongue = m.bone("tongue", jaw, (0, 74, -88))
    tongue.cube([-1.4, 73.8, -97], [2.8, 0.7, 10], TONGUE)
    ttip = m.bone("tongue_tip", tongue, (0, 74.1, -97))
    ttip.cube([-1.0, 73.8, -102], [2, 0.6, 5.4], TONGUE)
    for z, h in ((-102.5, 3.2), (-98, 2.4)):  # chin barbs
        jaw.cube([-0.6, 69 - h, z], [1.2, h, 1.3], BONE, rotation=[26, 0, 0], pivot=[0, 69, z + 0.6])
    for sx in (-1, 1):
        for k in range(4):
            jaw.cube([-2.9 if sx < 0 else 2.1, 73.4, -101.5 + 4.2 * k], [0.8, 1.5, 1], BONE)

    for side, sx in (("right", -1), ("left", 1)):
        fr = m.bone("frill_" + side, head, (4.4 * sx, 80, -76))
        # a fan of skin standing out and back from the skull, held by three bone rays
        x0 = 4.4 * sx if sx > 0 else 4.4 * sx - 0.8
        fr.cube([x0, 75, -76], [0.8, 10, 9], MEMB_T, rotation=[0, 38 * sx, 0], pivot=[4.4 * sx, 80, -76])
        for k, (dy, dl) in enumerate(((3.5, 10), (0, 11), (-3.5, 9))):
            fr.cube([x0 - 0.1, 80 + dy - 0.5, -76], [1.0, 1.0, dl], BONE, rotation=[dy * 3, 38 * sx, 0], pivot=[4.4 * sx, 80, -76])

    # ---- wings: the Eyrie Dragon's three joints, thinner bones, torn membranes
    for side, sx in (("right", -1), ("left", 1)):
        def X(x0, w):
            """A cube's x origin for the right side's (x0, w), mirrored for the left."""
            return x0 if sx < 0 else -(x0 + w)
        arm = m.bone("wing_arm_" + side, chest, (14 * sx, 62, -26))
        arm.cube([X(-52, 38), 59.6, -28.5], [38, 4.2, 5], HIDE)
        arm.cube([X(-51, 37), 61.4, -24], [37, 0.8, 26], MEMB_T)
        arm.cube([X(-33, 1), 62.1, -23], [1, 0.4, 24], DARK)
        fore = m.bone("wing_fore_" + side, arm, (52 * sx, 62, -26))
        fore.cube([X(-100, 48), 60.2, -28], [48, 3.4, 4.4], HIDE)
        fore.cube([X(-55, 6), 58.6, -29.5], [6, 6.5, 7], DARK)  # wrist
        fore.cube([X(-53.5, 2), 62.6, -35], [2, 2, 6.5], BONE, rotation=[25, 0, 0], pivot=[52 * sx, 63, -30])  # thumb claw
        for k, (x0, d, mat) in enumerate(((-68, 32, MEMB_T), (-84, 27, MEMB_TT), (-100, 22, MEMB_T))):
            fore.cube([X(x0, 16), 61.4, -23.5], [16, 0.8, d], mat)
            fore.cube([X(x0 + 8, 1), 62.1, -22.5], [1, 0.4, d - 4], DARK)  # finger
        tip = m.bone("wing_tip_" + side, fore, (100 * sx, 62, -24))
        tip.cube([X(-140, 40), 60.6, -26.5], [40, 2.6, 4], HIDE)
        tip.cube([X(-102.5, 5.5), 59, -28], [5.5, 6, 7], DARK)
        tip.cube([X(-145, 5), 60.6, -27], [5, 2, 3], BONE)  # tip claw
        for k, (x0, w, d, mat) in enumerate(((-115, 15, 18, MEMB_TT), (-129, 14, 12, MEMB_T), (-142, 13, 7, MEMB_TT))):
            tip.cube([X(x0, w), 61.4, -23], [w, 0.8, d], mat)
            tip.cube([X(x0 + w / 2, 1), 62.1, -22.5], [1, 0.4, max(1, d - 3)], DARK)

    # ---- legs: long and lean, bone talons
    for side, sx in (("right", -1), ("left", 1)):
        def X(x0, w):
            return x0 if sx < 0 else -(x0 + w)
        fu = m.bone("foreleg_upper_" + side, chest, (14 * sx, 46, -24))
        fu.cube([X(-17.5, 7), 27, -27.5], [7, 21, 7.5], HIDE)
        fu.cube([X(-17, 6), 25, -26.5], [6, 4, 6], DARK)  # elbow
        fu.cube([X(-15, 2), 26, -20.5], [2, 2, 4], BONE, rotation=[-30, 0, 0], pivot=[-14 * -sx, 27, -21])  # spur
        fl = m.bone("foreleg_lower_" + side, fu, (14 * sx, 26, -22))
        fl.cube([X(-16.4, 4.8), 5, -24.5], [4.8, 22, 5], HIDE)
        ff = m.bone("forefoot_" + side, fl, (14 * sx, 6, -22))
        ff.cube([X(-17.5, 7), 0, -30], [7, 4.5, 10], HIDE)
        for k, dx in enumerate((-17.4, -14.8, -12.2)):
            ff.cube([X(dx, 1.6), 0, -35.5], [1.6, 2.4, 6], BONE, rotation=[12, 0, 0], pivot=[dx + 0.8 if sx < 0 else -(dx + 0.8), 2, -30])
        ff.cube([X(-12.6, 1.4), 1.5, -21], [1.4, 1.6, 3], BONE)  # dew claw

    hips = m.bone("hips", body, (0, 52, 12))
    hips.cube([-8, 43, 7], [16, 17, 19], HIDE)
    hips.cube([-7, 42.3, 9], [14, 1, 16], BELLY)
    hips.cube([-12.5, 46, 12], [4.5, 11, 11], HIDE)  # haunches
    hips.cube([8, 46, 12], [4.5, 11, 11], HIDE)
    for z, h in ((10.5, 5.5), (16, 7), (21.5, 5)):
        spine(hips, 0, 59.5, z, h)
    for side, sx in (("right", -1), ("left", 1)):
        def X(x0, w):
            return x0 if sx < 0 else -(x0 + w)
        hu = m.bone("hindleg_upper_" + side, hips, (13 * sx, 48, 18))
        hu.cube([X(-17.5, 9), 30, 12], [9, 20, 12.5], HIDE)
        hu.cube([X(-17, 8), 28, 18.5], [8, 5, 8], DARK)  # knee
        hl = m.bone("hindleg_lower_" + side, hu, (13 * sx, 28, 24))
        hl.cube([X(-15.4, 5), 6, 20.5], [5, 23, 6], HIDE)
        hf = m.bone("hindfoot_" + side, hl, (13 * sx, 7, 20))
        hf.cube([X(-17, 8), 0, 12], [8, 5, 12], HIDE)
        for dx in (-17, -14.2, -11.4):
            hf.cube([X(dx, 1.6), 0, 6.5], [1.6, 2.6, 6.5], BONE, rotation=[10, 0, 0], pivot=[dx + 0.8 if sx < 0 else -(dx + 0.8), 2, 12])
        hf.cube([X(-14.2, 2), 2.5, 23.5], [2, 2, 4], BONE, rotation=[-25, 0, 0], pivot=[-13.2 if sx < 0 else 13.2, 3.5, 23.5])

    # ---- tail: eight tapering segments, a spine on each, barbs near the end, a split bladed fin
    parent = hips
    for i in range(8):
        py, pz = 54 - i, 30 + 10 * i
        t = m.bone("tail_%d" % (i + 1), parent, (0, py, pz))
        w = 11.5 - 1.15 * i
        h = 10.5 - 1.0 * i
        t.cube([-w / 2, py - h / 2 - 0.5, pz - 0.5], [w, h, 11], HIDE)
        t.cube([-w / 2 + 1, py - h / 2 - 1.1, pz], [w - 2, 0.8, 10], BELLY)
        spine(t, 0, py + h / 2 - 0.8, pz + 4, max(1.6, 5.5 - 0.55 * i), lean=-45, w=max(0.9, 1.6 - 0.08 * i))
        if i in (5, 6):
            for sx in (-1, 1):
                t.cube([sx * (w / 2) - (1.6 if sx < 0 else 0), py - 0.5, pz + 3], [1.6, 1, 3.5], BONE, rotation=[0, 30 * sx, 0], pivot=[sx * w / 2, py, pz + 3])
        parent = t
    fin = m.bone("tail_fin", parent, (0, 46, 109))
    fin.cube([-1.5, 44.5, 108.5], [3, 3, 6], HIDE)
    fin.cube([-0.7, 45.3, 111], [1.4, 1.4, 15], BONE)  # the centre spike
    for side, sx in (("right", -1), ("left", 1)):
        b = m.bone("fin_" + side, fin, (1.2 * sx, 46, 111))
        x0 = -8.2 if sx < 0 else 1.2
        b.cube([x0, 45.6, 111], [7, 0.8, 12], MEMB_T, rotation=[0, 24 * sx, 0], pivot=[1.2 * sx, 46, 111])
        b.cube([x0 + (0 if sx < 0 else 6), 45.5, 111], [1, 1, 13], BONE, rotation=[0, 24 * sx, 0], pivot=[1.2 * sx, 46, 111])

    shed = m.bone("shed_scale", body, (-17, 54, -2))
    shed.cube([-8.2, 50.5, -5.5], [1, 6, 6], DARK, rotation=[0, 0, -8], pivot=[-7.7, 53.5, -2.5])
    return m


if __name__ == "__main__":
    build().write()
