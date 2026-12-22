#!/usr/bin/env python3
"""Vaulter, animation pass: a fat chorus-husk inchworm, slow and patient on the ground, a spring when it leaps.

Run after vaulter.py (which rewrites the model and its first clips): python3 scripts/models/vaulter_anims.py
Every clip below replaces the one of the same name.

Its walk is a true inchworm loop with planted ends: the front prolegs hold while the back end draws up under a rising
hump, then the back prolegs hold while the front reaches out and the hump falls. Each sample solves the middle
segment's rise and tilt (FK over the real model, animcheck.Rig) so both ends touch the ground (or the moving end
lifts just clear), and the root slides so the end that holds stays put in the world while the entity moves at a steady
speed. The leap is charge (the renderer scales the held arch by the charge; this clip adds a tremble and a quickening
pulse on channels it does not scale), a snap straight with stretch and a whip down the body, a glide like a falling
leaf, and a landing squash that runs front to back.
Directions in the JSON: +X pitches a front bone nose-down; a back bone droops its far end on -X.
"""
import math

import numpy as np

from animlib import TAU, Base, add, bump, env, fresh, sn, write
from animcheck import Rig
from gaitlib import Table, jiggle_once, smooth

M = "vaulter"
rig = Rig(M)
FRONT = ["seg_f1", "seg_f2", "seg_f3", "head"]
BACK = ["seg_b1", "seg_b2", "seg_b3", "tail"]
SEGS = ["seg_mid"] + FRONT + BACK
ORDER = ["tail", "seg_b3", "seg_b2", "seg_b1", "seg_mid", "seg_f1", "seg_f2", "seg_f3", "head"]  # tail to head
SEG = 7
HEAD_FOOT = np.array([0.0, 0.0, -28.0, 1.0])   # bottom of the head's prolegs (z_of(8)), in the leg bone's space
TAIL_FOOT = np.array([0.0, 0.0, 28.0, 1.0])


def seg(u, a, b):
    return 0.0 if u <= a else 1.0 if u >= b else smooth((u - a) / (b - a))


def win(u, a, b):
    return math.sin(math.pi * (u - a) / (b - a)) if a < u < b else 0.0


def soles(af, ab, tilt, extra):
    """How each pair of prolegs turns to undo the pitch of the segment it hangs from."""
    f3, b3 = extra.get("seg_f3", 0), extra.get("seg_b3", 0)
    return {"leg_head": -(tilt + 4 * af + f3 + extra["head"]), "leg_seg_f3": -(tilt + 3 * af + f3),
            "leg_tail": -(tilt - 4 * ab + b3 + extra["tail"]), "leg_seg_b3": -(tilt - 3 * ab + b3)}


def ends(af, ab, rise, tilt, extra=None):
    """Head and tail foot positions (y, z) for a front arch angle af and back angle ab per link, the middle raised by
    rise and pitched by tilt; extra: {bone: rot} added."""
    ov = {"seg_mid": ((tilt, 0, 0), (0, rise, 0), (1, 1, 1))}
    for b in FRONT:
        ov[b] = ((af + (extra or {}).get(b, 0), 0, 0), (0, 0, 0), (1, 1, 1))
    for b in BACK:
        ov[b] = ((-ab + (extra or {}).get(b, 0), 0, 0), (0, 0, 0), (1, 1, 1))
    if extra:   # the prolegs keep their soles level
        for leg, v in soles(af, ab, tilt, extra).items():
            ov[leg] = ((v, 0, 0), (0, 0, 0), (1, 1, 1))
    m = rig.matrices({}, 0, ov)
    h = m["leg_head"] @ HEAD_FOOT
    t = m["leg_tail"] @ TAIL_FOOT
    return h[1], h[2], t[1], t[2]


def solve_body(af, ab, yh, yt, guess=(0.0, 0.0), extra=None):
    """The middle's rise and tilt that set the head foot at height yh and the tail foot at yt."""
    p = np.array(guess, dtype=float)
    for _ in range(25):
        h, _, t, _ = ends(af, ab, p[0], p[1], extra)
        err = np.array([yh - h, yt - t])
        if np.abs(err).max() < 1e-3:
            break
        J = np.zeros((2, 2))
        for i in range(2):
            d = np.zeros(2)
            d[i] = 0.05
            h2, _, t2, _ = ends(af, ab, *(p + d), extra)
            J[:, i] = [(h2 - h) / 0.05, (t2 - t) / 0.05]
        p += np.linalg.solve(J, err)
    return p


def table_mod(length, rows):
    tab = Table(length, rows)
    return lambda t, b: [x + y for x, y in zip(b, tab(t))]


clips = {}

# ------------------------------------------------------------------ walk and gallop: the inchworm loop
def inch(WALK_L, A, N, lift=1.0, level_ends=(2.55, 1.0)):
    """One inchworm loop of WALK_L seconds bending A degrees a link at the top of the hump; returns (clip, px a loop).
    level_ends: of the four links' bend, how many the outermost link (head, tail) and the one before it take back: the hump
    stands on both ends laid along the ground, as an inchworm's does, and the face, feelers and claspers stay out of it."""
    rows = {b: [] for b in SEGS}
    pos_mid, pos_root, legs = [], [], {b: [] for b in ("leg_tail", "leg_seg_b3", "leg_seg_f3", "leg_head")}
    geo = []
    guess = (0.0, 0.0)
    for i in range(N + 1):
        u = i / N
        ab = A * (seg(u, 0.0, 0.42) - seg(u, 0.6, 1.0))        # the back end draws up first...
        af = A * (seg(u, 0.08, 0.5) - seg(u, 0.5, 0.92))       # ...the front straightens first as it reaches
        yt = 1.1 * lift * win(u, 0.03, 0.47)                          # the end that moves lifts just clear
        yh = 1.3 * lift * win(u, 0.53, 0.97)
        # the reaching head lifts its nose, the tail its tip; and as the body bends down to them, both ends level themselves
        extra = {"head": -10 * win(u, 0.5, 1.0) - level_ends[0] * af, "tail": 6 * win(u, 0.0, 0.5) + level_ends[0] * ab,
                 "seg_f3": -level_ends[1] * af, "seg_b3": level_ends[1] * ab}
        rise, tilt = solve_body(af, ab, yh, yt, guess, extra)
        guess = (rise, tilt)
        _, zh, _, zt = ends(af, ab, rise, tilt, extra)
        geo.append((u, af, ab, rise, tilt, zh, zt, extra))
    zh0, zt0 = geo[0][5], geo[0][6]
    half = N // 2
    S = (geo[half][5] - zh0) + (zt0 - geo[half][6])   # one cycle's ground: the head end's draw plus the tail end's reach
    for i, (u, af, ab, rise, tilt, zh, zt, extra) in enumerate(geo):
        if i <= half:   # the head holds: its world z stays put while the entity advances S*u
            dz = S * u + zh0 - zh
        else:           # the tail holds
            dz_half = S * 0.5 + zh0 - geo[half][5]
            dz = dz_half + S * (u - 0.5) - (zt - geo[half][6])
        for b in FRONT:
            rows[b].append([af + extra.get(b, 0), 0, 0])
        for b in BACK:
            rows[b].append([-ab + extra.get(b, 0), 0, 0])
        rows["seg_mid"].append([tilt, 0, 0])
        pos_mid.append([0, rise, 0])
        pos_root.append([0, 0, dz])
        level = soles(af, ab, tilt, extra)
        # prolegs: the moving end's swing forward, the holding end's push back
        for b, ph in (("leg_tail", 0.0), ("leg_seg_b3", 0.04), ("leg_seg_f3", 0.5), ("leg_head", 0.54)):
            legs[b].append([level[b] - 28 * win((u - ph) % 1, 0.0, 0.46) + 4 * win((u - ph) % 1, 0.5, 1.0), 0, 0])
    L = WALK_L
    mods = {b: {"rotation": table_mod(L, rows[b])} for b in SEGS}
    mods["seg_mid"]["position"] = table_mod(L, pos_mid)
    mods["root"] = {"position": table_mod(L, pos_root)}
    for b, r in legs.items():
        mods[b] = {"rotation": table_mod(L, r)}
    # a slow peristaltic swell travelling tail to head, and a little side to side sway that lags down the body
    for k, b in enumerate(ORDER):
        mods.setdefault(b, {})["scale"] = (lambda k: lambda t, base: [1 + 0.05 * sn(L, t, -k * 0.5), 1, 1])(k)  # width only: height would lift the feet
        if b != "seg_mid":
            r = mods[b]["rotation"]
            mods[b]["rotation"] = (lambda r, k: lambda t, base: [v + w for v, w in zip(r(t, base), [0, 1.6 * sn(L, t, -k * 0.6), 0])])(r, k)
    for s, sx in SIDES:   # the feelers bounce with the reach and trail it, the claspers squeeze as the tail takes hold
        mods[f"feeler_{s}"] = {"rotation": (lambda sx: add(lambda t: [-8 + 11 * sn(L, t, 0.5 + 0.35 * sx), sx * (6 + 5 * sn(L, t, 1.2)), 0]))(sx)}
        mods[f"feeler_{s}_tip"] = {"rotation": (lambda sx: add(lambda t: [15 * sn(L, t, -0.5 + 0.35 * sx), 0, 0]))(sx)}
        mods[f"clasper_{s}"] = {"rotation": (lambda sx: add(lambda t: [0, sx * 10 * sn(L, t, 2.6), 0]))(sx)}
    return fresh(L, mods, steps=N), S


