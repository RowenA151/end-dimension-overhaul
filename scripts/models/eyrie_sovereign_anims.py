#!/usr/bin/env python3
"""The Eyrie Sovereign's clips (model: eyrie_sovereign.py; how they are written: dragon_stage.py; what plays them and blends
them: client/motion). Three kinds:

- held poses and moves: perch_idle, rest_curled, land, takeoff, breath ...
- flight: fly, hover, fly_tired share one wingbeat (0..1 through the clip, the wings topmost at 0); glide, dive. The game
  mixes them by how fast, how steeply and how hard it is flying.
- overlays, added to whatever it is doing: idles (yawn, preen ...), reactions (flinch_left, stagger ...), attacks, and the
  leans the game sets by hand (bank_left, bank_right, climb, sink).

Usage (repo root): python3 scripts/models/eyrie_sovereign.py && python3 scripts/models/eyrie_sovereign_anims.py
"""
import math
import random

import numpy as np

from dragon_stage import Leg, Pose, Stage, aim, bump, clamp, cycle, ease, keys, ring, strike, wave

LEGS = {}
for s in ("left", "right"):
    LEGS["fore_" + s] = Leg("chest", ["foreleg_upper_" + s, "foreleg_lower_" + s, "forefoot_" + s])
    LEGS["hind_" + s] = Leg("hips", ["hindleg_upper_" + s, "hindleg_lower_" + s, "hindleg_hock_" + s, "hindfoot_" + s], 0.8)
NECK = ["neck_%d" % i for i in range(1, 5)]
TAIL = ["tail_%d" % i for i in range(1, 9)]
SPINES = ["spine_n4", "spine_n3", "spine_n2", "spine_n1", "spine_3", "spine_4", "spine_5", "spine_6", "spine_7", "spine_8"] + ["spine_t%d" % i for i in range(1, 9)]
FINGERS = (("wing_tip", 5), ("finger_2", 32), ("finger_3", 59), ("finger_4", 86))
FORE, HIND = ("fore_left", "fore_right"), ("hind_left", "hind_right")
SIDES = ((1, "left"), (-1, "right"))


# ---------------------------------------------------------------- parts of poses
def folded(p, k=1.0, arm=(0.32, -0.36, 0.90), fore=164.0, hand=160.0):
    """Wings folded at its sides, k of the way: upper arm back along the ribs, forearm up beside the shoulder, the fingers
    closed and lying back along the flank, the skin gathered."""
    a = aim(arm, (-0.25, -1.0, -0.35))
    p.both("wing_arm", *(v * k for v in a))
    p.both("wing_fore", 0, fore * k, 0)
    for i, (f, rest) in enumerate(FINGERS):
        p.both(f, (1.2 - i) * 1.5 * k, -(hand - rest - 3 * i) * k, 0)
    p.both("web_arm_tip", 150 * k)
    p.both("web_fore_tip", 160 * k)
    p.scale_both("web_arm", 1, 1, 1 - 0.35 * k)
    p.scale_both("web_fore", 1, 1, 1 - 0.78 * k)
    p.both("thumb", 0, -20 * k, 0)
    return p


def neck(p, *a, y=None, z=None):
    """Pitch of the four neck pieces and the head; y, z the same way."""
    for i, n in enumerate(NECK + ["head"]):
        p.rot(n, a[i] if i < len(a) else 0, y[i] if y and i < len(y) else 0, z[i] if z and i < len(z) else 0)
    return p


def tail(p, fn):
    """fn(i) -> (x, y) for each of the eight links; the mace follows the last."""
    for i, n in enumerate(TAIL):
        x, y = fn(i)
        p.rot(n, x, y)
    x, y = fn(7)
    p.rot("tail_fin", x * 0.7, y * 0.7)
    return p


def spines(p, k, spread=0.0):
    """Its back blades: k 1 on end, 0 as built, -1 flat; `spread` delays them down its length (a ripple's phase)."""
    for i, n in enumerate(SPINES):
        a = k(i) if callable(k) else k
        p.rot(n, (26 if a > 0 else 22) * a)
    return p


def frills(p, k):
    """Cheek frills: 1 flared wide, -1 laid along the neck."""
    p.both("frill", 0, 34 * k if k > 0 else 12 * k, 10 * -max(0, k))
    return p


def face(p, jaw=0.0, snarl=0.0, brow=0.0, squint=0.0):
    """jaw degrees; snarl lifts the lips 0..1; brow -1 frowning, 1 raised; squint closes the eyes 0..1."""
    p.rot("jaw", jaw)
    p.both("lip", -7 * snarl, 0, 0)
    for s in ("left", "right"):
        p.pos("lip_" + s, 0, 1.5 * snarl, 0)
        p.pos("brow_" + s, 0, 0.8 * brow, 0)
        p.scale("eye_" + s, 1, 1 - 0.9 * squint, 1)
    p.both("brow", -9 * brow if brow > 0 else -14 * brow, 0, 0)
    return p


def plates(p, k):
    """The bone shingles over its heart, open 0..1."""
    p.both("heart_plate", 0, 62 * k, 0)
    p.scale("heart", 1 + 0.12 * k, 1 + 0.12 * k, 1)
    return p


def breathe(p, k, deep=1.0):
    """One breath, k 0 (out) .. 1 (in): the ribs ride out, the chest fills, the throat follows."""
    p.scale("chest", 1 + 0.018 * k * deep, 1 + 0.014 * k * deep, 1)
    p.both("rib", 0, 0, -5.5 * k * deep)
    p.both("pauldron", 0, 0, -3 * k * deep)
    p.scale("throat", 1 + 0.10 * k * deep, 1 + 0.12 * k * deep, 1)
    return p


def grip(p, foot, k, claws=0.0):
    """Toes of one foot ("fore_left"): 1 clenched, -1 lifted and spread; claws dig in further."""
    where, side = foot.split("_")
    sx = 1 if side == "left" else -1
    for i in range(1, 4):
        n = "toe_%s_%s_%d" % (where, side, i)
        p.rot(n, 24 * k, (i - 2) * (5 * k if k > 0 else 9 * k) * sx)
        p.rot(n + "_claw", 26 * max(k, claws))
    return p


def tucked(p, k=1.0):
    """Legs held in flight: forelegs folded under the chest, hind legs trailing."""
    p.both("foreleg_upper", 46 * k, 0, 0)
    p.both("foreleg_lower", -112 * k)
    p.both("forefoot", 82 * k)
    p.both("hindleg_upper", 58 * k)
    p.both("hindleg_lower", -16 * k)
    p.both("hindleg_hock", 12 * k)
    p.both("hindfoot", 48 * k)
    for f in FORE + HIND:
        grip(p, f, 0.7 * k)
    return p


# ---------------------------------------------------------------- standing
def stand():
    p = Pose()
    folded(p)
    neck(p, -25, -14, 6, 19, 17)
    tail(p, lambda i: ((-10, -7, -4, 0, 4, 6, 6, 5)[i], 0))
    spines(p, -0.6)
    frills(p, -0.8)
    p.pos("root", 0, -2.5, 0)  # knees a little bent, so it has room to rise
    for leg in LEGS:
        p.plant(leg)
    return p


STAND = stand()


def shift(p, x=0.0, y=0.0, z=0.0, pitch=0.0, yaw=0.0, roll=0.0):
    """Moves its trunk over its planted feet (x to its left, y up, z back)."""
    p.pos("root", x, y, z)
    p.rot("body", pitch, yaw, roll)
    return p


def idle(p, t, u):
    """Standing: weight rolling from one side to the other, two slow breaths, the neck answering, the tail wandering."""
    b = 0.5 - 0.5 * math.cos(2 * math.pi * (2 * u))
    w = wave(u)
    shift(p, 1.7 * w, -1.1 * abs(w) + 0.7 * b, 0.5 * wave(u, 0.2), 0.5 * wave(2 * u, 0.1), 1.1 * wave(u, 0.15), 1.6 * w)
    p.rot("hips", 0, -1.6 * wave(u, 0.1), 1.2 * w)
    p.rot("chest", -0.6 * b, 0, -0.8 * w)
    breathe(p, b)
    neck(p, *(1.5 * wave(2 * u, 0.12 + 0.05 * i) for i in range(5)),
         y=[2.2 * wave(u, 0.18 + 0.06 * i) for i in range(5)], z=[-0.5 * w] * 5)
    tail(p, lambda i: (1.1 * wave(2 * u, 0.1 + 0.06 * i), (2.0 + 0.55 * i) * wave(u, 0.1 + 0.07 * i)))
    spines(p, lambda i: 0.13 * wave(2 * u, 0.02 * i))
    p.both("wing_arm", 0, 0, -1.6 * b)
    p.both("wing_fore", 0, -2.2 * b, 0)
    p.both("wing_tip", 0, 1.6 * wave(2 * u, 0.15), 0)
    p.both("thumb", 5 * wave(3 * u), 0, 0)
    frills(p, 0.12 * wave(2 * u, 0.3))
    p.rot("tongue", 2 * wave(2 * u, 0.4))
    for f, a in zip(LEGS, (0.0, 0.5, 0.3, 0.8)):  # the claws take the weight as it comes over them
        grip(p, f, 0.10 + 0.14 * wave(u, a))


# ---------------------------------------------------------------- resting
def lying():
    p = Pose()
    folded(p, 0.97, arm=(0.42, -0.46, 0.86), fore=162, hand=158)
    p.pos("root", 0, -27.5, 1)
    p.rot("body", 0, -6, 4)
    p.rot("chest", 0, -8, 0)
    p.rot("hips", 0, 7, 3)
    neck(p, 26, 14, 2, -12, -14, y=[-24, -33, -34, -30, -14], z=[4, 5, 3, 0, 6])
    tail(p, lambda i: ((2, -8, -7, -4, 1, 3, 4, 4)[i], (17, 23, 26, 27, 27, 27, 28, 28)[i]))
    spines(p, -1)
    frills(p, -1)
    p.plant("fore_left", 3, 0, -7, 0, -4).plant("fore_right", 4, 0, -11, 0, 2)
    p.plant("hind_left", 7, 0, -9, 0, -10).plant("hind_right", 7, 0, -8, 0, -8)
    return p


LYING = lying()


def asleep(p, t, u):
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 2 * u)  # two long breaths in ten seconds
    p.pos("root", 0, 1.0 * b, 0)
    breathe(p, b, 2.0)
    p.rot("body", 0, 0, 0.8 * b)
    p.rot("chest", -1.6 * b)
    neck(p, 0.8 * b, 0.6 * b, 0, -0.6 * b, -1.0 * b)
    p.both("wing_arm", 0, 0, -3.4 * b)
    p.both("wing_fore", 0, -3 * b, 0)
    face(p, 1.8 * bump(0.5, 1.2, 1.4, 2.6, t % 5), squint=1)
    tw = bump(6.4, 6.5, 6.6, 6.9, t) + 0.6 * bump(6.9, 7.0, 7.05, 7.3, t)  # a twitch of the tail and claws, dreaming
    tail(p, lambda i: (0, (0, 0, 0, 1, 2, 4, 7, 10)[i] * tw + 0.5 * wave(u, 0.05 * i)))
    grip(p, "fore_left", 0.2 + 0.7 * tw)
    frills(p, 0.35 * bump(6.4, 6.6, 6.7, 7.4, t))


def watching():
    """Curled still, but its head is up."""
    p = Pose(LYING)
    for n in NECK + ["head"]:
        p.r[n] = [0, 0, 0]
    neck(p, -34, -26, 8, 26, 24, y=[-12, -12, -8, -4, 4])
    frills(p, 0.4)
    spines(p, 0.5)
    return p


WATCH = watching()


