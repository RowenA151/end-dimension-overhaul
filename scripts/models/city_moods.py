#!/usr/bin/env python3
"""The small moments of those the dragons keep (Yoked, Wick, Stilled; docs/12), and more to do while they stand: over the
first pose of the idle they are in, held or free, with their feet where they stand (moments.Moments).

Held:  perk (somebody comes: what each does that was never meant to look up), cringe (a dragon over them), greet (to another
       in irons, small enough that nobody else would see it), and idles.
Free:  free_perk, free_look_up, free_greet, glad (its friend comes home; not the Stilled, that has none; kneel_glad and rest_glad when it was told
       to wait where it is), and idles.
Also the short actions that go over a pose (hurt, bow, stow, tip), over the pose it is in: a bone an action names takes the
action's angle whole, so one written from the rest pose pulls a stooped creature straight for its length.

When they are shown: alive/FolkCompany.java.
Run after yoked_anims.py, wick_anims.py, stilled_anims.py:  python3 scripts/models/city_moods.py [yoked|wick|stilled ...]
"""
import math
import sys

import stilled_anims
import wick_anims
import yoked_anims
from animlib import write
from moments import Moments, arc, snap
from posekit import TAU, clip, merge, pos, rot, scl, settle, sst, window

SIDES = (("left", 1), ("right", -1))


def two_legs():
    return [[("thigh_" + s, (0, 2)), ("shin_" + s, (0,)), ("foot_" + s, (0, 1, 2))] for s, _ in SIDES]


def four_legs():
    return two_legs() + [[("upper_arm_" + s, (0, 2)), ("forearm_" + s, (0,)), ("hand_" + s, (0, 1, 2))] for s, _ in SIDES]


def get(p, bone, i=0):
    return p.get(bone, {}).get("rotation", [0, 0, 0])[i]


def over(pose, fn, length, fps):
    """The action fn(t) over `pose`, of which it takes only the bones it moves itself: the rest go on with what they do."""
    own = {(b, ch) for i in range(9) for b, chans in fn(length * i / 8).items() for ch in chans}
    under = {}
    for b, ch in own:
        if ch in pose.get(b, {}):
            under.setdefault(b, {})[ch] = list(pose[b][ch])
    return clip(length, lambda t: merge(under, fn(t)), loop=False, fps=fps)


def held(t, a, b, c, d):
    """0 -> 1 over a..b, held, back over c..d, soft at all four."""
    return sst(a, b, t) * (1 - sst(c, d, t))


# ================================================================ the Yoked: every move goes through all of its weight
def hang(p, t=0.0, at=None, swing=0.0):
    """Its baskets and its leash hang plumb under whatever it does (a pose of deltas), `swing` degrees set going at `at`."""
    pitch = sum(get(p, b) for b in ("pelvis", "chest", "yoke"))
    roll = sum(get(p, b, 2) for b in ("pelvis", "chest", "yoke"))
    w = settle(t, at, swing, 1.0, 1.3) if at is not None else 0.0
    for s, sg in SIDES:
        rot(p, "basket_" + s, -pitch + w * (1 if sg > 0 else 0.8), 0, -roll + 0.3 * sg * w)
    rot(p, "leash_1", -(pitch + get(p, "neck") + get(p, "head")) + 0.8 * w)
    rot(p, "leash_2", 0.6 * w)
    return p


def shut(p, k):
    return yoked_anims.shut(p, k)


def yoked_perk(t):
    """Somebody: it has stopped chewing over its years. The ears it doesn't have go up; the head comes a hand's breadth
    from under the yoke and no further, and hangs there, listening, then sinks."""
    p = {}
    k = snap(t, 0.05, 0.16, 0.1) * (1 - sst(1.5, 2.1, t))
    rot(p, "chest", -3.0 * k)
    pos(p, "pelvis", 0, 0.5 * k, 0)
    rot(p, "neck", -13 * k, 6 * k)
    rot(p, "head", -9 * k, 9 * k - 16 * held(t, 0.7, 1.0, 1.4, 1.9), 7 * k)
    rot(p, "jaw", 5 * window(t, 0.1, 0.25, 0.5, 0.8))
    shut(p, window(t, 1.05, 1.13, 1.16, 1.3))
    pos(p, "load", 0, 0.6 * arc(t, 0.05, 0.4), 0)
    return hang(p, t, 0.15, 7)


def yoked_cringe(t):
    """Its dragon goes over. It lets itself down under its load by a third of its height and shuts its eyes, and stays
    down until long after the wind of it has gone."""
    p = {}
    k = held(t, 0.05, 0.5, 2.6, 3.8)
    sh = math.sin(TAU * 7 * t) * window(t, 0.4, 0.8, 2.0, 2.8)
    pos(p, "pelvis", 0, -5.0 * k, 1.2 * k)
    rot(p, "pelvis", -3 * k)
    rot(p, "chest", 9 * k, 0, 0.6 * sh)
    rot(p, "neck", 10 * k)
    rot(p, "head", 26 * k, 0, 1.0 * sh)
    shut(p, held(t, 0.1, 0.35, 2.4, 2.9))
    pos(p, "load", 0, 0.8 * settle(t, 0.45, 1.0, 2.2, 3.0), 0)
    hang(p, t, 0.4, 9)
    rot(p, "leash_1", 62 * k)                      # what is left of its leash lies on the ground
    return p


def yoked_greet(t):
    """To another in irons: it lifts the near forefoot against its chain, and sets it down. The other hears the chain."""
    p = {}
    k = held(t, 0.1, 0.5, 0.85, 1.05)
    rot(p, "neck", -6 * k, 13 * held(t, 0.1, 0.5, 1.5, 2.1))
    rot(p, "head", -4 * k, 12 * held(t, 0.15, 0.6, 1.5, 2.1), 6 * held(t, 0.15, 0.6, 1.5, 2.1))
    pos(p, "pelvis", -1.0 * k, 0, 0)
    rot(p, "chest", 0, 0, 2.5 * k)
    down = settle(t, 1.05, 1.0, 2.0, 4.0)
    rot(p, "chest", 2.0 * down)
    shut(p, window(t, 1.2, 1.35, 1.6, 1.85))
    return hang(p, t, 1.05, 8)


def yoked_greet_foot(p, t):
    """The foot itself, once the legs are planted."""
    k = held(t, 0.1, 0.5, 0.85, 1.05)
    rot(p, "upper_arm_left", 9 * k)
    rot(p, "forearm_left", -34 * k)
    rot(p, "hand_left", 38 * k)
    return p


