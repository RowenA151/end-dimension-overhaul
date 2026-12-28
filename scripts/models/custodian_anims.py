#!/usr/bin/env python3
"""The Custodian's clips (docs/19), on the First's rig as grown over by custodian.py.

Personality: a First set rigid. Where a First's body follows its reaching limbs softly, the Custodian's arrives with a
crack: every move is held, then snaps the rest of the way and stops dead, with a small jolt through the plates. Its head
is tipped and set (the head bone's rest pose) and barely moves. Watched, it locks: almost nothing moves but a tremor in
the plates. Unwatched it creaks: weight shifts in steps, the slab arm settles, plates tick.

Clips: idle (unwatched), idle_watched (locked), idle_tend (puts fallen purpur back into a wall), idle_window (turns its
whole frame to look out, since its neck is set), idle_crown (pushes a sunk shard of its crown home), idle_slab (looks at
what its arm has become), idle_remember (sways like a First, then catches), watched_strain and watched_level (what it
manages while your eyes hold it), walk (the reach, then the crack), windup (violet light leaks from its
seams before it blinks), blink_out (it thins to nothing), arrive (limbs first, then the body), open (plates stand open on
the violet), attack (the slab), hurt, wake (it cracks loose for whoever came in),
death (its plates drop one by one, it kneels, it breaks apart).
Usage: python3 scripts/models/custodian_anims.py [clip ...]   (after scripts/models/custodian.py)
"""
import json, math, os, sys

from animlib import ROOT, write
from posekit import (TAU, arrive, check_loop, clip, foot_path, leg_ik, loop_noise, merge, mirror, pos, rot, scl, settle,
                     ss, sst, wave, window)

M = "custodian"
PLATES = ['plate_shin_left', 'plate_shin_right', 'plate_tabard', 'plate_hip_left', 'plate_hip_right', 'plate_back',
          'plate_shoulder_left', 'plate_shoulder_right', 'plate_chest_left', 'plate_chest_right', 'plate_head']
GLOWS = ['glow_' + p[len('plate_'):] for p in PLATES if p != 'plate_chest_right']
HALOS = ["halo_%d" % i for i in range(1, 5)]


def crack(t, t0, hold=0.0, amp=1.0):
    """A move that holds back, then snaps: 0 until t0, reaches 1 within 0.06 s with a stiff overshoot that dies fast."""
    return arrive(t, t0, t0 + 0.06 + hold, overshoot=0.18 * amp, freq=7.0, decay=16.0)


def stance():
    """Its set stance: square on both feet (no contrapposto: it does not rest, it stands), the slab arm hanging heavy
    and a little forward, the left arm held off the body, shoulders a touch hunched."""
    p = {}
    rot(p, "chest", 4, 0, 0)
    rot(p, "neck", 3, 0, 0)
    rot(p, "upper_arm_right", -6, 0, 5)
    rot(p, "forearm_right", -10, 0, 0)
    rot(p, "upper_arm_left", -4, 0, -9)
    rot(p, "forearm_left", -16, 0, 0)
    rot(p, "hand_left", -8, 0, 0)
    rot(p, "thigh_right", 0, 0, -2)
    rot(p, "thigh_left", 0, 0, 2)
    for h in HALOS:
        rot(p, h, 0, 0, 0)
    return p


STANCE = stance()


def tremor(t, amp=1.0, seed=0, L=1.0):
    """Plates ticking against each other: tiny, fast, irregular (loops over L seconds, so a clip of a whole number of L
    closes)."""
    p = {}
    for i, b in enumerate(PLATES):
        n = loop_noise(t, L, seed + i * 7, harmonics=(3, 5, 7, 11))
        rot(p, b, 0.6 * amp * n, 0, 0.4 * amp * n)
    return p


SHIFT = 4.1  # degrees a leg leans for the weight shift below (1.5 px over a 21 px leg)


