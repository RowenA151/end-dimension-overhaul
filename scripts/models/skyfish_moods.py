#!/usr/bin/env python3
"""The Skyray's and the Moonfish's small moments: perk, look_up, greet and play, over the first pose of their glide
(moments.Moments), and the two's other idles (skim, shiver; blow, tumble, lap, dizzy) and its death (Rowen 2026-12-22: "more
whimsical"). They hang in the air, so they have the whole of it to play in.

skyray.py and moonfish.py write their animation files afresh: run this after either of them.
    python3 scripts/models/skyfish_moods.py
Directions in the JSON: +X nose-down, a left wing's or fin's -Z (a right one's +Z) lifts it, +x toward the creature's left.
"""
import math

from animlib import TAU, bump, write
from clipends import unwind
from moments import Moments, arc, snap
from posekit import clip, merge, pos, rot, scl, settle, ss, sst, window

LR = (("l", 1), ("r", -1))


def spring(t, t0, amp=1.0, freq=2.6, decay=4.0):
    """A wobble after t0 that dies away."""
    return settle(t, t0, amp, freq, decay)


# ================================================================ the Skyray
def wing(p, s, root=0.0, mid=0.0, tip=0.0, sweep=0.0):
    """One wing, or both (s None): degrees up at each of its three joints, sweep forward."""
    for n, k in LR:
        if s in (None, n):
            rot(p, f"wing_{n}", 0, k * sweep, -k * root)
            rot(p, f"wing_{n}_mid", 0, k * sweep * 0.5, -k * mid)
            rot(p, f"wing_{n}_tip", 0, k * sweep * 0.5, -k * tip)


def beat(fn, t, lag=0.07):
    """fn(t) running out along the wing: (root, mid, tip)."""
    return fn(t), fn(t - lag), fn(t - 2 * lag)


def tail(p, fn, t, x=0.0, y=0.0, lag=0.06):
    for i, k in enumerate((0.5, 0.8, 1.1, 1.3)):
        v = fn(t - lag * (i + 1))
        rot(p, f"tail_{i + 1}", x * k * v, y * k * v, 0)


def horns(p, x=0.0, open_=0.0):
    for n, k in LR:
        rot(p, f"horn_{n}", x, -k * open_, 0)
        rot(p, f"horn_{n}_tip", 1.3 * x, -k * 0.7 * open_, 0)


def ray_perk(t):
    """Wings up and hard, horns spread, head up, tail out like a rod: a held breath. Then the wings come down on it."""
    p = {}
    off = lambda t0: 1 - sst(t0, t0 + 0.2, t)
    a, b = snap(t, 0.02, 0.06, 0.25) * off(0.4), snap(t, 0.04, 0.08, 0.2) * off(0.38)
    rot(p, "head", -20 * a, -13 * a, -6 * a)
    horns(p, -13 * a, 21 * a)
    rot(p, "body", -8 * b, 0, -5 * b)
    pos(p, "body", 0, 1.3 * b, 0)
    w = lambda u: snap(u, 0.03, 0.07, 0.25) * (1 - sst(0.36, 0.56, u))
    r, m, i = beat(w, t, 0.022)
    wing(p, None, 25 * r, 13 * m, 17 * i, 7 * r)
    tail(p, w, t, -7, 0, 0.012)
    for n, k in LR:
        rot(p, f"pelvic_{n}", 0, 0, -k * 22 * b)
    return p


def ray_look_up(t):
    """It lets itself sink and tips up on its tail, face to the sky, wings cupped under it; slides sideways under what it
    watches, rolling to keep an eye on it; and drops level with one soft beat."""
    p = {}
    up = sst(0.05, 0.7, t) * (1 - sst(1.85, 2.35, t))
    sink = sst(0.0, 0.7, t) * (1 - sst(1.9, 2.42, t))
    x = sst(0.2, 0.75, t) - 2 * sst(0.95, 1.75, t) + sst(1.95, 2.4, t)  # what it watches: its left, then its right
    land = bump(2.12, 0.24)
    pos(p, "body", 1.2 * x, -1.6 * sink + 0.7 * land(t), 0)
    rot(p, "body", -34 * up, -9 * x, -11 * x)
    rot(p, "head", -21 * up, -13 * x, 0)
    horns(p, -8 * up, 10 * up + 3 * up * math.sin(TAU * t / 0.8))
    cup = lambda u: sst(0.08, 0.75, u) * (1 - sst(1.8, 2.15, u))
    r, m, i = beat(cup, t)
    slow = math.sin(TAU * t / 1.25) * up
    wing(p, None, 7 * r + 6 * slow - 15 * land(t), 15 * m - 13 * land(t - 0.06), 17 * i + 6 * math.sin(TAU * t / 1.25 - 0.9) * up - 12 * land(t - 0.12), 5 * r)
    tail(p, cup, t, 9, 0)
    tail(p, lambda u: sst(0.2, 0.75, u) - 2 * sst(0.95, 1.75, u) + sst(1.95, 2.25, u), t, 0, 7)
    return p


