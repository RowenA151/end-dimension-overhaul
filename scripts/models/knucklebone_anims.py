#!/usr/bin/env python3
"""Knucklebone, its clips (2026-12-22): a crab under a house too big for it.

Run after knucklebone.py: python3 scripts/models/knucklebone_anims.py. Every clip is written here; Knucklebone.java wires them.

The house is heavy: it lags and rocks behind every move the legs make. Legs are posed by IK (gaitlib.legs_gait), so a foot on the
ground stays put. Drawn in (`hidden`), the house stands flat on the ground and the crab is folded up inside it, so nothing shows.
Directions in the JSON: +X pitches a bone nose-down, +Y turns it to the creature's right, +Z leans it to its right (bone x is geo x negated).

Clips: idle, idle_look, idle_sift (idles), walk, run, hide > hidden, come_out (state), pinch_windup, pinch, pinch_miss,
clack, move, hurt, greet, drum, look_up, trade (actions), death.
"""
import math

from animcheck import Rig
from animlib import TAU, bump, env, fresh, sn, write
from gaitlib import Table, jiggle, legs_gait, smooth, speed_bps

M = "knucklebone"
rig = Rig(M)
SIDES = (("l", 1), ("r", -1))
LEG_IDS = [(i, s) for i in range(3) for s, _ in SIDES]
LEGS = [[(f"leg_{i}_{s}", [1, 2]), (f"shin_{i}_{s}", [2])] for i, s in LEG_IDS]
STIFF = 0.006


def seg(u, a, b):
    return 0.0 if u <= a else 1.0 if u >= b else smooth((u - a) / (b - a))


def absolute(pose):
    return {b: {ch: (lambda fn: lambda t, base: list(fn(t)))(fn) for ch, fn in chans.items()} for b, chans in pose.items()}


def merge(*ms):
    out = {}
    for m in ms:
        for b, chans in m.items():
            out.setdefault(b, {}).update(chans)
    return out


def plus(pose, extra):
    """pose with extra's channels added (scales multiplied)."""
    out = {b: dict(c) for b, c in pose.items()}
    for b, chans in extra.items():
        for c, fn in chans.items():
            old = out.setdefault(b, {}).get(c)
            if old is None:
                out[b][c] = fn
            elif c == "scale":
                out[b][c] = (lambda f, g: lambda t: [x * y for x, y in zip(f(t), g(t))])(old, fn)
            else:
                out[b][c] = (lambda f, g: lambda t: [x + y for x, y in zip(f(t), g(t))])(old, fn)
    return out


def standing(L, pose, steps, loop=True):
    """The feet stay where they are, whatever the body over them does."""
    legs = legs_gait(rig, L, LEGS, [0] * 6, 1.0, steps, pose=pose, ground=0.0, still=True, stiff=STIFF if loop is True else None)
    return fresh(L, merge(absolute(pose), legs), loop=loop, steps=steps)


# ------------------------------------------------------------------ standing about
def base(L):
    """Breath, eyes that look about each for itself, feelers sweeping, mouthparts busy. Periods divide 4 s."""
    pose = {
        "body": {"position": lambda t: [0, 0.3 * sn(2.0, t), 0], "rotation": lambda t: [1.2 * sn(2.0, t, 0.6), 1.5 * sn(4.0, t), 0]},
        "shell": {"position": lambda t: [0, 0.28 * sn(2.0, t, -0.5), 0], "rotation": lambda t: [1.0 * sn(2.0, t, -0.7), 0, 1.4 * sn(4.0, t, -0.4)]},
        "finger_r": {"rotation": lambda t: [-9 * bump(1.2, 0.18)(t % 4) - 9 * bump(3.1, 0.18)(t % 4), 0, 0]},
        "arm_r": {"rotation": lambda t: [2 * sn(4.0, t, 1), 3 * sn(4.0, t), 0]},
        "arm_l": {"rotation": lambda t: [2 * sn(4.0, t, 2.4), -4 * sn(4.0, t, 0.8), 0]},
    }
    for s, sx in SIDES:
        o = 0 if sx > 0 else 2.2
        pose[f"stalk_{s}"] = {"rotation": (lambda o: lambda t: [11 * sn(4.0, t, o), 0, 9 * sn(2.0, t, o + 1)])(o)}
        pose[f"antenna_{s}"] = {"rotation": (lambda o, sx: lambda t: [9 * sn(2.0, t, o), -sx * 13 * sn(4.0, t, o), 0])(o, sx)}
        pose[f"antenna_{s}_tip"] = {"rotation": (lambda o, sx: lambda t: [12 * sn(2.0, t, o - 0.9), -sx * 9 * sn(4.0, t, o - 0.6), 0])(o, sx)}
        pose[f"palp_{s}"] = {"rotation": (lambda o: lambda t: [16 * max(0, sn(0.5, t, o)), 0, 0])(o)}
    return pose


