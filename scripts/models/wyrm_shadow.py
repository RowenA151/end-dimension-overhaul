#!/usr/bin/env python3
"""The Wyrm-shadow's generated clips (animation pass).

Usage: python3 scripts/models/wyrm_shadow.py
Kept as they are (not written here): spawn, recoil, hurt, death. Every clip below is (re)written each run.
Conventions (animation JSON): +X pitches a bone nose-down (a bone pointing back lifts its tip), +Y turns it to the
creature's right, +Z lifts its right side; a left skirt rises on -Z, a right one on +Z; the head toward -z.

Who it is: the shade a Wyrm casts, come loose and hunting on its own: a flat inky manta with a skirt of five panels a
side and a whip tail. It flies like a ray swims: one slow wave rolling down each skirt from the head to the tail, the
body rising a little on each downstroke and the tail trailing a beat behind. It never perches; its rests are in the
glide itself (a ripple shaken down the skirts, a lazy roll, a snap at nothing, a long held soar). Turning, it banks
into the turn, the inner skirt held and the outer one working; diving, it folds into a dart; after a strike it climbs
away on deep, heavy beats.
"""
import json
import math
import os

from animlib import ROOT, TAU, add, base_of, bump, closing, env, fresh, load, over, write

M = "wyrm_shadow"
BODY = ["body_%d" % i for i in range(1, 6)]
N = 5


def clip(L, b, loop=True, rate=30):
    """A clip from rest of functions of t only ({bone: {channel: fn(t)}}), sampled `rate` times a second."""
    return fresh(L, {bone: {ch: (lambda f: (lambda t, _b: f(t)))(fn) for ch, fn in chans.items()} for bone, chans in b.items()},
                 loop=loop, steps=max(16, int(round(L * rate))))


def skirt(side, i, up):
    """A skirt panel's rotation for `up` degrees of lift (a left panel rises on -Z, a right one on +Z)."""
    return [0, 0, -up if side == "left" else up]


def fly(L, flap, beats=1, lag=0.55, base_lift=0.0, left=1.0, right=1.0, sweep=0.0, undulate=3.0, bob=0.5,
        tail=6.0, jaw=2.0, head_pitch=0.0, bank=0.0, curve=0.0, stroke=0.62):
    """A ray's flight: each skirt panel `lag` radians behind the one before, its lift `flap` degrees (larger mid-skirt,
    `left`/`right` scaling each side, `base_lift` held up or down), the downstroke a little quicker than the upstroke
    (`stroke` of the cycle is the upstroke), the body pitching in a small wave with the beat and rising a little on each
    downstroke, the tail trailing; `bank` rolls it (+ lifts its right side), `curve` bends it (+ curls the tail to the
    right, the head looking left: a left turn), `sweep` swings the panels back (a dart)."""
    def w(t, ph=0.0):
        # an asymmetric beat: rises over `stroke` of the cycle, falls (the power stroke) over the rest
        u = (beats * t / L - ph / TAU) % 1.0
        return -math.cos(math.pi * u / stroke) if u < stroke else math.cos(math.pi * (u - stroke) / (1 - stroke))
    sm = lambda t, ph=0.0: math.sin(TAU * beats * t / L - ph)
    b = {"root": {"position": lambda t: [0, bob * -w(t, 0.9), 0], "rotation": lambda t: [0, 0, bank]}}
    shape = [0.75, 1.0, 1.05, 0.9, 0.7]
    for i in range(N):
        a = flap * shape[i]
        b["skirt_left_%d" % (i + 1)] = {"rotation": lambda t, i=i, a=a: [0, sweep * (i + 1) / N, -(base_lift + left * a * w(t, lag * i))]}
        b["skirt_right_%d" % (i + 1)] = {"rotation": lambda t, i=i, a=a: [0, -sweep * (i + 1) / N, base_lift + right * a * w(t, lag * i)]}
        b[BODY[i]] = {"rotation": lambda t, i=i: [undulate * (0.5 if i == 0 else 1) * sm(t, lag * i + 1.2), curve * (0.4 if i == 0 else 1), 0]}
    b["head"] = {"rotation": lambda t: [head_pitch - 0.6 * undulate * sm(t, 0.6), -2.6 * curve, 0]}
    b["jaw"] = {"rotation": lambda t: [jaw * (1 + sm(t, 2.0)), 0, 0]}
    b["tail_1"] = {"rotation": lambda t: [tail * sm(t, lag * N + 1.4), 1.6 * curve, 0]}
    b["tail_2"] = {"rotation": lambda t: [1.3 * tail * sm(t, lag * N + 2.2), 2.0 * curve, 0]}
    return b


