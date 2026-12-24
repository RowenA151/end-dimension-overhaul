"""The Eyrie: the land round it, its broken Spire, a crystal tower and its lift, the nest and the Eyrie Vault (seed 20261214, domain 0 0).
Everything is counted from the Spire's foot; the portal lies toward -z, the nest toward +z."""
from studio import Film, LOOKS
X, Y, Z = 4000, 60, 3634
F = Film('pl_eyrie', at=[X, Y, Z], music='domain_what_sleeps', light='low')
F.player('traveler', light=7)
F.actors['rider'] = {k: v for k, v in F.actors['traveler'].items() if k != 'floor'}  # the same player in a lift, off the ground
F.actors['sovereign'] = dict(type='endoverhaul:cluster_dragon', nbt='{Health:120f}')  # hurt, so that a crystal's beam finds it
OPEN = dict(LOOKS['low'], fill=.5, exposure=1.2)
SHADE = dict(OPEN, fill=.7, exposure=1.45)  # the nest lies in its hill's own shade
SW = dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield')
VAULT = (3990, 81, 3637)
END = 'execute in minecraft:the_end run '
# the stage clears the towers' own End Crystals away with everything else
CRYSTALS = [(f'crystal{i}', 'minecraft:end_crystal', [x - X, y - Y, z - Z], 0, 'ShowBottom:0b') for i, (x, y, z) in enumerate(
    [(4060, 107, 3616), (4072, 98, 3662), (4079, 104, 3651), (3924, 101, 3616), (4070, 122, 3631), (3941, 95, 3718), (3919, 119, 3662), (3919, 113, 3684), (4081, 116, 3684), (4074, 110, 3705)])]
ASLEEP = ('dragon', 'endoverhaul:cluster_dragon', [0, 14, 38], 0, f'Perch:[I;{X},74,3672],Resting:1b,DragonPhase:7')
AWAKE = ('dragon', 'endoverhaul:cluster_dragon', [0, 14, 38], 0, f'Perch:[I;{X},74,3672],DragonPhase:7')
LIVES = [(-1.1, 'endoverhaul domain set 0 0 active')]

F.room('eyrie', 4.5, eye=[(0, -52, 33, -36), (4.5, -47, 31, -32)], look=[0, 17, 14], fov=62, light=OPEN, cast=CRYSTALS, does=LIVES,
       walk=dict(sovereign=[(0, -46, 33, 14), (4.5, 16, 30, -30)]), aim=dict(sovereign=[(0, [-320, 15, 215])]), title='The Eyrie', text='Crystal towers stand round a Spire and a nest on a hill.')
F.room('spire', 4, eye=[(0, 3.2, 2.6, -25), (4, 2.8, 2.5, -24)], look=[-.4, 9.6, 0], fov=80, light=OPEN, cast=CRYSTALS, does=LIVES, walk=dict(traveler=[(0, -2.6, 4, -20), (2.8, -2.2, 4, -14), (4, -1.6, 4, -12.6)]), aim=dict(traveler=[(0, [0, 3, 0]), (1.4, [0, 3, 0]), (2.4, [0, 24, 0])]), wear=dict(traveler=SW),
       title='The Eyrie Spire', text='It is broken in two. The upper half hangs in the air.')
F.room('lift', 4, eye=[(0, -.8, 13.4, -1.6), (1.7, -.8, 14, -1.6), (1.7, 3, 20.6, 2), (4, 2.8, 20.6, 1.8)], look=[(0, 1, 10, 0), (.6, 1, 10, 0), (1.7, 1, 15, 0), (1.7, .5, 19.4, -1), (4, .5, 19.4, -1)], fov=75, light=dict(OPEN, lamp=[.7, .5, .35], glow=.8), does=LIVES,
       walk=dict(rider=[(0, 1, 9, 0), (.6, 1, 9, 0), (1.7, 1, 17, 0), (1.7, 1, 19, 0), (1.9, 1, 19.9, 0), (2.2, 1, 19, 0), (2.8, 1, 19, 0), (4, .2, 19, .8)]), aim=dict(rider=[(0, [3, 16, -2]), (1.7, [3, 16, -2]), (1.7, [1.4, 20.6, 3]), (2.6, [1.4, 20.6, 3]), (3.4, [-3, 21, 2])]), wear=dict(rider=SW),
       text='A Lift Pad carries you across the gap.')