clips = {"idle": standing(4.0, base(4.0), 48)}

# It lifts itself on its legs, stalks up, and looks one way, the other, and behind it past its own house.
L = 4.0
up = env(L, 0.14, 0.2, start=0.3, end=3.8)
way = lambda t: seg(t, 0.6, 0.9) - 2 * seg(t, 1.6, 2.0) + seg(t, 2.9, 3.4)
clips["idle_look"] = standing(L, plus(base(L), {
    "body": {"position": lambda t: [0, 0.9 * up(t), 0], "rotation": lambda t: [-7 * up(t), -9 * way(t), 0]},
    "shell": {"position": lambda t: [0, 0.8 * up(t), 0], "rotation": lambda t: [-4 * up(t), -4 * way(t), 0]},
    "stalk_l": {"rotation": lambda t: [-14 * up(t), 0, -14 * way(t)]},
    "stalk_r": {"rotation": lambda t: [-14 * up(t), 0, -14 * way(t)]},
}), 60)

# It sifts the bone dust: the small claw picks at the ground and carries each pinch to its mouth, four times.
L = 4.0
w = env(L, 0.12, 0.14, start=0.2, end=3.8)
pick = lambda t: 0.5 - 0.5 * math.cos(TAU * t / 0.9)       # 0 at the ground, 1 at the mouth
clips["idle_sift"] = standing(L, plus(base(L), {
    "body": {"rotation": lambda t: [7 * w(t), 5 * w(t), 0]},
    "arm_l": {"rotation": lambda t: [(16 - 22 * pick(t)) * w(t), 30 * pick(t) * w(t), 0]},
    "claw_l": {"rotation": lambda t: [(14 - 26 * pick(t)) * w(t), 38 * pick(t) * w(t), 0]},
    "finger_l": {"rotation": lambda t: [-24 * (1 - pick(t)) * w(t), 0, 0]},
    "palp_l": {"rotation": lambda t: [-22 * pick(t) * w(t), 0, 0]},
    "palp_r": {"rotation": lambda t: [-22 * pick(t) * w(t), 0, 0]},
    "stalk_l": {"rotation": lambda t: [16 * w(t), 0, 0]},
}), 72)


