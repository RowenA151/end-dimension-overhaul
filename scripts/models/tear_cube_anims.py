#!/usr/bin/env python3
"""Tear Cube, animation pass: a slime of void tears, a dark core and a few motes hanging in it, dripping.

Run after tear_cube.py (which rewrites the model and its first clips): python3 scripts/models/tear_cube_anims.py
Every clip below replaces the one of the same name.

The renderer already squashes and stretches the whole cube the way a slime's squish does (tall at take-off, flat on
landing). These clips add what a slime lacks: the anticipation (it sinks and gathers itself just before each hop,
triggered a few ticks ahead by TearCube), the jelly settling after it lands (a damped spring, gaitlib.jiggle_once,
rings through the shell), and the inside lagging behind the outside: the core and motes hang low while it rises,
float up as it falls, and slosh after every stop.
Directions in the JSON: +X pitches a bone forward; the front is -z; a position keyframe's +x is toward geo +x.
"""
import math

from animlib import TAU, add, bump, env, fresh, hand_over, mul, sn, write
from gaitlib import jiggle, jiggle_once

M = "tear_cube"
DRIPS = {"drip_1": 0.0, "drip_2": 1.7, "drip_3": 3.4}
MOTES = {"mote_1": 1, "mote_2": -1, "mote_3": 2}
clips = {}


def ease(x):
    x = max(0.0, min(1.0, x))
    return x * x * (3 - 2 * x)


def drip(L, start, grow=1.4):
    """A drip slowly swelling under the cube, then letting go (a fast snap back) and forming again."""
    def f(t):
        u = ((t - start) % L) / grow if grow < L else (t % L) / L
        if u < 1:
            return [1, 0.4 + 1.5 * ease(u) ** 1.5, 1]
        v = ((t - start) % L - grow) / 0.12
        return [1, 0.05 + 0.35 * ease(v), 1] if v < 1 else [1, 0.4, 1]
    return f


def insides(L, lag=lambda t: 0.0, tumble=4.0):
    """The core tumbling a little and the motes bobbing; lag(t) (px) shifts the whole inside up or down. The steady
    turn of the core and the motes' orbits are the life layer's (TearCubeLife spins them on the creature's own clock),
    so no clip has to unwind a turn when it loops or hands over."""
    mods = {"core": {"rotation": add(lambda t: [tumble * sn(L, t), 0, tumble * sn(L, t, 1.3)])},
            "inner": {"position": add(lambda t: [0, lag(t), 0])}}
    for m, k in MOTES.items():
        mods[m] = {"position": add(lambda t, k=k: [0, 0.3 * sn(L / abs(k), t, k), 0])}
    return mods


# ------------------------------------------------------------------ idles
# Idle: it sits and heaves, spreading as it sinks and drawing up tall, leaning over to one side and the other, the
# inside sloshing a beat behind, the core turning, the drips swelling and letting go in turn. Sized to be seen from
# six blocks off.
L = 6.0
mods = insides(L, lag=lambda t: 0.8 * sn(L / 3, t, -0.9))
mods["inner"] = {"position": add(lambda t: [-0.7 * sn(L, t, -0.7), 0.8 * sn(L / 3, t, -0.9), 0.4 * sn(L, t, 0.6)])}
mods["shell"] = {"scale": mul(lambda t: [1 - 0.06 * sn(L / 3, t), 1 + 0.10 * sn(L / 3, t), 1 - 0.06 * sn(L / 3, t)]),
                 "rotation": add(lambda t: [2.0 * sn(L, t, 1.2), 0, 3.5 * sn(L, t)])}
for d, s0 in DRIPS.items():
    mods[d] = {"scale": mul(drip(L, s0))}
clips["idle"] = fresh(L, mods, steps=120)

# Wobble: the shell sloshes one way and the other (a spring chasing a slow push), and the inside lags a beat behind.
L = 6.0
e = env(L, 0.2, 0.3)
push = lambda t: e(t) * sn(1.5, t)
lag = jiggle(push, L, 1.1, 0.3)
mods = insides(L)
mods["shell"] = {"scale": mul(lambda t: [1 + 0.15 * push(t), 1 - 0.10 * abs(push(t)), 1 - 0.15 * push(t)]),
                 "rotation": add(lambda t: [0, 0, 7 * push(t)])}
mods["inner"] = {"position": add(lambda t: [-1.2 * (push(t) + lag(t)), 0, 0.6 * lag(t)])}
for d, s0 in DRIPS.items():
    mods[d] = {"scale": mul(drip(L, s0 + 0.6))}
