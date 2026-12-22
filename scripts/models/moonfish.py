"""The Moonfish (Rowen 2026-12-22: look D of the skyfish options, "but more of a bubble"): a living bubble. A round,
see-through skin with a bright shine on it, a small silver fish curled inside round a star-gold heart, two big
gold-rimmed eyes and a pouting mouth pressed to the skin, and little cyan fins: a pair at the sides, a crest, a keel and
a tail fan with two streamers of two links each.

Model and clips in one file. Run from the repo root:  python3 scripts/models/moonfish.py, then skyfish_moods.py (this starts the clip file afresh)
Clips: swim (bobbing along with the school), glide (hanging in the air), dart (squeezed long), puff (swells now and then),
hurt. Its death, its small moments and its other idles are in skyfish_moods.py.
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix, where, ASSETS

NONE = (0, 0, 0, 0)
CYAN, PALE, NAVY, STEEL, SILVER, INK, GOLD, LILAC, WHITE = (hexc(h) for h in
        ('3fe6d2', 'dff6f4', '22304f', '5a6a98', 'b9c4dc', '141a30', 'f2e2a0', '9a8cc4', 'ffffff'))
MID, RX, RY, RZ = 6.0, 4.5, 5.5, 5.5  # the bubble's middle height and its radii: a little narrower than it is long


def skin(px, py, pz):
    """The bubble's film at a point of its surface: thin and clear in the middle of each side, thicker toward the rim, a
    violet to cyan sheen, a white shine up front on both sides and a small one low behind."""
    nx, ny, nz = px / RX, (py - MID) / RY, pz / RZ
    side = min(1.0, math.hypot(ny, nz))
    c = mix(LILAC, CYAN, 0.5 + 0.5 * math.sin(3.2 * ny + 2.1 * nz + 0.6))
    c = mix(c, PALE, 0.45)
    a = 14 + 165 * side ** 5
    if abs(nx) > 0.25:
        if math.hypot((ny - 0.56) / 0.17, (nz + 0.12) / 0.30) < 1 or math.hypot(ny - 0.30, nz + 0.62) < 0.10:
            return (*WHITE[:3], 225)
        if math.hypot((ny + 0.58) / 0.10, (nz - 0.42) / 0.20) < 1:
            return (*WHITE[:3], 150)
    if ny > 0.72:
        c, a = mix(c, STEEL, 0.4), a * 0.8
    return (c[0], c[1], c[2], min(235, a))


def bubble(bone):
    """The film as one layer of plates with nothing inside it: every outward face of a round heap of 1-pixel blocks,
    joined into rectangles. No plate lies behind another in the same skin, so it stays clear."""
    n = 7
    inside = {(i, j, k) for i in range(-n, n) for j in range(-n, n) for k in range(-n, n)
              if ((i + 0.5) / RX) ** 2 + ((j + 0.5) / RY) ** 2 + ((k + 0.5) / RZ) ** 2 <= 1.0}
    dirs = {'west': (1, 0, 0), 'east': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0), 'south': (0, 0, 1), 'north': (0, 0, -1)}
    for face, d in dirs.items():
        ax = [i for i in range(3) if d[i]][0]
        u, v = [i for i in range(3) if i != ax]
        open_ = {c for c in inside if tuple(c[i] + d[i] for i in range(3)) not in inside}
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
                o[1] += MID

                def paint(f, x, y, fw, fh, r, o=tuple(o), s=tuple(s)):
                    t = where(f, x, y, fw, fh)
                    return skin(*(o[i] + s[i] * t[i] for i in range(3)))
                bone.cube(o, s, Material(PALE, fn=paint, edge=0), faces=(face,))


def flesh(face, x, y, w, h, r):
    _, fy, fz = where(face, x, y, w, h)
    n = r.uniform(-7, 7)
    c = NAVY if face == 'up' else PALE if face == 'down' else mix(SILVER, STEEL, min(1, max(0, fy * 1.5 - 0.35)))
    if face in ('east', 'west') and (x + y * 2) % 5 == 0:
        c = mix(c, WHITE, 0.45)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


def fin(base, tip, axis, back=False, torn=0.4):
    """Rays run along {axis}: 'x+' or 'x-' outward, 'y+' up, 'y-' down, 'z' back; paling to a torn edge."""
    def f(face, x, y, w, h, r):
        fx, fy, fz = where(face, x, y, w, h)
        t = {'x+': fx, 'x-': 1 - fx, 'y+': fy, 'y-': 1 - fy, 'z': fz}[axis]
        steps = max(w, h) if axis == 'z' else (w if axis[0] == 'x' else h)
        if t > 1 - 1.0 / max(2, steps) and r.random() < torn:
            return NONE
        ray = int((fz if axis[0] in 'xy' else fy) * 16) % 2
        c, k, n = mix(base, tip, t), 0.8 if ray else 1.0, r.uniform(-5, 5)
        return (c[0] * k + n, c[1] * k + n, c[2] * k + n, 235)
    return Material(base, fn=f, edge=0)


FLESH = Material(SILVER, fn=flesh, edge=0)
HEART = Material(GOLD, var=8, edge=0, glow=(*GOLD[:3], 255))


def eye(face, x, y, w, h, r):
    d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
    if face not in ('east', 'west'):
        return GOLD
    if d > 1.2:
        return NONE
    if (x, y) == (1, 1):
        return WHITE
    return INK if d < 0.72 else GOLD


EYE = Material(GOLD, fn=eye, edge=0, glow_fn=lambda f, x, y, w, h: (*GOLD[:3], 90) if f in ('east', 'west')
               and 0.72 <= math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2 <= 1.2 else None)

def blown_skin(f, x, y, w, h, r):
    rim = x in (0, w - 1) or y in (0, h - 1)
    if (x, y) == (1, 1):
        return WHITE
    return (*mix(CYAN, PALE, 0.6)[:3], 170) if rim else (*PALE[:3], 26)


def gone(a):
    a.scale('blown', (0, (0, 0, 0)))


m = Model('moonfish', density=2, bounds=(1.6, 1.4, 0.4))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, MID, 0))
core = m.bone('core', body, pivot=(0, MID, 0))
core.box((0, MID - 0.2, 0.2), (1.4, 2.6, 3.4), FLESH)
core.box((0, MID + 0.1, 2.5), (0.9, 1.4, 1.4), FLESH)
core.box((0, MID + 0.2, 3.9), (0, 2.8, 1.6), fin(STEEL, CYAN, 'z'), faces=('west',))
core.box((0, MID - 0.2, -2.0), (1.1, 1.8, 1.2), FLESH)
heart = m.bone('heart', core, pivot=(0, MID - 0.4, 0.2))
heart.box((0, MID - 0.4, 0.2), (2.0, 1.4, 1.4), HEART)
mouth = m.bone('mouth', body, pivot=(0, MID - 0.8, -5.2))
mouth.box((0, MID - 0.8, -5.6), (1.6, 1.4, 0.9), Material(PALE, var=6, edge=0, fn=lambda f, x, y, w, h, r:
          INK if f == 'north' and 0 < x < w - 1 and 0 < y < h - 1 else None))
for s, k in (('l', 1), ('r', -1)):
    e = m.bone(f'eye_{s}', body, pivot=(k * 3.6, MID + 0.9, -3.0), rotation=(0, k * 32, 0))
    e.box((k * 3.75, MID + 0.9, -3.0), (0.6, 2.5, 2.5), EYE)
    p = m.bone(f'fin_{s}', body, pivot=(k * 4.3, MID - 0.8, -0.4), rotation=(0, -k * 28, k * 12))
    p.box((k * 5.9, MID - 0.8, 0.1), (3.2, 0, 2.4), fin(LILAC, CYAN, 'x+' if k > 0 else 'x-'), faces=('up',))
crest = m.bone('crest', body, pivot=(0, MID + 5.0, 0))
crest.box((0, MID + 6.2, 0.6), (0, 2.4, 5.0), fin(NAVY, CYAN, 'y+'), faces=('west',))
keel = m.bone('keel', body, pivot=(0, MID - 5.0, 0.6))
keel.box((0, MID - 5.9, 1.2), (0, 1.8, 3.4), fin(LILAC, CYAN, 'y-'), faces=('west',))
tail = m.bone('tail', body, pivot=(0, MID, 5.2))
tail.box((0, MID, 6.0), (0.7, 2.0, 1.4), FLESH)
tail.box((0, MID, 8.0), (0, 5.0, 3.0), fin(STEEL, CYAN, 'z'), faces=('west',))
for s, k in (('u', 1), ('d', -1)):
    f1 = m.bone(f'streamer_{s}', tail, pivot=(0, MID + k * 1.8, 8.6), rotation=(k * 13, 0, 0))
    f1.box((0, MID + k * 1.8, 11.0), (0, 1.2, 5.0), fin(CYAN, CYAN, 'z', torn=0.0), faces=('west',))
    f2 = m.bone(f'streamer_{s}_tip', f1, pivot=(0, MID + k * 1.8, 13.4))
    f2.box((0, MID + k * 1.8, 15.4), (0, 0.6, 4.0), fin(CYAN, PALE, 'z', torn=0.2), faces=('west',))
# A little bubble it blows (the `blow` idle); every other clip that moves the body scales it to nothing.
blown = m.bone('blown', body, pivot=(0, MID - 0.8, -6.1))
blown.box((0, MID - 0.8, -7.5), (2.6, 2.6, 2.6), Material(PALE, edge=0, fn=blown_skin))
film = m.bone('film', body, pivot=(0, MID, 0))  # last: drawn over what is inside it
bubble(film)


def wobble(a, amp, cycles, phase=0.0):
    """The film quivers like a soap bubble: wider as it gets shorter, and what is inside sways a beat behind."""
    a.wave('film', 'scale', (amp, -amp, amp * 0.6), cycles, phase, base=(1, 1, 1))
    a.wave('core', 'position', (0, 0.35, 0), cycles, phase - 0.3)
    a.wave('core', 'rotation', (0, 5, 0), cycles, phase - 0.2)


def wag(a, amp, cycles, phase=0.0):
    for bone, share, lag in (('tail', 1.0, 0.0), ('streamer_u', 0.9, 0.16), ('streamer_d', 0.9, 0.19), ('streamer_u_tip', 1.2, 0.32), ('streamer_d_tip', 1.2, 0.36)):
        a.wave(bone, 'rotation', (0, amp * share, 0), cycles, phase - lag)


def paddle(a, amp, cycles, base=0.0):
    for s, k in (('l', 1), ('r', -1)):
        a.wave(f'fin_{s}', 'rotation', (0, k * amp * 0.5, k * amp), cycles, 0, base=(0, k * base, 0))


a = m.anim('swim', 1.6)
gone(a)
wobble(a, 0.06, 2)
wag(a, 20, 2)
paddle(a, 26, 2)
a.wave('body', 'position', (0, 1.0, 0), 2, 0.25)
a.wave('body', 'rotation', (4, 0, 7), 1)
a.wave('crest', 'rotation', (0, 0, 6), 1, -0.2)
a.wave('keel', 'rotation', (0, 0, 6), 1, -0.3)
a.wave('heart', 'scale', (0.1, 0.1, 0.1), 2, 0, base=(1, 1, 1))

a = m.anim('glide', 4.0)
gone(a)
wobble(a, 0.055, 2)
wag(a, 9, 1)
paddle(a, 14, 2)
a.wave('body', 'position', (0, 1.6, 0), 1, 0.25)
a.wave('body', 'rotation', (4, 0, 10), 1)
for e in ('eye_l', 'eye_r'):  # it blinks, twice close together
    a.scale(e, (0, (1, 1, 1)), (2.5, (1, 1, 1)), (2.57, (1.05, 0.1, 1)), (2.66, (1, 1, 1)), (2.78, (1, 1, 1)), (2.84, (1.05, 0.1, 1)), (2.95, (1, 1, 1)), (4.0, (1, 1, 1)), lerp='linear')
a.wave('crest', 'rotation', (0, 0, 5), 1, -0.2)
a.wave('keel', 'rotation', (0, 0, 5), 1, -0.3)
a.wave('heart', 'scale', (0.12, 0.12, 0.12), 3, 0, base=(1, 1, 1))

a = m.anim('dart', 0.6)
gone(a)
a.wave('film', 'scale', (0.02, 0.02, 0.04), 1, 0, base=(0.9, 0.88, 1.14))
wag(a, 30, 1)
paddle(a, 10, 1, base=-42)
a.wave('core', 'position', (0, 0, 0.2), 1, 0, base=(0, 0, 0.5))

a = m.anim('puff', 1.8, loop=False)
gone(a)
a.scale('film', (0, (1, 1, 1)), (0.5, (1.24, 1.2, 1.18)), (0.9, (1.2, 1.24, 1.16)), (1.3, (0.94, 0.95, 0.97)), (1.55, (1.03, 1.02, 1.02)), (1.8, (1, 1, 1)))
a.scale('heart', (0, (1, 1, 1)), (0.5, (1.5, 1.5, 1.5)), (1.3, (0.9, 0.9, 0.9)), (1.8, (1, 1, 1)))
a.pos('mouth', (0, (0, 0, 0)), (0.5, (0, 0, -0.9)), (0.9, (0, 0, -0.8)), (1.3, (0, 0, 0.2)), (1.8, (0, 0, 0)))
for s, k in (('l', 1), ('r', -1)):
    a.pos(f'eye_{s}', (0, (0, 0, 0)), (0.5, (k * 0.8, 0.2, -0.5)), (0.9, (k * 0.7, 0.2, -0.5)), (1.3, (-k * 0.2, 0, 0.1)), (1.8, (0, 0, 0)))
    a.pos(f'fin_{s}', (0, (0, 0, 0)), (0.5, (k * 1.0, 0, 0)), (0.9, (k * 0.9, 0, 0)), (1.3, (-k * 0.2, 0, 0)), (1.8, (0, 0, 0)))
a.pos('crest', (0, (0, 0, 0)), (0.5, (0, 1.0, 0)), (0.9, (0, 1.1, 0)), (1.3, (0, -0.2, 0)), (1.8, (0, 0, 0)))
a.pos('keel', (0, (0, 0, 0)), (0.5, (0, -1.0, 0)), (0.9, (0, -1.1, 0)), (1.3, (0, 0.2, 0)), (1.8, (0, 0, 0)))
a.pos('tail', (0, (0, 0, 0)), (0.5, (0, 0, 0.9)), (0.9, (0, 0, 0.8)), (1.3, (0, 0, -0.1)), (1.8, (0, 0, 0)))

a = m.anim('hurt', 0.4, loop=False)
a.scale('film', (0, (1, 1, 1)), (0.08, (1.2, 0.8, 1.1)), (0.2, (0.88, 1.14, 0.94)), (0.4, (1, 1, 1)))
a.rot('root', (0, (0, 0, 0)), (0.1, (0, 0, 20)), (0.25, (0, 0, -9)), (0.4, (0, 0, 0)))

path = f'{ASSETS}/animations/moonfish.animation.json'
if os.path.exists(path):
    os.remove(path)
m.write()
