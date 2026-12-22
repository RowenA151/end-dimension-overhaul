"""The Drift Crystal: a star-gold gem floating over a cradle of Shelf Crystal stubs, with loose shards circling it while its
field works (client/DriftCrystalRenderer turns them). Without power the gem lies dull in the cradle. Nothing else in the
End has its shape or colour, so it can't be taken for a Shelf Crystal Cluster (Rowen, 2026-12-22).
Writes its textures, models and block state. Run from the repo root: python3 scripts/drift-crystal.py
"""
import itertools
import json
import os

from texture_kit import art, canvas, clumps, put, ramp, save

ROOT = 'src/main/resources/assets/endoverhaul/'
GEM = ['ae8420', 'e4ba38', 'fcdc5e', 'fff09c', 'fffdea']
DULL = ['5e5648', '776c56', '8f836a', 'a59a80', 'bab096']
ICE = ['4d8791', '69a3ad', '93c7ce', 'c2e8ec', 'ffffff']


def gem_texture(c, name):
    """Facets meeting on the middle line: lit on the left, shaded on the right, brighter toward the top."""
    im = canvas()
    for y in range(16):
        for x in range(16):
            i = 3 if x < 8 else 1
            if x in (7,) or (x < 8 and (x + y) % 11 == 0):
                i = 4
            elif y > 10 or (x >= 8 and (x - y) % 9 == 0):
                i -= 1
            elif x >= 8 and y < 6:
                i += 1
            put(im, x, y, c[i])
    save(im, name)


def ice_texture():
    im = ramp(clumps('drift-ice', 30, (0.9, 1.6), 2.4, 1.57), ICE[:4], [16, 34, 34, 16])
    for y in range(16):
        put(im, 0, y, ICE[4])
        put(im, 8, y, ICE[4])
    save(im, 'block/drift_crystal_shard')


FACES = ('north', 'south', 'east', 'west', 'up', 'down')


def box(a, b, tex, uv, turn=None, light=None):
    e = {'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b]}
    if turn:
        e['rotation'] = {'origin': turn[0], 'axis': turn[1], 'angle': turn[2]}
    e['faces'] = {f: {'uv': uv[f] if isinstance(uv, dict) else uv, 'texture': tex} for f in FACES}
    if light:
        e['neoforge_data'] = {'block_light': light, 'sky_light': light}
        e['shade'] = True
    return e


# (width, bottom, top) of the gem's steps, counted from its lower tip
STEPS = [(1.5, 0, 1.5), (3.6, 1.5, 3.2), (5.8, 3.2, 7.8), (3.6, 7.8, 9.3), (1.5, 9.3, 10.6)]


def gem(y0, light):
    out = []
    for w, a, b in STEPS:
        side = [8 - w / 2, 11 - b, 8 + w / 2, 11 - a]
        cap = [8 - w / 2, 2, 8, 2 + w / 2]
        uv = {f: side for f in FACES} | {'up': cap, 'down': [9, 12, 9 + w / 2, 12 + w / 2]}
        out.append(box((8 - w / 2, y0 + a, 8 - w / 2), (8 + w / 2, y0 + b, 8 + w / 2), '#gem', uv, light=light))
        n = w * 0.92  # a second one turned an eighth, a little slimmer and lower so no faces share a plane: eight sides
        out.append(box((8 - n / 2, y0 + a + 0.08, 8 - n / 2), (8 + n / 2, y0 + b - 0.08, 8 + n / 2), '#gem', uv, ([8, 8, 8], 'y', 45), light))
    return out


def shard(x, z, w, h, turn, y=0, light=None, k=0):
    side = [k, 1, k + w, 1 + h]
    uv = {f: side for f in FACES} | {'up': [k + 1, 0, k + 1 + w, w], 'down': [k + 1, 12, k + 1 + w, 12 + w]}
    return box((x - w / 2, y, z - w / 2), (x + w / 2, y + h, z + w / 2), '#ice', uv, turn, light)


def cradle():
    """Four stubs leaning out from a flat foot."""
    out = [box((5, 0, 5), (11, 1, 11), '#ice', [2, 2, 8, 8])]
    for x, z, axis, angle, h in ((4.6, 8, 'z', 22.5, 4.5), (11.4, 8, 'z', -22.5, 4), (8, 4.6, 'x', -22.5, 4), (8, 11.4, 'x', 22.5, 4.5)):
        out.append(shard(x, z, 2, h, ([x, 0, z], axis, angle)))
    for x, z, h in ((5.6, 5.6, 2), (10.4, 10.4, 2.5), (10.4, 5.6, 1.5), (5.6, 10.4, 1.5)):
        out.append(shard(x, z, 1.5, h, None, k=8))
    return out


def ring():
    """The loose shards, as they stand at one moment of their turn."""
    return [shard(8, 1.6, 1.5, 3.2, ([8, 9.5, 1.6], 'z', 22.5), 8, 15), shard(14, 11.2, 1.5, 2.6, ([14, 9, 11.2], 'x', 22.5), 9.4, 15, 8),
            shard(2.2, 11.4, 1.5, 2.2, ([2.2, 9, 11.4], 'x', -22.5), 7.4, 15)]


def model(name, elements, tex, **more):
    m = {'parent': 'minecraft:block/block', 'ambientocclusion': False,
         'textures': {'gem': 'endoverhaul:block/' + tex, 'ice': 'endoverhaul:block/drift_crystal_shard', 'particle': 'endoverhaul:block/' + tex}, 'elements': elements}
    write('models/block/' + name, m | more)


def write(path, data):
    with open(os.path.join(ROOT, path + '.json'), 'w') as f:
        json.dump(data, f, separators=(',', ':'))
        f.write('\n')


TURN = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180}, 'west': {'x': 90, 'y': 270}, 'east': {'x': 90, 'y': 90}}
ICON = ['.......w........', '......wlh.......', '......wlm.......', '.i...wllmd...i..', 'iIo..wllmd..iIo.', '.o..wlllmmd..o..',
        '....wlllmmd.....', '....llllmmd.....', '....OllmmdO.....', '.....OlmdO...i..', '..i..OlmdO..iIo.', '.iIo..OdO....o..',
        '..o.i..O..i.....', '..iIIo.i.iIIo...', '..oIIIoIoIIIo...', '...oooooooooo...']


def main():
    gem_texture(GEM, 'block/drift_crystal')
    gem_texture(DULL, 'block/drift_crystal_still')
    ice_texture()
    model('drift_crystal', gem(5.3, 15) + cradle(), 'drift_crystal')
    model('drift_crystal_still', gem(1, None) + cradle(), 'drift_crystal_still')
    model('drift_crystal_ring', ring(), 'drift_crystal')
    variants = {}
    for facing, natural, powered, fueled, heart in itertools.product(TURN, *[('false', 'true')] * 4):
        works = powered == 'false' and 'true' in (natural, fueled, heart)
        variants['facing=%s,fueled=%s,heart=%s,natural=%s,powered=%s' % (facing, fueled, heart, natural, powered)] = \
            {'model': 'endoverhaul:block/drift_crystal' + ('' if works else '_still')} | TURN[facing]
    write('blockstates/drift_crystal', {'variants': variants})
    icon = {'w': GEM[4], 'h': GEM[4], 'l': GEM[3], 'm': GEM[2], 'd': GEM[1], 'O': GEM[0], 'i': ICE[4], 'I': ICE[2], 'o': ICE[0]}
    save(art(canvas(), ICON, icon), 'item/drift_crystal')
    write('models/item/drift_crystal', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'endoverhaul:item/drift_crystal'}})


if __name__ == '__main__':
    main()