WALK_L, WALK_A = 0.85, 26.65
GALLOP_L, GALLOP_A = 0.6, 36.05
SIDES = (("l", -1), ("r", 1))  # -Y turns a part outward on the left side
clips["walk"], S = inch(WALK_L, WALK_A, 48)
clips["gallop"], S_GALLOP = inch(GALLOP_L, GALLOP_A, 40, lift=1.4)


# ------------------------------------------------------------------ swelling
LEG_OF = {"leg_tail": "tail", "leg_seg_b3": "seg_b3", "leg_seg_f3": "seg_f3", "leg_head": "head"}


def swell(mods, want):
    """Scale segment k (ORDER, tail to head) to want(k, t) -> [x, y, z] of its own size. The segments are a chain, so
    each is keyed relative to its parent's (a scale on every bone would multiply up towards the ends), and the prolegs
    slide in and out of the body so their feet stay on the ground."""
    def rel(k):
        parent = k + 1 if k < 4 else k - 1
        if k == 4:
            return lambda t, base: list(want(k, t))
        return lambda t, base: [a / b for a, b in zip(want(k, t), want(parent, t))]

    for k, b in enumerate(ORDER):
        mods.setdefault(b, {})["scale"] = rel(k)
    for leg, b in LEG_OF.items():
        k = ORDER.index(b)
        mods.setdefault(leg, {})["position"] = (lambda k: lambda t, base: [0, 6 * (1 - 1 / want(k, t)[1]), 0])(k)
    return mods


# ------------------------------------------------------------------ idles
SHUT = 2.9                     # a lid's Y scale that closes the eye (it hangs from its top edge)


def blink(*at):
    """A lid's scale with blinks at these times: shut in 0.07 s, open in 0.12."""
    shut = lambda t: max(max(0.0, 1 - (a - t) / 0.07 if t < a else 1 - (t - a) / 0.12) for a in at)
    return lambda t, b: [1, 1 + (SHUT - 1) * shut(t), 1]


def face_idle(mods, L):
    """The feelers stir out of step, their tips after them, the mandibles work now and then, and it blinks."""
    for s, sx in SIDES:
        p = 0.0 if s == "l" else 1.9
        mods[f"feeler_{s}"] = {"rotation": (lambda sx, p: add(lambda t: [8 * sn(L / 2, t, p), sx * 9 * sn(L, t, p + 0.6), 0]))(sx, p)}
        mods[f"feeler_{s}_tip"] = {"rotation": (lambda sx, p: add(lambda t: [14 * sn(L / 2, t, p - 0.9), sx * 8 * sn(L, t, p - 0.2), 0]))(sx, p)}
        mods[f"mandible_{s}"] = {"rotation": (lambda sx: add(lambda t: [0, sx * 14 * (bump(L * 0.55, 0.12)(t) + bump(L * 0.55 + 0.26, 0.12)(t)), 0]))(sx)}
        mods[f"lid_{s}"] = {"scale": blink(L * 0.31, L * 0.8, L * 0.8 + 0.24)}
        mods[f"clasper_{s}"] = {"rotation": (lambda sx, p: add(lambda t: [0, sx * 7 * sn(L, t, 2.2 + p * 0.3), 0]))(sx, p)}


def idle_base(L, extra=None, steps=None, stretch=None):
    """Breathing as a ripple you can watch run from tail to head: each segment swells after the one behind it. The front
    end noses from side to side with a pause at each, the body bending after it; the tail wags out of step. extra adds to these rotations, and stretch(k, t) multiplies the segments' size, so
    every variation that eases in and out of its own motion ends exactly where the main idle starts."""
    nose = lambda t: math.sin(TAU * t / L + 0.45 * math.sin(2 * TAU * t / L))
    size = stretch or (lambda k, t: [1, 1, 1])
    mods = swell({}, lambda k, t: [a * b for a, b in zip(
        [1 + 0.075 * sn(L / 2, t, -k * 0.55), 1 + 0.12 * sn(L / 2, t, -k * 0.55), 1], size(k, t))])
    mods["head"]["rotation"] = add(lambda t: [-4 - 5 * sn(L / 2, t, 0.8), 11 * nose(t), 3 * nose(t)])
    mods["seg_f3"]["rotation"] = add(lambda t: [0, 5 * nose(t - 0.12), 0])
    mods["seg_f2"]["rotation"] = add(lambda t: [0, 2.5 * nose(t - 0.24), 0])
    mods["tail"]["rotation"] = add(lambda t: [2 + 2 * sn(L / 2, t, 2.0), 10 * sn(L, t, 2.0), 0])
    mods["seg_b3"]["rotation"] = add(lambda t: [0, 4 * sn(L, t, 2.4), 0])
    face_idle(mods, L)
    for b, ch in (extra or {}).items():
        for c, fn in ch.items():
            old = mods.setdefault(b, {}).get(c)
            mods[b][c] = (lambda old, fn: lambda t, base: fn(t, old(t, base)))(old, fn) if old else fn
    return fresh(L, mods, steps=steps)


L = 4.0
clips["idle"] = idle_base(L)

# Rear: the front third lifts clear of the ground and sways, feeling the air, then sets down again.
L = 7.0
e = env(L, 0.2, 0.25)
sw = lambda t: math.sin(TAU * t / 3.5)
rear = {"seg_f1": -8, "seg_f2": -14, "seg_f3": -10, "head": 6}
ex = {b: {"rotation": (lambda a, k: add(lambda t: [a * e(t) + 2 * sn(1.75, t, k) * e(t), 10 * sw(t - 0.2 * k) * e(t) * (k + 1) / 4, 0]))(a, k)}
      for k, (b, a) in enumerate(rear.items())}
ex["seg_mid"] = {"position": add(lambda t: [0, 0, 0]), "rotation": add(lambda t: [-1 * e(t), 0, 0])}
ex["leg_head"] = {"rotation": add(lambda t: [-20 * e(t) + 6 * sn(0.9, t) * e(t), 0, 0])}
ex["leg_seg_f3"] = {"rotation": add(lambda t: [-15 * e(t) + 5 * sn(0.8, t, 1) * e(t), 0, 0])}
clips["idle_rear"] = idle_base(L, ex, steps=70)

# Stretch: it pulls itself long (the segments draw out one after another from the tail), holds, and contracts back.
L = 6.0
st = lambda t, k: env(L, 0.25, 0.3, start=0.4 + 0.12 * k, end=4.6 + 0.08 * k)(t)
ex = {"head": {"rotation": add(lambda t: [-8 * st(t, 8), 0, 0])}}
ex["root"] = {"position": add(lambda t: [0, 0, -2.5 * (st(t, 8) - st(t, 0))])}
clips["idle_stretch"] = idle_base(L, ex, steps=60, stretch=lambda k, t: [1 - 0.07 * st(t, k), 1 - 0.1 * st(t, k), 1 + 0.2 * st(t, k)])

# Roll: a slow lean from side to side that runs down its length like a wave, as if settling its weight.
L = 6.0
e = env(L, 0.15, 0.2)
ex = {}
for k, b in enumerate(ORDER):
    ex[b] = {"rotation": (lambda k: add(lambda t: [0, 0, 9 * math.sin(TAU * t / L * 2 - k * 0.35) * e(t) * (0.4 if k != 4 else 1)]))(k)}
