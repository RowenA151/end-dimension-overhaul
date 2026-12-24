"""Riding: the four creatures that carry a player, how each is won and what each does (seed 20261214). Facts: the guide book's Riding chapter, docs/12.
Whoever rides here is F.mount's: the ways below go at the game's own speeds, tick by tick, as its config has them."""
import math
from studio import Film, LOOKS
SEA, ROCK, GROVE, HOLE, SKY, LANE = [4055, -56, -1390], [4026, -54, -1266], [3352, 62, 2026], [3343, 62, 2015], [75, 417, 38], [-4826, 83, -7]
F = Film('ho_riding', at=SEA, music='wastes_far_shore', light='low', gametime=40000)
F.player('traveler', light=7)
E = 'endoverhaul:'
F.mount('drifter', E + 'void_drifter', 'Large:1b', rider='rider')
F.mount('vaulter', E + 'vaulter', 'Age:0', rider='vaulting')
F.mount('wyrm', E + 'elder_wyrm', '', rider='feeder', wear=dict(mainhand=E + 'coral_dust'))
F.mount('tamed', E + 'elder_wyrm', '', rider='flier')
F.mount('lith', E + 'lith', '', rider='ferried')
FLOAT = -.46  # a large Drifter on the tears, from the sea's -56
PALE = dict(key=[40, 34], fill=.25, exposure=.84)  # white bodies: a Wyrm, a Lith
DAY, DEEP = dict(key=[60, 34], fill=.45, exposure=1.15), dict(LOOKS['deep'], key=[60, 40], fill=.6, exposure=1.35)


def way(at, yaw, steps, begin=-1.5):
    """Where it is every tick from {begin} on. {steps}: (ticks, a function of the tick in that part, giving blocks a tick forward and up, and degrees turned)."""
    x, y, z = at; t = begin; out = [(round(t, 3), x, y, z)]
    for n, f in steps:
        for i in range(n):
            ahead, up, turn = f(i); yaw += turn; a = math.radians(yaw)
            x, y, z, t = x - math.sin(a) * ahead, y + up, z + math.cos(a) * ahead, t + .05
            out.append((round(t, 3), round(x, 3), round(y, 3), round(z, 3)))
    return out


def on(ahead, up=0., turn=0.): return lambda i: (ahead, up, turn)
def ease(a, b, n): return lambda i: a + (b - a) * (lambda u: u * u * (3 - 2 * u))(min(1, (i + 1) / n))


def leap(carry, height=125, push=1.25, g=.04):
    """entity/DrifterLeap: a full charge."""
    up = g / 2 + math.sqrt(g * g / 4 + 2 * g * height)
    return lambda i: (carry + push * .98 ** (i + 1), up - g * (i + 1), -.12)


def spring(up=.98, ahead=.5, glide=.16):
    """entity/VaulterLeap: a full charge, about five jumps high, then a glide."""
    out, y = [], 0
    while y >= 0 and len(out) < 80:
        out.append((ahead, up)); y += up; ahead *= .98; up = max((up - .08) * .98, -glide)
    return out


def heard(base, when, sound, x, y, z, loud=1, pitch=1):
    return (when, f'execute in minecraft:the_end run playsound {E}entity.{sound} neutral @a {base[0] + x:.1f} {base[1] + y:.1f} {base[2] + z:.1f} {loud} {pitch}')


def burst(base, when, kind, x, y, z, spread, speed, n):
    return (when, f'execute in minecraft:the_end run particle {kind} {base[0] + x:.1f} {base[1] + y:.1f} {base[2] + z:.1f} {spread} {speed} {n} force')


def there(keys, t): return min(keys, key=lambda k: abs(k[0] - t))[1:]


