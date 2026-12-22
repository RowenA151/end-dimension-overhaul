#!/usr/bin/env python3
"""The Elder Wyrm (docs/19): its model, texture and every clip. A distinct, bigger build of the Wyrm (scripts/models/
wyrm.py): longer (a neck in two parts and sixteen short body segments), with more frills (a crest fan on the head, cheek
frills, a beard and two pairs of long whiskers, fin frills along its flanks, a dorsal crest down the back), swept
antler-horns, paler iridescent scales, and a bony saddle plate behind its neck where a rider sits.

Usage: python3 scripts/models/elder_wyrm.py   (rewrites geo/, animations/ and textures/entity/elder_wyrm*)

Units: model pixels, y up from the feet, the head toward -z. Animation conventions as wyrm.py: +X pitches a bone
nose-down (a bone pointing back lifts its tip), +Y turns it to the creature's right, +Z lifts its right side; a right
frill folds back on +Y.

The body reads as one smooth serpent rather than a row of boxes: sixteen 4px segments that take a smooth taper profile
(neighbours differ by under a pixel), each a bevelled cross-section of three cubes, reaching OVER px forward into the one
in front so the outside of a bend never opens; one belly scute per segment shingled under the one in front; a dorsal
ridge and crest frill that overlap across the joints; the scale sheen placed along the whole body. Clips are written per
Wyrm-length (8px) joint and scaled by K, so each joint turns half as far (at most ~7 degrees in flight).
Every joint of the body chain has a knuckle bone (a stub of the cross-section on the joint)
that every clip turns back by half its segment's bend, so a hard bend (the coil) reads as one smooth body.

The rider's seat: SADDLE (blocks) must match ElderWyrm.SADDLE_Y / SADDLE_Z.
"""
import colorsys
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from animlib import TAU, bump, env, fresh, sn, write  # noqa: E402
from detail_kit import eye
from mobgen import Material, Model, clamp, mix  # noqa: E402

M = "elder_wyrm"
NSEG = 16
SEG = 4.0                     # px per body segment: short, so each joint bends only a little
Z0 = -12.0                    # body_1's front joint (the neck joins here)
CY = 8.5                      # body centreline height at rest
OVER = 1.6                    # px each segment reaches forward into the one before (a sleeve that hides the joint)
# The body's cross-section along its length (u 0 at the neck, 1 at the tail fan): shoulders a little fuller than the
# neck, then one steady taper. Each segment takes the profile at its middle, so neighbours differ by under a pixel.
_PROFILE = [(0.0, 9.8, 7.8), (0.12, 10.6, 8.5), (0.25, 10.4, 8.3), (0.45, 9.2, 7.4), (0.65, 7.6, 6.2), (0.85, 5.6, 4.8),
            (1.0, 3.6, 3.2)]


def profile(u):
    for (u0, w0, h0), (u1, w1, h1) in zip(_PROFILE, _PROFILE[1:]):
        if u <= u1:
            k = (u - u0) / (u1 - u0)
            k = k * k * (3 - 2 * k)
            return w0 + (w1 - w0) * k, h0 + (h1 - h0) * k
    return _PROFILE[-1][1:]


WID = [round(profile((i + 0.5) / NSEG)[0], 2) for i in range(NSEG)]
HEI = [round(profile((i + 0.5) / NSEG)[1], 2) for i in range(NSEG)]
BODY = ["body_%d" % i for i in range(1, NSEG + 1)] + ["tail_tip"]
NECK = ["neck_1", "neck_2"]
CHAIN = BODY[1:] + NECK      # bones whose joint has a knuckle
SADDLE_TOP = CY + 4.0
FIN_SEGS = (2, 6, 10)       # segments with flank fins         # the saddle plate's underside (it rides the shoulders, body_1 and body_2)
SADDLE = (SADDLE_TOP + 1.8) / 16.0, -(Z0 + 4.0) / 16.0


# ------------------------------------------------------------------ texture
def iri(x, y, k=1.0):
    """The pale scales' sheen: lavender-white shifting toward teal and toward rose across the body."""
    s = math.sin(x * 0.55 + y * 0.35) * 0.5 + math.sin(x * 0.17 - y * 0.41 + 1.3) * 0.5
    base = (226, 220, 240)
    tint = (176, 228, 222) if s > 0 else (238, 196, 226)
    return mix(base, tint, min(1.0, abs(s) * 0.55 * k))


def scale_fn(dark=0.0, k=1.0, along=None):
    """Overlapping scales: a staggered 3x2 pattern, each scale lit at its top and shadowed along its lower rim.
    along (px from the neck) places a body segment's faces on one sheen that runs down the whole body, so the colour
    drifts smoothly from segment to segment instead of starting over on each."""
    def f(face, x, y, w, h, rng):
        if face == "down":
            return belly_px(x, y, rng)
        if along is not None and face in ("north", "south"):
            # a section's end: where it steps down to the next, a thin ring shows; give it the flank's own colour and
            # no scale pattern, so the joint reads as one more scale row rather than a seam
            c = mix(iri(along * 0.25, y * 0.6, k), (150, 138, 176), 0.08)
            if dark:
                c = mix(c, (120, 106, 150), dark)
            n = rng.uniform(-4, 4)
            return (c[0] + n, c[1] + n, c[2] + n, 255)
        row = y // 2
        gx = x
        if along is not None and face in ("east", "west"):
            # px from the neck along the flank: the scale rows run on from one section into the next
            gx = along + (w - 1 - x if face == "east" else x)
        col = (gx + (row % 2) * 1.5) / 3.0
        fx, fy = col - math.floor(col), y % 2
        if along is None:
            c = iri(x + w * 0.3, y + h * 0.2, k)
        elif face in ("east", "west"):
            c = iri(gx * 0.25, y * 0.6, k)
        else:
            c = iri(x * 0.6, (along + y) * 0.25, k)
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