ex["seg_mid"]["rotation"] = add(lambda t: [0, 0, 7 * math.sin(TAU * t / L * 2 - 1.4) * e(t)])
clips["idle_roll"] = idle_base(L, ex, steps=60)

# ------------------------------------------------------------------ charge (held arch: the renderer scales its X and Y)
ARCH, ARCH_RISE = 22.5, 21
L = 1.2
mods = {"seg_mid": {"position": lambda t, b: [0, ARCH_RISE, 0], "rotation": lambda t, b: [0, 0, 3.0 * sn(0.15, t)],
                    "scale": lambda t, b: [1.06 + 0.06 * sn(L / 4, t), 0.95 - 0.06 * sn(L / 4, t), 1]}}
for k, b in enumerate(FRONT):
    mods[b] = {"rotation": (lambda k: lambda t, b0: [ARCH, 3.0 * sn(0.13, t, k), 2.2 * sn(0.17, t, 2 * k)])(k),
               "scale": (lambda k: lambda t, b0: [1 + 0.09 * sn(L / 4, t, -k * 0.6), 1 + 0.09 * sn(L / 4, t, -k * 0.6), 1])(k)}
for k, b in enumerate(BACK):
    mods[b] = {"rotation": (lambda k: lambda t, b0: [-ARCH, 3.0 * sn(0.14, t, k + 1), 2.2 * sn(0.16, t, 2 * k + 1)])(k),
               "scale": (lambda k: lambda t, b0: [1 + 0.09 * sn(L / 4, t, -k * 0.6 + 1), 1 + 0.09 * sn(L / 4, t, -k * 0.6 + 1), 1])(k)}
for b in ("leg_head", "leg_tail"):
    mods[b] = {"rotation": lambda t, b0: [0, 0, 4 * sn(0.11, t)]}  # gripping (on Z: X would be scaled away)
for s, sx in SIDES:   # feelers laid back out of the way of the ground, quivering; eyes narrowed
    mods[f"feeler_{s}"] = {"rotation": (lambda sx: lambda t, b0: [-88 + 5 * sn(0.15, t, sx), sx * -12, 0])(sx)}
    mods[f"feeler_{s}_tip"] = {"rotation": (lambda sx: lambda t, b0: [-22 + 7 * sn(0.15, t, sx - 0.8), 0, 0])(sx)}
    mods[f"lid_{s}"] = {"scale": lambda t, b0: [1, 1.7, 1]}
    mods[f"mandible_{s}"] = {"rotation": (lambda sx: lambda t, b0: [0, sx * (-3 + 3 * sn(0.12, t)), 0])(sx)}
clips["charge"] = fresh(L, mods, steps=48)

# ------------------------------------------------------------------ leap: snap straight from the arch, stretch, whip
L = 0.7
snap = lambda t: seg(t, 0.0, 0.09)
over = lambda t: math.sin(math.pi * min(1, t / 0.3)) * math.exp(-t / 0.25)
mods = {"root": {"rotation": add(lambda t: [-24 * snap(t) + 10 * seg(t, 0.15, 0.7), 0, 0])},
        "seg_mid": {"position": lambda t, b: [0, ARCH_RISE * (1 - snap(t)), 0]}}
for k, b in enumerate(FRONT):
    whip = lambda t, k=k: -8 * over(t - 0.03 * k)
    mods[b] = {"rotation": (lambda k, whip: lambda t, b0: [ARCH * (1 - snap(t)) + whip(t) + 3 * seg(t, 0.3, 0.7), 0, 0])(k, whip)}
for k, b in enumerate(BACK):
    whip = lambda t, k=k: 12 * over(t - 0.05 - 0.04 * k)
    mods[b] = {"rotation": (lambda k, whip: lambda t, b0: [-ARCH * (1 - snap(t)) + whip(t) - 3 * seg(t, 0.3, 0.7), 0, 0])(k, whip)}
for k, b in enumerate(ORDER):
    s = lambda t, k=k: math.exp(-((t - 0.12 - 0.015 * k) / 0.12) ** 2)
    mods.setdefault(b, {})["scale"] = (lambda s: lambda t, b0: [1 - 0.1 * s(t), 1 - 0.1 * s(t), 1 + 0.2 * s(t)])(s)
for b in ("leg_head", "leg_seg_f3", "leg_seg_b3", "leg_tail"):
    mods[b] = {"rotation": add(lambda t: [30 * seg(t, 0.05, 0.25), 0, 0])}
for s, sx in SIDES:   # the wind takes the feelers; its eyes go wide
    mods[f"feeler_{s}"] = {"rotation": (lambda sx: lambda t, b0: [-88 + 63 * seg(t, 0.03, 0.4), sx * -12 * (1 - snap(t)), 0])(sx)}
    mods[f"feeler_{s}_tip"] = {"rotation": lambda t, b0: [-22 - 25 * over(t - 0.04) if t > 0.04 else -22, 0, 0]}
    mods[f"lid_{s}"] = {"scale": lambda t, b0: [1, 1.7 - 1.2 * snap(t), 1]}
    mods[f"clasper_{s}"] = {"rotation": (lambda sx: add(lambda t: [0, sx * -14 * snap(t), 0]))(sx)}
clips["leap"] = fresh(L, mods, loop="hold", steps=42)

# Glide: flat and spread, the ends curled up, a slow ripple along it and a gentle roll, like a falling leaf.
L = 2.4
mods = {"root": {"rotation": add(lambda t: [5 + 2 * sn(L, t, 1), 0, 5 * sn(L, t)])}}
for k, b in enumerate(FRONT):
    mods[b] = {"rotation": (lambda k: add(lambda t: [(-7 if k == 3 else -2) + 5 * sn(L / 2, t, -k * 0.7), 2 * sn(L, t, -k * 0.5), 0]))(k)}
for k, b in enumerate(BACK):
    mods[b] = {"rotation": (lambda k: add(lambda t: [(7 if k == 3 else 2) + 5 * sn(L / 2, t, -(k + 4) * 0.7), -2 * sn(L, t, -k * 0.5), 0]))(k)}
for k, b in enumerate(ORDER):
    mods.setdefault(b, {})["scale"] = (lambda k: lambda t, b0: [1.12 + 0.02 * sn(L / 2, t, -k * 0.6), 0.9, 1])(k)
for b in ("leg_head", "leg_seg_f3", "leg_seg_b3", "leg_tail"):
    mods[b] = {"rotation": (lambda b: add(lambda t: [25 + 8 * sn(L / 2, t, len(b)), 0, 0]))(b)}
for s, sx in SIDES:
    mods[f"feeler_{s}"] = {"rotation": (lambda sx: add(lambda t: [-25 + 7 * sn(L / 4, t, sx), sx * 10, 0]))(sx)}
    mods[f"feeler_{s}_tip"] = {"rotation": (lambda sx: add(lambda t: [-20 + 12 * sn(L / 4, t, sx - 1), 0, 0]))(sx)}
    mods[f"lid_{s}"] = {"scale": lambda t, b0: [1, 0.5, 1]}
    mods[f"clasper_{s}"] = {"rotation": (lambda sx: add(lambda t: [0, sx * (-14 + 5 * sn(L / 2, t)), 0]))(sx)}
clips["glide"] = fresh(L, mods, steps=48)

# Land: front first, the squash runs back along the body, each segment overshooting as it recovers.
L = 0.8
mods = {"seg_mid": {"position": add(lambda t: [0, -2.2 * math.exp(-((t - 0.1) / 0.07) ** 2) + 0.6 * math.exp(-((t - 0.32) / 0.1) ** 2), 0])}}
for k, b in enumerate(reversed(ORDER)):  # head first
    hit = lambda t, k=k: math.exp(-((t - 0.05 - 0.03 * k) / 0.06) ** 2)
    rec = jiggle_once(lambda t, hit=hit: -hit(t), L, 3.2, 0.3)
    mods[b] = {"scale": (lambda hit, rec: lambda t, b0: [1 + 0.16 * hit(t) - 0.06 * rec(t), 1 - 0.25 * hit(t) + 0.1 * rec(t), 1 + 0.04 * hit(t)])(hit, rec)}
for b, sgn, k in (("head", 1, 0), ("seg_f3", 1, 1), ("tail", -1, 0), ("seg_b3", -1, 1)):
    mods[b]["rotation"] = add(lambda t, sgn=sgn, k=k: [sgn * (-10 * math.exp(-((t - 0.06 - 0.03 * k) / 0.06) ** 2) + 4 * math.exp(-((t - 0.3) / 0.1) ** 2)), 0, 0])
