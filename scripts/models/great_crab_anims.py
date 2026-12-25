#!/usr/bin/env python3
"""The Great Crab, its clips (2026-12-25): a very large crab that takes itself very seriously, under a house far too big for it.

Run after great_crab.py: python3 scripts/models/great_crab_anims.py. Every clip is written here; GreatCrab.java wires them, and the times
of its blows there (GreatCrab.Act) are the times here. The house is heavy: it chases the body on a spring and rocks after every stop.
What it feels is in its eyes: the stalks rise, droop and lean, the lids narrow, and the two never quite agree.
"""
import math

from animcheck import Rig
from animlib import TAU, bump, hand_over, sn, write
from bosskit import Lag, Stage, keys, shake, snap
from gaitlib import speed_bps, step_shape
from posekit import pos, pose, rot, scl, ss, window

M = "great_crab"
rig = Rig(M)
SIDES = (("l", 1), ("r", -1))
LEG_IDS = [(i, s) for i in range(3) for s, _ in SIDES]
LEGS = [[(f"leg_{i}_{s}", [1, 2]), (f"shin_{i}_{s}", [2])] for i, s in LEG_IDS]


def carried(p):
    """Where the body puts the house: up with its back, over with its lean."""
    r, q = p.get("body", {}).get("rotation", (0, 0, 0)), p.get("body", {}).get("position", (0, 0, 0))
    return [r[0] * 0.8, r[1] * 0.75, r[2] * 0.9, q[0], q[1] + math.sin(math.radians(r[0])) * 30, q[2]]


stage = Stage(rig, LEGS, 0.0, [Lag("shell", carried, 1.5, 0.32)])
bare = Stage(rig, LEGS, 0.0, [])


# ------------------------------------------------------------------ its face
def eyes(p, up=0.0, lean=0.0, lid=0.0, cross=0.0, wide=0.0, l=None, r=None):
    """up: the stalks stand (+) or droop (-); lean: both to its right; lid 0 open .. 1 shut, under 0 raised; cross: the eyes turn in to
    each other; wide: they grow. l and r: a lid of its own for either."""
    for s, sx in SIDES:
        rot(p, f"stalk_{s}", -10 * up + (30 * max(0, -up)), 0, sx * -10 * up - 14 * lean)
        rot(p, f"stalk_{s}_2", -6 * up + 34 * max(0, -up), 0, -10 * lean)
        rot(p, "eye_left" if sx > 0 else "eye_right", 0, sx * 26 * cross + 12 * lean, 0)
        v = (l if sx > 0 else r)
        v = lid if v is None else v
        rot(p, f"lid_{s}", 52 * v, 0, sx * 10 * max(0.0, min(v, 0.5)))
        scl(p, "eye_left" if sx > 0 else "eye_right", 1 + 0.16 * wide, 1 + 0.16 * wide, 1 + 0.1 * wide)
        scl(p, f"lid_{s}", 1 + 0.17 * wide, 1 + 0.17 * wide, 1 + 0.12 * wide)
    return p


def blink(p, *times):
    def at(t):
        return max((bump(c, 0.12)(t) for c in times), default=0)
    return at


def busy(p, t, k=1.0):
    """Feelers and mouthparts, never still. Periods divide 4 s."""
    for s, sx in SIDES:
        o = 0 if sx > 0 else 2.2
        rot(p, f"antenna_{s}", 7 * k * sn(2.0, t, o), -sx * 12 * k * sn(4.0, t, o), 0)
        rot(p, f"antenna_{s}_tip", 10 * k * sn(2.0, t, o - 0.9), -sx * 9 * k * sn(4.0, t, o - 0.6), 0)
        rot(p, f"palp_{s}", 12 * k * max(0, sn(0.5, t, o)), 0, sx * 5 * k * sn(1.0, t, o))
        rot(p, f"jaw_{s}", 0, -sx * 7 * k * max(0, sn(1.0, t, o * 0.5)), 0)
    return p


def base(t):
    """Breath, both eyes looking about each for itself, the great claw resting heavy on the ground."""
    p = pose()
    b = sn(4.0, t)
    pos(p, "body", 0, 1.1 * b, 0)
    rot(p, "body", 1.2 * sn(4.0, t, 0.7), 0, 0.9 * sn(4.0, t, 1.9))
    rot(p, "arm_r", 2 + 1.5 * sn(4.0, t, 2.6), 0, 0)
    rot(p, "claw_r", 5 - 1.2 * b, 0, 0)
    rot(p, "arm_l", -4 + 3 * sn(4.0, t, 1.2), 4 * sn(4.0, t), 0)
    rot(p, "finger_r", -5 - 9 * bump(2.6, 0.2)(t % 4), 0, 0)
    rot(p, "finger_l", -7 - 16 * bump(0.9, 0.16)(t % 4) - 16 * bump(1.3, 0.16)(t % 4), 0, 0)
    shut = bump(1.9, 0.12)(t % 4)
    eyes(p, up=0.1 * b, lid=0.12, l=0.12 + 0.88 * shut, r=0.14 + 0.86 * bump(2.02, 0.12)(t % 4))
    rot(p, "stalk_l", 6 * sn(4.0, t, 0.4), 0, 5 * sn(2.0, t))
    rot(p, "stalk_r", 6 * sn(4.0, t, 3.0), 0, 5 * sn(2.0, t, 2.1))
    return busy(p, t)


clips = {"idle": stage.shoot(4.0, base, fps=8)}


