#!/usr/bin/env python3
"""Lith, animation pass: a living slab of end stone that ferries riders between two islands; huge, slow, heavy.

Run after lith.py (which rewrites the model and its first clips): python3 scripts/models/lith_anims.py
Every clip below replaces the one of the same name.

Riders stand on it and Shellless Shulkers sit in its pits, and both are placed by the server, not the model, so the
slab itself only ever moves a little (a degree or two, a pixel or two). The weight is in the timing: everything loose
lags it on slow springs (gaitlib.jiggle): the broken chunks at its rim bob and grind a beat behind the slab, the
chorus on a grove sways back against each list, the kelp of a kelp Lith trails like weed in a current. Docking is an
impact (it noses in, the slab thuds, the chunks clatter and settle); leaving is a heave (it sinks first, then lifts
off). Brought down it limps, listing and lurching; at its end it crumbles, chunks falling away one by one.
Directions in the JSON: +X pitches the front (-z) down; +Z rolls it; a position keyframe's +x is toward geo +x.
"""
import math

import animlib
from animlib import TAU, add, bump, env, fresh, mul, sn, write
from gaitlib import jiggle, jiggle_once

M = "lith"
CHUNKS = {1: (-31, 26, -31), 2: (30, 25, 26), 3: (-34, 15, 22), 4: (33, 16, -18), 5: (-6, 25, 34), 6: (12, 6, -26)}
TENDRILS = {1: 6, 2: 7, 3: 5, 4: 6, 5: 4}
clips = {}


def ease(x):
    x = max(0.0, min(1.0, x))
    return x * x * (3 - 2 * x)


def tendrils(L, amp=1.0, lag=lambda t: 0.0, hang=5.0, period=None, wave_phase=0.0):
    """Kelp strands: hanging a little forward, a wave travelling down each one, and lag(t) (deg) swinging them all."""
    period = period or L / 2
    mods = {}
    for s, n in TENDRILS.items():
        for j in range(1, n + 1):
            mods[f"tendril_{s}_{j}"] = {"rotation": add(lambda t, s=s, j=j: [
                hang + amp * (5 + 1.5 * j) * sn(period, t, -0.7 * j - 1.1 * s + wave_phase) + lag(t) * (0.6 + 0.15 * j), 0,
                amp * (2.5 + j) * sn(period, t, -0.6 * j - 1.7 * s + 1.0 + wave_phase)])}
    return mods


def chunks(L, lag, rattle=lambda t: 0.0, wander=1.1, slide=lambda t, x: (0.0, 0.0)):
    """The loose rim chunks: each a beat behind the slab (lag(t), px), drifting a little on its own, rattling;
    slide(t, x) -> (dx, dy) shifts the chunk at rim position x (a list carries the chunks downhill)."""
    mods = {}
    for k, (x, y, z) in CHUNKS.items():
        mods[f"chunk_{k}"] = {
            "position": add(lambda t, k=k, x=x: [wander * sn(L, t, k) + slide(t, x)[0],
                                                 -lag(t) * (0.8 + 0.08 * k) + wander * sn(L / 2, t, 1.7 * k) + 0.4 * rattle(t) * math.sin(9 * t + k) + slide(t, x)[1], 0]),
            "rotation": add(lambda t, k=k: [3.0 * sn(L, t, 2 * k) + 3 * rattle(t) * math.sin(11 * t + k), 0, 3.0 * sn(L, t, 2 * k + 1) - 2 * rattle(t) * math.sin(13 * t + 2 * k)])}
    return mods


def chorus(L, roll, amp=6.0):
    """Chorus on a grove: swaying back against the slab's list (roll(t), deg), a beat late, and nodding on its own."""
    lag = jiggle(roll, L, 0.5, 0.4)
    return {f"chorus_{i}": {"rotation": add(lambda t, i=i: [amp * sn(L / 2, t, 1.1 * i), 0, -1.2 * roll(t) - 1.5 * lag(t) + 0.8 * amp * sn(L / 2, t, 1.1 * i + 1.4)])}
            for i in (1, 2, 3)}


