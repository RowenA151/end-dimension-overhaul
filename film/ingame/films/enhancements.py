"""The long film of the gear enhancements: each of the seven charged, on every kind of item, at its three levels, worn plain and with an armor trim, and at work.
It plays on a ruin built in the air (ruin), open it with: stage.py open iris flat   (items as in the plain game, without the 3D pack)."""
import math, random
from studio import Film as Stage, LOOKS

AT = [3224, 100, 2136]  # open sky
WORLD = 'execute in minecraft:the_end '


class Film(Stage):
    def scene(self, only=None, **settings):
        for q in self.list:
            for who in self.actors: q['walk'] = {who: [(0, 0, -20, 0)], **q['walk']}  # whoever is not in a shot waits under the floor
        s = super().scene(only, **settings)
        s['actors']['flyer']['ground'] = [-1e9, -1e9]  # the one who is in the air
        for q in s['shots']: s['events'].append([q['t'][0] - 1.15, WORLD + f'run fill {AT[0] - 6} {AT[1]} {AT[2] - 7} {AT[0] + 6} {AT[1] + 5} {AT[2] + 9} minecraft:air'])  # what another shot put up
        s['events'].sort(key=lambda e: e[0])
        return s


RACK = [['diamond_sword', 'netherite_pickaxe', 'iron_axe', 'diamond_shovel', 'netherite_hoe', 'mace'], ['bow', 'crossbow', 'trident', 'endoverhaul:slingshot', 'shield', 'elytra'],
        ['diamond_helmet', 'iron_chestplate', 'netherite_leggings', 'diamond_boots']]


