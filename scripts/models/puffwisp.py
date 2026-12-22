"""The Puffwisp (T20): a translucent pale-violet gas sac with a soft glowing heart and five trailing tendrils, the End's
balloon. Rounded from thin stepped layers; the tendrils hang in three-jointed chains so they can sway, stream and curl.

Clips (GeckoLib): pop (death: swells and bursts, held) here; every other clip is scripts/models/puffwisp_anims.py.
Run from the repo root: python3 scripts/models/puffwisp.py
"""
import json, sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import ASSETS, Model, Material, hexc, mix

m = Model('puffwisp', bounds=(2, 2.6, 0.4))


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


# ---------------------------------------------------------------- the giant's own parts
# A giant of the sky biomes is several blocks across, and a plain Puffwisp blown up that far is bare: it shows these as
# well (bones giant_*, only in puffwisp_giant.geo.json). They are moved by puffwisp_anims.py.
def ring(theta, dist):
    """The point `dist` out at `theta` degrees round (0 the front); a part turned (0, theta, 0) faces out there."""
    return -math.sin(math.radians(theta)) * dist, -math.cos(math.radians(theta)) * dist


def lace_fn(face, x, y, w, h, rng):
    """A thin curtain, veined down its length, its lower edge torn and its hem pale."""
    if face in ('up', 'down'):
        return (150, 112, 208, 150)
    torn = h - 1 - int(1.2 + 1.2 * math.sin(x * 2.1 + w) + rng.random())
    if y > torn:
        return (0, 0, 0, 0)
    c = mix((132, 94, 192), (232, 206, 255), (y / max(1, h - 1)) ** 1.6)
    return (*(mix(c, (246, 232, 255), 0.4) if x % 2 else c), 225 if y >= torn - 1 else 185)


lace = Material((176, 140, 222, 170), fn=lace_fn)
rib = Material((214, 188, 246, 235), var=6, edge=0.1)
cord = Material((226, 176, 246, 210), var=8, edge=0, glow=(190, 130, 226, 130))
mote = Material((255, 232, 255, 240), var=0, edge=0, glow=(255, 226, 255, 255))
strand = Material((150, 112, 205, 215), var=8, edge=0.1)
pod = Material((236, 196, 252, 225), var=10, edge=0.15, glow_fn=lambda face, x, y, w, h: (222, 170, 250, 150) if face != 'up' else None)

gh = m.bone('giant_heart', hb, pivot=(0, 13, 0))  # lobes round the heart, and the cords it hangs by
for k in range(6):
    x, z = ring(60 * k + 20, 1.9)
    gh.box((x, 13 + (0.7, -0.6)[k % 2], z), (1.7, 2.0, 1.4), heart_halo if k % 2 else heart, rotation=(18 * (1 if k % 2 else -1), 60 * k + 20, 0), pivot=(x, 13, z))
for k in range(8):
    x, z = ring(45 * k, 1.0)
    gh.box((x, 16.6, z), (0.22, 5.6, 0.22), cord, rotation=(-14, 45 * k, 0), pivot=(x, 14.2, z))
    gh.box((x, 9.9, z), (0.18, 4.6, 0.18), cord, rotation=(13, 45 * k, 0), pivot=(x, 12, z))
for n in (1, 2):  # sparks of gas going round inside the sac, two rings of them, each turning its own way
    gm = m.bone(f'giant_motes_{n}', hb, pivot=(0, 13, 0))
    for k in range(7):
        x, z = ring(51 * k + 25 * n, 2.9 + 1.1 * (k % 2) + 0.4 * n)
        gm.box((x, 11.2 + 2.4 * n - 1.4 * (k % 3), z), [0.36 + 0.14 * (k % 2)] * 3, mote, rotation=(30, 30, 30))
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


# ---- the giant again: what is on the outside
gr = m.bone('giant_ribs', s, pivot=(0, 13, 0))  # its gores' seams stand up as ribs, knuckled, meeting at the cap
for t in range(8):
    for k, w in enumerate(widths):
        d = w / 2 if t % 2 == 0 else w / 2 * 1.40
        x, z = ring(45 * t, d + 0.02)
        yc = BOTTOM + LAYER_H * (k + 0.5)
        if k < LAYERS - 1:  # one length of it, leaning from this ledge to the next
            nx = widths[k + 1] / 2 * (1 if t % 2 == 0 else 1.40)
            mid = ring(45 * t, (d + nx) / 2 + 0.05)
            gr.box((mid[0], yc + LAYER_H / 2, mid[1]), (0.34, math.hypot(LAYER_H, nx - d) + 0.12, 0.34), rib,
                   rotation=(math.degrees(math.atan2(nx - d, LAYER_H)), 45 * t, 0), pivot=(mid[0], yc + LAYER_H / 2, mid[1]))
        if k in (2, 4, 6, 7):
            gr.box((x, yc, z), (0.8, 0.5, 0.8), cap, rotation=(0, 45 * t, 0), pivot=(x, yc, z))
        if k in (3, 5) and t % 2 == 0:  # side veins, forking off a rib
            for q in (1, -1):
                vx, vz = x + q * math.cos(math.radians(45 * t)) * 1.0, z - q * math.sin(math.radians(45 * t)) * 1.0
                gr.box((vx, yc + 0.5, vz), (2.0, 0.24, 0.2), rib, rotation=(0, 45 * t, q * 24), pivot=(vx, yc + 0.5, vz))
