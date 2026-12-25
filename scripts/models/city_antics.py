#!/usr/bin/env python3
"""What those of the cities do about a player, and when they meet somebody seldom met (docs/12, alive/antic/CityAntics.java):
the Yoked, the Wick, the Stilled, Shellless Shulkers, Shellwards, the Custodian, and what a Peeled answers it. Each clip lies
over the first pose of the idle it is played from and goes back to it, with its feet on their spots unless it lifts them.

Run after the creatures' own scripts:  python3 scripts/models/city_antics.py [yoked|wick|stilled|shellless|shellward|custodian ...]
"""
import math
import sys

import numpy as np

import clipends
import shellward as sw
from animlib import write
from city_moods import SIDES, chain, flame, four_legs, hang, held, lamp, lids, shut, two_legs
from custodian_anims import HALOS, PLATES, crack
from custodian_moods import jolt
from moments import Moments, arc, snap
from posekit import TAU, clamp, clip, merge, pos, rot, scl, settle, ss, sst, window


def buzz(t, hz, a, b, c, d):
    """A tremble of hz that comes up over a..b and is gone by d."""
    return math.sin(TAU * hz * t) * window(t, a, b, c, d)


class Steps(Moments):
    """Moments for a clip that lifts or moves its feet: `feet(t)` gives {leg: (left, up, back)}, px off the foot's own spot,
    and `turn(pose, t)` may turn a foot once its leg is solved. `hands`: arms whose elbows bend rather than let the hand into the ground."""
    hands = ()
    leash = False  # the Yoked's: what trails of it lies along the ground
    slab = False  # the Custodian's: its arm lifts rather than let the slab into the ground

    def once(self, length, fn, fps=30, feet=None, turn=None, **kw):
        self.now, self.where, self.turn = 0.0, feet, turn

        def f(t):
            self.now = t
            return fn(t)
        return super().once(length, f, fps=fps, **kw)

    def plant(self, pose, warm):
        base = self.feet
        off = self.where(self.now) if self.where else {}
        self.feet = [q + np.array([[-off[i][0]], [off[i][1]], [off[i][2]]]) if i in off else q for i, q in enumerate(base)]
        try:
            pose = super().plant(pose, warm)
        finally:
            self.feet = base
        if self.turn:
            self.turn(pose, self.now)
        for s in self.hands:
            self.lift(pose, "forearm_" + s, "hand_" + s)
        if self.leash:
            self.lift(pose, "leash_1", "leash_2", -85.0)
        if self.slab:
            self.lift(pose, "upper_arm_right", "slab")
        return pose

    def lift(self, pose, joint, end, most=80.0):
        arm = pose.setdefault(joint, {}).setdefault("rotation", [0.0, 0.0, 0.0])
        was = arm[0]
        at = np.array([(-c["origin"][0] - c["size"][0] * i, c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * k, 1)
                       for c in self.rig.bones[end]["cubes"] for i in (0, 1) for j in (0, 1) for k in (0, 1)]).T

        def low(bend):
            arm[0] = was - bend
            return float((self.mats(pose)[end] @ at)[1].min())
        if low(0) < 0:
            a, b = 0.0, most
            for _ in range(9):
                m = (a + b) / 2
                a, b = (m, b) if low(m) < 0 else (a, m)
            low(b)


# ================================================================ the Yoked
HIND_L, HIND_R, FORE_L, FORE_R = range(4)


def irons_haul(t):
    """In irons. It sinks back on its haunches, then throws all it has at you: a stride's worth, and the irons have it. They
    snatch it back; it tries once more, with less; and its head goes down to the ground and stays there a while."""
    p = {}
    back = held(t, 0.0, 0.4, 0.42, 0.56)
    go = sst(0.42, 0.6, t) * (1 - sst(0.68, 0.82, t))
    jerk = snap(t, 0.68, 0.1, 0.25) * (1 - sst(0.95, 1.3, t))
    again = held(t, 1.2, 1.55, 1.95, 2.25)
    low = held(t, 2.1, 2.7, 3.2, 3.8)
    tug = buzz(t, 9, 1.45, 1.6, 1.85, 2.0)
    pos(p, "pelvis", 0, -3.0 * back - 1.0 * go - 1.5 * again - 1.5 * low, 4.0 * back - 6.5 * go + 3.5 * jerk - 4.0 * again)
    rot(p, "pelvis", -4 * back + 5 * go - 5 * jerk + 3 * again, 0, 1.2 * tug)
    rot(p, "chest", -5 * back + 7 * go - 9 * jerk + 6 * again + 7 * low, 0, 2 * tug)
    rot(p, "neck", 8 * back - 26 * go - 34 * jerk - 20 * again + 14 * low, 4 * tug)
    rot(p, "head", 14 * back - 10 * go - 16 * jerk - 4 * again + 20 * low, 5 * tug, 7 * jerk)
    rot(p, "jaw", 24 * go + 20 * jerk + 16 * again + 6 * arc(t, 2.7, 3.2))
    shut(p, held(t, 0.68, 0.76, 0.95, 1.1) + held(t, 2.4, 2.7, 3.2, 3.6))
    pos(p, "load", 0, 1.6 * arc(t, 0.7, 1.0), 1.5 * jerk)
    hang(p, t, 0.62, 24)
    rot(p, "leash_1", 66 * low)
    return p


def irons_show(t):
    """In irons, to one who bows. It shifts its weight off one forefoot, lifts it out toward you, iron and all, and holds it
    there, shaking, looking from it to you; then its strength is gone and the foot comes down with its chain."""
    p = {}
    k = held(t, 0.3, 0.85, 2.7, 2.88)
    lean = held(t, 0.0, 0.55, 2.85, 3.5)
    sh = buzz(t, 7, 1.5, 2.2, 2.65, 2.8)
    you = held(t, 1.45, 1.75, 2.5, 2.9)
    thud = settle(t, 2.88, 1.0, 2.2, 4.0)
    pos(p, "pelvis", -2.4 * lean, -1.2 * lean, 2.2 * lean)
    rot(p, "pelvis", 0, 0, -3 * lean)
    rot(p, "chest", -7 * lean + 5 * thud, 6 * lean, -11 * lean + 0.8 * sh)
    rot(p, "neck", -4 * k - 14 * you, 8 * k)
    rot(p, "head", 10 * k - 22 * you, -30 * k + 28 * you, 14 * k - 20 * you)
    rot(p, "jaw", 9 * you)
    shut(p, window(t, 1.3, 1.42, 1.46, 1.6) + held(t, 2.86, 2.95, 3.2, 3.5))
    pos(p, "load", 0, 1.0 * arc(t, 2.9, 3.2), 0)
    return hang(p, t, 2.88, 15)


def irons_show_feet(t):
    k = held(t, 0.35, 0.95, 2.7, 2.88)
    sh = buzz(t, 7, 1.5, 2.2, 2.65, 2.8)
    return {FORE_L: (4.0 * k + 0.4 * sh, 12.0 * k + 0.6 * sh, -9.0 * k)}


def irons_show_turn(p, t):
    k = held(t, 0.45, 0.95, 2.6, 2.86)
    rot(p, "hand_left", 34 * k, 0, 14 * math.sin(TAU * (t - 1.0) / 1.1) * window(t, 1.0, 1.2, 1.9, 2.2))
    return p


def heave_up(t):
    """Free, to a stranger: this is how big I am. It gathers itself down on its haunches and rears, chest and yoke and all,
    treads the air with one forefoot and the other, and comes down on both; the ground feels it. Then the head swings
    low from side to side and blows."""
    p = {}
    sink = held(t, 0.0, 0.42, 0.45, 0.66)
    up = sst(0.45, 0.85, t) * (1 - sst(1.42, 1.6, t))
    tread = math.sin(TAU * 1.7 * (t - 0.9)) * window(t, 0.8, 0.95, 1.3, 1.45)
    hit = snap(t, 1.58, 0.07, 0.2) * (1 - sst(1.72, 2.2, t))
    low = held(t, 1.8, 2.2, 2.9, 3.5)
    side = math.sin(TAU * (t - 2.0) / 1.0) * window(t, 2.0, 2.25, 2.8, 3.1)
    pos(p, "pelvis", 0, -4.0 * sink - 1.5 * up - 2.6 * hit - 0.8 * low, 3.0 * sink + 2.5 * up - 1.5 * hit)
    rot(p, "pelvis", 5 * sink - 25 * up + 4 * hit, 0, 2 * tread)
    rot(p, "chest", 9 * sink - 15 * up + 7 * hit + 5 * low, 3 * tread, 3 * tread)
    rot(p, "neck", 16 * sink - 6 * up + 26 * hit + 16 * low, 14 * side)
    rot(p, "head", 14 * sink + 14 * up + 12 * hit + 6 * low, 16 * side, 8 * side + 6 * tread)
    rot(p, "jaw", 26 * window(t, 0.55, 0.75, 1.2, 1.5) + 12 * arc(t, 2.2, 2.9))
    shut(p, held(t, 1.55, 1.62, 1.75, 1.95))
    pos(p, "load", 0, 2.0 * arc(t, 1.6, 1.95), 1.0 * up)
    rot(p, "rag", 20 * up)
    hang(p, t, 1.56, 26)
    rot(p, "leash_1", 66 * sst(0.12, 0.4, t) * (1 - sst(0.5, 0.66, t)))
    return p


