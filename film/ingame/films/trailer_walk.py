"""The Void Kelp Forest from its edge, for trailer.py, and how its traveler comes by their wings: the cabin of the End Ship by the city of trailer_city (seed 20261214)."""
from studio import Film, LOOKS
A = [3341, 126, -1244]
F = Film('trailer_walk', at=A, light='low', gametime=40000)
F.player('traveler', light=8)
END = 'execute in minecraft:the_end run '
WINGS = (3341, 128, -1244)
F.room('kelp', 4.5, at=[950, 74, -386], eye=[(0, 74, 5, -16), (4.5, 66, 3.5, -14)], look=[0, 3, 0], fov=58, light=dict(LOOKS['low'], fill=.5, exposure=1), walk=dict(traveler=[(0, 0, 200, 0)]))
# the wings hang in the open cocoon of the cabin, as in pl_city
F.room('wings', 4.5, eye=[(0, -5.2, 2, -2.2), (4.5, -4.8, 1.9, -2)], look=[-.8, 1.6, .4], fov=62, light=dict(LOOKS['halls'], fill=.75, exposure=1.5), walk=dict(traveler=[(0, -6, -1, .4), (1.6, -2.4, -1, .4)]), aim=dict(traveler=[(0, [0, 2.4, 0]), (2.7, [0, 2.4, 0]), (3.4, [-4, 1.4, 3])]),
       does=[(-1, END + 'setblock %d %d %d endoverhaul:moth_cocoon[facing=west,stage=3]' % WINGS), (2.2, 'traveler', 'swing'), (2.2, 'traveler', 'touch', WINGS), (2.5, 'traveler', 'hold', dict(slot='chest', item='minecraft:elytra')), (2.5, 'traveler', 'hold', dict(item='minecraft:air'))])
