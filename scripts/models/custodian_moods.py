#!/usr/bin/env python3
"""The Custodian's small moments: perk, look_up and greet, over the first pose of its idle (moments.Moments). As in
custodian_anims.py, every move is held and then snaps into place with a jolt through its plates; its neck is set, so it
looks with its whole frame. Its feet stay where they stand.

Run after custodian_anims.py:  python3 scripts/models/custodian_moods.py
"""
from animlib import write
from custodian_anims import HALOS, PLATES, crack
from followers import follow
from moments import Moments, snap
from posekit import pos, rot, settle, sst

M = "custodian"
SIDES = (("right", 1), ("left", -1))


def jolt(p, t, t0, amp=1.0):
    """What every stop sends up through it: plates ticking against each other, the halo shards jumping."""
    j = settle(t, t0, amp, 8.0, 15.0)
    for i, b in enumerate(PLATES):
        rot(p, b, 3.2 * j * (1 if i % 2 else -1), 0, 1.6 * j)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 0.9 * settle(t, t0 + 0.015 * i, amp, 6.0, 10.0), 0)
    return p


def ajar(p, w):
    """Its plates stood off it, the violet under them showing (as in its `open` clip, less far)."""
    for b in PLATES:
        out = 9.0 if "shin" in b or "hip" in b or "tabard" in b else 6.0
        rot(p, b, (-out if b not in ("plate_back", "plate_head") else out) * w, 0, 0)
    return p


def perk(t):
    """A sound in its halls: the whole of it cracks round toward it at once and locks, every plate a finger's breadth
    off the stone and staying there; then it grinds back."""
    p = {}
    a = snap(t, 0.03, 0.055, 0.22) * (1 - sst(0.42, 0.58, t))
    c = snap(t, 0.05, 0.06, 0.2) * (1 - sst(0.4, 0.58, t))
    rot(p, "neck", -7 * a, -20 * a, 0)
    rot(p, "head", -6 * a, -4 * a, 9 * a)
    rot(p, "chest", -5 * c, -13 * c, 0)
    rot(p, "torso", -3 * c, -8 * c, 0)
    pos(p, "torso", 0, 0.5 * c, 0)
    rot(p, "upper_arm_left", 12 * c, 0, -12 * c)
    rot(p, "forearm_left", -26 * c, 0, 0)
    rot(p, "hand_left", -20 * a, 0, 0)
    rot(p, "upper_arm_right", -9 * c, 0, 4 * c)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 1.6 * snap(t, 0.04 + 0.012 * i, 0.06) * (1 - sst(0.4, 0.58, t)), 0)
    return jolt(ajar(p, 0.7 * c), t, 0.1, 0.6)


def look_up(t):
    """Something over the roof: its knees give a hand's breadth and it leans its whole frame back in three cracks until
    its set face points at the sky, turns under what passes in three more, and comes level."""
    p = {}
    down = crack(t, 0.05, 0.12) * (1 - crack(t, 2.12, 0.14))
    back = (crack(t, 0.12) + crack(t, 0.32) + crack(t, 0.5)) / 3 * (1 - (crack(t, 1.95) + crack(t, 2.1) + crack(t, 2.25)) / 3)
    way = (crack(t, 0.36) - crack(t, 0.86) - crack(t, 1.2) - crack(t, 1.55) + 2 * crack(t, 1.95)) / 1.0
    pos(p, "pelvis", 0, -1.7 * down, -0.9 * back)
    rot(p, "pelvis", -4 * back, 0, 0)
    rot(p, "torso", -15 * back, 6 * way, 0)
    rot(p, "chest", -15 * back, 7 * way, 0)
    rot(p, "neck", -13 * back, 6 * way, 0)
    rot(p, "head", -10 * back, 0, 0)
    rot(p, "halo", 16 * back, 0, 0)
    rot(p, "tabard_front", -9 * back, 0, 0)
    rot(p, "tabard_back", 9 * back, 0, 0)
    for side, s in SIDES:  # the arms hang from the leaning shoulders, the slab the heavier
        rot(p, "upper_arm_" + side, (31 if s > 0 else 24) * back, 0, s * 4 * back)
        rot(p, "forearm_" + side, (-4 if s > 0 else -12) * back, 0, 0)
    for t0, a in ((0.18, 0.5), (0.38, 0.6), (0.92, 0.7), (1.26, 0.7), (1.61, 0.7), (2.34, 0.8)):
        jolt(p, t, t0, a)
    return p


