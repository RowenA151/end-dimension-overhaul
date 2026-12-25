#!/usr/bin/env python3
"""What the Vaulter, the Breath Grazer and the Void Drifter do with themselves (alive/antic/MountPastimes.java), what two of a
kind do together, and how they stand about: one-shots over the first pose of the main idle, on the helpers of mount_antics.

Run after mount_antics.py:  python3 scripts/models/mount_pastimes.py [vaulter|breath_grazer|void_drifter ...] [clip ...]
"""
import math
import sys

import numpy as np

import breath_grazer as bg
import void_drifter as vd
from animlib import write
from clipends import unwind
from moments import arc
from mount_antics import (BACK, BUDS, FRONT, LEG_OF, ORDER, SIDES, Hung, Swum, Worm, bend, blend, claspers, feel, held, hoop, jaws, lids, ripple,
                          sacs, shiver, strands, swell)
from posekit import TAU, arrive, merge, pos, rot, scl, settle, ss, sst, window


def blink(t, *at):
    return max([window(t, a - 0.07, a, a + 0.02, a + 0.14) for a in at])


def quake(p, sh, yaw, roll):
    """A shudder down it; sh(i) for segment i from the tail."""
    for i, s in enumerate(ORDER):
        rot(p, s, 0, yaw * sh(i), roll * sh(i) if s != "seg_mid" else 0)


# ================================================================ the Vaulter
RUN = (0.6, 1.5)        # edge_peek: it runs from tick 12 to tick 30, and brakes till 35
RUN_RATE = 1.9
HOPS = ((0.5, 0.95), (1.4, 1.85), (2.45, 3.0))  # hop_play: off the ground, and down
SNEEZE = 3.3


def gallop(worm):
    length, tracks = worm.rig.clip("gallop")

    def at(t, rate):
        out = {}
        for b, ch in sorted(tracks):
            out.setdefault(b, {})[ch] = list(tracks[(b, ch)].at((t * rate) % length))
        return out
    return at


def edge_peek(worm):
    """It gets up speed for no reason but that there is room, and there is no more room: everything it has goes into
    stopping, and its tail comes on over. It hangs there, gets that down again, and has to see what nearly happened: the
    chin over the edge, one eye, the other. Something shifts under it; it is a good way back before it knows it."""
    run = gallop(worm)
    chin = Worm()
    # the head is out over nothing
    chin.halves[0] = {b: v for b, v in chin.halves[0].items() if b not in ("head", "seg_f3", "foot_head", "foot_seg_f3")}
    chin.rest = chin.lows(chin.mats(chin.start))

    def f(t):
        p = {}
        see = held(t, 0.02, 0.22, 0.4, 0.58)
        k = ss(RUN[0] - 0.1, RUN[0] + 0.08, t) * (1 - ss(RUN[1] - 0.06, RUN[1] + 0.12, t))
        up = arrive(t, 1.46, 1.68, 0.2, 2.2, 4.0) * (1 - sst(2.25, 2.7, t))
        teeter = math.sin(TAU * (t - 1.7) / 0.42) * window(t, 1.7, 1.85, 2.1, 2.45)
        jam = settle(t, 1.48, 1.0, 1.5, 4.0) * (1 - sst(2.2, 2.5, t))
        bend(p, (16 * see, 18 * see, 10 * see, -26 * see))
        bend(p, (-2 * up, -3 * up, 7 * up, 12 * up + 5 * teeter), (25 * up + 2 * teeter, 23 * up + 3 * teeter, 18 * up + 5 * teeter, 14 * up + 10 * teeter), (), (0, 4 * teeter, 6 * teeter, 8 * teeter))
        # the look over
        a = arrive(t, 2.75, 3.25, 0.06) * (1 - arrive(t, 5.15, 5.27, 0.0))
        s = held(t, 3.45, 3.7, 4.1, 4.3) - held(t, 4.25, 4.5, 4.95, 5.1)
        crane = held(t, 4.55, 4.8, 4.95, 5.12)
        bend(p, (4 * a, 4 * a, -19 * a, -(34 + 14 * crane) * a), (0, 2 * a, 4 * a, 6 * a), (3 * s, 5 * s, 9 * s, 20 * s), (0, 0, -4 * s, -7 * s))
        rot(p, "head", 0, 0, 14 * s)
        # and back
        jump = arrive(t, 5.15, 5.3, 0.18, 2.4, 4.0) * (1 - sst(5.75, 6.2, t))
        bend(p, (15 * jump, 17 * jump, 12 * jump, -28 * jump), (4 * jump, 6 * jump, 8 * jump, 9 * jump))
        turn = held(t, 5.95, 6.25, 6.6, 7.05)
        bend(p, (5 * turn, 7 * turn, 8 * turn, -8 * turn), (), (10 * turn, 13 * turn, 15 * turn, 18 * turn), (0, 0, -5 * turn, -9 * turn))
        sh = lambda i: shiver(t, 5.45, 6.1, 7, 0.03 * (8 - i))
        quake(p, sh, 4, 5)
        swell(p, lambda i: (1 + 0.16 * jam + 0.1 * jump, 1 + 0.06 * jam - 0.04 * jump, 1 - 0.18 * max(0, jam) - 0.13 * jump))
        for leg, b in LEG_OF.items():
            rot(p, leg, 26 * math.sin(TAU * 4.5 * t + (2 if b in BACK else 0)) * window(t, 5.2, 5.28, 5.5, 5.62))
        feel(p, 26 * see + 44 * max(0, jam) + 8 * up * teeter + 46 * a - 70 * jump, 12 * up, 30 * see + 60 * max(0, jam) + 40 * a + 14 * a * math.sin(TAU * 1.3 * t) - 40 * jump)
        lids(p, -0.6 * see - 0.9 * up - 0.5 * a - 0.9 * jump + 1.3 * blink(t, 2.5, 4.2, 6.3))
        claspers(p, 28 * up + 20 * jump)
        jaws(p, 26 * up + 20 * jump)
        guess = worm.guess
        q = worm.lie(merge(p))
        if a > 0.001:
            chin.guess = guess
            q = blend(q, chin.lie(merge(p)), min(1, a))
        whole = merge(worm.start, q)
        return blend(whole, run(t, RUN_RATE), k) if k > 0 else whole
    worm.guess = (0.0, 0.0)
    return worm.once(7.2, f, fps=30, over={})


def hop_play(t):
    """One hop, because it can. Another, the other way. Then one that is a good deal too big: it comes down on its chin,
    lies there a moment with its tail still up, and gets itself together."""
    p = {}
    for n, (up, down) in enumerate(HOPS):
        big = (0.8, 0.9, 1.25)[n]
        b = sst(up - 0.36, up - 0.08, t) * (1 - sst(up - 0.06, up + 0.05, t))
        hoop(p, 20 * big * b)
        air = window(t, up - 0.03, up + 0.12, down - 0.16, down)
        bend(p, (5 * air, 9 * air, 12 * air, 9 * air), (5 * air, 10 * air, 13 * air, 13 * air))
        hit = lambda i: settle(t, down + 0.02 * (8 - i), big, 2.6, 6.0) * (1 - sst(down + 0.4, down + 0.6, t))
        feel(p, -60 * b + 30 * air + 46 * hit(8), 10 * air)
        lids(p, 0.5 * b - 0.8 * air + 1.2 * window(t, down, down + 0.05, down + 0.1, down + 0.2))
        claspers(p, 26 * air)
        swell(p, lambda i: (1 + 0.17 * hit(i) + 0.05 * b, 1 - 0.25 * hit(i) - 0.05 * b, 1 + 0.08 * air))
    dn = HOPS[2][1]
    flop = arrive(t, dn - 0.05, dn + 0.12, 0.15, 2.4, 5.0) * (1 - sst(4.05, 4.5, t))
    wob = math.sin(TAU * (t - dn) / 0.5) * window(t, dn + 0.1, dn + 0.25, dn + 0.7, dn + 1.1)
    bend(p, (-3 * flop, -4 * flop, -4 * flop, 8 * flop), (13 * flop, 17 * flop, 16 * flop, 10 * flop), (), (3 * wob, 5 * wob, 7 * wob, 10 * wob))
    lids(p, 0.8 * window(t, dn + 0.1, dn + 0.25, dn + 0.75, dn + 0.95))
    feel(p, 42 * flop, 22 * flop)
    up = held(t, 4.2, 4.5, 4.75, 5.1)
    bend(p, (13 * up, 15 * up, 9 * up, -30 * up))
    sh = lambda i: shiver(t, 4.3, 5.05, 6.5, 0.035 * (8 - i))
    quake(p, sh, 5, 6)
    lids(p, 0.9 * window(t, 4.3, 4.4, 4.8, 4.95))
    return p


def rolled(worm, length, spin, body, up=lambda t: 0.0, fps=36):
    """A clip in which it goes over about its own middle: spin(t) degrees, body(t) the rest of it."""
    def f(t):
        a = spin(t)
        q = worm.rig.local("root", (0, 0, a)) @ np.array([0, 6.0, 0, 1])
        p = body(t)
        rot(p, "root", 0, 0, a)
        pos(p, "root", float(q[0]), 0, 0)
        return p

    def way(p):
        a = abs((p["root"]["rotation"][2] + 180) % 360 - 180)
        k = ss(6, 26, a)
        if k <= 0:
            return worm.lie(p)
        if k >= 1:
            return worm.drop(p)
        guess = worm.guess
        q, r = worm.lie(merge(p)), worm.drop(merge(p))
        worm.guess = guess
        return blend(q, r, k)
    return unwind(worm.moment(length, f, up=up, way=way, fps=fps))


def dust_shake(worm):
    """It has found a dusty spot. The chin goes through it, one side and then the other; a shoulder drops, and it is on its
    back in it, working from side to side with all its feet going. It lies there. It rolls on over, and shakes, from the
    face to the tail, and none of what it had in its husk stays there."""
    def spin(t):
        rock = math.sin(TAU * (t - 1.9) / 0.62) * window(t, 1.9, 2.2, 3.0, 3.3)
        return 14 * window(t, 0.95, 1.2, 1.24, 1.5) * -1 + 176 * arrive(t, 1.3, 1.75, 0.05, 1.8, 5.0) + 15 * rock - 24 * window(t, 3.7, 3.95, 4.0, 4.2) + 184 * arrive(t, 4.02, 4.42, 0.03, 2.0, 6.0)

    def body(t):
        p = {}
        rub = held(t, 0.05, 0.35, 1.0, 1.35)
        s = math.sin(TAU * (t - 0.3) / 0.8) * window(t, 0.25, 0.5, 1.0, 1.3)
        bend(p, (-2 * rub, -3 * rub, -3 * rub, 2 * rub), (6 * rub, 8 * rub, 6 * rub, 0), (4 * s, 8 * s, 12 * s, 18 * s))
        rot(p, "head", 0, 0, 24 * s)
        lie = window(t, 1.45, 1.75, 3.9, 4.35)
        w = lambda i: math.sin(TAU * (t - 1.9) / 0.62 - 0.55 * i) * window(t, 1.85, 2.15, 3.05, 3.35)
        bend(p, (-9 * lie, -11 * lie, -9 * lie, -4 * lie), (-7 * lie, -9 * lie, -9 * lie, -4 * lie),
             (12 * w(0), 15 * w(1), 16 * w(2), 17 * w(3)), (-12 * w(0), -15 * w(1), -16 * w(2), -18 * w(3)))
        rest = window(t, 3.2, 3.45, 3.7, 3.95)
        rot(p, "head", 0, 16 * rest, 0)
        for i, leg in enumerate(LEG_OF):
            rot(p, leg, (34 * math.sin(TAU * (2.6 + 0.3 * i) * t + 1.7 * i) * (1 - 0.85 * rest) + 10) * lie)
        feel(p, 40 * rub - 20 * lie + 18 * lie * math.sin(TAU * 1.9 * t) * (1 - rest), 16 * lie)
        lids(p, 0.8 * rub * (1 - lie) + 0.85 * window(t, 2.0, 2.3, 3.5, 3.6) - 0.5 * window(t, 3.6, 3.7, 4.3, 4.6))
        jaws(p, 24 * lie * abs(math.sin(TAU * 0.8 * t)))
        sh = lambda i: shiver(t, 4.75, 5.75, 6.2, 0.05 * (8 - i))
        quake(p, sh, 7, 10)
        up = held(t, 4.6, 4.85, 5.3, 5.8)
        bend(p, (9 * up, 10 * up, 7 * up, -22 * up))
        feel(p, 34 * sh(9), 6 * up, 40 * sh(11))
        lids(p, 0.95 * window(t, 4.75, 4.85, 5.5, 5.7))
        claspers(p, 24 * window(t, 5.0, 5.2, 5.7, 6.0))
        return p
    return rolled(worm, 6.3, spin, body, up=lambda t: 3.0 * arc(t, 1.35, 1.7) + 3.0 * arc(t, 4.05, 4.4))


