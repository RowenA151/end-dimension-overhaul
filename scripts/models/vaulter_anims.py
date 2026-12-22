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

from animlib import TAU, add, bump, env, fresh, sn, write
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


def ends(af, ab, rise, tilt, extra=None):
    """Head and tail foot positions (y, z) for a front arch angle af and back angle ab per link, the middle raised by
    rise and pitched by tilt; extra: {bone: rot} added."""
    ov = {"seg_mid": ((tilt, 0, 0), (0, rise, 0), (1, 1, 1))}
    for b in FRONT:
        ov[b] = ((af + (extra or {}).get(b, 0), 0, 0), (0, 0, 0), (1, 1, 1))
    for b in BACK:
        ov[b] = ((-ab + (extra or {}).get(b, 0), 0, 0), (0, 0, 0), (1, 1, 1))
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
def inch(WALK_L, A, N, lift=1.0):
    """One inchworm loop of WALK_L seconds bending A degrees a link at the top of the hump; returns (clip, px a loop)."""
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
        extra = {"head": -10 * win(u, 0.5, 1.0), "tail": 6 * win(u, 0.0, 0.5)}  # the reaching head lifts its nose, the tail its tip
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
        # prolegs: the moving end's swing forward, the holding end's push back
        for b, ph in (("leg_tail", 0.0), ("leg_seg_b3", 0.04), ("leg_seg_f3", 0.5), ("leg_head", 0.54)):
            legs[b].append([-28 * win((u - ph) % 1, 0.0, 0.46) + 8 * win((u - ph) % 1, 0.5, 1.0), 0, 0])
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
    return fresh(L, mods, steps=N), S


WALK_L, WALK_A = 1.0, 13.0
GALLOP_L, GALLOP_A = 0.7, 20.0
clips["walk"], S = inch(WALK_L, WALK_A, 56)
clips["gallop"], S_GALLOP = inch(GALLOP_L, GALLOP_A, 42, lift=1.6)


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
clips["land"] = fresh(L, mods, loop=False, steps=48)

# ------------------------------------------------------------------ eat, refuse, sit, hurt, death
# Eat: the front end dips to the berry, the blunt end works at it in quick bites, each one rippling back a little way.
L = 1.4
e = env(L, 0.15, 0.2)
bite = lambda t, k: 0.5 + 0.5 * math.sin(TAU * t / 0.22 - k * 0.9)
mods = {}
for k, (b, a) in enumerate((("seg_f1", 4), ("seg_f2", 12), ("seg_f3", 14), ("head", 18))):
    mods[b] = {"rotation": (lambda a, k: add(lambda t: [a * e(t) + (3 - k * 0.5) * bite(t, 3 - k) * e(t) * (k / 3), 0, 0]))(a, k)}
mods["head"]["scale"] = lambda t, b: [1 + 0.07 * bite(t, 0) * e(t), 1 - 0.06 * bite(t, 0) * e(t), 1 + 0.04 * bite(t, 0) * e(t)]
mods["seg_mid"] = {"scale": lambda t, b: [1 + 0.02 * bite(t, 3) * e(t), 1 + 0.03 * bite(t, 3) * e(t), 1]}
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
clips["refuse"] = fresh(L, mods, loop=False, steps=50)

# Sit (tamed, told to stay): curled into a loose C, plate level, breathing as a slow ripple, its head resting.
L = 5.0
mods = {"seg_mid": {"position": add(lambda t: [0, -1, 0])}}
for k, b in enumerate(FRONT):
    mods[b] = {"rotation": (lambda k: add(lambda t: [2 if k == 3 else 0, -22 - (4 if k == 3 else 0) + 3.5 * sn(L, t, k * 0.5), 0]))(k)}
for k, b in enumerate(BACK):
    mods[b] = {"rotation": (lambda k: add(lambda t: [0, -20 + 3.5 * sn(L, t, 2 + k * 0.5), 0]))(k)}
swell(mods, lambda k, t: [1 + 0.07 * sn(L / 2, t, -k * 0.5), 1 + 0.11 * sn(L / 2, t, -k * 0.5), 1])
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
clips["death"] = fresh(L, mods, loop="hold", steps=56)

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
