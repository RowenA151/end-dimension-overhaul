#!/usr/bin/env python3
"""Stick-figure preview of a geo's bones under a clip, for checking poses without starting the game.

Draws each bone as a line from its pivot to its children's pivots (or a short stub, for leaves), front and side views,
at a few times of a clip. Forward kinematics in geo space with animlib's JSON conventions (a bone's rotation applies
X, then Y, then Z, about its pivot; +X swings a hanging limb back, +Y turns toward the model's right (-x), +Z swings
a hanging limb's end toward -x). Usage:
  python3 scripts/models/posepreview.py <model> <clip> [t1 t2 ...] [--out file.png] [--zoom 0.5]
"""
import json, math, os, sys
from PIL import Image, ImageDraw

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'endoverhaul')


def mat_mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def mv(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def rx(a):
    c, s = math.cos(a), math.sin(a)
    return [[1, 0, 0], [0, c, -s], [0, s, c]]


def ry(a):
    c, s = math.cos(a), math.sin(a)
    return [[c, 0, s], [0, 1, 0], [-s, 0, c]]


def rz(a):
    c, s = math.cos(a), math.sin(a)
    return [[c, -s, 0], [s, c, 0], [0, 0, 1]]


def rotm(r):
    x, y, z = (math.radians(v) for v in r)
    return mat_mul(rz(-z), mat_mul(ry(y), rx(-x)))


def sample(track, t):
    if not track:
        return None
    keys = sorted((float(k), v['post']['vector'] if isinstance(v, dict) and 'post' in v else v) for k, v in track.items())
    if t <= keys[0][0]:
        return keys[0][1]
    for (t0, a), (t1, b) in zip(keys, keys[1:]):
        if t0 <= t <= t1:
            u = 0 if t1 == t0 else (t - t0) / (t1 - t0)
            return [x + (y - x) * u for x, y in zip(a, b)]
    return keys[-1][1]


def world(geo, clip, t):
    bones = {b['name']: b for b in geo['bones']}
    out = {}

    def solve(name):
        if name in out:
            return out[name]
        b = bones[name]
        piv = b.get('pivot', [0, 0, 0])
        ch = clip.get('bones', {}).get(name, {}) if clip else {}
        r = sample(ch.get('rotation'), t) or [0, 0, 0]
        p = sample(ch.get('position'), t) or [0, 0, 0]
        s = sample(ch.get('scale'), t) or [1, 1, 1]
        base = list(b.get('rotation', [0, 0, 0]))
        R = rotm([r[0] + base[0], r[1] + base[1], r[2] + base[2]])
        S = [[s[0], 0, 0], [0, s[1], 0], [0, 0, s[2]]]
        L = mat_mul(R, S)
        if b.get('parent'):
            PM, PO = solve(b['parent'])
        else:
            PM, PO = [[1, 0, 0], [0, 1, 0], [0, 0, 1]], [0, 0, 0]
        # world(v) = PM * (L * (v - piv) + piv + p) + PO   (positions in parent space)
        M = mat_mul(PM, L)
        off = mv(PM, [piv[i] + p[i] for i in range(3)])
        O = [off[i] + PO[i] - mv(M, piv)[i] for i in range(3)]
        out[name] = (M, O)
        return out[name]

    for n in bones:
        solve(n)
    pts = {}
    for n, b in bones.items():
        M, O = out[n]
        piv = b.get('pivot', [0, 0, 0])
        kids = [c for c in bones.values() if c.get('parent') == n] if b.get('parent') else []
        ends = [c.get('pivot', [0, 0, 0]) for c in kids]
        if not ends and b.get('cubes'):
            # leaf: to the far end of its cubes from the pivot
            far = max((cu['origin'][i] + cu['size'][i] * k for cu in b['cubes'] for i in range(3) for k in (0, 1)), key=lambda v: 0)
            lo = [min(cu['origin'][i] for cu in b['cubes']) for i in range(3)]
            hi = [max(cu['origin'][i] + cu['size'][i] for cu in b['cubes']) for i in range(3)]
            c = [(lo[i] + hi[i]) / 2 for i in range(3)]
            ext = [hi[i] - lo[i] for i in range(3)]
            k = max(range(3), key=lambda i: ext[i])
            e = list(c)
            e[k] = lo[k] if abs(lo[k] - piv[k]) > abs(hi[k] - piv[k]) else hi[k]
            ends = [e]
        w = lambda v: [mv(M, v)[i] + O[i] for i in range(3)]
        pts[n] = (w(piv), [w(e) for e in ends])
    return pts


def draw(pts, size=260, scale=4.0, skip=('role_',)):
    im = Image.new('RGB', (size * 2, size), (240, 240, 236))
    d = ImageDraw.Draw(im)
    for view in (0, 1):
        ox = size * view + size // 2
        for n, (a, ends) in pts.items():
            if any(n.startswith(s) for s in skip):
                continue
            col = (200, 40, 40) if 'right' in n else (40, 40, 200) if 'left' in n else (30, 30, 30)
            for e in ends:
                # front view: looking at the model's face (from -z): its right (-x) on screen-left; side: from its right (-x), front to screen-right
                if view == 0:
                    x0, x1 = a[0], e[0]
                else:
                    x0, x1 = -a[2], -e[2]
                d.line([(ox + x0 * scale, size - 8 - a[1] * scale), (ox + x1 * scale, size - 8 - e[1] * scale)], fill=col, width=2)
        d.line([(size * view, size - 8), (size * view + size, size - 8)], fill=(120, 120, 120))
    return im


def main():
    args = [a for a in sys.argv[1:]]
    out = '/tmp/pose.png'
    if '--out' in args:
        i = args.index('--out')
        out = args[i + 1]
        del args[i:i + 2]
    zoom = 1.0
    if '--zoom' in args:  # < 1 to fit long models (the dragon)
        i = args.index('--zoom')
        zoom = float(args[i + 1])
        del args[i:i + 2]
    model, name, times = args[0], args[1], [float(x) for x in args[2:]] or [0.0]
    geo = json.load(open(os.path.join(A, 'geo', model + '.geo.json')))['minecraft:geometry'][0]
    clip = json.load(open(os.path.join(A, 'animations', model + '.animation.json')))['animations']['animation.%s.%s' % (model, name)]
    ys = [p[0][1] for p in world(geo, None, 0).values()]
    scale = 230 / max(ys + [1]) * zoom
    tiles = [draw(world(geo, clip, t), scale=scale) for t in times]
    W = tiles[0].width
    sheet = Image.new('RGB', (W * min(2, len(tiles)), tiles[0].height * ((len(tiles) + 1) // 2)), (255, 255, 255))
    for i, im in enumerate(tiles):
        ImageDraw.Draw(im).text((4, 4), '%s %.2fs' % (name, times[i]), fill=(0, 0, 0))
        sheet.paste(im, ((i % 2) * W, (i // 2) * im.height))
    sheet.save(out)
    print(out)


if __name__ == '__main__':
    main()
