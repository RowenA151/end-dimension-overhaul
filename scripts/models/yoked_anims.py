#!/usr/bin/env python3
"""The Yoked's clips, on yoked.py's rig.

Personality: patience, and a great deal of weight. Every step is set down whole and the load answers it a moment later.
Held, its head hangs under the yoke and it sways from foot to foot as beasts do that have stood for years. Free, the head
comes up level with its shoulders, and it goes where its friend goes at a rolling trot that nothing would stop.

Base: idle, idle_hitch (it heaves the load up its back), idle_nod (it falls asleep on its feet, and catches itself), walk,
free_idle, free_scent (nose up into the wind, a long look round), free_walk, trot, kneel (down on its elbows, both baskets
on the ground), hunker (it draws itself in under its load), death. Actions: freed, stow, tip, hurt; struck in its irons:
swing_windup, swing, swing_miss (its load swung at you), stamp_windup, stamp, stamp_miss (both forefeet).
Usage: python3 scripts/models/yoked_anims.py [clip ...]   (after yoked.py; no clip named: all of them)
"""
import json
import math
import os
import sys

from animlib import ROOT, hand_over, write
from posekit import TAU, arrive, check_loop, clip, foot_path, leg_ik, loop_noise, merge, pos, rot, scl, settle, sst, window

M = "yoked"
SIDES = (("left", 1), ("right", -1))
HIP, H1, H2 = 16.6, 8.6, 8.0            # hind hip and leg, above the ankle
SHOULDER, F1, F2 = 21.6, 11.2, 10.4     # the same in front
REST = {"left": (0.6, 0.0), "right": (-0.9, 0.0)}
FORE = {"left": (-0.6, 0.0), "right": (1.2, 0.0)}


def get(p, bone, i=0):
    return p.get(bone, {}).get("rotation", [0, 0, 0])[i]


def turn(a, f, y):
    """A point `f` ahead of a joint and `y` over it, once the joint has pitched `a` degrees nose-down."""
    a = math.radians(a)
    return f * math.cos(a) + y * math.sin(a), y * math.cos(a) - f * math.sin(a)


def legs(p, drop, hind=None, fore=None, sway=0.0):
    """Body `drop` lower and `sway` to its left; its four feet stay where they are asked to, whatever the spine does."""
    pos(p, "pelvis", sway, -drop, 0)
    pitch, both = get(p, "pelvis"), get(p, "pelvis") + get(p, "chest")
    hf, hy = turn(pitch, 0, -1.4)
    cf, cy = turn(pitch, 5, 1)
    sf, sy = turn(both, 15.4, 3)
    for s, _ in SIDES:
        f, up = (hind or REST)[s]
        h = HIP - drop + hy + 1.4
        th, sh = leg_ik(f - hf, up, h, H1, H2)
        lean = math.degrees(math.atan2(sway, 20))
        rot(p, "thigh_" + s, th - pitch, 0, lean)
        rot(p, "shin_" + s, sh)
        rot(p, "foot_" + s, -(th + sh), 0, -lean)
        f, up = (fore or FORE)[s]
        h = SHOULDER - drop + (cy - 1) + (sy - 3)
        th, sh = leg_ik(-(f - (cf + sf - 20.4)), up, h, F1, F2)          # its elbows bend back
        rot(p, "upper_arm_" + s, -th - both, 0, lean)
        rot(p, "forearm_" + s, -sh)
        rot(p, "hand_" + s, th + sh, 0, -lean)
    return p


def baskets(p, t=0.0, L=1.0, n=1, big=0.0, side=0.0, late=0.8):
    """They hang plumb whatever the shoulders do, and swing: `big` degrees fore and aft n times in L, `side` outward."""
    pitch = get(p, "pelvis") + get(p, "chest") + get(p, "yoke")
    roll = get(p, "pelvis", 2) + get(p, "chest", 2) + get(p, "yoke", 2)
    for s, sg in SIDES:
        rot(p, "basket_" + s, -pitch + big * math.sin(TAU * n * t / L - late - (0.5 if sg < 0 else 0)), 0,
            -roll + side * math.sin(TAU * t / L - late))
    rot(p, "leash_1", -(pitch + get(p, "neck") + get(p, "head")) + 0.6 * big * math.sin(TAU * n * t / L - late))
    rot(p, "leash_2", 0.5 * big * math.sin(TAU * n * t / L - late - 0.6))
    return p


