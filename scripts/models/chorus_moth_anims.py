#!/usr/bin/env python3
"""Chorus Moth, animation pass (model upgrade 2026-12-18): every clip of the moth, built from pose functions.

Run after chorus_moth.py (which rewrites the model and starts a fresh animation file):
  python3 scripts/models/chorus_moth_anims.py

Flight: fly (a steady flutter: fore and hind wings beat half a stroke apart, the outer parts follow through, the body
bobs up on each downstroke and the abdomen trails), drift (three beats, then a glide on raised wings, sinking a little),
hover (body upright, quick figure-of-eight beats, legs dangling), take_off and land (out of and into the rest).
Rest (on a chorus flower or an End Rod's tip): rest (wings folded back in a tent over the abdomen, legs gripping the
perch, breathing) and its idle variations rest_fan (opens the wings flat and fans them slowly), rest_groom (combs each
antenna with a foreleg), rest_sniff (feels the air with its antennae, looks about), rest_shiver (warms its wing muscles
before flight) and rest_sip (unrolls its proboscis into the flower). One-shots: startle (flashes its eye spots),
dust_puff (claps its wings, a puff of dust: a flower grew), hurt (keys no wing, so it plays over flight or rest) and
death (one wing crumples, it spins down in a spiral).

The legs of every resting clip are solved by IK (gaitlib.stand_legs over animcheck.Rig: GeckoLib's own maths), so the
feet stay gripped on the perch whatever the body does; the script prints how far any planted foot drifts.
Directions (animlib JSON): +X pitches a front bone nose-down (a back-pointing bone tip-up, a hanging limb back);
+Y turns a bone to the creature's right; +Z rolls a bone's top to the creature's left (a left wing down).
"""
import math

import numpy as np

from animlib import fresh, write
from animcheck import Rig
from gaitlib import ik, stand_legs
from posekit import TAU, arrive, merge, pose, pos, rot, scl, settle, ss, sst, window

M = "chorus_moth"
rig = Rig(M)
SIDES = (("l", 1), ("r", -1))
LEGS = [[(f"leg_{i}_{s}", [0, 1, 2]), (f"leg_{i}_{s}_foot", [0, 2])] for s, _ in SIDES for i in range(3)]
GROUND = 0.05
clips = {}


# ------------------------------------------------------------------ building blocks
def beat(ph):
    """One wingbeat, phase 0..1: +1 at the top of the stroke, -1 at the bottom. The downstroke (the power stroke)
    takes 42% of the beat, the recovery the rest; smooth at both turns."""
    ph %= 1.0
    if ph < 0.42:
        return math.cos(math.pi * ph / 0.42)
    return -math.cos(math.pi * (ph - 0.42) / 0.58)


def wing(p, s, k, up=0.0, sweep=0.0, pitch=0.0, tip=0.0, hind=False):
    """A wing raised `up` degrees (negative: lowered), swept back `sweep`, leading edge down `pitch`, its outer part
    bent up `tip` more."""
    b = f"wing_{'h' if hind else 'f'}_{s}"
    rot(p, b, pitch, -k * sweep, -k * up)
    rot(p, b + "_tip", 0, 0, -k * tip)


def antennae(p, lift=0.0, spread=0.0, curl=0.0, side=None):
    """Antennae raised `lift`, spread out `spread`, tips curled down `curl` (side: only that side)."""
    for s, k in SIDES:
        if side and s != side:
            continue
        rot(p, f"antenna_{s}", -lift, -k * spread, 0)
        rot(p, f"antenna_{s}_tip", curl, 0, 0)


def abdomen(p, curl=0.0, sway=0.0, lag=0.0, fn=None):
    """Abdomen curled down `curl` degrees over its three rings (more toward the tip), swayed `sway` to the right."""
    for i in range(3):
        c = curl if fn is None else fn(i)
        rot(p, f"abdomen_{i + 1}", -c * (0.6 + 0.3 * i), sway * (0.5 + 0.4 * i), 0)


