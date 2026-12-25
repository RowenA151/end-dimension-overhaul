#!/usr/bin/env python3
"""What the End's small life does with itself when nobody asks anything of it (alive/antic/SmallPastimes), how it stands about, and what two of a kind
do together (alive/SmallMeetings): the Scutter (and its Gale and Hushed kin, on the same clips), the Shardmole (and the Storm one), the Chorus Moth.

Every clip is a pose function over the first pose of the creature's idle, as in small_antics.py, whose helpers it uses. The new main idles
keep that first pose, so every older clip still leaves and joins them.

Run after small_antics.py:  OPENBLAS_NUM_THREADS=1 python3 scripts/models/small_pastimes.py [model[:clip,clip] ...]
"""
import math
import sys

import numpy as np

import small_antics as SA
from animlib import thin, write
from moments import REST, arc, snap
from posekit import TAU, arrive, clip, loop_noise, merge, pos, rot, scl, settle, ss, sst, window
from clipends import pin
from small_antics import FORE, HIND, HIP, SIDES, WRIST, bend, crystals, drop, fall, feeler, held, jaws, lids, nose, paw, sc_eyes, shake, tuck


class Act(SA.Stage):
    """A Stage whose legs may walk: a pose with "trek" under "_" has its feet where trek() puts them. A leg let go comes back without a twist."""

    def make(self, length, fn, fps=30, loop=False, ease=0.12, **_):
        rest = [[self.start.get(b, {}).get("rotation", REST["rotation"])[a] for b, axes in leg for a in axes] for leg in self.legs]
        warm = [list(w) for w in rest]
        miss = [0.0]

        def f(t):
            p = fn(t)
            more = p.pop("_", {})
            p = merge(self.start, p)
            gap = more.get("gap", self.gap)
            if self.solid and gap > -10:
                m = self.mats(p)
                low = min((m[b] @ c)[1].min() for b, c in self.solid)
                pos(p, "root", 0, 0.1 * math.log(1 + math.exp(min(60.0, (gap - low) / 0.1))), 0)
            for k in range(len(self.legs)):
                o = more.get("off", {}).get(k, (0, 0, 0))
                w = more.get("trek", {}).get(k, (0, 0, 0))
                self.feet[k] = self.home[k] + np.array([[w[0] - o[0]], [w[1] + o[1]], [w[2] + o[2]]])
                if more.get("free", {}).get(k, (0,))[0] > 0.97:
                    warm[k] = list(rest[k])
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
                if self.slide:
                    gapv = (self.feet[k] - (m[leg[-1][0]] @ self.points[k])[:3]).mean(1)
                    d = np.linalg.solve(m[self.rig.bones[leg[0][0]]["parent"]][:3, :3], gapv) * (1 - w)
                    d *= min(1.0, self.slide / max(1e-6, float(np.linalg.norm(d))))
                    pos(p, leg[0][0], -d[0], d[1], d[2])
            if gap > -1:
                for base in self.feelers:
                    self.keep_out(p, base)
            return p
        c = clip(length, f, loop=loop, fps=fps)
        idle = {"bones": {b: {ch: {"0.0": {"post": {"vector": list(v)}}} for ch, v in chans.items()} for b, chans in self.start.items()}}
        self.missed, self.low = miss[0], (0, "", 0)
        return thin(pin(c, idle, idle, ease))

    def trek(self, p, t, path, length, period=0.34, duty=0.55, lift=1.5):
        """The body goes along path(t) -> (x, z, yaw), and the feet step after it, three and three; one that need not step stays down."""
        x, z, yaw = path(t)
        pos(p, "root", x, 0, z)
        rot(p, "root", 0, yaw, 0)

        def put(k, at):
            x, z, yaw = path(min(length, max(0.0, at)))
            h = self.home[k].mean(1)
            return (self.rig.local("root", (0, yaw, 0), (x, 0, z)) @ np.array([*h, 1.0]))[:3] - h
        out = {}
        for k in range(len(self.legs)):
            u = t / period + (0.5 if (k // 2 + k % 2) % 2 else 0.0)
            n = math.floor(u)
            f, base = u - n, t - (u - n) * period
            a, b = put(k, base + duty / 2 * period), put(k, base + (1 + duty / 2) * period)
            e = sst(duty, 1.0, f)
            d = a + (b - a) * e
            d[1] += lift * min(1.0, float(np.linalg.norm(b - a)) / 0.8) * math.sin(math.pi * e)
            out[k] = tuple(d)
        p.setdefault("_", {})["trek"] = out


def pat(t, at, up=0.16, down=0.03):
    """1 while something is lifted, to come down hard at each of `at`."""
    return sum(sst(a - up, a - up * 0.35, t) * (1 - fall(t, a - up * 0.35, a + down)) for a in at)


def keys(t, *pts):
    """A value that goes softly from one (time, value) to the next and rests there: give a time twice to hold."""
    if t <= pts[0][0]:
        return pts[0][1]
    for (a, x), (b, y) in zip(pts, pts[1:]):
        if t < b:
            return x + (y - x) * sst(a, b, t)
    return pts[-1][1]


# ================================================================ the Scutter
S = None


def alive_sc(p, t, L, w=1.0, seed=1.0):
    """What never stops in it: its back swells, its feelers wander, its mouth works. Nothing of it at both ends of a clip."""
    w *= window(t, 0.0, 0.4, L - 0.4, L)
    for i in range(7):
        s = math.sin(TAU * t / 2.1 - 0.5 * i) * w
        scl(p, f"plate_{i}", 1, 1 + (0.03 if i == 3 else 0.012) * s, 1)
        rot(p, f"plate_{i}", 1.0 * math.sin(TAU * t / 2.1 - 0.5 * i + 1) * w, 0, 0)
    for s, g in SIDES:
        q = seed + 3 * g
        feeler(p, s, 7 * loop_noise(t, 6.0, q) * w, 9 * loop_noise(t, 6.0, q + 1) * w, 9 * loop_noise(t, 4.0, q + 2) * w, 5 * loop_noise(t, 4.0, q + 3) * w)
        rot(p, "uropod_" + s, 0, 5 * loop_noise(t, 5.0, q + 4) * w, 0)


def quake(p, t, a, b, amp=1.0, rate=6.5):
    """A shake that runs from its head to its last plate."""
    q = [shake(t, rate, a, a + 0.14, b - 0.3, b, 0.035 * i) * amp for i in range(9)]
    for i in range(7):
        rot(p, f"plate_{i}", 0, 4.5 * q[1 + i], (14 if i == 3 else 3) * q[1 + i])
    rot(p, "head", 0, 15 * q[0], 20 * q[0])
    rot(p, "tail", 0, 16 * q[8], 0)
    for s, g in SIDES:
        feeler(p, s, 24 * q[1], 12 * abs(q[2]), 26 * q[3])
        rot(p, "uropod_" + s, 0, -g * 24 * abs(q[8]), 0)


def sc_main(t):
    """Standing about. It breathes along its back, in its own time; rests on one side a while, then on the other, and puts a foot right when it does;
    looks somewhere and stays with it; one feeler goes down and taps the ground, later the other turns over in the air."""
    def d(t):
        p = {}
        lean = keys(t, (0, 0), (0.9, 0), (1.7, 1), (3.9, 1), (4.8, -0.9), (6.7, -0.9), (7.6, 0), (8, 0))
        look = keys(t, (0, 0), (0.5, 0), (0.85, 0.9), (2.1, 0.9), (2.4, 0.45), (3.5, 0.45), (3.85, -1), (5.6, -1), (6.0, -0.2), (6.8, -0.2), (7.4, 0), (8, 0))
        tap = pat(t, (2.55, 2.85))
        for i in range(7):
            b = math.sin(TAU * t / (8 / 3) - 0.5 * i) + 0.35 * loop_noise(t, 8.0, 5)
            scl(p, f"plate_{i}", 1, 1 + (0.05 if i == 3 else 0.02) * b, 1)
            rot(p, f"plate_{i}", 1.5 * math.sin(TAU * t / (8 / 3) - 0.5 * i + 1), 1.0 * lean * (1 if i < 3 else -1), 0)
        pos(p, "root", 0.55 * lean, 0.28 * math.sin(TAU * t / (8 / 3)), 0.3 * loop_noise(t, 8.0, 9))
        rot(p, "body", 0, 2.2 * lean, 3.4 * lean)
        bend(p, 4 * window(t, 3.7, 4.0, 5.3, 5.9), 4 * look, 3 * loop_noise(t, 8.0, 3), 9 * loop_noise(t, 8.0, 2))
        rot(p, "head", 4 * window(t, 2.2, 2.5, 3.1, 3.5) - 5 * window(t, 3.6, 3.9, 5.3, 5.9), 17 * look, -5 * look)
        for s, g in SIDES:
            n = 11 if g > 0 else 23
            feeler(p, s, 9 * loop_noise(t, 8.0, n), 13 * loop_noise(t, 8.0, n + 1), 12 * loop_noise(t, 8.0, n + 2, (2, 3, 5)), 8 * loop_noise(t, 8.0, n + 3))
            rot(p, "uropod_" + s, 0, 7 * loop_noise(t, 8.0, n + 4) - g * 16 * (arc(t, 4.9, 5.1) + arc(t, 5.2, 5.38)), 0)
        w = window(t, 2.1, 2.4, 3.0, 3.5)
        feeler(p, "l", -17 * w + 26 * tap, 0, 8 * w)
        w = window(t, 5.0, 5.5, 6.3, 7.0)
        feeler(p, "r", 34 * w, 26 * w * math.sin(TAU * (t - 5.0) / 1.1), 20 * w * math.cos(TAU * (t - 5.0) / 1.1))
        jaws(p, 0.45 * (arc(t, 1.2, 1.4) + arc(t, 1.45, 1.6) + arc(t, 5.7, 5.95) + arc(t, 6.05, 6.2)))
        return p
    p = d(t)
    p = merge(p, *[{b: {ch: ([1 / x for x in v] if ch == "scale" else [-x for x in v]) for ch, v in chans.items()} for b, chans in d(0.0).items()}])
    p["_"] = {"off": {3: (0, 1.2 * arc(t, 1.35, 1.65), 0), 0: (0, 1.4 * arc(t, 4.3, 4.6), -0.7 * window(t, 4.35, 4.6, 7.0, 7.3)),
                      4: (0, 1.0 * arc(t, 7.1, 7.35), 0)}}
    p["_"]["off"][0] = (0, 1.4 * (arc(t, 4.3, 4.6) + arc(t, 7.0, 7.3)), p["_"]["off"][0][2])
    return p


def brink_feel(t):
    """At a drop. It stops short, then creeps up till its head is over; the feelers go down the face, one and then the other, tapping. There is
    something to hold on to: one foot goes over, then the other, the front goes after them, and it means to climb down. A foot slips, all of its
    tail end flies up, it paddles, hauls itself back, sits there shaking, and puts one feeler out to see whether the edge is still there."""
    L, p = 8.4, {}
    slip = 4.25
    back = sst(4.72, 5.12, t)
    z = keys(t, (0, 0), (0.3, 1.2), (0.55, 1.2), (1.2, -2.2), (2.3, -2.2), (3.4, -4.6), (4.25, -4.6), (4.4, -6.4), (4.7, -6.0), (5.15, 3.4), (6.6, 3.4), (7.0, 2.0), (7.5, 2.0), (8.2, 0))
    S.trek(p, t, lambda u: (0, keys(u, (0, 0), (0.3, 1.2), (0.55, 1.2), (1.2, -2.2), (2.3, -2.2), (3.4, -4.6), (4.72, -4.6), (5.15, 3.4), (6.6, 3.4), (7.0, 2.0), (7.5, 2.0), (8.2, 0)), 0), L, period=0.3)
    pos(p, "root", 0, 0, z - p["root"]["position"][2])
    over = keys(t, (0, 0), (0.7, 0), (1.3, 0.35), (2.1, 0.42), (2.5, 0.7), (3.3, 1.0), (4.25, 1.0), (4.42, 1.6), (4.7, 1.5), (5.05, -0.75), (5.5, -0.5), (6.3, -0.1), (8.0, 0))
    side = keys(t, (0, 0), (1.35, 0), (1.55, 1), (1.85, 1), (2.05, -1), (2.35, -1), (2.6, 0.2), (3.5, 0.2), (3.7, -0.9), (4.2, -0.9), (4.32, 0.4), (4.9, 0), (8, 0))
    w = settle(t, slip + 0.12, 1, 3.2, 3.5) * (1 - back)
    whip = arrive(t, slip, slip + 0.16, 0.15, 3, 5) * (1 - sst(4.75, 5.0, t))
    S.about(p, "body", (0, 1.7, -1.0), 5 * max(0, over) + 15 * whip + 5 * w - 9 * window(t, 4.8, 5.05, 5.1, 5.45))
    bend(p, -30 * over, 12 * side, 34 * whip - 6 * max(0, over) * (1 - whip), 26 * w)
    rot(p, "head", 12 * max(0, over) - 10 * window(t, 0.25, 0.45, 0.6, 0.9), 14 * side, 16 * side)
    taps = {1: (1.55, 1.75, 2.62, 3.75, 3.95), -1: (2.05, 2.22, 2.8, 4.1)}
    for s, g in SIDES:
        down = keys(t, (0, 0), (0.95, 0), (1.4 if g > 0 else 1.9, 1), (4.25, 1), (4.4, -0.7), (4.8, -0.9), (5.4, -0.3), (6.0, 0), (8, 0))
        up = pat(t, taps[g], 0.17)
        feeler(p, s, -46 * max(0, down) - 40 * min(0, down) + 24 * up + 26 * window(t, 0.25, 0.4, 0.7, 1.0), -14 * max(0, down) + 30 * whip, -30 * max(0, down) - 30 * up + 24 * whip)
        rot(p, "uropod_" + s, 0, -g * 30 * whip, 0)
    peek = held(t, 6.45, 7.0, 7.15, 7.24)
    feeler(p, "l", -26 * peek + 20 * pat(t, (7.12,), 0.16), -26 * peek, 10 * peek)
    feeler(p, "l", 48 * window(t, 7.16, 7.24, 7.3, 7.7), 0, 20 * window(t, 7.18, 7.28, 7.35, 7.8))
    rot(p, "head", 0, -9 * peek, 9 * peek)
    quake(p, t, 5.4, 6.4)
    pos(p, "root", 0, -1.1 * window(t, 5.1, 5.25, 5.9, 6.5) + 0.8 * w, 0)
    jaws(p, 0.8 * whip + 0.5 * window(t, 3.4, 3.6, 4.0, 4.2))
    sc_eyes(p, 0.95 * window(t, 5.35, 5.45, 5.95, 6.15), 1.0 * window(t, 4.25, 4.32, 5.0, 5.3) + 0.7 * window(t, 1.2, 1.5, 3.9, 4.2))
    free = {}
    for k, a in ((1, 2.35), (0, 2.95)):  # over the edge, feeling for a hold
        g = SIDES[k % 2][1]
        on = sst(a, a + 0.3, t) * (1 - sst(4.95, 5.12, t))
        feel = 16 * math.sin(TAU * (t - a) / 0.3) * window(t, a + 0.1, a + 0.25, a + 0.5, a + 0.65)
        sk = 30 * math.sin(TAU * t / 0.16 + k * 2) * whip
        free[k] = (on, {f"leg_0_{SIDES[k % 2][0]}": [0, g * 26 + sk, g * (-24 + feel) + 0.6 * sk], f"shin_0_{SIDES[k % 2][0]}": [0, 0, g * (18 - feel) + sk]})
    for k in (2, 3):  # the slip takes the middle ones off the ground too
        n, (s, g) = k // 2, SIDES[k % 2]
        sk = 34 * math.sin(TAU * t / 0.17 + k * 2.2)
        free[k] = (window(t, 4.3, 4.38, 4.72, 4.9), {f"leg_{n}_{s}": [0, sk, g * -12 + 0.5 * sk], f"shin_{n}_{s}": [0, 0, g * 20 + sk]})
    p["_"]["free"] = free
    p["_"]["gap"] = -20
    return p


def dust_roll(t):
    """A bit of dust that rolls. It feels it with both feelers, puts its head to it and pushes, tail end wagging behind (it walks meanwhile: SmallPastimes);
    it is off to one side: up goes the front, where; there; down on it; and pushes again."""
    p = {}
    push = window(t, 0.9, 1.15, 3.0, 3.12) + window(t, 4.9, 5.1, 6.7, 6.95)
    lost = held(t, 3.05, 3.2, 4.2, 4.4)
    look = keys(t, (3.05, 0), (3.2, -1), (3.55, -1), (3.72, 1), (4.05, 1), (4.3, 0.6), (4.6, 0))
    feel = window(t, 0.0, 0.25, 0.75, 1.0)
    step = math.sin(TAU * t / 0.42) * push
    pounce = window(t, 4.3, 4.42, 4.46, 4.56)
    down = window(t, 4.5, 4.6, 4.8, 5.1)
    end = window(t, 6.75, 6.95, 7.3, 7.7)
    pos(p, "root", 0, -0.5 * push - 1.0 * pounce, -0.8 * push + 1.8 * pounce - 1.6 * down)
    rot(p, "body", 3 * push, 4 * step, 3 * step)
    bend(p, -11 * push + 40 * lost - 20 * down + 30 * end, 24 * look, 16 * push + 22 * lost + 30 * down, 22 * math.sin(TAU * t / 0.42 - 0.9) * push + 10 * look)
    rot(p, "head", 13 * push - 8 * lost + 14 * feel + 16 * down - 6 * end + 5 * abs(step), 34 * look + 6 * step, -12 * look)
    for s, g in SIDES:
        t2 = pat(t, (0.38, 0.62) if g > 0 else (0.5, 0.8), 0.12)
        feeler(p, s, -14 * feel + 24 * t2 + 30 * push + 34 * lost - 18 * down + 26 * end, -22 * feel + 34 * push + 16 * lost - 20 * down, 14 * push * math.sin(TAU * t / 0.42 + g) + 22 * lost + 30 * end)
        rot(p, "uropod_" + s, 0, -g * 20 * (push * 0.5 + down), 0)
    jaws(p, 0.9 * down + 0.6 * abs(math.sin(TAU * t / 0.2)) * window(t, 6.75, 6.9, 7.2, 7.4))
    sc_eyes(p, 0.4 * push, 0.9 * lost)
    return p


def stem_reach(t):
    """Something that goes up: there may be fruit on it. It feels it, stands up against it and stretches, feelers searching; its feet scrape, and it
    slides down again, a little at a time. It looks up there. It gathers itself and goes up with a jump, higher, hangs on with four, one foot
    waving about for one more hold; and comes down slowly on its belly, backs off, and shakes its feelers."""
    L, p = 8.6, {}
    a = arrive(t, 0.95, 1.4, 0.06, 1.8, 5) * (1 - sst(2.75, 3.05, t))
    b = arrive(t, 4.35, 4.62, 0.05, 2, 5) * (1 - sst(6.55, 6.95, t))
    up = a + b
    slide1 = sum(0.33 * ss(x, x + 0.09, t) for x in (2.2, 2.42, 2.62))
    slide2 = keys(t, (5.35, 0), (5.6, 0.3), (5.75, 0.3), (6.35, 1.0)) + 0.05 * math.sin(TAU * t / 0.13) * window(t, 5.35, 5.45, 6.2, 6.4)
    reach = held(t, 1.4, 1.9, 2.15, 2.25) + 1.0 * held(t, 4.55, 4.85, 5.3, 5.5)
    pre = window(t, 0.7, 0.9, 0.95, 1.15) + 1.5 * window(t, 3.95, 4.25, 4.32, 4.46)

    def path(u):
        return 0, keys(u, (0, 0), (0.8, 0), (1.35, -8.6), (2.8, -8.6), (3.25, -1.5), (4.3, -1.5), (4.6, -8.6), (6.6, -8.6), (7.2, 0.8), (7.7, 0.8), (8.3, 0)), 0
    S.trek(p, t, path, L, period=0.26)
    look = held(t, 3.2, 3.5, 3.9, 4.1)
    S.about(p, "body", HIND, -(76 * a + 80 * b) + 9 * pre + 14 * slide1 * a + 16 * slide2 * b - 12 * look)
    pos(p, "root", 0, 1.0 * reach + 3.4 * b * (1 - slide2) - 1.0 * pre, 0)
    bend(p, 14 * up - 22 * reach * up - 14 * pre + 44 * look - 22 * slide2 * b, 0, 60 * up - 10 * pre, 12 * math.sin(TAU * t / 0.5) * reach)
    way = math.sin(TAU * (t - 1.4) / 0.9) * reach
    rot(p, "head", 6 * up - 8 * look, 12 * way, 14 * way)
    feel = window(t, 0.05, 0.3, 0.65, 0.9)
    for s, g in SIDES:
        ph = TAU * t / 0.55 + (0 if g > 0 else 2.2)
        feeler(p, s, 12 * feel + 20 * pat(t, (0.4,) if g > 0 else (0.55,), 0.13) + 30 * look - 10 * slide1 * a - 26 * slide2 * b, -16 * feel + 24 * reach * math.sin(ph) - 12 * reach + 26 * slide2 * b,
               16 * reach * math.cos(ph) - 14 * up + 20 * look, 0)
        rot(p, "uropod_" + s, 0, -g * 24 * up, 0)
    f = shake(t, 5, 7.1, 7.2, 7.6, 7.8)
    for s, g in SIDES:
        feeler(p, s, 26 * f, 12 * abs(f), 30 * f)
    rot(p, "head", 0, 12 * f, 10 * f)
    jaws(p, 0.7 * reach * abs(math.sin(TAU * t / 0.4)) + 0.4 * look)
    sc_eyes(p, 0.8 * window(t, 5.6, 5.8, 6.3, 6.6) + 0.7 * window(t, 7.15, 7.25, 7.55, 7.7), 0.8 * look + 0.6 * reach)
    hold = max(sst(1.05, 1.3, t) * (1 - sst(2.85, 3.02, t)), sst(4.36, 4.5, t) * (1 - sst(6.75, 6.92, t)))
    free = {}
    for k in range(4):  # its hands on the stem, stepping up a little and scraping down
        n, (s, g) = k // 2, SIDES[k % 2]
        climb = math.sin(TAU * t / 0.36 + (0 if (k // 2 + k % 2) % 2 else math.pi)) * (window(t, 1.2, 1.35, 1.8, 2.0) + window(t, 4.45, 4.6, 5.0, 5.2))
        scrape = -20 * (slide1 * a + slide2 * b) + 10 * math.sin(TAU * t / 0.11 + k) * (window(t, 2.18, 2.22, 2.7, 2.8) + 0.6 * window(t, 5.4, 5.5, 6.2, 6.4))
        wave = window(t, 4.8, 4.95, 5.25, 5.4) if k == 1 else 0.0
        free[k] = (hold, {f"leg_{n}_{s}": [0, g * (18 + 22 * climb + scrape + 40 * wave * math.sin(TAU * t / 0.3)), g * (14 - 30 * wave)], f"shin_{n}_{s}": [0, 0, g * (-20 - 10 * abs(climb) + 30 * wave)]})
    p["_"]["free"] = free
    return p


def dust_bury(t):
    """Loose ground. It lets its front down into it, shovels with its hands, one and the other, wriggles its whole length in, and throws dust over its
    back with its tail; and then it lies there, eyes shut, one feeler drawing in the dust; gets up in the end, and the dust flies off it."""
    p = {}
    dig = window(t, 0.35, 0.6, 1.5, 1.7)
    wrig = window(t, 1.45, 1.7, 3.0, 3.25)
    lie = arrive(t, 1.3, 1.9, 0.05, 1.5, 4) * (1 - sst(5.75, 6.0, t))
    w = math.sin(TAU * t / 0.52) * wrig
    flicks = (2.0, 2.52, 3.04)
    up = sum(sst(f - 0.2, f - 0.02, t) * (1 - fall(t, f, f + 0.14)) for f in flicks)
    rest = held(t, 3.2, 3.6, 5.4, 5.8)
    pop = settle(t, 5.98, 1, 2.6, 5)
    scoop = math.sin(TAU * t / 0.3) * dig
    pos(p, "root", 0.5 * w, -2.7 * lie + 0.9 * max(0, pop), -0.8 * dig + 0.6 * w)
    rot(p, "body", 5 * dig * (1 - lie), 9 * w + 3 * scoop, 6 * w)
    bend(p, -16 * dig - 6 * lie + 6 * rest, 26 * math.sin(TAU * t / 0.52 + 0.9) * wrig + 16 * rest, 70 * up - 10 * lie, -30 * math.sin(TAU * t / 0.52 - 0.6) * wrig - 14 * rest)
    rot(p, "head", 14 * dig - 5 * rest + 2.5 * math.sin(TAU * t / 1.6) * rest, 6 * scoop + 14 * rest, 6 * w + 9 * rest)
    draw = TAU * (t - 3.6) / 1.15
    for s, g in SIDES:
        feeler(p, s, 26 * dig - 8 * lie * (1 - dig) + 6 * w, 30 * dig + 18 * lie, 12 * dig + 14 * w)
        rot(p, "uropod_" + s, 0, -g * 32 * up, 0)
    e = window(t, 3.6, 3.9, 5.2, 5.5)
    feeler(p, "l", 5 * e * math.sin(draw), 26 * e * math.cos(draw), 10 * e, 16 * e * math.cos(draw - 0.7))
    quake(p, t, 6.05, 7.1, 1.15)
    jaws(p, 0.5 * (arc(t, 4.2, 4.5) + arc(t, 4.55, 4.8)))
    sc_eyes(p, max(0.6 * wrig, 0.96 * window(t, 3.3, 3.7, 5.5, 5.8), 0.95 * window(t, 6.0, 6.1, 6.7, 6.95)), 0)
    free = {q: tuck(q, 0.85 * sst(1.7, 2.1, t) * (1 - sst(5.7, 5.95, t))) for q in range(2, 6)}
    for k in (0, 1):
        s, g = SIDES[k]
        r = math.sin(TAU * t / 0.3 + (0 if g > 0 else math.pi))
        ww = max(dig, 0.85 * sst(1.7, 2.1, t) * (1 - sst(5.7, 5.95, t)))
        free[k] = (ww, {f"leg_0_{s}": [0, g * 40 * r * dig, g * (62 - 80 * dig + 18 * max(0, r) * dig)], f"shin_0_{s}": [0, 0, g * (70 - 50 * dig)]})
    p["_"] = {"gap": 0.2 - 0.18 * lie, "free": free}
    return p


def tip_over(t):
    """What is up there? It stands up on its last legs to see, and higher, and too high: it sways, paddles, and goes over on its back. All its legs
    run. It throws itself to one side, falls back; to the other, falls back; lies there a moment; pulls itself together and swings, and is up
    again; stands quite still; and goes over its feelers."""
    p = {}
    k = arrive(t, 0.2, 0.6, 0.06, 1.6, 4)
    more = sst(1.0, 1.5, t)
    sway = math.sin(TAU * (t - 1.2) / 0.62) * window(t, 1.2, 1.4, 1.8, 1.95)
    go = fall(t, 1.86, 2.22)
    roll = keys(t, (0, 0), (2.22, 180), (2.75, 180), (2.98, 246), (3.06, 246), (3.3, 176), (3.5, 180), (3.62, 180), (3.86, 108), (3.95, 108), (4.18, 186), (4.35, 180), (4.95, 180), (5.12, 152), (5.2, 152), (5.52, 368), (5.75, 360)) \
        if t > 2.22 else 180 * go
    stand = (k * (50 + 26 * more)) * (1 - go)
    onback = sst(2.1, 2.25, t) * (1 - sst(5.36, 5.55, t))
    S.about(p, "body", HIND, -stand - 7 * sway, 9 * sway, 0)
    if roll:
        S.about(p, "body", (0, 3.1, 0), 0, 0, roll % 360)
    thud = settle(t, 2.22, 1, 3.5, 6) + 0.5 * settle(t, 3.3, 1, 4, 7) + 0.5 * settle(t, 4.18, 1, 4, 7) + settle(t, 5.52, 1, 3, 5)
    off = math.sin(math.radians(roll)) if roll else 0
    pos(p, "root", 2.2 * off - 1.6 * window(t, 1.95, 2.3, 5.2, 5.6), 0.7 * max(0, thud) * onback - 0.8 * abs(thud) * (1 - onback), 0)
    try_ = window(t, 2.7, 2.85, 3.0, 3.25) + window(t, 3.55, 3.75, 3.9, 4.15)
    ball = window(t, 4.75, 5.12, 5.25, 5.5)
    pant = math.sin(TAU * t / 0.9) * window(t, 4.2, 4.4, 4.7, 4.9)
    bend(p, 34 * k * (1 - go) - 34 * ball + 16 * onback * (1 - ball) + 14 * try_ + 5 * pant, 20 * (window(t, 2.7, 2.9, 3.0, 3.3) - window(t, 3.6, 3.8, 3.9, 4.2)) + 12 * sway,
         52 * k * (1 - go) - 56 * ball + 10 * onback * (1 - ball), 24 * thud * onback)
    rot(p, "head", 22 * k * (1 - go) - 10 * ball + 20 * onback * (1 - ball), 12 * sway, 0)
    run = onback * (1 - 0.75 * window(t, 4.15, 4.35, 4.7, 4.85)) * (1 - ball)
    for s, g in SIDES:
        ci = TAU * t / 0.5 + g
        feeler(p, s, 40 * k * (1 - go) + 16 * math.sin(ci) * (k * (1 - go) + 0.8 * run) + 12 * onback, 20 * k * (1 - go) + 24 * onback + 16 * math.cos(ci) * run, 24 * k * (1 - go) + 24 * math.sin(ci - 1) * run)
        rot(p, "uropod_" + s, 0, -g * 28 * (1 - go) * k - g * 20 * run, 0)
    still = window(t, 5.6, 5.75, 6.3, 6.45)
    groom = [window(t, 6.4, 6.65, 7.0, 7.2), window(t, 7.05, 7.3, 7.6, 7.85)]
    for (s, g), w in zip(SIDES, groom):  # each feeler down through the mouth
        pull = math.sin(TAU * (t - 6.4) / 0.4)
        feeler(p, s, -26 * w - 10 * pull * w, -48 * w, -30 * w)
        rot(p, "head", 12 * w, -g * 12 * w, 0)
    jaws(p, 0.8 * abs(math.sin(TAU * t / 0.2)) * sum(groom) + 0.7 * try_)
    sc_eyes(p, 0.9 * window(t, 2.15, 2.22, 2.4, 2.6) + 0.5 * sum(groom), 1.0 * (more * (1 - go)) + 0.9 * still + 0.6 * try_)
    free = {}
    for q in range(6):
        if q < 4:
            up = sst(0.28, 0.45, t) * (1 - sst(5.4, 5.56, t))
        else:
            up = sst(1.98, 2.1, t) * (1 - sst(5.4, 5.56, t))
        w, to = paw(q, t * (1.0 + 0.7 * run), up, 1.0)
        n, (s, g) = q // 2, SIDES[q % 2]
        if ball > 0:
            _, tk = tuck(q, 1)
            to = {b: [x + (y - x) * ball for x, y in zip(v, tk[b])] for b, v in to.items()}
        slow = window(t, 4.2, 4.4, 4.7, 4.85)
        to[f"leg_{n}_{s}"] = [0, to[f"leg_{n}_{s}"][1] * (1 - 0.8 * slow), to[f"leg_{n}_{s}"][2]]
        free[q] = (w, to)
    p["_"] = {"free": free}
    return p


def brink_sail(t):
    """The Gale one at a drop: the wind comes up the face there. It sidles to it, lifts its sails, and the air has its front: it hangs there over nothing
    on its hind claws, rocking, feelers streaming; a stronger one comes, its hind feet are dragged along; it claps itself to the ground, flat,
    until that has gone by; and up comes the front once more."""
    L, p = 7.4, {}
    S.trek(p, t, lambda u: (keys(u, (0, 0), (0.2, 0), (0.9, 1.5), (5.6, 1.5), (6.6, 0)), keys(u, (0, 0), (0.3, 0), (0.95, -2.6), (3.0, -2.6), (3.45, -5.4), (4.7, -5.4), (5.3, 0.6), (6.4, 0)), 0), L, period=0.28)
    e = arrive(t, 0.9, 1.35, 0.1, 1.6, 3) * (1 - fall(t, 3.62, 3.78)) + 0.55 * held(t, 5.3, 5.75, 6.3, 6.9)
    gust = window(t, 2.8, 3.1, 3.5, 3.68)
    roll = (math.sin(TAU * t / 1.25) + 0.5 * math.sin(TAU * t / 0.72 + 1)) * e
    flat = arrive(t, 3.66, 3.8, 0.05, 4, 8) * (1 - sst(4.85, 5.3, t))
    pre = window(t, 0.55, 0.8, 0.9, 1.1)
    S.about(p, "body", HIND, -34 * e - 16 * gust + 6 * pre + 2 * settle(t, 3.78, 1, 4, 7), 7 * roll, 13 * roll)
    pos(p, "root", 0, -2.2 * flat - 0.8 * pre + 0.8 * gust, 0)
    bend(p, 22 * e + 16 * gust - 12 * flat - 8 * pre, -10 * roll, 36 * e - 20 * flat, 14 * math.sin(TAU * t / 0.8) * e)
    for i in range(7):
        rot(p, f"plate_{i}", 0, 0, 3.6 * math.sin(TAU * t / 1.25 - 0.5 * i) * e + 2.0 * math.sin(TAU * t / 0.16 - i) * gust)
    rot(p, "head", 16 * e + 10 * flat, 10 * roll, -13 * roll)
    fl = math.sin(TAU * t / 0.19)
    for s, g in SIDES:
        feeler(p, s, 34 * e + 24 * gust + 10 * fl * (e + gust) - 22 * flat, 34 * e + 14 * gust + 74 * flat, 30 * e + 15 * math.sin(TAU * t / 0.19 - 1) * (e + gust), 40 * flat)
        rot(p, "uropod_" + s, 0, -g * 30 * e, 0)
    peek = window(t, 4.35, 4.55, 4.8, 5.0)
    feeler(p, "r", 46 * peek, -60 * peek, 20 * peek * math.sin(TAU * t / 0.3))
    sc_eyes(p, 0.95 * flat * (1 - peek) + 0.45 * e, 0.6 * peek)
    free = {q: paw(q, t, sst(0.95, 1.1, t) * (1 - sst(3.66, 3.78, t)) + 0.8 * held(t, 5.35, 5.6, 6.4, 6.8), 0.9) for q in range(4)}
    for q in (4, 5):
        free[q] = tuck(q, 0.0)
    p["_"]["free"] = free
    p["_"]["gap"] = -20 if e + gust > 0.02 else 0.05
    return p


def brink_sound(t):
    """The Hushed one at a drop it cannot see. It draws a line along the edge with both feelers, finds a crumb, pushes it over with one foot, and
    listens: down on its chin, one feeler hung over, not moving at all; and long after, it hears where that came down: it starts; and lets
    its other feeler down there too."""
    L, p = 8.0, {}
    S.trek(p, t, lambda u: (0, keys(u, (0, 0), (0.2, 0), (0.8, -2.4), (6.9, -2.4), (7.6, 0)), 0), L, period=0.3)
    sweep = keys(t, (0.5, 0), (0.85, -1), (1.4, 1), (1.8, -0.5), (2.2, -0.5), (2.5, 0))
    kick = fall(t, 2.78, 2.88) * (1 - sst(2.95, 3.2, t))
    lift = window(t, 2.3, 2.6, 2.75, 2.86)
    hark = held(t, 3.0, 3.45, 5.5, 5.55)
    start = snap(t, 5.5, 0.07, 0.25) * (1 - sst(5.8, 6.2, t))
    both = held(t, 6.0, 6.35, 6.7, 7.2)
    S.about(p, "body", HIND, 5 * hark - 13 * start + 4 * both)
    pos(p, "root", 0, -1.2 * hark - 0.7 * both, 0)
    bend(p, -20 * hark + 34 * start - 20 * both - 9 * window(t, 0.5, 0.8, 2.3, 2.6), 14 * sweep - 16 * hark, 14 * hark + 10 * lift, 0)
    rot(p, "head", 9 * hark - 8 * start + 8 * both, 18 * sweep - 12 * hark, 30 * hark + 6 * sweep - 10 * both)
    low = window(t, 0.45, 0.75, 2.0, 2.5)
    drum = math.sin(TAU * t / 0.21) * low
    for s, g in SIDES:
        feeler(p, s, -30 * low + 7 * drum * g + 42 * start, 12 * low - g * 22 * sweep, -8 * low + 26 * start)
    feeler(p, "l", -56 * hark - 46 * both, -26 * hark - 14 * both, -26 * hark - 20 * both)
    feeler(p, "r", 30 * hark - 46 * both, 34 * hark - 14 * both + 5 * math.sin(TAU * t / 0.12) * window(t, 5.2, 5.3, 5.45, 5.5), 18 * hark - 20 * both)
    jaws(p, 0.5 * start)
    p["_"]["free"] = {1: (max(lift, kick, window(t, 2.75, 2.8, 2.95, 3.15)), {"leg_0_r": [0, 34 * lift - 52 * kick, 20 * lift - 10 * kick], "shin_0_r": [0, 0, -34 * lift + 24 * kick]})}
    p["_"]["gap"] = -20
    return p


def sculk_drum(t):
    """The Hushed one on sculk. It lays its feelers down and drums, left right left; and waits; drums, and waits, its head on one side. Something down
    there answers (3.5 s): it is off the ground backwards with all six feet; and comes back, a step at a time, feelers first, and drums it once more."""
    L, p = 7.6, {}
    jump = 3.55
    S.trek(p, t, lambda u: (0, keys(u, (0, 0), (3.5, 0), (3.72, 5.0), (4.4, 5.0), (4.75, 3.2), (5.05, 3.2), (5.4, 1.0), (5.6, 1.0), (6.0, 0)), 0), L, period=0.24)
    e = held(t, 0.05, 0.45, 3.5, 3.56) + held(t, 5.0, 5.6, 6.7, 7.3)
    s_ = snap(t, jump, 0.07, 0.2) * (1 - sst(4.0, 4.5, t))
    air = arc(t, jump, jump + 0.24)
    wait = window(t, 1.25, 1.5, 1.95, 2.1) - window(t, 2.75, 2.95, 3.45, 3.55)
    S.about(p, "body", HIND, 4 * e - 20 * s_)
    pos(p, "root", 0, -1.0 * e + 2.0 * air - 1.2 * window(t, 3.78, 3.86, 4.1, 4.4), 0)
    bend(p, -6 * e + 34 * s_, 9 * wait, 16 * e + 16 * s_, 0)
    rot(p, "head", 3 * e - 6 * s_, 10 * wait, 24 * wait)
    beat = {1: (0.6, 0.92, 2.2, 2.52, 5.95, 6.4), -1: (0.76, 1.06, 2.36, 2.66, 6.12, 6.4)}
    for s, g in SIDES:
        u = pat(t, beat[g], 0.13)
        feeler(p, s, -34 * e + 40 * u + 46 * s_ + 5 * math.sin(TAU * t / 0.11 + g) * window(t, 3.8, 3.9, 4.3, 4.6), 8 * e + 34 * s_, 28 * e - 34 * u + 24 * s_)
        rot(p, "uropod_" + s, 0, -g * 24 * s_, 0)
    knock = sum(settle(t, a, 1, 6, 14) for a in beat[1] + beat[-1])
    rot(p, "head", 3 * knock, 0, 0)
    p["_"]["free"] = {q: (0.8 * air, {f"leg_{q // 2}_{SIDES[q % 2][0]}": [0, 0, SIDES[q % 2][1] * -20], f"shin_{q // 2}_{SIDES[q % 2][0]}": [0, 0, SIDES[q % 2][1] * 30]}) for q in range(6)}
    p["_"]["gap"] = 0.05
    return p


def idle_itch(t):
    """Something under the plates, on the left. The hind leg goes for it, too short; it bends itself round to meet it, scratches the air; tries with the
    other; and in the end rubs that side along the ground."""
    L, p = 6.4, {}
    alive_sc(p, t, L, 0.7)
    a, b = window(t, 0.4, 0.75, 2.0, 2.3), window(t, 2.5, 2.8, 3.4, 3.65)
    c = held(t, 3.75, 4.15, 5.3, 5.9)
    s1 = math.sin(TAU * t / 0.17)
    rub = math.sin(TAU * (t - 4.1) / 0.55) * window(t, 4.1, 4.3, 5.1, 5.4)
    rot(p, "body", 0, 6 * a - 5 * b, -9 * a + 9 * b + 16 * c)
    pos(p, "root", -0.7 * a + 0.7 * b + 0.8 * c, -0.9 * c, 1.7 * rub)
    more = window(t, 1.1, 1.4, 1.8, 2.1)
    bend(p, 0, -(26 + 16 * more) * a + 30 * b - 14 * c, 8 * a, (44 + 22 * more) * a - 46 * b + 12 * c)
    rot(p, "head", 8 * a + 6 * b - 6 * c, -20 * a + 22 * b - 8 * c, -14 * a + 14 * b + 14 * c + 5 * rub)
    for s, g in SIDES:
        feeler(p, s, 10 * (a + b) + 8 * rub, 12 * c, 10 * s1 * 0.4 * (a + b))
    sc_eyes(p, 0.85 * a * window(t, 0.9, 1.0, 2.0, 2.2) + 0.95 * window(t, 4.0, 4.3, 5.3, 5.6), 0, ("left",) if a > 0.1 else ("left", "right"))
    p["_"] = {"gap": 0.05, "free": {4: (a, {"leg_2_l": [0, 58 + 16 * s1, -34 + 9 * s1], "shin_2_l": [0, 0, 26 - 26 * s1]}),
                       5: (b, {"leg_2_r": [0, -58 - 16 * s1, 34 - 9 * s1], "shin_2_r": [0, 0, -26 + 26 * s1]})}}
    return p


def idle_nod(t):
    """It is falling asleep where it stands. The feelers go first, then the front, a little and a little more; its chin touches the ground, and it is
    up with both feelers high; nothing there; and already one eye goes again."""
    L, p = 7.6, {}
    alive_sc(p, t, L, 0.5)
    sink = keys(t, (0.3, 0), (1.2, 0.35), (1.55, 0.3), (2.6, 0.8), (2.8, 0.74), (3.5, 1.05), (3.58, 1.05), (3.68, 0), (9, 0))
    up = snap(t, 3.56, 0.08, 0.3) * (1 - sst(4.3, 4.9, t))
    look = keys(t, (3.9, 0), (4.05, -1), (4.4, -1), (4.6, 1), (5.0, 1), (5.4, 0))
    again = keys(t, (5.5, 0), (6.4, 0.45), (6.6, 0.45), (7.1, 0))
    k = sink + again
    S.about(p, "body", HIND, 4.5 * k - 11 * up)
    pos(p, "root", 0, -0.8 * k + 0.9 * up, 0)
    bend(p, -7 * k + 30 * up, 9 * look + 7 * sink, 10 * up, 0)
    rot(p, "head", 3 * k - 5 * up, 26 * look, 14 * k * (1 if t < 3.6 else -1) - 8 * look)
    for s, g in SIDES:
        d = 0.0 if g > 0 else 0.22
        kk = keys(t - d, (0.1, 0), (0.9, 0.5), (1.3, 0.45), (2.4, 1.0), (3.4, 1.1)) * (1 - sst(3.55, 3.64, t)) + again
        feeler(p, s, -32 * kk + 44 * up, 22 * kk + 6 * up, 16 * kk + 26 * up)
    sc_eyes(p, keys(t, (0.3, 0), (1.0, 0.55), (1.5, 0.4), (2.5, 0.9), (3.5, 1.0), (3.58, 0), (5.6, 0), (6.4, 0.7), (6.7, 0.7), (7.1, 0)), 0.9 * up)
    p["_"] = {"gap": 0.05}
    return p


def idle_hark(t):
    """In the middle of shifting a foot it hears something. Both feelers swing over that way and nothing else moves, the foot still in the air; then over
    the other way, all at once; the foot is put down, very slowly, and one feeler stays with it a while."""
    L, p = 5.6, {}
    alive_sc(p, t, L, 0.8 * (1 - window(t, 0.6, 0.7, 3.4, 4.0)))
    on = snap(t, 0.62, 0.09, 0.15) * (1 - sst(3.6, 4.4, t))
    way = keys(t, (0.6, 0), (0.74, 1), (1.95, 1), (2.09, -1), (3.4, -1), (4.4, 0))
    foot = sst(0.35, 0.62, t) * (1 - sst(2.9, 3.8, t))
    S.about(p, "body", HIND, -9 * on, 5 * way, 3 * way)
    pos(p, "root", 0.5 * on, 0.2 * on, 0.8 * on)
    bend(p, 22 * on, 17 * way, 9 * on, -6 * way)
    rot(p, "head", -4 * on, 30 * way, -12 * way)
    q = math.sin(TAU * t / 0.09) * window(t, 0.8, 0.9, 1.7, 1.9)
    for s, g in SIDES:
        stay = window(t, 3.4, 3.7, 4.5, 5.0) if g < 0 else 0
        feeler(p, s, 32 * on + 26 * stay, (30 if g * way < 0 else -34) * abs(way) + 2 * q, 14 * on + 4 * q + 18 * stay)
    sc_eyes(p, 0.9 * window(t, 1.93, 1.98, 2.02, 2.12), 0.9 * on)
    p["_"] = {"free": {1: (foot, {"leg_0_r": [0, 16, 30], "shin_0_r": [0, 0, -52]})}}
    return p


def idle_lick(t):
    """Its hands. The left one comes up to its mouth and is gone over, turned, gone over again; put down; then the right; the head goes to meet them."""
    L, p = 6.6, {}
    alive_sc(p, t, L, 0.7)
    l, r = window(t, 0.35, 0.7, 2.5, 2.8), window(t, 3.1, 3.45, 5.3, 5.65)
    work = math.sin(TAU * t / 0.23) * max(l, r)
    pull = math.sin(TAU * t / 0.8) * max(l, r)
    way = l - r
    rot(p, "body", 0, 0, -5 * way)
    pos(p, "root", -0.8 * way, 0, 0.5 * (l + r))
    bend(p, 4 * (l + r), -15 * way, 6 * (l + r), 8 * way)
    rot(p, "head", 21 * (l + r) + 4 * pull + 2 * work, -17 * way, 9 * way + 4 * pull)
    for s, g in SIDES:
        feeler(p, s, 24 * (l + r) + 5 * pull, 20 * (l if g > 0 else r), 14 * (l + r) - 6 * pull)
    jaws(p, 0.75 * abs(math.sin(TAU * t / 0.23)) * (l + r))
    sc_eyes(p, 0.75 * l, 0, ("left",))
    sc_eyes(p, 0.75 * r, 0, ("right",))
    off = {}
    for k, w, g in ((0, l, 1), (1, r, -1)):
        off[k] = (w, {f"leg_0_{'l' if g > 0 else 'r'}": [0, g * (40 + 6 * pull), g * (10 + 5 * work)], f"shin_0_{'l' if g > 0 else 'r'}": [0, 0, g * (62 + 14 * pull)]})
    p["_"] = {"free": off}
    return p


def trail_feel(t):
    """Behind another of its kind: head low, both feelers on that one's tail end, tapping it, never both at once. (It walks meanwhile.)"""
    p = {}
    e = window(t, 0.0, 0.3, 2.7, 3.0)
    rot(p, "head", -5 * e + 3 * math.sin(TAU * t / 0.42) * e, 6 * math.sin(TAU * t / 0.84) * e, 0)
    bend(p, 9 * e, 5 * math.sin(TAU * t / 0.84 + 1) * e, 6 * e, 12 * math.sin(TAU * t / 0.84) * e)
    for s, g in SIDES:
        u = max(0.0, math.sin(TAU * t / 0.5 + (0 if g > 0 else 2.6))) ** 2 * e
        feeler(p, s, 4 * e + 26 * u, -26 * e, 4 * e - 18 * u)
    jaws(p, 0.4 * abs(math.sin(TAU * t / 0.5)) * e)
    return p


def feeler_fence(t):
    """Two of them, face to face: up on their toes, feelers crossed, stroking each other's, over and under; a push with the head; done."""
    p = {}
    k = held(t, 0.05, 0.4, 2.3, 2.8)
    nudge = window(t, 1.75, 1.9, 1.94, 2.15)
    S.about(p, "body", HIND, -16 * k + 14 * nudge)
    pos(p, "root", 0, 0.3 * k, 1.0 * k - 2.2 * nudge)
    bend(p, 22 * k - 24 * nudge, 9 * math.sin(TAU * t / 1.3) * k, 16 * k, 22 * math.sin(TAU * t / 0.65) * k)
    rot(p, "head", 2 * k, 9 * math.sin(TAU * t / 1.3 + 0.7) * k, 12 * math.sin(TAU * t / 1.3) * k)
    for s, g in SIDES:
        ph = TAU * t / 0.62 + (0 if g > 0 else 1.9)
        feeler(p, s, 14 * k + 22 * math.sin(ph) * k, -22 * k + 20 * math.cos(ph) * k, 24 * math.sin(ph - 1) * k)
    jaws(p, 0.5 * k * abs(math.sin(TAU * t / 0.35)))
    sc_eyes(p, 0.8 * window(t, 1.8, 1.9, 2.0, 2.2), 0.5 * k)
    p["_"] = {"off": {0: (0, 1.7 * arc(t, 0.7, 1.05), -0.8 * arc(t, 0.7, 1.05)), 1: (0, 1.7 * arc(t, 1.2, 1.55), -0.8 * arc(t, 1.2, 1.55))}}
    return p


def perch_sway(t):
    """On another one's back. It finds its feet up there, stands high and has a look round with its feelers; the ground moves; it hangs on flat, all legs out."""
    p = {}
    find = shake(t, 2.6, 0.0, 0.15, 0.6, 0.85)
    k = held(t, 0.6, 1.0, 1.95, 2.1)
    hang = arrive(t, 2.0, 2.14, 0.1, 3, 6) * (1 - sst(2.8, 3.0, t))
    look = keys(t, (0.9, 0), (1.1, 1), (1.4, 1), (1.6, -1), (1.9, -1), (2.1, 0))
    wob = math.sin(TAU * t / 0.24) * hang
    S.about(p, "body", HIND, -24 * k)
    rot(p, "body", 0, 6 * wob, 9 * find + 12 * wob)
    pos(p, "root", 0.8 * find, -1.9 * hang, 0)
    bend(p, 38 * k - 3 * hang, 20 * look + 10 * find, 28 * k - 6 * hang, 16 * find + 12 * wob)
    rot(p, "head", 3 * k + 2 * hang, 26 * look, -8 * look)
    for s, g in SIDES:
        feeler(p, s, 40 * k - 10 * hang + 12 * wob, 16 * k + 34 * hang, 26 * k + 12 * math.sin(TAU * t / 0.4 + g) * k)
    sc_eyes(p, 0.9 * hang, 0.8 * k)
    p["_"] = {"gap": 0.05, "free": {q: (0.7 * hang, {f"leg_{q // 2}_{SIDES[q % 2][0]}": [0, 0, SIDES[q % 2][1] * -26], f"shin_{q // 2}_{SIDES[q % 2][0]}": [0, 0, SIDES[q % 2][1] * 6]}) for q in range(6)}}
    return p


def scutter():
    global S
    SA.scutter()
    S = Act("scutter", legs=SA.SC_LEGS, solid=SA.SHELL, loose=["antenna_l", "antenna_r", "antenna_l_tip", "antenna_r_tip"], slide=0.8, feelers=["antenna_l", "antenna_r"])
    part = SA.Part("scutter")

    class Two:
        def make(self, length, fn, walks=False, **kw):
            m = part if walks else S
            c = m.make(length, fn, **kw)
            self.missed, self.low = m.missed, m.low
            return c
    return Two(), {"idle": (8.0, sc_main, {"loop": True}), "brink_feel": (8.4, brink_feel), "dust_roll": (7.8, dust_roll, {"walks": True}), "stem_reach": (8.6, stem_reach),
                   "dust_bury": (7.4, dust_bury), "tip_over": (8.1, tip_over), "brink_sail": (7.4, brink_sail), "brink_sound": (8.0, brink_sound), "sculk_drum": (7.6, sculk_drum),
                   "idle_itch": (6.4, idle_itch), "idle_nod": (7.6, idle_nod), "idle_hark": (5.6, idle_hark), "idle_lick": (6.6, idle_lick),
                   "trail_feel": (3.0, trail_feel, {"walks": True}), "feeler_fence": (3.0, feeler_fence), "perch_sway": (3.0, perch_sway)}


# ================================================================ the Shardmole
M = None


def mole_life(p, t, L, w=1.0):
    """Its breath, its nose, its tail, through a clip of something else; nothing at both ends."""
    w *= window(t, 0.0, 0.4, L - 0.4, L)
    b = math.sin(TAU * t / 2.3) * w
    scl(p, "body", 1 + 0.03 * b, 1 + 0.04 * b, 1)
    rot(p, "snout", -7 * abs(math.sin(TAU * t / 0.5)) * max(0, loop_noise(t, 5.0, 3)) * w, 5 * loop_noise(t, 3.0, 4) * w, 0)
    rot(p, "tail", 0, 14 * loop_noise(t, 4.0, 5) * w, 0)
    rot(p, "tail_tip", 0, 18 * loop_noise(t - 0.2, 4.0, 5) * w, 0)
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, -g * 12 * max(0, loop_noise(t, 3.5, 6 + g)) * w)
    crystals(p, lambda i: (2.2 * math.sin(TAU * t / 2.3 - 0.9 - 0.2 * i) * w, 2.5 * loop_noise(t - 0.1 * i, 5.0, 8) * w))


def mole_main(t):
    """Standing about: a heavy breath, not two alike; its weight goes over to one side and it stays there; the nose works in bursts, wherever the head is
    just then; a hind foot is set again; an ear; the tail."""
    def d(t):
        p = {}
        lean = keys(t, (0, 0), (1.1, 0), (2.1, 1), (4.4, 1), (5.4, -0.8), (7.0, -0.8), (7.9, 0))
        look = keys(t, (0, 0), (0.4, 0), (0.9, -0.8), (2.4, -0.8), (3.0, 0.3), (3.9, 0.3), (4.3, 1), (6.0, 1), (6.7, 0.1), (7.6, 0))
        br = math.sin(TAU * t / (8 / 3)) + 0.4 * loop_noise(t, 8.0, 2)
        sniff = window(t, 1.0, 1.1, 1.6, 1.75) + window(t, 1.95, 2.05, 2.3, 2.45) + window(t, 4.5, 4.6, 5.5, 5.7)
        scl(p, "body", 1 + 0.045 * br, 1 + 0.06 * br, 1 + 0.015 * br)
        pos(p, "body", 0.7 * lean, 0.3 * br, 0)
        rot(p, "body", 1.2 * br, 2.5 * look, 4.2 * lean)
        rot(p, "head", 6 * window(t, 2.6, 3.1, 3.7, 4.2) - 9 * window(t, 4.3, 4.6, 5.6, 6.2) + 2.5 * math.sin(TAU * t / (8 / 3) + 1), 19 * look, -4 * look - 3 * lean)
        rot(p, "snout", -12 * abs(math.sin(TAU * t / 0.36)) * sniff, 7 * math.sin(TAU * t / 0.72) * sniff, 0)
        rot(p, "jaw", 1 + 6 * arc(t, 6.5, 6.8), 0, 0)
        rot(p, "tail", 9 * window(t, 4.3, 4.7, 5.8, 6.3), 17 * loop_noise(t, 8.0, 3) + 7 * lean, 0)
        rot(p, "tail_tip", 0, 24 * loop_noise(t - 0.25, 8.0, 3), 0)
        for s, g in SIDES:
            rot(p, "whisker_" + s, 0, -g * 15 * sniff * abs(math.sin(TAU * t / 0.36 + 0.6)), 0)
            fl = (arc(t, 3.2, 3.36) + arc(t, 3.4, 3.54)) if g > 0 else (arc(t, 6.05, 6.22) + 0.6 * arc(t, 0.5, 0.66))
            rot(p, "ear_" + s, 0, 0, -g * 24 * fl)
        shut = sum(window(t, a, a + 0.06, a + 0.09, a + 0.2) for a in (0.86, 2.7, 4.25, 4.5, 7.1))
        lids(p, shut)
        crystals(p, lambda i: (2.5 * math.sin(TAU * t / (8 / 3) - 0.9 - 0.2 * i), 3 * keys(t - 0.05 * i, (0, 0), (1.1, 0), (2.1, 1), (4.4, 1), (5.4, -0.8), (7.0, -0.8), (7.9, 0))
                               + 5 * settle(t, 2.0 + 0.03 * i, 1, 3, 5) - 5 * settle(t, 5.3 + 0.03 * i, 1, 3, 5)))
        return p
    p = d(t)
    p = merge(p, *[{b: {ch: ([1 / x for x in v] if ch == "scale" else [-x for x in v]) for ch, v in chans.items()} for b, chans in d(0.0).items()}])
    p["_"] = {"off": {3: (0, 1.3 * arc(t, 1.75, 2.1), 0), 2: (0, 1.3 * arc(t, 5.0, 5.35), 0), 0: (0, 1.0 * arc(t, 7.4, 7.7), 0)}}
    return p


def scoop(u, g, out=0.0):
    """One spade through its stroke: up and forward, down, and back out behind with the dirt."""
    r = math.sin(TAU * u)
    return [-34 * r + 14, 0, g * (10 + out + 20 * max(0.0, -r))], [30 * r + 6, -g * 14 * max(0.0, -r), 0]


def dig_try(t):
    """It smells something in the ground. It picks the place with its nose, digs, one spade and the other, the rump going from side to side; stops, puts
    its nose in, listens; digs with both hands at once, further in, its hind feet pushing; is stuck; comes out backwards, sitting down; sneezes the
    dirt out; and scrapes some back over it with a hind foot, twice, without looking."""
    L, p = 9.4, {}
    mole_life(p, t, L, 0.5)
    pick = window(t, 0.1, 0.35, 0.8, 1.05)
    d1 = window(t, 0.95, 1.15, 2.35, 2.5)
    nose_in = window(t, 2.45, 2.75, 3.35, 3.55)
    heave = [3.8, 4.35, 4.9]
    d2 = sum(sst(a - 0.34, a - 0.12, t) * (1 - fall(t, a - 0.1, a)) for a in heave)
    drag = sum(sst(a - 0.02, a + 0.16, t) * (1 - sst(a + 0.16, a + 0.24, t)) for a in heave)
    deep = keys(t, (0.9, 0), (1.2, 0.5), (2.3, 0.7), (2.75, 1.0), (3.4, 1.0), (3.9, 1.05), (4.4, 1.2), (4.95, 1.45), (6.05, 1.5), (6.24, 0))
    stuck = window(t, 5.1, 5.25, 5.95, 6.05)
    tug = math.sin(TAU * t / 0.3) * stuck
    out = arrive(t, 6.02, 6.24, 0.1, 2.0, 5) * (1 - sst(6.75, 7.1, t))
    sneeze = 7.24
    gather, blow = sst(6.75, 7.1, t) * (1 - fall(t, sneeze - 0.08, sneeze)), settle(t, sneeze - 0.02, 1, 2.6, 6)
    kicks = (8.05, 8.5)
    kick = sum(sst(a - 0.2, a - 0.03, t) * (1 - fall(t, a, a + 0.12)) for a in kicks)
    M.trek(p, t, lambda u: (0, keys(u, (0, 0), (3.5, 0), (5.0, -2.6), (6.02, -2.6), (6.3, 3.4), (7.8, 2.2), (8.8, 0)), 0), L, period=0.4, lift=1.2)
    rock = math.sin(TAU * t / 0.52) * d1
    M.about(p, "body", HIP, 9 * deep + 3 * drag - 9 * d2 - 26 * out - 9 * gather + 12 * max(0, blow), 5 * rock + 5 * tug, 6 * rock + 4 * tug)
    pos(p, "root", 0, 0.5 * drag - 1.0 * out, 1.2 * tug)
    rot(p, "head", 9 * pick + 13 * min(1.0, deep) + 6 * nose_in - 10 * d2 - 14 * out - 24 * gather + 30 * max(0, blow), 26 * math.sin(TAU * t / 0.8) * pick - 5 * rock + 18 * shake(t, 6, 7.4, 7.5, 7.75, 7.95)
        + 26 * window(t, 7.85, 8.0, 8.6, 8.9), 5 * tug + 16 * shake(t, 6, 7.4, 7.5, 7.75, 7.95))
    nose(p, t, 1.2 * pick + 1.3 * nose_in + 0.6 * window(t, 6.3, 6.5, 6.7, 6.9))
    rot(p, "jaw", 12 * gather + 16 * max(0, blow))
    tw = window(t, 2.5, 2.7, 3.3, 3.5)
    rot(p, "tail", 24 * deep + 30 * tug + 10 * tw, 26 * math.sin(TAU * t / 0.52 - 0.8) * d1 + 30 * math.sin(TAU * t / 0.3 - 0.9) * stuck, 0)
    rot(p, "tail_tip", 10 * deep, 34 * math.sin(TAU * t / 0.52 - 1.6) * d1 + 30 * math.sin(TAU * t / 0.3 - 1.8) * stuck, 0)
    crystals(p, lambda i: (6 * rock * (1 if i % 2 else -1) * 0.5 + 9 * drag + 10 * settle(t, 6.24 + 0.02 * i, 1, 4, 5) + 9 * settle(t, sneeze + 0.02 * i, 1, 5, 6), 7 * math.sin(TAU * t / 0.52 - 0.5 - 0.2 * i) * d1 + 8 * tug))
    lids(p, max(0.6 * d1, 0.95 * window(t, 5.0, 5.2, 6.1, 6.4), 0.95 * window(t, 6.95, 7.1, 7.4, 7.6), 0.5 * d2))
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, g * 30 * max(stuck, 0.6 * nose_in) - g * 20 * gather)
    free = {}
    for k, (s, g) in enumerate(SIDES):
        a1, c1 = scoop(t / 0.42 + (0 if g > 0 else 0.5), g)
        a2 = [-66 * d2 + 26 * drag, 0, g * (4 + 22 * drag)]
        c2 = [26 * d2 + 12 * drag, 0, 0]
        w2 = window(t, 3.42, 3.56, 5.05, 5.2)
        free[k] = (max(d1, w2), {"arm_" + s: [x + (y - x) * w2 for x, y in zip(a1, a2)], "claw_" + s: [x + (y - x) * w2 for x, y in zip(c1, c2)]})
    free[3] = (window(t, 7.75, 7.88, 8.62, 8.8), {"hind_r": [-34 + 78 * kick, 0, -16], "foot_r": [30 - 20 * kick, 0, 0]})
    p["_"].update(free=free, gap=0.3 - 1.5 * min(1.6, deep))
    return p


def polish_rub(t):
    """Along a wall, on its left: it leans over until its crystals touch the stone, and grinds them on it, up and down, slow, with its eyes half shut;
    moves up a step and does the other end; looks round at its back; one more; and shakes itself, so that they ring."""
    L, p = 8.4, {}
    mole_life(p, t, L, 0.5)
    e = arrive(t, 0.45, 1.0, 0.05, 1.4, 4) * (1 - sst(4.75, 5.2, t)) + 0.85 * held(t, 5.75, 6.05, 6.6, 6.95)
    rub = (math.sin(TAU * (t - 1.0) / 0.78) + 0.25 * math.sin(TAU * (t - 1.0) / 0.26)) * (window(t, 0.95, 1.15, 2.5, 2.7) + window(t, 3.1, 3.3, 4.5, 4.75)) + 1.2 * math.sin(TAU * t / 0.34) * window(t, 6.0, 6.1, 6.5, 6.65)
    pre = window(t, 0.05, 0.3, 0.4, 0.65)
    M.trek(p, t, lambda u: (0, keys(u, (0, 0), (2.6, 0), (3.1, -2.6), (4.9, -2.6), (5.6, 0)), 0), L, period=0.4, lift=1.2)
    M.about(p, "body", (3.6, 1.0, 0), 5 * rub, 3 * rub, 44 * e - 8 * pre)
    pos(p, "root", -0.6 * pre + 0.8 * e, 0.9 * rub * (e > 0) + 0.4 * e, 1.5 * rub)
    back = held(t, 5.0, 5.35, 5.6, 5.85)
    rot(p, "head", -10 * e + 5 * rub - 10 * back, -16 * e + 6 * rub - 52 * back, -26 * e - 18 * back)
    rot(p, "tail", 14 * e, -18 * e + 12 * rub, 0)
    rot(p, "tail_tip", 0, -10 * e + 18 * math.sin(TAU * (t - 1.2) / 0.78) * e, 0)
    rot(p, "jaw", 5 * e + 3 * rub)
    sh = lambda lag: shake(t, 6, 7.0, 7.15, 7.55, 7.95, lag)
    rot(p, "body", 0, 5 * sh(0.03), 8 * sh(0.03))
    rot(p, "head", 0, -14 * sh(0), -9 * sh(0))
    rot(p, "tail", 0, 26 * sh(0.1), 0)
    crystals(p, lambda i: (-6 * rub, -9 * e + 5 * rub + (10 + i) * sh(0.05 + 0.015 * i)))
    lids(p, max(0.72 * e, 0.95 * window(t, 7.0, 7.1, 7.6, 7.9)))
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, g * 16 * e)
    free = {1: (0.85 * e, {"arm_r": [-8 + 10 * rub, 0, -46], "claw_r": [10, 0, 16]})}
    p["_"].update(free=free, gap=0.1)
    return p


def brink_sniff(t):
    """It can't see that the ground ends. One spade goes ahead of it, patting: ground; ground; nothing. It pats the nothing again, higher and lower.
    Then its nose goes out over it, a long way, and down, and draws up what comes from there; it pulls its head in, shoves a heap of dirt over
    with both hands, puts an ear to it; and backs away, feeling behind itself with a hind foot."""
    L, p = 8.8, {}
    mole_life(p, t, L, 0.5)
    M.trek(p, t, lambda u: (0, keys(u, (0, 0), (0.7, 0), (1.3, -2.0), (5.4, -2.0), (5.9, -2.8), (7.0, -2.8), (8.1, 0)), 0), L, period=0.5, lift=1.2)
    pats = (0.62, 1.12, 1.75, 2.02, 2.34)
    lift = sum(sst(a - 0.24, a - 0.08, t) * (1 - fall(t, a - 0.08, a)) for a in pats)
    void = keys(t, (0, 0), (1.45, 0), (1.75, 1), (2.45, 1), (2.75, 0))
    out = arrive(t, 2.9, 3.6, 0.06, 1.3, 4) * (1 - sst(4.75, 4.95, t))
    draw = window(t, 3.5, 3.7, 4.55, 4.7)
    sway = math.sin(TAU * (t - 3.4) / 1.3) * draw
    shove = 5.95
    pre, push = sst(5.3, 5.75, t) * (1 - fall(t, shove - 0.12, shove)), sst(shove - 0.12, shove + 0.05, t) * (1 - sst(6.25, 6.6, t))
    ear = held(t, 6.35, 6.65, 7.1, 7.4)
    hit = sum(settle(t, a, 1, 5, 11) for a in pats[:2])
    M.about(p, "body", (0, 1.0, 0.0), -4 * lift - 6 * void + 13 * out - 12 * pre + 9 * push + 6 * ear, 7 * sway, 5 * sway - 7 * ear)
    pos(p, "root", 0, 0, -1.4 * out + 1.6 * pre - 1.8 * push)
    jerk = snap(t, 2.44, 0.08, 0.2) * (1 - sst(2.65, 2.95, t))
    rot(p, "head", 9 * hit + 20 * out - 16 * jerk - 6 * pre + 12 * push + 12 * ear, -11 * lift + 24 * sway, 10 * void - 30 * ear)
    nose(p, t, 0.6 * window(t, 0.1, 0.3, 1.3, 1.6) + 1.5 * draw)
    rot(p, "jaw", 7 * draw)
    rot(p, "tail", 16 * out + 34 * ear, 14 * math.sin(TAU * t / 0.55) * ear, 0)
    rot(p, "tail_tip", 14 * jerk + 10 * ear, 0, 0)
    crystals(p, lambda i: (7 * hit + 9 * settle(t, 2.46 + 0.02 * i, 1, 4, 5) + 9 * settle(t, shove + 0.02 * i, 1, 4, 5) - 4 * out, 4 * sway))
    lids(p, max(0.8 * draw, 0.95 * ear, 0.8 * window(t, 4.75, 4.85, 5.0, 5.2)))
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, -g * 26 * jerk - (22 * ear if g < 0 else 0) * g)
    free = {0: (window(t, 0.36, 0.5, 2.5, 2.75), {"arm_l": [-26 - 30 * lift + 16 * void * (1 - lift), 0, 10], "claw_l": [14 * lift - 6 * void + 16, 0, 0]})}
    both = window(t, 5.3, 5.5, 6.2, 6.5)
    for k, (s, g) in enumerate(SIDES):
        if both > 0 and (k or t > 4):
            free[k] = (both, {"arm_" + s: [30 * pre - 46 * push, 0, g * (14 - 8 * push)], "claw_" + s: [20 * pre + 26 * push, 0, 0]})
    feel = window(t, 7.05, 7.25, 7.55, 7.75)
    free[2] = (feel, {"hind_l": [34 + 12 * math.sin(TAU * t / 0.3), 0, 14], "foot_l": [-8, 0, 0]})
    p["_"].update(free=free, gap=-20 if 1.3 < t < 7.6 else 0.3)
    return p


def shard_tap(t):
    """A crystal that grows by itself. It smells it, sits back, and knocks on it with one claw, twice; holds its ear to that; and the ones on its back answer,
    from the neck to the tail. It knocks three times; they answer louder, so that it looks round at them; and it lays its cheek on the thing."""
    L, p = 7.8, {}
    mole_life(p, t, L, 0.4)
    smell = window(t, 0.05, 0.3, 0.75, 1.0)
    k = arrive(t, 0.8, 1.25, 0.07, 1.6, 4) * (1 - sst(5.55, 5.95, t))
    taps = (1.62, 1.92, 3.72, 3.98, 4.24)
    up = sum(sst(a - 0.2, a - 0.08, t) * (1 - fall(t, a - 0.08, a)) for a in taps)
    hit = sum(settle(t, a, 1, 5, 10) for a in taps)
    ear = held(t, 2.05, 2.3, 2.9, 3.3)
    back = held(t, 4.6, 4.85, 5.3, 5.6)
    cheek = arrive(t, 5.85, 6.3, 0.05, 1.4, 4) * (1 - sst(6.95, 7.5, t))
    rub = math.sin(TAU * t / 0.5) * window(t, 6.25, 6.4, 6.8, 7.0)
    M.about(p, "body", HIP, -30 * k + 9 * ear + 2 * hit + 3 * cheek, -5 * ear + 8 * back, 9 * ear - 6 * cheek)
    pos(p, "root", 0, 0, -0.7 * smell - 1.2 * ear - 1.4 * cheek + 0.5 * rub)
    rot(p, "head", 8 * smell + 14 * k + 4 * hit - 6 * ear - 8 * back - 4 * cheek + 3 * rub, 14 * ear + 58 * back - 16 * cheek + 9 * rub, 34 * ear + 14 * back + 32 * cheek)
    nose(p, t, 1.1 * smell + 0.7 * cheek)
    rot(p, "tail", 34 * k + 8 * cheek, 20 * math.sin(TAU * t / 0.45) * (ear + 0.7 * back), 0)
    rot(p, "tail_tip", 12 * k, 26 * math.sin(TAU * t / 0.45 - 0.9) * (ear + 0.7 * back), 0)
    for n, i in enumerate(reversed(SA.ROWS)):
        q = settle(t, 2.35 + 0.08 * n, 1, 5, 4) + 1.7 * settle(t, 4.42 + 0.06 * n, 1, 5.4, 3.6)
        rot(p, f"crystal_{i}", 8 * k + 9 * q, 0, 15 * q * (1 if n % 2 else -1))
        scl(p, f"crystal_{i}", 1, 1 + 0.16 * abs(q), 1)
    lids(p, max(0.9 * ear, 0.95 * cheek, window(t, 1.58, 1.62, 1.66, 1.76), window(t, 3.68, 3.72, 3.76, 3.86)))
    rot(p, "ear_l", 0, 0, -26 * ear)
    w = window(t, 0.98, 1.15, 5.65, 5.85)
    free = {0: (w, {"arm_l": [-26, 0, 12], "claw_l": [26, 0, -14]}), 1: (w, {"arm_r": [-40 - 34 * up + 10 * back, 0, -8 + 6 * up], "claw_r": [30 - 40 * up, 12, 12]})}
    p["_"] = {"free": free, "gap": 0.2}
    return p


def belly_flop(t):
    """Something soft, or cool. It lets its front down, its hind legs slide out behind it, and there it lies, flat, a rug; rubs its chin on it, one way and
    the other; swims a stroke with all four; a long breath, and nothing; a toe twitches; and it gets up behind first and shakes one foot."""
    L, p = 9.0, {}
    a = arrive(t, 0.25, 0.75, 0.05, 1.5, 5) * (1 - sst(7.35, 7.9, t))
    b = arrive(t, 0.75, 1.2, 0.06, 1.8, 5) * (1 - sst(6.9, 7.3, t))
    thud = settle(t, 1.16, 1, 3, 6)
    chin = math.sin(TAU * (t - 1.6) / 0.95) * window(t, 1.6, 1.8, 3.2, 3.5)
    swim = math.sin(TAU * (t - 3.5) / 0.6) * window(t, 3.5, 3.65, 4.4, 4.65)
    br = math.sin(TAU * (t - 4.7) / 1.9) * window(t, 4.6, 5.0, 6.5, 6.9)
    sigh = window(t, 4.75, 5.1, 5.25, 5.9)
    M.about(p, "body", HIP, 6 * a * (1 - b) - 1.5 * swim, 4 * chin + 5 * swim, 3 * chin)
    pos(p, "root", 0.8 * chin, -2.6 * (0.45 * a + 0.55 * b) + 0.7 * abs(thud), -1.0 * b - 1.1 * swim)
    scl(p, "body", 1 + 0.06 * b + 0.05 * sigh + 0.03 * br, 1 - 0.09 * b + 0.08 * sigh + 0.05 * br, 1 + 0.02 * b)
    rot(p, "head", 7 * a * (1 - b) - 5 * b, 26 * chin, 24 * chin + 9 * window(t, 4.6, 5.1, 6.5, 6.9))
    rot(p, "jaw", 4 * b + 9 * window(t, 5.2, 5.35, 5.6, 5.9))
    rot(p, "tail", -8 * b + 22 * arc(t, 6.05, 6.3), 16 * chin + 20 * swim, 0)
    rot(p, "tail_tip", 0, 20 * math.sin(TAU * (t - 1.8) / 0.95) * window(t, 1.6, 1.8, 3.2, 3.5) + 26 * swim, 0)
    crystals(p, lambda i: (9 * settle(t, 1.18 + 0.02 * i, 1, 4, 5) + 3 * br, 6 * chin + 4 * swim))
    lids(p, max(0.8 * window(t, 1.6, 1.9, 3.2, 3.5), 0.97 * window(t, 4.6, 5.0, 6.6, 6.95)))
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, g * 26 * b - g * 30 * (arc(t, 5.9, 6.05) if g > 0 else 0))
    tw = 16 * math.sin(TAU * t / 0.14) * window(t, 6.0, 6.05, 6.3, 6.4)
    fl = 30 * shake(t, 6, 8.05, 8.15, 8.4, 8.55)
    free = {}
    for k, (s, g) in enumerate(SIDES):
        free[k] = (0.9 * b, {"arm_" + s: [-34 + 30 * swim * g, 0, g * (40 + 10 * chin * g)], "claw_" + s: [30 - 16 * swim * g, -g * 10, -g * 20]})
        free[k + 2] = (0.95 * b, {"hind_" + s: [62 - 22 * swim * g + (tw if g < 0 else 0), 0, g * 26], "foot_" + s: [26 + (tw if g < 0 else 0), 0, 0]})
    lift = window(t, 7.95, 8.1, 8.45, 8.65)
    if lift:
        free[2] = (lift, {"hind_l": [16 + 0.5 * fl, 0, 22 + 0.4 * fl], "foot_l": [18 + fl, 0, 0]})
    p["_"] = {"free": free, "gap": 0.3 - 0.25 * b}
    return p


