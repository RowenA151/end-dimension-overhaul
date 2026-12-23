#!/usr/bin/env python3
"""The Onlooker's clips (animation pass): everything but death, which scripts/models/onlooker.py (the model) writes.

Usage: python3 scripts/models/onlooker_anims.py (after onlooker.py, which keeps clips it did not make)
Conventions (animation JSON): +X pitches a bone nose-down, so the top lid swings down over the eye (narrows) on +X and
the bottom lid swings up (narrows) on -X; +Y turns a bone to the creature's right; positions in model pixels, the
front toward -z. The pupil dilates on scale x/y; the iris swirls on rotation z.

Who it is: a great eye hanging high over the Wastes, watching. It never blinks: its lids narrow and widen but never
meet. At rest it bobs slowly, its pupil breathing, the nerve threads behind it swaying; now and then it scans the
sky in short darting looks (saccades), lets its pupil yawn wide, rolls a little about its line of sight, or sinks and
lifts. Watching a player it is steady and intent, lids a touch narrowed, pupil small. The warning: lids flare wide,
pupil shrinks to a pinpoint, and the whole eye trembles. Drawing XP in: pupil wide and pulsing, the iris swirling
inward, lids half closed with pleasure. Aiming: the pupil closes to a pinpoint and the iris winds up; firing: thrown
back, lids flung wide. Pouring out: the iris turns the other way, the pupil beats outward, lids wide.
"""
import math

from animlib import TAU, bump, env, fresh, write
from moments import Moments, snap
from posekit import sst, window

M = "onlooker"
IL = 4.0  # the idle; its variations are whole numbers of these
TRAILS = 3


def clip(L, b, loop=True, rate=30):
    return fresh(L, {bone: {ch: (lambda f: (lambda t, _b: f(t)))(fn) for ch, fn in chans.items()} for bone, chans in b.items()},
                 loop=loop, steps=max(16, int(round(L * rate))))


def s(n, t, L, ph=0.0):
    return math.sin(TAU * n * t / L + ph)


def tb(i, j):
    return "trail_%d_%d" % (i + 1, j + 1)


def merge(*parts):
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


def trails(L, k, amp=1.0, lift=0.0, speed=1.0):
    """The nerve threads: a slow wave running down each (each thread at its own phase), drooping `lift` degrees."""
    b = {}
    for i in range(TRAILS):
        for j in range(4):
            ph = 1.7 * i + 0.9 * j
            b[tb(i, j)] = {"rotation": (lambda ph, j: lambda t: [lift * (j == 0) + amp * (3 + 2 * j) * s(k * speed, t, L, -ph), amp * (4 + 2.5 * j) * s(k * speed, t, L, 1.3 - ph), 0])(ph, j)}
    return b


def idle_parts(L=IL, k=1):
    """Hanging still in the air: a slow bob and sway, the pupil breathing, the lids easing open and shut a little,
    the threads waving."""
    c = lambda n: n * k
    b = {"root": {"position": lambda t: [0, 0.8 * s(c(1), t, L), 0]},
         "body": {"rotation": lambda t: [1.5 * s(c(1), t, L, 1.1), 0, 2 * s(c(1), t, L, 2.2)]},
         "pupil": {"scale": lambda t: [1 + 0.08 * s(c(1), t, L, 0.5), 1 + 0.08 * s(c(1), t, L, 0.5), 1]},
         "lid_top": {"rotation": lambda t: [2 * s(c(1), t, L, 0.3), 0, 0]},
         "lid_bottom": {"rotation": lambda t: [-1.5 * s(c(1), t, L, 0.3), 0, 0]}}
    b.update(trails(L, c(1)))
    return b


def idle():
    return clip(IL, idle_parts())


VL = 2 * IL


def var(*mods):
    return clip(VL, merge(idle_parts(VL, 2), *mods), loop=False)


def idle_scan():
    """It scans the sky: four quick darting looks (each a snap and a hold), the lids following the eye's pitch."""
    looks = [(1.0, 22, -6), (2.6, -18, 4), (4.4, 8, 12), (6.0, -26, -4)]

    def pose(t):
        y = x = 0.0
        for (t0, ay, ax) in looks:
            e = env(VL, 0.08, 0.2, t0, t0 + 1.3)(t)
            y += ay * e
            x += ax * e
        return x, y
    return var({"eye": {"rotation": lambda t: [pose(t)[0], pose(t)[1], 0]},
                "lid_top": {"rotation": lambda t: [0.35 * pose(t)[0], 0, 0]},
                "lid_bottom": {"rotation": lambda t: [0.35 * pose(t)[0], 0, 0]}})


