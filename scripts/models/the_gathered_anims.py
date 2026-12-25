#!/usr/bin/env python3
"""The Gathered, its clips (2026-12-25): seven that move as one and don't agree. It is slow, then it isn't.

Run after the_gathered.py: python3 scripts/models/the_gathered_anims.py. Every clip is written here; TheGathered.java wires them, and
the times of its blows there (TheGathered.Act) are the times here. Its horror is in when it moves, not in how much: the faces hold
still and then are somewhere else (`jolt`), the body creeps under them without a stop, and a blow has no swing back worth the name.
"""
import math
import random

import numpy as np
from scipy.optimize import least_squares

from animcheck import Rig
from animlib import TAU, bump, hand_over, sn, write
from bosskit import Lag, Stage, keys, shake, snap
from gaitlib import speed_bps, step_shape
from posekit import clip, pos, pose, rot, scl, ss, window

M = "the_gathered"
rig = Rig(M)
SIDES = (("l", 1), ("r", -1))
PROP_IDS = [(i, s) for i in range(2) for s, _ in SIDES]
PROPS = [[(f"prop_{i}_{s}", [1, 2]), (f"prop_{i}_{s}_fore", [2])] for i, s in PROP_IDS]
FACES = range(7)
FINGERS = [f"hand_{{}}_f{i}" for i in range(4)]


def dragged(k, x=0.0):
    """What hangs from its hips stays behind when they move."""
    def f(p):
        r, q = p.get("body", {}).get("rotation", (0, 0, 0)), p.get("body", {}).get("position", (0, 0, 0))
        return [-r[0] * k - q[2] * 0.9 * k + x, 0, -r[2] * k + q[0] * 0.9 * k, 0, 0, 0]
    return f


lags = [Lag(f"veil_{i}", dragged(1.0), 0.9 + 0.13 * i, 0.22) for i in range(5)] + [Lag(f"veil_{i}_tip", dragged(1.3), 1.2 + 0.1 * i, 0.2) for i in range(5)]


class Upright(Stage):
    """The hands it stands on stay level, whatever the arms over them do."""

    def _stand(self, frames, loop, feet):
        super()._stand(frames, loop, feet)
        for t, p in frames:
            body = p.get("body", {}).get("rotation", (0, 0, 0))
            for k, (i, s) in enumerate(PROP_IDS):
                w = (feet(t, k) if feet else (0, 0, 0, 1))[3]
                a, f = (p.get(b, {}).get("rotation", (0, 0, 0)) for b in (f"prop_{i}_{s}", f"prop_{i}_{s}_fore"))
                rot(p, f"prop_{i}_{s}_hand", -body[0] * w, 0, -(a[2] + f[2] + body[2]) * w)


GROUND = 19.0                                                           # the wrists, over their fingers
stage = Upright(rig, PROPS, GROUND, lags)


# ------------------------------------------------------------------ its faces, its arms, its light
def jolt(length, seed, n, amp, quick=0.09):
    """n places in `length` seconds, held; from one to the next in a blink. Closes on itself."""
    r = random.Random(seed)
    at = sorted(r.uniform(0.25, length - 0.25) for _ in range(n))
    for i in range(1, n):
        at[i] = max(at[i], at[i - 1] + quick * 2)
    val = [r.uniform(-1, 1) * amp for _ in range(n)]

    def f(t):
        v = val[-1]
        for a, x in zip(at, val):
            v += (x - v) * ss(a, a + quick, t)
        return v
    return f


def jolts(length, seed, n, big=1.0):
    return [(jolt(length, seed + i, n, 11 * big), jolt(length, seed + 20 + i, n, 20 * big), jolt(length, seed + 40 + i, n, 17 * big)) for i in FACES]


def faces(p, t, js, k=1.0, lead=1.0):
    for i, (x, y, z) in zip(FACES, js):
        rot(p, f"face_{i}", x(t) * k, y(t) * k, z(t) * k * (1.4 if i == 0 else 1))
    rot(p, "neck", 0, js[0][1](t) * 0.4 * lead * k, js[0][2](t) * 0.5 * lead * k)
    return p


def jaws(p, open_, each=None):
    """open_: 0 shut .. 1 as far as a jaw goes, and past it."""
    for i in FACES:
        o = open_ if each is None else each(i)
        rot(p, f"jaw_{i}", 38 * o, 0, (6 if i % 2 else -5) * o)
        pos(p, f"jaw_{i}", 0, -3.2 * o, 0)
    return p


def ribs(p, o, beat=0.0):
    """Its ribs open by o, the light behind them swollen by beat."""
    for s, sx in SIDES:
        rot(p, f"rib_{s}", 0, -sx * 96 * o, 0)
    scl(p, "core", *[1 + 0.09 * beat + 0.16 * o] * 3)
    return p


def fist(p, s, k):
    """The fingers of one of its reaching hands: 1 closed, -1 spread."""
    sx = 1 if s == "l" else -1
    for i in range(4):
        rot(p, f"hand_{s}_f{i}", 58 * max(0, k) - 14 * max(0, -k), 0, -(i - 1.5) * 9 * max(0, -k))
        rot(p, f"hand_{s}_f{i}_tip", 70 * max(0, k) - 16 * max(0, -k), 0, 0)
    rot(p, f"hand_{s}_thumb", 30 * max(0, k), 0, sx * 20 * max(0, -k))
    return p


