"""Writes the in-game "The Fall" for the film director (src/director): python3 film/ingame/fall.py OUT.json [key=value ...]
Places are blocks from the origin (4928.5, 0, 3168.5) in the End of seed 20261214; times are seconds."""
import json, sys

O = [4928.5, 0, 3168.5]
traveler = [  # off the rim, 97 blocks down, through a hanging lake and out of its bottom
    [0, -14, 71, 1], [.3, -12.6, 71, 1], [.6, -11.1, 71, 1], [.78, -10, 71, 1], [.88, -9.4, 70.1, 1], [1.2, -7.6, 70, 1], [1.36, -6.7, 70, 1.05], [1.46, -6.1, 69.1, 1.05], [1.6, -5.4, 69, 1.1], [1.85, -4, 69, 1.2],
    [2.05, -3, 69.9, 1.6], [2.25, -2.1, 70.2, 2.2], [2.5, -1.2, 69.6, 3], [3, 0, 66.2, 4.4], [3.5, .7, 60.6, 5.4], [4, 1, 53.2, 5.9], [5, 1, 34.6, 6], [6, 1, 14.6, 6], [7, 1, -5.6, 6],
    [8.1, 1, -28, 6], [8.35, 1, -31.4, 6], [8.8, 1, -33.8, 6], [9.6, 1, -35.8, 6], [10.6, 1, -38.2, 6], [11.4, 1, -41, 6], [11.9, 1, -43.4, 6], [12.4, 1, -46.4, 6], [13.2, 1, -52, 6]]
drifter = [[10.4, 16, -54, 34], [11.4, 11, -54, 23], [12.3, 4, -53.8, 15], [13, 1.4, -53, 7.4], [13.6, 1.2, -53.4, -1.6], [14.4, 1.6, -53, -12], [15.3, -.4, -51, -22], [16.4, -4, -47, -34], [17.6, -9, -40.5, -46],
           [19, -12, -32, -60], [21, -3, -23, -78], [23, 15, -17.5, -89], [25, 36, -14, -93], [28, 66, -10, -92]]
def beside(dx, dy, dz, late): return [[t + late, x + dx, y + dy, z + dz] for t, x, y, z in drifter]

shots = [
    dict(t=[0, 2.15], eye=[[0, 3.6, .1, 2.5], [2.15, 2.6, .5, 2.4]], eyeOf='traveler', eyeLag=.12, at=[[0, 0, .15, 0]], atOf='traveler', atLag=.06, fov=[[0, 58]]),
    dict(t=[2.15, 4.2], eye=[[0, -5, 72.6, 0], [2.05, -3.2, 71.6, 1.6]], at=[[0, 0, 0, 0]], atOf='traveler', atLag=.08, fov=[[0, 66], [2.05, 34]]),
    dict(t=[4.2, 6.3], eye=[[0, 3.6, .9, 2], [2.1, 2.7, -.5, 2.1]], eyeOf='traveler', eyeLag=.03, at=[[0, 0, 0, 0]], atOf='traveler', fov=[[0, 60]], shake=[[0, .04]]),
    dict(t=[6.3, 8.12], eye=[[0, -1.2, 3.6, 1.5], [1.82, -.8, 3, 1.1]], eyeOf='traveler', eyeLag=.03, at=[[0, .4, -4, -.6]], atOf='traveler', fov=[[0, 80], [1.82, 72]], shake=[[0, .05]]),
    dict(t=[7.9, 9.0], eye=[[0, 5.2, -26.9, 9.6], [1.1, 4.9, -27, 9.3]], at=[[0, 1, -26.2, 6]], fov=[[0, 56]], shake=[[0, 0], [.19, 0], [.25, .12], [.8, 0]]),
    dict(t=[8.9, 11.5], setup=['effect give @a minecraft:night_vision infinite 0 true'], eye=[[0, 5.6, -39.6, 9.6], [2.6, 5.3, -39.3, 9.3]], at=[[0, 0, 0, 0]], atOf='traveler', atLag=.2, fov=[[0, 56], [2.6, 48]]),
    dict(t=[11.5, 13.15], setup=['effect clear @a'], eye=[[0, 6.4, -53, -1], [1.65, 5.8, -52.8, -.4]], at=[[0, 1, -43.8, 6], [.6, 1, -45.4, 6.4], [1.65, 1.2, -51.4, 7.2]], fov=[[0, 60]]),
    dict(t=[13.05, 15.6], eye=[[0, 5, 1.7, 3.2], [2.55, 4.6, 1.6, 5.4]], eyeOf='drifter', eyeLag=.1, at=[[0, 0, .9, -.6]], atOf='drifter', fov=[[0, 54]], shake=[[0, .05], [.5, 0]]),
    dict(t=[15.6, 18.8], eye=[[0, 6.5, 2.4, 7], [3.2, 8, 3.4, 3]], eyeOf='drifter', eyeLocal=1, eyeLag=.15, at=[[0, 0, .6, 0]], atOf='drifter', fov=[[0, 58]]),
    dict(t=[18.8, 22.4], eye=[[0, 1.5, 2.6, 3.0], [3.6, 2.1, 2.7, 2.7]], eyeOf='drifter', eyeLocal=1, eyeLag=.06, at=[[0, 0, .35, 0]], atOf='traveler', fov=[[0, 50]]),
    dict(t=[22.4, 27], eye=[[0, -7, 2.6, -5], [4.6, -13, 5, -10]], eyeOf='drifter', eyeLag=.2, at=[[0, 4, -.5, 4], [4.6, 6, 0, 8]], atOf='drifter', fov=[[0, 60]]),
]

