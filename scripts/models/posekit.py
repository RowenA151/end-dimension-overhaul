"""Pose-function helpers for whole-body clips (the First, Hollow, Peeled, ...), on top of animlib.

A pose is {bone: {channel: [x, y, z]}}; a pose function maps time (seconds) to a pose. `clip()` samples one into a
GeckoLib clip in animlib's format. Rotations, positions and scales follow animlib (JSON degrees: +X pitches a bone
nose-down / swings a hanging limb back, +Y turns it to the creature's right, +Z leans its top to the creature's left;
positions in model pixels, +x toward the model's left side, +z backward). Scales multiply, everything else adds.
"""
import math

from animlib import r3

TAU = 2 * math.pi


# ---------------------------------------------------------------- shaping
def clamp(x, a=0.0, b=1.0):
    return a if x < a else b if x > b else x


def ss(a, b, x):
    """Smoothstep 0 -> 1 as x goes from a to b (eased at both ends)."""
    if b == a:
        return 0.0 if x < a else 1.0
    u = clamp((x - a) / (b - a))
    return u * u * (3 - 2 * u)


def sst(a, b, x):
    """Smootherstep (zero velocity and acceleration at both ends)."""
    u = clamp((x - a) / (b - a)) if b != a else (0.0 if x < a else 1.0)
    return u * u * u * (u * (u * 6 - 15) + 10)


def window(t, a, b, c, d):
    """0 before a, eases up to 1 by b, holds, eases back to 0 from c to d."""
    return ss(a, b, t) * (1 - ss(c, d, t))


def settle(t, t0, amp=1.0, freq=2.5, decay=4.0):
    """A damped wobble after t0 (an overshoot that dies away): 0 before t0, starts at 0 moving."""
    if t < t0:
        return 0.0
    u = t - t0
    return amp * math.exp(-decay * u) * math.sin(TAU * freq * u)


def arrive(t, a, b, overshoot=0.12, freq=1.6, decay=5.0):
    """0 -> 1 from a to b, then a small overshoot that settles (a move with follow-through)."""
    base = sst(a, b, t)
    if t <= b:
        return base
    u = t - b
    return 1.0 + overshoot * math.exp(-decay * u) * math.sin(TAU * freq * u)


def wave(t, period, phase=0.0):
    return math.sin(TAU * t / period + phase)


def loop_noise(t, length, seed, harmonics=(1, 2, 3, 5)):
    """A smooth wander that loops over `length` (sum of whole harmonics with seeded phases), about -1..1."""
    s = 0.0
    k = 0.0
    for i, h in enumerate(harmonics):
        ph = (math.sin(seed * 12.9898 + i * 78.233) * 43758.5453) % 1.0 * TAU
        w = 1.0 / (1 + i)
        s += w * math.sin(TAU * h * t / length + ph)
        k += w
    return s / k


# ---------------------------------------------------------------- poses
def pose():
    return {}


def put(p, bone, ch, v):
    """Adds (or for scale multiplies) v onto p[bone][ch]."""
    chans = p.setdefault(bone, {})
    if ch == "scale":
        old = chans.get(ch, [1.0, 1.0, 1.0])
        chans[ch] = [a * b for a, b in zip(old, v)]
    else:
        old = chans.get(ch, [0.0, 0.0, 0.0])
        chans[ch] = [a + b for a, b in zip(old, v)]
    return p


def rot(p, bone, x=0.0, y=0.0, z=0.0):
    return put(p, bone, "rotation", [x, y, z])


def pos(p, bone, x=0.0, y=0.0, z=0.0):
    return put(p, bone, "position", [x, y, z])


def scl(p, bone, x=1.0, y=1.0, z=1.0):
    return put(p, bone, "scale", [x, y, z])


def merge(*poses, weights=None):
    """Sum of poses (scales multiply); `weights` scale each pose's offsets (a scale s becomes 1 + w * (s - 1))."""
    out = {}
    for i, p in enumerate(poses):
        w = 1.0 if weights is None else weights[i]
        for bone, chans in p.items():
            for ch, v in chans.items():
                if ch == "scale":
                    put(out, bone, ch, [1 + w * (x - 1) for x in v])
                else:
                    put(out, bone, ch, [w * x for x in v])
    return out


def scaled(p, w):
    return merge(p, weights=[w])


