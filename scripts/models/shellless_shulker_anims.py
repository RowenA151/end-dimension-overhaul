#!/usr/bin/env python3
"""Shellless Shulker, animation pass: a shulker's soft body with no shell, on four stubby feet; slow, wet, wobbly.

Run: python3 scripts/models/shellless_shulker_anims.py
Every clip below replaces the one of the same name.

The body is jelly: a damped spring (gaitlib.jiggle) chases every move the body makes, and its lag squashes and
stretches the body and flops the dome (its lid, hinged at the back) so the dome always arrives a little late. The feet
are separate little cubes on the root, so they can be planted exactly: in stance a foot slides back at the body's speed
(it stays put in the world), in swing it lifts and reaches forward. It walks in a trot (diagonal pairs) and runs
in a bound (front pair, then back pair) with the body stretching on the reach and bunching on the gather.
The mood clips (doze, doze_in, wake, perk, look_up, cower, greet, play) are poses laid over the idle's first one, its body
lifted wherever it would go into the floor. Run shellless_shulker_touchup.py first: they move its eyes and brows.
Directions in the JSON: +X pitches a bone nose-down (the dome lid opens on -X), the front is -z, left feet are geo +x
(a position keyframe's +x moves a bone toward geo +x: GeckoLib negates both).
"""
import math

import numpy as np

import clipends
from animcheck import Rig
from animlib import TAU, add, bump, env, fresh, hand_over, mul, sn, write
from gaitlib import jiggle, jiggle_once, speed_bps, step_shape
from posekit import clip, merge, pos, rot, scl, settle, ss, sst, window

M = "shellless_shulker"
FEET = {"foot_front_left": (1, -1), "foot_front_right": (-1, -1), "foot_back_left": (1, 1), "foot_back_right": (-1, 1)}
clips = {}


def clamp01(x):
    return max(0.0, min(1.0, x))


def ease(x):
    x = clamp01(x)
    return x * x * (3 - 2 * x)


def jelly(bob, length, freq=3.2, damping=0.28, once=False, squash=0.06, flop=9.0):
    """Body scale and dome flop from a spring chasing the body's height bob(t) (px): when the body drops, the jelly lags
    above it (stretches tall) and then sags past it (squashes); the dome flops opposite the lag."""
    lag = (jiggle_once if once else jiggle)(bob, length, freq, damping)
    scale = lambda t: [1 - 0.5 * squash * lag(t), 1 + squash * lag(t), 1 - 0.5 * squash * lag(t)]
    dome = lambda t: [flop * lag(t), 0, 0]
    return scale, dome


# ------------------------------------------------------------------ idles
# Idle: it sits soft and heavy, heaving with each breath like a set jelly nudged, leaning to one side and the other;
# now and then the lid lifts to peek out and drops shut with a wobble. Sized to be seen from six blocks off.
L = 6.0
peek = lambda t: bump(2.4, 0.45)(t) + 0.6 * bump(4.6, 0.3)(t)
bob = lambda t: -0.5 * (0.5 + 0.5 * sn(L / 3, t, -math.pi / 2)) - 0.5 * bump(2.95, 0.12)(t)
heave = lambda t: 0.5 + 0.5 * sn(L / 3, t, -math.pi / 2)
sc, dm = jelly(bob, L, squash=0.12)
clips["idle"] = fresh(L, {
    "body": {"position": add(lambda t: [0, bob(t), 0]), "rotation": add(lambda t: [0, 3 * sn(L, t), 5 * sn(L, t, 0.4)]),
             "scale": mul(lambda t: [a * b for a, b in zip(sc(t), [1 + 0.08 * heave(t), 1 - 0.13 * heave(t), 1 + 0.08 * heave(t)])])},
    "dome": {"rotation": add(lambda t: [-24 * peek(t) - 4 * heave(t - 0.2) + dm(t)[0] + 4 * bump(2.95, 0.12)(t), 9 * sn(L, t) + 14 * peek(t) * sn(1.5, t), -4 * sn(L, t, 0.1)])},
    "tail": {"rotation": add(lambda t: [5 * heave(t), 18 * sn(L / 2, t), 0])},
}, steps=72)

# Look: it rears up on its back feet, front feet pawing the air, and turns its dome to peer about.
L = 6.0
e = env(L, 0.18, 0.22)
rise = lambda t: 1.2 * e(t)
sc, dm = jelly(rise, L, freq=2.6)
pf = {}
for f, (side, fb) in FEET.items():
    if fb < 0:
        pf[f] = {"position": add(lambda t, side=side: [0, 2.2 * e(t) + 0.5 * e(t) * max(0, sn(0.9, t, side)), -0.6 * e(t)]),
                 "rotation": add(lambda t, side=side: [-35 * e(t) + 10 * e(t) * sn(0.9, t, side), 0, 0])}
    else:
        pf[f] = {"position": add(lambda t: [0, 0, -0.3 * e(t)])}