def _tuck_angles():
    """Joint angles (IK over the rest pose) that fold each leg up under the thorax and back: the feet tucked in
    close under the body, a little behind their hips."""
    m = rig.matrices({}, 0)
    out = {}
    for leg in LEGS:
        fem = leg[0][0]
        i, s = int(fem[4]), fem[-1]
        sx = 1 if s == "l" else -1
        target = np.array([-sx * (1.6 - 0.1 * i), 1.9, 1.4 + 1.1 * i])  # bone space: left is -x
        sol = ik(rig, m["body"], leg, target, [0.0] * 5, iters=40, limit=140.0)
        out[fem] = [sol[0], sol[1], sol[2]]
        out[fem + "_foot"] = [sol[3], 0.0, sol[4]]
    return out


TUCK = _tuck_angles()


def legs_tucked(p, w):
    """Legs folded up under the body in flight (w: 0 stance .. 1 tucked)."""
    for b, v in TUCK.items():
        rot(p, b, *[x * w for x in v])


def legs_dangle(p, w, reach=0.0):
    """Legs hanging down and a little forward, ready to grip (reach: forward reach, landing)."""
    for s, k in SIDES:
        for i in range(3):
            rot(p, f"leg_{i}_{s}", -reach * (1.2 - 0.3 * i) * w, 0, k * 16 * w)
            rot(p, f"leg_{i}_{s}_foot", -reach * 0.5 * w, 0, -k * 8 * w)


def proboscis(p, w):
    rot(p, "proboscis", -48 * w, 0, 0)
    rot(p, "proboscis_tip", -132 * w, 0, 0)


def blend(a, b, w):
    return merge(a, b, weights=[1 - w, w])


# ------------------------------------------------------------------ the main poses
TENT_F = dict(up=-28, sweep=66, pitch=-6, tip=-6)
TENT_H = dict(up=-36, sweep=58, pitch=-4, tip=-8)


def tent(p, w=1.0, breathe=0.0):
    """Wings folded back in a low tent over the abdomen, the forewings covering the hindwings."""
    for s, k in SIDES:
        wing(p, s, k, **{a: v * w for a, v in TENT_F.items()})
        wing(p, s, k, hind=True, **{a: v * w for a, v in TENT_H.items()})
        if breathe:
            wing(p, s, k, up=breathe, hind=False)


def flat(p, w=1.0, up=0.0):
    """Wings held flat and spread, the eye spots on show."""
    for s, k in SIDES:
        wing(p, s, k, up=(4 + up) * w, sweep=14 * w, tip=-2 * w)
        wing(p, s, k, up=(2 + up) * w, sweep=8 * w, hind=True)


def flap(p, ph, amp=1.0, mid=0.0, sweep=0.0, w=1.0):
    """The wings at beat phase ph: hindwings half a stroke... a little behind the forewings, outer parts following
    through, a figure-of-eight sweep and the leading edge feathering with the stroke."""
    for s, k in SIDES:
        u = beat(ph)
        uh = beat(ph - 0.07)
        tip = 16 * amp * (beat(ph - 0.1) - u) * 0.5
        tiph = 14 * amp * (beat(ph - 0.17) - uh) * 0.5
        sw = 12 + sweep - 8 * math.cos(TAU * (ph - 0.2))
        wing(p, s, k, up=(10 + mid + 48 * amp * u) * w, sweep=sw * w, pitch=12 * math.sin(TAU * ph) * w, tip=tip * w)
        wing(p, s, k, up=(6 + mid + 42 * amp * uh) * w, sweep=(sw - 6) * w, pitch=8 * math.sin(TAU * (ph - 0.07)) * w,
             tip=tiph * w, hind=True)