F.room('beam', 4, eye=[(0, 43, 9, -26), (.7, 43, 9, -26), (2.9, 44, 48, -26), (4, 45, 48.4, -25)], look=[(0, 53, 8, -18), (.5, 53, 9, -18), (2.7, 53, 48, -18), (3.4, 56, 47, -18), (4, 56, 47, -18)], fov=62, light=OPEN, cast=CRYSTALS, does=LIVES,
       walk=dict(rider=[(0, 50, 4, -18), (.4, 52, 5, -18), (2.6, 52, 46, -18), (2.9, 52.8, 48.4, -18), (3.4, 55.6, 46, -18), (4, 56, 46, -18)]), aim=dict(rider=[(0, [60, 60, -18]), (2.4, [60, 60, -18]), (3, [62, 47, -18])]), wear=dict(rider=SW),
       title='A crystal tower', text='The gravity crystal at its foot turns you over and lifts you up.')
F.room('crystal', 4.5, eye=[(0, 51, 49, -20.6), (4.5, 51.6, 48.6, -20.4)], look=[60, 48, -18.6], fov=66, light=OPEN, cast=CRYSTALS, does=LIVES, walk=dict(rider=[(0, 56, 46, -17)], sovereign=[(0, 100, 57, -44), (4.5, 77, 54, -36)]),
       aim=dict(rider=[(0, [60, 48, -18]), (1, [60, 48, -18]), (1.8, [88, 55, -40]), (4.5, [77, 54, -36])], sovereign=[(0, [300, 57, -114])]), wear=dict(rider=SW), text='The End Crystal up here heals the dragon until you break it.')
F.room('nest', 4.5, eye=[(0, 3, 20.4, 17), (4.5, 2.6, 20.6, 18.6)], look=[-.4, 16, 36], fov=56, light=SHADE, cast=[*CRYSTALS, ASLEEP], preroll=.5, does=LIVES, walk=dict(traveler=[(0, -.6, 14, 24.8), (2.2, -.8, 16, 27.4), (4.5, -.8, 16, 27.4)]), aim=dict(traveler=[(0, [0, 17, 38])]), wear=dict(traveler=SW),
       title='The nest', text='The Eyrie Sovereign rests here, and watches who comes.')
F.room('warn', 4.5, eye=[(0, 3.6, 21.8, 25.6), (4.5, 3.2, 21.6, 26.2)], look=[-1, 16.6, 35], fov=66, light=SHADE, cast=[*CRYSTALS, AWAKE], preroll=1.6, does=LIVES, walk=dict(traveler=[(0, -1.6, 17, 31), (1.6, -1.6, 17, 31), (2.4, -1.8, 17, 29.6), (4.5, -1.8, 17, 29.4)]), aim=dict(traveler=[(0, [0, 18, 36])]), wear=dict(traveler=SW),
       text='Come too close and it roars. Hurt it and the fight begins.')
F.room('vault', 5.5, eye=[(0, -8.4, 22.5, 4.9), (5.5, -8.5, 22.4, 4.7)], look=[-9.7, 21.5, 2.6], fov=74, light=dict(OPEN, key=[40, 40], lamp=[.7, .5, .35], glow=.8), walk=dict(rider=[(0, -7.2, 20, 2.4), (.8, -8.3, 20, 1.9)]), aim=dict(rider=[(0, [-10, 21.5, 3])]), wear=dict(rider=dict(mainhand='endoverhaul:dragon_scale')),
       does=[(-1.1, 'endoverhaul domain set 0 0 active'), (-1, END + 'data merge block %d %d %d {server_data:{rewarded_players:[],items_to_eject:[],state_updating_resumes_at:0L}}' % VAULT), (1.2, 'endoverhaul domain set 0 0 slain'), (1.3, 'rider', 'touch', VAULT), (1.6, 'endoverhaul domain set 0 0 active')],
       title='The Eyrie Vault', text='Once the dragon is dead, a Dragon Scale opens it.')
