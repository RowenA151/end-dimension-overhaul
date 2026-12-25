#!/usr/bin/env python3
"""What the End's small life does about a player, and at its meetings (alive/antic/SmallAntics, alive/Encounters, alive/FarMeetings):
the Scutter (and its Gale and Hushed kin, on the same clips), the Shardmole (and the Storm one) and the Chorus Moth, and how those
they meet answer them (a clip of a Grazer, Brewer, Wick, Stilled, Yoked, Tear Frog and Puffwisp).

Every clip is a pose function over the first pose of the creature's idle: it gathers itself the other way, goes fast, goes past the
mark, holds, and comes back soft. Feet on the ground stay on their spots (IK); nothing goes through the floor (it is lifted).
A pose may say more under "_": free {leg: (weight, {bone: rotation})}, off {leg: (x, y, z)} and gap (px the body keeps off the floor).

Run after the creatures' own scripts:  OPENBLAS_NUM_THREADS=1 python3 scripts/models/small_antics.py [model[:clip,clip] ...]
"""
import math
import sys

import numpy as np

from animcheck import corners
from animlib import thin, write
from moments import Moments, REST, arc, snap
from posekit import TAU, arrive, clip, merge, pos, rot, scl, settle, ss, sst, window
from clipends import pin

SIDES = (("l", 1), ("r", -1))


def held(t, a, b, c, d):
    """0 -> 1 over a..b, held, back over c..d, soft at all four."""
    return sst(a, b, t) * (1 - sst(c, d, t))


def fall(t, a, b):
    """0 -> 1 over a..b, faster and faster: something let drop."""
    return 0.0 if t <= a else 1.0 if t >= b else ((t - a) / (b - a)) ** 2


def drop(t, a, b, c, d):
    """Up over a..b, held, let fall over c..d."""
    return arrive(t, a, b, 0.14, 2.2, 5.0) * (1 - fall(t, c, d))


def shake(t, rate, a, b, c, d, lag=0.0):
    return math.sin(TAU * rate * (t - lag)) * window(t - lag, a, b, c, d)


class Stage(Moments):
    """Moments, with legs that may let go of the ground, a floor, and a body that turns about any point of itself."""

    def __init__(self, model, idle="idle", legs=(), solid=(), gap=0.2, flat=False, loose=(), slide=0.0, feelers=()):
        super().__init__(model, idle, legs)
        self.solid = [(b, corners(self.rig.bones[b])) for b in solid if self.rig.bones[b].get("cubes")]
        self.loose = [(b, corners(self.rig.bones[b])) for b in loose]  # what may touch the ground but not go into it: only told
        self.gap, self.slide, self.feelers = gap, slide, feelers
        if flat:  # broad hands and feet: three points of each, so they lie flat
            mats = self.mats(self.start)
            self.points, self.feet = [], []
            for leg in legs:
                c = corners(self.rig.bones[leg[-1][0]])
                lo, hi = c.min(1), c.max(1)
                pts = np.array([(lo[0], lo[1], lo[2], 1), (hi[0], lo[1], lo[2], 1), ((lo[0] + hi[0]) / 2, lo[1], hi[2], 1)]).T
                self.points.append(pts)
                self.feet.append((mats[leg[-1][0]] @ pts)[:3].copy())
        self.home = [f.copy() for f in self.feet]

    def about(self, p, bone, point, x=0.0, y=0.0, z=0.0):
        """Turns `bone` in the pose p about `point` (geo px, x to its left) and not about its own pivot."""
        q = np.array([-point[0], point[1], point[2], 1.0])
        at = (self.rig.local(bone, (x, y, z)) @ q)[:3]
        rot(p, bone, x, y, z)
        pos(p, bone, at[0] - q[0], q[1] - at[1], q[2] - at[2])

    def keep_out(self, p, base):
        """Raises a feeler just so far that its tip lies on the ground instead of in it."""
        ends = [(b, c) for b, c in self.loose if b.startswith(base)]
        r = p.setdefault(base, {}).setdefault("rotation", [0.0, 0.0, 0.0])
        x = r[0]

        def low(by):
            r[0] = x - by
            m = self.mats(p)
            return min((m[b] @ c)[1].min() for b, c in ends)
        a, b = 0.0, 60.0
        if low(0.0) >= 0.1 or low(b) < 0.1:
            r[0] = x
            return
        for _ in range(9):
            a, b = (a, (a + b) / 2) if low((a + b) / 2) >= 0.1 else ((a + b) / 2, b)
        r[0] = x - b

    def make(self, length, fn, fps=30, loop=False, ease=0.12, start=None, end=None):
        warm = [[self.start.get(b, {}).get("rotation", REST["rotation"])[a] for b, axes in leg for a in axes] for leg in self.legs]
        miss, seen = [0.0], []

        def f(t):
            p = fn(t)
            more = p.pop("_", {})
            p = merge(self.start, p)
            if self.solid:
                m = self.mats(p)
                low = min((m[b] @ c)[1].min() for b, c in self.solid)
                gap = more.get("gap", self.gap)
                pos(p, "root", 0, 0.1 * math.log(1 + math.exp(min(60.0, (gap - low) / 0.1))), 0)
            if self.legs:
                for k in range(len(self.legs)):
                    o = more.get("off", {}).get(k, (0, 0, 0))
                    self.feet[k] = self.home[k] + np.array([[-o[0]], [o[1]], [o[2]]])
                self.plant(p, warm)
                m = self.mats(p)
                for k, leg in enumerate(self.legs):
                    w, to = more.get("free", {}).get(k, (0.0, {}))
                    if w < 0.02:
                        miss[0] = max(miss[0], float(np.linalg.norm((m[leg[-1][0]] @ self.points[k])[:3] - self.feet[k], axis=0).max()) - self.slide)
                    for b, _ in leg:
                        if w > 0 and b in to:
                            r = p.setdefault(b, {}).setdefault("rotation", [0.0, 0.0, 0.0])
                            p[b]["rotation"] = [x + (y - x) * w for x, y in zip(r, to[b])]
                    if self.slide:  # a short limb comes a little way out of the fur for the length it lacks
                        gapv = (self.feet[k] - (m[leg[-1][0]] @ self.points[k])[:3]).mean(1)
                        d = np.linalg.solve(m[self.rig.bones[leg[0][0]]["parent"]][:3, :3], gapv) * (1 - w)
                        d *= min(1.0, self.slide / max(1e-6, float(np.linalg.norm(d))))
                        pos(p, leg[0][0], -d[0], d[1], d[2])
            if more.get("gap", 0) > -1:
                for base in self.feelers:
                    self.keep_out(p, base)
            seen.append((t, p))
            return p
        c = clip(length, f, loop=loop, fps=fps)
        idle = {"bones": {b: {ch: {"0.0": {"post": {"vector": list(v)}}} for ch, v in chans.items()} for b, chans in self.start.items()}}
        if loop is not True:
            c = pin(c, start or idle, end or idle, ease)
        self.missed = miss[0]
        self.low = min(((self.mats(p)[b] @ c)[1].min(), b, round(t, 2)) for t, p in seen for b, c in self.loose) if self.loose else (0, "", 0)
        return thin(c)


# ================================================================ the Scutter: a plated back that bends, and two feelers it thinks with
SC_LEGS = [[(f"leg_{i}_{s}", (1, 2)), (f"shin_{i}_{s}", (2,))] for i in range(3) for s, _ in SIDES]  # 0 1 front, 2 3 middle, 4 5 hind
SHELL = [f"plate_{i}" for i in range(7)] + ["head", "tail"]
HIND, FORE = (0, 1.7, 4.9), (0, 1.7, -4.9)
SCUTTER = None


def bend(p, up=0.0, side=0.0, tail=0.0, wag=0.0):
    """The front bent up, or to its right, and the tail end bent up or wagged: spread over the plates, more toward the ends."""
    for b, w in (("plate_2", 0.24), ("plate_1", 0.34), ("plate_0", 0.42)):
        rot(p, b, -up * w, side * w, 0)
    for b, w in (("plate_4", 0.16), ("plate_5", 0.24), ("plate_6", 0.3), ("tail", 0.3)):
        rot(p, b, tail * w, wag * w, 0)


def feeler(p, s, lift=0.0, out=0.0, tip=0.0, tipout=0.0):
    """One feeler raised, spread outward, its tip raised."""
    k = 1 if s == "l" else -1
    rot(p, "antenna_" + s, -lift, -k * out, 0)
    rot(p, f"antenna_{s}_tip", -tip, -k * tipout, 0)


def jaws(p, open_):
    for s, k in SIDES:
        rot(p, "mandible_" + s, 0, -24 * k * open_, 0)


def sc_eyes(p, shut=0.0, wide=0.0, only=("left", "right")):
    for s in only:
        scl(p, "eye_" + s, 1 + 0.15 * wide, (1 - 0.9 * max(0.0, min(1.0, shut))) * (1 + 0.35 * wide), 1)


def paw(k, t, w, wide=1.0):
    """A leg held in the air, working: weight and angles."""
    i, s = k // 2, SIDES[k % 2]
    g = s[1]
    ph = 1.9 * i + (0 if g > 0 else 2.4)
    return w, {f"leg_{i}_{s[0]}": [0, -14 + 26 * math.sin(TAU * t / 0.42 + ph), g * (-26 * wide + 12 * math.sin(TAU * t / 0.42 + ph + 1))],
               f"shin_{i}_{s[0]}": [0, 0, g * (34 + 16 * math.sin(TAU * t / 0.42 + ph + 0.6))]}