def ray_greet(t):
    """It rears so the pale of its belly flashes at the other, dips one wing right down to it and waves its tip twice,
    and lets the tail crack once behind."""
    p = {}
    rear = sst(0.0, 0.26, t) * (1 - sst(0.8, 1.17, t))
    dip = sst(0.12, 0.36, t) * (1 - sst(0.82, 1.12, t))
    rot(p, "body", -36 * rear + 7 * bump(0.98, 0.18)(t), 0, 26 * dip)
    pos(p, "body", 0, 1.8 * rear, 0.6 * rear)
    rot(p, "head", 20 * rear, 6 * dip, -14 * dip)
    horns(p, 10 * rear, 13 * window(t, 0.2, 0.4, 0.7, 0.95))
    w = window(t, 0.32, 0.42, 0.78, 0.94)
    v = lambda u: math.sin(TAU * (u - 0.34) / 0.24) * window(u, 0.32, 0.42, 0.78, 0.95)
    r, m, i = beat(v, t, 0.045)
    wing(p, "r", 11 * dip + 7 * r, 8 * w + 19 * m, 8 * w + 27 * i, 5 * dip)
    wing(p, "l", 14 * dip, 7 * dip, 9 * dip)
    tail(p, lambda u: bump(0.62, 0.2)(u) - 0.5 * bump(0.86, 0.16)(u), t, 6, 21, 0.05)
    return p


def ray_play(t):
    """It gathers, wings cocked, and throws itself up and over: a full roll on its own length with the wings wrapped in,
    then flings them wide, claps them twice under it on the way down and shakes its tail out."""
    p = {}
    crouch = window(t, 0.0, 0.2, 0.26, 0.44)
    fly = arc(t, 0.28, 1.36) ** 0.9
    u = sst(0.34, 1.02, t)
    wrap = window(t, 0.34, 0.5, 0.78, 0.98)
    wide = snap(t, 0.93, 0.13, 0.3) * (1 - sst(1.2, 1.42, t))
    pos(p, "body", 1.8 * math.sin(TAU * u) * (1 - u), -1.8 * crouch + 7.5 * fly, 1.3 * crouch - 2.6 * fly)
    rot(p, "body", 13 * crouch - 25 * window(t, 0.3, 0.46, 0.66, 1.0) + 17 * window(t, 0.95, 1.12, 1.22, 1.46), 0, 360 * u)
    rot(p, "head", -11 * crouch + 9 * wrap, 0, 7 * spring(t, 1.5, 1, 4, 5))
    horns(p, 11 * wrap - 13 * wide, 17 * wide + 6 * crouch)
    clap = lambda q: math.sin(TAU * (q - 1.3) / 0.3) * window(q, 1.3, 1.38, 1.74, 1.93)
    r, m, i = beat(lambda q: window(q, 0.02, 0.2, 0.25, 0.4), t, 0.03)
    c = beat(clap, t, 0.05)
    wing(p, None, 27 * r - 56 * wrap + 17 * wide - 19 * c[0], 17 * m - 40 * wrap + 11 * wide - 17 * c[1], 18 * i - 28 * wrap + 15 * wide - 21 * c[2], 5 * wide)
    tail(p, lambda q: window(q, 0.05, 0.22, 0.28, 0.42) - 1.4 * window(q, 0.42, 0.62, 0.86, 1.1) + 0.9 * bump(1.32, 0.2)(q), t, -11, 0)
    tail(p, lambda q: math.sin(TAU * u) * (1 - u) + spring(q, 1.42, 1.0, 3.2, 4.2) * (1 - ss(1.75, 1.95, q)), t, 0, 17)
    return p


