"""Elytra dives from one layer of the End into the next, for trailer.py: out of the High Roost, past the land and into the deep, in one take; and off the edge of the land (seed 20261214).
Places here are the world's own. The way down is free: between the crags of the Roost, then a gap 70 blocks wide in the land at 4224 57 3572."""
import math
from studio import Film, LOOKS
A = [4224, 60, 3572]
F = Film('trailer_dive', at=A, light='low', gametime=40000)
F.player('traveler', light=7)
F.glider('flyer', light=8)


def way(*keys): return [(t, x - A[0], y - A[1], z - A[2]) for t, x, y, z in keys]


DOWN = way((-1, 4096, 425, 3446), (0, 4104, 421, 3456), (2, 4132, 402, 3486), (3.8, 4162, 350, 3514), (5.2, 4190, 262, 3540), (6.7, 4210, 158, 3560), (8.2, 4225, 52, 3574), (9.4, 4240, -8, 3589), (10.4, 4260, -30, 3608), (12, 4302, -34, 3646), (13.5, 4344, -31, 3682), (14.5, 4370, -28, 3702))
F.room('through', 13, eye=[(0, -4.4, 1.6, 2.8), (2, -4.2, 2.6, -2), (3.8, -2.2, 4, -2.2), (7.6, -1.5, 4.3, -1.7), (9.2, -2.3, 3.8, -2.3), (10.6, -3.6, 1.8, -3.4), (13, -3.6, 1.2, -4)], look=[0, .2, 0], eyeOf='flyer', atOf='flyer', fov=74, preroll=2, light=dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.003), fly=dict(flyer=DOWN),
       far=16, title='Three layers', text='One dive.')
# the same way down at an Elytra's own pace, with an S in the open air: nothing left out, 455 blocks. Aileron (soar) leans the picture into its turns
FALL = way((-2, 4080, 427, 3432), (0, 4104, 421, 3456), (2.6, 4136, 402, 3490), (5.2, 4170, 352, 3516), (7, 4196, 306, 3524), (8.8, 4204, 258, 3548), (10.6, 4188, 208, 3576), (12.4, 4180, 160, 3560), (14.2, 4204, 112, 3552), (16.2, 4225, 52, 3574), (18, 4238, 6, 3589), (19.6, 4256, -22, 3606), (21.4, 4290, -34, 3632), (23.4, 4332, -33, 3672), (25.4, 4370, -28, 3702), (27, 4396, -26, 3722))
F.room('fall', 24.5, eye=[(0, 1.4, 1, -5), (4, 0, 1.6, -4.6), (7, -1.6, 1.8, -4.2), (11, 1.4, 2.2, -4.4), (15, 0, 2.6, -4.2), (19, -1.2, 1.6, -4.6), (24.5, 1.8, .9, -4.4)], look=[0, .3, 1.5], eyeOf='flyer', atOf='flyer', eyeLocal=1, atLocal=1, fov=80, soar=3, preroll=2, light=dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.003),
       fly=dict(flyer=FALL), far=24)
OFF = way((-1, 4036, 78, 3938), (0, 4042, 74, 3950), (1.4, 4052, 70, 3970), (2.2, 4059, 60, 3983), (3.2, 4072, 26, 3999), (4.2, 4088, -10, 4018), (5, 4102, -28, 4036), (6, 4118, -35, 4058), (7, 4132, -34, 4080))
F.room('edge', 6, eye=[(0, 3.4, .4, 5), (1.6, 4, -2, 4.6), (3, 4, -3.4, 3), (4.4, 3, .6, -3), (6, -1.6, 1.8, -4.4)], look=[0, .2, 0], eyeOf='flyer', atOf='flyer', fov=76, preroll=2, light=dict(LOOKS['low'], fill=.5, exposure=1.25, haze=.003), fly=dict(flyer=OFF),
       far=12, title='Over the edge', text='The deep is right under you.')
