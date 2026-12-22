#!/usr/bin/env python3
"""The Ingestor's clips (a Brewer grown huge on dragon's breath: a translucent sac three blocks tall on four stubby
end-stone legs, its liquid churning with breath, a four-lipped mouth on top, two chorus buds and tiny dim eyes).
Every clip is written here; scripts/models/ingestor.py makes the model only (run it first, then this).

Personality: enormous, slow and content, an elephant made of jelly. Everything it does is heavy and everything on it
wobbles after: a footfall sends a squash up the sac and a slop through the brew, the lips and buds flapping last. It
breathes slowly, swallows with its whole body, and when it walks (rarely: it stays where it grew) it lumbers, three
feet always down, its weight rolling over the planted ones. Its face is on the front of the sac: two hooded eyes that
squash shut (eyes()) and a gauge whose needle jumps with every jolt (gauge()).

Usage: python3 scripts/models/ingestor_anims.py
"""
import math

import numpy as np

from animcheck import Rig
from animlib import hand_over, write
from posekit import TAU, arrive, check_loop, clamp, clip, merge, pos, rot, scl, settle, ss, sst, window

M = "ingestor"
SHIN = 10.0  # from a leg's pivot (13 px up) to its ankle (3 px up): each leg is one thick column on a flat foot
LEGS = {"leg_front_right": (-13, -13), "leg_front_left": (13, -13), "leg_back_right": (-13, 13), "leg_back_left": (13, 13)}
LIPS = ("lip_front", "lip_back", "lip_right", "lip_left")
OPEN = 62.0  # degrees a lip folds back when the mouth is fully open
SWIRLS = ("swirl_1", "swirl_2", "swirl_3")


def leg(p, name, fwd, lift=0.0, side=0.0, toe=0.0):
    """A column whose foot is `fwd` px ahead of (and `side` px out from) its rest spot and `lift` px up: it leans about
    its hip and sinks into the sac by what the lean would raise the ankle, and the ankle bends back by as much, so a
    grounded foot stays flat on the ground. toe: degrees the lifted foot's toes hang."""
    a = math.asin(clamp(fwd / SHIN, -0.9, 0.9))
    b = math.asin(clamp(side / SHIN, -0.9, 0.9))
    rot(p, name, -math.degrees(a), 0, math.degrees(b))
    pos(p, name, 0, -SHIN * (1 - math.cos(a) * math.cos(b)) + lift, 0)
    rot(p, name.replace("leg", "foot"), math.degrees(a) + toe, 0, -math.degrees(b))


def planted(p):
    for name in LEGS:
        leg(p, name, 0.0)


def lips(p, o, wob=0.0, t=0.0):
    """The mouth open by o (0 shut, 1 wide, below 0 pursed); wob adds a loose flap, each lip on its own beat (a 5 Hz flutter: every loop here is a whole number of 0.2 s)."""
    for i, (name, sgn, axis) in enumerate((("lip_front", 1, 0), ("lip_back", -1, 0), ("lip_right", -1, 2), ("lip_left", 1, 2))):
        v = [0.0, 0.0, 0.0]
        v[axis] = sgn * (OPEN * o + wob * (0.6 + 0.4 * math.sin(TAU * 5.0 * t + i * 1.7)))
        rot(p, name, *v)


def sac(p, squash=0.0, lean_x=0.0, lean_z=0.0, slop_x=0.0, slop_z=0.0, lift=0.0):
    """The sac: squashed by `squash` (+ wider and lower, - taller), leaned, the brew inside tipped by slop and lifted."""
    scl(p, "body", 1 + 0.5 * squash, 1 - squash, 1 + 0.5 * squash)
    rot(p, "body", lean_x, 0, lean_z)
    rot(p, "liquid", slop_x, 0, slop_z)
    pos(p, "liquid", 0, lift, 0)


def churn(p, t, L, amt=1.0, turns=1):
    """The breath swirls churning round in the brew (bounded swings, so a change of clip never unwinds a spin)."""
    for i, s in enumerate(SWIRLS):
        d = 1 if i % 2 == 0 else -1
        rot(p, s, 0, d * amt * (70 + 20 * i) * math.sin(TAU * turns * t / L + i * 1.3), 0)


def buds(p, t, L, amt=1.0, perk=0.0):
    rot(p, "bud_right", -perk * 14 + amt * 11 * math.sin(TAU * t / L + 0.3), 0, amt * 8 * math.sin(TAU * t / L * 2 + 0.3))
    rot(p, "bud_left", -perk * 14 + amt * -10 * math.sin(TAU * t / L + 1.9), 0, amt * 10 * math.sin(TAU * t / L * 2 + 1.9))


