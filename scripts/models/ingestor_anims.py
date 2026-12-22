#!/usr/bin/env python3
"""The Ingestor's clips (a Brewer grown huge on dragon's breath: a translucent sac three blocks tall on four stubby
end-stone legs, its liquid churning with breath, a four-lipped mouth on top, two chorus buds and tiny dim eyes).
Every clip is written here; scripts/models/ingestor.py makes the model only (run it first, then this).

Personality: enormous, slow and content, an elephant made of jelly. Everything it does is heavy and everything on it
wobbles after: a footfall sends a squash up the sac and a slop through the brew, the lips and buds flapping last. It
breathes slowly, swallows with its whole body, and when it walks (rarely: it stays where it grew) it lumbers, three
feet always down, its weight rolling over the planted ones.

Usage: python3 scripts/models/ingestor_anims.py
"""
import math

from animlib import hand_over, write
from posekit import TAU, arrive, check_loop, clamp, clip, pos, rot, scl, settle, sst, window

M = "ingestor"
HIP = 13.0  # leg pivot height over the ground (each leg is one thick column)
LEGS = {"leg_front_right": (-13, -13), "leg_front_left": (13, -13), "leg_back_right": (-13, 13), "leg_back_left": (13, 13)}
LIPS = ("lip_front", "lip_back", "lip_right", "lip_left")
OPEN = 62.0  # degrees a lip folds back when the mouth is fully open
SWIRLS = ("swirl_1", "swirl_2", "swirl_3")


def leg(p, name, fwd, lift=0.0, side=0.0):
    """A column whose foot is `fwd` px ahead of (and `side` px out from) its rest spot and `lift` px up: it leans about
    its hip and sinks into the sac by what the lean would raise the foot, so a grounded foot stays on the ground."""
    a = math.asin(clamp(fwd / HIP, -0.9, 0.9))
    b = math.asin(clamp(side / HIP, -0.9, 0.9))
    rot(p, name, -math.degrees(a), 0, math.degrees(b))
    pos(p, name, 0, -HIP * (1 - math.cos(a) * math.cos(b)) + lift, 0)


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
    return p


def idle_stamp(t):
    """It shifts its weight off a front foot, lifts the great column and sets it down with a stamp; the jolt runs up
    the sac as a squash, through the brew as a slop and out to the lips and buds."""
    p = breathe(t, IL)
    shift = window(t, 1.0, 2.2, 3.8, 5.0)
    lift = window(t, 2.4, 2.9, 3.0, 3.35)
    p["leg_front_right"] = {}
    leg(p, "leg_front_right", 1.0 * lift, 3.0 * lift)
    hit = settle(t, 3.35, 1.0, 2.6, 4.0)
    sac(p, 0.05 * max(0.0, hit) - 0.02 * hit, -2 * shift, 2.5 * shift, -5 * hit, 4 * hit, 0)  # weight back and left, off the lifted front right
    pos(p, "body", 1.0 * shift, -0.6 * max(0.0, hit), 0.5 * shift)
    lips(p, 0.05, 10 * settle(t, 3.45, 1.0, 3.0, 4.0), t)
    buds(p, t, IL, 1 + 3 * abs(settle(t, 3.5, 1.0, 3.0, 4.0)))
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
        leg(p, name, f, l)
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
    return p


def hurt(t):
    """Hit: the sac squashes in and bounces back, wobbling, the brew sloshing a beat behind and the mouth gasping."""
    p = {}
    h = settle(t, 0.0, 1.0, 3.4, 6.0)
    sac(p, 0.17 * h, -9 * h, 4 * h, 14 * settle(t, 0.05, 1.0, 3.0, 6.0), 0, 0)
    lips(p, 0.75 * max(0.0, h))
    return p


def death(t):
    """Death (held): it sags; the columns buckle outward one pair then the other, the sac slumping lower and wider, the
    brew draining down out of it; the mouth gapes and the buds droop."""
    p = {}
    k1, k2 = sst(0.3, 1.2, t), sst(0.9, 1.8, t)
    for name, (x, z) in LEGS.items():
        k = k1 if z < 0 else k2
        rot(p, name, -25 * k * (1 if z < 0 else -1), 0, -30 * k * (1 if x > 0 else -1))
        pos(p, name, 0, -3 * k, 0)
    slump = arrive(t, 0.4, 2.2, 0.06, 1.5, 5.0)
    pos(p, "body", 0, -6.5 * slump, 0)
    scl(p, "body", 1 + 0.24 * slump, 1 - 0.55 * slump, 1 + 0.24 * slump)
    pos(p, "liquid", 0, -6 * sst(0.4, 2.4, t), 0)
    scl(p, "liquid", 1, max(0.3, 1 - 0.7 * sst(0.4, 2.4, t)), 1)
    lips(p, 0.9 * sst(0.2, 0.8, t) + 0.2 * sst(1.6, 2.6, t))
    for nm in ("arm_right", "arm_left", "bud_right", "bud_left"):
        rot(p, nm, 30 * sst(0.8, 2.2, t), 0, 0)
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
    }
    for n in ("idle", "idle_look", "idle_swirl", "idle_gulp", "idle_stamp", "idle_yawn", "walk", "cultivate"):
        check_loop(n, clips[n])
    print("  walk planted at %.2f b/s" % nominal(WALK))
    write(M, hand_over(clips))


if __name__ == "__main__":
    main()
