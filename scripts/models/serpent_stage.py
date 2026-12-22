"""Clips for the Wyrms, on dragon_stage.py: their long body laid along any line, and the moves both of them make.

In the air the spine is not in the clips: anim/motion/SerpentMotion bends it after the way its head went. The clips hold the
legs, jaws, whiskers and frills there, and the whole body where it lies down (coil, curl, wake, death). An overlay (`over`)
adds a little to whatever the spine is doing.

A line is one (yaw, pitch, roll) a link, in degrees and in the world: yaw + toward its left going back, pitch + tail up,
roll + onto its left side.
"""
import math

import numpy as np

from dragon_stage import Pose, Stage, bump, clamp, ease, euler, keys, ring, strike, turn, wave

SIDES = ((1, "left"), (-1, "right"))
LEGS = (("foreleg", 1, 0.0), ("foreleg", -1, 0.5), ("hindleg", -1, 0.22), ("hindleg", 1, 0.72))  # a newt's gait


def facing(yaw, pitch, roll=0.0):
    return turn((0, yaw, 0)) @ turn((pitch, 0, 0)) @ turn((0, 0, roll))


class Serpent(Stage):
    def __init__(self, model, links, link, high, front, necks, rest_neck):
        """links of `link` px, the spine `high` px up at rest, its first joint at z = `front`; rest_neck: the neck's own slope."""
        super().__init__(model, {})
        self.n, self.link, self.high, self.front, self.necks, self.rest_neck = links, link, high, front, necks, rest_neck
        self.body = ["body_%d" % i for i in range(1, links + 1)] + ["tail_tip"]

    # ------------------------------------------------ lines
    def lay(self, p, line):
        """Bends the spine along `line`: one (yaw, pitch, roll) for each link and the tail's end."""
        before = np.eye(3)
        for b, a in zip(self.body, line):
            now = facing(*a)
            p.r[b] = euler(before.T @ now)
            before = now
        return p

    def lay_neck(self, p, line):
        """The same forward: one for each neck link and the head; yaw + turns it to its right, pitch + nose down."""
        before = np.eye(3)
        for b, a in zip(["neck_%d" % (i + 1) for i in range(self.necks)] + ["head"], line):
            now = facing(*a)
            p.r[b] = euler(before.T @ now)
            before = now
        return p

    def heap(self, bend, layer, floor, turns_up=1.0):
        """A coil on the ground: every link turns `bend` degrees on the last; it winds down from a layer above the floor to the
        floor itself and goes on round there, easing out. Returns the line, and where its first joint lies (geo x, y, z)."""
        per = 360 / bend
        ys = [floor + layer * (1 - ease(0.15, turns_up, i / per)) for i in range(self.n + 2)]
        line, at, spots, yaw = [], np.zeros(3), [], 0.0
        for i in range(self.n + 1):
            yaw += bend * (1 if i else 0.5) * (1 - 0.36 * ease(per * 0.95, self.n + 1, i))  # wider as it goes round outside itself
            pitch = math.degrees(math.asin(clamp((ys[i + 1] - ys[i]) / self.link, -0.7, 0.7)))
            line.append((yaw, pitch, 0.0))
            spots.append(at.copy())
            a, b = math.radians(yaw), math.radians(pitch)
            at = at + self.link * np.array([math.sin(a) * math.cos(b), 0, math.cos(a) * math.cos(b)])
        mid = np.mean(spots[:int(round(per))], axis=0)
        return line, (-mid[0], ys[0], -mid[2])

    def put(self, p, at, k=1.0):
        """Moves its first joint to `at` (geo x, y, z), k of the way there."""
        return p.pos("root", at[0] * k, (at[1] - self.high) * k, (at[2] - self.front) * k)

    # ------------------------------------------------ small parts
    def whiskers(self, p, u, amp=9.0, cycles=1, back=0.0, lift=0.0, off=0.0):
        """They drift in a wave of their own, swept `back` along its cheeks."""
        for sx, s in SIDES:
            for stem, late in (("whisker_", 0.0), ("barbel_", 0.13)):  # the Elder Wyrm has a second pair
                for k in range(3):
                    n = stem + s + ("" if k == 0 else "_%d" % (k + 1))
                    if n not in self.rig.bones:
                        continue
                    a, at = amp * (0.7 + 0.5 * k), off + late
                    p.rot(n, a * 0.6 * wave(u * cycles, 0.17 * k + at + 0.1 * sx) + lift / (k + 1), (-back / (1 + 0.8 * k) + a * 0.5 * wave(u * cycles, 0.2 * k + 0.3 + at)) * sx, 0)
        return p

    def mane(self, p, u, amp=5.0, cycles=1, lift=0.0, out=0.0):
        """Its locks and beard stirring, each length after the one before; `lift` streams them back, `out` stands them off its neck."""
        for i in range(1, self.necks + 1):
            for sx, s in SIDES:
                for k in range(3):
                    n = "mane_%s_%d%s" % (s, i, "" if k == 0 else "_%d" % (k + 1))
                    if n in self.rig.bones:
                        a = amp * (0.6 + 0.4 * k)
                        p.rot(n, lift / (1 + k) + a * wave(u * cycles, 0.16 * k + 0.11 * i + 0.07 * sx), (out / (1 + k) + 0.6 * a * wave(u * cycles, 0.18 * k + 0.13 * i + 0.3)) * sx, 0)
        for k in range(3):
            n = "beard" if k == 0 else "beard_%d" % (k + 1)
            if n in self.rig.bones:
                a = amp * (0.7 + 0.4 * k)
                p.rot(n, lift * 0.8 / (1 + k) + a * wave(u * cycles, 0.17 * k + 0.2), 0.7 * a * wave(u * cycles, 0.2 * k + 0.45), 0)
        return p

    def frills(self, p, out=0.0, up=0.0):
        """+ stands them out from its cheeks, - lays them back."""
        for sx, _ in SIDES:
            p.side("frill", sx, y=out, x=up).side("frill_tip", sx, y=out * 0.6)
        return p

    def crests(self, p, up):
        for i in range(self.necks):
            p.rot("crest_%d" % (i + 1), up)
        return p.rot("crest_head", up * 0.8)

    def scales(self, p, up, run=None):
        """Its back scales raised, all alike or by run(u) along it."""
        for i in range(1, self.n + 1):
            p.rot("spine_%d" % i, (up if run is None else up * run(i / self.n)))
        return p

    def fins(self, p, at, run=None):
        for i in range(1, self.n + 1):
            v = at if run is None else at * run(i / self.n)
            if "fin_left_%d" % i in self.rig.bones:
                p.rot("fin_left_%d" % i, 0, 0, v).rot("fin_right_%d" % i, 0, 0, -v)
        return p

    def tuck(self, p, k=1.0, paddle=0.0, u=0.0):
        """Its legs folded back along the belly (k 1) or hanging, paddling by that many degrees."""
        for kind, sx, ph in LEGS:
            f = 1 if kind == "foreleg" else 1.08
            p.side(kind, sx, x=74 * k * f + paddle * wave(u, ph), z=-(6 + 8 * k))
            p.side(kind + "_low", sx, x=10 * k - (1 - k) * 14 + 0.8 * paddle * wave(u, ph + 0.14))
            p.side(kind + "_foot", sx, x=58 * k + 16 * (1 - k) + 0.9 * paddle * wave(u, ph + 0.26))
        return p

    def lids(self, p, shut):
        return p.scale_both("eye", 1, 1 - 0.88 * clamp(shut), 1)

    def taste(self, p, t, *times, reach=4.0):
        """The tongue flicked out at each of the given times, quivering."""
        k = sum(bump(a, a + 0.12, a + 0.36, a + 0.52, t) for a in times)
        p.pos("tongue", 0, 0, -reach * k).rot("tongue", k * (5 + 12 * math.sin(math.tau * 7 * t)))
        return p.rot("jaw", 7 * k)

    # ------------------------------------------------ what both of them do
    def common(self, floor, bend, layer, turns_up, neck, slow=1.0, size=1.0):
        """Writes the moves they share, `slow` times as long. floor: how high its spine lies on the ground; neck: how it lays its
        neck and head over its own coil (a line for lay_neck)."""
        st, n = self, self.n
        line, spot = st.heap(bend, layer, floor, turns_up)
        S = slow

        def rest(p, t, u):
            st.lay(p, line)
            st.lay_neck(p, neck)
            st.put(p, spot)
            st.tuck(p, 1.0)
            st.fins(p, 26)
            st.frills(p, -26)
            st.whiskers(p, 0, 0, back=34, lift=-8)
            st.scales(p, -7)
            st.crests(p, -8)
            st.lids(p, 1)
            return p

        def curl(p, t, u):
            rest(p, t, u)
            b = 0.5 - 0.5 * math.cos(math.tau * u)
            for i in range(1, n + 1):  # a breath swells down it
                k = 0.5 - 0.5 * math.cos(math.tau * (u - 0.22 * i / n))
                p.scale("body_%d" % i, 1 + 0.035 * k * (1 if i == 1 else 0)).rot("spine_%d" % i, 2.2 * k)
            p.rot("head", -1.4 * b).scale("throat", 1, 1 + 0.12 * b, 1)
            p.rot("tail_tip", 0, 7 * wave(u, 0.1) + 5 * bump(0.55, 0.62, 0.66, 0.75, u) * wave(u * 9))
            st.whiskers(p, u, 3, 1)
        st.clip("curl", 5.0 * S, curl, loop=True)
        lying = rest(Pose(), 0, 0)
        st.lying = lying

        def wound(p, w, at):
            """Its line with each link's turn w(i) done."""
            yaw, out = 0.0, []
            for i, (y, pi, r) in enumerate(line):
                yaw += (y - (line[i - 1][0] if i else 0)) * w(i)
                out.append((yaw, pi * w(i), 0))
            st.lay(p, out)
            st.put(p, spot, at)

        def coil(p, t, u):
            t /= S
            wound(p, lambda i: ease(0.25 + 0.075 * 14 * i / n, 1.15 + 0.095 * 14 * i / n, t), ease(0.05, 1.3, t))
            k = ease(1.2, 2.5, t)
            st.lay_neck(p, [tuple(v * ease(0.7 + 0.2 * j, 2.0 + 0.25 * j, t) for v in a) for j, a in enumerate(neck)])
            reach = bump(0.0, 0.35, 0.7, 1.4, t)  # its legs feel for the ground
            st.tuck(p, 0.75 + 0.25 * k - 0.95 * reach)
            st.fins(p, 26 * k + 12 * reach)
            st.frills(p, 12 * reach - 26 * k)
            st.whiskers(p, t / 2, 6 * (1 - k), back=34 * k, lift=-8 * k)
            st.scales(p, -7 * k + 9 * bump(0.4, 1.0, 1.6, 2.4, t))
            st.crests(p, -8 * k)
            st.lids(p, 0.5 * bump(1.3, 1.5, 1.6, 1.8, t) + ease(2.1, 2.7, t))
            p.rot("jaw", 5 * bump(1.7, 2.0, 2.2, 2.6, t))  # a sigh as it lies down
            p.scale("throat", 1, 1 + 0.25 * bump(1.5, 1.8, 2.1, 2.6, t), 1)
        st.clip("coil", 2.9 * S, coil)

        def wake(p, t, u):
            t /= S
            wound(p, lambda i: 1 - ease(0.45 + 0.055 * 14 * i / n, 1.25 + 0.065 * 14 * i / n, t), 1 - ease(0.35, 1.3, t))
            k = 1 - ease(0.1, 0.9, t)
            up = bump(0.0, 0.45, 0.8, 1.6, t)
            st.lay_neck(p, [tuple(v * k for v in a) for a in neck])
            p.rot("neck_1", -24 * up).rot("head", 10 * up)
            yawn = bump(0.35, 0.7, 0.95, 1.3, t)
            p.rot("jaw", 34 * yawn).rot("head", -14 * yawn)
            p.pos("tongue", 0, 0, -2.5 * yawn).rot("tongue", -14 * yawn)
            st.lids(p, clamp(k + 0.9 * yawn))
            st.tuck(p, 0.75 + 0.25 * k - 0.8 * bump(0.5, 0.9, 1.1, 1.7, t))  # pushes off
            st.fins(p, 26 * k - 14 * bump(0.8, 1.15, 1.3, 1.9, t))
            st.frills(p, -26 * k + 22 * bump(0.6, 0.95, 1.2, 1.7, t))
            st.whiskers(p, t / 1.5, 7 * (1 - k), back=34 * k, lift=-8 * k)
            st.crests(p, -8 * k + 16 * yawn)
            for i in range(1, n + 1):  # a shake runs down it
                d = t - 1.15 - 0.45 * i / n
                q = math.exp(-3.6 * d) * math.sin(math.tau * 4.2 * d) if d > 0 else 0
                p.rot("body_%d" % i, 0, 0, 7 * q).rot("spine_%d" % i, 16 * abs(q) - 7 * k)
        st.clip("wake", 2.3 * S, wake)

        # ---- over the curl
        def peer(p, t, u):
            """It stirs, too comfortable to get up: its head comes off the coil, looks one way and the other, tastes the air."""
            rest(p, t, u)
            k = bump(0.0, 0.5, 2.3, 3.0, t)
            look = 30 * keys(t, (0.4, 0), (0.95, 1), (1.3, 0.9), (1.85, -1), (2.2, -0.8), (2.8, 0))
            st.lay_neck(p, [tuple(v * (1 - k) + (-(48 - 14 * j) if ax == 1 and j < st.necks else 0) * k for ax, v in enumerate(a)) for j, a in enumerate(neck)])
            p.rot("head", 4 * k, look, 0.25 * look)
            st.frills(p, 40 * k)
            st.whiskers(p, t, 5 * k, back=-30 * k, lift=8 * k)
            st.taste(p, t, 0.85, 1.75)
            st.crests(p, 14 * k)
            p.scale_both("eye", 1, 1, 1)
            v = clamp(1 - 1.25 * k + 0.9 * bump(1.45, 1.52, 1.56, 1.66, t))
            for sx, s in SIDES:
                p.s["eye_" + s] = [1, 1 - 0.88 * v, 1]
        st.clip("peer", 3.0, peer, over=lying)

        def dream(p, t, u):
            k = bump(0, 0.3, 1.6, 2.2, t)
            p.rot("jaw", 4 * k * abs(wave(t * 1.4))).rot("tail_tip", 0, 12 * k * wave(t * 2.3))
            for kind, sx, ph in LEGS:
                p.side(kind + "_foot", sx, x=14 * k * wave(t * 2.1, ph))
            st.frills(p, 8 * k * wave(t * 1.7))
            st.whiskers(p, t * 1.3, 6 * k)
            for i in range(n - 4, n + 1):
                p.rot("body_%d" % i, 0, 2.5 * k * wave(t * 1.6, i * 0.1))
        st.clip("dream", 2.2, dream, over=Pose())

        # ---- on the ground and in the air
        def slither(p, t, u):
            p.pos("root", 0, floor - st.high, 0)
            st.lay_neck(p, [(0, -20 * size, 0)] + [(0, -8, 0)] * (st.necks - 1) + [(0, 4, 0)])  # its head held up off the ground
            st.tuck(p, 0.9, 6, u)
            st.fins(p, 20)
            st.whiskers(p, u, 7, 1, back=8)
            p.scale("throat", 1, 1 + 0.08 * wave(u), 1)
            st.taste(p, t, 0.9)
        st.clip("slither", 2.6 * S, slither, loop=True)

        def flinch(sx):
            def f(p, t, u):
                k = strike(0, 0.07, 0.6, t, 0.1)
                p.rot("neck_1", 0, 12 * k * sx).rot("head", 0, 10 * k * sx, 10 * k * sx)
                for i in range(1, 6):
                    d = strike(0.02 * i, 0.08 + 0.03 * i, 0.6 + 0.03 * i, t, 0.1)
                    p.rot("body_%d" % i, 0, 8 * d * sx * (1 if i < 3 else -0.8))
            return f
        st.clip("flinch_left", 0.8, flinch(1), over=Pose())
        st.clip("flinch_right", 0.8, flinch(-1), over=Pose())

        def hurt(p, t, u):
            k = strike(0, 0.06, 0.55, t, 0.15)
            p.rot("jaw", 24 * k).rot("head", -14 * k).rot("neck_1", -10 * k)
            p.scale_both("eye", 1, 1 - 0.75 * clamp(k), 1)
            st.frills(p, 26 * k)
            st.crests(p, 22 * k)
            for i in range(1, n + 1):
                d = strike(0.012 * i, 0.07 + 0.018 * i, 0.5 + 0.02 * i, t, 0.1)
                p.rot("spine_%d" % i, 20 * d)
            for sx, _ in SIDES:
                p.side("foreleg", sx, x=-26 * k, z=-14 * k).side("hindleg", sx, x=-18 * k, z=-10 * k)
        st.clip("hurt", 0.85, hurt, over=Pose())

        def look_back(p, t, u):
            k = bump(0, 0.45, 1.3, 1.9, t)
            for i in range(st.necks):
                p.rot("neck_%d" % (i + 1), -5 * k, 62 * k / st.necks, 10 * k / st.necks)
            p.rot("head", 6 * k, 34 * k, 8 * k)
            st.frills(p, 14 * k)
            p.scale_both("eye", 1, 1 - 0.85 * bump(0.75, 0.82, 0.86, 0.95, t), 1)
        st.clip("look_back", 1.9 * S, look_back, over=Pose())

        # ---- its death: a shudder, its head goes back, then the life goes out of the wave and it lies over on its side
        import random
        r = random.Random(st.model)
        bends = [(16 * math.sin(math.tau * (0.75 * i / n + 0.1)) + r.uniform(-4, 4)) * 14 / n for i in range(n + 1)]
        flank = floor * 0.94

        def death(p, t, u):
            t /= S
            back = bump(0, 0.3, 0.5, 1.1, t)
            line2, yaw = [], 0.0
            for i in range(n + 1):
                x = i / n
                over = ease(0.5 + 0.35 * x, 1.35 + 0.35 * x, t)  # it rolls from the shoulders back
                yaw += bends[i] * ease(0.4 + 0.2 * x, 1.7 + 0.4 * x, t)
                rise = 11 * x * bump(0.6, 1.1, 1.3 + 0.3 * x, 1.75 + 0.35 * x, t) - 5 * x * x * ring(1.9 + 0.3 * x, 2.4, 6, t)
                line2.append((yaw, rise - 1.4 * ease(1.2, 2.0, t), 92 * over + 6 * ring(1.4 + 0.35 * x, 1.6, 5, t)))
            st.lay(p, line2)
            for i in range(1, n + 1):
                q = math.exp(-2.4 * t) * math.sin(math.tau * 3.4 * t - 5 * i / n) * min(1, 8 * t)
                p.rot("body_%d" % i, 0, 6 * 14 / n * q)
            o = ease(0.55, 1.4, t)
            for j in range(st.necks):
                p.rot("neck_%d" % (j + 1), -30 * back / st.necks, 0, 92 * o if j == 0 else 0)
                p.rot("neck_%d" % (j + 1), 0, -14 * ease(0.9, 1.9, t) / st.necks)
            p.rot("head", -18 * back + 8 * ease(1.0, 1.9, t) - 6 * ring(1.95, 2.2, 6, t), -6 * ease(1.1, 1.9, t))
            p.pos("root", 0, (flank - st.high) * ease(0.5, 1.45, t), 0)
            p.rot("jaw", 32 * back + 12 * ease(1.2, 1.9, t))
            p.pos("tongue", 0, 0, -3.4 * ease(1.4, 2.0, t)).rot("tongue", 10 * ease(1.4, 2.0, t), 12 * ease(1.4, 2.0, t))
            st.lids(p, 0.8 * bump(0.02, 0.1, 0.2, 0.5, t) + ease(1.8, 2.7, t))
            st.frills(p, 34 * back - 22 * ease(1.1, 2.0, t))
            st.crests(p, 24 * back - 10 * ease(1.2, 2.2, t))
            st.scales(p, 24 * back - 7 * ease(1.2, 2.2, t))
            st.fins(p, -20 * back + 24 * ease(1.1, 2.1, t))
            st.whiskers(p, t, 8 * (1 - ease(1.0, 2.0, t)), back=20 * ease(1, 2, t), lift=-16 * ease(1.2, 2.2, t))
            kick = bump(0.1, 0.3, 0.6, 1.2, t)
            st.tuck(p, 0.75 - 0.75 * kick - 0.45 * ease(1.2, 2.2, t), 26 * kick, t * 2.6)
        st.clip("death", 2.9 * S, death, hold=True)