def eyes(p, shut=0.0, wide=0.0):
    """Both eyes: shut 0..1 squashes them closed under their hoods, wide 0..1 opens them and lifts the hoods."""
    for side in ("right", "left"):
        scl(p, "eye_" + side, 1 + 0.12 * wide, (1 - 0.88 * shut) * (1 + 0.22 * wide), 1)
        pos(p, "lid_" + side, 0, -2.0 * shut + 1.0 * wide, 0)


def gauge(p, deg):
    """The needle, degrees from upright (+ toward the full mark, on its left)."""
    rot(p, "gauge_needle", 0, 0, deg)


# ---------------------------------------------------------------- standing
IL = 8.0


def breathe(t, L):
    """Its rest: a slow, deep breath that swells the sac and lifts the brew a beat later, the mouth easing open on the
    in-breath, the arms and buds drifting."""
    p = {}
    planted(p)
    b = math.sin(TAU * t / L)
    b_late = math.sin(TAU * t / L - 0.7)
    sac(p, -0.05 * b, 1.0 * math.sin(TAU * t / L * 2), 2.2 * math.sin(TAU * t / L), 0, 2.4 * math.sin(TAU * t / L - 1.2), 1.4 * b_late)
    pos(p, "mouth", 0, 0.9 * b_late, 0)
    lips(p, 0.14 + 0.14 * b_late, 6 * math.sin(TAU * t / L * 2), t)
    churn(p, t, L, 0.6)
    buds(p, t, L)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 9 * math.sin(TAU * t / L + s), 0, s * (4 + 9 * b_late))
    gauge(p, 14 + 20 * b_late + 3 * math.sin(TAU * t / L * 7))
    return p


def idle(t):
    return breathe(t, 4.0)


def idle_look(t):
    """Something has caught its notice: the whole sac leans slowly toward it, the brew settling a beat behind, the lips
    parting to taste the air and the buds perking up; a long pause; it rolls back to rest with a wobble."""
    p = breathe(t, IL)
    e = sst(0.8, 2.4, t) * (1 - sst(5.6, 7.0, t))
    turn = 8 * e * math.sin(TAU * (t - 0.8) / 7.0)
    rot(p, "body", -6 * e, turn, 3 * e)
    rot(p, "liquid", 3 * e, -0.5 * turn, -1.5 * e)
    wob = settle(t, 6.4, 1.0, 1.8, 5.0)
    sac(p, 0.02 * wob, 2 * wob, 0, -3 * wob, 0, 0)
    lips(p, 0.25 * e + 0.1 * window(t, 3.0, 3.3, 3.6, 4.0), 4 * e * math.sin(TAU * t / 0.7), t)
    buds(p, t, IL, 1 + e, perk=e)
    pos(p, "mouth", 0, 0.8 * e, -0.6 * e)
    eyes(p, 0.0, 0.6 * e)
    return p


def idle_swirl(t):
    """Its culture churns: the breath in the brew wheels round faster and faster and the sac bulges and ripples with it,
    then it all slows and settles."""
    p = breathe(t, IL)
    e = sst(0.8, 2.6, t) * (1 - sst(5.4, 7.2, t))
    churn(p, t, IL, 1.5 * e, 3)
    rip = e * math.sin(TAU * t / 0.9)
    scl(p, "body", 1 + 0.03 * rip, 1 - 0.02 * rip, 1 - 0.03 * rip)
    scl(p, "liquid", 1 + 0.04 * e, 1 + 0.03 * rip, 1 + 0.04 * e)
    pos(p, "culture", 0, 2.0 * e * math.sin(TAU * t / 1.8), 0)
    lips(p, 0.1 * e, 6 * rip, t)
    return p


def idle_gulp(t):
    """A slow swallow with its whole body: the lips close tight, the sac draws up tall, a gulp drops down through the
    brew and the sac slumps out wide after it, then a satisfied shudder and a puff from the mouth."""
    p = breathe(t, IL)
    close = window(t, 1.6, 2.2, 3.4, 3.8)
    draw = window(t, 2.0, 2.8, 3.0, 3.4)
    slump = window(t, 3.3, 3.6, 4.0, 5.2)
    sh = settle(t, 3.6, 1.0, 3.5, 3.5)
    lips(p, -0.2 * close + 0.35 * window(t, 5.2, 5.5, 5.7, 6.2))
    sac(p, -0.05 * draw + 0.07 * slump + 0.02 * sh, 0, 0, 3 * sh, 0, 2.2 * draw - 3.0 * slump)
    pos(p, "mouth", 0, 1.2 * draw - 1.4 * slump, 0)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 0, 0, s * (14 * draw + 6 * sh))
    buds(p, t, IL, 1 + 2 * abs(sh))
    eyes(p, 0.9 * window(t, 2.6, 2.9, 3.5, 4.0) + 0.35 * window(t, 4.0, 4.4, 5.6, 6.2))
    gauge(p, 45 * slump + 25 * sh)
    return p