gc = m.bone('giant_crown', c, pivot=(0, 19.8, 0))  # ridges and little polyps round the cap
for k in range(8):
    x, z = ring(45 * k + 22, 2.5)
    gc.box((x, 20.1, z), (0.7, 0.8, 1.7), skirt if k % 2 else cap, rotation=(12, 45 * k + 22, 0), pivot=(x, 20.1, z))
    x, z = ring(45 * k, 1.5 + 0.5 * (k % 3))
    h = 0.7 + 0.5 * (k % 3)
    gc.box((x, 20.6 + h / 2, z), (0.4, h, 0.4), strand, rotation=(-16, 45 * k, 0), pivot=(x, 20.6, z))
    gc.box((x, 20.7 + h, z), (0.6, 0.45, 0.6), pod, rotation=(-16, 45 * k, 0), pivot=(x, 20.6, z))
gp = m.bone('giant_pods', fr, pivot=(0, 8.4, 0))  # gel sacs budding under the rim
for k in range(8):
    x, z = ring(45 * k + 22, 2.9)
    gp.box((x, 7.5, z), (1.2, 1.3, 1.2), pod, rotation=(0, 45 * k, 0), pivot=(x, 7.5, z))
    gp.box((x, 6.8, z), (0.8, 0.6, 0.8), pod, rotation=(0, 45 * k + 45, 0), pivot=(x, 6.8, z))
for k in range(12):  # a skirt of lace hung panel by panel under the hem, so a ripple can run round it
    x, z = ring(30 * k, 3.5)
    b = m.bone(f'giant_skirt_{k + 1}', fr, pivot=(x, 7.9, z), rotation=(0, 30 * k, 0))
    long = 3.6 + 0.8 * (k % 2)
    b.box((x, 7.9 - long / 2, z), (2.5, long, 0.16), lace, rotation=(-16, 0, 0), pivot=(x, 7.9, z))
    b.box((x - 0.95, 7.9 - long / 2, z - 0.1), (0.16, long + 0.4, 0.2), strand, rotation=(-16, 0, 0), pivot=(x - 0.95, 7.9, z))
for k in range(4):  # four frilled arms down its middle, three joints each
    x, z = ring(90 * k + 45, 1.3)
    parent, y = fr, 7.8
    for j in range(3):
        b = m.bone(f'giant_arm_{k + 1}_{j + 1}', parent, pivot=(x, y, z), rotation=(0, 90 * k + 45, 0) if j == 0 else None)
        L = 3.4
        b.box((x, y - L / 2, z), (0.55 - 0.1 * j, L, 0.4), cap)
        b.box((x - 0.8 + 0.1 * j, y - L / 2 - 0.2, z), (1.5 - 0.25 * j, L, 0.18), lace, rotation=(0, 24, 0), pivot=(x, y, z))
        b.box((x + 0.8 - 0.1 * j, y - L / 2 - 0.2, z), (1.5 - 0.25 * j, L, 0.18), lace, rotation=(0, -24, 0), pivot=(x, y, z))
        parent, y = b, y - L
for k in range(10):  # fine strands from under the rim, beaded, far longer than its tendrils
    x, z = ring(36 * k + 18, 3.0)
    parent, y = fr, 7.6
    for j in range(2):
        b = m.bone(f'giant_strand_{k + 1}_{j + 1}', parent, pivot=(x, y, z))
        L = 5.2 + 0.7 * (k % 3)
        b.box((x, y - L / 2, z), (0.3 - 0.06 * j, L, 0.3 - 0.06 * j), strand)
        b.box((x, y - L * 0.55, z), (0.5, 0.5, 0.5), pod, rotation=(0, 45, 0), pivot=(x, y, z))
        if j:
            b.box((x, y - L, z), (0.42, 0.55, 0.42), bulb)
        parent, y = b, y - L


# Every clip but pop: scripts/models/puffwisp_anims.py (run it after this script; mobgen keeps the clips it did not make).

a = m.anim('pop', 0.3, loop='hold')
a.scale('sac', (0, (1, 1, 1)), (0.12, (1.5, 1.45, 1.5)), (0.18, (1.6, 1.55, 1.6)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')
a.scale('heart', (0, (1, 1, 1)), (0.15, (1.8, 1.8, 1.8)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')
a.scale('frill', (0, (1, 1, 1)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')
for i in range(len(TENDRILS)):
    a.scale(f'tendril_{i + 1}_1', (0, (1, 1, 1)), (0.2, (1, 1, 1)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')

m.write()

# A sky giant's body is all of it; every other Puffwisp's file goes without the giant_* bones, so they cost it nothing.
path = f'{ASSETS}/geo/puffwisp.geo.json'
with open(path) as f:
    whole = json.load(f)
with open(f'{ASSETS}/geo/puffwisp_giant.geo.json', 'w') as f:
    json.dump(whole, f, indent='\t')
body = whole['minecraft:geometry'][0]
body['bones'] = [b for b in body['bones'] if not b['name'].startswith('giant_')]
with open(path, 'w') as f:
    json.dump(whole, f, indent='\t')