# It lifts the small claw to one eye and wipes it, holds it off to look at it, wipes the other, and is satisfied.
def wipe(t):
    p = base(t % 4)
    w = window(t, 0.2, 0.7, 4.0, 4.5)
    rub = lambda c: bump(c, 0.5)(t) * math.sin(TAU * (t - c) / 0.28)
    rot(p, "arm_l", -44 * w, -34 * w + 9 * rub(1.4) + 9 * rub(3.1), 0)
    rot(p, "fore_l", -42 * w, 6 * w, 0)
    rot(p, "claw_l", -34 * w, (30 - 46 * window(t, 2.1, 2.5, 3.6, 3.9)) * w, 0)
    first, second = window(t, 0.8, 1.0, 1.8, 2.0), window(t, 2.6, 2.8, 3.5, 3.7)
    rot(p, "stalk_l", 16 * first, 0, 16 * first)
    rot(p, "lid_l", 44 * first, 0, 0)
    rot(p, "stalk_r", 18 * second, 0, 30 * second)
    rot(p, "lid_r", 44 * second, 0, 0)
    rot(p, "body", 0, 5 * second * w - 5 * first * w, 0)
    look = window(t, 1.95, 2.1, 2.5, 2.65)
    eyes(p, up=0.3 * look, cross=0.8 * look, wide=0.5 * look)
    return p


clips["idle_wipe"] = stage.shoot(4.8, wipe, loop=False, fps=14)


# Its great claw drums on the ground, one, two, three, while it looks down its nose.
def drum(t):
    p = base(t % 4)
    w = window(t, 0.2, 0.6, 3.2, 3.7)
    tap = sum(bump(c, 0.17)(t) for c in (0.8, 1.15, 1.5, 2.2, 2.45, 2.7))
    rot(p, "claw_r", (-16 + 0) * tap * w, 0, 0)
    rot(p, "finger_r", -12 * tap * w, 0, 0)
    rot(p, "body", -5 * w, 7 * w, -3 * w)
    eyes(p, up=0.6 * w, lean=-0.6 * w, l=0.5 * w, r=0.32 * w)
    pos(p, "body", 0, 2 * w + 0.7 * tap, 0)
    return p


clips["idle_drum"] = stage.shoot(4.0, drum, loop=False, fps=16)


# It turns its eyes right back to see how the house sits, hitches it up twice, and lets it down.
def hitch(t):
    p = base(t % 4)
    w = window(t, 0.2, 0.7, 3.3, 3.9)
    up = bump(1.7, 0.35)(t) + bump(2.6, 0.35)(t)
    for s, sx in SIDES:
        rot(p, f"stalk_{s}", -34 * w, 0, sx * -16 * w)
        rot(p, "eye_left" if sx > 0 else "eye_right", 0, sx * 130 * window(t, 0.4, 0.9, 3.0, 3.5), 0)
        rot(p, f"lid_{s}", 0, sx * 130 * window(t, 0.4, 0.9, 3.0, 3.5), 0)
    pos(p, "body", 0, -5 * bump(1.35, 0.3)(t) + 9 * up - 4 * bump(2.2, 0.3)(t), 0)
    rot(p, "body", -6 * up, 0, 5 * bump(1.7, 0.4)(t) - 5 * bump(2.6, 0.4)(t))
    return p


clips["idle_hitch"] = stage.shoot(4.0, hitch, loop=False, fps=16)


# ------------------------------------------------------------------ gaits
def gait(L, stride, duty, phases, bob, heave, lift, lean, fps, lid, reach=0.0):
    def fn(t):
        p = pose()
        pos(p, "body", 1.6 * sn(L, t), 1.5 + bob * math.cos(TAU * 2 * t / L), 0)
        rot(p, "body", lean + 1.8 * sn(L / 2, t), 3 * sn(L, t), heave * sn(L, t, 0.4))
        rot(p, "arm_r", -10 - reach + 5 * sn(L / 2, t, 0.8), 5 * sn(L, t), 0)
        rot(p, "claw_r", 4 + 5 * sn(L / 2, t, 0.1), 0, 4 * sn(L, t))
        rot(p, "arm_l", -12 - reach + 7 * sn(L / 2, t, 1.8), 7 * sn(L, t), 0)
        rot(p, "claw_l", 6 * sn(L / 2, t, 1), 0, 0)
        rot(p, "finger_r", -8 - 6 * sn(L, t), 0, 0)
        rot(p, "finger_l", -10 - 9 * sn(L, t, 2), 0, 0)
        eyes(p, up=0.1, lid=lid)
        for s, sx in SIDES:  # the stalks whip after every step
            o = 0 if sx > 0 else 1.5
            rot(p, f"stalk_{s}", 7 * sn(L / 2, t, o - 0.9), 0, 7 * sn(L, t, o))
            rot(p, f"stalk_{s}_2", 8 * sn(L / 2, t, o - 1.8), 0, 8 * sn(L, t, o - 0.8))
            rot(p, f"antenna_{s}", 8 * sn(L / 2, t, o), -sx * 7 * sn(L, t, o), 0)
            rot(p, f"antenna_{s}_tip", 12 * sn(L / 2, t, o - 1), 0, 0)
            rot(p, f"palp_{s}", 10 * max(0, sn(L / 2, t, o)), 0, 0)
        return p

    def feet(t, k):
        f, h = step_shape(t / L - phases[k], duty, lift)
        return 0, h, -stride * f, 1
    return stage.shoot(L, fn, fps=fps, feet=feet)


wave = [((2 - i) / 3.0 + (0.5 if s == "r" else 0)) % 1.0 for i, s in LEG_IDS]
tripod = [0.0 if (i + (s == "r")) % 2 == 0 else 0.5 for i, s in LEG_IDS]
WALK, RUN = (1.6, 38, 0.64), (0.72, 50, 0.52)
clips["walk"] = gait(*WALK, wave, bob=1.4, heave=4, lift=13, lean=0, fps=20, lid=0.15)
clips["run"] = gait(*RUN, tripod, bob=2.6, heave=5, lift=15, lean=5, fps=33, lid=0.34, reach=14)


