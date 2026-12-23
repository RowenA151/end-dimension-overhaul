#!/usr/bin/env python3
"""Real terrain for the films: reads a piece of a saved Minecraft world and bakes it into a mesh for film/sets/real.js.

Every block is drawn from its own block state (models, turns, connected parts and random variants as in the game), only
faces that can be seen are kept, corners are shaded as in the game's smooth lighting, and each corner carries the
block light the world was saved with. Water is a mesh of its own.

Usage: python3 film/world.py <region folder> <unzipped 1.21.1 client> <x0 y0 z0 x1 y1 z1> <out folder>
Changes to the ground go in film/edits/<name of the out folder>.json (see film/edit.py; NOEDIT=1 leaves them out).
Writes world.bin, world.png (textures), world.json. The folder is not committed: rebuild it from the save.
"""
import collections, gzip, json, math, os, re, struct, sys, zlib
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REG, CLIENT, BOX, OUT = sys.argv[1], sys.argv[2], [int(v) for v in sys.argv[3:9]], sys.argv[9]
src = open(f'{HERE}/../scripts/book-blocks.py').read(); G = {'__file__': f'{HERE}/../scripts/book-blocks.py'}
argv, sys.argv = sys.argv, ['book-blocks.py', CLIENT]
exec(compile(src[:src.index('\nTINT = {')], 'book-blocks.py', 'exec'), G); sys.argv = argv
model, resolve, FACE_UV, jload, split, tex_path = (G[k] for k in ('model', 'resolve', 'FACE_UV', 'jload', 'split', 'tex_path'))
TINT = {'grass_block': '91bd59', 'short_grass': '91bd59', 'vine': '77ab2f'}
X0, Y0, Z0, X1, Y1, Z1 = BOX
SX, SY, SZ = X1-X0, Y1-Y0, Z1-Z0

# ---------- the save ----------
def nbt(d):
    o = 0
    def rd(f, s):
        nonlocal o
        v = struct.unpack_from('>' + f, d, o)[0]; o += s; return v
    def st():
        nonlocal o
        n = rd('H', 2); s = d[o:o+n]; o += n; return s.decode('utf8', 'replace')
    def pl(t):
        nonlocal o
        if t == 1: return rd('b', 1)
        if t == 2: return rd('h', 2)
        if t == 3: return rd('i', 4)
        if t == 4: return rd('q', 8)
        if t == 5: return rd('f', 4)
        if t == 6: return rd('d', 8)
        if t == 7: n = rd('i', 4); v = np.frombuffer(d, np.uint8, n, o); o += n; return v
        if t == 8: return st()
        if t == 9: q = rd('b', 1); return [pl(q) for _ in range(rd('i', 4))]
        if t == 10:
            r = {}
            while True:
                q = rd('b', 1)
                if q == 0: return r
                k = st(); r[k] = pl(q)
        if t == 11: n = rd('i', 4); v = np.frombuffer(d, '>i4', n, o); o += n*4; return v
        if t == 12: n = rd('i', 4); v = np.frombuffer(d, '>i8', n, o); o += n*8; return v
    rd('b', 1); st(); return pl(10)

def chunk(cx, cz, files={}):
    k = (cx >> 5, cz >> 5)
    if k not in files:
        p = os.path.join(REG, 'r.%d.%d.mca' % k); files[k] = open(p, 'rb').read() if os.path.exists(p) else b''
    f = files[k]; i = 4*((cx & 31) + (cz & 31)*32)
    if len(f) < 8192: return None
    loc = struct.unpack_from('>I', f, i)[0]
    if not loc: return None
    at = (loc >> 8)*4096; n, c = struct.unpack_from('>IB', f, at); raw = f[at+5:at+4+n]
    return nbt(zlib.decompress(raw) if c == 2 else gzip.decompress(raw) if c == 1 else raw)

