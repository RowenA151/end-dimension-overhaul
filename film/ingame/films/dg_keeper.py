"""The Threshold Keeper's dungeon, far out in the Wastes: from the arch over its shaft to the vault behind the Keeper (seed 20261214; stage.py ask "pieces -2949 5079").
The Keeper fights by its own rules: a shot only sets its phase, its health and which of its moves is ready first. Film the shots fall and vault in one go, in that
order: the vault pays a Rift Gate to whoever fought the Keeper."""
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], fill=.45, exposure=1.2)
X, Y, Z = -2949, 44, 5060            # the corridor's line and floor, and where the shaft begins
HALL, VAULT, COCOON, URN = [X, Y, Z + 23], (X, Y, Z + 38), (X + 3, Y + 1, Z + 9), (X - 8, Y, Z + 6)
F = Film('dg_keeper', at=HALL, music='wastes_long_way', light='low')
F.player('traveler', light=9)
F.player('leaper', light=9)  # the traveler again, off the ground's leash for the one shot with a jump
del F.actors['leaper']['floor']
SW = dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield')
FACE = [0, 2.2, 0]


def inside(*keys):
    """A walk under a roof: feet look for the floor from just over it, not from the ceiling."""
    return dict(traveler=[(t, x, -1, z) for t, x, z in keys])


def end(command):
    return 'execute in minecraft:the_end run ' + command


def keeper(at, phase, health=400, yaw=180, speed=.05, **ready):
    """The Keeper of this hall. {ready}: ticks until a move may come (pull, sweep, slam, glare); the others wait."""
    home = (X & 0x3FFFFFF) << 38 | ((Z + 23) & 0x3FFFFFF) << 12 | Y
    nbt = f'Phase:{phase},Health:{health}f,Home:{home - (1 << 64) if home >> 63 else home}L,PersistenceRequired:1b,attributes:[{{id:"minecraft:generic.movement_speed",base:{speed}}}]'
    return ('keeper', 'endoverhaul:threshold_keeper', at, yaw, nbt + ''.join(f',{m}Cooldown:{ready.get(m.lower(), 9000)}' for m in ('Pull', 'Sweep', 'Slam', 'Glare')))


F.room('mouth', 4.5, at=[X, Y + 16, Z + 2], eye=[(0, 6.4, 4.2, -9.6), (4.5, 5.2, 3.8, -8.2)], look=[(0, .2, 2.2, -.6)], fov=60, walk=dict(traveler=[(0, 2.2, -6.4), (2.9, .2, -3.6), (4.5, .2, -3.4)]), aim=dict(traveler=[(0, [0, 3, 2]), (2.6, [0, 3, 2]), (3.4, [0, -1, 0])]), wear=dict(traveler=SW),
       title="The Keeper's dungeon", text='Far out in the End Wastes. Look for a broken arch over a shaft.')
F.room('corridor', 3.5, at=[X, Y, Z], eye=[(0, .9, 2.1, 12.2), (3.5, .8, 2, 11.4)], look=[0, 1.2, 4], fov=58, light=IN, walk=inside((0, 0, 3), (3.5, -.3, 8)), aim=dict(traveler=[(0, [0, 1.6, 14]), (1.6, [0, 1.6, 14]), (2.6, [-4, 1.2, 8])]), wear=dict(traveler=SW),
       title='The way in', text='A ladder leads down to one straight corridor.')
F.room('cell', 4, at=[X, Y, Z + 8], eye=[(0, -2.9, 2.5, -1.7), (4, -3.4, 2.3, -1.5)], look=[-7, .9, 1], light=dict(IN, fill=.6, exposure=1.45), walk=inside((0, -3.8, .5), (1.6, -6.4, -.3), (4, -6.4, -.2)), aim=dict(traveler=[(0, [-8, 1.6, 0]), (1.2, [-8, .4, -2])]), wear=dict(traveler=SW),
       does=[(-.9, end('setblock %d %d %d endoverhaul:first_urn{LootTable:"endoverhaul:pots/keeper_dungeon"}' % URN)), (2.1, 'traveler', 'swing'), (2.25, end('setblock %d %d %d air destroy' % URN))], title='A side room', text='Broken chains hang here. The two urns hold loot.')
