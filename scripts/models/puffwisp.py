"""The Puffwisp (T20): a translucent pale-violet gas sac with a soft glowing heart and five trailing tendrils, the End's
balloon. Rounded from thin stepped layers; the tendrils hang in three-jointed chains so they can sway, stream and curl.

Clips (GeckoLib): pop (death: swells and bursts, held) here; every other clip is scripts/models/puffwisp_anims.py.
Run from the repo root: python3 scripts/models/puffwisp.py
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix

m = Model('puffwisp', bounds=(1.5, 1.6, 0.6))


def sac_mat(h0, h1, shell=True):
    """The membrane of one layer, its texels between heights h0 (bottom) and h1 (top) of the whole sac, 0 to 1: gathered
    in gores like a balloon's, the pale seams running over it from cap to frill, lit from above and dusky below, with one
    glint high on each side. The slab inside (shell=False) is plain and thinner, so the heart shows."""
    def fn(face, x, y, w, h, rng):
        if face == 'up':
            v = h1
        elif face == 'down':
            v = h0
        else:
            v = h1 - (h1 - h0) * (y + 0.5) / h
        c = mix((122, 88, 184), (206, 180, 246), v ** 0.8)
        a = 104 + 30 * abs(2 * v - 1) if shell else 66
        if face in ('up', 'down'):
            rim = min(x, y, w - 1 - x, h - 1 - y)
            return (*mix(c, (244, 232, 255), 0.3 if rim == 0 and face == 'up' else 0.0), a)
        if not shell:
            return (*c, a)
        u = (x + 0.5) / w
        if x in (0, w - 1):
            return (*mix(c, (92, 62, 150), 0.35), a + 30)  # the corners turn away
        if abs(u - 0.5) * w < 1.0 or min(abs(u - 0.2), abs(u - 0.8)) * w < 0.5:
            return (*mix(c, (240, 224, 255), 0.5), a + 34)  # seams, meeting at the cap
        if 0.27 < u < 0.43 and 0.7 < v < 0.8 or 0.27 < u < 0.35 and 0.6 < v < 0.8:
            return (255, 248, 255, 200)  # the glint
        return (*c, a)
    return Material((196, 168, 236, 120), fn=fn)


def skirt_fn(face, x, y, w, h, rng):
    # The frill's hem: darker where it leaves the body, a pale lip.
    if face in ('up', 'down'):
        return None
    return (222, 192, 250, 225) if y == h - 1 else (138, 100, 196, 205)


def tip_fn(face, x, y, w, h, rng):
    v = 0.0 if face == 'up' else 1.0 if face == 'down' else (y + 0.5) / h
    return (*mix((150, 112, 205), (240, 206, 255), v), 220)


def tip_glow(face, x, y, w, h):
    v = 0.0 if face == 'up' else 1.0 if face == 'down' else (y + 0.5) / h
    return (220, 170, 255, int(40 + 190 * v))


cap = Material((156, 118, 212, 205), var=4, edge=0.18, top=1.18, bottom=0.72)
skirt = Material((156, 118, 212, 205), var=4, edge=0.1, bottom=0.7, fn=skirt_fn)
heart = Material(hexc('ffd9fb'), var=6, edge=0, glow=(255, 214, 250, 255))
heart_halo = Material((240, 180, 245, 150), var=6, edge=0, glow=(200, 140, 230, 200))
tendril = Material((176, 140, 222, 190), var=10, edge=0.15, grad=((120, 80, 180, 170), 'bottom', 0.6))
tip = Material((232, 190, 255, 220), fn=tip_fn, glow_fn=tip_glow)  # lit toward its end
bulb = Material((248, 224, 255, 235), var=4, edge=0, glow=(232, 190, 255, 255))

root = m.bone('root', pivot=(0, 12, 0))
body = m.bone('body', root, pivot=(0, 12, 0))
# The heart before the sac: drawn first, it shows through the translucent membrane (drawn after, the sac's depth hid it).
hb = m.bone('heart', body, pivot=(0, 13, 0))
hb.box((0, 13, 0), (3, 3, 3), heart)
hb.box((0, 13, 0), (4.4, 4.4, 4.4), heart_halo)
s = m.bone('sac', body, pivot=(0, 13, 0))
# A round sac (T22d: three crossed slabs read as a boxy stack): thin layers stepping in toward the top and bottom on a
# sphere's profile, the wider ones each with a second slab turned 45 degrees inside it, so the outline is round from
# the side and octagonal from above.
LAYERS, BOTTOM, LAYER_H, RX, RY, CY = 10, 7.0, 1.3, 6.2, 6.6, 13.5
widths = []
for k in range(LAYERS):
    yc = BOTTOM + LAYER_H * (k + 0.5)
    widths.append(max(3.0, round(2 * RX * math.sqrt(max(0.0, 1 - ((yc - CY) / RY) ** 2)) * 2) / 2))
for k, w in enumerate(widths):
    yc = BOTTOM + LAYER_H * (k + 0.5)
    # only the ledges that show: two layers' faces in one plane would flicker, and stacked they hid the heart
    shown = ['north', 'south', 'east', 'west']
    if k == LAYERS - 1 or widths[k + 1] < w:
        shown.append('up')
    if k == 0 or widths[k - 1] < w:
        shown.append('down')
    s.box((0, yc, 0), (w, LAYER_H, w), sac_mat(k / LAYERS, (k + 1) / LAYERS), faces=shown)
    if w >= 7:
        s.box((0, yc, 0), (w * 0.76, LAYER_H, w * 0.76), sac_mat(k / LAYERS, (k + 1) / LAYERS, False), rotation=(0, 45, 0),
              pivot=(0, yc, 0), faces=shown)
# The cap: eight-sided, stepped, a knot on top.
c = m.bone('cap', s, pivot=(0, 19.5, 0))
c.box((0, 19.6, 0), (4.8, 1.2, 4.8), cap)
c.box((0, 19.6, 0), (4.8, 0.9, 4.8), cap, rotation=(0, 45, 0), pivot=(0, 19.6, 0))
c.box((0, 20.4, 0), (2.6, 0.8, 2.6), cap)
c.box((0, 20.65, 0), (1.4, 0.7, 1.4), cap, rotation=(0, 45, 0), pivot=(0, 20.65, 0))
# A frill round its underside, where the tendrils hang: eight-sided, a scalloped hem let down all round it.
fr = m.bone('frill', body, pivot=(0, 8.5, 0))
fr.box((0, 8.4, 0), (6.6, 1, 6.6), cap)
fr.box((0, 8.4, 0), (6.6, 0.8, 6.6), cap, rotation=(0, 45, 0), pivot=(0, 8.4, 0))
for k in range(8):
    fr.box((0, 7.95 - 0.12 * (k % 2), -3.45), (2.0, 1.5, 0.4), skirt, rotation=(0, 45 * k, 0), pivot=(0, 8.4, 0))

TENDRILS = [(0.0, -3.2), (3.0, -1.0), (1.9, 2.6), (-1.9, 2.6), (-3.0, -1.0)]
SEG = 2.6
for i, (x, z) in enumerate(TENDRILS):
    parent = fr
    top = 8.0
    for j in range(3):
        b = m.bone(f'tendril_{i + 1}_{j + 1}', parent, pivot=(x, top, z))
        size = 0.9 - 0.15 * j
        b.box((x, top - SEG / 2, z), (size, SEG, size), tip if j == 2 else tendril)
        if j == 2:
            b.box((x, top - SEG + 0.42, z), (0.95, 0.85, 0.95), bulb)
        parent, top = b, top - SEG


# Every clip but pop: scripts/models/puffwisp_anims.py (run it after this script; mobgen keeps the clips it did not make).

a = m.anim('pop', 0.3, loop='hold')
a.scale('sac', (0, (1, 1, 1)), (0.12, (1.5, 1.45, 1.5)), (0.18, (1.6, 1.55, 1.6)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')
a.scale('heart', (0, (1, 1, 1)), (0.15, (1.8, 1.8, 1.8)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')
a.scale('frill', (0, (1, 1, 1)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')
for i in range(len(TENDRILS)):
    a.scale(f'tendril_{i + 1}_1', (0, (1, 1, 1)), (0.2, (1, 1, 1)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')

m.write()