def lie_down(p, t, u):
    """4.2 s: treads round once, folds its forelegs, then its hind legs, curls its neck and tail in."""
    q = Pose(STAND)
    idle(q, t, 0)
    a, b, c = ease(0.7, 2.0, t), ease(1.3, 2.7, t), ease(1.6, 3.9, t)
    m = q.mixed(LYING, 0)
    for src, d in ((q.r, m.r), (q.p, m.p), (q.s, m.s)):
        d.clear()
        other = LYING.r if src is q.r else LYING.p if src is q.p else LYING.s
        one = 1.0 if src is q.s else 0.0
        for n in set(src) | set(other):
            i = TAIL.index(n) if n in TAIL else -1
            k = b if n in ("root",) else ease(1.2 + 0.1 * i, 3.1 + 0.12 * i, t) if i >= 0 else c if n in NECK or n in ("head", "tail_fin") else a if n in ("chest",) else b
            d[n] = [x + (y - x) * k for x, y in zip(src.get(n, [one] * 3), other.get(n, [one] * 3))]
    p.r, p.p, p.s = m.r, m.p, m.s
    p.rot("body", 7 * bump(0.6, 1.3, 1.6, 2.6, t))  # front end first
    neck(p, *(v * bump(0.1, 0.7, 1.4, 2.4, t) for v in (14, 12, 8, 4, 10)))  # it looks at the ground it will lie on
    for leg, (t0, t1) in (("fore_left", (0.35, 0.95)), ("fore_right", (0.8, 1.35)), ("hind_left", (1.5, 2.1)), ("hind_right", (1.95, 2.5))):
        k = ease(t0, t1, t)
        f = [x + (y - x) * k for x, y in zip(STAND.feet[leg], LYING.feet[leg])]
        f[1] += 5 * math.sin(math.pi * clamp((t - t0) / (t1 - t0)))
        f[3] += 16 * math.sin(math.pi * clamp((t - t0) / (t1 - t0)))
        p.feet[leg] = f
    p.pos("root", 0, -1.6 * ring(2.7, 1.1, 3, t), 0)
    breathe(p, bump(2.7, 3.1, 3.2, 4.2, t), 2)
    face(p, 5 * bump(2.8, 3.1, 3.4, 4.0, t), squint=ease(3.0, 4.0, t))


def wake_up(p, t, u):
    """3.4 s: an eye, then the head, a long stretch over its forelegs, and up."""
    q = Pose(LYING)
    d = Pose()
    for src, od, one in ((q.r, STAND.r, 0.0), (q.p, STAND.p, 0.0), (q.s, STAND.s, 1.0)):
        out = {}
        for n in set(src) | set(od):
            i = TAIL.index(n) if n in TAIL else -1
            j = (NECK + ["head"]).index(n) if n in NECK or n == "head" else -1
            k = ease(0.35 + 0.05 * (4 - j), 1.35 + 0.05 * (4 - j), t) if j >= 0 else ease(0.9 + 0.1 * i, 2.4 + 0.1 * i, t) if i >= 0 else ease(1.1, 2.3, t)
            out[n] = [x + (y - x) * k for x, y in zip(src.get(n, [one] * 3), od.get(n, [one] * 3))]
        if od is STAND.r:
            p.r = out
        elif od is STAND.p:
            p.p = out
        else:
            p.s = out
    st = bump(1.2, 1.8, 2.1, 3.0, t)  # the stretch: chest low, rump high
    p.rot("body", 11 * st)
    p.pos("root", 0, -4 * st, 5 * st)
    neck(p, *(v * st for v in (12, 4, -12, -18, -10)))
    for leg, (t0, t1) in (("hind_left", (1.1, 1.6)), ("hind_right", (1.35, 1.85)), ("fore_left", (2.1, 2.6)), ("fore_right", (2.35, 2.9))):
        k = ease(t0, t1, t)
        f = [x + (y - x) * k for x, y in zip(LYING.feet[leg], STAND.feet[leg])]
        f[1] += 5 * math.sin(math.pi * clamp((t - t0) / (t1 - t0)))
        p.feet[leg] = f
    p.both("wing_arm", 0, 0, -22 * bump(1.5, 2.1, 2.3, 3.1, t))
    p.both("wing_fore", 0, -50 * bump(1.6, 2.1, 2.3, 3.1, t))
    face(p, 16 * bump(1.3, 1.8, 2.0, 2.7, t), squint=1 - ease(0.15, 0.4, t), brow=0.5 * bump(0.3, 0.6, 2, 3, t))
    frills(p, 1.0 * bump(0.9, 1.3, 1.5, 2.4, t))
    spines(p, lambda i: 1.1 * bump(1.3 + 0.04 * i, 1.6 + 0.04 * i, 1.8 + 0.04 * i, 2.4 + 0.04 * i, t))
    breathe(p, bump(1.0, 1.8, 2.0, 3.0, t), 2)


def rest_watch(p, t, u):
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 2 * u)
    p.pos("root", 0, 0.8 * b, 0)
    breathe(p, b, 1.4)
    p.both("wing_arm", 0, 0, -2 * b)
    neck(p, *(1.2 * wave(2 * u, 0.1 + 0.05 * i) for i in range(5)), y=[1.6 * wave(u, 0.06 * i) for i in range(5)])
    tail(p, lambda i: (0, (0, 0, 0.5, 1, 2, 4, 6, 9)[i] * wave(2 * u, 0.06 * i) * (0.6 + 0.4 * wave(u))))
    face(p, 1.5 * b)


# ---------------------------------------------------------------- on its guard
def alert(p, t, u):
    """Tall and still: neck up, frills half open, the tail tip the only thing that moves."""
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 2 * u)
    shift(p, 0.6 * wave(u), 2.0 + 0.5 * b, -2, -4)
    neck(p, -8, -7, -1, 9, 9)
    neck(p, *(0.7 * wave(2 * u, 0.1 * i) for i in range(5)), y=[1.2 * wave(u, 0.05 * i) for i in range(5)])
    breathe(p, b, 0.8)
    frills(p, 1.1 + 0.08 * wave(3 * u))
    spines(p, lambda i: 0.9 + 0.12 * wave(2 * u, 0.03 * i))
    tail(p, lambda i: (1.0 + 0.8 * i * 0.4, (0, 0, 0, 1, 2, 4, 7, 11)[i] * wave(2 * u, 0.05 * i)))
    face(p, 0, 0.25, 0.7)
    for f in LEGS:
        grip(p, f, 0.35)


def warn(p, t, u):
    """Wings half up, neck low and drawn back, lips off its teeth, tail lashing."""
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 3 * u)
    shift(p, 1.2 * wave(u), -5 + 0.8 * b, 5, 5, 1.5 * wave(u, 0.1), 1.0 * wave(u))
    neck(p, 14, 26, 12, -24, -30)
    neck(p, *(1.6 * wave(3 * u, 0.06 * i) for i in range(5)), y=[4 * wave(u, 0.12 + 0.05 * i) for i in range(4)] + [-9 * wave(u, 0.2)])
    folded(p, -0.66)
    p.both("wing_arm", 0, 0, -40 - 4 * b)
    p.both("wing_fore", 0, -5 * wave(3 * u, 0.2), 6)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, 4 * wave(3 * u, 0.25), -8 + 3 * i)
    breathe(p, b, 1.6)
    frills(p, 1.75 + 0.2 * wave(6 * u))
    spines(p, lambda i: 1.7 + 0.22 * wave(6 * u, 0.04 * i))
    tail(p, lambda i: (4.0, (3 + 1.9 * i) * wave(2 * u, 0.085 * i)))
    face(p, 9 + 3 * b, 1, -1)
    for f in LEGS:
        grip(p, f, 0.8, 1)
    p.plant("fore_left", 4, 0, -4).plant("fore_right", 4, 0, 1).plant("hind_left", 3, 0, 1).plant("hind_right", 3, 0, 4)


# ---------------------------------------------------------------- walking
def walk(p, t, u, stride=26.0, duty=0.64):
    """Four beats: hind left, fore left, hind right, fore right. The shoulders and hips roll over the standing legs."""
    for leg, at in (("hind_left", 0.0), ("fore_left", 0.22), ("hind_right", 0.5), ("fore_right", 0.72)):
        c = (u - at) % 1.0
        if c < duty:
            z, y, pitch = stride * (c / duty - 0.5), 0.0, 12 * ease(0.8 * duty, duty, c)
        else:
            k = (c - duty) / (1 - duty)
            z, y, pitch = stride * (0.5 - ease(0, 1, k)), 9 * math.sin(math.pi * k ** 0.85), keys(k, (0, 12), (0.35, 34), (0.85, -10), (1, 0))
            grip(p, leg, 0.9 * math.sin(math.pi * k) - 0.7 * ease(0.6, 0.95, k))
        p.plant(leg, -1.5, y, z, pitch)
    shift(p, 2.6 * wave(u, 0.10), -2.6 + 1.3 * wave(2 * u, 0.02), 0, 1.0 * wave(2 * u, 0.15), 2.6 * wave(u, 0.3), 2.4 * wave(u, 0.10))
    p.rot("chest", 0.8 * wave(2 * u, 0.4), -3.4 * wave(u, 0.36), -3.4 * wave(u, 0.32))
    p.rot("hips", 0, 4.0 * wave(u, 0.12), 3.6 * wave(u, 0.10))
    neck(p, 9, 6, 0, -6, -6)
    neck(p, *(2.0 * wave(2 * u, 0.2 + 0.05 * i) for i in range(4)), -4.5 * wave(2 * u, 0.34), y=[1.6 * wave(u, 0.3 + 0.05 * i) for i in range(5)], z=[1.2 * wave(u, 0.3)] * 3)
    tail(p, lambda i: (1.4 * wave(2 * u, 0.1 + 0.07 * i), (3 + 0.6 * i) * wave(u, 0.2 + 0.08 * i)))
    p.both("wing_arm", 0, 0, -2 + 1.6 * wave(2 * u, 0.2))
    p.both("wing_fore", 0, 2.4 * wave(2 * u, 0.25), 0)
    for sx, s in SIDES:
        p.rot("pauldron_" + s, 5 * wave(u, 0.3 if sx > 0 else 0.8))


# ---------------------------------------------------------------- flight
LIFT = 29.0  # how far the clips raise the body off its standing height (ClusterDragon.DROP lowers the model again)


def air():
    p = Pose()
    p.pos("root", 0, LIFT, 0)
    tucked(p)
    neck(p, 17, 9, -2, -8, -9)
    tail(p, lambda i: (-1.0 + 0.4 * i, 0))
    spines(p, -0.9)
    frills(p, -1)
    return p


AIR = air()


def beat(p, u, amp=1.0, fold=1.0, twist=1.0):
    """A wingbeat: the arm leads, the forearm follows, the fingers last. Down with everything spread and the skin full,
    up with the elbow leading, the forearm drooping and the hand half closed."""
    arm = cycle(u, (0.0, -40), (0.20, -12), (0.40, 24), (0.50, 27), (0.72, 2), (0.90, -35))
    fore = cycle(u, (0.02, -4), (0.18, -15), (0.42, -5), (0.56, 14), (0.74, 32), (0.92, 14))
    hand = cycle(u, (0.06, 5), (0.22, -20), (0.45, -12), (0.62, 12), (0.80, 30), (0.95, 20))
    close = cycle(u, (0.0, 0.25), (0.14, -0.1), (0.40, 0), (0.55, 0.4), (0.74, 1), (0.90, 0.75))
    p.both("wing_arm", twist * cycle(u, (0.05, -2), (0.25, 12), (0.45, 4), (0.70, -15), (0.9, -10)), 10 * fold * close * 0.4 + 4 * wave(u, 0.35) * amp, arm * amp)
    p.both("wing_fore", twist * cycle(u, (0.1, 0), (0.3, 7), (0.5, 0), (0.75, -9)), 26 * fold * close, fore * amp)
    for i, (f, _) in enumerate(FINGERS):
        lag = cycle(u - 0.025 * i, (0.06, 5), (0.22, -20), (0.45, -12), (0.62, 12), (0.80, 30), (0.95, 20))
        p.both(f, 3 * i * wave(u, 0.3) * amp, -(38 - 5 * i) * fold * close + (4 - 2 * i) * bump(0.05, 0.2, 0.35, 0.5, u % 1), (hand * 0.4 + lag * 0.6) * amp)
    full = cycle(u, (0.05, 0), (0.24, 1), (0.42, 0.55), (0.56, -0.2), (0.75, -0.8), (0.92, -0.45))
    late = cycle(u - 0.06, (0.05, 0), (0.24, 1), (0.42, 0.55), (0.56, -0.2), (0.75, -0.8), (0.92, -0.45))
    p.both("web_arm", 9 * full * amp).both("web_arm_tip", 17 * late * amp)
    p.both("web_fore", 8 * full * amp).both("web_fore_tip", 18 * late * amp)
    p.both("pauldron", 0, 0, 0.22 * arm * amp)
    p.both("rib", 0, 0, -2.5 * full * amp)
    p.both("thumb", 10 * late, 0, 0)