def yoked_strain(t):
    """It leans into its irons, as it does every day, once: they hold, as they do every day. It stands easy again."""
    p = {}
    k = held(t, 0.3, 1.2, 2.5, 3.1)
    tug = 0.12 * math.sin(TAU * 5.5 * t) * window(t, 1.1, 1.5, 2.3, 2.6)
    k2 = k * (1 + tug)
    pos(p, "pelvis", 0, -1.6 * k2, -3.4 * k2)
    rot(p, "pelvis", 2 * k2)
    rot(p, "chest", 5 * k2)
    rot(p, "neck", -7 * k2)
    rot(p, "head", 14 * k2, 0, 5 * tug * 8 * k)
    rot(p, "jaw", 8 * k)
    shut(p, 0.8 * window(t, 1.0, 1.4, 2.4, 2.8))
    b = settle(t, 3.0, 1.0, 0.9, 1.5)
    pos(p, "pelvis", 0, -0.8 * b, 0.9 * b)
    rot(p, "neck", 7 * b)
    pos(p, "load", 0, 0, 1.2 * k)
    return hang(p, t, 2.7, 13)


def yoked_shift(t):
    """One hip lets go, then after a while the other: how something this heavy rests without lying down."""
    p = {}
    a, b = held(t, 0.3, 1.3, 2.4, 3.0), held(t, 2.7, 3.7, 5.0, 5.8)
    s = a - b
    pos(p, "pelvis", 2.2 * s, -0.9 * (a + b), 0)
    rot(p, "pelvis", 0, 1.5 * s, -5.5 * s)
    rot(p, "chest", 0, -1.5 * s, 4.0 * s)
    rot(p, "neck", 3 * (a + b), -5 * s, 2 * s)
    rot(p, "head", 4 * (a + b), -7 * s, -5 * s)
    shut(p, window(t, 1.2, 1.5, 2.1, 2.5) + window(t, 3.8, 4.1, 4.7, 5.1))
    pos(p, "load", 0, 0.5 * settle(t, 1.2, 1.0, 2.0, 3.0) + 0.5 * settle(t, 3.6, 1.0, 2.0, 3.0), 0)
    return hang(p, t, 2.8, 5)


def yoked_free_perk(t):
    """Head up and round at once, the whole length of its neck in it, one breath held; then it lets it go."""
    p = {}
    k = snap(t, 0.04, 0.14, 0.14) * (1 - sst(1.3, 1.9, t))
    pos(p, "pelvis", 0, 0.9 * k, 0)
    rot(p, "chest", -7 * k)
    rot(p, "neck", -17 * k, 10 * k)
    rot(p, "head", 2 * k, 15 * k - 24 * held(t, 0.6, 0.85, 1.2, 1.7), 4 * k)
    rot(p, "jaw", 9 * window(t, 1.25, 1.4, 1.5, 1.8))
    scl(p, "chest", 1 + 0.012 * k, 1 + 0.02 * k, 1)
    return hang(p, t, 0.12, 10)


def yoked_free_look_up(t):
    """Something over it, and nothing on its neck to stop it: it raises its head as far as it goes, and turns it after what
    passes until it can't see it any more."""
    p = {}
    k = held(t, 0.2, 0.9, 2.9, 3.6)
    way = -1 + 2 * sst(0.9, 2.9, t)
    rot(p, "chest", -9 * k, 0, -2 * way * k)
    pos(p, "pelvis", 0, -0.6 * k, 0.8 * k)
    rot(p, "neck", -24 * k, 16 * way * k)
    rot(p, "head", -20 * k, 13 * way * k, -5 * way * k)
    rot(p, "jaw", 10 * held(t, 0.7, 1.2, 2.6, 3.2))
    shut(p, window(t, 3.0, 3.1, 3.15, 3.3))
    return hang(p, t, 3.3, 8)


def yoked_free_greet(t):
    """It lowers its brow to the other's, holds it there, blows, and swings the great head up again."""
    p = {}
    k = held(t, 0.1, 0.8, 1.6, 2.1)
    up = arc(t, 1.9, 2.8)
    pos(p, "pelvis", 0, -1.8 * k, -1.8 * k)
    rot(p, "chest", 6 * k - 3 * up)
    rot(p, "neck", 9 * k - 11 * up)
    rot(p, "head", 16 * k - 7 * up, 0, 6 * math.sin(TAU * t / 1.0) * held(t, 0.7, 0.9, 1.4, 1.7))
    rot(p, "jaw", 7 * window(t, 1.2, 1.3, 1.5, 1.7) + 9 * up)
    shut(p, held(t, 0.6, 0.85, 1.5, 1.8))
    return hang(p, t, 1.9, 11)


def yoked_glad(t):
    """Its friend is back. Its forefeet leave the ground one after the other, the head goes up and down with them, and all
    it carries rattles; then a shake from neck to tail."""
    p = {}
    trot = window(t, 0.1, 0.35, 1.9, 2.2)
    c = math.sin(TAU * 1.7 * (t - 0.1))
    sh = math.sin(TAU * 3.4 * (t - 2.2)) * window(t, 2.2, 2.4, 2.9, 3.5)
    pos(p, "pelvis", 1.2 * c * trot, (0.7 * abs(c) - 0.8) * trot, 0)
    rot(p, "pelvis", 0, 0, -1.6 * c * trot + 2.5 * sh)
    rot(p, "chest", -5 * trot + 2.0 * abs(c) * trot, 2 * c * trot, 3.4 * c * trot + 4 * sh)
    rot(p, "yoke", 0, 0, 2.5 * c * trot)
    rot(p, "neck", (-12 + 13 * abs(c)) * trot, 5 * c * trot + 9 * sh, 3 * sh)
    rot(p, "head", (-8 + 12 * abs(math.sin(TAU * 1.7 * (t - 0.18)))) * trot, 4 * c * trot + 15 * sh, 12 * sh)
    rot(p, "jaw", 11 * trot)
    shut(p, window(t, 2.2, 2.4, 2.9, 3.2))
    for n in ("load", "sack_1"):
        pos(p, n, 0, 0.9 * abs(math.sin(TAU * 1.7 * (t - 0.2))) * trot, 0)
        rot(p, n, 0, 0, 2.5 * c * trot + 5 * sh)
    rot(p, "sack_2", 0, 0, 7 * sh)
    rot(p, "rag", 9 * trot * abs(c), 0, 9 * sh)
    hang(p)
    for s, sg in SIDES:
        rot(p, "basket_" + s, 10 * math.sin(TAU * 1.7 * (t - 0.3)) * trot + 12 * sh, 0, 4 * sg * abs(c) * trot)
    return p