def trunk_rub(t):
    """There is a place under its chin. It goes up the trunk with the front third of it and works that against the bark,
    down and up and down; wants it higher, stretches for it, and its feet let go: it comes down in a heap. So, the neck
    then, in one long pull with its eyes shut."""
    p = {}
    look = window(t, 0.0, 0.25, 0.4, 0.65)
    k = lambda d: arrive(t - d, 0.42, 0.85, 0.06) * (1 - arrive(t - d, 3.72, 3.95, 0.0))
    y = math.sin(TAU * (t - 1.05) / 0.66) * window(t, 1.05, 1.3, 2.2, 2.6)
    reach = arrive(t, 2.7, 3.4, 0.03) * (1 - sst(3.62, 3.8, t))
    slip = shiver(t, 3.25, 3.72, 6)
    bend(p, (9 * look + 28 * k(0), 11 * look + 27 * k(0.03) + 10 * y + 4 * reach, 8 * look + 17 * k(0.06) - 13 * y + 3 * reach, 6 * look - 14 * k(0.05) + 17 * y - 10 * reach), (0, 0, 3 * k(0.1), 6 * k(0.1)),
         (0, 3 * slip, 3 * slip, 5 * y), ())
    rot(p, "head", 0, 0, 13 * y)
    pos(p, "root", 0, 0, -6.0 * k(0))
    for leg, s in (("leg_head", 1), ("leg_seg_f3", -1)):
        rot(p, leg, -24 * k(0.05) + 22 * s * slip + 9 * y)
    hit = settle(t, 3.9, 1.0, 2.2, 5.0) * (1 - sst(4.5, 4.8, t))
    swell(p, lambda i: (1 + 0.16 * hit - 0.05 * reach * (i > 4), 1 - 0.22 * hit, 1 - 0.05 * hit + 0.17 * reach * (i > 4) + 0.03 * y * (i > 5)))
    # the neck
    n = arrive(t, 4.55, 5.0, 0.05) * (1 - sst(6.0, 6.5, t))
    pull = sst(5.0, 5.75, t) * (1 - sst(6.0, 6.4, t))
    bend(p, (8 * n, 12 * n, 10 * n - 10 * pull, 8 * n - 22 * pull), (), (-5 * n, -10 * n + 6 * pull, -13 * n + 10 * pull, -16 * n + 20 * pull), (0, 0, 5 * n, 8 * n))
    rot(p, "head", 0, 0, -34 * n + 8 * pull)
    pos(p, "root", 0, 0, -1.5 * n)
    feel(p, 20 * look - 40 * k(0) - 14 * y - 30 * n + 50 * max(0, hit), 14 * k(0) + 8 * n)
    lids(p, -0.5 * look + 0.9 * window(t, 1.2, 1.4, 2.3, 2.6) - 0.8 * reach - 0.8 * window(t, 3.7, 3.8, 4.2, 4.5) + 0.95 * window(t, 5.0, 5.15, 5.9, 6.15))
    jaws(p, 22 * window(t, 1.2, 1.5, 2.2, 2.5) + 20 * pull)
    claspers(p, 18 * k(0))
    return p


def tail_chase_play(worm):
    """Something at the far end of it moved. It looks. It keeps quite still, and it moves again. Then it is after it, round and
    round and faster, always a foot behind; has it, holds on with all it has, and finds out whose it is."""
    def turn(t):
        go = 0.0 if t < 1.7 else 1.0 if t > 4.05 else ss(1.7, 2.2, t) * 0.12 + 0.88 * ss(1.95, 4.05, t) ** 1.15
        return 14 * window(t, 1.35, 1.6, 1.62, 1.85) - 720 * go

    def f(t):
        p = {}
        tw = shiver(t, 0.25, 0.8, 3.4) + shiver(t, 1.15, 1.5, 4.0)
        look = sst(0.55, 1.0, t)
        c = 0.42 * look * (1 - sst(1.7, 2.0, t)) + 0.86 * sst(1.7, 2.05, t) + 0.14 * sst(3.95, 4.1, t) - 0.05 * math.sin(TAU * t / 0.42) * window(t, 2.0, 2.3, 3.7, 3.9)
        out = arrive(t, 4.85, 5.02, 0.10, 2.6, 5.0)
        c *= 1 - min(1.0, out)
        over = max(0.0, out - 1) * 4 - 0.0
        b = 0.25 * look * (1 - sst(1.7, 2.0, t)) + sst(1.7, 2.1, t) * (1 - min(1.0, out))
        bend(p, (4 * look * (1 - ss(1.7, 2, t)), 5 * look * (1 - ss(1.7, 2, t)), 0, 0), (0, 0, 2 * abs(tw), 4 * abs(tw)),
             (41 * c, 42 * c, 42 * c, 44 * c), (39 * b - 8 * over, 40 * b - 8 * over, 40 * b, 40 * b + 0 * over))
        for i, bone in enumerate(BACK):
            rot(p, bone, 0, (0, 3, 9, 16)[i] * tw, 0)
        tug = shiver(t, 4.2, 4.8, 6.5)
        for i, s in enumerate(ORDER):
            rot(p, s, 0, 1.6 * tug * (1 if i % 2 else -1), 0)
        ouch = window(t, 4.86, 5.0, 5.12, 5.5)
        swell(p, lambda i: (1 - 0.08 * ouch + 0.05 * window(t, 4.1, 4.2, 4.8, 4.9), 1 - 0.06 * ouch, 1 + 0.15 * ouch))
        # and looks at it once more, along its other side
        l2 = held(t, 5.55, 5.9, 6.5, 7.0)
        bend(p, (6 * l2, 8 * l2, 8 * l2, -8 * l2), (0, 0, 3 * l2, 7 * l2), (-16 * l2, -22 * l2, -26 * l2, -30 * l2), (0, -4 * l2, -8 * l2, -12 * l2))
        rot(p, "head", 0, 0, -12 * l2)
        dizzy = math.sin(TAU * (t - 5.1) / 0.75) * window(t, 5.1, 5.3, 5.5, 6.0)
        for s in FRONT:
            rot(p, s, 0, 5 * dizzy, 3 * dizzy)
        chase = window(t, 1.75, 1.95, 3.95, 4.05)
        for i, leg in enumerate(LEG_OF):
            rot(p, leg, 30 * math.sin(TAU * 5.2 * t + 1.6 * i) * chase)
        jaws(p, 30 * chase + 34 * window(t, 3.75, 3.9, 4.02, 4.1) - 8 * window(t, 4.1, 4.15, 4.8, 4.88) + 30 * ouch)
        lids(p, -0.6 * look * (1 - ss(4.05, 4.15, t)) + 0.7 * window(t, 4.1, 4.2, 4.75, 4.85) - 1.0 * window(t, 4.8, 4.9, 5.5, 5.8) + 1.3 * blink(t, 5.62, 6.35))
        feel(p, 20 * look * (1 - ss(1.7, 1.9, t)) - 55 * chase - 40 * ouch, 10 * look, 24 * look * (1 - ss(1.7, 1.9, t)) - 55 * chase - 40 * ouch)
        # round the middle of the ring it makes, not round its own
        a = turn(t)
        mid = np.array([11.0 * min(1, c * 1.1) * (1 if a else 0), 0, 0, 1])
        q = worm.rig.local("root", (0, a, 0)) @ mid - mid
        rot(p, "root", 0, a, 0)
        pos(p, "root", float(-q[0]), 0, float(q[2]))
        return p
    return unwind(worm.moment(7.2, f, up=lambda t: 5.0 * arc(t, 4.87, 5.15), fps=40))


def moss_sneeze(t):
    """It goes over the moss with its nose in it, up one side and down the other, and draws one good breath. That was a
    mistake: up goes the head, a jerk, and another; nothing; it lets itself down; and then it does come, and takes the whole
    of it backward off the ground."""
    p = {}
    low = held(t, 0.05, 0.45, 1.75, 2.0)
    s = (math.sin(TAU * (t - 0.4) / 1.15) + 0.35 * math.sin(TAU * (t - 0.4) / 0.5)) * window(t, 0.4, 0.65, 1.45, 1.75)
    bend(p, (-2 * low, -3 * low, -3 * low, 3 * low), (7 * low, 8 * low, 5 * low, 0), (5 * s, 8 * s, 10 * s, 16 * s), (0, 0, -3 * s, -5 * s))
    rot(p, "head", 0, 0, 9 * s)
    jerk = lambda a: arrive(t, a, a + 0.12, 0.1, 3.0, 8.0)
    b = (0.3 * jerk(1.95) + 0.35 * jerk(2.25) + 0.35 * jerk(2.55)) * (1 - 0.6 * sst(2.8, 3.05, t)) * (1 - sst(SNEEZE - 0.04, SNEEZE + 0.03, t))
    b += 0.75 * window(t, 3.1, 3.2, SNEEZE - 0.02, SNEEZE + 0.05)
    bend(p, (17 * b, 18 * b, 12 * b, 6 * b), (0, 0, 3 * b, 5 * b))
    go = settle(t, SNEEZE, 1.0, 1.5, 3.8) * (1 - sst(4.05, 4.3, t))
    bend(p, (4 * go, 3 * go, -6 * go, -34 * go), (12 * go, 14 * go, 12 * go, 10 * go))
    hit = settle(t, SNEEZE + 0.34, 1.0, 2.4, 6.0) * (1 - sst(4.1, 4.4, t))
    swell(p, lambda i: (1 + 0.05 * b - 0.09 * go + 0.12 * hit, 1 + 0.07 * b * (i > 4) - 0.08 * go - 0.16 * hit, 1 - 0.07 * b - 0.10 * go))
    feel(p, 40 * low + 12 * s - 52 * b + 64 * go, 10 * low, 36 * low - 30 * b + 90 * go)
    lids(p, 0.4 * low + 0.75 * b + 1.0 * window(t, SNEEZE - 0.06, SNEEZE, SNEEZE + 0.2, SNEEZE + 0.35) - 1.0 * window(t, SNEEZE + 0.36, SNEEZE + 0.45, 4.2, 4.5))
    jaws(p, 16 * low * abs(math.sin(TAU * 1.7 * t)) + 26 * b + 30 * window(t, SNEEZE - 0.05, SNEEZE + 0.03, SNEEZE + 0.15, SNEEZE + 0.4))
    # it wipes its face on the ground, both sides
    w = window(t, 4.25, 4.45, 5.2, 5.6)
    r = math.sin(TAU * (t - 4.4) / 0.62) * w
    bend(p, (-2 * w, -3 * w, -3 * w, 4 * w), (), (4 * r, 7 * r, 10 * r, 14 * r))
    rot(p, "head", 0, 0, 27 * r)
    lids(p, 0.7 * w)
    feel(p, 30 * w, 12 * w)
    return p


BREATHS = ((0.2, 2.9), (3.3, 5.2), (5.5, 7.7))


def stood(t):
    """How it lies about: three breaths, no two the same, each starting at the tail; the head looks to one side for as long
    as it likes and then to the other; feelers, feet and tail each see to themselves."""
    p = {}

    def breath(i):
        u = t - 0.09 * i
        return sum(k * window(u, a, a + 0.42 * (b - a), a + 0.5 * (b - a), b) for (a, b), k in zip(BREATHS, (1.0, 0.55, 0.75)))
    swell(p, lambda i: (1 + 0.055 * breath(i), 1 + 0.10 * breath(i), 1))
    left = lambda d: held(t - d, 0.7, 1.15, 2.2, 2.75, 0.06) + 0.35 * window(t - d, 1.6, 1.75, 2.1, 2.5)
    right = lambda d: held(t - d, 3.9, 4.6, 5.9, 6.7, 0.04)
    bend(p, (0, 0, 2 * breath(7), 5 * breath(8) - 9 * window(t, 2.9, 3.2, 3.5, 3.9)), (),
         (0, 4 * left(0.16) - 3 * right(0.2), 7 * left(0.08) - 6 * right(0.1), 17 * left(0) - 15 * right(0)),
         (0, 2 * right(0.3), 5 * right(0.4) - 4 * left(0.4), 9 * right(0.5) - 8 * left(0.5) + 14 * shiver(t, 5.1, 5.5, 3.6)))
    rot(p, "head", 0, 0, 5 * left(0.1) - 7 * right(0.12))
    for s, sg, ph in (("l", 1, 0.0), ("r", -1, 1.0)):
        a = window(t, 0.9 + 2.6 * ph, 1.05 + 2.6 * ph, 1.2 + 2.6 * ph, 1.7 + 2.6 * ph) + 0.6 * window(t, 5.4 - 0.7 * ph, 5.6 - 0.7 * ph, 5.7 - 0.7 * ph, 6.4 - 0.7 * ph)
        lag = window(t, 1.0 + 2.6 * ph, 1.18 + 2.6 * ph, 1.3 + 2.6 * ph, 1.9 + 2.6 * ph) + 0.6 * window(t, 5.5 - 0.7 * ph, 5.72 - 0.7 * ph, 5.82 - 0.7 * ph, 6.6 - 0.7 * ph)
        rot(p, "feeler_" + s, 17 * a, -sg * 8 * a, 0)
        rot(p, "feeler_" + s + "_tip", 24 * lag, 0, 0)
    lids(p, max(blink(t, 1.95, 4.0, 6.75, 7.0), 0.18 * breath(8)))
    jaws(p, 14 * (window(t, 4.9, 5.0, 5.02, 5.15) + window(t, 5.2, 5.3, 5.32, 5.5)))
    rot(p, "leg_seg_f3", -16 * arc(t, 3.0, 3.45))
    rot(p, "leg_tail", 15 * arc(t, 6.2, 6.6))
    claspers(p, 9 * window(t, 5.0, 5.2, 5.6, 6.0))
    return p


