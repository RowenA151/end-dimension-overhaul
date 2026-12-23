#!/usr/bin/env python3
"""Clips for where a walker's legs find no ground, or find it hard (anim/GaitController plays them over its walk and idles):

fall    off the ground: dropped, lifted by a gravity beam or a Puffwisp, hung from a lead. Legs come up and tread at
        nothing, arms go out, the head looks down at where the ground went.
paddle  in water or void tears: low in it with its head up, legs or arms pulling in turn.
reel    a blow lifts it off its feet: the head snaps forward, the body bends back under it, limbs trail (held till it lands).
land    after a fall: the legs give, the body sinks and comes up again; whatever its legs do, its lowest part stays on the ground.

Usage: python3 scripts/models/edge_clips.py [model ...]     (run it after a creature's own script)
All start from the creature's idle stance. Signs: a hanging limb swings forward on -X; a limb out to the left rises and a
left arm goes out on -Z, the right one on +Z.
"""
import math
import sys

import numpy as np

import animcheck
import posekit as pk
from animlib import TAU, base_of, write
from posekit import pos, rot

SIDE = {"l": 1, "r": -1}


def beat(t, period, lag=0.0):
    return math.sin(TAU * (t / period - lag))


def pull(t, period, lag=0.0):
    """A paddle stroke, -1 (reached forward) to 1 (pulled back): a quick pull, a slow way forward."""
    return math.sin(TAU * (t / period - lag) + 0.6 * math.sin(TAU * (t / period - lag)))


def thrown(t):
    """(how far it is bent back, how far the head still hangs forward): the head is late, then goes back past the body."""
    return pk.arrive(t, 0.0, 0.12, 0.18, 2.2, 6), pk.window(t, 0.0, 0.07, 0.1, 0.28)


def give(t):
    """How far its legs give under a landing, 0 to 1: at once, then up again a little past standing."""
    return pk.sst(-0.04, 0.09, t) * (1 - pk.arrive(t, 0.13, 0.36, 0.1, 2.4, 9))


def biped(p, t, clip, head="head", trunk="torso", held=()):
    """Tall ones. `held`: arms with something in the hand, which move little."""
    arms = [("left", 1, 0.0), ("right", -1, 0.5)]
    if clip == "reel":
        back, late = thrown(t)
        rot(p, "pelvis", -20 * back, 0, 3 * back)
        rot(p, trunk, -13 * back, 4 * back, 0)
        rot(p, head, 30 * late - 9 * back, -6 * back, 0)
        for s, k, lag in arms:
            w = 0.4 if s in held else 1.0
            rot(p, "upper_arm_" + s, -58 * back * w, 0, -k * 20 * back * w)
            rot(p, "forearm_" + s, -24 * late * w, 0, 0)
            rot(p, "thigh_" + s, (-34 if lag else -20) * back, 0, -k * 4 * back)
            rot(p, "shin_" + s, (30 if lag else 16) * back, 0, 0)
    elif clip == "land":
        g = give(t)
        rot(p, trunk, 20 * g, 0, 0)
        rot(p, head, 10 * pk.window(t, 0.03, 0.12, 0.16, 0.34) - 12 * g, 0, 0)
        for s, k, lag in arms:
            w = 0.4 if s in held else 1.0
            rot(p, "upper_arm_" + s, 16 * g * w, 0, -k * 30 * g * w)
            rot(p, "forearm_" + s, -34 * g * w, 0, 0)
            rot(p, "thigh_" + s, -46 * g, 0, -k * 5 * g)
            rot(p, "shin_" + s, 84 * g, 0, 0)
            rot(p, "foot_" + s, -38 * g, 0, 0)
    elif clip == "fall":
        T = 0.9
        rot(p, "pelvis", 6 + 2 * beat(t, T), 0, 3 * beat(t, 2 * T))
        rot(p, trunk, 5 + 2 * beat(t, T, 0.1), 0, -4 * beat(t, 2 * T, 0.08))
        rot(p, head, 16 + 3 * beat(t, T, 0.2), 0, 3 * beat(t, 2 * T, 0.15))
        for s, k, lag in arms:
            w = 0.35 if s in held else 1.0
            rot(p, "upper_arm_" + s, (-14 + 20 * beat(t, T, lag)) * w, 0, -k * (52 + 9 * beat(t, T, lag + 0.25)) * w)
            rot(p, "forearm_" + s, (-26 + 12 * beat(t, T, lag + 0.15)) * w, 0, 0)
            rot(p, "thigh_" + s, -24 - 24 * beat(t, T, lag), 0, -k * 5)
            rot(p, "shin_" + s, 38 + 20 * beat(t, T, lag + 0.2), 0, 0)
    else:
        T = 1.2
        rot(p, "pelvis", 20, 0, 5 * beat(t, T))
        pos(p, "root", 0, 0.7 * beat(t, T / 2, 0.1), 0)
        rot(p, trunk, 8, 0, -3 * beat(t, T, 0.06))
        rot(p, head, -27 + 2 * beat(t, T / 2), 0, -2 * beat(t, T, 0.05))
        for s, k, lag in arms:
            w = 0.3 if s in held else 1.0
            a = pull(t, T, lag)
            rot(p, "upper_arm_" + s, (-48 + 34 * a) * w, 0, -k * (16 + 12 * max(0.0, beat(t, T, lag + 0.25))) * w)
            rot(p, "forearm_" + s, (-32 + 22 * pull(t, T, lag + 0.08)) * w, 0, 0)
            rot(p, "thigh_" + s, 8 + 22 * beat(t, T / 2, lag), 0, -k * 4)
            rot(p, "shin_" + s, 24 + 18 * beat(t, T / 2, lag + 0.2), 0, 0)