clips["idle_look"] = fresh(L, {
    "body": {"rotation": add(lambda t: [-18 * e(t), 0, 0]), "position": add(lambda t: [0, rise(t), 0.4 * e(t)]), "scale": mul(sc)},
    "dome": {"rotation": add(lambda t: [-6 * e(t) + dm(t)[0], 28 * e(t) * sn(3.0, t), 0])},
    "tail": {"rotation": add(lambda t: [14 * e(t), -12 * e(t) * sn(3.0, t, 0.6), 0])},
    **pf}, steps=90)

# Curl: it pulls in tight and flat, lid clamped, tail wrapped round, a fine shiver running through it.
L = 7.0
e = env(L, 0.2, 0.2)
shiv = lambda t: e(t) * sn(0.11, t) * (0.6 + 0.4 * sn(1.75, t))
pf = {f: {"position": add(lambda t, side=side, fb=fb: [-0.4 * side * e(t), 0, 0.5 * fb * -e(t)])} for f, (side, fb) in FEET.items()}
clips["idle_curl"] = fresh(L, {
    "body": {"scale": mul(lambda t: [1 + 0.18 * e(t) + 0.03 * shiv(t), 1 - 0.3 * e(t) + 0.05 * shiv(t) + 0.05 * e(t) * sn(1.75, t), 1 + 0.12 * e(t)]),
             "position": add(lambda t: [0, -0.4 * e(t), 0]), "rotation": add(lambda t: [0, 0, 4 * shiv(t)])},
    "dome": {"rotation": add(lambda t: [5 * e(t), 0, 0])},
    "tail": {"rotation": add(lambda t: [0, 65 * e(t), 0])},
    **pf}, steps=140)

# Shiver: a wet-dog shake that starts in the body, whips through the dome and tail a beat later, and wobbles out.
L = 5.0
e = env(L, 0.15, 0.3, start=1.5, end=3.2)
shake = lambda t: 30 * e(t) * sn(0.18, t)
lag = jiggle(shake, L, 4.0, 0.2)
clips["idle_shiver"] = fresh(L, {
    "body": {"rotation": add(lambda t: [0, shake(t), 0.35 * shake(t)]),
             "scale": mul(lambda t: [1 + 0.002 * abs(lag(t)), 1 - 0.003 * abs(lag(t)), 1])},
    "dome": {"rotation": add(lambda t: [-0.2 * abs(lag(t)), 0.35 * lag(t), 0.15 * lag(t)])},
    "tail": {"rotation": add(lambda t: [0, 0.8 * lag(t), 0])},
}, steps=300)

# Cling: lodged in a Lith's pit, flattened and gripping, feet splayed out; the lid lifts now and then to watch.
L = 4.0
peek = lambda t: bump(2.6, 0.5)(t)
clips["cling"] = fresh(L, {
    "body": {"scale": mul(lambda t: [1.08 + 0.06 * sn(L / 2, t), 0.86 - 0.08 * sn(L / 2, t), 1.08 + 0.06 * sn(L / 2, t)]), "rotation": add(lambda t: [5, 0, 0]),
             "position": add(lambda t: [0, -0.3, 0])},
    "dome": {"rotation": add(lambda t: [6 - 24 * peek(t) + 2 * sn(L / 2, t, 1), 8 * peek(t) * sn(1.0, t), 0])},
    "tail": {"rotation": add(lambda t: [6, 10 * sn(L, t), 0])},
    **{f: {"position": add(lambda t, side=side, fb=fb: [0.9 * side, 0, 0.9 * fb]),
           "rotation": add(lambda t, side=side, fb=fb: [-20 * fb, 0, 18 * side])} for f, (side, fb) in FEET.items()}}, steps=48)


# ------------------------------------------------------------------ locomotion
def gait(length, duty, stride, lift, phases, bob, pitch, stretch=None, steps=24):
    """Feet planted in stance (sliding back at the body's speed), lifted and swung forward in swing."""
    mods = {}
    for f, (side, fb) in FEET.items():
        ph = phases[f]

        def pos(t, ph=ph):
            g, h = step_shape(t / length - ph, duty, lift)
            return [0, h, -stride * g]

        def rot(t, ph=ph):
            u = (t / length - ph) % 1.0
            w = (u - duty) / (1 - duty) if u >= duty else -1
            return [-25 * math.sin(math.pi * w) if w >= 0 else 4 * (u / duty - 0.5), 0, 0]
        mods[f] = {"position": add(pos), "rotation": add(rot)}
    sc, dm = jelly(bob, length, freq=4.5, damping=0.3, squash=0.08, flop=10)
    scale = (lambda t: [a * b for a, b in zip(sc(t), stretch(t))]) if stretch else sc
    mods["body"] = {"position": add(lambda t: [0, bob(t), 0]), "rotation": add(lambda t: [pitch(t), 0, 0]), "scale": mul(scale)}
    mods["dome"] = {"rotation": add(lambda t: [dm(t)[0], 0, 0])}
    return mods