def rods_raise(t):
    """The Storm one, up on something, with its rods whole: it sits up as high as it goes, its back to the sky so that they stand toward it, and waits; a small
    spark goes along them; it starts at that itself, comes down hard, and looks up to see who that was."""
    L, p = 5.6, {}
    mole_life(p, t, L, 0.5)
    k = arrive(t, 0.3, 0.8, 0.08, 1.6, 4) * (1 - fall(t, 3.1, 3.3))
    hump = held(t, 0.9, 1.3, 2.9, 3.1)
    zap = [2.35 + 0.08 * n for n in range(7)]
    start = snap(t, 2.96, 0.06, 0.3) * (1 - fall(t, 3.12, 3.3))
    hit = settle(t, 3.3, 1, 3, 6)
    look = held(t, 3.75, 4.1, 4.7, 5.2)
    q = math.sin(TAU * 11 * t) * window(t, 1.6, 2.2, 2.9, 3.0)
    M.about(p, "body", HIP, -48 * k + 26 * hump + 6 * hit - 6 * start - 9 * look, 0, 1.2 * q)
    pos(p, "root", 0, 1.2 * hump + 1.6 * start - 0.9 * abs(hit), 0)
    rot(p, "head", 24 * k + 14 * hump - 26 * start - 10 * hit - 24 * look, 16 * math.sin(TAU * (t - 3.9) / 1.1) * look, 0)
    rot(p, "tail", 46 * k + 20 * hump, 6 * q, 0)
    rot(p, "tail_tip", 16 * k, 0, 0)
    lean = {0: (-4, 0), 1: (8, -20), 2: (10, 20), 3: (30, -6), 4: (-26, 10), 5: (-16, -28), 6: (24, 26)}
    for n, i in enumerate(SA.ROWS):
        z = settle(t, zap[n], 1, 4, 4)
        rot(p, f"crystal_{i}", -0.5 * lean[i][0] * hump + 22 * z + 8 * hit, 0, -0.6 * lean[i][1] * hump + 3 * q + 10 * z * (1 if n % 2 else -1))
        scl(p, f"crystal_{i}", 1, 1 + 0.26 * hump + 0.4 * max(0, z), 1)
    lids(p, max(0.8 * hump * (t < 2.9), window(t, 3.24, 3.3, 3.4, 3.6)))
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, -g * 26 * (hump + start))
    p["_"] = {"free": SA.hands(t, sst(0.42, 0.62, t) * (1 - sst(3.14, 3.3, t)), 0.25, 0.7 + 0.3 * start, 0.6)}
    return p


