"""A fight on the roof of an End City, by its altar, and the way down again, for trailer.py (seed 20261214; stage.py ask "cities 3300 -1240 6": altar at 3240 157 -1244, a floor of 7 by 7 round it, 100 blocks over the land)."""
from studio import Film, LOOKS
A = [3240, 157, -1244]
F = Film('trailer_city', at=A, music='domain_what_sleeps', light=dict(LOOKS['low'], fill=.6, exposure=1), gametime=40000)
F.player('traveler', light=8)
SW = dict(traveler=dict(mainhand='minecraft:diamond_sword', offhand='minecraft:shield'))
STAY = 'PersistenceRequired:1b,UUID:[I;8,8,8,%d]'

# two Shulkers on the roof: it takes one bolt on the shield, then goes for the nearer
F.room('roof', 6.5, eye=[(0, -3.4, 2.5, 9.6), (6.5, -2.2, 2.1, 8.8)], look=[(0, .3, 1, 2.4), (6.5, .6, .9, 2.6)], fov=56, preroll=4, far=16, cast=[('box', 'minecraft:shulker', [2, 3], 90, STAY % 1 + ',Health:14f'), ('far', 'minecraft:shulker', [0, -3], 0, STAY % 2)],
       walk=dict(traveler=[(0, -2.3, 3.2), (1.6, -2.1, 3.2), (2.4, .3, 3.2), (4.5, .4, 3.1), (5.4, -.7, 3.4), (6.5, -.8, 3.4)]), aim=dict(traveler=[(0, 'box'), (4.7, 'box'), (5.2, 'far')]), wear=SW,
       does=[(2.5, 'traveler', 'attack', 'box'), (3.3, 'traveler', 'attack', 'box'), (4.1, 'traveler', 'attack', 'box')])
# off the edge of the roof, wings out, down past the towers to the ship; a camera of the film's own goes along
F.glider('flyer', light=8, bank=1.2)
off = [(t, x - A[0], y - A[1], z - A[2]) for t, x, y, z in ((-2, 3214, 167, -1243), (0, 3236, 162, -1246), (1, 3250, 155, -1250), (2, 3271, 144, -1257), (3, 3297, 137, -1261), (4, 3324, 136, -1256), (5.2, 3354, 137, -1243), (6.5, 3384, 137, -1226))]
F.room('off', 4.5, eye=[(0, 5.6, .6, 4.4), (2, 6, 1.6, 3), (4.5, 6.4, 1, -1)], look=[0, .2, 0], eyeOf='flyer', atOf='flyer', fov=66, preroll=2, light=dict(LOOKS['low'], fill=.6, exposure=1), far=16, fly=dict(flyer=off))