def arm(p, s, x=0.0, z=0.0, fore=0.0, hand=0.0, y=0.0, turn=0.0):
    """x: the arm swung forward (+) or back, z: out (+) to its own side, fore: the elbow opened (-) or folded, hand: the wrist bent."""
    sx = 1 if s == "l" else -1
    rot(p, f"arm_{s}", x, y * sx, -sx * z)
    rot(p, f"fore_{s}", fore, turn * sx, 0)
    rot(p, f"hand_{s}", hand, 0, 0)
    return p


def lay(p, s, at, hand, start=(80, -20, -80)):
    """x, z and fore of `arm` that lay the middle finger's tip of hand s at `at` (px: its right, up, back) while the body is as in p."""
    tip = f"hand_{s}_f1_tip"
    c = rig.bones[tip]["cubes"][0]
    end = np.array([-(c["origin"][0] + c["size"][0] / 2), c["origin"][1] + c["size"][1], c["origin"][2] + c["size"][2] / 2, 1.0])

    def miss(v):
        q = {b: {ch: list(x) for ch, x in chs.items()} for b, chs in p.items()}
        arm(q, s, v[0], v[1], v[2], hand)
        m = rig.matrices({}, 0, {b: (chs.get("rotation", (0, 0, 0)), chs.get("position", (0, 0, 0)), chs.get("scale", (1, 1, 1))) for b, chs in q.items()})
        return [*((m[tip] @ end)[:3] - at), *(0.02 * (np.array(v) - start))]
    got = least_squares(miss, start)
    off = np.linalg.norm(got.fun[:3])
    if off > 6:
        print(f"hand {s} stops {off:.0f} px short of {at}")
    return got.x


def heart(t, L=1.0):
    """Seven hearts, not together."""
    u = t % L / L
    return bump(0.12, 0.09)(u) + 0.7 * bump(0.34, 0.09)(u) + 0.3 * bump(0.61, 0.07)(u)


IDLE = jolts(6.0, 3, 5)


def base(t):
    """It breathes, unevenly; its long hands feel the air over its back; a face turns, and turns again."""
    p = pose()
    b, c = sn(6.0, t), sn(3.0, t, 1.1)
    pos(p, "body", 1.2 * sn(6.0, t, 2.0), 1.6 * b + 0.5 * c, 0)
    rot(p, "body", 1.6 * c, 0, 1.2 * b)
    rot(p, "chest", 2.6 * sn(3.0, t), 1.5 * b, 0)
    rot(p, "hang", 0, 5 * b, 7 * c)
    rot(p, "hang_2", 0, 0, 8 * sn(3.0, t, 2.4))
    faces(p, t % 6.0, IDLE)
    jaws(p, 0, lambda i: 0.10 + 0.07 * sn(3.0, t, i * 1.7))
    ribs(p, 0.03 + 0.03 * c, heart(t))
    for s, sx in SIDES:
        o = 0 if sx > 0 else 2.4
        arm(p, s, 4 * sn(6.0, t, o), 3 * c, 5 * sn(6.0, t, o + 1), 6 * sn(3.0, t, o))
        for i in range(4):                                              # each finger by itself, like legs of something
            rot(p, f"hand_{s}_f{i}", 13 * sn(2.0, t, o + i * 0.9), 0, 0)
            rot(p, f"hand_{s}_f{i}_tip", 16 * sn(2.0, t, o + i * 0.9 - 0.7), 0, 0)
    return p


clips = {"idle": stage.shoot(6.0, base, fps=12)}


# It has lost you: low to the ground, one long hand sweeping slowly before it over the floor, the faces held out low and still, each toward a
# side of its own.
def seek(t, to=None):
    p = pose()
    u = sn(4.0, t)
    pos(p, "body", 5 * u, -13 + 1.4 * sn(2.0, t), -8)
    rot(p, "body", 13, 9 * u, 3 * sn(4.0, t, 0.5))
    rot(p, "chest", 8, 7 * sn(4.0, t, -0.6), 0)
    rot(p, "neck", 12, 14 * sn(4.0, t, -0.9), 0)
    rot(p, "face_0", 6, 10 * sn(4.0, t, -1.3), 34 * keys((0, 1), (1.7, 1), (1.82, -1), (3.7, -1), (3.82, 1))(t))
    for i in range(1, 7):
        x, y, z = IDLE[i]
        rot(p, f"face_{i}", x(t * 1.5) * 0.5, y(t * 1.5) * 0.8, z(t * 1.5) * 0.4)
    jaws(p, 0.16)
    ribs(p, 0.0, heart(t, 2.0) * 0.6)
    if to is None:
        return p
    left, mid, right = to
    x, z, fore = [m + (r - l) / 2 * u + ((r + l) / 2 - m) * u * u for l, m, r in zip(left, mid, right)]
    arm(p, "l", x + 2 * sn(1.0, t), z, fore, 8)
    arm(p, "r", 14 + 4 * sn(4.0, t, 1), 4, -6 + 6 * sn(4.0, t), 4)
    fist(p, "l", -0.7)
    for i in range(4):
        rot(p, f"hand_l_f{i}", 16 * sn(1.0, t, i * 0.8), 0, 0)
        rot(p, f"hand_r_f{i}", 12 * sn(2.0, t, i * 0.9), 0, 0)
    return p


