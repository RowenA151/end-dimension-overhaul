#!/usr/bin/env python3
"""What the smaller swimmers get up to besides swimming: the four water kin (Tideray, Bellfish, Deepwisp, Reedlance), the
Gloamfish and the Skylance. Each has the four moments the game plays when they are with others (perk, look_up, greet, play)
and idles of its own that no other creature has: a Tideray buries itself, a Bellfish polishes its brow, a Gloamfish angles
with its lamp, a Skylance slashes with its bill.

Their model scripts write their animation files afresh: run this after any of them.
    python3 scripts/models/fish_moods.py [model ...]
Directions in the JSON: +X nose-down, +Y to the creature's right, +Z leans its top to its left; a left fin's -Z (a right
one's +Z) lifts it. The Skyray's and the Moonfish's are in skyfish_moods.py.
"""
import math
import sys

from animlib import TAU, bump, write
from clipends import unwind
from moments import Moments, arc, snap
from posekit import pos, rot, scl, settle, ss, sst, window

LR = (("l", 1), ("r", -1))


def spring(t, t0, amp=1.0, freq=2.6, decay=4.0):
    """A wobble after t0 that dies away."""
    return settle(t, t0, amp, freq, decay)


def chain(p, bones, fn, t, x=0.0, y=0.0, z=0.0, lag=0.06, grow=0.2):
    """fn(t) running down a chain, later and larger from joint to joint."""
    for i, b in enumerate(bones):
        v = fn(t - lag * i) * (1 + grow * i)
        rot(p, b, x * v, y * v, z * v)


def look(t, a, b, c, d):
    """To its left by a..b, over to its right by c, and back to the middle by d: 1, then -1, then 0."""
    return sst(a, b, t) - 2 * sst(b + 0.25 * (c - b), c, t) + sst(c + 0.4 * (d - c), d, t)


# ================================================================ the Tideray
RAY_TAIL = ("tail_1", "tail_2", "tail_3", "paddle")


def disc(p, fn, t, up=1.0, lag=0.05, sides="lr", inner=0.45):
    """The disc's rim lifted by fn(t) x {up} degrees, the wave running from its front strip to its back one."""
    for s, k in LR:
        if s not in sides:
            continue
        for i in range(5):
            v = up * fn(t - lag * i)
            rot(p, f"disc_{s}{i + 1}", 0, 0, -k * inner * v)
            rot(p, f"edge_{s}{i + 1}", 0, 0, -k * v)


def ray_eyes(p, up=0.0, turn=0.0, shut=0.0):
    for s, _ in LR:
        pos(p, f"eye_{s}", 0, up, 0)
        rot(p, f"eye_{s}", 0, turn, 0)
        scl(p, f"eye_{s}", 1, 1 - 0.75 * shut, 1)


def shovels(p, x=0.0, out=0.0, odd=0.0):
    for s, k in LR:
        rot(p, f"shovel_{s}", x + k * odd, -k * out, 0)


def tide_perk(t):
    """Its rim flies up from front to back, its eyes stand out of its back, its tail goes stiff."""
    p = {}
    hold = lambda u: snap(u, 0.02, 0.07, 0.3) * (1 - sst(0.38, 0.58, u))
    disc(p, hold, t, 34, 0.018)
    ray_eyes(p, 0.9 * hold(t), -26 * hold(t - 0.05))
    shovels(p, -18 * hold(t), 16 * hold(t))
    rot(p, "body", -11 * hold(t - 0.02), 0, 5 * hold(t))
    pos(p, "body", 0, 1.2 * hold(t), 0)
    chain(p, RAY_TAIL, hold, t, x=-5, lag=0.012)
    return p


def tide_look_up(t):
    """It stands on its tail in the water, pale underside to where it came from, and turns after what goes over."""
    p = {}
    up = sst(0.05, 0.8, t) * (1 - sst(1.95, 2.55, t))
    x = look(t, 0.3, 0.9, 1.8, 2.5)
    rot(p, "body", -44 * up, -12 * x, -16 * x)
    pos(p, "body", 0, 1.8 * up, 1.5 * up)
    disc(p, lambda u: math.sin(TAU * u / 0.95) * window(u, 0.2, 0.7, 1.9, 2.3), t, 17, 0.11)
    disc(p, lambda u: window(u, 0.1, 0.8, 1.9, 2.4), t, 9)
    ray_eyes(p, 0.5 * up, -30 * x)
    shovels(p, -13 * up, 12 * up)
    chain(p, RAY_TAIL, lambda u: sst(0.1, 0.8, u) * (1 - sst(1.95, 2.45, u)), t, x=9, lag=0.05)
    chain(p, RAY_TAIL, lambda u: look(u, 0.3, 0.9, 1.8, 2.3), t, y=7, lag=0.08)
    return p


def tide_greet(t):
    """It swings right up on one edge to show the other its belly, and waves the raised half of its rim, front to back, twice."""
    p = {}
    up = sst(0.0, 0.32, t) * (1 - sst(1.05, 1.42, t))
    over = spring(t, 0.3, 1, 2.2, 5) * (1 - ss(1.1, 1.3, t))
    rot(p, "body", -9 * up, 0, 56 * up + 7 * over)
    pos(p, "body", 0, 2.2 * up, 0)
    disc(p, lambda u: math.sin(TAU * (u - 0.3) / 0.36) * window(u, 0.28, 0.4, 0.95, 1.12), t, 38, 0.055, "r")
    disc(p, lambda u: window(u, 0.05, 0.3, 1.0, 1.3), t, -15, 0.03, "l")
    ray_eyes(p, 0.6 * up, 22 * up)
    shovels(p, 0, 13 * up, 12 * math.sin(TAU * t / 0.36) * window(t, 0.3, 0.4, 0.95, 1.1))
    chain(p, RAY_TAIL, lambda u: bump(0.45, 0.22)(u) - bump(0.85, 0.22)(u), t, y=15, lag=0.05)
    return p


def tide_play(t):
    """It cups itself like a bowl, throws the water down, and goes over backwards, all the way round; its rim is flung wide
    as it comes level, and the last of the turn runs out through its tail."""
    p = {}
    cup = window(t, 0.0, 0.26, 0.32, 0.5)
    u = sst(0.36, 1.12, t)
    high = arc(t, 0.34, 1.5) ** 0.9
    wide = snap(t, 1.06, 0.12, 0.3) * (1 - sst(1.45, 1.75, t))
    rot(p, "body", 9 * cup - 360 * u + 9 * spring(t, 1.12, 1, 2.2, 4) * (1 - ss(1.7, 1.95, t)), 0, 0)
    pos(p, "body", 0, -1.8 * cup + 8.5 * high, 1.5 * cup)
    disc(p, lambda q: window(q, 0.02, 0.26, 0.32, 0.44), t, 42, 0.02)
    disc(p, lambda q: window(q, 0.36, 0.5, 0.92, 1.08), t, -34, 0.03)
    disc(p, lambda q: spring(q, 1.12, 1, 2.4, 3) * (1 - ss(1.75, 1.95, q)), t, 26, 0.05)
    ray_eyes(p, 0.8 * wide, 0, 0.8 * window(t, 0.45, 0.6, 0.9, 1.05))
    shovels(p, 20 * cup - 13 * wide, 17 * wide)
    chain(p, RAY_TAIL, lambda q: window(q, 0.36, 0.6, 0.9, 1.2) - 0.7 * bump(1.32, 0.2)(q), t, x=17, lag=0.05)
    return p


def tide_tail_up(t):
    """Struck: it dips its nose, cups its rim down like a hand on the reef, and curls its tail up over its back until the paddle
    hangs over its own eyes, shivering. It holds that until the lash."""
    p = {}
    up = lambda u: sst(0.0, 0.42, u) * (1 - sst(1.65, 1.95, u))
    shiver = lambda u: math.sin(TAU * u / 0.09) * window(u, 0.3, 0.45, 1.6, 1.75)
    rot(p, "body", 13 * up(t), 0, 1.5 * shiver(t))
    pos(p, "body", 0, 1.0 * up(t), 1.6 * up(t))
    rot(p, "head", -15 * up(t), 0, 0)
    disc(p, up, t, -19, 0.02)
    ray_eyes(p, 0.8 * up(t))
    shovels(p, 12 * up(t), 20 * up(t))
    for i, (b, x) in enumerate(zip(RAY_TAIL, (62, 58, 52, 30))):
        rot(p, b, x * up(t - 0.03 * i), 3.5 * (i + 1) * shiver(t - 0.02 * i) * 0.5, 0)
    return p