def blink(p, t, at, hold=0.03):
    k = window(t, at, at + 0.1, at + 0.1 + hold, at + 0.3 + hold)
    return shut(p, k)


def shut(p, k):
    for s, _ in SIDES:
        pos(p, "lid_" + s, 0, -0.9 * k, 0)
        scl(p, "lid_" + s, 1, 1 + 0.9 * k, 1)
    return p


def head_up(p, k):
    """k 1: held, head hung under the yoke. k 0: free."""
    rot(p, "neck", 26 * k - 6)
    rot(p, "head", -6 * k + 2)
    return p


def standing(t, L, k, still=False):
    p = head_up({}, k)
    b = 0.0 if still else math.sin(TAU * 2 * t / L)
    side = 0.0 if still else math.sin(TAU * t / L)
    rot(p, "pelvis", 0.5 * b, 0, 1.0 * side)
    rot(p, "chest", 1.5 * k + 1.1 * b, 0, -2.2 * side)
    scl(p, "chest", 1 + 0.008 * b, 1 + 0.012 * b, 1)
    rot(p, "yoke", 0, 0, 1.4 * side)
    legs(p, 1.1 + 0.25 * b, None, None, 0.9 * side)
    late = 0.0 if still else math.sin(TAU * 2 * t / L - 0.9)
    rot(p, "neck", 1.6 * late, 0, 0)
    if not still:
        rot(p, "head", 1.2 * late, (5 - 2 * k) * math.sin(TAU * t / L + 1.2), 3 * math.sin(TAU * t / L + 0.3))
    pos(p, "load", 0, 0.12 * late, 0)
    return p


def idle(t, L=8.0, k=1.0):
    p = standing(t, L, k)
    blink(p, t, 0.33 * L, 0.15 if k else 0.03)
    return baskets(p, t, L, 2, 2.2, 1.4)


def idle_hitch(t):
    """The load has slid. It sinks on its elbows, heaves its shoulders up under it, and gets it settled with a shake."""
    p = standing(0, 8.0, 1.0)
    for b in list(p):
        if b.startswith(("thigh", "shin", "foot", "upper", "forearm", "hand", "pelvis")):
            p.pop(b)
    d = window(t, 0.2, 1.0, 1.25, 1.5)
    up = window(t, 1.3, 1.6, 1.75, 2.5)
    sh = math.sin(TAU * 3.2 * (t - 2.2)) * window(t, 2.1, 2.3, 2.9, 3.4)
    rot(p, "pelvis", 3 * d - 3 * up, 0, 1.5 * sh)
    rot(p, "chest", 9 * d - 7 * up, 0, 5 * sh)
    legs(p, 1.1 + 3.6 * d - 0.9 * up, None, None, 0)
    rot(p, "neck", 8 * d - 16 * up, 0, -3 * sh)
    rot(p, "head", 6 * d - 8 * up, 0, -7 * sh)
    hop = window(t, 1.5, 1.72, 1.74, 1.95)
    pos(p, "load", 0, 2.2 * hop, -1.2 * hop + 0.9 * window(t, 0.2, 1.0, 1.4, 1.6))
    rot(p, "load", -5 * hop, 0, 4 * sh)
    shut(p, window(t, 1.2, 1.4, 1.8, 2.2))
    baskets(p)
    w = settle(t, 1.6, 1.0, 1.1, 1.1)
    for s, sg in SIDES:
        rot(p, "basket_" + s, 24 * w, 0, 8 * sg * w)
    rot(p, "leash_1", 20 * w)
    return p


def idle_nod(t):
    """It goes to sleep on its feet, little by little, until its knees go too; then it catches itself."""
    p = standing(0, 8.0, 1.0)
    for b in list(p):
        if b.startswith(("thigh", "shin", "foot", "upper", "forearm", "hand", "pelvis")):
            p.pop(b)
    down = 0.35 * sst(0.3, 1.6, t) + 0.35 * sst(1.9, 3.1, t) + 0.3 * sst(3.3, 3.9, t)
    k = down * (1 - sst(3.95, 4.25, t))
    j = settle(t, 4.0, 1.0, 1.6, 2.6)
    rot(p, "chest", 6 * k - 3 * j)
    legs(p, 1.1 + 2.6 * k)
    rot(p, "neck", 15 * k - 9 * j)
    rot(p, "head", 16 * k - 9 * j, 12 * math.sin(TAU * 1.1 * (t - 4.4)) * window(t, 4.4, 4.6, 5.2, 5.6), 5 * k)
    shut(p, min(1.0, 1.3 * down) * (1 - sst(3.95, 4.1, t)) + window(t, 4.7, 4.8, 4.85, 5.0))
    baskets(p)
    for s, sg in SIDES:
        rot(p, "basket_" + s, 12 * j, 0, 4 * sg * j)
    return p


