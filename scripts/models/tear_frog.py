"""The Tear Frog: a frog's build gone wrong in the End. Narrow and long, with a narrow head, hind legs too long for it
folded under its body, skin like dark glass with the void visible inside, and two small Enderman-violet eyes.
One model; three skins by where it hatched (violet, teal, grey). The eyes are on the glowmask."""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix

PALETTES = {  # skin (dark glass), sheen (glass shell), belly, stars
    'violet': (hexc('2a1640'), (150, 95, 210, 70), hexc('3d2358'), hexc('c9a6ff')),
    'teal': (hexc('0f2b30'), (80, 190, 190, 70), hexc('1c3f44'), hexc('9ff5ea')),
    'pale': (hexc('26252c'), (190, 185, 200, 70), hexc('3a3842'), hexc('e6e2f0')),
}


def build(pal):
    skin_c, sheen_c, belly_c, star_c = pal
    m = Model('tear_frog', bounds=(1, 1, 0.4))

    def void_fn(face, x, y, w, h, rng):
        # the void seen through dark glass: a deep base, faint nebula, and a few stars
        if rng.random() < 0.05:
            return star_c
        n = math.sin(x * 0.9 + y * 0.5) * 6 + rng.uniform(-5, 5)
        c = belly_c if face == 'down' else skin_c
        if face == 'up':
            n += 6
        return (c[0] + n, c[1] + n, c[2] + n * 1.4, 255)

    skin = Material(skin_c, fn=void_fn)
    sheen = Material(sheen_c, var=10, edge=0, fn=lambda f, x, y, w, h, r: (*sheen_c[:3], 140) if (x + y) % 5 == 0 and f in ('up', 'north', 'west') else None)
    eye_white = Material(hexc('15101c'), var=3, edge=0)
    eye = Material(hexc('d27cff'), var=6, edge=0, glow=(210, 124, 255, 255))
    mouth = Material(hexc('120818'), var=4, edge=0)
    tongue = Material(hexc('8a3a9c'), var=10, edge=0)
    throat = Material(mix(belly_c, (120, 90, 150, 255), 0.4), var=6, edge=0.1)

    root = m.bone('root')
    body = m.bone('body', root, pivot=(0, 4, 1))
    body.box((0, 4.3, 0.8), (5, 3.4, 8), skin)
    body.box((0, 4.3, 0.8), (5, 3.4, 8), sheen, inflate=0.25)
    body.box((0, 6.1, 2.2), (3, 0.6, 4), skin)  # a ridge down its back

    head = m.bone('head', body, pivot=(0, 5, -3.2))
    head.box((0, 5.9, -5.6), (4, 2.2, 5), skin)
    head.box((0, 5.9, -5.6), (4, 2.2, 5), sheen, inflate=0.2)
    for sx in (-1, 1):
        head.box((1.4 * sx, 7.4, -4.6), (1.6, 1.2, 1.6), eye_white)
        head.box((1.4 * sx, 7.5, -5.45), (0.9, 0.7, 0.2), eye)
    jaw = m.bone('jaw', head, pivot=(0, 4.8, -3.4))
    jaw.box((0, 4.4, -5.6), (3.8, 0.8, 4.8), skin)
    jaw.box((0, 4.85, -5.6), (3.2, 0.2, 4.2), mouth)
    tg = m.bone('tongue', jaw, pivot=(0, 4.9, -7.6))
    tg.box((0, 4.9, -8.1), (0.8, 0.4, 1), tongue)
    th = m.bone('throat', jaw, pivot=(0, 3.9, -5))
    th.box((0, 3.9, -5), (2.4, 0.8, 2.4), throat)

    for nm, sx in (('right', -1), ('left', 1)):
        fl = m.bone(f'arm_{nm}', body, pivot=(2.2 * sx, 3.4, -2.6))
        fl.box((2.5 * sx, 1.9, -2.8), (1, 3, 1), skin)
        fl.box((2.8 * sx, 0.25, -3.4), (2.2, 0.5, 2.2), skin)
        th_ = m.bone(f'thigh_{nm}', body, pivot=(2.4 * sx, 4, 3.6))
        th_.box((3, 3.6, 2.2) if sx > 0 else (-3, 3.6, 2.2), (1.4, 1.6, 5.2), skin)
        sh = m.bone(f'shin_{nm}', th_, pivot=(3 * sx, 3, 4.6))
        sh.box((3.4 * sx, 1.7, 2.0), (1, 1, 5.6), skin)
        ft = m.bone(f'foot_{nm}', sh, pivot=(3.4 * sx, 1, -0.5))
        ft.box((3.6 * sx, 0.25, -1.4), (2.6, 0.5, 2.4), skin)

    # ---------- animations ----------
    a = m.anim('idle', 4)
    a.wave('body', 'scale', (0.02, 0.04, 0.01), cycles=2, base=(1, 1, 1))
    a.wave('throat', 'scale', (0.15, 0.4, 0.15), cycles=4, base=(1.1, 1.3, 1.1))
    a.rot('head', (0, (0, 0, 0)), (1.6, (0, 0, 0)), (1.8, (0, 14, 0)), (3.0, (0, 14, 0)), (3.3, (0, 0, 0)), (4, (0, 0, 0)))

    a = m.anim('walk', 1.0)
    a.wave('arm_right', 'rotation', (24, 0, 0))
    a.wave('arm_left', 'rotation', (24, 0, 0), phase=0.5)
    a.wave('thigh_right', 'rotation', (14, 0, 0), phase=0.5)
    a.wave('thigh_left', 'rotation', (14, 0, 0))
    a.wave('shin_right', 'rotation', (-10, 0, 0), phase=0.6)
    a.wave('shin_left', 'rotation', (-10, 0, 0), phase=0.1)
    a.wave('body', 'rotation', (0, 4, 2))
    a.wave('body', 'position', (0, 0.3, 0), cycles=2)

    a = m.anim('leap', 0.8, loop='hold')
    a.rot('body', (0, (0, 0, 0)), (0.15, (-25, 0, 0)), (0.5, (-10, 0, 0)), (0.8, (8, 0, 0)))
    for nm in ('right', 'left'):
        a.rot(f'thigh_{nm}', (0, (0, 0, 0)), (0.15, (60, 0, 0)), (0.6, (50, 0, 0)), (0.8, (10, 0, 0)))
        a.rot(f'shin_{nm}', (0, (0, 0, 0)), (0.15, (-95, 0, 0)), (0.6, (-80, 0, 0)), (0.8, (-20, 0, 0)))
        a.rot(f'foot_{nm}', (0, (0, 0, 0)), (0.15, (80, 0, 0)), (0.8, (10, 0, 0)))
        a.rot(f'arm_{nm}', (0, (0, 0, 0)), (0.15, (60, 0, 0)), (0.6, (-40, 0, 0)), (0.8, (-20, 0, 0)))

    a = m.anim('swim', 1.2)
    a.rot('body', (0, (8, 0, 0)), (1.2, (8, 0, 0)))
    for nm, ph in (('right', 0), ('left', 0)):
        a.wave(f'thigh_{nm}', 'rotation', (30, 0, 0), base=(30, 0, 0), phase=ph)
        a.wave(f'shin_{nm}', 'rotation', (-60, 0, 0), base=(-60, 0, 0), phase=ph + 0.1)
        a.wave(f'foot_{nm}', 'rotation', (30, 0, 0), base=(30, 0, 0), phase=ph + 0.2)
        a.wave(f'arm_{nm}', 'rotation', (20, 0, 0), base=(-50, 0, 0), phase=ph + 0.5)
    a.wave('body', 'position', (0, 0.4, 0), cycles=2)

    a = m.anim('croak', 1.6, loop=False)
    a.scale('throat', (0, (1, 1, 1)), (0.3, (2.2, 2.8, 2.0)), (0.6, (1.4, 1.6, 1.3)), (0.9, (2.4, 3.0, 2.2)), (1.3, (1, 1, 1)), (1.6, (1, 1, 1)))
    a.rot('head', (0, (0, 0, 0)), (0.3, (-12, 0, 0)), (1.3, (-10, 0, 0)), (1.6, (0, 0, 0)))

    a = m.anim('tongue', 0.5, loop=False)
    a.rot('jaw', (0, (0, 0, 0)), (0.08, (30, 0, 0)), (0.35, (30, 0, 0)), (0.5, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (0.08, (-15, 0, 0)), (0.4, (-10, 0, 0)), (0.5, (0, 0, 0)))
    a.scale('tongue', (0, (1, 1, 1)), (0.12, (1, 1, 14)), (0.28, (1, 1, 10)), (0.42, (1, 1, 1)), lerp='linear')

    a = m.anim('hurt', 0.4, loop=False)
    a.rot('body', (0, (0, 0, 0)), (0.08, (-10, 0, 12)), (0.4, (0, 0, 0)))
    a.scale('body', (0, (1, 1, 1)), (0.08, (1.1, 0.85, 1.05)), (0.4, (1, 1, 1)))

    a = m.anim('death', 1.0, loop='hold')
    a.rot('root', (0, (0, 0, 0)), (0.5, (0, 0, 120)), (0.8, (0, 0, 180)), (1.0, (0, 0, 180)))
    a.pos('root', (0, (0, 0, 0)), (0.4, (0, 3, 0)), (0.8, (0, 7.5, 0)), (1.0, (0, 7.5, 0)))
    for nm in ('right', 'left'):
        a.rot(f'thigh_{nm}', (0, (0, 0, 0)), (0.8, (40, 0, 0)), (1.0, (45, 0, 0)))
        a.rot(f'shin_{nm}', (0, (0, 0, 0)), (0.8, (-60, 0, 0)), (1.0, (-70, 0, 0)))
        a.rot(f'arm_{nm}', (0, (0, 0, 0)), (1.0, (-30, 0, 0)))
    a.rot('jaw', (0, (0, 0, 0)), (1.0, (25, 0, 0)))
    return m


for name, pal in PALETTES.items():
    build(pal).write(texture_name=f'tear_frog_{name}')