F.room('cocoon', 4.5, at=[X, Y, Z + 9], eye=[(0, -1.3, 2.2, -2), (4.5, -1.2, 2, -1.8)], look=[1.7, .9, 1], fov=62, light=IN, walk=inside((0, -.3, 1.6), (1.4, -.4, 2.2), (2.6, 0, 1.4), (3.4, -.4, 1.9), (4.5, -.1, 1.6)), aim=dict(traveler=[(0, [3, 1.6, 0]), (1.8, [2.6, .5, .1])]), wear=dict(traveler=SW), preroll=3.4,
       does=[(-3, 'gamerule doMobSpawning true'), (-2.8, end('setblock %d %d %d air' % COCOON)), (-2.7, 'traveler', 'forget', COCOON), (-2.6, end('setblock %d %d %d endoverhaul:bound_cocoon' % COCOON)), (2.1, end('tag @e[type=endoverhaul:chainbound_crawler] add young')),
             (2.9, 'traveler', 'attack', 'young', 'right'), (3.9, 'traveler', 'attack', 'young', 'down'), (4.4, 'gamerule doMobSpawning false')], title='Bound Cocoon', text='It lets out Chainbound Crawlers while you are near. Break it.')
F.room('wards', 4.5, eye=[(0, .2, 2.2, 1), (4.5, .4, 2, .4)], look=[(0, .3, 1, -5), (2, 1, 1, -5)], fov=58, light=IN, cast=[('near', 'endoverhaul:shellward', [3, -6], 180), ('far', 'endoverhaul:shellward', [-3, -6], 180)],
       walk=inside((0, 0, -9.6), (1.7, .1, -4.8), (2.5, 1.5, -5), (3.4, 1.4, -4.8), (4.5, 1, -4.3)), aim=dict(traveler=[(0, [0, 1.4, 0]), (1.5, [0, 1.4, 0]), (2, [3, .7, -6])]), wear=dict(traveler=SW),
       does=[(2.6, 'traveler', 'attack', 'near', 'down')], title='Shellwards', text='They guard the hall. Hit them while they are open.')
# asleep it lies whole under its floor, out of sight, and wakes when it next looks round; one put there on cue wakes at once
F.room('wake', 4.5, eye=[(0, -4, 2.4, -6.7), (4.5, -3.7, 2.2, -6.2)], look=[(0, .4, 1, -1.8), (3, .3, 1.5, -1.2)], fov=60, light=IN, walk=inside((0, .4, -9.4), (1.1, .5, -5), (1.6, .5, -4.6), (2.6, 1.5, -4.7), (4.5, 1.5, -4.7)), aim=dict(traveler=[(0, [0, 1.4, 0]), (1.2, [0, .4, 0]), (2.6, FACE)]), wear=dict(traveler=SW),
       does=[(.9, end(f'summon endoverhaul:threshold_keeper {X + .5} {Y} {Z + 23.5} {{Rotation:[180f,0f]}}'))], title='Threshold Keeper', text='It sleeps under the floor and climbs out as you come close.')
F.room('chain', 4.5, eye=[(0, -3.6, 2.3, -6.7), (4.5, -3.3, 2.1, -6.2)], look=[(0, .5, 1.3, -1.8)], fov=56, light=IN, cast=[keeper([0, 1.4], 1, pull=36)], walk=inside((0, .3, -5), (1.3, .3, -5), (1.75, 2.1, -4.9), (2.6, 2.2, -4.6), (3.8, 1, -1.4), (4.5, 1, -1.4)), aim=dict(traveler=[(0, [0, 2.2, 1.4])]), wear=dict(traveler=SW),
       does=[(4, 'traveler', 'attack', 'keeper', 'left')], title='Its chain', text='It throws its chain where you stand. Step aside.')
