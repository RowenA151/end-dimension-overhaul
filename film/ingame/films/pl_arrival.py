"""The arrival in the End, a place film: a satellite's arrival room, its court, a lit gate, the sealed gate and the way home (seed 20261214; `ask "pieces 3984 1272"`)."""
from studio import Film, LOOKS
OPEN = dict(LOOKS['low'], fill=.5, exposure=1.15, lamp=[.8, .56, .4], glow=.8)
ROOM, COURT, ARCH = [3984, 60, 1272], [3984, 60, 1302], [3973, 60, 1261]  # each at the height of its floor
URN, LIT, SEALED = (3985, 60, 1307), (3973, 61, 1261), (3980, 61, 1268)
END = 'execute in minecraft:the_end run '
AWAY = (0, -150, 0)
BEHIND = (-14, 0, 14)  # on the land behind the camera: from down in the void the traveler would come up red with hurt
F = Film('pl_arrival', at=ROOM, music='wastes_far_shore', light='low')
F.player('traveler', light=7)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
hand = lambda item: dict(traveler=dict(mainhand=item))
at = lambda p: ' '.join(map(str, p))
sparks = lambda t, x, y, z: [(t, f'{END}particle endoverhaul:void_spark {x} {y} {z} .4 .8 .4 .05 40'), (t, f'{END}playsound minecraft:block.portal.travel player @a {x} {y} {z} .4 1.2')]
# the gate to the dragon as a new player finds it: its chains on again, as a pair nobody has opened yet
RESEAL = [(-1.1, f'{END}setblock {at(SEALED)} endoverhaul:rift_gate[chained=true,bound=true]'), (-1, f'execute in minecraft:the_end store result block {at(SEALED)} pair[3] int 1 run time query gametime')]
NO_MOTES = [(k / 5, f'execute in minecraft:the_end positioned {at(ARCH)} run tp @e[type=endoverhaul:void_mote,distance=..64] 3984 -200 1272') for k in range(-5, 24)]  # one drifting past the lens fills the picture, and killed ones leave a puff

F.room('land', 4, eye=[(0, -13.5, 10.6, 20), (4.5, -10.6, 9, 16.4)], look=[0, 1.5, -4], fov=60, light=OPEN, does=RESEAL, title='The arrival', text='Every Threshold Stronghold leads to a hall like this one.')
F.room('arrive', 4, eye=[(0, -4.6, 3, 4.2), (4.5, -4.2, 2.6, 3.4)], look=[1, 1, -.4], fov=62, light=OPEN, walk=dict(traveler=[(0, *BEHIND), (.8, *BEHIND), (.8, 1, .8, 0), (1.9, 1, .8, 0), (2.5, 0, 0, .2), (4.5, -1.4, 0, .6)]),
       aim=dict(traveler=[(0, [-6, 1.6, 0]), (1.9, [-6, 1.6, 0]), (3, [-3, 0, 0])]), wear=SW, does=RESEAL + NO_MOTES + sparks(.8, 3985.5, 61.8, 1272.5), title='You step out here', text='Straight onto the frame, in a quiet hall with no roof.')
F.room('chart', 3.5, eye=[(0, -3, 4.8, 3.4), (4, -3, 4.4, 2.8)], look=[-3, 0, 0], fov=60, light=OPEN, walk=dict(traveler=[(0, .2, 0, .4), (1.4, -.4, 0, .4)]), aim=dict(traveler=[(0, [-3, 0, 0]), (1.6, [-3, 0, 0]), (2.6, [-4, 0, 1])]), wear=SW,
       title='The floor chart', text='The purpur in the middle is the Eyrie, the light is this hall.')