# ------------------------------------------------------------------ in its house and out of it
def tucked(p, f, down):
    """Drawn in by f (0..1), the house let down onto the ground by `down`."""
    pos(p, "body", 0, 10 * f, 34 * f)
    scl(p, "body", *[1 - 0.42 * f] * 3)
    pos(p, "shell", 0, -30 * down, 0)
    rot(p, "shell", 11 * down, 0, 0)                            # level, on its cheeks and its teeth
    for i, s in LEG_IDS:
        sx = 1 if s == "l" else -1
        rot(p, f"leg_{i}_{s}", 0, sx * (i - 1) * -22 * f, sx * 40 * f)
        rot(p, f"shin_{i}_{s}", 0, 0, -sx * 128 * f)
        scl(p, f"leg_{i}_{s}", *[1 - 0.35 * f] * 3)
    for s, sx in SIDES:
        rot(p, f"arm_{s}", -10 * f, sx * 40 * f, 0)
        rot(p, f"claw_{s}", 0, sx * 30 * f, 0)
        scl(p, f"arm_{s}", *[1 - 0.35 * f] * 3)
        rot(p, f"stalk_{s}", 74 * f, 0, sx * -20 * f)
        rot(p, f"antenna_{s}", 40 * f, 0, 0)
        scl(p, f"antenna_{s}", *[1 - 0.8 * f] * 3)
        rot(p, f"lid_{s}", 52 * f, 0, 0)
    scl(p, "tail", *[1 - 0.3 * f] * 3)
    return p


def loose(t, k):
    return 0, 0, 0, 0


# Drawn in (0.8 s): one look at you, eyes shut, legs up, and the house comes down on the ground.
def tuck(t):
    p = pose()
    f, d = ss(0.18, 0.5, t), ss(0.32, 0.5, t) ** 2
    tucked(p, f, d)
    eyes(p, up=0.9 * bump(0.12, 0.16)(t), wide=bump(0.12, 0.16)(t))
    rot(p, "shell", shake(t, 0.5, 0.3, 3, 9), 0, shake(t, 0.5, 0.3, 5, 7))
    pos(p, "shell", 0, 3 * bump(0.58, 0.07)(t), 0)
    return p


def lets_go(at, gone):
    return lambda t, k: (0, 0, 0, 1 - ss(at, gone, t))


clips["tuck"] = bare.shoot(0.8, tuck, loop="hold", fps=30, feet=lets_go(0.1, 0.3))


# The house spins like a top, its snout low, its horns out (0.5 s a turn).
def spin(t):
    p = tucked(pose(), 1, 1)
    u = t / 0.5
    rot(p, "root", 0, 360 * u, 0)
    rot(p, "shell", 3.0 * math.cos(TAU * u), 0, 3.0 * math.sin(TAU * u))
    pos(p, "shell", 0, 2.4 + 1.2 * math.sin(TAU * 2 * u), 0)
    return p


def whirl():
    from posekit import clip
    c = clip(0.5, spin, loop=True, steps=16)
    # one straight turn: a curve through the keys would slow at the seam
    c["bones"]["root"]["rotation"] = {"0.0": {"post": {"vector": [0, 0, 0]}, "lerp_mode": "linear"}, "0.5000": {"post": {"vector": [0, 360, 0]}, "lerp_mode": "linear"}}
    return c


clips["spin"] = whirl()


# Dizzy (5 s): the house slows and rocks to a stop. Two eyes come out from under it, going round and round, each its own way. The legs come
# out in no order, it stands, walks into nothing, sits down hard, shakes itself, and is itself again.
def dizzy(t):
    p = pose()
    f = 1 - 0.45 * ss(0.5, 0.9, t) - 0.55 * ss(1.0, 1.6, t)
    d = 1 - 0.5 * ss(0.9, 1.6, t) - 0.5 * ss(1.3, 1.9, t)
    tucked(p, f, d)
    turn = 1 - t / 0.8
    rot(p, "shell", 0, 150 * turn * turn if t < 0.8 else 0, 9 * math.sin(TAU * t / 0.8) * math.exp(-t * 1.1))
    peek = ss(0.55, 0.85, t) * (1 - ss(4.2, 4.6, t))
    for s, sx in SIDES:
        a = TAU * t / 0.62 * sx + (0 if sx > 0 else 2)
        rot(p, f"stalk_{s}", (20 * math.sin(a)) * peek - 74 * f * peek, 0, 20 * math.cos(a) * peek)
        rot(p, f"stalk_{s}_2", 14 * math.sin(a - 0.7) * peek, 0, 14 * math.cos(a - 0.7) * peek)
        rot(p, "eye_left" if sx > 0 else "eye_right", 0, 0, sx * 28 * math.sin(a * 0.5) * peek)
        rot(p, f"lid_{s}", (-52 * f + (14 if sx > 0 else 30)) * peek, 0, 0)
        rot(p, f"antenna_{s}", 18 * math.sin(a + 1) * peek, 0, 0)
    on = ss(1.5, 2.0, t)
    sway = math.exp(-max(0, t - 3.4) * 1.5) * on
    rot(p, "body", -4 * math.sin(TAU * t / 1.5) * sway, 6 * math.sin(TAU * t / 1.9) * sway, 9 * math.sin(TAU * t / 1.24) * sway)
    pos(p, "body", 5 * math.sin(TAU * t / 1.24 + 0.6) * sway, 0, 0)
    sit = ss(2.7, 2.95, t) - ss(3.5, 3.9, t)
    pos(p, "body", 0, -15 * sit + 2 * bump(3.02, 0.1)(t), 0)
    pos(p, "shell", 0, -14 * sit, 0)
    rot(p, "body", -11 * sit, 0, 0)
    rot(p, "shell", -5 * sit + shake(t, 2.95, 0.5, 4, 5), 0, 8 * math.sin(TAU * t / 1.24 - 0.8) * sway)
    rattle = window(t, 3.95, 4.05, 4.35, 4.6) * math.sin(TAU * t / 0.14)
    rot(p, "body", 0, 9 * rattle, 5 * rattle)
    rot(p, "shell", 0, 6 * rattle, -4 * rattle)
    for s, sx in SIDES:
        rot(p, f"arm_{s}", 24 * sit, -sx * 12 * sit, 0)
        rot(p, f"stalk_{s}", 0, 0, 16 * math.sin(TAU * t / 0.14 + 0.6) * window(t, 3.95, 4.05, 4.35, 4.6))
    return p