def ray_skim(t):
    """It lies right over on one wingtip as if to trail it in water, holds it there while the low tip feathers, and swings
    back through level to the other side before it settles."""
    p = {}
    lie = sst(0.15, 0.9, t) * (1 - sst(2.5, 3.2, t)) - 0.4 * bump(3.35, 0.4)(t)
    held = window(t, 0.8, 1.2, 2.3, 2.7)
    feather = lambda u: math.sin(TAU * u / 0.42) * window(u, 0.9, 1.3, 2.2, 2.6)
    rot(p, "body", 5 * held, 9 * lie, 58 * lie)
    pos(p, "body", -2.0 * lie, -1.6 * held, 0)
    wing(p, "l", 15 * lie, 9 * lie, 7 * lie, -5 * lie)
    r, m, i = beat(feather, t)
    wing(p, "r", -11 * lie + 2 * r, -8 * lie + 7 * m, 13 * held + 17 * i, 9 * lie)
    rot(p, "head", -9 * held, -13 * held, -26 * lie)
    horns(p, 7 * held, 9 * held)
    tail(p, lambda u: sst(0.2, 1.0, u) * (1 - sst(2.5, 3.1, u)) - 0.5 * bump(3.3, 0.35)(u), t, 0, 15, 0.09)
    tail(p, lambda u: math.sin(TAU * u / 1.1) * window(u, 0.8, 1.2, 2.3, 2.8), t, 5, 0, 0.12)
    return p


def ray_shiver(t):
    """An itch: it hunches, a shiver runs from its horns down its back and out along both wings to the tips, the tail gets the
    last of it as a crack, and it stretches its wings flat and wide."""
    p = {}
    hunch = window(t, 0.05, 0.4, 0.6, 0.95)
    shiver = lambda u: math.sin(TAU * u / 0.14) * window(u, 0.5, 0.62, 1.15, 1.35)
    wide = window(t, 1.55, 2.0, 2.5, 3.1)
    rot(p, "body", 11 * hunch - 7 * wide, 0, 6 * shiver(t - 0.06))
    pos(p, "body", 0, -1.0 * hunch + 0.8 * wide, 0)
    rot(p, "head", 15 * hunch - 9 * wide, 8 * shiver(t), 7 * shiver(t))
    horns(p, 11 * hunch + 9 * shiver(t), -9 * hunch + 23 * wide)
    r, m, i = beat(shiver, t, 0.09)
    for s, k in LR:  # the two wings a half-beat apart, so it runs across it
        wing(p, s, 16 * hunch + 5 * k * r + 5 * wide, 11 * hunch + 9 * k * m - 9 * wide, 9 * hunch + 15 * k * i - 9 * wide, -9 * hunch + 11 * wide)
    rot(p, "dorsal", 0, 0, 13 * shiver(t - 0.12))
    tail(p, lambda u: spring(u, 1.25, 1, 2.6, 3) * (1 - ss(2.2, 2.6, u)), t, 0, 30, 0.05)
    tail(p, lambda u: window(u, 0.05, 0.4, 0.6, 0.9), t, -9, 0, 0.04)
    return p


# ================================================================ the Moonfish
def swell(p, s, x=0.0, y=0.0):
    """Its film blown out by s (0.2 is a fifth) and squashed: x wider, y taller; everything pressed to it rides along."""
    sx, sy, sz = 1 + s + x, 1 + s + y, 1 + 0.85 * s + 0.6 * x
    scl(p, "film", sx, sy, sz)
    for n, k in LR:
        pos(p, f"eye_{n}", k * 3.6 * (sx - 1), 0.9 * (sy - 1), -3.0 * (sz - 1))
        pos(p, f"fin_{n}", k * 4.3 * (sx - 1), -0.8 * (sy - 1), 0)
    pos(p, "crest", 0, 5 * (sy - 1), 0)
    pos(p, "keel", 0, -5 * (sy - 1), 0)
    pos(p, "mouth", 0, 0, -5.2 * (sz - 1))
    pos(p, "tail", 0, 0, 5.2 * (sz - 1))


def eyes(p, e, y=0.0):
    for n, _ in LR:
        scl(p, f"eye_{n}", 1 + e, 1 + e + y, 1 + e)


def fins(p, z, y=0.0, left=1.0, right=1.0):
    """Raised (z) and swept back (y)."""
    for (n, k), a in zip(LR, (left, right)):
        rot(p, f"fin_{n}", 0, -k * y * a, -k * z * a)


def streamers(p, fn, t, x=0.0, y=0.0, part=0.0, lag=0.08):
    """The tail and its two streamers after it; part: the upper up and the lower down."""
    rot(p, "tail", 0.6 * x * fn(t), 0.6 * y * fn(t), 0)
    for n, s in (("u", 1), ("d", -1)):
        rot(p, f"streamer_{n}", x * fn(t - lag) + s * part * fn(t - lag), y * fn(t - lag), 0)
        rot(p, f"streamer_{n}_tip", 1.4 * x * fn(t - 2 * lag) + 0.6 * s * part * fn(t - 2 * lag), 1.4 * y * fn(t - 2 * lag), 0)