POT = [3100, 59, 3117]  # in a Chorus Grove, as in pl_grove
F.room('drink', 5, at=POT, eye=[(0, -2.7, 1.5, -1.9), (2.2, -2.5, 1.45, -1.7), (3.2, -3, 1.7, -2.6), (5, -3.2, 1.8, -3)], look=[(0, -.6, 1.05, .8), (2.2, -.6, 1.1, .8), (3.4, 1.4, 1, 4), (5, 3, 1.2, 9)], fov=52, light=dict(key=[60, 30], fill=.5, exposure=1.1), wear=dict(traveler=dict(mainhand='minecraft:potion[minecraft:potion_contents={potion:"minecraft:swiftness"}]')),
       walk=dict(traveler=[(0, -.7, .8), (2.4, -.7, .8), (3.2, 1, 3.4), (5, 6.5, 14)]), aim=dict(traveler=[(0, [-2, 1.5, -3]), (2, [-2, 1.5, -3]), (2.6, [9.4, 1.4, 20])]), does=[(.3, 'traveler', 'use')], act=dict(traveler=[(.75, 'drink'), (2.1, 'rest')]),
       title='A potion', text='Speed, brewed on the spot.')
SKY = dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.003)
CHASE = dict(look=[0, .2, 0], eyeOf='flyer', atOf='flyer', preroll=2, light=SKY, far=12)
F.lifted('rider', light=7)
F.room('ribbon', 5, eye=[(0, 3.4, 1.6, -3.4), (2.4, 4.2, 1.8, -.6), (5, 4.4, 2, 1.4)], fov=72, fly=dict(flyer=way((-1, -5332, 90, 466), (0, -5350, 87, 478), (1.6, -5376, 83, 494), (2.6, -5394, 80, 500), (4, -5418, 76, 520), (5, -5438, 74, 540), (6, -5456, 74, 556))), title='The Ribbons', **CHASE)
F.room('kelp', 5, eye=[(0, 4, 1.8, -2.6), (5, 4.6, 1.6, .6)], fov=74, fly=dict(flyer=way((-1, 1072, 92, -412), (0, 1050, 86, -408), (1.6, 1016, 78, -400), (3.2, 982, 76, -392), (5, 942, 72, -384), (6, 920, 68, -380))), title='The Void Kelp Forest', **CHASE)
F.room('bell', 5, eye=[(0, -4, -2.4, -3), (5, -4.4, -1.8, -1.6)], fov=76, fly=dict(flyer=way((-1, 936, -22, -430), (0, 950, -23, -418), (1.6, 972, -23, -399), (3.2, 994, -19, -380), (5, 1020, -8, -356), (6, 1034, 0, -344))), title='A Kelp Bell', **dict(CHASE, light=dict(SKY, exposure=1.7)))
F.room('city', 4, eye=way((0, 3392, 142, -1184), (4, 3384, 139, -1190)), look=way((0, 3290, 121, -1245), (4, 3290, 121, -1245)), fov=52, light=SKY, far=14, walk=dict(traveler=[(0, 0, -300, 0)]), title='End City')
F.room('across', 4.5, eye=way((0, 3298, 128, -1236), (.8, 3299, 134, -1236), (3.4, 3320, 139, -1236), (4.5, 3320, 138.5, -1237)), look=way((0, 3286.5, 128, -1245.5), (.8, 3288, 133.6, -1245.5), (3.4, 3325, 133.4, -1245.5), (4.5, 3329, 128, -1245.5)), fov=62, light=SKY,
       walk=dict(rider=way((-1, 3286.5, 125, -1245.5), (0, 3286.5, 125, -1245.5), (.5, 3286.5, 131, -1245.5), (.8, 3288, 133.4, -1245.5), (3.3, 3323, 133.4, -1245.5), (3.9, 3327.5, 126, -1245.5), (4.5, 3329, 126, -1245.5))), aim=dict(rider=[(0, [3340 - A[0], 130 - A[1], -1245.5 - A[2]])]), carried=dict(rider=[(0, 3.7)]), title='To the ship')
FEN = [3110, 58, -1190]  # a Breath Fen with two pools
F.room('fen', 4.5, at=FEN, eye=[(0, -17, 6.6, 1), (4.5, -14.5, 5.6, 2)], look=[4, -1, 7], fov=60, light=dict(key=[-35, 40], fill=.5, exposure=1.15), walk=dict(traveler=[(0, -8.6, 1), (4.5, -2.4, 4.4)]),
       cast=[('g1', 'endoverhaul:breath_grazer', [2, 3.6], 60), ('g2', 'endoverhaul:breath_grazer', [5.4, 5.6], 130), ('frog', 'endoverhaul:tear_frog', [-3, 7.4], -60)], title='A Breath Fen')
