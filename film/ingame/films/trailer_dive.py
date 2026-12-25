"""Elytra dives from one layer of the End into the next, for trailer.py: out of the High Roost, past the land and into the deep, in one take; and off the edge of the land (seed 20261214).
Places here are the world's own. The way down is free: between the crags of the Roost, then a gap 70 blocks wide in the land at 4224 57 3572."""
from studio import Film, LOOKS
A = [4224, 60, 3572]
F = Film('trailer_dive', at=A, light='low', gametime=40000)
F.player('traveler', light=7)
F.glider('flyer', light=8)


def way(*keys): return [(t, x - A[0], y - A[1], z - A[2]) for t, x, y, z in keys]


DOWN = way((-1, 4096, 425, 3446), (0, 4104, 421, 3456), (2, 4132, 402, 3486), (3.8, 4162, 350, 3514), (5.2, 4190, 262, 3540), (6.7, 4210, 158, 3560), (8.2, 4225, 52, 3574), (9.4, 4240, -8, 3589), (10.4, 4260, -30, 3608), (12, 4302, -34, 3646), (13.5, 4344, -31, 3682), (14.5, 4370, -28, 3702))
F.room('through', 13, eye=[(0, -4.4, 1.6, 2.8), (2, -4.2, 2.6, -2), (3.8, -2.2, 4, -2.2), (7.6, -1.5, 4.3, -1.7), (9.2, -2.3, 3.8, -2.3), (10.6, -3.6, 1.8, -3.4), (13, -3.6, 1.2, -4)], look=[0, .2, 0], eyeOf='flyer', atOf='flyer', fov=74, preroll=2, light=dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.003), fly=dict(flyer=DOWN),
       far=16, title='Three layers', text='One dive.')
OFF = way((-1, 4036, 78, 3938), (0, 4042, 74, 3950), (1.4, 4052, 70, 3970), (2.2, 4059, 60, 3983), (3.2, 4072, 26, 3999), (4.2, 4088, -10, 4018), (5, 4102, -28, 4036), (6, 4118, -35, 4058), (7, 4132, -34, 4080))
F.room('edge', 6, eye=[(0, 3.4, .4, 5), (1.6, 4, -2, 4.6), (3, 4, -3.4, 3), (4.4, 3, .6, -3), (6, -1.6, 1.8, -4.4)], look=[0, .2, 0], eyeOf='flyer', atOf='flyer', fov=76, preroll=2, light=dict(LOOKS['low'], fill=.5, exposure=1.25, haze=.003), fly=dict(flyer=OFF),
       far=12, title='Over the edge', text='The deep is right under you.')
POT = [3100, 59, 3117]  # in a Chorus Grove, as in pl_grove
F.room('drink', 5, at=POT, eye=[(0, -2.4, 1.6, -2), (2.2, -2, 1.5, -1.7), (3.2, -3, 1.7, -2.6), (5, -3.2, 1.8, -3)], look=[(0, -.7, 1.3, .8), (2.2, -.7, 1.4, .8), (3.4, 1.4, 1.2, 4), (5, 3, 1.4, 9)], fov=56, light=dict(key=[60, 30], fill=.5, exposure=1.25), wear=dict(traveler=dict(mainhand='minecraft:potion[minecraft:potion_contents={potion:"minecraft:swiftness"}]')),
       walk=dict(traveler=[(0, -.7, .8), (2.4, -.7, .8), (3.2, 1, 3.4), (5, 6.5, 14)]), aim=dict(traveler=[(0, [-.4, 1.5, -3]), (2, [-.4, 1.5, -3]), (2.6, [5, 1.4, 11])]), does=[(.4, 'traveler', 'use'), (2.15, 'traveler', 'stop'), (2.2, 'traveler', 'hold', dict(slot='mainhand', item='minecraft:glass_bottle')), (2.1, 'effect give @e[tag=traveler] minecraft:speed 10 1')],
       title='A potion', text='Speed, brewed on the spot.')