clips["idle_wobble"] = fresh(L, mods, steps=120)

# Swirl: the motes race round the core and the core flares and spins up, then all of it slows again.
L = 6.0
e = env(L, 0.3, 0.35)
spin = lambda t: 720 * (t / L - math.sin(TAU * t / L) / TAU)  # 0 -> 720 deg, fastest mid-clip, still at both ends
mods = insides(L)
mods["core"] = {"rotation": add(lambda t: [6 * e(t) * sn(0.5, t), 0.5 * spin(t), 6 * e(t) * sn(0.5, t, 1)]),
                "scale": mul(lambda t: [1 + 0.25 * e(t) + 0.04 * e(t) * sn(0.25, t)] * 3)}
for m, k in MOTES.items():
    mods[m] = {"rotation": add(lambda t, k=k: [0, k * spin(t), 0]),
               "position": add(lambda t, k=k: [0, 0.9 * e(t) * sn(1.0, t, k), 0])}
mods["shell"] = {"scale": mul(lambda t: [1 + 0.07 * e(t) * sn(0.5, t), 1 - 0.09 * e(t) * sn(0.5, t), 1 + 0.07 * e(t) * sn(0.5, t)])}
for d, s0 in DRIPS.items():
    mods[d] = {"scale": mul(drip(L, s0 + 1.1))}
clips["idle_swirl"] = fresh(L, mods, steps=150)

# Settle: it slumps into a puddle, the inside sinking, then gathers itself back up with a wobble and an overshoot.
L = 6.0
slump = lambda t: ease((t - 0.8) / 1.0) * (1 - ease((t - 4.0) / 0.5))
lag = jiggle(slump, L, 1.6, 0.25)
mods = insides(L, lag=lambda t: -1.4 * slump(t) - 0.6 * lag(t))
mods["shell"] = {"scale": mul(lambda t: [1 + 0.26 * slump(t) - 0.10 * lag(t), 1 - 0.40 * slump(t) + 0.16 * lag(t), 1 + 0.26 * slump(t) - 0.10 * lag(t)])}
for d, s0 in DRIPS.items():
    mods[d] = {"scale": mul(lambda t, f=drip(L, s0 + 0.3): [1 + 0.5 * slump(t), f(t)[1] * (1 - 0.5 * slump(t)), 1 + 0.5 * slump(t)])}
clips["idle_settle"] = fresh(L, mods, steps=120)

# ------------------------------------------------------------------ hopping
# Crouch (the anticipation, an action a few ticks before the jump): it sinks and spreads, the inside pressed down,
# the drips drawn up; it holds there, quivering, until the hop (TearCube stops it as it leaves the ground).
L = 0.35
c = lambda t: ease(t / 0.2)
q = lambda t: c(t) * math.sin(TAU * t / 0.07)
mods = insides(L, lag=lambda t: -0.9 * c(t))
mods["shell"] = {"scale": mul(lambda t: [1 + 0.2 * c(t) + 0.02 * q(t), 1 - 0.32 * c(t), 1 + 0.2 * c(t) + 0.02 * q(t)])}
for d in DRIPS:
    mods[d] = {"scale": mul(lambda t: [1, 0.4 * (1 - 0.7 * c(t)), 1])}
clips["crouch"] = fresh(L, mods, loop="hold", steps=21)

# Hop (in the air, rising): the inside hangs low (it hasn't caught up), the drips trail long under it.
L = 0.6
mods = insides(L, lag=lambda t: -0.8 + 0.08 * sn(L, t))
mods["shell"] = {"scale": mul(lambda t: [0.91 + 0.035 * sn(L / 2, t), 1.12 - 0.05 * sn(L / 2, t), 0.91 + 0.035 * sn(L / 2, t, 1)])}
for d in DRIPS:
    mods[d] = {"scale": mul(lambda t: [0.85, 1.8 + 0.1 * sn(L, t), 0.85])}
clips["hop"] = fresh(L, mods, steps=24)

# Fall (in the air, coming down): the inside floats up, the drips pull in, the shell widens a little to meet the ground.
L = 0.6
mods = insides(L, lag=lambda t: 0.7 + 0.08 * sn(L, t))
mods["shell"] = {"scale": mul(lambda t: [1.08 + 0.03 * sn(L / 2, t), 0.90 - 0.04 * sn(L / 2, t), 1.08 + 0.03 * sn(L / 2, t, 1)])}
for d in DRIPS:
    mods[d] = {"scale": mul(lambda t: [1.1, 0.35, 1.1])}