def plate_fn(face, x, y, w, h, rng):
    """A belly scute: cream, a touch lighter down its middle, with a darker seam where it meets the next one."""
    c = (236, 228, 212)
    if face == "down":
        c = mix(c, (248, 242, 228), max(0.0, 0.5 - abs(x - (w - 1) / 2) / max(1, w)))
        if y == 0 or y == h - 1:
            c = mix(c, (186, 172, 166), 0.55)
    elif face in ("east", "west") and (x == 0 or x == w - 1):
        c = mix(c, (186, 172, 166), 0.4)
    n = rng.uniform(-4, 4)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


def ridge_fn(face, x, y, w, h, rng):
    """The spine's ridge: a pearl-violet bony strip, lit along its top."""
    c = (178, 162, 210) if face != "up" else (204, 192, 232)
    if (x + y) % 4 == 0:
        c = mix(c, (150, 132, 186), 0.3)
    n = rng.uniform(-4, 4)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


PLATE = Material((236, 228, 212), fn=plate_fn)
RIDGE = Material((178, 162, 210), fn=ridge_fn)
FRILL = Material((170, 200, 220), fn=frill_fn)
HORN = Material((230, 222, 200), fn=horn_fn)
SADDLE_M = Material((112, 92, 146), fn=saddle_fn)
EYE = eye((110, 236, 214), (206, 255, 246), slit=(24, 20, 44), seed=9)
TONGUE = Material((196, 114, 196), var=6, edge=0)
DARK = Material((58, 46, 80), var=4, edge=0.1)
MOUTH = Material((150, 70, 120), var=6)
TOOTH = Material((246, 240, 228), var=3, edge=0)
WHISK = Material((236, 232, 250), var=6, edge=0, fn=lambda f, x, y, w, h, r: mix((240, 236, 252), (176, 228, 222), x / max(1, w - 1)) + (255,))
CLAW = Material((70, 60, 90), var=4)


# ------------------------------------------------------------------ geometry
def bevel(w, h):
    return round(0.22 * min(w, h), 2)


def section(bone, z0, z1, w, h, cy, mat=None, inset=0.0):
    """A length of body from z0 to z1: one rounded cross-section of three cubes (wide and flat, tall and narrow, and one
    between), so the outline is a bevelled octagon rather than a box. Their ends are staggered a hair apart so no two
    end faces share a plane. inset shrinks it on every side (a knuckle sits just inside the segments it joins)."""
    mat = mat or Material((226, 220, 240), fn=scale_fn(along=z0 - Z0))
    r = bevel(w, h)
    w, h = w - 2 * inset, h - 2 * inset
    for k, (cw, ch) in enumerate(((w, h - 2 * r), (w - 2 * r, h), (w - r, h - r))):
        bone.cube((-cw / 2, cy - ch / 2, z0 + 0.03 * k), (cw, ch, z1 - z0 - 0.06 * k), mat)


# The neck's cross-section along its length, from body_1's front (Z0) to the skull's back (ZH): width, height and centre
# height ease from the shoulders' section to the joint's (JW x JH at JY), a hair inside the skull's back.
ZH = Z0 - 13.6
JW, JH, JY = 7.4, 5.8, 9.7     # just inside the skull's 7.6 x 6.0 section (centred 9.7), which sleeves over it


def neck_profile(z):
    u = min(1.0, max(0.0, (Z0 - z) / (Z0 - ZH)))
    s = u * u * (3 - 2 * u)
    w0, h0 = WID[0] - 0.2, HEI[0] - 0.2
    return w0 + (JW - w0) * s, h0 + (JH - h0) * s, CY + (JY - CY) * s


def neck_top(z):
    w, h, cy = neck_profile(z)
    return cy + h / 2


def neck_bottom(z):
    w, h, cy = neck_profile(z)
    return cy - h / 2


def along_scales(z0):
    return Material((226, 220, 240), fn=scale_fn(along=z0 - Z0))