def at(x, y, z): return f'{O[0]+x:.2f} {O[1]+y:.2f} {O[2]+z:.2f}'
def burst(t, kind, x, y, z, spread, speed, n): return [t, f'execute in minecraft:the_end run particle {kind} {at(x, y, z)} {spread} {speed} {n} force']
# the splash: chips of blue and white thrown up and out, a crown of spray, and drops raining back
events = [burst(8.1, 'minecraft:block{block_state:"minecraft:light_blue_concrete"}', 1, -27.5, 6, '0.45 0.15 0.45', .9, 170), burst(8.18, 'minecraft:block{block_state:"minecraft:snow_block"}', 1, -27.3, 6, '0.9 0.1 0.9', .7, 90),
          burst(8.1, 'minecraft:block{block_state:"minecraft:light_blue_stained_glass"}', 1, -27.4, 6, '0.5 0.2 0.5', .9, 140), burst(8.1, 'minecraft:splash', 1, -27.8, 6, '1.2 0.1 1.2', .5, 900),
          burst(8.13, 'minecraft:falling_water', 1, -26.4, 6, '0.35 1.3 0.35', .2, 260), burst(8.2, 'minecraft:falling_water', 1, -26.8, 6, '1.1 0.5 1.1', .2, 260), burst(8.35, 'minecraft:splash', 1, -27.8, 6, '1.8 0.1 1.8', .4, 500)]
events += [burst(8.15 + i * .08, 'minecraft:bubble',  1, y, 6, '0.5 0.7 0.5', .15, 26) for i, y in enumerate([-29.5, -31, -32, -32.6, -33, -33.4, -33.8, -34.1, -34.4])]
events += [burst(9 + i * .16, 'minecraft:bubble_column_up',  1, -33.8 - i * .34, 6, '0.35 0.6 0.35', .08, 7) for i in range(16)]
events += [burst(11.75 + i * .07, 'minecraft:falling_water',  1, -43.4 - i * .5, 6, '0.5 0.3 0.5', 0, 26) for i in range(12)]
events += [burst(13.1, 'minecraft:end_rod', 1.4, -51, 7.4, '1.2 0.3 1.2', .06, 24)]

scene = dict(origin=O, fps=24, samples=8, shutter=.5, preroll=1.2, width=1920, height=1080, firstWait=400, wait=60, quit=1,
    gamma=1.0,
    # lamps no one sees, in the lake along the way down and under it, so the lantern seems to light the water and the rock
    setup=['time set 6000', 'kill @e[type=!player,distance=0..]'] + [f'execute in minecraft:the_end run fill {int(O[0]) + x} {y} {int(O[2]) + z} {int(O[0]) + x} {y} {int(O[2]) + z} light[level={l},waterlogged=true] replace minecraft:water' for x, y, z, l in [(1, -33, 6, 15), (4, -36, 8, 15), (1, -39, 6, 15), (-3, -37, 4, 14), (2, -42, 7, 13)]],
    actors=dict(
        drifter=dict(type='endoverhaul:void_drifter', nbt='{Large:1b,ChorusSaddle:1b}', path=drifter, **{'from': 10.4},
            spin=[[10.4, 0, 4, 12], [13, 0, 8, 6], [13.3, 0, 14, 0], [14, 0, 2, -4], [16, 0, 16, -10], [18, 0, 26, -14], [20, 0, 22, 16], [23, 0, 12, 20], [27, 0, 4, 4]]),
        small1=dict(type='endoverhaul:void_drifter', nbt='{Large:0b}', path=beside(4.6, .8, 2.4, .35), **{'from': 11}),
        small2=dict(type='endoverhaul:void_drifter', nbt='{Large:0b}', path=beside(-4.4, 1.6, 4.2, .7), **{'from': 11}),
        traveler=dict(type='player', light=6, skin='traveler.png', slim=True, path=traveler, ground=[0, 1.86], wear=dict(offhand='minecraft:lantern'),
            face=[[0, -90, 4], [2, -88, 10], [3, -80, 40], [5, -60, 30], [8, -40, 30], [9, -30, 0], [11.4, -10, 10], [13, 170, 0], [14, 170, 0]],
            spin=[[0, 0, 0, 0], [2.1, 0, 0, 0], [2.6, 0, 22, 0], [3.4, 8, 62, 6], [4.4, 0, 82, -8], [5.4, -10, 74, 8], [6.4, 6, 86, -6], [7.4, 0, 108, 4], [8.1, 0, 138, 0], [8.8, 10, 120, 8], [10, 20, 60, 10], [11.4, 10, 14, 4], [12.4, 0, -30, -4], [13.1, 0, -12, 0], [13.4, 0, 0, 0]],
            look=[[0, 0, 4], [1.6, 0, 16], [2.4, 0, 40], [3.4, 0, -10], [7, 0, -8], [8.4, 0, 10], [10, 14, -20], [12, 0, 20], [13.2, 0, 30], [14.4, 0, 10], [16, -20, -14], [18.6, 0, -6], [20, 28, 6], [21.4, -34, 4], [24, -10, -4]],
            ride='drifter', rideFrom=13.05, rideTo=99, rideEase=.3, seat=[[13, 0, 1.5, .1], [13.35, 0, .55, 0], [13.8, 0, .78, 0]])),
    shots=shots, events=sorted(events))
for a in sys.argv[2:]:
    k, v = a.split('='); scene[k] = json.loads(v if v[0] != '.' else '0' + v)
json.dump(scene, open(sys.argv[1], 'w'))
