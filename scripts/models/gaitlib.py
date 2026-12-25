"""Leg gaits with planted feet, for the many-legged GeckoLib creatures (crawlers first).

Each foot follows a step cycle in the creature's root frame: on the ground (stance) it moves backward at exactly the
body's speed, so it stays put in the world; in the air (swing) it lifts and reaches forward to its next hold. The leg's
joint angles at every sample come from a small numeric IK over the real model (animcheck.Rig: GeckoLib's own maths), so
whatever the body does on top (bob, sway, pitch) the feet stay where they are. Turning in place is the same cycle
with a rotation about the body's centre instead of a stride.

    mods = legs_gait(rig, 0.6, LEGS, phases, duty=0.7, stride=2.4, pose=body_mods, steps=36)
    clip = fresh(0.6, {**body_mods_as_animlib, **mods}, steps=36)

Phases are fractions of the cycle at which each leg's stance starts. Classic patterns:
wave (metachronal, slow, many feet down): back to front on each side, the sides half a cycle apart;
alternating tripod (6 legs) / tetrapod (8 legs): two sets of diagonals, half a cycle apart, duty about 0.5.
"""
import math

import numpy as np


def smooth(w):
    """Ease in and out on 0..1 (zero speed at both ends)."""
    return w * w * (3 - 2 * w)


def step_shape(u, duty, lift):
    """A foot's step at cycle phase u (0..1, stance from 0): (fore-aft from +0.5 forward to -0.5 back, height 0..lift).
    The fore-aft value runs linearly through stance (a planted foot) and eases back through swing; the lift rises
    early, reaches forward high, and sets down softly."""
    u %= 1.0
    if u < duty:
        return 0.5 - u / duty, 0.0
    w = (u - duty) / (1 - duty)
    return -0.5 + smooth(w), lift * math.sin(math.pi * w ** 0.85) ** 1.2


def ik(rig, parent, chain, target, guess, iters=20, limit=80.0, point=None):
    """Joint values for a leg (see _ik); falls back to a fresh start from the rest pose when the warm start ends far
    off (over 0.25 px) or bent past `limit` degrees, and keeps whichever lands closer. point: the foot, as a point in the last bone's
    unposed space (default: the outer end of its first cube, Rig.tip)."""
    best = None
    for g in (guess, [0.0] * len(guess)):
        sol, err = _ik(rig, parent, chain, target, g, iters, limit, point)
        if best is None or err < best[1]:
            best = (sol, err)
        if err < 0.25:  # near enough from the warm start: keep its branch (a fresh start may flip the knee)
            break
    return best[0]


def _ik(rig, parent, chain, target, guess, iters, limit, point=None):
    """Joint values for a leg: chain = [(bone, [axis indices it may turn]), ...] root first (the last bone's tip is
    the foot); guess: flat list of degrees, one per free axis. Returns the solved list (damped Newton steps)."""
    tip_bone = chain[-1][0]
    tip = rig.tip(tip_bone) if point is None else np.array([point[0], point[1], point[2], 1.0])

    def foot(p):
        m, k = parent, 0
        for bone, axes in chain:
            rot = [0.0, 0.0, 0.0]
            for a in axes:
                rot[a] = p[k]
                k += 1
            m = m @ rig.local(bone, rot)
        return (m @ tip)[:3]

    p = np.array(guess, dtype=float)
    for _ in range(iters):
        f = foot(p)
        err = target - f
        if np.linalg.norm(err) < 1e-3:
            break
        J = np.zeros((3, len(p)))
        for i in range(len(p)):
            d = np.zeros(len(p))
            d[i] = 0.25
            J[:, i] = (foot(p + d) - f) / 0.25
        lam = 1e-5
        step = np.linalg.solve(J.T @ J + lam * np.eye(len(p)), J.T @ err)
        p = np.clip(p + np.clip(step, -15, 15), -limit, limit)
    return list(p), float(np.linalg.norm(target - foot(p)))


