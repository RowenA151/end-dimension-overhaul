#!/usr/bin/env python3
"""The Elder Wyrm (docs/19): its model, texture and every clip. A distinct, bigger build of the Wyrm (scripts/models/
wyrm.py): longer (a neck in two parts and eight body segments), with more frills (a crest fan on the head, cheek
frills, a beard and two pairs of long whiskers, fin frills along its flanks, a dorsal crest down the back), swept
antler-horns, paler iridescent scales, and a bony saddle plate behind its neck where a rider sits.

Usage: python3 scripts/models/elder_wyrm.py   (rewrites geo/, animations/ and textures/entity/elder_wyrm*)

Units: model pixels, y up from the feet, the head toward -z. Animation conventions as wyrm.py: +X pitches a bone
nose-down (a bone pointing back lifts its tip), +Y turns it to the creature's right, +Z lifts its right side; a right
frill folds back on +Y. Every joint of the body chain has a knuckle bone (a stub of the cross-section on the joint)
that every clip turns back by half its segment's bend, so a hard bend (the coil) reads as one smooth body.

The rider's seat: SADDLE (blocks) must match ElderWyrm.SADDLE_Y / SADDLE_Z.
"""
import colorsys
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from animlib import TAU, bump, env, fresh, sn, write  # noqa: E402
from mobgen import Material, Model, clamp, mix  # noqa: E402

M = "elder_wyrm"
NSEG = 8
SEG = 8.0                     # px per body segment
Z0 = -12.0                    # body_1's front joint (the neck joins here)
CY = 8.5                      # body centreline height at rest
WID = [10.0, 10.6, 10.2, 9.4, 8.2, 6.8, 5.2, 3.8]
HEI = [8.0, 8.6, 8.2, 7.6, 6.6, 5.6, 4.6, 3.4]
BODY = ["body_%d" % i for i in range(1, NSEG + 1)] + ["tail_tip"]
NECK = ["neck_1", "neck_2"]
CHAIN = BODY[1:] + NECK      # bones whose joint has a knuckle
SADDLE = (CY + HEI[0] / 2 + 1.8) / 16.0, -(Z0 + SEG / 2) / 16.0


# ------------------------------------------------------------------ texture
def iri(x, y, k=1.0):
    """The pale scales' sheen: lavender-white shifting toward teal and toward rose across the body."""
    s = math.sin(x * 0.55 + y * 0.35) * 0.5 + math.sin(x * 0.17 - y * 0.41 + 1.3) * 0.5
    base = (226, 220, 240)
    tint = (176, 228, 222) if s > 0 else (238, 196, 226)
    return mix(base, tint, min(1.0, abs(s) * 0.55 * k))


def scale_fn(dark=0.0, k=1.0):
    """Overlapping scales: a staggered 3x2 pattern, each scale lit at its top and shadowed along its lower rim."""
    def f(face, x, y, w, h, rng):
        if face == "down":
            return belly_px(x, y, rng)
        row = y // 2
        col = (x + (row % 2) * 1.5) / 3.0
        fx, fy = col - math.floor(col), y % 2
        c = iri(x + w * 0.3, y + h * 0.2, k)
        if fy == 1 and 0.3 < fx < 0.7:
            c = mix(c, (150, 138, 176), 0.22)          # the rim under each scale
        elif fy == 0 and fx < 0.34:
            c = mix(c, (255, 255, 255), 0.18)          # its lit edge
        if face == "up":
            c = mix(c, (255, 252, 255), 0.12)
        if dark:
            c = mix(c, (120, 106, 150), dark)
        n = rng.uniform(-6, 6)
        return (c[0] + n, c[1] + n, c[2] + n, 255)
    return f


def belly_px(x, y, rng):
    c = (236, 228, 212)
    if y % 3 == 2:
        c = mix(c, (190, 176, 168), 0.6)               # the belly plates' seams
    n = rng.uniform(-5, 5)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


def frill_fn(face, x, y, w, h, rng):
    """Frills and fins: a thin membrane from pale teal at the root to violet at the edge, with darker ribs."""
    t = (x / max(1, w - 1)) if face in ("north", "south", "up", "down") else (y / max(1, h - 1))
    c = mix((168, 226, 218), (176, 140, 220), t)
    if x % 3 == 0:
        c = mix(c, (110, 92, 150), 0.35)
    n = rng.uniform(-6, 6)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


def horn_fn(face, x, y, w, h, rng):
    c = mix((236, 228, 206), (196, 184, 160), (y + x) % 4 / 6.0)
    if (x + y) % 5 == 0:
        c = mix(c, (150, 136, 120), 0.5)              # growth rings
    n = rng.uniform(-5, 5)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


def saddle_fn(face, x, y, w, h, rng):
    """The saddle plate: a darker pearl-violet bone, polished in the middle, a raised rim."""
    rim = x == 0 or y == 0 or x == w - 1 or y == h - 1
    c = (112, 92, 146) if not rim else (78, 62, 108)
    if face == "up" and not rim:
        cx, cy = (x - w / 2) / w, (y - h / 2) / h
        c = mix(c, (176, 158, 208), max(0.0, 0.6 - (cx * cx + cy * cy) * 2.2))
        if (x + 2 * y) % 7 == 0:
            c = mix(c, (210, 196, 236), 0.4)            # nacre glints
    n = rng.uniform(-4, 4)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


