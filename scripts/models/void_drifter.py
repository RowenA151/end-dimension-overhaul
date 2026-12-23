#!/usr/bin/env python3
"""The Void Drifter's clips (animation pass): every clip but hurt and death, (re)written each run.

Usage: python3 scripts/models/void_drifter.py
Conventions (animation JSON): +X pitches a bone nose-down (a bone pointing back lifts its tip), +Y turns it to the
creature's right, +Z lifts its right side (a left fin rises on -Z, a right fin on +Z); positions in model pixels, the
head toward -z. The body is a chain body_1 (front) .. body_4, tail_fan, three filaments of two links off the fan and a
pair of fins on each body segment.

Who it is: the End's fish, wrong to look at, not cute. It swims in strokes and glides: a wave running from the
head out through the tail, the fins beating as wings with a ray's ripple along them (front to back, left and right out
of step), then a coast with the fins spread. Ridden it pulls in long strokes, boosted it thrashes; a leap arcs nose-up then glides nose-down, fins spread, and slaps down. Stranded it
flops and gasps. Its idles are slow and a little unsettling: a jaw that unhinges too far, a roll that shows its belly, a
lure-like fan of its filaments, a dip of the head under the tears.

Moods (from and to drift's first pose): doze, doze_in, wake, perk, look_up, cower, greet, play. Its look (eyes, the flesh
in its shell) is void_drifter_touchup.py's.
"""
import math

from animlib import TAU, Base, add, base_of, bump, env, fresh, mul, over, sn, write
from clipends import pin, report
import posekit as pk
from posekit import arrive, pos, rot, scl, settle, ss, sst, window

M = "void_drifter"
BODY = ["body_1", "body_2", "body_3", "body_4", "tail_fan"]
FINS = [("fin_left_%d" % i, "fin_right_%d" % i) for i in range(1, 5)]
FILS = [("filament_%d_a" % k, "filament_%d_b" % k) for k in (1, 2, 3)]


def fresh_clip(L, b, loop=True, rate=30):
    """A clip from rest of functions of t only ({bone: {channel: fn(t)}}), sampled `rate` times a second."""
    return fresh(L, {bone: {ch: (lambda f: (lambda t, _b: f(t)))(fn) for ch, fn in chans.items()} for bone, chans in b.items()},
                 loop=loop, steps=max(16, int(round(L * rate))))


def beat(u):
    """A wing's stroke, once per unit of u, -1 down to 1 up: a slow lift, then the quicker push down."""
    return math.sin(TAU * u - 0.55 * math.sin(TAU * u + 0.4))


def swim(L, amp, beats=1, lag=0.75, head=0.35, pitch=0.0, roll=0.0, fin=10.0, flap=0.0, flaps=None, fin_lag=0.55, fin_skew=0.37,
         fin_up=0.0, sweep=0.0, fil_amp=8.0, stream=0.0, jaw=2.0, bob=0.0, surge=0.0, power=lambda t: 1.0):
    """A travelling wave from the head to the filaments (`beats` per clip): hardly there at the head and `amp` at the
    tail fan, each segment behind the one before it, as an eel swims. The fins ripple front to back, the right side
    `fin_skew` of a cycle behind the left (a ray's ripple, never mirrored), and over that all eight beat as wings do
    (`flap` degrees, `flaps` times a clip), each pair after the one ahead of it and swept back on the push; the body
    rises (`bob`) and draws forward (`surge`) on each push. Filaments are a further beat behind the fan and stream back
    `stream` degrees (negative: down into the tears). `power` (0 to 1 over the clip) lets it stop stroking and glide."""
    flaps = flaps or beats
    pw = lambda t, d=0.0: power((t - d * L / beats / TAU) % L)      # the strength reaches the tail as late as the wave does
    w = lambda t, ph=0.0: pw(t, ph) * math.sin(TAU * beats * t / L - ph)
    f = lambda t, i=0: pw(t, 0.5 * i) * beat(flaps * t / L - 0.09 * i)
    push = lambda t: pw(t) * math.sin(TAU * flaps * t / L - 1.9)    # after the wings go down
    b = {"root": {"rotation": lambda t: [pitch - 0.10 * flap * f(t, 1), 0, roll * w(t, 0.4)],
                  "position": lambda t: [0, bob * push(t), -surge * push(t - 0.05)]}}
    for i, bone in enumerate(BODY):
        a = amp * (head + (1 - head) * (i / 4) ** 1.3)
        b[bone] = {"rotation": lambda t, i=i, a=a: [0.15 * a * w(t, lag * i + 1.6) + 0.07 * flap * f(t, i + 2), a * w(t, lag * i), 0.35 * a * w(t, lag * i + 0.8)]}
    b["head"] = {"rotation": lambda t: [0.08 * flap * f(t, 2), -0.8 * head * amp * w(t, -0.3), -0.5 * roll * w(t, 0.4)]}
    b["jaw"] = {"rotation": lambda t: [jaw * (1 + math.sin(TAU * t / L - 0.5)), 0, 0]}
    rip = lambda t, ph: (0.35 + 0.65 * pw(t)) * math.sin(TAU * beats * t / L - ph)
    for i, (l, r) in enumerate(FINS):
        a, g = fin * (1 + 0.12 * i), flap * (1 - 0.14 * i)
        b[l] = {"rotation": lambda t, i=i, a=a, g=g: [0.35 * g * f(t, i + 2), -sweep + 0.25 * a * rip(t, fin_lag * i + 1.2) + 0.45 * g * f(t, i + 2.5),
                                                      -(fin_up + a * rip(t, fin_lag * i) + g * f(t, i))]}
        b[r] = {"rotation": lambda t, i=i, a=a, g=g: [0.35 * g * f(t, i + 2.3), sweep - 0.25 * a * rip(t, fin_lag * i + 1.2 + TAU * fin_skew) - 0.45 * g * f(t, i + 2.8),
                                                      fin_up + a * 0.94 * rip(t, fin_lag * i + TAU * fin_skew) + g * f(t, i + 0.3)]}
    for k, (fa, fb) in enumerate(FILS):
        side = (1, 0, -1)[k]
        ph = lag * len(BODY) + 0.4 * k
        b[fa] = {"rotation": lambda t, ph=ph, side=side: [stream + 0.5 * fil_amp * w(t, ph + 1.4), fil_amp * w(t, ph) + 3 * side, 0]}
        b[fb] = {"rotation": lambda t, ph=ph: [0.4 * stream + 0.7 * fil_amp * w(t, ph + 2.3), 1.3 * fil_amp * w(t, ph + 0.9), 0]}
    return b