# ---- the Void Drifter
SKIM = way((0, FLOAT, -40), 0, [(110, lambda i: (.68, 0, 1.1 * math.sin(i / 16)))])
F.room('skim', 4, at=SEA, eye=[(0, 5.5, 2.4, 8), (4, 6.5, 1.8, 4)], look=[0, .6, 0], eyeOf='drifter', atOf='drifter', eyeLocal=1, eyeLag=.25, fov=58, light=DEEP, fly=dict(drifter=SKIM), heads=dict(rider=[(0, 0, 4), (2, 20, 0), (4, -10, 4)]),
       title='Riding', text='Four creatures of the End will carry you.')
OFF = way((-.6, -2.46, 2.9), 270, [(80, on(.002)), (14, lambda i: (ease(0, .43, 14)(i), 0, 0)), (40, on(.43, 0, 1.2))])
F.room('board', 5, at=ROCK, eye=[(0, 5.5, 1.6, 7), (2.6, 5.4, 1.5, 7.2), (5, 6.5, 1.3, 6.6)], look=[(0, 0, 1, -1), (2.4, 0, .8, 0), (5, 0, .6, 0)], atOf='drifter', fov=62, light=DEEP,
       fly=dict(drifter=OFF, rider=[(-1.5, -.7, 0, -.3), (.2, -.7, 0, -.3), (.9, -.5, 0, .2), (1.1, -.5, .4, .8), (1.3, -.5, .4, 1.6), (1.45, -.5, -.3, 2.3)]), off=dict(rider=[(-6, 1.4)]), heads=dict(rider=[(0, 0, 25), (1.4, 0, 20), (2.4, 0, 0), (5, 0, 0)]),
       title='Void Drifter', text='Climb on a large one. It needs no taming.')
RISE = way((3, FLOAT, -22), 6, [(36, on(.43)), (84, leap(.43))])
F.room('leap', 4.6, at=SEA, eye=[(0, 8, 1.2, 3), (1, 9, -1.5, -1), (4.6, 8, 3.2, -7)], look=[0, .5, 0], eyeOf='drifter', atOf='drifter', eyeLocal=1, eyeLag=.12, fov=66, light=dict(DEEP, fill=.5), fly=dict(drifter=RISE), heads=dict(rider=[(0, 0, 5), (.4, 0, -25), (3, 0, -15), (4.6, 0, 15)]),
       does=[heard(SEA, .3, 'void_drifter.leap', *there(RISE, .3), 1.6, .8), burst(SEA, .3, E + 'void_spark', *there(RISE, .3), '1.6 0.2 1.6', .25, 60), burst(SEA, .3, 'minecraft:dragon_breath', *there(RISE, .3), '1.2 0.1 1.2', .08, 30)],
       title='The leap', text='Hold jump, let go, and it leaps from the sea to the islands.')
DIVE = way((-2, 178, -44), 0, [(40, on(.5, -.25)), (12, lambda i: (.5 + .06 * i, -.25 - .07 * i, 0)), (18, on(1.25, -1.1)), (20, lambda i: (1.3 - .01 * i, ease(-1.1, .55, 20)(i), 0)), (40, lambda i: (max(.5, 1.1 - .02 * i), max(-.25, .55 - .035 * i), .5))])
F.room('dive', 5, at=SEA, eye=[(0, 6, 2.5, 5), (5, 6.5, 2, 3)], look=[0, .4, 0], eyeOf='drifter', atOf='drifter', eyeLocal=1, eyeLag=.15, fov=64, light=DAY, fly=dict(drifter=DIVE), heads=dict(rider=[(0, 0, 10), (.6, 0, 50), (2, 0, 45), (2.6, 0, -40), (4, 0, -10)]),
       text='It glides down. Look down to dive, up to swoop.')
F.room('saddle', 4, at=ROCK, eye=[(0, -6.6, 2.4, 7.4), (4, -6, 2.1, 6.9)], look=[-.9, -.9, 1.6], fov=60, light=DEEP, walk=dict(traveler=[(0, -.6, -.3), (.9, -.4, .1)]), aim=dict(traveler=[(0, [-.6, -1.2, 3])]), wear=dict(traveler=dict(mainhand=E + 'chorus_saddle')),
       does=[(-1, dict(do='summon', tag='calm', type=E + 'void_drifter', at=[ROCK[0] - SEA[0] - .6, ROCK[1] - SEA[1] - 2.46, ROCK[2] - SEA[2] + 2.9], yaw=90, air=1, nbt='Large:1b,NoAI:1b')), (1.6, 'traveler', 'swing'), (1.6, 'traveler', 'give', 'calm')],
       title='Chorus Saddle', text='Optional. It makes a Drifter or a Vaulter faster and quicker to turn.')