def tuck(k, w):
    i, (s, g) = k // 2, SIDES[k % 2]
    return w, {f"leg_{i}_{s}": [0, 0, g * 62], f"shin_{i}_{s}": [0, 0, g * 70]}


def rear_notice(t):
    """Somebody. It sinks back on itself, then stands bolt upright on its hindmost legs with four legs pawing and both feelers flung out,
    smells them from one side, then the other, and drops flat again so that the dust jumps."""
    p = {}
    c = window(t, 0.0, 0.2, 0.24, 0.42)
    k = drop(t, 0.24, 0.52, 1.86, 2.06)
    hit = settle(t, 2.06, 1.0, 3.2, 6.0)
    side = (-1 * held(t, 0.72, 0.9, 1.12, 1.32) + held(t, 1.12, 1.34, 1.66, 1.86))
    SCUTTER.about(p, "body", HIND, -46 * k + 7 * c + 3 * hit, 7 * side * k, 0)
    pos(p, "root", 0, -1.0 * c - 0.9 * abs(hit), 1.6 * c)
    bend(p, 40 * k - 14 * c, 22 * side, 52 * k + 10 * hit)
    rot(p, "head", 34 * k + 10 * c - 12 * hit, 26 * side, -12 * side)
    for s, g in SIDES:
        lag = 0.07 if g > 0 else 0.13
        kk = drop(t - lag, 0.24, 0.5, 1.86, 2.08)
        cir = math.sin(TAU * t / 0.55 + g) * kk
        feeler(p, s, 52 * kk - 34 * window(t - lag, 0.0, 0.18, 0.24, 0.4) - 30 * settle(t - lag, 2.04, 1, 2.6, 5) + 13 * cir, 26 * kk + 14 * math.cos(TAU * t / 0.55 + g) * kk,
               26 * kk + 20 * math.sin(TAU * t / 0.55 + g - 1.1) * kk, 10 * kk)
    jaws(p, 0.6 * k * abs(math.sin(TAU * t / 0.5)))
    sc_eyes(p, 0.9 * window(t, 2.04, 2.1, 2.16, 2.34), 1.0 * k)
    p["_"] = {"free": {q: paw(q, t, sst(0.3, 0.42, t) * (1 - sst(1.95, 2.08, t))) for q in range(4)}}
    return p


def bow_greet(t):
    """The bow given back: down on its front until its chin is on the ground and its tail stands up behind, both feelers laid out flat
    before it; it drums with them on the ground, left, right, both, and gets up."""
    p = {}
    pre = window(t, 0.0, 0.2, 0.24, 0.44)
    k = arrive(t, 0.24, 0.55, 0.12, 2.0, 5.0) * (1 - sst(2.1, 2.62, t))
    SCUTTER.about(p, "body", FORE, 11 * k - 13 * pre)
    pos(p, "root", 0, 0, -1.2 * k + 1.2 * pre)
    bend(p, -30 * k + 16 * pre, 0, 86 * k - 14 * pre, 16 * shake(t, 3.4, 0.7, 0.9, 1.9, 2.1))
    rot(p, "head", 4 * k - 8 * pre)
    taps = ((1.0, 1), (1.24, -1), (1.48, 1), (1.6, -1), (1.84, 0))
    for s, g in SIDES:
        up = sum(arc(t, a - 0.17, a + 0.02) for a, who in taps if who in (0, g))
        feeler(p, s, -31 * k + 30 * pre + 40 * up, 10 * k, 24 * k * (1 - 0.6 * up) + 14 * pre - 34 * up)
        rot(p, "uropod_" + s, 0, -g * 26 * k, 0)
    knock = sum(settle(t, a + 0.02, 1.0, 5, 12) for a, _ in taps)
    rot(p, "head", 5 * knock)
    sc_eyes(p, 0.95 * held(t, 0.5, 0.7, 2.0, 2.3))
    p["_"] = {"gap": 0.05}
    return p


def clamp_peek(t):
    """Stared at, it is a stone: flat on the ground, legs in, feelers folded along its back, nothing moves. After a while one feeler comes
    up, looks round, and lies down again; then an eye; then all of it, with a shake."""
    p = {}
    pre = window(t, 0.0, 0.1, 0.12, 0.2)
    k = arrive(t, 0.12, 0.26, 0.05, 4, 8) * (1 - sst(2.86, 3.14, t))
    one = held(t, 1.2, 1.5, 1.95, 2.05)
    face = arrive(t, 2.2, 2.42, 0.1, 2.0, 6) * (1 - sst(2.9, 3.2, t))
    pos(p, "root", 0, 1.6 * pre - 2.6 * k, 0)
    bend(p, -20 * k + 30 * face + 10 * pre, 0, -26 * k * (1 - 0.4 * face))
    rot(p, "head", 20 * k - 14 * face, 20 * face * math.sin(TAU * (t - 2.3) / 0.9) * (t < 3.0), 0)
    quake = [3.4 * shake(t, 8, 3.02, 3.1, 3.25, 3.42, 0.02 * i) for i in range(9)]
    for i in range(7):
        rot(p, f"plate_{i}", 0, quake[i], (4 if i == 3 else 1) * quake[i])
    for s, g in SIDES:
        mine = one if g > 0 else 0.0
        w = k * (1 - max(mine, 0.8 * face))
        feeler(p, s, -26 * w, 84 * w, 10 * w, 62 * w)  # laid back along its sides
        feeler(p, s, 44 * mine + 26 * face + 26 * pre, 34 * mine * math.sin(TAU * (t - 1.35) / 0.62), 22 * mine * math.sin(TAU * (t - 1.5) / 0.62) + 14 * face)
        rot(p, "uropod_" + s, 0, g * 16 * k, 0)
    sc_eyes(p, 0.98 * k * (1 - face), 0.9 * face)
    p["_"] = {"gap": 0.2 - 0.18 * k, "free": {q: tuck(q, 0.9 * sst(0.1, 0.22, t) * (1 - sst(2.84, 3.06, t))) for q in range(6)}}
    return p


def fruit_taste(t):
    """What it eats, up there in a hand. It climbs up nothing, higher than it can hold, feelers down on the thing from both sides, jaws
    going; sways, falls short, tries again; and comes down with its feelers still up there."""
    p = {}
    pre = window(t, 0.0, 0.18, 0.22, 0.4)
    k = arrive(t, 0.22, 0.6, 0.1, 1.7, 4) * (1 - sst(2.5, 2.9, t))
    more = held(t, 1.0, 1.25, 1.45, 1.62) + 1.15 * held(t, 1.75, 2.0, 2.3, 2.5)
    side = math.sin(TAU * t / 1.15) * k
    SCUTTER.about(p, "body", HIND, -(44 + 11 * more) * k + 8 * pre, 5 * side, 7 * side)
    pos(p, "root", 0, -0.8 * pre, 1.4 * pre - 1.2 * more * k)
    bend(p, 30 * k + 14 * more * k - 12 * pre, 10 * side, 58 * k)
    rot(p, "head", 24 * k - 12 * more * k, 6 * side, 10 * side)
    for s, g in SIDES:
        pat = max(0.0, math.sin(TAU * t / 0.36 + (0 if g > 0 else math.pi))) * k
        feeler(p, s, 30 * k + 18 * more * k - 22 * pat - 20 * pre, -30 * k * (0.5 + 0.5 * more), -34 * k - 16 * pat, -14 * k)
    jaws(p, (0.35 + 0.65 * abs(math.sin(TAU * t / 0.24))) * k)
    sc_eyes(p, 0, 0.9 * k)
    p["_"] = {"free": {q: paw(q, t * 0.8, sst(0.3, 0.45, t) * (1 - sst(2.66, 2.84, t)), 0.5) for q in range(4)}}
    return p


SLAPS = (0.42, 0.86, 1.3)


def tail_rattle(t):
    """The ground thumps. It feels that in its feet, and thumps back: its whole tail end goes up and comes down flat, three times."""
    p = {}
    e = held(t, 0.0, 0.16, 1.6, 2.1)
    up = 0.0
    for i, a in enumerate(SLAPS):
        s = a - (0.32 if i == 0 else 0.3)
        up += sst(s, a - 0.09, t) * (1 - fall(t, a - 0.08, a))
    hit = sum(settle(t, a, 1.0, 4.5, 9) for a in SLAPS)
    SCUTTER.about(p, "body", FORE, 13 * up - 4 * hit)
    pos(p, "root", 0, 0, -0.8 * e + 0.6 * hit)
    bend(p, -10 * up + 13 * hit + 8 * e, 0, 104 * up - 22 * hit)
    rot(p, "head", -8 * e - 13 * hit + 4 * up, 15 * held(t, 1.4, 1.62, 1.85, 2.15), 0)
    for s, g in SIDES:
        feeler(p, s, 10 * e + 26 * hit + 22 * held(t, 1.42, 1.62, 1.8, 2.15), 26 * e, 24 * hit)
        rot(p, "uropod_" + s, 0, -g * 34 * up, 0)
    sc_eyes(p, 0.9 * sum(window(t, a - 0.06, a, a + 0.03, a + 0.13) for a in SLAPS), 0.5 * e)
    p["_"] = {"gap": 0.05}
    return p