# ------------------------------------------------------------------ flight
def glide():
    """Its cruise (~5 blocks/s): slow beats rolling down the skirts, the body lifting on each downstroke."""
    return clip(2.4, fly(2.4, 20, undulate=3.0, bob=0.55, tail=7))


def circle_left():
    """Turning left: banked into the turn (the left side down), the body curved round it, the head looking in; the
    inner (left) skirt held, the outer one working."""
    return clip(2.4, fly(2.4, 18, left=0.45, right=1.25, base_lift=2, bank=16, curve=2.5, undulate=2.2, tail=5))


def circle_right():
    return clip(2.4, fly(2.4, 18, left=1.25, right=0.45, base_lift=2, bank=-16, curve=-2.5, undulate=2.2, tail=5))


def swoop():
    """The dive: folded into a dart (panels swept back and lifted, only their tips fluttering), head down, jaw opening."""
    L = 0.8
    b = fly(L, 5, beats=2, lag=0.9, base_lift=16, sweep=10, undulate=1.2, bob=0.1, tail=9, jaw=0, head_pitch=10)
    b["jaw"] = {"rotation": lambda t: [16 + 4 * math.sin(TAU * t / L), 0, 0]}
    return clip(L, b)


def climb():
    """Climbing away after a strike: deep, heavy beats, the head up and the tail hanging."""
    L = 1.2
    b = fly(L, 34, lag=0.45, base_lift=-2, undulate=5, bob=1.1, tail=10, jaw=0.5, head_pitch=-8, stroke=0.58)
    b["tail_1"]["rotation"] = (lambda f: lambda t: [f(t)[0] + 8, 0, 0])(b["tail_1"]["rotation"])
    return clip(L, b)


# ------------------------------------------------------------------ idles (glide variations, within one 10 s idle slot)
GL = 2.4
VL = 9.6  # four glide cycles: each variation ends where the glide begins, its gesture over by ~8.5 s


def var(mods):
    return over(base_of(M, "glide"), VL, mods, loop=False, steps=int(VL * 30))


def glide_ripple():
    """A shiver shaken down both skirts from the head to the tail, as a ripple goes down a flag."""
    e = env(VL, 0.1, 0.25, 2.0, 6.0)
    mods = {}
    for i in range(N):
        r = lambda t, i=i: 9 * e(t) * math.sin(TAU * (t * 3.2) - 1.1 * i)
        mods["skirt_left_%d" % (i + 1)] = {"rotation": add(lambda t, r=r: [0, 0, -r(t)])}
        mods["skirt_right_%d" % (i + 1)] = {"rotation": add(lambda t, r=r: [0, 0, r(t)])}
    mods["tail_2"] = {"rotation": add(lambda t: [0, 14 * e(t) * math.sin(TAU * t * 3.2 - 6), 0])}
    return var(mods)


def glide_roll():
    """A slow, lazy roll to one side and back, the lower skirt curling under, the head staying level."""
    r = lambda t: 22 * (bump(4.0, 2.6)(t) - 0.45 * bump(7.2, 1.4)(t))
    mods = {"root": {"rotation": add(lambda t: [0, 0, -r(t)])},
            "head": {"rotation": add(lambda t: [0, 0, 0.6 * r(t)])}}
    for i in range(N):
        mods["skirt_left_%d" % (i + 1)] = {"rotation": add(lambda t: [0, 0, 0.35 * r(t)])}
        mods["skirt_right_%d" % (i + 1)] = {"rotation": add(lambda t: [0, 0, 0.2 * r(t)])}
    return var(mods)


