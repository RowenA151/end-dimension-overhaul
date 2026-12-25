#!/usr/bin/env python3
"""What the First, the Hollow, the Peeled, the Threshold Keeper and the Onlookers do with themselves when nobody asks
anything of them (alive/antic/FirstPastimes), at the meetings that go with it (alive/FirstMeetings), and more idles.

Run after first_antics.py: python3 scripts/models/first_pastimes.py [the_first|peeled|hollow|threshold_keeper|onlooker ...]
"""
import math
import sys

import numpy as np

import clipends
import first_antics as fa
import hollow_anims as ho
import onlooker_anims as oa
import the_first_moods as fm
import threshold_keeper_anims as tk
from animlib import Base, base_of, load, write
from first_antics import SIDES, WIDE, env, first, halo, knee_feet, skin, threads
from moments import Moments, arc, snap
from posekit import arrive, clip, loop_noise, merge, pos, rot, scaled, scl, settle, ss, sst, wave, window
from the_first_anims import IL, over_idle

FWD = {"right": [-60, 0, 0, -30, 0, -10, 0], "left": [-60, 0, 0, -30, 0, -10, 0]}     # an arm held out before it


def way(t, *stops):
    """A point led through stops (time, x, y, z), at rest at each; one named twice is held between."""
    if t <= stops[0][0]:
        return stops[0][1:]
    for (a, *p), (b, *q) in zip(stops, stops[1:]):
        if t <= b:
            k = sst(a, b, t)
            return tuple(x + (y - x) * k for x, y in zip(p, q))
    return stops[-1][1:]


def held(right=None, left=None):
    """hands(side, t) for fm.build: each (weight(t), point(t)[, the easy pose of that arm]), or None for an arm that is only posed."""
    def f(side, t):
        a = right if side == "right" else left
        return (0, None, None) if a is None else (a[0](t), a[1](t), a[2] if len(a) > 2 else FWD[side])
    return f


# ---------------------------------------------------------------- the First
def brink_foot(t):
    """At a brink. Before there were dragons there was sometimes ground there, if one stepped right. A foot goes out over
    nothing, long, and feels about for it, lower, and lower again; the arms go out to keep it up; it takes the foot back,
    stands, and looks at where the step would have been."""
    p = {}
    back = window(t, 0, .5, .6, 1.2)
    out = env(t, .8, 1.7, 3.4, 4.0, .05)
    low = window(t, 2.0, 2.25, 2.4, 2.65) + 1.5 * window(t, 2.7, 2.95, 3.25, 3.5)
    slip = window(t, 3.3, 3.42, 3.5, 4.0)
    long = env(t, 4.3, 5.0, 5.7, 6.5, .05)
    pos(p, "pelvis", 1.5 * out, -2.2 * out - 4.3 * low - .8 * back, 1.4 * back + 2.0 * out + 1.6 * slip)
    rot(p, "torso", -5 * back + 7 * out + 6 * low - 9 * slip + 5 * long, 0, -4 * out)
    rot(p, "chest", -5 * back + 6 * out + 4 * low - 8 * slip + 4 * long, -6 * out, -3 * out)
    rot(p, "neck", 12 * out + 6 * long, 0, 0)
    rot(p, "head", -6 * back + 24 * out + 5 * low - 20 * slip - 12 * long, 6 * out, 5 * out + 11 * long)
    for side, s in SIDES:
        a = env(t, 1.0 if s > 0 else .9, 1.9, 3.7, 4.5, .1)
        rot(p, "upper_arm_" + side, 8 * a - 18 * slip, 0, s * (34 * a + 5 * low + 16 * slip))
        rot(p, "forearm_" + side, -16 * a - 14 * low - 16 * slip, 0, 0)
        rot(p, "hand_" + side, -20 * a + 12 * low, 0, s * (24 * a - 10 * low))
        rot(p, "hand_" + side, -14 * long, 0, 0)
    rot(p, "tabard_front", -13 * out, 0, 0)
    rot(p, "tabard_back", 6 * out - 8 * settle(t, 3.6, 1, 1.4, 3), 0, 0)
    halo(p, t, lambda u: 3.0 * env(u, 1.6, 2.2, 3.2, 3.6) - 1.5 * window(u, 3.4, 3.6, 3.8, 4.3), 14 * out)
    return p


def brink_feet(side, t):
    if side == "left":
        return fm.STOOD[side]
    k = env(t, .8, 1.6, 3.35, 3.85, .04)
    low = window(t, 1.95, 2.2, 2.35, 2.6) + 1.5 * window(t, 2.65, 2.9, 3.2, 3.4)
    up = 3.0 * arc(t, .8, 1.6) + 4.0 * arc(t, 3.35, 3.9) + 1.0 * window(t, 1.4, 1.6, 1.8, 2.0) - 2.8 * low
    return fm.moved(side, 9.5 * k, up, -14 * low)


def rock_listen(t):
    """Does this one move? Both its palms go flat to the rock, and then the side of its head. It holds its breath. It taps,
    with one long finger, and listens to that; and takes its hands away one after the other, not sure."""
    p = {}
    rise = window(t, 0, .35, .45, .95)
    on = env(t, .5, 1.35, 5.4, 6.3, .03)
    ear = env(t, 1.4, 2.2, 3.3, 3.8, .03) + env(t, 4.35, 4.85, 5.2, 5.8, .03)
    tap = window(t, 3.85, 3.92, 3.95, 4.05) + window(t, 4.12, 4.19, 4.22, 4.32)
    pos(p, "pelvis", 0, -2.4 * on - 1.4 * ear, -.8 * on - .6 * ear)
    pos(p, "torso", 0, .8 * rise, 0)
    rot(p, "torso", -5 * rise + 7 * on + 2 * ear, 0, 0)
    rot(p, "chest", -6 * rise + 5 * on, 12 * ear, 0)
    rot(p, "neck", 6 * on + 1 * ear, 18 * ear, 6 * ear)
    rot(p, "head", -8 * rise - 4 * on + 5 * ear, 44 * ear, 16 * ear + 6 * window(t, 3.4, 3.7, 4.2, 4.5))
    rot(p, "tabard_front", -9 * on, 0, 0)
    rot(p, "tabard_back", 5 * settle(t, 1.3, 1, 1.2, 2), 0, 0)
    halo(p, t, lambda u: -2.0 * env(u, 1.5, 2.3, 3.2, 3.7) + 1.6 * tap - 2 * env(u, 4.4, 4.9, 5.2, 5.6), -12 * ear)
    return p


def _rock_r(t):
    x, y, z = way(t, (0, -7, 20, -8), (.55, -7, 22, -8), (1.3, -7.5, 38, -11.6), (3.45, -7.5, 38, -11.6), (3.8, -4.5, 43, -9.6), (4.35, -4.5, 43, -9.6), (4.6, -6.5, 40, -11.6), (5.3, -6.5, 40, -11.6), (6.2, -7, 20, -8))
    return x, y, z - 1.9 * (window(t, 3.85, 3.92, 3.95, 4.05) + window(t, 4.12, 4.19, 4.22, 4.32))


ROCK_HANDS = held((lambda t: env(t, .5, 1.1, 5.3, 6.1, 0), _rock_r),
                  (lambda t: env(t, .75, 1.35, 5.7, 6.45, 0), lambda t: way(t, (0, 7, 20, -8), (.8, 7, 22, -8), (1.55, 7.5, 34, -11.6), (5.7, 7.5, 34, -11.6), (6.4, 7, 20, -8))))


def robe_dust(t):
    """There is always dust. It looks down along itself, takes a pinch of something off one sleeve and lets it go to the side,
    watching it; then both hands down the front of the robe, once, slowly, and a shake of the fingers."""
    p = {}
    dn = env(t, .2, .9, 4.5, 5.3, .04)
    pick = env(t, .7, 1.35, 1.75, 2.1, .06)
    away = env(t, 1.95, 2.4, 2.8, 3.3, .1)
    run = sst(3.35, 4.3, t)
    smooth = window(t, 3.0, 3.35, 4.25, 4.5)
    shk = window(t, 4.55, 4.65, 4.95, 5.15)
    pos(p, "pelvis", 0, -1.4 * dn - 2.6 * smooth * run, 1.0 * dn)
    rot(p, "torso", 6 * dn + 9 * smooth * run, 7 * pick - 9 * away, 0)
    rot(p, "chest", 6 * dn + 8 * smooth * run, 10 * pick - 14 * away, 0)
    rot(p, "neck", 9 * dn, 4 * pick - 8 * away, 0)
    rot(p, "head", 15 * dn - 9 * away, 24 * -pick - 26 * away + 0, 9 * pick - 8 * away)
    rot(p, "head", 0, 20 * pick, 0)
    rot(p, "upper_arm_left", -34 * pick - 16 * smooth, 0, -4 * pick)
    rot(p, "forearm_left", -46 * pick - 62 * smooth + 34 * smooth * run, 16 * pick + 28 * smooth, 0)
    rot(p, "hand_left", 10 * pick + 12 * smooth, 0, 0)
    rot(p, "upper_arm_right", -28 * pick - 30 * away - 16 * smooth, 0, 24 * away)
    rot(p, "forearm_right", -74 * pick - 40 * away - 62 * smooth + 34 * smooth * run, -42 * pick - 28 * smooth + 10 * away, 0)
    rot(p, "hand_right", 14 * pick - 34 * away * window(t, 2.3, 2.42, 2.9, 3.2) + 12 * smooth, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 0, 0, s * 9 * shk)
        rot(p, "forearm_" + side, -14 * shk, 0, 0)
        rot(p, "hand_" + side, -16 * shk + 17 * shk * wave(t, .16, .7 * s), 0, 0)
    rot(p, "tabard_front", -16 * smooth * (1 - run) - 30 * settle(t, 4.35, 1, 1.4, 1.9) - 11 * dn, 0, 0)
    rot(p, "tabard_back", 7 * settle(t, 4.5, 1, 1.3, 2.4), 0, 0)
    halo(p, t, lambda u: 1.6 * env(u, 2.0, 2.4, 2.8, 3.3), 8 * dn)
    return p


def vessel_pour(t):
    """The Wellkeeper sees to what it carries. It lifts the vessel off its chest, tips it, and one drop comes into its palm.
    It holds that up to its face; turns the hand over; watches it to the ground; and hangs the vessel straight again."""
    p = {}
    bend = env(t, .3, 1.1, 5.4, 6.3, .04)
    tip = env(t, 1.25, 1.75, 2.15, 2.5, .08)
    see = env(t, 2.5, 3.1, 3.9, 4.3, .05)
    drop = env(t, 4.25, 4.55, 5.1, 5.6, .06)
    lift = env(t, .75, 1.3, 2.4, 3.0, .04)
    pos(p, "pelvis", 0, -1.8 * bend - 1.5 * drop, 1.2 * bend)
    rot(p, "torso", 5 * bend + 6 * drop, 5 * see, 0)
    rot(p, "chest", 6 * bend + 6 * drop, 7 * see, 0)
    rot(p, "neck", 9 * bend + 5 * drop, 0, 0)
    rot(p, "head", 17 * bend - 11 * see + 9 * drop, 9 * tip - 12 * see - 6 * drop, -8 * tip + 17 * see)
    pos(p, "role_wellkeeper_1", 0, 0, -4.6 * lift)
    rot(p, "role_wellkeeper_1", 16 * lift, 0, 25 * tip)
    rot(p, "tabard_front", -9 * bend, 0, 0)
    halo(p, t, lambda u: 2.6 * env(u, 2.7, 3.2, 3.8, 4.3) - 1.4 * env(u, 4.4, 4.7, 5.1, 5.6), 18 * see)
    return p


CUPPED = [-22, 0, -4, -98, 34, -8, 0]
VESSEL_HANDS = held((lambda t: env(t, .35, .95, 2.95, 3.6, 0), lambda t: way(t, (.3, -5, 24, -7), (.95, -1.6, 31, -6.4), (1.3, -1.8, 32.4, -10), (1.75, -3.4, 33.4, -10), (2.15, -3.4, 33.4, -10), (2.5, -1.8, 32.4, -10), (2.95, -1.6, 31, -6.4), (3.6, -5, 24, -7)), [-24, 0, 4, -104, -44, 0, 0]),
                    (lambda t: env(t, .8, 1.35, 5.0, 5.8, 0), lambda t: way(t, (.7, 6, 22, -8), (1.4, 2.0, 26.5, -11), (2.45, 2.0, 26.0, -11), (3.1, 3.4, 41, -13), (4.0, 3.4, 41, -13), (4.5, 6.5, 28, -15), (5.1, 6.5, 28, -15), (5.8, 7, 22, -6)), CUPPED))


def crack_press(t):
    """The Mender finds a crack. A finger goes down along it, to the end. Then the bound hand flat on it, the other over that,
    and it leans on them with everything it weighs, until it shakes. It looks. It is still a crack. It leans on it again."""
    p = {}
    trace = env(t, .5, 1.1, 2.3, 2.7, .04)
    push = env(t, 2.75, 3.25, 4.4, 4.75, .05) + .8 * env(t, 5.5, 5.8, 6.3, 6.8, .05)
    look = env(t, 4.65, 5.05, 5.35, 5.6, .05)
    run = sst(1.15, 2.2, t)
    back = window(t, 0, .3, .4, .8)
    tr = push * wave(t, .1)
    pos(p, "pelvis", .15 * tr, -1.6 * trace - 3.6 * trace * run - 4.4 * push - 3 * look, 1.3 * back - 4.6 * push - 2.2 * look)
    rot(p, "torso", -4 * back + 9 * trace + 6 * trace * run + 18 * push + 14 * look, 0, 0)
    rot(p, "chest", -5 * back + 6 * trace + 5 * trace * run + 8 * push + 12 * look, 7 * trace - 5 * look, .5 * tr)
    rot(p, "neck", 7 * trace + 16 * push + 6 * look, 0, 0)
    rot(p, "head", -6 * back - 9 * trace + 22 * trace * run + 17 * push - 16 * look, -7 * trace + 8 * look, 11 * trace + 24 * look)
    rot(p, "upper_arm_left", 14 * trace, 0, -6 * trace)
    rot(p, "tabard_front", -10 * push - 8 * look - 8 * trace, 0, 0)
    rot(p, "tabard_back", 9 * settle(t, 3.2, 1, 1.4, 3) - 8 * settle(t, 4.7, 1, 1.4, 3), 0, 0)
    halo(p, t, lambda u: -1.8 * env(u, 2.8, 3.3, 4.3, 4.7) + 2.4 * env(u, 4.7, 5.0, 5.3, 5.6) - 1.4 * env(u, 5.5, 5.8, 6.3, 6.8), 12 * look)
    return p


def crack_feet(side, t):
    if side == "left":
        return fm.STOOD[side]
    k = sst(2.35, 2.75, t) - sst(6.6, 7.05, t)
    return fm.moved(side, -8.0 * k, 1.8 * (arc(t, 2.35, 2.75) + arc(t, 6.6, 7.05)), 10 * k)


CRACK_HANDS = held((lambda t: env(t, .45, 1.0, 6.4, 7.05, 0), lambda t: way(t, (.4, -7, 24, -7), (1.1, 1.5, 46, -11.8), (1.55, -1.5, 39, -11.8), (1.9, .8, 33, -11.8), (2.3, -.6, 27, -11.8), (2.75, -.5, 33, -11.8), (4.5, -.5, 33, -11.8), (4.85, -6, 30, -9), (5.3, -6, 30, -9), (5.6, -.5, 31, -11.8), (6.4, -.5, 31, -11.8), (7.0, -7, 22, -5))),
                   (lambda t: env(t, 2.35, 2.8, 4.45, 4.9, 0) + env(t, 5.4, 5.75, 6.35, 6.9, 0), lambda t: way(t, (2.3, 7, 24, -6), (2.95, .8, 34.5, -12.8), (4.5, .8, 34.5, -12.8), (4.9, 7, 24, -7), (5.4, 7, 24, -7), (5.8, .8, 32.5, -12.8), (6.35, .8, 32.5, -12.8), (6.9, 7, 22, -4))))


