#!/usr/bin/env python3
"""Tear Frog, animation pass: a swollen ball of dark glass that wobbles like jelly whenever it moves.

Run after tear_frog.py (which rewrites the model and its first clips): python3 scripts/models/tear_frog_anims.py
Every clip below replaces the one of the same name.

The frog walks the way it moves in the game, in hops: it gathers itself (anticipation), pushes off with the fat hind
legs (stretch), flies with its legs trailing, reaches with its arms and lands (squash), and its glowing back sacs,
throat and belly lag and overshoot every change (gaitlib.jiggle: a damped spring chasing the body, run to a steady
loop). The entity moves at a steady speed, so the hop carries the model back while its feet are down and throws it
forward in the air: the feet stay planted in the world (the root's z offset is the hop's progress minus the steady
progress). Legs are posed by IK on the ankle (and the hand) so they stay on the ground while the body crouches.
Directions in the JSON: +X pitches nose-down (a hanging limb swings back), -Y turns to the creature's left.
"""
import math

import numpy as np

from animlib import TAU, add, bump, env, fresh, hand_over, sn, write
from animcheck import Rig
from gaitlib import ik, jiggle, jiggle_once, smooth

M = "tear_frog"
rig = Rig(M)
SIDES = (("left", 1), ("right", -1))
SACS = ("sac_left", "sac_right", "sac_mid")


def bone_pt(bone, geo_pt):
    """A geo-space point as a point in that bone's unposed space (GeckoLib mirrors x)."""
    return (-geo_pt[0], geo_pt[1], geo_pt[2])


ANKLE = {s: bone_pt(f"foot_{s}", rig.bones[f"foot_{s}"]["pivot"]) for s, _ in SIDES}
HAND = {s: bone_pt(f"arm_{s}", (3.3 * k, 0.0, -3.2)) for s, k in SIDES}


def seg(u, a, b):
    """0 before a, 1 after b, eased in between."""
    return 0.0 if u <= a else 1.0 if u >= b else smooth((u - a) / (b - a))


def win(u, a, b):
    """0..1..0 across a..b (a sine hump), 0 outside."""
    return math.sin(math.pi * (u - a) / (b - a)) if a < u < b else 0.0


def overrides(pose, t):
    return {b: (ch.get("rotation", lambda t: (0, 0, 0))(t), ch.get("position", lambda t: (0, 0, 0))(t),
                ch.get("scale", lambda t: (1, 1, 1))(t)) for b, ch in pose.items()}


def planted_limbs(length, steps, pose, foot_off=None, hand_off=None, hand_free=None, foot_pitch=None, follow=None):
    """IK for both hind legs (thigh + shin on X, the ankle on its rest point plus foot_off(t, side) in the root's
    frame) and both arms (X on the shoulder, the hand on its rest point plus hand_off(t, side)); the foot is kept flat
    on the ground plus foot_pitch(t, side). hand_free(t, side) -> (weight, angle): blend the arm toward a free swing.
    The targets move with the root's z (the hop's planting offset) and, by follow(t) 0..1, with its height (1 in
    the air: the limbs go up with the body). Returns animlib mods for thigh, shin, foot and arm bones."""
    rest = rig.matrices({}, 0)
    rest_ankle = {s: (rest[f"shin_{s}"] @ np.array([*ANKLE[s], 1.0]))[:3] for s, _ in SIDES}
    rest_hand = {s: (rest[f"arm_{s}"] @ np.array([*HAND[s], 1.0]))[:3] for s, _ in SIDES}
    vals = {}
    guess = {s: [0.0, 0.0] for s, _ in SIDES}
    aguess = {s: [0.0] for s, _ in SIDES}
    for i in range(steps + 1):
        t = length * i / steps
        ov = overrides(pose, t)
        mats = rig.matrices({}, t, ov)
        rp = mats["root"][:3, 3] * 1.0
        carry = np.array([0.0, 0.0, rp[2]])
        fw = follow(t) if follow else 0.0
        # where each limb's end would be if it held its rest pose against the body (the air target's base)
        inv_rest_body = np.linalg.inv(rest["body"])
        body_x = ov.get("body", ((0, 0, 0),))[0][0] + ov.get("root", ((0, 0, 0),))[0][0]
        for s, _ in SIDES:
            off = np.array(foot_off(t, s) if foot_off else (0, 0, 0))
            ground = rest_ankle[s] + carry
            held = (mats["body"] @ inv_rest_body @ np.array([*rest_ankle[s], 1.0]))[:3]
            target = ground + (held - ground) * fw + off
            sol = ik(rig, mats["body"], [(f"thigh_{s}", [0]), (f"shin_{s}", [0])], target, guess[s], point=ANKLE[s], limit=120)
            guess[s] = sol
            flat = -(body_x + sol[0] + sol[1])
            vals.setdefault(f"thigh_{s}", []).append([sol[0], 0, 0])
            vals.setdefault(f"shin_{s}", []).append([sol[1], 0, 0])
            vals.setdefault(f"foot_{s}", []).append([flat + (foot_pitch(t, s) if foot_pitch else 0), 0, 0])
            hoff = np.array(hand_off(t, s) if hand_off else (0, 0, 0))
            hground = rest_hand[s] + carry
            hheld = (mats["body"] @ inv_rest_body @ np.array([*rest_hand[s], 1.0]))[:3]
            htarget = hground + (hheld - hground) * fw + hoff
            a = ik(rig, mats["body"], [(f"arm_{s}", [0])], htarget, aguess[s], point=HAND[s], limit=90)
            aguess[s] = a
            ang = a[0]
            if hand_free:
                wgt, free = hand_free(t, s)
                ang = ang + (free - ang) * wgt
            vals.setdefault(f"arm_{s}", []).append([ang, 0, 0])
    from gaitlib import Table
    return {b: {"rotation": (lambda tab: lambda t, base: [x + y for x, y in zip(base, tab(t))])(Table(length, v))} for b, v in vals.items()}


