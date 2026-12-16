#!/usr/bin/env python3
"""The Hollow's clips (a First that lost its well and is coming apart). Every clip is written here.

Personality: weightless, absent, sad. It hangs in the air like something under water: toes pointed down, knees
trailing, arms floating up from its sides, and every motion starts at the hips and runs out along the body a beat late
(the wave of a body with nothing holding it). The flakes that leave it orbit it slowly. The further gone it is, the
looser it hangs (drift_loose: its joints part and its limbs fall out of time with each other); a Bottled Void Mote
steadies it (steady: drawn together, upright, breathing, the halo turning true). Its variations: an arm reaching for
something it can't hold, a look back the way it came, curled up like a seed, a try at the stretch-phase that it can no
longer finish, and a slow turn about in the air.

Usage: python3 scripts/models/hollow_anims.py
"""
import math

from animlib import write
from posekit import (TAU, arrive, check_loop, clip, loop_noise, merge, mirror, pos, rot, scaled, scl, settle, ss, sst,
                     wave, window)

M = "hollow"
HALOS = ["halo_%d" % i for i in range(1, 5)]
FLAKES = ["flake_%d" % i for i in range(1, 11)]
SIDES = (("right", 1), ("left", -1))


def clamp01(x):
    return 0.0 if x < 0 else 1.0 if x > 1 else x


# ---------------------------------------------------------------- the drift
def hang(t, L, loose=0.0, tight=0.0):
    """Suspended: the body's wave (hips first, then torso, chest, head, the arms last), legs trailing, toes down.
    `loose` 0..1 parts the joints and lets the limbs fall out of time; `tight` 0..1 draws it upright and together."""
    k = 1 - 0.7 * tight
    p = {}
    P = L / 2  # the body's slow wave: two in a loop
    bob = wave(t, P)
    pos(p, "root", 0, 3.0 - 1.5 * tight + 0.9 * bob * k, 0)
    for b, a, lag in (("pelvis", 2.0, 0.0), ("torso", 2.5, 0.5), ("chest", 2.5, 1.0), ("neck", 2.0, 1.5), ("head", 3.0, 2.0)):
        rot(p, b, a * wave(t, P, -lag) * k, 0, 1.6 * wave(t, L, -lag + 0.7) * k)
    rot(p, "head", 10 * k + 2 * loop_noise(t, L, 2), 6 * loop_noise(t, L, 3) * k, 0)
    rot(p, "torso", 3 * k, 0, 0)
    for side, s in SIDES:
        ph = 0 if s > 0 else 1.9  # the two sides never in step
        rot(p, "upper_arm_" + side, (-6 + 6 * wave(t, P, -2.4 - ph)) * k, 0, s * (12 + 5 * wave(t, L, -2.0 - ph)) * k)
        rot(p, "forearm_" + side, (-14 + 6 * wave(t, P, -3.0 - ph)) * k, 0, s * -4 * k)
        rot(p, "hand_" + side, (10 + 8 * wave(t, P, -3.6 - ph)) * k, 0, s * 6 * wave(t, L, -3.2 - ph) * k)
        lp = 0.6 if s > 0 else 2.2
        rot(p, "thigh_" + side, (6 + 5 * wave(t, P, -1.0 - lp)) * k, 0, s * 2 * k)
        rot(p, "shin_" + side, (14 + 7 * wave(t, P, -1.6 - lp)) * k, 0, 0)
        rot(p, "foot_" + side, (26 + 6 * wave(t, P, -2.2 - lp)) * k, 0, 0)
    rot(p, "tabard_front", 6 * wave(t, P, -1.2) * k, 0, 3 * wave(t, L, -1.0) * k)
    rot(p, "tabard_back", 8 * wave(t, P, -1.4) * k, 0, 3 * wave(t, L, -1.2) * k)
    # the halo turns slowly and tilts; its shards drift apart and back
    rot(p, "halo", 8 * wave(t, L, 0.4) * k, 35 * wave(t, L), 4 * wave(t, P) * k)
    for i, h in enumerate(HALOS):
        pos(p, h, 0.5 * wave(t, P, i * 1.6) * (1 + loose), 0.6 * wave(t, P, i * 1.6 + 1) * (1 + 2 * loose), 0)
    flakes(p, t, L, spread=1 + 1.5 * loose - 0.6 * tight)
    if loose:
        part(p, t, L, loose)
    if tight:
        draw_in(p, t, L, tight)
    return p