def idle_dilate():
    """Its pupil yawns wide and slowly closes again, the iris thinning round it; the lids widen."""
    e = env(VL, 0.3, 0.35, 1.2, 6.8)
    return var({"pupil": {"scale": lambda t: [1 + 0.9 * e(t), 1 + 0.9 * e(t), 1]},
                "iris": {"scale": lambda t: [1 - 0.04 * e(t), 1 - 0.04 * e(t), 1], "rotation": lambda t: [0, 0, 20 * e(t)]},
                "lid_top": {"rotation": lambda t: [-8 * e(t), 0, 0]},
                "lid_bottom": {"rotation": lambda t: [6 * e(t), 0, 0]}})


def idle_roll():
    """It rolls about its line of sight, a slow third of a turn and back, the threads coiling round after it."""
    roll = lambda t: 40 * (0.5 - 0.5 * math.cos(TAU * min(1.0, max(0.0, (t - 1.0) / 6.0))))
    m = {"body": {"rotation": lambda t: [0, 0, roll(t)]}}
    for i in range(TRAILS):
        for j in range(4):
            m[tb(i, j)] = {"rotation": (lambda j: lambda t: [0, (0.3 + 0.15 * j) * (roll(t - 0.4) - roll(t)), 0])(j)}
    return var(m)


def idle_sink():
    """It lets itself sink a little, the threads floating up behind, then lifts back with a slow pulse."""
    sink = env(VL, 0.45, 0.3, 0.8, 6.8)
    m = {"root": {"position": lambda t: [0, -2.5 * sink(t), 0]},
         "body": {"rotation": lambda t: [-5 * sink(t), 0, 0]}}
    for i in range(TRAILS):
        m[tb(i, 0)] = {"rotation": lambda t: [-14 * sink(t), 0, 0]}
    return var(m)


# ------------------------------------------------------------------ states
def watch():
    """Watching someone: steady and intent. Hardly any bob, lids a touch narrowed, pupil small, tiny saccades as it
    keeps them in view."""
    L = 3.0
    sac = lambda t: 2.5 * (bump(0.7, 0.1)(t) - bump(1.9, 0.1)(t)) + 1.5 * bump(2.5, 0.08)(t)
    b = {"root": {"position": lambda t: [0, 0.3 * s(1, t, L), 0]},
         "eye": {"rotation": lambda t: [0.6 * sac(t), sac(t), 0]},
         "pupil": {"scale": lambda t: [0.8 + 0.04 * s(2, t, L), 0.8 + 0.04 * s(2, t, L), 1]},
         "lid_top": {"rotation": lambda t: [6 + 1 * s(1, t, L), 0, 0]},
         "lid_bottom": {"rotation": lambda t: [-4 - 1 * s(1, t, L), 0, 0]}}
    b.update(trails(L, 1, 0.6))
    return clip(L, b)


def warn():
    """The warning: it stares hard past its player at the threat. Lids flared wide, pupil a pinpoint, iris
    brightened (swollen), the whole eye trembling, the threads drawn taut and quivering."""
    L = 1.0
    tr = lambda t, ph: math.sin(TAU * 8 * t / L + ph)
    b = {"eye": {"rotation": lambda t: [0.8 * tr(t, 0), 0.8 * tr(t, 1.3), 0], "position": lambda t: [0, 0, -0.6]},
         "pupil": {"scale": lambda t: [0.42 + 0.04 * tr(t, 2), 0.42 + 0.04 * tr(t, 2), 1]},
         "iris": {"scale": lambda t: [1.06, 1.06, 1.15]},
         "lid_top": {"rotation": lambda t: [-12 + 0.8 * tr(t, 0.5), 0, 0]},
         "lid_bottom": {"rotation": lambda t: [10 - 0.8 * tr(t, 0.5), 0, 0]},
         "root": {"position": lambda t: [0, 0.2 * tr(t, 0.2), 0]}}
    for i in range(TRAILS):
        for j in range(4):
            b[tb(i, j)] = {"rotation": (lambda i, j: lambda t: [1.2 * (j + 1) * tr(t, i + j), 1.2 * (j + 1) * tr(t, 2 + i - j), 0])(i, j)}
    return clip(L, b)