def pose_mods(pose):
    return {b: {ch: (lambda fn: lambda t, base: list(fn(t)))(fn) for ch, fn in chans.items()} for b, chans in pose.items()}


def merge(*ms):
    out = {}
    for m in ms:
        for b, chans in (m or {}).items():
            out.setdefault(b, {}).update(chans)
    return out


def sac_jelly(height, length, loop=True, gain=0.11, sway=None):
    """Scale and tilt for each back sac (and the throat and belly) from how they lag the body's height (and its
    forward lurch, sway(t)): a sac that lags below squashes, one that lags above stretches; each its own spring."""
    out = {}
    make = jiggle if loop else jiggle_once
    for name, f, z, g in (("sac_left", 3.6, 0.22, 1.0), ("sac_right", 3.9, 0.2, 1.0), ("sac_mid", 4.6, 0.25, 0.8),
                          ("throat", 5.2, 0.3, 0.7), ("belly", 3.0, 0.3, 0.6)):
        lag = make(height, length, f, z)
        sl = make(sway, length, f * 0.9, z) if sway else (lambda t: 0.0)
        out[name] = {
            "scale": (lambda lag, g: lambda t: [1 - 0.5 * g * gain * lag(t), 1 + g * gain * lag(t), 1 - 0.5 * g * gain * lag(t)])(lag, g),
            "rotation": (lambda sl, g: lambda t: [-6 * g * sl(t), 0, 0])(sl, g),
        }
    return out


clips = {}