def gust_sail(t):
    """The Gale one: it goes up on its toes with its sails out, and the air has it at once: it rolls to one side and the other like a boat,
    its front comes off the ground, and it hangs on by its hind claws until the gust lets go."""
    p = {}
    pre = window(t, 0.0, 0.2, 0.24, 0.4)
    k = arrive(t, 0.24, 0.5, 0.1, 2, 5) * (1 - sst(2.0, 2.5, t))
    lift = arrive(t, 0.9, 1.2, 0.16, 1.8, 3) * (1 - fall(t, 1.85, 2.02))
    roll = math.sin(TAU * (t - 0.24) / 0.8) * k
    hit = settle(t, 2.02, 1, 3.2, 6)
    SCUTTER.about(p, "body", HIND, -34 * lift + 3 * hit, 6 * roll * lift, 15 * roll)
    pos(p, "root", 0.8 * roll, 1.2 * k * (1 - lift) - 1.0 * pre - 0.8 * abs(hit), 1.6 * lift)
    bend(p, 26 * lift - 8 * k, -10 * roll, 40 * lift + 12 * k)
    for i in range(7):  # the sails fill, one behind the other
        rot(p, f"plate_{i}", 0, 0, 3.0 * math.sin(TAU * (t - 0.24) / 0.8 - 0.5 * i) * k)
    rot(p, "head", 22 * lift + 9 * k - 8 * hit, 8 * roll, -12 * roll)
    for s, g in SIDES:
        feeler(p, s, 30 * k + 30 * lift + 9 * math.sin(TAU * t / 0.21 + g) * k, 20 * k - 24 * lift, 34 * k + 14 * math.sin(TAU * t / 0.21 + g - 1) * k)
        rot(p, "uropod_" + s, 0, -g * 24 * k, 0)
    sc_eyes(p, 0.75 * lift)
    w = sst(0.95, 1.08, t) * (1 - sst(1.92, 2.04, t))
    p["_"] = {"free": {q: paw(q, t, w) for q in range(4)}}
    return p


def hop_unfurl(t):
    """The Gale one's bow: it lets itself down, springs, and hangs in the air with every leg out and its back hollow like a leaf, rocking
    down until it stands where it stood. (The leap itself is the game's.)"""
    p = {}
    pre = window(t, 0.0, 0.3, 0.38, 0.48)
    air = sst(0.42, 0.56, t) * (1 - sst(1.35, 1.6, t))
    hit = settle(t, 1.6, 1, 2.8, 5)
    roll = math.sin(TAU * (t - 0.42) / 0.75) * air
    pos(p, "root", 0, -1.6 * pre - 0.9 * abs(hit), 0)
    rot(p, "body", 7 * pre - 8 * air, 0, 20 * roll)
    bend(p, -12 * pre + 26 * air - 10 * hit, 8 * roll, 34 * air - 10 * pre)
    rot(p, "head", -6 * air + 12 * pre, 0, -14 * roll)
    for s, g in SIDES:
        feeler(p, s, -14 * pre + 34 * air + 22 * hit, 40 * air, 20 * air)
        rot(p, "uropod_" + s, 0, -g * 32 * air, 0)
    sc_eyes(p, 0.8 * pre, 0.8 * air)
    out = {}
    for q in range(6):
        i, (s, g) = q // 2, SIDES[q % 2]
        out[q] = (air, {f"leg_{i}_{s}": [0, (i - 1) * g * 24, g * (-30 + 7 * math.sin(TAU * t / 0.3 + q))], f"shin_{i}_{s}": [0, 0, g * -42]})
    p["_"] = {"free": out, "gap": 0.1}
    return p


def ground_listen(t):
    """The Hushed one has no eyes for anybody. It stops, goes down, and lays both long feelers on the ground like two hands; then one of them
    rises and swings round until it has found where they stand, and stays there."""
    p = {}
    k = held(t, 0.05, 0.4, 2.5, 3.1)
    find = arrive(t, 1.15, 1.6, 0.25, 1.4, 3.0) * (1 - sst(2.55, 3.0, t))
    pos(p, "root", 0, -1.1 * k, 0.8 * k - 1.6 * find)
    SCUTTER.about(p, "body", HIND, 5 * k - 13 * find)
    bend(p, -22 * k + 42 * find, 12 * k * (1 - find), 16 * k)
    rot(p, "head", 8 * k - 8 * find, 14 * k * (1 - find), 20 * k * (1 - find))
    feeler(p, "r", -36 * k + 7 * shake(t, 5.5, 0.6, 0.65, 0.95, 1.05) + 14 * find, 34 * k - 14 * find, 32 * k)
    feeler(p, "l", -36 * k * (1 - find) + 40 * find + 7 * shake(t, 5.5, 0.72, 0.8, 1.0, 1.1), 40 * k - 48 * find + 16 * math.sin(TAU * (t - 1.2) / 0.7) * window(t, 1.2, 1.35, 1.5, 2.0),
           32 * k - 40 * find)
    jaws(p, 0.5 * window(t, 1.9, 2.0, 2.2, 2.4))
    paws = held(t, 1.3, 1.5, 2.4, 2.7)
    p["_"] = {"gap": 0.05, "off": {0: (0, 2.6 * paws, -1.6 * paws)}}
    return p


def feeler_greet(t):
    """The Hushed one's bow: both feelers go up and over in two great arcs, cross, and are laid down one on the other before it; its head
    goes down on them."""
    p = {}
    up = held(t, 0.05, 0.45, 0.75, 1.15)
    k = arrive(t, 0.95, 1.35, 0.08, 1.6, 4) * (1 - sst(2.3, 2.9, t))
    SCUTTER.about(p, "body", HIND, -24 * up + 3 * k)
    bend(p, 34 * up - 28 * k, 0, 24 * up + 30 * k)
    pos(p, "root", 0, -0.7 * k, 0)
    rot(p, "head", 6 * up + 6 * k)
    for s, g in SIDES:
        lag = 0.0 if g > 0 else 0.12
        u = held(t - lag, 0.05, 0.45, 0.7, 1.1)
        d = arrive(t - lag, 0.9, 1.3, 0.08, 1.8, 4) * (1 - sst(2.3, 2.85, t - lag))
        feeler(p, s, 74 * u - 20 * d, 52 * u - 58 * d, 36 * u + 28 * d, 18 * u - 18 * d)
    p["_"] = {"gap": 0.05, "free": {q: paw(q, t * 0.6, 0.0) for q in ()}, "off": {0: (0, 1.8 * up, 0), 1: (0, 1.8 * up, 0)}}
    return p


def crumb_pick(t):
    """Under a Grazer, food comes from above: it stands up and snaps at one to the left, one to the right, and chews."""
    p = {}
    pre = window(t, 0.0, 0.16, 0.2, 0.34)
    k = arrive(t, 0.2, 0.46, 0.1, 2.2, 5) * (1 - sst(1.95, 2.35, t))
    a, b = snap(t, 0.78, 0.08, 0.2) * (1 - sst(1.0, 1.2, t)), snap(t, 1.34, 0.08, 0.2) * (1 - sst(1.55, 1.75, t))
    side = a - b
    SCUTTER.about(p, "body", HIND, -38 * k + 7 * pre - 9 * (a + b), 9 * side, 9 * side)
    pos(p, "root", 0, -0.8 * pre, 1.2 * pre)
    bend(p, 46 * k + 10 * (a + b) - 12 * pre, 34 * side, 46 * k)
    rot(p, "head", -6 * k - 14 * (a + b) + 22 * window(t, 1.6, 1.7, 1.95, 2.2), 26 * side, 14 * side)
    for s, g in SIDES:
        feeler(p, s, 28 * k - 30 * (a + b) + 9 * math.sin(TAU * t / 0.3 + g) * k, 26 * k, 16 * k)
    jaws(p, 1.2 * (window(t, 0.62, 0.76, 0.8, 0.88) + window(t, 1.18, 1.32, 1.36, 1.44)) + 0.7 * abs(math.sin(TAU * t / 0.18)) * window(t, 1.6, 1.7, 2.0, 2.2))
    sc_eyes(p, 0.9 * (a + b), 0.7 * k)
    p["_"] = {"free": {q: paw(q, t, sst(0.26, 0.4, t) * (1 - sst(2.08, 2.28, t)), 0.6) for q in range(4)}}
    return p


def lift_play(t):
    """Under a Puffwisp: down on its belly, tail end wagging, waiting for it; and as the lift comes (1.0 s) it is in the air with its legs
    going and turns slowly right over, and lets itself come down belly first with everything spread."""
    p = {}
    pre = held(t, 0.05, 0.3, 0.86, 0.98)
    air = sst(0.96, 1.1, t) * (1 - sst(2.7, 2.95, t))
    turn = sst(1.05, 2.45, t)
    wag = shake(t, 4.6, 0.25, 0.4, 0.8, 0.95)
    rot(p, "body", 10 * pre, 9 * wag, 0)
    if t > 0.96:  # over its own middle
        SCUTTER.about(p, "body", (0, 3.2, 0), 0, 0, 360 * turn)
    pos(p, "root", 0, -1.3 * pre, 1.0 * pre)
    bend(p, -14 * pre + 22 * air * math.sin(TAU * t / 1.3), -8 * wag, 46 * pre - 20 * air * math.sin(TAU * t / 1.3), 34 * wag)
    rot(p, "head", -12 * pre - 8 * air)
    for s, g in SIDES:
        feeler(p, s, 26 * pre + 26 * air * math.sin(TAU * t / 0.7 + g), 14 * pre + 30 * air, 22 * air)
        rot(p, "uropod_" + s, 0, -g * 26 * max(pre, air), 0)
    sc_eyes(p, 0, 0.9 * max(pre, air))
    p["_"] = {"gap": 0.05 if air < 0.05 else -9.0, "free": {q: paw(q, t, air) for q in range(6)}}
    return p


