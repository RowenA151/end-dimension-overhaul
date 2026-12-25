#!/usr/bin/env python3
"""What the dragons, their young and the Wyrms do with themselves (alive/antic/GreatPastimes.java), and the newer of their small
habits. Like great_antics.py's, each clip lies over whatever its body is at, so it begins and ends at nothing; the ones that
need the creature to turn, walk or fall say so, and the act beside their row does that.

- An Eyas is a kitten with wings: everything is a hunt, most of it goes wrong, and it looks round to see who saw.
- The Eyrie Sovereign is a very old, very big cat. The Ragwing is a stray dog. The Veilwing is a heron.
- A Wyrm is an otter; the Elder Wyrm is a whale. A Wyrm's shadow is a cloth nobody is holding.

Usage (repo root): python3 scripts/models/great_pastimes.py [model ...]   (replaces only these clips; after the model's own scripts)
"""
import math
import os
import subprocess
import sys

os.environ.setdefault("OPENBLAS_NUM_THREADS", "1")

import animlib
from dragon_stage import Pose, Stage, aim, bump, ease, keys, ring, strike, turn, wave
from great_antics import along, anywhere, between

TAU = 2 * math.pi


def hops(t, *spans):
    """Off the ground between each a and b: 0..1..0, as a thing thrown up comes down."""
    for a, b in spans:
        if a < t < b:
            v = (t - a) / (b - a)
            return 4 * v * (1 - v)
    return 0.0


def buzz(t, freq, a, b, c, d):
    return bump(a, b, c, d, t) * math.sin(TAU * freq * t)


def loosely(cls):
    """Legs that may come off the ground altogether: p.loose[leg] = (k, {bone: (x, y, z)}) lays those turns over the planted leg, k of the way."""
    class Loose(cls):
        def settle(self, pose):
            free = getattr(pose, "loose", {})
            off = super().settle(pose)
            for leg, (k, turns) in free.items():
                for b in self.legs[leg].bones:
                    pose.r[b] = between(pose.r.get(b, [0, 0, 0]), turns.get(b, (0, 0, 0)), k)
            return 0.0 if any(k > 0.05 for k, _ in free.values()) else off
    return Loose


def grounded(cls):
    """Its head comes down on the ground and no further: what a clip bends too far, the neck takes back."""
    class Grounded(cls):
        floor = True

        def settle(self, pose):
            off = super().settle(pose)
            if self.floor:
                for _ in range(6):
                    y = min(self.lowest(pose, b) for b in ("head", "jaw"))
                    if y > 0.3:
                        break
                    pose.rot("neck_2", -0.8 * (0.5 - y)).rot("neck_1", -0.3 * (0.5 - y))
            return off
    return Grounded


def standing(st, E, clips, through=()):
    """`through`: those that let the head down past the ground they stand on, or lie on their back."""
    for name, (length, fn) in clips.items():
        st.floor = name not in through
        st.clip(name, length, fn, base=E.STAND, over=E.STAND)
    st.floor = False