# ---- the ruin: a round floor with a wall to hang things on, pillars and things that grow there. Blocks from the middle of the floor; the floor's top is 0
def ruin():  # nothing of Upfall on it: whoever stands near one turns over
    r = random.Random(7); put = {}
    for x in range(-15, 16):
        for z in range(-15, 16):
            d = math.hypot(x, z) + r.uniform(-.5, .5) + (1.2 if (x * 7 + z * 3) % 5 == 0 else 0)
            for y in range(1, 6):
                if d < 14.2 - (y - 1) * 2.6 - (y > 1) * r.uniform(0, 1.6): put[x, -y, z] = 'endoverhaul:void_slate' if y > 1 else 'endoverhaul:polished_void_slate'
            e = math.hypot(x, z)
            if (x, -1, z) in put:
                if 5.4 < e < 6.5 or 10.4 < e < 11.3: put[x, -1, z] = 'minecraft:end_stone_bricks' if r.random() > .25 else 'endoverhaul:mossy_end_stone_bricks'
                elif e < 5.4: put[x, -1, z] = 'endoverhaul:void_slate_tiles'
                elif r.random() < .12: put[x, -1, z] = 'endoverhaul:breath_moss'
    for x in range(-8, 9):  # the wall
        top = 6 - (abs(x) > 6) * 2 - (r.random() < .3)
        for y in range(top):
            put[x, y, -10] = 'endoverhaul:void_slate_bricks' if r.random() > .16 else 'endoverhaul:void_slate_tiles'
            if x in (-8, -4, 4, 8) and y < top: put[x, y, -9] = 'endoverhaul:polished_void_slate' if y != 3 or abs(x) < 8 else 'endoverhaul:violet_void_froglight'
            put[x, y, -11] = 'endoverhaul:void_slate'
    for j, row in enumerate(RACK):  # a tile behind each item: grey like a bag's, black scales and white shards both stand out from it
        for i in range(len(row)): put[i - 3 + (6 - len(row)) // 2, 4 - j, -10] = 'minecraft:polished_andesite'
    for i, a in enumerate((38, 63, 12, 150, 208, 330)):  # pillars, some broken
        x, z = round(11.6 * math.cos(math.radians(a))), round(11.6 * math.sin(math.radians(a))); high = (7, 3, 6, 2, 5, 7)[i]
        for y in range(-1, high): put[x, y, z] = 'minecraft:purpur_pillar' if 0 <= y < high - 1 else 'endoverhaul:chiseled_end_stone_bricks'
        if high > 4: put[x, high, z] = 'endoverhaul:teal_void_froglight'; put[x, high + 1, z] = 'minecraft:end_stone_brick_slab'
        else: put[x, high, z] = 'endoverhaul:shelf_crystal_cluster'
    for x, z in ((-7, 8), (8, -7), (-10, -5), (7, 9), (-3, 11)): put[x, 0, z] = 'endoverhaul:shelf_crystal_cluster'
    out = ['fill -17 -8 -17 17 14 17 minecraft:air']
    # rows of one block in one command
    done = set()
    for (x, y, z), b in sorted(put.items()):
        if (x, y, z) in done: continue
        e = z
        while put.get((x, y, e + 1)) == b: e += 1
        done |= {(x, y, k) for k in range(z, e + 1)}
        out.append(f'fill {x} {y} {z} {x} {y} {e} {b}')
    return [f'execute in minecraft:the_end positioned {AT[0]} {AT[1]} {AT[2]} run ' + ' '.join([c.split()[0]] + [f'~{v}' if i < 6 else v for i, v in enumerate(c.split()[1:])]) for c in out]


F = Film('enhancements', at=AT, music='grove_grown_thick', light='low', setup=['time set 6000', 'gamerule doFireTick false', 'weather clear'] + ruin())
F.player('traveler', light=5)
F.player('flyer', light=5); del F.actors['flyer']['floor']

def full(k): return k if ':' in k else 'minecraft:' + k
def on(*e): return 'endoverhaul:enhancements=[' + ','.join(f'"{x}"' for x in e) + ']'
def gear(k, *e, more=''): return f'{full(k)}[{on(*e)}{"," + more if more else ""}]'
SLOTS = dict(head='helmet', chest='chestplate', legs='leggings', feet='boots')
def suit(metal, e, trim=None):
    t = f'trim={{material:"{trim[1]}",pattern:"{trim[0]}"}}' if trim else ''
    return {s: gear(f'{metal}_{k}', e, more=t) for s, k in SLOTS.items()}
def hang(kind, e, x, y, z=-9.38, size=.92, levels=3):
    """An item on the wall, as flat as it lies in a bag."""
    c = f'components:{{"endoverhaul:enhancements":[{",".join(chr(34) + e + chr(34) for _ in range(levels))}]}}' if levels else 'components:{}'
    return (-1, f'execute in minecraft:the_end run summon minecraft:item_display {AT[0] + .5 + x:.2f} {AT[1] + y:.2f} {AT[2] + .5 + z:.2f} {{Tags:["film"],item:{{id:"{full(kind)}",count:1,{c}}},item_display:"gui",transformation:{{left_rotation:[0f,1f,0f,0f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[{size}f,{size}f,{size}f]}}}}')
TOUGH = 'attributes:[{id:"minecraft:generic.max_health",base:300}],Health:300f'
STUCK = 'attributes:[{id:"minecraft:generic.max_health",base:300},{id:"minecraft:generic.movement_speed",base:0},{id:"minecraft:generic.knockback_resistance",base:1}],Health:300f'
# no resistance here, or the chain lets go at once; and no will of its own, or it pounces and nobody sees who did it
REELED = 'NoAI:1b,attributes:[{id:"minecraft:generic.max_health",base:300}],Health:300f'


def chapter(e, name, line, creature, item, metal, trim, close, does, nbt='', at=(0, 1.7), key=(60, 26), seen={}, rack='A look of its own on every kind of gear', near=-62, more={}, give={}):
    """Charged, on the wall, up close at one, two and three, worn, worn with a trim."""
    look = dict(dict(key=list(key), glow=1.1, fill=.45), **more)
    F.shot(e + '-give', 4.2, ['traveler', 'beast'], start=58, push=.12, side=0, light=dict(look, key=[28, 34]), cast=[('beast', creature, list(at), 180) + ((nbt, seen) if nbt or seen else ())],
           walk=dict(traveler=[(0, 0, -1.2)]), aim=dict(traveler=[(0, 'beast')]), wear=dict(traveler=dict(mainhand=item)),
           does=[(.35, 'traveler', 'give', 'beast'), (.5, 'traveler', 'hold', dict(item='minecraft:air'))], title=name, text=line, **dict(dict(follow=4), **give))
    F.shot(e + '-rack', 4.6, [dict(at=[-2.9, 1.7, -9.4], high=3.4, wide=.4, yaw=0), dict(at=[1.9, 1.7, -9.4], high=3.4, wide=.4, yaw=0)], fill=.8, lift=-.35, start=0, up=2, orbit=18, pin=1, fov=40, light=dict(more, key=[42, 38]),
           does=[hang(k, e, i - 3 + (6 - len(row)) // 2, 4.5 - j, **(dict(z=-8.95) if k == 'shield' else {})) for j, row in enumerate(RACK) for i, k in enumerate(row)], text=rack)
    for n in (1, 2, 3):
        s = dict(wear=dict(traveler=dict(mainhand=gear(close, *[e] * n))), text=['One', 'Two of the same', 'Three of the same'][n - 1])
        if n == 1: F.shot(f'{e}-near1', .9, ['traveler'], 'hand', start=near, up=6, fov=32, pin=1, light=dict(look, key=[60, 30]), walk=dict(traveler=[(0, 0, 1)]), aim=dict(traveler=[(0, [0, 1.5, 9])]), **s)
        else: F.again(f'{e}-near1', f'{e}-near{n}', **s)
    F.shot(e + '-worn', 3.4, ['traveler'], start=-35, up=6, orbit=200, pin=1, fill=.66, light=look, walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, [0, 1.6, 9])]), wear=dict(traveler=suit(metal, e)), text='Worn, without a trim')
    F.shot(e + '-trim', 2.4, ['traveler'], start=0, up=6, orbit=50, pin=1, fill=.66, light=look, walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, [0, 1.6, 9])]), wear=dict(traveler=suit(metal, e, trim)), text='With a trim, a band of it stays')
    does()




