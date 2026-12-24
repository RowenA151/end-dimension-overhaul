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


F.room('door', 5, at=[2788, 24, 3544], eye=[(0, -8.5, 2.6, 3.6), (5, -6.6, 2.2, 2.8)], look=[0, 1.5, 0], fov=60, light=LOOKS['deep'], walk=dict(traveler=[(0, -6.5, .6), (5, -1.6, 0)]), wear=SW,
       title='Stray Doorway', text='Now and then a cave holds a doorway that breathes in.')
hall('far', 5, at=[520, 129, -504], eye=[(0, 13, 9, -17), (5, 10, 8, -15)], look=[-3, 0, 6], fov=70, walk=dict(traveler=[(0, 0, -4), (4, 0, .5)]), aim=dict(traveler=[(0, [0, 1, 8]), (2, [-14, 3, 14]), (3.6, [14, 1, 10])]), wear=SW,
     title='Strayed Halls', text='Platforms adrift in the dark. Only doors join them.')
hall('air', 4, at=[520, 129, -504], eye=[(0, -2.6, 2.3, -2.4), (4, -2, 2.1, -1.4)], look=[1.2, 1.4, 5], fov=66, walk=dict(traveler=[(0, 1, -.5), (.8, 1, .2), (3.6, 0, 5.8)]), aim=dict(traveler=[(0, [5, 1.4, 0]), (.6, [5, 1.4, 0]), (1, [0, 1.4, 6])]), wear=SW,
     title='Watch the air', text='The door that draws it in leads on.')
hall('span', 4, at=[492, 133, -476], eye=[(0, 4.5, 3, -11), (4, 3.8, 2.8, -9.5)], look=[0, 1.8, 1], fov=66, walk=dict(traveler=[(0, 0, -7.5), (4, 0, 1)]), wear=SW,
     title='Pieces of a hall', text='Arches, seats and lamps still stand on them.')
hall('store', 5, at=[545, 125, -475], eye=[(0, -2.4, 2.2, -5), (5, -1.9, 1.9, -4.2)], look=[.3, .7, 0], walk=dict(traveler=[(0, .8, -5), (1.6, .4, -1.5)]), aim=dict(traveler=[(0, [0, .6, 0])]), wear=IRON,
     does=[(0, 'traveler', 'ready', (545, 125, -475)), (2, 'traveler', 'touch', (545, 125, -475))], title='A still door', text='Most lead back to the start. A few hide a Cracked Vault.')
for name, at, kind, spots, text, nbt in (
        ('grotto', [8, 117, -444], 'endoverhaul:tear_cube', [(3, -4, 200), (-4, -3, 150)], 'Weeping Grotto: sunk basins and Tear Cubes.', 'Size:2'),
        ('lantern', [1032, 117, -444], 'endoverhaul:seam_crawler', [(2.5, -4, 200), (-3, -4, 160)], 'Lantern Hollow: a great root and Seam Crawlers.', ''),
        ('heart', [1544, 117, -406], 'endoverhaul:shellless_shulker', [(2.5, -4, 200), (-3, -3, 160)], 'Heart Hollow: four sunk chambers and Shellless Shulkers.', ''),
        ('breach', [2056, 117, -406], 'endoverhaul:aberrant_enderman', [(2.5, -4, 200), (-3, -4, 160)], 'Deep Breach: a torn floor and Aberrant Endermen.', '')):
    hall(name, 3, at=at, eye=[(0, 6, 5.5, -11.5), (3, 5, 5, -10.5)], look=[0, .8, 0], fov=66, cast=[(f'{name}{i}', kind, [x, z], yaw, nbt) for i, (x, z, yaw) in enumerate(spots)], title='Five caves, five halls' if name == 'grotto' else None, text=text)
hall('touch', 4, eye=[(0, 3.4, 2.6, -3.6), (4, 2.8, 2.4, -3)], look=[0, 1.2, 0], walk=dict(traveler=[(0, -1, -4.4), (1.2, -.4, -2)]), aim=dict(traveler=[(0, [0, 1, 0]), (2.6, [0, 1, 0]), (3.1, [-6, 2, 4])]), wear=SW,
     does=[(0, 'traveler', 'ready', CORE), (1.5, 'traveler', 'touch', CORE)], title='The Trial Core', text='The last platform holds it. Touch it to begin.')
hall('wave', 6, eye=[(0, 4.4, 2.2, -6), (6, 3.8, 2, -5.6)], look=[-.4, .9, -3], fov=62, cast=[('foe', 'endoverhaul:chime_crawler', [-2.2, -3], 270), ('two', 'endoverhaul:chime_crawler', [-1, 1.6], 200)],
     walk=dict(traveler=[(0, 1.4, -3.4), (1, .6, -3.4), (1.7, 1.6, -3.6), (2.6, .9, -3.4), (4, 1.2, -3), (6, 1.4, -3.2)]), aim=dict(traveler=[(0, 'foe'), (3.4, 'foe'), (3.9, 'two')]), wear=SW,
     does=[(.9, 'traveler', 'attack', 'foe'), (2.4, 'traveler', 'attack', 'foe'), (4.4, 'traveler', 'attack', 'two')], title='Each cave has its own waves', text='Chime Crawlers fight in the Crystal Hollow\'s hall.')
hall('across', 5, eye=[(0, 2, 9, -16), (5, 2, 8.6, -15.4)], look=[0, 0, -1], fov=78, walk=dict(traveler=[(0, -5, -1), (1.8, -10.8, 0), (1.8, 9.4, 0), (4.4, 3, -2)]), wear=SW,
     title='The side doors', text='Step into one and you come out of the other.')
hall('vault', 5, at=[520, 117, -399], eye=[(0, 2.6, 2, -3.8), (5, 1.9, 1.7, -3)], look=[0, .7, -.3], walk=dict(traveler=[(0, -.8, -4), (1.4, -.8, -1.6)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=IRON,
     does=[(0, 'traveler', 'ready', (520, 117, -399)), (2, 'traveler', 'touch', (520, 117, -399))], title='The Trial Vault', text='It pays every fighter once. The door behind it leads home.')
