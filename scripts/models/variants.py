"""The five variants of the sky and the deep (Rowen 2026-12-23, "a tree of evolution"): the Gale Scutter, the Hushed Scutter, the
Storm Shardmole, the Eggshell Knucklebone and the Hushed Peeled. Each is its parent's own model script with other colours and a few
parts changed, so the bones stay the same and the parent's clips fit it as they are (client/VariantRenderers reads them from the parent).
Only the geo and the textures are written.

Run it again after a change to a parent's model: python3 scripts/models/variants.py
"""
import json, os, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
os.chdir(os.path.join(HERE, '..', '..'))
sys.path.insert(0, HERE)
A = 'src/main/resources/assets/endoverhaul/'


def script(name):
    return open(os.path.join(HERE, name + '.py')).read()


def var(src, dst, subs, text=None):
    """Runs {src}'s script as {dst}, with {subs} swapped in, and drops the rest clip it writes."""
    s = (text or script(src)).replace("Model('%s'" % src, "Model('%s'" % dst).replace("'%s.animation.json'" % src, "'%s.animation.json'" % dst)
    for a, b in subs:
        assert a in s, (dst, a)
        s = s.replace(a, b)
    exec(compile(s, os.path.join(HERE, src + '.py'), 'exec'), {'__name__': dst, '__file__': os.path.join(HERE, src + '.py')})
    clips = A + 'animations/%s.animation.json' % dst
    if os.path.exists(clips):
        os.remove(clips)


