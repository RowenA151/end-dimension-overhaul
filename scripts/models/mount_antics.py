#!/usr/bin/env python3
"""What the Vaulter, the Breath Grazer and the Void Drifter do about a player (alive/antic/MountAntics.java), and the clips
they and the ones they meet play at each other (alive/Encounters, alive/FarMeetings): one-shots over the first pose of
the main idle (moments.Moments).

The Vaulter lies on its belly: Worm finds, for any bend of its two ends, how its middle must stand so that both halves
touch the ground, and keeps the soles that are near the ground flat on it. A raised front is raised by its own back.

Run after the creatures' own scripts:  python3 scripts/models/mount_antics.py [vaulter|breath_grazer|void_drifter|tear_cube|shardmole ...] [clip ...]
"""
import math
import sys

import numpy as np

import breath_grazer as bg
import void_drifter as vd
from animcheck import Rig, corners
from animlib import write
from clipends import unwind
from moments import Moments, arc
from posekit import TAU, arrive, merge, pos, rot, scl, settle, ss, sst, window

SIDES = (("l", 1), ("r", -1))


def held(t, a, b, c, d, over=0.12):
    """0 -> 1 over a..b with a little overshoot, held, back over c..d."""
    return arrive(t, a, b, over, 1.9, 5.0) * (1 - sst(c, d, t))


def shiver(t, a, b, hz, lag=0.0):
    return math.sin(TAU * hz * (t - lag)) * window(t - lag, a, a + 0.12, b - 0.2, b)


# ================================================================ the Vaulter
FRONT, BACK = ["seg_f1", "seg_f2", "seg_f3", "head"], ["seg_b1", "seg_b2", "seg_b3", "tail"]
ORDER = BACK[::-1] + ["seg_mid"] + FRONT  # tail to head
LEG_OF = {"leg_tail": "tail", "leg_seg_b3": "seg_b3", "leg_seg_f3": "seg_f3", "leg_head": "head"}
SHUT = 2.9  # a lid's height that closes the eye


def bend(p, front=(), back=(), turn_f=(), turn_b=()):
    """Bends the two ends, from the middle outward: front and back lift an end by their degrees a link, turn_f and turn_b
    swing it to the creature's left."""
    for bones, up, side, s in ((FRONT, front, turn_f, -1), (BACK, back, turn_b, 1)):
        for i, b in enumerate(bones):
            rot(p, b, s * up[i] if i < len(up) else 0, s * side[i] if i < len(side) else 0, 0)


def feel(p, x, out=0.0, tip=None, only=None):
    """The feelers: x forward and down (+) or laid back (-), apart by `out`, their tips by `tip`."""
    for s, sg in SIDES:
        if only in (None, s):
            rot(p, "feeler_" + s, x, -sg * out, 0)
            rot(p, "feeler_" + s + "_tip", 0.8 * x if tip is None else tip, 0, 0)


def jaws(p, a):
    for s, sg in SIDES:
        rot(p, "mandible_" + s, 0, -sg * a, 0)


def claspers(p, a):
    for s, sg in SIDES:
        rot(p, "clasper_" + s, 0, -sg * a, 0)


def lids(p, k, only=None):
    """1 shuts the eyes, below 0 opens them wide."""
    for s, _ in SIDES:
        if only in (None, s):
            scl(p, "lid_" + s, 1, 1 + (SHUT - 1 if k > 0 else 0.8) * k, 1)


def swell(p, want):
    """Segment k (from the tail) at want(k) of its own size: each is keyed against the one it hangs from."""
    for k, b in enumerate(ORDER):
        up = [1.0] * 3 if k == 4 else want(k + 1 if k < 4 else k - 1)
        scl(p, b, *[a / u for a, u in zip(want(k), up)])


class Worm(Moments):
    def __init__(self):
        super().__init__("vaulter", "idle")
        for leg in LEG_OF:  # lie() finds the soles anew each time: what the idle has for them would come on top
            self.start.get(leg, {}).pop("rotation", None)
        pts = {b: corners(self.rig.bones[b]) for b in self.rig.bones if self.rig.bones[b].get("cubes")}
        low = {b: v for b, v in pts.items() if b.startswith(("seg_", "head", "tail", "foot_"))}
        self.all = pts
        f = lambda b: b in FRONT or b[5:-2] in FRONT
        self.halves = [{b: v for b, v in low.items() if f(b) == front or b == "seg_mid"} for front in (True, False)]
        self.rest = self.lows(self.mats(self.start))

    def lows(self, m):
        return np.array([min((m[b] @ v)[1].min() for b, v in half.items()) for half in self.halves])

    def lie(self, p):
        """The deltas p with the middle set so that both halves lie on the ground, and soles near it flat."""
        rise, tilt = getattr(self, "guess", (0.0, 0.0))
        for turn in range(2):
            for _ in range(8):
                q = merge(self.start, p, {"seg_mid": {"position": [0, rise, 0], "rotation": [tilt, 0, 0]}})
                e = self.rest - self.lows(self.mats(q))
                if abs(e).max() < 0.02:
                    break
                j = []
                for d in ((0.1, 0.0), (0.0, 0.1)):
                    q2 = merge(q, {"seg_mid": {"position": [0, d[0], 0], "rotation": [d[1], 0, 0]}})
                    j.append((self.lows(self.mats(q2)) - (self.rest - e)) / 0.1)
                step = np.linalg.lstsq(np.array(j).T, e, rcond=None)[0]
                rise, tilt = rise + float(np.clip(step[0], -4, 4)), tilt + float(np.clip(step[1], -4, 4))
            if turn:
                break
            # the soles: level where they stand, hanging a little where they don't
            m = self.mats(merge(self.start, p, {"seg_mid": {"position": [0, rise, 0], "rotation": [tilt, 0, 0]}}))
            for leg, b in LEG_OF.items():
                pitch = math.degrees(math.atan2(m[b][2, 1], m[b][1, 1]))
                foot = m[leg] @ np.array([0, 0, -28.0 if b == "head" else 28.0 if b == "tail" else -21.0 if b == "seg_f3" else 21.0, 1.0])
                k = 1 - ss(1.5, 5.0, foot[1])
                rot(p, leg, pitch * k - 14 * (1 - k))
        self.guess = (rise, tilt)
        pos(p, "seg_mid", 0, rise, 0)
        rot(p, "seg_mid", tilt)
        return p

    def drop(self, p):
        """The deltas p with the whole of it let down or raised so that its lowest point is on the ground (rolled over)."""
        m = self.mats(merge(self.start, p))
        lo = min((m[b] @ v)[1].min() for b, v in self.all.items() if not b.startswith("feeler"))
        pos(p, "root", 0, -lo, 0)
        return p

    def moment(self, length, fn, up=lambda t: 0.0, way=None, fps=30, ease=0.12):
        """fn(t): deltas; up(t): how high it is off the ground; way: lie or drop."""
        self.guess = (0.0, 0.0)

        def f(t):
            p = (way or self.lie)(fn(t))
            pos(p, "root", 0, up(t), 0)
            return p
        return self.once(length, f, fps=fps, ease=ease)


def wag(p, t, a, b, amp=16, hz=3.2):
    for i, bone in enumerate(BACK):
        rot(p, bone, 0, (0, 0.25, 0.6, 1.0)[i] * amp * shiver(t, a, b, hz, 0.04 * i), 0)


def tower_notice(t):
    """Somebody. It shrinks into itself, and then the whole front third of it goes up like a post, higher than the player
    looks for; first the one eye takes them in, then the other, and it lets itself down a link at a time."""
    p = {}
    duck = window(t, 0.0, 0.2, 0.26, 0.42)
    k = lambda d: arrive(t - d, 0.28, 0.52, 0.16, 2.2, 5.0) * (1 - sst(2.5, 3.1, t - d))
    look = lambda d: held(t - d, 0.75, 0.98, 1.4, 1.62) - held(t - d, 1.5, 1.74, 2.2, 2.6)
    bend(p, (31 * k(0.0) - 4 * duck, 33 * k(0.03) - 3 * duck, 17 * k(0.06), -62 * k(0.05) - 6 * duck),
         (0, 0, 4 * k(0.1), 9 * k(0.14)), (5 * look(0.12), 9 * look(0.08), 12 * look(0.04), 40 * look(0.0)), (0, 3 * look(0.1), 5 * look(0.15), 9 * look(0.2)))
    rot(p, "head", 0, 0, 15 * look(0.05))
    swell(p, lambda i: (1 + 0.10 * duck, 1 - 0.10 * duck, 1 - 0.10 * duck + (0.05 * k(0) if i > 4 else 0)))
    feel(p, -46 * duck + 22 * k(0.1) + 7 * shiver(t, 0.7, 2.4, 2.1), 14 * k(0.05), -30 * duck + 26 * k(0.16) + 14 * shiver(t, 0.7, 2.4, 2.1, 0.1))
    lids(p, 0.7 * duck - 0.9 * k(0.0) + 1.5 * window(t, 1.42, 1.5, 1.52, 1.6))
    jaws(p, 20 * window(t, 1.0, 1.1, 1.15, 1.3) + 20 * window(t, 1.85, 1.95, 2.0, 2.15))
    claspers(p, 22 * k(0.1))
    return p