def flight_body(p, ph, amp=1.0, w=1.0):
    """The body riding the beat: up on the downstroke, a nod, the abdomen and antennae lagging behind."""
    pos(p, "root", 0, -0.7 * amp * beat(ph - 0.15) * w, 0)
    rot(p, "body", (-4 + 3 * amp * beat(ph - 0.22)) * w, 0, 0)
    abdomen(p, fn=lambda i: (-4 + 5 * amp * beat(ph - 0.3 - 0.09 * i)) * w)
    antennae(p, lift=(-6 + 3 * amp * beat(ph - 0.35)) * w, spread=4 * w, curl=2 * amp * beat(ph - 0.45) * w)
    rot(p, "head", 2 * amp * beat(ph - 0.25) * w, 0, 0)


# ------------------------------------------------------------------ build helpers
def build(length, P, loop=True, steps=None, stand=False, legs_override=None):
    """A clip from pose function P(t). stand: legs solved by IK so the feet stay on the perch under P's root and body;
    legs_override(t) -> (weight, pose) blends chosen leg bones off the IK (a groom, a lift)."""
    steps = steps or max(16, int(round(length * 15)))
    cache = {}

    def at(t):
        key = round(t, 5)
        if key not in cache:
            cache[key] = P(t)
        return cache[key]

    keys = set()
    for i in range(steps + 1):
        for b, chans in at(length * i / steps).items():
            for ch in chans:
                keys.add((b, ch))
    mods = {}
    for b, ch in keys:
        d = [1.0] * 3 if ch == "scale" else [0.0] * 3
        mods.setdefault(b, {})[ch] = (lambda b, ch, d: lambda t, base: at(t).get(b, {}).get(ch, d))(b, ch, d)
    if stand:
        body = {}
        for b in ("root", "body"):
            for ch in ("rotation", "position", "scale"):
                if (b, ch) in keys:
                    d = (1, 1, 1) if ch == "scale" else (0, 0, 0)
                    body.setdefault(b, {})[ch] = (lambda b, ch, d: lambda t: at(t).get(b, {}).get(ch, d))(b, ch, d)
        lm = stand_legs(rig, LEGS, length, body, steps, GROUND)
        for b, ch in lm.items():
            f = ch["rotation"]
            if legs_override:
                f = (lambda f, b: lambda t, base: _ov(f(t, base), legs_override(t), b))(f, b)
            mods[b] = {"rotation": f}
    return fresh(length, mods, loop=loop, steps=steps)


def _ov(v, ov, bone):
    w, p = ov
    if w <= 0 or bone not in p:
        return v
    tgt = p[bone].get("rotation", [0, 0, 0])
    return [a + (b - a) * w for a, b in zip(v, tgt)]


# ------------------------------------------------------------------ flight
FLY_L = 0.3


def fly(t):
    p = pose()
    ph = t / FLY_L
    flap(p, ph)
    flight_body(p, ph)
    legs_tucked(p, 1)
    return p


clips["fly"] = build(FLY_L, fly, steps=24)

# Drift: three beats, then a glide on wings raised in a shallow V that rock a little; the body sinks and nods down
# during the glide and is carried up again by the next beats.
DRIFT_L = 2.4


def drift(t):
    p = pose()
    b = 1 - window(t, 0.9, 1.2, 2.1, 2.4)
    ph = t / FLY_L
    g = pose()
    wob = math.sin(TAU * (t - 0.9) / 1.5)
    for s, k in SIDES:
        wing(g, s, k, up=18 + 3 * wob * k, sweep=16, pitch=-3, tip=-3)
        wing(g, s, k, up=12 + 3 * wob * k, sweep=10, tip=-4, hind=True)
    f = pose()
    flap(f, ph)
    p = blend(g, f, b)
    flight_body(p, ph, amp=b)
    glide = 1 - b
    pos(p, "root", 0, -0.9 * math.sin(math.pi * min(1, max(0, (t - 0.9) / 1.5))), 0)
    rot(p, "root", 4 * glide, 0, 2.5 * wob * glide)
    abdomen(p, curl=-3 * glide)
    antennae(p, lift=-4 * glide, spread=3 * glide)
    legs_tucked(p, 1)
    return p


