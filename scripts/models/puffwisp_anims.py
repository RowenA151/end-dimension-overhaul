#!/usr/bin/env python3
"""The Puffwisp's clips (animation pass): everything but pop, which scripts/models/puffwisp.py (the model) still writes.

Usage: python3 scripts/models/puffwisp_anims.py (after puffwisp.py, which keeps clips it did not make)
Conventions (animation JSON): +X pitches a bone nose-down, so a tendril (hanging down) swings its tip back on +X; +Y
turns a bone to the creature's right; positions in model pixels, the front toward -z.

Who it is: the End's balloon, a translucent violet gas sac with a soft glowing heart and five tendrils, more jellyfish
than animal. It hangs in the air breathing slowly, the tendrils swaying in waves that run down them; now and then
its heart pulses, its tendrils curl up and unfurl one by one, it turns lazily about, stretches tall, or lets itself
sink and puffs back up. It moves as a jellyfish swims: the sac squeezes (a quick stroke) and slowly refills, the
tendrils streaming behind. On a lead it strains upward against the line. Its lift pulse is an inhale and a hard puff.
"""
import math

from animlib import TAU, bump, env, fresh, write

M = "puffwisp"
TENDRILS = [(0.0, -3.2), (3.0, -1.0), (1.9, 2.6), (-1.9, 2.6), (-3.0, -1.0)]  # as puffwisp.py
IL = 4.8  # the idle: its variations are whole numbers of these


def clip(L, b, loop=True, rate=30):
    """A clip from rest of functions of t only ({bone: {channel: fn(t)}}), sampled `rate` times a second."""
    return fresh(L, {bone: {ch: (lambda f: (lambda t, _b: f(t)))(fn) for ch, fn in chans.items()} for bone, chans in b.items()},
                 loop=loop, steps=max(16, int(round(L * rate))))


def s(n, t, L, ph=0.0):
    """sin of n whole cycles over L (so it loops)."""
    return math.sin(TAU * n * t / L + ph)


def splay(i, a):
    """A tendril's rotation [x, z] that swings its tip `a` degrees out from the middle (negative: in, under)."""
    x, z = TENDRILS[i]
    ang = math.atan2(x, -z)
    return -a * math.cos(ang), a * math.sin(ang)


def tb(i, j):
    return "tendril_%d_%d" % (i + 1, j + 1)


def merge(*parts):
    """Adds channel functions bone by bone ({bone: {channel: fn(t)}}); scales multiply."""
    out = {}
    for p in parts:
        for bone, chans in p.items():
            for ch, fn in chans.items():
                prev = out.setdefault(bone, {}).get(ch)
                if prev is None:
                    out[bone][ch] = fn
                elif ch == "scale":
                    out[bone][ch] = (lambda f, g: lambda t: [x * y for x, y in zip(f(t), g(t))])(prev, fn)
                else:
                    out[bone][ch] = (lambda f, g: lambda t: [x + y for x, y in zip(f(t), g(t))])(prev, fn)
    return out


def idle_parts(L=IL, k=1):
    """Hanging in the air (k idle cycles over L): a slow bob, the body turning a little to and fro, the sac breathing,
    the heart rising and falling inside it, the frill rippling, and on each tendril a wave running down its three
    joints (each tendril at its own phase), the tips curling a touch."""
    c = lambda n: n * k
    b = {"root": {"position": lambda t: [0, 1.8 * s(c(1), t, L), 0]},
         "body": {"rotation": lambda t: [5 * s(c(1), t, L, 1.2), 14 * s(c(1), t, L, 0.4), 6 * s(c(1), t, L, 2.4)]},
         "sac": {"scale": lambda t: [1 + 0.07 * s(c(2), t, L, 0.6), 1 + 0.09 * s(c(2), t, L, 0.6 + math.pi), 1 + 0.07 * s(c(1), t, L, 0.6)]},
         "heart": {"position": lambda t: [0, 0.8 * s(c(1), t, L, 0.9), 0]},
         "frill": {"scale": lambda t: [1 + 0.10 * s(c(2), t, L), 1, 1 + 0.10 * s(c(2), t, L)]}}
    for i in range(5):
        for j in range(3):
            ph = 1.3 * i + 0.9 * j
            b[tb(i, j)] = {"rotation": (lambda ph, j: lambda t: [(8 + 5 * j) * s(c(1), t, L, -ph), 0, (5 + 3 * j) * s(c(1), t, L, 1.1 - ph)])(ph, j)}
    return b


