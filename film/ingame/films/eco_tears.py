"""A tear pool and who lives off it: Tear Cubes, Tear Frogs, Void Motes, the First (seed 20261214; a pool of a Breath Fen, and a First well)."""
from studio import Film
POOL, WELL = [808, 58, 640], [-694, 65, -2238]
F = Film('eco_tears', at=POOL, music='fen_breath_on_moss', light='low', preroll=2.8)
F.player('traveler', light=7)
CUBE, FROG, MOTE = 'endoverhaul:tear_cube', 'endoverhaul:tear_frog', 'endoverhaul:void_mote'


def cube(tag, at, size, yaw=0, join=600, drink=600):
    """size: 1 is the smallest; join, drink: ticks until it may."""
    return (tag, CUBE, at, yaw, f'Size:{size - 1},MergeCooldown:{join},DrinkCooldown:{drink}')


def block(x, y, z, what, when=-1.1):
    return (when, f'execute in minecraft:the_end run setblock {x} {y} {z} {what}')


LAMP = (810, 58, 641)
# the fen's motes thin, or they hang before the lens; every shot says so, as it may be filmed alone
AIR = (-2.7, dict(do='setting', name='fenPools', value=2000))
OFF, ON = block(*LAMP, 'air'), block(*LAMP, 'endoverhaul:pale_void_froglight')
SIDE = dict(key=[65, 28])  # from the side: dark bodies stay readable
GLOW = dict(SIDE, lamp=[.5, .47, .44], glow=.7, bloom=.15)  # the froglight as a lamp, not a white hole
POND = dict(key=[-35, 58])  # from high up, down into the pool
LOOSE = ('a', CUBE, [6.2, 1.8], 90, 'Size:2,MergeCooldown:600,DrinkCooldown:600,PersistenceRequired:0b')  # kept creatures never quarrel
STILL = ('a', CUBE, [4.4, 2.2], 90, 'Size:0,MergeCooldown:600,DrinkCooldown:600,NoAI:1b')  # one in mid-hop is out of a frog's reach


def early(*cast):
    """Set down well before the shot begins: a frog takes a while to make up its mind."""
    return [(-2.5, dict(do='summon', tag=c[0], type=c[1], at=[c[2][0], 0, c[2][1]], yaw=c[3], nbt=c[4] if len(c) > 4 else 'Air:300s')) for c in cast]


def motes(*spots):
    return [(f'm{i}', MOTE, [x, z], 0, 'Air:300s', dict(rise=r)) for i, (x, r, z) in enumerate(spots)]


F.room('pool', 5, eye=[(0, 3.8, 6, 2.2), (5, 3, 5.2, 1.4)], look=[-.7, .2, -2.5], fov=50, light=POND, does=[AIR, OFF],
       cast=[cube('a', [-2, -3.5], 2), cube('b', [0, -4.4], 1), cube('c', [1.6, -2.4], 2), ('f', FROG, [1.4, -.8], 40), ('g', FROG, [-.5, -.7], 330)],
       title='A tear pool', text='Tear Cubes hop on the Void Tears. Tear Frogs wait at the rim.')
F.room('join', 5, eye=[(0, 4.4, 2.6, 8.4), (5, 4.2, 2.4, 7.6)], look=[4, .7, 1.5], fov=40, light=SIDE, cast=[cube('a', [2.6, 1.6], 2, 270, join=26), cube('b', [5.4, 1.9], 2, 90, join=26)], does=[AIR, OFF],
       title='Cube and cube', text='Two Tear Cubes hop together and become one bigger cube.')
F.room('drink', 5, eye=[(0, 2.4, 4.6, -.2), (5, 2, 4.2, -.6)], look=[-.7, .4, -3.5], fov=46, light=POND, cast=[cube('a', [-.6, -3.9], 2, drink=28)], does=[AIR, OFF],
       title='Cube and pool', text='A Tear Cube drinks the Void Tears. Each block makes it a size bigger.')
F.room('eat', 4.5, eye=[(0, 3.6, 1.5, 6.4), (4.5, 3.9, 1.4, 6)], look=[3.6, .6, 2], fov=40, light=SIDE, does=[AIR, OFF, *early(('f', FROG, [1.6, 2], 270), STILL, cube('b', [5.2, .8], 1, 60))],
       title='Frog and cube', text='A Tear Frog eats the smallest Tear Cubes. Each one leaves a Void Froglight.')