def flakes(p, t, L, spread=1.0):
    """Each flake on its own slow orbit (whole numbers of turns a loop), tumbling."""
    for i, f in enumerate(FLAKES):
        n = 1 + i % 3
        r = (1.2 + 0.4 * (i % 4)) * spread
        a = TAU * n * t / L + i * 2.1
        pos(p, f, r * math.cos(a), (0.8 + 0.3 * (i % 3)) * spread * math.sin(a * 0.5 + i) if n % 2 == 0 else 0.9 * spread * wave(t, L, i), r * math.sin(a))
        rot(p, f, 50 * wave(t, L / n, i) * (1 if i % 2 else -1), 70 * wave(t, L, 2 * i), 0)


def part(p, t, L, w):
    """Coming loose: the joints part a little and breathe apart and back out of step; the head lifts off its neck."""
    for i, (b, d) in enumerate((("head", (0, 1.6, -0.4)), ("upper_arm_right", (-1.4, -0.4, 0)), ("upper_arm_left", (1.4, -0.4, 0)),
                                ("forearm_right", (-0.8, -1.0, 0.4)), ("forearm_left", (0.8, -1.0, 0.4)), ("hand_right", (-0.4, -1.2, 0)),
                                ("hand_left", (0.4, -1.2, 0)), ("thigh_right", (-0.6, -0.8, 0.3)), ("thigh_left", (0.6, -0.8, 0.3)),
                                ("shin_right", (0, -1.2, 0.6)), ("shin_left", (0, -1.2, 0.6)), ("halo", (0, 1.5, 1.0)))):
        g = w * (0.6 + 0.4 * wave(t, L / 3, i * 0.9))
        pos(p, b, d[0] * g, d[1] * g, d[2] * g)
    # limbs out of time with the body: a second slower wave of their own
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -10 * w * wave(t, L / 3, s), 0, s * 8 * w * wave(t, L, 0.5 * s))
        rot(p, "shin_" + side, 10 * w * wave(t, L / 3, 1.3 * s), 0, 0)
    rot(p, "head", 8 * w * wave(t, L / 3, 2), 14 * w * wave(t, L, 1), 8 * w * wave(t, L / 3, 0.4))


def draw_in(p, t, L, w):
    """Steadied: upright, limbs drawn in, a slow true breath."""
    b = wave(t, 4.0)
    rot(p, "head", -12 * w, 0, 0)
    rot(p, "chest", -2 * w * b, 0, 0)
    scl(p, "chest", 1 + 0.02 * w * b, 1 + 0.01 * w * b, 1 + 0.03 * w * b)
    pos(p, "upper_arm_right", 0, 0.15 * w * b, 0)
    pos(p, "upper_arm_left", 0, 0.15 * w * b, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 0, 0, -s * 5 * w)
        rot(p, "foot_" + side, -12 * w, 0, 0)
        rot(p, "shin_" + side, -6 * w, 0, 0)


DL = 9.0  # the drift family's loop (two body waves)


def drift(t):
    return hang(t, DL)


def over_drift(extra, a=0.18, r=0.22):
    """A variation, played once inside one idle slot (Anims.idles; the 10 s default): 9 s, with its motion written on
    an 18 s timeline run at double speed."""
    L = DL

    def f(t):
        e = window(t, 0, a * L, (1 - r) * L, L)
        return merge(hang(t, DL), extra(2 * t, e, 2 * L))
    return f


def reach(t, e, L):
    """An arm floats up and out ahead, the fingers opening toward something it can't hold; they close on nothing, and
    the arm sinks back slower than it rose."""
    p = {}
    up = sst(2.0, 6.0, t) * (1 - sst(10.0, 15.0, t))
    close = window(t, 8.0, 8.6, 11.0, 13.0)
    rot(p, "upper_arm_right", -78 * up, -10 * up, -8 * up)
    rot(p, "forearm_right", -8 * up + 20 * close, 0, 0)
    rot(p, "hand_right", -20 * up + 34 * close + 4 * up * wave(t, 1.7), 0, 6 * up)
    rot(p, "head", -16 * up + 8 * close, 6 * up, 0)
    rot(p, "neck", -6 * up, 0, 0)
    rot(p, "chest", -4 * up, 10 * up, 0)
    rot(p, "upper_arm_left", 6 * up, 0, 0)
    return p


def look_back(t, e, L):
    """It turns its head, slowly, over its shoulder the way it came; the chest follows; it looks a long while."""
    p = {}
    a = sst(2.0, 5.0, t) * (1 - sst(12.0, 15.5, t))
    c = sst(3.0, 6.5, t) * (1 - sst(12.5, 16.0, t))
    rot(p, "head", -6 * a, 70 * a, 6 * a)
    rot(p, "neck", -4 * a, 18 * a, 0)
    rot(p, "chest", 0, 18 * c, 0)
    rot(p, "torso", 0, 8 * c, 0)
    rot(p, "halo", 0, 40 * c, 0)
    rot(p, "upper_arm_left", -10 * c, 0, -6 * c)
    return p


