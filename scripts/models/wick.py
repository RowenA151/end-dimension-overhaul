#!/usr/bin/env python3
"""The Wick (Rowen 2026-12-22, picked from three ideas: "a kept light: small, gentle, leads the way"): one of the
Enderman-kin the dragons keep in the End Cities, hollowed out to hold a light. Where its chest was there is a cage of its
own ribs with a white flame in it, shut by a little iron door whose latch is on the outside. It wears a lamp's iron cap
and carries a second light on a pole, for whoever it walks before.

Bones (front toward -z, geo +x the creature's left):
  root > pelvis > spine > chest > neck > head > cap, lid_X
    chest > flame > flame_tip ; chest > door (hinged at its left, the latch at its right) > latch
    chest > upper_arm_X > forearm_X > hand_X ; hand_right > pole > lamp_1 > lamp_2 (they hang from the pole's tip)
    pelvis > thigh_X > shin_X > foot_X ; shin_left > shackle > chain_1 > chain_2 ; pelvis > rag_front, rag_back
WickRenderer hides door, shackle once it is free.

Run from the repo root: python3 scripts/models/wick.py (then wick_anims.py).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mobgen import Material, Model, mix
from stilled import BONE, EYES, HAND, HIDE, IRON, IRON_D, LID, RAG, SHIN, shine

M = "wick"


def flame(face, x, y, w, h, rng):
    """White at its heart, the End's lilac toward its edges."""
    edge = 1.0 if x in (0, w - 1) and w > 2 else 0.0
    t = 0.55 * edge + (0.25 if rng.random() < 0.2 else 0)
    return (*mix((255, 252, 255), (226, 186, 250), t), 255)


FLAME = Material((255, 250, 255, 255), fn=flame, glow_fn=lambda f, x, y, w, h: (*(int(v) for v in mix((255, 252, 255), (226, 186, 250), 0.5 if x in (0, w - 1) and w > 2 else 0)), 255))
INSIDE = Material((92, 76, 108), var=6, edge=0.1)  # the hollow behind the flame, lit by it


