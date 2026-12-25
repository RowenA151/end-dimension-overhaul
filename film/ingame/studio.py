"""A film told in shots, for the in-game stage (stage.py runs it, src/director plays it). A film is a Python file in film/ingame/films/:

    from studio import Film
    F = Film('demo', at=[3352, 62, 2028], music='grove_grown_thick')      # a place in the End; y only roughly, feet find the ground
    F.player('traveler', light=7)
    F.shot('meet', 4, see=['traveler', 'crab'], size='full', start=35, side=1, push=.15,
           cast=[('crab', 'endoverhaul:knucklebone', [0, 3], 180)],       # creatures of the server: tag, kind, [x, z], yaw[, nbt]
           walk=dict(traveler=[(0, 0, -3), (2, 0, 0)]),                    # (time, x, z) or (time, x, y, z); on the ground by itself
           aim=dict(traveler=[(0, 'crab')]), wear=dict(traveler=dict(mainhand='minecraft:iron_sword')),
           does=[(1.2, 'traveler', 'attack', 'crab')], title='Name', text='One line')

size: wide, full, medium (from the belt up), close (head and shoulders), hand (what it holds). start: the side it is seen from, 0 in its
face, 90 from its right, -90 from its left. The stage looks for a clear view near that side by itself; pin=1 keeps the side exactly.
side, lift: -1 to 1, where in the picture the subject stands. push, orbit, rise: how the camera moves in the shot. at=[x, y, z]: this shot
is somewhere else in the End (stage.py find tells where a biome or structure is); everything in it counts from there. A shot of the land:
see=[dict(at=[0, 5, 0], high=14, wide=24)]. A shot that sets or digs up blocks takes
builds=1: the land within 12 blocks is as it was again after it.
In the air: a creature's place with three numbers, [x, y, z], is exactly there, not on the ground; F.school(...) makes a whole school that swims a given
way; F.glider('name') is a player on open wings, F.swimmer('name') one swimming, and a shot's fly=dict(name=[(time, x, y, z), ...]) its way
(with beside=dict(name='ray0') and a preroll counted from where that creature is as the shot begins, for a school never swims the same way twice). preroll=5: seconds a shot runs before it is
filmed, its creatures there from the start. off=dict(name=[(1, 3)]): between these times its walk heights are true ones, for a bounce or a lift (F.hop). flip=dict(name=[(1, 3)]): between these times a player hangs head-down, feet at its walk's height + 1.8, as in a field of Upfall crystals. does=[(1, dict(do='call', tag='dragon', what='goFeed'))] has a creature do now what it does by itself sooner or
later (a public method of its own), {'do': 'go', 'tag': 'wyrm', 'with': 'fish1', 'speed': 5} sends it to another.
along=dict(name='ray0') is beside= all through the shot; watch=dict(name='lance') looks at the Skylance about to strike; facing=0 fixes the heading start= counts from.
preroll=4: the creatures are there 3.8 s before the picture
begins (0.2 s less than that; 1 s without it), and does may use times from -4 on. A creature that needs luck for its own habit is told to begin: does=[(-1, 'moth', 'begin',
dict(goal='SettleGoal'))] (a goal's class name), (0, 'moth', 'meet', dict(at='grazer', name='orbs')) (alive/Encounters), (2, 'moth', 'pollinate'), (-1, 'moth', 'rest') (it sits until frightened), (-1, 'grazer', 'nest') (it stays low), (0, 'first', 'hunt', 'grazer'),
(-1, 'any', 'forget', (x, y, z)) (a block set there anew does not wait for what the last one had planned). Same shot, other gear:
F.again('meet', 'meet2', wear=...) keeps camera and moves, so that the two cut together.
Acting: act=dict(traveler=[(1, 'point'), (2, 'mood', 'shocked')]), says=dict(traveler=[(.5, 'Who are you?')]) lay gestures, a face and speech over the animations (acting.py lists
them). F.puppet('mole', 'endoverhaul:shardmole') is a creature that only does what the shot tells it: walk and aim as a player's, facts=dict(mole=[(1, 'anim', 'dig')]) its clips,
act its single bones. light=dict(over=[(0, dict(exposure=.4)), (2, dict(exposure=1, key=[60, 30]))]) changes any dial within a shot; lamps=[dict(of='traveler', at=[0, 2, 1],
color=[2, 1, .4], reach=7, flicker=.3)] are up to two lamps that go along with an actor (without of: a place); lamp0 and lamp1 in over dim them."""
import copy, json, math, os
import acting

