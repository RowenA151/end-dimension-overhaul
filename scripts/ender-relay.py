"""The Ender Relay: a glass tank in an obsidian frame. What the store holds stands in it as light, with an Eye of Ender riding
on top, so its fill reads at a glance (Rowen, 2026-12-22: "indicate fullness per client"). The frame is the block model;
client/EnderRelayRenderer draws the light, the eye and the four corner lamps for whoever is looking.
Writes its textures, models and block states. Run from the repo root: python3 scripts/ender-relay.py
"""
import json
import math

from texture_kit import art, canvas, clumps, put, ramp, save

ROOT = 'src/main/resources/assets/endoverhaul/'
STONE = ['06030b', '100c1c', '1c1530', '271e3d', '3b2754']
EDGE, EDGE_DARK = '4a3868', '130e20'
INLAY = ['0c2f30', '17605c', '2eaa94']
OWN = ['0c4a52', '13767a', '1fa9a2', '3fe6d2', 'b4fff4']
SHARED = ['3a1a63', '5c2d96', '8146c8', 'b07cf0', 'ecd6ff']
FRAMES = 8


def side():
    """Laid out as the frame stands: collar (rows 0 to 2), posts, foot (rows 13 to 15)."""
    im = ramp(clumps('relay frame', 40, (0.9, 1.9)), STONE, [18, 30, 28, 18, 6])
    for y0, y1 in ((0, 2), (13, 15)):
        for x in range(16):
            put(im, x, y0, EDGE)
            put(im, x, y1, EDGE_DARK)
        for y in range(y0, y1 + 1):
            put(im, 0, y, EDGE)
            put(im, 15, y, EDGE_DARK)
    for x in range(3, 13):  # a dim inlay round the foot
        put(im, x, 14, INLAY[1 if x % 3 else 2])
    for y in range(3, 13):
        for x in (1, 12):
            put(im, x, y, EDGE)
        for x in (3, 14):
            put(im, x, y, EDGE_DARK)
    save(im, 'block/ender_relay_side')


def top():
    im = ramp(clumps('relay top', 40, (0.9, 1.9)), STONE, [16, 28, 30, 20, 6])
    for i in range(16):
        put(im, i, 0, EDGE)
        put(im, 0, i, EDGE)
        put(im, i, 15, EDGE_DARK)
        put(im, 15, i, EDGE_DARK)
    for i in range(3, 13):  # the mouth's rim
        for a, b in ((i, 3), (i, 12), (3, i), (12, i)):
            put(im, a, b, INLAY[2 if i in (3, 12, 7, 8) else 1])
    for y in range(4, 12):  # seen down the well: the tank's floor
        for x in range(4, 12):
            ring = max(abs(x - 7.5), abs(y - 7.5))
            put(im, x, y, INLAY[0] if ring == 3.5 else STONE[1] if ring > 1 else INLAY[0])
    save(im, 'block/ender_relay_top')


def glass():
    im = canvas()
    for x, y in ((5, 5), (6, 5), (5, 6), (10, 9), (9, 10), (10, 10)):
        put(im, x, y, '4c8f94')
    for i in range(4, 12):
        put(im, i, 3, INLAY[1])
        put(im, i, 12, INLAY[0])
    save(im, 'block/ender_relay_glass')


def fill(name, c):
    """The stored light, drifting slowly: every frame tiles, and the last runs into the first."""
    im = canvas(16, 16 * FRAMES)
    for f in range(FRAMES):
        t = 2 * math.pi * f / FRAMES
        for y in range(16):
            for x in range(16):
                a, b = 2 * math.pi * x / 16, 2 * math.pi * y / 16
                v = math.sin(a + 1.6 * math.sin(b + t)) + math.sin(2 * b - a + t) + 0.6 * math.sin(3 * a + b - t)
                put(im, x, 16 * f + y, c[1 if v < -1.1 else 2 if v < 0.45 else 3 if v < 1.9 else 4])
    save(im, name)
    with open(f'{ROOT}textures/{name}.png.mcmeta', 'w', newline='\n') as out:
        json.dump({'animation': {'frametime': 5, 'interpolate': True}}, out, indent=2)
        out.write('\n')