def yoked_glad_feet(p, t):
    trot = window(t, 0.1, 0.35, 1.9, 2.2)
    c = math.sin(TAU * 1.7 * (t - 0.1))
    for s, sg in SIDES:
        k = max(0.0, -sg * c) * trot      # the side its weight has just left
        rot(p, "upper_arm_" + s, 11 * k)
        rot(p, "forearm_" + s, -48 * k)
        rot(p, "hand_" + s, 46 * k)
    return p


def yoked_kneel_glad(t):
    """The same, when it was told to stay down: it stays down. The head comes right up between the baskets and it beats the
    ground with the end of its chin, twice."""
    p = {}
    k = snap(t, 0.05, 0.2, 0.12) * (1 - sst(2.6, 3.3, t))
    beat = arc(t, 0.7, 1.1) + arc(t, 1.15, 1.6)
    sh = math.sin(TAU * 3.0 * (t - 1.8)) * window(t, 1.8, 2.0, 2.4, 2.9)
    rot(p, "chest", -3 * k, 0, 2.5 * sh)
    rot(p, "neck", -27 * k + 24 * beat, 7 * sh, 3 * sh)
    rot(p, "head", -9 * k + 8 * beat, 11 * sh, 9 * sh)
    rot(p, "jaw", 12 * k * (1 - beat))
    shut(p, window(t, 1.75, 1.95, 2.4, 2.7))
    rot(p, "rag", 0, 0, 9 * sh)
    rot(p, "sack_1", 0, 0, 4 * sh)
    return hang(p, t, 0.1, 5)


def yoked_shake(t):
    """A shake, from the head back: the head is done before the load has begun."""
    p = {}
    def w(t0, amp):
        return amp * math.sin(TAU * 3.6 * (t - t0)) * window(t, t0, t0 + 0.25, t0 + 0.8, t0 + 1.3)
    low = held(t, 0.1, 0.6, 1.9, 2.5)
    pos(p, "pelvis", 0, -1.8 * low, 0)
    rot(p, "neck", 9 * low, w(0.45, 13), w(0.45, 5))
    rot(p, "head", 5 * low, w(0.4, 19), w(0.4, 15))
    rot(p, "chest", 2 * low, 0, w(0.65, 6))
    rot(p, "pelvis", 0, 0, w(0.85, 5))
    rot(p, "rag", 0, 0, w(1.0, 16))
    for i, n in enumerate(("load", "load_2", "sack_1", "sack_2")):
        rot(p, n, 0, 0, w(0.8 + 0.06 * (i % 2), 5))
    rot(p, "jaw", 7 * window(t, 0.4, 0.6, 1.2, 1.6))
    shut(p, held(t, 0.35, 0.5, 1.5, 1.8))
    hang(p)
    for s, sg in SIDES:
        rot(p, "basket_" + s, w(0.8, 16), 0, 0.3 * sg * w(0.75, 16))
    return p


def yoked_stretch(t):
    """What the irons never let it: forefeet where they are, it leans back off them until its chest is almost at the ground,
    yawns, and comes up through every joint."""
    p = {}
    k = held(t, 0.3, 1.5, 2.6, 3.7)
    y = held(t, 1.2, 1.8, 2.5, 3.0)
    pos(p, "pelvis", 0, -1.6 * k, 5.6 * k)
    rot(p, "pelvis", 6 * k)
    rot(p, "chest", 13 * k)
    rot(p, "neck", -24 * k - 6 * y)
    rot(p, "head", -9 * k - 8 * y, 0, 7 * y)
    rot(p, "jaw", 33 * y)
    shut(p, held(t, 1.1, 1.5, 2.7, 3.2))
    b = settle(t, 3.6, 1.0, 0.9, 1.4)
    rot(p, "neck", -5 * b)
    return hang(p, t, 3.0, 10)


def yoked_heed(t):
    """It looks round at one basket, then the other: is all of it there? It counts what it is given to carry."""
    p = {}
    a, b = held(t, 0.3, 1.0, 1.8, 2.4), held(t, 2.2, 2.9, 3.7, 4.4)
    s = a - b
    rot(p, "chest", 1.5 * (a + b), 0, 3 * s)
    rot(p, "neck", 11 * (a + b), -24 * s, 0)
    rot(p, "head", 6 * (a + b), -26 * s, -7 * s)
    pos(p, "pelvis", -1.0 * s, 0, 0)
    nose = window(t, 1.2, 1.35, 1.4, 1.6), window(t, 3.1, 3.25, 3.3, 3.5)
    rot(p, "head", 6 * nose[0] + 6 * nose[1])
    shut(p, window(t, 1.95, 2.05, 2.1, 2.25))
    hang(p)
    rot(p, "basket_left", settle(t, 1.35, 13, 1.1, 1.3), 0, settle(t, 1.35, 7, 1.1, 1.3))
    rot(p, "basket_right", settle(t, 3.25, 13, 1.1, 1.3), 0, -settle(t, 3.25, 7, 1.1, 1.3))
    return p


def yoked():
    k, f = Moments("yoked", "idle", legs=four_legs()), Moments("yoked", "free_idle", legs=four_legs())
    y = yoked_anims
    down = Moments("yoked", "kneel", legs=four_legs())
    half = lambda t: merge(y.hurt(t), weights=[0.5])  # drawn in, it takes less of it
    write("yoked", {
        "perk": k.once(2.2, yoked_perk), "cringe": k.once(4.0, yoked_cringe, fps=24),
        "greet": Lifted(k, yoked_greet_foot).once(2.3, yoked_greet, 28),
        "idle_strain": k.once(4.6, yoked_strain, fps=24), "idle_shift": k.once(6.0, yoked_shift, fps=16),
        "free_perk": f.once(2.0, yoked_free_perk), "free_look_up": f.once(3.8, yoked_free_look_up, fps=24),
        "free_greet": f.once(3.0, yoked_free_greet, fps=24), "glad": Lifted(f, yoked_glad_feet).once(3.6, yoked_glad, 30),
        "kneel_glad": down.once(3.4, yoked_kneel_glad, fps=30),
        "free_shake": f.once(2.8, yoked_shake, fps=36), "free_stretch": f.once(4.6, yoked_stretch, fps=20),
        "free_heed": f.once(4.6, yoked_heed, fps=20),
        "hurt": over(k.start, y.hurt, 0.6, 40), "free_hurt": over(f.start, y.hurt, 0.6, 40), "hunker_hurt": over(y.hunker(0), half, 0.6, 40),
        "stow": over(f.start, y.stow, 1.6, 24), "tip": over(f.start, y.tip, 1.6, 24),
        "kneel_stow": over(down.start, y.stow, 1.6, 24), "kneel_tip": over(down.start, y.tip, 1.6, 24)})