def heave(p, u, k=1.0):
    """What the beat does to the rest: the body thrown up on the downstroke, the neck and tail left behind it."""
    p.pos("root", 0, 5.4 * k * cycle(u, (0.0, -0.75), (0.14, -1), (0.48, 1), (0.72, 0.35)), 1.6 * k * wave(u, 0.55))
    p.rot("body", 2.6 * k * wave(u, 0.02))
    p.rot("chest", -1.6 * k * wave(u, 0.10))
    p.rot("hips", 2.2 * k * wave(u, 0.16))
    neck(p, *(2.3 * k * wave(u, 0.60 + 0.045 * i) for i in range(4)), -5.4 * k * wave(u, 0.66))
    tail(p, lambda i: ((1.6 + 0.42 * i) * k * wave(u, 0.18 + 0.085 * i), 0))
    for w, a in (("foreleg_upper", 3.0), ("foreleg_lower", -4), ("hindleg_upper", 4.5), ("hindleg_lower", 3.0), ("hindfoot", 6)):
        p.both(w, a * k * wave(u, 0.30))
    spines(p, lambda i: 0.14 * k * wave(u, 0.2 + 0.03 * i))
    p.both("frill", 0, 3 * k * wave(u, 0.2), 0)


def fly(p, t, u):
    beat(p, u)
    heave(p, u)
    breathe(p, 0.5 - 0.5 * math.cos(2 * math.pi * u), 1.2)
    face(p, 1.2 + 1.2 * wave(u, 0.2))


def fly_tired(p, t, u):
    """Hurt or spent: shallow, uneven beats, the head low, legs hanging out of their tuck."""
    beat(p, u, 0.78, 1.25)
    heave(p, u, 1.35)
    p.rot("body", -6, 0, 3 * wave(u, 0.4))
    neck(p, 12, 10, 4, -4, -8, y=[1.5 * wave(u, 0.1 * i) for i in range(5)])
    tail(p, lambda i: (-3.4, 0))
    p.both("foreleg_upper", -22).both("foreleg_lower", 30).both("forefoot", -10)
    p.both("hindleg_upper", -26).both("hindleg_lower", 14)
    p.side("wing_fore", 1, 0, 12, 8)
    breathe(p, 0.5 - 0.5 * math.cos(2 * math.pi * u), 2)
    face(p, 13 + 5 * wave(u, 0.2), 0.2, 0.5, 0.25)


def hover(p, t, u):
    """Hanging in the air: body reared up, wings scooping forward, legs reaching down, the tail as a counterweight."""
    p.rot("body", -30)
    p.pos("root", 0, 3, 0)
    beat(p, u, 1.12, 1.1, 1.3)
    p.both("wing_arm", 16, 12 * wave(u, 0.95), 0)
    heave(p, u, 1.2)
    neck(p, -6, 0, 12, 18, 12)
    tail(p, lambda i: (-(5.5, 5, 4, 2, -1, -4, -6, -7)[i], 0))
    p.both("foreleg_upper", -20).both("foreleg_lower", 38).both("forefoot", -30)
    p.both("hindleg_upper", -32).both("hindleg_lower", 22).both("hindleg_hock", -8).both("hindfoot", -24)
    for f in FORE + HIND:
        grip(p, f, -0.7)
    breathe(p, 0.5 - 0.5 * math.cos(2 * math.pi * u), 1.2)


def glide(p, t, u):
    """Wings out and locked, a little up at the tips; the fingers feel the air, the skin shivers at its edge."""
    p.both("wing_arm", 2, 3, -9 + 1.8 * wave(u))
    p.both("wing_fore", 0, -4, 5 + 1.4 * wave(u, 0.08))
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0.8 * wave(5 * u, 0.1 * i), 5 - 3 * i, -7 + 1.8 * i + 2.4 * wave(2 * u, 0.1 + 0.07 * i))
    for sx, s in SIDES:  # each wing trims on its own
        p.side("wing_tip", sx, 0, 2 * wave(3 * u, 0.3 * sx), 2.2 * wave(2 * u, 0.2 * sx))
        p.side("finger_2", sx, 0, 0, 1.8 * wave(3 * u, 0.35 * sx))
    p.both("web_arm", 5 + 1.0 * wave(7 * u)).both("web_arm_tip", 5 + 3.2 * wave(11 * u))
    p.both("web_fore", 4 + 1.0 * wave(7 * u, 0.2)).both("web_fore_tip", 6 + 3.6 * wave(13 * u, 0.2))
    p.pos("root", 0, 1.3 * wave(u, 0.1), 0)
    p.rot("body", 0.8 * wave(u, 0.3), 0, 1.4 * wave(u))
    neck(p, *(1.2 * wave(u, 0.05 * i) for i in range(5)), y=[1.6 * wave(u, 0.2 + 0.06 * i) for i in range(5)])
    tail(p, lambda i: (0.9 * wave(u, 0.3 + 0.07 * i), (1 + 0.4 * i) * wave(u, 0.1 + 0.09 * i)))
    spines(p, lambda i: 0.1 * wave(9 * u, 0.13 * i))
    breathe(p, 0.5 - 0.5 * math.cos(2 * math.pi * 2 * u))
    face(p, 0.8)


def dive(p, t, u):
    """Falling on something: wings swept into an M, neck a straight line, everything trembling."""
    s = lambda k, a: wave(k * u, a)
    p.both("wing_arm", 6, 16, -14 + 1.1 * s(9, 0))
    p.both("wing_fore", 0, -44 + 0.8 * s(7, 0.2), 8)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, -48 + 13 * i, 5 + 1.6 * s(8, 0.12 * i))
    p.both("web_arm", 3).both("web_arm_tip", 26 + 5 * s(13, 0)).scale_both("web_arm", 1, 1, 0.82)
    p.both("web_fore", 3).both("web_fore_tip", 30 + 6 * s(12, 0.3)).scale_both("web_fore", 1, 1, 0.78)
    neck(p, 6, 0, -6, -11, -5, y=[0.6 * s(6, 0.1 * i) for i in range(5)])
    tail(p, lambda i: (0.6 * s(5, 0.1 * i), 1.6 * s(4, 0.09 * i)))
    p.both("foreleg_upper", 16).both("foreleg_lower", -14).both("hindleg_upper", 14)
    spines(p, lambda i: -0.2 + 0.12 * s(9, 0.11 * i))
    p.pos("root", 0.3 * s(7, 0), 0.5 * s(8, 0), 0)
    face(p, 4, 0.5, -0.9)


# the leans: one still pose each, weighed by the game
def bank(sx):
    def f(p, t, u):
        p.rot("body", 0, -7 * sx, 15 * sx)
        p.side("wing_arm", sx, 0, -6, 15).side("wing_arm", -sx, 0, 6, -13)
        p.side("wing_fore", sx, 0, 22, 9).side("wing_fore", -sx, 0, -5, -6)
        for i, (n, _) in enumerate(FINGERS):
            p.side(n, sx, 0, -20 + 4 * i, 6).side(n, -sx, 0, 6 - 2 * i, -8)
        neck(p, -2, -2, -1, 0, 0, y=[-7 * sx, -8 * sx, -8 * sx, -7 * sx, -8 * sx], z=[-3 * sx, -4 * sx, -4 * sx, -4 * sx, -4 * sx])
        tail(p, lambda i: (0, (1.5 + 0.7 * i) * sx))
        p.side("hindleg_upper", sx, -8, 0, 0)
    return f


def climb(p, t, u):
    p.rot("body", -9)
    neck(p, -2, -3, -3, -3, 0)
    tail(p, lambda i: (-2.6, 0))
    p.both("wing_arm", -5, 0, 0)
    p.both("hindleg_upper", 6)


def sink(p, t, u):
    p.rot("body", 5)
    neck(p, 4, 4, 2, 2, 3)
    tail(p, lambda i: (2.6, 0))
    p.both("wing_arm", 3, 5, -9).both("wing_fore", 0, -10, 0)
    for i, (n, _) in enumerate(FINGERS):
        p.both(n, 0, -9 + 2 * i, -3)


# ---------------------------------------------------------------- coming down and going up
def blend(p, a, b, k):
    """Fills p with a pose k(bone) of the way from a to b."""
    for d, x, y, one in ((p.r, a.r, b.r, 0.0), (p.p, a.p, b.p, 0.0), (p.s, a.s, b.s, 1.0)):
        for n in set(x) | set(y):
            w = k(n)
            d[n] = [i + (j - i) * w for i, j in zip(x.get(n, [one] * 3), y.get(n, [one] * 3))]


WING = ("wing_", "finger", "web_", "thumb")


def land(p, t, u):
    """2.6 s: rears and flares, hind feet reach and take the ground at 0.9 s, forefeet at 1.2; the legs give, the tail slaps
    down, two back-beats, and the wings fold away."""
    a = Pose(AIR)
    hover(a, t, (0.62 + 1.55 * t / 1.5) % 1)
    down = ease(0.0, 0.95, t)
    st = ease(0.55, 1.35, t)

    def k(n):
        if n.startswith(WING):
            return ease(1.35, 2.35, t) if not n.startswith(("wing_tip", "finger")) else ease(1.25, 2.15, t)
        if n in TAIL:
            return ease(0.7 + 0.05 * TAIL.index(n), 1.7 + 0.05 * TAIL.index(n), t)
        if n in NECK or n == "head":
            return ease(0.8, 1.9, t)
        return down if n == "root" else st
    blend(p, a, STAND, k)
    p.rot("body", -8 * bump(0.0, 0.5, 0.7, 1.15, t))
    for sx, s in SIDES:  # feet: out of the air, reaching, then planted
        for leg, hit, reach in (("hind_" + s, 0.90, -12), ("fore_" + s, 1.20 + 0.06 * sx, -15)):
            f = ease(hit - 0.55, hit, t)
            lift = (1 - f) * (40 if leg[0] == "h" else 44)
            p.plant(leg, 2.5 * (1 - ease(1.6, 2.3, t)), lift, reach * (1 - f) * 0.8, 24 * (1 - f) if leg[0] == "h" else 10 * (1 - f))
            grip(p, leg, -0.9 * bump(hit - 0.5, hit - 0.2, hit - 0.02, hit + 0.1, t) + 0.9 * bump(hit, hit + 0.1, 1.7, 2.4, t))
    hit = bump(0.9, 1.22, 1.3, 2.0, t)
    p.pos("root", 0, -9.5 * hit, 2 * hit)
    p.rot("body", 5 * bump(1.05, 1.3, 1.35, 2.0, t))
    neck(p, *(v * bump(1.05, 1.35, 1.4, 2.1, t) for v in (13, 9, 2, -7, -11)))
    tail(p, lambda i: ((-5 + 1.2 * i) * bump(1.0 + 0.03 * i, 1.25 + 0.03 * i, 1.35 + 0.03 * i, 1.9 + 0.03 * i, t), 0))
    spines(p, lambda i: 1.3 * bump(0.95 + 0.02 * i, 1.15 + 0.02 * i, 1.5 + 0.02 * i, 2.1 + 0.02 * i, t))
    frills(p, 1.4 * bump(0.6, 1.0, 1.5, 2.3, t))
    face(p, 14 * bump(1.05, 1.25, 1.4, 2.0, t), 0.6 * bump(0.8, 1.1, 1.6, 2.2, t))
    breathe(p, bump(1.5, 1.9, 2.0, 2.6, t), 2)