SCALES = Material((226, 220, 240), fn=scale_fn())
SCALES_DIM = Material((226, 220, 240), fn=scale_fn(dark=0.12, k=1.3))
BELLY = Material((236, 228, 212), fn=lambda f, x, y, w, h, r: belly_px(x, y, r))
FRILL = Material((170, 200, 220), fn=frill_fn)
HORN = Material((230, 222, 200), fn=horn_fn)
SADDLE_M = Material((112, 92, 146), fn=saddle_fn)
EYE = Material((150, 255, 236), var=0, edge=0, glow=(150, 255, 236, 255))
DARK = Material((58, 46, 80), var=4, edge=0.1)
MOUTH = Material((150, 70, 120), var=6)
TOOTH = Material((246, 240, 228), var=3, edge=0)
WHISK = Material((236, 232, 250), var=6, edge=0, fn=lambda f, x, y, w, h, r: mix((240, 236, 252), (176, 228, 222), x / max(1, w - 1)) + (255,))
CLAW = Material((70, 60, 90), var=4)


# ------------------------------------------------------------------ geometry
def build():
    m = Model(M, density=1.0, bounds=(8, 4, 1.5))
    root = m.bone("root")
    prev = root
    for i in range(NSEG):
        z = Z0 + SEG * i
        w, h = WID[i], HEI[i]
        b = m.bone(BODY[i], prev, (0, CY, z))
        o = 1.2 if i else 0.0                      # each segment reaches a little into the one before
        b.cube((-w / 2, CY - h / 2 + 0.6, z - o), (w, h - 1.2, SEG + o + 0.2), SCALES)
        b.cube((-w / 2 + 1.2, CY - h / 2, z - o + 0.1), (w - 2.4, h, SEG + o), SCALES)
        b.cube((-w / 2 + 1.8, CY - h / 2 - 0.5, z + 0.5), (w - 3.6, 0.6, SEG - 1.0), BELLY)
        if i:
            k = m.bone(BODY[i] + "_knuckle", b, (0, CY, z))
            kl = min(w, 4.4)
            k.cube((-w / 2 + 0.05, CY - h / 2 + 0.65, z - kl / 2), (w - 0.1, h - 1.3, kl), SCALES)
            k.cube((-w / 2 + 1.25, CY - h / 2 + 0.05, z - kl / 2), (w - 2.5, h - 0.1, kl), SCALES)
        if i >= 1:
            # the dorsal crest: a fin plate with a spine, tallest over the shoulders and hips
            s = m.bone("back_scale_%d" % i, b, (0, CY + h / 2, z + 1.0), rotation=(10, 0, 0))
            ch = max(1.2, 3.4 - 0.32 * i)
            s.cube((-0.3, CY + h / 2 - 0.2, z + 0.6), (0.6, ch, SEG - 1.4), FRILL)
            s.cube((-0.45, CY + h / 2 - 0.2, z + 0.4), (0.9, ch + 0.8, 1.0), HORN)
        if i in (1, 3, 5):
            # the flank fins: long thin frills that ripple when it swims
            for side, sx in (("left", 1), ("right", -1)):
                f = m.bone("fin_%s_%d" % (side, i), b, (sx * w / 2, CY + 0.5, z + 1.0), rotation=(0, 0, sx * 30))
                fl = 4.6 - 0.5 * i / 2
                f.cube((sx * w / 2 if sx > 0 else -w / 2 - fl, CY + 0.3, z + 1.6), (fl, 0.3, SEG - 2.4), FRILL)
                f.cube((sx * w / 2 if sx > 0 else -w / 2 - fl * 0.7, CY + 0.3, z + 4.8), (fl * 0.7, 0.3, 3.2), FRILL)
        prev = b
    # the tail fan
    zt = Z0 + SEG * NSEG
    t = m.bone("tail_tip", prev, (0, CY, zt))
    t.cube((-1.4, CY - 1.0, zt - 1.2), (2.8, 2.0, 7.2), SCALES)
    t.box((0, CY + 0.2, zt + 9.0), (0.4, 0.4, 10.0), FRILL)
    t.cube((-4.6, CY - 0.1, zt + 2.0), (4.0, 0.3, 10.0), FRILL, rotation=(0, 16, 0), pivot=(-0.6, CY, zt + 2))
    t.cube((0.6, CY - 0.1, zt + 2.0), (4.0, 0.3, 10.0), FRILL, rotation=(0, -16, 0), pivot=(0.6, CY, zt + 2))
    t.cube((-0.2, CY + 0.9, zt + 0.5), (0.4, 2.2, 8.0), FRILL)
    k = m.bone("tail_tip_knuckle", t, (0, CY, zt))
    k.cube((-1.6, CY - 1.4, zt - 1.6), (3.2, 2.8, 3.2), SCALES)

    # the saddle plate on the shoulders (body_1), with a raised pommel frill in front and flaps down the sides
    b1 = "body_1"
    sz = Z0 + SEG / 2
    top = CY + HEI[0] / 2
    s = m.bone("saddle", b1, (0, top, sz))
    s.cube((-4.0, top - 0.2, sz - 3.6), (8.0, 1.4, 7.2), SADDLE_M)
    s.cube((-3.0, top + 1.0, sz - 3.9), (6.0, 1.6, 1.0), SADDLE_M)        # pommel
    s.cube((-2.6, top + 1.0, sz + 3.0), (5.2, 1.0, 1.0), SADDLE_M)        # cantle
    s.cube((-5.4, top - 3.4, sz - 2.6), (1.3, 3.6, 5.2), SADDLE_M)        # side flaps
    s.cube((4.1, top - 3.4, sz - 2.6), (1.3, 3.6, 5.2), SADDLE_M)
    s.cube((-1.6, top + 2.4, sz - 4.0), (3.2, 2.4, 0.5), FRILL, rotation=(-15, 0, 0))  # the frill the rider holds

    # legs: fore on body_2, hind on body_6, small and clawed (it paddles in the air, rows itself along the ground)
    for leg, seg, scale in (("foreleg", 1, 1.0), ("hindleg", 5, 0.9)):
        zc = Z0 + SEG * seg + 3.0
        for side, sx in (("left", 1), ("right", -1)):
            x = sx * (WID[seg] / 2 - 0.6)
            up = m.bone("%s_%s" % (leg, side), BODY[seg], (x, CY - 1.0, zc))
            up.box((x + sx * 0.6, CY - 3.0, zc), (2.2 * scale, 4.4 * scale, 2.4 * scale), SCALES_DIM)
            ft = m.bone("%s_foot_%s" % (leg, side), up, (x + sx * 0.6, CY - 4.8, zc))
            ft.box((x + sx * 0.6, CY - 6.6, zc - 0.2), (1.9 * scale, 3.6 * scale, 2.0 * scale), SCALES_DIM)
            for c in (-0.6, 0.0, 0.6):
                ft.box((x + sx * 0.6 + c, CY - 8.2, zc - 1.6), (0.4, 0.5, 1.2), CLAW)

    # the neck, in two parts, rising a little toward the head
    n1 = m.bone("neck_1", b1, (0, CY, Z0))
    n1.cube((-4.0, CY - 3.4, Z0 - 7.0), (8.0, 6.8, 7.4), SCALES)
    n1.cube((-3.0, CY - 3.9, Z0 - 6.8), (6.0, 7.8, 7.0), SCALES)
    k = m.bone("neck_1_knuckle", n1, (0, CY, Z0))
    k.cube((-3.95, CY - 3.35, Z0 - 2.0), (7.9, 6.7, 4.0), SCALES)
    k.cube((-2.95, CY - 3.85, Z0 - 2.0), (5.9, 7.7, 4.0), SCALES)
    s = m.bone("back_scale_0", n1, (0, CY + 3.9, Z0 - 6.0), rotation=(14, 0, 0))
    s.cube((-0.3, CY + 3.7, Z0 - 6.4), (0.6, 3.0, 6.0), FRILL)
    s.cube((-0.45, CY + 3.7, Z0 - 6.6), (0.9, 3.6, 1.0), HORN)
    n2 = m.bone("neck_2", n1, (0, CY + 0.4, Z0 - 7.0))
    zn = Z0 - 7.0
    n2.cube((-3.4, CY - 2.6, zn - 6.6), (6.8, 6.0, 7.0), SCALES)
    n2.cube((-2.6, CY - 3.1, zn - 6.4), (5.2, 6.8, 6.6), SCALES)
    k = m.bone("neck_2_knuckle", n2, (0, CY + 0.4, zn))
    k.cube((-3.35, CY - 2.55, zn - 1.8), (6.7, 5.9, 3.6), SCALES)
    k.cube((-2.55, CY - 3.05, zn - 1.8), (5.1, 6.7, 3.6), SCALES)
    s = m.bone("back_scale_9", n2, (0, CY + 3.4, zn - 5.6), rotation=(18, 0, 0))
    s.cube((-0.3, CY + 3.2, zn - 6.0), (0.6, 2.6, 5.6), FRILL)
    th = m.bone("throat", n2, (0, CY - 3.0, zn - 3.0))
    th.cube((-2.2, CY - 4.0, zn - 6.0), (4.4, 1.4, 5.6), BELLY)

    # the head: long skull and snout, heavy brows, glowing eyes, swept antler-horns, crest fan, frills, whiskers, beard
    zh = zn - 6.6
    hy = CY + 0.8
    h = m.bone("head", n2, (0, hy, zh))
    h.cube((-3.8, hy - 2.6, zh - 7.4), (7.6, 6.0, 7.6), SCALES)
    h.cube((-2.8, hy - 1.8, zh - 13.4), (5.6, 3.8, 6.2), SCALES)                 # snout
    h.cube((-1.9, hy + 1.6, zh - 12.8), (3.8, 0.8, 5.2), SCALES_DIM)            # ridge of the snout
    h.cube((-4.1, hy + 1.6, zh - 7.6), (2.6, 1.3, 4.0), SCALES_DIM)             # brows
    h.cube((1.5, hy + 1.6, zh - 7.6), (2.6, 1.3, 4.0), SCALES_DIM)
    h.cube((-4.0, hy + 0.2, zh - 6.4), (0.4, 1.2, 1.8), EYE)                    # eyes
    h.cube((3.6, hy + 0.2, zh - 6.4), (0.4, 1.2, 1.8), EYE)
    h.cube((-1.6, hy + 1.0, zh - 13.5), (0.9, 0.7, 0.4), DARK)                  # nostrils
    h.cube((0.7, hy + 1.0, zh - 13.5), (0.9, 0.7, 0.4), DARK)
    for side, sx in (("left", 1), ("right", -1)):
        hb = m.bone("horn_%s" % side, h, (sx * 2.6, hy + 2.6, zh - 3.0), rotation=(28, sx * -18, 0))
        x0 = sx * 2.6 - 0.8
        hb.cube((x0, hy + 2.2, zh - 3.0), (1.6, 1.6, 6.0), HORN)
        hb.cube((x0 + 0.2, hy + 2.4, zh + 2.6), (1.2, 1.2, 4.6), HORN, rotation=(-16, 0, 0), pivot=(x0 + 0.8, hy + 3.0, zh + 2.6))
        hb.cube((x0 + 0.35, hy + 3.4, zh + 6.6), (0.9, 0.9, 3.6), HORN, rotation=(-34, 0, 0), pivot=(x0 + 0.8, hy + 3.6, zh + 6.8))
        hb.cube((x0 + 0.3, hy + 3.2, zh + 0.6), (1.0, 2.8, 1.0), HORN, rotation=(-20, 0, 0), pivot=(x0 + 0.8, hy + 3.2, zh + 1.0))  # tine
        cf = m.bone("cheek_frill_%s" % side, h, (sx * 3.8, hy, zh - 2.0))
        for j, (dy, ln) in enumerate(((1.4, 5.2), (0.0, 6.2), (-1.4, 4.8))):
            cf.cube((sx * 3.8 - 0.2, hy + dy - 0.6, zh - 2.4), (0.4, 1.4, ln), FRILL,
                    rotation=(j * 12 - 12, sx * -30, 0), pivot=(sx * 3.8, hy + dy, zh - 2.4))
        for j, (yy, zz, ln, tilt) in enumerate(((hy - 1.0, zh - 12.6, 6.0, 20), (hy - 0.4, zh - 10.4, 4.6, 8))):
            wb = m.bone("whisker_%s%s" % (side, "" if j == 0 else "_2"), h, (sx * 2.8, yy, zz))
            xw = sx * 2.8 if sx > 0 else sx * 2.8 - ln
            wb.cube((xw, yy - 0.2, zz - 0.2), (ln, 0.4, 0.4), WHISK, rotation=(0, 0, sx * -tilt), pivot=(sx * 2.8, yy, zz))
            w2 = m.bone("whisker_%s%s_tip" % (side, "" if j == 0 else "_2"), wb,
                        (sx * (2.8 + ln * math.cos(math.radians(tilt))), yy - ln * math.sin(math.radians(tilt)), zz))
            x2, y2 = w2.pivot[0], w2.pivot[1]
            w2.cube((x2 if sx > 0 else x2 - ln * 0.8, y2 - 0.15, zz - 0.15), (ln * 0.8, 0.3, 0.3), WHISK,
                    rotation=(0, 0, sx * -tilt * 1.6), pivot=(x2, y2, zz))
    cr = m.bone("head_crest", h, (0, hy + 3.4, zh - 4.0))
    for j, ang in enumerate((-30, -15, 0, 15, 30)):
        ln = 6.5 - abs(j - 2) * 1.0
        cr.cube((-0.25, hy + 3.0, zh - 4.0), (0.5, 0.6, ln), FRILL, rotation=(-24 - abs(j - 2) * 6, ang, 0), pivot=(0, hy + 3.2, zh - 4.0))
    cr.cube((-0.2, hy + 3.2, zh - 4.2), (0.4, 1.6, 6.0), FRILL, rotation=(-30, 0, 0), pivot=(0, hy + 3.2, zh - 4.0))
    j = m.bone("jaw", h, (0, hy - 1.6, zh - 1.0))
    j.cube((-2.6, hy - 3.6, zh - 13.0), (5.2, 1.8, 11.6), SCALES_DIM)
    j.cube((-2.2, hy - 1.9, zh - 12.6), (4.4, 0.3, 10.6), MOUTH)
    for zz in (-12.4, -10.2, -8.0):
        j.cube((2.0, hy - 1.9, zh + zz), (0.4, 0.8, 0.5), TOOTH)
        j.cube((-2.4, hy - 1.9, zh + zz), (0.4, 0.8, 0.5), TOOTH)
    bd = m.bone("beard", j, (0, hy - 3.6, zh - 9.0))
    for k2, xx in enumerate((-1.6, -0.5, 0.6)):
        bd.cube((xx, hy - 3.6 - 4.2 + k2 * 0.4, zh - 9.6 + k2 * 0.7), (1.0, 4.2 - k2 * 0.6, 0.4), WHISK, rotation=(18, 0, 0), pivot=(xx, hy - 3.6, zh - 9.6))
    return m


