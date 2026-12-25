#!/usr/bin/env python3
"""How a Veilwing hunts and keeps company on the wing (skylife/SkyDragon): it marks one skyfish and rolls over into its stoop,
takes it in its beak on opened wings, tosses it, catches it and gulps it down as a heron does; two that fly together dip a
wing to each other, and one rolls over the other's back.

All but `gape` and the dips are its whole body for as long as they last (DragonMotion.Nature.whole). The moments inside
`toss_gulp` (RELEASE, CAUGHT, GONE) and the length of `over_*` are known to SkyDragon and CatchLayer: change them together.

Usage (repo root): python3 scripts/models/veil_hunt_antics.py   (replaces only these clips; after veilwing_anims.py)
"""
import math
import os

os.environ.setdefault("OPENBLAS_NUM_THREADS", "1")

import animlib
import eyrie_sovereign_anims as E
import veilwing_anims as V
from dragon_stage import Pose, Stage, bump, ease, keys, ring, strike
from eyrie_sovereign_anims import breathe, face, grip, neck
from veilwing_anims import FINGERS, beat, ribbons, spines, stream, tail, vanes

TAU = 2 * math.pi
AIR = V.AIR
NECK = ["neck_1", "neck_2", "neck_3", "neck_4"]


def arms(p, up=0.0, sweep=0.0, fore=0.0, close=0.0, tip=0.0):
    """Both wings: up (+ raised over the back), sweep (+ drawn back), fore (+ the forearm folded in), close (the fingers), tip (+ bent up)."""
    p.both("wing_arm", 0, sweep, -up).both("wing_fore", 0, fore, -0.25 * up)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, -(60 - 14 * i) * close, -tip * (0.5 + 0.2 * i))
    p.both("primary", 0, -6 * close, -1.3 * tip)
    return p


def pinned(p, k):
    """Wings shut against its sides for the fall, k of the way: only their hands stand out behind."""
    p.both("wing_arm", 8 * k, 46 * k, -10 * k)
    p.both("wing_fore", 0, -126 * k, 6 * k)  # the elbow out ahead, the hand back along the flank
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, -(4 + 9 * i) * k, 3 * k)
    p.both("web_arm_tip", 60 * k).both("web_fore_tip", 50 * k)
    p.scale_both("web_arm", 1, 1, 1 - 0.22 * k).scale_both("web_fore", 1, 1, 1 - 0.45 * k)
    vanes(p, 0.8 * k)
    return p


def dive(p, t, u):
    """Falling on something: a shut wing, a straight neck, everything trembling."""
    s = lambda k, a: math.sin(TAU * (k * u - a))
    pinned(p, 1)
    p.both("wing_arm", 0, 0.8 * s(9, 0), 0.9 * s(9, 0.1))
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, 0, 1.6 * s(8, 0.12 * i))
    p.both("primary", 0, 0, 2.5 * s(12, 0))
    neck(p, 4, 0, -4, -8, -2, y=[0.6 * s(6, 0.1 * i) for i in range(5)])
    tail(p, lambda i: (0.6 * s(5, 0.1 * i), 1.6 * s(4, 0.09 * i)))
    p.both("foreleg_upper", 16).both("foreleg_lower", -14).both("hindleg_upper", 14)
    stream(p, u, 6, 0.45, 0.4)
    spines(p, lambda i: -0.6 + 0.12 * s(9, 0.11 * i))
    p.pos("root", 0.3 * s(7, 0), 0.5 * s(8, 0), 0)
    face(p, 3, 0, -0.9)


