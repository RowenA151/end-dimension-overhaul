#!/usr/bin/env python3
"""Two clips for every walker that had nothing for them (anim/GaitController plays them over its walk and its idles):

fall    off the ground: dropped, lifted by a gravity beam or a Puffwisp, hung from a lead. Legs come up and tread at
        nothing, arms go out, the head looks down at where the ground went.
paddle  in water or void tears: low in it with its head up, legs or arms pulling in turn.

Usage: python3 scripts/models/edge_clips.py [model ...]     (run it after a creature's own script)
Both start from the creature's idle stance. Signs: a hanging limb swings forward on -X; a limb out to the left rises and a
left arm goes out on -Z, the right one on +Z.
"""
import math
import sys

import posekit as pk
from animlib import TAU, base_of, write
from posekit import pos, rot

SIDE = {"l": 1, "r": -1}


def beat(t, period, lag=0.0):
    return math.sin(TAU * (t / period - lag))


def pull(t, period, lag=0.0):
    """A paddle stroke, -1 (reached forward) to 1 (pulled back): a quick pull, a slow way forward."""
    return math.sin(TAU * (t / period - lag) + 0.6 * math.sin(TAU * (t / period - lag)))


def biped(p, t, clip, head="head", trunk="torso", held=()):
    """Tall ones. `held`: arms with something in the hand, which move little."""
    arms = [("left", 1, 0.0), ("right", -1, 0.5)]
    if clip == "fall":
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
    if clip == "fall":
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
    if clip == "fall":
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
    "scutter": lambda p, t, c: bugs(p, t, c, "body", None, SMALL),
    "knucklebone": lambda p, t, c: bugs(p, t, c, "body", "head", SMALL, 24.0),
    "seam_crawler": crawler(3, 3, "body"),
    "chainbound_crawler": crawler(3, 3, "body"),
    "chime_crawler": crawler(3, 3, "body"),
    "chorus_crawler": crawler(7, 2, "body"),
}
LENGTH = {"fall": {"biped": 1.8, "legs": 1.6, "bugs": 1.2, "soft": 1.4}, "paddle": {"biped": 1.2, "legs": 1.0, "bugs": 0.9, "soft": 1.6}}
KIND = {m: "biped" for m in ("stilled", "wick", "custodian", "peeled", "the_first")}
KIND.update({m: "legs" for m in ("yoked", "shellward", "end_brewer", "ingestor", "shardmole")}, shellless_shulker="soft")


def main(models):
    for m in models:
        idle, stance = base_of(m, "idle"), {}
        for bone, ch in idle.tracks:
            stance.setdefault(bone, {})[ch] = idle.at(bone, ch, 0.0)

        def frame(t, clip, m=m):
            p = pk.merge(stance)
            MODELS[m](p, t, clip)
            return p
        clips = {}
        for c in ("fall", "paddle"):
            L = LENGTH[c][KIND.get(m, "bugs")]
            clips[c] = pk.clip(L, lambda t, c=c: frame(t, c), fps=20)
            pk.check_loop("%s %s" % (m, c), clips[c])
        write(m, clips)


if __name__ == "__main__":
    main(sys.argv[1:] or MODELS)