def tide_lash(t):
    """From there (tide_tail_up's pose, not the idle) it throws itself forward and the whole tail cracks out straight past its
    nose (the sting lands at 0.1 s), then whips back out behind it."""
    p = {}
    hit = 1 - sst(0.16, 0.6, t)
    crack = snap(t, 0.02, 0.08, 0.12) * (1 - sst(0.14, 0.42, t))
    rot(p, "body", 13 * hit + 15 * crack, 0, 0)
    pos(p, "body", 0, 1.0 * hit, 1.6 * hit - 12 * crack)
    rot(p, "head", -15 * hit, 0, 0)
    disc(p, lambda u: 1 - sst(0.02, 0.12, u), t, -19, 0.01)
    disc(p, lambda u: snap(u, 0.03, 0.07, 0.12) * (1 - sst(0.2, 0.55, u)), t, 30, 0.015)
    ray_eyes(p, 0.8 * hit, 0, 0.7 * crack)
    shovels(p, 12 * hit, 20 * hit)
    for i, (b, x, w) in enumerate(zip(RAY_TAIL, (62, 58, 52, 30), (62, -30, -36, -22))):
        rot(p, b, x * (1 - sst(0.16 + 0.03 * i, 0.5 + 0.04 * i, t)) + w * crack, 9 * spring(t, 0.45, 1, 3, 6) * (1 - ss(0.65, 0.8, t)) * (i + 1) * 0.5, 0)
    return p


def tide_belly(t):
    """A slow wing-over: it leans, slides over onto its back, coasts there with its rim rippling and the light on its belly,
    and rolls on round."""
    p = {}
    u = 0.5 * sst(0.3, 1.8, t) + 0.5 * sst(2.9, 4.3, t)
    turned = window(t, 1.0, 1.8, 2.9, 3.6)
    rot(p, "body", 7 * math.sin(TAU * t / 2.2) * turned, 0, 360 * u - 9 * bump(0.25, 0.25)(t))
    pos(p, "body", 3.2 * math.sin(TAU * u), 2.4 * turned, 0)
    disc(p, lambda q: math.sin(TAU * q / 1.2) * window(q, 0.2, 1.0, 3.8, 4.5), t, 21, 0.13)
    disc(p, lambda q: window(q, 0.4, 1.4, 3.0, 4.0), t, -8)
    ray_eyes(p, 0, 26 * math.sin(TAU * t / 1.7) * turned)
    chain(p, RAY_TAIL, lambda q: math.sin(TAU * q / 1.9) * window(q, 0.3, 1.0, 3.8, 4.6), t, y=9, lag=0.12)
    return p


def tide_scoop(t):
    """Nose down as if over silt, it digs with one shovel and then the other, shakes its head clean, and comes level."""
    p = {}
    down = sst(0.1, 0.7, t) * (1 - sst(2.3, 2.95, t))
    dig = math.sin(TAU * t / 0.5) * window(t, 0.6, 0.85, 1.75, 1.95)
    shake = math.sin(TAU * t / 0.15) * window(t, 2.0, 2.1, 2.35, 2.55)
    rot(p, "body", 30 * down + 3 * abs(dig), 7 * dig + 6 * shake, 5 * dig + 7 * shake)
    pos(p, "body", 0, -1.3 * down, -0.8 * down - 0.7 * abs(dig))
    rot(p, "head", 13 * down, 11 * dig + 9 * shake, 0)
    shovels(p, 16 * down, 9 * down, 34 * dig)
    disc(p, lambda q: math.sin(TAU * q / 0.75) * window(q, 0.4, 0.9, 2.0, 2.6), t, 17, 0.09)
    disc(p, lambda q: math.sin(TAU * q / 0.15) * window(q, 2.02, 2.12, 2.35, 2.55), t, 12, 0.02)
    ray_eyes(p, 0.5 * down, -14 * dig)
    chain(p, RAY_TAIL, lambda q: sst(0.15, 0.75, q) * (1 - sst(2.3, 2.9, q)), t, x=-10, lag=0.05)
    chain(p, RAY_TAIL, lambda q: math.sin(TAU * q / 0.5) * window(q, 0.6, 0.85, 1.75, 2.0), t, y=8, lag=0.07)
    return p


def tide_bury(t):
    """Lying on the reef it works its rim, shuffle, shuffle, until it has sunk down into what it lies on and only its eyes
    stand out; they close, one after the other; then it lifts itself back out."""
    p = {}
    work = window(t, 0.1, 0.3, 1.0, 1.2) + 0.7 * window(t, 1.5, 1.62, 2.0, 2.15)
    sunk = sst(0.3, 1.1, t) * 0.6 + sst(1.5, 2.1, t) * 0.4 - sst(4.4, 5.3, t)
    odd = math.sin(TAU * t / 0.19)
    rot(p, "body", 0, 7 * math.sin(TAU * t / 0.38) * work, 3 * odd * work)
    pos(p, "body", 0, -0.7 * sunk, 0)
    disc(p, lambda q: (0.5 + 0.5 * math.sin(TAU * q / 0.19)) * work, t, 30, 0.03, "l")
    disc(p, lambda q: (0.5 - 0.5 * math.sin(TAU * q / 0.19)) * work, t, 30, 0.03, "r")
    disc(p, lambda q: window(q, 1.6, 2.2, 4.3, 5.0), t, -4)
    disc(p, lambda q: bump(4.75, 0.35)(q), t, 24, 0.07)
    for (s, k), late in zip(LR, (0.0, 0.45)):
        shut = window(t, 2.5 + late, 2.9 + late, 4.2 - late * 0.4, 4.35 - late * 0.4)
        pos(p, f"eye_{s}", 0, 0.7 * sunk * (1 - 0.6 * shut), 0)
        scl(p, f"eye_{s}", 1, 1 - 0.75 * shut, 1)
        rot(p, f"eye_{s}", 0, 24 * k * window(t, 1.15, 1.25, 1.4, 1.5), 0)
    chain(p, RAY_TAIL, lambda q: math.sin(TAU * q / 0.38) * (window(q, 0.1, 0.3, 1.0, 1.25) + 0.7 * window(q, 1.5, 1.62, 2.0, 2.2)), t, y=6, lag=0.05)
    return p


def tide_peek(t):
    """It props its front up on its shovels, eyes high, and looks about, each eye at its own business; a flick of the tail,
    and down flat."""
    p = {}
    up = sst(0.1, 0.5, t) * (1 - snap(t, 3.0, 0.16, 0.2))
    x = look(t, 0.7, 1.1, 2.2, 2.9)
    rot(p, "body", -16 * up, -10 * x, 0)
    pos(p, "body", 0, 1.1 * up, 0)
    shovels(p, 26 * up, 8 * up)
    for (s, k), lag in zip(LR, (0.0, 0.35)):
        pos(p, f"eye_{s}", 0, 1.0 * up, 0)
        rot(p, f"eye_{s}", 0, -34 * look(t, 0.6 + lag, 0.8 + lag, 1.9 + lag, 2.7), 0)
        scl(p, f"eye_{s}", 1, 1 - 0.8 * bump(1.6 + lag * 0.3, 0.09)(t), 1)
    for s, k in LR:  # only the front of the rim comes up with it
        for i, share in enumerate((1.0, 0.7, 0.25)):
            rot(p, f"edge_{s}{i + 1}", 0, 0, -k * 19 * share * up)
    disc(p, lambda q: spring(q, 3.12, 1, 2.4, 5) * (1 - ss(3.6, 3.8, q)), t, 20, 0.05)
    chain(p, RAY_TAIL, lambda q: bump(2.5, 0.14)(q) - bump(2.74, 0.14)(q), t, y=19, lag=0.05)
    return p


# ================================================================ the Bellfish
VEILS = ("veil_u", "veil_d"), ("veil_u_tip", "veil_d_tip")


def bell_fins(p, up=0.0, fore=0.0, left=1.0, right=1.0, tip=0.7):
    for (s, k), a in zip(LR, (left, right)):
        rot(p, f"fin_{s}", 0, k * fore * a, -k * up * a)
        rot(p, f"fin_{s}_tip", 0, 0, -k * tip * up * a)


def bell_eyes(p, e=0.0, shut=0.0, turn=0.0, tilt=0.0):
    for s, _ in LR:
        scl(p, f"eye_{s}", 1 + e, (1 + e) * (1 - 0.88 * min(1.0, shut)), 1 + e)
        rot(p, f"eye_{s}", tilt, turn, 0)