def mark(sx):
    def fn(p, t, u):
        """2.2 s: it has picked one. Everything slows: a last push, then both wings go up over its back and stay there; it leans
        to that side, the neck drawn into a hook over the drop and the head cocked, first one eye, then the other."""
        push = bump(0, 0.28, 0.32, 0.6, t)
        up = keys(t, (0.25, 0), (0.95, 1.06), (1.2, 1), (1.9, 0.94), (2.2, 0.85))
        k = keys(t, (0.1, 0), (0.75, 1.08), (1.0, 1), (2.2, 1))
        cock = V.step(t, (0.55, 1), (1.3, -0.8), (1.85, 0.3))
        arms(p, 44 * up - 24 * push, 6 * up, 0, 0.10 * up, 12 * up - 14 * push)
        p.rot("body", -9 * k + 5 * push, 0, 27 * sx * k)
        p.pos("root", 0, 4 * k - 4 * push, 0)
        neck(p, *(v * k for v in (-26, -16, 12, 26, 16)), y=[-3 * sx * k] * 5, z=[0, 0, -3 * sx * k, -6 * sx * k, (-12 + 20 * cock) * sx * k])
        spines(p, lambda i: 2.6 * keys(t - 0.05 * i, (0.35, 0), (0.7, 1.1), (0.9, 1), (2.2, 1)))
        tail(p, lambda i: ((2.2 - 0.5 * i) * k, 1.6 * sx * keys(t - 0.06 * i, (0.2, 0), (1.0, 1), (2.2, 0.5))))
        vanes(p, -0.4 * k, 14 * up, 8 * up)
        stream(p, t / 2.2, 2, 0.7)
        p.both("hindleg_upper", -10 * k)
        for f in E.LEGS:
            grip(p, f, 0.7 * bump(1.2, 1.4, 1.5, 1.8, t) - 0.5 * k)
        face(p, 0, 0, 0.9 * k)
        breathe(p, bump(0.4, 1.4, 1.8, 2.2, t), 2)
    return fn


def tip(sx):
    def fn(p, t, u):
        """1.3 s: over it goes: rolls right round on that side, the raised wings snapping shut as its back comes under, the nose
        already falling, and is straight as a spear before it is the right way up."""
        r = ease(0.0, 1.12, t)
        shut = keys(t, (0.12, 0), (0.62, 1.08), (0.8, 1), (1.3, 1))
        up = 1 - ease(0.05, 0.5, t)
        arms(p, 38 * up, 5 * up, 0, 0.1 * up, 10 * up)
        pinned(p, shut)
        nose = keys(t, (0, -0.25), (0.6, 1), (0.9, 0.8), (1.3, 0))
        p.rot("body", 30 * nose, 0, (27 + 333 * r) * sx)
        p.pos("root", 0, 4 * up + 5 * bump(0.1, 0.4, 0.5, 0.9, t), 0)
        neck(p, *(v * up for v in (-26, -16, 12, 26, 16)), z=[0, 0, 0, -8 * sx * bump(0.1, 0.4, 0.6, 0.9, t), -14 * sx * bump(0.1, 0.4, 0.6, 0.9, t)])
        neck(p, *(v * (1 - up) for v in (4, 0, -4, -8, -2)))
        spines(p, lambda i: 2.6 * up - 0.6 * (1 - up))
        tail(p, lambda i: (3.5 * bump(0.1 + 0.05 * i, 0.35 + 0.05 * i, 0.5 + 0.05 * i, 0.9 + 0.05 * i, t), 4 * sx * bump(0.05 * i, 0.3 + 0.05 * i, 0.6 + 0.05 * i, 0.9 + 0.05 * i, t)))
        p.both("foreleg_upper", 16 * shut).both("foreleg_lower", -14 * shut).both("hindleg_upper", 14 * shut - 10 * up)
        face(p, 3 * shut, 0, 0.9 * up - 0.9 * (1 - up))
    return fn


def gape(p, t, u):
    """0.6 s, over its fall: the neck draws in, the jaws come open, and at 0.45 it throws the whole length of its neck at it."""
    a, h = bump(0, 0.2, 0.26, 0.42, t), bump(0.26, 0.44, 0.46, 0.6, t)
    neck(p, *(v * a for v in (-18, -16, 4, 18, 14)))
    neck(p, *(v * h for v in (12, 10, 0, -10, -12)))
    face(p, 44 * bump(0.05, 0.3, 0.42, 0.5, t), 0.6 * h, -0.6 * a)
    p.pos("root", 0, 0, 5 * a - 8 * h)