# ------------------------------------------------------------------ base states
def drift():
    """Drifting (the main idle, and its pace while it wanders at ~1.5 blocks/s): two slow strokes, the wave running out
    through the tail, then a long glide with the fins held out and only their edges rippling, the body settling lower
    until the next stroke lifts it."""
    L = 6.0
    power = lambda t: 0.16 + 0.84 * ss(0.0, 0.9, t) * (1 - ss(3.3, 4.7, t))
    b = swim(L, 9.0, beats=3, fin=6, flap=17, fil_amp=10, roll=2.2, bob=0.7, surge=0.6, jaw=2.2, stream=-3, fin_up=3, power=power)
    pos_, glide = b["root"]["position"], lambda t: ss(3.4, 5.0, t) * (1 - ss(5.2, 6.0, t))
    b["root"]["position"] = lambda t: [0, pos_(t)[1] - 0.7 * glide(t), pos_(t)[2]]
    return fresh_clip(L, b)


def swim_fast():
    """Hurrying unridden (fleeing, led; ~3 blocks/s): a strong wave, the wings driving, filaments streaming."""
    L = 4.0 / 3
    return fresh_clip(L, swim(L, 15.0, fin=9, flap=26, sweep=8, fil_amp=14, stream=-8, roll=2.5, jaw=1.5, bob=0.8, surge=0.8))


def ridden():
    """Under a rider (~5.5 blocks/s): planing a little nose-up, two long wing strokes and a glide on spread fins, the
    back kept quiet for the rider and the wave going out through the tail."""
    L = 3.0
    power = lambda t: 0.35 + 0.65 * ss(0.0, 0.4, t) * (1 - ss(1.7, 2.4, t))
    return fresh_clip(L, swim(L, 11.0, beats=2, head=0.18, fin=6, flap=24, sweep=6, fin_up=3, fil_amp=10, stream=-12, pitch=-3, roll=1.2, jaw=1.0, bob=0.4,
                              power=power))


def boost():
    """Urged on with Chorus Fruit on a Stick: it thrashes, nose up, the tail whipping, wings swept back and beating fast."""
    L = 0.8
    return fresh_clip(L, swim(L, 17.0, head=0.3, fin=9, flap=30, sweep=16, fil_amp=14, stream=-16, pitch=-6, roll=2.5, jaw=3.0, bob=0.5))


def turn(side):
    """A banking curl into the turn (side +1 right, -1 left): the head leads, the front swings into it and the rear bends
    after, the body banks like a wing, the outside fins reach up and pull while the inside ones are held low to pivot
    on, the filaments swing wide."""
    L = 2.0
    b = swim(L, 6.0, fin=6, flap=12, fil_amp=8, stream=-6, jaw=1.5, bob=0.4)
    curve = [11, -7, -9, -10, -11]
    for i, bone in enumerate(BODY):
        f = b[bone]["rotation"]
        b[bone] = {"rotation": lambda t, f=f, c=curve[i]: [f(t)[0], f(t)[1] + side * c, f(t)[2]]}
    b["head"] = {"rotation": lambda t: [-3, side * 13 + 1.5 * sn(L, t), side * 7]}     # looks where it is going, kept nearer level
    rf = b["root"]["rotation"]
    b["root"] = {"rotation": lambda t: [rf(t)[0], 0, rf(t)[2] - side * 17], "position": b["root"]["position"]}
    for i, (l, r) in enumerate(FINS):
        outer, inner = (l, r) if side > 0 else (r, l)
        up = -1 if side > 0 else 1                                                      # which way lifts the outer fin
        fo, fi = b[outer]["rotation"], b[inner]["rotation"]
        b[outer] = {"rotation": lambda t, f=fo, up=up: [f(t)[0], f(t)[1], 1.6 * f(t)[2] + 9 * up]}
        b[inner] = {"rotation": lambda t, f=fi, up=up: [f(t)[0], f(t)[1], 0.35 * f(t)[2] + 7 * up]}
    for k, (fa, fb) in enumerate(FILS):
        f = b[fa]["rotation"]
        b[fa] = {"rotation": lambda t, f=f: [f(t)[0], f(t)[1] - side * 14, 0]}
    return fresh_clip(L, b)


def leap():
    """Rising out of the tears: nose up and arched, a last wave whipping out through the tail, the wings rowing the air
    from swept back to wide, filaments hanging and fluttering, jaw open."""
    L = 1.0
    b = {"root": {"rotation": lambda t: [-17 + 2.5 * sn(L, t), 0, 3 * sn(L, t, 0.7)]},
         "head": {"rotation": lambda t: [-8 + 2 * sn(L, t, 1.0), 0, -2 * sn(L, t, 0.7)]},
         "jaw": {"rotation": lambda t: [12 + 4 * sn(L / 2, t), 0, 0]}}
    for i, bone in enumerate(BODY[1:]):
        b[bone] = {"rotation": lambda t, i=i: [5 + 2.5 * sn(L, t, -0.7 * i), (3 + 2.2 * i) * sn(L, t, -0.8 * i - 0.5), 0]}
    for i, (l, r) in enumerate(FINS):
        b[l] = {"rotation": lambda t, i=i: [0, -24 + 9 * beat(t / L - 0.09 * i - 0.2), -18 - 17 * beat(t / L - 0.09 * i)]}
        b[r] = {"rotation": lambda t, i=i: [0, 25 - 9 * beat(t / L - 0.09 * i - 0.24), 17 + 17 * beat(t / L - 0.09 * i - 0.04)]}
    for k, (fa, fb) in enumerate(FILS):
        b[fa] = {"rotation": lambda t, k=k: [-20 + 5 * sn(L / 2, t, -k), 6 * sn(L, t, -k - 3.4), 0]}
        b[fb] = {"rotation": lambda t, k=k: [-8 + 7 * sn(L / 2, t, -k - 0.9), 6 * sn(L, t, -k - 4.2), 0]}
    return fresh_clip(L, b)