def blend(var, base, e):
    """A drift variation that starts and ends exactly on the drift (Anims.Idles plays one once and hands back to the
    main idle): every keyframe is drift + e(t) * (variation - drift). Both clips are sampled at the same times."""
    L = var["animation_length"]
    out = {k: v for k, v in var.items() if k != "bones"}
    bones = {}
    names = sorted(set(var["bones"]) | set(base["bones"]))
    for b in names:
        for ch in sorted(set(var["bones"].get(b, {})) | set(base["bones"].get(b, {}))):
            rest = [1, 1, 1] if ch == "scale" else [0, 0, 0]
            fv = var["bones"].get(b, {}).get(ch, {"0.0": {"post": {"vector": rest}}})
            fb = base["bones"].get(b, {}).get(ch, {"0.0": {"post": {"vector": rest}}})
            times = sorted(set(fv) | set(fb), key=float)
            at = lambda f, k: (f.get(k) or f["0.0"])["post"]["vector"]
            frames = {}
            for k in times:
                w = e(float(k))
                frames[k] = {"post": {"vector": [round(d + w * (x - d), 3) for x, d in zip(at(fv, k), at(fb, k))]}, "lerp_mode": "catmullrom"}
            bones.setdefault(b, {})[ch] = frames
    out["bones"] = bones
    return out


def merge(*ms):
    out = {}
    for m in ms:
        for b, ch in m.items():
            out.setdefault(b, {}).update(ch)
    return out


# ------------------------------------------------------------------ drifting
# Drift: it rides the air like a moored barge, a slow pitch and a slower roll; the rim chunks bob a beat behind.
L = 10.0
bob = lambda t: 0.6 * sn(L / 2, t)
roll = lambda t: 1.0 * sn(L, t, 1.2)
lag = jiggle(bob, L, 0.45, 0.35)
clips["drift"] = fresh(L, merge(
    {"root": {"rotation": add(lambda t: [1.2 * sn(L, t), 0, roll(t)]), "position": add(lambda t: [0, bob(t), 0])}},
    chunks(L, lag), chorus(L, roll), tendrils(L, lag=lambda t: -4 * lag(t))), steps=200)

# Roll: a long, slow list to one side and back, as if a current turned it; the chunks shift downhill a little, late.
L = 10.0
roll = lambda t: 3.0 * sn(L, t)
lag = jiggle(roll, L, 0.35, 0.3)
clips["drift_roll"] = fresh(L, merge(
    {"root": {"rotation": add(lambda t: [1.4 * sn(L, t, 1.4), 0, roll(t)]), "position": add(lambda t: [0, 0.4 * sn(L / 2, t), 0])}},
    chunks(L, lambda t: 0.0, wander=0.8, slide=lambda t, x: (-0.25 * (roll(t) + lag(t)), -0.012 * x * (roll(t) + 0.5 * lag(t)))),
    chorus(L, roll, amp=6), tendrils(L, lag=lambda t: 2 * lag(t))), steps=200)

# Stir: its loose chunks lift and grind round one at a time and drop back with a clack the slab feels.
L = 10.0
ATS = {1: 1.0, 4: 2.6, 2: 4.3, 6: 5.9, 3: 7.3, 5: 8.6}
clack = {k: jiggle_once(lambda t, a=a: -bump(a + 0.55, 0.12)(t), L, 3.0, 0.25) for k, a in ATS.items()}
lift = {k: (lambda t, a=a: ease((t - a) / 0.35) * (1 - ease((t - a - 0.4) / 0.15))) for k, a in ATS.items()}
jolt = lambda t: sum(bump(a + 0.55, 0.12)(t) for a in ATS.values())
bob = lambda t: 0.5 * sn(L / 2, t)
mods = merge({"root": {"rotation": add(lambda t: [1.0 * sn(L, t) + 0.25 * jolt(t), 0, 0.8 * sn(L, t, 1.2) - 0.15 * jolt(t)]),
                       "position": add(lambda t: [0, bob(t) - 0.15 * jolt(t), 0])}},
             chorus(L, lambda t: 0.8 * sn(L, t, 1.2)), tendrils(L))
for k in CHUNKS:
    mods[f"chunk_{k}"] = {"position": add(lambda t, k=k: [0, 1.4 * lift[k](t) + 1.5 * clack[k](t) + 0.2 * sn(L / 2, t, k), 0]),
                          "rotation": add(lambda t, k=k: [5 * lift[k](t) + 6 * clack[k](t), 14 * ease((t - ATS[k]) / 0.5) * (1 - ease((t - ATS[k] - 0.8) / 0.6)),
                                                          -4 * lift[k](t) + 4 * clack[k](t)])}
clips["drift_stir"] = fresh(L, mods, steps=200)

# Tendrils: the kelp sweeps out and curls back, one strand after another, like weed when a current changes.
L = 10.0
e = env(L, 0.2, 0.3)
mods = merge({"root": {"rotation": add(lambda t: [1.2 * sn(L, t), 0, 0.9 * sn(L, t, 1.2)]), "position": add(lambda t: [0, 0.5 * sn(L / 2, t), 0])}},
             chunks(L, lambda t: 0.0), chorus(L, lambda t: 0.9 * sn(L, t, 1.2)))