def hoop(p, a, ends=1.7):
    """The inchworm's hoop, a degrees a link, both ends laid along the ground."""
    bend(p, (-a, -a, -a * 0.75, a * ends), (-a, -a, -a * 0.75, a * ends))


def arch_glad(t):
    """Its own rider: it draws itself up into the hoop it leaps from and lets go flat, twice, the second in a hurry, and
    then stands up to be looked at with its tail going."""
    p = {}
    one, two = held(t, 0.06, 0.42, 0.52, 0.62, 0.05), held(t, 0.78, 1.06, 1.12, 1.22, 0.05)
    flat = settle(t, 0.6, 1.0, 2.6, 6.0) + settle(t, 1.2, 1.0, 2.6, 6.0)
    up = held(t, 1.36, 1.64, 2.35, 2.8)
    hoop(p, 25 * one + 21 * two)
    fling = window(t, 0.56, 0.66, 0.7, 0.86) + window(t, 1.17, 1.26, 1.3, 1.44)
    bend(p, (0, 5 * fling, 10 * fling, 10 * fling), (0, 7 * fling, 13 * fling, 15 * fling))
    tilt = held(t, 1.62, 1.85, 2.15, 2.5)
    bend(p, (26 * up, 27 * up, 15 * up, -46 * up), (), (0, 4 * tilt, 6 * tilt, 14 * tilt))
    rot(p, "head", 0, 0, 30 * tilt)
    swell(p, lambda i: (1 + 0.10 * flat, 1 - 0.16 * flat, 1 + 0.07 * max(0, flat)))
    wag(p, t, 1.35, 2.7, 24, 3.0)
    feel(p, -60 * (one + two) + 40 * flat + 20 * up + 10 * shiver(t, 1.5, 2.6, 3.0), 12 * up)
    lids(p, 0.5 * (one + two) - 0.7 * up + 1.0 * window(t, 1.9, 2.0, 2.15, 2.3))
    jaws(p, 24 * up * abs(math.sin(TAU * 2.2 * t)))
    claspers(p, 26 * up)
    return p


def hide_peek(t):
    """Stared at, too far off to be worth running from: it pours its front round behind its own flank and lies there, all
    of it that it can't see being surely out of sight. One feeler comes up. An eye. They are still looking: down again."""
    p = {}
    c = lambda d: arrive(t - d, 0.12, 0.55, 0.06) * (1 - sst(3.0, 3.6, t - d))
    out = held(t, 1.5, 1.85, 2.15, 2.27, 0.05)
    up = window(t, 0.0, 0.12, 0.16, 0.34)
    sh = shiver(t, 0.6, 1.5, 9) + shiver(t, 2.3, 3.0, 9)
    fr = c(0.0) * (1 - 0.42 * out)
    bend(p, (10 * up + 5 * out, 8 * up + 11 * out, 8 * up + 12 * out, 8 * up - 14 * out), (),
         (27 * fr, 33 * fr, 36 * fr, 38 * fr + 1.2 * sh), (14 * c(0.1), 20 * c(0.15), 26 * c(0.2), 30 * c(0.25) + 1.2 * sh))
    rot(p, "head", 0, 0, 16 * out)
    swell(p, lambda i: (1 + 0.09 * c(0) + 0.008 * sh, 1 - 0.17 * c(0) * (1 - 0.6 * out * (i > 5)), 1 - 0.03 * c(0)))
    feel(p, -30 * up - 96 * c(0.02))
    one = held(t, 1.2, 1.42, 2.12, 2.24)
    rot(p, "feeler_r", 84 * one, 6 * one, 0)
    rot(p, "feeler_r_tip", 70 * one + 14 * shiver(t, 1.35, 2.2, 3.4), 0, 0)
    two = held(t, 1.5, 1.7, 2.12, 2.22)
    rot(p, "feeler_l", 84 * two, 0, 0)
    rot(p, "feeler_l_tip", 70 * two, 0, 0)
    lids(p, 0.95 * c(0.05) * (1 - out) - 0.7 * out)
    claspers(p, -14 * c(0.2))
    return p


HUMP = 11.0  # px


def ripple_greet(t):
    """Bowed to, it bows with all it has: the chin goes to the ground, and the bend goes on down it, one hump running from
    its neck to its tail, which it flings up; and the head comes up behind it to see how that was taken."""
    p = {}
    chin = held(t, 0.05, 0.34, 1.5, 1.8, 0.04)
    at = 27 - 62 * sst(0.3, 1.45, t)          # where the hump stands: px before the middle
    k = window(t, 0.3, 0.5, 1.2, 1.42)
    slope = lambda s: math.degrees(math.atan(-HUMP * k * 2 * (s - at) / 81 * math.exp(-((s - at) / 9) ** 2)))
    fl = held(t, 1.28, 1.44, 1.62, 2.1, 0.2)
    rise = held(t, 1.62, 1.95, 2.35, 2.75)
    m = slope(0)
    rot(p, "seg_mid", -m)
    prev = m
    for i, b in enumerate(FRONT):
        a = slope(7 * i + 7)
        rot(p, b, -(a - prev))
        prev = a
    prev = m
    for i, b in enumerate(BACK):
        a = slope(-7 * i - 7)
        rot(p, b, -(a - prev))
        prev = a
    bend(p, (-2 * chin + 20 * rise, -3 * chin + 22 * rise, -4 * chin + 13 * rise, 2 * chin - 40 * rise), (0, 10 * fl, 19 * fl, 26 * fl))
    rot(p, "head", 0, 12 * rise, 14 * rise)
    lids(p, 0.95 * window(t, 0.2, 0.4, 1.2, 1.5) - 0.7 * rise)
    feel(p, 34 * chin * (1 - rise) + 8 * rise - 30 * window(t, 1.6, 1.75, 1.85, 2.1), 24 * chin)
    claspers(p, 30 * fl)
    jaws(p, 18 * window(t, 2.0, 2.1, 2.2, 2.4))
    swell(p, lambda i: (1, 1 - 0.10 * chin * (i > 6), 1))
    return p


def reach_taste(t):
    """Driftberries. Its hind feet stay where they are and the rest of it goes: it draws out longer and longer toward them,
    feelers patting at the air, thinks better of it and snaps back short, and can't help drawing out again."""
    p = {}
    a = held(t, 0.15, 0.95, 1.45, 1.6, 0.03)
    b = held(t, 1.95, 2.65, 3.05, 3.5, 0.03)
    back = settle(t, 1.56, 1.0, 1.9, 4.5)
    r = a + 0.8 * b
    long = lambda i: 0.26 * r * (0.5 + 0.06 * i) - 0.13 * max(0, back)
    swell(p, lambda i: (1 - 0.35 * long(i), 1 - 0.45 * long(i), 1 + long(i)))
    pos(p, "root", 0, 0, -9.0 * r + 3.5 * max(0, back))  # the tail end holds its ground
    sway = math.sin(TAU * 0.9 * t) * r
    bend(p, (17 * r + 3 * back, 20 * r + 4 * back, 13 * r + 6 * back, -34 * r + 16 * back), (), (6 * sway, 8 * sway, 10 * sway, 16 * sway))
    rot(p, "head", 0, 0, -20 * sway)
    pat = lambda d: max(0.0, math.sin(TAU * 2.4 * (t - d))) * r
    for s, sg, d in (("l", 1, 0.0), ("r", -1, 0.21)):
        rot(p, "feeler_" + s, 22 * r + 34 * pat(d) - 70 * max(0, back), -sg * 10 * r, 0)
        rot(p, "feeler_" + s + "_tip", 20 * r + 40 * pat(d + 0.07) - 40 * max(0, back), 0, 0)
    jaws(p, 34 * r * abs(math.sin(TAU * 1.9 * t)))
    lids(p, -0.8 * r + 1.6 * window(t, 1.54, 1.6, 1.68, 1.85))
    for i, b_ in enumerate(BACK):
        rot(p, b_, 0, -3 * sway * i / 3, 0)
    return p


HOP_AT, HOP_TIME = 0.70, 0.60  # it leaves the ground at tick 14