def greet(t):
    """The old salute, as much of it as is left: the slab arm swings up across its chest and stops, it bows over it in
    one crack, and its plates open and close in a ripple from its shins to its crown; then the slab drops back."""
    p = {}
    arm = crack(t, 0.08, 0.09) * (1 - crack(t, 0.86, 0.16))
    bow = crack(t, 0.32, 0.05) * (1 - crack(t, 0.78, 0.12))
    rot(p, "upper_arm_right", -46 * arm, 0, -6 * arm)
    rot(p, "forearm_right", -72 * arm, -62 * arm, 0)
    rot(p, "upper_arm_left", 16 * arm, 0, -10 * arm)
    rot(p, "forearm_left", -14 * arm, 0, 0)
    rot(p, "pelvis", 3 * bow, 0, 0)
    pos(p, "pelvis", 0, -0.9 * bow, 0.8 * bow)
    rot(p, "torso", 14 * bow - 4 * arm, -6 * arm, 0)
    rot(p, "chest", 13 * bow - 3 * arm, -6 * arm, 0)
    rot(p, "neck", 9 * bow, 0, 0)
    rot(p, "tabard_back", -10 * bow, 0, 0)
    rot(p, "tabard_front", -20 * bow, 0, 0)
    for i, b in enumerate(PLATES):
        t0 = 0.4 + 0.025 * i
        w = snap(t, t0, 0.05, 0.2) * (1 - sst(t0 + 0.1, t0 + 0.22, t))
        rot(p, b, (-15 if b not in ("plate_back", "plate_head") else 13) * w, 0, 0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 2.2 * snap(t, 0.6 + 0.03 * i, 0.06) * (1 - sst(0.8, 1.0, t)), 0)
    for t0, a in ((0.17, 0.8), (0.37, 1.0), (1.02, 1.0)):
        jolt(p, t, t0, a)
    return p


def loose_parts():
    """The finer parts of custodian.py in every clip (followers.py). The set stone jerks; what hangs from it does not, and
    swings on after each jerk. Looked at, even the loose pieces round it all but stop."""
    calm = lambda p: 0.12 if p.name == "idle_watched" or p.name.startswith("watched_") else 1.0
    hips = lambda p, lag: [a + b for a, b in zip(p.trail("root", lag), p.trail("pelvis", lag))]
    chest = lambda p, lag: [a + b + c for a, b, c in zip(hips(p, lag), p.trail("torso", lag), p.trail("chest", lag))]
    rules = {}
    for k in range(3):
        for j, part in enumerate("ab"):
            lag = 0.14 + 0.13 * j + 0.02 * k
            rules["strip_%d_%s" % (k + 1, part)] = lambda p, lag=lag, k=k, j=j: [
                max(-3.0, 1.3 * hips(p, lag)[0] + (0.16 - 0.05 * j) * max(0.0, p("thigh_left")[0], p("thigh_right")[0]) + 2 + (2 + 2 * j) * calm(p) * p.wave(0.25, 0.8 * k - 1.2 * j)),
                0, 1.5 * hips(p, lag)[2] + (1.5 + 2 * j) * calm(p) * p.wave(0.25, 1.3 * k - j)]
        rules["finger_%d" % (k + 1)] = lambda p, k=k: [min(30.0, 0.5 * abs(p.trail("forearm_left", 0.12)[0]) + 0.35 * abs(p.trail("upper_arm_left", 0.12)[0])) + 4 * calm(p) * p.wave(0.2, -0.8 * k), 0, 0]
        rules["finger_%d_tip" % (k + 1)] = lambda p, k=k: [min(40.0, 0.7 * abs(p.trail("forearm_left", 0.16)[0]) + 0.5 * abs(p.trail("upper_arm_left", 0.16)[0])) + 9 * calm(p) * max(0.0, p.wave(0.2, -0.8 * k - 0.5)), 0, 0]
    for k in range(2):
        rules["tassel_%d" % (k + 1)] = lambda p, k=k: [min(2.0, 2.0 * hips(p, 0.16)[0] - 0.4 * abs(p("thigh_right" if k == 0 else "thigh_left")[0]) + 2 * calm(p) * p.wave(0.25, k)), 0, 2.0 * hips(p, 0.16)[2] + 3 * calm(p) * p.wave(0.25, 1.4 * k)]
    for k in range(7):
        arm = k < 2
        def shard(p, k=k, arm=arm):
            pull = [0.9 * x for x in (p.trail("forearm_right", 0.3) if arm else chest(p, 0.3 + 0.03 * k))]
            hang, fall = calm(p), [0.0] * 3
            if p.name == "death":  # what held them up is gone: they drop straight down and lie there
                since = max(0.0, p.t - 0.3 - 0.12 * k)
                hang = max(0.0, 1 - 3 * since)
                fall = p.fallen("shard_%d" % (k + 1), 0.5 * 160 * since ** 2, 0.8)
                pull = [hang * x for x in pull]
            at = [1.1 * hang * p.wave(0.2, 1.9 * k) + 0.14 * pull[2], 1.5 * hang * p.wave(0.2, 1.3 * k), 1.1 * hang * p.wave(0.2, 1.9 * k + 1.57) - 0.14 * pull[0]]
            return {"position": [a + b for a, b in zip(at, fall)],
                    "rotation": [18 * hang * p.wave(0.2, k) + pull[0], 26 * hang * p.wave(0.2, 0.7 * k) + pull[1], 14 * hang * p.wave(0.2, 2.1 * k) + pull[2]]}
        rules["shard_%d" % (k + 1)] = shard
    return rules


if __name__ == "__main__":
    m = Moments(M, "idle", legs=[[("thigh_" + side, (0, 2)), ("shin_" + side, (0,)), ("foot_" + side, (0, 1, 2))] for side, _ in SIDES])
    write(M, {"perk": m.once(0.6, perk, fps=50), "look_up": m.once(2.5, look_up, fps=32), "greet": m.once(1.2, greet, fps=40)})
    follow(M, loose_parts(), rest="idle")