def chorus_try(t):
    """The Gatherer tries a chorus branch: up on its toes, an arm as long as it goes, it takes hold of the top and feels it over.
    Not yet. It gives the stem a shake with the other hand, twice, holds its palm out under what comes down, and puts that by
    behind its shoulder."""
    p = {}
    dip = window(t, 0, .35, .4, .75)
    up = env(t, .45, 1.15, 2.35, 2.9, .05)
    feel = window(t, 1.25, 1.35, 2.2, 2.35)
    sh = window(t, 3.25, 3.32, 3.36, 3.45) - .8 * window(t, 3.42, 3.5, 3.52, 3.62) + 1.2 * window(t, 3.8, 3.87, 3.9, 3.98) - .9 * window(t, 3.96, 4.04, 4.06, 4.18)
    hold = env(t, 2.95, 3.3, 4.6, 5.0, .04)
    toss = env(t, 5.0, 5.35, 5.6, 6.2, .1)
    pos(p, "pelvis", 0, -3.4 * dip + 2.4 * up - 2.2 * hold - 1.0 * toss, 1.0 * dip - 1.6 * up - 1.2 * hold)
    rot(p, "torso", 9 * dip - 5 * up + 8 * hold - 4 * toss, -8 * up + 10 * toss, 3 * up)
    rot(p, "chest", 8 * dip - 8 * up + 7 * hold - 4 * toss, -12 * up + 14 * toss + 2.5 * sh, 5 * up)
    rot(p, "neck", -9 * up + 7 * hold, 3 * toss, 0)
    rot(p, "head", 10 * dip - 25 * up + 12 * hold - 6 * toss, 6 * up - 22 * toss, -9 * up + 9 * hold)
    rot(p, "hand_right", 10 * feel * wave(t, .42), 14 * feel * wave(t, .6), 0)
    rot(p, "upper_arm_left", 16 * up, 0, -10 * up)
    rot(p, "forearm_left", -24 * up, 0, 0)
    rot(p, "upper_arm_right", -158 * toss, 14 * toss, 10 * toss)
    rot(p, "forearm_right", -96 * toss, 0, 0)
    rot(p, "hand_right", 34 * window(t, 5.35, 5.5, 5.6, 5.9), 0, 0)
    rot(p, "role_gatherer_0", -6 * settle(t, 1.1, 1, 1.8, 3) + 9 * settle(t, 5.55, 1, 1.9, 3), 0, 3 * sh)
    rot(p, "tabard_back", 8 * dip - 6 * settle(t, 1.1, 1, 1.4, 3), 0, 0)
    halo(p, t, lambda u: 2.2 * env(u, 1.0, 1.5, 2.2, 2.7), 10 * up)
    return p


def try_feet(side, t):
    k = env(t, .5, 1.1, 2.35, 2.85, .04)
    return fm.moved(side, 0, 0, 27 * k)


TRY_HANDS = held((lambda t: env(t, .5, 1.1, 2.4, 2.9, 0) + env(t, 2.9, 3.3, 4.65, 5.05, 0), lambda t: way(t, (.4, -8, 26, -6), (1.15, -3, 68, -12), (2.35, -3, 68, -12), (2.95, -5, 30, -12), (3.3, -4, 27, -13), (4.6, -4, 28, -13), (5.0, -6, 34, -12)), [-120, 0, 4, -20, 0, -10, 0]),
                 (lambda t: env(t, 2.75, 3.15, 4.2, 4.7, 0), lambda t: tuple(a + b for a, b in zip(way(t, (2.7, 7, 26, -6), (3.15, 2.5, 40, -13.5), (4.2, 2.5, 40, -13.5), (4.7, 7, 22, -4)), (1.6 * (window(t, 3.25, 3.32, 3.36, 3.45) + window(t, 3.8, 3.87, 3.9, 3.98)), 0, 0)))))


def bearing(t):
    """The Wayfinder takes a bearing: the lamp held up behind it, one long finger laid along something a great way off. It keeps that,
    turns from the hips to another, and holds the two against each other. They are further apart than they were."""
    p = {}
    sink = window(t, 0, .4, .5, .95)
    up = env(t, .55, 1.4, 5.0, 5.9, .04)
    turn = -26 * sst(.8, 1.5, t) + 58 * sst(2.5, 3.5, t) - 32 * sst(5.0, 5.9, t)
    nod = window(t, 1.75, 1.95, 2.1, 2.4) + window(t, 3.7, 3.9, 4.0, 4.3)
    back = env(t, 4.25, 4.55, 4.8, 5.1, .05)
    lag = -26 * sst(.95, 1.7, t) + 58 * sst(2.7, 3.8, t) - 32 * sst(5.2, 6.1, t)
    pos(p, "pelvis", .03 * turn, -2.8 * sink + .1 * up - 1.0 * nod, 1.2 * sink - .8 * up)
    rot(p, "pelvis", 0, .18 * turn, 0)
    rot(p, "torso", 7 * sink - 3 * up, .34 * turn, 0)
    rot(p, "chest", 6 * sink - 4 * up, .46 * turn, 0)
    rot(p, "neck", 4 * up, 0, 0)
    rot(p, "head", 8 * sink + 3 * up + 5 * nod, .12 * turn - 40 * back, 13 * up * (1 - back))
    rot(p, "upper_arm_right", 12 * sink - 88 * up - 3 * nod, 0, -2 * up)
    rot(p, "forearm_right", -14 * sink - 2 * up, 0, 0)
    rot(p, "hand_right", -5 * up + 10 * nod, 0, 0)
    arm, fore = 14 * sink - 34 * up, -92 * up
    rot(p, "upper_arm_left", arm, 0, -40 * up)
    rot(p, "forearm_left", fore, 0, 0)
    rot(p, "hand_left", 20 * up, 0, 0)
    rot(p, "role_wayfinder_1", -(arm + fore + 20 * up) + 12 * settle(t, 1.35, 1, 1.1, 1.4) + 9 * settle(t, 5.8, 1, 1.4, 3), 0, .4 * (lag - turn))
    rot(p, "tabard_back", 6 * sink, .5 * (lag - turn), .4 * (lag - turn))
    rot(p, "tabard_front", 0, .5 * (lag - turn), .3 * (lag - turn))
    halo(p, t, lambda u: 3.0 * env(u, .9, 1.6, 4.9, 5.6), .5 * turn)
    return p


def dust_pour(t):
    """The Mourner kneels, takes up the dust in both hands, and lets it run out between them in one place, for as long as it
    lasts. It smooths that with the flat of a hand, leaves the hand there, and bows over it."""
    p = scaled(fm.kneel(1, .35, 1, .6), env(t, .3, 1.3, 6.5, 7.6, .02))
    scoop = env(t, 1.3, 1.8, 2.1, 2.5, .04)
    pour = env(t, 2.2, 2.8, 4.1, 4.6, .03)
    flat = env(t, 4.5, 5.0, 6.3, 6.9, .03)
    bow = env(t, 5.4, 5.9, 6.3, 7.1, .04)
    rub = 7 * math.sin(math.pi * 2 * ss(4.9, 5.5, t))
    rot(p, "torso", 14 * scoop + 5 * pour + 13 * flat, .3 * rub, 0)
    rot(p, "chest", 14 * scoop + 4 * pour + 13 * flat, .5 * rub, 0)
    rot(p, "neck", 4 * scoop + 6 * pour + 8 * bow, 0, 0)
    rot(p, "head", 8 * pour + 21 * bow, 0, 12 * pour - 7 * bow)
    rot(p, "role_mourner_1", -14 * flat - 8 * pour, 0, 0)
    halo(p, t, lambda u: -1.6 * env(u, 5.3, 5.9, 6.4, 7.0) + 1.4 * env(u, 2.4, 2.9, 4.0, 4.5), 0)
    return p


def _pour(s):
    def at(t):
        x, y, z = way(t, (1.0, s * 7, 14, -10), (1.6, s * 5.5, 2.2, -17), (2.1, s * 2.2, 2.4, -17), (2.8, s * 1.7, 21, -16), (4.1, s * 1.7, 19, -16), (4.5, s * 5, 12, -15), (5.0, s * (4 if s < 0 else 7), 1.6 if s < 0 else 13, -17 if s < 0 else -11), (6.3, s * (2 if s < 0 else 7), 1.6 if s < 0 else 13, -17 if s < 0 else -11), (7.0, s * 7, 15, -8))
        return x + (4.0 * math.sin(math.pi * 2 * ss(4.9, 5.5, t)) if s < 0 else 0), y, z
    return lambda t: env(t, .8, 1.5, 6.4, 7.1, 0), at, [-52, 0, 0, -34, 0, 0, 0]


def ground_mark(t):
    """The Elder draws. It bends from the hips, slow as a branch, and the end of one finger goes through the dust, a long curve and
    a line across it. It stands over that, its head to one side. It is not right; it hasn't been for a long time. A foot goes over it."""
    p = {}
    up = window(t, 0, .4, .5, 1.1)
    down = env(t, .6, 1.7, 3.9, 4.9, .03)
    look = env(t, 4.3, 4.9, 5.6, 6.0, .05)
    wipe = window(t, 5.8, 6.05, 6.9, 7.3)
    x = _mark(t)[0]
    pos(p, "torso", 0, .8 * up, 0)
    pos(p, "pelvis", 1.0 * wipe, -5.5 * down - 1.0 * wipe, 6.0 * down)
    rot(p, "pelvis", 9 * down, 0, 0)
    rot(p, "torso", -5 * up + 32 * down + 6 * look + 5 * wipe, 1.1 * (x + 3) * down, 0)
    rot(p, "chest", -6 * up + 25 * down + 5 * look + 5 * wipe, 1.4 * (x + 3) * down, 4 * down)
    rot(p, "neck", -6 * down + 9 * look + 6 * wipe, 0, 0)
    rot(p, "head", -10 * up - 12 * down + 10 * look + 11 * wipe, 1.5 * (x + 3) * down, -8 * down + 24 * look - 6 * wipe)
    rot(p, "upper_arm_left", 6 * up + 24 * down, 0, -11 * down - 5 * wipe)
    rot(p, "forearm_left", -52 * down - 6 * wipe, 34 * down, 0)
    rot(p, "hand_left", -18 * down, 0, 0)
    rot(p, "tabard_front", -46 * down - 8 * wipe, 0, 0)
    rot(p, "tabard_back", -12 * down + 6 * settle(t, 4.8, 1, 1.2, 2.4), 0, 0)
    rot(p, "role_elder_0", -52 * down + 10 * settle(t, 1.7, 1, .8, 1.5) + 9 * settle(t, 4.8, 1, .8, 1.5), 0, .8 * (x + 3) * down)
    pos(p, "halo", 0, 2 * down, -7 * down)
    rot(p, "halo", 20 * down, 0, 0)
    halo(p, t, lambda u: 4.0 * env(u, 1.3, 2.0, 3.8, 4.6), 22 * down + 14 * look)
    return p


def _mark(t):
    return way(t, (.7, -7, 20, -8), (1.7, -9, 1.3, -21), (2.1, -9, 1.3, -21), (2.55, -2, 1.3, -25), (3.0, 4, 1.3, -20), (3.25, 1, 4.5, -19), (3.45, -6, 1.3, -18), (3.85, 1, 1.3, -26), (4.7, -7, 20, -6))


def mark_feet(side, t):
    if side == "left":
        return fm.STOOD[side]
    k = sst(5.75, 6.05, t) * 11 - 13 * sst(6.1, 6.4, t) + 11 * sst(6.42, 6.68, t) - 9 * sst(6.85, 7.25, t)
    up = 2.2 * arc(t, 5.75, 6.1) + .4 * window(t, 6.05, 6.1, 6.7, 6.8) + 2 * arc(t, 6.8, 7.25)
    return fm.moved(side, k, up)


# two of them
def kin_robe(t):
    """It sets another's robe to rights: both hands to its shoulders, one side pulled up, then the other, the front drawn straight
    with two fingers; and it leans back to see, and is content."""
    p = {}
    on = env(t, .4, 1.1, 4.3, 5.0, .03)
    a, b = window(t, 1.35, 1.6, 1.75, 2.1), window(t, 2.15, 2.4, 2.55, 2.9)
    run = sst(3.1, 4.1, t)
    see = env(t, 4.4, 5.0, 5.4, 6.1, .05)
    pos(p, "pelvis", .6 * (b - a), -1.4 * on - 2.6 * on * run, 1.2 * window(t, 0, .3, .35, .7) - 1.8 * on + 2.4 * see)
    rot(p, "torso", 8 * on + 2 * on * run - 5 * see, 3 * (a - b), 2 * (b - a))
    rot(p, "chest", 7 * on + 2 * on * run - 5 * see, 6 * (a - b), 0)
    rot(p, "neck", 7 * on, 0, 0)
    rot(p, "head", 3 * on + 10 * on * run - 2 * see + 9 * window(t, 5.35, 5.6, 5.65, 5.95), 13 * (a - b), 15 * b - 15 * a + 15 * see)
    rot(p, "tabard_front", -8 * on, 0, 0)
    halo(p, t, lambda u: 2.0 * env(u, 4.4, 5.0, 5.4, 6.0), 8 * on)
    return p


KIN_ROBE_HANDS = held((lambda t: env(t, .4, 1.0, 4.35, 5.0, 0), lambda t: way(t, (.35, -7, 24, -7), (1.1, -6, 42, -19.2), (1.35, -6, 42, -19.2), (1.65, -6.5, 45.5, -18.2), (2.1, -6, 42.5, -19.2), (3.1, -2, 40, -18.7), (4.15, -1.6, 23, -18.2), (4.35, -1.6, 23, -18.2), (5.0, -7, 22, -6))),
                      (lambda t: env(t, .55, 1.15, 2.95, 3.6, 0), lambda t: way(t, (.5, 7, 24, -7), (1.25, 6, 41.5, -19.2), (2.15, 6, 41.5, -19.2), (2.45, 6.5, 45, -18.2), (2.9, 6, 42, -18.2), (3.6, 7, 24, -6))))


def kin_robed(t):
    """It is put to rights, and stands for it: chin up, a shoulder hitched under each pull, looking over the other's head; it sees
    what was done, when it is done, and bends its head for it."""
    p = {}
    up = env(t, .5, 1.1, 3.6, 4.2, .05)
    a, b = window(t, 1.4, 1.62, 1.75, 2.1), window(t, 2.2, 2.42, 2.55, 2.9)     # the other's right hand is at its left shoulder
    see = env(t, 4.3, 4.75, 4.85, 5.3, .05)
    bow = env(t, 4.95, 5.35, 5.5, 6.15, .05)
    pos(p, "pelvis", -.8 * a + .8 * b, -.6 * up - 1.0 * see - 1.6 * bow, .8 * up + 1.4 * bow)
    rot(p, "torso", -3 * up + 4 * see + 10 * bow, 0, 4 * (a - b))
    rot(p, "chest", -5 * up + 5 * see + 9 * bow, 5 * (b - a), 4 * (a - b))
    rot(p, "neck", -4 * up + 6 * see + 6 * bow, 0, 0)
    rot(p, "head", -9 * up + 20 * see + 12 * bow, 7 * up - 12 * a + 12 * b, 5 * (a - b))
    pos(p, "upper_arm_left", 0, 2.4 * a, 0)
    pos(p, "upper_arm_right", 0, 2.4 * b, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 9 * up - 10 * bow, 0, s * (6 * up + 8 * (a if s < 0 else b)))
        rot(p, "forearm_" + side, -7 * up - 12 * bow, 0, 0)
        rot(p, "hand_" + side, -16 * up, 0, s * 9 * up)
    rot(p, "tabard_front", 5 * settle(t, 3.4, 1, 1.4, 1.8) - 9 * bow, 0, 0)
    halo(p, t, lambda u: 1.4 * window(u, 1.4, 1.6, 1.8, 2.1) + 1.4 * window(u, 2.2, 2.4, 2.6, 2.9) + 2.4 * env(u, 4.9, 5.2, 5.4, 6.0), 10 * bow)
    return p


def hand_give(t):
    """It has been carrying a light between its palms. It looks to see that it burns, and holds it out, and does not open its hands
    until the other's are under them; and then it has nothing in them, and looks at that."""
    p = {}
    have = env(t, .2, .9, 3.6, 4.4, .03)
    out = env(t, 1.6, 2.4, 3.4, 4.2, .04)
    see = window(t, .8, 1.1, 1.45, 1.8)
    after = env(t, 4.2, 4.6, 5.1, 5.7, .05)
    pos(p, "pelvis", 0, -1.4 * have - 2.0 * out - .8 * after, 1.0 * have - 3.0 * out)
    rot(p, "torso", 4 * have + 8 * out, 0, 0)
    rot(p, "chest", 5 * have + 7 * out + 3 * after, 0, 0)
    rot(p, "neck", 6 * have, 0, 0)
    rot(p, "head", 9 * have + 9 * see - 9 * out + 19 * after, 0, 8 * see - 9 * after)
    rot(p, "tabard_front", -8 * out, 0, 0)
    halo(p, t, lambda u: -1.6 * env(u, .5, 1.0, 1.8, 2.4) + 2.4 * env(u, 2.8, 3.3, 3.6, 4.2), 0)
    return p


