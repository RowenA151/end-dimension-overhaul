#!/usr/bin/env python3
"""Export the sounds the design book's trailers play: every X.snd('creature/event') in book/more/trailers*.js and *.scenes.js goes into
book/sounds.json as a base64 mp3, from the mod's own .ogg (needs ffmpeg and numpy). MP3, because Safari does not play Ogg.
With them: three idle calls of every creature on a stage (a trailer fills its quiet moments with them), the player's steps,
swing and knocks, cut from the CC0 recordings in scripts/sound-sources, and book/beds.json: the air of each biome, as a loop.

Usage: python3 scripts/book-sounds.py    (rerun when a trailer gets a new cue or a sound changes)
"""
import base64, glob, json, os, re, subprocess
import numpy as np
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC, OUT = [ROOT + '/src/main/resources/assets/endoverhaul/sounds/' + d for d in ('entity/', 'block/', '')], ROOT + '/book/sounds.json'
text = ''.join(open(f).read() for f in glob.glob(ROOT + '/book/more/trailers*.js') + glob.glob(ROOT + '/book/more/*.scenes.js')); kinds = {k for d in SRC for k in os.listdir(d)}
want = {n for n in re.findall(r"'([a-z_]+/[a-z_]+)'", text) if n.split('/')[0] in kinds}  # also names picked by a condition or kept in a list
want |= {n + '/step' for n in re.findall(r"\bsteps\('([a-z_]+)',", text) if n in kinds}
# the idle calls: X.mob('id') calls <id>/ambient, but for those that have none (CALLS in trailers.js)
calls = dict(re.findall(r"'?([a-z@-]+)'?:'([a-z_]+/[a-z_]+)'", re.search(r'const CALLS = \{(.*?)\}', text).group(1)))
want |= {calls.get(m, m.replace('-', '_') + '/ambient') + k for m in re.findall(r"X\.mob\('([a-z-]+)'", text) + list(calls) for k in ('', '2', '3')
         if calls.get(m, m).split('@')[0].split('/')[0].replace('-', '_') in kinds}
# the rest of the mod's sounds by their event: 'rift/unchain' is rift.unchain, 'threshold_frame/eye' is block.threshold_frame.eye
EVENTS, events = json.load(open(ROOT + '/src/main/resources/assets/endoverhaul/sounds.json')), {}
for a, b in re.findall(r"snd\('([a-z_]+)/([a-z_]+)'", text):
    if a in kinds and any(os.path.exists(d + a + '/' + b + e) for d in SRC for e in ('1.ogg', '.ogg')): continue
    e = next((EVENTS[q + a + '.' + b] for q in ('', 'block.', 'item.', 'entity.') if q + a + '.' + b in EVENTS), None); f = e and e['sounds'][0]; f = f['name'] if isinstance(f, dict) else f
    if f and f.startswith('endoverhaul:'): events[a + '/' + b] = ROOT + '/src/main/resources/assets/endoverhaul/sounds/' + f.split(':')[1] + '.ogg'; want.add(a + '/' + b)
missing, pack = [], {}
for n in sorted(want):
    alt = n not in events and n[-1] in '23' and n.split('/')[1] not in ('phase2', 'phase3')
    src = next((p for d in SRC for p in (d + n + '.ogg',) if os.path.exists(p)), None) if alt else next((p for d in SRC for p in (d + n + '1.ogg', d + n + '.ogg') if os.path.exists(p)), None)
    src = events.get(n, src)
    if not src:
        if not alt: missing.append(n)
        continue
    mp3 = subprocess.run(['ffmpeg', '-v', 'error', '-i', src, '-ac', '1', '-b:a', '64k', '-f', 'mp3', '-'], check=True, capture_output=True).stdout
    pack[n] = base64.b64encode(mp3).decode()
# ---- the player, whose own sounds are the game's and can't be handed on: cut from the CC0 recordings ----
RATE = 44100
def pcm(path, *how): return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', path, *how, '-ar', str(RATE), '-f', 'f32le', '-'], check=True, capture_output=True).stdout, 'f4')
def mp3(x, rate, ch=1): return base64.b64encode(subprocess.run(['ffmpeg', '-v', 'error', '-f', 'f32le', '-ar', str(RATE), '-ac', str(ch), '-i', '-', '-b:a', rate, '-f', 'mp3', '-'], input=x.astype('f4').tobytes(), check=True, capture_output=True).stdout).decode()
def cut(name, at, secs, peak):
    x = pcm(ROOT + '/scripts/sound-sources/' + name + '.ogg', '-ac', '1')[int(max(0, at - .02)*RATE):][:int(secs*RATE)].copy(); n = len(x); f = int(.008*RATE)
    x[:f] *= np.linspace(0, 1, f); x *= np.minimum(1, np.linspace(1, 0, n)*3); return mp3(x*peak/abs(x).max(), '64k')
for name, src, at, secs, peak in [('step', 'step_dust', (.19, .69, 1.47, 1.97, 4.04), .3, .4), ('step_grass', 'step_leaves', (.69, 1.44, 2.95, 4.06, 5.24), .3, .35), ('swing', 'swish_c', (.1,), .3, .5), ('knock', 'concrete_slap', (.03,), .3, .6)]:
    for k, t in enumerate(at): pack['player/' + name + (str(k + 1) if len(at) > 1 else '')] = cut(src, t, secs, peak)
json.dump(pack, open(OUT, 'w'), indent=0)
# ---- the beds: each as long as in the game and one second more, so that a player that loops from .5 s to its end less .5 s never hits the padding of an mp3 ----
AIR = {**{b: b + '/loop' for b in 'wastes shelf cradle roost shoals halo moult crystal_hollow margin domain kelp'.split()}, 'deep':'deep/deep_loop1', 'bones':'deep/bones_loop1', 'waters':'deep/waters_loop1'}
beds = {}
for name, src in [*AIR.items(), ('meadow', None)]:
    x = pcm(ROOT + '/src/main/resources/assets/endoverhaul/sounds/ambient/' + src + '.ogg', '-ac', '1') if src else pcm(ROOT + '/scripts/sound-sources/air_grass.ogg', '-ac', '1')
    if not src: f = RATE; k = np.linspace(0, 1, f); x = np.concatenate([x[-f:]*np.sqrt(1 - k) + x[:f]*np.sqrt(k), x[f:-f]])
    x = x*10**(-31/20)/np.sqrt(np.mean(x**2)); beds[name] = {'s': len(x)/RATE, 'd': mp3(np.clip(np.concatenate([x, np.resize(x, RATE)]), -1, 1), '48k')}
json.dump(beds, open(ROOT + '/book/beds.json', 'w'), indent=0); print(len(beds), 'beds')
print(len(pack), 'sounds')
if missing: raise SystemExit('no such sound: ' + ' '.join(missing))