for s, sx in SIDES:
    mods[f"feeler_{s}"] = {"rotation": add(lambda t: [26 * bump(0.13, 0.12)(t) - 14 * bump(0.36, 0.14)(t), 0, 0])}
    mods[f"feeler_{s}_tip"] = {"rotation": add(lambda t: [34 * bump(0.18, 0.12)(t) - 24 * bump(0.42, 0.15)(t), 0, 0])}
    mods[f"lid_{s}"] = {"scale": blink(0.12)}
clips["land"] = fresh(L, mods, loop=False, steps=48)

# ------------------------------------------------------------------ eat, refuse, sit, hurt, death
# Eat: the front end dips to the berry, the blunt end works at it in quick bites, each one rippling back a little way.
L = 1.4
e = env(L, 0.15, 0.2)
bite = lambda t, k: 0.5 + 0.5 * math.sin(TAU * t / 0.22 - k * 0.9)
mods = {}
for k, (b, a) in enumerate((("seg_f1", -12), ("seg_f2", 3), ("seg_f3", 13), ("head", 15))):
    mods[b] = {"rotation": (lambda a, k: add(lambda t: [a * e(t) + (3 - k * 0.5) * bite(t, 3 - k) * e(t) * (k / 3), 0, 0]))(a, k)}
mods["head"]["scale"] = lambda t, b: [1 + 0.07 * bite(t, 0) * e(t), 1 - 0.06 * bite(t, 0) * e(t), 1 + 0.04 * bite(t, 0) * e(t)]
mods["seg_mid"] = {"scale": lambda t, b: [1 + 0.02 * bite(t, 3) * e(t), 1 + 0.03 * bite(t, 3) * e(t), 1]}
for s, sx in SIDES:   # the mandibles do the biting, the feelers pat the berry
    mods[f"mandible_{s}"] = {"rotation": (lambda sx: add(lambda t: [0, sx * 30 * (1 - bite(t, 0)) * e(t), 0]))(sx)}
    mods[f"feeler_{s}"] = {"rotation": (lambda sx: add(lambda t: [(-20 + 12 * sn(0.44, t, sx)) * e(t), -sx * 10 * e(t), 0]))(sx)}
    mods[f"feeler_{s}_tip"] = {"rotation": (lambda sx: add(lambda t: [10 * sn(0.44, t, sx - 0.8) * e(t), 0, 0]))(sx)}
    mods[f"lid_{s}"] = {"scale": lambda t, b: [1, 1 + 0.9 * e(t), 1]}
clips["eat"] = fresh(L, mods, loop=False, steps=56)

# Refuse: stared at, it flinches the front end up and back, then turns it away with a shudder down its length.
L = 1.0
up = lambda t: math.exp(-((t - 0.12) / 0.1) ** 2)
away = env(L, 0.3, 0.3, start=0.1)
mods = {}
for k, b in enumerate(FRONT):
    mods[b] = {"rotation": (lambda k: add(lambda t: [-(16 - 2 * k) * up(t) - 6 * away(t), (6 + 5 * k) * away(t), 0]))(k)}
for k, b in enumerate(ORDER):
    mods.setdefault(b, {})["scale"] = (lambda k: lambda t, b0: [1 + 0.05 * math.sin(TAU * t / 0.12) * math.exp(-((t - 0.3 - 0.03 * k) / 0.15) ** 2), 1, 1])(k)
for s, sx in SIDES:
    mods[f"feeler_{s}"] = {"rotation": (lambda sx: add(lambda t: [-40 * away(t) - 15 * up(t), 0, 0]))(sx)}
    mods[f"feeler_{s}_tip"] = {"rotation": add(lambda t: [-24 * away(t - 0.06), 0, 0])}
    mods[f"lid_{s}"] = {"scale": lambda t, b0: [1, 1 + 1.6 * away(t), 1]}
clips["refuse"] = fresh(L, mods, loop=False, steps=50)

# Sit (tamed, told to stay): curled into a loose C, plate level, breathing as a slow ripple, its head resting.
L = 5.0
mods = {"seg_mid": {"position": add(lambda t: [0, -1, 0])}}
for k, b in enumerate(FRONT):
    mods[b] = {"rotation": (lambda k: add(lambda t: [2 if k == 3 else 0, -22 - (4 if k == 3 else 0) + 3.5 * sn(L, t, k * 0.5), 0]))(k)}
for k, b in enumerate(BACK):
    mods[b] = {"rotation": (lambda k: add(lambda t: [0, 20 + 3.5 * sn(L, t, 2 + k * 0.5), 0]))(k)}
swell(mods, lambda k, t: [1 + 0.07 * sn(L / 2, t, -k * 0.5), 1 + 0.11 * sn(L / 2, t, -k * 0.5), 1])
for s, sx in SIDES:
    mods[f"feeler_{s}"] = {"rotation": (lambda sx: add(lambda t: [12 + 5 * sn(L, t, sx), sx * (8 + 6 * sn(L, t, sx + 1)), 0]))(sx)}
    mods[f"feeler_{s}_tip"] = {"rotation": (lambda sx: add(lambda t: [8 + 8 * sn(L / 2, t, sx - 0.8), 0, 0]))(sx)}
    mods[f"lid_{s}"] = {"scale": lambda t, b0: [1, max(1.5, blink(1.6, 3.9)(t, b0)[1]), 1]}
for leg in LEG_OF:   # let down a pixel onto its feet, not through the floor
    mods[leg]["position"] = (lambda fn: lambda t, b0: [x + y for x, y in zip(fn(t, b0), (0, 1, 0))])(mods[leg]["position"])
clips["sit"] = fresh(L, mods, steps=50)

# Hurt: a flinch that runs from the middle out to both ends, the ends jerking up.
L = 0.5
mods = {}
for b in ORDER:
    k = abs(ORDER.index(b) - 4)
    h = lambda t, k=k: math.exp(-((t - 0.05 - 0.025 * k) / 0.06) ** 2)
    mods[b] = {}
    if b in FRONT:
        mods[b]["rotation"] = (lambda h: add(lambda t: [-14 * h(t), 0, 0]))(h)
    elif b in BACK:
        mods[b]["rotation"] = (lambda h: add(lambda t: [14 * h(t), 0, 0]))(h)
ripple = lambda k, t: math.exp(-((t - 0.05 - 0.025 * abs(k - 4)) / 0.06) ** 2)
swell(mods, lambda k, t: [1 + 0.22 * ripple(k, t), 1 - 0.3 * ripple(k, t), 1 - 0.08 * ripple(k, t)])
for s, sx in SIDES:
    mods[f"feeler_{s}"] = {"rotation": (lambda sx: add(lambda t: [-45 * bump(0.12, 0.11)(t) + 12 * bump(0.3, 0.1)(t), 0, 0]))(sx)}
    mods[f"feeler_{s}_tip"] = {"rotation": add(lambda t: [-30 * bump(0.17, 0.11)(t) + 18 * bump(0.35, 0.1)(t), 0, 0])}
    mods[f"mandible_{s}"] = {"rotation": (lambda sx: add(lambda t: [0, sx * 32 * bump(0.12, 0.11)(t), 0]))(sx)}
    mods[f"lid_{s}"] = {"scale": lambda t, b0: [1, 1 + 1.9 * bump(0.12, 0.12)(t), 1]}
clips["hurt"] = fresh(L, mods, loop=False, steps=30)

# Death: it rears, writhes once, curls tight and rolls onto its side, the last segments twitching.
L = 1.4
curl = lambda t: seg(t, 0.35, 1.0)
roll = lambda t: seg(t, 0.5, 1.0)
rear = bump(0.18, 0.18)
mods = {"root": {"rotation": add(lambda t: [0, 0, 90 * roll(t) + 6 * bump(1.05, 0.08)(t)]), "position": add(lambda t: [0, 5 * roll(t), 0])}}
for k, b in enumerate(FRONT):
    mods[b] = {"rotation": (lambda k: add(lambda t: [-12 * rear(t) + 30 * curl(t), 8 * math.sin(TAU * t / 0.5 + k) * bump(0.35, 0.2)(t), 0]))(k)}
