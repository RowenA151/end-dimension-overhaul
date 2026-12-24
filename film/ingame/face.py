"""Makes a skin ready for a face that moves (acting.py, src/director Face): its own eyes and mouth are painted over with the skin round them, and what they looked like
is written beside it. For skins with the usual face: two pixels an eye with the white outside, the mouth in the middle. A skin itself is never committed."""
import json
from PIL import Image

FACE = 8, 8  # where a skin has its face, 8 by 8 pixels


def ready(skin, out):
    """Writes {out}-face.png and {out}-face.json from a picture of 64 by 64; False if it finds no eyes."""
    im = skin.convert('RGBA'); p = im.load(); at = lambda x, y: p[FACE[0] + x, FACE[1] + y][:3]
    pale = lambda c: min(c) > 175 and max(c) - min(c) < 45
    row = next((y for y in range(2, 7) if pale(at(1, y)) and pale(at(6, y))), None)
    if row is None: return False
    flesh = at(2, row + 1); light = sum(flesh)
    mouth = next((y for y in range(row + 1, 8) if sum(at(3, y)) < light * .93 and at(3, y) == at(4, y)), 6)
    hexa = lambda c: '%02x%02x%02x' % tuple(max(0, min(255, int(v))) for v in c)
    hair = at(4, 0); dark = [v * .62 for v in hair] if sum(hair) > 150 else [v * .8 for v in hair]
    lip = at(3, mouth)
    told = dict(white=hexa(at(1, row)), iris=hexa(at(2, row)), brow=hexa(dark), lip=hexa([v * .85 for v in lip]), lid=hexa([v * .72 for v in flesh]),
                eyeY=row + .5, eyeRight=2, eyeLeft=6, eyeWide=1.9, eyeHigh=1.2, irisWide=.95, mouthX=4, mouthY=mouth + .4, mouthWide=2.2)
    for x in (1, 2, 5, 6): p[FACE[0] + x, FACE[1] + row] = flesh + (255,)
    for x in range(2, 6): p[FACE[0] + x, FACE[1] + mouth] = flesh + (255,)
    im.save(f'{out}-face.png')
    with open(f'{out}-face.json', 'w') as f: json.dump(told, f)
    return True
