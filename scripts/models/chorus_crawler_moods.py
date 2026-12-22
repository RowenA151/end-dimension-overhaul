#!/usr/bin/env python3
"""The Chorus Crawler's mood clips: doze, doze_in, wake, perk, look_up, cower, greet and play, made with crawler_moods.py's
Mood (a body pose over the main idle's first pose, and every foot placed). What makes them this creature's own: seven
segments that answer one after another, and two long antennae that say most of what it feels.

Run after chorus_crawler.py, which starts the animation file afresh:
    OPENBLAS_NUM_THREADS=1 python3 scripts/models/chorus_crawler_moods.py
Directions in the JSON: +X pitches nose-down (so it lifts a tail segment, which hangs from its front joint), -Y turns a
bone to the creature's left; left legs are geo +x.
"""
import itertools
import math

import numpy as np

from animlib import TAU, bump, sn, write
from crawler_moods import Mood, arc, part, plus, rot, snap
from posekit import ss, sst, window

M = "chorus_crawler"
CHAIN = ["fore_1", "fore_2", "body", "tail_1", "tail_2", "tail_3", "tail_4"]
N = len(CHAIN)
SIDES = (("left", 1), ("right", -1))
LEGS = [[(f"leg_{side}_{i}_1", [1, 2]), (f"leg_{side}_{i}_2", [2])] for side, _ in SIDES for i in range(1, N + 1)]
SEG = [k % N for k in range(2 * N)]              # a leg's segment, counted from the front
m = Mood(M, LEGS, keep=[("head", -1, ["mandible_left", "mandible_right", "head"]), ("tail_4", 1, ["feeler_left", "feeler_right"])], ease=.008)
clips = {}


def antennae(lift=0.0, spread=0.0, left=0.0, right=0.0):
    """lift: up and back (+) or down ahead (-); spread: apart; left, right: more lift for one of them."""
    return {"antenna_left": rot(-lift - left, -spread), "antenna_right": rot(-lift - right, spread)}


def jaws(open_):
    return {"mandible_left": rot(0, -open_), "mandible_right": rot(0, open_)}


def eyes(open_):
    """1 open, 0 shut to a slit."""
    s = .1 + .9 * min(1, max(0, open_))
    return {e: {"scale": [1, s, 1]} for e in ("eye_left", "eye_right")}


def bend(fn):
    """Each joint turned by fn(k) the way that winds the chain up toward the creature's left (the body itself stays)."""
    return {n: rot(0, (1 if k < 2 else -1) * fn(k)) for k, n in enumerate(CHAIN) if n != "body"}


def snake(t, period, amp, lag=.9, over=lambda k: 1.0):
    """A bend running back along it: every segment's own heading swings, one after another."""
    h = lambda k: amp * sn(period, t, -lag * k) * over(k)
    out = {n: rot(0, h(k) if n == "body" else h(k) - h(k + 1) if k < 2 else h(k) - h(k - 1)) for k, n in enumerate(CHAIN)}
    out["head"] = rot(0, -.6 * h(0))
    return out


def feelers(x, y):
    return {"feeler_left": rot(x, y), "feeler_right": rot(x, y * .8)}


# ---------------------------------------------------------------------- resting
# Asleep: wound into an open ring on its belly with its nose to its tail, legs folded away under its flanks, eyes shut,
# antennae laid back along itself. A slow breath runs from its tail to its head; now and then a leg kicks in a dream.
WIND = (27, 31, 0, 31, 33, 34, 34)
CURL = plus(bend(lambda k: WIND[k]), {"body": {"position": [3.0, -1.3, 0]}, "head": rot(4, 34)}, eyes(0), jaws(-4), feelers(4, -44))