# ---- what they do
def wall(x, y, z, X, Y, Z, block='minecraft:end_stone_bricks'): return (-1, WORLD + f'run fill {AT[0] + x} {AT[1] + y} {AT[2] + z} {AT[0] + X} {AT[1] + Y} {AT[2] + Z} {block}')
def three(k, e): return gear(k, e, e, e)
def arrows(who='traveler'): return (-.9, who, 'carry', dict(item='minecraft:arrow', n=32))
SIDE = dict(key=[45, 30], glow=1.2, fill=.5)


def anchored():
    F.shot('anchored-arrow', 4.4, [dict(at=[-2.6, 0, 1], high=1.9, wide=.8, yaw=0), dict(at=[2.9, 0, 1], high=1.9, wide=.8, yaw=0)], start=-14, up=9, pin=1, fov=46, push=.1, light=SIDE, walk=dict(traveler=[(0, -2.7, 1)]), aim=dict(traveler=[(0, [6, 1.7, 1])]),
           wear=dict(traveler=dict(mainhand=three('bow', 'anchored'))), does=[wall(3, 0, -1, 3, 3, 2), arrows(), (.15, 'traveler', 'use'), (1.35, 'traveler', 'release')], text='An arrow that missed comes back to you')
    # off the brink, down past the End's floor, and back where the feet last stood
    down = [(1.0 + t, 2, 1.2 * min(1, t * 3) - 14.5 * t * t - .0, 15.2 + 1.6 * t) for t in (.15, .3, .5, .7, .9, 1.1, 1.3, 1.5)]
    F.shot('anchored-void', 4.6, [dict(at=[2, -.6, 13.6], high=2, wide=1.2, yaw=0)], fill=.34, start=62, up=16, pin=1, light=dict(key=[70, 30]), walk=dict(flyer=[(0, 2, 0, 9.5), (1.0, 2, 0, 14.4)] + down + [(2.5, 2, -200, 18), (2.7, 2, -200, 18), (2.7, 2, 0, 12.6), (4.6, 2, 0, 12.6)]),
           aim=dict(flyer=[(0, [2, 1.6, 24]), (2.7, [2, 1.2, 24]), (3.5, [6, 1.4, 20])]), wear=dict(flyer=dict(suit('diamond', 'anchored'), mainhand=three('diamond_sword', 'anchored'))), air=['flyer'], text='Worn: the void gives you back')


