"""Test clip for how a player moves: a run, three blows, a pause. Draft it with fps=12 after a change of animation packs."""
from studio import Film
F = Film('moves', at=[3352, 62, 2028], light='low')
F.player('traveler')
SWORD = dict(traveler=dict(mainhand='minecraft:netherite_sword'))
F.shot('run', 2, ['traveler'], 'full', start=60, walk=dict(traveler=[(0, -4, -6), (2, 4, 3)]), wear=SWORD)
F.shot('blows', 3, ['traveler', 'foe'], 'full', start=80, cast=[('foe', 'endoverhaul:seam_crawler', [0, 4], 180)], walk=dict(traveler=[(0, 0, -.6), (.6, 0, 1.2), (3, 0, 1.4)]),
       aim=dict(traveler=[(0, 'foe')]), wear=SWORD, does=[(.8, 'traveler', 'attack', 'foe', 'right'), (1.6, 'traveler', 'attack', 'foe', 'left'), (2.4, 'traveler', 'attack', 'foe', 'slam')])
