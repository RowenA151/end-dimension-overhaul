"""A spyglass raised to the Overworld's night sky, for trailer.py; what it shows is trailer_stars' shot scope. On the hill of act_hill."""
from studio import Film
import act_hill as H
F = Film('trailer_night', at=H.F.at, setup=['time set 18000', 'gamerule doFireTick false', 'weather clear'], asks=H.CLEAR, light=dict(exposure=1.6))
F.player('traveler', light=9)
F.room('raise', 4, dim='minecraft:overworld', eye=[(0, -1.8, 1.7, -4.4), (4, -1.4, 1.4, -3)], look=[(0, 1, 2.2, 6), (4, 1.4, 3.6, 6)], fov=62, walk=dict(traveler=[(0, .8, -1.6), (1.2, 0, 0), (4, 0, 0)]), aim=dict(traveler=[(0, [2, 2, 20]), (1.6, [4, 9, 20])]), wear=dict(traveler=dict(mainhand='minecraft:spyglass')), does=[(1.9, 'traveler', 'use')])
