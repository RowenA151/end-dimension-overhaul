#!/usr/bin/env python3
"""Chorus Crawler, the Stalk-twiner (2026-12-22, Rowen: "send it"): a chorus-husk centipede that winds up the stalks it
feeds on. Model, textures and clips.

Seven segments in a chain that bends (fore_1 and fore_2 before the body, tail_1 to tail_4 after it), a pair of legs on
each, pale scales with a lobe over each flank, a dark head under a pale shield with a lit eye each side (bones eye_*: squash
one on Y and it shuts), long antennae and two feelers behind. A row of spots down each side: dim while it is empty, bright
when it is full (its own texture, chorus_crawler_full), when its tail segments also swell (bones swell_*, scaled by the
renderer and by no clip; the clips scale husk_*). A nymph has a paler texture and is drawn small.

This starts the animation file afresh: run chorus_crawler_moods.py after it, or its mood clips are lost.

It moves in waves. A bend runs back along the body and the feet step in a ripple behind it, every foot planted while it
is down (gaitlib IK over the real model). The entity picks the clips by name and plays them at the speed the feet need.
Directions in the JSON: +X pitches nose-down (so it lifts a tail segment, which hangs from its front joint), -Y turns a
bone to the creature's left; left legs are geo +x.
"""
import copy
import math

from animcheck import Rig
from animlib import TAU, add, bump, env, fresh, hand_over, sn, write
from crawler_kit import Skin, ramp, write_model
from gaitlib import legs_gait, speed_bps, stand_legs
from mobgen import Model, hexc

M = "chorus_crawler"
DEEP = ramp('24162e', '3a2549', '533768', '6d4a86', '8a63a3')
MID = ramp('3f2a4e', '5b3d6e', '7a5590', '9a73af', 'b895c9')
PALE = ramp('8a6a9c', 'a98bb8', 'c8b0d2', 'e2d3e8', 'f6eef8')
NYMPH_MID, NYMPH_PALE, NYMPH_DEEP = MID[2:] + ramp('d3b9de', 'e8d8ee'), PALE[1:] + ramp('ffffff'), DEEP[1:] + ramp('a98bb8')
PITCH = 2.0                                  # px between segments
CHAIN = ["fore_1", "fore_2", "body", "tail_1", "tail_2", "tail_3", "tail_4"]
WIDTH = [3.2, 3.6, 3.8, 3.8, 3.6, 3.2, 2.6]
Y = 3.0
HEAD_Z = -5.0                                # where the head joins fore_1
SPOT = {"empty": (hexc('9a6cc4'), (112, 70, 160, 255)), "full": (hexc('e6c4ff'), (222, 176, 255, 255))}


def tile(tones, key, plain=0.0, spot=None):
    """A back scale: dark where it slides out from under the one before, paling to a bright worn hind edge, a sheen down
    the middle line. (An up face's row 0 is its hind edge.) spot: (column 0 or -1, colour, glow) of a spot on its middle row."""
    here = lambda face, x, y, w, h: spot and face == 'up' and h > 2 and y == h // 2 and x == spot[0] % w

    def paint(face, x, y, w, h):
        if here(face, x, y, w, h):
            return spot[1]
        if face == 'up':
            v = .99 - .5 * (y / max(1, h - 1)) + (.1 if w > 2 and abs(x - (w - 1) / 2) < .6 else 0) - plain
        elif face == 'south':
            v = .8 - plain                               # the lit edge itself
        elif face == 'down':
            v = .05
        else:
            v = .5 - .3 * y / max(1, h - 1) - plain
        return tones[min(len(tones) - 1, max(0, int(v * len(tones))))]
    return Skin(tones, key, face_fn=paint, glow_fn=lambda *a: spot[2] if here(*a) else None)


def limb(tones, key, hi, lo):
    """A leg joint whose tone runs along its length (its x): hi at the hip end, lo at the foot end; lit on top."""
    def paint(face, x, y, w, h):
        along = x / max(1, w - 1) if face in ('up', 'down', 'north', 'south') else .5
        return along, face
    def fn(side):
        def f(face, x, y, w, h):
            a = paint(face, x, y, w, h)[0]
            if side < 0:
                a = 1 - a
            if face == 'south':
                a = 1 - a
            v = hi + (lo - hi) * a + (.14 if face == 'up' else -.14 if face == 'down' else 0)
            return tones[min(len(tones) - 1, max(0, int(v * len(tones))))]
        return f
    return {s: Skin(tones, f'{key}{s}', face_fn=fn(s)) for s in (1, -1)}


# An eye: a dark violet bead lit from inside, darkest behind, with one white glint high at the front.
IRIS, IRIS_LOW, PUPIL, GLINT = hexc('c79bff'), hexc('8f5fd0'), hexc('2a1440'), hexc('ffffff')