clips["drift"] = build(DRIFT_L, drift, steps=96)

# Hover: upright, quick wide beats sweeping forward and back, legs hanging ready, abdomen hanging under.
HOVER_L = 0.5


def hover(t):
    p = pose()
    ph = 2 * t / HOVER_L
    flap(p, ph, amp=1.1, mid=6, sweep=-4)
    for s, k in SIDES:  # a stronger figure of eight
        rot(p, f"wing_f_{s}", 0, -k * 8 * math.sin(TAU * ph), 0)
        rot(p, f"wing_h_{s}", 0, -k * 6 * math.sin(TAU * (ph - 0.07)), 0)
    flight_body(p, ph, amp=0.8)
    rot(p, "body", -18, 0, 0)
    rot(p, "head", 10, 0, 0)
    abdomen(p, curl=12)
    antennae(p, lift=-4, spread=6)
    legs_dangle(p, 1, reach=10)
    pos(p, "root", 0, 0.3 * math.sin(TAU * t / HOVER_L), 0)
    return p


clips["hover"] = build(HOVER_L, hover, steps=40)


# ------------------------------------------------------------------ rest and its variations
REST_L = 6.0


def rest(t, L=REST_L):
    """On the perch: folded, breathing hard enough to see from below (the abdomen pumps, the tent of the wings lifts and
    shuts with it), swaying over its grip, the head turning, antennae sweeping wide."""
    p = pose()
    br = math.sin(TAU * t / (L / 2))
    tent(p)
    for s, k in SIDES:
        wing(p, s, k, up=4 + 5 * br, sweep=-3 * br)
        wing(p, s, k, up=3 + 3.5 * math.sin(TAU * t / (L / 2) - 0.4), hind=True)
    abdomen(p, curl=3 + 6 * math.sin(TAU * t / (L / 2) - 0.5), sway=3 * math.sin(TAU * t / L))
    for i in range(3):
        scl(p, f"abdomen_{i + 1}", 1 + 0.06 * math.sin(TAU * t / (L / 2) - 0.6 * i), 1 + 0.10 * math.sin(TAU * t / (L / 2) - 0.6 * i), 1)
    scl(p, "body", 1 + 0.03 * br, 1 + 0.05 * br, 1)
    sw = math.sin(TAU * t / L)
    for s, k in SIDES:
        rot(p, f"antenna_{s}", 10 * math.sin(TAU * 2 * t / L + k), -k * (6 + 14 * sw * k), 0)
        rot(p, f"antenna_{s}_tip", 10 * math.sin(TAU * 2 * t / L + 0.2 + k), 0, 0)
    rot(p, "head", 4 * math.sin(TAU * t / L + 0.5), 14 * sw, -4 * sw)
    pos(p, "body", 0.25 * sw, 0.25 * br, 0)
    rot(p, "body", 1.5 * br, 2.5 * math.sin(TAU * t / L - 0.5), 3 * sw)
    return p


clips["rest"] = build(REST_L, rest, stand=True, steps=72)


def var(length, extra, legs_override=None, steps=None):
    """A rest variation: the rest pose with `extra(t, p)` added; as long as rest, so it starts and ends on rest's
    frame 0 (the idle goes on into rest from there)."""
    assert length == REST_L
    def P(t):
        p = rest(t % REST_L)
        extra(t, p)
        return p
    return build(length, P, loop=False, stand=True, legs_override=legs_override, steps=steps)


# Fan: the wings open out flat, fan twice slowly, close again into the tent.
def fan(t, p):
    w = window(t, 0.6, 1.5, 4.6, 5.6)
    o = pose()
    flat(o, 1, up=10 * math.sin(TAU * (t - 1.5) / 1.55) * window(t, 1.5, 2.0, 4.0, 4.6))
    c = pose()
    tent(c)
    d = merge(o, c, weights=[1, -1])  # from the tent to the open pose
    for b, chans in d.items():
        for ch, v in chans.items():
            rot(p, b, *[x * w for x in v]) if ch == "rotation" else None
    antennae(p, lift=6 * w, spread=6 * w)
    abdomen(p, curl=-4 * w)