def takeoff(p, t, u):
    """2.2 s: crouches with its wings thrown up, springs at 0.62 s on the first great downstroke, legs trailing."""
    b = Pose(AIR)
    ph = (0.0 + (t - 0.55) / 1.45) % 1 if t > 0.55 else 0.0
    (hover if t < 1.2 else hover)(b, t, ph)
    c = Pose(AIR)
    fly(c, t, ph)
    q = b.mixed(c, ease(0.9, 2.1, t))
    up = ease(0.56, 1.15, t)
    open_ = ease(0.05, 0.5, t)
    blend(p, STAND, q, lambda n: open_ if n.startswith(WING) else up if n != "root" else ease(0.58, 1.3, t))
    low = bump(0.02, 0.42, 0.5, 0.68, t)
    p.pos("root", 0, -14 * low, 4 * low)
    p.rot("body", 5 * low - 8 * bump(0.5, 0.75, 0.9, 1.5, t))
    neck(p, *(v * low for v in (14, 10, 0, -12, -12)))
    neck(p, *(v * bump(0.55, 0.75, 0.85, 1.5, t) for v in (-10, -8, -4, 2, 4)))
    tail(p, lambda i: (-6 * bump(0.5 + 0.03 * i, 0.75 + 0.03 * i, 0.85 + 0.03 * i, 1.5 + 0.03 * i, t) + 3 * low, 0))
    if t < 0.74:
        k = ease(0.60, 0.74, t)
        for leg in LEGS:
            p.plant(leg, 0, 13 * k, 6 * k, (34 if leg[0] == "h" else 20) * ease(0.45, 0.72, t))
    spines(p, lambda i: 1.0 * low)
    frills(p, 1.2 * bump(0.1, 0.4, 0.6, 1.2, t))
    face(p, 12 * bump(0.45, 0.6, 0.8, 1.4, t), 0.7 * bump(0.3, 0.6, 0.8, 1.4, t), -0.6 * bump(0.1, 0.4, 0.9, 1.6, t))


# ---------------------------------------------------------------- voice and breath (standing or in the air)
def roar_into(p, t, back, t0=0.0, k=1.0):
    """Drawn back while it fills, then thrown forward; shakes itself through the length of the roar. 1.0 s in, till `back`."""
    fill = bump(t0, t0 + 0.55, t0 + 0.62, t0 + 0.95, t) * k
    out = bump(t0 + 0.62, t0 + 0.92, back - 0.6, back, t) * k
    sh = out * math.sin(2 * math.pi * 11 * t)
    neck(p, *(a * fill for a in (-14, -14, -6, 10, 22)))
    neck(p, *(a * out for a in (14, 4, -10, -18, -16)), y=[(1 + 0.6 * i) * out * wave(t * 0.9, 0.06 * i) for i in range(5)])
    neck(p, *(0.7 * sh * (0.4 + 0.2 * i) for i in range(5)), z=[0.5 * sh] * 5)
    face(p, 38 * out + 3 * sh, out, -out - 0.5 * fill, 0.35 * out)
    p.rot("tongue", -10 * out + 2 * sh).rot("tongue_tip", 14 * out + 4 * sh)
    frills(p, 0.6 * fill + 2.1 * out + 0.15 * sh)
    spines(p, lambda i: 1.7 * bump(t0 + 0.5 + 0.018 * i, t0 + 0.8 + 0.018 * i, back - 0.6, back + 0.018 * i, t) * k + 0.08 * sh)
    breathe(p, fill, 3.2)
    breathe(p, 0.5 * out, -2)
    plates(p, 0.35 * out + 0.03 * sh)
    return fill, out, sh


def roar(p, t, u):
    """2.0 s, standing: weight back, then the forefeet dig in."""
    fill, out, sh = roar_into(p, t, 2.0)
    shift(p, 0, 2 * fill - 6 * out, 6 * fill - 7 * out, -5 * fill + 5 * out)
    p.both("wing_arm", 0, 0, -10 * fill - 26 * out).both("wing_fore", 0, -14 * fill - 44 * out + 1.5 * sh, 0)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, (34 - 5 * i) * out, 0)
    p.scale_both("web_fore", 1, 1, 1 + 1.4 * out).both("web_fore_tip", -60 * out)
    tail(p, lambda i: (3.6 * out, (1 + i) * 1.5 * out * wave(1.2 * t, 0.07 * i)))
    for f in LEGS:
        grip(p, f, 0.9 * out, out)


def perch_roar(p, t, u):
    """3.0 s: the long one, off its perch: rises on its hind legs with its wings thrown wide, and comes down on it."""
    rear = bump(0.15, 0.95, 1.9, 2.35, t)
    fill, out, sh = roar_into(p, t, 2.9, 0.25)
    shift(p, 0, 7 * rear - 7 * bump(2.2, 2.4, 2.45, 3.0, t), 9 * rear, -31 * rear + 5 * bump(2.2, 2.4, 2.45, 3.0, t))
    neck(p, *(v * rear for v in (9, 8, 5, 2, 2)))
    for sx, s in SIDES:
        p.plant("fore_" + s, 5 * rear, 24 * rear + 3 * rear * wave(1.4 * t, 0.25 * sx), -9 * rear, 26 * rear)
        grip(p, "fore_" + s, -0.8 * rear + 0.9 * bump(2.2, 2.35, 2.6, 3.0, t))
        grip(p, "hind_" + s, 0.9 * rear, rear)
    folded(p, -0.86 * bump(0.45, 1.15, 1.9, 2.75, t))
    w = bump(0.45, 1.15, 1.9, 2.75, t)
    p.both("wing_arm", 0, 0, -26 * w + 2.0 * sh).both("wing_fore", 0, 0, 6 * w)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, 0, (-6 + 2 * i) * w + 1.5 * sh)
    tail(p, lambda i: (4.2 * rear, (1 + i) * 1.3 * out * wave(1.0 * t, 0.07 * i)))


def roar_air(p, t, u):
    """2.0 s, over any flight pose: rears back in the air, wings held open."""
    fill, out, sh = roar_into(p, t, 2.0)
    p.rot("body", -12 * fill - 6 * out)
    p.both("foreleg_upper", -14 * out).both("foreleg_lower", 16 * out).both("hindleg_upper", -12 * out)
    tail(p, lambda i: (-2.6 * fill + 2 * out, 0))
    for f in FORE + HIND:
        grip(p, f, -1.2 * out)


def breath_in(p, t, k):
    """Filling before it breathes: neck drawn into an S, chest and throat swelling, the plates parting on the light."""
    neck(p, *(a * k for a in (-15, -15, 3, 22, 26)))
    breathe(p, k, 3.6)
    p.scale("throat", 1 + 0.45 * k, 1 + 0.7 * k, 1 + 0.15 * k)
    plates(p, 0.75 * k)
    frills(p, 0.9 * k)
    spines(p, lambda i: 1.3 * k)
    face(p, 5 * k, 0.6 * k, -0.7 * k)


def breath_out(p, t, k, sweep=0.0):
    sh = k * math.sin(2 * math.pi * 9 * t)
    neck(p, *(a * k for a in (15, 7, -4, -9, -8)), y=[sweep * k * v for v in (3, 4, 5, 6, 6)])
    neck(p, *(0.5 * sh * (0.3 + 0.25 * i) for i in range(5)))
    p.scale("throat", 1 + (0.22 + 0.10 * wave(3 * t)) * k, 1 + (0.32 + 0.16 * wave(3 * t)) * k, 1)
    plates(p, (0.9 + 0.08 * wave(3 * t)) * k)
    frills(p, 1.8 * k + 0.12 * sh)
    spines(p, lambda i: 1.5 * k + 0.12 * k * wave(3 * t, 0.05 * i))
    face(p, 31 * k + 1.6 * sh, 0.9 * k, -0.8 * k, 0.2 * k)
    p.rot("tongue", -8 * k)


def breath(p, t, u):
    """3.6 s, standing: fills to 0.95 s, then pours it out, sweeping its head, and shuts its jaw on the last of it."""
    a, o = bump(0.0, 0.85, 0.92, 1.12, t), bump(0.92, 1.15, 3.0, 3.5, t)
    breath_in(p, t, a)
    breath_out(p, t, o, 1.7 * wave((t - 1.0) / 2.4))
    shift(p, 0, 3 * a - 5 * o, 7 * a - 4 * o, -5 * a + 3 * o)
    p.both("wing_arm", 0, 0, -14 * a - 8 * o).both("wing_fore", 0, -20 * a - 14 * o, 0)
    tail(p, lambda i: (3 * a + 2.4 * o, 1.6 * o * i * 0.5 * wave(0.7 * t, 0.07 * i)))
    for f in LEGS:
        grip(p, f, 0.3 * a + 0.8 * o, o)


def breath_hold(p, t, u):
    """The same, kept up for as long as it lasts (loops)."""
    breath_out(p, t, 1, 1.7 * wave(u))
    shift(p, 0, -5, -4, 3)
    p.both("wing_arm", 0, 0, -8).both("wing_fore", 0, -14, 0)
    tail(p, lambda i: (2.4, 1.6 * i * 0.5 * wave(u, 0.07 * i)))
    for f in LEGS:
        grip(p, f, 0.8, 1)


def breath_air(p, t, u):
    a, o = bump(0.0, 0.85, 0.92, 1.12, t), bump(0.92, 1.15, 3.0, 3.5, t)
    breath_in(p, t, a)
    breath_out(p, t, o, 0.8 * wave((t - 1.0) / 2.4))
    p.rot("body", -9 * a + 5 * o)
    p.both("foreleg_upper", -10 * a - 6 * o)


# ---------------------------------------------------------------- idles, over STAND
def yawn(p, t, u):
    """4.2 s"""
    k, j = bump(0.2, 1.4, 2.5, 3.7, t), bump(0.6, 1.7, 2.4, 3.1, t)
    sh = j * math.sin(2 * math.pi * 7 * t) * bump(1.8, 2.0, 2.3, 2.5, t)
    neck(p, *(v * k for v in (-6, -9, -7, -4, -14)), y=[3 * k * i * 0.4 for i in range(5)], z=[0, 1 * k, 1 * k, 2 * k, 9 * k])
    face(p, 42 * j + 2 * sh, 0.7 * j, 0.6 * j, ease(1.2, 1.8, t) * (1 - ease(2.5, 3.0, t)))
    p.rot("tongue", -16 * j).rot("tongue_tip", 34 * j)
    frills(p, 0.9 * j)
    breathe(p, bump(0.3, 1.8, 2.0, 3.2, t), 2.6)
    shift(p, 0, 1.5 * k, 2 * k, -2 * k)
    p.both("wing_arm", 0, 0, -9 * j).both("wing_fore", 0, -16 * j, 0)
    # and smacks its jaws after
    face(p, 5 * bump(3.3, 3.42, 3.46, 3.6, t) + 4 * bump(3.65, 3.76, 3.8, 3.95, t))
    neck(p, 0, 0, 0, 2 * bump(3.3, 3.5, 3.6, 4.1, t), 4 * bump(3.3, 3.5, 3.6, 4.1, t))


def preen(p, t, u):
    """5.4 s: brings its head round to the left wing, lifts the wing to meet it, and works along the edge."""
    k = bump(0.2, 1.4, 4.0, 5.2, t)
    nib = bump(1.3, 1.6, 3.6, 4.0, t)
    neck(p, *(v * k for v in (-2, 2, 10, 14, 24)), y=[v * k for v in (-26, -34, -36, -34, -22)], z=[v * k for v in (0, 2, 4, 6, 14)])
    neck(p, 0, 0, 2.4 * nib * wave(1.6 * t), 3 * nib * wave(1.6 * t, 0.1), 5 * nib * wave(1.6 * t, 0.2), y=[0, 0, 0, 2 * nib * wave(0.5 * t), 4 * nib * wave(0.5 * t, 0.1)])
    face(p, 7 * k + 5 * nib * wave(3.2 * t), 0.4 * nib, 0.2 * k, 0.5 * nib)
    p.side("wing_arm", 1, -4 * k, 14 * k, -24 * k).side("wing_fore", 1, 0, -34 * k, 0)
    for i, (f, _) in enumerate(FINGERS):
        p.side(f, 1, 0, (20 - 6 * i) * k, (3 + 2 * i) * nib * wave(0.8 * t, 0.1 * i))
    p.scale("web_fore_left", 1, 1, 1 + 0.6 * k)
    shift(p, 1.5 * k, -1 * k, 0, 0, -5 * k, 2 * k)
    tail(p, lambda i: (0, -(1.5 + 0.8 * i) * k))
    r = bump(4.3, 4.5, 4.7, 5.2, t)  # settles the wing with a shake
    p.side("wing_arm", 1, 0, 0, 4 * r * math.sin(2 * math.pi * 6 * t)).side("wing_fore", 1, 0, 6 * r * math.sin(2 * math.pi * 6 * t), 0)


