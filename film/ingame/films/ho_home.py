"""A home in the End: a house by an edge with a Void Anchor, a garden on Living Loam and a Ward Lantern (seed 20261214). Its setup builds the house."""
from studio import Film, LOOKS
X, Y, Z = -5892, 58, -1036
END = 'execute in minecraft:the_end run '
M, E = 'minecraft:', 'endoverhaul:'


def put(x, y, z, block): return f'{END}setblock {X + x} {Y + y} {Z + z} {block}'
def fill(a, b, block): return f'{END}fill {X + a[0]} {Y + a[1]} {Z + a[2]} {X + b[0]} {Y + b[1]} {Z + b[2]} {block}'
def at(x, y, z): return X + x, Y + y, Z + z
def spark(x, y, z): return f'{END}particle endoverhaul:void_spark {X + x + .5} {Y + y} {Z + z + .5} .3 .8 .3 .05 40 force'
def sound(name, x, y, z): return f'{END}playsound endoverhaul:block.{name} block @a {X + x} {Y + y} {Z + z} 1'


def house():
    """Seven by seven under a gable, its door to the edge."""
    c = [fill((-15, 0, -7), (-7, 9, 1), M + 'air'), fill((-14, -1, -6), (-8, -1, 0), E + 'chorus_planks'), fill((-14, 0, -6), (-8, 2, 0), M + 'end_stone_bricks hollow'),
         fill((-13, 0, -5), (-9, 3, -1), M + 'air'), fill((-14, 3, -6), (-8, 3, 0), E + 'chorus_planks outline')]
    c += [fill((x, 0, z), (x, 3, z), E + 'polished_void_slate') for x in (-14, -8) for z in (-6, 0)]
    for i in range(4):  # the roof, a step in for each step up
        c += [fill((x, 3 + i, -6 + i), (x, 3 + i, -i), E + 'chorus_planks') for x in (-14, -8)] if i else []
        c += [fill((-15, 3 + i, -7 + i), (-7, 3 + i, -7 + i), E + 'void_slate_tile_stairs[facing=south]'), fill((-15, 3 + i, 1 - i), (-7, 3 + i, 1 - i), E + 'void_slate_tile_stairs[facing=north]')]
    c += [fill((-15, 7, -3), (-7, 7, -3), E + 'void_slate_tile_slab'), put(-11, 1, -3, M + 'light[level=14]')]
    c += [put(-11, 0, 0, E + 'chorus_door[facing=north,half=lower]'), put(-11, 1, 0, E + 'chorus_door[facing=north,half=upper]')]
    c += [put(x, 1, 0, M + 'glass') for x in (-13, -9)] + [fill((-8, 1, -4), (-8, 1, -2), M + 'glass')]
    return c


LOAM = {-5: (0, 3), -4: (-1, 4), -3: (-3, 5), -2: (-3, 5), -1: (-4, 5), 0: (-3, 4), 1: (-2, 4), 2: (-2, 2), 3: (0, 2)}  # a patch as it spreads, by rows
def garden():
    c = [put(1, 2, -1, M + 'light[level=15]')] + [fill((a, -1, z), (b, -1, z), E + 'living_loam') for z, (a, b) in LOAM.items()]
    # an oak at its far corner
    c += [fill((2, 3, -7), (6, 4, -3), M + 'oak_leaves[persistent=true]'), fill((3, 5, -6), (5, 5, -4), M + 'oak_leaves[persistent=true]'), put(4, 6, -5, M + 'oak_leaves[persistent=true]')]
    c += [put(x, y, z, M + 'air') for x, y, z in ((2, 4, -7), (6, 4, -3), (6, 3, -7), (2, 4, -3), (3, 5, -6))]
    return c + [put(4, -1, -5, E + 'living_loam'), fill((4, 0, -5), (4, 4, -5), M + 'oak_log')]


def crops(wheat=7): return [(-1.1, fill((-1, 0, -3), (0, 0, 1), f'{M}wheat[age={wheat}]' if wheat else M + 'air')), (-1.1, fill((2, 0, -2), (2, 0, 1), M + 'carrots[age=7]')), (-1.1, fill((3, 0, -2), (3, 0, 1), M + 'potatoes[age=7]'))]
def lamp(hung=True, lever=False): return [(-1.1, put(-5, 2, 4, M + ('lever[face=wall,facing=south]' if lever else 'air'))), (-1.1, put(-5, 1, 3, E + 'ward_lantern[hanging=true]' if hung else M + 'air'))]
def anchor(pearls): return (-1.1, put(-8, -1, 11, f'{E}void_anchor[charges={pearls}]'))


BUILD = [fill((-20, -2, -20), (12, 0, 16), f'{M}{b} replace {M}{a}') for a, b in (('sculk', 'end_stone'), ('sculk_vein', 'air'), ('obsidian', 'end_stone'), ('crying_obsidian', 'end_stone'))] + house() + garden() + [
    fill((-6, 0, 3), (-6, 1, 3), E + 'chorus_fence'), fill((-6, 2, 3), (-5, 2, 3), E + 'chorus_planks')]
