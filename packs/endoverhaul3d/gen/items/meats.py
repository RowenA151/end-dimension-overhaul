"""Meat cut from the End's small creatures: the side of Voidfish and the curled Shellmeat tail, raw and cooked."""
import mc
import voxel
from items.gear import disp


def voidfish(ctx):
    """A side cut off the fish: thick through the flesh, thin where the dark skin wraps its back, thinnest at the tail."""
    T, grid, im = 'layer0', ctx.sprite(), ctx.image()
    dark = [[grid[y][x] and sum(im.getpixel((x, y))[:3]) < 400 for x in range(16)] for y in range(16)]
    flesh = [[bool(grid[y][x]) and not dark[y][x] for x in range(16)] for y in range(16)]
    levels = voxel.depth_levels(flesh, 2)
    els = voxel.extrude(T, grid, profile='flat', thickness=1.6, region=dark)
    els += voxel.extrude(T, grid, profile='flat', thickness=2.6, region=[[levels[y][x] >= 1 for x in range(16)] for y in range(16)])
    els += voxel.extrude(T, grid, profile='flat', thickness=3.8, region=[[levels[y][x] > 1 for x in range(16)] for y in range(16)])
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


MODELS = {'voidfish': voidfish, 'cooked_voidfish': voidfish, 'skyfin': voidfish, 'cooked_skyfin': voidfish, 'shellmeat': shellmeat, 'cooked_shellmeat': shellmeat}
