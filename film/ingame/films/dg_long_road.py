"""The Long Road, the Ribbons' trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls long_road")."""
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], saturation=.72)
CORE = [-3600, 47, 6601]
F = Film('dg_long_road', at=CORE, music='ribbons_narrow_land', light='low')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
BARE = dict(traveler=dict(mainhand='minecraft:iron_sword'))
ROOM = 'x=-3613,y=46,z=6593,dx=26,dy=10,dz=16'  # the chamber: who came in the shot before leaves
HOLD = [(-1, f'tp @e[type={k},tag=!foe,tag=!two,{ROOM}] 0 -400 0') for k in ('endoverhaul:peeled', 'endoverhaul:aberrant_enderman', 'minecraft:enderman')] + [(-.9, 'traveler', 'touch', CORE), (-.7, 'data merge block -3600 47 6601 {arrivals:[],nextWaveAt:99999999L}')]  # the trial is on, but only the shot's own creatures come
CARRY = 'carriedBlockState:{Name:"endoverhaul:void_slate"},PersistenceRequired:1b'
F.room('court', 5, at=[-3547, 66, 6581], eye=[(0, 21, 9, -10), (5, 17, 7.4, -8)], look=[(0, 1, 1, 0), (5, 0, 1, 0)], fov=55, walk=dict(traveler=[(0, 12, -3), (5, 3.4, -.4)]), wear=SW, title='The Long Road', text='Under the Ribbons. Look for a small court with a stair.', light=dict(lamp=[.5, .4, .32], glow=1, bloom=.2, sun=[1.2, .88, .68]))
F.room('stair', 4, at=[-3569, 51, 6581], eye=[(0, -2.4, 1.9, .5), (4, -3.4, 1.8, .3)], look=[4, 2.4, 0], light=IN, walk=dict(traveler=[(0, 6, 0), (4, .6, 0)]), wear=SW, title='The way in', text='The stair leads down inside the island.')
F.room('work', 5, at=[-3581, 47, 6601], eye=[(0, .3, 4.3, 4.8), (5, 0, 4, 4.6)], look=[0, .3, -.1], fov=72, light=IN, walk=dict(traveler=[(0, .2, -5), (3.2, 0, -1.6)]), aim=dict(traveler=[(0, [0, 1.4, 4]), (2.2, [0, 1.4, 4]), (2.8, [4, 1, -.6]), (4, [4, 1, -.6]), (4.5, [-4, .6, 1])]), wear=BARE, title='A place to rest', text='Urns and small lit cairns stand along the road.')
F.room('store', 5, at=[-3592, 51, 6583], eye=[(0, 3.6, 2.1, .3), (5, 2.9, 1.8, .2)], look=[.2, .7, -.7], light=IN, walk=dict(traveler=[(0, 3, -3.2), (1.5, .9, -1.5)]), aim=dict(traveler=[(0, [0, .5, 0])]), wear=BARE,
       does=[(0, 'traveler', 'ready', (-3592, 51, 6583)), (1.9, 'traveler', 'touch', (-3592, 51, 6583))], title='A side room', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 5, at=[-3600, 47, 6588], eye=[(0, 1.4, 2, 3), (5, .9, 1.9, 2.4)], look=[-.4, 1.4, -2], light=IN, cast=[('ender', 'minecraft:enderman', [-.6, -.6], 20, CARRY)], title='A den', text='Endermen bring blocks here and stack them by kind.')
F.room('chamber', 4, eye=[(0, 11, 6, 0), (4, 8.6, 5.2, 0)], look=[-1, 1, 0], light=IN, does=[(0, 'traveler', 'ready', CORE)], title='The chamber', text='The Trial Core waits in the middle of the road.')
F.room('touch', 5, eye=[(0, -3.2, 2.5, 3.2), (5, -2.6, 2.3, 2.8)], look=[.4, 1.2, 0], light=IN, walk=dict(traveler=[(0, 4.6, -.4), (1.3, 1.8, 0)]), aim=dict(traveler=[(0, [0, 1, 0]), (3.2, [0, 1, 0]), (3.7, [-6, 2, -4])]), wear=SW,
       does=[(1.6, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and the waves begin.')
F.room('wave', 6, eye=[(0, 3, 2, 5), (6, 3.2, 1.8, 4.4)], look=[2.8, 1.4, 0], fov=60, light=IN, cast=[('foe', 'endoverhaul:peeled', [1.9, 1.7], 300), ('two', 'minecraft:enderman', [-1.2, -2.6], 300)],
       walk=dict(traveler=[(0, 4.4, .2), (1, 3.7, .2), (1.6, 4.6, .2), (2.3, 4, .1), (3.2, 5, 0), (4.4, 4.4, 0), (6, 4.8, -.1)]), aim=dict(traveler=[(0, 'foe'), (3.2, 'foe'), (3.7, 'two')]), wear=SW,
       does=HOLD + [(1.1, 'traveler', 'attack', 'foe'), (2.4, 'traveler', 'attack', 'foe'), (3.5, 'traveler', 'attack', 'foe'), (4.6, 'traveler', 'attack', 'two')], title='Waves of Endermen', text='Peeled come with them. Clear each wave in time.')
F.room('gust', 5, eye=[(0, 3.4, 2.3, -3.6), (5, 3.8, 2.2, -3.4)], look=[(0, 3, .9, 2.5), (5, 4, .9, 2.5)], fov=68, light=IN, walk=dict(traveler=[(0, 1, 2.5), (2.4, 1.3, 2.5), (2.6, 2.4, .7, 2.5), (2.9, 4.2, .8, 2.5), (3.3, 5.6, 0, 2.5), (5, 5.4, 0, 2.3)]), aim=dict(traveler=[(0, [-6, 1.4, 2.5])]), wear=SW,
       does=HOLD + [(.4, 'traveler', 'gust', {'pos': CORE, 'from': [-3610.5, 47, 6603.5], 'to': [-3588.5, 47, 6603.5], 'warn': 40}), (2.55, 'traveler', 'jump')], title='Gusts', text='Dust runs first. Then a gust sweeps you along its line.')
F.room('vault', 6, at=[-3612, 48, 6601], eye=[(0, 3.4, 1.6, 2.8), (6, 2.5, 1.4, 2.2)], look=[.3, .5, 0], light=IN, walk=dict(traveler=[(0, 5, -.8), (1.6, 1.7, -.4)]), aim=dict(traveler=[(0, [0, .6, 0])]), wear=BARE,
       does=HOLD[:3] + [(-.5, 'traveler', 'ready', CORE), (0, 'traveler', 'ready', (-3612, 48, 6601)), (2.2, 'traveler', 'touch', (-3612, 48, 6601))], title='The Trial Vault', text='It pays every fighter once.')