clips["rest_fan"] = var(6.0, fan, steps=72)

# Groom: the head bows, each foreleg in turn reaches up and combs an antenna down through it, three strokes a side.
GROOM_L = 6.0


def groom_side(t, t0):
    return window(t, t0, t0 + 0.4, t0 + 2.0, t0 + 2.4)


def groom(t, p):
    rot(p, "head", 14 * max(groom_side(t, 0.4), groom_side(t, 3.0)), 0, 0)
    for s, k, t0 in (("l", 1, 0.4), ("r", -1, 3.0)):
        w = groom_side(t, t0)
        strokes = 0.5 - 0.5 * math.cos(TAU * 3 * (t - t0 - 0.4) / 1.6) if t0 + 0.4 < t < t0 + 2.0 else 0
        rot(p, f"antenna_{s}", (34 + 14 * strokes) * w, k * 18 * w, 0)
        rot(p, f"antenna_{s}_tip", 10 * strokes * w, 0, 0)
        rot(p, "body", 0, 0, k * 3 * w)


_GROOM_GUESS = {}


def groom_legs(t):
    """The grooming foreleg, by IK: its foot rides up onto the antenna's middle and strokes out along it."""
    o = pose()
    w = 0
    for s, k, t0 in (("l", 1, 0.4), ("r", -1, 3.0)):
        ws = groom_side(t, t0)
        if ws <= 0:
            continue
        strokes = 0.5 - 0.5 * math.cos(TAU * 3 * (t - t0 - 0.4) / 1.6) if t0 + 0.4 < t < t0 + 2.0 else 0
        target = np.array([-k * (0.8 - 0.1 * strokes), 4.2 - 0.6 * strokes, -4.1 - 1.1 * strokes])
        leg = LEGS[0] if s == "l" else LEGS[3]
        m = rig.matrices({}, 0, {"body": ((0, 0, k * 3 * ws), (0, 0, 0), (1, 1, 1))})
        sol = ik(rig, m["body"], leg, target, _GROOM_GUESS.get(s, [-40.0, k * 20.0, -k * 40.0, -30.0, k * 40.0]), iters=40, limit=150.0)
        _GROOM_GUESS[s] = sol
        rot(o, leg[0][0], sol[0], sol[1], sol[2])
        rot(o, leg[1][0], sol[3], 0, sol[4])
        w = ws
    return w, o


clips["rest_groom"] = var(GROOM_L, groom, legs_override=groom_legs, steps=90)


# Sniff: the antennae feel the air one after the other, the head turns to follow, the abdomen tip lifts.
def sniff(t, p):
    e = window(t, 0.2, 0.7, 3.8, 4.5)
    for s, k, ph in (("l", 1, 0.0), ("r", -1, 1.3)):
        rot(p, f"antenna_{s}", (-14 * math.sin(TAU * (t + ph) / 1.8) - 6) * e, -k * 14 * math.sin(TAU * (t + ph) / 2.2) * e, 0)
        rot(p, f"antenna_{s}_tip", 8 * math.sin(TAU * (t + ph) / 0.9) * e, 0, 0)
    rot(p, "head", -6 * e, 16 * math.sin(TAU * t / 2.25) * e, 0)
    rot(p, "body", -3 * e, 0, 0)
    abdomen(p, curl=-6 * e)


clips["rest_sniff"] = var(6.0, sniff, steps=68)