def idle(t, L=6.0):
    """Unwatched: it stands, but not still. Twice a cycle the weight moves to the other foot in one crack; between,
    the slab arm sinks a little and catches, and the plates tick."""
    p = merge(STANCE)
    side = crack(t, 1.2) - crack(t, 4.2)
    pos(p, "pelvis", 1.5 * side, -0.2 * abs(side), 0)
    rot(p, "torso", 0, 5 * side, -3.5 * side)
    rot(p, "chest", 0, 5 * side, 4.5 * side)
    for s in ("right", "left"):  # the legs lean back under the shifted weight: the feet stay where they stand
        rot(p, "thigh_" + s, 0, 0, SHIFT * side)
        rot(p, "foot_" + s, 0, 0, -SHIFT * side)
    rot(p, "upper_arm_left", 7 * (crack(t, 0.5) - crack(t, 3.4)), 0, -5 * side)
    rot(p, "forearm_left", -12 * (crack(t, 0.62) - crack(t, 3.5)), 0, 0)
    sink = ss(0, 2.6, t % 3.0) * (1 - crack(t % 3.0, 2.6))
    rot(p, "upper_arm_right", 9 * sink, 0, 0)
    rot(p, "forearm_right", 5 * sink, 0, 0)
    rot(p, "head", 0, 9 * (crack(t, 2.2) - crack(t, 5.3)), 4 * (crack(t, 2.2) - crack(t, 5.3)))
    return merge(p, tremor(t, 2.0, 1))


def idle_watched_pose(t):
    """How it locks, its left hand trembling: what every clip of it watched is laid over."""
    p = merge(STANCE)
    rot(p, "chest", 1.5, 0, 0)
    rot(p, "upper_arm_left", 0, 0, 2)
    rot(p, "hand_left", 5 * loop_noise(t, 4.0, 3, (4, 7, 9)), 0, 0)
    return p


def idle_watched(t):
    """Watched: locked. It does not breathe; it does not shift. A tremor runs through the plates and the left hand,
    and now and then the whole frame jolts once, as if something inside it pulled against the stone."""
    p = idle_watched_pose(t)
    jolt = settle(t, 2.1, 1.0, 9.0, 14.0)
    rot(p, "torso", 3.5 * jolt, 2 * jolt, 2.5 * jolt)
    rot(p, "upper_arm_left", 7 * jolt, 0, -5 * jolt)
    return merge(p, tremor(t, 2.6, 11))


def idle_tend(t):
    """It stoops (in cracks, not a bend), picks a fallen piece of purpur off the floor with its left hand, straightens,
    and presses it back into the wall before it with the heel of its hand; then back to its stance."""
    p = merge(STANCE)
    down = crack(t, 0.8, 0.25) * (1 - crack(t, 3.0, 0.2))
    reach = crack(t, 3.4, 0.2) * (1 - crack(t, 6.6, 0.3))
    press = window(t, 4.4, 4.6, 5.6, 5.9)
    rot(p, "torso", 18 * down, 0, 0)
    rot(p, "chest", 14 * down, 0, 0)
    pos(p, "pelvis", 0, -3.0 * down, 0.8 * down)
    for s in ("right", "left"):
        rot(p, "thigh_" + s, -16 * down, 0, 0)
        rot(p, "shin_" + s, 26 * down, 0, 0)
        rot(p, "foot_" + s, -10 * down, 0, 0)
    rot(p, "upper_arm_left", -40 * down - 70 * reach - 8 * press, 0, 6 * down + 4 * reach)
    rot(p, "forearm_left", -20 * down - 25 * reach + 14 * press, 0, 0)
    rot(p, "hand_left", 20 * down - 30 * reach + 18 * press, 0, 0)
    pos(p, "chest", 0, 0, -0.6 * press)
    return merge(p, tremor(t, 0.6 + 1.2 * press, 5))


def idle_window(t):
    """At a window: its neck is set, so it turns its whole frame toward the light in three cracks, holds, and turns
    back the same way."""
    p = merge(STANCE)
    turn = (crack(t, 0.6) + crack(t, 1.4) + crack(t, 2.2)) / 3 * (1 - (crack(t, 5.6) + crack(t, 6.3) + crack(t, 7.0)) / 3)
    rot(p, "torso", 0, -14 * turn, 0)
    rot(p, "chest", 0, -12 * turn, 0)
    rot(p, "neck", 0, -6 * turn, 0)
    rot(p, "upper_arm_left", 0, 0, 3 * turn)
    lean = window(t, 2.6, 3.0, 5.0, 5.4)
    rot(p, "chest", 4 * lean, 0, 0)
    return merge(p, tremor(t, 0.7, 9))


