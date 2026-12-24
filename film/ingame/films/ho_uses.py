"""What the End's creatures and plants do for you, mostly back home in the Overworld, one use a shot (seed 20261214).
HOME: level plains in the Overworld. farm() builds the same small farm there before every shot, so any shot can be filmed alone and in any order."""
import uuid, hashlib
from studio import Film
HOME, WASTE, GROVE = [668, 72, 3], [-84, 58, 358], [3082, 57, 3042]
OVER = dict(dim='minecraft:overworld')
OW, END = 'execute in minecraft:overworld run ', 'execute in minecraft:the_end run '
E = 'endoverhaul:'


def put(x, y, z, block, how=''): return f'{OW}setblock {HOME[0] + x} {HOME[1] + y} {HOME[2] + z} {block}{how}'
def fill(a, b, block): return f'{OW}fill {HOME[0] + a[0]} {HOME[1] + a[1]} {HOME[2] + a[2]} {HOME[0] + b[0]} {HOME[1] + b[1]} {HOME[2] + b[2]} {block}'
def there(x, y, z): return (HOME[0] + x, HOME[1] + y, HOME[2] + z)
def pos(x, y, z): return ((HOME[0] + x & 0x3FFFFFF) << 38 | (HOME[2] + z & 0x3FFFFFF) << 12 | HOME[1] + y & 0xFFF) - (0 if HOME[0] + x >= 0 else 1 << 64)


def friend():
    """The traveler's own id, as the game writes it: a Rasp's friend."""
    b = bytearray(hashlib.md5(b'endfilm:traveler').digest()); b[6] = b[6] & 15 | 48; b[8] = b[8] & 63 | 128
    n = uuid.UUID(bytes=bytes(b)).int
    return '[I;' + ','.join(str((v := n >> s & 0xFFFFFFFF) - (1 << 32 if v >> 31 else 0)) for s in (96, 64, 32, 0)) + ']'


def farm(early=1.2, time=6000, *more):
    """The farm, made new {early} seconds before the shot, and what this shot adds to it."""
    c = [f'{OW}time set {time}',
         fill((-16, -4, -14), (16, -2, 16), 'minecraft:dirt'), fill((-16, -1, -14), (16, -1, 16), 'minecraft:grass_block'), fill((-16, 0, -14), (16, 9, 0), 'air'), fill((-16, 0, 1), (16, 9, 16), 'air'),
         # the house
         fill((-5, 0, -11), (4, 0, -6), 'minecraft:cobblestone'), fill((-5, 1, -11), (4, 3, -6), 'minecraft:oak_planks'), fill((-4, 0, -10), (3, 3, -7), 'air'), fill((-4, -1, -10), (3, -1, -7), 'minecraft:spruce_planks'),
         *(fill((x, 0, z), (x, 3, z), 'minecraft:spruce_log') for x in (-5, 4) for z in (-11, -6)),
         *(fill((-6, 4 + i, -12 + i), (5, 4 + i, -12 + i), 'minecraft:spruce_stairs[facing=south]') for i in range(4)), *(fill((-6, 4 + i, -5 - i), (5, 4 + i, -5 - i), 'minecraft:spruce_stairs[facing=north]') for i in range(4)),
         *(fill((x, 4 + i, -11 + i), (x, 4 + i, -6 - i), 'minecraft:oak_planks') for x in (-5, 4) for i in range(3)),
         put(0, 0, -6, 'minecraft:spruce_door[facing=south,half=lower]'), put(0, 1, -6, 'minecraft:spruce_door[facing=south,half=upper]'), fill((-3, 1, -6), (-2, 2, -6), 'minecraft:glass_pane[east=true,west=true]'), fill((2, 1, -6), (3, 2, -6), 'minecraft:glass_pane[east=true,west=true]'),
         put(-1, 3, -8, 'minecraft:lantern[hanging=true]'), put(-1, 0, -5, 'minecraft:oak_fence'), put(-1, 1, -5, 'minecraft:lantern'), put(1, 0, -5, 'minecraft:potted_oxeye_daisy'),
         # the field, with its fence
         fill((-13, -1, 1), (-6, -1, 5), 'minecraft:farmland[moisture=7]'), fill((-13, -1, 3), (-6, -1, 3), 'minecraft:water'), fill((-14, 0, 0), (-5, 0, 0), 'minecraft:oak_fence[east=true,west=true]'), fill((-14, 0, 0), (-14, 0, 6), 'minecraft:oak_fence[north=true,south=true]'),
         *(put(x, 0, z, f'minecraft:wheat[age={2 + (x * 3 + z * 5) % 4}]') for x in range(-13, -5) for z in (1, 2, 4, 5)),
         *(put(x, 0, z, 'minecraft:short_grass') for x, z in ((13, 4), (-3, 9), (-2, 10), (8, 10), (2, 12), (11, 0), (-9, 9), (13, 7))), *(put(x, 0, z, b) for x, z, b in ((4, 8, 'minecraft:poppy'), (-4, 9, 'minecraft:oxeye_daisy'), (9, 8, 'minecraft:cornflower'))),
         f'{OW}kill @e[type=item]', *more]
    return [(-early + .0004 * i, s) for i, s in enumerate(c)]