def idle_itch(t):
    """An itch, half way down. It bends round for it as far as it goes, mandibles working, and is a hand short; tries it from
    the other side; stands on one foot and thinks; and shakes itself, which will have to do."""
    p = {}
    side = lambda d: held(t - d, 0.5, 1.1, 2.7, 3.15, 0.04) - held(t - d, 3.2, 3.75, 4.9, 5.4, 0.04)
    more = window(t, 1.6, 1.85, 2.5, 2.7) - window(t, 4.0, 4.25, 4.7, 4.95)
    want = abs(more)
    bend(p, (4 * abs(side(0.12)), 5 * abs(side(0.08)), 4 * abs(side(0.04)), -14 * abs(side(0))), (),
         (17 * side(0.15) + 5 * more, 23 * side(0.1) + 6 * more, 29 * side(0.05) + 7 * more, 34 * side(0) + 8 * more), (9 * side(0.1), 12 * side(0.15), 10 * side(0.2), 8 * side(0.25)))
    rot(p, "head", 0, 0, 17 * side(0.03))
    nip = abs(math.sin(TAU * 3.0 * t)) * window(t, 1.2, 1.35, 2.6, 2.75) + abs(math.sin(TAU * 3.4 * t)) * window(t, 3.8, 3.95, 4.8, 4.95)
    jaws(p, 26 * nip)
    swell(p, lambda i: (1 - 0.03 * want * (i > 4), 1, 1 + 0.07 * want * (i > 4)))
    rot(p, "leg_seg_b3", 26 * abs(math.sin(TAU * 2.6 * (t - 1.7))) * window(t, 1.7, 1.8, 2.5, 2.6))
    feel(p, -34 * abs(side(0)), 0, -20 * abs(side(0)) + 12 * nip)
    lids(p, 0.35 * abs(side(0)) + 0.4 * want + 1.0 * window(t, 5.75, 5.85, 6.4, 6.55))
    quake(p, lambda i: shiver(t, 5.65, 6.6, 5.8, 0.045 * (8 - i)), 6, 8)
    return p


def idle_nod(t):
    """It is falling asleep on its feet. The head goes down a little, and a little more, one feeler after the other; the
    front of it follows; and it catches itself with a start and looks about to see whether anybody saw. It goes again."""
    p = {}
    d1, d2, d3 = sst(0.4, 1.3, t), sst(1.7, 2.4, t), sst(2.7, 3.6, t)
    down = (0.35 * d1 + 0.3 * d2 + 0.35 * d3) * (1 - sst(4.0, 4.14, t))
    again = 0.5 * window(t, 6.0, 6.9, 7.2, 8.0)
    start = settle(t, 4.02, 1.0, 1.3, 3.4) * (1 - sst(4.9, 5.2, t))
    look = held(t, 4.7, 4.92, 5.3, 5.5) - held(t, 5.35, 5.6, 5.95, 6.4)
    d = down + again
    list_ = 0.7 * d3 * (1 - sst(4.0, 4.14, t))
    bend(p, (-1 * d + 11 * start, -2 * d + 12 * start, -4 * d + 9 * start, -12 * d - 6 * start), (0, 0, 3 * start, 6 * start), (2 * list_, 4 * look + 3 * list_, 7 * look + 5 * list_, 21 * look + 8 * list_))
    rot(p, "head", 0, 0, 22 * list_ + 6 * look)
    rot(p, "seg_mid", 0, 0, 5 * list_)
    swell(p, lambda i: (1 + 0.05 * d, 1 - (0.05 + 0.02 * (i > 5)) * d + 0.05 * window(t - 0.07 * i, 2.0, 2.8, 3.0, 3.9), 1))
    for s, a in (("l", 0.0), ("r", 0.45)):
        dr = (0.5 * sst(0.7 + a, 1.6 + a, t) + 0.5 * sst(2.3 + a, 3.4 + a, t)) * (1 - sst(4.0, 4.12, t)) + again
        rot(p, "feeler_" + s, 46 * dr - 40 * start, 0, 0)
        rot(p, "feeler_" + s + "_tip", 40 * dr - 56 * settle(t, 4.08, 1.0, 1.6, 3.4) * (1 - sst(4.9, 5.2, t)), 0, 0)
    lids(p, min(1.0, 1.15 * down + 1.4 * again) - 1.0 * window(t, 4.02, 4.1, 4.6, 4.9) + 1.2 * blink(t, 5.33))
    return p


def idle_listen(t):
    """Something, over there. The front of it comes up and stops, one feeler forward and the other back; it tries the other
    way about, taller; lets the air out, and lies down again by stages."""
    p = {}
    a = held(t, 0.35, 0.62, 5.0, 6.3, 0.1)
    b = held(t, 2.7, 3.05, 4.3, 5.0, 0.08)
    turn = held(t, 0.4, 0.75, 2.5, 2.85) * 0.8 - held(t, 2.75, 3.1, 4.4, 5.2)
    stage = 0.35 * window(t, 5.1, 5.35, 5.6, 5.9)
    bend(p, (9 * a + 8 * b + 2 * stage, 10 * a + 8 * b, 7 * a + 4 * b, -15 * a - 14 * b - 8 * stage), (0, 0, 2 * a, 3 * a), (3 * turn, 6 * turn, 9 * turn, 17 * turn), (0, 0, -3 * turn, -6 * turn))
    rot(p, "head", 0, 0, 14 * turn)
    for s, sg, ph in (("l", 1, 1), ("r", -1, -1)):
        q = ph * (window(t, 0.75, 0.95, 2.4, 2.7) - window(t, 3.1, 3.3, 4.2, 4.6))
        jit = shiver(t, 1.3, 1.7, 7) + shiver(t, 3.6, 4.0, 7)
        rot(p, "feeler_" + s, 12 * a + 34 * q, -sg * 10 * a, 0)
        rot(p, "feeler_" + s + "_tip", 26 * q + 14 * jit, 0, 0)
    sigh = window(t, 4.9, 5.2, 5.5, 6.4)
    swell(p, lambda i: (1 + 0.05 * sigh, 1 + 0.06 * b - 0.05 * sigh, 1))
    lids(p, -0.7 * a * (1 - sst(4.7, 5.0, t)) + 1.3 * blink(t, 2.62, 4.75) + 0.4 * sigh)
    rot(p, "leg_head", -18 * window(t, 1.0, 1.3, 2.0, 2.4) * a)
    return p


# two of them, chest to chest: from standing face to face to one on its back foot, tick for tick
CLINCH, GIVE = 1.1, 3.9


def wrestle(t, wins):
    """Two draw themselves up against each other, higher than high, come together, and lean. It goes one way, it goes the
    other; one finds it has nothing left to lean on. The winner stands there; the loser shakes itself and pretends."""
    p = {}
    s = 1 if wins else -1
    lag = 0.0 if wins else 0.13
    size = held(t - lag, 0.05, 0.4, 0.62, 0.8)
    up = arrive(t - lag, 0.62, CLINCH, 0.08) * (1 - (sst(5.0, 5.7, t) if wins else sst(GIVE, GIVE + 0.22, t)))
    hit = settle(t, CLINCH, 1.0, 2.4, 5.0) * (1 - sst(2.0, 2.3, t))
    # who has the upper hand: + it is pushing the other back
    push = s * (0.7 * window(t, 1.35, 1.75, 1.95, 2.4) - 0.9 * window(t, 2.3, 2.75, 2.95, 3.4) + 1.0 * sst(3.35, GIVE, t) * (1 - sst(GIVE, GIVE + 0.5, t)))
    sway = math.sin(TAU * t / 1.05) * window(t, 1.3, 1.6, 3.4, GIVE)
    bend(p, (9 * size + 30 * up - 7 * push, 10 * size + 28 * up - 9 * push, 7 * size + 14 * up - 4 * push, -18 * size - 40 * up - 6 * push), (0, 0, 2 * up, 5 * up + 4 * push),
         (4 * sway, 6 * sway, 6 * sway, 12 * s * up + 4 * sway), (0, 3 * sway, 5 * sway, 8 * sway))
    rot(p, "head", 0, 0, 16 * s * up)
    pos(p, "root", 0, 0, -2.6 * push + 1.5 * hit)
    pd = math.sin(TAU * 3.1 * t + (0 if wins else 1.4)) * window(t, CLINCH, CLINCH + 0.2, GIVE - 0.1, GIVE + 0.1)
    rot(p, "leg_head", 26 * pd)
    rot(p, "leg_seg_f3", -26 * pd)
    feel(p, 24 * size - 44 * up, 12 * size, 20 * size - 34 * up + 10 * pd)
    jaws(p, 28 * up * (0.6 + 0.4 * pd))
    lids(p, -0.5 * size + 0.45 * up * (1 - sst(GIVE, GIVE + 0.3, t)) + 0.9 * window(t, CLINCH - 0.03, CLINCH + 0.03, CLINCH + 0.1, CLINCH + 0.25))
    if wins:
        proud = held(t, GIVE + 0.35, GIVE + 0.7, 4.9, 5.4)
        bend(p, (0, 2 * proud, 3 * proud, 14 * proud), (), (), (0, 0, 0, 12 * shiver(t, 4.3, 5.3, 3.0)))
        claspers(p, 24 * proud)
    else:
        down = settle(t, GIVE + 0.2, 1.0, 1.9, 4.0) * (1 - sst(4.9, 5.1, t))
        flat = held(t, GIVE + 0.18, GIVE + 0.32, 4.6, 4.95)
        bend(p, (-2 * flat, -3 * flat, -2 * flat, 5 * flat), (9 * max(0, down), 12 * max(0, down), 10 * max(0, down), 8 * max(0, down)), (8 * flat, 11 * flat, 12 * flat, 14 * flat))
        swell(p, lambda i: (1 + 0.14 * down, 1 - 0.2 * down, 1 - 0.07 * down))
        rot(p, "head", 0, 0, 14 * flat)
        quake(p, lambda i: shiver(t, 4.75, 5.6, 6.0, 0.04 * (8 - i)), 5, 7)
        lids(p, 0.8 * window(t, GIVE + 0.15, GIVE + 0.25, 4.4, 4.6))
        feel(p, 40 * flat, 10 * flat)
    return p


HOOPS = ((1.0, 1.75), (3.0, 3.75))


def hoop_play(worm):
    """The calf has watched. It draws itself up into the hoop like the big one, or nearly: one end is always further than the
    other. It wavers, has it, has it no longer, and is on its side. The second time it lets go in time, and goes up a hand's
    breadth, and has done it."""
    def spin(t):
        w = math.sin(TAU * t / 0.55) * window(t, 0.75, 1.1, 1.5, 1.7)
        return 9 * w + 78 * arrive(t, 1.65, 1.95, 0.08, 2.4, 5.0) * (1 - arrive(t, 2.25, 2.6, 0.06, 2.0, 6.0))

    def body(t):
        p = {}
        a = held(t, 0.15, 0.95, 1.7, 1.85, 0.03)
        b = sst(2.8, 3.55, t) * (1 - sst(3.68, 3.76, t))
        w = math.sin(TAU * t / 0.55) * window(t, 0.6, 1.0, 1.5, 1.7)
        bend(p, (-(22 + 3 * w) * a, -(22 + 3 * w) * a, -18 * a, 40 * a), (-(19 - 4 * w) * a, -(19 - 4 * w) * a, -14 * a, 30 * a))
        hoop(p, 23 * b)
        lie = window(t, 1.75, 1.95, 2.2, 2.5)
        bend(p, (4 * lie, 6 * lie, 6 * lie, 6 * lie), (4 * lie, 7 * lie, 8 * lie, 8 * lie))
        for i, leg in enumerate(LEG_OF):
            rot(p, leg, 34 * math.sin(TAU * 3.4 * t + 1.7 * i) * lie)
        air = window(t, 3.72, 3.84, 3.92, 4.12)
        bend(p, (4 * air, 9 * air, 12 * air, 12 * air), (4 * air, 9 * air, 13 * air, 13 * air))
        hit = lambda i: settle(t, 4.12 + 0.02 * (8 - i), 1.0, 2.5, 5.5) * (1 - sst(4.7, 4.95, t))
        swell(p, lambda i: (1 + 0.16 * hit(i) + 0.05 * (a + b), 1 - 0.24 * hit(i) - 0.05 * (a + b), 1 + 0.08 * air))
        up = held(t, 4.55, 4.85, 5.2, 5.7)
        bend(p, (20 * up, 22 * up, 14 * up, -30 * up), (), (), (0, 0, 5 * shiver(t, 4.6, 5.5, 3.6), 15 * shiver(t, 4.6, 5.5, 3.6)))
        feel(p, -60 * (a + b) + 40 * air + 26 * up, 12 * (air + up))
        lids(p, 0.5 * (a + b) - 0.9 * window(t, 1.55, 1.7, 1.95, 2.2) - 0.8 * (air + up) + 1.3 * blink(t, 2.1, 5.0))
        jaws(p, 26 * (air + up))
        return p
    return rolled(worm, 5.8, spin, body, up=lambda t: 0.0)