def snatch(p, t, u):
    """1.8 s: it has it. The weight pulls its head down and back; both wings are flung open and take the whole of its fall, body
    reared, legs swung out under it; it hangs there with the thing across its beak; then one great beat takes it up and on."""
    hit = strike(0.0, 0.10, 0.55, t, 0.1)
    was = 1 - ease(0.0, 0.26, t)  # the fall it comes out of
    k = keys(t, (0.02, 0), (0.34, 1.12), (0.55, 1), (0.95, 0.95), (1.7, 0))
    lift = bump(0.85, 1.12, 1.16, 1.36, t)
    down = bump(1.14, 1.42, 1.48, 1.8, t)
    pinned(p, was)
    p.both("wing_arm", 22 * k, -10 * k, -(46 * k * (1 - 0.3 * down) + 14 * lift - 40 * down))  # cupped at the air, skin forward
    p.both("wing_fore", 8 * k, 0, -6 * k + 8 * down)
    for i, (f, _) in enumerate(FINGERS):
        late = keys(t - 0.03 * i, (0.06, 0), (0.42, 1.15), (0.65, 1), (0.95, 0.9), (1.7, 0))
        p.both(f, 0, 6 * late, -(9 + 5 * i) * late + 14 * bump(0.95, 1.18, 1.24, 1.42, t) - 14 * down)
    p.both("primary", 0, 0, -22 * k - 12 * down)
    p.both("web_arm", 9 * k).both("web_arm_tip", 20 * k).both("web_fore", 8 * k).both("web_fore_tip", 20 * k)
    vanes(p, -0.8 * k, 26 * k, 14 * k)
    p.rot("body", -44 * k + 8 * down)
    p.rot("chest", -6 * k)
    p.pos("root", 0, -7 * hit + 8 * down, 6 * k)
    neck(p, *(v * hit for v in (18, 14, 4, 4, 14)))
    neck(p, *(v * k for v in (-6, 6, 16, 18, 12)))
    face(p, 9 * ease(0, 0.1, t), 0.5 * hit, -0.8 * hit)
    p.both("foreleg_upper", -58 * k).both("foreleg_lower", 70 * k).both("forefoot", -40 * k)
    p.both("hindleg_upper", -56 * k).both("hindleg_lower", 30 * k).both("hindfoot", -24 * k)
    for f in E.LEGS:
        grip(p, f, -1.3 * bump(0.1, 0.35, 0.7, 1.1, t))
    tail(p, lambda i: ((6 - 0.4 * i) * keys(t - 0.05 * i, (0.05, 0), (0.4, 1), (0.8, 0.6), (1.4, -0.5), (1.8, 0)), 0))
    stream(p, t, 2, 1.4 * k)
    spines(p, lambda i: 2.3 * keys(t - 0.04 * i, (0.05, 0), (0.35, 1.1), (0.9, 1), (1.6, 0)))


RELEASE, CAUGHT, GONE = 13 / 20, 27 / 20, 36 / 20  # SkyDragon has them in ticks