F = Film('ho_uses', at=HOME, music='grove_grown_thick', light='low')
F.player('traveler', light=5)
F.glider('flyer', light=6)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
HAND = lambda i: dict(traveler=dict(mainhand=i))
DAY = dict(key=[60, 35], sun=[1.5, 1.3, 1.05], fill=.45, exposure=1.3)
LEFT = dict(DAY, key=[-35, 38], fill=.6)
DUSK = dict(key=[50, 35], sun=[1.0, .85, .85], fill=.6, exposure=1.25)
SOFT = dict(key=[60, 30], fill=.5, exposure=1.25)
SLOW = lambda v: f'attributes:[{{id:"minecraft:generic.movement_speed",base:{v}d}}]'
VEIN = [(3, -2, 3), (4, -2, 3), (4, -2, 4), (3, -2, 4), (3, -3, 3)]
ORE = [put(*p, 'minecraft:diamond_ore') for p in VEIN]
MOLE = E + 'shardmole'

F.room('shard', 4, eye=[(0, 1.9, 1.0, 5.0), (4, 1.5, .9, 4.6)], look=[0, .6, 2.6], fov=55, light=DAY, wear=HAND('minecraft:amethyst_shard'), cast=[('mole', MOLE, [.9, 2.8], 90)], walk=dict(traveler=[(0, -1.9, 2.3), (1.2, -.7, 2.6)]), aim=dict(traveler=[(0, 'mole')]),
       does=[*farm(1.2, 6000, *ORE), (-1, 'traveler', 'crouch', dict(on=True)), (1.7, 'traveler', 'swing'), (1.8, 'traveler', 'give', 'mole'), (2.6, 'traveler', 'hold', dict(slot='mainhand', item='minecraft:air'))], title='Take a Shardmole home', text='Give it an Amethyst Shard, and it looks for ore.', **OVER)
F.room('point', 6, eye=[(0, 3.6, 1.2, 6.9), (6, 3.9, 1.1, 6.3)], look=[(0, 1.4, .6, 2.6), (6, 2.6, .5, 2.8)], fov=44, light=DAY, preroll=4, wear=HAND('minecraft:iron_pickaxe'), cast=[('mole', MOLE, [-.6, 2.6], 270)], walk=dict(traveler=[(0, -.6, 1.2), (1, -.2, 1.3), (2.6, 1.7, 1.5)]), aim=dict(traveler=[(0, 'mole'), (1.2, [1.5, .3, 3]), (2.6, [3, .2, 3])]),
       does=[*farm(4, 6000, *ORE), (-3.75, 'traveler', 'hold', dict(slot='mainhand', item='minecraft:amethyst_shard')), (-3.6, 'traveler', 'give', 'mole')], text='It stops over buried ore, points at it and digs in.', **OVER)
F.room('dig', 4, after='point', eye=[(0, 6, 2.5, 6.2), (4, 5.6, 2.4, 5.7)], look=[3, -.2, 3], fov=58, light=DAY, wear=HAND('minecraft:iron_pickaxe'), walk=dict(traveler=[(0, 2.4, 4.6)]), aim=dict(traveler=[(0, [4, -.6, 4])]),
       does=[(t, 'traveler', 'swing') for t in (.2, .5, 1.1, 1.4, 2.0, 2.3)] + [(.8, 'traveler', 'mine', there(3, -1, 4)), (1.7, 'traveler', 'mine', there(4, -1, 4)), (2.6, 'traveler', 'mine', there(4, -1, 3)), *((t, put(x, -1, z, 'minecraft:light[level=13]')) for t, x, z in ((.9, 3, 4), (1.8, 4, 4), (2.7, 4, 3)))], text='Diamonds, right under it.', **OVER)
