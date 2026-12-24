"""The test clip every way of filming is measured with: a sword, a walk, a fight, a creature up close."""
import os
from studio import Film
LOOK = os.environ.get('LOOK', 'low')  # plain and comp.zip: without our light, to compare
F = Film('bench-' + LOOK.split('.')[0], pack=dict(low='endfilm', plain='none').get(LOOK, LOOK), at=[3352, 62, 2028], music='grove_grown_thick', light='low')
F.player('traveler')
SWORD = dict(traveler=dict(mainhand='minecraft:netherite_sword'))
F.shot('walk', 4, ['traveler'], 'wide', start=50, side=-1, push=.2, walk=dict(traveler=[(0, -4, -6), (4, 3, 2)]), wear=SWORD, title='The walk', text='A place to be small in')
F.shot('sword', 3, ['traveler'], 'hand', start=-50, up=5, orbit=20, light=dict(key=[70, 26]), walk=dict(traveler=[(0, 0, 0)]), wear=SWORD)
F.shot('face', 3, ['traveler'], 'close', start=30, side=1, push=.1, light=dict(key=[55, 24]), walk=dict(traveler=[(0, 0, 0)]), wear=SWORD, aim=dict(traveler=[(0, [2, 1.6, 6]), (1.2, [2, 1.6, 6]), (1.7, [-3, 1.2, 6])]))
F.shot('fight', 4, ['traveler', 'foe'], 'full', start=80, push=.1, cast=[('foe', 'endoverhaul:seam_crawler', [0, 4], 180)],
       walk=dict(traveler=[(0, 0, -1), (1.2, 0, 1.2), (2.2, 0, .6), (3, 0, 1.6), (4, 0, 1.4)]), aim=dict(traveler=[(0, 'foe')]), wear=SWORD, does=[(1.2, 'traveler', 'attack', 'foe'), (3, 'traveler', 'attack', 'foe')])