# ---------------------------------------------------------------- the Eyas
def eyas():
    import eyrie_sovereign_anims as E
    import eyas_anims as Y
    from eyas_anims import brush, ears, spines, wag
    from eyrie_sovereign_anims import FORE, HIND, SIDES, breathe, face, grip, neck, shift
    st = grounded(loosely(Y.Nestling))("young_dragon", E.LEGS, without=("heart", "mace"))
    tail = E.tail

    def paws(p, k, fold, paddle=lambda i: 0.0):
        """All four in the air, k of the way: fold 1 drawn in to its belly, 0 stretched out."""
        p.loose = getattr(p, "loose", {})
        for i, (sx, s) in enumerate(SIDES):
            a, b = paddle(i), paddle(i + 2)
            p.loose["fore_" + s] = (k, {"foreleg_upper_" + s: (30 * fold - 40 * (1 - fold) + 22 * a, 0, 14 * sx), "foreleg_lower_" + s: (-88 * fold - 14 + 26 * a, 0, 0), "forefoot_" + s: (52 * fold + 16 * a, 0, 0)})
            p.loose["hind_" + s] = (k, {"hindleg_upper_" + s: (-34 * fold + 14 * (1 - fold) + 20 * b, 0, 20 * sx), "hindleg_lower_" + s: (30 * fold + 16 * b, 0, 0), "hindleg_hock_" + s: (-16 * fold, 0, 0), "hindfoot_" + s: (24 + 18 * b, 0, 0)})
        return p

    def spread(p, k, up=0.0, both=(1, -1)):
        """Its wings let out from its sides, k 0..1, raised by `up` degrees."""
        d = Pose()
        E.folded(d, -0.94 * k, arm=(0.36, -0.30, 0.89))
        for sx, s in SIDES:
            if sx not in both:
                continue
            for n, v in d.r.items():
                if n.endswith("_" + s):
                    p.rot(n, *v)
            for n, v in d.s.items():
                if n.endswith("_" + s):
                    p.scale(n, *v)
            p.side("wing_arm", sx, 0, 0, -up)
        return p

    def sit(p, k, slump=0.0):
        """Down on its rump, forefeet before it."""
        shift(p, 0, -9 * k, 7 * k, -24 * k)
        for f in HIND:
            p.step(f, 4 * k, 0, -5 * k)
        neck(p, *(v * k for v in (10, 8, 4, 0, 4)))
        tail(p, lambda i: ((13, 7, 3, 0, 0, -2, -2, -1)[i] * k, 0))
        return p

    # ---- pastimes ----
    def tail_whirl(p, t, u):
        """Something is following it. It looks round, slowly; snaps; it's gone; then it goes for it in earnest, round and round
        (the act turns it), until the ground goes on without it and it sits down hard."""
        k = keys(t, (0.1, 0), (0.65, 0.8), (1.05, 0.75), (1.4, 1), (3.55, 1), (3.95, 0))
        run = bump(1.35, 1.7, 3.35, 3.75, t)
        bites = sum(bump(a, a + 0.1, a + 0.14, a + 0.32, t) for a in (0.98, 1.62, 2.2, 2.74, 3.2))
        gape = sum(bump(a - 0.2, a, a + 0.03, a + 0.12, t) for a in (0.98, 1.62, 2.2, 2.74, 3.2))
        flick = bump(0.25, 0.4, 0.45, 0.65, t) + bump(0.75, 0.88, 0.95, 1.1, t)
        shift(p, 3 * k, -5 * k + 1.6 * run * abs(math.sin(TAU * 3.6 * t)), 0, 3 * run, 12 * k, 6 * k + 5 * run)
        p.rot("chest", 0, 15 * k, 0).rot("hips", 0, -18 * k, 0)
        neck(p, *(v * k for v in (12, 12, 4, -2, 2)), y=[v * k for v in (24, 28, 28, 22, 12)], z=[0, 0, 0, 0, 12 * k])
        neck(p, 5 * bites, 4 * bites, y=[6 * bites] * 5)
        tail(p, lambda i: (-2 * k, (-12 - 0.6 * i) * k + (1 + 0.9 * i) * flick + (3 + 0.9 * i) * bites * 0.6))
        for i, leg in enumerate(E.LEGS):  # its feet hurry round under it
            c = math.sin(TAU * (3.6 * t + (0, 0.5, 0.75, 0.25)[i]))
            p.step(leg, 2 * run, 7 * run * max(0, c), 3 * run * math.cos(TAU * (3.6 * t + (0, 0.5, 0.75, 0.25)[i])), 14 * run * max(0, c))
        p.both("wing_arm", 0, 0, -20 * run).both("wing_fore", 0, -26 * run, 0)
        # the world goes on
        d = bump(3.55, 3.85, 5.1, 5.7, t)
        w = TAU * 1.15 * (t - 3.6)
        shift(p, 4 * d * math.sin(w), 0, 0, 0, 0, 7 * d * math.sin(w) * (1 - ease(4.3, 4.6, t)))
        neck(p, *(5 * d * math.cos(w - 0.3 * i) for i in range(5)), y=[3.4 * d * math.sin(w - 0.3 * i) for i in range(5)], z=[4.5 * d * math.sin(w - 0.3 * i) for i in range(5)])
        s = bump(4.2, 4.42, 5.3, 6.1, t)
        sit(p, s + 0.16 * ring(4.42, 3, 6, t))
        sh = buzz(t, 7, 5.15, 5.3, 5.5, 5.75)
        neck(p, z=[2 * sh, 3 * sh, 4 * sh, 6 * sh, 16 * sh])
        ears(p, 0.9 * k - 1.0 * run - 0.5 * d + 0.4 * sh, 0.9 * k - 1.0 * run - 0.7 * d - 0.4 * sh, 0.6 * d)
        spines(p, lambda i: 0.5 * flick + 0.6 * run + 1.3 * bump(4.4 + 0.012 * i, 4.5 + 0.012 * i, 4.8, 5.4, t))
        face(p, 27 * gape + 5 * d, 0, 0.8 * max(k, s), 0.45 * d)
        p.rot("tongue", -10 * d)
        brush(p, 0, 1.2 * run)

    def mote_bat(p, t, u):
        """A mote goes by (the act lets it). The head goes where it goes; up on its haunches, one paw at it, the other, both; it
        crouches, jumps, has it: under this paw? under that one? And there it goes, up past its nose."""
        x = keys(t, (0, 0), (0.45, 1), (0.95, -0.7), (1.45, 0.6), (1.8, 0), (2.9, 0.3), (3.4, 0), (7, 0))  # + its left
        y = keys(t, (0, 0), (0.45, 0.4), (0.95, 1), (1.45, 0.4), (1.9, 1), (2.8, 0.9), (3.15, 0.1), (3.5, 0.6), (3.8, 0))
        look = bump(0, 0.3, 3.3, 3.7, t)
        neck(p, *(-v * y for v in (5, 5, 3, 1, 14)), y=[-v * x for v in (3, 5, 7, 9, 16)], z=[0, 0, 0, 3 * x, 13 * x])
        c1 = bump(0.2, 0.7, 1.4, 1.7, t)
        up = keys(t, (1.55, 0), (1.95, 1.08), (2.2, 1), (2.75, 1), (3.0, 0))
        shift(p, -2 * x * look, -5 * c1 - 4 * up, 9 * up, 3 * c1 - 46 * up, 0, 3 * math.sin(TAU * 1.7 * t) * up)
        neck(p, *(v * up for v in (16, 12, 8, 4, 4)))
        for f in HIND:
            p.step(f, 3 * up, 0, -7 * up)
        tail(p, lambda i: ((17, 8, 4, 0, -2, -3, -2, -2)[i] * up, (2 + i) * 0.7 * up * math.sin(TAU * 1.7 * t - 0.3 * i)))
        hit = {"fore_right": bump(2.0, 2.12, 2.16, 2.34, t) + bump(2.5, 2.62, 2.66, 2.82, t), "fore_left": bump(2.24, 2.36, 2.4, 2.58, t) + bump(2.54, 2.66, 2.7, 2.84, t)}
        for (sx, s), leg in zip(SIDES, FORE):
            a = hit[leg]
            p.step(leg, (2 - 7 * a) * up, (42 + 15 * a) * up, (-11 - 16 * a) * up, (62 - 88 * a) * up)
            grip(p, leg, 0.8 * up * (1 - 2.2 * a))
        # down, a wait that is hard to keep, and off
        c2 = bump(2.85, 3.08, 3.36, 3.46, t)
        shift(p, 2.4 * buzz(t, 6, 3.0, 3.08, 3.3, 3.4), -9 * c2, 5 * c2, 9 * c2)
        neck(p, *(v * c2 for v in (12, 8, -2, -10, -14)))
        h = hops(t, (3.42, 3.92))
        dn = bump(3.86, 3.96, 5.6, 6.1, t)
        shift(p, 0, 27 * h - 10 * dn - 3 * ring(3.94, 3, 6, t) * dn, -3 * h + 6 * dn, -15 * h + 16 * dn)
        for leg in E.LEGS:
            p.step(leg, 0, 27 * h, (-14 if leg in FORE else 11) * h, 20 * h)
        for f in FORE:
            p.step(f, -6 * dn, 0, -10 * dn, 0, -7 * dn)
        p.both("wing_arm", 0, 0, -36 * h - 6 * dn).both("wing_fore", 0, -70 * h, 0)
        neck(p, *(v * dn for v in (26, 18, 4, -8, 6)))
        # under this one? under that one?
        l, r = bump(4.25, 4.5, 4.75, 5.0, t), bump(4.95, 5.2, 5.4, 5.6, t)
        for leg, a, sx in (("fore_left", l, 1), ("fore_right", r, -1)):
            p.step(leg, 4 * a, 11 * a, -2 * a, 30 * a)
            neck(p, 2 * a, 3 * a, 3 * a, 3 * a, 10 * a, y=[-v * sx * a for v in (3, 5, 6, 7, 9)], z=[0, 0, 0, 5 * sx * a, 26 * sx * a])
        # out from between them
        o = keys(t, (5.5, 0), (5.72, 0.25), (6.1, 1.1), (6.45, 1), (7.0, 0))
        neck(p, *(-v * o for v in (12, 10, 6, 2, 22)), z=[0, 0, 0, -4 * o, -14 * o])
        ears(p, 1.0 * look + 0.9 * (l + r) + 1.1 * o - 0.8 * dn * (1 - l - r) * (1 - min(1, o)), 1.0 * look - 0.2 * r + 1.1 * o - 0.8 * dn * (1 - l - r) * (1 - min(1, o)), 0.4 * o)
        spines(p, lambda i: 0.8 * c2 + 1.0 * h)
        face(p, 12 * (hit["fore_right"] + hit["fore_left"]) + 20 * h, 0, 0.9 * look + 0.8 * o)
        wag(p, lambda q: (bump(0.2, 0.6, 1.4, 1.8, t) * 0.5 + bump(4.2, 4.5, 5.4, 5.8, t)) * math.sin(TAU * 2.6 * (t - q)))
        brush(p, 0, 1.0 * h)

    def brink_peek(p, t, u):
        """At an edge: on its elbows, paws over it, and its head hung down to see what is underneath. Its nose pushes a crumb
        over; it listens for it, one ear and then the other; and when it lands, a long way down, it's the Eyas that jumps."""
        j = bump(4.55, 4.66, 4.85, 5.35, t)
        k = keys(t, (0, 0), (0.75, 0.75), (1.0, 0.72), (1.45, 1), (4.52, 1), (4.68, -0.1), (5.2, 0), (5.7, 0.62), (6.7, 0.62), (7.5, 0))
        kk = max(0, k)
        sway = math.sin(TAU * 0.55 * t)
        shift(p, 1.2 * sway * kk, -12 * k + 9 * hops(t, (4.54, 4.86)), -7 * k + 12 * j, 15 * k - 6 * j, 0, 1.5 * sway * kk)
        for i, f in enumerate(FORE):
            p.step(f, 0, -5 * kk + 12 * hops(t, (4.55, 4.86)), -9 * kk + 12 * j, 46 * kk)
            grip(p, f, 0.9 * kk + 0.4 * wave(1.3 * t, 0.5 * i) * kk)
        for f in HIND:
            p.step(f, 0, 9 * hops(t, (4.55, 4.86)), 9 * j)
        lk = keys(t, (1.4, 0), (1.8, 1), (2.15, 0.9), (2.5, -0.3), (3.0, 0), (5.7, 0), (6.0, -0.8), (6.4, -0.7), (6.9, 0))
        neck(p, *(v * k for v in (38, 30, 20, 8, 2)), y=[-v * lk for v in (4, 6, 9, 11, 16)], z=[0, 0, 0, 0, 12 * lk])
        n = bump(2.45, 2.6, 2.64, 2.85, t)
        neck(p, -3 * n, -3 * n, 0, 4 * n, 15 * n)
        hear = bump(2.9, 3.2, 4.45, 4.55, t)
        neck(p, 3 * hear, 3 * hear, y=[0, 0, 0, 0, 5 * hear], z=[2 * hear, 3 * hear, 5 * hear, 8 * hear, 20 * hear])
        neck(p, *(v * j for v in (-12, -10, -2, 8, 10)))
        ears(p, 0.8 * kk + 0.7 * hear * (0.5 + 0.5 * math.sin(TAU * 1.1 * t)) - 1.9 * j, 0.8 * kk - 0.6 * hear * (0.5 + 0.5 * math.sin(TAU * 1.1 * t)) - 1.9 * j)
        spines(p, lambda i: 2.0 * bump(4.56 + 0.012 * i, 4.66 + 0.012 * i, 5.0, 5.7, t))
        tail(p, lambda i: (((8, 7, 5, 3, 1, 0, 0, 0)[i]) * kk + 8 * j, 0))
        wag(p, lambda q: kk * (1 - hear) * math.sin(TAU * 1.5 * (t - q)) + 0.25 * hear * math.sin(TAU * 0.7 * (t - q)), 1.3)
        p.both("wing_arm", 0, 0, -10 * kk - 32 * j).both("wing_fore", 0, -10 * kk - 48 * j, 0)
        face(p, 12 * j, 0, 0.9 * kk + 1.0 * j)
        brush(p, 0, 1.6 * j)

    def leap_practise(p, t, u):
        """At an edge, and today it is going to fly from it. It draws itself up; it opens its wings, one a little after the other;
        three beats to be sure; down, down, its rump going; and a foot slips. (The act has it from there.)"""
        a = bump(0.1, 0.7, 2.3, 2.6, t)
        w = bump(0.6, 1.25, 3.3, 3.8, t)
        fl = bump(1.25, 1.5, 2.2, 2.45, t)
        c = bump(2.25, 2.6, 2.95, 3.1, t)
        slip = ease(2.95, 3.15, t) * (1 - ease(3.4, 3.8, t))
        shift(p, 2.6 * buzz(t, 4.2, 2.45, 2.6, 2.85, 3.0), 4 * a - 10 * c - 7 * slip, 2 * a + 6 * c - 14 * slip, -9 * a + 10 * c + 22 * slip, 0, 9 * slip)
        spread(p, 1.0 * w, 10 * w)
        p.side("wing_arm", -1, 0, 0, 14 * bump(0.6, 0.85, 0.95, 1.3, t))
        q = Pose()
        E.beat(q, (t * 2.7) % 1, 0.8, 0.5)
        for n, r in q.r.items():
            p.rot(n, *(x * fl for x in r))
        neck(p, *(v * a for v in (-10, -8, -2, 4, 6)), y=[0, 0, 0, 0, -10 * bump(0.75, 0.95, 1.05, 1.25, t)])
        neck(p, *(v * c for v in (14, 10, -2, -12, -12)))
        neck(p, *(v * slip for v in (-14, -14, -8, 0, -10)))
        for i, f in enumerate(FORE):
            p.step(f, 0, 1.5 * abs(buzz(t, 3, 2.4, 2.6, 2.8, 2.95)) - (14 if i else 5) * slip, -5 * c - (16 if i else 8) * slip, 40 * slip)
        ears(p, 0.9 * a + 0.7 * c - 2.0 * slip)
        tail(p, lambda i: (3 * a + (5 - 0.5 * i) * c + 9 * slip, 0))
        wag(p, lambda d: bump(2.4, 2.55, 2.85, 3.0, t) * math.sin(TAU * 4.2 * (t - d)))
        spines(p, lambda i: 0.8 * a + 1.8 * slip)
        breathe(p, bump(0.1, 0.8, 1.0, 1.5, t) + bump(2.1, 2.4, 2.8, 3.0, t), 1.6)
        face(p, 24 * slip, 0, 0.7 * a + slip)
        brush(p, 0, 0.8 * w)

    def flail_play(p, t, u):
        """In the air before it meant to be: wings straight up, legs running, the whole of it going over backwards; and then the
        wings catch, and it hangs there astonished. (Over any flight.)"""
        a = bump(0, 0.12, 0.75, 1.15, t)
        cat = bump(0.85, 1.05, 1.2, 1.7, t)
        p.rot("body", 26 * keys(t, (0, 0.6), (0.4, 1), (0.8, -0.9), (1.2, -0.5), (1.7, 0)), 0, 30 * keys(t, (0, 0), (0.25, 1), (0.6, -0.8), (0.95, 0.3), (1.6, 0)))
        p.both("wing_arm", 0, 0, -46 * a + 14 * cat).both("wing_fore", 0, 24 * a, 22 * a)
        Y.pedal(p, (3.4 * t) % 1, 2.3 * a)
        neck(p, *(v * a for v in (-14, -12, -4, 4, 8)), y=[6 * a * math.sin(TAU * 2.2 * t)] * 5)
        tail(p, lambda i: (7 * a - 3 * cat, 4 * a * math.sin(TAU * 2.2 * t - 0.4 * i)))
        ears(p, -1.2 * a + 1.3 * cat)
        spines(p, lambda i: 2.0 * a)
        face(p, 26 * a, 0, 1.0 * max(a, cat))

    def bough_gnaw(p, t, u):
        """Takes hold of the end of a bough and pulls. Digs its feet in, leans on it, worries it; it has moved! It hasn't: the
        teeth slip and it's on its rump. It considers the bough. Then once more, from lower down."""
        g1, g2 = bump(0.25, 0.55, 2.75, 2.85, t), bump(4.55, 4.8, 5.75, 6.0, t)
        g = g1 + g2
        pull = keys(t, (0.55, 0), (0.95, 0.8), (1.2, 0.45), (1.6, 0.95), (1.85, 0.6), (2.75, 1.1), (2.9, 1.1), (3.3, 0), (4.8, 0), (5.1, 0.8), (5.4, 0.5), (5.7, 0.9), (6.1, 0))
        q = buzz(t, 4.4, 1.7, 1.85, 2.6, 2.75) + buzz(t, 4.4, 5.05, 5.15, 5.5, 5.65)
        shift(p, 2.6 * q, -6 * g - 4 * pull, -8 * g + 15 * pull, 9 * g - 13 * pull, 0, 3 * q)
        neck(p, *(v * g for v in (22, 14, -4, -16, -8)))
        neck(p, *(v * pull * min(1, g + 0.2) for v in (10, 8, 0, -8, -16)), y=[4 * q, 5 * q, 6 * q, 7 * q, 9 * q], z=[0, 0, 0, 5 * q, 13 * q])
        face(p, 24 * (bump(0.15, 0.4, 0.45, 0.58, t) + bump(4.45, 4.65, 4.7, 4.82, t)) + 6 * g, 0.7 * g, -0.6 * g)
        for i, f in enumerate(FORE):
            s = bump(0.95 + 0.7 * i, 1.08 + 0.7 * i, 1.12 + 0.7 * i, 1.28 + 0.7 * i, t)
            p.step(f, 2 * g, 5 * s, -7 * g + 3 * s, 14 * s)
            grip(p, f, -0.7 * g)
        for i, f in enumerate(HIND):
            s = bump(1.3 + 0.8 * i, 1.42 + 0.8 * i, 1.46 + 0.8 * i, 1.6 + 0.8 * i, t)
            p.step(f, 2 * g, 5 * s, 6 * g, 12 * s)
            grip(p, f, 1.0 * g)
        # there it goes
        b = bump(2.84, 3.05, 4.2, 4.6, t)
        sit(p, b + 0.2 * ring(3.05, 3, 6, t))
        neck(p, *(v * bump(2.82, 2.98, 3.1, 3.5, t) for v in (-20, -14, -4, 6, -12)))
        for i, f in enumerate(FORE):
            up = bump(2.86, 3.0, 3.08, 3.3 + 0.08 * i, t)
            p.step(f, 5 * up, 17 * up, -9 * up, 10 * up)
        co = keys(t, (3.4, 0), (3.62, 1), (3.95, 1), (4.1, -0.8), (4.35, -0.8), (4.55, 0))
        neck(p, y=[0, 0, 0, 2 * co, 5 * co], z=[2 * co, 3 * co, 5 * co, 8 * co, 24 * co])
        p.both("wing_arm", 0, 0, -10 * g - 34 * bump(2.84, 2.98, 3.1, 3.6, t)).both("wing_fore", 0, -52 * bump(2.84, 2.98, 3.1, 3.6, t), 0)
        ears(p, -0.8 * g + 1.0 * b * (0.4 + 0.6 * co) - 1.2 * bump(2.84, 2.95, 3.1, 3.4, t), -0.8 * g + 1.0 * b * (0.4 - 0.6 * co) - 1.2 * bump(2.84, 2.95, 3.1, 3.4, t))
        spines(p, lambda i: 0.9 * g + 1.4 * bump(2.85 + 0.012 * i, 2.95 + 0.012 * i, 3.2, 3.8, t))
        tail(p, lambda i: ((6 - 0.6 * i) * g, 0))
        wag(p, lambda d: g * math.sin(TAU * 2.8 * (t - d)))
        l = bump(5.95, 6.05, 6.15, 6.3, t)
        p.rot("jaw", 9 * l).pos("tongue", 0, 0, -4 * l).rot("tongue", -16 * l)

    def small_roar(p, t, u):
        """Does what the grown one does. Draws itself up as tall as it goes; the wings go out, all the way; it fills, and fills; the
        whole of it goes into it; and what comes is a squeak and three sparks. It shuts its mouth. Did anyone see?"""
        a = keys(t, (0.1, 0), (1.1, 1), (1.65, 1.06), (1.9, 1), (2.7, 1), (3.0, 0))
        f = bump(0.9, 1.6, 1.72, 1.85, t)
        r = bump(1.72, 1.86, 2.45, 2.65, t)
        q = r * math.sin(TAU * 11 * t)
        shift(p, 0.4 * q, 5 * a - 3 * r, 6 * f - 9 * r, -14 * a - 4 * f + 13 * r)
        neck(p, *(v * a for v in (-6, -8, -2, 6, 6)))
        neck(p, *(v * f for v in (-14, -10, 0, 12, 14)))
        neck(p, *(v * r for v in (22, 14, 0, -16, -26)), z=[0, 0, 0, 0.6 * q, 1.4 * q])
        spread(p, 1.0 * bump(0.35, 1.25, 2.75, 3.05, t), 20 * a + 8 * r + 1.5 * q)
        breathe(p, f, 3)
        face(p, 40 * r + 2 * q, 0, -0.9 * r, 0.7 * r)
        p.rot("tongue", -12 * r)
        ears(p, 0.7 * a - 1.9 * r)
        spines(p, lambda i: 1.6 * bump(0.4 + 0.05 * i, 0.7 + 0.05 * i, 2.4, 2.9, t))
        tail(p, lambda i: ((3 + 0.3 * i) * a, 0))
        # a hiccup, and who saw?
        h = bump(2.86, 2.94, 2.98, 3.14, t)
        shift(p, 0, 5 * h)
        neck(p, -5 * h, -4 * h, 0, 5 * h, 10 * h)
        s = bump(2.95, 3.15, 4.4, 4.8, t)
        w = keys(t, (3.15, 0), (3.3, 1), (3.7, 1), (3.86, -1), (4.3, -1), (4.6, 0))
        shift(p, 0, -6 * s, 0, 2 * s)
        neck(p, *(v * s for v in (12, 10, 2, -8, -12)), y=[-v * w for v in (6, 10, 14, 16, 24)])
        ears(p, 0.4 * s + 0.6 * w, 0.4 * s - 0.6 * w)
        face(p, 0, 0, 0.9 * s, 0.9 * bump(3.74, 3.78, 3.8, 3.88, t))
        wag(p, lambda d: 0.35 * s * math.sin(TAU * 2 * (t - d)))
        brush(p, 0, 1.0 * a)

    def roll_shake(p, t, u):
        """Nose to the ground, a shoulder after it, and over: on its back with all four feet in the air, wriggling, wings anyhow; a
        moment of doing nothing at all upside down; then it flops back, gets up in the wrong order and shakes it all off."""
        n = bump(0, 0.4, 0.75, 1.15, t)
        neck(p, *(v * n for v in (28, 20, 4, -10, 8)), y=[-4 * n, -6 * n, -8 * n, -8 * n, -10 * n], z=[0, 0, 0, 0, 14 * n])
        o = keys(t, (0.55, 0), (1.45, 1.04), (1.7, 1), (4.1, 1), (4.75, 0.45), (4.95, 0.4), (5.4, 0))  # how far over
        w = bump(1.45, 1.75, 3.0, 3.3, t)
        s = math.sin(TAU * 1.75 * t)
        lie = keys(t, (0.3, 0), (1.0, 0.85), (1.45, 1), (4.2, 1), (4.8, 0.85), (5.45, 0))
        shift(p, -4 * lie * (1 - o), -35 * lie + 1.4 * w * abs(s), 0, 6 * n, 9 * w * s, 172 * o + 8 * w * s)
        p.rot("chest", 0, -9 * w * s, 0).rot("hips", 0, 11 * w * s, 0)
        still = bump(3.1, 3.4, 3.9, 4.2, t)
        paws(p, ease(0.5, 0.9, t) * (1 - ease(4.75, 5.35, t)), 0.62 + 0.2 * still - 0.2 * w, lambda i: w * math.sin(TAU * 1.75 * t + (0.3, 2.6, 1.7, 4.3)[i]))
        neck(p, *(v * o for v in (30, 26, 14, 4, -14)), y=[(8 + i) * w * math.sin(TAU * 1.75 * t - 0.4 * i) for i in range(5)])
        neck(p, y=[0, 0, 4 * still, 6 * still, 12 * still])
        spread(p, 0.42 * bump(0.8, 1.5, 3.9, 4.5, t), -18 * o)
        tail(p, lambda i: ((3 - 0.2 * i) * o, (3 + 1.2 * i) * w * math.sin(TAU * 1.75 * t - 0.5 * i - 1) + 2.0 * still * math.sin(TAU * 0.8 * t - 0.4 * i)))
        ears(p, 0.6 * n - 0.8 * o, None, 0.7 * o)
        face(p, 9 * o + 5 * w, 0, 0, 0.75 * w + 0.4 * still)
        p.rot("tongue", -8 * o)
        k = lambda d: bump(5.45 + d, 5.6 + d, 6.0 + d, 6.35 + d, t) * math.sin(TAU * 6 * (t - d))
        neck(p, z=[4 * k(0.04), 5 * k(0.03), 7 * k(0.02), 9 * k(0.01), 18 * k(0)])
        p.rot("chest", 0, 0, 6 * k(0.08)).rot("hips", 0, 0, 7 * k(0.14))
        for i, b in enumerate(E.TAIL):
            p.rot(b, 0, 6 * k(0.16 + 0.02 * i), 0)
        p.both("wing_arm", 0, 0, -14 * bump(5.45, 5.65, 6.0, 6.4, t) + 7 * k(0.1)).both("wing_fore", 0, -20 * bump(5.45, 5.65, 6.0, 6.4, t), 0)
        ears(p, 0.7 * k(0.02), -0.7 * k(0.02))
        spines(p, lambda i: 1.7 * bump(5.4 + 0.02 * i, 5.6 + 0.02 * i, 6.1, 6.7, t))
        face(p, 0, 0, 0, bump(5.4, 5.5, 6.0, 6.2, t))

    def tread_tend(p, t, u):
        """Makes its bed, of nothing: nose to its tail it goes round where it stands (the act turns it), treads it down with its
        forefeet, left, right, left, not good enough; and once more round. (It lies down as this ends.)"""
        k = bump(0.1, 0.7, 4.7, 5.4, t)
        go = bump(0.3, 0.7, 1.9, 2.3, t) + bump(3.7, 4.0, 4.7, 5.1, t)
        kn = bump(2.1, 2.4, 3.5, 3.8, t)
        shift(p, 0, -6 * k - 4 * kn, 3 * kn, 3 * k + 5 * kn, 8 * k, 4 * k * go)
        p.rot("chest", 0, 11 * k, 0).rot("hips", 0, -13 * k, 0)
        neck(p, *(v * k for v in (22, 16, 6, -4, 2)), y=[v * k * (1 - 0.8 * kn) for v in (18, 22, 22, 18, 10)])
        for i, leg in enumerate(E.LEGS):
            c = math.sin(TAU * (2.1 * t + (0, 0.5, 0.75, 0.25)[i]))
            p.step(leg, 0, 6 * go * max(0, c), 3 * go * math.cos(TAU * (2.1 * t + (0, 0.5, 0.75, 0.25)[i])), 14 * go * max(0, c))
        for i, f in enumerate(FORE):
            c = max(0, math.sin(TAU * (1.5 * t + 0.5 * i)))
            p.step(f, 0, 9 * kn * c, -5 * kn, 18 * kn * c)
            grip(p, f, kn * (1.0 - 2.0 * c))
        shift(p, 2.0 * kn * math.sin(TAU * 1.5 * t))
        neck(p, 2 * kn * math.sin(TAU * 1.5 * t), z=[0, 0, 0, 0, 9 * kn * math.sin(TAU * 0.75 * t)])
        tail(p, lambda i: (-2 * k, (-10 - 0.5 * i) * k * (1 - 0.7 * kn)))
        ears(p, -0.2 * k, None, 0.5 * k)
        face(p, 0, 0, 0, 0.4 * k + 0.35 * kn)
        spines(p, -0.3 * k)

    def hop_up(p, t, u):
        """0.75 s: up on to something, with more wing than it takes."""
        c = bump(0, 0.12, 0.16, 0.24, t)
        h = bump(0.16, 0.34, 0.42, 0.6, t)
        d = bump(0.52, 0.6, 0.62, 0.75, t)
        shift(p, 0, -8 * c + 5 * h - 6 * d, 0, 8 * c - 18 * h + 7 * d)
        for leg in E.LEGS:
            p.step(leg, 0, 9 * h, (-8 if leg in FORE else 7) * h, 24 * h)
        p.both("wing_arm", 0, 0, -44 * h).both("wing_fore", 0, -80 * h, 0)
        neck(p, *(v * c for v in (10, 8, 0, -8, -10)))
        ears(p, 0.8 * c - 0.9 * h + 0.8 * d)
        spines(p, lambda i: 0.9 * h)

    # ---- with others ----
    def ambush_play(p, t, u):
        """A tail, a very big one, and its end moved. Flat; the rump going; now! It lands on where the end was. It is over there: now!
        It has it, in both arms, and kicks it; and is told, by the tail, that that will do."""
        c1, c2 = bump(0, 0.3, 1.0, 1.12, t), bump(1.7, 1.86, 2.0, 2.1, t)
        c = c1 + c2
        h = hops(t, (1.08, 1.5)) + 1.2 * hops(t, (2.06, 2.52))
        x = keys(t, (1.05, 0), (1.5, -1), (2.05, -1), (2.52, 0.35), (3.6, 0.3), (4.4, 0))
        shift(p, 13 * x + 2.6 * buzz(t, 5, 0.3, 0.45, 0.9, 1.0), -10 * c + 23 * h, 4 * c, 10 * c - 12 * h, -10 * bump(1.55, 1.75, 2.1, 2.4, t))
        for leg in E.LEGS:
            sx = 1 if leg.endswith("left") else -1
            p.step(leg, 13 * x * sx, 23 * h, (-11 if leg in FORE else 9) * h, 22 * h)
        neck(p, *(v * c for v in (12, 8, -2, -10, -14)))
        lk = bump(1.5, 1.66, 2.0, 2.3, t)
        neck(p, y=[-v * lk for v in (5, 8, 11, 12, 16)])
        a = bump(2.46, 2.6, 3.75, 4.1, t)  # it has it
        kick = bump(2.75, 2.9, 3.5, 3.7, t)
        s = math.sin(TAU * 3.2 * t)
        shift(p, 0, -13 * a, 2 * a, 12 * a, 0, 38 * a + 4 * kick * s)
        neck(p, *(v * a for v in (26, 18, 8, 0, 4)), y=[5 * kick * s] * 5, z=[0, 0, 0, 0, 10 * a])
        for i, f in enumerate(FORE):
            p.step(f, -5 * a, 5 * a, -12 * a, 34 * a)
            grip(p, f, a)
        for i, f in enumerate(HIND):
            p.step(f, 0, (9 + 4 * s * (1 - 2 * i)) * kick, -13 * kick + 8 * kick * s * (1 - 2 * i), 24 * kick)
        p.both("wing_arm", 0, 0, -38 * min(1, h) - 14 * a).both("wing_fore", 0, -74 * min(1, h) - 20 * a, 0)
        ears(p, 1.0 * c + 0.9 * lk - 0.9 * a - 0.6 * min(1, h))
        face(p, 22 * min(1, h) + (12 + 8 * s) * a, 0, 0.9)
        spines(p, lambda i: 0.7 * c + 1.0 * min(1, h) + 0.5 * a)
        tail(p, lambda i: ((4 - 0.4 * i) * c + 3 * a, 0))
        wag(p, lambda d: (c1 * 0.8 + a) * math.sin(TAU * 3 * (t - d)))

    def box_play(p, t, u):
        """Two of them: up on its hind legs, both paws going at the other's face, neck held well back out of it; over backwards, nearly;
        down, a bow, and a sideways hop to go again."""
        up = keys(t, (0.15, 0), (0.5, 1.08), (0.7, 1), (2.0, 1), (2.35, 0))
        q = [math.sin(TAU * (2.6 * t + 0.5 * i)) for i in range(2)]
        b = bump(1.35, 1.6, 1.7, 2.0, t)
        shift(p, 2.5 * up * math.sin(TAU * 1.3 * t), -5 * bump(0, 0.14, 0.18, 0.3, t) - 3 * up, 9 * up - 4 * b, 6 * bump(0, 0.14, 0.18, 0.3, t) - 54 * up + 12 * b, 0, 5 * up * math.sin(TAU * 1.3 * t))
        for f in HIND:
            p.step(f, 5 * up, 0, -6 * up + 3 * up * math.sin(TAU * 1.3 * t) * (1 if f == "hind_left" else -1))
        for i, f in enumerate(FORE):
            a = max(0, q[i])
            p.step(f, (3 - 5 * a) * up, (46 + 12 * a) * up, (-13 - 17 * a) * up, (64 - 90 * a) * up)
            grip(p, f, up * (0.6 - 1.6 * a))
        neck(p, *(v * up for v in (4, 4, 10, 12, 16)), y=[5 * up * math.sin(TAU * 1.3 * t - 0.5)] * 5, z=[0, 0, 0, 0, 14 * up * math.sin(TAU * 1.3 * t - 0.8)])
        neck(p, *(v * b for v in (12, 10, 0, -8, -10)))
        tail(p, lambda i: ((19, 8, 4, 0, -2, -3, -2, -2)[i] * up, (2 + i) * up * math.sin(TAU * 1.3 * t - 0.3 * i)))
        spread(p, 0.6 * up, 18 * up + 10 * up * math.sin(TAU * 2.6 * t))
        d = bump(2.3, 2.5, 2.85, 3.05, t)
        shift(p, 0, -9 * d, 7 * d, 17 * d)
        for f in FORE:
            p.step(f, 3 * d, 0, -8 * d)
        neck(p, *(v * d for v in (-10, -12, -8, -2, -6)), z=[0, 0, 0, 5 * d, 18 * d])
        h = hops(t, (3.0, 3.36))
        x = bump(3.0, 3.36, 3.7, 4.2, t)
        shift(p, 9 * x, 13 * h, 0, -5 * h, -12 * x)
        for leg in E.LEGS:
            p.step(leg, 9 * x * (1 if leg.endswith("left") else -1), 13 * h, 0, 14 * h)
        ears(p, -0.9 * up + 1.0 * d + 0.8 * x)
        face(p, (14 + 9 * q[0]) * up + 12 * d, 0, 0.8 * max(up, d))
        spines(p, lambda i: 1.1 * up + 0.8 * d)
        wag(p, lambda e: (d + 0.6 * x) * math.sin(TAU * 3 * (t - e)))

    # ---- habits ----
    def wash_lick(p, t, u):
        """Washes: three licks at a forefoot, held up and turned over; wipes it over one ear, twice; the foot stays up there while it
        thinks of something else; oh; and down."""
        k = keys(t, (0, 0), (0.5, 1.05), (0.7, 1), (4.3, 1), (4.9, 0))
        lick = bump(0.55, 0.8, 1.75, 1.95, t)
        s = max(0, math.sin(TAU * 2.4 * (t - 0.6))) * lick
        w = bump(1.9, 2.15, 3.2, 3.4, t)
        rub = w * math.sin(TAU * 1.6 * (t - 2.0))
        shift(p, 3.4 * k, -4 * k, 2 * k, -5 * k, 0, 4 * k)
        for f in HIND:
            p.step(f, 1 * k, 0, -2 * k)
        p.step("fore_right", -2 * k + 1 * rub, (27 + 3 * w + 2.5 * rub) * k, (-14 + 2 * w) * k, (72 - 60 * w) * k)
        grip(p, "fore_right", 0.5 * k - 1.0 * lick)
        neck(p, *(v * k for v in (16, 14, 6, 2, 12)), y=[1 * k, 2 * k, 3 * k, 3 * k, 5 * k])
        neck(p, 0, 0, -2 * s, -3 * s, -7 * s)
        neck(p, *(v * w for v in (4, 4, 2, 2, 12)), y=[0, 0, 2 * w, 4 * w, 6 * w], z=[0, 0, 0, -6 * w, (-26 + 9 * math.sin(TAU * 1.6 * (t - 2.0))) * w])
        p.rot("jaw", 9 * lick).pos("tongue", 0, 0, -4 * lick * (0.4 + 0.6 * s)).rot("tongue", (-20 + 26 * s) * lick)
        th = bump(3.35, 3.5, 4.05, 4.2, t)
        neck(p, *(-v * th for v in (6, 6, 4, 2, 8)), y=[-4 * th, -6 * th, -8 * th, -10 * th, -16 * th])
        ears(p, 0.2 * k + 0.9 * th, 0.2 * k - 1.1 * w + 0.5 * rub + 0.9 * th)
        face(p, 0, 0, 0.7 * th, 0.75 * bump(0.5, 0.8, 3.1, 3.4, t))
        tail(p, lambda i: (0, (1 + 0.5 * i) * k * math.sin(TAU * 0.5 * t - 0.4 * i)))

    def sprawl(p, t, u):
        """7 s: its legs are tired of it: down on its belly all at once, hind feet stuck out behind, chin on the ground; a sigh; one ear
        does the listening; then it gathers itself up, back end first."""
        k = keys(t, (0.15, 0), (0.75, 1.05), (0.95, 0.98), (1.2, 1), (5.4, 1), (6.4, 0))
        h = keys(t, (0.4, 0), (1.35, 1.03), (1.7, 1), (5.0, 1), (5.7, 0))
        shift(p, 0, -31.5 * k, 2 * k, 3 * bump(5.4, 5.9, 6.0, 6.5, t))
        for f in FORE:
            p.step(f, 5 * k, 0, -15 * k, 0, 8 * k)
        for f in HIND:
            p.step(f, 11 * k, 6 * bump(0.3, 0.6, 0.8, 1.1, t) + 6 * bump(5.4, 5.7, 5.9, 6.3, t), 25 * k, 62 * k, 14 * k)
        neck(p, *(v * h for v in (47, 21, -6, -20, -20)), y=[0, 0, 0, 2 * h, 5 * h], z=[0, 0, 0, 2 * h, 9 * h])
        sg = bump(1.9, 2.5, 2.6, 3.4, t)
        breathe(p, sg, 3)
        neck(p, -3 * sg, -2 * sg, 0, 3 * sg, 2 * sg)
        tail(p, lambda i: ((7, 5, 3, 1, 0, -1, -1, -1)[i] * k, (0.8 + 0.7 * i) * k * math.sin(TAU * 0.33 * t - 0.35 * i)))
        tw = bump(3.3, 3.4, 3.6, 3.8, t) + bump(4.0, 4.1, 4.35, 4.6, t)
        ears(p, -0.5 * h + 1.5 * tw, -0.6 * h, 0.5 * h)
        face(p, 0, 0, 0, 0.85 * bump(1.6, 2.3, 4.0, 4.1, t) + 0.6 * bump(4.4, 4.6, 4.8, 5.1, t))
        p.both("wing_arm", 0, 0, 8 * k).both("wing_fore", 0, -9 * k, 0)
        spines(p, -0.3 * k)

    def tangle_ruffle(p, t, u):
        """One wing won't stay shut. It shuts it; it comes open. It looks at it. It shuts it, with its chin; and holds it there a while, to
        be sure; and lets go very carefully."""
        o = keys(t, (0.1, 0), (0.3, 0.75), (0.55, 0.55), (0.95, 0.05), (1.3, 0.05), (1.45, 0.9), (1.7, 0.72), (2.5, 0.75), (2.95, 0.06), (4.1, 0.05), (4.3, 0.22), (4.6, 0))
        spread(p, 0.75 * o, 6 * o, (1,))
        lk = bump(0.35, 0.6, 1.1, 1.35, t) * 0.6 + bump(1.45, 1.65, 4.0, 4.6, t)
        ch = bump(2.35, 2.8, 3.8, 4.2, t)
        neck(p, *(v * lk for v in (4, 4, 2, 0, 4)), y=[-v * lk for v in (16, 22, 26, 24, 16)], z=[0, 0, 0, 0, -10 * lk * (1 - ch)])
        neck(p, *(v * ch for v in (12, 12, 8, 4, 8)), y=[-3 * ch] * 5)
        shift(p, 2 * lk, -2 * lk, 0, 0, -4 * lk, 3 * lk)
        ears(p, 0.8 * lk - 0.7 * ch, 0.6 * lk)
        face(p, 0, 0, 0.8 * lk * (1 - ch), 0.5 * ch)
        spines(p, lambda i: 1.0 * bump(1.42 + 0.02 * i, 1.55 + 0.02 * i, 1.8, 2.4, t))
        tail(p, lambda i: (0, 1.4 * lk))

    def far_listen(p, t, u):
        """Something, far off: one ear first; then the head, a little at a time; then all of it stands still, a foot up; it was nothing, and
        the foot is put back where it was."""
        e = bump(0, 0.1, 3.2, 3.6, t)
        h = keys(t, (0.35, 0), (0.55, 0.5), (0.95, 0.5), (1.12, 1), (2.9, 1), (3.5, 0))
        k = bump(1.2, 1.5, 2.9, 3.4, t)
        shift(p, -1.5 * k, 2.5 * k, 1.5 * k, -3 * k)
        neck(p, *(v * k for v in (-9, -8, -2, 5, 9)), y=[-v * h for v in (6, 10, 13, 15, 22)], z=[0, 0, 0, 0, 9 * k])
        p.step("fore_left", 0, 7 * k, -1 * k, 30 * k)
        grip(p, "fore_left", 0.6 * k)
        ears(p, 1.2 * e, 1.1 * bump(0.7, 0.8, 3.0, 3.4, t))
        spines(p, lambda i: 0.8 * bump(1.2 + 0.02 * i, 1.4 + 0.02 * i, 2.6, 3.2, t))
        tail(p, lambda i: (2.6 * k, 0))
        face(p, 0, 0, 0.8 * h, 0.9 * bump(2.3, 2.36, 2.4, 2.5, t))

    standing(st, E, dict(tail_whirl=(6.2, tail_whirl), mote_bat=(7.0, mote_bat), brink_peek=(7.6, brink_peek), leap_practise=(3.8, leap_practise), bough_gnaw=(6.5, bough_gnaw),
                         small_roar=(4.9, small_roar), roll_shake=(6.8, roll_shake), tread_tend=(5.5, tread_tend), hop_up=(0.75, hop_up), ambush_play=(4.5, ambush_play), box_play=(4.3, box_play),
                         wash_lick=(5.0, wash_lick), sprawl=(6.6, sprawl), tangle_ruffle=(4.8, tangle_ruffle), far_listen=(3.7, far_listen)), through=("brink_peek", "roll_shake"))
    anywhere(st, dict(flail_play=(1.7, flail_play)))
    return st


