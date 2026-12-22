#!/usr/bin/env python3
"""The Wild Dragon's clips (wild_dragon.py builds the model; run that first).

Every clip the Eyrie Dragon has, under the same names, so the dragon's code plays a wild dragon exactly as it plays an
Eyrie Dragon, plus three perch idles of its own. Its clips start from the Eyrie Dragon's poses (cluster_dragon_anims.py:
the same rig, the same pivots, the same root offsets the game relies on) and are reworked for a different animal.

Personality: young, wiry and wary. Where the Eyrie Dragon is a hill that flies, unhurried, a wild dragon is light and
quick: faster, deeper wingbeats with more roll, its head always scanning the ground below for something to eat. On its
nest it is never still the way the old one is: the head moves in short bird-like snaps from one fixed look to the next,
the frills twitch, the tail tip flicks. Its frills say what it feels: flat back along the skull in flight and when
hurt, half open at rest, flared wide when it roars or breathes; the two blades of its tail fin spread to steer and
clamp shut when it dives. Its own idles: it sniffs the ground of its nest, scratches its jaw with a hind foot like a
dog, and shakes itself from nose to tail.

Lengths of the one-shot clips (land, takeoff, wake_up, lie_down, roar, breath, ...) are the Eyrie Dragon's: the code
times its phases by them. Loops may differ (its wingbeats are quicker).

Usage: python3 scripts/models/wild_dragon_anims.py
"""
import math

import cluster_dragon_anims as C
from animlib import write
from posekit import TAU, check_loop, clamp, clip, pos, rot, scl, settle, sst, window

M = "wild_dragon"
PL = C.PL

# The frills stand 38 degrees out from the skull and the fin blades 24 degrees out from the spike (wild_dragon.py).
# flat: 1 lies them back along the skull (or shuts the fin), 0 leaves them at rest, -1 flares them wide.
FRILL_REST, FIN_REST = 38.0, 24.0


def frills(p, flat=0.0, lift=0.0, flutter=0.0, t=0.0):
    """The head frills: flat (+1 back along the skull .. -1 flared), lift raises their rear edges, flutter a quick
    tremor (roars)."""
    a = FRILL_REST * flat + flutter * math.sin(TAU * t / 0.11)
    rot(p, "frill_right", -lift, a, 0)
    rot(p, "frill_left", -lift, -a, 0)


def fins(p, shut=0.0, steer=0.0):
    """The tail fin's two blades: shut (+1 closed on the spike .. -1 spread wide), steer turns both one way."""
    a = FIN_REST * shut
    rot(p, "fin_right", 0, a + steer, 0)
    rot(p, "fin_left", 0, -a + steer, 0)