def lean_rub(t):
    """Against something big that keeps the wind off: it pushes its flank along it, back and forth, plates up, and lets itself down there."""
    p = {}
    e = held(t, 0.05, 0.4, 2.0, 2.5)
    s1 = math.sin(TAU * (t - 0.3) / 1.0) * e
    pos(p, "root", 0, 0.6 * e, -3.0 * s1)
    rot(p, "body", 0, 0, 19 * e + 6 * abs(s1))
    bend(p, 10 * e, 22 * e + 8 * s1, 14 * e, -22 * e + 8 * s1)
    for i in range(7):
        rot(p, f"plate_{i}", 2.5 * math.sin(TAU * (t - 0.3) / 0.5 - 0.7 * i) * e, 0, 0)
    rot(p, "head", -10 * e, 16 * e, 24 * e + 8 * s1)
    for s, g in SIDES:
        feeler(p, s, 12 * e - 16 * s1, (-24 if g < 0 else 24) * e, -14 * s1)
    sc_eyes(p, 0.92 * held(t, 0.3, 0.6, 1.9, 2.3))
    return p


def look_shake(t):
    """Set down again, or sat upon and done with: it bends back until it has all of that in sight, stays so, and then shakes itself from the head to the
    last plate."""
    p = {}
    pre = window(t, 0.0, 0.14, 0.18, 0.3)
    k = arrive(t, 0.18, 0.5, 0.1, 1.8, 4) * (1 - sst(1.1, 1.38, t))
    SCUTTER.about(p, "body", HIND, -26 * k + 5 * pre)
    q = [shake(t, 6.5, 1.36, 1.5, 1.95, 2.25, 0.035 * i) for i in range(9)]
    bend(p, 60 * k - 10 * pre, 0, 34 * k)
    for i in range(7):
        rot(p, f"plate_{i}", 0, 5 * q[1 + i], (15 if i == 3 else 3) * q[1 + i])
    rot(p, "head", -20 * k, 16 * q[0], 22 * q[0])
    rot(p, "tail", 14 * window(t, 1.8, 1.95, 2.1, 2.3), 16 * q[8], 0)
    pos(p, "root", 0, 0.9 * window(t, 1.36, 1.5, 1.95, 2.25), 0)
    for s, g in SIDES:
        feeler(p, s, 34 * k + 28 * q[1] - 16 * pre, 16 * k + 14 * abs(q[2]), 26 * k + 26 * q[3])
        rot(p, "uropod_" + s, 0, -g * 24 * abs(q[8]), 0)
    sc_eyes(p, 0.95 * window(t, 1.36, 1.46, 1.95, 2.15), 0.9 * k)
    p["_"] = {"free": {n: paw(n, t * 0.7, sst(0.24, 0.4, t) * (1 - sst(1.14, 1.3, t)), 0.7) for n in range(2)}}
    return p


def scutter():
    global SCUTTER
    SCUTTER = Stage("scutter", legs=SC_LEGS, solid=SHELL, loose=["antenna_l", "antenna_r", "antenna_l_tip", "antenna_r_tip"], slide=0.8, feelers=["antenna_l", "antenna_r"])
    return SCUTTER, {"rear_notice": (2.6, rear_notice), "bow_greet": (2.8, bow_greet), "clamp_peek": (3.5, clamp_peek), "fruit_taste": (3.0, fruit_taste),
                     "tail_rattle": (2.2, tail_rattle), "gust_sail": (2.6, gust_sail), "hop_unfurl": (2.3, hop_unfurl), "ground_listen": (3.2, ground_listen),
                     "feeler_greet": (3.0, feeler_greet), "crumb_pick": (2.4, crumb_pick), "lift_play": (3.0, lift_play), "lean_rub": (2.6, lean_rub),
                     "look_shake": (2.4, look_shake)}


# ================================================================ the Shardmole: heavy, half blind, all nose and spades, with a clump of crystal on its back
HIP, WRIST = (0, 2.6, 4.2), (0, 1.0, -4.0)
MOLE = None
MOLE_LEGS = [[(f"arm_{s}", (0, 2)), (f"claw_{s}", (0, 1, 2))] for s, _ in SIDES] + [[(f"hind_{s}", (0, 2)), (f"foot_{s}", (0, 1, 2))] for s, _ in SIDES]
ROWS = (3, 6, 1, 2, 5, 0, 4)  # its crystals from the tail to the neck


def hands(t, w, out=0.0, up=0.0, fold=0.0, l=0.0, r=0.0):
    """Both spades off the ground: held out before it, `up` lifted, `fold` turned in to its chest; l, r: one more than the other."""
    free = {}
    for k, (s, g) in enumerate(SIDES):
        more = l if g > 0 else r
        free[k] = (w, {"arm_" + s: [-52 * up - more, 0, g * (10 + 22 * out)], "claw_" + s: [30 * fold - 0.4 * more, -g * 40 * fold, -g * 20 * fold]})
    return free


def crystals(p, fn, tall=None):
    for i in range(7):
        x, z = fn(i)
        rot(p, f"crystal_{i}", x, 0, z)
        if tall:
            h = tall(i)
            scl(p, f"crystal_{i}", 1, h, 1)


def nose(p, t, w):
    """The star of its snout, working."""
    rot(p, "snout", 13 * math.sin(TAU * t / 0.23) * w, 9 * math.sin(TAU * t / 0.46) * w, 0)
    for s, g in SIDES:
        rot(p, "whisker_" + s, 0, -g * 20 * max(0.0, math.sin(TAU * t / 0.23 + 1)) * w, 0)


def lids(p, shut):
    for s, _ in SIDES:
        scl(p, "eye_" + s, 1, 1 - 0.92 * max(0.0, min(1.0, shut)), 1)


def ring(p, t, at, w=1.0):
    """A blow goes through its crystals from one to the next."""
    crystals(p, lambda i: (9 * w * settle(t, at + 0.02 * i, 1, 5.5, 5), 11 * w * settle(t, at + 0.02 * i, 1, 4.7, 5) * (1 if i % 2 else -1)))


def stand_scent(t):
    """It can't see who that is. It heaves its front off the ground and sits up, spades hanging, and draws in the air: high to one side, high
    to the other, and straight at them; then it lets itself fall on its hands, and the ground takes the blow."""
    p = {}
    pre = window(t, 0.0, 0.26, 0.3, 0.55)
    k = arrive(t, 0.3, 0.72, 0.09, 1.6, 4) * (1 - fall(t, 2.36, 2.6))
    hit = settle(t, 2.6, 1, 3, 6)
    side = -held(t, 0.85, 1.08, 1.3, 1.55) + held(t, 1.3, 1.58, 1.85, 2.05)
    MOLE.about(p, "body", HIP, -52 * k + 8 * pre + 5 * hit, 9 * side, 6 * side)
    pos(p, "root", 0, -0.7 * pre - 0.8 * abs(hit), 1.0 * pre)
    rot(p, "head", 26 * k - 10 * abs(side) + 12 * pre - 12 * hit, 32 * side, -14 * side)
    nose(p, t, held(t, 0.75, 0.9, 2.1, 2.3))
    rot(p, "jaw", 9 * k)
    rot(p, "tail", 58 * k, 12 * side, 0)
    rot(p, "tail_tip", 18 * k, 14 * side, 0)
    ring(p, t, 2.6, 1.3)
    crystals(p, lambda i: (12 * k, 0))
    lids(p, 0.95 * window(t, 2.55, 2.62, 2.7, 2.95) + 0.6 * k)
    w = sst(0.42, 0.62, t) * (1 - sst(2.42, 2.6, t))
    p["_"] = {"free": hands(t, w, 0.2, 0.55 + 0.1 * side, 0.8, 9 * side, -9 * side)}
    return p


def spades_greet(t):
    """Its bow: both spades up over its head, and down flat before it so that the crystals ring; a second, smaller blow; then its nose goes to the
    ground between its hands, and stays there a while."""
    p = {}
    a, b = drop(t, 0.12, 0.55, 0.72, 0.88), 0.55 * drop(t, 1.05, 1.28, 1.34, 1.48)
    k = a + b
    hit = settle(t, 0.88, 1, 3, 6) + 0.6 * settle(t, 1.48, 1, 3, 6)
    down = arrive(t, 1.5, 1.85, 0.06, 1.6, 5) * (1 - sst(2.4, 2.9, t))
    MOLE.about(p, "body", HIP, -36 * k + 9 * down + 6 * hit)
    pos(p, "root", 0, -0.9 * abs(hit) - 0.5 * down, 0.8 * down)
    rot(p, "head", 8 * k + 16 * down - 14 * hit)
    rot(p, "snout", 12 * down + 6 * math.sin(TAU * t / 0.3) * window(t, 1.85, 1.95, 2.2, 2.35))
    rot(p, "tail", 42 * k + 34 * down, 0, 0)
    ring(p, t, 0.88, 1.7)
    ring(p, t, 1.48, 1.1)
    crystals(p, lambda i: (7 * down - 8 * k, 0))
    lids(p, max(0.95 * held(t, 1.7, 1.9, 2.3, 2.6), window(t, 0.82, 0.88, 0.95, 1.05), window(t, 1.42, 1.48, 1.52, 1.6)))
    w = sst(0.14, 0.34, t) * (1 - sst(0.74, 0.88, t)) + sst(1.05, 1.18, t) * (1 - sst(1.36, 1.48, t))
    p["_"] = {"free": hands(t, w, 0.75, 1.75 * max(a, 1.5 * b), 0.0), "gap": 0.1}
    return p