STATES, SID = ['minecraft:air'], {'minecraft:air': 0}
ids = np.zeros((SY, SZ, SX), np.uint16); light = np.zeros((SY, SZ, SX), np.uint8); lost = 0
for cz in range(Z0 >> 4, (Z1-1 >> 4) + 1):
    for cx in range(X0 >> 4, (X1-1 >> 4) + 1):
        c = chunk(cx, cz)
        if c is None or not c.get('Status', '').endswith('full'): lost += 1
        if c is None: continue
        for s in c['sections']:
            bs = s.get('block_states'); y0 = s['Y']*16
            if not bs or y0+16 <= Y0 or y0 >= Y1: continue
            pal = []
            for p in bs['palette']:
                pr = p.get('Properties'); k = p['Name'] + ('[' + ','.join(f'{a}={b}' for a, b in sorted(pr.items())) + ']' if pr else '')
                if p['Name'] in ('minecraft:cave_air', 'minecraft:void_air'): k = 'minecraft:air'
                if k not in SID: SID[k] = len(STATES); STATES.append(k)
                pal.append(SID[k])
            pal = np.array(pal, np.uint16)
            if 'data' in bs:
                b = max(4, math.ceil(math.log2(len(pal)))); per = 64//b; a = bs['data'].astype(np.uint64)
                v = np.stack([(a >> np.uint64(b*i)) & np.uint64((1 << b)-1) for i in range(per)], 1).reshape(-1)[:4096]; v = pal[v.astype(np.int64)]
            else: v = np.full(4096, pal[0], np.uint16)
            v = v.reshape(16, 16, 16); bl = s.get('BlockLight'); l = np.zeros((16, 16, 16), np.uint8)
            if bl is not None and len(bl): l = np.stack([bl & 15, bl >> 4], 1).reshape(16, 16, 16)
            ax, ay, az = cx*16, y0, cz*16
            lo = [max(ay, Y0), max(az, Z0), max(ax, X0)]; hi = [min(ay+16, Y1), min(az+16, Z1), min(ax+16, X1)]
            if any(a >= b for a, b in zip(lo, hi)): continue
            dst = tuple(slice(a-o, b-o) for a, b, o in zip(lo, hi, (Y0, Z0, X0))); sr = tuple(slice(a-o, b-o) for a, b, o in zip(lo, hi, (ay, az, ax)))
            ids[dst] = v[sr]; light[dst] = l[sr]
print('chunks missing or unfinished:', lost, '| block states:', len(STATES), '| blocks:', int((ids > 0).sum()))

# changes to the ground for this film, if it has any (film/edit.py)
EDITS = f'{HERE}/edits/{os.path.basename(os.path.normpath(OUT))}.json'
if os.path.exists(EDITS) and not os.environ.get('NOEDIT'):
    sys.path.insert(0, HERE); from edit import Edit
    def sid(k):
        if k not in SID: SID[k] = len(STATES); STATES.append(k)
        return SID[k]
    Edit(ids, light, (X0, Y0, Z0), sid, STATES).run(json.load(open(EDITS)))

# ---------- block states to quads ----------
def props(k): return dict(q.split('=') for q in k[k.index('[')+1:-1].split(',')) if '[' in k else {}
def picks(k):
    """[(weight, [model refs])]: the variants a state may be drawn as, or its multipart pieces as one."""
    ns, name = split(k.split('[')[0]); pr = props(k); j = jload(ns, 'blockstates', name); L = lambda m: m if isinstance(m, list) else [m]
    if 'variants' in j:
        for cond, m in j['variants'].items():
            if all(pr.get(a) == b for a, _, b in (q.partition('=') for q in cond.split(',') if q)): return [(v.get('weight', 1), [v]) for v in L(m)]
        return []
    ok = lambda w: any(map(ok, w['OR'])) if 'OR' in w else all(map(ok, w['AND'])) if 'AND' in w else all(pr.get(a) in str(b).lower().split('|') for a, b in w.items())
    return [(1, [L(p['apply'])[0] for p in j['multipart'] if 'when' not in p or ok(p['when'])])]

TEXN, TEXI, CLEAR = [], {}, []
def tex(rl):
    if rl not in TEXI:
        im = Image.open(tex_path(rl)).convert('RGBA'); w, h = im.size
        if h > w: im = im.crop((0, 0, w, w))
        TEXI[rl] = len(TEXN); TEXN.append(im); CLEAR.append(im.getchannel('A').getextrema()[0] < 250)
    return TEXI[rl]
