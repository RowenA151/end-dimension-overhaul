"""Vanilla 1.21.1 mobs for the design book, in the same format scripts/book-creatures.py writes for the mod's creatures.

Usage: python3 scripts/book-vanilla-mobs.py <vanilla assets root, e.g. /tmp/mc/vt> book/creatures
Vanilla entities are Java ModelPart models, not GeckoLib files, so their geometry (the classic layer definitions:
HumanoidModel/PlayerModel, EndermanModel, EndermiteModel, ShulkerModel, OcelotModel, FoxModel, CodModel, CreeperModel, ArmadilloModel,
ElytraModel) is written out here
and converted to the book's Blockbench space (Java to Blockbench: x and y negate about the feet at y 24, a half turn
about z, so rotations negate x and y). Their walk and idle cycles are procedural in game; the clips here follow the
same maths as keyframes. Writes creatures/vanilla.js (window.MOBD entries, loaded up front by index.html) and the
textures: player-<skin>.png, enderman.png (+ enderman-aberrant.png, the mod's skin), endermite.png, shulker.png
(+ shulker-cracked.png with the mod's crack layer), zombie.png, cat.png, fox.png, cod.png, creeper.png,
armadillo.png, elytra.png.
"""
import json, math, os, sys
from PIL import Image

src, dst = sys.argv[1], sys.argv[2]
TEX = f'{src}/assets/minecraft/textures/entity'
MOD = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/entity')

def r(x, n=3):
    v = round(float(x), n); return int(v) if v == int(v) else v

def model(parts, tw, th, img, alts=None):
    """parts: [name, parent, (px,py,pz) java offset (absolute), (rx,ry,rz) radians, [(u,v, x,y,z, w,h,d, inflate, mirror)]]"""
    px_ = img.load(); bones = []; els = []
    ALT = [px_] + [a.load() for a in (alts or [])]
    for name, parent, p, rot, cubes in parts:
        bones.append({'n': name, 'p': parent, 'o': [r(-p[0]), r(24 - p[1]), r(p[2])],
                      'r': [r(-math.degrees(rot[0])), r(-math.degrees(rot[1])), r(math.degrees(rot[2]))]})
        for (u, v, x, y, z, w, h, d, inf, mir) in cubes:
            ox, oy, oz = p[0] + x, 24 - (p[1] + y + h), p[2] + z          # bedrock origin
            f = [-(ox + w), oy, oz]; t = [f[0] + w, f[1] + h, f[2] + d]
            W, H, D = int(w), int(h), int(d)
            faces = [[u, v+D, u+D, v+D+H], [u+D+W, v+D, u+2*D+W, v+D+H], [u+D+W, v+D, u+D, v], [u+D+2*W, v, u+D+W, v+D],
                     [u+2*D+W, v+D, u+2*D+2*W, v+D+H], [u+D, v+D, u+D+W, v+D+H]]
            if mir:
                faces = [faces[1], faces[0]] + faces[2:]; faces = [[q[2], q[1], q[0], q[3]] for q in faces]
            tr = 0
            for q in faces:
                for i in range(int(min(q[0], q[2])), int(max(q[0], q[2]))):
                    for j in range(int(min(q[1], q[3])), int(max(q[1], q[3]))):
                        if px_[min(i, img.width-1), min(j, img.height-1)][3] < 250: tr = 1
            e = {'b': name, 'f': [r(a) for a in f], 't': [r(a) for a in t], 'o': [r((f[i] + t[i]) / 2) for i in range(3)],
                 'u': [[r(a) for a in q] for q in faces]}
            if inf: e['i'] = r(inf)
            if tr: e['tr'] = 1
            if all(all(q_[min(int(i), img.width-1), min(int(j), img.height-1)][3] == 0 for q_ in ALT)
                   for q in faces for i in range(int(min(q[0], q[2])), int(max(q[0], q[2])))
                   for j in range(int(min(q[1], q[3])), int(max(q[1], q[3])))):
                continue   # an overlay that no default skin draws on (hat, jacket, trousers) is left out
            els.append(e)
    return {'tw': tw, 'th': th, 'bones': bones, 'els': els}