def brow(p, wide=0.0, tall=0.0, long=0.0):
    scl(p, "dome", 1 + wide, 1 + tall, 1 + long)


def scull(p, fn, t, y=0.0, x=0.0, part=0.0, lag=0.07):
    rot(p, "tail", 0.6 * x * fn(t), 0.7 * y * fn(t), 0)
    rot(p, "tail_tip", 0.8 * x * fn(t - lag), 0.9 * y * fn(t - lag), 0)
    for link, names in enumerate(VEILS):
        for b, s in zip(names, (-1, 1)):
            v = fn(t - lag * (2 + 1.5 * link))
            rot(p, b, (x + s * part) * v, y * (0.8 + 0.4 * link) * v, 0)


def bell_perk(t):
    """Eyes round, brow drawn up tall, crest and fins on end: then a wobble goes through the air in it."""
    p = {}
    a = snap(t, 0.02, 0.06, 0.3) * (1 - sst(0.42, 0.6, t))
    brow(p, -0.07 * a, 0.12 * a + 0.06 * spring(t, 0.44, 1, 5, 9), -0.04 * a)
    bell_eyes(p, 0.24 * a, 0, -10 * a)
    rot(p, "body", -10 * a, -14 * a, -6 * a)
    pos(p, "body", 0, 1.2 * a, 0.6 * a)
    rot(p, "crest", 24 * a, 0, 0)
    bell_fins(p, 32 * snap(t, 0.04, 0.06, 0.25) * (1 - sst(0.4, 0.58, t)), 10 * a)
    scl(p, "mouth", 1 - 0.35 * a, 1 - 0.35 * a, 1)
    scl(p, "heart", *[1 + 0.4 * a] * 3)
    scull(p, lambda u: snap(u, 0.03, 0.06, 0.3) * (1 - sst(0.36, 0.5, u)), t, 0, 0, 16, 0.012)
    return p


def bell_look_up(t):
    """It has eyes that see best straight up through its own brow: it only leans back a little, and they roll up and follow,
    while the air in its brow slides to the top."""
    p = {}
    up = sst(0.05, 0.7, t) * (1 - sst(1.9, 2.45, t))
    x = look(t, 0.3, 0.9, 1.75, 2.35)
    rot(p, "body", -27 * up, -17 * x, 7 * x)
    pos(p, "body", 0, -1.0 * up, 0.8 * up)
    bell_eyes(p, 0.15 * up, bump(1.32, 0.09)(t), -13 * x, -42 * up)
    brow(p, 0.03 * up, 0.05 * up + 0.03 * math.sin(TAU * t / 0.6) * up, 0.05 * up)
    pos(p, "core", 0.6 * x, 0.5 * up, 0.7 * up)
    scl(p, "mouth", 1 + 0.3 * up, 1 + 0.5 * up, 1)
    rot(p, "crest", -16 * up, 0, -8 * x)
    bell_fins(p, 12 * up + 17 * math.sin(TAU * t / 0.45) * up, -8 * up)
    scull(p, lambda u: sst(0.1, 0.8, u) * (1 - sst(1.85, 2.2, u)), t, 0, 11, 5)
    scull(p, lambda u: look(u, 0.3, 0.9, 1.75, 2.2), t, 13)
    return p


def bell_greet(t):
    """It makes the other two bows, and with each the air runs forward in its brow and the heart shows bright through it."""
    p = {}
    b1, b2 = bump(0.34, 0.22)(t), bump(0.82, 0.22)(t)
    b = b1 + 0.8 * b2
    near = window(t, 0.0, 0.25, 0.95, 1.3)
    rot(p, "body", 30 * b - 7 * near, 0, 8 * (b1 - b2))
    pos(p, "body", 0, 0.9 * near - 0.8 * b, -1.5 * near - 0.8 * b)
    brow(p, 0.04 * b, -0.07 * b + 0.05 * near, 0.10 * b)
    pos(p, "core", 0, 0, -0.8 * b)
    scl(p, "heart", *[1 + 0.6 * b + 0.15 * near] * 3)
    bell_eyes(p, 0.06 * near, 0.85 * b)
    rot(p, "crest", 26 * b, 0, 0)
    bell_fins(p, 14 * near + 22 * math.sin(TAU * t / 0.17) * window(t, 0.45, 0.52, 0.62, 0.7) + 20 * b, 22 * b)
    scl(p, "mouth", 1 + 0.25 * near, 1 + 0.2 * near, 1 + 0.2 * b)
    scull(p, lambda u: math.sin(TAU * u / 0.48) * window(u, 0.05, 0.25, 0.95, 1.12), t, 17, 0, 6)
    return p


def bell_play(t):
    """It puts its head down and swims hard for the bottom; the air in its brow will have none of it, turns it about and
    pops it up like a cork, past where it was, and it bobs there until it is still."""
    p = {}
    dive = sst(0.05, 0.4, t) * (1 - snap(t, 0.86, 0.2, 0.0))
    try_ = window(t, 0.2, 0.36, 0.8, 0.9)
    up = snap(t, 0.88, 0.3, 0.0) * (1 - sst(1.18, 1.62, t))
    bob = spring(t, 1.5, 1, 1.7, 2.6) * (1 - ss(2.15, 2.4, t))
    rot(p, "body", 74 * dive - 25 * up + 9 * bob, 0, 11 * math.sin(TAU * t / 0.4) * try_ + 10 * bob)
    pos(p, "body", 0, -4.2 * dive + 7.5 * up + 1.6 * bob, -1.5 * dive)
    brow(p, -0.05 * dive + 0.08 * up - 0.06 * bob, 0.10 * dive - 0.07 * up + 0.09 * bob, -0.04 * dive + 0.06 * up - 0.05 * bob)
    pos(p, "core", 0, 0.4 * dive, 1.3 * dive - 0.4 * bob)
    bell_eyes(p, 0.22 * up + 0.05 * dive, 0.6 * try_)
    scl(p, "mouth", 1 - 0.3 * try_ + 0.4 * up, 1 - 0.3 * try_ + 0.6 * up, 1)
    rot(p, "crest", -34 * try_ + 28 * up + 14 * bob, 0, 0)
    bell_fins(p, 40 * math.sin(TAU * t / 0.16) * try_ + 38 * up + 15 * bob, -24 * try_)
    scull(p, lambda u: math.sin(TAU * u / 0.2) * window(u, 0.2, 0.34, 0.76, 0.9), t, 30, 0, 0, 0.03)
    scull(p, lambda u: snap(u, 0.9, 0.15, 0.2) * (1 - sst(1.2, 1.7, u)), t, 0, 26, 0)
    scull(p, lambda u: spring(u, 1.5, 1, 1.7, 2.6) * (1 - ss(2.1, 2.3, u)), t, 0, -14, 9)
    return p


def bell_hiccup(t):
    """Its air sits wrong. A gulp shakes its brow; it waits; another; it holds its
    breath, swelling; and then the biggest of the three."""
    p = {}
    beats = ((0.35, 0.7), (1.35, 0.8), (3.05, 1.5))
    h = sum(a * bump(c, 0.09)(t) for c, a in beats)
    jelly = sum(spring(t, c + 0.05, a, 4.4, 4.5) for c, a in beats) * (1 - ss(3.7, 3.95, t))
    hold = window(t, 1.95, 2.5, 2.9, 3.05)
    pos(p, "body", 0, 1.8 * h - 0.7 * hold, 0)
    rot(p, "body", -11 * h + 5 * hold, 0, 5 * jelly)
    brow(p, 0.05 * hold - 0.09 * jelly, 0.06 * hold + 0.13 * jelly, 0.05 * hold - 0.08 * jelly)
    pos(p, "core", 0, 0.6 * jelly, 0)
    bell_eyes(p, 0.25 * h + 0.12 * hold, 0.9 * (bump(0.72, 0.1)(t) + bump(1.72, 0.1)(t) + bump(1.95, 0.09)(t)),
              15 * (window(t, 0.75, 0.85, 1.1, 1.2) - window(t, 1.75, 1.85, 2.0, 2.2)))
    scl(p, "mouth", 1 + 0.6 * h - 0.5 * hold, 1 + 0.9 * h - 0.5 * hold, 1 + 0.2 * h)
    rot(p, "crest", 22 * h - 12 * hold + 9 * jelly, 0, 0)
    bell_fins(p, 30 * h + 10 * jelly - 8 * hold)
    scl(p, "heart", *[1 + 0.5 * h] * 3)
    scull(p, lambda u: sum(a * bump(c, 0.12)(u) for c, a in beats), t, 0, -13, 12)
    return p