# ---------------------------------------------------------------- the grown ones
def below(E, mane, down, k1=1.0):
    """At a drop: down on its elbows, claws over the lip, and the whole neck let down to see what goes on underneath; it follows
    something there, slowly, from one side to the other; and breathes out at it. `down`: the bend of its neck; `k1`: how quick it is."""
    from eyrie_sovereign_anims import breathe, face, frills, grip, neck, shift, tail

    def low_peek(p, t, u):
        s = t * k1
        k = keys(s, (0, 0), (1.0, 0.55), (1.35, 0.5), (2.3, 1.04), (2.7, 1), (5.6, 1), (7.4, 0))
        a = [keys(s - 0.10 * i, (2.2, 0), (3.0, 1), (3.7, 0.9), (4.7, -1), (5.4, -0.85), (6.6, 0)) for i in range(5)]
        shift(p, 2.5 * a[0], -12 * k, -9 * k, 11 * k, 0, -2 * a[0])
        neck(p, *(v * k for v in down), y=[-v * a[i] for i, v in enumerate((5, 7, 9, 11, 16))], z=[0, 0, 0, 5 * a[3], 15 * a[4]])
        for i, f in enumerate(E.FORE):
            w = bump(1.0 + 0.45 * i, 1.25 + 0.45 * i, 1.35 + 0.45 * i, 1.7 + 0.45 * i, s)
            back = bump(5.9 + 0.4 * i, 6.15 + 0.4 * i, 6.25 + 0.4 * i, 6.6 + 0.4 * i, s)
            out = ease(1.0 + 0.45 * i, 1.7 + 0.45 * i, s) * (1 - ease(5.9 + 0.4 * i, 6.6 + 0.4 * i, s))
            p.step(f, 0, 9 * w + 7 * back, -8 * out, 24 * (w + back))
            grip(p, f, 1.0 * out - 0.8 * (w + back) + 0.25 * out * math.sin(TAU * 0.8 * s + i))
        sg = bump(4.8, 5.3, 5.4, 5.6, s)
        breathe(p, sg, 3)
        out = bump(5.5, 5.62, 5.8, 6.2, s)
        neck(p, 0, 0, 2 * out, 3 * out, 9 * out)
        face(p, 9 * out + 3 * k, 0, 0.8 * k, 0.4 * bump(4.0, 4.1, 4.2, 4.4, s))
        frills(p, 0.6 * k + 0.9 * out)
        mane(p, lambda i: 0.4 * k)
        p.both("wing_arm", 0, 0, -8 * k).both("wing_fore", 0, -12 * k, 0)
        tail(p, lambda i: ((3 - 0.2 * i) * k, (1.6 + 0.9 * i) * k * math.sin(TAU * 0.28 * s - 0.35 * i)))
    return low_peek


def tease(E, mane, down):
    """A young one is after its tail, and it knows. It does not look; the end of the tail lies there, and twitches; is whisked to the
    other side at the last moment; and back; is caught, and gives a pull or two; and last it does look, round and down. `down`: how
    far the tail has to come to lie on the ground."""
    from eyrie_sovereign_anims import breathe, face, frills, neck, shift, tail

    def tail_tease(p, t, u):
        k = keys(t, (0, 0), (0.5, 1), (4.3, 1), (5.0, 0))
        side = lambda s: keys(s, (0, 0), (0.45, 0.5), (0.62, 0.35), (0.8, 0.55), (1.12, 0.5), (1.34, -1), (1.95, -0.9), (2.1, -1.02), (2.2, 0.85), (2.9, 0.75), (3.05, 0.45), (3.3, 0.8), (3.5, 0.5), (3.8, 0.8), (4.9, 0))
        tail(p, lambda i: (down * k, (1.2 + 1.5 * i) * side(t - 0.025 * (i - 7))))
        lk = keys(t, (2.4, 0), (3.3, 1.03), (3.6, 1), (4.3, 1), (5.0, 0))
        nk = keys(t, (0, 0), (0.7, 1), (2.4, 1), (3.0, 0))
        neck(p, *(v * lk for v in (4, 6, 8, 10, 14)), y=[v * lk + 3 * nk for v in (22, 27, 29, 27, 18)], z=[0, 0, 0, 0, -9 * lk])
        neck(p, *(v * nk for v in (-4, -3, 0, 3, 5)))
        p.rot("hips", 0, 3.5 * side(t), 0)
        shift(p, -2 * lk, -2 * lk, 0, 0, -4 * lk, 2 * lk)
        face(p, 0, 0, 0.5 * lk, 0.7 * nk * (1 - 0.9 * bump(0.9, 1.0, 1.3, 1.5, t)) + 0.35 * lk)
        frills(p, 0.7 * bump(1.0, 1.15, 1.5, 2.0, t) + 0.6 * lk)
        mane(p, lambda i: 0.5 * bump(2.0 + 0.03 * i, 2.2 + 0.03 * i, 2.5, 3.2, t))
        breathe(p, bump(0.2, 1.0, 1.1, 1.9, t) + bump(3.0, 3.7, 3.8, 4.7, t), 2)
    return tail_tease


def one_wing(E, p, sx, k, up=0.0, lead=None):
    """One wing let right out, k of the way, its arm `lead` of the way."""
    d = Pose()
    E.folded(d, -0.94)
    s = "left" if sx > 0 else "right"
    lead = k if lead is None else lead
    for n, v in d.r.items():
        if n.endswith("_" + s):
            p.rot(n, *(x * (lead if n.startswith("wing_arm") else k) for x in v))
    for n, v in d.s.items():
        if n.endswith("_" + s):
            p.scale(n, *(1 + (x - 1) * k for x in v))
    p.side("wing_arm", sx, 0, 0, -up)


# ---------------------------------------------------------------- the Eyrie Sovereign
def sovereign():
    import eyrie_sovereign_anims as E
    from eyrie_sovereign_anims import breathe, face, frills, grip, neck, shift, spines, tail
    st = grounded(Stage)("cluster_dragon", E.LEGS)

    def perch_idle(p, t, u):
        """12 s: one deep breath and two small ones; its weight goes over to one side, stays there, and comes back by way of a small
        settling; the eyes shut a while; the end of the tail thinks of something."""
        b = bump(0.3, 2.0, 2.3, 4.6, t) + 0.55 * bump(5.2, 6.4, 6.6, 8.2, t) + 0.6 * bump(8.6, 9.9, 10.1, 11.7, t)
        w = keys(t, (0.8, 0), (3.2, 1), (6.6, 0.9), (6.9, 1.06), (9.2, -0.35), (11.6, 0))
        dr = ring(6.9, 0.9, 1.6, t) * (1 - ease(9.5, 11.5, t))
        shift(p, 2.4 * w, -1.5 * abs(w) + 1.0 * b - 0.7 * dr, 0.7 * w, -0.7 * b, 1.6 * w, 2.0 * w)
        p.rot("hips", 0, -2.4 * w, 1.6 * w)
        p.rot("chest", -0.8 * b, 0, -1.2 * w)
        breathe(p, b, 1.25)
        h = [keys(t - 0.14 * i, (0.6, 0), (2.6, 1), (5.4, 0.8), (7.6, -0.8), (9.4, -0.6), (11.4, 0)) for i in range(5)]
        neck(p, *(-(1.6 - 0.1 * i) * b + 1.2 * dr for i in range(5)), y=[(2.6 + 0.3 * i) * h[i] for i in range(5)], z=[0, 0, 0, 0.8 * h[3], 2.2 * h[4]])
        neck(p, 0, 0, 0.6, 1.2 * bump(4.4, 5.4, 6.3, 6.9, t), 4 * bump(4.4, 5.5, 6.3, 6.8, t))
        face(p, 0, 0, 0, 0.75 * bump(4.3, 5.0, 6.2, 6.8, t) + 0.9 * bump(10.2, 10.28, 10.34, 10.5, t))
        frills(p, 0.25 * b)
        spines(p, lambda i: 0.12 * bump(0.6 + 0.05 * i, 2.1 + 0.05 * i, 2.4 + 0.05 * i, 4.4 + 0.04 * i, t))
        tail(p, lambda i: (0.7 * b, (1.6 + 0.5 * i) * keys(t - 0.12 * i, (0.6, 0), (3.0, 1), (5.6, 0.7), (8.0, -0.7), (10.6, 0)) + (0.0 if i < 5 else 5.0 * (i - 4) * (bump(7.2, 7.4, 7.5, 7.8, t) - 0.7 * bump(7.6, 7.85, 7.95, 8.5, t)))))

    def web_preen(p, t, u):
        """Preens in earnest: the right wing half open and held up over its back, the head gone right in under it to the pit; and then,
        nibbling, out along the skin, hand by hand, to the last finger; which it looks at; and shuts."""
        k = keys(t, (0.2, 0), (1.6, 1.03), (2.0, 1), (6.2, 1), (7.8, 0))
        out = keys(t, (2.2, 0), (3.2, 0.35), (3.6, 0.35), (4.6, 0.75), (4.9, 0.72), (5.8, 1))  # from the pit to the tip
        lk = bump(1.0, 1.9, 6.0, 7.4, t)
        nib = (bump(1.8, 2.0, 2.9, 3.1, t) + bump(3.3, 3.45, 4.3, 4.5, t) + bump(4.7, 4.85, 5.5, 5.7, t)) * math.sin(TAU * 4.2 * t)
        one_wing(E, p, -1, (0.34 + 0.30 * out) * k, 50 * k - 16 * out * k)
        neck(p, *(v * lk for v in (0 - 8 * out, -2 - 6 * out, 6, 12, 28 - 18 * out)), y=[v * lk for v in (27 - 5 * out, 35 - 8 * out, 38 - 10 * out, 36 - 14 * out, 26 - 12 * out)], z=[0, 0, 0, -6 * lk, (-22 + 10 * out) * lk])
        neck(p, 0, 0, 1.4 * nib, 2.2 * nib, 4 * nib, y=[0, 0, 0, 1.5 * nib, 0])
        face(p, 6 * lk + 6 * nib, 0.5 * lk, 0, 0.55 * lk * (1 - bump(5.8, 6.0, 6.4, 6.6, t)))
        shift(p, 5 * lk, -3 * lk, 0, 0, 8 * lk, -4 * lk)
        p.rot("chest", 0, 9 * lk, 0)
        tail(p, lambda i: (0, (1.8 + 0.8 * i) * lk))
        spines(p, lambda i: 0.5 * lk)
        r = buzz(t, 6, 7.0, 7.2, 7.5, 7.9)
        p.side("wing_arm", -1, 0, 0, 3.5 * r).side("wing_fore", -1, 0, 5 * r, 0)
        breathe(p, bump(6.4, 7.2, 7.3, 8.2, t), 2)

    def jaw_rub(p, t, u):
        """Lets its head down on the stone and draws its jaw along it, one side, long and hard, and the other, eyes shut; stays lying
        there on its cheek a moment because it is good; and gets up again."""
        k = keys(t, (0, 0), (1.3, 1.03), (1.6, 1), (5.4, 1), (7.0, 0))
        a = keys(t, (1.2, 0), (1.7, -0.9), (2.8, 1), (3.1, 0.95), (4.3, -1), (5.4, -0.9), (6.4, 0))
        l = keys(t, (1.3, 0), (1.8, 1), (2.7, 1), (3.2, -1), (5.5, -1), (6.2, 0))  # which cheek
        press = bump(1.6, 1.9, 4.2, 4.6, t)
        shift(p, -6 * a, -15 * k, -4 * k + 3 * press * abs(a), 14 * k, 0, 4 * a)
        p.rot("chest", 0, 5 * a, 0)
        neck(p, *(v * k for v in (42, 26, -2, -24, -18)), y=[9 * a, 10 * a, 7 * a, 2 * a, -7 * a], z=[0, 0, 4 * l, 9 * l, 27 * l])
        for i, f in enumerate(E.FORE):
            p.step(f, 4 * k, 0, -4 * k)
            grip(p, f, 0.8 * k)
        face(p, 4 * press, 0.3 * press, 0, 0.92 * bump(1.5, 2.0, 5.2, 5.9, t))
        frills(p, -0.5 * k + 0.9 * bump(4.4, 4.8, 5.2, 5.8, t))
        breathe(p, bump(4.3, 4.9, 5.0, 5.9, t), 3)
        spines(p, lambda i: -0.4 * k + 1.0 * bump(5.5 + 0.03 * i, 5.75 + 0.03 * i, 5.95 + 0.03 * i, 6.5 + 0.03 * i, t))
        tail(p, lambda i: (0.6 * k, (2 + 0.9 * i) * keys(t - 0.08 * i, (1.2, 0), (2.8, -1), (4.3, 1), (6.2, 0))))
        p.both("wing_arm", 0, 0, -9 * k)

    def cat_stretch(p, t, u):
        """The whole cat: forefeet out, claws in the stone, breast down and rump up; pulls; then it rolls forward over them, nose up, and
        one hind leg after the other trails out behind it and shivers."""
        a = keys(t, (0.1, 0), (1.3, 1.03), (1.7, 1), (2.6, 1.06), (3.5, 0))
        b = keys(t, (2.9, 0), (4.0, 1), (6.2, 1), (7.2, 0))
        q = buzz(t, 7, 1.7, 2.0, 2.5, 2.8)
        shift(p, 0.4 * q, -11 * a + 4 * b, 17 * a - 10 * b, 24 * a - 8 * b)
        for i, f in enumerate(E.FORE):
            p.step(f, 2 * a, 0, (-17 - 2 * q * (1 - 2 * i)) * a, 0)
            grip(p, f, -1.0 * bump(0.6, 1.3, 1.6, 1.9, t) + 1.2 * bump(1.8, 2.1, 2.7, 3.2, t))
        neck(p, *(v * a for v in (6, -6, -14, -12, -8)))
        neck(p, *(v * b for v in (-12, -10, -2, 0, -6)))
        for f, sx, s in (("hind_left", 1, 4.1), ("hind_right", -1, 5.35)):
            h = bump(s - 0.35, s + 0.15, s + 0.65, s + 1.2, t)
            z = buzz(t, 8, s + 0.1, s + 0.25, s + 0.6, s + 0.8)
            p.step(f, 2 * h, 9 * h + 0.8 * z, 22 * h, 52 * h + 3 * z)
            grip(p, f, 0.9 * h)
            shift(p, -4.5 * sx * h, 0, 0, 0, 0, -3.0 * sx * h)
        tail(p, lambda i: ((7 - 0.6 * i) * a + (3 - 0.5 * i) * b, 3.5 * b * wave(0.4 * t, 0.06 * i)))
        w = bump(1.0, 1.9, 2.6, 3.5, t)
        p.both("wing_arm", 0, 0, -30 * w).both("wing_fore", 0, -44 * w, 0)
        face(p, 15 * bump(1.5, 2.0, 2.5, 3.0, t), 0.3 * a, 0, 0.9 * bump(1.0, 1.6, 2.7, 3.2, t) + 0.6 * bump(4.0, 4.4, 5.8, 6.4, t))
        spines(p, lambda i: 1.4 * bump(1.2 + 0.05 * i, 1.6 + 0.05 * i, 2.6 + 0.03 * i, 3.4 + 0.03 * i, t))
        frills(p, 1.1 * bump(1.4, 1.9, 2.5, 3.0, t))
        breathe(p, bump(0.5, 1.7, 2.5, 3.4, t), 2.4)

    def breath_yawn(p, t, u):
        """A yawn that goes on. The head goes back, the jaw drops further than seems right, the breath in it comes rolling out over the
        tongue by itself; the jaw shuts on the rest, with a snap; and it swallows."""
        k = keys(t, (0, 0), (1.3, 0.9), (2.0, 1), (3.0, 1.02), (3.6, 0.3), (4.6, 0))
        j = keys(t, (0.5, 0), (1.5, 0.75), (2.0, 1), (2.9, 1), (3.22, 0), (3.3, 0.08), (3.45, 0))
        q = buzz(t, 6, 1.9, 2.2, 2.8, 3.1)
        neck(p, *(v * k for v in (-12, -12, -3, 8, -10)), z=[0, 0, 0, 2 * k, (8 + 0.6 * q) * k])
        shift(p, 0, 3 * k, 3 * k, -7 * k)
        face(p, 46 * j + 0.8 * q, 0.7 * j, 0, 0.95 * bump(1.1, 1.8, 3.1, 3.9, t))
        p.rot("tongue", -13 * j).pos("tongue", 0, 0, -2 * j)
        breathe(p, bump(0.2, 1.8, 2.1, 3.2, t), 3.4)
        frills(p, 1.5 * j)
        spines(p, lambda i: 0.9 * bump(1.4 + 0.05 * i, 2.0 + 0.05 * i, 2.8, 3.8, t))
        sw = bump(3.6, 3.8, 3.85, 4.15, t)
        neck(p, 3 * sw, 4 * sw, 2 * sw, -2 * sw, 8 * sw)
        p.both("wing_arm", 0, 0, -8 * k).both("wing_fore", 0, -10 * k, 0)
        tail(p, lambda i: (1.6 * k, 0))
        grip(p, "fore_left", -1.0 * bump(1.6, 2.0, 2.8, 3.2, t))
        grip(p, "fore_right", -1.0 * bump(1.7, 2.1, 2.8, 3.2, t))

    def mote_watch(p, t, u):
        """Something very small is going about between its feet. The head comes down over it, stops, turns to use the one eye; a forefoot
        is lifted and one claw set down by it, as one would close a door; it breathes on it; it is gone; and nobody was watching anything."""
        k = keys(t, (0, 0), (1.4, 1.03), (1.8, 1), (5.7, 1), (7.0, 0))
        e = keys(t, (1.6, 0), (2.1, 1), (3.4, 1), (3.9, -0.5), (5.2, -0.4), (6.0, 0))
        neck(p, *(v * k for v in (24, 28, 18, 2, 4)), y=[2 * e, 3 * e, 4 * e, 5 * e, 10 * e], z=[0, 0, 0, 5 * e, 24 * e])
        shift(p, 5 * bump(2.3, 2.9, 4.4, 5.0, t), -4 * k, 5 * k, 0, 0, 1.5 * k)
        f = keys(t, (2.4, 0), (3.0, 1), (3.5, 1.02), (4.0, 0.28), (4.6, 0.28), (5.1, 0))
        p.step("fore_right", -5 * bump(2.6, 3.3, 4.6, 5.2, t), 15 * f, -9 * bump(2.6, 3.3, 4.6, 5.2, t), 24 * f)
        for i in range(1, 4):  # the one claw
            p.rot("toe_fore_right_%d" % i, (-26 if i == 2 else 20) * bump(2.8, 3.3, 4.5, 5.0, t))
        b = strike(4.75, 5.1, 5.8, t, 0.05)
        breathe(p, bump(4.1, 4.75, 4.85, 5.2, t), 3)
        neck(p, 0, 0, 2 * b, 3 * b, 7 * b)
        face(p, 7 * b, 0, 0.9 * k - 0.5 * bump(3.0, 3.3, 4.4, 4.8, t), 0.5 * bump(1.8, 2.3, 3.2, 3.5, t))
        frills(p, 0.5 * k + 1.0 * b)
        up = keys(t, (5.8, 0), (6.6, 1), (7.2, 1), (7.9, 0))
        neck(p, *(v * up for v in (-8, -8, -2, 5, 3)), y=[v * up for v in (7, 9, 10, 11, 14)])
        spines(p, lambda i: 0.3 * k)
        tail(p, lambda i: (0, (0.0 if i < 5 else 7.0 * (i - 4)) * bump(1.6, 2.0, 4.6, 5.0, t) * keys((t * 1.1) % 1, (0, 0), (0.12, 1), (0.3, 0.8), (0.5, -0.6), (0.8, 0), (1, 0))))

    def nest_tread(p, t, u):
        """Makes itself comfortable: it treads, forefoot, forefoot, looking at what it treads; the hind feet; brings itself down a piece, gets
        up again, no; and then down with all its weight, wings out for a moment to let the air from under it. (It goes to rest from there.)"""
        k = bump(0.2, 0.9, 3.4, 4.4, t)
        neck(p, *(v * k for v in (24, 24, 14, 2, 14)), y=[4 * k * wave(0.42 * t)] * 5)
        for i, f in enumerate(("fore_left", "hind_right", "fore_right", "hind_left", "fore_left", "fore_right")):
            s = 0.55 + 0.5 * i
            h = bump(s, s + 0.25, s + 0.3, s + 0.5, t)
            p.step(f, 0, 11 * h, -3 * h, 24 * h)
            grip(p, f, 0.9 * h - 1.0 * bump(s + 0.42, s + 0.5, s + 0.55, s + 0.8, t))
            sx = 1 if f.endswith("left") else -1
            shift(p, -3.5 * sx * h, -1.5 * h, 0, 0, 0, -2.2 * sx * h)
        d = 0.55 * bump(3.3, 3.8, 3.9, 4.3, t) + keys(t, (4.5, 0), (5.1, 1.12), (5.35, 1), (5.7, 1), (6.4, 0))
        shift(p, 0, -20 * d, 0, 2 * d)
        w = bump(4.5, 4.95, 5.2, 6.1, t)
        p.both("wing_arm", 0, 0, -34 * w).both("wing_fore", 0, -58 * w, 0)
        for i, (f, _) in enumerate(E.FINGERS):
            p.both(f, 0, (26 - 6 * i) * w, 0)
        spines(p, lambda i: 1.1 * bump(4.9 + 0.04 * i, 5.1 + 0.04 * i, 5.4, 6.2, t))
        frills(p, 1.2 * bump(4.9, 5.1, 5.4, 6.0, t))
        breathe(p, bump(4.0, 4.6, 4.8, 5.4, t), 3)
        face(p, 5 * bump(5.0, 5.2, 5.4, 6.0, t), 0, 0, 0.8 * bump(5.1, 5.4, 5.8, 6.4, t))
        tail(p, lambda i: (0, (3 + i) * keys(t - 0.07 * i, (0.5, 0), (1.8, 1), (3.2, -0.8), (5.0, 0.4), (6.2, 0))))

    # ---- habits ----
    def deep_sigh(p, t, u):
        """Fills itself to the last plate, holds it, and lets it all go at once; everything on it drops a little with it."""
        b = keys(t, (0, 0), (1.7, 1), (2.15, 1.04), (2.5, 0.2), (3.3, -0.15), (4.2, 0))
        shift(p, 0, 4.5 * b, 2 * b, -3 * b)
        breathe(p, max(0, b), 3.4)
        neck(p, *(v * b for v in (-7, -6, -1, 5, 6)))
        o = bump(2.15, 2.4, 2.8, 3.6, t)
        neck(p, *(v * o for v in (6, 5, 2, 0, 3)))
        face(p, 5 * o, 0, 0, 0.9 * bump(1.2, 1.9, 3.0, 3.7, t))
        frills(p, 0.8 * b + 0.8 * o)
        spines(p, lambda i: 0.9 * max(0, b) - 0.6 * bump(2.3 + 0.03 * i, 2.6 + 0.03 * i, 3.0, 3.8, t))
        p.both("wing_arm", 0, 0, -7 * b + 4 * o)
        tail(p, lambda i: (-0.8 * o, 0))

    def foot_lick(p, t, u):
        """A forefoot, turned over and looked at, and licked, three times, slowly; the toes spread for it."""
        k = keys(t, (0, 0), (0.9, 1.04), (1.2, 1), (4.2, 1), (5.2, 0))
        s = sum(bump(a, a + 0.35, a + 0.4, a + 0.7, t) for a in (1.4, 2.25, 3.1))
        shift(p, 7 * k, -5 * k, 5 * k, 1 * k, 0, 4 * k)
        p.step("fore_right", -4 * k, 25 * k, -9 * k, 58 * k)
        grip(p, "fore_right", 0.7 * k - 1.6 * bump(1.2, 1.5, 3.7, 4.1, t))
        neck(p, *(v * k for v in (20, 26, 18, 2, 14)), y=[v * k for v in (5, 5, 4, 3, 3)], z=[0, 0, 0, 3 * k, 12 * k])
        neck(p, 0, -1 * s, -2 * s, -3 * s, -8 * s)
        p.rot("jaw", 11 * s).rot("tongue", -24 * s).pos("tongue", 0, 0, -5 * s)
        face(p, 0, 0, 0, 0.7 * bump(1.0, 1.5, 3.8, 4.3, t))
        tail(p, lambda i: (0, (1.4 + 0.7 * i) * k * wave(0.3 * t, 0.07 * i)))

    def wing_ruffle(p, t, u):
        """Opens both wings a hand's breadth, shakes the folds out, and lays them back, the left and then, better, the right."""
        l, r = bump(0.1, 0.7, 1.3, 2.0, t), bump(0.2, 0.8, 1.6, 3.0, t)
        z = buzz(t, 5.5, 0.5, 0.8, 1.3, 1.7)
        for sx, k in ((1, l), (-1, r)):
            p.side("wing_arm", sx, 0, 6 * k, -30 * k + 4 * z).side("wing_fore", sx, 0, -38 * k + 5 * z, 0)
            for i, (f, _) in enumerate(E.FINGERS):
                p.side(f, sx, 0, (14 - 4 * i) * k, 2 * z)
        shift(p, 0, 2.5 * l - 2 * bump(1.7, 2.1, 2.2, 2.8, t), 0, -3 * l, 0, 1.6 * z)
        p.rot("chest", 0, 0, -1.6 * z)
        neck(p, *(v * l for v in (-5, -4, 0, 3, 5)), z=[-0.8 * z] * 4 + [-2 * z])
        a = bump(1.7, 2.1, 2.7, 3.3, t)
        neck(p, y=[-v * a for v in (7, 9, 11, 11, 12)])
        spines(p, lambda i: 1.0 * bump(0.4 + 0.03 * i, 0.7 + 0.03 * i, 1.4, 2.2, t))
        tail(p, lambda i: (0, 2.2 * z * (0.3 + 0.1 * i)))
        face(p, 0, 0, 0, 0.5 * l)

    def doze_nod(p, t, u):
        """It isn't asleep. The head sinks, by stages; is caught, with a start that rattles the frills; and looks round, slowly, for
        anyone who would say otherwise."""
        k = keys(t, (0, 0), (1.1, 0.4), (1.5, 0.36), (2.5, 0.8), (2.8, 0.76), (3.45, 1.05), (3.62, -0.25), (4.1, 0))
        neck(p, *(v * k for v in (12, 17, 14, 8, 22)))
        shift(p, 0, -3 * k, 0, 2 * k)
        up = bump(3.5, 3.62, 3.9, 4.7, t)
        frills(p, 1.9 * up)
        spines(p, lambda i: 1.4 * bump(3.5 + 0.02 * i, 3.62 + 0.02 * i, 3.9, 4.8, t) - 0.3 * max(0, k))
        a = keys(t, (4.1, 0), (4.7, 1), (5.1, 1), (5.9, -0.8), (6.2, -0.8), (6.9, 0))
        neck(p, *(v * bump(4.0, 4.5, 6.0, 6.8, t) for v in (-4, -4, 0, 3, 4)), y=[v * a for v in (6, 8, 9, 10, 13)])
        face(p, 4 * max(0, k) * (1 - up), 0, 0.8 * up, 0.92 * bump(0.6, 1.4, 3.42, 3.52, t) + 0.35 * bump(4.2, 4.5, 6.0, 6.6, t))
        breathe(p, bump(1.4, 2.4, 2.5, 3.4, t), 1.6)
        tail(p, lambda i: (-0.6 * max(0, k) + 1.6 * up, 0))

    standing(st, E, dict(web_preen=(8.2, web_preen), jaw_rub=(7.0, jaw_rub), cat_stretch=(7.2, cat_stretch), breath_yawn=(4.7, breath_yawn), mote_watch=(8.0, mote_watch), nest_tread=(6.5, nest_tread),
                         low_peek=(7.4, below(E, spines, (46, 28, 8, -10, -12))), tail_tease=(5.0, tease(E, spines, -2.2)),
                         deep_sigh=(4.2, deep_sigh), foot_lick=(5.2, foot_lick), wing_ruffle=(3.4, wing_ruffle), doze_nod=(7.0, doze_nod)), through=("low_peek",))
    st.clip("perch_idle", 12.0, perch_idle, loop=True, base=E.STAND)
    return st