def clip(name, length, loop, fn, steps=16, chans=('rotation',)):
    """fn(u) -> {bone: {'rotation': [x,y,z] degrees in Blockbench sense, 'position': [x,y,z] px}} for u in 0..1"""
    keys = {}
    for k in range(steps + 1):
        u = k / steps
        for b, ch in fn(u).items():
            for c, val in ch.items():
                keys.setdefault(b, {}).setdefault(c, []).append([r(u * length, 4), [r(a) for a in val], 0])
    return {'n': name, 'len': length, 'loop': loop, 'bones': [{'n': b, 'ch': ch} for b, ch in keys.items()]}

S, C, PI = math.sin, math.cos, math.pi
def jx(a): return -math.degrees(a)   # a Java xRot (radians) as a Blockbench x rotation

def humanoid(arm_u=(40, 16), leg_u=(0, 16), left_arm=None, left_leg=None, overlays=True, y0=0.0):
    la = left_arm or (arm_u[0], arm_u[1], True); ll = left_leg or (leg_u[0], leg_u[1], True)
    P = [['head', None, (0, y0, 0), (0, 0, 0), [(0, 0, -4, -8, -4, 8, 8, 8, 0, False)]],
         ['hat', 'head', (0, y0, 0), (0, 0, 0), [(32, 0, -4, -8, -4, 8, 8, 8, .5, False)]],
         ['body', None, (0, y0, 0), (0, 0, 0), [(16, 16, -4, 0, -2, 8, 12, 4, 0, False)]],
         ['right_arm', None, (-5, 2 + y0, 0), (0, 0, 0), [(arm_u[0], arm_u[1], -3, -2, -2, 4, 12, 4, 0, False)]],
         ['left_arm', None, (5, 2 + y0, 0), (0, 0, 0), [(la[0], la[1], -1, -2, -2, 4, 12, 4, 0, la[2])]],
         ['right_leg', None, (-1.9, 12 + y0, 0), (0, 0, 0), [(leg_u[0], leg_u[1], -2, 0, -2, 4, 12, 4, 0, False)]],
         ['left_leg', None, (1.9, 12 + y0, 0), (0, 0, 0), [(ll[0], ll[1], -2, 0, -2, 4, 12, 4, 0, ll[2])]]]
    if overlays:
        P[2][4].append((16, 32, -4, 0, -2, 8, 12, 4, .25, False))
        P[3][4].append((40, 32, -3, -2, -2, 4, 12, 4, .25, False))
        P[4][4].append((48, 48, -1, -2, -2, 4, 12, 4, .25, False))
        P[5][4].append((0, 32, -2, 0, -2, 4, 12, 4, .25, False))
        P[6][4].append((0, 48, -2, 0, -2, 4, 12, 4, .25, False))
    return P

def walk_fn(leg=1.4 * .6, arm=1.0 * .6, arms_fwd=0.0):
    def f(u):
        a = u * 2 * PI
        return {'right_leg': {'rotation': [jx(C(a) * leg), 0, 0]}, 'left_leg': {'rotation': [jx(C(a + PI) * leg), 0, 0]},
                'right_arm': {'rotation': [jx(C(a + PI) * arm + arms_fwd), 0, 0]}, 'left_arm': {'rotation': [jx(C(a) * arm + arms_fwd), 0, 0]}}
    return f

def idle_fn(arms_fwd=0.0, look=14):
    def f(u):
        a = u * 2 * PI
        return {'right_arm': {'rotation': [jx(S(a * 2) * .05 + arms_fwd), 0, -(C(a * 3) * .05 + .05) * 57.3]},
                'left_arm': {'rotation': [jx(-S(a * 2) * .05 + arms_fwd), 0, (C(a * 3) * .05 + .05) * 57.3]},
                'head': {'rotation': [S(a) * 4, S(a) * look, 0]}, 'hat': {'rotation': [0, 0, 0]}}
    return f

def save(img, name): img.save(f'{dst}/{name}.png')
def rgba(p): return Image.open(p).convert('RGBA')
def over(a, b): a = a.copy(); a.alpha_composite(b); return a

OUT = {}
# --- the player (wide arms; the book's person() reads this), skins in player/wide ---
steve = rgba(f'{TEX}/player/wide/steve.png')
P = humanoid(arm_u=(40, 16), leg_u=(0, 16), left_arm=(32, 48, False), left_leg=(16, 48, False))
SKINS = ['alex', 'ari', 'efe', 'kai', 'makena', 'noor', 'sunny', 'zuri']
D = model(P, 64, 64, steve, [rgba(f'{TEX}/player/wide/{sk}.png') for sk in SKINS])
D['anims'] = [clip('idle', 8, 'loop', idle_fn()), clip('walk', 1, 'loop', walk_fn())]
OUT['player'] = D; save(steve, 'player')
for sk in ['alex', 'ari', 'efe', 'kai', 'makena', 'noor', 'sunny', 'zuri']:
    save(rgba(f'{TEX}/player/wide/{sk}.png'), f'player-{sk}')