# ------------------------------------------------------------------ clips
def clip(L, b, loop=True, rate=30):
    """A clip from rest of functions of t only ({bone: {channel: fn(t)}}), knuckles added, sampled `rate` times a second."""
    knuckled(b)
    return fresh(L, {bone: {ch: (lambda f: (lambda t, _b: f(t)))(fn) for ch, fn in chans.items()} for bone, chans in b.items()},
                 loop=loop, steps=max(16, int(round(L * rate))))


def knuckled(b):
    for bone in CHAIN:
        if bone in b and "rotation" in b[bone]:
            f = b[bone]["rotation"]
            b[bone + "_knuckle"] = {"rotation": lambda t, f=f: [-0.5 * v for v in f(t)]}
    return b


LEGS = [("foreleg_left", "foreleg_foot_left", 0.0), ("foreleg_right", "foreleg_foot_right", 0.5),
        ("hindleg_right", "hindleg_foot_right", 0.25), ("hindleg_left", "hindleg_foot_left", 0.75)]
FINS = [("fin_%s_%d" % (s, i), sx, i) for i in (1, 3, 5) for s, sx in (("left", 1), ("right", -1))]
CRESTS = ["back_scale_%d" % i for i in (0, 9) + tuple(range(1, NSEG))]
WHISKERS = [("whisker_left", 1), ("whisker_right", -1), ("whisker_left_2", 1), ("whisker_right_2", -1)]