def legs(p, t, clip, body, head, chains, spread=1.0):
    """Ones on legs beneath them. chains: [(bones from the hip out, left 1 / right -1 / middle 0, front 1 / back -1)]."""
    if clip == "reel":
        back, late = thrown(t)
        rot(p, body, -15 * back, 0, 5 * back)
        if head:
            rot(p, head, 26 * late - 8 * back, 0, 0)
        for chain, k, front in chains:
            rot(p, chain[0], (-34 if front > 0 else -16) * spread * back, 0, -k * 12 * spread * back)
            for b in chain[1:]:
                rot(p, b, 22 * spread * back, 0, 0)
    elif clip == "land":
        g = give(t)
        pos(p, body, 0, (-2.2 if len(chains[0][0]) == 1 else 0) * g, 0)
        rot(p, body, 4 * g, 0, 0)
        if head:
            rot(p, head, 15 * pk.window(t, 0.03, 0.12, 0.16, 0.34) - 5 * g, 0, 0)
        for chain, k, front in chains:
            if len(chain) == 1:
                rot(p, chain[0], front * -16 * g, 0, -k * 16 * g)
                continue
            rot(p, chain[0], -30 * spread * g, 0, -k * 12 * spread * g)
            rot(p, chain[1], 30 * spread * g, 0, k * 12 * spread * g)
    elif clip == "fall":
        T = 0.8
        rot(p, body, 5 + 2 * beat(t, T), 0, 5 * beat(t, 2 * T))
        if head:
            rot(p, head, 11 + 3 * beat(t, T, 0.15), 0, 0)
        for i, (chain, k, front) in enumerate(chains):
            lag = 0.27 * i
            rot(p, chain[0], front * -(24 * spread) + 17 * spread * beat(t, T, lag), 0, -k * 15 * spread)
            for j, b in enumerate(chain[1:], 1):
                rot(p, b, 20 * spread + 13 * spread * beat(t, T, lag + 0.16 * j), 0, 0)
    else:
        T = 1.0
        rot(p, body, -5 + 1.5 * beat(t, T / 2), 0, 4 * beat(t, T))
        pos(p, "root", 0, 0.5 * beat(t, T / 2, 0.1), 0)
        if head:
            rot(p, head, -9 + 2 * beat(t, T / 2, 0.1), 0, 0)
        for i, (chain, k, front) in enumerate(chains):
            lag = 0.5 * (i % 2) + 0.12 * (front < 0)
            rot(p, chain[0], 30 * spread * pull(t, T, lag), 0, -k * 6 * spread)
            for j, b in enumerate(chain[1:], 1):
                rot(p, b, 12 * spread - 20 * spread * beat(t, T, lag + 0.25), 0, 0)