# --- the pillager (IllagerModel, 64x64): long head with nose, robed body, arms at its sides (it holds a crossbow) ---
pt = rgba(f'{TEX}/illager/pillager.png')
IP = [['head', None, (0, 0, 0), (0, 0, 0), [(0, 0, -4, -10, -4, 8, 10, 8, 0, False)]],
      ['hat', 'head', (0, -2, 0), (0, 0, 0), [(24, 0, -1, -1, -6, 2, 4, 2, 0, False)]],
      ['body', None, (0, 0, 0), (0, 0, 0), [(16, 20, -4, 0, -3, 8, 12, 6, 0, False), (0, 38, -4, 0, -3, 8, 20, 6, .5, False)]],
      ['right_arm', None, (-5, 2, 0), (0, 0, 0), [(40, 46, -3, -2, -2, 4, 12, 4, 0, False)]],
      ['left_arm', None, (5, 2, 0), (0, 0, 0), [(40, 46, -1, -2, -2, 4, 12, 4, 0, True)]],
      ['right_leg', None, (-2, 12, 0), (0, 0, 0), [(0, 22, -2, 0, -2, 4, 12, 4, 0, False)]],
      ['left_leg', None, (2, 12, 0), (0, 0, 0), [(0, 22, -2, 0, -2, 4, 12, 4, 0, True)]]]
D = model(IP, 64, 64, pt)
D['anims'] = [clip('idle', 8, 'loop', idle_fn(look=10)), clip('walk', 1, 'loop', walk_fn())]
OUT['pillager'] = D; save(pt, 'pillager')
# --- the zombie: a humanoid on a 64x64 sheet, arms held out ---
zt = rgba(f'{TEX}/zombie/zombie.png')
D = model(humanoid(overlays=False), 64, 64, zt)
D['anims'] = [clip('idle', 8, 'loop', idle_fn(arms_fwd=-PI / 2 * .95, look=8)), clip('walk', 1.2, 'loop', walk_fn(arm=.15, arms_fwd=-PI / 2 * .95))]
OUT['zombie'] = D; save(zt, 'zombie')
# --- the enderman (64x32): long arms and legs; eyes layer drawn over the skin (it glows in game) ---
et = rgba(f'{TEX}/enderman/enderman.png'); eyes = rgba(f'{TEX}/enderman/enderman_eyes.png')
EP = [['head', None, (0, -13, 0), (0, 0, 0), [(0, 0, -4, -8, -4, 8, 8, 8, 0, False)]],
      ['hat', 'head', (0, -13, 0), (0, 0, 0), [(0, 16, -4, -8, -4, 8, 8, 8, -.5, False)]],
      ['body', None, (0, -14, 0), (0, 0, 0), [(32, 16, -4, 0, -2, 8, 12, 4, 0, False)]],
      ['right_arm', None, (-5, -12, 0), (0, 0, 0), [(56, 0, -1, -2, -1, 2, 30, 2, 0, False)]],
      ['left_arm', None, (5, -12, 0), (0, 0, 0), [(56, 0, -1, -2, -1, 2, 30, 2, 0, True)]],
      ['right_leg', None, (-2, -5, 0), (0, 0, 0), [(56, 0, -1, 0, -1, 2, 30, 2, 0, False)]],
      ['left_leg', None, (2, -5, 0), (0, 0, 0), [(56, 0, -1, 0, -1, 2, 30, 2, 0, True)]]]
D = model(EP, 64, 32, et)
def ender_walk(u):
    a = u * 2 * PI; k = lambda v: max(-.4, min(.4, v))
    return {'right_leg': {'rotation': [jx(k(C(a) * .7)), 0, 0]}, 'left_leg': {'rotation': [jx(k(C(a + PI) * .7)), 0, 0]},
            'right_arm': {'rotation': [jx(k(C(a + PI) * .5)), 0, 0]}, 'left_arm': {'rotation': [jx(k(C(a) * .5)), 0, 0]}}