def folded(k):
    """The added degrees that fold leg k flat along its flank: knee back and shin doubled under it, nothing out past the
    husk, nothing in the floor."""
    leg = LEGS[k]
    hip = m.rig.bones[leg[0][0]]["parent"]
    parent = m.rig.matrices({}, 0, m.override(CURL))[hip]
    husk = max(c["origin"][0] + c["size"][0] for b in (f"husk_{hip}", f"swell_{hip}") if b in m.rig.bones for c in m.rig.bones[b].get("cubes", []))
    pts = {b: np.array([[-(c["origin"][0] + c["size"][0] * i), c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * l, 1]
                        for c in m.rig.bones[b]["cubes"] for i in (0, 1) for j in (0, 1) for l in (0, 1)]).T for b, _ in leg}

    def cost(j):
        a = m.rig.local(leg[0][0], (0, j[0], j[1]))
        p = np.concatenate([a @ pts[leg[0][0]], a @ m.rig.local(leg[1][0], (0, 0, j[2])) @ pts[leg[1][0]]], 1)
        out, y = np.abs(p[0]), (parent @ p)[1]
        return np.maximum(0, out - husk - .35).max() * 3 + np.maximum(0, .06 - y).max() * 8 + .25 * y.mean() + .012 * abs(p[2].max() - p[2].min()) + .002 * sum(abs(a - b) for a, b in zip(j, home)) + (p[2].mean() < m.rig.bones[leg[0][0]]["pivot"][2])
    s = m.sides[k]
    home = (-80 * s, 0, 75 * s)  # swept back, the shin doubled: the least it has to move from how it stands
    j, step = home, 7.0
    while step > .4:
        near = [(cost(q), q) for q in (tuple(a + b * step for a, b in zip(j, d)) for d in itertools.product((-1, 0, 1), repeat=3))]
        c, q = min(near)
        j, step = (q, step) if q != j else (j, step / 2)
    return [a - b for a, b in zip(j, m.joints[k])]


def away(k, w):
    """Leg k folded away by w: its knee comes up as the shin doubles under, so that no foot goes through the floor."""
    return w, [a - m.sides[k] * b * math.sin(math.pi * w) for a, b in zip(FOLD[k], (0, 55, 0))]


def laid(name, sx):
    """An antenna laid back over the shoulder: the added degrees that rest its tip in the groove beside the ridge of the second husk."""
    mats = m.rig.matrices({}, 0, m.override(CURL))
    want, tip = (mats["fore_2"] @ [-sx * 1.35, 4.55, -2.2, 1])[:3], np.array([-sx * .9, 3.7, -12.2, 1])
    x0, y0, _ = m.start.get((name, "rotation"), [0, 0, 0])
    miss = lambda a: np.linalg.norm((mats["head"] @ m.rig.local(name, (a[0] + x0, a[1] + y0, 0)) @ tip)[:3] - want) + .002 * abs(a[1])
    a, step = min(((x, y) for x in range(-170, -90, 8) for y in range(-60, 61, 8)), key=miss), 4.0
    while step > .1:
        q = min(((a[0] + i * step, a[1] + j * step) for i in (-1, 0, 1) for j in (-1, 0, 1)), key=miss)
        a, step = (q, step) if q != a else (a, step / 2)
    return rot(*a)


FOLD = [folded(k) for k in range(2 * N)]
CURL = plus(CURL, {f"antenna_{side}": laid(f"antenna_{side}", s) for side, s in SIDES})
L = 5.0
breath = lambda t, k: 1 + .045 * sn(L, t, -.35 * (N - 1 - k))


def husks(t):
    return {f"husk_{n}": {"scale": [breath(t, k), breath(t, k), 1]} for k, n in enumerate(CHAIN) if n != "tail_1"}   # its life layer breathes tail_1


def pose(t):
    twitch = math.exp(-((t - 3.1) / .1) ** 2) * math.sin(TAU * (t - 3.1) / .14)
    return plus(CURL, husks(t), {"body": {"position": [0, .16 * sn(L, t), 0], "rotation": [0, 0, 1.2 * sn(L, t, -.6)]}, "head": rot(1.6 * sn(L, t, -1.4), 0)},
                bend(lambda k: 1.1 * sn(L, t, -.4 * k)), antennae(2.5 * sn(L, t, -1), 0, 9 * twitch, 0), feelers(2 * sn(L, t, -.5), 7 * twitch))


