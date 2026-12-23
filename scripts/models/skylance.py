"""The Skylance (Rowen 2026-12-22: "maybe one more high and low fish type"): the fish of the high air. A silver blade two
blocks long, navy along the back and pale below, with a long bill, a tall ribbed sail it folds to dart, a line of Abyss
cyan down each flank and a forked tail with two streamers.

Model and clips in one file. Run from the repo root:  python3 scripts/models/skylance.py
Clips: swim (short stiff strokes from the tail), glide (sail up, held straight), dart (sail folded), roll (once over about
its own length, now and then), poise (sail up, tail drawn into an S, trembling: it is about to charge), stuck (thrashing, its bill
in a wall), hurt, death.
"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix, where, ASSETS

NONE = (0, 0, 0, 0)
CYAN, PALE, NAVY, DUSK, SILVER, INK = (hexc(h) for h in ('3fe6d2', 'dff6f4', '22304f', '3c4a78', 'b9c4dc', '10152a'))
MID = 4.0


def lit(c, r, k=1.0, var=5):
    n = r.uniform(-var, var)
    return (c[0] * k + n, c[1] * k + n, c[2] * k + n, 255)


def side_line(face, x, y, w, h):
    return face in ('east', 'west') and y == h // 2 and (x // 2) % 4 != 3


def hide(back=0.0):
    """Navy over the back, bright silver flanks with a cyan line, a pale belly; {back} darkens the whole toward the tail."""
    def f(face, x, y, w, h, r):
        fx, fy, fz = where(face, x, y, w, h)
        if face == 'up':
            return lit(mix(NAVY, INK, 0.25 + back * 0.3), r)
        if face == 'down':
            return lit(PALE, r)
        if side_line(face, x, y, w, h):
            return CYAN
        c = mix(PALE, SILVER, min(1, fy * 2.2)) if fy < 0.62 else mix(SILVER, NAVY, min(1, (fy - 0.62) * 3.6))
        return lit(mix(c, DUSK, back * 0.35), r, 1.05 if (x + y) % 5 == 0 else 1.0)
    return Material(SILVER, fn=f, edge=0, glow_fn=lambda face, x, y, w, h: (*CYAN[:3], 255) if side_line(face, x, y, w, h) else None)


def fin(base, tip, axis, torn=0.4, ribs=2, glow=True):
    """A thin fin, its rays standing up ('y+'), down ('y-'), back ('z') or out ('x+', 'x-'), paling to a ragged edge."""
    def f(face, x, y, w, h, r):
        fx, fy, fz = where(face, x, y, w, h)
        t = {'x+': fx, 'x-': 1 - fx, 'y+': fy, 'y-': 1 - fy, 'z': fz}[axis]
        steps = max(w, h) if axis == 'z' else w if axis[0] == 'x' else h
        if t > 1 - 1.0 / max(2, steps) and r.random() < torn:
            return NONE
        along = x if axis[0] == 'y' else y
        return lit(mix(base, tip, t ** 1.4), r, 0.72 if along % ribs == 0 else 1.0)
    def lit_edge(face, x, y, w, h):
        # opaque or nothing: GeckoLib cuts lit pixels out of the skin, so a faint one is a hole
        fx, fy, fz = where(face, x, y, w, h)
        t = {'x+': fx, 'x-': 1 - fx, 'y+': fy, 'y-': 1 - fy, 'z': fz}[axis]
        return (*CYAN[:3], 255) if t > 0.68 else None
    return Material(base, fn=f, edge=0, glow_fn=lit_edge if glow else None)


def bill(face, x, y, w, h, r):
    return lit(mix(SILVER, INK, max(0, 1 - where(face, x, y, w, h)[2]) * 0.7), r)


EYE = Material(INK, var=0, edge=0, fn=lambda f, x, y, w, h, r: PALE if (x, y) == (0, 0) else INK if 0 < x < w - 1 or 0 < y < h - 1 else SILVER)

m = Model('skylance', density=2, bounds=(3.4, 1.4, 0.3))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, MID, 0))
body.box((0, MID, -2.0), (1.9, 3.8, 7.0), hide())
body.box((0, MID + 0.1, -2.0), (1.2, 4.6, 5.6), hide())
head = m.bone('head', body, pivot=(0, MID, -5.4))
head.box((0, MID - 0.1, -7.0), (1.6, 3.0, 3.2), hide())
head.box((0, MID - 0.2, -9.1), (1.1, 1.8, 1.4), hide())
head.box((0, MID + 0.15, -13.2), (0.45, 0.5, 7.0), Material(SILVER, fn=bill, edge=0))
jaw = m.bone('jaw', head, pivot=(0, MID - 0.8, -8.4), rotation=(4, 0, 0))
jaw.box((0, MID - 0.95, -10.4), (0.7, 0.35, 3.6), Material(PALE, var=6, edge=0))
for s, k in (('l', 1), ('r', -1)):
    head.box((k * 0.82, MID + 0.45, -7.6), (0.2, 1.4, 1.4), EYE)
gills = m.bone('gills', body, pivot=(0, MID, -5.2))
gills.box((0, MID - 0.1, -5.1), (2.15, 3.0, 0.7), Material(NAVY, var=8, edge=0))
for s, k in (('l', 1), ('r', -1)):
    p = m.bone(f'fin_{s}', body, pivot=(k * 0.9, MID - 1.0, -3.8), rotation=(0, -k * 38, -k * 16))
    p.box((k * 3.6, MID - 1.0, -3.0), (5.4, 0, 1.8), fin(DUSK, CYAN, 'x+' if k > 0 else 'x-'), faces=('up',))
sail = m.bone('sail', body, pivot=(0, MID + 1.9, -4.6))
sail.box((0, MID + 4.4, -1.6), (0, 4.6, 6.4), fin(NAVY, CYAN, 'y+', torn=0.5), faces=('west',))
sail.box((0, MID + 3.2, 2.0), (0, 2.2, 1.6), fin(NAVY, CYAN, 'y+', torn=0.5), faces=('west',))
keel = m.bone('keel', body, pivot=(0, MID - 1.9, 0.2))
keel.box((0, MID - 2.7, 0.8), (0, 1.8, 2.4), fin(SILVER, CYAN, 'y-'), faces=('west',))
b2 = m.bone('body_2', body, pivot=(0, MID, 1.4))
b2.box((0, MID, 3.5), (1.5, 3.0, 4.4), hide(0.3))
b3 = m.bone('body_3', b2, pivot=(0, MID, 5.6))
b3.box((0, MID, 7.3), (1.0, 1.8, 3.8), hide(0.7))
b3.box((0, MID + 1.4, 7.0), (0, 1.0, 1.6), fin(NAVY, CYAN, 'y+'), faces=('west',))
b3.box((0, MID - 1.4, 7.0), (0, 1.0, 1.6), fin(SILVER, CYAN, 'y-'), faces=('west',))
tail = m.bone('tail', b3, pivot=(0, MID, 9.0))
tail.box((0, MID, 9.5), (0.6, 1.2, 1.4), hide(1.0))
for s, k in (('u', 1), ('d', -1)):
    lobe = m.bone(f'lobe_{s}', tail, pivot=(0, MID, 9.8), rotation=(k * 44, 0, 0))
    lobe.box((0, MID, 12.4), (0, 1.5, 5.2), fin(DUSK, CYAN, 'z', torn=0.2), faces=('west',))
    s1 = m.bone(f'streamer_{s}', lobe, pivot=(0, MID, 14.8), rotation=(-k * 30, 0, 0))
    s1.box((0, MID, 17.0), (0, 0.6, 4.6), Material(CYAN, var=6, edge=0, glow=(*CYAN[:3], 255)), faces=('west',))
    s2 = m.bone(f'streamer_{s}_tip', s1, pivot=(0, MID, 19.2))
    s2.box((0, MID, 21.2), (0, 0.5, 4.0), Material(PALE, var=6, edge=0, glow=(*CYAN[:3], 255)), faces=('west',))


def stroke(a, amp, cycles, phase=0.0):
    """A stiff fish: hardly anything moves before the last third, and then the tail beats hard."""
    a.wave('body', 'rotation', (0, amp * 0.12, 0), cycles, phase + 0.5)
    for bone, share, lag in (('body_2', 0.35, 0.05), ('body_3', 0.8, 0.14), ('tail', 1.3, 0.24)):
        a.wave(bone, 'rotation', (0, amp * share, 0), cycles, phase - lag)
    for s in 'ud':
        a.wave(f'streamer_{s}', 'rotation', (0, amp * 0.7, 0), cycles, phase - 0.4)
        a.wave(f'streamer_{s}_tip', 'rotation', (0, amp * 0.9, 0), cycles, phase - 0.55)


def fins(a, amp, cycles, swept=0.0):
    for s, k in (('l', 1), ('r', -1)):
        a.wave(f'fin_{s}', 'rotation', (0, 0, k * amp), cycles, 0.1, base=(0, -k * swept, 0))


a = m.anim('swim', 1.2)
stroke(a, 17, 2)
fins(a, 7, 1)
a.wave('body', 'position', (0, 0.25, 0), 1)
a.wave('sail', 'rotation', (4, 0, 2), 1, 0.2)
a.wave('jaw', 'rotation', (2, 0, 0), 1)

a = m.anim('glide', 4.0)
stroke(a, 4, 2)
fins(a, 5, 1, swept=-10)
a.wave('body', 'position', (0, 0.4, 0), 1)
a.wave('body', 'rotation', (0, 0, 8), 1, 0.3)
a.wave('sail', 'rotation', (3, 0, 3), 1, 0.1)
a.wave('jaw', 'rotation', (3, 0, 0), 2)

a = m.anim('dart', 0.4)
stroke(a, 24, 1)
fins(a, 3, 1, swept=34)
a.scale('sail', (0, (1, 0.35, 1)), (0.4, (1, 0.35, 1)))

a = m.anim('roll', 1.6, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.25, (0, 0, 26)), (0.75, (0, 0, -150)), (1.15, (0, 0, -350)), (1.4, (0, 0, -366)), (1.6, (0, 0, -360)))
a.pos('root', (0, (0, 0, 0)), (0.7, (0, 1.6, 0)), (1.6, (0, 0, 0)))
a.scale('sail', (0, (1, 1, 1)), (0.35, (1, 0.45, 1)), (1.0, (1, 0.45, 1)), (1.35, (1, 1.12, 1)), (1.6, (1, 1, 1)))
for s, k in (('l', 1), ('r', -1)):
    a.rot(f'fin_{s}', (0, (0, 0, 0)), (0.35, (0, -k * 28, 0)), (1.0, (0, -k * 28, 0)), (1.35, (0, k * 14, 0)), (1.6, (0, 0, 0)))

a = m.anim('poise', 0.8)
a.wave('body', 'position', (0.12, 0.12, 0.25), 8, 0, base=(0, 0.3, 2.6))
a.wave('body', 'rotation', (0, 0, 2.5), 8)
a.wave('jaw', 'rotation', (2, 0, 0), 8, base=(9, 0, 0))
for bone, y in (('body_2', 20), ('body_3', -34), ('tail', -30)):
    a.wave(bone, 'rotation', (0, 3.5, 0), 8, 0.2, base=(0, y, 0))
a.wave('sail', 'rotation', (0, 0, 3), 8, 0.3)
a.scale('sail', (0, (1, 1.4, 1)), (0.8, (1, 1.4, 1)))
a.scale('gills', (0, (1.25, 1, 1)), (0.8, (1.25, 1, 1)))
for s, k in (('l', 1), ('r', -1)):
    a.wave(f'fin_{s}', 'rotation', (0, 0, k * 3), 8, 0.1, base=(0, k * 30, -k * 24))
for s, k in (('u', 1), ('d', -1)):
    a.wave(f'lobe_{s}', 'rotation', (0, 4, 0), 8, 0.4, base=(k * 14, 0, 0))

a = m.anim('stuck', 0.6)
a.wave('body', 'rotation', (4, 9, 7), 2, 0, base=(0, 0, 0))
a.wave('head', 'rotation', (-4, -9, 0), 2)
for bone, y, lag in (('body_2', 16, 0.05), ('body_3', 27, 0.14), ('tail', 36, 0.24)):
    a.wave(bone, 'rotation', (0, y, 0), 2, -lag)
a.wave('jaw', 'rotation', (6, 0, 0), 2, base=(10, 0, 0))
a.wave('sail', 'rotation', (0, 0, 14), 2, 0.2)
fins(a, 26, 2)
for s in 'ud':
    a.wave(f'streamer_{s}', 'rotation', (0, 30, 0), 2, -0.4)
    a.wave(f'streamer_{s}_tip', 'rotation', (0, 34, 0), 2, -0.55)

a = m.anim('hurt', 0.4, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.08, (6, 16, 18)), (0.22, (-3, -10, -8)), (0.4, (0, 0, 0)))
a.rot('tail', (0, (0, 0, 0)), (0.1, (0, -40, 0)), (0.22, (0, 26, 0)), (0.4, (0, 0, 0)))
a.scale('sail', (0, (1, 1, 1)), (0.1, (1, 1.25, 1)), (0.4, (1, 1, 1)))

a = m.anim('death', 1.5, loop='hold')
a.rot('root', (0, (0, 0, 0)), (0.4, (-14, 10, 50)), (0.9, (34, 24, 96)), (1.5, (72, 40, 120)))
a.scale('sail', (0, (1, 1, 1)), (0.3, (1, 1.2, 1)), (1.2, (1, 0.25, 1)))
for i, b in enumerate(('body_2', 'body_3', 'tail')):
    a.rot(b, (0, (0, 0, 0)), (0.4 + 0.1 * i, (0, 14, 0)), (1.5, (0, -12, 0)))
for s, k in (('l', 1), ('r', -1)):
    a.rot(f'fin_{s}', (0, (0, 0, 0)), (1.5, (0, 0, k * 46)))

path = f'{ASSETS}/animations/skylance.animation.json'
if os.path.exists(path):
    os.remove(path)
m.write()
