#!/usr/bin/env python3
"""Export the sounds the design book's trailers play: every X.snd('creature/event') in book/more/trailers*.js becomes
book/sounds/creature-event.mp3, from the mod's own .ogg (needs ffmpeg). MP3, because Safari does not play Ogg.

Usage: python3 scripts/book-sounds.py    (rerun when a trailer gets a new cue or a sound changes)
"""
import glob, os, re, subprocess
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC, OUT = ROOT + '/src/main/resources/assets/endoverhaul/sounds/entity/', ROOT + '/book/sounds/'
want = {n for f in glob.glob(ROOT + '/book/more/trailers*.js') for n in re.findall(r"snd\('([a-z_]+/[a-z_]+)'", open(f).read())}
os.makedirs(OUT, exist_ok=True)
for f in os.listdir(OUT): os.remove(OUT + f)
missing = []
for n in sorted(want):
    src = next((p for p in (SRC + n + '1.ogg', SRC + n + '.ogg') if os.path.exists(p)), None)
    if not src: missing.append(n); continue
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', src, '-ac', '1', '-b:a', '64k', OUT + n.replace('/', '-') + '.mp3'], check=True)
print(len(want) - len(missing), 'sounds'); 
if missing: raise SystemExit('no such sound: ' + ' '.join(missing))
