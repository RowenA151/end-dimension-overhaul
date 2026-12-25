"""What the trailer (trailer.py) shows and no other film has: the egg, three of the First who talk, and a true fight with the Eyrie Sovereign.
The dragon fights by its own rules; a shot only tells it which of its attacks comes first (do='assault'). The shot death kills it for good (see trailer.py)."""
from studio import Film, LOOKS
import pl_eyrie as E, pl_weather as S, pl_well as W
X, Y, Z = E.X, E.Y, E.Z
F = Film('trailer_own', at=[X, Y, Z], light='low')
F.player('traveler', light=7)
F.lifted('leaper', light=7)
SW = dict(traveler=E.SW)
GROUND = [-2, -62]                     # the level sand before the portal
D = lambda at, yaw=0, more='': ('dragon', 'endoverhaul:cluster_dragon', at, yaw, f'Perch:[I;{X},74,3672],DragonPhase:0{more}')
P = lambda x, y, z: (GROUND[0] + x, 4 + y, GROUND[1] + z)
AWAY = [(-1 + i * .2, 'execute as @e[type=endoverhaul:void_mote] run tp @s ~ ~150 ~') for i in range(52)]  # Void Motes drift past the lens, and one that is killed there bursts in it
CLEAN = (-1.1, f'execute in minecraft:the_end run fill {X - 6} 61 {Z - 66} {X + 6} 68 {Z - 56} air replace minecraft:dragon_egg')


def fight(at, what, when, yaw=0, more=()):
    """The dragon at {at}, roused, and that attack begun {when} seconds from the picture's start."""
    return dict(cast=[*E.CRYSTALS, D(at, yaw)], does=[*S.weather('dragon_storm', 2.2), CLEAN, (when - .2, dict(do='call', tag='dragon', what='provoke')), (when, dict(do='assault', tag='dragon', what=what, **{'with': 'traveler'})), *more])


def stands(*who):
    """One of the First who stays where they stand, to be heard and not to walk past the lens."""
    c = W.first(*who); return (*c[:4], c[4] + ',attributes:[{id:"minecraft:generic.movement_speed",base:0.0d}]')


def walk(*keys): return dict(traveler=[(t, GROUND[0] + x, 5, GROUND[1] + z) for t, x, z in keys])


GROVE = [3343, 62, 2015]
SOFT = dict(key=[60, 30], fill=.5, exposure=1.1)
F.glider('flyer', light=7)
F.room('grove', 4, at=GROVE, eye=[(0, -7, 5, 25), (4, -10, 15, 17)], look=[(0, 6, 6, -30), (4, 6, 5, -30)], fov=62, light=SOFT)
F.room('crowns', 4, at=GROVE, eye=[(0, 3.2, 1.3, 4.4), (4, 3, 1.4, 2.6)], look=[0, .1, 0], eyeOf='flyer', atOf='flyer', fov=66, light=SOFT, fly=dict(flyer=[(-1, -44, 30, 40), (0, -40, 26, 31), (1.5, -33, 20, 16), (3, -26, 17, 0), (4, -21, 17, -11), (5, -16, 18, -23)]))
F.room('egg', 4, eye=[(0, *P(2.2, .9, -3.6)), (4, *P(1.9, .8, -2.9))], look=[(0, *P(.2, 1.1, 1)), (4, *P(.2, 1.1, 1))], fov=52, light=E.OPEN, cast=E.CRYSTALS, builds=1, at=[X, Y, Z], walk=walk((0, -1.4, 6), (2.6, -.5, 1.6)), aim=dict(traveler=[(0, P(.5, .8, .5))]),
       does=[*E.LIVES, CLEAN, (-.8, f'execute in minecraft:the_end positioned {X + GROUND[0]} 60 {Z + GROUND[1]} positioned over motion_blocking run setblock ~ ~ ~ minecraft:dragon_egg')])
