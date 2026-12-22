"""The Skyray (Rowen 2026-12-22, look B of the skyfish options): a small manta of the open sky, dark navy above with Abyss
cyan star specks, pale below so a turning school flashes. Each wing beats in three parts, the beat running out to a cyan
tip; two rolled head fins, and a whip of a tail in four links that glows toward its end.

Model and clips in one file. Run from the repo root:  python3 scripts/models/skyray.py, then skyfish_moods.py (this starts the clip file afresh)
Clips: swim (cruising with the school), glide (wings held out), dart (short hard beats), bank (a wingover, now and then), hurt, death.
"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix, where, ASSETS

CYAN, PALE, NAVY, DUSK, SILVER, INK = (hexc(h) for h in ('3fe6d2', 'dff6f4', '22304f', '3c4a78', 'b9c4dc', '10152a'))


def lit(c, r, k=1.0, var=6):
    n = r.uniform(-var, var)
    return (c[0] * k + n, c[1] * k + n, c[2] * k + n, 255)


def speck(x, y, w):
    return (x * 7 + y * 5 + w) % 23 == 0


def hide(seed=0, side=0, span=(0.0, 1.0)):
    """Navy back with cyan specks and a dusky band, pale belly. A wing part (side 1 left, -1 right) darkens to its leading
    edge and lightens outward from span[0] to span[1] of the wing."""
    def out(fx):
        t = fx if side > 0 else 1 - fx
        return span[0] + (span[1] - span[0]) * t

    def f(face, x, y, w, h, r):
        fx, fy, fz = where(face, x, y, w, h)
        if face == 'down':
            c = mix(PALE, SILVER, 0.25 + 0.5 * fz)
            if side:
                c = mix(c, DUSK, max(0.0, out(fx) - 0.35) * 0.9)
            return lit(c, r)
        if face == 'up' and speck(x, y, w):
            return CYAN
        if side:
            c = mix(NAVY, DUSK, min(1.0, 0.15 + out(fx) * 0.8))
            if fz < 0.14:
                c = mix(c, INK, 0.5)
            elif y % 3 == 0:
                c = mix(c, SILVER, 0.10)
        else:
            c = mix(NAVY, DUSK, 0.5 if 0.3 < fz < 0.55 else 0.1)
            if face in ('east', 'west', 'north', 'south'):
                c = mix(PALE, c, 0.25 + 0.75 * fy)
        return lit(c, r)

    return Material(NAVY, fn=f, edge=0, seed=seed, glow_fn=lambda face, x, y, w, h: (*CYAN[:3], 220) if face == 'up' and speck(x, y, w) else None)


def tip(side):
    """The wing's last part: cyan running to pale at the very edge."""
    def f(face, x, y, w, h, r):
        fx, _, fz = where(face, x, y, w, h)
        t = fx if side > 0 else 1 - fx
        return lit(mix(DUSK, CYAN, min(1, t * 1.7)) if t < 0.6 else mix(CYAN, PALE, (t - 0.6) * 2.5), r, 0.85 if y % 2 else 1.0)
    return Material(CYAN, fn=f, edge=0, glow_fn=lambda face, x, y, w, h: (*CYAN[:3], int(150 * (where(face, x, y, w, h)[0] if side > 0 else 1 - where(face, x, y, w, h)[0]))))


def whip(a, b, glow):
    def f(face, x, y, w, h, r):
        return lit(mix(a, b, where(face, x, y, w, h)[2]), r)
    return Material(a, fn=f, edge=0, glow_fn=(lambda face, x, y, w, h: (*CYAN[:3], glow)) if glow else None)


def belly(face, x, y, w, h, r):
    fx, _, fz = where(face, x, y, w, h)
    if face == 'down':
        if 0.3 < fz < 0.62 and y % 2 == 0 and (0.12 < fx < 0.34 or 0.66 < fx < 0.88):
            return lit(DUSK, r)  # gill slits
        return lit(mix(PALE, SILVER, fz * 0.6), r)
    return None


BODY = hide()
UNDER = Material(PALE, fn=belly, var=6, edge=0)
EYE = Material(INK, var=0, edge=0, fn=lambda f, x, y, w, h, r: PALE if (x, y) == (0, 0) else INK)
MOUTH = Material(INK, var=4, edge=0)