def limb_foot(rig, chain, parents, point=None):
    """foot(i, p) for solve_path: the end of `chain` ([(bone, axes), ...]) under its parent's matrix at sample i."""
    end = rig.tip(chain[-1][0]) if point is None else np.array([*point, 1.0])

    def foot(i, p):
        mat, j = parents[i], 0
        for bone, axes in chain:
            rot = [0.0, 0.0, 0.0]
            for a in axes:
                rot[a] = p[j]
                j += 1
            mat = mat @ rig.local(bone, rot, (0, 0, 0), (1, 1, 1))
        return (mat @ end)[:3]
    return foot


def solve_path(foot, targets, start, stiff=0.004, lo=-100.0, hi=100.0, cyclic=True, iters=40):
    """Joint values for a limb over a whole clip at once, so it can neither whip nor flip a knee between samples.

    foot(i, p) -> the foot's point at sample i for joint values p (degrees); targets[i] -> where it should be; start:
    the joint values to begin from at every sample (they pick the way the knee bends). Minimises the miss (px) plus
    `stiff` (px a degree) times how sharply each joint changes speed from sample to sample, with a soft wall at lo and hi (a
    number or one per joint). Where a foot can't quite be reached it slips a hair instead of the joint jumping.
    cyclic: the last sample is followed by the first (leave the closing sample, t = length, out of targets).
    Returns ([values per sample], [miss in px per sample]). Set OPENBLAS_NUM_THREADS=1 before running a script that uses
    this: many small solves on several threads take minutes instead of seconds."""
    start = np.array(start, float)                                       # or one row a sample
    n, m = len(targets), start.shape[-1]
    lo, hi = np.broadcast_to(np.array(lo, float), (m,)), np.broadcast_to(np.array(hi, float), (m,))
    P = start.copy() if start.ndim == 2 else np.tile(start, (n, 1))
    T = np.array(targets, float)
    # second differences of each joint along the clip
    D = np.zeros((n, n))
    for i in range(n):
        if cyclic or 0 < i < n - 1:
            D[i, i] -= 2
            D[i, (i - 1) % n] += 1
            D[i, (i + 1) % n] += 1
    smoothing = np.kron(D.T @ D, np.eye(m)) * stiff ** 2
    wall = 0.05  # px a degree past a limit

    def cost(P):
        miss = np.array([foot(i, P[i]) for i in range(n)]) - T
        over = np.maximum(0, P - hi) + np.minimum(0, P - lo)
        return miss, over, (miss ** 2).sum() + stiff ** 2 * ((D @ P) ** 2).sum() + wall ** 2 * (over ** 2).sum()

    lam = 1e-4
    miss, over, c = cost(P)
    for _ in range(iters):
        A, g = smoothing.copy(), (smoothing @ P.reshape(-1))
        for i in range(n):
            J = np.zeros((3, m))
            for j in range(m):
                d = np.zeros(m)
                d[j] = 0.25
                J[:, j] = (foot(i, P[i] + d) - (miss[i] + T[i])) / 0.25
            s = slice(i * m, i * m + m)
            A[s, s] += J.T @ J + np.diag((over[i] != 0) * wall ** 2)
            g[s] += J.T @ miss[i] + wall ** 2 * over[i]
        while True:
            step = np.linalg.solve(A + lam * np.eye(n * m), -g).reshape(n, m)
            step *= min(1.0, 25.0 / max(1e-9, np.abs(step).max()))
            m2, o2, c2 = cost(P + step)
            if c2 < c or lam > 1e3:
                break
            lam *= 5
        if c2 >= c:
            break
        done = c - c2 < 1e-7
        P, miss, over, c, lam = P + step, m2, o2, c2, lam / 3
        if done:
            break
    return [list(map(float, p)) for p in P], [float(np.linalg.norm(e)) for e in miss]


class Table:
    """Values sampled at steps+1 even times over a clip; called with t (in the clip) it returns the nearest sample
    (the clip writer samples at exactly those times)."""

    def __init__(self, length, values):
        self.length, self.values = length, values

    def __call__(self, t):
        i = int(round(t / self.length * (len(self.values) - 1)))
        return self.values[max(0, min(len(self.values) - 1, i))]


