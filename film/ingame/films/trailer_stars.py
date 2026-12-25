"""The Lattice and the spyglass, for trailer.py: a flight between the stars (trip: the camera's player is on a real one, the traveler flies before it), and the Overworld's night sky through a spyglass with First-sight (scope).
Without a light pack: those paint a sky of their own over the Lattice's."""
import math
from studio import Film
F = Film('trailer_stars', at=[0, 100, 0], pack='none', light='low', setup=['time set 18000', 'weather clear'])  # where the game keeps whoever flies there; only the sky moves
F.player('traveler', light=7)
F.glider('flyer', light=13)


def to(yaw, high, far=20): return [far * math.cos(math.radians(yaw)) * math.cos(math.radians(high)), far * math.sin(math.radians(high)), far * math.sin(math.radians(yaw)) * math.cos(math.radians(high))]


LATTICE = dict(dim='endoverhaul:lattice', light={})
TRIP = [9000, 9000, 1200, 1100]  # toward the middle of the End, where the Eye hangs: along yaw 225
way = lambda t, k, up=0: (t, *(a + b for a, b in zip(to(225, 0, k), (0, up, 0))))
F.room('lattice', 6, eye=[(0, .6, 1, 3.4), (6, 1.4, 1.5, 3.2)], look=[(0, *to(223, -17)), (6, *to(223, -14))], fov=74, trip=[*TRIP, 60], fly=dict(flyer=[way(-2, -.6), way(0, 0), way(6, 1.8, .3), way(7.5, 2.2, .4)]), **LATTICE)
# what stands over the middle: there while one looks past it, gone two seconds after one looks at it. That is the game's own doing, so the camera only turns
F.room('eye', 6.4, eye=[(0, .6, 1, 3.4), (7, 1.2, 1.3, 3.2)], look=[(0, *to(196, 12)), (1.6, *to(200, 13)), (3, *to(222, 29)), (7, *to(225, 36))], fov=66, trip=[12500, 12500, 1200, 1100, 60], fly=dict(flyer=[way(-2, -.6), way(0, 0), way(7, 1.6, .3), way(8.5, 2, .4)]), **LATTICE)
F.room('scope', 5, at=[500, 160, 454], dim='minecraft:overworld', eye=[0, 0, 0], look=[(0, *to(152, 19)), (1.6, *to(158.4, 16.9)), (2.6, *to(159, 16.6)), (5, *to(159.1, 16.6))], fov=6.4, scope=1, light={})