def idle():
    return clip(IL, idle_parts())


# ------------------------------------------------------------------ variations (9.6 s: two idles, inside an idle slot)
VL = 2 * IL


def var(*mods):
    return clip(VL, merge(idle_parts(VL, 2), *mods), loop=False)


def idle_pulse():
    """Its heart beats bright three times (a double beat), the sac swelling a little with each, the tendrils flicking
    out on the beat."""
    beat = lambda t: sum(bump(c, 0.2)(t) + 0.6 * bump(c + 0.34, 0.16)(t) for c in (2.0, 4.2, 6.4))
    m = {"heart": {"scale": lambda t: [1 + 0.35 * beat(t)] * 3},
         "sac": {"scale": lambda t: [1 + 0.05 * beat(t), 1 + 0.03 * beat(t), 1 + 0.05 * beat(t)]}}
    for i in range(5):
        x, z = splay(i, 8)
        m[tb(i, 0)] = {"rotation": (lambda x, z: lambda t: [x * beat(t), 0, z * beat(t)])(x, z)}
    return var(m)


def idle_curl():
    """The tendrils curl up and out one after another round the ring, like petals opening, hold, and unfurl in turn."""
    m = {}
    for i in range(5):
        e = env(VL, 0.3, 0.3, 1.0 + 0.35 * i, 6.6 + 0.35 * i)
        for j in range(3):
            x, z = splay(i, 20 + 12 * j)
            m[tb(i, j)] = {"rotation": (lambda e, x, z: lambda t: [x * e(t), 0, z * e(t)])(e, x, z)}
    m["frill"] = {"scale": (lambda e: lambda t: [1 + 0.1 * e(t), 1, 1 + 0.1 * e(t)])(env(VL, 0.3, 0.3, 1.0, 8.0))}
    return var(m)


def idle_twirl():
    """A lazy turn about: the body swings a third of the way round and back, the tendrils lagging and fanning out."""
    turn = lambda t: 110 * (0.5 - 0.5 * math.cos(TAU * min(1.0, max(0.0, (t - 1.0) / 7.0))))
    lag = lambda t: turn(t - 0.5) - turn(t)  # the tendrils a beat behind the body
    fan = env(VL, 0.3, 0.3, 1.5, 7.5)
    m = {"body": {"rotation": lambda t: [0, turn(t), 0]}}
    for i in range(5):
        for j in range(3):
            x, z = splay(i, 6 + 4 * j)
            m[tb(i, j)] = {"rotation": (lambda x, z, j: lambda t: [x * fan(t), (0.25 + 0.15 * j) * lag(t), z * fan(t)])(x, z, j)}
    return var(m)


def idle_stretch():
    """It draws itself up tall: the sac stretched upward and narrowed, the cap lifted, the tendrils hanging straight and
    reaching; a shiver at the top, and it relaxes round again."""
    e = env(VL, 0.3, 0.35, 1.0, 7.0)
    sh = bump(4.0, 0.5)
    m = {"sac": {"scale": lambda t: [1 - 0.08 * e(t), 1 + 0.14 * e(t), 1 - 0.08 * e(t)]},
         "cap": {"position": lambda t: [0, 1.0 * e(t), 0], "rotation": lambda t: [0, 0, 4 * sh(t) * math.sin(TAU * t * 7)]},
         "heart": {"position": lambda t: [0, 0.8 * e(t), 0]},
         "root": {"position": lambda t: [0, 0.6 * e(t), 0]}}
    for i in range(5):
        for j in range(3):
            # damp the sway (pull the joints back toward hanging straight) and reach them a little in under the body
            x, z = splay(i, -3 - 2 * j)
            m[tb(i, j)] = {"rotation": (lambda x, z, i, j: lambda t: [x * e(t) - (8 + 5 * j) * e(t) * s(2, t, VL, -(1.3 * i + 0.9 * j)), 0,
                                                                     z * e(t) - (5 + 3 * j) * e(t) * s(2, t, VL, 1.1 - (1.3 * i + 0.9 * j))])(x, z, i, j)}
    return var(m)


