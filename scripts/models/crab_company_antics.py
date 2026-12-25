#!/usr/bin/env python3
"""What the Knucklebone does in company (boneshoals/CrabCompany): it comes to look at somebody who keeps low and still, sizes
up another of its kind and trades houses with it, knocks as the breath goes by in the marrow, and hides from what flies over.
After the trailer "in company" of the book.

Run after the creature's own scripts, which write its file afresh:  python3 scripts/models/crab_company_antics.py
Directions in the JSON: +X nose-down, +Y to the creature's right, +Z leans its top to its left.
"""
import math

from animlib import TAU, bump, write
from moments import Moments, arc, snap
from posekit import clip, pos, rot, scl, ss, sst, window
from water_antics import CRAB_LEGS, LR, feelers, house, look, rise, ring

LEG_IDS = [(i, s) for i in range(3) for s, _ in LR]


def eyes(p, tall=0.0, back=0.0, turn=0.0, out=0.0, sides="lr"):
    """The stalks drawn out by `tall`, upright and past it by `back`, both leaned to its left by `turn` and apart by `out`."""
    for s, k in LR:
        if s in sides:
            rot(p, f"stalk_{s}", -back, 0, turn - k * out)
            scl(p, f"stalk_{s}", 1, 1 + tall, 1)
            scl(p, "eye_left" if s == "l" else "eye_right", 1, 1 / (1 + tall), 1)


def soft(p):
    """The soft tail held in under the house, however far the body tips back."""
    x = max(0.0, -p["body"]["rotation"][0])
    rot(p, "tail", 0.7 * x, 0, 0)
    scl(p, "tail", *[1 - 0.012 * x] * 3)
    return p


def blink(p, *at):
    for t in at:
        for b, late in (("eye_left", 0), ("eye_right", 0.05)):
            scl(p, b, 1, 1 - 0.85 * bump(t[1] + late, 0.08)(t[0]), 1)


# ================================================================ somebody who keeps still
def visit_peek(t, k=1):
    """Between two scuttles: up on its toes, the eyes drawn out as long as they go, and it leans to one side to see round."""
    p = {}
    low = window(t, 0, 0.1, 0.12, 0.24)
    up = sst(0.1, 0.3, t) * (1 - sst(0.95, 1.2, t))
    side = k * sst(0.32, 0.56, t) * (1 - sst(0.88, 1.15, t))
    pos(p, "body", 1.6 * side, -1.0 * low + 2.3 * up, 0.6 * low - 0.9 * up)
    rot(p, "body", 4 * low - 9 * up, -9 * side, 13 * side)
    house(p, -0.4 * low + 1.8 * up, 0, 3 * low - 5 * up, 8 * side - 5 * ring(t, 0.3, 1, 2.6, 5) * (1 - ss(0.9, 1.1, t)))
    eyes(p, 0.75 * up - 0.3 * low, 10 * up, 17 * side)
    feelers(p, lambda u: window(u, 0.14, 0.34, 0.85, 1.15), t, -18, 12)
    rot(p, "arm_l", 7 * up, 24 * up, 0)
    rot(p, "arm_r", 7 * up, -20 * up, 0)
    return p


def visit_duck(t):
    """They stirred. Down it goes with the house on top of it, claws shut before its face; and then one eye, and the other."""
    p = {}
    down = snap(t, 0.0, 0.12, 0.0) * (1 - sst(1.25, 1.6, t))
    bang = ring(t, 0.12, 1, 5, 8) * (1 - ss(0.5, 0.6, t))
    pos(p, "body", 0, -1.7 * down, 3.4 * down)
    rot(p, "body", 5 * down, 0, 0)
    house(p, -1.9 * down + 0.6 * abs(bang), 0, 7 * down, 5 * bang)
    for (s, k), late in zip(LR, (0.0, 0.34)):
        shut = snap(t, 0.0, 0.09, 0.0) * (1 - sst(0.62 + late, 0.8 + late, t))
        rot(p, f"stalk_{s}", 74 * shut, 0, 0)
        scl(p, f"stalk_{s}", 1, 1 - 0.3 * shut + 0.4 * window(t, 0.62 + late, 0.8 + late, 1.25, 1.5), 1)
        rot(p, f"arm_{s}", -10 * down, k * 26 * down, 0)
        rot(p, f"claw_{s}", -12 * down, k * 34 * down, 0)
    feelers(p, lambda u: snap(u, 0, 0.1, 0) * (1 - sst(1.2, 1.5, u)), t, 30, -14)
    return p


