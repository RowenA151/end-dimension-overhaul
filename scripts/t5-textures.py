#!/usr/bin/env python3
"""T5 small-fixes textures (2026-12-16): mob effect icons, the Draconic Compass, the Potion Clump's 3D model
textures, the Stabilised Chorus Fruit recolour and the five vault palettes.

Usage: python3 scripts/t5-textures.py <vanilla-assets-dir> [out-assets-dir]
  vanilla-assets-dir: an unpacked client resources jar's assets/minecraft (vault, compass and chorus fruit textures)
  out-assets-dir:     defaults to src/main/resources/assets/endoverhaul
"""
import colorsys
import math
import os
import sys

from PIL import Image

VAN = sys.argv[1] if len(sys.argv) > 1 else '/tmp/vanilla/assets/minecraft'
OUT = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul')


def hexc(h, a=255):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(len(a)))


def ramp(cols, t):
    """A colour from a list of stops at t in 0..1."""
    t = max(0.0, min(1.0, t))
    n = len(cols) - 1
    i = min(n - 1, int(t * n))
    return lerp(cols[i], cols[i + 1], t * n - i)


def save(img, rel):
    p = os.path.join(OUT, 'textures', rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


# ---------------------------------------------------------------------------------------------------------------
# Mob effect icons: 18x18, a filled shape per effect, shaded light top-left to dark bottom-right, a dark outline.
# ---------------------------------------------------------------------------------------------------------------
OUTLINE = hexc(0x1A0F24)
C = 8.5  # icon centre


def icon(shape, cols, extra=None):
    """shape(x, y) -> None or t (0..1 shade index into cols); extra(img) draws details on top."""
    img = Image.new('RGBA', (18, 18), (0, 0, 0, 0))
    filled = set()
    for y in range(18):
        for x in range(18):
            t = shape(x, y)
            if t is None:
                continue
            # light from the top-left
            light = ((x - C) + (y - C)) / 34.0
            img.putpixel((x, y), ramp(cols, max(0, min(1, t + light))))
            filled.add((x, y))
    for y in range(18):
        for x in range(18):
            if (x, y) in filled:
                continue
            if any((x + dx, y + dy) in filled for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), OUTLINE)
    if extra:
        extra(img)
    return img


def polar(x, y):
    dx, dy = x - C, y - C
    return math.hypot(dx, dy), math.atan2(dy, dx)


PURPLE = [hexc(0xE9D2FF), hexc(0xB57AF0), hexc(0x7A3FB0), hexc(0x3E1C63)]
VOID = hexc(0x0D0716)
STAR = hexc(0x8EF2E6)