def build():
    m = Model(M, bounds=(2, 2.4, 1.0))
    root = m.bone("root")
    pelvis = m.bone("pelvis", root, pivot=(0, 11.4, 0))
    pelvis.box((0, 11.4, 0), (5, 2.6, 4), HIDE)
    pelvis.box((0, 12.4, 0), (5.6, 0.9, 4.6), IRON_D)
    rf = m.bone("rag_front", pelvis, pivot=(0, 12, -2.4))
    rf.box((0, 8.9, -2.5), (3.4, 6.2, 0.3), RAG)
    rb = m.bone("rag_back", pelvis, pivot=(0, 12, 2.4))
    rb.box((0, 8.4, 2.5), (4.4, 7.2, 0.3), RAG)

    spine = m.bone("spine", pelvis, pivot=(0, 12.6, 1.4))
    spine.box((0, 13.4, 1.4), (2.2, 2.4, 2.2), HIDE)
    chest = m.bone("chest", spine, pivot=(0, 14.2, 1.0))
    chest.box((0, 14.7, 0), (7, 1.4, 6), BONE)                            # the cage's floor...
    chest.box((0, 22.9, 0.2), (8.2, 1.8, 6.0), HIDE)                      # ...its roof, the shoulders
    chest.box((0, 18.8, 2.5), (3.4, 6.6, 1.0), INSIDE)
    chest.box((0, 18.8, 3.3), (1.6, 7.4, 1.0), HIDE)                      # backbone
    for y in (16.4, 18.8, 21.2):
        chest.box((0, y, 3.95), (1.0, 1.0, 0.6), BONE)
    for s in (1, -1):
        for z in (-2.6, -0.4, 1.8):
            chest.box((s * 3.1, 18.7, z), (0.8, 6.8, 0.8), BONE)          # ribs grown straight, as bars
        chest.box((s * 3.15, 18.7, -0.4), (0.6, 0.6, 5.0), BONE)
    fl = m.bone("flame", chest, pivot=(0, 15.6, -0.2))
    fl.box((0, 15.7, -0.2), (3.4, 0.7, 3.4), IRON)
    fl.box((0, 17.8, -0.2), (2.4, 3.6, 2.4), FLAME)
    ft = m.bone("flame_tip", fl, pivot=(0, 19.4, -0.2))
    ft.box((0, 20.2, -0.2), (1.4, 1.8, 1.4), FLAME)
    door = m.bone("door", chest, pivot=(2.7, 18.7, -2.9))
    for x in (2.3, 0.0, -2.3):
        door.box((x, 18.7, -3.0), (0.6, 6.4, 0.6), IRON)
    for y in (16.2, 21.2):
        door.box((0, y, -3.05), (5.4, 0.7, 0.5), IRON_D)
    latch = m.bone("latch", door, pivot=(-2.5, 18.7, -3.3))
    latch.box((-2.5, 18.7, -3.45), (1.6, 1.6, 0.6), IRON)
    latch.box((-2.5, 17.5, -3.5), (0.6, 1.2, 0.4), IRON_D)

    neck = m.bone("neck", chest, pivot=(0, 23.6, 0))
    neck.box((0, 24.2, -0.1), (2.6, 1.8, 2.6), HIDE)
    head = m.bone("head", neck, pivot=(0, 24.8, -0.2))
    head.box((0, 28.0, -0.5), (7.2, 6.4, 7.0), HIDE)
    head.box((0, 25.1, -0.9), (5.0, 0.6, 5.4), HIDE)                      # a small closed jaw
    for s, n in ((1, "left"), (-1, "right")):
        head.box((s * 1.95, 27.6, -4.05), (2.6, 1.8, 0.3), EYES)          # rounder than an Enderman's: it is gentle
        lid = m.bone("lid_" + n, head, pivot=(s * 1.95, 28.7, -4.1))
        lid.box((s * 1.95, 28.75, -4.15), (3.0, 0.7, 0.5), LID)
    cap = m.bone("cap", head, pivot=(0, 31.0, -0.5))
    cap.box((0, 31.6, -0.5), (9.0, 0.9, 9.0), IRON)
    cap.box((0, 32.5, -0.5), (6.2, 1.0, 6.2), IRON_D)
    cap.box((0, 33.4, -0.5), (3.4, 0.9, 3.4), IRON)
    cap.box((0, 34.6, -0.5), (1.6, 1.6, 0.6), IRON)                       # the ring it would hang by

    for s, n in ((1, "left"), (-1, "right")):
        ua = m.bone("upper_arm_" + n, chest, pivot=(s * 4.6, 22.8, 0.2))
        ua.box((s * 5.1, 18.9, 0.2), (2.0, 9.0, 2.2), HIDE)
        fa = m.bone("forearm_" + n, ua, pivot=(s * 5.1, 14.6, 0.2))
        fa.box((s * 5.1, 10.9, 0.2), (1.9, 7.8, 2.0), HIDE)
        fa.box((s * 5.1, 13.2, 0.2), (2.4, 1.0, 2.5), IRON_D)
        hd = m.bone("hand_" + n, fa, pivot=(s * 5.1, 7.2, 0.2))
        hd.box((s * 5.1, 6.4, 0.1), (2.3, 2.0, 2.5), HAND)
        for i in range(2):
            hd.box((s * 5.1, 4.8, -0.6 + i * 1.4), (1.7, 1.8, 0.9), HAND)

        th = m.bone("thigh_" + n, pelvis, pivot=(s * 1.6, 11, 0))
        th.box((s * 1.6, 8.5, 0), (2.2, 5.4, 2.6), HIDE)
        sn = m.bone("shin_" + n, th, pivot=(s * 1.6, 6.0, 0))
        sn.box((s * 1.6, 3.7, 0.1), (2.0, 5.0, 2.3), SHIN)
        ft = m.bone("foot_" + n, sn, pivot=(s * 1.6, 1.2, 0))
        ft.box((s * 1.6, 0.6, -0.7), (2.6, 1.2, 4.2), SHIN)
    pole = m.bone("pole", "hand_right", pivot=(-5.1, 6.0, 0.2))
    pole.box((-5.1, 6.0, -5.0), (0.9, 0.9, 20.0), IRON_D)
    pole.box((-5.1, 6.0, -15.2), (1.3, 1.3, 0.9), IRON)
    l1 = m.bone("lamp_1", pole, pivot=(-5.1, 5.6, -14.6))
    l1.box((-5.1, 4.5, -14.6), (0.5, 2.2, 1.1), IRON)
    l2 = m.bone("lamp_2", l1, pivot=(-5.1, 3.6, -14.6))
    l2.box((-5.1, 3.2, -14.6), (3.4, 0.8, 3.4), IRON)
    l2.box((-5.1, 1.5, -14.6), (2.4, 2.6, 2.4), FLAME)
    l2.box((-5.1, 0.0, -14.6), (3.0, 0.6, 3.0), IRON_D)

    sh = m.bone("shackle", "shin_left", pivot=(1.6, 2.6, 0))
    sh.box((1.6, 2.4, 0.1), (2.9, 1.3, 3.2), IRON)
    c1 = m.bone("chain_1", sh, pivot=(1.6, 2.2, 1.6))
    c1.box((1.6, 2.0, 2.9), (0.6, 1.4, 2.4), IRON)
    c1.box((1.6, 2.0, 4.8), (1.4, 0.6, 2.4), IRON)
    c2 = m.bone("chain_2", c1, pivot=(1.6, 2.0, 5.8))
    c2.box((1.6, 2.0, 6.8), (0.6, 1.4, 2.4), IRON)
    c2.box((1.6, 2.0, 8.7), (1.4, 0.6, 2.4), IRON)
    return m


if __name__ == "__main__":
    build().write()
    shine(M)
