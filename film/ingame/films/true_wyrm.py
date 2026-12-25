"""The True Wyrm: it comes for a light, attacks, is boarded, rolls, dies and leaves the Wyrm Star. All of it is the game's own (boss/TrueWyrm); the film picks which act comes when, and
stands its player on the Wyrm's back (back=, src/director OnBack). A small island is built for it in open sky. Seed 20261214."""
from studio import Film, LOOKS
from eco_sky import OVER
E = 'endoverhaul:'
X, Y, Z = OVER
F = Film('true_wyrm', at=OVER, music='boss_true_wyrm', light=dict(LOOKS['low'], exposure=.95), gametime=40000, wait=70)
F.player('traveler', light=6)
F.lifted('rider', light=6)
GEAR = dict(mainhand='minecraft:diamond_sword', chest='minecraft:diamond_chestplate', legs='minecraft:diamond_leggings', feet='minecraft:diamond_boots')
WEAR = dict(traveler=GEAR, rider=GEAR)
AWAY = dict(traveler=[(0, 0, 0, -3)])
UP = dict(AWAY, rider=[(0, 0, 0, 0)])  # back= says where on the Wyrm


def island(run, *more):
    """End Stone in the open sky, a disc 17 across, two thick."""
    out = [(.04 - run, f'execute in minecraft:the_end run fill {X - 9} {Y} {Z - 9} {X + 9} {Y + 3} {Z + 9} minecraft:air')]
    for r, dy in ((8, -1), (6, -2), (4, -3)):
        for dz in range(-r, r + 1):
            w = int((r * r + r - dz * dz) ** .5)
            out.append((.05 - run, f'execute in minecraft:the_end run fill {X - w} {Y + dy} {Z + dz} {X + w} {Y + dy} {Z + dz} minecraft:end_stone'))
    return out + [(.06 - run, f'execute in minecraft:the_end run setblock {X + x} {Y + y} {Z + z} {b}') for x, y, z, b in more]


def wyrm(at, yaw, light=None, stars=3, nbt='', **box):
    n = f'HomeX:{X}.5d,HomeY:{Y}.0d,HomeZ:{Z}.5d,FootingX:{X}.5d,FootingY:{Y}.0d,FootingZ:{Z}.5d' + ''.join(f',Star{i}:{1 if i < stars else 0}.0d' for i in range(3))
    if light: n += ',' + ','.join(f'Light{a}:{c + v + .5 * (a != "Y")}d' for a, c, v in zip('XYZ', OVER, light))
    return ('wyrm', E + 'true_wyrm', at, yaw, n + nbt, dict(dict(wide=16, high=12), **box))


# whom it goes for: nobody sees them, they stand where the player does
FOE = lambda x=0, z=0: ('foe', 'minecraft:husk', [x, 0, z], 0, 'NoAI:1b,Invulnerable:1b,Silent:1b,PersistenceRequired:1b,active_effects:[{id:"minecraft:invisibility",amplifier:0b,duration:9999,show_particles:0b}]')
HUNT = lambda t: (t, 'wyrm', 'hunt', 'foe')
TAKE = lambda t, act: (t, dict(do='call', tag='wyrm', what='take', args=[act]))
ON = lambda run, *keys: dict(rider=[[-run - 1, *keys[0][1:]], *map(list, keys), [30, *keys[-1][1:]]])

F.room('arrive', 8, eye=[(0, -13, 5, -19), (8, -15, 7, -21)], look=[(0, 2, 4, 2), (8, 1, 7, 2)], fov=70, preroll=5, builds=1, walk=dict(traveler=[(0, -2, 0, -2)]), aim=dict(traveler=[(0, [3, 1, 3])]), wear=WEAR, far=16,
       cast=[('light', 'minecraft:end_crystal', [3, 1, 3], 0, 'ShowBottom:0b'), wyrm([58, -62, 0], 90, light=[3, 1, 3])], does=island(5, (3, 0, 3, 'minecraft:obsidian')), title='The True Wyrm', text='A light and a horn call it.')
