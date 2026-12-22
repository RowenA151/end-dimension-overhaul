#!/usr/bin/env python3
"""The Threshold Keeper's finer parts, over its hand-made body (detail_kit): the masonry it is built from and what it has
hung on itself through the years at its door.

Laid stone blocks and buttresses on its chest and back, a battlement on its brow and cheek guards, three stone lames that
hang from each shoulder, plated greaves and toes, fingers in two joints, a chain apron at its belt, loops of chain with
padlocks from its shoulder posts, a ring of keys on its left hip and a loose end of chain at its left wrist.

Bones that move: lame_<side>_1..3, finger_<side>_1..4(_tip), thumb_<side>(_tip), apron_1..3_a/b, lock_1..3(_lock), keys(_1..4),
wrist_a/b (threshold_keeper_anims.py). Safe to run again. Order: this, scripts/glow-textures.py, threshold_keeper_anims.py,
scripts/etf-pack.py.
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from detail_kit import Details
from mobgen import Material, mix

R = random.Random(1909)


def laid(light, dark, seed, chips=0.08):
    """Worked stone: lit along its top and left, worn dark at the foot, chipped."""
    def fn(face, x, y, w, h, rng):
        k = {"up": 0.92, "down": 0.1}.get(face, 0.78 - 0.4 * (y + 0.5) / h) + rng.uniform(-0.09, 0.09)
        if face not in ("up", "down") and (y == 0 or x == 0):
            k += 0.14
        if (y == h - 1 or x == w - 1) and w > 1 and h > 1:
            k -= 0.2
        if rng.random() < chips:
            k -= 0.35
        return (*mix(dark, light, max(0.0, min(1.0, k))), 255)
    return Material(light, fn=fn, seed=seed)


stone = [laid((222, 214, 160), (118, 96, 46), s) for s in range(3)]
slate = [laid((112, 108, 116), (38, 35, 42), 10 + s) for s in range(3)]
steel = laid((182, 183, 188), (84, 86, 94), 20, chips=0.03)
iron = laid((86, 91, 108), (22, 24, 32), 21, chips=0.0)
brass = laid((226, 214, 164), (122, 108, 74), 22, chips=0.02)  # pale star-gold, the accent, on the keys only
rune = Material((176, 112, 222), var=6, edge=0.0, seed=23)


def build():
    d = Details("threshold_keeper", base_h=256)
    for side, s in (("left", 1), ("right", -1)):  # the old finger blocks: real fingers take their place
        d.drop("hand_" + side, [[x, 12.1, -4.6] for x in ((14.8, 12.95, 11.1) if s > 0 else (-16.4, -14.55, -12.7))])

    def at(b, p, size, mat, rot=(0, 0, 0), pivot=None):
        return b.box(p, size, mat, rotation=rot, pivot=pivot or p)

    def link(b, x, y, z, turn, size=1.0):
        """One chain link hanging from (x, y, z): four bars, or edge on when turned."""
        w, h, t = 1.5 * size, 2.0 * size, 0.42 * size
        for dx in (-1, 1):
            b.box((x + dx * (w - t) / 2, y - h / 2, z), (t, h, t * 1.2), iron, rotation=(0, turn, 0), pivot=(x, y, z))
        for dy in (0, 1):
            b.box((x, y - t / 2 - dy * (h - t), z), (w - 2 * t, t, t * 1.2), iron, rotation=(0, turn, 0), pivot=(x, y, z))

    def padlock(b, x, y, z, size=1.0):
        b.box((x, y - 1.9 * size, z), (2.2 * size, 1.9 * size, 1.0 * size), steel)
        b.box((x, y - 1.9 * size, z - 0.55 * size), (0.5 * size, 0.9 * size, 0.2), iron)
        for dx in (-0.7, 0.7):
            b.box((x + dx * size, y - 0.55 * size, z), (0.4 * size, 1.1 * size, 0.45 * size), iron)
        b.box((x, y - 0.1 * size, z), (1.8 * size, 0.4 * size, 0.45 * size), iron)

    # ---- chest: courses of laid stone at its corners, a collar, pectoral slabs, buttresses down its back
    b = d.bone("trim_chest", "chest", (0, 26, 0))
    for s in (1, -1):
        for k in range(5):
            w = 3.0 if k % 2 else 2.1
            at(b, (s * (10.7 - w / 2), 27.2 + 2.0 * k, -6.6), (w, 1.85, 1.0), R.choice(stone), (0, s * R.uniform(-3, 3), R.uniform(-2, 2)))
            at(b, (s * 10.6, 27.2 + 2.0 * k, -4.6 + 0.4 * (k % 2)), (0.9, 1.85, 2.4 + 0.8 * (k % 2)), R.choice(stone), (0, 0, R.uniform(-2, 2)))
            at(b, (s * 10.6, 27.2 + 2.0 * k, 4.4), (0.9, 1.85, 3.2 - 0.9 * (k % 2)), R.choice(stone), (R.uniform(-2, 2), 0, 0))
        for k in range(3):  # slabs over its breast, each lapping the next
            at(b, (s * 4.9, 33.4 - 1.7 * k, -7.9 + 0.12 * k), (4.6 - 0.5 * k, 1.6, 0.8), slate[k], (-9, s * -4, s * 3))
        for k in range(4):  # ribs of stone under them
            at(b, (s * 8.6, 27.6 + 1.7 * k, -7.0), (2.0, 0.9, 1.3), stone[k % 3], (0, s * 12, s * (8 - 3 * k)))
        at(b, (s * 9.6, 31.5, 6.6), (2.0, 9.6, 1.8), stone[1], (3, 0, 0))  # buttresses
        at(b, (s * 9.6, 27.6, 7.3), (2.4, 2.0, 1.8), stone[2], (0, 0, 0))
        at(b, (s * 9.6, 35.9, 6.4), (2.5, 1.2, 2.2), slate[0], (3, 0, 0))
        for k in range(3):  # rune cuts in the buttress
            at(b, (s * 9.6, 30.2 + 1.9 * k, 7.55 - 0.08 * k), (0.9 - 0.3 * (k % 2), 0.6, 0.3), rune, (3, 0, 0))
        # the posts it carries: bands and a broken cap
        for k in range(2):
            at(b, (s * (5.8 + 0.45 * k), 37.5 + 2.2 * k, 5), (4.5, 0.7, 4.5), steel if k else slate[1], (0, 0, s * -12))
        for k in range(3):
            at(b, (s * (5.4 + 1.5 * (k - 1) + 1.4), 43.4 + 0.5 * (k % 2), 4 + 1.1 * (k % 2)), (1.2, 1.2 + 0.8 * (k % 2), 1.3), stone[k], (0, 10 * k, s * -12))
    for k in range(9):  # a collar of blocks where its neck goes in
        a = math.radians(-76 + 19 * k)
        at(b, (6.4 * math.sin(a), 37.4 + 0.25 * (k % 2), -3.2 - 3.8 * math.cos(a)), (2.1, 1.7, 1.5), R.choice(slate), (-8, -math.degrees(a) * 0.8, 0))
    for k in range(4):  # the seam down its back
        at(b, (0, 28.2 + 1.9 * k, 7.6), (1.5 - 0.2 * (k % 2), 1.2, 1.1), slate[k % 3], (-6, 0, 45))

    # ---- the head: a broken battlement along its brow, cheek guards, a grille of a jaw, rivets
    b = d.bone("trim_head", "head", (0, 37, -4))
    for k in range(5):
        h = (1.9, 1.3, 2.2, 0.7, 1.7)[k]
        at(b, (-3.9 + 1.95 * k, 43.1 + h / 2, -13.4), (1.3, h, 1.4), R.choice(slate), (0, R.uniform(-4, 4), R.uniform(-3, 3)))
    for s in (1, -1):
        for k in range(3):
            at(b, (s * 5.5, 39.6 - 1.75 * k, -10.6 + 0.7 * k), (0.8, 1.6, 4.6 - 0.7 * k), slate[k], (0, 0, s * (-4 - 3 * k)))
            at(b, (s * 5.95, 39.7 - 1.75 * k, -12.0 + 0.7 * k), (0.5, 0.6, 0.6), steel)
        at(b, (s * 4.1, 35.6, -13.3), (1.0, 3.6, 1.1), steel, (0, 0, s * -5))
        for k in range(2):  # ear posts, a short bar of iron through each
            at(b, (s * 5.9, 41.0 - 1.5 * k, -7.4), (1.5, 1.2, 1.9), stone[k], (0, 0, s * 5))
        at(b, (s * 6.2, 40.2, -7.4), (2.4, 0.5, 0.5), iron)
        at(b, (s * 2.6, 44.7, -8.6), (1.2, 0.9, 4.4), slate[1], (0, 0, s * 10))
    for k in range(5):
        at(b, (-2.4 + 1.2 * k, 34.0, -13.6), (0.55, 1.5 - 0.35 * (k % 2), 0.7), steel, (6, 0, 0))
    for k in range(4):
        at(b, (0, 42.2 - 2.0 * k, -3.6), (3.4 - 0.4 * k, 1.6, 0.9), stone[k % 3], (0, 0, R.uniform(-3, 3)))

    # ---- shoulders: battlements on the caps, lames hung below them one under another
    for side, s in (("left", 1), ("right", -1)):
        up, fore, hand = "upper_arm_" + side, "forearm_" + side, "hand_" + side
        b = d.bone("trim_shoulder_" + side, up, (s * 11.5, 33, 0))
        for k in range(4):
            at(b, (s * 16.6, 37.0 + 0.3 * (k % 2), -3.6 + 2.4 * k), (1.3, 1.5 + 0.7 * (k % 2), 1.5), R.choice(slate), (0, R.uniform(-6, 6), s * -6))
        at(b, (s * 12.9, 38.1, 0), (3.6, 0.9, 4.8), slate[2], (0, s * 4, 0))
        at(b, (s * 12.9, 38.6, 0), (0.9, 0.4, 2.6), rune)
        for k in range(3):
            at(b, (s * (10.9 + 1.9 * k), 35.6, -4.9), (1.2, 1.2, 0.8), steel if k == 1 else slate[k], (0, 0, 45))
        for k in range(4):  # laid stone down the arm
            at(b, (s * 15.4, 25.6 + 1.5 * k, -2.4 + 1.6 * (k % 2)), (0.7, 1.3, 2.6), R.choice(stone))
            at(b, (s * (11.4 + 1.2 * (k % 2)), 25.6 + 1.5 * k, -3.6), (2.4, 1.3, 0.7), R.choice(stone))
        parent = up
        for k in range(3):
            y = 32.4 - 1.9 * k
            q = d.bone(f"lame_{side}_{k + 1}", parent, (s * 16.6, y, 0))
            for j in range(3):
                at(q, (s * (16.9 - 0.1 * k), y - 1.1, -3.3 + 3.3 * j), (0.8, 2.5, 3.2), slate[(j + k) % 3], (0, 0, s * R.uniform(1, 4)))
            at(q, (s * 17.25, y - 0.5, -3.3), (0.4, 0.6, 0.6), steel)
            at(q, (s * 17.25, y - 0.5, 3.3), (0.4, 0.6, 0.6), steel)
            parent = q
        # ---- forearms: raised plates, bolts, an elbow cop
        b = d.bone("trim_forearm_" + side, fore, (s * 13.5, 25, 0))
        for k in range(3):
            at(b, (s * 18.2, 20.0, -3.2 + 3.2 * k), (0.8, 5.4 - 0.8 * (k % 2), 2.6), steel if k == 1 else slate[k], (0, 0, s * 3))
            at(b, (s * (11.3 + 2.4 * k), 20.0, -5.4), (1.9, 3.0, 0.7), slate[k])
            at(b, (s * (11.3 + 2.4 * k), 20.0, 5.3), (1.9, 4.4, 0.7), stone[k])
        for k in range(3):
            at(b, (s * 13.8, 24.0 + 0.7 * k, 4.9 - 0.4 * k), (4.6 - 1.1 * k, 1.5, 1.6), slate[k], (24, 0, 0))
        at(b, (s * 18.65, 20.0, 0), (0.3, 3.6, 0.5), rune)
        # ---- hands: knuckle plates, four fingers and a thumb, two joints each, closed on what it holds
        b = d.bone("trim_" + hand, hand, (s * 13.75, 16, 0))
        for k in range(4):
            at(b, (s * (11.35 + 1.6 * k), 14.6, -4.3), (1.4, 1.8, 1.1), stone[k % 3], (-10, 0, 0))
        at(b, (s * 17.0, 14.0, -1.8), (0.7, 2.6, 3.0), slate[0])
        for k in range(4):
            x = s * (11.3 + 1.62 * k)
            f = d.bone(f"finger_{side}_{k + 1}", hand, (x, 13.4, -4.0), rotation=(-14, 0, 0))
            f.box((x, 12.2, -4.5), (1.4, 2.9, 1.5), stone[k % 3])
            f.box((x, 12.9, -5.2), (1.1, 1.0, 0.4), slate[k % 3])
            t = d.bone(f"finger_{side}_{k + 1}_tip", f, (x, 10.9, -4.4), rotation=(62, 0, 0))
            t.box((x, 9.9, -4.4), (1.25, 2.3, 1.3), stone[(k + 1) % 3])
            t.box((x, 9.0, -4.8), (0.9, 0.7, 0.9), slate[1])
        x = s * 10.3
        f = d.bone(f"thumb_{side}", hand, (x, 13.6, -2.2), rotation=(-16, 0, s * 10))
        f.box((x, 12.4, -2.6), (1.4, 2.6, 1.7), stone[1])
        t = d.bone(f"thumb_{side}_tip", f, (x, 11.3, -2.6), rotation=(38, 0, s * 16))
        t.box((x, 10.4, -2.6), (1.2, 2.0, 1.4), stone[2])

        # ---- legs: laid greaves, knee, heel and toes
        g = s * 4.5
        b = d.bone("trim_thigh_" + side, "thigh_" + side, (g, 16, 0))
        for k in range(3):
            at(b, (s * 8.4, 15.0 - 2.0 * k, 0), (0.7, 1.8, 5.6 - 0.6 * k), slate[k], (0, 0, s * 4))
            at(b, (g, 14.6 - 1.9 * k, 4.2), (5.4 - 0.5 * k, 1.7, 0.8), stone[k], (0, 0, R.uniform(-2, 2)))
        b = d.bone("trim_shin_" + side, "shin_" + side, (g, 9, 0))
        for k in range(3):
            at(b, (g, 8.0 - 1.9 * k, -5.7 + 0.1 * k), (1.9 + 0.3 * k, 1.9 if k == 0 else 1.6, 0.6), slate[k], (0, 0, 45 if k == 0 else 0))
            at(b, (s * 8.7, 8.2 - 1.9 * k, 1.4), (0.6, 1.7, 3.8), R.choice(stone))
            at(b, (g + R.uniform(-1, 1), 8.0 - 1.9 * k, 4.7), (4.6, 1.7, 0.8), R.choice(stone))
        at(b, (g, 10.9, -5.0), (3.2, 1.0, 1.6), steel)
        b = d.bone("trim_foot_" + side, "foot_" + side, (g, 3, 0))
        for k in range(3):
            x = s * (1.75 + 2.85 * k)
            at(b, (x, 1.9, -7.0), (2.0, 0.9, 1.4), slate[k], (14, 0, 0))
            at(b, (x, 0.6, -7.6), (1.6, 1.1, 0.7), stone[k])
        for k in range(4):
            at(b, (s * 9.0, 1.5, -4.6 + 2.5 * k), (0.6, 2.2 - 0.6 * (k % 2), 2.1), R.choice(stone))
        at(b, (g, 2.6, -4.7), (5.4, 1.0, 1.6), slate[1], (10, 0, 0))

    # ---- waist and belt
    b = d.bone("trim_waist", "waist", (0, 20, 0))
    for s in (1, -1):
        for k in range(3):
            at(b, (s * 7.6, 21.6 + 1.7 * k, -1.6 + 1.2 * (k % 2)), (0.7, 1.55, 4.8), R.choice(stone))
            at(b, (s * (5.4 - 0.4 * (k % 2)), 21.6 + 1.7 * k, 5.1), (3.0, 1.55, 0.8), R.choice(stone))
        for k in range(3):
            at(b, (s * (1.3 + 1.1 * (k % 2)), 21.6 + 1.7 * k, -5.2), (2.3, 1.5, 0.7), stone[k], (0, 0, R.uniform(-2, 2)))
    b = d.bone("trim_belt", "pelvis", (0, 16, 0))
    for k in range(7):
        at(b, (-6.0 + 2.0 * k, 19.8, 5.3), (1.5, 1.7, 0.7), slate[k % 3])
        if k not in (3,):
            at(b, (-6.0 + 2.0 * k, 19.8, -5.4), (1.4, 1.4, 0.8), steel if k % 2 else slate[k % 3])
    at(b, (0, 19.8, -6.1), (2.2, 2.2, 0.5), slate[0], (0, 0, 45))
    at(b, (0, 19.8, -6.4), (0.9, 0.9, 0.4), rune, (0, 0, 45))
    # a chain apron between its legs, three strips, each in two lengths
    for k in range(3):
        x = -1.9 + 1.9 * k
        a = d.bone(f"apron_{k + 1}_a", "pelvis", (x, 18.0, -5.8))
        link(a, x, 18.2, -5.8, 0), link(a, x, 16.7, -5.8, 90)
        c = d.bone(f"apron_{k + 1}_b", a, (x, 15.1, -5.8))
        link(c, x, 15.3, -5.8, 0), link(c, x, 13.8, -5.8, 90)
        at(c, (x, 11.6 - 0.5 * (k == 1), -5.8), (1.3, 1.6 + (k == 1), 0.7), slate[k], (0, 0, 0))
    # ---- chains and padlocks off its shoulder posts
    for n, (x, y, z, links) in enumerate(((8.8, 40.6, 6.6, 3), (-8.8, 40.6, 6.6, 4), (3.2, 35.4, 8.4, 2))):
        b = d.bone(f"lock_{n + 1}", "chest", (x, y, z))
        for k in range(links):
            link(b, x, y - 1.55 * k, z, 90 * (k % 2))
        q = d.bone(f"lock_{n + 1}_lock", b, (x, y - 1.55 * links - 0.2, z))
        padlock(q, x, y - 1.55 * links - 0.1, z, 1.1 if n == 1 else 0.9)
    # ---- the keys of every door it has kept, on its left hip
    b = d.bone("keys", "pelvis", (7.6, 18.6, -3.2))
    for k in range(8):  # the ring
        a = math.radians(45 * k)
        at(b, (7.9, 17.1 + 1.4 * math.cos(a), -3.2 + 1.4 * math.sin(a)), (0.4, 0.4, 1.2), iron, (45 * k, 0, 0))
    for k in range(4):
        z = -4.3 + 0.75 * k
        q = d.bone(f"keys_{k + 1}", b, (7.9, 16.0, z))
        L = 3.0 + 0.7 * (k % 2)
        mat = brass if k != 2 else steel
        q.box((8.1, 15.6, z), (0.45, 1.1, 1.1), mat)
        q.box((8.1, 15.2 - L / 2, z), (0.4, L, 0.4), mat)
        q.box((8.1, 15.5 - L, z - 0.5), (0.4, 0.4, 0.8), mat)
        q.box((8.1, 16.2 - L, z - 0.4), (0.4, 0.4, 0.6), mat)
    # ---- the loose end of chain wound round its left wrist
    b = d.bone("wrist_a", "forearm_left", (17.0, 16.6, 4.6))
    link(b, 17.0, 16.8, 4.9, 0), link(b, 17.0, 15.3, 4.9, 90)
    c = d.bone("wrist_b", b, (17.0, 13.7, 4.9))
    link(c, 17.0, 13.9, 4.9, 0), link(c, 17.0, 12.4, 4.9, 90)
    d.write()


if __name__ == "__main__":
    build()
