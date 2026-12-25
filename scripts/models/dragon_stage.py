"""Clips for the big dragons, written as code: a pose is worked out for every frame, planted feet are held on the ground by
solving the legs, and the frames are thinned to the keys that matter. client/motion/DragonMotion plays them (it blends every
change, so a clip need not start or end where another does).

    st = Stage("cluster_dragon")
    def nod(p, t, u):            # p a Pose, t seconds, u 0..1 through the clip
        p.rot("head", 10 * wave(u))
    st.clip("nod", 2.0, nod, loop=True, base=stand)
    st.write()

Signs, as in the clip files: x + tips a front end down (and lifts a tail), y + turns a front end to the creature's right (a
tail to its left), z + lowers the left wing. `both` mirrors: give the left one's.
"""
import json
import math
import os

import numpy as np

import animcheck
from animcheck import Rig, _r

FPS = 24
UNWIND = 0.2  # seconds before its end by which a clip has counted its whole turns out: the game takes the last 0.12 to fade it (anim/motion/Overlays)
TAU = 2 * math.pi


# ---------------------------------------------------------------- curves
def wave(u, at=0.0):
    return math.sin(TAU * (u - at))


def clamp(v, a=0.0, b=1.0):
    return max(a, min(b, v))


def ease(a, b, t):
    """0 before a, 1 after b, smooth between."""
    u = clamp((t - a) / (b - a)) if b != a else float(t >= a)
    return u * u * u * (u * (6 * u - 15) + 10)


def bump(a, b, c, d, t):
    """Up from a to b, held to c, down to d."""
    return ease(a, b, t) * (1 - ease(c, d, t))


def strike(a, hit, back, t, over=0.18):
    """A blow: slow in from a, there at `hit`, a little past it, then settling by `back`."""
    if t <= a:
        return 0.0
    if t <= hit:
        u = (t - a) / (hit - a)
        return u ** 3 * (1 + over)
    u = (t - hit) / (back - hit)
    return (1 + over) * (1 - ease(0, 1, u)) if u < 1 else 0.0


def ring(t0, freq, damp, t):
    """The shiver left after something lands at t0."""
    return math.exp(-damp * (t - t0)) * math.sin(TAU * freq * (t - t0)) if t > t0 else 0.0


def keys(t, *pts):
    """A smooth curve through (time, value) points, level at each peak (monotone cubic)."""
    if t <= pts[0][0]:
        return pts[0][1]
    if t >= pts[-1][0]:
        return pts[-1][1]
    for i in range(len(pts) - 1):
        (t0, v0), (t1, v1) = pts[i], pts[i + 1]
        if t0 <= t <= t1:
            def slope(k):
                if k <= 0 or k >= len(pts) - 1:
                    return 0.0
                a = (pts[k][1] - pts[k - 1][1]) / (pts[k][0] - pts[k - 1][0])
                b = (pts[k + 1][1] - pts[k][1]) / (pts[k + 1][0] - pts[k][0])
                return 0.0 if a * b <= 0 else 2 * a * b / (a + b)
            h = t1 - t0
            u = (t - t0) / h
            return ((1 + 2 * u) * (1 - u) ** 2 * v0 + u * (1 - u) ** 2 * h * slope(i) + u * u * (3 - 2 * u) * v1 + u * u * (u - 1) * h * slope(i + 1))
    return pts[-1][1]


def cycle(u, *pts):
    """A smooth loop through (0..1, value) points."""
    n = len(pts)
    u %= 1.0
    ext = [(a - 1, v) for a, v in pts] + list(pts) + [(a + 1, v) for a, v in pts]
    i = max(k for k in range(3 * n) if ext[k][0] <= u) if ext[0][0] <= u else 0
    (t0, a), (t1, b), (t2, c), (t3, d) = ext[i - 1], ext[i], ext[i + 1], ext[i + 2] if i + 2 < 3 * n else (ext[i + 1][0] + 0.1, ext[i + 1][1])
    h = t2 - t1
    m1, m2 = (c - a) / (t2 - t0) * h, (d - b) / (t3 - t1) * h
    w = (u - t1) / h
    return ((2 * w ** 3 - 3 * w * w + 1) * b + (w ** 3 - 2 * w * w + w) * m1 + (3 * w * w - 2 * w ** 3) * c + (w ** 3 - w * w) * m2)


# ---------------------------------------------------------------- rotations
def euler(m):
    """The clip-file x, y, z of a rotation matrix (see animcheck.Rig.local)."""
    b = math.asin(clamp(-m[2, 0], -1, 1))
    a, c = math.atan2(m[2, 1], m[2, 2]), math.atan2(m[1, 0], m[0, 0])
    return [-math.degrees(a), -math.degrees(b), math.degrees(c)]