# ---- Gale Scutter: sky plates, the flanges grown into sails, long feelers
var('scutter','gale_scutter',[
 ("hexc('d9d49c')","hexc('a9bbd8')"),("hexc('bdb47a')","hexc('8197bd')"),("hexc('ece7b8')","hexc('dfe9f7')"),("hexc('cfc991')","hexc('98acce')"),("hexc('b5ad74')","hexc('7389b2')"),
 ("RIDGE = Material(hexc('d2cb94')","RIDGE = Material(hexc('d6e2f2')"),("hexc('a77fd0')","hexc('6fd9d2')"),("LIP = Material(hexc('8d76a6')","LIP = Material(hexc('51648f')"),
 ("FLANGE = Material(hexc('b9b17d'), var=9, edge=0.25, grad=(hexc('8a8258'), 'bottom', 0.5))",
  "FLANGE = Material(hexc('6e82ab'), var=8, edge=0.2)\ndef sail_px(face, x, y, w, h, rng):\n    if face in ('up', 'down'):\n        return hexc('8a78b8') if y % 3 == 0 else hexc('dce6f6') if x in (0, w - 1) else hexc('b9c6e6')\n    return hexc('dce6f6')\nSAIL = Material(hexc('b9c6e6'), fn=sail_px)"),
 ("STONE_D = Material(hexc('a79f6c')","STONE_D = Material(hexc('7086b0')"),("hexc('8e8758')","hexc('566a94')"),
 ("(0.9, 1.4, 2.6), FLANGE)  # epimeron","(0.9, 1.4, 2.6), FLANGE)\n        q = [3.2, 4.6, 5.6, 6.0, 5.6, 4.6, 3.2][i]\n        b.box((sx * (w / 2 - 0.3 + q / 2), top - 1.0, z + 0.2 + abs(i - 3) * 0.1 * (1 if i > 3 else -1)), (q, 0.4, 2.1), SAIL, rotation=(0, sx * (3 - i) * -4, sx * 9), pivot=(sx * (w / 2 - 0.4), top - 1.0, z))"),
 ("HZ - 4.4), (0.7, 0.7, 3.6)","HZ - 5.4), (0.7, 0.7, 5.6)"),("HZ - 6.2)","HZ - 8.1)"),("HZ - 8.0), (0.5, 0.5, 3.6)","HZ - 11.0), (0.5, 0.5, 6.0)"),
])
# ---- Hushed Scutter: slate and sculk, no eyes, feelers as long as itself
var('scutter','hushed_scutter',[
 ("hexc('d9d49c')","hexc('3b4454')"),("hexc('bdb47a')","hexc('2c3442')"),("hexc('ece7b8')","hexc('55617a')"),("hexc('cfc991')","hexc('343c4b')"),("hexc('b5ad74')","hexc('262d3a')"),
 ("RIDGE = Material(hexc('d2cb94'), var=8, edge=0.2, top=0.98, specks=((hexc('a77fd0'), 0.16),))",
  "def sculk_px(face, x, y, w, h, *_):\n    k = (x * 7 + y * 5 + w * 3) % 9\n    return hexc('8dfff2') if k == 0 else hexc('1f9aa0') if k in (3, 7) else hexc('0c2b35') if k % 2 else hexc('103a45')\ndef sculk_gl(face, x, y, w, h):\n    k = (x * 7 + y * 5 + w * 3) % 9\n    return hexc('8dfff2') if k == 0 else hexc('1f9aa0') if k in (3, 7) else None\nRIDGE = Material(hexc('0c2b35'), fn=sculk_px, glow_fn=sculk_gl)\nTIP = Material(hexc('7ff5ea'), var=0, edge=0, glow=(127, 245, 234, 255))"),
 ("(w - 4.2, 0.25, 0.8), RIDGE)","(w - 3.0, 0.3, 1.5), RIDGE)"),
 ("LIP = Material(hexc('8d76a6')","LIP = Material(hexc('1b2029')"),("FLANGE = Material(hexc('b9b17d')","FLANGE = Material(hexc('2b323f')"),("hexc('8a8258')","hexc('12313a')"),
 ("STONE_D = Material(hexc('a79f6c')","STONE_D = Material(hexc('2f3643')"),("hexc('8e8758')","hexc('232934')"),
 ("BELLY = Material(hexc('6b4f86')","BELLY = Material(hexc('4b4a63')"),("hexc('553d6e')","hexc('3a394f')"),
 ("(0.8, 1.2, 1.4), EYE)","(0.7, 1.1, 1.3), STONE_D)"),
 ("HZ - 4.4), (0.7, 0.7, 3.6)","HZ - 6.4), (0.8, 0.8, 7.6)"),("HZ - 6.2)","HZ - 10.1)"),
 ("HZ - 8.0), (0.5, 0.5, 3.6), LEG_TIP)","HZ - 14.0), (0.6, 0.6, 8.0), LEG_TIP)\n    at.box((sx * 2.0, Y(4.3), HZ - 18.2), (0.9, 0.9, 0.9), TIP)"),
])
# ---- Storm Shardmole: storm-blue fur, Stormglass rods, hooks for claws
var('shardmole','storm_shardmole',[
 ("('1e1929', '2a2338', '393049', '4a3f5e', '5f5376', '786b91')","('1b2436', '29364e', '3b4c6a', '526688', '7087a8', '9db2cc')"),
 ("('463c58', '574b6b', '6e6184', '86789d', '9f91b6', '9f91b6')","('4a5570', '5d6a88', '7683a2', '919dba', 'aeb9d2', 'aeb9d2')"),
 ("hexc('76bccb'), hexc('cdf6fa'), 200","hexc('1f7f78'), hexc('8fe9dc'), 210"),("hexc('b4ecf3'), hexc('f0ffff'), 230","hexc('c8fff4'), hexc('ffffff'), 255"),("hexc('4d8a9d'), hexc('8fd0dc'), 150","hexc('1b4f55'), hexc('3f9c96'), 150"),
 ("(0.0, -0.6, 5.6, 1.8, -8, 0), (2.1, 1.6, 4.4, 1.6, 6, -20), (-2.2, 2.0, 4.0, 1.5, 10, 18), (0.6, 4.0, 3.2, 1.4, 22, -8),","(0.0, -0.8, 10.5, 1.5, 6, 0), (1.9, 1.6, 8.0, 1.3, 14, -14), (-2.0, 1.8, 8.6, 1.3, 16, 12), (0.3, 4.0, 6.0, 1.2, 28, -4),"),
 ("(-1.4, -2.6, 3.4, 1.4, -18, 14), (2.4, -1.8, 2.6, 1.2, -10, -26), (-2.1, 4.0, 2.2, 1.1, 24, 22)","(-1.6, -2.6, 5.4, 1.1, 0, 12), (2.0, -2.2, 5.0, 1.1, 2, -16), (-2.1, 4.0, 3.6, 1.0, 32, 20)"),
 ("NOSE = Material(hexc('d58fb5'), fn=lambda f, x, y, w, h, r: hexc('eeb4d1') if f == 'up' or y == 0 else hexc('b9769d') if f == 'down' else hexc('d58fb5'))","NOSE = Material(hexc('9db4ea'), fn=lambda f, x, y, w, h, r: hexc('c6d6ff') if f == 'up' or y == 0 else hexc('7d92c8') if f == 'down' else hexc('9db4ea'))"),
 ("((1.5, 24), (2.1, 11), (2.4, 0), (2.1, -11), (1.4, -24))","((2.6, 20), (3.6, 9), (4.0, 0), (3.6, -9), (2.4, -20))"),
 ("c.box((x, 0.36, z - ln * 0.85), (0.44, 0.42, ln * 0.5), CLAW_TIP, **kw)","c.box((x, 0.1, z - ln * 0.72), (0.5, 1.5, 0.6), CLAW_TIP, **kw)"),
])
# ---- Eggshell Knucklebone: bone-white and long-legged, half a hatched Wyrm Egg for a house
EGG = '''
P0, P1, P2, P3 = (hexc(c) for c in ('5a3c86', '452c6a', '342050', '22143a'))
def egg_px(seed):
    def f(face, x, y, w, h):
        big = ((x + seed * 3) // 4 + (y + seed) // 4) % 2
        base = P0 if face == 'up' else P1 if big else P2
        if (x + seed * 3) % 4 == 0 and (y + seed) % 4 in (0, 1): base = P3
        if face == 'down': base = P3
        k = (x * 13 + y * 29 + seed * 17) % 31
        return hexc('8dfff2') if k == 0 else hexc('a88cff') if k in (9, 20) else base, k == 0 or k in (9, 20)
    return Material(P1, fn=lambda face, x, y, w, h, r: f(face, x, y, w, h)[0], glow_fn=lambda face, x, y, w, h: f(face, x, y, w, h)[0] if f(face, x, y, w, h)[1] else None)
RIM = Material(hexc('cbb8ea'), var=8, edge=0.12)
k = m.bone('shell_knuckle', shell, pivot=(0, 2, 3))
E = [egg_px(i) for i in range(8)]
k.box((0, 7.4, 4.0), (12, 9.6, 9.6), E[0])
k.box((0, 7.2, 4.0), (10, 11.4, 8.4), E[1])
k.box((0, 7.4, 4.8), (9.6, 8.0, 11.0), E[2])
k.box((0, 13.2, 4.6), (7.6, 1.8, 6.4), E[3])
k.box((0, 14.3, 4.9), (4.6, 1.2, 4.0), E[4])
# the broken front edge: teeth of shell round the way in, each its own height
for x, y0, y1 in ((-5.0, 2.8, 10.4), (-3.4, 9.0, 12.6), (-1.6, 9.8, 11.4), (0.2, 9.2, 13.2), (2.0, 9.8, 11.8), (3.6, 9.0, 12.2), (5.0, 2.8, 9.6)):
    k.box((x, (y0 + y1) / 2, -1.2), (1.9, y1 - y0, 1.8), E[5])
    k.box((x, (y0 + y1) / 2, -2.2), (1.5, y1 - y0 - 0.6, 0.3), RIM)
way(k, (0, 5.9, -0.95), (8.4, 6.8, 0.5))
'''
s = script('knucklebone')
a, z = s.index("k = m.bone('shell_knuckle'"), s.index("b = m.bone('shell_block'")
var('knucklebone', 'eggshell_knucklebone', [("hexc('3a4152')","hexc('a8adc6')"),("hexc('566078')","hexc('c9cde0')"),("hexc('2a2f3d')","hexc('7d83a3')"),("hexc('6f7a90')","hexc('cdd2e6')"),("CLAW = Material(hexc('49526a')","CLAW = Material(hexc('b4b9d2')"),("TIP = Material(hexc('d8d2b8')","TIP = Material(hexc('6a4fa0')"),("grad=(hexc('d8d2b8')","grad=(hexc('6a4fa0')"),
  ("hexc('fff6cf')","hexc('d8fffb')"),("hexc('e8c65a')","hexc('5fe6da')"),
  ("lg.box((sx * 4.2, 3.4, z), (3.8, 1.1, 1.1), SLATE)","lg.box((sx * 5.0, 3.4, z), (5.4, 1.0, 1.0), SLATE)"),("pivot=(sx * 5.8, 3.5, z))","pivot=(sx * 7.4, 3.5, z))"),("(sx * 6.0, 2.6, z), (0.95, 2.4, 0.95)","(sx * 7.6, 2.6, z), (0.85, 2.4, 0.85)"),("(sx * 6.05, 0.7, z)","(sx * 7.65, 0.7, z)")], s[:a] + EGG.lstrip('\n') + s[z:])