def spring_play(t):
    """You jump, it jumps: it gathers into its hoop until it trembles, goes up all at once with both ends flung high, and the
    fall runs down it from end to end."""
    p = {}
    b = sst(0.05, 0.6, t) * (1 - sst(HOP_AT - 0.06, HOP_AT + 0.05, t))
    hoop(p, 24 * b)
    air = window(t, HOP_AT - 0.04, HOP_AT + 0.12, HOP_AT + 0.3, HOP_AT + HOP_TIME)
    dn = HOP_AT + HOP_TIME
    out = 1 - sst(2.0, 2.4, t)
    bend(p, (5 * air, 10 * air, 13 * air, 12 * air), (5 * air, 11 * air, 14 * air, 14 * air))
    hit = lambda i: settle(t, dn + 0.022 * (8 - i), 1.0, 2.0, 4.2) * out
    nod = settle(t, dn + 0.02, 1.0, 1.7, 3.6) * out
    bend(p, (0, 6 * -nod, 10 * -nod, 12 * -nod), (0, -4 * nod, -8 * nod, 12 * max(0, nod)))
    tr = 0.02 * shiver(t, 0.35, 0.75, 13)
    swell(p, lambda i: (1 + 0.20 * hit(i) + 0.05 * b + tr, 1 - 0.30 * hit(i) - 0.05 * b - tr, 1 + 0.09 * air))
    sh = shiver(t, dn + 0.5, 2.35, 6.5)
    for i, s in enumerate(ORDER):
        rot(p, s, 0, 3.5 * shiver(t, dn + 0.45, 2.35, 6.0, 0.03 * (8 - i)), 5 * shiver(t, dn + 0.45, 2.35, 6.0, 0.03 * (8 - i)) if s != "seg_mid" else 0)
    feel(p, -72 * b + 30 * air + 60 * nod + 12 * sh, 10 * air)
    lids(p, 0.55 * b - 0.9 * air + 1.6 * window(t, dn, dn + 0.06, dn + 0.12, dn + 0.3))
    jaws(p, 30 * air)
    claspers(p, 28 * air)
    return p


def after_wonder(t):
    """You go. It gets up as tall as it can to keep you in sight, swaying for a better view, taller still; then it sinks,
    and the head goes down last."""
    p = {}
    a = held(t, 0.1, 0.6, 2.4, 3.2, 0.05)
    b = held(t, 1.1, 1.4, 1.95, 2.4, 0.08)
    s = lambda d: math.sin(TAU * (t - d - 0.6) / 1.5) * window(t - d, 0.6, 0.85, 1.8, 2.3)
    sad = window(t, 2.5, 2.9, 3.1, 3.55)
    bend(p, (15 * a + 11 * b, 17 * a + 9 * b, 12 * a + 4 * b, -30 * a - 16 * b - 16 * sad), (), (6 * s(0.1), 8 * s(0.06), 8 * s(0.03), 8 * s(0)))
    rot(p, "head", 0, 0, 16 * s(0.1))
    feel(p, 24 * a - 34 * b + 40 * sad, 14 * a, 30 * a - 40 * b + 50 * sad)
    lids(p, -0.8 * a + 0.75 * sad)
    for i, bone in enumerate(BACK):
        rot(p, bone, 0, -4 * s(0.1 + 0.05 * i) * i / 2, 0)
    jaws(p, 28 * window(t, 1.35, 1.45, 1.6, 1.8))
    return p


def topple_play(worm):
    """The calf's bow: it means to stand up like a big one, does, goes on standing up past the point of it, and is on its back
    with every foot in the air. It lies there a moment. Then it rocks itself over and is up as if nothing had been."""
    def f(t):
        p = {}
        up = sst(0.05, 0.55, t) * (1 - sst(0.72, 1.0, t))
        over = arrive(t, 0.66, 1.02, 0.05, 2.0, 6.0) * (1 - arrive(t, 1.95, 2.4, 0.07, 1.7, 5.0))
        rock = math.sin(TAU * (t - 1.2) / 0.5) * window(t, 1.2, 1.5, 1.85, 2.05)
        bend(p, (20 * up, 24 * up, 18 * up, -6 * up), (0, 0, 0, 0))
        lie = window(t, 0.8, 1.05, 1.85, 2.3)
        bend(p, (-9 * lie, -11 * lie, -9 * lie, -4 * lie), (-7 * lie, -9 * lie, -9 * lie, -4 * lie), (6 * rock, 9 * rock, 10 * rock, 12 * rock), (-6 * rock, -9 * rock, -10 * rock, -12 * rock))
        a = 172 * over + 13 * rock
        c = np.array([0, 6.0, 0, 1])
        q = worm.rig.local("root", (0, 0, a)) @ c
        rot(p, "root", 0, 0, a)
        pos(p, "root", float(q[0]), 0, 0)
        for i, leg in enumerate(LEG_OF):
            rot(p, leg, 38 * math.sin(TAU * 3.1 * t + 1.7 * i) * lie)
        feel(p, 20 * up - 40 * window(t, 0.6, 0.8, 0.95, 1.2) + 24 * lie * math.sin(TAU * 2.2 * t), 14)
        lids(p, -0.95 * window(t, 0.5, 0.7, 1.9, 2.3) + 1.8 * window(t, 1.18, 1.25, 1.3, 1.4) + 1.6 * window(t, 1.45, 1.5, 1.54, 1.62))
        jaws(p, 30 * lie)
        sh = lambda d: shiver(t, 2.35, 2.75, 7, d)
        for i, s in enumerate(ORDER):
            rot(p, s, 0, 3 * sh(0.02 * (8 - i)), 0)
        return p

    def way(p):
        a = abs(p["root"]["rotation"][2])
        k = ss(6, 26, a)
        if k <= 0:
            return worm.lie(p)
        if k >= 1:
            return worm.drop(p)
        guess = worm.guess
        q, r = worm.lie(merge(p)), worm.drop(merge(p))
        worm.guess = guess
        return blend(q, r, k)
    return worm.moment(2.8, f, up=lambda t: 5.0 * arc(t, 0.68, 1.0) + 4 * arc(t, 1.98, 2.3), way=way, fps=40)


def blend(a, b, w):
    out = {}
    for bone in set(a) | set(b):
        for ch in set(a.get(bone, {})) | set(b.get(bone, {})):
            rest = [1.0] * 3 if ch == "scale" else [0.0] * 3
            out.setdefault(bone, {})[ch] = [x + (y - x) * w for x, y in zip(a.get(bone, {}).get(ch, rest), b.get(bone, {}).get(ch, rest))]
    return out


DASH, DASH_RATE = 3.0, 2.2  # seconds of running, and how fast the gallop goes meanwhile


def dash_play(worm):
    """The calf has seen somebody and has to do something about it: once round at full stretch, and up short before them,
    front in the air."""
    gallop, tracks = worm.rig.clip("gallop")
    keys = sorted(set(tracks))

    def f(t):
        u = (t * DASH_RATE) % gallop
        run = {}
        for b, ch in keys:
            run.setdefault(b, {})[ch] = list(tracks[(b, ch)].at(u))
        k = ss(0.0, 0.16, t) * (1 - ss(DASH - 0.1, DASH + 0.08, t))
        up = held(t, DASH, DASH + 0.2, DASH + 0.55, DASH + 0.98, 0.25)
        p = {}
        if t > DASH - 0.12:
            bend(p, (17 * up, 20 * up, 12 * up, -34 * up), (0, 0, 5 * up, 12 * up))
            rot(p, "head", 0, 0, 12 * up)
            feel(p, 26 * up, 14 * up)
            lids(p, -0.8 * up)
            worm.lie(p)
        lean = 7 * k
        q = merge(run, {"root": {"rotation": [0, 0, -lean]}})
        return blend(merge(worm.start, p), q, k)
    worm.guess = (0.0, 0.0)
    return worm.once(DASH + 1.0, lambda t: f(t), fps=40, over={})


def gauge_up(t):
    """There is a Grazer in the way. It takes the measure of it, from the ground up: chin down, and slowly up the whole of it
    with the front rising after the eyes; it draws itself up into its hoop. It can do that (and the leap follows, tick 46)."""
    p = {}
    low = window(t, 0.0, 0.25, 0.3, 0.6)
    up = sst(0.35, 1.1, t) * (1 - sst(1.5, 1.9, t))
    nod = window(t, 1.12, 1.24, 1.28, 1.42)
    back = window(t, 1.5, 1.95, 2.26, 2.4)
    bend(p, (-2 * low + 17 * up, -3 * low + 19 * up, -4 * low + 13 * up, -8 * low - 14 * up + 15 * window(t, 0.8, 1.05, 1.1, 1.25) - 18 * nod), ())
    hoop(p, 26 * back)
    feel(p, 30 * low + 16 * up - 50 * back, 14 * up)
    lids(p, 0.45 * low - 0.8 * up + 0.5 * back)
    claspers(p, 20 * back)
    jaws(p, 24 * nod)
    return p


