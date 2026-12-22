"""Forward kinematics for the mod's GeckoLib models, to check generated clips by numbers instead of by eye: where a
bone's point (a foot, a nose) is at any time of a clip, as GeckoLib draws it (geo and keyframe X/Y rotations negated,
geo pivot x and keyframe position x negated, Z-Y-X rotation about the pivot, scale about the pivot).

Results are in model pixels in GeckoLib's bone space: y up, the creature's front toward -z, its *left* side toward -x
(geo +x). Used by the creature scripts to report foot slip on a walk cycle:

    from animcheck import Rig
    rig = Rig('chorus_crawler')
    rig.foot_report('walk', ['leg_left_1_2', ...], speed_px_s=...)
"""
import json
import math
import os

import numpy as np

from animlib import ROOT as ANIM_ROOT, Track

GEO_ROOT = os.path.join(os.path.dirname(ANIM_ROOT), "geo")


def _t(x, y, z):
    m = np.eye(4)
    m[:3, 3] = (x, y, z)
    return m


def _r(axis, deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    m = np.eye(4)
    i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    m[i, i], m[i, j], m[j, i], m[j, j] = c, -s, s, c
    return m


def _s(x, y, z):
    return np.diag([x, y, z, 1.0])


def corners(bone):
    """The corners of every cube of a geo bone, in its unposed space, one to a column."""
    out = []
    for c in bone.get("cubes", []):
        (x, y, z), (w, h, d) = c["origin"], c["size"]
        (rx, ry, rz), (px, py, pz) = c.get("rotation", (0, 0, 0)), c.get("pivot", (0, 0, 0))
        m = _t(-px, py, pz) @ _r("z", rz) @ _r("y", -ry) @ _r("x", -rx) @ _t(px, -py, -pz)
        out += [m @ np.array([-(x + w * i), y + h * j, z + d * k, 1.0]) for i in (0, 1) for j in (0, 1) for k in (0, 1)]
    return np.array(out).T


class Rig:
    def __init__(self, model, geo=None):
        self.model = model
        with open(os.path.join(GEO_ROOT, (geo or model) + ".geo.json")) as f:
            g = json.load(f)
        self.bones = {b["name"]: b for b in g["minecraft:geometry"][0]["bones"]}
        with open(os.path.join(ANIM_ROOT, model + ".animation.json")) as f:
            self.anims = json.load(f)["animations"]

    def clip(self, name):
        c = self.anims["animation.%s.%s" % (self.model, name)]
        tracks = {}
        for bone, chans in c.get("bones", {}).items():
            for ch, raw in chans.items():
                tracks[(bone, ch)] = Track(raw, None)
        return float(c["animation_length"]), tracks

    def local(self, name, rot=(0, 0, 0), pos=(0, 0, 0), scale=(1, 1, 1)):
        """A bone's transform relative to its parent, for keyframe values rot/pos/scale (as in the JSON)."""
        b = self.bones[name]
        px, py, pz = b.get("pivot", (0, 0, 0))
        gx, gy, gz = b.get("rotation", (0, 0, 0))
        m = _t(-pos[0], pos[1], pos[2]) @ _t(-px, py, pz)
        return m @ _r("z", gz + rot[2]) @ _r("y", -(gy + rot[1])) @ _r("x", -(gx + rot[0])) @ _s(*scale) @ _t(px, -py, -pz)

    def matrices(self, tracks, t, override=None):
        """Every bone's model matrix at time t; override: {bone: (rot, pos, scale)} replaces the clip's values."""
        out = {}

        def val(name, ch, d):
            return tracks[(name, ch)].at(t) if (name, ch) in tracks else d

        def get(name):
            if name in out:
                return out[name]
            b = self.bones[name]
            parent = get(b["parent"]) if b.get("parent") else np.eye(4)
            if override and name in override:
                rot, pos, sc = override[name]
            else:
                rot, pos, sc = val(name, "rotation", (0, 0, 0)), val(name, "position", (0, 0, 0)), val(name, "scale", (1, 1, 1))
            out[name] = parent @ self.local(name, rot, pos, sc)
            return out[name]

        for n in self.bones:
            get(n)
        return out

    def tip(self, bone):
        """The outer bottom end of a leg segment's first cube (a foot), in that bone's unposed space."""
        c = self.bones[bone]["cubes"][0]
        (ox, oy, oz), (sx, sy, sz) = c["origin"], c["size"]
        piv = self.bones[bone]["pivot"][0]
        # the cube runs away from the pivot: take the far end (bone space x is geo x negated)
        far = ox + sx if abs(ox + sx - piv) > abs(ox - piv) else ox
        return np.array([-far, oy, oz + sz / 2, 1.0])

    def point(self, name, bone, t, local=None):
        length, tracks = self.clip(name)
        m = self.matrices(tracks, t % length if length else 0)
        p = local if local is not None else self.tip(bone)
        return (m[bone] @ p)[:3]

    def foot_report(self, name, feet, speed_px_s, samples=120, ground_band=0.05):
        """For each foot: its lowest height, the share of the cycle it spends within ground_band px of that (stance),
        and how far it slips along z during stance, in px, against the body moving forward at speed_px_s (a planted
        foot drifts +z at exactly that speed in the body's frame). Prints a line per foot and returns the worst slip."""
        length, tracks = self.clip(name)
        worst = 0.0
        for foot in feet:
            pts = []
            for i in range(samples + 1):
                t = length * i / samples
                m = self.matrices(tracks, t)
                pts.append((t, m[foot] @ self.tip(foot)))
            low = min(p[1] for _, p in pts)
            stance = [(t, p) for t, p in pts if p[1] - low <= ground_band]
            slip = 0.0
            for (t0, p0), (t1, p1) in zip(stance, stance[1:]):
                if t1 - t0 > 1.5 * length / samples:
                    continue  # a gap: a new stance
                want = speed_px_s * (t1 - t0)
                slip += abs((p1[2] - p0[2]) - want) + abs(p1[0] - p0[0]) * 0.5
            worst = max(worst, slip)
            print("  %-16s low %5.2f  stance %3d%%  slip %5.2f px" % (foot, low, 100 * len(stance) // len(pts), slip))
        return worst