F.room('court', 3.5, at=COURT, eye=[(0, -4.4, 6.4, -13.4), (4.5, -3.6, 5.8, -11.2)], look=[1.2, 1.2, 1], fov=62, light=OPEN, walk=dict(traveler=[(0, .8, 0, -7.4), (3.5, .5, 0, -1.4)]), aim=dict(traveler=[(0, [0, 3, 6])]), wear=SW, does=NO_MOTES, title='The court outside', text='Old standing stones, and a gate that fell flat.')
F.room('rod', 4, at=COURT, eye=[(0, -5.4, 3, 8.6), (4.5, -4.7, 2.8, 8.2)], look=[0, 2.1, 4.8], fov=62, light=OPEN, walk=dict(traveler=[(0, -1.4, 0, 2.4), (1.3, -.9, 0, 4.5), (2.7, -.9, 0, 4.5), (4.5, -.8, 0, .8)]), aim=dict(traveler=[(0, [0, 3.2, 6]), (1.9, [0, 3.2, 6]), (2.6, [-1, 2, -20])]), wear=SW,
       does=[(-1, f'{END}setblock 3984 63 1308 minecraft:end_rod[facing=north]')], title='The Wayfinder stone', text='The rod on top points the way to the nearest First well.')
F.room('urn', 3.6, at=COURT, eye=[(0, 4.4, 2.2, 3.4), (4.5, 3.7, 1.9, 3.5)], look=[.6, .5, 4.4], fov=58, light=OPEN, walk=dict(traveler=[(0, 0, 0, 1.2), (1.3, .2, 0, 2.3)]), aim=dict(traveler=[(0, [1, .4, 5])]), wear=hand('minecraft:iron_sword'),
       does=NO_MOTES + [(-1.2, f'{END}kill @e[type=item,x=3984,y=60,z=1304,distance=..12]'), (-1.1, f'{END}setblock {at(URN)} minecraft:air'), (-1, f'{END}setblock {at(URN)} endoverhaul:first_urn{{item:{{id:"endoverhaul:architectural_fragment",count:3}}}}'),
             (2.2, 'traveler', 'mine', URN), (2.2, f'{END}summon item 3985.6 60.5 1307.4 {{Item:{{id:"minecraft:ender_pearl",count:2}},Motion:[.05d,.22d,-.04d],PickupDelay:200}}')],
       title="The First's Urn", text='Break it for Architectural Fragments, and Ender Pearls with luck.')
F.room('lit', 3.6, at=ARCH, eye=[(0, 4.8, 2.7, 5.8), (4, 4.2, 2.5, 5)], look=[0, 2, 0], fov=62, light=OPEN, walk=dict(traveler=[(0, 1.7, 0, 3.4), (1.6, .8, 0, 1.8), (2.75, .8, 0, 1.8), (2.75, *AWAY)]), aim=dict(traveler=[(0, [0, 1.4, 0])]), wear=hand('minecraft:ender_pearl'),
       does=NO_MOTES + [(2.6, 'traveler', 'touch', LIT)], title='Lit gates', text='Use an Ender Pearl on one: it takes you to a dungeon.')
F.room('sealed', 4.6, eye=[(0, -5.8, 2.8, 1), (5.5, -5.4, 2.5, .3)], look=[-3.7, 1.4, -4], fov=60, light=OPEN, walk=dict(traveler=[(0, -1.4, 0, 0), (1.4, -2.7, 0, -1.6)]), aim=dict(traveler=[(0, [-4, 1.4, -4])]), wear=hand('endoverhaul:trial_key'),
       does=NO_MOTES + RESEAL + [(2.6, 'traveler', 'touch', SEALED)], title="The dragon's gate", text='Chained, until you bring a Threshold Key from a dungeon.')
F.room('home', 3.4, eye=[(0, -2.2, 3, 4.6), (3.8, -1.8, 2.7, 4)], look=[2, .9, -.3], fov=60, light=OPEN, walk=dict(traveler=[(0, -1.6, 0, .8), (1.3, .2, 0, .2), (1.7, 1, .8, 0), (2.2, 1.2, .8, 0), (2.6, 2.4, 0, 0), (2.75, 2.5, 0, 0), (2.75, *AWAY)]), aim=dict(traveler=[(0, [2.5, .6, -.5]), (2.75, [6, .6, -.5])]), wear=SW,
       does=sparks(2.75, 3986.5, 61, 1272), title='The way home', text='The frame stays lit. Step in to go back to the stronghold.')