def scratch(p, t, u):
    """3.6 s: sits its weight on three legs and rakes its jaw with the left hind foot."""
    k = bump(0.2, 1.0, 2.6, 3.4, t)
    r = bump(0.95, 1.15, 2.4, 2.65, t)
    s = math.sin(2 * math.pi * 3.2 * t)
    shift(p, -5 * k, -9 * k, 3 * k, -13 * k, 12 * k, -7 * k)
    p.rot("chest", 6 * k, -14 * k, 0)
    p.plant("hind_left", 5 * k, 20 * k + 2.5 * r * s, -44 * k + 4 * r * s, 28 * k + 10 * r * s)
    neck(p, *(v * k for v in (22, 20, 14, 4, -4)), y=[v * k for v in (-16, -26, -26, -20, 0)], z=[v * k for v in (-6, -8, -8, -8, -22)])
    neck(p, 0, 0, 0, 1.2 * r * s, 3 * r * s)
    face(p, 5 * k, 0.4 * r, 0, 0.9 * k)
    grip(p, "hind_left", 0.5 * r)
    tail(p, lambda i: (0, 3.2 * k))
    p.side("wing_arm", 1, 0, 14 * k, -26 * k).side("wing_fore", 1, 0, -24 * k, 0)


def sniff(p, t, u):
    """3.4 s: head down to the stone, three short pulls of air, a snort, and up."""
    k = bump(0.1, 0.9, 2.2, 3.2, t)
    q = sum(bump(a, a + 0.09, a + 0.12, a + 0.26, t) for a in (0.95, 1.3, 1.65))
    neck(p, *(v * k for v in (38, 27, 6, -14, 6)), y=[2 * k * wave(0.45 * t, 0.1 * i) * (1 + i) for i in range(5)])
    neck(p, 0, 0, -1.2 * q, -1.6 * q, -4 * q)
    shift(p, 0, -7 * k, 0, 5 * k)
    p.scale("throat", 1 + 0.12 * q, 1 + 0.2 * q, 1)
    breathe(p, 0.3 * q + bump(0.95, 1.9, 2.0, 2.3, t), 1.5)
    sn = bump(2.12, 2.2, 2.24, 2.5, t)
    neck(p, 0, 0, 2 * sn, 3 * sn, 9 * sn)
    face(p, 8 * sn, 0.5 * sn, 0.4 * k)
    frills(p, 0.7 * q + 0.9 * sn)
    tail(p, lambda i: (1.8 * k, 0))


def shake(p, t, u):
    """1.9 s: a shake that starts at its nose and runs off the end of its tail."""
    def w(at, f=4.6):
        x = t - at
        return bump(0, 0.18, 0.55, 1.0, x) * math.sin(2 * math.pi * f * x)
    neck(p, 5 * bump(0, 0.3, 0.8, 1.4, t), z=[7 * w(0.24), 8 * w(0.18), 9 * w(0.12), 10 * w(0.06), 17 * w(0)])
    p.rot("body", 0, 0, 3.6 * w(0.36))
    p.pos("root", 0, -2 * bump(0.2, 0.5, 0.8, 1.4, t), 0)
    p.rot("hips", 0, 0, 5 * w(0.5))
    for i, n in enumerate(TAIL):
        p.rot(n, 0, 6.5 * w(0.55 + 0.045 * i), 3 * w(0.55 + 0.045 * i))
    p.both("wing_arm", 0, 0, -9 * bump(0.25, 0.5, 0.9, 1.5, t) + 5 * w(0.38, 5.5)).both("wing_fore", 0, -14 * bump(0.25, 0.5, 0.9, 1.5, t) + 9 * w(0.42, 5.5), 0)
    spines(p, lambda i: 1.3 * bump(0.05 + 0.03 * i, 0.2 + 0.03 * i, 0.6 + 0.03 * i, 1.0 + 0.03 * i, t) + 0.3 * w(0.05 + 0.03 * i, 6))
    frills(p, 1.0 * bump(0, 0.2, 0.7, 1.2, t) + 0.5 * w(0, 6))
    face(p, 5 * bump(0, 0.2, 0.6, 1.0, t), squint=bump(0, 0.1, 0.8, 1.0, t))


def wing_stretch(p, t, u):
    """4.6 s: one wing, right out, fingers trembling at the end of it; then the other a little."""
    k = bump(0.2, 1.6, 2.6, 4.0, t)
    lead = bump(0.1, 1.1, 2.4, 3.6, t)
    q = bump(1.4, 1.7, 2.4, 2.7, t) * math.sin(2 * math.pi * 6 * t)
    d = Pose()
    folded(d, -0.94)
    for n, v in d.r.items():
        if n.endswith("_left"):
            p.rot(n, *(x * (lead if n.startswith("wing_arm") else k) for x in v))
    for n, v in d.s.items():
        if n.endswith("_left"):
            p.scale(n, *(1 + (x - 1) * k for x in v))
    p.side("wing_arm", 1, 0, 0, -30 * k + 0.8 * q)
    for i, (f, _) in enumerate(FINGERS):
        p.side(f, 1, 0, (6 - 3 * i) * k, -8 * k + 1.5 * q)
    shift(p, -4.5 * k, -2 * k, 0, 0, 4 * k, -5 * k)
    neck(p, *(v * k for v in (6, 6, 2, -4, -8)), y=[v * k for v in (6, 8, 8, 6, 8)])
    tail(p, lambda i: (0, 2.2 * k))
    face(p, 8 * bump(1.2, 1.7, 2.3, 2.8, t), squint=0.7 * bump(1.2, 1.7, 2.3, 2.8, t))
    p.side("wing_arm", -1, 0, 0, -10 * bump(2.6, 3.2, 3.4, 4.3, t)).side("wing_fore", -1, 0, -18 * bump(2.6, 3.2, 3.4, 4.3, t), 0)
    p.plant("hind_right", 0, 3 * bump(0.4, 0.7, 0.8, 1.1, t), 0, 10 * bump(0.4, 0.7, 0.8, 1.1, t))


def tail_sweep(p, t, u):
    """4.0 s: looks back along itself, lifts the mace and lays it down on the other side."""
    k = bump(0.2, 1.0, 2.8, 3.8, t)
    a = keys(t, (0, 0), (0.9, -1), (2.2, 1), (3.0, 0.8), (4.0, 0))
    lift = bump(0.9, 1.5, 1.7, 2.3, t)
    tail(p, lambda i: (2.4 * lift - 1.6 * ring(2.3, 2, 4, t), (4 + 0.9 * i) * keys(t - 0.05 * i, (0, 0), (0.9, -1), (2.2, 1), (3.0, 0.8), (4.0, 0))))
    neck(p, *(v * k for v in (-3, -2, 0, 4, 6)), y=[v * k for v in (11, 15, 17, 17, 14)])
    shift(p, -2 * a, 0, 0, 0, 3 * a, 1.5 * a)
    p.rot("hips", 0, 5 * a, 2 * a)
    face(p, 0, brow=0.4 * k)


def look_about(p, t, u):
    """5.0 s: long slow look to one side, then the other, the blades lifting a little as it finds something."""
    a = keys(t, (0, 0), (1.0, 1), (1.9, 0.92), (3.0, -1), (4.0, -0.95), (5.0, 0))
    n = bump(1.1, 1.3, 1.8, 2.3, t)
    neck(p, *(v * abs(a) for v in (-5, -4, 0, 4, 5)), y=[v * keys(t - 0.05 * i, (0, 0), (1.0, 1), (1.9, 0.92), (3.0, -1), (4.0, -0.95), (5.0, 0)) for i, v in enumerate((9, 11, 12, 13, 15))], z=[0, 0, 0, 0, -8 * n])
    p.rot("chest", 0, 3 * a, 0)
    shift(p, -1.4 * a, 0, 0, 0, 2 * a, 0)
    frills(p, 1.1 * n + 0.6 * bump(3.2, 3.4, 3.7, 4.2, t))
    spines(p, lambda i: 0.6 * n)
    face(p, 1.5 * n, 0, 0.6 * n)
    tail(p, lambda i: (0, 1.4 * a))


def shift_feet(p, t, u):
    """2.4 s: a forefoot lifted, claws opened and shut, and set down where it likes it better."""
    k = bump(0.1, 0.6, 1.3, 1.9, t)
    shift(p, -4 * k, -1.5 * k, 1.5 * k, 0, 0, -2.6 * k)
    p.plant("fore_left", 0, 9 * bump(0.3, 0.7, 1.2, 1.6, t), -3 * bump(0.4, 0.8, 1.2, 1.6, t), 26 * bump(0.3, 0.6, 1.0, 1.55, t))
    grip(p, "fore_left", -1.2 * bump(0.6, 0.8, 0.85, 1.0, t) + 1.2 * bump(0.95, 1.1, 1.15, 1.35, t) + 0.8 * bump(1.55, 1.7, 1.9, 2.3, t))
    neck(p, *(v * k for v in (8, 8, 5, 2, 8)), y=[-4 * k] * 5)
    p.pos("root", 0, -1.1 * ring(1.6, 2.2, 5, t), 0)
    p.plant("hind_right", 0, 3 * bump(1.6, 1.75, 1.8, 2.0, t), 0, 8 * bump(1.6, 1.75, 1.8, 2.0, t))


def dream(p, t, u):
    """3.0 s, asleep: running from or after something. Paws, tail and jaw."""
    k = bump(0.1, 0.5, 2.2, 2.9, t)
    for i, f in enumerate(LEGS):
        grip(p, f, 1.0 * k * max(0, wave(1.7 * t, 0.23 * i)))
    for sx, s in SIDES:
        p.rot("forefoot_" + s, 9 * k * wave(1.7 * t, 0.25 * sx))
    tail(p, lambda i: (0, (0, 0, 0, 0.6, 1.4, 2.6, 4, 6)[i] * k * wave(1.5 * t, 0.06 * i)))
    face(p, 4 * k * max(0, wave(2.3 * t)), 0.5 * k * max(0, wave(1.1 * t, 0.3)))
    neck(p, 0, 0, 0, 1.2 * k * wave(1.3 * t), 2.4 * k * wave(1.3 * t, 0.1))
    frills(p, 0.6 * k * max(0, wave(1.9 * t)))


# ---------------------------------------------------------------- noticing, reacting
def notice(p, t, u):
    """1.6 s: everything stops, the head snaps up, blades and frills after it."""
    k = keys(t, (0, 0), (0.18, 1.12), (0.4, 0.95), (1.0, 1), (1.6, 0))
    neck(p, *(v * k for v in (-9, -10, -4, 5, 12)))
    shift(p, 0, 2.4 * k, 1.5 * k, -2.5 * k)
    frills(p, 1.9 * keys(t - 0.07, (0, 0), (0.18, 1.15), (0.5, 0.9), (1.0, 0.9), (1.5, 0)))
    spines(p, lambda i: 1.5 * keys(t - 0.10 - 0.016 * i, (0, 0), (0.16, 1.1), (0.4, 0.9), (1.0, 0.9), (1.4, 0)))
    face(p, 5 * bump(0.1, 0.2, 0.3, 0.7, t), 0.2 * k, 1.1 * k)
    tail(p, lambda i: (1.6 * k, 0))
    p.both("wing_arm", 0, 0, -6 * k).both("wing_fore", 0, -9 * k, 0)


def hesitate(p, t, u):
    """1.8 s: a step half taken, and taken back."""
    k = bump(0.05, 0.45, 0.9, 1.6, t)
    p.plant("fore_right", 0, 7 * k, 5 * k, 20 * k)
    shift(p, 3 * k, -1 * k, 5 * k, 0, 0, 2 * k)
    neck(p, *(v * k for v in (-9, -7, 2, 10, 10)), z=[0, 0, 0, 2 * k, 10 * k])
    face(p, 0, 0, 0.8 * k)
    frills(p, 0.8 * k)


