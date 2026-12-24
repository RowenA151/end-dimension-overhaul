"""The Duskcap Forest: glowing caps, a Spore Puff, two ways to bounce, the Elder's urn, a Brewer's bud, a grown cap, and the dark once the dragon is dead (seed 20261214)."""
from studio import Film
F = Film('pl_duskcap', at=[3622, 59, 2193], music='duskcap_under_the_caps', light='low', wait=25)
F.player('traveler', light=7)
F.glider('flyer', light=7)
END = 'execute in minecraft:the_end run '
E = 'endoverhaul:'
SWORD = dict(traveler=dict(mainhand='minecraft:iron_sword'))
OPEN = dict(key=[60, 26], fill=.5)


def lights(t, on, step=0.0):
    """Every cap and sprout of the forest lit or dim, from the top down, {step} seconds a slice."""
    new, old = ('true', 'false') if on else ('false', 'true')
    out = []
    for x0, x1, high, low in ((3530, 3595, 107, 5), (3596, 3680, 97, 3)):
        for y in range(high, 55, -low):
            box = f'{x0} {max(56, y - low + 1)} 2144 {x1} {y} 2240'
            when = t + (high - y) / low * step * low / 3
            out.append((when, END + f'fill {box} {E}duskcap[lit={new}] replace {E}duskcap[lit={old}]'))
            out += [(when, END + f'fill {box} {E}duskcap_sprouts[lit={new},sprouts={n}] replace {E}duskcap_sprouts[lit={old},sprouts={n}]') for n in (1, 2, 3) if y < 66]
    return out


def thump(t, x, y, z, n=26):
    """What a landing on a lit cap does in the game: spores knocked loose and the cap's own fall sound."""
    at = f'{x} {y} {z}'
    return [(t, END + f'particle {E}drift_mote{{color:[.85,.76,1.0,1.0]}} {x} {y + .15} {z} .7 .1 .7 .05 {n} force'), (t, END + f'playsound {E}block.duskcap.fall block @a {at} 1 .85')]


F.room('forest', 3.8, at=[3622, 59, 2193], eye=[(0, -47, 16, 39), (5, -43, 15, 35)], look=[26, 14, 9], fov=52, does=lights(-1.1, True),
       title='Duskcap Forest', text='Giant mushrooms that glow while a dragon lives here.')

PUFF = (3622, 59, 2193)
UP = [(1.6, 0, 0, 0), (1.75, .1, .5, .05), (1.95, .25, 1.9, .15), (2.6, .9, 7.1, .5), (2.8, 1.1, 8.4, .6), (3.05, 1.4, 8.9, .8), (3.4, 1.9, 8.5, 1), (5.4, 4.8, 5.2, 2.6)]
F.room('puff', 4.2, at=list(PUFF), eye=[(0, 4.4, 2.2, -3.4), (4.5, 5.6, 3, -4.6)], look=[(0, 0, 1.2, 0), (1.6, 0, 1.4, 0), (2.8, .7, 6.8, .3), (4.5, 2, 6.4, 1)], fov=56, light=OPEN,
       walk=dict(traveler=[(0, -3.8, -3), *UP]), off=dict(traveler=[(1.6, 6)]), aim=dict(traveler=[(0, [0, .6, 0]), (1.6, [6, 1, 5]), (2.6, [20, 9, 12])]), wear=SWORD,
       does=lights(-1.15, True) + [(-1.1, END + 'setblock 3622 59 2193 endoverhaul:spore_puff'), (1.55, END + 'setblock 3622 59 2193 endoverhaul:spore_puff[charged=false]'), (1.55, END + 'particle minecraft:end_rod 3622.5 59.4 2193.5 .3 .3 .3 .05 14 force'),
             (1.55, END + 'playsound endoverhaul:block.spore_puff.burst block @a 3622 59 2193 1 1')], title='Spore Puff', text='Walk into one and it lifts you, then lets you down softly.')