def idle_crown(t):
    """A shard of its crown has sunk out of its place. The left hand goes up to it in cracks, sets its heel under the
    shard and pushes it home; the others jump and ring down after it."""
    p = merge(STANCE)
    up = (crack(t, 0.9) + crack(t, 1.5) + crack(t, 2.1)) / 3 * (1 - (crack(t, 5.6) + crack(t, 6.2)) / 2)
    push = crack(t, 3.6, 0.08) * (1 - crack(t, 4.6, 0.1))
    sunk = sst(0.0, 0.9, t) * (1 - crack(t, 3.62, 0.08))
    rot(p, "upper_arm_left", -112 * up - 7 * push, 0, -25 * up)
    rot(p, "forearm_left", -88 * up + 16 * push, 0, 0)
    rot(p, "hand_left", -18 * up - 14 * push, 0, 0)
    rot(p, "torso", 0, 4 * up, 3.5 * up)  # it leans away under the lifted arm: the shoulder does not turn alone
    rot(p, "chest", -4 * up, 4 * up, 4 * up)
    rot(p, "neck", 5 * up, 0, -4 * up)
    rot(p, "upper_arm_right", 6 * up, 0, 4 * up)
    pos(p, HALOS[0], 0, -2.6 * sunk, 0)
    rot(p, HALOS[0], 0, 0, 12 * sunk)
    ring = settle(t, 3.68, 1.0, 5.0, 4.0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, (1.4 - 0.25 * i) * settle(t, 3.68 + 0.04 * i, 1.0, 5.0, 4.0), 0)
    rot(p, "head", 3 * ring, 0, 2 * ring)
    return merge(p, tremor(t, 0.8 + 1.2 * window(t, 3.6, 3.7, 4.4, 5.0), 13))


def idle_slab(t):
    """It has forgotten what its right arm turned into. It brings the slab up before its face, a notch at a time, turns
    it one way and the other, and the weight of it wins: it falls back, and the whole frame takes the blow."""
    p = merge(STANCE)
    drop = sst(5.7, 5.86, t)
    up = (crack(t, 0.8) + crack(t, 1.3) + crack(t, 1.8)) / 3 * (1 - drop)
    turn = (crack(t, 2.7) - 2 * crack(t, 3.8) + crack(t, 4.9)) * (1 - drop)
    sag = sst(4.9, 5.7, t) * (1 - drop)
    blow = settle(t, 5.86, 1.0, 4.0, 5.5)
    rot(p, "upper_arm_right", -52 * up + 14 * sag, 0, 6 * up)
    rot(p, "forearm_right", -62 * up + 12 * sag, -48 * up + 24 * turn, 0)  # in front of it, not out at its side
    rot(p, "torso", -4 * up + 5 * sag + 3 * blow, -5 * up, -2.5 * up + 2 * blow)
    rot(p, "chest", 5 * up + 3 * blow, -6 * up, 0)
    rot(p, "neck", 9 * up, -4 * up, 0)
    rot(p, "head", 3 * up, 0, 5 * turn)
    pos(p, "pelvis", 0, -0.8 * max(0.0, blow), 0)
    for s in ("right", "left"):  # the knees give under the blow, by as much as the hips drop
        k = 6.5 * max(0.0, blow) ** 0.5
        rot(p, "thigh_" + s, -k, 0, 0)
        rot(p, "shin_" + s, 2 * k, 0, 0)
        rot(p, "foot_" + s, -k, 0, 0)
    rot(p, "upper_arm_left", 10 * up - 6 * blow, 0, -8 * up)
    return merge(p, tremor(t, 0.7 + 2.4 * window(t, 5.8, 5.9, 6.2, 7.0), 17))


def idle_remember(t):
    """For a few breaths the First in it comes back: the stone goes quiet, the shoulders sink, and it sways on long soft
    arms as they do. Then it catches, crack by crack from the hips up, and is a statue again."""
    p = merge(STANCE)
    soft = sst(0.6, 2.4, t)
    hip, chest, arm = (soft * (1 - crack(t, a)) for a in (5.4, 5.8, 6.2))
    sway, late = math.sin(TAU * (t - 0.6) / 3.2), math.sin(TAU * (t - 1.1) / 3.2)
    pos(p, "pelvis", 0.7 * sway * hip, 0, 0)
    for s in ("right", "left"):
        lean = 0.7 * sway * hip / 1.5 * SHIFT
        rot(p, "thigh_" + s, 0, 0, lean)
        rot(p, "foot_" + s, 0, 0, -lean)
    rot(p, "torso", 4 * hip, 4 * late * hip, -3 * sway * hip)
    rot(p, "chest", 6 * chest, 5 * late * chest, 3.5 * late * chest)
    rot(p, "neck", 12 * chest + 3 * late * chest, 0, 5 * late * chest)
    rot(p, "head", 6 * arm, 7 * late * arm, 0)
    for s, sgn in (("right", 1), ("left", -1)):
        rot(p, "upper_arm_" + s, (3 + 9 * math.sin(TAU * (t - 1.3) / 3.2 + sgn * 0.5)) * arm, 0, -sgn * (3 if s == "right" else -5) * arm)
        rot(p, "forearm_" + s, (4 + 7 * math.sin(TAU * (t - 1.7) / 3.2 + sgn * 0.5)) * arm, 0, 0)
    rot(p, "hand_left", (8 + 12 * math.sin(TAU * (t - 2.0) / 3.2)) * arm, 0, 0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 1.1 * arm * math.sin(TAU * (t - 0.5 * i) / 3.2), 0)
    return merge(p, tremor(t, 0.9 * (1 - soft) + 2.0 * window(t, 5.4, 5.5, 6.4, 7.2), 19))


