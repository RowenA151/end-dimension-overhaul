"""The Drowned Reliquary, the deep layer's dungeon at a Deep Breach's landing (seed 20261214, the one nearest the spawn Eyrie; its rooms: under/ReliquaryPlan).
Every place is told from the Trial Core as p(along, up, across): along runs from the broken end (-34) through the well to the vault (14), across to the last
ones' room (under 0) and the carvers' room and old door (over 0)."""
from studio import Film, LOOKS
SIDE = 1
CORE = (2837, -24, 2511)
p = lambda a, y, u: [a, y, u * SIDE]
w = lambda a, y, u: (CORE[0] + a, CORE[1] + y, CORE[2] + u * SIDE)            # the same in the world
keys = lambda *k: [(q[0], *p(*q[1:])) for q in k]
IN = dict(LOOKS['halls'], fill=.45, exposure=1.2)
OUT = dict(LOOKS['deep'], fill=.65, sky=[.06, .11, .18], exposure=1.75, haze=.006)
F = Film('dg_drowned_reliquary', at=CORE, music='deep_hushed', light='deep')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
LAMP = dict(traveler=dict(mainhand='minecraft:lantern'))
VAULT, LAST = w(14, 1, 0), w(0, -2, -27)
ROOM = f'x={CORE[0]-12},y={CORE[1]-4},z={CORE[2]-12},dx=24,dy=16,dz=24'   # the well hall: who came by themselves leaves
END = 'execute in minecraft:the_end run '
CLEAR = [(-1, END + f'tp @e[type={k},tag=!foe,tag=!two,{ROOM}] 0 -400 0') for k in ('endoverhaul:peeled', 'endoverhaul:aberrant_enderman', 'minecraft:enderman', 'endoverhaul:void_mote')]
# the trial is on, but only the shot's own creatures come
HOLD = CLEAR + [(-.9, 'traveler', 'touch', CORE), (-.7, END + 'data merge block %d %d %d {arrivals:[],nextWaveAt:99999999L}' % CORE)] + [(-.5, c[1]) for c in CLEAR]

F.room('outside', 5, eye=keys((0, -35, 15, -32), (5, -32, 13.5, -29)), look=keys((0, -15, 3, 0)), fov=66, light=OUT, walk=dict(traveler=keys((0, -44, 3, -2), (5, -35, 2, -.5))), wear=LAMP,
       title='Drowned Reliquary', text='It lies in the deep layer, at the foot of a Deep Breach.')
F.room('end', 4, eye=keys((0, -45, 6.2, 3.6), (4, -42.6, 5.6, 2.8)), look=keys((0, -30, 2.4, -.2)), fov=60, light=OUT, walk=dict(traveler=keys((0, -40, 3, -.4), (4, -31, 1, -.6))), wear=LAMP, title='The way in', text='One end of its gallery is broken open.')
F.room('gallery', 5, eye=keys((0, -12.5, 2.4, 1.6), (5, -11, 2.2, 1.4)), look=keys((0, -19, 1.8, -1)), light=IN, walk=dict(traveler=keys((0, -22, 0, 0), (3.4, -15.6, 0, -.6))),
       aim=dict(traveler=[(0, p(-12, 1.6, 0)), (3, p(-12, 1.6, 0)), (3.7, p(-15, 1.6, -4))]), wear=LAMP, title='The gallery', text='Two rows of niches, with sculk and candles in the old ones.')
F.room('work', 5, eye=keys((0, -26.3, 2.7, 7.3), (5, -25.9, 2.5, 7.9)), look=keys((0, -21.4, 1, 10.2)), fov=70, light=IN, walk=dict(traveler=keys((0, -23, 0, 4), (1.8, -22.4, 0, 7.4))),
       aim=dict(traveler=[(0, p(-23, 1.2, 11)), (2, p(-23, 1.2, 11)), (2.8, p(-24, 1.4, 12)), (4, p(-24, 1.4, 12)), (4.6, p(-19, 1.4, 10))]), wear=LAMP, title='The workroom', text='Stone for more niches. One is still half cut.')