def flight(L, amp, beats=1, lag=0.55, grow=0.1, vert=0.2, neck_lift=0.0, head_pitch=0.0, paddle=0.0, tuck=1.0, fin=10.0,
           jaw=1.5, bob=0.6, whisk=9.0, crest=6.0, frill_back=0.0, root_pitch=0.0, throat=0.08):
    """The elder's swimming flight: one slow wave from the neck down to the tail fan, growing as it goes, the head held
    level against it; flank fins rippling after the wave, the dorsal crest lifting as the crest of the wave passes,
    whiskers and beard trailing; legs tucked along the belly (tuck 1) or paddling (paddle, degrees)."""
    w = lambda t, ph=0.0: math.sin(TAU * beats * t / L - ph)
    b = {"root": {"position": lambda t: [0, bob * w(t, 1.5), 0], "rotation": lambda t: [root_pitch, 0, 0]}}
    for i, bone in enumerate(BODY):
        a = amp * (1 + grow * i) * (0.5 if i == 0 else 1.0)
        b[bone] = {"rotation": lambda t, i=i, a=a: [vert * a * w(t, lag * i + 1.6), a * w(t, lag * i), 0]}
    b["neck_1"] = {"rotation": lambda t: [-neck_lift * 0.5 + 0.25 * vert * amp * w(t, 1.0), -0.45 * amp * w(t, -0.4), 0]}
    b["neck_2"] = {"rotation": lambda t: [-neck_lift * 0.5 + 0.2 * vert * amp * w(t, 0.7), -0.3 * amp * w(t, -0.6), 0]}
    b["head"] = {"rotation": lambda t: [head_pitch + neck_lift * 0.8 + 0.12 * amp * w(t, 0.6), -0.2 * amp * w(t, -0.2), 0]}
    b["jaw"] = {"rotation": lambda t: [jaw * (1 + math.sin(TAU * t / L - 0.8)), 0, 0]}
    b["throat"] = {"scale": lambda t: [1, 1 + throat * (0.5 + 0.5 * math.sin(TAU * t / L - 0.8)), 1]}
    b["beard"] = {"rotation": lambda t: [8 + 0.6 * whisk * w(t, 1.8), 0, 0.4 * whisk * w(t, 2.2)]}
    for name, sx, i in FINS:
        b[name] = {"rotation": lambda t, sx=sx, i=i: [fin * 0.3 * w(t, lag * i + 2.2), 0, sx * fin * w(t, lag * i + 1.0)]}
    for k, s in enumerate(CRESTS):
        idx = {"back_scale_0": -1, "back_scale_9": -0.5}.get(s, int(s.split("_")[-1]) if s.split("_")[-1].isdigit() else 0)
        b[s] = {"rotation": lambda t, idx=idx: [-crest * max(0.0, w(t, lag * max(0, idx) + 0.9)), 0, 0]}
    b["head_crest"] = {"rotation": lambda t: [-frill_back * 0.5 + 3 * w(t, 1.1), 0, 0]}
    b["cheek_frill_right"] = {"rotation": lambda t: [0, frill_back + 5 * w(t, 1.2), 0]}
    b["cheek_frill_left"] = {"rotation": lambda t: [0, -frill_back - 5 * w(t, 1.5), 0]}
    for name, sx in WHISKERS:
        ph = 1.4 if name.endswith("2") else 0.6
        b[name] = {"rotation": lambda t, sx=sx, ph=ph: [whisk * w(t, ph), sx * 0.6 * whisk * w(t, ph + 0.6), sx * whisk * 0.8 * w(t, ph - 0.4)]}
        b[name + "_tip"] = {"rotation": lambda t, sx=sx, ph=ph: [0.8 * whisk * w(t, ph + 1.0), 0, sx * whisk * w(t, ph + 0.4)]}
    for leg, foot, ph in LEGS:
        lx, fx = (55, -30) if leg.startswith("fore") else (65, -28)
        b[leg] = {"rotation": lambda t, lx=lx, ph=ph: [tuck * lx - (1 - tuck) * 10 + paddle * math.sin(TAU * (t / L - ph)), 0, 0]}
        b[foot] = {"rotation": lambda t, fx=fx, ph=ph: [tuck * fx + 0.6 * paddle * math.sin(TAU * (t / L - ph) - 1.2), 0, 0]}
    return b