def watched_strain(t):
    """Held by your eyes, its left hand still comes up at you, a tick at a time, shaking harder the higher it gets,
    until the stone has it again and it drops."""
    p = idle_watched_pose(t)
    n = sum(crack(t, 0.8 + 0.55 * i) for i in range(8)) / 8
    up = n * (1 - crack(t, 6.3, 0.1))
    shake = loop_noise(t, 8.0, 5, (31, 43, 57)) * up
    rot(p, "upper_arm_left", -58 * up + 2.5 * shake, 0, 7 * up)
    rot(p, "forearm_left", -14 * up + 3 * shake, 0, 0)
    rot(p, "hand_left", 34 * up + 6 * shake, 0, 0)
    rot(p, "chest", 3 * up, 5 * up, 0)
    rot(p, "torso", 2.5 * up, 0, 0)
    drop = settle(t, 6.42, 1.0, 5.0, 7.0)
    rot(p, "torso", 3 * drop, 0, 2 * drop)
    return merge(p, tremor(t, 2.2 + 3.0 * up, 23))


def watched_level(t):
    """Held by your eyes, its tipped head grinds upright, notch by notch, until it looks at you straight; its crown
    shivers; then the head falls back to where it was set."""
    p = idle_watched_pose(t)
    n = sum(crack(t, 0.9 + 0.7 * i) for i in range(5)) / 5
    up = n * (1 - crack(t, 6.4, 0.06))
    rot(p, "head", -4 * up, 0, 13 * up)
    rot(p, "neck", -5 * up, 0, 3 * up)
    rot(p, "chest", -2.5 * up, 0, 0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 1.0 * up + 0.5 * up * loop_noise(t, 8.0, 40 + i, (17, 23, 37)), 0)
    fall = settle(t, 6.5, 1.0, 5.0, 7.0)
    rot(p, "neck", 4 * fall, 0, -3 * fall)
    return merge(p, tremor(t, 2.4 + 1.6 * up, 29))


# ---------------------------------------------------------------- walk
THIGH, SHIN = 12.0, 11.0
HIP = 21.0  # the hips ride 2 px low (a set, braced gait), so the leg reaches its whole stride


def walk(t, L=2.4):
    """Two strides. Each: the leg reaches out slowly ahead (the First's reach), the opposite arm reaches with it, then
    the body arrives over it in one crack and stops dead, the plates jolting. Its upper body never sways."""
    p = merge(STANCE)
    u = (t / L) % 1.0
    for side, off in (("right", 0.0), ("left", 0.5)):
        f, up, g = foot_path(u + off, 20.0, stance=0.55, lift=3.0)
        th, sh = leg_ik(f, up, HIP, THIGH, SHIN)
        rot(p, "thigh_" + side, th, 0, 0)
        rot(p, "shin_" + side, sh, 0, 0)
        rot(p, "foot_" + side, -(th + sh) * 0.9, 0, 0)
    # the crack: the body follows each stride in a snap (twice a cycle)
    k = 0.0
    for c0 in (0.15, 0.65):
        k += crack(u, c0) - (1 if u >= c0 else 0)
    jolt = settle(u % 0.5, 0.15, 1.0, 6.0, 18.0)
    pos(p, "pelvis", 0, -2.0, 0)
    step = math.sin(TAU * (u - 0.02))  # which leg is ahead: the shoulders square off against it, set hard at each arrival
    pos(p, "torso", 0, -0.9 * jolt, 0)
    rot(p, "torso", 3.0 + 6.0 * jolt, 5 * step, 2.5 * step)
    rot(p, "chest", 3.0 * jolt, 4 * step, -2.0 * step)
    rot(p, "head", -5.0 * jolt, -6 * step, 0)
    sw = math.sin(TAU * (u + 0.05))
    rot(p, "upper_arm_left", 26 * sw, 0, 0)
    rot(p, "forearm_left", -6 - 6 * max(0, sw), 0, 0)
    rot(p, "upper_arm_right", -11 * sw + 5 * jolt, 0, 0)  # the slab hardly swings
    for i, b in enumerate(PLATES):
        rot(p, b, 4.0 * jolt * (1 if i % 2 else -1), 0, 0)
    return p