def aim():
    """About to fire: a second and a half in which the pupil closes to a pinpoint, the lids narrow on it and the iris
    winds up, faster and faster; the eye leans back and the threads are sucked straight behind it. Held at the end."""
    L = 1.5
    u = lambda t: sst(0.0, 1.35, t)
    tr = lambda t, ph: u(t) * math.sin(TAU * 11 * t + ph)
    b = {"eye": {"position": lambda t: [0, 0, 2.2 * u(t)], "rotation": lambda t: [0.9 * tr(t, 0), 0.9 * tr(t, 1.3), 0]},
         "pupil": {"scale": lambda t: [1 - 0.74 * u(t), 1 - 0.74 * u(t), 1]},
         "iris": {"rotation": lambda t: [0, 0, -300 * (t / L) ** 2.2], "scale": lambda t: [1 + 0.1 * u(t), 1 + 0.1 * u(t), 1 + 0.2 * u(t)]},
         "lid_top": {"rotation": lambda t: [16 * u(t), 0, 0]}, "lid_bottom": {"rotation": lambda t: [-13 * u(t), 0, 0]},
         "body": {"rotation": lambda t: [-5 * u(t), 0, 0]}}
    for i in range(TRAILS):
        for j in range(4):
            b[tb(i, j)] = {"rotation": (lambda i, j: lambda t: [((-14, 9, 9)[i] if j == 0 else 0) * u(t) + 0.7 * (j + 1) * tr(t, i + j), ((0, 14, -14)[i] if j == 0 else 0) * u(t), 0])(i, j)}
    return clip(L, b, loop=False)


def beam():
    """Firing: thrown back by its own beam and leaning into it, lids flung wide, pupil gaping and beating with the light,
    the iris racing round, the threads whipping straight out behind."""
    L = 1.0
    g = lambda t: 0.5 + 0.5 * s(5, t, L)
    b = {"eye": {"position": lambda t: [0, 0, 1.6 + 0.5 * g(t)], "rotation": lambda t: [0.7 * s(9, t, L), 0.7 * s(7, t, L, 1), 0]},
         "pupil": {"scale": lambda t: [1.35 + 0.2 * g(t), 1.35 + 0.2 * g(t), 1]},
         "iris": {"rotation": lambda t: [0, 0, -360 * t / L], "scale": lambda t: [1.08 + 0.04 * g(t), 1.08 + 0.04 * g(t), 1.2]},
         "lid_top": {"rotation": lambda t: [-15 + 1.5 * s(8, t, L), 0, 0]}, "lid_bottom": {"rotation": lambda t: [12 - 1.5 * s(8, t, L), 0, 0]},
         "body": {"rotation": lambda t: [5, 0, 0]}}
    for i in range(TRAILS):
        for j in range(4):
            b[tb(i, j)] = {"rotation": (lambda i, j: lambda t: [3 * (j + 1) * s(5, t, L, -1.1 * j - i), 3.5 * (j + 1) * s(4, t, L, 1 - 1.1 * j - i), 0])(i, j)}
    return clip(L, b)


def draw():
    """Drawing XP up out of sculk: the pupil wide and gulping on each level, the iris swirling
    inward, lids half closed, the eye leaning toward it, threads rippling back."""
    L = 4.0  # a whole turn of the iris; a gulp each half second (the sound of one is half a second)
    g = lambda t: bump(0.12, 0.12)((t % 0.5))
    b = {"pupil": {"scale": lambda t: [1.55 + 0.35 * g(t), 1.55 + 0.35 * g(t), 1]},
         "iris": {"rotation": lambda t: [0, 0, -360 * t / L], "scale": lambda t: [1 - 0.03 * g(t), 1 - 0.03 * g(t), 1]},
         "eye": {"position": lambda t: [0, 0, -0.8 - 0.4 * g(t)]},
         "lid_top": {"rotation": lambda t: [9 + 2 * g(t), 0, 0]},
         "lid_bottom": {"rotation": lambda t: [-7 - 2 * g(t), 0, 0]}}
    for i in range(TRAILS):
        for j in range(4):
            b[tb(i, j)] = {"rotation": (lambda i, j: lambda t: [3 * (j + 1) * s(8, t, L, -0.9 * j - i), 2 * (j + 1) * s(8, t, L, 1 - 0.9 * j - i), 0])(i, j)}
    return clip(L, b)


