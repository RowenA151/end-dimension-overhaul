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
death (one wing crumples, it spins down in a spiral). Moods, all on the perch and from and to rest's first pose: doze,
doze_in, wake, perk, look_up, cower, greet, play (which leaves the perch and lands on it again).

The legs of every resting clip are solved by IK (gaitlib.stand_legs over animcheck.Rig: GeckoLib's own maths), so the
feet stay gripped on the perch whatever the body does; the script prints how far any planted foot drifts.
Directions (animlib JSON): +X pitches a front bone nose-down (a back-pointing bone tip-up, a hanging limb back);
+Y turns a bone to the creature's right; +Z rolls a bone's top to the creature's left (a left wing down).
"""
import math

import numpy as np

from animlib import fresh, write
from animcheck import Rig
from clipends import pin, report
from gaitlib import Table, ik, limb_foot, rest_feet, solve_path, stand_legs
from posekit import TAU, arrive, clamp, merge, pose, pos, rot, scl, settle, ss, sst, window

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


# ------------------------------------------------------------------ moods
FEET = rest_feet(rig, LEGS, GROUND)
LEG_ID = [(i, s, k) for s, k in SIDES for i in range(3)]


def first_keys(clip):
    return {b: {ch: next(iter(fr.values()))["post"]["vector"] for ch, fr in chans.items()} for b, chans in clip["bones"].items()}


REST0 = first_keys(clips["rest"])


def mood(L, P, loop=False, fps=40, off=None, air=None, start=None, end=None):
    """A clip of pose P(t) with the feet on the perch, each at its place plus off(k, t) (px: out, up, forward); air(t) ->
    (weight, legs pose) lets them go. start/end: the clips it must leave and arrive in."""
    steps = int(round(L * fps))
    ts = [L * i / steps for i in range(steps + 1)]
    ps = [P(t) for t in ts]
    parts = lambda p, b: tuple(tuple(p.get(b, {}).get(ch, (d,) * 3)) for ch, d in (("rotation", 0.0), ("position", 0.0), ("scale", 1.0)))
    cyc = loop is True
    n = steps if cyc else steps + 1
    mats = [rig.matrices({}, 0, {b: parts(p, b) for b in ("root", "body")})["body"] for p in ps[:n]]
    legs = {}
    for q, leg in enumerate(LEGS):
        _, side, k = LEG_ID[q]
        goals = []
        for t in ts[:n]:
            o = off(q, t) if off else (0, 0, 0)
            goals.append(np.array(FEET[q][:3]) + np.array([-k * o[0], o[1], -o[2]]))
        w = [air(t)[0] if air else 0.0 for t in ts[:n]]
        if air:  # off the perch the foot is only asked to stay under its hip, so the joints run on smoothly
            home = np.linalg.inv(rig.matrices({}, 0)["body"]) @ np.array([*FEET[q][:3], 1.0])
            goals = [g + ((m @ home)[:3] - g) * min(1.0, 1.6 * x) for g, m, x in zip(goals, mats, w)]
        a, b = leg[0][0], leg[1][0]
        r0, r1 = REST0[a]["rotation"], REST0[b]["rotation"]
        sols, miss = solve_path(limb_foot(rig, leg, mats), goals, [*r0, r1[0], r1[2]], 0.004, cyclic=cyc)
        if max(m for m, x in zip(miss, w) if x < 0.02) > 0.25:
            print("  a foot misses its place by %.2f px (%s)" % (max(m for m, x in zip(miss, w) if x < 0.02), a))
        legs[a] = [list(v[:3]) for v in sols]
        legs[b] = [[v[3], 0.0, v[4]] for v in sols]
        if cyc:
            legs[a].append(legs[a][0])
            legs[b].append(legs[b][0])
    mods = {}
    for b, ch in {(b, ch) for p in ps for b, chans in p.items() for ch in chans}:
        d = [1.0] * 3 if ch == "scale" else [0.0] * 3
        mods.setdefault(b, {})[ch] = (lambda tab: lambda t, base: tab(t))(Table(L, [p.get(b, {}).get(ch, d) for p in ps]))
    for b, v in legs.items():
        if air:
            v = [_ov(x, air(t), b) for x, t in zip(v, ts)]
        mods[b] = {"rotation": (lambda tab: lambda t, base: tab(t))(Table(L, v))}
    c = fresh(L, mods, loop=loop, steps=steps)
    return c if cyc else pin(c, clips[start or "rest"], clips[end or "rest"], 0.12)


def wings_to(p, w, fn):
    """Moves the wings `w` of the way from the tent to the wing pose fn(q) sets."""
    o, c = pose(), pose()
    fn(o)
    tent(c)
    for b, chans in merge(o, c, weights=[1, -1]).items():
        rot(p, b, *[x * w for x in chans["rotation"]])


def spread(up, sweep=10, up_h=None, tip=0.0):
    def fn(o):
        for s, k in SIDES:
            wing(o, s, k, up=up, sweep=sweep, tip=tip)
            wing(o, s, k, up=up if up_h is None else up_h, sweep=sweep - 4, tip=tip, hind=True)
    return fn


DOZE_L = 5.0


def asleep(t):
    """Asleep on the perch: down on its belly, chin on it, legs slid out, the wings shut over it like a roof down to the
    perch, both antennae laid back along its sides; the abdomen fills slowly and the wings ride up and down on it."""
    b = math.sin(TAU * t / DOZE_L)
    late = lambda d: math.sin(TAU * t / DOZE_L - d)
    p = pose()
    tent(p)
    for s, k in SIDES:
        wing(p, s, k, up=-4 + 5.0 * late(0.5 + 0.15 * k), sweep=8 - 2.5 * late(0.5), pitch=-3, tip=-7 + 3 * late(1.0))
        wing(p, s, k, up=-1 + 4.0 * late(0.8), sweep=6, tip=-4, hind=True)
    pos(p, "body", 0, -1.3 + 0.28 * b, 0)
    rot(p, "body", 2 + 1.6 * late(0.4), 0, 4 + 0.8 * late(1.2))
    scl(p, "body", 1 + 0.03 * b, 1 + 0.05 * b, 1)
    rot(p, "head", 17 + 2.5 * late(0.7), -9, -7)
    abdomen(p, curl=1 + 3.0 * late(0.5), sway=-7)
    for i in range(3):
        scl(p, f"abdomen_{i + 1}", 1 + 0.05 * late(0.3 + 0.5 * i), 1 + 0.09 * late(0.3 + 0.5 * i), 1)
    dream = window(t, 2.7, 2.78, 2.84, 3.0) - 0.7 * window(t, 2.95, 3.03, 3.08, 3.3)
    antennae(p, lift=-26 + 2.0 * late(1.0), spread=66 + 3 * late(1.2), curl=8 + 3 * late(1.6), side="l")
    antennae(p, lift=-20 + 2.0 * late(1.4) + 9 * dream, spread=78 + 3 * late(1.7), curl=12 + 4 * late(2.0) + 13 * dream, side="r")
    return p


def slid(q, w):
    """The feet slid out from under it as it lies down."""
    i = LEG_ID[q][0]
    return ((0.5, 0.7, 0.55)[i] * w, 0.0, (0.75, 0.0, -0.75)[i] * w)


clips["doze"] = mood(DOZE_L, asleep, loop=True, fps=14, off=lambda q, t: slid(q, 1))


def blended(a, b, w):
    """Pose a to pose b, each bone by its own weight w(bone)."""
    out = pose()
    for bone in set(a) | set(b):
        k = w(bone)
        out.update(merge({bone: a.get(bone, {})}, {bone: b.get(bone, {})}, weights=[1 - k, k]))
    return out


def step(t, a, b):
    return math.sin(math.pi * (t - a) / (b - a)) if a < t < b else 0.0


def doze_in(t):
    """It treads round on the spot, opens its wings right out in a yawn, proboscis unrolling with it, folds them in with a
    little shake, and lets itself down, the antennae laid back last."""
    lag = {"antenna_l": 0.22, "antenna_l_tip": 0.27, "antenna_r": 0.32, "antenna_r_tip": 0.38, "head": 0.12}
    fold = lambda b: lag.get(b, 0.1 + 0.05 * int(b[-1]) if b.startswith("abdomen") else 0.05 if b.startswith("wing") else 0.0)
    p = blended(rest(0), asleep(0), lambda b: sst(0.98 + fold(b), 1.42 + fold(b), t))
    turn = math.sin(TAU * t / 0.8) * window(t, 0.0, 0.15, 0.6, 0.85)
    rot(p, "body", 0, 15 * turn, -4 * turn)
    pos(p, "body", 0.5 * turn, 0, 0)
    rot(p, "head", 0, 7 * math.sin(TAU * (t - 0.08) / 0.8) * window(t, 0.05, 0.2, 0.6, 0.9), 0)
    abdomen(p, sway=-13 * math.sin(TAU * (t - 0.1) / 0.8) * window(t, 0.08, 0.25, 0.65, 0.95))
    y = window(t, 0.42, 0.78, 0.92, 1.2)
    wings_to(p, y, spread(14 + 5 * math.sin(TAU * 7 * t) * window(t, 0.7, 0.78, 0.86, 0.94), 6, 8, 5))
    rot(p, "body", -10 * y, 0, 0)
    rot(p, "head", -13 * y, 0, 0)
    proboscis(p, 0.75 * window(t, 0.52, 0.8, 0.9, 1.12))
    antennae(p, lift=11 * y, spread=12 * y, curl=-9 * window(t, 0.5, 0.82, 0.95, 1.25))
    abdomen(p, fn=lambda i: -9 * window(t, 0.46 + 0.04 * i, 0.82, 0.92, 1.2 + 0.03 * i))
    pos(p, "body", 0, 0.5 * y - 0.35 * window(t, 1.36, 1.46, 1.48, 1.62), 0)
    wag = math.sin(TAU * 9 * t) * window(t, 1.12, 1.2, 1.28, 1.42)
    for s, k in SIDES:
        wing(p, s, k, up=5 * wag)
    return p


def tread(q, t):
    """Two steps a foot while it turns, one tripod and then the other; then the slide out."""
    i, s, k = LEG_ID[q]
    j = (i + (s == "r")) % 2
    h = step(t, 0.04 + 0.18 * j, 0.22 + 0.18 * j) + step(t, 0.42 + 0.18 * j, 0.6 + 0.18 * j)
    o = slid(q, ss(1.02, 1.45, t))
    return (o[0], 0.9 * h, o[2])


clips["doze_in"] = mood(1.9, doze_in, loop="hold", fps=36, off=tread, end="doze")


def gone(t, a, b, c, d, reach=8.0):
    """Legs off the perch between a..b and c..d, hanging."""
    p = pose()
    legs_dangle(p, 1, reach=reach)
    return window(t, a, b, c, d), p


def wake(t):
    """Woken: it goes straight up off the perch, wings flashed open, drops back, stretches with its tail end high and
    wings shivering, then combs itself straight with a shake."""
    out = 1 - sst(1.2, 1.4, t)
    p = blended(asleep(0), rest(0), lambda b: ss(0.0, 0.09 if b.startswith(("ant", "wing")) else 0.18, t))
    hop = max(0.0, math.sin(math.pi * clamp((t - 0.06) / 0.34)))
    pos(p, "root", 0, 4.6 * hop, 0)
    flash = window(t, 0.02, 0.12, 0.24, 0.46)
    wings_to(p, flash, spread(38 - 58 * ss(0.12, 0.26, t), 4, None, 8))
    rot(p, "body", -13 * window(t, 0.03, 0.14, 0.2, 0.4) + 5 * settle(t, 0.4, 1.0, 2.6, 6.0) * out, 0, 0)
    antennae(p, lift=17 * window(t, 0.02, 0.1, 0.26, 0.5), spread=10 * flash, curl=-14 * window(t, 0.06, 0.16, 0.24, 0.48))
    st = window(t, 0.5, 0.72, 0.84, 1.02)
    pos(p, "body", 0, -0.5 * st, 0.8 * st)
    rot(p, "body", 13 * st, 0, 0)
    rot(p, "head", -19 * st, 0, 0)
    abdomen(p, fn=lambda i: -13 * window(t, 0.5 + 0.03 * i, 0.74, 0.84, 1.04 + 0.03 * i) + 6 * settle(t, 0.4 + 0.03 * i, 1.0, 2.8, 6.0) * out)
    wings_to(p, 0.55 * st, spread(30 + 9 * math.sin(TAU * 11 * t), 16))
    antennae(p, lift=-13 * st, spread=13 * st)
    sh = lambda dt: window(t - dt, 0.96, 1.03, 1.1, 1.26) * math.sin(TAU * (t - dt) / 0.14) * out
    rot(p, "body", 0, 0, 8 * sh(0.0))
    rot(p, "head", 0, 6 * sh(-0.02), -9 * sh(-0.02))
    abdomen(p, sway=10 * sh(0.05))
    for s, k in SIDES:
        wing(p, s, k, up=9 * sh(0.03) * k + 5 * abs(sh(0.03)))
        antennae(p, spread=9 * sh(0.05) * k, curl=9 * sh(0.08), side=s)
    return p


clips["wake"] = mood(1.4, wake, fps=50, off=lambda q, t: slid(q, 1 - ss(0.0, 0.1, t)), air=lambda t: gone(t, 0.05, 0.14, 0.26, 0.38), start="doze")


def perk(t):
    """Both antennae whip up and spread, the wings start open a crack, it rises on its legs; still, but for the antennae's
    tips; then it sinks back."""
    let = 1 - sst(0.36, 0.6, t)
    k = (ss(0.0, 0.07, t) + 0.3 * settle(t, 0.07, 1.0, 5.0, 13.0)) * let
    late = lambda d: (ss(d, d + 0.08, t) + 0.35 * settle(t, d + 0.08, 1.0, 5.0, 11.0)) * (1 - sst(0.4, 0.6, t))
    hum = math.sin(TAU * 14 * t) * window(t, 0.14, 0.2, 0.32, 0.42)
    p = rest(0)
    pos(p, "body", 0, 0.38 * k, 0)
    rot(p, "body", -7 * k, 0, 0)
    rot(p, "head", -10 * k, -13 * k, 5 * k)
    antennae(p, lift=22 * k, spread=9 * k, curl=-16 * late(0.02) + 3 * hum, side="l")
    antennae(p, lift=16 * late(0.01), spread=17 * late(0.01), curl=-12 * late(0.035) - 3 * hum, side="r")
    for s, q in SIDES:
        wing(p, s, q, up=15 * late(0.01), sweep=-11 * late(0.01), tip=5 * late(0.03))
        wing(p, s, q, up=10 * late(0.025), sweep=-7 * late(0.025), hind=True)
    abdomen(p, fn=lambda i: -8 * late(0.02 + 0.015 * i))
    return p


clips["perk"] = mood(0.6, perk, fps=50)


def look_up(t):
    """It sits back on its hind legs, tips its face to the sky and follows something across it, antennae reaching after
    it, wings half open and ready, and comes down again."""
    e = arrive(t, 0.0, 0.5, 0.08, 1.6, 5.0) * (1 - sst(1.9, 2.42, t))
    tr = lambda q: (-1 + 2 * sst(0.45, 1.75, q)) * sst(0.1, 0.5, q) * (1 - sst(1.9, 2.4, q))
    fade = 1 - sst(2.3, 2.5, t)
    p = rest(0)
    pos(p, "body", 0, -0.2 * e, 0.6 * e)
    rot(p, "body", -14 * e, 9 * tr(t - 0.06) * fade, 5 * tr(t - 0.06) * fade)
    rot(p, "head", -25 * e, 24 * tr(t), 7 * tr(t))
    for s, k in SIDES:
        antennae(p, lift=9 * e + 5 * e * math.sin(TAU * t / 0.55 + k), spread=6 * e - 13 * k * tr(t - 0.1) * fade, curl=-9 * e + 6 * e * math.sin(TAU * t / 0.55 + k - 0.9), side=s)
        wing(p, s, k, up=17 * e + 2.5 * math.sin(TAU * t / 0.4) * e - 4 * k * tr(t - 0.12) * fade, sweep=-13 * e)
        wing(p, s, k, up=15 * e, sweep=-8 * e, hind=True)
    abdomen(p, curl=-13 * e, sway=-9 * tr(t - 0.18) * fade)
    return p


clips["look_up"] = mood(2.5, look_up, fps=24)


def cower(t):
    """Pressed flat to the perch, wings clamped down round it, face tucked under, antennae flat back, abdomen curled in;
    every part of it trembling."""
    sh = lambda ph=0.0: math.sin(TAU * 10 * t + ph)
    h = lambda ph=0.0: math.sin(TAU * 2 * t + ph)
    p = pose()
    tent(p)
    for s, k in SIDES:
        wing(p, s, k, up=-5 + 2.2 * sh(0.5 * k), sweep=10 + 1.0 * h(), pitch=-5, tip=-10 + 2 * sh(1.0 + k))
        wing(p, s, k, up=-3 + 1.8 * sh(0.9 * k + 1), sweep=8, tip=-7, hind=True)
    pos(p, "body", 0.35 * sh(), -1.25 + 0.22 * h() + 0.08 * sh(1.3), 0.5)
    rot(p, "body", 3 + 1.2 * h(0.6), 0, 1.8 * sh(0.7))
    scl(p, "body", 1.03 + 0.02 * h(), 0.94 + 0.03 * h(), 0.96)
    rot(p, "head", 29 + 2 * h(-0.5), 1.8 * sh(1.9), 0)
    pos(p, "head", 0, -0.1, 0.7)
    abdomen(p, curl=5 + 2 * h(-0.6), sway=1.6 * sh(2.2))
    antennae(p, lift=-24 + 1.5 * sh(0.4), spread=88 + 2.5 * sh(1.4), curl=9 + 3 * sh(2.2), side="l")
    antennae(p, lift=-21 + 1.5 * sh(2.0), spread=94 + 2.5 * sh(3.0), curl=11 + 3 * sh(3.7), side="r")
    return p


clips["cower"] = mood(1.0, cower, loop=True, fps=50, off=lambda q, t: slid(q, 0.4))


def greet(t):
    """To another moth: a bow with its wings thrown open flat to show the eye spots, up over its back, open again, and shut;
    the antennae reach out and stroke the air between them."""
    out = 1 - sst(1.0, 1.2, t)
    p = rest(0)
    w = window(t, 0.04, 0.2, 0.86, 1.12)
    up = lambda q: 78 * (window(q, 0.3, 0.45, 0.47, 0.62) + 0.8 * window(q, 0.66, 0.78, 0.8, 0.94))
    for s, k in SIDES:
        o = pose()
        wing(o, s, k, up=2 + up(t), sweep=2, tip=0.30 * (up(t - 0.04) - up(t)))
        wing(o, s, k, up=0 + 0.9 * up(t - 0.025), sweep=2, tip=0.3 * (up(t - 0.07) - up(t - 0.03)), hind=True)
        c = pose()
        wing(c, s, k, **TENT_F)
        wing(c, s, k, hind=True, **TENT_H)
        for b, chans in merge(o, c, weights=[1, -1]).items():
            rot(p, b, *[x * w for x in chans["rotation"]])
    bow = window(t, 0.06, 0.24, 0.3, 0.52) + 0.7 * window(t, 0.52, 0.66, 0.7, 0.9)
    pos(p, "body", 0, -0.7 * bow + 0.5 * window(t, 0.32, 0.46, 0.48, 0.62), -0.9 * bow)
    rot(p, "body", 13 * bow, 0, 0)
    rot(p, "head", 6 * bow - 9 * window(t, 0.34, 0.46, 0.5, 0.64), 0, 0)
    for s, k in SIDES:
        d = 0.05 if s == "r" else 0.0
        q = window(t - d, 0.06, 0.24, 0.9, 1.1) * out
        antennae(p, lift=-24 * q + 17 * q * math.sin(TAU * (t - d) / 0.36), spread=-5 * q, curl=-9 * q + 15 * q * math.sin(TAU * (t - d - 0.06) / 0.36), side=s)
    abdomen(p, fn=lambda i: -11 * window(t, 0.1 + 0.04 * i, 0.28, 0.34, 0.58 + 0.03 * i) - 7 * window(t, 0.56 + 0.04 * i, 0.72, 0.76, 0.98))
    return p


clips["greet"] = mood(1.2, greet, fps=50)

HOP0, HOP1, LOOP0, LOOP1 = 0.3, 1.42, 0.46, 1.16  # play: off the perch, back on it; the loop between


def play(t):
    """It crouches, springs, flies a loop the loop over its own perch with its wings held up through the top, comes down
    beating, lands with a bounce and wags itself all over."""
    out = 1 - sst(1.78, 2.0, t)
    p = rest(0)
    crouch = window(t, 0.0, 0.2, 0.24, 0.34)
    fly_w = window(t, 0.22, 0.32, 1.42, 1.62)
    u = clamp((t - LOOP0) / (LOOP1 - LOOP0))
    a = TAU * (0.25 * u + 0.75 * u * u * (3 - 2 * u))
    f = pose()
    flap(f, 0.0 + (t - 0.3) / 0.2, amp=1.1 - 0.45 * math.sin(math.pi * u), mid=6 + 12 * math.sin(math.pi * u))
    c = pose()
    tent(c)
    for b, chans in merge(f, c, weights=[1, -1]).items():
        rot(p, b, *[x * fly_w for x in chans["rotation"]])
    lift = 3.4 * window(t, HOP0, 0.5, 1.1, HOP1)
    rot(p, "root", -math.degrees(a), 0, 0)
    mid = np.array([0.0, 3.8, 0.0, 1.0])  # it turns about its own middle, round a circle over the perch
    q = rig.local("root", (-math.degrees(a), 0, 0), (0, 0, 0), (1, 1, 1)) @ mid - mid
    pos(p, "root", 0, lift + 5.0 * (1 - math.cos(a)) - float(q[1]), -5.0 * math.sin(a) - float(q[2]))
    pos(p, "body", 0, -0.9 * crouch, 0)
    rot(p, "body", 9 * crouch - 12 * window(t, 0.27, 0.38, 0.44, 0.6) - 12 * window(t, 1.08, 1.24, 1.32, 1.46), 0, 0)
    land_ = settle(t, HOP1 - 0.02, 1.0, 2.4, 6.0) * out
    pos(p, "body", 0, -0.6 * land_, 0)
    rot(p, "head", -13 * crouch - 11 * math.sin(math.pi * u), 0, 0)
    wag = lambda dt: window(t - dt, 1.5, 1.58, 1.68, 1.86) * math.sin(TAU * (t - dt) / 0.17) * out
    rot(p, "body", 0, 7 * wag(0.0), 6 * wag(0.03))
    abdomen(p, fn=lambda i: 9 * crouch - 11 * math.sin(math.pi * clamp((t - LOOP0 - 0.05 * i) / 0.75)) + 8 * settle(t, HOP1 + 0.03 * i, 1.0, 2.7, 5.5) * out)
    abdomen(p, sway=14 * wag(0.06))
    antennae(p, lift=-7 * crouch - 13 * math.sin(math.pi * u) - 8 * land_, spread=7 * fly_w, curl=9 * math.sin(math.pi * clamp((t - 0.5) / 0.75)) - 10 * settle(t, HOP1 + 0.05, 1.0, 2.4, 5.5) * out)
    for s, k in SIDES:
        antennae(p, spread=8 * wag(0.05) * k, side=s)
        wing(p, s, k, up=5 * abs(wag(0.03)))
    return p


def play_legs(t):
    p = pose()
    tk = window(t, 0.42, 0.6, 1.0, 1.2)
    legs_tucked(p, tk)
    legs_dangle(p, 1 - tk, reach=6)
    return window(t, 0.28, 0.36, 1.26, 1.4), p


clips["play"] = mood(2.0, play, fps=60, air=play_legs)
# the whole turn is over at LOOP1: from there the root stands at 0 (the same pose), so nothing has a turn to unwind
turn = clips["play"]["bones"]["root"]["rotation"]
flat_key = lambda x: {"post": {"vector": [x, 0, 0]}, "lerp_mode": "linear"}
turn = {k: v for k, v in turn.items() if float(k) < LOOP1}
turn.update({"%.4f" % LOOP1: flat_key(-360), "%.4f" % (LOOP1 + 0.0002): flat_key(0), "2.0000": flat_key(0)})
clips["play"]["bones"]["root"]["rotation"] = turn
report(clips, idle="rest")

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


for n in ("rest", "rest_fan", "rest_groom", "rest_sniff", "rest_shiver", "rest_sip", "startle", "dust_puff", "doze", "perk", "look_up", "cower", "greet"):
    feet_drift(n)
ln, tr = rig.clip("land")
m = rig.matrices(tr, ln)
print("land ends with feet at y %s" % ", ".join("%.2f" % (m[l[-1][0]] @ rig.tip(l[-1][0]))[1] for l in LEGS))
