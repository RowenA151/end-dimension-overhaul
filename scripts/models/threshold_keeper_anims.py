#!/usr/bin/env python3
"""The Threshold Keeper's generated clips, built over its hand-made Blockbench clips.

Hand made and kept as they are: idle, walk, chain_pull, vulnerable, hurt, death, emerge, dormant. Everything
below is (re)written each run, over the hand-made idle (idles, stance, one-shots) or alongside the hand-made walk
(stride, stalk, run: the hand-made walk's feet slide, so the new gaits plant theirs).

Personality: a stone guard the builders left at a stronghold door, still at its post. Heavy and patient: it stands in
a guard's contrapposto with its weight sunk into one leg, turns its head before its body, and moves as something that
weighs tons: every footfall lands with a dip that runs up through the hips, the chest and the chain. Its right hand
holds the chain and the Eye's keystone; the left hand gestures, gathers chain, braces.

Legs are solved by numeric IK over the real model (animcheck.Rig, GeckoLib's own maths), so the feet stay planted
whatever the hips do, and roll heel to toe when it walks.

Usage: python3 scripts/models/threshold_keeper_anims.py
"""
import json
import math
import os

import numpy as np

from animcheck import Rig
from animlib import ROOT, base_of, r3, write
from gaitlib import _ik
from moments import Moments, snap
from posekit import TAU, arrive, check_loop, clamp, pos, rot, settle, ss, sst, wave, window

M = "threshold_keeper"
RIG = Rig(M)
IDLE = base_of(M, "idle")
with open(os.path.join(ROOT, M + ".animation.json")) as f:
    HAND = json.load(f)["animations"]
WALK = base_of(M, "walk")  # hand made: its head and visor bob is kept under the new gaits (right heel strikes at 0.78)
SIDES = (("right", 1), ("left", -1))  # s = +1 right (geo -x), -1 left
LEG_X = {"right": -4.5, "left": 4.5}  # geo x of each leg
ANKLE = 3.0  # ankle (foot pivot) height over the sole
TOE, HEEL = 7.0, 4.0  # sole ahead of / behind the ankle
REACH = 13.0 - 0.35  # thigh 7 + shin 6, kept a little short of straight
LEG_BONES = ("thigh", "shin", "foot")


# ---------------------------------------------------------------- composing over a hand-made clip
def leg_solve(side, root, pelvis, target, pitch, guess):
    """Thigh (X, Z) and shin X that put the ankle at `target` (geo coords: x, y, z with -z forward) for the given root
    and pelvis channels, then the foot X, Z that pitch the sole by `pitch` degrees (+ toe up) and keep it level side to
    side. Returns (thigh, shin, foot) rotations and the solution for the next warm start."""
    par = RIG.local("root", root["rotation"], root["position"]) @ RIG.local("pelvis", pelvis["rotation"], pelvis["position"])
    gx = LEG_X[side]
    ankle_pt = (-gx, ANKLE, 0.0)
    tgt = np.array([-target[0], target[1], target[2]])
    chain = [("thigh_" + side, [0, 2]), ("shin_" + side, [0])]
    best = None
    for g in (guess, [-15.0, 0.0, 30.0], [-40.0, 0.0, 70.0]):
        sol, err = _ik(RIG, par, chain, tgt, g, 30, 130.0, ankle_pt)
        if sol[2] < -1.0:  # a knee bent backward: not a solution
            err += 100
        if best is None or err < best[1]:
            best = (sol, err)
        if err < 0.02:
            break
    th_x, th_z, sh_x = best[0]
    m = par @ RIG.local("thigh_" + side, (th_x, 0, th_z)) @ RIG.local("shin_" + side, (sh_x, 0, 0))
    # The foot: Z undoes the thigh's sideways tilt; X is found by a bounded 1-D search for the sole's pitch (a 2-D
    # Newton on X and Z goes singular when the shin is folded past 90 degrees in a run's swing).
    toe_pt, heel_pt = np.array([-gx, 0.0, -TOE, 1.0]), np.array([-gx, 0.0, HEEL, 1.0])
    want = (TOE + HEEL) * math.sin(math.radians(pitch))
    fz = -th_z

    def res(fx):
        mf = m @ RIG.local("foot_" + side, (fx, 0, fz))
        return ((mf @ toe_pt)[1] - (mf @ heel_pt)[1]) - want

    x0 = -(th_x + sh_x) - pitch
    lo, hi = x0 - 45.0, x0 + 45.0
    rlo, rhi = res(lo), res(hi)
    fx = x0
    if rlo * rhi < 0:
        for _ in range(40):  # toe minus heel falls as X rises (a nose-down turn): bisect
            mid = (lo + hi) / 2
            rm = res(mid)
            if (rm > 0) == (rlo > 0):
                lo, rlo = mid, rm
            else:
                hi = mid
        fx = (lo + hi) / 2
    return [th_x, 0.0, th_z], [sh_x, 0.0, 0.0], [fx, 0.0, fz], best[0]


