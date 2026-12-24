"""Thirty seconds to judge the look by: a stroll through the grove, things in the hand, a grazer, a fight, and something much bigger (land of 2026-12-24, evening; exposure .9: pale ground whitens under the voxel light)."""
from studio import Film, LOOKS
F = Film('sample', at=[3388, 59, 2028], music='grove_grown_thick', light=dict(LOOKS['low'], exposure=.9))
F.player('traveler')
WALK = dict(traveler=dict(mainhand='minecraft:lantern'))
SWORD = dict(traveler=dict(mainhand='minecraft:diamond_sword', offhand='minecraft:shield'))
F.shot('stroll', 4.5, ['traveler'], 'full', start=-60, up=11, side=.4, push=.1, light=dict(key=[-60, 24]), walk=dict(traveler=[(0, -1, -4), (4.5, 2, 4.5)]), wear=WALK, title='The End, overhauled', text='A second sample, filmed in the game')
F.shot('look', 3.5, ['traveler'], 'medium', start=-35, side=.6, push=.12, light=dict(key=[-60, 26]), walk=dict(traveler=[(0, 0, -.6), (1.4, 0, 0)]), wear=WALK,
       aim=dict(traveler=[(0, [0, 1.5, 6]), (1.3, [0, 1.5, 6]), (2, [-4, 2.6, 5]), (2.7, [-4, 2.6, 5]), (3.2, [3, 1.2, 6])]))
F.shot('grazer', 4, ['traveler', 'grazer'], 'full', start=-75, up=5, push=.1, light=dict(key=[-60, 26]), cast=[('grazer', 'endoverhaul:breath_grazer', [0, 2], 180)],
       walk=dict(traveler=[(0, 0, -4), (3, 0, -1.2), (4, 0, -1.2)]), aim=dict(traveler=[(0, 'grazer')]), wear=WALK)
F.shot('ready', 2.5, ['traveler'], 'medium', start=-35, side=.5, push=.1, light=dict(key=[-55, 28]), walk=dict(traveler=[(0, 0, -.5), (2.5, 0, .5)]), wear=SWORD)
F.shot('fight', 3.1, ['traveler', 'foe'], 'full', start=80, push=.1, cast=[('foe', 'endoverhaul:seam_crawler', [0, 4], 180, 'Health:24f')],
       walk=dict(traveler=[(0, 0, -.6), (.9, 0, 1), (1.7, 0, 1.6), (3.1, 0, 1.6)]), aim=dict(traveler=[(0, 'foe')]), wear=SWORD,
       does=[(.9, 'traveler', 'attack', 'foe', 'right'), (1.7, 'traveler', 'attack', 'foe', 'left'), (2.4, 'traveler', 'attack', 'foe', 'slam')], keep=2.7)
F.shot('keeper', 4, ['keeper'], 'full', start=20, up=-3, push=.12, light=dict(key=[70, 30]), cast=[('keeper', 'endoverhaul:threshold_keeper', [0, 5], 180)],
       walk=dict(traveler=[(0, 1, -5), (4, 1, -4.4)]), aim=dict(traveler=[(0, 'keeper')]), wear=SWORD)
F.shot('charge', 1.6, ['traveler'], 'full', start=80, up=6, side=-.3, light=dict(key=[60, 26]), walk=dict(traveler=[(0, 0, -3), (1.6, 0, 5)]), aim=dict(traveler=[(0, [0, 3, 8])]), wear=SWORD)
F.shot('clash', 3.4, ['traveler', 'keeper'], 'full', start=80, up=2, push=.08, light=dict(key=[70, 28]), cast=[('keeper', 'endoverhaul:threshold_keeper', [0, 4], 180, 'Phase:1,PullCooldown:200,GlareCooldown:200,SweepCooldown:45')],
       walk=dict(traveler=[(0, 0, -1.6), (.9, 0, .4), (1.4, 0, .2), (2.1, 0, -1.4), (3.2, 0, -1.7)]), aim=dict(traveler=[(0, 'keeper')]), wear=SWORD, does=[(.9, 'traveler', 'attack', 'keeper', 'wide')])