def rest_feet(rig, legs, ground):
    """Each foot's resting point (x, z as modelled; y on the ground)."""
    m = rig.matrices({}, 0)
    out = []
    for leg in legs:
        tipb = leg[-1][0]
        p = (m[tipb] @ rig.tip(tipb))[:3].copy()
        p[1] = ground
        out.append(p)
    return out


def legs_gait(rig, length, legs, phases, duty, steps, pose=None, stride=0.0, turn=0.0, lift=1.0, ground=0.15,
              spread=0.0, still=False, stiff=None, bend=None, limit=85.0):
    """Animlib mods for every leg bone over a cycle of `length` seconds sampled at `steps` (+1) times.

    legs: [[(bone, axes), ...], ...] per leg, root first (axes: 0 X, 1 Y, 2 Z keyframe channels it may use).
    phases: per leg, the cycle fraction its stance starts. duty: stance share of the cycle.
    pose: {bone: {channel: fn(t) -> vec}} absolute values for the body bones that carry the legs (bob, sway...).
    stride: px the body moves forward per cycle's stance (a planted foot's travel, in the root frame).
    turn: degrees the body turns left (+) per stance (in place when stride is 0).
    lift: px a foot rises in swing. spread: px a swinging foot moves outward at the top of its arc.
    still: legs stand (feet planted at rest, on the ground) whatever phases say: a stance pose under `pose`.
    stiff: solve each leg over the whole cycle at once (solve_path) with this stiffness, from bend(k) (the joint values
    leg k starts from): use it when the body moves enough that legs near full stretch would whip.
    Returns {bone: {"rotation": fn(t, base) -> vec}} (added to the rest pose).
    """
    pose = pose or {}
    rest = rest_feet(rig, legs, ground)
    sols = [[] for _ in legs]
    guesses = [[0.0] * sum(len(a) for _, a in leg) for leg in legs]
    parents, targets = [[] for _ in legs], [[] for _ in legs]
    for i in range(steps + 1):
        t = length * i / steps
        override = {}
        for bone, chans in pose.items():
            override[bone] = (chans.get("rotation", lambda t: (0, 0, 0))(t),
                              chans.get("position", lambda t: (0, 0, 0))(t),
                              chans.get("scale", lambda t: (1, 1, 1))(t))
        mats = rig.matrices({}, t, override)
        for k, leg in enumerate(legs):
            p0 = rest[k]
            if still:
                f, h = 0.0, 0.0
            else:
                f, h = step_shape(t / length - phases[k], duty, lift)
            # the stance offset: a stride along -z (forward) and a turn about the body's centre
            a = math.radians(turn * f)
            x, z = p0[0], p0[2]
            xr, zr = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
            out = 1 if x > 0 else -1
            target = np.array([xr + out * spread * (h / lift if lift else 0), ground + h, zr - stride * f])
            parent = mats[rig.bones[leg[0][0]]["parent"]]
            if stiff:
                parents[k].append(parent)
                targets[k].append(target)
                continue
            sol = ik(rig, parent, leg, target, guesses[k])
            guesses[k] = sol
            sols[k].append(sol)
    if stiff:
        for k, leg in enumerate(legs):
            foot = limb_foot(rig, leg, parents[k])
            sols[k], _ = solve_path(foot, targets[k][:-1], bend(k) if bend else guesses[k], stiff, -limit, limit)
            sols[k].append(sols[k][0])
    mods = {}
    for k, leg in enumerate(legs):
        j = 0
        for bone, axes in leg:
            vals = []
            for s in sols[k]:
                v = [0.0, 0.0, 0.0]
                for n, a in enumerate(axes):
                    v[a] = s[j + n]
                vals.append(v)
            j += len(axes)
            tab = Table(length, vals)
            mods[bone] = {"rotation": (lambda tab: lambda t, b: [x + y for x, y in zip(b, tab(t))])(tab)}
    return mods


