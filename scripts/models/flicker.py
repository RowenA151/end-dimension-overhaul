"""Two boxes of one bone whose sides lie in the same plane flicker where they overlap: the game can't tell which of the
two is in front. `settle` makes the later box a hair bigger, so that it is the one that is seen. mobgen does this for
every model it writes; by hand, for files that are already there:

    python3 scripts/models/flicker.py [--check] geo.json ..."""
import json
import sys

STEP = 0.05  # model pixels: enough for the depth buffer at 50 blocks, too little to be seen
GRID = 8     # samples along each side of an overlap


def span(c):
    i = c.get('inflate', 0)
    return [v - i for v in c['origin']], [v + s + i for v, s in zip(c['origin'], c['size'])]


def upright(c):
    return not any(c.get('rotation') or ()) and min(c['size']) > 0


def seen(a, b, boxes):
    """The area (px²) in which boxes a and b have sides facing the same way in one plane, less what other boxes hide."""
    total = 0
    for axis in range(3):
        u, v = [k for k in range(3) if k != axis]
        lo = [max(a[0][k], b[0][k]) for k in (u, v)]
        hi = [min(a[1][k], b[1][k]) for k in (u, v)]
        if lo[0] >= hi[0] or lo[1] >= hi[1]:
            continue
        for end in (0, 1):
            if abs(a[end][axis] - b[end][axis]) > 1e-3:
                continue
            free = 0
            for i in range(GRID):
                for j in range(GRID):
                    p = [0.0] * 3
                    p[axis] = a[end][axis] + (0.01 if end else -0.01)
                    p[u] = lo[0] + (i + 0.5) * (hi[0] - lo[0]) / GRID
                    p[v] = lo[1] + (j + 0.5) * (hi[1] - lo[1]) / GRID
                    free += not any(all(c[0][k] < p[k] < c[1][k] for k in range(3)) for c in boxes)
            total += (hi[0] - lo[0]) * (hi[1] - lo[1]) * free / GRID ** 2
    return total


def settle(geo, change=True):
    """The area in which boxes of one bone flicker in geo; with change, puts it right."""
    total = 0
    for g in geo['minecraft:geometry']:
        for bone in g['bones']:
            cubes = [c for c in bone.get('cubes', []) if upright(c)]
            for n, c in enumerate(cubes):
                for _ in range(8):
                    boxes = [span(o) for o in cubes]
                    area = sum(seen(boxes[n], boxes[m], boxes) for m in range(n))
                    total += area
                    if area < 0.01 or not change:
                        break
                    c['inflate'] = round(c.get('inflate', 0) + STEP, 3)
    return total


if __name__ == '__main__':
    check = '--check' in sys.argv
    for path in (a for a in sys.argv[1:] if a != '--check'):
        with open(path) as f:
            text = f.read()
        geo = json.loads(text)
        area = settle(geo, not check)
        if area < 0.01:
            continue
        print(f'{path}: {area:.0f} px² flickered' if not check else f'{path}: {area:.0f} px² flicker')
        if not check:
            wide = text.startswith('{\n')
            with open(path, 'w') as f:
                json.dump(geo, f, indent='\t' if wide else None, separators=None if wide else (',', ':'))
                if text.endswith('\n'):
                    f.write('\n')
