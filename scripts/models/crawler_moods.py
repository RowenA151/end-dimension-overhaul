#!/usr/bin/env python3
"""The mood clips of the hunting Crawlers (Seam, Chime, Chainbound): doze, doze_in, wake, perk, look_up, cower, greet and
play, and one more idle variation, idle_shift. Also the Mood builder those and chorus_crawler_moods.py are made with.

A mood is a body pose laid over the main idle's first pose, so a one-shot starts and ends exactly there, and a place for
every foot at every moment: the legs are solved to it (gaitlib's IK over the real model), so a foot either stands still
or is seen to step. Numbers per creature (how far it sinks to lie down, how lively it is) are in KINDS.

Run after seam_crawler.py, chime_crawler.py or chainbound_crawler.py: each of them starts its animation file afresh.
    OPENBLAS_NUM_THREADS=1 python3 scripts/models/crawler_moods.py [kind ...]
Directions in the JSON: +X pitches nose-down, -Y turns a bone to the creature's left; left legs are geo +x. Foot moves
are (outward, up, forward) in px.
"""
import math
import sys

import numpy as np

from animcheck import Rig
from animlib import TAU, base_of, bump, fresh, sn, write
from gaitlib import _ik
from posekit import settle, ss, sst, window

ONE = (1.0, 1.0, 1.0)


def arc(t, a, b):
    """0 -> 1 -> 0 over a..b, round on top: a hop, or a foot in the air."""
    return math.sin(math.pi * (t - a) / (b - a)) if a < t < b else 0.0


def snap(t, at, rise=0.07, over=0.18):
    """0 -> 1 fast, a little past it and back: a start, a head thrown up."""
    if t < at:
        return 0.0
    u = (t - at) / rise
    return ss(0, 1, u) if u < 1 else 1 + over * math.exp(-(t - at - rise) * 14) * math.sin((t - at - rise) * 26)


