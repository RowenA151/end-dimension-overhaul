#!/usr/bin/env python3
"""The Yoked (Rowen 2026-12-22, picked from three ideas: "a beast of burden: carries your goods"): Enderman-kin that carried
the End Cities up from below until they went down on all fours and stayed there. The bone of its own shoulders has grown
out into a yoke, with a basket on either end; that it cannot put down. Muzzle, shackles and leash are the dragons' iron.

Bones (front toward -z, geo +x the creature's left):
  root > pelvis > chest > neck > head > jaw, muzzle, lid_X
    chest > yoke > basket_X > goods_X ; chest > upper_arm_X > forearm_X > hand_X (its forefeet; X: left, right)
    chest > load (the purpur it hauls: load_1, load_2) ; chest > sack_1, sack_2, sack_3 (what it carries for a friend)
    pelvis > thigh_X > shin_X > foot_X ; pelvis > rag ; hand/foot > shackle_a_X, shackle_b_X ; muzzle > leash_1 > leash_2
YokedRenderer hides muzzle and shackles once it is free, load and goods_X once they are off its back, and as many sacks as it has no use for.

Run from the repo root: python3 scripts/models/yoked.py (then yoked_anims.py).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from custodian import M_PURPUR_BIG
from mobgen import Material, Model, mix
from stilled import ARM, BACK, BONE, EYES, HAND, HIDE, IRON, IRON_D, LID, MOUTH, RAG, SHIN, shine

M = "yoked"


def sackcloth(face, x, y, w, h, rng):
    """The First's plum cloth, woven thick, a cord round it both ways."""
    n = rng.uniform(-7, 7) - (9 if (x + y) % 2 else 0)
    c = mix((128, 98, 136), (96, 70, 106), y / max(1, h - 1))
    if w > 5 and x == w // 2 or h > 4 and y == h // 2:
        c, n = (196, 184, 150), n * 0.6
    elif x in (0, w - 1) or y == h - 1:
        n -= 14
    return (c[0] + n, c[1] + n, c[2] + n, 255)


SACK = Material((112, 84, 120), fn=sackcloth)
RIB = Material((30, 25, 38), var=4, edge=0)


def link(b, y, z, x=0.0, flat=False):
    b.box((x, y, z), (0.6, 2.2, 1.8) if flat else (1.8, 2.2, 0.6), IRON)


