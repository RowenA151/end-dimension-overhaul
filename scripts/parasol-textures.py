#!/usr/bin/env python3
"""The Parasol pith trees' textures (Rowen's pick, 2026-12-22): the calm grooved Chorus Pith bark and its end, and
Chorus Fronds, plain and in bloom, for each chorus type. Deterministic. Usage: python3 scripts/parasol-textures.py"""
import os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul/textures/block')


def hx(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def save(name, f):
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), f(x, y))
    im.save(os.path.join(OUT, name + '.png'))


def bark():
    r = random.Random(4)
    cols = [2, 3, 3, 2, 1, 2, 3, 4, 3, 2, 1, 0, 2, 3, 3, 1]
    ramp = [hx(c) for c in ('6E4C74', '8E6C94', 'A98BAE', 'BFA4C4', 'D2BCD6')]
    nick = {(4, 3), (4, 4), (4, 5), (11, 8), (11, 9), (11, 10), (11, 11), (1, 12), (1, 13), (8, 14), (8, 15), (8, 0), (14, 5), (14, 6)}

    def side(x, y):
        v = cols[x]
        if (x, y) in nick:
            v = max(0, v - 1)
        if r.random() < .07:
            v = min(4, v + 1)
        return ramp[v]

    save('chorus_pith', side)
    save('chorus_pith_top', lambda x, y: ramp[1] if max(abs(x - 7.5), abs(y - 7.5)) > 7
         else ramp[[4, 3, 4, 2, 4, 3, 3, 2][int(max(abs(x - 7.5), abs(y - 7.5)))]])


def fronds():
    r = random.Random(21)
    leaf = [[0] * 16 for _ in range(16)]
    for _ in range(34):
        cx, cy, v = r.randrange(16), r.randrange(16), r.choice([1, 2, 2, 3])
        for dx, dy, k in ((0, 0, 1), (1, 0, 0), (-1, 0, 0), (0, 1, -1), (0, -1, 1), (1, 1, -1)):
            leaf[(cy + dy) % 16][(cx + dx) % 16] = max(1, min(5, v + k + 1))
    # leaf ramp (dark to light), blossom: petal, petal edge, heart
    kinds = {
        '': (('57305F', '74437E', '90599A', 'AE76B6', 'CB99D0'), ('FBF3FF', 'E4CFE8', 'C9A3CE')),
        'stable_': (('5E5A9A', '7B78BA', '9896D4', 'B5BBE8', 'D3E6F8'), ('F2FFFD', 'C6F0EC', '3FE6D2')),
        'unstable_': (('1E0D22', '321538', '521C50', '7F2770', 'BB3A98'), ('FF9BDC', 'F25CC0', '7A1E60')),
    }
    for prefix, (ramp, petals) in kinds.items():
        ramp, petals = [hx(c) for c in ramp], [hx(c) for c in petals]

        def plain(x, y):
            return ramp[leaf[y][x] - 1] if leaf[y][x] else (0, 0, 0, 0)

        def bloom(x, y):
            for bx, by in ((3, 3), (11, 5), (6, 11), (13, 13)):
                d = abs(x - bx) + abs(y - by)
                if d == 0:
                    return petals[2]
                if d == 1:
                    return petals[0]
                if d == 2 and abs(x - bx) == 1:
                    return petals[1]
            return plain(x, y)

        save(prefix + 'chorus_fronds', plain)
        save(prefix + 'chorus_fronds_bloom', bloom)


if __name__ == '__main__':
    bark()
    fronds()
