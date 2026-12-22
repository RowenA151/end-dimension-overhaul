"""Shared parts of the hunting Crawlers (2026-12-22): tone ramps, the shaded skin that paints them, and the bones and legs
they all have. Each creature script (seam_crawler.py, chime_crawler.py, chainbound_crawler.py) builds its own body on
them: the Seam Crawler is the Stalker (gaunt, high needle legs, spined back), the Chime Crawler the Brood (small head,
heavy round abdomen of crystal), the Chainbound Crawler the Carapace (low, broad, plated).
"""
import math
import os
import random

from mobgen import ASSETS, Material, hexc


def ramp(*tones):
    return [hexc(t) for t in tones]


STONE = ramp('2e2a26', '474238', '655f4b', '857e62', 'a39b7b', 'bfb896')   # end stone in shadow
PLUM = ramp('1c1724', '2c2437', '3f334d', '574668', '6f5a86')              # joints and undersides
CLAW = ramp('15120f', '241f1a', '38312a', '4d453a')
VEIN = ramp('4a3470', '64489a', '8262ba', '9d7fd2')                         # the thin amethyst in the stone
AMETHYST = ramp('35245a', '553d8a', '7a5bb8', 'a184dc', 'c9b2f4', 'eee2ff')
CALCITE = ramp('8d8794', 'aca6b0', 'cbc6cc', 'e2dee2', 'f4f2f2')
PLATE = ramp('6f683f', '968e5c', 'bab27c', 'd6cf9c', 'eae4b8')              # the Keeper's dressed end stone
IRON = ramp('22242c', '343742', '4a4e5c', '666b7c', '868c9e')
EYE = ramp('1c5a44', '2f8f6e', '54c79a', '8df5c8')
VIOLET_GLOW, PALE_GLOW, EYE_GLOW, CRYSTAL_GLOW = (178, 104, 255, 255), (196, 255, 244, 255), (128, 255, 196, 255), (226, 206, 255, 255)


def _blotches(key):
    """Smooth noise in -0.5..0.5 over texels, the same every run for the same key."""
    rng, grid = random.Random(key), {}

    def at(x, y):
        c = lambda i, j: grid.setdefault((i, j), rng.random())
        x, y = x / 2.6, y / 2.6
        i, j = math.floor(x), math.floor(y)
        u, v = x - i, y - j
        return (c(i, j) * (1 - u) + c(i + 1, j) * u) * (1 - v) + (c(i, j + 1) * (1 - u) + c(i + 1, j + 1) * u) * v - 0.5
    return at


_FACE = {'up': 0, 'down': 50, 'north': 100, 'south': 150, 'east': 200, 'west': 250}


class Skin(Material):
    """Paints a cube in a few tones of a ramp, the vanilla way: lit from above, a pale upper rim, a dark lower edge and
    soft blotches rather than per-pixel noise. lift: brighter or darker overall; vein: a second ramp drawn where
    vein_at(face, x, y, w, h); face_fn(face, x, y, w, h) -> a colour or None overrides a texel; glow and glow_fn as
    Material's."""

    def __init__(self, tones, key, rough=0.32, lift=0.0, vein=None, vein_at=None, glow=None, glow_fn=None, face_fn=None, rim=0.16):
        blotch = _blotches(key)

        def paint(face, x, y, w, h, rng):
            own = face_fn(face, x, y, w, h) if face_fn else None
            if own:
                return own
            top, bottom, wide = face == 'up', face == 'down', w > 2 and h > 2
            v = 0.70 if top else 0.14 if bottom else 0.62 - 0.40 * (y + 0.5) / h if h > 1 else 0.5
            if top and wide and (x in (0, w - 1) or y in (0, h - 1)):
                v += rim * 0.6
            elif not top and not bottom and h > 2 and y == 0:
                v += rim
            elif not top and wide and y == h - 1:
                v -= rim * 0.7
            v += blotch(x + _FACE[face], y + w * 3) * rough * 2 + (rng.random() - 0.5) * 0.07 + lift
            use = vein if vein and vein_at(face, x, y, w, h) else tones
            return use[min(len(use) - 1, max(0, int(v * len(use))))]
        super().__init__(tones[2], glow=glow, glow_fn=glow_fn, fn=paint, seed=key)


def seams(face, x, y, w, h):
    """Where a shell's thin veins run: broken diagonals, never on small cubes."""
    return face != 'down' and w > 3 and h > 3 and (x * 2 + y + w) % 11 == 0 and (x + y) % 4 != 1


def slit_face(tones, key, glow, slits):
    """A face whose glowing slits are the texels in `slits` of its north side. The skin itself holds
    the glow's colour there: GeckoLib takes a glow's colour from the skin, and only its shape from the glow mask."""
    on = lambda f, x, y: f == 'north' and (x, y) in slits
    return Skin(tones, key, lift=-0.1, glow_fn=lambda f, x, y, w, h: glow if on(f, x, y) else None,
                face_fn=lambda f, x, y, w, h: glow if on(f, x, y) else None)


class Frame:
    """The bones every hunting Crawler shares, so they can share clips and life: root, body, head, thorax, abdomen."""

    def __init__(self, m):
        self.m = m
        self.root = m.bone('root')
        self.body = m.bone('body', self.root, pivot=(0, 5, 0))
        self.head = m.bone('head', self.body, pivot=(0, 5, -4))
        self.thorax = m.bone('thorax', self.body, pivot=(0, 5, -1))
        self.abdomen = m.bone('abdomen', self.body, pivot=(0, 5.2, 2))

    def fangs(self, z, y, jaw, claw):
        for s in (1, -1):
            f = self.m.bone(f'fang_{"left" if s > 0 else "right"}', self.head, pivot=(1.6 * s, y + 0.8, z))
            f.box((1.6 * s, y, z - 0.6), (2, 2, 2), jaw)
            f.cube((1.6 * s - 0.5, y - 2, z - 1.1), (1, 2, 1), claw, rotation=(-14, 0, 8 * s), pivot=(1.6 * s, y - 0.4, z - 0.6))

    def legs(self, hip_x, segments, mats, extras):
        """Three pairs. segments: (length, thickness, degrees above level) hip to foot, each a bone hinged on the last;
        extras: per segment, (distance from its hinge, length, thickness, skin) cubes that give it a hip or a knee.
        A segment's own cube comes first: animcheck takes the foot from it."""
        for i, (z, yaw) in enumerate(((-3.6, -40), (-1.2, -5), (1.2, 32))):
            for s in (1, -1):
                x, y, parent, prev = hip_x * s, 5.4, self.thorax, 0
                for k, (ln, th, ang) in enumerate(segments):
                    b = self.m.bone(f'leg_{"left" if s > 0 else "right"}_{i + 1}_{k + 1}', parent, pivot=(x, y, z),
                                    rotation=(0, -yaw * s if k == 0 else 0, -(ang - prev) * s))
                    b.cube((x if s > 0 else x - ln, y - th / 2, z - th / 2), (ln, th, th), mats[k])
                    for at, l2, t2, skin in extras[k]:
                        a = x + at * s
                        b.cube((a if s > 0 else a - l2, y - t2 / 2, z - t2 / 2), (l2, t2, t2), skin)
                    parent, x, prev = b, x + ln * s, ang


def write_model(m):
    """Writes the model with no old clips left in its animation file (every script writes its whole set after)."""
    path = os.path.join(ASSETS, 'animations', m.name + '.animation.json')
    if os.path.exists(path):
        os.remove(path)
    m.write()