class Lifted:
    """Moments for a clip whose feet do leave the ground: `feet(pose, t)` moves the legs once they are planted under the body."""

    def __init__(self, m, feet):
        self.m, self.feet = m, feet

    def once(self, length, fn, fps):
        m, plant = self.m, self.m.plant
        now = [0.0]

        def moved(t):
            now[0] = t
            return fn(t)
        m.plant = lambda pose, warm: self.feet(plant(pose, warm), now[0])
        try:
            return m.once(length, moved, fps=fps)
        finally:
            del m.plant


# ================================================================ the Wick: quick, light, and everything it does the lamp does too
ARM = ("pelvis", "spine", "chest", "upper_arm_right", "forearm_right", "hand_right")


def lamp(p, up=0.0, swing=0.0, side=0.0):
    """Keeps the pole at the slant it has in its idle whatever the arm does (a pose of deltas), `up` degrees higher, and the
    lamp hanging straight under it but for `swing` and `side`."""
    rot(p, "pole", -sum(get(p, b) for b in ARM) - up)
    rot(p, "lamp_1", up + swing, 0, side)
    rot(p, "lamp_2", 0.7 * swing, 0, 0.7 * side)
    return p


def flame(p, k):
    """Its flame k taller (or, below 0, lower)."""
    scl(p, "flame", 1 + 0.25 * k, 1 + 0.6 * k, 1 + 0.25 * k)
    return p


def lids(p, k):
    for s, _ in SIDES:
        pos(p, "lid_" + s, 0, -1.3 * k, 0)
        scl(p, "lid_" + s, 1, 1 + 1.4 * k, 1)
    return p


def wick_perk(t):
    """Somebody. Both hands go to the front of its cage as if to cover what's in there; then it sees they have only
    stopped to look, and one hand comes away."""
    p = {}
    k = snap(t, 0.03, 0.1, 0.15) * (1 - sst(1.4, 1.9, t))
    c = snap(t, 0.06, 0.12, 0.1) * (1 - sst(0.95, 1.45, t))
    rot(p, "spine", -5 * k, 5 * k)
    rot(p, "chest", -4 * k, 6 * k)
    pos(p, "pelvis", 0, 0.25 * k, 0.8 * k)
    rot(p, "neck", -4 * k)
    rot(p, "head", -4 * k, 9 * k, -11 * k + 17 * held(t, 0.75, 1.0, 1.3, 1.7))
    rot(p, "upper_arm_left", -12 * c, 0, 9 * c)
    rot(p, "forearm_left", -54 * c, 30 * c, 0)
    rot(p, "upper_arm_right", 6 * k)
    flame(p, -0.5 * c)
    return lamp(p, -6 * k, 26 * settle(t, 0.1, 1.0, 1.7, 2.6))


def wick_cringe(t):
    """A dragon over it. It turns its shoulder to the sky and folds down round its light until none of it shows."""
    p = {}
    k = held(t, 0.03, 0.28, 2.5, 3.5)
    sh = math.sin(TAU * 9 * t) * window(t, 0.3, 0.5, 2.2, 2.8)
    pos(p, "pelvis", 0, -3.0 * k, 0.6 * k)
    rot(p, "spine", 14 * k, -9 * k, 0.9 * sh)
    rot(p, "chest", 12 * k, -8 * k)
    rot(p, "neck", 12 * k)
    rot(p, "head", 28 * k, 1.5 * sh, 5 * k)
    rot(p, "upper_arm_left", -20 * k, 0, 16 * k)
    rot(p, "forearm_left", -48 * k, 28 * k)
    rot(p, "upper_arm_right", -4 * k)
    lids(p, held(t, 0.1, 0.25, 2.2, 2.7))
    flame(p, -0.95 * k)
    return lamp(p, -10 * k + 0.6 * sh, 20 * settle(t, 0.25, 1.0, 1.8, 3.0), 2 * sh)


def wick_greet(t):
    """To another in irons: it lets its flame stand up twice. Behind its bars nobody else sees that but them."""
    p = {}
    k = held(t, 0.1, 0.4, 1.6, 2.1)
    two = window(t, 0.45, 0.6, 0.7, 0.85) + window(t, 0.95, 1.1, 1.25, 1.5)
    rot(p, "spine", -4 * k)
    rot(p, "chest", -7 * k)
    rot(p, "head", 5 * k + 5 * two, 0, 8 * k)
    rot(p, "upper_arm_left", 8 * k, 0, -10 * k)   # its hand off the bars
    rot(p, "forearm_left", 14 * k)
    flame(p, 0.75 * two)
    pos(p, "flame_tip", 0, 0.8 * two, 0)
    return lamp(p, 5 * k, 6 * two)


def wick_grip(t):
    """It takes hold of a bar and tries it: not hard. It has tried it before. It lets its hand slide down it."""
    p = {}
    k = held(t, 0.2, 0.8, 2.6, 3.4)
    tug = math.sin(TAU * 1.6 * (t - 0.9)) * window(t, 0.9, 1.1, 2.0, 2.4)
    slide = held(t, 2.1, 2.7, 3.0, 3.6)
    rot(p, "upper_arm_left", -14 * k + 7 * slide, 0, 8 * k)
    rot(p, "forearm_left", -46 * k - 5 * tug + 22 * slide, 26 * k, 0)
    rot(p, "hand_left", -18 * k)
    rot(p, "chest", 2 * tug, 3 * k)
    rot(p, "neck", 10 * k)
    rot(p, "head", 18 * k + 3 * tug, 7 * k, 7 * k)
    rot(p, "door", 0, -2.5 * max(0.0, tug), 0)
    lids(p, window(t, 2.3, 2.5, 2.8, 3.1))
    return lamp(p, -5 * k, 6 * settle(t, 1.0, 1.0, 1.5, 1.6))