CAP = [3638, 83, 2218]
h1, t1 = F.hop(.7, (6.5, 6.2, 0), (0, 0, 0), 1.1)
h2, t2 = F.hop(t1, (0, 0, 0), (-7.5, -1, .3), 5.2)
h3, t3 = F.hop(t2, (-7.5, -1, .3), (-14, -1, .5), 3.6)
F.room('bounce', 4.2, at=CAP, eye=[(0, 2, 4.2, 10.5), (4.3, -6, 4, 10)], look=[(0, 5, 5, 0), (1.7, 0, 1.6, 0), (3, -5, 2.6, 0), (4.3, -8.6, 1.8, 0)], fov=58, light=OPEN,
       walk=dict(traveler=[(0, 10.5, 7, 0), (.35, 8.6, 6.6, 0), *h1, *h2, *h3]), off=dict(traveler=[(.7, t3)]), aim=dict(traveler=[(0, [-60, 0, 0])]), wear=SWORD,
       does=lights(-1.1, True) + thump(t1, 3638.5, 83, 2218.5, 34) + thump(t2, 3631, 82, 2218.8), title='Bouncy caps', text='Land on a glowing cap and it throws you up. The fall never hurts.')

HIT = [3625, 85, 2199]
F.room('glide', 3.4, at=HIT, eye=[(0, -6.5, 5, -6), (1.4, -7, 4, 3), (3.6, -7, 7, 15)], look=[(0, 0, 7.4, -15), (.8, 0, 3.8, -7), (1.4, 0, 1.6, 0), (2.1, .4, 6, 7), (3.6, 1, 8.6, 21)], fov=54, light=OPEN,
       fly=dict(flyer=[(-1, 0, 15, -33), (0, 0, 9.2, -19.5), (.8, 0, 4.4, -8.4), (1.4, 0, .5, 0), (1.4, 0, .5, 0), (1.7, .1, 4, 3.4), (2, .2, 6.7, 6.8), (2.4, .4, 8.8, 11.4), (3, .7, 9.8, 18.6), (3.6, 1, 9.4, 26.5), (4.6, 1.4, 7, 41)]),
       does=lights(-1.15, True) + thump(1.4, 3625.5, 85, 2199.5, 34), text='Glide into one and you fly on, higher than before.')

URN = (3655, 92, 2216)
STEW = '@e[type=item,distance=..6,nbt={Item:{id:"endoverhaul:duskcap_stew"}}]'
OTHERS = 'kill @e[type=item,distance=..6,nbt=!{Item:{id:"endoverhaul:duskcap_stew"}}]'
F.room('crown', 4, at=list(URN), eye=[(0, 3, 2.1, 3.3), (4.5, 2.6, 1.9, 2.8)], look=[(0, .2, .7, -.4)], fov=60, light=dict(key=[70, 26], fill=.45), walk=dict(traveler=[(0, 3.4, -5), (1.5, 1.3, -1.6)]), aim=dict(traveler=[(0, [0, .5, 0])]), wear=SWORD,
       does=lights(-1.15, True) + [(-1.1, END + 'setblock 3655 92 2216 minecraft:air'), (-1, END + f'setblock 3655 92 2216 {E}first_urn[facing=south]{{item:{{id:"{E}duskcap_stew",count:1}}}}'), (2.3, 'traveler', 'mine', URN),
             *[(t, END + f'execute positioned 3655 92 2216 run {c}') for t in (2.35, 2.45) for c in (OTHERS, f'tp {STEW} 3655.7 92.6 2216.8', f'execute as {STEW} run data merge entity @s {{PickupDelay:200s,Motion:[.01d,.2d,.02d]}}')]],
       title='The Elder Duskcap', text='The biggest in the forest. An urn waits on its crown.')