# ------------------------------------------------------------------ gaits
def gait(L, stride, duty, phases, steps, bob, heave, lift, lean=0.0):
    roll = lambda t: heave * sn(L, t)
    lag = jiggle(roll, L, 2.2 / L * 0.6, 0.35)
    pose = {
        "body": {"position": lambda t: [0.35 * sn(L, t), 0.3 + bob * math.cos(TAU * 2 * t / L), 0], "rotation": lambda t: [lean + 1.5 * sn(L / 2, t), 2.5 * sn(L, t), 0.5 * roll(t)]},
    }
    legs = legs_gait(rig, L, LEGS, phases, duty, steps, pose=pose, stride=stride, lift=lift, ground=0.0, stiff=STIFF)
    feel = {
        # dragged along behind: it tips back as the legs pull, and rocks over after them
        "shell": {"position": lambda t: [0.3 * sn(L, t, -0.8), 0.35 + bob * 1.2 * math.cos(TAU * 2 * t / L - 1.0), 0.5 * sn(L / 2, t, -0.6)],
                  "rotation": lambda t: [-1.0 - lean * 0.5 + 2.4 * sn(L / 2, t, -1.2), 1.5 * sn(L, t, -1.0), roll(t) + lag(t)]},
        "arm_r": {"rotation": lambda t: [-5 + 4 * sn(L / 2, t), 4 * sn(L, t), 0]},
        "arm_l": {"rotation": lambda t: [-5 + 4 * sn(L / 2, t, 1), 4 * sn(L, t), 0]},
        "tail": {"rotation": lambda t: [0, 3 * sn(L, t, -1), 0]},
    }
    for s, sx in SIDES:
        o = 0 if sx > 0 else 1.7
        feel[f"stalk_{s}"] = {"rotation": (lambda o: lambda t: [-6 + 8 * sn(L / 2, t, o), 0, 6 * sn(L, t, o)])(o)}
        feel[f"antenna_{s}"] = {"rotation": (lambda o, sx: lambda t: [-8 + 9 * sn(L, t, o), -sx * 6 * sn(L, t, o), 0])(o, sx)}
        feel[f"antenna_{s}_tip"] = {"rotation": (lambda o: lambda t: [12 * sn(L, t, o - 1), 0, 0])(o)}
        feel[f"palp_{s}"] = {"rotation": (lambda o: lambda t: [10 * max(0, sn(L, t, o)), 0, 0])(o)}
    return fresh(L, merge(absolute(pose), absolute(feel), legs), steps=steps)


wave = [((2 - i) / 3.0 + (0.5 if s == "r" else 0)) % 1.0 for i, s in LEG_IDS]
tripod = [0.0 if (i + (s == "r")) % 2 == 0 else 0.5 for i, s in LEG_IDS]
WALK, RUN = (0.5, 3.6, 0.6), (0.3, 4.2, 0.48)
clips["walk"] = gait(*WALK, wave, 40, bob=0.3, heave=5, lift=1.3)
clips["run"] = gait(*RUN, tripod, 32, bob=0.45, heave=6, lift=1.4, lean=3)

# ------------------------------------------------------------------ into the house and out of it
IN_Z, SMALL = 7.6, 0.72


def tucked(f, down):
    """The crab drawn in by f (0..1), the house let down onto the ground by `down`: {bone: (rotation, position, scale)}."""
    out = {"body": ((0, 0, 0), (0, -0.2 * f, IN_Z * f), (1 - (1 - SMALL) * f,) * 3), "shell": ((0, 0, 0), (0, -2.0 * down, 0), (1, 1, 1))}
    for i, s in LEG_IDS:
        sx = 1 if s == "l" else -1
        out[f"leg_{i}_{s}"] = ((0, sx * (i - 1) * -20 * f, sx * 58 * f), (0, 0, 0), (1 - 0.45 * f,) * 3)
        out[f"shin_{i}_{s}"] = ((0, 0, -sx * 118 * f), (0, 0, 0), (1, 1, 1))
    for s, sx in SIDES:
        out[f"arm_{s}"] = ((0, sx * 42 * f, 0), (sx * 0.6 * f, 0, 1.6 * f), (1 - 0.2 * f,) * 3)
        out[f"claw_{s}"] = ((0, sx * 40 * f, 0), (0, 0, 0), (1, 1, 1))
        out[f"stalk_{s}"] = ((78 * f, 0, 0), (0, 0, 0), (1, 1 - 0.3 * f, 1))
        out[f"antenna_{s}"] = ((26 * f, sx * 34 * f, 0), (0, 0, 0), (1 - 0.8 * f,) * 3)
    out["tail"] = ((0, 0, 0), (0, 0, -1.5 * f), (1 - 0.65 * f,) * 3)  # curled up small, or its tip shows through the back
    for w in ("way_knuckle", "way_block", "way_skull"):  # shut in, it pulls the dark in after it: only bone shows
        out[w] = ((0, 0, 0), (0, 0, 1.6 * seg(min(f, down), 0.9, 1.0)), (1, 1, 1))
    return out


def summed(a, b):
    out = dict(a)
    for k, (r, p, s) in b.items():
        r0, p0, s0 = out.get(k, ((0,) * 3, (0,) * 3, (1,) * 3))
        out[k] = (tuple(x + y for x, y in zip(r0, r)), tuple(x + y for x, y in zip(p0, p)), tuple(x * y for x, y in zip(s0, s)))
    return out