def wick_sag(t):
    """The lamp grows heavy: the pole comes down by inches. When it touches the ground nearly, it has it up again in a
    moment, higher than before, and looks about to see who saw."""
    p = {}
    s = (0.5 * sst(0.2, 1.4, t) + 0.5 * sst(1.6, 2.6, t)) * (1 - sst(2.7, 2.9, t))
    j = snap(t, 2.72, 0.16, 0.2) * (1 - sst(4.0, 4.7, t))
    rot(p, "chest", 5 * s - 7 * j)
    rot(p, "neck", 8 * s - 3 * j)
    rot(p, "head", 13 * s - 5 * j, 22 * (window(t, 3.0, 3.2, 3.4, 3.6) - window(t, 3.5, 3.7, 3.95, 4.3)), 5 * s)
    rot(p, "upper_arm_right", 15 * s - 12 * j)
    rot(p, "forearm_right", 22 * s - 8 * j)
    lids(p, 0.9 * sst(1.0, 2.4, t) * (1 - sst(2.68, 2.78, t)))
    flame(p, -0.35 * s + 0.3 * j)
    return lamp(p, -27 * s + 12 * j, 24 * settle(t, 2.85, 1.0, 1.4, 1.6))


def wick_free_perk(t):
    """Up on its toes, lamp out toward it: who's there? Let's see you."""
    p = {}
    k = snap(t, 0.03, 0.12, 0.14) * (1 - sst(1.3, 1.8, t))
    pos(p, "pelvis", 0, 0.3 * k, -0.6 * k)
    rot(p, "spine", 4 * k, 7 * k)
    rot(p, "chest", 1 * k, 8 * k)
    rot(p, "neck", 3 * k)
    rot(p, "head", -4 * k, -6 * k, 15 * k - 24 * held(t, 0.65, 0.85, 1.15, 1.6))
    rot(p, "upper_arm_right", -34 * k)
    rot(p, "forearm_right", 22 * k)
    rot(p, "upper_arm_left", 11 * k, 0, -13 * k)
    rot(p, "hand_left", -16 * k)
    flame(p, 0.3 * k)
    return lamp(p, 12 * k, 26 * settle(t, 0.12, 1.0, 1.7, 2.2))


def wick_free_look_up(t):
    """It holds its light up to what goes over, and turns with it, all the way; when it has gone it keeps the lamp up a
    moment more."""
    p = {}
    k = held(t, 0.15, 0.75, 2.7, 3.4)
    way = -1 + 2 * sst(0.8, 2.4, t)
    head = held(t, 0.1, 0.6, 2.4, 3.0)
    rot(p, "spine", -7 * k, 9 * way * k)
    rot(p, "chest", -10 * k, 11 * way * k)
    rot(p, "neck", -9 * head, 9 * way * head)
    rot(p, "head", -26 * head, 12 * way * head, 7 * way * head)
    rot(p, "upper_arm_right", -78 * k)
    rot(p, "forearm_right", 30 * k)
    rot(p, "upper_arm_left", 9 * k, 0, -9 * k)
    flame(p, 0.25 * k)
    return lamp(p, 26 * k, 14 * settle(t, 0.75, 1.0, 1.3, 1.5) + 12 * settle(t, 3.3, 1.0, 1.3, 1.8))


def wick_free_greet(t):
    """Lamps are for saying it with: up, over in a small round, and down, with a dip of the cap at the end."""
    p = {}
    k = held(t, 0.05, 0.4, 1.5, 2.0)
    a = TAU * 1.35 * (t - 0.4)
    r = window(t, 0.35, 0.6, 1.2, 1.55)
    dip = window(t, 1.35, 1.6, 1.75, 2.15)
    rot(p, "spine", -4 * k + 7 * dip)
    rot(p, "chest", -5 * k + 9 * dip, 4 * k)
    rot(p, "head", -5 * k + 17 * dip, 0, 10 * k)
    rot(p, "upper_arm_right", -48 * k + 9 * r * math.sin(a), 0, 9 * r * math.cos(a) - 5 * r)
    rot(p, "forearm_right", 14 * k)
    rot(p, "upper_arm_left", 7 * k, 0, -11 * k)
    flame(p, 0.4 * k + 0.3 * dip)
    return lamp(p, 18 * k, 15 * r * math.sin(a - 0.9) + 14 * settle(t, 1.9, 1.0, 1.4, 2.0), 15 * r * math.cos(a - 0.9))


def wick_glad(t):
    """You came back. Three small hops with both arms out, the lamp flying, and then it puts its hand on its own cage, where
    the flame is, and stands looking at you."""
    p = {}
    hops = window(t, 0.05, 0.2, 1.35, 1.6)
    u = 2.2 * (t - 0.12)
    up = abs(math.sin(math.pi * u)) if hops > 0 else 0.0
    c = math.cos(math.pi * u)
    k = held(t, 1.5, 2.0, 3.1, 3.8)
    pos(p, "root", 0, 2.6 * up * hops, 0)
    pos(p, "pelvis", 0, -1.0 * (1 - up) * hops, 0)
    rot(p, "spine", (-5 + 6 * (1 - up)) * hops + 3 * k)
    rot(p, "chest", -8 * hops + 2 * k, 0, 5 * c * hops)
    rot(p, "head", -8 * hops + 4 * k, 0, -8 * c * hops + 12 * k)
    rot(p, "upper_arm_left", (-18 - 12 * up) * hops - 32 * k, 0, (-34 - 26 * up) * hops + 11 * k)
    rot(p, "forearm_left", -10 * hops - 80 * k, 32 * k, 0)
    rot(p, "hand_left", -18 * up * hops)
    rot(p, "upper_arm_right", (-34 - 10 * up) * hops, 0, 14 * hops)
    rot(p, "forearm_right", 12 * hops)
    lids(p, 0.7 * window(t, 2.3, 2.5, 2.8, 3.1))
    for r in ("rag_front", "rag_back"):
        rot(p, r, (-16 if r == "rag_front" else 14) * up * hops)
    flame(p, 0.55 * hops + 0.3 * k)
    return lamp(p, 16 * hops, 22 * math.sin(math.pi * 2 * u - 0.9) * hops + 12 * settle(t, 1.6, 1.0, 1.3, 1.6), 9 * c * hops)


def wick_glad_legs(p, t):
    """Its legs fold under it as it leaves the ground."""
    hops = window(t, 0.05, 0.2, 1.35, 1.6)
    up = abs(math.sin(math.pi * 2.2 * (t - 0.12))) * hops
    for s, sg in SIDES:
        rot(p, "thigh_" + s, -9 * up)
        rot(p, "shin_" + s, 20 * up)
        rot(p, "foot_" + s, 9 * up)
    return p