def curled(t, k):
    kick = arc(t, 3.12, 3.24) + .7 * arc(t, 3.26, 3.38) if k in (N + 3, N + 4) else 0
    return 1, [a - m.sides[k] * b * kick for a, b in zip(FOLD[k], (14, 9, -9))]


asleep = pose(0)
clips["doze"] = m.clip(L, pose, None, curled, loop=True)

# Settling: it draws up its front and gapes, antennae thrown back; then it winds itself down nose first, legs going under
# in a ripple, treads round once, lays the antennae back and shuts its eyes, opens one, and gives in.
L = 2.0
legs_in = lambda k: .5 + .045 * SEG[k] + (.05 if m.sides[k] < 0 else 0)


def pose(t):
    def w(b):
        if b.startswith("eye"):
            return 0
        if b.startswith("antenna"):
            return ss(1.25, 1.85, t) if b.endswith("left") else ss(1.35, 1.95, t)
        if b == "head" or b.startswith("mandible"):
            return sst(1.05, 1.8, t)
        if b == "body":
            return ss(.6, 1.5, t)
        k = CHAIN.index(b.replace("husk_", "")) if b.replace("husk_", "") in CHAIN else 6
        return sst(.55 + .05 * k, 1.45 + .06 * k, t)
    yawn = window(t, .04, .3, .46, .74)
    drowse = window(t, .3, .42, .5, .62) * .5 + ss(1.1, 1.3, t) - .7 * window(t, 1.42, 1.52, 1.66, 1.82)
    tread = window(t, .6, .85, 1.3, 1.7)
    return plus(part(asleep, w), eyes(1 - min(1, drowse)), {"fore_2": rot(-13 * yawn), "fore_1": rot(-11 * yawn), "head": rot(-9 * yawn, 0, 8 * yawn),
                                                            "body": {"position": [0, .35 * yawn - .12 * arc(t, 1.55, 1.8), .3 * yawn], "rotation": [0, 0, 4 * tread * sn(.42, t)]}},
                snake(t, .55, 5 * tread), jaws(30 * yawn), antennae(24 * yawn - 14 * tread, 18 * yawn), feelers(10 * yawn, 12 * tread * sn(.4, t)))


def scuttle(t, k, a, b):
    """The feet's quick little steps while the body winds or unwinds under them."""
    return .9 * window(t, a, a + .1, b - .15, b) * max(0, sn(.2, t, -.9 * SEG[k] + 1.6 * (k >= N)))


def foot(t, k):
    t0 = legs_in(k)
    w, yawn = ss(t0, t0 + .3, t), SEG[k] == 0
    return -.2 * w, .12 * w + scuttle(t, k, t0, 1.75) + yawn * 1.2 * arc(t, .1, .5), yawn * .8 * window(t, .1, .3, .4, .55), w


def hang(t, k):
    """Once its foot is in, the leg folds away."""
    return away(k, sst(legs_in(k) + .28, legs_in(k) + .72, t))


clips["doze_in"] = m.clip(L, pose, foot, hang, loop="hold")

# Waking: eyes and antennae first, a jolt along the ring; it springs open past straight and back, stands, stretches long
# with its front low and its tail up, and a shake runs back through it from the head.
L = 1.5