FLOOR = [lay(seek(t), "l", at, 8) for t, at in ((3.0, (30, 3, -96)), (0.0, (-14, 3, -116)), (1.0, (-54, 3, -92)))]
clips["seek"] = stage.shoot(4.0, lambda t: seek(t, FLOOR), fps=14)


# ------------------------------------------------------------------ gaits
def gait(L, stride, duty, phases, fps, lift, low, bob, lean, k, js, reach):
    def fn(t):
        p = pose()
        pos(p, "body", 2.6 * sn(L, t), low + bob * math.cos(TAU * 2 * t / L), 0)
        rot(p, "body", lean + k * 2.4 * sn(L / 2, t), k * 4 * sn(L, t, 0.3), k * 4 * sn(L, t))
        rot(p, "chest", 2 * k * sn(L / 2, t, 1), -k * 5 * sn(L, t, 0.3), 0)
        rot(p, "neck", -lean * 0.7 - 3 * k * sn(L / 2, t, 0.6), 0, 0)      # the great face stays level over all of it
        faces(p, t, js, 1.0, 0.4)
        rot(p, "hang", 0, 0, 12 * k * sn(L, t, 1.4))
        rot(p, "hang_2", 0, 0, 14 * k * sn(L, t, 0.6))
        jaws(p, 0, lambda i: 0.12 + 0.22 * (reach > 0.5) + 0.08 * sn(L / 2, t, i))
        ribs(p, 0.05 * k, sn(L / 2, t))
        for s, sx in SIDES:
            o = 0 if sx > 0 else math.pi
            arm(p, s, 40 * reach + 7 * k * sn(L, t, o), 8 * reach + 3 * sn(L, t, o), -36 * reach + 8 * k * sn(L, t, o - 0.8), -20 * reach + 8 * sn(L, t, o - 1.4))
            fist(p, s, -0.6 * reach)
        return p

    def feet(t, n):
        f, h = step_shape(t / L - phases[n], duty, lift)
        return 0, h, -stride * f, 1
    return stage.shoot(L, fn, fps=fps, feet=feet)


# front left, front right, back left, back right
WALK, RUN = (2.4, 54, 0.72), (0.96, 62, 0.54)
clips["walk"] = gait(*WALK, (0.0, 0.5, 0.75, 0.25), 16, 15, -3, 1.2, 4, 0.8, jolts(2.4, 71, 2, 0.8), 0.0)
clips["run"] = gait(*RUN, (0.0, 0.5, 0.56, 0.06), 28, 22, -11, 3.0, 12, 1.5, jolts(0.96, 91, 1, 0.5), 1.0)


# ------------------------------------------------------------------ blows. In the game a blow lands (n - 4) / 20 s into its clip.
def tense(t, a, b):
    """The whole of it trembles between a and b."""
    return math.sin(TAU * t / 0.07) * window(t, a, a + 0.1, b - 0.05, b)


def still(p, t, k=1.0, x=0.0, y=0.0, z=0.0):
    """All seven faces to the front, on you."""
    for i in FACES:
        q = rig.bones[f"face_{i}"].get("rotation", (0, 0, 0))
        rot(p, f"face_{i}", x * k, y * k, z * k - q[2] * 0.6 * k * (1 if i < 5 else 0))
    return p


# The grasp (2.0 s; it lands at 0.9 s, tick 22): one arm draws back over its shoulder, every finger open, and is out, longer than it can
# be; the hand closes on the ground there and comes back with what is in it.
GRAB = 0.9


def grasp(side):
    other = "r" if side == "l" else "l"
    sx = 1 if side == "l" else -1

    def fn(t, to=None):
        p = pose()
        back = ss(0.0, 0.42, t) * (1 - ss(0.72, 0.86, t))
        out = snap((0.70, 0.0), (GRAB, 1.0))(t) * (1 - ss(1.12, 1.62, t))
        shut = ss(GRAB, 1.0, t) * (1 - ss(1.6, 1.95, t))
        q = tense(t, 0.4, 0.74)
        pos(p, "body", 0, 4 * back - 15 * out, 9 * back - 20 * out)
        rot(p, "body", -8 * back + 15 * out + 0.4 * q, sx * (15 * back - 11 * out), -sx * 5 * back)
        rot(p, "chest", -5 * back + 9 * out, sx * (10 * back - 12 * out), 0)
        scl(p, f"arm_{side}", 1 - 0.1 * out, 1 + 0.30 * out, 1 - 0.1 * out)
        scl(p, f"fore_{side}", 1 - 0.12 * out, 1 + 0.42 * out, 1 - 0.12 * out)
        scl(p, f"hand_{side}", 1 + 0.25 * out, 1 - 0.18 * out, 1 + 0.25 * out)
        if to is None:
            return p
        x, z, fore = to
        arm(p, side, -24 * back + x * out, 14 * back + z * out, -46 * back + fore * out, -58 * back - 30 * out + 40 * shut * out)
        fist(p, side, -1.0 * back - 1.0 * out * (1 - shut) + 1.0 * shut)
        arm(p, other, -8 * back + 14 * out, 6 * out, 10 * out, 0)
        still(p, t, window(t, 0.1, 0.18, 1.6, 1.9))
        rot(p, "neck", 10 * back - 14 * out, 0, sx * 12 * window(t, 0.24, 0.3, 0.7, 0.8))
        jaws(p, 0.08 + 0.75 * out)
        ribs(p, 0.1 * out, out)
        return p
    to = lay(fn(GRAB), side, (-sx * 4, 2, -152), -30)
    return stage.shoot(2.0, lambda t: fn(t, to), loop=False, fps=24)


