"""Drowned Curtain, the Void Kelp Forest's trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls drowned_curtain")."""
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], sky=[.13, .19, .26], ground=[.1, .13, .16], sun=[.45, .7, .85], fill=.75, exposure=1.45)  # its slate is nearly black
CORE, VAULT, STORE = (-2005, 33, 1577), (-2005, 34, 1565), (-1973, 33, 1605)
F = Film('dg_drowned_curtain', at=list(CORE), music='kelp_between_the_leaves', light='low')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
BARE = dict(traveler=dict(mainhand='minecraft:iron_sword'))
ROOM = 'x=-2015,y=31,z=1562,dx=20,dy=13,dz=29'  # the chamber: who came in the shot before leaves
HOLD = [(-1, f'execute in minecraft:the_end run tp @e[type={k},tag=!foe,tag=!two,{ROOM}] 0 -400 0') for k in ('endoverhaul:seam_crawler', 'minecraft:endermite')] + [
    (-.95, 'traveler', 'ready', CORE), (-.9, 'traveler', 'touch', CORE), (-.7, 'execute in minecraft:the_end run data merge block %d %d %d {arrivals:[],nextWaveAt:99999999L}' % CORE)]  # the trial is on, but only the shot's own creatures come

F.room('court', 5, at=[-1958, 48, 1596], eye=[(0, -13, 8.4, -7), (5, -11, 7, -6)], look=[(0, 0, 3, 1), (5, -1.4, 2.2, .6)], fov=64, light=dict(key=[70, 30], lamp=[.35, .36, .33], glow=.7, bloom=.12, sun=[1.3, 1, .8], fill=.75, exposure=1.25), walk=dict(traveler=[(0, 1.4, .8), (3.4, -3, .6), (5, -3.6, .5)]), aim=dict(traveler=[(0, [-9, 1.2, 0]), (3, [-9, 1.2, 0]), (3.8, [-6, 0, -2])]), wear=SW,
       title='Drowned Curtain', text='In a Void Kelp Forest. Look for a small court of dark slate.')
F.room('shaft', 3.5, at=[-1965, 33, 1596], eye=[(0, -2.8, 1.7, 2.4), (3.5, -2.9, 1.6, 2)], look=[1.5, 2.4, 2.4], fov=72, light=IN, walk=dict(traveler=[(0, 2, 4, 2.5), (3.5, .2, 1, 2.4)]), wear=SW,
       title='The way in', text='A stair winds down fifteen blocks.')
F.room('work', 5.5, at=[-2005, 33, 1596], eye=[(0, 1.4, 2.3, -2.6), (5.5, .5, 2.1, -2.3)], look=[(0, -.4, 1.3, 3), (5.5, -.7, 1.2, 3)], fov=66, light=IN, walk=dict(traveler=[(0, 4.4, .2), (3.2, -2.3, .7), (5.5, -2.4, .8)]), aim=dict(traveler=[(0, [-4, 1.4, .6]), (3, [-4, 1.4, .6]), (3.6, [.6, 1, 4.4])]), wear=BARE,
       title='The ropewalk', text='Cable hangs between posts, beside bales of tendril.')
F.room('store', 5, at=[-1975, 33, 1603], eye=[(0, -2.2, 2.2, -1.3), (5, -1.6, 2, -.9)], look=[1.4, .6, 1.8], light=IN, walk=dict(traveler=[(0, -2, 1.8), (1.4, .6, 1.8)]), aim=dict(traveler=[(0, [2, .5, 2])]), wear=BARE,
       does=[(0, 'traveler', 'ready', STORE), (1.9, 'traveler', 'touch', STORE)], title='A side room', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 4.5, at=[-1986, 33, 1606], eye=[(0, 1.8, 1.8, -2), (4.5, 1.2, 1.5, -1.4)], look=[-.7, .5, 1], light=IN, cast=[('crab', 'endoverhaul:seam_crawler', [-.6, .8], 210)], title='A den', text='Seam Crawlers live here, among webs and egg sacs.')
