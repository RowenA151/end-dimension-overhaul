#!/usr/bin/env python3
"""The Void Mote's generated clips (animation pass; T13a's clips moved here from creature_anims.py and reworked).

Usage: python3 scripts/models/void_mote.py
Kept as they are (not written here): bottled, released, fade. Every clip below is (re)written each run.
Conventions (animation JSON): +X pitches a bone nose-down, +Y turns it to the creature's right; positions in model
pixels, the front toward -z (a moving mote is turned to face its way, so its trail streams back along +z).

The steady turning (the lattice frames against each other, the sparks round the core) is the life layer's spin
(VoidMoteLife), on the game clock: a clip never winds a bone round, so switching clips never unwinds it backwards.

Who it is: a mote of the void's light, a few pixels across: a pale core inside two lattice frames turning against
each other, three sparks circling it and a wisp of trail. It is not an animal; it is alive the way a candle flame is.
It hangs and bobs on currents nobody else feels, its core breathing light, its sparks orbiting on tilted rings. Now and
then it pulses, opens its lattice like a gyroscope, darts nervously, edges toward something to peer at it, or lets its sparks off
to chase one another round it. Moving, it leans into its way and the trail streams. Come close and it shies.
"""
import json
import math
import os

from animlib import ROOT, TAU, add, bump, env, fresh, load, mul, write

M = "void_mote"
SPARKS = ("spark_1", "spark_2", "spark_3")
DL = 4.8  # the drift: every variation is a whole number of these


def clip(L, b, loop=True, rate=30):
    """A clip from rest of functions of t only ({bone: {channel: fn(t)}}), sampled `rate` times a second."""
    return fresh(L, {bone: {ch: (lambda f: (lambda t, _b: f(t)))(fn) for ch, fn in chans.items()} for bone, chans in b.items()},
                 loop=loop, steps=max(16, int(round(L * rate))))


def s(n, t, L, ph=0.0):
    """sin of n whole cycles over L (so it loops)."""
    return math.sin(TAU * n * t / L + ph)


def drift_parts(L=DL, k=1):
    """The drift over L seconds (k drift cycles in it): the mote bobbing on a slow figure of eight, the core breathing,
    the lattice frames turning against each other and nodding, the sparks circling on tilted rings at their own
    speeds and rising and falling, the trail swaying a beat behind the bob."""
    c = lambda n: n * k  # cycles over the clip
    return {
        "root": {"position": lambda t: [0.45 * s(c(1), t, L), 0.7 * s(c(2), t, L, 0.4), 0.35 * s(c(1), t, L, 1.7)]},
        "core": {"scale": lambda t: [1 + 0.07 * s(c(3), t, L)] * 3},
        "lattice": {"rotation": lambda t: [10 * s(c(1), t, L, 0.9), 0, 6 * s(c(2), t, L)]},
        "lattice_inner": {"rotation": lambda t: [0, 0, 9 * s(c(1), t, L, 2.1)]},
        "spark_1": {"rotation": lambda t: [14, 0, 0], "position": lambda t: [0, 0.35 * s(c(3), t, L), 0]},
        "spark_2": {"rotation": lambda t: [-10, 0, 12], "position": lambda t: [0, 0.3 * s(c(2), t, L, 1.0), 0]},
        "spark_3": {"rotation": lambda t: [6, 0, -16], "position": lambda t: [0, 0.3 * s(c(3), t, L, 2.0), 0]},
        "trail": {"rotation": lambda t: [12 * s(c(2), t, L, -0.6), 0, 14 * s(c(1), t, L, -0.8)]},
    }


def drift():
    return clip(DL, drift_parts())


# ------------------------------------------------------------------ variations (9.6 s: two drifts, inside an idle slot)
VL = 2 * DL


def var(mods):
    """A variation: the drift (two cycles) with `mods` ({bone: {channel: fn(t, v) -> v}}) laid over it."""
    base = drift_parts(VL, 2)
    b = {}
    for bone in set(base) | set(mods):
        for ch in set(base.get(bone, {})) | set(mods.get(bone, {})):
            f = base.get(bone, {}).get(ch, (lambda t: [1, 1, 1]) if ch == "scale" else (lambda t: [0, 0, 0]))
            m = mods.get(bone, {}).get(ch)
            b.setdefault(bone, {})[ch] = f if m is None else (lambda f, m: lambda t: m(t, f(t)))(f, m)
    return clip(VL, b, loop=False)