def eye_at(side):
    """side: 1 the creature's left eye, -1 its right. 2 x 2 texels a face."""
    def tex(face, x, y, w, h):
        if face == 'down' or face == 'south':
            return PUPIL
        if face == 'up':
            return IRIS
        front = (x == w - 1) if face == 'west' else (x == 0) if face == 'east' else (x == (w - 1 if side > 0 else 0))
        if y == 0:
            return GLINT if front else IRIS
        return PUPIL if front else IRIS_LOW
    lit = lambda f, x, y, w, h: None if (c := tex(f, x, y, w, h)) == PUPIL else c
    return Skin(DEEP, f'twine_eye{side}', face_fn=tex, glow_fn=lit)


def build(texture, tones, spots):
    mid, pale, deep = tones
    dot, glow = SPOT[spots]
    m = Model(M, bounds=(1.4, 0.8, 0.2))
    legs, feeler, dark = Skin(deep, 'twine_legs', lift=.14), Skin(deep, 'twine_feeler', lift=.22), Skin(deep, 'twine_head', rough=.2)
    thigh, shin, knee_cap = limb(deep, 'twine_thigh', .3, .75), limb(deep, 'twine_shin', .95, .1), Skin(mid, 'twine_knee', rough=.1, lift=.1)
    bone_pale = Skin(pale, 'twine_tip', rough=.1, lift=.05)
    side = lambda f, x, y, w: f in ('east', 'west') and y == 1 and x == w // 2
    root = m.bone('root')
    body = m.bone('body', root, pivot=(0, Y, -1))
    bones = {'body': body}
    centre = {n: -5 + PITCH * (i + 0.5) for i, n in enumerate(CHAIN)}
    bones['fore_2'] = m.bone('fore_2', body, pivot=(0, Y, centre['fore_2'] + 1))
    bones['fore_1'] = m.bone('fore_1', bones['fore_2'], pivot=(0, Y, centre['fore_1'] + 1))
    par = body
    for n in CHAIN[3:]:
        par = bones[n] = m.bone(n, par, pivot=(0, Y, centre[n] - 1))

    for i, n in enumerate(CHAIN):
        z, w = centre[n], WIDTH[i]
        husk = m.bone(f'husk_{n}', bones[n], pivot=(0, Y, z))
        if n.startswith('tail'):
            husk = m.bone(f'swell_{n}', husk, pivot=(0, Y, z))
        skin = Skin(mid, f'twine_{i}', rough=.3, lift=.03, face_fn=lambda f, x, y, w_, h: dot if side(f, x, y, w_) else None,
                    glow_fn=lambda f, x, y, w_, h: glow if side(f, x, y, w_) else None)
        husk.cube((-w / 2, Y - 1.2, z - 1.05), (w, 2.4, 2.1), skin)
        # the scale over it: a tilted middle tile, its hind edge standing over the next one's front, and a lobe drooping
        # past the flank on each side, swept back, with one of its row of spots on it
        t = w / 2 - .6
        husk.cube((-t, Y + 1.1, z - 1.1), (2 * t, .65, 2.55), tile(pale, f'twine_plate_{i}'), rotation=(-9, 0, 0), pivot=(0, Y + 1.2, z - 1))
        for s in (1, -1):
            husk.cube((t * s if s > 0 else -t - 1.35, Y + 1.12, z - .85), (1.35, .5, 2.1), tile(pale, f'twine_lobe_{i}', .12, (-1 if s > 0 else 0, dot, glow)),
                      rotation=(-9, -9 * s, 30 * s), pivot=(t * s, Y + 1.6, z - .85))
        if i in (1, 3, 5):
            husk.cube((-.5, Y + 1.6, z - .3), (1, .6, 1.2), Skin(mid, f'twine_bud_{i}', lift=.2, rough=.1), rotation=(-16, 0, 0), pivot=(0, Y + 1.7, z))
            husk.cube((-.3, Y + 2.1, z + .15), (.6, .55, .7), bone_pale, rotation=(-24, 0, 0), pivot=(0, Y + 1.9, z))
        for s, sd in ((1, 'left'), (-1, 'right')):
            hip = w / 2 * s
            yaw = -24 + i * 8
            along = lambda x0, ln: x0 if s > 0 else x0 - ln      # noqa: B023  a cube's corner from its hip end
            a = m.bone(f'leg_{sd}_{i + 1}_1', bones[n], pivot=(hip, Y - .4, z), rotation=(0, -yaw * s, -20 * s))
            a.cube((along(hip, 2), Y - .75, z - .35), (2, .7, .7), legs)
            a.cube((along(hip - .1 * s, 1.35), Y - .95, z - .5), (1.35, 1.05, 1), thigh[s])
            knee = hip + 2 * s
            b = m.bone(f'leg_{sd}_{i + 1}_2', a, pivot=(knee, Y - .4, z), rotation=(0, 0, 88 * s))
            b.cube((along(knee, 3.2), Y - .7, z - .3), (3.2, .6, .6), shin[s])      # the first cube: its end is the foot
            b.cube((along(knee - .3 * s, 1.1), Y - .85, z - .42), (.95, .8, .8), knee_cap)

    head = m.bone('head', bones['fore_1'], pivot=(0, Y, HEAD_Z))
    head.box((0, Y - .1, HEAD_Z - 1.2), (3.2, 2, 2.5), dark)
    head.cube((-1.1, Y - 1.05, HEAD_Z - 3.2), (2.2, 1.3, 1), Skin(deep, 'twine_snout', lift=.12, rough=.15), rotation=(10, 0, 0), pivot=(0, Y - .4, HEAD_Z - 2.4))
    # the head shield, in two scales like the back's: the hind one broad, the front one a brow over the eyes
    head.cube((-1.7, Y + .85, HEAD_Z - 1.5), (3.4, .6, 1.9), tile(pale, 'twine_crown'), rotation=(-4, 0, 0), pivot=(0, Y + .9, HEAD_Z))
    head.cube((-1.45, Y + .7, HEAD_Z - 2.95), (2.9, .5, 1.8), tile(pale, 'twine_brow', .1), rotation=(12, 0, 0), pivot=(0, Y + .9, HEAD_Z - 1.4))
    for s, sd in ((1, 'left'), (-1, 'right')):
        eye = m.bone(f'eye_{sd}', head, pivot=(1.4 * s, Y, HEAD_Z - 2.2))     # its own bone: squashed on Y it shuts
        eye.cube((1.4 * s - .55, Y - .5, HEAD_Z - 2.75), (1.1, 1.15, 1.15), eye_at(s))
        j = m.bone(f'mandible_{sd}', head, pivot=(1.3 * s, Y - .7, HEAD_Z - 2.2))
        j.cube((1.3 * s - .45, Y - 1.2, HEAD_Z - 3.7), (.9, .85, 1.7), legs, rotation=(0, -10 * s, 0), pivot=(1.3 * s, Y - .7, HEAD_Z - 2.2))
        j.cube((1.55 * s - .3, Y - 1.1, HEAD_Z - 5.0), (.6, .6, 1.6), bone_pale, rotation=(0, 34 * s, 0), pivot=(1.55 * s, Y - .7, HEAD_Z - 3.5))
        a = m.bone(f'antenna_{sd}', head, pivot=(.9 * s, Y + .7, HEAD_Z - 2.2), rotation=(-30, -24 * s, 0))
        a.cube((.9 * s - .2, Y + .5, HEAD_Z - 7.2), (.4, .4, 5), feeler)
        a.cube((.9 * s - .35, Y + .35, HEAD_Z - 3.6), (.7, .7, 1.5), knee_cap)
        t = m.bone(f'feeler_{sd}', bones['tail_4'], pivot=(.7 * s, Y, 9), rotation=(12, 18 * s, 0))
        t.cube((.7 * s - .2, Y - .2, 9), (.4, .4, 3), feeler)
    return m