def snaps(t, L, seed, n=5, move=0.16):
    """A bird-like look: n fixed looks over L seconds, each reached in a quick snap (move s), held still between.
    Returns (yaw, pitch, tilt) in -1..1, looping over L."""
    def target(i):
        i %= n
        h = math.sin(seed * 91.7 + i * 12.9898) * 43758.5453
        return ((h % 1.0) * 2 - 1, ((h * 7.31) % 1.0) * 2 - 1, ((h * 3.17) % 1.0) * 2 - 1)
    seg = L / n
    i = int(t // seg)
    u = t - i * seg
    a, b = target(i - 1), target(i)
    w = sst(0.0, move, u)
    return tuple(x + (y - x) * w for x, y in zip(a, b))


def perch_life(p, t, L, seed=1, amount=1.0):
    """What a wild dragon's perch has that the Eyrie Dragon's does not: the snapping head, twitching frills, a tail
    tip that flicks now and then."""
    y, x, z = snaps(t, L, seed)
    rot(p, "head", 6 * x * amount, 22 * y * amount, 9 * z * amount)
    rot(p, "neck_4", 0, 6 * y * amount, 0)
    tw = sum(window(t, c, c + 0.05, c + 0.12, c + 0.3) for c in (L * 0.23, L * 0.71))
    frills(p, flat=-0.15 - 0.25 * tw * amount, lift=4 * tw * amount)
    fl = sum(window(t, c, c + 0.08, c + 0.2, c + 0.55) for c in (L * 0.41, L * 0.88))
    rot(p, "tail_8", 0, 18 * fl * amount, 0)
    rot(p, "tail_fin", 0, 26 * fl * amount, 0)
    fins(p, shut=0.2)


def flight_life(p, t, L, scan=1.0):
    """In flight: frills laid back, fin half spread and steering with the tail, the head scanning the ground below."""
    frills(p, flat=0.75)
    sw = math.sin(TAU * t / L * 2)
    fins(p, shut=-0.35, steer=6 * sw)
    rot(p, "head", 8 * scan * (0.5 + 0.5 * math.sin(TAU * t / L + 1.1)), 14 * scan * math.sin(TAU * t / L * 2 + 0.4), 0)


def wrap(fn, life):
    def g(t):
        p = fn(t)
        life(p, t)
        return p
    return g


# ---------------------------------------------------------------- its own perch idles
def perch_sniff(t):
    """Sniffing the nest (8 s): the neck reaches down until the snout is near the ground, the head sweeps in short
    quick sniffs (the nostrils' jaw twitches), and it comes up with a snort and a toss of the head."""
    p = {}
    C.perch_base(p, t, PL)
    down = sst(0.6, 1.8, t) * (1 - sst(6.0, 7.0, t))
    C.neck_s(p, base=34 * down, s=1 - 0.5 * down, lift=-10 * down)
    rot(p, "head", 26 * down, 0, 0)
    sweep = math.sin(TAU * t / 2.6) * window(t, 1.6, 2.2, 5.6, 6.2)
    rot(p, "head", 0, 18 * sweep, 4 * sweep)
    C.neck_s(p, yaw=16 * sweep)
    sniff = window(t, 1.8, 2.0, 5.8, 6.0) * max(0.0, math.sin(TAU * t / 0.32)) ** 4
    rot(p, "jaw", 4 * sniff, 0, 0)
    pos(p, "head", 0, 0, -0.6 * sniff)
    snort = window(t, 6.3, 6.45, 6.6, 7.2)
    rot(p, "head", -14 * snort, 0, 10 * snort * math.sin(TAU * t / 0.18))
    rot(p, "jaw", 10 * snort, 0, 0)
    C.crouch(p, 3 * down, fore=1.2, hind=0.6)
    frills(p, flat=0.3 * down - 0.6 * snort)
    fins(p, shut=0.2)
    return p


def perch_scratch(t):
    """A scratch (8 s): it shifts its weight onto three legs, brings its right hind foot up and forward while the neck
    curls round and down to meet it, scratches its jaw in quick strokes with its eyes half shut, then shakes its head."""
    p = {}
    C.perch_base(p, t, PL)
    up = sst(0.8, 1.8, t) * (1 - sst(5.2, 6.2, t))
    rot(p, "body", 0, 0, -5 * up)
    pos(p, "body", 1.5 * up, -1.5 * up, 0)
    rot(p, "hindleg_upper_right", -58 * up, 0, -14 * up)
    rot(p, "hindleg_lower_right", 30 * up, 0, 0)
    rot(p, "hindfoot_right", -40 * up, 0, 0)
    strokes = window(t, 1.9, 2.1, 4.9, 5.2) * math.sin(TAU * t / 0.2)
    rot(p, "hindleg_upper_right", 9 * strokes, 0, 0)
    rot(p, "hindleg_lower_right", -8 * strokes, 0, 0)
    C.neck_s(p, base=10 * up, yaw=-46 * up)
    rot(p, "head", 18 * up, -30 * up, -22 * up)
    rot(p, "head", 0, 0, 2.5 * strokes)
    rot(p, "jaw", 6 * window(t, 2.2, 2.6, 4.6, 5.0), 0, 0)  # the mouth slack with pleasure
    shake = window(t, 6.0, 6.15, 6.6, 7.1) * math.sin(TAU * t / 0.16)
    rot(p, "head", 0, 6 * shake, 16 * shake)
    rot(p, "neck_4", 0, 0, 6 * shake)
    frills(p, flat=0.5 * up, flutter=6 * window(t, 6.0, 6.15, 6.6, 7.1), t=t)
    C.eyes(p, 0.75 * window(t, 1.8, 2.3, 4.7, 5.6))
    rot(p, "tail_fin", 0, 20 * window(t, 2.4, 2.7, 4.3, 4.8) * math.sin(TAU * t / 0.9), 0)
    fins(p, shut=0.2)
    return p


def perch_shake(t):
    """A shake from nose to tail (8 s), like a dog out of water: the head starts it, the roll travels down the neck,
    through the chest and hips to the fin; the wings rattle half open and fold again; the frills flap."""
    p = {}
    C.perch_base(p, t, PL)
    brace = window(t, 0.6, 1.2, 5.4, 6.2)
    C.crouch(p, 2 * brace)
    parts = [("head", 0.0, 22), ("neck_4", 0.05, 12), ("neck_3", 0.1, 10), ("neck_2", 0.15, 8), ("neck_1", 0.2, 8),
             ("chest", 0.3, 9), ("body", 0.42, 7), ("hips", 0.54, 8)] + [("tail_%d" % (i + 1), 0.62 + 0.06 * i, 10 + 2 * i) for i in range(8)]
    for bone, lag, amp in parts:
        e = window(t, 1.5 + lag, 1.8 + lag, 3.6 + lag, 4.3 + lag)
        rot(p, bone, 0, 0.3 * amp * e * math.sin(TAU * (t - lag) / 0.17), amp * e * math.sin(TAU * (t - lag) / 0.17))
    rattle = window(t, 1.9, 2.3, 3.8, 4.6)
    C.eyes(p, window(t, 1.4, 1.6, 3.7, 4.2))
    C.folded(p, -0.35 * rattle, -0.2 * rattle, -0.1 * rattle)
    C.both(p, (0, 0, 4 * rattle * math.sin(TAU * t / 0.12)), (0, 0, 3 * rattle * math.sin(TAU * t / 0.12 - 0.8)), (0, 0, 0))
    frills(p, flat=-0.4 * rattle, flutter=10 * window(t, 1.5, 1.8, 3.6, 4.2), t=t)
    fins(p, shut=-0.5 * window(t, 2.0, 2.3, 4.6, 5.2))
    rot(p, "head", -8 * window(t, 4.6, 5.0, 6.2, 7.2), 0, 0)  # it looks up after, pleased with itself
    return p


def main():
    def perch(fn, seed):
        return wrap(fn, lambda p, t: perch_life(p, t, PL, seed))

    def flying(fn, L, scan=1.0):
        return wrap(fn, lambda p, t: flight_life(p, t, L, scan))

    def oneshot(fn, flat=0.0, lift=0.0, fin=0.0, roar=None):
        def life(p, t):
            f = flat
            fl = 0.0
            if roar:
                a, b, c, d = roar
                w = window(t, a, b, c, d)
                f = flat * (1 - w) - 1.0 * w
                fl = 4 * w
            frills(p, flat=f, lift=lift, flutter=fl, t=t)
            fins(p, shut=fin)
        return wrap(fn, life)

    FLY_L, LOOSE_L, LAZY_L = 3.2, 3.8, 4.8
    clips = {
        "fly": clip(FLY_L, C.faced("fly", flying(C.flap_loop(FLY_L, 3, amp=30.0, heave=2.6, sway=6.0), FLY_L)), fps=24),
        "fly_loose": clip(LOOSE_L, C.faced("fly_loose", flying(C.flap_loop(LOOSE_L, 3, glide=0.3, amp=32.0, sway=8.0), LOOSE_L)), fps=24),
        "fly_lazy": clip(LAZY_L, C.faced("fly_lazy", flying(C.flap_loop(LAZY_L, 2, glide=0.5, amp=28.0, sway=9.0), LAZY_L)), fps=20),
        "glide": clip(8.0, C.faced("glide", flying(C.glide, 8.0, 1.6)), fps=12),
        "soar": clip(10.0, C.faced("soar", flying(C.soar, 10.0, 1.8)), fps=12),
        "bank_left": clip(4.0, C.faced("bank_left", flying(C.bank("left"), 4.0, 0.6)), fps=16),
        "bank_right": clip(4.0, C.faced("bank_right", flying(C.bank("right"), 4.0, 0.6)), fps=16),
        "hover": clip(1.4, C.faced("hover", flying(C.hover, 1.4, 0.4)), fps=30),
        "charge": clip(1.0, C.faced("charge", oneshot(C.charge, flat=1.0, fin=0.9)), fps=24),
        "charge_windup": clip(1.4, C.faced("charge_windup", oneshot(C.charge_windup, flat=0.0, fin=-0.6, roar=(0.2, 0.5, 1.0, 1.3))), loop=False, fps=24),
        "strafe": clip(2.4, C.faced("strafe", oneshot(C.strafe, flat=0.8, fin=-0.3)), loop=False, fps=24),
        "perch_idle": clip(PL, C.faced("perch_idle", perch(C.perch_idle, 1)), fps=16),
        "perch_breathe": clip(PL, C.faced("perch_breathe", perch(C.perch_breathe, 2)), fps=16),
        "perch_look": clip(PL, C.faced("perch_look", perch(C.perch_look, 3)), fps=16),
        "perch_wing_stretch": clip(PL, C.faced("perch_wing_stretch", perch(C.perch_wing_stretch, 4)), fps=16),
        "perch_tail_sweep": clip(PL, C.faced("perch_tail_sweep", perch(C.perch_tail_sweep, 5)), fps=16),
        "perch_sniff": clip(PL, C.faced("perch_sniff", perch_sniff), fps=20),
        "perch_scratch": clip(PL, C.faced("perch_scratch", perch_scratch), fps=24),
        "perch_shake": clip(PL, C.faced("perch_shake", perch_shake), fps=30),
        "perch_roar": clip(3.0, C.faced("perch_roar", oneshot(C.perch_roar, flat=-0.1, roar=(0.5, 0.9, 2.0, 2.5))), loop=False, fps=24),
        "land": clip(2.6, C.faced("land", oneshot(C.land, flat=0.6, fin=-0.8)), loop=False, fps=30),
        "takeoff": clip(2.2, C.faced("takeoff", oneshot(C.takeoff, flat=0.5, fin=-0.6)), loop=False, fps=30),
        "lie_down": clip(4.2, C.faced("lie_down", oneshot(C.lie_down, flat=0.7, fin=0.6)), loop=False, fps=16),
        "rest_curled": clip(10.0, C.faced("rest_curled", oneshot(C.rest_curled, flat=0.9, fin=0.8)), fps=10),
        "wake_up": clip(3.4, C.faced("wake_up", oneshot(C.wake_up, flat=0.4, roar=(2.2, 2.6, 3.0, 3.4))), loop=False, fps=20),
        "breath": clip(3.6, C.faced("breath", oneshot(C.breath, flat=0.0, roar=(0.6, 1.0, 2.8, 3.4))), loop=False, fps=20),
        "roar": clip(2.0, C.faced("roar", oneshot(C.roar, flat=0.0, roar=(0.2, 0.5, 1.4, 1.9))), loop=False, fps=24),
        "crystal_heal": clip(2.0, C.faced("crystal_heal", oneshot(C.crystal_heal, flat=-0.3)), fps=12),
        "spit": clip(0.9, C.faced("spit", oneshot(C.spit, flat=0.2, roar=(0.15, 0.3, 0.5, 0.8))), loop=False, fps=30),
        "hurt": clip(0.55, C.faced("hurt", oneshot(C.hurt, flat=1.0, lift=-6, fin=0.8)), loop=False, fps=30),
        "shed_scale": clip(1.8, C.faced("shed_scale", oneshot(C.shed_scale, flat=0.2)), loop=False, fps=24),
        "replant": clip(2.6, C.faced("replant", oneshot(C.replant, flat=0.3)), loop=False, fps=20),
        "death": clip(10.0, C.faced("death", oneshot(C.death, flat=0.6, lift=-10, fin=-0.4)), loop="hold", fps=12),
        "resummon": clip(4.0, C.faced("resummon", oneshot(C.resummon, flat=0.8, roar=(2.6, 2.9, 3.2, 3.6))), loop=False, fps=20),
    }
    for n, c in clips.items():
        if c.get("loop") is True:
            check_loop(n, c)
    write(M, clips)


if __name__ == "__main__":
    main()