class Mood:
    """Builds clips over the first pose of `model`'s main idle. legs: [[(bone, axes), ...], ...], root first."""

    def __init__(self, model, legs, idle="idle", fps=30, keep=(), ease=0.0):
        self.rig, self.legs, self.fps = Rig(model), legs, fps
        self.ease = ease
        base = base_of(model, idle)
        self.start = {k: tr.at(0.0) for k, tr in base.tracks.items()}
        self.joints = [[self.start.get((b, "rotation"), [0, 0, 0])[a] for b, axes in leg for a in axes] for leg in legs]
        self.leg_bones = {b for leg in legs for b, _ in leg}
        mats = self.rig.matrices({}, 0, self.override({}))
        self.feet = [(mats[leg[-1][0]] @ self.rig.tip(leg[-1][0]))[:3] for leg in legs]
        self.keep = [(b, w, parts) for b, w, parts in keep]
        self.corners = {b: np.array([[-(c["origin"][0] + c["size"][0] * i), c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * k, 1]
                                     for c in self.rig.bones[b]["cubes"] for i in (0, 1) for j in (0, 1) for k in (0, 1)]).T for _, _, parts in self.keep for b in parts}
        self.sides = [1 if "left" in leg[0][0] else -1 for leg in legs]

    def override(self, pose):
        """{bone: (rotation, position, scale)}: the idle's first pose with `pose` over it."""
        out = {}
        for b in {b for b, _ in self.start} | set(pose):
            p, vals = pose.get(b, {}), []
            for ch, d in (("rotation", (0, 0, 0)), ("position", (0, 0, 0)), ("scale", ONE)):
                v, own = self.start.get((b, ch), d), p.get(ch)
                vals.append(tuple(v) if own is None else tuple(x * y if ch == "scale" else x + y for x, y in zip(v, own)))
            out[b] = tuple(vals)
        return out

    def reach(self, parent, k, target, guess):
        """The joints that put leg k's foot at target, from `guess`: as gaitlib's IK, but with a faint pull toward how the
        leg stands, so one that can't get there (or could two ways) stays bent the natural way instead of flailing."""
        if not self.ease:
            return _ik(self.rig, parent, self.legs[k], target, guess, 20, 100.0)
        leg, rest, tip = self.legs[k], np.array(self.joints[k], float), self.rig.tip(self.legs[k][-1][0])

        def foot(p):
            m, j = parent, 0
            for b, axes in leg:
                r = [0.0, 0.0, 0.0]
                for a in axes:
                    r[a] = p[j]
                    j += 1
                m = m @ self.rig.local(b, r)
            return (m @ tip)[:3]
        cost = lambda f, p: ((target - f) ** 2).sum() + self.ease ** 2 * ((p - rest) ** 2).sum()
        p = np.array(guess, float)
        f, lam = foot(p), 1e-5
        for _ in range(25):
            J = np.array([(foot(p + d) - f) / .25 for d in np.eye(len(p)) * .25]).T
            while True:
                step = np.linalg.solve(J.T @ J + (self.ease ** 2 + lam) * np.eye(len(p)), J.T @ (target - f) - self.ease ** 2 * (p - rest))
                step *= min(1.0, 15 / max(1e-9, np.abs(step).max()))
                f2 = foot(p + step)
                if cost(f2, p + step) < cost(f, p) or lam > 1:
                    break
                lam *= 6
            if cost(f2, p + step) >= cost(f, p):
                break
            p, f, lam = p + step, f2, max(1e-6, lam / 4)
            if np.abs(step).max() < .02:
                break
        return list(p), float(np.linalg.norm(target - f))

    def beside(self, pose, out=0.0):
        """Per leg, the (outward, up, forward) that puts its foot where it stands beside its body part in `pose`, `out` px
        further from it: feet that stay put there while the body moves about that pose."""
        still, there, moves = self.rig.matrices({}, 0, self.override({})), self.rig.matrices({}, 0, self.override(pose)), []
        for k, leg in enumerate(self.legs):
            hip = self.rig.bones[leg[0][0]]["parent"]
            p = self.feet[k] + np.array([-self.sides[k] * out, 0, 0])
            d = (there[hip] @ np.linalg.inv(still[hip]) @ np.array([*p, 1.0]))[:3] - self.feet[k]
            moves.append((-self.sides[k] * d[0], 0, -d[2]))
        return moves

    def lowest(self, ov, bones):
        mats = self.rig.matrices({}, 0, ov)
        return min(float((mats[b] @ self.corners[b])[1].min()) for b in bones)

    def clear(self, ov):
        """Lifts a head or a trailing link that the pose would push into the floor (self.keep: [(bone to pitch, +1 or -1 the way
        that lifts it, bones to keep clear)]), by the least pitch that does it."""
        for bone, way, parts in self.keep:
            floor = min(0.0, self.lowest(self.override({}), parts)) - .1
            low = self.lowest(ov, parts)
            if low >= floor:
                continue
            (x, y, z), p, s = ov[bone]
            a, b = 0.0, 60.0
            for _ in range(12):
                mid = (a + b) / 2
                a, b = (a, mid) if self.lowest({**ov, bone: ((x + way * mid, y, z), p, s)}, parts) >= floor else (mid, b)
            ov[bone] = ((x + way * b, y, z), p, s)
        return ov

    def clip(self, length, pose, foot=None, hang=None, loop=False, ends=None, rate=None):
        """pose(t) -> {bone: {channel: [x, y, z]}} over the idle's first pose. foot(t, k) -> (outward, up, forward) px leg
        k's foot is moved from where it stands, with a fourth number for how far (0..1) that place goes along with the
        body part it hangs from, over the floor (a leg folded beside a body that has wound up); hang(t, k) -> (weight, [added degrees per joint]): a leg let go of the
        floor and held in a pose instead. ends: seconds over which the last of any difference to the idle's first pose is
        eased out at the end (a one-shot)."""
        n = int(round(length * (rate or self.fps)))
        hips = [self.rig.bones[leg[0][0]]["parent"] for leg in self.legs]
        still = self.rig.matrices({}, 0, self.override({}))
        back = [np.linalg.inv(still[h]) for h in hips]
        guess = [list(j) for j in self.joints]
        poses = [self.clear(self.override(pose(length * i / n))) for i in range(n + 1)]
        out, self.miss = {}, 0.0
        for i, ov in enumerate(poses):
            t = length * i / n
            mats = self.rig.matrices({}, 0, ov)
            for k, leg in enumerate(self.legs):
                w, bend = hang(t, k) if hang else (0.0, None)
                side, up, fwd, along = (*foot(t, k), 0)[:4] if foot else (0, 0, 0, 0)
                parent = mats[hips[k]]
                target = self.feet[k] + np.array([-self.sides[k] * side, 0, -fwd])
                if along:
                    target += along * ((parent @ back[k] @ np.array([*target, 1.0]))[:3] - target)
                target[1] = self.feet[k][1] + up
                for a in range(1, 13) if i == 0 and w < 1 else ():     # led there from where it stands, so it bends the way it does there
                    guess[k] = self.reach(parent, k, self.feet[k] + (target - self.feet[k]) * a / 12, guess[k])[0]
                sol, err = self.reach(parent, k, target, guess[k]) if w < 1 else (guess[k], 0.0)
                guess[k] = sol
                if w < 0.01:
                    self.miss = max(self.miss, err)
                if w:
                    sol = [a * (1 - w) + (j + b) * w for a, j, b in zip(sol, self.joints[k], bend)]
                j = 0
                for b, axes in leg:
                    v = [0.0, 0.0, 0.0]
                    for a in axes:
                        v[a] = sol[j]
                        j += 1
                    out.setdefault((b, "rotation"), []).append(v)
            for b, (r, p, s) in ov.items():
                if b in self.leg_bones:
                    continue
                for ch, v in (("rotation", r), ("position", p), ("scale", s)):
                    out.setdefault((b, ch), []).append(list(v))
        mods = {}
        for (b, ch), vals in out.items():
            rest = [1.0] * 3 if ch == "scale" else [0.0] * 3
            if (b, ch) not in self.start and all(max(abs(x - y) for x, y in zip(v, rest)) < 1e-4 for v in vals):
                continue
            if ends:
                goal = self.start.get((b, ch), rest)
                gap = [((g - x + 180) % 360 - 180 if ch == "rotation" else g - x) for g, x in zip(goal, vals[-1])]
                vals = [[x + d * ss(length - ends, length, length * i / n) for x, d in zip(v, gap)] for i, v in enumerate(vals)]
            mods.setdefault(b, {})[ch] = lambda t, _, vals=vals: vals[min(n, int(round(t / length * n)))]
        return fresh(length, mods, loop=loop, steps=n)


