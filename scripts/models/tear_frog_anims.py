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
Moods (picked by the game's mood layer): doze_in > doze, wake, perk, look_up, cower, greet, play.
Directions in the JSON: +X pitches nose-down (a hanging limb swings back), -Y turns to the creature's left.
"""
import math

import numpy as np

from animlib import TAU, add, bump, env, fresh, hand_over, sn, write
from animcheck import Rig
from clipends import pin, report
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


HAND_CORNERS = {s: np.array([[-(c["origin"][0] + i * c["size"][0]), c["origin"][1], c["origin"][2] + k * c["size"][2], 1.0]
                             for c in rig.bones[f"hand_{s}"]["cubes"] for i in (0, 1) for k in (0, 1)]).T for s, _ in SIDES}


def seg(u, a, b):
    """0 before a, 1 after b, eased in between."""
    return 0.0 if u <= a else 1.0 if u >= b else smooth((u - a) / (b - a))


def win(u, a, b):
    """0..1..0 across a..b (a sine hump), 0 outside."""
    return math.sin(math.pi * (u - a) / (b - a)) if a < u < b else 0.0


def overrides(pose, t):
    return {b: (ch.get("rotation", lambda t: (0, 0, 0))(t), ch.get("position", lambda t: (0, 0, 0))(t),
                ch.get("scale", lambda t: (1, 1, 1))(t)) for b, ch in pose.items()}


def unit(m):
    """The rotation in a matrix (its scale taken off)."""
    return m[:3, :3] / np.linalg.norm(m[:3, :3], axis=0)


def euler(m):
    """The JSON rotation [x, y, z] of a rotation matrix (for a bone with no rotation of its own in the geo)."""
    return [-math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(math.asin(max(-1.0, min(1.0, m[2, 0])))),
            math.degrees(math.atan2(m[1, 0], m[0, 0]))]


def planted_limbs(length, steps, pose, foot_off=None, hand_off=None, hand_free=None, foot_pitch=None, follow=None, ride=False):
    """IK for both hind legs (thigh + shin on X, the ankle on its rest point plus foot_off(t, side) in the root's
    frame) and both arms (X on the shoulder, the palm on its rest point plus hand_off(t, side)); the thigh and the
    shoulder slide a little for what the joints can't reach, and feet and hands lie flat on the ground whatever the
    body does, plus foot_pitch(t, side). hand_free(t, side) -> (weight, angle[, outward angle]): blend the arm toward a free swing.
    The targets move with the root's z (the hop's planting offset) and, by follow(t) 0..1, with its height (1 in
    the air: the limbs go up with the body). ride: they go with the root altogether (a spin in the air). Returns
    animlib mods for thigh, shin, foot, arm and hand bones."""
    from gaitlib import Table
    rest = rig.matrices({}, 0)
    rest_ankle = {s: (rest[f"shin_{s}"] @ np.array([*ANKLE[s], 1.0]))[:3] for s, _ in SIDES}
    rest_hand = {s: (rest[f"arm_{s}"] @ np.array([*HAND[s], 1.0]))[:3] for s, _ in SIDES}
    vals, slide = {}, {}
    guess = {s: [0.0, 0.0] for s, _ in SIDES}
    aguess = {s: [0.0] for s, _ in SIDES}
    inv_rest_body = np.linalg.inv(rest["body"])
    for i in range(steps + 1):
        t = length * i / steps
        ov = overrides(pose, t)
        mats = rig.matrices({}, t, ov)
        body, inv = mats["body"], np.linalg.inv(mats["body"])
        carry = np.array([0.0, 0.0, mats["root"][2, 3]])
        fw = follow(t) if follow else 0.0
        level = unit(mats["root"]) if ride else np.eye(3)
        base = lambda p: (mats["root"] @ np.array([*p, 1.0]))[:3] if ride else p + carry
        held = lambda p: (body @ inv_rest_body @ np.array([*p, 1.0]))[:3]

        def reach(p, off):
            g = base(p)
            return g + (held(p) - g) * fw + np.array(off)

        def short(bones, rots, pt, target):
            """What the limb misses, as the slide of its first bone in the body's frame."""
            m = body
            for b, x in zip(bones, rots):
                m = m @ rig.local(b, (x, 0, 0))
            d = inv[:3, :3] @ (target - (m @ np.array([*pt, 1.0]))[:3])
            return [-d[0], d[1], d[2]], m

        for s, _ in SIDES:
            pitch = foot_pitch(t, s) if foot_pitch else 0
            target = reach(rest_ankle[s], foot_off(t, s) if foot_off else (0, 0, 0))
            if pitch > 0:  # on its toes: the heel comes up, the toes don't dig in
                a = math.radians(pitch)
                target[1] = max(target[1], rest_ankle[s][1] * math.cos(a) + 3.0 * math.sin(a))
            legs = [f"thigh_{s}", f"shin_{s}"]
            sol = ik(rig, body, [(b, [0]) for b in legs], target, guess[s], point=ANKLE[s], limit=120)
            guess[s] = sol
            d, m = short(legs, sol, ANKLE[s], target)
            vals.setdefault(legs[0], []).append([sol[0], 0, 0])
            vals.setdefault(legs[1], []).append([sol[1], 0, 0])
            slide.setdefault(legs[0], []).append(d)
            flat = level @ rig.local("root", (pitch, 0, 0))[:3, :3]
            vals.setdefault(f"foot_{s}", []).append(euler(unit(m).T @ flat))
            htarget = reach(rest_hand[s], hand_off(t, s) if hand_off else (0, 0, 0))
            a = ik(rig, body, [(f"arm_{s}", [0])], htarget, aguess[s], point=HAND[s], limit=70)
            aguess[s] = a
            wgt, free, out_z = (*(hand_free(t, s) if hand_free else (0.0, 0.0)), 0.0)[:3]
            out_z *= wgt if s == "right" else -wgt  # swung out from its side
            # the palm, turned flat about the wrist, still has to land on its mark
            arm = body @ rig.local(f"arm_{s}", (a[0], 0, 0))
            hr = euler(unit(arm).T @ level)
            end = (arm @ rig.local(f"hand_{s}", hr) @ np.array([*HAND[s], 1.0]))[:3]
            d = inv[:3, :3] @ (htarget - end)
            ang, sl, hr = a[0] + (free - a[0]) * wgt, [v * (1 - wgt) for v in (-d[0], d[1], d[2])], [v * (1 - wgt) for v in hr]
            if out_z:  # and reached out clear of the throat
                sl = [sl[0] + (-1.3 if s == "right" else 1.3) * wgt, sl[1] + 0.8 * wgt, sl[2] - 1.0 * wgt]
            if wgt:  # leaving or meeting the ground, no finger goes through it
                low = (body @ rig.local(f"arm_{s}", (ang, 0, out_z), sl) @ rig.local(f"hand_{s}", hr) @ HAND_CORNERS[s])[1].min()
                if low < 0:
                    d = inv[:3, :3] @ np.array([0, -low, 0])
                    sl = [sl[0] - d[0], sl[1] + d[1], sl[2] + d[2]]
            vals.setdefault(f"arm_{s}", []).append([ang, 0, out_z])
            slide.setdefault(f"arm_{s}", []).append(sl)
            vals.setdefault(f"hand_{s}", []).append(hr)
    out = {}
    for ch, tabs in (("rotation", vals), ("position", slide)):
        for b, v in tabs.items():
            out.setdefault(b, {})[ch] = (lambda tab: lambda t, base: [x + y for x, y in zip(base, tab(t))])(Table(length, v))
    return out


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
def idle_pose(L, extra=None):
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
    return pose