def proud_shake(t):
    """Over, and down in one piece: front up, a shudder that starts at the face and goes out at the tail, and a look back over
    its shoulder at what it went over."""
    p = {}
    up = held(t, 0.05, 0.35, 0.75, 1.1)
    sh = lambda i: shiver(t, 0.3, 1.15, 5.5, 0.045 * (8 - i))
    bk = held(t, 1.1, 1.45, 2.0, 2.4)
    bend(p, (24 * up + 13 * bk, 24 * up + 14 * bk, 13 * up + 8 * bk, -44 * up - 16 * bk), (0, 0, 6 * bk, 12 * bk), (13 * bk, 20 * bk, 24 * bk, 30 * bk), (0, 0, 0, -10 * bk))
    for i, s in enumerate(ORDER):
        rot(p, s, 0, 6 * sh(i), 8 * sh(i) if s != "seg_mid" else 0)
    feel(p, 18 * bk + 30 * sh(9), 10 * bk, 40 * sh(11))
    lids(p, 0.9 * window(t, 0.3, 0.4, 0.9, 1.05) - 0.7 * bk)
    jaws(p, 24 * up)
    return p


SPRING = 1.1  # the calf's leap, tick 22; about 0.5 s in the air


def pounce_play(t):
    """The calf hunts: chest on the ground, its whole back half in the air and quivering; it goes, comes down on nothing with
    both its front pairs, and lifts itself up to look for it underneath, one side and then the other."""
    p = {}
    st = sst(0.02, 0.35, t) * (1 - sst(SPRING - 0.06, SPRING + 0.08, t))
    low = window(t, SPRING - 0.16, SPRING - 0.05, SPRING - 0.02, SPRING + 0.08)
    bend(p, (-2 * st, -3 * st, -2 * st, 6 * st), (19 * st - 8 * low, 17 * st, 11 * st, -8 * st))
    w = shiver(t, 0.3, 1.05, 4.2)
    for i, b in enumerate(BACK):
        rot(p, b, 0, (3, 6, 10, 15)[i] * shiver(t, 0.3, 1.08, 4.2, 0.03 * i), 0)
    air = window(t, SPRING - 0.02, SPRING + 0.14, SPRING + 0.28, SPRING + 0.5)
    bend(p, (4 * air, 8 * air, 5 * air, -30 * air), (6 * air, 9 * air, 11 * air, 12 * air))
    dn = SPRING + 0.5
    hit = lambda i: settle(t, dn + 0.02 * (8 - i), 1.0, 2.4, 6.0)
    und = held(t, dn + 0.16, dn + 0.36, dn + 0.72, dn + 0.9, 0.1)
    s = math.sin(TAU * (t - dn - 0.2) / 0.55) * und
    bend(p, (18 * und, 9 * und, -22 * und, -52 * und), (), (0, 5 * s, 9 * s, 16 * s))
    rot(p, "head", 0, 0, -12 * s)
    swell(p, lambda i: (1 + 0.13 * hit(i), 1 - 0.22 * hit(i), 1 + 0.06 * air))
    feel(p, 40 * st - 50 * air + 40 * und, 16 * st, 20 * st - 40 * air + 20 * und)
    lids(p, -0.8 * st - 0.6 * und + 1.2 * window(t, dn, dn + 0.05, dn + 0.1, dn + 0.2))
    jaws(p, 34 * air + 16 * und)
    return p


def startle_up(t):
    """It is there after all, and coming: the calf goes back on its tail with all its front feet in the air, paddling, sways
    there and drops."""
    p = {}
    k = lambda d: arrive(t - d, 0.03, 0.2, 0.22, 2.4, 4.5) * (1 - sst(1.3, 1.75, t - d))
    pd = math.sin(TAU * 4.2 * t) * window(t, 0.15, 0.3, 1.0, 1.35)
    sway = math.sin(TAU * t / 0.9) * window(t, 0.2, 0.5, 1.0, 1.4)
    bend(p, (29 * k(0), 27 * k(0.02), 17 * k(0.04), -34 * k(0.04)), (0, 0, 0, 10 * k(0.1)), (4 * sway, 6 * sway, 7 * sway, 6 * sway))
    pos(p, "root", 0, 0, 4.5 * k(0))
    rot(p, "leg_head", 34 * pd)
    rot(p, "leg_seg_f3", -34 * pd)
    feel(p, -60 * k(0) + 34 * k(0.25), 24 * k(0.05))
    lids(p, -1.0 * k(0))
    jaws(p, 36 * k(0.02))
    claspers(p, 26 * k(0.05))
    return p


def hole_sniff(t):
    """It went in here. The calf puts its face in the hole as far as it goes, its back end standing up behind it and working;
    it comes out with a jerk, and blows the dust off."""
    p = {}
    k = held(t, 0.08, 0.4, 1.3, 1.45, 0.08)
    w = lambda i: shiver(t, 0.35, 1.4, 2.6, 0.05 * i)
    bend(p, (-6 * k, -9 * k, -14 * k, -22 * k), (27 * k, 21 * k, 9 * k, -12 * k), (0, 3 * w(0), 5 * w(0), 7 * w(0)), tuple(-a * w(1 + i) for i, a in enumerate((3, 6, 10, 14))))
    dig = shiver(t, 0.4, 1.35, 5.0)
    pos(p, "root", 0, 0, 1.0 * dig * k)
    rot(p, "leg_head", 24 * dig)
    out = settle(t, 1.42, 1.0, 1.6, 3.5) * (1 - sst(1.95, 2.2, t))
    bend(p, (12 * out, 14 * out, 12 * out, 10 * out))
    sh = shiver(t, 1.55, 2.1, 8)
    rot(p, "head", 0, 12 * sh, 10 * sh)
    feel(p, -50 * k + 40 * out + 20 * sh)
    lids(p, 0.9 * k - 0.6 * max(0, out) + 0.8 * window(t, 1.55, 1.65, 1.8, 2.0))
    jaws(p, 30 * k * abs(dig) + 26 * max(0, out))
    return p


def vaulter():
    w = Worm()
    lay = lambda length, fn, **k: lambda: w.moment(length, fn, **k)
    return {
        "tower_notice": lay(3.2, tower_notice), "arch_glad": lay(2.9, arch_glad), "hide_peek": lay(3.7, hide_peek), "ripple_greet": lay(2.9, ripple_greet),
        "reach_taste": lay(3.6, reach_taste), "spring_play": lay(2.4, spring_play), "after_wonder": lay(3.6, after_wonder), "topple_play": lambda: topple_play(w),
        "dash_play": lambda: dash_play(w), "gauge_up": lay(2.4, gauge_up), "proud_shake": lay(2.5, proud_shake), "pounce_play": lay(2.5, pounce_play),
        "startle_up": lay(1.8, startle_up), "hole_sniff": lay(2.2, hole_sniff),
    }


# ================================================================ the Breath Grazer: it hangs in the air, and all it has trails after it
BUDS = ("left", "right", "top")


def sacs(p, k, which=BUDS):
    for n in which:
        scl(p, "sac_" + n, k, k, k)


class Hung(Moments):
    """One that floats: a clip is what it adds to the idle."""
    def moment(self, length, fn, fps=30):
        def f(t):
            return merge({}, fn(t))
        return self.once(length, f, fps=fps)


def sail_display(t):
    """Somebody on the ground. It drops back, and then stands itself up on the air before them, wings out to the tips, the
    whole pale underside and the lit mouth of it over their head; hangs there on slow strokes, and lets itself fall forward."""
    p = {}
    dip = window(t, 0.0, 0.28, 0.34, 0.6)
    k = lambda d: arrive(t - d, 0.32, 0.95, 0.10, 1.2, 3.5) * (1 - sst(2.35, 2.85, t - d))
    fall = settle(t, 2.8, 1.0, 1.3, 3.2) * (1 - sst(3.25, 3.6, t))
    row = lambda d: math.sin(TAU * (t - d) / 0.8) * window(t, 0.8, 1.1, 2.1, 2.5)
    rot(p, "body", 13 * dip - 66 * k(0) + 13 * fall, 0, 5 * row(0.3))
    pos(p, "body", 0, -3.0 * dip + 11 * k(0) + 1.4 * row(0.2) - 2 * fall, 3.0 * dip + 1.0 * k(0))
    rot(p, "head", 10 * dip + 34 * k(0.1) + 9 * fall, 0, 0)
    bg.lid(p, 0.5 * dip - 1.0 * k(0.05))
    bg.fins(p, -26 * dip + 40 * k(0.05) + 15 * row(0), 14 * dip - 14 * k(0.05), -20 * dip + 26 * k(0.15) + 17 * row(0.14),
            -26 * dip + 40 * k(0.08) + 15 * row(0.04), 14 * dip - 14 * k(0.08), -20 * dip + 26 * k(0.18) + 17 * row(0.18))
    for i, n in enumerate(BUDS):
        d = 0.16 + 0.06 * i
        bg.bud(p, n, -22 * window(t, 0.3, 0.5, 0.6, 1.0) + 58 * k(d) - 26 * settle(t, 2.85 + 0.05 * i, 1.0, 1.4, 3.0) * (1 - sst(3.25, 3.6, t)), 20 * k(d), 8 * row(0.2 + 0.1 * i))
    rot(p, "tail", 26 * k(0.12) - 14 * fall)
    rot(p, "tail_end", 30 * k(0.2) - 18 * fall)
    return p