def plus(*poses):
    """Poses added together (scales multiplied)."""
    out = {}
    for p in poses:
        for b, chans in p.items():
            for ch, v in chans.items():
                old = out.setdefault(b, {}).get(ch)
                out[b][ch] = list(v) if old is None else [x * y if ch == "scale" else x + y for x, y in zip(old, v)]
    return out


def part(pose, w):
    """A pose by a weight: w a number, or w(bone) -> number, so that parts can come one after another."""
    return {b: {ch: [1 + (x - 1) * k if ch == "scale" else x * k for x in v] for ch, v in chans.items()}
            for b, chans in pose.items() for k in [w(b) if callable(w) else w]}


def rot(x=0.0, y=0.0, z=0.0):
    return {"rotation": [x, y, z]}


# ====================================================================== the hunting Crawlers
LEGS = [[(f"leg_{side}_{i}_1", [0, 2]), (f"leg_{side}_{i}_2", [2])] for side in ("left", "right") for i in (1, 2, 3)]
LEGS = [leg + [(leg[0][0][:-1] + "3", [])] for leg in LEGS]
PAIR = [1, 2, 3] * 2
# sink: px the body goes down to lie on the ground; low: to cower; tail: its abdomen's pitch then (+ clears the ground); pull: how far
# its feet are drawn in then (long legs cross over its back if they come close); quick: how fast it starts; spin: degrees its play turns it
KINDS = {
    "seam_crawler": dict(sink=2.6, low=2.2, tail=-3.5, pull=.3, spin=-360, hop=6.0, extra="spines"),
    "chime_crawler": dict(sink=1.7, low=1.4, tail=4, pull=1, spin=0, hop=4.6, extra="crystals"),
    "chainbound_crawler": dict(sink=2.2, low=1.9, tail=1, pull=.8, spin=0, hop=3.4, extra="chain"),
}