def crystal_rattle(t):
    """Stared at, it is a rock with crystals on it: flat on the ground, face under, all of them standing up at whoever looks. They ring, once, by
    themselves; one eye comes out from under; and down again; and then it gives it up."""
    p = {}
    pre = window(t, 0.0, 0.12, 0.14, 0.28)
    k = arrive(t, 0.14, 0.36, 0.06, 3, 6) * (1 - sst(2.8, 3.25, t))
    eye = arrive(t, 1.65, 1.85, 0.08, 2, 6) * (1 - sst(2.2, 2.32, t))
    quake = [window(t - 0.05 * n, 0.85, 0.95, 1.15, 1.4) for n in range(7)]
    MOLE.about(p, "body", (0, 0, 0), 17 * k - 9 * eye - 9 * pre)
    pos(p, "root", 0, 0.8 * pre - 2.8 * k, 0)
    scl(p, "body", 1 + 0.07 * k, 1 - 0.1 * k, 1)
    rot(p, "head", 34 * k - 32 * eye - 8 * pre, 24 * eye, -18 * eye)
    rot(p, "tail", -8 * k, 0, 0)
    for n, i in enumerate(ROWS):
        x, z = MOLE.rig.bones[f"crystal_{i}"]["pivot"][0], MOLE.rig.bones[f"crystal_{i}"]["pivot"][2]
        fan = k * (0.75 + 0.25 * quake[n])  # they stand apart like quills
        rot(p, f"crystal_{i}", 9 * math.sin(TAU * 11 * t + i) * quake[n] - 5 * z * fan, 0, 13 * math.sin(TAU * 10 * t + 2 * i) * quake[n] + 17 * x * fan)
        scl(p, f"crystal_{i}", 1, 1 + 0.32 * k + 0.14 * quake[n], 1)
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, g * 40 * k * (1 - eye))
        scl(p, "eye_" + s, 1 + 0.15 * eye, 1 - 0.95 * k * (1 - eye), 1)
    p["_"] = {"gap": 0.1}
    return p


def shard_taste(t):
    """A shard, somewhere up there. It sits up for it, both spades held out side by side, its nose going from hand to air and back, and
    leans, and leans, until it has to catch itself."""
    p = {}
    pre = window(t, 0.0, 0.22, 0.26, 0.48)
    k = arrive(t, 0.26, 0.66, 0.08, 1.7, 4) * (1 - sst(2.5, 2.95, t))
    lean = held(t, 0.95, 1.5, 2.05, 2.2)
    slip = settle(t, 2.12, 1, 2.2, 4) * k
    side = math.sin(TAU * t / 1.05) * k
    MOLE.about(p, "body", HIP, (-58 + 19 * lean - 12 * slip) * k + 7 * pre, 4 * side, 7 * side)
    pos(p, "root", 0, -0.6 * pre, 1.0 * pre - 1.4 * lean)
    rot(p, "head", 20 * k - 26 * lean - 10 * slip + 9 * math.sin(TAU * t / 0.52) * k, 10 * side, 9 * side)
    nose(p, t, 1.2 * held(t, 0.6, 0.8, 2.3, 2.6))
    rot(p, "jaw", 14 * k * abs(math.sin(TAU * t / 0.52)))
    rot(p, "tail", 62 * k, 10 * side, 0)
    crystals(p, lambda i: (11 * k + 8 * slip, 4 * side))
    lids(p, -0.2 * k)
    knead = 13 * math.sin(TAU * t / 0.42) * k
    p["_"] = {"free": hands(t, sst(0.36, 0.56, t) * (1 - sst(2.62, 2.84, t)), -0.35, 1.0 + 0.35 * lean, 0.2, knead + 20 * slip, -knead + 20 * slip)}
    return p


def thump_listen(t):
    """Something jumps on its roof. It puts the side of its head to the ground and listens with its rump in the air; knocks twice with one
    spade; and listens for what it will say to that."""
    p = {}
    k = arrive(t, 0.1, 0.5, 0.07, 1.8, 5) * (1 - sst(2.6, 3.1, t))
    taps = (1.12, 1.4)
    up = sum(arc(t, a - 0.24, a + 0.02) for a in taps)
    hit = sum(settle(t, a, 1, 5, 10) for a in taps)
    on = held(t, 1.75, 1.95, 2.3, 2.5)
    MOLE.about(p, "body", WRIST, 15 * k + 3 * hit, 0, -10 * k)
    rot(p, "head", 14 * k + 6 * hit - 7 * on, -10 * k + 8 * on, -46 * k)
    pos(p, "head", 0, -0.6 * k, 0)
    rot(p, "tail", 40 * k, 22 * math.sin(TAU * t / 0.5) * on, 0)
    rot(p, "tail_tip", 20 * k, 26 * math.sin(TAU * t / 0.5 - 0.8) * on, 0)
    rot(p, "ear_r", 0, 0, 34 * k + 16 * shake(t, 7, 1.75, 1.8, 2.0, 2.1))
    for a in taps:
        ring(p, t, a, 0.7)
    lids(p, 0.95 * held(t, 0.4, 0.6, 2.35, 2.5))
    p["_"] = {"gap": 0.1, "free": {1: (min(1.0, 1.4 * up), {"arm_r": [-74, 0, -26], "claw_r": [-8, 0, 0]})}}
    return p


def rods_bristle(t):
    """The Storm one arches its back as high as it goes, and its rods stand out from it on all sides; it holds them so, shivering, for as long as it
    takes to be seen, and lets them down one behind the other."""
    p = {}
    pre = window(t, 0.0, 0.2, 0.24, 0.42)
    k = arrive(t, 0.24, 0.46, 0.14, 2.6, 6) * (1 - sst(1.9, 2.5, t))
    sh = math.sin(TAU * 12 * t) * window(t, 0.5, 0.7, 1.6, 1.9)
    pos(p, "root", 0.12 * sh, 2.3 * k - 1.6 * pre, 0.9 * k)
    rot(p, "body", -6 * k + 4 * pre, 0, 1.0 * sh)
    scl(p, "body", 1 - 0.05 * k, 1 + 0.12 * k, 1 - 0.07 * k)
    rot(p, "head", 26 * k - 8 * pre, 0, 1.4 * sh)
    rot(p, "tail", 48 * k, 5 * sh, 0)
    rot(p, "tail_tip", 26 * k, 0, 0)
    rot(p, "jaw", 14 * k)
    lean = {0: (-4, 0), 1: (8, -34), 2: (10, 34), 3: (40, -8), 4: (-34, 14), 5: (-20, -44), 6: (30, 40)}
    for n, i in enumerate(ROWS):
        q = arrive(t, 0.26 + 0.03 * n, 0.44 + 0.03 * n, 0.3, 3, 6) * (1 - sst(1.7 + 0.08 * n, 2.0 + 0.08 * n, t))
        rot(p, f"crystal_{i}", 0.75 * lean[i][0] * q, 0, 0.75 * lean[i][1] * q + 5 * math.sin(TAU * 12 * t + i) * window(t, 0.5, 0.7, 1.6, 1.9))
        scl(p, f"crystal_{i}", 1, 1 + 0.32 * q, 1)
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, -g * 24 * k)
    return p


def spark_greet(t):
    """The Storm one's bow: it lowers its whole front until its rods point at them, and a spark goes from the last rod to the first, each of them
    starting as it passes; it shakes its head at the end of it."""
    p = {}
    k = arrive(t, 0.08, 0.5, 0.07, 1.7, 5) * (1 - sst(1.95, 2.5, t))
    MOLE.about(p, "body", WRIST, 18 * k)
    rot(p, "head", 10 * k, 13 * shake(t, 5, 1.5, 1.58, 1.8, 2.0), 0)
    rot(p, "tail", 44 * k, 0, 0)
    for n, i in enumerate(ROWS):
        q = settle(t, 0.75 + 0.09 * n, 1, 3.6, 4.5)
        rot(p, f"crystal_{i}", 26 * q + 8 * k, 0, 9 * q * (1 if n % 2 else -1))
        scl(p, f"crystal_{i}", 1, 1 + 0.5 * max(0.0, q), 1)
    pos(p, "root", 0, 0, 0.9 * settle(t, 1.36, 1, 3, 5))
    lids(p, 0.95 * held(t, 0.35, 0.6, 1.25, 1.35))
    p["_"] = {"gap": 0.1}
    return p


def shardmole():
    global MOLE
    MOLE = Stage("shardmole", legs=MOLE_LEGS, solid=["body", "head", "snout", "jaw", "tail", "tail_tip"], flat=True, gap=0.3, loose=["claw_l", "claw_r", "foot_l", "foot_r"], slide=5.0)
    return MOLE, {"stand_scent": (3.1, stand_scent), "spades_greet": (3.0, spades_greet), "crystal_rattle": (3.4, crystal_rattle), "shard_taste": (3.1, shard_taste),
                  "thump_listen": (3.2, thump_listen), "rods_bristle": (2.7, rods_bristle), "spark_greet": (2.6, spark_greet)}


# ================================================================ the Chorus Moth: all wings; in the air it says everything with them
MOTH_LEGS = [[(f"leg_{i}_{s}", (0, 1, 2)), (f"leg_{i}_{s}_foot", (0, 2))] for s, _ in SIDES for i in range(3)]


