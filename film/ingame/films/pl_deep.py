"""The deep void: its shoals and a Tearspout, the Hanging Waters, the Hushed Shoals and the Bone Shoals (seed 20261214; stage.py ask deep). Facts: docs/21."""
from studio import Film
SPOUT, FALL, LAKE, RING, RIBS, JAWS, CRAB = [4068, -36, 3732], [4114, -33, 3634], [4394, -35, 3710], [4123, -27, 3780], [4118, -44, 4053], [4040, -39, 4091], [4026, -39, 4088]
OPEN = dict(fill=.5, exposure=1.35)
F = Film('pl_deep', at=SPOUT, music='deep_no_floor', light='deep', wait=25)
F.player('traveler', light=9)
F.player('riser', light=9)
del F.actors['riser']['floor']  # carried up in the air
F.swimmer('swimmer', light=9)
E = 'endoverhaul:'
SW = dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield')

GOAL = [LAKE[0] + .5, LAKE[1] - 2.2, LAKE[2] - 16]

F.room('shoals', 4, eye=[(0, -25, 7, 15), (4, -23, 6, 13.5)], look=[4, -1.5, -3], fov=62, light=OPEN, walk=dict(traveler=[(0, -18, 6), (4, -14, -2)]), aim=dict(traveler=[(0, [0, 2, 0])]), wear=dict(traveler=SW),
       title='The deep void', text='Shoals of dark rock lie far below the islands.')
F.room('spout', 3.5, eye=[(0, -9.5, 4, -8.8), (3.5, -9, 3.5, -8.2)], look=[(0, 0, 3.2, 0), (3.5, -.8, 1.8, 0)], fov=62, light=OPEN, wear=dict(riser=SW),
       walk=dict(riser=[(0, .5, -6, .5), (1, .5, 5.2, .5), (1.4, .2, 5.7, .2), (1.8, -1.4, 4.6, -.8), (2.3, -3.6, 0, -2.4), (3.5, -4.6, 0, -4)]), aim=dict(riser=[(0, [-6, 3, -5]), (3.5, [-9, 1, -8])]), title='Tearspout', text='Jump into a Tearspout and it carries you up.')
F.room('waters', 4, at=FALL, eye=[(0, 13, .5, 22), (4, 12, .2, 20)], look=[0, 0, 0], fov=70, light=OPEN, fly=dict(swimmer=[(-1, 11, -4.3, 12), (0, 10, -4.3, 10.5), (4, 5, -4.3, 4), (5, 4, -4.3, 3)]),
       title='The Hanging Waters', text='Lakes hang in the air. Falls run from one to the next.')
F.shot('tow', 3.5, ['ray'], 'full', at=LAKE, start=122, up=20, follow=4, preroll=1.6, light=OPEN, cast=[('ray', E + 'tideray', [0, -2.6, 5], 180, None, dict(wide=4.4, high=1.6))],
       beside=dict(swimmer='ray'), fly=dict(swimmer=[(-1, 0, .3, 5.4), (0, 0, .3, 2.8), (3.5, 0, .3, -6.3), (4.5, 0, .3, -8.9)]), does=[(t, dict(do='swim', tag='ray', pos=GOAL)) for t in (-1.3, -.5, .5, 1.5, 2.5)], title='Tideray', text='Swim in its wake and it tows you.')
F.shot('air', 4, ['swimmer', 'bell'], 'full', at=LAKE, start=70, up=4, preroll=1.4, light=OPEN, cast=[('bell', E + 'bellfish', [0, .3, -1.6], 0, 'NoAI:1b', dict(wide=1, high=1))],
       fly=dict(swimmer=[(-1, 0, 0, 4), (0, 0, 0, 2.6), (1.4, 0, 0, .8), (4, 0, 0, .3), (5, 0, 0, .2)]), does=[(1.6, {'do': 'call', 'tag': 'bell', 'what': 'give', 'with': 'swimmer'})], title='Bellfish', text='Short of breath? It gives you the air in its brow.')
F.room('hushed', 4.5, at=RING, eye=[(0, -10, 8, -20), (4.5, -8, 6.5, -15)], look=[(0, 0, 1.5, -8), (4.5, 3, 1.5, -1)], fov=62, light=dict(OPEN, exposure=1.6), wear=dict(traveler=SW), walk=dict(traveler=[(0, -6, -15), (2, -4.5, -11.5)]), aim=dict(traveler=[(0, [0, 1, 0])]),
       does=[(t, dict(do='charge', pos=[4123 + x, y, 3780 + z])) for t, x, y, z in ((.3, -5, -24, -14), (.9, -4, -26, -12), (1.4, -5, -26, -12), (1.9, -4, -26, -11), (2.4, -4, -26, -11))], title='The Hushed Shoals', text='Sculk carries your steps to a ring of the First.')
F.room('ribs', 4, at=RIBS, eye=[(0, 22, 6.5, -3), (4, 21, 6, -2.8)], look=[(0, 2, 5, 4), (4, 2, 6, 4)], fov=66, light=OPEN, preroll=1.6, wear=dict(traveler=SW), walk=dict(traveler=[(0, 9, 1), (4, 15, -1.5)]), aim=dict(traveler=[(0, [16, 5, 4]), (4, [22, 8, 8])]),
       does=[(-1.2, dict(do='breath', tick=60))], title='The Bone Shoals', text="Light runs through a fallen dragon's marrow.")
F.room('breath', 4, at=JAWS, carried=dict(traveler=[(1, 3)]), eye=[(0, -14, 5, 16), (4, -14.6, 4.6, 15.3)], look=[-8.5, 2.8, 2], fov=66, light=OPEN, preroll=2.6, wear=dict(traveler=SW), walk=dict(traveler=[(0, -9.6, 7), (1.4, -9.6, 7), (2.1, -12.8, 8.6), (4, -13.6, 9)]), aim=dict(traveler=[(0, [0, 5, 0])]),
       does=[(-2.2, dict(do='breath', tick=260 - 72))], text='It leaves the jaws as a breath that pushes you back.')
F.shot('crab', 4.5, ['crab'], 'full', at=CRAB, start=60, up=10, light=OPEN, cast=[('crab', E + 'knucklebone', [0, 0], 90, None, dict(wide=3.4, high=1.8))], walk=dict(traveler=[(0, -2.2, 0)]), aim=dict(traveler=[(0, [0, .5, 0])]), wear=dict(traveler=dict(mainhand='minecraft:skeleton_skull')),
       does=[(-.9, 'traveler', 'crouch', dict(on=True)), (.6, 'traveler', 'give', 'crab')], title='Knucklebone', text='Give it a Skeleton Skull: it moves in and leaves its hoard.')