for k, b in enumerate(BACK):
    mods[b] = {"rotation": (lambda k: add(lambda t: [-28 * curl(t) + (5 * math.sin(TAU * t / 0.2) * bump(1.2, 0.12)(t) if k == 3 else 0), -8 * math.sin(TAU * t / 0.5 + k) * bump(0.35, 0.2)(t), 0]))(k)}
for s, sx in SIDES:   # the eyes close last
    mods[f"feeler_{s}"] = {"rotation": (lambda sx: add(lambda t: [-20 * rear(t) - 60 * curl(t), 0, 0]))(sx)}
    mods[f"feeler_{s}_tip"] = {"rotation": add(lambda t: [-20 * curl(t - 0.1), 0, 0])}
    mods[f"mandible_{s}"] = {"rotation": (lambda sx: add(lambda t: [0, sx * (30 * rear(t) + 12 * curl(t)), 0]))(sx)}
    mods[f"lid_{s}"] = {"scale": lambda t, b0: [1, 1 + (SHUT - 1) * seg(t, 0.95, 1.3), 1]}
clips["death"] = fresh(L, mods, loop="hold", steps=56)  # set on the ground below, once grounded() is there

# ------------------------------------------------------------------ moods (played by mood name)
UNIT = {"rotation": [0.0] * 3, "position": [0.0] * 3, "scale": [1.0] * 3}


def first_keys(clip):
    return {b: {c: next(iter(fr.values()))["post"]["vector"] for c, fr in ch.items()} for b, ch in clip["bones"].items()}


def pin(clip, start, end, ease=0.1):
    """Bend a clip's first and last keys onto two poses ({bone: {channel: vec}}) exactly, over `ease` seconds."""
    ln = clip["animation_length"]
    for goal, near in ((start, lambda t: t), (end, lambda t: ln - t)):
        for b in set(clip["bones"]) | set(goal):
            for c in UNIT:
                want, fr = goal.get(b, {}).get(c, UNIT[c]), clip["bones"].setdefault(b, {}).get(c)
                if not fr and max(abs(x - y) for x, y in zip(want, UNIT[c])) < 1e-3:
                    continue
                if not fr or len(fr) == 1:
                    v = next(iter(fr.values()))["post"]["vector"] if fr else UNIT[c]
                    fr = {("%.4f" % (ln * i / 20) if i else "0.0"): {"post": {"vector": list(v)}, "lerp_mode": "catmullrom"} for i in range(21)}
                clip["bones"][b][c] = fr
                key = min(fr, key=lambda k: near(float(k)))
                gap = [w - v for w, v in zip(want, fr[key]["post"]["vector"])]
                if c == "rotation":
                    gap = [(d + 180) % 360 - 180 for d in gap]   # a whole turn is no difference
                for k, f in fr.items():
                    w = 1 - seg(near(float(k)), 0.0, ease)
                    if w > 0:
                        f["post"]["vector"] = [round(v + g * w, 3) for v, g in zip(f["post"]["vector"], gap)]
        clip["bones"] = {b: ch for b, ch in clip["bones"].items() if ch}
    return clip


IDLE0 = first_keys(clips["idle"])
FEET = [f"foot_{b}_{s}" for b in LEG_OF.values() for s in "lr"]


def lows(clip, feet=False):
    """(key, lowest point of the body) at every key of the root's position track; feet too if asked."""
    base = Base(clip)
    out = []
    for key in clip["bones"]["root"]["position"]:
        t = min(float(key), clip["animation_length"] - 1e-6)
        ov = {b: (base.at(b, "rotation", t), base.at(b, "position", t), base.at(b, "scale", t)) for b in rig.bones}
        m = rig.matrices({}, 0, ov)
        lo = min((m[b] @ np.array([-x, y, z, 1.0]))[1] for b, x, y, z in (CORNERS_ALL if feet else CORNERS))
        out.append((key, lo))
    return out


CORNERS_ALL = [(b, c["origin"][0] + c["size"][0] * i, c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * k)
               for b, bone in rig.bones.items() for c in bone.get("cubes", []) for i in (0, 1) for j in (0, 1) for k in (0, 1)]
CORNERS = [c for c in CORNERS_ALL if not c[0].startswith("foot_")]


def grounded(clip, feet=False, gap=0.0):
    """Raise the root just enough that the body never dips under the floor (the feet stay down: the legs give way)."""
    if len(clip["bones"].get("root", {}).get("position", {})) < 2:
        L_, n = clip["animation_length"], 60
        clip["bones"].setdefault("root", {})["position"] = {("%.4f" % (L_ * i / n) if i else "0.0"): {"post": {"vector": [0, 0, 0]}, "lerp_mode": "catmullrom"} for i in range(n + 1)}
    lift = {k: 0.08 * math.log(1 + math.exp(min(600, (gap - lo) / 0.08))) for k, lo in lows(clip, feet)}
    if max(lift.values()) < 0.02:
        return clip
    for k, f in clip["bones"]["root"]["position"].items():
        f["post"]["vector"][1] = round(f["post"]["vector"][1] + lift[k], 3)
    if not feet:
        for leg in LEG_OF:
            fr = clip["bones"].get(leg, {}).get("position")
            if fr and len(fr) == len(lift):
                for k, f in fr.items():
                    f["post"]["vector"][1] = round(f["post"]["vector"][1] - lift[k], 3)
    return clip


def unwind(clip, t):
    """The root has turned right over by t: snap its keys back to 0 there (the same pose), so whatever plays next has no
    whole turn to blend out of."""
    fr = {k: f for k, f in clip["bones"]["root"]["rotation"].items() if float(k) < t}
    z = lambda v: {"post": {"vector": v}, "lerp_mode": "linear"}
    fr["%.4f" % t] = z([0, 0, 360])
    fr["%.4f" % (t + 0.0001)] = z([0, 0, 0])
    fr["%.4f" % clip["animation_length"]] = z([0, 0, 0])
    clip["bones"]["root"]["rotation"] = fr
    return clip


def mood(L, ex, steps, stretch=None, sink=None, loop=False, start=None, end=None, give=True):
    """A clip from the main idle's first pose plus ex {bone: {channel: fn(t) -> [x, y, z]}} (rotations and positions add;
    a lid's scale is given outright), its segments sized by stretch(k, t) (k from the tail), the body let down
    by sink(t) px with the feet staying where they are. Ends on the idle's first pose unless told otherwise."""
    size = stretch or (lambda k, t: [1, 1, 1])
    sink = sink or (lambda t: 0.0)
    mods = swell({}, lambda k, t: [a * b for a, b in zip([1 + 0.075 * math.sin(-k * 0.55), 1 + 0.12 * math.sin(-k * 0.55), 1], size(k, t))])
    for b, ch in IDLE0.items():
        if "rotation" in ch:
            mods.setdefault(b, {})["rotation"] = (lambda v: lambda t, base: v)(ch["rotation"])
    ex = {b: dict(ch) for b, ch in ex.items()}
    old = ex.setdefault("root", {}).get("position", lambda t: [0, 0, 0])
    ex["root"]["position"] = lambda t: [x + y for x, y in zip(old(t), [0, -sink(t), 0])]
    for leg in LEG_OF:
        was = ex.setdefault(leg, {}).get("position", lambda t: [0, 0, 0])
        ex[leg]["position"] = (lambda was: lambda t: [x + y for x, y in zip(was(t), [0, sink(t), 0])])(was)
    for b, ch in ex.items():
        for c, fn in ch.items():
            was = mods.setdefault(b, {}).get(c)
            if c == "scale":
                mods[b][c] = (lambda fn: lambda t, base: fn(t))(fn)
            else:
                mods[b][c] = (lambda was, fn: lambda t, base: [x + y for x, y in zip(was(t, base) if was else base, fn(t))])(was, fn)
    clip = fresh(L, mods, loop=loop, steps=steps)
    clip = grounded(clip) if give else grounded(clip, feet=True, gap=-0.2)   # give: the legs fold under a lowered body
    return clip if loop is True else pin(clip, start or IDLE0, end or IDLE0)


def lids(fn):
    """Both lids at fn(t): 0 as at rest, 1 shut, negative wide open."""
    return {f"lid_{s}": {"scale": (lambda d: lambda t: [1, 1 + (SHUT - 1 if fn(t - d) > 0 else 0.8) * fn(t - d), 1])(0.0 if s == "l" else 0.015)} for s, _ in SIDES}