for s, n in TENDRILS.items():
    for j in range(1, n + 1):
        mods[f"tendril_{s}_{j}"] = {"rotation": add(lambda t, s=s, j=j: [5 + (8 + 2.5 * j) * e(t) * sn(L / 2, t, -s - 0.5 * j) + (4 + j) * sn(L / 2, t, -0.7 * j),
                                                                       0, (6 + 1.5 * j) * e(t) * sn(L / 2, t, -1.3 * s - 0.4 * j)])}
clips["drift_tendrils"] = fresh(L, mods, steps=200)

# Each variation fades in from the drift and back out to it.
for name in ("drift_roll", "drift_stir", "drift_tendrils"):
    clips[name] = blend(clips[name], clips["drift"], env(10.0, 0.2, 0.2))

# ------------------------------------------------------------------ the shore
# Dock: it slows, noses in, and its weight comes down on the shore in a thud; the slab rocks back once and settles,
# the chunks clatter and the kelp swings forward on its momentum, then everything hangs still against the shore.
L = 2.4
come = lambda t: ease(t / 0.9)
thud = bump(0.95, 0.12)
rock = jiggle_once(lambda t: thud(t), L, 1.2, 0.35)
mods = merge({"root": {"position": add(lambda t: [0, -2.2 * come(t) - 0.8 * thud(t) - 0.6 * rock(t), 0]),
                       "rotation": add(lambda t: [-2.0 * come(t) * (1 - ease((t - 0.9) / 0.5)) + 1.5 * thud(t) - 1.2 * rock(t) - 0.5 * ease((t - 1.3) / 0.8), 0,
                                                  0.9 * come(t) - 0.4 * rock(t) - 0.5 * ease((t - 1.3) / 0.8)])}},
             chunks(L, lambda t: 0.0, rattle=lambda t: thud(t) + 0.6 * abs(rock(t)), wander=0.0),
             chorus(L, lambda t: 2 * thud(t) - 1.5 * rock(t), amp=0.0))
for s, n in TENDRILS.items():
    for j in range(1, n + 1):
        mods[f"tendril_{s}_{j}"] = {"rotation": add(lambda t, j=j: [5 - (4 + 2 * j) * come(t) * (1 - ease((t - 0.9) / 0.4)) + (6 + 2 * j) * bump(1.25, 0.35)(t) - 2 * ease((t - 1.6) / 0.6), 0,
                                                                   (1 + 0.3 * j) * ease((t - 1.0) / 1.0)])}
for k in CHUNKS:
    mods[f"chunk_{k}"]["position"] = add(lambda t, k=k: [0, -1.4 * thud(t) - 0.7 * rock(t) + 0.5 * thud(t) * math.sin(14 * t + k), 0])
clips["dock"] = fresh(L, mods, loop="hold", steps=72)

# Undock (an action as it leaves a shore, from the dock's held pose): it sinks a little more (gathering itself), then
# heaves up off the shore, overshoots and settles into its drift; the chunks and kelp hang back and catch up.
L = 2.2
sink = lambda t: bump(0.3, 0.3)(t)
up = lambda t: ease((t - 0.35) / 0.8)
over = jiggle_once(lambda t: up(t), L, 0.8, 0.35)
mods = merge({"root": {"position": add(lambda t: [0, -2.2 * (1 - up(t)) - 0.9 * sink(t) - 1.2 * over(t), 0]),
                       "rotation": add(lambda t: [-0.5 * (1 - up(t)) + 1.2 * sink(t) - 1.6 * over(t), 0, -0.5 * (1 - up(t)) + 0.5 * over(t)])}},
             chunks(L, lambda t: 0.0, rattle=lambda t: 0.4 * sink(t), wander=0.0))
for k in CHUNKS:
    mods[f"chunk_{k}"]["position"] = add(lambda t, k=k: [0, 1.6 * over(t) - 0.6 * sink(t), 0])
for s, n in TENDRILS.items():
    for j in range(1, n + 1):
        mods[f"tendril_{s}_{j}"] = {"rotation": add(lambda t, j=j: [5 - 2 * (1 - up(t)) + (3 + 1.5 * j) * over(t) * 2, 0, (1 + 0.3 * j) * (1 - up(t))])}
clips["undock"] = fresh(L, mods, loop=False, steps=66)