def visit_face(t):
    """At their feet. It gathers itself, tips back under its house till it looks straight up, and stays so: the eyes at their
    longest, the head over to one side, then slowly to the other, feelers out at them and trembling. Then it lets itself down."""
    p = {}
    low = window(t, 0, 0.16, 0.2, 0.42)
    up = sst(0.2, 0.62, t) * (1 - sst(3.0, 3.45, t))
    over = ring(t, 0.62, 1, 2.2, 4) * (1 - ss(1.4, 1.6, t))
    x = look(t, 0.95, 1.25, 1.75, 3.1)
    pos(p, "body", 0.9 * x, -1.1 * low + 2.6 * up + 0.4 * over, 0.7 * low - 1.2 * up)
    rot(p, "body", 5 * low - 33 * up - 4 * over, -7 * x, 13 * x)
    house(p, -0.5 * low + 1.7 * up, 1.0 * up, 4 * low - 15 * up - 4 * ring(t, 0.7, 1, 2, 3) * (1 - ss(1.5, 1.8, t)), 5 * x)
    eyes(p, 0.8 * up - 0.3 * low, -16 * up, 8 * x, 7 * up)
    blink(p, (t, 1.5), (t, 2.5))
    rot(p, "arm_r", 20 * up, -16 * up, 0)
    rot(p, "arm_l", 14 * up - 22 * window(t, 2.0, 2.25, 2.7, 3.0), 18 * up, 0) # the small claw lifts by itself
    rot(p, "finger_l", -26 * window(t, 2.05, 2.3, 2.7, 3.0), 0, 0)
    feelers(p, lambda u: sst(0.4, 0.75, u) * (1 - sst(2.9, 3.3, u)) * (1 + 0.13 * math.sin(TAU * u / 0.19)), t, 12, -20)
    return p


def visit_greet(t):
    """The great claw goes up, slowly, as high as it will go, and opens; it is held there; two snaps; and it is laid down again."""
    p = {}
    low = window(t, 0, 0.18, 0.22, 0.45)
    up = sst(0.2, 0.75, t) * (1 - sst(1.75, 2.2, t))
    shut = bump(1.2, 0.08)(t) + bump(1.48, 0.08)(t)
    pos(p, "body", 0, -0.9 * low + 1.9 * up - 0.5 * shut, 0.5 * low)
    rot(p, "body", 4 * low - 19 * up + 3 * shut, 6 * up, -7 * up)
    house(p, -0.4 * low + 1.3 * up, 0.5 * up, 3 * low - 9 * up - 2 * shut, -5 * up + 3 * ring(t, 0.75, 1, 2, 3) * (1 - ss(1.6, 1.8, t)))
    rot(p, "arm_r", 10 * low - 62 * up, 15 * up, 0)
    rot(p, "claw_r", -30 * up, 0, 0)
    rot(p, "finger_r", -48 * up * (1 - min(1.0, shut)), 0, 0)
    rot(p, "arm_l", 6 * up, 20 * up, 0)
    eyes(p, 0.45 * up, 2 * up, 0, 5 * up)
    feelers(p, lambda u: window(u, 0.4, 0.8, 1.7, 2.1), t, -22, 18)
    return p


def visit_start(t):
    """They stood up! All of it goes out at once, legs, claws and eyes, and the house is left behind in the air over it; down it
    comes on top, and there is only a bone (CrabCompany shuts it as it lands)."""
    p = {}
    out = snap(t, 0.0, 0.07, 0.1) * (1 - sst(0.42, 0.7, t))
    air = arc(t, 0.03, 0.5)
    pos(p, "body", 0, 1.6 * out, 0.8 * out)
    rot(p, "body", -20 * out, 0, 0)
    house(p, 1.2 * out + 4.2 * air, 0, -13 * out + 7 * air, 10 * math.sin(TAU * t / 0.3) * air)
    for i, s in LEG_IDS:
        k = 1 if s == "l" else -1
        rot(p, f"leg_{i}_{s}", 0, k * (i - 1) * 20 * out, k * 34 * out)
        rot(p, f"shin_{i}_{s}", 0, 0, k * -30 * out)
    for s, k in LR:
        rot(p, f"arm_{s}", -52 * out, -k * 34 * out, 0)
        rot(p, f"claw_{s}", -20 * out, 0, 0)
        rot(p, f"finger_{s}", -48 * out, 0, 0)
    eyes(p, 1.0 * out, 4 * out, 0, 16 * out)
    feelers(p, lambda u: snap(u, 0, 0.09, 0) * (1 - sst(0.4, 0.65, u)), t, -46, 26)
    return p