def bell_polish(t):
    """It cleans its brow: one fin comes up and rubs, round and round, the eye on that side shut; then the other; then it
    looks out through it, both ways, to see that it is clear."""
    p = {}
    a, b = window(t, 0.15, 0.45, 1.25, 1.5), window(t, 1.5, 1.8, 2.6, 2.85)
    x = look(t, 2.9, 3.1, 3.5, 3.95)
    for (s, k), w, t0 in zip(LR, (a, b), (0.4, 1.75)):
        ph = TAU * (t - t0) / 0.32
        rot(p, f"fin_{s}", 12 * math.sin(ph) * w, k * (36 + 16 * math.cos(ph)) * w, -k * (72 + 13 * math.sin(ph)) * w)
        rot(p, f"fin_{s}_tip", 0, 0, -k * (52 + 15 * math.sin(ph - 0.7)) * w)
        scl(p, f"eye_{s}", 1, 1 - 0.85 * w, 1)
        rot(p, f"eye_{s}", 0, -12 * x, 0)
    rub = math.sin(TAU * t / 0.32)
    rot(p, "body", 9 * (a + b), -11 * x, 13 * (a - b))
    pos(p, "body", 0.7 * (a - b), 0.3 * rub * (a + b), 0)
    brow(p, 0.03 * rub * (a + b), -0.03 * (a + b), 0.03 * rub * (a + b))
    rot(p, "crest", 0, 0, -11 * (a - b))
    scull(p, lambda u: math.sin(TAU * u / 1.0) * window(u, 0.3, 0.7, 3.2, 3.7), t, 10)
    return p


def bell_nod(t):
    """It nods off where it hangs: the eyes go, the nose sinks, its brow draws in small; it sinks a little farther, starts
    awake with everything on end, and looks about it."""
    p = {}
    nod = 0.35 * sst(0.4, 1.2, t) + 0.65 * sst(1.6, 2.9, t) - snap(t, 3.4, 0.09, 0.15)
    wake = snap(t, 3.4, 0.07, 0.3) * (1 - sst(3.75, 4.1, t))
    slow = math.sin(TAU * t / 1.5) * max(0.0, nod)
    x = look(t, 3.95, 4.15, 4.5, 4.95)
    rot(p, "body", 34 * nod - 13 * wake, -21 * x, 8 * nod)
    pos(p, "body", 0, -3.0 * nod + 1.8 * wake, 0)
    brow(p, -0.05 * nod + 0.02 * slow - 0.05 * wake, -0.08 * nod - 0.03 * slow + 0.11 * wake, -0.04 * nod)
    bell_eyes(p, 0.24 * wake, max(0.0, min(1.0, 1.5 * nod)) + bump(4.32, 0.08)(t), -17 * x)
    rot(p, "crest", -32 * nod + 26 * wake, 0, 0)
    bell_fins(p, -16 * nod + 36 * wake)
    scl(p, "mouth", 1 + 0.3 * nod, 1 + 0.35 * slow + 0.2 * nod, 1)
    scull(p, lambda u: 0.35 * sst(0.4, 1.2, u) + 0.65 * sst(1.6, 2.9, u) - sst(3.4, 3.6, u), t, 0, 13, 0)
    return p


# ================================================================ the Deepwisp
def round_about(i, n, deg, start=0.0):
    """The turn that swings a part hanging at the {i}th of {n} places out from the middle by {deg}."""
    a = TAU * i / n + start
    return deg * math.cos(a), 0, -deg * math.sin(a)


def laps(p, fold, hem=None):
    """fold(i): the {i}th lappet shut (+) or flared (-), degrees; its hem follows (hem(i), default the same, less)."""
    for i in range(8):
        rot(p, f"lap_{i + 1}_fold", fold(i))
        rot(p, f"lap_{i + 1}_hem", hem(i) if hem else 0.6 * fold(i))


def threads(p, deg, lag=0.0, arms=0.5):
    """deg(i, j): how far out the {j}th link of the {i}th thread swings; the arms do as the threads nearest them, less."""
    for i in range(5):
        for j in range(4):
            rot(p, f"thread_{i + 1}_{j + 1}", *round_about(i, 5, deg(i, j), 0.3))
    for i in range(4):
        for j in range(3):
            rot(p, f"arm_{i + 1}_{j + 1}", *round_about(i, 4, arms * deg(i, j), math.pi / 4))


def wisp_bell(p, shut):
    scl(p, "bell", 1 - 0.17 * shut, 1 + 0.13 * shut, 1 - 0.17 * shut)


def wisp_perk(t):
    """Everything stops: the bell draws in, its rim curls up all round with the lamps out, and the threads hang dead straight."""
    p = {}
    a = snap(t, 0.02, 0.08, 0.25) * (1 - sst(0.5, 0.78, t))
    wisp_bell(p, 0.55 * a)
    laps(p, lambda i: -28 * snap(t, 0.02 + 0.012 * i, 0.08, 0.25) * (1 - sst(0.5, 0.75, t)))
    threads(p, lambda i, j: -(7 + 2 * j) * a)
    pos(p, "body", 0, 1.4 * a, 0)
    scl(p, "heart", *[1 + 0.5 * a] * 3)
    return p


def wisp_look_up(t):
    """It has no eyes to raise: it tips its whole crown to what goes over and feels for it with its rim, the lappets on that
    side reaching, round after it as it passes."""
    p = {}
    up = sst(0.1, 0.9, t) * (1 - sst(2.1, 2.75, t))
    a = TAU * (0.15 + 0.6 * sst(0.7, 2.2, t))  # where it is, round the bell
    rot(p, "body", -21 * math.cos(a) * up, 0, 21 * math.sin(a) * up)
    pos(p, "body", 0, 1.5 * up, 0)
    near = lambda i: max(0.0, math.cos(a - TAU * i / 8)) ** 2
    laps(p, lambda i: -46 * near(i) * up + 9 * up)
    wisp_bell(p, -0.25 * up)
    threads(p, lambda i, j: (4 + 3 * j) * sst(0.2, 1.0, t - 0.07 * j) * (1 - sst(2.0, 2.5, t - 0.07 * j)))
    scl(p, "heart", *[1 + 0.25 * up] * 3)
    return p


def wisp_greet(t):
    """It sinks before the other with its rim spread wide, and the light goes once round its hem."""
    p = {}
    dip = bump(0.42, 0.34)(t)
    rise = bump(0.98, 0.3)(t)
    pos(p, "body", 0, -3.4 * dip + 2.0 * rise, 0)
    rot(p, "body", 15 * dip - 6 * rise, 24 * sst(0.1, 1.3, t) - 24 * sst(1.2, 1.75, t), 0)
    wisp_bell(p, -0.7 * dip + 0.45 * rise)
    run = lambda i: bump(0.55 + 0.09 * i, 0.16)(t)
    laps(p, lambda i: -40 * dip + 24 * rise - 26 * run(i), lambda i: -22 * dip - 34 * run(i))
    threads(p, lambda i, j: 17 * bump(0.42 + 0.06 * j, 0.32)(t) - 9 * bump(1.0 + 0.06 * j, 0.28)(t))
    scl(p, "heart", *[1 + 0.4 * dip + 0.6 * rise] * 3)
    return p


def wisp_play(t):
    """It spins itself up like a carousel, threads standing out flat all round with their lamps, twice about; stops; and the
    threads, that have not, wind themselves round it and swing back out."""
    p = {}
    load = window(t, 0.0, 0.3, 0.34, 0.55)
    u = sst(0.3, 1.7, t)
    fast = window(t, 0.45, 0.9, 1.25, 1.75)
    rot(p, "body", 0, -26 * load + 720 * u, 5 * math.sin(TAU * u * 2) * fast)
    pos(p, "body", 0, -2.0 * load + 5.0 * window(t, 0.4, 1.0, 1.4, 2.4), 0)
    wisp_bell(p, 0.6 * load - 0.5 * fast)
    laps(p, lambda i: 26 * load - 44 * fast)
    threads(p, lambda i, j: -9 * load + (26 - 5 * j) * window(t - 0.06 * j, 0.45, 1.0, 1.3, 1.9))
    after = lambda j: spring(t, 1.66 + 0.05 * j, 1, 1.1, 1.9) * (1 - ss(2.5, 2.8, t))
    for i in range(5):  # sideways about the middle: what is left of the turn
        for j in range(4):
            a = TAU * i / 5 + 0.3
            v = -11 * fast + 26 * after(j)
            rot(p, f"thread_{i + 1}_{j + 1}", v * math.sin(a), 0, v * math.cos(a))
    scl(p, "heart", *[1 + 0.45 * fast] * 3)
    return p