def compose(length, fn, base=IDLE, keep=None, loop=True, rate=1.0, offset=0.0, steps=None, fps=20):
    """A clip of `length` s. fn(t) returns an additive pose (posekit dict) plus an optional "_legs" entry
    {side: (fwd, up, pitch, lateral)}: where that ankle is (fwd px ahead of its rest spot, up px above the ground) and
    the sole's pitch; the legs are then solved for the final hips. Base channels (sampled at t * rate + offset) are
    kept for every bone except those fn replaces (fn's "_replace" set); `keep` limits which base bones are kept."""
    steps = steps or max(16, int(round(length * fps)))
    frames, keys = [], set()
    warm = {s: [-15.0, 0.0, 30.0] for s, _ in SIDES}
    for i in range(steps + 1):
        t = length * i / steps
        p = fn(t)
        legs = p.pop("_legs", None)
        replace = p.pop("_replace", set())
        bt = t * rate + offset
        out = {}
        for (bone, ch) in base.tracks:
            if bone in replace or (keep is not None and bone not in keep):
                continue
            out.setdefault(bone, {})[ch] = base.at(bone, ch, bt)
        for bone, chans in p.items():
            for ch, v in chans.items():
                old = out.setdefault(bone, {}).get(ch, [1.0] * 3 if ch == "scale" else [0.0] * 3)
                out[bone][ch] = [a * b for a, b in zip(old, v)] if ch == "scale" else [a + b for a, b in zip(old, v)]
        if legs:
            ch0 = lambda b: {c: out.get(b, {}).get(c, [0.0] * 3) for c in ("rotation", "position")}
            for side, _ in SIDES:
                fwd, up, pitch, lat = legs[side]
                th, sh, ft, warm[side] = leg_solve(side, ch0("root"), ch0("pelvis"), (LEG_X[side] + lat, ANKLE + up, -fwd), pitch, warm[side])
                for b, v in zip(LEG_BONES, (th, sh, ft)):
                    out.setdefault(b + "_" + side, {})["rotation"] = v
        frames.append((t, out))
        for b, chans in out.items():
            for ch in chans:
                keys.add((b, ch))
    c = {"animation_length": round(length, 4)}
    if loop is True:
        c["loop"] = True
    elif loop == "hold":
        c["loop"] = "hold_on_last_frame"
    bones = {}
    for bone, ch in sorted(keys):
        rest = [1.0] * 3 if ch == "scale" else [0.0] * 3
        fr = {}
        for i, (t, o) in enumerate(frames):
            fr["%.4f" % t if i else "0.0"] = {"post": {"vector": r3(o.get(bone, {}).get(ch, rest))}, "lerp_mode": "catmullrom"}
        if all(f["post"]["vector"] == fr["0.0"]["post"]["vector"] for f in fr.values()):
            fr = {"0.0": fr["0.0"]}
        bones.setdefault(bone, {})[ch] = fr
    c["bones"] = bones
    return c


def planted(p, right=(0.0, 0.0), left=(0.0, 0.0)):
    """Both feet flat on the ground at (fwd, lateral) offsets from their rest spots."""
    p["_legs"] = {"right": (right[0], 0.0, 0.0, right[1]), "left": (left[0], 0.0, 0.0, left[1])}
    return p


# ---------------------------------------------------------------- standing
def contra(p, w, sink=1.6):
    """Contrapposto: weight w in -1 (all on the left leg) .. 1 (all on the right). The hips slide over the loaded leg
    and drop on the free side; the waist and chest tilt back the other way, the shoulders dropping over the loaded leg;
    the free knee eases forward."""
    pos(p, "pelvis", -1.3 * w, -sink - 0.3 * abs(w), 0)
    rot(p, "pelvis", 0, -2 * w, 4 * w)
    rot(p, "waist", 0, 1 * w, -2.5 * w)
    rot(p, "chest", 0, 1.5 * w, -2.5 * w)
    rot(p, "head", 0, 0, 1.5 * w)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 0, 0, 2.0 * w)
    free_r, free_l = max(0.0, -w), max(0.0, w)
    return planted(p, right=(0.8 * free_r, 0.0), left=(0.8 * free_l, 0.0))


def guard(t):
    """Its idle stance: a guard's contrapposto onto its right leg, but alive enough to read across a hall. Its bulk
    heaves with a slow breath like stone grinding, its weight rolls toward the middle and back, the head turns to one
    side, holds, and to the other, and the chain and keystone swing after all of it. Starts and ends in the plain
    stance, where the other idles take over."""
    p = {}
    roll = 0.5 - 0.5 * math.cos(TAU * t / IL)
    br = 0.5 - 0.5 * math.cos(TAU * t / (IL / 2))
    contra(p, 0.45 - 0.85 * roll, sink=1.6 + 0.7 * br)
    rot(p, "waist", 2.5 * br, 0, 0)
    rot(p, "chest", 5.0 * br, 0, 0)
    look = 26 * (sst(0.9, 1.9, t) - 2 * sst(3.5, 4.7, t) + sst(6.4, 7.5, t))
    rot(p, "head", -5.0 * br, look, 0)
    rot(p, "chest", 0, 0.22 * look, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -7 * (0.5 - 0.5 * math.cos(TAU * t / (IL / 2) - 0.5)) + 0.9, 0, s * 4.5 * br)
        rot(p, "forearm_" + side, -8 * br, 0, 0)
    e = math.sin(math.pi * t / IL)
    rot(p, "chain_1", 10 * e * math.sin(TAU * t / 4 - 0.6), 0, 7 * e * math.sin(TAU * t / 4))
    rot(p, "chain_2", 8 * e * math.sin(TAU * t / 4 - 1.2), 0, 5 * e * math.sin(TAU * t / 4 - 0.6))
    rot(p, "keystone", 10 * e * math.sin(TAU * t / 4 - 1.8), 0, 8 * e * math.sin(TAU * t / 4 - 1.2))
    return p


IL = 8.0


def idle_scan(t):
    """It shifts its weight onto its left leg and looks the hall over: the head leads, a long hold at each end with
    the visor lifted to see, the chest following late; back onto the right leg as it settles."""
    p = {}
    w = 0.45 - 1.0 * sst(0.6, 2.0, t) * (1 - sst(6.2, 7.6, t))
    contra(p, w)
    e = sst(1.0, 1.8, t) * (1 - sst(6.4, 7.4, t))
    look = arrive(t, 1.2, 2.4, 0.1) * 50 - arrive(t, 3.6, 5.0, 0.1) * 95 + arrive(t, 5.8, 6.8, 0.06) * 45
    rot(p, "head", -5 * e, look, 0)
    late = arrive(t, 1.5, 2.9, 0.05) * 50 - arrive(t, 3.9, 5.4, 0.05) * 95 + arrive(t, 6.0, 7.2, 0.05) * 45
    rot(p, "chest", 0, 0.28 * late, 0)
    rot(p, "waist", 0, 0.1 * late, 0)
    rot(p, "visor_top", -14 * e, 0, 0)
    rot(p, "visor_bottom", 9 * e, 0, 0)
    return p


