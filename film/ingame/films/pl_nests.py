"""A Ragwing's nest on its own island: the nest, its dragon, what it stole, and the Brood Heart that brings the next one (seed 20261214;
stage.py ask "ragnests 5" lists the nests). Facts: docs/04, docs/05 ("Where they come from: the Brood Heart")."""
from studio import Film
N = [-12312, 61, 21200]
HEART, HOARD = (-12310, 61, 21196), (-12313, 62, 21195)
C, S = -.48, .88  # toward the low side, where it comes and goes
F = Film('pl_nests', at=N, music='domain_wingbeat', light='low', gametime=40000)
F.player('traveler', light=8)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
PICK = dict(traveler=dict(mainhand='minecraft:iron_pickaxe'))


def P(out, h, side):
    """{out} blocks from the nest's middle toward its low side, {side} to the right of that."""
    return [round(C * out - S * side, 2), h, round(S * out + C * side, 2)]


def G(out, side): p = P(out, 0, side); return [p[0], p[2]]
def way(*keys): return dict(traveler=[(t, *G(o, s)) for t, o, s in keys])


def rag(at=(0, 0), yaw=-151, nbt='DragonPhase:6,Resting:1b', **box):
    """The nest's own Ragwing, asleep in it if nothing else is said."""
    return ('rag', 'endoverhaul:cluster_dragon', list(at), yaw, f'Cell:-4294967296L,Wild:1,AgeStep:1,Perch:[I;{N[0]},{N[1]},{N[2]}],{nbt}', dict(dict(wide=9, high=6), **box))


def home(state='living', t=-1.15): return [(t, dict(do='home', pos=N, state=state))]
def setting(t, name, value): return (t, dict(do='setting', name=name, value=value))


OPEN = dict(key=[62, 30], fill=.42, exposure=1.02)
SOFT = dict(glow=.42, lamp=[.8, .6, .45], fill=.5, exposure=1.15)  # by the heart, whose light would wash out its shell

F.room('far', 4, eye=[(0, *P(25, 12, 12)), (5, *P(20, 10, 9.5))], look=P(2, 0, 0), fov=52, light=OPEN, cast=[rag()], does=home() + [setting(-1, 'dragonMood.watchRadius', 0)],
       title="A Ragwing's nest", text='A ring of chorus wood and bone, on an island of its own.')
F.room('land', 5, eye=[(0, *P(9.8, 2.7, -3.4)), (5, *P(9, 2.9, -3))], look=[(0, *P(3, 8.5, 0)), (.8, *P(2, 6, 0)), (2.2, *P(.6, 2.6, 0))], fov=66, light=OPEN, preroll=3.4, cast=[rag(at=(P(50, 34, 0)), yaw=29, nbt='DragonPhase:3')], does=home(t=-3.3),
       title='Coming home', text='It dives down out of the storm into its nest.')
F.room('watch', 5, eye=[(0, *P(15, 3, .6)), (6, *P(14.2, 2.9, .4))], look=P(2, 2.1, -.8), fov=50, light=OPEN, cast=[rag()], walk=way((0, 10.6, -2.5), (1.2, 8.8, -2.2), (3.2, 8.8, -2.2), (4.6, 10.3, -2.4)), aim=dict(traveler=[(0, 'rag')]), wear=SW,
       does=home() + [setting(-1, 'dragonMood.watchRadius', 0), setting(.6, 'dragonMood.watchRadius', 48)], title='Too close', text='It spreads its wings and growls. Back off and it lets you be.')
F.room('fight', 4.5, eye=[(0, *P(-5.8, 3.6, -3)), (5, *P(-5.3, 3.3, -2.8))], look=P(3, 1.5, -.6), fov=66, light=OPEN, cast=[rag(nbt='DragonPhase:6')], walk=way((0, 3.4, -5), (.8, 1.4, -3.6), (2.4, 1.4, -3.6), (3.6, 2.4, -4.4)), aim=dict(traveler=[(0, [0, 2, 0])]), wear=SW,
       does=home() + [(1.2, 'traveler', 'attack', 'rag', 'slam'), (2.3, 'traveler', 'attack', 'rag', 'uppercut'), (3.3, 'traveler', 'use', dict(off=1))], title='In the nest', text='Step inside and it fights you.')
F.room('spoils', 4, eye=[(0, *P(.4, 2.6, -1.2)), (4, *P(-.2, 2.3, -.4))], look=P(-4.6, .9, 1.6), fov=62, light=SOFT, walk=way((0, -1, 4.4), (1.2, -2, 3.6)), aim=dict(traveler=[(0, [-1, 1.4, -5])]), wear=PICK,
       does=home() + [(2, 'traveler', 'mine', HOARD)], title='What it stole', text='Hoard Crystal, pillars from the cities and an urn.')
F.room('heart', 4, eye=[(0, *P(-2.2, 1.5, -1.5)), (4, *P(-2.6, 1.2, -1.1))], look=P(-4.5, .45, .16), fov=48, light=SOFT, does=home(t=-2.6), preroll=2.8, title='The Brood Heart', text='It glows and beats while its Ragwing lives.')
F.room('dim', 4, eye=[(0, *P(-2.2, 1.5, -1.5)), (4, *P(-2.6, 1.2, -1.1))], look=P(-4.5, .45, .16), fov=48, light=SOFT, does=home('soon'), title='When the Ragwing dies', text='The heart goes dim. In about 7 days a new Ragwing comes.')
F.room('break', 4.5, eye=[(0, *P(-1.2, 2.9, 3)), (5, *P(-1.6, 2.6, 2.4))], look=P(-3.6, .8, -.5), fov=62, light=SOFT, walk=way((0, 1, -1.6), (1.2, -2.5, -.8)), aim=dict(traveler=[(0, [2, .5, -4])]), wear=PICK,
       does=home('waiting') + [(2.4, 'traveler', 'mine', HEART)], title='Break the heart', text='No Ragwing ever comes back to this nest.')