# Shiver: warming up for flight, the wings tremble fast in their fold, the thorax shudders, the abdomen pumps.
def shiver(t, p):
    e = window(t, 0.3, 0.8, 3.2, 3.8)
    tr = math.sin(TAU * t * 11)
    for s, k in SIDES:
        wing(p, s, k, up=(6 + 3 * tr) * e, sweep=-4 * e)
        wing(p, s, k, up=(4 + 3 * tr) * e, hind=True)
    scl(p, "body", 1 + 0.03 * e * abs(tr), 1 + 0.03 * e * abs(tr), 1)
    abdomen(p, curl=(4 + 4 * math.sin(TAU * t / 0.5)) * e)
    antennae(p, lift=8 * e, spread=4 * e)


clips["rest_shiver"] = var(6.0, shiver, steps=150)


# Sip: it bows to the flower, unrolls its proboscis into it, sips (the abdomen pumps), rolls it back up.
def sip(t, p):
    e = window(t, 0.3, 1.2, 4.6, 5.6)
    pr = window(t, 0.8, 1.6, 4.2, 5.0)
    rot(p, "body", 10 * e, 0, 0)
    pos(p, "body", 0, -0.3 * e, 0)
    rot(p, "head", 18 * e + 3 * math.sin(TAU * t / 0.7) * pr, 0, 0)
    proboscis(p, pr)
    rot(p, "proboscis_tip", 6 * math.sin(TAU * t / 0.7) * pr, 0, 0)
    abdomen(p, curl=(3 + 3 * math.sin(TAU * t / 0.7)) * pr)
    antennae(p, lift=-8 * e, spread=8 * e)


clips["rest_sip"] = var(6.0, sip, steps=90)


# ------------------------------------------------------------------ take off and land
TO_L = 0.6


def take_off(t):
    """Out of the tent: a crouch, the wings flung up, two quick hard beats; the legs push off and tuck. Ends on fly's
    first frame."""
    p = pose()
    up_w = ss(0.04, 0.18, t)
    if t < 0.18:
        # tent -> wings flung to the top of the stroke
        a = pose()
        tent(a)
        b = pose()
        flap(b, 0)
        p = blend(a, b, up_w)
    else:
        ph = (t - 0.18) / ((TO_L - 0.18) / 2)
        flap(p, ph, amp=1.15 - 0.15 * ss(0.3, TO_L, t))
    f = pose()
    flight_body(f, max(0.0, (t - 0.18) / ((TO_L - 0.18) / 2)))
    p = merge(p, f, weights=[1, ss(0.12, 0.4, t)])
    pos(p, "root", 0, -0.4 * window(t, 0.0, 0.1, 0.12, 0.2) + 1.6 * math.sin(math.pi * ss(0.15, TO_L, t)), 0)
    rot(p, "body", 8 * window(t, 0.0, 0.1, 0.12, 0.2) - 10 * window(t, 0.15, 0.25, 0.3, TO_L), 0, 0)
    legs_tucked(p, ss(0.2, 0.5, t))
    legs_dangle(p, window(t, 0.15, 0.25, 0.3, 0.5), reach=-10)  # a push down and back
    abdomen(p, curl=3 * (1 - ss(0.0, 0.3, t)) - 6 * settle(t, 0.18, 1, 3.0, 5))
    antennae(p, lift=-10 * window(t, 0.12, 0.22, 0.3, 0.55))
    return p


clips["take_off"] = build(TO_L, take_off, loop=False, steps=48)

LAND_L = 0.85