def pose(t):
    def w(b):
        if b.startswith("eye"):
            return 0
        if b.startswith(("antenna", "mandible")):
            return 1 - snap(t, .0, .08, .25)
        if b == "body":
            return 1 - ss(.16, .6, t)
        if b == "head":
            return 1 - snap(t, .08, .3, .15)
        k = CHAIN.index(b.replace("husk_", "")) if b.replace("husk_", "") in CHAIN else 6
        return 1 - snap(t, .14 + .03 * k, .34, .2)
    jolt, reach = arc(t, .02, .26), window(t, .58, .8, .9, 1.12)
    shake = lambda k: window(t, .96 + .03 * k, 1.02 + .03 * k, 1.1 + .03 * k, 1.28 + .03 * k)
    wob = lambda k: 9 * shake(k) * math.sin(TAU * t / .13 - .7 * k)
    return plus(part(asleep, w), eyes(ss(0, .05, t) - .85 * bump(.27, .07)(t)), {"body": {"position": [0, .9 * jolt - .45 * reach, -.6 * reach], "rotation": [-4 * jolt, 0, .5 * wob(2)]},
                                                                                "fore_1": rot(-8 * jolt), "head": rot(-16 * jolt - 14 * reach, 0, wob(0)), "tail_2": rot(9 * reach), "tail_3": rot(9 * reach), "tail_4": rot(9 * reach)},
                bend(lambda k: (1 if k % 2 else -1) * .8 * wob(k)), antennae(30 * snap(t, .0, .08, .3) * (1 - ss(.3, .7, t)) - 20 * reach + wob(-1), 14 * jolt + 10 * reach, wob(-1), -wob(-1)),
                jaws(14 * reach), feelers(12 * jolt, wob(7)))


def foot(t, k):
    t0, front = .22 + .03 * SEG[k], SEG[k] == 0
    w = 1 - ss(t0, t0 + .32, t)
    return -.2 * w, .12 * w + scuttle(t, k, .1, .62) + front * (arc(t, .62, .76) + arc(t, .98, 1.14)), front * 1.7 * window(t, .62, .76, .98, 1.14), w


clips["wake"] = m.clip(L, pose, foot, lambda t, k: away(k, 1 - ss(.04 + .015 * SEG[k], .24 + .015 * SEG[k], t)), ends=.12)

# ---------------------------------------------------------------------- alert and afraid
# Perk: the antennae spring straight up, the head and the front two segments after them, one front foot held off the
# ground; dead still but for one antenna turning; and it lets go from the head back.
L = .6


def pose(t):
    a = snap(t, 0, .06, .3) * (1 - sst(.38, .56, t))
    h = snap(t, .02, .07, .22) * (1 - sst(.42, .6, t))
    b = snap(t, .04, .08, .2) * (1 - sst(.44, .6, t))
    return plus({"head": rot(-6 * h, -16 * h, -7 * h), "fore_1": rot(-15 * b, -5 * b), "fore_2": rot(-13 * b), "body": {"position": [0, .45 * b, .4 * b]}, "tail_3": rot(7 * b), "tail_4": rot(9 * b)},
                antennae(26 * a, 12 * a, 8 * window(t, .18, .24, .3, .36), -6 * a), jaws(-5 * h), feelers(14 * b, 0))


foot = lambda t, k: (0, 1.5 * snap(t, .03, .08, .1) * (1 - sst(.4, .57, t)), .5 * snap(t, .03, .08, .1) * (1 - sst(.4, .57, t))) if k == 0 else (0, 0, 0)
clips["perk"] = m.clip(L, pose, foot, ends=.08, rate=50)

# Look up: its hind end goes down, its front rears off the ground, and its face and both antennae follow something over,
# from its right to its left; the rest of it leans after.
L = 2.5


def pose(t):
    w, up = window(t, .1, .55, 1.95, 2.4), window(t, .02, .42, 2.0, 2.42)
    at = lambda lag: -1 + 2 * sst(.5 + lag, 1.7 + lag, t) + .14 * math.sin(TAU * (t - lag) / .55) * window(t, .65, .85, 1.5, 1.7)
    return plus({"body": {"position": [-.5 * at(.12) * w, -.75 * w, .3 * w], "rotation": [-5 * w, -3 * at(.12) * w, 0]}, "tail_1": rot(8 * w), "fore_2": rot(-17 * w, -9 * at(.08) * w),
                 "fore_1": rot(-17 * w, -11 * at(.04) * w), "head": rot(-17 * up, -19 * at(0) * up, 8 * at(0) * up)},
                antennae(-14 * up + 5 * sn(.45, t) * w, 6 * w, 5 * at(-.06) * w, -5 * at(-.06) * w), jaws(7 * arc(t, .9, 1.15) + 5 * w), feelers(-6 * w, -6 * at(.25) * w))