def wisp_gather(t):
    """It takes up its threads one after another, each curling in under the bell, holds them all there, and lets them unroll
    again with a shiver at the end of each."""
    p = {}
    held = lambda i: sst(0.3 + 0.28 * i, 1.0 + 0.28 * i, t) * (1 - sst(3.2 + 0.24 * i, 3.9 + 0.24 * i, t))
    all_ = sum(held(i) for i in range(5)) / 5
    ring = lambda i, j: spring(t, 3.8 + 0.24 * i + 0.04 * j, 1, 2.6, 4) * (1 - ss(5.2, 5.6, t))
    for i in range(5):
        for j, deg in enumerate((34, 58, 66, 62)):
            rot(p, f"thread_{i + 1}_{j + 1}", *round_about(i, 5, -deg * held(i) if j == 0 else deg * held(i) + 9 * ring(i, j), 0.3))
    for i in range(4):
        for j in range(3):
            rot(p, f"arm_{i + 1}_{j + 1}", *round_about(i, 4, 11 * all_ * (1 + 0.4 * j), math.pi / 4))
    wisp_bell(p, 0.35 * all_)
    laps(p, lambda i: 14 * all_ + 8 * math.sin(TAU * (t / 1.6 + i / 8)) * all_)
    rot(p, "body", 0, 20 * all_, 4 * math.sin(TAU * t / 2.6) * all_)
    scl(p, "heart", *[1 + 0.3 * all_ * (1 + math.sin(TAU * t / 0.8)) / 2] * 3)
    return p


def wisp_shimmer(t):
    """A wave goes round its rim, three times, lifting each lappet and its lamp in turn, and the crown leans round with it."""
    p = {}
    on = window(t, 0.1, 0.9, 3.3, 4.2)
    a = TAU * 3 * sst(0.1, 4.2, t)
    laps(p, lambda i: -34 * max(0.0, math.cos(a - TAU * i / 8)) ** 3 * on + 8 * on,
         lambda i: -40 * max(0.0, math.cos(a - 0.5 - TAU * i / 8)) ** 3 * on)
    rot(p, "body", -9 * math.cos(a) * on, 0, 9 * math.sin(a) * on)
    threads(p, lambda i, j: 11 * max(0.0, math.cos(a - 0.35 * (j + 1) - TAU * i / 5)) * on)
    scl(p, "heart", *[1 + 0.2 * on * (1 + math.cos(a)) / 2] * 3)
    return p


# ================================================================ the Reedlance
REED = ("body_2", "body_3", "body_4", "body_5", "tail")
LEAVES = tuple(f"leaf_{i}" for i in range(1, 7))


def leaves(p, fn, t, x=0.0, z=0.0, lag=0.04):
    for i, b in enumerate(LEAVES):
        rot(p, b, x * fn(t - lag * i), 0, z * fn(t - lag * i))


def reed_fins(p, up=0.0, back=0.0):
    for s, k in LR:
        rot(p, f"fin_{s}", 0, -k * back, -k * up)


def gape(p, open_, out=0.0):
    rot(p, "jaw", 44 * open_)
    rot(p, "lip", -34 * open_)
    pos(p, "snout", 0, 0, -out)


def reed_perk(t):
    """It goes stiff as a stick, and its leaves stand up one after another from its head to its tail."""
    p = {}
    hold = lambda u: snap(u, 0.02, 0.06, 0.2) * (1 - sst(0.42, 0.62, u))
    leaves(p, hold, t, -36, 0, 0.022)
    rot(p, "body", -6 * hold(t), 7 * hold(t), 0)
    rot(p, "head", -13 * hold(t), -21 * hold(t), 0)
    rot(p, "barbel", -24 * hold(t))
    chain(p, REED, hold, t, x=2, y=-3, lag=0.015)
    reed_fins(p, 24 * hold(t), -14 * hold(t))
    return p


def reed_look_up(t):
    """It rears its front third like a snake and sways it after what goes over."""
    p = {}
    up = sst(0.05, 0.8, t) * (1 - sst(1.95, 2.6, t))
    x = look(t, 0.3, 0.95, 1.85, 2.5)
    rot(p, "body", -44 * up, -17 * x, 0)
    rot(p, "body_2", 34 * up, 8 * x, 0)
    rot(p, "body_3", 13 * up, 7 * x, 0)
    rot(p, "head", 9 * up, -19 * x, 0)
    pos(p, "body", 0, 2.6 * up, 1.5 * up)
    chain(p, ("body_4", "body_5", "tail"), lambda u: look(u, 0.4, 1.1, 1.95, 2.4), t, y=13, lag=0.08)
    leaves(p, lambda u: sst(0.1, 0.8, u) * (1 - sst(1.9, 2.4, u)), t, 15, 0)
    reed_fins(p, 15 * up + 16 * math.sin(TAU * t / 0.4) * up)
    gape(p, 0.16 * up)
    return p


def reed_greet(t):
    """It lifts its front half out of line and bows with it, twice, a long slow S running down the rest and its leaves shaking."""
    p = {}
    up = sst(0.0, 0.28, t) * (1 - sst(1.0, 1.35, t))
    bow = bump(0.5, 0.15)(t) + bump(0.88, 0.15)(t)
    rot(p, "body", -36 * up + 27 * bow, 0, 0)
    pos(p, "body", 0, 2.4 * up - 1.2 * bow, 1.2 * up)
    rot(p, "body_2", 27 * up - 15 * bow, 0, 0)
    rot(p, "body_3", 12 * up - 9 * bow, 0, 0)
    s = lambda u: math.sin(TAU * u / 1.0) * window(u, 0.0, 0.3, 0.85, 1.2)
    chain(p, ("body",) + REED, s, t, y=15, lag=0.13, grow=0.12)
    rot(p, "head", 25 * bow, -13 * s(t), 0)
    leaves(p, lambda u: math.sin(TAU * u / 0.14) * window(u, 0.25, 0.4, 0.8, 1.1), t, 9, 24, 0.05)
    reed_fins(p, 22 * window(t, 0.1, 0.3, 0.9, 1.2))
    rot(p, "barbel", 19 * math.sin(TAU * t / 0.3) * window(t, 0.2, 0.35, 0.9, 1.1))
    return p


def reed_play(t):
    """It catches sight of its own tail, bends right round after it into a ring and goes round twice, never nearer; then it
    lets go and cracks out straight."""
    p = {}
    ring = window(t, 0.1, 0.5, 1.45, 1.66)
    u = sst(0.3, 1.6, t)
    crack = lambda q: spring(q, 1.62, 1, 2.6, 3.6) * (1 - ss(2.1, 2.3, q))
    for b, deg in zip(("body",) + REED, (-20, 58, 62, 60, 56, 30)):
        rot(p, b, 0, deg * ring, 0)
    rot(p, "head", 0, -26 * ring, 0)
    rot(p, "root", 0, -720 * u, 9 * math.sin(TAU * 2 * u) * ring)
    pos(p, "root", 0, 2.2 * ring, 0)
    chain(p, REED, crack, t, y=-32, lag=0.04, grow=0.15)
    leaves(p, lambda q: window(q, 0.3, 0.6, 1.45, 1.66), t, 26, 0)
    leaves(p, crack, t, -19, 0)
    gape(p, 0.75 * ring * (0.5 + 0.5 * math.sin(TAU * t / 0.3)) + 0.4 * bump(1.7, 0.1)(t), 0.8 * ring)
    reed_fins(p, 17 * ring, 20 * ring)
    return p


def reed_ripple(t):
    """One long wave from nose to tail, rolling it half onto its side as it passes, and its leaves lie over and stand again."""
    p = {}
    w = lambda u: math.sin(TAU * u / 1.7) * window(u, 0.0, 0.8, 2.6, 3.5)
    chain(p, ("body",) + REED, w, t, y=12, z=6, lag=0.17, grow=0.13)
    rot(p, "body", 0, 0, 17 * w(t))
    rot(p, "head", 0, -11 * w(t), 0)
    leaves(p, w, t, 7, 27, 0.16)
    reed_fins(p, 13 * w(t))
    return p