empty = build(M, (MID, PALE, DEEP), 'empty')
write_model(empty)
build(M, (MID, PALE, DEEP), 'full').write(texture_name='chorus_crawler_full')
build(M, (NYMPH_MID, NYMPH_PALE, NYMPH_DEEP), 'empty').write(texture_name='chorus_crawler_nymph')

# ====================================================================== clips
SIDES = (("left", 1), ("right", -1))
N = len(CHAIN)
LEGS = [[(f"leg_{side}_{i}_1", [1, 2]), (f"leg_{side}_{i}_2", [2])] for side, _ in SIDES for i in range(1, N + 1)]
GROUND = 0.15
rig = Rig(M)
clips = {}
leg = lambda i, side: (0 if side == "left" else N) + i - 1


def merge(*ms):
    out = {}
    for m in ms:
        for b, chans in (m or {}).items():
            out.setdefault(b, {}).update(chans)
    return out


def absolute(pose):
    return {b: {ch: (lambda fn: lambda t, base: list(fn(t)))(fn) for ch, fn in chans.items()} for b, chans in pose.items()}


def clip(length, pose, legs=None, extra=None, steps=None, loop=True):
    return fresh(length, merge(absolute(pose), legs, extra), loop=loop, steps=steps)


def stand(length, pose, steps, taps=()):
    return stand_legs(rig, LEGS, length, pose, steps, GROUND, [(leg(*k), t0, d, r) for k, t0, d, r in taps])


