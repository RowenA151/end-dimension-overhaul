"""Sunken First Reliquary, the First Margin's trial dungeon: from its court to its vault (seed 20261214; stage.py ask "halls sunken_reliquary").
The shots touch, peeled, heave and aberrant are best filmed in one go: the core stays awake through them. The floor heaves on cue, so that the jump meets it."""
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], fill=.32, exposure=1.1)
F = Film('dg_sunken_reliquary', at=[7935, 40, 3068], music='margin_they_remember', light='low')
F.player('traveler', light=9)
F.player('leaper', light=9)  # the traveler again, off the ground's leash for the one shot with a jump
del F.actors['leaper']['floor']
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
LIGHT = dict(traveler=dict(mainhand='minecraft:iron_sword'))  # hands free enough to see what is opened
CORE, VAULT, CRACKED = (7935, 40, 3068), (7924, 43, 3068), (7973, 44, 3055)


# the trial goes on, but no wave and no trap of its own comes into the shot
STILL = (-.9, 'execute in minecraft:the_end run data merge block %d %d %d {wave:1,nextWaveAt:9000000000L,arrivals:[]}' % CORE)


F.room('court', 5, eye=[(0, -.6, 6.4, 11), (5, -1.2, 5.4, 9.4)], look=[(0, -3, .3, 0)], fov=55, at=[8001, 58, 3068], walk=dict(traveler=[(0, 1.6, 3.6), (3.4, -1.7, .4), (5, -2, .2)]), aim=dict(traveler=[(0, [-6, 1, 0]), (1.2, [-2, 2.4, 8]), (2.4, [-7, 0, 0])]), wear=SW, light=dict(lamp=[.5, .36, .26], glow=1.0, bloom=.2),
       title='Sunken First Reliquary', text='Under the First Margin. A small court marks the way down.')
F.room('gallery', 4, at=[7984, 43, 3068], eye=[(0, -4.6, 1.7, .9), (4, -5.6, 1.7, .9)], look=[3, 1.3, -.2], light=IN, walk=dict(traveler=[(0, 4, 0), (4, -2.6, 0)]), aim=dict(traveler=[(0, [-8, 1.6, 0]), (1.6, [0, 2.2, -4]), (2.8, [-8, 1.6, 0])]), wear=LIGHT,
       title='The way in', text='A straight hall leads in from the shaft.')
F.room('work', 5, at=[7954, 43, 3068], eye=[(0, 2.6, 2.1, 2.8), (5, 1.2, 2, 2.4)], look=[(0, -.4, 1.7, -4), (5, -.6, 1.7, -4)], light=IN, walk=dict(traveler=[(0, 3.4, -1.2), (3.4, -1.6, -1.6)]), aim=dict(traveler=[(0, [0, 2, -4]), (3.6, [-2, 1.4, -5])]), wear=LIGHT,
       title='A wall of niches', text='Some are sealed, some hold a candle or an urn, some are empty.')
F.room('shrine', 5, at=[7973, 43, 3059], eye=[(0, .9, 2.3, 1.7), (5, .8, 2.1, 1)], look=[-.1, 1.1, -3.6], light=IN, walk=dict(traveler=[(0, -.8, -.2), (1.3, -.7, -1.7)]), aim=dict(traveler=[(0, [0, 1.5, -4])]), wear=LIGHT,
       does=[(0, 'traveler', 'ready', CRACKED), (1.9, 'traveler', 'touch', CRACKED)], title='A shrine', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 4.5, at=[7954, 43, 3078], eye=[(0, -1.4, 2.2, -3), (4.5, -1, 2.1, -2.4)], look=[.5, 1.4, 2], light=dict(IN, fill=.5, exposure=1.25),
       cast=[('man', 'minecraft:enderman', [.6, 1.2], 160, 'NoAI:1b,carriedBlockState:{Name:"minecraft:end_stone_bricks"}')], title='A den', text='Endermen stack the blocks they carry off here.')