def heave_up_feet(t):
    up = sst(0.45, 0.82, t) * (1 - sst(1.42, 1.58, t))
    tread = math.sin(TAU * 1.7 * (t - 0.9)) * window(t, 0.8, 0.95, 1.3, 1.45)
    return {FORE_L: (0, 14 * up + 5 * tread, -2.5 * up - 4 * tread), FORE_R: (0, 14 * up - 5 * tread, -2.5 * up + 4 * tread)}


def heave_up_turn(p, t):
    up = sst(0.5, 0.85, t) * (1 - sst(1.4, 1.56, t))
    for s, _ in SIDES:
        rot(p, "hand_" + s, 30 * up)
    return p


def deep_bow(t):
    """Free, to one who bows. It looks at you a moment; then its forelegs fold and it goes down in front, yoke and baskets,
    until its chin is on the ground, and stays there with its eyes shut. It gets up in two heaves."""
    p = {}
    look = held(t, 0.0, 0.3, 0.4, 0.8)
    k = sst(0.45, 1.25, t) * (1 - 0.45 * sst(2.35, 2.65, t) - 0.55 * sst(2.85, 3.3, t))
    pos(p, "pelvis", 0, 0.8 * look - 2.0 * k, 1.0 * look - 3.0 * k)
    rot(p, "pelvis", -2 * look + 10 * k)
    rot(p, "chest", -5 * look + 11 * k)
    rot(p, "neck", -16 * look + 14 * k)
    rot(p, "head", 4 * look - 20 * k, 0, 7 * look)
    rot(p, "jaw", 9 * window(t, 1.5, 1.7, 2.0, 2.3) * k)
    shut(p, held(t, 1.2, 1.55, 2.3, 2.6))
    pos(p, "load", 0, 0.8 * settle(t, 1.25, 1.0, 2.0, 3.0) + 1.0 * settle(t, 2.65, 1.0, 2.0, 3.0), -0.8 * k)
    rot(p, "rag", 24 * k)
    hang(p, t, 1.2, 14)
    rot(p, "leash_1", 66 * sst(0.55, 1.0, t) * (1 - sst(2.75, 3.1, t)))  # what is left of its leash lies on the ground
    return p


def deep_bow_feet(t):
    k = sst(0.5, 1.0, t) * (1 - sst(2.7, 3.15, t))
    step = arc(t, 0.5, 1.0) + arc(t, 2.7, 3.15)
    return {FORE_L: (0.6 * k, 2.2 * step, -4.5 * k)}


def basket_dip(t):
    """Free, and you hold something out: that goes in here. It lets one shoulder down until the basket on that side hangs at
    your knee, gives it a shake so that you hear it is empty, and looks from it to you."""
    p = {}
    other = held(t, 0.0, 0.25, 0.3, 0.6)
    k = held(t, 0.3, 0.95, 2.4, 3.0)
    sh = math.sin(TAU * 3.2 * (t - 1.2)) * window(t, 1.2, 1.3, 1.6, 1.85)
    you = held(t, 1.75, 2.0, 2.4, 2.8)
    pos(p, "pelvis", 2.2 * k - 1.0 * other, -2.0 * k, -0.6 * k)
    rot(p, "pelvis", 2 * k, 0, 9 * k - 3 * other)
    rot(p, "chest", 5 * k, -5 * k, 11.5 * k - 4 * other + 2.5 * sh)
    rot(p, "neck", 10 * k - 22 * you, -26 * k + 18 * you)
    rot(p, "head", 6 * k - 10 * you, -24 * k + 16 * you, -10 * k + 18 * you)
    rot(p, "jaw", 10 * you)
    shut(p, window(t, 2.1, 2.2, 2.24, 2.36))
    hang(p, t, 3.0, 9)
    rot(p, "basket_left", 9 * sh, 0, 16 * math.sin(TAU * 3.2 * (t - 1.28)) * window(t, 1.2, 1.3, 1.6, 2.1))
    pos(p, "load", 0, 0.5 * abs(sh), 0)
    rot(p, "leash_1", 56 * k)
    return p


def yoked():
    k, f = Steps("yoked", "idle", legs=four_legs()), Steps("yoked", "free_idle", legs=four_legs())
    k.leash = f.leash = True
    write("yoked", {
        "irons_haul": k.once(3.9, irons_haul), "irons_show": k.once(3.6, irons_show, feet=irons_show_feet, turn=irons_show_turn),
        "heave_up": f.once(3.6, heave_up, feet=heave_up_feet, turn=heave_up_turn),
        "deep_bow": f.once(3.5, deep_bow, feet=deep_bow_feet), "basket_dip": f.once(3.2, basket_dip)})


# ================================================================ the Wick
def hide_flame(t):
    """In its cage: somebody. It starts, turns its whole back on you and folds down round its light until the room goes dark
    about it; then the hat comes round over its shoulder, and one look: are you still there?"""
    p = {}
    start = arc(t, 0.0, 0.26)
    k = sst(0.18, 0.55, t) * (1 - sst(2.7, 3.3, t))
    peek = held(t, 1.25, 1.5, 2.3, 2.6)
    sh = buzz(t, 9, 0.5, 0.7, 1.1, 1.3)
    pos(p, "pelvis", 0, 0.5 * start - 3.4 * k + 0.9 * peek, 1.4 * k)
    rot(p, "pelvis", 0, 16 * k)
    rot(p, "spine", -8 * start + 10 * k, 36 * k, 1.0 * sh)
    rot(p, "chest", -8 * start + 14 * k - 5 * peek, 42 * k)
    rot(p, "neck", 10 * k - 10 * peek, -20 * k - 14 * peek)
    rot(p, "head", -6 * start + 22 * k - 20 * peek, -16 * k - 42 * peek, 10 * k - 16 * peek)
    rot(p, "upper_arm_left", -34 * k, 0, 16 * k)
    rot(p, "forearm_left", -42 * k, 34 * k)
    rot(p, "upper_arm_right", 18 * k, 0, 8 * k)
    lids(p, 0.9 * k * (1 - peek))
    flame(p, 0.4 * start - 1.2 * k + 0.2 * peek)
    return lamp(p, -12 * k, 24 * settle(t, 0.45, 1.0, 1.6, 1.8), 16 * settle(t, 0.5, 1.0, 1.3, 1.7))


def latch_show(t):
    """In its cage, to one who bows. It takes its arms away from its bars, pushes its chest out at you, cage first, and pulls
    at the door from inside its own ribs: it rattles, and rattles, and holds. The latch is on the outside. It looks up."""
    p = {}
    shy = held(t, 0.0, 0.25, 0.3, 0.5)
    k = held(t, 0.3, 0.75, 3.0, 3.6)
    tug = math.sin(TAU * 3.0 * (t - 0.95)) * (window(t, 0.95, 1.05, 1.35, 1.5) + 1.2 * window(t, 1.75, 1.85, 2.15, 2.3))
    up = held(t, 2.3, 2.55, 3.0, 3.4)
    pos(p, "pelvis", 0, -1.4 * k, 1.2 * shy - 2.4 * k + 1.1 * tug)
    rot(p, "spine", 8 * shy - 24 * k, 6 * tug, 3 * tug)
    rot(p, "chest", 8 * shy - 22 * k + 6 * tug, 0, 4 * tug)
    rot(p, "neck", 6 * k)
    rot(p, "head", 46 * k - 26 * up, -4 * k, 12 * k - 26 * up)
    rot(p, "upper_arm_left", 2 * k, 0, -30 * k + 12 * up)
    rot(p, "forearm_left", -52 * k + 10 * tug, 46 * k)
    rot(p, "hand_left", -20 * k)
    rot(p, "upper_arm_right", 26 * k, 0, 20 * k)
    rot(p, "door", 0, -9 * max(0.0, tug) + 3 * min(0.0, tug), 0)
    rot(p, "latch", 0, 0, 16 * tug)
    lids(p, 0.45 * k * (1 - up))
    flame(p, 0.9 * k + 0.4 * abs(tug))
    return lamp(p, 0, 14 * settle(t, 0.75, 1.0, 1.4, 1.6) + 5 * tug, 6 * tug)


def lead_on(t):
    """Free: you are here, so there is somewhere to go. It swings its lamp round and out as far as its arm goes, up on its
    toes behind it, to show how much dark there is; looks back at you over its shoulder; dips the lamp that way, twice."""
    p = {}
    wind = held(t, 0.0, 0.3, 0.32, 0.55)
    k = sst(0.32, 0.7, t) * (1 - sst(2.7, 3.3, t))
    back = held(t, 1.0, 1.3, 2.4, 2.8)
    nod = arc(t, 1.45, 1.8) + arc(t, 1.9, 2.25)
    pos(p, "pelvis", 0, -1.6 * wind + 0.5 * k, 1.2 * wind - 1.8 * k)
    rot(p, "pelvis", 0, 6 * wind - 12 * k)
    rot(p, "spine", 6 * wind + 9 * k, 16 * wind - 24 * k)
    rot(p, "chest", 4 * wind + 7 * k, 20 * wind - 34 * k, -5 * k)
    rot(p, "neck", -6 * k, 10 * k + 22 * back)
    rot(p, "head", 8 * wind - 10 * k, -8 * wind - 6 * k + 48 * back, 4 * k + 9 * back)
    rot(p, "upper_arm_right", 22 * wind - 68 * k + 13 * nod, 0, 6 * k)
    rot(p, "forearm_right", -20 * wind + 34 * k)
    rot(p, "upper_arm_left", -10 * wind + 28 * k, 0, -20 * k)
    rot(p, "forearm_left", -16 * k)
    flame(p, 0.5 * k)
    pos(p, "cap", 0, 0.6 * arc(t, 0.6, 0.85), 0)
    return lamp(p, 4 * k - 16 * nod, 34 * settle(t, 0.68, 1.0, 1.4, 1.5) + 14 * settle(t, 1.8, 1.0, 1.5, 1.6), 20 * settle(t, 0.62, 1.0, 1.1, 1.6))