def wave(amp, period, lag=0.8, bend=lambda t: 0.0, pitch=None, roll=0.0):
    """A bend running back along the chain: each segment's heading swings by amp degrees, lag radians after the one before
    it, so the line of the body stays where it is. bend(t): degrees each joint also turns the same way (+ curls the tail
    end to the creature's left). pitch: {bone: fn(t)} nose-down degrees."""
    out = {}
    heading = lambda t, k: amp * sn(period, t, -lag * k)
    for k, n in enumerate(CHAIN):
        def rot(t, k=k, n=n):
            # fore_1 and fore_2 hang from the segment behind them, the tail from the one before, the body from the root
            yaw = heading(t, k) if n == 'body' else heading(t, k) - heading(t, k + 1) + bend(t) if k < 2 else heading(t, k) - heading(t, k - 1) - bend(t)
            return [pitch[n](t) if pitch and n in pitch else 0, yaw, roll * sn(period, t, -lag * k - .8) if n == 'body' else 0]
        out[n] = {"rotation": rot}
    out["head"] = {"rotation": lambda t: [pitch["head"](t) if pitch and "head" in pitch else 0, -.6 * heading(t, 0), 0]}
    return out


def feelers(out, period, antenna=(8, 7), base=(0, 0), tail=6):
    """Antennae feeling about out of step, and the two feelers behind trailing."""
    for s, sd in ((1, "left"), (-1, "right")):
        out[f"antenna_{sd}"] = {"rotation": lambda t, s=s: [base[0] + antenna[0] * sn(period, t, .9 * s), -s * base[1] + antenna[1] * sn(period, t, 1.1 + .7 * s), 0]}
        out[f"feeler_{sd}"] = {"rotation": lambda t, s=s: [tail * .5 * sn(period, t, s), tail * sn(period, t, -2 + .5 * s), 0]}
    return out


def jaws(out, amount):
    for s, sd in ((1, "left"), (-1, "right")):
        out[f"mandible_{sd}"] = {"rotation": lambda t, s=s: [0, -s * amount(t, s), 0]}
    return out


def all_legs(fn):
    """Rotation added to every leg: fn(t, s, i) -> (yaw forward, lift, knee in) degrees; i counts from 1 at the front."""
    out = {}
    for side, s in SIDES:
        for i in range(1, N + 1):
            out[f"leg_{side}_{i}_1"] = {"rotation": add(lambda t, s=s, i=i: [0, s * fn(t, s, i)[0], s * -fn(t, s, i)[1]])}
            out[f"leg_{side}_{i}_2"] = {"rotation": add(lambda t, s=s, i=i: [0, 0, s * fn(t, s, i)[2]])}
    return out


# ------------------------------------------------------------------ idles
# Main idle: planted, a slow bend passing down the body, antennae feeling, the jaws working now and then.
L = 4.0
pose = jaws(feelers(wave(5, L), L / 2), lambda t, s: 10 * bump(1.2 + .05 * s, .25)(t) + 8 * bump(1.75, .2)(t))
pose["body"]["position"] = lambda t: [0, -.15 + .12 * sn(L / 2, t), 0]
clips["idle"] = clip(L, pose, stand(L, pose, 48, taps=[((6, "right"), 2.6, .4, .7), ((2, "left"), 3.2, .4, .7)]), steps=48)

# Scan: it stands its front three segments up like a stalk and looks round from the top, front legs paddling.
L = 6.0
e = env(L, .18, .22)
sweep = lambda t: math.sin(TAU * t / L * 2) * e(t)
up = lambda deg: (lambda t: -deg * e(t))
pose = wave(2, L, pitch={"body": up(16), "fore_2": up(30), "fore_1": up(20), "head": lambda t: 42 * e(t), "tail_1": lambda t: 16 * e(t)})
pose["fore_1"]["rotation"] = lambda t: [-20 * e(t), -14 * sweep(t), 0]
pose["fore_2"]["rotation"] = lambda t: [-30 * e(t), -12 * sweep(t), 0]
pose["head"]["rotation"] = lambda t: [42 * e(t), -20 * sweep(t), 5 * sweep(t)]
pose["body"]["position"] = lambda t: [0, .5 * e(t), 0]
feelers(pose, 1.0, antenna=(9, 8), base=(-10, 6))
legs = stand(L, pose, 72)
paddle = all_legs(lambda t, s, i: (12 * sn(.6, t, i + s) * e(t), (-6 + 8 * sn(.6, t, i * .9 + s)) * e(t), 24 * e(t)))
legs.update({k: v for k, v in paddle.items() if k.split('_')[2] in ('1', '2')})
clips["idle_scan"] = clip(L, pose, legs, steps=72)