def free_scent(t):
    """Nose up into the wind, right up between the baskets, then a long look one way and the other."""
    p = standing(0, 8.0, 0.0)
    for b in list(p):
        if b.startswith(("thigh", "shin", "foot", "upper", "forearm", "hand", "pelvis")):
            p.pop(b)
    k = sst(0.2, 1.1, t) * (1 - sst(4.0, 4.9, t))
    look = window(t, 1.6, 2.2, 2.6, 3.1) - window(t, 2.7, 3.3, 3.8, 4.3)
    rot(p, "chest", -7 * k, 0, 2 * look)
    legs(p, 1.1 - 0.3 * k)
    sniff = window(t, 1.0, 1.1, 1.12, 1.25) + window(t, 1.3, 1.4, 1.42, 1.55)
    rot(p, "neck", -20 * k, 20 * look)
    rot(p, "head", -12 * k - 5 * sniff, 24 * look, 5 * look)
    rot(p, "jaw", 9 * k + 4 * sniff)
    blink(p, t, 2.55)
    baskets(p, t, 5.2, 2, 3 * k)
    return p


WALK = dict(L=1.7, step=12.0, share=0.66, lift=3.0, drop=1.5)
TROT = dict(L=0.66, step=17.5, share=0.46, lift=4.4, drop=2.4)


def gait(t, L, step, share, lift, drop, k, trot=0.0):
    p = head_up({}, k)
    u = (t / L) % 1
    # A walk of four beats, hind foot then the fore of the same side; a trot of two, on the diagonals.
    beat = {"hl": 0.0, "fl": 0.5 if trot else 0.25, "hr": 0.5, "fr": 0.0 if trot else 0.75}
    at = {n: foot_path(u - o, step, share, lift)[:2] for n, o in beat.items()}
    b2 = math.cos(TAU * 2 * (u - 0.10))
    roll = math.sin(TAU * (u + 0.05))
    late = math.cos(TAU * 2 * (u - 0.24))
    rot(p, "pelvis", 1.2 * b2, 3 * math.cos(TAU * u), 3.2 * roll * (1 - 0.4 * trot))
    rot(p, "chest", 1.5 * k + 2.2 * math.cos(TAU * 2 * (u - 0.22)), -4 * math.cos(TAU * u), -5.0 * roll * (1 - 0.4 * trot))
    legs(p, drop + (0.5 + 0.9 * trot) * b2, {"left": at["hl"], "right": at["hr"]}, {"left": at["fl"], "right": at["fr"]}, 0.8 * roll)
    rot(p, "yoke", 0, 0, 4.0 * roll)
    rot(p, "neck", 3.6 * late - 8 * trot, 2 * math.cos(TAU * u), 2 * roll)
    rot(p, "head", 3.0 * math.cos(TAU * 2 * (u - 0.32)) + 5 * trot, 0, 1.5 * roll)
    rot(p, "rag", 7 + 5 * abs(math.sin(TAU * u)) + 10 * trot, 0, 4 * roll)
    for n in ("load", "sack_1"):
        pos(p, n, 0, (0.35 + 0.55 * trot) * max(0.0, math.cos(TAU * 2 * (u - 0.32))), 0)
        rot(p, n, 0, 0, 1.6 * math.sin(TAU * (u - 0.12)))
    rot(p, "load_2", 1.5 * late, 0, 2.0 * math.sin(TAU * (u - 0.2)))
    rot(p, "sack_2", 2.5 * late, 0, 3.0 * math.sin(TAU * (u - 0.2)))
    return baskets(p, t, L, 2 if not trot else 1, 7 + 7 * trot, 5, 1.0)


def folded(t=0.0, L=1.0, breath=0.0):
    p = head_up({}, 0.0)
    b = breath * math.sin(TAU * 2 * t / L)
    rot(p, "pelvis", -1)
    rot(p, "chest", 1 + 0.9 * b)
    scl(p, "chest", 1 + 0.012 * b, 1 + 0.018 * b, 1)
    legs(p, 11.3, {"left": (4.5, 0), "right": (4.0, 0)}, {"left": (12.5, 0), "right": (11.5, 0)})
    return p