def flame_dip(t):
    """Free, to one who bows. It folds at the middle, down over its light, further, until the hat hides it and the flame has
    drawn in to a spark; stays there; and comes up with its arms wide and the flame standing as tall as its cage."""
    p = {}
    k = sst(0.1, 0.8, t) * (1 - sst(1.45, 1.75, t))
    up = snap(t, 1.62, 0.2, 0.15) * (1 - sst(2.5, 3.1, t))
    pos(p, "pelvis", 0, -3.2 * k + 0.5 * up, 3.0 * k - 1.0 * up)
    rot(p, "pelvis", 8 * k)
    rot(p, "spine", 26 * k - 10 * up)
    rot(p, "chest", 26 * k - 13 * up)
    rot(p, "neck", 12 * k - 6 * up)
    rot(p, "head", 24 * k - 12 * up, 0, 9 * up)
    rot(p, "upper_arm_left", 26 * k - 22 * up, 0, -8 * k - 52 * up)
    rot(p, "forearm_left", -8 * k - 14 * up)
    rot(p, "hand_left", -20 * up)
    rot(p, "upper_arm_right", 26 * k - 30 * up, 0, 30 * up)
    rot(p, "forearm_right", 22 * k + 10 * up)
    lids(p, held(t, 0.6, 0.85, 1.4, 1.6))
    pos(p, "cap", 0, 0.9 * arc(t, 1.75, 2.0), 0)
    flame(p, -1.3 * k + 1.3 * up)
    pos(p, "flame_tip", 0, 1.0 * up, 0)
    for r, a in (("rag_front", -22), ("rag_back", 10)):
        rot(p, r, a * k + 16 * settle(t, 1.75, 1.0, 1.6, 2.5))
    return lamp(p, -4 * k + 14 * up, 30 * settle(t, 1.75, 1.0, 1.4, 1.5))


def cap_hop(t):
    """Free, and you jump about: so it does, once, off both feet, with everything it has on it going its own way. The hat comes
    down after the head does, and crooked. It stands dead still, then puts up a hand and sets it straight."""
    p = {}
    low = window(t, 0.05, 0.3, 0.34, 0.42)
    air = arc(t, 0.4, 0.86)
    land = snap(t, 0.86, 0.07, 0.2) * (1 - sst(0.98, 1.35, t))
    askew = sst(0.9, 0.97, t) * (1 - sst(1.95, 2.2, t))
    hand = held(t, 1.45, 1.8, 2.15, 2.6)
    pos(p, "root", 0, 7.0 * air, 0)
    pos(p, "pelvis", 0, -3.6 * low - 3.4 * land, 0.8 * low)
    rot(p, "spine", 10 * low - 8 * air + 9 * land)
    rot(p, "chest", 12 * low - 12 * air + 10 * land)
    rot(p, "neck", -6 * hand)
    rot(p, "head", -10 * low + 10 * air + 8 * land, 0, 7 * hand)
    rot(p, "upper_arm_left", 34 * low - 40 * air - 158 * hand, 0, -10 * low - 58 * air - 26 * hand)
    rot(p, "forearm_left", -26 * air - 34 * hand, 0, 22 * hand)
    rot(p, "upper_arm_right", 24 * low - 50 * air, 0, 32 * air)
    rot(p, "forearm_right", 20 * air)
    pos(p, "cap", 0, 2.8 * arc(t, 0.52, 0.95), 0)
    rot(p, "cap", -9 * arc(t, 0.52, 0.95) + 6 * askew, 0, 15 * askew + 5 * settle(t, 0.95, 1.0, 5.0, 6.0))
    lids(p, held(t, 0.84, 0.9, 1.0, 1.2))
    for r, a in (("rag_front", -40), ("rag_back", 34)):
        rot(p, r, a * air)
    flame(p, 0.8 * air - 0.4 * land)
    return lamp(p, 22 * air - 14 * land, 40 * settle(t, 0.5, 1.0, 1.2, 1.3), 24 * settle(t, 0.86, 1.0, 1.4, 1.6))


def cap_hop_turn(p, t):
    air = arc(t, 0.4, 0.86)
    for s, a in (("left", 1.0), ("right", 0.7)):
        rot(p, "thigh_" + s, -26 * a * air)
        rot(p, "shin_" + s, 42 * a * air)
        rot(p, "foot_" + s, 14 * air)
    return p


def hearth_warm(t):
    """Free, and a cat has come to lie by its light. It holds very still; goes down on its bent knees, a little at a time;
    sets the lamp on the ground beside it, and holds its hand out over it, not touching. It would stay there for good."""
    p = {}
    still = held(t, 0.05, 0.25, 0.6, 1.0)
    k = (0.5 * sst(0.6, 1.1, t) + 0.5 * sst(1.35, 1.9, t)) * (1 - sst(4.0, 4.9, t))
    hand = held(t, 1.9, 2.6, 3.9, 4.5)
    b = math.sin(TAU * t / 1.7) * window(t, 2.4, 2.8, 3.7, 4.1)
    pos(p, "pelvis", 0, 0.4 * still - 5.0 * k, 2.6 * k)
    rot(p, "spine", -4 * still + 22 * k, -5 * k)
    rot(p, "chest", -4 * still + 17 * k + 1.5 * b, -5 * k)
    rot(p, "neck", 6 * k)
    rot(p, "head", 12 * still + 6 * k + 2 * b, -7 * k, 14 * k)
    rot(p, "upper_arm_right", -30 * k, 0, 10 * k)
    rot(p, "forearm_right", 14 * k)
    rot(p, "upper_arm_left", -60 * hand + 5 * k, 0, 9 * hand)
    rot(p, "forearm_left", -34 * hand + 3 * b, 0, 0)
    rot(p, "hand_left", -46 * hand)
    lids(p, 0.6 * held(t, 2.2, 2.6, 3.8, 4.2))
    flame(p, 0.7 * k + 0.12 * b)
    return lamp(p, -3 * k, 10 * settle(t, 0.7, 1.0, 1.3, 1.6))


def wick():
    k, f = Steps("wick", "idle", legs=two_legs()), Steps("wick", "free_idle", legs=two_legs())
    k.hands = f.hands = ("left", "right")
    write("wick", {
        "hide_flame": k.once(3.4, hide_flame), "latch_show": k.once(3.7, latch_show, fps=36),
        "lead_on": f.once(3.4, lead_on), "flame_dip": f.once(3.2, flame_dip), "cap_hop": f.once(2.7, cap_hop, fps=40, turn=cap_hop_turn),
        "hearth_warm": f.once(5.0, hearth_warm, fps=24)})


# ================================================================ the Stilled
def draw_up(t):
    """In irons. It lets its breath go, and then it stands up: back, neck, shoulders, one after another, to a height it
    hasn't had for an age, hod and all, and looks down at you from there. Then the hod has its way: down, and down."""
    p = {}
    sag = held(t, 0.0, 0.4, 0.45, 0.8)
    k = 1 - 0.55 * sst(2.65, 2.8, t) - 0.45 * sst(3.15, 3.32, t)
    a, b, c = sst(0.5, 1.2, t) * k, sst(0.75, 1.45, t) * k, sst(1.0, 1.7, t) * k
    sh = buzz(t, 8, 1.8, 2.3, 2.6, 2.7)
    drop = settle(t, 2.8, 1.0, 2.6, 4.0) + settle(t, 3.32, 0.8, 2.6, 4.0)
    pos(p, "pelvis", 0, -2.0 * sag + 0.8 * a - 1.0 * drop, 0.8 * sag - 0.8 * a)
    rot(p, "torso", 8 * sag - 16 * a + 3 * drop, 0, 0.6 * sh)
    rot(p, "chest", 9 * sag - 23 * b + 4 * drop, 0, 0.8 * sh)
    rot(p, "neck", 6 * sag - 17 * c)
    rot(p, "head", 10 * sag + 40 * c + 6 * drop, 0, -4 * c)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 6 * sag + 27 * b - 8 * drop, 0, -13 * sg * b)
        rot(p, "forearm_" + s, 6 * b, 0, 0)
        rot(p, "hand_" + s, -22 * c)
    pos(p, "hod", 0, 1.0 * drop, 0)
    rot(p, "rag_front", 9 * a)
    return chain(p, t, 1.3, 22)