def idle_body(L, extra=None, foot=None, steps=48):
    pose = idle_pose(L, extra)
    return fresh(L, merge(pose_mods(pose), planted_limbs(L, steps, pose, foot_off=foot)), steps=steps)


def glance(u):
    """To one side, hold, across to the other, hold, back (-1..1, loops)."""
    u %= 1.0
    return seg(u, 0.06, 0.14) - 2 * seg(u, 0.44, 0.54) + seg(u, 0.88, 0.96)


L = 4.0
IDLE_HEAD = {"head": {"rotation": lambda t: [-3 + 5 * sn(2.0, t, 1.4), 12 * glance(t / 4.0), -3 * glance(t / 4.0)]}}
clips["idle"] = idle_body(L, IDLE_HEAD)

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
             "position": add(lambda t: [0, 9.9 * flip(t) + 2.5 * math.sin(math.pi * flip(t)) - 0.6 * bump(0.64, 0.06)(t), 0])},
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

# ------------------------------------------------------------------ moods (dozing, startled, sky-watching, afraid, meeting, playing)
# Each is a set of changes on top of the main idle's first pose, held still; the ends are pinned to the clips they
# join. The throat's and belly's breath and the blinks stay with the life layer.
IDLE0 = {b: {ch: (lambda v: lambda t: v)(list(fn(0.0))) for ch, fn in chans.items()} for b, chans in idle_pose(4.0, IDLE_HEAD).items()}