def kneel(t, L=7.0):
    """Down on its elbows with both baskets on the ground, where anyone can reach."""
    p = folded(t, L, 1.0)
    late = math.sin(TAU * 2 * t / L - 0.9)
    rot(p, "neck", 10 + 1.4 * late, 9 * math.sin(TAU * t / L))
    rot(p, "head", 1.2 * late, 11 * math.sin(TAU * t / L - 0.3), 4 * math.sin(TAU * t / L + 0.6))
    rot(p, "rag", -48)
    blink(p, t, 2.1, 0.5)
    return baskets(p)


def hunker(t, L=3.0):
    """Drawn in under its load: knees bent, head pulled down behind its forelegs, the purpur between it and you."""
    p = {}
    b = math.sin(TAU * 2 * t / L)
    sh = math.sin(TAU * 9 * t / L)
    rot(p, "pelvis", -4)
    rot(p, "chest", 13 + 0.8 * b, 0, 0.35 * sh)
    legs(p, 5.6 + 0.2 * b, {"left": (3.0, 0), "right": (2.4, 0)}, {"left": (-1.5, 0), "right": (-0.5, 0)})
    rot(p, "neck", 38 + 1.5 * b)
    rot(p, "head", 34, 0, 0.5 * sh)
    shut(p, 1.0)
    return baskets(p, t, L, 2, 2, 1)


def freed(t):
    """The shackles crack at once and lie open by half a second; the leash runs out; it shakes its head until the muzzle
    goes (1.4 s). Then it lets the purpur slide off its back (2.4 s), and stands up for the first time in its life."""
    k = 1 - sst(2.6, 3.8, t)
    p = head_up({}, k)
    sh = math.sin(TAU * 2.6 * (t - 0.6)) * window(t, 0.55, 0.8, 1.4, 1.8)
    tip = sst(1.8, 2.4, t) * (1 - sst(2.6, 3.4, t))
    up = sst(3.1, 4.0, t) * (1 - sst(4.9, 5.7, t))
    rot(p, "pelvis", 0, 0, 7 * tip)
    rot(p, "chest", 1.5 * k - 10 * up, 0, 9 * tip + 3 * sh)
    legs(p, 1.1 + 2.4 * tip - 0.7 * up + 1.1 * settle(t, 2.5, 1.0, 1.4, 2.0))
    rot(p, "neck", 6 * window(t, 0.4, 0.7, 1.4, 1.8) - 18 * up, 16 * sh)
    rot(p, "head", -12 * up, 26 * sh, 12 * sh)
    rot(p, "jaw", 14 * sst(1.5, 1.8, t) * (1 - sst(2.2, 2.6, t)) + 24 * window(t, 3.7, 4.0, 4.7, 5.1))
    rot(p, "muzzle", 60 * sst(1.35, 1.65, t))
    pos(p, "muzzle", 0, -15 * sst(1.4, 1.75, t) ** 1.7, -4 * sst(1.35, 1.6, t))
    for s, sg in SIDES:
        for n, h, at in (("shackle_a_", 3.8, 0.1), ("shackle_b_", 3.0, 0.3)):
            f = sst(at, at + 0.3, t)
            pos(p, n + s, 1.2 * sg * f, -h * f ** 1.6, 0)
            rot(p, n + s, 0, 0, 14 * sg * f)
    slide = sst(1.95, 2.55, t) ** 1.6
    pos(p, "load", 17 * slide, -17 * slide, 0)
    rot(p, "load", 0, 0, 66 * slide)
    for s in ("left", "right"):
        scl(p, "goods_" + s, *(3 * [max(0.02, 1 - sst(2.2, 2.6, t))]))
    baskets(p)
    w = 14 * sh + 20 * settle(t, 2.5, 1.0, 1.1, 1.2)
    for s, sg in SIDES:
        rot(p, "basket_" + s, w, 0, 6 * sg * settle(t, 2.5, 1.0, 1.1, 1.2))
    blink(p, t, 2.75, 0.2)
    return p


