"""Sporehall, the Duskcap Forest's trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls sporehall")."""
from studio import Film, LOOKS
IN = LOOKS['halls']
CAVE = dict(IN, exposure=1.35, fill=.5)
CORE, VAULT, STORE = (14581, 42, 7876), (14592, 42, 7876), (14544, 46, 7887)
F = Film('dg_sporehall', at=[14542, 46, 7876], music='duskcap_under_the_caps', light='low', preroll=5.5)  # long, so that a trial woken before 'ground' is well under way when it begins
F.player('traveler', light=14)

def thrown(t, x, z, room=5.1):
    """The way of a body a lift throws at {t}: a block a tick up, then the game's own gravity; its head meets the ceiling {room} up."""
    keys, y, v, n = [], 0, 1.0, 0
    while y >= 0:
        if n % 2 == 0: keys.append((round(t + n / 20, 2), x, round(y, 2), z))
        y, v, n = y + v, (v - .08) * .98, n + 1
        if y > room: y, v = room, 0
    return [(0, x + 1.3, 0, z + .8), (1.1, x, 0, z)] + keys + [(round(t + n / 20, 2), x, 0, z)]

SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
OUT = dict(lamp=[.5, .36, .26], glow=1.1, bloom=.2, sun=[1.2, .85, .62])
F.room('court', 5, at=[14542, 61, 7842], eye=[(0, 12.5, 8, -12.5), (5, 10, 6.2, -10)], look=[0, 1.2, -.5], fov=60, light=OUT, walk=dict(traveler=[(0, 9.5, -4), (4.4, 1.5, .6)]), wear=SW, title='Sporehall', text='Under a Duskcap Forest. Look for a small lit court.')
F.room('stair', 4, at=[14542, 46, 7864], eye=[(0, .6, 2.4, 3), (4, .4, 2, 4.4)], look=[(0, 0, 3.4, -4), (4, 0, 1.6, -2)], light=IN, walk=dict(traveler=[(0, 0, 3.4, -5.6), (2.4, 0, 0, -2.4), (4, 0, 0, -.6)]), wear=SW, title='The way in', text='A stair in the court goes down into the rock.')
F.room('work', 5, at=[14562, 42, 7876], eye=[(0, 4.4, 2.5, 1.6), (5, 3.2, 2.2, 1.4)], look=[-1.5, 1.1, -1.4], light=CAVE, walk=dict(traveler=[(0, -4.6, 0), (3.2, -.6, -1.2)]), aim=dict(traveler=[(0, [4, 1.4, -1]), (3, [1, 1.2, -4])]), wear=SW, title='Duskcap racks', text='Mushrooms still grow on every shelf.')
F.room('store', 5, at=[14542, 46, 7885], eye=[(0, -2, 2.1, .8), (5, -1.2, 1.8, .6)], look=[1.6, .6, 1.6], light=IN, walk=dict(traveler=[(0, 0, -2), (1.4, .8, .4)]), aim=dict(traveler=[(0, [2, .5, 2])]), wear=SW,
       does=[(0, 'traveler', 'ready', STORE), (1.9, 'traveler', 'touch', STORE)], title='A side room', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 6, at=[14562, 42, 7886], eye=[(0, 2.8, 1.9, -.7), (6, 2.6, 1.7, -.6)], look=[-1.2, .7, -.4], fov=58, light=dict(IN, key=[40, 45], sun=[1.1, 1.15, 1.2], sky=[.14, .15, .17], exposure=1.9, fill=.9), walk=dict(traveler=[(0, -1, -2.6)]), aim=dict(traveler=[(0, 'crab'), (1.2, 'crab'), (1.45, [2, 1.5, -5]), (3.4, [2, 1.5, -5]), (3.7, 'crab')]), wear=dict(traveler=dict(mainhand='minecraft:iron_sword')),
       cast=[('crab', 'endoverhaul:seam_crawler', [-1.4, 2.2], 180)], title='A den', text='A Seam Crawler holds still while you look at it.')
F.room('chamber', 4, at=list(CORE), eye=[(0, -7.6, 4.2, .4), (4, -6, 3.6, 0)], look=[0, 1.6, 0], light=CAVE, does=[(0, 'traveler', 'ready', CORE)], title='The chamber', text='The Trial Core waits in the middle.')
F.room('touch', 5, at=list(CORE), eye=[(0, 3.4, 2.6, 3.4), (5, 2.8, 2.4, 3)], look=[0, 1.3, .4], light=CAVE, walk=dict(traveler=[(0, -1, 4), (1, 0, 2)]), aim=dict(traveler=[(0, [0, 1, 0]), (3, [0, 1, 0]), (3.5, [-6, 2, -3])]), wear=SW,
       does=[(1.2, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and the waves begin.')
F.room('ground', 6.4, at=list(CORE), eye=[(0, 2.9, 1.9, 5.2), (6.4, 2.6, 1.8, 4.9)], look=[(0, 0, 1.2, 2.2), (4.6, 0, 1.2, 2.2), (5.3, 0, 4, 2.4), (5.7, 0, 3.6, 2.4), (6.2, 0, 1.4, 2.2)], fov=72, light=CAVE, walk=dict(traveler=thrown(4.7, 0, 2.6)), aim=dict(traveler=[(0, [-4, 1, 0]), (1.4, [-4, 1, 0]), (1.7, [3, 1.2, 1]), (3.2, [3, 1.2, 1]), (3.5, [.8, .2, 4]), (4.7, [.8, .2, 4]), (5, [2, 3, 3])]), wear=SW,
       does=[(-4.2, 'traveler', 'touch', CORE), (-4, 'execute in minecraft:the_end run data merge block %d %d %d {wave:1}' % CORE),
             (-1, 'execute in minecraft:the_end positioned 14586 44 7882 run kill @e[type=endoverhaul:seam_crawler,distance=..30,sort=nearest,limit=4]')], title='The floor lifts', text='When its dust floats up, step off or be thrown.')
F.room('wave', 6, at=list(CORE), eye=[(0, 4.8, 2.3, 6), (6, 4, 2.1, 5.8)], look=[(0, .4, .6, 2.6), (6, .8, .7, 2.2)], fov=62, light=CAVE, cast=[('foe', 'endoverhaul:seam_crawler', [1.9, 4.2], 200), ('two', 'endoverhaul:seam_crawler', [2.6, -.6], 60)],
       walk=dict(traveler=[(0, 0, 2), (1, -.4, 2.8), (2, 0, 2.2), (3.4, .8, 2), (6, .6, 2.3)]), aim=dict(traveler=[(0, 'foe'), (2.8, 'foe'), (3.2, 'two')]), wear=SW,
       does=[(0, 'traveler', 'ready', CORE), (1.1, 'traveler', 'attack', 'foe', 'right'), (2.2, 'traveler', 'attack', 'foe', 'slam'), (3.7, 'traveler', 'attack', 'two', 'left'), (4.8, 'traveler', 'attack', 'two', 'stab')], title='Waves of Crawlers', text='Clear them before the time runs out.')
F.room('vault', 6, at=list(VAULT), eye=[(0, -3.6, 1.9, 2.4), (6, -2.8, 1.6, 1.7)], look=[-.4, .7, 0], light=CAVE, walk=dict(traveler=[(0, -4, -.8), (1.4, -1.7, -.6)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=SW,
       does=[(0, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='It pays every fighter once.')