def _cup(s):
    natural = CUPPED if s > 0 else [CUPPED[0], 0, 4, -98, -34, -8, 0]
    return lambda t: env(t, .25, .9, 5.0, 5.7, 0), lambda t: way(t, (.2, s * 7, 22, -6), (.95, s * 2.0, 32, -10.5), (1.6, s * 2.0, 32, -10.5), (2.4, s * 2.2, 34, -18), (3.1, s * 2.2, 33, -18), (3.5, s * 5.5, 33, -17), (4.4, s * 3.2, 30, -11), (5.0, s * 3.2, 29, -11), (5.7, s * 7, 22, -5)), natural


def hand_take(t):
    """Both hands come up under the other's and wait there. Then there is a weight in them, hardly any; they close; it draws that in
    to its chest, and bends its whole height over it, and puts it away."""
    p = {}
    step = window(t, .9, 1.3, 1.4, 1.9)
    on = env(t, 1.5, 2.3, 4.6, 5.5, .03)
    mine = env(t, 3.4, 4.0, 4.8, 5.6, .04)
    pos(p, "pelvis", 0, -1.0 * step - 1.4 * on - 2.4 * mine, 1.2 * step - 2.6 * on * (1 - mine) + 1.6 * mine)
    rot(p, "torso", 7 * on + 8 * mine, 0, 0)
    rot(p, "chest", 6 * on + 12 * mine, 0, 0)
    rot(p, "neck", 5 * on + 9 * mine, 0, 0)
    rot(p, "head", -6 * step + 6 * on + 15 * mine, 0, 10 * on * (1 - mine) - 6 * mine)
    rot(p, "tabard_front", -8 * on - 6 * mine, 0, 0)
    halo(p, t, lambda u: 2.6 * env(u, 1.7, 2.3, 3.1, 3.6) - 2.4 * env(u, 3.6, 4.1, 4.8, 5.4), 14 * mine)
    return p


def _under(s):
    natural = CUPPED if s > 0 else [CUPPED[0], 0, 4, -98, -34, -8, 0]
    return lambda t: env(t, 1.4, 2.2, 4.9, 5.7, 0), lambda t: way(t, (1.4, s * 7, 22, -6), (2.4, s * 3.2, 27.5, -16), (3.2, s * 3.2, 27.5, -16), (3.45, s * 2.2, 29, -16), (4.1, s * 1.8, 33.5, -8.5), (4.9, s * 1.8, 33.5, -8.5), (5.7, s * 7, 22, -5)), natural


def mark_show(t):
    """There is something there on the ground. It bends and shows where, along it, back, and there again; and stands back with its
    hand still out, so that the other can see for itself."""
    p = {}
    d = env(t, .3, 1.1, 2.9, 3.7, .03)
    wait = env(t, 3.0, 3.6, 4.7, 5.4, .05)
    x = _show(t)[0]
    nod = window(t, 4.4, 4.6, 4.7, 5.0)
    pos(p, "pelvis", 0, -4.4 * d - 1.0 * wait, 4.6 * d + 1.4 * wait)
    rot(p, "pelvis", 7 * d, 0, 0)
    rot(p, "torso", -4 * window(t, 0, .2, .25, .5) + 26 * d + 3 * wait, .8 * (x + 4) * d - 9 * wait, 0)
    rot(p, "chest", 21 * d + 3 * wait, (x + 4) * d - 9 * wait, 0)
    rot(p, "neck", -4 * d + 4 * wait, 0, 0)
    rot(p, "head", -11 * d + 12 * wait + 13 * nod - 26 * window(t, 2.2, 2.45, 2.6, 2.85), 14 * wait, 9 * d - 8 * wait)
    rot(p, "upper_arm_right", -30 * wait, 0, 20 * wait)
    rot(p, "forearm_right", -34 * wait, 0, 0)
    rot(p, "hand_right", -20 * wait, 40 * wait, 0)
    rot(p, "upper_arm_left", 18 * d, 0, -9 * d)
    rot(p, "forearm_left", -40 * d, 30 * d, 0)
    rot(p, "tabard_front", -36 * d, 0, 0)
    rot(p, "tabard_back", -8 * d + 6 * settle(t, 3.6, 1, 1.3, 2.4), 0, 0)
    halo(p, t, lambda u: 2.6 * env(u, .8, 1.3, 2.8, 3.4), 16 * d)
    return p


def _show(t):
    return way(t, (.3, -7, 20, -8), (1.1, -8, 2.0, -20), (1.35, -8, 2.0, -20), (1.75, 2, 2.0, -23), (2.15, -5, 2.0, -21), (2.6, -5, 2.2, -21), (2.9, -5, 2.2, -21), (3.6, -7, 20, -8))


def mark_look(t):
    """It looks where it is shown, from one side, from the other; and goes down on a knee to it, and lays its hand flat there, and
    keeps it there. Then its face comes up to the other's: yes."""
    p = scaled(fm.kneel(1, .1, 1, .5), env(t, 1.9, 2.9, 4.8, 5.7, .02))
    lean = env(t, .5, 1.0, 1.8, 2.4, .05)
    side = 15 * (arrive(t, .7, 1.05, .1) - 2 * arrive(t, 1.3, 1.65, .1) + sst(1.95, 2.4, t))
    touch = env(t, 2.8, 3.3, 4.5, 5.0, .03)
    face = env(t, 3.95, 4.3, 4.7, 5.2, .05)
    pos(p, "pelvis", 0, -1.4 * lean, 1.6 * lean)
    rot(p, "torso", 8 * lean + 14 * touch - 6 * face, 0, 0)
    rot(p, "chest", 9 * lean + 14 * touch - 9 * face, 9 * touch, 0)
    rot(p, "neck", 9 * lean - 10 * face, 0, .2 * side)
    rot(p, "head", 13 * lean + 12 * touch - 42 * face, -.3 * side, side)
    for sd, s in SIDES:
        rot(p, "upper_arm_" + sd, 17 * lean, 0, 0)
        rot(p, "forearm_" + sd, -20 * lean, 0, 0)
    rot(p, "upper_arm_left", -30 * env(t, 2.2, 2.9, 4.8, 5.5), 0, -4 * env(t, 2.2, 2.9, 4.8, 5.5))
    rot(p, "forearm_left", -54 * env(t, 2.2, 2.9, 4.8, 5.5), 0, 0)
    halo(p, t, lambda u: 1.6 * env(u, .8, 1.2, 1.8, 2.2) + 2.6 * env(u, 4.0, 4.4, 4.7, 5.2), .6 * side)
    return p


# more idles
def idle_drowse(t, e):
    """It goes to sleep on its feet: the head sinks, and sinks, one knee gives; it has itself again with a jerk, the halo jumping,
    and stands a little too straight; and the head begins to sink again, and is stopped."""
    p = {}
    s = .55 * sst(.9, 2.3, t) + .45 * sst(2.3, 3.5, t)
    go = 1 - ss(3.62, 3.76, t)
    s *= go
    j = snap(t, 3.62, .12, .2) * (1 - sst(4.3, 5.4, t))
    again = env(t, 5.4, 6.3, 6.4, 6.65, .02)
    give = window(t, 3.0, 3.5, 3.56, 3.72)
    pos(p, "pelvis", .8 * give, -1.4 * s - 2.8 * give + .2 * j, .8 * s)
    rot(p, "torso", 7 * s - 3 * j + 2 * again, 0, 2 * s)
    rot(p, "chest", 10 * s - 6 * j + 3 * again, 0, 2 * s)
    rot(p, "neck", 11 * s - 4 * j + 4 * again, 0, 0)
    rot(p, "head", 27 * s - 12 * j + 15 * again, 9 * window(t, 4.0, 4.3, 4.6, 5.2), 11 * s - 3 * j + 5 * again)
    for side, d in SIDES:
        rot(p, "upper_arm_" + side, -12 * s + 7 * settle(t, 3.72, 1, 1.4, 1.8), 0, d * (-3 * s + 9 * j))
        rot(p, "forearm_" + side, -5 * s - 13 * j, 0, 0)
        rot(p, "hand_" + side, 8 * s - 22 * j, 0, d * 9 * j)
        pos(p, "upper_arm_" + side, 0, -.7 * s + 1.1 * j, 0)
    pos(p, "halo", 0, -3.4 * s + .8 * j, -1.0 * s)
    rot(p, "halo", 10 * s, 0, 5 * s)
    for i, h in enumerate(fm.HALOS):
        pos(p, h, WIDE[i][0] * 2.4 * j, WIDE[i][1] * 2.4 * j, 0)
    rot(p, "tabard_back", 6 * settle(t, 3.75, 1, 1.4, 2.0), 0, 0)
    return p


def idle_wind(t, e):
    """A wind out of the void, from its right: the robe goes first, then the long arms, then it has to lean on it; a second one
    harder, a hand up before its face; it drops all at once and the First tips after it."""
    p = {}
    g = .6 * (sst(.8, 1.7, t) - sst(2.3, 3.1, t)) + 1.0 * (sst(3.2, 3.9, t) - ss(5.6, 5.85, t))
    late = .6 * (sst(1.0, 2.0, t) - sst(2.6, 3.4, t)) + 1.0 * (sst(3.4, 4.2, t) - ss(5.75, 6.1, t))
    f = late * (1 + .35 * wave(t, .5) + .2 * wave(t, .31, 1))
    lean = .6 * (sst(1.2, 2.1, t) - sst(2.5, 3.3, t)) + (sst(3.5, 4.3, t) - sst(5.75, 6.05, t))
    tip = settle(t, 5.85, 1, .8, 1.9)
    hand = env(t, 3.5, 4.2, 5.5, 6.2, .06)
    pos(p, "pelvis", 1.0 * lean - 1.6 * tip, -1.8 * lean - .8 * abs(tip), 0)
    rot(p, "torso", 3 * lean, -7 * lean, 8 * -lean + 7 * tip)
    rot(p, "chest", 3 * lean, -8 * lean, 5 * -lean + 5 * tip)
    rot(p, "head", 9 * lean, -11 * lean + 6 * hand, -5 * lean + 7 * tip)
    rot(p, "upper_arm_right", -96 * hand, -10 * hand, -4 * f)
    rot(p, "forearm_right", -74 * hand, -36 * hand, 0)
    rot(p, "hand_right", -14 * hand, 0, 4 * f)
    rot(p, "upper_arm_left", 0, 0, -12 * f - 9 * tip)
    rot(p, "forearm_left", -7 * f, 0, -10 * f)
    rot(p, "hand_left", -9 * f, 0, -16 * f)
    rot(p, "tabard_front", -9 * f, 12 * f, -21 * f - 9 * tip)
    rot(p, "tabard_back", 9 * f, -12 * f, -23 * f - 9 * tip)
    pos(p, "halo", 2.2 * late, 0, 0)
    rot(p, "halo", 0, 0, -12 * f)
    return p


def the_first():
    idle = load("the_first")["animations"]["animation.the_first.idle"]
    c = {
        "brink_foot": first(6.6, brink_foot, brink_feet), "rock_listen": first(6.6, rock_listen, hands=ROCK_HANDS), "robe_dust": first(5.6, robe_dust),
        "vessel_pour": first(6.5, vessel_pour, hands=VESSEL_HANDS), "crack_press": first(7.2, crack_press, crack_feet, CRACK_HANDS),
        "chorus_try": first(6.5, chorus_try, try_feet, TRY_HANDS), "bearing": first(6.3, bearing),
        "dust_pour": first(7.8, dust_pour, knee_feet(.3, 1.3, 6.5, 7.6), held(_pour(-1), _pour(1))),
        "ground_mark": first(7.5, ground_mark, mark_feet, held((lambda t: env(t, .7, 1.5, 4.0, 4.8, 0), _mark, [-70, 0, 0, -10, 0, 0, 0]))),
        "kin_robe": first(6.3, kin_robe, hands=KIN_ROBE_HANDS), "kin_robed": first(6.3, kin_robed),
        "hand_give": first(5.9, hand_give, hands=held(_cup(-1), _cup(1))), "hand_take": first(5.9, hand_take, hands=held(_under(-1), _under(1))),
        "mark_show": first(5.6, mark_show, hands=held((lambda t: env(t, .3, 1.0, 2.9, 3.6, 0), _show, [-70, 0, 0, -10, 0, 0, 0]))),
        "mark_look": first(5.9, mark_look, knee_feet(1.9, 2.9, 4.8, 5.7), held((lambda t: env(t, 2.5, 3.2, 4.6, 5.2, 0), lambda t: way(t, (2.4, -7, 18, -8), (3.2, -5, 1.6, -18), (4.6, -5, 1.6, -18), (5.2, -7, 18, -6)), [-60, 0, 0, -20, 0, 0, 0])))}
    for name, fn in (("idle_drowse", idle_drowse), ("idle_wind", idle_wind)):
        c[name] = clipends.pin(fm.build(IL, over_idle(fn, a=.08, r=.1), loop=True, fps=15, whole=True), idle, idle, .5)
    write("the_first", c)


# ---------------------------------------------------------------- the Hollow
def tip(m, p, bone, off=(0, -6, 0)):
    """Where a point of `bone`, `off` from its pivot (x, y, z as it stands), is in the pose p laid over m's idle; an offset for a part of the root."""
    b = m.rig.bones[bone]["pivot"]
    q = m.mats(merge(m.start, p))[bone] @ np.array([-(b[0] + off[0]), b[1] + off[1], b[2] + off[2], 1.0])
    return -q[0], q[1], q[2]


def rags(p, f):
    """f(i) -> degrees back for each rag of its mantle, the long one's tip last."""
    for i, n in enumerate(("shroud_right", "shroud_left", "shroud_left_tip")):
        rot(p, n, f(i), 0, 0)


def tend_gone(t):
    """Its well is gone, and it tends it. Two hands lift a jar that isn't there up off its hip and tip it, slowly; the head
    follows what falls. One hand goes round a rim, brushing it. The hand stops, where there ought to be stone. It looks at
    the ground there; the hands come away."""
    p = {}
    lift = env(t, .3, 1.3, 3.0, 3.8, .05)
    tilt = env(t, 1.35, 2.2, 2.75, 3.2, .04)
    kneel = env(t, 2.7, 3.8, 6.2, 7.3, .04)
    rim = env(t, 3.4, 4.0, 5.3, 6.1, .05)
    ang = 2.1 * sst(3.9, 5.1, t)
    gone = env(t, 5.1, 5.4, 6.0, 6.7, .1)
    pos(p, "root", 0, 1.4 * lift - 5.0 * kneel, 1.6 * kneel)
    rot(p, "torso", -5 * lift + 8 * tilt + 15 * kneel, 9 * lift, 0)
    rot(p, "chest", -4 * lift + 8 * tilt + 14 * kneel - 5 * gone, 10 * lift - 16 * kneel * (ang / 2.1 - .5), 0)
    rot(p, "neck", 8 * tilt + 6 * kneel, 0, 0)
    rot(p, "head", 14 * tilt + 9 * kneel + 11 * gone, -10 * lift + 14 * rim * (ang / 2.1 - .5), 8 * tilt - 13 * gone)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -58 * lift - 10 * tilt, 0, -6 * s * lift)
        rot(p, "forearm_" + side, -44 * lift + 14 * tilt, -s * 16 * lift, 0)
        rot(p, "hand_" + side, -16 * lift + 30 * tilt, 0, 0)
        rot(p, "thigh_" + side, -52 * kneel, 0, s * 3 * kneel)
        rot(p, "shin_" + side, 74 * kneel, 0, 0)
    rot(p, "upper_arm_right", -48 * rim - 8 * math.sin(ang) * rim, (34 - 62 * ang / 2.1) * rim, 0)
    rot(p, "forearm_right", -16 * rim - 22 * gone, 0, 0)
    rot(p, "hand_right", -34 * rim + 30 * gone, 0, 0)
    rot(p, "upper_arm_left", -14 * rim, 0, -10 * rim)
    rot(p, "forearm_left", -30 * rim, 0, 0)
    rot(p, "tabard_front", -16 * kneel, 0, 0)
    rot(p, "tabard_back", 14 * kneel, 0, 0)
    rags(p, lambda i: 9 * env(t, .5 + .15 * i, 1.5 + .15 * i, 2.8, 3.6) - 12 * env(t, 2.9 + .16 * i, 4.0 + .16 * i, 6.3, 7.4) + 7 * settle(t, 5.2 + .1 * i, 1, .9, 1.8))
    ho_halo(p, 14 * kneel, 1.6 * settle(t, 5.15, 1, 1.4, 2))
    fa.flakes(p, t, lambda i, u: (0, -(2 + .5 * (i % 4)) * env(u, 2.9, 4.2 + .1 * i, 6.2, 7.3), 0))
    return p