def pay():
    """Pouring XP into a stone: the iris turns the other way, the pupil beats outward with each level, lids wide."""
    L = 4.0
    g = lambda t: bump(0.15, 0.12)((t % 0.5))
    b = {"pupil": {"scale": lambda t: [0.7 + 0.5 * g(t), 0.7 + 0.5 * g(t), 1]},
         "iris": {"rotation": lambda t: [0, 0, 360 * t / L], "scale": lambda t: [1 + 0.05 * g(t), 1 + 0.05 * g(t), 1]},
         "eye": {"position": lambda t: [0, 0, 0.5 * g(t)]},
         "lid_top": {"rotation": lambda t: [-7, 0, 0]},
         "lid_bottom": {"rotation": lambda t: [6, 0, 0]}}
    for i in range(TRAILS):
        for j in range(4):
            b[tb(i, j)] = {"rotation": (lambda i, j: lambda t: [2 * (j + 1) * s(8, t, L, 0.9 * j + i), 3 * (j + 1) * s(8, t, L, 1 + 0.9 * j + i), 0])(i, j)}
    return clip(L, b)


def drift():
    """Drifting through the air (made for ~2 blocks/s): a slow surge, the eye pitched a little into its way, the
    threads streaming straight back and waving."""
    L = 2.0
    b = {"root": {"position": lambda t: [0, 0.6 * s(1, t, L), 0]},
         "body": {"rotation": lambda t: [4 + 1.5 * s(1, t, L, 0.5), 0, 1.5 * s(1, t, L, 1.5)]},
         "pupil": {"scale": lambda t: [0.9, 0.9, 1]}}
    b.update(trails(L, 2, 0.8, lift=-6))
    return clip(L, b)


# ------------------------------------------------------------------ one-shots
def hurt():
    """Struck: it flinches back and squints hard (the lids nearly, never quite, meet), pupil shrunk, the threads
    flung out, then shakes it off."""
    L = 0.6
    hit = env(L, 0.1, 0.65)
    wob = lambda t: math.sin(TAU * t * 6) * math.exp(-6 * t)
    b = {"eye": {"position": lambda t: [0, 0, 2.0 * hit(t)], "rotation": lambda t: [-8 * hit(t) + 5 * wob(t), 4 * wob(t), 6 * wob(t)]},
         "lid_top": {"rotation": lambda t: [22 * hit(t), 0, 0]},
         "lid_bottom": {"rotation": lambda t: [-18 * hit(t), 0, 0]},
         "pupil": {"scale": lambda t: [1 - 0.5 * hit(t), 1 - 0.5 * hit(t), 1]}}
    for i in range(TRAILS):
        b[tb(i, 0)] = {"rotation": (lambda i: lambda t: [20 * hit(t) * (1 if i == 0 else -0.5), 25 * hit(t) * (i - 1), 0])(i)}
    return clip(L, b, loop=False)


def blink():
    """Arriving from a blink: it unfolds out of its own pupil (everything grows from nothing round it), the pupil
    last to settle."""
    L = 0.5
    grow = lambda t: 1 - (1 - min(1.0, t / 0.3)) ** 3
    b = {"eye": {"scale": lambda t: [0.05 + 0.95 * grow(t)] * 3},
         "pupil": {"scale": lambda t: [1 + 1.5 * (1 - grow(t)) + 0.3 * bump(0.38, 0.1)(t)] * 2 + [1]},
         "iris": {"rotation": lambda t: [0, 0, 120 * (1 - grow(t))]}}
    return clip(L, b, loop=False)


# ------------------------------------------------------------------ small moments (from the idle's first pose and back)
def perk(t):
    """Something moved at the edge of its sight: the eye is on it at once, lids thrown wide, pupil a pinpoint, threads
    flung out stiff. It holds, does not so much as tremble, and lets go."""
    a = snap(t, 0.02, 0.05, 0.16) * (1 - sst(0.38, 0.6, t))
    lid = snap(t, 0.03, 0.05, 0.3) * (1 - sst(0.36, 0.58, t))
    b = snap(t, 0.06, 0.09, 0.2) * (1 - sst(0.38, 0.6, t))
    p = {"eye": {"rotation": [-9 * a, 27 * a, 0], "position": [0, 0, -0.9 * a]},
         "body": {"rotation": [-3 * b, 6 * b, -7 * b]}, "root": {"position": [0, 1.3 * b, 0]},
         "pupil": {"scale": [1 - 0.5 * a, 1 - 0.5 * a, 1]}, "iris": {"scale": [1 + 0.06 * a, 1 + 0.06 * a, 1]},
         "lid_top": {"rotation": [-15 * lid, 0, 0]}, "lid_bottom": {"rotation": [13 * lid, 0, 0]}}
    for i in range(TRAILS):
        for j in range(4):
            w = snap(t, 0.05 + 0.02 * j, 0.08, 0.35) * (1 - sst(0.36, 0.6, t))
            p[tb(i, j)] = {"rotation": [((17, -11, -11)[i] if j == 0 else -2) * w, ((0, -16, 16)[i] if j == 0 else 0) * w - 6 * a * (j > 0), 0]}
    return p