def drift():
    F.shot('drift-bow', 6, [dict(at=[-2.6, 0, 1], high=1.9, wide=.8, yaw=0), dict(at=[2.9, 0, 1], high=1.9, wide=.8, yaw=0)], start=-14, up=9, pin=1, fov=46, push=.12, light=SIDE, walk=dict(traveler=[(0, -2.7, 1)]), aim=dict(traveler=[(0, [2.8, .6, 1])]),
           cast=[('foe', 'endoverhaul:seam_crawler', [2.8, 1], 90, 'NoAI:1b')], wear=dict(traveler=dict(mainhand=three('bow', 'drift'))),
           does=[arrows(), (-1, 'traveler', 'crouch', dict(on=True))] + [(.05 + i * .5, 'traveler', 'use') for i in range(5)] + [(.47 + i * .5, 'traveler', 'release') for i in range(5)]
           + [(2.7, 'traveler', 'crouch', dict(on=False)), (3.0, 'traveler', 'use'), (4.2, 'traveler', 'release')], text='Crouch and the arrows hang. The next shot sends them all')
    F.shot('drift-sword', 3.6, ['traveler', dict(at=[0, 0, 1.8], high=3.4, wide=1.6, yaw=180)], start=70, up=5, light=SIDE, walk=dict(traveler=[(0, 0, -1.4), (.5, 0, -.6), (3.6, 0, -1)]), aim=dict(traveler=[(0, [0, .8, 1.6]), (.6, [0, .8, 1.6]), (1.2, [0, 1.8, 1.6])]), cast=[('foe', 'endoverhaul:seam_crawler', [0, 1.6], 180, TOUGH)],
           wear=dict(traveler=dict(mainhand=three('netherite_axe', 'drift'))), does=[(.6, 'traveler', 'attack', 'foe')], text='A full swing leaves the target hanging')
    F.shot('drift-glide', 3.4, ['flyer'], start=25, up=-4, light=dict(key=[70, 30]), fill=.6, walk=dict(flyer=[(0, -3, 5.4, 2), (3.4, 1, 3.1, 7)]), aim=dict(flyer=[(0, [4, 3, 14])]), wear=dict(flyer=suit('netherite', 'drift')), air=['flyer'], text='Worn: hold jump and fall slowly')


def leap(x, y, z, t, jumps, n):
    """Jumps in the air by the game's own numbers, a tick at a time."""
    keys, vy, at = [(0, x, y, z)], .42, 0
    jumps = list(jumps)
    for i in range(n):
        if jumps and at >= jumps[0] - .001: jumps.pop(0); vy = max(vy, 0) * .3 + .52
        z += .2; y += vy; vy = (vy - .08) * .98; at += .05
        if i % 2: keys.append((round(at, 3), x, y, z))
    return keys


def upfall():
    F.shot('upfall-sword', 4.4, ['traveler', dict(at=[0, 0, 1.6], high=5.2, wide=1.4, yaw=180)], start=68, up=3, fill=.88, light=SIDE, walk=dict(traveler=[(0, 0, -1.6), (.5, 0, -.6), (4, 0, -1.2)]), aim=dict(traveler=[(0, [0, .8, 1.6]), (.7, [0, .8, 1.6]), (1.4, [0, 4, 1.6]), (2.0, [0, 4, 1.6]), (3.2, [0, .8, 1.6])]),
           cast=[('foe', 'endoverhaul:seam_crawler', [0, 1.6], 180, TOUGH)], wear=dict(traveler=dict(mainhand=gear('diamond_sword', 'upfall'))), does=[(.6, 'traveler', 'attack', 'foe')], text='Swords throw things up, a mace higher still', keep=2.6)
    way = [(t, x, max(y, 0), z) for t, x, y, z in leap(-2, 0, -4, 0, (.55, 1.15, 1.75), 66)]
    F.shot('upfall-jumps', 3.4, ['flyer'], start=-70, up=2, fill=.36, light=dict(key=[60, 30], sun=[.95, .7, .56], glow=.3, lamp=[.45, .36, .28], fill=.45), walk=dict(flyer=way), aim=dict(flyer=[(0, [-2, 5, 14])]), wear=dict(flyer=suit('diamond', 'upfall')), air=['flyer'],
           does=[(j, 'flyer', 'airjump') for j in (.55, 1.15, 1.75)], text='Worn: up to three jumps in the air')