def ho_halo(p, turn, out=0.0):
    rot(p, "halo", 0, 0, turn)
    for i, h in enumerate(("halo_1", "halo_2", "halo_3", "halo_4")):
        pos(p, h, WIDE[i][0] * out, WIDE[i][1] * out, 0)


def lay_stone(t):
    """It takes hold of a stone, down on its left, that needs both its long arms and all of its back; brings it up and across,
    and sets it where the last one went. It is a little out: a push of one palm. It draws back to look. The hand that goes
    to pat it goes down through."""
    p = {}
    down = env(t, .2, 1.1, 1.7, 2.6, .04)
    car = env(t, 1.5, 2.5, 3.1, 3.9, .03)
    hold = env(t, .5, 1.2, 3.1, 3.55, .03)
    y = 40 * sst(.2, 1.0, t) - 58 * sst(1.6, 2.7, t) + 18 * sst(3.2, 4.2, t)
    push = window(t, 3.75, 4.05, 4.1, 4.35)
    back = env(t, 4.3, 4.8, 6.0, 6.7, .08)
    pat = env(t, 4.95, 5.25, 5.75, 6.4, .02)
    fall = arrive(t, 5.25, 5.5, .15) * (1 - sst(5.8, 6.5, t))
    strain = hold * wave(t, .23) * window(t, 1.2, 1.5, 2.6, 3.0)
    pos(p, "root", 0, -4.4 * down - 1.4 * car + 1.2 * back, -1.4 * car + 2.6 * back)
    rot(p, "torso", 23 * down + 8 * car - 5 * back + 7 * fall, .32 * y, 0)
    rot(p, "chest", 19 * down + 5 * car - 5 * back + 7 * fall, .38 * y, .4 * strain)
    rot(p, "neck", 5 * down + 5 * car, .1 * y, 0)
    rot(p, "head", 8 * down + 15 * car - 3 * back + 18 * fall, .2 * y, 13 * back - 8 * fall)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -44 * hold - 14 * car, 0, s * 7 * hold)
        rot(p, "forearm_" + side, -26 * hold * (1 - down) - 16 * car, -s * 12 * hold, 0)
        rot(p, "hand_" + side, -12 * hold + .8 * strain, 0, s * 22 * hold)
        rot(p, "thigh_" + side, -30 * down - 12 * car, 0, s * 4 * down)
        rot(p, "shin_" + side, 44 * down + 14 * car, 0, 0)
    rot(p, "upper_arm_right", -66 * push - 74 * pat + 40 * fall, -12 * push, 0)
    rot(p, "forearm_right", -30 * (1 - push) * window(t, 3.4, 3.7, 4.1, 4.4) - 12 * pat, 0, 0)
    rot(p, "hand_right", -46 * push - 24 * pat + 40 * fall, 0, 0)
    rot(p, "upper_arm_left", -10 * back, 0, -9 * back)
    rot(p, "tabard_front", -10 * down, 0, 0)
    rags(p, lambda i: -9 * down + 8 * settle(t, 2.7 + .12 * i, 1, .9, 1.6) + 7 * settle(t, 5.4 + .12 * i, 1, 1.1, 1.8))
    ho_halo(p, .3 * y, 1.8 * settle(t, 5.35, 1, 1.5, 2))
    return p


def flake_chase(m):
    """A piece of it comes off and drifts away before its face. It watches it go; a hand goes after it, and shuts on nothing;
    goes after it again, softly, and has it. It presses it back in under its ribs and keeps the hand there. It takes the hand
    away. The piece comes out again."""
    def f(t):
        p = {}
        near = env(t, .5, 1.1, 1.25, 1.7, .04)
        far = env(t, 1.75, 2.4, 2.9, 3.4, .03)
        shut = window(t, 1.15, 1.25, 1.4, 1.7) + window(t, 2.45, 2.6, 3.8, 5.3)
        press = env(t, 3.0, 3.7, 4.9, 5.7, .04)
        look = env(t, 5.4, 5.8, 6.1, 6.9, .06)
        pos(p, "root", -.8 * far, -.6 * far - 1.6 * press, -1.8 * near - 3.4 * far)
        rot(p, "torso", 4 * near + 8 * far + 6 * press, 4 * far, 0)
        rot(p, "chest", 4 * near + 7 * far + 9 * press, 9 * far - 4 * press, 0)
        rot(p, "head", -9 * near - 14 * far + 17 * press - 7 * look, -14 * near - 10 * far + 4 * press - 14 * look, 7 * far + 6 * press - 9 * look)
        rot(p, "upper_arm_right", -96 * near - 104 * far - 26 * press, 0, 9 * near + 3 * far)
        rot(p, "forearm_right", -26 * near - 4 * far - 98 * press, -44 * press, 0)
        rot(p, "hand_right", -30 * (near + far) * (1 - shut) + 30 * shut * (near + far) - 8 * press, 0, 0)
        rot(p, "upper_arm_left", 8 * far - 12 * press, 0, -9 * far)
        rot(p, "forearm_left", -34 * press, 0, 0)
        for side, s in SIDES:
            rot(p, "thigh_" + side, 9 * far - 8 * press, 0, 0)
            rot(p, "shin_" + side, 8 * far + 10 * press, 0, 0)
        rags(p, lambda i: 9 * env(t, .6 + .15 * i, 1.3 + .15 * i, 1.4, 2) + 14 * env(t, 1.9 + .15 * i, 2.7 + .15 * i, 3.0, 3.8) - 6 * press)
        ho_halo(p, -10 * far, -1.4 * press + 1.6 * settle(t, 5.35, 1, 1.4, 2))
        # the piece: off by itself, blown a little further by the hand, then in the hand, in its ribs, and out
        free = way(t, (0, -5, 47, -2), (1.1, -7, 51, -19), (1.2, -7, 51, -19), (1.75, -4, 55, -26), (2.5, -5, 53, -26))
        hand = tip(m, p, "hand_right", (0, -7, -1.5))
        out = way(t, (0, -1, 38, -3), (5.1, -1, 38, -3), (5.9, -3, 45, -10), (6.9, -5, 47, -2))
        g, o = sst(2.4, 2.6, t), sst(4.9, 5.3, t)
        at = [(a * (1 - g) + b * g) * (1 - o) + c * o for a, b, c in zip(free, hand, out)]
        base = m.start.get("flake_1", {}).get("position", (0, 0, 0))
        root = merge(m.start, p)["root"]["position"]
        pos(p, "flake_1", at[0] + 5 - base[0], at[1] - 47 - base[1] - root[1], at[2] + 2 - base[2] - root[2])
        rot(p, "flake_1", 200 * sst(.2, 2.4, t) + 160 * sst(5.0, 6.8, t), 180 * sst(.2, 2.4, t) + 180 * sst(5.0, 6.8, t), 0)
        return p
    return f


def ground_feel(t):
    """To stand on something. It lets itself down with great care, toes, and then the soles, and there it is: upright, arms by its
    sides, the head up. One foot goes on through. It is a while before it looks; it takes the leg out with a jerk, and hangs."""
    p = {}
    d = env(t, .3, 1.5, 4.7, 5.4, .02)
    sunk = .5 * sst(2.5, 3.3, t) * (1 - ss(4.7, 4.9, t)) + .5 * sst(3.3, 4.2, t) * (1 - ss(4.7, 4.9, t))
    look = env(t, 3.6, 4.1, 4.7, 5.6, .06)
    jerk = settle(t, 4.72, 1, 1.8, 3)
    pos(p, "root", -.9 * sunk, -4.1 * d - 1.3 * sunk + 2.0 * jerk, 0)
    rot(p, "pelvis", -3 * d, 0, -5 * sunk)
    rot(p, "torso", -5 * d + 7 * look, 0, -3 * sunk)
    rot(p, "chest", -7 * d + 9 * look, 0, 5 * sunk)
    rot(p, "head", -13 * d + 42 * look, -10 * look, -8 * sunk + 5 * jerk)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 4 * d, 0, -s * 9 * d + s * 24 * (sunk * .4 + max(0, jerk)))
        rot(p, "forearm_" + side, 12 * d - 18 * max(0, jerk), 0, 0)
        rot(p, "hand_" + side, -34 * sunk * (s > 0) - 8 * d, 0, 0)
        rot(p, "thigh_" + side, -7 * d, 0, 0)
        rot(p, "shin_" + side, -13 * d, 0, 0)
        rot(p, "foot_" + side, -24 * env(t, .9 if s > 0 else 1.1, 1.6 if s > 0 else 1.9, 4.7, 5.3, .04), 0, 0)
    pos(p, "thigh_right", 0, -4.5 * sunk, 0)
    pos(p, "shin_right", 0, -4.0 * sunk, 0)
    rot(p, "thigh_right", -34 * max(0, jerk), 0, 0)
    rot(p, "shin_right", 40 * max(0, jerk), 0, 0)
    rags(p, lambda i: -7 * d + 12 * settle(t, 4.75 + .1 * i, 1, 1.0, 1.5))
    ho_halo(p, 0, -1.6 * d * (1 - sunk) + 2.4 * settle(t, 4.72, 1, 1.4, 2))
    fa.flakes(p, t, lambda i, u: (0, 0, 0) if u < 4.7 else tuple(4.0 * settle(u, 4.72 + .02 * i, 1, .7, 1.6) * v for v in (math.cos(2.1 * i), .7, math.sin(2.1 * i))))
    return p


def wall_press(t):
    """Rock is still rock. It lays both hands on it, and its forehead between them, and hangs there with its legs trailing. One hand
    begins to go in. It takes it out and looks at the palm."""
    p = {}
    on = env(t, .5, 1.5, 4.0, 5.0, .03)
    lean = env(t, 1.4, 2.4, 3.9, 4.9, .03)
    inn = sst(2.9, 3.8, t) * (1 - ss(4.05, 4.25, t))
    palm = env(t, 4.2, 4.7, 5.6, 6.4, .06)
    pos(p, "root", 0, -1.0 * lean, -2.6 * on - 2.0 * lean + 2.0 * palm)
    rot(p, "torso", 6 * on + 9 * lean, 0, 0)
    rot(p, "chest", 5 * on + 9 * lean, -5 * inn, 0)
    rot(p, "neck", 6 * lean, 0, 0)
    rot(p, "head", -9 * on + 22 * lean + 15 * palm, -9 * palm, 7 * lean + 9 * palm)
    for side, s, b in (("right", 1, 0), ("left", -1, .2)):
        a = env(t, .4 + b, 1.35 + b, 4.0 + 2 * b, 4.9 + 2 * b, .04)
        rot(p, "upper_arm_" + side, (-61 if s > 0 else -50) * a - 7 * lean, 0, s * 17 * a)
        rot(p, "forearm_" + side, (-75 if s > 0 else -89) * a - 20 * lean, 0, 0)
        rot(p, "hand_" + side, (-21 if s > 0 else -36) * a + 12 * lean, 0, 0)
        rot(p, "thigh_" + side, (14 if s > 0 else 9) * lean, 0, 0)
        rot(p, "shin_" + side, (6 if s > 0 else 14) * lean, 0, 0)
    pos(p, "forearm_right", 0, -2.0 * inn, 0)
    pos(p, "hand_right", 0, -3.6 * inn, 0)
    rot(p, "upper_arm_right", -30 * palm, 0, 0)
    rot(p, "forearm_right", -74 * palm, -20 * palm, 0)
    rot(p, "hand_right", -10 * palm, -70 * palm, 0)
    rags(p, lambda i: 8 * env(t, .8 + .2 * i, 1.9 + .2 * i, 4.0, 5.0) + 6 * settle(t, 4.2 + .12 * i, 1, 1, 1.8))
    ho_halo(p, 8 * lean, -1.2 * lean + 1.8 * settle(t, 4.15, 1, 1.4, 2))
    return p


def eye_ask(t):
    """Somebody still looks at it. It comes near the great eye, a hand up, and holds that before it: is this here? It moves the
    hand to one side, slowly, and the eye goes with it; and back; and that will do. It lays the hand on its own breast."""
    p = {}
    a = env(t, .5, 1.3, 3.9, 4.6, .04)
    x = 34 * sst(1.7, 2.4, t) - 62 * sst(2.7, 3.5, t) + 28 * sst(3.9, 4.5, t)
    br = env(t, 4.2, 4.8, 5.4, 6.2, .06)
    pos(p, "root", 0, .8 * a, -2.8 * a)
    rot(p, "torso", 5 * a, .1 * x, 0)
    rot(p, "chest", 4 * a + 5 * br, .16 * x, 0)
    rot(p, "head", -13 * a + 13 * br, .12 * x, 10 * a - .12 * x + 6 * br)
    rot(p, "upper_arm_right", -92 * a - 22 * br, .75 * x * a, 0)
    rot(p, "forearm_right", -16 * a - 104 * br, -40 * br, 0)
    rot(p, "hand_right", -58 * a, .3 * x * a, 0)
    rot(p, "upper_arm_left", 6 * a, 0, -7 * a)
    rags(p, lambda i: 8 * env(t, .6 + .16 * i, 1.6 + .16 * i, 3.9, 5))
    ho_halo(p, -.3 * x, -1.2 * a)
    return p


def drift_sleep(t, e, L):
    """It goes. The head sinks, the arms go slack, the whole of it sinks and begins to come apart at the joints; its toes find the
    ground; and it pulls together with a start, and up."""
    p = {}
    s = sst(1.5, 9.5, t) * (1 - ss(10.4, 10.9, t))
    j = settle(t, 10.5, 1, .8, 1.0)
    up = env(t, 10.5, 11.2, 13.0, 17.0, .05)
    pos(p, "root", 0, -4.4 * s + 2.2 * up, 0)
    rot(p, "torso", 8 * s - 7 * up, 0, 0)
    rot(p, "chest", 9 * s - 6 * up, 0, 5 * s)
    rot(p, "neck", 9 * s, 0, 0)
    rot(p, "head", 22 * s - 17 * up, 26 * env(t, 11.8, 12.8, 13.6, 15.5), 14 * s)
    for i, (b, d) in enumerate((("upper_arm_right", (-.5, -1, 0)), ("forearm_right", (0, -1.6, 0)), ("hand_right", (0, -2.0, 0)), ("forearm_left", (0, -1.2, 0)),
                                ("hand_left", (0, -1.6, 0)), ("shin_right", (0, -.7, 0)), ("shin_left", (0, -1.0, .4)))):
        k = sst(4 + .5 * i, 9.8, t) * (1 - ss(10.4 + .03 * i, 10.8 + .03 * i, t))
        pos(p, b, *(v * k for v in d))
    for side, q in SIDES:
        rot(p, "upper_arm_" + side, 9 * s - 14 * up, 0, q * (-4 * s + 11 * up))
        rot(p, "forearm_" + side, 11 * s - 22 * up, 0, 0)
        rot(p, "hand_" + side, -10 * s, 0, 0)
        rot(p, "foot_" + side, -30 * sst(7.5, 9.8, t) * (1 - ss(10.4, 10.8, t)), 0, 0)
    ho_halo(p, 16 * s, 2.4 * s - 1.5 * up)
    rags(p, lambda i: -6 * s + 9 * settle(t, 10.6 + .2 * i, 1, .6, .8))
    rot(p, "head", 4 * j, 0, 0)
    return p