def aberrant_idle(u):
    # AberrantModel: never quite still: a slow wrong sway, the head jerking to one side and back, hands creeping up
    a = u * 2 * PI; jerk = 1 if .42 < u < .5 else 0; reach = max(0, S(a - 1.2)) ** 2
    return {'body': {'rotation': [0, 0, S(a) * 4.5]}, 'head': {'rotation': [S(a * 2) * 5, jerk * 28, S(a) * 6 + jerk * 12]},
            'right_arm': {'rotation': [jx(-reach * 1.1), 0, -S(a) * 3 - 4]}, 'left_arm': {'rotation': [jx(-reach * .5), 0, -S(a) * 3 + 4]},
            'right_leg': {'rotation': [0, 0, S(a) * 2]}, 'left_leg': {'rotation': [0, 0, S(a) * 2]}}
D['anims'] = [clip('idle', 6, 'loop', idle_fn(look=18)), clip('walk', 1.3, 'loop', ender_walk),
              clip('idle_aberrant', 7, 'loop', aberrant_idle, steps=28)]
OUT['enderman'] = D; save(over(et, eyes), 'enderman')
ab = os.path.join(MOD, 'aberrant_enderman.png')
save(over(rgba(ab), eyes), 'enderman-aberrant')
# --- the endermite (64x32): four segments, the head first (-z) ---
SZ = [(4, 3, 2), (6, 4, 5), (3, 3, 1), (1, 2, 1)]; TX = [(0, 0), (0, 5), (0, 14), (0, 18)]
MP = []; f = -3.5
for i, (w, h, d) in enumerate(SZ):
    MP.append([f'segment{i}', None, (0, 24 - h, f), (0, 0, 0), [(TX[i][0], TX[i][1], -w / 2, 0, -d / 2, w, h, d, 0, False)]])
    if i < 3: f += (d + SZ[i + 1][2]) * .5
mt = rgba(f'{TEX}/endermite.png'); D = model(MP, 64, 32, mt)
def mite(u):
    a = u * 2 * PI
    return {f'segment{i}': {'rotation': [0, -math.degrees(C(a + i * .15 * PI) * PI * .01 * (1 + abs(i - 2))) * 2, 0],
                            'position': [-S(a + i * .15 * PI) * PI * .1 * abs(i - 2) * 2, 0, 0]} for i in range(4)}
D['anims'] = [clip('idle', 1.4, 'loop', mite)]
OUT['endermite'] = D; save(mt, 'endermite')
# --- the shulker (purple, the End City colour); the lid peeks open and shut ---
SP = [['base', None, (0, 24, 0), (0, 0, 0), [(0, 28, -8, -8, -8, 16, 8, 16, 0, False)]],
      ['lid', None, (0, 24, 0), (0, 0, 0), [(0, 0, -8, -16, -8, 16, 12, 16, 0, False)]],
      ['head', None, (0, 12, 0), (0, 0, 0), [(0, 52, -3, 0, -3, 6, 6, 6, 0, False)]]]
st = rgba(f'{TEX}/shulker/shulker_purple.png'); D = model(SP, 64, 64, st)
def peek(u):
    k = max(0, S(u * 2 * PI)) ** .6 * .5; f1 = (.5 + k) * PI
    return {'lid': {'position': [0, 8 - 8 * S(f1), 0], 'rotation': [0, -math.degrees((-1 + S(f1)) ** 4 * PI * .125) if k > .3 else 0, 0]},
            'head': {'rotation': [0, S(u * 4 * PI) * 20, 0]}}