# ------------------------------------------------------------------ brought down
# Limp: it lists hard to one side and drags itself along; twice a cycle it lurches, dropping and catching itself
# with a jolt that rattles the chunks loose-looking and swings the kelp.
L = 10.0
lurch = lambda t: bump(3.2, 0.18)(t) + 0.7 * bump(7.6, 0.18)(t)
catch = jiggle(lurch, L, 1.1, 0.3)
roll = lambda t: -5.5 + 1.5 * sn(L / 2, t) + 2.0 * lurch(t)
mods = merge({"root": {"rotation": add(lambda t: [2.0 + 1.0 * sn(L / 2, t, 0.6) + 1.5 * lurch(t) - 1.0 * catch(t), 0, roll(t) - 1.2 * catch(t)]),
                       "position": add(lambda t: [0, -1.5 + 0.5 * sn(L / 2, t) - 2.5 * lurch(t) - 1.5 * catch(t), 0])}},
             chunks(L, lambda t: 2.0 * catch(t), rattle=lambda t: lurch(t) + 0.5 * abs(catch(t)), wander=0.5),
             chorus(L, roll, amp=3.5), tendrils(L, amp=0.6, lag=lambda t: -8 * catch(t), hang=1.0))
clips["limp"] = fresh(L, mods, steps=200)

# Crumble (it dies on a shore): a tremble that grows, the seams gaping, then the chunks break away one after another
# and fall, tumbling; the slab sags and tips, and the kelp goes slack.
L = 3.0
trem = lambda t: ease(t / 1.2) * (1 - 0.6 * ease((t - 2.2) / 0.6))
shake = lambda t: trem(t) * (math.sin(TAU * t / 0.11) + 0.5 * math.sin(TAU * t / 0.07 + 1))
sag = lambda t: ease((t - 0.8) / 2.0)
mods = {"body": {"rotation": add(lambda t: [1.0 * shake(t), 0.4 * shake(t), 1.4 * shake(t)])},
        "root": {"position": add(lambda t: [0, -3.5 * sag(t) - 1.0 * bump(2.0, 0.15)(t), 0]),
                 "rotation": add(lambda t: [5 * sag(t) + 1.5 * bump(2.0, 0.15)(t), 0, -7 * sag(t)])},
        "seams": {"scale": mul(lambda t: [1 + 0.1 * trem(t), 1 + 1.2 * ease(t / 1.5) - 0.9 * ease((t - 2.2) / 0.7), 1 + 0.1 * trem(t)])}}
G = 170.0  # px/s^2: slower than real gravity, so the eye can follow a chunk
for i, (k, (x, y, z)) in enumerate(sorted(CHUNKS.items())):
    t0 = 0.25 + 0.22 * i  # the last is gone by ~2.5 s: the Lith is removed ~2.7 s into the clip
    out = (1 if x > 0 else -1, 1 if z > 0 else -1)

    def fall(t, t0=t0):
        return max(0.0, t - t0)

    mods[f"chunk_{k}"] = {
        "position": add(lambda t, t0=t0, out=out: [out[0] * (6 * fall(t, t0) + 0.3 * trem(t) * math.sin(30 * t)), 1.5 * bump(t0, 0.2)(t) - 0.5 * G * fall(t, t0) ** 2, out[1] * 6 * fall(t, t0)]),
        "rotation": add(lambda t, t0=t0, k=k: [(110 if k % 2 else -110) * fall(t, t0), 70 * fall(t, t0), (90 if k % 3 else -90) * fall(t, t0)]),
        "scale": mul(lambda t, t0=t0: [1 - 0.99 * ease((fall(t, t0) - 0.8) / 0.3)] * 3)}
for s, n in TENDRILS.items():
    for j in range(1, n + 1):
        mods[f"tendril_{s}_{j}"] = {"rotation": add(lambda t, s=s, j=j: [5 * (1 - sag(t)) + 3 * trem(t) * sn(0.3, t, j + s) - 6 * sag(t) * (j == 1), 0, 2 * trem(t) * sn(0.4, t, j)])}
clips["crumble"] = fresh(L, mods, loop="hold", steps=150)

# Hurt (a pickaxe bites): the slab jolts down and twists, rings back on a stiff spring, the seams flash wide, the
# chunks rattle.
L = 0.6
hit = bump(0.05, 0.07)
ring = jiggle_once(hit, L, 3.0, 0.3)
mods = {"body": {"position": add(lambda t: [0, -2.6 * hit(t) + 2.0 * ring(t), 0]),
                 "rotation": add(lambda t: [3.2 * hit(t) - 2.6 * ring(t), 0, -2.6 * hit(t) + 2.2 * ring(t)])},
        "seams": {"scale": mul(lambda t: [1 + 0.1 * hit(t), 1 + 2.2 * hit(t) + 0.5 * abs(ring(t)), 1 + 0.1 * hit(t)])}}
for k in CHUNKS:
    mods[f"chunk_{k}"] = {"position": add(lambda t, k=k: [0, 2.4 * hit(t) * (1 + 0.2 * k % 3) - 1.8 * ring(t), 0]),
                          "rotation": add(lambda t, k=k: [12 * ring(t) * (1 if k % 2 else -1), 0, 10 * hit(t) * (1 if k % 3 else -1)])}