def idle_chains(t):
    """It gathers its chain: the left hand reaches across and takes up the slack link by link, holds it, then pays it
    out again and lets the keystone swing free; the head dips to watch its hands."""
    p = {}
    contra(p, 0.45 - 0.25 * window(t, 0.6, 1.6, 6.0, 7.2))
    g = window(t, 0.6, 1.8, 5.4, 6.6)
    # right forearm comes up and in so the chain hangs in front of the body
    rot(p, "upper_arm_right", -22 * g, 0, -8 * g)
    rot(p, "forearm_right", -48 * g, -20 * g, 0)
    # the left hand to the chain, pulling the links up in three tugs
    tug = sum(math.exp(-((t - t0) / 0.16) ** 2) for t0 in (2.3, 3.0, 3.7))
    rot(p, "upper_arm_left", -30 * g - 6 * tug, 0, 24 * g)
    rot(p, "forearm_left", -62 * g + 10 * tug, 32 * g, 0)
    rot(p, "hand_left", -20 * g + 14 * tug, 0, 0)
    up = sst(2.0, 4.0, t) * (1 - sst(4.8, 6.0, t))
    rot(p, "chain_1", -40 * up * g + 6 * tug, 0, 0)
    rot(p, "chain_2", 30 * up * g, 0, 0)
    rot(p, "chain_3", 25 * up * g, 0, 0)
    # paid out: the keystone swings and settles
    sw = settle(t, 5.4, 1.0, 1.0, 1.6)
    rot(p, "keystone", 18 * sw, 0, 6 * sw)
    rot(p, "chain_3", 10 * sw, 0, 0)
    rot(p, "head", 18 * g, -10 * g, 0)
    rot(p, "chest", 4 * g, -6 * g, 0)
    return p


def idle_shift(t):
    """A full shift of its weight from the right leg to the left: the right foot comes free, lifts and is set down
    again a little wider with a heavy stamp that runs up through the hips and shoulders; then a roll of the shoulders."""
    p = {}
    w = 0.45 - 1.2 * sst(0.5, 2.2, t) * (1 - sst(5.8, 7.4, t))
    lift = window(t, 2.4, 2.9, 3.1, 3.45)
    contra(p, max(-0.85, w))
    stamp = settle(t, 3.45, 1.0, 2.0, 4.5) if t > 3.45 else 0.0
    pos(p, "pelvis", 0, -0.7 * max(0.0, stamp), 0)
    rot(p, "chest", 3 * max(0.0, stamp), 0, 0)
    rot(p, "keystone", -8 * stamp, 0, 0)
    rot(p, "chain_1", -5 * stamp, 0, 0)
    wide = sst(2.6, 3.4, t) * (1 - sst(6.0, 7.4, t))
    p["_legs"]["right"] = (0.4 * lift, 4.5 * lift, -6 * lift, -1.2 * wide)
    # shoulder roll after it settles
    r = window(t, 4.6, 5.2, 5.6, 6.3)
    for side, s in SIDES:
        ph = TAU * clamp((t - 4.6) / 1.7) + (0 if s > 0 else 0.5)
        pos(p, "upper_arm_" + side, 0, 0.6 * r * math.sin(ph), 0.5 * r * math.cos(ph))
    rot(p, "head", 0, 0, -4 * r)
    return p


def idle_keystone(t):
    """It raises the keystone on its chain before its visor and looks at it: the visor opens, the head tilts as the
    stone turns; the left hand comes up flat under it as if to steady it, then both lower."""
    p = {}
    contra(p, 0.45 - 0.2 * window(t, 0.5, 1.5, 6.2, 7.4))
    g = window(t, 0.7, 2.2, 5.4, 6.8)
    rot(p, "upper_arm_right", -70 * g, 0, -14 * g)
    rot(p, "forearm_right", -55 * g, -25 * g, 0)
    rot(p, "hand_right", 20 * g, 0, 0)
    rot(p, "chain_1", 60 * g, 0, 0)
    turn = g * math.sin(TAU * (t - 2.2) / 2.8)
    rot(p, "keystone", 0, 40 * turn, 6 * turn)
    h = window(t, 1.6, 2.6, 4.8, 5.8)
    rot(p, "upper_arm_left", -42 * h, 0, 16 * h)
    rot(p, "forearm_left", -55 * h, 30 * h, 0)
    rot(p, "hand_left", -12 * h, 0, -20 * h)
    rot(p, "head", 12 * g, -12 * g, 8 * turn)
    rot(p, "visor_top", -20 * g, 0, 0)
    rot(p, "visor_bottom", 12 * g, 0, 0)
    rot(p, "chest", -3 * g, -5 * g, 0)
    return p


def idle_vigil(t):
    """A long watch: its head sinks, the visor closes and the shoulders slump as the stone settles at its post, the
    knees giving a little; then it starts awake, straightens with a jolt that runs out through the chain."""
    p = {}
    sag = sst(0.5, 4.2, t) * (1 - sst(5.0, 5.25, t))
    contra(p, 0.45, sink=1.6 + 1.0 * sag)
    rot(p, "head", 20 * sag, 0, 3 * sag)
    rot(p, "chest", 7 * sag, 0, 0)
    rot(p, "waist", 3 * sag, 0, 0)
    rot(p, "visor_top", 8 * sag, 0, 0)
    rot(p, "visor_bottom", -5 * sag, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 4 * sag, 0, -s * 3 * sag)
        rot(p, "forearm_" + side, 3 * sag, 0, 0)
    jolt = settle(t, 5.05, 1.0, 2.2, 4.0) if t > 5.0 else 0.0
    rot(p, "head", -8 * jolt, 6 * jolt, 0)
    rot(p, "chest", -4 * jolt, 0, 0)
    rot(p, "visor_top", -10 * max(0.0, jolt), 0, 0)
    rot(p, "chain_1", 14 * jolt, 0, 8 * jolt)
    rot(p, "chain_2", 10 * settle(t, 5.15, 1.0, 2.0, 3.5) if t > 5.1 else 0, 0, 0)
    rot(p, "keystone", 16 * settle(t, 5.25, 1.0, 1.6, 3.0) if t > 5.2 else 0, 0, 0)
    look = arrive(t, 5.4, 6.2, 0.1) * 25 * (1 - sst(6.8, 7.8, t))
    rot(p, "head", 0, look, 0)
    return p