def land(t):
    """In from a hover: legs reaching, two beats as it sinks onto the perch, a touch-down squash, the wings swept
    back into the tent with a little overshoot, the abdomen bobbing after. Ends on rest's first frame."""
    td = 0.4  # touch-down
    p = pose()
    fold = arrive(t, td, 0.72, overshoot=0.1, freq=2.2, decay=8)
    beats = pose()
    flap(beats, 2 * t / 0.4, amp=1.0 - 0.3 * ss(0.2, td, t), mid=6)
    tentp = rest(0)
    p = blend(beats, tentp, min(1.0, fold))
    if fold > 1:  # overshoot past the tent: the wings swing a little too far back, then settle
        for s, k in SIDES:
            wing(p, s, k, sweep=(fold - 1) * 30, up=-(fold - 1) * 20)
            wing(p, s, k, sweep=(fold - 1) * 24, hind=True)
    air = 1 - ss(0.25, td, t)
    pos(p, "root", 0, 2.4 * (1 - sst(0.0, td, t)), 0)
    rot(p, "body", -16 * air + 5 * settle(t, td, 1, 2.6, 6), 0, 0)
    scl(p, "body", 1 + 0.06 * math.exp(-((t - td - 0.04) / 0.06) ** 2), 1 - 0.08 * math.exp(-((t - td - 0.04) / 0.06) ** 2), 1)
    legs_dangle(p, air, reach=12)
    abdomen(p, fn=lambda i: 10 * air + 8 * settle(t, td + 0.03 * i, 1, 2.8, 6))
    antennae(p, lift=-6 * air + 6 * settle(t, td + 0.05, 1, 2.2, 5))
    return p


clips["land"] = build(LAND_L, land, loop=False, steps=51)


# ------------------------------------------------------------------ one-shots on the action controller
def startle(t):
    """A flash: the wings snap open flat (the eye spots stare), held trembling, then fold again."""
    p = rest(0)
    w = window(t, 0.0, 0.1, 0.75, 1.2)
    o = pose()
    flat(o, 1, up=6)
    c = pose()
    tent(c)
    d = merge(o, c, weights=[1, -1])
    for b, chans in d.items():
        rot(p, b, *[x * w for x in chans["rotation"]])
    tr = math.sin(TAU * t * 9) * window(t, 0.1, 0.2, 0.6, 0.75)
    for s, k in SIDES:
        wing(p, s, k, up=2 * tr)
    antennae(p, lift=-14 * w + 4 * settle(t, 0.75, 1, 2.5, 5), spread=10 * w)
    rot(p, "body", -6 * w, 0, 0)
    abdomen(p, curl=-8 * w)
    rot(p, "head", -6 * w, 0, 0)
    return p


clips["startle"] = build(1.2, startle, loop=False, stand=True, steps=48)


def dust_puff(t):
    """Two hard claps of the wings over its back and a shudder: a puff of moth dust (the flower grew)."""
    p = rest(0)
    clap = 0.0
    for c0 in (0.1, 0.45):
        clap = max(clap, window(t, c0, c0 + 0.12, c0 + 0.16, c0 + 0.32))
    for s, k in SIDES:
        wing(p, s, k, up=(-TENT_F["up"] + 70) * clap, sweep=-40 * clap)
        wing(p, s, k, up=(-TENT_H["up"] + 56) * clap, sweep=-34 * clap, hind=True)
    shudder = math.sin(TAU * t * 10) * window(t, 0.75, 0.8, 0.9, 1.0)
    rot(p, "body", 0, 0, 2 * shudder)
    abdomen(p, fn=lambda i: 6 * clap + 4 * settle(t, 0.8 + 0.04 * i, 1, 3, 6))
    antennae(p, lift=6 * clap)
    return p


clips["dust_puff"] = build(1.0, dust_puff, loop=False, stand=True, steps=60)


def hurt(t):
    """A flinch that plays over flight or rest: no wing keyed. The body jerks back and rolls, the antennae flatten,
    the abdomen curls under; all of it springs back."""
    p = pose()
    h = math.exp(-((t - 0.06) / 0.06) ** 2)
    rot(p, "body", -10 * h + 3 * settle(t, 0.12, 1, 3, 7), 0, 0)
    rot(p, "root", 0, 0, 14 * h - 4 * settle(t, 0.12, 1, 2.5, 6))
    rot(p, "head", 10 * h, 0, 0)
    abdomen(p, fn=lambda i: 16 * math.exp(-((t - 0.08 - 0.03 * i) / 0.07) ** 2))
    antennae(p, lift=-20 * h, spread=-6 * h)
    return p


clips["hurt"] = build(0.45, hurt, loop=False, steps=27)

DEATH_L = 1.8


