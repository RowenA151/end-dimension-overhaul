"""Writes the in-game film about gear enhancements for the film director (src/director): python3 film/ingame/enhance.py OUT.json [key=value ...]
Everything that happens in it is the game's own doing: the traveler has an understudy on the server ("acts") that hands things over, strikes and shoots.
Places are blocks from the origin, a meadow of the Chorus Grove in the End of seed 20261214. Each shot has 20 seconds of its own on the clock."""
import hashlib, json, sys, uuid

O = [3352.5, 62, 2028.5]
def on(*e): return 'endoverhaul:enhancements=[' + ','.join(f'"{x}"' for x in e) + ']'
def charged(i): return f'endoverhaul:{i}[endoverhaul:charged={{}}]' if ':' not in i else f'{i}[endoverhaul:charged={{}}]'
def pos(x, y, z): return f'{O[0]+x:.2f} {O[1]+y:.2f} {O[2]+z:.2f}'
def end(c): return 'execute in minecraft:the_end run ' + c
def summon(kind, tag, x, y, z, yaw=0, more=''): return end(f'summon {kind} {pos(x, y, z)} {{Tags:["film","{tag}"],PersistenceRequired:1b,Rotation:[{yaw}f,0f]{"," + more if more else ""}}}')
TOUGH = 'attributes:[{id:"minecraft:generic.max_health",base:300}],Health:300f'
GONE = 'type=!player,distance=..110'
CLEAR = [end(f'execute positioned {pos(20, 0, 0)} run tp @e[{GONE}] {pos(0, -400, 0)}')]  # out of the world: dying here, they would leave smoke
CLEAR.append(end(f'setblock {int(O[0])} {O[1]} {int(O[2])} minecraft:air'))  # the table
def me(do, **k): return dict(do=do, by='traveler', **k)

shots, events, path, aim, ground = [], [], [], [], []
def shot(name, dur, eye, at, fov, does, walk, sees, roll=None, shake=None, **more):
    """One shot. {does}: [time, command or act]; {walk}: the traveler's path; {sees}: what they look at. All in the shot's own time."""
    n = len(shots); t = 20.0 * (n + 1)
    s = dict(name=name, t=[t, t + dur], eye=eye, at=at, fov=fov if isinstance(fov, list) else [[0, fov]], **more)
    if shake: s['shake'] = shake
    if 'air' in more: ground.append([t + more.pop('air'), t + 15]); s.pop('air')
    shots.append(s)
    events.extend([[t - 1.15, c] for c in CLEAR])
    events.extend([[t + a, b] for a, b in does])
    path.extend([[t - 3, *walk[0][1:]]] + [[t + k[0], *k[1:]] for k in walk] + [[t + 15, *walk[-1][1:]]])
    aim.extend([[t - 3, *sees[0][1:]]] + [[t + k[0], *k[1:]] for k in sees] + [[t + 15, *sees[-1][1:]]])
def cuts(keys):
    """Between two shots the curve jumps: the same moment twice."""
    out = []
    for i, k in enumerate(keys):
        if i and k[0] - keys[i-1][0] == 2.0: out.append([k[0], *keys[i-1][1:]])
        out.append(k)
    return out

HAND = 'mainhand'
# 1. a meadow at the edge of the End, and somebody on it
shot('open', 4.6, [[0, 21, 7, 3], [4.6, 9.5, 2.6, 1.2]], [[0, -2, 1.5, -1], [4.6, 0, 1.3, -1.2]], [[0, 50], [4.6, 40]],
     [[-1, me('hold', item='endoverhaul:upfall_shard')]], [[0, -5, 0, -.8], [4.6, 0, 0, -1.2]], [[0, 6, 1.4, -1], [4.6, 12, 1.4, -1.4]])
# 2. a Storm Shardmole takes an Upfall Shard, and the lightning comes for it
shot('shardmole', 5.6, [[0, 4.1, 1.0, .9], [5.6, 3.3, .8, .4]], [[0, 0, .75, .15], [5.6, 0, .8, 0]], [[0, 50], [5.6, 46]],
     [[-1.1, me('hold', item='endoverhaul:upfall_shard')], [-.9, summon('endoverhaul:storm_shardmole', 'mole', 0, 0, 1.4, 180)], [.55, me('give', at='mole')], [.75, me('hold', item='minecraft:air')]],
     [[0, 0, 0, -1.3]], [[0, 0, .4, 1.4]], shake=[[0, 0], [2.2, 0], [2.3, .12], [3, 0]])