def neck_frustum(bone, zb, zf, shrink=0.0, plates=False, t=0.6):
    """A neck bone's body as one smooth taper rather than a row of steps: from neck_profile at zb (its back) to
    neck_profile at zf (its front), less `shrink` all round, built of eight slabs on the faces of the bevelled section
    (top, bottom, the flanks and the four bevels), each tilted along the taper, round a core. No end face shows along
    its length, so the neck narrows without a single ring. The dorsal ridge runs along the top slab and, on the lower
    neck, a belly scute along the bottom one.
    Cube rotations in the geo (GeckoLib negates X and Y and mirrors x): +X lifts a cube's +z end, +Y swings it toward
    +x, and +Z turns a cube's top face toward -x."""
    L = zb - zf
    (wb, hb, yb), (wf, hf, yf) = neck_profile(zb), neck_profile(zf)
    wb, hb, wf, hf = wb - shrink, hb - shrink, wf - shrink, hf - shrink
    rb, rf = bevel(wb, hb), bevel(wf, hf)
    zm = zf + L / 2
    wm, hm, ym = (wb + wf) / 2, (hb + hf) / 2, (yb + yf) / 2
    rm = bevel(wm, hm)
    mat = along_scales(zf)
    tilt = lambda d: math.degrees(math.atan2(d, L))
    # the core, inside the slabs all along (its front half at the front's size, its back half at the middle's)
    section(bone, zf, zm + 0.2, wf - 2 * t, hf - 2 * t, (yf + ym) / 2, mat=mat)
    section(bone, zm, zb, wm - 2 * t, hm - 2 * t, (ym + yb) / 2, mat=mat)
    # each flat face: a slab the length of the bone as wide as the flat at the front, and under it a slab over the
    # back half as wide as the flat halfway, a hair lower, so the face widens toward the back with the taper
    top_f, top_b = yf + hf / 2, yb + hb / 2
    bot_f, bot_b = yf - hf / 2, yb - hb / 2
    for yo, yb_, sign in ((top_f, top_b, 1), (bot_f, bot_b, -1)):
        a = tilt(yb_ - yo)
        for z0, width, sink in ((zf, wf - 2 * rf + 0.2, 0.0), (zm, wm - 2 * rm + 0.2, 0.04)):
            y0 = yo + (yb_ - yo) * (z0 - zf) / L - sign * sink
            bone.cube((-width / 2, y0 - t if sign > 0 else y0, z0), (width, t, zb - z0), mat, rotation=(a, 0, 0), pivot=(0, y0, z0))
        if sign > 0:
            bone.cube((-0.7, yo - 0.4, zf - 0.3), (1.4, 0.9, L + 0.6), RIDGE, rotation=(a, 0, 0), pivot=(0, yo, zf))
        elif plates:
            wp = wf - 2 * rf - 0.2
            bone.cube((-wp / 2, yo - 0.45, zf - 0.3), (wp, 0.6, L + 0.6), PLATE, rotation=(a, 0, 0), pivot=(0, yo, zf))
    # the flanks: the same, their centre line rising toward the head with the section's
    rise = tilt(yb - yf)
    for sx in (1, -1):
        xf, xb = wf / 2, wb / 2
        side = tilt(xb - xf)
        for z0, height, sink in ((zf, hf - 2 * rf + 0.2, 0.0), (zm, hm - 2 * rm + 0.2, 0.04)):
            x0 = xf + (xb - xf) * (z0 - zf) / L - sink
            y0 = yf + (yb - yf) * (z0 - zf) / L
            bone.cube((x0 - t if sx > 0 else -x0, y0 - height / 2, z0), (t, height, zb - z0), mat, rotation=(rise, sx * side, 0),
                      pivot=(sx * x0, y0, z0))
        # the bevels: a slab on each, its outer face on the line through the section's corner cube
        for sy in (1, -1):
            cxf, cyf = xf - rf / 2, yf + sy * (hf / 2 - rf / 2)
            cxb, cyb = xb - rb / 2, yb + sy * (hb / 2 - rb / 2)
            d = ((cxb - cxf) + sy * (cyb - cyf)) / math.sqrt(2)
            zrot = (45 if sy > 0 else 135) * sx
            for z0, r, sink in ((zf, rf, 0.0), (zm, rm, 0.04)):
                k = (z0 - zf) / L
                cx, cy = cxf + (cxb - cxf) * k - sink * 0.7, cyf + (cyb - cyf) * k - sy * sink * 0.7
                wc = r * math.sqrt(2) + 0.1
                bone.cube((sx * cx - wc / 2, cy - t, z0), (wc, t, zb - z0), mat, rotation=(tilt(d), 0, zrot), pivot=(sx * cx, cy, z0))