# ================================================================ two that meet
def meet_tall(t):
    """The one that came up: it makes itself tall, the great claw open over its head, and shuts it once. Then low, and close, till
    their feelers touch; and it leans far out to one side to see what kind of house that is behind the other."""
    p = {}
    low = window(t, 0, 0.2, 0.26, 0.5)
    up = sst(0.24, 0.6, t) * (1 - sst(1.4, 1.8, t))
    over = ring(t, 0.6, 1, 2.6, 4) * (1 - ss(1.2, 1.4, t))
    near = sst(2.1, 2.6, t) * (1 - sst(3.95, 4.35, t))
    side = sst(3.0, 3.3, t) * (1 - sst(3.85, 4.2, t))
    shut = bump(1.15, 0.08)(t)
    pos(p, "body", 2.2 * side, -1.2 * low + 2.8 * up + 0.5 * over - 0.7 * near * (1 - side) + 1.2 * side, 0.9 * low + 0.7 * up - 3.4 * near)
    rot(p, "body", 5 * low - 25 * up - 4 * over + 4 * near * (1 - side), -12 * side, 15 * side)
    house(p, -0.5 * low + 1.4 * up + 0.8 * side, 0.6 * up - 1.6 * near, 4 * low - 14 * up + 3 * near, 9 * side + 5 * ring(t, 0.7, 1, 2, 3) * (1 - ss(1.4, 1.6, t)))
    rot(p, "arm_r", 9 * low - 58 * up - 4 * near, 24 * up - 8 * near, 0)
    rot(p, "claw_r", -28 * up, 8 * up, 0)
    rot(p, "finger_r", -52 * up * (1 - shut), 0, 0)
    rot(p, "arm_l", 7 * low - 24 * up, -42 * up + 20 * near, 0)
    rot(p, "finger_l", -30 * up, 0, 0)
    eyes(p, 0.3 * up + 0.7 * side, 6 * up + 4 * side, 16 * side, 7 * up)
    feelers(p, lambda u: window(u, 0.3, 0.65, 1.4, 1.8), t, -30, 22)
    touch(p, t, 2.35, 3.95)
    return p


def meet_low(t):
    """The one it came up to: small first, back under its house with the rim down over it and the eyes just out. Then it thinks
    better of it and goes up too, taller, and shuts its claw twice; low again, feelers to feelers, and a look at the other's house."""
    p = {}
    shy = sst(0.3, 0.55, t) * (1 - sst(1.45, 1.62, t))
    up = sst(1.5, 1.85, t) * (1 - sst(2.45, 2.75, t))
    over = ring(t, 1.85, 1, 2.8, 4) * (1 - ss(2.3, 2.5, t))
    near = sst(2.65, 3.0, t) * (1 - sst(4.0, 4.38, t))
    side = -sst(3.3, 3.6, t) * (1 - sst(3.95, 4.28, t))
    a = abs(side)
    shut = bump(2.1, 0.07)(t) + bump(2.34, 0.07)(t)
    peep = sst(0.8, 1.05, t) * shy
    pos(p, "body", 2.2 * side, -1.5 * shy + 3.2 * up + 0.5 * over - 0.7 * near * (1 - a) + 1.2 * a, 2.4 * shy + 0.6 * up - 3.4 * near)
    rot(p, "body", 7 * shy - 29 * up - 4 * over + 4 * near * (1 - a), 12 * a, 15 * side)
    house(p, -1.4 * shy + 1.7 * up + 0.8 * a, 0.5 * up - 1.6 * near, 9 * shy - 16 * up + 3 * near, 9 * side)
    rot(p, "arm_r", -8 * shy - 64 * up - 4 * near, -18 * shy + 26 * up - 8 * near, 0)
    rot(p, "claw_r", -30 * up, -20 * shy + 8 * up, 0)
    rot(p, "finger_r", -54 * up * (1 - min(1.0, shut)), 0, 0)
    rot(p, "arm_l", -8 * shy - 34 * up, 22 * shy - 46 * up + 20 * near, 0)
    rot(p, "claw_l", 0, 24 * shy, 0)
    rot(p, "finger_l", -34 * up, 0, 0)
    eyes(p, 0.35 * up + 0.7 * a, -48 * (shy - peep) + 6 * up + 4 * a, 16 * side + 9 * peep * math.sin(TAU * (t - 0.8) / 0.7), 8 * up)
    feelers(p, lambda u: window(u, 1.55, 1.9, 2.4, 2.7), t, -34, 24)
    feelers(p, lambda u: window(u, 0.3, 0.55, 1.4, 1.6), t, 26, -8)
    touch(p, t, 2.85, 3.95)
    return p


