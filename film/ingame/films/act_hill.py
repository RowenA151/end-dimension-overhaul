"""Four people on a hill who talk: voices, mouths and small gestures (acting.py), the Overworld under Rethinking Voxels with Better Clouds' clouds, and two ways to move in one picture
(Tuck by Fresh Moves, the others by Fresh Animations). Trailer 1e of film/FRIENDS-SCRIPT.md."""
from studio import Film
_W = 'execute in minecraft:overworld run '
# the trees near them go, and the high grass that would hide their legs
CLEAR = ['gamerule commandModificationBlockLimit 400000', _W + 'forceload add 140 -1920 210 -1856'] + [_W + f'fill 146 112 -1918 200 142 -1862 air replace {b}' for b in ('#minecraft:logs', '#minecraft:leaves', 'minecraft:tall_grass', 'minecraft:bee_nest')] + [_W + 'fill 166 112 -1896 180 122 -1880 air replace minecraft:short_grass', _W + 'forceload remove all']
F = Film('act_hill', at=[172, 117, -1890], music='margin_they_remember', bed='film/audio/sfx/hill.mp3', bedloud=1.1, musicfrom=20, setup=['time set 2800', 'gamerule doFireTick false', 'weather clear'], light=dict(exposure=1), asks=CLEAR)
F.player('corrie', skin='ari-deep.png'); F.player('bett', skin='sunny-deep.png'); F.player('hob', skin='zuri-wide-deep.png', slim=False, scale=1.05); F.player('tuck', skin='kai-deep.png', scale=.8, moves='fm')
OW = dict(dim='minecraft:overworld')
STAND = dict(corrie=[(0, 0, 0)], bett=[(0, 1.5, -.3)], hob=[(0, 2.7, -2.2)], tuck=[(0, -1.6, -1.8)])
AIM = dict(corrie=[(0, [1.5, 1.6, 12])], bett=[(0, [-2, 1.6, 8])], hob=[(0, [-1, 1.6, 8])], tuck=[(0, [1, 1.6, 12])])
MAP = dict(corrie=dict(mainhand='minecraft:filled_map'))
READ = (-1, 'map')
# who talks looks past the camera's side of the other one, as actors do, so that the face is seen
TO_CORRIE, TO_BETT, TO_TUCK = [-.5, 1.5, 2.6], [2, 1.6, 2.6], [-2.4, 1.2, 3]
# puppets' feet make no sound of their own: four people on grass
def steps(*who): return [(round(a + i * .46, 2), f'minecraft:sounds/step/grass{(i * 5 + n) % 6 + 1}.ogg', g) for n, (a, z, g) in enumerate(who) for i in range(int((z - a) / .46) + 1)]
F.shot('arrive', 5, ['corrie', 'bett', 'hob', 'tuck'], 'full', start=35, up=2, lift=-.45, pin=1, push=.08, **OW,
       walk=dict(corrie=[(0, 0, -7), (3.4, 0, 0)], bett=[(0, 1.6, -8), (4, 1.5, -.3)], hob=[(0, 2.6, -9.6), (4.6, 2.7, -2.2)], tuck=[(0, -1.8, -8.6), (4.2, -1.6, -1.8)]), aim=dict(corrie=[(0, [0, 1.6, 12])], bett=[(0, [1.6, 1.6, 12])], hob=[(0, [2.5, 1.6, 12])], tuck=[(0, [-1.7, 1.6, 12])]),
       wear=MAP, sound=steps((.1, 3.4, .28), (.3, 4, .2), (.2, 4.6, .12), (.05, 4.2, .16)), act=dict(corrie=[READ, (3.6, 'look', [-8, 1, 10])], tuck=[(1, 'look', [-10, 3, 8]), (2.6, 'look')], bett=[(4.2, 'look', 'corrie')]), title='Which way?', text='Talk, small gestures')