DIR = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}
def rot(ax, deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return np.array({'x': [[1, 0, 0], [0, c, -s], [0, s, c]], 'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]], 'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[ax])
def traits(name):
    """What the book's reader leaves out: (see-through, shaded, own light 0 to 1, child models of a composite)."""
    glass = shade = glow = kids = None
    while name:
        ns, path = split(name)
        try: j = jload(ns, 'models', path)
        except FileNotFoundError: break
        if glass is None and 'render_type' in j: glass = j['render_type'].endswith('translucent')
        if shade is None and 'ambientocclusion' in j: shade = j['ambientocclusion']
        if glow is None and j.get('elements'): glow = max(e.get('neoforge_data', {}).get('block_light', 0) for e in j['elements'])/15
        kids = kids or j.get('children'); name = j.get('parent')
    return bool(glass), shade is not False, glow or 0, kids
# where a corner of a block's side falls on its texture when the picture keeps still while the model turns (uvlock)
LOCK = {(0, 1, 0): lambda x, y, z: (x, z), (0, -1, 0): lambda x, y, z: (x, 1-z), (0, 0, -1): lambda x, y, z: (1-x, 1-y), (0, 0, 1): lambda x, y, z: (x, 1-y), (-1, 0, 0): lambda x, y, z: (z, 1-y), (1, 0, 0): lambda x, y, z: (1-z, 1-y)}
def pieces(refs):
    """(model ref, elements, textures, traits) of each piece, a composite's children one by one."""
    for m in refs:
        glass, shade, glow, kids = traits(m['model'])
        if not kids: yield (m, *model(m['model']), (glass, shade, glow)); continue
        for k in kids.values():
            els, tx = (k.get('elements'), k.get('textures', {})) if 'elements' in k else model(k['parent'])
            yield m, els, {**tx, **k.get('textures', {})}, (k.get('render_type', '').endswith('translucent'), k.get('ambientocclusion') is not False, max([e.get('neoforge_data', {}).get('block_light', 0) for e in els or []] + [0])/15)
def quads(refs):
    out = []
    for m, els, tx, (glass, shade, glow) in pieces(refs):
        R = rot('y', -m.get('y', 0)) @ rot('x', -m.get('x', 0))
        for e in els or []:
            f, t = e['from'], e['to']; (a, b, c), (d, g, h) = f, t
            C = {'up': [(a, g, c), (d, g, c), (d, g, h), (a, g, h)], 'down': [(a, b, h), (d, b, h), (d, b, c), (a, b, c)], 'north': [(d, g, c), (a, g, c), (a, b, c), (d, b, c)],
                 'south': [(a, g, h), (d, g, h), (d, b, h), (a, b, h)], 'west': [(a, g, c), (a, g, h), (a, b, h), (a, b, c)], 'east': [(d, g, h), (d, g, c), (d, b, c), (d, b, h)]}
            for n, fc in e['faces'].items():
                rt = resolve(fc['texture'], tx)
                if not rt: continue
                p = np.array(C[n], float); nv = np.array(DIR[n], float)
                if e.get('rotation'):
                    r = e['rotation']; o = np.array(r['origin'], float); q = rot(r['axis'], r['angle']); p -= o
                    if r.get('rescale'): k = 1/math.cos(math.radians(abs(r['angle']))); p *= [1 if x == r['axis'] else k for x in 'xyz']
                    p = p @ q.T + o; nv = q @ nv
                p = (p/16 - .5) @ R.T + .5; nv = R @ nv; cull = fc.get('cullface'); cull = {'bottom': 'down', 'top': 'up'}.get(cull, cull)
                u = fc.get('uv') or FACE_UV[n](f, t); cu = [(u[0], u[1]), (u[2], u[1]), (u[2], u[3]), (u[0], u[3])]; k = fc.get('rotation', 0)//90
                cu = [cu[(i+4-k) % 4] for i in range(4)]
                cu = np.array(cu, float)/16; lock = LOCK.get(tuple(int(round(v)) for v in nv)) if m.get('uvlock') and np.abs(nv).max() > .99 else None
                if lock: cu = np.array([lock(*v) for v in p])
                out.append(dict(glass=glass, shade=shade, glow=glow, p=p, n=nv, uv=cu, t=tex(rt), cull=tuple(int(round(v)) for v in R @ np.array(DIR[cull], float)) if cull in DIR else None, tint='tintindex' in fc))
    return out

BAKED, opaque, water, missing = [], np.zeros(len(STATES), bool), np.zeros(len(STATES), bool), collections.Counter()
for i, k in enumerate(STATES):
    name = k.split('[')[0].split(':')[1]; pr = props(k)
    water[i] = name in ('water', 'bubble_column') or pr.get('waterlogged') == 'true'
    if i == 0 or name in ('water', 'bubble_column', 'lava', 'void_tears', 'barrier', 'light', 'structure_void'): BAKED.append([]); continue
    try: V = [(w, quads(m)) for w, m in picks(k)]
    except FileNotFoundError as e: V = []
    if not V or not any(q for _, q in V): missing[k] += int((ids == i).sum())
    BAKED.append(V)
    if V:
        full = {q['cull'] for q in V[0][1] if q['cull'] and not CLEAR[q['t']] and not q['glass'] and np.ptp(q['p'], 0).sum() > 1.99 and abs(np.abs(q['p'] @ np.array(q['cull']) - .5).max() - .5) < 1e-6}
        opaque[i] = len(full) == 6
if missing: print('drawn by a renderer in the game, left out here:', dict(missing))

# ---------- the texture sheet ----------
COL, PAD = 32, 24; cell = 16 + 8  # tiles with a rim of their own edge pixels, so mipmaps don't bleed
big = sorted(range(len(TEXN)), key=lambda i: -TEXN[i].size[0]); W = 1024; place, x, y, row = {}, 0, 0, 0
for i in big:
    s = TEXN[i].size[0] + 8
    if x+s > W: x, y, row = 0, y+row, 0
    place[i] = (x+4, y+4, s-8); x += s; row = max(row, s)
H = 1 << math.ceil(math.log2(max(y+row, 64))); sheet = np.zeros((H, W, 4), np.uint8)
for i, (px, py, s) in place.items():
    a = np.array(TEXN[i]); a = np.pad(a, ((4, 4), (4, 4), (0, 0)), 'edge'); sheet[py-4:py+s+4, px-4:px+s+4] = a

# ---------- what can be seen ----------
P = 2; pad = lambda a, v: np.pad(a, P, constant_values=v); I = pad(ids, 0); LI = pad(light, 0); OP = opaque[I]; WA = water[I]
def at(A, idx, d): return A[idx[0]+P+d[1], idx[1]+P+d[2], idx[2]+P+d[0]]
rng = np.random.default_rng(7); pick = rng.random(ids.shape, np.float32)
groups = {'solid': [], 'cut': [], 'glass': []}; order = np.argsort(ids, axis=None, kind='stable'); sortd = ids.ravel()[order]; ends = np.searchsorted(sortd, np.arange(len(STATES)+1))
for i, V in enumerate(BAKED):
    if not V: continue
    flat = order[ends[i]:ends[i+1]]
    if not len(flat): continue
    tot = sum(w for w, _ in V); r = pick.ravel()[flat]*tot; acc = 0; name = STATES[i].split('[')[0].split(':')[1]; tc = [int(TINT.get(name, 'ffffff')[j:j+2], 16) for j in (0, 2, 4)]
    for w, qs in V:
        sel = flat[(r >= acc) & (r < acc+w)]; acc += w; idx0 = np.array(np.unravel_index(sel, ids.shape))
        for q in qs:
            idx = idx0
            if q['cull'] is not None:
                nb = at(I, idx, q['cull']); hid = opaque[nb]
                if CLEAR[q['t']]: hid = hid | (nb == i)
                idx = idx[:, ~hid]
            n = idx.shape[1]
            if not n: continue
            nv = q['n']; ax = int(np.abs(nv).argmax()); flatq = abs(nv[ax]) > .99; d = [0, 0, 0]
            if flatq and q['cull'] is not None: d[ax] = int(round(nv[ax]))
            pos = np.empty((n, 4, 3), np.float32); ao = np.full((n, 4), 1., np.float32); li = np.empty((n, 4), np.float32); base = np.stack([idx[2], idx[0], idx[1]], 1)
            for v in range(4):
                p = q['p'][v]; pos[:, v] = base + p
                if d != [0, 0, 0]:
                    t = [a for a in range(3) if a != ax]; e = [1 if p[a] > .75 else -1 if p[a] < .25 else 0 for a in t]
                    d1, d2, d3 = list(d), list(d), list(d); d1[t[0]] += e[0]; d2[t[1]] += e[1]; d3[t[0]] += e[0]; d3[t[1]] += e[1]
                    o1, o2, o3 = at(OP, idx, d1), at(OP, idx, d2), at(OP, idx, d3); k = np.where(o1 & o2, 3, o1.astype(int)+o2+o3)
                    ao[:, v] = np.array([1, .8, .62, .46], np.float32)[k]; mid = at(LI, idx, d).astype(np.float32); li[:, v] = (mid + sum(np.where(b > 0, b, mid) for b in (at(LI, idx, d1), at(LI, idx, d2), at(LI, idx, d3))))/4  # rock beside it holds no light: the game passes it over
                else: li[:, v] = np.maximum(at(LI, idx, d), at(LI, idx, (0, 0, 0)))
            px, py, s = place[q['t']]; uv = np.stack([(px + np.clip(q['uv'][:, 0]*s, .02, s-.02))/W, 1-(py + np.clip(q['uv'][:, 1]*s, .02, s-.02))/H], 1)
            # split along the brighter diagonal; winding is fixed from the real normal
            flip = (ao[:, 1]+ao[:, 3]) > (ao[:, 0]+ao[:, 2]); o = np.where(flip[:, None], np.array([1, 2, 3, 0]), np.array([0, 1, 2, 3]))
            g = np.cross(q['p'][1]-q['p'][0], q['p'][2]-q['p'][0]); rev = float(g @ nv) < 0
            o = o[:, [0, 3, 2, 1]] if rev else o; li = np.maximum(li, q['glow']*15)
            if not q['shade']: ao[:] = 1
            ga = np.arange(n)[:, None]; col = np.ones((n, 4, 3), np.float32)*(np.array(tc)/255 if q['tint'] else 1)
            groups['glass' if q['glass'] else 'cut' if CLEAR[q['t']] else 'solid'].append((pos[ga, o], np.broadcast_to(uv, (n, 4, 2))[ga, o], np.broadcast_to(nv, (n, 4, 3)), ao[ga, o][..., None]*col, li[ga, o]/15))
# water: faces against anything that isn't water or a full block; the top sits a little low, as in the game
wat = []
wi = np.array(np.nonzero(water[ids])); C = {(0, 1, 0): [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)], (0, -1, 0): [(0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)], (0, 0, -1): [(1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)],
      (0, 0, 1): [(0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)], (-1, 0, 0): [(0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)], (1, 0, 0): [(1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)]}
for d, c in C.items():
    if not wi.size: break
    idx = wi[:, ~(at(WA, wi, d) | at(OP, wi, d))]; n = idx.shape[1]; c = np.array(c, float); topd = ~at(WA, idx, (0, 1, 0)); p = np.repeat(c[None], n, 0); p[..., 1] -= (c[None, :, 1] > .5)*topd[:, None]*.115
    ax = [i for i in range(3) if d[i]][0]; uv = c[:, [i for i in range(3) if i != ax]]
    wat.append(((np.stack([idx[2], idx[0], idx[1]], 1)[:, None]+p).astype(np.float32), np.broadcast_to(uv, (n, 4, 2)), np.broadcast_to(np.array(d, float), (n, 4, 3)), np.ones((n, 4, 3), np.float32), np.repeat(at(LI, idx, d)[:, None]/15, 4, 1)))
groups['water'] = wat

# ---------- write it, in 32-block tiles so far ones can be skipped ----------
os.makedirs(OUT, exist_ok=True); info = {'box': BOX, 'tiles': [], 'grid': [SX, SY, SZ]}; off = 0; T = 32
with open(f'{OUT}/world.bin', 'wb') as f:
    def put(a):
        global off
        b = a.tobytes(); f.write(b); at0 = off; off += len(b); z = -off % 4; f.write(b'\0'*z); off += z; return at0
    for g, L in groups.items():
        if not L: continue
        pos, uv, nor, col, li = (np.concatenate([q[j] for q in L]) for j in range(5)); mid = (pos.mean(1)//T).astype(int); key = mid[:, 0]*4096+mid[:, 1]*64+mid[:, 2]; o = np.argsort(key, kind='stable'); ks, st = np.unique(key[o], return_index=True)
        for a, b in zip(st, list(st[1:])+[len(o)]):
            s = o[a:b]; n = len(s)*4
            info['tiles'].append({'g': g, 'n': n, 'pos': put(np.round(pos[s]*256).astype(np.uint16 if max(SX, SY, SZ) <= 255 else np.uint32).reshape(-1)) if max(SX, SY, SZ) <= 255 else put(pos[s].astype(np.float32)),
                'uv': put(uv[s].astype(np.float32)), 'nor': put(np.pad(np.round(nor[s]*127).astype(np.int8), ((0, 0), (0, 0), (0, 1)))), 'col': put(np.round(np.concatenate([col[s], li[s][..., None]], -1)*255).astype(np.uint8))})
        print(g, len(pos), 'faces')
    info['fmt'] = 'u16' if max(SX, SY, SZ) <= 255 else 'f32'
    info['wet'] = put(np.packbits(water[ids].ravel())); info['full'] = put(np.packbits(opaque[ids].ravel()))
Image.fromarray(sheet).save(f'{OUT}/world.png'); json.dump(info, open(f'{OUT}/world.json', 'w')); print('tiles', len(info['tiles']), '| MB', round(off/1e6, 1), '| sheet', W, H)