def table_clip(L, steps, rows_fn, loop):
    rows = [rows_fn(L * i / steps) for i in range(steps + 1)]
    mods = {}
    for b in sorted({b for r in rows for b in r}):
        for ci, ch in enumerate(("rotation", "position", "scale")):
            rest = [1, 1, 1] if ch == "scale" else [0, 0, 0]
            vals = [list(r.get(b, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))[ci]) for r in rows]
            if any(max(abs(x - y) for x, y in zip(v, rest)) > 1e-6 for v in vals):
                mods.setdefault(b, {})[ch] = (lambda tab: lambda t, base: tab(t))(Table(L, vals))
    return fresh(L, mods, loop=loop, steps=steps)


def one(b, rot=(0, 0, 0), pos=(0, 0, 0), scale=(1, 1, 1)):
    return {b: (rot, pos, scale)}


# In (0.4 s): the legs snap up, the house drops, and it rocks once on its rim as it lands.
L = 0.4


def hide(t):
    knock = math.exp(-max(0, t - 0.2) / 0.06) * math.sin(TAU * max(0, t - 0.2) / 0.13) if t > 0.2 else 0
    return summed(tucked(seg(t, 0.0, 0.2), seg(t, 0.06, 0.2) ** 2), one("shell", (0, 0, 4 * knock), (0, 0.35 * abs(knock), 0)))


clips["hide"] = table_clip(L, 24, hide, "hold")
clips["hidden"] = table_clip(4.0, 8, lambda t: tucked(1, 1), True)

# Out (1.6 s): the house stirs, lifts at the front, two eyes come out from under it and look both ways; then the claws and legs, and up.
L = 1.6


def come_out(t):
    f = 1 - 0.42 * seg(t, 0.2, 0.5) - 0.58 * seg(t, 0.95, 1.3)
    ov = tucked(f, 1 - 0.3 * seg(t, 0.1, 0.4) - 0.7 * seg(t, 1.0, 1.4))
    peek = seg(t, 0.3, 0.5)
    look = seg(t, 0.5, 0.6) - 2 * seg(t, 0.7, 0.82) + seg(t, 0.95, 1.1)
    for s, sx in SIDES:
        ov[f"stalk_{s}"] = ((78 * (1 - peek) - 10 * bump(1.35, 0.15)(t), 0, -16 * look), (0, 0, 0), (1, 0.7 + 0.3 * peek, 1))
    stir = 3 * math.sin(TAU * t / 0.16) * bump(0.1, 0.12)(t)
    return summed(ov, one("shell", (-6 * bump(0.6, 0.45)(t) - 3 * bump(1.3, 0.2)(t), 0, stir + 4 * bump(1.38, 0.12)(t) - 2 * bump(1.52, 0.07)(t))))


clips["come_out"] = table_clip(L, 48, come_out, "hold")

# ------------------------------------------------------------------ actions
# The pinch: it rears with the great claw drawn back and wide open (held), snaps it shut in front of it (0.15 s in), or closes it on nothing.
REAR = {"body": (-13, 7, 0), "arm_r": (-26, 34, 0), "claw_r": (-22, -22, 0), "finger_r": (-46, 0, 0), "arm_l": (-8, 20, 0), "stalk_l": (18, 0, 0), "stalk_r": (18, 0, 0), "shell": (-5, 0, -3)}
SNAP = {"body": (9, -11, 0), "arm_r": (8, -34, 0), "claw_r": (4, 26, 0), "finger_r": (3, 0, 0), "arm_l": (4, -8, 0), "stalk_l": (30, 0, 0), "stalk_r": (30, 0, 0), "shell": (4, 0, 3)}


def posed(L, steps, w, loop=False):
    """Weighted poses under planted feet: w(t) -> [(pose, weight, (body z, shell z))...]."""
    bones = sorted(set(REAR) | set(SNAP))
    pose = {b: {"rotation": (lambda b: lambda t: [sum(p.get(b, (0, 0, 0))[i] * k for p, k, _ in w(t)) for i in range(3)])(b)} for b in bones}
    pose["body"]["position"] = lambda t: [0, 0, sum(k * z[0] for _, k, z in w(t))]
    pose["shell"]["position"] = lambda t: [0, 0, sum(k * z[1] for _, k, z in w(t))]
    return standing(L, pose, steps, loop)