def speed_bps(length, duty, stride):
    """Blocks per second a cycle covers: the stride (px) per stance, over the stance time."""
    return stride / 16.0 / (duty * length)


def jiggle(drive, length, freq, damping, steps_per_s=600, cycles=4):
    """Secondary motion that closes as a loop: a damped spring (freq Hz, damping ratio) chasing drive(t) over a clip of
    `length` seconds, run for a few cycles until it settles; returns fn(t) -> how far the spring lags (spring - drive),
    from its last cycle. Feed it a body's height and use the lag to stretch a jelly sac, swing a tail, etc."""
    w = 2 * math.pi * freq
    n = int(length * steps_per_s)
    dt = length / n
    x, v = drive(0.0), 0.0
    out = []
    for c in range(cycles):
        for i in range(n):
            t = i * dt
            a = w * w * (drive(t) - x) - 2 * damping * w * v
            v += a * dt
            x += v * dt
            if c == cycles - 1:
                out.append(x - drive(t))
    out.append(out[0])

    def f(t):
        u = (t % length) / dt if length else 0
        i = int(u)
        if i >= n:
            return out[n]
        return out[i] + (out[i + 1] - out[i]) * (u - i)
    return f


def jiggle_once(drive, length, freq, damping, steps_per_s=600):
    """As jiggle, for a one-shot clip: the spring starts at rest on drive(0) and runs once."""
    w = 2 * math.pi * freq
    n = int(length * steps_per_s)
    dt = length / n
    x, v = drive(0.0), 0.0
    out = []
    for i in range(n + 1):
        t = i * dt
        out.append(x - drive(t))
        a = w * w * (drive(t) - x) - 2 * damping * w * v
        v += a * dt
        x += v * dt

    def f(t):
        i = max(0, min(n, int(round(t / dt))))
        return out[i]
    return f


def stand_legs(rig, legs, length, pose, steps, ground, taps=()):
    """Legs standing under a moving body (feet planted on their rest points at `ground`), with taps: (leg index,
    start s, duration s, reach px) where a foot lifts, reaches forward by `reach`, touches and comes back. A leg may tap
    more than once. Returns animlib mods for every leg bone (as legs_gait)."""
    mods = legs_gait(rig, length, legs, [0] * len(legs), 1.0, steps, pose=pose, ground=ground, still=True)
    by_leg = {}
    for k, t0, dur, reach in taps:
        by_leg.setdefault(k, []).append((t0, dur, reach))
    rest = rest_feet(rig, legs, ground)
    for k, its in by_leg.items():
        leg = legs[k]
        vals = {b: [] for b, _ in leg}
        guess = [0.0] * sum(len(a) for _, a in leg)
        for i in range(steps + 1):
            t = length * i / steps
            h = f = 0.0
            for t0, dur, reach in its:
                w = (t - t0) / dur
                if 0 < w < 1:
                    h += math.sin(math.pi * w)
                    f += reach * math.sin(math.pi * w) ** 2
            override = {b: (ch.get("rotation", lambda t: (0, 0, 0))(t), ch.get("position", lambda t: (0, 0, 0))(t),
                            ch.get("scale", lambda t: (1, 1, 1))(t)) for b, ch in (pose or {}).items()}
            mats = rig.matrices({}, t, override)
            target = np.array([rest[k][0], ground + 1.4 * h, rest[k][2] - f])
            sol = ik(rig, mats[rig.bones[leg[0][0]]["parent"]], leg, target, guess)
            guess = sol
            j = 0
            for b, axes in leg:
                v = [0.0, 0.0, 0.0]
                for n, a in enumerate(axes):
                    v[a] = sol[j + n]
                j += len(axes)
                vals[b].append(v)
        for b, v in vals.items():
            tab = Table(length, v)
            mods[b] = {"rotation": (lambda tab: lambda t, base: [x + y for x, y in zip(base, tab(t))])(tab)}
    return mods