def stance(t):
    """Its fighting stance: a wide stagger, left foot forward, hips sunk; its weight rocks slowly between the legs,
    the guard hand (left) up and forward, the chain hand low and back with the chain swinging in a slow circle."""
    L = 4.0
    p = {}
    rock = math.sin(TAU * t / L)
    pos(p, "pelvis", -0.9 * rock, -3.2 + 0.3 * math.sin(TAU * t / (L / 2)), 0.6)
    rot(p, "pelvis", 0, 10 + 2 * rock, 3 * rock)
    rot(p, "waist", 6, -4 - 1.5 * rock, -1.5 * rock)
    rot(p, "chest", 8, -6 - 2 * rock, -1.5 * rock)
    rot(p, "head", -10, 4 + 3 * rock, 1.5 * rock)
    rot(p, "visor_top", -6, 0, 0)
    rot(p, "upper_arm_left", -48 + 3 * wave(t, L / 2), 0, 16)
    rot(p, "forearm_left", -50, 30, 0)
    rot(p, "hand_left", -10, 0, 0)
    rot(p, "upper_arm_right", 12 + 3 * wave(t, L / 2, 0.3), 0, 18)
    rot(p, "forearm_right", -24, 0, 0)
    circ = TAU * t / (L / 2)
    rot(p, "chain_1", 18 * math.sin(circ), 0, 14 * math.cos(circ))
    rot(p, "chain_2", 12 * math.sin(circ - 0.6), 0, 9 * math.cos(circ - 0.6))
    rot(p, "chain_3", 8 * math.sin(circ - 1.2), 0, 6 * math.cos(circ - 1.2))
    p["_replace"] = {"pelvis", "chest", "upper_arm_left", "upper_arm_right", "forearm_left", "forearm_right"}
    return planted(p, right=(-4.0, -1.5), left=(4.0, 1.5))


# ---------------------------------------------------------------- locomotion
def foot_cycle(u, step, stance, lift, heel=12.0, toe=18.0):
    """One foot over a cycle (u = 0 its heel strikes): (ankle fwd, ankle up, sole pitch). Stance: the heel lands toe
    up and rolls flat, the foot slides back with the ground (planted), the heel peels up and it pivots on its toe.
    Swing: lifted and carried forward on an eased arc, the toe coming up again to meet the ground."""
    u %= 1.0

    def heel_pose(f, a):  # sole pivoting on its heel at fwd f - HEEL, toe up by a
        r = math.radians(a)
        return f - HEEL + HEEL * math.cos(r) - ANKLE * math.sin(r), HEEL * math.sin(r) + ANKLE * math.cos(r) - ANKLE

    def toe_pose(f, b):  # sole pivoting on its toe at fwd f + TOE, heel up by b
        r = math.radians(b)
        return f + TOE - TOE * math.cos(r) + ANKLE * math.sin(r), TOE * math.sin(r) + ANKLE * math.cos(r) - ANKLE

    if u < stance:
        v = u / stance
        f = step / 2 - step * v
        if v < 0.18:
            a = heel * (1 - v / 0.18) ** 2
            x, y = heel_pose(f, a)
            return x, y, a
        if v > 0.7:
            b = toe * ((v - 0.7) / 0.3) ** 1.6
            x, y = toe_pose(f, b)
            return x, y, -b
        return f, 0.0, 0.0
    v = (u - stance) / (1 - stance)
    x0, y0 = toe_pose(-step / 2, toe)
    x1, y1 = heel_pose(step / 2, heel)
    e = v * v * (3 - 2 * v)
    x = x0 + (x1 - x0) * e
    y = y0 + (y1 - y0) * v + lift * math.sin(math.pi * v) ** 1.3
    pitch = -toe + (toe + heel) * sst(0.3, 1.0, v)
    return x, y, pitch


def hip_table(step, stance, lift, rest, n=96):
    """The highest the pelvis can ride over a cycle with both ankles in reach (smoothed, never above what the legs
    allow); rest: the most it rides (a crouch below standing)."""
    raw = []
    for i in range(n):
        u = i / n
        h = rest
        for off in (0.0, 0.5):
            x, y, _ = foot_cycle(u + off, step, stance, lift)
            h = min(h, ANKLE + y + math.sqrt(max(0.0, REACH ** 2 - x * x)) - 16.0)
        raw.append(h)
    k = 4
    sm = [sum(raw[(i + j) % n] for j in range(-k, k + 1)) / (2 * k + 1) for i in range(n)]
    sm = [min(a, b) for a, b in zip(sm, raw)]
    return lambda u: sm[int((u % 1.0) * n) % n]


def cyc(d):
    """A cycle phase difference wrapped to -0.5..0.5 (so a pulse near u = 0 is the same at both ends of the loop)."""
    return (d + 0.5) % 1.0 - 0.5