def idle_stamp(t):
    """It shifts its weight off a front foot, lifts the great column and sets it down with a stamp; the jolt runs up
    the sac as a squash, through the brew as a slop and out to the lips and buds."""
    p = breathe(t, IL)
    shift = window(t, 1.0, 2.2, 3.8, 5.0)
    lift = window(t, 2.4, 2.9, 3.0, 3.35)
    p["leg_front_right"], p["foot_front_right"] = {}, {}
    leg(p, "leg_front_right", 1.0 * lift, 3.0 * lift, toe=12.0 * lift)
    hit = settle(t, 3.35, 1.0, 2.6, 4.0)
    sac(p, 0.05 * max(0.0, hit) - 0.02 * hit, -2 * shift, 2.5 * shift, -5 * hit, 4 * hit, 0)  # weight back and left, off the lifted front right
    pos(p, "body", 1.0 * shift, -0.6 * max(0.0, hit), 0.5 * shift)
    lips(p, 0.05, 10 * settle(t, 3.45, 1.0, 3.0, 4.0), t)
    buds(p, t, IL, 1 + 3 * abs(settle(t, 3.5, 1.0, 3.0, 4.0)))
    gauge(p, 40 * hit)
    return p


def idle_yawn(t):
    """A yawn: the mouth gapes wider and wider, the lips curling right back, the sac stretching up tall and the buds
    stretching out; it holds; then snaps shut with a smack that wobbles the whole sac."""
    p = breathe(t, IL)
    g = sst(1.0, 3.4, t) * (1 - sst(4.4, 4.6, t))
    smack = settle(t, 4.6, 1.0, 3.2, 3.5)
    lips(p, 1.25 * g - 0.1 * max(0.0, smack), 5 * smack, t)
    sac(p, -0.06 * g + 0.05 * smack, -4 * g, 0, 4 * smack, 0, 1.5 * g)
    pos(p, "mouth", 0, 2.0 * g, 0)
    buds(p, t, IL, 1 + 2 * abs(smack), perk=-1.5 * g)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -10 * g, 0, s * 20 * g)
    eyes(p, 0.9 * window(t, 1.6, 2.6, 4.5, 4.9))
    gauge(p, 30 * smack - 25 * g)
    return p


# ---------------------------------------------------------------- locomotion
def foot(u, step, duty, lift):
    u %= 1.0
    if u < duty:
        return step / 2 - step * u / duty, 0.0
    v = (u - duty) / (1 - duty)
    e = v * v * (3 - 2 * v)
    return -step / 2 + step * e, lift * math.sin(math.pi * v)


WALK = dict(T=2.4, step=5.0, duty=0.75, lift=2.4)
PHASE = {"leg_back_left": 0.0, "leg_front_left": 0.25, "leg_back_right": 0.5, "leg_front_right": 0.75}


def nominal(g):
    return g["step"] / (g["duty"] * g["T"]) / 16.0


def walk(t):
    """Its lumber: a slow four-beat walk (back left, front left, back right, front right), three feet always down. The
    sac rolls its weight away from each lifting foot, dips as it lands, and everything loose follows late."""
    T, step, duty, lift = WALK["T"], WALK["step"], WALK["duty"], WALK["lift"]
    p = {}

    def state(tt):
        u = tt / T
        lx = lz = dip = 0.0
        for name, ph in PHASE.items():
            uu = (u - ph) % 1.0
            x, z = LEGS[name]
            if uu >= duty:
                w = math.sin(math.pi * (uu - duty) / (1 - duty))
                lx -= x * w  # weight rolls away from the lifting foot, over the three down
                lz -= z * w
            dip += math.exp(-(((uu + 0.5) % 1.0 - 0.5) - 0.03) ** 2 / 0.0015)
        return lx / 13.0, lz / 13.0, dip

    u = t / T
    for name, ph in PHASE.items():
        f, l = foot(u - ph, step, duty, lift)
        leg(p, name, f, l, toe=9.0 * l / lift)
    lx, lz, dip = state(t)
    pos(p, "body", 1.2 * lx, -0.8 * dip, 0.6 * lz)
    rot(p, "body", -2.5 * lz, 0, 4.0 * lx)  # leans with its weight, over the planted feet
    lx2, lz2, dip2 = state(t - 0.18)
    lx3, lz3, dip3 = state(t - 0.32)
    scl(p, "body", 1 + 0.035 * dip2, 1 - 0.06 * dip2, 1 + 0.035 * dip2)
    rot(p, "liquid", 5 * lz2, 0, -6.0 * lx2)  # the brew stays level a beat: tipped against the lean
    pos(p, "liquid", 0, -0.6 * dip2, 0)
    lips(p, 0.05, 8 * dip3, t)
    rot(p, "mouth", -1.5 * lz3, 0, 2 * lx3)
    rot(p, "bud_right", 10 * dip3, 0, 0)
    rot(p, "bud_left", -8 * dip3, 0, 6 * dip3)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 0, 0, s * (4 + 6 * dip2))
    churn(p, t, T, 0.8)
    gauge(p, 26 * math.sin(TAU * t / T * 4 - 0.6))
    return p