def toss_gulp(p, t, u):
    """4.2 s, on held wings: the head sinks, and throws it straight up; the beak follows it, wide open; shuts on it end on; the
    neck stands up and works it down, one lump, two great swallows; then a shake from the crest to the tail's end."""
    glide = bump(0, 0.35, 3.7, 4.2, t)
    dip = bump(0.0, 0.36, 0.42, 0.62, t)
    fling = keys(t, (0.42, 0), (RELEASE, 1.1), (0.85, 0.95), (CAUGHT - 0.12, 0.9), (CAUGHT, 1.12), (1.7, 1.02), (2.5, 0.9), (2.95, 0))
    snap_ = strike(CAUGHT - 0.12, CAUGHT, CAUGHT + 0.35, t)
    sh = bump(2.95, 3.12, 3.55, 3.95, t)
    q = sh * math.sin(TAU * 5.5 * t)
    gulp = strike(1.62, 1.80, 2.12, t, 0.0) + 0.8 * strike(2.12, 2.30, 2.62, t, 0.0)
    # wings held wide and a little up, trembling at the ends, tilting to keep it under its prey; they give as it swallows
    arms(p, 13 * glide + 7 * bump(0.45, 0.7, 1.2, 1.6, t) - 8 * gulp - 5 * snap_, 0, 0, 0, 8 * glide + 5 * fling)
    p.both("wing_arm", 0, 0, 3 * q).both("wing_tip", 0, 0, 5 * q).both("primary", 0, 0, 7 * q)
    p.rot("body", 5 * dip - 15 * fling + 3 * gulp, 0, 3.5 * q)
    p.pos("root", 0, 3 * glide - 6 * dip + 5 * bump(0.45, 0.7, 0.9, 1.3, t) - 3 * gulp, 0)
    neck(p, *(v * dip for v in (24, 22, 10, 2, 16)))
    neck(p, *(v * fling for v in (-34, -26, -14, -8, -14)))
    neck(p, *(v * gulp for v in (12, 9, 5, -10, -16)))  # draws in, and is thrown up again
    neck(p, *(v * snap_ for v in (-6, -6, -4, -2, 8)))
    neck(p, z=[3 * q, 4 * q, 5 * q, 6 * q, 20 * q], y=[0, 0, 2 * q, 3 * q, 5 * q])
    jaw = 9 * (1 - ease(RELEASE - 0.08, RELEASE, t)) + 46 * bump(RELEASE - 0.12, RELEASE + 0.03, CAUGHT - 0.06, CAUGHT + 0.05, t) + 12 * bump(CAUGHT, CAUGHT + 0.08, GONE - 0.1, GONE + 0.05, t)
    face(p, jaw + 7 * bump(2.95, 3.05, 3.1, 3.2, t) + 4 * abs(q), 0.5 * snap_, 0.9 * bump(0.6, 0.75, 1.25, 1.4, t), 0.85 * bump(1.6, 1.8, 2.5, 2.8, t) + 0.8 * sh)
    # the lump, from the head's root down to the breast: each piece swells as it passes; the next one on is given its own size back
    size = [1.0] * 5
    for i in range(4):  # neck_4 first
        a = GONE - 0.12 + 0.20 * i
        size[3 - i] = 1 + 0.42 * bump(a, a + 0.17, a + 0.20, a + 0.40, t)
    for i, n in enumerate(NECK + ["head"]):
        k = size[i] / (size[i - 1] if i else 1.0)
        p.scale(n, k, k, 1)
    c = 1 + 0.05 * bump(2.45, 2.65, 2.75, 3.0, t)
    p.scale("chest", c, c, 1)
    p.scale("throat", 1 + 0.5 * bump(1.7, 1.9, 2.0, 2.3, t), 1 + 0.7 * bump(1.7, 1.9, 2.0, 2.3, t), 1)
    spines(p, lambda i: 1.8 * bump(0.5 + 0.03 * i, 0.7 + 0.03 * i, 1.3, 1.7, t) + (2.6 * bump(2.95 + 0.05 * i, 3.15 + 0.05 * i, 3.5, 4.05, t) + 0.4 * q))
    for i in range(8):
        d = bump(3.2 + 0.05 * i, 3.35 + 0.05 * i, 3.65 + 0.04 * i, 4.0 + 0.02 * i, t) * math.sin(TAU * 5 * (t - 0.05 * i))
        p.rot("tail_%d" % (i + 1), 2.2 * dip - 1.6 * fling, 4.5 * d, 0)
    ribbons(p, 0, 0, 1.2 * fling)
    vanes(p, -0.2 * glide, 7 * glide + 5 * q, 4 * glide)
    p.both("foreleg_upper", -14 * fling).both("foreleg_lower", 20 * fling)
    for f in E.LEGS:
        grip(p, f, 0.6 * gulp - 0.6 * bump(0.5, 0.7, 1.2, 1.5, t))


