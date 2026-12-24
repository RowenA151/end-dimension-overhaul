"""The Elder Aerie, the High Roost's dungeon: a hanging ribcage from its causeway to the vault in the elder's jaws (seed 20261214; stage.py ask "endoverhaul locate aerie")."""
from studio import Film
CORE, VAULT, HOARD = (4165, 353, 3461), (4161, 353, 3471), (4170, 382, 3459)
F = Film('dg_elder_aerie', at=[4165, 353, 3461], music='sky_high_roost', light='low')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
HAND = dict(traveler=dict(mainhand='minecraft:iron_sword'))
KILL = [(-1.1, f'execute in minecraft:the_end positioned 4165 360 3461 run kill @e[type=endoverhaul:{k},distance=..90]') for k in ('wyrm', 'wyrm_shadow')]
START = KILL + [(-1.05, 'traveler', 'ready', CORE), (-.9, 'traveler', 'touch', CORE)]  # the trial is on, whichever shots are filmed
HOLD = [(t, 'data merge block 4165 353 3461 {arrivals:[],nextWaveAt:99999999L}') for t in (-.8, -.7, -.5, -.3)]  # and none of its own creatures come
F.room('far', 4.5, at=[4114, 365, 3473], eye=[(0, -15, 8, -4.6), (5, -13, 7.7, -4.2)], look=[(0, 40, 8, -13)], fov=74, walk=dict(traveler=[(0, -2.2, 0, .6), (2.6, 1.6, 0, .4), (5, 1.8, 0, .4)]), aim=dict(traveler=[(0, [40, 4, -6]), (2.8, [40, 4, -6]), (3.6, [50, 40, -10])]), wear=HAND,
       title='The Elder Aerie', text='A dungeon in the sky, hung inside giant ribs.')
F.room('door', 3.5, at=[4145, 366, 3466], eye=[(0, -11, 3.6, 3), (4, -5.5, 3, 2.4)], look=[(0, -4, .6, 0), (4, 3, 1.2, -1.5)], fov=60, walk=dict(traveler=[(0, -5.6, -1, 1), (3.8, 4.5, 0, -2)]), wear=HAND, title='The way in', text='A broken causeway leads in between two ribs.')
F.room('stair', 4.5, at=[4154, 361, 3453], eye=[(0, 5.5, 5.5, 5), (5, 7, 2.6, 4)], look=[(0, -1.5, 3.4, 5), (2.2, -1.5, 1.6, 1.5), (5, 2.5, -1.4, -2)], fov=60,
       walk=dict(traveler=[(0, -1.4, 4, 8), (.9, -1.3, 2, 4.5), (1.6, -1.1, 1, 2.3), (2.2, -1.1, 0, .5), (2.7, -.8, -1, -.9), (3.5, 1, -2, -1.8), (4.2, 3, -3, -2.2), (5, 5.3, -4, -2.3)]), wear=HAND, title='The backbone', text='Its bones are the stair, down past the nests.')
F.room('eggs', 4, at=[4160, 372, 3467], eye=[(0, -.2, 3, 2.4), (5, .3, 2.5, 1.7)], look=[3.6, .3, -2.4], fov=60, cast=[('sleeper', 'endoverhaul:wyrm', [3, -5], 160, 'RestTicks:4000,Nook:1144316740788595L')], walk=dict(traveler=[(0, 3.4, 2), (2, 5, .2)]), aim=dict(traveler=[(0, [4.5, .6, -2.5]), (2.8, [4.5, .6, -2.5]), (3.3, 'sleeper')]), wear=HAND,
       does=[(0, 'traveler', 'crouch', dict(on=True)), (6, 'traveler', 'crouch', dict(on=False))], title='A small nest', text='One of the small nests holds a clutch of Wyrm Eggs.')
F.room('hoard', 4, at=[4170, 382, 3459], eye=[(0, -3.8, 2.6, 5), (5, -2.6, 2, 3.8)], look=[.2, .7, .8], walk=dict(traveler=[(0, 0, 5.4), (1.8, .5, 1.8)]), aim=dict(traveler=[(0, [0, .6, 0])]), wear=HAND,
       does=[(0, 'traveler', 'ready', HOARD), (2.3, 'traveler', 'touch', HOARD)], title='The hoard', text='A Cracked Vault opens by hand, once for each player.')
F.room('yard', 4, at=[4171, 405, 3444], eye=[(0, -3, 3.4, 7.4), (5, -1.8, 2.9, 6.2)], look=[.2, 1.2, -2], cast=[('yoked', 'endoverhaul:yoked', [-.5, -.5], 160)], walk=dict(traveler=[(0, 2.6, 2), (2.2, 1.6, 1)]), aim=dict(traveler=[(0, 'yoked')]), wear=HAND,
       title='The haulers\' yard', text='A hoist, a last load, and sometimes one of the Yoked.')