# ---------------------------------------------------------------- the Ragwing
def ragwing():
    import eyrie_sovereign_anims as E
    import ragwing_anims as R
    from eyrie_sovereign_anims import breathe, face, frills, grip, neck, shift, tail
    from ragwing_anims import fins, spines
    st = grounded(Stage)("wild_dragon", E.LEGS, without=("heart",))

    def shoulder_rub(p, t, u):
        """Found something that smells of somebody. Nose in it; and then the cheek, and the neck, and the whole shoulder after it, rump in the
        air, pushing itself along through it; the other side too; and up, with all of its mane the wrong way."""
        n = bump(0, 0.5, 0.9, 1.4, t)
        neck(p, *(v * n for v in (36, 26, 6, -14, 6)))
        k = keys(t, (0.8, 0), (1.5, 1.05), (1.8, 1), (4.7, 1), (5.6, 0))
        s = keys(t, (0.9, 0), (1.5, 1), (2.9, 1), (3.5, -1), (4.7, -1), (5.5, 0))
        push = bump(1.5, 1.8, 2.8, 3.1, t) * math.sin(TAU * 1.5 * t) + bump(3.4, 3.7, 4.6, 4.9, t) * math.sin(TAU * 1.5 * t + 1)
        shift(p, -4 * s + 1.5 * push, -16 * k, (-4 + 5 * push) * k, 21 * k, 8 * s, 22 * s + 3 * push)
        neck(p, *(v * k for v in (32, 18, -4, -16, -12)), y=[v * s for v in (-7, -9, -8, -4, 6)], z=[4 * s, 6 * s, 8 * s, 10 * s, 26 * s])
        neck(p, y=[0, 2 * push, 3 * push, 4 * push, 4 * push])
        for i, f in enumerate(E.FORE):
            p.step(f, 3 * k, 0, -7 * k + 3 * push)
            grip(p, f, 1.0 * k)
        for i, f in enumerate(E.HIND):
            h = max(0, math.sin(TAU * 1.5 * t + math.pi * i)) * bump(1.5, 1.8, 4.6, 4.9, t)
            p.step(f, 0, 5 * h, 2 * push, 12 * h)
        face(p, 10 * k + 5 * push, 0.4 * k, 0, 0.85 * bump(1.2, 1.6, 4.6, 5.0, t))
        p.rot("tongue", -8 * k)
        spines(p, lambda i: -0.7 * k + 0.4 * push + 2.0 * bump(5.0 + 0.03 * i, 5.2 + 0.03 * i, 6.0, 6.8, t))
        tail(p, lambda i: ((6 - 0.5 * i) * k, (2 + i) * 0.6 * push))
        fins(p, 1.2 * k, 6 * push)
        p.both("wing_arm", 0, 0, -20 * k + 4 * push).both("wing_fore", 0, -34 * k, 0)
        z = buzz(t, 6.5, 5.4, 5.6, 6.1, 6.5)
        neck(p, z=[3 * z, 4 * z, 5 * z, 6 * z, 15 * z])
        p.rot("chest", 0, 0, 4 * z).rot("hips", 0, 0, -4 * z)
        fins(p, 1.0 * abs(z), 9 * z)
        frills(p, 1.6 * bump(5.4, 5.6, 6.1, 6.7, t))

    def dig_sniff(p, t, u):
        """Digs. It heard something under there. Forefeet going like a dog's, nose hard behind them; stops; its whole head down the hole that
        isn't one; one ear's worth of thought; digs again, quicker; and gets its nose full, and sneezes."""
        d1, d2 = bump(0.55, 0.75, 1.9, 2.05, t), bump(3.15, 3.3, 4.35, 4.5, t)
        d = d1 + d2
        k = keys(t, (0, 0), (0.6, 1), (4.5, 1), (5.4, 0.3), (6.2, 0))
        fr = 3.4 if t < 2.6 else 4.0
        c = [math.sin(TAU * (fr * t + 0.5 * i)) for i in range(2)]
        shift(p, 1.5 * d * c[0], -13 * k, 5 * k + 1.5 * d * c[1], 15 * k, 0, 2.5 * d * c[0])
        for i, f in enumerate(E.FORE):
            p.step(f, (-4 - 1) * d, (5 + 5 * c[i]) * d, (-9 + 13 * math.cos(TAU * (fr * t + 0.5 * i))) * d, (20 + 26 * c[i]) * d)
            p.step(f, 0, 0, -5 * k * (1 - d))
            grip(p, f, d * (0.6 + 0.5 * c[i]) + 0.4 * k)
        for f in E.HIND:
            p.step(f, 4 * k, 0, 3 * k)
        neck(p, *(v * k for v in (34, 26, 8, -8, 8)), y=[1.5 * d * c[0]] * 5, z=[0, 0, 0, 0, 4 * d * c[1]])
        h = bump(1.95, 2.25, 3.0, 3.2, t)
        q = sum(bump(a, a + 0.07, a + 0.1, a + 0.2, t) for a in (2.25, 2.5, 2.7))
        neck(p, 6 * h, 6 * h, 4 * h, 4 * h, 8 * h - 6 * q, y=[0, 0, 0, 5 * h, 8 * h], z=[0, 0, 0, 5 * h, 22 * h])
        p.scale("throat", 1 + 0.12 * q, 1 + 0.2 * q, 1)
        i_, sn = bump(4.55, 4.95, 5.05, 5.14, t), strike(5.05, 5.18, 5.7, t, 0.1)
        neck(p, *(v * i_ for v in (-18, -16, -4, 4, -12)))
        neck(p, *(v * sn for v in (14, 12, 4, 0, 18)))
        shift(p, 0, 4 * i_ - 5 * sn, 4 * i_ - 5 * sn, -5 * i_ + 5 * sn)
        face(p, 16 * i_ + 9 * sn, 0.5 * i_, 0.5 * h, 0.95 * bump(4.8, 5.0, 5.3, 5.6, t))
        frills(p, 1.3 * h + 1.8 * sn)
        spines(p, lambda i: 0.8 * h + 1.6 * bump(5.05 + 0.02 * i, 5.18 + 0.02 * i, 5.4, 6.0, t))
        tail(p, lambda i: ((8 - 0.7 * i) * k, (1.5 + 1.1 * i) * (d * math.sin(TAU * 1.7 * t - 0.4 * i) + 0.4 * h * math.sin(TAU * 0.8 * t - 0.4 * i))))
        fins(p, 1.2 * k, 6 * d * c[0])
        p.both("wing_arm", 0, 0, -8 * k - 5 * d)

    def flea_gnaw(p, t, u):
        """Something bites it. It goes for its own hip like a snake, all at once, nibbles up along it with its front teeth, quick as sewing;
        thinks it has it; hasn't; the other hip; has it; and spits."""
        a = keys(t, (0.35, 0), (0.55, 1.06), (0.7, 1), (2.1, 1), (2.45, 0.1), (2.65, 0.1), (2.88, -1.05), (3.0, -1), (4.1, -1), (4.6, 0))
        k = abs(a)
        tw = bump(0, 0.08, 0.12, 0.3, t)
        n = (bump(0.7, 0.8, 1.9, 2.05, t) + bump(3.0, 3.1, 3.9, 4.05, t)) * math.sin(TAU * 7.5 * t)
        go = keys(t, (0.7, 0), (1.9, 1), (2.5, 0), (3.0, 0), (3.9, 1), (4.5, 0))
        shift(p, 5 * a, -8 * k, 0, 0, -13 * a, 6 * a)
        p.rot("chest", 0, -14 * a, 0).rot("hips", 0, 15 * a, 0)
        neck(p, *(v * k for v in (10, 12, 14, 12, 26 - 10 * go)), y=[-v * a for v in (33, 38, 38, 33, 22 - 10 * go)], z=[0, 0, 0, 6 * a, 16 * a])
        neck(p, 0, 0, 0.7 * n, 1 * n, 2.5 * n)
        face(p, 7 * k + 6 * n, 1.0 * k, -0.6 * k, 0.6 * k)
        tail(p, lambda i: (1.5 * k + 3 * tw, -(5 + 0.6 * i) * a))
        fins(p, 1.5 * k + 2 * tw)
        side = "hind_left" if a > 0 else "hind_right"
        p.step(side, 0, 3 * k, -4 * k, 10 * k)
        spines(p, lambda i: 1.4 * tw + 0.9 * k)
        for sx in (1, -1):
            o = max(0, sx * a)
            p.side("wing_arm", sx, 0, 0, -34 * o).side("wing_fore", sx, 0, -28 * o, 0)
        sp = strike(4.75, 4.88, 5.4, t, 0.1)
        neck(p, *(v * sp for v in (6, 4, 0, -4, 14)), z=[0, 0, 0, 0, 10 * sp])
        l = bump(4.95, 5.05, 5.1, 5.25, t) + bump(5.25, 5.35, 5.4, 5.55, t)
        p.rot("jaw", 12 * sp + 8 * l).rot("tongue", -20 * l - 10 * sp).pos("tongue", 0, 0, -4 * l - 3 * sp)
        frills(p, 1.4 * sp)

    def claw_scratch(p, t, u):
        """Its claws want doing. Reaches out along the stone, hangs its weight back from them, and pulls: one, the other, long strokes that
        leave marks; looks at the one foot, toes apart; that will do; one more."""
        k = keys(t, (0, 0), (0.8, 1.04), (1.1, 1), (3.9, 1), (4.1, 0.6), (5.4, 0.6), (6.2, 0))
        shift(p, 0, -13 * k, 9 * k, 19 * k)
        for f, sx, at in (("fore_left", 1, (1.0, 2.3)), ("fore_right", -1, (1.65, 2.95))):
            z, up, dug = -17 * k, 0, 0
            for a in at:
                pull = keys(t, (a, 0), (a + 0.55, 1), (a + 0.62, 1), (a + 0.95, 0))
                z += 20 * pull * k
                up += 9 * bump(a + 0.55, a + 0.75, a + 0.8, a + 0.98, t)
                dug += bump(a - 0.05, a + 0.05, a + 0.5, a + 0.6, t)
                shift(p, 3.5 * sx * bump(a, a + 0.3, a + 0.45, a + 0.8, t), 0, 3 * bump(a, a + 0.4, a + 0.5, a + 0.8, t), 0, 0, 3 * sx * bump(a, a + 0.3, a + 0.45, a + 0.8, t))
            p.step(f, 1 * k, up * k, z, 12 * up / 9 * k)
            grip(p, f, 1.4 * dug + 0.3 * k)
        neck(p, *(v * k for v in (6, -4, -10, -8, -4)))
        l = bump(4.0, 4.4, 5.0, 5.3, t)
        p.step("fore_left", -3 * l, 22 * l, 10 * l, 50 * l)
        grip(p, "fore_left", -1.6 * l)
        neck(p, *(v * l for v in (16, 22, 18, 6, 10)), y=[-3 * l] * 5, z=[0, 0, 0, 0, -16 * l])
        shift(p, -6 * l, 3 * l, 0, -5 * l)
        e = keys(t, (5.2, 0), (5.35, 1), (5.75, 0))
        p.step("fore_left", 0, 0, -14 * bump(5.05, 5.2, 5.3, 5.9, t) + 12 * bump(5.25, 5.6, 5.65, 6.0, t))
        grip(p, "fore_left", 1.3 * e)
        face(p, 8 * bump(1.0, 1.4, 3.3, 3.8, t), 0.5 * k, 0.5 * l, 0.8 * bump(1.0, 1.5, 3.4, 3.8, t))
        spines(p, lambda i: 1.0 * bump(0.9 + 0.04 * i, 1.3 + 0.04 * i, 3.4, 4.0, t))
        tail(p, lambda i: ((8 - 0.6 * i) * k, (1.5 + 0.8 * i) * k * wave(0.7 * t, 0.08 * i)))
        fins(p, 1.2 * k, 5 * k * wave(0.7 * t, 0.6))
        p.both("wing_arm", 0, 0, -10 * k)

    def nothing_bristle(p, t, u):
        """There is nothing there. It stops in the middle of a move and stares at it. The mane comes up; it leans back from it, one foot at a
        time; growls; stretches its neck out, long, and smells of where it isn't; and goes on as if it had not."""
        g = keys(t, (0, 0), (0.15, 1.08), (0.3, 1), (4.9, 1), (5.7, 0))
        back = keys(t, (0.9, 0), (1.3, 0.5), (1.6, 0.5), (2.0, 1), (3.0, 1), (3.9, -0.7), (4.6, -0.7), (5.3, 0))
        y = 0.8
        neck(p, *(v * g for v in (2, 6, 4, -2, -8)), y=[-v * g * y for v in (8, 11, 12, 12, 14)])
        shift(p, 0, -6 * g - 3 * max(0, -back), 9 * back, 1 * g - 4 * back)
        neck(p, *(v * max(0, back) for v in (-16, -12, 6, 14, 6)))
        neck(p, *(v * max(0, -back) for v in (30, 20, -8, -26, -14)))
        for i, f in enumerate(E.FORE):
            h = bump(0.95 + 0.7 * i, 1.12 + 0.7 * i, 1.16 + 0.7 * i, 1.35 + 0.7 * i, t)
            b = ease(0.95 + 0.7 * i, 1.35 + 0.7 * i, t) * (1 - ease(3.1 + 0.3 * i, 3.6 + 0.3 * i, t))
            p.step(f, 0, 7 * h + 6 * bump(3.1 + 0.3 * i, 3.3 + 0.3 * i, 3.35 + 0.3 * i, 3.6 + 0.3 * i, t), 9 * b, 14 * h)
            grip(p, f, 0.8 * g)
        r = bump(2.0, 2.3, 2.9, 3.2, t)
        z = r * math.sin(TAU * 12 * t)
        face(p, 7 * r + 0.8 * z, 1.0 * r, -1.0 * r + 0.9 * (1 - r) * g)
        q = sum(bump(a, a + 0.07, a + 0.1, a + 0.2, t) for a in (3.95, 4.2, 4.38))
        neck(p, 0, 0, -2 * q, -3 * q, -8 * q)
        p.scale("throat", 1 + 0.12 * q, 1 + 0.2 * q, 1)
        spines(p, lambda i: 2.2 * keys(t - 0.04 * i, (0.5, 0), (0.9, 1.1), (1.2, 1), (3.4, 1), (4.6, 0.2), (5.2, 0)) + 0.1 * z)
        frills(p, 1.4 * g - 0.6 * max(0, -back))
        tail(p, lambda i: ((4 - 0.8 * i) * g, 1.5 * (0.0 if i < 5 else i - 4) * g * math.sin(TAU * 1.9 * t)))
        fins(p, 2 * g)
        p.both("wing_arm", 0, 0, -14 * max(0, back)).both("wing_fore", 0, -18 * max(0, back), 0)

    def rag_tend(p, t, u):
        """Its bad wing. It lets it down off its side a little, and looks; lays the torn skin flat with its nose; licks along the tear, long,
        three times; holds still with its chin on it; then folds it up small, as if somebody might take it."""
        k = keys(t, (0.1, 0), (1.3, 1.03), (1.6, 1), (6.3, 1), (7.6, 0))
        s = [bump(a, a + 0.5, a + 0.55, a + 0.95, t) for a in (2.2, 3.25, 4.3)]
        lick = sum(s)
        run = sum(keys(t, (a, -0.5), (a + 0.6, 0.5), (a + 0.95, -0.5)) * x for a, x in zip((2.2, 3.25, 4.3), s))
        rest = bump(5.1, 5.6, 6.2, 6.8, t)
        one_wing(E, p, 1, 0.42 * k, -4 * k)
        neck(p, *(v * k for v in (16, 18, 14, 4, 12)), y=[-v * k for v in (24, 31, 33, 30, 18)], z=[0, 0, 0, 4 * k, 12 * k])
        neck(p, 0, 0, 1 * lick, 2 * lick, -5 * lick, y=[0, 0, 5 * run, 8 * run, 12 * run])
        neck(p, *(v * rest for v in (4, 3, 2, 0, -4)))
        p.rot("jaw", 9 * lick).rot("tongue", -22 * lick).pos("tongue", 0, 0, -5 * lick)
        face(p, 0, 0, 0.4 * k * (1 - lick), 0.9 * rest + 0.5 * lick)
        shift(p, -4 * k, -9 * k, 0, 3 * k, -8 * k, -4 * k)
        p.rot("chest", 0, -9 * k, 0)
        tail(p, lambda i: (-0.5 * k, -(2.5 + 0.9 * i) * k))
        fins(p, -0.4 * k)
        frills(p, -0.6 * k)
        spines(p, lambda i: -0.5 * k)
        breathe(p, bump(5.0, 5.6, 5.7, 6.5, t), 2.6)

    # ---- habits ----
    def chop_lick(p, t, u):
        """Licks its chops, one side, the other, and works its jaw."""
        a = bump(0.1, 0.3, 0.5, 0.75, t) - bump(0.75, 0.95, 1.15, 1.4, t)
        k = abs(a)
        neck(p, 0, 0, -2 * k, -3 * k, -7 * k, y=[0, 0, 2 * a, 4 * a, 7 * a], z=[0, 0, 0, 3 * a, 14 * a])
        p.rot("jaw", 12 * k + 5 * bump(1.4, 1.55, 1.6, 1.75, t) + 5 * bump(1.75, 1.88, 1.92, 2.1, t)).rot("tongue", -26 * k, 22 * a, 0).pos("tongue", 0, 0, -5 * k)
        face(p, 0, 0.5 * k, 0, 0.5 * k)
        frills(p, 0.7 * k)
        shift(p, 0, -1.5 * k)

    def far_perk(p, t, u):
        """Up, all at once, mouth shut in the middle of a pant; a look a long way off; a step it doesn't take; down."""
        k = keys(t, (0, 0), (0.16, 1.1), (0.32, 1), (2.3, 1), (2.9, 0))
        a = dartish(t)
        shift(p, 0, 4 * k, -3 * k, -5 * k)
        neck(p, *(v * k for v in (-10, -8, -2, 6, 8)), y=[v * a for v in (4, 7, 9, 10, 15)], z=[0, 0, 0, 0, 7 * a])
        h = bump(1.2, 1.45, 2.1, 2.5, t)
        p.step("fore_right", 0, 9 * h, -5 * h, 28 * h)
        grip(p, "fore_right", 0.9 * h)
        spines(p, lambda i: 1.6 * bump(0.05 + 0.03 * i, 0.2 + 0.03 * i, 1.9, 2.8, t))
        frills(p, 1.7 * k)
        tail(p, lambda i: (2.4 * k, 0))
        fins(p, 1.8 * k)
        face(p, 0, 0, 1.0 * k)

    def dartish(t):
        return keys(t, (0.4, 0), (0.5, 1), (1.0, 1), (1.1, -0.6), (1.9, -0.6), (2.02, 0.2), (2.6, 0))

    def low_stretch(p, t, u):
        """Long and low, like something let out of a box: forefeet out, back hollow, the mane laid flat; and a shiver that runs out at the tail."""
        k = keys(t, (0, 0), (0.9, 1.04), (1.2, 1), (2.0, 1.05), (2.8, 0))
        shift(p, 0, -12 * k, 14 * k, 20 * k)
        for f in E.FORE:
            p.step(f, 2 * k, 0, -19 * k)
            grip(p, f, -1.2 * k)
        neck(p, *(v * k for v in (0, -10, -14, -10, -6)))
        face(p, 22 * bump(0.8, 1.2, 1.8, 2.2, t), 0.6 * k, 0, 0.9 * k)
        p.rot("tongue", -12 * k)
        spines(p, lambda i: -0.8 * k + 1.5 * bump(2.0 + 0.05 * i, 2.15 + 0.05 * i, 2.3 + 0.05 * i, 2.6 + 0.05 * i, t))
        for i, b in enumerate(E.TAIL):
            p.rot(b, (7 - 0.7 * i) * k, 5 * buzz(t - 0.05 * i, 7, 2.1, 2.25, 2.5, 2.8))
        fins(p, 1.6 * bump(2.4, 2.6, 2.8, 3.3, t), 8 * buzz(t, 7, 2.4, 2.6, 2.9, 3.2))

    standing(st, E, dict(shoulder_rub=(6.9, shoulder_rub), dig_sniff=(6.2, dig_sniff), flea_gnaw=(5.6, flea_gnaw), claw_scratch=(6.3, claw_scratch), nothing_bristle=(5.7, nothing_bristle), rag_tend=(7.6, rag_tend),
                         rim_peek=(5.7, below(E, spines, (40, 26, 8, -8, -10), 1.3)), tail_tease=(5.0, tease(E, spines, -2.4)),
                         chop_lick=(2.2, chop_lick), far_perk=(3.0, far_perk), low_stretch=(3.4, low_stretch)), through=("rim_peek",))
    return st


