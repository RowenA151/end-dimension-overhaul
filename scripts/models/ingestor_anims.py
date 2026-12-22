#!/usr/bin/env python3
"""The Ingestor's clips (a Brewer grown huge on dragon's breath: a translucent sac three blocks tall on four stubby
end-stone legs, its liquid churning with breath, a four-lipped mouth on top, two chorus buds and tiny dim eyes).
Every clip is written here; scripts/models/ingestor.py makes the model only (run it first, then this).

Personality: enormous, slow and content, an elephant made of jelly. Everything it does is heavy and everything on it
wobbles after: a footfall sends a squash up the sac and a slop through the brew, the lips and buds flapping last. It
breathes slowly, swallows with its whole body, and when it walks (rarely: it stays where it grew) it lumbers, three
feet always down, its weight rolling over the planted ones. Its face is on the front of the sac: two hooded eyes that
squash shut (eyes()) and a bud that throbs with every jolt (throb()).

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


def throb(p, k):
    """The breath bud on its front: k +60 swells it with a jolt of breath, -60 shrinks it as the breath goes out."""
    scl(p, "breath_bud", 1 + 0.005 * k, 1 + 0.005 * k, 1 + 0.008 * k)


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
    throb(p, 14 + 20 * b_late + 3 * math.sin(TAU * t / L * 7))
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
    throb(p, 45 * slump + 25 * sh)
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
    throb(p, 40 * hit)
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
    throb(p, 30 * smack - 25 * g)
    return p


# ---------------------------------------------------------------- locomotion
def foot(u, step, duty, lift):
    u %= 1.0
    if u < duty:
        return step / 2 - step * u / duty, 0.0
    v = (u - duty) / (1 - duty)
    e = v * v * (3 - 2 * v)
    return -step / 2 + step * e, lift * math.sin(math.pi * v)


WALK = dict(T=2.4, step=7.5, duty=0.7, lift=4.2)
PHASE = {"leg_back_left": 0.0, "leg_front_left": 0.25, "leg_back_right": 0.5, "leg_front_right": 0.75}


def nominal(g):
    return g["step"] / (g["duty"] * g["T"]) / 16.0


def walk(t):
    """Its lumber: a slow four-beat walk (back left, front left, back right, front right), three feet down nearly always. The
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
        leg(p, name, f, l, toe=16.0 * l / lift)
    lx, lz, dip = state(t)
    pos(p, "body", 2.2 * lx, -1.0 * dip, 1.0 * lz)
    rot(p, "body", -4.5 * lz, 3.0 * math.sin(TAU * u - 1.1), 8.0 * lx)  # leans with its weight, over the planted feet
    lx2, lz2, dip2 = state(t - 0.18)
    lx3, lz3, dip3 = state(t - 0.32)
    scl(p, "body", 1 + 0.05 * dip2, 1 - 0.09 * dip2, 1 + 0.05 * dip2)
    rot(p, "liquid", 8 * lz2, 0, -12.0 * lx2)  # the brew stays level a beat: tipped against the lean
    pos(p, "liquid", 0, -0.6 * dip2 + 0.9 * dip3, 0)
    lips(p, 0.05 + 0.12 * dip3, 9 * dip3, t)
    rot(p, "mouth", -4 * lz3, 0, 6 * lx3)
    rot(p, "bud_right", 20 * dip3, 0, 8 * lx3)
    rot(p, "bud_left", -16 * dip3, 0, 12 * dip3 + 8 * lx3)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 12 * lz3, 0, s * (4 + 13 * dip2) + 9 * lx3)
    churn(p, t, T, 0.8)
    throb(p, 26 * math.sin(TAU * t / T * 4 - 0.6))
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
    throb(p, 25 + 22 * pulse)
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
    throb(p, 50 * sw + 25 * wob)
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
    throb(p, -30 * up)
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
    throb(p, -45 * tip + 30 * back)
    return p


