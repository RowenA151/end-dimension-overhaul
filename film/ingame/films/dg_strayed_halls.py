"""The Strayed Halls, the caves' dungeons in the Dead Lattice: from a Stray Doorway to the vault, with a look at all five (seed 20261214; stage.py ask stray)."""
from studio import Film, LOOKS
DL = 'endoverhaul:dead_lattice'
IN = dict(LOOKS['halls'], saturation=.85)
CORE = [520, 117, -406]  # the Crystal Hollow's hall
F = Film('dg_strayed_halls', at=CORE, music='cave_inside_the_stone', light='halls')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
IRON = dict(traveler=dict(mainhand='minecraft:iron_sword'))


def hall(name, dur, eye, look, **more):
    F.room(name, dur, eye, look, light=more.pop('light', IN), dim=DL, **more)


DEEP = dict(LOOKS['deep'], fill=.4, exposure=1.15, lamp=[1.1, .7, .45])
HOLD = [(-.9, 'traveler', 'touch', CORE), (-.7, f'execute in {DL} run data merge block 520 117 -406 {{arrivals:[],nextWaveAt:99999999L}}')]  # the trial is on, but only the shot's own creatures come

F.room('door', 5, at=[2788, 24, 3544], eye=[(0, -7.6, 2.6, 3), (5, -6, 2.2, 2.2)], look=[0, 1.6, -.2], fov=62, light=DEEP, walk=dict(traveler=[(0, -5, -.8), (4.6, -1, 0), (5, -.4, 0)]), aim=dict(traveler=[(0, [0, 1.6, 0])]), wear=SW,
       title='Stray Doorway', text='Now and then a cave holds a doorway that breathes in.')
hall('far', 4.5, at=[520, 129, -504], eye=[(0, 14, 13, -19), (4.5, 10, 12, -18)], look=[-4, -1, 8], fov=66, title='Strayed Halls', text='Platforms adrift in the dark. Only doors join them.')
hall('air', 4.5, at=[520, 129, -504], eye=[(0, -2.8, 2.6, -4), (4.5, -2.3, 2.3, -2.8)], look=[1, 1.3, 4], fov=66, walk=dict(traveler=[(0, 1, -2.2), (1, 1.2, -1), (1.9, 1.1, -.8), (4.5, 0, 5.4)]), aim=dict(traveler=[(0, [6, 1.4, 0]), (1.5, [6, 1.4, 0]), (2, [0, 1.4, 6])]), wear=SW,
     title='Watch the air', text='The door that draws it in leads on.')
hall('span', 4, at=[492, 133, -476], eye=[(0, 3.2, 2.6, -12), (4, 2.6, 2.4, -10.6)], look=[-.4, 1.9, -3], fov=64, walk=dict(traveler=[(0, 0, -9.4), (4, 0, -.5)]), wear=SW,
     title='Pieces of a hall', text='Arches, walls and lamps still stand on them.')
hall('store', 5, at=[545, 125, -475], eye=[(0, -2.4, 2.2, -5), (5, -1.9, 1.9, -4.2)], look=[.3, .7, 0], walk=dict(traveler=[(0, .8, -5), (1.6, .4, -1.5)]), aim=dict(traveler=[(0, [0, .6, 0])]), wear=IRON,
     does=[(0, 'traveler', 'ready', (545, 125, -475)), (2, 'traveler', 'touch', (545, 125, -475))], title='A still door', text='Most lead back to the start. A few hide a Cracked Vault.')
hall('stay', 4, at=[494, 136, -440], eye=[(0, -2, 2.5, 2.8), (4, -2.6, 2.2, 3.3)], look=[-5.4, 1, 6], fov=60, walk=dict(traveler=[(0, 0, 6.6), (2.6, -3.6, 6.5)]), aim=dict(traveler=[(0, [-6, 1.4, 6])]), wear=IRON,
     title='Someone stayed', text='A shape of sculk stands on the last platform before the trial.')
