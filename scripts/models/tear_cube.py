"""The Tear Cube: a translucent, dark violet cube of void tears with a slowly turning black core, dripping. The renderer
stretches it as it hops (the slime's squish) and scales it by size; the core is drawn before the shell so it shows."""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc

m = Model('tear_cube', bounds=(1, 1, 0.3))


def shell_fn(face, x, y, w, h, rng):
    if x == 0 or y == 0 or x == w - 1 or y == h - 1:
        return (110, 60, 160, 200)
    s = math.sin(x * 0.8 + y * 0.35 + (1 if face in ('north', 'south') else 2))
    a = 120 + 25 * s
    if rng.random() < 0.06:
        return (190, 140, 240, 180)  # tear glints
    return (70 + 15 * s, 30, 105 + 20 * s, a)


shell = Material((70, 30, 105, 130), fn=shell_fn)
core = Material(hexc('07030b'), var=4, edge=0.0, specks=((hexc('3a1858'), 0.12), (hexc('b07cff'), 0.03)))
core_glow = Material(hexc('5c2d8a'), var=6, edge=0, glow=(120, 60, 200, 255))
drop = Material((90, 40, 135, 170), var=8, edge=0)
mote = Material((170, 120, 230, 200), var=10, edge=0)

root = m.bone('root')
inner = m.bone('inner', root, pivot=(0, 4, 0))
c = m.bone('core', inner, pivot=(0, 4, 0))
c.box((0, 4, 0), (3.6, 3.6, 3.6), core)
c.box((0, 4, 0), (1.6, 1.6, 4.2), core_glow)
c.box((0, 4, 0), (4.2, 1.6, 1.6), core_glow)
for i, (x, y, z) in enumerate(((2.4, 5.8, -1.8), (-2.2, 2.6, 2.0), (1.5, 2.2, 2.6))):
    mb = m.bone(f'mote_{i + 1}', inner, pivot=(0, 4, 0))
    mb.box((x, y, z), (0.6, 0.6, 0.6), mote)
sh = m.bone('shell', root, pivot=(0, 0, 0))
sh.box((0, 4, 0), (8, 8, 8), shell)
for i, (x, z) in enumerate(((-2.6, -2.6), (2.8, 1.2), (-0.8, 2.9))):
    d = m.bone(f'drip_{i + 1}', root, pivot=(x, 0.2, z))
    d.box((x, -0.4, z), (0.8, 1.2, 0.8), drop)

a = m.anim('idle', 6)
a.rot('core', (0, (0, 0, 0)), (6, (40, 360, 20)), lerp='linear')
a.wave('core', 'position', (0, 0.4, 0), cycles=2)
for i in range(3):
    a.rot(f'mote_{i + 1}', (0, (0, 0, 0)), (6, (0, -360 if i % 2 else 360, 0)), lerp='linear')
for i in range(3):
    t0 = i * 1.7
    a.scale(f'drip_{i + 1}', (0, (1, 0.6, 1)), ((t0 + 1.2) % 6, (1, 1.8, 1)), ((t0 + 1.5) % 6, (1, 0.1, 1)), (6, (1, 0.6, 1)), lerp='linear') if False else None
    keys = sorted([(0.0, 0.5), (t0 % 6, 0.4), ((t0 + 1.4) % 6, 1.9), ((t0 + 1.6) % 6, 0.05), (6.0, 0.5)])
    a.scale(f'drip_{i + 1}', *[(t, (1, v, 1)) for t, v in keys], lerp='linear')
a.wave('shell', 'scale', (0.015, 0.02, 0.015), cycles=3, base=(1, 1, 1))

a = m.anim('hurt', 0.4, loop=False)
a.scale('shell', (0, (1, 1, 1)), (0.08, (1.15, 0.85, 1.15)), (0.2, (0.92, 1.08, 0.92)), (0.4, (1, 1, 1)))
a.pos('core', (0, (0, 0, 0)), (0.08, (0, -1, 0)), (0.4, (0, 0, 0)))

a = m.anim('death', 0.8, loop='hold')
a.scale('shell', (0, (1, 1, 1)), (0.25, (1.25, 0.6, 1.25)), (0.8, (1.7, 0.08, 1.7)))
a.pos('inner', (0, (0, 0, 0)), (0.8, (0, -3.4, 0)))
a.scale('inner', (0, (1, 1, 1)), (0.8, (1.2, 0.3, 1.2)))
for i in range(3):
    a.scale(f'drip_{i + 1}', (0, (1, 1, 1)), (0.8, (0.01, 0.01, 0.01)))

m.write()
