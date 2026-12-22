#!/usr/bin/env python3
"""The First's mood clips: doze, doze_in, wake, perk, look_up and greet (it neither cowers nor plays), and two more idle
variations with weight in the hands and the robe, idle_robes and idle_settle.

They are laid over the main idle's first pose, so a one-shot starts and ends exactly there, and both feet are solved to a
place on the ground at every moment (toe and heel, so the sole stays flat). A hand that rests on something is solved to
it too. Hands, robes and halo are not posed by hand while it moves: each hangs on a damped spring behind the bone that
carries it, slow ones for the long hands and slower ones for the cloth.

The First sleep as they pray: down on one knee, both hands on the other, head bowed over them, the halo sunk behind.

Run after the_first_anims.py: python3 scripts/models/the_first_moods.py
"""
import math

import numpy as np

import clipends
from animcheck import Rig
from animlib import base_of, load, write
from gaitlib import jiggle, jiggle_once
from posekit import TAU, check_loop, clip, merge, pos, rot, scaled, settle, ss, sst, wave, window
from the_first_anims import HALOS, IL, over_idle

M = "the_first"
RIG = Rig(M)
SIDES = (("right", 1), ("left", -1))
START = {}
for (_b, _ch), _tr in base_of(M, "idle").tracks.items():
    START.setdefault(_b, {})[_ch] = _tr.at(0.0)
LEG = {s: [("thigh_" + s, (0, 1, 2)), ("shin_" + s, (0,)), ("foot_" + s, (0, 1, 2))] for s, _ in SIDES}
ARM = {s: [("upper_arm_" + s, (0, 1, 2)), ("forearm_" + s, (0, 1)), ("hand_" + s, (0, 2))] for s, _ in SIDES}


def override(p):
    d = {"rotation": (0, 0, 0), "position": (0, 0, 0), "scale": (1, 1, 1)}
    return {b: tuple(tuple(c.get(ch, d[ch])) for ch in ("rotation", "position", "scale")) for b, c in p.items()}


def geo(points):
    """Points given in the model file's own space (x to its left), as the rig wants them."""
    return np.array([[-x, y, z, 1.0] for x, y, z in points]).T


def solve(p, chain, points, goal, guess, ease=.03, natural=None, knee=None):
    """Turns the chain's joints so that `points` (in the last bone's space) land on `goal`; held a little toward
    `natural` (degrees), so a limb with more than one way to get there takes the easy one. knee: which joint may only bend one way (above zero)."""
    ov = override(p)
    parent = RIG.matrices({}, 0, ov)[RIG.bones[chain[0][0]]["parent"]]
    here, want = geo(points), geo(goal)[:3]
    natural = np.array(guess if natural is None else natural, float)

    def at(q):
        m, k = parent, 0
        for b, axes in chain:
            r = [0.0, 0.0, 0.0]
            for a in axes:
                r[a] = q[k]
                k += 1
            _, ps, sc = ov.get(b, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))
            m = m @ RIG.local(b, r, ps, sc)
        gap = ((m @ here)[:3] - want).T.ravel()
        return gap if knee is None else np.append(gap, .3 * min(0.0, q[knee]))
    q = np.array(guess, float)
    if knee is not None and q[knee] < 6:
        q[knee - 1] -= 4
        q[knee] = 8
    for _ in range(14):
        f = at(q)
        J = np.array([(at(q + d) - f) / .2 for d in np.eye(len(q)) * .2]).T
        step = np.linalg.solve(J.T @ J + ease ** 2 * np.eye(len(q)), -J.T @ f - ease ** 2 * (q - natural))
        q = q + np.clip(step, -20, 20)
        if np.abs(step).max() < .01:
            break
    return q


def joints(p, chain):
    return [p.get(b, {}).get("rotation", [0, 0, 0])[a] for b, axes in chain for a in axes]


def bend(p, chain, q):
    k = 0
    for b, axes in chain:
        r = [0.0, 0.0, 0.0]
        for a in axes:
            r[a] = float(q[k])
            k += 1
        p.setdefault(b, {})["rotation"] = r


SOLE = {s: [(x, 0, -5.0), (x, 0, 1.6), (x + 6, 0, -5.0)] for s, x in (("right", -4.1), ("left", 1.2))}
STILL = RIG.matrices({}, 0, override(START))
STOOD = {s: [(-q[0], q[1], q[2]) for q in (STILL["foot_" + s] @ geo(SOLE[s]))[:3].T] for s, _ in SIDES}