def lifted(b, root_y):
    """The whole clip raised by root_y px (a flier hangs above its feet' line)."""
    rp = b["root"]["position"]
    b["root"]["position"] = lambda t: [rp(t)[0], rp(t)[1] + root_y, rp(t)[2]]
    return b


def hover():
    """Hanging in the air: a slow lazy wave, legs half tucked and paddling, fins fanning, throat swelling with breath."""
    L = 6.0
    return clip(L, lifted(flight(L, 3.2, paddle=10, tuck=0.7, fin=12, jaw=1.4, bob=0.8, whisk=8, crest=5, neck_lift=6, throat=0.12), 3))


def ridden():
    """Hovering with a rider: the shoulders held steady under the saddle, the wave only behind them, neck raised and
    head forward, alert; the legs tucked."""
    L = 5.0
    b = flight(L, 3.6, paddle=4, tuck=0.95, fin=10, jaw=0.8, bob=0.35, whisk=7, crest=4, neck_lift=14, head_pitch=4)
    for bone in ("body_1", "body_2"):
        f = b[bone]["rotation"]
        b[bone] = {"rotation": lambda t, f=f: [v * 0.25 for v in f(t)]}
    return clip(L, lifted(b, 3))


def glide():
    """Swimming forward through the air (~3 blocks/s): a fuller, longer wave, legs flat, fins and frills laid back."""
    L = 2.4
    return clip(L, lifted(flight(L, 8.0, tuck=1.1, fin=16, frill_back=12, crest=3, jaw=0.8, bob=0.4, whisk=12, neck_lift=4), 3))