def leap_fall():
    """Coming down from a leap, a glide: nose down, all eight fins spread flat to the air, tipping slowly from one wing
    to the other with the fins correcting and their edges trembling, the long body swinging after, filaments blown up
    behind, jaw open."""
    L = 2.0
    b = {"root": {"rotation": lambda t: [15 + 3 * sn(L, t, 0.6), 0, 7 * sn(L, t, 0.4)]},
         "head": {"rotation": lambda t: [-6 - 2 * sn(L, t, 0.6), -4 * sn(L, t), -5 * sn(L, t, 0.4)]},
         "jaw": {"rotation": lambda t: [16 + 3 * sn(L / 8, t), 0, 0]}}
    for i, bone in enumerate(BODY[1:]):
        b[bone] = {"rotation": lambda t, i=i: [-3 + 2 * sn(L, t, -0.6 * i), (3 + 1.3 * i) * sn(L, t, -0.6 * i - 0.5), 0]}
    for i, (l, r) in enumerate(FINS):
        b[l] = {"rotation": lambda t, i=i: [4 * sn(L, t, -0.3 * i), -10, -26 + 9 * sn(L, t, -0.35 * i - 0.2) + 2 * sn(L / 8, t, -0.6 * i)]}
        b[r] = {"rotation": lambda t, i=i: [-4 * sn(L, t, -0.3 * i), 10, 25 + 9 * sn(L, t, -0.35 * i - 0.2) - 2 * sn(L / 8, t, -0.6 * i - 1.0)]}
    for k, (fa, fb) in enumerate(FILS):
        b[fa] = {"rotation": lambda t, k=k: [22 + 5 * sn(L / 4, t, -k), 7 * sn(L, t, -k - 2.6), 0]}
        b[fb] = {"rotation": lambda t, k=k: [12 + 8 * sn(L / 4, t, -k - 1.0), 6 * sn(L, t, -k - 3.4), 0]}
    return fresh_clip(L, b)