def moved(side, fwd=0.0, up=0.0, tip=0.0, flat=0.0):
    """Where the sole goes: forward and up in px from where it stands, its heel raised about the toes' ends by tip degrees;
    flat: how much of the tilt the idle's first pose gives it is taken out (0..1)."""
    pts = [(x, y * (1 - flat), z) for x, y, z in STOOD[side]]
    c, s = math.cos(math.radians(tip)), math.sin(math.radians(tip))
    toe = np.array(pts[0]) + [0, 0, -1.3]
    res = []
    for q in pts:
        y, z = q[1] - toe[1], q[2] - toe[2]
        res.append((q[0], toe[1] + y * c + z * s + up, toe[2] + z * c - y * s - fwd))
    return res


def build(length, pose, feet=None, loop=False, fps=30, hands=None, whole=False):
    """Samples pose(t) (added to the idle's first pose) with both feet solved to feet(side, t) and, by hands(side, t) -> (weight,
    point, natural), a hand solved to a point. whole: pose(t) is all of it, the idle's own movement included."""
    n = int(round(length * fps))
    guess = {s: joints(START, LEG[s]) for s, _ in SIDES}
    arms = {s: None for s, _ in SIDES}
    frames, worst = [], 0.0
    for i in range(n + 1):
        t = length * i / n
        p = pose(t) if whole else merge(START, pose(t))
        for s, _ in SIDES:
            goal = feet(s, t) if feet else STOOD[s]
            if i == 0 and not whole:           # led there in small steps, so the knee bends the way it does standing
                q0 = merge(START)
                for k in range(1, 13):
                    q0 = merge(START, scaled(pose(0), k / 12))
                    g = [tuple(a + (b - a) * k / 12 for a, b in zip(u, v)) for u, v in zip(STOOD[s], goal)]
                    guess[s] = solve(q0, LEG[s], SOLE[s], g, guess[s], .01, knee=3)
            guess[s] = solve(p, LEG[s], SOLE[s], goal, guess[s], .01, knee=3)
            bend(p, LEG[s], guess[s])
            m = RIG.matrices({}, 0, override(p))["foot_" + s] @ geo(SOLE[s])
            worst = max(worst, float(np.abs(m[:3] - geo(goal)[:3]).max()))
        if hands:
            for s, _ in SIDES:
                w, point, natural = hands(s, t)
                if w > 0:
                    own = joints(p, ARM[s])
                    arms[s] = solve(p, ARM[s], [PALM[s]], [point], natural if arms[s] is None else arms[s], .05, natural)
                    bend(p, ARM[s], [a + (b - a) * w for a, b in zip(own, arms[s])])
        frames.append(p)
    if loop is True:
        frames[-1] = frames[0]
    print("   soles off their place by at most %.2f px" % worst)
    return clip(length, lambda t: frames[min(n, int(round(t / length * n)))], loop=loop, steps=n)


PALM = {"right": (-7.4, 9.0, 0), "left": (7.4, 9.0, 0)}


def trail(drive, length, freq, damp, loop):
    """What hangs from drive(t) lags by: spring - drive."""
    return (jiggle if loop else jiggle_once)(drive, length, freq, damp, steps_per_s=240)


# ---------------------------------------------------------------- asleep on one knee
FWD, BACK = 6.5, 14.6         # how far the left foot is set forward, how far the right one goes back as its knee comes down
DOWN = 10.6


def kneel(w=1.0, bow=1.0, arms=1.0, halo=1.0):
    p = {}
    pos(p, "pelvis", .3 * w, -DOWN * w, 2.2 * w)
    rot(p, "pelvis", 3 * w, 0, -2 * w)
    rot(p, "torso", 9 * bow, 2 * bow, 0)
    rot(p, "chest", 11 * bow, 1 * bow, 1.5 * bow)
    rot(p, "neck", 13 * bow, 0, 0)
    rot(p, "head", 25 * bow, 4 * bow, -7 * bow)
    rot(p, "tabard_front", -71 * w, 0, 0)
    rot(p, "tabard_back", 7 * w, 0, 0)
    pos(p, "halo", 0, -3.0 * halo, -1.0 * halo)
    rot(p, "halo", 12 * halo, 0, 0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, (-1.0, -.4, -.7, -1.3)[i] * halo, 0)
        rot(p, h, 0, 0, (10, 5, -5, -12)[i] * halo)
    return p


