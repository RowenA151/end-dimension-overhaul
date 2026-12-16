#!/usr/bin/env python3
"""The Void Drifter's clips (animation pass): every clip but hurt and death, (re)written each run.

Usage: python3 scripts/models/void_drifter.py
Conventions (animation JSON): +X pitches a bone nose-down (a bone pointing back lifts its tip), +Y turns it to the
creature's right, +Z lifts its right side (a left fin rises on -Z, a right fin on +Z); positions in model pixels, the
head toward -z. The body is a chain body_1 (front) .. body_4, tail_fan, three filaments of two links off the fan and a
pair of fins on each body segment.

Who it is: the End's fish, wrong to look at, not cute. It drifts more than it swims, a slow undulation running from the
head to the filaments, its fins rippling like a ray's (front to back, left and right out of step). Ridden it pulls
steadily, boosted it thrashes; a leap arcs nose-up then glides nose-down, fins spread, and slaps down. Stranded it
flops and gasps. Its idles are slow and a little unsettling: a jaw that unhinges too far, a roll that shows its belly, a
lure-like fan of its filaments, a dip of the head under the tears.
"""
import math

from animlib import TAU, add, base_of, bump, env, fresh, mul, over, sn, write

M = "void_drifter"
BODY = ["body_1", "body_2", "body_3", "body_4", "tail_fan"]
FINS = [("fin_left_%d" % i, "fin_right_%d" % i) for i in range(1, 5)]
FILS = [("filament_%d_a" % k, "filament_%d_b" % k) for k in (1, 2, 3)]


def fresh_clip(L, b, loop=True, rate=30):
    """A clip from rest of functions of t only ({bone: {channel: fn(t)}}), sampled `rate` times a second."""
    return fresh(L, {bone: {ch: (lambda f: (lambda t, _b: f(t)))(fn) for ch, fn in chans.items()} for bone, chans in b.items()},
                 loop=loop, steps=max(16, int(round(L * rate))))


def swim(L, amp, beats=1, lag=0.75, grow=0.22, pitch=0.0, roll=0.0, fin=10.0, fin_lag=0.55, fin_skew=0.37, fin_up=0.0,
         fil_amp=8.0, stream=0.0, jaw=2.0, head_counter=0.55, bob=0.0):
    """A travelling wave from the head to the filaments (`beats` per clip), fins rippling front to back with the right
    side `fin_skew` of a cycle behind the left (a ray's ripple, never mirrored), the head held steadier than the body,
    filaments a further beat behind the fan and streaming back `stream` degrees (negative: down into the tears)."""
    w = lambda t, ph=0.0: math.sin(TAU * beats * t / L - ph)
    b = {"root": {"rotation": lambda t: [pitch + 0.8 * w(t, 1.3), 0, roll * w(t, 0.4)], "position": lambda t: [0, bob * w(t, 2.0), 0]}}
    for i, bone in enumerate(BODY):
        a = amp * (1 + grow * i)
        b[bone] = {"rotation": lambda t, i=i, a=a: [0.15 * a * w(t, lag * i + 1.6), a * w(t, lag * i), 0]}
    b["head"] = {"rotation": lambda t: [0, -head_counter * amp * w(t, -0.3), 0]}
    b["jaw"] = {"rotation": lambda t: [jaw * (1 + math.sin(TAU * t / L - 0.5)), 0, 0]}
    for i, (l, r) in enumerate(FINS):
        a = fin * (1 + 0.12 * i)
        b[l] = {"rotation": lambda t, i=i, a=a: [0, 0.25 * a * w(t, fin_lag * i + 1.2), -(fin_up + a * w(t, fin_lag * i))]}
        b[r] = {"rotation": lambda t, i=i, a=a: [0, -0.25 * a * w(t, fin_lag * i + 1.2 + TAU * fin_skew), fin_up + a * 0.94 * w(t, fin_lag * i + TAU * fin_skew)]}
    for k, (fa, fb) in enumerate(FILS):
        side = (1, 0, -1)[k]
        ph = lag * len(BODY) + 0.4 * k
        b[fa] = {"rotation": lambda t, ph=ph, side=side: [stream + 0.5 * fil_amp * w(t, ph + 1.4), fil_amp * w(t, ph) + 3 * side, 0]}
        b[fb] = {"rotation": lambda t, ph=ph: [0.4 * stream + 0.7 * fil_amp * w(t, ph + 2.3), 1.3 * fil_amp * w(t, ph + 0.9), 0]}
    return b


# ------------------------------------------------------------------ base states
def drift():
    """Drifting (the main idle, and its pace while it wanders at ~1.5 blocks/s): a slow undulation, the body bobbing and
    rolling on the tears, the jaw working like gills, fins rippling, filaments trailing a beat behind."""
    L = 4.0
    b = swim(L, 3.0, fin=9, fil_amp=7, roll=1.6, bob=0.35, jaw=2.2, stream=-3)
    return fresh_clip(L, b)


def swim_fast():
    """Hurrying unridden (fleeing, led; ~3 blocks/s): a strong wave, fins sculling hard, filaments streaming."""
    L = 4.0 / 3
    return fresh_clip(L, swim(L, 8.5, fin=22, fil_amp=12, stream=-8, roll=1.0, jaw=1.5))


def ridden():
    """Under a rider (~5.5 blocks/s): a steady pull, planing a little nose-up, a long deep wave and broad fin strokes."""
    L = 1.5
    return fresh_clip(L, swim(L, 5.5, fin=17, fil_amp=9, stream=-12, pitch=-3, roll=0.8, jaw=1.0, head_counter=0.7))