clips["fall"] = fresh(L, mods, steps=24)

# Land (an action as it touches down): the renderer flattens it; this rings the jelly after (a spring chasing the
# impact), the inside thudding down and bouncing, the drips splashing out, the motes thrown round.
L = 0.8
hit = lambda t: bump(0.04, 0.06)(t)
lag = jiggle_once(lambda t: -hit(t), L, 4.0, 0.2)
mods = insides(L, lag=lambda t: -1.0 * hit(t) + 1.4 * lag(t))
mods["shell"] = {"scale": mul(lambda t: [1 + 0.22 * hit(t) - 0.13 * lag(t), 1 - 0.3 * hit(t) + 0.24 * lag(t), 1 + 0.22 * hit(t) - 0.13 * lag(t)])}
for m, k in MOTES.items():
    mods[m] = {"rotation": add(lambda t, k=k: [0, 50 * k * ease(t / 0.3) * (1 - ease((t - 0.35) / 0.4)), 0]), "position": add(lambda t, k=k: [0, -0.6 * hit(t) + 0.8 * lag(t) * k / abs(k), 0])}
for d in DRIPS:
    mods[d] = {"scale": mul(lambda t: [1 + 0.8 * hit(t) + 0.3 * abs(lag(t)), 0.4 * (1 - 0.6 * hit(t)), 1 + 0.8 * hit(t) + 0.3 * abs(lag(t))])}
clips["land"] = fresh(L, mods, loop=False, steps=48)

# ------------------------------------------------------------------ actions
# Hurt: knocked sideways, the shell skews and rings back, the core jolted off centre and spun a little.
L = 0.5
k = lambda t: bump(0.05, 0.07)(t)
lag = jiggle_once(lambda t: k(t), L, 4.5, 0.22)
mods = {"shell": {"scale": mul(lambda t: [1 + 0.22 * k(t) - 0.12 * lag(t), 1 - 0.26 * k(t) + 0.16 * lag(t), 1 - 0.08 * k(t)]),
                  "rotation": add(lambda t: [-5 * k(t), 0, 13 * k(t) - 8 * lag(t)])},
        "inner": {"position": add(lambda t: [1.0 * k(t) + 1.2 * lag(t), 0.3 * k(t), 0])},
        "core": {"rotation": add(lambda t: [10 * k(t), 40 * ease(t / 0.25), -8 * lag(t)]), "scale": mul(lambda t: [1 + 0.2 * k(t)] * 3)}}
clips["hurt"] = fresh(L, mods, loop=False, steps=30)

# Gulp (it drank a block of liquid, or took another cube in; the renderer grows it meanwhile): it dips and spreads
# round the mouthful, swells up tall with the inside thrown high and the motes flung round, then rings out like a landing.
L = 1.0
dip = lambda t: bump(0.12, 0.12)(t)
swell = lambda t: bump(0.36, 0.2)(t)
lag = jiggle_once(lambda t: swell(t), L, 3.2, 0.2)
mods = insides(L, lag=lambda t: -1.2 * dip(t) + 1.6 * swell(t) - 1.0 * lag(t))
mods["shell"] = {"scale": mul(lambda t: [1 + 0.24 * dip(t) - 0.06 * swell(t) + 0.14 * lag(t), 1 - 0.3 * dip(t) + 0.3 * swell(t) - 0.2 * lag(t), 1 + 0.24 * dip(t) - 0.06 * swell(t) + 0.14 * lag(t)])}
mods["core"] = {"scale": mul(lambda t: [1 + 0.45 * swell(t)] * 3), "rotation": add(lambda t: [10 * lag(t), 90 * ease(t / 0.4) * (1 - ease((t - 0.45) / 0.5)), 0])}
for m, k in MOTES.items():
    mods[m] = {"rotation": add(lambda t, k=k: [0, 80 * k * ease(t / 0.4) * (1 - ease((t - 0.45) / 0.5)), 0]), "position": add(lambda t: [0, 1.2 * swell(t), 0])}
for d in DRIPS:
    mods[d] = {"scale": mul(lambda t: [1 + 0.4 * dip(t), 0.4 + 0.9 * swell(t), 1 + 0.4 * dip(t)])}
clips["gulp"] = fresh(L, mods, loop=False, steps=50)