def stagger(t, k):
    i, s = LEG_IDS[k]
    w = ss(1.05 + 0.13 * ((k * 5) % 6), 1.35 + 0.13 * ((k * 5) % 6), t)
    u = (t - 1.9 - 0.11 * ((k * 3) % 6)) / 0.4
    h = 9 * math.sin(math.pi * u) if 0 < u < 1 else 0
    v = (t - 3.6 - 0.05 * k) / 0.25
    h += 6 * math.sin(math.pi * v) if 0 < v < 1 else 0
    out = (1 if s == "r" else -1) * 7 * (ss(1.9, 2.4, t) - ss(3.6, 3.9, t))
    return out, h, 6 * math.sin(k * 2.4) * (ss(1.9, 2.4, t) - ss(3.6, 3.9, t)), w


clips["dizzy"] = bare.shoot(5.0, dizzy, loop=False, fps=20, feet=stagger)


# ------------------------------------------------------------------ blows. In the game a blow lands (n - 4) / 20 s into its clip.
# The slam (5 s; lands at 1.05 s, tick 25): it goes back on its hind legs with the great claw as high as it will go, holds it there
# shaking, and brings all of it down. The claw goes in up to the wrist. It pulls. It braces both front legs and pulls. It comes out, and so
# does the crab, backward.
HIT = 1.05


def slam(t):
    p = pose()
    up = ss(0.0, 0.62, t) * (1 - snap((0.86, 0.0), (HIT, 1.0))(t))
    dn = snap((0.88, 0.0), (HIT, 1.0))(t)
    stuck = dn * (1 - ss(3.62, 3.74, t))
    tug = [bump(c, w)(t) for c, w in ((1.9, 0.26), (2.5, 0.26), (3.35, 0.42))]
    pull = tug[0] * 0.55 + tug[1] * 0.75 + tug[2] * 1.15
    free = window(t, 3.62, 3.74, 4.1, 4.8)
    quake = math.sin(TAU * t / 0.09) * window(t, 0.45, 0.6, 0.82, 0.9)
    rot(p, "body", -23 * up + 14 * stuck - 11 * pull - 15 * free, -14 * up + 6 * stuck - 4 * pull, 7 * up - 7 * stuck + 5 * tug[1] - 3 * tug[0] + 0.6 * quake)
    pos(p, "body", 0, 9 * up - 7 * stuck + 1.5 * pull + 4 * free, 7 * up - 9 * stuck + 8 * pull + 10 * free)
    rot(p, "arm_r", -74 * up + 17 * stuck - 5 * pull - 30 * free + 1.4 * quake, -16 * up, 0)
    rot(p, "fore_r", -4 * up + 4 * stuck, 26 * up - 12 * free, 0)
    rot(p, "claw_r", -8 * up + 21 * stuck + 8 * pull - 24 * free, 14 * up, 0)
    rot(p, "finger_r", -44 * up - 3 * stuck - 30 * free, 0, 0)
    rot(p, "arm_l", -34 * up + 12 * stuck - 30 * pull - 44 * free, -20 * up + 12 * pull, 0)
    rot(p, "claw_l", -20 * free + 20 * pull, 0, 0)
    rot(p, "finger_l", -24 * up - 20 * free, 0, 0)
    look = window(t, 1.3, 1.45, 1.6, 1.8)                       # at the claw, then at you, then it pulls
    you = window(t, 2.75, 2.85, 2.98, 3.1)
    eyes(p, up=0.7 * up - 0.3 * stuck + 0.9 * free + 0.9 * you, lid=0.42 * up + 0.1 * stuck + 0.75 * max(tug), lean=0.55 * look, cross=0.5 * look,
         wide=0.7 * look + 0.9 * you + 1.0 * free)
    for s, sx in SIDES:
        rot(p, f"stalk_{s}", 26 * bump(HIT + 0.05, 0.14)(t) + shake(t, HIT, 0.5, 12, 5), 0, shake(t, 3.74, 0.6, 14, 4))
        rot(p, f"antenna_{s}", -20 * up + 24 * bump(HIT + 0.08, 0.2)(t), 0, 0)
        rot(p, f"jaw_{s}", 0, -sx * (22 * up + 18 * max(tug)), 0)
    return p


def brace(t, k):
    i, s = LEG_IDS[k]
    if i == 0:                                                  # the front pair come off the ground with the claw, and then dig in
        u = window(t, 0.12, 0.5, 0.86, 1.02)
        dig = ss(2.7, 3.0, t) - ss(3.75, 4.3, t)
        step = bump(2.85, 0.15)(t) + bump(4.05, 0.25)(t)
        return (1 if s == "r" else -1) * 5 * dig, 26 * u + 9 * step, -10 * u - 13 * dig, 1
    back = window(t, 3.7, 3.95, 4.3, 4.8)
    step = bump(3.8 + 0.09 * k, 0.12)(t) + bump(4.55 + 0.05 * k, 0.12)(t)
    return 0, 9 * step, 11 * back, 1