K = lambda *keys: [(t, *P(x, y, z)) for t, x, y, z in keys]
F.room('dive', 6.5, carried=dict(traveler=[(2, 4)]), eye=K((0, 9, 1.4, -10), (3, 8.4, 1.2, -9.4), (6.5, 8, 1.6, -9)), look=K((0, 0, 7, 4), (2.2, 0, 7, 3), (3.4, 0, 3, 0), (6.5, 0, 2.6, 0)), fov=72, light=E.OPEN, preroll=2.5,
       walk=walk((0, 0, 0), (2.3, 0, 0), (3.2, 4.6, -4.2), (4.6, 5, -4.6), (5.2, 3.4, -3)), aim=dict(traveler=[(0, [GROUND[0], 26, GROUND[1] + 6]), (2.6, [GROUND[0], 20, GROUND[1] + 4]), (3.6, [GROUND[0], 6, GROUND[1]])]), wear=SW,
       **fight([10, 30, -30], 'STARFALL_DIVE', 0, more=[(5.3, 'traveler', 'attack', 'dragon', 'down'), (6, 'traveler', 'attack', 'dragon', 'right')]))
F.room('sweep', 6, eye=K((0, 12, 1.6, -9), (6, 13, 2, -7)), look=K((0, -2, 6, 3), (6, -3, 5, 3)), fov=70, light=E.OPEN, preroll=2.5, walk=walk((0, 0, 0), (1.6, 0, 0), (3.6, -8, -4), (6, -12, -2)), aim=dict(traveler=[(0, 'dragon')]), wear=SW, **fight([4, 24, -34], 'BREATH_SWEEP', -1.5))
F.room('rake', 5, eye=K((0, 4.6, 1, -12), (5, 4.2, 1.1, -12.5)), look=K((0, 0, 5, 8), (5, 0, 5, 8)), fov=76, light=E.OPEN, preroll=2.5, walk=walk((0, 0, 0), (2.4, 0, 0), (3.2, -4, .5), (5, -4.4, .6)), aim=dict(traveler=[(0, 'dragon')]), wear=SW, **fight([2, 24, -24], 'TALON_RAKE', -1.5))
F.room('death', 8, eye=K((0, 15, 1.2, -15), (8, 13, 1.6, -15)), look=K((0, 0, 18, 2), (3, 0, 25, 2), (8, 0, 33, 2)), fov=58, light=E.OPEN, preroll=8, walk=walk((0, 5, -8), (9, 5, -8)), aim=dict(traveler=[(0, [GROUND[0], 18, GROUND[1] + 6])]), wear=SW,
       **fight([4, 24, -34], 'BREATH_SWEEP', -7, more=[(-3, 'execute in minecraft:the_end run data merge entity @e[tag=dragon,limit=1] {Health:0f}')]))  # it takes ten seconds to die
F.room('talk', 9, at=W.WELL, eye=[(0, -1.8, 3.3, 8.4), (9, -1, 3.2, 7)], look=[0, 3, -2], fov=46, light=W.NEAR, preroll=2,
       cast=[stands(1, 'wellkeeper', [2.6, -2.4], 60), stands(2, 'mourner', [-1, -4.2], 330), stands(3, 'gatherer', [-3.4, -1.4], 270)], walk=dict(traveler=[(0, 1.4, -17), (9, .9, -6.6)]), aim=dict(traveler=[(0, [0, 1.6, 0])]),
       does=[W.day(-1.95, W.WORK), W.ours(-1.8), *W.SWEPT, *AWAY])
F.room('still', 6.4, at=W.WELL, eye=[(0, -2.4, 2.9, 4.6), (6.4, -2.1, 2.9, 4)], look=[1, 2.4, -2.6], fov=54, light=W.NEAR, preroll=2,
       cast=[stands(1, 'wellkeeper', [2.6, -2.4], 45), stands(3, 'gatherer', [-3.4, -1.4], 270)], walk=dict(traveler=[(0, .2, -4.6), (1.4, .1, -3.6)]), aim=dict(traveler=[(0, [0, .4, 0]), (2.4, [0, .4, 0]), (3, 'wellkeeper')]),
       does=[W.day(-1.95, W.WORK), W.ours(-1.8), *W.SWEPT, *AWAY])