F.room('moths', 5, eye=[(0, -5.6, 1.7, 7.4), (5, -6.2, 1.5, 6.7)], look=[-9.4, .5, 2.6], fov=58, light=DUSK, preroll=3, cast=[(f'moth{i}', E + 'chorus_moth', [-11.5 + i * 1.3, 1.3 + i % 3, 1.5 + i * 1.7 % 4], 40 * i) for i in range(5)],
       does=[*farm(3, 12560), (-2.6, 'traveler', 'setting', dict(name='mothCropRest', value=20)), (-2.6, 'traveler', 'setting', dict(name='mothCropChance', value=1)), *((-2.5, f'moth{i}', 'begin', dict(goal='SettleGoal')) for i in range(5))],
       title='Chorus Moths', text='At night they settle on crops and make them grow.', **OVER)
HIVE = [put(7, 0, 3, 'minecraft:barrel[facing=up]'), put(7, 1, 3, E + 'chorus_hive'), fill((9, -1, 2), (12, -1, 2), 'minecraft:water'), *(fill((x, 0, 3), (x, 2, 3), 'minecraft:sugar_cane') for x in (9, 10, 11, 12))]
OF_HIVE = f'Hive:{pos(7, 1, 3)}L,HiveCrafted:1b,HiveDim:"minecraft:overworld"'
F.room('hive', 5, eye=[(0, 7.4, 1.7, 7.4), (5, 7.8, 1.6, 6.8)], look=[8.7, .9, 3], fov=58, light=DAY, preroll=5, cast=[(f'cr{i}', E + 'chorus_crawler', at, 180, OF_HIVE) for i, at in enumerate(([9.2, 4.4], [10.8, 4.4]))],
       does=[*farm(5, 6000, *HIVE), *((t, dict(do='summon', tag=f'full{i}', type=E + 'chorus_crawler', at=[x, 0, z], yaw=80, nbt=OF_HIVE + ',Cut:{id:"minecraft:sugar_cane",count:2}')) for i, (t, x, z) in enumerate(((-.6, 11.2, 5.4), (1.2, 12.2, 5)))), *((-4.9, 'traveler', 'setting', dict(name=n, value=v)) for n, v in (('hiveCutTicks', 5), ('crawler.feedTicks', 60))), (-2.6, 'cr0', 'begin', dict(goal='FeedGoal')), (-1, 'cr1', 'begin', dict(goal='FeedGoal'))], title='A Chorus Hive', text='Its Chorus Crawlers cut Sugar Cane and carry it to the Barrel.', **OVER)
WALL = [fill((7, 0, -7), (12, 3, -7), 'minecraft:oxidized_copper'), fill((7, 0, -11), (12, 3, -8), 'minecraft:stone_bricks'), fill((7, 4, -11), (12, 4, -7), 'minecraft:oxidized_cut_copper_slab')]
F.room('rasp', 5, eye=[(0, 8, 1.9, -2.2), (5, 8.4, 1.9, -3)], look=[9.8, 1.6, -7], fov=58, light=DAY, preroll=5, cast=[('rasp', E + 'rasp', [9, 1.3, -6.19], 180, f'Friend:{friend()},Face:3')], walk=dict(traveler=[(0, 11.3, -5.2)]), aim=dict(traveler=[(0, 'rasp')]),
       does=[*farm(5, 6000, *WALL), (-4.9, 'traveler', 'setting', dict(name='raspScrapeTicks', value=24)), (-4.9, 'traveler', 'setting', dict(name='raspScuteTicks', value=0))], title='A Rasp', text='One that is your friend scrapes tarnished copper clean.', **OVER)
LIFT = [put(8, 4, -1, 'minecraft:barrel[facing=up]'), *(fill((x, 0, -1), (x, 3, -1), 'minecraft:oak_fence') for x in (6, 10)), fill((6, 4, -2), (10, 4, 0), 'minecraft:spruce_slab[type=top]'), put(8, 4, -1, 'minecraft:barrel[facing=up]'), *(put(8, y, -1, E + 'void_tendril') for y in (3, 2, 1, 0))]
F.room('lift', 5, eye=[(0, 6.4, 1.5, 3.4), (5, 6.4, 1.8, 3)], look=[(0, 8.3, 1.6, -1), (5, 8.3, 2.1, -1)], fov=62, light=DAY, walk=dict(traveler=[(0, 9.6, .3)]), aim=dict(traveler=[(0, [8, .8, -1]), (2, [8, .8, -1]), (3, [8, 3, -1])]), wear=HAND('minecraft:pumpkin'),
       does=[*farm(1.2, 6000, *LIFT), *(e for i, item in enumerate(('minecraft:pumpkin', 'minecraft:melon', 'minecraft:apple', 'minecraft:hay_block', 'minecraft:pumpkin', 'minecraft:melon')) for t in (.1 + i * .65,)
             for e in ((t - .1, 'traveler', 'swing'), (t, f'{OW}summon item {HOME[0] + 8.7} {HOME[1] + .5} {HOME[2] - .1} {{Item:{{id:"{item}",count:1}},Motion:[-.05d,.06d,-.08d],PickupDelay:100s}}')))], title='Void Tendrils', text='Hung under a Barrel, they lift items up into it.', **OVER)