# Walk: a waddling trot, diagonal pairs together, the body bobbing twice a cycle and the dome nodding late.
WALK_L, WALK_DUTY, WALK_STRIDE = 0.34, 0.6, 5.0
L = WALK_L
trot = {"foot_front_left": 0.0, "foot_back_right": 0.0, "foot_front_right": 0.5, "foot_back_left": 0.5}
mods = gait(L, WALK_DUTY, WALK_STRIDE, 1.4, trot, lambda t: -0.25 + 0.3 * sn(L / 2, t, math.pi / 2), lambda t: 1.5 * sn(L / 2, t))
mods["body"]["rotation"] = add(lambda t: [1.5 * sn(L / 2, t), 0, 2.5 * sn(L, t)])
mods["tail"] = {"rotation": add(lambda t: [0, 12 * sn(L, t, -1.2), 0])}
clips["walk"] = fresh(L, mods, steps=24)

# Run: a bound. The front feet reach and land together, the back feet gather up behind them and push; the body
# stretches long on the reach, bunches on the gather, and the dome flops behind every push.
RUN_L, RUN_DUTY, RUN_STRIDE = 0.42, 0.35, 7.0
L = RUN_L
bound = {"foot_front_left": 0.0, "foot_front_right": 0.06, "foot_back_left": 0.5, "foot_back_right": 0.56}
mods = gait(L, RUN_DUTY, RUN_STRIDE, 2.2, bound, lambda t: 0.6 * sn(L, t, -0.6), lambda t: -6 * sn(L, t, 0.4),
            stretch=lambda t: [1 - 0.05 * sn(L, t, 0.9), 1 - 0.06 * sn(L, t, 0.9), 1 + 0.14 * sn(L, t, 0.9)], steps=30)
mods["tail"] = {"rotation": add(lambda t: [-14 * sn(L, t, -0.4), 0, 0])}
clips["run"] = fresh(L, mods, steps=30)


# ------------------------------------------------------------------ actions
# Leap: the jump starts the same tick, so the crouch is a blink; then it stretches long, feet tucked back, the lid
# blown shut, and lands in a splat that wobbles out.
L = 1.1
crouch = bump(0.04, 0.05)
air = lambda t: ease((t - 0.06) / 0.1) * (1 - ease((t - 0.42) / 0.08))
splat = lambda t: bump(0.53, 0.07)(t)
height = lambda t: -1.0 * crouch(t) + 1.0 * air(t) - 1.2 * splat(t)
wob = jiggle_once(height, L, 3.4, 0.22)
mods = {
    "body": {"position": add(lambda t: [0, height(t), 0]),
             "rotation": add(lambda t: [-14 * air(t) * (1 - ease((t - 0.25) / 0.2)) + 10 * air(t) * ease((t - 0.25) / 0.2), 0, 0]),
             "scale": mul(lambda t: [1 + 0.18 * crouch(t) - 0.12 * air(t) + 0.22 * splat(t) - 0.04 * wob(t),
                                     1 - 0.25 * crouch(t) - 0.1 * air(t) - 0.3 * splat(t) + 0.08 * wob(t),
                                     1 + 0.1 * crouch(t) + 0.3 * air(t) + 0.12 * splat(t) - 0.04 * wob(t)])},
    "dome": {"rotation": add(lambda t: [6 * air(t) - 10 * splat(t) + 9 * wob(t), 0, 0])},
    "tail": {"rotation": add(lambda t: [-20 * air(t) + 15 * splat(t) + 6 * wob(t), 0, 0])},
}
for f, (side, fb) in FEET.items():
    mods[f] = {"position": add(lambda t, side=side, fb=fb: [0.5 * side * splat(t), 1.2 * air(t), 2.0 * air(t) + 0.6 * fb * splat(t)]),
               "rotation": add(lambda t: [40 * air(t), 0, 0])}
clips["leap"] = fresh(L, mods, loop=False, steps=66)

# The bite, in two halves (combat/SwingGoal): it leans back on its hind feet, stretched tall, lid gaping and trembling...
L = 2.4
hold = lambda t: ease(t / 0.2) * (1 - ease((t - 1.9) / 0.5))
trem = lambda t: hold(t) * math.sin(TAU * t / 0.12)


def gape(op, lunge, wob, trem):
    mods = {
        "body": {"position": add(lambda t: [0, 0.6 * op(t), 1.8 * op(t) - 4.6 * lunge(t)]),
                 "rotation": add(lambda t: [-22 * op(t) + 16 * lunge(t), 0, 1.5 * trem(t)]),
                 "scale": mul(lambda t: [1 - 0.08 * op(t) + 0.06 * lunge(t), 1 + 0.2 * op(t) - 0.2 * lunge(t) + 0.07 * wob(t), 1 - 0.06 * op(t) + 0.32 * lunge(t)])},
        "dome": {"rotation": add(lambda t: [-78 * op(t) + 3 * trem(t) + 9 * lunge(t) + 6 * wob(t), 0, 0])},
        "tail": {"rotation": add(lambda t: [18 * op(t) - 16 * lunge(t), 22 * trem(t), 0])},
    }
    for f, (side, fb) in FEET.items():
        if fb < 0:
            mods[f] = {"position": add(lambda t: [0, 1.6 * op(t), 0.6 * op(t) - 2.0 * lunge(t)]), "rotation": add(lambda t: [-30 * op(t), 0, 0])}
    return mods