# ---- Hushed Peeled: sculk over the face, two sculk horns that listen, sculk up its arms
g=json.load(open(A+'geo/peeled.geo.json')); G=g['minecraft:geometry'][0]; G['description']['identifier']='geometry.hushed_peeled'
row=0
for b in G['bones']:
    for c in b.get('cubes',[]):
        row=max([row]+[f['uv'][1]+abs(f['uv_size'][1]) for f in (c['uv'].values() if isinstance(c['uv'],dict) else [{'uv':c['uv'],'uv_size':[0,2*0+int(c['size'][1]+c['size'][2])+1]}])])
    if b['name']=='head': b['cubes']=[c for c in b['cubes'] if not (abs(c['origin'][1]-43.1)<.01 and c['origin'][0]>.5 or abs(c['origin'][1]-43.3)<.01 and c['origin'][0]>1)]
row=int(row)+1; json.dump(g,open(A+'geo/hushed_peeled.geo.json','w'))
im=Image.open(A+'textures/entity/peeled.png').convert('RGBA'); px=im.load()
for x in range(im.width):
    for y in range(im.height):
        r,gg,b,a=px[x,y]; l=(r+gg+b)/3; px[x,y]=(int(r*.55+l*.12),int(gg*.72+l*.2),int(b*.72+l*.24),a)
