"""A First well: who lives round it, what they do there, and what a player does (an old well, Heart -2408 62 -6808, and one 1,170 blocks off; seed 20261214, stage.py ask "wells X Z R")."""
import math
from studio import Film, LOOKS
WELL, FAR = [-2408, 62, -6808], [-3288, 62, -7576]
KIN = 'endoverhaul:the_first'
OPEN = dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.004)
NEAR = dict(OPEN, key=[28, 20], fill=.6, exposure=1.08)
END = 'execute in minecraft:the_end run '
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))


def first(n, role, at, yaw):
    """One of the First; the same id in every shot, so that their order round the well stays."""
    return (role, KIN, at, yaw, f'Role:"{role}",UUID:[I;{n},7,7,7]')


def ring(slot, r=3.2):  # where FirstDays.VigilGoal has its place, looking in
    a = math.pi * 2 * slot / 5 + .4
    return [round(math.cos(a) * r, 1), round(math.sin(a) * r, 1)], round(math.degrees(a) + 90) % 360


def day(at, ticks, w=WELL):
    """The well's own day (first/FirstDay: work to 6000, vigil to 7200, then stillness) is {ticks} old at {at} seconds."""
    m = 1 << 64
    h = (w[0] * 0x9E3779B97F4A7C15 + w[2] * 0xC2B2AE3D27D4EB4F) % m
    h ^= h >> 31
    h = h - m if h >> 63 else h
    return (at, dict(do='age', ticks=(ticks - h % 9600) % 9600, every=9600))


CLEAR = (-1.1, dict(do='setting', name='cloudRadius', value=32))  # the thin dark cloud over a well is black squares on pale ground: spread it out of the picture


def ours(at, w=WELL):
    """The well is full, and whoever is about it are its own."""
    return (at, 'traveler', 'well', tuple(w))


SWEPT = [(-1.15, END + f'fill {WELL[0] - 9} 61 {WELL[2] - 9} {WELL[0] + 9} 65 {WELL[2] + 9} minecraft:air replace minecraft:sculk_vein'), CLEAR]
ALL = ('wellkeeper', 'elder', 'gatherer', 'mender', 'mourner')
DARK = [(-1 + i * .2, END.replace(' run ', ' as @e[type=endoverhaul:void_mote] run ') + 'tp @s ~ ~150 ~') for i in range(33)]  # Void Motes drift past the lens in the near shots, and one that is killed there bursts in it
WORK = 1000  # an hour with no vigil in it

F = Film('pl_well', at=WELL, music='margin_they_remember', light=OPEN)
F.player('traveler', light=6)
F.room('well', 4.5, eye=[(0, 12, 8.6, 12.5), (5, 9.6, 7.4, 10)], look=[-.6, 1.6, -.6], fov=60, cast=[first(1, 'wellkeeper', [2.9, .6], 90), first(2, 'elder', [-6, 2], 300), first(3, 'gatherer', [2, 5.4], 150), first(4, 'mender', [-2, -5], 20)],
       walk=dict(traveler=[(0, 9.5, 2.5), (5, 6.5, 3.4)]), wear=SW, does=[day(-1.15, WORK), ours(-.95), *SWEPT, (-.5, 'wellkeeper', 'begin', dict(goal='RimGoal'))],
       title='A First well', text='The First live round it, far out from any living dragon.')
F.room('vigil', 5, eye=[(0, 8.6, 6.4, 7.4), (5, 8.4, 5.8, 5.9)], look=[0, 1.3, 0], fov=50, preroll=4, cast=[first(i + 1, r, *ring(i)) for i, r in enumerate(ALL)],
       walk=dict(traveler=[(0, 0, 40)]), does=[day(-3.95, 6200), (-3.95, dict(do='setting', name='vigilRoundTicks', value=200)), ours(-3.7), *SWEPT, *[(-3.5, r, 'begin', dict(goal='VigilGoal')) for r in ALL]],
       title='The vigil', text='They stand round it, and one gesture passes from each to the next.')
