"""Drowned Cistern, the Breath Fen's trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls drowned_cistern").
The shots of the trial each set the core back and wake it anew, so any of them can be filmed by itself."""
import hashlib, uuid
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], exposure=.86, glow=.65, bloom=.15, contrast=.28)
CORE, VAULT = (7901, 40, 6281), (7901, 38, 6271)
C, V = ('%d %d %d' % p for p in (CORE, VAULT))
F = Film('dg_drowned_cistern', at=[7901, 38, 6281], music='cave_weeping', light='low')
F.player('traveler', light=9)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword'))
END = 'execute in minecraft:the_end run '
# the core as it was before anyone came
REST = [(-1.15, END + f'setblock {C} minecraft:air'), (-1.14, END + f'setblock {C} endoverhaul:trial_core'),
        (-1.13, END + f'data merge block {C} {{ground:"endoverhaul:breath_fen",wild:1b,reach:9,vault:274877870078L}}'),
        (-1.13, END + f'data merge block {V} {{owed:[],paid:[]}}')]
wake = lambda t: (t, 'traveler', 'touch', CORE)
# the vault looks open only to whom it owes: the traveler's double (its id is made of its name) and the camera's own player, who sees it
u = uuid.UUID(bytes=hashlib.md5(b'endfilm:traveler').digest(), version=3).int
TRAVELER = '[I;' + ','.join(str((u >> k & 0xffffffff ^ 0x80000000) - 0x80000000) for k in (96, 64, 32, 0)) + ']'
owe = lambda t, what: [(t, END + 'data modify storage endfilm:v e set value {theme:"",until:9000000000L}'), (t + .01, END + 'data modify storage endfilm:v e.player set from entity @a[limit=1] UUID'),
                       (t + .02, END + f'data modify block {V} {what} append from storage endfilm:v e')]

F.shot('court', 5, [dict(at=[0, 2, 0], high=5, wide=8)], 'wide', start=30, up=17, lift=.25, push=.15, at=[7883, 57, 6308], walk=dict(traveler=[(0, -10, 2), (5, -2, 0)]), wear=SW, light=dict(glow=.8, bloom=.2),
       title='Drowned Cistern', text='Under a Breath Fen. Look for a small court with a stair.')
F.room('stair', 4, at=[7895, 42, 6308], eye=[(0, 6.5, 4.4, .5), (4, 6.1, 4.2, .4)], look=[(0, -3, 11, 0), (4, 2, 6.8, 0)], light=IN, walk=dict(traveler=[(0, -3, 10, 0), (4, 2.4, 4.6, 0)]), wear=SW)
F.room('work', 5, at=[7901, 38, 6298], eye=[(0, 4.6, 3.2, -1), (5, 3.4, 2.8, -.6)], look=[-2, .4, 1.2], light=IN, walk=dict(traveler=[(0, -4.4, 0), (5, 0, 0)]), wear=SW,
       title='Settling tanks', text='Tanks of Void Tears are let into the floor.')
F.room('den', 5, at=[7910, 42, 6316], eye=[(0, 2, 1.7, -2.4), (5, 1.5, 1.5, -2)], look=[-.4, .5, .8], light=dict(IN, exposure=.95), cast=[('cube', 'endoverhaul:tear_cube', [-.5, .5], 200, 'Size:2,TrialPiece:1b')],
       title='Tear Cube', text='One lives in this side room.')
F.room('store', 5, at=[7917, 36, 6281], eye=[(0, -1.8, 2.4, 2.2), (5, -1.1, 2.1, 1.6)], look=[1.2, .7, -1.9], light=IN, walk=dict(traveler=[(0, 1.2, 1.4), (1.6, 2.1, -.2)]), aim=dict(traveler=[(0, [2, .6, -2])]),
       does=[(0, 'traveler', 'ready', (7919, 36, 6279)), (2, 'traveler', 'touch', (7919, 36, 6279))],
       title='Cracked Vault', text='Side rooms can hold one. It opens by hand, once for each player.')
F.room('chamber', 4, at=[7901, 38, 6281], eye=[(0, 2.6, 5.4, 10), (4, 1.6, 4.8, 8.4)], look=[0, 2, 0], light=IN, walk=dict(traveler=[(0, 0, 2, 5), (4, 0, 2, 2.2)]), wear=SW, does=REST, title='The Trial Core')
F.room('touch', 5, at=[7901, 38, 6281], eye=[(0, 3.4, 4.4, 2.4), (5, 2.9, 4, 2.2)], look=[0, 2.9, .5], light=IN, walk=dict(traveler=[(0, 0, 2, 2)]), aim=dict(traveler=[(0, [0, 2.6, 0])]), wear=SW,
       does=REST + [wake(1)], text='Touch it and the trial begins.')
F.room('wave', 6, at=[7901, 38, 6281], eye=[(0, -2.4, 4.6, 6.8), (6, -1.8, 4.3, 6.2)], look=[.2, 2.9, 0], light=IN, walk=dict(traveler=[(0, 1, 2, 2.2)]), wear=SW,
       cast=[('one', 'endoverhaul:tear_cube', [-3.5, -3], 0, 'Size:1'), ('two', 'endoverhaul:tear_cube', [3.6, -2.5], 0, 'Size:2')],
       does=REST + [wake(-1.1), (-.8, 'tag @e[tag=one] add endoverhaul.trial_mob'), (-.8, 'tag @e[tag=two] add endoverhaul.trial_mob')],
       title='Three waves', text='Here it is Tear Cubes that come.')
F.room('floor', 9, at=[7901, 38, 6281], eye=[(0, 3.6, 4.6, 6.6), (4.8, 3.1, 4.3, 6), (4.8, -3.8, 3.8, 6.6), (9, -3.4, 3.6, 6)], look=[(0, -.6, 2.8, 3), (4.8, -.6, 2.8, 3), (4.8, 1.2, 3, 2.4), (9, 1.2, 3, 2.4)], light=IN,
       cast=[('bait', 'endoverhaul:tear_cube', [-2, 3], 270, 'Size:2,Health:1f')], walk=dict(traveler=[(0, 1, 2, 3), (6.2, 1, 2, 3), (7, -1.8, 2, 3.6)]), aim=dict(traveler=[(0, 'bait'), (6.3, 'bait')]), wear=SW,
       does=REST + [wake(-1.1), (-1.05, END + f'data merge block {C} {{wave:1}}'), (-.8, 'tag @e[tag=bait] add endoverhaul.trial_mob'), (1.6, 'traveler', 'attack', 'bait')], text='Kill a big one and it splits. When sparks rise from the floor, step away.')
F.room('vault', 6, at=[7901, 38, 6271], eye=[(0, 2.6, 2.2, 3.8), (6, 2.1, 1.9, 3.2)], look=[0, .7, .6], light=IN, walk=dict(traveler=[(0, -1.9, 0, 1.3)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=SW,
       does=REST + [(-1.1, END + f'data merge block {C} {{phase:"RESTING",cleared:1b,wave:3,waves:3,restsUntil:9000000000L}}'),
                    (-1, END + f'data modify block {V} owed append value {{theme:"endoverhaul:drowned_cistern_alive",keyed:0b,keys:0b,swift:0b,until:0L,player:{TRAVELER}}}'), *owe(.6, 'owed'),
                    (3, 'traveler', 'touch', VAULT), (3.05, END + f'data merge block {V} {{owed:[]}}'), *owe(3.06, 'paid')],
       title='Trial Vault', text='Clear the trial and it opens for you.')