clips["slam"] = stage.shoot(5.0, slam, loop=False, fps=24, feet=brace)


# The sweep (1.6 s; lands at 0.55 s, tick 15): the small claw drawn right back across it, and then low along the ground from its left to
# its right, the whole front of it going round with the blow.
def sweep(t):
    p = pose()
    back = ss(0, 0.36, t) * (1 - ss(0.4, 0.58, t))
    go = ss(0.42, 0.64, t) * (1 - ss(0.85, 1.5, t))
    rot(p, "body", 3 * back + 5 * go, -24 * back + 27 * go, -6 * back + 6 * go)
    pos(p, "body", 3 * back - 4 * go, -4 * back - 6 * go, 2 * back - 5 * go)
    rot(p, "arm_l", -8 * back + 12 * go, -40 * back + 62 * go, 0)
    rot(p, "fore_l", 0, -26 * back + 30 * go, 0)
    rot(p, "claw_l", 6 * go, -30 * back + 22 * go, 0)
    rot(p, "finger_l", -34 * back - 6 * go, 0, 0)
    rot(p, "arm_r", -12 * back - 8 * go, 8 * back - 10 * go, 0)
    eyes(p, up=-0.15 * back, lean=-0.5 * back + 0.9 * go, lid=0.45 * back + 0.25 * go)
    for s, sx in SIDES:
        rot(p, f"stalk_{s}_2", 0, 0, -18 * go)
        rot(p, f"antenna_{s}", 0, -16 * back + 26 * go, 0)
    return busy(p, t, 0.4)


clips["sweep"] = stage.shoot(1.6, sweep, loop=False, fps=24)

# The grab. It opens the great claw at you and creeps it nearer, one eye narrowed (`grab`; it shuts at 0.65 s, tick 17).
OPEN = {"body": (4, -8, 0), "arm_r": (-14, 12, 0), "fore_r": (0, 6, 0), "claw_r": (4, 0, 0), "finger_r": (-52, 0, 0), "arm_l": (-20, 16, 0)}


def mix_in(p, pose_, w):
    for b, r in pose_.items():
        rot(p, b, *[v * w for v in r])


def grab(t):
    p = pose()
    w = ss(0, 0.4, t)
    go = snap((0.5, 0.0), (0.65, 1.0))(t)
    mix_in(p, OPEN, w)
    pos(p, "body", 0, -3 * w, 5 * w - 15 * go)
    rot(p, "body", 5 * go, 8 * go, 0)
    rot(p, "arm_r", 4 * go, -16 * go, 0)
    rot(p, "finger_r", 47 * go - 5 * math.sin(TAU * t / 0.2) * w * (1 - go), 0, 0)
    eyes(p, up=0.1 * w, lean=0.35 * w, l=0.55 * w, r=0.2 * w)
    return busy(p, t, 0.5)


clips["grab"] = stage.shoot(0.75, grab, loop="hold", fps=32)
AT_GRAB = grab(0.75)


def from_grab(p, k):
    """The end of `grab`, by k: what follows it starts there."""
    for b, ch in AT_GRAB.items():
        if b.startswith(("antenna", "palp", "jaw")):
            continue
        for c, v in ch.items():
            if c == "rotation":
                rot(p, b, *[x * k for x in v])
            elif c == "position":
                pos(p, b, *[x * k for x in v])


# Got you (2.6 s): up to its face, both eyes down to look you over, a sniff with the feelers, not worth keeping; and over its shoulder
# (thrown at 1.55 s). It dusts off its claw.
def toss(t):
    p = pose()
    from_grab(p, 1 - ss(0, 0.35, t))
    up = ss(0.05, 0.5, t) * (1 - ss(1.25, 1.5, t))
    wind = bump(1.28, 0.2)(t)
    over = snap((1.32, 0.0), (1.58, 1.0))(t) * (1 - ss(1.8, 2.4, t))
    near = window(t, 0.45, 0.65, 1.05, 1.2)
    rot(p, "arm_r", -34 * up + 14 * wind - 104 * over, -20 * up + 18 * over, 0)
    rot(p, "fore_r", -16 * up - 26 * over, -8 * up + 10 * over, 0)
    rot(p, "claw_r", -6 * up - 24 * over, -16 * up, 16 * up)
    rot(p, "finger_r", 4 * up - 50 * over, 0, 0)
    rot(p, "body", -8 * up + 9 * wind - 16 * over, 6 * up - 6 * wind + 22 * over, -4 * up + 9 * over)
    pos(p, "body", 0, 3 * up + 5 * over, 3 * over)
    eyes(p, up=0.55 * near + 0.5 * over, cross=0.8 * near, lean=0.75 * near + 0.7 * over, wide=0.6 * near, l=0.5 * bump(1.12, 0.16)(t), r=0.75 * bump(1.12, 0.16)(t))
    for s, sx in SIDES:
        rot(p, f"antenna_{s}", (18 + 9 * math.sin(TAU * t / 0.18 + sx)) * near, 26 * near, 0)
    dust = window(t, 1.95, 2.1, 2.4, 2.55) * math.sin(TAU * t / 0.2)
    rot(p, "finger_r", -16 * abs(dust), 0, 0)
    rot(p, "arm_l", -26 * window(t, 1.9, 2.05, 2.4, 2.58), 20 * window(t, 1.9, 2.05, 2.4, 2.58) + 10 * dust, 0)
    return busy(p, t, 0.5)


clips["toss"] = stage.shoot(2.6, toss, loop=False, fps=24)