clips["hurt"] = fresh(L, mods, loop=False, steps=36)

# ------------------------------------------------------------------ manners (lith/LithManners)
# All on the body, not the root, so the drift or the dock goes on underneath.
# Settle: somebody steps up on it. It gives under them, comes back past level and rocks out; the chunks jostle.
L = 1.8
load = bump(0.14, 0.14)
give = jiggle_once(load, L, 1.1, 0.3)
mods = {"body": {"position": add(lambda t: [0, -2.6 * load(t) + 2.4 * give(t), 0]),
                 "rotation": add(lambda t: [1.0 * load(t) - 1.0 * give(t), 0, 1.4 * load(t) - 1.4 * give(t)])}}
for k in CHUNKS:
    mods[f"chunk_{k}"] = {"position": add(lambda t, k=k: [0, 2.2 * load(t - 0.04) - 2.6 * give(t - 0.05 * k), 0]),
                          "rotation": add(lambda t, k=k: [7 * give(t - 0.05 * k) * (1 if k % 2 else -1), 0, 6 * give(t - 0.05 * k) * (1 if k % 3 else -1)])}
clips["settle"] = fresh(L, mods, loop=False, steps=54)

# Greet: to another Lith going by. It bows its front edge, slow; every loose chunk lifts off it and turns half about,
# its seams open wide twice; then it comes up and they drop home one after another, each with a knock it feels.
L = 3.6
bow = lambda t: ease(t / 1.0) * (1 - ease((t - 1.9) / 0.9))
flare = lambda t: bump(1.1, 0.35)(t) + bump(1.8, 0.35)(t)
home = {k: 2.3 + 0.13 * i for i, k in enumerate(sorted(CHUNKS))}
knock = lambda t: sum(bump(a + 0.24, 0.08)(t) for a in home.values())
mods = {"body": {"position": add(lambda t: [0, -1.4 * bow(t) - 0.5 * knock(t), 0]),
                 "rotation": add(lambda t: [4.0 * bow(t) + 0.3 * knock(t), 0, 0.8 * math.sin(TAU * t / 1.8) * bow(t)])},
        "seams": {"scale": mul(lambda t: [1 + 0.05 * flare(t), 1 + 1.3 * flare(t), 1 + 0.05 * flare(t)])}}
for k, (x, y, z) in CHUNKS.items():
    up = lambda t, k=k: ease((t - 0.25 - 0.07 * k) / 0.7) * (1 - ease((t - home[k]) / 0.24))
    mods[f"chunk_{k}"] = {"position": add(lambda t, k=k, up=up, x=x, z=z: [0.09 * x * up(t), 6.0 * up(t) + 0.7 * math.sin(TAU * t / 0.9 + k) * up(t), 0.09 * z * up(t)]),
                          "rotation": add(lambda t, k=k, up=up: [8 * up(t) * math.sin(TAU * t / 1.3 + k), 50 * up(t) * (1 if k % 2 else -1), 8 * up(t) * math.sin(TAU * t / 1.1 + 2 * k)])}
clips["greet"] = fresh(L, mods, loop=False, steps=108)

# Still: a dragon goes over. It snaps its seams shut, draws its loose chunks in against itself and hangs dead level,
# a rock like any other.
L = 0.8
shut = lambda t: ease(t / 0.35)
clamp = lambda t: ease((t - 0.05) / 0.4)
mods = {"root": {"position": add(lambda t: [0, -1.0 * shut(t), 0]), "rotation": add(lambda t: [0, 0, 0])},
        "body": {"position": add(lambda t: [0, -0.8 * bump(0.4, 0.12)(t), 0])},
        "seams": {"scale": mul(lambda t: [1, 1 - 0.92 * shut(t), 1])}}
for k, (x, y, z) in CHUNKS.items():
    mods[f"chunk_{k}"] = {"position": add(lambda t, x=x, z=z: [-0.10 * x * clamp(t), 0, -0.10 * z * clamp(t)]), "rotation": add(lambda t: [0, 0, 0])}
for s, n in TENDRILS.items():
    for j in range(1, n + 1):
        mods[f"tendril_{s}_{j}"] = {"rotation": add(lambda t: [0, 0, 0])}
clips["still"] = fresh(L, mods, loop="hold", steps=24)