def chained():
    F.shot('chained-crossbow', 4.2, [dict(at=[-2.6, 0, 1], high=1.9, wide=.8, yaw=0), dict(at=[2.9, 0, 1], high=1.9, wide=.8, yaw=0)], start=-14, up=9, pin=1, fov=46, push=.14, light=SIDE, walk=dict(traveler=[(0, -2.7, 1)]), aim=dict(traveler=[(0, [3, .6, 1]), (1, [3, .6, 1]), (2.4, [-1, .5, 1])]),
           cast=[('foe', 'endoverhaul:seam_crawler', [3, 1], 90, REELED)], wear=dict(traveler=dict(mainhand=f'minecraft:crossbow[{on("chained")},minecraft:charged_projectiles=[{{id:"minecraft:arrow",count:1}}]]')), does=[(.7, 'traveler', 'use')], text='The arrow reels in whoever it hits')
    F.shot('chained-sword', 3.8, ['traveler', 'foe'], start=66, up=8, push=.1, light=SIDE, walk=dict(traveler=[(0, 0, -1.6), (.5, 0, -.7), (1.2, 0, -.7), (2.4, 0, -3)]), aim=dict(traveler=[(0, 'foe')]), cast=[('foe', 'endoverhaul:peeled', [0, 1.6], 180, TOUGH)],
           wear=dict(traveler=dict(mainhand=three('iron_sword', 'chained'))), does=[(.6, 'traveler', 'attack', 'foe')], text='A full swing chains the target to the ground')


def pinned():
    F.shot('pinned-sword', 4.4, ['traveler', 'foe'], start=64, up=6, push=.1, light=dict(SIDE, sun=[.95, .7, .56], glow=.3, lamp=[.45, .36, .28]), walk=dict(traveler=[(0, 0, -1.6), (.5, 0, -.5), (4, 0, -.9)]), aim=dict(traveler=[(0, [0, 1.9, 1.5])]), cast=[('foe', 'minecraft:enderman', [0, 1.5], 180, STUCK)],
           wear=dict(traveler=dict(suit('netherite', 'pinned'), mainhand=three('netherite_sword', 'pinned'))), does=[(.6, 'traveler', 'attack', 'foe'), (2.2, 'traveler', 'attack', 'foe')], text='What it hits can’t teleport. Worn, nothing near you can', keep=3.4)


def rebound():
    import hashlib, uuid
    ints = lambda n: '[I;' + ','.join(str((lambda v: v - (1 << 32) if v >> 31 else v)((n >> s) & 0xffffffff)) for s in (96, 64, 32, 0)) + ']'
    who = uuid.UUID(bytes=hashlib.md5(b'endfilm:traveler').digest(), version=3).int
    bullet = f'run summon minecraft:shulker_bullet {AT[0] + 4.3:.2f} {AT[1] + .6:.2f} {AT[2] + 1.5:.2f} {{Tags:["film"],Owner:{ints(77)},Target:{ints(who)},Steps:200,Dir:4,TXD:-0.15d,TYD:0d,TZD:0d}}'
    F.shot('rebound-shield', 4.2, [dict(at=[-3, 0, 1], high=1.9, wide=.8, yaw=0), dict(at=[5, 0, 1], high=1.4, wide=.8, yaw=0)], start=-14, up=9, pin=1, fov=46, push=.1, light=SIDE, walk=dict(traveler=[(0, -3, 1)]), aim=dict(traveler=[(0, [5, .8, 1])]),
           cast=[('house', 'minecraft:shulker', [5, 1], 0, f'NoAI:1b,Peek:100b,AttachFace:0b,UUID:{ints(77)}')], wear=dict(traveler=dict(offhand=three('shield', 'rebound'), mainhand=three('diamond_sword', 'rebound'))),
           does=[(-.2, WORLD + bullet), (1.0, 'traveler', 'use', dict(off=1)), (3.7, 'traveler', 'stop')], text='Raise it just in time and the shot goes back')
    F.shot('rebound-bow', 3.6, [dict(at=[-3, 0, 3.4], high=1.9, wide=.8, yaw=0), dict(at=[3.4, 0, 1.4], high=1.9, wide=.8, yaw=0)], start=-10, up=26, pin=1, light=SIDE, walk=dict(traveler=[(0, -3, 3.6)]), aim=dict(traveler=[(0, [.4, 1.5, -3.4])]),
           cast=[('foe', 'endoverhaul:seam_crawler', [3.3, 2.6], 90, 'NoAI:1b')], wear=dict(traveler=dict(mainhand=three('bow', 'rebound'))),
           does=[wall(-2, 0, -5, 3, 2, -4), arrows(), (.15, 'traveler', 'use'), (1.35, 'traveler', 'release')], text='Shots bounce off walls')