def pairs(name, fn, lag=0.03):
    """A left and right part moved by fn(t) -> (x, outward y, z), the right a hair later."""
    return {name % s: {"rotation": (lambda sx, d: lambda t: [fn(t - d)[0], sx * fn(t - d)[1], sx * fn(t - d)[2]])(sx, 0.0 if s == "l" else lag)} for s, sx in SIDES}


clips["death"] = grounded(clips["death"], feet=True)

# Doze (6 s): coiled up like a dropped ribbon, head by its tail, belly on the ground, eyes shut, feelers slack; a long
# breath rolls from the middle out to both ends, and once a feeler and the mandibles stir in a dream.
COIL = {"seg_f1": (0, -25, 0), "seg_f2": (0, -29, 0), "seg_f3": (0, -31, 0), "head": (1, -27, -3),
        "seg_b1": (0, 25, 0), "seg_b2": (0, 29, 0), "seg_b3": (0, 32, 0), "tail": (-1, 36, 0)}
SAG = [1.05, 0.93, 1.0]
SINK = 1.45


def deep(k, t, L=6.0):
    s = 0.5 + 0.5 * math.sin(TAU * t / L - abs(k - 4) * 0.35 - 1.2)
    return [SAG[0] + 0.06 * s, SAG[1] + 0.16 * s, 1]


FEELER_REST, TIP_REST = (30, 22, 0), (20, 0, 0)
L = 6.0
ex = {b: {"rotation": (lambda v, k: lambda t: [v[0], v[1] + 1.2 * sn(L, t, k), v[2]])(v, k)} for k, (b, v) in enumerate(COIL.items())}
ex.update(pairs("feeler_%s", lambda t: (FEELER_REST[0] + 2 * sn(L, t, 0.4), FEELER_REST[1] + 3 * sn(L, t, 1), 0), 0.4))
ex.update(pairs("feeler_%s_tip", lambda t: (TIP_REST[0] + 4 * sn(L, t, -0.3), 0, 0), 0.4))
ex["feeler_l_tip"] = {"rotation": lambda t: [TIP_REST[0] + 4 * sn(L, t, -0.3) - 26 * bump(3.9, 0.13)(t) - 15 * bump(4.2, 0.13)(t), 0, 0]}
ex.update(pairs("mandible_%s", lambda t: (0, 16 * (bump(3.95, 0.12)(t) + bump(4.25, 0.12)(t) + 0.6 * bump(4.55, 0.12)(t)), 0)))
ex.update(lids(lambda t: 1.0))
clips["doze"] = mood(L, ex, 60, stretch=deep, sink=lambda t: SINK, loop=True)
DOZE0 = first_keys(clips["doze"])
DOZE_EX0 = {b: {c: fn(0.0) for c, fn in ch.items()} for b, ch in ex.items()}


def coil(front, back, soft):
    """The doze's pose by weights: front(k, t), back(k, t) for how far each end has curled in, soft(t) for the face."""
    out = {b: {"rotation": (lambda b, k: lambda t: [v * front(k, t) for v in DOZE_EX0[b]["rotation"]])(b, k)} for k, b in enumerate(FRONT)}
    out.update({b: {"rotation": (lambda b, k: lambda t: [v * back(k, t) for v in DOZE_EX0[b]["rotation"]])(b, k)} for k, b in enumerate(BACK)})
    for n in ("feeler_%s", "feeler_%s_tip", "mandible_%s"):
        for s, _ in SIDES:
            out[n % s] = {"rotation": (lambda b: lambda t: [v * soft(t) for v in DOZE_EX0[b]["rotation"]])(n % s)}
    return out


def plus(ex, more):
    """ex with more's rotations and positions added (scales replaced)."""
    out = {b: dict(ch) for b, ch in ex.items()}
    for b, ch in more.items():
        for c, fn in ch.items():
            was = out.setdefault(b, {}).get(c)
            out[b][c] = fn if was is None or c == "scale" else (lambda was, fn: lambda t: [x + y for x, y in zip(was(t), fn(t))])(was, fn)
    return out


# Doze in (2 s): it lifts its nose in a yawn, swings the front end round and sets it down, walks the tail in after it, and
# lets its weight go, the middle first; the eyes droop, jerk half open and close.
L = 2.0
yawn = bump(0.36, 0.34)
liftf, liftb = lambda t: math.sin(math.pi * seg(t, 0.3, 1.15)), lambda t: math.sin(math.pi * seg(t, 0.75, 1.55))
sag = lambda t: seg(t, 1.35, 1.85) + 0.12 * bump(1.86, 0.12)(t)
ex = plus(coil(lambda k, t: seg(t, 0.34 + 0.04 * k, 1.12 + 0.06 * k), lambda k, t: seg(t, 0.78 + 0.03 * k, 1.5 + 0.05 * k), lambda t: seg(t, 1.3, 1.95)), {
    "seg_f1": {"rotation": lambda t: [-2.5 * liftf(t) - 2 * yawn(t), 0, 0]}, "seg_f2": {"rotation": lambda t: [-5 * liftf(t) - 5 * yawn(t), 0, 0]},
    "seg_f3": {"rotation": lambda t: [-4 * liftf(t) - 6 * yawn(t), 0, 0]}, "head": {"rotation": lambda t: [5 * liftf(t) - 14 * yawn(t), 0, 6 * yawn(t)]},
    "seg_b2": {"rotation": lambda t: [5 * liftb(t), 0, 0]}, "seg_b3": {"rotation": lambda t: [3 * liftb(t), 0, 0]}, "tail": {"rotation": lambda t: [-4 * liftb(t), 0, 0]},
    "leg_head": {"rotation": lambda t: [16 * math.sin(TAU * t / 0.3) * liftf(t), 0, 0]}, "leg_seg_f3": {"rotation": lambda t: [14 * math.sin(TAU * t / 0.3 + 2) * liftf(t), 0, 0]},
    "leg_tail": {"rotation": lambda t: [16 * math.sin(TAU * t / 0.3) * liftb(t), 0, 0]}, "leg_seg_b3": {"rotation": lambda t: [14 * math.sin(TAU * t / 0.3 + 2) * liftb(t), 0, 0]},
})
ex = plus(ex, pairs("mandible_%s", lambda t: (0, 36 * yawn(t), 0)))
ex = plus(ex, pairs("feeler_%s", lambda t: (-26 * yawn(t), 16 * yawn(t), 0), 0.05))
ex = plus(ex, pairs("feeler_%s_tip", lambda t: (-28 * yawn(t - 0.08), 0, 0), 0.05))
ex = plus(ex, lids(lambda t: 0.8 * yawn(t) + 0.45 * seg(t, 0.8, 1.1) * (1 - seg(t, 1.45, 1.55)) + seg(t, 1.6, 1.9)))
clips["doze_in"] = mood(L, ex, 80, stretch=lambda k, t: [1 + (v - 1) * sag(t - 0.02 * abs(k - 4)) if t < L else v for v in deep(k, 0.0)],
                        sink=lambda t: SINK * sag(t), loop="hold", end=DOZE0)

# Wake (1.5 s): the head shoots up, eyes wide; it uncoils both ends at once, whipping a little past straight, pulls itself
# long, and a shiver runs down it from head to tail.
L = 1.5
start_ = bump(0.13, 0.13)
whip = lambda t, a: 1 - seg(t, 0.1 + a, 0.58 + a) - 0.13 * bump(0.68 + a, 0.16)(t)
high = lambda t: math.sin(math.pi * seg(t, 0.06, 0.66))
long_ = lambda t, k: bump(0.86 + 0.02 * (8 - k), 0.24)(t)
shiver = lambda t, k: math.sin(TAU * t / 0.12 + k * 0.8) * bump(1.14 + 0.022 * (8 - k), 0.17)(t)
ex = coil(lambda k, t: whip(t, 0.035 * k), lambda k, t: whip(t, 0.05 + 0.035 * k), lambda t: 1 - seg(t, 0.0, 0.1))
for k, b in enumerate(ORDER):
    if b != "seg_mid":
        ex = plus(ex, {b: {"rotation": (lambda k: lambda t: [0, 2.4 * shiver(t, k), 1.8 * shiver(t, k)])(k)}})