F.shot('which', 3.6, ['corrie', 'bett'], 'medium', start=-8, up=2, push=.05, **OW, walk=STAND, aim=AIM, wear=MAP, says=dict(bett=[(.35, 'b5_which')], corrie=[(1.9, 'c5_hang')]),
       act=dict(bett=[(-1, 'look', TO_CORRIE)], corrie=[READ, (1.4, 'look', [4, .4, 9]), (2.9, 'look'), (2.8, 'mood', 'doubt')]))
F.shot('sold', 5.2, ['corrie', 'bett'], 'medium', start=-4, up=2, push=.05, **OW, walk=STAND, aim=AIM, wear=MAP, says=dict(bett=[(.4, 'b5_dad')], corrie=[(3.1, 'c5_kept')]),
       act=dict(bett=[(-1, 'look', TO_CORRIE), (0, 'mood', 'doubt'), (1.4, 'tilt'), (2.9, 'rest')], corrie=[READ, (1.7, 'look', TO_BETT), (2.6, 'mood', 'worried'), (3.2, 'rest'), (3.4, 'little_shrug'), (4.7, 'rest')]))
F.shot('ever', 3.6, ['bett'], 'close', start=-5, up=1, push=.06, **OW, walk=STAND, aim=AIM, wear=MAP, says=dict(bett=[(.35, 'b5_ever')]), act=dict(bett=[(-1, 'look', TO_CORRIE), (0, 'mood', 'doubt'), (1.7, 'lean_in')], corrie=[READ]))
F.shot('caught', 3.2, ['corrie'], 'close', start=20, up=1, push=.05, **OW, walk=STAND, aim=AIM, wear=MAP,
       act=dict(corrie=[(-1, 'look', TO_BETT), (0, 'mood', 'worried'), (.9, 'look', [-5, 1.8, 6]), (1.8, 'look', TO_BETT), (2, 'mood', 'happy'), (2.1, 'tilt')]))
F.shot('trees', 3.4, ['tuck'], 'medium', start=15, up=1, push=.05, **OW, walk=STAND, aim=dict(AIM, tuck=[(0, [3, 1.6, 12])]), wear=MAP, says=dict(tuck=[(.45, 't5_trees')]),
       act=dict(tuck=[(-1, 'look', [9, 2, 9]), (.5, 'point', dict(size=.85)), (.4, 'mood', 'happy'), (2.7, 'look', TO_BETT), (2.8, 'rest')], corrie=[READ]))
F.shot('no', 2.8, ['bett'], 'medium', start=-5, up=2, push=.06, **OW, walk=dict(STAND, bett=[(0, 1.5, -.3), (1.3, 1.5, -.3), (2.8, .9, .8)]), aim=AIM, wear=MAP, says=dict(bett=[(.35, 'b5_no')]),
       act=dict(bett=[(-1, 'look', TO_TUCK), (.2, 'mood', 'worried'), (.5, 'hand'), (1.6, 'rest')], corrie=[READ]))
F.shot('off', 5, ['corrie', 'hob'], 'full', start=5, up=-3, lift=-.35, pin=1, push=-.05, sound=steps((.1, 1.6, .2), (.6, 3.4, .18)), **OW,
       walk=dict(tuck=[(0, -2.4, -1.4), (4.4, -9, -16)], bett=[(0, .8, -.6), (.6, .6, -.8), (5, -6, -14)], hob=[(0, 2.7, -2.2)], corrie=[(0, 0, 0)]), aim=dict(tuck=[(0, [-10, 1.5, -20])], bett=[(0, [-8, 1.6, -20])], hob=[(0, [-1, 1.6, 8])], corrie=[(0, [2, 1.6, 12])]), wear=MAP,
       act=dict(hob=[(0, 'look', [-6, 1.5, -9]), (1.8, 'look', 'corrie'), (2.6, 'mood', 'tired')], corrie=[READ, (.4, 'look', [-7, 1.6, -4]), (2, 'look', 'hob'), (2.8, 'little_shrug'), (4, 'rest'), (4.2, 'look')]))
