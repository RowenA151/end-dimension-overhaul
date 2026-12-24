"""Fallen Spire, the End Wastes' trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls fallen_spire", the third).
chamber to vault are one real trial: draft and take them together."""
from studio import Film, LOOKS

IN = dict(LOOKS['halls'], fill=.45, exposure=1.25, saturation=.9)
ROOM = dict(IN, sky=[.15, .17, .21], ground=[.1, .11, .13], fill=.5, exposure=1.3)
OUT = dict(lamp=[.42, .32, .24], glow=1.0, bloom=.18, sun=[1.2, .88, .66])
CORE, VAULT, CRACKED = (12395, 48, 9328), (12395, 48, 9317), (12384, 48, 9368)
F = Film('dg_fallen_spire', at=list(CORE), music='wastes_far_shore', light='low')
F.player('traveler', light=9)
IRON = dict(head='minecraft:iron_helmet', chest='minecraft:iron_chestplate', legs='minecraft:iron_leggings', feet='minecraft:iron_boots')
SW = dict(traveler=dict(IRON, mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
BARE = dict(traveler=IRON)


def end(t, command):
    return (t, 'execute in minecraft:the_end run ' + command)


def wave(n, due=0, t=-1.1):
    """The trial goes straight to its wave {n} (0 the first); {due} -1: that wave has just been beaten."""
    return end(t, 'data merge block %d %d %d {wave:%d,nextWaveAt:%dL,mobs:[],arrivals:[]}' % (*CORE, n, due))


# ---- the land and the way in
F.room('court', 5, at=[12395, 63, 9390], eye=[(0, -13, 5, 12), (5, -11, 4.4, 10.5)], look=[-.4, .7, -.4], fov=54, light=OUT,
       walk=dict(traveler=[(0, -6, 5.8), (5, -4.2, .4)]), wear=SW, title='Fallen Spire', text='In the End Wastes. Look for a broken purpur arch.')
F.room('down', 4, at=[12395, 63, 9390], eye=[(0, -5.6, 5.2, -13), (4, -5, 4.6, -12.2)], look=[-.6, -1, -6.6], fov=56, light=OUT,
       walk=dict(traveler=[(0, 0, 0, -2.2), (1, 0, 0, -4.4), (1.9, -1.8, -.6, -5.6), (4, -2, -3, -9.6)]), wear=SW, text='Behind the arch, a stair winds down into the ground.')
# ---- the rooms
F.room('work', 5, at=[12395, 48, 9347], eye=[(0, -3.3, 3, -4), (5, -3, 2.8, -3.6)], look=[(0, 2.4, 1.1, -.9), (1.2, 2.4, 1.1, -.9), (5, .6, 1.1, 1.4)], fov=70, light=ROOM,
       title='The foot of a tower', text='Half a stair, broken pillars and a round window.')
F.room('store', 4.5, at=[12387, 48, 9366], eye=[(0, 2.1, 2.2, 2.2), (4.5, 1.5, 2, 1.9)], look=[-2.6, .7, 1.1], light=IN,
       walk=dict(traveler=[(0, -.6, -.2), (1, -1.5, .5)]), aim=dict(traveler=[(0, [-3, .6, 2])]), wear=BARE,
       does=[(1.6, 'traveler', 'touch', CRACKED)],
       title='Cracked Vault', text='Its lock is broken. It opens by hand, once for each visitor.')
F.room('den', 4, at=[12413, 48, 9328], eye=[(0, -3.2, 2.3, 1.5), (4, -3, 2.4, 1.8)], look=[-.7, 2.4, 3.6], fov=52, light=dict(ROOM, sky=[.24, .27, .33], ground=[.18, .19, .23], fill=.8, exposure=1.25),
       does=[end(-1, 'summon minecraft:shulker 12412.5 50 9332.5 {NoAI:1b,AttachFace:3b}'), *(end(t, 'data merge entity @e[type=minecraft:shulker,limit=1,x=12412,y=50,z=9332,distance=..3] {Peek:%db}' % p) for t, p in ((.8, 30), (2, 100)))],
       title='The den', text='A Shulker still lives in the wall.')
# ---- the trial. The stage clears away the creatures at every cut, so each cut is a wave beaten: wake, wave and last are the three.
F.room('chamber', 4, eye=[(0, -8, 3, -2), (4, -7, 2.7, -1.5)], look=[0, .5, .3], light=ROOM,
       does=[(-1, 'traveler', 'ready', CORE)],
       title='The Trial Core', text='The floor round it is cracked from side to side.')
F.room('wake', 6, eye=[(0, 3.9, 2.6, 3), (6, 3.3, 2.3, 2.5)], look=[-.6, 1.1, .3], light=IN, walk=dict(traveler=[(0, -.6, 2.4), (.8, -.3, 1.6)]), aim=dict(traveler=[(0, [0, .8, 0])]), wear=BARE,
       does=[(1.2, 'traveler', 'touch', CORE)], text='Touch it and three waves come. Shellless Shulkers are first.')
F.room('wave', 6, eye=[(0, 5, 3, 7), (6, 4.2, 2.7, 5.8)], look=[0, 1, .6], light=IN, walk=dict(traveler=[(0, 0, 2.6), (3, -.4, 2.2), (4, -.2, 1.9), (4.5, -.2, 1.9), (5.2, -.9, 3.6), (6, -.9, 3.8)]), aim=dict(traveler=[(0, [0, 1.6, -5])]), wear=SW,
       does=[wave(1, t=-1.9), (2, 'traveler', 'use', dict(off=1)), (3.3, 'traveler', 'stop'),
             end(3.3, 'execute positioned %d %d %d run tag @e[type=endoverhaul:stilled,sort=nearest,limit=1] add foe' % CORE), (4.1, 'traveler', 'attack', 'foe', 'right')], preroll=2, title='The second wave', text='The Stilled. Step aside when they swing.')
F.room('last', 7, eye=[(0, 5.8, 3, 1.8), (7, 5.2, 2.8, 1.2)], look=[-2.2, 1.4, -4], light=IN, walk=dict(traveler=[(0, -3, -2), (2, -2.4, -4), (4, 0, -5), (5.5, 1, -4.2), (7, 1, -3)]), wear=SW,
       does=[wave(2, t=-3.3), end(-.6, 'data merge block %d %d %d {arrivals:[]}' % CORE)],  # nobody else to wait for: the ceiling lets go sooner
       preroll=3.4, title='The last wave', text='A Shellward leads it, and loose blocks fall from the ceiling.')
F.room('vault', 5, eye=[(0, 3, 2.3, -6), (5, 2.5, 2.1, -6.8)], look=[0, .9, -10.4], light=IN, walk=dict(traveler=[(0, -1.6, -8.2), (.9, -1.2, -9.6)]), aim=dict(traveler=[(0, [0, .8, -11])]), wear=BARE,
       does=[wave(2, -1), (-.8, 'traveler', 'ready', VAULT), (1.4, 'traveler', 'touch', VAULT)], title='Trial Vault', text='Beat all three waves and it opens for you.')