def tussle(sign):
    """Two of them, snout to snout, each with its hands dug in: one shoves (sign 1), the other gives; then that one shoves; then both, and nothing moves; they
    let go at the same time and sit down."""
    def f(t):
        L, p = 6.4, {}
        mole_life(p, t, L, 0.4)
        way = keys(t, (0, 0), (0.7, 0), (1.35, -1), (2.0, -1), (2.75, 1), (3.3, 1), (3.8, 0), (9, 0)) * sign
        lock = arrive(t, 0.3, 0.6, 0.05, 2, 5) * (1 - fall(t, 4.7, 4.85))
        strain = window(t, 3.7, 3.95, 4.6, 4.72)
        q = math.sin(TAU * t / 0.13 + sign) * (strain + 0.4 * window(t, 0.7, 0.9, 2.7, 3.0))
        sit = arrive(t, 4.78, 5.05, 0.08, 2, 5) * (1 - sst(5.5, 6.0, t))

        def path(u):
            return 0, 3.4 * keys(u, (0, 0), (0.7, 0), (1.35, -1), (2.0, -1), (2.75, 1), (3.3, 1), (3.8, 0), (9, 0)) * sign - 1.6 * ss(0.25, 0.55, u) * (1 - ss(4.7, 4.9, u)) + 2.6 * ss(4.75, 5.0, u) * (1 - ss(5.5, 6.1, u)), 0
        M.trek(p, t, path, L, period=0.36, lift=1.1)
        push = max(0, -way)
        M.about(p, "body", HIP, 7 * lock + 4 * push + 3 * strain - 27 * sit, 5 * math.sin(TAU * t / 0.8 + (0 if sign > 0 else 1.5)) * lock, 7 * math.sin(TAU * t / 0.8 + (0.6 if sign > 0 else 2.2)) * lock)
        pos(p, "root", 0.25 * q, -0.7 * lock - 0.6 * strain, 0.25 * q)
        rot(p, "head", -9 * lock - 10 * push + 4 * strain - 8 * sit, sign * 12 * lock + 6 * math.sin(TAU * t / 0.8) * lock + 20 * math.sin(TAU * (t - 5) / 0.36) * window(t, 5.0, 5.1, 5.4, 5.6), 16 * sign * lock)
        rot(p, "snout", 12 * lock, 0, 0)
        rot(p, "jaw", 8 * push + 8 * sit)
        rot(p, "tail", 26 * lock + 16 * sit, 30 * math.sin(TAU * t / 0.32 + sign) * lock, 0)
        rot(p, "tail_tip", 8 * lock, 30 * math.sin(TAU * t / 0.32 + sign - 0.9) * lock, 0)
        crystals(p, lambda i: (5 * q + 9 * push + 10 * settle(t, 4.85 + 0.02 * i, 1, 4, 5), 4 * math.sin(TAU * 7 * t + i) * strain))
        lids(p, 0.75 * lock)
        for s, g in SIDES:
            rot(p, "ear_" + s, 0, 0, g * 28 * lock)
        p["_"]["gap"] = 0.15
        return p
    return f