def curl(t, e, L):
    """It folds in on itself, knees drawn up, arms wrapped round, drifting like a seed; it turns a little as it hangs."""
    p = {}
    c = sst(2.0, 6.0, t) * (1 - sst(12.0, 16.0, t))
    rot(p, "torso", 26 * c, 0, 0)
    rot(p, "chest", 14 * c, 0, 0)
    rot(p, "head", 22 * c, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -40 * c, -s * 20 * c, s * -18 * c)
        rot(p, "forearm_" + side, 0, -s * 20 * c, 0)
        rot(p, "forearm_" + side, -80 * c, 0, 0)
        rot(p, "thigh_" + side, -62 * c, 0, 0)
        rot(p, "shin_" + side, 70 * c, 0, 0)
        rot(p, "foot_" + side, -10 * c, 0, 0)
    pos(p, "root", 0, 5 * c, 0)
    rot(p, "root", 0, 30 * c * wave(t, L, -1.2), 6 * c)
    return p


def remember(t, e, L):
    """It tries the stretch-phase: the right arm and leg reach and lengthen toward a destination as the First's do;
    the body doesn't follow; the limbs hang there and then sag back, slowly, and its head drops."""
    p = {}
    g = sst(2.5, 7.0, t)
    fail = sst(8.0, 12.0, t)
    r = g * (1 - fail)
    sag = window(t, 8.0, 10.0, 13.0, 16.0)
    rot(p, "upper_arm_right", -70 * r, 0, -4 * r)
    rot(p, "hand_right", -18 * r, 0, 0)
    rot(p, "thigh_left", -30 * r, 0, 0)
    rot(p, "shin_left", -10 * r, 0, 0)
    scl(p, "upper_arm_right", 1, 1 + 0.4 * r, 1)
    scl(p, "thigh_left", 1, 1 + 0.3 * r, 1)
    rot(p, "head", -8 * r + 18 * sag, 0, -6 * sag)
    rot(p, "chest", -4 * r + 6 * sag, 0, 0)
    pos(p, "upper_arm_right", 0, -0.6 * sag, 0)
    pos(p, "upper_arm_left", 0, -0.6 * sag, 0)
    # a shiver as it gives up
    rot(p, "chest", 0, 0, 3 * settle(t, 8.2, 1, 3, 2.5))
    return p


def turn_about(t, e, L):
    """A slow turn about in the air to look the other way, the body leading and the limbs swinging after it, and back."""
    p = {}
    turn = window(t, 1.5, 8.0, 10.0, 16.5)
    rot(p, "root", 0, 110 * turn, 0)
    spin = math.sin(math.pi * clamp01((t - 1.5) / 6.5)) - math.sin(math.pi * clamp01((t - 10.0) / 6.5))  # turning speed
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 0, 0, s * 14 * spin)
        rot(p, "forearm_" + side, 0, 0, s * 8 * spin)
        rot(p, "thigh_" + side, 0, 0, s * 6 * spin)
    rot(p, "head", 0, -14 * spin, 0)
    rot(p, "tabard_front", 0, 0, -6 * spin)
    rot(p, "tabard_back", 0, 0, -6 * spin)
    return p


# ---------------------------------------------------------------- loose, steady and one-shots
def loose(t):
    return hang(t, DL, loose=1.0)


def steady(t):
    return hang(t, 8.0, tight=1.0)


def restore(t):
    """A mote's light reaches it: its flakes rush back in, it straightens with a shudder, the halo spins up, and its
    head lifts."""
    p = hang(t, 8.0, tight=sst(0.4, 1.6, t))
    pull = 1 - sst(0.1, 1.0, t)
    for i, f in enumerate(FLAKES):
        a = i * 2.1
        pos(p, f, 3.5 * math.cos(a) * pull, 2 * math.sin(a) * pull, 3.5 * math.sin(a) * pull)
    sh = settle(t, 1.0, 1, 4, 3)
    rot(p, "chest", 3 * sh, 0, 2 * sh)
    rot(p, "head", -10 * arrive(t, 1.2, 1.8, 0.2) * (1 - sst(2.2, 2.6, t)), 0, 0)
    rot(p, "halo", 0, 70 * window(t, 0.3, 1.2, 1.6, 2.5), 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -10 * window(t, 0.2, 0.6, 1.0, 1.6), 0, s * 10 * window(t, 0.2, 0.6, 1.0, 1.6))
    return p