# ---- the Vaulter
F.shot('berries', 4.5, ['traveler', 'shy'], 'full', at=GROVE, start=60, up=16, facing=0, light=DAY, walk=dict(traveler=[(0, 0, -4.4), (1.6, 0, -2.7)]), aim=dict(traveler=[(0, [0, .4, 1])]), wear=dict(traveler=dict(mainhand=E + 'driftberries')),
       cast=[('shy', E + 'vaulter', [0, 0], 0, 'NoAI:1b', dict(high=1.4, wide=2.6))],
       does=[(-1, dict(do='setting', name='vaulter.tameChance', value=1)), (-1.05, 'traveler', 'crouch', dict(on=True)), (2.1, 'traveler', 'swing'), (2.1, 'traveler', 'give', 'shy'), (4.6, 'traveler', 'crouch', dict(on=False))],
       title='Vaulter', text='Feed it Driftberries from behind. It must not see you looking.')
STAND = way((0, 0, 0), 0, [(110, on(.0008))])
F.room('charge', 3, at=GROVE, eye=[(0, 3.6, 1.6, 3.6), (3, 3.3, 1.7, 3.2)], look=[(0, 0, 1, 0), (3, 0, 1.4, 0)], fov=60, light=DAY, fly=dict(vaulter=STAND), facts=dict(vaulter=[(.5 + i * .05, 'DATA_CHARGE', i + 1) for i in range(30)]),
       does=[heard(GROVE, .5 + 30 / 7 * (k + 1) * .05, 'vaulter.charge', 0, 1, 0, .6, round(.7 + .12 * (k + 1), 2)) for k in range(7)], text='Hold jump: its spine lights up from tail to head.')
UP = spring()
HOP = way((0, 0, 0), 0, [(39, on(.0008)), (len(UP), lambda i: (*UP[i], 0)), (40, lambda i: (max(.02, .2 - .02 * i), 0, 0))])
LEFT = -1.5 + 39 * .05; DOWN = LEFT + len(UP) * .05; TOP = LEFT + .05 * next(i for i, u in enumerate(UP) if u[1] < 0)
F.room('vault', 4.5, at=HOLE, eye=[(0, 2, 2.2, 20), (4.5, 3.4, 2, 21.5)], look=[0, .9, 0], atOf='vaulter', fov=52, light=DAY, fly=dict(vaulter=HOP),
       facts=dict(vaulter=[(-1, 'DATA_CHARGE', 30), (LEFT, 'DATA_CHARGE', 0), (LEFT, 'DATA_PHASE', 1), (TOP, 'DATA_PHASE', 2), (DOWN, 'DATA_PHASE', 0), (DOWN, 'anim', 'land')]),
       does=[heard(HOLE, LEFT, 'vaulter.leap', 0, 1, 0, 1.2, .8), burst(HOLE, LEFT, 'minecraft:end_rod', 0, 1, 0, '.7 .3 .7', .05, 20), burst(HOLE, LEFT, E + 'void_spark', 0, .1, 0, '.9 .1 .9', .1, 40), heard(HOLE, DOWN, 'vaulter.land', *there(HOP, DOWN))],
       text='Let go and it springs five jumps high, then glides down.')