def foot(t, k):
    w = window(t, .14, .55, 1.95, 2.36)
    paw = .5 + .5 * sn(.5, t, k)
    return (0, (2.1 + .9 * paw) * w, (.7 + .5 * paw) * w) if SEG[k] == 0 else (0, (.35 + .5 * paw) * w, .2 * w) if SEG[k] == 1 else (0, 0, 0)


clips["look_up"] = m.clip(L, pose, foot, ends=.12)

# Cower: flat on its belly in a tight S, head under, antennae pressed back along it, legs drawn in, trembling; the tremble
# is a beat late in each segment.
L = 1.0


ESS = (15, -13, 0, -15, 15, 15, -13)


def pose(t):
    tr = lambda k: math.sin(TAU * 10 * t - .7 * k) * (.78 + .22 * sn(L, t))
    heave = sn(L, t, -.5)
    return plus({"body": {"position": [.38 * tr(2), -1.5 + .22 * heave, .3], "rotation": [0, 0, 2.2 * tr(3)]}, "head": rot(20 - 3 * heave, 14 + 2 * tr(0), 0), "tail_4": rot(-2)},
                {n: rot(0, a + 1.6 * tr(k)) for k, (n, a) in enumerate(zip(CHAIN, ESS)) if n != "body"},
                {f"husk_{n}": {"scale": [1 - .03 * heave, 1 - .06 + .03 * heave, 1]} for n in CHAIN if n != "tail_1"},
                antennae(114 + 3 * tr(-1), -6, 3 * tr(1), 0), jaws(-6), eyes(.5), feelers(-6, 5 * tr(7)))


feet = m.beside({"body": {"position": [0, -1.5, .3]}, **{n: rot(0, a) for n, a in zip(CHAIN, ESS) if n != "body"}}, .6)
clips["cower"] = m.clip(L, pose, lambda t, k: feet[k], loop=True, rate=60)

# ---------------------------------------------------------------------- to its own kind, and for the joy of it
# Greet: it draws back, rears its front three segments, and drums its antennae down over the other's head, both, then
# one and the other, quicker, its front feet paddling, its body rocking to it; the feelers behind keep the beat.
L = 1.2
BEATS = ((.36, 1, 1), (.52, 1, .1), (.62, .1, 1), (.72, 1, .1), (.82, .1, 1))


def pose(t):
    back = arc(t, 0, .16)
    up = snap(t, .1, .15, .18) * (1 - sst(.88, 1.14, t))
    hit = [sum(b[i] * bump(b[0], .075)(t) for b in BEATS) for i in (1, 2)]
    both = max(hit)
    late = max(sum(b[i] * bump(b[0] + .05, .07)(t) for b in BEATS) for i in (1, 2))
    return plus({"body": {"position": [0, .7 * up - .4 * back, .9 * back + .5 * up - .35 * both], "rotation": [-9 * up, 0, 0]}, "tail_1": rot(9 * up), "fore_2": rot(-17 * up + 4 * late), "fore_1": rot(-12 * up + 5 * both),
                 "head": rot(17 * up + 9 * both, -5 * (hit[0] - hit[1]), 5 * (hit[0] - hit[1])), "tail_3": rot(7 * up), "tail_4": rot(7 * up + 6 * late)},
                antennae(26 * up, 5 * up, -48 * hit[0], -48 * hit[1]), jaws(13 * up * (.6 + .4 * sn(.12, t))), feelers(12 * up + 12 * late, 0))