# ---------------------------------------------------------------- the Veilwing
def veilwing():
    import eyrie_sovereign_anims as E
    import veilwing_anims as V
    from eyrie_sovereign_anims import breathe, face, grip, neck, shift
    from veilwing_anims import folded, ribbons, spines, stream, tail, vanes
    st = grounded(Stage)("sky_dragon", E.LEGS, without=("heart", "spine", "pauldron"))
    snapt = V.step
    arm0 = aim((0.30, -0.30, 0.91), (-0.25, -1.0, -0.35))
    shut = folded(Pose()).s

    def unfold(p, sx, k, late, out, skin=(0.0, -1.0, 0.15), fore=0.0, hand=0.0):
        """As in great_antics.veilwing()."""
        to = [(b - a + 180) % 360 - 180 for a, b in zip(arm0, between(arm0, aim(out, skin), k))]
        d = Pose()
        folded(d, -1)
        for s, side in E.SIDES:
            if sx in (0, s):
                for n, v in d.r.items():
                    if n.endswith("_" + side) and not n.startswith("wing_arm"):
                        keep = fore if n.startswith("wing_fore") else hand
                        p.rot(n, *(x * late * (1 - keep) for x in v))
                for n in ("web_arm_", "web_fore_"):
                    if n + side in d.s:
                        p.scale(n + side, 1, 1, 1 + (1 / shut[n + side][2] - 1) * late)
                p.side("wing_arm", s, *to)
        return p

    def one_leg(p, k, leg="fore_right", sx=-1):
        """That foot drawn up into the plumes of its breast, and the rest of it over the other three."""
        shift(p, sx * 3.6 * k, 0.6 * k, 0.5 * k, 0, 0, sx * 1.8 * k)
        p.step(leg, sx * -1.5 * k, 17 * k, 3 * k, 62 * k)
        grip(p, leg, 1.1 * k)

    def stilt_nod(p, t, u):
        """8.4 s: a foot goes up into its plumes and it shuts its eyes there and then. It leans; further; the wing it needed for that
        is out before it is awake. It stands as if nothing had been, and goes on from where it was."""
        k = keys(t, (0, 0), (0.5, 0.55), (0.7, 0.5), (1.2, 1.04), (1.5, 1), (7.3, 1), (7.8, 0.25), (8.2, 0))
        z = keys(t, (1.2, 0), (2.3, 0.75), (2.6, 0.7), (3.3, 1), (4.35, 1.0), (4.47, -0.35), (5.1, -0.25), (6.1, 0.8), (6.9, 0.85), (7.8, 0))
        lean = keys(t, (2.4, 0), (3.2, 0.35), (3.5, 0.32), (4.38, 1), (4.62, -0.55), (4.9, 0.22), (5.2, 0))
        one_leg(p, k)
        shift(p, 5.5 * lean, 1.4 * min(0, lean), 0, 2 * z * max(0, lean), 0, 9 * lean)
        neck(p, *(v * z for v in (-10, -6, 14, 12, 15)), z=[-2 * lean, -2 * lean, 0, 3 * lean, 7 * lean])
        neck(p, *(v * bump(1.6, 2.3, 4.2, 4.4, t) for v in (0, 0, 1, 2, 5 * wave(t / 1.9))))
        w = keys(t, (4.34, 0), (4.5, 1.1), (4.75, 0.8), (4.95, 0.95), (5.35, 0.7), (6.0, 0))
        unfold(p, 1, 0.85 * w, 0.7 * w, (0.88, 0.42, -0.1))
        p.side("wing_arm", -1, 0, 0, 16 * w).side("wing_fore", -1, 0, -10 * w, 0)
        vanes(p, -0.7 * bump(4.36, 4.55, 5.0, 5.8, t), 14 * bump(4.36, 4.55, 5.0, 5.8, t))
        lk = bump(4.7, 4.85, 5.5, 5.75, t)
        g = snapt(t, (4.75, 1), (5.15, -1), (5.55, 0))
        neck(p, *(v * lk for v in (-4, 6, -4, -6, 2)), y=[2 * g, 4 * g, 7 * g, 9 * g, 16 * g])
        spines(p, lambda i: 2.4 * bump(4.36 + 0.03 * i, 4.5 + 0.03 * i, 5.2, 6.1, t) - 0.4 * max(0, z))
        tail(p, lambda i: (1.5 * w, -(1 + 0.8 * i) * keys(t - 0.05 * i, (4.3, 0), (4.6, 1), (5.0, -0.5), (5.6, 0))))
        stream(p, t / 4.2, 4, 0.3 + 0.8 * w)
        breathe(p, bump(2.3, 3.0, 3.1, 4.2, t) + bump(5.7, 6.5, 6.6, 7.7, t), 1.2)
        face(p, 0, 0, 0.9 * lk, 0.95 * ease(1.4, 2.1, t) * (1 - ease(4.36, 4.44, t)) + 0.95 * ease(5.7, 6.2, t) * (1 - ease(7.0, 7.3, t)))

    def mist_sip(p, t, u):
        """7.2 s, at the edge, over the breath that lies there: looks it over; the whole neck goes down like a rod, the beak is in it;
        and up, up, straight up, so that it runs down the inside. Twice; the second time it shakes the last of it off."""
        d = keys(t, (0.2, 0), (0.75, 0.16), (1.0, 0.12), (1.55, 1.04), (1.75, 1), (2.15, 1), (2.6, 0), (3.6, 0), (4.1, 1.0), (4.55, 1), (4.95, 0))
        up = keys(t, (2.1, 0), (2.85, 1.05), (3.05, 1), (3.35, 1), (3.75, 0), (4.5, 0), (5.2, 1.05), (5.4, 1), (5.9, 1), (6.5, 0))
        q = buzz(t, 5, 6.2, 6.35, 6.6, 7.0)
        shift(p, 0, -7 * d + 1.5 * up, -7 * d + 2 * up, 11 * d - 5 * up)
        neck(p, *(v * d for v in (50, 38, -2, -20, -6)))
        neck(p, *(v * up for v in (-2, -6, -26, -40, -42)), z=[0, 0, 2 * q, 5 * q, 16 * q])
        n = bump(1.7, 1.8, 1.85, 1.95, t) + bump(1.95, 2.02, 2.05, 2.12, t) + bump(4.2, 4.28, 4.32, 4.42, t)
        neck(p, 0, 0, 0, 0, 5 * n)
        for a in (3.0, 3.25, 5.45, 5.75):
            g = bump(a, a + 0.1, a + 0.13, a + 0.3, t)
            p.scale("throat", 1 + 0.25 * g, 1 + 0.4 * g, 1)
            neck(p, 0, 0, 1.5 * g, 1.5 * g, -4 * g)
        face(p, 13 * n + 7 * up * (1 - bump(3.0, 3.1, 3.4, 3.5, t)), 0, 0.5 * d, 0.7 * up)
        spines(p, lambda i: 0.9 * up + 1.2 * bump(6.15 + 0.03 * i, 6.3 + 0.03 * i, 6.6, 7.1, t))
        for i, f in enumerate(E.FORE):
            grip(p, f, 0.9 * d)
        unfold(p, 0, 0.10 * d, 0.05 * d, (0.7, 0.3, 0.6))
        tail(p, lambda i: (2.4 * d - 0.8 * up, (0.6 + 0.4 * i) * wave(t / 3.6, 0.05 * i) * bump(0, 1, 6, 7.2, t)))
        stream(p, t / 3.6, 3, 0.6 * bump(0, 1, 6, 7.2, t))
        for sx, s in E.SIDES:
            p.rot("barbel_" + s, -18 * d + 14 * up, 0, 6 * q)

    def sun_bask(p, t, u):
        """7.8 s: hangs itself out to dry: both wings half open, wrists high, the skin of them slack; turns a little to have it from
        the other side; a shake of the lot; and folds up a length at a time."""
        k = keys(t, (0, 0), (0.35, -0.05), (1.3, 0.8), (1.55, 0.76), (2.2, 1.03), (2.5, 1), (6.2, 1), (7.3, 0))
        f = keys(t, (0.3, 0), (1.7, 0.7), (2.6, 1), (6.0, 1), (7.0, 0))
        tn = keys(t, (2.6, 0), (3.6, 1), (4.3, 0.95), (5.2, -0.8), (5.7, -0.75), (6.8, 0))
        q = bump(5.35, 5.5, 5.85, 6.2, t)
        unfold(p, 0, k, 0.86 * f, (0.80, 0.34, 0.30), (0.0, -1.0, 0.42), 0.16, 0.10)
        for i, (n, _) in enumerate(E.FINGERS):
            p.both(n, 0, -5 * f, (2 * wave(t / 1.7, 0.1 * i) + 0) * f + 5 * q * math.sin(TAU * 5.5 * t - 0.7 * i))
        p.both("primary", 0, 0, -10 * f + 6 * q * math.sin(TAU * 5.5 * t - 2.2) + 3 * f * wave(t / 1.7, 0.4))
        p.both("wing_arm", 0, 0, 3 * q * math.sin(TAU * 5.5 * t))
        shift(p, 1.5 * tn, 1.2 * k, 0.8 * k, -8 * k, 5 * tn, -4 * tn)
        neck(p, *(v * k for v in (4, 8, 10, -8, -14)), y=[5 * tn, 7 * tn, 9 * tn, 10 * tn, 14 * tn], z=[0, 0, 0, 3 * tn, 9 * tn])
        breathe(p, bump(2.0, 2.9, 3.1, 4.4, t) + bump(4.5, 5.2, 5.3, 6.4, t), 1.3)
        vanes(p, -0.8 * k, 16 * k, 8 * k)
        tail(p, lambda i: ((1.4 - 0.1 * i) * k, -(0.6 + 0.35 * i) * tn))
        ribbons(p, lambda i: -3 * k, 0, 1.2 * k)
        stream(p, t / 7.8, 5, 0.9 * k)
        spines(p, lambda i: 1.1 * bump(0.8 + 0.08 * i, 1.4 + 0.08 * i, 5.8, 6.8, t) + 0.5 * q)
        face(p, 5 * k, 0, 0, 0.8 * bump(2.4, 3.0, 5.2, 5.4, t))
        for n in E.LEGS:
            grip(p, n, 0.6 * k)

    def still_strike(p, t, u):
        """7.0 s: something in the ground in front of it. It draws its neck in, a joint at a time; stops; a foot goes up and stays up;
        nothing moves at all; and the beak is in the ground before anyone saw it go. Comes up with it, tosses it, and it was a stone."""
        a = keys(t, (0.1, 0), (0.5, 0.35), (0.95, 0.35), (1.35, 0.7), (1.8, 0.7), (2.2, 1), (3.5, 1.08), (3.6, 0))
        s = keys(t, (3.48, 0), (3.62, 1.08), (3.72, 1), (4.15, 1), (4.6, 0.12), (4.9, 0))
        c = snapt(t, (0.45, 7), (1.3, -9), (2.1, 4), (3.4, 0))
        shift(p, 0, -5 * a - 8 * s, 4 * a - 14 * s, 3 * a + 13 * s)
        neck(p, *(v * a for v in (-22, 6, 24, 16, -4)), z=[0, 0, 0, 0.4 * c, 1.6 * c])
        neck(p, *(v * s for v in (62, 38, -8, -26, -2)))
        l = bump(1.35, 1.75, 3.4, 3.6, t)
        p.step("fore_left", 0, 9 * l, -5 * l - 5 * bump(3.42, 3.6, 4.2, 4.8, t), 36 * l)
        grip(p, "fore_left", 0.9 * l)
        up = keys(t, (4.35, 0), (4.85, 1), (5.05, 0.6), (5.2, 1.15), (5.42, 1), (5.9, 0.25), (6.6, 0))
        neck(p, *(v * up for v in (-4, 4, -16, -20, -26)))
        w = bump(5.45, 5.65, 6.1, 6.7, t)
        neck(p, *(v * w for v in (6, 10, 4, 6, 14)), y=[0, 3 * w, 5 * w, 8 * w, 16 * w], z=[0, 0, 0, 6 * w, 24 * w])
        gape = bump(3.5, 3.58, 3.6, 3.68, t)
        face(p, 24 * gape + 5 * bump(3.7, 3.8, 5.1, 5.2, t) + 22 * bump(5.12, 5.2, 5.28, 5.4, t), 0, 0.9 * w - 0.5 * a, 0)
        spines(p, lambda i: -0.6 * a + 2.0 * bump(3.55 + 0.03 * i, 3.72 + 0.03 * i, 4.2, 4.9, t) + 1.3 * w)
        p.both("wing_arm", 0, 0, -22 * bump(3.46, 3.6, 3.9, 4.6, t)).both("wing_fore", 0, -26 * bump(3.46, 3.62, 3.9, 4.6, t), 0)
        vanes(p, -0.4 * bump(3.46, 3.6, 3.9, 4.6, t), 8 * bump(3.46, 3.6, 3.9, 4.6, t))
        tail(p, lambda i: (0.6 * a + 2.8 * s, 0.5 * i * wave(t / 1.5, 0.08 * i) * bump(2.2, 2.6, 3.3, 3.45, t)))
        stream(p, t / 3.5, 3, 0.5 * (1 - bump(1.4, 2.2, 3.4, 3.6, t)) * bump(0, 0.5, 6, 7, t))

    def down_toss(p, t, u):
        """7.6 s: draws a loose plume from its shoulder, holds it, and lets go of it high up. It comes down, this way, that way, and
        the head goes with it, this way, that way, all the way to the ground; and gives it a push to see whether it does it again."""
        r = keys(t, (0, 0), (0.75, 1.03), (0.95, 1), (1.6, 1), (2.05, 0))
        n = bump(0.85, 1.0, 1.4, 1.55, t) * math.sin(TAU * 4 * t)
        neck(p, *(v * r for v in (2, 12, 6, 6, 26)), y=[v * r for v in (26, 38, 44, 36, 20)], z=[0, 0, 0, 0, -10 * r])
        neck(p, 0, 0, 0, 2 * n, 5 * n)
        pull = bump(1.45, 1.6, 1.62, 1.8, t)
        neck(p, 0, -5 * pull, -8 * pull, -6 * pull, -8 * pull)
        hi = keys(t, (1.7, 0), (2.4, 1.05), (2.6, 1), (3.1, 1), (4.0, 0.2), (4.8, 0))
        neck(p, *(v * hi for v in (4, 2, -16, -22, -20)))
        fall = keys(t, (3.1, 0), (3.8, 0.35), (4.5, 0.7), (5.3, 1), (6.2, 1), (7.2, 0))
        sw = keys(t, (2.7, 0), (3.2, 1), (3.8, -1), (4.4, 0.9), (5.0, -0.5), (5.4, 0))
        neck(p, *(v * fall for v in (38, 34, 4, -10, 0)), y=[4 * sw, 6 * sw, 8 * sw, 10 * sw, 14 * sw], z=[0, 0, 0, -3 * sw, -13 * sw])
        shift(p, 1.5 * r + 1.2 * sw, -3 * fall, -3 * fall, 6 * fall, -4 * r, 0)
        puff = bump(5.6, 5.74, 5.84, 6.1, t)
        neck(p, 0, 0, 4 * puff, 6 * puff, 9 * puff)
        breathe(p, bump(5.2, 5.5, 5.6, 5.75, t), 2)
        l = bump(5.0, 5.3, 6.0, 6.5, t)
        p.step("fore_right", 0, 6 * l, 2 * l, 28 * l)
        grip(p, "fore_right", 0.8 * l)
        shift(p, -2.5 * l, 0, 0, 0, 0, -1.2 * l)
        p.side("wing_arm", -1, 0, 5 * r, -16 * r)
        face(p, 5 * n * r + 6 * bump(1.5, 1.6, 2.9, 3.05, t) + 11 * bump(3.02, 3.1, 3.2, 3.4, t) + 12 * puff, 0, 0.8 * bump(2.9, 3.2, 6.2, 6.8, t), 0.45 * r)
        spines(p, lambda i: 1.0 * bump(3.0 + 0.04 * i, 3.3 + 0.04 * i, 5.4, 6.4, t) + 1.0 * puff)
        tail(p, lambda i: (0, 0.35 * i * sw))
        stream(p, t / 3.8, 3, 0.5 * bump(0, 1, 6.6, 7.6, t))

    def wind_sail(p, t, u):
        """7.4 s: the wind has come round, and it feels for it: neck out along it, eyes shut, ribbons streaming; the wings come up by
        themselves; it goes up on its toes under them, higher, all but off the ground; thinks better of it, and sits back into its feet."""
        w = keys(t, (0, 0), (0.9, 0.35), (1.3, 0.3), (2.3, 0.75), (2.7, 0.7), (3.6, 1.04), (4.6, 1), (5.3, 0.3), (5.7, 0.35), (6.6, 0))
        toe = keys(t, (1.9, 0), (2.5, 0.6), (2.85, 0.4), (3.5, 1.05), (3.9, 0.85), (4.3, 1.08), (4.75, 0.9), (5.05, -0.55), (5.5, 0.1), (6.2, 0))
        unfold(p, 0, w, 0.95 * w, (0.95, 0.22, -0.16), (0.0, -0.75, 0.75))
        for i, (n, _) in enumerate(E.FINGERS):
            p.both(n, 0, 0, 2.6 * w * wave(1.5 * t, -0.09 * i))
        p.both("primary", 0, 0, -8 * w + 4 * w * wave(1.5 * t, -0.45))
        p.both("wing_arm", 0, 0, -5 * toe + 3 * w * wave(0.75 * t))
        shift(p, 1.2 * wave(0.4 * t) * w, 7 * toe, -4 * w, 3 * w - 3 * toe, 0, 2.2 * w * wave(0.4 * t, 0.2))
        for f in E.LEGS:
            back = f in E.HIND
            p.step(f, 0, 3.2 * max(0, toe) * (1.0 if back else 1.35), 0, 24 * max(0, toe))
            grip(p, f, -0.8 * max(0, toe))
        neck(p, *(v * w for v in (18, 16, -8, -16, -16)))
        neck(p, *(1.4 * w * wave(1.1 * t, -0.1 * i) for i in range(5)))
        vanes(p, -1.0 * w, 6 * w + 5 * w * wave(1.5 * t, -0.3), 4 * w)
        tail(p, lambda i: (1.6 * w + 0.8 * w * wave(0.9 * t, -0.08 * i), (0.4 + 0.4 * i) * w * wave(0.6 * t, -0.07 * i)))
        ribbons(p, lambda i: 2 * w, 0, 1.0 * w)
        stream(p, 0.9 * t, 1, 1.4 * w)
        spines(p, lambda i: -0.5 * w + 0.3 * w * wave(2.2 * t, 0.13 * i) + 1.2 * bump(5.0 + 0.03 * i, 5.15 + 0.03 * i, 5.6, 6.4, t))
        breathe(p, bump(0.4, 1.4, 1.6, 2.4, t) + bump(2.6, 3.5, 4.6, 5.3, t), 1.5)
        face(p, 0, 0, 0.6 * bump(4.9, 5.1, 5.8, 6.6, t), 0.9 * bump(0.8, 1.3, 4.5, 4.8, t))

    def bow_greet(p, t, u):
        """7.0 s, two of them face to face, as cranes do it: up, very tall, and hold it; down, wings lifting behind, beak to the ground;
        a spring on stiff legs with the wings open; down once more, lower; and up, beaks to the sky, side by side, without a sound."""
        tall = keys(t, (0, 0), (0.5, 1.06), (0.7, 1), (1.15, 1), (1.5, 0), (5.0, 0), (5.7, 1.05), (5.9, 1), (6.3, 1), (6.9, 0))
        d = keys(t, (1.1, 0), (1.75, 1.05), (1.95, 1), (2.25, 1), (2.55, -0.1), (3.5, 0), (4.05, 1.12), (4.3, 1.05), (4.8, 1.05), (5.35, 0))
        h = hops(t, (2.6, 3.25))
        c = bump(2.4, 2.56, 2.58, 2.68, t) + bump(3.2, 3.32, 3.36, 3.6, t)
        wg = max(0, 0.55 * bump(1.3, 1.8, 2.2, 2.45, t) + keys(t, (2.45, 0), (2.72, 1.05), (3.1, 0.95), (3.7, 0.5), (4.2, 0.62), (4.8, 0.6), (5.6, 0)))
        unfold(p, 0, wg, 0.9 * wg, (0.72, 0.66, 0.10), (0, -1, 0.3))
        p.both("wing_arm", 0, 0, 14 * math.sin(TAU * 2.4 * (t - 2.6)) * bump(2.55, 2.75, 3.1, 3.4, t))
        for i, (n, _) in enumerate(E.FINGERS):
            p.both(n, 0, 0, 5 * math.sin(TAU * 2.4 * (t - 2.72) - 0.4 * i) * bump(2.55, 2.75, 3.2, 3.5, t))
        shift(p, 0, 2.5 * tall - 6 * d - 6 * c + 17 * h, -3 * d + 1.5 * tall, 9 * d - 6 * tall - 4 * h)
        for f in E.LEGS:
            p.step(f, 0, 17 * h, 2 * h * (1 if f in E.HIND else -1), 26 * h)
            grip(p, f, 0.7 * h)
        neck(p, *(v * tall for v in (6, 18, -18, -26, -34)))
        neck(p, *(v * max(-0.2, d) for v in (50, 38, 0, -8, 4)))
        neck(p, *(v * h for v in (-8, -4, 0, 0, -8)))
        neck(p, 0, 0, 0, 0, 0, y=[0, 0, 0, 5 * bump(4.3, 4.6, 4.7, 5.0, t), 12 * bump(4.3, 4.6, 4.7, 5.0, t)])
        spines(p, lambda i: 2.0 * tall + 1.8 * bump(1.5 + 0.05 * i, 1.8 + 0.05 * i, 2.3, 2.9, t) + 2.0 * bump(3.8 + 0.05 * i, 4.1 + 0.05 * i, 4.8, 5.4, t))
        vanes(p, -0.9 * wg, 20 * wg, 8 * wg)
        tail(p, lambda i: (2.0 * d + 1.4 * h, 0))
        ribbons(p, lambda i: -5 * h, 0, 1.4 * wg)
        stream(p, t / 3.5, 4, 0.9 * bump(0, 1, 6, 7, t))
        breathe(p, tall, 1.6)
        face(p, 5 * tall, 0, 0.8 * d, 0.6 * bump(5.7, 5.9, 6.2, 6.6, t) + 0.8 * bump(1.75, 1.85, 1.95, 2.1, t))

    # ---- its small habits
    def side_stretch(p, t, u):
        """5.6 s: one wing and the leg under it, right out and back, long; the neck drawn in and to the other side; a tremble at the end."""
        k = keys(t, (0, 0), (0.45, 0.3), (0.65, 0.27), (1.9, 1), (3.1, 1.03), (4.5, 0))
        f = keys(t, (0.4, 0), (2.1, 1), (3.1, 1.02), (4.2, 0))
        q = buzz(t, 7, 2.3, 2.7, 3.0, 3.3)
        shift(p, -4.5 * k, 0.5 * k, -4 * k, 2 * k, 0, -4 * k)
        unfold(p, 1, k, 0.92 * f, (0.80, -0.05, 0.62), (0, -1, 0.1))
        for i, (n, _) in enumerate(E.FINGERS):
            p.side(n, 1, 0, 0, -3 * f + 2.5 * q)
        p.step("hind_left", 3 * k, 6 * bump(0.5, 1.1, 1.5, 2.2, t) + 3 * k + 5 * bump(3.3, 3.8, 4.0, 4.6, t), 18 * k, 26 * k)
        grip(p, "hind_left", -0.9 * k + 0.3 * q)
        neck(p, *(v * k for v in (-8, -4, 10, 12, -2)), y=[v * k for v in (4, 6, 8, 8, 10)], z=[0, 0, 0, 0, 7 * k + 2 * q])
        p.side("vane", 1, 0, 40 * f, -8 * f)
        tail(p, lambda i: (0.8 * k, 1.2 * k))
        spines(p, lambda i: 0.7 * k + 0.5 * q)
        face(p, 7 * bump(2.4, 2.8, 3.1, 3.5, t), 0, 0, 0.8 * bump(1.6, 2.2, 3.1, 3.5, t))

    def plume_shake(p, t, u):
        """3.0 s: the crest itches: shakes it out, quick, neck stretched low; the plumes lie down one after the other, and one doesn't."""
        k = bump(0, 0.35, 1.1, 1.8, t)
        q = [bump(0.3 + 0.03 * i, 0.45 + 0.03 * i, 0.95, 1.3, t) * math.sin(TAU * 6 * (t - 0.035 * (4 - i))) for i in range(5)]
        neck(p, *(v * k for v in (18, 14, -10, -16, 0)), y=[0, 0, 0, 4 * q[3], 8 * q[4]], z=[2 * q[0], 5 * q[1], 9 * q[2], 13 * q[3], 24 * q[4]])
        spines(p, lambda i: 2.4 * keys(t, (0.15, 0), (0.4, 1), (1.2, 1), (1.4 + 0.1 * i, 0.9), (1.7 + 0.1 * i, 0)) + 0.4 * q[4])
        p.rot("crest_3", 13 * bump(1.7, 1.8, 2.35, 2.45, t))
        neck(p, 0, 0, 0, 0, -6 * bump(2.2, 2.32, 2.36, 2.7, t), z=[0, 0, 0, 0, 10 * bump(2.2, 2.32, 2.36, 2.7, t)])
        for sx, s in E.SIDES:
            p.rot("frill_" + s, 0, 14 * k * sx, 10 * q[4]).rot("barbel_" + s, -8 * k, 0, 22 * q[4])
        p.both("wing_arm", 0, 0, -6 * k + 2 * q[0])
        face(p, 4 * k, 0, 0, 0.9 * k)
        stream(p, t / 3, 3, 0.4 * k)

    def beak_wipe(p, t, u):
        """4.4 s: lifts a forefoot and wipes the beak along it, one side, the other; looks the foot over, and puts it down."""
        k = keys(t, (0, 0), (0.7, 1), (3.4, 1), (4.3, 0))
        l = keys(t, (0, 0), (0.7, 1.05), (0.9, 1), (3.3, 1), (3.9, 0))
        s = keys(t, (0.8, 0), (1.05, 1), (1.45, -1), (1.65, -1), (1.9, -1), (2.0, -1), (2.35, 1), (2.6, 0.2), (3.3, 0))
        r = keys(t, (0.8, 0), (1.0, 1), (1.5, 1), (1.75, -1), (2.4, -1), (2.65, 0), (4, 0))
        shift(p, -3.5 * k, -2 * k, 2 * k, 3 * k, 0, -2.5 * k)
        p.step("fore_right", 3 * l, 14 * l, -9 * l, 30 * l + 6 * s * l)
        grip(p, "fore_right", 0.7 * l - 1.2 * bump(2.7, 2.9, 3.0, 3.2, t))
        neck(p, *(v * k for v in (30, 34, 8, 2, 12)), y=[4 * k, 6 * k, 6 * k, 5 * k, 3 * k + 7 * s], z=[0, 0, 0, 5 * r, 26 * r])
        neck(p, 2 * s, 2 * s, 0, 0, 3 * s)
        face(p, 0, 0, 0.6 * bump(2.6, 2.8, 3.2, 3.6, t), 0.7 * bump(0.8, 1.0, 2.4, 2.6, t))
        spines(p, lambda i: 0.9 * bump(2.55 + 0.03 * i, 2.75 + 0.03 * i, 3.2, 3.8, t))
        tail(p, lambda i: (0, 0.5 * k))

    standing(st, E, dict(stilt_nod=(8.4, stilt_nod), mist_sip=(7.2, mist_sip), sun_bask=(7.8, sun_bask), still_strike=(7.0, still_strike), down_toss=(7.6, down_toss), wind_sail=(7.4, wind_sail),
                         bow_greet=(7.0, bow_greet), tail_tease=(5.0, tease(E, spines, -3.0)),
                         side_stretch=(5.6, side_stretch), plume_shake=(3.0, plume_shake), beak_wipe=(4.4, beak_wipe)), through=("mist_sip",))
    return st