def idle_sink():
    """It lets the air out a little and sinks, the tendrils floating up around it; then a hard puff (a squeeze and
    refill) and it bobs back up to where it was."""
    sink = lambda t: env(VL, 0.45, 0.25, 0.8, 6.4)(t)
    puff = bump(5.2, 0.35)
    m = {"root": {"position": lambda t: [0, -2.2 * sink(t) + 0.6 * puff(t), 0]},
         "sac": {"scale": lambda t: [1 - 0.04 * sink(t) - 0.12 * puff(t), 1 - 0.06 * sink(t) + 0.08 * puff(t), 1 - 0.04 * sink(t) - 0.12 * puff(t)]},
         "heart": {"scale": lambda t: [1 - 0.12 * sink(t) + 0.3 * puff(t)] * 3}}
    for i in range(5):
        for j in range(3):
            x, z = splay(i, 10 + 6 * j)
            m[tb(i, j)] = {"rotation": (lambda x, z: lambda t: [x * sink(t), 0, z * sink(t)])(x, z)}
    return var(m)


# ------------------------------------------------------------------ moving
def drift():
    """Swimming through the air (made for ~1.5 blocks/s): a jellyfish stroke each 1.2 s, the sac squeezing quickly
    (the power stroke) and refilling slowly, the body surging and pitched into its way, the tendrils trailing back
    and rippling with each stroke."""
    L = 1.2
    def squeeze(t):
        u = (t / L) % 1.0
        return math.sin(math.pi * u / 0.3) if u < 0.3 else 0.0  # quick squeeze, then refill
    refill = lambda t: 0.5 - 0.5 * math.cos(TAU * t / L)
    b = {"body": {"rotation": lambda t: [13 + 9 * squeeze(t), 0, 4 * s(1, t, L, 0.8)]},
         "root": {"position": lambda t: [0, 1.3 * squeeze(t), -1.6 * squeeze(t)]},
         "sac": {"scale": lambda t: [1 - 0.2 * squeeze(t) + 0.06 * refill(t), 1 + 0.16 * squeeze(t), 1 - 0.2 * squeeze(t) + 0.06 * refill(t)]},
         "heart": {"scale": lambda t: [1 + 0.15 * squeeze(t)] * 3},
         "frill": {"scale": lambda t: [1 - 0.24 * squeeze(t), 1, 1 - 0.24 * squeeze(t)]}}
    for i in range(5):
        for j in range(3):
            # trail back (+X), a wave down each tendril after the stroke, the inward pull as the sac squeezes
            x, z = splay(i, -6 * (j == 0))
            b[tb(i, j)] = {"rotation": (lambda i, j, x, z: lambda t: [(14 + 6 * j) + (9 + 6 * j) * s(1, t, L, -1.1 * j - 0.6 * i) + x * squeeze(t),
                                                                     0, (3 + j) * s(1, t, L, 0.9 - 1.1 * j - 0.6 * i) + z * squeeze(t)])(i, j, x, z)}
    return clip(L, b)


def tethered():
    """On a lead, pulled up taut against it: the sac drawn tall, small tugs on the line every so often (a jerk down and
    a bob back), the tendrils hanging straight down toward its holder."""
    L = 3.0
    tug = lambda t: bump(0.6, 0.18)(t) + 0.6 * bump(2.0, 0.15)(t)
    b = {"root": {"position": lambda t: [0, 1.4 * s(1, t, L) - 1.8 * tug(t), 0]},
         "body": {"rotation": lambda t: [8 * tug(t), 0, 6 * s(1, t, L, 1.0)]},
         "sac": {"scale": lambda t: [0.96 + 0.06 * tug(t), 1.08 - 0.12 * tug(t), 0.96 + 0.06 * tug(t)]},
         "heart": {"scale": lambda t: [1.05 + 0.1 * s(2, t, L)] * 3}}
    for i in range(5):
        for j in range(3):
            x, z = splay(i, -4 - 2 * j)
            b[tb(i, j)] = {"rotation": (lambda i, j, x, z: lambda t: [x + 7 * s(1, t, L, -1.3 * i - 0.9 * j) - 6 * tug(t) * (j + 1) / 3, 0,
                                                                     z + 5 * s(1, t, L, 1.0 - 1.3 * i - 0.9 * j)])(i, j, x, z)}
    return clip(L, b)