def drift_hold(t, e, L):
    """Its right hand has begun to come away at the wrist. It notices; takes hold of it with the other, sets it back where it goes,
    and holds it on for a good while. It opens and shuts it, and lets go."""
    p = {}
    off = sst(1.0, 4.4, t) * (1 - ss(6.7, 7.5, t))
    up = env(t, 3.6, 5.4, 13.0, 16.0, .03)
    grip = env(t, 5.0, 6.6, 11.2, 13.5, .03)
    work = window(t, 13.0, 13.5, 13.7, 14.2) + window(t, 14.2, 14.7, 14.8, 15.4)
    rot(p, "head", 21 * up, -13 * up, 7 * up)
    rot(p, "neck", 6 * up, 0, 0)
    rot(p, "chest", 6 * up, 0, 0)
    rot(p, "upper_arm_right", -30 * up, 0, -7 * up)
    rot(p, "forearm_right", -62 * up, -26 * up, 0)
    pos(p, "hand_right", -.6 * off, -4.2 * off, .8 * off)
    rot(p, "hand_right", 20 * off + 28 * work, 24 * off, 0)
    rot(p, "upper_arm_left", -34 * grip, 0, 5 * grip)
    rot(p, "forearm_left", -66 * grip, 36 * grip, 0)
    rot(p, "hand_left", 14 * grip, 0, 0)
    ho_halo(p, 0, -1.0 * grip)
    return p


def hollow():
    m = Moments("hollow", "drift")
    c = {n: m.once(L, fn) for n, L, fn in (("tend_gone", 7.4, tend_gone), ("lay_stone", 6.8, lay_stone), ("flake_chase", 7.0, flake_chase(m)),
                                           ("ground_feel", 6.6, ground_feel), ("wall_press", 6.5, wall_press), ("eye_ask", 6.3, eye_ask))}
    drift = load("hollow")["animations"]["animation.hollow.drift"]
    for n, fn in (("drift_sleep", drift_sleep), ("drift_hold", drift_hold)):
        c[n] = clipends.pin(clip(9.0, ho.over_drift(fn)), drift, drift, .5)
    write("hollow", c)


# ---------------------------------------------------------------- the Peeled
def stepping(m, length, fn, right=None):
    """m.once for one that takes its right foot off the ground: right(t) -> (thigh, shin) degrees on top of the planted leg."""
    warm = [[m.start.get(b, {}).get("rotation", (0, 0, 0))[a] + ((-6.0, 12.0, -6.0)[i] if a == 0 else 0.0) for i, (b, axes) in enumerate(leg) for a in axes] for leg in m.legs]

    def f(t):
        p = m.plant(merge(m.start, fn(t)), warm)
        if right:
            th, sh = right(t)
            rot(p, "thigh_right", th, 0, 0)
            rot(p, "shin_right", sh, 0, 0)
        return p
    idle = {"bones": {b: {ch: {"0.0": {"post": {"vector": list(v)}}} for ch, v in chans.items()} for b, chans in m.start.items()}}
    return clipends.pin(clip(length, f, loop=False, fps=30), idle, idle, .12)


def brink_step(t):
    """It walks as it used to, when it need not mind where the ground stops. A foot goes out, and down, and there is nothing. All of
    it jerks back over the other leg, low, arms flung out. It holds that. Then it bends forward and looks where it put its foot."""
    p = {}
    go = env(t, .3, 1.0, 1.35, 1.6, .02)
    fall = window(t, 1.2, 1.45, 1.46, 1.62)
    back = arrive(t, 1.48, 1.72, .2) * (1 - sst(2.6, 3.4, t))
    peer = env(t, 2.9, 3.6, 4.6, 5.5, .06)
    tr = window(t, 1.75, 1.85, 2.2, 2.7)
    pos(p, "pelvis", -.6 * go, -1.2 * go - 3.6 * fall - 5.6 * back - 2.4 * peer, -3.0 * go - 2.0 * fall + 4.0 * back + 1.2 * peer)
    rot(p, "pelvis", -4 * back, 0, 0)
    rot(p, "torso", -5 * go + 17 * fall + 12 * back + 27 * peer, 0, 5 * tr * wave(t, .3))
    rot(p, "neck", 3 * back + 5 * peer, 0, 0)
    rot(p, "head", -9 * go + 5 * fall - 14 * back + 20 * peer, 0, 7 * go - 12 * peer)
    rot(p, "jaw", 20 * back + 8 * peer, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -s * 24 * go - 34 * fall - 22 * back - 10 * peer, 0, s * (4 * go + 34 * fall + 50 * back + 5 * peer))
        rot(p, "forearm_" + side, -10 * go - 30 * fall - 42 * back - 16 * peer, 0, 0)
        rot(p, "hand_" + side, -26 * fall - 34 * back + 6 * tr * wave(t, .17, s), 0, 0)
    skin(p, .8 * window(t, 1.35, 1.5, 1.9, 2.6), t, tr)
    return p


def _brink_right(t):
    go = env(t, .3, .95, 1.35, 1.58, .02)
    fall = window(t, 1.2, 1.4, 1.45, 1.6)
    return -34 * go + 6 * fall + -30 * arc(t, 1.4, 1.75), 26 * arc(t, .3, .95) + 4 * go - 8 * fall + 60 * arc(t, 1.4, 1.78)


def heave_block(t):
    """Its hands remember blocks. It gets both of them round the edges of the one before it and heaves, all its length bent to
    that; they slip, and it goes up with nothing. It looks at one hand. It tries again, shaking; and stops, still bent
    there; lets go; and stays looking at the block a moment before it stands."""
    p = {}
    a = env(t, .3, 1.1, 1.95, 2.02, .03)
    pull = ss(1.25, 1.9, t) * (1 - ss(1.95, 2.03, t))
    slip = snap(t, 1.96, .12, .3) * (1 - sst(2.3, 3.0, t))
    see = env(t, 2.6, 3.0, 3.4, 3.9, .1)
    b = env(t, 3.6, 4.3, 5.7, 6.9, .03)
    heave = sst(4.5, 5.2, t) * (1 - sst(5.35, 5.7, t))
    d = a + b
    shake = heave * wave(t, .13) + .6 * pull * wave(t, .17)
    grip = a + env(t, 3.6, 4.3, 5.6, 6.2, .02)
    pos(p, "pelvis", .3 * shake, -8.0 * d + 1.4 * pull + 1.6 * heave - 2.0 * slip, 4.0 * d + 3.0 * slip)
    rot(p, "pelvis", 14 * d, 0, 0)
    rot(p, "torso", 40 * d - 7 * pull - 8 * heave - 22 * slip + 5 * see, 9 * slip, .8 * shake)
    rot(p, "neck", 6 * d - 6 * slip, 0, 0)
    rot(p, "head", -12 * d - 13 * pull - 9 * heave - 20 * slip + 24 * see + 20 * sst(5.5, 5.9, t) * b, -16 * see, 9 * see + 1.5 * shake)
    rot(p, "jaw", 16 * pull + 22 * heave + 12 * slip, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -80 * grip - 78 * slip, 0, s * (15 * grip + 24 * slip))
        rot(p, "forearm_" + side, -22 * grip + 6 * (pull + heave) - 26 * slip, s * 12 * grip, 0)
        rot(p, "hand_" + side, -16 * grip - 30 * slip + 1.5 * shake, 0, -s * 22 * grip)
    rot(p, "upper_arm_right", -30 * see, 0, -4 * see)
    rot(p, "forearm_right", -72 * see, -14 * see, 0)
    rot(p, "hand_right", -20 * see + 12 * see * wave(t, .5), -60 * see, 0)
    skin(p, .5 * pull + .7 * slip + .7 * heave, t, pull + heave)
    return p


def back_rub(t):
    """The skin of its back itches where it lifts. It lets itself against the rock and rubs: down, and up, and across, the head
    going back, the jaw loose; one good long one; and comes off it, and shakes its shoulders straight."""
    p = {}
    on = env(t, .3, .9, 4.2, 4.9, .05)
    k = window(t, .9, 1.2, 3.8, 4.2)
    up = k * (wave(t, .72) + .35 * wave(t, .31)) * (1 - .5 * window(t, 2.6, 2.8, 3.0, 3.2)) - 1.2 * window(t, 3.1, 3.6, 3.7, 4.15)
    ac = k * wave(t, 1.05, .8)
    shr = window(t, 4.75, 4.85, 5.1, 5.35)
    pos(p, "pelvis", 1.3 * ac, -4.4 * on + 2.1 * up, 2.6 * on)
    rot(p, "pelvis", 0, 0, -2 * ac)
    rot(p, "torso", -8 * on - 2 * up, 7 * ac, 6 * ac)
    rot(p, "neck", -7 * on, 0, 0)
    rot(p, "head", -17 * on - 5 * up, 12 * ac, 11 * k * wave(t, 1.05, .1) + 9 * shr * wave(t, .2))
    rot(p, "jaw", 17 * on * (.6 + .4 * wave(t, .72, 1)), 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 15 * on - 7 * up * (1 if s > 0 else .7), 0, s * (9 * on + 4 * ac))
        rot(p, "forearm_" + side, -22 * on + 5 * up, 0, 0)
        rot(p, "hand_" + side, -20 * on + 5 * ac, 0, 0)
        pos(p, "upper_arm_" + side, 0, 1.2 * shr * wave(t, .22, s), 0)
    skin(p, .15 * on + .7 * window(t, 4.6, 4.8, 5.0, 5.5), t, .5 * k + shr)
    return p


def pool_burn(t):
    """Its face is in there. It goes down to that on bent knees, and a finger goes out to touch the other one, and it burns; it always
    burns. The hand is back at its chest before the rest of it knows. It looks at the hand. The face is still in there."""
    p = {}
    d = env(t, .3, 1.3, 5.2, 6.2, .04)
    r = env(t, 1.7, 2.5, 2.6, 2.72, .0)
    hurt = snap(t, 2.62, .1, .25) * (1 - sst(4.2, 4.9, t))
    look = env(t, 3.1, 3.5, 3.9, 4.4, .08)
    tilt = env(t, 1.1, 1.6, 2.4, 2.65, .06)
    pos(p, "pelvis", 0, -8.4 * d + 2.2 * hurt, 3.6 * d + 2.0 * hurt)
    rot(p, "pelvis", 10 * d, 0, 0)
    rot(p, "torso", 34 * d - 17 * hurt + 7 * r, -8 * r, 0)
    rot(p, "neck", 8 * d, 0, 0)
    rot(p, "head", 2 * d - 20 * hurt + 22 * look, -14 * look, 14 * tilt + 8 * look - 12 * env(t, 4.5, 4.8, 5.1, 5.6))
    rot(p, "jaw", 24 * window(t, 2.62, 2.7, 3.0, 3.6), 0, 0)
    rot(p, "upper_arm_right", -82 * r - 34 * hurt, 0, 4 * r)
    rot(p, "forearm_right", -6 * r - 92 * hurt, -26 * hurt, 0)
    rot(p, "hand_right", -24 * r + 26 * hurt + 7 * hurt * wave(t, .16) * window(t, 2.7, 2.8, 3.3, 3.8), 0, 0)
    rot(p, "upper_arm_left", -34 * d - 14 * hurt, 0, -7 * d - 14 * hurt)
    rot(p, "forearm_left", -62 * d - 18 * hurt, 34 * hurt, 0)
    rot(p, "hand_left", 12 * d, 0, 0)
    skin(p, .7 * window(t, 2.62, 2.75, 3.2, 3.9), t, hurt)
    return p


def halo_feel(t):
    """It pulls itself up quite straight, arms down, feet together, still, as they stand. That is right. Then there was something
    behind the head: a hand goes up to it, and feels about there; the other goes; there isn't. The head turns to look behind
    for it, and all the straightness goes out of it."""
    p = {}
    up = env(t, .3, 1.2, 4.6, 5.0, .05)
    r, l = env(t, 1.8, 2.5, 4.0, 4.7, .05), env(t, 2.8, 3.4, 4.2, 4.9, .05)
    turn = env(t, 4.0, 4.5, 5.0, 5.5, .06)
    sag = env(t, 4.8, 5.4, 5.7, 6.6, .06)
    pos(p, "pelvis", 0, .5 * up - 3.4 * sag, 0)
    rot(p, "pelvis", -4 * up, 0, 0)
    rot(p, "torso", -13 * up + 14 * sag, 4 * (l - r) + 10 * turn, 0)
    rot(p, "neck", -5 * up + 7 * sag, 10 * turn, 0)
    rot(p, "head", -8 * up + 12 * r * (1 - turn) + 20 * sag, 44 * turn, 5 * (r - l))
    rot(p, "jaw", 13 * sag, 0, 0)
    for side, s, a in (("right", 1, r), ("left", -1, l)):
        g = a * window(t, 2.4 if s > 0 else 3.3, 2.7 if s > 0 else 3.5, 3.9, 4.3)
        rot(p, "upper_arm_" + side, 5 * up - 138 * a, 0, s * (-5 * up + 24 * a))
        rot(p, "forearm_" + side, 6 * up - 74 * a + 9 * g * wave(t, .62, s), -s * 24 * a, 0)
        rot(p, "hand_" + side, -4 * up - 22 * a + 20 * g * wave(t, .42, s), s * 16 * g * wave(t, .7), 0)
        rot(p, "upper_arm_" + side, 11 * settle(t, 4.85, 1, 1.5, 2.8), 0, 0)
    skin(p, -.25 * up + .5 * sag, t)
    return p


# the Hushed one, blind
def edge_feel(t):
    """The sound of its steps has stopped coming back from in front. It goes down on its haunches, and a hand goes over the brink
    and feels down the rock, as far as the arm goes, and then a little farther. Nothing. It draws the hand in, and turns its
    head to hear how deep."""
    p = {}
    d = env(t, .3, 1.2, 4.9, 6.0, .04)
    ov = env(t, 1.2, 1.9, 3.4, 4.1, .03)
    dn = env(t, 1.9, 3.0, 3.4, 4.0, .02)
    hear = env(t, 3.8, 4.3, 5.0, 5.8, .06)
    pos(p, "pelvis", 0, -12.0 * d, 5.4 * d - 1.2 * dn)
    rot(p, "pelvis", 12 * d, 0, 0)
    rot(p, "torso", 34 * d + 8 * dn, -9 * dn, -7 * dn)
    rot(p, "neck", 4 * d, 0, 0)
    rot(p, "head", -14 * d - 8 * dn + 10 * hear, 30 * dn - 44 * hear, 10 * dn - 22 * hear)
    rot(p, "jaw", 9 * dn, 0, 0)
    rot(p, "upper_arm_right", -88 * ov + 22 * dn, 0, 4 * ov)
    rot(p, "forearm_right", -14 * ov - 4 * dn, 0, 0)
    rot(p, "hand_right", -34 * ov + 32 * dn + 14 * dn * wave(t, .5), 0, 0)
    scl(p, "upper_arm_right", 1, 1 + .45 * dn, 1)
    rot(p, "upper_arm_right", -24 * hear, 0, 0)
    rot(p, "forearm_right", -46 * hear, 0, 0)
    rot(p, "upper_arm_left", -62 * d, 0, -14 * d)
    rot(p, "forearm_left", -38 * d, 0, 0)
    rot(p, "hand_left", -30 * d, 0, 0)
    skin(p, .35 * d, t)
    return p


def wall_read(t):
    """Both palms to the rock, and they walk, one over the other, slowly up and along, reading it; one stops, goes back, and goes over
    a place again. The face is turned away the whole time. The brow comes to rest there."""
    p = {}
    on = env(t, .4, 1.2, 5.3, 6.3, .03)
    rest = env(t, 3.9, 4.6, 5.3, 6.1, .04)
    pos(p, "pelvis", 0, -2.4 * on - 1.4 * rest, -1.6 * on - 1.8 * rest)
    rot(p, "torso", 9 * on + 9 * rest, 4 * wave(t, 2.6) * on, 0)
    rot(p, "neck", 4 * on + 9 * rest, 0, 0)
    rot(p, "head", 4 * on + 11 * rest, -42 * on * (1 - .75 * rest), -13 * on)
    rot(p, "jaw", 8 * on, 0, 0)
    steps = {"right": ((1.4, 1.9, 1.0), (2.8, 3.1, -.55), (3.25, 3.6, .5)), "left": ((2.0, 2.6, 1.0),)}
    for side, s in SIDES:
        h = sum(k * sst(a, b, t) for a, b, k in steps[side])
        off = sum(arc(t, a, b) for a, b, _ in steps[side])
        a = env(t, .35 if s > 0 else .6, 1.2 if s > 0 else 1.5, 5.3, 6.2, .03)
        rot(p, "upper_arm_" + side, a * (-47 - 47 * h) - 16 * rest, 0, s * a * (13 + 5 * h))
        rot(p, "forearm_" + side, a * (-104 + 24 * h - 14 * off) - 6 * rest, 0, 0)
        rot(p, "hand_" + side, a * (-8 + 21 * h + 10 * off) + 13 * rest, 0, a * 12 * math.sin(6 * t) * window(t, 2.8, 3.0, 3.4, 3.7) * (s > 0))
    skin(p, .3 * on, t)
    return p


