"""Elytra dives from one layer of the End into the next, for trailer.py: out of the High Roost, past the land and into the deep, in one take; and off the edge of the land (seed 20261214).
Places here are the world's own. The way down is free: between the crags of the Roost, then a gap 70 blocks wide in the land at 4224 57 3572."""
import math
from studio import Film, LOOKS
A = [4224, 60, 3572]
F = Film('trailer_dive', at=A, light='low', gametime=40000)
F.player('traveler', light=7)
F.glider('flyer', light=8, bank=1.2)


def way(*keys): return [(t, x - A[0], y - A[1], z - A[2]) for t, x, y, z in keys]


DOWN = way((-1, 4096, 425, 3446), (0, 4104, 421, 3456), (2, 4132, 402, 3486), (3.8, 4162, 350, 3514), (5.2, 4190, 262, 3540), (6.7, 4210, 158, 3560), (8.2, 4225, 52, 3574), (9.4, 4240, -8, 3589), (10.4, 4260, -30, 3608), (12, 4302, -34, 3646), (13.5, 4344, -31, 3682), (14.5, 4370, -28, 3702))
F.room('through', 13, eye=[(0, -4.4, 1.6, 2.8), (2, -4.2, 2.6, -2), (3.8, -2.2, 4, -2.2), (7.6, -1.5, 4.3, -1.7), (9.2, -2.3, 3.8, -2.3), (10.6, -3.6, 1.8, -3.4), (13, -3.6, 1.2, -4)], look=[0, .2, 0], eyeOf='flyer', atOf='flyer', fov=74, preroll=2, light=dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.003), fly=dict(flyer=DOWN),
       far=16, title='Three layers', text='One dive.')
POT = [3100, 59, 3117]  # in a Chorus Grove, as in pl_grove
F.room('drink', 5, at=POT, eye=[(0, -2.7, 1.5, -1.9), (2.2, -2.5, 1.45, -1.7), (3.2, -3, 1.7, -2.6), (5, -3.2, 1.8, -3)], look=[(0, -.6, 1.05, .8), (2.2, -.6, 1.1, .8), (3.4, 1.4, 1, 4), (5, 3, 1.2, 9)], fov=52, light=dict(key=[60, 30], fill=.5, exposure=1.1), wear=dict(traveler=dict(mainhand='minecraft:potion[minecraft:potion_contents={potion:"minecraft:swiftness"}]')),
       walk=dict(traveler=[(0, -.7, .8), (2.4, -.7, .8), (3.2, 1, 3.4), (5, 6.5, 14)]), aim=dict(traveler=[(0, [-2, 1.5, -3]), (2, [-2, 1.5, -3]), (2.6, [9.4, 1.4, 20])]), does=[(.3, 'traveler', 'use')], act=dict(traveler=[(.75, 'drink'), (2.1, 'rest')]),
       title='A potion', text='Speed, brewed on the spot.')
SKY = dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.003)
CHASE = dict(look=[0, .2, 0], eyeOf='flyer', atOf='flyer', preroll=2, light=SKY, far=12)
F.lifted('rider', light=7)
F.room('ribbon', 5, eye=[(0, 3.4, 1.6, -3.4), (2.4, 4.2, 1.8, -.6), (5, 4.4, 2, 1.4)], fov=72, fly=dict(flyer=way((-1, -5332, 90, 466), (0, -5350, 87, 478), (1.6, -5376, 83, 494), (2.6, -5394, 80, 500), (4, -5418, 76, 520), (5, -5438, 74, 540), (6, -5456, 74, 556))), title='The Ribbons', **CHASE)
F.room('kelp', 5, eye=[(0, 4, 1.8, -2.6), (5, 4.6, 1.6, .6)], fov=74, fly=dict(flyer=way((-1, 1072, 92, -412), (0, 1050, 86, -408), (1.6, 1016, 78, -400), (3.2, 982, 76, -392), (5, 942, 72, -384), (6, 920, 68, -380))), title='The Void Kelp Forest', **CHASE)
F.room('city', 4, eye=way((0, 3392, 142, -1184), (4, 3384, 139, -1190)), look=way((0, 3290, 121, -1245), (4, 3290, 121, -1245)), fov=52, light=SKY, far=14, walk=dict(traveler=[(0, 0, -300, 0)]), title='End City')
F.room('across', 4.5, eye=way((0, 3298, 128, -1236), (.8, 3299, 134, -1236), (3.4, 3320, 139, -1236), (4.5, 3320, 138.5, -1237)), look=way((0, 3286.5, 128, -1245.5), (.8, 3288, 133.6, -1245.5), (3.4, 3325, 133.4, -1245.5), (4.5, 3329, 128, -1245.5)), fov=62, light=SKY,
       walk=dict(rider=way((-1, 3286.5, 125, -1245.5), (0, 3286.5, 125, -1245.5), (.5, 3286.5, 131, -1245.5), (.8, 3288, 133.4, -1245.5), (3.3, 3323, 133.4, -1245.5), (3.9, 3327.5, 126, -1245.5), (4.5, 3329, 126, -1245.5))), aim=dict(rider=[(0, [3340 - A[0], 130 - A[1], -1245.5 - A[2]])]), carried=dict(rider=[(0, 3.7)]), title='To the ship')