def flinch(sx):
    def f(p, t, u):
        """0.9 s: thrown away from a blow on its `sx` side, and round to look at it."""
        k = keys(t, (0, 0), (0.09, 1), (0.28, 0.55), (0.9, 0))
        b = bump(0.18, 0.4, 0.5, 0.9, t)
        p.rot("body", 0, 0, -6 * sx * k)
        p.pos("root", 0, -2.5 * k, 0)
        neck(p, *(v * k for v in (-5, -5, 2, 9, 12)), y=[v * sx * k for v in (9, 11, 11, 9, 9)], z=[5 * sx * k] * 5)
        neck(p, y=[-v * sx * b for v in (4, 6, 7, 8, 10)])
        p.side("wing_arm", sx, 0, 0, -16 * k).side("wing_fore", sx, 0, -14 * k, 0)
        tail(p, lambda i: (0, -(2 + 1.4 * i) * sx * keys(t - 0.03 * i, (0, 0), (0.12, 1), (0.35, -0.4), (0.9, 0))))
        spines(p, lambda i: 1.3 * bump(0.01 * i, 0.08 + 0.01 * i, 0.3, 0.8, t))
        frills(p, 1.4 * bump(0, 0.08, 0.3, 0.8, t))
        face(p, 15 * bump(0.0, 0.1, 0.22, 0.6, t), k, -k, bump(0, 0.05, 0.16, 0.3, t))
    return f


def hurt(p, t, u):
    """0.55 s: a jolt through all of it."""
    k = keys(t, (0, 0), (0.08, 1), (0.24, 0.45), (0.55, 0))
    p.pos("root", 0, -2.2 * k, 1.5 * k)
    p.rot("body", -2.5 * k)
    neck(p, *(v * k for v in (-6, -7, -2, 8, 14)))
    p.both("wing_arm", 0, 0, -8 * k).both("wing_fore", 0, -10 * k, 0)
    tail(p, lambda i: ((1 + 0.8 * i) * keys(t - 0.02 * i, (0, 0), (0.1, 1), (0.3, -0.3), (0.55, 0)), 0))
    spines(p, lambda i: 1.2 * k)
    frills(p, 1.2 * k)
    face(p, 14 * k, 0.9 * k, -k, 0.9 * bump(0, 0.05, 0.14, 0.3, t))


def stagger(p, t, u):
    """2.6 s: its forelegs go; it catches itself on its chest and shoves back up, shaking its head clear."""
    k = keys(t, (0, 0), (0.28, 1), (0.42, 0.88), (1.1, 0.92), (2.1, 0))
    shift(p, 3 * k, -17 * k, -6 * k, 13 * k, 3 * k, 5 * k)
    p.plant("fore_left", 6 * k, 0, -9 * k, 0, 6 * k).plant("fore_right", 5 * k, 0, 4 * k)
    neck(p, *(v * k for v in (19, 14, 0, -20, -14)), y=[4 * k] * 5)
    d = bump(1.2, 1.4, 1.9, 2.4, t)
    neck(p, z=[0, 2 * d * math.sin(18 * t), 3 * d * math.sin(18 * t - 0.4), 5 * d * math.sin(18 * t - 0.8), 11 * d * math.sin(18 * t - 1.2)])
    p.both("wing_arm", 0, 0, -30 * bump(0.05, 0.3, 0.8, 1.8, t)).both("wing_fore", 0, -52 * bump(0.05, 0.35, 0.8, 1.8, t), 0)
    p.pos("root", 0, 2.4 * ring(0.3, 2.4, 4, t), 0)
    tail(p, lambda i: (4 * bump(0.02 * i, 0.3 + 0.02 * i, 0.7, 1.6, t) - 2 * bump(0.6, 1.0, 1.2, 2.0, t), 0))
    face(p, 18 * bump(0.1, 0.3, 0.8, 1.6, t), 0.6 * k, -0.6 * k, 0.6 * bump(0.1, 0.3, 0.9, 1.4, t))
    frills(p, -0.4 * k)


def stagger_air(p, t, u):
    """2.0 s: knocked out of its beat, wings thrown up, legs loose, and a hard catch."""
    k = keys(t, (0, 0), (0.22, 1), (0.6, 0.8), (1.5, 0))
    p.pos("root", 0, -15 * keys(t, (0, 0), (0.7, 1), (1.3, -0.25), (2.0, 0)), 0)
    p.rot("body", -13 * k, 5 * k, 15 * keys(t, (0, 0), (0.35, 1), (0.9, -0.5), (1.6, 0)))
    p.both("wing_arm", 0, 0, -34 * keys(t, (0, 0), (0.3, 1), (0.7, 0.8), (1.0, -0.6), (1.6, 0))).both("wing_fore", 0, 22 * k, 18 * k)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, -24 * k, 16 * k)
    p.both("foreleg_upper", -30 * k).both("foreleg_lower", 44 * k).both("hindleg_upper", -40 * k).both("hindleg_lower", 26 * k)
    neck(p, *(v * k for v in (-12, -14, -8, 6, 20)), z=[4 * k] * 5)
    tail(p, lambda i: (-5 * keys(t - 0.04 * i, (0, 0), (0.3, 1), (0.9, -0.5), (1.6, 0)), 0))
    face(p, 22 * bump(0.02, 0.2, 0.6, 1.4, t), 0.8 * k, -0.6 * k, 0.6 * k)


# ---------------------------------------------------------------- blows from the air: whole poses, in place of its flight while they last
def tail_swipe(p, t, u):
    """1.7 s: coils, and spins right round where it hangs, so its tail comes across whatever is before it at 0.9."""
    hover(p, t, (0.55 + 0.8 * t) % 1)
    a, w = bump(0, 0.38, 0.45, 0.7, t), bump(0.42, 0.7, 1.15, 1.6, t)
    p.rot("root", 0, keys(t, (0, 0), (0.42, -30), (0.9, 180), (1.2, 305), (1.7, 360)))
    p.rot("body", 14 * w - 6 * a, 0, -20 * w + 8 * a)
    p.both("wing_arm", 0, 0, 18 * w).both("wing_fore", 0, -10 * a + 24 * w, 0)
    lag = -bump(0.45, 0.75, 0.84, 0.95, t) + 0.8 * bump(0.86, 1.0, 1.1, 1.6, t)  # the tail trails the spin, then whips through
    tail(p, lambda i: ((5.5, 5, 4, 1, -2, -4, -6, -7)[i] * w, (9 + 1.5 * i) * lag + (5 + i) * a))
    neck(p, *(v * w for v in (4, 2, -4, -8, -6)), y=[(10 * a - 11 * bump(0.45, 0.7, 0.95, 1.4, t))] * 5)  # and its head looks round first
    face(p, 16 * bump(0.7, 0.88, 1.0, 1.4, t), 0.8 * w, -w)
    spines(p, lambda i: 1.8 * w)


def downbeat(p, t, u):
    """1.0 s: both wings right up over its back, held, and thrown down together at 0.5; the blow lifts it."""
    hover(p, t, 0.02)
    a, h = bump(0, 0.3, 0.36, 0.5, t), strike(0.36, 0.5, 1.0, t, 0.05)
    dn = ease(0.36, 0.52, t) - ease(0.62, 0.98, t)
    p.both("wing_arm", -8 * a + 16 * h, 0, -24 * a + 74 * dn)
    p.both("wing_fore", 10 * h, 10 * a - 12 * h, -8 * a + 14 * dn)
    for i, (f, _) in enumerate(FINGERS):
        late = ease(0.40, 0.56, t) - ease(0.66, 1.0, t)
        p.both(f, 0, -10 * a + 5 * h, -14 * a + (18 - 40 * bump(0.38, 0.45, 0.48, 0.58, t)) * late)
    p.pos("root", 0, -8 * a + 13 * h, 0)
    p.rot("body", -7 * a + 12 * h)
    neck(p, *(v * a for v in (-6, -6, 0, 6, 8)))
    neck(p, *(v * h for v in (10, 8, 2, -8, -10)))
    tail(p, lambda i: (4 * a - (6 - 0.4 * i) * bump(0.42 + 0.02 * i, 0.56 + 0.02 * i, 0.62 + 0.02 * i, 0.95, t), 0))
    p.both("foreleg_upper", -12 * h).both("hindleg_upper", -14 * h).both("hindleg_lower", 12 * h)
    face(p, 12 * h, 0.8 * (a + h), -a)
    spines(p, lambda i: 1.6 * a + h)


def thrash(p, t, u):
    """1.3 s, on a chain: bunches up small, and bursts out of it at 0.5, throwing itself from side to side."""
    hover(p, t, (0.1 + 1.4 * t) % 1)
    a = bump(0, 0.36, 0.42, 0.52, t)
    h = bump(0.42, 0.5, 0.62, 1.3, t)
    s = math.sin(2 * math.pi * 2.6 * (t - 0.42)) * h
    p.pos("root", 0, -9 * a + 7 * h, 0)
    p.rot("body", -10 * a + 16 * h, 16 * s, 24 * s)
    p.both("wing_arm", 0, 0, -30 * a + 26 * h).both("wing_fore", 0, 70 * a - 12 * h, 0)
    for f, _ in FINGERS:
        p.both(f, 0, -60 * a, 10 * h)
    neck(p, *(v * a for v in (-16, -16, 4, 24, 26)))
    neck(p, *(v * h for v in (12, 4, -8, -14, -10)), y=[-13 * math.sin(2 * math.pi * 2.6 * (t - 0.46 - 0.03 * i)) * h for i in range(5)], z=[4 * s] * 5)
    tail(p, lambda i: (7 * a - 3 * h, (8 + 2.2 * i) * math.sin(2 * math.pi * 2.6 * (t - 0.44 - 0.035 * i)) * h))
    for sx, side in SIDES:
        p.side("foreleg_upper", sx, 20 * a - 26 * h + 12 * sx * s).side("foreleg_lower", sx, -30 * a + 22 * h)
        p.side("hindleg_upper", sx, -16 * a + 22 * h - 14 * sx * s).side("hindleg_lower", sx, 26 * a - 16 * h)
    for f in LEGS:
        grip(p, f, 0.9 * a - 1.2 * h)
    face(p, 34 * h, 0.8, -1)
    spines(p, lambda i: 2 * (a + h))
    frills(p, 1.8 * (a + h))


def rake(p, t, u):
    """Held while it goes low over the ground: wings high out of the way, every leg down and wide, claws through the stone."""
    j = lambda k, a=0.0: wave(k * u, a)
    p.rot("body", 3 + 0.8 * j(5))
    p.pos("root", 0, -25 + 0.8 * j(6, 0.2), 0)
    p.both("wing_arm", -6, 8, -36 + 3 * j(3)).both("wing_fore", 0, 14 + 3 * j(3, 0.2), 12)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, -16 + 4 * i, 4 + 2.4 * j(6, 0.1 * i))
    neck(p, 16, 12, 2, -14, -16, y=[1.2 * j(4, 0.08 * i) for i in range(5)])
    tail(p, lambda i: ((3.5, 3, 2, 1, 0, -1, -2, -3)[i] + 0.8 * j(4, 0.1 * i), (0.8 + 0.4 * i) * j(2, 0.09 * i)))
    for k, leg in enumerate(LEGS):  # each foot drags, catches and jumps in its furrow
        c = abs(j(3, 0.13 + 0.27 * k))
        p.plant(leg, 8, 2.5 * c, (0 if leg[0] == "f" else 9) + 4 * j(3, 0.27 * k), 12)
        grip(p, leg, -0.5 + 0.5 * c, 1.1)
    face(p, 20 + 3 * j(7), 0.9, -1)
    spines(p, lambda i: 1.4 + 0.2 * j(7, 0.08 * i))
    frills(p, 1.4)


def talons(p, t, u):
    """1.8 s, over any flight pose: legs dropped, toes spread, claws out, and drawn in again."""
    k = bump(0, 0.4, 1.3, 1.8, t)
    p.both("foreleg_upper", -34 * k).both("foreleg_lower", 58 * k).both("forefoot", -26 * k)
    p.both("hindleg_upper", -40 * k).both("hindleg_lower", 26 * k).both("hindfoot", -18 * k)
    for f in LEGS:
        grip(p, f, -1.5 * k + 0.5 * k * wave(3 * t), 0.4 * k)