def stack(pose, extra):
    """extra's channels added to the pose's (scales multiply)."""
    pose = {b: dict(ch) for b, ch in pose.items()}
    for b, ch in extra.items():
        for c, fn in ch.items():
            old = pose.setdefault(b, {}).get(c)
            pose[b][c] = fn if old is None else (lambda old, fn, m: lambda t: [x * y if m else x + y for x, y in zip(old(t), fn(t))])(old, fn, c == "scale")
    return pose


def mood(L, steps, extra, start="idle", end="idle", ease=0.2, **limbs):
    pose = stack(IDLE0, extra)
    clip = fresh(L, merge(pose_mods(pose), planted_limbs(L, steps, pose, **limbs)), loop="hold" if end == "doze" else False, steps=steps)
    return pin(clip, clips[start], clips[end], ease)


def swell(f, g=1.0):
    """A sac filled by f (0 as it rests)."""
    return {"scale": lambda t: [1 + 0.55 * g * f(t), 1 + g * f(t), 1 + 0.55 * g * f(t)]}


def eyes(w, drop=1.0, lag=0.0):
    """Eyes drawn down into the head by w(t), the way a frog shuts them; the right one `lag` seconds after."""
    return {f"eye_{s}": {"position": (lambda d: lambda t: [0, -drop * w(t - d), 0])(d), "scale": (lambda d: lambda t: [1, 1 - 0.68 * w(t - d), 1])(d)}
            for s, d in (("left", 0.0), ("right", lag))}


def curl(w, sx=0.55, back=0.7):
    """Hands drawn in under the chest by w(t) (offsets in the root's frame: the creature's left is -x there)."""
    return lambda t, s: ((sx if s == "left" else -sx) * w(t), 0, back * w(t))


# Doze (6 s): sunk on its belly like a dropped water-skin, chin down, hands tucked, eyes drawn into its head. Two
# slow breaths swell the whole back; the sacs fill after it, one after another; once an eye lifts a crack, looks, sinks.
D = 6.0
peek = lambda t: env(D, 0.3, 0.4, start=3.7, end=5.0)(t)


