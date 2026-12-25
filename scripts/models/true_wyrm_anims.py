#!/usr/bin/env python3
"""The True Wyrm, what its head does (2026-12-25). Its body is not in the clips: that goes where its head has been (boss/WyrmTrail).

It is old and very large: nothing about it hurries but its jaws. They come open slowly, wider than seems right, and shut at once.
What streams from its head (blades, whiskers, barbels) lies back when it is at peace and spreads when it is not.

Run after true_wyrm.py: python3 scripts/models/true_wyrm_anims.py. TrueWyrm.java wires the clips; +X is nose down, so a jaw opens at +X
and the blades of its crest lift with it.
"""
import math

from animcheck import Rig
from animlib import TAU, bump, hand_over, write
from bosskit import Stage, shake, snap
from posekit import pos, pose, rot, scl, ss, window

M = "true_wyrm"
rig = Rig(M)
stage = Stage(rig)
SIDES = (("left", 1), ("right", -1))


def stream(p, t, length, waves=1, wide=1.0, spread=0.0, back=0.0):
    """Its feelers ripple in the wind of its going, each length later than the one before; spread: how far they stand off."""
    for side, sx in SIDES:
        for name, amp, late, n in (("whisker", 9, 0.9, waves), ("barbel", 7, 0.7, waves + 1)):
            for k, tail in enumerate(("", "_2", "_3")):
                a = TAU * (n * t / length) - late * k + (0.6 if sx > 0 else 0)
                w = wide * amp * (0.7 + 0.35 * k)
                rot(p, f"{name}_{side}{tail}", w * math.sin(a) - spread * (9 if k == 0 else 3), sx * (0.7 * w * math.sin(a - 1.3) + back * (16 if k == 0 else 5) - spread * (15 if k == 0 else 7)), 0)


def bristle(p, k, t=0.0, tremble=0.0):
    """The blades of its head stand up (k 1), or lie flat along it (k below 0)."""
    q = tremble * math.sin(TAU * t / 0.085)
    rot(p, "crest_head", 26 * k + 2.4 * q, 0, 0)
    for side, sx in SIDES:
        rot(p, "frill_" + side, 5 * k, -sx * (24 * k + 2.6 * q), 0)
        rot(p, "brow_" + side, 8 * k, 0, sx * 5 * k)


def breath(p, t, length, n=2):
    a = math.sin(TAU * n * t / length)
    rot(p, "crest_head", -2.2 * a - 1.5, 0, 0)
    for side, sx in SIDES:
        rot(p, "frill_" + side, 0, -sx * (3.5 * math.sin(TAU * n * t / length - 0.5) + 1.5), 0)
    rot(p, "jaw", 1.6 + 1.4 * a, 0, 0)
    rot(p, "head", 1.6 * math.sin(TAU * t / length), 2.2 * math.sin(TAU * t / length + 1), 2.5 * math.sin(TAU * t / length + 2))


def tongue(p, up, y=0.0, z=0.0):
    """Never down through its own jaw."""
    rot(p, "tongue", -max(0.0, up), y, z)


def lids(p, k):
    for side, _ in SIDES:
        scl(p, "eye_" + side, 1, 1 - 0.86 * k, 1)


def swim(t):
    p = pose()
    breath(p, t, 7.0)
    stream(p, t, 7.0, 3)
    lids(p, bump(2.3, 0.14)(t) + bump(5.6, 0.14)(t))
    return p


def gape(t):
    """Coming: jaws as wide as they go, everything on it laid back by its own speed."""
    p = pose()
    q = math.sin(TAU * 4 * t / 1.2)
    rot(p, "jaw", 47 + 2.2 * q, 0, 1.2 * math.sin(TAU * 3 * t / 1.2))
    rot(p, "head", -13 + 0.8 * q, 0, 1.4 * math.sin(TAU * 2 * t / 1.2))
    tongue(p, 5 + 5 * math.sin(TAU * 3 * t / 1.2), 6 * math.sin(TAU * 2 * t / 1.2), 0)
    bristle(p, 0.25 + 0.05 * q)
    stream(p, t, 1.2, 2, 0.8, back=1.0)
    lids(p, 0.25)
    return p


def breathe(t):
    """The breath goes out of it, and pushes its head back as it does."""
    p = pose()
    q = math.sin(TAU * 9 * t / 1.6)
    rot(p, "jaw", 38 + 2.6 * q, 0, 0)
    rot(p, "head", -9 + 0.9 * q, 0.8 * math.sin(TAU * 7 * t / 1.6), 0.8 * math.sin(TAU * 5 * t / 1.6))
    pos(p, "head", 0, 0, 5 + 1.2 * q)
    tongue(p, 12 + 7 * math.sin(TAU * 6 * t / 1.6), 0, 0)
    bristle(p, 0.55 + 0.08 * math.sin(TAU * 8 * t / 1.6))
    stream(p, t, 1.6, 3, 1.1, back=0.7)
    lids(p, 0.4)
    return p