def beat(ph):
    """One wingbeat, +1 at the top; the way down is the quicker one."""
    ph %= 1.0
    return math.cos(math.pi * ph / 0.42) if ph < 0.42 else -math.cos(math.pi * (ph - 0.42) / 0.58)


def wing(p, s, up=0.0, sweep=0.0, pitch=0.0, tip=0.0, hind=False):
    k, b = 1 if s == "l" else -1, f"wing_{'h' if hind else 'f'}_{s}"
    rot(p, b, pitch, -k * sweep, -k * up)
    rot(p, b + "_tip", 0, 0, -k * tip)


def antennae(p, lift=0.0, spread=0.0, curl=0.0, side=None):
    for s, k in SIDES:
        if side in (None, s):
            rot(p, f"antenna_{s}", -lift, -k * spread, 0)
            rot(p, f"antenna_{s}_tip", curl, 0, 0)


def tail(p, curl=0.0, sway=0.0):
    for i in range(3):
        rot(p, f"abdomen_{i + 1}", -curl * (0.6 + 0.3 * i), sway * (0.5 + 0.4 * i), 0)


def rows(at, hz):
    """The phase of wingbeats whose rate changes: hz is [(time, beats a second)], in steps."""
    ph = 0.0
    for (a, h), (b, _) in zip(hz, hz[1:] + [(99.0, 0)]):
        ph += h * max(0.0, min(at, b) - a)
    return ph


def hov(ph, amp=1.1, mid=6.0, sweep=-4.0, flat=0.0, up=6.0, lift=1.0):
    """Hanging in the air, as in its own hover; `flat` 0..1 stops the wings, held `up` degrees over level, the eye spots out."""
    p = {}
    w = 1 - flat
    for s, k in SIDES:
        for hind, lag, a in ((False, 0.0, 48), (True, 0.07, 42)):
            u = beat(ph - lag)
            wing(p, s, (((10 if not hind else 6) + mid + a * amp * u) * w + up * flat), ((12 + sweep - (6 if hind else 0) - 8 * math.cos(TAU * (ph - lag - 0.2)) + 8 * math.sin(TAU * (ph - lag))) * w + (6 if hind else -4) * flat),
                 12 * math.sin(TAU * (ph - lag)) * w, 8 * amp * (beat(ph - lag - 0.1) - u) * w, hind)
        for i in range(3):
            rot(p, f"leg_{i}_{s}", -10 * (1.2 - 0.3 * i), 0, k * 16)
            rot(p, f"leg_{i}_{s}_foot", -5, 0, -k * 8)
    pos(p, "root", 0, -0.56 * amp * beat(ph - 0.15) * w * lift, 0)
    rot(p, "body", -22 + 2.4 * amp * beat(ph - 0.22) * w)
    rot(p, "head", 10 + 2 * amp * beat(ph - 0.25) * w)
    tail(p, 8 - 4 * amp * beat(ph - 0.35) * w)
    antennae(p, -10 + 2.4 * beat(ph - 0.35) * w, 10, 2 * beat(ph - 0.45) * w)
    return p


def air_notice(t):
    """Right before a face, it hangs there; then it tips over forward with all four wings thrown wide, so that the eyes on them look
    back; falls a little like that, quivering; and catches itself with great beats."""
    go = arrive(t, 1.16, 1.3, 0.1, 3, 6) * (1 - sst(1.86, 2.02, t))
    ph = rows(t, [(0, 5.5), (1.16, 0), (1.9, 3.4), (2.6, 4.5)])
    amp = 1.1 + 0.35 * window(t, 1.86, 2.0, 2.4, 2.8)
    p = hov(ph, amp, flat=go, up=3)
    q = math.sin(TAU * 12 * t) * window(t, 1.34, 1.42, 1.8, 1.9)
    for s, k in SIDES:
        wing(p, s, 3.5 * q)
        wing(p, s, 3 * q, hind=True)
    look = math.sin(TAU * t / 0.8) * window(t, 0.15, 0.35, 0.9, 1.1)
    rot(p, "body", -14 * window(t, 0.0, 0.2, 1.0, 1.16) + 82 * go, 0, 10 * look)
    rot(p, "head", -44 * go - 6 * window(t, 0.2, 0.4, 0.9, 1.1), 20 * look, -14 * look)
    tail(p, -26 * go, 14 * look)
    antennae(p, 34 * go + 12 * window(t, 0.2, 0.4, 0.9, 1.1), 22 * go, 16 * math.sin(TAU * t / 0.3) * window(t, 0.2, 0.35, 0.95, 1.1))
    pos(p, "root", 0, 2.0 * window(t, 0.95, 1.12, 1.16, 1.35) - 5.5 * sst(1.24, 1.9, t) * (1 - sst(1.92, 2.45, t)) + 1.4 * window(t, 2.2, 2.45, 2.5, 2.9), 0)
    return p


def air_display(t):
    """The bow of a thing that flies: its wings shut over its back, and it simply falls; opens them, and comes up again under two deep
    beats, higher than it was, with its head down."""
    shut = arrive(t, 0.14, 0.26, 0.05, 3, 8) * (1 - sst(0.6, 0.7, t))
    ph = rows(t, [(0, 4.0), (0.25, 0), (0.62, 2.6), (1.4, 4.0)])
    p = hov(ph, 1.1 + 0.45 * window(t, 0.6, 0.75, 1.3, 1.7), flat=shut, up=84)
    for s, k in SIDES:
        wing(p, s, 0, 0, 0, 5 * shut)
    pos(p, "root", 0, 1.6 * window(t, 0.05, 0.2, 0.22, 0.4) - 10 * fall(t, 0.24, 0.66) * (1 - sst(0.68, 1.12, t)) + 4.0 * window(t, 0.95, 1.2, 1.4, 1.95), 0)
    bow = arrive(t, 0.95, 1.25, 0.1, 2, 5) * (1 - sst(1.7, 2.15, t))
    rot(p, "body", 38 * shut + 40 * bow - 16 * window(t, 0.66, 0.78, 0.86, 1.05))
    rot(p, "head", 12 * bow - 10 * shut)
    tail(p, -26 * shut + 24 * window(t, 0.66, 0.8, 0.9, 1.15) - 20 * bow)
    for s, k in SIDES:
        d = 0.05 if k > 0 else 0.0
        antennae(p, 30 * window(t - d, 0.24, 0.36, 0.58, 0.72) - 26 * bow, 22 * bow, 20 * math.sin(TAU * (t - d) / 0.4) * bow, s)
    return p


def air_ruffle(t):
    """It can't bear being looked at: a shudder goes through it from the wings to the end of its tail, and the dust flies; it ends on one
    hard clap."""
    w = window(t, 0.1, 0.25, 0.95, 1.15)
    clap = window(t, 1.22, 1.31, 1.34, 1.5)
    ph = rows(t, [(0, 4), (0.15, 9), (1.1, 0), (1.42, 3.2)])
    p = hov(ph, 1.1 - 0.62 * w, flat=clap, up=86)
    q = lambda d: math.sin(TAU * 7 * (t - d)) * window(t - d, 0.12, 0.25, 0.9, 1.12)
    rot(p, "body", 16 * w - 20 * clap, 8 * q(0.05), 24 * q(0))
    rot(p, "head", 0, 18 * q(-0.02), -20 * q(-0.02))
    for i in range(3):
        rot(p, f"abdomen_{i + 1}", 0, 15 * q(0.05 + 0.04 * i), 0)
    antennae(p, -20 * w + 14 * clap, 12 * w, 24 * q(0.03))
    pos(p, "root", 0.5 * q(0), -1.8 * w + 2.4 * window(t, 1.3, 1.45, 1.55, 1.85), 0)
    return p


def air_sip(t):
    """Something sweet: it stands on the air before it, legs out for it, feels it all over with its antennae, one, the other, and lets its
    tongue unroll to it, twice."""
    w = held(t, 0.05, 0.45, 2.2, 2.65)
    ph = rows(t, [(0, 5.6)])
    p = hov(ph, 0.95)
    sip = held(t, 0.75, 1.0, 1.32, 1.5) + held(t, 1.6, 1.82, 2.1, 2.3)
    rot(p, "body", -22 * w + 9 * sip, 0, 7 * math.sin(TAU * t / 1.3) * w)
    rot(p, "head", 14 * w + 12 * sip, 0, 10 * math.sin(TAU * t / 1.3 + 0.8) * w)
    rot(p, "proboscis", -48 * sip + 9 * math.sin(TAU * t / 0.24) * sip)
    rot(p, "proboscis_tip", -132 * sip)
    for s, k in SIDES:
        antennae(p, -10 * w - 24 * max(0.0, math.sin(TAU * t / 0.44 + (0 if k > 0 else math.pi))) * w, 6 * w, -14 * w, s)
        for i in range(2):
            rot(p, f"leg_{i}_{s}", -44 * w + 10 * math.sin(TAU * t / 0.5 + i + (0 if k > 0 else 2)) * w, 0, -k * 8 * w)
    tail(p, 26 * w)
    pos(p, "root", 0, 0, -1.6 * sip)
    return p