F.room('chamber', 4.5, eye=[(0, .6, 3.6, 11), (4.5, .3, 3.1, 8.6)], look=[0, 1.8, -2], fov=68, light=IN, does=[(-1, 'traveler', 'ready', CORE)], walk=dict(traveler=[(0, 1.9, 6), (4.5, 1.4, 3)]), aim=dict(traveler=[(0, [0, 1, 0])]), wear=SW, title='The chamber', text='Tendrils hang like curtains round the Trial Core.')
F.room('touch', 4.5, eye=[(0, 2.9, 2.2, 3.6), (4.5, 2.4, 2, 3.1)], look=[-.4, 1.1, .4], light=IN, walk=dict(traveler=[(0, -1.6, 4), (1.2, -.9, 1.9), (3, -.9, 1.9), (4, -1.4, 2.5)]), aim=dict(traveler=[(0, [0, 1, 0]), (2.8, [0, 1, 0]), (3.3, [5, 2, 3])]), wear=SW,
       does=[(-1, 'traveler', 'ready', CORE), (1.5, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and three waves begin.')
FIRM = 'attributes:[{id:"minecraft:generic.knockback_resistance",base:1d},{id:"minecraft:generic.movement_speed",base:.1d}]'  # a blow leaves it in the picture
F.room('wave', 6, eye=[(0, 4.4, 2.5, 7), (6, 3.8, 2.1, 6.4)], look=[(0, .2, .8, 2.4), (6, .3, .8, 2.4)], fov=56, light=IN, cast=[('foe', 'endoverhaul:seam_crawler', [1.6, 3.1], 90, FIRM), ('two', 'endoverhaul:seam_crawler', [2.9, 1.5], 70, FIRM)],
       walk=dict(traveler=[(0, -1.6, 3), (.9, -.2, 3.1), (1.7, -.7, 3), (2.2, -.2, 3.1), (2.9, -.4, 2.6), (3.6, 1.1, 1.5), (4.3, .7, 1.7), (4.8, 1.2, 1.5), (6, .9, 1.6)]), aim=dict(traveler=[(0, 'foe'), (2.8, 'foe'), (3.2, 'two')]), wear=SW,
       does=HOLD + [(1.1, 'traveler', 'attack', 'foe', 'right'), (2.3, 'traveler', 'attack', 'foe', 'slam'), (3.7, 'traveler', 'attack', 'two', 'left'), (4.9, 'traveler', 'attack', 'two', 'stab')], title='Waves of Crawlers', text='Endermites join from the second wave.')
F.room('gust', 5, eye=[(0, .3, 2.3, 8), (5, .5, 2.2, 7.4)], look=[2.2, .9, 1], fov=64, light=IN, walk=dict(traveler=[(0, 2.4, 4.4), (2.4, 2.4, 4), (2.6, 2.4, .7, 2.8), (2.9, 2.4, .8, .8), (3.3, 2.4, 0, -.8), (5, 2.3, 0, -.6)]), aim=dict(traveler=[(0, [2.4, 1.4, 10])]), wear=SW,
       does=HOLD + [(.4, 'traveler', 'gust', {'pos': CORE, 'from': [-2002.1, 33, 1588.5], 'to': [-2002.1, 33, 1567], 'warn': 40})], title='Gusts', text='Dust runs first. Then a gust sweeps you along its line.')
F.room('vault', 6, at=list(VAULT), eye=[(0, -1.9, 1.9, 3.6), (6, -1.5, 1.7, 3)], look=[.3, .6, .2], light=IN, walk=dict(traveler=[(0, -.9, 4), (1.6, .3, 1.7)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=BARE,
       does=HOLD[:2] + [(-.9, 'traveler', 'ready', CORE), (0, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='It pays every fighter once.')