def doze_extra(w, live):
    br = lambda t, lag=0.0: math.sin(TAU * (live(t) - lag) / 3.0)
    pk = lambda t: peek(live(t))
    e = {
        "body": {"position": lambda t: [-IDLE0["body"]["position"](0)[0] * w(t), (-1.2 + 0.24 * br(t)) * w(t), 0.2 * w(t)],
                 "rotation": lambda t: [(1.6 + 1.0 * br(t, 0.1)) * w(t), 0, (2.5 + 1.2 * br(t, 0.3)) * w(t)],
                 "scale": lambda t: [1 + (0.05 + 0.03 * br(t)) * w(t), 1 + (-0.07 + 0.06 * br(t)) * w(t), 1 + (0.03 + 0.02 * br(t)) * w(t)]},
        "head": {"rotation": lambda t: [(8 - 2.0 * br(t, 0.25)) * w(t), 7 * w(t), (-5 + 1.2 * br(t, 0.4)) * w(t)],
                 "position": lambda t: [0, (0.05 - 0.12 * br(t, 0.2)) * w(t), 0.2 * w(t)]},
        "sac_left": {"scale": lambda t: [1 + (0.03 + 0.09 * br(t, 0.35)) * w(t), 1 + (-0.06 + 0.15 * br(t, 0.35)) * w(t), 1 + (0.03 + 0.09 * br(t, 0.35)) * w(t)]},
        "sac_right": {"scale": lambda t: [1 + (0.03 + 0.09 * br(t, 0.65)) * w(t), 1 + (-0.06 + 0.15 * br(t, 0.65)) * w(t), 1 + (0.03 + 0.09 * br(t, 0.65)) * w(t)]},
        "sac_mid": {"scale": lambda t: [1 + 0.1 * br(t, 0.95) * w(t), 1 + 0.17 * br(t, 0.95) * w(t), 1 + 0.1 * br(t, 0.95) * w(t)]},
    }
    lids = eyes(w)
    lids["eye_left"] = {"position": lambda t: [0, -1.0 * w(t) + 0.5 * pk(t), 0], "scale": lambda t: [1, 1 - 0.68 * w(t) + 0.36 * pk(t), 1],
                        "rotation": lambda t: [0, -9 * pk(t), 0]}
    return {**e, **lids}


pose = stack(IDLE0, doze_extra(lambda t: 1.0, lambda t: t))
clips["doze"] = fresh(D, merge(pose_mods(pose), planted_limbs(D, 90, pose, hand_off=curl(lambda t: 1.0))), steps=90)

# Doze in (1.7 s): a wide slow gape, hips shuffled left and right to make room, then it lets go: down it slumps, spreads,
# wobbles, and the eyes sink one after the other.
L = 1.7
gape = lambda t: seg(t, 0.12, 0.4) * (1 - seg(t, 0.62, 0.82))
hips = lambda t: math.sin(TAU * (t - 0.72) / 0.42) * env(L, 0.25, 0.3, start=0.72, end=1.2)(t)
slump = lambda t: seg(t, 0.98, 1.28) + 0.14 * bump(1.34, 0.08)(t) - 0.08 * bump(1.47, 0.09)(t)
j = {n: jiggle_once(lambda t: -1.3 * slump(t) + 0.5 * hips(t), L, f, 0.2) for n, f in (("sac_left", 3.2), ("sac_right", 3.7), ("sac_mid", 4.4))}
extra = doze_extra(slump, lambda t: 0.0)
extra.update(eyes(lambda t: max(0.55 * gape(t), seg(t, 1.12, 1.38)), lag=0.14))
more = {
    "body": {"rotation": lambda t: [-9 * gape(t), 4 * hips(t), 8 * hips(t)], "position": lambda t: [0.7 * hips(t), 0.5 * gape(t), 0]},
    "head": {"rotation": lambda t: [-15 * gape(t), 0, 5 * gape(t) - 5 * hips(t - 0.05)]},
    "jaw": {"rotation": lambda t: [27 * gape(t) + 4 * bump(1.32, 0.09)(t), 0, 0]},
    **{n: {"scale": (lambda f: lambda t: [1 - 0.07 * f(t), 1 + 0.17 * f(t), 1 - 0.07 * f(t)])(f), "rotation": lambda t: [0, 0, -7 * hips(t - 0.07)]} for n, f in j.items()},
}
step = lambda t, a, b: win(t, a, b)
clips["doze_in"] = mood(L, 68, stack(extra, more), end="doze",
                        hand_off=lambda t, s: tuple(x + y for x, y in zip(curl(lambda t: seg(t, *((0.72, 0.9) if s == "left" else (0.9, 1.08))))(t, s), (0, 0.7 * step(t, *((0.72, 0.9) if s == "left" else (0.9, 1.08))), 0))),
                        foot_off=lambda t, s: (0, 0.9 * step(t, *((0.78, 0.96) if s == "right" else (0.98, 1.16))), 0))