# ------------------------------------------------------------------ swimming (nobody aboard)
# With nobody on its back it swims like an old turtle. Its loose corner rocks are its flippers: they reach out forward,
# take hold and sweep back while the slab surges and lifts its brow, then feather home over the glide. The rock at its
# stern sculls, the one under its brow hangs and lifts like a jaw, and its lit seams are its eyes: they widen, and blink.
# Riders are placed by the server, so with anybody on it Lith.java keeps to the calm drift clips above.
SL = 10.0  # two strokes
OARS = {1: (-1, 1, 0.0), 4: (1, 1, 0.0), 3: (-1, -1, 0.13), 2: (1, -1, 0.13)}  # chunk: side, fore or aft, how late (of a stroke)


def oar(u):
    """(out, fore, lift, turn) of a flipper through a stroke: reach, sweep back, glide home."""
    u %= 1.0
    reach = ease(u / 0.22) * (1 - ease((u - 0.24) / 0.34))
    swept = ease((u - 0.24) / 0.30) * (1 - ease((u - 0.60) / 0.40))
    out = ease(u / 0.2) * (1 - ease((u - 0.62) / 0.36))
    lift = ease(u / 0.18) * (1 - ease((u - 0.22) / 0.14)) + 0.45 * bump(0.76, 0.16)(u)
    return out, reach - swept, lift, reach - 0.9 * swept


def blink(t, *ats):
    return 1 - 0.95 * sum(bump(a, 0.11)(t) for a in ats)


def rows(power=lambda t: 1.0, late=0.0):
    """The flippers', stern's and jaw's mods over strokes of SL / 2; power(t) scales them."""
    m = {}
    for k, (side, fore, lag_) in OARS.items():
        at = lambda t, lag_=lag_: oar(2 * t / SL - lag_ - late)
        big = 1.0 if fore > 0 else 0.7
        m[f"chunk_{k}"] = {
            "position": add(lambda t, at=at, side=side, big=big: [side * big * 12 * at(t)[0] * power(t), big * (5.5 * at(t)[2] - 3.0 * max(0.0, -at(t)[1])) * power(t), -big * 11 * at(t)[1] * power(t)]),
            "rotation": add(lambda t, at=at, side=side, big=big: [big * (16 * at(t)[2] - 14 * at(t)[3]) * power(t), side * big * 36 * at(t)[3] * power(t), side * big * (22 * at(t)[2] - 12 * at(t)[0]) * power(t)])}
    m["chunk_5"] = {"position": add(lambda t: [2.2 * sn(SL / 2, t, 0.6) * power(t), 1.4 * sn(SL / 2, t, 2.0) * power(t), (5 + 2.5 * sn(SL / 2, t, -0.6)) * power(t)]),
                    "rotation": add(lambda t: [8 * sn(SL / 2, t, 1.1) * power(t), 24 * sn(SL / 2, t, 0.2) * power(t), 6 * sn(SL / 2, t, -0.8) * power(t)])}
    m["chunk_6"] = {"position": add(lambda t: [0, (-1.6 - 1.6 * sn(SL / 2, t, 2.4)) * power(t), 0]),
                    "rotation": add(lambda t: [(4 + 6 * sn(SL / 2, t, 2.0)) * power(t), 0, 2.5 * sn(SL, t, 1.0) * power(t)])}
    return m


def surge(t):
    """How far the last stroke has thrown it ahead of its even pace, and how much its brow is up."""
    u = (2 * t / SL) % 1.0
    return ease((u - 0.22) / 0.4) - u, ease((u - 0.2) / 0.24) * (1 - ease((u - 0.5) / 0.45))


def swim_root(t):
    ahead, brow = surge(t)
    return {"position": [0.8 * sn(SL, t, 0.4), 5.0 * brow - 2.0 + 0.5 * sn(SL, t), -9 * ahead], "rotation": [1.6 - 6.5 * brow, 1.4 * sn(SL, t, 0.9), 1.9 * sn(SL, t, 2.0)]}


def swim(over=None, power=lambda t: 1.0, eyes=lambda t: 1.0, loop=True):
    """The stroke, with over(t) -> {bone: {channel: [x, y, z]}} added to it and `eyes` its seams' opening."""
    m = merge({"root": {ch: add(lambda t, ch=ch: swim_root(t)[ch]) for ch in ("position", "rotation")}}, rows(power),
              chorus(SL, lambda t: 1.9 * sn(SL, t, 2.0) - 0.8 * surge(t)[1], amp=5), tendrils(SL, amp=1.1, lag=lambda t: 7 * surge(t - 0.25)[1]))
    m["seams"] = {"scale": mul(lambda t: [1, max(0.05, (1 + 0.45 * surge(t)[1]) * eyes(t)), 1])}
    if over:
        extra = over(0.0)
        for bone, chans in extra.items():
            for ch in chans:
                was = m.setdefault(bone, {}).get(ch, add(lambda t: [0, 0, 0]))
                m[bone][ch] = (lambda was, bone, ch: lambda t, b: [x + y for x, y in zip(was(t, b), over(t)[bone][ch])])(was, bone, ch)
    return fresh(SL, m, loop=loop, steps=200)


