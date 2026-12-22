"""Parts that follow the part they hang from: gills, feelers, fin hems, frills, straps. Worked out for every clip a creature
has, from the clip itself, so a new loose part moves in all of them without writing each one again.

  rules = {"gill_left_1": lambda p: [0, 12 * p.wave(0.4) + 0.8 * p("jaw", 0.05)[0], 0], ...}
  follow("void_drifter", rules, rest="drift")

A rule gives the bone's rotation (degrees) at p.t, or {"rotation": .., "position": ..}. p(bone, lag) is another bone's rotation `lag` seconds before; p.trail(bone,
lag) how far that bone has moved since then, turned about (what a hanging part shows); p.wave(hz, phase) a sine that closes
with the clip; p.name the clip's name. A one-shot leaves from and comes back to the rest clip's first pose, as the clips themselves do.
Run last, after the scripts that write the clips.
"""
import math

import numpy as np

import animcheck
import animlib
from gaitlib import jiggle, jiggle_once


class Pose:
    def __init__(self, base, loop, name, rig=None):
        self.base, self.loop, self.name, self.t = base, loop, name, 0.0
        self.rig, self.tracks, self.stood = rig, None, {}
        self.turned, self.corners = {}, {}

    def __call__(self, bone, lag=0.0, channel="rotation"):
        t = self.t - lag
        if not self.loop:
            t = min(max(t, 0.0), self.base.length - 1e-4)  # Base.at wraps: the last moment, not the first
        return self.base.at(bone, channel, t)

    def trail(self, bone, lag, channel="rotation"):
        if channel != "rotation":
            return [a - b for a, b in zip(self(bone, lag, channel), self(bone, 0.0, channel))]
        # Turn by turn: a clip that has rolled all the way round goes back to 0 at once, and that is no movement.
        n = max(1, math.ceil(lag / 0.02))
        at = [self(bone, lag * i / n) for i in range(n + 1)]
        return [sum((b[x] - a[x] + 180) % 360 - 180 for a, b in zip(at, at[1:])) for x in range(3)]

    def matrices(self):
        """Every bone's place in the model at this moment (x mirrored, as animcheck.Rig has it)."""
        t = self.t if self.loop else min(max(self.t, 0.0), self.base.length - 1e-4)
        at = round(t, 4)
        if at not in self.stood:
            self.tracks = self.tracks or self.rig.clip(self.name)[1]
            self.stood[at] = self.rig.matrices(self.tracks, t)
        return self.stood[at]

    def plumb(self, bone):
        """The turn that hangs a bone (one with no turn of its own at rest) straight down, however its parent is held."""
        x, y, z = self.matrices()[self.rig.bones[bone]["parent"]][:3, :3].T @ np.array([0.0, -1.0, 0.0])
        a = math.atan2(z, -y)
        lean = x * math.cos(a) / (math.cos(a) ** 2 + 0.05)
        turn = self.turned.get(bone, 0.0) + (math.degrees(a) - self.turned.get(bone, 0.0) + 180) % 360 - 180
        self.turned[bone] = turn  # on from where it was: a parent that tips right over must not send it round the long way
        return [turn, 0.0, math.degrees(math.asin(max(-1.0, min(1.0, lean))))]

    def fallen(self, bone, far, floor):
        """How far to move a loose bone (its position track) for it to have come `far` pixels straight down, but no further
        than `floor` over the ground, whichever way its parent has toppled."""
        parent, (px, py, pz) = self.matrices()[self.rig.bones[bone]["parent"]], self.rig.bones[bone]["pivot"]
        y = (parent @ np.array([-px, py, pz, 1.0]))[1]
        d = parent[:3, :3].T @ np.array([0.0, max(floor, y - far) - y, 0.0])
        return [-d[0], d[1], d[2]]

    def out_of_ground(self, bone, floor=0.0):
        """The move (its position track) that lifts a bone's lowest corner up to `floor`, if its own turn has put it under."""
        b, c = self.rig.bones[bone], self.corners.get(bone)
        if c is None:
            c = self.corners[bone] = animcheck.corners(b)
        parent = self.matrices()[b["parent"]]
        d = parent[:3, :3].T @ np.array([0.0, max(0.0, floor - (parent @ self.rig.local(bone, self(bone)) @ c)[1].min()), 0.0])
        return [-d[0], d[1], d[2]]

    def wave(self, hz, phase=0.0):
        L = self.base.length
        if self.loop:
            hz = max(1, round(hz * L)) / L
        return math.sin(animlib.TAU * hz * self.t + phase)


def lift_out(model, name, feet, fps=20):
    """Raises a hand-made clip, moment by moment, by as much as its lowest foot stands in the floor. Safe to run again."""
    anims = {k.rsplit(".", 1)[1]: v for k, v in animlib.load(model)["animations"].items()}
    rig, base = animcheck.Rig(model), animlib.Base(anims[name])
    L, tracks = rig.clip(name)
    n = 12 * math.ceil(L * fps / 12)
    keys = {}
    for i in range(n + 1):
        t = min(L * i / n, L - 1e-4)
        m = rig.matrices(tracks, t)
        low = min((m[f] @ animcheck.corners(rig.bones[f]))[1].min() for f in feet)
        x, y, z = base.at("root", "position", t)
        keys["%.4f" % (L * i / n) if i else "0.0"] = {"post": {"vector": [round(x, 2), round(y + max(0.0, -low), 2), round(z, 2)]}, "lerp_mode": "catmullrom"}
    anims[name]["bones"].setdefault("root", {})["position"] = keys
    animlib.write(model, anims)