# ---------------------------------------------------------------- the blink
# Each plate's swing when it opens (rotation about its hinge, in JSON degrees; signs checked with animcheck.Rig: the
# chest plates' inner edges come forward, the back plate lifts back, the hip/shin/tabard plates lift forward, the
# pauldrons lift outward) and a push off the frame (model px).
OPEN = {
    "plate_chest_left": ([0, -68, 0], [0.6, 0, -0.8]),
    "plate_chest_right": ([0, 68, 0], [-0.6, 0, -0.8]),
    "plate_back": ([55, 0, 0], [0, 0.6, 0.8]),
    "plate_shoulder_left": ([0, 0, -40], [0.8, 1.2, 0]),
    "plate_shoulder_right": ([0, 0, 40], [-0.8, 1.2, 0]),
    "plate_hip_left": ([-48, 0, 0], [0, 0, -0.5]),
    "plate_hip_right": ([-48, 0, 0], [0, 0, -0.5]),
    "plate_shin_left": ([-40, 0, 0], [0, 0, -0.4]),
    "plate_shin_right": ([-40, 0, 0], [0, 0, -0.4]),
    "plate_tabard": ([-42, 0, 0], [0, 0, -0.6]),
    "plate_head": ([-22, 0, 0], [0, 3.0, 1.0]),
}


def plates_open(k):
    p = {}
    for b, (r, q) in OPEN.items():
        rot(p, b, *[k * x for x in r])
        pos(p, b, *[k * x for x in q])
    if k:
        for g in GLOWS:
            scl(p, g, 1 + 0.12 * k, 1 + 0.08 * k, 1 + 0.12 * k)
    return p


def windup(t):
    """Before it blinks: the seams part a crack and the violet leaks out; the frame shudders."""
    p = merge(STANCE, plates_open(0.3 + 0.12 * math.sin(TAU * t / 0.4)))
    rot(p, "torso", 0, 0, 3.0 * math.sin(TAU * t / 0.1))
    rot(p, "upper_arm_left", -6, 0, -6)
    return merge(p, tremor(t, 2.5, 21, 0.4))


def blink_out(t):
    """It goes: the frame thins to a line from the body outward, limbs last."""
    p = merge(STANCE, plates_open(0.25))
    k = sst(0.0, 0.3, t)
    scl(p, "torso", 1 - 0.95 * k, 1 + 0.2 * k, 1 - 0.95 * k)
    scl(p, "pelvis", 1 - 0.9 * k, 1, 1 - 0.9 * k)
    kl = sst(0.1, 0.3, t)
    for s in ("right", "left"):
        scl(p, "upper_arm_" + s, 1 - 0.95 * kl, 1 + 0.4 * kl, 1 - 0.95 * kl)
        scl(p, "thigh_" + s, 1 - 0.95 * kl, 1, 1 - 0.95 * kl)
    return p


def arrive_clip(t):
    """Limbs first: long arms and legs are there before the body, stretched out toward where it lands; then the body
    arrives in one crack, and the plates stand open."""
    p = merge(STANCE)
    body = crack(t, 0.32, 0.05, 1.6)
    limbs = sst(0.0, 0.2, t)
    reach = 1 - body
    scl(p, "torso", 0.05 + 0.95 * body, 1, 0.05 + 0.95 * body)
    scl(p, "pelvis", 0.1 + 0.9 * body, 1, 0.1 + 0.9 * body)
    for s, sg in (("right", -1), ("left", 1)):
        scl(p, "upper_arm_" + s, limbs, limbs * (1 + 0.5 * reach), limbs)
        scl(p, "forearm_" + s, 1, 1 + 0.4 * reach, 1)
        rot(p, "upper_arm_" + s, -60 * reach, 0, -sg * 25 * reach)
        scl(p, "thigh_" + s, limbs, limbs * (1 + 0.15 * reach), limbs)
        rot(p, "thigh_" + s, 0, 0, -sg * 10 * reach)
    return merge(p, plates_open(sst(0.3, 0.5, t)))