def vaulter():
    w = Worm()
    lay = lambda length, fn, **k: lambda: w.moment(length, fn, **k)

    def idle():
        w.guess = (0.0, 0.0)
        c = closed(w.once(8.0, lambda t: w.lie(stood(t)), fps=20, loop=True))
        for leg in LEG_OF:  # from nothing, as every other clip has them
            ks = [k["post"]["vector"] for k in c["bones"].get(leg, {}).get("rotation", {}).values()]
            for v, was in zip(ks, [list(ks[0])] * len(ks) if ks else []):
                v[:] = [round(x - y, 3) for x, y in zip(v, was)]
        return c
    return {
        "edge_peek": lambda: edge_peek(w), "hop_play": lay(5.2, hop_play), "dust_shake": lambda: dust_shake(w), "trunk_rub": lay(6.8, trunk_rub),
        "tail_chase_play": lambda: tail_chase_play(w), "moss_sneeze": lay(5.8, moss_sneeze), "idle": idle,
        "idle_itch": lay(7.0, idle_itch), "idle_nod": lay(8.4, idle_nod), "idle_listen": lay(6.8, idle_listen),
        "wrestle_play": lay(5.9, lambda t: wrestle(t, True)), "wrestled_play": lay(5.9, lambda t: wrestle(t, False)), "hoop_play": lambda: hoop_play(w),
    }


def closed(c):
    """A loop that ends a little off where it began is brought round over its whole length."""
    for tracks in c["bones"].values():
        for keys in tracks.values():
            if isinstance(keys, dict) and "vector" not in keys and len(keys) > 1:
                ks = [(float(t), k.get("vector") or k["post"]["vector"]) for t, k in keys.items()]
                (a, first), (b, last) = ks[0], ks[-1]
                off = [y - x for x, y in zip(first, last)]
                for t, v in ks:
                    v[:] = [round(x - d * (t - a) / (b - a), 3) for x, d in zip(v, off)]
    return c


# ================================================================ the Breath Grazer
BEATS = ((0.25, 1.0), (1.55, 0.7), (4.7, 1.15), (6.1, 0.6))


def scull(t, beats=BEATS, lag=0.0):
    """Lazy strokes, each up slowly and down at once; and how high the body rides on them, sinking till the next."""
    u = t - lag
    wing = sum(k * (window(u, a, a + 0.42, a + 0.44, a + 0.66) - 0.75 * window(u, a + 0.5, a + 0.72, a + 0.8, a + 1.35)) for a, k in beats)
    ride = sum(k * window(u, a + 0.55, a + 0.95, a + 1.0, a + 2.4) for a, k in beats)
    return wing, ride


def hung(t):
    """How it hangs there: a stroke, another, and then none for as long as it can put it off, till it has sunk so far that it
    must; it looks to one side; the lid comes half down and goes up again; the orbs come after everything, each in its time."""
    p = {}
    (w, r), (w2, _), (w3, _) = scull(t), scull(t, lag=0.07), scull(t, lag=0.16)
    sink = window(t, 2.6, 4.2, 4.9, 5.5)
    look = held(t, 2.5, 3.1, 4.3, 4.85, 0.05) - 0.6 * held(t, 5.8, 6.3, 7.0, 7.7, 0.05)
    drowse = window(t, 3.3, 4.2, 4.6, 4.75)
    pos(p, "body", 0, 2.4 * r - 2.6 * sink, 0.8 * sink)
    rot(p, "body", 3.0 * w2 + 3.5 * sink, 5 * look, 2.5 * look)
    rot(p, "head", -3.0 * w3 + 6 * drowse, 15 * look, -5 * look)
    bg.lid(p, 0.45 * drowse - 0.3 * window(t, 4.7, 4.8, 5.1, 5.7) + 0.75 * max(window(t, 1.3, 1.37, 1.4, 1.52), window(t, 6.7, 6.77, 6.8, 6.92)))
    bg.fins(p, 17 * w, 7 * max(0, -w), 13 * w3, 15 * w2, 6 * max(0, -w2), 12 * scull(t, lag=0.2)[0])
    for i, n in enumerate(BUDS):
        _, late = scull(t, lag=0.35 + 0.13 * i)
        bg.bud(p, n, -11 * (r - late) - 5 * sink, 4 * window(t - 0.2 * i, 3.0, 3.6, 4.6, 5.6), 5 * (look if i != 1 else 0.4 * look))
        k = 1 + 0.04 * window(t - 0.5 * i, 0.6, 1.6, 1.8, 3.2) + 0.03 * window(t - 0.4 * i, 4.4, 5.2, 5.4, 6.8)
        scl(p, "sac_" + n, k, k, k)
    _, late = scull(t, lag=0.3)
    rot(p, "tail", 7 * (r - late) - 4 * sink, -8 * look)
    _, later = scull(t, lag=0.5)
    rot(p, "tail_end", 9 * (r - later) - 5 * sink, -12 * look + 9 * shiver(t, 7.0, 7.5, 3.5))
    return p


def trunk_scratch(t):
    """A trunk, and just the right one. It looks it up and down, brings its flank round to it, folds that wing away and leans:
    a pull, a short one, and a long one with the lid coming down of itself. It stays there. One more. It has to shake
    itself to get away from it."""
    p = {}
    look = window(t, 0.0, 0.3, 0.45, 0.8)
    k = lambda d: arrive(t - d, 0.55, 1.25, 0.05, 1.2, 4.0) * (1 - sst(5.75, 6.45, t - d))
    along = lambda d: (-6.5 * sst(1.35, 1.95, t - d) + 5.5 * sst(2.15, 2.5, t - d) - 3.5 * sst(2.6, 2.95, t - d) + 10.0 * sst(3.15, 4.2, t - d)
                       - 9.5 * sst(5.0, 5.35, t - d) + 4.0 * sst(5.5, 6.2, t - d))
    v = (along(0.0) - along(0.12)) / 1.4
    bliss = window(t, 3.2, 3.8, 4.8, 5.0)
    trem = 0.7 * shiver(t, 3.7, 4.5, 8)
    out = shiver(t, 6.0, 6.75, 4.0)
    rot(p, "body", 3 * k(0) - 4 * bliss, 82 * k(0) + 5 * v, -20 * k(0.1) + trem + 9 * out)
    pos(p, "body", along(0) * k(0) + 0.0, 1.2 * abs(v) - 1.0 * bliss, -9.0 * k(0.08) + 5 * window(t, 0.1, 0.4, 0.5, 0.9))
    rot(p, "head", -20 * look + 24 * window(t, 0.35, 0.55, 0.6, 0.8) - 14 * bliss, -20 * k(0) * (1 - bliss) + 10 * v, -16 * k(0.1) + 12 * out)
    bg.lid(p, -0.5 * look + 0.35 * k(0.2) + 0.65 * bliss - 0.9 * window(t, 5.9, 6.05, 6.3, 6.6))
    row = math.sin(TAU * t / 0.95) * k(0)
    # on this side it folds up between it and the trunk; the other one holds it there
    bg.fins(p, -22 * k(0), 58 * k(0), -24 * k(0) + 10 * out, 16 * k(0) + 13 * row, 0, 12 * k(0) + 13 * math.sin(TAU * (t - 0.14) / 0.95) * k(0) + 10 * out)
    for i, n in enumerate(BUDS):
        d = 0.2 + 0.08 * i
        late = (along(0) - along(d)) / 2.0
        bg.bud(p, n, (-26, 6, 14)[i] * k(d) + 16 * settle(t, 5.36 + 0.06 * i, 1.0, 1.6, 3.4) * (1 - sst(6.6, 6.9, t)), (-8, 10, 0)[i] * k(d), 7 * late + 15 * shiver(t, 6.05, 6.9, 3.6, 0.05 * i))
    rot(p, "tail", 5 * k(0.1), 9 * v - 9 * k(0.15))
    rot(p, "tail_end", 6 * k(0.2), 13 * (along(0.1) - along(0.26)) / 1.6 - 10 * k(0.2) + 14 * out)
    return p


BUMP = 3.4  # nod_bump: tick 68


def nod_bump(t):
    """Asleep on the wing. The lid comes down by thirds, one fin forgets to stroke, it lists and sinks and slides on ahead;
    and there is a wall there. Everything it has goes on past it. It stares at the wall. The wall does nothing. It gives it
    a breath to be going on with, and backs off as if it had been about to."""
    p = {}
    dr = lambda d: (0.3 * sst(0.3, 0.9, t - d) + 0.3 * sst(1.2, 1.8, t - d) + 0.4 * sst(2.1, 2.9, t - d)) * (1 - sst(BUMP, BUMP + 0.1, t))
    catch = window(t, 1.95, 2.05, 2.1, 2.4)
    hit = settle(t, BUMP, 1.0, 1.1, 2.6) * (1 - sst(4.9, 5.2, t))
    row = math.sin(TAU * t / 1.1) * window(t, 0.0, 0.3, 1.0, 2.2)
    wide = window(t, BUMP + 0.02, BUMP + 0.12, 5.2, 5.7)
    lean = held(t, 4.7, 5.1, 5.35, 5.6, 0.06)
    huff = window(t, 5.5, 5.62, 5.9, 6.4)
    flap = math.sin(TAU * (t - BUMP - 0.1) / 0.36) * window(t, BUMP + 0.08, BUMP + 0.2, BUMP + 0.7, BUMP + 1.1)
    rot(p, "body", 10 * dr(0.1) - 17 * hit + 6 * lean - 11 * huff, 14 * sst(5.9, 6.4, t) * (1 - sst(6.8, 7.4, t)), 14 * dr(0.15) - 6 * catch + 4 * hit)
    pos(p, "body", 0, -6.0 * dr(0.2) + 1.5 * row + 2.0 * wide, 7.5 * hit - 4 * lean + 5 * huff)
    up = held(t, 3.95, 4.15, 4.5, 4.75)
    rot(p, "head", 17 * dr(0) - 14 * catch + 13 * hit - 24 * up + 8 * lean + 16 * huff, 0, -8 * dr(0))
    bg.lid(p, min(1.0, 1.05 * dr(0)) - 0.3 * catch - 1.0 * wide * (1 - 0.6 * lean) + 0.85 * window(t, 5.5, 5.6, 6.2, 6.6))
    bg.fins(p, 9 * row - 20 * dr(0.1) + 30 * flap - 10 * max(0, hit), 26 * dr(0.1) - 16 * wide * (1 - lean), 11 * row - 16 * dr(0.2) + 26 * flap,
            4 * row - 28 * dr(0) + 26 * flap - 10 * max(0, hit), 40 * dr(0) - 16 * wide * (1 - lean), 4 * row - 24 * dr(0.1) + 24 * flap)
    for i, n in enumerate(BUDS):
        # they had no wall
        go = settle(t, BUMP + 0.05 + 0.04 * i, 1.0, 1.0, 2.2) * (1 - sst(5.2, 5.6, t))
        bg.bud(p, n, -34 * dr(0.25 + 0.1 * i) + 66 * go - 18 * huff, 12 * go, 6 * dr(0.3))
        sacs(p, 1 - 0.07 * dr(0.2) + 0.08 * window(t, 5.0, 5.4, 5.5, 5.9), (n,))
    rot(p, "tail", -12 * dr(0.2) + 26 * hit)
    rot(p, "tail_end", -14 * dr(0.3) + 30 * settle(t, BUMP + 0.1, 1.0, 1.1, 2.6) * (1 - sst(4.9, 5.2, t)))
    scl(p, "mouth", 1 + 0.08 * huff, 1 - 0.2 * dr(0) + 0.2 * huff, 1)
    return p


def orb_play(m):
    """One of its own orbs swings by the corner of its eye. It looks round at it, and the orb goes; it goes after it, and the
    orb goes on ahead, all the way round; and then a snap to the wrong side, and it has it. It holds it very still. It
    lets go to look, and off it goes."""
    def f(t):
        p = {}
        look = window(t, 0.25, 0.6, 0.95, 1.25)
        turn = -360 * (0.08 * ss(0.95, 1.5, t) + 0.92 * ss(1.15, 3.35, t))
        go = window(t, 1.0, 1.45, 2.9, 3.4)
        snap_ = arrive(t, 3.35, 3.55, 0.12, 2.4, 5.0) * (1 - sst(4.85, 5.0, t))
        ping = settle(t, 4.92, 1.0, 1.7, 2.6) * (1 - sst(6.0, 6.4, t))
        proud = held(t, 3.75, 4.05, 4.5, 4.8)
        flap = lambda d: math.sin(TAU * (t - d) / 0.46) * go
        rot(p, "body", -5 * go + 5 * snap_ - 9 * proud, turn - 12 * window(t, 0.95, 1.1, 1.12, 1.4) * -1 - 16 * snap_, 27 * go - 7 * snap_)
        pos(p, "body", -3 * go, 2.5 * go + 1.2 * flap(0.12) + 3 * proud, 0)
        rot(p, "head", 5 * look - 5 * snap_ - 8 * proud + 12 * ping, -34 * look - 30 * go - 27 * snap_, -10 * look - 9 * snap_ + 6 * proud)
        bg.lid(p, -0.7 * look - 0.6 * go + 0.5 * snap_ - 0.9 * window(t, 4.9, 5.0, 5.4, 5.8) + 0.9 * max(window(t, 0.62, 0.69, 0.72, 0.84), window(t, 5.5, 5.57, 5.6, 5.72)))
        bg.fins(p, 8 * go + 25 * flap(0), 12 * go, 24 * flap(0.1), 18 * go + 22 * flap(0.05), 0, 22 * flap(0.15))
        # the left one: always just out of reach, then in its mouth
        rot(p, "tether_left_a", -14 * look - 16 * go - 34 * snap_ + 40 * ping, 34 * look + 58 * go + 92 * snap_ - 34 * ping, 0)
        rot(p, "tether_left_b", -6 * go - 8 * snap_ + 34 * ping, 24 * look + 36 * go + 66 * snap_ - 40 * ping, 0)
        bite = snap_ * (1 + 0.5 * math.sin(TAU * 1.5 * t) * proud)
        scl(p, "sac_left", 1 + 0.08 * bite, 1 - 0.16 * bite, 1 + 0.08 * bite)
        for i, n in enumerate(("right", "top")):
            bg.bud(p, n, -12 * go + 18 * settle(t, 3.5 + 0.07 * i, 1.0, 1.5, 3.0) * (1 - sst(4.6, 4.9, t)) + 14 * ping, (-18, 0)[i] * go, 16 * go)
        gape = window(t, 1.3, 1.5, 3.3, 3.55) * 0.5 + window(t, 3.2, 3.36, 3.42, 3.52)
        scl(p, "mouth", 1 + 0.1 * gape, 1 + 0.35 * gape - 0.12 * proud, 1 + 0.25 * gape)
        rot(p, "tail", 0, -20 * go + 12 * snap_)
        rot(p, "tail_end", 0, -26 * go + 16 * snap_)
        return p
    return unwind(m.moment(6.5, f, fps=36))