clips["swim"] = swim(eyes=lambda t: blink(t, 3.4, 3.75, 8.6))

# Peer: it stops rowing, lifts its brow and turns it a little, one way and then the other, its eyes wide and its jaw
# hanging; blinks slowly, twice; and rows on.
stop = lambda t: 1 - env(SL, 0.12, 0.14, start=0.9, end=8.2)(t)
gaze = lambda t: ease((t - 1.2) / 1.0) - 2 * ease((t - 3.6) / 1.1) + ease((t - 6.6) / 1.2)
clips["swim_peer"] = swim(lambda t: {"body": {"rotation": [-5.5 * (1 - stop(t)), -7 * gaze(t), 2.5 * gaze(t - 0.2)], "position": [0, 2.0 * (1 - stop(t)), 0]},
                                     "chunk_6": {"position": [0, -3.4 * (1 - stop(t)), 0], "rotation": [13 * (1 - stop(t)), 0, 5 * gaze(t - 0.3)]},
                                     "chunk_1": {"position": [-3.5 * (1 - stop(t)), 0.8 * sn(2.5, t) * (1 - stop(t)), 0], "rotation": [0, 0, 7 * sn(5.0, t) * (1 - stop(t))]},
                                     "chunk_4": {"position": [3.5 * (1 - stop(t)), 0.8 * sn(2.5, t, 1.0) * (1 - stop(t)), 0], "rotation": [0, 0, 7 * sn(5.0, t, 1.0) * (1 - stop(t))]}},
                          power=stop, eyes=lambda t: (1 + 0.9 * (1 - stop(t))) * blink(t, 3.55, 6.4, 6.8), loop=False)

# Shake: grit in its seams. It draws every loose rock in, screws its eyes shut, and shakes itself like a wet dog, front
# to back; the rocks fly out as it stops, and rattle home one by one.
quiet = lambda t: 1 - env(SL, 0.1, 0.16, start=0.8, end=7.0)(t)
shiver = lambda t, d=0.0: ease((t - d - 1.9) / 0.3) * (1 - ease((t - d - 3.4) / 0.5)) * math.sin(TAU * (t - d) * 2.4)
flung = lambda t, k: ease((t - 3.1 - 0.05 * k) / 0.28) * (1 - ease((t - 4.4 - 0.22 * k) / 0.35))


def shaken(t):
    q = 1 - quiet(t)
    tight = ease((t - 0.9) / 0.8) * (1 - ease((t - 3.0) / 0.2))
    out = {"body": {"rotation": [1.5 * tight + 1.2 * shiver(t, 0.1), 5.5 * shiver(t), 5.0 * shiver(t, 0.08)], "position": [0, -1.6 * tight + 0.8 * abs(shiver(t)), 0]}}
    for i, (k, (x, y, z)) in enumerate(sorted(CHUNKS.items())):
        n = math.hypot(x, z)
        f = flung(t, i)
        drop = jiggle_drop(t, 4.4 + 0.22 * i + 0.35)
        out[f"chunk_{k}"] = {"position": [x / n * (9 * f - 1.5 * tight), 4.0 * f + 1.2 * drop + 1.5 * shiver(t, 0.12) * q, z / n * (9 * f - 1.5 * tight)],
                             "rotation": [14 * f * (1 if k % 2 else -1) + 5 * drop, 40 * f * (1 if k % 3 else -1) + 7 * shiver(t, 0.1), 12 * f * (1 if k % 2 else -1) - 4 * drop]}
    return out


def jiggle_drop(t, at):
    return math.exp(-6 * (t - at)) * math.sin(TAU * 3.0 * (t - at)) if t > at else 0.0


clips["swim_shake"] = swim(shaken, power=quiet, eyes=lambda t: 1 - 0.93 * ease((t - 1.0) / 0.4) * (1 - ease((t - 3.5) / 0.25)) + 0.7 * bump(4.2, 0.6)(t), loop=False)

# Bank: it leans right over on one side to feel the air, that side's flippers trailing down and the other's held high,
# slides, and rolls level past where it was.
glide = lambda t: 1 - env(SL, 0.14, 0.16, start=0.7, end=8.4)(t)
lean = lambda t: ease((t - 0.9) / 2.2) * (1 - ease((t - 5.0) / 2.0)) - 0.22 * bump(7.3, 0.8)(t)


