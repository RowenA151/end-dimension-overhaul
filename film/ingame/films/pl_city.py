"""An End City: who works there, the lift up its tallest tower, the altar on the roof, the lift out to the End Ship and the wings in its cabin
(seed 20261214; stage.py ask "cities 2259 675 30": the one with its first room at 3628 57 -1204, which has both lifts). Places here are the world's own, by p()."""
from studio import Film, LOOKS
A = [3628, 57, -1204]
F = Film('pl_city', at=A, music='domain_what_sleeps', light=dict(LOOKS['low'], fill=.45, exposure=1.1), gametime=40000)
F.player('traveler', light=8)
F.actors['rider'] = dict({k: v for k, v in F.actors['traveler'].items() if k != 'floor'}, feel=1)  # the same player off the ground, in a lift


def p(x, y, z): return [x - A[0], y - A[1], z - A[2]]
def way(*keys): return [(k[0], *p(*k[1:])) for k in keys]
def look(*keys): return [(k[0], p(*k[1:]) if len(k) == 4 else k[1]) for k in keys]


END = 'execute in minecraft:the_end run '
SW, PICK = (dict(mainhand=f'minecraft:iron_{i}') for i in ('sword', 'pickaxe'))
IN = dict(LOOKS['halls'], fill=.75, exposure=1.5)
ALTAR, WINGS, HOLE = (3627, 110, -1206), (3716, 105, -1208), (3622, 67, -1205)
# an actor made after its server side had turned over never hears of it: touch the attribute, and the game tells it again
TELL = [(t, END + f'attribute @e[name=rider,limit=1] minecraft:generic.gravity base set {g}') for t, g in ((-.8, .0801), (-.6, .08))]
def air(a, b): return [(a + i * .59, 'rider', 'jump') for i in range(int((b - a) / .59) + 1)]  # no running in the air


F.room('city', 4, eye=way((0, 3743, 119, -1171), (4.5, 3738, 117, -1175)), look=p(3682, 98, -1207), fov=50, title='End City', text='Its End Ship floats beside the towers.')
F.room('yoked', 4.5, eye=way((0, 3645.4, 61.2, -1191.4), (5, 3645.7, 61, -1191.8)), look=p(3644.4, 60, -1196.8), fov=58, cast=[('yoked', 'endoverhaul:yoked', p(3645, 59, -1197)[::2], 60)],
       walk=dict(traveler=way((0, 3642.9, 59, -1195.6))), aim=dict(traveler=[(0, 'yoked')]), wear=dict(traveler=PICK),
       does=[(t, 'traveler', 'give', 'yoked') for t in (.3, .9, 1.5)], title='The Yoked', text='Break its irons with a pickaxe, and it carries your things.')
# a player on the stage counts as a machine, whose breaks the Stilled leaves alone: the broken block is told to it, as the game does for a real player
F.room('stilled', 5, eye=way((0, 3625.8, 68.2, -1208.2), (5, 3625.6, 68.1, -1208)), look=p(3622.7, 66.9, -1204.2), fov=62, light=dict(IN, exposure=1.8), cast=[('stilled', 'endoverhaul:stilled', p(3625, 66, -1203.8), 100, 'Carrying:1b,NoAI:1b,Home:[I;3625,66,-1204],HomeDimension:"minecraft:the_end"')],
       walk=dict(traveler=way((0, 3624, 66, -1205.4), (1, 3624, 66, -1205.4), (2, 3623.6, 66, -1202.4))), aim=dict(traveler=look((0, 3622, 67.5, -1205), (.8, 3622, 67.5, -1205), (2.2, 3622.4, 67.5, -1205))), wear=dict(traveler=PICK),
       does=[(-1.1, END + 'setblock %d %d %d minecraft:end_stone_bricks' % HOLE), (.6, 'traveler', 'mine', HOLE), (.9, END + 'execute positioned %d %d %d run kill @e[type=item,distance=..4]' % HOLE), (1.6, END + 'data merge entity @e[tag=stilled,limit=1] {NoAI:0b,MendAfter:0L,Mends:[{At:[I;%d,%d,%d],State:{Name:"minecraft:end_stone_bricks"}}]}' % HOLE)],
       title='The Stilled', text='Break a wall, and it puts the block back.')
