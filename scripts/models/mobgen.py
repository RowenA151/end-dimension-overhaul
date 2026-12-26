"""Small builder for the mod's GeckoLib creature models: bones and cubes in code, a painted texture, and keyframed
animations, written as <name>.geo.json, <name>.animation.json and textures/entity/<name>.png (plus an optional
<name>_glowmask.png for GeckoLib's AutoGlowingGeoLayer).

Units are model pixels (16 to a block), y up from the feet, the front of the creature toward -z (north), as in every
GeckoLib model in the mod. Each cube gets its own box of texture, painted by a Material, so models need no hand UVs.
Run a creature script (e.g. python3 scripts/models/ingestor.py) from the repo root to regenerate its files.
"""
import json, math, os, random
from PIL import Image
import flicker

ASSETS = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'endoverhaul')


def clamp(v, a=0, b=255):
    return a if v < a else b if v > b else int(v)


def mix(c1, c2, t):
    return tuple(c1[i] + (c2[i] - c1[i]) * t for i in range(len(c1)))


def hexc(h, a=255):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def where(face, x, y, w, h):
    """Where texel (x, y) of a cube's face lies on the cube: (right to left, bottom to top, front to back), each 0 to 1.
    The creature's left is +x in these files. Lets a paint function run a pattern the same way on every face."""
    u, v = (x + 0.5) / w, (y + 0.5) / h
    if face == 'east':
        return 0.0, 1 - v, 1 - u
    if face == 'west':
        return 1.0, 1 - v, u
    if face == 'up':
        return u, 1.0, 1 - v
    if face == 'down':
        return u, 0.0, v
    if face == 'north':
        return u, 1 - v, 0.0
    return 1 - u, 1 - v, 1.0


class Material:
    """How a cube's faces are painted.

    base: RGBA; var: per-pixel noise (0-255 scale); blot: soft blotches; edge: darken the 1-texel rim of each face
    (0..1); top/bottom: lighten up faces, darken down faces; specks: list of (rgba, chance); stripes: (rgba, every,
    axis 'u'|'v'); grad: (rgba, toward 'top'|'bottom', strength) on side faces; glow: rgba written to the glowmask for
    the whole face (eyes, joints); fn: f(face, x, y, w, h, rng) -> rgba or None to override per pixel; glow_fn:
    g(face, x, y, w, h) -> rgba or None, a per-pixel glowmask (carved seams that glow in a stone face).
    """

    def __init__(self, base, var=10, blot=0, edge=0.25, top=1.08, bottom=0.8, specks=(), stripes=None, grad=None,
                 glow=None, fn=None, seed=0, glow_fn=None):
        self.base = base if len(base) == 4 else (*base, 255)
        self.var, self.blot, self.edge, self.top, self.bottom = var, blot, edge, top, bottom
        self.specks, self.stripes, self.grad, self.glow, self.fn, self.seed = specks, stripes, grad, glow, fn, seed
        self.glow_fn = glow_fn


class Cube:
    def __init__(self, origin, size, mat, inflate=0.0, rotation=None, pivot=None, faces=None):
        self.origin, self.size, self.mat, self.inflate = origin, size, mat, inflate
        self.rotation, self.pivot, self.faces = rotation, pivot, faces
        self.uv = None
        self.like = None  # another cube, of about the same size, whose patch of the texture this one wears


class Bone:
    def __init__(self, model, name, parent, pivot, rotation=None):
        self.model, self.name, self.parent, self.pivot, self.rotation = model, name, parent, pivot, rotation
        self.cubes = []

    def cube(self, origin, size, mat, inflate=0.0, rotation=None, pivot=None, faces=None):
        c = Cube(origin, size, mat, inflate, rotation, pivot, faces)
        self.cubes.append(c)
        return c

    def box(self, center, size, mat, **kw):
        """A cube by its centre rather than its corner."""
        o = [center[i] - size[i] / 2 for i in range(3)]
        return self.cube(o, size, mat, **kw)