def gait(t, T, step, st, lift, k, hip):
    """A heavy biped cycle of T s (right heel strikes at u = 0): planted rolling feet, hips riding what the legs allow
    with a dip after each strike, hips turning with the forward leg and the shoulders against them, the pelvis
    swinging over the stance leg, arms opposite their legs a beat late, the head steadied against it all."""
    u = t / T
    p = {"_replace": {"pelvis", "waist", "chest", "upper_arm_left", "upper_arm_right", "forearm_left", "forearm_right"}}
    legs = {}
    for side, s in SIDES:
        uu = u + (0 if s > 0 else 0.5)
        x, y, pitch = foot_cycle(uu, step, st, lift)
        legs[side] = (x, y, pitch, 0.0)
    p["_legs"] = legs
    # the impact: a dip just after each heel strike that the hips take and the chest passes on late
    hit = sum(math.exp(-(cyc(u - c) - 0.07) ** 2 / 0.003) for c in (0.0, 0.5))
    hit_late = sum(math.exp(-(cyc(u - c) - 0.13) ** 2 / 0.004) for c in (0.0, 0.5))
    pos(p, "pelvis", -k["shift"] * math.sin(TAU * u + 0.5), hip(u) - k["impact"] * hit, 0)
    c = math.cos(TAU * u)  # +1 as the right foot strikes (right leg forward)
    rot(p, "pelvis", k["lean"] * 0.3, -k["twist"] * c, k["roll"] * math.sin(TAU * u * 2 + 0.4))
    rot(p, "waist", k["lean"] * 0.4 + 1.5 * hit_late, 0.8 * k["twist"] * c, -0.5 * k["roll"] * math.sin(TAU * u * 2 + 0.7))
    rot(p, "chest", k["lean"] * 0.3 + k["impact"] * 1.2 * hit_late, 1.2 * k["twist"] * c, -0.5 * k["roll"] * math.sin(TAU * u * 2 + 0.9))
    rot(p, "head", -k["lean"] * 0.7 - 1.2 * k["impact"] * hit_late, -0.4 * k["twist"] * c, 0)
    for side, s in SIDES:
        uu = u + (0 if s > 0 else 0.5)
        sw = -math.cos(TAU * (uu - 0.07))  # + while this side's foot is behind: its arm forward
        amp = k["arm"] * (0.7 if side == "right" else 1.0)  # the chain hand swings heavier, shorter
        rot(p, "upper_arm_" + side, -amp * sw + k["arm_bias"], 0, s * (5 + 1.5 * abs(sw)))
        rot(p, "forearm_" + side, -k["elbow"] - 0.6 * k["elbow"] * max(0.0, sw), 0, 0)
        rot(p, "hand_" + side, 5 * math.sin(TAU * (uu - 0.2)), 0, 0)
    # the chain lags the swinging arm and jolts at every strike
    sw = -math.cos(TAU * (u - 0.2))
    rot(p, "chain_1", 14 * sw * k["chain"] + 6 * hit_late, 0, 4 * math.sin(TAU * u * 2))
    rot(p, "chain_2", 10 * -math.cos(TAU * (u - 0.3)) * k["chain"], 0, 0)
    rot(p, "chain_3", 8 * -math.cos(TAU * (u - 0.4)) * k["chain"], 0, 0)
    rot(p, "keystone", 6 * -math.cos(TAU * (u - 0.5)) * k["chain"], 0, 0)
    return p


STRIDE = dict(T=1.0, step=14.0, stance=0.62, lift=3.0, rest=-1.8)
STALK = dict(T=0.9, step=14.0, stance=0.6, lift=2.6, rest=-3.0)
RUN = dict(T=0.7, step=16.0, stance=0.42, lift=3.6, rest=-2.4)
_K_STRIDE = {"arm": 22, "arm_bias": -2, "elbow": 8, "twist": 11, "roll": 4.5, "shift": 1.6, "lean": 5, "impact": 1.5, "chain": 1.6}
_K_STALK = {"arm": 7, "arm_bias": -20, "elbow": 26, "twist": 9, "roll": 3.5, "shift": 1.3, "lean": 14, "impact": 1.1, "chain": 1.2}
_K_RUN = {"arm": 34, "arm_bias": -6, "elbow": 30, "twist": 13, "roll": 4.5, "shift": 0.9, "lean": 20, "impact": 2.2, "chain": 2.2}


def nominal(g):
    """Blocks a second at which a gait's planted feet keep pace with the ground."""
    return g["step"] / (g["stance"] * g["T"]) / 16.0


def make_gait(g, k, extra=None):
    hip = hip_table(g["step"], g["stance"], g["lift"], g["rest"])

    def fn(t):
        p = gait(t, g["T"], g["step"], g["stance"], g["lift"], k, hip)
        if extra:
            extra(p, t / g["T"])
        return p
    return fn


def stalk_extra(p, u):
    """Stalking: the guard hand up, the chain held out low, the head down and the visor narrowed."""
    rot(p, "upper_arm_left", -18, 0, 10)
    rot(p, "forearm_left", -20, 26, 0)
    rot(p, "upper_arm_right", 10, 0, 12)
    rot(p, "head", -6, 0, 0)
    rot(p, "visor_top", 5, 0, 0)


def run_extra(p, u):
    """The Bared Eye's charge: the visor thrown wide, the head thrust forward."""
    rot(p, "visor_top", -26, 0, 0)
    rot(p, "visor_bottom", 18, 0, 0)
    pos(p, "head", 0, 0, -1.0)


# ---------------------------------------------------------------- one-shots (action controller: they key their legs)
STAGGER = dict(right=(-2.5, -0.5), left=(2.5, 0.5))


def punch(t):
    """Punch (lands at 0.6 s; `sooner` fits it to keeperCombat.punchWindup): it sinks and turns away as its free left fist is drawn back,
    holds a beat, then the whole body unwinds behind the blow, stepping its weight through; slow to gather itself."""
    p = {"_replace": {"pelvis", "waist", "chest", "upper_arm_left", "forearm_left"}}
    wind = sst(0.0, 0.3, t) * (1 - sst(0.5, 0.6, t))
    hit = sst(0.5, 0.6, t) * (1 - sst(0.76, 1.15, t))
    jar = settle(t, 0.6, 1.2, 3.0, 7.0) if t > 0.6 else 0.0
    pos(p, "pelvis", 0, -1.8 - 0.8 * wind - 1.6 * hit, 1.6 * wind - 2.6 * hit)
    rot(p, "waist", -3 * wind + 7 * hit, -12 * wind + 14 * hit, 0)
    rot(p, "chest", -5 * wind + 10 * hit + 2 * jar, -24 * wind + 26 * hit, 0)
    rot(p, "head", 2 * hit, 26 * wind - 30 * hit, 0)
    rot(p, "upper_arm_left", 42 * wind - 92 * hit, 0, -26 * wind + 8 * hit)
    rot(p, "forearm_left", -78 * wind - 8 * hit, 0, 0)
    rot(p, "hand_left", -6 * jar, 0, 0)
    rot(p, "upper_arm_right", -16 * wind + 20 * hit, 0, 0)
    rot(p, "chain_1", -14 * wind + 22 * hit + 8 * jar, 0, 0)
    rot(p, "chain_2", 10 * hit + 8 * jar, 0, 0)
    rot(p, "keystone", 14 * jar, 0, 0)
    return planted(p, right=STAGGER["right"], left=STAGGER["left"])