def boost():
    """Urged on with Chorus Fruit on a Stick: it thrashes, nose up, the whole body whipping, fins beating fast."""
    L = 0.8
    return fresh_clip(L, swim(L, 10.0, fin=26, fil_amp=13, stream=-16, pitch=-6, roll=1.5, jaw=3.0, grow=0.28, head_counter=0.75))


def turn(side):
    """A banking curl into the turn (side +1 right, -1 left): the front swings into it and the rear bends after, the
    body rolls into it, the outside fins scull harder while the inside ones hold, the filaments swing wide."""
    L = 2.0
    b = swim(L, 2.5, fin=8, fil_amp=6, stream=-6, jaw=1.5)
    curve = [9, -5, -6, -7, -8]
    for i, bone in enumerate(BODY):
        f = b[bone]["rotation"]
        b[bone] = {"rotation": lambda t, f=f, c=curve[i]: [f(t)[0], f(t)[1] + side * c, f(t)[2]]}
    b["head"] = {"rotation": lambda t: [0, side * 6 + 1.5 * sn(L, t), side * -4]}
    rf = b["root"]["rotation"]
    b["root"] = {"rotation": lambda t: [rf(t)[0], 0, rf(t)[2] - side * 9], "position": b["root"]["position"]}
    for i, (l, r) in enumerate(FINS):
        outer, inner = (l, r) if side > 0 else (r, l)
        fo, fi = b[outer]["rotation"], b[inner]["rotation"]
        b[outer] = {"rotation": lambda t, f=fo: [f(t)[0], f(t)[1], 1.8 * f(t)[2]]}
        b[inner] = {"rotation": lambda t, f=fi: [f(t)[0], f(t)[1], 0.4 * f(t)[2]]}
    for k, (fa, fb) in enumerate(FILS):
        f = b[fa]["rotation"]
        b[fa] = {"rotation": lambda t, f=f: [f(t)[0], f(t)[1] - side * 12, 0]}
    return fresh_clip(L, b)


def leap():
    """Rising out of the tears: nose up, arched, fins swept back and spread, filaments hanging and fluttering, jaw open."""
    L = 1.0
    b = {"root": {"rotation": lambda t: [-17 + 2 * sn(L, t), 0, 1.5 * sn(L, t, 0.7)]},
         "head": {"rotation": lambda t: [-8, 0, 0]},
         "jaw": {"rotation": lambda t: [12 + 4 * sn(L / 2, t), 0, 0]}}
    for i, bone in enumerate(BODY[1:]):
        b[bone] = {"rotation": lambda t, i=i: [5 + 2 * sn(L, t, -0.7 * i), 3 * sn(L, t, -0.8 * i - 0.5), 0]}
    for i, (l, r) in enumerate(FINS):
        b[l] = {"rotation": lambda t, i=i: [0, -28, -22 - 4 * sn(L / 2, t, -0.5 * i)]}
        b[r] = {"rotation": lambda t, i=i: [0, 29, 21 + 4 * sn(L / 2, t, -0.5 * i - 0.8)]}
    for k, (fa, fb) in enumerate(FILS):
        b[fa] = {"rotation": lambda t, k=k: [-20 + 5 * sn(L / 2, t, -k), 4 * sn(L, t, -k), 0]}
        b[fb] = {"rotation": lambda t, k=k: [-8 + 7 * sn(L / 2, t, -k - 0.9), 0, 0]}
    return fresh_clip(L, b)


def leap_fall():
    """Coming down from a leap: nose down, fins spread wide like wings and trembling in the rush of air, filaments
    blown up behind, jaw open."""
    L = 1.0
    b = {"root": {"rotation": lambda t: [16 + 2 * sn(L, t), 0, 2 * sn(L, t, 0.4)]},
         "head": {"rotation": lambda t: [-6, 0, 0]},
         "jaw": {"rotation": lambda t: [16 + 3 * sn(L / 4, t), 0, 0]}}
    for i, bone in enumerate(BODY[1:]):
        b[bone] = {"rotation": lambda t, i=i: [-3 + 1.5 * sn(L, t, -0.7 * i), 2 * sn(L, t, -0.8 * i), 0]}
    for i, (l, r) in enumerate(FINS):
        b[l] = {"rotation": lambda t, i=i: [0, -10, -26 + 3 * sn(L / 4, t, -0.6 * i)]}
        b[r] = {"rotation": lambda t, i=i: [0, 10, 25 - 3 * sn(L / 4, t, -0.6 * i - 1.0)]}
    for k, (fa, fb) in enumerate(FILS):
        b[fa] = {"rotation": lambda t, k=k: [22 + 5 * sn(L / 2, t, -k), 3 * sn(L, t, -k), 0]}
        b[fb] = {"rotation": lambda t, k=k: [12 + 8 * sn(L / 2, t, -k - 1.0), 0, 0]}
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
    b = swim(L, 3.0, fin=5, fil_amp=6, jaw=3.0)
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
# Each is 12 s (three drift loops), its gesture over by 8.5 s: the game holds an idle pick for a 10 s slot (config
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


def main():
    clips = {"drift": drift()}
    write(M, clips)
    base = base_of(M, "drift")
    clips = {"swim": swim_fast(), "ridden": ridden(), "boost": boost(), "turn_left": turn(-1), "turn_right": turn(1),
             "leap": leap(), "leap_fall": leap_fall(), "stranded": stranded(), "love": love(), "splash": splash(),
             "drift_roll": drift_roll(base), "drift_yawn": drift_yawn(base), "drift_filaments": drift_filaments(base), "drift_dip": drift_dip(base)}
    write(M, clips)


if __name__ == "__main__":
    main()