clips["bite_windup"] = fresh(L, gape(hold, lambda t: 0.0, lambda t: 0.0, trem), loop=False, steps=96)
# ...then lunges and the lid slams shut on you (0.15 s in), and wobbles back.
L = 0.65
lunge = lambda t: ease((t - 0.03) / 0.11) * (1 - ease((t - 0.2) / 0.3))
clips["bite"] = fresh(L, gape(lambda t: 1 - ease((t - 0.07) / 0.08), lunge, jiggle_once(lambda t: 2 * lunge(t), L, 5.0, 0.25), lambda t: 0.0), loop=False, steps=48)

# Before a leap: it squashes down flat as a coin, lid shut, feet drawn in, shivering harder and harder.
L = 2.2
hold = lambda t: ease(t / 0.3) * (1 - ease((t - 1.8) / 0.4))
trem = lambda t: hold(t) * math.sin(TAU * t / 0.1) * min(1, t / 0.5)
mods = {
    "body": {"scale": mul(lambda t: [1 + 0.3 * hold(t) + 0.03 * trem(t), 1 - 0.46 * hold(t), 1 + 0.26 * hold(t) - 0.03 * trem(t)]),
             "position": add(lambda t: [0.25 * trem(t), -0.5 * hold(t), 0.9 * hold(t)]), "rotation": add(lambda t: [6 * hold(t), 0, 0])},
    "dome": {"rotation": add(lambda t: [7 * hold(t) + 3 * trem(t), 0, 0])},
    "tail": {"rotation": add(lambda t: [24 * hold(t), 16 * trem(t), 0])},
}
for f, (side, fb) in FEET.items():
    mods[f] = {"position": add(lambda t, side=side, fb=fb: [0.7 * side * hold(t), 0, 0.5 * fb * hold(t)])}
clips["leap_windup"] = fresh(L, mods, loop=False, steps=100)

# Splat: down on its face with nothing under it, it runs flat like dropped jelly, lies there dazed, and gathers itself.
L = 1.1
flat = lambda t: ease(t / 0.07) * (1 - ease((t - 0.7) / 0.35))
wob = jiggle_once(lambda t: -4 * flat(t), L, 3.0, 0.2)
mods = {
    "body": {"scale": mul(lambda t: [1 + 0.42 * flat(t) - 0.05 * wob(t), 1 - 0.6 * flat(t) + 0.1 * wob(t), 1 + 0.42 * flat(t) - 0.05 * wob(t)]),
             "position": add(lambda t: [0, -0.6 * flat(t), 0]), "rotation": add(lambda t: [5 * flat(t), 5 * flat(t) * sn(0.7, t), 0])},
    "dome": {"rotation": add(lambda t: [-26 * bump(0.12, 0.1)(t) - 9 * flat(t) + 6 * wob(t), 14 * flat(t) * sn(0.7, t), 0])},
    "tail": {"rotation": add(lambda t: [8 * flat(t), 0, 0])},
}
for f, (side, fb) in FEET.items():
    mods[f] = {"position": add(lambda t, side=side, fb=fb: [1.5 * side * flat(t), 0, 1.3 * fb * flat(t)]),
               "rotation": add(lambda t, side=side, fb=fb: [-22 * fb * flat(t), 0, 26 * side * flat(t)])}
clips["splat"] = fresh(L, mods, loop=False, steps=66)

# Emerge: just shed, it squeezes up out of where its shell was, narrow and wriggling, pops free to full size with a
# wobble, and lifts its lid to look round.
L = 1.6
up = lambda t: ease(t / 0.8)
pop = lambda t: ease((t - 0.75) / 0.12)
wr = lambda t: (1 - pop(t)) * sn(0.22, t)
wob = jiggle_once(lambda t: 3 * pop(t), L, 3.6, 0.22)
mods = {
    "root": {"position": add(lambda t: [0, -3.5 * (1 - up(t)), 0])},
    "body": {"scale": mul(lambda t: [0.7 + 0.3 * pop(t) - 0.04 * wob(t), 1.25 - 0.25 * pop(t) + 0.08 * wob(t), 0.75 + 0.25 * pop(t) - 0.04 * wob(t)]),
             "rotation": add(lambda t: [0, 10 * wr(t), 6 * wr(t)])},
    "dome": {"rotation": add(lambda t: [8 * (1 - pop(t)) + 6 * wob(t) - 16 * bump(1.3, 0.22)(t), 14 * bump(1.3, 0.22)(t) * sn(0.5, t), 0])},
    "tail": {"rotation": add(lambda t: [0, 25 * wr(t), 0])},
}
for f, (side, fb) in FEET.items():
    mods[f] = {"position": add(lambda t, side=side: [-0.6 * side * (1 - pop(t)), 0, 0])}
clips["emerge"] = fresh(L, mods, loop=False, steps=64)

