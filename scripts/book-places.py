#!/usr/bin/env python3
"""Build book/places/<name>.json: real places from a saved world, for the design book's films to stand in.

Each place is a box of a generated world (a smoke world: ./gradlew runSmokeTest), kept block state by block state, so
stairs turn, walls join and doors hang as they do in the game. Only blocks that can be seen are kept, and a hidden
marker behind them, so the stage (book/more/places.js) knows what is solid.

Usage: python3 scripts/book-places.py <world folder> <unzipped 1.21.1 client> [name ...]
scripts/book-places.json: {"name": {"dim": "overworld" (the End without it), "box": [x0,y0,z0,x1,y1,z1], "at": [x,y,z], "clear": [[x0,y0,z0,x1,y1,z1], ...]}, ...}
  "at" is the block that becomes 0,0,0 on stage: y is the floor's own block, so its top is height 0.
  "also" names block states that a film needs besides (their names in the film: see the "defs" that come out)
  "clear" boxes are left out: a cutaway for the camera.
"""
import base64, gzip, json, math, os, struct, sys, zlib
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
WORLD, CLIENT, ONLY = sys.argv[1], sys.argv[2], sys.argv[3:]
with open(f'{HERE}/book-places.json') as f: BOXES = json.load(f)
src = open(f'{HERE}/book-blocks.py').read(); G = {'__file__': f'{HERE}/book-blocks.py', '__name__': 'blocks'}
argv, sys.argv = sys.argv, ['book-blocks.py', CLIENT]
exec(compile(src[:src.index('\nblocks, missing = {}, []')], 'book-blocks.py', 'exec'), G); sys.argv = argv
model, resolve, FACE_UV, jload, split, use_tex, TEX, TINT, r = (G[k] for k in ('model', 'resolve', 'FACE_UV', 'jload', 'split', 'use_tex', 'TEX', 'TINT', 'r'))
TINT = {**TINT, 'spruce_leaves': '619961', 'birch_leaves': '80a755', **{n: '91bd59' for n in ('fern', 'large_fern', 'bush')}, **{n: '77ab2f' for n in ('jungle_leaves', 'acacia_leaves', 'dark_oak_leaves', 'mangrove_leaves')}}
KNOWN = open(f'{HERE}/../book/blocks.js').read(); KNOWN = json.loads(KNOWN[KNOWN.index('window.BLK = ') + 13:].rstrip().rstrip(';'))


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
        if t in (1, 2, 3, 4, 5, 6): return rd(' bhiqfd'[t], (0, 1, 2, 4, 8, 4, 8)[t])
        if t in (7, 11, 12):
            k, s = {7: ('u1', 1), 11: ('>i4', 4), 12: ('>i8', 8)}[t]; n = rd('i', 4); v = np.frombuffer(d, k, n, o); o += n*s; return v
        if t == 8: return st()
        if t == 9: q = rd('b', 1); return [pl(q) for _ in range(rd('i', 4))]
        out = {}
        while (q := rd('b', 1)):
            k = st(); out[k] = pl(q)
        return out
    rd('b', 1); st(); return pl(10)


FILES = {}
def chunk(dim, cx, cz):
    k = (dim, cx >> 5, cz >> 5)
    if k not in FILES:
        p = os.path.join(WORLD, '' if dim == 'overworld' else 'DIM1', 'region', 'r.%d.%d.mca' % k[1:]); FILES[k] = open(p, 'rb').read() if os.path.exists(p) else b''
    f = FILES[k]; i = 4*((cx & 31) + (cz & 31)*32)
    if len(f) < 8192: return None
    loc = struct.unpack_from('>I', f, i)[0]
    if not loc: return None
    at = (loc >> 8)*4096; n, c = struct.unpack_from('>IB', f, at); raw = f[at+5:at+4+n]
    return nbt(zlib.decompress(raw) if c == 2 else gzip.decompress(raw) if c == 1 else raw)