SHED = [fill((-12, 0, -9), (-7, 3, -9), 'minecraft:oak_planks'), fill((-12, 0, -9), (-12, 3, -9), 'minecraft:spruce_log'), fill((-7, 0, -9), (-7, 3, -9), 'minecraft:spruce_log'), fill((-12, 0, -13), (-7, 3, -13), 'minecraft:stone_bricks'), fill((-10, 1, -9), (-9, 2, -9), 'minecraft:glass')]
F.room('blast', 3.5, eye=[(0, -6.4, 1.9, -1.9), (3.5, -6.8, 1.9, -2.2)], look=[-9.8, 1.3, -8], fov=62, light=LEFT, preroll=1.2, cast=[('still', E + 'stilled', [-12.8, -7], 240, 'Free:1b,Worn:0b,Settled:1b,HomeDimension:"minecraft:overworld"'), ('boom', 'minecraft:creeper', [-9.5, -7.6], 0, 'ignited:1b,Fuse:52s,ExplosionRadius:2b')],
       walk=dict(traveler=[(0, -8.6, -5.6), (.4, -8.7, -5.2), (1.7, -12.4, -3)]), aim=dict(traveler=[(0, 'boom'), (.3, 'boom'), (.6, [-16, 1.4, -2]), (1.5, [-16, 1.4, -2]), (2, [-9, 1.4, -8])]), wear=SW,
       does=[*farm(1.2, 6000, *SHED), (-1.1, 'traveler', 'setting', dict(name='stilledBlastDelay', value=10)), (-1.1, 'traveler', 'setting', dict(name='stilledBlastRest', value=0))], title='A freed Stilled', text='Let it off its Lead by your house. Then a Creeper comes.', **OVER)
# later: the ground is whole again, and of the wall these are still out, the lowest first
OUT = [(-9, 0), (-10, 1), (-9, 1), (-10, 2), (-9, 2)]
MENDS = 'Mends:[' + ','.join(f'{{At:[I;{HOME[0] + x},{HOME[1] + y},{HOME[2] - 9}],State:{{Name:"minecraft:oak_planks"}},Tries:0}}' for x, y in OUT) + ']'
F.room('mend', 6, eye=[(0, -6.6, 1.9, -5.4), (6, -7, 1.8, -5.2)], look=[-9.9, 1.2, -7.9], fov=60, light=LEFT, preroll=3.6, wear=SW, cast=[('still', E + 'stilled', [-9.6, -7.3], 180, 'Free:1b,Worn:0b,Settled:1b,HomeDimension:"minecraft:overworld",' + f'Home:[I;{HOME[0] - 10},{HOME[1]},{HOME[2] - 7}],' + MENDS)],
       walk=dict(traveler=[(0, -12.8, -5.4)]), aim=dict(traveler=[(0, [-9.5, 1.4, -8.5])]), does=[*farm(3.6, 6000, *SHED, *(put(x, y, -9, 'air') for x, y in OUT)), (-3.5, 'traveler', 'setting', dict(name='stilledBlastRest', value=0))], text='What a Creeper blew out, it builds up again.', **OVER)
ZOMBIE = lambda t, i, x, z: (t, dict(do='summon', tag=f'z{i}', type='minecraft:zombie', at=[x, 0, z], yaw=180, floor=1, nbt='CanPickUpLoot:0b'))
F.room('chime', 5, eye=[(0, 2.9, 1.7, -4.4), (5, 2.5, 1.7, -4)], look=[(0, -.4, .9, 1.5), (5, -.6, .9, 2.5)], fov=62, light=DUSK, preroll=1.6, cast=[('chime', E + 'chime_crawler', [1.2, -1.8], 0, f'Tuned:1b,Place:{pos(1, 0, -2)}L,PlaceIn:"minecraft:overworld",' + SLOW(0))], walk=dict(traveler=[(0, -1.5, -3), (2.6, -1.3, -2.2)]), aim=dict(traveler=[(0, 'chime'), (1.6, 'chime'), (2.1, [-2, 1, 9])]), wear=SW,
       does=[*farm(1.6, 12560), *(ZOMBIE(.6, i, x, z) for i, (x, z) in enumerate(((-3.5, 9), (-1, 11), (2, 10))))], title='A tuned Chime Crawler', text='Tuned with an Amethyst Shard, it rings at monsters and they glow.', **OVER)