def knelt(side, w=1.0, up=0.0):
    return moved(side, FWD * w, up, flat=min(1, 4 * w)) if side == "left" else moved(side, -BACK * w, up, 72 * w, min(1, 4 * w))


KNEE = {"right": (3.4, 16.4, -9.8), "left": (1.4, 18.2, -9.0)}
NATURAL = {"right": [6, 0, 8, -84, -38, 34, 0], "left": [14, 0, -10, -96, 28, 40, 0]}
DL = 6.0


def doze_pose(t):
    b = wave(t, DL)
    late = lambda d: wave(t - d, DL) + math.sin(TAU * d / DL)       # 0 at t = 0, whatever its lag
    p = kneel()
    pos(p, "pelvis", 0, .28 * b, 0)
    rot(p, "torso", -1.5 * b, 0, 0)
    rot(p, "chest", -3.4 * late(.2), 0, 0)
    pos(p, "upper_arm_right", 0, .5 * late(.3), 0)
    pos(p, "upper_arm_left", 0, .5 * late(.4), 0)
    sink = window(t, 1.6, 4.1, 4.25, 4.75)                          # the head sinks, and catches itself
    rot(p, "neck", 2.0 * late(.6) + 2 * sink, 0, 0)
    rot(p, "head", 2.8 * late(.8) + 7 * sink, 0, -3 * sink)
    pos(p, "halo", 0, .6 * late(.9), 0)
    rot(p, "halo", 0, 5 * wave(t, DL), 0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, .5 * (wave(t, DL, -.5 - .8 * i) + math.sin(.5 + .8 * i)), 0)
        rot(p, h, 0, 0, 5 * (wave(t, DL, -.9 - .8 * i) + math.sin(.9 + .8 * i)))
    rot(p, "tabard_back", 1.6 * late(1.0), 0, 0)
    return p


def resting(side, t):
    x, y, z = KNEE[side]
    return 1.0, (x, y, z), NATURAL[side]


def doze_in():
    L = 2.0
    first = doze_pose(0)

    def pose(t):
        w, bow, halo = sst(.42, 1.55, t), ss(1.0, 1.98, t), ss(.7, 1.95, t)
        sigh = window(t, 0, .3, .42, .9)
        land = settle(t, 1.45, 1, 2.0, 6)
        p = {}
        for b, chans in first.items():
            k = halo if "halo" in b else bow if b in ("neck", "head") else ss(.7, 1.75, t) if b in ("torso", "chest") else ss(.45, 1.4, t) if b.startswith("tabard") else w
            p = merge(p, scaled({b: chans}, k))
        pos(p, "pelvis", 0, -.7 * land - .5 * window(t, .28, .55, .7, 1.1), 0)   # its legs are straight: it can only grow from the waist
        pos(p, "torso", 0, .5 * sigh, 0)
        rot(p, "chest", -7 * sigh + 2.4 * land, 0, 0)
        rot(p, "head", -13 * sigh + 5 * settle(t, 1.5, 1, 1.8, 6), 7 * sigh, 3 * sigh)
        rot(p, "neck", -5 * sigh, 0, 0)
        rot(p, "torso", 6 * window(t, .5, .85, 1.0, 1.5), 0, 0)
        for side, s in SIDES:
            pos(p, "upper_arm_" + side, 0, .9 * sigh, 0)
            rot(p, "upper_arm_" + side, 10 * window(t, .5, .8, .9, 1.4), 0, s * (6 * sigh + 9 * window(t, .5, .85, 1.0, 1.5)))
            rot(p, "forearm_" + side, -62 * window(t, .5, .95, 1.25, 1.7), 0, 0)   # drawn up as the ground comes near
            rot(p, "hand_" + side, -14 * window(t, .15, .4, .7, 1.1), 0, 0)
        rot(p, "tabard_back", 11 * window(t, .55, .95, 1.1, 1.6) - 4 * land, 0, 0)
        for i, h in enumerate(HALOS):
            pos(p, h, 0, 1.4 * window(t, .1 + .05 * i, .5, .7, 1.3), 0)
        return p

    def feet(side, t):
        a, b = (.3, .82) if side == "left" else (.75, 1.45)
        k = sst(a, b, t)
        return knelt(side, k, 2.4 * math.sin(math.pi * ss(a, b, t)) if side == "left" else .8 * math.sin(math.pi * ss(a, b, t)))

    def hands(side, t):
        a = .8 if side == "left" else 1.0
        x, y, z = KNEE[side]
        return sst(a, a + .85, t), (x, y + 2.2 * (1 - ss(a + .3, a + .85, t)), z), NATURAL[side]
    return build(L, pose, feet, "hold", hands=hands)