# ---------------------------------------------------------------- states and one-shots
def cultivate(t):
    """Cultivating a seed (a 3 s loop): the culture is worked over and over; the brew heaves in two great pulses, the
    breath swirls race, the mouth works and the buds bob in time."""
    L = 3.0
    p = {}
    planted(p)
    pulse = math.sin(TAU * t / (L / 2))
    sac(p, -0.03 * pulse, 0, 1.0 * math.sin(TAU * t / L), 0, 1.5 * math.sin(TAU * t / L - 0.8), 1.2 * math.sin(TAU * t / (L / 2) - 0.8))
    scl(p, "liquid", 1 + 0.02 * pulse, 1 + 0.04 * math.sin(TAU * t / (L / 2) - 0.5), 1 + 0.02 * pulse)
    churn(p, t, L, 1.4, 2)
    pos(p, "culture", 0, 1.5 * math.sin(TAU * t / L), 0)
    rot(p, "culture", 0, 40 * math.sin(TAU * t / L), 0)
    lips(p, 0.15 + 0.12 * math.sin(TAU * t / (L / 2) - 1.0), 4 * pulse, t)
    buds(p, t, L / 2, 1.6)
    gauge(p, 25 + 22 * pulse)
    return p


def feed(t):
    """Fed: the mouth rises and gapes to take it, closes over it, the sac draws up and then slumps as the morsel drops
    down through the brew, a wobble running out after."""
    p = {}
    o = sst(0.0, 0.35, t) * (1 - sst(0.75, 0.95, t)) - 0.08 * window(t, 0.9, 1.0, 1.2, 1.5)
    lips(p, o, 6 * settle(t, 0.95, 1.0, 3.0, 4.0), t)
    rise = window(t, 0.0, 0.35, 0.7, 0.95)
    pos(p, "mouth", 0, 2.2 * rise - 2.2 * window(t, 0.95, 1.1, 1.2, 1.6), 0)
    sw = window(t, 0.95, 1.1, 1.2, 1.6)
    wob = settle(t, 1.1, 1.0, 2.6, 3.5)
    sac(p, -0.04 * rise + 0.07 * sw + 0.03 * wob, -3 * rise, 0, 4 * wob, 0, 2.8 * sw)
    rot(p, "bud_right", -16 * rise + 10 * wob, 0, 0)
    rot(p, "bud_left", -14 * rise - 8 * wob, 0, 0)
    eyes(p, 0.8 * sw, 0.7 * rise)
    gauge(p, 50 * sw + 25 * wob)
    return p


def give(t):
    """Gives up what it grew: a heave from below pushes the brew up, the mouth opens and offers it, then closes."""
    p = {}
    heave = window(t, 0.0, 0.35, 0.45, 0.7)
    up = window(t, 0.3, 0.6, 0.7, 1.1)
    lips(p, 0.85 * up, 5 * settle(t, 0.7, 1.0, 3.0, 4.0), t)
    sac(p, 0.05 * heave - 0.06 * up, 0, 0, 0, 0, 3.0 * up)
    pos(p, "mouth", 0, 1.6 * up, 0)
    pos(p, "culture", 0, 4.0 * up, 0)
    eyes(p, 0.7 * heave)
    gauge(p, -30 * up)
    return p


def pour(t):
    """Pours its stock out: it braces its front legs, tips its whole sac forward until the mouth points at the ground,
    the brew sliding forward and down inside, holds while it empties, and rocks back with a slop."""
    p = {}
    tip = sst(0.0, 0.45, t) * (1 - sst(1.1, 1.6, t))
    back = settle(t, 1.5, 1.0, 1.8, 4.0)
    for name, (x, z) in LEGS.items():
        leg(p, name, (2.5 if z < 0 else 0.0) * tip, 0.0)  # the front feet brace forward
    rot(p, "body", 24 * tip - 4 * back, 0, 0)
    pos(p, "body", 0, -1.2 * tip, -1.5 * tip)
    rot(p, "liquid", -8 * tip + 6 * back, 0, 0)
    pos(p, "liquid", 0, -5.5 * sst(0.4, 1.1, t) * (1 - sst(1.1, 1.6, t)), -1.5 * tip)
    lips(p, 1.0 * tip, 4 * back, t)
    gauge(p, -45 * tip + 30 * back)
    return p


def hurt(t):
    """Hit: the sac squashes in and bounces back, wobbling, the brew sloshing a beat behind and the mouth gasping."""
    p = {}
    h = settle(t, 0.0, 1.0, 3.4, 6.0)
    sac(p, 0.17 * h, -9 * h, 4 * h, 14 * settle(t, 0.05, 1.0, 3.0, 6.0), 0, 0)
    lips(p, 0.75 * max(0.0, h))
    eyes(p, 0.85 * max(0.0, 1 - t / 0.3) ** 0.5 if t < 0.3 else 0.0)
    gauge(p, 60 * h)
    return p