def rise():
    """Climbing: nose up, the body drawn into a slow S that pushes down, fins flared wide, legs reaching back."""
    L = 2.0
    b = flight(L, 7.0, lag=0.6, vert=0.35, tuck=1.0, fin=22, frill_back=8, crest=8, bob=0.2, whisk=11, neck_lift=10, root_pitch=-24)
    return clip(L, lifted(b, 3))


def descend():
    """Sinking: nose a little down, the wave slowed, fins held out like a parachute, whiskers lifting."""
    L = 3.0
    b = flight(L, 4.0, lag=0.5, tuck=0.85, paddle=6, fin=6, crest=2, bob=0.2, whisk=6, neck_lift=-4, root_pitch=14)
    for name, sx, i in FINS:
        f = b[name]["rotation"]
        b[name] = {"rotation": lambda t, f=f, sx=sx: [f(t)[0], 0, f(t)[2] - sx * 18]}
    for name, sx in WHISKERS:
        f = b[name]["rotation"]
        b[name] = {"rotation": lambda t, f=f, sx=sx: [f(t)[0] - 18, f(t)[1], f(t)[2]]}
    return clip(L, lifted(b, 3))


# On the ground: the body sunk so the belly lies on it, the legs folded.
GROUND = -3.6


def slither():
    """Outside the breath, on the ground (~1.6 blocks/s): it rows itself along on its short legs while the long body
    throws sideways S-waves behind it, head held low and level, fins folded."""
    L = 1.6
    w = lambda t, ph=0.0: math.sin(TAU * t / L - ph)
    b = {"root": {"position": lambda t: [0, GROUND + 0.3 * abs(w(t)), 0]}}
    for i, bone in enumerate(BODY):
        a = 14.0 * (0.4 if i == 0 else 1.0)
        b[bone] = {"rotation": lambda t, i=i, a=a: [0, a * w(t, 0.75 * i), 0]}
    b["neck_1"] = {"rotation": lambda t: [4, -8 * w(t, -0.5), 0]}
    b["neck_2"] = {"rotation": lambda t: [4, -5 * w(t, -0.8), 0]}
    b["head"] = {"rotation": lambda t: [-4, -4 * w(t, -1.0), 0]}
    for name, sx, i in FINS:
        b[name] = {"rotation": lambda t, sx=sx: [0, 0, -sx * 20]}
    for name, sx in WHISKERS:
        b[name] = {"rotation": lambda t, sx=sx: [6 * w(t, 1.0), sx * 30, 0]}
    for leg, foot, ph in LEGS:
        b[leg] = {"rotation": lambda t, ph=ph: [-10 + 38 * math.sin(TAU * (t / L - ph)), 0, 0]}
        b[foot] = {"rotation": lambda t, ph=ph: [10 + 22 * max(0.0, math.sin(TAU * (t / L - ph) - 1.4)), 0, 0]}
    return clip(L, b)


# The coil, joint by joint (body_1 .. body_8, tail_tip): the body laid round in a ring on the ground, the thin tail
# wrapping on round the outside, the neck rising out of the coil and the head resting on top of it.
COIL_YAW = [0, 42, 44, 44, 44, 42, 38, 34, 30]
COIL_PITCH = [0, 0, 0, 0, 0, -4, -6, -6, -4]
COIL_ROOT = (-9.0, GROUND - 0.4, 12.0)