F = Film('ho_home', at=[X, Y, Z], music='wastes_old_light', light=dict(LOOKS['low'], key=[55, 32], fill=.5, exposure=1.2), setup=['time set 6000', 'gamerule doFireTick false', 'weather clear', *BUILD])
F.player('traveler', light=7)
F.actors['faller'] = dict({k: v for k, v in F.actors['traveler'].items() if k != 'floor'}, feel=1, light=15)  # the same player off the ground
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))


def holds(item): return dict(traveler=dict(mainhand=item))
def uses(item, *when):
    """Uses {item} on each place at its time, one from the hand each time: (time, place)."""
    return [d for t, p in when for d in ((t - .1, 'traveler', 'hold', dict(slot='mainhand', item=item)), (t, 'traveler', 'touch', p))]


def drop(t0, x, y, z, much):
    """A plain fall from there, tick by tick as a player falls."""
    out, v, d, n = [], 0, 0, 0
    while d < much: n += 1; v = (v + .08) * .98; d += v; out.append((round(t0 + n * .05, 2), x, round(y - d, 2), round(z + min(n * .07, 1.4), 2)))
    return out


FALL = drop(1.5, -11, -1, 14.8, 25)
OUT = FALL[-1][0]
F.room('home', 5, eye=[(0, 13, 6.5, 11), (5, 9, 5, 9.4)], look=[(0, -6, 1.4, 0), (5, -6.4, 1.4, 0)], fov=60, does=crops() + lamp() + [anchor(4)], walk=dict(traveler=[(0, 1, 4.6), (5, -7, 4.8)]), wear=SW,
       title='A home in the End', text='Three blocks make it a place to stay.')
F.room('pearls', 4.5, eye=[(0, -10.4, 1.2, 13.2), (5, -10, 1, 12.9)], look=[-7.6, .1, 10.2], fov=55, does=[anchor(0), *uses('minecraft:ender_pearl', *[(t, at(-8, -1, 11)) for t in (.7, 1.5, 2.3, 3.1)])],
       walk=dict(traveler=[(0, -7, 9.4)]), aim=dict(traveler=[(0, [-8, -.4, 11])]), wear=holds('minecraft:ender_pearl'), title='Void Anchor', text='Use Ender Pearls on it. It holds four.')
F.room('fall', round(OUT + .35, 2), eye=[(0, -7, 4.6, 21.5), (1.5, -7.2, 4.4, 21), (1.9, -7.4, 3, 20.8), (OUT, -8, -16, 21), (OUT + .4, -8, -17, 21)], look=[(0, -10.4, .4, 11.6), (1.6, -10.8, -.6, 14), (2, -11, -5, 15.6), (OUT, -11, -20, 16.2), (OUT + .4, -11, -21, 16.2)], fov=56, light=dict(fill=.9, exposure=1.4), does=lamp() + [anchor(4), (OUT - .1, spark(-11, -25, 16)), (OUT, sound('void_anchor.catch', -11, -25, 16))],
       walk=dict(faller=[(0, -11, -1, 10.6), (1.5, -11, -1, 14.8), *FALL, (OUT, 0, -150, 0)]), aim=dict(faller=[(0, [-11, 3, 0]), (1.5, [-11, 3, 0]), (1.9, [-11, -10, 6])]), title='One step too far', text='Fall more than 20 blocks near it ...')
F.room('caught', 4, eye=[(0, -5.6, .9, 14.4), (4, -6, .8, 13.9)], look=[-9, .1, 10], fov=60, light=dict(key=[-40, 30], fill=.6), does=lamp() + [anchor(4), (.7, put(-8, -1, 11, E + 'void_anchor[charges=3]')), (.7, spark(-9, 0, 11)), (.7, sound('void_anchor.catch', -9, 0, 11))],
       walk=dict(traveler=[(0, 0, -150, 0), (.7, 0, -150, 0), (.7, -9.4, -1, 11), (2, -9.4, -1, 11), (2.6, -9.6, -1, 10.4)]), aim=dict(traveler=[(0, [-9, -3, 16]), (1.3, [-9, -3, 16]), (1.8, [-8, -.4, 11]), (3, [-8, -.4, 11])]), title='Pulled back', text='... and it sets you down beside it, for one pearl.')