# ------------------------------------------------------------------ hops (walk, and the quicker hop it panics in)
def hop(length, stride, height, crouch=0.6, steps=54):
    """A hop cycle covering `stride` px of the entity's steady travel. Phases (fractions of the cycle): gather
    0-0.30, push 0.30-0.40 (feet still down), air 0.38-0.74 (hands land first at ~0.70), land 0.72-0.82, settle."""
    L = length
    U = lambda t: t / L
    air = lambda u: win(u, 0.38, 0.74)
    prog = lambda u: seg(u, 0.36, 0.76)
    y = lambda t: (height * air(U(t)) - crouch * bump(0.22, 0.14)(U(t)) - 0.25 * crouch * bump(0.34, 0.05)(U(t))
                   - 1.1 * crouch * bump(0.79, 0.07)(U(t)))
    pitch = lambda t: (5 * bump(0.24, 0.12)(U(t)) - 18 * bump(0.42, 0.1)(U(t)) + 10 * bump(0.70, 0.08)(U(t))
                       - 3 * bump(0.86, 0.06)(U(t)))
    zoff = lambda t: stride * (U(t) - prog(U(t)))
    surge = lambda t: zoff(t)
    sq = lambda t: (0.13 * bump(0.24, 0.1)(U(t)) - 0.17 * bump(0.42, 0.08)(U(t)) + 0.24 * bump(0.79, 0.06)(U(t))
                    - 0.10 * bump(0.89, 0.05)(U(t)))
    pose = {
        "root": {"position": lambda t: [0, y(t), zoff(t)]},
        "body": {"rotation": lambda t: [pitch(t), 0, 1.5 * sn(L, t)],
                 "scale": lambda t: [1 + 0.5 * sq(t), 1 - sq(t), 1 + 0.35 * sq(t) - 0.05 * bump(0.42, 0.08)(U(t))]},
        "head": {"rotation": lambda t: [-0.45 * pitch(t) + 4 * bump(0.80, 0.06)(U(t)), 0, 0]},
        "jaw": {"rotation": lambda t: [3 * bump(0.80, 0.08)(U(t)), 0, 0]},
        "eye_left": {"position": lambda t: [0, -0.5 * bump(0.80, 0.07)(U(t)), 0]},
        "eye_right": {"position": lambda t: [0, -0.5 * bump(0.81, 0.07)(U(t)), 0]},
    }
    jelly = sac_jelly(lambda t: y(t), L, sway=lambda t: -surge(t) * 0.25)
    for b, ch in jelly.items():
        pose.setdefault(b, {}).update(ch)
    # Hind feet: planted until the push ends, then they trail back and up and swing forward to land.
    foot = lambda t, s: (0, -0.5 * win(U(t), 0.38, 0.62), 1.4 * win(U(t), 0.37, 0.66) ** 0.7 - 0.5 * win(U(t), 0.62, 0.76))
    fpitch = lambda t, s: 55 * win(U(t), 0.36, 0.62) - 10 * win(U(t), 0.66, 0.76)
    hand = lambda t, s: (0, 0, 0)
    free = lambda t, s: (seg(U(t), 0.33, 0.41) * (1 - seg(U(t), 0.66, 0.71)),
                         38 - 80 * seg(U(t), 0.44, 0.64) + (2 if s == "left" else -2))
    follow = lambda t: seg(U(t), 0.36, 0.42) * (1 - seg(U(t), 0.66, 0.74))
    limbs = planted_limbs(L, steps, pose, foot_off=foot, hand_off=hand, hand_free=free, foot_pitch=fpitch, follow=follow)
    return fresh(L, merge(pose_mods(pose), limbs), steps=steps)


WALK_L, WALK_STRIDE = 0.9, 6.3
RUN_L, RUN_STRIDE = 0.62, 10.5
clips["walk"] = hop(WALK_L, WALK_STRIDE, 3.6, crouch=0.9)
clips["hop_fast"] = hop(RUN_L, RUN_STRIDE, 4.8, crouch=1.1, steps=40)

# ------------------------------------------------------------------ idles
def idle_body(L, extra=None, foot=None, steps=48):
    """The base of every idle: throat pumping quickly (a frog's breath), sacs glowing in slow pulses out of step,
    the whole jelly body swelling and sinking on its haunches and rolling its weight over, eyes bobbing up and down in
    turn; feet planted. Sized to be seen from six blocks off."""
    n = max(1, round(L / 4.0))  # slow sways of about 4 s, whole ones whatever the clip's length
    pose = {
        "throat": {"scale": lambda t: [1.04 + 0.06 * sn(L / 6, t), 1.1 + 0.18 * sn(L / 6, t), 1.04 + 0.05 * sn(L / 6, t)]},
        "sac_left": {"scale": lambda t: [1 + 0.07 * sn(L / 2, t), 1 + 0.11 * sn(L / 2, t), 1 + 0.07 * sn(L / 2, t)]},
        "sac_right": {"scale": lambda t: [1 + 0.07 * sn(L / 2, t, 1.7), 1 + 0.11 * sn(L / 2, t, 1.7), 1 + 0.07 * sn(L / 2, t, 1.7)]},
        "sac_mid": {"scale": lambda t: [1 + 0.1 * sn(L, t, 3.4), 1 + 0.15 * sn(L, t, 3.4), 1 + 0.1 * sn(L, t, 3.4)]},
        "body": {"rotation": lambda t: [2.4 * sn(L / (2 * n), t, 0.6), 0, 3.0 * sn(L / n, t)],
                 "position": lambda t: [0.25 * sn(L / n, t), -0.3 + 0.3 * sn(L / (2 * n), t, 0.6), 0],
                 "scale": lambda t: [1 - 0.03 * sn(L / (2 * n), t, 0.6), 1 + 0.06 * sn(L / (2 * n), t, 0.6), 1 - 0.02 * sn(L / (2 * n), t, 0.6)]},
        "eye_left": {"position": lambda t: [0, -0.45 * max(0.0, sn(L / n, t, 0.4)) ** 6, 0]},
        "eye_right": {"position": lambda t: [0, -0.45 * max(0.0, sn(L / n, t, 0.1)) ** 6, 0]},
    }
    for b, ch in (extra or {}).items():
        pose.setdefault(b, {}).update(ch)
    return fresh(L, merge(pose_mods(pose), planted_limbs(L, steps, pose, foot_off=foot)), steps=steps)