m = Model('skyray', density=2, bounds=(2.4, 1.2, 0.4))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 4, 0))
body.box((0, 4.3, 0), (4, 1.4, 8), BODY)
body.box((0, 3.4, 0.1), (3.6, 0.7, 7.2), UNDER)
body.box((0, 5.15, 0.3), (2.4, 0.5, 6), hide(1))
body.box((0, 5.5, 0.6), (1.2, 0.3, 4), hide(2))
head = m.bone('head', body, pivot=(0, 4.1, -3.8))
head.box((0, 4.2, -4.7), (3.4, 1.4, 1.8), hide(3))
head.box((0, 3.45, -5.35), (2.0, 0.3, 0.6), MOUTH)
for s, k in (('l', 1), ('r', -1)):
    head.box((k * 1.75, 4.5, -4.5), (0.4, 0.8, 0.9), EYE)
    h1 = m.bone(f'horn_{s}', head, pivot=(k * 1.35, 4.0, -5.4), rotation=(8, k * 12, 0))
    h1.box((k * 1.35, 4.0, -6.3), (0.5, 1.0, 2.0), hide(4))
    h2 = m.bone(f'horn_{s}_tip', h1, pivot=(k * 1.35, 4.0, -7.2), rotation=(10, k * 14, 0))
    h2.box((k * 1.35, 3.95, -7.7), (0.4, 0.7, 1.1), Material(CYAN, var=8, edge=0, glow=(*CYAN[:3], 130)))
    w1 = m.bone(f'wing_{s}', body, pivot=(k * 1.9, 4.2, 0), rotation=(0, 0, k * 7))
    w1.box((k * 3.7, 4.2, 0.1), (3.8, 0.9, 6.8), hide(5, k, (0.0, 0.4)))
    w2 = m.bone(f'wing_{s}_mid', w1, pivot=(k * 5.5, 4.2, 0.2), rotation=(0, -k * 7, -k * 5))
    w2.box((k * 7.1, 4.2, 0.7), (3.4, 0.6, 5.0), hide(6, k, (0.4, 0.8)))
    w3 = m.bone(f'wing_{s}_tip', w2, pivot=(k * 8.7, 4.2, 1.0), rotation=(0, -k * 12, -k * 12))
    w3.box((k * 10.1, 4.2, 1.5), (3.0, 0.35, 2.8), tip(k))
    w3.box((k * 12.0, 4.2, 2.1), (1.0, 0.25, 1.4), Material(PALE, var=6, edge=0, glow=(*CYAN[:3], 140)))
    pv = m.bone(f'pelvic_{s}', body, pivot=(k * 1.2, 4.0, 3.8), rotation=(0, -k * 20, k * 6))
    pv.box((k * 1.4, 4.0, 4.8), (1.4, 0.3, 2.2), tip(k))
dorsal = m.bone('dorsal', body, pivot=(0, 5.0, 3.0))
dorsal.box((0, 5.7, 3.7), (0.25, 1.4, 1.8), whip(NAVY, CYAN, 0))
t1 = m.bone('tail_1', body, pivot=(0, 4.2, 3.8), rotation=(3, 0, 0))
t1.box((0, 4.2, 5.2), (0.9, 0.8, 3.0), whip(NAVY, DUSK, 0))
t2 = m.bone('tail_2', t1, pivot=(0, 4.2, 6.6))
t2.box((0, 4.2, 8.1), (0.6, 0.55, 3.1), whip(DUSK, CYAN, 0))
t3 = m.bone('tail_3', t2, pivot=(0, 4.2, 9.6))
t3.box((0, 4.2, 11.1), (0.4, 0.4, 3.1), whip(CYAN, CYAN, 150))
t4 = m.bone('tail_4', t3, pivot=(0, 4.2, 12.6))
t4.box((0, 4.2, 14.0), (0.3, 0.3, 2.9), whip(CYAN, PALE, 200))