WHEEL = (0.9, 5.7)


def wheel_sail(t):
    """It goes round, for the going round: two long strokes to get up to it, and then it lies over on one wing with the other
    straight up and lets it carry, the orbs strung out through the turn; strokes again, half way; and stands up on the air
    to stop."""
    p = {}
    w, r = scull(t, ((0.15, 1.7), (0.95, 1.9), (3.3, 1.8), (4.05, 1.3)))
    w2, _ = scull(t, ((0.15, 1.7), (0.95, 1.9), (3.3, 1.8), (4.05, 1.3)), 0.13)
    b = lambda d: arrive(t - d, WHEEL[0], 1.8, 0.05, 1.0, 3.0) * (1 - sst(5.2, 5.9, t - d))
    ease = window(t, 3.1, 3.5, 4.2, 4.8)
    flare = arrive(t, 5.45, 5.9, 0.08) * (1 - sst(6.3, 7.0, t))
    drag = lambda d: b(d)
    rot(p, "body", 7 * b(0) - 34 * flare, 0, -(40 - 15 * ease) * b(0) + 9 * window(t, 0.55, 0.85, 0.9, 1.3))
    pos(p, "body", 0, 2.0 * r + 3 * flare, -3 * b(0) + 3 * flare)
    rot(p, "head", -5 * b(0) + 17 * flare, 16 * b(-0.15), 20 * b(0.05))
    bg.lid(p, 0.35 * window(t, 2.0, 2.6, 3.0, 3.4) - 0.7 * flare)
    bg.fins(p, 15 * w + 15 * b(0.1) + 30 * flare, 10 * max(0, -w) - 12 * flare, 12 * w2 + 10 * b(0.2) + 20 * flare, 15 * w - 5 * b(0.1) + 28 * flare, 10 * max(0, -w) - 12 * flare, 12 * w2 + 9 * b(0.2) + 18 * flare)
    for i, n in enumerate(BUDS):
        d = 0.25 + 0.1 * i
        rot(p, "tether_%s_a" % n, -24 * drag(d) + 40 * window(t, 5.7 + 0.06 * i, 6.0 + 0.06 * i, 6.1, 6.8), -13 * drag(d), 12 * drag(d))
        rot(p, "tether_%s_b" % n, -9 * drag(d + 0.1) + 26 * window(t, 5.8 + 0.06 * i, 6.1 + 0.06 * i, 6.2, 6.9), -19 * drag(d + 0.12), 0)
    rot(p, "tail", 9 * flare, -13 * drag(0.2))
    rot(p, "tail_end", 12 * flare, -18 * drag(0.32))
    return p


BLOW = 1.75  # blow_taste: tick 35


def blow_taste(t):
    """It has worked something out about moss: breathe on it and there is more to eat in the air than on the ground. It tips
    over it, draws itself up, blows; and goes up through what comes off it with its mouth open, this side, that side, and one
    it missed."""
    p = {}
    tip = arrive(t, 0.1, 0.75, 0.06) * (1 - sst(2.35, 2.85, t))
    full = sst(0.95, 1.55, t) * (1 - sst(BLOW - 0.08, BLOW + 0.12, t))
    out = window(t, BLOW - 0.05, BLOW + 0.12, 2.3, 2.7)
    k = arrive(t, 2.5, 3.0, 0.08) * (1 - sst(5.5, 6.2, t))
    s = lambda d: -held(t - d, 2.75, 3.15, 3.35, 3.7) + held(t - d, 3.5, 3.95, 4.15, 4.5)
    last = held(t, 4.75, 4.98, 5.15, 5.6, 0.1)
    gulp = lambda d: window(t - d, 3.2, 3.28, 3.32, 3.55) + window(t - d, 4.0, 4.08, 4.12, 4.35) + 1.2 * window(t - d, 5.02, 5.1, 5.14, 5.4)
    row = lambda d: math.sin(TAU * (t - d) / 0.75) * max(k, 0.5 * tip)
    rot(p, "body", 27 * tip - 18 * full - 15 * k + 3 * row(0.2), 16 * s(0.12), -20 * s(0.06) - 12 * last)
    pos(p, "body", 5 * s(0.1), 1.5 * full - 3 * out + 7 * k + 1.5 * row(0.25) + 2 * last, 5 * full - 4 * out)
    rot(p, "head", 15 * tip - 22 * full + 8 * out - 12 * k + 17 * gulp(0) - 16 * last, 32 * s(0) - 24 * last, 9 * s(0.04))
    bg.lid(p, 0.45 * full + 0.7 * out * (1 - k) - 0.6 * k + 0.7 * gulp(0.05))
    q = 1 + 0.07 * full - 0.04 * out
    scl(p, "body", q, q, 1)
    gape = window(t, 2.55, 2.85, 4.4, 4.6) + window(t, 4.65, 4.85, 5.0, 5.1)
    scl(p, "mouth", 1 + 0.08 * gape, 1 - 0.25 * full + 0.42 * gape - 0.5 * gulp(0) * gape + 0.12 * out, 1 + 0.25 * gape)
    bg.fins(p, -8 * tip + 30 * full - 22 * out + 22 * row(0), 12 * out, 20 * full - 20 * out + 20 * row(0.12), -8 * tip + 30 * full - 22 * out + 21 * row(0.04), 12 * out, 20 * full - 20 * out + 19 * row(0.17))
    for i, n in enumerate(BUDS):
        bg.bud(p, n, 26 * tip - 16 * full - 14 * k + 12 * row(0.3 + 0.1 * i), 8 * k, 12 * s(0.25 + 0.08 * i))
        g = gulp(0.18 + 0.07 * i)
        sacs(p, 1 + 0.13 * g + 0.06 * full, (n,))
    rot(p, "tail", 14 * tip - 6 * k, -12 * s(0.2))
    rot(p, "tail_end", 17 * tip - 7 * k, -17 * s(0.3))
    return p


def draft_sail(t):
    """Air comes up the face of an edge, and it knows. Out go both wings as far as they reach and it stops working: it is
    lifted, rocks on it, feels for the middle of it with one tip and the other; slips off the side of it, scrabbles, and
    has it again."""
    p = {}
    dip = window(t, 0.0, 0.3, 0.36, 0.7)
    k = lambda d: arrive(t - d, 0.4, 1.15, 0.07, 1.0, 3.0) * (1 - sst(6.8, 7.7, t - d))
    slip = lambda d: arrive(t - d, 3.9, 4.4, 0.0) * (1 - arrive(t - d, 4.65, 5.15, 0.14, 1.4, 3.5))
    rock = lambda d: (0.8 * math.sin(TAU * (t - d) / 1.7) + 0.35 * math.sin(TAU * (t - d) / 0.72)) * k(0) * (1 - slip(0))
    flap = math.sin(TAU * (t - 4.35) / 0.34) * window(t, 4.3, 4.45, 4.9, 5.25)
    lift = 0.6 * sst(0.6, 1.8, t) + 0.4 * sst(2.0, 3.6, t)
    out = 1 - sst(6.7, 7.7, t)
    rot(p, "body", 9 * dip - 11 * k(0) + 3 * rock(0.3) + 17 * slip(0.05), 6 * rock(0.4), 9 * rock(0) - 38 * slip(0))
    pos(p, "body", 9 * slip(0.1), -3 * dip + 13 * lift * out - 17 * slip(0.12) + 1.2 * rock(0.5), 0)
    rot(p, "head", 6 * dip + 7 * k(0.1) + 6 * slip(0) - 12 * window(t, 2.0, 2.5, 3.2, 3.7), 9 * rock(-0.1), -8 * rock(0.05) + 26 * slip(0))
    bg.lid(p, 0.4 * dip + 0.55 * window(t, 1.8, 2.5, 3.6, 3.95) - 1.0 * window(t, 3.95, 4.1, 5.0, 5.5) + 0.5 * window(t, 5.7, 6.2, 6.7, 7.1))
    bg.fins(p, -20 * dip + 25 * k(0.03) + 7 * rock(0.1) + 34 * flap - 20 * slip(0.05), 12 * dip - 10 * k(0), 17 * k(0.12) + 12 * rock(0.25) + 26 * flap,
            -20 * dip + 25 * k(0.07) - 7 * rock(0.1) + 32 * flap + 14 * slip(0.05), 12 * dip - 10 * k(0.04), 17 * k(0.16) - 12 * rock(0.25) + 25 * flap)
    for i, n in enumerate(BUDS):
        d = 0.18 + 0.08 * i
        bg.bud(p, n, 24 * k(d) + 42 * slip(d) + 6 * rock(0.5 + 0.2 * i), 14 * k(d), 10 * rock(0.4 + 0.12 * i) + 20 * slip(d))
    rot(p, "tail", 13 * k(0.1) + 12 * slip(0.1), -9 * rock(0.3))
    rot(p, "tail_end", 15 * k(0.2) + 16 * slip(0.2), -13 * rock(0.45))
    return p


def brow_rub(t):
    """Two of them, brow to brow. They come together with a little knock, push, and go round against each other, all the
    weight of those heads in it; slide by along each other's cheek; and hang there, lids down, breathing."""
    p = {}
    back = window(t, 0.0, 0.3, 0.34, 0.6)
    k = arrive(t, 0.3, 0.72, 0.08, 1.8, 4.0) * (1 - sst(5.2, 6.0, t))
    a = TAU * (t - 0.9) / 1.05
    r = window(t, 0.9, 1.2, 2.7, 3.05)
    by = arrive(t, 3.0, 3.6, 0.05) * (1 - sst(4.9, 5.6, t))
    breath = window(t, 3.7, 4.2, 4.3, 4.95)
    rot(p, "body", -5 * back + 7 * k, 9 * math.sin(a - 0.5) * r + 13 * by, 8 * math.sin(a - 0.4) * r + 9 * by)
    pos(p, "body", 2.0 * math.sin(a - 0.4) * r - 5.0 * by, 1.8 * math.cos(a) * r + 1.6 * breath, 5 * back - 5.5 * k - 3.5 * by)
    rot(p, "head", -9 * back + 21 * k * (1 - 0.6 * by) + 9 * math.cos(a) * r, 15 * math.sin(a) * r - 20 * by, -19 * math.sin(a - 0.2) * r + 13 * by)
    bg.lid(p, 0.55 * k + 0.45 * max(by, 0.7 * r))
    row = lambda d: math.sin(TAU * (t - d) / 1.15) * k
    bg.fins(p, 12 * back - 4 * k + 11 * row(0), 14 * by, 10 * row(0.13), 12 * back - 4 * k + 11 * row(0.06), 14 * by, 10 * row(0.2))
    for i, n in enumerate(BUDS):
        bg.bud(p, n, -14 * back + 15 * settle(t, 0.72 + 0.05 * i, 1.0, 1.6, 3.0) - 14 * by + 7 * breath, 9 * by, 10 * math.sin(a - 1.0 - 0.3 * i) * r)
        sacs(p, 1 + 0.09 * window(t - 0.1 * i, 3.7, 4.2, 4.4, 5.0), (n,))
    rot(p, "tail", -6 * k + 7 * breath, 13 * math.sin(a - 1.0) * r)
    rot(p, "tail_end", -7 * k + 8 * breath, 18 * math.sin(a - 1.5) * r)
    return p