clips["grasp_l"], clips["grasp_r"] = grasp("l"), grasp("r")

# The groping (3.4 s; hands come down at 0.75, 1.45 and 2.35 s, ticks 19, 33 and 51): flat-handed, at wherever the noise was, the left,
# the right, and then both from as high as they go.
SLAPS = (0.75, 1.45, 2.35)


def grope(t, to=None):
    p = pose()

    def one(at, up_from):
        up = ss(up_from, at - 0.24, t) * (1 - snap((at - 0.2, 0), (at, 1))(t))
        dn = snap((at - 0.2, 0), (at, 1))(t) * (1 - ss(at + 0.2, at + 0.55, t))
        return up, dn
    l, r = one(SLAPS[0], 0.0), one(SLAPS[1], 0.7)
    both = one(SLAPS[2], 1.7)
    big = both[1]
    hit = max(l[1], r[1]) * 0.8 + big
    rise = max(l[0], r[0]) * 0.5 + both[0]
    pos(p, "body", 0, 6 * rise - 14 * hit, 5 * rise - 9 * hit)
    rot(p, "body", -9 * rise + 13 * hit, 0, 0)
    rot(p, "chest", -8 * both[0] + 8 * hit, 0, 0)
    for (up, dn), s, sx in ((l, "l", 1), (r, "r", -1)):
        rot(p, "body", 0, sx * (8 * up - 6 * dn), sx * -4 * dn)
        up, dn = max(up, both[0] * 1.25), max(dn, big)
        scl(p, f"fore_{s}", 1, 1 + 0.12 * up + 0.18 * dn, 1)
        if to is not None:
            x, z, fore = [a + (b - a) * big for a, b in zip(to[s], to[s + "2"])]
            arm(p, s, -18 * up + x * dn, 16 * up + z * dn, -84 * up + fore * dn, -52 * up + 24 * dn)
            fist(p, s, -1.0 * max(up, dn))
    if to is None:
        return p
    rot(p, "body", sum(shake(t, a + 0.02, 0.35, 2.2, 9) for a in SLAPS), 0, 0)
    rot(p, "neck", 12 * rise - 12 * hit, 0, 0)
    for n, a in enumerate(SLAPS):                                       # between the hands it listens: a snap of every face to the side
        w = window(t, a + 0.16, a + 0.22, a + 0.5, a + 0.56)
        for i in FACES:
            rot(p, f"face_{i}", 0, (18 if (i + n) % 2 else -18) * w, (22 if n % 2 else -22) * w)
    jaws(p, 0.1 + 0.55 * both[0] + 0.5 * big)
    ribs(p, 0.15 * big, rise)
    return p


PALMS = {"l": lay(grope(SLAPS[0]), "l", (-8, 2, -112), 24), "r": lay(grope(SLAPS[1]), "r", (8, 2, -112), 24),
         "l2": lay(grope(SLAPS[2]), "l", (-14, 2, -112), 24), "r2": lay(grope(SLAPS[2]), "r", (14, 2, -112), 24)}
clips["grope"] = stage.shoot(3.4, lambda t: grope(t, PALMS), loop=False, fps=20)


# The hush (3.4 s, held): it stops. Everything of it that hangs, hangs. The great face goes over onto its side, slowly, and the hands
# open wide by its heads, like ears. From 0.8 s on, whatever moves is heard.
def hush(t):
    p = pose()
    w = ss(0.0, 0.5, t)
    slow = t / 3.4
    pos(p, "body", 0, 9 * w, 4 * w)
    rot(p, "body", -7 * w, 0, 0)
    rot(p, "chest", -9 * w, 0, 0)
    rot(p, "neck", 6 * w, 0, 10 * slow)
    rot(p, "face_0", 0, 0, 30 * w + 62 * slow ** 1.3)
    for i in range(1, 7):
        rot(p, f"face_{i}", -6 * w, (-1) ** i * (10 * w + 10 * slow), (-1) ** i * (8 * w + 26 * slow))
    for s, sx in SIDES:
        arm(p, s, -16 * w, 16 * w, -50 * w, -46 * w, turn=20 * w)
        fist(p, s, -1.0 * w)
        for i in range(4):
            rot(p, f"hand_{s}_f{i}", 2.2 * math.sin(TAU * t / 0.09 + i) * w * slow, 0, 0)
    jaws(p, 0.05 * w)
    ribs(p, 0, -1.6 * w + (heart(t, 1.7) * 0.5 if t > 0.6 else 0))      # and its light sinks
    return p


clips["hush"] = stage.shoot(3.4, hush, loop="hold", fps=16)