def reed_yawn(t):
    """The tube opens, and goes on opening, and shoots out as far as it will go; its throat works; it shuts it, and shivers."""
    p = {}
    o = sst(0.2, 1.1, t) * (1 - snap(t, 1.75, 0.09, 0.15))
    shiver = lambda u: math.sin(TAU * u / 0.13) * window(u, 1.95, 2.05, 2.35, 2.6)
    gape(p, 1.25 * o, 2.6 * o)
    rot(p, "head", -24 * o + 9 * bump(1.86, 0.1)(t), 0, 0)
    rot(p, "body", -8 * o, 0, 0)
    chain(p, REED, lambda u: sst(0.3, 1.1, u) * (1 - sst(1.7, 2.0, u)), t, x=6, lag=0.05)
    chain(p, REED, shiver, t, y=8, lag=0.03)
    leaves(p, lambda u: sst(0.3, 1.1, u) * (1 - sst(1.7, 1.95, u)), t, -24, 0)
    leaves(p, shiver, t, 0, 19)
    reed_fins(p, 30 * o + 12 * shiver(t))
    return p


def lurk_peek(t):
    """Upright among the tendrils it bends only its head up out of the line, looks one way, looks the other with its body still,
    and lets it sink back until it is a reed again."""
    p = {}
    up = sst(0.1, 0.8, t) * (1 - sst(3.2, 4.1, t))
    x = look(t, 1.0, 1.3, 2.5, 3.2)
    rot(p, "body", -19 * up, 0, 9 * x)
    rot(p, "head", -52 * up, 0, 21 * x)  # nose down it stands: its sideways look is a roll here
    rot(p, "body_2", 17 * up, 0, 0)
    rot(p, "barbel", 0, 0, 17 * math.sin(TAU * t / 0.7) * up)
    gape(p, 0.22 * bump(1.75, 0.12)(t) + 0.22 * bump(2.0, 0.12)(t))
    reed_fins(p, 13 * up + 12 * math.sin(TAU * t / 0.5) * up)
    leaves(p, lambda u: sst(0.2, 0.9, u) * (1 - sst(3.1, 3.8, u)), t, 8, 0)
    return p


def lurk_gust(t):
    """A current comes by and it goes over with it as the tendrils do, slowly, tail farthest, all its leaves streaming, and
    swings back past upright."""
    p = {}
    g = lambda u: sst(0.2, 1.3, u) * (1 - sst(2.0, 2.9, u)) + 0.6 * spring(u, 2.7, 1, 0.6, 1.3) * (1 - ss(4.3, 4.9, u))
    chain(p, ("body",) + REED, g, t, x=5, y=9, lag=0.12, grow=0.16)
    leaves(p, g, t, 21, 24, 0.08)
    leaves(p, lambda u: math.sin(TAU * u / 0.22) * window(u, 0.7, 1.2, 2.0, 2.5), t, 5, 10, 0.05)
    reed_fins(p, -14 * g(t), 22 * g(t))
    return p


# ================================================================ the Gloamfish
def lamp(p, bright=0.0, stalk=0.0, side=0.0, tip=0.0):
    """Its lamp brighter (1 is twice the halo) or out (-1); the stalk forward (+) or back, to its left (+), and its tip."""
    scl(p, "lamp", *[1 + 0.22 * bright] * 3)
    scl(p, "halo", *[max(0.05, 1 + bright)] * 3)
    rot(p, "stalk", stalk, 0, side)
    rot(p, "stalk_tip", tip, 0, 0.7 * side)


def gloam_veils(p, up=0.0, fore=0.0, tip=0.8, odd=0.0):
    for s, k in LR:
        rot(p, f"veil_{s}", 0, k * fore, -k * (up + k * odd))
        rot(p, f"veil_{s}_tip", 0, 0.5 * k * fore, -k * tip * (up + k * odd))


def gloam_tail(p, fn, t, y=0.0, x=0.0, lag=0.08):
    chain(p, ("tail", "tail_tip"), fn, t, x=x, y=y, lag=lag, grow=0.5)


def gloam_perk(t):
    """Its light goes out. It hangs there, jaw shut, stalk up; and one blink of the lamp, to see."""
    p = {}
    a = snap(t, 0.02, 0.05, 0.2) * (1 - sst(0.5, 0.7, t))
    blink = bump(0.38, 0.06)(t)
    lamp(p, -0.95 * a + 1.5 * blink, -26 * a, 0, -34 * a)
    rot(p, "jaw", -13 * a)
    rot(p, "body", -9 * a, -11 * a, 0)
    pos(p, "body", 0, 0.7 * a, 0.8 * a)
    gloam_veils(p, 29 * a, 19 * a)
    rot(p, "crest", 0, 0, 7 * a)
    gloam_tail(p, lambda u: snap(u, 0.03, 0.05, 0.2) * (1 - sst(0.45, 0.6, u)), t, 9, 0, 0.012)
    return p


def gloam_look_up(t):
    """It holds its lamp up over its head like someone on a stair, and turns it one way and the other."""
    p = {}
    up = sst(0.05, 0.75, t) * (1 - sst(1.95, 2.5, t))
    x = look(t, 0.35, 0.9, 1.8, 2.4)
    rot(p, "body", -36 * up, -15 * x, 6 * x)
    pos(p, "body", 0, -0.8 * up, 0.6 * up)
    lamp(p, 0.55 * up, -30 * up, 25 * x, -38 * up)
    rot(p, "jaw", 17 * up)
    gloam_veils(p, 9 * up + 16 * math.sin(TAU * t / 0.8) * up)
    gloam_tail(p, lambda u: look(u, 0.4, 1.0, 1.85, 2.3), t, 15, 0)
    gloam_tail(p, lambda u: sst(0.1, 0.8, u) * (1 - sst(1.9, 2.3, u)), t, 0, 13)
    return p


def gloam_greet(t):
    """It lowers its lamp to the other and flashes it: short, short, long."""
    p = {}
    bow = sst(0.0, 0.3, t) * (1 - sst(1.25, 1.6, t))
    sig = bump(0.38, 0.09)(t) + bump(0.62, 0.09)(t) + window(t, 0.8, 0.88, 1.15, 1.28)
    lamp(p, -0.55 * bow + 1.35 * sig, 27 * bow + 7 * sig, 0, 21 * bow)
    rot(p, "body", 13 * bow - 5 * sig, 0, 0)
    pos(p, "body", 0, 0.5 * sig, -1.0 * bow)
    rot(p, "jaw", 11 * sig)
    gloam_veils(p, 21 * bow + 9 * sig, 14 * bow)
    rot(p, "crest", 0, 0, 13 * math.sin(TAU * t / 0.5) * bow)
    gloam_tail(p, lambda u: math.sin(TAU * u / 0.42) * window(u, 0.1, 0.3, 1.2, 1.45), t, 13)
    return p


def gloam_play(t):
    """It goes for its own lamp: snaps, and the lamp swings off left; snaps again, and it swings right; goes right round after
    it; and the lamp comes back and bumps it on the nose."""
    p = {}
    s1, s2, s3 = bump(0.3, 0.13)(t), bump(0.66, 0.13)(t), bump(1.42, 0.1)(t)
    u = sst(0.78, 1.44, t)
    spin = window(t, 0.8, 0.95, 1.25, 1.45)
    bonk = bump(1.74, 0.08)(t)
    dazed = spring(t, 1.74, 1, 1.8, 2.6) * (1 - ss(2.35, 2.6, t))
    rot(p, "body", -8 * (s1 + s2) + 11 * bonk, -30 * s1 + 30 * s2 - 360 * u, 14 * spin + 14 * dazed)
    pos(p, "body", 1.2 * (s1 - s2), 1.2 * spin + 0.9 * dazed, -2.3 * (s1 + s2 + s3) + 1.8 * bonk)
    rot(p, "jaw", 38 * (window(t, 0.12, 0.24, 0.27, 0.32) + window(t, 0.48, 0.6, 0.63, 0.68) + window(t, 1.0, 1.36, 1.38, 1.44)) + 17 * abs(dazed))
    lamp(p, 0.4 * (s1 + s2 + s3) + 1.1 * bonk - 0.5 * window(t, 1.8, 1.9, 2.2, 2.5), 13 * spin + 46 * bonk - 24 * s3,
         36 * s1 - 36 * s2 + 27 * spin + 19 * dazed, 30 * bonk)
    gloam_veils(p, 24 * (s1 + s2 + s3) - 14 * spin + 22 * bonk, -20 * spin, 0.8, 19 * dazed)
    gloam_tail(p, lambda q: bump(0.28, 0.14)(q) - bump(0.64, 0.14)(q) + 1.3 * window(q, 0.85, 1.0, 1.25, 1.45) + spring(q, 1.74, 0.7, 1.8, 2.6) * (1 - ss(2.3, 2.5, q)), t, 27)
    return p