# ---------------------------------------------------------------- the Wyrm
def wyrm():
    import wyrm_anims as W
    st, N, SIDES, LEGS = W.st, W.N, W.SIDES, W.LEGS

    def link(i):
        return "body_%d" % i

    def legs(p, fore=None, hind=None):
        for kind, sx, _ in LEGS:
            v = fore if kind == "foreleg" else hind
            if v:
                p.side(kind, sx, x=v[0], z=v[1]).side(kind + "_low", sx, x=v[2]).side(kind + "_foot", sx, x=v[3])

    def hover(p, t, u):
        """Hanging there, 8.8 s: it lets itself sink, and a few strokes bring it up again; a paw held still in between; it tastes the air
        once, and looks where that came from."""
        b = 0.5 - 0.5 * math.cos(TAU * u * 3)
        up = keys(t, (0, 0), (2.6, -1.0), (3.1, -0.95), (4.4, 0.75), (5.2, 0.55), (7.0, -0.5), (8.0, 0.15), (8.8, 0))
        work = 0.35 + 0.65 * bump(2.7, 3.2, 4.0, 4.8, t) + 0.35 * bump(6.9, 7.3, 7.8, 8.4, t)
        st.tuck(p, 0.34 + 0.12 * (1 - work), 17 * work, u * 7)
        st.whiskers(p, u, 11, 4)
        st.frills(p, 6 * wave(u * 3, 0.2) - 10 * bump(1.2, 2.0, 2.8, 3.2, t) + 10 * bump(5.0, 5.2, 5.9, 6.6, t))
        p.rot("jaw", 3 * b).scale("throat", 1, 1 + 0.16 * b, 1).rot("beard", 7 * wave(u * 4, 0.3), 5 * wave(u * 3))
        p.pos("root", 0, 1.5 * up, 0).rot("root", -2.5 * keys(t, (0, 0), (1.6, -1), (3.0, 0), (3.8, 1), (4.9, 0), (6.2, -0.6), (7.5, 0.4), (8.8, 0)))
        a = keys(t, (4.6, 0), (5.05, 1), (6.0, 0.9), (6.5, -0.35), (7.4, -0.25), (8.4, 0))
        p.rot("neck_1", -7 - 2.5 * up, 5 * a).rot("neck_2", 0, 5 * a).rot("head", 6 + 2 * up + 1.2 * wave(u * 3, 0.25), 11 * a, 2.5 * wave(u) + 6 * a)
        st.crests(p, 3 * b + 14 * bump(5.0, 5.2, 5.8, 6.6, t))
        st.taste(p, t, 4.7)
        st.lids(p, bump(1.6, 1.66, 1.7, 1.82, t) + bump(6.35, 6.42, 6.46, 6.58, t) + 0.35 * bump(1.7, 2.1, 2.8, 3.1, t))
        p.both("tail_fan", 0, 8 * wave(u * 3, 0.4) + 10 * work - 5, 7 * wave(u * 3, 0.6))

    def hoop_play(p, t, u):
        """Its act takes it round to the right. There is a tail there. It has never got hold of it yet; a snap, a snap, and it does; is
        towed round by it; it hurts; it lets go and looks at it."""
        k = keys(t, (0.2, 0), (1.0, 1), (4.7, 1), (5.4, 0))
        w = bump(3.0, 3.15, 4.3, 4.45, t)
        for i in range(1, N + 1):
            p.rot(link(i), 0, -4.5 * k * min(1, i / 3))
        n1, n2, n3 = (bump(a, a + 0.16, a + 0.19, a + 0.36, t) for a in (1.5, 2.15, 2.8))
        s = n1 + n2 + n3 + w
        p.rot("neck_1", 0, 20 * k + 10 * min(1, s)).rot("neck_2", 0, 16 * k + 10 * min(1, s)).rot("head", 0, 10 * k + 12 * min(1, s), 10 * k + 5 * w * math.sin(TAU * 4 * t))
        p.pos("neck_1", 0, 0, -1.6 * min(1, s))
        for a in (1.5, 2.15, 2.8):
            p.rot("jaw", 32 * bump(a - 0.12, a + 0.08, a + 0.14, a + 0.2, t))
        p.rot("jaw", 6 * w)
        st.frills(p, 20 * k - 26 * w)
        st.crests(p, 22 * k)
        ouch = bump(4.32, 4.42, 4.75, 5.3, t)
        p.rot("tail_tip", 0, 26 * math.sin(TAU * 3.2 * t) * bump(1.2, 1.5, 2.8, 3.0, t) - 34 * ouch)
        p.both("tail_fan", 0, 14 * k + 26 * ouch)
        st.scales(p, 1, lambda v: 30 * strike(4.34 + 0.25 * (1 - v), 4.46 + 0.25 * (1 - v), 5.4, t))
        st.whiskers(p, t * 1.6, 9 * k, back=20 * k)
        for kind, sx, ph in LEGS:
            p.side(kind, sx, x=26 * k + 24 * k * wave(2.3 * t, ph), z=-18 * k).side(kind + "_foot", sx, x=20 * k * wave(2.3 * t, ph + 0.2))
        lk = keys(t, (4.7, 0), (5.2, 1), (6.0, 1), (6.7, 0))
        p.rot("neck_1", -10 * lk, 26 * lk).rot("neck_2", -4 * lk, 30 * lk).rot("head", 8 * lk, 26 * lk, 22 * bump(5.4, 5.65, 6.0, 6.5, t))
        st.lids(p, bump(4.34, 4.42, 4.6, 4.8, t))

    def grip_round(p, t, u):
        """Up round a pillar, close (its act swims the way): the paws on the inside go over the stone hand over hand, the outer ones spread;
        at the top the head comes round over it and looks down the way it came."""
        k = keys(t, (0.2, 0), (0.9, 1), (5.4, 1), (6.3, 0))
        for kind, sx, ph in LEGS:
            q = 1.5 * t + ph
            reach = max(0, math.sin(TAU * q))
            if sx < 0:  # the right side is the inside
                p.side(kind, sx, x=(-6 + 30 * math.cos(TAU * q)) * k, z=(26 - 24 * reach) * k).side(kind + "_low", sx, x=(18 - 26 * reach) * k, z=20 * k).side(kind + "_foot", sx, x=(-24 + 34 * reach) * k)
            else:
                p.side(kind, sx, x=(24 + 12 * math.cos(TAU * q)) * k, z=-30 * k).side(kind + "_low", sx, x=-10 * k).side(kind + "_foot", sx, x=16 * k)
        top = keys(t, (4.2, 0), (4.8, 1.05), (5.0, 1), (5.9, 1), (6.8, 0))
        p.rot("neck_1", 10 * k * (1 - top) + 30 * top, 12 * k + 10 * top).rot("neck_2", 26 * top, 10 * k + 8 * top).rot("head", -8 * k * (1 - top) + 14 * top, 12 * k, 8 * k + 16 * bump(5.0, 5.25, 5.6, 6.0, t))
        st.scales(p, 1, lambda v: 16 * k * max(0, math.sin(TAU * (1.1 * t - v))))
        st.frills(p, -10 * k + 34 * top)
        st.crests(p, 16 * top)
        st.whiskers(p, t * 1.3, 7, back=26 * k)
        st.taste(p, t, 5.3)
        p.both("tail_fan", 0, 16 * k + 8 * wave(1.5 * t))

    def leap_plunge(p, t, u):
        """Down first; then up through the top of it with everything folded, and out: open, every fin and paw of it, at the very
        height; hangs there; folds from the nose back, and is gone in again; and has to shake its head after."""
        dn, op = bump(0.1, 0.7, 1.2, 1.7, t), keys(t, (2.15, 0), (2.45, 1.1), (2.65, 1), (3.0, 0.95), (3.4, 0))
        inn = keys(t, (1.0, 0), (1.5, 1), (2.15, 1), (2.4, 0), (3.1, 0), (3.5, 1), (4.3, 1), (4.9, 0))
        st.tuck(p, 0.85 * inn, 0, 0)
        p.rot("neck_1", -10 * dn - 22 * op + 16 * bump(3.0, 3.3, 3.5, 4.0, t)).rot("neck_2", -10 * op).rot("head", 8 * dn - 6 * op + 12 * bump(3.0, 3.3, 3.5, 4.0, t))
        along(p, N, lambda i: -20 * math.sin(math.pi * i / (N + 1)) * keys(t - 0.03 * i, (2.0, 0), (2.5, 1), (2.9, 1), (3.5, 0)))
        for kind, sx, _ in LEGS:
            p.side(kind, sx, x=(-40 if kind == "foreleg" else 26) * op, z=-34 * op).side(kind + "_foot", sx, x=-26 * op + 8 * op * math.sin(TAU * 5 * t))
        st.fins(p, -30 * op + 6 * op * math.sin(TAU * 6 * t))
        st.frills(p, -22 * inn + 50 * op)
        st.crests(p, 40 * op - 8 * inn)
        st.scales(p, 1, lambda v: 26 * bump(2.1 + 0.4 * v, 2.3 + 0.4 * v, 2.8 + 0.3 * v, 3.3 + 0.3 * v, t))
        p.rot("jaw", 24 * bump(2.2, 2.4, 2.7, 3.0, t))
        p.both("tail_fan", 0, 34 * bump(2.5, 2.8, 3.1, 3.6, t))
        st.lids(p, 0.8 * bump(1.7, 1.9, 2.1, 2.2, t) + bump(3.3, 3.4, 3.6, 3.7, t))
        q = buzz(t, 4.6, 4.6, 4.8, 5.1, 5.6)
        p.rot("neck_1", 0, 0, 12 * q).rot("head", 0, 9 * q, 24 * q)
        st.whiskers(p, t, 5, back=36 * inn - 20 * op)

    def belly_float(p, t, u):
        """Turns over, belly up, and lies there on nothing at all: paws folded on its chest, tail sculling; scratches itself, long and
        with feeling, a hind leg going of its own accord; yawns; and rolls back the way it came."""
        k = keys(t, (0.2, 0), (0.55, -0.06), (1.7, 1.04), (2.1, 1), (6.4, 1), (6.7, 1.05), (7.7, -0.03), (8.0, 0))
        r = keys(t, (0.1, 0), (0.5, -0.1), (1.5, 1), (6.3, 1), (7.4, 0))
        p.rot("root", 5 * k, 0, 176 * k)
        p.pos("root", 0, -3 * k + 1.0 * k * wave(t / 3.3), 0)
        along(p, N, lambda i: (5.5 if i < 6 else -4.2) * k + 1.2 * k * wave(t / 3.3, -0.06 * i))
        for i in range(8, N + 1):
            p.rot(link(i), 0, 8 * k * wave(0.55 * t, -0.07 * i))
        p.rot("neck_1", 16 * k).rot("neck_2", 14 * k).rot("head", 6 * k, 0, -10 * k + 8 * k * wave(t / 4))
        s = bump(3.0, 3.3, 4.6, 4.9, t)
        q = math.sin(TAU * 4.4 * t) * s
        for sx in (1, -1):
            it = s if sx < 0 else 0
            p.side("foreleg", sx, x=(-22 + 30 * it) * k + 10 * q * (sx < 0), z=(24 - 6 * it) * k).side("foreleg_low", sx, x=(-52 + 20 * it) * k + 12 * q * (sx < 0), z=16 * k).side("foreleg_foot", sx, x=(46 + 10 * it) * k - 22 * q * (sx < 0))
            p.side("hindleg", sx, x=-16 * k + (16 * math.sin(TAU * 4.4 * t + 1) * s if sx < 0 else 0), z=-26 * k).side("hindleg_low", sx, x=20 * k).side("hindleg_foot", sx, x=34 * k + (22 * math.sin(TAU * 4.4 * t) * s if sx < 0 else 0))
        y = bump(5.0, 5.4, 5.8, 6.2, t)
        p.rot("jaw", 34 * y + 5 * s).rot("head", -14 * y).pos("tongue", 0, 0, -3 * y).rot("tongue", -18 * y)
        st.lids(p, 0.55 * bump(1.8, 2.3, 6.3, 6.6, t) + 0.5 * max(s, y))
        st.frills(p, -12 * k + 22 * s)
        st.whiskers(p, t / 2, 8 * k, lift=-14 * r)
        p.both("tail_fan", 0, 14 * k + 8 * k * wave(0.55 * t, -0.2))

    def lip_doze(p, t, u):
        """Up a wall from under the edge of it (its act), and only the head and two paws come over the top; the rest hangs. Chin down. The
        eyes shut. A paw slips; it hauls that back; the chin goes down again; and it lets go and slides off as it is."""
        k = keys(t, (0.5, 0), (1.3, 1.05), (1.6, 1), (7.6, 1), (8.4, 0))
        ch = keys(t, (1.7, 0), (2.4, 1), (4.9, 1), (5.02, 0.45), (5.5, 0.4), (6.1, 1), (7.4, 1), (8.0, 0))
        z = keys(t, (2.6, 0), (3.6, 0.75), (3.9, 0.7), (4.6, 1), (4.92, 1), (5.0, 0), (6.4, 0.3), (7.0, 1), (7.7, 1), (8.1, 0))
        sl = keys(t, (4.7, 0), (4.98, 1), (5.4, 1), (5.65, 0))
        p.rot("neck_1", 8 * k + 15 * ch).rot("neck_2", 6 * k + 5 * ch).rot("head", -9 * k - 14 * ch, 6 * k * wave(t / 6) * (1 - z), 7 * z)
        hang = keys(t, (0.9, 0), (2.6, 1), (7.4, 1), (8.5, 0))  # what swims up the wall would draw level again, hanging there: this holds it down
        along(p, N, lambda i: (-16 * min(i, 5) + 4 * wave(0.17 * t, -0.04 * i)) * hang)
        for sx in (1, -1):
            s = sl if sx < 0 else 0
            grab = bump(0.5 + 0.2 * (sx < 0), 0.9 + 0.2 * (sx < 0), 0.95 + 0.2 * (sx < 0), 1.3 + 0.2 * (sx < 0), t)
            p.side("foreleg", sx, x=(-66 + 60 * s) * k - 22 * grab, z=-12 * k).side("foreleg_low", sx, x=(46 - 34 * s) * k).side("foreleg_foot", sx, x=(20 + 30 * s) * k + 16 * grab)
            p.side("hindleg", sx, x=(18 + 8 * wave(t / 2.6, 0.25 * sx)) * k, z=-4 * k).side("hindleg_foot", sx, x=30 * k)
        for i in range(7, N + 1):
            p.rot(link(i), 0, 3.5 * k * wave(0.3 * t, -0.05 * i))
        st.lids(p, z)
        st.frills(p, -14 * z + 34 * bump(4.94, 5.06, 5.4, 6.0, t))
        st.crests(p, 26 * bump(4.94, 5.06, 5.4, 6.0, t) - 6 * z)
        st.scales(p, 1, lambda v: 22 * strike(4.96 + 0.3 * v, 5.1 + 0.3 * v, 5.9, t))
        b = bump(3.0, 3.8, 3.9, 4.8, t) + bump(6.4, 7.1, 7.2, 7.9, t)
        p.scale("throat", 1 + 0.1 * b, 1 + 0.35 * b, 1)
        st.whiskers(p, t / 3, 4 * k, lift=-14 * k)
        p.both("tail_fan", 0, 12 * wave(0.3 * t, 0.1) * k)

    def tag_play(p, t, u):
        """At another's tail: nose down, sneaking, gathers itself, a dash (its act), nips the fan and is away, looking back over its
        shoulder with its mouth open, to see whether that has started something."""
        a = keys(t, (0, 0), (0.5, 1), (1.35, 1.1), (1.55, 0))
        g = strike(1.62, 1.84, 2.3, t, 0.08)
        fl = keys(t, (2.0, 0), (2.4, 1), (4.2, 1), (5.0, 0))
        p.rot("neck_1", 14 * a - 6 * g).rot("neck_2", 4 * a).rot("head", -12 * a + 10 * g, 0, 0)
        p.pos("neck_1", 0, 0, 2.4 * a - 3 * g)
        along(p, N, lambda i: math.sin(min(math.pi, 0.5 * i)) * 7 * a * (1 if i % 2 else -0.3))
        p.rot("jaw", 34 * bump(1.5, 1.72, 1.78, 1.86, t) + 16 * fl)
        lk = bump(2.4, 2.8, 3.8, 4.4, t)
        p.rot("neck_1", -6 * lk, -20 * lk).rot("neck_2", -2 * lk, -26 * lk).rot("head", 4 * lk, -30 * lk, -14 * lk)
        st.frills(p, -20 * a + 34 * fl)
        st.crests(p, -8 * a + 30 * fl)
        st.tuck(p, 0.7 * a, 0, 0)
        for kind, sx, ph in LEGS:
            p.side(kind, sx, x=22 * fl + 26 * fl * wave(2.6 * t, ph), z=-14 * fl)
        p.rot("tail_tip", 0, 16 * a * math.sin(TAU * 2.6 * t))
        p.both("tail_fan", 0, 10 * a + 22 * fl)
        st.whiskers(p, t * 2, 6, back=20 * a + 20 * fl)

    def nipped_play(p, t, u):
        """Whoever was nipped: hanging there, minding its own business; the fan claps shut, the jolt runs up it to the head from behind; it
        looks round; and is after them."""
        n = lambda v: strike(1.8 + 0.4 * (1 - v), 1.92 + 0.4 * (1 - v), 2.7, t)
        q = keys(t, (0.2, 0), (0.8, 1), (1.7, 1), (1.9, 0))
        st.lids(p, 0.6 * q)
        p.rot("tail_tip", -40 * n(1), 26 * n(1))
        p.both("tail_fan", 0, -30 * bump(1.8, 1.86, 1.95, 2.2, t) + 34 * bump(2.0, 2.2, 3.2, 4.0, t))
        for i in range(1, N + 1):
            p.rot(link(i), 9 * n(i / N) * (1 if i % 2 else -1)).rot("spine_%d" % i, 34 * n(i / N))
        hd = n(0)
        lk = bump(2.35, 2.6, 2.9, 3.3, t)
        p.rot("neck_1", -22 * hd, 26 * lk).rot("neck_2", -10 * hd, 30 * lk).rot("head", 12 * hd, 30 * lk, 12 * lk)
        h = keys(t, (3.0, 0), (3.4, 1), (4.4, 1), (5.0, 0))
        p.rot("jaw", 14 * hd + 13 * h)
        st.frills(p, 44 * bump(2.2, 2.32, 2.9, 3.4, t) + 18 * h)
        st.crests(p, 34 * bump(2.2, 2.32, 3.0, 3.8, t))
        for kind, sx, ph in LEGS:
            p.side(kind, sx, x=-26 * hd + 24 * h * wave(2.6 * t, ph), z=-20 * hd - 12 * h)
        st.whiskers(p, t * 2, 5, back=26 * h)

    # ---- its small habits
    def paws_lick(p, t, u):
        """An otter washing its face: curls under to its own paws, which are drawn down and out along the whiskers, licked, and once more."""
        k = keys(t, (0, 0), (0.5, 1.05), (0.7, 1), (3.0, 1), (3.7, 0))
        s = keys(t, (0.6, 0), (0.95, 1), (1.3, 0), (1.65, 1), (1.95, 0), (2.1, 0.2), (2.4, 1), (2.75, 0))
        p.rot("neck_1", 58 * k).rot("neck_2", 60 * k).rot("head", 26 * k + 14 * s, 6 * k * math.sin(TAU * 0.6 * t), 9 * k * math.sin(TAU * 0.55 * t))
        for sx in (1, -1):
            p.side("foreleg", sx, x=(-96 + 14 * s) * k, z=(20 - 24 * s) * k).side("foreleg_low", sx, x=(-34 + 14 * s) * k, z=(22 - 16 * s) * k).side("foreleg_foot", sx, x=(40 - 30 * s) * k)
            p.side("hindleg", sx, x=20 * k, z=-10 * k)
        along(p, N, lambda i: (-16 if i < 4 else -4) * k)
        st.whiskers(p, t * 1.4, 6 * k, back=34 * s * k)
        st.lids(p, 0.9 * k * (1 - 0.5 * bump(1.3, 1.45, 1.6, 1.75, t)))
        st.taste(p, t, 1.28, 2.0, reach=2.5)
        st.frills(p, -16 * k + 12 * s)

    def sink_nod(p, t, u):
        """It nods off, and without its paws it sinks, nose first; notices; and paddles up again as if it had meant to go down there."""
        z = keys(t, (0.2, 0), (1.4, 0.6), (1.7, 0.55), (2.7, 1), (3.0, 1), (3.12, 0))
        y = keys(t, (1.0, 0), (3.05, 1), (3.3, 0.9), (4.3, -0.15), (5.0, 0))
        p.pos("root", 0, -11 * y, 0).rot("root", 9 * keys(t, (1.2, 0), (2.9, 1), (3.3, -1.0), (4.2, -0.4), (4.9, 0)))
        p.rot("neck_1", 18 * z).rot("neck_2", 12 * z).rot("head", 14 * z, 0, 10 * z)
        st.lids(p, 1.2 * z)
        st.tuck(p, 0.3 * z)
        w = bump(3.08, 3.25, 4.2, 4.9, t)
        for kind, sx, ph in LEGS:
            p.side(kind, sx, x=34 * w * wave(3 * t, ph), z=-14 * w).side(kind + "_foot", sx, x=26 * w * wave(3 * t, ph + 0.2))
        st.frills(p, -16 * z + 34 * bump(3.05, 3.17, 3.5, 4.2, t))
        g = keys(t, (3.5, 0), (3.8, 1), (4.1, -1), (4.6, 0))
        p.rot("neck_1", -10 * w, 8 * g).rot("head", 4 * w, 18 * g)
        along(p, N, lambda i: 7 * math.sin(math.pi * i / N) * z - 6 * w * math.sin(TAU * (1.5 * t - 0.09 * i)))
        st.crests(p, 24 * bump(3.05, 3.17, 3.5, 4.2, t))

    def side_loll(p, t, u):
        """Rolls over on its side and looks at things that way up; the paws hang; and over it goes on to the other."""
        r = keys(t, (0, 0), (0.25, -0.1), (1.0, 1.05), (1.3, 1), (2.3, 1), (3.3, -1.03), (3.6, -1), (4.3, -1), (5.1, 0.06), (5.4, 0))
        k = bump(0, 0.8, 4.4, 5.3, t)
        p.rot("root", 0, 0, 74 * r)
        p.rot("neck_1", -8 * k, 6 * r).rot("neck_2", 0, 6 * r).rot("head", 6 * k, 4 * r, -20 * r)
        for i in range(1, N + 1):
            p.rot(link(i), 0, 3.6 * keys(t - 0.04 * i, (0.2, 0), (1.1, 1), (2.3, 1), (3.4, -1), (4.3, -1), (5.0, 0)), 5 * (keys(t - 0.045 * i, (0, 0), (0.25, -0.1), (1.0, 1.05), (1.3, 1), (2.3, 1), (3.3, -1.03), (3.6, -1), (4.2, -1), (4.75, 0)) - r))
        for kind, sx, ph in LEGS:
            p.side(kind, sx, x=(10 + 12 * wave(t / 2.2, ph)) * k, z=(10 * sx * r - 8) * k).side(kind + "_foot", sx, x=24 * k)
        st.frills(p, 16 * k)
        st.whiskers(p, t / 2.7, 9 * k)
        st.lids(p, 0.5 * bump(1.3, 1.7, 2.2, 2.5, t) + bump(3.9, 3.97, 4.0, 4.1, t))
        st.taste(p, t, 1.6)

    st.clip("hover", 8.8, hover, loop=True)
    anywhere(st, dict(hoop_play=(6.8, hoop_play), grip_round=(7.0, grip_round), leap_plunge=(5.8, leap_plunge), belly_float=(8.0, belly_float), lip_doze=(8.6, lip_doze),
                      tag_play=(5.2, tag_play), nipped_play=(5.2, nipped_play),
                      paws_lick=(3.8, paws_lick), sink_nod=(5.0, sink_nod), side_loll=(5.5, side_loll)))
    return st


