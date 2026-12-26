"""The trailer's moments of the Great Crab: the acts of `films/great_crab.py` in the same place, turned round, so that the Parasols of the Chorus Grove and its Eyrie stand behind it. (Seed 20261214.)"""
from studio import Film
from great_crab import E, STILL, act, ground
F = Film('trailer_bosses', at=[3360, 58, 2046], light=dict(key=[35, 34], exposure=.85, fill=.4), wait=70)
F.player('traveler', light=2)
CRAB = ('crab', E + 'great_crab', [0, -6], 0, STILL)
AT = dict(aim=dict(traveler=[(0, 'crab')]), far=16, builds=1,
          wear=dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield')))

# turn: held to the player, or it comes up facing wherever it last glanced
F.room('crab', 6.4, cast=[CRAB + (dict(turn=.01),)], eye=[(0, -7, 2.8, 10), (6.4, -5.6, 2.2, 8.4)], look=[(0, 0, 2.4, -2), (2, 0, 3, -4), (6.4, 0, 3.2, -5)], fov=60, walk=dict(traveler=[(0, 0, 0, 3), (2.3, 0, 0, 3), (3.2, -.3, 0, 4.8)]),
       does=ground() + [act(-.05, 1, 'arrive')], **AT)
F.room('claw', 3.4, cast=[CRAB], eye=[(0, -8.5, 2.6, 5), (3.4, -8, 2.3, 4.4)], look=[0, 2.6, -3], fov=62, walk=dict(traveler=[(0, -1.5, 0, 0), (.7, -1.5, 0, .4), (1.2, 2.6, 0, 1), (1.9, 1.8, 0, -1.2)]),
       does=ground() + [act(-.15, 2, 'slam'), (2.2, 'traveler', 'attack', 'crab', 'right'), (2.8, 'traveler', 'attack', 'crab', 'left')], **AT)