FEN = [3110, 58, -1190]  # a Breath Fen with two pools
F.room('fen', 4.5, at=FEN, eye=[(0, -17, 6.6, 1), (4.5, -14.5, 5.6, 2)], look=[4, -1, 7], fov=60, light=dict(key=[-35, 40], fill=.5, exposure=1.15), walk=dict(traveler=[(0, -8.6, 1), (4.5, -2.4, 4.4)]),
       cast=[('g1', 'endoverhaul:breath_grazer', [2, 3.6], 60), ('g2', 'endoverhaul:breath_grazer', [5.4, 5.6], 130), ('frog', 'endoverhaul:tear_frog', [-3, 7.4], -60)], title='A Breath Fen')
# Flights, all seen by a camera of the film's own: it stands where the flyer passes, or goes along beside it. The flyer leans into every bend (bank)
def smooth(keys, t):
    """The way through these keys, as the director goes it (Curve.java)."""
    i = max(0, min(len(keys) - 2, sum(k[0] <= t for k in keys) - 1)); a, b = keys[i], keys[i + 1]; h = b[0] - a[0]; u = (t - a[0]) / h
    slope = lambda j, c: (keys[min(len(keys) - 1, j + 1)][c] - keys[max(0, j - 1)][c]) / (keys[min(len(keys) - 1, j + 1)][0] - keys[max(0, j - 1)][0])
    return [(2 * u ** 3 - 3 * u * u + 1) * a[c] + (u ** 3 - 2 * u * u + u) * h * slope(i, c) + (3 * u * u - 2 * u ** 3) * b[c] + (u ** 3 - u * u) * h * slope(i + 1, c) for c in (1, 2, 3)]


def weave(keys, aside=5, period=3.4, start=0.0, step=.25):
    """The same way in bends: {aside} blocks to each side of it, there and back in {period} seconds."""
    out = []; n = round((keys[-1][0] - keys[0][0]) / step)
    for i in range(n + 1):
        t = keys[0][0] + i * step; x, y, z = smooth(keys, t); a, b = smooth(keys, max(keys[0][0], t - .4)), smooth(keys, min(keys[-1][0], t + .4)); dx, dz = b[0] - a[0], b[2] - a[2]; d = math.hypot(dx, dz) or 1
        off = aside * math.sin((t - start) * 2 * math.pi / period); out.append((round(t, 3), x - dz / d * off, y, z + dx / d * off))
    return out


def flight(name, dur, fly, eye, look=(0, .2, 0), beside=1, **more):
    """{beside}: the camera's places count from the flyer; else they are the world's, and it only turns after them."""
    F.room(name, dur, eye=eye if beside else way(*eye), look=list(look), atOf='flyer', fly=dict(flyer=fly), **{**dict(preroll=2, light=SKY, far=14, fov=60), **({'eyeOf': 'flyer'} if beside else {}), **more})