def over(fn, length, into=0.25, out=0.3):
    """Laid over the swimming: in and out of the resting pose at its ends."""
    def f(t):
        p, k = fn(t), min(ss(0, into, t), 1 - ss(length - out, length, t))
        for ch in p.values():
            for name, v in ch.items():
                ch[name] = [1 + (x - 1) * k for x in v] if name == "scale" else [x * k for x in v]
        return p
    return f


def swallow(t):
    """It has seen the light: slowly wider, and then shut on it (1.5 s), and its throat takes it down."""
    p = pose()
    wide = ss(0.1, 1.25, t)
    shut = snap((1.38, 0.0), (1.5, 1.0))(t)
    down = window(t, 1.6, 1.75, 2.1, 2.5)
    rot(p, "jaw", 50 * wide * (1 - shut) - 3 * bump(1.55, 0.08)(t), 0, 0)
    rot(p, "head", -20 * wide * (1 - shut) + 14 * shut * (1 - ss(1.6, 2.4, t)) - 9 * down + shake(t, 1.5, 0.4, 2.5, 13), 0, shake(t, 1.5, 0.4, 3, 11))
    tongue(p, 18 * wide * (1 - shut), 0, 0)
    bristle(p, 0.4 * wide * (1 - shut) + 0.9 * window(t, 1.5, 1.58, 1.9, 2.6))
    stream(p, t, 2.8, 2, 1, spread=0.5 * wide)
    lids(p, window(t, 1.46, 1.52, 2.0, 2.2))
    return p


def roar(t):
    """The warning: its head comes back, everything on it stands up from the brow on, and the jaws go down and stay down (1.2 s)."""
    p = pose()
    back, out = ss(0.0, 0.34, t), ss(0.34, 0.62, t)
    q = math.sin(TAU * t / 0.075) * window(t, 0.5, 0.62, 1.25, 1.5)
    rot(p, "head", 15 * back - 31 * out + 1.2 * q, 0, 1.6 * math.sin(TAU * t / 0.11) * out)
    pos(p, "head", 0, 0, 9 * back - 13 * out)
    rot(p, "jaw", 6 * back + 44 * out + 2 * q, 0, 0)
    tongue(p, 16 * out + 5 * q, 0, 0)
    bristle(p, 0.15 * back + 1.05 * ss(0.3, 0.7, t), t, 0.6 * out)
    stream(p, t, 1.6, 2, 1.2, spread=1.1 * out)
    lids(p, -0.1 * out)
    return p


def snapping(t):
    p = pose()
    shut = snap((0.04, 0.0), (0.12, 1.0))(t)
    rot(p, "jaw", 46 * (1 - shut) + 5 * bump(0.24, 0.08)(t), 0, 0)
    rot(p, "head", -13 + 27 * shut * (1 - ss(0.2, 0.6, t)) + shake(t, 0.12, 0.4, 5, 12), shake(t, 0.12, 0.45, 9, 7), 0)
    bristle(p, 0.6 * window(t, 0.1, 0.16, 0.3, 0.6))
    stream(p, t, 0.8, 1, 1.4)
    return p


def inhale(t):
    """1.4 s of drawing in: the head comes back and down on its neck, the blades of its cheeks open like gills, the jaws a hand's width."""
    p = pose()
    k = ss(0.05, 1.25, t)
    q = math.sin(TAU * t / 0.1) * k
    rot(p, "head", 13 * k + 0.7 * q, 0, 0)
    pos(p, "head", 0, 3 * k, 14 * k)
    rot(p, "jaw", 15 * ss(0.1, 0.5, t) + 3 * k + 0.8 * q, 0, 0)
    bristle(p, 0.9 * k, t, 0.35 * k)
    for side, sx in SIDES:
        rot(p, "frill_" + side, 0, -sx * 13 * k, 0)
    stream(p, t, 1.7, 2, 0.8, spread=-0.4 * k)
    lids(p, 0.5 * k)
    return p


def rattle(t):
    """Somebody is on its back. It looks round for them, and everything on it rattles."""
    p = pose()
    k = window(t, 0.08, 0.3, 1.15, 1.6)
    q = math.sin(TAU * t / 0.07)
    rot(p, "head", -7 * k + 0.8 * q * k, 19 * k * math.sin(TAU * t / 1.6 * 0.9), 9 * k * math.sin(TAU * t / 0.8) + 1.5 * q * k)
    rot(p, "jaw", 13 * k + 6 * k * abs(math.sin(TAU * t / 0.32)), 0, 0)
    bristle(p, 1.0 * k, t, 1.0 * k)
    stream(p, t, 1.8, 3, 1.5, spread=0.6 * k)
    return p


