#!/usr/bin/env python3
"""The Shell Lift and the Shulker Bullet: textures, block and item models, block states (needs pillow).

The lift's two shells swing open in four steps of 22.5 degrees, a block state each (shell/ShellLiftBlock.STAGE), so nothing
has to be drawn every frame. Run it, then look: scripts/tour.sh shells.
  python3 scripts/shulker-shells.py
"""
import json, math, os, random
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul')
DARK, DEEP, MID, LIGHT, PALE = (0x4A, 0x2E, 0x4C), (0x6B, 0x47, 0x6C), (0x8E, 0x61, 0x8E), (0xB4, 0x87, 0xB4), (0xE0, 0xC9, 0xE4)
PEARL, LILAC = (0xF4, 0xF0, 0xFF), (0xB4, 0x92, 0xF4)
GLOW = {'block_light': 15, 'sky_light': 15}
S = 64
atlas = Image.new('RGBA', (S, S))
_x = _y = _row = 0
rng = random.Random(5)
GRAIN = [[rng.uniform(-1, 1) for _ in range(16)] for _ in range(16)]


def mix(a, b, t):
    t = max(0, min(1, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def rgba(c, k=0.0, a=255):
    return tuple(max(0, min(255, round(v + k))) for v in c) + (a,)


def alloc(w, h, paint):
    """A new patch of the sheet, paint(x, y) -> rgba. Returns its uv."""
    global _x, _y, _row
    if _x + w > S:
        _x, _y, _row = 0, _y + _row, 0
    assert _y + h <= S, 'the sheet is full'
    for i in range(w):
        for j in range(h):
            atlas.putpixel((_x + i, _y + j), paint(i, j))
    k = 16 / S
    uv = [_x * k, _y * k, (_x + w) * k, (_y + h) * k]
    _x, _row = _x + w, max(_row, h)
    return uv


def outer(a, z):
    """The back of a shell, a pixels from its hinge (0 to 7), z along it: ridges that grew out from the hinge, a pale lip."""
    if a == 7:
        return rgba(PALE, 6 * GRAIN[z][a])
    d = a + 0.09 * (z - 7.5) ** 2 * 0.8  # each ridge an arc round the hinge
    ridge = math.floor(d) % 3
    c = (mix(MID, LIGHT, 0.8), MID, mix(DEEP, MID, 0.35))[ridge]
    if z in (0, 15):
        c = mix(c, DARK, 0.45)
    return rgba(c, 3 * GRAIN[z][a])


def inner(a, z):
    """The inside of a shell: mother of pearl."""
    if a == 7 or z in (0, 15):
        return rgba(mix(PALE, LIGHT, 0.25))
    d = math.hypot(a + 1.5, (z - 7.5) * 0.72)
    return rgba(mix(mix(PEARL, LILAC, 0.18), LILAC, 0.55 if d % 3.4 < 1 else 0.12 + 0.05 * abs(z - 7.5)))


def side(x, y):
    """The body: a lid's shadow, a band of upright ribs, a lip, a heavy foot."""
    if y == 0:
        return rgba(DARK)
    if y in (1, 7):
        return rgba(mix(LIGHT, PALE, 0.35 if y == 1 else 0.0), 5 * GRAIN[y][x])
    if y == 8:
        return rgba(DARK, 6)
    rib = x % 4
    c = LIGHT if rib == 0 else MID if rib < 3 else DEEP
    if y > 8:
        c = mix(c, DEEP, 0.55)
        if y == 12:
            c = mix(c, DARK, 0.6)
    if x in (0, 15):
        c = mix(c, LIGHT, 0.4)
    return rgba(c, 6 * GRAIN[y][x])


def bed(x, y):
    """What it sits on, seen once it is open: light that deepens toward the rim."""
    d = max(abs(x - 7.5), abs(y - 7.5))
    if d > 7:
        return rgba(DEEP)
    return rgba(mix(PEARL, LILAC, (math.hypot(x - 7.5, y - 7.5) - 2) / 6), 0 if (x + y) % 5 else -12)


UP_L, UP_R = alloc(8, 16, lambda x, y: outer(x, y)), alloc(8, 16, lambda x, y: outer(7 - x, y))
DOWN_L, DOWN_R = alloc(8, 16, lambda x, y: inner(x, y)), alloc(8, 16, lambda x, y: inner(7 - x, y))
BACK, FRONT = alloc(16, 8, lambda x, y: outer(7 - y, x)), alloc(16, 8, lambda x, y: inner(7 - y, x))
BOX, BED = alloc(16, 13, side), alloc(16, 16, bed)
FOOT = alloc(16, 16, lambda x, y: rgba(DARK if x in (0, 15) or y in (0, 15) else mix(DARK, DEEP, 0.6), 6 * GRAIN[y][x]))
LIP = alloc(16, 3, lambda x, y: rgba([PALE, LIGHT, DEEP][y]))
END_L, END_R = alloc(8, 3, lambda x, y: rgba([LIGHT, MID, DEEP][y] if x < 7 else PALE)), alloc(8, 3, lambda x, y: rgba([LIGHT, MID, DEEP][y] if x else PALE))
SPINE = alloc(3, 8, lambda x, y: rgba([LIGHT, MID, DEEP][x] if y else PALE))
PEARL_UV = alloc(6, 6, lambda x, y: rgba(mix((255, 255, 255), LILAC, 0.0 if x + y < 5 else 0.3)))


def el(frm, to, faces, rot=None, glow=False):
    e = {'from': frm, 'to': to}
    if rot:
        e['rotation'] = {'origin': rot[0], 'axis': 'z', 'angle': rot[1]}
    e['faces'] = {k: {'uv': [round(v, 4) for v in uv], 'texture': '#c'} for k, uv in faces.items()}
    if glow:
        e['neoforge_data'] = GLOW
        e['shade'] = False
    return e


def leaves(stage):
    flat = lambda r: [
        el([0, 13, 0], [8, 16, 16], {'up': UP_L, 'down': DOWN_L, 'north': END_R, 'south': END_L, 'east': LIP, 'west': LIP}, ([0, 16, 8], r) if r else None),
        el([8, 13, 0], [16, 16, 16], {'up': UP_R, 'down': DOWN_R, 'north': END_L, 'south': END_R, 'west': LIP, 'east': LIP}, ([16, 16, 8], -r) if r else None)]
    if stage < 3:
        return flat(stage * 22.5)
    r = 0 if stage == 4 else -22.5
    return [el([0, 16, 0], [3, 24, 16], {'west': BACK, 'east': FRONT, 'north': SPINE, 'south': SPINE, 'up': [LIP[0], LIP[1], LIP[2], LIP[3]], 'down': LIP}, ([0, 16, 8], r) if r else None),
            el([13, 16, 0], [16, 24, 16], {'east': BACK, 'west': FRONT, 'north': SPINE, 'south': SPINE, 'up': LIP, 'down': LIP}, ([16, 16, 8], -r) if r else None)]


def lift(stage):
    body = el([0, 0, 0], [16, 13, 16], {'north': BOX, 'south': BOX, 'east': BOX, 'west': BOX, 'down': FOOT})
    for k, f in body['faces'].items():
        f['cullface'] = k
    out = [body]
    if stage:
        out += [el([0, 0, 0], [16, 13, 16], {'up': BED}, None, True),
                el([5, 13, 5], [11, 15, 11], {'up': PEARL_UV, 'north': PEARL_UV, 'south': PEARL_UV, 'east': PEARL_UV, 'west': PEARL_UV}, None, True)]
    if stage > 1:  # what the shells hinge on
        out += [el([x, 13, 0], [x + 3, 16, 16], {k: LIP for k in ('up', 'north', 'south', 'east', 'west')}) for x in (0, 13)]
    return out + leaves(stage)


def write(path, data):
    with open(os.path.join(ROOT, path), 'w') as f:
        json.dump(data, f, separators=(',', ':'))
        f.write('\n')


def bullet_icon():
    """A pearl in two halves of a shell, the light showing between them."""
    im = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            dx, dy = x - 7.5, y - 7.5
            d, across = math.hypot(dx, dy), (dx - dy) / math.sqrt(2)
            if d > 6.1:
                continue
            if abs(across) < 1.3:
                c = mix((255, 255, 255), LILAC, d / 9)
            else:
                lit = (-dx - dy) / 9
                c = mix(MID, PALE if lit > 0 else DARK, abs(lit) * 0.9)
                if abs(across) < 2.2:
                    c = mix(PALE, MID, 0.2 if lit > -0.2 else 0.5)
                elif d > 5.2:
                    c = mix(DARK, DEEP, 0.35 + max(0, lit))
                elif int(abs(across) * 1.3 + 0.4) % 2:
                    c = mix(c, DEEP, 0.4)
            im.putpixel((x, y), rgba(c))
    return im


def bullet_skin():
    """For vanilla's bullet model (three crossed slabs): light at the middle of each, shell at the rims."""
    im = Image.new('RGBA', (64, 32))
    for ox, oy, w, h, d in ((0, 0, 8, 8, 2), (0, 10, 2, 8, 8), (20, 0, 8, 2, 8)):
        for x0, y0, fw, fh in ((ox + d, oy, w, d), (ox + d + w, oy, w, d), (ox, oy + d, d, h), (ox + d, oy + d, w, h), (ox + d + w, oy + d, d, h), (ox + 2 * d + w, oy + d, w, h)):
            for i in range(fw):
                for j in range(fh):
                    r = max(abs(i + 0.5 - fw / 2) if fw > 2 else 0, abs(j + 0.5 - fh / 2) if fh > 2 else 0)
                    thin = min(fw, fh) <= 2
                    c = PALE if thin and r < 3 else LIGHT if thin else (255, 255, 255) if r < 1 else PEARL if r < 2 else mix(PEARL, LILAC, 0.8) if r < 3 else LIGHT if (i + j) % 3 else MID
                    im.putpixel((x0 + i, y0 + j), rgba(c))
    return im


def main():
    for s in range(5):
        write(f'models/block/shell_lift_{s}.json', {'parent': 'minecraft:block/block', 'textures': {'c': 'endoverhaul:block/shell_lift', 'particle': 'endoverhaul:block/shell_lift_dust'}, 'elements': lift(s)})
    write('blockstates/shell_lift.json', {'variants': {f'axis={a},stage={s}': {'model': f'endoverhaul:block/shell_lift_{s}', **({'y': 90} if a == 'x' else {})} for a in 'xz' for s in range(5)}})
    write('models/item/shell_lift.json', {'parent': 'endoverhaul:block/shell_lift_0'})
    write('models/item/shulker_bullet.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'endoverhaul:item/shulker_bullet'}})
    atlas.save(os.path.join(ROOT, 'textures/block/shell_lift.png'))
    dust = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            dust.putpixel((x, y), outer(x % 7, y))
    dust.save(os.path.join(ROOT, 'textures/block/shell_lift_dust.png'))
    bullet_icon().save(os.path.join(ROOT, 'textures/item/shulker_bullet.png'))
    bullet_skin().save(os.path.join(ROOT, 'textures/entity/projectiles/shulker_bullet.png'))


if __name__ == '__main__':
    main()