def crash(p, t, u):
    """2.0 s: it has come down on all fours like a rock: flat to the ground, wings slammed out, then its legs find their strength and it rears up."""
    k, r = 1 - ease(0.55, 1.75, t), ring(0.0, 2.6, 4.5, t)
    shift(p, 0, -23 * k + 6 * r, 6 * k, 7 * k + 3 * r, 0, 1.5 * wave(1.6 * t) * bump(0.4, 0.8, 1.2, 1.7, t))
    for sx, s in SIDES:
        p.plant("fore_" + s, 14 * k, 0, -8 * k, 0, 14 * k)
        p.plant("hind_" + s, 9 * k, 0, 4 * k, 0, 10 * k)
    for f in LEGS:
        grip(p, f, -0.8 * bump(-1, -0.5, 0.05, 0.25, t) + 0.8 * bump(0.1, 0.3, 1.4, 1.9, t), 1)
    folded(p, -(0.95 * k + 0.25))
    p.both("wing_arm", 0, 0, 20 * k - 30 * bump(0.9, 1.5, 1.8, 2.2, t) - 10 * r)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, 0, 5 * k - (6 + 3 * i) * ring(0.02 * i, 2.6, 4, t))
    neck(p, *(v * k for v in (26, 14, -8, -18, -8)))
    neck(p, *(v * bump(1.0, 1.6, 1.8, 2.3, t) for v in (-6, -8, -2, 4, 6)))
    neck(p, 5 * r, 5 * r, 3 * r, 0, -5 * r)
    tail(p, lambda i: ((-5.5, -4, -2, 1, 3, 4, 3, 2)[i] * k + 5 * ring(0.04 + 0.03 * i, 2.2, 4, t), 2.5 * wave(0.8 * t, 0.08 * i) * (1 - k)))
    face(p, 26 * bump(-1, -0.5, 0.2, 0.7, t) + 8 * bump(0.9, 1.3, 1.6, 2.0, t), 0.8, -0.8)
    spines(p, lambda i: 1.6 * k + 0.4 * r)


# ---------------------------------------------------------------- blows on the ground
def snap(p, t, u):
    """1.0 s: drawn back to 0.36, there at 0.48."""
    a, h = bump(0, 0.3, 0.36, 0.47, t), strike(0.34, 0.48, 1.0, t)
    neck(p, *(v * a for v in (-16, -16, 0, 20, 18)))
    neck(p, *(v * h for v in (24, 24, 8, -14, -20)))
    shift(p, 0, 1.5 * a - 5 * h, 5 * a - 9 * h, -3 * a + 5 * h)
    face(p, 34 * bump(0.12, 0.36, 0.44, 0.485, t) + 7 * ring(0.49, 5, 9, t), bump(0.05, 0.25, 0.6, 0.95, t), -a)
    frills(p, 1.3 * a - 0.5 * h)
    spines(p, lambda i: 1.0 * a)
    tail(p, lambda i: (2 * a - 2.6 * h, 0))


def slap_body(p, a, h, r=0.0):
    """A tail slap without the tail: `a` wound up, `h` struck, `r` the jolt. It rocks onto its forefeet to lift the tail and sits back into the blow."""
    shift(p, 2 * a, 3 * a - 6 * h, -4 * a + 3 * h, 6 * a - 5 * h, 7 * a + 2 * h, 0)
    p.rot("hips", -9 * a + 7 * h, 6 * a, 0)
    neck(p, *(v * a - 0.6 * v * h for v in (3, 3, 2, 1, 1)), y=[v * (a + 0.5 * h) for v in (9, 12, 13, 13, 12)])
    p.pos("root", 0, 2.4 * r, 0)
    p.both("wing_arm", 0, 0, -12 * a - 20 * h).both("wing_fore", 0, -18 * a - 26 * h, 0)
    face(p, 14 * h, 0.8 * (a + 0.6 * h), -a - 0.5 * h)
    spines(p, lambda i: 1.4 * (a + 0.7 * h) + 0.5 * r)


def laid(st, base):
    """What each link of the tail must add to `base` to lie along the ground after a slap: down over the first links, flat over
    the last ones, whatever the dragon's build and however its warning holds the tail."""
    def off(k, m):
        p = Pose(base)
        slap_body(p, 0, 1)
        held = [base.r.get(n, (0,))[0] for n in ("tail_7", "tail_8", "tail_fin")]
        add = [-k] * 3 + [-0.4 * k, m, m, 0.4 * m - 0.6 * held[0], -held[1], -held[2]]
        for n, x in zip(TAIL + ["tail_fin"], add):
            p.rot(n, x)
        ends = [st.world(p, n) @ np.append(st.piv[n], 1) for n in TAIL]
        low = min(st.lowest(p, n) for n in TAIL[5:] + ["tail_fin"])
        return np.array([low, ends[7][1] - ends[5][1]]), add
    cost = lambda q: (lambda e: 9 * e[0] ** 2 + e[1] ** 2)(off(*q)[0])
    at, step = (18.0, 10.0), 6.0
    while step > 0.02:
        best = min(((at[0] + i * step, at[1] + j * step) for i in (-1, 0, 1) for j in (-1, 0, 1)), key=cost)
        at, step = best, step if best != at else step / 2
    e, add = off(*at)
    if abs(e[0]) > 0.5:
        print("  the tail ends %.1f px over the ground" % e[0])
    return add


SHORT = 0.84  # how much of the way down the tail is thrown: it carries on by itself


def tail_slap(down):
    """2.1 s, over the warning: turns a shoulder, swings the mace up high behind its back, and brings it down flat along the ground
    at 0.95 (its springs carry the tail there; anim/motion/Landfall has the moment). It lies there a breath, then is drawn in again."""
    def fn(p, t, u):
        a, r = bump(0, 0.52, 0.66, 0.86, t), ring(0.95, 3, 5, t)
        h = strike(0.70, 0.92, 2.1, t, 0) if t < 0.92 else 1 - ease(1.25, 2.05, t)
        slap_body(p, a, h, r)
        for i, n in enumerate(TAIL):
            d = 0.012 * i  # the root goes first and the mace comes over last; short of the ground, which its springs then reach
            up, dn = bump(0, 0.52, 0.66, 0.84, t - d), strike(0.68, 0.89, 2.1, t - d, 0) * SHORT if t - d < 0.89 else SHORT + (1 - SHORT) * ease(0.92, 1.08, t) - ease(1.25 + 0.03 * i, 1.85 + 0.03 * i, t)
            p.rot(n, (11 - 0.4 * i) * up + down[i] * dn, 3 * up * wave(0.25))
        p.rot("tail_fin", 8 * bump(0.1, 0.6, 0.7, 0.9, t) + down[8] * (strike(0.70, 0.92, 2.1, t, 0) if t < 0.92 else 1 - ease(1.4, 2.05, t)))
    return fn


def stamp(p, t, u):
    """1.3 s: both forefeet up, and down together at 0.72."""
    a, h = bump(0, 0.5, 0.56, 0.72, t), strike(0.56, 0.72, 1.3, t)
    shift(p, 0, 7 * a - 10 * h, 7 * a - 3 * h, -17 * a + 6 * h)
    for sx, s in SIDES:
        p.step("fore_" + s, 2 * a, 21 * a, -5 * a, 22 * a)
        grip(p, "fore_" + s, -1.0 * a + h, h)
        grip(p, "hind_" + s, 0.8 * a, a)
    neck(p, *(v * a for v in (4, 5, 8, 8, 14)))
    neck(p, *(v * h for v in (14, 8, -4, -12, -12)))
    p.both("wing_arm", 0, 0, -26 * a - 8 * h).both("wing_fore", 0, -40 * a - 14 * h, 0)
    tail(p, lambda i: (2 * a - 3 * h, 0))
    p.pos("root", 0, 1.8 * ring(0.73, 3.2, 5, t), 0)
    face(p, 6 * a + 14 * h, 0.8 * (a + h), -(a + 0.6 * h))
    spines(p, lambda i: 1.4 * (a + 0.6 * h))
    frills(p, 1.4 * (a + 0.6 * h))


def shed_scale(p, t, u):
    """1.8 s: a shudder down the flank; the loose scale lifts, hangs and goes."""
    s = bump(0.1, 0.3, 0.8, 1.2, t) * math.sin(2 * math.pi * 8 * t)
    p.rot("body", 0, 0, 1.4 * s)
    p.both("rib", 0, 0, 4 * s)
    p.rot("shed_scale", 0, -40 * ease(0.2, 0.7, t), 0)
    k = ease(0.6, 0.72, t) * (1 - ease(1.75, 1.8, t))
    p.pos("shed_scale", -7 * k, -13 * ease(0.62, 0.95, t) * (1 - ease(1.75, 1.8, t)), 2 * k)
    q = 1 - ease(0.85, 0.97, t) * (1 - ease(1.5, 1.8, t))
    p.scale("shed_scale", max(0.01, q), max(0.01, q), max(0.01, q))
    n = bump(0.2, 0.6, 0.9, 1.5, t)
    neck(p, y=[v * n for v in (7, 8, 8, 8, 8)])


def spit(p, t, u):
    """0.9 s, over anything: neck back, throat full, and out at 0.42."""
    a, h = bump(0, 0.28, 0.32, 0.42, t), strike(0.30, 0.42, 0.9, t)
    neck(p, *(v * a for v in (-8, -10, -4, 10, 14)))
    neck(p, *(v * h for v in (9, 10, 4, -6, -12)))
    p.scale("throat", 1 + 0.4 * a, 1 + 0.6 * a, 1)
    face(p, 5 * a + 34 * h, 0.8 * (a + h), -0.8 * a)
    frills(p, 1.2 * (a + 0.5 * h))
    plates(p, 0.5 * a + 0.2 * h)


def replant(p, t, u):
    """2.6 s, in the air: reaches down with all four feet, sets, and lets go."""
    k, g = bump(0, 0.8, 1.7, 2.6, t), bump(0.8, 1.0, 1.4, 1.8, t)
    p.rot("body", -7 * k)
    p.both("foreleg_upper", -30 * k).both("foreleg_lower", 52 * k).both("forefoot", -40 * k)
    p.both("hindleg_upper", -34 * k).both("hindleg_lower", 16 * k).both("hindfoot", -30 * k)
    for f in LEGS:
        grip(p, f, -1.3 * k + 1.9 * g)
    neck(p, *(v * k for v in (9, 10, 8, 4, 6)))
    p.pos("root", 0, -3 * g, 0)


# ---------------------------------------------------------------- gathering itself in the air (attacks), over AIR
def gather(p, t, u):
    """Held while it gathers itself before any blow from the air: coiled, wings high, jaw shut on the light in its chest."""
    q = wave(3 * u)
    p.rot("body", -14 + 0.8 * q)
    neck(p, -12, -13, -2, 16, 24)
    neck(p, *(0.5 * wave(5 * u, 0.1 * i) for i in range(5)))
    tail(p, lambda i: (-5 + 1.6 * i, (0.4 * i) * wave(3 * u, 0.07 * i)))
    p.both("foreleg_upper", 10).both("foreleg_lower", -10).both("hindleg_upper", -30).both("hindleg_lower", 32)
    for f in LEGS:
        grip(p, f, 0.6, 1)
    p.scale("throat", 1.22 + 0.06 * q, 1.35 + 0.08 * q, 1)
    plates(p, 0.6 + 0.08 * q)
    frills(p, 1.8 + 0.2 * wave(9 * u))
    spines(p, lambda i: 2.2 + 0.2 * wave(6 * u, 0.05 * i))
    face(p, 3, 0.9, -1)


def look_back(p, t, u):
    """2.6 s: a glance over the left shoulder at whoever is following."""
    k = bump(0.1, 0.8, 1.6, 2.5, t)
    neck(p, *(v * k for v in (-7, -6, 0, 4, 8)), y=[v * k for v in (-19, -24, -26, -26, -22)], z=[3 * k] * 5)
    p.rot("body", 0, 0, 5 * k)
    tail(p, lambda i: (0, -1.8 * k))
    face(p, 4 * k, 0.4 * k, 0.4 * k)


def shake_off(p, t, u):
    """1.6 s, in the air: a hard roll and a shiver of the wings."""
    w = bump(0.05, 0.3, 0.8, 1.4, t)
    s = math.sin(2 * math.pi * 3.2 * t) * w
    p.rot("body", 0, 0, 13 * s)
    neck(p, z=[4 * s, 5 * s, 6 * s, 7 * s, 12 * s])
    p.both("wing_fore", 0, 12 * w, 0)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, -14 * w, 7 * math.sin(2 * math.pi * 5 * t - 0.5 * i) * w)
    tail(p, lambda i: (0, 5 * w * math.sin(2 * math.pi * 3.2 * t - 0.5 * i)))
    spines(p, lambda i: 1.4 * w)
    face(p, 8 * w, 0.5 * w)


