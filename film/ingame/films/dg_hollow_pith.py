"""Hollow Pith, the Chorus Grove's trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls hollow_pith")."""
from studio import Film, LOOKS
IN = LOOKS['halls']
F = Film('dg_hollow_pith', at=[270, 43, 4467], music='grove_grown_thick', light='low')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
F.shot('court', 5, ['traveler'], 'wide', start=30, up=16, push=.15, at=[270, 58, 4491], walk=dict(traveler=[(0, 0, 6), (5, 0, -2)]), wear=SW, title='Hollow Pith', text='Under a Chorus Grove. Look for a small court with a stair.', light=dict(lamp=[.5, .36, .26], glow=1.1, bloom=.2, sun=[1.2, .85, .62]))
F.room('junction', 4, eye=[(0, 3.6, 3.2, 3.6), (4, 3, 2.8, 2.6)], look=[-1.5, 1.2, -2.5], light=IN)
F.room('work', 5, at=[270, 43, 4448], eye=[(0, 0, 3.6, 5), (5, 0, 2.8, 2)], look=[0, 1, -4], light=IN, title='Grafting beds')
F.room('store', 4, at=[286, 43, 4430], eye=[(0, -2.5, 2.6, 0), (4, -1, 2.2, 0)], look=[2, 1, -1.5], light=IN)
F.room('den', 4, at=[237, 46, 4413], eye=[(0, 2, 3, 3), (4, 1, 2.6, 2)], look=[-1, 1, -2], light=IN)
F.room('chamber', 5, at=[270, 43, 4430], eye=[(0, -8, 6, 9), (5, -5, 5, 7)], look=[0, 1.5, 0], light=IN, title='The Trial Core')
F.room('touch', 5, at=[270, 43, 4430], eye=[(0, 3.4, 2.6, 3.4), (5, 2.8, 2.4, 3)], look=[0, 1.3, .4], light=IN, walk=dict(traveler=[(0, 0, 2)]), aim=dict(traveler=[(0, [0, 1, 0])]), wear=SW, does=[(1, 'traveler', 'touch', (270, 43, 4430))])
F.room('wave', 6, after='touch', at=[270, 43, 4430], eye=[(0, -7, 4, 7)], look=[(0, 0, 1.3, 0)], light=IN, walk=dict(traveler=[(0, 0, 2)]), wear=SW)
F.room('vault', 4, after='wave', at=[270, 43, 4430], eye=[(0, 3, 3, -4), (4, 2, 2.6, -6)], look=[0, 1.6, -10], light=IN)