ex = plus(ex, {
    "seg_f1": {"rotation": lambda t: [-3 * high(t), 0, 0]}, "seg_f2": {"rotation": lambda t: [-6 * high(t) - 5 * start_(t), 0, 0]},
    "seg_f3": {"rotation": lambda t: [-3 * high(t) - 9 * start_(t), 0, 0]}, "head": {"rotation": lambda t: [5 * high(t) - 16 * start_(t) - 7 * long_(t, 8), 0, 0]},
    "seg_b2": {"rotation": lambda t: [6 * high(t - 0.05), 0, 0]}, "seg_b3": {"rotation": lambda t: [3 * high(t - 0.05), 0, 0]}, "tail": {"rotation": lambda t: [-3 * high(t) + 7 * long_(t, 0), 0, 0]},
    "root": {"position": lambda t: [0, 1.6 * start_(t), 0]}})
ex = plus(ex, pairs("feeler_%s", lambda t: (-38 * start_(t) + 22 * long_(t, 8) + 10 * shiver(t, 9), 14 * start_(t), 0)))
ex = plus(ex, pairs("feeler_%s_tip", lambda t: (-34 * bump(0.2, 0.14)(t) - 22 * bump(0.95, 0.2)(t) + 18 * shiver(t, 10), 0, 0)))
ex = plus(ex, pairs("mandible_%s", lambda t: (0, 26 * long_(t, 8), 0)))
ex = plus(ex, pairs("clasper_%s", lambda t: (0, 24 * long_(t, 0), 0)))
ex = plus(ex, lids(lambda t: 1 - 1.6 * seg(t, 0.0, 0.07) + 0.6 * seg(t, 0.4, 0.6) + 0.9 * long_(t, 8)))
soft = lambda t: 1 - seg(t, 0.0, 0.16)
clips["wake"] = mood(L, ex, 90, sink=lambda t: SINK * soft(t), start=DOZE0,
                     stretch=lambda k, t: [(1 + (v - 1) * soft(t)) * m for v, m in zip(deep(k, 0.0), (1 - 0.06 * long_(t, k), 1 - 0.09 * long_(t, k), 1 + 0.17 * long_(t, k)))])

# Perk (0.6 s): the front end jerks up off its feet, feelers bolt upright and apart, eyes wide; it stops dead but for the
# feeler tips, then sinks back.
L = 0.6
snap_ = lambda t: seg(t, 0.0, 0.08) * (1 - seg(t, 0.36, 0.6)) + 0.25 * bump(0.095, 0.05)(t)
quiver = lambda t: math.sin(TAU * t / 0.08) * bump(0.26, 0.15)(t)
ex = {"seg_f1": {"rotation": lambda t: [-3 * snap_(t), 0, 0]}, "seg_f2": {"rotation": lambda t: [-8 * snap_(t - 0.01), 3 * snap_(t), 0]},
      "seg_f3": {"rotation": lambda t: [-9 * snap_(t - 0.015), 5 * snap_(t), 0]}, "head": {"rotation": lambda t: [6 * snap_(t - 0.02), 11 * snap_(t), -5 * snap_(t)]},
      "leg_head": {"rotation": lambda t: [-20 * snap_(t - 0.03), 0, 0]}, "leg_seg_f3": {"rotation": lambda t: [-12 * snap_(t - 0.03), 0, 0]},
      "tail": {"rotation": lambda t: [9 * snap_(t - 0.04), -10 * snap_(t - 0.04), 0]}, "seg_b3": {"rotation": lambda t: [3 * snap_(t - 0.03), 0, 0]}}
ex.update(pairs("feeler_%s", lambda t: (-40 * snap_(t), 12 * snap_(t), 0), 0.015))
ex.update(pairs("feeler_%s_tip", lambda t: (-28 * snap_(t - 0.03) + 7 * quiver(t), 0, 0), 0.02))
ex.update(pairs("clasper_%s", lambda t: (0, 20 * snap_(t - 0.04), 0)))
ex.update(lids(lambda t: -0.95 * min(1.0, snap_(t))))
clips["perk"] = mood(L, ex, 40)

# Look up (2.5 s): its middle settles, the whole front third rises, and the face follows something from one side of
# the sky to the other, the feelers swinging after it and the tail counterweighting.
L = 2.5
w = lambda t: seg(t, 0.05, 0.55) * (1 - seg(t, 1.9, 2.42)) + 0.07 * bump(0.62, 0.16)(t)
track = lambda t: (20 * seg(t, 0.25, 0.65) - 40 * seg(t, 0.85, 1.8)) * (1 - seg(t, 1.9, 2.38))
rises = (("seg_f1", 9, 0.10), ("seg_f2", 13, 0.2), ("seg_f3", 13, 0.35), ("head", 26, 0.75))
ex = {b: {"rotation": (lambda a, y, k: lambda t: [-a * w(t - 0.03 * k), y * track(t - 0.05 * (3 - k)), -0.15 * y * track(t)])(a, y, k)} for k, (b, a, y) in enumerate(rises)}
ex.update({"seg_b2": {"rotation": lambda t: [0, 0.12 * track(t - 0.12), 0]}, "seg_b3": {"rotation": lambda t: [0, 0.25 * track(t - 0.18), 0]},
           "tail": {"rotation": lambda t: [4 * w(t), 0.45 * track(t - 0.24), 0]},
           "leg_head": {"rotation": lambda t: [(-22 + 7 * sn(0.7, t)) * w(t - 0.08), 0, 0]}, "leg_seg_f3": {"rotation": lambda t: [(-14 + 6 * sn(0.8, t, 2)) * w(t - 0.08), 0, 0]}})
for s, sx in SIDES:
    d = 0.1 if s == "l" else 0.15
    ex[f"feeler_{s}"] = {"rotation": (lambda d: lambda t: [-16 * w(t - d) + 4 * sn(0.6, t, 9 * d) * w(t), 0.5 * track(t - d), 0])(d)}
    ex[f"feeler_{s}_tip"] = {"rotation": (lambda d: lambda t: [-18 * w(t - d - 0.07) + 7 * sn(0.6, t, 9 * d - 0.9) * w(t), 0.5 * track(t - d - 0.08), 0])(d)}
ex.update(lids(lambda t: -0.9 * min(1, w(t)) + 1.6 * bump(1.32, 0.08)(t)))
clips["look_up"] = mood(L, ex, 70, stretch=lambda k, t: [1 + 0.03 * w(t) * (k < 5), 1 - 0.05 * w(t) * (k < 5), 1])

# Cower (loop, 1 s): pressed flat and bunched up, chin on the ground, feelers clamped down its neck, eyes screwed shut; it shakes, and
# one short breath heaves through it.
L = 1.0
shake = lambda t, k: math.sin(TAU * t / 0.1 + k * 0.9) * (0.8 + 0.2 * math.sin(TAU * t))
ex = {b: {"rotation": (lambda k, b: lambda t: [0, (5 if k > 4 else -6 if k < 4 else 0) + 0.7 * shake(t, k), 0.8 * shake(t, k + 1)])(k, b)} for k, b in enumerate(ORDER)}
ex["head"]["rotation"] = lambda t: [7 + 0.8 * shake(t, 8), 7 + 0.9 * shake(t, 8), 3]
ex["head"]["position"] = lambda t: [0, 0, 1.6 + 0.2 * sn(1.0, t)]
ex["tail"]["position"] = lambda t: [0, 0, -1.0]
ex["root"] = {"position": lambda t: [0.36 * shake(t, 0), 0, 0]}
ex.update(pairs("feeler_%s", lambda t: (-104 + 3 * shake(t, 2), 8, 0), 0.02))
ex.update(pairs("feeler_%s_tip", lambda t: (-20 + 6 * shake(t, 1), 0, 0), 0.02))
ex.update(pairs("mandible_%s", lambda t: (0, -4 + 3 * shake(t, 5), 0)))
ex.update(pairs("clasper_%s", lambda t: (0, -12 + 2 * shake(t, 4), 0)))
ex.update(lids(lambda t: 0.86 + 0.06 * sn(1.0, t)))
for leg in LEG_OF:
    ex[leg] = {"position": lambda t: [0, 0.3, 0]}   # the trembling soles stay out of the floor
clips["cower"] = mood(L, ex, 80, sink=lambda t: 2.25,
                      stretch=lambda k, t: [1.07 + 0.03 * sn(1.0, t, -abs(k - 4) * 0.4), 0.82 + 0.07 * (0.5 + 0.5 * sn(1.0, t, -abs(k - 4) * 0.4)), 0.97], loop=True)