def phase(rings, half=False):
    """The Dimensional Phase family: an End-portal eye of `rings` rings; half dims one side."""
    bands = {1: [(5.0, 8.2)], 2: [(6.0, 8.2), (2.6, 4.3)], 3: [(6.4, 8.2), (3.9, 5.3), (1.4, 2.7)]}[rings]

    def shape(x, y):
        r, a = polar(x, y)
        for lo, hi in bands:
            if lo <= r <= hi:
                swirl = 0.18 * math.sin(3 * a + r * 0.9)  # a turning portal's bands
                t = 0.15 + swirl + (r - lo) / (hi - lo) * 0.35
                return t
        if r < bands[0][0]:
            return 1.0  # filled with the void core below
        return None

    def extra(img):
        for y in range(18):
            for x in range(18):
                r, _ = polar(x, y)
                inside = r < bands[0][0] and not any(lo <= r <= hi for lo, hi in bands[1:])
                if inside:
                    img.putpixel((x, y), VOID)
        for sx, sy in ((7, 7), (10, 9), (8, 11), (6, 10)):
            r, _ = polar(sx, sy)
            if r < bands[-1][0] if rings > 1 else r < bands[0][0] - 0.5:
                img.putpixel((sx, sy), STAR)
        if rings == 1:
            for sx, sy in ((7, 7), (10, 9), (8, 11)):
                img.putpixel((sx, sy), STAR)
        if half:
            # half a charge: the right half of the ring is spent, a dull grey
            for y in range(18):
                for x in range(9, 18):
                    c = img.getpixel((x, y))
                    if c[3] and c != OUTLINE and c != VOID and c != STAR:
                        g = int(0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2])
                        img.putpixel((x, y), (g // 2 + 30, g // 2 + 26, g // 2 + 40, 255))
    return icon(shape, PURPLE, extra)


def destabilised():
    """A shattered End-crystal diamond: shards pushed apart along two cracks."""
    cols = [hexc(0xFFC4E8), hexc(0xF05CB4), hexc(0xA8236E), hexc(0x4A0F33)]

    def shape(x, y):
        dx, dy = x - C, y - C
        # shards move outward from the centre by quadrant
        ox = 1 if dx > 0 else -1
        oy = 1 if dy > 0 else -1
        sx, sy = dx - ox * 0.9, dy - oy * 0.9
        if abs(sx) + abs(sy) > 7.2:
            return None
        if abs(sx) < 0.6 or abs(sy) < 0.6:
            return None  # the cracks
        return 0.2 + (abs(sx) + abs(sy)) / 7.2 * 0.4

    def extra(img):
        for p in ((8, 8), (9, 9), (8, 9), (9, 8)):
            img.putpixel(p, hexc(0xFFF0FA))
    return icon(shape, cols, extra)


def ascent():
    """Two wing-chevrons climbing: Ascent's lift."""
    cols = [hexc(0xFFFFFF), hexc(0xBFF4F7), hexc(0x5FB8D0), hexc(0x24506E)]

    def chevron(x, y, top):
        dy = y - top
        return 0 <= dy - abs(x - C) * 0.85 <= 2.6 and abs(x - C) <= 7.5

    def shape(x, y):
        if chevron(x, y, 1.5) or chevron(x, y, 7.5):
            return 0.1 + (y / 18) * 0.4
        if 8 <= x <= 9 and 12 <= y <= 16:
            return 0.4
        return None
    return icon(shape, cols)


def drifting():
    """A floating feather: Drifting's low gravity."""
    cols = [hexc(0xF4FDFF), hexc(0xB9E8F5), hexc(0x6FB3D6), hexc(0x2B5A80)]
    ang = math.radians(-45)

    def shape(x, y):
        dx, dy = x - C, y - C
        u = dx * math.cos(ang) - dy * math.sin(ang)  # along the feather
        v = dx * math.sin(ang) + dy * math.cos(ang)
        if abs(u) > 7.8:
            return None
        width = 3.4 * math.sqrt(max(0, 1 - (u / 8.0) ** 2)) * (1.0 if u < 3 else 0.8)
        if abs(v) <= width:
            if abs(v) < 0.5:
                return 0.75  # the spine
            # barbs
            return 0.15 + 0.25 * ((int(u * 1.4 + abs(v)) % 2))
        return None

    def extra(img):
        for p in ((2, 3), (4, 1), (15, 13)):
            img.putpixel(p, hexc(0xD8F6FF))
    return icon(shape, cols, extra)


def weight():
    """A heavy End-stone weight with its handle, pulling down."""
    cols = [hexc(0xC9C2D8), hexc(0x7D7391), hexc(0x4A4060), hexc(0x221B30)]

    def shape(x, y):
        # handle: a ring on top
        r = math.hypot(x - C, (y - 4.5) * 1.2)
        if y <= 6 and 2.0 <= r <= 3.6:
            return 0.35
        # body: a trapezoid
        if 6 <= y <= 15:
            half = 4.0 + (y - 6) * 0.45
            if abs(x - C) <= half:
                return 0.2 + (y - 6) / 9 * 0.35
        return None

    def extra(img):
        # a pale End-stone band and a down arrow on the body
        for x in range(4, 14):
            if img.getpixel((x, 10))[3] and img.getpixel((x, 10)) != OUTLINE:
                img.putpixel((x, 10), hexc(0xE8E4A6))
        for x, y in ((8, 12), (9, 12), (7, 12), (10, 12), (8, 13), (9, 13)):
            img.putpixel((x, y), hexc(0x9F6BD8))
    return icon(shape, cols, extra)


def pinned():
    """An Ender pearl run through by a pin: no teleporting."""
    pearl = [hexc(0xB9F2E3), hexc(0x3FA88F), hexc(0x1E6A5C), hexc(0x0D3A33)]

    def shape(x, y):
        r, _ = polar(x, y + 0.5)
        if r <= 5.6:
            return 0.15 + r / 5.6 * 0.35
        # pin shaft along the diagonal
        if abs((x - C) - (y - C)) <= 0.7 and -8 <= (x - C) <= 8:
            return 0.6
        return None

    def extra(img):
        for i in range(-8, 9):
            x, y = int(C + i), int(C + i)
            if 0 <= x < 18 and 0 <= y < 18 and i < -4:
                img.putpixel((x, y), hexc(0xC793F2))
        for x, y in ((1, 1), (2, 1), (1, 2), (2, 2)):
            img.putpixel((x, y), hexc(0x8B4FD0))  # the pin's head
        img.putpixel((7, 6), hexc(0xE9FFF9))
        img.putpixel((6, 7), hexc(0xE9FFF9))
    return icon(shape, pearl, extra)


def anchoring():
    """An anchor of purpur and gold: Spatial Anchoring holds you in place."""
    cols = [hexc(0xFFF2B0), hexc(0xE3B54A), hexc(0x9C6A1E), hexc(0x4A2E0C)]

    def shape(x, y):
        r, _ = polar(x, y + 2)
        if y <= 4 and 1.2 <= math.hypot(x - C, y - 2.5) <= 2.6:
            return 0.2  # the ring
        if 8 <= x <= 9 and 4 <= y <= 15:
            return 0.35  # the shank
        if 5 <= y <= 6 and 4 <= x <= 13:
            return 0.3  # the stock
        if y >= 10 and 6.2 <= r <= 7.6 and y <= 15:
            return 0.45  # the arms
        return None

    def extra(img):
        for x, y in ((2, 11), (3, 10), (15, 11), (14, 10)):
            img.putpixel((x, y), hexc(0xFFF2B0))  # flukes
        img.putpixel((8, 8), hexc(0xB57AF0))
        img.putpixel((9, 8), hexc(0xB57AF0))
    return icon(shape, cols, extra)


def effects():
    icons = {
        'dimensional_phase': phase(1),
        'dimensional_phase_half': phase(1, half=True),
        'dimensional_phase_double': phase(2),
        'dimensional_phase_triple': phase(3),
        'destabilised': destabilised(),
        'ascent': ascent(),
        'drifting': drifting(),
        'weight': weight(),
        'pinned': pinned(),
        'spatial_anchoring': anchoring(),
    }
    for name, img in icons.items():
        save(img, 'mob_effect/%s.png' % name)
    return icons


# ---------------------------------------------------------------------------------------------------------------
# Draconic Compass: obsidian casing with a violet rim, a dark glass face and a dragon-scale needle; 32 frames whose
# directions match vanilla's compass_00..31 (16 points up, 24 right, 0 down, 8 left).
# ---------------------------------------------------------------------------------------------------------------
def compass_frame(i):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - cx, y - cy)
            if r > 6.9:
                continue
            light = ((x - cx) + (y - cy)) / 20.0
            if r > 6.0:
                col = ramp([hexc(0x1A1024), hexc(0x0B0610)], 0.5 + light)  # obsidian outer edge
            elif r > 5.0:
                col = ramp([hexc(0xD39BFF), hexc(0x9150D0), hexc(0x4E2580)], 0.45 + light * 1.4)  # violet rim
            else:
                col = ramp([hexc(0x2C1A40), hexc(0x150B22)], 0.5 + light)  # dark glass face
            img.putpixel((x, y), col)
    # a dragon-eye pip at the top of the rim and faint stars in the glass
    img.putpixel((7, 1), hexc(0xFF5FD2))
    img.putpixel((8, 1), hexc(0xFF5FD2))
    for p in ((5, 10), (10, 5), (11, 10)):
        img.putpixel(p, hexc(0x5B3E7A))
    # needle
    ang = (i - 16) / 32.0 * 2 * math.pi  # clockwise from up
    ux, uy = math.sin(ang), -math.cos(ang)
    pts = {}
    for s in [k / 4.0 for k in range(-14, 19)]:
        x = int(round(cx + ux * s))
        y = int(round(cy + uy * s))
        if s > 0.5:
            col = hexc(0xFF4FB8) if s > 2.5 else hexc(0xC2338A)  # scale-pink tip
        else:
            col = hexc(0x6E5A86)  # dark tail
        if (x, y) not in pts or s > 0.5:
            pts[(x, y)] = col
    for (x, y), col in pts.items():
        if 0 <= x < 16 and 0 <= y < 16 and math.hypot(x - cx, y - cy) <= 5.0:
            img.putpixel((x, y), col)
    img.putpixel((7, 7), hexc(0xF1D7FF))  # the pivot
    return img


def compass():
    for i in range(32):
        save(compass_frame(i), 'item/draconic_compass_%02d.png' % i)


# ---------------------------------------------------------------------------------------------------------------
# Potion Clump: a 3D blob. "gel" is a pale greyscale (tinted by the potion colour), "crust" the brewer residue skin.
# ---------------------------------------------------------------------------------------------------------------
def clump():
    gel = Image.new('RGBA', (16, 16))
    crust = Image.new('RGBA', (16, 16))
    import random
    rnd = random.Random(1214)
    for y in range(16):
        for x in range(16):
            # gel: bright, with a soft highlight band and darker speckles (suspended bits)
            v = 200 + int(30 * math.sin((x + y) * 0.7)) + rnd.randint(-12, 12)
            if (x * 7 + y * 3) % 11 == 0:
                v -= 60
            if x < 4 and y < 4:
                v = 250
            v = max(90, min(255, v))
            gel.putpixel((x, y), (v, v, v, 220))
            # crust: a waxy violet-brown residue with pits
            base = ramp([hexc(0x8C6A9E), hexc(0x5E4470), hexc(0x3A2848)], (y / 15) * 0.6 + rnd.random() * 0.35)
            if rnd.random() < 0.08:
                base = hexc(0x2A1C35)
            crust.putpixel((x, y), base)
    save(gel, 'item/potion_clump_gel.png')
    save(crust, 'item/potion_clump_crust.png')


# ---------------------------------------------------------------------------------------------------------------
# Stabilised Chorus Fruit: vanilla's chorus fruit shape, recoloured paler and cyan-tinged (still a chorus lilac in the
# highlights) so it reads apart from plain fruit at a glance.
# ---------------------------------------------------------------------------------------------------------------
def stabilised_fruit():
    src = Image.open(os.path.join(VAN, 'textures/item/chorus_fruit.png')).convert('RGBA')
    out = Image.new('RGBA', src.size)
    stops = [hexc(0x2E5C66), hexc(0x5FA3AE), hexc(0x9FD9DE), hexc(0xD3F3F2), hexc(0xF6FFFE)]
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = src.getpixel((x, y))
            if not a:
                out.putpixel((x, y), (0, 0, 0, 0))
                continue
            lum = (0.3 * r + 0.59 * g + 0.11 * b) / 255.0
            c = ramp(stops, min(1.0, lum * 1.12 + 0.08))
            # the stem keeps a lilac hint so it still reads as chorus
            if y < 6 and x > 6:
                c = lerp(c, hexc(0xD8C8F0), 0.35)
            out.putpixel((x, y), (c[0], c[1], c[2], a))
    save(out, 'item/stabilised_chorus_fruit.png')


# ---------------------------------------------------------------------------------------------------------------
# Vaults: vanilla's vault textures re-coloured by part. Stone (grey-green), frame (blue-teal), glow (orange/cyan/red)
# and the dark inside each map to a palette of their own.
# ---------------------------------------------------------------------------------------------------------------
VAULTS = {
    # Guarded Vault (Domain City): pale End stone, purpur trim, a magenta glow.
    'guarded_vault': dict(body=[0x5E5A3A, 0xA9A56F, 0xDCD9A0, 0xF4F2C8], trim=[0x2A1840, 0x5B3485, 0x8E5CBF, 0xC9A2EC],
                          glow=[0x7A1458, 0xE0399A, 0xFF8FD0, 0xFFE0F2], inside=[0x0B0612, 0x2A1C3A]),
    # Top Vault (the city's tallest tower): purpur body with a gold crown trim and a gold glow.
    'top_vault': dict(body=[0x4A2D5E, 0x8C64A8, 0xB894CC, 0xDCC6E8], trim=[0x3A2208, 0x8A5A12, 0xD9A42E, 0xFFE38A],
                      glow=[0x8A5A12, 0xF2B43A, 0xFFE38A, 0xFFFBE0], inside=[0x120818, 0x34204A]),
    # Cracked Vault: a Guarded Vault gone dull, no glow.
    'cracked_vault': dict(body=[0x3F3D2C, 0x7A7754, 0xA3A07A, 0xBDBA94], trim=[0x221A2A, 0x3F3050, 0x5E4C72, 0x7E6E90],
                          glow=[0x2A2230, 0x4A3E58, 0x6A5C7A, 0x8A7E98], inside=[0x09060C, 0x1E1826]),
    # Eyrie Vault (Dragon Scale): obsidian with dragon-scale crimson-magenta trim and a breath-violet glow.
    'eyrie_vault': dict(body=[0x07040C, 0x1A1026, 0x2E1F42, 0x46345E], trim=[0x3A0624, 0x7E1050, 0xC42A7E, 0xF06AB8],
                        glow=[0x5A1A9A, 0xA24CF0, 0xD9A2FF, 0xF7E8FF], inside=[0x020104, 0x150A22]),
    # Ruin Vault (Trial Key, Threshold Ruin): weathered grey-green stone, verdigris trim, an aqua glow.
    'ruin_vault': dict(body=[0x2E3830, 0x56685A, 0x7F9483, 0xA9BBAA], trim=[0x0E2E2A, 0x1F6058, 0x3A9A8A, 0x7FD6C4],
                       glow=[0x0E5E5A, 0x2FC2B4, 0x8AF5EA, 0xE6FFFC], inside=[0x061210, 0x16302C]),
}


def classify(rgb):
    h, s, v = colorsys.rgb_to_hsv(*[c / 255.0 for c in rgb])
    hd = h * 360
    if s > 0.6 and v > 0.45 and (hd < 40 or hd > 330 or 170 < hd < 190):
        return 'glow', v
    if s > 0.6 and v > 0.3 and 170 < hd < 190:
        return 'glow', v
    if s < 0.2 and 60 < hd < 160 or (s < 0.12 and v > 0.3):
        return 'body', v
    if 190 <= hd <= 215 and s > 0.25:
        return 'trim', v
    if 165 <= hd < 190 and s < 0.25 and v > 0.45:
        return 'body', v  # pale glassy greys: read as lit stone
    return 'inside', v


def recolour(src, pal, crack=False):
    out = Image.new('RGBA', src.size)
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = src.getpixel((x, y))
            if not a:
                out.putpixel((x, y), (0, 0, 0, 0))
                continue
            part, v = classify((r, g, b))
            stops = [hexc(c) for c in pal[part]]
            # vanilla's values sit low (0.1..0.5); stretch them across the palette
            t = {'body': (v - 0.18) / 0.32, 'trim': (v - 0.12) / 0.5, 'glow': (v - 0.45) / 0.55, 'inside': v / 0.3}[part]
            c = ramp(stops, t)
            out.putpixel((x, y), (c[0], c[1], c[2], a))
    if crack:
        for x, y in ((3, 2), (4, 3), (4, 4), (5, 5), (11, 9), (12, 10), (12, 11), (13, 12), (6, 12), (7, 13)):
            if out.getpixel((x, y))[3]:
                out.putpixel((x, y), hexc(0x16121C))
    return out


VAULT_TEX = ['vault_front_off', 'vault_front_on', 'vault_front_ejecting', 'vault_side_off', 'vault_side_on', 'vault_top',
             'vault_top_ejecting', 'vault_bottom']


def vaults():
    for name, pal in VAULTS.items():
        for tex in VAULT_TEX:
            src = Image.open(os.path.join(VAN, 'textures/block/%s.png' % tex)).convert('RGBA')
            suffix = tex[len('vault_'):]
            save(recolour(src, pal, crack=name == 'cracked_vault'), 'block/%s_%s.png' % (name, suffix))


def sheet(icons):
    """A contact sheet for checking the icons by eye (not shipped)."""
    s = Image.new('RGBA', (len(icons) * 76, 76), (40, 40, 48, 255))
    for i, img in enumerate(icons.values()):
        s.paste(img.resize((72, 72), Image.NEAREST), (i * 76 + 2, 2), img.resize((72, 72), Image.NEAREST))
    s.save('/tmp/t5-effects.png')


if __name__ == '__main__':
    icons = effects()
    compass()
    clump()
    stabilised_fruit()
    # vaults() is superseded: scripts/vault-visuals.py draws the five vaults (own faces, models and glow) now.
    sheet(icons)
    print('done')
