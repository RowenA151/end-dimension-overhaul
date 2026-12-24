"""Lantern Crypt, the Lantern Hollows' trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls lantern_crypt": the second, in its
quiet form). The shots from touch to hole are best filmed in one go: the core stays awake through them."""
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], fill=.45, exposure=1.2)
CORE, VAULT, CRACKED = (12372, 42, -3564), (12384, 43, -3564), (12372, 43, -3547)
F = Film('dg_lantern_crypt', at=list(CORE), music='cave_small_lights', light='low')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
BARE = dict(traveler=dict(mainhand='minecraft:iron_sword'))
PEELED, ABERRANT = 'endoverhaul:peeled', 'endoverhaul:aberrant_enderman'
END = 'execute in minecraft:the_end run '
WHOLE = END + 'data merge block %d %d %d {hazards:{traps:[]}}' % CORE  # no holes left in the floor from a take before


def trial(hole):
    """The trial goes on, but only the shot's own creatures come, and its one blink trap lies at {hole}, counted from the core."""
    return ([(-1, f'{END}tp @e[type={k},tag=!foe,x=12358,y=41,z=-3573,dx=28,dy=10,dz=18] 0 -400 0') for k in (PEELED, ABERRANT)]
            + [(-.9, 'traveler', 'touch', CORE), (-.7, END + 'data merge block %d %d %d {arrivals:[],nextWaveAt:9000000000L}' % CORE),
               (-.6, 'traveler', 'hole', {'pos': CORE, 'to': [CORE[0] + hole[0] + .5, 42, CORE[2] + hole[1] + .5]})])


F.room('court', 5, at=[12290, 61, -3564], eye=[(0, -10, 6.4, 9.6), (5, -8, 5, 8)], look=[1, .8, -.4], fov=58, light=dict(lamp=[.5, .4, .3], glow=.9, bloom=.15, sun=[1.2, .88, .66]), walk=dict(traveler=[(0, -1.6, 5.4), (3, .4, .6), (5, 3, 0)]), wear=SW,
       title='Lantern Crypt', text='Near a Lantern Hollow. Look for a small court of dark slate.')
F.room('stair', 4, at=[12302, 46, -3564], eye=[(0, 8.2, 1.9, .5), (4, 9.4, 1.8, .3)], look=[(0, 1, 5, 0), (4, 3, 2.4, 0)], light=dict(IN, fill=.8, exposure=1.7), walk=dict(traveler=[(0, -.6, 9, 0), (4, 5.6, 2, 0)]), wear=SW, title='The way in', text='A long stair goes down into the rock.')
F.room('work', 5, at=[12352, 42, -3564], eye=[(0, -4.6, 2.6, 1.6), (5, -3, 2.3, 1.2)], look=[2.4, .8, -.8], light=IN, walk=dict(traveler=[(0, -2.6, -.4), (3, 1.2, -.6), (5, 1.6, -.7)]), aim=dict(traveler=[(0, [4, 1.4, 0]), (2.2, [4, 1.4, 0]), (3, [2, .8, -4])]), wear=BARE,
       title='Rows of biers', text='Lamps and candles burn beside them.')
F.room('store', 5, at=[12372, 42, -3550], eye=[(0, 1.3, 2.3, -1.7), (5, 1.1, 2, -1.1)], look=[-.2, 1, 3], light=IN, walk=dict(traveler=[(0, -.8, -.5), (1.3, -.5, 1.2)]), aim=dict(traveler=[(0, [0, 1.4, 3])]), wear=BARE,
       does=[(0, 'traveler', 'ready', CRACKED), (1.9, 'traveler', 'touch', CRACKED)], title='A side room', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 4.5, at=[12372, 42, -3577], eye=[(0, 1.6, 2.2, 2.8), (4.5, 1.2, 2, 2.2)], look=[-.4, 1.4, -2], light=dict(IN, fill=.9, exposure=1.9, sky=[.09, .08, .1], ground=[.08, .06, .07]), cast=[('ender', 'minecraft:enderman', [-.4, -.8], 20, 'NoAI:1b,carriedBlockState:{Name:"endoverhaul:void_slate"}')],
       title='A den', text='An Enderman lives here, with the blocks it carried in.')