def glance(u):
    """To one side, hold, across to the other, hold, back (-1..1, loops)."""
    u %= 1.0
    return seg(u, 0.06, 0.14) - 2 * seg(u, 0.44, 0.54) + seg(u, 0.88, 0.96)


L = 4.0
clips["idle"] = idle_body(L, {"head": {"rotation": lambda t: [-3 + 5 * sn(L / 2, t, 1.4), 12 * glance(t / L), -3 * glance(t / L)]}})

# Look: its eyes lead (they roll toward something first), the head follows and holds, then the other way.
L = 6.0
e = env(L, 0.1, 0.15)
side = lambda t: math.sin(TAU * t / L)
lead = lambda t: math.sin(TAU * (t + 0.25) / L)
clips["idle_look"] = idle_body(L, {
    "head": {"rotation": lambda t: [-5 * e(t), -34 * side(t) * e(t), 6 * side(t) * e(t)]},
    "body": {"rotation": lambda t: [2.4 * sn(L / 3, t, 0.6), -10 * side(t) * e(t), 3.0 * sn(L, t)],
             "position": lambda t: [0, -0.3 + 0.3 * sn(L / 3, t, 0.6), 0],
             "scale": lambda t: [1 - 0.03 * sn(L / 3, t, 0.6), 1 + 0.06 * sn(L / 3, t, 0.6), 1 - 0.02 * sn(L / 3, t, 0.6)]},
    "eye_left": {"rotation": lambda t: [0, -14 * lead(t) * e(t), 0]},
    "eye_right": {"rotation": lambda t: [0, -14 * lead(t) * e(t), 0]},
}, steps=60)

# Shift: it rocks its weight over, lifts and re-plants a hind foot, and settles back; the sacs wobble from it.
L = 5.0
rock = lambda t: math.sin(TAU * t / L) * env(L, 0.15, 0.2)(t)
lift = bump(2.0, 0.35)
h = lambda t: 0.5 * rock(t) + 0.6 * lift(t)
j = {n: jiggle(h, L, f, 0.22) for n, f in (("sac_left", 3.4), ("sac_right", 3.8), ("sac_mid", 4.4))}
clips["idle_shift"] = idle_body(L, {
    "body": {"rotation": lambda t: [-2 * lift(t), 0, 9 * rock(t)], "position": lambda t: [0.7 * rock(t), 0.6 * lift(t), 0]},
    "head": {"rotation": lambda t: [2 * lift(t), 0, -3 * rock(t)]},
    **{n: {"scale": (lambda f: lambda t: [1 - 0.08 * f(t), 1 + 0.16 * f(t), 1 - 0.08 * f(t)])(f)} for n, f in j.items()},
}, foot=lambda t, s: (0, 1.0 * lift(t), -0.8 * lift(t)) if s == "right" else (0, 0, 0), steps=60)

# Settle: drowsy, it sinks low on its belly, eyes half drawn in, the throat pumping slowly; then it perks up.
L = 7.0
e = env(L, 0.2, 0.15)
clips["idle_settle"] = idle_body(L, {
    "body": {"position": lambda t: [0, -0.9 * e(t), 0], "rotation": lambda t: [2 * e(t), 0, 0]},
    "belly": {"scale": lambda t: [1 + 0.08 * e(t), 1 - 0.25 * e(t), 1 + 0.06 * e(t)]},
    "head": {"rotation": lambda t: [4 * e(t) - 6 * bump(6.2, 0.4)(t), 0, 2 * e(t)]},
    "eye_left": {"scale": lambda t: [1, 1 - 0.45 * e(t), 1], "position": lambda t: [0, -0.35 * e(t), 0]},
    "eye_right": {"scale": lambda t: [1, 1 - 0.45 * e(t), 1], "position": lambda t: [0, -0.35 * e(t), 0]},
    "throat": {"scale": lambda t: [1.04 + 0.08 * sn(L / 4, t), 1.1 + 0.25 * sn(L / 4, t), 1.04 + 0.07 * sn(L / 4, t)]},
}, steps=70)

