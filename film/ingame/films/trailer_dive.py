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
# flights with Aileron itself (AILERON=1 when the stage opens): the game's own player flies them, seen by its own camera. A way is only what it steers after
pilot = lambda *a, light=SKY, **how: F.pilot(*a, light=light, **how)
pilot('kelpfly', 5.5, (1096, 98, -416), (1068, 92, -400), (1036, 85, -414), (1008, 80, -388), (978, 77, -404), (948, 74, -376), (916, 70, -366), (880, 62, -384), light=dict(SKY, exposure=.8), speed=1.2, turn=8)
pilot('ribbonfly', 5.5, (-5306, 94, 452), (-5328, 91, 472), (-5353, 87, 474), (-5374, 84, 498), (-5396, 81, 497), (-5414, 78, 522), (-5438, 75, 532), (-5458, 72, 562), (-5490, 66, 584), speed=1.2, turn=8)
CROWN = [3343, 62, 2015]
def swing(t):  # low over the crowns in wide bends
    along, aside = 17 * t, 10 * math.sin(t * math.pi / 1.7)
    return (CROWN[0] - 44 + .55 * along + .83 * aside, CROWN[1] + 27 - 2.6 * t, CROWN[2] + 42 - .83 * along + .55 * aside)
pilot('crownfly', 5.5, *[swing(-2 + i * .35) for i in range(30)], light=dict(key=[60, 30], fill=.5, exposure=1), speed=1.2, turn=8)
# Aileron's launch: sneaking on a campfire until it is charged, then thrown up in smoke and flames; the jump key dashes on
HEARTH = [4100, 82, 3947]
at_hearth = lambda x, y, z: (HEARTH[0] + .5 + x, HEARTH[1] + .44 + y, HEARTH[2] + .5 + z)
pilot('launch', 6, at_hearth(0, 0, 0), at_hearth(3, 12, 1), at_hearth(9, 21, 4), at_hearth(20, 24, 10), at_hearth(40, 16, 22), at_hearth(75, 3, 46), at_hearth(110, 0, 70), light=dict(key=[60, 25], fill=.5, exposure=1), run=1.2, crouch=[-1, 2], turn=14, dash=[3.6],
      setup=[f'execute in minecraft:the_end run setblock {" ".join(map(str, HEARTH))} minecraft:campfire'], does=[(5.9, f'execute in minecraft:the_end run setblock {" ".join(map(str, HEARTH))} minecraft:air')])
# the whole way down through the three layers at an Elytra's own pace: nothing left out, over 450 blocks, with an S in the open air
pilot('fall', 15.5, (4080, 427, 3432), (4104, 421, 3456), (4136, 402, 3490), (4170, 352, 3516), (4196, 306, 3524), (4204, 258, 3548), (4188, 208, 3576), (4180, 160, 3560), (4204, 112, 3552), (4225, 52, 3574), (4238, 6, 3589), (4256, -22, 3606), (4290, -34, 3632), (4332, -33, 3672), (4370, -28, 3702), (4396, -26, 3722),
      (4430, -28, 3750), light=dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.003), speed=1, far=24, turn=7)
pilot('bell', 5, (900, -20, -452), (936, -22, -430), (950, -23, -418), (972, -23, -399), (994, -19, -380), (1020, -14, -356), (1050, -14, -330), light=dict(SKY, exposure=1.7), speed=1.5, dash=[1.2], charges=3, title='A Kelp Bell')
# over the edge of the land into the deep, seen from ahead
pilot('edge', 6, (4020, 98, 3906), (4030, 95, 3926), (4042, 92, 3950), (4052, 86, 3970), (4060, 62, 3984), (4072, 26, 3999), (4088, -10, 4018), (4104, -28, 4038), (4122, -33, 4062), (4144, -34, 4096), (4160, -34, 4120), light=dict(LOOKS['low'], fill=.5, exposure=1.25, haze=.003), speed=1.2, turn=8, front=1, title='Over the edge', text='The deep is right under you.')
