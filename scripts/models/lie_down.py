#!/usr/bin/env python3
"""Makes a dying creature lie on the floor instead of in it: raises the trunk by as much as it sinks, then turns each part
hanging from it (from the shoulder and hip outward) by the least that keeps that part out of the ground. Loose parts that
float by a creature (the Threshold Keeper's keystone) are kept above the ground in every clip.

Usage: python3 scripts/models/lie_down.py            (every creature below; safe to run again, does nothing the second time)
animlib.write runs it for these creatures' own scripts, so a rewritten death comes out right by itself.
"""
import math

import numpy as np

import animcheck
from animlib import Base

FLOOR = -0.35  # px: a little into the ground is a body's weight, not a hole
NEAR = -1.6  # a death that never dips deeper than this is left alone
FPS = 20
# the parts that lie down with the body; everything else that hangs from them gives way
TRUNK = {
    "custodian": ("pelvis", "torso", "chest", "neck", "head", "plate_head", "shoulder_left", "shoulder_right"),
    "yoked": ("pelvis", "chest", "neck", "head"),
    "stilled": ("pelvis", "torso", "chest", "neck", "head", "upper_arm_left"),
    "the_first": ("pelvis", "torso", "chest", "neck", "head"),
    "peeled": ("pelvis", "torso", "neck", "head"),
    "wick": ("pelvis", "spine", "chest", "neck", "head"),
    "shellward": ("body",),
    "end_brewer": ("body",),
}
# end parts no turn can bring out of the ground: they are slid up instead
SLID = {"custodian": ("foot_left", "foot_right"), "the_first": ("foot_left", "foot_right"), "wick": ("lamp_2",), "shellward": ("shard",)}
# parts that hang loose in the air and must stay above the ground in every clip
LOOSE = {"threshold_keeper": ("keystone",)}


def smooth_max(v, reach=2):
    """v, widened by its neighbours so that smoothing never takes it below itself."""
    n = len(v)
    wide = [max(v[max(0, i - reach):i + reach + 1]) for i in range(n)]
    return [sum(wide[max(0, i - reach):i + reach + 1]) / len(wide[max(0, i - reach):i + reach + 1]) for i in range(n)]