# Hurt: a squashing flinch away from the blow, lid clamped, and a wobble back up.
L = 0.5
fl = bump(0.06, 0.08)
wob = jiggle_once(lambda t: -2 * fl(t), L, 5.0, 0.25)
clips["hurt"] = fresh(L, {
    "body": {"scale": mul(lambda t: [1 + 0.26 * fl(t) - 0.06 * wob(t), 1 - 0.42 * fl(t) + 0.13 * wob(t), 1 + 0.18 * fl(t)]),
             "position": add(lambda t: [0, -0.5 * fl(t), 0.8 * fl(t)]), "rotation": add(lambda t: [-16 * fl(t), 0, 14 * wob(t)])},
    "dome": {"rotation": add(lambda t: [6 * fl(t) + 7 * wob(t), 0, 0])},
    "tail": {"rotation": add(lambda t: [0, 20 * wob(t), 0])},
}, loop=False, steps=30)

# Death: a shudder, the lid falls open, and the soft body runs flat like spilt jelly, feet splayed, the tail limp.
L = 1.6
sh = lambda t: math.sin(TAU * t / 0.09) * bump(0.18, 0.18)(t)
melt = lambda t: ease((t - 0.3) / 0.9)
wob = jiggle_once(lambda t: -4 * melt(t), L, 2.4, 0.3)
mods = {
    "body": {"scale": mul(lambda t: [1 + 0.5 * melt(t) - 0.06 * wob(t), 1 - 0.68 * melt(t) + 0.1 * wob(t), 1 + 0.4 * melt(t)]),
             "rotation": add(lambda t: [0, 4 * sh(t), 3 * sh(t) + 4 * melt(t)]), "position": add(lambda t: [0, -0.7 * melt(t), 0])},
    "dome": {"rotation": add(lambda t: [-30 * ease((t - 0.25) / 0.3) + 18 * melt(t) + 4 * wob(t), 0, 0])},
    "tail": {"rotation": add(lambda t: [10 * melt(t), 20 * sh(t), 0])},
}
for f, (side, fb) in FEET.items():
    mods[f] = {"position": add(lambda t, side=side, fb=fb: [1.0 * side * melt(t), 0, 0.8 * fb * melt(t)]),
               "rotation": add(lambda t, side=side, fb=fb: [-25 * fb * melt(t), 0, 30 * side * melt(t)])}
clips["death"] = fresh(L, mods, loop="hold", steps=64)

# ------------------------------------------------------------------ moods: shy, quick, always ready to hide
RIG = Rig(M)
START = {b: {ch: list(next(iter(fr.values()))["post"]["vector"]) for ch, fr in chans.items()} for b, chans in clips["idle"]["bones"].items()}
SOFT = {b: np.array([[-(c["origin"][0] + c["size"][0] * i), c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * k, 1]
                     for c in RIG.bones[b]["cubes"] for i in (0, 1) for j in (0, 1) for k in (0, 1)]).T for b in ("body", "tail")}


def mood(length, pose, loop=False, fps=40):
    """Samples pose(t) laid over the idle's first pose; the soft body rests on the floor and never goes into it."""
    n = int(round(length * fps))
    frames = []
    for i in range(n + 1):
        p = merge(START, pose(length * i / n))
        ov = {b: (c.get("rotation", (0, 0, 0)), c.get("position", (0, 0, 0)), c.get("scale", (1, 1, 1))) for b, c in p.items()}
        mats = RIG.matrices({}, 0, ov)
        low = min(float((mats[b] @ pts)[1].min()) for b, pts in SOFT.items()) - ov.get("root", (0, (0, 0, 0)))[1][1]
        if low < 0:
            pos(p, "body", 0, -low, 0)
        frames.append(p)
    if loop is True:
        frames[-1] = frames[0]
    return clip(length, lambda t: frames[min(n, int(round(t / length * n)))], loop=loop, steps=n)


def squash(p, v, wide=.55):
    """Taller by v (or flatter, below 0), keeping about its volume."""
    scl(p, "body", 1 - wide * v, 1 + v, 1 - wide * v)


def face(p, open_=1.0, worry=0.0, up=0.0, wink=None):
    """Its eyes (1: as they are, 0: shut), and brows: raised by up px, tipped into worry by degrees."""
    for side, s in (("left", 1), ("right", -1)):
        o = open_ if wink != side else 0
        o = max(.07, o)
        scl(p, "eye_" + side, 1 + .1 * max(0, o - 1) + .12 * (o < .3), o, 1)
        pos(p, "eye_" + side, 0, -.25 * (1 - min(1, o)), 0)
        rot(p, "brow_" + side, 0, 0, s * worry)
        pos(p, "brow_" + side, 0, up - .42 * (1 - min(1, o)), 0)


def snap(t, at, rise=.06, over=.25):
    """0 -> 1 fast, past it and back."""
    if t < at:
        return 0.0
    u = (t - at) / rise
    return ss(0, 1, u) if u < 1 else 1 + over * math.exp(-(t - at - rise) * 13) * math.sin((t - at - rise) * 28)


def tuck(p, k, inward=.45):
    for f, (side, fb) in FEET.items():
        pos(p, f, -inward * side * k, 0, -inward * fb * k)


# Doze: spread on its belly like something poured there, feet under it, eyes shut, the tail curled round. A long breath
# swells it; once a dream runs through the tail and the lid.
L = 5.0