# Wake (1.4 s): its eyes pop out (the left first), the body jolts up after them; it pushes up tall on its arms and stretches one hind
# leg out behind it, then shakes the wobble out of its sacs.
L = 1.4
asleep = lambda t: 1 - seg(t, 0.06, 0.32) - 0.1 * bump(0.36, 0.09)(t)
jolt = lambda t: bump(0.16, 0.12)(t)
st = lambda t: seg(t, 0.36, 0.6) * (1 - seg(t, 0.78, 0.98))
sh = lambda t, lag=0.0: math.sin(TAU * (t - lag) / 0.15) * env(L, 0.2, 0.5, start=0.92 + lag, end=1.34 + 0.4 * lag)(t)
extra = doze_extra(asleep, lambda t: 0.0)
for s, d in (("left", 0.02), ("right", 0.09)):
    pop = (lambda d: lambda t: 1 - seg(t, d, d + 0.07))(d)
    boing = (lambda d: lambda t: bump(d + 0.1, 0.07)(t))(d)
    extra[f"eye_{s}"] = {"position": (lambda pop, boing: lambda t: [0, -1.0 * pop(t) + 0.45 * boing(t) - 0.6 * st(t), 0])(pop, boing),
                         "scale": (lambda pop, boing: lambda t: [1, (1 - 0.68 * pop(t) + 0.22 * boing(t)) * (1 - 0.6 * st(t)), 1])(pop, boing)}
more = {
    "body": {"rotation": lambda t: [-6 * jolt(t) - 9 * st(t), 3 * sh(t), 6 * sh(t)], "position": lambda t: [0, 0.7 * jolt(t) + 1.0 * st(t), -0.5 * st(t)],
             "scale": lambda t: [1 - 0.05 * st(t), 1 + 0.05 * st(t) + 0.06 * jolt(t), 1 + 0.08 * st(t)]},
    "head": {"rotation": lambda t: [-8 * jolt(t) - 12 * st(t), -8 * sh(t, 0.02), -7 * sh(t, 0.02)]},
    "jaw": {"rotation": lambda t: [9 * jolt(t) + 5 * st(t), 0, 0]},
    **{n: {"rotation": (lambda d: lambda t: [0, 0, 13 * sh(t, d)])(d), "scale": (lambda d: lambda t: [1 - 0.08 * jolt(t - d), 1 + 0.22 * jolt(t - d) + 0.08 * abs(sh(t, d)), 1 - 0.08 * jolt(t - d)])(d)}
       for n, d in (("sac_left", 0.05), ("sac_right", 0.08), ("sac_mid", 0.06))},
}
clips["wake"] = mood(L, 70, stack(extra, more), start="doze", hand_off=lambda t, s: tuple(x + y for x, y in zip(curl(lambda t: 1 - seg(t, 0.28, 0.42))(t, s), (0, 0.5 * step(t, 0.28, 0.42), 0))),
                     foot_off=lambda t, s: (0, 1.3 * step(t, 0.36, 0.56) + 0.9 * step(t, 0.8, 1.0) + 0.2 * st(t), 1.9 * st(t)) if s == "right" else (0, 0, 0),
                     foot_pitch=lambda t, s: 42 * st(t) if s == "right" else 0)