CROWNS = weave(way((-2, 3299, 93, 2070), (0, 3322, 88, 2036), (2, 3345, 83, 2002), (4, 3368, 79, 1968), (6.5, 3396, 76, 1925)), 7, 3.6)
flight('crownfly', 5.5, CROWNS, [(0, 5.5, 1.2, -6), (2.6, 6.5, 1.8, -1), (5.5, 5, .6, 4)], light=dict(key=[60, 30], fill=.5, exposure=1))
KELPS = weave(way((-2, 1096, 98, -416), (0, 1050, 86, -408), (1.6, 1016, 78, -400), (3.2, 982, 76, -392), (5, 942, 72, -384), (6.5, 908, 66, -378)), 5, 3.2)
flight('kelpfly', 5.5, KELPS, [(0, -7, .6, 3), (2.6, -6, 1.6, 5.4), (5.5, -3, 1, 6.6)], light=dict(SKY, exposure=.8))
RIBBONS = weave(way((-2, -5306, 94, 452), (0, -5350, 87, 478), (1.6, -5376, 83, 494), (2.6, -5394, 80, 500), (4, -5418, 76, 520), (5, -5438, 74, 540), (6.5, -5464, 74, 562)), 6, 3.4)
flight('ribbonfly', 5.5, RIBBONS, [(0, -5404, 84, 508), (5.5, -5403, 83.4, 509)], beside=0, fov=[(0, 11), (1.4, 17), (2.5, 52), (5.5, 40)])
BELL = weave(way((-2, 914, -22, -447), (0, 950, -23, -418), (1.6, 972, -23, -399), (3.2, 994, -19, -380), (5, 1020, -10, -356), (6.5, 1040, -4, -338)), 4, 3.2)
flight('bell', 5, BELL, [(0, -5.4, -1.6, -2), (2.6, -5, 1, -3.6), (5, -2.4, 2, -5.4)], light=dict(SKY, exposure=1.7), title='A Kelp Bell')
OFF = way((-2, 4024, 97, 3915), (0, 4036, 92, 3938), (1, 4046, 88, 3956), (1.9, 4056, 72, 3976), (2.8, 4068, 40, 3993), (3.8, 4082, 4, 4010), (4.8, 4100, -24, 4032), (6, 4124, -33, 4066), (7.5, 4160, -34, 4112))
flight('edge', 6, OFF, [(0, 6, 1, 7), (1.8, 7, -3, 6), (3.2, 6.4, -5, 2), (4.4, 5, 0, -4), (6, -3, 2, -6)], light=dict(LOOKS['low'], fill=.5, exposure=1.25, haze=.003), title='Over the edge', text='The deep is right under you.')
# the whole way down through the three layers: nothing left out, over 450 blocks, with an S in the open air. The camera falls along: beside, over it with the land coming up, then under it with the land going away
FALL = way((-2, 4078, 428, 3430), (0, 4104, 421, 3456), (1.8, 4136, 402, 3490), (3.4, 4170, 352, 3516), (4.4, 4196, 306, 3524), (5.5, 4204, 258, 3548), (6.9, 4188, 208, 3576), (8.6, 4180, 160, 3560), (10.1, 4204, 112, 3552), (11.5, 4225, 52, 3574), (12.6, 4238, 6, 3589), (13.5, 4256, -22, 3606), (14.6, 4290, -34, 3632), (15.9, 4332, -33, 3672), (17.2, 4370, -28, 3702))
flight('fall', 15.5, FALL, [(0, -4.6, 1, 4.6), (2, -4.6, 2.4, 1.6), (3.4, -2.6, 4.4, -2.4), (5, -4.4, .8, -2.8), (7.2, -1, 5.4, -2.2), (10, 3, 5, -1), (11.4, 4.6, 1.8, -2.4), (12.5, 4.4, -3.6, -1), (13.4, 4.8, -1.6, 2), (15.5, 5.6, 1, 4.4)], fov=70, light=dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.003), far=24)
# off a campfire, charged and thrown up in flames, as Aileron has it
HEARTH = [4100, 82, 3947]
FIRE = lambda b: f'execute in minecraft:the_end run setblock {" ".join(map(str, HEARTH))} minecraft:{b}'
F.player('camper', light=8)
sparks = lambda a, b: [(a + i * .1, f'execute in minecraft:the_end run particle minecraft:{("flame", "smoke")[i % 2]} {HEARTH[0] + .5} {HEARTH[1] + 1} {HEARTH[2] + .5} .7 .6 .7 .02 6') for i in range(int((b - a) * 10))]
F.room('charge', 3, at=HEARTH, builds=1, eye=[(0, 3, 1.7, -3.2), (3, 2.4, 1.2, -2.6)], look=[(0, 0, 1.1, 0), (3, 0, 1.2, 0)], fov=54, light=dict(key=[60, 25], fill=.5, exposure=1), walk=dict(camper=[(0, -1, 1), (.7, 0, 0), (3, 0, 0)]), aim=dict(camper=[(0, [10, 5, -12])]), wear=dict(camper=dict(chest='minecraft:elytra')),
       does=[(-1.05, FIRE('campfire')), (.9, 'camper', 'crouch', dict(on=1)), *sparks(1.1, 3), (2.9, f'execute in minecraft:the_end run playsound minecraft:item.firecharge.use player @a {" ".join(map(str, HEARTH))} 1 .8')])
at_hearth = lambda t, x, y, z: (t, HEARTH[0] + .5 + x, HEARTH[1] + y, HEARTH[2] + .5 + z)
UP = way(*[at_hearth(*k) for k in ((-1, 0, -60, 0), (-.05, 0, -4, 0), (0, 0, 1, 0), (.4, .6, 12, -.6), (.9, 3, 25, -3), (1.5, 9, 36, -9), (2.1, 20, 41, -14), (2.8, 35, 40, -10), (3.5, 49, 37, 2), (4.2, 58, 34, 17), (5, 66, 31, 33))])
flight('launch', 4, UP, [(0, -5, .6, 6), (.8, -5, -2.6, 5), (2, 4, 1.6, 5), (4, 6, 1.2, 3)], fov=72, preroll=.6, light=dict(key=[60, 25], fill=.5, exposure=1), does=[(-.5, FIRE('campfire')), (3.9, FIRE('air'))], blast=dict(flyer=[(0, 1.3)]), trail=dict(flyer=[(.8, 4)]))