def guard_ruffle(t):
    """Too near, and it knows what people come for: it swings its flank to them, folds its wings, and hauls all three of its
    orbs in over its back; watches from under its lid; and lets them out again one at a time, the last with a flick."""
    p = {}
    k = arrive(t, 0.08, 0.42, 0.08) * (1 - sst(2.4, 3.1, t))
    way = arrive(t, 0.05, 0.6, 0.06) * (1 - sst(2.3, 3.1, t))
    sh = shiver(t, 0.45, 1.6, 8)
    look = held(t, 1.0, 1.2, 1.7, 1.9)
    rot(p, "body", 5 * k, 46 * way, -17 * k + 0.8 * sh)
    pos(p, "body", 0.2 * sh, -2.6 * k, 3.4 * k)
    rot(p, "head", 8 * k - 12 * look, -34 * way - 8 * look, 9 * k)
    bg.lid(p, 0.85 * k - 0.95 * look)
    bg.fins(p, -26 * k, 56 * k, -30 * k + 2 * sh, -24 * k, 54 * k, -28 * k - 2 * sh)
    for i, n in enumerate(("left", "right", "top")):
        a, b = 0.12 + 0.05 * i, 1.65 + 0.4 * i
        q = arrive(t, a, a + 0.3, 0.05) * (1 - arrive(t, b, b + 0.28, 0.25, 1.9, 4.0)) if t < 3.15 else 0.0
        q *= 1 if t < 3.0 else 1 - sst(3.0, 3.15, t)
        bg.bud(p, n, (112, 106, 122)[i] * q + 1.5 * sh * q, (-14, -12, 0)[i] * q, 0, 0.36)
        sacs(p, 1 - 0.2 * max(0, q), (n,))
    rot(p, "tail", -15 * k, -16 * way)
    rot(p, "tail_end", -20 * k, -20 * way)
    return p


BREATH = (1.55, 1.1)  # bow_gust: from when it breathes out, and how long


def bow_gust(t):
    """Bowed to, it bows: it draws itself up and full, wings spread, stops there; then the whole long body goes over nose
    down, slowly, and it lets the breath go along the ground at their feet."""
    p = {}
    u = arrive(t, 0.05, 0.75, 0.05) * (1 - sst(1.05, 1.5, t))
    b = lambda d: arrive(t - d, 1.05, 1.6, 0.08, 1.1, 4.0) * (1 - sst(2.7, 3.45, t - d))
    out = window(t, 1.5, 1.8, 2.4, 2.8)
    rot(p, "body", -19 * u + 36 * b(0))
    pos(p, "body", 0, 5.0 * u + 3.0 * b(0), 4.0 * u - 4.0 * b(0))
    rot(p, "head", -20 * u + 24 * b(0.06), 0, 0)
    k = 1 + 0.07 * u - 0.035 * out
    scl(p, "body", k, k, 1)
    scl(p, "mouth", 1 + 0.06 * out, 1 - 0.25 * u + 0.12 * out, 1)
    bg.lid(p, -0.9 * u + 0.8 * b(0.05))
    push = math.sin(TAU * (t - 1.5) / 1.2) * out
    bg.fins(p, 42 * u - 22 * b(0) + 9 * push, -18 * u + 22 * b(0), 32 * u - 22 * b(0.12) + 12 * push, 40 * u - 20 * b(0.03) + 9 * push, -18 * u + 22 * b(0.03), 30 * u - 20 * b(0.15) + 12 * push)
    for i, n in enumerate(BUDS):
        d = 0.10 + 0.07 * i
        bg.bud(p, n, -20 * u + 44 * b(d), 12 * u + 10 * b(d), 7 * math.sin(TAU * (t - d) / 0.9) * out)
        sacs(p, 1 + 0.16 * window(t, 0.3 + 0.1 * i, 0.7 + 0.1 * i, 1.4 + 0.1 * i, 2.2 + 0.1 * i), (n,))
    rot(p, "tail", 10 * u + 20 * b(0.1))
    rot(p, "tail_end", 12 * u + 24 * b(0.2))
    return p


def gape_taste(t):
    """Breath in a bottle, or a bloom: it comes at the air before them with its mouth as wide as it goes, and mows it, a
    long sweep to one side and one to the other, each swallow going back through it and out along its tethers."""
    p = {}
    k = arrive(t, 0.05, 0.5, 0.1) * (1 - sst(2.6, 3.2, t))
    s = lambda d: math.sin(TAU * (t - d - 0.35) / 1.5) * window(t - d, 0.35, 0.7, 2.3, 2.75)
    gl = lambda d: window(t - d, 0.95, 1.05, 1.1, 1.3) + window(t - d, 1.7, 1.8, 1.85, 2.05)
    rot(p, "body", -6 * k, 17 * s(0.12), -19 * s(0.06))
    pos(p, "body", 4 * s(0.1), 1.0 * k, -4.0 * k)
    rot(p, "head", -15 * k + 16 * gl(0), 34 * s(0), 8 * s(0.05))
    scl(p, "mouth", 1 + 0.10 * k, 1 + 0.28 * k - 0.6 * gl(0), 1)
    bg.lid(p, -1.0 * k + 0.9 * gl(0.02))
    bg.fins(p, 10 * k + 22 * s(0.1), -8 * k, 24 * s(0.22), 10 * k - 22 * s(0.1), -8 * k, -24 * s(0.22))
    for i, n in enumerate(BUDS):
        d = 0.24 + 0.06 * i
        bg.bud(p, n, 14 * k, 16 * s(d) * (1 if n != "right" else -1), 14 * s(d))
        sacs(p, 1 + 0.25 * gl(0.3 + 0.08 * i), (n,))
    rot(p, "tail", 8 * k, -14 * s(0.25))
    rot(p, "tail_end", 8 * k, -20 * s(0.35))
    return p


def loop_play(m):
    """Whoever has fed it: it sinks to get way on, and goes clean over backwards for them, its orbs swung out to the ends of
    their tethers, and comes up under its own tail, rocking."""
    A, B = 0.42, 1.5

    def f(t):
        p = {}
        out = 1 - sst(2.2, 2.6, t)
        w = window(t, 0.0, 0.3, 0.34, 0.6)
        a = -360 * sst(A - 0.06, B, t)
        r = math.radians(-a)
        air = window(t, A, A + 0.25, B - 0.3, B)
        rk = settle(t, B - 0.02, 1.0, 1.25, 2.8) * out
        rot(p, "body", 16 * w + a - 13 * rk)
        pos(p, "body", 0, -3 * w + 9 * (1 - math.cos(r)) + 11 * arc(t, A, B) - 2.0 * rk, 5 * w - 9 * math.sin(r))
        rot(p, "head", 10 * w - 18 * air - 10 * settle(t, B + 0.06, 1.0, 1.25, 2.8) * out)
        flap = math.sin(TAU * (t - A) / 0.5) * air
        bg.fins(p, 28 * w - 20 * air + 24 * flap + 22 * rk, 20 * air, 20 * w + 28 * math.sin(TAU * (t - A - 0.1) / 0.5) * air + 18 * settle(t, B + 0.1, 1.0, 1.25, 2.8) * out)
        for i, n in enumerate(BUDS):
            d = 0.05 * i
            bg.bud(p, n, -28 * window(t - d, A, A + 0.3, B - 0.2, B + 0.1) + 40 * settle(t, B + d, 1.0, 1.3, 2.6) * out, 34 * air, 0)
        rot(p, "tail", 22 * air + 18 * settle(t, B + 0.08, 1.0, 1.25, 2.8) * out)
        rot(p, "tail_end", 26 * air + 24 * settle(t, B + 0.16, 1.0, 1.25, 2.8) * out)
        bg.lid(p, -0.9 * air)
        return p
    return unwind(m.moment(2.6, f, fps=40))