def stranded():
    """Out of the tears: it flops, a hard flop one way and a weaker one back, the body curling into a C each time, the
    jaw gasping, fins flailing, filaments slapping; uneven, never a clean rhythm."""
    L = 2.4
    f1, f2 = bump(0.45, 0.4), bump(1.55, 0.45)
    flop = lambda t: f1(t) - 0.6 * f2(t)
    gasp = lambda t: max(0.0, math.sin(TAU * t / L * 3 + 0.4)) ** 2
    b = {"root": {"rotation": lambda t: [-4 * (f1(t) + f2(t)), 0, 22 * flop(t)], "position": lambda t: [0, 2.0 * f1(t) + 1.2 * f2(t), 0]},
         "head": {"rotation": lambda t: [-8 * gasp(t), 10 * flop(t), 0]},
         "jaw": {"rotation": lambda t: [4 + 22 * gasp(t), 0, 0]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [-3 * (f1(t - 0.04 * i) + f2(t - 0.04 * i)), -12 * (1 + 0.2 * i) * flop(t - 0.05 * i) + 3 * sn(L / 2, t, -0.6 * i), 0]}
    for i, (l, r) in enumerate(FINS):
        b[l] = {"rotation": lambda t, i=i: [0, 0, -18 * flop(t - 0.06 * i) - 10 * sn(L / 4, t, -0.7 * i)]}
        b[r] = {"rotation": lambda t, i=i: [0, 0, -18 * flop(t - 0.06 * i) + 10 * sn(L / 4, t, -0.7 * i - 1.3)]}
    for k, (fa, fb) in enumerate(FILS):
        b[fa] = {"rotation": lambda t, k=k: [14 * (f1(t - 0.12) + f2(t - 0.12)) - 6, -10 * flop(t - 0.15 - 0.03 * k), 0]}
        b[fb] = {"rotation": lambda t, k=k: [18 * (f1(t - 0.22) + f2(t - 0.22)) - 4, -14 * flop(t - 0.25 - 0.03 * k), 0]}
    return fresh_clip(L, b)


def love():
    """In love: slow rolls from side to side, the fins fluttering quick and small, filaments curling up and over."""
    L = 2.4
    b = swim(L, 6.0, fin=5, fil_amp=7, jaw=3.0)
    b["root"] = {"rotation": lambda t: [0, 0, 11 * sn(L, t)], "position": lambda t: [0, 0.6 * sn(L / 2, t), 0]}
    for i, (l, r) in enumerate(FINS):
        b[l] = {"rotation": lambda t, i=i: [0, 0, -8 - 7 * sn(L / 8, t, -0.7 * i)]}
        b[r] = {"rotation": lambda t, i=i: [0, 0, 8 + 7 * sn(L / 8, t, -0.7 * i - 1.1)]}
    for k, (fa, fb) in enumerate(FILS):
        b[fa] = {"rotation": lambda t, k=k: [16 + 8 * sn(L, t, -0.6 * k), 6 * sn(L / 2, t, -k), 0]}
        b[fb] = {"rotation": lambda t, k=k: [22 + 10 * sn(L, t, -0.6 * k - 0.8), 0, 0]}
    return fresh_clip(L, b)


def splash():
    """Action: slapping back down onto the tears from a leap. The impact runs down the body as a ripple, fins splay up
    and settle, filaments whip down and back, the jaw snaps shut."""
    L = 1.0
    hit = lambda t, d=0.0: math.exp(-max(0.0, t - d) * 4.5) * math.sin(TAU * max(0.0, t - d) * 2.2) if t > d else 0.0
    land = env(L, 0.05, 0.7)
    b = {"jaw": {"rotation": lambda t: [10 * max(0.0, 1 - t * 6), 0, 0]},
         "head": {"rotation": lambda t: [-6 * hit(t), 0, 0]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [7 * (1 + 0.2 * i) * hit(t, 0.05 * i), 0, 0]}
    for i, (l, r) in enumerate(FINS):
        b[l] = {"rotation": lambda t, i=i: [0, 0, -30 * land(t - 0.03 * i) * max(0.0, 1 - t * 1.4) + 6 * hit(t, 0.2)]}
        b[r] = {"rotation": lambda t, i=i: [0, 0, 29 * land(t - 0.04 * i) * max(0.0, 1 - t * 1.4) - 6 * hit(t, 0.22)]}
    for k, (fa, fb) in enumerate(FILS):
        b[fa] = {"rotation": lambda t, k=k: [-16 * hit(t, 0.12 + 0.03 * k), 0, 0]}
        b[fb] = {"rotation": lambda t, k=k: [-20 * hit(t, 0.2 + 0.03 * k), 0, 0]}
    return fresh_clip(L, b, loop=False)


# ------------------------------------------------------------------ idle variations (over drift)
# Each is 12 s (two drift loops), its gesture over by 8.5 s: the game holds an idle pick for a 10 s slot (config
# animation.idleSlotTicks), so a slot never ends part way through a gesture, and never starts it twice.
IDLE_LEN = 12.0
DENSE = int(IDLE_LEN * 30)


def drift_roll(base):
    """A lazy roll onto its side, showing its pale belly, the high fins lifting and the low ones pressed flat, the
    filaments draping; then back past level and settled."""
    L = IDLE_LEN
    e = env(L, 0.3, 0.3, start=0.8, end=7.2)
    back = bump(7.6, 0.6)
    mods = {"root": {"rotation": add(lambda t: [0, 0, -26 * e(t) + 5 * back(t)])},
            "head": {"rotation": add(lambda t: [0, 4 * e(t), 10 * e(t)])}}
    for i, (l, r) in enumerate(FINS):
        mods[l] = {"rotation": add(lambda t, i=i: [0, 0, -16 * e(t) * (1 + 0.3 * sn(2.0, t, -0.6 * i))])}
        mods[r] = {"rotation": add(lambda t: [0, 0, -12 * e(t)])}
    for k, (fa, fb) in enumerate(FILS):
        mods[fa] = {"rotation": add(lambda t: [0, 0, 14 * e(t)])}
    return over(base, L, mods, steps=DENSE)


def drift_yawn(base):
    """The jaw unhinges, slowly and too far, the head tipping back with it; held a moment with a shiver down the body,
    fins splayed; then it snaps shut, quick, with a little bounce."""
    L = IDLE_LEN
    opn = env(L, 0.55, 0.08, start=1.2, end=6.0)
    hold = env(L, 0.3, 0.3, start=3.2, end=5.8)
    snap = bump(6.1, 0.12)
    shiver = lambda t: hold(t) * math.sin(TAU * t * 5)
    mods = {"jaw": {"rotation": add(lambda t: [46 * opn(t) - 5 * snap(t), 0, 0])},
            "head": {"rotation": add(lambda t: [-14 * opn(t) + 4 * snap(t), 0, 3 * shiver(t)])}}
    for i, bone in enumerate(BODY):
        mods[bone] = {"rotation": add(lambda t, i=i: [(3 - 2 * i) * opn(t) + 1.2 * shiver(t - 0.05 * i), 0, 0])}
    for l, r in FINS:
        mods[l] = {"rotation": add(lambda t: [0, -8 * opn(t), -20 * opn(t)])}
        mods[r] = {"rotation": add(lambda t: [0, 8 * opn(t), 20 * opn(t)])}
    return over(base, L, mods, steps=DENSE)


def drift_filaments(base):
    """A lure: the tail fan spreads and the filaments fan apart and ripple one after another, the head turning back
    along its body to watch them."""
    L = IDLE_LEN
    e = env(L, 0.2, 0.25, start=0.6, end=8.2)
    mods = {"tail_fan": {"rotation": add(lambda t: [0, 12 * sn(2.0, t) * e(t), 0]), "scale": mul(lambda t: [1 + 0.18 * e(t), 1, 1])},
            "head": {"rotation": add(lambda t: [0, -26 * e(t), 6 * e(t)])},
            "body_1": {"rotation": add(lambda t: [0, -8 * e(t), 0])},
            "body_4": {"rotation": add(lambda t: [0, 6 * sn(2.0, t, -0.6) * e(t), 0])}}
    for k, (fa, fb) in enumerate(FILS):
        spread = (1, 0, -1)[k]
        mods[fa] = {"rotation": add(lambda t, k=k, s=spread: [14 * e(t) * sn(1.0, t, -k * 0.8), 14 * s * e(t), 0])}
        mods[fb] = {"rotation": add(lambda t, k=k: [18 * e(t) * sn(1.0, t, -k * 0.8 - 1.0), 8 * e(t) * sn(2.0, t, -k), 0])}
    return over(base, L, mods, steps=DENSE)


def drift_dip(base):
    """It dips its head under the tears to taste them, tail and filaments tipping up out of the surface, holds there,
    then comes back up with a shake and a gulp."""
    L = IDLE_LEN
    dip = env(L, 0.3, 0.3, start=1.0, end=6.4)
    shake = lambda t: math.exp(-max(0.0, t - 6.2) * 2.5) * math.sin(TAU * (t - 6.2) * 3.0) if t > 6.2 else 0.0
    gulp = bump(6.9, 0.25)
    mods = {"root": {"rotation": add(lambda t: [16 * dip(t), 0, 5 * shake(t)]), "position": add(lambda t: [0, -1.5 * dip(t), 0])},
            "head": {"rotation": add(lambda t: [8 * dip(t), 3 * shake(t - 0.1), 0])},
            "jaw": {"rotation": add(lambda t: [6 * dip(t) * (0.5 + 0.5 * sn(1.4, t)) + 14 * gulp(t), 0, 0])}}
    for i, bone in enumerate(BODY[1:]):
        mods[bone] = {"rotation": add(lambda t, i=i: [-3 * dip(t), 4 * shake(t - 0.08 * (i + 1)), 0])}
    for l, r in FINS:
        mods[l] = {"rotation": add(lambda t: [0, 0, 8 * dip(t)])}
        mods[r] = {"rotation": add(lambda t: [0, 0, -8 * dip(t)])}
    for k, (fa, fb) in enumerate(FILS):
        mods[fa] = {"rotation": add(lambda t: [10 * dip(t) + 6 * shake(t - 0.3), 0, 0])}
        mods[fb] = {"rotation": add(lambda t: [8 * dip(t) + 8 * shake(t - 0.4), 0, 0])}
    return over(base, L, mods, steps=DENSE)


# ------------------------------------------------------------------ moods
# Pose functions (posekit): drift's first pose with a gesture on top that starts and ends at nothing.
DL = 6.0


def rest_pose(clip):
    b = Base(clip)
    out = {}
    for bone, ch in b.tracks:
        out.setdefault(bone, {})[ch] = b.at(bone, ch, 0.0)
    return out


def fins(p, i, up=0.0, back=0.0, up_r=None, back_r=None):
    """Fin pair i (0 front .. 3) raised by `up` degrees and swept back by `back` (_r: the right one's, if not the same)."""
    rot(p, FINS[i][0], 0, -back, -up)
    rot(p, FINS[i][1], 0, back if back_r is None else back_r, up if up_r is None else up_r)


def spine(p, pitch=lambda i: 0.0, yaw=lambda i: 0.0, roll=lambda i: 0.0):
    """The chain behind the front segment (i 1 .. 4, the fan last): pitch lifts what is behind it, yaw swings it left."""
    for i in range(1, 5):
        rot(p, BODY[i], pitch(i), yaw(i), roll(i))


def asleep(r, t):
    """Awash and asleep: sunk low, listing onto one flank and bent in a loose hook, chin down, jaw hanging, fins trailing
    with a slow ripple still running along them, filaments adrift; one breath lifts and lowers the whole long body."""
    p = pk.merge(r)
    b = math.sin(TAU * t / DL)
    late = lambda d: math.sin(TAU * t / DL - d)
    pos(p, "root", 0.5 * late(1.5), -1.25 + 0.75 * b, 0)
    rot(p, "root", 1.2 * late(0.8), 0, 11 + 3.0 * late(0.4))
    rot(p, "body_1", 0, 3 + 1.2 * late(0.5), 0)
    rot(p, "head", 6 + 2.6 * late(0.9), 13 + 1.5 * late(0.6), -4)
    gulp = bump(4.3, 0.3)(t) + 0.6 * bump(4.85, 0.25)(t)
    rot(p, "jaw", 3.5 + 2.5 * late(1.4) + 9 * gulp, 0, 0)
    spine(p, lambda i: -0.2 + 0.9 * late(0.5 + 0.5 * i), lambda i: 6.5 + 1.0 * i + 1.6 * late(0.6 + 0.55 * i), lambda i: -1.0)
    for i in range(4):
        fins(p, i, -17 + 6.5 * late(0.9 + 0.7 * i), 16 + 2 * i, -21 + 6.5 * late(1.9 + 0.7 * i), 20 + 2 * i)
    for k, (fa, fb) in enumerate(FILS):
        rot(p, fa, 8 + 4 * late(2.2 + 0.5 * k), 7 - 5 * k + 6 * late(2.6 + 0.5 * k), 0)
        rot(p, fb, 3 + 7 * late(3.0 + 0.5 * k), 9 - 4 * k + 9 * late(3.4 + 0.5 * k), 0)
    return p


def between(a, b, w):
    """Pose a to pose b, each bone by its own weight w(bone)."""
    out = {}
    for bone in set(a) | set(b):
        k = w(bone)
        out.update(pk.merge({bone: a.get(bone, {})}, {bone: b.get(bone, {})}, weights=[1 - k, k]))
    return out


ORDER = {**{b: i for i, b in enumerate(["head", "jaw"])}, **{b: 1 + i for i, b in enumerate(BODY)},
         **{f: 1.5 + i for i, pair in enumerate(FINS) for f in pair}, **{f: 6 + 0.7 * j + 0.3 * k for k, pair in enumerate(FILS) for j, f in enumerate(pair)}, "root": 1.0}


def doze_in(r):
    """The jaw drops open far too wide, the head going back with it; it shuts slowly, it stirs its length from side to
    side once to get comfortable, and the sleep goes down it from the head: each fin folds in its turn, last the filaments."""
    d = asleep(r, 0.0)
    L = 2.0

    def f(t):
        p = between(r, d, lambda b: sst(0.62 + 0.075 * ORDER[b], 1.38 + 0.075 * ORDER[b], t))
        yawn = arrive(t, 0.05, 0.48, 0.07, 2.0, 5.0) * (1 - sst(0.62, 0.98, t))
        rot(p, "jaw", 44 * yawn, 0, 0)
        rot(p, "head", -17 * yawn, 0, 5 * yawn)
        rot(p, "body_1", -4 * yawn, 0, 0)
        pos(p, "root", 0, 1.1 * yawn, 0)
        stir = lambda dt: math.sin(TAU * (t - dt - 0.45) / 0.8) * window(t - dt, 0.45, 0.7, 0.9, 1.3)
        rot(p, "head", 0, -7 * stir(0.0), 0)
        spine(p, lambda i: 1.6 * yawn, lambda i: (6 + 1.3 * i) * stir(0.06 * i))
        rot(p, "root", 0, 0, -7 * stir(0.1) + 3.5 * settle(t, 1.4, 1.0, 1.4, 5.0))
        for i in range(4):
            k = window(t - 0.035 * i, 0.1, 0.45, 0.58, 0.95)
            fins(p, i, 21 * k + 5 * stir(0.05 * i), -9 * k, 18 * k - 5 * stir(0.05 * i), -8 * k)
        for k, (fa, fb) in enumerate(FILS):
            rot(p, fa, 9 * window(t, 0.2, 0.55, 0.65, 1.1), 12 * stir(0.30 + 0.03 * k), 0)
            rot(p, fb, 8 * window(t, 0.28, 0.62, 0.7, 1.2), 17 * stir(0.42 + 0.03 * k), 0)
        return p
    return pk.clip(L, f, loop="hold", fps=36)


def wake(r):
    """Woken: the whole body whips from its hook to the other side and slaps straight, jaw snapping, up out of the tears;
    then it arches, every fin at full stretch, and a shudder runs off it from nose to filaments."""
    d = asleep(r, 0.0)
    L = 1.6

    def f(t):
        out = 1 - sst(1.36, L, t)
        p = between(d, r, lambda b: ss(0.01 + 0.012 * ORDER[b], 0.24 + 0.03 * ORDER[b], t))
        whip = lambda dt: bump(0.17 + dt, 0.17)(t) - 0.35 * bump(0.38 + dt, 0.15)(t)
        rot(p, "head", -10 * bump(0.09, 0.09)(t), 13 * whip(0.0), 0)
        rot(p, "jaw", 21 * bump(0.08, 0.08)(t) + 13 * bump(0.27, 0.09)(t), 0, 0)
        spine(p, lambda i: 2.5 * bump(0.14 + 0.03 * i, 0.15)(t), lambda i: -(8 + 2 * i) * whip(0.035 * i))
        pos(p, "root", 0, 4.6 * window(t, 0.04, 0.2, 0.24, 0.5), 0)
        rot(p, "root", -5 * window(t, 0.03, 0.16, 0.2, 0.42), 0, -8 * whip(0.05))
        arch = window(t, 0.42, 0.72, 0.8, 1.06)
        rot(p, "root", 5 * arch, 0, 0)
        rot(p, "head", -21 * arch, 0, 0)
        rot(p, "jaw", 17 * arch, 0, 0)
        spine(p, lambda i: 5.0 * window(t, 0.44 + 0.03 * i, 0.74 + 0.03 * i, 0.8 + 0.03 * i, 1.1 + 0.02 * i))
        sh = lambda dt: window(t - dt, 0.86, 0.96, 1.06, 1.3) * math.sin(TAU * (t - dt - 0.86) / 0.17) * out
        rot(p, "head", 0, 7 * sh(0.0), 8 * sh(0.02))
        rot(p, "root", 0, 0, 4 * sh(0.04))
        spine(p, yaw=lambda i: (4.5 + i) * sh(0.045 * i), roll=lambda i: 2.0 * sh(0.045 * i + 0.03))
        for i in range(4):
            up = 27 * bump(0.16 + 0.02 * i, 0.16)(t) + 30 * window(t, 0.45 + 0.03 * i, 0.72 + 0.03 * i, 0.8 + 0.03 * i, 1.08 + 0.03 * i)
            fins(p, i, up + 10 * sh(0.05 * i), -9 * arch, up * 0.93 - 10 * sh(0.05 * i + 0.03), -9 * arch)
        for k, (fa, fb) in enumerate(FILS):
            rot(p, fa, 9 * arch - 6 * whip(0.2), -15 * whip(0.18) + 11 * sh(0.22 + 0.02 * k), 0)
            rot(p, fb, 6 * arch, -22 * whip(0.26) + 17 * sh(0.27 + 0.02 * k), 0)
        return p
    return pk.clip(L, f, loop=False, fps=40)


def perk(r):
    """Something heard through the tears: the head comes up and round, every fin stands, front pair first, the filaments
    lift stiff behind; it hangs without a ripple; then it lets them down."""
    def f(t):
        k = (ss(0.0, 0.075, t) + 0.3 * settle(t, 0.075, 1.0, 5.0, 13.0)) * (1 - sst(0.36, 0.6, t))
        late = lambda d: (ss(d, d + 0.085, t) + 0.32 * settle(t, d + 0.085, 1.0, 4.6, 11.0)) * (1 - sst(0.4, 0.6, t))
        p = pk.merge(r)
        rot(p, "head", -15 * k, 15 * k, -6 * k)
        rot(p, "jaw", -2 * k + 5 * bump(0.05, 0.05)(t), 0, 0)
        rot(p, "body_1", -4 * k, 3 * k, 0)
        pos(p, "root", 0, 1.1 * k, 0)
        spine(p, lambda i: 2.0 * late(0.01 * i))
        for i in range(4):
            fins(p, i, 29 * late(0.012 * i), -7 * late(0.012 * i), 25 * late(0.012 * i + 0.012), -6 * late(0.012 * i))
        for j, (fa, fb) in enumerate(FILS):
            rot(p, fa, 13 * late(0.045 + 0.012 * j), 0, 0)
            rot(p, fb, 13 * late(0.075 + 0.012 * j), 0, 0)
        return p
    return pk.clip(0.6, f, loop=False, fps=50)


def look_up(r):
    """Something goes over: its tail sinks, the front rears out of the tears, and the blind-looking head follows it across,
    jaw a little open, the long body bending after the head a beat behind; then it slides back down."""
    L = 2.5

    def f(t):
        e = arrive(t, 0.0, 0.55, 0.07, 1.5, 5.0) * (1 - sst(1.9, 2.42, t))
        tr = lambda q: (-1 + 2 * sst(0.45, 1.75, q)) * sst(0.1, 0.52, q) * (1 - sst(1.9, 2.4, q))
        fade = 1 - sst(2.3, 2.5, t)
        p = pk.merge(r)
        pos(p, "root", 0, -1.0 * e, 0)
        rot(p, "root", -5 * e, 0, 7 * tr(t))
        rot(p, "body_1", -8 * e, 6 * tr(t - 0.05) * fade, 0)
        rot(p, "head", -24 * e, 21 * tr(t), 7 * tr(t))
        rot(p, "jaw", 10 * e + 3 * e * math.sin(TAU * t / 0.7), 0, 0)
        spine(p, lambda i: (6.5 if i == 1 else 2.6) * e, lambda i: -4.5 * tr(t - 0.08 * i) * fade)
        for i in range(4):
            q = 7 * math.sin(TAU * t / 0.8 - 0.8 * i) * e
            fins(p, i, 9 * e + q - 6 * tr(t) * (i < 2), 0, 9 * e - 7 * math.sin(TAU * t / 0.8 - 0.8 * i - 1.2) * e + 6 * tr(t) * (i < 2), 0)
        for k, (fa, fb) in enumerate(FILS):
            rot(p, fa, 3 * e, -10 * tr(t - 0.4 - 0.04 * k) * fade, 0)
            rot(p, fb, 4 * e, -14 * tr(t - 0.52 - 0.04 * k) * fade, 0)
        return p
    return pk.clip(L, f, loop=False, fps=24)


def cower(r):
    """Afraid: it goes down flat and hooks round on itself, tail toward its face, fins clamped to its sides, chin pressed
    down and jaw shut tight, filaments wrapped in; a shiver runs over all of it."""
    def f(t):
        sh = lambda ph=0.0: math.sin(TAU * 10 * t + ph)
        h = lambda ph=0.0: math.sin(TAU * 2 * t + ph)
        p = pk.merge(r)
        p["jaw"] = {}
        pos(p, "root", 0.4 * sh(), -1.1 + 0.4 * h() + 0.12 * sh(1.3), 0)
        rot(p, "root", 0, 0, 1.3 * sh(0.6) + 1.2 * h(1.0))
        rot(p, "body_1", 2.0, 8 + 0.4 * sh(0.5), 0)
        rot(p, "head", 4 + 1.0 * h(-0.6), 17 + 1.2 * sh(1.2), 1.3 * sh(2.0))
        rot(p, "jaw", -1 + 1.0 * sh(2.4), 0, 0)
        spine(p, lambda i: 0.6, lambda i: 17 + 3.5 * i + 0.7 * sh(0.8 * i) + 1.0 * h(-0.5 * i))
        for i in range(4):
            fins(p, i, -46 + 3 * sh(0.9 * i), 26 + 1.5 * h(-0.4 * i), -52 + 3 * sh(0.9 * i + 1.6), 24)
        for k, (fa, fb) in enumerate(FILS):
            rot(p, fa, 2 + 1.5 * sh(1.0 + k), 25 - 3 * k + 1.8 * sh(0.4 + k), 0)
            rot(p, fb, 2 * sh(2.0 + k), 38 - 4 * k + 2.4 * sh(1.4 + k), 0)
        return p
    return pk.clip(1.0, f, fps=50)


def greet(r):
    """To another of its kind: it rises and dips its head twice, clacking its jaw at the bottom of each, and with each a
    wave of raised fins runs back along it like a hand down piano keys and flicks out at the filaments."""
    L = 1.2

    def f(t):
        out = 1 - sst(1.04, L, t)
        lift = bump(0.15, 0.15)(t) + 0.8 * bump(0.58, 0.15)(t)
        nod = bump(0.36, 0.16)(t) + 0.85 * bump(0.80, 0.17)(t)
        clack = bump(0.27, 0.09)(t) - 0.4 * bump(0.38, 0.05)(t) + bump(0.70, 0.09)(t) - 0.4 * bump(0.81, 0.05)(t)
        p = pk.merge(r)
        rot(p, "head", -20 * lift + 15 * nod, 0, 5 * lift - 4 * nod)
        rot(p, "jaw", 19 * clack, 0, 0)
        rot(p, "body_1", -6 * lift + 4 * nod, 0, 0)
        pos(p, "root", 0, 1.9 * lift - 0.7 * nod, 1.0 * lift - 2.2 * nod)
        w = lambda dt: bump(0.18 + dt, 0.17)(t) + 0.9 * bump(0.62 + dt, 0.16)(t)
        spine(p, lambda i: (4.0 if i == 1 else 2.6) * w(0.07 * i) - 2.6 * w(0.07 * i + 0.17) * out)
        for i in range(4):
            q = w(0.075 * i) * out
            fins(p, i, 37 * q, -11 * q, 33 * w(0.075 * i + 0.02) * out, -10 * q)
        for k, (fa, fb) in enumerate(FILS):
            rot(p, fa, 16 * w(0.30 + 0.02 * k) * out, 0, 0)
            rot(p, fb, 22 * w(0.37 + 0.02 * k) * out, 0, 0)
        return p
    return pk.clip(L, f, loop=False, fps=40)


UP, DOWN = 0.36, 1.2  # play: out of the tears, back on them


def play(r):
    """It sinks and coils, bursts out of the tears in a leap, rolls right over in the air with its fins thrown wide, and
    comes down flat: the slap runs down it and throws the filaments up, and it wags its length, pleased."""
    L = 2.0
    from animcheck import Rig
    import numpy as np
    rig = Rig(M)
    mid = np.array([0.0, 4.0, 0.0, 1.0])

    def f(t):
        out = 1 - sst(1.74, L, t)
        u = pk.clamp((t - UP) / (DOWN - UP))
        air = math.sin(math.pi * u)
        coil = window(t, 0.0, 0.24, 0.27, 0.4)
        turn = -360 * sst(UP + 0.1, DOWN - 0.04, t)
        p = pk.merge(r)
        base = p["root"]["rotation"]
        pitch = 7 * coil - 21 * window(t, 0.28, 0.44, 0.5, 0.82) + 17 * window(t, 0.74, 1.02, 1.08, 1.24)
        a = [base[0] + pitch, base[1], base[2] + turn]
        # it rolls about the middle of its body, not its belly
        q = rig.local("root", a, (0, 0, 0), (1, 1, 1)) @ mid - rig.local("root", [a[0], a[1], base[2]], (0, 0, 0), (1, 1, 1)) @ mid
        p["root"]["rotation"] = a
        slap = settle(t, DOWN - 0.02, 1.0, 2.2, 5.0) * out
        pos(p, "root", float(q[0]), -1.6 * coil + 13.0 * 4 * u * (1 - u) - float(q[1]) - 1.9 * slap, 2.0 * coil - 2.5 * air)
        rot(p, "head", -9 * coil - 10 * window(t, 0.3, 0.45, 0.6, 0.85) + 9 * window(t, 0.85, 1.0, 1.06, 1.2) - 9 * slap, 0, 0)
        rot(p, "jaw", 17 * window(t, 0.36, 0.55, 0.85, 1.12) + 9 * bump(1.42, 0.12)(t), 0, 0)
        wag = lambda dt: window(t - dt, 1.28, 1.42, 1.55, 1.85) * math.sin(TAU * (t - dt - 1.28) / 0.3) * out
        spine(p, lambda i: -1.0 * coil + 5.0 * window(t, 0.36 + 0.04 * i, 0.55 + 0.04 * i, 0.72 + 0.04 * i, 1.0 + 0.03 * i)
              - 4.5 * window(t, 0.86, 1.04, 1.08, 1.2) - 7 * settle(t, DOWN + 0.04 * i, 1.0, 2.4, 5.0) * out,
              lambda i: (9 if i % 2 else -9) * coil + (6 + 1.5 * i) * wag(0.05 * i))
        rot(p, "body_1", 0, -5 * coil, 0)
        rot(p, "head", 0, 5 * coil - 8 * wag(0.0), 6 * wag(0.05))
        for i in range(4):
            wide = window(t - 0.03 * i, 0.34, 0.48, 0.98, 1.2)
            beat = -40 * bump(0.33 + 0.02 * i, 0.10)(t) + 18 * settle(t, DOWN + 0.03 * i, 1.0, 2.3, 4.5) * out
            fins(p, i, -20 * coil + 24 * wide + beat + 8 * wag(0.05 * i), 14 * coil - 14 * wide,
                 -18 * coil + 21 * wide + 0.94 * beat - 8 * wag(0.05 * i + 0.03), 14 * coil - 14 * wide)
        for k, (fa, fb) in enumerate(FILS):
            fling = -11 * window(t, 0.4, 0.56, 0.66, 0.9) + 17 * window(t, 0.9, 1.1, 1.14, 1.42)
            rot(p, fa, fling - 13 * settle(t, DOWN + 0.16 + 0.02 * k, 1.0, 2.2, 4.5) * out, 12 * wag(0.28 + 0.02 * k), 0)
            rot(p, fb, 1.2 * fling - 18 * settle(t, DOWN + 0.24 + 0.02 * k, 1.0, 2.2, 4.5) * out, 17 * wag(0.34 + 0.02 * k), 0)
        return p
    return pk.clip(L, f, loop=False, fps=40)


LANDS = 1.15  # slam: down flat (alive/PodGuard.LANDS)


def slam(r):
    """Standing up for its pod: it sinks, heaves its front half up out of the tears with every fin thrown wide and its jaw hanging,
    shivers there, and comes down flat; the blow runs down it and whips its filaments up."""
    L = 2.0

    def f(t):
        out = 1 - sst(1.7, L, t)
        dip = window(t, 0.0, 0.16, 0.2, 0.42)
        up = sst(0.2, 0.72, t) * (1 - sst(1.03, LANDS, t))
        sh = math.sin(TAU * 11 * t) * window(t, 0.6, 0.75, 1.0, 1.08)
        hit = settle(t, LANDS, 1.0, 2.2, 4.5) * out
        p = pk.merge(r)
        rot(p, "root", 8 * dip - 40 * up + 7 * hit, 0, 1.2 * sh)
        pos(p, "root", 0, -2.0 * dip + 8.0 * up - 2.2 * hit, 3.0 * up)
        rot(p, "head", 6 * dip - 4 * up + 22 * window(t, 1.0, 1.1, 1.16, 1.4) * out - 7 * hit, 0, 1.5 * sh)
        rot(p, "jaw", 30 * up + 12 * hit, 0, 0)
        # its tail stays down on the tears as the front of it rises
        spine(p, lambda i: 9.5 * up * (1.25 - 0.15 * i) - 8 * settle(t, LANDS + 0.05 * i, 1.0, 2.3, 4.5) * out)
        for i in range(4):
            late = 0.04 * i
            wide = sst(0.25 + late, 0.75 + late, t) * (1 - sst(1.0, LANDS, t))
            flap = -34 * window(t, 1.02, LANDS, LANDS + 0.05, 1.45) + 16 * settle(t, LANDS + 0.08 + late, 1.0, 2.2, 4.5) * out
            fins(p, i, 46 * wide + flap + 3 * sh, -14 * wide)
        for k, (fa, fb) in enumerate(FILS):
            rot(p, fa, 10 * up - 22 * settle(t, LANDS + 0.18 + 0.02 * k, 1.0, 2.2, 4.0) * out, 0, 0)
            rot(p, fb, 12 * up - 28 * settle(t, LANDS + 0.26 + 0.02 * k, 1.0, 2.2, 4.0) * out, 0, 0)
        return p
    return pk.clip(L, f, loop=False, fps=40)


def end_turn(clip, bone, at):
    """A whole turn is over at `at`: from there on the turn is taken off (the same pose), so nothing has it to unwind."""
    keys = clip["bones"][bone]["rotation"]
    flat = lambda v: {"post": {"vector": v}, "lerp_mode": "linear"}
    out = {}
    unwound = lambda v: [round(x - 360 * round(x / 360), 3) for x in v]
    for k in sorted(keys, key=float):
        v = keys[k]["post"]["vector"]
        if float(k) < at:
            out[k] = keys[k]
        elif "%.4f" % (float(k) + 0.0002) not in out and not any(float(j) > at for j in out):
            out[k] = flat(v)
            out["%.4f" % (float(k) + 0.0002)] = flat(unwound(v))
        else:
            out[k] = flat(unwound(v))
    clip["bones"][bone]["rotation"] = out
    return clip


def moods(main_idle):
    r = rest_pose(main_idle)
    c = {"doze": pk.clip(DL, lambda t: asleep(r, t), fps=15), "cower": cower(r)}
    c["doze_in"] = pin(doze_in(r), main_idle, c["doze"])
    c["wake"] = pin(wake(r), c["doze"], main_idle)
    for name, fn in (("perk", perk), ("look_up", look_up), ("greet", greet), ("play", play), ("slam", slam)):
        c[name] = pin(fn(r), main_idle, main_idle)
    end_turn(c["play"], "root", DOWN)
    report({**c, "idle": main_idle})
    return c


def main():
    main_idle = drift()
    write(M, {"drift": main_idle})
    base = base_of(M, "drift")
    clips = {"swim": swim_fast(), "ridden": ridden(), "boost": boost(), "turn_left": turn(-1), "turn_right": turn(1),
             "leap": leap(), "leap_fall": leap_fall(), "stranded": stranded(), "love": love(), "splash": splash(),
             "drift_roll": drift_roll(base), "drift_yawn": drift_yawn(base), "drift_filaments": drift_filaments(base), "drift_dip": drift_dip(base), **moods(main_idle)}
    write(M, clips)


if __name__ == "__main__":
    main()