def grazer_nod(t):
    """It is nearly asleep: the lid, a stroke missed, the head going; it has sunk a hand's breadth before it knows it, and
    three quick strokes put it back. It looks at nobody. The lid goes again."""
    p = {}
    d = lambda l: (0.4 * sst(0.5, 1.5, t - l) + 0.6 * sst(2.0, 3.6, t - l)) * (1 - sst(4.0, 4.16, t - l))
    more = window(t, 6.4, 7.2, 7.4, 8.3)
    f = lambda l: math.sin(TAU * (t - l - 4.02) / 0.4) * window(t - l, 4.02, 4.12, 4.9, 5.35)
    up = arrive(t, 4.05, 4.7, 0.1, 1.2, 3.0)
    row = math.sin(TAU * t / 1.5) * window(t, 0.0, 0.4, 1.2, 2.4)
    wide = window(t, 4.02, 4.12, 5.3, 6.0)
    look = held(t, 5.0, 5.25, 5.7, 6.1)
    rot(p, "body", 8 * d(0.2) - 9 * settle(t, 4.05, 1.0, 1.0, 2.6) * (1 - sst(5.6, 6.0, t)), 0, 12 * d(0.25) + 2 * row)
    pos(p, "body", 0, 1.0 * row - 7.0 * (0.4 * sst(0.8, 2.0, t) + 0.6 * sst(2.2, 3.9, t)) * (1 - min(1.1, up)) - 1.5 * more, 0)
    rot(p, "head", 18 * d(0) - 13 * wide * (1 - look) + 7 * more, -20 * look, -9 * d(0) + 4 * look)
    bg.lid(p, min(1, 1.1 * d(0)) - 0.9 * wide + 0.75 * more)
    bg.fins(p, 8 * row - 20 * d(0) + 31 * f(0), 24 * d(0.1), 9 * row - 16 * d(0.1) + 26 * f(0.09), 6 * row - 26 * d(0.15) + 29 * f(0.03), 34 * d(0.2), 7 * row - 20 * d(0.25) + 25 * f(0.12))
    for i, n in enumerate(BUDS):
        bg.bud(p, n, -30 * d(0.3 + 0.12 * i) + 30 * settle(t, 4.2 + 0.07 * i, 1.0, 1.2, 2.4) * (1 - sst(6.2, 6.8, t)), 0, 5 * d(0.3))
    rot(p, "tail", -10 * d(0.2) + 14 * settle(t, 4.15, 1.0, 1.2, 2.8) * (1 - sst(6.0, 6.4, t)))
    rot(p, "tail_end", -12 * d(0.3) + 18 * settle(t, 4.25, 1.0, 1.2, 2.8) * (1 - sst(6.0, 6.4, t)))
    return p


def grazer_itch(t):
    """An itch over one eye. The lid twitches at it, and twitches; it brings the wing round and has at it with the very tip,
    head leaning into it, sinking on the one wing it has left; loses the place, finds it; and shakes its head out."""
    p = {}
    tw = shiver(t, 0.4, 0.9, 6.5) + shiver(t, 1.3, 1.8, 7.0)
    k = lambda d: arrive(t - d, 1.9, 2.45, 0.07) * (1 - sst(5.0, 5.55, t - d))
    rub = math.sin(TAU * 2.9 * t) * (window(t, 2.45, 2.6, 3.4, 3.55) + window(t, 4.0, 4.15, 4.85, 5.0))
    lost = window(t, 3.45, 3.6, 3.9, 4.05)
    sh = lambda d: shiver(t - d, 5.65, 6.55, 4.2)
    pump = math.sin(TAU * t / 0.62) * k(0)
    rot(p, "body", 4 * k(0.1), -9 * k(0.1), -15 * k(0.05) + 1.5 * rub + 6 * sh(0.1))
    pos(p, "body", 0, -3.5 * k(0.1) + 1.4 * math.sin(TAU * (t - 0.18) / 0.62) * k(0), 0)
    rot(p, "head", 8 * k(0) - 4 * tw + 3 * rub, 14 * k(0) - 10 * lost + 21 * sh(0), 23 * k(0) + 3.5 * rub - 9 * lost - 13 * sh(0.03))
    bg.lid(p, 0.5 * max(0, tw) + 0.9 * k(0.1) - 0.6 * lost + 0.8 * window(t, 5.65, 5.8, 6.3, 6.6))
    bg.fins(p, 12 * k(0) + 21 * pump, 0, 18 * math.sin(TAU * (t - 0.1) / 0.62) * k(0) + 10 * sh(0.12), 20 * k(0) + 6 * rub, -72 * k(0) + 7 * rub, 34 * k(0.08) + 13 * rub - 10 * sh(0.12))
    for i, n in enumerate(BUDS):
        bg.bud(p, n, 8 * k(0.2) + 4 * math.sin(TAU * (t - 0.3 - 0.1 * i) / 0.62) * k(0), 16 * sh(0.16 + 0.05 * i), 8 * k(0.2 + 0.1 * i))
    rot(p, "tail", 0, -8 * k(0.15) + 14 * sh(0.16))
    rot(p, "tail_end", 0, -11 * k(0.25) + 20 * sh(0.24))
    return p


def grazer_sneeze(t):
    """Something has got into it. It stops to feel where; draws up, and up, and it is gone again; it waits; and is wrong to
    think so. It goes backward a length, and its orbs come up over its head."""
    p = {}
    a = window(t, 0.6, 1.5, 1.75, 2.5)
    b = sst(3.1, 3.75, t) * (1 - sst(3.82, 3.9, t))
    u = 0.65 * a + b
    go = settle(t, 3.85, 1.0, 0.95, 2.5) * (1 - sst(5.4, 5.9, t))
    tick = shiver(t, 0.2, 0.6, 6) + shiver(t, 2.65, 3.1, 7)
    sh = lambda d: shiver(t - d, 5.0, 5.8, 3.8)
    rot(p, "body", -15 * u + 24 * go, 0, 5 * sh(0.05))
    pos(p, "body", 0, 3.0 * u - 1.0 * go, 3.5 * u + 6.5 * go)
    rot(p, "head", -23 * u + 30 * go + 3 * tick, 14 * sh(0), 7 * window(t, 2.5, 2.7, 3.0, 3.2) - 8 * sh(0.02))
    q = 1 + 0.08 * u - 0.05 * max(0, go)
    scl(p, "body", q, q, 1)
    bg.lid(p, 0.6 * u + 0.3 * abs(tick) + 1.0 * window(t, 3.82, 3.88, 4.0, 4.15) - 0.9 * window(t, 4.15, 4.3, 4.7, 5.0) + 0.5 * window(t, 5.0, 5.1, 5.6, 5.8))
    scl(p, "mouth", 1 + 0.1 * max(0, go), 1 - 0.25 * u + 0.45 * max(0, go), 1 + 0.2 * max(0, go))
    flap = math.sin(TAU * (t - 4.1) / 0.45) * window(t, 4.1, 4.25, 4.8, 5.2)
    bg.fins(p, 30 * u - 34 * go + 18 * flap, -10 * u, 22 * u - 28 * go + 16 * flap, 29 * u - 33 * go + 17 * flap, -10 * u, 21 * u - 27 * go + 15 * flap)
    for i, n in enumerate(BUDS):
        bg.bud(p, n, -16 * u + 58 * settle(t, 3.9 + 0.05 * i, 1.0, 1.0, 2.4) * (1 - sst(5.6, 6.1, t)), 14 * sh(0.12 + 0.05 * i), 0)
        sacs(p, 1 + 0.1 * u, (n,))
    rot(p, "tail", -6 * u + 18 * go, 12 * sh(0.14))
    rot(p, "tail_end", -8 * u + 22 * settle(t, 3.95, 1.0, 0.95, 2.5) * (1 - sst(5.4, 5.9, t)), 16 * sh(0.22))
    return p


def grazer():
    m = Hung(bg.M, "idle")
    lay = lambda length, fn: lambda: m.moment(length, fn)
    return {"idle": lambda: closed(m.once(8.0, hung, fps=20, loop=True)), "trunk_scratch": lay(7.1, trunk_scratch), "nod_bump": lay(7.5, nod_bump), "orb_play": lambda: orb_play(m),
            "wheel_sail": lay(7.2, wheel_sail), "blow_taste": lay(6.4, blow_taste), "draft_sail": lay(8.0, draft_sail), "brow_rub": lay(6.2, brow_rub),
            "idle_nod": lay(8.6, grazer_nod), "idle_itch": lay(7.0, grazer_itch), "idle_sneeze": lay(6.4, grazer_sneeze)}


# ================================================================ the Void Drifter
def wave(p, t, a, every, k=1.0, lag=0.75):
    """The swimming wave down it: `a` degrees at the fan."""
    for i in range(1, 5):
        rot(p, vd.BODY[i], 0, a * (0.35 + 0.16 * i) * math.sin(TAU * t / every - lag * i) * k)


def adrift(p, t, a, every, k=1.0, lift=0.0):
    strands(p, lambda j: lift, lambda j: a * math.sin(TAU * t / every - 3.6 - 0.45 * j) * k)


SHOVES = (2.0, 3.75)  # floe_sniff: ticks 40 and 75


def floe_sniff(m):
    """It has come up against a floe. It feels along it with its chin, this way and that; sets its brow to it and shoves, its
    whole length driving. The floe stays where it is. It looks at it. It shoves again, askew, and slides up on it to the
    chin, and hangs there gaping, until it slips off."""
    def f(t):
        p = {}
        near = sst(0.1, 0.7, t) * (1 - sst(5.5, 6.3, t))
        feel_ = -held(t, 0.5, 0.75, 1.0, 1.25) + held(t, 1.05, 1.3, 1.5, 1.8)
        back = window(t, 1.55, 1.85, 1.9, 2.02) + 1.2 * window(t, 3.2, 3.58, 3.62, 3.78)
        one = arrive(t, SHOVES[0] - 0.1, SHOVES[0] + 0.05, 0.12, 2.6, 5.0) * (1 - sst(2.75, 3.05, t))
        look = held(t, 2.9, 3.1, 3.35, 3.55)
        two = arrive(t, SHOVES[1] - 0.1, SHOVES[1] + 0.05, 0.1, 2.4, 5.0) * (1 - sst(4.2, 4.5, t))
        up = arrive(t, 4.0, 4.55, 0.06) * (1 - sst(5.25, 5.5, t))
        slip = settle(t, 5.45, 1.0, 1.5, 3.0) * (1 - sst(6.4, 6.9, t))
        drive = 1.0 * one + two
        m.turn(p, -4 * near - 21 * up + 9 * slip - 3 * look, 7 * two, 9 * feel_ - 16 * two * (1 - up) + 4 * math.sin(TAU * t / 0.36) * one, at=(0, 4, 6))
        pos(p, "root", 0, 2.6 * up - 1.8 * slip, -9.0 * near + 9.0 * back - 5.0 * drive * (1 - 0.3 * up) - 10.0 * up)
        rot(p, "head", -9 * near + 12 * drive * (1 - up) + 13 * up - 14 * look, 30 * feel_ - 9 * look, -13 * feel_ + 10 * look)
        rot(p, "jaw", 6 * abs(feel_) + 33 * up * (0.7 + 0.3 * math.sin(TAU * t / 0.55)) + 9 * window(t, 2.1, 2.2, 2.5, 2.8))
        lash = lambda i, d: math.sin(TAU * (t - d) / 0.34 - 0.75 * i)
        for i in range(1, 5):
            rot(p, vd.BODY[i], -5 * up + 3 * back, (-7 * feel_) * (0.5 if i < 3 else 0.2) + (6, 11, 17, 23)[i - 1] * lash(i, 0) * drive + 4 * math.sin(TAU * t / 1.3 - 0.6 * i) * near)
        for i in range(4):
            b, c = math.sin(TAU * t / 0.34 - 0.9 * i), math.sin(TAU * t / 0.34 - 0.9 * i - 1.9)
            vd.fins(p, i, -10 * back + 21 * b * drive + 24 * up, 24 * back - 14 * drive, -10 * back + 21 * c * drive + 24 * up, 24 * back - 14 * drive)
        ripple(p, t, 6, near, 0.95)
        strands(p, lambda j: 6 * back, lambda j: 26 * math.sin(TAU * t / 0.34 - 4.4 - 0.3 * j) * drive + 9 * math.sin(TAU * t / 1.3 - 3.4 - 0.3 * j) * near)
        return p
    return m.moment(7.0, f, fps=36)


SMACKS = (1.5, 2.15, 3.55)  # fin_splash: ticks 30, 43 and 71


def fin_splash(m):
    """It lies over and lets the fins of the upper flank stand out of the tears, all four in a row; and brings them down flat.
    It likes that. Again. It waits, longer than one would think, one fin twitching; and the last is as hard as it can."""
    def f(t):
        p = {}
        k = arrive(t, 0.1, 0.8, 0.06) * (1 - sst(4.3, 5.1, t))
        up = held(t, 0.6, 1.1, SMACKS[0] - 0.12, SMACKS[0], 0.12) + held(t, 1.65, 1.95, SMACKS[1] - 0.12, SMACKS[1], 0.1) + 1.3 * held(t, 2.6, 3.1, SMACKS[2] - 0.14, SMACKS[2], 0.1)
        hit = sum(a * settle(t, s, 1.0, 2.2, 4.5) for a, s in zip((0.8, 0.7, 1.5), SMACKS))
        glee = 0.6 * window(t, 1.5, 1.6, 1.8, 2.0) + 0.6 * window(t, 2.2, 2.3, 2.5, 2.7) + window(t, 3.6, 3.75, 4.3, 4.7)
        m.turn(p, -3 * k, 0, 40 * k + 9 * up - 16 * hit)
        pos(p, "root", 0, 1.8 * k + 0.8 * up - 1.7 * hit)
        rot(p, "head", -8 * k + 6 * hit, 26 * k - 6 * up, -9 * k)
        rot(p, "jaw", 24 * glee)
        vd.spine(p, lambda i: -4 * hit * i / 4, lambda i: 6 * k + (3, 5, 7, 9)[i - 1] * math.sin(TAU * t / 0.42 - 0.7 * i) * glee + 3 * math.sin(TAU * t / 1.3 - 0.7 * i) * k)
        for i in range(4):
            d = 0.05 * i
            raised = held(t, 0.6 + d, 1.05 + d, SMACKS[0] - 0.12 + 0.5 * d, SMACKS[0] + 0.5 * d, 0.12) + held(t, 1.62 + d, 1.9 + d, SMACKS[1] - 0.12, SMACKS[1], 0.1) \
                + 1.12 * held(t, 2.55 + 2 * d, 2.95 + 2 * d, SMACKS[2] - 0.14, SMACKS[2], 0.1)
            tw = (13 if i == 1 else 5) * shiver(t, 2.95, 3.4, 7, 0.03 * i)
            down = sum(a * window(t, s - 0.05, s + 0.02, s + 0.1, s + 0.4) for a, s in zip((0.8, 0.8, 1.2), SMACKS))
            vd.fins(p, i, -22 * k + 7 * math.sin(TAU * t / 0.8 - 0.8 * i) * k, 8 * k, 57 * raised - 38 * down + tw, -9 * raised)
        strands(p, lambda j: 7 * hit, lambda j: 14 * math.sin(TAU * t / 0.42 - 3.6 - 0.4 * j) * glee + 6 * k)
        return p
    return m.moment(5.3, f, fps=40)