tremble = lambda t: 0.05 * math.sin(TAU * t / 0.12)
clips["pinch_windup"] = posed(2.0, 40, lambda t: [(REAR, seg(t, 0, 0.28) * (1 + tremble(t)), (1.2, 0.5))], "hold")
clips["pinch"] = posed(0.7, 28, lambda t: [(REAR, 1 - seg(t, 0, 0.14), (1.2, 0.5)), (SNAP, seg(t, 0.03, 0.15) * (1 - seg(t, 0.32, 0.7)), (-2.0, -0.8))])
clips["pinch_miss"] = posed(1.1, 44, lambda t: [(REAR, 1 - seg(t, 0, 0.14), (1.2, 0.5)), (SNAP, (seg(t, 0.03, 0.15) + 0.35 * bump(0.4, 0.2)(t)) * (1 - seg(t, 0.75, 1.1)), (-2.0, -0.8))])

# Clack (0.9 s): roused, it lifts the great claw and strikes it twice against its own house: the knock that wakes the others.
L = 0.9
e = env(L, 0.18, 0.2)
knock = lambda t: bump(0.3, 0.1)(t) + bump(0.55, 0.1)(t)
clips["clack"] = standing(L, {
    "body": {"rotation": lambda t: [-9 * e(t), 6 * e(t), 0]},
    "arm_r": {"rotation": lambda t: [-38 * e(t), 30 * e(t) + 26 * knock(t), 0]},
    "claw_r": {"rotation": lambda t: [-30 * e(t), 24 * knock(t), 0]},
    "finger_r": {"rotation": lambda t: [-34 * e(t) * (1 - min(1, knock(t))), 0, 0]},
    "shell": {"rotation": lambda t: [0, 0, 4 * bump(0.35, 0.07)(t) + 4 * bump(0.6, 0.07)(t)]},
    "stalk_l": {"rotation": lambda t: [-10 * e(t), 0, 0]}, "stalk_r": {"rotation": lambda t: [-10 * e(t), 0, 0]},
}, 45, loop=False)

# Moving house (4 s). It lets the house down and walks out of it, soft tail and all; at 1.8 s the old one goes to pieces and the new
# one stands in its place (Knucklebone.SWAP_AT); it looks it over, feels round the way in, backs up into it, and lifts it to see how it sits.
L = 4.0
OUT = 8.5


def move(t):
    out = seg(t, 0.35, 1.1) * (1 - seg(t, 2.75, 3.3))
    turn = seg(t, 1.1, 1.6) * (1 - seg(t, 2.35, 2.75))
    down = seg(t, 0.0, 0.3) * (1 - seg(t, 3.4, 3.75))
    step = math.sin(TAU * t / 0.24) * (0.12 + abs(out - round(out)) * 1.4 + 0.5 * bump(1.35, 0.3)(t) + 0.5 * bump(2.55, 0.25)(t))
    ov = {"body": ((0, 0, 1.5 * step), (0, -0.5 * out + 0.25 * abs(step), -OUT * out), (1, 1, 1)), "shell": ((0, 0, 0), (0, -2.0 * down, 0), (1, 1, 1))}
    # round on the spot to face the way in
    ov["body"] = ((0, 180 * turn, 1.5 * step), ov["body"][1], (1, 1, 1))
    for i, s in LEG_IDS:
        sx = 1 if s == "l" else -1
        k = step * (1 if (i + (s == "r")) % 2 else -1)
        ov[f"leg_{i}_{s}"] = ((0, 12 * k, sx * 9 * max(0, k) + sx * 3 * out), (0, 0, 0), (1, 1, 1))
    feel = bump(1.75, 0.12)(t) + bump(2.05, 0.12)(t) + bump(2.3, 0.1)(t)
    for s, sx in SIDES:
        ov[f"antenna_{s}"] = ((20 * turn + 16 * math.sin(TAU * t / 0.3 + sx) * turn, 0, 0), (0, 0, 0), (1, 1, 1))
        ov[f"stalk_{s}"] = ((-14 * turn + 10 * math.sin(TAU * t / 0.7 + sx) * out, 0, 0), (0, 0, 0), (1, 1, 1))
    ov["arm_l"] = ((-20 * turn + 26 * feel, 0, 0), (0, 0, 0), (1, 1, 1))
    ov["arm_r"] = ((-12 * turn, 14 * turn, 0), (0, 0, 0), (1, 1, 1))
    ov["tail"] = ((0, 14 * math.sin(TAU * t / 0.8) * out, 0), (0, 0, 0), (1, 1, 1))
    ov["tail_2"] = ((6 * out, 18 * math.sin(TAU * t / 0.8 - 0.9) * out, 0), (0, 0, 0), (1, 1, 1))
    wear = bump(3.62, 0.13)(t) - 0.6 * bump(3.82, 0.1)(t)
    return summed(ov, one("shell", (-3 * wear, 0, 7 * wear + 3 * bump(3.1, 0.08)(t)), (0, 0.7 * abs(wear), 0)))


