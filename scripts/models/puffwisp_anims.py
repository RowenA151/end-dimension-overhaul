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

Moods (from and to the idle's first pose): doze, doze_in, wake, perk, look_up, cower, greet, play. It has no face, so
its sac, its heart and its tendrils do the talking.
"""
import math

from animlib import TAU, Base, bump, env, fresh, write
from clipends import pin, report
import posekit as pk
from posekit import arrive, pos, rot, scl, settle, ss, sst, window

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
    breath = lambda t, ph=0.0: math.sin(TAU * c(2) * t / L + ph + 0.55 * math.sin(TAU * c(2) * t / L + ph))  # quicker in than out
    b = {"root": {"position": lambda t: [0.4 * s(c(1), t, L, 0.7), 1.6 * s(c(1), t, L) + 0.5 * breath(t, -0.9), 0]},
         "body": {"rotation": lambda t: [6 * s(c(1), t, L, 1.2), 14 * s(c(1), t, L, 0.4), 7 * s(c(1), t, L, 2.4)]},
         "sac": {"scale": lambda t: [1 + 0.085 * breath(t), 1 - 0.085 * breath(t), 1 + 0.085 * breath(t)]},
         "cap": {"position": lambda t: [0, -0.54 * breath(t), 0], "rotation": lambda t: [0, 0, 5 * s(c(1), t, L, 1.6)]},
         "heart": {"position": lambda t: [0, 0.8 * s(c(1), t, L, 0.9), 0]},
         "frill": {"scale": lambda t: [1 + 0.15 * breath(t, -1.0), 1, 1 + 0.15 * breath(t, -1.0)]}}
    for i in range(5):
        for j in range(3):
            ph = TAU / 5 * i + 0.95 * j  # round the ring, and down each one
            x, z = splay(i, 1.0)
            b[tb(i, j)] = {"rotation": (lambda ph, j, x, z: lambda t: [
                (6 + 5 * j) * x * s(c(1), t, L, -ph) + (4 + 3 * j) * s(c(1), t, L, 0.8 - ph), 0,
                (6 + 5 * j) * z * s(c(1), t, L, -ph) + (4 + 3 * j) * s(c(1), t, L, 1.9 - ph)])(ph, j, x, z)}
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
def stroke(u):
    """One stroke of the bell, u 0 to 1, as (open, squeeze, stream): it opens wide to take hold of the air, claps shut
    fast, and coasts long on that, drawn out thin, ringing once before it is round again."""
    u %= 1.0
    opened = sst(0.0, 0.2, u) * (1 - sst(0.22, 0.36, u))
    shut = sst(0.22, 0.38, u) * (1 - sst(0.42, 0.95, u)) + 0.16 * math.sin(TAU * 2 * (u - 0.5)) * sst(0.5, 0.6, u) * (1 - sst(0.75, 1.0, u))
    stream = sst(0.26, 0.45, u) * (1 - sst(0.5, 1.0, u))
    return opened, shut, stream


def seat(p):
    """The crown sits on the sac and the hem and tendrils hang from it, however it is squeezed: they go where its top and
    bottom went."""
    k = p["sac"]["scale"][1] - 1
    pos(p, "cap", 0, 6.3 * k, 0)
    scl(p, "cap", p["sac"]["scale"][0], 1, p["sac"]["scale"][2])
    for bone in ["frill"] + [tb(i, 0) for i in range(5)]:
        pos(p, bone, 0, -5.6 * k, 0)
    return p


def swim(L, big):
    """Swimming as a jellyfish does (1 stroke of L seconds): crown first, thrown on by each clap of the bell and falling
    behind as it coasts, tendrils spread as it opens and dragged out long after it, each joint later than the one above."""
    tilt, throw, late = (30, 5.0, 0.075) if big else (24, 3.2, 0.06)

    def f(t):
        u = t / L
        o, q, st = stroke(u)
        p = {}
        rot(p, "body", tilt - 9 * o + 15 * st, 5 * math.sin(TAU * (u + 0.1)), 4 * math.sin(TAU * (u + 0.35)))
        gone = sst(0.24, 0.6, u) - u  # thrown ahead of its even pace, then behind it
        pos(p, "root", 0, 1.1 * st - 0.7 * o, -throw * gone * 1.7)
        scl(p, "sac", 1 + 0.13 * o - 0.20 * q, 1 - 0.13 * o + 0.19 * q, 1 + 0.13 * o - 0.20 * q)
        o2, q2, _ = stroke(u - 0.05)  # the hem and the crown a beat behind the bell
        scl(p, "frill", 1 + 0.26 * o2 - 0.30 * q2, 1 + 0.25 * q2, 1 + 0.26 * o2 - 0.30 * q2)
        rot(p, "cap", -7 * o2 + 6 * q2, 0, 0)
        pos(p, "heart", 0, -0.9 * q2 + 0.5 * o2, 0.9 * st)
        scl(p, "heart", *[1 + 0.32 * q - 0.06 * o] * 3)
        for i in range(5):
            for j in range(3):
                v = u - late * (j + 1) - 0.012 * i
                oj, qj, sj = stroke(v)
                x, z = splay(i, (30, -12, -26)[j] * oj - (6, 4, 0)[j] * qj)
                ripple = (3 + 3.5 * j) * math.sin(TAU * (2 * v + 0.2 * i))
                rot(p, tb(i, j), x + (3, 7, 9)[j] * (1 - sj) + ripple, 0, z + 0.7 * ripple * (1 if i % 2 else -1))
        return seat(p)
    return pk.clip(L, f, fps=20 if big else 30)


def drift():
    """The small one's stroke (made for ~1.5 blocks/s)."""
    return swim(1.6, False)


# ------------------------------------------------------------------ the giants of the sky
# Five to nine times a small one's size, so everything about it is as much slower: clips of its own, not the small ones'.
GL = 8.0


def hang(t):
    """A giant hanging in the air: one long breath in and a longer one out, twice a loop; a wave goes round its ring of
    tendrils and down each of them; its heart gives a double beat at the end of each breath."""
    b = 2 * t / GL
    breath = lambda q: math.sin(TAU * (q + 0.09 * math.sin(TAU * q)))  # quicker in than out
    beat = lambda q: bump(0.30, 0.05)(q % 1.0) + 0.6 * bump(0.42, 0.05)(q % 1.0)
    p = {}
    pos(p, "root", 0.5 * math.sin(TAU * t / GL), 1.3 * breath(b - 0.12), 0)
    rot(p, "body", 4 * math.sin(TAU * t / GL + 1.2), 10 * math.sin(TAU * t / GL), 5 * math.sin(TAU * t / GL + 2.6))
    k = breath(b)
    scl(p, "sac", 1 + 0.075 * k + 0.03 * beat(b), 1 - 0.07 * k + 0.02 * beat(b), 1 + 0.075 * k + 0.03 * beat(b))
    scl(p, "frill", 1 + 0.14 * breath(b - 0.16), 1 - 0.12 * breath(b - 0.16), 1 + 0.14 * breath(b - 0.16))
    rot(p, "cap", 0, 0, 4 * math.sin(TAU * t / GL + 1.8))
    pos(p, "heart", 0.4 * math.sin(TAU * t / GL + 0.5), 0.8 * breath(b - 0.25), 0)
    scl(p, "heart", *[1 + 0.34 * beat(b)] * 3)
    for i in range(5):
        for j in range(3):
            q = b - 0.2 * i - 0.17 * j
            x, z = splay(i, (7, 9, 13)[j] * math.sin(TAU * q) + (3, -5, -9)[j])
            side = (3, 6, 10)[j] * math.sin(TAU * (t / GL - 0.2 * i - 0.12 * j))
            rot(p, tb(i, j), x + 0.3 * side, 0, z + side)
    return p


def giant(L, over):
    """A giant's idle variation: the hanging, with `over(p, t)` on top of it. It begins and ends as the hanging does."""
    def f(t):
        p = hang(t)
        over(p, t)
        return seat(p)
    return pk.clip(L, f, loop=False, fps=20)


def giant_unfurl():
    """It winds its tendrils up under itself one after another, holds them there like a fist, and lets them down in
    turn, each unrolling from the top and swinging past where it hangs."""
    def over(p, t):
        for i in range(5):
            for j in range(3):
                e = sst(0.6 + 0.35 * i + 0.12 * (2 - j), 1.9 + 0.35 * i + 0.12 * (2 - j), t) * (1 - sst(4.1 + 0.3 * i + 0.22 * j, 5.0 + 0.3 * i + 0.22 * j, t))
                ring = settle(t, 4.9 + 0.3 * i + 0.22 * j, 1.0, 0.8, 1.9) * (1 - sst(7.0, GL, t))
                x, z = splay(i, (34, 62, 74)[j] * e - (9, 13, 16)[j] * ring)
                rot(p, tb(i, j), x, 0, z)
        k = window(t, 0.8, 3.2, 4.2, 5.6)
        scl(p, "sac", 1 + 0.05 * k, 1 - 0.05 * k, 1 + 0.05 * k)
        pos(p, "root", 0, 0.9 * k, 0)
    return giant(GL, over)


def giant_roll():
    """It lets itself tip slowly over on its side, as a sleeper does, hangs there with everything trailing, and comes
    up again past level."""
    def over(p, t):
        lean = lambda q: sst(0.5, 3.0, q) * (1 - sst(4.2, 6.2, q)) - 0.16 * settle(q, 6.1, 1.0, 0.5, 1.5) * (1 - sst(7.2, GL, q))
        rot(p, "body", -14 * lean(t), 22 * lean(t), 58 * lean(t))
        pos(p, "heart", -1.0 * lean(t - 0.2), -0.8 * lean(t - 0.2), 0)
        for i in range(5):
            for j in range(3):  # they go on hanging down, late, while the body lies over
                rot(p, tb(i, j), 5 * lean(t), 0, -(26, 15, 9)[j] * lean(t - 0.3 * (j + 1) - 0.06 * i))
    return giant(GL, over)


def giant_flare():
    """A deep breath: it swells and swells, tendrils drawn in, holds; then its heart goes off like a lamp and the breath
    leaves it in one long shudder that runs out to the tendrils' ends."""
    def over(p, t):
        fill = sst(0.5, 3.0, t) * (1 - sst(3.5, 3.95, t))
        out = settle(t, 3.9, 1.0, 0.7, 1.1) * (1 - sst(6.8, GL, t))
        scl(p, "sac", 1 + 0.13 * fill - 0.13 * out, 1 + 0.10 * fill + 0.10 * out, 1 + 0.13 * fill - 0.13 * out)
        scl(p, "frill", 1 - 0.12 * fill + 0.3 * settle(t, 4.05, 1.0, 0.7, 1.1) * (1 - sst(6.8, GL, t)), 1, 1 - 0.12 * fill + 0.3 * settle(t, 4.05, 1.0, 0.7, 1.1) * (1 - sst(6.8, GL, t)))
        scl(p, "heart", *[1 - 0.25 * fill + 0.9 * window(t, 3.55, 3.8, 4.0, 5.4)] * 3)
        pos(p, "root", 0, 1.6 * fill + 1.2 * out, 0)
        for i in range(5):
            for j in range(3):
                q = settle(t, 4.0 + 0.2 * j + 0.03 * i, 1.0, 0.7, 1.1) * (1 - sst(6.8, GL, t))
                x, z = splay(i, (-9, -7, 0)[j] * fill + (30, 14, -12)[j] * q)
                rot(p, tb(i, j), x, 0, z)
    return giant(GL, over)


def giant_bounce():
    """Something lands on it: the crown is driven down and the whole sac spreads flat under it, throws it off, stands up
    tall after it, and wobbles itself round again; the tendrils are flung out below, late, and swing."""
    L = 2.6
    r = hang(0.0)

    def f(t):
        end = 1 - sst(2.0, L, t)
        down = ss(0.0, 0.1, t) * (1 - ss(0.12, 0.3, t))
        wob = settle(t, 0.2, 1.0, 1.6, 2.0) * end
        p = pk.merge(r)
        k = -0.34 * down + 0.24 * wob
        scl(p, "sac", 1 - 0.75 * k, 1 + k, 1 - 0.75 * k)
        scl(p, "frill", 1 + 0.35 * down - 0.2 * wob, 1, 1 + 0.35 * down - 0.2 * wob)
        scl(p, "heart", *[1 + 0.45 * window(t, 0.0, 0.1, 0.25, 1.2)] * 3)
        pos(p, "heart", 0, -2.0 * down + 1.2 * wob, 0)
        pos(p, "root", 0, -1.6 * settle(t, 0.02, 1.0, 0.8, 1.6) * end, 0)
        for i in range(5):
            for j in range(3):
                x, z = splay(i, (34, 14, -16)[j] * settle(t, 0.08 + 0.1 * j + 0.015 * i, 1.0, 0.9, 1.7) * end)
                rot(p, tb(i, j), x, 0, z)
        return seat(p)
    return pk.clip(L, f, loop=False, fps=30)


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


# ------------------------------------------------------------------ moods
# Pose functions (posekit): the idle's first pose with a gesture on top that starts and ends at nothing.
DL = 5.6


def rest_pose(idle_clip):
    b = Base(idle_clip)
    out = {}
    for bone, ch in b.tracks:
        out.setdefault(bone, {})[ch] = b.at(bone, ch, 0.0)
    return out


def arm(p, i, out, side=0.0):
    """Tendril i's three joints bent outward by out = (a, b, c) degrees (negative: in under it), swung `side` sideways."""
    x, z = TENDRILS[i]
    ang = math.atan2(x, -z)
    for j, a in enumerate(out):
        sd = side * (0.5 + 0.35 * j)
        rot(p, tb(i, j), -a * math.cos(ang) + sd * math.sin(ang), 0, a * math.sin(ang) + sd * math.cos(ang))


def asleep(r, t):
    """Let down soft on its own tendrils, which lie spread round it: the sac slack and wide, its heart low and slow, a
    long breath filling it now and then, one tendril twitching."""
    p = pk.merge(r)
    b = math.sin(TAU * t / DL)
    late = lambda d: math.sin(TAU * t / DL - d)
    for i in range(5):  # still the idle's own sway, so the tendrils lie where they are put
        for j in range(3):
            p[tb(i, j)] = {}
    pos(p, "root", 0, -4.0 + 0.55 * b, 0)
    p["body"] = {}
    rot(p, "body", 5 + 1.5 * late(0.6), 24, -7 + 2.2 * late(1.2))
    scl(p, "sac", 1.11 + 0.035 * late(0.2), 0.82 + 0.07 * late(0.2), 1.11 + 0.035 * late(0.2))
    rot(p, "cap", 0, 0, 7 + 2 * late(1.0))
    pos(p, "cap", 0.4, -0.35, 0)
    beat = 0.5 + 0.5 * math.sin(2 * TAU * t / DL - 0.6)
    scl(p, "heart", *[0.80 + 0.13 * beat ** 3] * 3)
    pos(p, "heart", 0.3, -1.7 + 0.35 * late(0.5), 0)
    scl(p, "frill", 1.08 + 0.03 * late(0.8), 1, 1.08 + 0.03 * late(0.8))
    lie = ((76, 16, -8), (74, 14, 0), (55, 26, -2), (60, 22, 2), (64, 14, 8))
    for i in range(5):
        dream = 9 * (bump(3.3, 0.16)(t) - 0.7 * bump(3.62, 0.16)(t)) if i == 1 else 0.0
        a, c, d = lie[i]
        arm(p, i, (a + 2.0 * b, c - 1.0 * late(0.3), d - 1.5 * late(0.6) + 1.5 * dream), (7, -9, 10, 5, -8)[i] + 2.5 * late(0.9 + 0.5 * i) + dream)
    return p


def doze(r):
    return pk.clip(DL, lambda t: asleep(r, t), fps=15)


def between(a, b, w):
    """Pose a to pose b, each bone by its own weight w(bone)."""
    out = {}
    for bone in set(a) | set(b):
        k = w(bone)
        out.update(pk.merge({bone: a.get(bone, {})}, {bone: b.get(bone, {})}, weights=[1 - k, k]))
    return out


def doze_in(r):
    """It fills itself right up (its yawn), holds, and lets go: it comes down like a leaf, a swing one way and a smaller
    one back, turning as it goes, and its tendrils fold out under it one after another as they touch."""
    d = asleep(r, 0.0)
    land = {i: 0.70 + 0.09 * k for k, i in enumerate((3, 0, 2, 4, 1))}

    def f(t):
        def w(bone):
            if bone.startswith("tendril"):
                i = int(bone[8]) - 1
                return arrive(t, land[i], land[i] + 0.55, 0.07, 1.8, 7.0) if t < 1.9 else 1.0
            return sst(0.72, 1.72, t) if bone != "heart" else sst(0.85, 1.9, t)
        p = between(r, d, w)
        yawn = window(t, 0.05, 0.5, 0.62, 0.92)
        fall = ss(0.7, 1.9, t)
        swing = math.sin(TAU * fall * 1.25) * (1 - fall) ** 0.8 if fall > 0 else 0.0
        scl(p, "sac", 1 + 0.10 * yawn, 1 + 0.16 * yawn, 1 + 0.10 * yawn)
        scl(p, "heart", *[1 + 0.35 * yawn] * 3)
        pos(p, "cap", 0, 0.8 * yawn, 0)
        pos(p, "root", 5.0 * swing, 2.4 * yawn + 1.2 * bump(1.15, 0.4)(t), 0)
        rot(p, "body", -7 * yawn, 0, 15 * math.sin(TAU * fall * 1.25 + 0.7) * (1 - fall) * fall * 3)
        sq = bump(1.78, 0.16)(t)
        scl(p, "sac", 1 + 0.05 * sq, 1 - 0.07 * sq, 1 + 0.05 * sq)
        for i in range(5):
            lag = window(t - 0.03 * i, 0.12, 0.55, 0.66, 0.95)
            arm(p, i, (-9 * lag, -7 * lag, 16 * lag), -16 * math.sin(TAU * ss(0.8, 2.0, t - 0.1) * 1.25) * (1 - ss(1.1, 1.7, t)))
        return p
    return pk.clip(2.0, f, loop="hold", fps=36)


def wake(r):
    """A start: the heart leaps, it claps in and shoots up off its tendrils, which are dragged up straight behind it; at
    the top it draws out tall, then shakes itself round, tendrils flying, and bobs to where it hangs."""
    d = asleep(r, 0.0)
    L = 1.5

    def f(t):
        out = 1 - sst(1.25, L, t)
        def w(bone):
            if bone.startswith("tendril"):
                j = int(bone[-1]) - 1
                return ss(0.05 + 0.04 * j, 0.32 + 0.05 * j, t)
            return ss(0.0, 0.12, t) if bone == "heart" else sst(0.03, 0.42, t)
        p = between(d, r, w)
        clap = window(t, 0.02, 0.1, 0.12, 0.3)
        tall = window(t, 0.34, 0.54, 0.62, 0.86)
        scl(p, "sac", 1 - 0.17 * clap - 0.10 * tall, 1 + 0.10 * clap + 0.17 * tall, 1 - 0.17 * clap - 0.10 * tall)
        scl(p, "heart", *[1 + 0.8 * window(t, 0.0, 0.06, 0.12, 0.4)] * 3)
        scl(p, "frill", 1 - 0.2 * clap, 1, 1 - 0.2 * clap)
        pos(p, "root", 0, 5.2 * window(t, 0.08, 0.42, 0.52, 1.05) - 1.0 * settle(t, 1.0, 1.0, 2.0, 5.0) * out, 0)
        pos(p, "cap", 0, 1.1 * tall, 0)
        sh = lambda dt: window(t - dt, 0.72, 0.84, 0.98, 1.3) * math.sin(TAU * (t - dt - 0.72) / 0.24) * out
        rot(p, "body", 0, 34 * sh(0.0), 7 * sh(0.05))
        for i in range(5):
            up = window(t, 0.1, 0.3, 0.42, 0.72)
            fly = window(t, 0.78, 0.92, 1.0, 1.36) * out
            arm(p, i, (-13 * up + 22 * fly, -8 * up + 9 * fly, -4 * up - 8 * fly), 0)
            for j in range(3):
                rot(p, tb(i, j), 0, -13 * sh(0.06 + 0.05 * j), 0)
            arm(p, i, (0, 0, 0), 22 * sh(0.10 + 0.012 * i))
        return p
    return pk.clip(L, f, loop=False, fps=40)


def perk(r):
    """Something heard: it pulls itself up tall and thin, tendrils snapped in straight and still, the heart lit; it hangs
    dead still, leaning at the sound, and lets go."""
    def f(t):
        let = 1 - sst(0.36, 0.6, t)
        k = (ss(0.0, 0.07, t) + 0.3 * settle(t, 0.07, 1.0, 5.0, 13.0)) * let
        p = pk.merge(r)
        scl(p, "sac", 1 - 0.13 * k, 1 + 0.17 * k, 1 - 0.13 * k)
        scl(p, "heart", *[1 + 0.55 * k] * 3)
        pos(p, "heart", 0, 1.3 * k, -0.7 * k)
        pos(p, "root", 0, 1.6 * k, 0)
        pos(p, "cap", 0, 0.9 * k, 0)
        rot(p, "body", 8 * k, 16 * k, -6 * k)
        for i in range(5):
            q = (ss(0.015 + 0.008 * i, 0.09 + 0.008 * i, t) + 0.3 * settle(t, 0.09 + 0.008 * i, 1.0, 5.0, 11.0)) * (1 - sst(0.4, 0.6, t))
            for j in range(3):  # the sway stops: they hang like wires
                v = r[tb(i, j)]["rotation"]
                rot(p, tb(i, j), *[-0.85 * x * min(1.0, q) for x in v])
            arm(p, i, (17 * q, -10 * q, -12 * q))
        return p
    return pk.clip(0.6, f, loop=False, fps=50)


def look_up(r):
    """Something passes over it: it settles lower, tips its crown back and rolls after it from one side to the other, the
    heart pressed up against the skin on that side, its tendrils trailing the turn."""
    L = 2.5

    def f(t):
        e = arrive(t, 0.0, 0.5, 0.08, 1.5, 5.0) * (1 - sst(1.9, 2.42, t))
        tr = lambda q: (-1 + 2 * sst(0.45, 1.75, q)) * sst(0.1, 0.5, q) * (1 - sst(1.9, 2.4, q))
        fade = 1 - sst(2.25, 2.5, t)
        p = pk.merge(r)
        pos(p, "root", 1.4 * tr(t), -1.0 * e, 1.0 * e)
        rot(p, "body", -27 * e, -14 * tr(t), 23 * tr(t))
        scl(p, "sac", 1 + 0.05 * e, 1 - 0.05 * e, 1 + 0.05 * e)
        pos(p, "heart", -1.5 * tr(t + 0.08), 1.3 * e, -1.7 * e)
        scl(p, "heart", *[1 + 0.18 * e + 0.12 * e * math.sin(TAU * t / 0.5)] * 3)
        rot(p, "cap", -7 * e, 0, 9 * tr(t - 0.1) * fade)
        for i in range(5):
            for j in range(3):
                q = tr(t - 0.10 - 0.09 * j - 0.02 * i) * fade
                rot(p, tb(i, j), (17 - 4 * j) * e + 4 * e * math.sin(TAU * t / 0.8 - 0.9 * j - 1.1 * i), 0, -13 * q)
        return p
    return pk.clip(L, f, loop=False, fps=24)


def cower(r):
    """Afraid: shrunk to a tight little ball and dropped low, cap pulled down, tendrils knotted up underneath, its heart
    small and racing; it quivers all over."""
    def f(t):
        sh = lambda ph=0.0: math.sin(TAU * 10 * t + ph)
        h = lambda ph=0.0: math.sin(TAU * 2 * t + ph)
        p = pk.merge(r)
        for i in range(5):
            for j in range(3):
                p[tb(i, j)] = {}
        p["body"] = {}
        pos(p, "root", 0.45 * sh(), -4.2 + 0.4 * h() + 0.15 * sh(1.4), 0.2 * sh(2.2))
        rot(p, "body", 9 + 0.8 * h(0.5), 3 * h(1.0) * 0.5, 1.6 * sh(0.7))
        k = 0.80 + 0.03 * h(-0.4)
        scl(p, "sac", k + 0.012 * sh(0.9), 0.76 + 0.03 * h(2.6), k - 0.012 * sh(0.9))
        pos(p, "cap", 0, -0.9, 0)
        pos(p, "sac", 0, -0.9, 0)
        scl(p, "cap", 1.12, 1, 1.12)
        scl(p, "heart", *[0.72 + 0.16 * max(0.0, math.sin(TAU * 3 * t)) ** 2] * 3)
        pos(p, "heart", 0, -1.2, 0.5)
        scl(p, "frill", 0.86 + 0.02 * h(), 1, 0.86 + 0.02 * h())
        for i in range(5):
            arm(p, i, (-34 - 3 * (i % 2) + 2 * sh(1.1 * i), -76 + 6 * (i % 3) + 2.5 * sh(1.1 * i + 0.8), -72 + 3 * sh(1.1 * i + 1.6)), (12, 16, 10, 15, 13)[i])
        return p
    return pk.clip(1.0, f, fps=50)


def greet(r):
    """To another of its kind: it dips and rises twice, leaning in, its heart lighting on each rise for the other to
    answer, the near tendrils held out toward it and stirring."""
    L = 1.2

    def f(t):
        out = 1 - sst(1.0, L, t)
        lean = window(t, 0.05, 0.32, 0.82, 1.15)
        dip, rise = bump(0.16, 0.16)(t) + 0.8 * bump(0.6, 0.15)(t), bump(0.4, 0.17)(t) + 0.85 * bump(0.82, 0.17)(t)
        p = pk.merge(r)
        pos(p, "root", 0, -1.2 * dip + 3.2 * rise, -2.6 * lean)
        rot(p, "body", 15 * lean - 13 * rise + 6 * dip, 0, 4 * math.sin(TAU * t / 0.6) * lean)
        scl(p, "sac", 1 + 0.10 * dip - 0.08 * rise, 1 - 0.12 * dip + 0.11 * rise, 1 + 0.10 * dip - 0.08 * rise)
        scl(p, "heart", *[1 + 0.75 * rise] * 3)
        pos(p, "heart", 0, 0, -1.1 * lean)
        for i in range(5):
            near = (1.0, 0.7, 0.0, 0.0, 0.7)[i]
            reach = window(t - 0.03 * i, 0.12, 0.38, 0.8, 1.12) * out
            stir = math.sin(TAU * t / 0.4 - 0.8 * i)
            for j in range(3):  # -X swings a hanging tip forward
                rot(p, tb(i, j), (-(40, 16, 4)[j] * near + (13, 8, 6)[j] * (1 - near)) * reach + (7 + 5 * j) * near * reach * math.sin(TAU * (t - 0.06 * j) / 0.4 - 0.8 * i), 0, 5 * stir * near * reach)
            arm(p, i, [-10 * (bump(0.48, 0.17)(t - 0.05 * j) + 0.8 * bump(0.9, 0.16)(t - 0.05 * j)) * out for j in range(3)])
        return p
    return pk.clip(L, f, loop=False, fps=40)


LOOP0, LOOP1 = 0.42, 1.3  # play's loop in the air


def play(r):
    """It squashes down, puffs, and swims a whole loop the loop, over backwards with its crown to the middle and its
    tendrils flung out behind, comes out of it too fast, bounces, and wobbles till it hangs still."""
    L = 2.0

    def f(t):
        out = 1 - sst(1.75, L, t)
        u = pk.clamp((t - LOOP0) / (LOOP1 - LOOP0))
        g = u + 0.05 * math.sin(TAU * u)  # quickest at the bottom, floating over the top
        a = TAU * (0.35 * g + 0.65 * (g * g * (3 - 2 * g)))
        speed = math.sin(math.pi * u)
        p = pk.merge(r)
        crouch = window(t, 0.0, 0.26, 0.3, 0.46)
        puff = window(t, 0.36, 0.46, 0.5, 0.75)
        pos(p, "root", 0, -1.6 * crouch + 7.5 * (1 - math.cos(a)), -7.5 * math.sin(a))
        rot(p, "root", -math.degrees(a), 0, 0)
        rot(p, "body", 13 * crouch, 0, 0)
        land = settle(t, LOOP1 - 0.04, 1.0, 1.9, 4.2) * out
        pos(p, "root", 0, -3.2 * land, 0)
        scl(p, "sac", 1 + 0.15 * crouch - 0.17 * puff - 0.07 * speed + 0.13 * land, 1 - 0.20 * crouch + 0.15 * puff + 0.09 * speed - 0.15 * land,
            1 + 0.15 * crouch - 0.17 * puff - 0.07 * speed + 0.13 * land)
        scl(p, "heart", *[1 + 0.6 * puff + 0.3 * speed + 0.3 * max(0.0, land)] * 3)
        rot(p, "body", 0, 0, 13 * settle(t, LOOP1 + 0.05, 1.0, 2.1, 4.0) * out)
        for i in range(5):
            arm(p, i, (22 * crouch - 12 * puff, 14 * crouch - 6 * puff, -10 * crouch))
            for j in range(3):  # dragged behind the turn, each joint a beat later
                q = pk.clamp((t - LOOP0 - 0.05 * j - 0.015 * i) / (LOOP1 - LOOP0 + 0.1))
                rot(p, tb(i, j), (21 + 5 * j) * math.sin(math.pi * q) ** 0.8, 0, 0)
                lag = settle(t, LOOP1 + 0.04 + 0.06 * j + 0.02 * i, 1.0, 1.9, 4.0) * out
                x, z = splay(i, (24 - 3 * j) * lag)
                rot(p, tb(i, j), x - 9 * lag, 0, z)
        return p
    return pk.clip(L, f, loop=False, fps=40)


def end_turn(clip, bone, at):
    """A whole turn is over at `at`: from there the bone stands at 0 (the same pose), so nothing has a turn to unwind."""
    keys = clip["bones"][bone]["rotation"]
    flat = lambda v: {"post": {"vector": v}, "lerp_mode": "linear"}
    before = {k: v for k, v in keys.items() if float(k) < at - 0.001}
    last = [round(x / 360) * 360 for x in keys[max(keys, key=float)]["post"]["vector"]]
    before.update({"%.4f" % at: flat(last), "%.4f" % (at + 0.0002): flat([0, 0, 0]), "%.4f" % clip["animation_length"]: flat([0, 0, 0])})
    clip["bones"][bone]["rotation"] = before
    return clip


def moods(main_idle):
    r = rest_pose(main_idle)
    c = {"doze": doze(r), "cower": cower(r)}
    c["doze_in"] = pin(doze_in(r), main_idle, c["doze"])
    c["wake"] = pin(wake(r), c["doze"], main_idle)
    for name, fn in (("perk", perk), ("look_up", look_up), ("greet", greet), ("play", play)):
        c[name] = pin(fn(r), main_idle, main_idle)
    end_turn(c["play"], "root", LOOP1 + 0.02)
    report({**c, "idle": main_idle})
    return c


def main():
    main_idle = idle()
    write(M, {"idle": main_idle, "idle_pulse": idle_pulse(), "idle_curl": idle_curl(), "idle_twirl": idle_twirl(),
              "idle_stretch": idle_stretch(), "idle_sink": idle_sink(), "drift": drift(), "tethered": tethered(),
              "pulse": pulse(), "hurt": hurt(), "breed": breed(), **moods(main_idle),
              "giant_idle": pk.clip(GL, lambda t: seat(hang(t)), fps=16), "giant_drift": swim(4.0, True), "giant_unfurl": giant_unfurl(),
              "giant_roll": giant_roll(), "giant_flare": giant_flare(), "giant_bounce": giant_bounce()})


if __name__ == "__main__":
    main()