def glide_snap():
    """A snap at nothing (a mote, a scent): head dips and turns, the jaw gapes and claps twice."""
    look = bump(3.4, 1.4)
    jaw = lambda t: 34 * (bump(3.3, 0.18)(t) + 0.8 * bump(3.75, 0.16)(t))
    return var({"head": {"rotation": add(lambda t: [9 * look(t), 18 * look(t), 0])},
                "body_1": {"rotation": add(lambda t: [3 * look(t), 6 * look(t), 0])},
                "jaw": {"rotation": add(lambda t: [jaw(t), 0, 0])},
                "tail_1": {"rotation": add(lambda t: [0, -8 * look(t), 0])}})


def glide_soar():
    """A long held soar: the skirts spread flat and still, only their trailing edges trembling, then beating on."""
    hold = env(VL, 0.12, 0.2, 1.6, 7.6)
    mods = {}
    for i in range(N):
        for side, s in (("left", -1), ("right", 1)):
            bone = "skirt_%s_%d" % (side, i + 1)
            mods[bone] = {"rotation": lambda t, b, s=s, i=i: [b[0], b[1], b[2] * (1 - hold(t)) + s * hold(t) * (3 + 1.2 * math.sin(TAU * t * 2.5 - i))]}
    mods["root"] = {"position": lambda t, b: [b[0], b[1] * (1 - hold(t)) - 0.6 * hold(t) * t / VL, b[2]]}
    return var(mods)


# ------------------------------------------------------------------ reactions
def struck(g, h, shake=lambda t: 0.0):
    """The strike's one pose: `g` gaping (0 to 1: head thrown back, jaw wide, the front panels cupped forward over its prey, the
    tail stiff and high) and `h` clenched (head and spine curled down and in, panels clapped together under it, the tail whipped
    over), `shake` tossing its head from side to side."""
    b = {"root": {"rotation": lambda t: [-9 * g(t) + 12 * h(t), 0, 7 * shake(t)], "position": lambda t: [0, 1.0 * g(t) - 0.6 * h(t), 0]},
         "head": {"rotation": lambda t: [-32 * g(t) + 24 * h(t), 20 * shake(t), 9 * shake(t - 0.03)]},
         "jaw": {"rotation": lambda t: [58 * g(t) + 3 * abs(shake(t)), 0, 0]},
         "body_1": {"position": lambda t: [0, 0, 2.0 * g(t) - 3.4 * h(t)], "rotation": lambda t: [-9 * g(t) + 9 * h(t), 9 * shake(t - 0.05), 0]},
         "tail_1": {"rotation": lambda t: [22 * g(t - 0.05) + 30 * h(t - 0.08), -14 * shake(t - 0.1), 0]},
         "tail_2": {"rotation": lambda t: [14 * g(t - 0.08) + 44 * h(t - 0.12), -22 * shake(t - 0.14), 0]}}
    for i in range(N):
        d = 0.025 * i
        lift = lambda t, i=i, d=d: (34 - 4 * i) * g(t - d) - (50 - 5 * i) * h(t - d)
        ahead = lambda t, i=i, d=d: (16 - 3 * i) * g(t - d) + (10 - 2 * i) * h(t - d)
        b["skirt_left_%d" % (i + 1)] = {"rotation": lambda t, u=lift, a=ahead: [0, -a(t), -u(t)]}
        b["skirt_right_%d" % (i + 1)] = {"rotation": lambda t, u=lift, a=ahead: [0, a(t), u(t)]}
        if i:
            b[BODY[i]] = {"rotation": lambda t, i=i, d=d: [-4 * g(t - d) + 7 * h(t - d), 0, 0]}
    return b