def open_pose(t, L=1.5):
    """Open: every plate stands off its frame on the violet; arms held wide, the body shaking with it."""
    p = merge(STANCE, plates_open(1.0))
    rot(p, "upper_arm_left", -8, 0, -14)
    rot(p, "upper_arm_right", -8, 0, 12)
    rot(p, "chest", -4, 0, 0)
    heave = math.sin(TAU * t / L)
    rot(p, "torso", 1.2 * math.sin(TAU * t / 0.25) + 4 * heave, 0, 1.0 * math.sin(TAU * t / 0.3))
    rot(p, "upper_arm_left", 0, 0, -9 * heave)
    rot(p, "upper_arm_right", 0, 0, 9 * heave)
    return merge(p, tremor(t, 4.0, 31, 1.5))


def attack(t):
    """The slab: the plates shut with a crack, it screws itself back over its right leg and the slab arm comes up stiff
    over its shoulder and hangs there, trembling harder and harder, the left arm out at whoever it means; the left foot
    lifts, stamps down ahead, and all of it goes over after the slab, which drives into the floor in front of it. There
    it stands bent double, then wrenches itself straight. The blow lands where custodian.swingWindup (16 ticks) says:
    0.62 s, after the 3 ticks the game takes to blend into the clip and the one or two before it is seen to begin."""
    p = merge(STANCE)
    wind = crack(t, 0.05, 0.14) * (1 - sst(0.55, 0.62, t))
    up = crack(t, 1.02, 0.2, 0.7)
    blow = crack(t, 0.56, 0.0, 0.35) * (1 - up)
    jar = settle(t, 0.62, 1.0, 8.0, 11.0)  # the floor hits back
    pos(p, "pelvis", 0, -1.6 * wind - 8.0 * blow + 1.0 * jar, 2.6 * wind - 6.0 * blow)
    hip = HIP + 2 - 1.6 * wind - 8.0 * blow + 1.0 * jar
    knee = window(t, 0.35, 0.51, 0.53, 0.62)
    for side, fwd, lift in (("left", 2.0 * wind + 15.0 * sst(0.48, 0.62, t) * (1 - up), 8.0 * knee + 3.0 * window(t, 1.04, 1.1, 1.12, 1.22)), ("right", 3.0 * wind - 9.0 * blow, 0.0)):
        th, sh = leg_ik(fwd, lift, hip, THIGH, SHIN)
        rot(p, "thigh_" + side, th, 0, 0)
        rot(p, "shin_" + side, sh, 0, 0)
        rot(p, "foot_" + side, -(th + sh), 0, 0)
    rot(p, "torso", -9 * wind + 30 * blow - 4 * jar, 16 * wind - 12 * blow, 0)
    rot(p, "chest", -7 * wind + 20 * blow - 3 * jar, 18 * wind - 14 * blow, -5 * wind)
    rot(p, "neck", 6 * wind - 12 * blow, -14 * wind + 10 * blow, 0)
    rot(p, "head", 6 * wind - 16 * blow + 8 * jar, -18 * wind + 12 * blow, 0)
    rot(p, "upper_arm_right", -160 * wind - 78 * blow - 5 * jar, 0, 18 * wind - 8 * blow)
    rot(p, "forearm_right", -34 * wind + 8 * blow, 0, 0)
    rot(p, "upper_arm_left", -62 * wind + 44 * blow, 0, -14 * wind - 34 * blow)
    rot(p, "forearm_left", -10 * wind - 26 * blow, 0, 0)
    for i, b in enumerate(PLATES):
        rot(p, b, 9.0 * jar * (1 if i % 2 else -1), 0, 0)
    return merge(p, tremor(t, 3.5 * wind * sst(0.2, 0.56, t) + 1.5 * blow, 41))


def hurt(t):
    """A hit: the frame takes it stiffly, rocking back as one piece; the plates rattle."""
    p = merge(STANCE)
    h = settle(t, 0.0, 1.0, 5.0, 9.0)
    rot(p, "torso", -15 * h, 7 * h, 7 * h)
    rot(p, "head", 9 * settle(t, 0.05, 1.0, 5.0, 9.0), 0, 0)
    rot(p, "upper_arm_left", 24 * h, 0, -22 * h)
    rot(p, "upper_arm_right", 14 * h, 0, 14 * h)
    return merge(p, tremor(t, 7.0 * math.exp(-6 * t), 51))