def wake():
    """The head comes up with a start; it leans over the knee and rises through it, the hands sliding off; then it draws
    itself up past its height, chest open, hands spread, and lets the breath go."""
    L = 1.6
    first = doze_pose(0)

    def pose(t):
        start = ss(0.02, .12, t)
        w = 1 - sst(.3, 1.02, t)
        p = {}
        for b, chans in first.items():
            k = 1 - ss(.2, .95, t) if "halo" in b else 1 - ss(.02, .16, t) * .8 - .2 * ss(.4, .9, t) if b in ("neck", "head") else 1 - ss(.35, 1.05, t) if b in ("torso", "chest") else 1 - ss(.3, .95, t) if b.startswith("tabard") else w
            p = merge(p, scaled({b: chans}, k))
        jolt = window(t, .02, .1, .16, .4)
        push = window(t, .2, .45, .55, .95)
        tall = window(t, .8, 1.08, 1.16, 1.56)
        pos(p, "pelvis", 0, .5 * jolt - .5 * window(t, .7, .85, .95, 1.2), -1.6 * push)
        pos(p, "torso", 0, .6 * tall, 0)
        rot(p, "torso", -4 * jolt + 8 * push - 4 * tall, 0, 0)
        rot(p, "chest", -7 * jolt - 9 * tall, 0, 0)
        rot(p, "head", -9 * jolt - 14 * tall, -9 * window(t, .1, .2, .3, .6), 0)
        rot(p, "neck", -6 * jolt - 5 * tall, 0, 0)
        for side, s in SIDES:
            open_ = window(t, .8 + .06 * (s > 0), 1.1, 1.18, 1.58)
            pos(p, "upper_arm_" + side, 0, .8 * jolt + .7 * tall, 0)
            rot(p, "upper_arm_" + side, 12 * open_, 0, s * 17 * open_)
            rot(p, "forearm_" + side, -52 * window(t, .15, .35, .55, .85), 0, 0)
            rot(p, "forearm_" + side, -8 * open_ + 6 * settle(t, 1.2, 1, 1.6, 5) * (1 - ss(1.4, 1.6, t)), 0, 0)
            rot(p, "hand_" + side, -20 * window(t, .9, 1.16, 1.24, 1.58), 0, s * 12 * open_)
        rot(p, "tabard_back", 9 * window(t, .4, .7, .8, 1.2) - 5 * window(t, .95, 1.12, 1.2, 1.5), 0, 0)
        rot(p, "tabard_front", -9 * window(t, .85, 1.05, 1.12, 1.45), 0, 0)
        for i, h in enumerate(HALOS):
            pos(p, h, (1 if i < 2 else -1) * .8 * jolt, 1.5 * window(t, .75 + .06 * i, 1.05 + .06 * i, 1.12 + .06 * i, 1.55), 0)
        return p

    def feet(side, t):
        a, b = (.42, .9) if side == "right" else (.72, 1.14)
        u = ss(a, b, t)
        return knelt(side, 1 - sst(a, b, t), (2.6 if side == "right" else 1.8) * math.sin(math.pi * u))

    def hands(side, t):
        x, y, z = KNEE[side]
        a = .22 if side == "right" else .34
        return 1 - sst(a, a + .5, t), (x, y + .6 * window(t, .02, .1, .2, .3), z), NATURAL[side]
    return build(L, pose, feet, hands=hands)


# ---------------------------------------------------------------- alert
def snap(t, at, rise=.08, over=.16):
    if t < at:
        return 0.0
    u = (t - at) / rise
    return ss(0, 1, u) if u < 1 else 1 + over * math.exp(-(t - at - rise) * 14) * math.sin((t - at - rise) * 26)