def smooth(a, b, t):
    u = min(1.0, max(0.0, (t - a) / (b - a)))
    return u * u * (3 - 2 * u)


def gape():
    """The last of its dive: the jaws come open and its whole front opens over whoever is under it. Held, trembling, until it has them or has missed them."""
    L = 1.5
    g = lambda t: smooth(0, 0.16, t) * (1 + 0.05 * math.sin(TAU * t / 0.15))
    return clip(L, struck(g, lambda t: 0.0), loop="hold")


def bite():
    """It has them: jaws and panels clap shut at once, it curls over its prey, worries it from side to side and lets go."""
    L = 1.1
    h = lambda t: smooth(0, 0.07, t) * (1 - smooth(0.6, 0.94, t))
    shake = lambda t: math.sin(TAU * (t - 0.12) / 0.2) * smooth(0.12, 0.18, t) * (1 - smooth(0.42, 0.62, t))
    return clip(L, struck(lambda t: 1 - smooth(0, 0.07, t), h, shake), loop=False)


def bite_miss():
    """Its jaws clap on nothing: it overshoots, half curled, looks about for whoever was there and shakes itself straight."""
    L = 1.1
    h = lambda t: 0.6 * smooth(0, 0.07, t) * (1 - smooth(0.2, 0.55, t))
    look = lambda t: 1.5 * smooth(0.2, 0.36, t) - 2.6 * smooth(0.46, 0.62, t) + 1.1 * smooth(0.72, 0.94, t)
    return clip(L, struck(lambda t: 1 - smooth(0, 0.07, t), h, look), loop=False)


def flare():
    """Before a swoop it stops dead in the air and hangs there: reared upright, belly to its prey, every panel spread
    wide and high and trembling, the jaw gaping, the tail lashing. Held until it swoops (WyrmShadow stops it)."""
    L = 3.0
    up = lambda t: math.sin(min(1.0, t / 0.35) * math.pi / 2) ** 2
    b = {"root": {"rotation": lambda t: [-46 * up(t), 0, 0], "position": lambda t: [0, 1.5 * up(t) + 0.4 * math.sin(TAU * t / 1.0) * up(t), 0]},
         "head": {"rotation": lambda t: [40 * up(t), 0, 5 * up(t) * math.sin(TAU * t / 0.5)]},
         "jaw": {"rotation": lambda t: [(30 + 5 * math.sin(TAU * t / 0.25)) * up(t), 0, 0]},
         "tail_1": {"rotation": lambda t: [18 * up(t), 14 * up(t) * math.sin(TAU * t / 0.75), 0]},
         "tail_2": {"rotation": lambda t: [12 * up(t), 24 * up(t) * math.sin(TAU * t / 0.75 - 1.0), 0]}}
    for i in range(N):
        a = lambda t, i=i: up(t) * (30 - 3 * i + 3.0 * math.sin(TAU * t / 0.2 - 0.9 * i))
        for side in ("left", "right"):
            b["skirt_%s_%d" % (side, i + 1)] = {"rotation": lambda t, a=a, side=side: skirt(side, 0, a(t))}
    return clip(L, b, loop="hold")


def main():
    # "circle" (one clip, always banked left) is replaced by circle_left / circle_right
    data = load(M)
    if data["animations"].pop("animation.%s.circle" % M, None) is not None:
        with open(os.path.join(ROOT, M + ".animation.json"), "w") as f:
            json.dump(data, f)
    write(M, {"glide": glide()})  # first: the variations are built over the glide on disk
    write(M, {"circle_left": circle_left(), "circle_right": circle_right(), "swoop": swoop(),
              "climb": climb(), "glide_ripple": glide_ripple(), "glide_roll": glide_roll(), "glide_snap": glide_snap(),
              "glide_soar": glide_soar(), "gape": gape(), "bite": bite(), "bite_miss": bite_miss(), "flare": flare(), "death": closing(M, "death", 0.5, 1.2)})


if __name__ == "__main__":
    main()