D['anims'] = [clip('idle', 6, 'loop', peek, steps=24)]
OUT['shulker'] = D; save(st, 'shulker')
cr = os.path.join(MOD, 'shulker_cracks.png')
save(over(st, rgba(cr).resize(st.size)) if os.path.exists(cr) else st, 'shulker-cracked')
# --- a cat (OcelotModel; the all-black cat, at home in the End's dark) ---
CP = [['head', None, (0, 15, -9), (0, 0, 0), [(0, 0, -2.5, -2, -3, 5, 4, 5, 0, False), (0, 24, -1.5, -.001, -4, 3, 2, 2, 0, False),
                                             (0, 10, -2, -3, 1, 1, 1, 2, 0, False), (6, 10, 1, -3, 1, 1, 1, 2, 0, False)]],
      ['body', None, (0, 12, -10), (PI / 2, 0, 0), [(20, 0, -2, 3, -8, 4, 16, 6, 0, False)]],
      ['tail1', None, (0, 15, 8), (.9, 0, 0), [(0, 15, -.5, 0, 0, 1, 8, 1, 0, False)]],
      ['tail2', None, (0, 20, 14), (1.7, 0, 0), [(4, 15, -.5, 0, 0, 1, 8, 1, 0, False)]],
      ['left_hind_leg', None, (1.1, 18, 5), (0, 0, 0), [(8, 13, -1, 0, 1, 2, 6, 2, 0, False)]],
      ['right_hind_leg', None, (-1.1, 18, 5), (0, 0, 0), [(8, 13, -1, 0, 1, 2, 6, 2, 0, False)]],
      ['left_front_leg', None, (1.2, 14.1, -5), (0, 0, 0), [(40, 0, -1, 0, 0, 2, 10, 2, 0, False)]],
      ['right_front_leg', None, (-1.2, 14.1, -5), (0, 0, 0), [(40, 0, -1, 0, 0, 2, 10, 2, 0, False)]]]
ct = rgba(f'{TEX}/cat/all_black.png'); D = model(CP, 64, 32, ct)
def cat_idle(u):
    a = u * 2 * PI
    return {'tail1': {'rotation': [S(a) * 6, S(a) * 10, 0]}, 'tail2': {'rotation': [S(a - .6) * 10, 0, 0]}, 'head': {'rotation': [S(a) * 5, S(a * 2) * 12, 0]}}
def cat_walk(u):
    a = u * 2 * PI
    return {'left_hind_leg': {'rotation': [jx(C(a) * .8), 0, 0]}, 'right_hind_leg': {'rotation': [jx(C(a + PI) * .8), 0, 0]},
            'left_front_leg': {'rotation': [jx(C(a + PI) * .8), 0, 0]}, 'right_front_leg': {'rotation': [jx(C(a) * .8), 0, 0]},
            'tail2': {'rotation': [jx(.4 * C(a)), 0, 0]}}
D['anims'] = [clip('idle', 4, 'loop', cat_idle), clip('walk', .8, 'loop', cat_walk)]
OUT['cat'] = D; save(ct, 'cat')
# --- a fox (FoxModel): it trots, stands, and noses at things with its head on one side ---
FP = [['head', None, (-1, 16.5, -3), (0, 0, 0), [(1, 5, -3, -2, -5, 8, 6, 6, 0, False), (8, 1, -3, -4, -4, 2, 2, 1, 0, False),
                                                 (15, 1, 3, -4, -4, 2, 2, 1, 0, False), (6, 18, -1, 2.01, -8, 4, 2, 3, 0, False)]],
      ['body', None, (0, 16, -6), (PI / 2, 0, 0), [(24, 15, -3, 3.999, -3.5, 6, 11, 6, 0, False)]],
      ['tail', 'body', (-4, 31, -7), (-.0524, 0, 0), [(30, 0, 2, 0, -1, 4, 9, 5, 0, False)]],
      ['right_hind_leg', None, (-5, 17.5, 7), (0, 0, 0), [(13, 24, 2, .5, -1, 2, 6, 2, .001, False)]],
      ['left_hind_leg', None, (-1, 17.5, 7), (0, 0, 0), [(4, 24, 2, .5, -1, 2, 6, 2, .001, False)]],
      ['right_front_leg', None, (-5, 17.5, 0), (0, 0, 0), [(13, 24, 2, .5, -1, 2, 6, 2, .001, False)]],
      ['left_front_leg', None, (-1, 17.5, 0), (0, 0, 0), [(4, 24, 2, .5, -1, 2, 6, 2, .001, False)]]]
ft = rgba(f'{TEX}/fox/fox.png'); D = model(FP, 48, 32, ft)
def fox_idle(u):
    a = u * 2 * PI
    return {'tail': {'rotation': [S(a) * 3, 0, S(a) * 9]}, 'head': {'rotation': [S(a * 2) * 3, S(a) * 16, 0]}}
def fox_walk(u):
    a = u * 2 * PI
    return {'right_hind_leg': {'rotation': [jx(C(a) * .8), 0, 0]}, 'left_hind_leg': {'rotation': [jx(C(a + PI) * .8), 0, 0]},
            'right_front_leg': {'rotation': [jx(C(a + PI) * .8), 0, 0]}, 'left_front_leg': {'rotation': [jx(C(a) * .8), 0, 0]},
            'tail': {'rotation': [0, 0, S(a) * 8]}, 'head': {'rotation': [S(a * 2) * 2, 0, 0]}}
