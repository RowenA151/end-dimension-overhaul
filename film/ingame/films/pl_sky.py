"""The five biomes over the clouds: Starward Shoals, High Roost, Wyrm Cradle, the Moult, the Halo (seed 20261214; stage.py ask "sky X Z R" lists what hangs there)."""
from studio import Film, LOOKS
SKY = dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.004)
GREAT, CAVE = [142, 345, -273], [146, 336, -297]      # a Great Shoal: its middle, and the cave's floor under the vent
CRAG, PERCH = [4088, 365, 3481], [4088, 397, 3492]    # the main crag of the Roost, and the bowl of the Elder Perch over it
NEST = [77, 419, 37]                                  # a Wyrm nest with a stair of stones up to it
MOULT, SKIN = [-661, 387, 1632], [-677, 365, 1640]    # the great needle, and a skin slung between two others
HALO, STAR = [-3515, 362, -2518], [-3515, 367, -2518]
EGG = (NEST[0] - 2, NEST[1], NEST[2] + 2)
END = 'execute in minecraft:the_end run '
F = Film('pl_sky', at=GREAT, music='sky_loose_stars', light='low', gametime=40000)
F.player('traveler', light=7)
F.player('rider', light=8, ground=[0, 0]); del F.actors['rider']['floor']  # carried by the beam: its way is in the air
F.glider('flyer', light=8)
AWAY = dict(traveler=[(0, 0, -40, 0)])  # under the picture, but near: without a player about, wild creatures don't stay


def dragon(at, yaw, base, over, **box):
    """A Veilwing in the air that circles {over}."""
    x, y, z = (int(a + b) for a, b in zip(base, over)); n = (x & 0x3FFFFFF) << 38 | (z & 0x3FFFFFF) << 12 | y & 0xFFF
    return ('veilwing', 'endoverhaul:sky_dragon', at, yaw, f'Island:{n - (1 << 64) if n >> 63 else n}L,IslandRadius:12')


F.room('shoal', 3.5, eye=[(0, 78, 24, -34), (4, 70, 20, -32)], look=[0, -2, -4], fov=58, light=SKY, walk=dict(traveler=[(0, 110, 10, -46)]), fly=dict(flyer=[(-1, 74, 21.4, -30), (0, 70, 20.4, -29), (4, 53, 15.6, -23), (5, 49, 14.5, -22)]),
       title='Starward Shoals', text='Islands shaped like fish, all pointing to the nearest Halo.')
F.room('vent', 3.5, at=CAVE, eye=[(0, -4.4, 22.8, 9.4), (4, -4, 22.6, 9)], look=[(0, 0, 21, 0), (1.6, 0, 22.6, 0), (2.6, .4, 22.4, .8), (4, 1.2, 21.4, 2)], fov=66, light=SKY, flip=dict(rider=[(-1.2, 2.5)]), walk=dict(rider=[(0, 0, 13, 0), (1.5, 0, 21, 0), (2.1, 0, 23.8, 0), (2.5, 1, 24.6, 1.4), (2.9, 2.2, 23.8, 3), (3.4, 3, 20.6, 4.2), (4, 3.2, 20.5, 4.6)]), aim=dict(rider=[(0, [5, 26, 12])]),
       title='A Great Shoal', text='It is hollow. The beam in its cave turns you over and lifts you out on top.')
F.room('roost', 3.5, at=CRAG, eye=[(0, 74, 21, 62), (4, 67, 19, 56)], look=[-8, 6, -8], fov=60, light=SKY, walk=AWAY, fly=dict(flyer=[(-1, 69, 14.6, 53), (0, 66, 15.6, 51), (4, 52, 21, 41), (5, 48, 22.6, 38)]), title='High Roost', text='Crags hang over an Eyrie. Pillars of breath carry you up to them.')
F.room('offer', 4.5, at=PERCH, eye=[(0, 5.6, 2.8, 6), (1.4, 5.5, 2.6, 5.9), (3, 5.3, 1.7, 5.7), (4.5, 5.2, 1.6, 5.6)], look=[(0, 0, 1.4, 0), (1.4, 0, 1.6, 0), (3, -.4, 2.8, -.6), (4.5, -.4, 3, -.6)], fov=74, light=SKY, preroll=2, walk=dict(traveler=[(0, 1.4, 1.4)]), aim=dict(traveler=[(0, [0, 0, 0]), (1.6, [0, 0, 0]), (2.3, 'elder')]), wear=dict(traveler=dict(mainhand='endoverhaul:dragon_scale')),
       cast=[('elder', 'endoverhaul:elder_wyrm', [-11, 6, -7], 310, None, dict(wide=8, high=3)), ('spot', 'minecraft:marker', [0, 4.6, -1.6], 0)], does=[(-1, 'traveler', 'carry', dict(item='endoverhaul:dragon_scale', n=3)), (1.2, 'traveler', 'touch', (PERCH[0], PERCH[1] - 1, PERCH[2]))] + [(t, {'do': 'go', 'tag': 'elder', 'with': 'spot', 'speed': 3}) for t in (1.3, 1.8, 2.3, 2.8, 3.3)],
       title='The Elder Perch', text='Give the nest three Dragon Scales and an Elder Wyrm comes to carry you.')