F.room('sweep', 5, eye=[(0, -4, 2.4, -6.6), (5, -3.6, 2.1, -5.8)], look=[(0, .1, 1.4, -2.2), (5, .1, 1.5, -1.6)], fov=60, light=IN, cast=[keeper([0, 0], 1, sweep=24)], walk=inside((0, 0, -3), (.5, 0, -3), (1.2, .4, -5.9), (1.9, .4, -5.9), (2.5, .1, -2.2), (5, .1, -2.2)), aim=dict(traveler=[(0, FACE)]), wear=dict(traveler=SW),
       does=[(2.6, 'traveler', 'attack', 'keeper', 'right'), (3.4, 'traveler', 'attack', 'keeper', 'uppercut'), (4.2, 'traveler', 'attack', 'keeper', 'slam')], title='The Eye opens', text='Back off from its sweep, then strike while it stands open.')
F.room('slam', 5.2, eye=[(0, 4.2, 2.3, -5.4), (5, 3.8, 2.1, -5)], look=[(0, 0, 1.4, -1.2)], fov=60, light=IN, cast=[keeper([0, 0], 1, 241)], walk=dict(leaper=[(0, 0, 0, -2.4), (.8, 0, 0, -2.4), (1.5, .3, 0, -3.6), (2.6, 1.3, 0, -3.2), (3.7, .4, 0, -3.5), (3.98, .4, 0, -3.5), (4.08, .4, .6, -3.5), (4.24, .4, 1.15, -3.5), (4.4, .4, .95, -3.5), (4.6, .4, 0, -3.5), (5.2, .3, 0, -3)]), aim=dict(leaper=[(0, FACE)]), wear=dict(leaper=SW),
       does=[(.5, 'leaper', 'attack', 'keeper', 'slam'), (1, end('data merge entity @e[tag=keeper,limit=1] {SlamCooldown:0}'))], title='Unbound', text='Badly hurt, it breaks its chains and slams the floor. Jump.')
F.room('glare', 4, eye=[(0, .8, 2.7, -6.7), (4, .5, 2.5, -6.7)], look=[(0, -4.5, 1.2, -2.8)], fov=58, light=IN, cast=[keeper([-3.2, 1.6], 3, 90, glare=20)], walk=inside((0, -2.4, -5.3), (.7, -2.4, -5.3), (1.6, -6.7, -6.3), (2.7, -6.7, -6.3), (4, -3, -4.4)), aim=dict(traveler=[(0, [-3.2, 2.2, 1.6]), (1.6, [-3.2, 2.2, 1.6])]), wear=dict(traveler=SW),
       title='The bared Eye', text='Near its end the Eye burns whoever it sees. Get behind a pillar.')
F.room('fall', 5.5, eye=[(0, -4, 2.2, -5.2), (5.5, -3.2, 1.9, -4.6)], look=[(0, .2, 1.4, -1.2), (2, .2, 1.2, -1), (5.5, .3, .5, -1)], fov=58, light=IN, cast=[keeper([0, 0], 3, 2)], walk=inside((0, 0, -3.4), (.5, 0, -2.3), (1.2, .2, -2.4), (2, 1.7, -3.7), (5.5, 1.7, -3.7)), aim=dict(traveler=[(0, FACE), (2, FACE), (3, [0, .4, 0])]), wear=dict(traveler=SW),
       does=[(.8, 'traveler', 'attack', 'keeper', 'down')], title='It falls', text='Its crew climbs out. Each player who fought it gets a Threshold Key.')
F.room('vault', 5.5, at=VAULT, eye=[(0, 2.7, 2.2, -4.8), (5.5, 1.5, 1.8, -3.1)], look=[(0, -.2, .9, -.2), (5.5, -.2, 1.1, -.3)], fov=60, light=IN, walk=inside((0, -.6, -4.4), (.9, -.6, -2.2)), aim=dict(traveler=[(0, [0, .7, 0])]), wear=dict(traveler=dict(mainhand='endoverhaul:trial_key')),
       does=[(-.9, end('data merge block %d %d %d {server_data:{rewarded_players:[]}}' % VAULT)), (1.3, 'traveler', 'touch', VAULT),
             (2.2, end('data modify block %d %d %d server_data.items_to_eject append value {id:"endoverhaul:rift_gate",count:1}' % VAULT))], title='The vault', text='The key opens it. Whoever fought the Keeper gets a Rift Gate.')