def moon_perk(t):
    """Its film draws in tight, its eyes stand out of it, its mouth shuts to a point and every fin goes up."""
    p = {}
    off = lambda t0: 1 - sst(t0, t0 + 0.18, t)
    a = snap(t, 0.02, 0.05, 0.3) * off(0.4)
    swell(p, -0.07 * a, -0.05 * a, 0.10 * a + 0.05 * spring(t, 0.42, 1, 5, 9))
    e = snap(t, 0.03, 0.05, 0.3) * off(0.4)
    eyes(p, 0.32 * e)
    for n, k in LR:
        pos(p, f"eye_{n}", k * 0.5 * e, 0.3 * e, -0.4 * e)
    scl(p, "mouth", 1 - 0.4 * a, 1 - 0.45 * a, 1)
    scl(p, "heart", 1 + 0.45 * a, 1 + 0.45 * a, 1 + 0.45 * a)
    fins(p, 38 * snap(t, 0.04, 0.06, 0.25) * off(0.4), -8 * a)
    rot(p, "body", -9 * a, -17 * a, -7 * a)
    pos(p, "body", 0, 1.1 * a, 0)
    rot(p, "crest", -9 * a, 0, 0)
    pos(p, "crest", 0, 0.5 * a, 0)
    streamers(p, lambda u: snap(u, 0.04, 0.06, 0.3) * (1 - sst(0.34, 0.46, u)), t, 0, 0, 17, 0.015)
    return p


def moon_look_up(t):
    """It loses a little air and sinks, rolls back until both eyes are on the sky, mouth falling round, and turns under
    what goes over; then rights itself and bobs like a float."""
    p = {}
    up = sst(0.08, 0.72, t) * (1 - sst(1.8, 2.25, t))
    sink = sst(0.0, 0.6, t) * (1 - sst(1.75, 2.3, t))
    x = sst(0.2, 0.75, t) - 2 * sst(0.95, 1.7, t) + sst(1.85, 2.3, t)
    bob = spring(t, 2.08, 1, 2.2, 5) * (1 - ss(2.3, 2.5, t))
    pos(p, "body", 0, -2.0 * sink + 1.2 * bob, 0.8 * up)
    rot(p, "body", -47 * up + 5 * bob, -24 * x, 6 * x)
    swell(p, -0.05 * sink, 0.05 * sink - 0.04 * bob, -0.05 * sink + 0.05 * bob)
    eyes(p, 0.16 * up)
    scl(p, "mouth", 1 + 0.35 * up, 1 + 0.55 * up, 1)
    paddle = math.sin(TAU * t / 0.42) * up
    fins(p, 15 * up + 15 * paddle, 0, 1, 0.8)
    rot(p, "crest", 0, 0, -9 * x)
    rot(p, "keel", 0, 0, -9 * x)
    streamers(p, lambda u: sst(0.15, 0.8, u) * (1 - sst(1.7, 2.1, u)), t, 13, 0, 4)
    streamers(p, lambda u: sst(0.2, 0.75, u) - 2 * sst(0.95, 1.7, u) + sst(1.85, 2.2, u), t, 0, 15)
    return p


def moon_greet(t):
    """It drifts up close, purses its mouth right out and gives the other two small bumps, filling a little with each,
    its fins fluttering, its heart quick."""
    p = {}
    near = sst(0.0, 0.3, t) * (1 - sst(0.84, 1.18, t))
    k1, k2 = bump(0.42, 0.13)(t), bump(0.7, 0.13)(t)
    k = k1 + 0.8 * k2
    back = bump(0.56, 0.1)(t) + 0.7 * bump(0.86, 0.12)(t)
    pos(p, "body", 0, 0.8 * near, -1.7 * near - 2.0 * k + 0.6 * back)
    rot(p, "body", 9 * near + 7 * k - 5 * back, 0, 11 * (k1 - k2) + 3 * near)
    swell(p, 0.09 * near, 0.09 * k - 0.04 * back, 0.05 * k + 0.04 * back)
    pos(p, "mouth", 0, 0, -0.5 * near - 1.0 * k)
    scl(p, "mouth", 1 - 0.2 * near + 0.3 * k, 1 - 0.2 * near + 0.35 * k, 1 + 0.4 * k)
    eyes(p, 0.08 * near, -0.55 * min(1.0, k))
    scl(p, "heart", *[1 + 0.25 * near + 0.5 * k] * 3)
    fins(p, 17 * near + 21 * math.sin(TAU * t / 0.15) * window(t, 0.15, 0.28, 0.82, 1.0), 0)
    rot(p, "crest", -13 * near, 0, 0)
    streamers(p, lambda u: math.sin(TAU * u / 0.4) * window(u, 0.1, 0.3, 0.8, 0.98), t, 0, 22, 5)
    return p