def death(t):
    """Death (held): it sags; the columns buckle outward one pair then the other, the sac slumping lower and wider, the
    brew draining down out of it; the mouth gapes and the buds droop."""
    p = {}
    k1, k2 = sst(0.3, 1.2, t), sst(0.9, 1.8, t)
    for name, (x, z) in LEGS.items():
        k = k1 if z < 0 else k2
        fold(p, name, 0.28 * k, 48 * k, (24 * k * (1 if z < 0 else -1), -40 * k))  # grounded at every angle
    slump = arrive(t, 0.4, 2.2, 0.06, 1.5, 5.0)
    pos(p, "body", 0, -6.5 * slump, 0)
    scl(p, "body", 1 + 0.24 * slump, 1 - 0.55 * slump, 1 + 0.24 * slump)
    pos(p, "liquid", 0, -6 * sst(0.4, 2.4, t), 0)
    scl(p, "liquid", 1, max(0.3, 1 - 0.7 * sst(0.4, 2.4, t)), 1)
    lips(p, 0.9 * sst(0.2, 0.8, t) + 0.2 * sst(1.6, 2.6, t))
    for nm in ("arm_right", "arm_left", "bud_right", "bud_left"):
        rot(p, nm, 30 * sst(0.8, 2.2, t), 0, 0)
    eyes(p, sst(1.2, 2.2, t))
    gauge(p, -60 * sst(0.4, 2.4, t))
    return p


# ---------------------------------------------------------------- moods
# Every one-shot is the main idle's first pose plus a gesture that starts and ends at nothing, so it hands back cleanly.
RIG = Rig(M)
REST = idle(0.0)
SINK = 11.2  # how far the sac comes down to lie on the ground
FRONT, BACK = ("leg_front_right", "leg_front_left"), ("leg_back_right", "leg_back_left")
DL = 5.0


def corners(name):
    return np.array([[-(c["origin"][0] + c["size"][0] * i), c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * k, 1.0]
                     for c in RIG.bones[name]["cubes"] for i in (0, 1) for j in (0, 1) for k in (0, 1)]).T


FEET = {n: n.replace("leg", "foot") for n in LEGS}
CORNERS = {n: corners(n) for b in FEET.items() for n in b}


def fold(p, name, k, splay=0.0, ankle=(0.0, 0.0)):
    """A leg folded out from under the sac by k (0 standing, 1 lying flat, the front pair stretched forward with its
    toes up and the back pair behind), splayed out by `splay` degrees, the ankle bent by (pitch, outward roll); its
    lowest corner always rests on the ground."""
    x, z = LEGS[name]
    out = -1 if x > 0 else 1
    r, f = [(-84 if z < 0 else 84) * k, 0, out * splay], [ankle[0], 0, out * ankle[1]]
    m = RIG.local(name, r)
    low = min((m @ CORNERS[name])[1].min(), (m @ RIG.local(FEET[name], f) @ CORNERS[FEET[name]])[1].min())
    p[name] = {"rotation": r, "position": [(1 if x > 0 else -1) * -2.0 * k, -low, (-2.5 if z < 0 else 2.5) * k]}
    p[FEET[name]] = {"rotation": f}


def lie(p, kf, kb):
    """The front of the sac let down by kf and the back by kb (0..1), its legs folding out of the way."""
    for n in FRONT:
        fold(p, n, kf)
    for n in BACK:
        fold(p, n, kb)
    pos(p, "body", 0, -SINK * (kf + kb) / 2, 0)
    rot(p, "body", math.degrees(math.atan2(SINK * (kf - kb), 26)), 0, 0)


def but(p, names):
    return {b: c for b, c in p.items() if b not in names}


def asleep(t, L=DL):
    """How it lies asleep, apart from being on the ground: slumped wide, breathing slowly, everything loose hanging."""
    p = {}
    b, late = math.sin(TAU * t / L), math.sin(TAU * t / L - 0.9)
    sac(p, 0.07 - 0.065 * b, 0, 1.6 * math.sin(TAU * t / L - 0.4), 0, 2.2 * math.sin(TAU * t / L - 1.3), 1.0 * late)
    lips(p, -0.10 + 0.10 * late)
    puff = max(0.0, math.sin(TAU * t / L - 2.2)) ** 3  # each out-breath lifts the front lip and flaps it
    rot(p, "lip_front", 26 * puff + 5 * puff * math.sin(TAU * t * 5), 0, 0)
    pos(p, "mouth", 0, -0.6 + 0.7 * late, 0)
    churn(p, t, L, 0.35)
    rot(p, "bud_right", 14 + 5 * late, 0, 34 + 6 * math.sin(TAU * t / L - 1.4))
    rot(p, "bud_left", 18 + 4 * math.sin(TAU * t / L - 1.7), 0, -38 + 6 * late)
    rot(p, "arm_right", 10 + 3 * late, 0, -(30 + 6 * late))
    rot(p, "arm_left", 14 + 3 * b, 0, 34 + 6 * math.sin(TAU * t / L - 1.3))
    eyes(p, 1.0)
    gauge(p, -48 + 12 * late)
    return p


