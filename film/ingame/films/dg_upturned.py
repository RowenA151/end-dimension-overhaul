"""Upturned, the Inverted Shelf's trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls upturned").
The fight shots each wake the core anew and hold back its own creatures, so any of them can be filmed by itself."""
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], fill=.38, exposure=1.12, glow=.55, bloom=.12)
CORE, VAULT, STORE = [5738, 43, 5976], [5748, 41, 5976], [5698, 45, 5965]
F = Film('dg_upturned', at=CORE, music='inverted_upfall', light='low')
F.player('traveler', light=6)
F.player('leaper', light=6)  # the traveler again, off the ground's leash for the shot that throws them up
del F.actors['leaper']['floor']
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
BARE = dict(traveler=dict(mainhand='minecraft:iron_sword'))
ROOM = 'x=5726,y=38,z=5964,dx=24,dy=13,dz=24'  # the chamber: who came in the shot before leaves
# the trial is on, but only the shot's own creatures come
HOLD = [(-1.12, f'tp @e[type={k},{ROOM}] 0 -400 0') for k in ('endoverhaul:shellless_shulker', 'endoverhaul:shellward')] + [
    (-.9, 'traveler', 'touch', CORE), (-.7, 'data merge block 5738 43 5976 {arrivals:[],nextWaveAt:99999999L}')] + [(-.6, f'tp @e[type={k},tag=!film,{ROOM}] 0 -400 0') for k in ('endoverhaul:shellless_shulker', 'endoverhaul:shellward')]

F.room('court', 5, at=[5700, 60, 6000], eye=[(0, 10, 5.2, 9.4), (5, 8.6, 4.6, 8)], look=[(0, 1.6, 1.4, -.4), (5, .8, 1.2, -.8)], fov=58, light=dict(lamp=[.4, .3, .26], glow=.7, bloom=.1, sun=[1.2, .85, .66]),
       walk=dict(traveler=[(0, 8, 2.4), (2.6, 3.6, .8), (5, 1.6, -1.2)]), wear=BARE, title='Upturned', text='Look for a small purpur court with a stair.')
F.room('stair', 3.5, at=[5700, 45, 5976], eye=[(0, -1.7, 2.1, -3), (3.5, -1.3, 1.9, -2.6)], look=[(0, .3, 1.5, 3), (3.5, .6, 1.4, 1)], fov=68, light=IN, walk=dict(traveler=[(0, 0, 6), (3.5, .8, .6)]), aim=dict(traveler=[(0, [0, 1.6, 0]), (1.6, [0, 1.6, -4]), (2.6, [5, 2, 0])]), wear=BARE,
       title='The way in', text='A stair winds down to the halls.')
F.room('work', 5.5, at=[5720, 41, 5976], eye=[(0, 4.2, 1, 2.8), (5.5, 3.6, 1.2, 2.4)], look=[(0, -3, 2.6, -1), (5.5, -2, 3, -.8)], fov=74, light=IN, walk=dict(traveler=[(0, -3.6, 0), (3.4, 1, -.3)]),
       aim=dict(traveler=[(0, [0, 1.6, 0]), (1.6, [3, 1.6, 0]), (2.6, [3, 5, .6]), (4.1, [3, 5, .6]), (5, [-2, 4.6, -4])]), wear=BARE, title='Which way is up?', text='It was built on its ceiling: beams underfoot, paving and lamp posts overhead.')
F.room('store', 4.5, at=[5700, 45, 5968], eye=[(0, 2.2, 2.2, 1.4), (4.5, 1.4, 1.9, .4)], look=[-1.7, .7, -2.4], light=IN, walk=dict(traveler=[(0, -1, 2), (1.4, -2.1, -1)]), aim=dict(traveler=[(0, [-2, .5, -3])]), wear=BARE,
       does=[(0, 'traveler', 'ready', STORE), (1.8, 'traveler', 'touch', STORE)], title='A side room', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 4, at=[5738, 39, 5993], eye=[(0, 2.6, 2.4, -3.3), (4, 2.3, 2.2, -3)], look=[-.2, 1, .4], fov=66, light=IN, cast=[('home', 'minecraft:shulker', [1.4, .8], 0)], walk=dict(traveler=[(0, -1.3, -2.6), (1.2, -1.4, -1.6), (4, -1.6, -1.5)]), aim=dict(traveler=[(0, 'home')]), wear=SW,
       does=[(1, 'traveler', 'use', dict(off=1)), (3.6, 'traveler', 'stop')], title='A den', text='Shulkers live here now.')
F.room('chamber', 4, eye=[(0, -9, 3.6, 6), (4, -7, 3.2, 5)], look=[.5, .9, 0], light=IN, does=[(0, 'traveler', 'ready', CORE)], title='The chamber', text='The Trial Core stands on a raised platform.')
F.room('over', 5, eye=[(0, -10.6, .9, -2.6), (5, -9.8, .7, -2.4)], look=[(0, -3, 1.6, .4), (1.4, -3, 1.8, .4), (3, -3, 3, .3), (5, -3, 3.1, .3)], fov=76, light=IN, walk=dict(traveler=[(0, -7.4, .5), (1.8, -4.4, .9), (5, -4.2, .9)]), aim=dict(traveler=[(0, [0, 1, 0]), (1.2, [0, 1, 0]), (2.2, [0, 6, 0])]), wear=BARE,
       title='And a second platform', text='It hangs over the first, steps and all, the other way up.')