def roll_wonder(m):
    """Stared at, it wonders what there is to see, and tries it the other way up: over it goes, slowly, and hangs there on its
    back with its head bent round to them; finds nothing in it, and rolls on home."""
    def f(t):
        p = {}
        a = -22 * window(t, 0.0, 0.25, 0.28, 0.6) + 180 * arrive(t, 0.3, 1.05, 0.05, 1.1, 3.5) + 180 * sst(2.35, 3.05, t) + 14 * settle(t, 3.02, 1.0, 1.4, 4.0) * (1 - sst(3.5, 3.8, t))
        u = window(t, 0.6, 1.1, 2.3, 2.75)
        look = held(t, 1.15, 1.45, 2.05, 2.35)
        row = lambda d: math.sin(TAU * (t - d) / 0.85) * u
        rot(p, "body", 0, 0, a)
        pos(p, "body", 0, 9.0 * window(t, 0.35, 0.9, 2.6, 3.1) + 1.3 * row(0.2), 0)
        rot(p, "head", -20 * u, 26 * look - 16 * window(t, 1.0, 1.15, 1.2, 1.45), 22 * look)
        bg.lid(p, -1.0 * u + 1.7 * window(t, 1.7, 1.78, 1.82, 1.95))
        bg.fins(p, 14 * row(0) - 14 * u, 0, 16 * row(0.12), 14 * row(0.05) - 14 * u, 0, 16 * row(0.17))
        for i, n in enumerate(BUDS):
            bg.bud(p, n, -46 * window(t, 0.75 + 0.07 * i, 1.25 + 0.07 * i, 2.4 + 0.05 * i, 2.95 + 0.05 * i), 12 * u, 10 * row(0.2 + 0.09 * i))
        rot(p, "tail", -16 * u, 10 * row(0.3))
        rot(p, "tail_end", -20 * u, 14 * row(0.4))
        return p
    return unwind(m.moment(3.8, f, fps=36))


def bank_sail(t):
    """Something with wings goes by that is neither its kind nor a dragon's: it lays itself right over and swings its whole
    length round after them, the orbs dragged through the turn behind it."""
    p = {}
    y = lambda d: -30 * window(t - d, 0.0, 0.3, 0.34, 0.8) + 62 * sst(0.4, 1.2, t - d) * (1 - sst(1.7, 2.5, t - d))
    b = arrive(t, 0.35, 0.8, 0.08) * (1 - sst(1.5, 2.2, t))
    rot(p, "body", -14 * b, y(0.08), 16 * window(t, 0.0, 0.25, 0.3, 0.5) - 58 * b)
    pos(p, "body", 0, 3.5 * b, 0)
    rot(p, "head", -10 * b, 0.45 * y(0), 14 * b)
    bg.lid(p, -0.9 * b)
    bg.fins(p, 34 * b, 0, 24 * window(t, 0.45, 0.9, 1.6, 2.3), -30 * b, 0, -14 * window(t, 0.45, 0.9, 1.6, 2.3))
    for i, n in enumerate(BUDS):
        d = 0.2 + 0.07 * i
        rot(p, "tether_%s_a" % n, 12 * b, -0.5 * (y(0) - y(d)), 0)
        rot(p, "tether_%s_b" % n, 8 * b, -0.7 * (y(0) - y(d + 0.12)), 0)
    rot(p, "tail", 6 * b, -0.6 * (y(0) - y(0.2)))
    rot(p, "tail_end", 6 * b, -0.8 * (y(0) - y(0.3)))
    return p


def duck_notice(t):
    """Something fat is coming over it: down, flat, lid shut, orbs laid back along its tail. It passes. The head comes up, and
    the rest of it, after what that was."""
    p = {}
    k = arrive(t, 0.04, 0.24, 0.1) * (1 - sst(1.15, 1.55, t))
    up = lambda d: held(t - d, 1.2, 1.65, 2.2, 2.7, 0.1)
    sh = shiver(t, 0.25, 1.1, 9)
    rot(p, "body", 7 * k - 25 * up(0), 0, 0.8 * sh + 7 * up(0))
    pos(p, "body", 0.25 * sh, -4.0 * k + 2.5 * up(0), 1.0 * k)
    rot(p, "head", 15 * k - 27 * up(-0.08), 14 * up(0.1), 0)
    bg.lid(p, 1.0 * k - 1.0 * up(0))
    bg.fins(p, -20 * k + 20 * up(0), 24 * k, -24 * k + 16 * up(0.1))
    for i, n in enumerate(BUDS):
        bg.bud(p, n, (-34, -30, -52)[i] * k + 34 * up(0.1 + 0.06 * i), 8 * up(0.1), 0, 0.3)
        sacs(p, 1 - 0.15 * k, (n,))
    rot(p, "tail", -10 * k + 16 * up(0.1))
    rot(p, "tail_end", -12 * k + 18 * up(0.2))
    return p


HUFF = (0.62, 0.35)


def huff_ruffle(t):
    """Nobody asked it. It fills itself up, blows the whole of it out in one, and shakes from the lid to the last orb."""
    p = {}
    u = arrive(t, 0.04, 0.45, 0.06) * (1 - sst(0.56, 0.66, t))
    b = settle(t, 0.58, 1.0, 1.3, 3.2) * (1 - sst(1.9, 2.3, t))
    sh = lambda d: shiver(t, 0.9, 1.9, 3.6, d)
    rot(p, "body", -15 * u + 24 * b, 5 * sh(0.05), 11 * sh(0.05))
    pos(p, "body", 0, 3 * u - 1.5 * b, 4 * u - 7 * b)
    k = 1 + 0.09 * u - 0.05 * max(0, b)
    scl(p, "body", k, k, 1)
    rot(p, "head", -20 * u + 24 * b, 20 * sh(0), -13 * sh(0.02))
    bg.lid(p, 0.5 * u + 0.6 * window(t, 0.9, 1.0, 1.7, 1.95))
    bg.fins(p, 32 * u - 36 * b + 13 * sh(0.1), 0, 22 * u - 30 * b + 16 * sh(0.16), 32 * u - 36 * b - 13 * sh(0.1), 0, 22 * u - 30 * b - 16 * sh(0.16))
    for i, n in enumerate(BUDS):
        bg.bud(p, n, -18 * u + 42 * settle(t, 0.66 + 0.05 * i, 1.0, 1.4, 3.0) * (1 - sst(1.9, 2.3, t)), 20 * sh(0.18 + 0.05 * i), 14 * sh(0.2 + 0.05 * i))
    rot(p, "tail", 12 * b, 14 * sh(0.18))
    rot(p, "tail_end", 14 * b, 20 * sh(0.26))
    return p


SIGH = (2.75, 0.8)


def hand_glad(t):
    """A long hand on its brow. It holds quite still for it; then the weight of the head comes up into the palm and goes round
    under it, one way and the other, while everything behind lets go: lid, wings, the orbs one by one. At the end it sighs."""
    p = {}
    still = window(t, 0.0, 0.16, 0.3, 0.5)
    k = sst(0.35, 0.95, t) * (1 - sst(3.2, 3.8, t))
    a = TAU * (t - 0.8) / 1.0
    r = window(t, 0.8, 1.15, 2.3, 2.75)
    sigh = window(t, 2.65, 2.95, 3.2, 3.75)
    rot(p, "body", -8 * k + 12 * sigh, 6 * math.sin(a - 0.7) * r, 9 * math.sin(a - 0.6) * r)
    pos(p, "body", 1.6 * math.sin(a - 0.5) * r, 5.0 * k - 2.5 * sigh, -3.0 * k)
    rot(p, "head", -8 * still - 13 * k + 9 * math.cos(a) * r + 22 * sigh, 17 * math.sin(a) * r, -21 * math.sin(a - 0.25) * r)
    bg.lid(p, -0.8 * still + 0.95 * k)
    bg.fins(p, -26 * sst(0.6, 1.3, t) * k, 10 * k, -20 * k + 4 * math.sin(a - 1.4) * r, -24 * sst(0.8, 1.5, t) * k, 12 * k, -18 * k - 4 * math.sin(a - 1.6) * r)
    for i, n in enumerate(BUDS):
        s = sst(0.8 + 0.35 * i, 1.35 + 0.35 * i, t) * (1 - sst(3.05, 3.75, t))
        bg.bud(p, n, -34 * s + 12 * still, 16 * s, 11 * math.sin(a - 1.2 - 0.3 * i) * r, 0.7)
        sacs(p, 1 + 0.10 * s, (n,))
    rot(p, "tail", -12 * k, 15 * math.sin(a - 1.1) * r)
    rot(p, "tail_end", -12 * k, 21 * math.sin(a - 1.6) * r)
    return p


def grazer():
    m = Hung(bg.M, "idle")
    lay = lambda length, fn: lambda: m.moment(length, fn)
    return {"sail_display": lay(3.6, sail_display), "guard_ruffle": lay(3.3, guard_ruffle), "bow_gust": lay(3.6, bow_gust), "gape_taste": lay(3.3, gape_taste),
            "loop_play": lambda: loop_play(m), "roll_wonder": lambda: roll_wonder(m), "bank_sail": lay(2.6, bank_sail),
            "duck_notice": lay(2.8, duck_notice), "huff_ruffle": lay(2.4, huff_ruffle), "hand_glad": lay(3.8, hand_glad)}