def foot(t, k):
    w = snap(t, .12, .16, .1) * (1 - sst(.9, 1.1, t))
    pad = sn(.21, t, 2.6 * (k >= N) + .9 * SEG[k])
    return (0, (3.4 + 1.0 * pad) * w, (1.5 + .9 * pad) * w) if SEG[k] == 0 else (0, (1.6 + .9 * pad) * w, (.7 + .6 * pad) * w) if SEG[k] == 1 else (0, .4 * max(0, pad) * w, 0) if SEG[k] == 2 else (0, 0, 0)


clips["greet"] = m.clip(L, pose, foot, ends=.08, rate=50)

# Play: nose down and tail up, wagging; then it flings itself up, wound half round, and spins once in the air with every
# leg out; lands flat, bounces, and a shiver runs down it to the feelers.
L = 2.0
UP, DOWN = .62, 1.14
turned = lambda t: -360 * sst(UP + .02, DOWN + .02, t)


def pose(t):
    bow = window(t, 0, .2, .46, .62)
    wag = window(t, .08, .2, .44, .6)
    air, hop2 = arc(t, UP, DOWN), arc(t, DOWN + .1, DOWN + .3)
    land = math.exp(-((t - DOWN - .05) / .05) ** 2) + .6 * bump(UP - .02, .08)(t) + .4 * math.exp(-((t - DOWN - .34) / .045) ** 2)
    shiver = lambda k: window(t, 1.4 + .03 * k, 1.48 + .03 * k, 1.58 + .03 * k, 1.76 + .025 * k)
    wob = lambda k: 9 * shiver(k) * math.sin(TAU * t / .13 - .7 * k)
    swing = lambda k: 14 * wag * math.sin(TAU * t / .24 - .6 * k) if k > 2 else 0
    return plus({"root": rot(0, turned(t)), "body": {"position": [0, 5.6 * air + 1.5 * hop2 - .75 * bow - 1.1 * land, .5 * bow], "rotation": [5 * bow - 7 * air, 0, 9 * air + .5 * wob(2)]},
                 "fore_1": rot(2 * bow - 8 * air), "head": rot(-9 * bow - 10 * air + 9 * land, 6 * wag * math.sin(TAU * t / .24), wob(0)),
                 "tail_1": rot(3 * bow), "tail_2": rot(9 * bow - 4 * air), "tail_3": rot(10 * bow - 4 * air), "tail_4": rot(9 * bow)},
                bend(lambda k: 17 * window(t, UP, UP + .18, DOWN - .14, DOWN + .04) + (1 if k % 2 else -1) * .8 * wob(k) + swing(k) * .5),
                {f"husk_{n}": {"scale": [1 + .13 * land, 1 - .2 * land, 1 + .04 * land]} for n in CHAIN},
                antennae(18 * bow + 26 * air - 26 * land + wob(-1), 10 * bow + 12 * air + 14 * land, 14 * wag * math.sin(TAU * t / .24) + wob(-1), -14 * wag * math.sin(TAU * t / .24) - wob(-1)),
                jaws(12 * bow + 18 * air), eyes(1 - .7 * min(1, math.exp(-((t - DOWN - .05) / .06) ** 2))), feelers(10 * bow + 14 * air - 8 * land, 1.6 * swing(7) + 1.6 * wob(8)))


def hang(t, k):
    w = ss(UP, UP + .12, t) * (1 - ss(DOWN - .1, DOWN, t))
    s, run = m.sides[k], math.sin(TAU * t / .16 - .9 * SEG[k] + (0 if m.sides[k] > 0 else 2))
    return w, [s * 14 * run, s * (-20 - 8 * run), s * (-28 + 12 * run)]


def foot(t, k):
    a = math.radians(-turned(t))
    x, z = m.feet[k][0], m.feet[k][2]
    nx, nz = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
    return -m.sides[k] * (nx - x), 5.6 * arc(t, UP, DOWN) + 1.5 * arc(t, DOWN + .1, DOWN + .3), -(nz - z)


clips["play"] = m.clip(L, pose, foot, hang, ends=.12, rate=40)

if __name__ == "__main__":
    write(M, clips)