def mole_itch(t):
    """Between two crystals, where nothing gets at it. A hind foot goes up, too short; the other one, no; a spade, over its shoulder, no; it rolls its
    shoulders, and has to live with it."""
    L, p = 7.2, {}
    mole_life(p, t, L, 0.6)
    a, b, c = window(t, 0.4, 0.7, 1.8, 2.05), window(t, 2.2, 2.5, 3.2, 3.45), window(t, 3.6, 3.95, 4.9, 5.2)
    s1 = math.sin(TAU * t / 0.17)
    roll = math.sin(TAU * (t - 5.3) / 0.75) * window(t, 5.3, 5.5, 6.3, 6.7)
    rot(p, "body", -3 * (a + b) - 9 * c, 8 * a - 8 * b + 7 * c, -12 * a + 12 * b + 10 * c + 8 * roll + 1.2 * s1 * (a + b))
    pos(p, "root", -0.8 * a + 0.8 * b + 0.5 * c, 0.4 * abs(roll), 0)
    rot(p, "head", -6 * (a + b) - 10 * c, -24 * a + 24 * b + 40 * c, -18 * a + 18 * b + 12 * c - 9 * roll)
    rot(p, "tail", 10 * (a + b), 26 * a - 26 * b, 0)
    rot(p, "jaw", 6 * (a + b) + 8 * c)
    crystals(p, lambda i: (3 * s1 * (a + b), 8 * math.sin(TAU * (t - 5.4) / 0.75 - 0.2 * i) * window(t, 5.3, 5.5, 6.4, 6.9)))
    lids(p, max(0.75 * (a + b), 0.6 * c, 0.9 * window(t, 5.4, 5.6, 6.2, 6.5)))
    free = {2: (a, {"hind_l": [-34 + 13 * s1, 0, 52 + 18 * s1], "foot_l": [-10 + 14 * s1, 0, 0]}), 3: (b, {"hind_r": [-34 + 13 * s1, 0, -52 - 18 * s1], "foot_r": [-10 + 14 * s1, 0, 0]}),
            1: (c, {"arm_r": [-96 + 14 * math.sin(TAU * t / 0.26), 0, -48], "claw_r": [-34 + 16 * math.sin(TAU * t / 0.26), 0, -10]})}
    p["_"] = {"free": free}
    return p


