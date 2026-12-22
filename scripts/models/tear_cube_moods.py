#!/usr/bin/env python3
"""The Tear Cube's moods: doze (a puddle, its core sunk in it), doze_in, wake, perk, look_up, greet and play, over the first pose
of its idle (moments.Moments). The skin moves first and the inside follows a beat behind, as in tear_cube_anims.py; the
core's steady turn and the motes' orbits are the life layer's.

Run after tear_cube.py and tear_cube_anims.py:  python3 scripts/models/tear_cube_moods.py
"""
import math

from animlib import TAU, bump, write
from moments import Moments, arc, snap
from posekit import merge, pos, rot, scl, settle, ss, sst, window

M = "tear_cube"
HALF = 4.3  # from its middle to its edge along the floor
DRIPS, MOTES = ("drip_1", "drip_2", "drip_3"), (("mote_1", 1), ("mote_2", -1), ("mote_3", 2))


def body(p, tall=0.0, lag=0.0, dx=0.0, dz=0.0):
    """The skin drawn up (+) or pressed down (-) by `tall`, giving or taking width so it holds the same tears; the inside
    thrown up by `lag` px and off to dx, dz."""
    y = 1 + tall
    w = y ** -0.5
    scl(p, "shell", w, y, w)
    pos(p, "inner", dx, 4 * tall + lag, dz)
    scl(p, "inner", min(1.12, w), max(0.5, min(1.12, y)), min(1.12, w))


def lean(p, x=0.0, z=0.0):
    """Tipped over an edge that stays on the floor: x nose-down, z to its left."""
    rot(p, "root", x, 0, z)
    pos(p, "root", 0, HALF * (abs(math.sin(math.radians(x))) + abs(math.sin(math.radians(z)))), 0)


def spread(p, r, up=0.0):
    """The motes out from the core by r px, and up."""
    for n, k in MOTES:
        scl(p, n, 1 + 0.3 * r, 1 + 0.12 * r, 1 + 0.3 * r)
        pos(p, n, 0, up * (1 + 0.25 * k), 0)


def drips(p, w, y):
    for d in DRIPS:
        scl(p, d, w, y, w)


# ---------------------------------------------------------------- asleep
FLAT = 0.40  # the puddle's height, of the whole cube's
DL = 5.0


def puddle(t=0.0):
    """Run out flat, the core and its tears lying in it; a breath swells it, slow and large, and rolls round its rim."""
    p = {}
    b = math.sin(TAU * t / DL)
    late = math.sin(TAU * t / DL - 0.9)
    y = FLAT + 0.05 * b
    scl(p, "shell", 1.30 - 0.05 * b, y, 1.30 - 0.05 * b)
    rot(p, "shell", 1.3 * math.sin(TAU * t / DL + 0.6), 0, 1.5 * math.cos(TAU * t / DL + 0.6))
    pos(p, "shell", 0, 0.16, 0)
    pos(p, "inner", 0.35 * math.sin(TAU * t / DL - 0.5), 4 * (FLAT - 1) + 0.05 + 0.22 * late, 0.3 * math.cos(TAU * t / DL - 0.5))
    scl(p, "inner", 1.08, 0.56 + 0.04 * late, 1.08)
    rot(p, "core", 5 * math.sin(TAU * t / DL - 1.2), 0, 8 * math.cos(TAU * t / DL - 1.2))
    for n, k in MOTES:
        pos(p, n, 0, 0.5 * math.sin(TAU * t / DL * abs(k) + k), 0)
        scl(p, n, 1.12, 0.9, 1.12)
    drips(p, 1.5, 0.12)
    return p


def blend(a, b, w):
    """From pose a to pose b by w(bone)."""
    out = {}
    for bone in set(a) | set(b):
        for ch in set(a.get(bone, {})) | set(b.get(bone, {})):
            rest = [1.0] * 3 if ch == "scale" else [0.0] * 3
            u = w(bone)
            out.setdefault(bone, {})[ch] = [x + (y - x) * u for x, y in zip(a.get(bone, {}).get(ch, rest), b.get(bone, {}).get(ch, rest))]
    return out