def mirror(p, left="_left", right="_right", flip_x_pos=True):
    """The same pose on the other side: left and right bones swap, Y and Z rotations and x positions flip."""
    out = {}
    for bone, chans in p.items():
        if bone.endswith(left):
            b2 = bone[: -len(left)] + right
        elif bone.endswith(right):
            b2 = bone[: -len(right)] + left
        else:
            b2 = bone
        for ch, v in chans.items():
            if ch == "rotation":
                v = [v[0], -v[1], -v[2]]
            elif ch == "position" and flip_x_pos:
                v = [-v[0], v[1], v[2]]
            out.setdefault(b2, {})[ch] = list(v)
    return out


# ---------------------------------------------------------------- sampling
def clip(length, fn, loop=True, steps=None, fps=12, bones=None):
    """Samples pose function fn(t) into a clip. `bones` (optional) lists bones to keep at rest so a blend from another
    clip settles them too. Loops should make fn(0) == fn(length)."""
    steps = steps or max(12, int(round(length * fps)))
    frames = []
    for i in range(steps + 1):
        t = length * i / steps
        frames.append((t, fn(t)))
    keys = set()
    for _, p in frames:
        for bone, chans in p.items():
            for ch in chans:
                keys.add((bone, ch))
    for b in bones or ():
        keys.add((b, "rotation"))
    c = {"animation_length": round(length, 4)}
    if loop is True:
        c["loop"] = True
    elif loop == "hold":
        c["loop"] = "hold_on_last_frame"
    out = {}
    for bone, ch in sorted(keys):
        rest = [1.0, 1.0, 1.0] if ch == "scale" else [0.0, 0.0, 0.0]
        fr = {}
        for i, (t, p) in enumerate(frames):
            v = p.get(bone, {}).get(ch, rest)
            fr["%.4f" % t if i else "0.0"] = {"post": {"vector": r3(v)}, "lerp_mode": "catmullrom"}
        if all(f["post"]["vector"] == fr["0.0"]["post"]["vector"] for f in fr.values()):
            fr = {"0.0": fr["0.0"]}
        out.setdefault(bone, {})[ch] = fr
    c["bones"] = out
    return c


def check_loop(name, c, tol=0.05):
    """Raises if a looping clip's first and last frames differ (a hitch at the loop point)."""
    if c.get("loop") is not True:
        return
    for bone, chans in c["bones"].items():
        for ch, fr in chans.items():
            ks = list(fr.values())
            a, b = ks[0]["post"]["vector"], ks[-1]["post"]["vector"]
            d = [abs(x - y) for x, y in zip(a, b)]
            if ch == "rotation":
                d = [min(v % 360, 360 - v % 360) for v in d]
            if any(v > tol for v in d):
                raise SystemExit("%s: %s.%s does not close its loop: %s vs %s" % (name, bone, ch, a, b))


# ---------------------------------------------------------------- legs
def leg_ik(fwd, up, hip, l1, l2):
    """Two-bone leg in the side plane: hip `hip` px above the ground, the foot end wanted `fwd` px ahead of the hip
    and `up` px above the ground. Returns (thigh X, shin X) in JSON degrees (thigh -X swings forward, shin +X bends
    the knee); a target out of reach straightens the leg toward it."""
    dx, dy = fwd, up - hip
    d = math.hypot(dx, dy)
    d = max(1e-6, min(d, l1 + l2 - 1e-4))
    phi = math.atan2(dx, -dy)
    knee = math.pi - math.acos(clamp((l1 * l1 + l2 * l2 - d * d) / (2 * l1 * l2), -1, 1))
    alpha = math.acos(clamp((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d), -1, 1))
    return -math.degrees(phi + alpha), math.degrees(knee)


def foot_path(u, step, stance=0.6, lift=3.0, toe=0.0):
    """Where a foot is over one cycle (u in 0..1, 0 = it touches down): on the ground sliding back from +step/2 to
    -step/2 (stance: it stays put while the body passes over it), then lifted and carried forward on an eased arc.
    Returns (fwd, up, on_ground 0..1)."""
    u %= 1.0
    if u < stance:
        v = u / stance
        return step / 2 - step * v, 0.0, 1.0
    v = (u - stance) / (1 - stance)
    e = v * v * (3 - 2 * v)
    return -step / 2 + step * e, lift * math.sin(math.pi * v) ** 1.2 + toe * math.sin(math.pi * v * 0.5), 0.0


def hip_height(feet, rest, l1, l2, slack=0.4):
    """The highest the hips can ride with every grounded foot still reaching the ground (feet: [(fwd, up, ground)])."""
    h = rest
    for f, up, g in feet:
        if g > 0:
            h = min(h, math.sqrt(max(0.0, (l1 + l2 - slack) ** 2 - f * f)))
    return h