def wick_rest_glad(t):
    """The same, sat where it was told to wait: lamp up, high, and to and fro. Here. I'm here."""
    p = {}
    k = held(t, 0.05, 0.4, 2.2, 2.9)
    s = math.sin(TAU * 1.3 * (t - 0.4)) * window(t, 0.35, 0.6, 1.9, 2.3)
    late = math.sin(TAU * 1.3 * (t - 0.4) - 1.0) * window(t, 0.5, 0.8, 2.1, 2.8)
    rot(p, "spine", -5 * k, 0, 3 * s)
    rot(p, "chest", -8 * k, 0, 5 * s)
    rot(p, "head", -7 * k, 0, -9 * s + 6 * k)
    rot(p, "upper_arm_right", -62 * k, 0, 17 * s)
    rot(p, "forearm_right", 22 * k)
    rot(p, "upper_arm_left", 10 * k, 0, -8 * k)
    flame(p, 0.35 * k)
    return lamp(p, 0, 0, 20 * late)


def wick_polish(t):
    """It takes its pole in both hands, breathes on it, and rubs it down with the heel of one; holds it off, and
    judges."""
    p = {}
    k = held(t, 0.3, 1.0, 3.3, 4.0)
    rub = math.sin(TAU * 2.4 * (t - 1.7)) * window(t, 1.7, 1.9, 2.8, 3.1)
    off = held(t, 3.1, 3.6, 4.3, 4.9)
    rot(p, "chest", 6 * k, -5 * k)
    rot(p, "neck", 9 * k)
    rot(p, "head", 13 * k + 7 * window(t, 1.2, 1.4, 1.55, 1.75), 8 * k, 6 * k - 13 * off)
    rot(p, "upper_arm_right", -14 * k - 26 * off, 0, -7 * k)
    rot(p, "forearm_right", -34 * k + 12 * off, 14 * k, 0)
    rot(p, "upper_arm_left", -58 * k + 5 * rub, 0, 10 * k)
    rot(p, "forearm_left", -50 * k - 9 * rub, 30 * k)
    rot(p, "hand_left", -12 * rub)
    lids(p, 0.5 * window(t, 3.5, 3.7, 4.1, 4.4))
    flame(p, 0.15 * k)
    rot(p, "pole", 0, 12 * k - 12 * off, 0)
    return lamp(p, 6 * k + 14 * off, 4 * rub, 6 * rub)


def wick_sway(t):
    """With nobody to hurry for: it lets the lamp swing, and watches its own light go to and fro over the ground; its feet
    don't move but its knees do."""
    p = {}
    k = held(t, 0.2, 0.9, 3.7, 4.6)
    s = math.sin(TAU * t / 1.55)
    late = math.sin(TAU * t / 1.55 - 0.9)
    pos(p, "pelvis", 1.1 * s * k, -0.5 * k * (1 - abs(s)), 0)
    rot(p, "spine", 0, 5 * s * k, 3 * s * k)
    rot(p, "chest", 2 * k, 6 * s * k, -5 * s * k)
    rot(p, "neck", 6 * k)
    rot(p, "head", 9 * k, 15 * late * k, 8 * late * k)
    rot(p, "upper_arm_right", -12 * k, 0, 6 * s * k)
    rot(p, "upper_arm_left", 0, 0, -9 * k - 6 * s * k)
    flame(p, 0.12 * k * (1 + s))
    return lamp(p, 0, 5 * late * k, 24 * late * k)


def wick():
    k, f = Moments("wick", "idle", legs=two_legs()), Moments("wick", "free_idle", legs=two_legs())
    w = wick_anims
    write("wick", {
        "perk": k.once(2.0, wick_perk), "cringe": k.once(3.7, wick_cringe, fps=36), "greet": k.once(2.2, wick_greet),
        "idle_grip": k.once(3.8, wick_grip, fps=24), "idle_sag": k.once(4.9, wick_sag, fps=24),
        "free_perk": f.once(1.9, wick_free_perk), "free_look_up": f.once(3.9, wick_free_look_up, fps=24),
        "free_greet": f.once(2.4, wick_free_greet), "glad": Lifted(f, wick_glad_legs).once(4.0, wick_glad, 32),
        "rest_glad": Moments("wick", "rest").once(3.0, wick_rest_glad),
        "free_polish": f.once(5.1, wick_polish, fps=24), "free_sway": f.once(4.8, wick_sway, fps=20),
        "hurt": over(k.start, w.hurt, 0.5, 40), "free_hurt": over(f.start, w.hurt, 0.5, 40),
        "cower_hurt": over(w.cower(0), w.hurt, 0.5, 40), "warn_hurt": over(w.warn(0), w.hurt, 0.5, 40),
        "bow": over(f.start, w.bow, 1.2, 24)})


# ================================================================ the Stilled: slow, and then all at once, and slow again
def chain(p, t, at, amp):
    """The chain between its wrists takes up what it did, late."""
    rot(p, "chain_1", settle(t, at, amp, 2.4, 3.0))
    rot(p, "chain_2", settle(t, at + 0.06, 1.3 * amp, 2.4, 2.6))
    return p


def stilled_perk(t):
    """Somebody. It stops, breath and all; only the head comes round, chin down, and it looks from under its brow. Then the
    breath it held goes out of it."""
    p = {}
    k = held(t, 0.05, 0.28, 1.5, 2.2)
    out = window(t, 1.35, 1.6, 1.8, 2.3)
    rot(p, "torso", -2 * k)
    rot(p, "chest", -4 * k + 6 * out, 4 * k)
    rot(p, "neck", -3 * k, 9 * k)
    rot(p, "head", 2 * k + 5 * out, 17 * k, -7 * k)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 6 * k, 0, -4 * sg * k)
        rot(p, "hand_" + s, -14 * k)
    return chain(p, t, 0.12, 14)


def stilled_cringe(t):
    """Its dragon goes over: down on its bent knees, back flat under the hod, both forearms over its head."""
    p = {}
    k = held(t, 0.05, 0.42, 2.7, 3.9)
    a = held(t, 0.05, 0.36, 2.3, 3.2)
    sh = math.sin(TAU * 7 * t) * window(t, 0.4, 0.7, 2.0, 2.7)
    pos(p, "pelvis", 0, -3.2 * k, 1.0 * k)
    rot(p, "torso", 14 * k, 0, 0.6 * sh)
    rot(p, "chest", 14 * k)
    rot(p, "neck", 6 * k)
    rot(p, "head", 26 * k, 1.2 * sh, 0)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -122 * a, 0, -9 * sg * a)
        rot(p, "forearm_" + s, -122 * a, 0, -10 * sg * a)
        rot(p, "hand_" + s, -26 * a)
    rot(p, "rag_front", -12 * k)
    pos(p, "hod", 0, 1.0 * settle(t, 0.4, 1.0, 3.0, 4.0), 0)
    return chain(p, t, 0.35, 22)