# Tap: nose down, antennae drumming the ground ahead, one front foot testing it and then the other.
L = 5.0
e = env(L, .15, .2)
pose = wave(2.5, L, pitch={"fore_1": lambda t: 8 * e(t), "head": lambda t: 14 * e(t) + 4 * (bump(1.6, .2)(t) + bump(3.3, .2)(t))})
feelers(pose, .625, antenna=(10, 4), base=(26, 0))
jaws(pose, lambda t, s: 8 * e(t) * (.5 + .5 * sn(.5, t, s)))
clips["idle_tap"] = clip(L, pose, stand(L, pose, 60, taps=[((1, "left"), 1.3, .45, 1.3), ((1, "left"), 1.9, .4, 1.0),
                                                          ((1, "right"), 3.0, .45, 1.3), ((1, "right"), 3.6, .4, .9)]), steps=60)

# Curl: it winds itself into a ring, legs tucked in, lies breathing with its nose on its tail, and unwinds.
L = 8.0
e = env(L, .22, .2)
pose = wave(1.2, L / 2, bend=lambda t: 40 * e(t))
pose["body"]["position"] = lambda t: [2.6 * e(t), -1.0 * e(t) + .1 * sn(L / 4, t) * e(t), 0]
pose["head"]["rotation"] = lambda t: [10 * e(t), 34 * e(t), 0]
feelers(pose, L / 4, antenna=(3, 3), base=(-6, 10))
for n in CHAIN:
    pose[f"husk_{n}"] = {"scale": lambda t: [1 + .025 * sn(L / 4, t) * e(t)] * 3}
tuck = all_legs(lambda t, s, i: (0, (12 if s > 0 else 2) * e(t) + 14 * math.sin(math.pi * min(1, max(0, e(t)))) * max(0, sn(.3, t, i + s)), 34 * e(t)))
clips["idle_settle"] = clip(L, pose, tuck, steps=96)

# ------------------------------------------------------------------ locomotion
def ripple(waves, offset):
    """Phases of a wave of steps from the hind legs forward, `waves` of them along the body, the sides `offset` apart."""
    return [((N - i) * waves / N + (0 if side == "left" else offset)) % 1 for side, _ in SIDES for i in range(1, N + 1)]


WALK, SCURRY, TURN, CLIMB = (0.6, .68, 2.8), (0.3, .5, 3.0), (.44, .6, 18.0), (.22, .6, 2.9)
L, duty, stride = WALK
pose = feelers(wave(9, L, roll=2), L, antenna=(9, 8), base=(-6, 4))
pose["body"]["position"] = lambda t: [.25 * sn(L, t), .1 * sn(L / 2, t), 0]
clips["walk"] = clip(L, pose, legs_gait(rig, L, LEGS, ripple(1.5, .5), duty, 30, pose=pose, stride=stride, lift=1.2, ground=GROUND, spread=.2), steps=30)

L, duty, stride = SCURRY
pose = feelers(wave(13, L, roll=3), L, antenna=(5, 4), base=(-16, 6), tail=10)
pose["body"]["position"] = lambda t: [.35 * sn(L, t), -.3 + .12 * sn(L / 2, t), 0]
clips["scurry"] = clip(L, pose, legs_gait(rig, L, LEGS, ripple(1.5, .5), duty, 20, pose=pose, stride=stride, lift=1.4, ground=GROUND, spread=.3), steps=20)

# Turning on the spot: it bends into the turn, head first, and the feet walk round after it.
for name, sign in (("turn_left", 1), ("turn_right", -1)):
    L, duty, deg = TURN
    pose = feelers(wave(2, L, bend=lambda t, s=sign: -6 * s), L, antenna=(6, 5), base=(-4, 2))
    pose["head"]["rotation"] = lambda t, s=sign: [0, -14 * s, 0]
    clips[name] = clip(L, pose, legs_gait(rig, L, LEGS, ripple(1.5, .5), duty, 24, pose=pose, turn=deg * sign, lift=1.2, ground=GROUND), steps=24)

# Climb: up a stalk, winding from side to side of it as it goes, the whole length of it gripping.
ON_STALK = {"root": {"rotation": lambda t, b: [-82, 0, 0], "position": lambda t, b: [0, 3.0, -3.8]}}  # belly to the stalk
L, duty, stride = CLIMB
pose = feelers(wave(20, L * 2, .95, roll=5), L * 2, antenna=(8, 7), base=(-14, 8), tail=12)
pose["body"]["position"] = lambda t: [.5 * sn(L * 2, t), 0, 0]
two = legs_gait(rig, L * 2, LEGS, [p for p in ripple(1.5, .5)], duty, 40, pose=pose, stride=stride * 2 * .6, lift=1.2, ground=GROUND)
clips["climb"] = clip(L * 2, pose, two, extra=ON_STALK, steps=40)