def sculk_listen(t):
    """It kneels to the sculk and lays the side of its head on it, as one does to a door. What is down there has a beat: the head
    lifts and lies down again to it; a finger begins to tap it out, softly, behind each beat. The tapping stops first."""
    p = {}
    d = env(t, .3, 1.3, 5.6, 6.8, .04)
    beats = (2.0, 2.9, 3.8, 4.7)
    b = sum(math.exp(-((t - k) / .13) ** 2) for k in beats)
    tap = sum(math.exp(-((t - k - .16) / .07) ** 2) for k in beats[1:3])
    pos(p, "pelvis", 0, -15.0 * d, 8.0 * d)
    rot(p, "pelvis", 14 * d, 0, 0)
    rot(p, "torso", 84 * d - 1.5 * b, -12 * d, 8 * d)
    rot(p, "neck", 14 * d, 20 * d, 14 * d)
    rot(p, "head", 6 * d - 6 * b, 30 * d, 46 * d - 5 * b)
    rot(p, "jaw", 7 * b, 0, 0)
    rot(p, "upper_arm_right", -146 * d, 0, 8 * d)
    rot(p, "forearm_right", -34 * d, 0, 0)
    rot(p, "hand_right", -6 * d - 26 * tap, 0, 0)
    rot(p, "upper_arm_left", -120 * d, 0, -14 * d)
    rot(p, "forearm_left", -62 * d, 0, 0)
    rot(p, "hand_left", 4 * d, 0, 0)
    skin(p, .4 * d + .5 * b * d, t)
    return p


def face_feel(t):
    """It feels its face, to know whose it is: along the jaw, up over where the eyes would be, and there the fingers stop, and go over
    that again. It takes the hands down and holds them before it, as if it had something in them now."""
    p = {}
    r, l = env(t, .4, 1.1, 3.7, 4.4, .04), env(t, .65, 1.4, 3.9, 4.6, .04)
    up = sst(1.5, 2.3, t) - .5 * sst(2.6, 2.9, t) + .5 * sst(3.0, 3.4, t)
    hold = env(t, 3.8, 4.4, 5.0, 5.8, .06)
    pos(p, "pelvis", 0, -1.8 * r, .6 * r)
    rot(p, "torso", 6 * r + 5 * hold, 0, 0)
    rot(p, "neck", 9 * r, 0, 0)
    rot(p, "head", 13 * r - 11 * up * r + 12 * hold, 0, 9 * (l - r) + 7 * window(t, 2.6, 2.9, 3.3, 3.7) - 8 * hold)
    rot(p, "jaw", 12 * r * (1 - up), 0, 0)
    for side, s, a in (("right", 1, r), ("left", -1, l)):
        rot(p, "upper_arm_" + side, -58 * a - 12 * up * a - 28 * hold, 0, s * 9 * a)
        rot(p, "forearm_" + side, -104 * a - 9 * up * a - 48 * hold, -s * (17 * a + 8 * hold), 0)
        rot(p, "hand_" + side, -12 * a + 14 * a * wave(t, .8, s) * window(t, 2.3, 2.6, 3.4, 3.7), -s * 40 * hold, 0)
    skin(p, .3 * r, t)
    return p


def echo_lead(t):
    """One of them lifts a long arm, for no reason, and there it stays; the other's is up as well. It turns its head: the other
    turns. It lets the arm go; so does the other. They stand and look at each other, a while, to see which of them it was."""
    return _echo(t, 0, 1)


def echo_follow(t):
    """The other of the two: the same, a beat behind it, and with the wrong arm."""
    return _echo(t, .42, -1)


def _echo(t, lag, s):
    p = {}
    u = t - lag
    me, you = ("right", "left") if s > 0 else ("left", "right")
    a = env(u, .5, 1.3, 2.9, 3.05, .05)
    turn = env(u, 1.8, 2.15, 2.75, 3.3, .08)
    drop = settle(u, 3.05, 1, 1.5, 2.6)
    peer = env(u, 3.6, 4.1, 4.8, 5.5, .06)
    pos(p, "pelvis", 0, -1.6 * a - 2.0 * peer, -.8 * peer)
    rot(p, "torso", -4 * a + 10 * peer, s * -7 * a, 0)
    rot(p, "head", 5 * peer, s * 30 * turn, s * (12 * a - 15 * peer))
    rot(p, "jaw", 11 * peer, 0, 0)
    rot(p, "upper_arm_" + me, -112 * a + 16 * drop, 0, s * (13 * a))
    rot(p, "forearm_" + me, -34 * a + 8 * drop, 0, 0)
    rot(p, "hand_" + me, -20 * a + 20 * a * wave(t, .9) * window(u, 1.2, 1.4, 1.8, 2.1), 0, 0)
    rot(p, "upper_arm_" + you, 7 * a, 0, -s * 4 * a)
    skin(p, .4 * a + .3 * peer, t)
    return p


def idle_doze(t, e):
    """Its head goes, by drops, each caught a little later than the one before; the knees give; it jerks up and looks round for
    what did that."""
    p = {}
    s = .3 * sst(.6, 1.3, t) + .35 * sst(1.7, 2.3, t) + .35 * sst(2.7, 3.5, t)
    c = .14 * (settle(t, 1.3, 1, 1.5, 4) + settle(t, 2.3, 1, 1.5, 4))
    w = ss(4.25, 4.4, t)
    s = (s + c) * (1 - w)
    j = settle(t, 4.3, 1, 1.7, 2.6)
    look = 34 * env(t, 4.7, 5.0, 5.5, 5.8, .1) - 30 * env(t, 5.6, 5.95, 6.3, 7.1, .1)
    pos(p, "pelvis", 0, -4.2 * s - 1.5 * max(0, j), 1.2 * s)
    rot(p, "torso", 15 * s - 7 * j, .15 * look, 5 * s)
    rot(p, "neck", 9 * s, 0, 0)
    rot(p, "head", 26 * s - 11 * j, look, 13 * s)
    rot(p, "jaw", 20 * s, 0, 0)
    for side, q in SIDES:
        rot(p, "upper_arm_" + side, -7 * s - 13 * max(0, j), 0, q * 15 * max(0, j))
        rot(p, "forearm_" + side, 5 * s - 20 * max(0, j), 0, 0)
    skin(p, .7 * window(t, 4.25, 4.4, 4.6, 5.3), t)
    return p


def idle_sway(t, e):
    """It forgets which leg it was on: a long lean out to one side, past where one can stand like that, held there, head hanging
    the other way; and it is let back slowly, an arm trailing."""
    p = {}
    a = env(t, .8, 2.6, 4.4, 6.6, .02)
    pos(p, "pelvis", -2.6 * a, -2.2 * a, 0)
    rot(p, "pelvis", 0, 0, 5 * a)
    rot(p, "torso", 4 * a, -8 * a, 15 * a)
    rot(p, "head", 6 * a, 10 * a, -27 * a - 5 * a * wave(t, 1.3))
    rot(p, "jaw", 10 * a, 0, 0)
    rot(p, "upper_arm_right", 0, 0, 9 * env(t, 1.0, 2.9, 4.4, 6.9, .1))
    rot(p, "forearm_right", -12 * env(t, 1.2, 3.1, 4.4, 7.0, .1), 0, 0)
    rot(p, "upper_arm_left", -10 * a, 0, 15 * env(t, 1.1, 3.0, 4.6, 7.1, .12))
    rot(p, "forearm_left", -14 * a, 0, 0)
    skin(p, .25 * a, t)
    return p


def peeled():
    m = Moments("peeled", "idle", legs=[[("thigh_" + side, (0, 2)), ("shin_" + side, (0,))] for side, _ in SIDES])
    c = {n: m.once(L, fn) for n, L, fn in (("heave_block", 7.2, heave_block), ("back_rub", 5.6, back_rub), ("pool_burn", 6.4, pool_burn), ("halo_feel", 6.8, halo_feel),
                                           ("edge_feel", 6.2, edge_feel), ("wall_read", 6.5, wall_read), ("sculk_listen", 7.0, sculk_listen), ("face_feel", 6.0, face_feel),
                                           ("echo_lead", 6.0, echo_lead), ("echo_follow", 6.4, echo_follow))}
    c["brink_step"] = stepping(m, 5.7, brink_step, _brink_right)
    idle = load("peeled")["animations"]["animation.peeled.idle"]
    mv = Moments("peeled", "idle", legs=m.legs)
    for n, fn in (("idle_doze", idle_doze), ("idle_sway", idle_sway)):
        c[n] = clipends.pin(over_main(mv, "peeled", "idle", 8.0, fn), idle, idle, .5)
    write("peeled", c)


def over_main(m, model, name, L, fn, fps=15, base=None):
    """fn(t, e) laid over the main idle itself (not its first pose), the feet held on their places: an idle's variation."""
    base = base or base_of(model, name)
    warm = [[m.start.get(b, {}).get("rotation", (0, 0, 0))[a] + ((-6.0, 12.0, -6.0)[i] if a == 0 else 0.0) for i, (b, axes) in enumerate(leg) for a in axes] for leg in m.legs]

    def f(t):
        p = {}
        for (b, ch) in base.tracks:
            p.setdefault(b, {})[ch] = list(base.at(b, ch, t % base.length))
        return m.plant(merge(p, fn(t, 1.0)), warm)
    return clip(L, f, loop=True, fps=fps)


# ---------------------------------------------------------------- the Threshold Keeper
STAND = tk.guard(0.0)     # how it stands at t = 0 of its idle, with where its feet are


def keeper(length, fn):
    """fn(t) over its stance; "_step": {side: (fwd, up, pitch, lateral)} moves a foot off its place, in px."""
    def f(t):
        q = fn(t)
        step = q.pop("_step", {})
        legs = {k: tuple(a + b for a, b in zip(v, step.get(k, (0, 0, 0, 0)))) for k, v in STAND["_legs"].items()}
        p = merge({k: v for k, v in STAND.items() if k != "_legs"}, q)
        p["_legs"] = legs
        return p
    guard = load("threshold_keeper")["animations"]["animation.threshold_keeper.idle_guard"]
    return clipends.pin(tk.compose(length, f, loop=False, fps=30), guard, guard, .2)


def swing(p, x, z=0.0, lag=0.0):
    """The chain and its stone, x degrees forward and back and z to the side, the lower links more."""
    for n, k in (("chain_1", .5), ("chain_2", .8), ("chain_3", .5), ("keystone", .7)):
        rot(p, n, k * x, 0, k * z)


def door_try(t):
    """Is this one shut? It puts its left hand on the rock and then its weight, and leans until the stone of it creaks. Shut. It
    raps on it, twice, and holds its visor close, for an answer. There is a long wait. It straightens. Good."""
    p = {}
    on = env(t, .3, 1.0, 2.6, 3.0, .03)
    push = window(t, 1.1, 1.9, 2.2, 2.7)
    tr = push * wave(t, .16)
    kn = env(t, 2.8, 3.2, 3.75, 4.3, .02)
    hit = sum(math.exp(-((t - k) / .07) ** 2) for k in (3.42, 3.76))
    pull = window(t, 3.2, 3.34, 3.36, 3.42) + window(t, 3.52, 3.68, 3.7, 3.76)
    ear = env(t, 4.0, 4.6, 5.8, 6.4, .04)
    pos(p, "pelvis", 0, -1.4 * on - 1.6 * push - 1.0 * ear, -1.6 * on - 2.4 * push - 4.2 * kn - 4.6 * ear)
    rot(p, "waist", 5 * on + 6 * push + 8 * kn + 9 * ear, -4 * push, 0)
    rot(p, "chest", 4 * on + 5 * push + 7 * kn + 10 * ear + .7 * tr, 9 * on + 9 * kn - 12 * push - 16 * ear - 5 * pull, 0)
    rot(p, "head", -4 * on + 6 * push - 9 * kn - 9 * ear + 3 * hit, 32 * ear, 15 * ear + .8 * tr)
    rot(p, "visor_top", 12 * push - 13 * ear, 0, 0)
    rot(p, "visor_bottom", 7 * ear, 0, 0)
    rot(p, "upper_arm_left", -72 * on - 2 * push - 76 * kn + 11 * pull, 0, 7 * on)
    rot(p, "forearm_left", -34 * on + 8 * push - 26 * kn - 30 * pull + 8 * hit, 8 * on, 0)
    rot(p, "hand_left", -62 * on - 8 * push + 12 * kn, 0, 0)
    rot(p, "upper_arm_right", 9 * push, 0, 7 * push)
    swing(p, -9 * push + 13 * settle(t, 2.6, 1, .9, 1.1) + 5 * settle(t, 6.2, 1, .9, 1.4))
    k = window(t, .9, 1.2, 2.5, 2.9)
    p["_step"] = {"right": (-3.0 * k, 2.2 * (arc(t, .85, 1.2) + arc(t, 2.5, 2.9)), 0, 0)}
    return p


def stone_swing(t):
    """The stone on its chain has got to swinging, and a thing at a door hangs still. The left hand goes to stop it, as it is on its
    way out; goes again, as it is on its way back; waits, over the place; and has it. It holds it there until it has quite
    stopped, takes the hand away by a very little, and watches it."""
    p = {}
    A = 1.25
    amp = 34 * ss(.1, .9, t) * (1 - ss(3.35, 3.45, t))
    sw = amp * math.sin(2 * math.pi * (t - .1) / A)
    up = env(t, .5, 1.1, 5.6, 6.5, .03)
    g1, g2 = window(t, 1.15, 1.35, 1.4, 1.65), window(t, 2.0, 2.2, 2.25, 2.5)
    g3 = arrive(t, 3.15, 3.4, .06) * (1 - sst(4.7, 5.2, t))
    wait = window(t, 2.5, 2.7, 3.15, 3.35)
    eye = (sw / 34) if t < 3.4 else 0
    pos(p, "pelvis", -.8 * up, -1.8 * up, 0)
    rot(p, "waist", 7 * up, -6 * up, 0)
    rot(p, "chest", 9 * up, -19 * up - 4 * (g1 + g2 + g3), 5 * up)
    rot(p, "head", 15 * up - 4 * eye * up, -14 * up, -5 * up + 7 * wait)
    rot(p, "visor_top", -15 * up, 0, 0)
    rot(p, "visor_bottom", 8 * up, 0, 0)
    rot(p, "upper_arm_right", -26 * up, 0, -10 * up)
    rot(p, "forearm_right", -30 * up, -20 * up, 0)
    k = g1 + g2 + g3
    rot(p, "upper_arm_left", -44 * up - 13 * k + 6 * wait, 0, 15 * up + 12 * k)
    rot(p, "forearm_left", -46 * up + 18 * k - 12 * wait, 40 * up + 14 * k, 0)
    rot(p, "hand_left", -28 * up + 36 * k, 0, 0)
    plumb = 40 * up
    rot(p, "chain_1", plumb + .7 * sw, 0, .25 * sw)
    for n, w in (("chain_2", .35), ("chain_3", .3), ("keystone", .5)):
        lag = amp * math.sin(2 * math.pi * (t - .22) / A)
        rot(p, n, w * lag, 0, 0)
    jar = settle(t, 3.4, 1, 3, 6)
    rot(p, "keystone", 9 * jar + 4 * settle(t, 5.0, 1, .8, 1.3), 0, 6 * jar)
    return p