def from_hush(p, w):
    """The end of the hush, w of it left: what comes after starts there."""
    if w <= 0:
        return p
    for bone, ch in hush(3.4).items():
        for c, v in ch.items():
            (scl if c == "scale" else pos if c == "position" else rot)(p, bone, *[1 + (x - 1) * w if c == "scale" else x * w for x in v])
    return p


# It heard (2.6 s; at 0.4 s, tick 12): every face is on you at once and every jaw drops past where a jaw ends.
def scream(t):
    p = from_hush(pose(), 1 - ss(0.0, 0.1, t))
    o = snap((0.12, 0), (0.4, 1))(t) * (1 - ss(1.9, 2.5, t))
    q = math.sin(TAU * t / 0.075) * o
    pos(p, "body", 0.8 * q, 6 * o, -14 * o)
    rot(p, "body", 7 * o, 0, 1.2 * q)
    rot(p, "chest", -14 * o, 0, 0)
    rot(p, "neck", -8 * o + 26 * bump(0.24, 0.1)(t), 0, 2 * q)
    scl(p, "neck", 1, 1 + 0.35 * o, 1)
    for i in FACES:
        rot(p, f"face_{i}", -10 * o + 1.6 * q, 0, (3 if i % 2 else -3) * q)
    jaws(p, 0, lambda i: (1.25 if i == 0 else 1.0) * o * (1 + 0.06 * math.sin(TAU * t / 0.075 + i)))
    ribs(p, 0.5 * o, 1.5 * o)
    for s, sx in SIDES:
        arm(p, s, -34 * o, 44 * o, -88 * o, -40 * o + 3 * q)
        fist(p, s, -1.2 * o)
    return p


clips["scream"] = stage.shoot(2.6, scream, loop=False, fps=26)


# Somebody is right under it (1.7 s): it heaves up on its four long arms, ribs spread, and drops on them; the ribs shut at 0.7 s.
def snap_shut(t):
    p = pose()
    up = window(t, 0.05, 0.5, 0.58, 0.68)
    down = snap((0.6, 0.0), (0.7, 1.0))(t) * (1 - ss(1.1, 1.6, t))
    q = math.sin(TAU * t / 0.08) * window(t, 0.7, 0.73, 0.9, 1.1)
    pos(p, "body", 0.7 * q, 15 * up - 27 * down, 0)
    rot(p, "body", -10 * up + 9 * down, 0, 1.5 * q)
    rot(p, "chest", -8 * up + 12 * down, 0, 0)
    rot(p, "neck", 20 * up + 34 * down, 0, 0)
    for i in FACES:
        rot(p, f"face_{i}", 14 * up + 8 * down, 0, 0)
    jaws(p, 0.7 * up + 0.2 * down)
    ribs(p, 0.6 * up, 1.6 * up)
    for s, sx in SIDES:
        arm(p, s, -20 * up + 46 * down, 30 * up - 8 * down, -34 * up - 30 * down, 10 * up + 30 * down)
        fist(p, s, -0.9 * up + 0.9 * down)
    return p


clips["snap"] = stage.shoot(1.7, snap_shut, loop=False, fps=26)


# It heard nothing, or far too much (5.0 s): all seven hands of whatever holds it up let go. It folds, its ribs fall open and the light
# lies bare between them; from 4.0 s it gathers itself up again.
def slump(t):
    p = from_hush(pose(), 1 - ss(0.0, 0.3, t))
    d = snap((0.12, 0.0), (0.62, 1.0))(t) * (1 - ss(3.9, 4.8, t))
    rib = ss(0.5, 0.75, t) * (1 - ss(4.0, 4.4, t))
    b = heart(t, 0.8)
    pos(p, "body", 0, -30 * d + 3 * bump(0.78, 0.12)(t) + 1.2 * sn(1.6, t) * d, -4 * d)
    rot(p, "body", -13 * d, 0, 5 * d + shake(t, 0.62, 0.6, 5, 4))
    rot(p, "chest", -9 * d + 2 * sn(1.6, t) * d, 0, 0)
    rot(p, "neck", 30 * d, 0, -22 * d + 5 * sn(1.6, t, 1) * d)
    for i in FACES:
        rot(p, f"face_{i}", 20 * d + 3 * sn(1.6, t, i) * d, 0, (26 if i % 2 else -22) * d)
    rot(p, "hang", 0, 0, 40 * d)
    jaws(p, 0, lambda i: (0.35 + 0.12 * sn(0.8, t, i)) * d)
    ribs(p, rib * (1 + 0.04 * sn(0.8, t)), 0.6 + b)
    for s, sx in SIDES:
        arm(p, s, 26 * d + 2 * sn(1.6, t) * d, 30 * d, -58 * d, 46 * d)
        fist(p, s, 0.3 * d)
    return p


clips["slump"] = stage.shoot(5.0, slump, loop=False, fps=16)

# Down into the sculk (1.5 s, held) and up again somewhere else (1.7 s; the jaws close at 0.55 s, tick 15).
DEEP = 150


def unbent(k, p):
    """From down there its arms go straight up: over the shoulder, and the elbow all but open."""
    d = -p.get("root", {}).get("position", (0, 0, 0))[1] / DEEP * (1 if PROP_IDS[k][1] == "l" else -1)
    return [0, -40 * d, -105 * d]