def build():
    m = Model(M, bounds=(4, 3.2, 1.3))
    root = m.bone("root")
    pelvis = m.bone("pelvis", root, pivot=(0, 20, 11))
    pelvis.box((0, 20.2, 11), (10.6, 8.4, 8.6), HIDE)
    pelvis.box((0, 24.6, 11.2), (7.4, 1.2, 7.4), BACK)
    for i in range(2):
        pelvis.box((0, 25.4 - i * 0.7, 10.6 + i * 3.4), (1.8, 2.0, 2.0), BONE)
    rag = m.bone("rag", pelvis, pivot=(0, 23, 15.2))
    rag.box((0, 16.6, 15.4), (7.4, 13, 0.4), RAG)

    chest = m.bone("chest", pelvis, pivot=(0, 21, 6))
    chest.box((0, 21.6, 2.2), (11.4, 8.4, 12), BACK)                       # belly, sunk between its ribs
    chest.box((0, 23.4, -8.6), (14.6, 11.6, 11.6), BACK)                   # the great hump of its shoulders
    chest.box((0, 29.6, -8.8), (11, 1.4, 9.4), BACK)
    for i in range(4):
        for s in (1, -1):
            chest.box((s * 5.85, 20.8, -1.4 + i * 2.7), (0.5, 6.4, 1.2), BONE)
            chest.box((s * 5.8, 20.6, -0.05 + i * 2.7), (0.4, 5.6, 1.2), RIB)
    for i in range(6):
        chest.box((0, (30.6, 30.9, 30.4, 27.0, 26.6, 26.4)[i], -12.6 + i * 3.3), (1.9, 2.6, 2.0), BONE)

    yoke = m.bone("yoke", chest, pivot=(0, 28.6, -13.6))
    yoke.box((0, 29.0, -14.6), (30, 2.8, 3.0), BONE)
    for s in (1, -1):
        yoke.box((s * 5.4, 27.0, -14.2), (3.4, 3.6, 2.2), BONE)            # where it grows out of the shoulder
        yoke.box((s * 13.6, 29.0, -14.6), (1.4, 3.6, 3.8), IRON)
        n = "left" if s > 0 else "right"
        bk = m.bone("basket_" + n, yoke, pivot=(s * 13.6, 27.8, -14.6))
        for i in range(3):
            link(bk, 26.6 - i * 2.0, -14.6, s * 13.6, i % 2 == 0)
        bk.box((s * 13.6, 21.4, -14.6), (8.6, 0.9, 8.6), IRON_D)
        for dx in (1, -1):
            for dz in (1, -1):
                bk.box((s * 13.6 + dx * 3.9, 16.6, -14.6 + dz * 3.9), (0.9, 9.0, 0.9), BONE)
        for y in (17.4, 12.4):
            for d in (1, -1):
                bk.box((s * 13.6, y, -14.6 + d * 4.0), (8.4, 0.8, 0.6), BONE)
                bk.box((s * 13.6 + d * 4.0, y, -14.6), (0.6, 0.8, 8.4), BONE)
        bk.box((s * 13.6, 11.9, -14.6), (7.6, 0.8, 7.6), BONE)
        gd = m.bone("goods_" + n, bk, pivot=(s * 13.6, 12.4, -14.6))
        gd.box((s * 13.6, 15.9, -14.6), (7.0, 7.0, 7.0), M_PURPUR_BIG)

    load = m.bone("load", chest, pivot=(0, 26, 2.4))
    load.box((0, 30.4, 2.6), (13, 8.2, 12.4), M_PURPUR_BIG)
    load.box((0, 30.4, -0.8), (13.5, 8.7, 1.0), IRON_D)
    load.box((0, 30.4, 6.0), (13.5, 8.7, 1.0), IRON_D)
    l2 = m.bone("load_2", load, pivot=(0, 34.6, 2))
    l2.box((1.0, 37.2, 1.6), (8.4, 5.4, 8.0), M_PURPUR_BIG, rotation=(0, 11, 0))
    s1 = m.bone("sack_1", chest, pivot=(0, 26, 4))
    s1.box((0, 29.0, 4.4), (12.4, 5.6, 8.8), SACK)
    s2 = m.bone("sack_2", s1, pivot=(0, 31.6, 3))
    s2.box((-1.6, 33.6, 3.6), (8.4, 4.6, 6.8), SACK, rotation=(0, -9, 0))
    s3 = m.bone("sack_3", s1, pivot=(3, 31.6, 1))
    s3.box((4.6, 32.6, 5.4), (4.2, 3.6, 5.0), SACK, rotation=(0, 14, 0))

    neck = m.bone("neck", chest, pivot=(0, 24.4, -13.6))
    neck.box((0, 23.0, -16.2), (6.6, 6.6, 7.0), HIDE)
    head = m.bone("head", neck, pivot=(0, 22.6, -18.8))
    head.box((0, 20.6, -21.8), (8.4, 8.0, 8.4), HIDE)
    head.box((0, 24.9, -21.4), (6.4, 0.8, 6.2), BACK)
    for s, n in ((1, "left"), (-1, "right")):
        head.box((s * 2.3, 21.2, -26.05), (2.8, 1.2, 0.3), EYES)
        lid = m.bone("lid_" + n, head, pivot=(s * 2.3, 22.0, -26.1))
        lid.box((s * 2.3, 22.05, -26.15), (3.2, 0.8, 0.5), LID)
    head.box((0, 23.4, -26.1), (7.0, 1.3, 0.9), BONE)                      # the same worn brow the Stilled have
    head.box((-2.0, 24.6, -25.6), (1.3, 1.5, 1.0), BONE)
    jaw = m.bone("jaw", head, pivot=(0, 17.4, -18.8))
    jaw.box((0, 16.2, -22.0), (7.4, 1.6, 7.6), HIDE)
    jaw.box((0, 17.1, -22.2), (6.4, 0.3, 6.8), MOUTH)
    mz = m.bone("muzzle", head, pivot=(0, 18, -22))
    for y in (19.2, 15.6):
        mz.box((0, y, -26.4), (9.2, 1.0, 0.8), IRON)
        for s in (1, -1):
            mz.box((s * 4.5, y, -22.0), (0.7, 1.0, 8.6), IRON)
    for x in (-3.0, 0, 3.0):
        mz.box((x, 17.4, -26.35), (0.8, 3.4, 0.6), IRON_D)
    mz.box((0, 14.9, -22.6), (8.4, 0.7, 1.2), IRON_D)
    c1 = m.bone("leash_1", mz, pivot=(0, 15.2, -26.2))
    for i in range(2):
        link(c1, 14.2 - i * 1.8, -26.3, 0, i % 2 == 1)
    c2 = m.bone("leash_2", c1, pivot=(0, 11.6, -26.3))
    for i in range(3):
        link(c2, 10.6 - i * 1.8, -26.3, 0, i % 2 == 1)

    for s, n in ((1, "left"), (-1, "right")):
        ua = m.bone("upper_arm_" + n, chest, pivot=(s * 6.6, 24, -9.4))
        ua.box((s * 7.8, 18.8, -9.4), (5.0, 13.0, 6.0), HIDE)
        ua.box((s * 7.9, 23.6, -9.4), (5.6, 5.0, 7.0), BACK)
        fa = m.bone("forearm_" + n, ua, pivot=(s * 7.6, 12.8, -9.4))
        fa.box((s * 7.6, 7.6, -9.4), (4.6, 11.4, 5.0), ARM)
        hd = m.bone("hand_" + n, fa, pivot=(s * 7.6, 2.4, -9.4))
        hd.box((s * 7.6, 1.3, -10.4), (6.0, 2.6, 7.0), HAND)
        for i in range(3):
            hd.box((s * (5.5 + i * 2.1), 0.9, -14.6), (1.6, 1.8, 2.4), HAND)
        sa = m.bone("shackle_a_" + n, fa, pivot=(s * 7.6, 4.6, -9.4))
        sa.box((s * 7.6, 4.8, -9.4), (5.6, 2.0, 6.0), IRON)
        sa.box((s * 10.6, 3.8, -9.4), (0.6, 2.0, 1.6), IRON)

        th = m.bone("thigh_" + n, pelvis, pivot=(s * 4.2, 18.6, 11))
        th.box((s * 4.9, 14.6, 11), (5.0, 10.4, 6.2), HIDE)
        sn = m.bone("shin_" + n, th, pivot=(s * 4.9, 10.0, 11))
        sn.box((s * 4.9, 5.9, 11.2), (4.0, 9.2, 4.4), SHIN)
        ft = m.bone("foot_" + n, sn, pivot=(s * 4.9, 2.0, 11))
        ft.box((s * 4.9, 1.0, 9.8), (5.0, 2.0, 7.2), SHIN)
        sb = m.bone("shackle_b_" + n, sn, pivot=(s * 4.9, 3.6, 11))
        sb.box((s * 4.9, 3.9, 11.2), (5.0, 1.8, 5.4), IRON)
    return m


if __name__ == "__main__":
    build().write()
    shine(M)