def turn(rot):
    return (_r("z", rot[2]) @ _r("y", -rot[1]) @ _r("x", -rot[0]))[:3, :3]


def aim(out, back):
    """The x, y, z that turn a left wing bone (lying out to the left, its skin behind it) so it points along `out` with its
    skin toward `back` (geo axes: +x left, +y up, +z back)."""
    o = np.array([-out[0], out[1], out[2]], float)
    o /= np.linalg.norm(o)
    k = np.array([-back[0], back[1], back[2]], float)
    k -= o * (k @ o)
    k /= np.linalg.norm(k)
    x = -o
    return euler(np.column_stack([x, np.cross(k, x), k]))


class Pose:
    """Rotations (degrees) and positions (pixels) added to the rest pose, scales multiplied in."""

    def __init__(self, src=None):
        self.r, self.p, self.s = {}, {}, {}
        self.feet = {}
        if src:
            for a, b in ((self.r, src.r), (self.p, src.p), (self.s, src.s), (self.feet, src.feet)):
                a.update({k: list(v) for k, v in b.items()})

    def rot(self, bone, x=0.0, y=0.0, z=0.0):
        v = self.r.setdefault(bone, [0.0, 0.0, 0.0])
        v[0] += x
        v[1] += y
        v[2] += z
        return self

    def pos(self, bone, x=0.0, y=0.0, z=0.0):
        v = self.p.setdefault(bone, [0.0, 0.0, 0.0])
        v[0] += x
        v[1] += y
        v[2] += z
        return self

    def scale(self, bone, x=1.0, y=1.0, z=1.0):
        v = self.s.setdefault(bone, [1.0, 1.0, 1.0])
        v[0] *= x
        v[1] *= y
        v[2] *= z
        return self

    def both(self, bone, x=0.0, y=0.0, z=0.0):
        """`bone` without its side: the left one as given, the right one mirrored."""
        self.rot(bone + "_left", x, y, z)
        self.rot(bone + "_right", x, -y, -z)
        return self

    def side(self, bone, sx, x=0.0, y=0.0, z=0.0):
        return self.rot(bone + ("_left" if sx > 0 else "_right"), x, y * sx, z * sx)

    def scale_both(self, bone, x=1.0, y=1.0, z=1.0):
        self.scale(bone + "_left", x, y, z)
        self.scale(bone + "_right", x, y, z)
        return self

    def plant(self, leg, x=0.0, y=0.0, z=0.0, pitch=0.0, yaw=0.0):
        """Holds a leg's foot at its standing place moved by x (outward), y, z (back), tipped by pitch (+ toes down)."""
        self.feet[leg] = [x, y, z, pitch, yaw]
        return self

    def step(self, leg, x=0.0, y=0.0, z=0.0, pitch=0.0, yaw=0.0):
        """Moves a leg's foot from where the pose already holds it."""
        self.feet[leg] = [a + b for a, b in zip(self.feet.get(leg, [0.0] * 5), (x, y, z, pitch, yaw))]
        return self

    def mixed(self, other, k):
        """This pose k of the way to another."""
        out = Pose(self)
        for a, b, d in ((out.r, other.r, 0.0), (out.p, other.p, 0.0), (out.s, other.s, 1.0)):
            for n in set(a) | set(b):
                u, v = a.get(n, [d] * 3), b.get(n, [d] * 3)
                a[n] = [i + (j - i) * k for i, j in zip(u, v)]
        for n in set(self.feet) & set(other.feet):
            out.feet[n] = [i + (j - i) * k for i, j in zip(self.feet[n], other.feet[n])]
        return out


class Leg:
    """upper, lower, (hock), foot; the hock keeps `hock` of the knee's bend, so the leg closes like a spring."""

    def __init__(self, parent, bones, hock=0.0):
        self.parent, self.bones, self.hock = parent, bones, hock