F.room('brewer', 4.2, at=[3631, 59, 2179], eye=[(0, 3.4, 1.7, 2.4), (5, 2.9, 1.5, 2)], look=[0, .7, 0], fov=54, light=OPEN, cast=[('brewer', E + 'end_brewer', [0, 0], -60)], walk=dict(traveler=[(0, -1.7, 1.3)]), aim=dict(traveler=[(0, 'brewer')]), wear=dict(traveler=dict(mainhand=E + 'duskcap_sprouts')),
       does=lights(-1.15, True) + [(-1.12, END + f'fill 3622 58 2170 3640 61 2188 air replace {E}spore_puff'), *[(-1, END + f'fill 3631 59 2178 3634 60 2182 air replace {E}duskcap_sprouts[lit=true,sprouts={n}]') for n in (1, 2, 3)], (.9, 'traveler', 'give', 'brewer'), (.9, 'traveler', 'swing'), (2.3, 'data merge entity @e[tag=brewer,limit=1] {BrewTicks:10}'), *[(2.85 + k / 20, END + f'execute positioned 3631 59 2179 run tp @e[type={E}end_brewer,tag=!film,distance=..6] 3632.7 59 2179.4 -40 0') for k in range(6)]], title='End Brewer', text='Feed it Duskcap Sprouts and it buds a baby.')

SPOT = (3608, 57, 2137)
F.room('grow', 3.4, at=list(SPOT), eye=[(0, 4.4, 1.7, 3.8), (1.2, 4.8, 1.7, 4.2), (2.4, 8, 1.8, 7.4), (4, 8.8, 1.8, 8.2)], look=[(0, -.6, 1.3, 0), (1.2, -.6, 1.6, 0), (2.4, -.2, 5.4, 0), (4, -.2, 5.4, 0)], fov=72, light=OPEN, walk=dict(traveler=[(0, -1.6, 1.2), (1.3, -1.6, 1.2), (2.2, -2.8, 2.2)]), aim=dict(traveler=[(0, [0, .3, 0]), (1.3, [0, .3, 0]), (2.2, [0, 8, 0])]), wear=dict(traveler=dict(mainhand='minecraft:bone_meal')),
       does=lights(-1.15, True) + [(-1.15, END + 'fill 3598 57 2128 3618 76 2146 air'), (-1, END + f'setblock 3608 57 2137 {E}duskcap_sprouts[sprouts=3,lit=true]')] + [(-1, dict(do='setting', name='sproutGrowChance', value=1)), (1.2, 'traveler', 'touch', SPOT)],
       title='Duskcap Sprouts', text='Bone Meal turns a clump of three into a giant.')

F.room('dim', 3.8, at=[3622, 59, 2193], eye=[(0, -43, 15, 35), (5, -40.5, 14.4, 32.5)], look=[26, 14, 9], fov=52, does=lights(-1.1, True) + lights(.8, False, .2), title='When the dragon dies', text='The caps slowly go dark.')
F.room('crawler', 4, at=[3631, 60, 2201], eye=[(0, 2.9, 1.9, 7.4), (4.5, 2.6, 1.7, 6.6)], look=[(0, .1, .9, 1), (4.5, .1, .9, .2)], fov=52, light=dict(key=[50, 28], fill=.55, exposure=1.25), cast=[('seam', E + 'seam_crawler', [0, 4.6], 180, 'NoAI:1b')], walk=dict(traveler=[(0, 0, -1.2), (1.25, 0, -1.2), (1.7, .2, -3.6), (2.4, .2, -3.6), (2.75, .1, -2.7)]), aim=dict(traveler=[(0, 'seam')]), wear=SWORD,
       preroll=2.2, does=lights(-2.1, False) + [(-1.8, dict(do='setting', name='gazeNerveTicks', value=0)), (.6, 'data merge entity @e[tag=seam,limit=1] {NoAI:0b}'), (.65, 'seam', 'hunt', 'traveler'), (2.8, 'traveler', 'attack', 'seam', 'slam')], text='Now Seam Crawlers hunt in the shade under them.')
