"""The first Ragwing's poses and moves, which the Veilwing's and the Eyas's clips still borrow (sky_dragon_anims.py,
young_dragon_anims.py). The Ragwing's own clips are ragwing_anims.py's."""
import math

import cluster_dragon_anims as C
from posekit import TAU, clamp, clip, pos, rot, scl, settle, sst, window

PL = C.PL

# The frills stand 38 degrees out from the skull and the fin blades 24 degrees out from the spike (in the old model).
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