# ------------------------------------------------------------------ one-shots
def pulse():
    """The lift it gives small creatures: an inhale (the sac swelling, the tendrils drawn in), then a hard puff (a
    squeeze, the heart flashing, a little rise), the tendrils flaring out and settling."""
    L = 0.9
    inhale = bump(0.16, 0.16)
    puff = env(L, 0.1, 0.65, 0.22, L)
    b = {"sac": {"scale": lambda t: [1 + 0.1 * inhale(t) - 0.14 * puff(t), 1 + 0.06 * inhale(t) + 0.1 * puff(t), 1 + 0.1 * inhale(t) - 0.14 * puff(t)]},
         "heart": {"scale": lambda t: [1 + 0.7 * puff(t)] * 3},
         "root": {"position": lambda t: [0, -0.3 * inhale(t) + 1.2 * puff(t), 0]},
         "frill": {"scale": lambda t: [1 - 0.1 * inhale(t) + 0.2 * puff(t), 1, 1 - 0.1 * inhale(t) + 0.2 * puff(t)]}}
    for i in range(5):
        for j in range(3):
            x, z = splay(i, 24 * (1 - 0.3 * j))
            b[tb(i, j)] = {"rotation": (lambda x, z: lambda t: [x * (puff(t) - 0.3 * inhale(t)), 0, z * (puff(t) - 0.3 * inhale(t))])(x, z)}
    return clip(L, b, loop=False)


def hurt():
    """Struck: squashed flat, the heart knocked down, the tendrils flung out and wobbling back."""
    L = 0.5
    hit = env(L, 0.12, 0.7)
    wob = lambda t: math.sin(TAU * t * 5) * math.exp(-5 * t)
    b = {"sac": {"scale": lambda t: [1 + 0.3 * hit(t), 1 - 0.36 * hit(t), 1 + 0.3 * hit(t)]},
         "heart": {"position": lambda t: [0, -1.6 * hit(t), 0]},
         "body": {"rotation": lambda t: [16 * wob(t), 0, -13 * wob(t)]}}
    for i in range(5):
        x, z = splay(i, 26)
        b[tb(i, 0)] = {"rotation": (lambda x, z: lambda t: [x * hit(t), 0, z * hit(t)])(x, z)}
        b[tb(i, 1)] = {"rotation": (lambda x, z: lambda t: [-0.5 * x * hit(t), 0, -0.5 * z * hit(t)])(x, z)}
    return clip(L, b, loop=False)


def breed():
    """Smitten: two happy bobs, the heart glowing on each, the tendrils swirling round."""
    L = 1.4
    hop = lambda t: bump(0.35, 0.3)(t) + 0.8 * bump(0.95, 0.3)(t)
    swirl = env(L, 0.2, 0.3)
    b = {"root": {"position": lambda t: [0, 1.5 * hop(t), 0]},
         "heart": {"scale": lambda t: [1 + 0.5 * hop(t)] * 3},
         "sac": {"scale": lambda t: [1 + 0.05 * hop(t), 1 - 0.03 * hop(t), 1 + 0.05 * hop(t)]},
         "body": {"rotation": lambda t: [0, 25 * math.sin(math.pi * t / L) * swirl(t), 0]}}
    for i in range(5):
        for j in range(3):
            b[tb(i, j)] = {"rotation": (lambda i, j: lambda t: [(6 + 3 * j) * swirl(t) * math.sin(TAU * t / L * 2 - 1.3 * i - 0.8 * j), 0,
                                                               (6 + 3 * j) * swirl(t) * math.cos(TAU * t / L * 2 - 1.3 * i - 0.8 * j)])(i, j)}
    return clip(L, b, loop=False)


def main():
    write(M, {"idle": idle(), "idle_pulse": idle_pulse(), "idle_curl": idle_curl(), "idle_twirl": idle_twirl(),
              "idle_stretch": idle_stretch(), "idle_sink": idle_sink(), "drift": drift(), "tethered": tethered(),
              "pulse": pulse(), "hurt": hurt(), "breed": breed()})


if __name__ == "__main__":
    main()
