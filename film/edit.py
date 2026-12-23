"""Bulk changes to a piece of a saved world before film/world.py bakes it, in place of an editor such as Axiom.

A film's terrain is changed by a list of {"op":<operation>, ...} in film/edits/<name>.json, never by touching the save: world.py picks the file up
by the name of its output folder (film/worlds/<name>), so a scene's ground is the world plus a few lines of text. All
positions are world positions. Every entry may have "why" (a note) and "seed". The operations, done in order:

  carve    {"from":[x,y,z], "to":[x,y,z], "r":3.5, "flare":0, "rough":1, "line":BLOCKS, "skin":1.5}   a tunnel, shaft or hole,
           wider by `flare` at both ends; the rock `skin` blocks round it becomes `line`
  fill     {"box":BOX, "block":BLOCKS, "only":"air|solid|water|<block>"}                a box of blocks
  clear    {"box":BOX, "only":...}                                                      the same with air
  replace  {"box":BOX, "from":[names], "to":BLOCKS}                                      one kind of block for another
  island   {"at":[x,y,z], "r":[rx,up,down], "rough":.4, "top":BLOCKS, "body":BLOCKS}     a floating rock with a keel; y is its rim
  copy     {"box":BOX, "to":[x,y,z], "only":...}                                         a piece of the world, set down with its low corner at `to`
  move     the same, and the place it came from is left empty (neither carries air: clear the new place first if it must be hollow)
  scatter  {"box":BOX, "block":BLOCKS, "on":[names], "p":.05, "under":false}             things on (or hanging under) the ground

BOX is [x0,y0,z0,x1,y1,z1], whole numbers, the far corner not included. BLOCKS is a name, or {name: weight, ...} for a mix. A name is a
block state as in the save, "minecraft:end_stone" or "endoverhaul:void_tendril[age=3]". "light":0 to 15 on anything that
places blocks makes them shine, and the light spreads through the air round them. Light the world was saved with stays where it was, also after
its lamp is moved or cut away.
"""
import numpy as np

def noise(shape, at, size, seed):
    """smooth noise, 0 to 1, that belongs to the place in the world and not to the box asked for"""
    out = np.zeros(shape, np.float32); c = [(np.arange(n) + a)/size for n, a in zip(shape, at)]; i = [np.floor(v).astype(np.int64) for v in c]; f = [v - np.floor(v) for v in c]; f = [v*v*(3-2*v) for v in f]
    for k in range(8):
        d = [(k >> j) & 1 for j in range(3)]; a, b, e = (i[j] + d[j] for j in range(3)); h = (a[:, None, None]*374761393 + b[None, :, None]*668265263 + e[None, None, :]*2147483647 + seed*1274126177) & 0xffffffff
        h = ((h ^ (h >> 13))*1274126177) & 0xffffffff; h = ((h ^ (h >> 16)) & 0xffff)/65535; w = [f[j] if d[j] else 1-f[j] for j in range(3)]
        out += (h*w[0][:, None, None]*w[1][None, :, None]*w[2][None, None, :]).astype(np.float32)
    return out