# 3. at the table
table = pos(0, 0, 0)
shot('table', 4.4, [[0, 1.75, 1.9, 1.15], [4.4, 1.35, 1.75, .9]], [[0, 0, 1.0, -.05], [4.4, 0, 1.1, -.2]], [[0, 50], [4.4, 44]],
     [[-1.1, end(f'setblock {int(O[0])} {O[1]} {int(O[2])} minecraft:smithing_table')], [-1.1, me('hold', item=charged('upfall_shard'))],
      [-1, end(f'summon minecraft:item_display {pos(0, 1.03, 0)} {{Tags:["film","work"],item:{{id:"minecraft:mace",count:1}},transformation:{{left_rotation:[0.7071f,0f,0f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[.8f,.8f,.8f]}}}}')],
      [.9, me('swing')], [1.05, me('hold', item='minecraft:air')], [1.05, end(f'playsound minecraft:block.smithing_table.use block @a {pos(0, 1, 0)}')],
      [1.05, end('data merge entity @e[tag=work,limit=1] {item:{id:"minecraft:mace",count:1,components:{"endoverhaul:enhancements":["upfall"]}}}')],
      [1.05, end(f'particle endoverhaul:void_spark {pos(0, 1.15, 0)} 0.2 0.08 0.2 0.04 26 force')],
      [3.1, me('swing')], [3.25, end('kill @e[tag=work]')], [3.25, me('hold', item=f'minecraft:mace[{on("upfall")}]')]],
     [[0, 0, 0, -1.15]], [[0, 0, .9, 0], [3.3, 0, .9, 0], [4.2, .5, 1.4, .8]])
# 4. an Upfall mace
shot('mace', 4.4, [[0, -5.4, 1.0, -.6], [4.4, -5.0, 1.1, -.2]], [[0, 0, 1.5, .6], [.6, 0, 1.5, .6], [1.3, 0, 4.6, 1.2], [2.0, 0, 4.8, 1.2], [2.9, 0, 1.4, 1], [4.4, 0, 1.2, .8]], [[0, 54], [1.3, 72], [2.2, 72], [4.4, 54]],
     [[-1.1, me('hold', item=f'minecraft:mace[{on("upfall")}]')], [-.35, summon('endoverhaul:seam_crawler', 'foe', 0, 0, 3, 180, TOUGH)], [.6, me('attack', at='foe')]],
     [[0, 0, 0, -1.4], [.4, 0, 0, -1.1], [4, 0, 0, -1.3]], [[0, 0, .6, 2], [.7, 0, 1.2, 2], [1.5, 0, 8, 2], [2.1, 0, 8.5, 2], [2.9, 0, 1, 2]], shake=[[0, 0], [.6, 0], [.66, .14], [1, 0]])
# 5. an Enderman takes a Pinstone and tries to be gone with it
shot('enderman', 7.4, [[0, 4.6, 1.3, 1.6], [6.4, 3.9, 1.5, 1.1]], [[0, 0, 1.45, .25], [6.4, 0, 1.4, .3]], [[0, 52], [6.4, 48]],
     [[-1.1, me('hold', item='endoverhaul:pinstone')], [-.4, summon('minecraft:enderman', 'man', 0, 0, 1.6, 180)], [.35, me('give', at='man')], [.5, me('hold', item='minecraft:air')]],
     [[0, 0, 0, -1.2]], [[0, 0, 1.1, 1.6]])
# 6. a Drift bow
low = [-9, .5, 0]
shot('bow', 6.4, [[0, -2.7, 1.45, 1.9], [2.9, -2.2, 1.6, 2.2], [3.7, .6, 1.8, 3.6], [6.4, -.4, 1.7, 3.8]], [[0, -.5, 1.45, 0], [2.9, -.6, 1.45, 0], [3.7, -4, .9, 0], [6.4, -6, .7, 0]], [[0, 50], [2.9, 50], [3.7, 60], [6.4, 50]],
     [[-1.1, me('hold', item=f'minecraft:bow[{on("drift")}]')], [-1.1, me('carry', item='minecraft:arrow', n=32)], [-1, me('crouch', on=True)],
      [-.9, summon('endoverhaul:seam_crawler', 'foe', -9, 0, 0, -90, 'NoAI:1b')]]
     + [[.05 + i * .55, me('use')] for i in range(5)] + [[.05 + i * .55 + .45, me('release')] for i in range(5)] + [[2.95, me('crouch', on=False)], [3.3, me('use')], [4.5, me('release')]],
     [[0, 0, 0, 0]], [[0, *low]])