def brake(p, t, u):
    """1.4 s: rears against the air, wings cupped forward, feet out."""
    k = keys(t, (0, 0), (0.35, 1), (0.8, 0.8), (1.4, 0))
    p.rot("body", -26 * k)
    neck(p, *(v * k for v in (9, 8, 6, 4, 6)))
    p.both("wing_arm", 14 * k, 20 * k, -14 * k).both("wing_fore", 6 * k, 6 * k, 0)
    p.both("web_arm", 16 * k).both("web_arm_tip", 16 * k).both("web_fore", 14 * k).both("web_fore_tip", 18 * k)
    p.both("foreleg_upper", -34 * k).both("foreleg_lower", 30 * k).both("hindleg_upper", -44 * k).both("hindleg_lower", 20 * k)
    tail(p, lambda i: (-4.5 * k, 0))
    for f in LEGS:
        grip(p, f, -1.4 * k)


def recoil(p, t, u):
    """1.1 s: kicked back by its own breath."""
    k = keys(t, (0, 0), (0.12, 1), (0.4, 0.4), (1.1, 0))
    p.pos("root", 0, 3 * k, 9 * k)
    p.rot("body", -8 * k)
    neck(p, *(v * k for v in (-13, -13, -6, 3, 9)))
    p.both("wing_arm", 0, 10 * k, -10 * k)
    tail(p, lambda i: (-3.5 * keys(t - 0.03 * i, (0, 0), (0.14, 1), (0.45, -0.3), (1.1, 0)), 0))


# ---------------------------------------------------------------- the ends of its life
def crystal_heal(p, t, u):
    """Over anything while a crystal mends it: the plates stand open and the heart takes it in, beat by beat."""
    b = cycle(2 * u, (0, 0), (0.12, 1), (0.28, 0.35), (0.40, 0.75), (0.6, 0))
    plates(p, 0.7 + 0.2 * b)
    p.scale("heart", 1 + 0.12 * b, 1 + 0.12 * b, 1 + 0.2 * b)
    p.scale("chest", 1 + 0.02 * b, 1 + 0.015 * b, 1)
    p.both("rib", 0, 0, -4 * b)
    spines(p, lambda i: 0.35 * cycle(2 * u - 0.03 * i, (0, 0), (0.12, 1), (0.28, 0.35), (0.40, 0.75), (0.6, 0)))


def death(p, t, u):
    """10 s, in the air: the beat breaks; it folds round its heart; then the light throws it open, piece by piece, and holds."""
    f = Pose()
    fly_tired(f, t, (t / 1.9) % 1)
    lose = 1 - ease(0.8, 2.6, t)
    for n, v in f.r.items():
        p.rot(n, *(x * lose for x in v))
    for n, v in f.p.items():
        p.pos(n, *(x * lose for x in v))
    curl = bump(1.2, 3.0, 4.2, 5.6, t)
    open_ = ease(4.4, 7.6, t)
    sh = (0.4 * curl + open_ * (0.5 + 0.5 * ease(6, 9.5, t))) * math.sin(2 * math.pi * 10 * t)
    p.rot("body", 10 * curl - 34 * open_, 0, 7 * curl * wave(0.5 * t))
    p.pos("root", 0, -8 * curl + 5 * open_, 0)
    neck(p, *(v * curl for v in (28, 32, 28, 22, 26)))
    neck(p, *(v * open_ for v in (-13, -16, -14, -11, -20)), y=[2.4 * open_ * wave(0.35 * t, 0.1 * i) for i in range(5)])
    neck(p, *(0.6 * sh for _ in range(5)), z=[0.6 * sh] * 5)
    tail(p, lambda i: (-9 * curl + (5.5 - 1.9 * i) * open_ + 0.5 * sh, (1.2 + 0.7 * i) * open_ * wave(0.4 * t, 0.07 * i)))
    p.both("wing_arm", 6 * curl, 24 * curl - 14 * open_, 34 * curl - 38 * open_ + 0.7 * sh)
    p.both("wing_fore", 0, 58 * curl - 5 * open_, 18 * curl - 4 * open_)
    for i, (n, _) in enumerate(FINGERS):
        p.both(n, 0, (-52 + 8 * i) * curl + (7 - 3 * i) * open_, 16 * curl - (12 - 3 * i) * open_ + 1.2 * sh)
    p.both("web_arm", 9 * open_ + sh).both("web_arm_tip", 14 * open_ + 2 * sh).both("web_fore", 9 * open_ + sh).both("web_fore_tip", 14 * open_ + 2 * sh)
    p.both("foreleg_upper", 14 * curl - 62 * open_).both("foreleg_lower", -20 * curl + 52 * open_).both("forefoot", -30 * open_)
    p.both("hindleg_upper", -60 * curl - 40 * open_).both("hindleg_lower", 50 * curl + 24 * open_).both("hindfoot", -20 * open_)
    for l in LEGS:
        grip(p, l, 1.2 * curl - 1.9 * open_ + 0.1 * sh)
    plates(p, 0.35 * curl + 1.45 * open_ + 0.05 * sh)
    p.scale("heart", 1 + 0.5 * open_, 1 + 0.5 * open_, 1 + 0.6 * open_)
    breathe(p, open_, 3)
    frills(p, 2.4 * open_)
    spines(p, lambda i: -0.2 * curl + 2.2 * ease(4.6 + 0.09 * i, 5.8 + 0.09 * i, t) + 0.1 * sh)
    face(p, 12 * curl + 40 * open_ + 2 * sh, open_, -0.8 * curl + 0.8 * open_, 0.85 * curl)


def resummon(p, t, u):
    """4 s, on the Heart: curled on itself, a pulse, then up through its spine, wings last, and off."""
    a = Pose(LYING)
    b = Pose(STAND)
    blend(p, a, b, lambda n: ease(1.0, 2.0, t) if n in ("root", "body", "chest", "hips") else ease(0.9 + 0.08 * (TAIL.index(n) if n in TAIL else 0), 2.3, t))
    for leg in LEGS:
        k = ease(0.9, 1.8, t)
        p.feet[leg] = [x + (y - x) * k for x, y in zip(LYING.feet[leg], STAND.feet[leg])]
        p.feet[leg][1] += 3 * math.sin(math.pi * clamp((t - 0.9) / 0.9))
    pulse = bump(0.2, 0.4, 0.5, 0.9, t)
    plates(p, 0.8 * pulse + 1.0 * bump(1.2, 2.0, 2.8, 3.6, t))
    breathe(p, pulse, 2)
    up = ease(1.9, 2.7, t)
    q = Pose(AIR)
    hover(q, t, ((t - 2.6) / 1.4) % 1 if t > 2.6 else 0)
    wings = ease(1.7, 2.6, t)
    for d, o, one in ((p.r, q.r, 0.0), (p.p, q.p, 0.0), (p.s, q.s, 1.0)):
        for n in set(d) | set(o):
            w = wings if n.startswith(WING) else ease(2.7, 3.5, t)
            d[n] = [x + (y - x) * w for x, y in zip(d.get(n, [one] * 3), o.get(n, [one] * 3))]
    if t > 2.95:
        p.feet = {}
    else:
        k = ease(2.75, 2.95, t)
        for leg in LEGS:
            p.feet[leg] = [0, 14 * k, 4 * k, 25 * k, 0]
    low = bump(2.1, 2.55, 2.62, 2.85, t)
    p.pos("root", 0, -12 * low, 0)
    out = bump(1.7, 2.2, 2.9, 3.7, t)
    neck(p, *(v * out for v in (-9, -9, -8, -9, -14)))
    face(p, 34 * bump(2.0, 2.3, 2.9, 3.6, t), up * (1 - ease(3.2, 3.9, t)), 0, 1 - ease(0.8, 1.1, t))
    spines(p, lambda i: 2.0 * bump(1.2 + 0.05 * i, 1.6 + 0.05 * i, 3.0, 3.8, t))
    frills(p, 2.0 * out)


# ---------------------------------------------------------------- the sheet
def clips(st):
    # held and moving, whole poses
    st.clip("perch_idle", 9.0, idle, loop=True, base=STAND)
    st.clip("rest_curled", 10.0, asleep, loop=True, base=LYING)
    st.clip("rest_watch", 8.0, rest_watch, loop=True, base=WATCH)
    st.clip("alert", 6.0, alert, loop=True, base=STAND)
    st.clip("warn", 4.0, warn, loop=True, base=STAND)
    st.clip("walk", 2.0, walk, loop=True, base=STAND)
    st.clip("lie_down", 4.2, lie_down)
    st.clip("wake_up", 3.4, wake_up)
    st.clip("land", 2.6, land)
    st.clip("takeoff", 2.2, takeoff)
    st.clip("death", 10.0, death, base=AIR, hold=True)
    st.clip("resummon", 4.0, resummon)
    # flight
    st.clip("fly", 2.0, fly, loop=True, base=AIR)
    st.clip("hover", 1.4, hover, loop=True, base=AIR)
    st.clip("fly_tired", 2.0, fly_tired, loop=True, base=AIR)
    st.clip("glide", 8.0, glide, loop=True, base=AIR)
    st.clip("dive", 3.0, dive, loop=True, base=AIR)
    # blows, whole poses
    st.clip("tail_swipe", 1.7, tail_swipe, base=AIR)
    st.clip("downbeat", 1.0, downbeat, base=AIR)
    st.clip("thrash", 1.3, thrash, base=AIR)
    st.clip("rake", 1.0, rake, loop=True, base=AIR)
    st.clip("crash", 2.0, crash, base=STAND)
    # overlays: standing
    for name, length, fn in (("roar", 2.0, roar), ("perch_roar", 3.0, perch_roar), ("breath", 3.6, breath), ("yawn", 4.2, yawn), ("preen", 5.4, preen),
                             ("scratch", 3.6, scratch), ("sniff", 3.4, sniff), ("shake", 1.9, shake), ("wing_stretch", 4.6, wing_stretch), ("tail_sweep", 4.0, tail_sweep),
                             ("look_about", 5.0, look_about), ("shift_feet", 2.4, shift_feet), ("notice", 1.6, notice), ("hesitate", 1.8, hesitate),
                             ("stagger", 2.6, stagger), ("snap", 1.0, snap), ("shed_scale", 1.8, shed_scale)):
        st.clip(name, length, fn, base=STAND, over=STAND)
    # overlays: over the warning
    threat = Pose(STAND)
    warn(threat, 0, 0)
    st.clip("tail_slap", 2.1, tail_slap(laid(st, threat)), base=threat, over=threat)
    st.clip("stamp", 1.3, stamp, base=threat, over=threat)
    st.clip("breath_hold", 2.0, breath_hold, loop=True, base=STAND, over=STAND)
    st.clip("dream", 3.0, dream, base=LYING, over=LYING)
    # overlays: anywhere or in the air
    for name, length, fn in (("flinch_left", 0.9, flinch(1)), ("flinch_right", 0.9, flinch(-1)), ("hurt", 0.55, hurt), ("spit", 0.9, spit),
                             ("replant", 2.6, replant), ("roar_air", 2.0, roar_air), ("breath_air", 3.6, breath_air), ("stagger_air", 2.0, stagger_air),
                             ("look_back", 2.6, look_back), ("shake_off", 1.6, shake_off), ("brake", 1.4, brake), ("talons", 1.8, talons), ("recoil", 1.1, recoil)):
        st.clip(name, length, fn, over=Pose())
    st.clip("gather", 3.0, gather, loop=True, over=Pose())
    st.clip("crystal_heal", 2.0, crystal_heal, loop=True, over=Pose())
    for name, fn in (("bank_left", bank(1)), ("bank_right", bank(-1)), ("climb", climb), ("sink", sink)):
        st.clip(name, 1.0, fn, loop=True, over=Pose())


def main():
    st = Stage("cluster_dragon", LEGS)
    clips(st)
    st.write()


if __name__ == "__main__":
    main()