OVER = (0.5, 6.55)  # belly_float: over, and back


def belly_float(m):
    """Over it goes onto its back, belly to the sky, and leaves it there. The fins come open one by one, the jaw drops; one
    fin has a slow scratch at the pale of it; a breath lifts all of it. The tail has been sinking for a while. It finds
    that out, all at once, and rolls the rest of the way round."""
    def f(t):
        p = {}
        turned = 168 * arrive(t, OVER[0], 1.45, 0.05, 0.8, 2.6) + 192 * arrive(t, OVER[1], 7.2, 0.05, 1.2, 3.2)
        k = sst(0.9, 1.5, t) * (1 - sst(6.45, 6.75, t))
        wind = window(t, 0.05, 0.4, 0.45, 0.7)
        rock = lambda d: math.sin(TAU * (t - d) / 1.9) * k
        breath = window(t, 2.9, 3.6, 3.7, 4.6)
        sink = ss(3.6, 6.3, t) * (1 - sst(6.4, 6.7, t))
        oh = window(t, 6.28, 6.36, 6.5, 6.75)
        m.turn(p, 15 * sink - 6 * oh, 0, -13 * wind + turned + 6 * rock(0))
        pos(p, "root", 0, 1.0 * k + 1.5 * breath - 1.6 * sink + 2 * window(t, 0.6, 0.9, 1.0, 1.4) - 2 * window(t, 6.9, 7.1, 7.2, 7.6), 0)
        rot(p, "head", 13 * k - 15 * oh, 11 * rock(0.3), 7 * rock(0.2))
        rot(p, "jaw", 20 * k + 7 * breath - 14 * oh + 15 * settle(t, 7.2, 1.0, 1.6, 4.0))
        vd.spine(p, lambda i: (-3, -4, -5, -6)[i - 1] * k - 3 * sink, lambda i: 5 * rock(0.2 * i))
        cr = math.sin(TAU * 2.3 * t) * (window(t, 2.2, 2.4, 3.0, 3.2) + window(t, 4.5, 4.7, 5.0, 5.2))
        at_it = held(t, 1.95, 2.25, 3.05, 3.4, 0.08) + 0.9 * held(t, 4.25, 4.5, 5.05, 5.4, 0.08)
        for i in range(4):
            op = arrive(t, 1.2 + 0.2 * i, 1.7 + 0.2 * i, 0.12) * (1 - sst(6.4, 6.6, t))
            tuck = window(t, 0.35, 0.6, 0.95, 1.4) + window(t, 6.4, 6.6, 6.9, 7.3)
            mine = 1.0 if i == 1 else 0.0
            vd.fins(p, i, 9 * op - 44 * tuck + 5 * rock(0.25 * i), 22 * tuck - 6 * op, 9 * op - 44 * tuck - 5 * rock(0.2 + 0.25 * i) - mine * (88 * at_it + 14 * cr), 22 * tuck - 6 * op)
        strands(p, lambda j: -9 * k - 6 * sink, lambda j: (12, 0, -12)[j] * k + 7 * rock(0.9 + 0.2 * j))
        return p
    return unwind(m.moment(7.8, f, fps=36))


BURST = 4.35  # lure_hide: tick 87, and it is up


def lure_hide(m):
    """It lets itself sink, till there is nothing of it but its strands standing up out of the tears like weed. The weed
    nods. One of them twitches, and another. Nothing has come. It waits. Then all of it comes up at once."""
    def f(t):
        p = {}
        k = sst(0.2, 1.7, t) * (1 - sst(BURST - 0.12, BURST + 0.12, t))
        gath = window(t, BURST - 0.6, BURST - 0.15, BURST - 0.1, BURST + 0.05)
        up = window(t, BURST - 0.05, BURST + 0.17, BURST + 0.24, BURST + 0.6)
        land = settle(t, BURST + 0.56, 1.0, 1.5, 3.2) * (1 - sst(5.8, 6.2, t))
        m.turn(p, 27 * k + 8 * gath - 34 * up + 9 * land, 0, 7 * math.sin(TAU * t / 2.3) * k, at=(0, 4, 0))
        pos(p, "root", 0, -12 * k - 2.5 * gath + 10 * up - 2.5 * land, -4 * up)
        rot(p, "head", 6 * k - 15 * up + 5 * land, 0, 0)
        rot(p, "jaw", 32 * up + 14 * window(t, BURST + 0.55, BURST + 0.65, BURST + 0.75, BURST + 1.1))
        vd.spine(p, lambda i: (4, 7, 9, 11)[i - 1] * k - 5 * up - 5 * land * i / 4, lambda i: (12, -10, -17, -12)[i - 1] * gath + 3 * math.sin(TAU * t / 2.1 - 0.6 * i) * k)
        for i in range(4):
            sl = settle(t, BURST + 0.56 + 0.03 * i, 1.0, 1.8, 3.6) * (1 - sst(5.8, 6.2, t))
            vd.fins(p, i, -24 * k + 5 * math.sin(TAU * t / 1.6 - 0.8 * i) * k + 52 * up + 17 * sl, 24 * k - 16 * up, -24 * k + 5 * math.sin(TAU * t / 1.6 - 0.8 * i - 1.5) * k + 52 * up + 17 * sl, 24 * k - 16 * up)
        for j, (a, b) in enumerate(vd.FILS):
            nod = 8 * math.sin(TAU * t / (1.5 + 0.23 * j) - 1.1 * j) * k
            tw = 22 * (window(t, 2.1 + 0.3 * j, 2.16 + 0.3 * j, 2.18 + 0.3 * j, 2.34 + 0.3 * j) + window(t, (3.25, 2.95, 3.4)[j], (3.31, 3.01, 3.46)[j], (3.33, 3.03, 3.48)[j], (3.55, 3.25, 3.65)[j]))
            rot(p, a, 24 * k - 38 * up + 12 * land + tw * 0.5, (12, 0, -12)[j] * k + nod)
            rot(p, b, 26 * k - 30 * up + 14 * land + tw, (7, 0, -7)[j] * k + 1.4 * nod)
        return p
    return m.moment(6.4, f, fps=36)


SPOUTS = ((1.75, 2.75), (3.65, 4.0))  # spout_play: ticks 35 to 55, 73 to 80


def spout_play(m):
    """A mouthful of the tears; it stands up a little and lets them run out between its teeth, over one side, over the
    other. There is some left. It holds that, head back, and spits it as far as it goes, and looks where it went."""
    def f(t):
        p = {}
        dip = window(t, 0.1, 0.55, 0.85, 1.25)
        k = arrive(t, 0.95, 1.5, 0.07) * (1 - sst(4.7, 5.4, t))
        s = -held(t, 1.6, 1.85, 2.1, 2.35) + held(t, 2.15, 2.4, 2.6, 2.95)
        rear = held(t, 3.0, 3.4, 3.52, 3.64, 0.08)
        spit = arrive(t, 3.52, 3.66, 0.12, 2.0, 5.0) * (1 - sst(4.05, 4.4, t))
        see = held(t, 4.15, 4.35, 4.7, 5.0)
        gulp = window(t, 2.75, 2.85, 2.9, 3.1)
        m.turn(p, 17 * dip - 31 * k - 9 * rear + 17 * spit, 0, 6 * s, at=(0, 4, 8))
        pos(p, "root", 0, -2.2 * dip + 2.6 * k, 3 * rear - 4.5 * spit)
        rot(p, "head", 13 * dip + 11 * k - 23 * rear + 21 * spit + 7 * gulp, 33 * s + 13 * see, 15 * s - 13 * see)
        rot(p, "jaw", 33 * window(t, 0.35, 0.6, 0.8, 1.05) + 15 * window(t, SPOUTS[0][0] - 0.05, SPOUTS[0][0] + 0.05, 2.65, 2.75) + 23 * window(t, SPOUTS[1][0] - 0.08, SPOUTS[1][0], 3.95, 4.15))
        vd.spine(p, lambda i: 5 * k, lambda i: -5 * s * (1 if i < 3 else 0.4) + (3, 5, 8, 11)[i - 1] * math.sin(TAU * t / 0.75 - 0.7 * i) * k)
        ripple(p, t, 12, k, 0.62, 13 * k)
        for i in range(4):
            vd.fins(p, i, 14 * rear - 24 * spit, 16 * spit)
        strands(p, lambda j: 5 * k, lambda j: 16 * math.sin(TAU * t / 0.75 - 3.9 - 0.35 * j) * k)
        return p
    return m.moment(5.6, f, fps=36)


SPIN = (0.7, 2.9)


def spin_play(m):
    """Along it goes, and over, for no reason: round and round on its own length with its fins laid in and its strands wound
    behind it, two turns and a bit too much; it has to wobble the bit back."""
    def f(t):
        p = {}
        k = sst(0.45, 0.8, t) * (1 - sst(2.65, 3.1, t))
        wind = window(t, 0.0, 0.42, 0.5, 0.75)
        a = 720 * (0.35 * ss(0.6, 1.6, t) + 0.65 * ss(0.9, SPIN[1], t))
        lag = lambda d: 720 * (0.35 * ss(0.6, 1.6, t - d) + 0.65 * ss(0.9, SPIN[1], t - d)) - a
        wob = settle(t, SPIN[1] - 0.05, 1.0, 1.1, 1.9) * (1 - sst(4.4, 5.0, t))
        m.turn(p, -6 * k, 0, -22 * wind + a + 26 * wob)
        pos(p, "root", 0, 2.0 * k + 0.8 * math.sin(TAU * t / 0.5) * k, 4 * wind - 4 * k)
        rot(p, "head", -9 * k, 0, 15 * wind - 14 * settle(t, SPIN[1], 1.0, 1.2, 2.2) * (1 - sst(4.4, 5.0, t)))
        for i in range(1, 5):
            rot(p, vd.BODY[i], 5 * math.sin(TAU * t / 0.55 - 0.7 * i) * k, 6 * math.cos(TAU * t / 0.55 - 0.7 * i) * k, max(-24, lag(0.03 * i) - lag(0.03 * (i - 1))) - 6 * wind)
        for i in range(4):
            out = settle(t, SPIN[1] + 0.05 + 0.05 * i, 1.0, 1.3, 2.4) * (1 - sst(4.4, 5.0, t))
            vd.fins(p, i, -46 * k + 20 * wind + 24 * out, 34 * k, -46 * k - 14 * wind - 17 * out, 34 * k)
        rot(p, "jaw", 13 * k + 13 * window(t, 3.1, 3.3, 3.6, 4.1))
        strands(p, lambda j: 10 * math.sin(TAU * t / 0.55 + 2.1 * j) * k, lambda j: 14 * math.cos(TAU * t / 0.55 + 2.1 * j) * k)
        return p
    return unwind(m.moment(5.2, f, fps=40))


WHEEL_D = (0.8, 6.6)


def wheel_play(m):
    """Two of them, each after the other's strands, so that they go round. Bent to the ring like a hoop, leaning in, driving;
    faster; it nips at what is before it and misses; and it lets go with a roll outward."""
    def f(t):
        p = {}
        k = arrive(t, 0.2, 1.2, 0.05) * (1 - sst(WHEEL_D[1] - 0.3, WHEEL_D[1] + 0.4, t))
        fast = ss(2.2, 4.0, t) * (1 - sst(6.2, 6.7, t))
        u = t + 0.35 * max(0.0, t - 3.0)
        s = lambda i: math.sin(TAU * u / 0.85 - 0.75 * i)
        nip = window(t, 2.55, 2.72, 2.76, 2.86) + window(t, 4.7, 4.85, 4.9, 5.0) + window(t, 5.25, 5.4, 5.44, 5.54)
        off = settle(t, WHEEL_D[1] - 0.1, 1.0, 0.8, 2.0) * (1 - sst(7.5, 8.0, t))
        m.turn(p, -4 * k - 3 * nip, 0, -(15 + 12 * fast) * k + 30 * off)
        pos(p, "root", 0, 1.4 * k + 0.7 * s(1) * k, -3.0 * nip)
        rot(p, "body_1", 0, 9 * k + 3 * s(0) * k)
        rot(p, "head", -7 * k - 9 * nip, 20 * k - 4 * s(0) * k + 6 * nip, 7 * k)
        rot(p, "jaw", 7 * fast + 32 * nip)
        vd.spine(p, lambda i: 0, lambda i: (-8, -10, -11, -12)[i - 1] * k + (6, 9, 13, 17)[i - 1] * (0.6 + 0.4 * fast) * s(i) * k)
        for i in range(4):
            vd.fins(p, i, 16 * math.sin(TAU * u / 0.85 - 0.7 * i) * k - 6 * k + 24 * off, 20 * k, 16 * math.sin(TAU * u / 0.85 - 0.7 * i - 1.2) * k + 10 * k - 12 * off, 14 * k)
        strands(p, lambda j: 0, lambda j: -9 * k + 21 * math.sin(TAU * u / 0.85 - 4.4 - 0.3 * j) * k)
        return p
    return m.moment(8.0, f, fps=30)