def fox_nose(u):
    a = u * 2 * PI
    return {'head': {'rotation': [-20 + S(a * 3) * 7, 0, max(-1, min(1, S(a) * 1.8)) * 20]}, 'tail': {'rotation': [-12, 0, S(a * 2) * 6]}}
D['anims'] = [clip('idle', 4, 'loop', fox_idle), clip('walk', .5, 'loop', fox_walk), clip('nose', 3, 'loop', fox_nose, steps=30)]
OUT['fox'] = D; save(ft, 'fox')
# --- a cod (CodModel), nose to tail along z; it swims by its tail ---
OP = [['body', None, (0, 22, 0), (0, 0, 0), [(0, 0, -1, -2, 0, 2, 4, 7, 0, False)]],
      ['head', None, (0, 22, 0), (0, 0, 0), [(11, 0, -1, -2, -3, 2, 4, 3, 0, False)]],
      ['nose', None, (0, 22, -3), (0, 0, 0), [(0, 0, -1, -2, -1, 2, 3, 1, 0, False)]],
      ['right_fin', None, (-1, 23, 0), (0, 0, -PI / 4), [(22, 1, -2, 0, -1, 2, 0, 2, 0, False)]],
      ['left_fin', None, (1, 23, 0), (0, 0, PI / 4), [(22, 4, 0, 0, -1, 2, 0, 2, 0, False)]],
      ['tail_fin', None, (0, 22, 7), (0, 0, 0), [(22, 3, 0, -2, 0, 0, 4, 4, 0, False)]],
      ['top_fin', None, (0, 20, 0), (0, 0, 0), [(20, -6, 0, -1, -1, 0, 1, 6, 0, False)]]]
ot = rgba(f'{TEX}/fish/cod.png'); D = model(OP, 32, 32, ot)
D['anims'] = [clip('swim', .52, 'loop', lambda u: {'tail_fin': {'rotation': [0, S(u * 2 * PI) * 26, 0]}, 'body': {'rotation': [0, S(u * 2 * PI) * 3, 0]}})]
OUT['cod'] = D; save(ot, 'cod')
# --- a creeper (CreeperModel): it walks on four stumps, and stands with its head turning ---
KP = [['head', None, (0, 6, 0), (0, 0, 0), [(0, 0, -4, -8, -4, 8, 8, 8, 0, False)]],
      ['body', None, (0, 6, 0), (0, 0, 0), [(16, 16, -4, 0, -2, 8, 12, 4, 0, False)]],
      ['right_hind_leg', None, (-2, 18, 4), (0, 0, 0), [(0, 16, -2, 0, -2, 4, 6, 4, 0, False)]],
      ['left_hind_leg', None, (2, 18, 4), (0, 0, 0), [(0, 16, -2, 0, -2, 4, 6, 4, 0, False)]],
      ['right_front_leg', None, (-2, 18, -4), (0, 0, 0), [(0, 16, -2, 0, -2, 4, 6, 4, 0, False)]],
      ['left_front_leg', None, (2, 18, -4), (0, 0, 0), [(0, 16, -2, 0, -2, 4, 6, 4, 0, False)]]]
kt = rgba(f'{TEX}/creeper/creeper.png'); D = model(KP, 64, 32, kt)
def creeper_walk(u):
    a = u * 2 * PI
    return {'right_hind_leg': {'rotation': [jx(C(a) * .8), 0, 0]}, 'left_hind_leg': {'rotation': [jx(C(a + PI) * .8), 0, 0]},
            'right_front_leg': {'rotation': [jx(C(a + PI) * .8), 0, 0]}, 'left_front_leg': {'rotation': [jx(C(a) * .8), 0, 0]}}