F.room('touch', 5, eye=[(0, 3.4, 2.4, 3.4), (5, 2.8, 2.2, 2.9)], look=[-.4, 1.1, .2], light=IN, walk=dict(traveler=[(0, -4.6, .6), (1.4, -1.8, .2)]), aim=dict(traveler=[(0, [0, 1, 0]), (3.1, [0, 1, 0]), (3.7, [-3, 1.4, 6])]), wear=BARE,
       does=[(-.9, 'traveler', 'ready', CORE), (1.8, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and the waves begin.')
F.room('wave', 5.5, eye=[(0, .2, 1.6, 6.9), (5.5, -.2, 1.5, 6.4)], look=[-.4, .8, 2.4], fov=54, light=IN, cast=[('foe', 'endoverhaul:shellless_shulker', [1.9, 3], 90, 'Health:12f'), ('two', 'endoverhaul:shellless_shulker', [-4, 2.4], 270)],
       walk=dict(traveler=[(0, -.6, 2.6), (.5, 0, 2.8), (1.2, 0, 2.8), (1.9, .6, 2.8), (2.6, .4, 2.7), (3.4, -.9, 2.6), (4, -.5, 2.7), (4.4, -1, 2.6), (5.5, -1, 2.6)]), aim=dict(traveler=[(0, 'foe'), (2.5, 'foe'), (2.9, 'two')]), wear=BARE,
       does=HOLD + [(.5, 'traveler', 'attack', 'foe', 'right'), (1.9, 'traveler', 'attack', 'foe', 'uppercut'), (3.4, 'traveler', 'attack', 'two', 'left'), (4.5, 'traveler', 'attack', 'two', 'stab')], title='Shellless Shulkers', text='They leap and bite. Clear each wave in time.')
F.room('lift', 5, eye=[(0, 1.4, 1.5, 7.8), (5, 1, 1.5, 7.4)], look=[(0, 1.2, 1.2, 1.6), (1.85, 1.2, 1.2, 1.6), (2.35, 1.2, 3.7, 1.6), (2.8, 1.2, 3.7, 1.6), (3.3, 1.2, 1.4, 1.6), (5, 1.2, 1.2, 1.6)], fov=64, light=IN, cast=[('foe', 'endoverhaul:shellless_shulker', [-2.4, 2.4], 270)],
       walk=dict(leaper=[(0, 3.2, 0, 1.8), (1, 1.9, 0, 2.4), (1.95, 1.9, 0, 2.4), (2.05, 1.9, 1.7, 2.4), (2.2, 1.9, 3.4, 2.4), (2.4, 2, 4.4, 2.4), (2.6, 2, 4.7, 2.4), (2.8, 2.1, 4.4, 2.4), (3, 2.2, 3.2, 2.4), (3.2, 2.3, 1.5, 2.4), (3.35, 2.4, 0, 2.4), (5, 3, 0, 2.4)]),
       aim=dict(leaper=[(0, 'foe'), (1.2, 'foe'), (1.6, [1.4, 0, 4]), (2.1, [1.2, 0, 4]), (2.9, [1.6, 0, 4]), (3.6, 'foe')]), wear=dict(leaper=BARE['traveler']), does=HOLD + [(.45, 'traveler', 'lift', {'pos': CORE, 'to': [5740.4, 43, 5978.9]})], title='The floor throws you', text='Grit floats up first. Step off before it lets go.')
F.room('ward', 5.5, eye=[(0, -.6, 1.7, 6.6), (5.5, -.2, 1.5, 6)], look=[.6, .8, 1.8], fov=56, light=IN, cast=[('foe', 'endoverhaul:shellward', [3.4, 2], 90)],
       walk=dict(traveler=[(0, -1.6, 2), (.7, -1.6, 2.4), (1.3, -.2, 2.6), (2.2, .1, 2.6), (2.9, -.7, 2.6), (4, -.6, 2.6), (5.5, -.8, 2.6)]), aim=dict(traveler=[(0, 'foe')]), wear=SW, does=HOLD + [(1.5, 'traveler', 'attack', 'foe', 'slam'), (3, 'traveler', 'use', dict(off=1)), (5, 'traveler', 'stop')], title='A Shellward', text='Shut, it is hard to hurt. Strike while its Eye is open.')
F.room('vault', 5.5, at=VAULT, eye=[(0, -4.2, 2.3, 3.2), (5.5, -3.3, 1.9, 2.6)], look=[-1, .7, 0], light=IN, walk=dict(traveler=[(0, -4.6, -1.2), (1.5, -1.8, -.5)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=BARE,
       does=HOLD[:2] + [(-.9, 'traveler', 'ready', CORE), (0, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='It pays every fighter once.')