# ================================================================ the Void Drifter: long, flat, and mostly under
class Swum(Hung):
    def turn(self, p, x=0.0, y=0.0, z=0.0, at=(0.0, 4.0, 0.0)):
        """Turned about a point of its own body instead of the root on its belly line."""
        c = np.array([*at, 1.0])
        q = self.rig.local("root", (x, y, z)) @ c - c
        rot(p, "root", x, y, z)
        pos(p, "root", float(q[0]), float(-q[1]), float(-q[2]))
        return p


def ripple(p, t, a, k=1.0, every=0.8, up=0.0):
    for i in range(4):
        vd.fins(p, i, up + a * math.sin(TAU * t / every - 0.9 * i) * k, 0, up + a * math.sin(TAU * t / every - 0.9 * i - 1.3) * k)


def strands(p, lift=lambda k: 0.0, yaw=lambda k: 0.0, end=1.4):
    for k, (a, b) in enumerate(vd.FILS):
        rot(p, a, lift(k), yaw(k))
        rot(p, b, lift(k) * end, yaw(k) * end)


FLOP = 2.45


def flank_notice(m, sg=1):
    """It lies over on its side to get an eye out of the tears and on you, the fins of the upper flank standing up one after
    another like a row of blades; looks its fill; and lets itself go flat again. For one on its right; sg -1: on its left."""
    def f(t):
        p = {}
        k = arrive(t, 0.22, 0.85, 0.06, 1.2, 4.0) * (1 - sst(FLOP - 0.28, FLOP, t))
        w = window(t, 0.0, 0.2, 0.24, 0.5)
        hit = settle(t, FLOP, 1.0, 1.8, 3.8) * (1 - sst(2.95, 3.3, t))
        look = held(t, 1.0, 1.25, 1.75, 2.05)
        m.turn(p, -5 * k + 4 * hit, 0, sg * (-15 * w + 80 * k - 9 * hit))
        pos(p, "root", 0, 2.6 * k - 1.8 * hit, 0)
        rot(p, "head", -9 * k, sg * (-12 * k - 17 * look), 0)
        rot(p, "jaw", 14 * look + 16 * window(t, FLOP, FLOP + 0.1, FLOP + 0.15, FLOP + 0.4))
        vd.spine(p, lambda i: -6 * settle(t, FLOP + 0.04 * i, 1.0, 1.8, 3.8) * (1 - sst(2.95, 3.3, t)), lambda i: sg * (6 * k + 3 * math.sin(TAU * t / 1.2 - 0.7 * i) * k))
        for i in range(4):
            u = held(t, 0.75 + 0.11 * i, 0.98 + 0.11 * i, 1.95 + 0.06 * i, 2.2 + 0.06 * i, 0.2)
            slap = 26 * settle(t, FLOP + 0.03 * i, 1.0, 1.9, 3.8) * (1 - sst(2.95, 3.3, t))
            under, over = (-30 * k + slap, 10 * k), (38 * u + 7 * math.sin(TAU * t / 0.7 - 0.9 * i) * u + slap, 0)
            vd.fins(p, i, *(under + over if sg > 0 else over + under))
        strands(p, lambda j: 6 * k - 22 * settle(t, FLOP + 0.15, 1.0, 1.8, 3.6) * (1 - sst(2.95, 3.3, t)), lambda j: 10 * math.sin(TAU * t / 1.2 - 3.4 - 0.4 * j) * k)
        return p
    return m.moment(3.3, f, fps=36)


SLAPS = (1.62, 2.22)  # fluke_greet: the tail on the tears


def fluke_greet(m):
    """Bowed to, it sounds: the head goes under, and the tail comes up behind it out of the tears with all its strands
    streaming off it, stands there, and comes down flat, twice."""
    def f(t):
        p = {}
        k = arrive(t, 0.12, 0.8, 0.05, 1.2, 4.0) * (1 - sst(2.45, 3.1, t))
        nose = window(t, 0.0, 0.14, 0.18, 0.36)
        dn = window(t, SLAPS[0] - 0.16, SLAPS[0], SLAPS[0] + 0.06, SLAPS[0] + 0.32) + window(t, SLAPS[1] - 0.16, SLAPS[1], SLAPS[1] + 0.1, SLAPS[1] + 0.5)
        cock = window(t, SLAPS[0] - 0.4, SLAPS[0] - 0.2, SLAPS[0] - 0.18, SLAPS[0] - 0.05) + window(t, SLAPS[1] - 0.3, SLAPS[1] - 0.2, SLAPS[1] - 0.18, SLAPS[1] - 0.05)
        m.turn(p, -9 * nose + 40 * k - 15 * dn, 0, 5 * math.sin(TAU * t / 1.4) * k, at=(0, 4, -6))
        pos(p, "root", 0, 1.0 * nose - 1.0 * k, -2 * k)
        rot(p, "head", -13 * nose + 17 * k)
        lift = lambda i: ((3, 8, 13, 19)[i - 1] * k + (1, 4, 8, 13)[i - 1] * cock - (4, 13, 21, 30)[i - 1] * dn)
        vd.spine(p, lift, lambda i: 4 * math.sin(TAU * t / 1.1 - 0.6 * i) * k)
        ripple(p, t, 10, k, 0.9, 18 * k)
        for i in range(4):
            vd.fins(p, i, -30 * dn * (i / 3), 0)
        strands(p, lambda j: -34 * k * (1 - dn) - 22 * cock + 44 * window(t, SLAPS[0] - 0.02, SLAPS[0] + 0.12, SLAPS[0] + 0.16, SLAPS[0] + 0.4) + 44 * window(t, SLAPS[1] - 0.02, SLAPS[1] + 0.12, SLAPS[1] + 0.2, SLAPS[1] + 0.6),
                lambda j: (9, 0, -9)[j] * k + 9 * math.sin(TAU * t / 0.7 - 0.5 * j) * k, 0.8)
        return p
    return m.moment(3.2, f, fps=36)


def spyhop_peek(m):
    """Stared at, it stares: it stands up out of the tears to half its length, and hangs there on its fins, jaw coming slowly
    open, turning that blunt head from one side to the other; then goes straight down where it was."""
    def f(t):
        p = {}
        dip = window(t, 0.0, 0.25, 0.3, 0.55)
        k = arrive(t, 0.3, 1.0, 0.06, 1.0, 3.5) * (1 - sst(2.75, 3.4, t))
        s = lambda d: -held(t - d, 1.05, 1.35, 1.7, 2.0) + held(t - d, 1.8, 2.15, 2.5, 2.8)
        m.turn(p, 9 * dip - 68 * k, 0, 0, at=(0, 4, 2))
        pos(p, "root", 0, -3.5 * dip + 13 * k + 0.8 * math.sin(TAU * t / 0.8) * k - 2.5 * window(t, 3.25, 3.45, 3.5, 3.8), 2 * k)
        rot(p, "body_1", 9 * k, 0, 9 * s(0.1))
        rot(p, "head", 6 * dip + 34 * k, 0, 0)
        rot(p, "head", 0, 27 * s(0), 9 * s(0.05))
        rot(p, "jaw", 34 * sst(1.0, 2.2, t) * (1 - sst(2.6, 2.85, t)))
        vd.spine(p, lambda i: (6, 9, 11, 12)[i - 1] * k, lambda i: 5 * math.sin(TAU * t / 0.9 - 0.8 * i) * k)
        for i in range(4):
            q = math.sin(TAU * t / 0.55 - 0.7 * i) * k
            q2 = math.sin(TAU * t / 0.55 - 0.7 * i - 1.4) * k
            vd.fins(p, i, 20 * k + 16 * q, -8 * k, 20 * k + 16 * q2, -8 * k)
        strands(p, lambda j: 12 * k, lambda j: 12 * math.sin(TAU * t / 0.9 - 4.4 - 0.5 * j) * k)
        return p
    return m.moment(3.8, f, fps=30)


CLAPS = (0.62, 1.12, 1.55)


def gape_beg(m):
    """Chorus fruit: up comes the front of it, and the jaw drops as far as it was ever meant to and farther, and shuts on
    nothing with a clack; and again, nearer; and again, while the tail can't lie still."""
    def f(t):
        p = {}
        k = arrive(t, 0.05, 0.42, 0.08) * (1 - sst(2.1, 2.7, t))
        o = sum(window(t, c - 0.32, c - 0.08, c - 0.03, c + 0.05) for c in CLAPS)
        c = sum(settle(t, c, 1.0, 3.0, 9.0) for c in CLAPS)
        m.turn(p, -25 * k + 4 * c, 0, 6 * math.sin(TAU * t / 0.5) * k, at=(0, 4, 8))
        pos(p, "root", 0, 1.5 * k, -2.5 * o - 1.0 * k)
        rot(p, "head", -4 * k - 15 * o + 15 * c, 0, 9 * math.sin(TAU * t / 1.05) * k)
        rot(p, "jaw", 48 * o - 5 * c)
        vd.spine(p, lambda i: 5 * k, lambda i: (4, 8, 12, 17)[i - 1] * math.sin(TAU * t / 0.5 - 0.6 * i) * k)
        ripple(p, t, 13, k, 0.5, 16 * k)
        strands(p, lambda j: 4 * k, lambda j: 18 * math.sin(TAU * t / 0.5 - 3.9 - 0.3 * j) * k)
        return p
    return m.moment(2.7, f, fps=40)