def perk():
    """Heard: the head comes up and round on the instant, the shoulders draw back after it, one hand opens at its side,
    the halo's shards jump apart; not a finger moves; and it lets go."""
    def pose(t):
        up, late = snap(t, 0) * (1 - sst(.36, .58, t)), snap(t, .04, .1, .25) * (1 - sst(.4, .6, t))
        p = {}
        pos(p, "pelvis", 0, -.1 * up, .3 * up)
        pos(p, "torso", 0, .5 * up, 0)
        rot(p, "head", -11 * up, -27 * up, -5 * up)
        rot(p, "neck", -6 * up, -6 * up, 0)
        rot(p, "chest", -5 * late, -7 * late, 0)
        for side, s in SIDES:
            pos(p, "upper_arm_" + side, 0, .9 * late, 0)
            rot(p, "upper_arm_" + side, 7 * late, 0, s * 6 * late)
            rot(p, "forearm_" + side, -10 * late, 0, 0)
            rot(p, "hand_" + side, -20 * snap(t, .07, .1, .3) * (1 - sst(.38, .58, t)), 0, s * (14 if s > 0 else 6) * late)
        rot(p, "tabard_front", -5 * late, 0, 0)
        rot(p, "tabard_back", 5 * late, 0, 0)
        for i, h in enumerate(HALOS):
            x = snap(t, .03 + .02 * i, .09, .3) * (1 - sst(.4, .6, t))
            pos(p, h, (1.3, .6, -.6, -1.3)[i] * x, (.4, 1.4, 1.4, .4)[i] * x, 0)
        return p
    return build(.6, pose, fps=50)


def look_up():
    """The sky they lost. It breathes in; the chest opens and the face goes up, slowly, all the way. One hand leaves its
    side and rises, open, after something crossing over from its right to its left; the halo lifts and spreads like a
    small sky of its own. The hand reaches the end of what it can reach, and closes on nothing. Then the head comes
    down first, below where it was, and the hand is lowered last."""
    L = 3.5
    sweep = lambda t: -1 + 2 * sst(.95, 2.3, t)

    def pose(t):
        up, face = window(t, .1, 1.0, 2.35, 3.2), window(t, .15, .95, 2.3, 2.95)
        reach = window(t, .45, 1.35, 2.5, 3.4)
        x, xl = sweep(t), sweep(t - .16)
        grief = window(t, 2.6, 2.95, 3.0, 3.48)
        breath_in = window(t, 0, .45, .7, 1.4)
        p = {}
        pos(p, "pelvis", .8 * xl * up, -1.1 * up, 1.2 * up)
        rot(p, "pelvis", -2 * up, -2 * xl * up, 0)
        rot(p, "torso", -6 * up, -3 * xl * up, 1.5 * xl * up)
        rot(p, "chest", -9 * up - 3 * breath_in + 6 * grief, -5 * xl * up, 2 * xl * up)
        rot(p, "neck", -13 * face + 4 * grief, -6 * x * face, 0)
        rot(p, "head", -29 * face + 14 * grief, -19 * x * face, 7 * x * face - 4 * grief)
        close = window(t, 2.3, 2.6, 2.7, 3.2)
        # the left hand, out and up, passing over with what it follows
        rot(p, "upper_arm_left", -118 * reach, -16 * xl * reach, (6 - 14 * xl) * reach)
        rot(p, "forearm_left", -22 * reach - 16 * window(t, .5, .9, 1.0, 1.5) - 14 * close, 0, 0)
        rot(p, "hand_left", (-30 + 34 * window(t, .5, .85, 1.0, 1.45)) * reach + 46 * close, 24 * reach, 5 * wave(t, 1.1) * reach)
        # the other drops back a little, palm turned out
        rot(p, "upper_arm_right", 13 * up, 0, 9 * up)
        rot(p, "forearm_right", -7 * up, 0, 0)
        rot(p, "hand_right", -15 * window(t, .4, 1.2, 2.5, 3.35), 20 * up, 9 * up)
        for s, _ in SIDES:
            pos(p, "upper_arm_" + s, 0, .8 * breath_in - .5 * grief, 0)
        rot(p, "tabard_front", -7 * window(t, .4, 1.2, 2.5, 3.4), 0, 3 * xl * up)
        rot(p, "tabard_back", 3 * up, 0, 3 * sweep(t - .3) * up)
        lift = window(t, .5, 1.5, 2.4, 3.4)
        pos(p, "halo", 0, 1.2 * lift - .8 * grief, 1.6 * lift)
        rot(p, "halo", -16 * lift, -14 * xl * lift, 0)
        for i, h in enumerate(HALOS):
            a = window(t, .55 + .1 * i, 1.45 + .1 * i, 2.3 + .08 * i, 3.2 + .08 * i)
            pos(p, h, (3.0, 1.2, -1.2, -3.0)[i] * a, (1.0, 2.8, 2.8, 1.0)[i] * a, 0)
            rot(p, h, 0, 0, (-32, -14, 14, 32)[i] * a)
        return p
    return build(L, pose, fps=24)


