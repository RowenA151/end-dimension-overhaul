"""One-shot mood clips (perk, look_up, greet, play, doze_in, wake) for creatures whose scripts use posekit poses: a pose
function laid over the first pose of the creature's main idle, so a clip leaves that idle and comes back to it exactly,
with the feet (when it has any) held where they stand whatever the body does above them.

    m = Moments("custodian", "idle", legs=[[("thigh_left", (0, 2)), ("shin_left", (0,)), ("foot_left", (0, 1, 2))], ...])
    clips["perk"] = m.once(0.6, perk)            # perk(t) -> a posekit pose, 0 at both ends

Works on GeckoLib's own maths (animcheck.Rig). Used by hollow_anims, peeled_moods, custodian_moods, skyfish_moods,
tear_cube_moods and onlooker_anims.
"""
import math

import numpy as np

from animcheck import Rig
from animlib import base_of
from clipends import first_pose, pin
from posekit import clip, merge

REST = {"rotation": (0.0, 0.0, 0.0), "position": (0.0, 0.0, 0.0), "scale": (1.0, 1.0, 1.0)}


def snap(t, at, rise=0.07, over=0.18):
    """0 -> 1 fast, a little past it and back: a start, a head thrown up."""
    if t <= at:
        return 0.0
    u = (t - at) / rise
    if u < 1:
        return u * u * (3 - 2 * u)
    return 1 + over * math.exp(-(t - at - rise) * 14) * math.sin((t - at - rise) * 26)


def arc(t, a, b):
    """0 -> 1 -> 0 over a..b, round on top."""
    return math.sin(math.pi * (t - a) / (b - a)) if a < t < b else 0.0


class Moments:
    def __init__(self, model, idle="idle", legs=(), base=None):
        """base: the idle as a clip, when it is not in the animation file yet."""
        self.rig, self.legs = Rig(model), legs
        if base is None:
            self.start = {}
            for (b, ch), tr in base_of(model, idle).tracks.items():
                self.start.setdefault(b, {})[ch] = tr.at(0.0)
        else:
            self.start = self.pose_of(base)
        self.points, self.feet = [], []
        mats = self.mats(self.start)
        for leg in legs:
            c = self.rig.bones[leg[-1][0]]["cubes"]
            lo, hi = [min(q["origin"][i] for q in c) for i in range(3)], [max(q["origin"][i] + q["size"][i] for q in c) for i in range(3)]
            mid = [(a + b) / 2 for a, b in zip(lo, hi)]
            pts = [(-lo[0], lo[1], lo[2], 1), (-hi[0], lo[1], lo[2], 1), (-mid[0], lo[1], hi[2], 1)] if len(leg) > 2 else [(-mid[0], lo[1], mid[2], 1)]
            self.points.append(np.array(pts).T)
            self.feet.append((mats[leg[-1][0]] @ self.points[-1])[:3].copy())

    @staticmethod
    def pose_of(c):
        out = {}
        for (b, ch), v in first_pose(c).items():
            out.setdefault(b, {})[ch] = list(v)
        return out

    def mats(self, pose):
        return self.rig.matrices({}, 0, {b: tuple(ch.get(k, REST[k]) for k in REST) for b, ch in pose.items() if b in self.rig.bones}
                                 | {b: tuple(REST.values()) for b in self.rig.bones if b not in pose})

    def plant(self, pose, warm):
        """Turns the joints of each leg so that its foot stays on its spot of the main idle's first pose."""
        for k, leg in enumerate(self.legs):
            joints = [(b, a) for b, axes in leg for a in axes]
            top = self.rig.bones[leg[0][0]]["parent"]
            above = self.mats(pose)[top]

            def foot(q):
                m = above
                for b, axes in leg:
                    p = pose.get(b, {})
                    r = [q[joints.index((b, a))] if a in axes else p.get("rotation", REST["rotation"])[a] for a in range(3)]
                    m = m @ self.rig.local(b, r, p.get("position", REST["position"]), p.get("scale", REST["scale"]))
                return (m @ self.points[k])[:3]
            q = np.array(warm[k], float)
            for _ in range(12):
                e = (self.feet[k] - foot(q)).ravel()
                if abs(e).max() < 0.01:
                    break
                j = np.stack([(foot(q + d) - foot(q - d)).ravel() / 0.2 for d in np.eye(len(q)) * 0.1], 1)
                q += np.clip(j.T @ np.linalg.solve(j @ j.T + 0.0004 * np.eye(len(e)), e), -12, 12)
            warm[k] = q
            for (b, a), v in zip(joints, q):
                pose.setdefault(b, {}).setdefault("rotation", list(REST["rotation"]))[a] = float(v)
        return pose

    def once(self, length, fn, fps=30, start=None, end=None, loop=False, ease=0.12, plant=True, over=None):
        """fn(t) over the main idle's first pose (or over the pose `over`). start, end: clips whose first pose it begins and ends on (default the
        main idle's); loop "hold" keeps its last pose, True makes a loop of it (its ends are then left alone)."""
        over = self.start if over is None else over
        warm = [[self.start.get(b, {}).get("rotation", REST["rotation"])[a] + ((-6.0, 12.0, -6.0)[i] if a == 0 else 0.0)
                 for i, (b, axes) in enumerate(leg) for a in axes] for leg in self.legs]

        def f(t):
            p = merge(over, fn(t))
            return self.plant(p, warm) if self.legs and plant else p
        c = clip(length, f, loop=loop, fps=fps)
        if loop is True:
            return c
        idle = {"bones": {b: {ch: {"0.0": {"post": {"vector": list(v)}}} for ch, v in chans.items()} for b, chans in self.start.items()}}
        return pin(c, start or idle, end or idle, ease)