def hushed():
    F.shot('hushed-sword', 4.2, ['traveler', 'foe'], start=66, up=8, push=.12, light=SIDE, walk=dict(traveler=[(0, 0, -3.4), (1.8, 0, -.4), (4.2, 0, -.7)]), aim=dict(traveler=[(0, 'foe')]), cast=[('foe', 'endoverhaul:chainbound_crawler', [0, 1.5], 0, STUCK)],
           wear=dict(traveler=dict(suit('iron', 'hushed'), mainhand=three('netherite_sword', 'hushed'))), does=[(-1, 'traveler', 'crouch', dict(on=True)), (1.9, 'traveler', 'attack', 'foe'), (2.4, 'traveler', 'crouch', dict(on=False))], text='Worn, you are hardly noticed. The first blow does up to twice the damage')


# ---- the film
F.shot('open', 4.4, ['traveler'], 'wide', start=30, up=10, push=.35, orbit=25, pin=1, fill=.4, light=dict(key=[70, 20], sun=[.95, .7, .56], glow=.3, lamp=[.45, .36, .28], fill=.45), walk=dict(traveler=[(0, 0, 1)]), aim=dict(traveler=[(0, [2, 2, 12])]), wear=dict(traveler=dict(suit('netherite', 'drift'), mainhand=three('netherite_sword', 'drift'), offhand=three('shield', 'rebound'))),
       title='Enhancements', text='New things for the gear you already have')
work = f'@e[tag=work,limit=1]'
def on_table(e): return 'data merge entity ' + work + ' {item:{id:"minecraft:diamond_pickaxe",count:1,components:{"endoverhaul:enhancements":[' + ','.join(f'"{x}"' for x in e) + ']}}}'
steps = [('rebound',), ('rebound', 'drift'), ('rebound', 'drift', 'hushed')]
F.shot('table', 5.2, [dict(at=[0, .55, 2], high=1.1, wide=1.1, yaw=0)], start=-28, up=40, orbit=16, pin=1, fill=.62, fov=38, light=dict(key=[60, 40]), walk=dict(traveler=[(0, 0, .8)]), aim=dict(traveler=[(0, [0, 1, 2])]), wear=dict(traveler=dict(mainhand='endoverhaul:drift_crystal[endoverhaul:charged={}]')),
       does=[(-1, WORLD + f'run setblock {AT[0]} {AT[1]} {AT[2] + 2} minecraft:smithing_table'),
             (-.9, WORLD + f'run summon minecraft:item_display {AT[0] + .5} {AT[1] + 1.04} {AT[2] + 2.5} {{Tags:["film","work"],item:{{id:"minecraft:diamond_pickaxe",count:1}},transformation:{{left_rotation:[0.7071f,0f,0f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[.9f,.9f,.9f]}}}}')]
       + [d for i, e in enumerate(steps) for d in ((.9 + i * 1.3, 'traveler', 'swing'), (1.05 + i * 1.3, WORLD + 'run ' + on_table(e)), (1.05 + i * 1.3, WORLD + f'run playsound minecraft:block.smithing_table.use block @a {AT[0]} {AT[1] + 1} {AT[2] + 2}'),
                                                    (1.05 + i * 1.3, WORLD + f'run particle endoverhaul:void_spark {AT[0] + .5} {AT[1] + 1.15} {AT[2] + 2.5} 0.25 0.08 0.25 0.05 5 force'))], text='One charged material each at the smithing table, three to a weapon')