def gloam_angle(t):
    """It fishes. It hangs dead still with its lamp let down in front of its teeth and jigs it, tick, tick; the jaw comes
    open by a crack at a time; the lamp whips away, the jaw snaps to, and it chews on whatever that was."""
    p = {}
    set_ = sst(0.2, 1.0, t) * (1 - snap(t, 3.4, 0.07, 0.15))
    jig = sum(bump(c, 0.09)(t) for c in (1.3, 1.52, 2.05, 2.27, 2.85))
    snap_ = bump(3.46, 0.1)(t)
    chew = (0.5 - 0.5 * math.cos(TAU * (t - 3.7) / 0.3)) * window(t, 3.68, 3.75, 4.5, 4.62)
    lamp(p, 0.25 * set_ + 0.45 * jig - 0.7 * window(t, 3.4, 3.48, 3.7, 4.1), 33 * set_ - 12 * jig - 42 * snap_, 0, 27 * set_ - 9 * jig - 20 * snap_)
    rot(p, "body", 7 * set_ - 15 * snap_, 0, 4 * math.sin(TAU * t / 0.6) * window(t, 3.7, 3.8, 4.4, 4.7))
    pos(p, "body", 0, -0.8 * set_, 1.0 * set_ - 4.0 * snap_)
    rot(p, "jaw", 9 * set_ * (sst(1.4, 1.6, t) + sst(2.1, 2.3, t) + sst(2.9, 3.1, t)) + 21 * bump(3.38, 0.06)(t) + 15 * chew)
    scl(p, "belly", 1 + 0.10 * chew, 1 + 0.16 * window(t, 4.4, 4.6, 4.75, 5.0), 1)
    gloam_veils(p, -8 * set_ + 32 * snap_ + 5 * chew, -14 * set_ - 14 * snap_)
    gloam_tail(p, lambda u: bump(3.42, 0.1)(u) - bump(3.62, 0.12)(u), t, 30)
    return p


def gloam_flicker(t):
    """Its lamp gives out. It goes dark, squints up at it, gives its head a shake, then a harder one; the lamp sputters, and
    comes back brighter than before, and it backs off from it."""
    p = {}
    dark = window(t, 0.32, 0.4, 2.1, 2.2)
    sputter = bump(0.12, 0.05)(t) + bump(0.24, 0.05)(t) - bump(1.82, 0.04)(t) - bump(1.95, 0.04)(t)
    squint = window(t, 0.6, 0.9, 1.15, 1.3)
    k = math.sin(TAU * t / 0.16) * (0.6 * window(t, 1.2, 1.27, 1.42, 1.5) + window(t, 1.6, 1.67, 1.88, 1.98))
    back = snap(t, 2.12, 0.1, 0.25) * (1 - sst(2.6, 3.2, t))
    lamp(p, -0.95 * dark - 0.6 * sputter + 1.1 * back, 17 * squint - 9 * back, -21 * k, 24 * squint)
    rot(p, "body", -19 * squint - 11 * back, 15 * k, 9 * k)
    pos(p, "body", 0, 0, 1.9 * back)
    rot(p, "jaw", -6 * squint + 20 * back + 8 * abs(k))
    gloam_veils(p, 10 * squint + 25 * back, 13 * back, 0.8, 15 * k)
    gloam_tail(p, lambda u: math.sin(TAU * u / 0.16) * (0.6 * window(u, 1.2, 1.27, 1.42, 1.5) + window(u, 1.6, 1.67, 1.88, 1.98)), t, -12, 0, 0.04)
    return p


def gloam_yawn(t):
    """All those needles, once, as wide as they go; the veils stretch and spread; it shuts them up again and settles."""
    p = {}
    o = sst(0.2, 1.2, t) * (1 - sst(1.8, 2.15, t))
    rot(p, "jaw", 47 * o + 5 * math.sin(TAU * t / 0.12) * window(t, 1.2, 1.35, 1.7, 1.85))
    rot(p, "head", -19 * o, 0, 0)
    rot(p, "body", -8 * o + 5 * bump(2.25, 0.2)(t), 0, 0)
    lamp(p, 0.35 * o, -23 * o, 0, -13 * o)
    gloam_veils(p, 34 * o, 25 * o)
    scl(p, "crest", 1, 1 + 0.2 * o, 1)
    gloam_tail(p, lambda u: sst(0.3, 1.2, u) * (1 - sst(1.8, 2.2, u)), t, 0, -11)
    gloam_tail(p, lambda u: spring(u, 2.1, 1, 2.0, 3.5) * (1 - ss(2.7, 2.9, u)), t, 17)
    return p


# ================================================================ the Skylance
LANCE = ("body_2", "body_3", "tail")


def sail(p, open_, lean=0.0):
    """1 its sail as it stands, 0.3 folded."""
    scl(p, "sail", 1, open_, 1)
    rot(p, "sail", 0, 0, lean)


def lance_fins(p, up=0.0, back=0.0):
    for s, k in LR:
        rot(p, f"fin_{s}", 0, -k * back, -k * up)


def streamers(p, fn, t, y=0.0, part=0.0, lag=0.05):
    for s, k in (("u", 1), ("d", -1)):
        rot(p, f"lobe_{s}", k * part * fn(t), 0.4 * y * fn(t), 0)
        rot(p, f"streamer_{s}", 0, y * fn(t - lag), 0)
        rot(p, f"streamer_{s}_tip", 0, 1.3 * y * fn(t - 2 * lag), 0)


def lance_perk(t):
    """The sail goes up like a blade out of a sheath, the bill comes up, the tail spreads."""
    p = {}
    a = snap(t, 0.02, 0.05, 0.25) * (1 - sst(0.4, 0.6, t))
    sail(p, 1 + 0.32 * a, 4 * a)
    rot(p, "body", -9 * a, 0, 0)
    rot(p, "head", -10 * a, -11 * a, 0)
    lance_fins(p, 23 * a, -24 * a)
    scl(p, "gills", 1 + 0.2 * a, 1, 1)
    chain(p, LANCE, lambda u: snap(u, 0.02, 0.05, 0.25) * (1 - sst(0.38, 0.56, u)), t, x=4, lag=0.012)
    streamers(p, lambda u: snap(u, 0.03, 0.05, 0.25) * (1 - sst(0.38, 0.55, u)), t, 0, 17, 0.01)
    return p


def lance_look_up(t):
    """Its eyes are on its sides, so it lies over on one of them to see what is above it, coasts so, and rolls upright."""
    p = {}
    over = sst(0.05, 0.6, t) * (1 - sst(1.8, 2.3, t))
    x = look(t, 0.5, 0.95, 1.7, 2.2)
    rot(p, "body", -5 * over, -7 * x, 72 * over + 7 * x)
    pos(p, "body", -1.0 * over, 0.7 * over, 0)
    rot(p, "head", -9 * x, 0, 0)
    sail(p, 1 - 0.45 * over, -9 * over)
    lance_fins(p, 19 * over, -13 * over)
    chain(p, LANCE, lambda u: look(u, 0.5, 1.0, 1.75, 2.2), t, x=5, lag=0.05)
    chain(p, LANCE, lambda u: math.sin(TAU * u / 1.0) * window(u, 0.4, 0.7, 1.6, 2.0), t, y=4, lag=0.08)
    streamers(p, lambda u: math.sin(TAU * u / 1.0) * window(u, 0.4, 0.7, 1.6, 2.0), t, 13)
    return p


def lance_greet(t):
    """The bill goes up, sweeps down across and to the side, and the sail is shown full."""
    p = {}
    up = window(t, 0.0, 0.22, 0.42, 0.6)
    sweep = window(t, 0.46, 0.68, 0.8, 1.12)
    rot(p, "body", -30 * up + 17 * sweep, 25 * sweep, -13 * sweep)
    pos(p, "body", 0, 1.2 * up - 0.7 * sweep, 0)
    rot(p, "head", -16 * up + 9 * sweep, 12 * sweep, 0)
    rot(p, "jaw", 9 * window(t, 0.7, 0.75, 0.8, 0.9))
    sail(p, 1 + 0.3 * window(t, 0.05, 0.25, 0.85, 1.1), -8 * sweep)
    lance_fins(p, 27 * up + 15 * sweep, -20 * up)
    chain(p, LANCE, lambda u: window(u, 0.0, 0.22, 0.42, 0.6), t, x=11, lag=0.03)
    chain(p, LANCE, lambda u: window(u, 0.46, 0.68, 0.8, 1.05), t, y=-13, lag=0.04)
    streamers(p, lambda u: math.sin(TAU * u / 0.55) * window(u, 0.1, 0.3, 0.85, 1.05), t, 22, 0)
    return p