def writhe(t):
    """A star of it has gone out."""
    p = pose()
    k = window(t, 0.0, 0.12, 2.5, 3.3)
    q = math.sin(TAU * t / 0.08)
    rot(p, "head", k * (-24 + 15 * math.sin(TAU * t / 1.1)) + 1.4 * q * k, k * 27 * math.sin(TAU * t / 0.86), k * 24 * math.sin(TAU * t / 1.3 + 0.6))
    rot(p, "jaw", k * (39 + 11 * math.sin(TAU * t / 0.52)) + 2 * q * k, 0, k * 5 * math.sin(TAU * t / 0.7))
    tongue(p, k * (10 + 14 * math.sin(TAU * t / 0.45)), k * 11 * math.sin(TAU * t / 0.6), 0)
    bristle(p, k * (0.7 + 0.35 * math.sin(TAU * t / 0.6)), t, 0.8 * k)
    stream(p, t, 3.4, 6, 1.8, spread=0.5 * k)
    lids(p, 0.7 * window(t, 0.0, 0.06, 0.5, 0.9))
    return p


def death(t):
    """It screams once, turns its face up, and what stood on it lies down, a blade at a time. Its jaws come to rest open."""
    p = pose()
    cry, still = window(t, 0.0, 0.25, 1.3, 2.4), ss(1.2, 4.6, t)
    q = math.sin(TAU * t / 0.09) * cry
    rot(p, "head", -26 * cry - 21 * still + q, 9 * cry * math.sin(TAU * t / 1.4), 13 * still * ss(3, 6, t))
    rot(p, "jaw", 45 * cry + 13 * still + 2 * q, 0, 0)
    tongue(p, 9 * cry + 6 * still, 0, 9 * still)
    bristle(p, 0.9 * cry - 0.35 * still, t, 0.6 * cry)
    calm = 1 - 0.75 * still
    stream(p, t, 7.4, 5, 1.2 * calm, spread=-0.5 * still)
    lids(p, 0.55 * ss(3.4, 5.2, t) + 0.45 * ss(5.6, 6.6, t))
    return p


def regard(t):
    """One great eye comes round to you, and stays on you."""
    p = pose()
    k = window(t, 0.2, 1.3, 3.4, 4.5)
    breath(p, t, 5.0, 1)
    rot(p, "head", 4 * k, 24 * k, 17 * k)
    rot(p, "jaw", 3 * bump(2.4, 0.5)(t), 0, 0)
    bristle(p, 0.16 * k)
    stream(p, t, 5.0, 2)
    lids(p, bump(1.9, 0.18)(t) + bump(3.1, 0.12)(t))
    return p


def yawn(t):
    """The widest thing in the End."""
    p = pose()
    k = window(t, 0.5, 2.0, 2.9, 3.5)
    breath(p, t, 5.2, 1)
    rot(p, "head", 9 * window(t, 0.1, 0.6, 0.9, 1.5) - 27 * k, 0, 7 * k * math.sin(TAU * t / 5.2))
    rot(p, "jaw", 49 * k + 2 * k * math.sin(TAU * t / 0.3), 0, 4 * math.sin(TAU * t / 1.1) * window(t, 3.3, 3.6, 4.4, 4.9))
    tongue(p, 22 * k * math.sin(TAU * (t - 1.2) / 3.0), 0, 0)
    bristle(p, 0.5 * k)
    stream(p, t, 5.2, 2, 1, spread=0.6 * k)
    lids(p, 0.9 * window(t, 1.2, 1.8, 3.0, 3.6) + bump(4.3, 0.12)(t))
    return p


clips = {
    "swim": stage.shoot(7.0, swim, fps=8),
    "gape": stage.shoot(1.2, gape, fps=30),
    "breathe": stage.shoot(1.6, breathe, fps=40),
    "death": stage.shoot(7.4, death, loop="hold", fps=16),
    "swallow": stage.shoot(2.8, over(swallow, 2.8), loop=False, fps=24),
    "roar": stage.shoot(1.5, over(roar, 1.5, 0.05, 0.22), loop=False, fps=36),
    "snap": stage.shoot(0.8, over(snapping, 0.8, 0.02), loop=False, fps=36),
    "inhale": stage.shoot(1.7, over(inhale, 1.7, 0.05, 0.22), loop=False, fps=28),
    "rattle": stage.shoot(1.8, over(rattle, 1.8, 0.1), loop=False, fps=36),
    "writhe": stage.shoot(3.4, over(writhe, 3.4, 0.05), loop=False, fps=32),
    "regard": stage.shoot(5.0, over(regard, 5.0), loop=False, fps=14),
    "yawn": stage.shoot(5.2, over(yawn, 5.2), loop=False, fps=16),
}
write(M, hand_over(clips, "swim"))
