#!/usr/bin/env python3
"""Gives a skin depth: what stands off a body (hair, boots, belt) also goes on the skin's outer layer, which the film stage's 3D Skin Layers mod builds up in
little cubes. A skin whose outer layer is empty looks flat however good the mod is. The skin itself is never committed.

  python3 film/ingame/skin.py [run-film/film/traveler.png] [--out FILE]     (by itself on every `stage.py open`; what a skin has on its outer layer stays)"""
import sys
from collections import Counter
from PIL import Image

# the parts of a skin: where its box is unfolded, (width, height, depth), and how far off its outer layer lies
BODY = ((16, 16), (8, 12, 4), (0, 16))
LEGS = (((0, 16), (4, 12, 4), (0, 16)), ((16, 48), (4, 12, 4), (-16, 0)))


def near(a, b, by=60):
    return sum(abs(x - y) for x, y in zip(a[:3], b[:3])) < by


def rows(part):
    """The pixels of a box's four sides and the row each is in."""
    (x, y), (w, h, d), off = part
    for j in range(h):
        for i in range(2 * (w + d)): yield x + i, y + d + j, j, off


def deepen(skin):
    s = skin.convert('RGBA'); p = s.load(); out = s.copy(); q = out.load()
    def lift(x, y, off, light=1.0):
        to = x + off[0], y + off[1]
        if q[to][3] == 0: q[to] = tuple(min(255, int(c * light)) for c in p[x, y][:3]) + (255,)
    # hair: the colours of the top of the head, wherever they are on it
    hair = [c for c, n in Counter(p[x, y] for x in range(8, 16) for y in range(8)).most_common(6)]
    for y in range(16):
        for x in range(32):
            if (y >= 8 or 8 <= x < 16) and any(near(p[x, y], h, 45) for h in hair): lift(x, y, (32, 0), 1.06 if (x + y) % 3 else 1.0)
    # boots: from the lowest row up as long as most of the leg isn't its upper colour; belt: the dark row over the trousers
    for part in LEGS:
        side = list(rows(part)); cloth = Counter(p[x, y] for x, y, j, _ in side if j < 5).most_common(1)[0][0]
        boot = 12
        for j in range(11, 4, -1):
            if sum(near(p[x, y], cloth, 40) for x, y, k, _ in side if k == j) > 8: break
            boot = j
        for x, y, j, off in side:
            if j >= boot and not near(p[x, y], cloth, 40): lift(x, y, off)
        (x0, y0), (w, h, d), off = part
        if boot < 12:
            for x in range(x0 + d + w, x0 + d + 2 * w):
                for y in range(y0, y0 + d): lift(x, y, off)
    side = list(rows(BODY)); dark = lambda c: sum(c[:3]) < 110
    for j in range(5, 12):
        row = [(x, y, off) for x, y, k, off in side if k == j]
        if sum(dark(p[x, y]) for x, y, _ in row) > 12:
            for x, y, off in row: lift(x, y, off)
            break
    return out


if __name__ == '__main__':
    a = [x for x in sys.argv[1:] if not x.startswith('--')]; src = a[0] if a else 'run-film/film/traveler.png'
    to = sys.argv[sys.argv.index('--out') + 1] if '--out' in sys.argv else src
    deepen(Image.open(src)).save(to)