D['anims'] = [clip('idle', 4, 'loop', lambda u: {'head': {'rotation': [0, S(u * 2 * PI) * 10, 0]}}), clip('walk', .6, 'loop', creeper_walk)]
OUT['creeper'] = D; save(kt, 'creeper')
# --- an armadillo (ArmadilloModel), unrolled: it trundles, stands, and noses at the ground ---
RP = [['body', None, (0, 21, 4), (0, 0, 0), [(0, 20, -4, -7, -10, 8, 8, 12, .3, False), (0, 40, -4, -7, -10, 8, 8, 12, 0, False)]],
      ['tail', 'body', (0, 18, 5), (.5061, 0, 0), [(44, 53, -.5, -.0865, .0933, 1, 6, 1, 0, False)]],
      ['head', 'body', (0, 19, -7), (0, 0, 0), []],
      ['head_cube', 'head', (0, 19, -7), (-.3927, 0, 0), [(43, 15, -1.5, -1, -1, 3, 5, 2, 0, False)]],
      ['right_ear', 'head', (-1.5, 18, -7.6), (.1886, -.3864, -.0718), [(43, 10, -2, -3, 0, 2, 5, 0, 0, False)]],
      ['left_ear', 'head', (1.5, 18, -7.6), (.1886, .3864, .0718), [(47, 10, 0, -3, 0, 2, 5, 0, 0, False)]],
      ['right_hind_leg', None, (-2, 21, 4), (0, 0, 0), [(51, 31, -1, 0, -1, 2, 3, 2, 0, False)]],
      ['left_hind_leg', None, (2, 21, 4), (0, 0, 0), [(42, 31, -1, 0, -1, 2, 3, 2, 0, False)]],
      ['right_front_leg', None, (-2, 21, -4), (0, 0, 0), [(51, 43, -1, 0, -1, 2, 3, 2, 0, False)]],
      ['left_front_leg', None, (2, 21, -4), (0, 0, 0), [(42, 43, -1, 0, -1, 2, 3, 2, 0, False)]]]
rt = rgba(f'{TEX}/armadillo.png'); D = model(RP, 64, 64, rt)
def armadillo_idle(u):
    a = u * 2 * PI
    return {'head': {'rotation': [S(a * 2) * 5, S(a) * 12, 0]}, 'tail': {'rotation': [0, S(a) * 8, 0]},
            'right_ear': {'rotation': [max(0, S(a * 5)) * 10, 0, 0]}, 'left_ear': {'rotation': [max(0, S(a * 5 + 1)) * 10, 0, 0]}}
def armadillo_walk(u):
    a = u * 2 * PI; leg = 30
    return {'right_hind_leg': {'rotation': [C(a) * leg, 0, 0]}, 'left_hind_leg': {'rotation': [-C(a) * leg, 0, 0]},
            'right_front_leg': {'rotation': [-C(a) * leg, 0, 0]}, 'left_front_leg': {'rotation': [C(a) * leg, 0, 0]},
            'body': {'rotation': [0, 0, S(a) * 4]}, 'head': {'rotation': [S(a * 2) * 4, 0, 0]}, 'tail': {'rotation': [0, S(a) * 10, 0]}}
D['anims'] = [clip('idle', 4, 'loop', armadillo_idle, steps=30), clip('walk', .7, 'loop', armadillo_walk)]
OUT['armadillo'] = D; save(rt, 'armadillo')
# --- elytra (ElytraModel), spread as when gliding; pivots at the player's shoulders, 2 px behind the back ---
EL = [['left_wing', None, (5, 0, 2), (.35, 0, -PI / 2 * .9), [(22, 0, -10, 0, 0, 10, 20, 2, 1, False)]],
      ['right_wing', None, (-5, 0, 2), (.35, 0, PI / 2 * .9), [(22, 0, 0, 0, 0, 10, 20, 2, 1, True)]]]
lt = rgba(f'{TEX}/elytra.png'); D = model(EL, 64, 32, lt)
D['anims'] = [clip('glide', 3, 'loop', lambda u: {'left_wing': {'rotation': [S(u * 2 * PI) * 3, 0, S(u * 2 * PI) * 4]},
                                                  'right_wing': {'rotation': [S(u * 2 * PI) * 3, 0, -S(u * 2 * PI) * 4]}})]
OUT['elytra'] = D; save(lt, 'elytra')

with open(f'{dst}/vanilla.js', 'w') as fo:
    fo.write('// Generated by scripts/book-vanilla-mobs.py: vanilla 1.21.1 mobs (player, zombie, enderman, endermite, shulker, cat, fox, cod, creeper, armadillo, elytra).\n')
    fo.write('Object.assign(window.MOBD||(window.MOBD={}),' + json.dumps(OUT, separators=(',', ':')) + ');\n')
print('wrote', ', '.join(OUT))