def moon_play(t):
    """It sucks itself thin, blows itself up to a ball and goes up spinning, fins out, twice round; the air goes out of
    it at the top, it drops, bounces on nothing, and jiggles until it is round again."""
    p = {}
    thin = window(t, 0.0, 0.2, 0.24, 0.38)
    big = snap(t, 0.28, 0.16, 0.35) * (1 - sst(0.98, 1.16, t))
    u = sst(0.3, 1.22, t)
    fly = sst(0.28, 0.72, t) * (1 - ss(0.98, 1.34, t) ** 1.4)
    b1, b2 = bump(1.37, 0.09)(t), arc(t, 1.42, 1.68)
    jig = spring(t, 1.36, 1, 3.6, 3.6) * (1 - ss(1.8, 1.98, t))
    pos(p, "body", 1.4 * math.sin(TAU * u), -1.1 * thin + 7.0 * fly - 1.6 * b1 + 1.7 * b2, 1.4 * (math.cos(TAU * u) - 1) * window(t, 0.3, 0.5, 1.0, 1.3))
    rot(p, "body", -13 * thin + 9 * math.sin(TAU * 2 * u) * big, 720 * u, 15 * math.sin(TAU * u) + 7 * jig)
    swell(p, 0.22 * big - 0.08 * thin, -0.06 * thin + 0.15 * b1 - 0.10 * jig, 0.14 * thin - 0.24 * b1 + 0.13 * jig)
    eyes(p, 0.12 * big, 0.12 * thin - 0.5 * b1)
    scl(p, "mouth", 1 - 0.35 * thin + 0.5 * bump(1.08, 0.16)(t), 1 - 0.35 * thin + 0.6 * bump(1.08, 0.16)(t), 1 + 0.3 * thin)
    scl(p, "heart", *[1 + 0.5 * big + 0.3 * b1] * 3)
    fins(p, 13 * thin + 30 * big * math.sin(TAU * t / 0.2) + 26 * b2 + 14 * jig, -10 * big)
    rot(p, "crest", 0, 0, 15 * big * math.sin(TAU * u) + 12 * jig)
    rot(p, "keel", 0, 0, -12 * jig)
    streamers(p, lambda q: sst(0.3, 0.55, q) * (1 - sst(1.02, 1.3, q)) - 0.8 * spring(q, 1.34, 1, 2.6, 4) * (1 - ss(1.7, 1.84, q)), t, 0, -30, 9)
    return p


def ball(p, size, x=0.0, y=0.0, z=0.0, squash=0.0):
    """The little bubble, from its place at the lips."""
    scl(p, "blown", size * (1 + squash), size * (1 - squash), size * (1 + squash))
    pos(p, "blown", x, y, z)