def touch(p, t, a, b):
    """The feelers straight out before it, stroking what they meet."""
    for i, (s, k) in enumerate(LR):
        w = sst(a, a + 0.25, t) * (1 - sst(b, b + 0.25, t))
        q = math.sin(TAU * t / 0.33 + 2.2 * i) * w
        rot(p, f"antenna_{s}", 20 * w + 9 * q, k * 24 * w, 0)
        rot(p, f"antenna_{s}_tip", -14 * w + 12 * q, k * 8 * w, 0)


# ================================================================ trading houses
# Played by two that face each other TRADE_GAP apart, begun in the same tick. Each lets its house down, puts its eyes out of the
# door, starts and thinks better of it; then it is out, soft tail and all, and very low; it hurries past the other on its right,
# turns, backs in tail first, and heaves at its new house: too heavy, and then up. Set down and drawn in, each shrinks to nothing
# and comes up again in its own house, where Knucklebone has it: both are shut by then, and nothing of it shows.
# The house a crab tries on is the other's: Trade.shell moves it by what the other one does.
TRADE = 5.6
TRADE_GAP = 38.4                            # model pixels between the two: 2.4 blocks, CrabCompany.GAP
OUT, IN_Z, SMALL = 8.5, 7.6, 0.72           # as in knucklebone_anims.py
DOCK = -(TRADE_GAP - 2.0)
HOME = 5.25                                 # when both are back in their own


