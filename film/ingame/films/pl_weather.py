"""The End's weather: the storm sea, a Dragon Storm, Ember Fall, a Mote Swarm, the schools that cross the sky, and Starfall (seed 20261214)."""
from studio import Film
CRAG, SHOAL = [3660, 411, 3562], [270, 340, -30]
EYRIE, FAR, GROVE, WASTES = [3954, 58, 3626], [-2995, 63, 290], [3358, 62, 2022], [-5892, 58, -1036]
F = Film('pl_weather', at=CRAG, music='sky_loose_stars', light='low', gametime=40000, wait=25)
F.player('traveler', light=7)
F.glider('flyer', light=8)
F.actors['dragon'] = dict(type='endoverhaul:cluster_dragon')
END = 'execute in minecraft:the_end run '
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
AWAY = dict(traveler=[(0, 0, -60, 0)])


NORMAL = {'weather.fadeTicks': 10, 'stormStrikeMinTicks': 40, 'stormStrikeMaxTicks': 50, 'stormGroundShare': 0, 'weather.blockRange': 32}


RAYS = F.school('ray', 'endoverhaul:skyray', 14, [-40, 20, 20], [40, 20, 20], SHOAL)


def weather(kind, early=1.1, night=False, **settings):
    """That weather over the spawn dragon's domain, whole when the picture begins."""
    s = dict(NORMAL, **{k.replace('__', '.'): v for k, v in settings.items()})
    begin = f'endoverhaul weather 0 0 {kind} 60'
    return [(-early - .4, 'endoverhaul domain set 0 0 active'), (-early - .3, 'endoverhaul starfall stop'), (-early - .3, f'time set {18000 if night else 6000}'), *[(-early - .3, dict(do='setting', name=k, value=v)) for k, v in s.items()], (-early, begin), (-1.05, begin)]


def star(at, lands, way=(.35, -1, .2)):
    """A real star that comes down at {at} (world) at second {lands}."""
    n = sum(v * v for v in way) ** .5; d = [v / n for v in way]; far = 32 * (lands + .9)
    return dict(do='summon', tag='star', type='endoverhaul:falling_star', at=[a - o - v * far for a, o, v in zip(at, CRAG, d)]  # counted from the film's own place
               , yaw=0, air=1, nbt='Motion:[%.4fd,%.4fd,%.4fd]' % tuple(v * 1.6 for v in d))


CALM = [(-1.2, 'endoverhaul starfall stop')]


def unburn(at, r=14):
    """The ground as it was before the last take's lightning or star."""
    return [(-1.3, END + f'fill {at[0] - r} {at[1] - 6} {at[2] - r} {at[0] + r} {at[1] + 6} {at[2] + r} end_stone replace endoverhaul:scorched_end_stone')]


def bed(at, blocks):
    return [(-1, END + f'setblock {at[0] + x} {at[1] + y} {at[2] + z} {b}') for x, y, z, b in blocks]


F.room('bank', 4, at=SHOAL, eye=[(0, 62, 31, 62), (4.5, 52, 27, 54)], look=[0, 4, 0], fov=62, does=CALM, title="The End's weather", text='Storm clouds drift among the sky islands. They harm nobody.')
F.room('wall', 3.5, at=FAR, eye=[(0, -7, 3, -.6), (4.5, -6.2, 2.8, -.4)], look=[8, 5, 4.6], fov=66, does=weather('dragon_storm', 4), preroll=5, walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, [20, 5, 10])]), light=dict(fill=.55), wear=SW, title='Dragon Storm', text='Now and then a storm gathers over a living dragon.')
ROUND = [(-1.5, 38, 13, -6), (0, 30, 14, 3), (1.7, 21, 15.5, 12), (3.4, 10, 17, 19), (5, -3, 18.5, 24), (6.5, -15, 19.5, 27)]
F.room('storm', 4.2, at=EYRIE, eye=[(0, -9, 3.2, -10), (5, -8, 3, -9)], look=[14, 11, 13], fov=66, preroll=5, walk=dict(traveler=[(0, -4, -3), (5, -2, -1)], dragon=ROUND), aim=dict(traveler=[(0, [30, 14, 3]), (1.7, [21, 15, 12]), (3.4, [10, 17, 19]), (5, [-3, 18, 24])], dragon=[(0, [200, 0, -110])]), wear=SW,
       does=weather('dragon_storm', 4) + [(t, END + 'tp @e[type=endoverhaul:cluster_dragon] 4000 90 4000') for t in (-3, -1, 0)], text='It wakes the dragon, which circles over its Eyrie.')
F.room('near', 3.6, at=[3922, 57, 3590], eye=[(0, -5, 5.2, 15), (3.6, -4.4, 5, 14.2)], look=[0, 2, -2], fov=56, preroll=5, walk=dict(traveler=[(0, 0, -1), (1.4, 0, -1), (2.6, 0, 1.4)]), aim=dict(traveler=[(0, [-8, 1, 0]), (1.4, [-8, 1, 0]), (1.9, [-4, 1.4, 9]), (2.8, [8, 1, 4])]), wear=SW,
       does=unburn([3922, 57, 3590]) + weather('dragon_storm', 4, stormGroundShare=1, stormGroundMinDistance=7, stormGroundMaxDistance=9), text='Violet sparks show where lightning will strike. It hurts nobody.')