def moon_blow(t):
    """It fills itself up, purses its mouth and blows a bubble of its own, watching it cross-eyed; the bubble slips off
    and floats up over its head, it tips back after it, and it comes down on its brow, bounces, and pops. It starts,
    blinks, and looks about for where it went."""
    p = {}
    fill = ss(0.0, 0.7, t) * (1 - ss(0.95, 2.0, t))
    puff = window(t, 0.75, 0.95, 1.9, 2.1)
    up = sst(1.95, 2.55, t)
    follow = sst(2.0, 2.6, t) * (1 - snap(t, 3.42, 0.06, 0.2))
    hit1, hit2 = bump(3.0, 0.1)(t), bump(3.42, 0.08)(t)
    start = snap(t, 3.42, 0.05, 0.4) * (1 - sst(3.75, 4.1, t))
    look = window(t, 3.75, 3.95, 4.1, 4.3) - window(t, 4.2, 4.4, 4.5, 4.75)
    strain = 0.02 * math.sin(TAU * t * 9) * puff
    swell(p, 0.17 * fill - 0.04 * puff, strain - 0.09 * hit1 - 0.06 * start, -strain + 0.12 * hit1 + 0.08 * start)
    pos(p, "mouth", 0, 0, -5.2 * (0.85 * (0.17 * fill - 0.04 * puff)) - 0.7 * puff)
    scl(p, "mouth", 1 - 0.35 * puff + 0.4 * start, 1 - 0.35 * puff + 0.5 * start, 1 + 0.5 * puff)
    shut = window(t, 3.44, 3.48, 3.52, 3.58) + window(t, 3.66, 3.7, 3.74, 3.8)
    for n, k in LR:  # both eyes turned in on it
        rot(p, f"eye_{n}", 0, -k * 26 * puff, 0)
        e = 1 - 0.3 * fill * (1 - puff) + 0.14 * puff + 0.35 * start
        scl(p, f"eye_{n}", e, e * (1 - 0.9 * min(1, shut)), e)
    pos(p, "body", 0, -0.9 * fill + 1.2 * follow - 1.1 * hit1 + 1.8 * start, 0.8 * puff + 0.6 * start)
    rot(p, "body", 5 * fill - 32 * follow + 8 * hit1 - 6 * start, 26 * look, 3 * math.sin(TAU * t / 1.6) * follow)
    size = 1.4 * ss(0.95, 1.9, t) * (1 + 0.05 * math.sin(TAU * t * 3)) * (1 + 0.5 * ss(3.38, 3.42, t)) * (t < 3.43)
    fall = ss(2.55, 2.98, t) ** 2
    hop = arc(t, 3.02, 3.4)
    ball(p, size, 1.3 * math.sin(TAU * t / 1.3) * up * (1 - fall), 11 * up - 2.4 * fall + 2.4 * hop, 4.2 * up + 1.6 * fall - 0.7 * puff, 0.22 * hit1)
    scl(p, "heart", *[1 + 0.35 * fill + 0.7 * start] * 3)
    fins(p, 10 * fill + 15 * follow * math.sin(TAU * t / 0.3) + 34 * start, -8 * fill)
    pos(p, "crest", 0, 0.6 * start, 0)
    streamers(p, lambda u: math.sin(TAU * u / 1.1) * window(u, 0.2, 0.6, 3.2, 3.5) + 1.4 * spring(u, 3.44, 1, 2.6, 4) * (1 - ss(4.3, 4.7, u)), t, 0, 14, 0, 0.09)
    return p


def moon_tumble(t):
    """It nods off balance, rolls slowly right over and hangs there belly up, fins paddling at nothing; blinks; then
    whips the rest of the way round and jiggles upright, pleased with itself."""
    p = {}
    ball(p, 0)
    over = 180 * sst(0.1, 1.35, t) + 180 * snap(t, 2.45, 0.32, 0.0)
    wob = spring(t, 2.72, 1, 2.8, 3.4) * (1 - ss(3.4, 3.7, t))
    hung = window(t, 1.1, 1.45, 2.3, 2.5)
    load = window(t, 2.2, 2.42, 2.46, 2.56)
    rot(p, "body", 9 * hung * math.sin(TAU * t / 1.2), 14 * hung * math.sin(TAU * t / 1.7), over + 17 * wob + 9 * hung * math.sin(TAU * t / 0.8) - 13 * load)
    pos(p, "body", 0, -2.2 * window(t, 0.4, 1.2, 2.3, 2.6) + 2.4 * arc(t, 2.45, 2.95), 0)
    swell(p, 0.05 * hung, -0.05 * hung - 0.09 * wob - 0.07 * load, 0.05 * hung + 0.09 * wob + 0.08 * load)
    shut = window(t, 1.62, 1.67, 1.71, 1.78) + window(t, 1.86, 1.91, 1.95, 2.02)
    eyes(p, 0.18 * hung, -0.95 * min(1, shut))
    for (n, k), ph in zip(LR, (0.0, 0.5)):  # one fin, then the other
        a = 30 * hung * math.sin(TAU * (t / 0.36 + ph)) + 34 * arc(t, 2.45, 2.85)
        rot(p, f"fin_{n}", 0, 0, -k * a)
    scl(p, "mouth", 1 + 0.3 * hung, 1 + 0.5 * hung, 1)
    pos(p, "core", 0, 1.1 * hung, 0)  # what is in it slides to the side that is down now
    streamers(p, lambda u: window(u, 0.6, 1.4, 2.4, 2.6), t, 17, 0, 0)
    streamers(p, lambda u: snap(u, 2.46, 0.14, 0.3) * (1 - sst(2.7, 3.1, u)), t, 0, 26, 8)
    return p