FILM = os.path.abspath(f'{os.path.dirname(os.path.abspath(__file__))}/../../run-film/film')
SLOT = 20.0
CUT = ('fade', 'slow', 'sound', 'quiet', 'keep', 'skip', 'hush', 'card', 'voice', 'black', 'dir', 'gamma', 'glass', 'count', 'wind', 'split')  # of a shot, only for cutting.py

# The stage's light, for a whole film (light=LOOKS['noon'] or a dict of changes) or one shot (light=dict(key=[-120, 25])). key: where the main light stands, degrees to
# the right of the camera (0 behind it, 90 side light, 150 almost against it) and degrees up. Colours are red, green, blue; the rest is explained in pack/shaders/lib/stage.glsl.
LOOKS = dict(
    pale=dict(key=[60, 32], sun=[1.25, 1.02, .82], sky=[.13, .19, .31], ground=[.1, .07, .11], rim=[.3, .42, .6], fill=.07, lamp=[1.1, .82, .6], shafts=.05, haze=.007, saturation=.88),
    low=dict(key=[115, 16], sun=[1.55, 1.05, .74], horizon=[.035, .17, .205], sky=[.11, .13, .22], ground=[.08, .05, .1], rim=[.6, .45, .6], fill=.34, lamp=[1.2, .82, .55], shafts=.12, haze=.011, contrast=.25, saturation=.86),
    deep=dict(key=[130, 48], sun=[.32, .62, .85], sky=[.035, .07, .12], ground=[.02, .05, .06], rim=[.3, .75, 1], fill=.12, lamp=[2, 1.1, .5], shafts=.22, haze=.016, horizon=[.012, .06, .08], zenith=[.004, .008, .02], exposure=1.1, saturation=.95),
    halls=dict(key=[125, 60], sun=[.3, .5, .65], sky=[.05, .07, .11], ground=[.04, .05, .07], rim=[.25, .4, .55], fill=.2, lamp=[.62, .44, .3], glow=.85, bloom=.2, shafts=0, haze=.003, contrast=.22, exposure=1.0, saturation=.8),
)

# How a blow is struck: (1.2, 'traveler', 'attack', 'foe', 'slam'). Without a name: right, left, stab, in turn.
BLOWS = dict(right='one_handed_slash_horizontal_right', left='one_handed_slash_horizontal_left', stab='one_handed_stab', slam='one_handed_slam', uppercut='one_handed_uppercut_right',
             wide='two_handed_slash_horizontal_right', back='two_handed_slash_horizontal_left', down='two_handed_slash_vertical_right', heavy='two_handed_slam_heavy', spin='two_handed_spin')