def hurt(t):
    """Hit: the sac squashes in and bounces back, wobbling, the brew sloshing a beat behind and the mouth gasping."""
    p = {}
    h = settle(t, 0.0, 1.0, 3.4, 6.0)
    sac(p, 0.17 * h, -9 * h, 4 * h, 14 * settle(t, 0.05, 1.0, 3.0, 6.0), 0, 0)
    lips(p, 0.75 * max(0.0, h))
    eyes(p, 0.85 * max(0.0, 1 - t / 0.3) ** 0.5 if t < 0.3 else 0.0)
    throb(p, 60 * h)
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
    throb(p, -60 * sst(0.4, 2.4, t))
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
    throb(p, -48 + 12 * late)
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
    throb(p, 40 * bump + 40 * flop)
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
    throb(p, 45 * start + 30 * reach + 25 * sh * math.sin(TAU * t / 0.2))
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
    throb(p, 42 * k)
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
    throb(p, 25 * track)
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
    throb(p, -30 + 14 * shake(0.4))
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
    throb(p, 40 * bow - 25 * back + 20 * nod)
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
    throb(p, 45 * up - 45 * wob)
    return p


# ---------------------------------------------------------------- changing shape, and pouring
# An Ingestor and a Brewer are swapped for one another at the end of one clip and the start of the next, so the clips
# meet on a silhouette: fit() scales the root until the pose fills the same box as the other creature does there.
SKIN = {n: corners(n) for n, b in RIG.bones.items() if b.get("cubes")}


def mats(p):
    zero, one = [0.0, 0.0, 0.0], [1.0, 1.0, 1.0]
    return RIG.matrices({}, 0, {b: (c.get("rotation", zero), c.get("position", zero), c.get("scale", one)) for b, c in p.items()})


def box(p):
    """The pose's bounding box: (lowest corner, highest corner), in GeckoLib pixels."""
    m = mats(p)
    pts = np.concatenate([(m[n] @ c)[:3].T for n, c in SKIN.items()])
    return pts.min(0), pts.max(0)


def ground(p, air=0.0):
    """Stands the pose on the floor (its lowest corner `air` px over it)."""
    pos(p, "root", 0, air - box(p)[0][1], 0)
    return p


def fit(p, target):
    """The root's scale that makes pose p (its root at rest) as wide, tall and deep as target, a (low, high) box."""
    lo, hi = box(p)
    return [(b - a) / (d - c) for a, b, c, d in zip(target[0], target[1], lo, hi)]


def centre(p, target, w=1.0):
    """Slides the pose by w of the way to stand over the middle of the target box."""
    lo, hi = box(p)
    d = [(a + b - c - e) / 2 * w for a, b, c, e in zip(target[0], target[1], lo, hi)]
    pos(p, "root", -d[0], 0, d[2])


def brewer_box(name, t, k=1.0):
    """The End Brewer's silhouette in a clip of its own (run end_brewer_anims.py first), drawn at k times its size."""
    rig = Rig("end_brewer")
    m = rig.matrices(rig.clip(name)[1], t)
    pts = np.concatenate([np.array([(m[n] @ [-(c["origin"][0] + c["size"][0] * i), c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * l, 1.0])[:3]
                                    for i in (0, 1) for j in (0, 1) for l in (0, 1)])
                          for n, b in rig.bones.items() for c in b.get("cubes", []) if not n.startswith("clump")])
    return pts.min(0) * k, pts.max(0) * k


def tuck(p, name, k, small=0.62):
    """A leg drawn in under the sac by k (0 standing, 1 a knob against its underside)."""
    x, z = LEGS[name]
    pos(p, name, (-1 if x > 0 else 1) * 4.5 * k, 5.0 * k, -math.copysign(4.5, z) * k)
    rot(p, name, (34 if z < 0 else -34) * k, 0, (-1 if x > 0 else 1) * -20 * k)
    s = 1 - (1 - small) * k
    scl(p, name, s, s, s)


BLOWS = (0.6, 1.0, 1.4)  # when each heave blows its breath out
SIZES = (1.0, 0.88, 0.76, 0.63)  # how big it is before the first and after each