def soft(x, limit):
    """x, but bending toward `limit` past half of it instead of stopping dead there."""
    h = limit / 2
    return x if abs(x) <= h else math.copysign(h + h * math.tanh((abs(x) - h) / h), x)


def follow(model, rules, rest, fps=15, limit=60.0, limits={}, heavy=(), skip=(), rests={}, calm={}):
    """Writes the followers into every clip of the model but those in `skip` (whose own keys for these bones stay). No turn
    goes past `limit` degrees (`limits`: others by the start of a bone's name; None: no limit). `heavy`: starts of names of
    the bones with a weight of their own, which swing on a spring behind their rule and settle after it. `rests`: {start of a clip's name: the loop it is played
    over, where that is not `rest`}, so a one-shot leaves the loose parts as that loop has them (a pair: the loop before it, the one after).
    `calm`: {start of a bone's name: seconds}, its rule is averaged over that long either way, so a jerk of the body is a
    swing of the part and not a rattle."""
    anims = {k.rsplit(".", 1)[1]: v for k, v in animlib.load(model)["animations"].items()}

    rig = animcheck.Rig(model)
    most = {b: next((v for k, v in limits.items() if b.startswith(k)), limit) for b in rules}

    still_for = {b: next((v for k, v in calm.items() if b.startswith(k)), 0.0) for b in rules}

    def told(bone, p):
        v = rules[bone](p)
        return v if isinstance(v, dict) else {"rotation": v}

    def pose(bone, p):
        v = told(bone, p)
        if still_for[bone]:
            now, total, L = p.t, {ch: [3 * x for x in xs] for ch, xs in v.items()}, p.base.length
            for k, w in ((-1, 1), (-0.5, 2), (0.5, 2), (1, 1)):
                t = now + k * still_for[bone]
                p.t = t % L if p.loop else min(max(t, 0.0), L)
                for ch, xs in told(bone, p).items():
                    total[ch] = [a + w * x for a, x in zip(total[ch], xs)]
            p.t = now
            v = {ch: [x / 9 for x in xs] for ch, xs in total.items()}
        return {ch: [soft(x, most[bone]) for x in xs] if ch == "rotation" and most[bone] else list(xs) for ch, xs in v.items()}

    def swinging(bone, p, L, looped):
        n = max(8, int(L * 40))
        turns = []
        for i in range(n + 1):
            p.t = 0.0 if looped and i == n else L * i / n
            turns.append(pose(bone, p)["rotation"])

        def drive(x):
            def at(t):
                u = max(0.0, min(n - 1e-6, t / L * n))
                return turns[int(u)][x] + (turns[int(u) + 1][x] - turns[int(u)][x]) * (u - int(u))
            return at
        return [jiggle(drive(x), L, 2.6, 0.45, 200) if looped else jiggle_once(drive(x), L, 2.6, 0.45, 200) for x in range(3)]

    starts = {}
    for loop in {rest}.union(*(v if isinstance(v, tuple) else (v,) for v in rests.values())):
        first = Pose(animlib.Base(anims[loop]), True, loop, rig)
        starts[loop] = {b: pose(b, first) for b in rules}
    for name, clip in anims.items():
        if name in skip:
            continue
        over = next((v for k, v in rests.items() if name.startswith(k)), rest)
        before, after = (starts[v] for v in (over if isinstance(over, tuple) else (over, over)))
        base = animlib.Base(clip)
        looped, held = clip.get("loop") is True, clip.get("loop") == "hold_on_last_frame"
        L = base.length
        n = 12 * math.ceil(L * fps / 12)  # a number with many divisors: animlib.thin() needs even steps
        p = Pose(base, looped, name, rig)
        for bone in rules:
            tracks, swing = {}, swinging(bone, p, L, looped) if bone.startswith(tuple(heavy)) else None
            for i in range(n + 1):
                t = L * i / n
                p.t = 0.0 if looped and i == n else t
                w = 1.0
                if not looped:
                    w = min(1.0, t / 0.12) * (1.0 if held else min(1.0, (L - t) / min(0.35, 0.3 * L)))
                    w = w * w * (3 - 2 * w)
                for ch, v in pose(bone, p).items():
                    if swing and ch == "rotation":
                        v = [x + lag(p.t) for x, lag in zip(v, swing)]
                    v = [a + (b - a) * w for a, b in zip((before if t < L / 2 else after)[bone].get(ch, [0.0] * 3), v)]
                    tracks.setdefault(ch, {})["%.4f" % t if i else "0.0"] = {"post": {"vector": [round(x, 2) for x in v]}, "lerp_mode": "catmullrom"}
            for ch, keys in tracks.items():
                vs = [k["post"]["vector"] for k in keys.values()]
                still = all(max(v[a] for v in vs) - min(v[a] for v in vs) < 0.05 for a in range(3))
                clip["bones"].setdefault(bone, {})[ch] = {"0.0": keys["0.0"]} if still else keys
    for clip in anims.values():
        animlib.thin(clip)
    animlib.write(model, {k: v for k, v in anims.items() if k not in skip})
    return len(anims)
