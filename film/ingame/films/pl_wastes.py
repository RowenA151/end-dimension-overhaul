"""The End Wastes: wind stacks, a Waymark Arch, the Peeled, the Hollow, a ruined city (seed 20261214).
A: flat ground by the arch at -5704 -2104. S: the field of wind stacks at -4200 392. C: the foot of a decaying End City."""
from studio import Film, LOOKS
A, S, C = [-5713, 62, -2094], [-4216, 64, 408], [-4413, 58, -3101]
F = Film('pl_wastes', at=A, light='low', music='wastes_long_way', gametime=90000)  # the same clouds in every take
F.player('traveler', light=6)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
ROOM = lambda x, z, wide=6, high=3: dict(at=[x, 0, z], high=high, wide=wide)
F.room('land', 5, at=S, eye=[(0, 47, 8, -47), (5, 45, 7, -45.4)], look=[18, 1, -16], fov=62, walk=dict(traveler=[(0, 30, -6, -43), (5, 21, -6, -34)]), aim=dict(traveler=[(0, [15, 8, -14])]), wear=SW,
       title='The End Wastes', text='Most of the End is this: pale, broken islands, and a wind that never turns.')
F.room('stacks', 4, at=S, eye=[(0, 24, 1, -47), (4, 24.8, .4, -45.4)], look=[35, -1.4, -26], fov=66, light=dict(key=[65, 24], fill=.5, exposure=1.1), walk=dict(traveler=[(0, 28, -6, -39), (4, 29.5, -6, -29)]), wear=SW, text='It has worn the stone thin, and every cap leans the same way.')
F.room('arch', 5, eye=[(0, -2, 11, 1), (1.6, -2.4, 10.6, 1.4), (5, -6.4, 5, 5)], look=[(0, 9.5, 0, -10), (1.6, 9.5, .4, -10), (5, 8.4, 4.6, -9)], fov=64, light=dict(key=[70, 38], fill=.5), walk=dict(traveler=[(0, 7.5, -9), (5, 1, -2.2)]), aim=dict(traveler=[(0, [-1, .4, 0]), (2.4, [-3, .4, 2]), (3.2, [-8, 3, 7])]), wear=SW,
       title='Waymark Arch', text='The arrow in the paving points to a First well.')
F.shot('stare', 6, ['traveler', 'peel', ROOM(0, 1, 5)], 'full', start=75, up=8, follow=0, preroll=3.4, cast=[('peel', 'endoverhaul:peeled', [0, 4], 180, 'attributes:[{id:"minecraft:generic.movement_speed",base:0d}]')],
       walk=dict(traveler=[(0, 0, -2), (3.4, 0, -2), (3.9, -.4, -2.8), (6, -.2, -2.5)]), aim=dict(traveler=[(0, [0, 2.6, 4]), (3, [0, 2.6, 4]), (3.6, [0, 1.8, 2])]), wear=SW,
       does=[(1.1, 'execute in minecraft:the_end positioned -5713 62 -2096 run tag @e[type=minecraft:player,distance=..3] add starer'), *[(1.5 + i * .25, 'peel', 'hunt', 'starer') for i in range(18)],
             (1.6, 'attribute @e[tag=peel,limit=1] minecraft:generic.movement_speed base set 0.3'), (4.2, 'traveler', 'attack', 'peel', 'wide'), (5.3, 'traveler', 'attack', 'peel', 'slam')], title='The Peeled', text='Hold its eyes and it looks back at you. Then it attacks.')
F.room('hollow', 6, eye=[(0, -6.6, 1.9, -2.6), (3, -6.4, 1.9, -3), (7, -6.4, 1.9, -5.6)], look=[(0, 0, 2, 1), (3, 0, 2, .6), (7, 0, 2, -2.4)], fov=62, light=dict(key=[60, 24], fill=.5, exposure=1.1), cast=[('hol', 'endoverhaul:hollow', [0, 4], 180, 'Fade:0.35f,Heading:180f')],
       walk=dict(traveler=[(0, 0, -1), (3, 0, -1), (7, 0, -6)]), aim=dict(traveler=[(0, [0, 2, 4]), (.8, [0, 0, 1.6]), (1.8, [0, 1.6, 4]), (2.9, [0, 1.6, 4]), (3.3, [0, 1.5, -14])]), wear=dict(traveler=dict(mainhand='endoverhaul:bottled_void_mote')),
       does=[(1.4, 'traveler', 'use')], title='The Hollow', text='Free a Bottled Void Mote beside it and it follows you.')
F.room('city', 4, at=C, eye=[(0, -15, 4.6, -32), (4, -14, 4.2, -30)], look=[-.4, 8, -4], fov=66, walk=dict(traveler=[(0, -1.8, -22.5), (4, -.4, -15)]), aim=dict(traveler=[(0, [0, 16, 0])]), wear=SW, title='Ruined End Cities', text='Out here no dragon keeps them whole.')
F.room('shell', 5, at=C, eye=[(0, 4.8, 2.4, -11.6), (6, 4.4, 2.2, -12)], look=[-.8, 0, -15.2], fov=58, light=dict(key=[55, 28], fill=.5), cast=[('sh', 'endoverhaul:shellless_shulker', [.6, -12], 180)], walk=dict(traveler=[(0, -1.4, -18.4)]), aim=dict(traveler=[(0, 'sh')]), wear=SW,
       does=[(2.4, 'traveler', 'attack', 'sh', 'wide'), (3.8, 'traveler', 'attack', 'sh', 'right')], text='Their Shulkers have lost their shells. They walk, and they leap at you.')