# ------------------------------------------------------------------ swim: the breaststroke kick
L = 1.2
U = lambda t: t / L
kick = lambda u: seg(u, 0.0, 0.18)          # legs snap back together (the power stroke)
recover = lambda u: seg(u, 0.45, 0.95)      # and draw up again slowly
ext = lambda t: kick(U(t)) - recover(U(t))  # 0 drawn up .. 1 extended
surge = lambda t: 0.9 * (ext(t) - 0.5)
pose = {
    "root": {"position": lambda t: [0, 0.2 * sn(L, t, 1.0), -surge(t)]},
    "body": {"rotation": lambda t: [8 - 3 * ext(t), 0, 1.5 * sn(L, t)], "scale": lambda t: [1 - 0.03 * ext(t), 1, 1 + 0.05 * ext(t)]},
    "head": {"rotation": lambda t: [-4 + 2 * ext(t), 0, 0]},
}
for s, k in SIDES:
    pose[f"thigh_{s}"] = {"rotation": lambda t: [55 - 50 * ext(t), 0, 0]}
    pose[f"shin_{s}"] = {"rotation": lambda t: [-85 + 75 * ext(t), 0, 0]}
    pose[f"foot_{s}"] = {"rotation": lambda t, k=k: [40 + 30 * ext(t) - 25 * bump(0.1, 0.08)(U(t)), 0, 0]}
    pose[f"arm_{s}"] = {"rotation": lambda t, k=k: [55 + 10 * ext(t), 0, -12 * k]}
jelly = sac_jelly(lambda t: -surge(t) * 1.4, L, gain=0.08)
for b, ch in jelly.items():
    pose.setdefault(b, {}).update(ch)
clips["swim"] = fresh(L, pose_mods(pose), steps=48)

# ------------------------------------------------------------------ leap (long jump: held through the flight) and land
L = 0.8
U = lambda t: t / L
out = lambda t: seg(U(t), 0.0, 0.18)
reach = lambda t: seg(U(t), 0.55, 0.95)
ht = lambda t: 2.5 * out(t)
jl = {n: jiggle_once(ht, L, f, 0.25) for n, f in (("sac_left", 3.2), ("sac_right", 3.6), ("sac_mid", 4.2), ("throat", 4.8))}
mods = {
    "body": {"rotation": add(lambda t: [-22 * out(t) + 26 * reach(t), 0, 0]),
             "scale": lambda t, b: [1 - 0.06 * out(t) * (1 - reach(t)), 1 - 0.02 * out(t), 1 + 0.12 * out(t) * (1 - reach(t))]},
    "head": {"rotation": add(lambda t: [10 * out(t) - 12 * reach(t), 0, 0])},
    "jaw": {"rotation": add(lambda t: [4 * reach(t), 0, 0])},
}
for s, k in SIDES:
    mods[f"thigh_{s}"] = {"rotation": add(lambda t: [70 * out(t) - 40 * reach(t), 0, 0])}
    mods[f"shin_{s}"] = {"rotation": add(lambda t: [-20 * out(t) - 40 * reach(t), 0, 0])}
    mods[f"foot_{s}"] = {"rotation": add(lambda t: [70 * out(t) - 30 * reach(t), 0, 0])}
    mods[f"arm_{s}"] = {"rotation": add(lambda t, k=k: [70 * out(t) - 120 * reach(t), 0, -8 * k * out(t)])}
for n, f in jl.items():
    mods[n] = {"scale": (lambda f: lambda t, b: [1 - 0.06 * f(t), 1 + 0.12 * f(t), 1 - 0.06 * f(t)])(f)}
    if n.startswith("sac"):
        mods[n]["rotation"] = (lambda f: add(lambda t: [10 * f(t), 0, 0]))(f)
clips["leap"] = fresh(L, mods, loop="hold", steps=40)

# Land (one-shot after a long jump): the body thumps down, squashes and wobbles back up, sacs and eyes after it.
L = 0.7
thump = lambda t: math.exp(-((t - 0.08) / 0.06) ** 2)
settle = lambda t: math.exp(-max(0, t - 0.08) / 0.12) * math.cos(TAU * max(0, t - 0.08) / 0.3) if t > 0.08 else 0
dropy = lambda t: -1.4 * thump(t) + 0.4 * settle(t)
jl = {n: jiggle_once(dropy, L, f, 0.2) for n, f in (("sac_left", 3.4), ("sac_right", 3.9), ("sac_mid", 4.5), ("throat", 5.0), ("belly", 3.0))}
# Only the body and what hangs on it: an action overrides the base clip's channels, and the frog may already be
# hopping off (the walk's root offset and IK'd legs must stay its own).
mods = {
    "body": {"position": add(lambda t: [0, dropy(t), 0]), "scale": lambda t, b: [1 + 0.08 * thump(t), 1 - 0.14 * thump(t) + 0.04 * settle(t), 1 + 0.06 * thump(t)],
             "rotation": add(lambda t: [8 * thump(t) - 3 * settle(t), 0, 0])},
    "head": {"rotation": add(lambda t: [-5 * thump(t), 0, 0])},
    "eye_left": {"position": add(lambda t: [0, -0.6 * thump(t), 0])},
    "eye_right": {"position": add(lambda t: [0, -0.6 * thump(t), 0])},
}
for n, f in jl.items():
    mods[n] = {"scale": (lambda f: lambda t, b: [1 - 0.08 * f(t), 1 + 0.16 * f(t), 1 - 0.08 * f(t)])(f)}