class Trade:
    """One of the two: when it does what. The second hangs back, and then has to hurry the more."""
    def __init__(self, false, out, run, back, heave, up, draw):
        self.false, self.out, self.run, self.back, self.heave, self.up, self.draw = false, out, run, back, heave, up, draw

    def bare(self, t):
        return sst(self.out[0], self.out[1], t) * (1 - sst(self.back[0], self.back[1], t))

    def place(self, t):
        """(x, z, turn) of its body."""
        def side(v):
            return 10.0 * math.sin(math.pi * v) ** 2
        u = ss(self.run[0], self.run[1], t)
        start, far = -OUT, DOCK + OUT
        z = start * sst(self.out[0], self.out[1], t) - 3.0 * bump(self.false, 0.2)(t) + (far - start) * u + (DOCK - far) * sst(self.back[0], self.back[1], t)
        ds = (side(min(1, u + 0.01)) - side(max(0, u - 0.01))) / 0.02
        turn = math.degrees(math.atan2(ds, abs(far - start))) + 180 * sst(self.run[1] - 0.12, self.back[0], t)
        return -side(u), z - IN_Z * sst(self.draw[0], self.draw[1], t), turn

    def shell(self, t):
        """(up, tip back, roll) of the house it tries on."""
        h, u = self.heave, sst(self.up, self.up + 0.2, t) * (1 - snap(t, self.draw[0] - 0.1, 0.1, 0.0))
        try_ = window(t, h, h + 0.16, h + 0.2, h + 0.27)
        bang = ring(t, h + 0.27, 1, 5, 8) * (1 - ss(self.up, self.up + 0.1, t)) + 1.2 * ring(t, self.draw[0], 1, 5, 7)
        sway = math.sin(TAU * (t - self.up - 0.1) / 0.62) * u
        return 0.7 * try_ + 2.9 * u + 0.5 * abs(bang), 10 * try_ + 5 * u, 10 * sway + 4 * bang + 5 * try_

    def pose(self, t, other):
        p = {}
        x, z, turn = self.place(t)
        bare, draw = self.bare(t), sst(self.draw[0], self.draw[1], t)
        fear = window(t, self.out[1] - 0.05, self.out[1] + 0.08, self.run[0], self.run[0] + 0.15)
        run = window(t, self.run[0], self.run[0] + 0.12, self.run[1] - 0.05, self.run[1] + 0.12)
        going = min(1.0, run + 0.7 * window(t, self.out[0], self.out[0] + 0.1, self.out[1] - 0.1, self.out[1]) + 0.8 * window(t, self.run[1], self.run[1] + 0.1, self.back[1] - 0.1, self.back[1])
                    + 0.6 * bump(self.false, 0.22)(t))
        step = math.sin(TAU * t / 0.15) * going
        up_, _, sway = self.shell(t)
        on = min(1.0, up_ / 2.9) * (1 if t > self.back[1] else 0)
        strain = window(t, self.heave - 0.12, self.heave, self.heave + 0.24, self.heave + 0.34) + window(t, self.up - 0.14, self.up - 0.02, self.up + 0.04, self.up + 0.2)
        # its own body. Home again, it stands in its own house, folded up
        home = t >= HOME
        gone = 1 - ss(HOME - 0.1, HOME - 0.02, t) * (1 - ss(HOME + 0.02, HOME + 0.1, t)) * 0.999
        small = (1 - (1 - SMALL) * draw) * gone
        pos(p, "body", 0 if home else x, -0.2 * draw - 1.0 * bare * (1 - run) - 0.4 * run + 0.35 * abs(step) - 1.0 * strain * (1 - draw) + 1.5 * on * (1 - draw), IN_Z if home else z)
        rot(p, "body", (3 * run - 5 * fear + 7 * strain - 6 * on) * (1 - draw), 0 if home else turn, (2.5 * step + 0.7 * sway * on) * (1 - draw))
        scl(p, "body", small, small, small)
        for i, s in LEG_IDS:
            k = 1 if s == "l" else -1
            g = step * (1 if (i + (s == "r")) % 2 else -1)
            wide = (0.4 * bare * (1 - run) + strain) * (1 - draw)
            rot(p, f"leg_{i}_{s}", 0, 20 * g + k * (i - 1) * -20 * draw, k * (14 * max(0, g) + 7 * wide + 58 * draw))
            rot(p, f"shin_{i}_{s}", 0, 0, -k * (6 * wide + 118 * draw))
            scl(p, f"leg_{i}_{s}", *[1 - 0.45 * draw] * 3)
        peep = window(t, 0.32, 0.45, self.out[0], self.out[0] + 0.2) + fear
        pass_ = bump((self.run[0] + self.run[1]) / 2, 0.3)(t)
        for s, k in LR:
            o = 1.4 if s == "r" else 0
            rot(p, f"stalk_{s}", -10 * peep + 20 * run + 78 * draw, 0, (24 * math.sin(TAU * t / 0.42 + o) * peep + 22 * pass_) * (1 - draw))
            scl(p, f"stalk_{s}", 1, (1 + 0.5 * peep * (1 - draw)) * (1 - 0.3 * draw), 1)
            rot(p, f"antenna_{s}", (22 * math.sin(TAU * t / 0.24 + k) * bare - 20 * run) * (1 - draw) + 26 * draw, k * 34 * draw, 0)
            scl(p, f"antenna_{s}", *[1 - 0.8 * draw] * 3)
            # claws held in under its chin while it has nothing on
            rot(p, f"arm_{s}", (-16 * bare - 14 * strain) * (1 - draw), k * (24 * bare * (1 - draw) + 42 * draw), 0)
            pos(p, f"arm_{s}", k * 0.6 * draw, 0, 1.6 * draw)
            scl(p, f"arm_{s}", *[1 - 0.2 * draw] * 3)
            rot(p, f"claw_{s}", 0, k * (18 * bare * (1 - draw) + 40 * draw), 0)
        # the soft part, curled under and shaking
        rot(p, "tail", (-14 * bare + 16 * run) * (1 - draw), (9 * math.sin(TAU * t / 0.3) * run + 2.5 * math.sin(TAU * t / 0.09) * fear + 14 * math.sin(TAU * t / 0.36) * window(t, self.run[1], self.run[1] + 0.1, self.back[1], self.back[1] + 0.1)) * (1 - draw), 0)
        rot(p, "tail_2", -20 * bare * (1 - draw), 14 * math.sin(TAU * t / 0.3 - 0.9) * run, 0)
        scl(p, "tail", *[1 - 0.65 * draw] * 3)
        pos(p, "tail", 0, 0, -1.5 * draw)
        # its house: let down with a bump, bare till the other one tries it on
        y, tip, roll = other.shell(t)
        bang = ring(t, 0.2, 1, 5, 8) * (1 - ss(0.6, 0.7, t))
        nudge = bump(self.out[0] + 0.15, 0.13)(t)
        house(p, -2.0 * ss(0.05, 0.2, t) ** 2 + 0.5 * abs(bang) + y, 0, -tip, 5 * bang + 4 * nudge + roll)
        shut = ss(other.draw[1] - 0.05, other.draw[1] + 0.03, t) # the dark is drawn in after it: only bone shows
        for w in ("way_knuckle", "way_block", "way_skull"):
            pos(p, w, 0, 0, 1.6 * shut)
        return p