def bugs(p, t, clip, body, head, chains, lift=30.0):
    """Ones whose legs stand out to the sides. chains: [(bones from the body out, left 1 / right -1)], front to back, left and right by turns."""
    n = len(chains)
    if clip == "reel":
        back, late = thrown(t)
        rot(p, body, -17 * back, 0, 7 * back)
        if head:
            rot(p, head, 22 * late, 0, 0)
        for i, (chain, k) in enumerate(chains):
            rot(p, chain[0], 0, -k * (16 + 3 * (i // 2)) * back, -k * lift * 0.8 * back)
            for j, b in enumerate(chain[1:], 1):
                rot(p, b, 0, 0, k * lift * 0.9 / j * back)
    elif clip == "land":
        g = give(t)
        rot(p, body, -5 * g, 0, 0)
        if head:
            rot(p, head, 12 * pk.window(t, 0.03, 0.12, 0.16, 0.34) - 6 * g, 0, 0)
        for i, (chain, k) in enumerate(chains):
            rot(p, chain[0], 0, k * (6 if i >= n / 2 else -6) * g, -k * lift * 0.4 * g)
            for j, b in enumerate(chain[1:], 1):
                rot(p, b, 0, 0, k * lift * 0.12 / j * g)
    elif clip == "fall":
        T = 0.6
        rot(p, body, 4 * beat(t, 2 * T), 0, 7 * beat(t, 2 * T, 0.25))
        if head:
            rot(p, head, 8 * beat(t, T), 0, 0)
        for i, (chain, k) in enumerate(chains):
            lag = 0.23 * (i // 2) + 0.5 * (i % 2)
            rot(p, chain[0], 0, 13 * beat(t, T, lag), -k * (lift + 11 * beat(t, T, lag + 0.25)))
            for j, b in enumerate(chain[1:], 1):
                rot(p, b, 0, 0, k * (lift * 0.75 / j + 12 * beat(t, T, lag + 0.2 * j)))
    else:
        T = 0.9
        rot(p, body, -4 + 1.5 * beat(t, T / 2), 3 * beat(t, T), 2.5 * beat(t, T, 0.2))
        pos(p, "root", 0, 0.4 * beat(t, T / 2), 0)
        for i, (chain, k) in enumerate(chains):
            lag = -0.3 * (i // 2) / max(1, n / 6) + 0.5 * (i % 2)
            a = pull(t, T, lag)  # rowing: out and back low, forward high
            rot(p, chain[0], 0, k * 24 * a, -k * (4 + 9 * max(0.0, -beat(t, T, lag + 0.25))))
            for j, b in enumerate(chain[1:], 1):
                rot(p, b, 0, 0, k * (lift * 0.35 / j - 8 * beat(t, T, lag + 0.15 * j)))


def crawler(n_legs, seg, body):
    chains = [(["leg_%s_%d_%d" % (s, i, j) for j in range(1, seg + 1)], k) for i in range(1, n_legs + 1) for s, k in (("left", 1), ("right", -1))]
    return lambda p, t, c: bugs(p, t, c, body, "head", chains)


def shellless(p, t, clip):
    """A soft box with four feet: falling it stretches and its lid lifts; in the water it is a boat, its feet going under it."""
    feet = [("foot_front_left", 1), ("foot_front_right", -1), ("foot_back_left", 1), ("foot_back_right", -1)]
    if clip == "reel":
        back, late = thrown(t)
        rot(p, "body", -18 * back, 0, 6 * back)
        rot(p, "dome", -26 * back + 10 * late, 0, 0)
        rot(p, "tail", -30 * back, 0, 0)
        for f, k in feet:
            rot(p, f, -34 * back, 0, -k * 10 * back)
        return
    if clip == "land":
        g = give(t)
        pk.scl(p, "body", 1 + 0.13 * g, 1 - 0.24 * g, 1 + 0.13 * g)
        rot(p, "dome", -16 * pk.settle(t, 0.08, 1.0, 2.6, 6), 0, 0)
        rot(p, "tail", -20 * pk.settle(t, 0.06, 1.0, 2.2, 5), 0, 0)
        return
    T = 0.7 if clip == "fall" else 0.8
    if clip == "fall":
        pk.scl(p, "body", 0.94, 1.1 + 0.03 * beat(t, T), 0.94)
        rot(p, "body", 4 * beat(t, 2 * T), 0, 6 * beat(t, 2 * T, 0.25))
        rot(p, "dome", -13 - 6 * beat(t, T), 0, 0)
        rot(p, "tail", -28 + 9 * beat(t, T), 10 * beat(t, T, 0.2), 0)
    else:
        rot(p, "body", 3 * beat(t, T, 0.1), 0, 6 * beat(t, 2 * T))
        pos(p, "root", 0, 0.35 * beat(t, T), 0)
        rot(p, "dome", -5 + 2 * beat(t, T, 0.2), 0, 0)
        rot(p, "tail", 6, 26 * beat(t, T), 0)
    for i, (f, k) in enumerate(feet):
        lag = (0, 0.5, 0.6, 0.1)[i]
        rot(p, f, 30 * beat(t, T, lag), 0, -k * (16 if clip == "fall" else 4))
        pos(p, f, 0, -0.5 if clip == "fall" else 0.0, 0.5 * beat(t, T, lag))


def vaulter(p, t, clip):
    """An inchworm: no legs to speak of, so it is all in the bend of its back. (It has a landing of its own.)"""
    fronts, backs = ("seg_f1", "seg_f2", "seg_f3", "head"), ("seg_b1", "seg_b2", "seg_b3", "tail")
    if clip == "reel":
        back, late = thrown(t)
        rot(p, "seg_mid", -10 * back, 0, 8 * back)
        for i, (f, b) in enumerate(zip(fronts, backs)):
            rot(p, f, -13 * back + (18 * late if f == "head" else 0), 0, 0)
            rot(p, b, -9 * back, 0, 0)
    elif clip == "fall":
        T = 0.8
        rot(p, "seg_mid", 5 * beat(t, 2 * T), 0, 8 * beat(t, 2 * T, 0.25))
        for i, (f, b) in enumerate(zip(fronts, backs)):
            rot(p, f, 7 + 8 * beat(t, T, 0.14 * i), 6 * beat(t, 2 * T, 0.12 * i), 0)
            rot(p, b, -7 - 8 * beat(t, T, 0.5 + 0.14 * i), 6 * beat(t, 2 * T, 0.12 * i), 0)
    else:
        T = 1.0
        pos(p, "root", 0, 0.5 * beat(t, T / 2), 0)
        rot(p, "seg_mid", -4, 7 * beat(t, T), 0)
        for i, (f, b) in enumerate(zip(fronts, backs)):  # one bend runs from its head to its tail
            rot(p, f, -4 if i < 3 else 4, 15 * beat(t, T, -0.13 * (i + 1)) * (1 if i < 3 else 0.6), 0)
            rot(p, b, 2, 17 * beat(t, T, 0.13 * (i + 1)), 0)


def frog(p, t, clip):
    """Leaps and swims by its own clips; this is for when it did not mean to leave the ground. (It has a landing of its own.)"""
    if clip == "reel":
        back, late = thrown(t)
        rot(p, "body", -24 * back, 0, 6 * back)
        rot(p, "head", 20 * late, 0, 0)
    else:
        T = 0.7
        rot(p, "body", 8 + 4 * beat(t, T), 0, 7 * beat(t, 2 * T, 0.25))
        rot(p, "head", 8, 0, 0)
    for s, k in (("left", 1), ("right", -1)):
        if clip == "reel":
            rot(p, "arm_" + s, -46 * back, 0, -k * 26 * back)
            rot(p, "thigh_" + s, 26 * back, 0, -k * 10 * back)
            rot(p, "shin_" + s, -22 * back, 0, 0)
        else:
            kick = beat(t, 0.7, 0.5 * (k < 0))
            rot(p, "arm_" + s, 14 * kick, 0, -k * (38 + 8 * kick))
            rot(p, "thigh_" + s, 24 + 14 * kick, 0, -k * 14)
            rot(p, "shin_" + s, -24 - 16 * kick, 0, 0)
            rot(p, "foot_" + s, 16 + 14 * kick, 0, 0)


def overfull(p, t, clip):
    """Legs of one piece under a full bottle; one hand stays on the cork whatever comes."""
    legs(p, t, clip, "body", "head", [(["leg_l"], 1, 1), (["leg_r"], -1, 1), (["leg_b"], 0, -1)], 1.1)
    if clip == "land":
        g = give(t)
        pk.scl(p, "body", 1 + 0.1 * g, 1 - 0.16 * g, 1 + 0.1 * g)
        pos(p, "cork", 0, 2.4 * max(0.0, pk.settle(t, 0.05, 1.0, 2.4, 6)), 0)
        rot(p, "liquid", 7 * pk.settle(t, 0.05, 1.0, 2.6, 5), 0, 0)
    elif clip == "reel":
        back, late = thrown(t)
        rot(p, "liquid", 14 * back, 0, -5 * back)
        rot(p, "arm_down", -40 * back, 0, -18 * back)
        pos(p, "cork", 0, 1.8 * late, 0)
    else:
        T = 0.8 if clip == "fall" else 1.0
        rot(p, "liquid", 5 * beat(t, T, 0.2), 0, -7 * beat(t, 2 * T if clip == "fall" else T, 0.35))
        rot(p, "arm_down", 0, 0, -(24 if clip == "fall" else 12) - 12 * beat(t, T / 2))


SMALL = [(["leg_%d_%s" % (i, s), "shin_%d_%s" % (i, s)], SIDE[s]) for i in range(3) for s in "lr"]
MODELS = {
    "stilled": lambda p, t, c: biped(p, t, c),
    "wick": lambda p, t, c: biped(p, t, c, trunk="spine", held=("right",)),
    "custodian": lambda p, t, c: biped(p, t, c, held=("right",)),
    "peeled": lambda p, t, c: biped(p, t, c),
    "the_first": lambda p, t, c: biped(p, t, c),
    "yoked": lambda p, t, c: legs(p, t, c, "pelvis", "head", [(["upper_arm_left", "forearm_left"], 1, 1), (["upper_arm_right", "forearm_right"], -1, 1),
                                                              (["thigh_left", "shin_left"], 1, -1), (["thigh_right", "shin_right"], -1, -1)], 0.9),
    "shellward": lambda p, t, c: legs(p, t, c, "body", None, [(["leg_" + e, "shin_" + e], SIDE[e[1]], 1 if e[0] == "f" else -1) for e in ("fl", "fr", "bl", "br")]),
    "end_brewer": lambda p, t, c: (legs(p, t, c, "body", "head", [(["leg_front_left"], 1, 1), (["leg_front_right"], -1, 1), (["leg_back"], 0, -1)], 1.1),
                                   [rot(p, "arm_" + s, 0, 0, -k * ((38 if c == "fall" else 14) + 10 * beat(t, 0.4 if c == "fall" else 0.5, 0.5 * (k < 0)))) for s, k in (("left", 1), ("right", -1))]),
    "ingestor": lambda p, t, c: (legs(p, t, c, "body", None, [(["leg_%s" % e, "foot_%s" % e], 1 if e.endswith("left") else -1, 1 if e.startswith("front") else -1)
                                                              for e in ("front_left", "front_right", "back_left", "back_right")], 0.6),
                                 [rot(p, "arm_" + s, 0, 0, -k * ((30 if c == "fall" else 10) + 7 * beat(t, 0.8 if c == "fall" else 1.0, 0.5 * (k < 0)))) for s, k in (("left", 1), ("right", -1))]),
    "shardmole": lambda p, t, c: legs(p, t, c, "body", "head", [(["arm_l"], 1, 1), (["arm_r"], -1, 1), (["hind_l", "foot_l"], 1, -1), (["hind_r", "foot_r"], -1, -1)]),
    "shellless_shulker": shellless,
    "vaulter": vaulter,
    "tear_frog": frog,
    "overfull": overfull,
    "scutter": lambda p, t, c: bugs(p, t, c, "body", None, SMALL),
    "knucklebone": lambda p, t, c: bugs(p, t, c, "body", "head", SMALL, 24.0),
    "seam_crawler": crawler(3, 3, "body"),
    "chainbound_crawler": crawler(3, 3, "body"),
    "chime_crawler": crawler(3, 3, "body"),
    "chorus_crawler": crawler(7, 2, "body"),
}
OWN = {"vaulter": ("land",), "tear_frog": ("land", "paddle")}  # clips a creature's own script makes
LENGTH = {"reel": 0.5, "land": 0.45, "fall": {"biped": 1.8, "legs": 1.6, "bugs": 1.2, "soft": 1.4}, "paddle": {"biped": 1.2, "legs": 1.0, "bugs": 0.9, "soft": 1.6}}
KIND = {m: "biped" for m in ("stilled", "wick", "custodian", "peeled", "the_first")}
KIND.update({m: "legs" for m in ("yoked", "shellward", "end_brewer", "ingestor", "shardmole", "overfull")}, shellless_shulker="soft", vaulter="legs", tear_frog="soft")


def grounded(m, clip, stance):
    """The clip with its root let down, frame by frame, as far as its lowest part would leave the ground it has in its stance."""
    from animlib import Base
    rig, b = animcheck.Rig(m), Base(clip)
    points = {n: animcheck.corners(g) for n, g in rig.bones.items() if g.get("cubes")}
    times = sorted({float(t) for chans in clip["bones"].values() for keys in chans.values() for t in keys})

    def low(t, tracks=b.tracks):
        at = rig.matrices(tracks, t)
        return min(float((at[n] @ pts)[1].min()) for n, pts in points.items() if abs(np.linalg.det(at[n][:3, :3])) > 1e-3)
    floor = low(0.0, Base(stance).tracks)
    keys = {}
    for t in times:
        x, y, z = b.at("root", "position", min(t, b.length - 1e-4))
        keys["%.4f" % t if t else "0.0"] = {"post": {"vector": [round(x, 3), round(y + floor - low(min(t, b.length - 1e-4)), 3), round(z, 3)]}, "lerp_mode": "catmullrom"}
    clip["bones"].setdefault("root", {})["position"] = keys
    return clip


def main(models):
    for m in models:
        idle, stance = base_of(m, "idle"), {}
        bones = set(animcheck.Rig(m).bones)
        for bone, ch in idle.tracks:
            stance.setdefault(bone, {})[ch] = idle.at(bone, ch, 0.0)

        def frame(t, clip, m=m, bones=bones):
            p = pk.merge(stance)
            MODELS[m](p, t, clip)
            return {b: ch for b, ch in p.items() if b in bones}  # the Peeled has no feet
        clips = {}
        for c in ("fall", "paddle", "reel", "land"):
            if c in OWN.get(m, ()):
                continue
            once = c in ("reel", "land")
            clips[c] = pk.clip(LENGTH[c] if once else LENGTH[c][KIND.get(m, "bugs")], lambda t, c=c: frame(t, c), loop="hold" if once else True, fps=40 if once else 20)
            if not once:
                pk.check_loop("%s %s" % (m, c), clips[c])
        if "land" in clips:
            clips["land"] = grounded(m, clips["land"], pk.clip(0.1, lambda t: stance, loop=False))
        write(m, clips)


if __name__ == "__main__":
    main(sys.argv[1:] or MODELS)