def greet():
    """To another of the First: one foot drawn back, a bow from the hips, slow at the bottom, the right hand laid to the
    chest and the left brought round low and opened to the other, palm up."""
    L = 1.2

    def pose(t):
        rise = math.sin(math.pi * min(1.0, t / .18)) ** 2 if t < .18 else 0
        bow = ss(.1, .46, t) * (1 - sst(.7, 1.16, t))
        head = ss(.16, .52, t) * (1 - sst(.78, 1.18, t))
        hand = ss(.14, .5, t) * (1 - sst(.74, 1.17, t))
        heart = ss(.08, .4, t) * (1 - sst(.8, 1.18, t))
        p = {}
        pos(p, "pelvis", -.4 * bow, -1.9 * bow * bow, 2.6 * bow)    # squared: a straight knee bends evenly, not with a snap
        pos(p, "torso", 0, .5 * rise, 0)
        rot(p, "pelvis", 6 * bow, 0, 0)
        rot(p, "torso", -3 * rise + 20 * bow, 0, 0)
        rot(p, "chest", -5 * rise + 11 * bow, -6 * bow, 0)
        rot(p, "neck", 6 * head, 2 * head, 0)
        rot(p, "head", -6 * rise + 17 * head, 3 * head, 0)
        rot(p, "upper_arm_left", -62 * hand, 0, -20 * hand)
        rot(p, "forearm_left", -26 * hand - 26 * window(t, .14, .3, .34, .55), 0, 0)
        rot(p, "hand_left", 26 * window(t, .14, .28, .34, .5) - 28 * window(t, .36, .56, .74, 1.1), 55 * hand, 0)
        rot(p, "upper_arm_right", -14 * heart, 0, -14 * heart)
        rot(p, "forearm_right", -112 * heart, -46 * heart, 0)
        rot(p, "hand_right", -14 * heart, 0, 0)
        rot(p, "tabard_front", -30 * bow - 5 * settle(t, .5, 1, 2, 5) * (1 - ss(1.0, 1.2, t)), 0, 0)
        rot(p, "tabard_back", -5 * bow + 9 * window(t, .74, .9, .95, 1.18), 0, 0)
        rot(p, "halo", -9 * window(t, .15, .4, .5, .8) + 8 * window(t, .5, .7, .8, 1.15), 0, 0)
        for i, h in enumerate(HALOS):
            pos(p, h, 0, 1.2 * window(t, .3 + .04 * i, .52 + .04 * i, .7, 1.1), 0)
        return p

    def feet(side, t):
        if side == "left":
            return STOOD[side]
        k = sst(.08, .38, t) - sst(.78, 1.1, t)
        air = math.sin(math.pi * ss(.08, .38, t)) + math.sin(math.pi * ss(.78, 1.1, t))
        return moved(side, -3.6 * k, .9 * air, 6 * k)
    return build(L, pose, feet, fps=40)