FIRST = Trade(0.62, (0.85, 1.15), (1.35, 2.35), (2.6, 2.95), 3.2, 3.62, (4.5, 4.8))
SECOND = Trade(0.95, (1.25, 1.5), (1.58, 2.48), (2.7, 3.02), 3.36, 3.8, (4.72, 5.0))


# ================================================================ what goes by
def breath_knock(t):
    """It goes still and listens, feelers up; reaches the great claw up and back over its own head, and knocks with it on the brow of
    its house: twice, a wait with the claw cocked, and twice more. The house jumps on its back at each."""
    p = {}
    hear = window(t, 0.0, 0.14, 0.3, 0.5)
    up = sst(0.2, 0.52, t) * (1 - sst(2.05, 2.5, t))
    hits = [bump(b, 0.095)(t) for b in KNOCKS]
    hit = min(1.0, sum(hits))
    wait = window(t, 1.08, 1.25, 1.4, 1.55)
    bang = sum((1 if i % 2 else -1) * bump(b + 0.07, 0.08)(t) for i, b in enumerate(KNOCKS))
    pos(p, "body", 0, -0.9 * hear + 1.8 * up - 1.0 * hit, 0.5 * up)
    rot(p, "body", 3 * hear - 17 * up + 5 * hit, 6 * up, 0)
    house(p, -0.3 * hear + 0.9 * up + 1.1 * abs(bang), 0.7 * hit, -5 * up - 5 * hit, 6 * bang)
    rot(p, "arm_r", -66 * up - 12 * hit, 4 * up, 0)
    rot(p, "claw_r", 34 * up - 73 * hit, -20 * up, 0)
    rot(p, "arm_l", 8 * up, 20 * up, 0)
    eyes(p, 0.5 * hear + 0.35 * up + 0.3 * wait, 4 * hear - 6 * up + 6 * wait, -13 * wait, 6 * up)
    feelers(p, lambda u: window(u, 0.0, 0.2, 2.0, 2.4) * (1 + 0.15 * math.sin(TAU * u / 0.14) * window(u, 1.05, 1.2, 1.4, 1.55)), t, -40, 12)
    return p


KNOCKS = (0.75, 1.03, 1.7, 1.98) # .28 s apart: as the sound of it has them (CrabCompany.KNOCK_PITCH)