def bow_caught(t):
    """In irons, to one who bows. It means to bow too; the hod means more. It goes over with it, gets one great hand to the
    floor in time, hangs there with its load come forward over its neck, and shoves itself up off the ground again."""
    p = {}
    k = 0.45 * sst(0.1, 0.65, t) + 0.55 * sst(0.72, 0.92, t)
    k *= 1 - sst(2.15, 2.75, t)
    over = snap(t, 0.9, 0.08, 0.25) * (1 - sst(1.2, 1.7, t))
    heave = arc(t, 1.75, 2.15) * 0.6
    rise = arc(t, 2.5, 3.2)
    sh = buzz(t, 8, 1.1, 1.4, 1.9, 2.15)
    pos(p, "pelvis", 0, -4.2 * k - 0.9 * heave, 3.2 * k)
    rot(p, "torso", 25 * k + 4 * heave - 6 * rise, 0, 0.8 * sh)
    rot(p, "chest", 22 * k + 3 * over - 7 * rise, -9 * k, 5 * k + 0.8 * sh)
    rot(p, "neck", 6 * k)
    rot(p, "head", -6 * k + 9 * over - 4 * rise, 6 * k, -6 * k)
    down = sst(0.62, 0.9, t) * (1 - sst(2.1, 2.5, t))
    rot(p, "upper_arm_right", -10 * k - 4 * down, 0, 10 * down)
    rot(p, "forearm_right", -34 * down - 12 * heave, 0, 0)
    rot(p, "hand_right", 34 * down)
    rot(p, "upper_arm_left", 34 * down - 8 * k, 0, -30 * down)
    rot(p, "forearm_left", -34 * down, 0, 0)
    pos(p, "hod", 0, 2.6 * over + 0.8 * settle(t, 2.75, 1.0, 2.6, 4.0), -1.5 * over)
    rot(p, "hod", 9 * over)
    pos(p, "hod_stack", 0, 1.2 * arc(t, 0.9, 1.2), 0)
    rot(p, "rag_front", -30 * k)
    return chain(p, t, 0.92, 34)


def stare_shield(t):
    """You go on looking at it, and it is an Enderman still, only one that can't be gone. It flinches back from your eyes with a
    forearm up before its own; then lowers it by a hand's breadth and looks over it; you are still at it, and up it goes."""
    p = {}
    k = snap(t, 0.06, 0.18, 0.12) * (1 - sst(2.6, 3.2, t))
    peep = held(t, 1.05, 1.4, 1.85, 1.97)
    again = snap(t, 1.86, 0.1, 0.2) * (1 - sst(2.3, 2.8, t))
    pos(p, "pelvis", 0, -2.4 * k - 0.8 * again, 2.8 * k + 0.6 * again)
    rot(p, "torso", -8 * k - 3 * again, -6 * k)
    rot(p, "chest", -9 * k - 3 * again + 4 * peep, -4 * k)
    rot(p, "neck", 5 * k, -4 * k)
    rot(p, "head", 26 * k - 30 * peep, -10 * k + 14 * peep, 8 * k - 10 * peep)
    w = k * (1 - 0.55 * peep)
    rot(p, "upper_arm_left", -96 * w, 40 * k, 0)
    rot(p, "forearm_left", -34 * k, 0, 80 * k)
    rot(p, "hand_left", -14 * k)
    rot(p, "upper_arm_right", 24 * k, 0, 14 * k)
    rot(p, "forearm_right", -26 * k)
    rot(p, "rag_front", 14 * settle(t, 0.2, 1.0, 1.6, 2.0))
    pos(p, "hod", 0, 0.8 * settle(t, 0.24, 1.0, 2.6, 4.0), 0)
    return chain(p, t, 0.14, 26)


def arms_wide(t):
    """Free. It brings its wrists together before it, as it stood for longer than there has been a city. Then it takes them
    apart: out, and out, to the full width of it, chest up, and nothing rings and nothing stops it."""
    p = {}
    k = held(t, 0.1, 0.65, 0.95, 1.4)
    w = sst(0.95, 1.75, t) * (1 - sst(2.9, 3.7, t))
    more = held(t, 1.8, 2.2, 2.6, 3.0)
    pos(p, "pelvis", 0, -1.6 * k + 0.6 * w, 0.8 * k - 1.0 * w)
    rot(p, "torso", 8 * k - 8 * w)
    rot(p, "chest", 9 * k - 13 * w - 5 * more, 0, 0)
    rot(p, "neck", 5 * k - 6 * w)
    rot(p, "head", 18 * k - 4 * w - 12 * more, 16 * held(t, 1.5, 1.8, 2.05, 2.3) - 16 * held(t, 2.15, 2.45, 2.7, 3.0), 0)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -44 * k - 20 * w, 0, (12 * k - (72 + 9 * more) * w) * sg)
        rot(p, "forearm_" + s, -46 * k + 6 * w, 0, (16 * k + 4 * w) * sg)
        rot(p, "hand_" + s, -10 * k - 14 * w, 60 * sg * w, 0)
    rot(p, "jaw", 9 * more)
    rot(p, "rag_front", -8 * k)
    return p


def knee_down(t):
    """Free, to one who bows. Down on its bent legs, one fist set on the ground before it and the other arm across its knee,
    head under its shoulders: it was made to kneel for an age, and this is the first time it was asked by nobody."""
    p = {}
    k = sst(0.15, 0.95, t) * (1 - sst(2.6, 3.4, t))
    head = held(t, 0.9, 1.4, 1.9, 2.3)
    look = held(t, 2.0, 2.3, 2.6, 3.0)
    thud = settle(t, 0.93, 1.0, 2.6, 4.5)
    pos(p, "pelvis", -0.8 * k, -5.6 * k - 0.5 * thud, 2.6 * k)
    rot(p, "torso", 24 * k + 2 * thud, -8 * k)
    rot(p, "chest", 16 * k, -10 * k, -3 * k)
    rot(p, "neck", 4 * k + 7 * head - 8 * look)
    rot(p, "head", -10 * k + 28 * head - 14 * look, 6 * k, 5 * look)
    rot(p, "upper_arm_right", -34 * k, 0, 8 * k)
    rot(p, "forearm_right", -24 * k)
    rot(p, "hand_right", 34 * k)
    rot(p, "upper_arm_left", -38 * k, 0, 10 * k)
    rot(p, "forearm_left", -64 * k, 0, 34 * k)
    rot(p, "hand_left", 14 * k)
    rot(p, "rag_front", -34 * k)
    rot(p, "rag_back", 10 * k)
    return chain(p, t, 0.93, 14)


def flower_take(t):
    """Something of iron holds out a flower to it. It draws back: iron. Then it bends to look, and both its hands come up
    under the flower, the way one holds what might spill, and stop short of it, and shake. It lays one on its chest, and bows."""
    p = {}
    off = held(t, 0.05, 0.3, 0.6, 1.2)
    k = held(t, 0.9, 1.9, 3.0, 3.6)
    sh = buzz(t, 6, 1.9, 2.2, 2.7, 3.0)
    b = held(t, 3.1, 3.7, 4.5, 5.1)
    bow = held(t, 3.7, 4.1, 4.4, 5.0)
    pos(p, "pelvis", 0, -0.6 * off - 2.4 * k - 1.0 * bow, 2.0 * off - 1.2 * k + 0.6 * bow)
    rot(p, "torso", -9 * off + 11 * k + 8 * bow)
    rot(p, "chest", -10 * off + 9 * k + 9 * bow, 10 * off)
    rot(p, "neck", -4 * off + 5 * k + 5 * bow)
    rot(p, "head", 8 * off + 9 * k + 20 * bow, 14 * off, 13 * k)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 14 * off - 52 * k, 0, (-14 * off + 9 * k) * sg)
        rot(p, "forearm_" + s, -34 * off - 46 * k + 1.5 * sh, 0, 22 * k * sg)
        rot(p, "hand_" + s, -14 * off + 16 * k + 3 * sh, 60 * sg * k, 0)
    rot(p, "upper_arm_right", -40 * b, 0, -10 * b)
    rot(p, "forearm_right", -80 * b, -22 * b, -46 * b)
    rot(p, "hand_right", -14 * b)
    rot(p, "rag_front", -12 * k - 10 * bow)
    return p


def stilled():
    k, f = Steps("stilled", "idle", legs=two_legs()), Steps("stilled", "free_idle", legs=two_legs())
    k.hands = f.hands = ("left", "right")
    write("stilled", {
        "draw_up": k.once(4.1, draw_up), "bow_caught": k.once(3.5, bow_caught), "stare_shield": k.once(3.3, stare_shield),
        "free_stare_shield": f.once(3.3, stare_shield),
        "arms_wide": f.once(3.9, arms_wide), "knee_down": f.once(3.6, knee_down), "flower_take": f.once(5.3, flower_take, fps=24)})



# ================================================================ the Shellless Shulker: soft all through, and small, so it moves with all of itself
SOFT = {"front_left": (1, -1), "front_right": (-1, -1), "back_left": (1, 1), "back_right": (-1, 1)}


class Soft(Moments):
    """Moments for a body with no legs to speak of: it rests on the floor, whatever shape it is in, and never goes into it."""

    def __init__(self):
        super().__init__("shellless_shulker")
        self.low = {b: np.array([[-(c["origin"][0] + c["size"][0] * i), c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * k, 1]
                                 for c in self.rig.bones[b]["cubes"] for i in (0, 1) for j in (0, 1) for k in (0, 1)]).T for b in ("body", "tail")}

    def act(self, length, fn, fps=40):
        def f(t):
            p = merge(self.start, fn(t))
            m = self.mats(p)
            low = min(float((m[b] @ q)[1].min()) for b, q in self.low.items()) - p.get("root", {}).get("position", [0, 0, 0])[1]
            return pos(p, "body", 0, -low, 0) if low < 0 else p
        idle = {"bones": {b: {ch: {"0.0": {"post": {"vector": list(v)}}} for ch, v in chans.items()} for b, chans in self.start.items()}}
        return clipends.pin(clip(length, f, loop=False, fps=fps), idle, idle, 0.06)