class Model:
    def __init__(self, name, density=1.0, bounds=(2, 2, 1)):
        self.name, self.density, self.bounds = name, density, bounds
        self.bones, self.anims = [], {}
        self.rng = random.Random(name)

    def bone(self, name, parent=None, pivot=(0, 0, 0), rotation=None):
        b = Bone(self, name, parent.name if isinstance(parent, Bone) else parent, list(pivot), rotation)
        self.bones.append(b)
        return b

    # ---------- texture ----------
    def _sizes(self, c):
        d = self.density
        return [max(1, int(math.ceil(s * d - 1e-6))) for s in c.size]

    def _pack(self):
        boxes = []
        for b in self.bones:
            for c in b.cubes:
                if c.like:
                    continue
                w, h, dd = self._sizes(c)
                boxes.append((c, 2 * dd + 2 * w, dd + h))
        tw = 64
        while True:
            placed, ok = self._shelf(boxes, tw, tw * 2)
            if ok:
                break
            tw *= 2
        th = max(y + h for (_, x, y, w, h) in placed)
        th2 = 16
        while th2 < th:
            th2 *= 2
        if th2 > tw * 2:
            tw *= 2
            placed, _ = self._shelf(boxes, tw, tw * 2)
            th = max(y + h for (_, x, y, w, h) in placed)
            th2 = 16
            while th2 < th:
                th2 *= 2
        for c, x, y, w, h in placed:
            c.uv = (x, y)
        return tw, max(th2, 16)

    @staticmethod
    def _shelf(boxes, tw, th):
        order = sorted(boxes, key=lambda b: -b[2])
        x = y = rowh = 0
        out = []
        for c, w, h in order:
            if w > tw:
                return out, False
            if x + w > tw:
                x, y, rowh = 0, y + rowh, 0
            out.append((c, x, y, w, h))
            x += w
            rowh = max(rowh, h)
        return out, y + rowh <= th

    def _face_rects(self, c):
        c = c.like or c
        w, h, d = self._sizes(c)
        u, v = c.uv
        return {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'east': (u, v + d, d, h),
                'north': (u + d, v + d, w, h), 'west': (u + d + w, v + d, d, h), 'south': (u + 2 * d + w, v + d, w, h)}

    def _paint(self, tw, th):
        img = Image.new('RGBA', (tw, th), (0, 0, 0, 0))
        glow = Image.new('RGBA', (tw, th), (0, 0, 0, 0))
        px, gp = img.load(), glow.load()
        any_glow = False
        for b in self.bones:
            for ci, c in enumerate(b.cubes):
                if c.like:
                    continue
                m = c.mat
                rng = random.Random(f'{self.name}/{b.name}/{ci}/{m.seed}')
                for face, (x0, y0, w, h) in self._face_rects(c).items():
                    if c.faces is not None and face not in c.faces:
                        continue
                    blots = [(rng.uniform(0, w), rng.uniform(0, h), rng.uniform(1.5, 3.5), rng.uniform(-1, 1)) for _ in range(int(m.blot and max(1, w * h / 18)))]
                    for yy in range(h):
                        for xx in range(w):
                            col = None
                            if m.fn:
                                col = m.fn(face, xx, yy, w, h, rng)
                            if col is None:
                                r, g, bl, a = m.base
                                k = 1.0
                                if face == 'up':
                                    k *= m.top
                                elif face == 'down':
                                    k *= m.bottom
                                n = rng.uniform(-m.var, m.var)
                                for (bx, by, br, bs) in blots:
                                    dd = math.hypot(xx - bx, yy - by)
                                    if dd < br:
                                        n += bs * m.blot * (1 - dd / br)
                                rim = xx == 0 or yy == 0 or xx == w - 1 or yy == h - 1
                                if rim and w > 2 and h > 2:
                                    k *= 1 - m.edge
                                col = (r * k + n, g * k + n, bl * k + n, a)
                                if m.grad and face not in ('up', 'down'):
                                    gc, toward, s = m.grad
                                    t = (yy / max(1, h - 1)) if toward == 'bottom' else 1 - yy / max(1, h - 1)
                                    col = mix(col, gc, t * s)
                                if m.stripes:
                                    sc, every, ax = m.stripes
                                    if ((xx if ax == 'u' else yy) % every) == every - 1:
                                        col = mix(col, sc, 0.7)
                                for sc, ch in m.specks:
                                    if rng.random() < ch:
                                        col = sc
                                        break
                            px[x0 + xx, y0 + yy] = tuple(clamp(v) for v in col)
                            if px[x0 + xx, y0 + yy][3] == 0:
                                pass  # a hole in the skin would glow black
                            elif m.glow:
                                gp[x0 + xx, y0 + yy] = m.glow
                                any_glow = True
                            elif m.glow_fn:
                                g = m.glow_fn(face, xx, yy, w, h)
                                if g:
                                    gp[x0 + xx, y0 + yy] = g
                                    any_glow = True
        return img, (glow if any_glow else None)

    # ---------- animations ----------
    def anim(self, name, length, loop=True):
        a = Anim(name, length, loop)
        self.anims[name] = a
        return a

    # ---------- output ----------
    def geo(self, tw, th):
        bones = []
        for b in self.bones:
            j = {'name': b.name, 'pivot': [r3(v) for v in b.pivot]}
            if b.parent:
                j['parent'] = b.parent
            if b.rotation:
                j['rotation'] = [r3(v) for v in b.rotation]
            cubes = []
            for c in b.cubes:
                cj = {'origin': [r3(v) for v in c.origin], 'size': [r3(v) for v in c.size]}
                if c.inflate:
                    cj['inflate'] = r3(c.inflate)
                if c.rotation:
                    cj['pivot'] = [r3(v) for v in (c.pivot or [c.origin[i] + c.size[i] / 2 for i in range(3)])]
                    cj['rotation'] = [r3(v) for v in c.rotation]
                uv = {}
                for face, (x0, y0, w, h) in self._face_rects(c).items():
                    if c.faces is not None and face not in c.faces:
                        continue
                    uv[face] = {'uv': [x0, y0], 'uv_size': [w, h]}
                cj['uv'] = uv
                cubes.append(cj)
            if cubes:
                j['cubes'] = cubes
            bones.append(j)
        bw, bh, oy = self.bounds
        geo = {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': f'geometry.{self.name}', 'texture_width': tw, 'texture_height': th,
                            'visible_bounds_width': bw, 'visible_bounds_height': bh, 'visible_bounds_offset': [0, oy, 0]},
            'bones': bones}]}
        flicker.settle(geo)
        return geo

    def write(self, out=ASSETS, texture_name=None):
        tw, th = self._pack()
        img, glow = self._paint(tw, th)
        tn = texture_name or self.name
        os.makedirs(f'{out}/geo', exist_ok=True)
        os.makedirs(f'{out}/animations', exist_ok=True)
        os.makedirs(f'{out}/textures/entity', exist_ok=True)
        with open(f'{out}/geo/{self.name}.geo.json', 'w') as f:
            json.dump(self.geo(tw, th), f, indent='\t')
        apath = f'{out}/animations/{self.name}.animation.json'
        anims = {f'animation.{self.name}.{k}': a.json() for k, a in self.anims.items()}
        # Clips another script added to this file (creature_anims.py's idles and states) are kept; then run that script
        # again, since they are built over this file's base clips.
        if os.path.exists(apath):
            with open(apath) as f:
                for k, v in json.load(f).get('animations', {}).items():
                    anims.setdefault(k, v)
        with open(apath, 'w') as f:
            json.dump({'format_version': '1.8.0', 'animations': anims, 'geckolib_format_version': 2}, f, indent='\t')
        img.save(f'{out}/textures/entity/{tn}.png')
        gpath = f'{out}/textures/entity/{tn}_glowmask.png'
        if glow:
            glow.save(gpath)
        print(f'{self.name}: {sum(len(b.cubes) for b in self.bones)} cubes, {len(self.bones)} bones, texture {tw}x{th}, '
              f'{len(self.anims)} animations{", glowmask" if glow else ""}')
        return img


