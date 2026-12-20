"""The Tear Frog (T11 remodel): a frog gone strange in the End. Bulbous and swollen rather than lean: a round body of
dark glass with the void inside, a wide flat head with domed eyes, a great throat sac under the jaw and three soft sacs
on its back that glow faintly, fat hind legs on broad feet. One model; three skins by where it hatched (violet, teal,
grey). The eyes and the sacs' glow are on the glowmask.

Clips: idle (breathing, sacs pulsing), look and sac_puff (idle moments), walk (a squat hop), leap, swim, croak (the
throat sac and back sacs inflate), tongue, eat (a gulp after the tongue), hurt, death.
Run from the repo root: python3 scripts/models/tear_frog.py
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix

PALETTES = {  # skin (dark glass), sheen (glass shell), belly, stars, sac (soft membrane)
    'violet': (hexc('2a1640'), (150, 95, 210, 70), hexc('3d2358'), hexc('c9a6ff'), hexc('b88ae8')),
    'teal': (hexc('0f2b30'), (80, 190, 190, 70), hexc('1c3f44'), hexc('9ff5ea'), hexc('6fd6cc')),
    'pale': (hexc('26252c'), (190, 185, 200, 70), hexc('3a3842'), hexc('e6e2f0'), hexc('c4bfd6')),
}


def build(pal):
    skin_c, sheen_c, belly_c, star_c, sac_c = pal
    m = Model('tear_frog', bounds=(1.2, 1, 0.4))

    def void_fn(face, x, y, w, h, rng):
        # the void seen through dark glass: a deep base, faint nebula, and a few stars
        if rng.random() < 0.05:
            return star_c
        n = math.sin(x * 0.9 + y * 0.5) * 6 + rng.uniform(-5, 5)
        c = belly_c if face == 'down' else skin_c
        if face == 'up':
            n += 6
        return (c[0] + n, c[1] + n, c[2] + n * 1.4, 255)

    def sac_fn(face, x, y, w, h, rng):
        # a stretched membrane: pale veins over the void, brighter toward the middle
        cx, cy = (w - 1) / 2, (h - 1) / 2
        r = math.hypot((x - cx) / max(1, w / 2), (y - cy) / max(1, h / 2))
        if rng.random() < 0.04:
            return star_c
        if (x * 3 + y * 5) % 7 == 0:
            return mix(sac_c, star_c, 0.35)
        return mix(sac_c, skin_c, min(1.0, r * 0.8))

    skin = Material(skin_c, fn=void_fn)
    sheen = Material(sheen_c, var=10, edge=0, fn=lambda f, x, y, w, h, r: (*sheen_c[:3], 140) if (x + y) % 5 == 0 and f in ('up', 'north', 'west') else None)
    sac = Material(sac_c, var=6, edge=0.15, fn=sac_fn, glow=(*sac_c[:3], 170))
    throat = Material(mix(belly_c, sac_c, 0.55), var=6, edge=0.1, fn=sac_fn)
    eye_dome = Material(mix(skin_c, sheen_c, 0.25), var=4, edge=0.2)
    eye = Material(hexc('d27cff'), var=6, edge=0, glow=(210, 124, 255, 255))
    mouth = Material(hexc('120818'), var=4, edge=0)
    tongue = Material(hexc('8a3a9c'), var=10, edge=0)

    root = m.bone('root')
    body = m.bone('body', root, pivot=(0, 4.5, 1))
    # The swollen body: three overlapping boxes round it off like a ball of glass.
    body.box((0, 5.0, 1.0), (7, 4.6, 8), skin)
    body.box((0, 5.0, 1.0), (8, 3.4, 6.4), skin)
    body.box((0, 5.3, 1.0), (5.6, 5.6, 6.6), skin)
    body.box((0, 5.0, 1.0), (7, 4.6, 8), sheen, inflate=0.25)
    belly = m.bone('belly', body, pivot=(0, 2.8, 1))
    belly.box((0, 2.75, 1.2), (6, 1.3, 6), skin)  # a sagging belly
    # Three sacs on the back: two big ones over the hips, a small one between the shoulders.
    for nm, sx, sz, size in (('sac_left', 1, 2.6, (4.0, 3.0, 4.2)), ('sac_right', -1, 2.6, (4.0, 3.0, 4.2)), ('sac_mid', 0, -1.6, (2.8, 2.2, 2.8))):
        b = m.bone(nm, body, pivot=(1.9 * sx, 7.6, sz))
        b.box((1.9 * sx, 8.2, sz), size, sac)

    head = m.bone('head', body, pivot=(0, 5.6, -3.0))
    head.box((0, 6.0, -5.4), (6, 2.6, 4.8), skin)
    head.box((0, 6.0, -5.4), (6, 2.6, 4.8), sheen, inflate=0.2)
    for nm, sx in (('eye_left', 1), ('eye_right', -1)):
        e = m.bone(nm, head, pivot=(2.2 * sx, 7.4, -4.6))
        e.box((2.2 * sx, 7.9, -4.6), (2.2, 1.8, 2.2), eye_dome)
        e.box((2.2 * sx, 8.1, -5.75), (1.2, 0.9, 0.2), eye)
        e.box((3.35 * sx, 8.1, -4.6), (0.2, 0.9, 1.2), eye)
    jaw = m.bone('jaw', head, pivot=(0, 4.9, -3.2))
    jaw.box((0, 4.4, -5.4), (5.8, 1.0, 4.6), skin)
    jaw.box((0, 4.95, -5.4), (5.0, 0.2, 4.0), mouth)
    tg = m.bone('tongue', jaw, pivot=(0, 4.9, -7.6))
    tg.box((0, 4.9, -8.0), (0.9, 0.45, 1), tongue)
    th = m.bone('throat', jaw, pivot=(0, 3.9, -4.6))
    th.box((0, 3.4, -4.6), (4.2, 1.6, 3.6), throat)

    for nm, sx in (('right', -1), ('left', 1)):
        fl = m.bone(f'arm_{nm}', body, pivot=(2.8 * sx, 3.6, -2.4))
        fl.box((3.0 * sx, 2.2, -2.6), (1.4, 2.8, 1.4), skin)
        fl.box((3.3 * sx, 0.3, -3.2), (2.6, 0.6, 2.4), skin)
        th_ = m.bone(f'thigh_{nm}', body, pivot=(3.2 * sx, 4.2, 3.4))
        th_.box((3.9 * sx, 3.6, 3.2), (2.4, 2.8, 4.4), skin)
        sh = m.bone(f'shin_{nm}', th_, pivot=(4.1 * sx, 2.6, 5.0))
        sh.box((4.3 * sx, 1.6, 2.8), (1.4, 1.4, 4.6), skin)
        ft = m.bone(f'foot_{nm}', sh, pivot=(4.3 * sx, 0.9, 0.6))
        ft.box((4.5 * sx, 0.3, -0.2), (3.0, 0.6, 2.8), skin)

    # ---------- animations ----------
    a = m.anim('idle', 4)  # breathing: the body swells and settles, the sacs pulse slowly, out of step
    a.wave('body', 'scale', (0.03, 0.05, 0.02), cycles=2, base=(1, 1, 1))
    a.wave('belly', 'scale', (0.04, 0.1, 0.04), cycles=2, phase=0.1, base=(1, 1, 1))
    a.wave('throat', 'scale', (0.12, 0.3, 0.12), cycles=4, base=(1.05, 1.15, 1.05))
    a.wave('sac_left', 'scale', (0.08, 0.12, 0.08), cycles=2, base=(1, 1, 1))
    a.wave('sac_right', 'scale', (0.08, 0.12, 0.08), cycles=2, phase=0.25, base=(1, 1, 1))
    a.wave('sac_mid', 'scale', (0.1, 0.15, 0.1), cycles=1, phase=0.5, base=(1, 1, 1))
    a.scale('eye_left', (0, (1, 1, 1)), (2.9, (1, 1, 1)), (3.0, (1, 0.2, 1)), (3.12, (1, 1, 1)), (4, (1, 1, 1)), lerp='linear')
    a.scale('eye_right', (0, (1, 1, 1)), (2.9, (1, 1, 1)), (3.0, (1, 0.2, 1)), (3.12, (1, 1, 1)), (4, (1, 1, 1)), lerp='linear')

    a = m.anim('look', 2.4, loop=False)  # an idle moment: it turns its head one way, then the other, eyes rolling
    a.rot('head', (0, (0, 0, 0)), (0.3, (-6, 22, 0)), (1.0, (-6, 22, 0)), (1.35, (-4, -20, 0)), (2.0, (-4, -20, 0)), (2.4, (0, 0, 0)))
    a.rot('eye_left', (0, (0, 0, 0)), (0.3, (0, 15, 0)), (1.0, (0, 15, 0)), (1.35, (0, -10, 0)), (2.4, (0, 0, 0)))
    a.rot('eye_right', (0, (0, 0, 0)), (0.3, (0, 10, 0)), (1.0, (0, 10, 0)), (1.35, (0, -15, 0)), (2.4, (0, 0, 0)))

    a = m.anim('sac_puff', 1.6, loop=False)  # an idle moment: the back sacs fill and empty one after another
    a.scale('sac_left', (0, (1, 1, 1)), (0.35, (1.5, 1.8, 1.5)), (0.8, (1, 1, 1)), (1.6, (1, 1, 1)))
    a.scale('sac_right', (0, (1, 1, 1)), (0.25, (1, 1, 1)), (0.6, (1.5, 1.8, 1.5)), (1.05, (1, 1, 1)), (1.6, (1, 1, 1)))
    a.scale('sac_mid', (0, (1, 1, 1)), (0.5, (1, 1, 1)), (0.85, (1.7, 2.0, 1.7)), (1.3, (1, 1, 1)), (1.6, (1, 1, 1)))
    a.scale('body', (0, (1, 1, 1)), (0.6, (0.96, 0.94, 0.96)), (1.6, (1, 1, 1)))

    a = m.anim('walk', 0.9)  # a squat hop: crouch, push off with the fat hind legs, land with a wobble of the sacs
    a.pos('root', (0, (0, 0, 0)), (0.2, (0, -0.4, 0)), (0.4, (0, 2.2, 0)), (0.65, (0, 0.4, 0)), (0.75, (0, -0.3, 0)), (0.9, (0, 0, 0)))
    a.rot('body', (0, (0, 0, 0)), (0.2, (6, 0, 0)), (0.4, (-14, 0, 0)), (0.65, (4, 0, 0)), (0.9, (0, 0, 0)))
    a.scale('body', (0, (1, 1, 1)), (0.2, (1.06, 0.9, 1.04)), (0.4, (0.95, 1.08, 1.0)), (0.72, (1.08, 0.9, 1.06)), (0.9, (1, 1, 1)))
    for nm in ('right', 'left'):
        a.rot(f'thigh_{nm}', (0, (0, 0, 0)), (0.2, (-10, 0, 0)), (0.4, (40, 0, 0)), (0.65, (10, 0, 0)), (0.9, (0, 0, 0)))
        a.rot(f'shin_{nm}', (0, (0, 0, 0)), (0.2, (8, 0, 0)), (0.4, (-50, 0, 0)), (0.65, (-10, 0, 0)), (0.9, (0, 0, 0)))
        a.rot(f'foot_{nm}', (0, (0, 0, 0)), (0.4, (40, 0, 0)), (0.65, (0, 0, 0)))
        a.rot(f'arm_{nm}', (0, (0, 0, 0)), (0.4, (-35, 0, 0)), (0.65, (20, 0, 0)), (0.9, (0, 0, 0)))
    for nm, ph in (('sac_left', 0), ('sac_right', 0.05), ('sac_mid', 0.1)):
        a.scale(nm, (0, (1, 1, 1)), (0.4 + ph, (0.9, 1.15, 0.9)), (0.72 + ph, (1.15, 0.85, 1.15)), (0.9, (1, 1, 1)))

    a = m.anim('leap', 0.8, loop='hold')
    a.rot('body', (0, (0, 0, 0)), (0.15, (-25, 0, 0)), (0.5, (-10, 0, 0)), (0.8, (8, 0, 0)))
    a.scale('body', (0, (1, 1, 1)), (0.15, (0.92, 1.1, 1.05)), (0.8, (1, 1, 1)))
    for nm in ('right', 'left'):
        a.rot(f'thigh_{nm}', (0, (0, 0, 0)), (0.15, (60, 0, 0)), (0.6, (50, 0, 0)), (0.8, (10, 0, 0)))
        a.rot(f'shin_{nm}', (0, (0, 0, 0)), (0.15, (-95, 0, 0)), (0.6, (-80, 0, 0)), (0.8, (-20, 0, 0)))
        a.rot(f'foot_{nm}', (0, (0, 0, 0)), (0.15, (80, 0, 0)), (0.8, (10, 0, 0)))
        a.rot(f'arm_{nm}', (0, (0, 0, 0)), (0.15, (60, 0, 0)), (0.6, (-40, 0, 0)), (0.8, (-20, 0, 0)))
    for nm in ('sac_left', 'sac_right', 'sac_mid'):
        a.scale(nm, (0, (1, 1, 1)), (0.15, (0.85, 1.25, 0.85)), (0.8, (1, 1, 1)))

    a = m.anim('swim', 1.2)  # floating high on its sacs, kicking
    a.rot('body', (0, (8, 0, 0)), (1.2, (8, 0, 0)))
    for nm, ph in (('right', 0), ('left', 0)):
        a.wave(f'thigh_{nm}', 'rotation', (30, 0, 0), base=(30, 0, 0), phase=ph)
        a.wave(f'shin_{nm}', 'rotation', (-60, 0, 0), base=(-60, 0, 0), phase=ph + 0.1)
        a.wave(f'foot_{nm}', 'rotation', (30, 0, 0), base=(30, 0, 0), phase=ph + 0.2)
        a.wave(f'arm_{nm}', 'rotation', (20, 0, 0), base=(-50, 0, 0), phase=ph + 0.5)
    a.wave('body', 'position', (0, 0.4, 0), cycles=2)
    for nm in ('sac_left', 'sac_right', 'sac_mid'):
        a.wave(nm, 'scale', (0.05, 0.08, 0.05), base=(1.2, 1.3, 1.2), cycles=2)

    a = m.anim('croak', 1.6, loop=False)  # the throat sac balloons twice; the back sacs answer
    a.scale('throat', (0, (1, 1, 1)), (0.3, (1.9, 2.6, 1.8)), (0.6, (1.3, 1.5, 1.2)), (0.9, (2.1, 2.9, 2.0)), (1.3, (1, 1, 1)), (1.6, (1, 1, 1)))
    a.rot('head', (0, (0, 0, 0)), (0.3, (-12, 0, 0)), (1.3, (-10, 0, 0)), (1.6, (0, 0, 0)))
    a.scale('body', (0, (1, 1, 1)), (0.3, (0.95, 0.92, 0.97)), (0.9, (0.94, 0.9, 0.96)), (1.3, (1, 1, 1)))
    for nm, d in (('sac_left', 0.1), ('sac_right', 0.15), ('sac_mid', 0.2)):
        a.scale(nm, (0, (1, 1, 1)), (0.3 + d, (1.35, 1.6, 1.35)), (0.6 + d, (1.05, 1.1, 1.05)), (0.9 + d, (1.4, 1.7, 1.4)), (1.6, (1, 1, 1)))

    a = m.anim('tongue', 0.5, loop=False)
    a.rot('jaw', (0, (0, 0, 0)), (0.08, (30, 0, 0)), (0.35, (30, 0, 0)), (0.5, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (0.08, (-15, 0, 0)), (0.4, (-10, 0, 0)), (0.5, (0, 0, 0)))
    a.scale('tongue', (0, (1, 1, 1)), (0.12, (1, 1, 14)), (0.28, (1, 1, 10)), (0.42, (1, 1, 1)), lerp='linear')

    a = m.anim('eat', 0.9, loop=False)  # the gulp: eyes pressed down, the lump goes down the throat into the belly
    a.scale('eye_left', (0, (1, 1, 1)), (0.15, (1, 0.4, 1)), (0.45, (1, 0.4, 1)), (0.6, (1, 1, 1)))
    a.scale('eye_right', (0, (1, 1, 1)), (0.15, (1, 0.4, 1)), (0.45, (1, 0.4, 1)), (0.6, (1, 1, 1)))
    a.pos('eye_left', (0, (0, 0, 0)), (0.15, (0, -0.8, 0)), (0.45, (0, -0.8, 0)), (0.6, (0, 0, 0)))
    a.pos('eye_right', (0, (0, 0, 0)), (0.15, (0, -0.8, 0)), (0.45, (0, -0.8, 0)), (0.6, (0, 0, 0)))
    a.scale('throat', (0, (1, 1, 1)), (0.2, (1.5, 1.8, 1.4)), (0.45, (1, 1, 1)))
    a.scale('belly', (0, (1, 1, 1)), (0.4, (1, 1, 1)), (0.6, (1.2, 1.5, 1.2)), (0.9, (1, 1, 1)))
    a.rot('head', (0, (0, 0, 0)), (0.2, (8, 0, 0)), (0.5, (-4, 0, 0)), (0.9, (0, 0, 0)))

    a = m.anim('hurt', 0.4, loop=False)
    a.rot('body', (0, (0, 0, 0)), (0.08, (-10, 0, 12)), (0.4, (0, 0, 0)))
    a.scale('body', (0, (1, 1, 1)), (0.08, (1.1, 0.85, 1.05)), (0.4, (1, 1, 1)))
    for nm in ('sac_left', 'sac_right', 'sac_mid'):
        a.scale(nm, (0, (1, 1, 1)), (0.08, (0.7, 0.6, 0.7)), (0.4, (1, 1, 1)))

    a = m.anim('death', 1.0, loop='hold')
    a.rot('root', (0, (0, 0, 0)), (0.5, (0, 0, 120)), (0.8, (0, 0, 180)), (1.0, (0, 0, 180)))
    a.pos('root', (0, (0, 0, 0)), (0.4, (0, 3, 0)), (0.8, (0, 9, 0)), (1.0, (0, 9, 0)))
    for nm in ('right', 'left'):
        a.rot(f'thigh_{nm}', (0, (0, 0, 0)), (0.8, (40, 0, 0)), (1.0, (45, 0, 0)))
        a.rot(f'shin_{nm}', (0, (0, 0, 0)), (0.8, (-60, 0, 0)), (1.0, (-70, 0, 0)))
        a.rot(f'arm_{nm}', (0, (0, 0, 0)), (1.0, (-30, 0, 0)))
    for nm in ('sac_left', 'sac_right', 'sac_mid', 'throat'):
        a.scale(nm, (0, (1, 1, 1)), (1.0, (0.6, 0.4, 0.6)))
    a.rot('jaw', (0, (0, 0, 0)), (1.0, (25, 0, 0)))
    return m


for name, pal in PALETTES.items():
    build(pal).write(texture_name=f'tear_frog_{name}')
