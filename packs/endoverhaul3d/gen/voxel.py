"""Turns a 16x16 item sprite into a 3D model made of extruded pixels.

Every opaque pixel becomes a column along z. 'flat' gives all pixels the same thickness; 'puff' makes pixels
thicker the further they are from the sprite's outline (chessboard distance), so a sprite reads as a rounded
object. Pixels of one depth level are merged into as few rectangles as possible; each rectangle maps its own
pixels onto its front and back and its edge pixels onto its sides, so the original texture shows unchanged.
"""
from PIL import Image

import mc


def alpha_grid(path, threshold=16):
    im = Image.open(path).convert('RGBA')
    assert im.size == (16, 16), f'{path}: {im.size}'
    px = im.load()
    return [[px[x, y][3] >= threshold for x in range(16)] for y in range(16)]


def depth_levels(grid, levels):
    """Chessboard distance of each opaque pixel to the nearest transparent one (or the edge), capped at levels."""
    d = [[0] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if not grid[y][x]:
                continue
            k = 1
            while k < levels:
                ok = True
                for yy in range(y - k, y + k + 1):
                    for xx in range(x - k, x + k + 1):
                        if not (0 <= yy < 16 and 0 <= xx < 16 and grid[yy][xx]):
                            ok = False
                            break
                    if not ok:
                        break
                if not ok:
                    break
                k += 1
            d[y][x] = k
    return d


def rects(mask):
    """Greedy cover of a 16x16 boolean mask with rectangles (x0, y0, x1, y1), exclusive ends."""
    used = [[False] * 16 for _ in range(16)]
    out = []
    for y in range(16):
        x = 0
        while x < 16:
            if not mask[y][x] or used[y][x]:
                x += 1
                continue
            x1 = x
            while x1 < 16 and mask[y][x1] and not used[y][x1]:
                x1 += 1
            y1 = y + 1
            while y1 < 16 and all(mask[y1][i] and not used[y1][i] for i in range(x, x1)):
                y1 += 1
            for yy in range(y, y1):
                for xx in range(x, x1):
                    used[yy][xx] = True
            out.append((x, y, x1, y1))
            x = x1
    return out


def extrude(tex, grid, profile='puff', thickness=1.0, step=0.75, levels=3, z=8.0, tint=None, sides=True,
            region=None):
    """Elements for one sprite layer. tex: the model's texture key. grid: alpha_grid(). Half-thickness of a pixel at
    depth level L is thickness/2 + step*(L-1) ('flat' ignores step). region: optional mask to limit which pixels
    are used. z: the plane the sprite is centred on."""
    if region:
        grid = [[grid[y][x] and region[y][x] for x in range(16)] for y in range(16)]
    lv = depth_levels(grid, levels if profile == 'puff' else 1)
    top = max([max(r) for r in lv] + [0])
    els = []
    for L in range(1, top + 1):
        mask = [[lv[y][x] >= L for x in range(16)] for y in range(16)]
        h = thickness / 2 + (step * (L - 1) if profile == 'puff' else 0)
        for x0, y0, x1, y1 in rects(mask):
            f = {
                'south': mc.face(tex, (x0, y0, x1, y1), tint=tint),
                'north': mc.face(tex, (x1, y0, x0, y1), tint=tint),
            }
            if sides:
                f['up'] = mc.face(tex, (x0, y0, x1, y0 + 1), tint=tint)
                f['down'] = mc.face(tex, (x0, y1 - 1, x1, y1), tint=tint)
                f['east'] = mc.face(tex, (x1 - 1, y0, x1, y1), tint=tint)
                f['west'] = mc.face(tex, (x0, y0, x0 + 1, y1), tint=tint)
            els.append(mc.box((x0, 16 - y1, z - h), (x1, 16 - y0, z + h), f))
    return els


def sprite_model(texture_id, path, profile='puff', display=None, **kw):
    """A whole model for one sprite: the common case."""
    els = extrude('layer0', alpha_grid(path), profile=profile, **kw)
    return mc.model({'layer0': texture_id}, els, display=display)
