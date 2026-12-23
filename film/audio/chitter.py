#!/usr/bin/env python3
"""The small creatures' talk: python3 chitter.py <creature> <out name> "Words." [pitch] [seed]

They have no words, only a caption. One short chirp for each syllable, cut from the creature's own sounds in the mod and
pitched up, rising at the end of a question. Writes vo/<out name>.mp3 and its caption (in italics, as for anything that is not
human speech) into vo/lines.json. Costs nothing."""
import glob, json, os, random, re, subprocess, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__)); SR = 44100; who, name, text = sys.argv[1:4]; pitch = float(sys.argv[4]) if len(sys.argv) > 4 else 2.; R = random.Random(sys.argv[5] if len(sys.argv) > 5 else name)
src = sorted(f for k in ('ambient', 'murmur', 'fidget') for f in glob.glob(f'{HERE}/../../src/main/resources/assets/endoverhaul/sounds/entity/{who}/{k}*.ogg'))
if not src: sys.exit(f'no sounds for {who}')
def load(f, rate): return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f, '-af', f'aresample={SR},asetrate={int(SR*rate)},aresample={SR}', '-ac', '1', '-f', 'f32le', '-'], capture_output=True, check=True).stdout, 'f4')
say = re.findall(r'[aeiouy]+', re.sub(r'e\b', '', text.lower())) or ['a']; ask = text.strip().endswith('?'); out = np.zeros(int(SR*(.5 + .3*len(say))), 'f4'); at = .03; voice = R.sample(src, min(3, len(src)))
for i, _ in enumerate(say):
    last = i == len(say)-1; a = load(R.choice(voice), pitch*R.uniform(.88, 1.12)*(1.3 if ask and last else 1)); n = int(SR*(.24 if last else .15)); h = np.abs(a); c = int(np.argmax(np.convolve(h, np.ones(2000)/2000, 'same'))); s = max(0, min(c - n//3, len(a)-n)); b = a[s:s+n].copy()
    k = np.arange(len(b))/SR; b *= np.minimum(1, k/.012)*np.exp(-k*(7 if last else 11))*(1 + .5*np.sin(2*np.pi*27*k)); b /= max(np.abs(b).max(), 1e-4); j = int(at*SR); out[j:j+len(b)] += b[:len(out)-j]*(.8 if i % 2 else 1); at += R.uniform(.13, .19)
out = out[:int((at+.25)*SR)]*.6; subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-', '-af', 'highpass=f=180', '-b:a', '160k', f'{HERE}/vo/{name}.mp3'], input=out.astype('f4').tobytes(), check=True)
P = f'{HERE}/vo/lines.json'; L = json.load(open(P)); L[name] = [[0, round(max(.8, at), 2), text]]; open(P, 'w').write('{\n' + ',\n'.join(json.dumps(k) + ': ' + json.dumps(v, ensure_ascii=False) for k, v in L.items()) + '\n}\n'); print(name, len(say), 'chirps', round(len(out)/SR, 2), 's')