GATHER = 1.35  # then it leaps (tick 26)


def gather_play(m):
    """You jump, and there is only one answer to that: it lets itself sink, drawn up like a bow, fins shut, shaking with it."""
    def f(t):
        p = {}
        k = sst(0.05, 0.75, t) * (1 - sst(GATHER - 0.12, GATHER + 0.06, t))
        go = window(t, GATHER - 0.08, GATHER + 0.08, GATHER + 0.15, 1.8)
        sh = shiver(t, 0.6, 1.35, 9)
        m.turn(p, 10 * k - 30 * go, 0, 1.0 * sh)
        pos(p, "root", 0.3 * sh, -5 * k + 4 * go, 5 * k - 4 * go)
        rot(p, "body_1", 0, -15 * k)
        rot(p, "head", -13 * k - 8 * go, 18 * k + 1.0 * sh)
        vd.spine(p, lambda i: 3 * k, lambda i: (24, -16, -28, -30)[i - 1] * k)
        for i in range(4):
            vd.fins(p, i, -42 * k + 36 * go, 26 * k, -46 * k + 34 * go, 26 * k)
        rot(p, "jaw", 24 * go)
        strands(p, lambda j: 6 * k, lambda j: -20 * k + 2 * sh)
        return p
    return m.moment(1.8, f, fps=40)


def race_sail(m):
    """Somebody goes over on wings: it lays its fins back and drives, its whole length lashing, rolled over a little to keep
    them in its eye."""
    def f(t):
        p = {}
        k = sst(0.15, 0.6, t) * (1 - sst(2.1, 2.7, t))
        w = window(t, 0.0, 0.18, 0.22, 0.45)
        ph = lambda d: math.sin(TAU * (t - d) / 0.52)
        m.turn(p, 7 * w - 8 * k + 4 * ph(0.1) * k, 0, 24 * k + 8 * ph(0.05) * k)
        pos(p, "root", 0, 1.5 * k + 0.8 * ph(0.2) * k, 5 * w - 5 * k)
        rot(p, "head", -14 * k, -9 * ph(0) * k - 14 * k, 0)
        rot(p, "body_1", 0, 9 * ph(0.02) * k)
        vd.spine(p, lambda i: 2 * k, lambda i: (12, 17, 22, 27)[i - 1] * ph(0.085 * i) * k)
        for i in range(4):
            b = math.sin(TAU * t / 0.52 - 0.5 * i) * k
            vd.fins(p, i, 20 * b - 8 * k, 34 * k, 20 * math.sin(TAU * t / 0.52 - 0.5 * i - 0.7) * k - 8 * k, 34 * k)
        strands(p, lambda j: 0, lambda j: 26 * ph(0.46 + 0.03 * j) * k)
        rot(p, "jaw", 12 * k)
        return p
    return m.moment(2.7, f, fps=40)


def drifter():
    m = Swum(vd.M, "drift")
    return {n: (lambda fn: lambda: fn(m))(fn) for n, fn in {"flank_notice": flank_notice, "flank_left_notice": lambda m: flank_notice(m, -1), "fluke_greet": fluke_greet, "spyhop_peek": spyhop_peek, "gape_beg": gape_beg,
                                                         "gather_play": gather_play, "race_sail": race_sail}.items()}


# ================================================================ those the calf goes after
def cube():
    from tear_cube_moods import body, drips, lean, spread
    m = Moments("tear_cube", "idle")

    def dodge_perk(t):
        """It has seen the tail go up behind the calf: flat to the ground, trembling, gone (the hop is the game's), and it lands
        too tall, looking back over itself."""
        p = {}
        low = sst(0.0, 0.14, t) * (1 - sst(0.24, 0.32, t))
        up = window(t, 0.27, 0.36, 0.5, 0.72)
        w = settle(t, 0.74, 1.0, 2.6, 3.6) * (1 - sst(1.3, 1.6, t))
        body(p, -0.40 * low + 0.38 * up + 0.30 * w - 0.10 * low * math.sin(TAU * t / 0.07), 0.9 * up, 0, 1.2 * low)
        scl(p, "core", *[1 + 0.3 * up + 0.2 * max(0, w)] * 3)
        spread(p, 0.6 * up, 0.5 * up)
        lean(p, 12 * w)
        drips(p, 1 + 0.4 * low, 1 - 0.6 * low + 1.2 * up)
        return p

    def loom_display(t):
        """Enough: it swells up to twice what it is, leans out over the calf, core at the very top and wide, quakes there, and
        slops back."""
        p = {}
        d = window(t, 0.0, 0.16, 0.2, 0.36)
        k = arrive(t, 0.2, 0.5, 0.14, 2.2, 4.5) * (1 - sst(1.2, 1.45, t))
        w = settle(t, 1.42, 1.0, 2.4, 4.5) * (1 - sst(1.75, 2.0, t))
        q = shiver(t, 0.5, 1.25, 7)
        body(p, -0.26 * d + 0.62 * k + 0.05 * q - 0.24 * w, 1.6 * k, 0, -0.8 * k)
        scl(p, "shell", 1 + 0.36 * k, 1, 1 + 0.36 * k)
        lean(p, 11 * k)
        scl(p, "core", *[1 + 0.5 * k] * 3)
        spread(p, 0.9 * k, 0.6 * k)
        drips(p, 1, 1 + 0.8 * k)
        return p
    return {"dodge_perk": lambda: m.once(1.6, dodge_perk, fps=40), "loom_display": lambda: m.once(2.0, loom_display, fps=40)}


def mole():
    m = Moments("shardmole", "idle", legs=[[("hind_" + s, (0, 2)), ("foot_" + s, (0,))] for s in ("l", "r")])

    def behind_peek(t):
        """Up again behind the calf's back: it stands up on its hind feet to see it dig, spades hanging, nose going; leans to one
        side for a better view; and drops, with a rattle."""
        p = {}
        d = window(t, 0.0, 0.12, 0.15, 0.3)
        k = arrive(t, 0.16, 0.45, 0.12, 2.0, 5.0) * (1 - sst(1.65, 1.9, t))
        s = held(t, 0.7, 0.92, 1.2, 1.45)
        hit = settle(t, 1.88, 1.0, 3.0, 6.0) * (1 - sst(2.1, 2.3, t))
        rot(p, "body", 5 * d - 47 * k + 5 * hit, 0, 13 * s)
        pos(p, "body", 1.0 * s, -0.7 * d + 2.6 * k - 0.7 * hit, 1.6 * k)
        rot(p, "head", 30 * k + 8 * hit, 24 * s - 12 * window(t, 0.45, 0.55, 0.6, 0.75), 12 * s)
        n = math.sin(TAU * 6 * t) * window(t, 0.45, 0.6, 1.4, 1.6)
        rot(p, "snout", 7 * n - 6 * k)
        rot(p, "whisker_l", 0, 9 * n)
        rot(p, "whisker_r", 0, -9 * n)
        for side, sg, lag in (("l", 1, 0.0), ("r", -1, 0.06)):
            q = arrive(t - lag, 0.18, 0.5, 0.15) * (1 - sst(1.65, 1.86, t))
            rot(p, "arm_" + side, 34 * q + 5 * n, 0, 0)
            rot(p, "claw_" + side, 26 * q)
            rot(p, "ear_" + side, -20 * k)
        rot(p, "tail", 30 * k + 14 * hit)
        rot(p, "tail_tip", 16 * k + 18 * settle(t, 1.94, 1.0, 3.0, 6.0) * (1 - sst(2.1, 2.3, t)))
        for i in range(7):
            c = settle(t, 1.88 + 0.02 * i, 1.0, 5.0, 7.0) * (1 - sst(2.1, 2.3, t)) + 0.3 * settle(t, 0.42 + 0.02 * i, 1.0, 5.0, 7.0)
            rot(p, "crystal_%d" % i, 9 * c, 0, (-9 if i % 2 else 9) * c)
        return p
    return {"behind_peek": lambda: m.once(2.3, behind_peek, fps=40)}


def main():
    args = sys.argv[1:]
    makers = {"vaulter": vaulter, "breath_grazer": grazer, "void_drifter": drifter, "tear_cube": cube, "shardmole": mole}
    names = [a for a in args if a not in makers]
    for model in [a for a in args if a in makers] or list(makers):
        clips = {n: fn() for n, fn in makers[model]().items() if not names or n in names}
        if clips:
            write(model, clips)


if __name__ == "__main__":
    main()