# flights as whoever has Aileron sees them: from right behind, the picture leaning into each turn
LEAN = dict(eyeLocal=1, atLocal=1, soar=4, eyeOf='flyer', atOf='flyer', eye=[(0, .8, .9, -4.6), (6, -.6, 1.2, -4.2)], look=[0, .3, 1.5], fov=80, preroll=2, far=12)
F.room('kelpfly', 5.5, light=dict(SKY, exposure=.8), fly=dict(flyer=way((-2, 1096, 98, -416), (0, 1050, 86, -408), (1.6, 1016, 78, -400), (3.2, 982, 76, -392), (5, 942, 72, -384), (6.5, 908, 66, -378))), trail=dict(flyer=[(-2, 1)]), **LEAN)
F.room('ribbonfly', 5.5, light=SKY, fly=dict(flyer=way((-2, -5306, 94, 452), (0, -5350, 87, 478), (1.6, -5376, 83, 494), (2.6, -5394, 80, 500), (4, -5418, 76, 520), (5, -5438, 74, 540), (6.5, -5464, 74, 562))), **LEAN)
CROWN = [3343, 62, 2015]
def swing(t):  # over the crowns in wide bends, forty degrees to each side
    along, aside = 15 * t, 11 * math.sin(t * math.pi / 2.2)
    return (t, -44 + .55 * along + .83 * aside + CROWN[0] - A[0], 31 - 2.2 * t + .28 * t * t + CROWN[1] - A[1], 42 - .83 * along + .55 * aside + CROWN[2] - A[2])
F.room('crownfly', 5.5, light=dict(key=[60, 30], fill=.5, exposure=1), fly=dict(flyer=[swing(-2 + i * .5) for i in range(18)]), **dict(LEAN, soar=5))
# Aileron's launch: crouched on a campfire until it is charged, then thrown up in smoke and flames. The fire is lit just after builds=1 has kept the land, and put out by the launch itself
HEARTH = [4100, 82, 3947]
FIRE = [(-1.05, f'execute in minecraft:the_end run setblock {HEARTH[0]} {HEARTH[1]} {HEARTH[2]} minecraft:campfire')]
F.player('camper', light=8)
sparks = lambda a, b: [(a + i * .1, f'execute in minecraft:the_end run particle minecraft:{("flame", "smoke")[i % 2]} {HEARTH[0] + .5} {HEARTH[1] + 1} {HEARTH[2] + .5} .7 .6 .7 .02 6') for i in range(int((b - a) * 10))]
puff = [(2.9, f'execute in minecraft:the_end run playsound minecraft:item.firecharge.use player @a {HEARTH[0]} {HEARTH[1]} {HEARTH[2]} 1 .8')]
F.room('charge', 3, at=HEARTH, builds=1, eye=[(0, 3, 1.7, -3.2), (3, 2.4, 1.4, -2.6)], look=[(0, 0, 1.1, 0), (3, 0, 1.2, 0)], fov=54, light=dict(key=[60, 25], fill=.5, exposure=1), walk=dict(camper=[(0, -1, 1), (.7, 0, 0), (3, 0, 0)]), aim=dict(camper=[(0, [10, 5, -12])]), wear=dict(camper=dict(chest='minecraft:elytra')),
       does=[*FIRE, (.9, 'camper', 'crouch', dict(on=1)), *sparks(1.1, 3), *puff])
UP = [(t, x + HEARTH[0] - A[0], y + HEARTH[1] - A[1], z + HEARTH[2] - A[2]) for t, x, y, z in ((-1, 0, -60, 0), (-.05, 0, -4, 0), (0, 0, 1, 0), (.4, .6, 12, -.6), (.9, 3, 25, -3), (1.5, 9, 36, -9), (2.2, 20, 42, -20), (3, 34, 41, -34), (4, 52, 34, -52))]
F.room('launch', 3.4, eyeOf='flyer', atOf='flyer', eye=[(0, -5, 1.4, 6), (1.2, -4.4, 2.6, 5), (3.4, -4.4, 1.6, 4.4)], look=[0, .2, 0], fov=78, preroll=.6, light=dict(key=[60, 25], fill=.5, exposure=1), does=[(-.5, FIRE[0][1]), (3.3, FIRE[0][1].replace('campfire', 'air'))], fly=dict(flyer=UP), blast=dict(flyer=[(0, 1.3)]), trail=dict(flyer=[(.8, 3.4)]), far=12)