# ------------------------------------------------------------------ work
# Chew: braced, its front bent down into the plant, jaws working fast; each swallow runs back along it as a bulge.
L = 0.8
pose = wave(1.5, L, pitch={"fore_2": lambda t: 8 + 2 * sn(L / 2, t), "fore_1": lambda t: 12, "head": lambda t: 20 + 8 * sn(L / 2, t, -.5)})
pose["body"]["position"] = lambda t: [0, -.3, -.2 * (.5 + .5 * sn(L / 2, t))]
feelers(pose, L / 2, antenna=(6, 3), base=(20, 6))
jaws(pose, lambda t, s: 10 + 24 * sn(L / 4, t, .3 * s))
def gulp(k, period, size):
    return lambda t: [1 + size * max(0, sn(period, t, -.9 * k)) ** 3, 1 + size * max(0, sn(period, t, -.9 * k)) ** 3, 1]
for k, n in enumerate(CHAIN):
    pose[f"husk_{n}"] = {"scale": gulp(k, L, .14)}
clips["chew"] = clip(L, pose, stand(L, pose, 24), steps=24)

# Weave: its front lifted off the ground, the first three pairs of legs drawing thread in turn while light runs forward.
L = 2.4
pose = wave(4, L, pitch={"body": lambda t: -8, "fore_2": lambda t: -16 + 3 * sn(L / 2, t), "fore_1": lambda t: -4, "head": lambda t: 30 + 5 * sn(L / 2, t), "tail_1": lambda t: 8})
feelers(pose, L / 2, antenna=(5, 5), base=(-12, 2))
jaws(pose, lambda t, s: 8 + 6 * sn(L / 4, t, s))
for k, n in enumerate(CHAIN):
    pose[f"husk_{n}"] = {"scale": gulp(N - k, L / 2, .1)}
legs = stand(L, pose, 48)
draw = all_legs(lambda t, s, i: (10 + 24 * sn(L / 2, t, .8 * i + (0 if s > 0 else math.pi)), 6 + 14 * sn(L / 2, t, .8 * i + .8 + (0 if s > 0 else math.pi)), 26 + 16 * sn(L / 2, t, .8 * i + 1.8 + (0 if s > 0 else math.pi))))
legs.update({k: v for k, v in draw.items() if k.split('_')[2] in ('1', '2')})
clips["weave"] = clip(L, pose, legs, steps=48)

# The same standing, chewing and weaving with the stalk for a floor, for one that clings to it.
for name, on in (("idle", "cling"), ("chew", "cling_chew"), ("weave", "cling_weave")):
    clips[on] = copy.deepcopy(clips[name])
    clips[on]["bones"]["root"] = fresh(clips[on]["animation_length"], ON_STALK, steps=1)["bones"]["root"]

# ------------------------------------------------------------------ one-shots over the base
# Groom: it draws one antenna and then the other down through its front feet, twice, and shakes them out.
L = 2.0
e = env(L, .12, .2)
mods = {"fore_1": {"rotation": add(lambda t: [-12 * e(t), 0, 0])}, "fore_2": {"rotation": add(lambda t: [-12 * e(t), 0, 0])},
        "head": {"rotation": add(lambda t: [26 * e(t), -8 * (bump(.5, .28)(t) + bump(1.1, .28)(t)) + 8 * (bump(.8, .28)(t) + bump(1.4, .28)(t)), 0])}}
for s, side, t1, t2 in ((1, "left", .5, 1.1), (-1, "right", .8, 1.4)):
    g = lambda t, t1=t1, t2=t2: max(bump(t1, .28)(t), bump(t2, .28)(t))
    mods[f"leg_{side}_1_1"] = {"rotation": add(lambda t, g=g, s=s: [0, s * (34 * g(t) + 14 * e(t)), -s * (-24 * g(t) - 8 * e(t))])}
    mods[f"leg_{side}_1_2"] = {"rotation": add(lambda t, g=g, s=s: [0, 0, s * (34 * g(t) + 10 * e(t))])}
    mods[f"antenna_{side}"] = {"rotation": add(lambda t, g=g, s=s: [44 * g(t) + 8 * e(t) + 10 * bump(1.75, .12)(t) * sn(.12, t), 8 * s * g(t), 0])}
clips["groom"] = fresh(L, mods, loop=False, steps=60)

