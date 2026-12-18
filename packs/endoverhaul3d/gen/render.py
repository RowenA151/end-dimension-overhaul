"""A small software renderer for item models, so models can be checked without starting the game.

render(model, resolve) draws a model the way the inventory shows it (its 'gui' display transform, orthographic,
side lighting) or from any other display slot. It handles element rotation (with rescale), face uv and uv rotation,
back-face culling, cutout alpha and tint colours; it does not do translucency sorting (alpha >= 0.5 is drawn as
opaque) or emissive layers. Close enough to judge a shape; check the final look in game.
"""
import math
import numpy as np
from PIL import Image

CORNERS = {  # face -> corners TL, TR, BR, BL as seen from outside, each a pick of (x0|x1, y0|y1, z0|z1)
    'south': ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)),
    'north': ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)),
    'east': ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)),
    'west': ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)),
    'up': ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)),
    'down': ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)),
}
NORMALS = {'south': (0, 0, 1), 'north': (0, 0, -1), 'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0),
           'down': (0, -1, 0)}
L0 = np.array([-0.35, 0.8, 0.5]); L0 /= np.linalg.norm(L0)
L1 = np.array([0.6, 0.25, 0.75]); L1 /= np.linalg.norm(L1)

VIEWS = {  # extra camera turns applied after the display transform (degrees about x then y)
    'gui': (0, 0),
    'side': (0, 90),
    'back': (0, 180),
}


