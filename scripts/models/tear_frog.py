"""The Tear Frog (T11 remodel): a frog gone strange in the End. Bulbous and swollen rather than lean: a round body of
dark glass with the void inside, a wide flat head with domed eyes, a great throat sac under the jaw and three soft sacs
on its back that glow faintly, fat hind legs on broad webbed feet. One model; three skins by where it hatched (violet, teal,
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

    # Dark glass with the void inside: one ramp from the shadow under the belly to the shine along the top edges,
    # shaded by height on the frog so stacked cubes read as one round body; faint bands of nebula, a few set stars.
    sheen = (*sheen_c[:3], 255)
    dark = tuple(v * 0.62 for v in skin_c[:3]) + (255,)
    GLASS = [dark, skin_c, belly_c, mix(belly_c, sheen, 0.38), mix(belly_c, sheen, 0.72), mix(sheen, star_c, 0.35)]

    def ramp(i):
        i = max(0.0, min(4.999, round(i * 2) / 2))
        return mix(GLASS[int(i)], GLASS[int(i) + 1], i % 1)

    def glass(cy, h, lift=0.0, seed=0, stars=True):
        def fn(face, x, y, w, hh, rng):
            if face == 'down':
                return ramp(0.3 + lift)
            top = 0.9 + 1.9 * (cy + h / 2 - 1) / 7
            if stars and w > 2 and hh > 2 and (x * 7 + y * 13 + seed * 5 + len(face) * 3) % 31 == 0 and 0 < x < w - 1:
                return star_c if (x + seed) % 2 else mix(star_c, belly_c, 0.45)
            band = 0.5 if math.sin(x * 0.8 + y * 0.6 + seed * 1.7 + len(face)) > 0.72 else 0.0
            if face == 'up':
                rim = 0.5 if w > 3 and (x in (0, w - 1) or y in (0, hh - 1)) else 0.0
                return ramp(top + 0.5 + rim + band + lift)
            i = 0.9 + 1.9 * (cy + h / 2 - (y + 0.5) * h / hh - 1) / 7 + band
            if y == 0:
                i += 1.0
            elif y == hh - 1 and hh > 2:
                i -= 0.5
            if x in (0, w - 1) and w > 3:
                i -= 0.5
            return ramp(i + lift)
        return Material(skin_c, fn=fn)

    # A stretched membrane lit from inside: pale crown, thin veins, dusky where it meets the back.
    sac_dark = mix(sac_c, skin_c, 0.55)

    def sac_col(face, x, y, w, h, lo=0.0):
        if face == 'down':
            return sac_dark
        if face == 'up':
            r = max(abs(x - (w - 1) / 2) / max(1, w / 2), abs(y - (h - 1) / 2) / max(1, h / 2))
            t = 1.0 - 0.45 * r
        else:
            t = 0.8 - 0.75 * y / max(1, h - 1) - (0.15 if x in (0, w - 1) and w > 2 else 0)
        if (x * 2 + y * 3) % 7 == 3:
            t -= 0.22  # a vein
        t = max(0.0, min(1.0, t - lo))
        return mix(sac_dark, sac_c, t / 0.7) if t < 0.7 else mix(sac_c, star_c, (t - 0.7) / 0.3 * 0.8)

    def solid(c, glow=False):
        return Material(c, fn=lambda f, x, y, w, h, r: c, glow=(*[int(v) for v in c[:3]], 255) if glow else None)

    sac = Material(sac_c, fn=lambda f, x, y, w, h, r: sac_col(f, x, y, w, h),
                   glow_fn=lambda f, x, y, w, h: tuple(int(v) for v in sac_col(f, x, y, w, h)[:3]) + (170,))
    throat = Material(sac_c, fn=lambda f, x, y, w, h, r: mix(sac_col(f, x, y, w, h, 0.25), belly_c, 0.45))
    web = Material(sac_c, fn=lambda f, x, y, w, h, r: mix(belly_c, sac_c, 0.3 if f == 'up' else 0.12))
    pad = Material(sac_c, fn=lambda f, x, y, w, h, r: mix(belly_c, sac_c, 0.62 if f == 'up' else 0.3))
    lip = solid(mix(belly_c, sac_c, 0.42))
    mouth = solid(hexc('0d0612'))
    tongue = Material(hexc('8a3a9c'), var=0, fn=lambda f, x, y, w, h, r: hexc('a552b8') if f == 'up' else hexc('8a3a9c'))
    eye = Material(hexc('d27cff'), fn=lambda f, x, y, w, h, r: hexc('e2a4ff') if y == 0 else hexc('b862ea'),
                   glow_fn=lambda f, x, y, w, h: (226, 164, 255, 255) if y == 0 else (184, 98, 234, 255))
    pupil = solid(hexc('1c0a26'))
    glint = solid(hexc('ffffff'), True)

    def gbox(b, c, size, lift=0.0, seed=0, stars=True, **kw):
        b.box(c, size, glass(c[1], size[1], lift, seed, stars), **kw)

    root = m.bone('root')
    body = m.bone('body', root, pivot=(0, 4.5, 1))
    # The swollen body: low wide cubes crossed by tall narrow ones, stepping down to a small round rump.
    gbox(body, (0, 5.0, -0.4), (7.0, 4.4, 4.6), seed=1)
    gbox(body, (0, 4.8, 0.9), (8.2, 3.2, 4.4), seed=2)
    gbox(body, (0, 5.2, 0.8), (5.8, 5.8, 5.2), seed=3)
    gbox(body, (0, 4.8, 3.4), (6.6, 3.8, 2.6), seed=4)
    gbox(body, (0, 4.6, 4.9), (4.8, 2.8, 1.4), seed=5)
    gbox(body, (0, 4.4, 5.8), (2.6, 1.6, 0.8), stars=False)
    belly = m.bone('belly', body, pivot=(0, 2.8, 1))
    gbox(belly, (0, 2.6, 1.0), (6.4, 1.3, 5.2), lift=0.2, seed=6)  # a sagging belly
    gbox(belly, (0, 2.25, 1.0), (4.6, 1.0, 6.4), lift=0.2, seed=7)
    # Three sacs on the back: two big ones over the hips, a small one between the shoulders; each a blob of three
    # crossed cubes, set apart from its neighbours and leaning outward.
    for nm, sx, sz, k in (('sac_left', 1, 2.6, 1.0), ('sac_right', -1, 2.6, 1.0), ('sac_mid', 0, -1.6, 0.74)):
        b = m.bone(nm, body, pivot=(1.9 * sx, 7.6 if sx else 7.9, sz))
        cx, cy = 2.05 * sx, 8.1
        kw = dict(rotation=(-6, 0, -14 * sx), pivot=(cx, 7.4, sz))
        b.box((cx, cy, sz), (3.5 * k, 2.2 * k, 3.5 * k), sac, **kw)
        b.box((cx, cy + 0.1 * k, sz), (2.5 * k, 3.4 * k, 2.5 * k), sac, **kw)
        b.box((cx, cy - 0.1 * k, sz), (2.6 * k, 1.7 * k, 4.4 * k), sac, **kw)

    head = m.bone('head', body, pivot=(0, 5.6, -3.0))
    gbox(head, (0, 6.05, -4.6), (6.6, 2.4, 4.6), seed=8, stars=False)  # skull
    gbox(head, (0, 5.9, -7.0), (5.2, 2.0, 1.4), seed=9, stars=False)  # a blunt snout
    gbox(head, (0, 7.2, -4.9), (3.0, 0.6, 3.4), lift=0.2, stars=False)  # the ridge between the eyes
    # The wide mouth: a dark line right round the muzzle over a pale lower lip, turned up at the corners.
    head.box((0, 4.94, -4.7), (6.7, 0.32, 4.3), mouth)
    head.box((0, 4.94, -7.0), (5.3, 0.26, 1.5), mouth)
    for sx in (1, -1):
        head.box((sx * 3.32, 5.25, -3.6), (0.12, 0.4, 0.9), mouth)
        head.box((sx * 0.8, 6.55, -7.72), (0.4, 0.35, 0.1), mouth)    # nostrils
    for nm, sx in (('eye_left', 1), ('eye_right', -1)):
        e = m.bone(nm, head, pivot=(2.2 * sx, 7.4, -4.6))
        gbox(e, (2.35 * sx, 7.75, -4.6), (2.4, 1.9, 2.4), stars=False)
        gbox(e, (2.35 * sx, 8.65, -4.6), (1.7, 0.6, 1.7), lift=0.3, stars=False)
        e.box((2.5 * sx, 7.95, -5.75), (1.5, 1.1, 0.24), eye)
        e.box((3.5 * sx, 7.95, -4.75), (0.24, 1.1, 1.7), eye)
        e.box((2.6 * sx, 7.85, -5.88), (0.9, 0.42, 0.08), pupil)       # a frog's level pupil
        e.box((3.63 * sx, 7.85, -4.75), (0.08, 0.42, 1.0), pupil)
        e.box((2.1 * sx, 8.25, -5.9), (0.32, 0.32, 0.08), glint)
        e.box((3.64 * sx, 8.25, -5.2), (0.08, 0.32, 0.32), glint)
    jaw = m.bone('jaw', head, pivot=(0, 4.9, -3.2))
    jaw.box((0, 4.6, -4.7), (6.6, 0.4, 4.4), lip)
    jaw.box((0, 4.6, -7.0), (5.2, 0.34, 1.4), lip)
    gbox(jaw, (0, 4.15, -5.15), (5.8, 0.7, 4.2), lift=0.3, stars=False)
    jaw.box((0, 4.78, -5.2), (4.9, 0.16, 4.4), mouth)               # its dark inside, seen when it gapes
    tg = m.bone('tongue', jaw, pivot=(0, 4.9, -6.5))
    tg.box((0, 4.9, -7.0), (1.1, 0.3, 1), tongue)
    th = m.bone('throat', jaw, pivot=(0, 3.9, -4.6))
    th.box((0, 3.4, -4.7), (4.4, 1.2, 3.2), throat)
    th.box((0, 3.15, -4.7), (3.2, 1.6, 3.9), throat)

    def webbed(b, x, z, sx, size, length, spread):
        """A broad foot: a sole, three toes fanned out with round pads at their tips, webbing stretched between."""
        gbox(b, (x, 0.4, z), size, lift=0.4, stars=False)
        zf = z - size[2] / 2 + 0.2
        for k in (-1, 0, 1):
            ln = length * (1.0 if k == 0 else 0.86)
            kw = dict(rotation=(0, k * -spread * 1.0, 0), pivot=(x, 0.3, zf + 0.5))
            tx = x + k * 0.35
            gbox(b, (tx, 0.32, zf - ln / 2), (0.62, 0.56, ln), lift=0.8, stars=False, **kw)
            b.box((tx, 0.3, zf - ln - 0.1), (0.92, 0.6, 0.8), pad, **kw)
        b.box((x, 0.2, zf - length * 0.42), (size[0] * 1.1, 0.24, length * 0.85), web)

    for nm, sx in (('right', -1), ('left', 1)):
        fl = m.bone(f'arm_{nm}', body, pivot=(2.8 * sx, 3.6, -2.4))
        gbox(fl, (3.0 * sx, 2.9, -2.4), (1.8, 2.0, 2.0), seed=11, stars=False)
        gbox(fl, (3.15 * sx, 1.4, -2.7), (1.3, 1.6, 1.3), stars=False)
        hd = m.bone(f'hand_{nm}', fl, pivot=(3.15 * sx, 0.9, -2.7))
        webbed(hd, 3.3 * sx, -3.0, sx, (1.8, 0.7, 1.5), 1.5, 26)
        th_ = m.bone(f'thigh_{nm}', body, pivot=(3.2 * sx, 4.2, 3.4))
        gbox(th_, (3.9 * sx, 3.5, 3.3), (2.2, 3.0, 3.2), lift=0.2, seed=12)
        gbox(th_, (3.95 * sx, 3.35, 3.2), (2.5, 2.0, 4.4), lift=0.2, seed=13)
        sh = m.bone(f'shin_{nm}', th_, pivot=(4.1 * sx, 2.6, 5.0))
        gbox(sh, (4.3 * sx, 1.8, 4.0), (1.7, 1.6, 2.2), stars=False)
        gbox(sh, (4.3 * sx, 1.4, 1.9), (1.3, 1.2, 2.8), stars=False)
        ft = m.bone(f'foot_{nm}', sh, pivot=(4.3 * sx, 0.9, 0.6))
        webbed(ft, 4.5 * sx, 0.8, sx, (2.0, 0.8, 1.7), 1.6, 26)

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