F.room('stair', 3, at=NEST, eye=[(0, 24, 7.6, 24), (4, 21.6, 7, 21.4)], look=[(0, 9, 0, 10), (4, 9, 1.4, 5)], fov=60, light=SKY, walk=dict(traveler=[(0, 10.5, -1, 17.5), (.9, 12.5, 0, 14.5), (1.7, 13.5, 1, 11.5), (2.3, 14.5, 1, 9.5), (3.1, 14.5, 2, 6.5), (4, 13.5, 3, 3.5)]), does=[(t, 'traveler', 'jump') for t in (.3, 1.2, 2.5, 3.3)],
       title='Wyrm Cradle', text='Stairs of broken stones wind up to the nests of the Wyrms.')
F.room('eggs', 4, at=NEST, eye=[(0, 3.6, 2.7, 6), (5, 3, 2.6, 5.4)], look=[-1.6, 1.1, .3], fov=70, light=SKY, preroll=1.2, walk=dict(traveler=[(0, .8, 2.9), (.6, .2, 2.6), (2.6, .2, 2.6), (3.4, .3, 2.2)]), aim=dict(traveler=[(0, [-2, .3, 2]), (1.6, [-2, .3, 2]), (2.1, 'w1')]), wear=dict(traveler=dict(mainhand='minecraft:iron_pickaxe')),
       cast=[('w1', 'endoverhaul:wyrm', [-4.5, 4.4, -4], 310), ('w2', 'endoverhaul:wyrm', [0, 4.8, -5.5], 350)], does=[(-1.1, END + 'setblock %d %d %d endoverhaul:wyrm_egg' % EGG), (.5, 'traveler', 'swing'), (.85, 'traveler', 'swing'), (1.2, 'traveler', 'mine', EGG)],
       title='Wyrm Eggs', text='Break one and the Wyrms near it turn on you.')
F.room('moult', 3, at=MOULT, eye=[(0, -60, 6, 66), (4, -55, 6, 60)], look=[0, -4, 0], fov=60, light=SKY, walk=AWAY, preroll=3, cast=[dragon([-18, 4, 34], 90, MOULT, [-24, 4, 30])], title='The Moult', text='Dragons rub off their old skins here, and the skins bear your weight.')
F.room('fall', 3, at=SKIN, eye=[(0, 3.6, 5.4, 5.4), (3, 3.3, 5.2, 5)], look=[(0, 0, 6, 0), (1, 0, 1.3, 0)], fov=66, light=SKY, walk=dict(traveler=[(0, -1.6, -1.6)]), aim=dict(traveler=[(0, [4, 1, 6])]), does=[(1, 'traveler', 'fall', dict(high=18, back=.35))],
       text='No fall onto a dragon skin hurts. It throws you back up a little.')
F.room('halo', 3, at=HALO, eye=[(0, 64, 22, 50), (4, 58, 20, 46)], look=[0, 0, 0], fov=58, light=SKY, walk=AWAY, fly=dict(flyer=[(-1, 60, 19.6, 44), (0, 57, 18.4, 42), (4, 42, 13, 33), (5, 38, 11.6, 31)]), title='The Halo', text='Broken rings of land around a Fixed Star.')
F.room('star', 3.5, at=STAR, eye=[(0, -4.4, -2.4, 4.4), (4, -3.9, -2.4, 3.9)], look=[0, -1.4, 0], fov=66, light=dict(SKY, exposure=.95, glow=.6, bloom=.12), walk=dict(traveler=[(0, 2, -4, 0), (1, 1, -4, 0)]), aim=dict(traveler=[(0, [0, .5, 0])]), does=[(1.6, 'traveler', 'touch', tuple(STAR))],
       title='A Fixed Star', text='Use it once, and the Lattice shows it to you from any distance.')