class Film:
    def __init__(self, name, at, fps=24, music=None, bed=None, pack='endfilm', light=None, asks=(), **more):
        self.asks = asks  # what the game is asked to do before any shot, as stage.py ask does
        self.name, self.at, self.fps, self.pack = name, at, fps, pack
        self.first = more.pop('first', None)  # what the stage asks before it films, for places that only stand once somebody looked: first='stray'
        self.music, self.bed, self.more = music, bed, more
        self.light = dict(LOOKS['pale'], **(LOOKS[light] if isinstance(light, str) else light or {}))
        self.actors, self.list = {}, []

    def player(self, name, skin='traveler-deep.png', slim=True, **more):
        """moves='fm': this one moves by Fresh Moves, whatever the others do. scale=.8: a child."""
        if more.pop('moves', None) == 'fm': more['called'] = 'Fresh ' + name
        self.actors[name] = dict(type='player', acts=1, skin=skin, slim=slim, floor=1, **more)

    def puppet(self, name, kind, nbt='', **more):
        """A creature that does only what a shot tells it. Only seen: nothing on the server knows of it."""
        self.actors[name] = dict(type=kind, told=1, nbt='{' + nbt + '}', floor=1, puppet=1, **more)

    def glider(self, name, skin='traveler-deep.png', slim=True, wear=None, **more):
        """A player on open wings. Only seen: nothing on the server knows of it."""
        self.actors[name] = dict(type='player', glide=1, skin=skin, slim=slim, wear=dict({'chest': 'minecraft:elytra'}, **(wear or {})), **more)

    def lifted(self, name, skin='traveler-deep.png', slim=True, **more):
        """A player off the ground, whose walk's heights count: (time, x, y, z). For whoever rises, sinks or climbs."""
        self.actors[name] = dict(type='player', acts=1, skin=skin, slim=slim, ground=[1e9, 1e9], **more)

    def mount(self, name, kind, nbt='', rider='rider', skin='traveler-deep.png', slim=True, wear=None):
        """A creature that is ridden, and its rider ({rider}), who sits where the game seats a player. The creature's way is a shot's fly, like a glider's
        (times from -1 on, so that it is under way as the picture begins); it moves and turns by itself along it. In a shot: facts=dict(name=[(1, 'DATA_CHARGE', 20), (2, 'anim', 'land'),
        ...]) for what the game would tell of it, off=dict(rider=[(from, to)]) with a fly for the rider while it is not in the saddle, heads=dict(rider=[(time, yaw, pitch)]) for
        its head. Only seen: nothing on the server knows of them."""
        self.actors[name] = dict(type=kind, told=1, nbt='{' + nbt + '}', saddle=1)
        if rider: self.actors[rider] = dict(type='player', skin=skin, slim=slim, light=7, saddle=1, ride=name, rideFrom=-1e9, wear=wear or {})

    @staticmethod
    def hop(t, a, b, high, pull=26):
        """Keys for walk: thrown up at {t} from {a} to come down on {b}, {high} blocks over the start at the top. Returns (keys, time of landing); the shot's
        off=dict(name=[(t, landing)]) keeps the feet off the ground in between. Its last key and the next hop's first are at one time: a hard bounce."""
        up = (2 * high / pull) ** .5; lasts = up + (2 * (high + a[1] - b[1]) / pull) ** .5
        return [(round(t + lasts * k / 12, 4), a[0] + (b[0] - a[0]) * k / 12, a[1] + pull * up * lasts * k / 12 - pull / 2 * (lasts * k / 12) ** 2, a[2] + (b[2] - a[2]) * k / 12) for k in range(13)], round(t + lasts, 4)

    def swimmer(self, name, skin='traveler-deep.png', slim=True, wear=None, **more):
        """A player swimming; its way is a shot's fly, as a glider's. Creatures know of it: (1, dict(do='call', tag='bell', what='give', **{'with': 'name'}))."""
        self.actors[name] = dict(type='player', acts=1, swim=2, skin=skin, slim=slim, wear=wear or {}, **more)

    @staticmethod
    def school(tag, kind, n, at, to, base, radius=30, gap=2, nbt=''):
        """For cast: {n} wild skyfish about {at} (tags: {tag}0, {tag}1 ...), whose patch of air lies round {to}: that is the way they swim.
        {base}: the shot's own at (a patch is kept in the world's coordinates)."""
        home = f'SkyHome:{{X:{base[0] + to[0]}d,Y:{base[1] + to[1]}d,Z:{base[2] + to[2]}d,Radius:{radius}d,Height:{radius}d}},PersistenceRequired:0b' + (',' + nbt if nbt else '')
        yaw = math.degrees(math.atan2(to[2] - at[2], to[0] - at[0])) - 90
        ahead = math.atan2(to[2] - at[2], to[0] - at[0])

        def spot(i):  # Skyrays start in their wedge, Skylances in ranks of five, the rest in a round cloud: (back, up, aside)
            side = 1 if i % 2 == 0 else -1
            if kind.endswith('skyray'): b, u, a = (i + 1) // 2 * 1.7, math.sin(i * 1.7) * .7, side * ((i + 1) // 2) * 1.7
            elif kind.endswith('skylance'): b, u, a = i // 5 * 2.6 + math.sin(i * 4.1), i // 5 % 2 * 1.8 + math.sin(i * 1.7) * .4, side * ((i % 5 + 1) // 2) * 1.7
            else: b, u, a = (f(i * 2.4) * gap * i ** .5 for f in (math.cos, lambda q: math.sin(q * .7) * .6, math.sin))
            c, s = math.cos(ahead), math.sin(ahead)
            return [round(at[0] - c * b - s * a, 2), round(at[1] + u, 2), round(at[2] - s * b + c * a, 2)]
        return [(f'{tag}{i}', kind, spot(i), round(yaw), home) for i in range(n)]

    @staticmethod
    def item(tag, item, at, yaw=180, rise=1.0, scale=1.0, turn=0, flat=False):
        """For cast: an item by itself in the air, {rise} blocks up; {turn}: degrees a second; {flat}: lying on its side. {item}: with [components] as in /give."""
        lay = 'left_rotation:[.7071f,0f,0f,.7071f]' if flat else 'left_rotation:[0f,0f,0f,1f]'
        kind, comp = item.split('[', 1) if '[' in item else (item, None)
        comp = '' if comp is None else ',components:{' + ','.join(f'"{k}":{v}' for k, v in Film.components(comp[:-1])) + '}'
        nbt = (f'item:{{id:"{kind}",count:1{comp}}},item_display:"fixed",teleport_duration:2,brightness:{{sky:12,block:0}},'
               f'transformation:{{{lay},right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[{scale}f,{scale}f,{scale}f]}}')
        return (tag, 'minecraft:item_display', at, yaw, nbt, dict(high=1e-3 + scale * (.3 if flat else 1), wide=scale, rise=rise - (0 if flat else scale / 2), lies=rise, turn=turn))

    @staticmethod
    def stand(tag, at, yaw=180, head=None, chest=None, legs=None, feet=None):
        """For cast: an armor stand in this armor."""
        put = lambda i: '{}' if not i else '{id:"%s",count:1%s}' % (i.split('[', 1)[0], ',components:{' + ','.join(f'"{k}":{v}' for k, v in Film.components(i.split('[', 1)[1][:-1])) + '}' if '[' in i else '')
        return (tag, 'minecraft:armor_stand', at, yaw, 'NoBasePlate:1b,ShowArms:1b,ArmorItems:[' + ','.join(put(i) for i in (feet, legs, chest, head)) + ']')

    @staticmethod
    def components(text):
        """a=1,b={c:[1,2]} in its parts: the commas between components only."""
        out, deep, last, quote = [], 0, 0, False
        for i, c in enumerate(text + ','):
            if c == '"': quote = not quote
            elif quote: continue
            elif c in '[{(': deep += 1
            elif c in ']})': deep -= 1
            elif c == ',' and deep == 0: out.append(text[last:i]); last = i + 1
        for o in out:
            k, v = o.split('=', 1)
            yield (k.strip() if ':' in k else 'minecraft:' + k.strip()), v

    def eyes(self, who):
        """How high the eyes of an actor are."""
        return self.actors[who].get('eyes', 1.62 * self.actors[who].get('scale', 1)) if who in self.actors else .9

    def shot(self, name, dur, see, size='full', start=35, up=8, fov=40, side=0, lift=0, push=0, orbit=0, rise=0, cast=(), walk={}, aim={}, wear={}, does=(),
             title=None, text=None, light=None, air=(), **more):
        self.list.append(dict(name=name, dur=dur, see=see, size=size, start=start, up=up, fov=fov, side=side, lift=lift, push=push, orbit=orbit, rise=rise, cast=list(cast),
                              walk=walk, aim=aim, wear=wear, does=list(does), title=title, text=text, light=light or {}, air=list(air), more=more))

    def room(self, name, dur, eye, look, fov=65, **more):
        """A shot from places you give, for rooms and halls, where the stage's own search finds the rock outside. {eye}, {look}: one [x, y, z], or keys
        [(time, x, y, z), ...], counted from {at}. The rest is as in shot (walk, cast, does, light, title ...); draft tells no faults of it."""
        keys = lambda p: [list(k) for k in p] if isinstance(p[0], (list, tuple)) else [[0, *p]]
        self.shot(name, dur, [], fov=fov, eye=keys(eye), look=keys(look), **more)

    def pilot(self, name, dur, *way, wear={}, run=2, fov=80, light=None, far=12, preroll=None, setup=(), does=(), title=None, text=None, **how):
        """A real flight by the game's own player, seen by its own camera, so with Aileron in it (open the stage with AILERON=1): past {way}, the world's own places,
        which is only what it steers after. {how}: speed (blocks a tick at the start), turn (degrees a tick), front=1, dash=[times] with charges=3, crouch=[from, to] on a
        campfire, light (Pilot.java). A flight takes its own time: the draft writes where it is every half second to the log (FILM pilot), and whether it touches the land."""
        first = [k - a for k, a in zip(way[0], self.at)]
        wings = {'armor.chest': 'minecraft:elytra[minecraft:enchantments={levels:{"aileron:smokestack":3}}]'}
        self.room(name, dur, eye=first, look=[first[0], first[1], first[2] + 5], fov=fov, light=light or {}, preroll=run if preroll is None else preroll, far=far, setup=list(setup), does=list(does), title=title, text=text,
                  pilot=dict(way=[list(k) for k in way], wear={**wings, **wear}, **how))

    def again(self, name, new, **other):
        s = copy.deepcopy(next(s for s in self.list if s['name'] == name))
        s.update(name=new, title=None, text=None)
        for k, v in other.items():
            if k in s: s[k] = v
            else: s['more'][k] = v
        self.list.append(s)

    def scene(self, only=None, alone=False, **settings):
        """The director's scene file. {only}: these shots; each keeps its number and its own stretch of the clock ({alone}: as if it were the first)."""
        shots, events = [], []; rigs = {a: [] for a in self.actors}
        path = {a: [] for a in self.actors}
        aim = {a: [] for a in self.actors}
        jumps = {a: [] for a in self.actors}; falls = {a: [] for a in self.actors}
        flies = {a: [] for a in self.actors}
        flipped = {a: [] for a in self.actors}
        smoke = {k: {a: [] for a in self.actors} for k in ('trail', 'blast')}
        facts = {a: [] for a in self.actors}
        rides = {a: dict(facts=[], off=[], look=[]) for a in self.actors if 'saddle' in self.actors[a]}
        span = max([SLOT] + [s['dur'] + s['more'].get('preroll', 0) + 6 for s in self.list])  # a long shot gives every one of its film more time
        for n, s in enumerate(self.list):
            if only is not None and s['name'] not in only: continue
            nxt = self.list[n + 1] if n + 1 < len(self.list) else None
            if nxt and s['dur'] + 1 + max(3, nxt['more'].get('preroll', 0) + 1) > span: raise ValueError(f"{s['name']}: too long before {nxt['name']}'s run-up")
            if alone: n = 0
            t = span * (n + 1); here = s['more'].get('at', self.at); dx, dy, dz = (a - b for a, b in zip(here, self.at))
            move = lambda p: [p[0] + dx, p[1] + dy, p[2] + dz]
            spot = {c[0]: c for c in s['cast']}
            def place(who):
                if isinstance(who, str):
                    if who in spot: c = spot[who]; return move([c[2][0], .9, c[2][-1]] if len(c[2]) == 2 else c[2])
                    if who in s['more'].get('fly', {}): return move(s['more']['fly'][who][-1][1:4])
                    w = s['walk'][who][-1]; return move([w[1], 1.4, w[-1]])
                return move(who)
            see = []
            for w in s['see']:
                if isinstance(w, str) and w in self.actors: see.append(w)
                elif isinstance(w, str):
                    c = spot[w]; more = c[5] if len(c) > 5 else {}
                    see.append(dict(tag=w, type=c[1], at=move([c[2][0], 0, c[2][1]] if len(c[2]) == 2 else c[2]), yaw=c[3], **({'floor': 1} if len(c[2]) == 2 else {}), **more))
                else: see.append(dict(w, at=move(w['at'])))
            for a in {**s['more'].get('act', {}), **s['more'].get('says', {})}:
                def angle(when, who):
                    """Where {who} is for {a}, from the way {a} faces."""
                    def spot_of(b):
                        w = s['walk'].get(b) if isinstance(b, str) else None
                        if w:
                            k = [q for q in w if q[0] <= when][-1:] or w[:1]; nx = [q for q in w if q[0] > when][:1] or k; u = (when - k[0][0]) / (nx[0][0] - k[0][0]) if nx[0][0] > k[0][0] else 0
                            return move([k[0][1] + (nx[0][1] - k[0][1]) * u, (k[0][2] if len(k[0]) == 4 else 0) + self.eyes(b), k[0][-1] + (nx[0][-1] - k[0][-1]) * u])
                        return place(b)
                    me, it = spot_of(a), spot_of(who); g = [k for k in s['aim'].get(a, []) if k[0] <= when][-1:] or s['aim'].get(a, [])[:1]
                    ahead = spot_of(g[0][1]) if g else [me[0], me[1], me[2] + 8]
                    yaw = lambda p: math.degrees(math.atan2(p[2] - me[2], p[0] - me[0]))
                    return (yaw(it) - yaw(ahead) + 180) % 360 - 180, -math.degrees(math.atan2(it[1] - me[1], math.hypot(it[0] - me[0], it[2] - me[2])))
                run = -min(1.0, s['more'].get('preroll', 1.2)); own, _ = acting.tracks(s['more'].get('act', {}).get(a, []), s['more'].get('says', {}).get(a, []), s['dur'] + .2, run, seed=n * 7 + sum(map(ord, a)), flair=self.more.get('flair', 0),
                                                                                         creature=self.actors[a]['type'] != 'player', angle=angle)
                rigs[a].append(dict(t=t + run, fps=acting.FPS, tracks=own))
            js = dict(name=s['name'], n=n, t=[t, t + s['dur']], see=see, size=s['size'], up=s['up'], fov=s['fov'], side=s['side'], lift=s['lift'],
                      move=dict(push=s['push'], orbit=s['orbit'], rise=s['rise']), light=s['light'] if any(isinstance(w, str) for w in s['see']) else dict(dict(haze=.004), **s['light']), **{'from': s['start']}, **{k: v for k, v in s['more'].items() if k not in CUT and k not in ('at', 'fly', 'builds', 'facts', 'off', 'flip', 'carried', 'heads', 'act', 'says', 'trail', 'blast')}, **({'near': [dx, dy, dz]} if 'at' in s['more'] else {}))
            if 'eye' in s['more']:  # told by places, not by what it shows; with eyeOf='name', atOf='name' counted from that actor
                for k in ('see', 'near', 'look', 'from'): js.pop(k, None)
                js['eye'], js['at'] = ([[k[0], *(k[1:] if of in js else move(k[1:]))] for k in s['more'][q]] for q, of in (('eye', 'eyeOf'), ('look', 'atOf')))
            shots.append(js)
            for a in self.actors:
                for k in smoke: smoke[k][a] += [[t + b, t + e] for b, e in s['more'].get(k, {}).get(a, [])]
                if {'glide', 'swim'} & set(self.actors[a]) or a in rides:  # along its way, from a second before to a second after; elsewhere out of sight
                    w = [[k[0], *move(k[1:])] for k in s['more'].get('fly', {}).get(a, [(0, 0, -150, 0), (1, 0, -150, 1)])]
                    if a in rides:
                        rides[a]['facts'] += [[t + k[0], *k[1:]] for k in s['more'].get('facts', {}).get(a, [])]
                        rides[a]['off'] += [[t + k[0], t + k[1]] for k in s['more'].get('off', {}).get(a, [])]
                        if 'ride' in self.actors[a]:
                            h = s['more'].get('heads', {}).get(a, [(0, 0, 0)])
                            rides[a]['look'] += 2 * [[t - 8, *h[0][1:]]] + [[t + k[0], *k[1:]] for k in h] + 2 * [[t + s['dur'] + 1, *h[-1][1:]]]
                    path[a] += 2 * [[t - 8, *w[0][1:]]] + [[t + k[0], *k[1:]] for k in w] + 2 * [[t + w[-1][0] + 1, *w[-1][1:]]]
                    continue
                w = [[k[0], k[1], k[2], k[3]] if len(k) == 4 else [k[0], k[1], 0, k[2]] for k in s['walk'].get(a, [(0, 0, -150, 0)])]
                w = [[k[0], *move(k[1:])] for k in w]
                g = [[k[0], *place(k[1])] for k in s['aim'].get(a, [])]
                if not g: g = [[0, w[-1][1], 1.5 + w[-1][2], w[-1][3] + 8]]
                # two keys at one time are a cut: a place far off in the last shot doesn't pull at this one
                for keys, out in ((w, path[a]), (g, aim[a])):
                    out += 2 * [[t - max(3, s['more'].get('preroll', 0) + 1), *keys[0][1:]]] + ([[t + k[0], *k[1:]] for k in keys] if len(keys) > 1 else []) + 2 * [[t + s['dur'] + 1, *keys[-1][1:]]]
                if 'puppet' in self.actors[a]: facts[a] += [[t - s['more'].get('preroll', 1.2) + .05, 'hold', '']] + [[t + k[0], *k[1:]] for k in s['more'].get('facts', {}).get(a, [])]
                flies[a] += [[t + b, t + e] for b, e in s['more'].get('off', {}).get(a, [])]
                flipped[a] += [[t + b, t + e] for b, e in s['more'].get('flip', {}).get(a, [])]
                if self.actors[a]['type'] != 'player': continue
                for slot, item in ({'mainhand': 'minecraft:air', 'offhand': 'minecraft:air', 'head': 'minecraft:air', 'chest': 'minecraft:air', 'legs': 'minecraft:air', 'feet': 'minecraft:air'} | s['wear'].get(a, {})).items():
                    events.append([t - 1.1, dict(do='hold', by=a, slot=slot, item=item)])
            run = s['more'].get('preroll', 1.2)
            events.append([t - 1.15, 'execute as @p at @s run endoverhaul weather here clear'])
            if s['more'].get('builds'): events.append([t - run + .1, dict(do='keep', at=move([0, 0, 0]))])
            for c in s['cast']:
                events.append([t - run + .2, dict(do='summon', tag=c[0], type=c[1], at=move([c[2][0], 0, c[2][1]] if len(c[2]) == 2 else c[2]), yaw=c[3], **({'air': 1} if len(c[2]) == 3 else {}), **({'nbt': c[4]} if len(c) > 4 and c[4] else {}),
                                             **({'rise': c[5].get('lies', c[5]['rise'])} if len(c) > 5 and 'rise' in c[5] else {}))])
                if len(c) > 5 and c[5].get('turn'):
                    # the game glides from one turn to the next
                    events += [[t - .9 + i * .1, f'execute as @e[tag={c[0]}] at @s run tp @s ~ ~ ~ {(c[3] + c[5]["turn"] * i * .1) % 360:.1f} 0'] for i in range(int((s['dur'] + 1.2) * 10))]
            blow = 0
            for d in s['does']:
                if len(d) == 2: events.append([t + d[0], d[1]]); continue
                when, who, what, *rest = d
                if what == 'jump': jumps[who].append([t + when, rest[0]['gravity']] if rest else t + when); continue
                if what == 'fall': falls[who].append([t + when, rest[0].get('high', 8), rest[0].get('back', 0)]); continue
                if what == 'attack':  # its swing begins earlier, so that it lands on time
                    move = BLOWS[rest.pop()] if len(rest) > 1 else list(BLOWS.values())[blow % 3]; blow += 1
                    ticks = 22 if 'heavy' in move or 'spin' in move else 15
                    events.append([t + when - ticks * .5 / 20, dict(do='wind', by=who, move=move, ticks=ticks, lands=.5, sound='bettercombat:sword_slash')])
                e = dict(do=what, by=who)
                if rest and isinstance(rest[0], dict): e.update(rest[0])
                elif rest: e['at' if isinstance(rest[0], str) else 'pos'] = rest[0]
                events.append([t + when, e])
        actors = {a: dict(d, path=path[a], jumps=jumps[a], falls=falls[a], flies=flies[a], **({'flipped': flipped[a]} if flipped[a] else {}), **{k: v for k, v in rides.get(a, {}).items() if v}, **({} if {'glide', 'swim'} & set(d) or a in rides else dict(aim=aim[a], ground=d.get('ground', [-1e9, 1e9])))) for a, d in self.actors.items()}
        for a, d in actors.items():
            if facts[a]: d['facts'] = facts[a]
            d.update({k: smoke[k][a] for k in smoke if smoke[k][a]})
            # whose way tells its own height stands only where there is ground: elsewhere it falls, and never runs on air
            if d['type'] == 'player' and not {'floor', 'glide', 'swim', 'ride'} & set(d): d.setdefault('feel', 1)
            if not rigs[a]: continue
            d['rig'] = rigs[a]
            told = f"{FILM}/{d.get('skin', '').replace('-deep.png', '-face.json')}"
            if d['type'] == 'player' and os.path.exists(told): d.update(skin=d['skin'].replace('-deep.png', '-face.png'), features=json.load(open(told)))
        o = self.at
        return dict(dict(origin=[o[0] + .5, o[1], o[2] + .5], fps=self.fps, samples=4, shutter=.5, preroll=1.2, width=1920, height=1080, firstWait=20, wait=5, gamma=1.0, clean=1, quit=0,
                    setup=['time set 6000', 'gamerule doFireTick false', 'weather clear'], pack=self.pack, light=self.light, actors=actors, shots=shots, events=sorted(events, key=lambda e: e[0])), **{**{k: v for k, v in self.more.items() if k not in ('flair', 'bedloud', 'musicfrom', 'score', 'credits')}, **settings})