def moon_lap(t):
    """The small fish inside takes itself for a swim: three times round the bubble, faster each time, while the bubble
    turns slowly the other way and the eyes try to keep up."""
    p = {}
    ball(p, 0)
    on = window(t, 0.0, 0.5, 2.9, 3.4)
    u = 3 * sst(0.1, 3.3, t) ** 1.15
    a = TAU * u
    pos(p, "core", 1.5 * math.sin(a) * on, 0.9 * math.sin(2 * a) * on, 1.5 * (math.cos(a) - 0.2) * on)
    rot(p, "core", 0, -360 * u + 90 * on, 16 * on)
    scl(p, "core", *[1 - 0.18 * on] * 3)
    swell(p, 0.04 * on, 0.05 * math.sin(2 * a) * on, 0.05 * math.sin(2 * a + 1.5) * on)
    for (n, k), lag in zip(LR, (0.0, 0.5)):
        e = 1 + 0.16 * math.sin(a + math.pi * lag) * on
        scl(p, f"eye_{n}", e, e, e)
        rot(p, f"eye_{n}", 0, 14 * math.sin(a) * on, 0)
    rot(p, "body", 7 * math.cos(a) * on, 24 * math.sin(TAU * t / 3.4), -9 * math.sin(a) * on)
    pos(p, "body", 0.7 * math.sin(a) * on, 0.8 * math.sin(2 * a) * on, 0)
    scl(p, "heart", *[1 + 0.25 * on * (1 + math.sin(2 * a)) / 2] * 3)
    fins(p, 20 * math.sin(TAU * t / 0.45) * on, 0)
    streamers(p, lambda q: math.sin(TAU * q / 0.85) * window(q, 0.2, 0.7, 2.6, 3.1), t, 0, 16, 0)
    return p


def moon_dizzy(t):
    """It catches sight of its own streamers and goes after them, round and round and faster; stops dead, and the world
    doesn't: it sways, one eye wide and the other small and then the other way about, hiccups, and is well again."""
    p = {}
    ball(p, 0)
    u = 3 * ss(0.25, 1.75, t) ** 1.5
    spin = window(t, 0.3, 0.8, 1.6, 1.85)
    see = window(t, 0.05, 0.2, 0.3, 0.5)
    after = window(t, 1.75, 1.95, 2.9, 3.35)
    sway = math.sin(TAU * (t - 1.75) / 0.95) * after
    hic = bump(3.05, 0.07)(t) + bump(3.38, 0.07)(t) * 0.7
    a = TAU * u
    pos(p, "body", 2.6 * math.sin(a) * spin + 1.5 * sway, 0.6 * spin - 0.9 * after + 1.9 * hic, 2.6 * (math.cos(a) - 1) * spin)
    rot(p, "body", 8 * math.cos(TAU * (t - 1.75) / 0.95) * after, 360 * u - 24 * see + 7 * sway, 22 * spin - 19 * sway)
    swell(p, 0.13 * hic, 0.09 * spin + 0.04 * sway, 0.11 * spin - 0.04 * sway)
    for n, k in LR:
        e = 1 + 0.2 * see + 0.32 * k * math.sin(TAU * (t - 1.75) / 0.7) * after + 0.25 * hic
        scl(p, f"eye_{n}", e, e, e)
        rot(p, f"eye_{n}", 0, 0, k * 14 * sway)
    scl(p, "mouth", 1 + 0.3 * after + 0.5 * hic, 1 + 0.45 * after + 0.6 * hic, 1)
    fins(p, 26 * spin + 12 * sway + 24 * hic, 18 * spin, 1, 0.7)
    rot(p, "crest", 0, 0, 13 * sway)
    streamers(p, lambda q: window(q, 0.35, 0.8, 1.6, 1.9), t, 0, 34, 0)
    streamers(p, lambda q: spring(q, 1.72, 1, 1.4, 1.6) * (1 - ss(3.2, 3.5, q)), t, 0, -20, 5)
    return p


POP, STAR, DEATH = 0.62, 1.8, 1.9  # s; Skyfish.POP and STAR are the same moments in ticks