def bundle(p, k, twist=1.0):
    """The sac caved in on itself by k: wrung round, dented to one side, its mouth screwed down shut on top."""
    scl(p, "body", 1 - 0.10 * k, 1 - 0.34 * k, 1 - 0.02 * k)
    rot(p, "body", 5 * k, 30 * k * twist, -7 * k)
    rot(p, "mouth", -6 * k, -46 * k * twist, 9 * k)
    scl(p, "mouth", 1 - 0.18 * k, 1 + 0.25 * k, 1 - 0.18 * k)
    lips(p, -1.0 * k)
    rot(p, "liquid", 0, -24 * k * twist, 5 * k)
    scl(p, "liquid", 1 - 0.10 * k, 1 - 0.16 * k, 1 - 0.10 * k)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 24 * k, 0, -s * 62 * k)
        pos(p, arm, s * 5.0 * k, 0, 0)
        scl(p, arm, 1 - 0.3 * k, 1 - 0.3 * k, 1 - 0.3 * k)
    for b, s in (("bud_right", 1), ("bud_left", -1)):
        rot(p, b, 0, 0, s * 70 * k)


def shrink_pose(t):
    """Everything but the root's scale: (pose, how high it is off the floor)."""
    p = merge(but(REST, CORNERS))
    planted(p)
    tr = lambda ph=0.0, hz=11.0: math.sin(TAU * hz * t + ph)
    # it feels it coming: up on its toes, stiff, staring, the swell hard against the top
    stiff = arrive(t, 0.02, 0.16, 0.25, 4.0, 9.0) * (1 - ss(0.42, 0.52, t))
    sac(p, -0.13 * stiff, -5 * stiff, 0.8 * tr() * stiff, 1.6 * tr(1.3) * stiff, 0, 2.0 * stiff)
    lips(p, -0.30 * stiff)
    # three heaves: a breath dragged in, then blown out of the top so hard that it flattens
    air = 0.0
    for i, h in enumerate(BLOWS):
        big = 1.0 + 0.15 * i
        draw = window(t, h - 0.17, h - 0.06, h - 0.05, h + 0.01)
        blow = window(t, h - 0.05, h + 0.02, h + 0.07, h + 0.17)
        back = settle(t, h + 0.13, 1.0, 3.6, 8.0) * (1 - ss(h + 0.33, h + 0.43, t))
        sac(p, -0.12 * draw + 0.36 * big * blow - 0.17 * back, -7 * draw + 9 * blow, (5 if i % 2 else -5) * (blow + back), -9 * blow + 12 * back, (6 if i % 2 else -6) * back, 3 * blow)
        rot(p, "body", 0, (9 if i % 2 else -9) * (blow + 0.7 * back), 0)
        lips(p, -0.25 * draw + 1.25 * window(t, h - 0.03, h + 0.02, h + 0.13, h + 0.24), 15 * window(t, h, h + 0.04, h + 0.12, h + 0.3), t * 2.4)
        pos(p, "mouth", 0, -1.5 * draw + 4.0 * blow, 0)
        scl(p, "mouth", 1 + 0.16 * blow - 0.1 * draw, 1 + 0.5 * blow, 1 + 0.16 * blow - 0.1 * draw)
        eyes(p, 0.95 * window(t, h - 0.06, h, h + 0.12, h + 0.2))
        for n, (x, z) in LEGS.items():  # braced wide against it
            leg_add(p, n, blow, x, z)
        for b, s, d in (("bud_right", 1, 0.03), ("bud_left", -1, 0.05)):
            rot(p, b, 0, 0, -s * 46 * window(t - d, h - 0.02, h + 0.05, h + 0.1, h + 0.28))
        for arm, s in (("arm_right", 1), ("arm_left", -1)):
            rot(p, arm, -26 * draw, 0, s * (-30 * draw + 50 * window(t, h - 0.02, h + 0.06, h + 0.14, h + 0.32)))
        u = clamp((t - h - 0.12) / 0.17)  # and kicks it off its feet as it springs back, to land smaller
        air += 4.2 * 4 * u * (1 - u)
        for n, (x, z) in LEGS.items():
            f = math.sin(math.pi * u)
            rot(p, FEET[n], 24 * f, 0, 0)
    # the last of it gone, the sac sags down over its own legs and spreads, then kneads them in under it, all four together,
    # rocking from side to side as it works them up inside, and wrings itself up
    cave = 0.35 * arrive(t, 1.70, 1.95, 0.10, 4.0, 9.0) + 0.65 * arrive(t, 2.08, 2.42, 0.08, 3.5, 8.0)
    bundle(p, cave)
    knead = window(t, 1.80, 1.92, 2.22, 2.44) * math.sin(TAU * (t - 1.80) / 0.31)
    rot(p, "body", 4 * window(t, 1.62, 1.8, 1.9, 2.2), 0, 8 * knead)
    drawn = [arrive(t, 1.76 + 0.05 * i, 2.28 + 0.05 * i, 0.03, 3.0, 9.0) for i in range(4)]
    for k, n in zip(drawn, ("leg_front_left", "leg_back_right", "leg_front_right", "leg_back_left")):
        tuck(p, n, k)
    left = 1 - sum(drawn) / 4
    sag = arrive(t, 1.56, 1.82, 0.14, 3.2, 7.0)
    pos(p, "body", 0, -10.5 * sag * left, 0)  # never higher off its feet than they stick out of it
    spread = sag * left
    scl(p, "body", 1 + 0.17 * spread, 1 - 0.13 * spread, 1 + 0.17 * spread)
    pos(p, "liquid", 0, -1.5 * spread, 0)
    jolt = settle(t, 1.80, 1.0, 3.2, 6.0) * (1 - ss(2.3, 2.5, t))
    rot(p, "liquid", 6 * jolt, 0, -8 * knead)
    rot(p, "mouth", 5 * jolt, 0, -5 * knead)
    eyes(p, 0.85 * ss(2.2, 2.45, t), 1.25 * stiff + 0.6 * window(t, 1.6, 1.72, 2.05, 2.3))
    shake = ss(2.4, 2.6, t)
    pos(p, "body", 0.8 * shake * tr(0.0, 12), 0, 0.5 * shake * tr(1.7, 12))
    rot(p, "body", 0, 0, 1.6 * shake * tr(0.9, 12))
    rot(p, "mouth", 0, 0, 3 * shake * tr(2.4, 12))
    swell = 58 * ss(0.05, 0.28, t) + 4 * tr() * stiff
    for i, h in enumerate(BLOWS):
        swell -= 16 * ss(h, h + 0.12, t)
    throb(p, swell - 66 * sst(1.6, 2.5, t) + 14 * settle(t, 0.28, 1.0, 5, 8))
    return p, air


