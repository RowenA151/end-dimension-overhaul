"""Hollow Pith, the Chorus Grove's trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls hollow_pith")."""
from studio import Film, LOOKS
IN = LOOKS['halls']
F = Film('dg_hollow_pith', at=[270, 43, 4467], music='grove_grown_thick', light='low')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
F.shot('court', 5, ['traveler'], 'wide', start=30, up=16, push=.15, at=[270, 58, 4491], walk=dict(traveler=[(0, 0, 6), (5, 0, -2)]), wear=SW, title='Hollow Pith', text='Under a Chorus Grove. Look for a small court with a stair.', light=dict(lamp=[.5, .36, .26], glow=1.1, bloom=.2, sun=[1.2, .85, .62]))
F.room('work', 5, at=[270, 43, 4448], eye=[(0, 1.6, 2.4, 4.6), (5, 1, 2.2, 1.6)], look=[-1, 1.3, -4], light=IN, walk=dict(traveler=[(0, -.6, 2.4), (4.4, 0, -4)]), wear=SW, title='Grafting beds', text='The makers grew chorus here, bed by bed.')
F.room('store', 5, at=[286, 43, 4430], eye=[(0, -2, 2.1, -.6), (5, -1.2, 1.8, -.9)], look=[2, .6, -1.5], light=IN, walk=dict(traveler=[(0, -.2, 2), (1.4, 1.4, -.1)]), aim=dict(traveler=[(0, [2, .5, -2])]), wear=dict(traveler=dict(mainhand='minecraft:iron_sword')),
       does=[(0, 'traveler', 'ready', (288, 43, 4428)), (1.9, 'traveler', 'touch', (288, 43, 4428))], title='A side room', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 4, at=[237, 46, 4413], eye=[(0, .9, 1.5, 1.7), (4, .5, 1.3, 1.1)], look=[-.6, .5, -1.2], light=IN, cast=[('crab', 'endoverhaul:chorus_crawler', [-.6, -1], 20)], title='A den', text='Chorus Crawlers have moved in.')
F.room('chamber', 4, at=[270, 43, 4430], eye=[(0, -8, 6, 9), (4, -5.6, 5.2, 7.4)], look=[0, 1.5, 0], light=IN, does=[(0, 'traveler', 'ready', (270, 43, 4430))], title='The chamber', text='The Trial Core waits in the middle.')
F.room('touch', 5, at=[270, 43, 4430], eye=[(0, 3.4, 2.6, 3.4), (5, 2.8, 2.4, 3)], look=[0, 1.3, .4], light=IN, walk=dict(traveler=[(0, -1, 4), (1.2, 0, 2)]), aim=dict(traveler=[(0, [0, 1, 0]), (3.2, [0, 1, 0]), (3.7, [-6, 3, -4])]), wear=SW,
       does=[(1.6, 'traveler', 'touch', (270, 43, 4430))], title='Touch it', text='It opens, and the waves begin.')
F.room('wave', 6, at=[270, 43, 4430], eye=[(0, 4.4, 2, 5.2), (6, 3.6, 1.8, 5)], look=[(0, .2, .5, 2.8), (6, .7, .7, 2.2)], fov=58, light=IN, cast=[('foe', 'endoverhaul:chorus_crawler', [1.9, 4.2], 200), ('two', 'endoverhaul:chorus_crawler', [2.6, -.6], 60)],
       walk=dict(traveler=[(0, 0, 2), (1, -.4, 2.8), (2, 0, 2.2), (3.4, .8, 2), (6, .6, 2.3)]), aim=dict(traveler=[(0, 'foe'), (2.8, 'foe'), (3.2, 'two')]), wear=SW,
       does=[(1.1, 'traveler', 'attack', 'foe'), (2.2, 'traveler', 'attack', 'foe'), (3.7, 'traveler', 'attack', 'two'), (4.8, 'traveler', 'attack', 'two')], title='Waves of Crawlers', text='Clear them before the time runs out.')
F.room('vault', 6, at=[270, 43, 4420], eye=[(0, 2.4, 1.9, 3.8), (6, 1.7, 1.6, 2.9)], look=[0, .7, .5], light=IN, walk=dict(traveler=[(0, -.8, 4), (1.4, -1, 1.7)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=SW,
       does=[(0, 'traveler', 'ready', (270, 43, 4420)), (2.2, 'traveler', 'touch', (270, 43, 4420))], title='The Trial Vault', text='It pays every fighter once.')
