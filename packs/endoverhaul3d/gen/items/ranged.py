"""Ranged gear: the Chain Crossbow in every state, the Chained Arrow and the slingshots."""
import copy
import math

import mc
from items.gear import bar, cbox, disp, px

# Vanilla's item/crossbow holds it flat, its top (south here) up.
DISPLAY_CROSSBOW = disp(
    mc.DISPLAY_ITEM,
    gui={'rotation': [22, -32, 0], 'translation': [-0.6, 0.9, 0], 'scale': [0.82, 0.82, 0.82]},
    thirdperson_righthand={'rotation': [-90, 0, -60], 'translation': [2, 0.1, -3], 'scale': [0.9, 0.9, 0.9]},
    thirdperson_lefthand={'rotation': [-90, 0, 30], 'translation': [2, 0.1, -3], 'scale': [0.9, 0.9, 0.9]},
    firstperson_righthand={'rotation': [-90, 0, -55], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    firstperson_lefthand={'rotation': [-90, 0, 35], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]})

STANDBY = 'endoverhaul:item/chain_crossbow_standby'
# The crossbow is laid out with its nose up (y) and its limbs along x, both from the middle, then turned 45 degrees
# into the sprite's diagonal.
TURN = ((8, 8, 8), 'z', 45)
TIP = (7.6, 0.8)  # where the chain hangs from a limb


def at(x, y):
    s = math.sqrt(0.5)
    return 8 + (x - y) * s, 8 + (x + y) * s


def part(x0, y0, x1, y1, z0, z1, tex, uv, uvs=None):
    return cbox((8 + x0, 8 + y0, z0), (8 + x1, 8 + y1, z1), tex, uv, rotation=TURN, uvs=uvs)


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


def string(steps):
    """The chain from both limb tips to the middle; steps: (across, slope) from the tip in, slopes a model can turn to."""
    out = []
    for side in (-1, 1):
        x, y = TIP
        pts = [(x, y)]
        for across, angle in steps:
            x, y = x - across, y - across * math.tan(math.radians(angle))
            pts.append((x, y))
        out.append([at(side * a, b) for a, b in pts])
    return out


STRINGS = {'rest': [(7.6, 0)], 'pull0': [(7.6, 22.5)], 'pull1': [(3.8, 22.5), (3.8, 45)], 'drawn': [(7.6, 45)]}


def crossbow(state, load=None):
    def build(ctx):
        T = 'layer0'
        wood, pale, dark, black, nose = px(8, 6), px(7, 6), px(11, 10), px(9, 12), px(5, 4)
        iron, iron2, light, deep = px(8, 2), px(3, 7), px(3, 2), px(8, 3)
        top = {'south': pale, 'north': dark, 'down': dark}
        els = [
            part(-1.25, -5.2, 1.25, 5.4, 7.0, 8.9, T, wood, top),                     # tiller
            part(-0.95, 5.4, 0.95, 6.5, 7.2, 8.7, T, nose),                           # its nose
            part(-1.0, -7.4, 1.0, -5.2, 6.8, 8.6, T, dark, {'south': wood}),          # wrist
            part(-1.45, -9.9, 1.45, -7.4, 6.2, 8.8, T, wood, {'south': dark, 'down': black}),  # butt
            part(-1.6, -10.4, 1.6, -9.7, 6.0, 9.0, T, black),                         # butt plate
            part(-1.5, 3.9, 1.5, 5.0, 6.7, 9.2, T, iron, {'south': light, 'north': deep}),     # iron that holds the limbs
            part(-1.45, -4.6, 1.45, -3.5, 6.8, 9.1, T, iron, {'north': deep}),        # lock
            part(-0.6, -6.6, 0.6, -5.4, 8.6, 9.5, T, light, {'south': iron}),         # catch
            part(-0.35, -6.4, 0.35, -3.6, 5.3, 5.9, T, iron2),                        # trigger bar
            part(-0.35, -4.2, 0.35, -3.6, 5.9, 7.0, T, iron2),
        ]
        for x in (-1.25, 0.75):  # rails either side of the groove
            els.append(part(x, -5.0, x + 0.5, 5.2, 8.9, 9.3, T, dark, {'south': wood}))
        faces = {'south': light, 'north': deep}
        for s in (-1, 1):
            els += bar(at(s * 0.6, 5.6), at(s * 4.4, 4.03), 1.7, T, iron, z=8.0, depth=1.7, extra=0.3, round_=False, uvs=faces)
            els += bar(at(s * 4.4, 4.03), at(s * 7.6, 0.83), 1.3, T, iron, z=8.03, depth=1.4, extra=0.35, round_=False, uvs=faces)
            x, y = at(s * TIP[0], TIP[1])
            els.append(cbox((x - 0.75, y - 0.75, 7.2), (x + 0.75, y + 0.75, 9.9), T, iron2))  # stud the chain hangs from
        for path in string(STRINGS[state]):
            els += chain(path, T, light, iron, 9.45)
        tex = {T: STANDBY, 'particle': STANDBY}
        if load == 'arrow':
            tex['load'] = ctx.layer0
            shaft, shaft2, tip, tip2 = px(7, 6), px(8, 8), px(2, 2), px(3, 4)
            els += [part(-0.4, -5.6, 0.4, 7.0, 9.5, 10.3, 'load', shaft, {'west': shaft2, 'east': shaft2}),
                    part(-0.95, 6.6, 0.95, 7.9, 9.3, 10.5, 'load', tip, {'down': tip2, 'east': tip2}),
                    part(-0.5, 7.9, 0.5, 8.9, 9.5, 10.3, 'load', tip),
                    part(-1.2, -5.4, 1.2, -3.2, 9.75, 10.05, 'load', tip), part(-0.15, -5.4, 0.15, -3.2, 9.3, 11.1, 'load', tip)]
        elif load == 'firework':
            tex['load'] = ctx.layer0
            red, red2, white, blue, stick = px(0, 0), px(0, 1), px(5, 3), px(3, 2), px(2, 1)
            els += [part(-0.35, -5.6, 0.35, 2.4, 9.5, 10.2, 'load', px(10, 9)),
                    part(-1.3, 2.2, 1.3, 3.6, 9.4, 12.0, 'load', red, {'east': red2, 'north': red2}),
                    part(-1.3, 3.6, 1.3, 5.0, 9.4, 12.0, 'load', white, {'east': blue, 'north': blue}),
                    part(-1.3, 5.0, 1.3, 7.2, 9.4, 12.0, 'load', red, {'east': red2, 'north': red2}),
                    part(-1.7, 7.2, 1.7, 8.0, 9.0, 12.4, 'load', stick),
                    part(-1.0, 8.0, 1.0, 9.0, 9.7, 11.7, 'load', red), part(-0.5, 9.0, 0.5, 9.8, 10.2, 11.2, 'load', red2)]
        return mc.model(tex, els, display=DISPLAY_CROSSBOW)
    return build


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
    'chain_crossbow': crossbow('rest'),
    'chain_crossbow_pulling_0': crossbow('pull0'),
    'chain_crossbow_pulling_1': crossbow('pull1'),
    'chain_crossbow_pulling_2': crossbow('drawn'),
    'chain_crossbow_arrow': crossbow('drawn', 'arrow'),
    'chain_crossbow_firework': crossbow('drawn', 'firework'),
    'chained_arrow': chained_arrow,
}
for sling in ('slingshot', 'pith_slingshot'):
    MODELS[sling] = slingshot
    MODELS.update({f'sling/{sling}_{s}': slingshot for s in ('loaded', 'pull0', 'pull1', 'pull2')})