def leg_add(p, n, k, x, z):
    """The stance of a blow, over a standing leg: the hip sunk and the leg leaning out."""
    if k <= 0.0:
        return
    p.pop(n, None), p.pop(FEET[n], None)
    column(p, n, -2.6 * k, (1.6 if z < 0 else -1.6) * k)


def column(p, n, dy, dz, tiptoe=0.0):
    """A leg whose hip has moved by (dy up, dz back) over a foot that stays where it stood, or stands on its toes with its
    heel lifted by `tiptoe` degrees: it leans, and stretches or squashes to reach."""
    a = math.radians(tiptoe)
    ay, az = 3 * math.cos(a) + 9 * math.sin(a), -9 + 9 * math.cos(a) - 3 * math.sin(a)  # the ankle
    vy, vz = ay - (13 + dy), az - dz
    lean, s = math.degrees(math.atan2(vz, -vy)), math.hypot(vy, vz) / SHIN
    rot(p, n, lean, 0, 0)
    pos(p, n, 0, dy, dz)
    scl(p, n, 1, s, 1)
    # the stretch would skew a foot bent against it: bend it so that its sole comes out right, then stand it on the ground
    # with its toes where they were
    f, b = FEET[n], math.radians(tiptoe - lean)
    bend = math.atan2(math.sin(b) / s, math.cos(b))
    r, size = [math.degrees(bend), 0, 0], [1, 1 / s, 1 / math.hypot(s * math.sin(bend), math.cos(bend))]
    m = RIG.local(n, p[n]["rotation"], p[n]["position"], p[n]["scale"])
    q = m @ RIG.local(f, r, (0, 0, 0), size) @ CORNERS[f]
    toe = CORNERS[f][2].argmin()
    d = np.linalg.solve(m[:3, :3], [0, -q[1].min(), CORNERS[f][2][toe] - q[2][toe]])
    rot(p, f, *r)
    pos(p, f, -d[0], d[1], d[2])
    scl(p, f, *size)