def fangs(open_, fold=0.0):
    """Apart by open_ degrees each, and folded back under the jaw by fold."""
    return {"fang_left": rot(fold, -open_), "fang_right": rot(fold, open_)}


def moods(model, sink, low, tail, pull, spin, hop, extra):
    m = Mood(model, LEGS, keep=[("head", -1, ["fang_left", "fang_right"])] + ([("chain_1", 1, [f"chain_{k}" for k in range(1, 6)])] if extra == "chain" else []))
    clips = {}
    side = m.sides

    def dress(lift=0.0, ring=0.0, swing=lambda k: 0.0, lie=0.0, knock=0.0):
        """The part only this one has: spines raised, crystals ringing, or the chain's links swung one after
        another, and laid out along the ground by lie."""
        if extra == "spines":
            return {"spines": {"rotation": [20 * lift, 0, 2 * ring], "scale": [1, 1 + .3 * max(-.6, lift), 1]}}
        if extra == "crystals":
            return {"crystals": {"rotation": [3 * lift, 0, 4 * ring], "scale": [1 + .05 * lift, 1 + .12 * lift + .04 * ring, 1 + .05 * lift]}}
        out = {f"chain_{k + 1}": rot((4 * lift if k == 0 else lift) + (-7, 11, 14, 10, 1)[k] * lie, swing(k)) for k in range(5)}
        out["plate_front"], out["plate_back"] = rot(-3 * lift - 2 * knock, 0, 1.5 * ring), rot(3 * lift + 2.6 * knock, 0, -1.5 * ring)
        return out

    # ------------------------------------------------------------------ resting
    # Asleep it lies on its belly, its feet drawn in close so the knees stand round it, head down between the front pair.
    down = plus({"body": {"position": [0, -sink, .4], "rotation": [1.5, 0, 2.5]}, "head": rot(2, 7, 3), "abdomen": rot(tail, -7, 0),
                 "spinnerets": rot(-6)}, fangs(-5, 58), dress(-.8, lie=1))
    drawn = lambda k: ((-4.4 + (.8 if k in (1, 5) else 0)) * pull, 0, {1: -1.6, 2: .3, 3: 1.2}[PAIR[k]] + (.7 if side[k] > 0 else 0))
    L = 5.0

    def pose(t):
        b = sn(L, t)
        dream = math.exp(-((t - 3.4) / .12) ** 2) * math.sin(TAU * (t - 3.4) / .16)
        return plus(down, {"body": {"position": [0, .3 * b - .06, 0], "rotation": [.7 * sn(L, t, -.5), 0, .8 * sn(L, t, -.9)]},
                           "head": rot(-1.6 * sn(L, t, -1.2) - 1.6 * math.sin(1.2) + 1.5 * dream, 0, 0), "abdomen": rot(-2.4 * sn(L, t, -.7) - 2.4 * math.sin(.7), 0, 0)},
                    fangs(7 * dream), dress(.12 * sn(L, t, -.9) + .12 * math.sin(.9), swing=lambda k: 1.6 * sn(L, t, -.5 * k) + 1.6 * math.sin(.5 * k)))

    def foot(t, k):
        a, u, f = drawn(k)
        return a, u + (.9 * arc(t, 3.3, 3.62) if k == 3 else 0), f
    rest = pose(0)
    clips["doze"] = m.clip(L, pose, foot, loop=True)

    # Settling: a slow stretch and gape of the fangs, then it treads its feet in one after another as it sinks,
    # rocking onto each side, and the head goes down last.
    L = 1.9
    order = [0, 4, 2, 3, 1, 5]                       # the order the feet are drawn in
    begin = lambda k: .5 + .13 * order.index(k)

    def pose(t):
        w = lambda b: sst(1.2, 1.85, t) if b == "head" or b.startswith("fang") else ss(.95, 1.8, t) if b in ("abdomen", "spinnerets") or b.startswith("chain") else ss(.5, 1.5, t)
        yawn, tread = window(t, .05, .3, .42, .7), window(t, .5, .7, 1.1, 1.4)
        return plus(part(rest, w), {"body": {"position": [.7 * tread * math.sin(TAU * (t - .5) / .52), .5 * yawn - .5 * arc(t, 1.4, 1.75), .8 * yawn],
                                             "rotation": [-5 * yawn, 0, 4 * tread * math.sin(TAU * (t - .5) / .52)]},
                                    "head": rot(-13 * yawn + 3 * arc(t, 1.5, 1.85), 0, 5 * yawn), "abdomen": rot(9 * yawn, 6 * tread * math.sin(TAU * (t - .6) / .52), 0)},
                    fangs(26 * yawn), dress(.5 * yawn, swing=lambda k: 5 * tread * math.sin(TAU * (t - .6 - .06 * k) / .52)))

    def foot(t, k):
        t0 = begin(k)
        w = ss(t0, t0 + .28, t)
        a, u, f = drawn(k)
        return a * w, 1.6 * arc(t, t0, t0 + .28), f * w
    clips["doze_in"] = m.clip(L, pose, foot, loop="hold")

    # Waking: a jolt that lifts it off its belly, both feet of each pair thrown out in turn, a long stretch, a shake.
    L = 1.4
    out_at = [.12, .30, .2, .24, .16, .36]

    def pose(t):
        w = lambda b: 1 - (snap(t, .02, .1, .1) if b == "head" or b.startswith("fang") else ss(.06, .5, t))
        jolt, stretch = arc(t, .02, .3), window(t, .45, .68, .8, 1.05)
        shake = window(t, .92, 1.0, 1.08, 1.32) * math.sin(TAU * t / .11)
        return plus(part(rest, w), {"body": {"position": [.25 * shake, 1.2 * jolt + 1.3 * stretch, -.8 * stretch], "rotation": [-6 * jolt + 5 * stretch, 0, 3.5 * shake]},
                                    "head": rot(-14 * jolt - 12 * stretch, 0, 0), "abdomen": rot(-10 * stretch + 4 * jolt, 7 * window(t, .95, 1.03, 1.12, 1.38) * math.sin(TAU * (t - .04) / .11), 0)},
                    fangs(22 * jolt + 14 * stretch), dress(.9 * jolt + .5 * stretch, shake, swing=lambda k: 6 * window(t, .95, 1.03, 1.12, 1.38) * math.sin(TAU * (t - .03 * k) / .16)))

    def foot(t, k):
        t0 = out_at[k]
        w = 1 - ss(t0, t0 + .24, t)
        a, u, f = drawn(k)
        reach = window(t, .5, .68, .8, 1.0) if PAIR[k] == 1 else 0      # the front pair slides out in the stretch
        return a * w, 1.8 * arc(t, t0, t0 + .24) + .5 * arc(t, .5, .66) * (PAIR[k] == 1) + .6 * arc(t, .82, 1.0) * (PAIR[k] == 1), f * w + 2.0 * reach
    clips["wake"] = m.clip(L, pose, foot, ends=.12)

    # ------------------------------------------------------------------ alert and afraid
    # Perk: everything stops with the head thrown up to one side and one foreleg off the ground, feeling the air.
    L = .6

    def pose(t):
        up = snap(t, 0, .07, .22) * (1 - sst(.38, .58, t))
        late = snap(t, .03, .08, .3) * (1 - sst(.42, .6, t))
        return plus({"body": {"position": [0, 1.5 * up, .7 * up], "rotation": [-8 * up, 0, 2 * up]}, "head": rot(-13 * up, -15 * up, -5 * up),
                     "abdomen": rot(11 * late, 7 * late, 0), "spinnerets": rot(14 * late)}, fangs(15 * up + 3 * window(t, .2, .24, .26, .32)),
                    dress(1.1 * late, 0, swing=lambda k: 5 * snap(t, .04 + .02 * k, .08, .4) * (1 - ss(.35, .58, t))))

    def foot(t, k):
        if k != 0:
            return 0, 0, 0
        w = snap(t, .01, .09, .1) * (1 - sst(.36, .56, t))
        return -1.0 * w, 4.2 * w + .5 * w * math.sin(TAU * t / .2), 1.6 * w
    clips["perk"] = m.clip(L, pose, foot, ends=.08, rate=50)

    # Look up: it sinks back on its hind legs, its face turned to the sky, and follows something over from its right to its left.
    L = 2.5

    def pose(t):
        w, face = window(t, .05, .45, 1.95, 2.4), window(t, 0, .35, 2.0, 2.42)
        sweep = -1 + 2 * sst(.5, 1.75, t)
        sweep += .12 * math.sin(TAU * t / .5) * window(t, .6, .8, 1.5, 1.7)       # it loses it and finds it again
        trail = -1 + 2 * sst(.62, 1.9, t)
        return plus({"body": {"position": [-.7 * trail * w, -1.0 * w, 1.1 * w], "rotation": [-9 * w, -5 * trail * w, 2.5 * trail * w]},
                     "head": rot(-25 * face, -26 * sweep * face, 7 * sweep * face), "abdomen": rot(8 * w, 7 * trail * w, 0)},
                    fangs(6 * w + 8 * arc(t, 1.0, 1.15)), dress(.3 * w, swing=lambda k: 4 * w * (-1 + 2 * sst(.66 + .05 * k, 1.95 + .05 * k, t))))
    foot = lambda t, k: (0, 1.0 * arc(t, .95, 1.15), 0) if k == 3 else (0, 0, 0)
    clips["look_up"] = m.clip(L, pose, foot, ends=.12)

    # Cower: flat down, head tucked under, the feet pulled in over it, shaking.
    L = 1.0

    def pose(t):
        tr = math.sin(TAU * 10 * t) * (.75 + .25 * sn(L, t))
        heave = sn(L, t, -.6)
        return plus({"body": {"position": [.42 * tr, -low + .3 * heave, 1.4], "rotation": [4 + .8 * heave, 0, 1.2 * math.sin(TAU * 10 * t + 1)]},
                     "head": rot(9 - 2 * heave, 1.5 * math.sin(TAU * 10 * t + 2), 0), "abdomen": rot(tail + 1.5 * heave, 1.8 * math.sin(TAU * 10 * t - 1), 0)},
                    fangs(-7, 62), dress(-.7, .5 * math.sin(TAU * 10 * t + .6), swing=lambda k: 1.2 * math.sin(TAU * 10 * t - k), lie=1),
                    {"chain_1": rot(-9)} if extra == "chain" else {})
    foot = lambda t, k: ((-3.0 * pull, 0, 0) if PAIR[k] == 1 else (-3.2 * pull, 0, .5 if PAIR[k] == 2 else 1.6))
    clips["cower"] = m.clip(L, pose, foot, loop=True, rate=60)

    # ------------------------------------------------------------------ to its own kind, and for the joy of it
    # Greet: it rears with both forelegs flung high and wide and holds them there, then drums them down on the ground
    # before the other, left, right, left, right, its body dipping to each.
    L = 1.2
    BEATS = (.50, .62, .74, .86)

    def pose(t):
        dip = -arc(t, 0, .1)
        rear = snap(t, .08, .13, .16) * (1 - sst(.9, 1.16, t))
        beat = sum(bump(b, .06)(t) for b in BEATS)
        lean = sum((1 if j % 2 == 0 else -1) * bump(b, .07)(t) for j, b in enumerate(BEATS))
        return plus({"body": {"position": [.35 * lean, 1.0 * dip + 1.9 * rear - .5 * beat, 1.8 * rear], "rotation": [6 * -dip - 15 * rear + 2.5 * beat, 0, 2.5 * lean]},
                     "head": rot(5 * rear + 3 * beat, -3 * lean, 0), "abdomen": rot(9 * snap(t, .13, .14, .3) * (1 - sst(.9, 1.17, t)) + 5 * sum(bump(b + .05, .06)(t) for b in BEATS), 0, 0),
                     "spinnerets": rot(10 * beat)}, fangs(16 * rear - 8 * beat),
                    dress(.9 * rear, .8 * lean, swing=lambda k: 5 * sum((1 if j % 2 == 0 else -1) * bump(b + .05 + .03 * k, .08)(t) for j, b in enumerate(BEATS)), knock=beat))

    def foot(t, k):
        if PAIR[k] != 1:
            return 0, 0, 0
        up = snap(t, .09, .15, .12) * (1 - sst(.93, 1.13, t))
        mine = BEATS[0::2] if side[k] > 0 else BEATS[1::2]
        tap = min(1, sum(bump(b, .1)(t) ** .7 for b in mine))
        high = window(t, .09, .22, .38, .56) + .5 * window(t, .38, .56, .9, .96)
        return (-1.0 * high - 3.0 * (1 - high)) * up, max(0, 17.5 * high * up + 2 * arc(t, .92, 1.14)) * (1 - tap), 6.0 * up
    clips["greet"] = m.clip(L, pose, foot, ends=.08, rate=50)

    # Play: the front goes down and the back end waggles, then it springs, turning right round in the air (or in two
    # stamping bounces, for the heavy ones), lands splayed and shakes itself.
    L = 2.0
    jumps = [(.66, 1.2, hop)] if spin else [(.62, .96, hop), (1.02, 1.32, .75 * hop)]
    end = jumps[-1][1]

    def pose(t):
        bow = window(t, 0, .22, .5, .66)
        wag = window(t, .1, .22, .46, .6) * math.sin(TAU * t / .2)
        air = sum(arc(t, a, b) for a, b, _ in jumps)
        high = sum(h * arc(t, a, b) for a, b, h in jumps)
        land = sum(math.exp(-((t - b - .05) / .055) ** 2) for a, b, _ in jumps) + .6 * bump(jumps[0][0] - .02, .09)(t)
        tilt = sum((1 if j % 2 == 0 else -1) * arc(t, a, b) for j, (a, b, _) in enumerate(jumps))
        after = window(t, end + .16, end + .24, end + .4, end + .6)
        shake = after * math.sin(TAU * t / .12)
        turn = spin * sst(jumps[0][0] + .02, jumps[0][1] + .02, t) if spin else 0
        out = plus({"body": {"position": [.3 * wag + .25 * shake, high - 1.1 * bow - .7 * sink * land, .5 * bow], "rotation": [9 * bow - 9 * air + 3 * land, 7 * wag + (0 if spin else 11 * tilt), (0 if spin else 9 * tilt) + 4 * shake]},
                    "head": rot(-12 * bow - 6 * air + 7 * land, -4 * wag - 9 * tilt * (not spin), 5 * wag),
                    "abdomen": rot(13 * bow + 9 * air - 6 * land, 9 * window(t, .14, .26, .5, .64) * math.sin(TAU * (t - .05) / .2) + 6 * after * math.sin(TAU * (t - .04) / .12), 0),
                    "spinnerets": rot(12 * bow + 10 * air)}, fangs(12 * bow + 24 * air - 6 * land),
                   dress(.7 * bow + air - .4 * land, wag + 1.4 * shake + math.sin(TAU * t / .1) * math.exp(-max(0, t - end) / .15) * (t > end),
                         swing=lambda k: 7 * window(t, .1 + .03 * k, .3, .55, .7) * math.sin(TAU * (t - .04 * k) / .2) + 7 * after * math.sin(TAU * (t - .03 * k) / .16), lie=1.3 * bow, knock=land))
        if spin:
            out["root"] = rot(0, turn)
        return out

    def foot(t, k):
        if spin and t >= jumps[0][1]:
            out = 1.6 * math.exp(-((t - end - .05) / .07) ** 2)
        else:
            out = 0
        fwd = 0
        if spin:                                     # the feet go round with it: only their height and spread change
            a = math.radians(-spin * sst(jumps[0][0] + .02, jumps[0][1] + .02, t))
            x, z = m.feet[k][0], m.feet[k][2]
            nx, nz = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
            return -side[k] * (nx - x), sum(1.12 * h * arc(t, a_, b) for a_, b, h in jumps), -(nz - z)
        lift = sum((h + 1.6 * (side[k] * (1 if j % 2 == 0 else -1))) * arc(t, a, b) for j, (a, b, h) in enumerate(jumps))
        return out, max(0, lift), fwd
    clips["play"] = m.clip(L, pose, foot, ends=.12, rate=40)

    # ------------------------------------------------------------------ one more idle
    # Shift: the weight goes slowly over to one side, the foot it came off is set down afresh a little further out, and
    # then back; the fangs work once. An ambusher making itself comfortable.
    L = 4.0

    def pose(t):
        a, b = window(t, .3, 1.1, 1.7, 2.4), window(t, 2.0, 2.7, 3.0, 3.8)
        x = 1.6 * a - 1.1 * b
        lag = 1.6 * window(t, .45, 1.3, 1.9, 2.6) - 1.1 * window(t, 2.2, 2.9, 3.2, 3.95)
        return plus({"body": {"position": [x, -.5 * (a + b) + .35 * arc(t, .1, .8), .3 * b], "rotation": [1.2 * b, -1.5 * lag, 2.6 * lag]},
                     "head": rot(2 * a, -4 * x, -1.5 * lag), "abdomen": rot(-2 * a, 4.5 * lag, 0)}, fangs(12 * arc(t, 1.35, 1.6) + 6 * arc(t, 1.62, 1.78)),
                    dress(0, 0, swing=lambda k: 3 * lag))

    step = lambda t, a, b: (ss(a, a + .26, t) - ss(b, b + .26, t), arc(t, a, a + .26) + arc(t, b, b + .26))
    places = {3: (.75, 2.95, 1.2, .6), 5: (1.12, 3.3, .9, -.9), 1: (2.35, 3.5, 1.0, .5)}

    def foot(t, k):
        if k not in places:
            return 0, 0, 0
        a, b, out, fwd = places[k]
        w, up = step(t, a, b)
        return out * w, 1.5 * up, fwd * w
    clips["idle_shift"] = m.clip(L, pose, foot, loop=True, ends=.2)
    return clips


if __name__ == "__main__":
    for name, how in KINDS.items():
        if not sys.argv[1:] or name in sys.argv[1:] or name.split("_")[0] in sys.argv[1:]:
            write(name, moods(name, **how))