# 7. a Chainbound Crawler bites the chain, and not whoever holds it
shot('bite', 6.8, [[0, -3.1, 1.2, .7], [5.6, -2.5, 1.1, .5]], [[0, 0, .8, .5], [5.6, 0, .75, .3]], [[0, 58], [5.6, 50]],
     [[-1.1, me('hold', item='minecraft:chain')], [-.9, summon('endoverhaul:chainbound_crawler', 'biter', 0, 0, 3.6, 180)]],
     [[0, 0, 0, -1]], [[0, 0, .5, 1.6]])
# 8. a Chained crossbow
shot('crossbow', 4.6, [[0, -3.6, 1.3, 5.6], [4.6, -2.8, 1.2, 4.6]], [[0, -4.4, .9, 0], [1.2, -4.4, .9, 0], [4.6, -2.2, .9, 0]], [[0, 66], [4.6, 58]],
     [[-1.1, me('hold', item=f'minecraft:crossbow[{on("chained")},minecraft:charged_projectiles=[{{id:"minecraft:arrow",count:1}}]]')], [-.9, summon('endoverhaul:seam_crawler', 'foe', -9, 0, 0, -90, TOUGH.replace('}]', '},{id:"minecraft:generic.movement_speed",base:0}]'))], [.7, me('use')]],
     [[0, 0, 0, 0]], [[0, -9, .5, 0], [1.2, -9, .5, 0], [2.6, -3, .4, 0]])
# 9. a Rebound shield
who = uuid.UUID(bytes=hashlib.md5(b'endfilm:traveler').digest(), version=3).int
ints = lambda n: '[I;' + ','.join(str((lambda v: v - (1 << 32) if v >> 31 else v)((n >> s) & 0xffffffff)) for s in (96, 64, 32, 0)) + ']'
shot('shield', 4.6, [[0, 1.7, 1.9, 2.7], [4.6, 1.2, 1.8, 2.5]], [[0, -3.4, .9, 0], [4.6, -3.8, .8, 0]], [[0, 56], [4.6, 50]],
     [[-1.1, me('hold', item='minecraft:air')], [-1.1, me('hold', item=f'minecraft:shield[{on("rebound")}]', slot='offhand')], [-.9, summon('minecraft:shulker', 'house', -8, 0, 0, 0, f'NoAI:1b,Peek:100b,AttachFace:0b,UUID:{ints(77)}')],
      [-.2, end(f'summon minecraft:shulker_bullet {pos(-6.8, .6, 0)} {{Tags:["film"],Owner:{ints(77)},Target:{ints(who)},Steps:1,Dir:5,TXD:0.15d,TYD:0d,TZD:0d}}')], [.5, me('use', off=1)], [3.8, me('stop')]],
     [[0, 0, 0, 0]], [[0, -8, .6, 0]])
# 10. three jumps in the air, off the edge of the island
def leap(x, y, z, t):
    """Runs to the brink and jumps: the game's own numbers, a tick at a time."""
    keys, vy, jumps = [[0, 48, -2, z], [.8, 53, -3.4, z], [1.6, 58, -5, z], [t, x, y, z]], .42, [.62, 1.35, 2.15]
    at = t
    for i in range(70):
        if jumps and at - t >= jumps[0] - .001: jumps.pop(0); vy = max(vy, 0) * .3 + .52
        x += .26; y += vy; vy = (vy - .08) * .98; at += .05
        if i % 2: keys.append([round(at, 3), x, y, z])
    return keys
way = leap(64, -7, -.5, 2.45)
shot('jumps', 5.6, [[0, 69, -4.5, 6.5], [2.4, 71, -4.6, 6.4], [5.6, 73, -3.2, 7]], [[t, x, y + 1, z] for t, x, y, z in way], [[0, 46], [2.4, 56], [5.6, 56]],
     [[-1.1, me('hold', item='minecraft:air', slot='offhand')], [-1.1, me('hold', item='minecraft:air')], [-1.1, me('hold', item=f'minecraft:diamond_helmet[{on("upfall")}]', slot='head')], [-1.1, me('hold', item=f'minecraft:diamond_chestplate[{on("upfall")}]', slot='chest')],
      [-1.1, me('hold', item=f'minecraft:diamond_leggings[{on("upfall")}]', slot='legs')], [-1.1, me('hold', item=f'minecraft:diamond_boots[{on("anchored")}]', slot='feet')]] + [[2.45 + j, me('airjump')] for j in (.62, 1.35, 2.15)],
     way, [[t, x + 6, y + .6, z] for t, x, y, z in way], air=2.45)