def wake(t):
    """Somebody is in its room. It hangs in its stance, then something draws breath under the stone: the plates part a
    finger's breadth on the violet, the shoulders sink, and joint by joint it cracks loose (0.45, 0.8, 1.1 s), the tipped
    head last; at 1.35 it stands braced on both feet with its slab off the floor and its plates snap shut. The clip's end
    is the custodian.wakeTicks (32) it is given."""
    p = merge(STANCE)
    draw = sst(0.0, 0.5, t) * (1 - crack(t, 1.35))
    a, b, c, up = crack(t, 0.45), crack(t, 0.8), crack(t, 1.1), crack(t, 1.35)
    jar = settle(t, 1.38, 1.0, 5.0, 9.0)
    p = merge(p, plates_open(0.32 * draw + 0.1 * draw * math.sin(TAU * t / 0.2)))
    rot(p, "torso", 9 * draw + 4 * a * (1 - up) - 5 * up + 3 * jar, 4 * (a - b), -5 * a * (1 - c) + 3 * b * (1 - up))
    rot(p, "chest", 8 * draw - 5 * up, 5 * (b - c), 4 * b * (1 - up))
    rot(p, "neck", 10 * draw * (1 - c) - 5 * up, 0, 6 * a * (1 - c))
    rot(p, "head", 12 * draw * (1 - c) - 6 * up, 10 * a * (1 - b) - 8 * b * (1 - c), 14 * c)
    rot(p, "upper_arm_left", 8 * draw - 14 * up, 0, -6 * a - 8 * up)
    rot(p, "forearm_left", -12 * a - 22 * up, 0, 0)
    rot(p, "hand_left", -14 * b + 26 * up, 0, 0)
    rot(p, "upper_arm_right", 6 * draw - 16 * b - 12 * up + 5 * jar, 0, 5 * up)
    rot(p, "forearm_right", -8 * b - 18 * up, 0, 0)
    dip = 1.2 * draw + 1.6 * up + 1.2 * max(0.0, jar)
    pos(p, "pelvis", 0, -dip, 0)
    for side, fwd in (("left", 3.0 * up), ("right", -3.0 * up)):  # it braces: a foot forward, a foot back
        th, sh = leg_ik(fwd, 1.6 * window(t, 1.28, 1.32, 1.34, 1.38), HIP + 2 - dip, THIGH, SHIN)
        rot(p, "thigh_" + side, th, 0, 0)
        rot(p, "shin_" + side, sh, 0, 0)
        rot(p, "foot_" + side, -(th + sh), 0, 0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 1.6 * draw + (1.2 - 0.2 * i) * settle(t, 1.38 + 0.03 * i, 1.0, 5.0, 5.0), 0)
    return merge(p, tremor(t, 1.0 + 3.0 * draw + 5.0 * window(t, 1.34, 1.36, 1.44, 1.6), 71))


# When its plates go, in the game (custodian/Custodian.tickDeath): from the 8th tick, one every 5.
DROPS = [0.4 + 0.25 * i for i in range(11)]