clips["land"] = fresh(L, mods, loop=False, steps=42)

# ------------------------------------------------------------------ croak (loops while it croaks: twice in its 3 s)
L = 1.5
U = lambda t: t / L
inhale = lambda t: bump(0.18, 0.18)(U(t))
fill = lambda t: seg(U(t), 0.22, 0.42) * (1 - seg(U(t), 0.55, 0.85))
bal = jiggle(fill, L, 3.2, 0.25)
sacs_fill = lambda t: seg(U(t), 0.32, 0.52) * (1 - seg(U(t), 0.6, 0.9))
pose = {
    "throat": {"scale": lambda t: [1 + 0.9 * fill(t) - 0.6 * bal(t), 1 + 1.6 * fill(t) - 1.0 * bal(t), 1 + 0.8 * fill(t) - 0.5 * bal(t)]},
    "head": {"rotation": lambda t: [-6 * inhale(t) - 12 * fill(t), 0, 0]},
    "jaw": {"rotation": lambda t: [-2 * fill(t), 0, 0]},
    "body": {"scale": lambda t: [1 + 0.12 * inhale(t) - 0.10 * fill(t), 1 + 0.14 * inhale(t) - 0.18 * fill(t), 1 + 0.07 * inhale(t) - 0.08 * fill(t)],
             "rotation": lambda t: [-8 * inhale(t) + 4 * fill(t), 0, 0]},
    "eye_left": {"scale": lambda t: [1, 1 - 0.35 * fill(t), 1]},
    "eye_right": {"scale": lambda t: [1, 1 - 0.35 * fill(t), 1]},
}
for n, d, g in (("sac_left", 0.0, 1.0), ("sac_right", 0.04, 1.0), ("sac_mid", 0.08, 1.2)):
    pose[n] = {"scale": (lambda d, g: lambda t: [1 + 0.35 * g * sacs_fill(t - d * L), 1 + 0.55 * g * sacs_fill(t - d * L), 1 + 0.35 * g * sacs_fill(t - d * L)])(d, g)}
clips["croak"] = fresh(L, merge(pose_mods(pose), planted_limbs(L, 30, pose)), steps=45)

# ------------------------------------------------------------------ tongue and eat
# Tongue: the head dips and the eyes narrow on the target (anticipation), the jaw snaps open, the tongue lashes out
# and back, and the head bobs after it (follow-through).
L = 0.5
aim = lambda t: bump(0.06, 0.07)(t)
snap = lambda t: seg(t, 0.07, 0.11) * (1 - seg(t, 0.32, 0.44))
lash = lambda t: 0 if t < 0.09 else 13 * math.sin(math.pi * min(1, (t - 0.09) / 0.3)) ** 0.6
mods = {
    "head": {"rotation": add(lambda t: [6 * aim(t) - 16 * snap(t) + 6 * bump(0.42, 0.06)(t), 0, 0])},
    "jaw": {"rotation": add(lambda t: [34 * snap(t), 0, 0])},
    "tongue": {"scale": lambda t, b: [1, 1, 1 + lash(t)]},
    "body": {"rotation": add(lambda t: [3 * aim(t) - 5 * snap(t), 0, 0]), "position": add(lambda t: [0, 0, -0.6 * snap(t)])},
    "eye_left": {"scale": lambda t, b: [1, 1 - 0.3 * aim(t), 1]},
    "eye_right": {"scale": lambda t, b: [1, 1 - 0.3 * aim(t), 1]},
    "throat": {"scale": lambda t, b: [1 + 0.15 * snap(t), 1 + 0.3 * snap(t), 1 + 0.1 * snap(t)]},
}
clips["tongue"] = fresh(L, mods, loop=False, steps=40)