# Missed you (1.7 s): it opens the claw a crack and looks inside.
def grab_miss(t):
    p = pose()
    from_grab(p, 1 - ss(0.1, 0.6, t))
    w = window(t, 0.25, 0.6, 1.2, 1.6)
    rot(p, "arm_r", -30 * w, -20 * w, 0)
    rot(p, "claw_r", -10 * w, -32 * w, 26 * w)
    rot(p, "finger_r", -15 * w - 12 * bump(1.0, 0.14)(t), 0, 0)
    eyes(p, up=0.3 * w, lean=0.8 * w, cross=0.9 * w, wide=0.5 * w, l=0.5 * bump(1.15, 0.14)(t))
    rot(p, "body", 0, 5 * w, -4 * w)
    return busy(p, t, 0.5)


clips["grab_miss"] = stage.shoot(1.7, grab_miss, loop=False, fps=24)


# The throw (2.2 s; it leaves the claw at 1.15 s, tick 27): the great claw goes into the ground, comes up with some of it, and lets you have it.
def hurl(t):
    p = pose()
    dig = window(t, 0.0, 0.4, 0.5, 0.75)
    up = ss(0.5, 0.9, t) * (1 - snap((0.98, 0.0), (1.17, 1.0))(t))
    go = snap((0.98, 0.0), (1.17, 1.0))(t) * (1 - ss(1.4, 2.1, t))
    grub = math.sin(TAU * t / 0.13) * dig
    rot(p, "body", 13 * dig - 17 * up + 12 * go, -6 * dig - 16 * up + 16 * go, 5 * up - 5 * go)
    pos(p, "body", 0, -6 * dig + 6 * up - 3 * go, -4 * dig + 6 * up - 7 * go)
    rot(p, "arm_r", 15 * dig - 72 * up - 22 * go, -8 * up - 14 * go, 0)
    rot(p, "fore_r", -14 * up + 4 * go, 16 * up, 0)
    rot(p, "claw_r", 17 * dig + 3 * grub - 34 * up + 4 * go, 6 * grub, 0)
    rot(p, "finger_r", -30 * dig + 10 * grub - 12 * up - 46 * go, 0, 0)
    rot(p, "arm_l", -20 * up + 10 * go, 16 * up, 0)
    eyes(p, up=0.6 * up - 0.3 * dig, lid=0.35 * up + 0.3 * dig, lean=0.4 * dig)
    for s, sx in SIDES:
        rot(p, f"stalk_{s}_2", 24 * bump(1.22, 0.16)(t), 0, 0)
    return busy(p, t, 0.4)


clips["hurl"] = stage.shoot(2.2, hurl, loop=False, fps=24)


# The call (1.7 s; knocks at 0.45 and 0.8 s, ticks 13 and 20): the great claw strikes its own house twice, and the small ones come up.
def call(t):
    p = pose()
    w = window(t, 0.0, 0.3, 1.1, 1.6)
    knock = snap((0.3, 0.0), (0.45, 1.0))(t) * (1 - ss(0.45, 0.6, t)) + snap((0.66, 0.0), (0.8, 1.0))(t) * (1 - ss(0.8, 1.0, t))
    rot(p, "body", -9 * w, 13 * w, 5 * w)
    rot(p, "arm_r", -66 * w - 14 * knock, -12 * w + 14 * knock, 0)
    rot(p, "fore_r", -6 * w - 20 * knock, 24 * w, 0)
    rot(p, "claw_r", -4 * w - 34 * knock, 12 * w, 0)
    rot(p, "finger_r", -20 * w * (1 - min(1, knock)), 0, 0)
    rot(p, "shell", shake(t, 0.45, 0.3, 4, 8) + shake(t, 0.8, 0.35, 5, 8), 0, shake(t, 0.45, 0.3, 5, 7) + shake(t, 0.8, 0.35, 6, 7))
    eyes(p, up=0.6 * w, lid=0.2 * w + 0.6 * knock)
    rot(p, "arm_l", -36 * w, 10 * w, 0)
    return busy(p, t, 0.6)


clips["call"] = stage.shoot(1.7, call, loop=False, fps=26)


# A piece of the house goes (1.6 s): the blow turns it half round, both eyes go back to see, and the small claw feels for what was there.
def crack(t):
    p = pose()
    hit = math.exp(-t / 0.22) * ss(0, 0.06, t)
    w = window(t, 0.25, 0.5, 1.1, 1.55)
    rot(p, "body", 9 * hit, 16 * hit - 8 * w, 15 * hit)
    pos(p, "body", 8 * hit, -8 * hit, 5 * hit)
    for s, sx in SIDES:
        rot(p, "eye_left" if sx > 0 else "eye_right", 0, sx * 120 * w, 0)
        rot(p, f"lid_{s}", -10 * w, sx * 120 * w, 0)
        rot(p, f"stalk_{s}", -30 * w + 24 * hit, 0, sx * -14 * w + 20 * hit)
        rot(p, f"antenna_{s}", 30 * hit, 0, 0)
    feel = math.sin(TAU * t / 0.3) * w
    rot(p, "arm_l", -70 * w, 6 * w + 9 * feel, 0)
    rot(p, "fore_l", -44 * w, 0, 0)
    rot(p, "claw_l", -40 * w + 8 * feel, 0, 0)
    rot(p, "arm_r", 10 * hit - 10 * w, 0, 0)
    eyes(p, wide=0.8 * w)
    return p


clips["crack"] = stage.shoot(1.6, crack, loop=False, fps=26)