def r3(v):
    v = round(float(v), 3)
    return int(v) if v == int(v) else v


class Anim:
    """Keyframes per bone and channel. Values are added to the rest pose (rotation in degrees, position in pixels,
    scale as a multiplier)."""

    def __init__(self, name, length, loop):
        self.name, self.length, self.loop = name, length, loop
        self.bones = {}

    def keys(self, bone, channel, keys, lerp='catmullrom'):
        ch = self.bones.setdefault(bone, {}).setdefault(channel, {})
        for t, v in keys:
            ch[t] = (list(v), lerp)
        return self

    def rot(self, bone, *keys, lerp='catmullrom'):
        return self.keys(bone, 'rotation', keys, lerp)

    def pos(self, bone, *keys, lerp='catmullrom'):
        return self.keys(bone, 'position', keys, lerp)

    def scale(self, bone, *keys, lerp='catmullrom'):
        return self.keys(bone, 'scale', keys, lerp)

    def wave(self, bone, channel, amp, cycles=1, phase=0.0, base=(0, 0, 0), steps=8, shape=None):
        """A smooth loop over the whole animation: base + amp * sin(2 pi (cycles t / length + phase)).
        amp and base are 3-vectors; shape (optional) maps the sine (-1..1) to another curve."""
        n = max(4, int(steps * cycles))
        keys = []
        for i in range(n + 1):
            t = self.length * i / n
            s = math.sin(2 * math.pi * (cycles * i / n + phase))
            if shape:
                s = shape(s)
            keys.append((t, [base[k] + amp[k] * s for k in range(3)]))
        return self.keys(bone, channel, keys)

    def json(self):
        bones = {}
        for b, chans in self.bones.items():
            bj = {}
            for ch, keys in chans.items():
                kj = {}
                for t in sorted(keys):
                    v, lerp = keys[t]
                    e = {'vector': [r3(x) for x in v]}
                    if lerp != 'linear':
                        e['lerp_mode'] = lerp
                    kj[f'{round(t, 4)}'] = e
                bj[ch] = kj
            bones[b] = bj
        loop = True if self.loop is True else ('hold_on_last_frame' if self.loop == 'hold' else False)
        out = {'loop': loop, 'animation_length': round(self.length, 4), 'bones': bones}
        if loop is False:
            del out['loop']
        return out