def stow(t):
    """Something put on its back: it gives at the knees a little, and looks round to see what it was."""
    p = {}
    g = settle(t, 0.05, 1.0, 1.5, 3.0)
    k = window(t, 0.15, 0.5, 0.8, 1.2)
    rot(p, "chest", 2.5 * g, 0, 1.6 * g)
    rot(p, "neck", 0, 20 * k)
    rot(p, "head", -4 * k, 24 * k, 5 * k)
    rot(p, "yoke", 0, 0, 3 * g)
    for s, sg in SIDES:
        rot(p, "basket_" + s, 9 * g, 0, 4 * sg * g)
    pos(p, "sack_1", 0, -0.5 * g, 0)
    return p


def tip(t):
    """It dips a shoulder and lets something down."""
    p = {}
    k = window(t, 0.0, 0.3, 0.45, 0.9)
    rot(p, "chest", 3 * k, 0, 7 * k)
    rot(p, "neck", 9 * k, 12 * k)
    rot(p, "head", 6 * k, 10 * k)
    w = settle(t, 0.4, 1.0, 1.4, 2.6)
    for s, sg in SIDES:
        rot(p, "basket_" + s, 10 * w, 0, -7 * k + 5 * sg * w)
    rot(p, "sack_1", 0, 0, 5 * k)
    return p


def hurt(t):
    p = {}
    h = settle(t, 0.0, 1.0, 2.4, 6.5)
    rot(p, "chest", 6 * h, 0, 5 * h)
    rot(p, "neck", 12 * h, -8 * h)
    rot(p, "head", 14 * h, -8 * h)
    rot(p, "jaw", 15 * window(t, 0, 0.06, 0.2, 0.45))
    rot(p, "load", 0, 0, 5 * h)
    for s, sg in SIDES:
        rot(p, "basket_" + s, 18 * h, 0, 8 * sg * h)
    return p


def death(t):
    """Fore knees, then hind; the baskets touch, the yoke comes to rest on them, and the head goes down between."""
    a, b, d = sst(0.0, 0.6, t), sst(0.45, 1.1, t), sst(1.2, 2.2, t)
    p = head_up({}, 0.6)
    rot(p, "pelvis", 7 * a * (1 - b) - 1 * b)
    rot(p, "chest", 9 * a * (1 - b) + 3 * b)
    legs(p, 1.1 + 4.4 * a + 5.8 * b, {"left": (0.6 + 4 * b, 0), "right": (-0.9 + 5 * b, 0)}, {"left": (-0.6 + 13 * a, 0), "right": (1.2 + 10 * a, 0)})
    j = settle(t, 1.1, 1.0, 1.8, 3.0)
    rot(p, "neck", -14 * a * (1 - d) + 26 * d + 5 * j)
    rot(p, "head", -10 * a * (1 - d) + 12 * d, 0, 14 * d)
    rot(p, "jaw", 12 * window(t, 0.1, 0.4, 0.9, 1.6))
    rot(p, "yoke", 0, 0, 3 * d)
    rot(p, "rag", -48 * b)
    pos(p, "load", 0, 0.8 * j, 0)
    shut(p, d)
    return baskets(p)


def lifted(p):
    """`p` without its legs, for legs() to set anew: poses add up."""
    for b in [b for b in p if b.startswith(("thigh", "shin", "foot", "upper", "forearm", "hand"))]:
        p.pop(b)
    p.get("pelvis", {}).pop("position", None)
    return p


def heave(k, r=0.0):
    """Its shoulders hauled round `k` of the way to one side, the load swung out behind them, its eyes on whoever it means.
    Below zero they have gone through to the other side. `r`: how far it has reared under them."""
    p = head_up({}, 0.45)
    rot(p, "pelvis", 0, 7 * k, -3 * k)
    rot(p, "chest", 1.5 - 3 * r, 21 * k, -8 * k)
    legs(p, 2.6 + 1.0 * abs(k), {"left": (2.2, 0), "right": (-2.4, 0)}, {"left": (1.6, 0), "right": (-1.4, 0)}, 1.6 * k)
    rot(p, "yoke", 0, 15 * k, -7 * k)
    rot(p, "neck", 4, -17 * k)
    rot(p, "head", -6, -20 * k, 5 * k)
    pos(p, "load", 1.0 * k, 0, 0)
    return baskets(p)


def flung(p, out, on):
    """Both baskets fly: `out` degrees away from its body, `on` along the way they are swung."""
    for s, sg in SIDES:
        rot(p, "basket_" + s, sg * on, 0, sg * out)
    rot(p, "leash_1", 0.3 * on, 0, 0.6 * out)
    return p