SMALL = brewer_box("shrunk_out", 0.0)
SMALL_FIT = fit(shrink_pose(3.0)[0], SMALL)


def shrink_down(t):
    """The breath leaves it: it stiffens, blows itself out in three great heaves, each leaving it smaller, and what is
    left sags down over its own legs, kneads them in under it and wrings itself up, a shivering bundle no bigger than a
    Brewer."""
    p, air = shrink_pose(t)
    k = SIZES[0]
    for i, h in enumerate(BLOWS):
        k += (SIZES[i + 1] - SIZES[i]) * arrive(t, h + 0.08, h + 0.24, 0.30, 4.0, 9.0)
    w = 0.28 * arrive(t, 1.64, 1.84, 0.20, 4.0, 9.0) + 0.72 * arrive(t, 2.06, 2.5, 0.08, 3.5, 9.0)
    scl(p, "root", *[k ** (1 - w) * (f * k / SIZES[-1]) ** w if t < 1.62 else SIZES[-1] * (f / SIZES[-1]) ** w for f in SMALL_FIT])
    ground(p, air)
    centre(p, SMALL, ss(2.3, 2.8, t))
    return p


BIG = brewer_box("swell_up", 2.4, 1.9)


def grow_pose(t):
    """Everything but the root: (pose, height off the floor)."""
    p = merge(but(REST, CORNERS))
    planted(p)
    tr = math.sin(TAU * 13 * t)
    tight = 1 - ss(0.12, 0.24, t)  # still a swollen Brewer: narrow at the top, its legs drawn in, holding its breath
    scl(p, "mouth", 1 - 0.38 * tight, 1 + 0.75 * tight, 1 - 0.38 * tight)
    lips(p, -1.0 * tight)
    eyes(p, 0.9 * tight)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 0, 0, -s * 58 * tight)
        scl(p, arm, 1 - 0.3 * tight, 1 - 0.3 * tight, 1 - 0.3 * tight)
    cr = window(t, 0.02, 0.12, 0.13, 0.2)
    sac(p, 0.13 * cr, 0, 2.2 * tr * tight, 3 * tr * tight, 0, 0)
    # bang: it leaps out to size, the sac first round and then ringing like jelly
    burst = window(t, 0.14, 0.27, 0.30, 0.44)
    ring = lambda d, hz=3.1, dec=2.7: settle(t, 0.40 + d, 1.0, hz, dec) * (1 - sst(1.55, 1.95, t))
    scl(p, "body", 1 + 0.13 * burst + 0.19 * ring(0.0), 1 + 0.10 * burst - 0.24 * ring(0.02), 1 + 0.13 * burst + 0.19 * ring(0.05))
    rot(p, "body", 0, 0, 7 * ring(0.10, 2.3))
    rot(p, "liquid", 11 * ring(0.09, 2.7), 0, -9 * ring(0.17, 2.3))
    pos(p, "liquid", 0, 2.5 * burst - 3 * max(0.0, ring(0.06)), 0)
    # its legs punch out in the air: the front pair slams down first, then the back pair, the body rocking over each
    u = clamp((t - 0.16) / 0.30)
    fr, bk = window(t, 0.15, 0.26, 0.36, 0.46), window(t, 0.15, 0.30, 0.56, 0.68)
    for i, (n, (x, z)) in enumerate(LEGS.items()):
        k = fr if z < 0 else bk
        out = 1 if x > 0 else -1
        s0 = 1 - 0.34 * tight
        scl(p, n, s0, s0, s0)
        pos(p, n, out * -2.5 * tight, -2.0 * tight, -math.copysign(2.5, z) * tight)
        rot(p, n, (-44 if z < 0 else 40) * k, 0, -out * 24 * k)
        rot(p, FEET[n], (20 if z < 0 else -10) * k, 0, 0)
    pitch = 15 * window(t, 0.38, 0.47, 0.54, 0.69)
    lipo = 1.15 * window(t, 0.15, 0.24, 0.80, 0.92)
    smack = settle(t, 0.92, 1.0, 4.0, 6.0)
    lips(p, lipo - 0.75 * window(t, 0.88, 0.95, 1.02, 1.14), 13 * window(t, 0.2, 0.3, 0.7, 0.9) + 14 * abs(smack) * (1 - ss(1.3, 1.45, t)), t * 2.0)
    pos(p, "mouth", 0, 3.0 * burst - 1.6 * smack, 0)
    eyes(p, 0.9 * window(t, 0.88, 0.93, 1.0, 1.1) + 0.45 * window(t, 1.12, 1.24, 1.38, 1.5), 1.3 * window(t, 0.18, 0.28, 0.75, 0.9))
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 0, 0, s * (54 * window(t, 0.16, 0.3, 0.5, 0.8) + 24 * ring(0.12)))
    for b, s in (("bud_right", 1), ("bud_left", -1)):
        rot(p, b, 26 * ring(0.14), 0, -s * (40 * burst) + s * 24 * ring(0.18, 2.6))
    # proud of itself: drawn up tall with its eyes half shut, until a burp gets out
    proud = window(t, 1.08, 1.28, 1.46, 1.52)
    burp = window(t, 1.50, 1.55, 1.62, 1.76)
    sac(p, -0.10 * proud + 0.11 * burp, -7 * proud + 6 * burp, 0, 0, 0, 2 * proud)
    lips(p, -0.12 * proud + 0.62 * burp, 17 * window(t, 1.5, 1.56, 1.66, 1.84), t * 2.2)
    pos(p, "mouth", 0, 1.6 * proud + 2.0 * burp, 0)
    eyes(p, 0, 0.9 * window(t, 1.5, 1.56, 1.7, 1.85))
    throb(p, 46 * window(t, 0.1, 0.24, 0.5, 0.9) + 34 * ring(0.05, 4.2) + 30 * burp)
    return p, pitch, 7.0 * 4 * u * (1 - u) * 1.0


