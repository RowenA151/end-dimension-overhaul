"""The Void Kelp Forest: tall kelp to climb, pods to pick, and the Kelp Bell over the tears (seed 20261214; stage.py ask "bells 3991 -1291 1")."""
from studio import Film, LOOKS
F = Film('pl_kelp', at=[3991, 60, -1291], music='kelp_between_the_leaves', bed='ambient/kelp/loop', light='low', preroll=2.8)
F.player('traveler', light=7)
F.actors['climber'] = dict({k: v for k, v in F.actors['traveler'].items() if k != 'floor'}, feel=1)  # the same player off the ground: on a tendril, in a fall
SW = dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield')
DRIFTER = 'endoverhaul:void_drifter'
DAY = dict(key=[60, 34], fill=.45, exposure=1.15)
SEA = dict(LOOKS['deep'], key=[60, 40], fill=.6, exposure=1.35)


def swim(tag, x, y, z, yaw, large=1):
    """Set down on the tears; the ground a summon looks for would be their bed."""
    return (-1, dict(do='summon', tag=tag, type=DRIFTER, at=[x, y, z], yaw=yaw, air=1, nbt=f'Large:{large}b,PersistenceRequired:1b'))


def heard(when, sound, x, y, z):
    """A sound the filmed player does not make by itself."""
    return (when, f'execute in minecraft:the_end run playsound endoverhaul:block.{sound} block @a {3991 + x} {60 + y} {z - 1291} 1')


F.room('forest', 5, eye=[(0, 3, 9, -64), (5, 2, 8, -59)], look=[0, 4, -20], fov=58, light=DAY, walk=dict(traveler=[(0, -1, -49), (5, 1, -34)]), wear=dict(traveler=SW),
       title='Void Kelp Forest', text='Tall kelp stands on the islands and hangs under them.')
F.room('arch', 4, eye=[(0, -54.4, -.2, -18), (4, -54.2, -.2, -17.4)], look=[-50.4, -.6, -11], fov=62, light=DAY, walk=dict(traveler=[(0, -52.2, -3, -8), (4, -53.4, -3, -14.8)]), aim=dict(traveler=[(0, [-52.4, -1.4, -14]), (1.5, [-54, -1.4, -20]), (4, [-55.5, -1.4, -24])]), wear=dict(traveler=SW),
       title='Runners', text='Stems of Tendril Mat arch over the ground. Walk right through the curtain.')
F.room('climb', 5, eye=[(0, 42.4, 6, 38), (5, 42.4, 12.5, 38)], look=[(0, 37, 6, 41), (5, 37, 13.5, 41)], fov=62, light=DAY, walk=dict(climber=[(0, 37, 4, 41), (5, 37, 12.5, 41)]), aim=dict(climber=[(0, [34, 8, 40]), (5, [34, 16.5, 40])]),
       does=[heard(.3 + .6 * i, 'driftvine.step', 37, 5 + i, 41) for i in range(8)],
       title='Climb it', text='A tendril hangs from the crown of the tall kelp. Climb it like a ladder.')
F.room('land', 4, eye=[(0, -53.4, -1.2, 17.8), (4, -53.2, -1.2, 17.4)], look=[(0, -50, 9, 13), (.5, -50, 7.5, 13), (1.4, -50, -1.2, 13), (4, -50.4, -1.4, 12.8)], fov=60, light=DAY,
       walk=dict(climber=[(0, -50, 15, 13), (.4, -50, 11.5, 13), (.8, -50, 5.5, 13), (1.2, -50, -3, 13), (1.21, -50, -3, 13), (2.4, -50, -3, 13), (4, -51.4, -3, 11.4)]), aim=dict(climber=[(0, [-55, -3, 15]), (2.2, [-55, -2, 15]), (4, [-56, -1, 9])]), does=[heard(1.2, 'void_moss.fall', -50, -3, 13)],
       title='Soft landing', text='Tendril Mat takes most of the harm out of a fall.')
F.room('pods', 4, eye=[(0, -60.6, -.8, -15.8), (4, -60.8, -.8, -16.2)], look=[-61.2, -1.1, -20], fov=58, light=DAY, walk=dict(traveler=[(0, -58.8, -21), (1, -60.7, -20.2)]), aim=dict(traveler=[(0, [-62, -.6, -20])]),
       does=[(-1.1, dict(do='setting', name='kelpMotes', value=.3)), *[(-1, f'execute in minecraft:the_end run setblock 3929 {y} -1311 endoverhaul:void_tendril[pods=true]') for y in (61, 60, 59)], (1.8, 'traveler', 'swing'), (1.8, 'traveler', 'touch', (3929, 59, -1311))], title='Tendril Pods', text='Pick the glowing pods by hand. The tendril stays.')
F.room('bell', 5, eye=[(0, 24, -66.5, -29.5), (5, 24, -67.5, -29.5)], look=[(0, 23.4, -63, -22), (5, 23.4, -67, -22)], fov=72, light=dict(DAY, exposure=1.3), walk=dict(climber=[(0, 24, -61, -23), (5, 24, -69, -23)]), aim=dict(climber=[(0, [27, -61, -20]), (5, [27, -69, -20])]),
       does=[heard(.3 + .6 * i, 'driftvine.step', 24, -61 - i, -23) for i in range(8)],
       title='The Kelp Bell', text='A ring of long tendrils hangs under a big island. Each one is a way up.')
F.room('lure', 5, at=[4026, -56, -1266], eye=[(0, -4.6, 3.6, 10), (5, -4.2, 3.3, 9.3)], look=[-4, 1, -.5], fov=58, light=SEA, walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, [-9, -1, -2])]), wear=dict(traveler=dict(mainhand='endoverhaul:tendril_pods')),
       does=[swim('a', 26.6, -115.6, 24, 270), swim('b', 28.5, -115.6, 18.5, 315)],
       title='Drifter and pods', text='Void Drifters gather on the tears below, and follow whoever holds Tendril Pods.')