for name, at, kind, spots, text, nbt in (
        ('grotto', [8, 117, -444], 'endoverhaul:tear_cube', [(1.9, -3.2, 330), (-1.9, -3.6, 30)], 'Weeping Grotto: sunk basins and Tear Cubes.', 'Size:2'),
        ('lantern', [1032, 117, -444], 'endoverhaul:seam_crawler', [(1.3, -5.6, 200), (-1.4, -4.4, 160)], 'Lantern Hollow: a great root and Seam Crawlers.', ''),
        ('heart', [1544, 117, -406], 'endoverhaul:shellless_shulker', [(.7, -6.4, 200), (-.9, -4.8, 160)], 'Heart Hollow: four sunk chambers and Shellless Shulkers.', ''),
        ('breach', [2056, 117, -406], 'endoverhaul:aberrant_enderman', [(1.4, -5.4, 200), (-.9, -3.8, 160)], 'Deep Breach: a torn floor and Aberrant Endermen.', '')):
    hall(name, 2.75, at=at, eye=[(0, .5, 3.9, -10.8), (2.75, .4, 3.6, -10)], look=[0, .4, -3], fov=62, cast=[(f'{name}{i}', kind, [x, z], yaw, nbt) for i, (x, z, yaw) in enumerate(spots)],
         light=dict(IN, fill=.6, exposure=1.45, rim=[.5, .75, .95]) if name in ('grotto', 'breach') else IN, title='Each cave has its own hall' if name == 'grotto' else None, text=text)
hall('touch', 4, eye=[(0, -4.8, 2.4, -3), (4, -4, 2.2, -2.8)], look=[.2, 1, -.8], fov=60, walk=dict(traveler=[(0, .3, -6), (1.3, .2, -1.9)]), aim=dict(traveler=[(0, [0, .8, 0]), (2.6, [0, .8, 0]), (3.1, [-6, 2, 4])]), wear=SW,
     does=[(0, 'traveler', 'ready', CORE), (1.6, 'traveler', 'touch', CORE)], title='The Trial Core', text='The last platform holds it. Touch it to begin.')
hall('wave', 5.5, eye=[(0, 5.4, 3.3, -7.2), (5.5, 4.9, 3, -6.9)], look=[0, .7, -4.7], fov=56, cast=[('foe', 'endoverhaul:chime_crawler', [0, -2.8], 180), ('two', 'endoverhaul:chime_crawler', [-1, 2.4], 180)],
     walk=dict(traveler=[(0, 0, -7.4), (.9, 0, -5.2), (1.5, 0, -6), (2.2, 0, -5.2), (3.2, 0, -6.2), (4.1, 0, -5.4), (5.5, 0, -5.6)]), aim=dict(traveler=[(0, 'foe'), (3.4, 'foe'), (3.8, 'two')]), wear=SW,
     does=HOLD + [(.9, 'traveler', 'attack', 'foe', 'right'), (2.2, 'traveler', 'attack', 'foe', 'left'), (4.1, 'traveler', 'attack', 'two', 'slam')], title='Three waves', text='In a Crystal Hollow\'s hall it is Chime Crawlers that come.')
hall('in', 2.2, eye=[(0, -5.2, 2.4, -3.4), (2.2, -5.6, 2.3, -3.1)], look=[-10, 1.4, .2], fov=66, walk=dict(traveler=[(0, -6.8, .3), (2, -10.8, 0), (2.2, -11, 0)]), wear=SW, does=[(-1, 'traveler', 'ready', CORE)],
     title='The side doors', text='Step into one.')
hall('out', 3, eye=[(0, 5.4, 2.5, 3.2), (3, 5.2, 2.4, 2.9)], look=[10, 1.4, 0], fov=62, walk=dict(traveler=[(0, 10.8, 0), (1.8, 8, -.2), (3, 7.4, -.5)]), aim=dict(traveler=[(0, [3, 1.4, 0]), (1.6, [3, 1.4, 0]), (2.2, [2, 1, -5])]), wear=SW, does=[(-1, 'traveler', 'ready', CORE)],
     text='You come out of the other, across the arena.')
hall('vault', 5, at=[520, 117, -399], eye=[(0, 3, 2.1, -4), (5, 2.2, 1.8, -3.1)], look=[-.3, .8, -.3], walk=dict(traveler=[(0, -.6, -3.8), (1.3, -.9, -1.6)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=IRON,
     does=[(-1, 'traveler', 'ready', CORE), (0, 'traveler', 'ready', (520, 117, -399)), (2, 'traveler', 'touch', (520, 117, -399))], title='The Trial Vault', text='It pays every fighter once. The door behind it leads home.')
