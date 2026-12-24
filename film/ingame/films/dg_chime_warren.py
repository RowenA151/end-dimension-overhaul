"""Chime Warren, the Crystal Hollows' trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls chime_warren")."""
from studio import Film, LOOKS
IN = LOOKS['halls']
OUT = dict(LOOKS['low'], lamp=[.4, .3, .24], glow=.8, bloom=.12, sun=[1.2, .85, .62])
F = Film('dg_chime_warren', at=[1725, 40, -348], music='cave_small_lights', light='low')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
CORE, VAULT, STORE, CHIME = (1707, 40, -348), (1696, 40, -348), (1736, 44, -322), (1704, 42, -341)
HALL = [1707, 40, -348]

F.room('court', 5, at=[1725, 59, -284], eye=[(0, 6, 3.6, 12), (5, 4.6, 3.1, 10)], look=[0, 1.6, -2], fov=55, light=OUT, walk=dict(traveler=[(0, 2.6, 5.6), (1.6, 0, 4), (5, 0, -1)]), aim=dict(traveler=[(0, [0, 2, -6])]), wear=SW,
       title='Chime Warren', text='Near a Crystal Hollow. Look for an amethyst arch over a stair.')
F.room('stair', 3.5, at=[1725, 44, -302], eye=[(0, .8, 1.9, -5.4), (3.5, .6, 1.8, -6.6)], look=[(0, 0, 3.6, 0), (3.5, 0, 2.6, 0)], light=IN, walk=dict(traveler=[(0, 0, 6, 3), (3.5, 0, 1, -2)]), wear=SW,
       title='The way in', text='The stair goes down to the halls.')
F.room('work', 5.5, at=[1725, 40, -348], eye=[(0, -1.6, 1.6, 4.6), (5.5, -1, 1.9, 3)], look=[(0, 1.6, 2.6, -3), (5.5, 1.2, 2.3, -4)], light=IN, walk=dict(traveler=[(0, .3, 1), (4.6, .6, -2.6)]),
       aim=dict(traveler=[(0, [3, 3.4, -2]), (2.6, [3, 3.4, -4]), (3.6, [-3, 3, -4])]), wear=SW, title='The tuning hall', text='Crystals hang on chains in rows, some lower than others.')
F.room('store', 5, at=[1734, 44, -320], eye=[(0, -.6, 2.2, 2.4), (5, 0, 1.8, 1.6)], look=[1.8, .7, -1.8], light=IN, walk=dict(traveler=[(0, -2, -.4), (1.5, .1, -1.5)]), aim=dict(traveler=[(0, [2, .5, -2])]), wear=SW,
       does=[(0, 'traveler', 'ready', STORE), (2, 'traveler', 'touch', STORE)], title='A side room', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 4, at=[1735, 40, -348], eye=[(0, -1.5, 1.4, 1.4), (4, -1, 1.1, 1)], look=[1.2, .5, -.6], light=dict(IN, fill=.4, lamp=[.8, .58, .42]), cast=[('crab', 'endoverhaul:chime_crawler', [.8, -.4], 50)], title='A den', text='Chime Crawlers live here now.')
F.room('chamber', 4, at=HALL, eye=[(0, 9.4, 3.4, .6), (4, 6.8, 3, .4)], look=[-3, .8, 0], light=IN, does=[(0, 'traveler', 'ready', CORE)], title='The chamber', text='A valley between two ridges, with the Trial Core in the middle.')
F.room('touch', 5, at=HALL, eye=[(0, 3.4, 2.6, 3.4), (5, 2.8, 2.4, 3)], look=[0, 1.2, .4], light=IN, walk=dict(traveler=[(0, -1.4, 4), (1.4, -.7, 1.9)]), aim=dict(traveler=[(0, [0, 1, 0]), (3.2, [0, 1, 0]), (3.7, [-6, 2, 4])]), wear=SW,
       does=[(1.8, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and the waves begin.')
F.room('wave', 5.3, at=HALL, eye=[(0, 4.8, 3.2, 6.4), (5.3, 4.2, 3, 5.8)], look=[(0, -.2, .7, 2.2), (6, .3, .8, 2)], fov=58, light=IN, cast=[('foe', 'endoverhaul:chime_crawler', [-2.2, 4], 200), ('two', 'endoverhaul:chime_crawler', [2.6, -1.2], 60)],
       walk=dict(traveler=[(0, 0, 2), (1, -.6, 2.6), (2, -.1, 2.2), (3.4, .7, 2.1), (4.4, .2, 1.9), (6, .5, 2.2)]), aim=dict(traveler=[(0, 'foe'), (2.8, 'foe'), (3.2, 'two')]), wear=SW,
       does=[(1.1, 'traveler', 'attack', 'foe'), (2.2, 'traveler', 'attack', 'foe'), (3.7, 'traveler', 'attack', 'two'), (4.8, 'traveler', 'attack', 'two')], title='Waves of Crawlers', text='Clear them before the time runs out.')
F.room('hush', 5, at=[1704, 40, -343], eye=[(0, 3, 2.1, -3.2), (5, 2, 1.8, -2.8)], look=[-1.4, 1, .5], fov=58, light=IN,
       cast=[('a', 'endoverhaul:chime_crawler', [-4.6, -2.6], -60), ('b', 'endoverhaul:chime_crawler', [-3.4, -.4], -90)],
       walk=dict(traveler=[(0, .3, -.6), (1.1, 0, .3), (2.4, 0, .3), (3.3, -1.2, 0)]), aim=dict(traveler=[(0, 'a'), (1, [0, 2.5, 2]), (1.8, [0, 2.5, 2]), (2.3, 'b')]), wear=SW,
       does=[(-.9, 'traveler', 'ready', CORE), (1.2, 'traveler', 'touch', CHIME), (3.3, 'traveler', 'attack', 'b')], title='Ring the crystal', text='Touch amethyst, and Chime Crawlers near it freeze for 3 seconds.')
F.room('vault', 6, at=[1696, 40, -348], eye=[(0, 4.6, 2, -2.9), (6, 4, 1.8, -2.4)], look=[.9, .6, .5], light=IN, walk=dict(traveler=[(0, 4, 1.2), (1.5, 2.5, .9)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=SW,
       does=[(-.9, 'traveler', 'ready', CORE), (0, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='It pays every fighter once.')