class Stage:
    def __init__(self, model, legs, without=()):
        """`without`: bones (by the start of their names) that moves borrowed from another dragon turn and this one hasn't got."""
        self.model, self.rig, self.legs, self.without = model, Rig(model), legs, tuple(without)
        self.clips = {}
        self.piv = {n: np.array([-b.get("pivot", (0, 0, 0))[0], *b.get("pivot", (0, 0, 0))[1:]], float) for n, b in self.rig.bones.items()}
        self.warm = {}

    # ------------------------------------------------ kinematics
    def world(self, pose, bone):
        chain = []
        while bone:
            chain.append(bone)
            bone = self.rig.bones[bone].get("parent")
        m = np.eye(4)
        for n in reversed(chain):
            m = m @ self.rig.local(n, pose.r.get(n, (0, 0, 0)), pose.p.get(n, (0, 0, 0)), pose.s.get(n, (1, 1, 1)))
        return m

    def lowest(self, pose, bone):
        """How high the lowest corner of `bone`'s own cubes is, pixels over the ground."""
        m = self.world(pose, bone)
        at = [math.inf]
        for c in self.rig.bones[bone].get("cubes", []):
            (x, y, z), (w, h, d) = c["origin"], c["size"]
            at += [(m @ (-i, j, k, 1))[1] for i in (x, x + w) for j in (y, y + h) for k in (z, z + d)]
        return min(at)

    def solve(self, pose, key):
        """Bends one leg so its ankle is where the pose plants it, and lays the foot flat (or pitched)."""
        leg = self.legs[key]
        x, y, z, pitch, yaw = pose.feet[key]
        sx = -1.0 if key.endswith("left") else 1.0  # bone space: left is -x
        up, lo, foot = leg.bones[0], leg.bones[1], leg.bones[-1]
        base = self.world(pose, leg.parent)
        goal = self.piv[foot] + np.array([x * sx, y, z])
        inv = np.linalg.inv(base)
        want = (inv @ np.append(goal, 1))[:3]
        pu, pl, pf = self.piv[up], self.piv[lo], self.piv[foot]
        ph = self.piv[leg.bones[2]] if len(leg.bones) == 4 else None

        def ankle(q):
            a = turn((q[0], 0, q[1]))
            b = a @ turn((q[2], 0, 0))
            p = pu + a @ (pl - pu)
            if ph is None:
                return p + b @ (pf - pl)
            c = b @ turn((-q[2] * leg.hock, 0, 0))
            return p + b @ (ph - pl) + c @ (pf - ph)

        # never quite straight: a stretched knee snaps
        reach = np.linalg.norm(pl - pu) + (np.linalg.norm(pf - pl) if ph is None else 0.93 * (np.linalg.norm(ph - pl) + np.linalg.norm(pf - ph)))
        far = np.linalg.norm(want - pu)
        if far > 0.985 * reach:
            want = pu + (want - pu) * (0.985 * reach / far)
        miss = max(0.0, far - 0.985 * reach)
        best = None
        for start in (self.warm.get(key, (0.0, 0.0, 0.0)), (0.0, 0.0, 0.0), (20.0, 0.0, -40.0 if ph is None else -10.0), (-30.0, 0.0, -20.0 if ph is None else 60.0)):
            q = np.array(start, float)
            for _ in range(30):
                e = want - ankle(q)
                if e @ e < 1e-6:
                    break
                j = np.column_stack([(ankle(q + d) - ankle(q - d)) / 0.2 for d in np.eye(3) * 0.1])
                q = q + np.clip(np.linalg.solve(j.T @ j + np.eye(3) * 1e-4, j.T @ e), -12, 12)
                q[2] = clamp(q[2], *((-135, 45) if ph is None else (-45, 135)))
            e = float(np.linalg.norm(want - ankle(q)))
            if best is None or e < best[0] - 0.05:
                best = (e, q)
            if e < 0.05:
                break
        q = best[1]
        self.warm[key] = q
        pose.r[up] = [q[0], 0.0, q[1]]
        pose.r[lo] = [q[2], 0.0, 0.0]
        if ph is not None:
            pose.r[leg.bones[2]] = [-q[2] * leg.hock, 0.0, 0.0]
        have = self.world(pose, self.rig.bones[foot]["parent"])[:3, :3]
        pose.r[foot] = euler(have.T @ turn((pitch, yaw * -sx, 0)))
        return float(np.linalg.norm(want - ankle(q))) + miss

    def settle(self, pose):
        off = max([self.solve(pose, k) for k in pose.feet] or [0.0])
        return off

    # ------------------------------------------------ clips
    def clip(self, name, length, fn, loop=False, base=None, over=None, hold=False):
        """fn(pose, t, u) poses each frame on top of `base` (a Pose). With `over` (a Pose, or a function of t), the clip is an
        overlay: only what differs from that pose is kept, and it is added to whatever the dragon is doing."""
        n = max(2, int(round(length * FPS)) + 1)
        frames, worst, at = [], 0.0, 0.0
        self.warm = {}
        for i in range(n):
            t = length * i / (n - 1)
            p = Pose(base)
            fn(p, t, t / length)
            off = self.settle(p)
            if off > worst:
                worst, at = off, t
            frames.append(p)
        if over is not None:
            self.warm = {}
            ref = Pose(over)
            self.settle(ref)
            was = {}
            for p in frames:
                p.home = {}
                for b in set(p.r) | set(ref.r):
                    a = p.r.get(b, [0, 0, 0])
                    j = ref.r.get(b, [0, 0, 0])
                    p.home[b] = [v - w for v, w in zip(_near(a, j), j)]
                    was[b] = a = _near(a, was.get(b, j))
                    p.r[b] = [i - j for i, j in zip(a, j)]
                for b in set(p.p) | set(ref.p):
                    p.p[b] = [i - j for i, j in zip(p.p.get(b, [0, 0, 0]), ref.p.get(b, [0, 0, 0]))]
                for b in set(p.s) | set(ref.s):
                    p.s[b] = [i / j for i, j in zip(p.s.get(b, [1, 1, 1]), ref.s.get(b, [1, 1, 1]))]
        bones = {}
        for ch, get, d, tol in (("rotation", lambda p: p.r, 0.0, 0.12), ("position", lambda p: p.p, 0.0, 0.03), ("scale", lambda p: p.s, 1.0, 0.003)):
            for b in sorted({b for p in frames for b in get(p)}):
                if b not in self.rig.bones:
                    if b.startswith(self.without or ("?",)):
                        continue
                    raise KeyError("%s: no bone %s" % (name, b))
                v = np.array([get(p).get(b, [d] * 3) for p in frames], float)
                if ch == "rotation":
                    v = np.degrees(np.unwrap(np.radians(v), axis=0))
                if np.abs(v - d).max() < tol:
                    continue
                keep = _thin(v, tol)
                key = lambda i, x: ("%.4f" % (length * i / (n - 1)), {"vector": [_num(y) for y in x[i]]})
                home = np.array([p.home[b] for p in frames], float) if ch == "rotation" and over is not None and not loop and not hold else v
                if np.abs(home[-1] - v[-1]).max() < 90:
                    bones.setdefault(b, {})[ch] = dict(key(i, v) for i in keep)
                    continue
                # Gone all the way round: it counts from nothing again before the game fades the clip out, in a jump nobody sees.
                k = n - 1 - math.ceil(UNWIND * (n - 1) / length)
                bones.setdefault(b, {})[ch] = dict([key(i, v) for i in sorted(set(keep) | {k}) if i <= k]
                                                   + [("%.4f" % (length * k / (n - 1) + 0.0004), key(k, home)[1])] + [key(i, home) for i in keep if i > k])
        c = {"animation_length": round(length, 4), "bones": bones}
        if loop:
            c["loop"] = True
        elif hold:
            c["loop"] = "hold_on_last_frame"
        self.clips[name] = c
        if worst > 0.6:
            print("  %s: a foot misses its place by %.1f px at %.2f s" % (name, worst, at))

    def write(self):
        path = os.path.join(animcheck.ANIM_ROOT, self.model + ".animation.json")
        with open(path, "w") as f:
            f.write('{\n  "format_version": "1.8.0",\n  "geckolib_format_version": 2,\n  "animations": {\n')
            f.write(",\n".join('    "animation.%s.%s": %s' % (self.model, k, json.dumps(v, separators=(",", ":"))) for k, v in self.clips.items()))
            f.write("\n  }\n}\n")
        print("%s: %d clips, %.0f s, %.1f MB" % (self.model, len(self.clips), sum(c["animation_length"] for c in self.clips.values()), os.path.getsize(path) / 1e6))


def _num(x):
    x = round(float(x), 2)
    return int(x) if x == int(x) else x


def _near(a, b):
    """The same turn as the angles `a`, written the way nearest to `b`: (x, y, z) and (x + 180, 180 - y, z + 180) are one turn."""
    ways = [[v + 360 * round((w - v) / 360) for v, w in zip(c, b)] for c in (a, (a[0] + 180, 180 - a[1], a[2] + 180))]
    return min(ways, key=lambda c: sum(abs(v - w) for v, w in zip(c, b)))


def _thin(v, tol):
    """The frames to keep so straight lines between them stay within tol of every frame."""
    keep, stack = {0, len(v) - 1}, [(0, len(v) - 1)]
    while stack:
        a, b = stack.pop()
        if b - a < 2:
            continue
        w = np.linspace(0, 1, b - a + 1)[1:-1, None]
        d = np.abs(v[a + 1:b] - (v[a] * (1 - w) + v[b] * w)).max(1)
        i = int(d.argmax())
        if d[i] > tol:
            m = a + 1 + i
            keep.add(m)
            stack += [(a, m), (m, b)]
    return sorted(keep)
