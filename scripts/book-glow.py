#!/usr/bin/env python3
"""Write the design book's glow skins: book/creatures/<id>-glow.png (what each creature draws at full brightness, on black)
and creatures/glow.js, the list of them. From the mod's *_glowmask.png skins and textures/entity/glow/.

Usage: python3 scripts/book-glow.py    (rerun when a creature's texture changes)
"""
import glob, json, os
from PIL import Image, ImageChops

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC, OUT = os.path.join(ROOT, 'src/main/resources/assets/endoverhaul/textures/entity'), os.path.join(ROOT, 'book/creatures')
# book skin name -> mod file, where they differ
NAMES = {'tear-frog': 'tear_frog_violet_glowmask.png', 'puffwisp-giant': 'puffwisp_glowmask.png'}
made = []
for f in sorted(glob.glob(OUT + '/*.png')):
    n = os.path.basename(f)[:-4]
    if n.endswith('-glow'): continue
    u = n.replace('-', '_')
    src = next((p for p in (os.path.join(SRC, x) for x in (NAMES.get(n, u + '_glowmask.png'), u + '_glowmask.png', 'glow/' + u + '.png')) if os.path.exists(p)), None)
    if not src: continue
    g = Image.open(src).convert('RGBA')
    out = Image.new('RGBA', g.size, (0, 0, 0, 255)); out.alpha_composite(g)
    more = os.path.join(SRC, 'glow/' + u + '.png')  # glints added on top of a glow mask (the Ingestor)
    if src != more and os.path.exists(more): out = ImageChops.add(out, Image.open(more).convert('RGBA'))
    if not any(b for a, b in out.convert('RGB').getextrema()): continue
    out.convert('RGB').save(os.path.join(OUT, n + '-glow.png')); made.append(n)
with open(os.path.join(OUT, 'glow.js'), 'w') as f: f.write('// made by scripts/book-glow.py\nwindow.MOBGLOW=' + json.dumps({n: 1 for n in made}, separators=(',', ':')) + ';\n')
print(len(made), 'glow skins:', ' '.join(made))