def mole_nod(t):
    """Its nose goes down, and down, till it is standing on it; that wakes it. A look to the side; a shake of the ears; and the lids are on their way again."""
    L, p = 7.4, {}
    k = keys(t, (0.2, 0), (1.2, 0.4), (1.6, 0.34), (2.7, 0.85), (2.95, 0.8), (3.7, 1.1), (3.82, 1.1), (3.92, 0), (5.7, 0), (6.4, 0.35), (6.6, 0.35), (7.1, 0))
    up = snap(t, 3.8, 0.09, 0.25) * (1 - sst(4.4, 5.0, t))
    look = keys(t, (4.1, 0), (4.3, 1), (4.75, 1), (5.3, 0))
    br = math.sin(TAU * t / 2.4) * window(t, 0, 0.4, 7.0, 7.4)
    scl(p, "body", 1 + 0.04 * br, 1 + 0.06 * br, 1)
    M.about(p, "body", HIP, 7 * k - 13 * up, 0, 5 * k)
    pos(p, "root", 0.4 * k, -0.5 * k + 0.4 * up, 0)
    rot(p, "head", 15 * k - 14 * up, 34 * look, 12 * k)
    rot(p, "snout", -10 * window(t, 3.4, 3.7, 3.82, 3.9), 0, 0)
    rot(p, "jaw", 7 * k)
    rot(p, "tail", -6 * k + 26 * up, 9 * math.sin(TAU * t / 2.4) * window(t, 0, 0.4, 7.0, 7.4), 0)
    crystals(p, lambda i: (4 * k + 11 * settle(t, 3.84 + 0.02 * i, 1, 4, 4), 0))
    lids(p, keys(t, (0.2, 0), (1.0, 0.6), (1.6, 0.45), (2.6, 0.9), (3.6, 1), (3.82, 0), (5.5, 0), (6.3, 0.7), (6.7, 0.7), (7.1, 0)))
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, g * 22 * k - g * 22 * up + 26 * shake(t, 7, 4.85, 4.95, 5.2, 5.35, 0.03 * g))
    p["_"] = {"gap": 0.1}
    return p


