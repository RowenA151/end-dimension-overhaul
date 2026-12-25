"""A fight on the roof of an End City, by its altar, and the way down again, for trailer.py (seed 20261214; stage.py ask "cities 3300 -1240 6": altar at 3240 157 -1244, a floor of 7 by 7 round it, 100 blocks over the land)."""
from studio import Film, LOOKS
A = [3240, 157, -1244]
F = Film('trailer_city', at=A, music='domain_what_sleeps', light=dict(LOOKS['low'], fill=.6, exposure=1), gametime=40000)
F.player('traveler', light=8)
F.glider('flyer', light=8)
SW = dict(traveler=dict(mainhand='minecraft:diamond_sword', offhand='minecraft:shield'))
STAY = 'PersistenceRequired:1b,UUID:[I;8,8,8,%d]'

# two Shulkers on the roof: it takes one bolt on the shield, then goes for the nearer
F.room('roof', 6.5, eye=[(0, -3.4, 2.5, 9.6), (6.5, -2.2, 2.1, 8.8)], look=[(0, .3, 1, 2.4), (6.5, .6, .9, 2.6)], fov=56, preroll=4, far=16, cast=[('box', 'minecraft:shulker', [2, 3], 90, STAY % 1 + ',Health:14f'), ('far', 'minecraft:shulker', [0, -3], 0, STAY % 2)],
       walk=dict(traveler=[(0, -2.3, 3.2), (1.6, -2.1, 3.2), (2.4, .3, 3.2), (4.5, .4, 3.1), (5.4, -.7, 3.4), (6.5, -.8, 3.4)]), aim=dict(traveler=[(0, 'box'), (4.7, 'box'), (5.2, 'far')]), wear=SW,
       does=[(2.5, 'traveler', 'attack', 'box'), (3.3, 'traveler', 'attack', 'box'), (4.1, 'traveler', 'attack', 'box')])
# off the edge of the roof, wings out, down past the towers to the ship
F.room('off', 4.5, eye=[(0, -1.6, 1.4, -4.2), (4.5, 1.2, 1.2, -4.4)], look=[0, .4, 3], eyeOf='flyer', atOf='flyer', eyeLocal=1, atLocal=1, fov=76, soar=3, preroll=1, far=16,
       fly=dict(flyer=[(-1, -10, 6, -3), (0, 0, 4, -4), (1.2, 14, -3, -6), (2.6, 38, -16, -12), (4, 66, -22, -14), (5.5, 100, -20, -8)]))