F.room('chamber', 4.5, eye=[(0, -12.4, 4.6, 1.4), (4.5, -9.6, 3.8, 1)], look=[2, .8, 0], light=IN, does=[(-.9, 'traveler', 'ready', CORE), (-.8, WHOLE)], walk=dict(traveler=[(0, -7.4, 3), (4.5, -3, 1.8)]), wear=SW, title='The chamber', text='The Trial Core waits between the lamps.')
F.room('touch', 5, eye=[(0, 3.4, 2.5, 3.2), (5, 2.8, 2.3, 2.8)], look=[-.3, 1.2, .2], light=IN, walk=dict(traveler=[(0, -4, .8), (1.3, -1.8, .3)]), aim=dict(traveler=[(0, [0, 1, 0]), (3, [0, 1, 0]), (3.5, [5, 2, 4])]), wear=SW,
       does=[(-.9, 'traveler', 'ready', CORE), (-.8, WHOLE), (1.6, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and three waves come, one after another.')
F.room('peeled', 5.5, eye=[(0, -4.2, 2.2, 4.4), (5.5, -4.6, 2, 3.9)], look=[-5.2, 1.3, -1], fov=62, light=IN, cast=[('foe', PEELED, [-7.4, -1.2], 270, 'attributes:[{id:"minecraft:generic.knockback_resistance",base:.8d}]')],
       walk=dict(traveler=[(0, -2.6, -.8), (1, -4.4, -1), (1.7, -3.2, -.6), (2.8, -4.6, -1), (3.6, -3.4, -1.2), (4.3, -4.8, -1), (5.5, -4.2, -.9)]), aim=dict(traveler=[(0, 'foe')]), wear=SW,
       does=trial((9, -5)) + [(1.1, 'traveler', 'attack', 'foe', 'right'), (2.9, 'traveler', 'attack', 'foe', 'uppercut'), (4.4, 'traveler', 'attack', 'foe', 'slam')], title='The Peeled', text='They fight in every wave. Clear them before the time runs out.')
F.room('aberrant', 5, eye=[(0, 6.6, 2.7, 3.4), (5, 6.2, 2.5, 3)], look=[2, 1.3, -1.8], fov=58, light=IN, cast=[('foe', ABERRANT, [-3.2, -3.2], 270, 'attributes:[{id:"minecraft:generic.movement_speed",base:0.06}]')],
       walk=dict(traveler=[(0, 2.8, -1.8), (1.9, 2.4, -1.9), (2.6, 1.8, -2.2), (3.4, 2.4, -1.9), (4.2, 1.7, -2.2), (5, 1.6, -2.2)]), aim=dict(traveler=[(0, 'foe'), (1.8, 'foe'), (2.1, [4.4, 1.5, -1.5])]), wear=SW,
       does=trial((9, 5)) + [(2.5, 'traveler', 'attack', 'foe', 'wide'), (3.8, 'traveler', 'attack', 'foe', 'stab')], title='Aberrant Endermen', text='They blink behind you, then strike.')
F.room('hole', 5, eye=[(0, -8, 3.1, -1.6), (5, -7.4, 2.9, -1.2)], look=[-1.8, .6, 1.5], fov=62, light=IN,
       walk=dict(traveler=[(0, -1.2, 5), (1.7, -4, 2.6), (2.5, -4, 2.6), (2.5, 2.6, 2.2), (3.6, 2.6, 2.2), (5, 1.6, 2.4)]), aim=dict(traveler=[(0, [-5, .2, 2.2]), (2.5, [-5, .2, 2.2]), (2.5, [8, 1.4, 2]), (3.1, [8, 1.4, 2]), (3.5, [-4, .2, 2.6])]), wear=SW,
       does=trial((-4, 2)), title='Holes in the floor', text='Step on one, and it blinks you across the room.')
F.room('vault', 6, at=[12384, 42, -3564], eye=[(0, -4.8, 2.5, 2.9), (6, -3.6, 2.2, 2.4)], look=[-.7, 1.2, -.2], light=IN, walk=dict(traveler=[(0, -3.6, -1.3), (1.4, -1.8, -.8)]), aim=dict(traveler=[(0, [0, 1.6, 0])]), wear=BARE,
       does=[(-.9, 'traveler', 'ready', CORE), (-.8, WHOLE), (0, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='It pays every fighter once.')