clips["move"] = table_clip(L, 120, move, False)

# Hurt (0.35 s): the house jolts on its back. Only channels hiding leaves alone, so a blow on a closed house shows too.
L = 0.35
hit = lambda t: math.exp(-((t - 0.05) / 0.05) ** 2)
clips["hurt"] = fresh(L, {
    "root": {"position": lambda t, b: [0, 1.1 * bump(0.12, 0.1)(t), 0.8 * bump(0.1, 0.1)(t)], "rotation": lambda t, b: [-5 * bump(0.1, 0.1)(t), 0, 7 * bump(0.12, 0.1)(t) - 3 * bump(0.26, 0.07)(t)]},
    "eye_left": {"scale": lambda t, b: [1, 1 - 0.8 * bump(0.12, 0.12)(t), 1]}, "eye_right": {"scale": lambda t, b: [1, 1 - 0.8 * bump(0.12, 0.12)(t), 1]},
}, loop=False, steps=21)

# Death (1.5 s, held): it rears, its legs go one after another, the house comes down askew, and it slides half out of it and lies still.
L = 1.5


def death(t):
    rear, fall, slide = bump(0.18, 0.18)(t), seg(t, 0.3, 0.6), seg(t, 0.55, 1.15)
    ov = {"body": ((-14 * rear + 6 * slide, -10 * slide, 9 * slide), (0, -2.2 * fall, -3.2 * slide), (1, 1, 1)),
          "shell": ((-5 * rear, 6 * slide, 11 * seg(t, 0.35, 0.62) + 3 * bump(0.72, 0.09)(t)), (0, -1.6 * fall + 0.4 * bump(0.68, 0.07)(t), 0.6 * slide), (1, 1, 1))}
    for i, s in LEG_IDS:
        sx = 1 if s == "l" else -1
        g = seg(t, 0.28 + 0.05 * i + (0.03 if s == "r" else 0), 0.62 + 0.05 * i)
        c = seg(t, 0.95, 1.4)
        ov[f"leg_{i}_{s}"] = ((0, sx * (1 - i) * -8 * g, sx * (-26 * g + 14 * c)), (0, 0, 0), (1, 1, 1))
        ov[f"shin_{i}_{s}"] = ((0, 0, sx * (24 * g - 62 * c)), (0, 0, 0), (1, 1, 1))
    for s, sx in SIDES:
        ov[f"arm_{s}"] = ((-20 * rear + 13 * slide, -sx * 12 * slide, 0), (0, 0, 0), (1, 1, 1))
        ov[f"finger_{s}"] = ((-30 * rear - 16 * slide, 0, 0), (0, 0, 0), (1, 1, 1))
        ov[f"stalk_{s}"] = ((-15 * rear + 58 * seg(t, 0.8, 1.35), 0, sx * -14 * slide), (0, 0, 0), (1, 1, 1))
        ov[f"antenna_{s}"] = ((26 * seg(t, 0.7, 1.2), 0, 0), (0, 0, 0), (1, 1, 1))
    for b in ("eye_left", "eye_right"):
        ov[b] = ((0, 0, 0), (0, 0, 0), (1, 1 - 0.75 * seg(t, 1.1, 1.45), 1))
    return ov