BIG_FIT = fit(grow_pose(0.0)[0], BIG)


def grow_out(t):
    """The Brewer bursts: out of its silhouette an Ingestor swells past its full size in one go, legs flung out, lands on
    its front pair and then its back, rings like jelly, smacks its lips, looks proud, and burps."""
    p, pitch, air = grow_pose(t)
    out = arrive(t, 0.13, 0.32, 0.20, 2.6, 6.0)
    out += (1 - out) * sst(1.4, 1.9, t)
    scl(p, "root", *[f + (1 - f) * out for f in BIG_FIT])
    rot(p, "root", pitch, 0, 0)
    if t < 0.72:
        ground(p, air)
    centre(p, BIG, 1 - ss(0.13, 0.3, t))
    return p


SPOUT = np.array([0.0, 51.6, -10.6, 1.0])  # the rim of the front lip, where the stream leaves it
HOLD = (0.9, 2.1)


def pour_pose(t, squeeze=True):
    p = merge(but(REST, CORNERS))
    out = 1 - sst(2.7, 3.0, t)
    back = window(t, 0.12, 0.46, 0.54, 0.80)  # rocked back on its hind legs, winding the brew round
    tip = ss(0.58, 0.9, t) ** 1.25 * (1 - sst(2.14, 2.56, t))
    flick = window(t, 2.08, 2.16, 2.2, 2.4)
    over = settle(t, 2.5, 1.0, 2.4, 5.0) * out  # rocking back down
    hold = window(t, 0.84, 0.95, 2.05, 2.12)
    sq = 0.0
    for i in range(3):
        a = 0.98 + 0.38 * i
        sq += window(t, a, a + 0.13, a + 0.17, a + 0.36)
    sq *= 1.0 if squeeze else 0.0
    tr = math.sin(TAU * 11 * t) * hold
    B, M = 47.0, 17.0
    rot(p, "body", B * tip - 15 * back - 6 * over, 0, 1.0 * tr + 5 * window(t, 0.05, 0.25, 0.3, 0.5) * math.sin(TAU * t / 0.45))
    pos(p, "body", 0, 7.5 * tip - 0.8 * back, -3.0 * tip + 2.6 * back)
    # the belly draws in as it leans on it, and each squeeze wrings it narrower and longer toward the mouth
    scl(p, "body", 1 - 0.03 * tip - 0.11 * sq + 0.05 * back, 1 + 0.03 * tip + 0.075 * sq - 0.06 * back, 1 - 0.09 * tip - 0.08 * sq + 0.05 * back)
    scl(p, "body", 1 + 0.06 * over, 1 - 0.09 * over, 1 + 0.06 * over)
    rot(p, "mouth", M * tip - 34 * flick + 8 * back, 0, 0)
    pos(p, "mouth", 0, 1.6 * tip + 1.5 * flick, 0)
    # lips: pursed while it winds up, then the front one let down as a spout, the sides cupped, the back one raised
    lips(p, -0.2 * back)
    drip = window(t, 2.42, 2.5, 2.72, 2.86) * math.sin(TAU * (t - 2.42) / 0.14)
    rot(p, "lip_front", 34 * tip - 30 * flick, 0, 0)
    scl(p, "lip_front", 1 - 0.16 * tip, 1 + 0.25 * tip, 1)
    rot(p, "lip_back", 10 * tip, 0, 0)
    for l, s in (("lip_right", -1), ("lip_left", 1)):
        rot(p, l, 0, 0, s * -9 * tip)
    wipe = window(t, 2.6, 2.7, 2.78, 2.94)
    lips(p, -0.30 * wipe + 0.18 * window(t, 2.74, 2.82, 2.86, 2.98))
    rot(p, "mouth", 0, 13 * drip, 8 * drip)
    # the brew: whirled round, thrown forward, and wrung out toward the mouth until little is left
    c = TAU * 2.2 * (t - 0.1)
    wind = window(t, 0.12, 0.3, 0.6, 0.82)
    gone = sst(0.95, 2.1, t) * (1 - sst(2.2, 2.9, t))
    rot(p, "liquid", 11 * wind * math.cos(c) - 4 * tip + 10 * over, 46 * wind * math.sin(c), 11 * wind * math.sin(c))
    scl(p, "liquid", 1 - 0.03 * wind - 0.15 * tip - 0.08 * gone, 1 + 0.12 * tip - 0.44 * gone + 0.05 * sq * tip, 1 - 0.03 * wind - 0.14 * tip - 0.22 * gone)
    pos(p, "liquid", 0, 5.2 * tip + 8.0 * gone + 1.2 * sq * tip, 0.4 * tip - 0.8 * gone)
    pos(p, "culture", 0, 2.5 * wind * math.sin(c) + 3 * tip, 0)
    churn(p, t, 3.0, 1.1 * wind + 0.8 * hold, 4)
    rot(p, "arm_right", 26 * back - 48 * tip + 5 * tr, 0, -10 + 32 * back + 22 * tip + 16 * drip)
    rot(p, "arm_left", 26 * back - 42 * tip - 5 * tr, 0, 10 - 32 * back - 26 * tip + 16 * drip)
    for b in ("arm_right", "arm_left"):
        rot(p, b, 0, 0, (10 if b == "arm_right" else -10) * 1.0)
    rot(p, "bud_right", -24 * back + 44 * tip + 20 * over, 0, 6 * sq + 16 * drip)
    rot(p, "bud_left", -20 * back + 38 * tip + 24 * over, 0, -7 * sq + 18 * drip)
    eyes(p, 0.0, 0.9 * window(t, 0.0, 0.12, 0.5, 0.7))
    lid = 0.35 * window(t, 0.2, 0.3, 0.7, 0.85) + 0.5 * sq * hold + 0.25 * hold + 0.85 * window(t, 2.1, 2.16, 2.26, 2.4) + 0.8 * wipe
    eyes(p, clamp(lid, 0, 0.95))
    throb(p, 30 * back - 60 * gone + 28 * over)
    # legs: rocked back the front ones reach; tipped, the front ones buckle and the back ones go up on their toes
    for n, (x, z) in LEGS.items():
        if z < 0:
            column(p, n, 1.5 * back - 4.0 * tip + 0.9 * over, 1.8 * back - 2.5 * tip + 0.3 * tr)
        else:
            column(p, n, -2.2 * back + 13.5 * tip - 0.9 * over, 2.0 * back - 9.0 * tip, 33 * tip)
    return p