def flap(a, up, cycles, base=0.0, sweep=0.0, phase=0.0):
    """One beat runs out along each wing: every part follows the one inside it, and the body answers it."""
    for s, k in (('l', 1), ('r', -1)):
        a.wave(f'wing_{s}', 'rotation', (0, 0, k * up), cycles, phase, base=(0, k * sweep, k * base))
        a.wave(f'wing_{s}_mid', 'rotation', (0, 0, k * up * 1.05), cycles, phase - 0.13, base=(0, k * sweep * 0.7, k * base * 0.5))
        a.wave(f'wing_{s}_tip', 'rotation', (0, 0, k * up * 1.2), cycles, phase - 0.27, base=(0, k * sweep * 0.7, 0))
        a.wave(f'pelvic_{s}', 'rotation', (0, 0, k * up * 0.4), cycles, phase - 0.4)
    a.wave('body', 'position', (0, -up * 0.028, 0), cycles, phase)
    a.wave('body', 'rotation', (up * 0.12, 0, 0), cycles, phase - 0.25)


def trail(a, x, y, cycles, phase=0.0):
    """The tail follows, link by link."""
    for i, share in enumerate((0.5, 0.8, 1.1, 1.3)):
        a.wave(f'tail_{i + 1}', 'rotation', (x * share, y * share, 0), cycles, phase - 0.12 * (i + 1))


def horns(a, amp, cycles):
    for s, k in (('l', 1), ('r', -1)):
        a.wave(f'horn_{s}', 'rotation', (amp, k * amp * 0.5, 0), cycles, 0.1 * k)
        a.wave(f'horn_{s}_tip', 'rotation', (amp * 1.4, 0, 0), cycles, 0.1 * k - 0.2)


a = m.anim('swim', 2.0)
flap(a, 21, 1)
trail(a, 5, 4, 1)
horns(a, 3, 1)

a = m.anim('glide', 4.0)
flap(a, 4, 1, base=6)
trail(a, 2, 6, 1)
horns(a, 3, 2)
a.wave('body', 'rotation', (0, 0, 4), 1, 0.2)

a = m.anim('dart', 0.6)
flap(a, 25, 1, sweep=-14)
trail(a, 8, 2, 1)
horns(a, 2, 1)

a = m.anim('bank', 1.8, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.3, (-6, 0, -16)), (0.8, (4, 0, 78)), (1.15, (6, 0, 66)), (1.55, (-3, 0, -7)), (1.8, (0, 0, 0)))
for s, k in (('l', 1), ('r', -1)):
    a.rot(f'wing_{s}', (0, (0, 0, 0)), (0.35, (0, 0, k * 26)), (0.9, (0, -k * 10, -k * 8)), (1.5, (0, 0, k * 14)), (1.8, (0, 0, 0)))
    a.rot(f'wing_{s}_mid', (0, (0, 0, 0)), (0.45, (0, 0, k * 18)), (1.0, (0, -k * 8, -k * 10)), (1.6, (0, 0, k * 10)), (1.8, (0, 0, 0)))

a = m.anim('hurt', 0.4, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.1, (-10, 0, 26)), (0.25, (4, 0, -10)), (0.4, (0, 0, 0)))
for s, k in (('l', 1), ('r', -1)):
    a.rot(f'wing_{s}', (0, (0, 0, 0)), (0.1, (0, 0, k * 36)), (0.4, (0, 0, 0)))

a = m.anim('death', 1.5, loop='hold')
a.rot('root', (0, (0, 0, 0)), (0.5, (20, 0, 80)), (1.0, (34, 20, 176)), (1.5, (40, 40, 184)))
for s, k in (('l', 1), ('r', -1)):
    a.rot(f'wing_{s}', (0, (0, 0, 0)), (0.5, (0, 0, k * 40)), (1.5, (0, -k * 10, k * 66)))
    a.rot(f'wing_{s}_mid', (0, (0, 0, 0)), (0.6, (0, 0, k * 34)), (1.5, (0, 0, k * 60)))
    a.rot(f'wing_{s}_tip', (0, (0, 0, 0)), (0.7, (0, 0, k * 20)), (1.5, (0, 0, k * 44)))
for i in range(4):
    a.rot(f'tail_{i + 1}', (0, (0, 0, 0)), (0.5 + 0.1 * i, (14, 8, 0)), (1.5, (-10, 12, 0)))

path = f'{ASSETS}/animations/skyray.animation.json'
if os.path.exists(path):
    os.remove(path)
m.write()