deep = Upright(rig, PROPS, GROUND, lags, stiff=0.002, limit=175, start=unbent)


def sinking(p, d, spread):
    """d: how far down it is, 0..1. Its four hands stay on the brink to the last (spread)."""
    pos(p, "root", 0, -DEEP * d, 0)
    for s, sx in SIDES:
        arm(p, s, -30 * spread, 10 * spread, -74 * spread, -30 * spread)
        fist(p, s, -1.0 * spread)
    return p


def brink(d_at, out_from, out_to):
    """The four hands hold the ground it goes through, until they too let go."""
    def feet(t, k):
        w = 1 - ss(out_from + 0.05 * k, out_to + 0.05 * k, t) if out_to > out_from else ss(out_to, out_from, t)
        d = d_at(t) * DEEP
        return 0, d * 0.94, 0, max(0, min(1, w)) * (1 if d < 74 else 0.0 if d > 110 else (110 - d) / 36)
    return feet


down_at = lambda t: ss(0.25, 1.35, t) ** 1.4


def sink(t):
    p = pose()
    sinking(p, down_at(t), ss(0.0, 0.4, t))
    rot(p, "body", 0, 24 * ss(0.2, 1.4, t), 0)
    rot(p, "neck", -14 * ss(0.1, 0.4, t), 0, 0)
    still(p, t, ss(0.0, 0.1, t))
    jaws(p, 0.2 * ss(0, 0.3, t))
    ribs(p, 0, -1 * ss(0, 0.6, t))
    return p


clips["sink"] = deep.shoot(1.5, sink, loop="hold", fps=18, feet=brink(down_at, 0.9, 1.1))

up_at = lambda t: 1 - snap((0.0, 0.0), (0.5, 1.0))(t) if t < 0.5 else 0.0


def rise(t):
    p = pose()
    d = up_at(t)
    sinking(p, d, 1 - ss(0.5, 1.2, t))
    top = window(t, 0.2, 0.42, 0.6, 1.4)
    pos(p, "body", 0, 24 * bump(0.55, 0.22)(t) - 8 * bump(0.95, 0.2)(t), 0)
    rot(p, "body", -16 * top + 6 * bump(0.95, 0.25)(t), 0, 0)
    rot(p, "neck", -20 * top + 18 * bump(0.62, 0.12)(t), 0, 0)
    still(p, t, 1 - ss(1.1, 1.6, t))
    jaws(p, 1.1 * window(t, 0.0, 0.05, 0.5, 0.56) + 0.3 * bump(0.8, 0.2)(t))
    ribs(p, 0.35 * top, 1.4 * top)
    return p


clips["rise"] = deep.shoot(1.7, rise, loop=False, fps=26, feet=lambda t, k: (0, 0, 0, ss(0.36, 0.5, t)))


# A face goes out (1.1 s): all of it is thrown to one side and the other six turn to look at the place.
def lose(t):
    p = pose()
    a = snap((0.0, 0), (0.12, 1))(t) * (1 - ss(0.5, 1.05, t))
    look = window(t, 0.32, 0.4, 0.8, 1.0)
    q = math.sin(TAU * t / 0.08) * a
    pos(p, "body", 7 * a, -6 * a, 8 * a)
    rot(p, "body", -8 * a, 12 * a, 8 * a + q)
    rot(p, "chest", 12 * a, 0, 0)
    rot(p, "neck", 22 * a - 6 * look, 0, -18 * a)
    for i in FACES:
        rot(p, f"face_{i}", 12 * look, (20 if i % 2 else -20) * look, 24 * a * (1 if i % 2 else -1))
    jaws(p, 0.7 * a)
    ribs(p, 0.25 * a, a)
    for s, sx in SIDES:
        arm(p, s, 30 * a, -10 * a, 30 * a, 40 * a)
        fist(p, s, 0.8 * a)
    return p


clips["lose"] = stage.shoot(1.1, lose, loop=False, fps=24)


# ------------------------------------------------------------------ its coming and its end
# Arrival (5.6 s): a hand. Another, too far from it to be of the same thing. Two more. They feel for the edge, take hold and haul, and what
# comes up between them has no eyes open. Then the faces light, one by one, and look about; and at 4.7 s they all find you.
def arrive_down(t):
    return keys((0, 1.0), (1.9, 0.93), (2.3, 0.70), (2.55, 0.72), (3.1, 0.34), (3.35, 0.37), (4.0, 0.0))(t)