# Hop (it phases, so this is the arrival): segment after segment pops out of nothing, head first, and shivers to rest.
L = 0.6
pop = lambda t, k: 0.0 if t < .03 * k else 1 - math.exp(-(t - .03 * k) / .05) * math.cos((t - .03 * k) * TAU / .2)
mods = {f"husk_{n}": {"scale": lambda t, b, k=k: [max(.15, pop(t, k))] * 3} for k, n in enumerate(CHAIN)}
mods["head"] = {"scale": lambda t, b: [max(.15, pop(t, 0))] * 3}
mods.update(all_legs(lambda t, s, i: (0, 40 * math.exp(-max(0, t - .03 * i) / .08), 30 * math.exp(-max(0, t - .03 * i) / .1))))
for k, n in enumerate(CHAIN[3:]):
    mods[n] = {"rotation": add(lambda t, k=k: [0, 14 * math.exp(-t / .14) * math.sin(TAU * t / .22 - k), 0])}
clips["hop"] = fresh(L, mods, loop=False, steps=36)

# Hurt: it snaps into a tight S away from the blow and springs straight.
L = 0.5
f = lambda t: math.exp(-((t - .07) / .08) ** 2) + (.35 * math.exp(-(t - .16) / .09) * math.sin((t - .16) * TAU / .16) if t > .16 else 0)
mods = {n: {"rotation": add(lambda t, k=k: [-5 * f(t), (24 if k % 4 < 2 else -24) * f(t), 0])} for k, n in enumerate(CHAIN) if n != "body"}
mods["body"] = {"position": add(lambda t: [0, .8 * f(t), .8 * f(t)]), "rotation": add(lambda t: [-6 * f(t), 0, 8 * f(t)])}
mods["antenna_left"] = {"rotation": add(lambda t: [-30 * f(t), -12 * f(t), 0])}
mods["antenna_right"] = {"rotation": add(lambda t: [-30 * f(t), 12 * f(t), 0])}
mods.update(all_legs(lambda t, s, i: (0, -20 * f(t - .008 * i), 34 * f(t - .008 * i))))
clips["hurt"] = fresh(L, mods, loop=False, steps=30)

# Swell (its warning, crawlerCombat.chorus.puffSwell): it draws up in an arch and fills from the tail forward, trembling
# harder and harder. Held at the end until the puff.
L = 1.0
grow = lambda t, k: min(1, max(0, t / .75 - .07 * (N - 1 - k)))
shiver = lambda t: (t / L) ** 2 * math.sin(TAU * t / .07)
mods = {f"husk_{n}": {"scale": lambda t, b, k=k: [1 + .42 * grow(t, k) + .05 * shiver(t), 1 + .5 * grow(t, k) - .05 * shiver(t), 1 + .1 * grow(t, k)]} for k, n in enumerate(CHAIN)}
bow = lambda t: min(1, t / .5) * (2 - min(1, t / .5))
arch = {"fore_1": 14, "fore_2": 14, "tail_1": -8, "tail_2": -14, "tail_3": -12, "tail_4": 16}
mods.update({n: {"rotation": add(lambda t, a=a: [a * bow(t), 2 * shiver(t), 0])} for n, a in arch.items()})
mods["body"] = {"position": add(lambda t: [0, 1.6 * bow(t), 0])}
mods["head"] = {"rotation": add(lambda t: [14 * bow(t), 0, 4 * shiver(t)])}
for s, sd in ((1, "left"), (-1, "right")):
    mods[f"antenna_{sd}"] = {"rotation": add(lambda t, s=s: [-26 * bow(t), -s * 20 * bow(t) + 4 * shiver(t), 0])}
    mods[f"feeler_{sd}"] = {"rotation": add(lambda t, s=s: [14 * bow(t), s * 16 * bow(t), 0])}
mods.update(all_legs(lambda t, s, i: (0, -14 * bow(t), -16 * bow(t))))
clips["swell"] = fresh(L, mods, loop="hold", steps=60)

# Puff: it empties at once, tail to head, flattened to the ground and thrown long; then it draws itself together.
L = 0.7
burst = lambda t, k: math.exp(-max(0, t - .02 * (N - 1 - k)) / .16) if t >= .02 * (N - 1 - k) else 1.0
ring = lambda t: math.exp(-t / .18) * math.cos(TAU * t / .26)
mods = {f"husk_{n}": {"scale": lambda t, b, k=k: [1 + .35 * ring(t) * burst(t, k), 1 - .45 * burst(t, k) * min(1, t / .04), 1 + .2 * burst(t, k)]} for k, n in enumerate(CHAIN)}
mods["body"] = {"position": add(lambda t: [0, -1.0 * math.exp(-t / .2) * min(1, t / .04), 0])}
mods["head"] = {"rotation": add(lambda t: [-18 * ring(t), 0, 0])}
mods.update(all_legs(lambda t, s, i: (0, 26 * ring(t), -22 * ring(t))))
for s, sd in ((1, "left"), (-1, "right")):
    mods[f"antenna_{sd}"] = {"rotation": add(lambda t, s=s: [24 * ring(t), -s * 26 * ring(t), 0])}
