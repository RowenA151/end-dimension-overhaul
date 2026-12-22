#!/usr/bin/env python3
"""Shellless Shulker, animation pass: a shulker's soft body with no shell, on four stubby feet; slow, wet, wobbly.

Run: python3 scripts/models/shellless_shulker_anims.py
Every clip below replaces the one of the same name.

The body is jelly: a damped spring (gaitlib.jiggle) chases every move the body makes, and its lag squashes and
stretches the body and flops the dome (its lid, hinged at the back) so the dome always arrives a little late. The feet
are separate little cubes on the root, so they can be planted exactly: in stance a foot slides back at the body's speed
(it stays put in the world), in swing it lifts and reaches forward. It walks in a trot (diagonal pairs) and runs
in a bound (front pair, then back pair) with the body stretching on the reach and bunching on the gather.
Directions in the JSON: +X pitches a bone nose-down (the dome lid opens on -X), the front is -z, left feet are geo +x
(a position keyframe's +x moves a bone toward geo +x: GeckoLib negates both).
"""
import math

from animlib import TAU, add, bump, env, fresh, hand_over, mul, sn, write
from gaitlib import jiggle, jiggle_once, speed_bps, step_shape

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

write(M, hand_over(clips))

print("walk: %.2f blocks/s at speed 1" % speed_bps(WALK_L, WALK_DUTY, WALK_STRIDE))
print("run: %.2f blocks/s at speed 1" % speed_bps(RUN_L, RUN_DUTY, RUN_STRIDE))
