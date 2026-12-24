"""Thirty seconds to judge the look by: a walk through the grove, a grazer, a fight, and something much bigger."""
from studio import Film
F = Film('sample', at=[3352, 62, 2028], music='grove_grown_thick', light='low')
F.player('traveler')
WALK = dict(traveler=dict(mainhand='minecraft:lantern'))
SWORD = dict(traveler=dict(mainhand='minecraft:diamond_sword'))
F.shot('run', 4, ['traveler'], 'full', start=60, side=-.4, push=.1, walk=dict(traveler=[(0, -4.5, -6.5), (4, 6, 5)]), wear=WALK, title='The End, overhauled', text='A sample, filmed in the game')
F.shot('look', 3.5, ['traveler'], 'close', start=-35, side=1, push=.12, light=dict(key=[-60, 24]), walk=dict(traveler=[(0, 0, -1), (1.2, 0, 0)]), wear=WALK,
       aim=dict(traveler=[(0, [0, 1.5, 6]), (1.3, [0, 1.5, 6]), (2, [-4, 2.6, 5]), (2.7, [-4, 2.6, 5]), (3.2, [3, 1.2, 6])]))
F.shot('grazer', 4, ['grazer'], 'wide', start=60, side=-.5, up=3, push=.15, cast=[('grazer', 'endoverhaul:breath_grazer', [0, 0], 180)], air=['grazer'],
       walk=dict(traveler=[(0, -4, -5), (4, 0, -4)]), aim=dict(traveler=[(0, 'grazer')]), wear=WALK)
F.shot('draw', 3, ['foe', 'traveler'], 'full', start=150, up=4, push=.1, cast=[('foe', 'endoverhaul:seam_crawler', [0, 4], 180)],
       walk=dict(traveler=[(0, 0, -4), (1.5, 0, -4), (3, 0, -2.6)]), aim=dict(traveler=[(0, 'foe')]), wear=SWORD)
F.shot('fight', 3.6, ['traveler', 'foe'], 'full', start=80, push=.1, cast=[('foe', 'endoverhaul:seam_crawler', [0, 4], 180, 'Health:16f')],
       walk=dict(traveler=[(0, 0, -2), (.9, 0, 1), (1.7, 0, 1.6), (3.6, 0, 1.6)]), aim=dict(traveler=[(0, 'foe')]), wear=SWORD,
       does=[(.9, 'traveler', 'attack', 'foe', 'right'), (1.7, 'traveler', 'attack', 'foe', 'left'), (2.6, 'traveler', 'attack', 'foe', 'slam')])
F.shot('breath', 2.5, ['traveler'], 'medium', start=-35, side=-.6, push=.08, light=dict(key=[60, 24]), walk=dict(traveler=[(0, 0, 0)]), wear=SWORD,
       aim=dict(traveler=[(0, [0, .9, 4]), (1, [0, .9, 4]), (1.7, [2, 4.5, 8])]))
F.shot('keeper', 4, ['keeper'], 'full', start=20, up=-3, push=.12, light=dict(key=[125, 30]), cast=[('keeper', 'endoverhaul:threshold_keeper', [0, 5], 180)],
       walk=dict(traveler=[(0, 1, -5), (4, 1, -4.4)]), aim=dict(traveler=[(0, 'keeper')]), wear=SWORD)
F.shot('charge', 2.2, ['traveler'], 'full', start=25, up=2, side=.4, push=.1, light=dict(key=[60, 22]), walk=dict(traveler=[(0, 0, -6), (2.2, 0, 1)]), aim=dict(traveler=[(0, [0, 3, 6])]), wear=SWORD)
F.shot('clash', 3.4, ['traveler', 'keeper'], 'full', start=80, up=2, push=.08, light=dict(key=[70, 24]), cast=[('keeper', 'endoverhaul:threshold_keeper', [0, 4], 180, 'Phase:1,PullCooldown:200,GlareCooldown:200,SweepCooldown:45')],
       walk=dict(traveler=[(0, 0, -2.4), (.9, 0, .4), (1.4, 0, .2), (2.1, 0, -2.6), (3.2, 0, -2.9)]), aim=dict(traveler=[(0, 'keeper')]), wear=SWORD, does=[(.9, 'traveler', 'attack', 'keeper', 'wide')])