def look_up(t):
    """It sinks and rolls its gaze up to the zenith, pupil opening to the dark there; follows something right across in
    three small jumps, as eyes do; and comes level again, the lids settling last."""
    sink = sst(0.0, 0.7, t) * (1 - sst(1.95, 2.5, t))
    up = sst(0.08, 0.62, t) * (1 - sst(1.9, 2.38, t))
    wide = sst(0.3, 1.0, t) * (1 - sst(1.75, 2.35, t))
    y = 30 * (sst(0.1, 0.6, t) - sum(sst(t0, t0 + 0.11, t) for t0 in (0.85, 1.15, 1.45, 1.68)) / 2 + sst(1.92, 2.4, t))
    p = {"root": {"position": [0, -3.0 * sink, 0]}, "body": {"rotation": [-12 * sink, 0.25 * y, -0.12 * y]},
         "eye": {"rotation": [-32 * up, 0.75 * y, 0]},
         "pupil": {"scale": [1 + 0.5 * wide, 1 + 0.5 * wide, 1]}, "iris": {"rotation": [0, 0, 12 * wide]},
         "lid_top": {"rotation": [-13 * up, 0, 0]}, "lid_bottom": {"rotation": [-5 * wide, 0, 0]}}
    late = lambda j: sst(0.15 + 0.1 * j, 0.8 + 0.1 * j, t) * (1 - sst(1.7 + 0.08 * j, 2.2 + 0.08 * j, t))
    for i in range(TRAILS):
        for j in range(4):
            p[tb(i, j)] = {"rotation": [(9 if j == 0 else 6) * late(j), -0.1 * y * (j + 1) * late(j), 0]}
    return p


def greet(t):
    """To another of its kind: it bows its whole round self, lids drawing slowly almost to (never quite), and as it
    comes up the iris turns and the pupil beats twice, the threads behind it spreading like a hand."""
    bow = sst(0.0, 0.36, t) * (1 - sst(0.46, 0.78, t))
    lids = sst(0.08, 0.38, t) * (1 - sst(0.5, 0.68, t))
    rise = window(t, 0.55, 0.78, 0.86, 1.17)
    beat = bump(0.76, 0.1)(t) + 0.8 * bump(0.96, 0.1)(t)
    p = {"root": {"position": [0, -1.8 * bow + 1.7 * rise, -1.6 * bow]},
         "body": {"rotation": [27 * bow - 9 * rise, 0, 13 * rise - 5 * bow]},
         "iris": {"rotation": [0, 0, 60 * rise], "scale": [1 + 0.05 * beat, 1 + 0.05 * beat, 1]},
         "pupil": {"scale": [1 - 0.25 * lids + 0.6 * beat, 1 - 0.25 * lids + 0.6 * beat, 1]},
         "lid_top": {"rotation": [21 * lids - 7 * rise, 0, 0]}, "lid_bottom": {"rotation": [-15 * lids + 6 * rise, 0, 0]}}
    for i in range(TRAILS):
        for j in range(4):
            u = t - 0.05 * j
            fan = window(u, 0.42, 0.72, 0.84, 1.03)
            drag = sst(0.05, 0.4, u) * (1 - sst(0.5, 0.75, u))
            p[tb(i, j)] = {"rotation": [((30, -20, -20)[i] if j == 0 else (9, -6, -6)[i]) * fan + 5 * drag,
                                        ((0, -30, 30)[i] if j == 0 else (0, -9, 9)[i]) * fan, 0]}
    return p


def main():
    m = Moments(M, base=idle())
    write(M, {"perk": m.once(0.6, perk, fps=50), "look_up": m.once(2.5, look_up, fps=30), "greet": m.once(1.2, greet, fps=30)})
    write(M, {"idle": idle(), "idle_scan": idle_scan(), "idle_dilate": idle_dilate(), "idle_roll": idle_roll(), "idle_sink": idle_sink(),
              "watch": watch(), "warn": warn(), "aim": aim(), "beam": beam(), "draw": draw(), "pay": pay(), "drift": drift(), "hurt": hurt(), "blink": blink()})


if __name__ == "__main__":
    main()