def read(box, dim='end'):
    """The block states of a box: (states, ids[y, z, x], block entities)."""
    x0, y0, z0, x1, y1, z1 = box; states, sid = ['minecraft:air'], {'minecraft:air': 0}
    ids, lost, ents = np.zeros((y1-y0, z1-z0, x1-x0), np.uint16), 0, []
    for cz in range(z0 >> 4, (z1-1 >> 4) + 1):
        for cx in range(x0 >> 4, (x1-1 >> 4) + 1):
            c = chunk(dim, cx, cz)
            if c is None or not c.get('Status', '').endswith('full'): lost += 1
            if c is None: continue
            ents += [e for e in c.get('block_entities', []) if x0 <= e['x'] < x1 and y0 <= e['y'] < y1 and z0 <= e['z'] < z1]
            for s in c['sections']:
                bs, ay = s.get('block_states'), s['Y']*16
                if not bs or ay+16 <= y0 or ay >= y1: continue
                pal = []
                for p in bs['palette']:
                    pr = p.get('Properties'); k = p['Name'] + ('[' + ','.join(f'{a}={b}' for a, b in sorted(pr.items())) + ']' if pr else '')
                    if p['Name'] in ('minecraft:cave_air', 'minecraft:void_air'): k = 'minecraft:air'
                    if k not in sid: sid[k] = len(states); states.append(k)
                    pal.append(sid[k])
                pal = np.array(pal, np.uint16)
                if 'data' in bs:
                    b = max(4, math.ceil(math.log2(len(pal)))); a = bs['data'].astype(np.uint64)
                    v = pal[np.stack([(a >> np.uint64(b*i)) & np.uint64((1 << b)-1) for i in range(64//b)], 1).reshape(-1)[:4096].astype(np.int64)]
                else: v = np.full(4096, pal[0], np.uint16)
                org = (ay, cz*16, cx*16); lo = [max(a, b) for a, b in zip(org, (y0, z0, x0))]; hi = [min(a+16, b) for a, b in zip(org, (y1, z1, x1))]
                if any(a >= b for a, b in zip(lo, hi)): continue
                ids[tuple(slice(a-o, b-o) for a, b, o in zip(lo, hi, (y0, z0, x0)))] = v.reshape(16, 16, 16)[tuple(slice(a-o, b-o) for a, b, o in zip(lo, hi, org))]
    return states, ids, ents, lost


# ---------- block states to models ----------
def props(k): return dict(q.split('=') for q in k[k.index('[')+1:-1].split(',')) if '[' in k else {}

def parts(k):
    """The models one state is drawn from: a variant's first model, or every piece of a multipart that applies."""
    ns, name = split(k.split('[')[0]); pr = props(k); j = jload(ns, 'blockstates', name); first = lambda m: m[0] if isinstance(m, list) else m
    if 'variants' in j:
        for cond, m in j['variants'].items():
            if all(pr.get(a) == b for a, _, b in (q.partition('=') for q in cond.split(',') if q)): return [first(m)]
        return []
    ok = lambda w: any(map(ok, w['OR'])) if 'OR' in w else all(map(ok, w['AND'])) if 'AND' in w else all(pr.get(a) in str(b).lower().split('|') for a, b in w.items())
    return [first(p['apply']) for p in j['multipart'] if 'when' not in p or ok(p['when'])]

def pieces(rl):
    """(elements, textures) of a model, a composite's children one by one."""
    name, kids = rl, None
    while name and not name.split(':')[-1].startswith('builtin/'):
        j = jload(*split(name)[:1], 'models', split(name)[1]); kids = kids or j.get('children'); name = j.get('parent')
    if not kids: return [model(rl)]
    out = []
    for c in kids.values():
        els, tx = (c['elements'], c.get('textures', {})) if 'elements' in c else model(c['parent']); out.append((els, {**tx, **c.get('textures', {})}))
    return out

DIRS = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}
def turn(v, x, y):
    """A block state's own quarter turns: x first, then y, clockwise as the game counts them."""
    a, b, c = v
    for _ in range(x//90 % 4): b, c = c, -b
    for _ in range(y//90 % 4): a, c = -c, a
    return a, b, c

def elements(k):
    out = []
    for m in parts(k):
        x, y = m.get('x', 0), m.get('y', 0)
        for els, tx in pieces(m['model']):
            for e in els or []:
                f, t = e['from'], e['to']; lock = m.get('uvlock') and (x or y) and not e.get('rotation'); faces = {}
                if lock:  # the picture stays put while the model turns: turn the box here, and lay the picture on it afresh
                    p, q = (turn([v-8 for v in c], x, y) for c in (f, t)); f, t = [min(a, b)+8 for a, b in zip(p, q)], [max(a, b)+8 for a, b in zip(p, q)]
                for d, fc in e['faces'].items():
                    rt = resolve(fc['texture'], tx)
                    if not rt: continue
                    if lock: d = next(n for n, v in DIRS.items() if v == turn(DIRS[d], x, y))
                    o = {'t': use_tex(rt), 'uv': [r(v) for v in (FACE_UV[d](f, t) if lock else fc.get('uv') or FACE_UV[d](f, t))]}
                    if fc.get('rotation') and not lock: o['r'] = fc['rotation']
                    if 'tintindex' in fc: o['tint'] = 1
                    faces[d[0]] = o
                el = {'f': [r(v) for v in f], 'to': [r(v) for v in t], 'fc': faces}
                if e.get('rotation'):
                    ro = e['rotation']; el['rot'] = [ro['axis'], ro['angle'], [r(v) for v in ro['origin']], 1 if ro.get('rescale') else 0]
                if (x or y) and not lock: el['mr'] = [x, y]
                out.append(el)
    return out

def box(tex, at, size, uv, sheet=64):
    """A box of an entity's skin as a model element, unfolded as the game lays such skins out (u, v in the skin's pixels)."""
    (u, v), (w, h, d), k, t = uv, size, 16/sheet, use_tex(tex)
    side = {'e': (u, v+d, d, h), 'n': (u+d, v+d, w, h), 'w': (u+d+w, v+d, d, h), 's': (u+2*d+w, v+d, w, h), 'u': (u+d+w, v+d, -w, -d), 'd': (u+d, v, w, d)}
    fc = {n: {'t': t, 'uv': [r(q*k) for q in ((a+c, b+e, a, b) if n not in 'ud' else (a, b, a+c, b+e))]} for n, (a, b, c, e) in side.items()}
    return {'f': list(at), 'to': [a+b for a, b in zip(at, size)], 'fc': fc}

TURN = {'south': 0, 'west': 90, 'north': 180, 'east': 270}
def drawn(k):
    """Blocks the game draws with code instead of a model, as elements."""
    b, pr = k.split('[')[0].split(':')[1], props(k); y = TURN.get(pr.get('facing'), 0); els = []
    if b in ('chest', 'trapped_chest', 'ender_chest') and pr.get('type', 'single') == 'single':
        t = 'minecraft:entity/chest/' + {'chest': 'normal', 'trapped_chest': 'trapped', 'ender_chest': 'ender'}[b]
        els = [box(t, (1, 0, 1), (14, 10, 14), (0, 19)), box(t, (1, 9, 1), (14, 5, 14), (0, 0)), box(t, (7, 7, 15), (2, 4, 1), (0, 0))]
    if y:
        for e in els: e['mr'] = [0, y]
    return els

def whole(els):
    """True for a full cube without holes: what stands behind it can't be seen."""
    on = set()
    for e in els:
        if e.get('rot') or e['f'] != [0, 0, 0] or e['to'] != [16, 16, 16]: continue
        on |= {d for d, f in e['fc'].items() if '' not in TEX[f['t']][0] and all(len(c) < 8 for c in TEX[f['t']][0])}
    return len(on) == 6


# ---------- one place ----------
LIT = {'wall_torch', 'soul_wall_torch', 'jack_o_lantern'}
AIR = {'air', 'barrier', 'light', 'structure_void', 'void_tears', 'moving_piston'}
def place(name, spec):
    states, ids, ents, lost = read(spec['box'], spec.get('dim', 'end')); x0, y0, z0 = spec['box'][:3]; ax, ay, az = spec['at']
    for c in spec.get('clear', []): ids[max(0, c[1]-y0):max(0, c[4]-y0), max(0, c[2]-z0):max(0, c[5]-z0), max(0, c[0]-x0):max(0, c[3]-x0)] = 0
    states += spec.get('also', []); extra = set(spec.get('also', []))
    defs, names, full, shape, none = {}, [], np.zeros(len(states), bool), np.zeros(len(states), bool), {}
    count = {}
    for i, k in enumerate(states):
        ns, b = split(k.split('[')[0]); names.append(None)
        if b in AIR or not ((ids == i).any() or k in extra): continue
        if b in ('water', 'bubble_column', 'lava'): names[i] = 'water' if b != 'lava' else 'lava'; shape[i] = True; continue
        try: els = elements(k)
        except FileNotFoundError: els = []
        els = els or drawn(k)
        if not els: none[k] = int((ids == i).sum()); continue
        shape[i] = True; full[i] = whole(els); base = KNOWN['blocks'].get(b)
        if base and base['e'] == els: names[i] = b; continue
        d = {'e': els}
        if b in TINT: d['tint'] = TINT[b]
        if (b in LIT or base and base.get('glow')) and not (props(k).get('lit') == 'false'): d['glow'] = 1
        if props(k).get('lit') == 'true': d['glow'] = 1
        same = next((n for n, q in defs.items() if q == d and n.split('#')[0] == b), None)
        if not same: count[b] = count.get(b, 0) + 1; same = f'{b}#{name}{count[b]}'; defs[same] = d
        names[i] = same
    F = np.pad(full[ids], 1, constant_values=False); hid = np.ones(ids.shape, bool); mid = (slice(1, -1),)*3
    for a in range(3):
        for s in (-1, 1): hid &= np.roll(F, s, a)[mid]
    see = shape[ids] & ~hid; S = np.pad(see, 1); near = np.zeros(ids.shape, bool)
    for a in range(3):
        for s in (-1, 1): near |= np.roll(S, s, a)[mid]
    pal = ['', '~'] + sorted({n for n in names if n}); lut = np.array([pal.index(n) if n else 0 for n in names]); cells = np.where(see, lut[ids], np.where(near & full[ids], 1, 0))
    flat, out = cells.ravel(), bytearray(); cut = np.flatnonzero(np.diff(flat)) + 1; st = np.concatenate([[0], cut]); en = np.concatenate([cut, [len(flat)]])
    def var(n):
        while n > 127: out.append(n & 127 | 128); n >>= 7
        out.append(n)
    for a, b in zip(st, en): var(int(flat[a])); var(int(b-a))
    used = {f['t'] for d in defs.values() for e in d['e'] for f in e['fc'].values()}
    data = {'size': [ids.shape[2], ids.shape[0], ids.shape[1]], 'at': [ax-x0, ay-y0, az-z0], 'pal': pal, 'defs': defs, 'tex': {t: TEX[t] for t in sorted(used) if t not in KNOWN['tex']}, 'runs': base64.b64encode(bytes(out)).decode()}
    os.makedirs(f'{HERE}/../book/places', exist_ok=True); p = f'{HERE}/../book/places/{name}.json'
    with open(p, 'w') as f: json.dump(data, f, separators=(',', ':'))
    print(f'{name}: {int(see.sum())} blocks seen, {len(defs)} shapes, {os.path.getsize(p)//1024} KB' + (f', {lost} chunks not finished' if lost else ''))
    for k in extra: print('  also', k, '=', names[states.index(k)])
    if none: print('  drawn by a renderer in the game, left out here:', none)
    for e in ents: print('  entity', e['id'], e['x']-ax, e['y']-ay, e['z']-az)

for n, s in BOXES.items():
    if not ONLY or n in ONLY: place(n, s)