# Struck (0.4 s): over whatever else it is at, so only the house, the lids and the feelers.
def hurt(t):
    p = pose()
    k = math.exp(-((t - 0.07) / 0.07) ** 2)
    rot(p, "house", 3 * k, 0, 4 * k - 2.5 * bump(0.24, 0.1)(t))
    for s, sx in SIDES:
        rot(p, f"lid_{s}", 44 * bump(0.12, 0.13)(t), 0, 0)
        rot(p, f"stalk_{s}_2", 16 * k, 0, 0)
    return p


clips["hurt"] = bare.shoot(0.4, hurt, loop=False, fps=30, feet=loose)


# ------------------------------------------------------------------ it comes (6 s)
# The ground works for a second and a half, and then the house is simply taken: up out of the ground under it, higher than it meant to, and
# down so hard that everything rocks (at 2.35 s, tick 51). It stands shut. One eye comes out, looks at you. The other. They look at each
# other. Up on its legs, the great claw in the air, twice shut at the sky.
LANDS = 2.35


def arrive(t):
    p = pose()
    rise = ss(1.45, 1.95, t)
    pos(p, "root", 0, -128 * (1 - rise) + 34 * math.sin(math.pi * min(1, max(0, (t - 1.7) / (LANDS - 1.7)))), 0)
    f = 1 - 0.42 * ss(2.9, 3.3, t) - 0.58 * ss(4.0, 4.5, t)
    d = 1 - ss(3.9, 4.5, t)
    tucked(p, f, d)
    rot(p, "root", 0, 0, 0)
    rot(p, "shell", 14 * bump(1.9, 0.4)(t) + shake(t, LANDS, 0.7, 6, 5), 0, 7 * bump(1.95, 0.35)(t) + shake(t, LANDS, 0.8, 8, 4))
    pos(p, "shell", 0, 4 * bump(LANDS + 0.13, 0.1)(t), 0)
    one, two = ss(2.75, 3.0, t), ss(3.2, 3.42, t)
    for s, sx, k in (("r", -1, one), ("l", 1, two)):
        rot(p, f"stalk_{s}", -74 * f * k - 14 * k * (1 - ss(4.2, 4.7, t)), 0, sx * 20 * f * k)
        rot(p, f"lid_{s}", -52 * f * k + 10 * k, 0, 0)
        rot(p, f"stalk_{s}_2", 0, 0, shake(t, 2.95 if s == "r" else 3.38, 0.35, 14, 5))
    each = window(t, 3.45, 3.58, 3.85, 4.0)
    rot(p, "eye_left", 0, 52 * each, 0)
    rot(p, "eye_right", 0, -52 * each, 0)
    rot(p, "lid_l", 0, 52 * each, 0)
    rot(p, "lid_r", 0, -52 * each, 0)
    show = window(t, 4.4, 4.75, 5.5, 5.95)
    snaps = bump(4.98, 0.11)(t) + bump(5.3, 0.11)(t)
    rot(p, "body", -20 * show, -7 * show, 0)
    pos(p, "body", 0, 9 * show, 5 * show)
    pos(p, "shell", 0, 9 * show - 10 * show, 6 * show)
    rot(p, "shell", -13 * show + shake(t, 4.98, 0.3, 2, 8) + shake(t, 5.3, 0.4, 3, 8), 0, 0)
    rot(p, "arm_r", -70 * show, 10 * show, 0)
    rot(p, "claw_r", -26 * show, -14 * show, 0)
    rot(p, "finger_r", -48 * show * (1 - min(1, snaps)), 0, 0)
    rot(p, "arm_l", -60 * show, 0, 0)
    rot(p, "finger_l", -44 * show * (1 - min(1, snaps)), 0, 0)
    for s, sx in SIDES:
        rot(p, f"jaw_{s}", 0, -sx * 24 * show, 0)
        rot(p, f"lid_{s}", 22 * show, 0, 0)
    return p


def out(t, k):
    i, s = LEG_IDS[k]
    at = 3.95 + 0.07 * ((k * 5) % 6)
    show = window(t, 4.45, 4.7, 5.5, 5.8) if i == 0 else 0
    return 0, 22 * show, -8 * show, ss(at, at + 0.3, t)


clips["arrive"] = bare.shoot(6.0, arrive, loop=False, fps=22, feet=out)

# ------------------------------------------------------------------ and goes (7.5 s, held)
# The last of the house comes down round it (0.5 s, tick 14). It stands there in the light with nothing on. It looks behind it. It looks at you.
# Both claws go back to cover what they can, and it goes off sideways on tiptoe, three steps, before it remembers that it is dead.
BURST = 0.5