def squash(p, v, wide=0.55):
    """Taller by v (or flatter, below 0), keeping about its volume."""
    return scl(p, "body", 1 - wide * v, 1 + v, 1 - wide * v)


def face(p, open_=1.0, worry=0.0, up=0.0):
    """Its eyes (1: as they are, 0: shut), and brows: raised by up px, tipped into worry by degrees."""
    o = max(0.07, open_)
    for s, sg in SIDES:
        scl(p, "eye_" + s, 1 + 0.1 * max(0, o - 1) + 0.12 * (o < 0.3), o, 1)
        pos(p, "eye_" + s, 0, -0.25 * (1 - min(1, o)), 0)
        rot(p, "brow_" + s, 0, 0, sg * worry)
        pos(p, "brow_" + s, 0, up - 0.42 * (1 - min(1, o)), 0)
    return p


def paws(p, fn):
    """fn(side, end, name) -> ((left, up, back), pitch) for each foot; side 1 left, end -1 front."""
    for f, (side, end) in SOFT.items():
        at, turn = fn(side, end, f)
        pos(p, "foot_" + f, *at)
        rot(p, "foot_" + f, turn, 0, 0)
    return p


def puff_up(t):
    """You are big. It goes flat as something spilt; and then up, twice as tall as it is, on its hind feet, lid thrown right back
    so that there is nothing to it but mouth, and shows that to you from side to side; claps it shut, twice, and drops."""
    p = {}
    flat = held(t, 0.0, 0.22, 0.4, 0.52)
    k = snap(t, 0.46, 0.12, 0.25) * (1 - sst(1.95, 2.12, t))
    sway = math.sin(TAU * (t - 0.6) / 0.62) * window(t, 0.6, 0.75, 1.45, 1.6)
    late = math.sin(TAU * (t - 0.68) / 0.62) * window(t, 0.68, 0.85, 1.5, 1.7)
    clap = arc(t, 1.5, 1.68) + arc(t, 1.74, 1.92)
    splat = snap(t, 2.1, 0.06, 0.3) * (1 - sst(2.24, 2.6, t))
    squash(p, -0.42 * flat + 0.42 * k - 0.4 * splat + 0.05 * settle(t, 2.5, 1.0, 3.0, 5.0), 0.5)
    pos(p, "body", 0, 1.6 * k, 0.6 * flat + 0.9 * k)
    rot(p, "body", 4 * flat - 30 * k + 6 * splat, 17 * sway, 11 * sway)
    rot(p, "dome", 3 * flat - 46 * k * (1 - 0.95 * min(1.0, clap)) + 5 * splat, 0, 9 * late)
    rot(p, "tail", -20 * flat + 34 * k, 26 * late, 0)
    face(p, 1 - 0.55 * flat + 0.5 * k - 0.5 * splat, -16 * k + 6 * splat, 0.5 * k)
    return paws(p, lambda s, e, f: ((0.7 * s * splat, (3.6 * k + 1.0 * k * s * sway) if e < 0 else 0, -1.2 * k if e < 0 else 0.4 * k), (-46 * k if e < 0 else 0)))


def shut_tight(t):
    """You go down behind your knees, and it knows that one: that is how you shut. It draws in its feet, drops, clamps its lid
    down and is a box; a poor one, with no shell to it. It keeps that up. Then a crack, two eyes, left, right, and up it comes."""
    p = {}
    hop = arc(t, 0.08, 0.34)
    k = sst(0.26, 0.38, t) * (1 - sst(2.55, 2.72, t))
    drop = settle(t, 0.38, 1.0, 4.5, 6.0)
    peep = held(t, 1.45, 1.6, 2.45, 2.55)
    look = sst(1.75, 1.85, t) - 2 * sst(2.08, 2.18, t) + sst(2.38, 2.48, t)
    pop = arc(t, 2.6, 2.95)
    pos(p, "root", 0, 2.6 * hop + 2.2 * pop, 0)
    squash(p, 0.2 * hop - 0.24 * k - 0.1 * drop + 0.3 * pop, 0.2)
    pos(p, "body", 0, -1.2 * k, 0)
    rot(p, "body", 0, 9 * look * peep, 2.5 * math.sin(TAU * 2.4 * (t - 0.4)) * window(t, 0.4, 0.45, 0.6, 1.0))
    rot(p, "dome", -26 * hop + 5 * k - 27 * peep - 16 * pop, 13 * look * peep, 0)
    rot(p, "tail", 20 * hop - 26 * k, 78 * k, 0)
    face(p, 1 + 0.3 * hop - k + 1.35 * peep, -5 * k * (1 - peep) + 12 * peep, 0.5 * peep + 0.4 * pop)
    return paws(p, lambda s, e, f: ((-1.0 * s * k, 0.5 * k, -1.2 * e * k), 20 * e * hop))


def reach_shell(t):
    """You have a shell in your hand. It is up on its hind end before you could hide it, both front feet going at the air, mouth
    open; overbalances, comes down on its chin, and is up again, higher."""
    p = {}
    a = snap(t, 0.12, 0.16, 0.2) * (1 - sst(1.05, 1.22, t))
    b = snap(t, 1.55, 0.16, 0.2) * (1 - sst(2.7, 2.95, t))
    k = a + 1.15 * b
    chin = snap(t, 1.2, 0.05, 0.3) * (1 - sst(1.32, 1.5, t))
    low = window(t, 0.0, 0.06, 0.1, 0.18) + window(t, 1.36, 1.46, 1.52, 1.62)
    dig = math.sin(TAU * 4.2 * t)
    sw = math.sin(TAU * 2.1 * t) * min(1.0, k)
    squash(p, -0.26 * low + 0.3 * k - 0.32 * chin, 0.42)
    pos(p, "body", 0, 1.4 * k, 0.8 * k - 1.0 * chin)
    rot(p, "body", 6 * low - 44 * k + 15 * chin, 8 * sw, 4 * sw)
    rot(p, "dome", -20 * k - 6 * dig * min(1.0, k) + 6 * chin, 6 * sw, 0)
    rot(p, "tail", 40 * k, 40 * math.sin(TAU * 4.2 * t + 0.6) * min(1.0, k), 0)
    face(p, 1 + 0.45 * min(1.0, k) - 0.8 * chin, 15 * min(1.0, k), 0.7 * min(1.0, k))
    return paws(p, lambda s, e, f: ((0.4 * s * chin, (4.6 * k + 1.5 * s * dig * min(1.0, k)) if e < 0 else 0, (-1.8 * k - 1.0 * s * dig * min(1.0, k)) if e < 0 else 0.3 * k), (-58 - 24 * s * dig) * min(1.0, k) if e < 0 else 0))


HOPS = ((0.14, 0.46, 3.0), (0.56, 0.96, 5.5), (1.06, 1.6, 10.0))


def bounce(t):
    """You jump, so it does: up a little; up more; and up with everything it has, long and thin, feet hanging. It comes down flat as
    a plate, lies there with its eyes going round to see who saw, and pops back into shape."""
    p = {}
    air = [arc(t, a, b) for a, b, _ in HOPS]
    root = sum(h * u for (_, _, h), u in zip(HOPS, air))
    up = max(air)
    hit = sum(math.exp(-((t - b - 0.03) / 0.045) ** 2) for _, b, _ in HOPS[:2]) + window(t, 0.0, 0.06, 0.1, 0.17)
    flat = snap(t, 1.6, 0.05, 0.12) * (1 - sst(2.2, 2.3, t))
    rise = 1.0 if t < 1.33 else -1.0
    look = sst(1.78, 1.86, t) - 2 * sst(1.98, 2.06, t) + sst(2.16, 2.24, t)
    squash(p, 0.34 * up - 0.3 * hit - 0.62 * flat + 0.22 * settle(t, 2.27, 1.0, 3.2, 4.0), 0.62)
    pos(p, "root", 0, root, 0)
    rot(p, "body", -13 * air[2] * rise, 0, 9 * air[0] - 12 * air[1])
    rot(p, "dome", -26 * air[2] * (1 if t > 1.33 else 0.3) - 8 * air[1] + 7 * hit, 9 * look * flat, 0)
    rot(p, "tail", -46 * air[2] * rise + 20 * flat, 0, 0)
    face(p, 1 + 0.4 * air[2] - 0.35 * flat * (1 - abs(look)) - 0.7 * min(1.0, hit), 8 * air[2] + 5 * flat, 0.5 * air[2])
    return paws(p, lambda s, e, f: ((1.2 * s * flat, -0.4 * up, 1.2 * e * flat), 34 * e * up))


def knock(t):
    """A shell, with somebody in it. It gets both front feet up on it and knocks, with its whole head, three times; then lays the side of
    itself to it, and keeps still, and listens."""
    p = {}
    k = snap(t, 0.12, 0.16, 0.15) * (1 - sst(1.35, 1.6, t))
    hits = (0.5, 0.78, 1.06)
    draw = sum(window(t, h - 0.2, h - 0.08, h - 0.07, h) for h in hits)
    hit = sum(math.exp(-((t - h - 0.02) / 0.04) ** 2) for h in hits)
    ear = held(t, 1.5, 1.8, 2.6, 2.95)
    squash(p, 0.24 * k - 0.16 * hit - 0.1 * ear, 0.45)
    pos(p, "body", 0, 1.2 * k, -0.4 * k + 0.8 * draw - 1.6 * hit - 1.0 * ear)
    rot(p, "body", -34 * k - 10 * draw + 14 * hit, 52 * ear, -15 * ear)
    rot(p, "dome", -13 * draw + 13 * hit - 6 * ear, 0, -7 * ear)
    rot(p, "tail", 26 * k, 24 * math.sin(TAU * t / 0.28) * k + 20 * math.sin(TAU * t / 0.9) * ear, 0)
    face(p, 1 + 0.2 * k - 0.9 * min(1.0, hit) + 0.35 * ear, 12 * ear, 0.45 * ear)
    return paws(p, lambda s, e, f: ((0, 3.6 * k if e < 0 else 0, -1.6 * k if e < 0 else 0), -50 * k if e < 0 else 0))