def drift_pulse():
    """Three slow heartbeats of light: the core swells on each (a double beat), the lattice breathes open, the sparks
    pulled in a little and let go."""
    beat = lambda t: sum(bump(c, 0.22)(t) + 0.6 * bump(c + 0.38, 0.18)(t) for c in (2.0, 4.0, 6.0))
    return var({"core": {"scale": mul(lambda t: [1 + 0.3 * beat(t)] * 3)},
                "lattice": {"scale": mul(lambda t: [1 + 0.16 * beat(t)] * 3)},
                "lattice_inner": {"scale": mul(lambda t: [1 - 0.12 * beat(t)] * 3)},
                **{sp: {"scale": mul(lambda t: [1 + 0.4 * beat(t)] * 3)} for sp in SPARKS}})


def drift_gyre():
    """The lattice opens like a gyroscope: the two frames swing apart until they stand across each other, the sparks'
    rings tip up and widen, the core brightening; then it all folds back."""
    e = env(VL, 0.3, 0.35, 1.0, 7.5)
    return var({"lattice": {"rotation": add(lambda t: [50 * e(t), 0, 20 * e(t)])},
                "lattice_inner": {"rotation": add(lambda t: [-90 * e(t), 0, -30 * e(t)])},
                "spark_1": {"rotation": add(lambda t: [40 * e(t), 0, 0]), "position": add(lambda t: [1.0 * e(t), 0, 0])},
                "spark_2": {"rotation": add(lambda t: [0, 0, 45 * e(t)]), "position": add(lambda t: [-1.0 * e(t), 0.5 * e(t), 0])},
                "spark_3": {"rotation": add(lambda t: [-35 * e(t), 0, 0]), "position": add(lambda t: [0, -0.5 * e(t), 1.0 * e(t)])},
                "core": {"scale": mul(lambda t: [1 + 0.12 * e(t)] * 3)}})


def drift_flutter():
    """A nervous dart up and aside and a quick shiver, the trail whipping, the core shrinking, then a slow settle."""
    e = env(VL, 0.08, 0.55, 1.6, 5.4)
    sh = env(VL, 0.1, 0.4, 1.6, 3.0)
    return var({"root": {"position": add(lambda t: [1.5 * e(t), 1.8 * e(t), -0.6 * e(t)])},
                "lattice": {"rotation": add(lambda t: [0, 0, 18 * sh(t) * math.sin(TAU * t * 6)])},
                "trail": {"rotation": add(lambda t: [0, 0, 34 * sh(t) * math.sin(TAU * t * 2.5 - 1)])},
                "core": {"scale": mul(lambda t: [1 - 0.15 * e(t)] * 3)}})


def drift_peer():
    """Curious: it edges to one side and dips, the lattice slowing and tilting toward what it watches, the sparks
    gathering on that side; then it drifts back."""
    e = env(VL, 0.25, 0.3, 1.0, 8.0)
    return var({"root": {"position": add(lambda t: [-1.2 * e(t), -0.6 * e(t), -0.8 * e(t)])},
                "lattice": {"rotation": add(lambda t: [-16 * e(t), 0, 22 * e(t)])},
                "core": {"scale": mul(lambda t: [1 + 0.08 * e(t) * math.sin(TAU * t * 1.5)] * 3)},
                "spark_1": {"position": add(lambda t: [-0.8 * e(t), 0.3 * e(t), 0])},
                "spark_2": {"position": add(lambda t: [-0.8 * e(t), 0, -0.4 * e(t)])},
                "spark_3": {"position": add(lambda t: [-0.6 * e(t), -0.3 * e(t), 0])},
                "trail": {"rotation": add(lambda t: [0, 0, -20 * e(t)])}})