# ---- the Elder Wyrm
SLOW = way((-12, 24, -14), -40, [(130, lambda i: (.12, .02, .25))])
F.room('dust', 4.5, at=SKY, eye=[(0, 4.4, 2, 3.6), (4.5, 3.8, 1.7, 3)], look=[0, .6, .9], eyeOf='wyrm', atOf='wyrm', eyeLocal=1, fov=56, light=PALE, fly=dict(wyrm=SLOW), heads=dict(feeder=[(0, 0, 20), (4.5, 0, 25)]),
       facts=dict(wyrm=[(-1.1, 'DATA_AIRWORTHY', 1), (.8, 'anim', 'eat'), (2.2, 'anim', 'eat'), (3.3, 'anim', 'tame')], feeder=[(.6, 'swing'), (2, 'swing'), (3.1, 'swing')]),
       does=[heard(SKY, .8, 'elder_wyrm.eat', *there(SLOW, .8)), heard(SKY, 2.2, 'elder_wyrm.eat', *there(SLOW, 2.2), 1, .95), heard(SKY, 3.3, 'elder_wyrm.tame', *there(SLOW, 3.3), 1.2), *[burst(SKY, 3.35 + i * .1, 'minecraft:heart', *[a + b for a, b in zip(there(SLOW, 3.35), (0, 1.6, .6))], '1 .5 1', .02, 3) for i in range(3)]],
       title='Elder Wyrm', text='Ride a wild one into the breath and feed it Coral Dust.')
SOAR = way((-26, 20, -22), -50, [(30, on(.2)), (110, lambda i: (.19, .09 * math.sin(i / 18), -.5 + i * .012))])
F.room('soar', 5.5, at=SKY, eye=[(0, 6.5, 2.2, 6), (5.5, 8, 2.8, 0)], look=[0, .4, 0], eyeOf='tamed', atOf='tamed', eyeLocal=1, eyeLag=.3, fov=60, light=PALE, fly=dict(tamed=SOAR), facts=dict(tamed=[(-1.1, 'DATA_AIRWORTHY', 1)]), heads=dict(flier=[(0, 0, -5), (2, 25, 0), (4, -15, 8)]),
       text='Tamed, it flies where you look, and hovers when you let go.')

# ---- the Lith
RAIL = way((0, 0, 0), 62, [(24, on(.004)), (130, lambda i: (ease(0, .1, 30)(i), .018 * min(1, i / 30), 0))])
F.room('lith', 5.5, at=LANE, eye=[(0, -13, 5, 2), (5.5, -14, 6, 3)], look=[(0, -1, 1.6, 0), (5.5, -5, 2.6, 3)], fov=60, light=PALE, fly=dict(lith=RAIL), facts=dict(lith=[(-1.1, 'DATA_VARIANT', 5), (-1.1, 'DATA_YAW', 62)]), heads=dict(ferried=[(0, 0, 5), (2, 30, 5), (4, -20, 8)]),
       does=[heard(LANE, .1, 'lith.undock', 0, 1, 0), heard(LANE, 1.5, 'lith.drift', -1, 1, 0, .6)],
       title='Lith', text='Sit on it and it takes you to the far shore by itself.')

# ---- off again
GLIDE = way((-2, 160, -30), 0, [(150, on(.5, -.25))])
def fall():
    """Off its back with Slow Falling: the game's own fall, every tick."""
    x, y, z = there(GLIDE, 1); y += 1.2; vy, v = .3, .45; out = [(-1.5, x, y, z), (.99, x, y, z)]
    for i in range(90):
        x += .035; y += vy; z += v; vy = (vy - (.01 if vy < 0 else .08)) * .98; v *= .97; out.append((round(1 + i * .05, 3), round(x, 3), round(y, 3), round(z, 3)))
    return out
F.room('drift', 4.5, at=SEA, eye=[(0, 7, 1.5, 5), (1, 6, 1.2, 5), (2.2, 3.6, .6, 4), (4.5, 3, .3, 3.6)], look=[0, .4, 0], eyeOf='rider', atOf='rider', eyeLag=.1, fov=60, light=DAY, fly=dict(drifter=GLIDE, rider=fall()), off=dict(rider=[(1, 90)]),
       title='Getting off', text='Jump off in the air and you drift down softly.')
