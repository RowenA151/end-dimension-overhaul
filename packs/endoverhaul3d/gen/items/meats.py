"""Meat cut from the End's small creatures: the Voidfish steak and the curled Shellmeat tail, raw and cooked."""
import mc
import voxel
from items.gear import disp, sbox


def voidfish(ctx):
    """A steak cut straight across the fish: a slab of flesh in a band of skin, the backbone's cut end in the middle."""
    T, grid = 'layer0', ctx.sprite()
    edge = voxel.depth_levels(grid, 2)
    skin = [[edge[y][x] == 1 for x in range(16)] for y in range(16)]
    flesh = [[edge[y][x] > 1 for x in range(16)] for y in range(16)]
    els = voxel.extrude(T, grid, profile='flat', thickness=4.8, region=skin)
    els += voxel.extrude(T, grid, profile='flat', thickness=4.2, region=flesh)
    els += [sbox(T, 7, 7, 10, 8, 5.6, 10.4), sbox(T, 8, 6, 9, 9, 5.55, 10.45)]  # the bone, a cross
    return mc.model({T: ctx.layer0}, els, display=disp(mc.DISPLAY_ITEM, gui={
        'rotation': [22, -36, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]}))


def shellmeat(ctx):
    """A tail curled on itself, round in section, one plate of shell still standing off it near the tip."""
    T, grid, im = 'layer0', ctx.sprite(), ctx.image()
    shell = [[False] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            r, g, b, a = im.getpixel((x, y))
            shell[y][x] = a > 25 and y > 8 and g > b + 30 and g >= r - 12  # its yellow-green, raw or cooked
    levels = voxel.depth_levels(grid, 3)
    els = []
    for lv, half in ((1, 1.3), (2, 2.4), (3, 2.9)):
        band = [[levels[y][x] >= lv for x in range(16)] for y in range(16)]
        els += voxel.extrude(T, grid, profile='flat', thickness=2 * half, region=band)
    els += voxel.extrude(T, grid, profile='flat', thickness=6.8, region=shell)
    return mc.model({T: ctx.layer0}, els, display=disp(mc.DISPLAY_ITEM, gui={
        'rotation': [22, -36, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]}))


MODELS = {'voidfish': voidfish, 'cooked_voidfish': voidfish, 'shellmeat': shellmeat, 'cooked_shellmeat': shellmeat}