# 11. one of each, hanging in the air
row = [('anchored', 'trident'), ('drift', 'bow'), ('upfall', 'mace'), ('chained', 'crossbow'), ('pinned', 'netherite_sword'), ('rebound', 'shield'), ('hushed', 'diamond_axe')]
shot('row', 6.4, [[0, -4.4, 1.7, 2.9], [6.4, 4.4, 1.7, 2.9]], [[0, -3.9, 1.5, 0], [6.4, 3.9, 1.5, 0]], 46,
     [[-1, end(f'summon minecraft:item_display {pos((i - 3) * 1.45, 1.55, 0)} {{Tags:["film"],item:{{id:"minecraft:{k}",count:1,components:{{"endoverhaul:enhancements":["{e}","{e}","{e}"]}}}},item_display:"fixed",brightness:{{sky:12,block:12}}}}')] for i, (e, k) in enumerate(row)],
     [[0, 0, -20, -12]], [[0, 0, -20, 0]])

# The lineup's pictures: python3 film/ingame/enhance.py OUT.json only=gear-anchored,...,charge-moonfish,... fps=4
MADE = len(shots)
for e, _ in row:
    kit = [('netherite_sword', -1.9, 1.75), ('mace' if e == 'upfall' else 'bow', -.95, 1.2), ('trident' if e == 'anchored' else 'crossbow', -1.95, .72), ('shield', 1.55, 1.25)]
    stand = f'summon minecraft:armor_stand {pos(.35, 0, 0)} {{Tags:["film"],Rotation:[0f,0f],NoBasePlate:1b,ArmorItems:[' + ','.join(f'{{id:"minecraft:diamond_{k}",count:1,components:{{"endoverhaul:enhancements":["{e}"]}}}}' for k in ('boots', 'leggings', 'chestplate', 'helmet')) + ']}'
    shot('gear-' + e, .5, [[0, -.15, 1.35, 3.6]], [[0, -.15, 1.05, 0]], 44,
         [[-1, end(stand)]] + [[-1, end(f'summon minecraft:item_display {pos(x, y, .15)} {{Tags:["film"],item:{{id:"minecraft:{k}",count:1,components:{{"endoverhaul:enhancements":["{e}","{e}","{e}"]}}}},item_display:"fixed",brightness:{{sky:13,block:13}}}}')] for k, x, y in kit],
         [[0, 0, -20, -12]], [[0, 0, -20, 0]])
for who_, item, more, y, near in [('stilled', 'endoverhaul:dragon_scale', 'Free:1b', 1.3, 3.4), ('moonfish', 'endoverhaul:drift_crystal', '', 1.7, 4.2), ('knucklebone', 'minecraft:shulker_shell', '', .45, 2.1), ('hushed_scutter', 'endoverhaul:moth_dust', '', .35, 1.9)]:
    shot('charge-' + who_, 6, [[0, near, y + .35, .5]], [[0, 0, y, .45]], 50,
         [[-1.1, me('hold', item=item)], [-.9, summon('endoverhaul:' + who_, 'mole', 0, .7 if who_ == 'moonfish' else 0, 1.5, 180, more)], [.3, me('give', at='mole')], [.45, me('hold', item='minecraft:air')]],
         [[0, 0, 0, -1.3]], [[0, 0, y, 1.4]])


scene = dict(origin=O, fps=24, samples=4, shutter=.5, preroll=1.2, width=1920, height=1080, firstWait=400, wait=50, quit=1, gamma=1.0, setup=['time set 6000', 'gamerule doFireTick false', 'weather clear'],
    actors=dict(traveler=dict(type='player', acts=1, skin='traveler.png', slim=True, light=9, path=cuts(path), aim=cuts(aim), ground=[-1e9, ground[0][0]])), shots=shots, events=sorted(events, key=lambda e: e[0]))
only = None
for a in sys.argv[2:]:
    k, v = a.split('=')
    if k == 'only': only = v.split(','); continue
    scene[k] = json.loads(v if v[0] != '.' else '0' + v)
scene['shots'] = [s for s in shots if s['name'] in only] if only else shots[:MADE]
json.dump(scene, open(sys.argv[1], 'w'))