def mole_sneeze(t):
    """Dust in the star of its nose. Its head goes back, and back: no. It rubs it with a hand. Back again, quicker, and this time: it is moved a step by it."""
    L, p = 5.8, {}
    mole_life(p, t, L, 0.5)
    no = arrive(t, 0.3, 0.95, 0.05, 2, 5) * (1 - sst(1.3, 1.7, t))
    rub = window(t, 1.75, 2.0, 2.7, 2.95)
    ga = sst(3.05, 3.5, t) * (1 - fall(t, 3.56, 3.64))
    hit = settle(t, 3.6, 1, 2.4, 5)
    q = math.sin(TAU * t / 0.24) * rub
    M.trek(p, t, lambda u: (0, keys(u, (0, 0), (3.55, 0), (3.72, 1.8), (4.7, 1.8), (5.3, 0)), 0), L, period=0.36, lift=1.0)
    M.about(p, "body", HIP, -9 * no - 13 * ga + 11 * max(0, hit) + 3 * rub, 0, 4 * rub)
    rot(p, "head", -20 * no - 30 * ga + 30 * max(0, hit) + 14 * rub + 3 * q, 14 * rub + 5 * q + 20 * shake(t, 6, 4.1, 4.2, 4.5, 4.7), 12 * rub + 14 * shake(t, 6, 4.1, 4.2, 4.5, 4.7))
    rot(p, "snout", -14 * no * abs(math.sin(TAU * t / 0.3)) - 18 * ga + 14 * max(0, hit), 0, 0)
    rot(p, "jaw", 12 * no + 16 * ga + 10 * max(0, hit))
    rot(p, "tail", 12 * (no + ga) - 20 * max(0, hit), 0, 0)
    crystals(p, lambda i: (-6 * (no + ga) + 14 * settle(t, 3.62 + 0.02 * i, 1, 4.5, 5), 0))
    lids(p, max(0.6 * no, 0.8 * rub, 0.95 * window(t, 3.2, 3.45, 3.8, 4.1), window(t, 4.1, 4.2, 4.5, 4.6)))
    for s, g in SIDES:
        rot(p, "ear_" + s, 0, 0, -g * 18 * (no + ga) + g * 30 * max(0, hit))
    p["_"].update(free={1: (rub, {"arm_r": [-62 + 8 * q, 0, 16 + 6 * q], "claw_r": [-6 + 12 * q, 26, 14]})})
    return p