# Greet (1.3 s): it rears its front to the other's height, both feelers held out, bows, rears again to pat with one
# feeler and then the other, and sets down with its tail wagging.
L = 1.3
r1, r2, bow = bump(0.24, 0.24), lambda t: seg(t, 0.52, 0.74) * (1 - seg(t, 0.96, 1.22)), bump(0.48, 0.18)
patl, patr = bump(0.78, 0.1), bump(0.94, 0.1)
wag = lambda t: math.sin(TAU * t / 0.22) * bump(0.9, 0.36)(t)
rise_ = lambda t: 1.35 * r1(t) + 1.6 * r2(t)
ex = {"seg_mid": {"rotation": lambda t: [0, 0, 0]}, "seg_f1": {"rotation": lambda t: [-6 * rise_(t), 0, 0]}, "seg_f2": {"rotation": lambda t: [-9 * rise_(t - 0.02) - 5 * bow(t), 0, 0]},
      "seg_f3": {"rotation": lambda t: [-6 * rise_(t - 0.04), 4 * patl(t) - 4 * patr(t), 0]},
      "head": {"rotation": lambda t: [8 * rise_(t - 0.06) + 11 * bow(t) + 5 * (patl(t) + patr(t)), 7 * patl(t) - 7 * patr(t), -7 * patl(t) + 7 * patr(t)]},
      "leg_head": {"rotation": lambda t: [-26 * rise_(t - 0.05), 0, 0]}, "leg_seg_f3": {"rotation": lambda t: [-16 * rise_(t - 0.05), 0, 0]},
      "seg_b3": {"rotation": lambda t: [2 * bump(0.9, 0.36)(t), 6 * wag(t), 0]}, "tail": {"rotation": lambda t: [8 * bump(0.9, 0.36)(t), 14 * wag(t - 0.05), 0]}}
for s, sx in SIDES:
    pat = patl if s == "l" else patr
    ex[f"feeler_{s}"] = {"rotation": (lambda sx, pat: lambda t: [-12 * r1(t) - 24 * r2(t) + 14 * bow(t) + 52 * pat(t), -sx * 8 * r2(t), 0])(sx, pat)}
    ex[f"feeler_{s}_tip"] = {"rotation": (lambda pat: lambda t: [-22 * r1(t - 0.07) - 22 * r2(t - 0.05) + 34 * pat(t - 0.05), 0, 0])(pat)}
ex.update(pairs("mandible_%s", lambda t: (0, 18 * (bump(0.24, 0.1)(t) + patl(t) + patr(t)), 0)))
ex.update(lids(lambda t: 0.95 * bow(t)))
clips["greet"] = mood(L, ex, 65)

# Play (2 s): it bunches up into a low arch with its tail shaking, springs straight, rolls right over in the air like
# something in deep water, flops flat (the squash running down it, feelers after), and bobs its head twice.
L = 2.0
T0, T1 = 0.5, 1.14
air = lambda t: max(0.0, min(1.0, (t - T0) / (T1 - T0)))
hop = lambda t: 17 * 4 * air(t) * (1 - air(t))
bunch = lambda t: seg(t, 0.05, 0.36) * (1 - seg(t, T0 - 0.06, T0 + 0.03))
flat_ = lambda t, k: bump(T1 + 0.05 + 0.014 * (8 - k), 0.11)(t)
bounce = lambda t, k: bump(T1 + 0.24 + 0.014 * (8 - k), 0.12)(t)
bob = lambda t: bump(1.52, 0.13)(t) + 0.8 * bump(1.78, 0.13)(t)
flex = lambda t: math.sin(TAU * air(t)) if 0 < air(t) < 1 else 0.0
wag = lambda t: math.sin(TAU * t / 0.17) * bump(0.28, 0.2)(t) + 0.8 * math.sin(TAU * t / 0.2) * bump(1.62, 0.28)(t)
STEPS = 100
arch = Table(L, [list(solve_body(13 * bunch(L * i / STEPS), 13 * bunch(L * i / STEPS), 0, 0)) for i in range(STEPS + 1)])
ex = {"seg_mid": {"position": lambda t: [0, arch(t)[0], 0], "rotation": lambda t: [arch(t)[1], 0, 0]}}
for k, b in enumerate(FRONT):
    ex[b] = {"rotation": (lambda k: lambda t: [13 * bunch(t) - (4 + k) * flex(t - 0.03 * k) - (0, 4, 5, 3)[k] * bob(t - 0.015 * k), 0, 0])(k)}
for k, b in enumerate(BACK):
    ex[b] = {"rotation": (lambda k: lambda t: [-13 * bunch(t) + (4 + k) * flex(t - 0.05 - 0.03 * k) + (2 * (k == 3) * bump(1.62, 0.28)(t)), (0, 0, 5, 13)[k] * wag(t - 0.04 * k), 0])(k)}


def turn(t):
    """The root's roll, and where it must be for the body to turn about its own middle (6 px up)."""
    a = 360.0 * seg(t, T0 + 0.05, T1 - 0.05)
    c = np.array([0.0, 6.0, 0.0])
    q = (rig.local("root", (0, 0, a), (0, 0, 0), (1, 1, 1)) @ np.array([*c, 1.0]))[:3]
    return a, c - q


ex["root"] = {"rotation": lambda t: [-7 * bump(T0 + 0.1, 0.16)(t) + 5 * bump(T1 - 0.12, 0.14)(t), 0, turn(t)[0]],
              "position": lambda t: [-turn(t)[1][0], turn(t)[1][1] + hop(t), 0]}
for leg, n in (("leg_head", 4), ("leg_seg_f3", 3), ("leg_seg_b3", -3), ("leg_tail", -4)):   # soles level under the arch, trailing in the air
    ex[leg] = {"rotation": (lambda n: lambda t: [24 * bump(0.8, 0.28)(t - (0.06 if n < 0 else 0)) - n * 13 * bunch(t) - arch(t)[1], 0, 0])(n)}
ex.update(pairs("feeler_%s", lambda t: (-45 * bunch(t) + 20 * bump(0.6, 0.14)(t) - 20 * bump(0.88, 0.2)(t) + 30 * bump(T1 + 0.09, 0.13)(t) - 18 * bob(t), 0, 0)))
ex.update(pairs("feeler_%s_tip", lambda t: (-15 * bunch(t - 0.05) + 26 * bump(0.68, 0.14)(t) - 24 * bump(0.96, 0.2)(t) + 38 * bump(T1 + 0.17, 0.13)(t) - 26 * bob(t - 0.07), 0, 0)))
ex.update(pairs("mandible_%s", lambda t: (0, 30 * bump(0.82, 0.3)(t) + 18 * bob(t), 0)))
ex.update(pairs("clasper_%s", lambda t: (0, 22 * bump(0.82, 0.3)(t), 0)))
ex.update(lids(lambda t: 0.4 * bunch(t) - 0.9 * bump(0.8, 0.3)(t) + 0.95 * bump(T1 + 0.05, 0.12)(t) + 0.5 * bump(1.65, 0.3)(t)))
clips["play"] = mood(L, ex, STEPS, give=False, stretch=lambda k, t: [1 + 0.13 * flat_(t, k) - 0.05 * bounce(t, k) - 0.05 * bump(T0 + 0.08, 0.12)(t), 1 - 0.22 * flat_(t, k) + 0.09 * bounce(t, k) - 0.05 * bump(T0 + 0.08, 0.12)(t),
                                                        1 + 0.12 * bump(T0 + 0.08, 0.14)(t)])
unwind(clips["play"], T1 + 0.04)

write(M, clips)

# ------------------------------------------------------------------ check: the holding end stays put
rig = Rig(M)
ln, tracks = rig.clip("walk")
for name, bone, foot, a, b in (("head", "leg_head", HEAD_FOOT, 0.0, 0.5), ("tail", "leg_tail", TAIL_FOOT, 0.5, 1.0)):
    zs, ys = [], []
    for i in range(int(a * 112), int(b * 112) + 1):
        t = ln * i / 112
        p = rig.matrices(tracks, t)[bone] @ foot
        zs.append(p[2] - S * t / ln)
        ys.append(p[1])
    print("walk: %s holds while it should: drifts %.2f px, height %.2f..%.2f" % (name, max(zs) - min(zs), min(ys), max(ys)))
print("walk: %.2f blocks/s at speed 1 (%.1f px a loop)" % (S / 16 / WALK_L, S))
print("gallop: %.2f blocks/s at speed 1 (%.1f px a loop)" % (S_GALLOP / 16 / GALLOP_L, S_GALLOP))