# Perk (0.6 s): something moved: eyes stand up out of its head, the head lifts, the throat stops dead; then it lets go.
L = 0.6
snap = lambda t, lag=0.0: seg(t, lag, 0.08 + lag) * (1 - seg(t, 0.4, 0.6)) + 0.22 * bump(0.1 + lag, 0.05)(t)
clips["perk"] = mood(L, 36, {
    "body": {"rotation": lambda t: [-8 * snap(t, 0.01), 0, 0], "position": lambda t: [0, 0.75 * snap(t, 0.01), 0], "scale": lambda t: [1 - 0.04 * snap(t), 1 + 0.06 * snap(t), 1]},
    "head": {"rotation": lambda t: [-9 * snap(t), -15 * snap(t), 5 * snap(t)], "position": lambda t: [0, 0.3 * snap(t), 0]},
    "eye_left": {"position": lambda t: [0, 0.6 * snap(t), 0], "scale": lambda t: [1, 1 + 0.2 * snap(t), 1]},
    "eye_right": {"position": lambda t: [0, 0.6 * snap(t, 0.02), 0], "scale": lambda t: [1, 1 + 0.2 * snap(t, 0.02), 1]},
    "throat": {"scale": lambda t: [1 - 0.1 * snap(t), 1 - 0.3 * snap(t), 1 - 0.1 * snap(t)]},
    "sac_left": swell(lambda t: 0.2 * snap(t, 0.04)), "sac_right": swell(lambda t: 0.2 * snap(t, 0.06)), "sac_mid": swell(lambda t: 0.26 * snap(t, 0.08)),
}, ease=0.05)

# Look up (2.5 s): it sits back on its haunches, tips its wide head to the sky and follows something across, eyes ahead
# of the head; it gulps, and comes down.
L = 2.5
up = lambda t: seg(t, 0.1, 0.5) * (1 - seg(t, 1.95, 2.35))
track = lambda t: seg(t, 0.2, 0.55) - 2 * seg(t, 0.75, 1.75) + seg(t, 1.95, 2.4)
gulp = bump(1.88, 0.12)
clips["look_up"] = mood(L, 75, {
    "body": {"rotation": lambda t: [3 * bump(0.1, 0.1)(t) - 14 * up(t), -8 * track(t - 0.1), 4 * track(t - 0.1)], "position": lambda t: [0.3 * track(t - 0.1), 0.35 * up(t), 0.5 * up(t)]},
    "head": {"rotation": lambda t: [5 * bump(0.1, 0.1)(t) - 25 * up(t) + 5 * gulp(t), -26 * track(t), 8 * track(t)]},
    "jaw": {"rotation": lambda t: [6 * up(t - 0.1) - 6 * gulp(t), 0, 0]},
    "eye_left": {"rotation": lambda t: [-8 * up(t), -14 * track(t + 0.12), 0], "position": lambda t: [0, 0.35 * up(t) - 0.9 * gulp(t), 0]},
    "eye_right": {"rotation": lambda t: [-8 * up(t), -14 * track(t + 0.12), 0], "position": lambda t: [0, 0.35 * up(t) - 0.9 * gulp(t - 0.02), 0]},
    "throat": swell(lambda t: 0.5 * gulp(t - 0.08)),
    "sac_left": swell(lambda t: 0.16 * up(t - 0.1) + 0.1 * track(t - 0.15)), "sac_right": swell(lambda t: 0.16 * up(t - 0.15) - 0.1 * track(t - 0.15)), "sac_mid": swell(lambda t: 0.2 * up(t - 0.2)),
})

