#!/usr/bin/env python3
"""A human voice in a scene of the traveler: cuts one take into lines. python3 say.py take.mp3 cuts.json
cuts.json: {name: [from, to, "Words."], ...}. Writes vo/<name>.mp3 and an upright caption into vo/lines.json."""
import json, os, subprocess, sys
HERE = os.path.dirname(os.path.abspath(__file__)); P = f'{HERE}/vo/lines.json'; L = json.load(open(P))
for k, (a, b, text) in json.load(open(sys.argv[2])).items():
    n = b - a; subprocess.run(['ffmpeg', '-v', 'error', '-y', '-ss', str(a), '-t', str(n), '-i', sys.argv[1], '-af', f'highpass=f=70,afade=t=in:d=0.03,afade=t=out:st={n-.1}:d=0.1', '-ar', '44100', '-b:a', '160k', f'{HERE}/vo/{k}.mp3'], check=True)
    L[k] = {'human': [[0, round(n - .15, 2), text]]}; print(k, round(n, 2))
open(P, 'w').write('{\n' + ',\n'.join(json.dumps(k) + ': ' + json.dumps(v, ensure_ascii=False) for k, v in L.items()) + '\n}\n')