def sweep_sill(t):
    """There is grit on its sill. It looks at that. A foot comes up and draws it aside, across, heavily, once, and goes back for what
    it left; is set down; and stamps it flat. It looks along the clean stone."""
    p = {}
    look = env(t, .2, .8, 5.6, 6.5, .04)
    on = env(t, .8, 1.3, 4.3, 4.6, 0)
    x = -5 * sst(.8, 1.3, t) + 11 * sst(1.45, 2.1, t) - 10 * sst(2.3, 2.75, t) + 11 * sst(2.9, 3.5, t) - 7 * sst(3.7, 4.25, t)
    stamp = 4.55
    lift = 1.6 * arc(t, .75, 1.3) + 2.4 * arc(t, 2.15, 2.8) + 1.4 * arc(t, 3.6, 4.0) + 6.5 * window(t, 3.95, 4.3, 4.36, stamp)
    jar = settle(t, stamp, 1, 2.4, 4.5)
    scan = 22 * env(t, 4.9, 5.2, 5.4, 5.8, .1) - 26 * env(t, 5.4, 5.75, 5.95, 6.4, .1)
    pos(p, "pelvis", -2.6 * on, -1.5 * on - 1.6 * max(0, jar), 0)
    rot(p, "pelvis", 0, -.8 * x * on, 4 * on)
    rot(p, "waist", 7 * look, 0, -4 * on)
    rot(p, "chest", 9 * look + 3 * jar, .9 * x * on, -4 * on)
    rot(p, "head", 19 * look + 3 * jar, .9 * x * on + scan, 3 * on)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -9 * on + 4 * jar, 0, s * (13 * on))
        rot(p, "forearm_" + side, -10 * on, 0, 0)
    swing(p, 1.3 * x * on + 12 * settle(t, stamp, 1, 1.1, 1.5), -5 * on)
    p["_step"] = {"left": (9.0 * on, lift, -4 * window(t, 3.95, 4.3, 4.36, stamp), -x * on)}
    return p


def brink_plumb(t):
    """How deep is it off its step? It holds the stone out over the brink and lets the chain down, by hand's breadths, bent after it
    to look; lets it hang, till it hangs true; and hauls it in again, in three pulls."""
    p = {}
    out = env(t, .3, 1.3, 5.8, 6.8, .03)
    pay = .33 * ss(1.4, 1.65, t) + .33 * ss(1.95, 2.2, t) + .34 * ss(2.5, 2.8, t) - .3 * ss(4.5, 4.75, t) - .35 * ss(5.0, 5.25, t) - .35 * ss(5.5, 5.75, t)
    haul = sum(math.exp(-((t - k) / .14) ** 2) for k in (4.62, 5.12, 5.62))
    jar = sum(settle(t, k, 1, 3, 7) for k in (1.65, 2.2, 2.8))
    look = env(t, 1.0, 1.7, 4.4, 5.6, .04)
    pos(p, "pelvis", 0, -2.2 * out - .8 * jar + .8 * haul, .8 * out)
    rot(p, "waist", 11 * look, 5 * out, 0)
    rot(p, "chest", 13 * look - 7 * haul, 12 * out + 6 * haul, 0)
    rot(p, "head", 23 * look, 7 * look, -7 * window(t, 3.0, 3.4, 4.1, 4.4))
    rot(p, "visor_top", -18 * look, 0, 0)
    rot(p, "visor_bottom", 10 * look, 0, 0)
    arm = -78 * out - 9 * haul
    rot(p, "upper_arm_right", arm, 0, -4 * out)
    rot(p, "forearm_right", 4 * out - 13 * haul, 0, 0)
    rot(p, "hand_right", 6 * out, 0, 0)
    lean = 24 * look - 7 * haul
    rot(p, "chain_1", -arm - 10 * out - lean + 13 * haul + 13 * settle(t, 1.35, 1, .8, .9), 0, 5 * settle(t, 1.3, 1, .7, .7))
    for n, y in (("chain_1", 1.6), ("chain_2", 3.4), ("chain_3", 3.4), ("keystone", 4.2)):
        pos(p, n, 0, -y * pay, 0)
    rot(p, "keystone", 9 * settle(t, 1.5, 1, .8, .9) + 6 * jar, 25 * math.sin(1.1 * t) * out, 0)
    rot(p, "upper_arm_left", 11 * out, 0, -15 * out)
    rot(p, "forearm_left", -20 * out, 0, 0)
    return p


def crew_squabble(t):
    """The four inside do not agree. The body means to turn left; the head has seen something on the right; an arm goes up that
    nobody asked for. All of it stops. The visor rattles. Then each thing is put back, one after another, by somebody being
    very careful."""
    p = {}
    body = sum(k * snap(t, a, .12, .3) for a, k in ((.4, .4), (.95, .35), (1.55, .25))) * (1 - sst(4.1, 4.6, t))
    head = sum(k * snap(t, a, .09, .3) for a, k in ((.65, .5), (1.2, .5))) * (1 - sst(4.9, 5.3, t))
    arm = arrive(t, 1.35, 1.85, .12) * (1 - sst(3.5, 3.95, t))
    leg = env(t, 1.75, 2.0, 2.5, 2.65, 0) + env(t, 2.75, 2.9, 4.4, 4.7, 0)
    rat = window(t, 2.75, 2.85, 3.15, 3.3)
    jolt = settle(t, 2.65, 1, 3.4, 6) + .5 * settle(t, 3.95, 1, 3.4, 7) + .5 * settle(t, 4.6, 1, 3.4, 7) + .5 * settle(t, 5.3, 1, 3.4, 7)
    pos(p, "pelvis", 1.2 * body, -1.2 * body - 1.3 * max(0, jolt), 0)
    rot(p, "waist", 0, -15 * body, 3 * jolt)
    rot(p, "chest", -4 * arm + 2 * jolt, -17 * body, 3 * arm)
    rot(p, "head", 4 * jolt + 1.6 * rat * wave(t, .09), 32 * body + 38 * head, 5 * head)
    rot(p, "visor_top", -9 * head + 9 * rat * wave(t, .1), 0, 0)
    rot(p, "visor_bottom", 5 * head - 6 * rat * wave(t, .1, 1), 0, 0)
    rot(p, "upper_arm_left", -92 * arm, 0, -22 * arm)
    rot(p, "forearm_left", -34 * arm + 5 * jolt, 0, 0)
    rot(p, "hand_left", -30 * arm + 34 * window(t, 2.0, 2.2, 2.3, 2.5), 0, 0)
    rot(p, "upper_arm_right", 12 * body, 0, 5 * body)
    swing(p, 12 * settle(t, .5, 1, 1, 1) + 10 * settle(t, 2.7, 1, 1, 1.4), 8 * settle(t, 1.0, 1, .9, 1))
    p["_step"] = {"left": (3.5 * leg, 2.6 * (arc(t, 1.75, 2.0) + arc(t, 2.5, 2.65) + arc(t, 2.75, 2.92) + arc(t, 4.4, 4.7)), 0, 1.5 * leg)}
    return p


def kin_visor(t):
    """A small bare one is out there in the open, at its feet. It comes down by hitches to look, opens its visor on it, and
    raps the back of its fingers on its own breast, softly, twice: in here. It holds still, open, in case."""
    p = {}
    d = (.4 * sst(.2, .55, t) + .3 * sst(.7, 1.0, t) + .3 * sst(1.1, 1.4, t)) * (1 - sst(5.2, 6.2, t))
    v = arrive(t, 1.5, 1.85, .12) * (1 - ss(5.0, 5.1, t))
    a = env(t, 2.1, 2.7, 3.7, 4.3, .04)
    hit = sum(math.exp(-((t - k) / .07) ** 2) for k in (3.0, 3.4))
    jar = settle(t, 5.1, 1, 4, 7) + .5 * (settle(t, .55, 1, 4, 7) + settle(t, 1.0, 1, 4, 7) + settle(t, 1.4, 1, 4, 7))
    tilt = env(t, 3.8, 4.1, 4.7, 5.0, .08)
    pos(p, "pelvis", 0, -5.0 * d - .5 * jar, 2.4 * d)
    rot(p, "waist", 17 * d + jar, 0, 0)
    rot(p, "chest", 19 * d + 1.4 * jar, 0, 0)
    rot(p, "head", 5 * d + 2.5 * jar, 0, 15 * tilt)
    pos(p, "head", 0, 0, -1.6 * v)
    rot(p, "visor_top", -40 * v, 0, 0)
    rot(p, "visor_bottom", 28 * v, 0, 0)
    rot(p, "upper_arm_left", -26 * d - 26 * a, 0, -9 * d + 18 * a)
    rot(p, "forearm_left", -12 * d - 78 * a - 13 * hit, 60 * a, 0)
    rot(p, "hand_left", -8 * a, 0, 0)
    rot(p, "upper_arm_right", -28 * d, 0, 8 * d)
    swing(p, 9 * d + 5 * jar)
    return p


def idle_visor(t):
    """Half its visor drops shut by itself. It stands there. The hand comes up and pushes it open; it falls shut. The hand comes up
    again and gives it a rap at the hinge; it stays."""
    p = {}
    f = .55 * (ss(.6, .72, t) * (1 - ss(2.35, 2.7, t)) + ss(3.25, 3.37, t) * (1 - ss(4.75, 4.83, t)))
    a = env(t, 1.5, 2.3, 2.85, 3.5, .03)
    b = env(t, 3.9, 4.5, 4.85, 5.9, .02)
    k = window(t, 4.55, 4.68, 4.7, 4.76)
    jar = settle(t, .72, 1, 4, 7) + settle(t, 3.37, 1, 4, 7) + settle(t, 4.76, 1.4, 4, 6)
    pos(p, "pelvis", 0, -.8 * (a + b), 0)
    rot(p, "waist", -2 * a, 0, 0)
    rot(p, "chest", 3 * (a + b), 11 * (a + b), 0)
    rot(p, "head", 5 * (a + b) + 2.5 * jar, 9 * (a + b), -7 * window(t, 3.4, 3.7, 4.0, 4.4))
    rot(p, "visor_top", 42 * f - 12 * a * sst(2.3, 2.7, t) + 4 * jar, 0, 0)
    rot(p, "upper_arm_left", -64 * a - 72 * b + 9 * k, 0, 13 * (a + b))
    rot(p, "forearm_left", -92 * a - 88 * b - 26 * k, 40 * (a + b), 0)
    rot(p, "hand_left", 16 * a - 20 * a * sst(2.3, 2.7, t), 0, 0)
    swing(p, 5 * settle(t, 1.7, 1, .8, .9) + 6 * settle(t, 4.8, 1, .9, 1))
    return p


def idle_crew(t):
    """They change places in there. The left arm goes dead, then the head, then the right arm; something heavy moves over from
    one side to the other; and the head is lifted, looks about, and the arms are tried, one and then the other."""
    p = {}
    l = sst(.5, .9, t) * (1 - sst(5.2, 5.5, t))
    h = sst(1.0, 1.5, t) * (1 - sst(4.1, 4.5, t))
    r = sst(1.5, 1.9, t) * (1 - sst(5.7, 6.0, t))
    x = sst(2.0, 2.6, t) - 2 * sst(2.9, 3.5, t) + sst(3.7, 4.2, t)
    bump = settle(t, 2.6, 1, 2.6, 5) + settle(t, 3.5, 1, 2.6, 5) + settle(t, 4.5, .7, 3, 6)
    look = 24 * env(t, 4.5, 4.75, 5.0, 5.3, .1) - 24 * env(t, 5.1, 5.4, 5.7, 6.2, .1)
    tl, tr = arc(t, 5.3, 6.1), arc(t, 5.95, 6.9)
    pos(p, "pelvis", -1.5 * x, -1.1 * abs(x) - .8 * abs(bump), 0)
    rot(p, "waist", 4 * h, 0, 4 * x)
    rot(p, "chest", 7 * h, 0, 5 * x + 2 * bump)
    rot(p, "head", 22 * h + 3 * bump, look, 9 * h - 4 * x)
    rot(p, "visor_top", 10 * h - 8 * tl, 0, 0)
    rot(p, "upper_arm_left", 7 * l - 34 * tl, 0, -7 * x - 9 * tl)
    rot(p, "forearm_left", 11 * l - 44 * tl, 0, 0)
    rot(p, "hand_left", 14 * l - 14 * tl, 0, 0)
    rot(p, "upper_arm_right", 7 * r - 24 * tr, 0, -7 * x + 7 * tr)
    rot(p, "forearm_right", 9 * r - 30 * tr, 0, 0)
    swing(p, 9 * tr + 5 * settle(t, 6.8, 1, .9, 1.2), 9 * settle(t, 2.6, 1, .8, .9))
    return p


def threshold_keeper():
    c = {n: keeper(L, fn) for n, L, fn in (("door_try", 7.0, door_try), ("stone_swing", 6.8, stone_swing), ("sweep_sill", 6.8, sweep_sill), ("brink_plumb", 7.2, brink_plumb),
                                           ("crew_squabble", 6.0, crew_squabble), ("kin_visor", 6.6, kin_visor), ("idle_visor", 8.0, idle_visor), ("idle_crew", 8.0, idle_crew))}
    for n in ("idle_visor", "idle_crew"):
        c[n]["loop"] = True
    write("threshold_keeper", c)


# ---------------------------------------------------------------- the Onlooker
LID, FAN = fa.LID, fa.FAN


def lids(p, k, up=0.0):
    """k 0..1 of the way shut (less than 0: wider), `up` degrees of both lids with the look."""
    rot(p, "lid_top", LID[0] * k + up, 0, 0)
    rot(p, "lid_bottom", -LID[1] * k + up, 0, 0)


def gaze(p, x, y, k=1.0):
    """The eyeball x up and down, y sideways, in degrees, the lids along with it."""
    rot(p, "eye", x, y, 0)
    rot(p, "lid_top", .35 * x * k, 0, 0)
    rot(p, "lid_bottom", .35 * x * k, 0, 0)


def stream(p, t, f, k=1.0):
    """The threads trail a move f(t) -> (x, y) of the eye, joint by joint later."""
    threads(p, lambda i, j: tuple(k * (.55 + .2 * j) * (a - b) for a, b in zip(f(t - .16 - .1 * j - .05 * i), f(t))))


def round_rim(p, i, k, up=0.0):
    """Brings thread i (1 or 2) round the side of the eyeball, k 0..1 of the way to where it can reach before the pupil."""
    s = FAN[i][1]
    pos(p, "trail_%d_1" % (i + 1), s * 12.6 * math.sin(k * math.pi / 2), up * k, -17 * (1 - math.cos(k * math.pi / 2)))


def study_small(t):
    """Something small. It lets itself down to that, near, and nearer, and goes over it: this end, that end, and the middle; the
    pupil draws to a point at each and opens again. It tips over on one side to see how the thing goes underneath."""
    p = {}
    dn = env(t, .3, 1.5, 5.0, 6.2, .04)
    near = env(t, 1.6, 2.3, 4.7, 5.6, .04)
    look = lambda u: (6 * window(u, 1.7, 1.95, 4.6, 5.2), 20 * snap(u, 1.8, .1, .1) - 40 * snap(u, 2.55, .12, .1) + 22 * snap(u, 3.3, .1, .1) - 2 * sst(4.4, 4.9, u))
    pin = window(t, 1.95, 2.1, 2.3, 2.6) + window(t, 2.7, 2.85, 3.05, 3.3) + .7 * window(t, 3.45, 3.6, 4.2, 4.7)
    tip_ = env(t, 3.6, 4.2, 4.7, 5.5, .06)
    x, y = look(t)
    pos(p, "root", .06 * y, -4.0 * dn - 1.2 * near, -2.0 * dn - 4.2 * near)
    rot(p, "body", 13 * dn, 0, 5 * dn + 34 * tip_)
    gaze(p, x, y)
    lids(p, -.12 * dn + .28 * pin)
    scl(p, "pupil", 1 + .45 * near - .75 * pin, 1 + .45 * near - .75 * pin, 1)
    rot(p, "iris", 0, 0, 60 * sst(2.0, 4.2, t) - 60 * sst(4.8, 6.0, t))
    stream(p, t, look)
    threads(p, lambda i, j: ((14 if j == 0 else 6) * FAN[i][0] * env(t, .5 + .1 * j, 1.5, 4.9, 6.1) - 9 * dn * (j > 0), 9 * FAN[i][1] * near * (j < 2)))
    return p


def study_round(t):
    """What is this, all the way round? (It flies the circle itself: this leans it into that, the pupil busy on the thing.)"""
    p = {}
    on = env(t, .4, 1.4, 6.0, 7.2, .04)
    look = lambda u: (14 * snap(u, 1.4, .1, .1) - 26 * snap(u, 2.6, .12, .1) + 20 * snap(u, 4.0, .1, .1) - 8 * sst(5.6, 6.2, u), 11 * snap(u, 2.0, .1, .1) - 20 * snap(u, 3.3, .1, .1) + 9 * snap(u, 4.8, .1, .1))
    x, y = look(t)
    stop = window(t, 3.3, 3.6, 3.9, 4.4)
    pos(p, "root", 0, 1.2 * on * math.sin(1.7 * t), -1.8 * on)
    rot(p, "body", 5 * on, 0, 15 * on - 9 * stop)
    gaze(p, x, y)
    lids(p, .1 * on + .2 * stop)
    scl(p, "pupil", 1 + .2 * on - .45 * stop, 1 + .2 * on - .45 * stop, 1)
    rot(p, "iris", 0, 0, -50 * sst(1.2, 5.4, t) + 50 * sst(5.9, 7.1, t))
    stream(p, t, look)
    threads(p, lambda i, j: (0, (10 + 4 * j) * env(t, .6 + .14 * j, 1.7 + .14 * j, 5.9, 7.2)))
    return p