def shardmole():
    global M
    SA.shardmole()
    M = Act("shardmole", legs=SA.MOLE_LEGS, solid=["body", "head", "snout", "jaw", "tail", "tail_tip"], flat=True, gap=0.3, loose=["claw_l", "claw_r", "foot_l", "foot_r"], slide=5.0)
    return M, {"idle": (8.0, mole_main, {"loop": True}), "dig_try": (9.4, dig_try), "polish_rub": (8.4, polish_rub), "brink_sniff": (8.8, brink_sniff), "shard_tap": (7.8, shard_tap),
               "belly_flop": (9.0, belly_flop), "rods_raise": (5.6, rods_raise), "tussle_shove": (6.4, tussle(1)), "tussle_yield": (6.4, tussle(-1)),
               "idle_itch": (7.2, mole_itch), "idle_nod": (7.4, mole_nod), "idle_sneeze": (5.8, mole_sneeze)}


# ================================================================ the Chorus Moth
from small_antics import antennae, beat, hov, rows as beats, tail, wing  # noqa: E402

R = None
TENT = SA.TENT


def spread_wings(p, s, o, up=3.0, hind_up=3.0):
    """From lying on its back (0) to flat open (1), one side."""
    for hind, h in ((False, up), (True, hind_up)):
        a, b, c, d = TENT[hind]
        wing(p, s, (h - a) * o, ((8 if hind else 2) - b) * o, -c * o, (-4 - d) * o, hind)


def moth_life(p, t, L, w=1.0):
    w *= window(t, 0.0, 0.4, L - 0.4, L)
    b = math.sin(TAU * t / 2.7) * w
    for i in range(3):
        scl(p, f"abdomen_{i + 1}", 1 + 0.05 * math.sin(TAU * t / 2.7 - 0.6 * i) * w, 1 + 0.08 * math.sin(TAU * t / 2.7 - 0.6 * i) * w, 1)
    tail(p, 5 * b, 4 * loop_noise(t, 5.0, 1) * w)
    for s, k in SIDES:
        wing(p, s, 4 * b)
        wing(p, s, 3 * math.sin(TAU * t / 2.7 - 0.5) * w, hind=True)
        antennae(p, 9 * loop_noise(t, 4.0, 3 + k) * w, 9 * loop_noise(t, 5.0, 7 + k) * w, 9 * loop_noise(t, 3.0, 11 + k) * w, s)


def moth_main(t):
    """On its perch: the back end pumps, then rests, then pumps; the wings are laid better on its back, one after the other; it looks somewhere and stays with it;
    one antenna is drawn down, and springs up again; it shifts over to its other feet."""
    def d(t):
        p = {}
        look = keys(t, (0, 0), (0.6, 0), (1.0, 1), (2.8, 1), (3.3, 0.1), (4.4, 0.1), (4.8, -1), (6.8, -1), (7.5, 0))
        lean = keys(t, (0, 0), (1.7, 0), (2.4, 1), (5.2, 1), (6.0, -0.7), (8.0, -0.7), (8.8, 0))
        pump = math.sin(TAU * t / 1.5) * (0.55 + 0.45 * math.sin(TAU * t / 9.0 - 0.6))
        for i in range(3):
            q = math.sin(TAU * t / 1.5 - 0.6 * i) * (0.55 + 0.45 * math.sin(TAU * t / 9.0 - 0.6))
            scl(p, f"abdomen_{i + 1}", 1 + 0.05 * q, 1 + 0.1 * q, 1)
        tail(p, 5 * pump, 5 * loop_noise(t, 9.0, 4) - 4 * lean)
        rot(p, "body", 1.6 * loop_noise(t, 9.0, 6), 3 * look, 4 * lean)
        pos(p, "body", 0.35 * lean, 0.2 * pump, 0)
        rot(p, "head", 7 * window(t, 3.0, 3.4, 4.2, 4.6) - 5 * window(t, 4.7, 5.0, 6.7, 7.2), 20 * look, -5 * look)
        for s, k in SIDES:
            at = 3.2 if k > 0 else 3.55
            lay = window(t, at, at + 0.3, at + 0.4, at + 0.75) + (0.7 * window(t, 7.3, 7.55, 7.6, 7.95) if k < 0 else 0)
            wing(p, s, 3 * loop_noise(t, 9.0, 8 + k) + 4 * pump + 15 * lay, -9 * lay)
            wing(p, s, 3 * loop_noise(t, 9.0, 8 + k) + 3 * pump + 9 * lay, -5 * lay, hind=True)
            antennae(p, 8 * loop_noise(t, 9.0, 12 + k), 11 * loop_noise(t, 9.0, 15 + k), 10 * loop_noise(t, 9.0, 18 + k, (2, 3, 5)), s)
        dip = window(t, 5.3, 5.7, 5.95, 6.02)
        antennae(p, -38 * dip + 16 * settle(t, 6.0, 1, 3, 5), 6 * dip, 24 * dip - 18 * settle(t, 6.03, 1, 3, 5), "l")
        return p
    p = d(t)
    p = merge(p, *[{b: {ch: ([1 / x for x in v] if ch == "scale" else [-x for x in v]) for ch, v in chans.items()} for b, chans in d(0.0).items()}])
    p["_"] = {"off": {1: (0, 0.9 * arc(t, 2.0, 2.3), 0), 5: (0, 0.9 * arc(t, 5.5, 5.8), 0), 3: (0, 0.9 * arc(t, 8.2, 8.5), 0)}}
    return p