F.room('offer', 6, eye=[(0, 4.2, 3.9, 3.4), (6, 3.7, 3.6, 2.9)], look=[-.4, 1.4, -1.7], fov=58, light=NEAR, cast=[first(1, 'wellkeeper', [-3.4, .4], 270), first(2, 'elder', [-2.8, -3.2], 320)],
       walk=dict(traveler=[(0, .5, -3.2)]), aim=dict(traveler=[(0, [.7, 1.1, .8])]), wear=dict(traveler=dict(mainhand='minecraft:nether_star')),
       does=[day(-1.15, WORK), ours(-.9), *SWEPT, *DARK, (-1, dict(do='setting', name='nothingChance', value=0)), (.8, 'traveler', 'throw', dict(item='minecraft:nether_star', to=[WELL[0] + .4, WELL[1] + .6, WELL[2] - .5]))],
       title='Offerings', text='Throw in something precious. Most times the well gives something back.')
F.room('ask', 4.5, eye=[(0, -3.7, 2.5, 7.2), (5, -3.9, 2.3, 6.5)], look=[-4.6, 2.15, .5], fov=56, light=NEAR, cast=[first(1, 'wellkeeper', [-3.4, .3], 90), first(2, 'elder', [1, -3.2], 40)],
       walk=dict(traveler=[(0, -8, .7), (1.3, -5.7, .5)]), aim=dict(traveler=[(0, 'wellkeeper')]),
       does=[day(-1.15, WORK), ours(-.9), *SWEPT, *DARK, (-.6, 'traveler', 'asked', tuple(WELL)), (2, 'traveler', 'answer', tuple(WELL))],
       title='The Wellkeeper', text='It holds what the well wants today. Bring enough and you are paid.')
F.room('bottle', 4, eye=[(0, 3.2, 3.7, 2.4), (5, 2.8, 3.4, 2)], look=[.1, .8, -1.6], fov=54, light=NEAR, cast=[first(1, 'wellkeeper', [-3.4, -.6], 270)],
       walk=dict(traveler=[(0, .6, -3.1)]), aim=dict(traveler=[(0, [.5, .9, .6])]), wear=dict(traveler=dict(mainhand='minecraft:glass_bottle')),
       does=[day(-1.15, WORK), ours(-.9), *SWEPT, *DARK, (1.6, 'traveler', 'touch', (WELL[0], WELL[1], WELL[2] - 1))],
       title='First Liquid', text='One glass bottle empties the well. It takes a day to fill again.')
F.room('sink', 4.5, eye=[(0, -4, 4.8, 4.4), (5, -3.4, 4.3, 3.8)], look=[.2, .8, -.8], fov=52, light=NEAR, cast=[first(1, 'wellkeeper', [3.4, .4], 90), first(2, 'elder', [2.4, -3], 40)],
       walk=dict(traveler=[(0, .6, -4.4), (1.5, -.2, -1), (3.1, -.2, -1), (3.1, 0, 40)]), aim=dict(traveler=[(0, [-6, 1.2, 3])]),
       does=[day(-1.15, WORK), ours(-.9), *SWEPT, *DARK, (1.6, 'traveler', 'sink', dict(ticks=28)), (3.05, 'traveler', 'swallow', tuple(WELL))],
       title='Step in', text='Stand in the liquid and it takes you. Crouch if you want to stay.')
F.room('far', 4.5, at=FAR, eye=[(0, 6.6, 4.6, 8.4), (5, 5.8, 4.2, 7.4)], look=[1.4, 1.3, .8], fov=54, light=NEAR, cast=[first(1, 'wellkeeper', [-3, -1], 270), first(2, 'mender', [-1, -3.6], 330)],
       walk=dict(traveler=[(0, 0, 40), (.8, 0, 40), (.8, 3.9, .5), (2.4, 3.9, .5), (5, 4.6, 4)]), aim=dict(traveler=[(0, [-6, 3, 6]), (2.2, [-2, 2, 9]), (2.8, [5, 1.4, 9])]),
       does=[day(-1.15, WORK, FAR), ours(-.9, FAR), CLEAR, *DARK, (.85, 'traveler', 'surface')],
       title='Another well', text='You come out beside a far one, the way you were facing.')