# ---------------------------------------------------------------- the Elder Wyrm
def elder():
    import elder_wyrm_anims as W
    from elder_wyrm_anims import brows, neck
    st, N, FREE, LEGS = W.st, W.N, W.FREE, W.LEGS

    def hover(p, t, u):
        """Moored, 14 s: two breaths, a long one and a short one, that lift it a little each; the legs tread only now and then; the head
        drifts off to one side after something slow, and comes back."""
        b = bump(0.4, 3.0, 3.6, 6.6, t) + 0.6 * bump(7.4, 9.2, 9.6, 12.4, t)
        work = 0.25 + 0.75 * bump(5.6, 6.4, 8.2, 9.4, t)
        st.tuck(p, 0.44 - 0.12 * work, 15 * work, u * 7)
        st.whiskers(p, u, 13, 4)
        st.mane(p, u, 6, 4)
        st.frills(p, 6 * wave(u * 3, 0.2) + 7 * b)
        p.rot("jaw", 3.5 * b).scale("throat", 1, 1 + 0.22 * b, 1)
        p.pos("root", 0, 2.2 * b - 1.0 * bump(4.6, 6.4, 6.8, 8.6, t), 0)
        a = [keys(t - 0.25 * i, (4.0, 0), (6.4, 1), (8.6, 0.85), (11.6, 0)) for i in range(4)]
        neck(p, (-4 - 2.4 * b, -2 - 2 * b, -0.8 * b), (5 * a[0], 7 * a[1], 8 * a[2]), (0, 1.5 * a[1], 2.5 * a[2]))
        p.rot("head", 5 + 3 * b, 9 * a[3], 5 * a[3] + 1.6 * wave(u * 2, 0.15))
        st.crests(p, 6 * b)
        brows(p, 8 * bump(6.4, 6.8, 8.0, 9.0, t), 1)
        brows(p, 4 * wave(u * 2, 0.4), -1)
        st.taste(p, t, 7.2, reach=5)
        st.lids(p, bump(3.6, 3.75, 3.9, 4.1, t) + 0.4 * bump(1.0, 2.0, 3.2, 3.8, t) + bump(10.4, 10.52, 10.6, 10.8, t))
        p.both("tail_fan", 0, 9 * wave(u * 3, 0.4), 8 * wave(u * 3, 0.6))

    def bark_rub(p, t, u):
        """Along a rock, close (its act): lays the antlers to it, tries the place, and then rakes, down, down, down, the whole neck in it and
        the eyes shut; stops, leans there; blows; has one more go."""
        k = keys(t, (0.2, 0), (1.4, 1.03), (1.7, 1), (7.0, 1), (8.0, 0))
        s = keys(t, (1.5, 0), (1.9, -0.4), (2.4, 1), (2.8, -0.9), (3.3, 1.05), (3.7, -0.8), (4.25, 1), (4.7, 0.4), (5.8, 0.35), (6.1, -0.8), (6.6, 1), (7.4, 0))
        m = bump(4.6, 4.9, 5.5, 5.8, t)
        neck(p, (10 * k + 8 * s, 8 * k + 9 * s, 6 * k + 9 * s), (16 * k, 18 * k, 14 * k), (0, 6 * k, 10 * k + 4 * s))
        p.rot("head", 22 * k + 14 * s, -14 * k, 26 * k + 5 * s)
        for i in range(FREE, N + 1):
            p.rot("body_%d" % i, 1.4 * keys(t - 0.05 * i, (1.5, 0), (1.9, -0.4), (2.4, 1), (2.8, -0.9), (3.3, 1.05), (3.7, -0.8), (4.25, 1), (4.7, 0.3), (5.8, 0.3), (6.1, -0.8), (6.6, 1), (7.0, 0)), -1.6 * k * (i < 9))
            p.rot("spine_%d" % i, 14 * k + 12 * max(0, s))
        st.lids(p, 0.95 * bump(1.7, 2.3, 6.8, 7.3, t) - 0.35 * m)
        p.rot("jaw", 7 * k + 5 * max(0, s) + 6 * bump(5.0, 5.15, 5.4, 5.7, t))
        p.scale("throat", 1, 1 + 0.4 * bump(4.5, 4.95, 5.0, 5.2, t), 1)
        st.frills(p, -16 * k + 26 * bump(5.02, 5.15, 5.4, 5.8, t))
        st.mane(p, t * 0.9, 6 * k)
        st.whiskers(p, t * 0.9, 6 * k, back=14 * k)
        brows(p, -8 * k)
        for kind, sx, ph in LEGS:
            if kind == "foreleg":
                p.side(kind, sx, x=(-34 if sx < 0 else 16) * k, z=(-14 if sx < 0 else -4) * k).side(kind + "_low", sx, x=16 * k).side(kind + "_foot", sx, x=(-24 if sx < 0 else 10) * k + 6 * s)

    def plume_gust(p, t, u):
        """Comes up to breathe (its act lifts it): a long quiet rise with everything folded; the head breaks out; the throat empties, all of
        it, straight up; hangs there under its own cloud; draws in, slowly, till every frill stands; and lets itself down backwards."""
        ri = bump(0.2, 1.4, 2.1, 2.6, t)
        out = keys(t, (2.4, 0), (2.62, 1.05), (3.2, 0.9), (3.9, 0))
        inn = keys(t, (4.2, 0), (5.9, 1), (6.4, 1), (8.0, 0))
        st.tuck(p, 0.6 * ri)
        neck(p, (-8 * ri - 14 * out - 7 * inn, -4 * ri - 12 * out - 6 * inn, -8 * out - 3 * inn)).rot("head", 14 * ri - 12 * out + 6 * inn)
        p.rot("jaw", 30 * out + 9 * inn).scale("throat", 1 + 0.2 * ri + 0.2 * inn, 1 + 0.6 * ri - 0.1 * out + 0.75 * inn, 1)
        st.lids(p, 0.9 * bump(1.0, 1.8, 3.0, 3.6, t) + 0.5 * inn)
        st.frills(p, -20 * ri + 30 * out + 34 * inn)
        st.crests(p, 26 * out + 26 * inn)
        st.mane(p, t / 2, 4, lift=16 * ri, out=18 * inn)
        st.whiskers(p, t / 2, 5, back=26 * ri - 14 * inn)
        for i in range(1, N + 1):
            a = 4.4 + 0.06 * i
            p.rot("spine_%d" % i, 30 * bump(a, a + 0.8, 6.6, 7.8, t) + 22 * strike(2.5 + 0.02 * i, 2.7 + 0.02 * i, 3.6, t))
        st.fins(p, -14 * inn)
        p.pos("root", 0, -2 * out + 3 * inn, 1.5 * out)
        p.both("tail_fan", 0, 18 * inn)

    def ring_nod(p, t, u):
        """Round to the right until it meets itself (its act), and that is as good a bed as any: the chin goes down on its own back, the
        eyes shut, it breathes; the tail's end, further on, pats it on the nose; one eye opens, considers that, and shuts."""
        k = keys(t, (0.6, 0), (2.4, 1), (8.4, 1), (9.4, 0))
        for i in range(FREE, N + 1):
            p.rot("body_%d" % i, 0, -2.2 * k)
        d = keys(t, (2.2, 0), (3.4, 1.03), (3.8, 1), (8.0, 1), (9.2, 0))
        neck(p, (8 * d, 14 * d, 12 * d), (14 * k, 16 * k, 14 * k), (0, 3 * d, 7 * d)).rot("head", 4 * d, 6 * k, 10 * d)
        b = bump(3.4, 4.6, 4.8, 6.0, t) + bump(6.2, 7.3, 7.5, 8.6, t)
        p.scale("throat", 1 + 0.1 * b, 1 + 0.35 * b, 1)
        pat = bump(5.6, 5.78, 5.84, 6.1, t) + 0.7 * bump(6.2, 6.36, 6.4, 6.7, t)
        p.rot("tail_tip", 0, 30 * pat).both("tail_fan", 0, 22 * pat + 6 * wave(t / 3.1) * k)
        neck(p, (0, 0, -3 * pat)).rot("head", -5 * pat)
        st.lids(p, bump(3.2, 4.4, 5.75, 5.85, t) + bump(6.9, 7.2, 8.4, 8.8, t))
        eye = bump(5.8, 5.95, 6.8, 7.1, t)
        p.scale("eye_right", 1, 1 - 0.88 * eye, 1)
        brows(p, 26 * eye, 1)
        st.frills(p, -14 * d + 12 * eye)
        st.mane(p, t / 3.1, 4, lift=-6 * d)
        st.whiskers(p, t / 3.1, 5, lift=-10 * d)
        st.scales(p, 1, lambda v: 9 * b)
        st.tuck(p, 0.5 * k)

    def slow_belly(p, t, u):
        """Over on its back, by stages, the way a ship goes over: the neck, the shoulders, and last the tail; lies there with its paws let
        fall open and its throat to the light; breath trickles out of the corner of its mouth; and back, the head first."""
        r = lambda d: 180 * keys(t - d, (0.3, 0), (0.9, -0.03), (3.0, 1.03), (3.5, 1), (6.2, 1), (8.7, -0.02), (9.1, 0))
        p.rot("root", 0, 0, r(0))
        for i in range(FREE, N + 1):
            p.rot("body_%d" % i, 0, 0, max(-17, min(17, (r(0.045 * i) - r(0.045 * (i - 1))) * bump(0, 0.4, 8.6, 9.6, t))))
        k = bump(1.4, 3.0, 6.2, 7.8, t)
        neck(p, (12 * k, 10 * k, 4 * k), (0, 0, 0), (0, 0, 5 * k * wave(t / 4))).rot("head", -4 * k, 9 * k * wave(t / 4.5), 0)
        along(p, N, lambda i: (3.2 if i < 10 else -2.6) * k + 1.0 * k * wave(t / 4, -0.05 * i), FREE)
        for kind, sx, ph in LEGS:
            p.side(kind, sx, x=(-24 if kind == "foreleg" else 12) * k, z=(-38 + 8 * wave(t / 3.4, ph)) * k).side(kind + "_low", sx, x=-16 * k).side(kind + "_foot", sx, x=(32 + 12 * wave(t / 3.4, ph + 0.2)) * k)
        p.rot("jaw", 12 * bump(3.4, 3.9, 5.4, 6.0, t))
        p.scale("throat", 1, 1 + 0.4 * bump(2.8, 3.4, 3.6, 5.4, t), 1)
        st.lids(p, 0.85 * bump(2.4, 3.2, 6.4, 7.4, t))
        st.frills(p, 18 * k)
        st.mane(p, t / 4.8, 6, lift=-20 * k, out=10 * k)
        st.whiskers(p, t / 4.8, 8, lift=-18 * k)
        st.scales(p, 1, lambda v: 12 * bump(3.0 + 1.0 * v, 3.6 + 1.0 * v, 4.6 + v, 5.4 + v, t))
        p.both("tail_fan", 0, 20 * k)

    def feeler_sift(p, t, u):
        """Low along the ground (its act): the whiskers come down and forward and go over it, one side, the other; stops over a place; feels
        that again, close; blows the dust off it; whatever it was, no; and on up."""
        k = keys(t, (0.2, 0), (1.3, 1), (6.6, 1), (7.6, 0))
        c = bump(3.6, 4.1, 5.2, 5.5, t)
        a = keys(t, (1.1, 0), (1.8, 1), (2.7, -1), (3.5, 0.5), (4.0, 0), (6.0, 0))
        neck(p, (22 * k, 18 * k + 5 * c, 4 * k + 5 * c), (6 * a, 7 * a, 8 * a)).rot("head", -26 * k + 6 * c, 9 * a, 12 * a + 14 * bump(5.7, 6.0, 6.4, 6.9, t))
        for sx, s in W.SIDES:
            for stem in ("whisker_", "barbel_"):
                for j in range(3):
                    n = stem + s + ("" if j == 0 else "_%d" % (j + 1))
                    if n in st.rig.bones:
                        q = wave((1.1 + 0.6 * c) * t, 0.18 * j + (0.5 if sx > 0 else 0) + (0.2 if stem == "barbel_" else 0))
                        p.rot(n, (-20 + 5 * j + 12 * q) * k, ((26 - 8 * j) + 9 * q) * k * sx, 0)
        bl = bump(5.2, 5.36, 5.7, 6.1, t)
        neck(p, (-4 * bl, -4 * bl, 0)).rot("jaw", 16 * bl + 4 * k).rot("head", 8 * bl)
        p.scale("throat", 1, 1 + 0.5 * bump(4.4, 5.1, 5.2, 5.4, t), 1)
        st.lids(p, 0.55 * bump(1.2, 1.8, 3.4, 3.8, t) + 0.8 * bl)
        brows(p, 22 * c)
        st.frills(p, 14 * k - 10 * bl)
        st.mane(p, t / 2, 4, lift=-14 * k)
        along(p, N, lambda i: (-3 if i < 8 else 1.2) * k, FREE)
        st.tuck(p, 0.4 * k)
        p.both("tail_fan", 0, 12 * k * wave(t / 2.6))

    def brow_rub(p, t, u):
        """Two of them side by side: lay their necks along each other and lean, brow to brow, antlers knocking; one rubs, and then waits, and
        then the other; a hum goes through the both of them; and they come apart slower than they came together."""
        k = keys(t, (0.2, 0), (1.6, 1.04), (2.0, 1), (6.2, 1), (7.8, 0))
        s = math.sin(TAU * 0.85 * t) * (bump(2.0, 2.4, 3.4, 3.8, t) + 0.8 * bump(4.6, 4.9, 5.6, 6.0, t))
        neck(p, (4 * k + 4 * s, 2 * k + 6 * s, 2 * k + 6 * s), (15 * k, 17 * k, 6 * k), (0, 5 * k, 12 * k + 3 * s)).rot("head", 8 * k + 9 * s, -16 * k, 20 * k + 4 * s)
        for i in range(FREE, 11):
            p.rot("body_%d" % i, 0.8 * s, -2.4 * k)
        hum = bump(3.6, 4.0, 5.8, 6.4, t)
        p.scale("throat", 1 + 0.1 * hum, 1 + 0.4 * hum + 0.04 * hum * math.sin(TAU * 8 * t), 1).rot("jaw", 4 * hum)
        st.lids(p, 0.95 * bump(1.7, 2.4, 6.3, 7.0, t))
        st.frills(p, -10 * k + 16 * hum + 2 * hum * math.sin(TAU * 8 * t))
        st.mane(p, t * 0.85, 5 * k, out=8 * hum)
        st.whiskers(p, t / 2, 6 * k)
        for i in range(1, N + 1):
            a = 3.8 + 0.06 * i
            p.rot("spine_%d" % i, 20 * bump(a, a + 0.5, a + 1.1, a + 1.8, t))
        brows(p, 9 * k)
        p.both("tail_fan", 0, 18 * bump(5.0, 5.5, 6.2, 7.4, t))

    # ---- its small habits
    def sail_ruffle(p, t, u):
        """The scales of its back don't lie right: a wave of them goes up and runs to the tail, and another back up from there, and it
        shrugs its shoulders into them."""
        for i in range(1, N + 1):
            a, c = 0.3 + 0.06 * i, 2.0 + 0.055 * (N - i)
            p.rot("spine_%d" % i, 34 * bump(a, a + 0.28, a + 0.4, a + 0.9, t) + 28 * bump(c, c + 0.25, c + 0.35, c + 0.8, t))
        w = bump(3.0, 3.3, 3.5, 4.1, t)
        q = buzz(t, 3, 3.1, 3.3, 3.7, 4.2)
        neck(p, (-10 * w, -5 * w, 4 * w), (0, 0, 0), (4 * q, 5 * q, 6 * q)).rot("head", 10 * w, 0, 9 * q)
        lk = keys(t, (0.4, 0), (1.3, 1), (1.9, 1), (2.8, 0))
        neck(p, (-3 * lk, -2 * lk, 0), (12 * lk, 15 * lk, 17 * lk)).rot("head", 4 * lk, 14 * lk, 8 * lk)
        for kind, sx, _ in LEGS:
            if kind == "foreleg":
                p.side(kind, sx, x=-20 * w, z=-14 * w + 6 * q)
        st.mane(p, t * 1.5, 7 * w, out=12 * w)
        st.frills(p, 14 * lk + 18 * w)
        st.lids(p, 0.7 * w)
        p.both("tail_fan", 0, 26 * bump(1.6, 1.9, 2.1, 2.7, t))

    def breath_taste(p, t, u):
        """Feeds as it hangs: the jaws come open, very wide and very slowly, and it lets the air run in; shuts them; and presses it out again
        past its whiskers."""
        o = keys(t, (0.2, 0), (1.9, 1), (3.2, 1.03), (3.7, 0))
        s = keys(t, (3.5, 0), (4.1, 1), (4.5, 0.95), (5.6, 0))
        neck(p, (-6 * o + 4 * s, -5 * o + 5 * s, -5 * o + 4 * s)).rot("head", -10 * o + 9 * s)
        p.rot("jaw", 38 * o + 4 * s * (1 + math.sin(TAU * 3 * t))).scale("throat", 1 + 0.25 * o + 0.3 * s, 1 + 0.7 * o + 0.55 * s, 1)
        p.pos("tongue", 0, 0, 1.5 * o)
        st.frills(p, 26 * o + 12 * s)
        st.whiskers(p, t, 4, back=-20 * o + 26 * s)
        st.lids(p, 0.3 * o + 0.95 * bump(3.7, 4.1, 4.9, 5.4, t))
        brows(p, 14 * o)
        st.mane(p, t / 2, 4, lift=12 * o)
        for i in range(FREE, N + 1):
            p.rot("body_%d" % i, -1.2 * bump(1.0 + 0.05 * i, 2.2 + 0.05 * i, 3.0 + 0.05 * i, 4.2 + 0.05 * i, t) * (1 if i < 9 else -0.6))
        for kind, sx, _ in LEGS:
            p.side(kind, sx, x=-14 * o, z=-16 * o)

    def hind_scratch(p, t, u):
        """An itch behind the frill, a long way from any foot: bends to it, and the hind foot comes up by stages, gets there, and goes at it."""
        k = keys(t, (0, 0), (0.7, 0.6), (0.95, 0.55), (1.6, 1), (3.6, 1), (4.7, 0))
        q = math.sin(TAU * 3.6 * t) * bump(1.6, 1.8, 3.3, 3.6, t)
        for i in range(FREE, 11):
            p.rot("body_%d" % i, -0.8 * k, -11 * k)
        neck(p, (8 * k, 6 * k, 4 * k), (22 * k, 24 * k, 20 * k), (0, 4 * k, 8 * k)).rot("head", 14 * k, 16 * k, 24 * k + 4 * q)
        p.side("hindleg", -1, x=-104 * k + 14 * q, z=18 * k).side("hindleg_low", -1, x=18 * k - 18 * q).side("hindleg_foot", -1, x=-28 * k - 16 * q)
        st.lids(p, 0.85 * bump(1.5, 1.9, 3.4, 4.0, t))
        p.rot("jaw", 6 * k + 4 * q)
        p.side("frill", -1, y=18 * k + 8 * q)
        st.mane(p, t * 1.8, 5 * k)
        st.whiskers(p, t * 1.8, 5 * k)

    st.clip("hover", 14.0, hover, loop=True)
    anywhere(st, dict(bark_rub=(8.2, bark_rub), plume_gust=(8.0, plume_gust), ring_nod=(9.6, ring_nod), slow_belly=(9.8, slow_belly), feeler_sift=(7.8, feeler_sift), brow_rub=(8.0, brow_rub),
                      sail_ruffle=(4.4, sail_ruffle), breath_taste=(5.7, breath_taste), hind_scratch=(4.8, hind_scratch)))
    return st