im.save(A+'textures/entity/hushed_peeled.png')
import hollow_touchup as H
S=((24,92,100),(18,70,78),(11,43,53),(8,31,40),(5,20,27)); HOT=((170,255,246),(141,255,242),(63,230,210),(40,170,170),(20,110,116))
def build(add,bone,sheet):
    # the face: one plate of sculk from brow to chin, lumps on it, sparks in the lumps
    add('head',(0.05,43.8,-3.75),(6.9,6.2,.7),S); add('head',(-1.6,45.3,-4.2),(2.6,2.2,.6),S,rot=(0,0,8)); add('head',(1.6,42.6,-4.2),(2.4,2.6,.6),S,rot=(0,0,-10)); add('head',(1.5,45.6,-4.1),(1.6,1.4,.5),S)
    for x,y in ((-2.0,45.6),(-1.0,44.9),(1.2,43.2),(2.1,42.2),(1.6,45.7),(-2.3,42.6),(-.6,41.9)): add('head',(x,y,-4.45),(.55,.55,.35),HOT)
    add('head',(0,47.4,-.6),(6.0,.7,5.2),S,rot=(0,0,3))
    for s in (1,-1):   # horns that listen, like a Sculk Sensor's
        add('head',(s*4.1,45.6,-.4),(1.6,1.6,1.8),S,rot=(0,0,-s*20)); add('head',(s*5.3,48.4,-.2),(2.2,6.4,.5),S,rot=(0,0,-s*24)); add('head',(s*6.7,51.8,-.2),(1.5,1.9,.6),HOT,rot=(0,0,-s*24)); add('head',(s*4.3,50.2,-.2),(1.0,2.6,.5),S,rot=(0,0,-s*6))
    add('torso',(-2.6,38.2,0),(3.4,1.2,4.2),S,rot=(0,0,6)); add('torso',(2.9,37.9,.1),(2.4,1.0,3.8),S,rot=(0,0,-8))
    for x,z in ((-3.2,-1.2),(-2.2,.9),(3.1,-.4)): add('torso',(x,38.8 if x<0 else 38.4,z),(.6,.6,.6),HOT)
    for s,side in ((1,'left'),(-1,'right')):
        add('forearm_'+side,(s*4.4,20.6,0),(2.3,3.8,2.3),S); add('forearm_'+side,(s*4.4,17.2,0),(2.05,1.4,2.05),S); add('forearm_'+side,(s*4.4,21.2,-1.2),(.6,.6,.35),HOT); add('forearm_'+side,(s*4.9,19.6,-1.2),(.5,.5,.35),HOT)
        add('shin_'+side,(s*1.85,5.2,0),(2.3,4.6,2.3),S); add('shin_'+side,(s*1.5,6.4,-1.2),(.55,.55,.35),HOT)
H.dress('hushed_peeled',row,build,bg=(21,17,26,255))
im=Image.open(A+'textures/entity/hushed_peeled.png').convert('RGBA'); gl=Image.new('RGBA',im.size,(0,0,0,0)); px=im.load(); q=gl.load(); k=im.width//128
hot=set(HOT[:4])
for x in range(im.width):
    for y in range(row*k,im.height):
        r,g_,b,a=px[x,y]
        if g_>120 and b>120 and r<190 and g_>r+20: q[x,y]=px[x,y]
gl.save(A+'textures/entity/hushed_peeled_glowmask.png')