F.room('wick', 4, eye=way((0, 3625.2, 63.7, -1203), (4, 3625.5, 63.6, -1203.4)), look=p(3628.6, 62.9, -1206), fov=66, light=IN, cast=[('wick', 'endoverhaul:wick', p(3627.4, 62, -1206.4), 40)],
       walk=dict(traveler=way((0, 3629.4, 62, -1205), (1.2, 3629.4, 62, -1205), (1.6, 3629.3, 62, -1205.2))), aim=dict(traveler=[(0, 'wick')]), does=[(.4, 'traveler', 'swing'), (.4, 'traveler', 'give', 'wick')], title='The Wick', text='Open its cage, and it will light your way.')
F.room('lift', 4.5, eye=way((0, 3645.4, 61.6, -1192.4), (1.1, 3645.4, 61.8, -1192.4), (1.6, 3646, 66, -1192), (3.9, 3646, 108, -1192), (4.5, 3646, 114.6, -1192)), look=way((0, 3639, 60.6, -1199), (1.1, 3639, 61.2, -1199), (1.6, 3639, 68, -1199), (3.9, 3639, 109.5, -1199), (4.5, 3636.6, 111.8, -1200)), fov=60,
       walk=dict(rider=way((0, 3642.4, 59, -1197), (1, 3639, 60, -1199), (1.4, 3639, 63, -1199), (4.1, 3639, 111, -1199), (4.5, 3638, 113, -1200))), aim=dict(rider=look((0, 3639, 61, -1199), (1.2, 3630, 80, -1202), (4.5, 3627, 111, -1206))), wear=dict(rider=SW),
       does=TELL + air(1.1, 4.4), title='Gravity lift', text='Step on the crystal and you fall up, past the roof.')
F.room('altar', 4, eye=way((0, 3623.9, 112, -1205.2), (4.5, 3624.2, 111.9, -1205.5)), look=p(3628, 110.9, -1206.5), fov=54, walk=dict(traveler=way((0, 3626.4, 110, -1210), (1.4, 3627, 110, -1207.6))), aim=dict(traveler=look((0, 3627, 111, -1206))), wear=dict(traveler=PICK),
       does=[(-1.1, END + 'setblock %d %d %d minecraft:air' % ALTAR), (-1, END + 'setblock %d %d %d endoverhaul:void_altar{rune:"minecraft:fortune"}' % ALTAR), (2, 'traveler', 'swing'), (2, 'traveler', 'touch', ALTAR)],
       title='Void Altar', text='It raises one enchantment past its limit, once.')
F.room('across', 4.5, eye=way((0, 3664, 107, -1196), (.8, 3665, 113, -1196), (3.6, 3692, 115, -1196), (4.5, 3694, 115, -1196)), look=way((0, 3658, 105.5, -1206), (.8, 3660.6, 111, -1206), (3.6, 3698.6, 111, -1206), (4.5, 3700, 110.4, -1206)), fov=62,
       walk=dict(rider=way((0, 3658, 102, -1206), (.5, 3658, 109, -1206), (.8, 3659.4, 111.2, -1206), (3.5, 3698, 111.2, -1206), (3.9, 3699, 110, -1206), (4.5, 3700.5, 110, -1206))), aim=dict(rider=look((0, 3712, 110, -1206))), wear=dict(rider=SW),
       does=TELL + air(0, 3.7), title='To the ship', text='A beam on its side sets you down on the deck.')
F.room('wings', 4, eye=way((0, 3710.8, 105, -1210.2), (4.5, 3711.2, 104.9, -1210)), look=p(3715.2, 104.6, -1207.6), fov=62, light=IN, walk=dict(traveler=way((0, 3710, 103, -1207.6), (1.6, 3713.6, 103, -1207.6))), aim=dict(traveler=look((0, 3716, 105.4, -1208), (2.7, 3716, 105.4, -1208), (3.3, 3712, 104.4, -1205))),
       does=[(-1, END + 'setblock %d %d %d endoverhaul:moth_cocoon[facing=west,stage=3]' % WINGS), (2.2, 'traveler', 'swing'), (2.2, 'traveler', 'touch', WINGS), (2.5, 'traveler', 'hold', dict(slot='chest', item='minecraft:elytra')), (2.5, 'traveler', 'hold', dict(item='minecraft:air'))], title='The Elytra', text='It hangs in an open cocoon in the cabin.')