F.shot('swims', 5, ['wyrm'], 'full', start=40, up=12, fill=.7, preroll=6, follow=2, push=.1, walk=AWAY, cast=[wyrm([40, 6, 0], 0, wide=26, high=16)], does=island(6), builds=1, text='Eighty blocks, and it never lands.')
F.room('rush', 4, eye=[(0, 4, 2, 9), (4, 4.5, 2, 8.5)], look=[(0, 0, 3.2, -6), (4, -.6, 3.4, -4)], fov=78, preroll=1.6, builds=1, walk=dict(traveler=[(0, 0, 0, 2), (.9, 0, 0, 2), (1.6, -5, 0, 2)]), aim=dict(traveler=[(0, [0, 3, -20])]), wear=WEAR, far=16,
       cast=[wyrm([0, 6, -44], 0), FOE(0, 2)], does=island(1.6) + [HUNT(-1.3), (-1.2, dict(do='call', tag='wyrm', what='begin', args=[3, 'roar']))], text='Out of its line, and its back goes by.')
F.shot('ride', 7, ['rider'], 'wide', start=150, up=22, preroll=6, builds=1, fill=.12, walk=UP, carried=dict(rider=[(0, 7)]), back=ON(6, (0, 26, 0), (2.5, 21, 0), (7, 20.5, 0)), wear=WEAR, far=16, cast=[wyrm([40, 6, 0], 0)],
       does=island(6) + [(3.2, 'rider', 'attack', 'wyrm', 'slam'), (4.4, 'rider', 'attack', 'wyrm', 'right'), (5.4, 'rider', 'attack', 'wyrm', 'left')], text='Climb on, and put out its three stars.')
F.shot('roll', 6, ['rider'], 'wide', start=120, up=10, preroll=6, builds=1, fill=.1, walk=UP, carried=dict(rider=[(0, 6)]), back=ON(6, (0, 26, 0)), wear=WEAR, far=16, cast=[wyrm([40, 6, 0], 0)],
       does=island(6) + [(0, dict(do='call', tag='wyrm', what='begin', args=[12, 'rattle'])), (.7, 'rider', 'crouch', dict(on=1)), (4.6, 'rider', 'crouch', dict(on=0))], text='When its scales rattle, sneak to hold on.')
F.room('breath', 5, eye=[(0, -6, 2.2, -5), (5, -6.5, 2.6, -5.5)], look=[(0, 6, 4, 6), (5, 2, 4, 8)], fov=80, preroll=3, builds=1, walk=dict(traveler=[(0, 0, 0, 0), (1.4, 0, 0, 0), (3.6, 5, 0, 5)]), aim=dict(traveler=[(0, 'wyrm')]), wear=WEAR, far=16,
       cast=[wyrm([24, 6, 0], 0), FOE()], does=island(3) + [HUNT(-2.7), TAKE(-1.2, 7)], text='It draws in air before it breathes.')
F.shot('death', 7, ['wyrm'], 'full', start=50, up=0, preroll=4, follow=2, light=dict(haze=.002, key=[80, 35], contrast=.3), walk=AWAY, cast=[wyrm([40, 6, 0], 0, stars=0, wide=26, high=18)], does=island(4) + [(0, 'execute in minecraft:the_end run damage @e[type=endoverhaul:true_wyrm,limit=1] 9999 minecraft:generic_kill')], builds=1)
F.shot('star', 6, ['rider'], 'wide', start=30, up=4, fill=.3, builds=1, carried=dict(rider=[(0, 6)]), walk=dict(traveler=[(0, 0, 0, -30)], rider=[(-1, 2, 0, 0), (.4, 2, 0, 0), (2.6, 2.5, 4, .5), (6, 1, 5.5, 2)]), aim=dict(rider=[(0, [0, 1, 0]), (3, [-6, 8, 4])]), wear=dict(rider=dict(mainhand='minecraft:air', chest='minecraft:diamond_chestplate')),
       does=island(1.2, (0, 0, 0, E + 'wyrm_star')), title='The Wyrm Star', text='Near it, everyone can fly.')