def air_stagger(t):
    """Too much of what comes off a brew: its wings lose each other, it slides off to one side, hangs there on its tail, slides to the other."""
    p = hov(rows(t, [(0, 3.4)]), 0.95)
    e = window(t, 0.0, 0.25, 1.65, 2.0)
    a = math.sin(TAU * t / 2.0) * e
    b = math.sin(TAU * t / 1.0 + 0.7) * e
    for s, k in SIDES:
        wing(p, s, (20 * k * b - 14 * max(0.0, k * a)), 0, 0, 10 * k * b)
        wing(p, s, -18 * k * b, 0, 0, 0, True)
        antennae(p, 16 * k * b, 14 * e, -30 * e, s)
    rot(p, "body", 22 * b, 24 * a, 52 * a)
    rot(p, "head", 24 * e * math.sin(TAU * t / 1.0), 0, 34 * b)
    tail(p, 26 * b, 30 * a)
    pos(p, "root", 3 * a, -3.4 * abs(a) + 1.2 * b, 0)
    return p


def air_shiver(t):
    """A flame behind glass. It beats at it, bumps against it and is thrown back; hangs there with every hair of it in the light; and at it again."""
    p = hov(rows(t, [(0, 7.5)]), 0.8)
    go = lambda a: fall(t, a - 0.24, a) * (1 - sst(a, a + 0.08, t))
    bump = [(0.5, 1), (1.45, -1)]
    f = sum(go(a) for a, _ in bump)
    back = sum(window(t, a, a + 0.07, a + 0.16, a + 0.55) for a, _ in bump)
    roll = sum(g * window(t, a, a + 0.08, a + 0.2, a + 0.6) for a, g in bump)
    q = math.sin(TAU * 11 * t) * window(t, 0.75, 0.85, 1.1, 1.3)
    rot(p, "body", 30 * f - 34 * back, 0, 30 * roll + 4 * q)
    rot(p, "head", 8 * back, 0, -18 * roll)
    tail(p, 24 * back - 14 * f, 16 * roll)
    antennae(p, -24 * f + 26 * back + 6 * q, 14 * back, 10 * q)
    pos(p, "root", 0, -1.2 * back, -3.6 * f + 3.4 * back)
    for s, k in SIDES:
        for i in range(3):
            rot(p, f"leg_{i}_{s}", -34 * f, 0, k * 14 * back)
    return p


def air_waltz(t):
    """Round another flier: long slow beats, lying over into the turn, its tail trailing out of it; at the top of each it opens wide and lets
    itself be carried."""
    ph = rows(t, [(0, 1.25)])
    e = window(t, 0.0, 0.3, 2.9, 3.2)
    p = hov(2 * ph, 1.0)
    slow = hov(ph, 1.35, mid=10)
    p = merge(p, slow, weights=[1 - e, e])
    sway = math.sin(TAU * t / 1.6)
    rot(p, "body", (14 + 6 * sway) * e, 0, (-27 + 11 * sway) * e)
    rot(p, "head", -6 * e, 16 * e, (16 - 6 * sway) * e)
    tail(p, (10 * sway - 8) * e, (-22 + 8 * math.sin(TAU * t / 1.6 - 0.8)) * e)
    antennae(p, (14 + 10 * math.sin(TAU * t / 0.8)) * e, 16 * e, 14 * math.sin(TAU * t / 0.8 - 1) * e)
    pos(p, "root", 0, 1.6 * math.sin(TAU * t / 1.6 - 0.6) * e, 0)
    return p


TENT = {False: (-28, 66, -6, -6), True: (-36, 58, -4, -8)}


def land_unfurl(t):
    """Sat down where somebody keeps still. It opens its wings, not in a hurry, all the way down to what it sits on, and there the eyes
    are; shows them to one side and the other; lifts them till they touch, and lays them down on its back again."""
    p = {}
    open_ = lambda d: arrive(t - d, 0.2, 0.95, 0.06, 0.9, 3) * (1 - sst(2.9, 3.45, t - d))
    up = lambda d: 76 * held(t - d, 2.1, 2.5, 2.6, 2.95)
    side = math.sin(TAU * (t - 1.0) / 1.1) * window(t, 1.0, 1.2, 1.9, 2.1)
    for s, k in SIDES:
        for hind, lag in ((False, 0.0), (True, 0.1)):
            o, u = open_(lag), up(lag)
            a, b, c, d = TENT[hind]
            wing(p, s, (3 + u - a) * o - 9 * k * side, ((8 if hind else 2) - b) * o, -c * o, (0.22 * (up(lag + 0.06) - u) - 4 - d) * o, hind)
    rot(p, "body", 11 * open_(0) - 5 * window(t, 2.0, 2.2, 2.4, 2.8), 9 * side, 9 * side)
    pos(p, "body", 0, 0.7 * open_(0), 0)
    rot(p, "head", -8 * open_(0) + 14 * window(t, 2.05, 2.3, 2.6, 2.95), -20 * side, 0)
    tail(p, -9 * open_(0.12) + 9 * window(t, 2.2, 2.5, 2.6, 3.0), 10 * side)
    for s, k in SIDES:
        d = 0.0 if k > 0 else 0.09
        antennae(p, 26 * open_(d) - 40 * window(t - d, 2.05, 2.3, 2.6, 2.9), 14 * open_(d), 14 * math.sin(TAU * (t - d) / 0.55) * open_(d), s)
    return p


class Loose(Stage):
    """One that hangs in the air: its poses are whole ones, begun and ended on `idle`."""

    def make(self, length, fn, fps=40, loop=False, ease=0.12, **_):
        self.missed, self.low = 0.0, (0, "", 0)
        idle = {"bones": {b: {ch: {"0.0": {"post": {"vector": list(v)}}} for ch, v in chans.items()} for b, chans in self.start.items()}}
        return thin(pin(clip(length, fn, loop=loop, fps=fps), idle, idle, ease))


def chorus_moth():
    air, sat = Loose("chorus_moth", "hover"), Stage("chorus_moth", "rest", legs=MOTH_LEGS)

    class Both:
        def make(self, length, fn, **kw):
            m = sat if fn is land_unfurl else air
            c = m.make(length, fn, **kw)
            self.missed, self.low = m.missed, m.low
            return c
    return Both(), {"air_notice": (3.0, air_notice), "air_display": (2.4, air_display), "air_ruffle": (2.0, air_ruffle), "air_sip": (2.8, air_sip),
                    "air_stagger": (2.0, air_stagger), "air_shiver": (2.2, air_shiver), "air_waltz": (3.2, air_waltz), "land_unfurl": (3.6, land_unfurl)}


# ================================================================ and those they meet: a moth goes by from its left to its right, a Scutter picks up what it drops
class Part(Stage):
    """A clip of only the bones it moves: what else the creature is about (wings, a tail, a brew) goes on under it."""

    def make(self, length, fn, fps=30, loop=False, ease=0.12, **_):
        own = {(b, ch) for i in range(25) for b, chans in fn(length * i / 24).items() for ch in chans}
        under = {}
        for b, ch in own:
            under.setdefault(b, {})[ch] = list(self.start.get(b, {}).get(ch, REST[ch]))
        self.missed, self.low = 0.0, (0, "", 0)
        idle = {"bones": {b: {ch: {"0.0": {"post": {"vector": list(v)}}} for ch, v in chans.items()} for b, chans in under.items()}}
        return thin(pin(clip(length, lambda t: merge(under, fn(t)), loop=loop, fps=fps), idle, idle, ease))


def after(t, a=0.1, b=0.5, c=2.5, d=3.2):
    """How far it is at it, and where the moth is: -1 its left, 1 its right."""
    return held(t, a, b, c, d), -1 + 2 * sst(0.55, 1.95, t)


def grazer_wonder(t):
    """Something small goes round it. The great head comes up and follows it over from left to right, the body leaning after; a blink."""
    p = {}
    w, way = after(t)
    lag = -1 + 2 * sst(0.75, 2.2, t)
    rot(p, "body", -7 * w, 9 * lag * w, 13 * lag * w)
    rot(p, "head", -26 * w + 10 * window(t, 2.0, 2.2, 2.4, 2.8), 40 * way * w, -14 * way * w)
    rot(p, "mouth", 13 * window(t, 0.9, 1.2, 1.9, 2.3))
    rot(p, "tail", 8 * w, -14 * lag * w, 0)
    rot(p, "tail_end", 8 * w, -18 * lag * w, 0)
    rot(p, "lid", 22 * (window(t, 1.2, 1.28, 1.32, 1.46) + window(t, 2.3, 2.4, 2.45, 2.65)))
    return p


def crumb_shake(t):
    """It feels them under it, picking; and shakes its whole hide out over them, head to tail."""
    p = {}
    pre = window(t, 0.0, 0.4, 0.5, 0.75)
    q = lambda d: math.sin(TAU * 3.4 * (t - 0.7 - d)) * window(t - d, 0.68, 0.85, 1.6, 2.0)
    rot(p, "body", -8 * pre, 0, 17 * q(0.06) + 6 * pre)
    rot(p, "head", 24 * pre - 6 * window(t, 0.7, 0.85, 1.6, 1.9), 13 * q(0), 26 * q(0) + 12 * pre)
    rot(p, "tail", -12 * pre, 14 * q(0.14), 0)
    rot(p, "tail_end", -12 * pre, 22 * q(0.22), 0)
    rot(p, "lid", 30 * window(t, 0.66, 0.78, 1.7, 1.95))
    look = held(t, 1.9, 2.1, 2.5, 2.9)
    rot(p, "head", 26 * look, 16 * look, 0)
    return p