def coil_pose(L):
    b = {"root": {"position": lambda t: list(COIL_ROOT), "rotation": lambda t: [0, 0, 0]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [COIL_PITCH[i] + 0.8 * sn(L, t, i * 0.3), COIL_YAW[i] + 0.7 * sn(L, t, i * 0.3), 0]}
    b["tail_tip"]["rotation"] = lambda t: [COIL_PITCH[8], COIL_YAW[8] + 4 * sn(L * 2, t) + 5 * bump(3.1, 0.15)(t), 0]
    b["neck_1"] = {"rotation": lambda t: [-24, -38, 0]}
    b["neck_2"] = {"rotation": lambda t: [-8, -34, 0]}
    b["head"] = {"rotation": lambda t: [30 + 1.5 * sn(L, t), -10, -8]}
    b["jaw"] = {"rotation": lambda t: [0, 0, 0]}
    b["throat"] = {"scale": lambda t: [1, 1 + 0.1 * (0.5 + 0.5 * sn(L, t)), 1]}
    b["beard"] = {"rotation": lambda t: [30, 0, 0]}
    for leg, foot, _ in LEGS:
        b[leg] = {"rotation": lambda t: [80, 0, 0]}
        b[foot] = {"rotation": lambda t: [0, 0, 0]}
    for name, sx, i in FINS:
        b[name] = {"rotation": lambda t, sx=sx: [0, 0, -sx * 22]}
    for s in CRESTS:
        b[s] = {"rotation": lambda t: [-6, 0, 0], "scale": lambda t: [0.85, 1, 0.85]}
    b["head_crest"] = {"rotation": lambda t: [12, 0, 0]}
    b["cheek_frill_right"] = {"rotation": lambda t: [0, 20, 0]}
    b["cheek_frill_left"] = {"rotation": lambda t: [0, -20, 0]}
    for name, sx in WHISKERS:
        b[name] = {"rotation": lambda t, sx=sx: [10, sx * 55, 0]}
        b[name + "_tip"] = {"rotation": lambda t, sx=sx: [0, sx * 20, 0]}
    return b


def coil():
    """At rest on the ground: coiled, breathing slowly, the tail tip twitching now and then."""
    L = 6.0
    return clip(L, coil_pose(L))


def ease(u):
    u = min(1.0, max(0.0, u))
    return u * u * (3 - 2 * u)


def blend(L, start, end, weight):
    """A clip from `start`'s frame at its own time into `end`'s first frame, each bone eased by weight(bone)(t)."""
    b = {}
    for bone in set(start) | set(end):
        for ch in set(start.get(bone, {})) | set(end.get(bone, {})):
            rest = (lambda t: [1, 1, 1]) if ch == "scale" else (lambda t: [0, 0, 0])
            s, e = start.get(bone, {}).get(ch, rest), end.get(bone, {}).get(ch, rest)
            w = weight(bone)
            b.setdefault(bone, {})[ch] = (lambda s, e, w: lambda t: [a + (c - a) * w(t) for a, c in zip(s(t), e(0.0))])(s, e, w)
    return b


def land():
    """Touching down outside the breath (played once, then the coil): the legs reach for the ground and take its
    weight, the body sags onto them, then the coil winds round from the neck back to the tail."""
    L = 2.2
    hov = lifted(flight(6.0, 3.2, paddle=10, tuck=0.7, fin=12, bob=0.8, neck_lift=6), 3)

    def weight(bone):
        if bone in BODY:
            k = BODY.index(bone) + 1
            return lambda t, k=k: ease((t - 0.7 - 0.07 * k) / 0.8)
        if bone == "root":
            return lambda t: ease((t - 0.1) / 0.8)
        if bone in ("head", "neck_1", "neck_2"):
            return lambda t: ease((t - 0.9) / 1.1)
        return lambda t: ease((t - 0.4) / 1.4)
    b = blend(L, hov, coil_pose(6.0), weight)
    reach = env(L, 0.3, 0.4, end=1.2)
    for leg, foot, _ in LEGS:
        f = b[leg]["rotation"]
        b[leg]["rotation"] = lambda t, f=f: [f(t)[0] - 70 * reach(t), 0, 0]
    rp = b["root"]["position"]
    b["root"]["position"] = lambda t: [rp(t)[0], rp(t)[1] - 1.0 * bump(0.75, 0.25)(t), rp(t)[2]]
    for name, sx, i in FINS:
        f = b[name]["rotation"]
        b[name]["rotation"] = lambda t, f=f, sx=sx: [f(t)[0], f(t)[1], f(t)[2] + sx * 30 * bump(0.6, 0.4)(t)]
    return clip(L, b, loop=False)


def death():
    """Its breath gives out: a long shudder, the head drops, the body sags and uncoils onto the ground, fins limp."""
    L = 2.8
    sag = lambda t: ease(t / 1.6)
    sh = lambda t: math.exp(-t * 2.5) * math.sin(TAU * t * 5)
    b = {"root": {"position": lambda t: [0, GROUND - 0.6 - 3 * sag(t) * 0 + 3 * (1 - sag(t)), 0], "rotation": lambda t: [0, 0, 70 * ease((t - 0.8) / 1.4)]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [0, 10 * sh(t - 0.04 * i) + 8 * sag(t) * math.sin(i * 0.9), 0]}
    b["neck_1"] = {"rotation": lambda t: [18 * sag(t), 10 * sh(t), 0]}
    b["neck_2"] = {"rotation": lambda t: [14 * sag(t), 0, 0]}
    b["head"] = {"rotation": lambda t: [18 * sag(t), 0, 14 * sh(t)]}
    b["jaw"] = {"rotation": lambda t: [22 * bump(0.6, 0.4)(t) + 10 * sag(t), 0, 0]}
    for name, sx, i in FINS:
        b[name] = {"rotation": lambda t, sx=sx: [0, 0, -sx * 30 * sag(t)]}
    for leg, foot, _ in LEGS:
        b[leg] = {"rotation": lambda t: [60 * sag(t), 0, 0]}
    for name, sx in WHISKERS:
        b[name] = {"rotation": lambda t, sx=sx: [30 * sag(t), sx * 20, 0]}
    return clip(L, b, loop="hold")


# ------------------------------------------------------------------ actions over the base pose
def eat():
    """Takes the Coral Dust: the neck curls round and back toward the rider's hand, a snap, then it chews and
    swallows, the throat bulging down the neck."""
    L = 1.6
    e = env(L, 0.25, 0.3)
    return clip(L, {"neck_1": {"rotation": lambda t: [-10 * e(t), 26 * e(t), 0]},
                    "neck_2": {"rotation": lambda t: [-14 * e(t), 34 * e(t), 0]},
                    "head": {"rotation": lambda t: [16 * e(t), 30 * e(t), 10 * e(t)]},
                    "jaw": {"rotation": lambda t: [26 * bump(0.35, 0.15)(t) + 7 * max(0.0, math.sin(TAU * t * 4)) * env(L, 0.4, 0.2, start=0.5)(t), 0, 0]},
                    "throat": {"scale": lambda t: [1 + 0.3 * bump(1.25, 0.2)(t), 1 + 0.4 * bump(1.25, 0.2)(t), 1]},
                    "cheek_frill_right": {"rotation": lambda t: [0, -14 * e(t), 0]},
                    "cheek_frill_left": {"rotation": lambda t: [0, 14 * e(t), 0]}}, loop=False)


def refuse():
    """No breath here: it turns its head away with a snort and a shake, frills flattened."""
    L = 1.2
    e = env(L, 0.15, 0.3)
    return clip(L, {"neck_2": {"rotation": lambda t: [-6 * e(t), -24 * e(t), 0]},
                    "head": {"rotation": lambda t: [-10 * e(t), -18 * e(t) + 10 * math.sin(TAU * t * 3) * e(t), 8 * math.sin(TAU * t * 3) * e(t)]},
                    "jaw": {"rotation": lambda t: [8 * bump(0.3, 0.12)(t), 0, 0]},
                    "cheek_frill_right": {"rotation": lambda t: [0, 26 * e(t), 0]},
                    "cheek_frill_left": {"rotation": lambda t: [0, -26 * e(t), 0]},
                    "head_crest": {"rotation": lambda t: [16 * e(t), 0, 0]}}, loop=False)


def tame():
    """Taken: it rears its head back high, every frill and fin flared open, a slow ripple of joy down the body to
    the tail, then a contented settle."""
    L = 3.0
    e = env(L, 0.2, 0.35)
    w = lambda t, ph: math.sin(TAU * t * 1.3 - ph)
    b = {"neck_1": {"rotation": lambda t: [-22 * e(t), 0, 0]},
         "neck_2": {"rotation": lambda t: [-18 * e(t), 0, 0]},
         "head": {"rotation": lambda t: [-12 * e(t), 0, 10 * math.sin(TAU * t * 0.9) * e(t)]},
         "jaw": {"rotation": lambda t: [14 * e(t), 0, 0]},
         "head_crest": {"rotation": lambda t: [-22 * e(t), 0, 0]},
         "cheek_frill_right": {"rotation": lambda t: [0, -30 * e(t), -12 * e(t)]},
         "cheek_frill_left": {"rotation": lambda t: [0, 30 * e(t), 12 * e(t)]}}
    for i, bone in enumerate(BODY[2:]):
        b[bone] = {"rotation": lambda t, i=i: [6 * e(t) * w(t, i * 0.7), 10 * e(t) * w(t, i * 0.7 + 1), 0]}
    for name, sx, i in FINS:
        b[name] = {"rotation": lambda t, sx=sx: [0, 0, sx * 28 * e(t)]}
    for s in CRESTS:
        b[s] = {"rotation": lambda t: [-20 * e(t), 0, 0]}
    return clip(L, b, loop=False)


def hurt():
    """Struck: a flinch away, the body jolting, frills snapping flat."""
    L = 0.6
    e = bump(0.15, 0.15)
    b = {"neck_1": {"rotation": lambda t: [-12 * e(t), 10 * e(t), 0]},
         "head": {"rotation": lambda t: [-10 * e(t), 0, 12 * e(t)]},
         "jaw": {"rotation": lambda t: [20 * e(t), 0, 0]},
         "cheek_frill_right": {"rotation": lambda t: [0, 24 * e(t), 0]},
         "cheek_frill_left": {"rotation": lambda t: [0, -24 * e(t), 0]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [0, 8 * bump(0.18 + 0.03 * i, 0.15)(t), 0]}
    return clip(L, b, loop=False)


def look_around():
    """The head swings slowly one way, holds, then the other, the crest lifting; the neck takes half of it."""
    L = 3.6
    e = env(L, 0.15, 0.2)
    look = lambda t: 40 * math.sin(TAU * t / L) * e(t)
    return clip(L, {"neck_1": {"rotation": lambda t: [-4 * e(t), look(t) * 0.25, 0]},
                    "neck_2": {"rotation": lambda t: [-4 * e(t), look(t) * 0.3, 0]},
                    "head": {"rotation": lambda t: [-4 * e(t), look(t) * 0.45, 6 * math.sin(TAU * t / L) * e(t)]},
                    "head_crest": {"rotation": lambda t: [-14 * e(t), 0, 0]},
                    "cheek_frill_right": {"rotation": lambda t: [0, -12 * e(t), 0]},
                    "cheek_frill_left": {"rotation": lambda t: [0, 12 * e(t), 0]}}, loop=False)


def shake():
    """A shake that starts at the head and runs down the whole body to the tail fan, fins and frills rattling."""
    L = 1.8
    sh = lambda t, d: (math.exp(-max(0.0, t - d) * 3.0) * math.sin(TAU * (t - d) * 4.0) if t > d else 0.0) * min(1.0, max(0.0, (t - d) * 8))
    b = {"head": {"rotation": lambda t: [0, 10 * sh(t, 0.0), 20 * sh(t, 0.0)]},
         "neck_2": {"rotation": lambda t: [0, 10 * sh(t, 0.03), 6 * sh(t, 0.03)]},
         "neck_1": {"rotation": lambda t: [0, 8 * sh(t, 0.06), 5 * sh(t, 0.06)]},
         "cheek_frill_right": {"rotation": lambda t: [0, -20 * abs(sh(t, 0.05)), 0]},
         "cheek_frill_left": {"rotation": lambda t: [0, 20 * abs(sh(t, 0.05)), 0]},
         "beard": {"rotation": lambda t: [0, 0, 30 * sh(t, 0.08)]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [0, 7 * (1 + 0.1 * i) * sh(t, 0.1 + 0.06 * i), 4 * sh(t, 0.12 + 0.06 * i)]}
    for name, sx, i in FINS:
        b[name] = {"rotation": lambda t, sx=sx, i=i: [0, 0, sx * 25 * abs(sh(t, 0.1 + 0.06 * i))]}
    return clip(L, b, loop=False)


def main():
    m = build()
    m.write()
    print("saddle seat (blocks): y %.3f, z %.3f" % SADDLE)
    write(M, {"hover": hover(), "ridden": ridden(), "glide": glide(), "rise": rise(), "descend": descend(), "slither": slither(),
              "coil": coil(), "land": land(), "death": death(), "eat": eat(), "refuse": refuse(), "tame": tame(), "hurt": hurt(),
              "look_around": look_around(), "shake": shake()})


if __name__ == "__main__":
    main()