def swing_windup(t):
    """Slowly round to one side, the baskets dragged after it, until it is wound up like a spring; it holds, straining."""
    k = arrive(t, 0.05, 0.85, 0.04, 1.4, 4)
    p = heave(k, k)
    sh = math.sin(TAU * 7 * t) * sst(0.8, 1.1, t)
    late = arrive(t, 0.2, 1.0, 0.1, 1.2, 3)
    flung(p, 12 * late, -20 * late)
    rot(p, "chest", 0, 0, 0.7 * sh)
    rot(p, "head", 0, 0, 1.0 * sh)
    rot(p, "jaw", 10 * sst(0.7, 1.0, t))
    return p


def swing(t):
    """Round (lands at 0.2 s): shoulders, yoke and a basket of purpur on the end of it all, and the weight carries it on."""
    k = sst(0.0, 0.24, t) ** 1.2
    over = settle(t, 0.24, 1.0, 1.3, 3.2)
    back = sst(0.55, 1.15, t)
    p = merge(heave(1 - 2 * k), standing(0, 8.0, 1.0), weights=[1 - back, back])
    fly = window(t, 0.02, 0.17, 0.3, 0.85)
    flung(p, 12 * (1 - k) + 58 * fly + 8 * over, -20 * (1 - k) + 46 * fly * (1 if t < 0.5 else 0.6) + 14 * over)
    pos(p, "load", -1.6 * window(t, 0.1, 0.26, 0.4, 0.9), 0.5 * over, 0)
    rot(p, "load", 0, 0, 6 * window(t, 0.1, 0.26, 0.4, 0.9))
    rot(p, "jaw", 10 * (1 - sst(0.3, 0.6, t)) + 14 * window(t, 0.0, 0.12, 0.3, 0.6))
    return p


def swing_miss(t, L=2.0):
    """Nothing there to stop it: its own load drags it round, it staggers wide on its feet and has to gather itself."""
    out = 1 - sst(1.1, 1.9, t)
    reel = settle(t, 0.0, 1.0, 0.9, 1.4)
    p = merge(heave(-1.0 - 0.35 * reel), standing(0, 8.0, 1.0), weights=[out, 1 - out])
    legs(lifted(p), 1.1 + 4.2 * out * sst(0.0, 0.3, t) + 1.2 * out, {"left": (0.6 + 3 * out, 0), "right": (-0.9 - 3 * out, 0)},
         {"left": (-0.6 + 4 * out, 0), "right": (1.2 - 5 * out, 0)}, -2.6 * out)
    flung(p, 26 * reel * out + 6 * out, 24 * reel)
    rot(p, "neck", 12 * out, 0, 0)
    rot(p, "head", 8 * out, 9 * math.sin(TAU * 1.6 * (t - 1.1)) * window(t, 1.1, 1.25, 1.6, 1.9))
    shut(p, window(t, 0.05, 0.2, 0.7, 1.0))
    return p


def rear(k, tuck=1.0):
    """Up on its hind legs, `k` of the way, load and all; its forefeet hang."""
    p = head_up({}, 1 - k)
    rot(p, "pelvis", -19 * k)
    rot(p, "chest", 1.5 - 10 * k)
    legs(p, 1.1 + 1.6 * k, {"left": (0.6 + 1.5 * k, 0), "right": (-0.9 + 1.5 * k, 0)},
         {"left": (-0.6 - 2.5 * k, 13.5 * k * tuck), "right": (1.2 - 3 * k, 11.0 * k * tuck)})
    rot(p, "neck", 10 * k)
    rot(p, "head", 12 * k)
    pos(p, "load", 0, 0, 0.8 * k)
    return baskets(p)


def stamp_windup(t):
    """It sinks back on its haunches and heaves its front up off the ground, and hangs there."""
    dip = window(t, 0.0, 0.2, 0.25, 0.5)
    k = arrive(t, 0.2, 0.75, 0.05, 1.3, 4)
    p = rear(k)
    rot(p, "neck", 8 * dip)
    paw = math.sin(TAU * 1.8 * t) * sst(0.6, 0.8, t)
    for s, sg in SIDES:
        rot(p, "forearm_" + s, 5 * sg * paw)
        rot(p, "basket_" + s, 6 * settle(t, 0.7, 1.0, 1.3, 2))
    rot(p, "jaw", 14 * sst(0.4, 0.7, t))
    return p