# Cower (1 s loop): pressed flat, eyes squeezed into its head, sacs emptied and dimpled, shaking all over with a shallow
# fast heave under it. The shake reaches the head and sacs a moment late, so nothing trembles in step.
L = 1.0
shiver = lambda t, lag=0.0: math.sin(TAU * 10 * (t - lag)) * (0.75 + 0.25 * math.sin(TAU * (t - lag)))
heave = lambda t, lag=0.0: math.sin(TAU * 2 * (t - lag))
pose = stack(IDLE0, {
    "body": {"position": lambda t: [0.36 * shiver(t) - IDLE0["body"]["position"](0)[0], -1.25 + 0.14 * heave(t), 0.5],
             "rotation": lambda t: [3 + 0.8 * heave(t), 1.2 * shiver(t, 0.02), 1.5 * shiver(t, 0.01)],
             "scale": lambda t: [1.07 + 0.015 * heave(t), 0.88 + 0.04 * heave(t), 1.0]},
    "head": {"position": lambda t: [0.22 * shiver(t, 0.03), 0.1, 1.0], "rotation": lambda t: [9 + 1.5 * heave(t, 0.08), 0, 2.0 * shiver(t, 0.035)]},
    **{k: v for k, v in eyes(lambda t: 1.0, drop=1.15).items()},
    **{n: {"scale": (lambda d: lambda t: [0.9, 0.68 + 0.06 * heave(t, 0.1 + d), 0.9])(d), "rotation": (lambda d: lambda t: [0, 0, 4.0 * shiver(t, 0.04 + d)])(d)}
       for n, d in (("sac_left", 0.0), ("sac_right", 0.015), ("sac_mid", 0.03))},
})
clips["cower"] = fresh(L, merge(pose_mods(pose), planted_limbs(L, 60, pose, hand_off=curl(lambda t: 1.0, 0.35, 0.9))), steps=60)

# Greet (1.2 s): it heaves up on its arms, the throat balloons, and it flags one webbed hand at the other: up, a wave, a slap
# on the ground that sets its back wobbling.
L = 1.2
rise = lambda t: seg(t, 0.08, 0.3) * (1 - seg(t, 0.86, 1.08))
puff = lambda t: seg(t, 0.14, 0.38) * (1 - seg(t, 0.78, 1.0)) + 0.15 * bump(0.4, 0.08)(t)
arm = lambda t: seg(t, 0.2, 0.36) * (1 - seg(t, 0.72, 0.84))
wave = lambda t: math.sin(TAU * (t - 0.36) / 0.2) * env(L, 0.2, 0.2, start=0.36, end=0.74)(t)
slap = bump(0.88, 0.06)
j = {n: jiggle_once(lambda t: 1.2 * rise(t) - 1.2 * seg(t, 0.82, 0.86) + 1.2 * seg(t, 0.9, 1.05), L, f, 0.2) for n, f in (("sac_left", 3.6), ("sac_right", 4.1), ("sac_mid", 4.8))}
clips["greet"] = mood(L, 60, {
    "body": {"rotation": lambda t: [3 * bump(0.07, 0.07)(t) - 15 * rise(t) + 6 * slap(t), 0, -5 * arm(t)],
             "position": lambda t: [-0.4 * arm(t), 0.9 * rise(t) - 0.5 * slap(t), 0.2 * rise(t)],
             "scale": lambda t: [1 + 0.07 * slap(t), 1 + 0.05 * rise(t) - 0.09 * slap(t), 1]},
    "head": {"rotation": lambda t: [-3 * rise(t) + 6 * slap(t), 0, -5 * arm(t) + 2 * wave(t)]},
    "throat": {"scale": lambda t: [1 + 0.5 * puff(t), 1 + 1.0 * puff(t), 1 + 0.6 * puff(t)]},
    "eye_left": {"position": lambda t: [0, 0.35 * rise(t) - 0.7 * slap(t), 0]}, "eye_right": {"position": lambda t: [0, 0.35 * rise(t) - 0.7 * slap(t - 0.02), 0]},
    **{n: {"scale": (lambda f: lambda t: [1 - 0.1 * f(t), 1 + 0.22 * f(t), 1 - 0.1 * f(t)])(f)} for n, f in j.items()},
}, hand_off=lambda t, s: (0, 0, 0), hand_free=lambda t, s: (arm(t), -28, 112 + 24 * wave(t)) if s == "right" else (0, 0))

