"""The Shardmole (new prey, 2026-12-17; model upgrade 2026-12-18): a low dark-violet digger of the Crystal Shelf with
big pale spade claws, a pink star of a snout and Shelf crystals grown through its back. When something comes close it
digs itself in, leaving only the crystals showing, like a little crystal cluster in the ground.

Bones: root > body (the torso: belly, shoulder hump, rump) > crystals > crystal_0..6 (each a shaft and a tip, glowing);
body > head > snout (muzzle, nose pad, whisker_l/r) and jaw (teeth), ears and tiny eyes on the head; body > arm_l/r
(upper arm) > claw_l/r (the spade hand, three claws); body > hind_l/r (thigh) > foot_l/r; body > tail > tail_tip.
Every limb is two bones so the feet can be planted by IK.

Clips are written by shardmole_anims.py (run it after this script); this one writes the model and a rest clip.
Run from the repo root: python3 scripts/models/shardmole.py && python3 scripts/models/shardmole_anims.py
"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc

CRYS = Material((160, 214, 222, 235), var=12, edge=0.2, glow=(150, 230, 240, 200), specks=(((205, 245, 250, 245), 0.12),))
CRYS_TIP = Material((196, 236, 242, 240), var=8, edge=0.15, glow=(190, 245, 250, 230))
CRYS_BASE = Material((112, 160, 176, 240), var=10, edge=0.2, glow=(110, 190, 205, 150))
HIDE = Material(hexc('3a3248'), var=10, blot=10, edge=0.22, specks=((hexc('544866'), 0.15), (hexc('2c2638'), 0.12)),
                grad=(hexc('4a3f5c'), 'bottom', 0.35))
HIDE_BACK = Material(hexc('302a3c'), var=9, blot=8, edge=0.2, stripes=(hexc('3f3651'), 2, 'v'), specks=((hexc('4b4060'), 0.12),))
HIDE_L = Material(hexc('6e6384'), var=10, edge=0.2, specks=((hexc('857a9a'), 0.1),))
BELLY = Material(hexc('5c5070'), var=8, edge=0.15, stripes=(hexc('4f4462'), 2, 'u'))
CLAW = Material(hexc('d8d2e4'), var=8, edge=0.2, grad=(hexc('a49cb5'), 'top', 0.4))
NOSE = Material(hexc('d58fb5'), var=8, edge=0.2, specks=((hexc('e8a9c9'), 0.15),))
NOSE_D = Material(hexc('a86790'), var=6, edge=0.1)
WHISK = Material(hexc('cfc6dc'), var=4, edge=0)
TOOTH = Material(hexc('eee8dc'), var=4, edge=0)
EYE = Material(hexc('e6b8ff'), var=4, edge=0, glow=(230, 184, 255, 255))

m = Model('shardmole', bounds=(1.2, 1.0, 0.4))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 4, 0))
body.box((0, 4.1, 0.6), (8.4, 5.4, 10.2), HIDE)                 # torso
body.box((0, 7.1, -1.6), (7.4, 1.2, 5.0), HIDE_BACK)            # shoulder hump
body.box((0, 6.9, 3.4), (7.0, 1.0, 4.4), HIDE_BACK)             # rump
body.box((0, 1.5, 0.4), (6.6, 1.0, 8.4), BELLY)                 # belly
body.box((0, 4.3, 5.8), (6.6, 4.2, 0.6), HIDE)                  # haunch's back
for sx in (1, -1):
    body.box((sx * 4.3, 3.0, -3.2), (0.6, 2.6, 3.2), HIDE)       # shoulder bulge over each arm

# ---- crystals: a cluster grown through the back, each a shaft with a paler tip and a darker root
cr = m.bone('crystals', body, pivot=(0, 7.4, 0.5))
CR = [  # x, z, height, width, rx, rz
    (0.0, -0.6, 5.6, 1.8, -8, 0), (2.1, 1.6, 4.4, 1.6, 6, -20), (-2.2, 2.0, 4.0, 1.5, 10, 18), (0.6, 4.0, 3.2, 1.4, 22, -8),
    (-1.4, -2.6, 3.4, 1.4, -18, 14), (2.4, -1.8, 2.6, 1.2, -10, -26), (-2.6, 4.4, 2.2, 1.1, 24, 22)]
for i, (x, z, h, w, rx, rz) in enumerate(CR):
    c = m.bone(f'crystal_{i}', cr, pivot=(x, 7.4, z), rotation=(rx, 0, rz))
    c.box((x, 7.4 + 0.4, z), (w + 0.6, 0.8, w + 0.6), CRYS_BASE)
    c.box((x, 7.4 + h * 0.4, z), (w, h * 0.8, w), CRYS)
    c.box((x, 7.4 + h * 0.8 + h * 0.1, z), (w * 0.6, h * 0.2 + 0.4, w * 0.6), CRYS_TIP)
cr.box((1.2, 7.7, 2.8), (0.8, 0.9, 0.8), CRYS)                  # a few buds between them
cr.box((-0.9, 7.7, 0.9), (0.7, 0.7, 0.7), CRYS)
cr.box((0.8, 7.6, -2.8), (0.7, 0.8, 0.7), CRYS)

# ---- head: skull, ears, tiny eyes; a snout with a pink nose star and whiskers; a lower jaw with teeth
head = m.bone('head', body, pivot=(0, 4.6, -4.4))
head.box((0, 4.4, -6.2), (6.2, 4.2, 3.8), HIDE)
head.box((0, 6.3, -5.6), (4.6, 0.8, 2.6), HIDE_BACK)
for sx in (1, -1):
    head.box((sx * 2.9, 6.1, -5.0), (0.8, 0.9, 0.7), HIDE_L)     # ear
    head.box((sx * 2.4, 5.1, -8.12), (0.7, 0.6, 0.3), EYE)       # eye, deep in the fur
    head.box((sx * 2.4, 5.6, -8.0), (1.1, 0.3, 0.5), HIDE_BACK)  # brow
snout = m.bone('snout', head, pivot=(0, 3.8, -8.0))
snout.box((0, 3.8, -9.2), (3.4, 2.4, 2.6), HIDE_L)
snout.box((0, 3.6, -10.75), (2.6, 2.0, 0.5), NOSE)               # the nose star
snout.box((0, 3.6, -11.1), (1.4, 1.0, 0.3), NOSE_D)
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    snout.box((sx * 1.5, 3.6, -11.05), (0.5, 0.5, 0.3), NOSE)     # star rays
    w = m.bone(f'whisker_{s}', snout, pivot=(sx * 1.7, 3.3, -9.8), rotation=(0, -sx * 20, -sx * 8))
    w.box((sx * 3.0, 3.3, -9.8), (2.6, 0.2, 0.2), WHISK)
    w.box((sx * 2.8, 3.0, -9.5), (2.2, 0.2, 0.2), WHISK)
jaw = m.bone('jaw', head, pivot=(0, 2.8, -7.2))
jaw.box((0, 2.5, -8.6), (2.8, 0.8, 2.8), HIDE_L)
jaw.box((0, 2.9, -9.95), (1.2, 0.5, 0.3), TOOTH)

# ---- limbs: spade forelimbs, short hind legs, a two-bone tail
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    a = m.bone(f'arm_{s}', body, pivot=(sx * 3.8, 3.4, -3.4))
    a.box((sx * 4.5, 2.5, -3.6), (2.0, 2.6, 2.2), HIDE)
    c = m.bone(f'claw_{s}', a, pivot=(sx * 4.8, 1.4, -3.8), rotation=(0, -sx * 18, 0))
    c.box((sx * 5.1, 0.6, -4.6), (3.6, 1.0, 3.0), HIDE_L)        # the spade palm
    c.box((sx * 5.1, 1.2, -4.0), (3.0, 0.4, 1.8), HIDE)          # fur over its back
    for k in range(3):
        c.box((sx * 5.1 + (k - 1) * 1.15, 0.45, -6.9), (0.7, 0.7, 1.8), CLAW)
    h = m.bone(f'hind_{s}', body, pivot=(sx * 3.2, 3.2, 3.8))
    h.box((sx * 3.7, 2.6, 4.0), (2.2, 2.6, 3.0), HIDE)
    f = m.bone(f'foot_{s}', h, pivot=(sx * 3.8, 1.3, 4.4))
    f.box((sx * 3.9, 0.45, 4.0), (2.0, 0.9, 3.2), HIDE_L)
    for k in range(2):
        f.box((sx * 3.9 + (k - 0.5) * 0.9, 0.3, 2.1), (0.5, 0.5, 0.8), CLAW)
t = m.bone('tail', body, pivot=(0, 4.4, 5.8))
t.box((0, 4.2, 7.0), (1.4, 1.4, 2.6), HIDE_L)
tt = m.bone('tail_tip', t, pivot=(0, 4.1, 8.2))
tt.box((0, 4.0, 9.2), (0.9, 0.9, 2.2), HIDE_L)

a = m.anim('idle', 2.0)
a.rot('body', (0, (0, 0, 0)), (2.0, (0, 0, 0)))

# Start the clip file afresh (shardmole_anims.py writes every clip over this), so no clip of the old rig lingers.
_anim = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'endoverhaul', 'animations', 'shardmole.animation.json')
if os.path.exists(_anim):
    os.remove(_anim)
m.write()
