"""Shared paint and shapes of the four water kin (Rowen 2026-12-22: "a species that evolved for two different
environments"): the sisters of the Skyray, Moonfish, Puffwisp and Skylance that live in the Hanging Waters.

What water did to all four: broad thin surfaces grew short and thick, pale bellies went dark, and light that was a mark
became a lamp. What they keep of their ancestor is said at the top of each creature's own script.
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Material, hexc, mix, where, ASSETS

NONE = (0, 0, 0, 0)
CYAN, PALE, SLATE, DEEP, INK, LILAC, VIOLET, GOLD, MOSS, WHITE, BONE = (hexc(h) for h in
        ('3fe6d2', 'dff6f4', '2b3350', '1c2238', '0c1020', 'b8a6e0', '5c4a92', 'f2e2a0', '1f6f6c', 'ffffff', 'cfcbe0'))


def lit(c, r, k=1.0, var=5, a=255):
    n = r.uniform(-var, var)
    return (c[0] * k + n, c[1] * k + n, c[2] * k + n, a)


def along(face, x, y, w, h, axis):
    """How far out along {axis} a texel is: 'x+', 'x-', 'y+', 'y-', 'z' (back) or 'z-' (forward), 0 to 1."""
    fx, fy, fz = where(face, x, y, w, h)
    return {'x+': fx, 'x-': 1 - fx, 'y+': fy, 'y-': 1 - fy, 'z': fz, 'z-': 1 - fz}[axis]


def fin(base, tip, axis, torn=0.4, ribs=2, glow=0.0, a=255):
    """A thin fin with rays along {axis} and a ragged edge; its outer {glow} share is lit."""
    def f(face, x, y, w, h, r):
        t = along(face, x, y, w, h, axis)
        # texels run along z on a flat fin's v and an upright fin's u
        steps = (h if face in ('up', 'down') else w) if axis[0] == 'z' else w if axis[0] == 'x' else h
        if t > 1 - 1.0 / max(2, steps) and r.random() < torn:
            return NONE
        ray = (x if axis[0] == 'y' or axis[0] == 'z' and face in ('up', 'down') else y) % ribs == 0
        return lit(mix(base, tip, t ** 1.4), r, 0.74 if ray else 1.0, a=a)
    def g(face, x, y, w, h):
        return (*tip[:3], 255) if along(face, x, y, w, h, axis) > 1 - glow else None
    return Material(base, fn=f, edge=0, glow_fn=g if glow else None)


def heap(rx, ry, rz, keep=lambda i, j, k: True):
    """The cells of a round heap of 1-pixel blocks about the origin."""
    n = int(max(rx, ry, rz)) + 2
    return {(i, j, k) for i in range(-n, n) for j in range(-n, n) for k in range(-n, n)
            if ((i + 0.5) / rx) ** 2 + ((j + 0.5) / ry) ** 2 + ((k + 0.5) / rz) ** 2 <= 1.0 and keep(i, j, k)}


def plates(bone, cells, mid, skin, solid=None, seed=0, glow=None):
    """The outward faces of {cells} (centred on {mid}) joined into rectangles, one layer thick, painted by
    skin(x, y, z, rng) at each texel's place. Cells in {solid} hide the faces that touch them."""
    dirs = {'west': (1, 0, 0), 'east': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0), 'south': (0, 0, 1), 'north': (0, 0, -1)}
    block = cells | (solid or set())
    for face, d in dirs.items():
        ax = [i for i in range(3) if d[i]][0]
        u, v = [i for i in range(3) if i != ax]
        open_ = {c for c in cells if tuple(c[i] + d[i] for i in range(3)) not in block}
        for level in sorted({c[ax] for c in open_}):
            left = {(c[u], c[v]) for c in open_ if c[ax] == level}
            while left:
                a0, b0 = min(left)
                w = 1
                while (a0 + w, b0) in left:
                    w += 1
                h = 1
                while all((a0 + i, b0 + h) in left for i in range(w)):
                    h += 1
                left -= {(a0 + i, b0 + j) for i in range(w) for j in range(h)}
                o, s = [0.0] * 3, [0.0] * 3
                o[u], o[v], s[u], s[v] = a0, b0, w, h
                o[ax], s[ax] = level + (1 if d[ax] > 0 else 0), 0.0

                def at(f, x, y, fw, fh, o=tuple(o), s=tuple(s)):
                    t = where(f, x, y, fw, fh)
                    return [o[i] + s[i] * t[i] for i in range(3)]

                def paint(f, x, y, fw, fh, r, at=at):
                    return skin(*at(f, x, y, fw, fh), r)

                def shine(f, x, y, fw, fh, at=at):
                    return glow(*at(f, x, y, fw, fh))
                bone.cube([o[i] + mid[i] for i in range(3)], s, Material(PALE, fn=paint, edge=0, seed=seed, glow_fn=shine if glow else None), faces=(face,))


def fresh(name):
    """Clears a model's clips before it is written, so none are left from an older script."""
    path = f'{ASSETS}/animations/{name}.animation.json'
    if os.path.exists(path):
        os.remove(path)