def rest_turn(t):
    """It doesn't like how it sits. It goes round on the spot, feet picking, a quarter; stops, feels the edge with its antennae; on, past where it was; back a
    little; settles down on its belly, wings opened once and laid."""
    L, p = 7.6, {}
    moth_life(p, t, L)
    yaw = lambda u: keys(u, (0, 0), (0.4, 0), (1.3, 105), (2.1, 105), (3.2, 262), (3.7, 262), (4.7, 392), (5.1, 392), (5.7, 360), (9, 360))
    R.trek(p, t, lambda u: (0, 0, yaw(u)), L, period=0.24, lift=1.1)
    go = sum(window(t, a, a + 0.15, b - 0.15, b) for a, b in ((0.4, 1.3), (2.1, 3.2), (3.7, 4.7), (5.1, 5.7)))
    feel = window(t, 1.25, 1.45, 1.9, 2.15) + window(t, 3.15, 3.35, 3.55, 3.75)
    sit = arrive(t, 5.8, 6.2, 0.06, 1.8, 5) * (1 - sst(7.0, 7.5, t))
    o = held(t, 5.85, 6.2, 6.3, 6.8)
    rot(p, "body", 9 * feel, 0, 5 * math.sin(TAU * t / 0.24) * go)
    pos(p, "body", 0, 0.5 * go - 0.7 * sit, 0)
    rot(p, "head", 12 * feel, 14 * go + 9 * math.sin(TAU * t / 0.5) * feel, 0)
    tail(p, 8 * go, -16 * go)
    for s, k in SIDES:
        spread_wings(p, s, 0.24 * go + 0.8 * o, 26, 20)
        antennae(p, -26 * feel * (1 + 0.7 * math.sin(TAU * t / 0.3 + k)), 6 * feel + 8 * go, 12 * go, s)
    return p


def rest_nod(t):
    """Its antennae sink, then its head; it leans, slowly, over to one side, until a foot slips off its place: up, wings half open; and sorts itself out."""
    L, p = 7.2, {}
    moth_life(p, t, L, 0.7)
    k = keys(t, (0.2, 0), (1.3, 0.4), (1.7, 0.35), (2.8, 0.85), (3.6, 1.1), (3.72, 1.25), (3.84, 0), (5.6, 0), (6.3, 0.3), (6.8, 0))
    up = snap(t, 3.72, 0.08, 0.3) * (1 - sst(4.3, 4.9, t))
    rot(p, "body", 5 * k - 10 * up, 0, 17 * k - 9 * up)
    pos(p, "body", -0.6 * k, -0.4 * k + 0.5 * up, 0)
    rot(p, "head", 18 * k - 14 * up, 22 * keys(t, (3.9, 0), (4.1, 1), (4.5, 1), (4.8, -0.6), (5.1, -0.6), (5.4, 0)), 9 * k)
    tail(p, 9 * k - 16 * up)
    for s, g in SIDES:
        d = 0 if g > 0 else 0.15
        antennae(p, -30 * keys(t - d, (0.1, 0), (1.0, 0.6), (1.5, 0.5), (2.6, 1), (3.55, 1.1), (3.68, 0)) + 24 * up, 12 * k, 12 * k - 10 * up, s)
        spread_wings(p, s, 0.55 * up + 0.12 * k, 30, 24)
    p["_"] = {"off": {3: (1.2 * window(t, 3.62, 3.7, 3.8, 4.0), 1.3 * arc(t, 3.62, 4.0), 0)}}
    return p


def rest_unfold(t):
    """It stretches: one side's wings, slowly, all the way out and down behind, with the legs under them straight; a shiver at the end; the other side; and both
    are laid back, and laid better."""
    L, p = 7.0, {}
    moth_life(p, t, L, 0.7)
    a, b = arrive(t, 0.4, 1.35, 0.05, 1.2, 4) * (1 - sst(2.2, 2.75, t)), arrive(t, 2.9, 3.7, 0.05, 1.2, 4) * (1 - sst(4.5, 5.05, t))
    q = math.sin(TAU * t / 0.09)
    lay = window(t, 5.3, 5.55, 5.65, 6.0)
    rot(p, "body", -3 * (a + b), 7 * (a - b), -13 * a + 13 * b)
    pos(p, "body", -0.5 * (a - b), 0.6 * (a + b), 0)
    rot(p, "head", 6 * (a + b), -20 * a + 20 * b, 9 * a - 9 * b)
    tail(p, -10 * (a + b), 14 * (a - b))
    for (s, k), w, x in zip(SIDES, (a, b), (window(t, 1.5, 1.65, 2.0, 2.2), window(t, 3.85, 4.0, 4.3, 4.45))):
        spread_wings(p, s, w, -16 + 3 * q * x, -22 + 3 * q * x)
        spread_wings(p, s, 0.35 * lay, 34, 28)
        antennae(p, 16 * w, 22 * w, 8 * w, s)
    return p


TOUCHES = (2.55, 5.05)


def air_visit(t):
    """To a flower. It hangs before it, feelers out, goes in, stands on the air with its forefeet on the petals and pats; is off again backwards as if it had burnt
    itself; slides round to the next side, lying over; and in again."""
    ph = beats(t, [(0, 5.2), (1.5, 4.4), (2.5, 6.0), (3.3, 4.2), (5.0, 6.0), (5.9, 4.6)])
    on = [held(t, a, a + 0.22, a + 0.62, a + 0.74) for a in TOUCHES]
    off = [window(t, a + 0.66, a + 0.8, a + 0.9, a + 1.25) for a in TOUCHES]
    w, back = sum(on), sum(off)
    look = window(t, 1.3, 1.6, 2.4, 2.6) + window(t, 4.3, 4.6, 4.9, 5.1)
    bank = window(t, 3.4, 3.7, 4.2, 4.5) + 0.8 * window(t, 6.0, 6.3, 6.6, 7.0)
    p = hov(ph, 1.05 + 0.25 * back)
    rot(p, "body", 16 * window(t, 0.05, 0.3, 1.1, 1.4) - 16 * w + 6 * look - 26 * back, 0, -30 * bank + 5 * math.sin(TAU * t / 0.9) * look)
    rot(p, "head", 9 * w + 6 * look + 10 * back, 16 * bank + 9 * math.sin(TAU * t / 0.7) * look, 14 * bank)
    tail(p, 24 * w - 18 * back, -20 * bank)
    pos(p, "root", 0, 0.8 * back, -1.6 * w + 0.6 * back)
    for s, k in SIDES:
        pt = max(0.0, math.sin(TAU * t / 0.25 + (0 if k > 0 else math.pi)))
        antennae(p, -16 * look * (0.6 + pt) + 24 * back - 10 * w, 8 * look, -12 * w * pt, s)
        for i in range(2):
            rot(p, f"leg_{i}_{s}", (-52 + 26 * pt) * w - 14 * back, 0, -k * 10 * w)
        rot(p, f"leg_2_{s}", 16 * w, 0, 0)
    sip = held(t, TOUCHES[1] + 0.2, TOUCHES[1] + 0.35, TOUCHES[1] + 0.55, TOUCHES[1] + 0.68)
    rot(p, "proboscis", -48 * sip)
    rot(p, "proboscis_tip", -132 * sip)
    return p


def air_plunge(t):
    """It goes up, wings clapping over its back; at the top it shuts them, tips over, and drops like a leaf that is folded; and just over the ground opens all four at
    once, and is thrown up again by what it has under them."""
    shut = arrive(t, 1.0, 1.12, 0.05, 3, 8) * (1 - sst(1.78, 1.86, t))
    ph = beats(t, [(0, 6.5), (1.0, 0), (1.8, 2.8), (2.5, 4.2)])
    p = hov(ph, 1.15 + 0.4 * window(t, 1.8, 1.9, 2.4, 2.8), flat=shut, up=84)
    turn = 32 * math.sin(TAU * (t - 1.1) / 0.62) * shut
    catch = window(t, 1.78, 1.9, 2.0, 2.4)
    rot(p, "body", -12 * window(t, 0.05, 0.3, 0.8, 1.0) + 74 * shut - 28 * catch, 0, turn)
    rot(p, "head", -26 * shut + 12 * catch, 0, -0.6 * turn)
    tail(p, -20 * shut + 32 * catch, 0.4 * turn)
    pos(p, "root", 0, 1.4 * window(t, 0.85, 1.0, 1.05, 1.2) - 1.8 * catch + 2.0 * window(t, 2.2, 2.5, 2.6, 3.0), 0)
    antennae(p, 34 * shut - 22 * catch, 6 * shut, 14 * shut)
    for s, k in SIDES:
        for i in range(3):
            rot(p, f"leg_{i}_{s}", 26 * shut - 24 * catch, 0, k * 14 * catch)
    return p


DARTS = (1.2, 2.7, 4.2)


def air_dart(t):
    """Low over the ground its wings make the dust jump, and it goes after that dust; stands over it, nothing there; beats again; and the third time it gets it in the
    face, and shakes itself."""
    ph = beats(t, [(0, 4.5), (1.0, 7.5), (1.5, 4.5), (2.5, 7.5), (3.0, 4.5), (4.0, 7.5), (4.35, 8.5), (5.2, 4.2)])
    p = hov(ph, 1.05)
    fan = sum(window(t, a - 0.45, a - 0.2, a - 0.1, a) for a in DARTS)
    dash = sum(window(t, a, a + 0.12, a + 0.35, a + 0.6) for a in DARTS[:2])
    look = sum(window(t, a + 0.5, a + 0.7, a + 0.95, a + 1.1) for a in DARTS[:2])
    face = window(t, 4.2, 4.3, 5.0, 5.3)
    q = lambda d: math.sin(TAU * 7 * (t - d)) * window(t - d, 4.35, 4.45, 4.95, 5.2)
    rot(p, "body", -24 * fan + 34 * dash + 14 * look - 20 * face, 7 * q(0.04), 22 * q(0) + 12 * math.sin(TAU * t / 0.5) * look)
    rot(p, "head", 14 * fan + 26 * look - 12 * dash, 26 * math.sin(TAU * t / 0.5) * look + 18 * q(-0.02), 0)
    tail(p, 18 * fan - 20 * dash + 16 * look, 14 * q(0.08))
    antennae(p, -18 * look + 20 * dash - 20 * face, 10 * look + 14 * face, 18 * q(0.03))
    pos(p, "root", 0, -0.8 * fan - 1.2 * look + 1.6 * face, 0.8 * fan)
    for s, k in SIDES:
        for i in range(3):
            rot(p, f"leg_{i}_{s}", -26 * look, 0, k * 10 * look)
    return p


def air_spiral(t):
    """Up round another of its kind, wingtip to wingtip: lying in the turn, deep beats, head to the other one; at the top it stands up, and falls out of it."""
    ph = beats(t, [(0, 5.0), (0.3, 3.8), (3.4, 6.5), (3.9, 4.5)])
    e = window(t, 0.1, 0.5, 3.2, 3.5)
    top = window(t, 3.3, 3.5, 3.7, 4.0)
    p = hov(ph, 1.1 + 0.25 * e)
    s1 = math.sin(TAU * t / 1.1)
    rot(p, "body", (-14 + 7 * s1) * e - 30 * top, 0, (-33 + 7 * s1) * e)
    rot(p, "head", -6 * e, 32 * e, 18 * e)
    tail(p, 10 * e + 20 * top, (-20 + 9 * s1) * e)
    antennae(p, 14 * e, 14 * e, 16 * math.sin(TAU * t / 0.36) * e)
    pos(p, "root", 0, 1.2 * s1 * e + 1.8 * top, 0)
    return p


def chorus_moth():
    global R
    air, R = SA.Loose("chorus_moth", "hover"), Act("chorus_moth", "rest", legs=SA.MOTH_LEGS)

    class Both:
        def make(self, length, fn, **kw):
            m = air if fn.__name__.startswith("air") else R
            c = m.make(length, fn, **kw)
            self.missed, self.low = m.missed, m.low
            return c
    return Both(), {"rest": (9.0, moth_main, {"loop": True}), "rest_turn": (7.6, rest_turn), "rest_nod": (7.2, rest_nod), "rest_unfold": (7.0, rest_unfold), "air_visit": (7.4, air_visit),
                    "air_plunge": (3.4, air_plunge), "air_dart": (5.8, air_dart), "air_spiral": (4.2, air_spiral)}


MODELS = {"scutter": scutter, "shardmole": shardmole, "chorus_moth": chorus_moth}


def whole(c):
    """A bone that has gone right round counts from nothing again within a thousandth of a second, or the game would turn it all the way back."""
    for tracks in c["bones"].values():
        keys = tracks.get("rotation")
        if not isinstance(keys, dict) or "vector" in keys:
            continue
        ks = [(float(t), k.get("vector") or k["post"]["vector"]) for t, k in keys.items()]
        if any(isinstance(x, str) for _, v in ks for x in v) or not any(abs(a - b) > 300 for (_, v), (_, w) in zip(ks, ks[1:]) for a, b in zip(v, w)):
            continue
        out, was = {}, None
        for t, v in ks:
            if was and any(abs(a - b) > 300 for a, b in zip(v, was)):
                out["%.4f" % (t - 0.0005)] = {"vector": [round(a - 360 * round((a - b) / 360), 3) for a, b in zip(v, was)]}
            out["%.4f" % t if t else "0.0"] = {"vector": v}
            was = v
        tracks["rotation"] = out
    return c


def main(args):
    for a in args or MODELS:
        name, _, only = a.partition(":")
        stage, clips = MODELS[name]()
        out = {}
        for n, (length, fn, *kw) in clips.items():
            if only and n not in only.split(","):
                continue
            out[n] = whole(stage.make(length, fn, **(kw[0] if kw else {})))
            print("%-14s %-16s feet off their spots by at most %.2f px" % (name, n, stage.missed))
        write(name, out)


if __name__ == "__main__":
    main(sys.argv[1:])