def doze_pose(t):
    b = sn(L, t)
    late = lambda d: sn(L, t - d) + math.sin(TAU * d / L)
    dream = math.exp(-((t - 3.3) / .16) ** 2) * math.sin(TAU * (t - 3.3) / .15)
    p = {}
    squash(p, -.27 + .05 * b, .5)
    pos(p, "body", .2 * late(.6), -1.0, .1)
    rot(p, "body", 1.5 - .8 * late(.3), 5, 3.5 + 1.2 * late(.6))
    rot(p, "dome", 2 - 3.2 * late(.35) + 3 * dream, -5 + 1.0 * late(.8), 3 + .8 * late(.7))
    rot(p, "tail", 4, 62 + 5 * late(1.0) + 9 * dream, 0)
    face(p, 0, 6 + 5 * dream, 0)
    tuck(p, 1)
    return p


clips["doze"] = mood(L, doze_pose, True, 14)

# Settling: a yawn that opens the whole lid; it treads round on the spot, left, right, left, each time lower; lets itself
# down with a wobble; the eyes go, come back once, and shut.
L = 1.8
first = doze_pose(0)


def pose(t):
    k = lambda b: sst(1.1, 1.75, t) if b == "tail" else sst(.95, 1.6, t) if b == "dome" else sst(.6, 1.45, t)
    p = {}
    for b, chans in first.items():
        if not b.startswith(("eye", "brow", "foot")):
            p = merge(p, merge({b: chans}, weights=[k(b)]))
    yawn, tread = window(t, .04, .28, .4, .62), window(t, .55, .72, 1.1, 1.35)
    squash(p, .16 * yawn + .1 * settle(t, 1.38, 1, 3.2, 5) - .07 * window(t, 0, .06, .08, .16))
    rot(p, "body", -15 * yawn, 17 * tread * math.sin(TAU * (t - .55) / .5), 4 * tread * math.sin(TAU * (t - .6) / .5))
    rot(p, "dome", -40 * yawn + 6 * settle(t, .55, 1, 4, 7) + 7 * settle(t, 1.42, 1, 3, 5), 6 * tread * math.sin(TAU * (t - .65) / .5), 0)
    rot(p, "tail", 14 * yawn, 30 * tread * math.sin(TAU * (t - .7) / .5), 0)
    shut = max(.92 * yawn, ss(.95, 1.25, t) * (1 - .75 * window(t, 1.3, 1.36, 1.42, 1.52)))
    face(p, 1 - shut, 6 * ss(1.2, 1.6, t) + 8 * yawn, .2 * yawn)
    tuck(p, ss(.7, 1.5, t))
    for i, f in enumerate(("foot_front_left", "foot_back_right", "foot_front_right", "foot_back_left")):
        for a in (.58, 1.0):
            a += .06 * i
            pos(p, f, 0, .9 * math.sin(math.pi * clamp01((t - a) / .17)), 0)
    return p


clips["doze_in"] = clipends.pin(mood(L, pose, "hold"), clips["idle"], clips["doze"], .08)

# Waking: the eyes fly open and it is off the ground before it knows why; it lands low, listens, then stretches up thin
# and shakes itself out.
L = 1.3


def pose(t):
    w = 1 - ss(.03, .16, t)
    p = {}
    for b, chans in first.items():
        if not b.startswith(("eye", "brow")):
            p = merge(p, merge({b: chans}, weights=[1 - sst(.05, .4, t) if b == "tail" else w]))
    air = math.sin(math.pi * clamp01((t - .08) / .24))
    land, long_ = math.exp(-((t - .37) / .055) ** 2), window(t, .58, .76, .82, .98)
    shake = window(t, .9, .96, 1.06, 1.24)
    squash(p, .22 * air - .26 * land + .26 * long_ + .08 * settle(t, .42, 1, 4, 7), .5)
    pos(p, "root", 0, 2.8 * air, 0)
    rot(p, "body", -10 * air + 5 * land - 8 * long_, 18 * shake * math.sin(TAU * (t - .9) / .13), 6 * shake * math.sin(TAU * (t - .92) / .13))
    rot(p, "dome", -15 * air + 6 * land - 14 * long_ - 5 * shake, 12 * shake * math.sin(TAU * (t - .94) / .13) + 14 * window(t, .4, .45, .5, .56), 0)
    rot(p, "tail", -28 * air + 18 * land + 20 * long_, 28 * shake * math.sin(TAU * (t - .96) / .13), 0)
    o = snap(t, .01, .05, .1)
    face(p, o + .35 * window(t, .02, .08, .42, .56) - .8 * long_ - .7 * shake, 6 * (1 - o) + 14 * window(t, .04, .1, .45, .6), .4 * window(t, .02, .08, .4, .55))
    for f, (side, fb) in FEET.items():
        rot(p, f, 24 * air * fb, 0, 0)
        pos(p, f, .35 * side * land, 0, .3 * fb * land)
    return p


clips["wake"] = clipends.pin(mood(L, pose, fps=60), clips["doze"], clips["idle"], .05)