def lie_down(model, clip):
    """The death clip with its parts above the floor (a clip that keeps to it already is given back as it is)."""
    rig, base = animcheck.Rig(model), Base(clip)
    trunk, L = TRUNK[model], float(clip["animation_length"])
    n = max(12, math.ceil(L * FPS))
    ts = [L * i / n for i in range(n + 1)]
    points = {b: animcheck.corners(g) for b, g in rig.bones.items() if g.get("cubes")}
    value = {(b, ch): [list(base.at(b, ch, min(t, L - 1e-4))) for t in ts] for b in rig.bones for ch in ("rotation", "position", "scale")}
    changed = set()

    def world(b, i, turn=None):
        rot = value[b, "rotation"][i]
        if turn is not None:
            rot = [a + d for a, d in zip(rot, turn)]
        m = rig.local(b, rot, value[b, "position"][i], value[b, "scale"][i])
        parent = rig.bones[b].get("parent")
        return world(parent, i) @ m if parent else m

    def low(m, b):
        return float((m @ points[b])[1].min()) if abs(np.linalg.det(m[:3, :3])) > 1e-3 else 9.0

    if min(low(world(b, i), b) for b in points for i in range(n + 1)) > NEAR:
        return clip
    lift = [max([0.0] + [FLOOR - low(world(b, i), b) for b in trunk if b in points]) for i in range(n + 1)]
    if max(lift) > 0.05:
        lift = smooth_max(lift)
        for i, up in enumerate(lift):
            value["root", "position"][i][1] += up
        changed.add(("root", "position"))

    def depth(b):
        p = rig.bones[b].get("parent")
        return depth(p) + 1 if p else 0

    for b in sorted(points, key=depth):
        if b in trunk or b == "root" or min(low(world(b, i), b) for i in range(n + 1)) > FLOOR - 0.15:
            continue
        up = [world(rig.bones[b]["parent"], i) for i in range(n + 1)]
        if b in SLID.get(model, ()):
            for i, rise in enumerate(smooth_max([max(0.0, FLOOR - low(world(b, i), b)) for i in range(n + 1)])):
                x, y, z = np.linalg.pinv(up[i][:3, :3]) @ np.array([0, rise, 0])
                value[b, "position"][i] = [value[b, "position"][i][0] - x, value[b, "position"][i][1] + y, value[b, "position"][i][2] + z]
            changed.add((b, "position"))
            continue
        best = None
        for axis in range(3):
            for sign in (1, -1):
                turns = []
                for i in range(n + 1):
                    def at(d):
                        turn = [value[b, "rotation"][i][k] + (sign * d if k == axis else 0) for k in range(3)]
                        return low(up[i] @ rig.local(b, turn, value[b, "position"][i], value[b, "scale"][i]), b)
                    # the least turn that clears the floor, or the one that comes nearest to it
                    heights = [(at(d), d) for d in range(0, 91, 3)]
                    turns.append(next((d for h, d in heights if h >= FLOOR), max((round(h, 1), -d) for h, d in heights)[1] * -1 + 200))
                if best is None or sum(turns) < sum(best[2]):
                    best = (axis, sign, turns)
        axis, sign, turns = best
        for i, d in enumerate(smooth_max([d - 200 if d >= 200 else d for d in turns])):
            value[b, "rotation"][i][axis] += sign * d
        changed.add((b, "rotation"))

    for b, ch in changed:
        clip["bones"].setdefault(b, {})[ch] = {("%.4f" % t if i else "0.0"): {"post": {"vector": [round(x, 2) for x in value[b, ch][i]]}, "lerp_mode": "catmullrom"}
                                               for i, t in enumerate(ts)}
    return clip


def keep_up(model, clip):
    """The clip with the creature's LOOSE parts lifted straight up whenever they would dip into the ground."""
    rig, L = animcheck.Rig(model), float(clip["animation_length"])
    n = max(12, math.ceil(L * FPS))
    ts = [L * i / n for i in range(n + 1)]
    base = Base(clip)
    for b in LOOSE[model]:
        pts, lift, turn = animcheck.corners(rig.bones[b]), [], []
        for t in ts:
            m = rig.matrices(base.tracks, min(t, L - 1e-4))
            shown = abs(np.linalg.det(m[b][:3, :3])) > 1e-3
            lift.append(max(0.0, FLOOR - float((m[b] @ pts)[1].min())) if shown else 0.0)
            turn.append(np.linalg.pinv(m[rig.bones[b]["parent"]][:3, :3]))
        if max(lift) < 0.15 or max(lift) > 16:  # the second: the whole creature is under the ground, coming up or sinking
            continue
        keys = {}
        for i, up in enumerate(smooth_max(lift)):
            if clip.get("loop") is True and i == n:
                keys["%.4f" % ts[i]] = keys["0.0"]
                continue
            x, y, z = turn[i] @ np.array([0, up, 0])
            p = base.at(b, "position", min(ts[i], L - 1e-4))
            keys["%.4f" % ts[i] if i else "0.0"] = {"post": {"vector": [round(p[0] - x, 2), round(p[1] + y, 2), round(p[2] + z, 2)]}, "lerp_mode": "catmullrom"}
        clip["bones"].setdefault(b, {})["position"] = keys
    return clip


if __name__ == "__main__":
    import animlib
    import followers
    followers.lift_out("threshold_keeper", "vulnerable", ("foot_left", "foot_right"))
    for m in TRUNK:
        animlib.write(m, {"death": animlib.load(m)["animations"]["animation.%s.death" % m]})
    for m in LOOSE:
        animlib.write(m, {k.rsplit(".", 1)[1]: c for k, c in animlib.load(m)["animations"].items()})
