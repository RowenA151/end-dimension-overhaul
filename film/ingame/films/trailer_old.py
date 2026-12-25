"""The plain game's End, for the trailer's opening: the dragon, the egg, the empty islands, the way home (the film mod's own dimension endfilm:old_end, filmed without any light pack).
The podium is built as the game builds it once the dragon is dead; the crystals and their towers are the game's."""
import math
from studio import Film

DIM = 'endfilm:old_end'
RUN = f'execute in {DIM} run '
AT = [0, 61, 0]
PODIUM = [f'fill -5 61 -5 5 72 5 minecraft:air']
for x in range(-4, 5):
    for z in range(-4, 5):
        d = math.hypot(x, z)
        if d > 3.5: continue
        PODIUM += [f'setblock {x} 60 {z} minecraft:' + ('bedrock' if d <= 2.5 else 'end_stone'), f'setblock {x} 61 {z} minecraft:' + ('end_portal' if d <= 2.5 else 'bedrock')]
PODIUM += ['fill 0 61 0 0 64 0 minecraft:bedrock'] + [f'setblock {x} 63 {z} minecraft:wall_torch[facing={f}]' for x, z, f in ((1, 0, 'east'), (-1, 0, 'west'), (0, 1, 'south'), (0, -1, 'north'))]
SHUT = 'fill -2 61 -2 2 61 2 minecraft:air replace minecraft:end_portal'  # as long as the dragon lives

F = Film('trailer_old', at=AT, pack='none', setup=[f'execute in {DIM} run forceload add -64 -64 63 63'] + [RUN + c for c in PODIUM])
F.player('traveler')
F.lifted('leaper')
F.puppet('dragon', 'minecraft:ender_dragon')
SW = dict(mainhand='minecraft:diamond_sword', head='minecraft:diamond_helmet', chest='minecraft:diamond_chestplate', legs='minecraft:diamond_leggings', feet='minecraft:diamond_boots')
GEAR = dict(traveler=SW, leaper=SW)
WAY = lambda *k: [(t, x, y, z) for t, x, y, z in k]
ALL = dict(dim=DIM, light={}, wear=GEAR)
OPENED = [(-1.1, RUN + f'setblock {x} 61 {z} minecraft:end_portal') for x in range(-2, 3) for z in range(-2, 3) if 0 < math.hypot(x, z) <= 2.5]
F.room('land', 5, eye=[(0, 2.6, 3.4, 71), (5, 2, 3.8, 63)], look=[(0, 0, 9, 0), (5, 0, 10, 0)], fov=70, far=12, walk=dict(traveler=[(0, .6, 61), (5, 0, 51)], dragon=[(-3, -60, 34, -20), (0, -30, 26, 6), (1.6, -14, 21, 17), (3.2, 4, 18, 25), (5, 24, 20, 32), (7, 54, 30, 40)]),
       aim=dict(traveler=[(0, [0, 14, 0])], dragon=[(-3, [40, 18, 40]), (3, [90, 26, 52])]), off=dict(dragon=[(-3, 9)]), does=[(-1.1, RUN + SHUT)], **ALL)
F.room('fight', 4.5, eye=[(0, 10.4, 2.4, 11.6), (4.5, 9.6, 2.2, 10.8)], look=[(0, 0, 3.6, 0), (4.5, 0, 3.4, 0)], fov=66, walk=dict(traveler=[(0, 5.4, 7), (1, 4, 5.4), (4.5, 4.1, 5.5)], dragon=[(0, 0, 2.4, 0)]), aim=dict(traveler=[(0, [.6, 4, 1])], dragon=[(0, [30, 4, 40])]), off=dict(dragon=[(-3, 9)]),
       does=[(-1.1, RUN + SHUT), (1.4, 'traveler', 'attack', 'foe', 'down'), (2.5, 'traveler', 'attack', 'foe', 'right'), (3.6, 'traveler', 'attack', 'foe', 'right')], facts=dict(dragon=[(-1, 'DATA_PHASE', 6)]), cast=[('foe', 'minecraft:interaction', [2.4, 2, 3.4], 0, 'width:1f,height:2f')], **ALL)
F.room('death', 5, eye=[(0, 13, 1.4, 17), (5, 12.4, 1.4, 16)], look=[(0, 0, 9, 0), (5, 0, 11, 0)], fov=72, walk=dict(traveler=[(0, 7.6, 10)]), aim=dict(traveler=[(0, [0, 11, 0])]), preroll=5.5,
       cast=[('d', 'minecraft:ender_dragon', [0, 2, 0], 215, 'Health:0f')], does=[(-1.1, RUN + SHUT)], **ALL)
F.room('egg', 4, eye=[(0, 3.4, 4.8, 4.6), (4, 2.9, 4.7, 3.8)], look=[0, 3.6, 0], fov=56, walk=dict(traveler=[(0, -1.4, 0, -6.4), (1.6, -.4, 1, -3), (4, -.4, 1, -3)]), aim=dict(traveler=[(0, [0, 4.4, 0])]),
       does=[*OPENED, (-1, RUN + 'setblock 0 65 0 minecraft:dragon_egg')], **ALL)
F.room('home', 3, eye=[(0, -4.8, 3.6, 5.6), (3, -4.4, 3.4, 5)], look=[(0, .8, 1.2, .6), (3, .8, .8, 0)], fov=60, walk=dict(traveler=[(0, 4.8, 0, 3), (.9, 3.3, 1, 1.5), (1.3, 2.9, 1, 1.2), (1.6, 2.2, 1.5, 1), (1.9, 1.6, .2, .9), (1.95, 1.6, -150, .9)]), aim=dict(traveler=[(0, [0, 1, 0])]),
       does=[*OPENED, (-1, RUN + 'setblock 0 65 0 minecraft:air'), (1.9, RUN + 'playsound minecraft:block.portal.travel player @a 1 61 1 .25 1.2')], **ALL)
OUT = [1040, 62, 0]  # an island far out: nothing on it but the plant
F.room('empty', 4, at=OUT, eye=[(0, 27, 5, 71), (4, 28.4, 5.4, 69)], look=[(0, 90, -1, -30), (4, 92, -1, -30)], fov=62, far=14, walk=dict(traveler=[(0, 33, 62), (3, 40, 53), (4, 40.4, 52.6)]), aim=dict(traveler=[(0, [100, 0, -40])]), **ALL)