# Perk: it goes up thin and tall like a cork, all eyes, one front foot off the ground; nothing moves; then it thinks better of it and ducks.
L = .6


def pose(t):
    up = snap(t, 0) * (1 - sst(.36, .48, t))
    late = snap(t, .03, .07, .35) * (1 - sst(.38, .54, t))
    duck = window(t, .4, .48, .5, .6)
    p = {}
    squash(p, .3 * up - .17 * duck, .45)
    rot(p, "body", -7 * up + 3 * duck, -16 * up, 0)
    rot(p, "dome", -6 * late, -13 * late, -5 * late)
    rot(p, "tail", 30 * late, 0, 0)
    face(p, 1 + .4 * up - .5 * duck, 12 * up, .55 * up)
    pos(p, "foot_front_left", 0, 1.1 * late, -.3 * late)
    rot(p, "foot_front_left", -28 * late, 0, 0)
    return p


clips["perk"] = clipends.pin(mood(L, pose, fps=60), clips["idle"], clips["idle"], .05)

# Look up: it sinks onto its back end, face to the sky, mouth a little open, and turns after something going over from
# its right to its left; flinches small once, when it passes; and lets the lid down.
L = 2.5


def pose(t):
    w, f = window(t, .05, .45, 1.95, 2.4), window(t, .12, .5, 2.0, 2.42)
    x = -1 + 2 * sst(.55, 1.8, t) + .1 * math.sin(TAU * t / .45) * window(t, .7, .9, 1.5, 1.7)
    trail = -1 + 2 * sst(.7, 1.95, t)
    flinch = window(t, 1.1, 1.15, 1.2, 1.4)
    p = {}
    squash(p, -.1 * w - .1 * flinch + .05 * settle(t, 2.3, 1, 3, 6))
    pos(p, "body", 0, -.5 * w, .7 * w)
    rot(p, "body", -27 * w + 5 * flinch, -21 * x * w, 5 * trail * w)
    rot(p, "dome", -13 * f + 9 * flinch, -13 * x * f, 7 * x * f)
    rot(p, "tail", 22 * w, 26 * trail * w, 0)
    face(p, 1 + .28 * f - .75 * flinch, 11 * f, .45 * f)
    for foot, (side, fb) in FEET.items():
        if fb < 0:
            lift = window(t, .15 + .06 * (side > 0), .45, 1.95, 2.3 + .06 * (side > 0))
            pos(p, foot, 0, 1.0 * lift + .3 * lift * math.sin(TAU * t / .8 + side), -.2 * lift)
            rot(p, foot, -34 * lift, 0, 0)
    return p


clips["look_up"] = clipends.pin(mood(L, pose), clips["idle"], clips["idle"], .1)

# Cower: it makes itself nothing. Flat, drawn back over its feet, the lid clamped down and the eyes screwed shut, shaking
# all through; each breath is a gulp, and once, for a moment, one eye opens to see if it is over. It isn't.
L = 2.0


def pose(t):
    tr = lambda ph=0.0: math.sin(TAU * 10 * t + ph) * (.8 + .2 * sn(L, t))
    gulp = .5 + .5 * sn(L / 2, t, -math.pi / 2)
    peep = window(t, 1.12, 1.2, 1.42, 1.48)
    p = {}
    squash(p, -.42 + .06 * gulp + .06 * peep + .012 * tr(1), .5)
    pos(p, "body", .42 * tr(), -1.0, 1.2 - .3 * peep)
    rot(p, "body", 3.5 - 1.5 * gulp, 1.4 * tr(.8), 1.6 * tr(1.4))
    rot(p, "dome", 5 - 3 * gulp - 7 * peep + .8 * tr(2), 2.0 * tr(-.9) - 5 * peep, 1.5 * tr(.4))
    rot(p, "tail", -12, 72 + 7 * tr(-1.5), 0)
    face(p, 0, 17 + 3 * gulp, -.1)
    scl(p, "eye_left", 1, 1 + 4.6 * peep, 1)
    pos(p, "eye_left", 0, .2 * peep, 0)
    pos(p, "brow_left", 0, .35 * peep, 0)
    for f, (side, fb) in FEET.items():
        pos(p, f, -.7 * side + .1 * tr(side), 0, (-.9 if fb > 0 else 1.0))
    return p


clips["cower"] = mood(L, pose, True, 60)

# Greet: it leans out to the other, shows its open lid twice, quick, the way they once knocked shell on shell, its tail
# going; then is overcome, and shuts its eyes and sinks.
L = 1.2


def pose(t):
    lean = window(t, .06, .24, .62, .8)
    a, b = bump(.32, .1)(t), bump(.54, .1)(t)
    shy = window(t, .68, .82, .92, 1.16)
    p = {}
    squash(p, .15 * lean - .1 * (a + b) - .2 * shy - .1 * window(t, 0, .05, .07, .14))
    pos(p, "body", 0, .3 * lean, -1.5 * lean + .7 * shy)
    rot(p, "body", 7 * lean - 13 * (a + b) - 2 * shy, 0, 5 * shy)
    rot(p, "dome", -34 * a - 42 * b + 5 * settle(t, .62, 1, 4, 7), -8 * shy, 0)
    wag = window(t, .16, .28, .7, .95)
    rot(p, "tail", 20 * wag, 38 * wag * math.sin(TAU * t / .2), 0)
    face(p, 1 + .2 * lean - 1.2 * shy, 7 * shy, .35 * lean)
    pos(p, "foot_front_left", 0, .9 * a, -.6 * lean)
    pos(p, "foot_front_right", 0, .9 * b, -.6 * lean)
    return p