def eye():
    """One sheet of 5x5 faces: gaze (row 0) and back (row 5) of the eye for an own store, a shared one and a full one; row 10: shut, its back, a corner lamp lit and out."""
    im = canvas()
    looks = [('0c4a40', '1c8a72', '46d6a8', 'c9ffe2'), ('351a5c', '6a35ac', 'b07cf0', 'f3e4ff'), ('8a6420', 'd09c34', 'f8d868', 'fffbe0')]
    for i, (dark, mid, lit, hot) in enumerate(looks):
        key = {'d': dark, 'm': mid, 'l': lit, 'h': hot, 'p': '05040a'}
        art(im, ['dmmmd', 'mlplm', 'mhphm', 'mlplm', 'dmmmd'], key, 5 * i, 0)
        art(im, ['dmmmd', 'mmlmm', 'mlmmm', 'mmmdm', 'dmmmd'], key, 5 * i, 5)
    shut = {'d': '14201f', 'm': '22403c', 'l': '356058', 'p': '05040a'}
    art(im, ['dmmmd', 'mlllm', 'ppppp', 'mmmmm', 'dmmmd'], shut, 0, 10)
    art(im, ['dmmmd', 'mmlmm', 'mlmmm', 'mmmdm', 'dmmmd'], shut, 5, 10)
    # a corner lamp in grey (the renderer tints it), and one that is out
    art(im, ['hhl', 'hlm', 'lmm'], {'h': 'ffffff', 'l': 'dcdcdc', 'm': 'b0b0b0'}, 10, 10)
    art(im, ['llm', 'lmd', 'mdd'], {'l': '2c4a4c', 'm': '1c3236', 'd': '122226'}, 13, 10)
    save(im, 'block/ender_relay_eye')


FACES = ('north', 'south', 'east', 'west', 'up', 'down')


def box(a, b, faces=FACES, tex='#side', caps='#top', uv=None):
    e = {'from': list(a), 'to': list(b), 'faces': {}}
    for f in faces:
        face = {'texture': caps if f in ('up', 'down') else tex}
        if uv:
            face['uv'] = uv[f] if isinstance(uv, dict) else uv
        e['faces'][f] = face
        for g, axis, end in (('down', 1, 0), ('up', 1, 16), ('north', 2, 0), ('south', 2, 16), ('west', 0, 0), ('east', 0, 16)):
            if f == g and (a if end == 0 else b)[axis] == end:
                face['cullface'] = f
    return e


def frame():
    sides = ('north', 'south', 'east', 'west')
    out = [box((0, 0, 0), (16, 3, 16))]
    for x in (1, 12):
        for z in (1, 12):
            out.append(box((x, 3, z), (x + 3, 13, z + 3), sides))
    out += [box((0, 13, 0), (16, 16, 4)), box((0, 13, 12), (16, 16, 16)),
            box((0, 13, 4), (4, 16, 12), ('east', 'west', 'up', 'down')), box((12, 13, 4), (16, 16, 12), ('east', 'west', 'up', 'down'))]
    for f, a, b in (('north', (4, 3, 2.5), (12, 13, 2.5)), ('south', (4, 3, 13.5), (12, 13, 13.5)),
                    ('west', (2.5, 3, 4), (2.5, 13, 12)), ('east', (13.5, 3, 4), (13.5, 13, 12))):
        out.append(box(a, b, (f,), '#glass'))
    # the clasp on the front, as on an ender chest
    out.append(box((6.5, 13, -0.6), (9.5, 15, 0), ('north', 'east', 'west', 'up', 'down'), '#eye', '#eye',
                   {'north': [1, 6, 4, 8], 'up': [1, 5, 4, 6], 'down': [1, 9, 4, 10], 'east': [0, 6, 1, 8], 'west': [0, 6, 1, 8]}))
    return out


def write(path, data):
    with open(ROOT + path, 'w', newline='\n') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def models():
    t = 'endoverhaul:block/ender_relay_'
    textures = {k: t + k for k in ('side', 'top', 'glass', 'eye')} | {'particle': t + 'side'}
    write('models/block/ender_relay.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': textures, 'elements': frame()})
    # In the hand and the pack it shows a store half full
    light = {'block_light': 15, 'sky_light': 15}
    glow = [box((4.2, 3, 4.2), (11.8, 9, 11.8), ('north', 'south', 'east', 'west', 'up'), '#fill', '#fill',
                {f: [4, 7, 12, 13] for f in FACES} | {'up': [4, 4, 12, 12]}),
            box((5.5, 7, 5.5), (10.5, 12, 10.5), tex='#eye', caps='#eye', uv={f: [0, 5, 5, 10] for f in FACES} | {'north': [0, 0, 5, 5], 'up': [0, 0, 5, 5]})]
    for e in glow:
        e['neoforge_data'] = light
    write('models/item/ender_relay.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': textures | {'fill': t + 'fill'},
                                           'elements': frame() + glow})
    write('models/item/crafted_ender_relay.json', {'parent': 'endoverhaul:item/ender_relay'})


if __name__ == '__main__':
    side()
    top()
    glass()
    fill('block/ender_relay_fill', OWN)
    fill('block/ender_relay_fill_shared', SHARED)
    eye()
    models()
