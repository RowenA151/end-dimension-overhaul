"""Writing whole-body clips for the summoned bosses: a pose function, feet that stay where they are put, and heavy things that lag.

A clip is a function of the time in seconds that returns a posekit pose ({bone: {channel: [x, y, z]}}). `Stage.shoot` samples it, runs
what hangs or is carried through a spring (`Lag`), and solves every leg so its foot is where `feet` says (planted by default), or
leaves a leg to the pose where `feet` gives it no weight. Directions as in posekit: +X nose down, +Y to its right, +Z leans its top
to its left; positions in pixels, +x to its left, +z back.
"""
import math

import numpy as np

import posekit as pk
from gaitlib import limb_foot, rest_feet, solve_path

ZERO, ONE = [0.0, 0.0, 0.0], [1.0, 1.0, 1.0]


class Lag:
    """A bone that chases `drive(pose) -> [6 numbers: rotation, position]` on a damped spring (freq Hz, damping ratio): a load on a
    back, a tail behind a body. In a loop it is run round until it has settled; in a one-shot it starts at rest on its drive."""

    def __init__(self, bone, drive, freq, damping):
        self.bone, self.drive, self.freq, self.damping = bone, drive, freq, damping

    def run(self, frames, length, loop):
        want = np.array([self.drive(p) for _, p in frames], float)
        n, sub = len(frames) - 1, 12
        dt, w = length / n / sub, 2 * math.pi * self.freq
        x, v = want[0].copy(), np.zeros(6)
        out = [x.copy()]
        for _ in range(5 if loop else 1):
            out = [x.copy()]
            for i in range(n):
                for k in range(sub):
                    goal = want[i] + (want[i + 1] - want[i]) * (k + 1) / sub
                    v += (w * w * (goal - x) - 2 * self.damping * w * v) * dt
                    x += v * dt
                out.append(x.copy())
        if loop:
            out[-1] = out[0]
        for (_, p), o in zip(frames, out):
            pk.rot(p, self.bone, *o[:3])
            pk.pos(p, self.bone, *o[3:])


class Stage:
    def __init__(self, rig, legs=(), ground=0.0, lags=(), stiff=0.006, limit=100, start=None):
        """limit: how far a joint turns either way (degrees). start(k, p) -> the joint values leg k
        is solved from in pose p, if not its rest."""
        self.rig, self.legs, self.ground, self.lags, self.stiff, self.limit, self.start = rig, legs, ground, lags, stiff, limit, start
        self.rest = rest_feet(rig, legs, ground) if legs else []

    def shoot(self, length, fn, loop=True, fps=16, feet=None):
        """feet(t, k) -> (dx, dy, dz, weight) from the foot's resting place, or None: planted there. Bone space: +x is its right."""
        steps = max(10, int(round(length * fps)))
        frames = [(length * i / steps, fn(length * i / steps)) for i in range(steps + 1)]
        for lag in self.lags:
            lag.run(frames, length, loop is True)
        if self.legs:
            self._stand(frames, loop is True, feet)
        at = {round(t, 6): p for t, p in frames}
        c = pk.clip(length, lambda t: at[round(t, 6)], loop=loop, steps=steps)
        if loop is True:
            pk.check_loop("clip", c, 0.6)
        return c

    def _stand(self, frames, loop, feet):
        n = len(frames) - (1 if loop else 0)
        mats = [self.rig.matrices({}, 0, {b: (c.get("rotation", ZERO), c.get("position", ZERO), c.get("scale", ONE)) for b, c in p.items()})
                for _, p in frames[:n]]
        for k, leg in enumerate(self.legs):
            spots = [(feet(t, k) if feet else None) or (0, 0, 0, 1) for t, _ in frames[:n]]
            if not any(s[3] > 0 for s in spots):
                continue
            parents = [m[self.rig.bones[leg[0][0]]["parent"]] for m in mats]
            targets = [np.array([self.rest[k][0] + s[0], self.ground + s[1], self.rest[k][2] + s[2]]) for s in spots]
            begin = [self.start(k, p) for _, p in frames[:n]] if self.start else [0.0] * sum(len(a) for _, a in leg)
            sol, _ = solve_path(limb_foot(self.rig, leg, parents), targets, begin, self.stiff, -self.limit, self.limit, cyclic=loop, iters=40 if self.start else 18)
            if loop:
                sol.append(sol[0])
                spots.append(spots[0])
            for (_, p), s, (_, _, _, w) in zip(frames, sol, spots):
                j = 0
                for bone, axes in leg:
                    v = [0.0, 0.0, 0.0]
                    for a in axes:
                        v[a] = s[j]
                        j += 1
                    own = p.get(bone, {}).get("rotation", ZERO)
                    p.setdefault(bone, {})["rotation"] = [o * (1 - w) + x * w for o, x in zip(own, v)]


def keys(*ks):
    """fn(t) through (time, value) keys, eased in and out of each; a value may be a number or a list."""
    def f(t):
        if t <= ks[0][0]:
            return ks[0][1]
        for (a, x), (b, y) in zip(ks, ks[1:]):
            if t <= b:
                u = pk.ss(a, b, t)
                return [p + (q - p) * u for p, q in zip(x, y)] if isinstance(x, (list, tuple)) else x + (y - x) * u
        return ks[-1][1]
    return f


def snap(*ks):
    """As keys, but each move starts slow and arrives at full speed: a blow that lands."""
    def f(t):
        if t <= ks[0][0]:
            return ks[0][1]
        for (a, x), (b, y) in zip(ks, ks[1:]):
            if t <= b:
                u = ((t - a) / (b - a)) ** 2.2
                return x + (y - x) * u
        return ks[-1][1]
    return f


def shake(t, start, dur, amp, freq):
    """A tremble that starts hard and dies away."""
    if t < start or t > start + dur:
        return 0.0
    u = (t - start) / dur
    return amp * (1 - u) ** 2 * math.sin(2 * math.pi * freq * (t - start))