def dread_up(t):
    """A shadow. It stops dead; the head goes back and both eyes up after what is up there, claws half open before it, and there it
    hangs, turning with it, its house rattling on its back. It is shut in the middle of that (CrabCompany.HIDE_AT); if not, it sinks."""
    p = {}
    low = window(t, 0, 0.08, 0.14, 0.3)
    up = sst(0.13, 0.36, t) * (1 - sst(2.2, 2.6, t))
    over = ring(t, 0.36, 1, 2.6, 4) * (1 - ss(1.3, 1.5, t))
    sink = sst(1.35, 1.8, t) * (1 - sst(2.2, 2.6, t))
    x = look(t, 0.45, 0.85, 1.65, 2.6) * (1 - ss(2.2, 2.6, t))
    shake = math.sin(TAU * t / 0.085) * window(t, 0.75, 1.1, 1.9, 2.2)
    pos(p, "body", 0, -1.3 * low + 1.5 * up + 0.4 * over - 1.9 * sink, 1.0 * low + 0.5 * up + 1.6 * sink)
    rot(p, "body", 5 * low - 40 * up - 4 * over + 5 * sink, -11 * x, 5 * x)
    house(p, -0.6 * low + 1.2 * up - 2.0 * sink + 0.15 * shake, 0.8 * up, 4 * low - 16 * up + 8 * sink, 1.5 * shake)
    eyes(p, 0.95 * up - 0.3 * low, -5 * up, 9 * x, 3 * up)
    for s, k in LR:
        rot(p, f"arm_{s}", 24 * up - 22 * sink, k * (12 * up + 14 * sink), 0)
        rot(p, f"finger_{s}", -30 * up * (1 - sink), 0, 0)
    feelers(p, lambda u: sst(0.14, 0.34, u) * (1 - sst(2.1, 2.5, u)), t, -30, 14)
    return p


def shut_spy(t):
    """Later, one eye. The rim comes up a finger's breadth; one stalk is put out under it, straight up, and turned slowly round the
    whole sky; it stops, looks again at one place; and then it is gone and the rim is down."""
    p = {}
    crack = 0.3 * sst(0.1, 0.35, t) + 0.7 * sst(0.55, 0.9, t) - snap(t, 3.62, 0.09, 0.0)
    eye = sst(0.7, 1.1, t) * (1 - snap(t, 3.5, 0.08, 0.0))
    up = sst(1.25, 1.6, t)
    x = look(t, 1.65, 2.1, 2.75, 3.0) + 0.9 * window(t, 3.05, 3.15, 3.5, 3.6)
    bang = ring(t, 3.71, 1, 5, 7) * (1 - ss(3.9, 3.98, t))
    house(p, 2.6 * crack + 0.5 * abs(bang), 0.5 * crack, -21 * crack, 4 * bang + 4 * crack)
    rise(p, 0, 4.9 * eye)
    pos(p, "body", 1.2 * eye, 0.4 * eye, 0)
    rot(p, "body", -8 * eye, 0, 0)
    scl(p, "stalk_l", *[1 - 0.95 * eye] * 3) # the other stays well in
    rot(p, "stalk_r", -78 * eye - 12 * up * eye, 0, 38 * x * eye)
    scl(p, "stalk_r", 1, 1 + (0.6 + 0.7 * up) * eye, 1)
    scl(p, "eye_right", 1, 1 - 0.85 * bump(2.45, 0.08)(t), 1)
    return p


if __name__ == "__main__":
    out, shut = Moments("knucklebone", "idle", legs=CRAB_LEGS), Moments("knucklebone", "hidden")
    write("knucklebone", {
        "visit_peek": out.once(1.2, lambda t: soft(visit_peek(t))), "visit_lean": out.once(1.2, lambda t: soft(visit_peek(t, -1))), "visit_duck": out.once(1.7, visit_duck),
        "visit_face": out.once(3.5, lambda t: soft(visit_face(t))), "visit_greet": out.once(2.3, lambda t: soft(visit_greet(t))), "visit_start": out.once(0.8, lambda t: soft(visit_start(t)), plant=False, ease=0.04),
        "meet_tall": out.once(4.4, lambda t: soft(meet_tall(t))), "meet_low": out.once(4.4, lambda t: soft(meet_low(t))),
        "trade_first": clip(TRADE, lambda t: FIRST.pose(t, SECOND), loop="hold", fps=36), "trade_second": clip(TRADE, lambda t: SECOND.pose(t, FIRST), loop="hold", fps=36),
        "breath_knock": out.once(2.6, lambda t: soft(breath_knock(t))), "dread_up": out.once(2.7, lambda t: soft(dread_up(t))), "shut_spy": shut.once(4.0, shut_spy),
    })
    near = min((math.hypot(a[0] + b[0], a[1] + TRADE_GAP + b[1]), i / 100) for i in range(int(TRADE * 100)) for a, b in [(FIRST.place(i / 100), SECOND.place(i / 100))])
    print("the two traders' bodies come within %.1f px of each other, at %.2f s" % near)