def doze(t):
    """Asleep on its belly like a sat-down elephant, front feet out before it: a huge slow breath swells it, and each
    one goes out in a puff that flaps the front lip."""
    p = asleep(t)
    lie(p, 1.0, 1.0)
    return p


def doze_in(t):
    """It yawns, its eyes grow heavy, its hind end goes down first with a bump, then it lets its front slide out and
    flops: the sac spreads, wobbles, and the lids shut."""
    w = sst(0.8, 1.95, t)
    p = merge(but(REST, CORNERS), asleep(0.0), weights=[1 - w, w])
    kb, kf = sst(0.45, 1.05, t) ** 1.3, sst(0.95, 1.5, t) ** 1.3
    lie(p, kf, kb)
    yawn = window(t, 0.05, 0.45, 0.6, 0.85)
    bump, flop = settle(t, 1.02, 1.0, 3.0, 6.0), settle(t, 1.46, 1.0, 2.6, 6.0) * (1 - sst(1.7, 2.0, t))
    sac(p, -0.07 * yawn + 0.05 * bump + 0.10 * flop, -5 * yawn, 0, -6 * bump + 7 * flop, 0, 1.5 * yawn)
    lips(p, 0.9 * yawn, 14 * bump * (1 - sst(1.4, 1.9, t)) + 16 * flop, t)
    eyes(p, 0.75 * window(t, 0.15, 0.45, 0.6, 0.9))
    rot(p, "bud_right", -14 * yawn + 24 * flop, 0, 14 * bump)
    rot(p, "bud_left", -10 * yawn + 20 * flop, 0, -16 * bump)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 0, 0, s * (24 * yawn + 20 * bump + 26 * flop))
    gauge(p, 40 * bump + 40 * flop)
    return p


def wake(t):
    """Its eyes start open; it heaves its front up, then its hind end with a grunt, stretches up as tall as it goes and
    shakes the sleep out in a wobble that runs up to the buds."""
    w = sst(0.05, 0.9, t)
    p = merge(but(REST, CORNERS), but(asleep(0.0), ("eye_right", "eye_left", "lid_right", "lid_left")), weights=[w, 1 - w])
    lie(p, 1 - sst(0.18, 0.62, t), 1 - sst(0.5, 0.95, t))
    start = window(t, 0.0, 0.07, 0.16, 0.3)
    reach = window(t, 0.8, 1.05, 1.15, 1.35)
    fade = 1 - sst(1.4, 1.6, t)
    sh = window(t, 1.1, 1.2, 1.3, 1.58)
    eyes(p, 1 - ss(0.0, 0.08, t), 0.9 * window(t, 0.03, 0.1, 0.3, 0.5))
    eyes(p, 0.8 * window(t, 0.85, 1.0, 1.15, 1.3))
    grunt = window(t, 0.42, 0.55, 0.6, 0.8)
    sac(p, -0.05 * start + 0.06 * grunt - 0.09 * reach, 0, 5 * sh * math.sin(TAU * t / 0.2),
        8 * grunt, -7 * sh * math.sin(TAU * (t - 0.05) / 0.2), 1.6 * reach)
    rot(p, "body", 0, 7 * sh * math.sin(TAU * (t - 0.03) / 0.2), 0)
    lips(p, 0.5 * reach, 13 * sh * fade, t)
    for b, s, d in (("bud_right", 1, 0.09), ("bud_left", -1, 0.11)):
        rot(p, b, -16 * start - 12 * reach, 0, 22 * window(t - 0.06, 1.1, 1.2, 1.3, 1.5) * math.sin(TAU * (t - d) / 0.2))
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 0, 0, s * (26 * reach + 14 * start + 10 * sh * math.sin(TAU * (t - 0.07) / 0.2)))
    gauge(p, 45 * start + 30 * reach + 25 * sh * math.sin(TAU * t / 0.2))
    return p