F.room('chamber', 4.5, eye=[(0, 9.6, 6.4, 3.6), (4.5, 8, 5.4, 2.6)], look=[-2, .8, 0], light=IN, does=[(0, 'traveler', 'ready', CORE)], walk=dict(traveler=[(0, 7.4, -1.6), (4.5, 3, -.8)]), wear=LIGHT, title='The round hall', text='The Trial Core waits at the bottom of the steps.')
F.room('touch', 5, eye=[(0, 3.4, 2.4, 3.2), (5, 2.8, 2.2, 2.8)], look=[0, 1.2, .3], light=IN, walk=dict(traveler=[(0, 3.6, -.6), (1.2, 1.7, .3)]), aim=dict(traveler=[(0, [0, 1, 0]), (3, [0, 1, 0]), (3.5, [-6, 2, 4])]), wear=LIGHT,
       does=[(1.6, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and three waves come, one after another.')
F.room('peeled', 5.5, eye=[(0, 4.6, 1.8, 5), (5.5, 4, 1.7, 4.6)], look=[(0, 0, 1.2, 2.6)], fov=58, light=IN, cast=[('foe', 'endoverhaul:peeled', [-1.8, 4.6], 230)],
       walk=dict(traveler=[(0, 2, 1.8), (1, 1, 2.6), (1.7, 1.9, 2), (2.8, .9, 2.8), (3.6, 1.8, 2.2), (5.5, 1.4, 2.4)]), aim=dict(traveler=[(0, 'foe')]), wear=SW,
       does=[STILL, (1.1, 'traveler', 'attack', 'foe', 'right'), (2.9, 'traveler', 'attack', 'foe', 'left'), (4.4, 'traveler', 'attack', 'foe', 'slam')], title='The Peeled', text='One comes in the first wave, and a bigger one leads the last.')
F.room('heave', 5, eye=[(0, 7.6, 4.9, 7.8), (5, 7.1, 4.7, 7.3)], look=[(0, 1, .7, 1.2)], fov=46, light=IN, cast=[('foe', 'endoverhaul:peeled', [-8, -4], 300, 'NoAI:1b')],
       walk=dict(leaper=[(0, 2.4, 0, -.6), (1.2, 2.2, 0, .2), (2.4, 3.2, 0, .5), (3.1, 3.2, 0, .5), (3.2, 3.25, .55, .5), (3.3, 3.3, .95, .5), (3.43, 3.35, 1.2, .5), (3.56, 3.4, .95, .5), (3.66, 3.45, .55, .5), (3.76, 3.5, 0, .5), (5, 3.2, 0, .3)]),
       aim=dict(leaper=[(0, [-4, 1, -2]), (1.3, [0, .6, 0])]), wear=dict(leaper=SW['traveler']), does=[(-1.1, 'leaper', 'touch', CORE), STILL, (1.5, 'leaper', 'heave', CORE)],
       title='The floor heaves', text='From the second wave on, jump when it comes.')
# slow on its feet, so that it is still far enough off to blink when it first may
F.room('aberrant', 5, eye=[(0, -2.7, 3.7, 8.6), (5, -2.4, 3.4, 8)], look=[(0, -.5, 1.2, 2)], fov=56, light=IN, cast=[('foe', 'endoverhaul:aberrant_enderman', [4.6, 3], 100, 'attributes:[{id:"minecraft:generic.movement_speed",base:0.06}]')],
       walk=dict(traveler=[(0, -1.4, 2.2), (1, -1, 2.3), (1.9, -1, 2.3), (2.6, -.4, 2.6), (3.4, -1, 2.3), (4.2, -.3, 2.6), (5, -.2, 2.6)]), aim=dict(traveler=[(0, 'foe'), (1.8, 'foe'), (2.1, [-3, 1.5, 1.7])]), wear=SW,
       does=[STILL, (2.5, 'traveler', 'attack', 'foe', 'wide'), (3.8, 'traveler', 'attack', 'foe', 'stab')], title='Aberrant Endermen', text='They blink behind you, then strike.')
F.room('vault', 6, at=[7924, 43, 3068], eye=[(0, 3.6, 2, 2.4), (6, 2.7, 1.7, 1.8)], look=[.2, .8, 0], light=IN, walk=dict(traveler=[(0, 4, -.8), (1.4, 1.7, -.7)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=LIGHT,
       does=[(-.9, 'traveler', 'ready', CORE), (0, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='It pays every fighter once.')