def drift_play():
    """The sparks off to play: one after another each loops out wide and round and back, like moths round a flame."""
    mods = {}
    for i, sp in enumerate(SPARKS):
        e = env(VL, 0.25, 0.3, 1.2 + 1.6 * i, 4.4 + 1.6 * i)
        mods[sp] = {"position": add(lambda t, e=e, i=i: [1.6 * e(t) * math.cos(TAU * (t - 1.2 - 1.6 * i) / 3.2),
                                                         1.2 * e(t) * math.sin(TAU * (t - 1.2 - 1.6 * i) / 1.6),
                                                         1.6 * e(t) * math.sin(TAU * (t - 1.2 - 1.6 * i) / 3.2)]),
                    "scale": mul(lambda t, e=e: [1 + 0.3 * e(t)] * 3)}
    all_e = env(VL, 0.15, 0.2, 1.0, 8.2)
    mods["core"] = {"scale": mul(lambda t: [1 + 0.06 * all_e(t)] * 3)}
    return var(mods)


# ------------------------------------------------------------------ moving and reactions
def follow():
    """Going faster than it drifts (made for ~1.2 blocks/s, faced its way): leaning into it, the core drawn out a little, the lattice
    tipped forward into its way, the sparks swept back, the trail streaming behind and fluttering."""
    L = 2.4
    return clip(L, {
        "root": {"rotation": lambda t: [16, 0, 4 * s(1, t, L)], "position": lambda t: [0.2 * s(1, t, L), 0.35 * s(2, t, L), 0]},
        "core": {"scale": lambda t: [0.94, 0.94, 1.12 + 0.04 * s(2, t, L)]},
        "lattice": {"rotation": lambda t: [-35 + 6 * s(1, t, L), 0, 8 * s(1, t, L, 0.5)]},
        "lattice_inner": {"rotation": lambda t: [20, 0, 6 * s(2, t, L)]},
        "spark_1": {"rotation": lambda t: [14, 0, 0], "position": lambda t: [0, 0, 0.6]},
        "spark_2": {"rotation": lambda t: [-10, 0, 12], "position": lambda t: [0, 0.2, 0.7]},
        "spark_3": {"rotation": lambda t: [6, 0, -16], "position": lambda t: [0, -0.2, 0.6]},
        "trail": {"rotation": lambda t: [-34 + 6 * s(2, t, L), 0, 14 * s(1, t, L, -0.7)], "scale": lambda t: [1, 1.45 + 0.1 * s(2, t, L), 1]},
    })


def startle():
    """Shying from someone too close: a flinch back, the core shrinking to a point, the sparks flung out, the
    lattice jolted; then it gathers itself."""
    L = 1.4
    hit = env(L, 0.08, 0.7, 0.0, L)
    jolt = env(L, 0.05, 0.6, 0.0, 0.7)
    b = {"root": {"position": lambda t: [0, 0.6 * hit(t), 1.4 * hit(t)]},
         "core": {"scale": lambda t: [1 - 0.45 * hit(t)] * 3},
         "lattice": {"rotation": lambda t: [-24 * jolt(t) * math.cos(TAU * t * 3), 0, 18 * jolt(t) * math.sin(TAU * t * 3)]},
         "lattice_inner": {"scale": lambda t: [1 + 0.2 * jolt(t)] * 3},
         "trail": {"rotation": lambda t: [0, 0, 40 * jolt(t) * math.sin(TAU * t * 2.5)]}}
    for i, sp in enumerate(SPARKS):
        a = TAU * i / 3
        b[sp] = {"position": lambda t, a=a: [1.6 * hit(t) * math.cos(a), 0.6 * hit(t), 1.6 * hit(t) * math.sin(a)]}
    return clip(L, b, loop=False)


def main():
    # drift_spin (a spin-up that wound the lattice round) is replaced by drift_gyre
    data = load(M)
    if data["animations"].pop("animation.%s.drift_spin" % M, None) is not None:
        with open(os.path.join(ROOT, M + ".animation.json"), "w") as f:
            json.dump(data, f)
    write(M, {"drift": drift(), "drift_pulse": drift_pulse(), "drift_gyre": drift_gyre(), "drift_flutter": drift_flutter(),
              "drift_peer": drift_peer(), "drift_play": drift_play(), "follow": follow(), "startle": startle()})


if __name__ == "__main__":
    main()