def spout(p):
    return (mats(p)["lip_front"] @ SPOUT)[:3]


SPOUT_AT = spout(pour_pose(0.9, False))


def pour_into(t):
    """Pours its brew into a Brewer in front of it: it eyes it, rocks back winding its brew round, then heaves its whole
    hind end up onto its toes and tips over its bent front legs, the front lip let down as a spout; it wrings itself out
    in three squeezes, jerks up to cut the stream, rocks back, shakes off the drip and wipes its lips."""
    p = pour_pose(t)
    w = window(t, 0.82, HOLD[0], HOLD[1], HOLD[1] + 0.05)
    if w:  # the sac moves about its mouth, never the mouth: the stream starts there
        d = (SPOUT_AT + [0.25 * math.sin(TAU * 11 * t), 0.35 * math.sin(TAU * 2.63 * t), 0] - spout(p)) * w
        pos(p, "body", -d[0], d[1], d[2])
    return p


def report(model=M):
    """What the game needs to know: where the stream leaves, and the silhouettes at the two swaps."""
    rig = Rig(model)
    tr = rig.clip("pour_into")[1]
    pts = np.array([rig.matrices(tr, t)["lip_front"] @ SPOUT for t in np.linspace(*HOLD, 61)])[:, :3]
    mid = (pts.min(0) + pts.max(0)) / 2
    m = rig.matrices(tr, 1.5)["mouth"]
    print("  pour_into: spout %.3f blocks up, %.3f in front (moves %.2f px); mouth tilted %.0f degrees" %
          (mid[1] / 16, -mid[2] / 16, np.linalg.norm(pts - mid, axis=1).max(), math.degrees(math.acos(m[1, 1] / np.linalg.norm(m[:3, 1])))))
    for name, t, target in (("shrink_down", 3.0, SMALL), ("grow_out", 0.0, BIG)):
        ma = rig.matrices(rig.clip(name)[1], t)
        q = np.concatenate([(ma[n] @ c)[:3].T for n, c in SKIN.items()])
        print("  %s at %.1f s: %s px wide, tall, deep (floor %.2f); the Brewer: %s (floor %.2f)" %
              (name, t, np.round(np.ptp(q, 0), 2), q[:, 1].min(), np.round(target[1] - target[0], 2), target[0][1]))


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
        "shrink_down": clip(3.0, shrink_down, loop="hold", fps=50),
        "grow_out": clip(2.0, grow_out, loop=False, fps=50),
        "pour_into": clip(3.0, pour_into, loop=False, fps=50),
    }
    for n in ("idle", "idle_look", "idle_swirl", "idle_gulp", "idle_stamp", "idle_yawn", "walk", "cultivate", "doze", "cower"):
        check_loop(n, clips[n])
    print("  walk planted at %.2f b/s" % nominal(WALK))
    write(M, hand_over(clips))
    report()


if __name__ == "__main__":
    main()
