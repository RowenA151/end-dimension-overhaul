#!/usr/bin/env python3
"""The Stilled (Rowen 2026-12-22: "another enderman that has been further and further stabilized ... the people the
dragons regressed and eventually enslaved"): an Enderman that dragons kept where the ground never moves until its long
shape settled. It is short, broad and solid; nothing of it blinks any more. It wears the collar and chains it was given
and still carries purpur up the End Cities.

Where the Custodian is a First the city's stone grew over, this one has no purpur on its body: it is an Enderman's black
hide gone ash-violet, thick limbs, big hands worn pale with purpur dust, and the First's bone mask worn down to a brow.

Bones (front toward -z, geo +x the creature's left):
  root > pelvis > torso > chest > neck > head > jaw, brow
    chest > upper_arm_X > forearm_X > hand_X > shackle_X (X: left, right; a broken-off chain end hangs from each)
    chest > collar > chain_1 > chain_2 (the leash nobody holds) ; chest > hod (bone frame) > hod_stack (purpur in it)
    chest > load (the purpur block it carries before it, hidden unless it carries)
    pelvis > rag_front, rag_back ; pelvis > thigh_X > shin_X > foot_X
StilledRenderer hides load, and, once it is free, collar, shackles and hod.

Run from the repo root: python3 scripts/models/stilled.py (then stilled_anims.py).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from custodian import M_PURPUR_BIG
from PIL import Image

from mobgen import Material, Model, hexc, mix, where

M = "stilled"
EYE = (204, 120, 250)
DUST = (182, 138, 184)


def hide(face, x, y, w, h, rng):
    """An Enderman's hide gone ash-violet: cold dark skin with long worn grain and paler, rubbed edges."""
    c = (44, 38, 54)
    n = rng.uniform(-5, 5)
    if rng.random() < 0.10:
        n -= 9
    if (x * 7 + y // 3 * 5) % 6 == 0 and face not in ("up", "down"):
        n -= 6  # grain
    if (x in (0, w - 1) or y == 0) and w > 2 and h > 2:
        n += 9
    if y == h - 1 and h > 2:
        n -= 9
    k = 1.25 if face == "up" else 0.7 if face == "down" else 1.0
    return (c[0] * k + n, c[1] * k + n, c[2] * k + n, 255)


def dusty(strength):
    """The same hide, purpur dust ground into it toward its lower end."""
    def f(face, x, y, w, h, rng):
        r, g, b, a = hide(face, x, y, w, h, rng)
        low = 1 - where(face, x, y, w, h)[1]
        t = strength * (0.35 + 0.65 * low) * (0.55 + 0.45 * rng.random())
        return (*mix((r, g, b), DUST, t), 255)
    return f


def scarred(face, x, y, w, h, rng):
    """Its back and shoulders: rubbed pale stripes where the hod's straps sit."""
    r, g, b, a = hide(face, x, y, w, h, rng)
    if face in ("south", "up", "north") and x in (2, w - 3):
        return (*mix((r, g, b), (112, 98, 122), 0.55), 255)
    return (r, g, b, a)


def bone_px(face, x, y, w, h, rng):
    c = (196, 188, 160)
    n = rng.uniform(-9, 9) - (22 if rng.random() < 0.12 else 0)
    if y == h - 1 or x == w - 1:
        n -= 26
    k = 1.08 if face == "up" else 0.75 if face == "down" else 1.0
    return (c[0] * k + n, c[1] * k + n, c[2] * k + n, 255)


def rag(face, x, y, w, h, rng):
    """What is left of the plum tabard the First wear: faded, frayed at the hem."""
    if face in ("north", "south") and y >= h - 2 and (x * 5 + y) % 3 == 0:
        return (0, 0, 0, 0)
    n = rng.uniform(-6, 6) - (12 if x % 3 == 2 else 0)
    c = mix((84, 58, 98), (52, 40, 60), y / max(1, h - 1))
    if y == 1 and x % 2 == 0:
        c = (118, 88, 124)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


HIDE = Material((44, 38, 54), fn=hide)
ARM = Material((44, 38, 54), fn=dusty(0.45))
HAND = Material((44, 38, 54), fn=dusty(0.95))
SHIN = Material((44, 38, 54), fn=dusty(0.35))
BACK = Material((44, 38, 54), fn=scarred)
BONE = Material((196, 188, 160), fn=bone_px)
IRON = Material(hexc("727789"), var=12, edge=0.35, specks=((hexc("a9aebf"), 0.22),))
IRON_D = Material(hexc("50535f"), var=7, edge=0.25)
RAG = Material((84, 58, 98), fn=rag)
MOUTH = Material(hexc("120e18"), var=2, edge=0)
LID = Material(hexc("2a2433"), var=3, edge=0)
EYES = Material((*EYE, 255), var=0, edge=0, glow_fn=lambda f, x, y, w, h: (238, 200, 255, 255) if x in (1, 2) else (*EYE, 255),
                fn=lambda f, x, y, w, h, r: (238, 200, 255, 255) if x in (1, 2) else (*EYE, 255))


def shine(name, k=0.7):
    """What glows, once more on black: client/GlowLayer adds it full-bright, so a side turned from the light is no duller."""
    tex = "src/main/resources/assets/endoverhaul/textures/entity/"
    mask = Image.open(tex + name + "_glowmask.png").convert("RGBA")
    out = Image.new("RGB", mask.size)
    out.paste(mask.convert("RGB").point(lambda v: int(v * k)), mask=mask.getchannel("A"))
    out.save(tex + "glow/" + name + ".png")


def build():
    m = Model(M, bounds=(2, 2.6, 1.1))
    root = m.bone("root")
    pelvis = m.bone("pelvis", root, pivot=(0, 13, 0))
    pelvis.box((0, 13.2, 0), (9, 4, 6), HIDE)
    pelvis.box((0, 14.6, 0), (9.6, 1.4, 6.6), IRON_D)                   # the belt its chains hang from
    pelvis.box((0, 14.6, -3.4), (2.4, 2.2, 0.6), IRON)
    rf = m.bone("rag_front", pelvis, pivot=(0, 14, -3.4))
    rf.box((0, 9.8, -3.5), (5, 8.6, 0.4), RAG)
    rb = m.bone("rag_back", pelvis, pivot=(0, 14, 3.4))
    rb.box((0, 10.2, 3.5), (6.4, 7.8, 0.4), RAG)

    torso = m.bone("torso", pelvis, pivot=(0, 15, 0))
    torso.box((0, 17.6, 0), (9.4, 5.4, 6.2), HIDE)
    for i in range(3):                                                    # the ribs of its belly, sunk in
        torso.box((0, 15.9 + i * 1.6, -3.15), (6.4 - i * 0.4, 0.7, 0.3), Material((30, 25, 38), var=4, edge=0))
    chest = m.bone("chest", torso, pivot=(0, 20, 0))
    chest.box((0, 24.2, 0), (13, 8.6, 7.6), BACK)
    chest.box((0, 28.6, 0.9), (10, 1.6, 6.6), BACK)                      # the hump of its shoulders
    for s in (1, -1):
        chest.box((s * 3.2, 24.8, -3.95), (5.2, 5.0, 0.5), HIDE)         # slabs of chest
        chest.box((s * 4.4, 25.2, -4.35), (1.1, 8.0, 0.35), IRON_D)      # the hod's straps
        chest.box((s * 4.4, 29.6, 0.4), (1.1, 0.5, 8.4), IRON_D)

    neck = m.bone("neck", chest, pivot=(0, 28, -1.6))
    neck.box((0, 28.8, -2.2), (5, 3.4, 4.6), HIDE)
    head = m.bone("head", neck, pivot=(0, 29.6, -2.6))
    head.box((0, 33.2, -3.4), (8, 7.4, 7.6), HIDE)
    head.box((0, 36.95, -3.2), (6.4, 0.5, 6.0), HIDE)
    for s in (1, -1):
        head.box((s * 2.3, 32.9, -7.3), (2.8, 0.8, 0.4), EYES)           # an Enderman's eyes, half shut
        head.box((s * 2.3, 33.6, -7.32), (3.2, 0.8, 0.5), LID)
    brow = m.bone("brow", head, pivot=(0, 34.6, -7.0))
    brow.box((0, 34.7, -7.35), (7.0, 1.3, 0.9), BONE)                    # the First's mask, worn down to a brow...
    brow.box((0, 32.9, -7.35), (1.2, 2.5, 0.8), BONE)                    # ...and a nose bridge
    brow.box((1.7, 36.0, -6.9), (1.4, 1.6, 1.0), BONE)                   # one stump of its crown
    brow.box((-1.9, 35.6, -6.9), (1.2, 0.8, 1.0), BONE)
    jaw = m.bone("jaw", head, pivot=(0, 30.6, -0.6))
    jaw.box((0, 29.5, -3.9), (7.0, 1.5, 6.6), HIDE)
    jaw.box((0, 30.35, -4.1), (6.2, 0.3, 6.0), MOUTH)

    collar = m.bone("collar", chest, pivot=(0, 28.4, -1.6))
    for z, sz in ((-5.3, 1.0), (1.2, 1.0)):
        collar.box((0, 28.7, z), (8.4, 2.0, sz), IRON)
    for s in (1, -1):
        collar.box((s * 3.8, 28.7, -2.0), (1.0, 2.0, 5.8), IRON)
    collar.box((0, 28.3, -6.0), (2.2, 2.2, 0.8), IRON_D)
    c1 = m.bone("chain_1", collar, pivot=(0, 27.6, -6.1))
    c1.box((0, 26.7, -6.1), (1.6, 2.0, 0.6), IRON)
    c1.box((0, 25.2, -6.1), (0.6, 2.0, 1.6), IRON)
    c2 = m.bone("chain_2", c1, pivot=(0, 24.3, -6.1))
    c2.box((0, 23.6, -6.1), (1.6, 2.0, 0.6), IRON)
    c2.box((0, 22.1, -6.1), (0.6, 2.0, 1.6), IRON)
    c2.box((0, 20.8, -6.1), (1.6, 1.0, 0.6), IRON)                       # a snapped link

    hod = m.bone("hod", chest, pivot=(0, 24, 4.4))
    for s in (1, -1):
        hod.box((s * 4.2, 25.8, 4.7), (1.2, 14.6, 1.2), BONE)            # two long bones...
        hod.box((s * 4.2, 19.6, 7.6), (1.2, 1.2, 5.0), BONE)             # ...with a shelf
    for y in (22.0, 26.6, 31.4):
        hod.box((0, y, 4.7), (7.4, 0.9, 0.8), BONE)
    hod.box((0, 19.6, 9.6), (7.4, 0.9, 0.9), BONE)
    hod.box((0, 24.6, 10.45), (10.4, 0.9, 0.4), IRON_D)                  # the strap round the stack
    stack = m.bone("hod_stack", hod, pivot=(0, 20.4, 7.6))
    stack.box((0.6, 23.4, 7.7), (8, 6, 5.2), M_PURPUR_BIG)
    stack.box((-1.2, 28.4, 7.5), (6, 4, 4.8), M_PURPUR_BIG, rotation=(0, 14, 0))

    load = m.bone("load", chest, pivot=(0, 21, -8.6))
    load.box((0, 21, -9.4), (10, 10, 10), M_PURPUR_BIG)

    for s, n in ((1, "left"), (-1, "right")):
        ua = m.bone("upper_arm_" + n, chest, pivot=(s * 7.4, 26.6, 0))
        ua.box((s * 8.6, 22.4, 0), (4.2, 10.4, 4.6), HIDE)
        ua.box((s * 8.7, 26.6, 0), (4.8, 3.2, 5.4), BACK)
        fa = m.bone("forearm_" + n, ua, pivot=(s * 8.6, 17.6, 0))
        fa.box((s * 8.6, 13.2, 0), (4.6, 9.4, 4.8), ARM)
        hd = m.bone("hand_" + n, fa, pivot=(s * 8.6, 9.2, 0))
        hd.box((s * 8.6, 7.4, -0.2), (4.8, 4.0, 5.2), HAND)
        for i in range(3):
            hd.box((s * 8.6, 4.6, -1.9 + i * 1.75), (3.6, 2.4, 1.3), HAND)
        hd.box((s * 6.4, 7.0, -2.6), (1.4, 3.0, 1.4), HAND)
        sh = m.bone("shackle_" + n, fa, pivot=(s * 8.6, 10.4, 0))
        sh.box((s * 8.6, 10.5, 0), (5.4, 1.8, 5.6), IRON)
        sh.box((s * 11.4, 9.0, 0), (0.6, 2.0, 1.6), IRON)
        sh.box((s * 11.4, 7.6, 0), (1.4, 1.4, 0.6), IRON)

        th = m.bone("thigh_" + n, pelvis, pivot=(s * 2.7, 12.5, 0))
        th.box((s * 2.7, 9.6, 0), (4.6, 6.4, 5.2), HIDE)
        sn = m.bone("shin_" + n, th, pivot=(s * 2.7, 7, 0))
        sn.box((s * 2.7, 4.4, 0.1), (4.2, 5.8, 4.6), SHIN)
        sn.box((s * 2.7, 7.2, -2.3), (3.4, 2.2, 0.8), HIDE)               # knee
        ft = m.bone("foot_" + n, sn, pivot=(s * 2.7, 1.5, 0))
        ft.box((s * 2.7, 0.8, -1.0), (4.8, 1.6, 7.0), SHIN)
    return m


if __name__ == "__main__":
    build().write()
    shine(M)
