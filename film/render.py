#!/usr/bin/env python3
"""Render whole scenes: python3 render.py s01a s01b ...   splits each at its cuts, renders 4 chunks side by side, joins picture and cue log."""
import json, os, re, subprocess, sys
from concurrent.futures import ThreadPoolExecutor
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.environ.get('OUT', '/tmp/film'); J = int(os.environ.get('J', 4)); jobs = []; parts = {}
env = dict(os.environ, NODE_PATH=subprocess.check_output(['npm', 'root', '-g'], text=True).strip())
for sid in sys.argv[1:]:
    src = open(f'{HERE}/scenes/{sid[:3]}.js').read(); src = src[src.index(f"scene('{sid}'"):]; dur = float(re.search(r'dur:([\d.]+)', src).group(1))
    sh = src[src.index('shots:['):]; m = re.search(r"\n *cues:|\]\]\}\);", sh); cuts = [float(x) for x in re.findall(r'\n? *\[([\d.]+), \{(?:eye|on)', sh[:m.start()+4] if m else sh)]
    want = dur / max(1, round(dur / 10)); ends = [0.0]
    for c in cuts[1:]:
        if c - ends[-1] >= want * .75 and dur - c > 3: ends.append(c)
    ends.append(dur); parts[sid] = [(a, b, f'{OUT}/{sid}.{i}.mp4') for i, (a, b) in enumerate(zip(ends, ends[1:]))]; jobs += [(b-a, sid, a, b, o) for a, b, o in parts[sid]]
def go(j):
    _, sid, a, b, o = j; r = subprocess.run(['node', f'{HERE}/shoot.js', sid, 'film', str(a), str(b), o], env=env, capture_output=True, text=True); print(sid, a, b, 'ok' if r.returncode == 0 else 'FAILED', r.stderr[-900:], flush=True); return r.returncode
with ThreadPoolExecutor(J) as ex: bad = any(list(ex.map(go, sorted(jobs, reverse=True))))
for sid, ps in parts.items():
    open(f'{OUT}/{sid}.txt', 'w').write(''.join(f"file '{o}'\n" for _, _, o in ps)); subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'concat', '-safe', '0', '-i', f'{OUT}/{sid}.txt', '-c', 'copy', f'{OUT}/{sid}.mp4'], check=True)
    json.dump(sorted(sum((json.load(open(o.replace('.mp4', '.json'))) for _, _, o in ps), [])), open(f'{OUT}/{sid}.json', 'w'))
sys.exit(bad)