def thread_chase(t):
    """There is something behind it. It is always behind it: the eye slides right round to one side after its own threads, and they
    go the other way. Round to the other: gone. It holds perfectly still. A thread comes round by itself, past the rim, in
    front; and it looks at that until it goes in again."""
    p = {}
    a, b = env(t, .4, .95, 1.6, 2.0, .06), env(t, 1.75, 2.3, 2.8, 3.3, .06)
    y = lambda u: 58 * env(u, .4, .95, 1.6, 2.0, .06) - 62 * env(u, 1.75, 2.3, 2.8, 3.3, .06)
    still = window(t, 3.2, 3.5, 5.0, 5.6)
    come = env(t, 3.8, 4.7, 5.2, 6.0, .05)
    see = snap(t, 4.55, .1, .15) * (1 - sst(5.5, 6.1, t))
    pos(p, "root", 1.6 * (b - a), 1.0 * (a + b), .8 * still)
    rot(p, "body", 0, .75 * y(t), -.2 * y(t))
    gaze(p, -4 * (a + b) - 8 * see, .5 * y(t) + 15 * see)
    lids(p, .16 * (a + b) - .16 * still + .1 * see)
    scl(p, "pupil", 1 - .2 * (a + b) - .3 * see + .25 * still, 1 - .2 * (a + b) - .3 * see + .25 * still, 1)
    stream(p, t, lambda u: (0, 1.2 * y(u)), 1.1)

    def f(i, j):
        if i != 2:
            return 3 * still * wave(t, 1.6, i + j), 0
        return (6, -8, 0, -6)[j] * come, (104, 40, 42, 36 + 22 * wave(t, .8))[j] * come
    threads(p, f)
    round_rim(p, 2, come)
    return p


def grit_rub(t):
    """Grit. The lids squeeze on it, let go, squeeze again; it rolls itself about the eyeball, one way, the other; a thread comes
    round and wipes across, from the corner; and it opens wide to try. That is better."""
    p = {}
    sq = .8 * window(t, .4, .55, .75, 1.0) + .9 * window(t, 1.15, 1.3, 1.55, 1.8) + .62 * window(t, 2.2, 2.45, 3.6, 3.9)
    fl = window(t, .4, .6, 1.6, 2.4)
    roll = 26 * sst(1.7, 2.2, t) - 46 * sst(2.3, 2.9, t) + 20 * sst(3.4, 4.2, t)
    w = env(t, 2.5, 3.1, 3.7, 4.4, .04)
    wipe = sst(3.05, 3.65, t)
    try_ = env(t, 4.0, 4.3, 4.9, 5.7, .1)
    look = lambda u: (9 * window(u, 1.0, 1.2, 1.4, 1.8) - 13 * snap(u, 4.4, .1, .1) * (1 - sst(4.9, 5.4, u)), -11 * window(u, .5, .7, 1.0, 1.4) + 14 * snap(u, 4.65, .1, .1) * (1 - sst(5.0, 5.5, u)))
    pos(p, "root", .5 * fl * wave(t, .16), -1.8 * sq, 1.8 * fl)
    rot(p, "body", 7 * sq - 7 * try_, 0, roll)
    gaze(p, *look(t))
    lids(p, sq - .22 * try_)
    scl(p, "pupil", 1 - .35 * sq + .4 * try_, 1 - .35 * sq + .4 * try_, 1)

    def f(i, j):
        if i == 1:
            return (6, 0, 4, 10)[j] * w - 14 * wipe * w * (j == 0), -(100, 40 + 14 * wipe, 34 + 10 * wipe, 20)[j] * w
        return -7 * sq * (j + 1) * .6, 5 * FAN[i][1] * sq
    threads(p, f)
    round_rim(p, 1, w, 3 - 5 * wipe)
    return p


def mirror_eye(t):
    """Down there is another. It goes down to it, slowly, and the other comes up; it stops; that one stops. It looks left, quickly,
    and it is no good, that one is as quick. It brings its lids nearly shut, to seem not to be looking."""
    p = {}
    dn = env(t, .3, 1.7, 5.3, 6.5, .03)
    halt = settle(t, 1.75, 1, 1.4, 3)
    look = lambda u: (0, 30 * snap(u, 2.4, .07, .12) - 30 * snap(u, 2.75, .07, .12) - 30 * snap(u, 3.15, .07, .12) + 30 * snap(u, 3.5, .07, .12))
    slit = env(t, 3.8, 4.2, 4.9, 5.0, .04)
    wide = window(t, 4.95, 5.05, 5.4, 6.0)
    pos(p, "root", 0, -4.6 * dn + 1.2 * halt + 2.4 * wide, -1.5 * dn)
    rot(p, "body", 26 * dn, 0, 9 * slit)
    gaze(p, 15 * dn, look(t)[1], .4)
    lids(p, .74 * slit - .2 * wide - .07 * dn)
    scl(p, "pupil", 1 + .35 * dn - .3 * slit + .45 * wide, 1 + .35 * dn - .3 * slit + .45 * wide, 1)
    stream(p, t, look)
    threads(p, lambda i, j: (-(12 if j == 0 else 8) * env(t, .5 + .12 * j, 1.9 + .12 * j, 5.2, 6.4) + 7 * wide * j, 7 * FAN[i][1] * dn))
    return p


def look_over(t):
    """What have you there? It goes over that, end to end, close; up, to your face; down, to your boots; and back to the thing in your
    hand. The pupil opens on it. It would know it again."""
    p = {}
    on = env(t, .3, 1.0, 4.0, 4.9, .05)
    look = lambda u: (13 * snap(u, .5, .1, .1) - 27 * snap(u, 1.7, .1, .1) + 38 * snap(u, 2.3, .13, .1) - 13 * snap(u, 3.0, .1, .1) - 11 * sst(4.0, 4.6, u),
                      -14 * snap(u, .5, .1, .1) + 26 * sst(.85, 1.45, u) - 12 * snap(u, 1.7, .1, .1) - 11 * snap(u, 3.0, .1, .1) + 11 * sst(4.0, 4.6, u))
    x, y = look(t)
    know = env(t, 3.1, 3.5, 3.9, 4.5, .08)
    pos(p, "root", 0, -1.2 * on, -3.4 * on - 2.4 * know)
    rot(p, "body", .3 * x, .2 * y, -13 * window(t, .7, 1.0, 1.4, 1.7) + 9 * know)
    gaze(p, .8 * x, y)
    lids(p, .13 * on - .2 * know)
    scl(p, "pupil", 1 - .3 * on + .95 * know, 1 - .3 * on + .95 * know, 1)
    rot(p, "iris", 0, 0, 34 * sst(.7, 3.4, t) - 34 * sst(3.9, 4.8, t))
    stream(p, t, look)
    return p


def eye_follow(t):
    """A hand, held before it. The pupil goes to that and opens; it goes where the hand goes, to the one side, to the other, a
    little behind; and lowers its lids to it, slowly: yes."""
    p = {}
    on = env(t, .7, 1.4, 4.4, 5.3, .05)
    look = lambda u: (0, -30 * sst(1.85, 2.6, u) + 56 * sst(2.85, 3.7, u) - 26 * sst(4.0, 4.6, u))
    y = look(t)[1]
    bow = env(t, 4.5, 5.0, 5.4, 6.1, .04)
    pos(p, "root", -.05 * y, -1.0 * on - 2.4 * bow, -2.2 * on)
    rot(p, "body", 4 * on + 12 * bow, .35 * y, .16 * y)
    gaze(p, 0, .7 * y)
    lids(p, -.12 * on + .75 * bow)
    scl(p, "pupil", 1 + .6 * on - .2 * bow, 1 + .6 * on - .2 * bow, 1)
    stream(p, t, look)
    return p


def _match(t, lag, s):
    p = {}
    u = t - lag
    wide = env(u, .4, 1.0, 1.5, 1.9, .1)
    nar = env(u, 1.7, 2.1, 2.5, 2.9, .08)
    roll = env(u, 2.8, 3.6, 4.0, 4.9, .05)
    near = env(t, .5, 1.6, 4.4, 5.6, .03)
    pos(p, "root", 0, .8 * wide - 1.0 * nar, -2.6 * near)
    rot(p, "body", -5 * wide + 6 * nar, 0, s * 46 * roll)
    lids(p, -.24 * wide + .5 * nar)
    k = .95 * wide - .5 * nar + .25 * roll
    scl(p, "pupil", 1 + k, 1 + k, 1)
    rot(p, "iris", 0, 0, s * 40 * roll)
    threads(p, lambda i, j: ((12 if j == 0 else 5) * FAN[i][0] * (wide - .6 * nar), (12 if j == 0 else 5) * FAN[i][1] * (wide - .6 * nar)
                             + s * (4 + 5 * j) * (env(u - .15 * j, 2.8, 3.6, 4.0, 4.9) - roll)))
    return p


def match_lead(t):
    """Two of them, eye to eye. Its pupil opens, all it can; closes, all it can; it rolls over a little on one side."""
    return _match(t, 0, 1)


def match_answer(t):
    """And the other's does. And the other's. And it rolls the same way, as a mirror wouldn't."""
    return _match(t, .55, -1)


def idle_lull(t, e):
    """It is half shut, now and then; not asleep: it sinks a little, the lids come down by thirds, the threads hang; one of them
    twitches, and it is wide open, looking there."""
    p = {}
    s = (.33 * sst(.5, 1.2, t) + .33 * sst(1.7, 2.4, t) + .34 * sst(2.9, 3.7, t)) * (1 - ss(4.75, 4.85, t))
    tw = window(t, 4.4, 4.48, 4.52, 4.7)
    wide = window(t, 4.75, 4.88, 5.4, 6.4)
    look = lambda u: (0, 38 * snap(u, 4.85, .09, .14) * (1 - sst(5.8, 6.6, u)))
    pos(p, "root", 0, -3.4 * s + 1.6 * wide, 0)
    rot(p, "body", 9 * s, .25 * look(t)[1], 6 * s)
    gaze(p, 7 * s, look(t)[1])
    lids(p, .66 * s - .2 * wide)
    scl(p, "pupil", 1 + .3 * s - .45 * wide, 1 + .3 * s - .45 * wide, 1)
    stream(p, t, look)
    threads(p, lambda i, j: (-(9 + 3 * j) * s, 20 * tw * (i == 2) * (1 if j % 2 else -1)))
    return p


def idle_comb(t, e):
    """It draws its threads in, close behind it, lets them out one at a time, and shakes the last knot out of them."""
    p = {}
    in_ = lambda i: env(t, .6 + .12 * i, 1.7 + .1 * i, 2.6 + .75 * i, 3.5 + .75 * i, .12)
    shk = window(t, 5.5, 5.7, 6.0, 6.6)
    tot = (in_(0) + in_(1) + in_(2)) / 3
    pos(p, "root", 0, .8 * tot, -1.0 * tot)
    rot(p, "body", 3 * tot, 0, 7 * shk * wave(t, .36))
    lids(p, .16 * tot - .08 * shk)
    gaze(p, -5 * tot, 9 * (in_(1) - in_(2)))
    threads(p, lambda i, j: ((22, -48, 52, -40)[j] * in_(i) * (1 if i == 0 else -.8), 9 * shk * wave(t - .06 * j, .36) * (j + 1) * .6))
    return p


def looks(t, at):
    """The eye from one thing to the next: at = (when, x, y) ..., each a snap and a small shake as it settles."""
    x = y = 0.0
    for (t0, x1, y1), (_, x0, y0) in zip(at, ((0, 0, 0),) + tuple(at)):
        k = snap(t, t0, .07, .13)
        x, y = x + (x1 - x0) * k, y + (y1 - y0) * k
    return x, y


HANG = ((1.3, -3, 9), (3.05, 3, -5), (3.45, 4, -9), (6.15, 0, 0))
HEED = ((.9, 1.2, 2.6), (1.3, -.6, -1.8), (3.5, 1.8, 1.0), (4.05, 0, -2.4), (6.7, -1.2, 1.4), (7.0, 0, 0))


def hang(t):
    """Its main idle: over the old bob, a look here and there, never on the beat; it lets itself down a little and comes up again,
    and one thread curls in by itself."""
    p = {}
    low, curl = window(t, 2.6, 4.4, 5.2, 7.3), window(t, 4.5, 5.3, 5.7, 7.4)
    at = lambda u: looks(u, HANG)
    near = sum(window(t, t0, t0 + .12, t0 + .2, t0 + .9) for t0, _, _ in HANG)
    pos(p, "root", 0, -1.7 * low, 0)
    rot(p, "body", .3 * at(t - .3)[0] + 3 * low, .3 * at(t - .3)[1], -3 * low)
    gaze(p, *at(t))
    lids(p, .13 * low - .05 * near)
    scl(p, "pupil", 1 - .12 * near + .1 * low, 1 - .12 * near + .1 * low, 1)
    threads(p, lambda i, j: (-(3 + 2 * j) * low + (8 + 9 * j) * curl * (i == 1), 6 * j * curl * (i == 1)))
    return p


def heed(t):
    """Watching somebody: the eye goes from their hands to their face and back; it narrows, thinks about it, and tilts itself."""
    p = {}
    slit, tilt = window(t, 2.1, 2.7, 3.2, 3.6), window(t, 4.7, 5.6, 7.0, 8.4)
    pos(p, "root", 0, .5 * tilt, -.7 * slit)
    rot(p, "body", 0, 0, 7 * tilt)
    gaze(p, *looks(t, HEED))
    lids(p, .16 * slit - .06 * tilt)
    scl(p, "pupil", 1 - .12 * slit + .16 * window(t, 4.1, 4.9, 5.3, 6.7), 1 - .12 * slit + .16 * window(t, 4.1, 4.9, 5.3, 6.7), 1)
    threads(p, lambda i, j: (0, 3 * (j + 1) * window(t, 4.9 + .1 * j, 5.8 + .1 * j, 7.0, 8.7)))
    return p


def main_eye(m, name, L, parts, fn):
    """A main clip of its own length: the slow waves of `parts` (onlooker_anims), and fn over them."""
    return over_main(m, "onlooker", name, L, lambda t, e: fn(t), 30, Base(oa.clip(L, parts)))


def onlooker():
    m = Moments("onlooker", "idle")
    c = {n: m.once(L, fn) for n, L, fn in (("study_small", 6.4, study_small), ("study_round", 7.4, study_round), ("thread_chase", 6.4, thread_chase), ("grit_rub", 5.9, grit_rub),
                                           ("mirror_eye", 6.7, mirror_eye), ("look_over", 5.0, look_over), ("eye_follow", 6.3, eye_follow), ("match_lead", 5.8, match_lead),
                                           ("match_answer", 6.2, match_answer))}
    c["idle"] = main_eye(m, "idle", 8.0, oa.idle_parts(8.0, 2), hang)
    W = 9.0
    c["watch"] = main_eye(m, "watch", W, {"root": {"position": lambda t: [0, .3 * oa.s(3, t, W), 0]},
                                          "pupil": {"scale": lambda t: [.8 + .04 * oa.s(5, t, W), .8 + .04 * oa.s(5, t, W), 1]},
                                          "lid_top": {"rotation": lambda t: [6 + oa.s(2, t, W), 0, 0]}, "lid_bottom": {"rotation": lambda t: [-4 - oa.s(2, t, W), 0, 0]},
                                          **oa.trails(W, 3, .6)}, heed)
    old = Base(oa.idle())
    for n, fn in (("idle_lull", idle_lull), ("idle_comb", idle_comb)):
        c[n] = clipends.pin(over_main(m, "onlooker", "idle", 8.0, fn, base=old), c["idle"], c["idle"], .4)
    write("onlooker", c)


ALL = {f.__name__: f for f in (the_first, hollow, peeled, threshold_keeper, onlooker)}

if __name__ == "__main__":
    for n in sys.argv[1:] or ALL:
        ALL[n]()