# Play (2 s): it hunkers and wiggles its rump, springs high, spinning right round with its legs flung out behind, splats
# down flat, bounces once and sits up again with its sacs still swinging.
L = 2.0
crouch = lambda t: seg(t, 0.05, 0.25) * (1 - seg(t, 0.6, 0.68))
wag = lambda t, lag=0.0: math.sin(TAU * (t - lag) / 0.18) * env(L, 0.2, 0.25, start=0.2 + lag, end=0.62 + lag)(t)
para = lambda t, a, b: 4 * (t - a) * (b - t) / (b - a) ** 2 if a < t < b else 0.0
hopy = lambda t: 7.0 * para(t, 0.66, 1.16) + 1.6 * para(t, 1.32, 1.56)
fly = lambda t: win(t, 0.66, 1.16)
splat = lambda t: bump(1.22, 0.09)(t) + 0.45 * bump(1.6, 0.08)(t)
spin = lambda t: 360 * seg(t, 0.67, 1.15)
j = {n: jiggle_once(lambda t: 0.45 * hopy(t) - 1.2 * splat(t), L, f, 0.16) for n, f in (("sac_left", 3.2), ("sac_right", 3.6), ("sac_mid", 4.3))}
clips["play"] = mood(L, 100, {
    "root": {"position": lambda t: [0, hopy(t), 0], "rotation": lambda t: [0, spin(t), 0]},
    "body": {"rotation": lambda t: [5 * crouch(t) - 20 * bump(0.76, 0.14)(t) + 9 * bump(1.1, 0.1)(t), 6 * wag(t), 6 * wag(t)],
             "position": lambda t: [0, -0.8 * crouch(t) - 0.85 * splat(t), 0.4 * crouch(t)],
             "scale": lambda t: [1 + 0.05 * crouch(t) + 0.13 * splat(t) - 0.07 * fly(t), 1 - 0.09 * crouch(t) - 0.17 * splat(t) + 0.13 * fly(t), 1 + 0.06 * splat(t)]},
    "head": {"rotation": lambda t: [-6 * crouch(t) - 9 * fly(t) + 9 * splat(t), -5 * wag(t, 0.05), 5 * bump(1.75, 0.15)(t)]},
    "jaw": {"rotation": lambda t: [19 * fly(t) + 8 * splat(t), 0, 0]},
    "throat": swell(lambda t: 0.5 * bump(1.78, 0.14)(t)),
    "eye_left": {"position": lambda t: [0, -0.4 * crouch(t) + 0.6 * fly(t) - 0.9 * splat(t), 0], "scale": lambda t: [1, 1 - 0.4 * splat(t), 1]},
    "eye_right": {"position": lambda t: [0, -0.4 * crouch(t) + 0.6 * fly(t) - 0.9 * splat(t - 0.02), 0], "scale": lambda t: [1, 1 - 0.4 * splat(t - 0.02), 1]},
    **{n: {"scale": (lambda f: lambda t: [1 - 0.06 * f(t), 1 + 0.12 * f(t), 1 - 0.06 * f(t)])(f), "rotation": lambda t: [0, 0, 9 * wag(t, 0.06) + 9 * bump(1.0, 0.25)(t)]} for n, f in j.items()},
}, ride=True, follow=lambda t: seg(t, 0.68, 0.74) * (1 - seg(t, 1.1, 1.16)),
    foot_off=lambda t, s: (0, 0.5 * fly(t), 2.6 * fly(t)), foot_pitch=lambda t, s: 50 * win(t, 0.66, 1.1),
    hand_free=lambda t, s: (seg(t, 0.68, 0.78) * (1 - seg(t, 1.06, 1.15)), -55))

write(M, hand_over(clips))
report(clips)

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