clips["puff"] = fresh(L, mods, loop=False, steps=42)

# Hatch: it uncurls out of a tight coil, shakes, and stands.
L = 1.4
coil = lambda t: 1 - (lambda u: u * u * (3 - 2 * u))(min(1, max(0, (t - .25) / .75)))
mods = {n: {"rotation": add(lambda t, s=(1 if k < 2 else -1): [0, s * 48 * coil(t) + 6 * bump(1.12, .12)(t) * sn(.12, t), 0])} for k, n in enumerate(CHAIN) if n != "body"}
mods["root"] = {"scale": lambda t, b: [.45 + .55 * min(1, t / .8)] * 3}
mods.update(all_legs(lambda t, s, i: (0, 30 * coil(max(0, t - .03 * i)), 50 * coil(max(0, t - .03 * i)))))
mods["antenna_left"] = {"rotation": add(lambda t: [-40 * coil(t), 0, 0])}
mods["antenna_right"] = {"rotation": add(lambda t: [-40 * coil(max(0, t - .1)), 0, 0])}
clips["hatch"] = fresh(L, mods, loop=False, steps=48)

# Into its nest: it noses in and draws the rest of itself after, thinning as it goes.
L = 0.8
go = lambda t: (lambda u: u * u * (3 - 2 * u))(min(1, max(0, (t - .2) / .6)))
mods = {n: {"rotation": add(lambda t, k=k: [0, 14 * sn(.4, t, -.9 * k) * min(1, t / .15), 0])} for k, n in enumerate(CHAIN) if n != "body"}
mods["head"] = {"rotation": add(lambda t: [-10 * bump(.15, .15)(t), 0, 0])}
mods["root"] = {"position": add(lambda t: [0, .6 * go(t), -7 * go(t)]), "scale": lambda t, b: [1 - .75 * go(t), 1 - .75 * go(t), 1 - .5 * go(t)]}
clips["enter_hive"] = fresh(L, mods, loop=False, steps=32)

# Death: a last arch, then it rolls over and winds up from the tail, legs rippling and folding in, and the coil settles.
L = 1.2
roll = lambda t: (lambda u: u * u * (3 - 2 * u))(min(1, max(0, (t - .12) / .4)))
wind = lambda t, k: (lambda u: u * u * (3 - 2 * u))(min(1, max(0, (t - .35 - .05 * abs(k - 6)) / .4)))
mods = {n: {"rotation": add(lambda t, k=k: [-10 * bump(.12, .14)(t), (1 if k < 2 else -1) * 44 * wind(t, k), 0])} for k, n in enumerate(CHAIN) if n != "body"}
mods["root"] = {"rotation": add(lambda t: [0, 0, 172 * roll(t) + 8 * bump(.6, .08)(t)]), "position": add(lambda t: [0, 5.4 * roll(t) + 1.6 * math.sin(math.pi * roll(t)), 0])}
mods["head"] = {"rotation": add(lambda t: [0, 30 * wind(t, 0), 0])}
mods.update(all_legs(lambda t, s, i: (14 * math.sin(TAU * t / .2 + i * .9) * (roll(t) - wind(t, i - 1)), 20 * roll(t) - 24 * wind(t, i - 1), 46 * wind(t, i - 1))))
for s, sd in ((1, "left"), (-1, "right")):
    mods[f"antenna_{sd}"] = {"rotation": add(lambda t, s=s: [-20 * bump(.12, .14)(t) + 30 * roll(t), s * 10 * roll(t), 0])}
clips["death"] = fresh(L, mods, loop="hold", steps=48)

if __name__ == "__main__":
    write(M, hand_over(clips))
    feet = [l[-1][0] for l in LEGS]
    for name, (L, duty, stride) in (("walk", WALK), ("scurry", SCURRY)):
        worst = Rig(M).foot_report(name, feet, stride / (duty * L))
        print("%s: %.2f blocks/s at speed 1, worst slip %.2f px" % (name, speed_bps(L, duty, stride), worst))
    print("turn: %.0f deg/s, climb: %.2f blocks/s at speed 1" % (TURN[2] / (TURN[1] * TURN[0]), speed_bps(CLIMB[0] * 2, CLIMB[1], CLIMB[2] * 1.2)))