F.room('shell', 5, at=GROVE, eye=[(0, -2.4, 1.3, -3.4), (5, -2, 1.2, -3)], look=[.1, .8, -.6], fov=46, light=SOFT, cast=[('bare', E + 'shellless_shulker', [.6, .6], 160, 'KeeperCrew:1b,' + SLOW(0))], walk=dict(traveler=[(0, .8, -3), (1, .5, -1.7)]), aim=dict(traveler=[(0, 'bare')]), wear=HAND('minecraft:shulker_shell'),
       does=[(1.4, 'traveler', 'swing'), (1.5, 'traveler', 'give', 'bare')], title='A spare Shulker Shell', text='Give it to a Shellless Shulker, and it is a Shulker again.')
WAY = [(-1, 8.5, 7, 1), (0, 6, 5.4, .7), (.8, 4.4, 4, .4), (1.6, 2.2, 2.2, .2), (2.1, .6, 1.3, 0)]


def way(t):
    a, b = next((a, b) for a, b in zip(WAY, WAY[1:]) if a[0] <= t <= b[0]); k = (t - a[0]) / (b[0] - a[0])
    return [p + (q - p) * k for p, q in zip(a[1:], b[1:])]


F.room('bottle', 5, at=WASTE, eye=[(0, 2.2, .9, -4.6), (1.8, 1.7, 1, -4.1), (5, .5, 1.4, -2.7)], look=[(0, 2.4, 2.8, 0), (1.8, 1.2, 1.9, 0), (5, -.2, 1.4, 0)], fov=64, light=SOFT, cast=[('dark', E + 'wyrm_shadow', [9, 8, 1], 90, 'NoAI:1b')], walk=dict(traveler=[(0, -.8, 0), (1, -.5, 0)]), aim=dict(traveler=[(0, 'dark'), (.8, [4.5, 5, .4]), (1.6, [2.6, 2.8, .2]), (2.1, [2, 1.8, 0]), (3.2, [2, 1.2, -2.5])]), wear=HAND('minecraft:glass_bottle'),
       does=[*((t, f'{END}tp @e[tag=dark] {WASTE[0] + .5 + p[0]:.2f} {WASTE[1] + p[1]:.2f} {WASTE[2] + .5 + p[2]:.2f} 90 {40 if t < 1.6 else 25}') for i in range(-18, 42) for t in (i * .05,) for p in (way(t),)), (2.0, 'traveler', 'swing'), (2.1, 'traveler', 'give', 'dark')], title='Bottle a Wyrm Shadow', text='Meet its dive with a Glass Bottle to get a Potion of Invisibility.')
F.room('lead', 4, eye=[(0, 2.6, 1.6, 9.4), (4, 4, 1.7, 9)], look=[(0, -2.2, 2.5, 3.6), (4, 1, 2.5, 3.6)], fov=64, light=DAY, preroll=4, cast=[(f'moon{i}', E + 'moonfish', [-6 + i, 2.6 + i % 2, 3 + i], 270) for i in range(3)], wear=HAND('minecraft:lead'), walk=dict(traveler=[(0, -2, 4), (4, 2.4, 4)]), aim=dict(traveler=[(0, [9, 1.6, 4])]),
       does=[*farm(4), *((-3 + i * .2, 'traveler', 'give', f'moon{i}') for i in range(3)), *((-2.9 + i * .2, 'traveler', 'hold', dict(slot='mainhand', item='minecraft:lead')) for i in range(3))], title='Moonfish on a Lead', text='Lead three of them home and let them go in one place.', **OVER)
F.room('launch', 5, eye=[(0, 4.6, 1.8, 9), (5, 4.2, 2.2, 9.4)], look=[(0, 1, 3.6, 0), (2, 0, 4.6, 0), (5, -1.8, 7.8, 0)], fov=50, light=DAY, preroll=2, cast=F.school('moon', E + 'moonfish', 3, [0, 4.6, 1], [0, 5, .8], HOME, radius=2, gap=1.1), walk=dict(traveler=[(0, 13, 13)]), fly=dict(flyer=[(-1, 5.5, 2.4, 6.5), (0, 4.4, 2.5, 4.9), (1.6, 1, 3.9, 1.8), (3, -1, 6, 1), (5, -2.4, 8.8, .2), (6, -3.2, 10, 0)]),
       does=[*farm(2)], text='Now they carry you up whenever you glide through them.', **OVER)