# Death: the core flares and shudders, the shell bulges, and then it all gives way into a spreading puddle, the drips
# running out flat around it (it splits as it goes, so this is quick).
L = 0.85
fl = lambda t: bump(0.18, 0.16)(t)
pud = lambda t: ease((t - 0.25) / 0.45)
sh = lambda t: math.sin(TAU * t / 0.06) * bump(0.2, 0.18)(t)
mods = {"shell": {"scale": mul(lambda t: [1 + 0.12 * fl(t) + 0.55 * pud(t), 1 + 0.08 * fl(t) - 0.75 * pud(t), 1 + 0.12 * fl(t) + 0.55 * pud(t)]),
                  "rotation": add(lambda t: [0, 0, 2 * sh(t)])},
        "inner": {"position": add(lambda t: [0.3 * sh(t), -3.0 * pud(t), 0]), "scale": mul(lambda t: [1 - 0.5 * pud(t)] * 3)},
        "core": {"scale": mul(lambda t: [1 + 0.4 * fl(t)] * 3), "rotation": add(lambda t: [8 * sh(t), 120 * ease(t / 0.6), 0])}}
for d in DRIPS:
    mods[d] = {"scale": mul(lambda t: [1 + 1.6 * pud(t), 0.4 * (1 - 0.8 * pud(t)), 1 + 1.6 * pud(t)])}
clips["death"] = fresh(L, mods, loop="hold", steps=34)

# Slam wind-up (a big one's body slam; held until it springs): it gathers itself up tall for a breath, then sinks into a
# deep, wide crouch, far lower than before a hop, the core drawn down and pulsing faster and faster, the whole quivering.
L = 2.2
up = lambda t: bump(0.14, 0.14)(t)
c = lambda t: ease((t - 0.16) / 0.3)
q = lambda t: c(t) * math.sin(TAU * t / 0.08)
mods = insides(L, lag=lambda t: 0.9 * up(t) - 1.8 * c(t))
mods["shell"] = {"scale": mul(lambda t: [1 - 0.12 * up(t) + 0.34 * c(t) + 0.02 * q(t), 1 + 0.26 * up(t) - 0.5 * c(t), 1 - 0.12 * up(t) + 0.34 * c(t) - 0.02 * q(t)])}
mods["core"] = {"scale": mul(lambda t: [1 + 0.25 * c(t) + 0.15 * c(t) * math.sin(TAU * (2 * t + 2.5 * t * t))] * 3), "rotation": add(lambda t: [0, 60 * c(t), 5 * q(t)])}
for m, k in MOTES.items():
    mods[m] = {"rotation": add(lambda t, k=k: [0, 120 * k * c(t), 0]), "position": add(lambda t: [0, 0.6 * up(t) - 0.8 * c(t), 0])}
for d in DRIPS:
    mods[d] = {"scale": mul(lambda t: [1 + 0.5 * c(t), 0.4 * (1 - 0.8 * c(t)), 1 + 0.5 * c(t)])}
clips["slam_windup"] = fresh(L, mods, loop="hold", steps=110)

# Slam (as it comes down from one): it bursts flat into a pancake, lies there spread and heaving, then pulls itself
# together with a wobble that overshoots. About as long as tearCubeSlam.splatTicks.
L = 1.3
flat = lambda t: ease(t / 0.06) * (1 - ease((t - 0.7) / 0.35))
lag = jiggle_once(lambda t: flat(t), L, 3.0, 0.22)
br = lambda t: flat(t) * math.sin(TAU * t / 0.4)
mods = insides(L, lag=lambda t: -2.2 * flat(t) + 1.0 * lag(t))
mods["shell"] = {"scale": mul(lambda t: [1 + 0.5 * flat(t) - 0.1 * lag(t) + 0.02 * br(t), 1 - 0.62 * flat(t) + 0.2 * lag(t) + 0.04 * br(t), 1 + 0.5 * flat(t) - 0.1 * lag(t) + 0.02 * br(t)])}
mods["core"] = {"scale": mul(lambda t: [1 - 0.2 * flat(t)] * 3), "rotation": add(lambda t: [8 * lag(t), 0, 10 * flat(t) * math.sin(TAU * t / 0.5)])}
for m, k in MOTES.items():
    mods[m] = {"rotation": add(lambda t, k=k: [0, 70 * k * flat(t), 0]), "position": add(lambda t: [0, -0.8 * flat(t), 0])}
for d in DRIPS:
    mods[d] = {"scale": mul(lambda t: [1 + 1.4 * flat(t), 0.4 * (1 - 0.7 * flat(t)), 1 + 1.4 * flat(t)])}
clips["slam"] = fresh(L, mods, loop=False, steps=78)

write(M, hand_over(clips))