def stilled_greet(t):
    """To another in irons: its wrists part until the chain between them is straight, and knocks, once. Its head doesn't
    come up; its eyes do."""
    p = {}
    k = held(t, 0.15, 0.6, 1.2, 1.8)
    knock = snap(t, 0.62, 0.05, 0.3) * (1 - sst(0.8, 1.1, t))
    rot(p, "chest", 2 * k, 0, 0)
    rot(p, "neck", 0, 8 * k)
    rot(p, "head", -7 * k - 4 * knock, 13 * k, 4 * k)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -20 * k, 0, (-9 * k - 5 * knock) * sg)
        rot(p, "forearm_" + s, -34 * k, 0, -5 * knock * sg)
        rot(p, "hand_" + s, 14 * k)
    rot(p, "chain_1", 14 * k)
    return chain(p, t, 0.65, 26)


def stilled_wrists(t):
    """It looks at the irons on its wrists, first the one, then the other, and turns each a little where it rubs."""
    p = {}
    a, b = held(t, 0.3, 1.1, 2.4, 3.0), held(t, 2.7, 3.4, 4.7, 5.4)
    both = min(1.0, a + b)
    ta = math.sin(TAU * 1.1 * (t - 1.2)) * window(t, 1.2, 1.4, 2.1, 2.4)
    tb = math.sin(TAU * 1.1 * (t - 3.5)) * window(t, 3.5, 3.7, 4.4, 4.7)
    for s, sg, near, far, w in (("left", 1, a, b, ta), ("right", -1, b, a, tb)):
        rot(p, "upper_arm_" + s, -30 * near - 22 * far, 0, 12 * sg * near + 20 * sg * far)
        rot(p, "forearm_" + s, -48 * near - 58 * far, 0, 12 * sg * near + 14 * sg * far)
        rot(p, "hand_" + s, -6 * near, 26 * w, 0)
    rot(p, "chest", 3 * both, 5 * (b - a))
    rot(p, "neck", 5 * both)
    rot(p, "head", 15 * both, 13 * (b - a), 5 * (a - b))
    return chain(p, t, 2.6, 16)


def stilled_lean(t):
    """Its legs would like to stop. It props both hands on its knees and hangs there between them, and gets up again because
    nobody has said it could."""
    p = {}
    k = held(t, 0.3, 1.2, 3.2, 4.0)
    b = math.sin(TAU * t / 1.3) * window(t, 1.1, 1.4, 2.9, 3.3)
    pos(p, "pelvis", 0, -2.6 * k, 1.8 * k)
    rot(p, "torso", 20 * k)
    rot(p, "chest", 11 * k + 3 * b)
    rot(p, "neck", 4 * k)
    rot(p, "head", 9 * k - 2 * b)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -11 * k - 2 * b, 0, -8 * sg * k)
        rot(p, "forearm_" + s, -13 * k, 0, 5 * sg * k)
        rot(p, "hand_" + s, 24 * k)
    pos(p, "hod", 0, 0.5 * b + 1.0 * settle(t, 3.9, 1.0, 2.8, 4.0), 0)
    rot(p, "rag_front", -16 * k)
    return chain(p, t, 3.9, 14)


def stilled_try_blink(t):
    """Another has just blinked. It knows how that goes: the head up, the back straight as far as the hod lets it, arms in,
    everything drawn together, a shiver that grows; now. The chain snaps straight. It stands where it stood, and lets it go
    out of itself from the top down."""
    p = {}
    up = held(t, 0.15, 0.75, 1.0, 1.5)
    draw = sst(0.8, 1.7, t) * (1 - sst(2.3, 2.42, t))
    go = snap(t, 2.3, 0.05, 0.22) * (1 - sst(2.5, 2.8, t))
    slump = held(t, 2.42, 2.95, 3.5, 4.3)
    sh = math.sin(TAU * 8 * t) * draw * sst(1.0, 2.3, t)
    pos(p, "pelvis", 0, 0.5 * up - 1.6 * draw + 2.1 * go - 1.7 * slump, 0.4 * draw)
    rot(p, "torso", -5 * up + 7 * draw - 9 * go + 9 * slump, 0, 0.8 * sh)
    rot(p, "chest", -6 * up + 12 * draw - 12 * go + 12 * slump, 0, 0.6 * sh)
    rot(p, "neck", -5 * up + 4 * draw - 6 * go + 6 * slump)
    rot(p, "head", -13 * up + 16 * draw - 18 * go + 20 * slump, 1.4 * sh, 0)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -16 * draw + 12 * go + 5 * slump, 0, (8 * draw - 20 * go) * sg)
        rot(p, "forearm_" + s, -62 * draw - 8 * go, 0, 9 * sg * draw)
        rot(p, "hand_" + s, -20 * draw + 10 * slump)
    pos(p, "hod", 0, 1.3 * settle(t, 2.42, 1.0, 2.8, 4.0), 0)
    return chain(p, t, 2.36, 30)


def stilled_free_perk(t):
    """The head up, at its full height, and one hand half raised with the palm out: it doesn't know yet what for."""
    p = {}
    k = snap(t, 0.05, 0.16, 0.1) * (1 - sst(1.3, 1.9, t))
    h = held(t, 0.15, 0.5, 1.2, 1.8)
    pos(p, "pelvis", 0, 0.4 * k, 0.5 * k)
    rot(p, "torso", -5 * k, 4 * k)
    rot(p, "chest", -8 * k, 7 * k)
    rot(p, "neck", -4 * k, 6 * k)
    rot(p, "head", 2 * k, 12 * k, 5 * k)
    rot(p, "upper_arm_right", -34 * h, 0, 7 * h)
    rot(p, "forearm_right", -48 * h)
    rot(p, "hand_right", -30 * h)
    rot(p, "upper_arm_left", 8 * k, 0, -7 * k)
    rot(p, "hand_left", -14 * k)
    return p


def stilled_free_look_up(t):
    """It has thrown an arm over its head before it knows it. Then it takes it down, slowly, and looks: it goes on looking
    until the sky is empty."""
    p = {}
    f = snap(t, 0.04, 0.14, 0.1) * (1 - sst(0.7, 1.3, t))
    k = held(t, 0.9, 1.6, 3.4, 4.2)
    way = -1 + 2 * sst(1.5, 3.3, t)
    pos(p, "pelvis", 0, -1.8 * f, 0.6 * f)
    rot(p, "torso", 9 * f - 6 * k)
    rot(p, "chest", 9 * f - 11 * k, 5 * way * k)
    rot(p, "neck", 4 * f - 9 * k, 6 * way * k)
    rot(p, "head", 13 * f - 25 * k, 12 * way * k, 5 * way * k)
    rot(p, "upper_arm_left", -132 * f, 0, -12 * f)
    rot(p, "forearm_left", -108 * f, 0, -10 * f)
    rot(p, "upper_arm_right", -16 * f + 8 * k, 0, 8 * f + 5 * k)
    rot(p, "jaw", 8 * held(t, 1.6, 2.1, 3.0, 3.6))
    for s, _ in SIDES:
        rot(p, "hand_" + s, -12 * k)
    return p