F.room('nest', 3.5, eye=[(0, 5, 10, -15), (4, 4, 9, -13)], look=[-1.5, 1, 3], walk=dict(traveler=[(0, 2.5, -8), (4, 1, -4)]), wear=SW, does=KILL + [(0, 'traveler', 'ready', CORE)], title='The great nest', text='The Trial Core waits in front of the elder\'s skull.')
F.room('touch', 4.5, eye=[(0, 2.8, 2.3, -3.6), (5, 2.2, 2.1, -3.2)], look=[-.4, 1.3, .6], walk=dict(traveler=[(0, -4.6, 1.4), (1.3, -1.8, .5)]), aim=dict(traveler=[(0, [0, 1, 0]), (3, [0, 1, 0]), (3.6, [5, 5, 4])]), wear=SW, does=KILL + [(-.5, 'traveler', 'ready', CORE), (1.7, 'traveler', 'touch', CORE)], title='Touch it', text='Three waves come: Wyrms, then their shadows too.')
F.room('dive', 5.5, eye=[(0, 2.6, 2.6, -9.2), (5.5, 2.2, 2.3, -8.4)], look=[(0, 4.4, 1.9, -1.4), (2.4, 3.4, 1.9, -1.2), (3.6, 1.6, 1.9, -1)], fov=72, cast=[('foe', 'endoverhaul:wyrm', [10.5, -3.2], 90, 'Health:60f', dict(rise=2.5))], walk=dict(traveler=[(0, -.6, -3.4), (1.6, -.4, -3.4), (2.6, -.4, -3.4), (3.4, -1.2, -3.4), (4.2, -.6, -3.2), (5.5, -.4, -3.2)]), aim=dict(traveler=[(0, 'foe')]), wear=SW,
       does=START + HOLD + [(-.6, 'traveler', 'attack', 'foe'), (1.4, 'traveler', 'use', dict(off=1)), (3.8, 'traveler', 'release'), (4.4, 'traveler', 'attack', 'foe', 'uppercut')], title='Wyrms', text='One rears back before it dives. Raise your shield.')
F.room('gust', 5, eye=[(0, 6.2, 2.2, 2.6), (5, 5.8, 1.9, 2)], look=[(0, 3.6, -.4, -3), (2.2, 4.6, -1, -3), (5, 4.6, -.8, -3)], fov=66, walk=dict(traveler=[(0, 1, 0, -3), (1.2, 3, 0, -3), (1.6, 4, -2, -3), (2, 5, -3, -3), (3.9, 5, -3, -3), (4.5, 5, -3, -4)]), aim=dict(traveler=[(0, [-6, 1, -3]), (3.4, [-6, 1, -3]), (4, [7, 2, 4])]), wear=SW,
       does=START + HOLD + [(.3, 'traveler', 'gust', {'pos': CORE, 'from': [4154, 353, 3458.5], 'to': [4177, 353, 3458.5], 'warn': 44}), (2, 'traveler', 'crouch', dict(on=True)), (3.8, 'traveler', 'crouch', dict(on=False))], title='Gusts', text='They sweep the floor, but pass over its hollows.')
F.room('vault', 4.5, at=[4161, 353, 3471], eye=[(0, 3.8, 2.3, -5.6), (6, 2.6, 1.9, -4)], look=[-.5, 1.5, 0], walk=dict(traveler=[(0, 1.6, -4.4), (1.3, .7, -2.2), (2, -.3, -1.4)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=SW,
       does=KILL + [(-1, 'traveler', 'ready', CORE), (0, 'traveler', 'ready', VAULT), (2.8, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='Win, and it pays every fighter from between the jaws.')
F.room('crown', 3.5, at=[18285, 371, -9976], eye=[(0, 40, 22, 24), (5, 37, 21, 19)], look=[0, 5, 0], fov=62, light=dict(key=[60, 30], fill=.5, exposure=1.25), title='No two alike', text='Another Aerie is an open nest in a crown of claws.')
F.room('crag', 4, at=[48668, 365, -49403], eye=[(0, -5, 10, -56), (5, -1, 8, -50)], look=[0, 2, 0], fov=64, walk=dict(traveler=[(0, 17, -2, -36), (1.5, 14.5, -1, -31.5), (4, 9, 0, -25)]), wear=HAND, light=dict(key=[60, 24], fill=.5, exposure=1.2),
       title='Or a hollow rock', text='A third is a hall in a crag, grooved as if by coils.')