def build():
    m = Model(M, density=1.0, bounds=(8, 4, 1.5))
    root = m.bone("root")
    prev = root
    for i in range(NSEG):
        z = Z0 + SEG * i
        w, h = WID[i], HEI[i]
        top, bot = CY + h / 2, CY - h / 2
        b = m.bone(BODY[i], prev, (0, CY, z))
        # each segment reaches OVER px forward into the one before, so a bend never opens a gap at the joint
        o = OVER if i else 0.0
        section(b, z - o, z + SEG + 0.15, w, h, CY)
        r = bevel(w, h)
        # its belly plate: one scute per segment, shingled a little under the plate in front
        b.cube((-(w - 2 * r) / 2 + 0.2, bot - 0.45, z - 0.9 if i else z), (w - 2 * r - 0.4, 0.6, SEG + (0.95 if i else 0.05)), PLATE)
        # the dorsal ridge: a raised strip down the spine, overlapping the next segment's so it reads as one line
        b.cube((-0.7, top - 0.4, z - 1.0 if i else z), (1.4, 0.9, SEG + (1.1 if i else 0.1)), RIDGE)
        if i:
            k = m.bone(BODY[i] + "_knuckle", b, (0, CY, z))
            kl = min(3.4, SEG - 0.4)
            section(k, z - kl / 2, z + kl / 2, min(w, WID[i - 1]), min(h, HEI[i - 1]), CY, inset=0.06)
        if 2 <= i <= NSEG - 2:
            # the dorsal crest: a fin plate on every segment, tallest over the shoulders, low toward the tail;
            s = m.bone("back_scale_%d" % i, b, (0, top, z + 0.4), rotation=(10, 0, 0))
            ch = max(1.0, 3.4 - 0.17 * i)
            # each plate reaches into the next one's, so the crest reads as one frill down the back, a bony spine on
            # every other plate
            s.cube((-0.3, top - 0.2, z - 0.3), (0.6, ch, SEG + 0.6), FRILL)
            if i % 2 == 0:
                s.cube((-0.45, top - 0.2, z + 0.2), (0.9, ch + 0.6, 0.8), HORN)
        if i in FIN_SEGS:
            # the flank fins: long thin frills that ripple when it swims
            for side, sx in (("left", 1), ("right", -1)):
                f = m.bone("fin_%s_%d" % (side, i), b, (sx * w / 2, CY + 0.5, z + 1.0), rotation=(0, 0, sx * 30))
                fl = 4.6 - 0.25 * i / 2
                f.cube((sx * w / 2 if sx > 0 else -w / 2 - fl, CY + 0.3, z + 1.6), (fl, 0.3, 5.6), FRILL)
                f.cube((sx * w / 2 if sx > 0 else -w / 2 - fl * 0.7, CY + 0.3, z + 4.8), (fl * 0.7, 0.3, 3.2), FRILL)
        prev = b
    # the tail fan
    zt = Z0 + SEG * NSEG
    t = m.bone("tail_tip", prev, (0, CY, zt))
    section(t, zt - OVER, zt + 6.0, 3.0, 2.6, CY)
    t.box((0, CY + 0.2, zt + 9.0), (0.4, 0.4, 10.0), FRILL)
    t.cube((-4.6, CY - 0.1, zt + 2.0), (4.0, 0.3, 10.0), FRILL, rotation=(0, 16, 0), pivot=(-0.6, CY, zt + 2))
    t.cube((0.6, CY - 0.1, zt + 2.0), (4.0, 0.3, 10.0), FRILL, rotation=(0, -16, 0), pivot=(0.6, CY, zt + 2))
    t.cube((-0.2, CY + 0.9, zt + 0.5), (0.4, 2.2, 8.0), FRILL)
    k = m.bone("tail_tip_knuckle", t, (0, CY, zt))
    section(k, zt - 1.4, zt + 1.4, 3.0, 2.6, CY, inset=0.06)

    # the saddle plate on the shoulders (body_1 and body_2), with a raised pommel frill in front and flaps down the sides
    b1 = "body_1"
    sz = Z0 + 4.0
    top = SADDLE_TOP
    s = m.bone("saddle", b1, (0, top, sz))
    s.cube((-4.0, top - 0.2, sz - 3.6), (8.0, 1.4, 7.2), SADDLE_M)
    s.cube((-3.0, top + 1.0, sz - 3.9), (6.0, 1.6, 1.0), SADDLE_M)        # pommel
    s.cube((-2.6, top + 1.0, sz + 3.0), (5.2, 1.0, 1.0), SADDLE_M)        # cantle
    s.cube((-5.6, top - 3.4, sz - 2.6), (1.3, 3.6, 5.2), SADDLE_M)        # side flaps
    s.cube((4.3, top - 3.4, sz - 2.6), (1.3, 3.6, 5.2), SADDLE_M)
    s.cube((-1.6, top + 2.4, sz - 4.0), (3.2, 2.4, 0.5), FRILL, rotation=(-15, 0, 0))  # the frill the rider holds

    # legs: fore under the shoulders, hind under the hips, small and clawed (it paddles in the air, rows itself along
    # the ground)
    for leg, zc, scale in (("foreleg", Z0 + 11.0, 1.0), ("hindleg", Z0 + 43.0, 0.9)):
        seg = int((zc - Z0) // SEG)
        for side, sx in (("left", 1), ("right", -1)):
            x = sx * (WID[seg] / 2 - 0.6)
            up = m.bone("%s_%s" % (leg, side), BODY[seg], (x, CY - 1.0, zc))
            up.box((x + sx * 0.6, CY - 3.0, zc), (2.2 * scale, 4.4 * scale, 2.4 * scale), SCALES_DIM)
            ft = m.bone("%s_foot_%s" % (leg, side), up, (x + sx * 0.6, CY - 4.8, zc))
            ft.box((x + sx * 0.6, CY - 6.6, zc - 0.2), (1.9 * scale, 3.6 * scale, 2.0 * scale), SCALES_DIM)
            for c in (-0.6, 0.0, 0.6):
                ft.box((x + sx * 0.6 + c, CY - 8.2, zc - 1.6), (0.4, 0.5, 1.2), CLAW)

    # the neck, in two parts, rising a little toward the head: each part one smooth taper (neck_frustum) following
    # neck_profile from the shoulders' cross-section down to the skull's back, each reaching a little back into the one
    # behind it, so the neck narrows without a ring or step
    zn = Z0 - 7.0
    zh = zn - 6.6
    hy = CY + 0.8
    n1 = m.bone("neck_1", b1, (0, CY, Z0))
    neck_frustum(n1, Z0 + OVER, zn, plates=True)
    k = m.bone("neck_1_knuckle", n1, (0, CY, Z0))
    w, hh, cy = neck_profile(Z0)
    section(k, Z0 - 1.7, Z0 + 1.7, w, hh, cy, inset=0.12)
    top = neck_top(Z0 - 6.0)
    s = m.bone("neck_crest_1", n1, (0, top, Z0 - 6.0), rotation=(14, 0, 0))
    s.cube((-0.3, top - 0.2, Z0 - 6.4), (0.6, 3.0, 6.0), FRILL)
    s.cube((-0.45, top - 0.2, Z0 - 6.6), (0.9, 3.6, 1.0), HORN)
    w, hh, c2 = neck_profile(zn)
    n2 = m.bone("neck_2", n1, (0, CY + 0.4, zn))
    neck_frustum(n2, zn + OVER, zh - 0.6, shrink=0.1)
    k = m.bone("neck_2_knuckle", n2, (0, CY + 0.4, zn))
    section(k, zn - 1.7, zn + 1.7, w, hh, c2, inset=0.12)
    top = neck_top(zn - 5.6)
    s = m.bone("neck_crest_2", n2, (0, top, zn - 5.6), rotation=(18, 0, 0))
    s.cube((-0.3, top - 0.2, zn - 6.0), (0.6, 2.6, 5.6), FRILL)
    # the throat: a soft dewlap under the neck's front half, reaching forward under the jaw's fairing
    th = m.bone("throat", n2, (0, CY - 3.0, zn - 3.0))
    for z0, z1 in ((zn - 3.4, zn + 0.2), (zh - 0.8, zn - 3.0)):
        yb = neck_bottom((z0 + z1) / 2)
        th.cube((-2.2, yb - 0.5, z0), (4.4, 1.4, z1 - z0), BELLY)

    # the head: long skull and snout, heavy brows, glowing eyes, swept antler-horns, crest fan, frills, whiskers, beard.
    # The skull is the body's rounded section too, the neck's own front cross-section a hair larger, and sleeves back
    # over the neck's last length; a collar of scales round the skull's back laps over the neck behind it, and a fairing under the skull's back runs from the jaw into the throat, so the neck
    # flows into the head from every side and the join stays covered while the head turns, nods and bites.
    h = m.bone("head", n2, (0, JY, zh))
    section(h, zh - 7.4, zh + 1.8, 7.6, 6.0, JY, mat=along_scales(zh - 7.4))           # skull, its back over the neck
    h.cube((-2.3, hy - 3.5, zh - 2.8), (4.6, 1.3, 4.4), BELLY)                          # jaw-to-throat fairing
    h.cube((-1.7, hy - 3.8, zh - 2.4), (3.4, 0.5, 3.6), BELLY)
    # the collar: a thin shell of pearl-violet bony scales (the dorsal ridge's) round the skull's back, lapping over
    # the neck's last length and lifting a little at its rear edge, so a turn or a nod never opens the join
    col = m.bone("collar", h, (0, JY, zh))
    ct, cz, cl, th_ = JY + 3.0, zh + 0.4, 2.8, 0.35
    cmat = RIDGE
    col.cube((-2.6, ct, cz), (5.2, th_, cl), cmat, rotation=(4, 0, 0), pivot=(0, ct, cz))
    for sx in (1, -1):
        xo = 3.8
        col.cube((xo if sx > 0 else -xo - th_, JY - 1.8, cz), (th_, 3.6, cl), cmat, rotation=(0, sx * 4, 0), pivot=(sx * xo, JY, cz))
        # the bevelled corners: a plate laid on each, its inner face on the line through the skull's corner cube
        for sy in (1, -1):
            px, py = sx * 3.14, JY + sy * 2.34
            col.cube((px - 1.1, py, cz), (2.2, th_, cl), cmat, rotation=(4, 0, (45 if sy > 0 else 135) * sx), pivot=(px, py, cz))
    section(h, zh - 13.4, zh - 7.0, 5.6, 3.8, hy + 0.1, mat=along_scales(zh - 13.4))         # snout
    h.cube((-1.9, hy + 1.6, zh - 12.8), (3.8, 0.8, 5.2), SCALES_DIM)            # ridge of the snout
    h.cube((-4.1, hy + 1.6, zh - 7.6), (2.6, 1.3, 4.0), SCALES_DIM)             # brows
    h.cube((1.5, hy + 1.6, zh - 7.6), (2.6, 1.3, 4.0), SCALES_DIM)
    for side, sx in (("left", 1), ("right", -1)):                               # eyes, on bones of their own so they can shut
        e = m.bone("eye_%s" % side, h, (sx * 3.8, hy + 0.7, zh - 5.6))
        e.cube((3.6 if sx > 0 else -4.1, hy - 0.1, zh - 6.9), (0.5, 1.7, 2.8), EYE)
    h.cube((-1.5, hy - 0.9, zh - 14.5), (3.0, 2.0, 1.3), SCALES_DIM)            # a narrower nose before the blunt snout
    h.cube((-1.1, hy + 0.9, zh - 14.2), (2.2, 0.6, 2.6), RIDGE, rotation=(10, 0, 0), pivot=(0, hy + 1.2, zh - 12.6))
    for sx in (1, -1):
        h.cube((1.5 if sx > 0 else -2.0, hy - 2.4, zh - 13.9), (0.5, 1.6, 0.6), TOOTH)
    h.cube((-1.3, hy + 0.1, zh - 14.7), (0.7, 0.6, 0.4), DARK)                  # nostrils
    h.cube((0.6, hy + 0.1, zh - 14.7), (0.7, 0.6, 0.4), DARK)
    for side, sx in (("left", 1), ("right", -1)):
        hb = m.bone("horn_%s" % side, h, (sx * 2.6, hy + 2.6, zh - 3.0), rotation=(28, sx * 18, 0))
        x0 = sx * 2.6 - 0.8
        hb.cube((x0, hy + 2.2, zh - 3.0), (1.6, 1.6, 6.0), HORN)
        hb.cube((x0 + 0.2, hy + 2.4, zh + 2.6), (1.2, 1.2, 4.6), HORN, rotation=(16, 0, 0), pivot=(x0 + 0.8, hy + 3.0, zh + 2.6))
        hb.cube((x0 + 0.35, hy + 3.65, zh + 6.6), (0.9, 0.9, 3.6), HORN, rotation=(34, 0, 0), pivot=(x0 + 0.8, hy + 4.1, zh + 6.9))
        hb.cube((x0 + 0.3, hy + 3.2, zh + 0.6), (1.0, 2.8, 1.0), HORN, rotation=(-20, 0, 0), pivot=(x0 + 0.8, hy + 3.2, zh + 1.0))  # tine
        cf = m.bone("cheek_frill_%s" % side, h, (sx * 3.8, hy, zh - 2.0))
        for j, (dy, ln) in enumerate(((1.4, 5.2), (0.0, 6.2), (-1.4, 4.8))):
            cf.cube((sx * 3.8 - 0.2, hy + dy - 0.6, zh - 2.4), (0.4, 1.4, ln), FRILL,
                    rotation=(12 - j * 12, sx * 30, 0), pivot=(sx * 3.8, hy + dy, zh - 2.4))
        for j, (yy, zz, ln, tilt) in enumerate(((hy - 1.0, zh - 12.6, 6.0, 20), (hy - 0.4, zh - 10.4, 4.6, 8))):
            wb = m.bone("whisker_%s%s" % (side, "" if j == 0 else "_2"), h, (sx * 2.8, yy, zz))
            xw = sx * 2.8 if sx > 0 else sx * 2.8 - ln
            wb.cube((xw, yy - 0.2, zz - 0.2), (ln, 0.4, 0.4), WHISK, rotation=(0, 0, sx * tilt), pivot=(sx * 2.8, yy, zz))
            w2 = m.bone("whisker_%s%s_tip" % (side, "" if j == 0 else "_2"), wb,
                        (sx * (2.8 + ln * math.cos(math.radians(tilt))), yy - ln * math.sin(math.radians(tilt)), zz))
            x2, y2 = w2.pivot[0], w2.pivot[1]
            w2.cube((x2 if sx > 0 else x2 - ln * 0.8, y2 - 0.15, zz - 0.15), (ln * 0.8, 0.3, 0.3), WHISK,
                    rotation=(0, 0, sx * tilt * 1.6), pivot=(x2, y2, zz))
    cr = m.bone("head_crest", h, (0, hy + 3.4, zh - 4.0))
    for j, ang in enumerate((-30, -15, 0, 15, 30)):
        ln = 6.5 - abs(j - 2) * 1.0
        cr.cube((-0.25, hy + 3.0, zh - 4.0), (0.5, 0.6, ln), FRILL, rotation=(40 - abs(j - 2) * 6, ang, 0), pivot=(0, hy + 3.2, zh - 4.0))
    cr.cube((-0.2, hy + 3.2, zh - 4.2), (0.4, 1.6, 6.0), FRILL, rotation=(30, 0, 0), pivot=(0, hy + 3.2, zh - 4.0))
    j = m.bone("jaw", h, (0, hy - 1.6, zh - 1.0))
    j.cube((-2.6, hy - 3.6, zh - 13.0), (5.2, 1.8, 11.6), SCALES_DIM)
    j.cube((-2.2, hy - 1.9, zh - 12.6), (4.4, 0.3, 10.6), MOUTH)
    for zz in (-12.4, -10.2, -8.0):
        j.cube((2.0, hy - 1.9, zh + zz), (0.4, 0.8, 0.5), TOOTH)
        j.cube((-2.4, hy - 1.9, zh + zz), (0.4, 0.8, 0.5), TOOTH)
    tg = m.bone("tongue", j, (0, hy - 1.6, zh - 4.0))    # a forked tongue, inside the mouth until a clip slides it out
    tg.cube((-0.5, hy - 1.62, zh - 11.8), (1.0, 0.3, 7.0), TONGUE)
    for sx in (1, -1):
        tg.cube((0 if sx > 0 else -0.5, hy - 1.6, zh - 13.7), (0.5, 0.26, 2.2), TONGUE, rotation=(0, -16 * sx, 0), pivot=(0, hy - 1.5, zh - 11.7))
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
FINS = [("fin_%s_%d" % (s, i), sx, i) for i in FIN_SEGS for s, sx in (("left", 1), ("right", -1))]
# the dorsal crest plates and where each sits along the body, in segments (the neck's ahead of body_1)
CRESTS = [("neck_crest_1", -1.0), ("neck_crest_2", -2.0)] + [("back_scale_%d" % i, i) for i in range(2, NSEG - 1)]
# The body has twice as many joints as the Wyrm's, each half as long: a wave written per old segment (amplitude per
# joint, phase lag per joint) is halved per joint, so the body takes the same curve spread over twice the joints and
# no joint turns more than about 7 degrees in flight.
K = 8.0 / NSEG
WHISKERS = [("whisker_left", 1), ("whisker_right", -1), ("whisker_left_2", 1), ("whisker_right_2", -1)]


def flight(L, amp, beats=1, lag=0.55, grow=0.1, vert=0.2, neck_lift=0.0, head_pitch=0.0, paddle=0.0, tuck=1.0, fin=10.0,
           jaw=1.5, bob=0.6, whisk=9.0, crest=6.0, frill_back=0.0, root_pitch=0.0, throat=0.08):
    """The elder's swimming flight: one slow wave from the neck down to the tail fan, growing as it goes, the head held
    level against it; flank fins rippling after the wave, the dorsal crest lifting as the crest of the wave passes,
    whiskers and beard trailing; legs tucked along the belly (tuck 1) or paddling (paddle, degrees)."""
    w = lambda t, ph=0.0: math.sin(TAU * beats * t / L - ph)
    b = {"root": {"position": lambda t: [0, bob * w(t, 1.5), 0], "rotation": lambda t: [root_pitch, 0, 0]}}
    for i, bone in enumerate(BODY):
        a = amp * K * (1 + grow * K * i) * (0.5 if i == 0 else 1.0)
        b[bone] = {"rotation": lambda t, i=i, a=a: [vert * a * w(t, lag * K * i + 1.6), a * w(t, lag * K * i), 0]}
    b["neck_1"] = {"rotation": lambda t: [-neck_lift * 0.5 + 0.25 * vert * amp * w(t, 1.0), -0.45 * amp * w(t, -0.4), 0]}
    b["neck_2"] = {"rotation": lambda t: [-neck_lift * 0.5 + 0.2 * vert * amp * w(t, 0.7), -0.3 * amp * w(t, -0.6), 0]}
    b["head"] = {"rotation": lambda t: [head_pitch + neck_lift * 0.8 + 0.12 * amp * w(t, 0.6), -0.2 * amp * w(t, -0.2), 0]}
    b["jaw"] = {"rotation": lambda t: [jaw * (1 + math.sin(TAU * t / L - 0.8)), 0, 0]}
    b["throat"] = {"scale": lambda t: [1, 1 + throat * (0.5 + 0.5 * math.sin(TAU * t / L - 0.8)), 1]}
    b["beard"] = {"rotation": lambda t: [8 + 0.6 * whisk * w(t, 1.8), 0, 0.4 * whisk * w(t, 2.2)]}
    for name, sx, i in FINS:
        b[name] = {"rotation": lambda t, sx=sx, i=i: [fin * 0.3 * w(t, lag * K * i + 2.2), 0, sx * fin * w(t, lag * K * i + 1.0)]}
    for s, idx in CRESTS:
        b[s] = {"rotation": lambda t, idx=idx: [-crest * max(0.0, w(t, lag * K * max(0.0, idx) + 0.9)), 0, 0]}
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


# ------------------------------------------------------------------ the face
def lids(b, shut):
    """Eyes shut by shut(t) (0 open .. 1 shut); the life layer's blinks go on top."""
    for side in ("left", "right"):
        b["eye_" + side] = {"scale": lambda t: [1, 1 - 0.86 * min(1.0, max(0.0, shut(t))), 1]}
    return b


def awake(b):
    """Eyes held open: for clips that play over the coil, which shuts them."""
    return lids(b, lambda t: 0.0)


def flick(b, out, reach, jaw=None):
    """The forked tongue slid out by out(t) (0 in the mouth .. 1 out, quivering up and down), the jaw parting for it."""
    b["tongue"] = {"position": lambda t: [0, 0, -reach * out(t)],
                   "rotation": lambda t: [out(t) * (4 + 11 * math.sin(TAU * t * 7)), 0, 0]}
    f = b.get("jaw", {}).get("rotation", lambda t: [0, 0, 0])
    b["jaw"] = {"rotation": lambda t: [f(t)[0] + 7 * out(t), 0, 0]}
    return b


def tastes(*at):
    """Tongue flicks at the given times: out quickly, a quiver, back in."""
    return lambda t: sum(env(0.55, 0.2, 0.25, start=a, end=a + 0.55)(t) for a in at)


def hover():
    """Hanging in the air: a slow lazy wave, legs half tucked and paddling, fins fanning, throat swelling with breath."""
    L = 6.0
    b = flight(L, 3.2, paddle=10, tuck=0.7, fin=12, jaw=1.4, bob=0.8, whisk=8, crest=5, neck_lift=6, throat=0.12)
    return clip(L, lifted(flick(b, tastes(1.8, 2.5), 5.0), 3))


def ridden():
    """Hovering with a rider: the shoulders held steady under the saddle, the wave only behind them, neck raised and
    head forward, alert; the legs tucked."""
    L = 5.0
    b = flight(L, 3.6, paddle=4, tuck=0.95, fin=10, jaw=0.8, bob=0.35, whisk=7, crest=4, neck_lift=14, head_pitch=4)
    for bone in BODY[:4]:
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
        a = 14.0 * K * (0.4 if i == 0 else 1.0)
        b[bone] = {"rotation": lambda t, i=i, a=a: [0, a * w(t, 0.75 * K * i), 0]}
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
# Written per Wyrm-length joint (8px apart) and spread over the elder's 4px joints, each taking half the turn.
_COIL_YAW8 = [0, 42, 44, 44, 44, 42, 38, 34, 30]
_COIL_PITCH8 = [0, 0, 0, 0, 0, -4, -6, -6, -4]


def _per_joint(vals):
    out = []
    for j in range(NSEG + 1):
        x = j * K
        i0 = min(int(x), len(vals) - 2)
        v = vals[i0] + (vals[i0 + 1] - vals[i0]) * (x - i0)
        out.append(0.0 if j == 0 else v * K)
    return out


COIL_YAW = _per_joint(_COIL_YAW8)
COIL_PITCH = _per_joint(_COIL_PITCH8)
COIL_ROOT = (-9.0, GROUND - 0.4, 12.0)


def coil_pose(L):
    b = {"root": {"position": lambda t: list(COIL_ROOT), "rotation": lambda t: [0, 0, 0]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [COIL_PITCH[i] + 0.4 * sn(L, t, i * 0.15), COIL_YAW[i] + 0.35 * sn(L, t, i * 0.15), 0]}
    b["tail_tip"]["rotation"] = lambda t: [COIL_PITCH[NSEG], COIL_YAW[NSEG] + 4 * sn(L * 2, t) + 5 * bump(3.1, 0.15)(t), 0]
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
    for s, _ in CRESTS:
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
    return clip(L, lids(coil_pose(L), lambda t: 0.9))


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
            return lambda t, k=k: ease((t - 0.7 - 0.07 * K * k) / 0.8)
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
    return clip(L, lids(b, lambda t: 0.9 * ease((t - 1.5) / 0.6)), loop=False)


def death():
    """Its breath gives out: a long shudder, the head drops, the body sags and uncoils onto the ground, fins limp."""
    L = 2.8
    sag = lambda t: ease(t / 1.6)
    sh = lambda t: math.exp(-t * 2.5) * math.sin(TAU * t * 5)
    b = {"root": {"position": lambda t: [0, GROUND - 0.6 - 3 * sag(t) * 0 + 3 * (1 - sag(t)), 0], "rotation": lambda t: [0, 0, 70 * ease((t - 0.8) / 1.4)]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [0, K * (10 * sh(t - 0.04 * K * i) + 8 * sag(t) * math.sin(i * K * 0.9)), 0]}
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
    return clip(L, lids(b, lambda t: ease((t - 1.0) / 1.2)), loop="hold")


# ------------------------------------------------------------------ actions over the base pose
def eat():
    """Takes the Coral Dust: the neck curls round and back toward the rider's hand, a snap, then it chews and
    swallows, the throat bulging down the neck."""
    L = 1.6
    e = env(L, 0.25, 0.3)
    return clip(L, awake({"neck_1": {"rotation": lambda t: [-10 * e(t), 26 * e(t), 0]},
                    "neck_2": {"rotation": lambda t: [-14 * e(t), 34 * e(t), 0]},
                    "head": {"rotation": lambda t: [16 * e(t), 30 * e(t), 10 * e(t)]},
                    "jaw": {"rotation": lambda t: [26 * bump(0.35, 0.15)(t) + 7 * max(0.0, math.sin(TAU * t * 4)) * env(L, 0.4, 0.2, start=0.5)(t), 0, 0]},
                    "throat": {"scale": lambda t: [1 + 0.3 * bump(1.25, 0.2)(t), 1 + 0.4 * bump(1.25, 0.2)(t), 1]},
                    "cheek_frill_right": {"rotation": lambda t: [0, -14 * e(t), 0]},
                    "cheek_frill_left": {"rotation": lambda t: [0, 14 * e(t), 0]}}), loop=False)


def refuse():
    """No breath here: it turns its head away with a snort and a shake, frills flattened."""
    L = 1.2
    e = env(L, 0.15, 0.3)
    return clip(L, awake({"neck_2": {"rotation": lambda t: [-6 * e(t), -24 * e(t), 0]},
                    "head": {"rotation": lambda t: [-10 * e(t), -18 * e(t) + 10 * math.sin(TAU * t * 3) * e(t), 8 * math.sin(TAU * t * 3) * e(t)]},
                    "jaw": {"rotation": lambda t: [8 * bump(0.3, 0.12)(t), 0, 0]},
                    "cheek_frill_right": {"rotation": lambda t: [0, 26 * e(t), 0]},
                    "cheek_frill_left": {"rotation": lambda t: [0, -26 * e(t), 0]},
                    "head_crest": {"rotation": lambda t: [16 * e(t), 0, 0]}}), loop=False)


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
    for i, bone in enumerate(BODY[4:]):
        b[bone] = {"rotation": lambda t, i=i: [K * 6 * e(t) * w(t, K * i * 0.7), K * 10 * e(t) * w(t, K * i * 0.7 + 1), 0]}
    for name, sx, i in FINS:
        b[name] = {"rotation": lambda t, sx=sx: [0, 0, sx * 28 * e(t)]}
    for s, _ in CRESTS:
        b[s] = {"rotation": lambda t: [-20 * e(t), 0, 0]}
    return clip(L, lids(b, lambda t: 0.8 * bump(2.2, 0.6)(t)), loop=False)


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
        b[bone] = {"rotation": lambda t, i=i: [0, K * 8 * bump(0.18 + 0.03 * K * i, 0.15)(t), 0]}
    return clip(L, lids(b, e), loop=False)


def look_around():
    """The head swings slowly one way, holds, then the other, the crest lifting; the neck takes half of it."""
    L = 3.6
    e = env(L, 0.15, 0.2)
    look = lambda t: 40 * math.sin(TAU * t / L) * e(t)
    return clip(L, flick(awake({"neck_1": {"rotation": lambda t: [-4 * e(t), look(t) * 0.25, 0]},
                    "neck_2": {"rotation": lambda t: [-4 * e(t), look(t) * 0.3, 0]},
                    "head": {"rotation": lambda t: [-4 * e(t), look(t) * 0.45, 6 * math.sin(TAU * t / L) * e(t)]},
                    "head_crest": {"rotation": lambda t: [-14 * e(t), 0, 0]},
                    "cheek_frill_right": {"rotation": lambda t: [0, -12 * e(t), 0]},
                    "cheek_frill_left": {"rotation": lambda t: [0, 12 * e(t), 0]}}), tastes(0.85, 2.5), 5.0), loop=False)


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
        b[bone] = {"rotation": lambda t, i=i: [0, K * 7 * (1 + 0.1 * K * i) * sh(t, 0.1 + 0.06 * K * i), K * 4 * sh(t, 0.12 + 0.06 * K * i)]}
    for name, sx, i in FINS:
        b[name] = {"rotation": lambda t, sx=sx, i=i: [0, 0, sx * 25 * abs(sh(t, 0.1 + 0.06 * K * i))]}
    return clip(L, lids(b, env(L, 0.08, 0.3, end=1.0)), loop=False)


def main():
    m = build()
    m.write()
    print("saddle seat (blocks): y %.3f, z %.3f" % SADDLE)
    write(M, {"hover": hover(), "ridden": ridden(), "glide": glide(), "rise": rise(), "descend": descend(), "slither": slither(),
              "coil": coil(), "land": land(), "death": death(), "eat": eat(), "refuse": refuse(), "tame": tame(), "hurt": hurt(),
              "look_around": look_around(), "shake": shake()})


if __name__ == "__main__":
    main()