def lance_play(t):
    """Sail shut, it coils its tail and leaps: up, over the top and down head first, throws the sail open to catch itself, and
    the tail cracks behind."""
    p = {}
    load = window(t, 0.0, 0.22, 0.27, 0.4)
    u = sst(0.3, 1.15, t)
    high = arc(t, 0.28, 1.5) ** 0.85
    catch = snap(t, 1.1, 0.1, 0.35) * (1 - sst(1.45, 1.75, t))
    rot(p, "body", 13 * load - 360 * u - 11 * catch, 0, 0)
    pos(p, "body", 0, -1.7 * load + 12 * high, 2.0 * load - 4.0 * math.sin(TAU * u) * high)
    sail(p, 1 - 0.65 * window(t, 0.05, 0.3, 0.98, 1.12) + 0.35 * catch, 0)
    lance_fins(p, 29 * catch + 9 * load, 34 * window(t, 0.25, 0.4, 0.95, 1.1) - 21 * catch)
    chain(p, LANCE, lambda q: window(q, 0.02, 0.22, 0.26, 0.38), t, y=22, lag=0.02)
    chain(p, LANCE, lambda q: -window(q, 0.4, 0.6, 0.85, 1.05), t, x=13, lag=0.03)
    chain(p, LANCE, lambda q: spring(q, 1.14, 1, 3.0, 3.8) * (1 - ss(1.7, 1.9, q)), t, y=26, lag=0.03)
    streamers(p, lambda q: spring(q, 1.18, 1, 3.0, 3.4) * (1 - ss(1.7, 1.85, q)), t, 34, 0, 0.04)
    streamers(p, lambda q: window(q, 0.3, 0.45, 0.9, 1.1), t, 0, -22)
    rot(p, "jaw", 13 * catch)
    return p


def lance_fan(t):
    """It airs its sail: folds it right down, runs it up as far as it goes, trembling, and a shiver runs off down its flank to
    the ends of its streamers."""
    p = {}
    shut = window(t, 0.2, 0.7, 0.95, 1.15)
    full = sst(0.98, 1.45, t) * (1 - sst(2.3, 2.9, t))
    sail(p, 1 - 0.65 * shut + 0.36 * full, 6 * math.sin(TAU * t / 0.12) * window(t, 1.35, 1.5, 1.85, 2.1))
    rot(p, "body", 6 * shut - 6 * full, 0, 9 * math.sin(TAU * t / 1.6) * full)
    lance_fins(p, -10 * shut + 22 * full, 15 * shut - 14 * full)
    shiver = lambda u: math.sin(TAU * u / 0.15) * window(u, 1.85, 1.95, 2.25, 2.45)
    chain(p, LANCE, shiver, t, y=10, lag=0.05)
    streamers(p, lambda u: shiver(u - 0.15), t, 21, 0, 0.05)
    scl(p, "gills", 1 + 0.22 * full, 1, 1)
    rot(p, "keel", 0, 0, 11 * shiver(t))
    return p


def lance_slash(t):
    """It slashes as if through a shoal: to the left, to the right, draws back, and one long thrust."""
    p = {}
    c1, c2 = bump(0.42, 0.17)(t), bump(0.78, 0.17)(t)
    guard = window(t, 0.98, 1.22, 1.45, 1.55)
    thrust = snap(t, 1.5, 0.09, 0.12) * (1 - sst(1.78, 2.2, t))
    rot(p, "body", -13 * guard, -34 * c1 + 34 * c2, 21 * c1 - 21 * c2)
    rot(p, "head", -11 * guard + 5 * thrust, -17 * c1 + 17 * c2, 0)
    pos(p, "body", 0, 1.0 * guard, 3.2 * guard - 7.5 * thrust)
    sail(p, 1 + 0.22 * guard - 0.55 * thrust - 0.2 * (c1 + c2), -7 * (c1 - c2))
    lance_fins(p, 17 * (c1 + c2) + 23 * guard, -17 * guard + 34 * thrust)
    chain(p, LANCE, lambda u: bump(0.42, 0.17)(u) - bump(0.78, 0.17)(u), t, y=21, lag=0.035)
    chain(p, LANCE, lambda u: window(u, 0.98, 1.22, 1.42, 1.52), t, y=-17, lag=0.02)
    chain(p, LANCE, lambda u: spring(u, 1.52, 1, 4, 5) * (1 - ss(2.0, 2.2, u)), t, y=19, lag=0.03)
    streamers(p, lambda u: bump(0.44, 0.17)(u) - bump(0.8, 0.17)(u) + spring(u, 1.55, 1, 3, 4) * (1 - ss(2.0, 2.15, u)), t, 24)
    rot(p, "jaw", 12 * thrust)
    return p


# base clip -> (name, seconds, frames a second, pose)
CLIPS = {
    "tideray": {"glide": (("perk", 0.65, 50, tide_perk), ("look_up", 2.7, 24, tide_look_up), ("greet", 1.5, 40, tide_greet), ("play", 2.0, 40, tide_play),
                          ("tail_up", 2.0, 50, tide_tail_up), ("lash", 0.85, 60, tide_lash),
                          ("glide_belly", 4.6, 24, tide_belly), ("glide_scoop", 3.1, 40, tide_scoop)),
                "rest": (("rest_bury", 5.4, 40, tide_bury), ("rest_peek", 3.9, 30, tide_peek))},
    "bellfish": {"glide": (("perk", 0.65, 50, bell_perk), ("look_up", 2.55, 24, bell_look_up), ("greet", 1.4, 40, bell_greet), ("play", 2.45, 45, bell_play),
                           ("glide_hiccup", 4.0, 40, bell_hiccup), ("glide_polish", 4.1, 36, bell_polish), ("glide_nod", 5.1, 30, bell_nod))},
    "deepwisp": {"sink": (("perk", 0.85, 40, wisp_perk), ("look_up", 2.9, 20, wisp_look_up), ("greet", 1.85, 30, wisp_greet), ("play", 2.9, 36, wisp_play),
                          ("sink_gather", 5.7, 20, wisp_gather), ("sink_shimmer", 4.4, 24, wisp_shimmer))},
    "reedlance": {"glide": (("perk", 0.7, 50, reed_perk), ("look_up", 2.75, 24, reed_look_up), ("greet", 1.4, 50, reed_greet), ("play", 2.4, 45, reed_play),
                            ("glide_ripple", 3.7, 24, reed_ripple), ("glide_yawn", 2.8, 50, reed_yawn)),
                  "lurk": (("lurk_peek", 4.3, 24, lurk_peek), ("lurk_gust", 5.0, 30, lurk_gust))},
    "gloamfish": {"glide": (("perk", 0.75, 50, gloam_perk), ("look_up", 2.6, 24, gloam_look_up), ("greet", 1.65, 40, gloam_greet), ("play", 2.65, 45, gloam_play),
                            ("glide_angle", 5.1, 40, gloam_angle), ("glide_flicker", 3.3, 50, gloam_flicker), ("glide_yawn", 3.0, 45, gloam_yawn))},
    "skylance": {"glide": (("perk", 0.65, 50, lance_perk), ("look_up", 2.4, 24, lance_look_up), ("greet", 1.2, 40, lance_greet), ("play", 1.95, 45, lance_play),
                           ("glide_fan", 3.0, 50, lance_fan), ("glide_slash", 2.3, 45, lance_slash))},
}

# Clips that take over from another in mid-pose: they begin as they are, not from the idle.
GOES_ON = (tide_lash,)


def main(models):
    for model in models:
        for base, clips in CLIPS[model].items():
            m = Moments(model, base)
            write(model, {n: unwind(m.once(length, fn, fps=fps, ease=0.08, start=m.once(length, fn, fps=fps, loop=True) if fn in GOES_ON else None))
                          for n, length, fps, fn in clips})


if __name__ == "__main__":
    main(sys.argv[1:] or CLIPS)