def slam(t):
    """Slam (lands at 1.1 s; `sooner` fits it to keeperSlamWindup): the weight rocks back onto the rear leg as both arms haul the chain
    overhead, the chain trailing; a held beat at the top; then everything comes down at once, the hips dropping and
    the chest folding over, the chain whipping down after the arms and striking last; a heavy recovery."""
    p = {"_replace": {"pelvis", "waist", "chest", "upper_arm_left", "upper_arm_right", "forearm_left", "forearm_right"}}
    up = sst(0.05, 0.85, t) * (1 - sst(1.0, 1.1, t))
    hit = sst(1.0, 1.1, t) * (1 - sst(1.3, 1.6, t))
    bounce = settle(t, 1.1, 1.0, 2.5, 6.0) if t > 1.1 else 0.0
    pos(p, "pelvis", 0, -1.8 + 0.8 * up - 2.8 * hit - 0.5 * bounce, 1.6 * up - 1.2 * hit)
    rot(p, "pelvis", -4 * up + 10 * hit, 0, 0)
    rot(p, "waist", -10 * up + 18 * hit, 0, 0)
    rot(p, "chest", -14 * up + 22 * hit + 3 * bounce, 0, 0)
    rot(p, "head", -14 * up + 4 * hit, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -165 * up - 62 * hit, 0, s * (10 * up + 6 * hit))
        rot(p, "forearm_" + side, -24 * up - 10 * hit, 0, 0)
        rot(p, "hand_" + side, 10 * up - 20 * hit, 0, 0)
    late = sst(1.05, 1.2, t) * (1 - sst(1.3, 1.6, t))
    rot(p, "chain_1", 35 * up - 60 * late + 20 * hit, 0, 0)
    rot(p, "chain_2", 22 * up - 30 * late, 0, 0)
    rot(p, "chain_3", 16 * up - 20 * late, 0, 0)
    rot(p, "keystone", -20 * late + 10 * bounce, 0, 0)
    rot(p, "visor_top", -10 * up - 18 * hit, 0, 0)
    rot(p, "visor_bottom", 10 * hit, 0, 0)
    return planted(p, right=STAGGER["right"], left=STAGGER["left"])


def spinning(p, out, wind, lean):
    """The chain at arm's length (out 0..1), or drawn back behind it (wind 0..1); lean: how far it hangs out against it."""
    pos(p, "pelvis", 0, -1.8 - 1.4 * wind - 2.0 * out, 0.8 * wind)
    rot(p, "waist", 4 * wind + 3 * out, 12 * wind - 6 * out, 7 * lean)
    rot(p, "chest", 6 * wind + 5 * out, 34 * wind - 16 * out, 5 * wind + 9 * lean)
    rot(p, "head", -4 * wind - 6 * out, -38 * wind + 4 * out, -8 * lean)
    rot(p, "upper_arm_right", 26 * wind - 6 * out, 0, 58 * wind + 72 * out)
    rot(p, "forearm_right", -8 * wind, 0, 0)
    rot(p, "chain_1", -6 * wind, 0, -52 * wind + 14 * out)
    rot(p, "chain_2", 0, 0, -4 * wind + 3 * out)
    rot(p, "chain_3", 0, 0, -3 * wind + 2 * out)
    rot(p, "keystone", 0, 0, 4 * out)
    rot(p, "upper_arm_left", -34 * wind + 14 * out, 0, -14 * wind - 54 * out)
    rot(p, "forearm_left", -34 * wind - 24 * out, 0, 0)
    return p


SPIN_AT, BLOW = 0.72, 1.05  # when its feet let go, and when the blow lands: keeperSweepWindup (24 ticks) less the 3 the game takes to blend in
AGAIN = 0.5  # the second: 13 ticks after the first, less 3


def spin(t):
    """How far round it is, degrees: three quarters of a turn as the blow lands, one whole turn when it has run out."""
    if t < SPIN_AT:
        return 0.0
    if t < BLOW:
        return -270 * ((t - SPIN_AT) / (BLOW - SPIN_AT)) ** 1.6
    return -360 + 90 * (1 - clamp((t - BLOW) / 0.24, 0, 1)) ** 3


def spin_again(t):
    """From facing front: the quarter turn there from where the first blow left it is made in the blend, so it never stops."""
    if t < AGAIN:
        return -270 * (t / AGAIN) ** 1.1
    return -360 + 90 * (1 - clamp((t - AGAIN) / 0.26, 0, 1)) ** 3


def sweep(t):
    """Sweep: it winds the chain back, sinking and looking over its shoulder, then its whole weight goes round behind it,
    the chain flat out at arm's length, once about; it grinds to a stop, still swaying from it."""
    p = {"_replace": {"pelvis", "waist", "chest", "upper_arm_left", "upper_arm_right", "forearm_left", "forearm_right", "chain_1", "chain_2", "chain_3"}}
    out = sst(0.70, 0.86, t) * (1 - sst(BLOW + 0.2, BLOW + 0.6, t))
    wind = sst(0.05, 0.42, t) * (1 - sst(0.70, 0.84, t))
    spinning(p, out, wind, sst(0.75, 0.95, t) * (1 - sst(BLOW + 0.15, BLOW + 0.4, t)) - 0.5 * settle(t, BLOW + 0.25, 1.0, 1.4, 4.0))
    return planted(p, right=STAGGER["right"], left=STAGGER["left"])


def sweep_again(t):
    """Unbound, it doesn't stop: straight out of the first turn into another, faster."""
    p = {"_replace": {"pelvis", "waist", "chest", "upper_arm_left", "upper_arm_right", "forearm_left", "forearm_right", "chain_1", "chain_2", "chain_3"}}
    out = 1 - sst(AGAIN + 0.2, AGAIN + 0.6, t)
    spinning(p, out, 0.0, 1 - sst(AGAIN + 0.15, AGAIN + 0.4, t) - 0.7 * settle(t, AGAIN + 0.25, 1.0, 1.4, 4.0))
    return planted(p, right=STAGGER["right"], left=STAGGER["left"])