def main():
    m = Moments(M, "idle")
    asleep, awake = puddle(0), m.start

    def doze(t):
        return puddle(t)

    def doze_in(t):
        """It draws itself up in a long yawn, core rising, sways round once on its base, and lets go: down, out, a
        ripple back, and the core settles into it last."""
        fall = sst(0.72, 1.18, t) + 0.10 * settle(t, 1.1, 1, 2.2, 5) * (1 - ss(1.5, 1.68, t))
        sink = sst(0.74, 1.24, t)
        p = blend(awake, asleep, lambda b: fall if b in ("shell",) + DRIPS else sink)
        yawn = window(t, 0.05, 0.38, 0.5, 0.8)
        q = {}
        body(q, 0.24 * yawn, 0.9 * window(t, 0.12, 0.45, 0.55, 0.85), 0, 0)
        turn = window(t, 0.2, 0.42, 0.62, 0.92)
        lean(q, 9 * turn * math.sin(TAU * (t - 0.2) / 0.62), 9 * turn * math.cos(TAU * (t - 0.2) / 0.62))
        scl(q, "core", *[1 + 0.22 * yawn] * 3)
        spread(q, 0.6 * yawn, 0.5 * yawn)
        return merge(p, q)

    def wake(t):
        """The core knocks once and the puddle shivers; it springs up out of itself, too tall, sinks, and shakes the
        last of the sleep off side to side."""
        up = sst(0.2, 0.46, t)
        rise = sst(0.26, 0.56, t)
        p = blend(asleep, awake, lambda b: up if b in ("shell",) + DRIPS else rise)
        q = {}
        knock = bump(0.12, 0.09)(t)
        over = settle(t, 0.36, 1, 2.3, 4.2) * (1 - ss(0.95, 1.18, t))
        body(q, 0.42 * over, 1.0 * settle(t, 0.46, 1, 2.3, 4) * (1 - ss(0.95, 1.18, t)))
        scl(q, "core", *[1 + 0.35 * knock + 0.2 * max(0, over)] * 3)
        scl(q, "shell", 1 + 0.05 * knock, 1 - 0.12 * knock, 1 + 0.05 * knock)
        w = window(t, 0.58, 0.68, 0.86, 1.08)
        lean(q, 0, 8 * w * math.sin(TAU * (t - 0.58) / 0.2))
        pos(q, "inner", -0.6 * w * math.sin(TAU * (t - 0.63) / 0.2), 0, 0)
        spread(q, 0.4 * bump(0.5, 0.2)(t), 0.3 * bump(0.5, 0.2)(t))
        return merge(p, q)

    def perk(t):
        """It stands straight up out of its own shape, core shot to the top and staring, every mote stopped wide of it;
        holds, not a ripple; then sags back with a wobble."""
        p = {}
        a = snap(t, 0.02, 0.055, 0.28) * (1 - sst(0.38, 0.5, t))
        c = snap(t, 0.035, 0.06, 0.3) * (1 - sst(0.39, 0.54, t))
        sag = settle(t, 0.46, 1, 5, 7) * (1 - ss(0.52, 0.59, t))
        body(p, 0.27 * a - 0.14 * sag, 0.45 * c)
        scl(p, "core", *[1 + 0.24 * c] * 3)
        spread(p, 0.55 * c, 0.3 * c)
        drips(p, 1 - 0.3 * a, 1 + 1.3 * a)
        lean(p, -5 * a, 0)
        return p

    def look_up(t):
        """Something great goes over: it tips back off its front edge, drawn up tall, the core risen to the top and
        swelling as it stares; a shudder runs down it, and it comes down flat on its base."""
        p = {}
        up = sst(0.04, 0.34, t) * (1 - sst(1.18, 1.44, t))
        c = sst(0.12, 0.46, t) * (1 - sst(1.2, 1.5, t))
        fear = window(t, 0.66, 0.8, 1.1, 1.22)
        ring = settle(t, 1.42, 1, 4, 6.5) * (1 - ss(1.56, 1.68, t))
        body(p, 0.18 * up - 0.10 * fear + 0.03 * fear * math.sin(TAU * t / 0.09) - 0.16 * ring, 0.5 * c - 0.4 * fear, 0, 0.5 * up)
        lean(p, -13 * up, 1.2 * fear * math.sin(TAU * t / 0.11))
        scl(p, "core", *[1 + 0.3 * c] * 3)
        spread(p, 0.4 * c - 0.5 * fear, 0.4 * c)
        drips(p, 1, 1 + 0.9 * up)
        return p

    def greet(t):
        """To another cube: it gathers, reaches up and over toward it on its front edge, its core pressed to that side
        and flaring twice, and rocks back flat with a wobble."""
        p = {}
        dip = window(t, 0.0, 0.12, 0.16, 0.3)
        over = sst(0.14, 0.4, t) * (1 - sst(0.72, 0.94, t))
        beat = bump(0.47, 0.1)(t) + 0.85 * bump(0.67, 0.1)(t)
        ring = settle(t, 0.9, 1, 4.4, 6.5) * (1 - ss(1.08, 1.19, t))
        body(p, -0.18 * dip + 0.20 * over - 0.09 * beat - 0.24 * ring, 0.3 * over + 0.3 * beat + 0.5 * ring, 0, -0.5 * over - 0.1 * beat)
        lean(p, 17 * over + 4 * beat, 0)
        scl(p, "core", *[1 + 0.05 * over + 0.2 * beat] * 3)
        spread(p, 0.35 * beat, 0.2 * over)
        drips(p, 1, 1 + 1.4 * over)
        return p

    def play(t):
        """Down, quivering; up in a high turning leap, long, then round, its insides floating; a splat; a second little
        hop off the rebound the other way; and it stands ringing."""
        p = {}
        crouch = sst(0.0, 0.2, t) * (1 - sst(0.27, 0.36, t))
        h1, h2 = arc(t, 0.3, 0.98), arc(t, 1.14, 1.46)
        up1, down1 = window(t, 0.28, 0.36, 0.44, 0.62), window(t, 0.66, 0.84, 0.92, 0.98)
        hit1, hit2 = window(t, 0.95, 1.01, 1.04, 1.15), window(t, 1.43, 1.5, 1.52, 1.62)
        ring = settle(t, 1.56, 1, 3.8, 5) * (1 - ss(1.84, 1.98, t))
        quiver = crouch * math.sin(TAU * t / 0.07)
        tall = -0.36 * crouch + 0.02 * quiver + 0.30 * up1 - 0.08 * bump(0.64, 0.12)(t) + 0.13 * down1 - 0.44 * hit1 + 0.17 * h2 - 0.27 * hit2 + 0.17 * ring
        lag = -0.6 * crouch - 0.9 * up1 + 0.8 * window(t, 0.6, 0.78, 0.94, 1.0) - 0.5 * hit1 + 0.7 * h2 - 0.9 * ring
        body(p, tall, lag, 0.5 * math.sin(TAU * t / 0.34) * h1)
        pos(p, "root", 1.5 * h2, 9.0 * h1 + 3.2 * h2, 0)
        turn = 360 * sst(0.3, 0.96, t)
        rot(p, "shell", 0, turn, 0)  # on the skin and the inside, not the root: the idle has these two back at once
        rot(p, "inner", 0, 360 * sst(0.34, 1.12, t), 0)
        rot(p, "root", 0, 0, 7 * h1 * math.sin(TAU * (t - 0.3) / 0.68) - 11 * h2 * math.cos(math.pi * (t - 1.14) / 0.32))
        scl(p, "core", *[1 + 0.2 * h1 + 0.1 * hit1] * 3)
        spread(p, 0.3 * h1 + 0.8 * hit1 + 0.2 * h2, 0.5 * window(t, 0.6, 0.78, 0.94, 1.02))
        drips(p, 1 + 0.8 * (hit1 + hit2), 1 + 2.2 * h1 + h2 - 0.6 * hit1)
        return p

    clips = {"doze": m.once(DL, doze, loop=True, over={}, fps=10)}
    sleep = clips["doze"]
    clips["doze_in"] = m.once(1.7, doze_in, fps=30, end=sleep, loop="hold", over={}, ease=0.1)
    clips["wake"] = m.once(1.2, wake, fps=40, start=sleep, over={}, ease=0.1)
    for n, length, fn in (("perk", 0.6, perk), ("look_up", 1.7, look_up), ("greet", 1.2, greet), ("play", 2.0, play)):
        clips[n] = m.once(length, fn, fps=50 if n == "perk" else 40, ease=0.06)
    write(M, clips)


if __name__ == "__main__":
    main()