class Edit:
    def __init__(self, ids, light, origin, sid, names):
        """ids and light are [y, z, x] arrays whose low corner is `origin` (x, y, z); sid(name) gives a block state's number"""
        self.ids, self.light, self.o, self.sid, self.names, self.lamps = ids, light, origin, sid, names, []

    def box(self, b):
        x0, y0, z0, x1, y1, z1 = (int(np.floor(v)) for v in b); ox, oy, oz = self.o; s = self.ids.shape; lo = [max(0, y0-oy), max(0, z0-oz), max(0, x0-ox)]; hi = [min(s[0], y1-oy), min(s[1], z1-oz), min(s[2], x1-ox)]
        if any(a >= c for a, c in zip(lo, hi)): raise SystemExit(f'edit: box {b} lies outside the baked piece')
        return tuple(slice(a, c) for a, c in zip(lo, hi))
    def grid(self, s): return [np.arange(q.start, q.stop) + o for q, o in zip(s, (self.o[1], self.o[2], self.o[0]))]   # world y, z, x
    def like(self, names):
        names = [names] if isinstance(names, str) else names; r = [i for i, n in enumerate(self.names) if n in names or n.split('[')[0] in names or n.split('[')[0].split(':')[1] in names]
        if not r and 'water' not in names: print('edit: no such block here:', *names)
        return np.array(r, np.uint16)
    def sort(self, v, only):
        wet = self.like(['water', 'bubble_column'])
        return np.ones(v.shape, bool) if not only else v == 0 if only == 'air' else np.isin(v, wet) if only == 'water' else (v > 0) & ~np.isin(v, wet) if only == 'solid' else np.isin(v, self.like(only))
    def put(self, s, where, blocks, rnd, light=0):
        blocks = {blocks: 1} if isinstance(blocks, str) else blocks; n = int(where.sum()); w = np.array(list(blocks.values()), float)
        self.ids[s][where] = np.array([self.sid(b if ':' in b else 'minecraft:' + b) for b in blocks], np.uint16)[rnd.choice(len(w), n, p=w/w.sum())]
        if light: self.light[s][where] = light; self.lamps.append(s)
        return n

    def carve(self, q, rnd):
        a, b = (np.array(q[k], float) for k in ('from', 'to')); r, fl, rough, skin = q.get('r', 3), q.get('flare', 0), q.get('rough', 1), q.get('skin', 1.5); m = int(r + fl + rough + skin + 2)
        s = self.box([*(int(v) - m for v in np.minimum(a, b)), *(int(v) + m + 1 for v in np.maximum(a, b))]); y, z, x = self.grid(s); p = np.stack(np.broadcast_arrays(x[None, None, :] + .5, y[:, None, None] + .5, z[None, :, None] + .5), -1)
        d = b - a; u = ((p - a) @ d)/max(d @ d, 1e-6); t = np.clip(u, 0, 1); dist = np.linalg.norm(p - a - t[..., None]*d, axis=-1); wide = r + fl*np.abs(2*t - 1)**4 + (noise(dist.shape, (y[0], z[0], x[0]), 4, q.get('seed', 1)) - .5)*2*rough
        old = self.ids[s].copy(); hole = dist < wide; n = int((hole & (old > 0)).sum()); self.ids[s][hole] = 0; self.light[s][hole & (old > 0)] = 0
        if q.get('line'): self.put(s, ~hole & (dist < wide + skin) & self.sort(old, 'solid'), q['line'], rnd, q.get('light', 0))
        return n
    def fill(self, q, rnd): s = self.box(q['box']); return self.put(s, self.sort(self.ids[s], q.get('only')), q['block'], rnd, q.get('light', 0))
    def clear(self, q, rnd): return self.fill({**q, 'block': 'minecraft:air'}, rnd)
    def replace(self, q, rnd): return self.fill({**q, 'only': q['from'], 'block': q['to']}, rnd)
    def island(self, q, rnd):
        (cx, cy, cz), (R, up, dn), rough, sd = q['at'], q['r'], q.get('rough', .4), q.get('seed', 1); m = int(R*(1 + rough)) + 2; cx, cy, cz = int(cx), int(cy), int(cz); s = self.box([cx-m, cy-int(dn*1.5)-2, cz-m, cx+m+1, cy+int(up*1.4)+3, cz+m+1]); y, z, x = self.grid(s)
        flat = lambda size, k: noise((1, len(z), len(x)), (0, z[0], x[0]), size, sd + k)[0]; d = np.hypot(x[None, :] - cx, z[:, None] - cz)/R + (flat(5, 0) - .5)*2*rough; k = np.clip(1 - d, 0, 1)
        top = np.floor(cy + up*k**.6*flat(6, 1)*1.4); low = np.ceil(cy - dn*k**1.4*(.5 + flat(3, 2))); Y = y[:, None, None]; rock = (d < 1)[None] & (Y <= top) & (Y >= low); free = self.ids[s] == 0
        n = self.put(s, rock & free, q.get('body', 'end_stone'), rnd, q.get('light', 0))
        if q.get('top'): self.put(s, rock & free & (Y == top), q['top'], rnd, q.get('light', 0))
        return n
    def copy(self, q, rnd, cut=False):
        s = self.box(q['box']); v, l = self.ids[s].copy(), self.light[s].copy(); w = self.sort(v, q.get('only')) & (v > 0)
        if cut: self.ids[s][w] = 0; self.light[s][w] = 0
        x, y, z = (int(k) for k in q['to']); h = v.shape; b = q['box']
        if h != (b[4]-b[1], b[5]-b[2], b[3]-b[0]): raise SystemExit(f'edit: box {b} sticks out of the baked piece')
        t = self.box([x, y, z, x+h[2], y+h[0], z+h[1]])
        if self.ids[t].shape != h: raise SystemExit('edit: the copy would stick out of the baked piece')
        self.ids[t][w] = v[w]; self.light[t][w] = l[w]; self.lamps.append(t); return int(w.sum())
    def move(self, q, rnd): return self.copy(q, rnd, True)
    def scatter(self, q, rnd):
        s = self.box(q['box']); v = self.ids[s]; d = -1 if q.get('under') else 1; on = np.isin(v, self.like(q['on'])); w = np.zeros(v.shape, bool)
        if d == 1: w[1:] = on[:-1]
        else: w[:-1] = on[1:]
        return self.put(s, w & (v == 0) & (rnd.random(v.shape) < q.get('p', .05)), q['block'], rnd, q.get('light', 0))

    def spread(self):
        """light from what was placed, one less for each block of air it crosses"""
        for s in self.lamps:
            b = tuple(slice(max(0, q.start-15), q.stop+15) for q in s); l = self.light[b].astype(np.int16); air = self.ids[b] == 0
            for _ in range(15):
                g = np.pad(l, 1); near = np.max([g[:-2, 1:-1, 1:-1], g[2:, 1:-1, 1:-1], g[1:-1, :-2, 1:-1], g[1:-1, 2:, 1:-1], g[1:-1, 1:-1, :-2], g[1:-1, 1:-1, 2:]], 0) - 1; l = np.where(air, np.maximum(l, near), l)
            self.light[b] = l.astype(np.uint8)
    def run(self, ops):
        for i, q in enumerate(ops):
            if q['op'] not in ('carve', 'fill', 'clear', 'replace', 'island', 'copy', 'move', 'scatter'): raise SystemExit(f"edit: no operation called {q['op']}")
            print('edit', i+1, q['op'], getattr(self, q['op'])(q, np.random.default_rng(q.get('seed', i))), 'blocks', '|', q.get('why', ''))
        self.spread()
