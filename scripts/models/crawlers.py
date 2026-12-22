"""The Chorus Crawler: hand-sized, segmented and many-legged, its husk the pale purple of popped chorus, a faint violet
glow along its joints, no eyes to speak of. Its abdomen (abdomen_swell) swells when it carries a load; the renderer
scales that bone. A nymph uses the same model at half size with a paler skin.

The hunting Crawlers have a script each: seam_crawler.py, chime_crawler.py and chainbound_crawler.py (shared parts in
crawler_kit.py, shared clips in crawler_clips.py).
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix


def leg(m, parent, name, s, hip, yaw, segs, mats, yaw_sign=1):
    """A jointed leg on side s (+1 / -1): segs = [(length, thickness, rest z-angle)], each a bone hinged at the end of
    the last. Angles are degrees above horizontal (negative = down). Returns the bone names, hip first.
    yaw: degrees the leg swings, negative toward the front with yaw_sign -1 (GeckoLib negates a geo's Y rotation, so
    with the old yaw_sign 1 a negative yaw swings the leg back)."""
    names = []
    x, y, z = hip
    par = parent
    prev = 0
    for i, (ln, th, ang) in enumerate(segs):
        rel = ang - prev
        b = m.bone(f'{name}_{i + 1}', par, pivot=(x, y, z), rotation=(0, yaw * yaw_sign * s if i == 0 else 0, -rel * s))
        x0 = x if s > 0 else x - ln
        b.cube((x0, y - th / 2, z - th / 2), (ln, th, th), mats[min(i, len(mats) - 1)])
        names.append(b.name)
        par = b
        x = x + ln * s
        prev = ang
    return names


# ---------------- Chorus Crawler ----------------
def chorus(skin, tex):
    m = Model('chorus_crawler', bounds=(1, 0.6, 0.2))
    husk_c, dark_c = skin
    husk = Material(husk_c, var=10, edge=0.3, specks=((mix(husk_c, (255, 255, 255, 255), 0.35), 0.08), (dark_c, 0.08)))
    plate = Material(mix(husk_c, dark_c, 0.3), var=8, edge=0.35, stripes=(dark_c, 3, 'u'))
    joint = Material(hexc('6a2fb0'), var=6, edge=0, glow=(170, 90, 255, 255))
    belly = Material(mix(husk_c, (255, 240, 255, 255), 0.25), var=8, edge=0.2,
                     fn=lambda f, x, y, w, h, r: (200, 120, 255, 255) if (y % 3 == 1 and f != 'down') else None)
    belly_glow = Material(hexc('9b5ce0'), var=6, edge=0, glow=(190, 120, 255, 255))
    leg_m = Material(mix(husk_c, dark_c, 0.45), var=6, edge=0.1)

    root = m.bone('root')
    body = m.bone('body', root, pivot=(0, 3, 0))
    head = m.bone('head', body, pivot=(0, 3, -2.5))
    head.box((0, 3.1, -4.2), (3.4, 2.2, 3), husk)
    head.box((0, 4.3, -4.0), (2.6, 0.4, 2.4), plate)
    for s in (-1, 1):
        md = m.bone(f'mandible_{"left" if s > 0 else "right"}', head, pivot=(0.9 * s, 2.4, -5.6))
        md.box((1.0 * s, 2.3, -6.3), (0.6, 0.6, 1.6), plate)
        an = m.bone(f'antenna_{"left" if s > 0 else "right"}', head, pivot=(0.8 * s, 4.1, -5.4), rotation=(-35, 20 * s, 0))
        an.box((0.8 * s, 4.1, -7.4), (0.3, 0.3, 4), plate)
    body.box((0, 3.2, -2.1), (2.4, 1.8, 1.0), joint)
    th = m.bone('thorax', body, pivot=(0, 3, -1))
    th.box((0, 3.3, -0.3), (4.2, 2.6, 3.2), husk)
    th.box((0, 4.75, -0.3), (3.6, 0.5, 2.6), plate)
    body.box((0, 3.3, 1.6), (2.6, 2.0, 1.0), joint)
    ab = m.bone('abdomen', body, pivot=(0, 3.4, 2))
    sw = m.bone('abdomen_swell', ab, pivot=(0, 3.4, 2.2))
    sw.box((0, 3.6, 4.4), (5, 3.6, 4.6), belly)
    sw.box((0, 5.5, 4.4), (4, 0.4, 3.8), plate)
    sw.box((0, 3.6, 6.8), (3.2, 2.4, 0.6), belly_glow)
    legs = []
    for i, (z, yaw) in enumerate(((-3.4, -35), (-1.4, -10), (0.4, 15), (2.0, 40))):
        for s in (1, -1):
            nm = f'leg_{"left" if s > 0 else "right"}_{i + 1}'
            legs.append(leg(m, th if i < 3 else ab, nm, s, (1.8 * s, 3.2, z), yaw, [(2.6, 0.7, 35), (3.4, 0.6, -65)], [leg_m, leg_m], yaw_sign=-1))

    a = m.anim('idle', 3)
    a.wave('abdomen', 'scale', (0.03, 0.05, 0.03), cycles=2, base=(1, 1, 1))
    a.wave('antenna_left', 'rotation', (8, 6, 0), cycles=2)
    a.wave('antenna_right', 'rotation', (8, -6, 0), cycles=2, phase=0.3)
    a.wave('mandible_left', 'rotation', (0, 8, 0), cycles=3)
    a.wave('mandible_right', 'rotation', (0, -8, 0), cycles=3)

    a = m.anim('walk', 0.5)
    for i in range(4):
        for s in (1, -1):
            nm = f'leg_{"left" if s > 0 else "right"}_{i + 1}'
            ph = 0.5 * ((i + (0 if s > 0 else 1)) % 2)
            a.wave(f'{nm}_1', 'rotation', (0, 22, 0), phase=ph)
            a.wave(f'{nm}_1', 'rotation', (0, 22, -10 * s), phase=ph) if False else None
            a.wave(f'{nm}_2', 'rotation', (0, 0, -14 * s), phase=ph + 0.25)
    a.wave('body', 'position', (0, 0.2, 0), cycles=2)
    a.wave('abdomen', 'rotation', (0, 6, 0))
    a.wave('antenna_left', 'rotation', (10, 0, 0), cycles=2)
    a.wave('antenna_right', 'rotation', (10, 0, 0), cycles=2, phase=0.5)

    # T11: climbing a stalk: the body upright against it, legs reaching up in pairs and gripping, the abdomen swaying.
    a = m.anim('climb', 0.7)
    for i in range(4):
        for s in (1, -1):
            nm = f'leg_{"left" if s > 0 else "right"}_{i + 1}'
            ph = 0.5 * ((i + (0 if s > 0 else 1)) % 2)
            a.wave(f'{nm}_1', 'rotation', (0, 26, -16 * s), phase=ph, base=(0, 0, -18 * s))
            a.wave(f'{nm}_2', 'rotation', (0, 0, 18 * s), phase=ph + 0.25, base=(0, 0, 20 * s))
    a.rot('body', (0, (-80, 0, 0)), (0.7, (-80, 0, 0)))
    a.pos('body', (0, (0, 2.5, -1.5)), (0.7, (0, 2.5, -1.5)))
    a.wave('body', 'position', (0, 0.3, 0), cycles=2, base=(0, 2.5, -1.5))
    a.wave('abdomen', 'rotation', (0, 8, 0), phase=0.25)
    a.wave('head', 'rotation', (6, 0, 0), cycles=2, base=(10, 0, 0))
    a.wave('antenna_left', 'rotation', (12, 8, 0), cycles=2)
    a.wave('antenna_right', 'rotation', (12, -8, 0), cycles=2, phase=0.5)

    # T11: the cling-and-chew harvest: legs splayed and gripping, head down into the plant, mandibles working fast.
    a = m.anim('chew', 0.8)
    for i in range(4):
        for s in (1, -1):
            nm = f'leg_{"left" if s > 0 else "right"}_{i + 1}'
            a.rot(f'{nm}_1', (0, (0, 0, -22 * s)), (0.8, (0, 0, -22 * s)))
            a.wave(f'{nm}_2', 'rotation', (0, 0, 4 * s), cycles=2, phase=0.1 * i, base=(0, 0, 25 * s))
    a.wave('head', 'rotation', (9, 0, 0), cycles=4, base=(30, 0, 0))
    a.wave('mandible_left', 'rotation', (0, 30, 0), cycles=8, base=(0, 12, 0))
    a.wave('mandible_right', 'rotation', (0, -30, 0), cycles=8, base=(0, -12, 0))
    a.wave('body', 'rotation', (3, 0, 0), cycles=4, base=(14, 0, 0))
    a.wave('abdomen', 'scale', (0.04, 0.07, 0.04), cycles=4, base=(1, 1, 1))
    a.wave('antenna_left', 'rotation', (6, 0, 0), cycles=4, base=(25, 0, 0))
    a.wave('antenna_right', 'rotation', (6, 0, 0), cycles=4, phase=0.5, base=(25, 0, 0))

    # T11: the slow weave that settles a block: the abdomen curled under, front legs drawing threads in turn.
    a = m.anim('weave', 2.4)
    a.rot('body', (0, (18, 0, 0)), (2.4, (18, 0, 0)))
    a.wave('abdomen', 'rotation', (6, 10, 0), base=(-30, 0, 0))
    a.wave('abdomen_swell', 'scale', (0.05, 0.05, 0.05), cycles=2, base=(1, 1, 1))
    for i, s in ((1, 1), (1, -1), (2, 1), (2, -1)):
        nm = f'leg_{"left" if s > 0 else "right"}_{i}'
        ph = 0.0 if (i + (s > 0)) % 2 else 0.5
        a.wave(f'{nm}_1', 'rotation', (0, 30, 20 * s), phase=ph, base=(0, -10, 10 * s))
        a.wave(f'{nm}_2', 'rotation', (0, 0, -25 * s), phase=ph + 0.2)
    for i in (3, 4):
        for s in (1, -1):
            nm = f'leg_{"left" if s > 0 else "right"}_{i}'
            a.rot(f'{nm}_1', (0, (0, 0, -15 * s)), (2.4, (0, 0, -15 * s)))
    a.wave('head', 'rotation', (4, 8, 0), base=(20, 0, 0))
    a.wave('antenna_left', 'rotation', (4, 0, 0), cycles=2, base=(-20, 0, 0))
    a.wave('antenna_right', 'rotation', (4, 0, 0), cycles=2, phase=0.5, base=(-20, 0, 0))

    # T11: an idle moment: it grooms its antennae with its front legs.
    a = m.anim('groom', 1.6, loop=False)
    for s, side in ((1, 'left'), (-1, 'right')):
        a.rot(f'leg_{side}_1_1', (0, (0, 0, 0)), (0.3, (0, -40, 45 * s)), (0.6, (0, -30, 55 * s)), (0.9, (0, -40, 45 * s)),
              (1.2, (0, -30, 55 * s)), (1.6, (0, 0, 0)))
        a.rot(f'antenna_{side}', (0, (0, 0, 0)), (0.3, (40, 0, 0)), (1.2, (40, 0, 0)), (1.6, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (0.3, (25, 0, 0)), (1.2, (25, 0, 0)), (1.6, (0, 0, 0)))

    a = m.anim('tend', 1.2)
    a.rot('head', (0, (25, 0, 0)), (1.2, (25, 0, 0)))
    a.wave('head', 'rotation', (6, 0, 0), cycles=4, base=(25, 0, 0))
    a.wave('mandible_left', 'rotation', (0, 22, 0), cycles=6, base=(0, 10, 0))
    a.wave('mandible_right', 'rotation', (0, -22, 0), cycles=6, base=(0, -10, 0))
    a.wave('abdomen', 'rotation', (-8, 0, 0), cycles=2, base=(-8, 0, 0))
    a.wave('abdomen', 'scale', (0.05, 0.08, 0.05), cycles=4, base=(1, 1, 1))
    a.wave('body', 'rotation', (2, 0, 0), cycles=4, base=(10, 0, 0))

    a = m.anim('hop', 0.4, loop=False)
    a.scale('root', (0, (1, 1, 1)), (0.05, (1.3, 0.5, 1.3)), (0.12, (0.6, 1.4, 0.6)), (0.25, (1.05, 0.95, 1.05)), (0.4, (1, 1, 1)))
    for i in range(4):
        for s in (1, -1):
            nm = f'leg_{"left" if s > 0 else "right"}_{i + 1}'
            a.rot(f'{nm}_1', (0, (0, 0, 0)), (0.1, (0, 0, -30 * s)), (0.4, (0, 0, 0)))

    a = m.anim('hatch', 1.4, loop=False)
    a.scale('root', (0, (0.3, 0.1, 0.3)), (0.4, (0.8, 0.6, 0.8)), (0.7, (1.1, 1.1, 1.1)), (1.0, (0.95, 0.95, 0.95)), (1.4, (1, 1, 1)))
    for i in range(4):
        for s in (1, -1):
            nm = f'leg_{"left" if s > 0 else "right"}_{i + 1}'
            a.rot(f'{nm}_1', (0, (0, 0, -70 * s)), (0.6, (0, 0, -70 * s)), (1.0, (0, 0, --10 * s)), (1.4, (0, 0, 0)))
    a.rot('antenna_left', (0, (60, 0, 0)), (0.9, (60, 0, 0)), (1.4, (0, 0, 0)))
    a.rot('antenna_right', (0, (60, 0, 0)), (1.0, (60, 0, 0)), (1.4, (0, 0, 0)))

    a = m.anim('enter_hive', 0.8, loop=False)
    a.rot('body', (0, (0, 0, 0)), (0.3, (20, 0, 0)), (0.8, (20, 0, 0)))
    a.scale('root', (0, (1, 1, 1)), (0.3, (0.9, 1.05, 1.1)), (0.8, (0.2, 0.2, 0.2)))
    a.pos('root', (0, (0, 0, 0)), (0.8, (0, 0, -6)))

    a = m.anim('hurt', 0.35, loop=False)
    a.rot('body', (0, (0, 0, 0)), (0.07, (-14, 0, 10)), (0.35, (0, 0, 0)))
    a.scale('abdomen', (0, (1, 1, 1)), (0.07, (1.15, 0.85, 1.15)), (0.35, (1, 1, 1)))

    a = m.anim('death', 1.0, loop='hold')
    a.rot('root', (0, (0, 0, 0)), (0.4, (0, 0, 120)), (0.6, (0, 0, 180)), (1.0, (0, 0, 180)))
    a.pos('root', (0, (0, 0, 0)), (0.4, (0, 4, 0)), (0.6, (0, 6.5, 0)), (1.0, (0, 6.5, 0)))
    for i in range(4):
        for s in (1, -1):
            nm = f'leg_{"left" if s > 0 else "right"}_{i + 1}'
            a.rot(f'{nm}_1', (0, (0, 0, 0)), (0.6, (0, 0, -40 * s)), (1.0, (0, 0, -50 * s)))
            a.rot(f'{nm}_2', (0, (0, 0, 0)), (1.0, (0, 0, --40 * s)))
    m.write(texture_name=tex)
    return m


chorus((hexc('b48fc0'), hexc('6e4a7e')), 'chorus_crawler')
chorus((hexc('e2cdea'), hexc('a98bb5')), 'chorus_crawler_nymph')