def dip(sx):
    def fn(p, t, u):
        """1.9 s, over its flight: up a little on the far side first, then the near wing goes down at the other, stays down, and
        comes up past level."""
        k = keys(t, (0, 0), (0.24, -0.22), (0.72, 1.1), (0.9, 1), (1.2, 1), (1.62, -0.12), (1.9, 0))
        late = keys(t, (0.08, 0), (0.34, -0.2), (0.84, 1.15), (1.05, 1), (1.3, 0.95), (1.72, -0.1), (1.9, 0))
        p.rot("body", -3 * k, 0, 42 * sx * k)
        p.pos("root", 0, -3 * abs(k), 0)
        p.side("wing_arm", sx, 0, 0, 12 * late).side("wing_tip", sx, 0, 0, 12 * late).side("primary", sx, 0, 0, 14 * late)
        p.side("wing_arm", -sx, 0, 0, -9 * late)
        neck(p, z=[0, -4 * sx * k, -8 * sx * k, -10 * sx * k, -14 * sx * k])
        neck(p, *(v * bump(0.75, 0.95, 1.05, 1.35, t) for v in (6, 5, 2, 2, 8)))
        spines(p, lambda i: 2.2 * bump(0.4 + 0.05 * i, 0.65 + 0.05 * i, 1.2, 1.7, t))
        tail(p, lambda i: (0, 2.4 * sx * keys(t - 0.05 * i, (0.1, 0), (0.7, 1), (1.2, 0.4), (1.7, -0.3), (1.9, 0))))
        ribbons(p, 0, 0, 1.6 * k)
    return fn


def over(sx):
    def fn(p, t, u):
        """4.5 s: away from the other first, on a hard beat; then up and right over on that side, on its back at 2.3 with its wings
        wide and its head thrown back to see the other under it; round, and level again on two slow beats."""
        r = ease(0.35, 4.25, t)
        fr = min(1, max(0, (t - 0.35) / 3.9))
        roll = bump(0.3, 0.9, 3.7, 4.3, t)
        back = bump(1.3, 2.1, 2.5, 3.3, t)
        away = bump(0, 0.35, 0.45, 0.85, t)
        work = (1 - 0.75 * roll)
        b = Pose()
        beat(b, (t / 1.5) % 1, 1.15 if t < 0.8 else 1.0)
        for n, v in b.r.items():
            p.rot(n, *(x * work for x in v))
        arms(p, 6 * roll - 12 * back, 5 * roll * (1 - back), 0, 0.16 * roll * (1 - back), 9 * roll)
        p.rot("body", -10 * bump(0.4, 1.0, 1.5, 2.3, t) + 7 * bump(2.5, 3.1, 3.4, 4.2, t), 0, (360 * r - 20 * away) * sx)
        p.pos("root", 0, 4 * away, 0)
        neck(p, *(v * back for v in (-14, -16, -14, -10, -6)))
        lean = bump(0.5, 1.0, 1.4, 1.9, t) + 0.8 * bump(2.7, 3.2, 3.5, 4.1, t)
        neck(p, y=[-5 * sx * lean] * 5, z=[0, 0, -7 * sx * lean, -10 * sx * lean, -16 * sx * lean])
        tail(p, lambda i: (-1.5 * roll, 3.2 * sx * keys(t - 0.07 * i, (0.3, 0), (0.9, 1), (2.3, 0.7), (3.4, 0.9), (4.4, 0))))
        vanes(p, -0.3 * roll, 10 * roll, 6 * roll)
        stream(p, t / 1.5, 1, 1.0)
        ribbons(p, 0, lambda k: 4 * sx * roll, 1.5 * roll)
        spines(p, lambda i: 2.0 * bump(0.6 + 0.05 * i, 1.0 + 0.05 * i, 3.3, 4.2, t))
        face(p, 5 * back, 0, 0.6 * back)
    return fn


def main():
    st = Stage("sky_dragon", E.LEGS, without=("heart", "spine", "pauldron"))
    st.clip("dive", 3.0, dive, loop=True, base=AIR)
    for sx, s in E.SIDES:
        st.clip("mark_" + s, 2.2, mark(sx), base=AIR)
        st.clip("tip_" + s, 1.3, tip(sx), base=AIR)
        st.clip("dip_" + s, 1.9, dip(sx), over=Pose())
        st.clip("over_" + s, 4.5, over(sx), base=AIR)
    st.clip("gape", 0.6, gape, over=Pose())
    st.clip("snatch", 1.8, snatch, base=AIR)
    st.clip("toss_gulp", 4.2, toss_gulp, base=AIR)
    animlib.write("sky_dragon", st.clips)


if __name__ == "__main__":
    main()