# ---------------------------------------------------------------- a Wyrm's shadow
def shadow():
    """Whole clips, with its glide in them, as great_antics.shadow() has it."""
    import wyrm_shadow as W
    from types import SimpleNamespace

    def over_glide(L, still, mods):
        b = W.fly(L, 20, beats=round(L / 2.4), undulate=3.0, bob=0.55, tail=7)
        out = {}
        for bone in set(b) | set(mods):
            out[bone] = {}
            for ch in set(b.get(bone, {})) | set(mods.get(bone, {})):
                f, g = b.get(bone, {}).get(ch), mods.get(bone, {}).get(ch)
                rest = 1.0 if ch == "scale" else 0.0
                out[bone][ch] = lambda t, f=f, g=g, rest=rest: [
                    (x * (1 - still(t)) if f else rest) + y for x, y in zip(f(t) if f else (0, 0, 0), g(t) if g else (0, 0, 0))]
        return W.clip(L, out, loop=False)

    def rot(m, bone, fn):
        m[bone] = {**m.get(bone, {}), "rotation": fn}

    def skirts(left, right=None, ahead=lambda t, i: 0.0):
        right = right or left
        m = {}
        for i in range(5):
            rot(m, "skirt_left_%d" % (i + 1), lambda t, i=i: [0, -ahead(t, i), -left(t, i)])
            rot(m, "skirt_right_%d" % (i + 1), lambda t, i=i: [0, ahead(t, i), right(t, i)])
        return m

    def leaf_fall():
        """Lets go. It comes down as a dead leaf does, cupped, over to one side, a stall, over to the other (its act is the falling);
        and near the end remembers what it is, and opens."""
        k = lambda t: keys(t, (0.1, 0), (0.6, 1), (5.4, 1), (5.9, 0))
        s = lambda t: keys(t, (0.2, 0), (0.8, 1), (1.2, 0.9), (1.9, -1), (2.3, -0.9), (3.0, 1), (3.4, 0.9), (4.1, -1), (4.5, -0.9), (5.3, 0.3), (5.8, 0))
        c = lambda t, i: k(t) * (26 + 9 * math.sin(TAU * 0.9 * t - 0.8 * i))
        op = lambda t: bump(5.3, 5.55, 5.9, 6.6, t)
        m = skirts(lambda t, i: c(t, i) + 16 * max(0, s(t)) * k(t) - 34 * op(t - 0.04 * i), lambda t, i: c(t, i) + 16 * max(0, -s(t)) * k(t) - 34 * op(t - 0.04 * i))
        m["root"] = {"rotation": lambda t: [-8 * k(t) + 14 * abs(s(t)) * k(t), 14 * s(t), -36 * s(t)], "position": lambda t: [0, 0, 0]}
        rot(m, "head", lambda t: [30 * k(t), 0, 26 * s(t - 0.2)])
        for i in range(1, 5):
            rot(m, "body_%d" % (i + 1), lambda t, i=i: [-6 * k(t), 5 * s(t - 0.08 * i), 0])
        rot(m, "tail_1", lambda t: [-24 * k(t), 18 * s(t - 0.35), 0])
        rot(m, "tail_2", lambda t: [-30 * k(t), 28 * s(t - 0.5), 0])
        return over_glide(6.7, k, m)

    def ground_sprawl():
        """What it is a shadow of is not there, but it knows how it goes: comes down on the ground and lies on it, flat, no thicker than the
        real thing; only the hems lift, one after the other; an edge of it creeps up over what is in the way; and it peels itself off,
        head first."""
        k = lambda t, d=0.0: keys(t - d, (0.7, 0), (1.5, 1.06), (1.8, 1), (6.0, 1), (6.9, 0))
        hem = lambda t, i: 9 * k(t) * max(0, math.sin(TAU * 0.45 * t - 0.9 * i)) + 24 * bump(3.4 + 0.12 * i, 3.9 + 0.12 * i, 4.4 + 0.1 * i, 5.0 + 0.1 * i, t)
        m = skirts(lambda t, i: -8 * k(t) + hem(t, i) + 30 * bump(6.1 + 0.08 * i, 6.5 + 0.08 * i, 6.7 + 0.08 * i, 7.3 + 0.08 * i, t), lambda t, i: -8 * k(t) + hem(t + 0.7, i) * 0.7 + 30 * bump(6.1 + 0.08 * i, 6.5 + 0.08 * i, 6.7 + 0.08 * i, 7.3 + 0.08 * i, t))
        m["root"] = {"rotation": lambda t: [22 * bump(0.2, 0.7, 0.9, 1.5, t) - 24 * bump(6.0, 6.5, 6.8, 7.5, t), 0, 0], "position": lambda t: [0, 0, 0],
                     "scale": lambda t: [0.10 * k(t), -0.62 * k(t), 0.06 * k(t)]}
        rot(m, "head", lambda t: [8 * k(t) - 26 * bump(5.9, 6.3, 6.6, 7.2, t), 20 * keys(t, (2.2, 0), (2.9, 1), (3.6, 0.9), (4.6, -0.8), (5.4, -0.7), (6.0, 0)), 0])
        rot(m, "tail_1", lambda t: [6 * k(t), 16 * k(t) * math.sin(TAU * 0.3 * t), 0])
        rot(m, "tail_2", lambda t: [6 * k(t), 26 * k(t) * math.sin(TAU * 0.3 * t - 0.9), 0])
        return over_glide(7.6, lambda t: max(0, min(1, k(t))), m)

    def rag_spin():
        """Catches sight of its own tail going by and is after it, round and round (its act turns it), tighter, wound up in itself like a wet
        cloth; and comes undone, and floats there with everything going round once more without it."""
        k = lambda t, d=0.0: keys(t - d, (0.3, 0), (1.6, 1), (3.4, 1.1), (3.8, 0))
        o = lambda t, i=0: bump(3.5 + 0.06 * i, 3.9 + 0.06 * i, 4.4 + 0.06 * i, 5.2 + 0.06 * i, t)
        m = skirts(lambda t, i: 46 * k(t, 0.03 * i) - 26 * o(t, i), lambda t, i: -26 * k(t, 0.03 * i) - 26 * o(t, i), lambda t, i: -12 * k(t))
        m["root"] = {"rotation": lambda t: [-6 * k(t), 0, -26 * k(t)], "position": lambda t: [0, 3 * o(t), 0]}
        rot(m, "head", lambda t: [4 * k(t), 40 * k(t) - 14 * o(t), 14 * k(t) + 22 * bump(4.2, 4.5, 4.8, 5.3, t)])
        rot(m, "jaw", lambda t: [18 * bump(1.0, 1.4, 3.2, 3.4, t) * (0.6 + 0.4 * math.sin(TAU * 2.6 * t)), 0, 0])
        for i in range(1, 5):
            rot(m, "body_%d" % (i + 1), lambda t, i=i: [0, -15 * k(t, 0.05 * i) + 8 * o(t, i), 0])
        rot(m, "tail_1", lambda t: [8 * k(t), -30 * k(t, 0.25) + 34 * o(t, 3), 0])
        rot(m, "tail_2", lambda t: [10 * k(t), -38 * k(t, 0.35) + 48 * o(t, 5), 0])
        return over_glide(5.6, lambda t: max(0, min(1, max(k(t), o(t)))), m)

    def lamp_wonder():
        """A light. It goes round it (its act), the side toward it held up like a hand before the eyes, thin at the edge; a look at it under the
        hem; closer; and a shudder, and off."""
        k = lambda t: keys(t, (0.2, 0), (1.0, 1), (6.2, 1), (6.9, 0))
        pk = lambda t: bump(2.4, 2.8, 3.6, 4.0, t) + bump(4.6, 4.9, 5.7, 6.0, t)
        q = lambda t, i: 24 * bump(6.0 + 0.07 * i, 6.15 + 0.07 * i, 6.5 + 0.07 * i, 7.0 + 0.07 * i, t) * math.sin(TAU * 5 * t - 0.6 * i)
        m = skirts(lambda t, i: 6 * k(t) + q(t, i), lambda t, i: 52 * k(t) - 30 * pk(t) + 5 * k(t) * math.sin(TAU * 0.8 * t - 0.8 * i) + q(t, i))
        m["root"] = {"rotation": lambda t: [0, 0, 10 * k(t)], "position": lambda t: [0, 0, 0]}
        rot(m, "head", lambda t: [6 * pk(t), 34 * k(t) + 14 * pk(t), 16 * pk(t)])
        rot(m, "tail_1", lambda t: [0, -12 * k(t), 0])
        rot(m, "tail_2", lambda t: [0, -16 * k(t) + 14 * math.sin(TAU * 0.6 * t) * k(t), 0])
        return over_glide(7.2, lambda t: 0.75 * max(0, min(1, k(t))), m)

    def pair_sail(up):
        """Two of them (its act brings them together): the one above lies flat, the one below goes over on its back and lies to it, hem to hem,
        and they go on so, one shadow; until a shiver goes through the both of them and they peel apart."""
        k = lambda t: keys(t, (0.8, 0), (2.0, 1), (5.6, 1), (6.6, 0))
        r = lambda t: 180 * keys(t, (0.8, 0), (2.0, 1), (5.7, 1), (6.9, 2 if up else 0)) if not up else 0.0
        w = lambda t, i: 13 * math.sin(TAU * 0.42 * t - 0.75 * i) * k(t)
        q = lambda t, i: 16 * bump(5.0 + 0.07 * i, 5.2 + 0.07 * i, 5.6 + 0.07 * i, 6.0 + 0.07 * i, t) * math.sin(TAU * 5 * t - 0.6 * i)
        sg = 1 if up else -1
        m = skirts(lambda t, i: sg * (w(t, i) - 4 * k(t)) + q(t, i))
        m["root"] = {"rotation": lambda t: [0, 0, r(t)], "position": lambda t: [0, 4 - 4 * math.cos(math.radians(r(t))), 0]}  # about its own middle
        rot(m, "head", lambda t: [(20 if up else -10) * k(t), 12 * bump(1.6, 2.2, 3.2, 3.8, t), 0])
        for i in range(1, 5):
            rot(m, "body_%d" % (i + 1), lambda t, i=i: [sg * 4 * k(t) * math.sin(TAU * 0.42 * t - 0.6 * i), 0, 0])
        rot(m, "tail_1", lambda t: [sg * 9 * k(t) * math.sin(TAU * 0.42 * t - 3.4), 0, 0])
        rot(m, "tail_2", lambda t: [sg * 13 * k(t) * math.sin(TAU * 0.42 * t - 4.1), 0, 0])
        return over_glide(7.2, lambda t: max(0, min(1, k(t))), m)

    def glide_fold():
        """2.4 s: one side of it folds under, as a blown cloth does; it slips off that way, and throws it open again."""
        k = lambda t, i=0: keys(t - 0.04 * i, (0.1, 0), (0.55, 1), (0.95, 0.95), (1.2, -0.45), (1.6, 0.1), (2.1, 0))
        m = skirts(lambda t, i: -70 * k(t, i), lambda t, i: 14 * k(t, i))
        m["root"] = {"rotation": lambda t: [0, 0, 24 * k(t, 1)], "position": lambda t: [2 * k(t), -2 * max(0, k(t)), 0]}
        rot(m, "head", lambda t: [0, -14 * k(t, 2), -16 * k(t, 2)])
        rot(m, "tail_1", lambda t: [0, 14 * k(t, 4), 0])
        rot(m, "tail_2", lambda t: [0, 24 * k(t, 6), 0])
        return over_glide(2.4, lambda t: 0.5 * max(0, min(1, k(t))), m)

    def glide_wake():
        """4.8 s: nearly goes out: the beat gets smaller and smaller, hems down, head down; and it is there again, all at once."""
        k = lambda t: keys(t, (0.2, 0), (2.4, 1), (2.9, 1), (3.1, 0))
        o = lambda t, i=0: strike(2.9 + 0.05 * i, 3.1 + 0.05 * i, 4.4, t)
        m = skirts(lambda t, i: -30 * k(t) + 34 * o(t, i))
        m["root"] = {"rotation": lambda t: [10 * k(t) - 12 * o(t), 0, 0], "position": lambda t: [0, -3 * k(t) + 2 * o(t), 0]}
        rot(m, "head", lambda t: [34 * k(t) - 18 * o(t), 0, 12 * k(t)])
        rot(m, "tail_1", lambda t: [-16 * k(t) + 14 * o(t, 5), 0, 0])
        rot(m, "tail_2", lambda t: [-22 * k(t) + 24 * o(t, 6), 0, 0])
        return over_glide(4.8, lambda t: 0.85 * max(0, min(1, k(t))), m)

    return SimpleNamespace(clips=dict(leaf_fall=leaf_fall(), ground_sprawl=ground_sprawl(), rag_spin=rag_spin(), lamp_wonder=lamp_wonder(), over_pair_sail=pair_sail(True), under_pair_sail=pair_sail(False),
                                      glide_fold=glide_fold(), glide_wake=glide_wake()))


MODELS = dict(young_dragon=eyas, cluster_dragon=sovereign, wild_dragon=ragwing, sky_dragon=veilwing, wyrm=wyrm, elder_wyrm=elder, wyrm_shadow=shadow)


def main():
    names = sys.argv[1:]
    if len(names) == 1:
        st = MODELS[names[0]]()
        animlib.write(names[0], st.clips)
        return
    for n in names or MODELS:  # each of the other scripts makes the Sovereign's its own as it is loaded: one at a time
        subprocess.run([sys.executable, os.path.abspath(__file__), n], check=True)


if __name__ == "__main__":
    main()