def stamp(t):
    """Down (lands at 0.2 s) with everything it carries; the whole beast gives at the knees, and then the load lands on it too."""
    k = 1 - sst(0.02, 0.2, t) ** 1.6
    j = settle(t, 0.2, 1.0, 1.5, 3.4)
    p = rear(k)
    legs(lifted(p), 1.1 + 1.6 * k + 4.0 * window(t, 0.16, 0.27, 0.4, 0.95), {"left": (0.6 + 1.5 * k, 0), "right": (-0.9 + 1.5 * k, 0)},
         {"left": (-0.6 - 2.5 * k, 13.5 * k), "right": (1.2 - 3 * k, 11.0 * k)})
    rot(p, "neck", -14 * j)
    rot(p, "head", -10 * j)
    rot(p, "jaw", 14 * (1 - sst(0.3, 0.6, t)))
    pos(p, "load", 0, 2.0 * window(t, 0.12, 0.24, 0.26, 0.38) + 0.6 * j, 0)
    for s, sg in SIDES:
        rot(p, "basket_" + s, 16 * j, 0, 12 * sg * abs(j))
    return p


def stamp_miss(t):
    """It came down on nothing but the ground, and felt it to the hips: it stands, head low, and gets its breath."""
    k = window(t, 0.0, 0.15, 0.8, 1.45)
    p = standing(0, 8.0, 1.0)
    legs(lifted(p), 1.1 + 2.6 * k)
    b = math.sin(TAU * 1.5 * t)
    rot(p, "chest", (4 + 1.5 * b) * k)
    rot(p, "neck", (10 + 2 * b) * k)
    rot(p, "head", 8 * k, 14 * math.sin(TAU * 2.4 * (t - 0.8)) * window(t, 0.8, 0.95, 1.2, 1.4))
    rot(p, "jaw", 10 * k)
    shut(p, window(t, 0.1, 0.25, 0.6, 0.8))
    return baskets(p, t, 1.5, 1, 6 * k)


def main():
    path = os.path.join(ROOT, M + ".animation.json")
    if not os.path.exists(path):
        with open(path, "w") as f:
            json.dump({"format_version": "1.8.0", "animations": {}, "geckolib_format_version": 2}, f)
    c = {}
    c["idle"] = clip(8.0, idle, fps=12)
    c["idle_hitch"] = clip(4.2, idle_hitch, loop=False, fps=18)
    c["idle_nod"] = clip(6.0, idle_nod, loop=False, fps=16)
    hand_over(c)
    f = {"free_idle": clip(8.0, lambda t: idle(t, k=0.0), fps=12), "free_scent": clip(5.2, free_scent, loop=False, fps=16)}
    hand_over(dict(free_idle=f["free_idle"], idle_scent=f["free_scent"]), main="free_idle")
    c.update(f)
    c["walk"] = clip(WALK["L"], lambda t: gait(t, k=1.0, **WALK), steps=36)
    c["free_walk"] = clip(WALK["L"], lambda t: gait(t, k=0.0, **WALK), steps=36)
    c["trot"] = clip(TROT["L"], lambda t: gait(t, k=0.0, trot=1.0, **TROT), steps=24)
    c["kneel"] = clip(7.0, kneel, fps=12)
    c["hunker"] = clip(3.0, hunker, fps=24)
    c["freed"] = clip(6.0, freed, loop=False, fps=20)
    c["stow"] = clip(1.6, stow, loop=False, fps=20)
    c["tip"] = clip(1.6, tip, loop=False, fps=20)
    c["hurt"] = clip(0.6, hurt, loop=False, fps=40)
    c["death"] = clip(2.6, death, loop="hold", fps=20)
    c["swing_windup"] = clip(2.0, swing_windup, loop="hold", fps=30)
    c["swing"] = clip(1.2, swing, loop=False, fps=40)
    c["swing_miss"] = clip(2.0, swing_miss, loop=False, fps=24)
    c["stamp_windup"] = clip(1.8, stamp_windup, loop="hold", fps=30)
    c["stamp"] = clip(1.0, stamp, loop=False, fps=40)
    c["stamp_miss"] = clip(1.5, stamp_miss, loop=False, fps=24)
    for n, cl in c.items():
        check_loop(n, cl, tol=0.3)
    only = sys.argv[1:]
    write(M, {n: cl for n, cl in c.items() if not only or n in only})
    for n, g in (("WALK", WALK), ("TROT", TROT)):
        print(n, "%.3f blocks/s" % (g["step"] / (g["share"] * g["L"]) / 16))


if __name__ == "__main__":
    main()