def press_close(t):
    """It is let in, as near as there is any in. It turns its side to the shell, leans, and gives, all of it, till it is the shape of the wall;
    lets its breath go, and its eyes; in its sleep it presses closer. It was like this once from the inside."""
    p = {}
    k = held(t, 0.1, 0.8, 4.2, 4.9)
    deep = 0.5 * sst(1.0, 1.7, t) + 0.5 * sst(2.5, 3.0, t)
    deep *= 1 - sst(4.1, 4.7, t)
    b = math.sin(TAU * (t - 0.9) / 1.5) * window(t, 0.9, 1.4, 3.8, 4.3)
    tread = math.sin(TAU * t / 0.3) * window(t, 0.2, 0.3, 0.7, 0.85)
    scl(p, "body", 1 + 0.16 * deep + 0.03 * b, 1 - 0.2 * k - 0.06 * deep + 0.07 * b, 1 - 0.06 * k)
    pos(p, "body", 0.4 * tread, 0, -1.4 * k - 1.6 * deep)
    rot(p, "body", 0, 74 * k, -11 * k - 9 * deep + 1.5 * b)
    rot(p, "dome", -3 * b, -8 * deep, -9 * deep)
    rot(p, "tail", 0, 62 * deep + 6 * b, 0)
    face(p, 1 - 0.95 * sst(1.2, 1.9, t) * (1 - sst(4.1, 4.4, t)), 7 * k, 0.1 * k)
    return paws(p, lambda s, e, f: ((-0.5 * s * deep, 0.7 * max(0.0, tread * s * e), -1.0 * k - 0.4 * e * deep), 0))


def shooed(t):
    """Somebody is at home, and has pincers. It is off its feet and backward before it knows it, lands flat; looks at that shell a
    while longer from down there, sinks a little, turns its back on it, and looks round once more."""
    p = {}
    air = arc(t, 0.04, 0.44)
    splat = snap(t, 0.43, 0.05, 0.25) * (1 - sst(0.62, 0.95, t))
    sad = held(t, 1.0, 1.5, 2.6, 3.0)
    away = held(t, 1.35, 1.8, 2.55, 3.0)
    back = held(t, 1.95, 2.1, 2.4, 2.6)
    pos(p, "root", 0, 5.0 * air, 0)
    squash(p, 0.22 * air - 0.4 * splat - 0.18 * sad, 0.55)
    rot(p, "body", 28 * air - 8 * splat, 62 * away, 5 * away)
    rot(p, "dome", -34 * air + 8 * splat + 7 * sad - 12 * back, -40 * back, 0)
    rot(p, "tail", -34 * air - 14 * sad, 20 * away, 0)
    face(p, 1 + 0.5 * air + 0.2 * splat - 0.42 * sad + 0.3 * back, 20 * max(air, splat) + 15 * sad, 0.4 * air)
    return paws(p, lambda s, e, f: ((0.6 * s * splat, 0.4 * air, 0.5 * e * splat), -34 * air * e))


def shellless():
    m = Soft()
    write("shellless_shulker", {
        "puff_up": m.act(2.8, puff_up), "shut_tight": m.act(3.1, shut_tight), "reach_shell": m.act(3.1, reach_shell), "bounce": m.act(2.8, bounce),
        "knock": m.act(3.0, knock), "press_close": m.act(5.0, press_close, 24), "shooed": m.act(3.1, shooed)})


# ================================================================ the Shellward: a box on four feet. What moves is the whole box, and the lid as far as it goes
def gape(p, a, look=0.0, tilt=0.0, eye=1.0, lift=1.0):
    """The lid a (0 to 1) of the way back, and what lives in it come up out of it as far, its Eye on you."""
    rot(p, "lid", -100 * a, 0, 0)
    up = clamp((a - 0.2) / 0.6) * lift
    pos(p, "soft", 0, 1.6 * up, 0)
    pos(p, "head", 0, 5.0 * up, -1.2 * up)
    rot(p, "head", -6 * up, look, tilt)
    scl(p, "head", 1 + 0.12 * up, 1 + 0.12 * up, 1 + 0.12 * up)
    scl(p, "eye", 1, 0.15 + 0.85 * eye if a > 0.02 else 1.0, 1)
    for s, sg in (("l", 1), ("r", -1)):
        rot(p, "tendril_" + s, -58 * up, 0, 18 * sg * up)
    return p


def rear_up(t):
    """Awake, and there is somebody. It sinks back on its hind feet and heaves the whole box up on them, front feet pawing, lid blown open
    and the Eye standing out of it; and lets all that stone fall: feet, box, and then the lid, clap, like a door."""
    p = sw.shut(sw.stand({}))
    sink = held(t, 0.0, 0.4, 0.42, 0.62)
    up = sst(0.42, 0.82, t) * (1 - sst(2.22, 2.38, t))
    over = settle(t, 0.82, 1.0, 1.5, 3.0) * (t < 2.3)
    hit = snap(t, 2.37, 0.05, 0.3) * (1 - sst(2.52, 2.95, t))
    a = snap(t, 0.6, 0.16, 0.16) * (1 - sst(2.46, 2.56, t))
    paw = math.sin(TAU * 1.5 * (t - 0.95)) * window(t, 0.9, 1.05, 2.0, 2.2)
    # the lid goes no further back than upright, and the Eye looks down its own box at you: from the front it is all there
    gape(p, (0.52 + 0.3 * hit) * a, 16 * math.sin(TAU * (t - 1.0) / 1.2) * window(t, 0.95, 1.1, 2.0, 2.2))
    pos(p, "head", 0, 3.0 * up * a, -1.0 * up * a)
    rot(p, "head", 44 * up * a, 0, 0)
    pos(p, "body", 0.9 * paw, -3.2 * sink + 3.6 * up - 2.6 * hit, 2.4 * sink + 3.0 * up)
    rot(p, "body", -8 * sink - 46 * up - 6 * over + 8 * hit, 0, 5 * paw)
    rot(p, "lid", -10 * abs(settle(t, 2.56, 1.0, 4.0, 5.0)), 0, 0)
    sw.chains(p, 40 * up + 50 * settle(t, 2.38, 1.0, 1.7, 2.2), 16 * paw)
    r = 0.55 * sink + 0.45 * hit
    for n, s in (("fl", 1), ("fr", -1)):
        p["_feet"][n] = dict(up=7.0 * up, retract=r)
    for n in ("bl", "br"):
        p["_feet"][n] = dict(retract=r)
    return p


def pawing(c):
    """rear_up's forelegs while they are off the ground: they hang from it and paw, first one and then the other."""
    def at(v):
        return v["post"]["vector"] if "post" in v else v["vector"]
    bones = c["bones"]
    for n, s in (("fl", 1), ("fr", -1)):
        for b, base, swing in (("leg_", -16, -26), ("shin_", 52, -24), ("foot_", -8, 22)):
            for k, v in bones[b + n]["rotation"].items():
                t = float(k)
                w = sst(0.42, 0.72, t) * (1 - sst(2.14, 2.37, t))
                paw = s * math.sin(TAU * 1.5 * (t - 0.95 - (0.06 if b == "foot_" else 0))) * window(t, 0.9, 1.05, 2.0, 2.2)
                was = at(v)
                was[:] = [round(was[0] * (1 - w) + (base + swing * paw) * w, 3), round(was[1] * (1 - w), 3), round(was[2] * (1 - w) + (-4 * s * w if b == "leg_" else 0), 3)]
    return c


def lid_bow(t):
    """Awake, to one who bows. It puts one forefoot out, goes down on the other until its front edge is on the ground, and lifts its lid
    to you, right up, as one would a hat; there it is, all of it that is not stone; and claps shut and gets up."""
    p = sw.shut(sw.stand({}))
    rise = arc(t, 0.0, 0.4)
    k = held(t, 0.28, 0.75, 2.5, 2.95)
    a = snap(t, 0.8, 0.2, 0.12) * (1 - sst(2.3, 2.4, t))
    clap = settle(t, 2.4, 1.0, 4.0, 5.0)
    gape(p, 0.78 * a, 0, 17 * math.sin(TAU * (t - 0.95) / 1.1) * window(t, 0.95, 1.1, 2.0, 2.2))
    pos(p, "body", 0, 0.3 * rise - 3.4 * k - 0.6 * max(0.0, clap), -2.0 * k)
    rot(p, "body", -8 * rise + 25 * k + 3 * clap, 0, 3 * k)
    rot(p, "head", -20 * a * k, 0, 0)
    sw.chains(p, -25 * k + 30 * settle(t, 2.4, 1.0, 1.7, 2.6))
    step = arc(t, 0.3, 0.7) + arc(t, 2.55, 2.95)
    p["_feet"]["fl"] = dict(fwd=4.0 * k, up=1.6 * step, retract=0.55 * k)
    p["_feet"]["fr"] = dict(retract=0.8 * k)
    return p