F.room('last', 6, eye=keys((0, -1, 1, -17.6), (2.4, -.9, .8, -18.2), (2.4, 2.9, 1.1, -22.6), (6, 2.6, .9, -22.9)), look=keys((0, .2, -1.2, -25.5), (2.4, .2, -1.2, -25.5), (2.4, -.2, -1.2, -26.6), (6, -.2, -1.2, -26.6)), fov=64,
       light=dict(IN, fill=1, sky=[.12, .16, .22], exposure=2), walk=dict(traveler=keys((0, .9, -2, -20.4), (2.3, 1.5, -2, -26))), aim=dict(traveler=[(0, p(0, -1.4, -27))]),
       wear=LAMP, does=[(0, 'traveler', 'ready', LAST), (3.4, 'traveler', 'touch', LAST)], title='Seven seats', text='Behind them stands a Cracked Vault. It opens by hand.')
F.room('den', 4, eye=keys((0, -24.4, 1.8, -1.6), (4, -23.8, 1.7, -1.4)), look=keys((0, -19.5, 1.5, .6)), light=IN, cast=[('ender', 'minecraft:enderman', [-20, .8 * SIDE], 70, 'carriedBlockState:{Name:"minecraft:end_stone"},PersistenceRequired:1b')],
       title='Endermen', text='They wander in, some with End Stone in their arms.')
F.room('hall', 4, eye=keys((0, -7.5, 6.8, 7), (4, -6, 6, 6)), look=keys((0, 2, 1.4, -1)), fov=70, light=IN, does=CLEAR + [(0, 'traveler', 'ready', CORE)], walk=dict(traveler=keys((0, -5.4, 0, 0), (2.6, -3.2, 0, -.2))), wear=SW, title='The well hall', text='The Trial Core stands where the well was.')
F.room('touch', 5, eye=keys((0, 2.4, 1.9, 3.6), (5, 2, 1.8, 3.1)), look=keys((0, -.6, 1, 0)), light=IN, walk=dict(traveler=keys((0, -4.6, 0, 0), (1.2, -2.3, 0, 0), (3.6, -2.3, 0, 0), (4.4, -3.2, 0, .4))), aim=dict(traveler=[(0, p(0, .8, 0)), (3, p(0, .8, 0)), (3.6, p(4, 2, -7))]), wear=SW,
       does=CLEAR + [(1.6, 'traveler', 'touch', CORE)], title='Touch it', text='The Core opens, and three waves begin.')
F.room('wave', 5.5, eye=keys((0, 5.6, 3, -5.6), (6, 5, 2.8, -5.3)), look=keys((0, -.6, 1.1, -5.2)), fov=62, light=IN, cast=[('foe', 'endoverhaul:aberrant_enderman', [-.2, -6.4 * SIDE], 0), ('two', 'endoverhaul:peeled', [-4.4, -5 * SIDE], 290)],
       walk=dict(traveler=keys((0, 0, 0, -3), (1, 0, 0, -4.4), (1.7, 0, 0, -3.2), (2.4, 0, 0, -4.5), (3.4, .2, 0, -3.8), (4.5, -.2, 0, -4.4), (6, .2, 0, -3.8))), aim=dict(traveler=[(0, 'foe')]), wear=SW,
       does=HOLD + [(1.1, 'traveler', 'attack', 'foe', 'right'), (2.4, 'traveler', 'attack', 'foe', 'slam'), (4.4, 'traveler', 'attack', 'foe', 'wide')], title='Three waves', text='Peeled and Aberrant Endermen come for you.')
F.room('pulse', 5, eye=keys((0, -7.6, 2.6, 4.6), (5, -7.2, 2.5, 4.2)), look=keys((0, -2, .8, -.6)), fov=58, light=IN, walk=dict(traveler=keys((0, -4, 0, -.8), (3.2, -4, 0, -.8), (4.4, -2.8, 0, -1.6))), aim=dict(traveler=[(0, p(0, .8, 0))]), wear=SW,
       does=HOLD + [(.4, 'traveler', 'heave', CORE), (2, 'traveler', 'jump')], title='The floor heaves', text='Jump the pulse that runs out from the Core.')
F.room('vault', 6, eye=keys((0, 7, 2.3, 1.1), (6, 8, 2.2, 1)), look=keys((0, 13.5, 1.3, -.2)), light=IN, walk=dict(traveler=keys((0, 8, 0, -1.2), (1.6, 10.6, 0, -.9))), aim=dict(traveler=[(0, p(14, 1.4, 0))]), wear=SW,
       does=CLEAR + [(-.5, 'traveler', 'ready', CORE), (0, 'traveler', 'ready', VAULT), (2.4, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='Win the trial and it pays every fighter once.')