chapter('anchored', 'Anchored', 'A freed Stilled works a Dragon Scale in its hands', 'endoverhaul:stilled', 'endoverhaul:dragon_scale', 'diamond', ('minecraft:rib', 'minecraft:gold'), 'diamond_sword', anchored, nbt='Free:1b')
chapter('drift', 'Drift', 'A Moonfish takes a Drift Crystal into its bubble', 'endoverhaul:moonfish', 'endoverhaul:drift_crystal', 'netherite', ('minecraft:tide', 'minecraft:diamond'), 'netherite_axe', drift, at=(0, 1.3), seen=dict(high=3.3, wide=1), give=dict(follow=0, fill=.92, lift=-.1), more=dict(sun=[.95, .7, .56], glow=.3, lamp=[.45, .36, .28]))
chapter('upfall', 'Upfall', 'A Storm Shardmole calls lightning on an Upfall Shard', 'endoverhaul:storm_shardmole', 'endoverhaul:upfall_shard', 'diamond', ('minecraft:ward', 'minecraft:netherite'), 'mace', upfall, at=(0, 1.6), more=dict(sun=[.95, .7, .56], glow=.3, lamp=[.45, .36, .28]))
chapter('chained', 'Chained', 'A Chainbound Crawler bites the chain, and not you', 'endoverhaul:chainbound_crawler', 'minecraft:chain', 'netherite', ('minecraft:sentry', 'minecraft:copper'), 'iron_pickaxe', chained, at=(0, 2.6), seen=dict(high=1.6, wide=2.6))
chapter('pinned', 'Pinned', 'An Enderman tries to teleport away with a Pinstone', 'minecraft:enderman', 'endoverhaul:pinstone', 'netherite', ('minecraft:silence', 'minecraft:amethyst'), 'netherite_sword', pinned, at=(0, 1.6), more=dict(sun=[.95, .7, .56], glow=.3, lamp=[.45, .36, .28]))
chapter('rebound', 'Rebound', 'A Knucklebone tries a Shulker Shell for a house', 'endoverhaul:knucklebone', 'minecraft:shulker_shell', 'diamond', ('minecraft:dune', 'minecraft:iron'), 'diamond_shovel', rebound, at=(0, 1.5), seen=dict(high=1.3, wide=2.0))
chapter('hushed', 'Hushed', 'A Hushed Scutter rolls in Moth Dust', 'endoverhaul:hushed_scutter', 'endoverhaul:moth_dust', 'iron', ('minecraft:wild', 'minecraft:emerald'), 'iron_hoe', hushed, at=(0, 1.4), more=dict(sun=[1.2, .85, .68], glow=.5, lamp=[.6, .46, .36]))

ROW = [('anchored', 'diamond'), ('drift', 'netherite'), ('upfall', 'diamond'), ('chained', 'iron'), ('pinned', 'netherite'), ('rebound', 'diamond'), ('hushed', 'iron')]
def stand(e, metal, x, z):
    kit = ','.join(f'{{id:"minecraft:{metal}_{k}",count:1,components:{{"endoverhaul:enhancements":["{e}"]}}}}' for k in ('boots', 'leggings', 'chestplate', 'helmet'))
    return (-1, WORLD + f'run summon minecraft:armor_stand {AT[0] + .5 + x:.2f} {AT[1]} {AT[2] + .5 + z:.2f} {{Tags:["film"],Rotation:[{-x * 4:.0f}f,0f],NoBasePlate:1b,ArmorItems:[{kit}]}}')
F.shot('row', 6, [dict(at=[-5, 0, 2.5], high=2.3, wide=.9, yaw=0), dict(at=[5, 0, 2.5], high=2.3, wide=.9, yaw=0)], start=0, up=5, orbit=22, pin=1, fill=.6, fov=46, light=dict(key=[55, 30], sun=[.95, .7, .56], glow=.3, lamp=[.45, .36, .28], fill=.45), does=[stand(e, m, (i - 3) * 1.6, 2.4 - abs(i - 3) * -.25) for i, (e, m) in enumerate(ROW)], text='One look for each, on whatever you wear')
for s in F.list: s['light'] = dict(dict(haze=LOOKS['low']['haze']), **s['light'])  # shots of a wall or a table have the air of the others