def banked(t):
    out = {"root": {"rotation": [-2.0 * lean(t), 4.0 * lean(t - 0.4), 12 * lean(t)], "position": [0, -1.0 * lean(t), 0]}}
    for k, (side, fore, _) in OARS.items():
        up = lean(t - 0.25 - 0.12 * (fore < 0))
        out[f"chunk_{k}"] = {"position": [side * 6.5 * abs(up), 2.0 * side * up, 2.0 * abs(up) * -fore], "rotation": [0, side * 10 * fore * abs(up), 16 * up]}
    out["chunk_5"] = {"position": [0, 0, 2.5 * abs(lean(t))], "rotation": [0, -16 * lean(t - 0.5), 8 * lean(t - 0.5)]}
    return out


clips["swim_bank"] = swim(banked, power=glide, eyes=lambda t: blink(t, 2.2, 7.9) * (1 + 0.3 * lean(t)), loop=False)

# Docked: held against the shore after `dock`, it is not switched off: it breathes, chews, blinks, and shifts a rock.
DL = 12.0
hush = env(DL, 0.1, 0.1)
mods = {"root": {"position": add(lambda t: [0, -2.2 + 0.45 * sn(DL / 3, t) * hush(t), 0]), "rotation": add(lambda t: [-0.5 + 0.3 * sn(DL / 3, t, -0.6) * hush(t), 0, 0.4 + 0.25 * sn(DL / 2, t) * hush(t)])},
        "seams": {"scale": mul(lambda t: [1, max(0.05, (1 + 0.3 * sn(DL / 3, t, -0.3) * hush(t)) * blink(t, 2.7, 6.9, 7.25, 10.6)), 1])}}
for i, k in enumerate(CHUNKS):
    mods[f"chunk_{k}"] = {"position": add(lambda t, k=k: [0, 1.3 * sn(DL / 3, t, -0.7 - 0.35 * k) * hush(t), 0]),
                          "rotation": add(lambda t, k=k: [2.5 * sn(DL / 3, t, -0.7 - 0.35 * k) * hush(t), 0, 2 * sn(DL / 2, t, k) * hush(t)])}
chew = lambda t: env(DL, 0.05, 0.05, start=3.4, end=6.2)(t) * math.sin(TAU * t / 0.7)
mods["chunk_6"] = {"position": add(lambda t: [0.8 * chew(t - 0.15), -0.9 * abs(chew(t)) - 0.6 * sn(DL / 3, t, -1.0) * hush(t), 0]), "rotation": add(lambda t: [5 * chew(t), 0, 3 * chew(t - 0.15)])}
turned = lambda t: ease((t - 8.0) / 0.7) * (1 - ease((t - 9.3) / 0.5))
mods["chunk_1"] = {"position": add(lambda t: [-3.5 * turned(t), 2.8 * turned(t) + 0.9 * jiggle_drop(t, 9.8), -2.5 * turned(t)]), "rotation": add(lambda t: [9 * turned(t) + 5 * jiggle_drop(t, 9.8), 24 * turned(t), -7 * turned(t)])}
for s_, n in TENDRILS.items():
    for j in range(1, n + 1):
        mods[f"tendril_{s_}_{j}"] = {"rotation": add(lambda t, s_=s_, j=j: [3 + (2.5 + 0.8 * j) * sn(DL / 3, t, -0.6 * j - s_) * hush(t), 0, 1 + 0.3 * j + (1.5 + 0.6 * j) * sn(DL / 3, t, -0.5 * j - 1.6 * s_) * hush(t)])}
for i in (1, 2, 3):
    mods[f"chorus_{i}"] = {"rotation": add(lambda t, i=i: [2.5 * sn(DL / 3, t, i) * hush(t), 0, 3 * sn(DL / 2, t, 1.3 * i) * hush(t)])}
clips["docked"] = fresh(DL, mods, steps=180)


def seams_open_where_they_are(clip):
    """The seams only ever open and shut, each about its own line: scaled out sideways they came loose from the rock."""
    bones = clip["bones"]
    if "seams" not in bones:
        return clip
    def flat(kf):
        if isinstance(kf, list):
            return [1, kf[1], 1]
        return {k: flat(v) if k in ("post", "pre", "vector") else v for k, v in kf.items()}
    scale = bones["seams"]["scale"]
    scale = flat(scale) if isinstance(scale, list) or "vector" in scale else {t: flat(kf) for t, kf in scale.items()}
    for bone in ("seams", "seams_side", "seams_brow", "seams_crown"):
        bones[bone] = {"scale": scale}
    return clip


for name, kept in animlib.load(M)["animations"].items():
    clips.setdefault(name.rsplit(".", 1)[1], kept)
write(M, {name: seams_open_where_they_are(c) for name, c in clips.items()})