# ---------------------------------------------------------------- idle variations with weight in them
def idle_robes():
    """It turns slowly at the waist to one side, holds, and comes back past the middle: the long arms swing out after the
    turn and wrap on a beat late, the hands later still, and the robe comes round last of all and swings itself still."""
    turn = lambda t: -(sst(.9, 2.7, t) - 1.7 * sst(3.7, 5.6, t) + .7 * sst(6.5, 7.7, t))
    arm, hand, cloth, halo = (trail(turn, IL, f, d, True) for f, d in ((.9, .3), (.75, .26), (.62, .22), (.45, .4)))

    def extra(t, e):
        p = {}
        x = turn(t)
        pos(p, "pelvis", -.8 * x, -.45 * abs(arm(t)), 0)
        rot(p, "pelvis", 0, 5 * x, 0)
        rot(p, "torso", 0, 10 * x, 0)
        rot(p, "chest", 0, 12 * turn(t - .15), 1.5 * x)
        rot(p, "neck", 0, 5 * turn(t + .15), 0)
        rot(p, "head", 2 * abs(x), 9 * turn(t + .25), -2 * x)
        a, h, c = arm(t), hand(t - .06), cloth(t)
        for side, s in SIDES:
            # out from the body as it turns; one swings ahead, the other behind
            rot(p, "upper_arm_" + side, s * 20 * a, 0, s * 11 * abs(a) + 3 * a)
            rot(p, "forearm_" + side, s * 17 * h - 7 * abs(h), 0, 5 * h)
            rot(p, "hand_" + side, s * 24 * hand(t - .2), 10 * h, 12 * hand(t - .16))
        for b, k in (("tabard_front", 1), ("tabard_back", -1)):
            rot(p, b, -k * 7 * abs(c), 20 * c, k * 13 * c)
        rot(p, "halo", 0, 30 * halo(t), 0)
        return p
    return extra


def idle_settle():
    """A breath drawn right up from the hips: the shoulders climb, the arms are lifted away from its sides by it and the
    fingers trail; held; then let go, and everything comes down at its own pace, the hands heavy, the robe last."""
    lift = lambda t: sst(.6, 2.5, t) - sst(3.3, 4.3, t) + .4 * (sst(5.2, 6.1, t) - sst(6.3, 7.4, t))
    arm, hand, cloth, halo = (trail(lift, IL, f, d, True) for f, d in ((.85, .28), (.7, .24), (.6, .2), (.4, .4)))

    def extra(t, e):
        p = {}
        x = lift(t)
        pos(p, "torso", 0, .6 * x, 0)
        pos(p, "pelvis", 0, -.5 * window(t, 3.7, 4.3, 4.4, 5.2), 0)
        rot(p, "torso", -3 * x, 0, 0)
        rot(p, "chest", -7 * x, 0, 0)
        rot(p, "neck", -3 * lift(t - .1), 0, 0)
        rot(p, "head", -7 * lift(t - .15) + 8 * window(t, 3.7, 4.5, 4.7, 5.6), 0, 3 * lift(t - .3))
        for side, s in SIDES:
            up = x + arm(t - (.05 if s > 0 else 0))
            pos(p, "upper_arm_" + side, 0, 1.3 * x, 0)
            rot(p, "upper_arm_" + side, -9 * up, 0, s * 13 * up)
            rot(p, "forearm_" + side, -15 * (x + hand(t)), 0, s * 8 * hand(t))
            rot(p, "hand_" + side, -26 * hand(t - .1 - (.06 if s > 0 else 0)) + 10 * x, 0, -s * 20 * hand(t - .14))
        rot(p, "tabard_front", 14 * min(0.0, cloth(t)) - 2 * x, 0, 4 * cloth(t - .2))
        rot(p, "tabard_back", 16 * max(0.0, -cloth(t - .1)) + 2 * x, 0, -4 * cloth(t - .3))
        rot(p, "halo", -14 * halo(t), 0, 0)
        for i, h in enumerate(HALOS):
            pos(p, h, 0, 1.6 * lift(t - .15 - .12 * i), 0)
        return p
    return extra


def main():
    have = load(M)["animations"]
    idle = have["animation.%s.idle" % M]
    c = {}
    c["doze"] = build(DL, doze_pose, lambda s, t: knelt(s), True, fps=12, hands=resting)
    c["doze_in"] = clipends.pin(doze_in(), idle, c["doze"], .15)
    c["wake"] = clipends.pin(wake(), c["doze"], idle, .15)
    for name, fn in (("perk", perk), ("look_up", look_up), ("greet", greet)):
        c[name] = clipends.pin(fn(), idle, idle, .1)
    for name, fn in (("idle_robes", idle_robes()), ("idle_settle", idle_settle())):
        c[name] = clipends.pin(build(IL, over_idle(fn, a=.1, r=.12), loop=True, fps=12, whole=True), idle, idle, .6)
        check_loop(name, c[name])
    check_loop("doze", c["doze"])
    clipends.report({**c, "idle": idle})
    write(M, c)


if __name__ == "__main__":
    main()
