"""The Gloamfish (Rowen 2026-12-22: "maybe one more high and low fish type"): the fish of the deep void. A small, heavy,
near-black body with an underslung jaw of glassy needles, blind pale eyes, and a lamp of cold light on a stalk over its
nose; long see-through fins trail off it like torn veil, and spots of the same light run down its flanks. A school of them
is a drift of lamps in the dark.

Model and clips in one file. Run from the repo root:  python3 scripts/models/gloamfish.py
Clips: swim, glide (hanging, fins spread), dart (fins folded), flare (every light swells, now and then), hurt, death.
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix, where, ASSETS

NONE = (0, 0, 0, 0)
CYAN, PALE, NAVY, DUSK, INK, WHITE = (hexc(h) for h in ('3fe6d2', 'dff6f4', '22304f', '3c4a78', '141a30', 'ffffff'))
MID = 4.0


def spot(face, x, y, w, h):
    return face in ('east', 'west') and y == int(h * 0.6) and x % 3 == 1


def hide(face, x, y, w, h, r):
    if spot(face, x, y, w, h):
        return PALE
    _, fy, fz = where(face, x, y, w, h)
    n = r.uniform(-5, 5)
    c = mix(DUSK, NAVY, min(1, fy * 1.6)) if face != 'up' else INK
    c = mix(c, INK, 0.45 if (x * 3 + y * 5) % 7 < 2 else 0.12)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


HIDE = Material(NAVY, fn=hide, edge=0, glow_fn=lambda f, x, y, w, h: (*PALE[:3], 235) if spot(f, x, y, w, h) else None)
LAMP = Material(PALE, var=4, edge=0, fn=lambda f, x, y, w, h, r: WHITE if 0 < x < w - 1 and 0 < y < h - 1 else PALE, glow=(*PALE[:3], 255))
STALK = Material(NAVY, var=6, edge=0, fn=lambda f, x, y, w, h, r: mix(NAVY, CYAN, 0.5) if r.random() < 0.2 else None)


def halo(face, x, y, w, h, r):
    d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
    return (*PALE[:3], int(110 * (1 - d) ** 1.5)) if d < 1 else NONE


def teeth(up):
    def f(face, x, y, w, h, r):
        fy = where(face, x, y, w, h)[1]
        if (x + (0 if up else 1)) % 3 or not (up or 0 < x < w - 1):
            return NONE
        return PALE if (x % 6 == 0 and up) or (fy < 0.5 if up else fy > 0.5) else NONE
    return Material(PALE, fn=f, edge=0)


def veil(axis, a0=150, torn=0.45):
    """See-through, darker rays, thinning to a torn edge that catches the light."""
    def f(face, x, y, w, h, r):
        fx, fy, fz = where(face, x, y, w, h)
        t = {'x+': fx, 'x-': 1 - fx, 'y+': fy, 'y-': 1 - fy, 'z': fz}[axis]
        if t > 0.75 and r.random() < torn:
            return NONE
        ray = (x if axis[0] == 'y' else y) % 2 == 0
        c = mix(DUSK, PALE, t)
        k = 0.8 if ray else 1.0
        return (c[0] * k, c[1] * k, c[2] * k, a0 * (1 - 0.45 * t) + (45 if ray else 0))
    return Material(DUSK, fn=f, edge=0)


m = Model('gloamfish', density=2, bounds=(2.2, 1.6, 0.3))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, MID, 0))
body.box((0, MID, -0.4), (3.2, 4.0, 5.6), HIDE)
body.box((0, MID + 0.3, -0.2), (2.2, 5.0, 4.0), HIDE)
belly = m.bone('belly', body, pivot=(0, MID - 1.6, 0))
belly.box((0, MID - 1.9, 0.1), (2.6, 1.0, 3.6), HIDE)
head = m.bone('head', body, pivot=(0, MID, -2.8))
head.box((0, MID + 0.5, -3.8), (2.8, 2.6, 2.2), HIDE)
head.box((0, MID - 1.1, -4.5), (2.4, 1.0, 0), teeth(False), faces=('north',))
jaw = m.bone('jaw', body, pivot=(0, MID - 1.3, -2.4), rotation=(14, 0, 0))
jaw.box((0, MID - 1.8, -4.0), (3.0, 0.9, 3.4), HIDE)
jaw.box((0, MID - 0.8, -5.6), (2.8, 1.4, 0), teeth(True), faces=('north', 'south'))
for s, k in (('l', 1), ('r', -1)):
    jaw.box((k * 1.45, MID - 0.9, -4.4), (0, 1.0, 2.2), teeth(True), faces=('west',))
    head.box((k * 1.42, MID + 1.0, -4.0), (0.3, 1.0, 1.0), Material(PALE, var=0, edge=0, fn=lambda f, x, y, w, h, r: DUSK if (x + y) % 2 and f in ('east', 'west') else PALE, glow=(*PALE[:3], 70)))
    v = m.bone(f'veil_{s}', body, pivot=(k * 1.5, MID - 0.6, -0.8), rotation=(0, -k * 34, -k * 18))
    v.box((k * 3.3, MID - 0.6, 0.0), (3.6, 0, 3.2), veil('x+' if k > 0 else 'x-'), faces=('up',))
    v2 = m.bone(f'veil_{s}_tip', v, pivot=(k * 5.0, MID - 0.6, 0.2), rotation=(0, -k * 20, -k * 14))
    v2.box((k * 6.7, MID - 0.6, 0.6), (3.4, 0, 2.6), veil('x+' if k > 0 else 'x-', 110, 0.6), faces=('up',))
stalk = m.bone('stalk', head, pivot=(0, MID + 1.7, -3.6), rotation=(26, 0, 0))
stalk.box((0, MID + 3.0, -3.6), (0.4, 2.8, 0.4), STALK)
st2 = m.bone('stalk_tip', stalk, pivot=(0, MID + 4.3, -3.6), rotation=(66, 0, 0))
st2.box((0, MID + 5.3, -3.6), (0.35, 2.2, 0.35), STALK)
lamp = m.bone('lamp', st2, pivot=(0, MID + 6.7, -3.6))
lamp.box((0, MID + 6.9, -3.6), (1.8, 2.0, 1.8), LAMP)
crest = m.bone('crest', body, pivot=(0, MID + 2.4, 0))
crest.box((0, MID + 3.8, 0.9), (0, 3.0, 4.4), veil('y+'), faces=('west',))
keel = m.bone('keel', body, pivot=(0, MID - 2.2, 1.4))
keel.box((0, MID - 3.3, 2.0), (0, 2.6, 3.0), veil('y-'), faces=('west',))
tail = m.bone('tail', body, pivot=(0, MID, 2.2))
tail.box((0, MID, 3.4), (1.6, 2.2, 2.6), HIDE)
tip = m.bone('tail_tip', tail, pivot=(0, MID, 4.6))
tip.box((0, MID, 5.0), (0.8, 1.2, 1.0), HIDE)
tip.box((0, MID, 8.0), (0, 6.0, 5.6), veil('z', 150, 0.5), faces=('west',))
glow = m.bone('halo', lamp, pivot=(0, MID + 6.8, -3.6))  # last: a soft light round the lamp, drawn over the rest
for f, size in (('west', (0, 9, 9)), ('north', (9, 9, 0)), ('up', (9, 0, 9))):
    glow.box((0, MID + 6.8, -3.6), size, Material(PALE, fn=halo, edge=0, glow_fn=lambda f, x, y, w, h: halo(f, x, y, w, h, None)), faces=(f,))


def swimming(a, amp, cycles):
    a.wave('body', 'rotation', (0, amp * 0.25, 0), cycles, 0.5)
    a.wave('tail', 'rotation', (0, amp, 0), cycles, -0.08)
    a.wave('tail_tip', 'rotation', (0, amp * 1.4, 0), cycles, -0.24)
    a.wave('crest', 'rotation', (0, 0, amp * 0.4), cycles, -0.2)
    a.wave('keel', 'rotation', (0, 0, amp * 0.5), cycles, -0.3)


def veils(a, amp, cycles, folded=0.0):
    for s, k in (('l', 1), ('r', -1)):
        a.wave(f'veil_{s}', 'rotation', (0, 0, k * amp), cycles, 0, base=(0, -k * folded, 0))
        a.wave(f'veil_{s}_tip', 'rotation', (0, 0, k * amp * 1.3), cycles, -0.2, base=(0, -k * folded * 0.5, 0))


def lantern(a, amp, cycles):
    a.wave('stalk', 'rotation', (amp, 0, amp * 0.5), cycles, 0)
    a.wave('stalk_tip', 'rotation', (amp * 1.2, 0, 0), cycles, -0.2)
    a.wave('halo', 'scale', (0.12, 0.12, 0.12), cycles, 0.1, base=(1, 1, 1))


a = m.anim('swim', 1.8)
swimming(a, 17, 2)
veils(a, 18, 1)
lantern(a, 7, 1)
a.wave('jaw', 'rotation', (4, 0, 0), 1)
a.wave('body', 'position', (0, 0.4, 0), 1, 0.25)

a = m.anim('glide', 4.0)
swimming(a, 7, 1)
veils(a, 14, 1)
lantern(a, 9, 1)
a.wave('jaw', 'rotation', (6, 0, 0), 1, 0.3)
a.wave('body', 'position', (0, 0.7, 0), 1, 0.25)
a.wave('body', 'rotation', (4, 0, 5), 1)

a = m.anim('dart', 0.5)
swimming(a, 28, 1)
veils(a, 5, 1, folded=40)
a.wave('stalk', 'rotation', (3, 0, 0), 1, base=(-34, 0, 0))
a.scale('halo', (0, (0.5, 0.5, 0.5)), (0.5, (0.5, 0.5, 0.5)))

a = m.anim('flare', 2.0, loop=False)
a.scale('lamp', (0, (1, 1, 1)), (0.5, (0.8, 0.8, 0.8)), (0.8, (1.35, 1.35, 1.35)), (1.3, (1.15, 1.15, 1.15)), (2.0, (1, 1, 1)))
a.scale('halo', (0, (1, 1, 1)), (0.5, (0.4, 0.4, 0.4)), (0.8, (1.9, 1.9, 1.9)), (1.3, (1.5, 1.5, 1.5)), (2.0, (1, 1, 1)))
a.rot('stalk', (0, (0, 0, 0)), (0.5, (-14, 0, 0)), (0.85, (22, 0, 0)), (1.4, (8, 0, 0)), (2.0, (0, 0, 0)))
a.rot('jaw', (0, (0, 0, 0)), (0.5, (-8, 0, 0)), (0.85, (22, 0, 0)), (1.4, (8, 0, 0)), (2.0, (0, 0, 0)))
for s, k in (('l', 1), ('r', -1)):
    a.rot(f'veil_{s}', (0, (0, 0, 0)), (0.5, (0, -k * 14, -k * 10)), (0.9, (0, k * 12, k * 26)), (2.0, (0, 0, 0)))
    a.rot(f'veil_{s}_tip', (0, (0, 0, 0)), (0.6, (0, 0, -k * 12)), (1.05, (0, 0, k * 30)), (2.0, (0, 0, 0)))

a = m.anim('hurt', 0.4, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.1, (-8, 14, 22)), (0.24, (4, -8, -9)), (0.4, (0, 0, 0)))
a.rot('jaw', (0, (0, 0, 0)), (0.1, (24, 0, 0)), (0.4, (0, 0, 0)))
a.scale('halo', (0, (1, 1, 1)), (0.06, (0.1, 0.1, 0.1)), (0.2, (1.4, 1.4, 1.4)), (0.4, (1, 1, 1)))

a = m.anim('death', 1.5, loop='hold')
a.rot('root', (0, (0, 0, 0)), (0.5, (-20, 10, 60)), (1.5, (-34, 26, 172)))
a.scale('lamp', (0, (1, 1, 1)), (0.2, (1.5, 1.5, 1.5)), (0.8, (0.7, 0.7, 0.7)), (1.5, (0.5, 0.5, 0.5)))
a.scale('halo', (0, (1, 1, 1)), (0.2, (2, 2, 2)), (0.7, (0.3, 0.3, 0.3)), (0.9, (0, 0, 0)), (1.5, (0, 0, 0)))
a.rot('stalk', (0, (0, 0, 0)), (1.0, (-50, 0, 0)), (1.5, (-46, 0, 0)))
a.rot('jaw', (0, (0, 0, 0)), (0.4, (30, 0, 0)), (1.5, (22, 0, 0)))
for s, k in (('l', 1), ('r', -1)):
    a.rot(f'veil_{s}', (0, (0, 0, 0)), (1.5, (0, 0, k * 56)))
    a.rot(f'veil_{s}_tip', (0, (0, 0, 0)), (1.5, (0, 0, k * 40)))

path = f'{ASSETS}/animations/gloamfish.animation.json'
if os.path.exists(path):
    os.remove(path)
m.write()