def perk(t):
    """It heard something: the sac jerks up tall, eyes wide, buds upright, the brew thrown up and still slopping while
    the rest of it holds dead still; then it lets itself down."""
    k = (ss(0.0, 0.07, t) + 0.22 * settle(t, 0.07, 1.0, 5.0, 14.0)) * (1 - sst(0.36, 0.6, t))
    p = dict(merge(REST))
    sac(p, -0.10 * k, -5 * k, 0, 7 * settle(t, 0.05, 1.0, 4.0, 6.0) * (1 - sst(0.45, 0.6, t)), 0, 1.8 * k)
    rot(p, "body", 0, 7 * k, 2 * k)
    lips(p, 0.22 * k)
    eyes(p, 0, 1.2 * k)
    rot(p, "bud_right", -26 * k, 0, -10 * k)
    rot(p, "bud_left", -22 * ss(0.02, 0.09, t) * (1 - sst(0.38, 0.6, t)), 0, 12 * k)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -8 * k, 0, s * 26 * k)
    gauge(p, 42 * k)
    return p


def look_up(t):
    """Something passes over: it sits back on its hind legs, turns its face and its mouth to the sky and follows the
    thing across from its right to its left, the brew sliding after; a blink, and it rocks forward again."""
    e = arrive(t, 0.0, 0.5, 0.10, 1.8, 5.0) * (1 - sst(1.95, 2.4, t))
    track = (-1 + 2 * sst(0.45, 1.75, t)) * sst(0.1, 0.5, t) * (1 - sst(1.95, 2.45, t))
    back = settle(t, 2.2, 1.0, 2.4, 6.0) * (1 - sst(2.35, 2.5, t))
    p = dict(merge(REST))
    sac(p, 0.05 * e, -17 * e + 3 * back, -5 * track, 9 * e, 5 * track, 0)
    rot(p, "body", 0, -17 * track, 0)
    pos(p, "body", 0, -1.6 * e, 2.2 * e)
    lips(p, 0.35 * e + 0.12 * math.sin(TAU * t / 0.8) * e, 8 * back, t)
    eyes(p, 0.95 * window(t, 1.55, 1.63, 1.66, 1.78), 0.9 * e)
    lag = (-1 + 2 * sst(0.6, 1.9, t)) * sst(0.15, 0.55, t) * (1 - sst(2.0, 2.45, t))
    rot(p, "bud_right", -20 * e, 0, -16 * lag)
    rot(p, "bud_left", -24 * e, 0, -20 * lag)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -14 * e, 0, s * 14 * e)
    gauge(p, 25 * track)
    return p


def cower(t):
    """Flat to the ground in fright: legs splayed from under it, the sac squashed down over them, lips clamped, eyes
    screwed up; it shakes, the brew and everything loose shaking out of step, and heaves two quick breaths."""
    p = {}
    shake = lambda ph=0.0: math.sin(TAU * 10 * t + ph)
    heave = math.sin(TAU * 2 * t)
    for i, n in enumerate(LEGS):
        k = 0.26 if i < 2 else 0.20
        fold(p, n, k, 58 - 5 * (i % 2), ((84 if i < 2 else -84) * k, -50))
    pos(p, "body", 0, -SINK, 0)
    sac(p, 0.22 + 0.035 * heave, 0, 0.5 * shake(0.8), 1.6 * shake(1.9), 1.4 * shake(2.6), 0.4 * heave)
    pos(p, "body", 0.5 * shake(), 0.2 * shake(1.3), 0)
    pos(p, "mouth", 0.35 * shake(1.0), -1.0, 0)
    lips(p, -0.22 + 0.03 * heave)
    rot(p, "bud_right", 48 + 4 * shake(0.5), 0, 10 + 5 * shake(2.0))
    rot(p, "bud_left", 44 + 4 * shake(1.5), 0, -12 + 5 * shake(3.0))
    rot(p, "arm_right", 0, 0, -26 + 4 * shake(1.1))
    rot(p, "arm_left", 0, 0, 26 + 4 * shake(2.3))
    eyes(p, 0.62 + 0.06 * heave)
    gauge(p, -30 + 14 * shake(0.4))
    return p


def greet(t):
    """To another of its kind: a rock back, then a deep slow bow with its eyes shut, a flutter of the lips as it comes
    up, and a smaller second nod, the buds nodding after."""
    out = 1 - sst(1.0, 1.2, t)
    back, bow, nod = window(t, 0.0, 0.14, 0.18, 0.34), window(t, 0.18, 0.42, 0.48, 0.72), window(t, 0.7, 0.86, 0.9, 1.12)
    p = dict(merge(REST))
    sac(p, -0.05 * back + 0.07 * bow - 0.04 * window(t, 0.55, 0.7, 0.72, 0.9), -8 * back + 19 * bow + 8 * nod, 0,
        -9 * window(t, 0.26, 0.5, 0.56, 0.8) - 4 * nod, 0, 0)
    pos(p, "body", 0, -1.5 * bow, -2.5 * bow - 0.8 * nod + 1.2 * back)
    lips(p, 0.45 * window(t, 0.5, 0.66, 0.78, 0.98), 13 * window(t, 0.55, 0.66, 0.85, 1.05), t)
    eyes(p, 0.9 * window(t, 0.24, 0.36, 0.56, 0.68), 0.5 * back + 0.5 * window(t, 0.62, 0.72, 0.95, 1.12))
    late = window(t, 0.28, 0.5, 0.56, 0.78)
    rot(p, "bud_right", -18 * back + 34 * late + 16 * nod, 0, 14 * settle(t, 0.6, 1.0, 3.0, 4.0) * out)
    rot(p, "bud_left", -16 * back + 30 * late + 18 * nod, 0, -16 * settle(t, 0.64, 1.0, 3.0, 4.0) * out)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -20 * bow, 0, s * (30 * window(t, 0.45, 0.62, 0.8, 1.05) - 10 * bow))
    gauge(p, 40 * bow - 25 * back + 20 * nod)
    return p