F.room('motes', 6, eye=[(0, 4.5, 2.2, 7.5), (6, 3.9, 2, 6.5)], look=[2.3, 1.3, 1], fov=45, light=GLOW, does=[AIR, ON], cast=[('f', FROG, [3.8, 2.2], 60)] + motes((4.6, 1.6, 1), (0, 1.8, 2), (3.2, 3, -.5), (4, .8, 2.6)),
       title='Mote and froglight', text='Void Motes drift to a Void Froglight and stay by it.')
F.room('mite', 4, eye=[(0, 4.4, 1.3, 7.2), (4, 4.3, 1.2, 6.8)], look=[4.4, .6, 3], fov=36, light=SIDE, does=[AIR, OFF, *early(('f', FROG, [6, 3], 90), ('e', 'minecraft:endermite', [3, 3.1], 270, 'NoAI:1b'), ('d', 'minecraft:endermite', [2.4, 1.8], 300))],
       title='Frog and Endermite', text='A Tear Frog eats Endermites too. Now and then one leaves an Ender Pearl.')
F.room('quarrel', 4.5, eye=[(0, 4.8, 2.3, 10.8), (4.5, 5.2, 2.1, 9.8)], look=[5, 1.2, 1.2], fov=40, light=SIDE, cast=[('n', 'minecraft:enderman', [2.5, 2], 270, 'PersistenceRequired:0b'), LOOSE], walk=dict(traveler=[(0, 5, 32)]),
       does=[AIR, OFF, (-1.1, dict(do='setting', name='feud.everyTicks', value=1))],
       title='Enderman and cube', text='A Tear Cube is wet, and water burns Endermen. Side by side, they quarrel.')
F.shot('bottle', 4, ['traveler', 'a'], 'full', start=80, up=8, light=SIDE, walk=dict(traveler=[(0, 2, 2)]), aim=dict(traveler=[(0, 'a')]), wear=dict(traveler=dict(mainhand='minecraft:glass_bottle')),
       cast=[cube('a', [3.7, 2.2], 1, 90)], does=[AIR, OFF, (1.8, 'traveler', 'give', 'a')], title='Bottle and cube', text='A glass bottle catches the smallest Tear Cube as a Bottle of Void Tears.')
F.room('slam', 5, eye=[(0, 4, 2.6, 10.5), (5, 4, 2.4, 9.6)], look=[4, 1.3, 1.8], fov=42, light=SIDE, walk=dict(traveler=[(0, 1.5, 2)]), aim=dict(traveler=[(0, 'a')]), wear=dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield')),
       cast=[cube('a', [6.5, 2.2], 4, 90)], does=[AIR, OFF], title='The big cube', text='A big Tear Cube crouches, springs and comes down on you.')
F.room('first', 5, at=WELL, eye=[(0, .2, 2.4, 9.5), (5, .4, 2.2, 8.7)], look=[.3, 1.6, 0], fov=48, light=SIDE, cast=[('k', 'endoverhaul:the_first', [-4.5, 0], 270, 'Role:"gatherer"'), ('m0', MOTE, [3.2, .3], 0, 'Air:300s', dict(rise=1.7))],
       does=[(-1.1, dict(do='setting', name='moteEatIntervalTicks', value=20)), (-1.1, dict(do='setting', name='moteEatChance', value=1))],
       title='What the First eat', text='By their wells, the First eat the Void Motes that drift close.')
F.room('end', 5, eye=[(0, 4.4, 2.6, 5.4), (5, 5.6, 3.6, 7.2)], look=[1, 1, -1], fov=48, light=GLOW, does=[AIR, ON],
       cast=[cube('a', [-1.5, -3], 2), cube('b', [5, 0], 2), ('f', FROG, [3.4, 1.8], 330), ('g', FROG, [1.2, .3], 20)] + motes((2.4, 1.6, 1.2), (1.4, 2.2, 1.8), (3, 2.6, .6)),
       title='Around one pool', text='Cubes feed frogs, frogs leave lights, and the lights gather Void Motes.')