SOIL = (-4, -13)
HEAP = at(SOIL[0], -1, SOIL[1])
F.room('loam', 5, eye=[(0, .4, 2.6, -8.6), (5, 1.2, 3.2, -8)], look=[(0, -4.4, -.1, -12.8), (5, -4.4, -.3, -12.8)], fov=58, light=dict(key=[-60, 42], fill=.7, exposure=1.25), does=[(-1.1, fill((-12, -1, -21), (4, -1, -7), f'{M}end_stone replace {E}living_loam')), (-1, put(SOIL[0], -1, SOIL[1], M + 'air')),
       *uses(E + 'living_loam', (.7, at(SOIL[0], -2, SOIL[1]))), *uses('minecraft:bone_meal', *[(t, HEAP) for t in (1.8, 2.4, 3, 3.6, 4.2)])],
       walk=dict(traveler=[(0, -5.6, -12.4)]), aim=dict(traveler=[(0, [-4, -.6, -13])]), wear=holds(E + 'living_loam'), title='Living Loam', text='Set one block in End Stone and it spreads. Bone meal hurries it.')
ROW = [at(-1, 0, z) for z in (-2, -1, 0)]
F.room('garden', 5.5, eye=[(0, -4.6, 1.9, 2.4), (5.5, -4.2, 1.8, 2)], look=[-.6, .4, -1.2], fov=58, does=crops() + [(-1, fill((-1, 0, -3), (-1, 0, 1), M + 'air')), *uses('minecraft:wheat_seeds', *[(.5 + .4 * i, at(-1, -1, z)) for i, z in enumerate((-2, -1, 0))]),
       *uses('minecraft:bone_meal', *[(1.9 + .28 * i, ROW[i % 3]) for i in range(9)]), (4.4, 'traveler', 'hold', dict(slot='mainhand', item='minecraft:air')), (4.7, 'traveler', 'mine', ROW[1])],
       walk=dict(traveler=[(0, -2.5, -1.4)]), aim=dict(traveler=[(0, [-1, 0, -2]), (1.4, [-1, 0, 0]), (2, [-1, .2, -1])]), wear=holds('minecraft:wheat_seeds'), title='A garden', text='In the End, crops grow on it with no hoe and no water.')
F.room('lantern', 4, eye=[(0, -2, 1.6, 6.2), (4, -2.3, 1.6, 5.8)], look=[-5.2, 1.3, 3.4], fov=55, does=lamp(False) + [(1.2, 'traveler', 'touch', at(-5, 1, 3)), (1.5, 'traveler', 'hold', dict(slot='mainhand', item='minecraft:air'))],
       walk=dict(traveler=[(0, -6.4, 5.4), (.8, -5.9, 4.3)]), aim=dict(traveler=[(0, [-5, 1.9, 3])]), wear=holds(E + 'ward_lantern'), title='Ward Lantern', text='While it is lit, no hostile creature spawns by itself within 24 blocks.')
F.room('guests', 4.5, eye=[(0, -2, 1.3, 8.2), (4.5, -2.3, 1.2, 7.8)], look=[-4.6, .7, 4], fov=56, does=lamp() + crops() + [(-1, dict(do='call', tag=t, what='feed')) for t in ('s1', 's2')] + [(2.4, 'traveler', 'give', 's1')],
       cast=[('s1', E + 'scutter', [-2.6, 4.8], 90), ('s2', E + 'scutter', [-.6, 2.2], 90), ('moth', E + 'chorus_moth', [-3.4, 2.6], 200)],
       walk=dict(traveler=[(0, -6, 5)]), aim=dict(traveler=[(0, [-4, .4, 4.9])]), wear=holds('minecraft:chorus_fruit'), title='Good company', text='Peaceful creatures still come. Scutters like Chorus Fruit.')
F.room('walkin', 4, eye=[(0, -2.4, 1.9, 9), (4.5, -2.8, 1.8, 8.5)], look=[-3.6, .8, 4.6], fov=62, does=lamp() + [(1.7, 'traveler', 'attack', 'foe', 'right'), (2.3, 'traveler', 'attack', 'foe', 'uppercut')], cast=[('foe', E + 'seam_crawler', [.6, 5.4], 90, 'Health:11f,attributes:[{id:"minecraft:generic.max_health",base:40d},{id:"minecraft:generic.knockback_resistance",base:.8d}]')],
       walk=dict(traveler=[(0, -5.4, 5.4), (1.2, -5, 5.4), (1.9, -5.2, 5.5), (2.3, -4.7, 5.4)]), aim=dict(traveler=[(0, 'foe')]), wear=SW, title='Keep a sword', text='It does not stop what walks in, like this Seam Crawler.')
F.room('lever', 3.5, eye=[(0, -2.4, 1.7, 7.4), (3.5, -2.7, 1.7, 7)], look=[-5.4, 1.5, 3.8], fov=52, does=lamp(lever=True) + [(1.3, 'traveler', 'touch', at(-5, 2, 4))], walk=dict(traveler=[(0, -6.2, 5.4)]), aim=dict(traveler=[(0, [-5, 2, 4]), (1.6, [-5, 2, 4]), (2.1, [-5, 1.3, 3])]), title='Lights out', text='A redstone signal puts it out.')
