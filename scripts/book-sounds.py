#!/usr/bin/env python3
"""Export the sounds the design book's trailers play: every X.snd('creature/event') in book/more/trailers*.js goes into
book/sounds.json as a base64 mp3, from the mod's own .ogg (needs ffmpeg). MP3, because Safari does not play Ogg.

Usage: python3 scripts/book-sounds.py    (rerun when a trailer gets a new cue or a sound changes)
"""
import base64, glob, json, os, re, subprocess
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC, OUT = [ROOT + '/src/main/resources/assets/endoverhaul/sounds/' + d for d in ('entity/', 'block/')], ROOT + '/book/sounds.json'
text = ''.join(open(f).read() for f in glob.glob(ROOT + '/book/more/trailers*.js')); kinds = {k for d in SRC for k in os.listdir(d)}
want = {n for n in re.findall(r"'([a-z_]+/[a-z_]+)'", text) if n.split('/')[0] in kinds}  # also names picked by a condition or kept in a list
missing, pack = [], {}
for n in sorted(want):
    src = next((p for d in SRC for p in (d + n + '1.ogg', d + n + '.ogg') if os.path.exists(p)), None)
    if not src: missing.append(n); continue
    mp3 = subprocess.run(['ffmpeg', '-v', 'error', '-i', src, '-ac', '1', '-b:a', '64k', '-f', 'mp3', '-'], check=True, capture_output=True).stdout
    pack[n] = base64.b64encode(mp3).decode()
json.dump(pack, open(OUT, 'w'), indent=0)
print(len(pack), 'sounds')
if missing: raise SystemExit('no such sound: ' + ' '.join(missing))