# Eat: the gulp. A frog swallows with its eyes: they press down into the head, the lump runs down the throat into the
# belly, which wobbles, and the eyes pop back up.
L = 1.0
press = lambda t: seg(t, 0.05, 0.2) * (1 - seg(t, 0.45, 0.62))
lump = lambda t: bump(0.22, 0.14)(t)
gut = lambda t: seg(t, 0.35, 0.55) * (1 - seg(t, 0.7, 1.0))
gj = jiggle_once(gut, L, 3.5, 0.25)
mods = {
    "eye_left": {"scale": lambda t, b: [1, 1 - 0.55 * press(t), 1], "position": add(lambda t: [0, -0.9 * press(t), 0])},
    "eye_right": {"scale": lambda t, b: [1, 1 - 0.55 * press(t), 1], "position": add(lambda t: [0, -0.9 * press(t), 0])},
    "throat": {"scale": lambda t, b: [1 + 0.4 * lump(t), 1 + 0.7 * lump(t), 1 + 0.3 * lump(t)]},
    "belly": {"scale": lambda t, b: [1 + 0.18 * gut(t) - 0.1 * gj(t), 1 + 0.4 * gut(t) - 0.2 * gj(t), 1 + 0.15 * gut(t)]},
    "head": {"rotation": add(lambda t: [10 * press(t) - 5 * bump(0.66, 0.08)(t), 0, 0])},
    "body": {"scale": lambda t, b: [1 + 0.03 * gut(t), 1 - 0.02 * gut(t), 1]},
}
clips["eat"] = fresh(L, mods, loop=False, steps=40)

# ------------------------------------------------------------------ idle actions (picked now and then by the game)
# Look: a quick double-take, eyes first.
L = 2.0
mods = {
    "head": {"rotation": add(lambda t: [-5 * env(L, 0.1, 0.2)(t), -22 * seg(t, 0.12, 0.3) * (1 - seg(t, 0.8, 1.0)) + 40 * seg(t, 0.9, 1.05) * (1 - seg(t, 1.5, 1.8)) * 0.5, 0])},
    "eye_left": {"rotation": add(lambda t: [0, -16 * seg(t, 0.02, 0.12) * (1 - seg(t, 0.85, 0.95)) + 12 * seg(t, 0.85, 0.95) * (1 - seg(t, 1.5, 1.8)), 0])},
    "eye_right": {"rotation": add(lambda t: [0, -16 * seg(t, 0.02, 0.12) * (1 - seg(t, 0.85, 0.95)) + 12 * seg(t, 0.85, 0.95) * (1 - seg(t, 1.5, 1.8)), 0])},
}
clips["look"] = fresh(L, mods, loop=False, steps=40)

# Sac puff: the back sacs fill one after another, overshoot and wobble empty (each its own spring).
L = 1.8
fills = {n: (lambda d: (lambda t: seg(t, 0.1 + d, 0.4 + d) * (1 - seg(t, 0.55 + d, 0.95 + d))))(d) for n, d in (("sac_left", 0.0), ("sac_right", 0.18), ("sac_mid", 0.34))}
mods = {"body": {"scale": lambda t, b: [1 - 0.08 * env(L, 0.2, 0.3)(t), 1 - 0.15 * env(L, 0.2, 0.3)(t), 1 - 0.05 * env(L, 0.2, 0.3)(t)]}}
for n, fl in fills.items():
    jj = jiggle_once(fl, L, 3.0, 0.22)
    g = 1.3 if n == "sac_mid" else 1.0
    mods[n] = {"scale": (lambda fl, jj, g: lambda t, b: [1 + g * (0.45 * fl(t) - 0.3 * jj(t)), 1 + g * (0.75 * fl(t) - 0.5 * jj(t)), 1 + g * (0.45 * fl(t) - 0.3 * jj(t))])(fl, jj, g)}
clips["sac_puff"] = fresh(L, mods, loop=False, steps=54)

