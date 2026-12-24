"""Wayfarer Ruin, the trial dungeon that stands on any land: from its court to its vault (seed 20261214; stage.py ask "halls wayfarer")."""
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], fill=.55, sky=[.12, .15, .21], ground=[.1, .11, .15], exposure=1.45, lamp=[.5, .36, .25], glow=.6)
F = Film('dg_wayfarer', at=[2283, 52, 9812], music='alone_no_one_here', light='low')
F.player('traveler', light=11)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
CORE, VAULT, CRACKED = (2283, 52, 9812), (2283, 55, 9801), (2272, 55, 9833)
F.room('court', 5, at=[2293, 74, 9885], eye=[(0, -10, 6.5, 9), (5, -8.4, 5.6, 7.6)], look=[.3, 1.6, -1.5], fov=58, light=dict(lamp=[.5, .36, .26], glow=.8, bloom=.15), walk=dict(traveler=[(0, -1.5, 3.5), (1, -1, 2.4), (5, 0, -4)]), wear=SW, title='Wayfarer Ruin', text='A dark stone court that can stand on any land in the End.')
F.room('stair', 4, at=[2293, 59, 9873], eye=[(0, .9, 2.4, -8.5), (4, .7, 2.2, -9.2)], look=[(0, 0, 4, 0), (4, 0, 2.4, -2)], light=IN, walk=dict(traveler=[(0, 0, 7, 0), (4, 0, 1, -6)]), wear=SW, title='The way down', text='Behind the court a stair leads into the island.')
F.room('work', 5, at=[2283, 55, 9831], eye=[(0, -2.6, 3.9, 4.5), (5, -2, 3.8, 3.9)], look=[.2, 0, -.2], fov=74, light=dict(IN, fill=.8, exposure=1.7), walk=dict(traveler=[(0, 2, 3), (2.4, 1.8, .3), (5, 1, -3.2)]), aim=dict(traveler=[(0, [0, 0, 0])]), wear=SW, title='The survey room', text='A map of islands is laid out in the floor.')
F.room('store', 5, at=[2275, 55, 9831], eye=[(0, 1, 2, 1.9), (5, .5, 1.8, 1.8)], look=[-2.6, .8, .9], light=IN, walk=dict(traveler=[(0, .4, -.2), (1.5, -2.5, .4)]), aim=dict(traveler=[(0, [-3, .4, 2.4])]), wear=SW,
       does=[(0, 'traveler', 'ready', CRACKED), (2, 'traveler', 'touch', CRACKED)], title='A side room', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 4, at=[2274, 59, 9851], eye=[(0, 1.6, 1.5, 1.5), (4, 1.1, 1.2, 1.2)], look=[-.8, .4, -.6], light=IN, cast=[('crab', 'endoverhaul:seam_crawler', [-.8, -.6], 300)], title='A den', text='A Seam Crawler has webbed this room.')
F.room('chamber', 4, eye=[(0, -5.6, 5.4, 7), (4, -4, 4.6, 5.6)], look=[0, 1.2, -1], light=IN, does=[(0, 'traveler', 'ready', CORE)], walk=dict(traveler=[(0, 1, 5.8), (4, .3, 3)]), wear=SW, title='The chamber', text='The Trial Core waits in the middle.')
F.room('touch', 4, eye=[(0, 3.2, 2.5, 3.2), (4, 2.7, 2.3, 2.8)], look=[0, 1.2, .4], light=IN, walk=dict(traveler=[(0, -.8, 4), (1.1, 0, 2)]), aim=dict(traveler=[(0, [0, 1, 0]), (2.8, [0, 1, 0]), (3.2, [-5, 1, 4])]), wear=SW,
       does=[(1.5, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and three waves begin.')
F.room('mites', 5, eye=[(0, 3.6, 1.7, 5.4), (5, 3, 1.5, 5)], look=[0, .6, 2.6], fov=58, light=IN, cast=[('m1', 'minecraft:endermite', [1.6, 3.9], 150), ('m2', 'minecraft:endermite', [-1.8, 4.2], 220), ('m3', 'minecraft:endermite', [2.2, 1.8], 90), ('m4', 'minecraft:endermite', [.6, 5], 180)],
       walk=dict(traveler=[(0, 0, 2.6), (1.4, -.3, 2.4), (2.4, .1, 2.8), (5, -.3, 2.4)]), aim=dict(traveler=[(0, 'm1'), (1.8, 'm1'), (2.1, 'm2'), (3.4, 'm2'), (3.7, 'm3')]), wear=SW,
       does=[(1, 'traveler', 'attack', 'm1'), (2.6, 'traveler', 'attack', 'm2'), (4, 'traveler', 'attack', 'm3')], title='First, Endermites', text='They come from all round the chamber.')
F.room('crawler', 6, eye=[(0, 1, 2, 6.7), (6, .7, 1.8, 6.5)], look=[.4, .7, 2.4], fov=68, light=IN, cast=[('foe', 'endoverhaul:seam_crawler', [3, 2.6], 90)],
       walk=dict(traveler=[(0, -.8, 2.6), (2, -.8, 2.6), (2.5, -1.3, 4.2), (3.2, -1, 4), (6, -1, 3.8)]), aim=dict(traveler=[(0, 'foe')]), wear=SW,
       does=[(-1.1, 'execute in minecraft:the_end positioned 2283 53 9812 run kill @e[type=minecraft:endermite,distance=..30]'), (-1.1, 'execute in minecraft:the_end positioned 2283 53 9812 run kill @e[type=endoverhaul:seam_crawler,distance=..30]'), (3.1, 'traveler', 'attack', 'foe'), (4.1, 'traveler', 'attack', 'foe'), (5.1, 'traveler', 'attack', 'foe')], title='Then Seam Crawlers', text='They pounce at where you stood. Step aside, then strike.')
F.room('vault', 6, at=[2283, 55, 9801], eye=[(0, 2.6, 2.3, 4.5), (6, 2.1, 2, 3.9)], look=[-.2, .4, .9], light=IN, walk=dict(traveler=[(0, -2.8, .6), (1.4, -1.5, .7)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=SW,
       does=[(-1.2, 'traveler', 'ready', CORE), (-1.1, 'execute in minecraft:the_end positioned 2283 53 9812 run kill @e[type=minecraft:endermite,distance=..30]'), (-1.1, 'execute in minecraft:the_end positioned 2283 53 9812 run kill @e[type=endoverhaul:seam_crawler,distance=..30]'), (0, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='Beat all three waves and it pays every fighter once.')