def brewer_wonder(t):
    """Busy with its brew, it has only its head to spare: that goes up on its neck and round after the moth, tips over, and comes back to the pot."""
    p = {}
    w, way = after(t)
    pos(p, "neck", 0, 1.8 * w, 0)
    rot(p, "neck", -9 * w, 22 * way * w, 9 * way * w)
    rot(p, "head", -20 * w, 34 * way * w, -16 * way * w + 12 * window(t, 2.0, 2.2, 2.4, 2.7))
    for s, k in SIDES:
        n = "left" if k > 0 else "right"
        rot(p, "arm_" + n, -30 * w * (0.5 - 0.5 * k * way), 0, k * -16 * w)
        scl(p, "eye_" + n, 1 + 0.12 * w, 1 + 0.35 * w - 1.2 * window(t, 1.3, 1.37, 1.4, 1.5), 1)
    return p


def frog_hold(t):
    """Something has sat down on its head. It doesn't move; only its eyes stand up and roll to it, one, then the other, and its throat goes."""
    p = {}
    w = held(t, 0.1, 0.35, 2.3, 2.7)
    rot(p, "body", -5 * w)
    pos(p, "body", 0, -0.7 * w, 0)
    rot(p, "head", -9 * w, 0, 5 * math.sin(TAU * t / 1.8) * w)
    for s, k in (("left", 1), ("right", -1)):
        e = window(t, 0.3, 0.42, 1.0, 1.2) if k > 0 else window(t, 0.95, 1.1, 1.6, 1.8)
        e += window(t, 1.75, 1.85, 2.15, 2.3)
        pos(p, "eye_" + s, -0.3 * k * e, 0.8 * e, 0)
        scl(p, "eye_" + s, 1, 1 + 0.25 * e - 0.8 * window(t, 2.3, 2.36, 2.4, 2.5), 1)
    puff = abs(math.sin(TAU * t / 0.5)) * w
    scl(p, "throat", 1 + 0.3 * puff, 1 + 0.4 * puff, 1 + 0.2 * puff)
    return p


def frog_miss(t):
    """Nothing on its tongue. It chews on that nothing, finds that out, and shakes its head till its eyes go."""
    p = {}
    chew = abs(math.sin(TAU * t / 0.32)) * window(t, 0.05, 0.15, 0.5, 0.62)
    q = lambda d: math.sin(TAU * 6 * (t - d)) * window(t - d, 0.68, 0.76, 1.05, 1.25)
    rot(p, "jaw", 15 * chew)
    rot(p, "head", -8 * window(t, 0.0, 0.12, 0.5, 0.66) + 6 * window(t, 0.6, 0.7, 1.05, 1.3), 24 * q(0), 18 * q(0))
    rot(p, "body", 0, 7 * q(0.04), 6 * q(0.04))
    pos(p, "body", 0, -0.8 * window(t, 0.56, 0.68, 1.05, 1.3), 0)
    for s in ("left", "right"):
        scl(p, "eye_" + s, 1, 1 - 0.8 * window(t, 0.62, 0.7, 1.05, 1.2), 1)
    return p


def lift_tend(t):
    """One waits under it. It lets itself down over it, its fringe spread round it like a basket; draws all of it in; and gives the push (1.0 s)."""
    p = {}
    open_ = held(t, 0.05, 0.42, 0.72, 0.9)
    draw = window(t, 0.62, 0.86, 0.92, 1.02)
    blow = settle(t, 1.0, 1.0, 1.7, 3.2)
    pos(p, "root", 0, -2.6 * open_ - 1.4 * draw + 3.4 * max(0.0, blow), 0)
    rot(p, "body", 7 * open_ * math.sin(TAU * t / 0.8), 0, 7 * open_ * math.cos(TAU * t / 0.8))
    scl(p, "sac", 1 + 0.16 * draw - 0.12 * blow, 1 - 0.18 * draw + 0.16 * blow, 1 + 0.16 * draw - 0.12 * blow)
    for i, (x, z) in enumerate(((0, -1), (1, -0.33), (0.62, 0.8), (-0.62, 0.8), (-1, -0.33)), 1):
        for n, w in ((1, 1.0), (2, 0.75), (3, 0.6)):
            d = 0.06 * (n - 1)
            o = 34 * held(t - d, 0.05, 0.42, 0.72, 0.9) - 26 * window(t - d, 0.66, 0.88, 0.94, 1.06) + 46 * settle(t - d, 1.0, 1.0, 1.7, 3.2)
            rot(p, f"tendril_{i}_{n}", o * w * z, 0, -o * w * x)
    return p


def wick_tend(free):
    """Moths come to its light. It lifts the lamp a little higher for this one, and follows it round with its face, very carefully."""
    from city_moods import flame, lamp, lids as wick_lids

    def f(t):
        p = {}
        w, way = after(t, 0.1, 0.6, 2.5, 3.2)
        rot(p, "spine", -4 * w, 6 * way * w)
        rot(p, "chest", -6 * w, 9 * way * w)
        rot(p, "head", -12 * w, 25 * way * w, 12 * way * w)
        rot(p, "upper_arm_right", -26 * w)
        rot(p, "forearm_right", 9 * w)
        rot(p, "upper_arm_left", (-46 if free else -20) * held(t, 0.5, 1.0, 2.2, 2.8), 0, -10 * w)
        rot(p, "forearm_left", -30 * held(t, 0.6, 1.1, 2.1, 2.7))
        pos(p, "pelvis", 0, -0.5 * w, 0)
        flame(p, 0.25 * w + 0.1 * math.sin(TAU * t / 0.3) * w)
        wick_lids(p, 0.7 * window(t, 1.4, 1.48, 1.52, 1.64))
        return lamp(p, 15 * w, 5 * settle(t, 0.4, 1, 1.2, 1.5), 0)
    return f


def stilled_wonder(t):
    """A moth has opened its wings on it. It has gone quite still; and slowly one hand comes up beside it, open, stays there, not touching, and
    goes down again."""
    p = {}
    w = held(t, 0.3, 1.5, 3.2, 4.4)
    rot(p, "torso", -2 * w)
    rot(p, "chest", -3 * w, -6 * w)
    rot(p, "neck", 7 * w)
    rot(p, "head", 6 * w, 0, 5 * w)
    rot(p, "upper_arm_left", -74 * w, -26 * w, 0)
    rot(p, "forearm_left", -62 * w)
    rot(p, "hand_left", 26 * w, 0, 14 * w + 3 * math.sin(TAU * t / 1.7) * w)
    rot(p, "upper_arm_right", 5 * w, 0, 4 * w)
    rot(p, "jaw", 6 * w)
    return p


def lean_heed(way):
    """Something small has settled against its hand. The big head comes down and round to it, slowly; breathes on it; and stays there a while with its
    eyes nearly shut."""
    def f(t):
        p = {}
        w = held(t, 0.2, 1.3, 3.0, 4.2)
        br = window(t, 1.5, 1.9, 2.1, 2.6)
        rot(p, "chest", 0, 4 * way * w, 3 * way * w)
        rot(p, "neck", 11 * w + 4 * br, 26 * way * w, 4 * way * w)
        rot(p, "head", 13 * w - 7 * br, 30 * way * w, 9 * way * w)
        rot(p, "jaw", 9 * br)
        for s in ("left", "right"):
            pos(p, "lid_" + s, 0, -1.1 * window(t, 1.4, 1.9, 2.9, 3.4), 0)
        rot(p, "leash_1", -14 * w + 8 * settle(t, 1.3, 1, 0.9, 1.2))
        return p
    return f


def grazer():
    return Part("breath_grazer"), {"moth_wonder": (3.4, grazer_wonder), "crumb_shake": (3.0, crumb_shake)}


def brewer():
    return Part("end_brewer", "brewing"), {"moth_wonder": (3.4, brewer_wonder)}


def frog():
    return Part("tear_frog"), {"moth_hold": (2.8, frog_hold), "miss_shake": (1.4, frog_miss)}


def puffwisp():
    return Part("puffwisp"), {"lift_tend": (1.8, lift_tend)}


def wick():
    from city_moods import two_legs
    a, b = Stage("wick", "idle", legs=two_legs()), Stage("wick", "free_idle", legs=two_legs())

    class Two:
        def make(self, length, fn, free=False, **kw):
            m = b if free else a
            c = m.make(length, fn, **kw)
            self.missed, self.low = m.missed, m.low
            return c
    return Two(), {"moth_tend": (3.4, wick_tend(False)), "free_moth_tend": (3.4, wick_tend(True), {"free": True})}


def stilled():
    from city_moods import two_legs
    return Stage("stilled", "free_idle", legs=two_legs()), {"free_moth_wonder": (4.6, stilled_wonder)}


def yoked():
    return Part("yoked", "kneel"), {"kneel_heed_left": (4.4, lean_heed(-1)), "kneel_heed_right": (4.4, lean_heed(1))}


MODELS = {"scutter": scutter, "shardmole": shardmole, "chorus_moth": chorus_moth, "breath_grazer": grazer, "end_brewer": brewer, "tear_frog": frog,
          "puffwisp": puffwisp, "wick": wick, "stilled": stilled, "yoked": yoked}


def main(args):
    for a in args or MODELS:
        name, _, only = a.partition(":")
        stage, clips = MODELS[name]()
        out = {}
        for n, (length, fn, *kw) in clips.items():
            if only and n not in only.split(","):
                continue
            out[n] = stage.make(length, fn, **(kw[0] if kw else {}))
            print("%-14s %-16s feet off their spots by at most %.2f px; %s lowest %.2f px at %.2f s" % (name, n, stage.missed, stage.low[1], stage.low[0], stage.low[2]))
        write(name, out)


if __name__ == "__main__":
    main(sys.argv[1:])