def arrive(t):
    p = pose()
    d = arrive_down(t)
    pos(p, "root", 0, -DEEP * d, 0)
    limp = 1 - ss(3.3, 4.3, t)
    haul = bump(2.2, 0.25)(t) + bump(2.95, 0.3)(t) + bump(3.8, 0.3)(t)
    rot(p, "body", 12 * limp + 8 * haul, 6 * sn(1.5, t) * limp, 6 * bump(2.95, 0.4)(t) - 5 * bump(3.8, 0.4)(t))
    rot(p, "chest", 20 * limp, 0, 0)
    rot(p, "neck", 48 * limp - 10 * bump(4.72, 0.25)(t), 0, 26 * limp)
    find = snap((4.55, 0), (4.68, 1))(t) * (1 - ss(5.2, 5.6, t))
    for i in FACES:
        wake = 3.5 + 0.14 * ((i * 4) % 7)
        w = 1 - ss(wake, wake + 0.12, t)
        rot(p, f"face_{i}", 26 * w - 8 * find, (22 if i % 2 else -26) * window(t, wake + 0.1, wake + 0.18, 4.52, 4.6), (18 if i % 2 else -24) * w)
    jaws(p, 0.25 * limp + 0.95 * find)
    ribs(p, 0.35 * find, -1.5 * limp + 1.2 * find + heart(t))
    for s, sx in SIDES:
        arm(p, s, 34 * limp - 24 * find, 14 * limp + 26 * find, 34 * limp - 50 * find, 30 * limp - 30 * find)
        fist(p, s, 0.4 * limp - 1.0 * find)
    return p


def climbing(t, k):
    """Each hand comes up through the ground on its own, feels about, and takes hold."""
    t0 = (0.15, 0.75, 1.5, 1.25)[k]
    d = arrive_down(t) * DEEP
    up = snap((t0, 0), (t0 + 0.22, 1))(t)
    grope = window(t, t0 + 0.3, t0 + 0.45, 1.8, 1.95)
    lift = -46 * (1 - up) + 10 * up * (1 - ss(t0 + 0.35, t0 + 0.55, t)) + 5 * grope * max(0, sn(0.5, t, k))
    return 10 * grope * sn(0.8, t, k * 2), lift, 8 * grope * sn(1.1, t, k), 1


clips["arrive"] = deep.shoot(5.6, arrive, loop=False, fps=20, feet=climbing)


# Its end (6.0 s): the light in it goes wide, and is let go. Its arms give one after another. The great face, the last, comes slowly level,
# looks up at where the sky would be, and the whole of it goes down into the ground the way the First fade.
def death(t):
    p = pose()
    burst = bump(0.35, 0.3)(t)
    fold = ss(0.6, 1.5, t)
    calm = ss(2.0, 3.0, t)
    gone = ss(3.7, 5.8, t) ** 1.5
    pos(p, "root", 0, -112 * gone, 0)
    pos(p, "body", 0, 10 * burst - 37 * fold + 2.5 * bump(1.55, 0.15)(t), 0)
    q = math.sin(TAU * t / 0.08) * window(t, 0.05, 0.1, 0.6, 1.2)
    rot(p, "body", -18 * burst + 6 * fold, 0, 2 * q + 5 * bump(1.0, 0.3)(t) - 5 * bump(1.35, 0.3)(t))
    rot(p, "chest", -16 * burst + 10 * fold - 16 * calm, 0, q)
    rot(p, "neck", 34 * fold - 62 * calm, 0, -24 * fold * (1 - calm) - 9 * calm)
    rot(p, "neck_2", -12 * calm, 0, 0)
    rot(p, "face_0", 10 * fold - 34 * calm, 0, 20 * fold * (1 - calm) - 4 * calm)
    for i in range(1, 7):
        rot(p, f"face_{i}", 26 * fold, 0, (20 if i % 2 else -20) * fold)
    jaws(p, 0, lambda i: 1.1 * burst + (0.5 * fold if i else 0.4 * fold * (1 - calm)))
    ribs(p, 0.9 * ss(0.1, 0.4, t), 2.0 * burst + (1.2 * heart(t, 1.4) - 0.8 * ss(1.5, 3.6, t)) * (1 - gone))
    for s, sx in SIDES:
        a = ss(0.7 + 0.35 * (sx < 0), 1.4 + 0.35 * (sx < 0), t)
        up = calm * (1 if s == "l" else 0.25)
        arm(p, s, -30 * burst + 44 * a - 50 * up, 34 * burst + 18 * a, -70 * burst - 30 * a - 34 * up, 40 * a - 40 * up)   # one hand up after it
        fist(p, s, -1.0 * burst + 0.4 * a - 0.8 * up)
    return p


clips["death"] = stage.shoot(6.0, death, loop="hold", fps=18, feet=lambda t, k: (0, 112 * ss(3.7, 5.8, t) ** 1.5 * 0.9, 0, 1 - ss(4.3 + 0.15 * k, 4.9 + 0.15 * k, t)))


# ------------------------------------------------------------------ between
def count_body(p, w):
    pos(p, "body", 0, -14 * w, -4 * w)
    rot(p, "body", 9 * w, 0, 0)
    return p


CHIN = lay(base(1.0), "l", (4, 104, -46), 30, (30, -20, 0))
TILES = lay(count_body(pose(), 1.0), "r", (14, 3, -104), 20)


# One of its long hands comes over, takes the great face by the chin, and turns it. (4.4 s)
def turned(t):
    p = base(t % 6.0)
    w = window(t, 0.3, 1.0, 3.4, 4.1)
    tw = window(t, 1.4, 1.5, 2.2, 2.3) - 1.2 * window(t, 2.5, 2.58, 3.3, 3.5)
    x, z, fore = CHIN
    arm(p, "l", x * w, z * w, fore * w, 30 * w, turn=10 * tw)
    fist(p, "l", 0.3 * w)
    rot(p, "face_0", 0, 0, 46 * tw)
    rot(p, "neck_2", 0, 10 * tw, 16 * tw)
    rot(p, "hand_l", 0, 24 * tw, 0)
    return p