def stare_back(t):
    """You go on looking at it. So the lid goes up, by jerks, and what is in there comes out and looks at you: out, and further, on its
    toes, its head on one side and then the other. And all at once it has shut, sat down, and is a box."""
    p = sw.shut(sw.stand({}))
    a = 0.3 * sst(0.2, 0.3, t) + 0.3 * sst(0.55, 0.65, t) + 0.4 * sst(0.9, 1.04, t)
    gone = 1 - sst(2.55, 2.63, t)
    a *= gone
    k = sst(0.95, 1.5, t) * gone
    tilt = (24 * sst(1.45, 1.65, t) - 48 * sst(1.95, 2.15, t)) * gone
    sit = sst(2.55, 2.68, t) * (1 - sst(3.25, 3.7, t))
    b = settle(t, 2.67, 1.0, 3.4, 5.0)
    gape(p, 0.92 * a, 0, tilt, 0.4 + 0.6 * sst(0.9, 1.1, t))
    pos(p, "head", 0, 2.6 * k, -4.0 * k)
    pos(p, "body", 0, 0.28 * k - 5.0 * sit + 0.9 * max(0.0, b), -1.6 * k)
    rot(p, "body", 9 * k + 2 * b, 0, 0.32 * tilt)
    rot(p, "lid", -7 * max(0.0, b), 0, 0)
    sw.chains(p, -9 * k + 40 * settle(t, 2.6, 1.0, 1.7, 2.4), -0.3 * tilt)
    for n in sw.LEGS:
        p["_feet"][n] = dict(retract=0.95 * sit, lat=0.3 * sit)
    return p


def dormant_caught(t):
    """Up on its feet behind your back with its lid open, and you turned round. It drops: box, lid, chains; rocks; and is a box. It has
    always been a box. The lid gives one more small knock."""
    p = sw.dormant_pose({})
    air = 1 - sst(0.02, 0.13, t)
    b = settle(t, 0.13, 1.0, 3.6, 4.5)
    k = arc(t, 1.25, 1.42)
    gape(p, 0.42 * (1 - sst(0.05, 0.16, t)), 0, 0, 1.0, 0.7)
    pos(p, "body", 0, 3.6 * air + 1.5 * max(0.0, b), 0)
    rot(p, "body", 2.5 * b, 0, 6 * settle(t, 0.13, 1.0, 2.5, 3.0))
    rot(p, "lid", -16 * max(0.0, settle(t, 0.17, 1.0, 4.2, 4.5)) - 7 * k, 0, 0)
    sw.chains(p, 44 * settle(t, 0.1, 1.0, 1.6, 2.0), 16 * settle(t, 0.14, 1.0, 1.3, 2.0))
    for n in sw.LEGS:
        p["_feet"][n] = dict(retract=1.0 - 0.6 * air, lat=0.3)
    return p


def dormant_bow(t):
    """Shut, at its post, and somebody bows to it, from further off than it need mind. A box has no manners. It thinks about that; gets up
    on its four feet, dips, lifts its lid by half, puts it back, and sits down where it sat."""
    p = sw.dormant_pose({})
    up = held(t, 0.35, 0.8, 2.35, 2.62)
    k = held(t, 0.95, 1.35, 1.8, 2.15)
    a = held(t, 1.1, 1.35, 1.7, 1.8)
    b = settle(t, 2.62, 1.0, 3.4, 5.0)
    gape(p, 0.5 * a + 0.09 * arc(t, 0.1, 0.35), 0, 0, 1.0, 0.8)
    pos(p, "body", 0, 4.9 * up - 2.6 * k + 0.7 * max(0.0, b), -1.6 * k)
    rot(p, "body", -5 * arc(t, 0.35, 0.8) + 21 * k + 2 * b, 0, 0)
    rot(p, "lid", -6 * max(0.0, settle(t, 1.8, 1.0, 4.0, 5.0)) - 6 * max(0.0, b), 0, 0)
    sw.chains(p, -18 * k + 24 * settle(t, 1.8, 1.0, 1.7, 2.6) + 20 * settle(t, 2.6, 1.0, 1.7, 2.6))
    for n in sw.LEGS:
        p["_feet"][n] = dict(retract=1.0 - up * (1 - (0.6 * k if n in sw.FRONT else 0.0)), lat=0.3)
    return p


def ward():
    from animcheck import Rig
    sw.RIG = Rig("shellward")

    def awake(fn, length, fps=40):
        return sw.compose(length, sw.from_idle(fn, length, 0.12), loop=False, fps=fps)
    clips = {"rear_up": pawing(awake(rear_up, 3.5)), "lid_bow": awake(lid_bow, 3.4), "stare_back": awake(stare_back, 4.0),
             "dormant_caught": sw.compose(1.7, dormant_caught, loop=False, fps=50), "dormant_bow": sw.compose(3.1, dormant_bow, loop=False, fps=40),
             # its older moments, which hardly moved it (shellward.py)
             "dormant_peek": sw.compose(8.0, sw.dormant_peek, loop=False, fps=20), "stir": sw.compose(2.6, sw.stir, loop=False, fps=40),
             "perk": awake(sw.perk, 1.4, 50), "look_up": awake(sw.look_up, 3.0, 30), "greet": awake(sw.greet, 2.3)}
    for n, c in clips.items():
        print("%s: feet off by %.2f" % (n, c.pop("_ik_err")))
    write("shellward", clips)


# ================================================================ the Custodian: held, and then all at once, and held
def plates(p, t, t0, over=0.6, amp=15.0, back=None):
    """Its plates stand open one after another from its shins to its crown, and shut in the same order from `back`."""
    for i, b in enumerate(PLATES):
        at = t0 + over * i / len(PLATES)
        w = snap(t, at, 0.06, 0.2) * (1 - sst((back if back is not None else t0 + 0.5) + over * i / len(PLATES), (back if back is not None else t0 + 0.5) + 0.12 + over * i / len(PLATES), t))
        rot(p, b, (-amp if b not in ("plate_back", "plate_head") else amp) * w, 0, 0)
    return p


def bar_way(t):
    """Somebody. It shifts back; one foot comes down in front of it like a stone let go, and the slab swings out to the side as far as it
    reaches and stops there: this far. The other hand stands up flat before you. It holds that. It puts itself back in three cracks."""
    p = {}
    wind = held(t, 0.05, 0.35, 0.42, 0.56)
    k = crack(t, 0.55, 0.12) * (1 - (0.4 * crack(t, 2.6, 0.08) + 0.35 * crack(t, 2.9, 0.08) + 0.25 * crack(t, 3.2, 0.08)))
    palm = crack(t, 0.95, 0.06) * (1 - crack(t, 2.6, 0.12))
    step = crack(t, 0.5, 0.1) * (1 - crack(t, 3.2, 0.12))
    pos(p, "pelvis", 0, -1.2 * wind - 3.0 * step, 3.0 * wind - 3.4 * step)
    rot(p, "pelvis", 0, 4 * k)
    rot(p, "torso", -7 * wind + 8 * k, -16 * wind + 8 * k)
    rot(p, "chest", -5 * wind + 6 * k, -16 * wind + 8 * k)
    rot(p, "neck", 8 * k, -10 * k)
    rot(p, "head", 6 * k, -6 * k, 6 * k)
    rot(p, "upper_arm_right", -36 * wind - 12 * k, 0, -10 * wind + 84 * k)
    rot(p, "forearm_right", -60 * wind - 4 * k, -50 * wind, 0)
    rot(p, "upper_arm_left", 14 * wind - 92 * palm, 10 * palm, 0)
    rot(p, "forearm_left", -20 * wind - 14 * palm)
    rot(p, "hand_left", -66 * palm)
    rot(p, "tabard_front", -14 * step)
    rot(p, "tabard_back", 10 * step)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 3.0 * snap(t, 0.62 + 0.04 * i, 0.06) * (1 - sst(2.6 + 0.05 * i, 2.8 + 0.05 * i, t)), 0)
    plates(p, t, 0.62, 0.3, 14.0, 2.6)
    for t0, a in ((0.64, 1.6), (1.0, 0.8), (2.64, 0.8), (2.94, 0.7), (3.26, 1.2)):
        jolt(p, t, t0, a)
    return p


def bar_way_feet(t):
    s = crack(t, 0.5, 0.1) * (1 - crack(t, 3.2, 0.12))
    return {0: (1.0 * s, 4.0 * (arc(t, 0.4, 0.6) + arc(t, 3.14, 3.34)), -8.0 * s)}