def death(t):
    """Death (4.5 s, Custodian.DEATH_TICKS). Its plates are let go one by one (the game drops them, and the light pours
    out of the gaps): each leaves with a wrench of the whole frame, which grows softer as less stone holds it. From 1.8 s
    its knees give, and at 2.5 it is down on both, bowed over the slab like one of its own before a well. There it stays
    a moment, lighter than it ever stood; and from 3.5 the stone that is left lets go of itself: the slab arm drops off
    the shoulder, the other after it, the back folds, the head rolls."""
    p = merge(STANCE)
    hit = settle(t, 0.0, 1.0, 4.0, 6.0)
    soft = sst(0.4, 3.0, t)
    for i, at in enumerate(DROPS):
        w = settle(t, at, 1.0, 4.5, 9.0) * (1 - 0.65 * i / len(DROPS))
        s = 1 if i % 2 else -1
        rot(p, "torso", -5 * w, 7 * s * w, 4 * s * w)
        rot(p, "chest", 0, 5 * s * w, 3 * s * w)
        rot(p, "head", 6 * w, -6 * s * w, 0)
        rot(p, "upper_arm_left", 10 * w, 0, -8 * w)
        rot(p, "upper_arm_right", 6 * w, 0, 6 * w)
    rot(p, "torso", -10 * hit, 0, 0)
    kneel = sst(1.8, 2.5, t) ** 1.4
    land = settle(t, 2.5, 1.0, 5.0, 8.0)
    apart = sst(3.5, 4.4, t)
    # on both knees: the shins lie back along the floor
    hip = HIP + 2 - 10.4 * kneel - 0.6 * max(0.0, land)
    pos(p, "pelvis", 0, -10.4 * kneel - 0.6 * max(0.0, land), 2.0 * kneel)
    for side, late in (("left", 0.0), ("right", 0.12)):
        k = sst(1.8 + late, 2.5, t) ** 1.4
        rot(p, "thigh_" + side, -14 * math.sin(math.pi * min(1.0, k)) - 6 * k, 0, (3 if side == "left" else -3) * k)
        rot(p, "shin_" + side, 92 * k + 12 * math.sin(math.pi * min(1.0, k)), 0, 0)
        rot(p, "foot_" + side, -30 * k + 60 * k, 0, 0)
    bow = 20 * soft + 14 * kneel + 5 * land
    rot(p, "torso", 0.5 * bow, 0, 0)
    rot(p, "chest", 0.55 * bow, 0, 0)
    rot(p, "neck", 10 * soft + 6 * kneel, 0, 0)
    rot(p, "head", 14 * soft + 6 * kneel - 5 * land, 0, 0)
    for s, sg in (("right", 1), ("left", -1)):  # the arms hang plumb from the bowed shoulders
        rot(p, "upper_arm_" + s, -0.8 * bow - 6 * kneel, 0, sg * 5 * kneel)
        rot(p, "forearm_" + s, -14 * kneel, 0, 0)
    # apart: from the shoulders down, each piece falling faster as it goes
    a = sst(3.5, 3.85, t) ** 2
    b = sst(3.65, 4.05, t) ** 2
    c = sst(3.8, 4.25, t) ** 2
    d = sst(3.95, 4.4, t) ** 2
    pos(p, "upper_arm_right", -3.0 * a, -11.0 * a, -5.0 * a)
    rot(p, "upper_arm_right", 30 * a, 0, 58 * a)
    pos(p, "upper_arm_left", 3.5 * b, -11.0 * b, -4.0 * b)
    rot(p, "upper_arm_left", 20 * b, 0, -64 * b)
    rot(p, "torso", 34 * c, 0, 0)
    pos(p, "torso", 0, -5.5 * d, 1.0 * d)
    rot(p, "chest", 30 * c, 5 * c, 6 * c)
    pos(p, "chest", 0, -1.5 * d, -2.0 * d)
    pos(p, "head", 1.5 * d, -3.0 * d, -4.5 * d)
    rot(p, "head", 40 * d, 20 * d, 34 * d)
    pos(p, "pelvis", 0, -4.0 * d, 0)
    for i, h in enumerate(HALOS):  # the crown goes last, a shard at a time, straight down
        k = sst(3.6 + 0.12 * i, 4.0 + 0.12 * i, t) ** 2
        pos(p, h, (1 if i % 2 else -1) * 3.0 * k, 1.5 * soft * (1 - k) - 12.0 * k, 0)
    return merge(p, tremor(t, 3.0 * math.exp(-3 * t) + 1.6 * soft * (1 - apart), 61))


def main():
    path = os.path.join(ROOT, M + ".animation.json")
    if not os.path.exists(path):
        with open(path, "w") as f:
            json.dump({"format_version": "1.8.0", "animations": {}, "geckolib_format_version": 2}, f)
    c = {}
    c["idle"] = clip(6.0, idle, fps=20)
    c["idle_watched"] = clip(4.0, idle_watched, fps=20)
    c["idle_tend"] = clip(7.5, idle_tend, loop=False, fps=20)
    c["idle_window"] = clip(8.0, idle_window, loop=False, fps=20)
    c["idle_crown"] = clip(8.0, idle_crown, loop=False, fps=20)
    c["idle_slab"] = clip(8.0, idle_slab, loop=False, fps=20)
    c["idle_remember"] = clip(8.0, idle_remember, loop=False, fps=20)
    c["watched_strain"] = clip(8.0, watched_strain, loop=False, fps=20)
    c["watched_level"] = clip(8.0, watched_level, loop=False, fps=20)
    c["walk"] = clip(2.4, walk, steps=48)
    c["windup"] = clip(0.4, windup, fps=40)
    c["blink_out"] = clip(0.3, blink_out, loop="hold", fps=40)
    c["arrive"] = clip(0.75, arrive_clip, loop=False, fps=40)
    c["open"] = clip(1.5, open_pose, fps=20)
    c["attack"] = clip(1.5, attack, loop=False, fps=30)
    c["hurt"] = clip(0.5, hurt, loop=False, fps=40)
    c["wake"] = clip(1.6, wake, loop="hold", fps=30)
    c["death"] = clip(4.5, death, loop="hold", fps=20)
    only = sys.argv[1:]  # names of clips: write these and leave the rest of the file alone
    if only:
        c = {n: cl for n, cl in c.items() if n in only}
    for n, cl in c.items():
        check_loop(n, cl, tol=0.3)
    write(M, c)


if __name__ == "__main__":
    main()