NIP = 2.3  # nip_play and nip_flick: tick 46


def nip_play(m):
    """It comes up behind another one very quietly, for it; looks at those strands going to and fro; its head goes with them;
    and takes one. The tail it belongs to does not like that. It is off backward with its mouth open, very pleased."""
    def f(t):
        p = {}
        low = sst(0.1, 0.6, t) * (1 - sst(NIP - 0.3, NIP - 0.1, t))
        gath = window(t, NIP - 0.65, NIP - 0.3, NIP - 0.25, NIP - 0.05)
        got = arrive(t, NIP - 0.14, NIP, 0.08, 3.0, 6.0) * (1 - sst(2.95, 3.1, t))
        tug = math.sin(TAU * 4 * t) * got
        away = arrive(t, 3.0, 3.35, 0.12, 1.5, 3.5) * (1 - sst(4.3, 5.0, t))
        s = lambda d: math.sin(TAU * (t - d) / 1.25) * low
        glad = window(t, 3.2, 3.4, 4.1, 4.5)
        m.turn(p, 4 * low + 4 * gath - 9 * got - 15 * away, 5 * tug, 5 * s(0.2) + 9 * away)
        pos(p, "root", 0, -3.2 * low + 2.4 * got + 1.4 * away, 3 * gath - 6 * got + 2.0 * tug + 6 * away)
        rot(p, "head", 2 * low - 7 * got - 6 * away, 23 * s(0) + 8 * tug - 13 * away, -8 * s(0.1) + 8 * tug + 12 * glad)
        rot(p, "jaw", 26 * window(t, NIP - 0.3, NIP - 0.1, NIP - 0.06, NIP + 0.01) + 4 * got + (17 + 7 * math.sin(TAU * t / 0.3)) * glad)
        vd.spine(p, lambda i: 3 * away, lambda i: (6, -7, -10, -10)[i - 1] * gath + (4, 7, 10, 14)[i - 1] * math.sin(TAU * t / 0.4 - 0.7 * i) * (0.8 * got + 0.7 * glad) + 2 * math.sin(TAU * t / 1.6 - 0.7 * i) * low)
        for i in range(4):
            vd.fins(p, i, -17 * low + 26 * away + 13 * math.sin(TAU * t / 0.36 - 0.9 * i) * (got + 0.6 * glad), 17 * low - 20 * away - 14 * got, -17 * low + 26 * away + 13 * math.sin(TAU * t / 0.36 - 0.9 * i - 1.6) * (got + 0.6 * glad), 17 * low - 20 * away - 14 * got)
        strands(p, lambda j: 0, lambda j: 15 * math.sin(TAU * t / 0.4 - 3.9 - 0.3 * j) * (0.6 * got + 0.8 * glad))
        return p
    return m.moment(5.2, f, fps=40)


def nip_flick(m):
    """Somebody has its strand. It goes stiff from end to end; looks round; and there is the tail, flat, one side and the
    other, till it is let go. It keeps the eye on them after that."""
    def f(t):
        p = {}
        got = sst(NIP - 0.03, NIP + 0.03, t) * (1 - sst(3.0, 3.1, t))
        stiff = window(t, NIP, NIP + 0.07, NIP + 0.2, NIP + 0.5)
        look = arrive(t, NIP + 0.2, NIP + 0.45, 0.08) * (1 - sst(4.4, 5.1, t))
        tug = math.sin(TAU * 4 * (t - 0.05)) * got
        fl = lambda d: held(t - d, 2.72, 2.88, 2.92, 3.04, 0.2) - 1.2 * held(t - d, 2.98, 3.14, 3.18, 3.34, 0.2) + 0.7 * held(t - d, 3.3, 3.48, 3.52, 3.8, 0.1)
        huff = window(t, 3.75, 3.9, 4.0, 4.3)
        idle = sst(0.0, 0.5, t) * (1 - sst(NIP - 0.05, NIP + 0.03, t))
        wave(p, t, 9, 1.25, idle)
        ripple(p, t, 9, idle, 1.25)
        adrift(p, t, 21, 1.25, idle)
        m.turn(p, -7 * stiff - 3 * huff, 7 * look, 10 * look - 6 * fl(0))
        pos(p, "root", 0, 2.0 * stiff - 1.0 * huff, 1.6 * got + 0.8 * tug - 3 * stiff)
        rot(p, "head", -13 * stiff - 5 * look, 33 * look, -11 * look)
        rot(p, "jaw", 16 * huff + 9 * window(t, NIP + 0.02, NIP + 0.1, NIP + 0.2, NIP + 0.45))
        rot(p, "body_1", 0, 11 * look)
        vd.spine(p, lambda i: 2 * stiff + 3 * abs(fl(0.03 * i)), lambda i: (10, 17, 23, 28)[i - 1] * fl(0.035 * i) - 5 * look + 1.5 * tug)
        for i in range(4):
            vd.fins(p, i, 30 * stiff - 12 * look + 9 * huff, -10 * stiff, 30 * stiff + 11 * look + 9 * huff, -10 * stiff)
        for j, (a, b) in enumerate(vd.FILS):
            mine = 1.0 if j == 1 else 0.3
            rot(p, a, 5 * got * mine, 26 * fl(0.2) + 5 * tug * mine)
            rot(p, b, -4 * got * mine, 38 * fl(0.27) + 4 * tug * mine)
        return p
    return m.moment(5.2, f, fps=40)


def drifter_itch(m):
    """Something is on its flank where it can't get at it. It bends itself right round and works its chin along its own side,
    fins held out of the way, loses its balance over it, and rights itself."""
    def f(t):
        p = {}
        tw = shiver(t, 0.3, 0.75, 7)
        k = arrive(t, 0.95, 1.7, 0.06) * (1 - sst(4.9, 5.7, t))
        rub = math.sin(TAU * 2.0 * t) * (window(t, 1.7, 1.9, 2.7, 2.95) + window(t, 3.4, 3.6, 4.6, 4.85))
        off = window(t, 2.8, 3.0, 3.1, 3.5)
        list_ = settle(t, 5.1, 1.0, 0.9, 2.0) * (1 - sst(6.4, 7.0, t))
        m.turn(p, 0, -13 * k, 19 * k + 3 * rub + 15 * list_)
        pos(p, "root", 0, 0.8 * k - 0.6 * list_, 0)
        rot(p, "body_1", 0, 23 * k + 2 * rub)
        rot(p, "head", 6 * k + 9 * rub - 8 * off, 49 * k - 16 * off, -21 * k + 5 * rub)
        rot(p, "jaw", 12 * k + 6 * rub)
        vd.spine(p, lambda i: 0, lambda i: (-25, -22, -17, -11)[i - 1] * k + 2 * rub + (0, 3, 5, 7)[i - 1] * math.sin(TAU * t / 1.4 - 0.7 * i) * k)
        for i in range(4):
            vd.fins(p, i, (8 if i == 1 else 3) * tw - 13 * k + 19 * list_, 12 * k, (15 if i == 1 else 5) * tw + 40 * k + 5 * rub - 14 * list_, (22 if i > 1 else -26) * k)
        strands(p, lambda j: 0, lambda j: -13 * k + 8 * math.sin(TAU * t / 1.4 - 3.5 - 0.4 * j) * k)
        return p
    return m.moment(7.2, f, fps=30)


def drifter_nod(m):
    """Its nose is getting heavy. It goes under by inches, and the jaw with it; bubbles, one takes it that it can't see; it
    comes up with a jerk, tears running off its brow; blinks nothing, having no lids; and it starts to go again."""
    def f(t):
        p = {}
        d = lambda l: (0.45 * sst(0.4, 1.4, t - l) + 0.55 * sst(2.1, 3.6, t - l)) * (1 - sst(4.0, 4.15, t - l))
        up = settle(t, 4.02, 1.0, 1.1, 2.4) * (1 - sst(6.0, 6.6, t))
        sh = lambda l: shiver(t - l, 4.75, 5.4, 4.2)
        more = window(t, 6.2, 7.2, 7.4, 8.4)
        m.turn(p, 14 * d(0.1) - 15 * up + 4 * more, 0, 9 * d(0.3) + 5 * sh(0.05), at=(0, 4, 10))
        pos(p, "root", 0, -1.8 * d(0.1) + 1.6 * up, 1.5 * up)
        rot(p, "head", 23 * d(0) - 17 * up + 8 * more, 16 * sh(0), 7 * d(0.2) - 10 * sh(0.03))
        rot(p, "jaw", 9 * d(0.3) + 8 * window(t, 3.0, 3.15, 3.2, 3.5) + 16 * window(t, 4.05, 4.15, 4.4, 4.8) + 3 * more)
        vd.spine(p, lambda i: -5 * d(0.1 * i) + 5 * up, lambda i: (6, 8, 9, 9)[i - 1] * d(0.15 * i) + 6 * sh(0.06 * i))
        for i in range(4):
            vd.fins(p, i, -27 * d(0.1 * i) + 32 * up, 21 * d(0.1 * i), -23 * d(0.1 * i + 0.12) + 29 * up, 24 * d(0.1 * i))
        strands(p, lambda j: -7 * d(0.4), lambda j: 11 * sh(0.32) + 8 * d(0.5))
        return p
    return m.moment(8.6, f, fps=30)


def drifter_shiver(m):
    """All its fins stand on end from the front to the back, as if something had gone by underneath; it holds still over
    that, one eye down; and shakes it off from the head to the last strand."""
    def f(t):
        p = {}
        look = held(t, 1.5, 1.85, 2.9, 3.3)
        k = sst(0.4, 0.9, t) * (1 - sst(3.6, 4.0, t))
        sh = lambda l: shiver(t - l, 3.8, 4.9, 3.6)
        m.turn(p, -3 * k, 0, -17 * look + 11 * sh(0.06))
        pos(p, "root", 0, 1.8 * k - 0.8 * settle(t, 5.0, 1.0, 1.2, 3.0) * (1 - sst(5.8, 6.2, t)), 0)
        rot(p, "head", -5 * k + 15 * look, -26 * look + 24 * sh(0), 9 * look - 11 * sh(0.03))
        rot(p, "jaw", 10 * window(t, 3.8, 4.0, 4.6, 5.0))
        vd.spine(p, lambda i: 1.6 * shiver(t, 0.5 + 0.1 * i, 1.4 + 0.1 * i, 8), lambda i: 4 * k * (1 if i % 2 else -1) + (13, 16, 19, 23)[i - 1] * sh(0.07 * i))
        for i in range(4):
            u = arrive(t, 0.4 + 0.14 * i, 0.6 + 0.14 * i, 0.25, 2.4, 4.0) * (1 - sst(3.4 + 0.1 * i, 3.8 + 0.1 * i, t))
            tr = 4 * shiver(t, 0.6 + 0.14 * i, 1.5 + 0.14 * i, 9)
            vd.fins(p, i, 38 * u + tr + 15 * sh(0.05 + 0.07 * i), -7 * u, 35 * u - tr - 15 * sh(0.05 + 0.07 * i), -7 * u)
        for j, (a, b) in enumerate(vd.FILS):
            u = arrive(t, 1.0, 1.3, 0.2, 2.0, 3.5) * (1 - sst(3.7, 4.2, t))
            rot(p, a, 9 * u, (15, 0, -15)[j] * u + 24 * sh(0.36))
            rot(p, b, 7 * u, (9, 0, -9)[j] * u + 32 * sh(0.46))
        return p
    return m.moment(6.4, f, fps=36)


def drifter():
    m = Swum(vd.M, "drift")
    return {n: (lambda fn: lambda: fn(m))(fn) for n, fn in {
        "floe_sniff": floe_sniff, "fin_splash": fin_splash, "belly_float": belly_float, "lure_hide": lure_hide, "spout_play": spout_play, "spin_play": spin_play,
        "wheel_play": wheel_play, "nip_play": nip_play, "nip_flick": nip_flick,
        "drift_itch": drifter_itch, "drift_nod": drifter_nod, "drift_shiver": drifter_shiver}.items()}


def main():
    args = sys.argv[1:]
    makers = {"vaulter": vaulter, "breath_grazer": grazer, "void_drifter": drifter}
    names = [a for a in args if a not in makers]
    for model in [a for a in args if a in makers] or list(makers):
        clips = {n: fn() for n, fn in makers[model]().items() if not names or n in names}
        if clips:
            write(model, clips)


if __name__ == "__main__":
    main()
