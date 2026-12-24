"""Keeper Chain-Forge, the Obsidian Wastes' trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls chain_forge")."""
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], fill=.36, exposure=1.15)
F = Film('dg_chain_forge', at=[2107, 44, 9194], music='obsidian_black_glass', light='low')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
CALM = dict(traveler=dict(mainhand='minecraft:iron_sword'))
COURT, WORK, CELLS, DEN, CORE, VAULT = [2069, 59, 9194], [2107, 40, 9222], [2096, 44, 9186], [2117, 44, 9194], (2125, 40, 9222), (2136, 40, 9222)
CRAWLER, HP = 'endoverhaul:chainbound_crawler', 'Health:200f,attributes:[{id:"minecraft:generic.max_health",base:200d}]'

F.shot('land', 5, [dict(at=[1, 0, 1], high=11, wide=20)], 'full', at=COURT, start=30, up=20, side=.25, lift=.15, push=.14, walk=dict(traveler=[(0, -2, 9), (5, .5, 1)]), wear=SW,
       title='Keeper Chain-Forge', text='Look for black posts and pale lamps in the Obsidian Wastes.')
F.room('stair', 4, at=COURT, eye=[(0, -6.6, 2.5, .8), (4, -5.2, 2.2, .5)], look=[6, 1.2, 0], light=dict(lamp=[.5, .36, .26], bloom=.2), walk=dict(traveler=[(0, -2.5, -.6), (4, 4.4, 0)]), aim=dict(traveler=[(0, [12, 0, 0])]), wear=SW,
       title='The way down', text='A stair under the arch leads to the halls.')
F.room('work', 4, at=WORK, eye=[(0, .4, 2.3, 4.6), (4, .2, 2.1, 3.6)], look=[0, 1.7, -4], light=IN, walk=dict(traveler=[(0, 0, -9), (4, 0, -3.4)]), aim=dict(traveler=[(0, [-3, 2.5, -3]), (2, [-3, 2.5, -3]), (3, [3, 2.5, -3])]), wear=SW,
       title='The forge', text='Stone bodies stand in chains by the cold hearths.')
F.room('body', 4, at=WORK, eye=[(0, 2.6, 2.2, .3), (4, 1.9, 2.2, -.1)], look=[-3.4, 2.1, -3], fov=58, light=IN, walk=dict(traveler=[(0, -.6, -3.6), (1.6, -1.8, -3.2)]), aim=dict(traveler=[(0, [-4, 1.6, -3]), (1.8, [-4, 1.6, -3]), (2.4, [-4, 3.6, -3])]), wear=CALM,
       title='An unfinished Keeper', text='Its face has no Eye in it.')
F.room('cells', 5, at=CELLS, eye=[(0, 1.3, 2.1, -.3), (5, 1.1, 1.9, -.6)], look=[-2.2, .6, -3], light=IN, walk=dict(traveler=[(0, .9, -3.2), (1.5, -1.4, -3.5)]), aim=dict(traveler=[(0, [-3, .5, -3])]), wear=CALM,
       does=[(0, 'traveler', 'ready', (2093, 44, 9183)), (2, 'traveler', 'touch', (2093, 44, 9183))], title='The cells', text='A Cracked Vault opens by hand, once for each player.')
F.room('den', 4, at=DEN, eye=[(0, -1.9, 1.3, .3), (4, -1.3, 1.1, 0)], look=[1.5, .6, -.6], light=IN, cast=[('crab', CRAWLER, [1.5, -.7], 60, 'attributes:[{id:"minecraft:generic.movement_speed",base:0d}]')], title='Chainbound Crawler', text='It wears a stone plate, and one green Eye among its own.')
F.room('chamber', 4, at=CORE, eye=[(0, -7.6, 4.2, 5), (4, -6.2, 3.7, 4)], look=[0, .9, 0], light=IN, walk=dict(traveler=[(0, -6.5, -1.5), (4, -3, 0)]), aim=dict(traveler=[(0, [0, .8, 0])]), wear=SW, does=[(0, 'traveler', 'ready', CORE)],
       title='The chamber', text='The Trial Core waits in the middle.')