def stilled_free_greet(t):
    """It lays its great hand flat on its chest, where the collar's plate was, and bends its head to them over it."""
    p = {}
    k = held(t, 0.15, 0.75, 1.9, 2.6)
    bow = held(t, 0.75, 1.15, 1.5, 2.1)
    rot(p, "torso", 5 * bow)
    rot(p, "chest", 7 * bow, -4 * k)
    rot(p, "neck", 5 * bow)
    rot(p, "head", 17 * bow - 3 * k, 0, 5 * k)
    rot(p, "upper_arm_right", -36 * k, 0, -9 * k)
    rot(p, "forearm_right", -84 * k, -22 * k, -26 * k)
    rot(p, "hand_right", -14 * k)
    rot(p, "upper_arm_left", 5 * k, 0, -5 * k)
    return p


def stilled_hands(t):
    """It opens and shuts its hands before it, both at once, and nothing rings. It does it again to be sure."""
    p = {}
    k = held(t, 0.3, 1.2, 3.8, 4.7)
    grip = window(t, 1.5, 1.75, 1.95, 2.2) + window(t, 2.7, 2.95, 3.2, 3.45)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -32 * k, 0, 4 * sg * k)
        rot(p, "forearm_" + s, -54 * k, 0, 6 * sg * k)
        rot(p, "hand_" + s, 12 * k - 46 * grip, 62 * sg * k, 0)
        rot(p, "upper_arm_" + s, 0, 0, -10 * sg * grip)     # apart, as no chain would let them
    rot(p, "chest", 3 * k)
    rot(p, "neck", 5 * k)
    rot(p, "head", 17 * k - 6 * grip, 0, 6 * (held(t, 1.4, 1.8, 2.2, 2.6) - held(t, 2.6, 3.0, 3.4, 3.8)))
    return p


def stilled_stretch(t):
    """Both arms up over its head, further, on straight knees, until something in its back gives; it stands under them a
    moment, and lets them down by its sides."""
    p = {}
    k = held(t, 0.3, 1.4, 2.7, 3.7)
    more = held(t, 1.5, 2.0, 2.4, 2.8)
    give = settle(t, 2.0, 1.0, 3.5, 6.0)
    pos(p, "pelvis", 0, 0.5 * k, -0.6 * k)
    rot(p, "torso", -8 * k - 3 * more)
    rot(p, "chest", -11 * k - 5 * more + 4 * give, 0, 4 * math.sin(TAU * t / 2.4) * k)
    rot(p, "head", -9 * k - 8 * more, 0, 0)
    rot(p, "jaw", 13 * more)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -142 * k - 12 * more, 0, -9 * sg * k)
        rot(p, "forearm_" + s, -22 * k + 18 * more, 0, 0)
        rot(p, "hand_" + s, 16 * more)
    d = settle(t, 3.7, 1.0, 1.5, 3.0)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 9 * d)
    return p


def stilled_far(t):
    """It looks a long way off, first to one side and then to the other, turning its whole back to do it: it can go there."""
    p = {}
    a, b = held(t, 0.3, 1.3, 2.3, 3.0), held(t, 2.7, 3.6, 4.7, 5.5)
    s = a - b
    k = min(1.0, a + b)
    pos(p, "pelvis", 0.9 * s, -0.2 * k, 0)
    rot(p, "torso", -3 * k, 9 * s)
    rot(p, "chest", -5 * k, 13 * s, 2 * s)
    rot(p, "neck", -3 * k, 11 * s)
    rot(p, "head", -5 * k, 21 * s, -4 * s)
    for sd, sg in SIDES:
        rot(p, "upper_arm_" + sd, 9 * s * sg, 0, -4 * sg * k)
    return p


def stilled_heft(t):
    """The block slips in its arms: a knee under it, up, and a better hold."""
    p = {}
    d = window(t, 0.3, 0.8, 0.95, 1.15)
    up = window(t, 0.95, 1.2, 1.35, 2.0)
    pos(p, "pelvis", 0, -2.2 * d + 0.4 * up, 0)
    rot(p, "torso", 6 * d - 6 * up)
    rot(p, "chest", 5 * d - 7 * up)
    rot(p, "head", 9 * d + 2 * up)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 9 * d - 13 * up)
        rot(p, "forearm_" + s, -4 * up)
    pos(p, "load", 0, -1.4 * d + 2.0 * arc(t, 1.0, 1.45), -0.4 * up)
    rot(p, "load", 7 * d - 5 * arc(t, 1.0, 1.45))
    return chain(p, t, 1.2, 14)


def stilled():
    k, f, c = (Moments("stilled", n, legs=two_legs()) for n in ("idle", "free_idle", "idle_load"))
    s = stilled_anims
    write("stilled", {
        "perk": k.once(2.4, stilled_perk), "cringe": k.once(4.1, stilled_cringe, fps=28), "greet": k.once(2.0, stilled_greet),
        "idle_wrists": k.once(5.6, stilled_wrists, fps=20), "idle_lean": k.once(4.8, stilled_lean, fps=20), "idle_heft": c.once(2.3, stilled_heft),
        "try_blink": k.once(4.5, stilled_try_blink, fps=30),
        "free_perk": f.once(2.0, stilled_free_perk), "free_look_up": f.once(4.4, stilled_free_look_up, fps=28),
        "free_greet": f.once(2.8, stilled_free_greet, fps=24),
        "free_hands": f.once(5.0, stilled_hands, fps=20), "free_stretch": f.once(4.7, stilled_stretch, fps=20), "free_far": f.once(5.7, stilled_far, fps=16),
        "hurt": over(k.start, s.hurt, 0.5, 40), "free_hurt": over(f.start, s.hurt, 0.5, 40), "load_hurt": over(c.start, s.hurt, 0.5, 40)})


if __name__ == "__main__":
    for name in sys.argv[1:] or ("yoked", "wick", "stilled"):
        {"yoked": yoked, "wick": wick, "stilled": stilled}[name]()