clips["greet"] = clipends.pin(mood(L, pose, fps=50), clips["idle"], clips["idle"], .05)

# Play: down in front, back end going; it springs, turns right round in the air with its lid blown open, comes down in a
# splat, bounces once on the wobble, and shakes itself with its eyes shut.
L = 2.0
JUMP, LAND, HOP, DOWN = .56, .98, 1.1, 1.32


def pose(t):
    bow = window(t, .02, .2, .42, .54)
    wag = window(t, .1, .2, .42, .52) * math.sin(TAU * t / .17)
    air = math.sin(math.pi * clamp01((t - JUMP) / (LAND - JUMP)))
    hop = math.sin(math.pi * clamp01((t - HOP) / (DOWN - HOP)))
    crouch, splat, soft = bump(JUMP - .02, .09)(t), math.exp(-((t - LAND - .04) / .05) ** 2), math.exp(-((t - DOWN - .03) / .045) ** 2)
    shake = window(t, 1.5, 1.57, 1.68, 1.9)
    p = {}
    squash(p, -.08 * bow - .25 * crouch + .24 * air - .36 * splat + .14 * hop - .2 * soft + .08 * settle(t, DOWN + .06, 1, 3.4, 5), .6)
    pos(p, "root", 0, 6.5 * air + 2.0 * hop, 0)
    rot(p, "root", 0, -360 * sst(JUMP, LAND + .02, t), 0)
    pos(p, "body", 0, .5 * bow, .4 * bow)
    rot(p, "body", 13 * bow - 9 * air + 5 * splat, 12 * wag + 14 * shake * math.sin(TAU * t / .12), 5 * wag + 11 * hop + 5 * shake * math.sin(TAU * (t - .03) / .12))
    rot(p, "dome", -9 * bow - 30 * window(t, JUMP + .05, .76, .84, LAND) + 9 * splat - 17 * hop + 6 * settle(t, DOWN + .05, 1, 3.4, 5), 9 * shake * math.sin(TAU * (t - .04) / .12), 0)
    rot(p, "tail", 26 * bow - 24 * air + 20 * splat, 36 * window(t, .12, .23, .45, .56) * math.sin(TAU * (t - .05) / .17) + 30 * shake * math.sin(TAU * (t - .05) / .12), 0)
    face(p, 1 + .25 * bow + .2 * air - .7 * splat - .9 * shake, 0, .4 * bow + .5 * air)
    for f, (side, fb) in FEET.items():
        pos(p, f, .55 * side * splat - .3 * side * air, .5 * air, .55 * fb * splat - .4 * bow * (fb < 0))
        rot(p, f, 26 * fb * air + 15 * fb * hop, 0, 0)
    return p


clips["play"] = clipends.pin(mood(L, pose, fps=50), clips["idle"], clips["idle"], .05)
# Taking a shell again (1.5 s, held at its end): it stretches up into it with the lid thrown back, feels it settle, sinks
# down under the weight and wriggles itself in, tail and feet drawn after it; one look out, and the eyes shut.
L = 1.5


def pose(t):
    up = window(t, .04, .24, .4, .56)
    under = sst(.42, .66, t)
    jolt = bump(.62, .05)(t)
    wrig = window(t, .72, .82, 1.0, 1.14) * math.sin(TAU * (t - .72) / .14)
    peek = window(t, 1.1, 1.18, 1.26, 1.36)
    p = {}
    squash(p, .3 * up - .3 * under - .16 * jolt + .07 * peek - .1 * window(t, 0, .03, .06, .14), .3)
    pos(p, "body", 0, -.9 * under, 0)
    rot(p, "body", -7 * up + 3 * under, 9 * wrig, 6 * wrig)
    rot(p, "dome", -46 * up + 4 * under - 9 * peek, -5 * wrig, 0)
    rot(p, "tail", -22 * up + 6 * under, 74 * under + 14 * wrig, 0)
    face(p, 1 + .3 * up - .95 * under + .9 * peek, 5 * under - 5 * peek, .5 * up)
    tuck(p, 1.35 * sst(.5, 1.0, t), .6)
    for f, (side, fb) in FEET.items():
        pos(p, f, 0, .4 * max(0.0, wrig * side * fb), 0)
    return p


clips["don_shell"] = mood(L, pose, loop="hold", fps=50)
clipends.report(clips)

write(M, hand_over(clips))

print("walk: %.2f blocks/s at speed 1" % speed_bps(WALK_L, WALK_DUTY, WALK_STRIDE))
print("run: %.2f blocks/s at speed 1" % speed_bps(RUN_L, RUN_DUTY, RUN_STRIDE))