def death(t):
    """It loses a wing's beat: the left wing crumples up, the right one flutters weaker and weaker, and it spins down
    in a spiral, rolling over, the legs curling in. (The entity drops while it plays: ChorusMoth.travel.)"""
    p = pose()
    fade = 1 - ss(0.0, 1.4, t)
    flap(p, t / 0.28, amp=0.3 + 0.7 * fade)
    crumple = ss(0.05, 0.4, t)
    q = pose()
    wing(q, "l", 1, up=72, sweep=30, pitch=-20, tip=40)
    wing(q, "l", 1, up=60, sweep=26, tip=30, hind=True)
    # only the left wing crumples: blend its four bones to the crumpled pose
    for b in ("wing_f_l", "wing_f_l_tip", "wing_h_l", "wing_h_l_tip"):
        cur = p.get(b, {}).get("rotation", [0, 0, 0])
        p[b] = {"rotation": [x + (y - x) * crumple for x, y in zip(cur, q[b]["rotation"])]}
    limp = pose()  # the end: both wings fallen together over its back, the crumpled one still bent
    for s, k in SIDES:
        wing(limp, s, k, up=62 if s == "l" else 48, sweep=34, pitch=-10, tip=30 if s == "l" else 12)
        wing(limp, s, k, up=54 if s == "l" else 40, sweep=30, tip=20 if s == "l" else 8, hind=True)
    lw = ss(1.15, 1.7, t)
    for b, chans in limp.items():
        cur = p.get(b, {}).get("rotation", [0, 0, 0])
        p[b] = {"rotation": [x + (y - x) * lw for x, y in zip(cur, chans["rotation"])]}
    spin = sst(0.1, DEATH_L, t)
    rot(p, "root", 0, 300 * spin, 0)  # the spiral: one steady turn short of a full one, eased out (no 0-360 keyframe)
    rot(p, "body", 10 * ss(0.3, 1.2, t), 0, 50 * ss(0.2, 1.3, t))
    abdomen(p, curl=24 * ss(0.3, 1.4, t) + 6 * math.sin(TAU * t * 3) * window(t, 0.1, 0.3, 0.6, 0.9))
    antennae(p, lift=-10 * ss(0.4, 1.4, t), curl=20 * ss(0.4, 1.6, t))
    legs_tucked(p, 1 - ss(0.2, 0.8, t))
    for s, k in SIDES:  # legs curl in
        for i in range(3):
            rot(p, f"leg_{i}_{s}", 0, 0, -k * 30 * ss(0.4, 1.4, t))
            rot(p, f"leg_{i}_{s}_foot", 0, 0, k * 70 * ss(0.5, 1.5, t))
    proboscis(p, -0.2 * ss(0.6, 1.4, t))
    return p


clips["death"] = build(DEATH_L, death, loop="hold", steps=72)

write(M, clips)


# ------------------------------------------------------------------ checks
rig = Rig(M)
def feet_drift(name):
    ln, tr = rig.clip(name)
    worst = 0.0
    for leg in LEGS:
        b = leg[-1][0]
        if name == "rest_groom" and b.startswith("leg_0_"):
            continue
        pts = [rig.matrices(tr, ln * i / 60)[b] @ rig.tip(b) for i in range(61)]
        ys = [q[1] for q in pts]
        xz = [math.hypot(q[0] - pts[0][0], q[2] - pts[0][2]) for q in pts]
        worst = max(worst, max(xz), max(abs(y - GROUND) for y in ys))
    print("%-12s planted feet drift at most %.2f px" % (name, worst))


for n in ("rest", "rest_fan", "rest_groom", "rest_sniff", "rest_shiver", "rest_sip", "startle", "dust_puff"):
    feet_drift(n)
ln, tr = rig.clip("land")
m = rig.matrices(tr, ln)
print("land ends with feet at y %s" % ", ".join("%.2f" % (m[l[-1][0]] @ rig.tip(l[-1][0]))[1] for l in LEGS))