def knee_salute(t):
    """To one who bows: it had a salute for that, when there were people to have one. It draws the slab in across its chest; goes down on
    one knee, in two drops, and sets the slab on end before it; its head goes down over it, and its crown with it. A long time."""
    p = {}
    arm = crack(t, 0.15, 0.1)
    d = 0.45 * crack(t, 0.75, 0.12) + 0.55 * crack(t, 1.15, 0.12)
    up = 0.5 * crack(t, 3.35, 0.14) + 0.5 * crack(t, 3.75, 0.14)
    k = d * (1 - up)
    set_ = crack(t, 1.18, 0.1) * (1 - crack(t, 3.3, 0.1))
    arm *= (1 - 0.8 * set_) * (1 - crack(t, 3.75, 0.2))
    bow = crack(t, 1.65, 0.16) * (1 - crack(t, 2.95, 0.16))
    pos(p, "pelvis", 0, -12.0 * k, 3.0 * k)
    rot(p, "pelvis", 6 * k)
    rot(p, "torso", 9 * k + 13 * bow, -5 * arm)
    rot(p, "chest", 6 * k + 14 * bow, -5 * arm)
    rot(p, "neck", 12 * bow)
    rot(p, "head", 8 * bow, 0, 12 * bow)
    rot(p, "halo", 12 * bow)
    rot(p, "upper_arm_right", -50 * arm - 58 * set_, 0, -4 * arm - 14 * set_)
    rot(p, "forearm_right", -72 * arm + 30 * set_, -62 * arm, 0)
    rot(p, "upper_arm_left", -44 * k, 0, -6 * k)
    rot(p, "forearm_left", -46 * k, 0, 30 * k)
    rot(p, "tabard_front", -52 * k)
    rot(p, "tabard_back", 14 * k)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, -3.0 * crack(t, 1.75 + 0.06 * i) * (1 - crack(t, 3.0 + 0.05 * i)), 0)
    plates(p, t, 1.75, 0.5, 11.0, 2.5)
    for t0, a in ((0.25, 0.7), (0.87, 1.0), (1.28, 1.7), (1.82, 0.6), (3.0, 0.6), (3.5, 0.9), (3.9, 1.1)):
        jolt(p, t, t0, a)
    return p


def knee_salute_feet(t):
    d = 0.45 * crack(t, 0.75, 0.12) + 0.55 * crack(t, 1.15, 0.12)
    k = d * (1 - 0.5 * crack(t, 3.35, 0.14) - 0.5 * crack(t, 3.75, 0.14))
    return {0: (0, 1.0 * k, 7.5 * k), 1: (0, 0, -3.0 * k)}


def stoop_look(t):
    """You have stood by it a good while. It comes down to you, all that height of it, a crack at a time, until its set face is level with
    yours; and looks, from one side, and from the other; each plate on it opens and shuts. Then it is up there again."""
    p = {}
    k = 0.35 * crack(t, 0.2, 0.1) + 0.35 * crack(t, 0.55, 0.1) + 0.3 * crack(t, 0.9, 0.1)
    k *= 1 - 0.5 * crack(t, 3.35, 0.12) - 0.5 * crack(t, 3.7, 0.12)
    way = (crack(t, 1.35, 0.06) - 2 * crack(t, 2.1, 0.06) + crack(t, 2.9, 0.06)) * k
    pos(p, "pelvis", 1.6 * way, -5.0 * k, 5.0 * k)
    rot(p, "pelvis", 12 * k)
    rot(p, "torso", 27 * k, 7 * way)
    rot(p, "chest", 25 * k, 9 * way)
    rot(p, "neck", -14 * k, 12 * way, 0)
    rot(p, "head", -16 * k, 12 * way, 17 * way)
    rot(p, "halo", -14 * k)
    rot(p, "upper_arm_right", -20 * k, 0, 8 * k)
    rot(p, "forearm_right", -16 * k)
    rot(p, "upper_arm_left", 16 * k, 0, -20 * k)
    rot(p, "forearm_left", -50 * k)
    rot(p, "tabard_front", -58 * k)
    rot(p, "tabard_back", 4 * k)
    plates(p, t, 1.4, 1.0, 13.0, 1.8)
    for t0, a in ((0.3, 0.9), (0.65, 0.9), (1.0, 1.0), (1.4, 0.8), (2.15, 1.0), (2.95, 0.7), (3.45, 1.0), (3.8, 1.2)):
        jolt(p, t, t0, a)
    return p


def reach_kin(t):
    """What it has before it was one of its own. The slab comes up across its chest and it bows over it; no one bows. So it lets the slab
    hang, and the other arm goes out, a crack at a time, to that face; stops short of it, open, shaking; shuts; and comes back."""
    p = {}
    arm = crack(t, 0.2, 0.1) * (1 - crack(t, 1.85, 0.2))
    bow = crack(t, 0.6, 0.12) * (1 - crack(t, 1.45, 0.14))
    out = (0.5 * crack(t, 2.3, 0.12) + 0.3 * crack(t, 2.75, 0.1) + 0.2 * crack(t, 3.1, 0.1)) * (1 - crack(t, 4.5, 0.3))
    sh = buzz(t, 11, 3.2, 3.4, 4.0, 4.15)
    fist = crack(t, 4.15, 0.08) * (1 - sst(4.9, 5.2, t))
    pos(p, "pelvis", 0, -1.6 * bow - 1.6 * out, 1.4 * bow - 3.0 * out)
    rot(p, "pelvis", 4 * bow)
    rot(p, "torso", 17 * bow + 8 * out, -6 * arm + 13 * out)
    rot(p, "chest", 17 * bow + 6 * out, -6 * arm + 15 * out)
    rot(p, "neck", 12 * bow + 5 * out, -14 * out)
    rot(p, "head", 4 * bow, -9 * out, 14 * out)
    rot(p, "upper_arm_right", -48 * arm + 14 * out, 0, -6 * arm + 4 * out)
    rot(p, "forearm_right", -72 * arm, -62 * arm)
    rot(p, "upper_arm_left", 12 * arm - 96 * out, 0, -8 * arm + 6 * out)
    rot(p, "forearm_left", -10 * arm + 6 * out + 1.4 * sh)
    rot(p, "hand_left", -26 * out + 4 * sh + 80 * fist)
    rot(p, "tabard_front", -18 * bow - 8 * out)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 2.4 * snap(t, 3.15 + 0.05 * i, 0.06) * (1 - sst(4.15 + 0.04 * i, 4.3 + 0.04 * i, t)), 0)
    plates(p, t, 3.0, 0.4, 16.0, 4.1)
    for t0, a in ((0.3, 0.9), (0.72, 1.0), (1.59, 0.8), (2.42, 0.7), (2.85, 0.7), (3.2, 0.8), (4.23, 1.0), (4.8, 1.0)):
        jolt(p, t, t0, a)
    return p


def half_salute(t):
    """The Peeled, saluted. Its right arm knows something: it jerks up across its chest, and falls off; and again, and hangs there half way,
    shaking; it looks at the arm. The head goes over on its side. Then all of it comes loose at once, and it holds itself together."""
    p = {}
    one = snap(t, 0.45, 0.1, 0.3) * (1 - sst(0.72, 0.84, t))
    two = snap(t, 1.15, 0.12, 0.25) * (1 - sst(2.5, 2.62, t))
    a = 0.55 * one + two
    look = held(t, 1.45, 1.75, 2.35, 2.55)
    sh = buzz(t, 9, 1.3, 1.6, 2.3, 2.5)
    c = snap(t, 2.6, 0.14, 0.2) * (1 - sst(3.8, 4.5, t))
    j = buzz(t, 10, 2.6, 2.7, 3.3, 3.8)
    pos(p, "pelvis", 0.8 * a, -0.6 * a - 4.0 * c, 1.0 * a + 2.0 * c)
    rot(p, "pelvis", 0, 0, 3 * one)
    rot(p, "torso", -7 * a + 26 * c, -8 * a + 2.5 * j, -5 * a + 2 * j)
    rot(p, "neck", -5 * a + 8 * c, 8 * look)
    rot(p, "head", 8 * a + 16 * look + 14 * c, 20 * look + 7 * j, 24 * look - 18 * c + 6 * j)
    rot(p, "jaw", 14 * two * (1 - c) + 20 * c)
    rot(p, "upper_arm_right", -58 * a - 34 * c, 0, -5 * a - 6 * c)
    rot(p, "forearm_right", -98 * a + 3 * sh - 78 * c, -50 * a - 30 * c, 0)
    rot(p, "hand_right", 16 * sh * 0.4 - 12 * a)
    rot(p, "upper_arm_left", 12 * a - 40 * c, 0, -9 * a + 8 * c)
    rot(p, "forearm_left", -10 * a - 82 * c, 36 * c, 0)
    for i in range(1, 6):
        fly = arc(t, 2.6 + 0.04 * i, 3.3 + 0.05 * i)
        pos(p, "flake_%d" % i, (1.6 if i % 2 else -1.6) * fly, 1.8 * fly, -1.2 * fly)
    for i in range(1, 5):
        rot(p, "peel_back_%d" % i, 26 * c + 9 * j * (1 if i % 2 else -1) + 8 * two)
    for b in ("peel_head", "peel_arm_right", "peel_upper_arm_left", "peel_forearm_right"):
        rot(p, b, 10 * j, 0, 12 * c)
    return p


def custodian():
    m = Steps("custodian", "idle", legs=[[("thigh_" + s, (0, 2)), ("shin_" + s, (0,)), ("foot_" + s, (0, 1, 2))] for s in ("right", "left")])
    m.slab = True
    write("custodian", {
        "bar_way": m.once(3.6, bar_way, fps=40, feet=bar_way_feet), "knee_salute": m.once(4.3, knee_salute, fps=36, feet=knee_salute_feet),
        "stoop_look": m.once(4.1, stoop_look, fps=36), "reach_kin": m.once(5.3, reach_kin, fps=36)})
    q = Moments("peeled", "idle", legs=[[("thigh_" + s, (0, 2)), ("shin_" + s, (0,))] for s in ("right", "left")])
    write("peeled", {"half_salute": q.once(4.6, half_salute, fps=36)})


if __name__ == "__main__":
    for name in sys.argv[1:] or ("yoked", "wick", "stilled", "shellless", "shellward", "custodian"):
        globals()[name if name != "shellward" else "ward"]()