HOPS = ((0.24, 0.56, 4.5, 0, 17), (0.74, 1.18, 9.0, 17, -14), (1.32, 1.58, 4.0, -14, 0))  # start, end, height, yaw before, after


def play(t):
    """Bouncing for the joy of it: three hops, a small, a great and a small, swinging its whole self round a little on
    each; it stretches in the air with its feet dangling, lands like a dropped pudding and wobbles."""
    p = dict(merge(REST))
    squash, air, yaw, wob = 0.13 * window(t, 0.0, 0.18, 0.2, 0.27), 0.0, 0.0, 0.0
    for a, b, h, y0, y1 in HOPS:
        if a <= t:
            yaw = y0 + (y1 - y0) * ss(a, b, t)
        if a < t < b:
            u = (t - a) / (b - a)
            air = h * 4 * u * (1 - u)
        squash += -0.07 * window(t, a, a + 0.08, b - 0.12, b) + 0.017 * h * settle(t, b, 1.0, 2.3, 6.5) * (1 - sst(1.85, 2.0, t))
        wob += h / 9.0 * settle(t, b, 1.0, 3.0, 5.0)
    out = 1 - sst(1.8, 2.0, t)
    wob *= out
    up = clamp(air / 6.0)
    pos(p, "root", 0, air, 0)
    rot(p, "root", 0, yaw, 0)
    lean = 9 * math.sin(TAU * (t - 0.24) / 1.0) * window(t, 0.24, 0.5, 1.2, 1.6)
    sac(p, squash, -5 * up, lean, 9 * wob, -0.9 * lean, 1.6 * up)
    for i, n in enumerate(LEGS):
        x, z = LEGS[n]
        rot(p, n, (16 if z > 0 else -20) * up * (1 if i % 2 else 0.7), 0, (-1 if x > 0 else 1) * 9 * up)
        rot(p, FEET[n], (24 if z < 0 else 14) * up, 0, 0)
    lips(p, 0.4 * up, 16 * abs(wob), t)
    eyes(p, 0.8 * clamp(wob * 1.6), 0.8 * up)
    for b, s in (("bud_right", 1), ("bud_left", -1)):
        rot(p, b, 20 * wob + 14 * up, 0, s * 26 * settle(t, 0.6, 1.0, 2.2, 1.5) * out)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -12 * up, 0, s * (38 * up - 22 * wob))
    gauge(p, 45 * up - 45 * wob)
    return p


def main():
    clips = {
        "idle": clip(4.0, idle, fps=12),
        "idle_look": clip(IL, idle_look),
        "idle_swirl": clip(IL, idle_swirl, fps=16),
        "idle_gulp": clip(IL, idle_gulp, fps=16),
        "idle_stamp": clip(IL, idle_stamp, fps=20),
        "idle_yawn": clip(IL, idle_yawn, fps=16),
        "walk": clip(WALK["T"], walk, fps=24),
        "cultivate": clip(3.0, cultivate, fps=16),
        "feed": clip(1.8, feed, loop=False, fps=24),
        "give": clip(1.2, give, loop=False, fps=24),
        "pour": clip(1.6, pour, loop=False, fps=24),
        "hurt": clip(0.5, hurt, loop=False, fps=30),
        "death": clip(2.6, death, loop="hold", fps=20),
        "doze": clip(DL, doze, fps=16),
        "doze_in": clip(2.0, doze_in, loop="hold", fps=30),
        "wake": clip(1.6, wake, loop=False, fps=40),
        "perk": clip(0.6, perk, loop=False, fps=50),
        "look_up": clip(2.5, look_up, loop=False, fps=24),
        "cower": clip(1.0, cower, fps=50),
        "greet": clip(1.2, greet, loop=False, fps=40),
        "play": clip(2.0, play, loop=False, fps=40),
    }
    for n in ("idle", "idle_look", "idle_swirl", "idle_gulp", "idle_stamp", "idle_yawn", "walk", "cultivate", "doze", "cower"):
        check_loop(n, clips[n])
    print("  walk planted at %.2f b/s" % nominal(WALK))
    write(M, hand_over(clips))


if __name__ == "__main__":
    main()