# All seven whisper: the jaws go, quick and small, and stop at one moment. (4.0 s)
def whisper(t):
    p = base(t % 6.0)
    w = window(t, 0.3, 0.5, 2.9, 2.92)
    jaws(p, 0, lambda i: 0.16 * w * abs(math.sin(TAU * t / (0.19 + 0.013 * i) + i)))
    for i in range(1, 7):
        rot(p, f"face_{i}", 0, (14 if i % 2 else -14) * w, 0)
    st = window(t, 2.92, 2.98, 3.6, 3.95)
    for i in FACES:
        rot(p, f"face_{i}", 0, 0, 22 * st)
    return p


# It walks its fingers over the ground, as if it counted. (4.2 s)
def count(t):
    w = window(t, 0.2, 0.8, 3.4, 4.0)
    p = count_body(base(t % 6.0), w)
    x, z, fore = TILES
    arm(p, "r", x * w, z * w, fore * w, 20 * w)
    for i in range(4):
        rot(p, f"hand_r_f{i}", (-10 + 30 * max(0, sn(0.8, t, -i * 1.2))) * w, 0, 0)
    rot(p, "neck", 12 * w, -14 * w, 14 * w)
    return p


clips["idle_turned"] = stage.shoot(4.4, turned, loop=False, fps=18)
clips["idle_whisper"] = stage.shoot(4.0, whisper, loop=False, fps=20)
clips["idle_count"] = stage.shoot(4.2, count, loop=False, fps=18)

# What it does about somebody who is no use to it (alive/antic). It bends the great face down to within a hand of theirs and turns it on its
# side, one way, then the other, and listens to them breathe. (5.0 s)
def bend(t):
    p = base(t % 6.0)
    w = window(t, 0.3, 1.5, 4.0, 4.8)
    pos(p, "body", 0, -20 * w, -10 * w)
    rot(p, "body", 17 * w, 0, 0)
    rot(p, "chest", 14 * w, 0, 0)
    rot(p, "neck", 34 * w, 0, 0)
    rot(p, "neck_2", 18 * w, 0, 0)
    rot(p, "face_0", -58 * w, 0, 52 * keys((1.7, 0), (1.8, 1), (2.8, 1), (2.9, -1), (3.8, -1), (3.95, 0))(t))
    jaws(p, 0.05 * w)
    for s, sx in SIDES:
        arm(p, s, 12 * w, 26 * w, -20 * w, 10 * w)
        fist(p, s, -0.7 * w)
    return p


# Its faces find them one after another, each a little later than the last, and then all look away at once. (4.5 s)
def regard(t):
    p = base(t % 6.0)
    for i in FACES:
        a = 0.4 + 0.26 * ((i * 3) % 7)
        w = window(t, a, a + 0.09, 3.3, 3.38)
        q = rig.bones[f"face_{i}"].get("rotation", (0, 0, 0))
        rot(p, f"face_{i}", 10 * w, (0 if i == 5 else -q[1] * 0.0) * w, -q[2] * 0.8 * w)
        rot(p, f"jaw_{i}", 9 * bump(a + 0.2, 0.15)(t), 0, 0)
    gone = window(t, 3.32, 3.42, 4.0, 4.4)
    for i in FACES:
        rot(p, f"face_{i}", 0, (46 if i % 2 else -46) * gone, 0)
    rot(p, "neck", 8 * window(t, 0.4, 2.2, 3.3, 3.5), 24 * gone, 0)
    return p


clips["bend"] = stage.shoot(5.0, bend, loop=False, fps=18)
clips["regard"] = stage.shoot(4.5, regard, loop=False, fps=20)

for name, g in (("walk", WALK), ("run", RUN)):
    print(name, round(speed_bps(g[0], g[2], g[1]), 2), "blocks/s")
write(M, hand_over(clips))


# ------------------------------------------------------------------ one hand, out of the ground (2.0 s; it closes at 0.8 s, tick 16)
def grab(t):
    p = pose()
    up = ss(0.0, 0.16, t) * 0.36 + ss(0.42, 0.66, t) * 0.64                # the fingertips, feeling about; then all of it
    shut = snap((0.62, 0.0), (0.8, 1.0))(t)
    down = ss(1.35, 1.95, t)
    pos(p, "root", 0, -40 * (1 - up) - 46 * down + 2 * bump(0.86, 0.08)(t), 0)
    q = math.sin(TAU * t / 0.09) * window(t, 0.84, 0.88, 1.2, 1.3)
    rot(p, "palm", 1.5 * q, 0, 2.5 * q)
    for i in range(5):
        feel = window(t, 0.08, 0.16, 0.46, 0.56)
        rot(p, f"finger_{i}", -4 * (1 - shut) + 40 * shut + 12 * feel * math.sin(TAU * t / 0.31 + i * 1.9), 0, 0)
        rot(p, f"finger_{i}_tip", -8 * (1 - shut) + 62 * shut + 16 * feel * math.sin(TAU * t / 0.31 + i * 1.9 - 0.9), 0, 0)
    return p


write("gathered_hand", {"grab": clip(2.0, grab, loop="hold", steps=48)})
