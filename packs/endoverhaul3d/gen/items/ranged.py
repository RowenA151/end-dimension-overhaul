"""Ranged gear: the Chained Arrow and the slingshots."""
import copy
import math

import mc
from items.gear import bar, cbox, disp, px

def chain(points, tex, light, dark, z):
    """Links along a path, every other one on edge."""
    els, k = [], 0
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        n = max(1, round(math.hypot(x1 - x0, y1 - y0) / 1.25))
        for i in range(n):
            a, b = i / n, (i + 1) / n
            p, q = (x0 + (x1 - x0) * a, y0 + (y1 - y0) * a), (x0 + (x1 - x0) * b, y0 + (y1 - y0) * b)
            wide = k % 2 == 0
            els += bar(p, q, 0.95 if wide else 0.45, tex, light if wide else dark, z=z, depth=0.45 if wide else 0.95,
                       extra=0.12, round_=False)
            k += 1
    return els


def chained_arrow(ctx):
    """An iron-shod arrow, a length of chain wound on its shaft and hanging loose from it."""
    T = 'layer0'
    wood, wood2, dark = px(9, 6), px(10, 5), px(5, 11)
    iron, mid, deep, link = px(12, 3), px(11, 3), px(14, 3), px(8, 6)
    vane, vane2 = px(3, 11), px(4, 11)
    turn = ((8, 8, 8), 'z', -45)  # along y, then onto the sprite's diagonal

    def p(x, y0, y1, z, uv, uvs=None):
        return cbox((8 - x, 8 + y0, 8 - z), (8 + x, 8 + y1, 8 + z), T, uv, rotation=turn, uvs=uvs)

    els = [p(0.55, -7.6, 6.4, 0.55, wood, {'east': wood2, 'south': wood2}),
           p(0.8, 5.4, 6.8, 0.8, mid, {'down': deep}),                                  # socket
           p(1.5, 6.8, 8.0, 0.6, iron, {'east': mid, 'down': deep}), p(0.55, 6.8, 8.0, 1.45, iron, {'north': mid, 'down': deep}),
           p(0.95, 8.0, 9.2, 0.5, iron, {'east': mid}), p(0.45, 8.0, 9.2, 0.9, iron, {'north': mid}),
           p(0.4, 9.2, 10.2, 0.4, iron),
           p(0.7, -8.4, -7.6, 0.7, dark)]                                                # nock
    els += [p(2.0, -7.2, -4.4, 0.18, vane, {'north': vane2}), p(0.18, -7.2, -4.4, 2.0, vane, {'east': vane2}),
            p(1.3, -4.4, -3.5, 0.18, vane2), p(0.18, -4.4, -3.5, 1.3, vane2)]
    for i, y in enumerate((-2.4, -1.0, 0.4, 1.8, 3.2)):  # the chain's turns round the shaft
        wide = i % 2 == 0
        els.append(p(0.95 if wide else 0.75, y, y + 0.7, 0.75 if wide else 0.95, link if wide else mid, {'down': deep}))
    els += chain([(8.0, 6.9), (11.3, 3.6), (12.8, 0.0)], T, iron, link, 8.8)
    els.append(cbox((12.0, -0.9, 8.2), (13.7, 0.3, 9.4), T, mid, uvs={'south': iron, 'up': iron}))  # its last ring
    return mc.model({T: ctx.layer0}, els, display=disp(mc.DISPLAY_ITEM, gui={
        'rotation': [22, -32, 0], 'translation': [-0.3, 0.7, 0], 'scale': [0.84, 0.84, 0.84]}))


def slingshot(ctx):
    """The mod's own hand model (scripts/slingshot.py), shown in the inventory, on the ground and in frames too."""
    base = ctx.original['base']
    slots = {'gui': {'rotation': [18, -28, 0], 'translation': [0, 0.2, 0], 'scale': [0.94, 0.94, 0.94]},
             'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.6, 0.6, 0.6]},
             'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
             'head': mc.DISPLAY_ITEM['head']}
    return mc.model(base['textures'], copy.deepcopy(base['elements']), display={**slots, **base['display']})


MODELS = {
    'chained_arrow': chained_arrow,
}
for sling in ('slingshot', 'pith_slingshot'):
    MODELS[sling] = slingshot
    MODELS.update({f'sling/{sling}_{s}': slingshot for s in ('loaded', 'pull0', 'pull1', 'pull2')})