def turned(c, about, done, fps=40):
    """The whole of it, feet and all, going round `about`(t) until `done`. Written as -180..180, stepping over the seam
    in a thousandth of a second: a kill or a new move in the middle then brings it back the short way, not a whole turn."""
    fr, was = {}, None
    n = int(round(done * fps))
    for i in range(n + 1):
        t = done * i / n
        a = (about(t) + 180) % 360 - 180
        if was is not None and a - was > 180:  # over the seam, just before this key
            fr["%.4f" % (t - 0.001)] = {"vector": r3([0, a - 360, 0])}
        fr["%.4f" % t if i else "0.0"] = {"vector": r3([0, a, 0])}
        was = a
    fr["%.4f" % c["animation_length"]] = {"vector": [0, 0, 0]}
    c["bones"].setdefault("root", {})["rotation"] = fr
    return c


def sooner(fn, blow, at):
    """`fn`, whose blow lands `blow` seconds in, with a quicker wind-up so that it lands `at`: the wind-up set in ticks
    less the 3 the game takes to blend into the clip and the one before it is seen to begin."""
    return lambda t: fn(t * blow / at if t < at else t + blow - at)


def fitted(c, length):
    """A hand-made clip run a little faster, to `length` seconds."""
    k = length / c["animation_length"]
    for chans in c["bones"].values():
        for ch, fr in chans.items():
            if isinstance(fr, dict) and "vector" not in fr:
                chans[ch] = {("0.0" if float(t) == 0 else "%.4f" % (float(t) * k)): v for t, v in fr.items()}
    c["animation_length"] = length
    return c


def glare(t):
    """Glare (1.5 s, keeperGlareWindup): it braces, sinking into a wide stance, the arms spread back and the hands
    clenched; the visor is torn open and the head thrust at its target, trembling with the effort; it lets go."""
    p = {"_replace": {"pelvis", "chest", "upper_arm_left", "upper_arm_right", "forearm_left", "forearm_right"}}
    e = sst(0.0, 0.3, t) * (1 - sst(1.5, 1.8, t))
    tr = e * sst(0.3, 0.6, t)
    shake = tr * (math.sin(TAU * t / 0.09) + 0.6 * math.sin(TAU * t / 0.13 + 1))
    pos(p, "pelvis", 0, -1.6 - 2.2 * e, 0.6 * e)
    rot(p, "chest", 10 * e + 0.8 * shake, 0, 0.5 * shake)
    rot(p, "head", -8 * e + 1.2 * shake, 0.8 * shake, 0)
    pos(p, "head", 0, 0, -1.4 * e)
    rot(p, "visor_top", -36 * e, 0, 0)
    rot(p, "visor_bottom", 26 * e, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 18 * e, 0, s * 28 * e)
        rot(p, "forearm_" + side, -26 * e, 0, 0)
        rot(p, "hand_" + side, 20 * e, 0, 0)
    rot(p, "chain_1", 10 * shake, 0, 6 * shake)
    return planted(p, right=(-1.0, -1.8 * e), left=(1.0, 1.8 * e))


def phase_shift(t):
    """Phase shift: its bonds break. A convulsion arches it back, arms flung wide and head thrown back, the knees
    buckling; a second, smaller shudder; it folds forward and gathers itself, the chain whipping through it all."""
    p = {"_replace": {"pelvis", "waist", "chest", "upper_arm_left", "upper_arm_right", "forearm_left", "forearm_right"}}
    a = sst(0.0, 0.18, t) * (1 - sst(0.55, 0.8, t))
    fold = window(t, 0.6, 0.8, 0.9, 1.2)
    sh = a * math.sin(TAU * t / 0.11)
    pos(p, "pelvis", 0, -1.6 - 2.4 * a - 1.4 * fold, 0)
    rot(p, "waist", -10 * a + 10 * fold, 0, 2 * sh)
    rot(p, "chest", -22 * a + 16 * fold + 2 * sh, 0, 3 * sh)
    rot(p, "head", -26 * a + 14 * fold, 0, 0)
    rot(p, "visor_top", -26 * a, 0, 0)
    rot(p, "visor_bottom", 18 * a, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -30 * a + 10 * fold, 0, s * (75 * a - 5 * fold))
        rot(p, "forearm_" + side, -10 * a - 20 * fold, 0, 0)
    w1 = settle(t, 0.15, 1.0, 3.0, 3.0) if t > 0.15 else 0.0
    rot(p, "chain_1", 30 * w1, 0, 20 * a * math.sin(TAU * t / 0.3))
    rot(p, "chain_2", 22 * (settle(t, 0.22, 1.0, 3.0, 3.0) if t > 0.22 else 0.0), 0, 0)
    rot(p, "chain_3", 16 * (settle(t, 0.3, 1.0, 3.0, 3.0) if t > 0.3 else 0.0), 0, 0)
    rot(p, "keystone", 18 * (settle(t, 0.38, 1.0, 2.6, 3.0) if t > 0.38 else 0.0), 0, 0)
    return planted(p, right=STAGGER["right"], left=STAGGER["left"])


# ---------------------------------------------------------------- small moments
def perk(t):
    """A footfall somewhere in its hold: tons of stone, and only the head moves, up and round and still, the visor
    thrown open. The chest follows a beat later and stops too; one swing of the chain goes on under it."""
    p = {}
    a = snap(t, 0.02, 0.075, 0.1) * (1 - sst(0.4, 0.6, t))
    v = snap(t, 0.05, 0.05, 0.3) * (1 - sst(0.42, 0.58, t))
    b = snap(t, 0.09, 0.12, 0.08) * (1 - sst(0.4, 0.6, t))
    rot(p, "head", -11 * a, 27 * a, -5 * a)
    pos(p, "head", 0, 0.8 * a, 0)
    rot(p, "visor_top", -20 * v, 0, 0)
    rot(p, "visor_bottom", 13 * v, 0, 0)
    rot(p, "chest", -4 * b, 8 * b, 0)
    pos(p, "chest", 0, 0.5 * b, 0)
    rot(p, "upper_arm_left", 4 * b, 0, -6 * b)
    rot(p, "forearm_left", -14 * b, 0, 0)
    rot(p, "hand_left", -16 * b, 0, 0)
    rot(p, "forearm_right", -9 * b, 0, 0)
    e = (1 - sst(0.4, 0.6, t))
    for n, k, t0 in (("chain_1", 9, 0.1), ("chain_2", 8, 0.13), ("chain_3", 7, 0.16), ("keystone", 12, 0.19)):
        rot(p, n, k * e * snap(t, t0, 0.08, 0.6), 0, 0.6 * k * e * settle(t, t0, 1, 3, 4))
    return p