def moon_death(t):
    """Hurt past holding, it hiccups up bigger and bigger, eyes wide, until it pops. The small fish that was in it all
    along hangs there with the eyes on, blinks twice, finds it is free, and swims a corkscrew up into the sky, smaller and
    brighter, until it is a star."""
    p = {}
    ball(p, 0)
    if t < POP:
        s = 0.13 * (snap(t, 0.02, 0.06, 0.35) + snap(t, 0.2, 0.06, 0.35) + 1.3 * snap(t, 0.38, 0.06, 0.35))
        shake = math.sin(TAU * t * 13) * ss(0.3, 0.6, t)
        swell(p, s, 0.03 * shake, -0.03 * shake)
        eyes(p, 0.9 * s)
        scl(p, "mouth", 1 - 0.8 * s, 1 - 0.8 * s, 1 + s)
        fins(p, 30 * math.sin(TAU * t / 0.12), 0)
        pos(p, "body", 0, 3.4 * s, 0)
        rot(p, "body", -14 * s, 0, 4 * shake)
        streamers(p, lambda u: math.sin(TAU * u / 0.2), t, 0, 14, 12)
        return p
    c = snap(t, POP, 0.07, 0.35)
    scl(p, "film", 0, 0, 0)
    shut = window(t, 0.88, 0.92, 0.95, 1.0) + window(t, 1.06, 1.1, 1.13, 1.18)
    for n, k in LR:  # everything the bubble carried closes on the fish
        pos(p, f"eye_{n}", -2.55 * k * c, -0.5 * c, 0.5 * c)
        rot(p, f"eye_{n}", 0, -k * 14 * c, 0)
        scl(p, f"eye_{n}", 1 - 0.3 * c, (1 - 0.3 * c) * (1 - 0.9 * min(1, shut)), 1 - 0.3 * c)
        pos(p, f"fin_{n}", -3.6 * k * c, 0.3 * c, 0)
        scl(p, f"fin_{n}", 1 - 0.25 * c, 1, 1 - 0.25 * c)
    pos(p, "mouth", 0, 0.5 * c, 2.6 * c)
    scl(p, "mouth", 1 - 0.45 * c, 1 - 0.45 * c, 1 - 0.45 * c)
    pos(p, "crest", 0, -3.7 * c, 0)
    scl(p, "crest", 1, 1 - 0.4 * c, 1 - 0.4 * c)
    pos(p, "keel", 0, 3.6 * c, 0)
    scl(p, "keel", 1, 1 - 0.4 * c, 1 - 0.4 * c)
    pos(p, "tail", 0, 0, -1.6 * c)
    scl(p, "tail", 1 - 0.25 * c, 1 - 0.25 * c, 1 - 0.25 * c)
    u = max(0.0, (t - 1.14) / (STAR - 1.14)) ** 1.6
    a = TAU * 1.75 * u
    go = ss(1.14, 1.3, t)
    dip = window(t, 1.02, 1.12, 1.14, 1.24)
    small = 1 - 0.75 * ss(1.35, STAR, t)
    if t > STAR:
        small = 0
    r = 4.5 * (1 - 0.5 * min(1, u))
    pos(p, "body", r * math.sin(a) * go, 1.3 * arc(t, POP, 0.9) - 1.4 * dip + 27 * u, r * (math.cos(a) - 1) * go)
    rot(p, "body", -58 * go * (1 - 0.25 * u) + 10 * dip, 360 * 1.75 * u, 20 * go)
    scl(p, "body", *[small] * 3)
    scl(p, "heart", *[1 + 0.4 * c + 2.2 * ss(1.35, STAR, t)] * 3)
    wag = lambda q: math.sin(TAU * q / 0.16) * ss(1.1, 1.25, q) + spring(q, POP, 0.8, 4, 6)
    streamers(p, wag, t, 0, 24, 0, 0.03)
    fins(p, 26 * math.sin(TAU * t / 0.14) * ss(0.7, 0.8, t), 20 * go)
    return p


def main():
    for model, clips in (("skyray", (ray_perk, ray_look_up, ray_greet, ray_play)), ("moonfish", (moon_perk, moon_look_up, moon_greet, moon_play))):
        m = Moments(model, "glide")
        write(model, {n: unwind(m.once(length, fn, fps=fps, ease=0.08)) for (n, length, fps), fn in
                      zip((("perk", 0.6, 50), ("look_up", 2.5, 24), ("greet", 1.2, 40), ("play", 2.0, 40)), clips)})
        if model == "skyray":
            write(model, {n: unwind(m.once(length, fn, fps=30, ease=0.1)) for n, length, fn in (("glide_skim", 3.9, ray_skim), ("glide_shiver", 3.3, ray_shiver))})
    bare = {b: c for b, c in m.start.items() if b != "blown"}  # hidden there by a scale of 0, which nothing multiplies back
    write("moonfish", {n: unwind(m.once(length, fn, fps=30, ease=0.1, over=bare)) for n, length, fn in
                       (("blow", 5.0, moon_blow), ("tumble", 3.9, moon_tumble), ("lap", 3.6, moon_lap), ("dizzy", 3.8, moon_dizzy))})
    write("moonfish", {"death": clip(DEATH, lambda t: merge(bare, moon_death(t)), loop="hold", fps=50)})


if __name__ == "__main__":
    main()
