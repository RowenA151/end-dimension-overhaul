"""The Ribbons: the strips, what the wind made of them, who lives and walks there, a Waypost and a glide (seed 20261214; stage.py ask "ribbons -4760 -100 300")."""
from studio import Film
F = Film('pl_ribbons', at=[-4759, 97, -103], music='ribbons_narrow_land', light='low', wait=25)
F.player('traveler', light=7)
F.glider('flyer', light=7)
END = 'execute in minecraft:the_end run '
SLOW = 'Fed:6000,Digs:2,DigCooldown:6000,attributes:[{id:"minecraft:generic.movement_speed",base:.08d}]'  # so that they stay in the picture
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
URN, ANCHOR = (-4810, 70, -141), (-4759, 102, -103)
NO_MOTES = [(k / 5, END + 'execute positioned -4759 102 -103 run kill @e[type=endoverhaul:void_mote,distance=..40]') for k in range(-5, 23)]  # one drifting past the lens fills the picture
FRUIT = '@e[type=item,distance=..5,nbt={Item:{id:"minecraft:chorus_fruit"}}]'
FALLS = [(2.45, END + f'execute positioned -4810 70 -141 run {c}') for c in (f'tp {FRUIT} -4809.6 70.6 -140.7', f'execute as {FRUIT} run data merge entity @s {{Motion:[-.03d,.2d,-.02d]}}')]  # the game throws it a chance way, at times behind the cairn
F.room('strips', 4.5, eye=[(0, 14, 20, 98), (4.5, 6, 18, 90)], look=[(0, 4, -8, 0), (4.5, 2, -7, 0)], fov=58, title='The Ribbons', text='Long strips of End Stone cross high over the void.')
F.room('fin', 4.5, at=[-4740, 97, -78], eye=[(0, -1.2, 4.4, 19.6), (4.5, -.6, 4, 18)], look=[1.6, 5.8, 0], fov=70, light=dict(key=[55, 28], fill=.45), walk=dict(traveler=[(0, -7, 7.6), (4.5, 1, 6)]), aim=dict(traveler=[(0, [8, 2, 5]), (1.4, [8, 2, 5]), (2.4, [6, 12, 0])]), wear=SW, text='The wind wears the rock into fins and bends the chorus.')
F.shot('scutters', 3.5, ['s1', 's2', dict(at=[.6, 0, 1], high=1.4, wide=4)], 'full', at=[-4785, 71, -67], start=50, up=16, push=.1, follow=0, cast=[('s1', 'endoverhaul:scutter', [0, 0], 150, SLOW), ('s2', 'endoverhaul:scutter', [1.2, 2], 200, SLOW)], text='Scutters dig for food in the worn track.')
F.room('urn', 4.5, at=list(URN), eye=[(0, -3.4, 3.2, 1.6), (4.5, -2.9, 2.9, 1.2)], look=[0, .4, -.6], fov=60, light=dict(key=[75, 26], exposure=.85, glow=.8), walk=dict(traveler=[(0, -2, -5), (1.6, -1.2, -2.5)]), aim=dict(traveler=[(0, [0, .5, 0])]), wear=dict(traveler=dict(mainhand='minecraft:iron_sword')),
       does=[(-1.1, END + 'setblock -4810 70 -141 minecraft:air'), (-1, END + 'setblock -4810 70 -141 endoverhaul:first_urn[facing=west]{item:{id:"minecraft:chorus_fruit",count:3}}'), (2.4, 'traveler', 'mine', URN), *FALLS],
       text="Break a First's Urn for what a walker left behind.")
F.room('foot', 4, at=[-4756, 73, -103], eye=[(0, 15, 4.4, 8), (4, 13.4, 4, 7)], look=[-1, 5, .5], fov=66, light=dict(key=[50, 24], fill=.45), walk=dict(traveler=[(0, 9, .4), (3.4, 1.6, 0), (4, .6, 0)]), aim=dict(traveler=[(0, [-1, 3, 0])]), wear=SW, title='The Waypost', text='Where two strips cross, a stair leads from one to the other.')
F.room('lantern', 4.5, at=list(ANCHOR), eye=[(0, -5.4, 2.6, 5.2), (4.5, -4.8, 2.3, 4.6)], look=[.3, .8, .2], fov=52, walk=dict(traveler=[(0, 1, 1)]), aim=dict(traveler=[(0, [0, .8, 0]), (3, [0, .8, 0]), (3.6, [-12, 1, 6])]), wear=dict(traveler=dict(mainhand='endoverhaul:sealed_first_liquid')),
       does=[*NO_MOTES, (-1, END + 'setblock -4759 102 -103 endoverhaul:end_respawn_anchor[fixed=true]'), (1.5, 'traveler', 'touch', ANCHOR)], text='An End Respawn Anchor waits on top. Charge it and set your spawn.')
F.room('peeled', 4.5, at=[-4736, 97, -64], eye=[(0, 7, 2.2, 2.6), (4.5, 6.4, 2, 2)], look=[(0, 0, 1.2, 1), (4.5, 0, 1.2, .2)], fov=62, light=dict(key=[45, 28], fill=.45), cast=[('pe', 'endoverhaul:peeled', [0, 5.5], 180)], walk=dict(traveler=[(0, 0, -2), (2.6, 0, -2), (3.1, 0, -2.8)]), aim=dict(traveler=[(0, 'pe')]), wear=SW,
       does=[(.5, 'pe', 'hunt', 'traveler'), (2.4, 'traveler', 'attack', 'pe', 'right'), (3.6, 'traveler', 'attack', 'pe', 'slam')], text='The Peeled walk here. Hold their eyes and they attack.')
F.shot('glide', 5, ['flyer'], 'full', at=[-4800, 97, -146], start=120, up=10, side=-.35, follow=6, light=dict(key=[60, 24], fill=.45), fly=dict(flyer=[(-1, -4, 6, 0), (0, 1, 5.5, 14), (1.5, 11, 6, 34), (3.5, 28, 9.5, 62), (5, 42, 13, 84), (6, 50, 15, 98)]), title='Wind lift', text='Glide along an edge that faces the wind and it carries you up.')