clips["death"] = table_clip(L, 50, death, "hold")

# ------------------------------------------------------------------ company
# Greeting (1.9 s): up on its toes, the great claw held high and swept from side to side, snapping twice; the small one answers.
L = 1.9
g = env(L, 0.16, 0.2)
sweep = lambda t: math.sin(TAU * (t - 0.3) / 0.7) * g(t)
snap = lambda t: bump(0.62, 0.09)(t) + bump(1.3, 0.09)(t)
clips["greet"] = standing(L, plus(base(L), {
    "body": {"position": lambda t: [0, 1.0 * g(t), 0], "rotation": lambda t: [-12 * g(t), 4 * sweep(t), 0]},
    "shell": {"position": lambda t: [0, 0.9 * g(t), 0], "rotation": lambda t: [-5 * g(t), 0, 4 * sweep(t - 0.08)]},
    "arm_r": {"rotation": lambda t: [-46 * g(t), 16 * g(t) + 22 * sweep(t), 0]},
    "claw_r": {"rotation": lambda t: [-34 * g(t), 12 * sweep(t), 0]},
    "finger_r": {"rotation": lambda t: [-36 * g(t) * (1 - min(1, snap(t))), 0, 0]},
    "arm_l": {"rotation": lambda t: [-22 * g(t) - 10 * sweep(t), -14 * g(t), 0]},
    "stalk_l": {"rotation": lambda t: [-12 * g(t), 0, 8 * sweep(t)]}, "stalk_r": {"rotation": lambda t: [-12 * g(t), 0, 8 * sweep(t)]},
}), 76, loop=False)

# Drumming (2 s): it reaches back and knocks on its own house: two slow, three quick. The house rings under each.
L = 2.0
e = env(L, 0.12, 0.14)
BEATS = (0.36, 0.76, 1.12, 1.32, 1.52)
beat = lambda t: sum(bump(b, 0.085)(t) for b in BEATS)
ring = lambda t: sum((1 if i % 2 else -1) * bump(b + 0.06, 0.07)(t) for i, b in enumerate(BEATS))
clips["drum"] = standing(L, plus(base(L), {
    "body": {"position": lambda t: [0, -0.5 * beat(t) * e(t), 0], "rotation": lambda t: [-8 * e(t) + 4 * beat(t), 7 * e(t), 0]},
    "shell": {"position": lambda t: [0, 0.35 * abs(ring(t)), 0], "rotation": lambda t: [0, 0, 3.5 * ring(t)]},
    "arm_r": {"rotation": lambda t: [-40 * e(t), 30 * e(t) + 26 * beat(t), 0]},
    "claw_r": {"rotation": lambda t: [-30 * e(t), 24 * beat(t), 0]},
    "stalk_l": {"rotation": lambda t: [-10 * e(t) + 12 * beat(t), 0, 0]}, "stalk_r": {"rotation": lambda t: [-10 * e(t) + 12 * beat(t), 0, 0]},
}), 100, loop=False)

# Something huge goes over (2 s): it sinks under the rim of its house, both eyes turned straight up after it.
L = 2.0
e = env(L, 0.1, 0.16)
clips["look_up"] = standing(L, plus(base(L), {
    "body": {"position": lambda t: [0, -0.7 * e(t), 0.8 * e(t)], "rotation": lambda t: [-15 * e(t), 10 * math.sin(TAU * (t - 0.5) / 3) * e(t), 0]},
    "shell": {"position": lambda t: [0, -0.9 * e(t), 0], "rotation": lambda t: [-9 * e(t), 0, 0]},
    "stalk_l": {"rotation": lambda t: [-34 * e(t), 0, -8 * e(t)]}, "stalk_r": {"rotation": lambda t: [-34 * e(t), 0, 8 * e(t)]},
    "arm_r": {"rotation": lambda t: [6 * e(t), 24 * e(t), 0]}, "arm_l": {"rotation": lambda t: [6 * e(t), -24 * e(t), 0]},
}), 80, loop=False)

