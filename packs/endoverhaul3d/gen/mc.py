"""Minecraft Java item model building blocks for the endoverhaul3d pack.

A model here is a plain dict in the vanilla block/item model format. Elements live in model space 0..16 (one pixel
of a 16x16 sprite is one unit); y is up, the sprite's front faces south (+z), as builtin/generated does. Every
element is a cuboid, rotation is one axis in 22.5 degree steps: the format allows nothing else.

Pure Python (no Minecraft, no numpy) so any script can build models from it.
"""
import json, math

FACES = ('north', 'south', 'east', 'west', 'up', 'down')

# Held like a vanilla flat item (copied from item/generated and item/handheld), plus a 3D tilt in the inventory.
DISPLAY_ITEM = {
    'gui': {'rotation': [22, -32, 0], 'translation': [0, 0, 0], 'scale': [0.92, 0.92, 0.92]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [0.55, 0.55, 0.55]},
    'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [0.55, 0.55, 0.55]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
}
DISPLAY_TOOL = dict(DISPLAY_ITEM, **{
    'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4.0, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4.0, 0.5], 'scale': [0.85, 0.85, 0.85]},
})
DISPLAY_ROD = dict(DISPLAY_TOOL, **{
    'thirdperson_righthand': {'rotation': [0, 90, 55], 'translation': [0, 1.6, 0.8], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, -90, -55], 'translation': [0, 1.6, 0.8], 'scale': [0.85, 0.85, 0.85]},
    'firstperson_righthand': {'rotation': [0, 90, 25], 'translation': [0, 1.6, 0.8], 'scale': [0.68, 0.68, 0.68]},
    'firstperson_lefthand': {'rotation': [0, -90, -25], 'translation': [0, 1.6, 0.8], 'scale': [0.68, 0.68, 0.68]},
})
# A real little object (bottle, bowl, egg): shown like a block in the inventory, smaller in hand.
DISPLAY_OBJECT = dict(DISPLAY_ITEM, **{
    'gui': {'rotation': [25, -40, 0], 'translation': [0, 0, 0], 'scale': [1.0, 1.0, 1.0]},
    'thirdperson_righthand': {'rotation': [0, -40, 0], 'translation': [0, 2.5, 1], 'scale': [0.6, 0.6, 0.6]},
    'thirdperson_lefthand': {'rotation': [0, 40, 0], 'translation': [0, 2.5, 1], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_righthand': {'rotation': [0, -40, 0], 'translation': [1.13, 3.2, 1.13], 'scale': [0.7, 0.7, 0.7]},
    'firstperson_lefthand': {'rotation': [0, 40, 0], 'translation': [1.13, 3.2, 1.13], 'scale': [0.7, 0.7, 0.7]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.6, 0.6, 0.6]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
})

ROT_ANGLES = (-45, -22.5, 0, 22.5, 45)


def face(tex, uv, rotation=0, tint=None, cull=None):
    f = {'texture': '#' + tex, 'uv': [round(v, 4) for v in uv]}
    if rotation:
        f['rotation'] = rotation
    if tint is not None:
        f['tintindex'] = tint
    if cull:
        f['cullface'] = cull
    return f


def box(frm, to, faces, rotation=None, name=None, shade=True):
    """A cuboid. faces: {dir: face-dict}; only the listed faces are drawn. rotation: (origin, axis, angle)."""
    e = {'from': [round(v, 4) for v in frm], 'to': [round(v, 4) for v in to], 'faces': faces}
    if rotation:
        origin, axis, angle = rotation
        e['rotation'] = {'origin': [round(v, 4) for v in origin], 'axis': axis, 'angle': angle}
    if name:
        e['name'] = name
    if not shade:
        e['shade'] = False
    return e


def solid(frm, to, tex, uvs=None, tint=None, rotation=None, name=None, skip=()):
    """A cuboid wrapped in one texture. uvs: {dir: uv} overrides; by default each face takes its own size from the
    top-left corner of the texture (fine for plain colour swatches)."""
    (x0, y0, z0), (x1, y1, z1) = frm, to
    size = {'north': (x1 - x0, y1 - y0), 'south': (x1 - x0, y1 - y0), 'east': (z1 - z0, y1 - y0),
            'west': (z1 - z0, y1 - y0), 'up': (x1 - x0, z1 - z0), 'down': (x1 - x0, z1 - z0)}
    faces = {}
    for d in FACES:
        if d in skip:
            continue
        uv = (uvs or {}).get(d)
        if uv is None:
            w, h = size[d]
            uv = (0, 0, min(16, w), min(16, h))
        faces[d] = face(tex, uv, tint=tint)
    return box(frm, to, faces, rotation, name)


def model(textures, elements, display=None, gui_light='side', parent=None, overrides=None):
    m = {}
    if parent:
        m['parent'] = parent
    m['gui_light'] = gui_light
    m['textures'] = dict(textures)
    if 'particle' not in m['textures'] and textures:
        m['textures']['particle'] = next(iter(textures.values()))
    m['elements'] = elements
    m['display'] = display or DISPLAY_ITEM
    if overrides:
        m['overrides'] = overrides
    return m


def validate(m, name):
    """Problems the game would reject or draw wrong; [] when the model is fine."""
    errs = []
    for i, e in enumerate(m.get('elements', [])):
        for v in e['from'] + e['to']:
            if not -16 <= v <= 32:
                errs.append(f'{name}: element {i} outside -16..32')
        r = e.get('rotation')
        if r and (r['angle'] not in ROT_ANGLES or r['axis'] not in 'xyz'):
            errs.append(f'{name}: element {i} bad rotation {r}')
        if not e['faces']:
            errs.append(f'{name}: element {i} has no faces')
        for d, f in e['faces'].items():
            if d not in FACES:
                errs.append(f'{name}: element {i} bad face {d}')
            if f['texture'][1:] not in m['textures']:
                errs.append(f'{name}: element {i} face {d} texture {f["texture"]} not defined')
            if any(not 0 <= v <= 16 for v in f.get('uv', [0])):
                errs.append(f'{name}: element {i} face {d} uv outside 0..16')
    return errs


def dumps(m):
    return json.dumps(m, separators=(',', ':')) + '\n'


def ring(cx, cz, r, y0, y1, tex, uv_side, uv_top=None, steps=2, tint=None, skip=()):
    """A rough cylinder of radius r from axis-aligned boxes: one plus-shaped cross per step (steps=2 makes an
    octagon-ish column). uv_side maps onto every side face; uv_top onto the caps."""
    els = []
    for k in range(steps):
        t = (k + 0.5) / steps
        a = r * math.cos(t * math.pi / 2)
        b = r * math.sin(t * math.pi / 2)
        uvs = {d: uv_side for d in ('north', 'south', 'east', 'west')}
        if uv_top:
            uvs['up'] = uvs['down'] = uv_top
        els.append(solid((cx - a, y0, cz - b), (cx + a, y1, cz + b), tex, uvs, tint=tint, skip=skip))
    return els