def rot_matrix(axis, deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    if axis == 'x':
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == 'y':
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def resolve_model(m, load):
    """Merge parents (load(name) -> dict) the way the game does: child textures/display/elements win."""
    chain = [m]
    while chain[-1].get('parent'):
        p = load(chain[-1]['parent'])
        if p is None:
            break
        chain.append(p)
    out = {'textures': {}, 'display': {}, 'elements': None}
    for c in reversed(chain):
        out['textures'].update(c.get('textures', {}))
        out['display'].update(c.get('display', {}))
        if c.get('elements') is not None:
            out['elements'] = c['elements']
    return out


def tex_ref(textures, key, depth=0):
    v = textures.get(key.lstrip('#'))
    if v is None or depth > 8:
        return None
    return tex_ref(textures, v, depth + 1) if v.startswith('#') else v


class TexCache:
    def __init__(self, resolve):
        self.resolve, self.cache = resolve, {}

    def get(self, ref):
        if ref not in self.cache:
            path = self.resolve(ref) if ref else None
            if path:
                im = Image.open(path).convert('RGBA')
                if im.height > im.width:
                    im = im.crop((0, 0, im.width, im.width))
                self.cache[ref] = np.asarray(im).astype(np.float32) / 255.0
            else:
                a = np.zeros((16, 16, 4), np.float32)
                a[..., 0] = a[..., 2] = 1.0
                a[::2, ::2, :3] = 0.0
                a[1::2, 1::2, :3] = 0.0
                a[..., 3] = 1.0
                self.cache[ref] = a
        return self.cache[ref]


def render(m, resolve, view='gui', size=128, slot='gui', tints=None, load=None, ss=2, bg=None):
    """resolve(texture_ref) -> file path or None. tints: {tintindex: (r,g,b) 0..1}. Returns an RGBA PIL image."""
    m = resolve_model(m, load or (lambda n: None))
    texs = TexCache(resolve)
    N = size * ss
    col = np.zeros((N, N, 4), np.float32)
    if bg:
        col[...] = (*bg, 1.0)
    zbuf = np.full((N, N), -1e9, np.float32)

    d = m['display'].get(slot, {})
    rx, ry, rz = d.get('rotation', [0, 0, 0])
    tr = np.array(d.get('translation', [0, 0, 0]), np.float64) / 16.0
    sc = np.array(d.get('scale', [1, 1, 1]), np.float64)
    R = rot_matrix('x', rx) @ rot_matrix('y', ry) @ rot_matrix('z', rz)
    vx, vy = VIEWS[view]
    V = rot_matrix('x', vx) @ rot_matrix('y', vy)

    def xform(p):
        return V @ (tr + R @ (sc * (p - 0.5)))

    for e in m['elements'] or []:
        f0 = np.array(e['from'], np.float64) / 16.0
        f1 = np.array(e['to'], np.float64) / 16.0
        er = e.get('rotation')
        if er:
            o = np.array(er['origin'], np.float64) / 16.0
            Rm = rot_matrix(er['axis'], er['angle'])
            if er.get('rescale'):
                k = 1.0 / math.cos(math.radians(abs(er['angle'])))
                S = np.array([k, k, k]); S['xyz'.index(er['axis'])] = 1.0
            else:
                S = np.ones(3)
        for fname, f in e['faces'].items():
            pts = []
            for cx, cy, cz in CORNERS[fname]:
                p = np.array([(f0, f1)[cx][0], (f0, f1)[cy][1], (f0, f1)[cz][2]])
                if er:
                    p = o + Rm @ (S * (p - o))
                pts.append(xform(p))
            n = np.array(NORMALS[fname], np.float64)
            if er:
                n = Rm @ n
            n = V @ (R @ (n / sc))
            n /= np.linalg.norm(n) + 1e-12
            if n[2] <= 1e-6:
                continue
            shade = 1.0
            if e.get('shade', True):
                shade = min(1.0, 0.42 + 0.5 * max(0.0, n @ L0) + 0.3 * max(0.0, n @ L1))
            u0, v0, u1, v1 = f.get('uv', [0, 0, 16, 16])
            uvc = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
            k = (f.get('rotation', 0) // 90) % 4
            uvc = [uvc[(i - k) % 4] for i in range(4)]
            t = texs.get(tex_ref(m['textures'], f['texture']))
            tint = np.array((tints or {}).get(f.get('tintindex'), (1, 1, 1)) if 'tintindex' in f else (1, 1, 1))
            for tri in ((0, 1, 2), (0, 2, 3)):
                raster(col, zbuf, [pts[i] for i in tri], [uvc[i] for i in tri], t, shade, tint, N)
    img = Image.fromarray((np.clip(col, 0, 1) * 255).astype(np.uint8), 'RGBA')
    return img.resize((size, size), Image.LANCZOS) if ss > 1 else img


def raster(col, zbuf, P, UV, tex, shade, tint, N):
    sx = np.array([(p[0] + 0.5) * N for p in P])
    sy = np.array([(0.5 - p[1]) * N for p in P])
    sz = np.array([p[2] for p in P])
    xa, xb = max(int(math.floor(sx.min())), 0), min(int(math.ceil(sx.max())), N - 1)
    ya, yb = max(int(math.floor(sy.min())), 0), min(int(math.ceil(sy.max())), N - 1)
    if xa > xb or ya > yb:
        return
    den = (sy[1] - sy[2]) * (sx[0] - sx[2]) + (sx[2] - sx[1]) * (sy[0] - sy[2])
    if abs(den) < 1e-9:
        return
    X, Y = np.meshgrid(np.arange(xa, xb + 1) + 0.5, np.arange(ya, yb + 1) + 0.5)
    w0 = ((sy[1] - sy[2]) * (X - sx[2]) + (sx[2] - sx[1]) * (Y - sy[2])) / den
    w1 = ((sy[2] - sy[0]) * (X - sx[2]) + (sx[0] - sx[2]) * (Y - sy[2])) / den
    w2 = 1 - w0 - w1
    eps = -1e-4
    inside = (w0 >= eps) & (w1 >= eps) & (w2 >= eps)
    if not inside.any():
        return
    z = w0 * sz[0] + w1 * sz[1] + w2 * sz[2]
    u = w0 * UV[0][0] + w1 * UV[1][0] + w2 * UV[2][0]
    v = w0 * UV[0][1] + w1 * UV[1][1] + w2 * UV[2][1]
    th, tw = tex.shape[:2]
    ti = np.clip((v / 16.0 * th).astype(int), 0, th - 1)
    tj = np.clip((u / 16.0 * tw).astype(int), 0, tw - 1)
    texel = tex[ti, tj]
    zb = zbuf[ya:yb + 1, xa:xb + 1]
    ok = inside & (texel[..., 3] >= 0.5) & (z > zb + 1e-6)
    if not ok.any():
        return
    c = col[ya:yb + 1, xa:xb + 1]
    rgb = texel[..., :3] * shade * tint
    c[ok, :3] = rgb[ok]
    c[ok, 3] = 1.0
    zb[ok] = z[ok]


def sheet(items, cols=8, cell=128, label=True):
    """items: list of (name, [PIL images]) -> one contact sheet image, each row of views side by side."""
    from PIL import ImageDraw
    nviews = max(len(v) for _, v in items)
    w = cols * cell * nviews
    rows = (len(items) + cols - 1) // cols
    lh = 14 if label else 0
    out = Image.new('RGBA', (w, rows * (cell + lh)), (139, 139, 139, 255))
    dr = ImageDraw.Draw(out)
    for i, (name, ims) in enumerate(items):
        r, c = divmod(i, cols)
        x, y = c * cell * nviews, r * (cell + lh)
        dr.rectangle([x, y, x + cell * nviews - 1, y + cell + lh - 1], outline=(90, 90, 90))
        for j, im in enumerate(ims):
            out.alpha_composite(im.resize((cell, cell)), (x + j * cell, y))
        if label:
            dr.text((x + 3, y + cell), name[:28], fill=(20, 20, 20))
    return out