F.room('touch', 4, at=CORE, eye=[(0, 2.9, 2.2, 3), (4, 2.5, 2, 2.6)], look=[-.4, 1, .2], light=IN, walk=dict(traveler=[(0, -3, .4), (1, -1.7, .2), (2.6, -1.7, .2), (3.2, -2.3, .4)]), aim=dict(traveler=[(0, [0, 1, 0]), (2.8, [0, 1.6, 0]), (3.2, [6, 2, -5])]), wear=SW,
       does=[(1.4, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and three waves begin.')
F.room('wave', 5, at=CORE, eye=[(0, 4.4, 1.9, 5.4), (5, 3.8, 1.7, 5)], look=[(0, .4, .7, 2.8), (5, .8, .7, 2.6)], fov=58, light=IN, cast=[('foe', CRAWLER, [2, 3.2], 90), ('two', CRAWLER, [2.6, -.6], 60)],
       walk=dict(traveler=[(0, 0, 2.6), (1, .2, 3), (2, -.4, 2.8), (3.2, .3, 2.6), (5, .2, 2.8)]), aim=dict(traveler=[(0, 'foe'), (2.8, 'foe'), (3.2, 'two')]), wear=SW,
       does=[(1, 'traveler', 'attack', 'foe'), (2.1, 'traveler', 'attack', 'foe'), (3.4, 'traveler', 'attack', 'two'), (4.4, 'traveler', 'attack', 'two')], title='Waves of Crawlers', text='Clear each wave to bring on the next.')
F.room('lash', 5, at=CORE, eye=[(0, .2, 1.8, 9.2), (5, 0, 1.7, 8.7)], look=[0, .8, 4], fov=60, light=IN, cast=[('foe', CRAWLER, [3.6, 4], 90, 'LashCooldown:34,' + HP)], walk=dict(traveler=[(0, -3.6, 4), (1.2, -3.6, 4), (1.6, -1, 4), (2.6, -1.1, 4), (3.6, -1.7, 3.9), (5, -1.9, 3.9)]), aim=dict(traveler=[(0, [3.6, .8, 4])]), wear=SW, does=[(-1.12, 'traveler', 'ready', CORE), (2.7, 'traveler', 'attack', 'foe'), (3.8, 'traveler', 'attack', 'foe')],
       title='The chain', text='Out of reach, a Crawler lashes it and pulls you in.')
F.room('pulse', 5, at=CORE, eye=[(0, -5.7, 3.1, 5.7), (5, -5.4, 3, 5.4)], look=[-1.4, .8, .5], fov=56, light=IN, walk=dict(traveler=[(0, -3.4, 0, .8), (3.2, -3.4, 0, .8), (4.4, -2, 0, 1.4)]), aim=dict(traveler=[(0, [0, .8, 0])]), wear=SW,
       does=[(-.9, 'traveler', 'touch', CORE), (-.7, 'execute in minecraft:the_end run data merge block %d %d %d {arrivals:[],nextWaveAt:99999999L}' % tuple(CORE)), (-.5, 'execute in minecraft:the_end positioned %d %d %d run kill @e[type=endoverhaul:chainbound_crawler,distance=..30]' % tuple(CORE)), (.4, 'traveler', 'heave', CORE), (2, 'traveler', 'jump')], title='The floor heaves', text='Jump the pulse that runs out from the Core.')
F.room('vault', 5, at=VAULT, eye=[(0, -4, 1.9, 2.4), (5, -3.3, 1.6, 1.9)], look=[-.4, .7, -.2], light=IN, walk=dict(traveler=[(0, -4, -1.6), (1.4, -2.2, -1.5)]), aim=dict(traveler=[(0, [0, .6, 0])]), wear=SW,
       does=[(-1.12, 'traveler', 'ready', CORE), (0, 'traveler', 'ready', VAULT), (2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='It pays every fighter once.')