# ------------------------------------------------------------------ hurt and death
L = 0.55
hit = lambda t: math.exp(-((t - 0.05) / 0.06) ** 2)
hj = jiggle_once(lambda t: -hit(t), L, 4.0, 0.2)
mods = {
    "body": {"rotation": add(lambda t: [-16 * hit(t), 0, 20 * hit(t) - 11 * hj(t)]),
             "position": add(lambda t: [0, 1.6 * bump(0.16, 0.12)(t), 0.6 * hit(t)]),
             "scale": lambda t, b: [1 + 0.24 * hit(t) - 0.12 * hj(t), 1 - 0.34 * hit(t) + 0.2 * hj(t), 1 + 0.16 * hit(t) - 0.06 * hj(t)]},
    "head": {"rotation": add(lambda t: [8 * hit(t), 0, -5 * hj(t)])},
    "eye_left": {"scale": lambda t, b: [1, 1 - 0.7 * hit(t), 1]},
    "eye_right": {"scale": lambda t, b: [1, 1 - 0.7 * hit(t), 1]},
}
for n, d in (("sac_left", 0), ("sac_right", 0.02), ("sac_mid", 0.04)):
    mods[n] = {"scale": (lambda d: lambda t, b: [1 - 0.3 * hit(t - d) + 0.15 * hj(t - d), 1 - 0.4 * hit(t - d) + 0.25 * hj(t - d), 1 - 0.3 * hit(t - d) + 0.15 * hj(t - d)])(d)}
clips["hurt"] = fresh(L, mods, loop=False, steps=33)

L = 1.3
flip = lambda t: seg(t, 0.15, 0.6)
rear = bump(0.14, 0.12)
twitch = lambda t, ph: 10 * math.sin(TAU * t / 0.16 + ph) * max(0, 1 - abs(t - 0.85) / 0.3) * flip(t)
deflate = lambda t: seg(t, 0.5, 1.2)
mods = {
    "root": {"rotation": add(lambda t: [-12 * rear(t), 0, 180 * flip(t) + 6 * bump(0.66, 0.07)(t)]),
             "position": add(lambda t: [0, 9 * flip(t) + 2.5 * math.sin(math.pi * flip(t)) - 0.6 * bump(0.64, 0.06)(t), 0])},
    "jaw": {"rotation": add(lambda t: [25 * seg(t, 0.4, 0.9), 0, 0])},
    "head": {"rotation": add(lambda t: [-15 * rear(t) + 10 * flip(t), 0, 0])},
    "eye_left": {"scale": lambda t, b: [1, 1 - 0.8 * seg(t, 0.9, 1.1), 1]},
    "eye_right": {"scale": lambda t, b: [1, 1 - 0.8 * seg(t, 0.95, 1.15), 1]},
}
for n in SACS + ("throat",):
    mods[n] = {"scale": lambda t, b: [1 - 0.4 * deflate(t), 1 - 0.6 * deflate(t), 1 - 0.4 * deflate(t)]}
for s, k in SIDES:
    ph = 0 if k > 0 else 1.7
    mods[f"thigh_{s}"] = {"rotation": add(lambda t, ph=ph: [45 * flip(t) + twitch(t, ph), 0, 0])}
    mods[f"shin_{s}"] = {"rotation": add(lambda t, ph=ph: [-70 * flip(t) - twitch(t, ph + 0.8), 0, 0])}
    mods[f"foot_{s}"] = {"rotation": add(lambda t, ph=ph: [20 * flip(t) + 0.8 * twitch(t, ph + 1.6), 0, 0])}
    mods[f"arm_{s}"] = {"rotation": add(lambda t, k=k: [-40 * flip(t), 0, -15 * k * flip(t)])}
clips["death"] = fresh(L, mods, loop="hold", steps=52)

write(M, hand_over(clips))

# ------------------------------------------------------------------ checks: planted hind feet during the hop
rig = Rig(M)
for name, length, stride in (("walk", WALK_L, WALK_STRIDE), ("hop_fast", RUN_L, RUN_STRIDE)):
    ln, tracks = rig.clip(name)
    worst = 0.0
    for s, _ in SIDES:
        pts = []
        for i in range(121):
            t = ln * i / 120
            m = rig.matrices(tracks, t)
            p = (m[f"shin_{s}"] @ np.array([*ANKLE[s], 1.0]))[:3]
            # in the world: the entity has moved forward (-z) by stride * t / length
            pts.append((t, p[1], p[2] - stride * t / ln))
        low = min(p[1] for p in pts)
        # one stance: from landing through the next take-off (it wraps over the loop's end; the entity has then
        # moved one stride on, so a foot planted across the wrap is `stride` px further back after it)
        pts = [(t, y, z) for t, y, z in pts[60:]] + [(t + ln, y, z - stride) for t, y, z in pts[1:60]]
        down = [p for p in pts if p[1] - low < 0.05]
        drift = max(p[2] for p in down) - min(p[2] for p in down)
        worst = max(worst, drift)
        print("%s %s: ankle low %.2f, down %d%% of the cycle, drifts %.2f px while down" % (name, s, low, 100 * len(down) // len(pts), drift))
    print("%s: %.2f blocks/s at speed 1" % (name, stride / 16 / length))