# Trading houses (4.6 s), played by two that face each other TRADE_GAP apart at the same time: each walks out of its house, passes the
# other on its right, turns before the other's house and backs in. Drawn in, each shrinks to nothing and comes up again in its own
# house, where Knucklebone has it: they look alike, both are shut by then, and nothing of it shows.
L = 4.6
TRADE_GAP = 38.4                            # model pixels between the two: 2.4 blocks, CrabCompany.GAP
PIVOT = -1.0                                # the body turns about this z
DOCK = -(TRADE_GAP + 2 * PIVOT)             # where the body stands once it is in the other's place


def trade(t):
    u = seg(t, 0.72, 2.4)
    side = lambda v: 10.0 * math.sin(math.pi * v) ** 2
    start, far = -OUT, DOCK + OUT
    out, back = seg(t, 0.3, 0.95), seg(t, 2.72, 3.5)
    draw = seg(t, 3.55, 4.05)
    z = start * out + (far - start) * u + (DOCK - far) * back - IN_Z * draw
    ds = (side(min(1, u + 0.01)) - side(max(0, u - 0.01))) / 0.02
    turn = math.degrees(math.atan2(ds, abs(far - start))) + 180 * seg(t, 2.3, 2.85)
    going = bump(0.62, 0.33)(t) + seg(t, 0.95, 1.2) * (1 - seg(t, 2.2, 2.45)) + 0.7 * bump(2.67, 0.3)(t) + bump(3.3, 0.33)(t)
    going = min(1, going)
    step = math.sin(TAU * t / 0.24) * going
    bare = out * (1 - back)
    down = seg(t, 0.0, 0.28)
    ov = tucked(draw, down)
    r, _, sc = ov["body"]
    gone = 1 - seg(t, 4.1, 4.2) * (1 - seg(t, 4.3, 4.4)) * 0.999
    home = t > 4.25
    if home:
        turn, z = 0, IN_Z
    ov["body"] = ((0, turn, 2.0 * step), (-side(u), -0.5 * bare + 0.3 * abs(step) - 0.2 * draw, z), tuple(v * gone for v in sc))
    legs = {}
    for i, s in LEG_IDS:
        sx = 1 if s == "l" else -1
        k = step * (1 if (i + (s == "r")) % 2 else -1)
        legs[f"leg_{i}_{s}"] = ((0, 15 * k, sx * 12 * max(0, k) + sx * 3 * bare), (0, 0, 0), (1, 1, 1))
    glance = bump(1.7, 0.4)(t)               # as they pass, each looks the other over
    feel = bump(2.85, 0.14)(t) + bump(3.1, 0.12)(t)
    for s, sx in SIDES:
        legs[f"stalk_{s}"] = ((-12 * bare + 8 * math.sin(TAU * t / 0.7 + sx) * bare, 0, 16 * glance), (0, 0, 0), (1, 1, 1))
        legs[f"antenna_{s}"] = ((16 * math.sin(TAU * t / 0.3 + sx) * bare, 0, 0), (0, 0, 0), (1, 1, 1))
    legs["arm_l"] = ((-14 * bare - 20 * glance + 22 * feel, 0, 0), (0, 0, 0), (1, 1, 1))
    legs["arm_r"] = ((-10 * bare, 10 * bare, 0), (0, 0, 0), (1, 1, 1))
    legs["tail"] = ((0, 14 * math.sin(TAU * t / 0.8) * bare, 0), (0, 0, 0), (1, 1, 1))
    legs["tail_2"] = ((6 * bare, 18 * math.sin(TAU * t / 0.8 - 0.9) * bare, 0), (0, 0, 0), (1, 1, 1))
    settle = bump(3.98, 0.08)(t) - 0.6 * bump(4.12, 0.08)(t)
    return summed(summed(ov, legs), one("shell", (0, 0, 5 * settle), (0, 0.4 * abs(settle), 0)))


clips["trade"] = table_clip(L, 138, trade, "hold")

write(M, clips)
print("walk %.3f blocks/s, run %.3f" % (speed_bps(WALK[0], WALK[2], WALK[1]), speed_bps(RUN[0], RUN[2], RUN[1])))