def look_up(t):
    """It looks at the roof of its hall as a tower would: the knees give, the waist leans back, then the chest, and last
    the head goes over with the visor grinding open; it follows something across, slowly, and settles with a dip."""
    p = {}
    sink = sst(0.0, 0.6, t) * (1 - sst(1.95, 2.45, t))
    waist = sst(0.08, 0.75, t) * (1 - sst(1.9, 2.42, t))
    up = sst(0.2, 0.95, t) * (1 - sst(1.8, 2.35, t))
    across = 20 * (sst(0.3, 0.95, t) - 2 * sst(1.0, 1.75, t) + sst(1.85, 2.4, t))
    dip = settle(t, 2.2, 1, 1.6, 6) * (1 - sst(2.35, 2.5, t))
    pos(p, "pelvis", 0, -1.7 * sink - 0.6 * dip, 0.9 * waist)
    rot(p, "pelvis", -3 * waist, 0, 0)
    rot(p, "waist", -8 * waist, 0.15 * across, 0)
    rot(p, "chest", -11 * waist, 0.35 * across, 0)
    rot(p, "head", -30 * up, 0.9 * across, -0.15 * across)
    pos(p, "head", 0, 1.2 * up, -0.8 * up)
    rot(p, "visor_top", -17 * up, 0, 0)
    rot(p, "visor_bottom", 9 * up, 0, 0)
    for side, s in SIDES:  # the arms hang plumb from the leaning shoulders and out from them
        rot(p, "upper_arm_" + side, 18 * waist, 0, s * 6 * waist)
        rot(p, "forearm_" + side, -7 * waist, 0, 0)
    rot(p, "hand_left", -18 * up, 0, 0)
    for n, k, lag in (("chain_1", 5, 0.1), ("chain_2", 4, 0.2), ("chain_3", 3, 0.3), ("keystone", 7, 0.4)):
        rot(p, n, k * (sst(0.1 + lag, 0.9 + lag, t) - sst(1.6 + lag, 2.1 + lag, t)), 0, -0.25 * k * across / 20)
    return p


def check_smooth(name, c, limit=50.0):
    """Fails when a leg channel jumps more than `limit` degrees between neighbouring keyframes (an IK flip)."""
    for bone, chans in c["bones"].items():
        if not bone.startswith(LEG_BONES):
            continue
        fr = sorted((float(t), k["post"]["vector"]) for t, k in chans.get("rotation", {}).items())
        for (t0, a), (t1, b) in zip(fr, fr[1:]):
            if max(abs(x - y) for x, y in zip(a, b)) > limit:
                raise SystemExit("%s: %s jumps %s -> %s between %.3f and %.3f s" % (name, bone, a, b, t0, t1))


def main():
    clips = {
        "idle_guard": compose(IL, guard, loop=True, fps=12),
        "idle_scan": compose(IL, idle_scan),
        "idle_chains": compose(IL, idle_chains),
        "idle_shift": compose(IL, idle_shift),
        "idle_keystone": compose(IL, idle_keystone),
        "idle_vigil": compose(IL, idle_vigil),
        "combat_stance": compose(4.0, stance),
        "stride": compose(STRIDE["T"], make_gait(STRIDE, _K_STRIDE), base=WALK, rate=WALK.length / STRIDE["T"], offset=0.78 * WALK.length, keep={"head", "visor_top", "visor_bottom"}),
        "stalk": compose(STALK["T"], make_gait(STALK, _K_STALK, stalk_extra), base=WALK, rate=WALK.length / STALK["T"], offset=0.78 * WALK.length, keep={"head", "visor_top", "visor_bottom"}),
        "run": compose(RUN["T"], make_gait(RUN, _K_RUN, run_extra), base=WALK, rate=WALK.length / RUN["T"], offset=0.78 * WALK.length, keep={"head", "visor_top", "visor_bottom"}, fps=40),
        "punch": compose(1.2 - 0.6 + 0.4, sooner(punch, 0.6, 0.4), loop=False, fps=40),
        "slam": compose(1.6 - 1.1 + 0.85, sooner(slam, 1.1, 0.85), loop=False, fps=30),
        "sweep": turned(compose(2.0, sweep, loop=False, fps=40), spin, BLOW + 0.24),
        "sweep_again": turned(compose(1.4, sweep_again, loop=False, fps=40), spin_again, AGAIN + 0.26),
        "vulnerable": fitted(HAND["animation.%s.vulnerable" % M], 2.7),  # it begins 7 ticks into its opening, and must be up again by the end of it
        "glare": compose(1.8, glare, loop=False, fps=30),
        "phase_shift": compose(1.2, phase_shift, loop=False, fps=30),
    }
    m = Moments(M, base=clips["idle_guard"], legs=[[("thigh_" + side, (0, 2)), ("shin_" + side, (0,)), ("foot_" + side, (0, 1, 2))] for side, _ in SIDES])
    clips["perk"] = m.once(0.6, perk, fps=50)
    clips["look_up"] = m.once(2.5, look_up, fps=24)
    for n in ("stride", "stalk", "run", "combat_stance"):
        check_loop(n, clips[n])
    for n, c in clips.items():
        check_smooth(n, c)
    for n, g in (("stride", STRIDE), ("stalk", STALK), ("run", RUN)):
        print("  %-7s planted at %.2f b/s" % (n, nominal(g)))
    write(M, clips)


if __name__ == "__main__":
    main()