def fade_away(t):
    """Its last moments: its arms float up as if something lifts it, the head tips back to look up, and it comes
    apart from the ends inward: hands, then forearms, then the rest drift away and thin to nothing."""
    p = hang(t, DL, loose=0.6)
    lift = sst(0.0, 1.6, t)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -60 * lift, 0, s * 30 * lift)
        rot(p, "forearm_" + side, 20 * lift, 0, 0)
    rot(p, "head", -30 * lift, 0, 0)
    rot(p, "neck", -10 * lift, 0, 0)
    order = (("hand", 0.8), ("forearm", 1.2), ("foot", 1.0), ("shin", 1.5), ("upper_arm", 1.8), ("thigh", 1.9))
    for b, t0 in order:
        g = sst(t0, t0 + 1.2, t)
        for side, s in SIDES:
            pos(p, b + "_" + side, s * -2.5 * g, 3 * g, 1.5 * g)
            scl(p, b + "_" + side, 1 - g, 1 - g, 1 - g)
    whole = sst(2.0, 3.2, t)
    scl(p, "root", 1 - 0.95 * whole, 1 + 0.3 * whole, 1 - 0.95 * whole)
    pos(p, "root", 0, 6 * whole, 0)
    for i, h in enumerate(HALOS):
        pos(p, h, (i - 1.5) * 2 * lift, 4 * lift, 0)
    for i, f in enumerate(FLAKES):
        pos(p, f, 0, 10 * sst(0.2 + 0.1 * i, 2.5, t), 0)
    return p


def hurt(t):
    """Struck: it flinches back and comes apart at the joints for an instant, the flakes bursting out; then it drifts
    back together with a wobble. Over the drift (it replaces the base pose on every bone it keys)."""
    p = hang(t, DL)
    j = math.exp(-((t - 0.06) / 0.07) ** 2)
    rot(p, "torso", -10 * j + 3 * settle(t, 0.15, 1, 2, 5), 0, 0)
    rot(p, "head", 12 * math.exp(-((t - 0.04) / 0.04) ** 2) - 10 * math.exp(-((t - 0.14) / 0.07) ** 2), 0, 0)
    for b, d in (("head", (0, 1.5, 0)), ("upper_arm_right", (-1.5, 0, 0)), ("upper_arm_left", (1.5, 0, 0)), ("thigh_right", (-0.8, -0.8, 0)),
                 ("thigh_left", (0.8, -0.8, 0))):
        pos(p, b, d[0] * j, d[1] * j, d[2] * j)
    for i, f in enumerate(FLAKES):
        a = i * 2.1
        pos(p, f, 3 * math.cos(a) * j, 1.5 * j, 3 * math.sin(a) * j)
    pos(p, "root", 0, 0, 1.2 * j)
    return p


def death(t):
    """Killed: it folds in on the blow, then comes apart all at once, every part drifting off its own way and thinning
    to nothing (2 s, held)."""
    p = hang(t, DL)
    fold = math.sin(math.pi * clamp01(t / 0.6))
    rot(p, "torso", 18 * fold, 0, 0)
    rot(p, "head", 20 * fold, 0, 0)
    apart = sst(0.4, 1.8, t)
    bits = (("head", (0, 5, -2)), ("chest", (0, 2, 1)), ("upper_arm_right", (-5, 1, 0)), ("upper_arm_left", (5, 1, 0)), ("thigh_right", (-3, -3, 1)),
            ("thigh_left", (3, -3, 1)), ("halo", (0, 6, 3)))
    for b, d in bits:
        pos(p, b, d[0] * apart, d[1] * apart, d[2] * apart)
        rot(p, b, 30 * apart, 20 * apart * (1 if d[0] >= 0 else -1), 0)
    scl(p, "root", 1 - apart, 1 - apart * 0.8, 1 - apart)
    return p


def main():
    c = {}
    c["drift"] = clip(DL, drift)
    c["drift_reach"] = clip(DL, over_drift(reach))
    c["drift_look"] = clip(DL, over_drift(look_back))
    c["drift_curl"] = clip(DL, over_drift(curl))
    c["drift_remember"] = clip(DL, over_drift(remember))
    c["drift_turn"] = clip(DL, over_drift(turn_about))
    c["drift_loose"] = clip(DL, loose)
    c["steady"] = clip(8.0, steady)
    c["restore"] = clip(2.6, restore, loop=False, fps=24)
    c["fade_away"] = clip(3.2, fade_away, loop=False, fps=20)
    c["hurt"] = clip(0.5, hurt, loop=False, fps=40)
    c["death"] = clip(2.0, death, loop="hold", fps=20)
    for n, cl in c.items():
        check_loop(n, cl)
    write(M, c)


if __name__ == "__main__":
    main()