def death(t):
    p = pose()
    hit = window(t, 0, 0.12, 0.3, 0.6)
    gone = 1 - ss(BURST - 0.02, BURST + 0.06, t) * 0.999
    scl(p, "house", gone, gone, gone)
    rot(p, "body", 13 * hit, 0, 0)
    pos(p, "body", 0, -12 * hit, 0)
    rot(p, "shell", 5 * math.sin(TAU * t / 0.11) * hit, 0, 6 * math.sin(TAU * t / 0.13) * hit)
    stand = window(t, 0.8, 1.1, 4.3, 4.8)
    back = window(t, 1.35, 1.65, 2.15, 2.35)
    you = window(t, 2.35, 2.5, 3.0, 3.15)
    hide_ = window(t, 2.75, 3.05, 4.35, 4.7)
    tip = window(t, 3.15, 3.3, 4.3, 4.6)
    down = snap((4.75, 0.0), (5.15, 1.0))(t)
    roll = ss(5.1, 5.5, t)
    pos(p, "body", 0, 5 * stand + 6 * tip, 0)
    trot = math.sin(TAU * (t - 3.15) / 0.36) * tip
    rot(p, "body", 0, -8 * hide_, 4 * trot)
    for s, sx in SIDES:
        eye = "eye_left" if sx > 0 else "eye_right"
        rot(p, eye, 0, sx * 150 * back, 0)
        rot(p, f"lid_{s}", 0, sx * 150 * back, 0)
        rot(p, f"stalk_{s}", -40 * back + 10 * trot * sx, 0, sx * -12 * back)
        rot(p, f"arm_{s}", -10 * hide_, -sx * 92 * hide_, 0)
        rot(p, f"fore_{s}", 0, -sx * 46 * hide_, 0)
        rot(p, f"claw_{s}", 0, -sx * 40 * hide_, 0)
        rot(p, f"antenna_{s}", -20 * you, 0, 0)
    eyes(p, wide=0.5 * back + 1.0 * you, up=0.5 * you, l=0.55 * hit + 0.9 * bump(2.7, 0.1)(t), r=0.55 * hit + 0.9 * bump(2.7, 0.1)(t))
    rot(p, "tail", 0, 13 * math.sin(TAU * t / 0.7) * stand * (1 - 0.6 * hide_), 0)
    rot(p, "tail_2", 10 * hide_, 16 * math.sin(TAU * t / 0.7 - 0.8) * stand, 0)
    rot(p, "tail_3", 26 * hide_, 18 * math.sin(TAU * t / 0.7 - 1.6) * stand, 0)
    freeze = bump(4.6, 0.2)(t)
    eyes(p, wide=0.8 * freeze, up=0.9 * freeze)
    pos(p, "root", -26 * ss(3.15, 4.3, t), 0, 0)
    pos(p, "body", 0, -15 * down + 4 * bump(5.24, 0.1)(t), 0)
    rot(p, "body", 0, 0, 9 * roll)
    dead = ss(5.2, 6.1, t)
    eyes(p, up=-1.0 * dead, l=0.95 * ss(5.7, 6.4, t), r=0.8 * ss(6.2, 7.0, t))
    for s, sx in SIDES:
        rot(p, f"arm_{s}", 16 * dead, 0, 0)
        rot(p, f"finger_{s}", -20 * ss(5.4, 6.4, t), 0, 0)
        rot(p, f"antenna_{s}", 26 * dead, 0, 0)
        rot(p, f"jaw_{s}", 0, -sx * 26 * dead, 0)
    for i, s in LEG_IDS:
        sx = 1 if s == "l" else -1
        twitch = 7 * math.sin(TAU * t / 0.17 + i) * window(t, 5.9 + 0.2 * i, 6.0 + 0.2 * i, 6.1 + 0.2 * i, 6.5 + 0.2 * i)
        rot(p, f"leg_{i}_{s}", 0, sx * (1 - i) * 10 * down, sx * (-9 * down + 30 * dead + twitch))
        rot(p, f"shin_{i}_{s}", 0, 0, sx * (20 * down - 84 * dead - twitch))
    return p


def tiptoe(t, k):
    u = (t - 3.15) / 0.36 + (0.5 if (LEG_IDS[k][0] + (LEG_IDS[k][1] == "r")) % 2 else 0)
    walk = window(t, 3.15, 3.25, 4.2, 4.35)
    h = 11 * max(0, math.sin(TAU * u)) * walk
    side = -7 * math.cos(TAU * u) * walk
    return side, h, 0, 1 - ss(4.72, 4.95, t)


clips["death"] = bare.shoot(7.5, death, loop="hold", fps=22, feet=tiptoe)


# ------------------------------------------------------------------ about a player, when nothing is the matter
# It sees something small of interest: an eye comes down to look at it from very near, the other keeps a watch on everybody else.
def peer(t):
    p = base(t % 4)
    w = window(t, 0.2, 0.8, 3.1, 3.7)
    rot(p, "body", 14 * w, 8 * w, 5 * w)
    pos(p, "body", 0, -9 * w, -9 * w)
    rot(p, "stalk_r", 46 * w + 6 * math.sin(TAU * t / 0.9) * w, 0, 8 * w)
    rot(p, "stalk_r_2", 30 * w, 0, 10 * math.sin(TAU * t / 1.3) * w)
    scl(p, "eye_right", 1 + 0.16 * w, 1 + 0.16 * w, 1)
    rot(p, "stalk_l", -14 * w, 0, 18 * math.sin(TAU * t / 1.8) * w)
    rot(p, "arm_l", -20 * w, 14 * w, 0)
    rot(p, "finger_l", -30 * w * abs(math.sin(TAU * t / 0.8)), 0, 0)
    return p


clips["peer"] = stage.shoot(4.0, peer, loop=False, fps=14)


# Showing off: up on its toes, the great claw held out to one side for anybody to admire, then the other side of it.
def pose_off(t):
    p = base(t % 4)
    w = window(t, 0.2, 0.7, 3.4, 3.9)
    turn = keys((1.7, 0.0), (2.1, 1.0))(t)
    rot(p, "arm_r", -50 * w, (20 - 26 * turn) * w, 0)
    rot(p, "fore_r", -16 * w, -14 * w, 0)
    rot(p, "claw_r", -18 * w, 10 * w, (-34 + 84 * turn) * w)
    rot(p, "finger_r", -26 * (bump(1.2, 0.2)(t) + bump(2.7, 0.2)(t)) * w, 0, 0)
    rot(p, "body", -10 * w, (-10 + 20 * turn) * w, 0)
    pos(p, "body", 0, 7 * w, 0)
    eyes(p, up=0.6 * w, lean=(-0.7 + 1.4 * turn) * w, lid=0.45 * w)
    return p


clips["pose"] = stage.shoot(4.2, pose_off, loop=False, fps=14)

write(M, hand_over(clips))
print("walk %.3f blocks/s, run %.3f" % (speed_bps(WALK[0], WALK[2], WALK[1]), speed_bps(RUN[0], RUN[2], RUN[1])))