BLOOMS = [(x, 0, z, 'endoverhaul:breathbloom[open=false,spent=true]') for x, z in ((0, 0), (-2, 1), (2, 1), (1, -1), (0, 2))]
CLEAR = [(-1.4, END + f'fill {GROVE[0] - 6} {GROVE[1]} {GROVE[2] - 6} {GROVE[0] + 6} {GROVE[1] + 7} {GROVE[2] + 6} air'), (-1.35, END + f'fill {GROVE[0] - 6} {GROVE[1] - 1} {GROVE[2] - 6} {GROVE[0] + 6} {GROVE[1] - 1} {GROVE[2] + 6} end_stone')]
MOSS = [(x, -1, z, 'endoverhaul:breath_moss') for x in range(-3, 4) for z in range(-2, 4) if abs(x) + abs(z - .5) < 4]
F.room('bloom', 3.2, at=GROVE, eye=[(0, -3, 2.2, 6), (4.5, -2.6, 2, 5.4)], look=[.4, .8, 0], fov=55, walk=dict(traveler=[(0, 3.4, .5)]), aim=dict(traveler=[(0, [0, .5, 0])]), preroll=5,
       does=CLEAR + bed(GROVE, MOSS + BLOOMS) + weather('dragon_storm', 4) + [(.4, dict(do='setting', name='weather.blockRange', value=5))], text='The storm opens every Breathbloom, even a spent one.')
PLANTS = [b for x, z in ((-3, -1), (0, -2), (-1, 2), (4, 0), (3, -4), (-4, 3)) for b in ((x, 0, z, 'chorus_plant[down=true,up=true]'), (x, 1, z, 'chorus_flower'))]
F.room('ember', 3.8, at=GROVE, eye=[(0, -5, 1.8, 9), (5, -4.4, 1.8, 8.2)], look=[0, 3.6, 0], fov=66, light=dict(exposure=.85), walk=dict(traveler=[(0, 1.6, 2)]), aim=dict(traveler=[(0, [0, 1.5, -2]), (2.5, [0, 3, -2])]), preroll=6,
       does=CLEAR + bed(GROVE, PLANTS) + weather('ember_fall', 5) + [(.4, dict(do='setting', name='weather.blockRange', value=6))], title='Ember Fall', text='Warm motes sink from the clouds, and what grows here grows faster.')
F.room('swarm', 3.6, at=GROVE, eye=[(0, -5, 2.6, 11), (5, -4, 2.6, 10)], look=[-1, 3.4, 0], fov=60, light=dict(exposure=.8), walk=dict(traveler=[(0, 2, 5), (5, -3, -3)]), preroll=8, does=CLEAR + weather('mote_swarm', 7, night=True, swarmMotesPerPlayer=0), title='Mote Swarm', text='On some nights rivers of motes wind through the trees.')
F.shot('rays', 3.6, ['ray0'], 'full', at=SHOAL, start=22, up=-4, preroll=5, push=.1, walk=AWAY,
       cast=[(*RAYS[0], dict(high=3.5, wide=7)), *RAYS[1:]], does=CALM, beside=dict(flyer='ray0'), fly=dict(flyer=[(-1, -6, 3, 3), (0, -3, 3.1, 3), (3.6, 9, 4, 3), (5, 13.5, 4.4, 3)]),
       title='Schools', text='Skyrays cross the sky in packs. Fly with them and they push you on.')
FALL = [(-1.3, dict(do='setting', name='starfall.fadeTicks', value=5)), (-1.2, 'endoverhaul starfall start 60')]
F.room('sky', 3.2, at=WASTES, eye=[(0, 6, 1.6, -5), (5, 5.6, 1.5, -4.6)], look=[-4, 9.5, 12], fov=78, light=dict(key=[-65, 36], fill=.6), preroll=5, walk=dict(traveler=[(0, 1, 1)]), aim=dict(traveler=[(0, [-10, 14, 20])]), wear=SW, does=[(t - 3, c) for t, c in FALL], title='Starfall', text='Once in a long while, stars fall over the whole End.')
F.room('star', 4.6, at=WASTES, eye=[(0, 7, 2.4, -5.6), (1.6, 6.4, 2.3, -5), (4.6, 2.6, 2, -1.6)], look=[(0, -3, 5, 4), (1.5, -3, 4, 4), (3.2, -3, 1, 3)], fov=66, light=dict(key=[-65, 36], fill=.6), walk=dict(traveler=[(0, 3, 0), (1.5, 3, 0), (3.6, -2.9, 3.3)]), aim=dict(traveler=[(0, [-10, 14, 12]), (1.4, [-4, 0, 4])]), wear=SW,
       does=[*unburn(WASTES), *FALL, (-.9, star([WASTES[0] - 4, WASTES[1], WASTES[2] + 4], 1.3, (-.35, -1, .2)))], text='One lands near you. Touch it before it burns out to take what it holds.')
